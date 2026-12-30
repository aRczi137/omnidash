package org.bloodlang.ui;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.util.Log;
import android.os.Looper;
import android.provider.Settings;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

/**
 * Downloads OmniDash.apk straight from GitHub over HTTPS (following https-only
 * redirects to GitHub's asset CDN), verifies the detached ECDSA P-256 .sig with
 * the embedded release public key, SHA-256 and size against the release manifest
 * and the APK signing certificate, then hands a content:// Uri (ApkProvider) to
 * Android's installer.
 *
 * Events posted into Blood (BloodView EV_EXTERNAL):
 *   32: progress percent "0".."100"
 *   33: download verified and ready, text = absolute APK file path
 *   34: error code ("http", "io", "sha", "sig", "cancel", "install")
 *   35: package was replaced in place, text = installed versionName
 */
final class ApkUpdater {
    private final OmnidashActivity activity;
    private final Handler main;
    private final Object lock = new Object();

    private Thread worker;
    private volatile boolean cancelled;

    private String pendingInstallPath;
    private boolean waitingInstallPermission;
    private long lastSeenVersionCode = -1L;

    ApkUpdater(OmnidashActivity a) {
        this.activity = a;
        this.main = new Handler(Looper.getMainLooper());
        this.lastSeenVersionCode = currentVersionCode();
    }

    private long currentVersionCode() {
        try {
            PackageInfo pi = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Throwable t) {
            return -1L;
        }
    }

    private void postEvent(final int code, final String text) {
        main.post(() -> activity.postToBlood(code, text));
    }

    private static final long MAX_APK_BYTES = 256L * 1024L * 1024L;

    void start(String url, String sha256Hex, String sigUrl, long expectedSize) {
        if (url == null || url.isEmpty() || sigUrl == null || sigUrl.isEmpty()) {
            postEvent(34, "io");
            return;
        }
        final String cleanSha = sha256Hex == null ? "" : sha256Hex.trim().toLowerCase(Locale.US);
        cancel();

        synchronized (lock) {
            cancelled = false;
            Thread t = new Thread(() -> runDownload(url, cleanSha, sigUrl, expectedSize), "omnidash-apk-dl");
            t.setDaemon(true);
            worker = t;
            t.start();
        }
    }

    void cancel() {
        synchronized (lock) {
            cancelled = true;
            Thread t = worker;
            if (t != null) {
                t.interrupt();
            }
            worker = null;
        }
    }

    private void cleanupOldApks(File dir, File keep) {
        File[] files = dir.listFiles();
        if (files == null) return;
        long now = System.currentTimeMillis();
        for (File f : files) {
            String n = f.getName();
            if (n.endsWith(".part") || (n.endsWith(".apk") && (keep == null || !f.equals(keep)))) {
                try {
                    // Keep freshly written .apk files younger than 1h (e.g. just handed to installer),
                    // remove stale ones from earlier attempts.
                    if (n.endsWith(".part") || now - f.lastModified() > 3600_000L) {
                        f.delete();
                    }
                } catch (Throwable ignored) { }
            }
        }
    }

    private boolean matchesOwnSigningCert(File apkFile) {
        try {
            PackageManager pm = activity.getPackageManager();
            PackageInfo own = pm.getPackageInfo(activity.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
            PackageInfo arch = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
            if (own == null || arch == null || own.signingInfo == null || arch.signingInfo == null) return false;
            if (own.signingInfo.hasMultipleSigners() || arch.signingInfo.hasMultipleSigners()) return false;
            android.content.pm.Signature[] ownSigners = own.signingInfo.getApkContentsSigners();
            android.content.pm.Signature[] archSigners = arch.signingInfo.getApkContentsSigners();
            if (ownSigners == null || archSigners == null || ownSigners.length != 1 || archSigners.length != 1) return false;
            return Arrays.equals(ownSigners[0].toByteArray(), archSigners[0].toByteArray());
        } catch (Throwable t) {
            return false;
        }
    }

    private void runDownload(String url, String expectedSha, String sigUrl, long expectedSize) {
        File dir = new File(activity.getCacheDir(), "dash_update");
        File partFile = null;
        HttpURLConnection conn = null;
        try {
            if (!dir.exists() && !dir.mkdirs()) {
                throw new Exception("io");
            }
            if (expectedSha.length() != 64 || !expectedSha.matches("[0-9a-f]{64}")) {
                postEvent(34, "sha");
                return;
            }
            byte[] sigDer;
            try {
                sigDer = HttpsGet.getBytes(sigUrl, 8192, "application/octet-stream", 15000, 20000, System.currentTimeMillis() + 40000L);
            } catch (Exception e) {
                Log.i("OmniDash", "apk dl sig fetch failed: " + e.getClass().getSimpleName());
                postEvent(34, cancelled ? "cancel" : "http");
                return;
            }

            cleanupOldApks(dir, null);
            String name = "OmniDash-" + System.currentTimeMillis() + ".apk";
            partFile = new File(dir, name + ".part");
            File outFile = new File(dir, name);

            conn = HttpsGet.open200(url, "application/octet-stream", 15000, 30000, Long.MAX_VALUE);

            long total = conn.getContentLengthLong();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            long done = 0L;
            long lastPost = 0L;
            int lastPct = -1;

            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(partFile);
            try {
                while (true) {
                    if (cancelled || Thread.currentThread().isInterrupted()) {
                        throw new InterruptedException();
                    }
                    int n = in.read(buf);
                    if (n < 0) break;
                    out.write(buf, 0, n);
                    md.update(buf, 0, n);
                    done += n;
                    if (done > MAX_APK_BYTES) throw new Exception("io");
                    if (total > 0L) {
                        int pct = (int) ((done * 100L) / total);
                        if (pct > 100) pct = 100;
                        long now = System.currentTimeMillis();
                        if (pct != lastPct && (pct == 100 || now - lastPost >= 180L)) {
                            lastPct = pct;
                            lastPost = now;
                            postEvent(32, String.valueOf(pct));
                        }
                    }
                }
                out.flush();
                out.getFD().sync();
            } finally {
                try { out.close(); } catch (Throwable ignored) { }
                try { in.close(); } catch (Throwable ignored) { }
            }

            if (cancelled) throw new InterruptedException();
            if (total >= 0L && done != total) throw new Exception("io");
            if (done <= 0L || (expectedSize > 0L && done != expectedSize)) {
                Log.i("OmniDash", "apk dl size mismatch: got " + done + " expected " + expectedSize);
                partFile.delete();
                postEvent(34, "sha");
                return;
            }

            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) {
                sb.append(String.format(Locale.US, "%02x", b & 0xff));
            }
            if (!expectedSha.equalsIgnoreCase(sb.toString())) {
                Log.i("OmniDash", "apk dl sha256 mismatch");
                partFile.delete();
                postEvent(34, "sha");
                return;
            }
            if (!ReleaseVerifier.verifySignature(partFile, sigDer)) {
                Log.i("OmniDash", "apk dl ecdsa verify failed");
                partFile.delete();
                postEvent(34, "sig");
                return;
            }

            if (outFile.exists()) outFile.delete();
            if (!partFile.renameTo(outFile)) {
                throw new Exception("io");
            }
            if (!matchesOwnSigningCert(outFile)) {
                Log.i("OmniDash", "apk dl signing cert mismatch");
                outFile.delete();
                postEvent(34, "sig");
                return;
            }
            final String finalPath = outFile.getAbsolutePath();
            postEvent(33, finalPath);
        } catch (InterruptedException ie) {
            if (partFile != null) partFile.delete();
            postEvent(34, "cancel");
        } catch (Exception e) {
            Log.i("OmniDash", "apk dl exception: " + e.getClass().getSimpleName() + " cancelled=" + cancelled);
            if (partFile != null) partFile.delete();
            postEvent(34, cancelled ? "cancel" : (e instanceof HttpsGet.HttpError ? "http" : "io"));
        } finally {
            if (conn != null) conn.disconnect();
            synchronized (lock) {
                worker = null;
            }
        }
    }

    boolean canRequestInstalls() {
        return Build.VERSION.SDK_INT < 26 || activity.getPackageManager().canRequestPackageInstalls();
    }

    // Returns true when accepted (or settings screen opened). Failures later post 34 "install".
    boolean requestInstall(final String path) {
        if (path == null || path.isEmpty()) return false;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return doRequestInstall(path);
        }
        main.post(() -> doRequestInstall(path));
        return true;
    }

    private boolean doRequestInstall(String path) {
        try {
            File f = new File(path);
            File dir = new File(activity.getCacheDir(), "dash_update");
            if (!f.isFile() || !f.getName().endsWith(".apk")) return false;
            if (!f.getCanonicalPath().startsWith(dir.getCanonicalPath() + File.separator)) return false;

            if (!canRequestInstalls()) {
                pendingInstallPath = f.getAbsolutePath();
                waitingInstallPermission = true;
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                try {
                    activity.startActivity(i);
                } catch (Throwable t) {
                    Intent fallback = new Intent(Settings.ACTION_SECURITY_SETTINGS);
                    activity.startActivity(fallback);
                }
                return true;
            }
            launchSystemInstaller(f);
            return true;
        } catch (Throwable t) {
            postEvent(34, "install");
            return false;
        }
    }

    private void launchSystemInstaller(File f) {
        String authority = activity.getPackageName() + ".apkprovider";
        Uri uri = new Uri.Builder()
                .scheme("content")
                .authority(authority)
                .appendPath(f.getName())
                .build();
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setClipData(ClipData.newRawUri("apk", uri));
        try {
            activity.startActivity(intent);
        } catch (Throwable t) {
            postEvent(34, "install");
        }
    }

    void onResume() {
        long nowVc = currentVersionCode();
        if (lastSeenVersionCode > 0L && nowVc > lastSeenVersionCode) {
            lastSeenVersionCode = nowVc;
            cleanupAfterUpdate();
            String vn = "";
            try {
                vn = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
            } catch (Throwable ignored) { }
            postEvent(35, vn);
        }

        if (waitingInstallPermission) {
            waitingInstallPermission = false;
            String p = pendingInstallPath;
            pendingInstallPath = null;
            if (p != null && canRequestInstalls()) {
                doRequestInstall(p);
            }
        }
    }

    private void cleanupAfterUpdate() {
        try {
            File dir = new File(activity.getCacheDir(), "dash_update");
            File[] files = dir.listFiles();
            if (files == null) return;
            for (File f : files) {
                if (f.getName().endsWith(".apk") || f.getName().endsWith(".part")) f.delete();
            }
        } catch (Throwable ignored) { }
    }

    void onDestroy() {
        if (activity.isFinishing()) cancel();
    }
}
