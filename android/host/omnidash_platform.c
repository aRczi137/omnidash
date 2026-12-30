// Platform glue for OmniDash:
// - non-blocking TCP sockets for the Blood HTTP state machine (UI thread never stalls)
// - atomic 0600 file read/write in the app's private files directory
// - JNI calls from Blood (via statically linked C functions) to Java static helpers
#include <jni.h>
#include <stdint.h>
#include <stddef.h>
#include <stdlib.h>
#include <string.h>
#include <fcntl.h>
#include <errno.h>
#include <unistd.h>
#include <sys/stat.h>
#include <sys/socket.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <arpa/inet.h>
#include <poll.h>
#include <stdio.h>
#include <android/log.h>

#define OD_EXPORT __attribute__((visibility("default")))

OD_EXPORT int omnidash_log_msg(const uint8_t *p, size_t n) {
    if (!p || n == 0) return 0;
    char buf[512];
    size_t k = n < sizeof(buf) - 1 ? n : sizeof(buf) - 1;
    memcpy(buf, p, k);
    buf[k] = '\0';
    __android_log_print(ANDROID_LOG_INFO, "OmniDash", "%s", buf);
    return 1;
}

static JavaVM *od_jvm = NULL;
static jclass od_cls = NULL;
static jmethodID od_mid_save = NULL;
static jmethodID od_mid_pick = NULL;
static jclass od_cls_thread = NULL;
static jmethodID od_mid_cur_app = NULL;
static jobject od_app_ctx = NULL;
static jmethodID od_mid_get_files = NULL;
static jmethodID od_mid_get_abs = NULL;
static jmethodID od_mid_finish = NULL;
static jmethodID od_mid_qr_start = NULL;
static jmethodID od_mid_qr_stop = NULL;
static jmethodID od_mid_qr_pick = NULL;
static jmethodID od_mid_haptic = NULL;
static jmethodID od_mid_upd_start = NULL;
static jmethodID od_mid_upd_gh_check = NULL;
static jmethodID od_mid_upd_cancel = NULL;
static jmethodID od_mid_upd_install = NULL;
static jmethodID od_mid_copy = NULL;

static JNIEnv *od_env(int *attached) {
    *attached = 0;
    if (!od_jvm) return NULL;
    JNIEnv *env = NULL;
    jint r = (*od_jvm)->GetEnv(od_jvm, (void **)&env, JNI_VERSION_1_6);
    if (r == JNI_OK && env) return env;
    if ((*od_jvm)->AttachCurrentThread(od_jvm, &env, NULL) != JNI_OK) return NULL;
    *attached = 1;
    return env;
}

static void od_release_env(int attached) {
    if (attached && od_jvm) (*od_jvm)->DetachCurrentThread(od_jvm);
}

static bool od_lazy_init(JNIEnv *env) {
    if (!env) return false;
    if (!od_cls) {
        jclass c = (*env)->FindClass(env, "org/bloodlang/ui/OmnidashActivity");
        if (!c) { (*env)->ExceptionClear(env); return false; }
        od_cls = (jclass)(*env)->NewGlobalRef(env, c);
        (*env)->DeleteLocalRef(env, c);
        od_mid_save = (*env)->GetStaticMethodID(env, od_cls, "saveDownloadStatic", "(Ljava/lang/String;[B)Ljava/lang/String;");
        od_mid_pick = (*env)->GetStaticMethodID(env, od_cls, "pickUploadStatic", "()V");
        od_mid_finish = (*env)->GetStaticMethodID(env, od_cls, "finishFromNative", "()V");
        od_mid_qr_start = (*env)->GetStaticMethodID(env, od_cls, "qrStartStatic", "(Ljava/lang/String;)V");
        od_mid_qr_stop = (*env)->GetStaticMethodID(env, od_cls, "qrStopStatic", "()V");
        od_mid_qr_pick = (*env)->GetStaticMethodID(env, od_cls, "qrPickStatic", "()V");
        od_mid_haptic = (*env)->GetStaticMethodID(env, od_cls, "hapticStatic", "(I)V");
        od_mid_upd_start = (*env)->GetStaticMethodID(env, od_cls, "updateStartStatic", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V");
        od_mid_upd_gh_check = (*env)->GetStaticMethodID(env, od_cls, "updateGithubCheckStatic", "()V");
        od_mid_upd_cancel = (*env)->GetStaticMethodID(env, od_cls, "updateCancelStatic", "()V");
        od_mid_upd_install = (*env)->GetStaticMethodID(env, od_cls, "updateInstallStatic", "(Ljava/lang/String;)Z");
        od_mid_copy = (*env)->GetStaticMethodID(env, od_cls, "copyTextStatic", "(Ljava/lang/String;)Ljava/lang/String;");
        if (!od_mid_copy && (*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    }
    if (!od_app_ctx) {
        if (!od_cls_thread) {
            jclass tc = (*env)->FindClass(env, "android/app/ActivityThread");
            if (!tc) { (*env)->ExceptionClear(env); return false; }
            od_cls_thread = (jclass)(*env)->NewGlobalRef(env, tc);
            (*env)->DeleteLocalRef(env, tc);
            od_mid_cur_app = (*env)->GetStaticMethodID(env, od_cls_thread, "currentApplication", "()Landroid/app/Application;");
        }
        if (od_mid_cur_app) {
            jobject app = (*env)->CallStaticObjectMethod(env, od_cls_thread, od_mid_cur_app);
            if (app) {
                od_app_ctx = (*env)->NewGlobalRef(env, app);
                (*env)->DeleteLocalRef(env, app);
                jclass ctx_cls = (*env)->GetObjectClass(env, od_app_ctx);
                if (ctx_cls) {
                    od_mid_get_files = (*env)->GetMethodID(env, ctx_cls, "getFilesDir", "()Ljava/io/File;");
                    (*env)->DeleteLocalRef(env, ctx_cls);
                }
            }
        }
    }
    if (od_app_ctx && !od_mid_get_abs) {
        jclass fc = (*env)->FindClass(env, "java/io/File");
        if (fc) {
            od_mid_get_abs = (*env)->GetMethodID(env, fc, "getAbsolutePath", "()Ljava/lang/String;");
            (*env)->DeleteLocalRef(env, fc);
        }
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    return od_cls != NULL && od_mid_save != NULL && od_mid_pick != NULL;
}

OD_EXPORT int omnidash_bridge_init_vm(uint64_t vm_ptr) {
    if (!vm_ptr) return 0;
    od_jvm = (JavaVM *)(uintptr_t)vm_ptr;
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    bool ok = od_lazy_init(env);
    od_release_env(attached);
    return ok ? 1 : 0;
}

OD_EXPORT int omnidash_files_dir(uint8_t *out, size_t cap) {
    if (!out || cap == 0) return 0;
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int written = 0;
    if (od_app_ctx && od_mid_get_files && od_mid_get_abs) {
        jobject fdir = (*env)->CallObjectMethod(env, od_app_ctx, od_mid_get_files);
        if (fdir) {
            jstring s = (jstring)(*env)->CallObjectMethod(env, fdir, od_mid_get_abs);
            if (s) {
                const char *chars = (*env)->GetStringUTFChars(env, s, NULL);
                if (chars) {
                    size_t n = strlen(chars);
                    if (n > cap) n = cap;
                    memcpy(out, chars, n);
                    written = (int)n;
                    (*env)->ReleaseStringUTFChars(env, s, chars);
                }
                (*env)->DeleteLocalRef(env, s);
            }
            (*env)->DeleteLocalRef(env, fdir);
        }
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return written;
}

OD_EXPORT int omnidash_finish_activity(void) {
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_finish) {
        (*env)->CallStaticVoidMethod(env, od_cls, od_mid_finish);
        ok = (*env)->ExceptionCheck(env) ? 0 : 1;
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_pick_upload(void) {
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_pick) {
        (*env)->CallStaticVoidMethod(env, od_cls, od_mid_pick);
        ok = (*env)->ExceptionCheck(env) ? 0 : 1;
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

static char od_last_saved_name[192];

OD_EXPORT int omnidash_ui_last_download_name(uint8_t *out, size_t cap) {
    if (!out || cap == 0) return 0;
    size_t n = strlen(od_last_saved_name);
    if (n > cap) n = cap;
    if (n > 0) memcpy(out, od_last_saved_name, n);
    return (int)n;
}

OD_EXPORT int omnidash_ui_save_download(const uint8_t *name, size_t name_len, const uint8_t *data, size_t data_len) {
    if (!name || name_len == 0 || !data || data_len == 0 || data_len > (64u << 20)) return 0;
    char clean[128];
    size_t n = name_len < 100 ? name_len : 100;
    for (size_t i = 0; i < n; i++) {
        unsigned char c = name[i];
        if (c < 0x20 || c > 0x7e || c == '/' || c == '\\') c = '_';
        clean[i] = (char)c;
    }
    clean[n] = '\0';
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_save) {
        jstring jname = (*env)->NewStringUTF(env, clean);
        jbyteArray jdata = (*env)->NewByteArray(env, (jsize)data_len);
        od_last_saved_name[0] = '\0';
        if (jname && jdata) {
            (*env)->SetByteArrayRegion(env, jdata, 0, (jsize)data_len, (const jbyte *)data);
            jstring res = (jstring)(*env)->CallStaticObjectMethod(env, od_cls, od_mid_save, jname, jdata);
            ok = (res != NULL && (*env)->GetStringLength(env, res) > 0) ? 1 : 0;
            if (res && ok) {
                const char *chars = (*env)->GetStringUTFChars(env, res, NULL);
                if (chars) {
                    const char *base = strrchr(chars, '/');
                    base = base ? base + 1 : chars;
                    size_t bn = strlen(base);
                    if (bn >= sizeof(od_last_saved_name)) bn = sizeof(od_last_saved_name) - 1;
                    memcpy(od_last_saved_name, base, bn);
                    od_last_saved_name[bn] = '\0';
                    (*env)->ReleaseStringUTFChars(env, res, chars);
                }
            }
            if (res) (*env)->DeleteLocalRef(env, res);
        }
        if (jname) (*env)->DeleteLocalRef(env, jname);
        if (jdata) (*env)->DeleteLocalRef(env, jdata);
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_ui_copy_text(const uint8_t *text, size_t text_len) {
    if (!text || text_len == 0 || text_len > (256u * 1024u)) return 0;
    char *buf = (char *)malloc(text_len + 1);
    if (!buf) return 0;
    for (size_t i = 0; i < text_len; i++) {
        unsigned char c = text[i];
        // NewStringUTF cannot contain embedded NUL bytes.
        if (c == 0) c = ' ';
        buf[i] = (char)c;
    }
    buf[text_len] = '\0';
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) { free(buf); return 0; }
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_copy) {
        jstring jin = (*env)->NewStringUTF(env, buf);
        if (jin) {
            jstring res = (jstring)(*env)->CallStaticObjectMethod(env, od_cls, od_mid_copy, jin);
            ok = (res != NULL && (*env)->GetStringLength(env, res) > 0) ? 1 : 0;
            if (res) (*env)->DeleteLocalRef(env, res);
            (*env)->DeleteLocalRef(env, jin);
        }
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    free(buf);
    od_release_env(attached);
    return ok;
}

static int safe_name(const uint8_t *name, size_t nn) {
    if (!name || nn == 0 || nn > 120) return 0;
    for (size_t i = 0; i < nn; i++) {
        unsigned char c = name[i];
        if (c == '/' || c == '\\' || c < 0x20) return 0;
    }
    return 1;
}

static int make_paths(const uint8_t *dir, size_t dn, const uint8_t *name, size_t nn,
                      char *full, size_t fcap, char *tmp, size_t tcap) {
    if (!dir || dn == 0 || dn >= 420 || dir[0] != '/' || !safe_name(name, nn)) return 0;
    if (dn + nn + 8 >= fcap || dn + nn + 8 >= tcap) return 0;
    memcpy(full, dir, dn);
    size_t pos = dn;
    if (full[pos - 1] != '/') full[pos++] = '/';
    memcpy(full + pos, name, nn);
    pos += nn;
    full[pos] = '\0';
    memcpy(tmp, full, pos);
    memcpy(tmp + pos, ".tmp", 4);
    tmp[pos + 4] = '\0';
    return 1;
}

OD_EXPORT int omnidash_file_write(const uint8_t *dir, size_t dn, const uint8_t *name, size_t nn,
                                  const uint8_t *data, size_t len) {
    char full[700], tmp[700];
    if (!make_paths(dir, dn, name, nn, full, sizeof(full), tmp, sizeof(tmp))) return -1;
    int fd = open(tmp, O_WRONLY | O_CREAT | O_TRUNC | O_CLOEXEC, 0600);
    if (fd < 0) return -1;
    size_t off = 0;
    while (off < len) {
        ssize_t w = write(fd, data + off, len - off);
        if (w < 0 && errno == EINTR) continue;
        if (w <= 0) {
            close(fd);
            unlink(tmp);
            return -1;
        }
        off += (size_t)w;
    }
    if (close(fd) != 0) {
        unlink(tmp);
        return -1;
    }
    if (rename(tmp, full) != 0) {
        unlink(tmp);
        return -1;
    }
    return (int)len;
}

OD_EXPORT int omnidash_file_read(const uint8_t *dir, size_t dn, const uint8_t *name, size_t nn,
                                 uint8_t *out, size_t cap) {
    char full[700], tmp[700];
    if (!make_paths(dir, dn, name, nn, full, sizeof(full), tmp, sizeof(tmp))) return -1;
    int fd = open(full, O_RDONLY | O_CLOEXEC);
    if (fd < 0) return -1;
    size_t total = 0;
    while (total < cap) {
        ssize_t r = read(fd, out + total, cap - total);
        if (r < 0 && errno == EINTR) continue;
        if (r < 0) {
            close(fd);
            return -1;
        }
        if (r == 0) break;
        total += (size_t)r;
    }
    close(fd);
    return (int)total;
}

OD_EXPORT int64_t omnidash_file_size(const uint8_t *dir, size_t dn, const uint8_t *name, size_t nn) {
    char full[700], tmp[700];
    if (!make_paths(dir, dn, name, nn, full, sizeof(full), tmp, sizeof(tmp))) return -1;
    struct stat st;
    if (stat(full, &st) != 0) return -1;
    return (int64_t)st.st_size;
}

OD_EXPORT int omnidash_net_connect(uint32_t ip, uint16_t port, int timeout_ms) {
    int fd = socket(AF_INET, SOCK_STREAM, 0);
    if (fd < 0) return -1;
    int flags = fcntl(fd, F_GETFL, 0);
    if (flags >= 0) fcntl(fd, F_SETFL, flags | O_NONBLOCK);
    int one = 1;
    setsockopt(fd, IPPROTO_TCP, TCP_NODELAY, &one, sizeof(one));
    int buf = 512 * 1024;
    setsockopt(fd, SOL_SOCKET, SO_RCVBUF, &buf, sizeof(buf));
    setsockopt(fd, SOL_SOCKET, SO_SNDBUF, &buf, sizeof(buf));

    struct sockaddr_in addr;
    memset(&addr, 0, sizeof(addr));
    addr.sin_family = AF_INET;
    addr.sin_port = htons(port);
    addr.sin_addr.s_addr = htonl(ip);

    int rc = connect(fd, (struct sockaddr *)&addr, sizeof(addr));
    if (rc == 0) return fd;
    if (errno != EINPROGRESS) {
        close(fd);
        return -1;
    }
    struct pollfd pfd;
    pfd.fd = fd;
    pfd.events = POLLOUT;
    pfd.revents = 0;
    int pr = poll(&pfd, 1, timeout_ms > 0 ? timeout_ms : 1000);
    if (pr <= 0) {
        close(fd);
        return -1;
    }
    int err = 0;
    socklen_t el = sizeof(err);
    if (getsockopt(fd, SOL_SOCKET, SO_ERROR, &err, &el) != 0 || err != 0) {
        close(fd);
        return -1;
    }
    return fd;
}

OD_EXPORT int omnidash_net_send(int fd, const uint8_t *p, size_t n) {
    if (fd < 0 || !p || n == 0) return -1;
    ssize_t r = send(fd, p, n, MSG_NOSIGNAL);
    if (r >= 0) return (int)r;
    if (errno == EAGAIN || errno == EWOULDBLOCK || errno == EINTR) return 0;
    return -1;
}

OD_EXPORT int omnidash_net_recv(int fd, uint8_t *p, size_t cap) {
    if (fd < 0 || !p || cap == 0) return -1;
    ssize_t r = recv(fd, p, cap, 0);
    if (r > 0) return (int)r;
    if (r == 0) return 0;
    if (errno == EAGAIN || errno == EWOULDBLOCK || errno == EINTR) return -2;
    return -1;
}

OD_EXPORT int omnidash_net_close(int fd) {
    if (fd >= 0) close(fd);
    return 0;
}

// Used only by our upload-only Window wrapper (ShellCore.adopt_host) so
// Window.upload_image sees a non-zero host handle on a headless ui.android.Surface.
// Never paired with Window.close or presentation; just borrows the token number.
OD_EXPORT uint64_t blood_ui_adopt(uint64_t host) {
    return host;
}

// --- QR scanner, haptics and LAN helper discovery (OmniDash additions) ---

OD_EXPORT int omnidash_qr_start(const uint8_t *p, size_t n) {
    if (!p || n == 0) return 0;
    char tmp[1536];
    size_t k = n < sizeof(tmp) - 1 ? n : sizeof(tmp) - 1;
    memcpy(tmp, p, k);
    tmp[k] = '\0';
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_qr_start) {
        jstring s = (*env)->NewStringUTF(env, tmp);
        if (s) {
            (*env)->CallStaticVoidMethod(env, od_cls, od_mid_qr_start, s);
            (*env)->DeleteLocalRef(env, s);
            ok = (*env)->ExceptionCheck(env) ? 0 : 1;
        }
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_qr_stop(void) {
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_qr_stop) {
        (*env)->CallStaticVoidMethod(env, od_cls, od_mid_qr_stop);
        ok = (*env)->ExceptionCheck(env) ? 0 : 1;
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_qr_pick(void) {
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_qr_pick) {
        (*env)->CallStaticVoidMethod(env, od_cls, od_mid_qr_pick);
        ok = (*env)->ExceptionCheck(env) ? 0 : 1;
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_haptic(int ok) {
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    if (od_cls && od_mid_haptic) {
        (*env)->CallStaticVoidMethod(env, od_cls, od_mid_haptic, (jint)(ok != 0 ? 1 : 0));
    }
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionClear(env);
        ok = 0;
    } else {
        ok = 1;
    }
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_update_start(const uint8_t *url, size_t url_len, const uint8_t *sha, size_t sha_len,
                                   const uint8_t *sig_url, size_t sig_len, int64_t expected_size) {
    if (!url || url_len == 0 || url_len > 4096 || !sha || sha_len == 0 || sha_len > 128 ||
        !sig_url || sig_len == 0 || sig_len > 4096) return 0;
    char u[4097], h[129], s[4097];
    memcpy(u, url, url_len); u[url_len] = '\0';
    memcpy(h, sha, sha_len); h[sha_len] = '\0';
    memcpy(s, sig_url, sig_len); s[sig_len] = '\0';
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_upd_start) {
        jstring ju = (*env)->NewStringUTF(env, u);
        jstring jh = (*env)->NewStringUTF(env, h);
        jstring js = (*env)->NewStringUTF(env, s);
        if (ju && jh && js) {
            (*env)->CallStaticVoidMethod(env, od_cls, od_mid_upd_start, ju, jh, js, (jlong)expected_size);
            ok = (*env)->ExceptionCheck(env) ? 0 : 1;
        }
        if (ju) (*env)->DeleteLocalRef(env, ju);
        if (jh) (*env)->DeleteLocalRef(env, jh);
        if (js) (*env)->DeleteLocalRef(env, js);
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_update_github_check(void) {
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_upd_gh_check) {
        (*env)->CallStaticVoidMethod(env, od_cls, od_mid_upd_gh_check);
        ok = (*env)->ExceptionCheck(env) ? 0 : 1;
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_update_cancel(void) {
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_upd_cancel) {
        (*env)->CallStaticVoidMethod(env, od_cls, od_mid_upd_cancel);
        ok = (*env)->ExceptionCheck(env) ? 0 : 1;
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

OD_EXPORT int omnidash_update_install(const uint8_t *path, size_t path_len) {
    if (!path || path_len == 0 || path_len > 1024) return 0;
    char p[1025];
    memcpy(p, path, path_len); p[path_len] = '\0';
    int attached = 0;
    JNIEnv *env = od_env(&attached);
    if (!env) return 0;
    od_lazy_init(env);
    int ok = 0;
    if (od_cls && od_mid_upd_install) {
        jstring jp = (*env)->NewStringUTF(env, p);
        if (jp) {
            jboolean r = (*env)->CallStaticBooleanMethod(env, od_cls, od_mid_upd_install, jp);
            (*env)->DeleteLocalRef(env, jp);
            ok = (*env)->ExceptionCheck(env) ? 0 : (r ? 1 : 0);
        }
    }
    if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
    od_release_env(attached);
    return ok;
}

// Non-blocking single-shot listen for the helper's UDP broadcast
// "OMNI360-HELPER <proto> <httpPort> <id> <name>" on port 36060.
// Writes "<sender_ip>:<port>" to out and returns its length, 0 if none arrived,
// or -1 on socket error. The socket is closed before returning.
OD_EXPORT int omnidash_udp_discover(uint8_t *out, size_t cap) {
    if (!out || cap < 16) return -1;
    int fd = socket(AF_INET, SOCK_DGRAM, 0);
    if (fd < 0) return -1;
    int yes = 1;
    setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, &yes, sizeof(yes));
    int fl = fcntl(fd, F_GETFL, 0);
    if (fl >= 0) fcntl(fd, F_SETFL, fl | O_NONBLOCK);

    struct sockaddr_in addr;
    memset(&addr, 0, sizeof(addr));
    addr.sin_family = AF_INET;
    addr.sin_port = htons(36060);
    addr.sin_addr.s_addr = htonl(INADDR_ANY);
    if (bind(fd, (struct sockaddr *)&addr, sizeof(addr)) != 0) {
        close(fd);
        return -1;
    }

    struct pollfd pfd;
    pfd.fd = fd;
    pfd.events = POLLIN;
    pfd.revents = 0;
    int found = 0;
    for (int i = 0; i < 8 && poll(&pfd, 1, 0) > 0; i++) {
        char buf[512];
        struct sockaddr_in from;
        memset(&from, 0, sizeof(from));
        socklen_t flen = sizeof(from);
        ssize_t n = recvfrom(fd, buf, sizeof(buf) - 1, 0, (struct sockaddr *)&from, &flen);
        if (n <= 0) break;
        buf[n] = '\0';
        if (strncmp(buf, "OMNI360-HELPER ", 15) != 0) continue;
        const char *p = buf + 15;
        while (*p && *p != ' ') p++;
        while (*p == ' ') p++;
        long port = 0;
        while (*p >= '0' && *p <= '9') {
            port = port * 10 + (*p - '0');
            p++;
            if (port > 65535) break;
        }
        if (port <= 0 || port > 65535) continue;
        const unsigned char *ipb = (const unsigned char *)&from.sin_addr.s_addr;
        int len = snprintf((char *)out, cap, "%u.%u.%u.%u:%ld", ipb[0], ipb[1], ipb[2], ipb[3], port);
        if (len > 0 && (size_t)len < cap) found = len;
        break;
    }
    close(fd);
    return found;
}
