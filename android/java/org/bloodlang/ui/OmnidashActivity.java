package org.bloodlang.ui;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

public final class OmnidashActivity extends Activity {
    private static final int REQ_PICK_UPLOAD = 4242;
    private static final int REQ_PICK_QR = 4243;
    private static final int MAX_PICK_BYTES = 96 * 1024 * 1024;

    static {
        System.loadLibrary("omnidash");
    }

    public static volatile OmnidashActivity current;

    private final AtomicBoolean splashExited = new AtomicBoolean(false);
    private BloodView view;
    private Handler mainHandler;
    private Object backCallback;
    private long lastBackAtMs;
    private QrScanner qr;
    private ApkUpdater updater;

    private ApkUpdater getUpdater() {
        if (updater == null) updater = new ApkUpdater(this);
        return updater;
    }

    public static void updateStartStatic(String url, String sha256, String sigUrl, long expectedSize) {
        OmnidashActivity a = current;
        if (a != null) a.getUpdater().start(url, sha256, sigUrl, expectedSize);
    }

    public static void updateGithubCheckStatic() {
        OmnidashActivity a = current;
        if (a != null) GithubUpdateCheck.start(a);
    }

    public static void updateCancelStatic() {
        OmnidashActivity a = current;
        if (a != null) a.getUpdater().cancel();
    }

    public static boolean updateInstallStatic(String path) {
        OmnidashActivity a = current;
        return a != null && a.getUpdater().requestInstall(path);
    }

    // Gentle 2 s foreground heartbeat: wakes BloodView's frame loop (EV_EXTERNAL sets
    // FRAME flag) so wall-clock polling timers (helper status, update checks) advance
    // even when the screen is otherwise static and Choreographer would go idle.
    // Code 37 is a pure wake tick in Blood; onPause stops it completely.
    private boolean heartbeatRunning;
    private final Runnable bgHeartbeat = new Runnable() {
        @Override public void run() {
            if (!heartbeatRunning) return;
            BloodView v = view;
            if (v != null) v.postEvent(37, null);
            if (heartbeatRunning && mainHandler != null) mainHandler.postDelayed(this, 2000L);
        }
    };

    @Override protected void onResume() {
        super.onResume();
        heartbeatRunning = true;
        if (mainHandler != null) {
            mainHandler.removeCallbacks(bgHeartbeat);
            mainHandler.postDelayed(bgHeartbeat, 1500L);
        }
        if (updater != null) updater.onResume();
    }

    @Override protected void onPause() {
        heartbeatRunning = false;
        if (mainHandler != null) mainHandler.removeCallbacks(bgHeartbeat);
        super.onPause();
    }

    public String filesDirAbs() {
        return getFilesDir().getAbsolutePath();
    }

    BloodView getBloodView() {
        return view;
    }

    void postToBlood(int code, String text) {
        BloodView v = view;
        if (v == null) return;
        byte[] bytes = null;
        if (text != null) {
            try { bytes = text.getBytes("UTF-8"); } catch (Throwable ignored) { }
        }
        v.postEvent(code, bytes);
    }

    void performResultHaptic(boolean ok) {
        mainHandler.post(() -> {
            BloodView v = view;
            if (v == null) return;
            int fb;
            if (Build.VERSION.SDK_INT >= 30) {
                fb = ok ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.REJECT;
            } else {
                fb = ok ? HapticFeedbackConstants.VIRTUAL_KEY : HapticFeedbackConstants.LONG_PRESS;
            }
            try { v.performHapticFeedback(fb); } catch (Throwable ignored) { }
        });
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        w.setStatusBarColor(Color.rgb(0x16, 0x16, 0x16));
        w.setNavigationBarColor(Color.rgb(0x16, 0x16, 0x16));
        if (Build.VERSION.SDK_INT >= 29) {
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            View decor = w.getDecorView();
            int flags = decor.getSystemUiVisibility() & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            decor.setSystemUiVisibility(flags);
        }

        BloodView bloodView = new BloodView(this);
        view = bloodView;
        mainHandler = new Handler(getMainLooper());
        setContentView(bloodView);
        current = this;

        try {
            bloodView.postEvent(1, getFilesDir().getAbsolutePath().getBytes("UTF-8"));
        } catch (java.io.UnsupportedEncodingException ignored) {
        }

        final boolean hasSystemSplash = Build.VERSION.SDK_INT >= 31;
        bloodView.postEvent(3, new byte[] { (byte) (hasSystemSplash ? 1 : 0) });

        if (hasSystemSplash && Build.VERSION.SDK_INT >= 31) {
            setupSplashScreen(bloodView);
        }

        // Single deterministic Back path: BloodView's own backMode stays off, so only
        // this callback (or onBackPressed below on older Android) reaches the model.
        if (Build.VERSION.SDK_INT >= 33) {
            android.window.OnBackInvokedCallback cb = this::onBackAction;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            backCallback = cb;
        }

        handleDeepLink(getIntent(), true);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleDeepLink(intent, false);
    }

    private void handleDeepLink(Intent intent, boolean cold) {
        if (intent == null) return;
        Uri data = intent.getData();
        if (data == null) return;
        final String s = intent.getDataString();
        if (s != null && s.toLowerCase(java.util.Locale.US).startsWith("omnidash://")) {
            if (cold) {
                // On cold start BloodView's native handle is attached shortly after
                // onCreate; delivering once its surface is live avoids a dropped event.
                mainHandler.postDelayed(() -> postToBlood(25, s), 650L);
            } else {
                postToBlood(25, s);
            }
        }
    }

    private void onBackAction() {
        if (qr != null && qr.isShowing()) {
            qr.close(true);
            return;
        }
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastBackAtMs < 300L) return;
        lastBackAtMs = now;
        BloodView v = view;
        if (v != null) v.postEvent(31, null);
    }

    @Override public void onBackPressed() {
        onBackAction();
    }

    public static void finishFromNative() {
        OmnidashActivity a = current;
        if (a != null) a.runOnUiThread(a::finish);
    }

    private void setupSplashScreen(BloodView bloodView) {
        getSplashScreen().setOnExitAnimationListener(splash -> {
            if (splashExited.compareAndSet(false, true)) {
                bloodView.postEvent(11, null);
            }
            splash.animate().alpha(0f).setDuration(240L).withEndAction(() -> {
                splash.remove();
                bloodView.postEvent(12, null);
            }).start();
        });
        mainHandler.postDelayed(() -> {
            if (splashExited.compareAndSet(false, true)) {
                bloodView.postEvent(11, null);
            }
        }, 4500L);
    }

    public static String saveDownloadStatic(String name, byte[] data) {
        OmnidashActivity a = current;
        return a != null ? a.saveToDownloads(name, data) : null;
    }

    // Called from native on a Blood pump thread. Waits up to 2 s for the main thread
    // to finish setPrimaryClip and returns "ok" on success, null on failure.
    public static String copyTextStatic(final String text) {
        final OmnidashActivity a = current;
        if (a == null || text == null || text.length() > 262144) return null;
        final java.util.concurrent.atomic.AtomicBoolean ok = new java.util.concurrent.atomic.AtomicBoolean(false);
        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        final Runnable task = new Runnable() {
            @Override public void run() {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("OmniDash", text));
                        ok.set(true);
                    }
                } catch (Throwable ignored) {
                } finally {
                    latch.countDown();
                }
            }
        };
        try {
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                task.run();
            } else {
                if (a.mainHandler != null) {
                    a.mainHandler.post(task);
                } else {
                    a.runOnUiThread(task);
                }
                latch.await(2L, java.util.concurrent.TimeUnit.SECONDS);
            }
        } catch (Throwable ignored) {
        }
        return ok.get() ? "ok" : null;
    }

    public static void pickUploadStatic() {
        OmnidashActivity a = current;
        if (a != null) a.pickFileToUpload();
    }

    // --- JNI bridge targets (Blood C bridge calls these static methods) ---

    public static void qrStartStatic(String labels) {
        OmnidashActivity a = current;
        if (a == null) return;
        a.runOnUiThread(() -> {
            if (a.qr == null) a.qr = new QrScanner(a);
            a.qr.start(labels);
        });
    }

    public static void qrStopStatic() {
        OmnidashActivity a = current;
        if (a == null) return;
        a.runOnUiThread(() -> {
            if (a.qr != null) a.qr.close(false);
        });
    }

    public static void qrPickStatic() {
        OmnidashActivity a = current;
        if (a == null) return;
        a.runOnUiThread(a::pickQrImageFromUser);
    }

    public static void hapticStatic(int ok) {
        OmnidashActivity a = current;
        if (a != null) a.performResultHaptic(ok != 0);
    }

    // Called from native bridge on a worker thread. Returns non-empty message
    // path on success and null on failure.
    public String saveToDownloads(String name, byte[] data) {
        try {
            if (data == null || data.length == 0) return null;
            String baseName = name;
            if ("omnidash-screenshot.png".equals(baseName)) {
                String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss-SSS", java.util.Locale.US).format(new java.util.Date());
                baseName = "omnidash-" + stamp + ".png";
            }
            String relPath = Environment.DIRECTORY_DOWNLOADS + "/OmniDash";
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver resolver = getContentResolver();
                String finalName = uniqueDownloadName(resolver, relPath, baseName);
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, finalName);
                values.put(MediaStore.Downloads.MIME_TYPE, finalName.endsWith(".png") ? "image/png" : "application/octet-stream");
                values.put(MediaStore.Downloads.RELATIVE_PATH, relPath);
                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return null;
                OutputStream out = resolver.openOutputStream(uri);
                if (out == null) {
                    resolver.delete(uri, null, null);
                    return null;
                }
                try {
                    out.write(data);
                    out.flush();
                } finally {
                    out.close();
                }
                return relPath + "/" + finalName;
            }
            File base = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            File dir = base != null ? new File(base, "OmniDash") : getFilesDir();
            if (!dir.exists() && !dir.mkdirs()) return null;
            String finalName = baseName;
            for (int n = 1; new File(dir, finalName).exists() && n < 1000; n++) {
                int dot = baseName.lastIndexOf('.');
                finalName = dot > 0 ? baseName.substring(0, dot) + "-" + n + baseName.substring(dot) : baseName + "-" + n;
            }
            File target = new File(dir, finalName);
            FileOutputStream fos = new FileOutputStream(target);
            try {
                fos.write(data);
                fos.flush();
            } finally {
                fos.close();
            }
            return "Pobrane/OmniDash/" + finalName;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String uniqueDownloadName(ContentResolver resolver, String relPath, String baseName) {
        String candidate = baseName;
        for (int n = 1; n < 1000; n++) {
            android.database.Cursor c = null;
            boolean exists = false;
            try {
                c = resolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[]{MediaStore.Downloads._ID},
                    MediaStore.Downloads.DISPLAY_NAME + "=? AND " + MediaStore.Downloads.RELATIVE_PATH + "=?",
                    new String[]{candidate, relPath + "/"}, null);
                exists = c != null && c.getCount() > 0;
            } catch (Throwable ignored) {
            } finally {
                if (c != null) c.close();
            }
            if (!exists) return candidate;
            int dot = baseName.lastIndexOf('.');
            candidate = dot > 0 ? baseName.substring(0, dot) + "-" + n + baseName.substring(dot) : baseName + "-" + n;
        }
        return candidate;
    }

    public void pickFileToUpload() {
        runOnUiThread(() -> {
            try {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                startActivityForResult(intent, REQ_PICK_UPLOAD);
            } catch (Throwable t) {
                postToBlood(29, "picker_open");
            }
        });
    }

    void pickQrImageFromUser() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQ_PICK_QR);
        } catch (Throwable t) {
            postToBlood(29, "picker_open");
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == QrScanner.REQ_CAMERA_PERMISSION && qr != null) {
            qr.onPermissionsResult(grantResults);
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_PICK_QR) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) {
                postToBlood(23, null);
                return;
            }
            final Uri uri = data.getData();
            Thread t = new Thread(() -> {
                String text = QrScanner.decodeImageUri(getApplicationContext(), uri);
                mainHandler.post(() -> {
                    if (text != null && !text.isEmpty()) {
                        postToBlood(24, text);
                    } else {
                        postToBlood(27, "");
                    }
                });
            }, "omnidash-qr-img");
            t.start();
            return;
        }

        if (requestCode != REQ_PICK_UPLOAD) return;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (view != null) view.postEvent(22, null);
            return;
        }
        Uri uri = data.getData();
        try {
            String displayName = "upload.bin";
            Cursor c = getContentResolver().query(uri, null, null, null, null);
            if (c != null) {
                try {
                    int ix = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (ix >= 0 && c.moveToFirst()) {
                        String n = c.getString(ix);
                        if (n != null && !n.isEmpty()) displayName = n;
                    }
                } finally {
                    c.close();
                }
            }
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new java.io.IOException("open failed");
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] tmp = new byte[32768];
            int total = 0;
            int read;
            try {
                while ((read = in.read(tmp)) != -1) {
                    total += read;
                    if (total > MAX_PICK_BYTES) {
                        in.close();
                        postToBlood(29, "too_large");
                        if (view != null) view.postEvent(22, null);
                        return;
                    }
                    buf.write(tmp, 0, read);
                }
            } finally {
                in.close();
            }
            File staged = new File(getFilesDir(), "incoming_upload.bin");
            FileOutputStream fos = new FileOutputStream(staged);
            try {
                fos.write(buf.toByteArray());
                fos.flush();
            } finally {
                fos.close();
            }
            if (view != null) {
                view.postEvent(21, displayName.getBytes("UTF-8"));
            }
        } catch (Throwable t) {
            if (view != null) view.postEvent(22, null);
        }
    }

    @Override protected void onDestroy() {
        heartbeatRunning = false;
        if (mainHandler != null) mainHandler.removeCallbacks(bgHeartbeat);
        if (updater != null) updater.onDestroy();
        if (qr != null) qr.close(false);
        if (Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            try {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                        (android.window.OnBackInvokedCallback) backCallback);
            } catch (Throwable ignored) {
            }
            backCallback = null;
        }
        if (current == this) current = null;
        if (mainHandler != null) mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
