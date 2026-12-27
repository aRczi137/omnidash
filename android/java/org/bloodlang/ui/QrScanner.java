package org.bloodlang.ui;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.InvertedLuminanceSource;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Camera2 + ZXing QR scanner shown as a native overlay above BloodView.
 * Blood only sees postEvent results:
 *   24 = decoded QR text, 23 = scanner closed/cancelled, 26 = scanner/camera error.
 * Camera callbacks run on a single HandlerThread; decoding happens there too.
 */
final class QrScanner {
    static final int REQ_CAMERA_PERMISSION = 4244;

    private final OmnidashActivity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final QRCodeReader qrReader = new QRCodeReader();

    private FrameLayout overlay;
    private TextureView texture;
    private FinderView finder;
    private String[] labels;

    private HandlerThread thread;
    private Handler bg;
    private CameraDevice camera;
    private CameraCaptureSession session;
    private ImageReader imageReader;
    private Size previewSize;
    private int sensorOrientation = 90;
    private volatile boolean closed = true;
    private long lastDecodeMs;

    QrScanner(OmnidashActivity a) {
        this.activity = a;
    }

    boolean isShowing() {
        return overlay != null;
    }

    void start(String joinedLabels) {
        hideKeyboard();
        if (isShowing()) return;
        String[] parts = joinedLabels != null ? joinedLabels.split("\n", -1) : new String[0];
        labels = new String[5];
        for (int i = 0; i < 5; i++) labels[i] = i < parts.length ? parts[i] : "";

        if (activity.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            try {
                activity.requestPermissions(new String[] { Manifest.permission.CAMERA }, REQ_CAMERA_PERMISSION);
            } catch (Throwable t) {
                String msg = labels[4];
                close(false);
                activity.postToBlood(26, msg);
            }
            return;
        }
        try {
            openOverlayAndCamera();
        } catch (Throwable t) {
            close(false);
            activity.postToBlood(28, "");
        }
    }

    void onPermissionsResult(int[] grantResults) {
        if (grantResults != null && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (!isShowing() && labels != null) openOverlayAndCamera();
        } else {
            String msg = labels != null ? labels[4] : "";
            close(false);
            activity.postToBlood(26, msg);
        }
    }

    private void hideKeyboard() {
        try {
            View v = activity.getCurrentFocus();
            if (v == null) v = activity.findViewById(android.R.id.content);
            if (v != null) {
                InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
            }
        } catch (Throwable ignored) {
        }
    }

    private TextView makeButton(String text, int bgColor, int borderColor) {
        float d = activity.getResources().getDisplayMetrics().density;
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(14f);
        tv.setTextColor(Color.WHITE);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setPadding((int) (12 * d), 0, (int) (12 * d), 0);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(14f * d);
        gd.setStroke((int) Math.max(1, d), borderColor);
        tv.setBackground(gd);
        return tv;
    }

    private void openOverlayAndCamera() {
        String[] keepLabels = labels;
        close(false);
        labels = keepLabels != null ? keepLabels : new String[] { "", "", "", "", "" };
        closed = false;
        float d = activity.getResources().getDisplayMetrics().density;

        FrameLayout root = new FrameLayout(activity);
        root.setBackgroundColor(Color.rgb(0x16, 0x16, 0x16));
        root.setClickable(true);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.requestFocus();

        TextureView tv = new TextureView(activity);
        root.addView(tv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FinderView fv = new FinderView(activity, labels != null ? labels[0] : "", labels != null ? labels[1] : "");
        root.addView(fv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);

        TextView galleryBtn = makeButton(labels[2], 0xFF272727, 0xFF3A3A3A);
        galleryBtn.setOnClickListener(v -> {
            close(false);
            activity.pickQrImageFromUser();
        });
        LinearLayout.LayoutParams lpG = new LinearLayout.LayoutParams(0, (int) (48 * d), 1f);
        lpG.setMargins(0, 0, (int) (6 * d), 0);
        bar.addView(galleryBtn, lpG);

        TextView cancelBtn = makeButton(labels[3], 0xFF2A1E1E, 0xFF5A3532);
        cancelBtn.setOnClickListener(v -> close(true));
        LinearLayout.LayoutParams lpC = new LinearLayout.LayoutParams(0, (int) (48 * d), 1f);
        lpC.setMargins((int) (6 * d), 0, 0, 0);
        bar.addView(cancelBtn, lpC);

        FrameLayout.LayoutParams lpBar = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        lpBar.leftMargin = (int) (20 * d);
        lpBar.rightMargin = (int) (20 * d);
        lpBar.bottomMargin = (int) (28 * d);
        root.addView(bar, lpBar);

        BloodView bv = activity.getBloodView();
        bv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay = root;
        texture = tv;
        finder = fv;

        tv.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                configureTransform(w, h);
                openCamera(st);
            }
            @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {
                configureTransform(w, h);
            }
            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
                return true;
            }
            @Override public void onSurfaceTextureUpdated(SurfaceTexture st) { }
        });

        thread = new HandlerThread("omnidash-qr");
        thread.start();
        bg = new Handler(thread.getLooper());

        if (tv.isAvailable()) {
            configureTransform(tv.getWidth(), tv.getHeight());
            openCamera(tv.getSurfaceTexture());
        }
    }

    private void configureTransform(int viewWidth, int viewHeight) {
        TextureView tv = texture;
        Size ps = previewSize;
        if (tv == null || ps == null || viewWidth == 0 || viewHeight == 0) return;
        float bw = ps.getWidth(), bh = ps.getHeight();
        float deg = sensorOrientation;
        Matrix m = new Matrix();
        m.postRotate(deg, bw * 0.5f, bh * 0.5f);
        float dispW = (sensorOrientation % 180 == 0) ? bw : bh;
        float dispH = (sensorOrientation % 180 == 0) ? bh : bw;
        float scale = Math.max((float) viewWidth / dispW, (float) viewHeight / dispH);
        m.postScale(scale, scale, bw * 0.5f, bh * 0.5f);
        m.postTranslate(viewWidth * 0.5f - bw * 0.5f, viewHeight * 0.5f - bh * 0.5f);
        tv.setTransform(m);
    }

    private void openCamera(SurfaceTexture surfaceTexture) {
        if (closed || surfaceTexture == null) return;
        try {
            CameraManager cm = (CameraManager) activity.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) throw new IllegalStateException("no CameraManager");
            String id = null;
            CameraCharacteristics chars = null;
            String firstId = null;
            for (String cid : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(cid);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (firstId == null) firstId = cid;
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    id = cid;
                    chars = cc;
                    break;
                }
            }
            if (id == null) {
                id = firstId;
                if (id != null) chars = cm.getCameraCharacteristics(id);
            }
            if (id == null || chars == null) throw new IllegalStateException("no camera");

            Integer so = chars.get(CameraCharacteristics.SENSOR_ORIENTATION);
            sensorOrientation = so != null ? so : 90;
            StreamConfigurationMap map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map == null) throw new IllegalStateException("no stream map");

            previewSize = pickPreviewSize(map.getOutputSizes(SurfaceTexture.class));
            Size yuvSize = pickYuvSize(map.getOutputSizes(android.graphics.ImageFormat.YUV_420_888));
            if (previewSize == null || yuvSize == null) throw new IllegalStateException("no preview size");

            surfaceTexture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
            imageReader = ImageReader.newInstance(yuvSize.getWidth(), yuvSize.getHeight(), android.graphics.ImageFormat.YUV_420_888, 2);
            imageReader.setOnImageAvailableListener(reader -> onImageAvailable(reader), bg);

            cm.openCamera(id, new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice device) {
                    if (closed) {
                        device.close();
                        return;
                    }
                    camera = device;
                    createSession(device, surfaceTexture);
                }
                @Override public void onDisconnected(CameraDevice device) {
                    device.close();
                    failScanner("camera disconnected");
                }
                @Override public void onError(CameraDevice device, int error) {
                    device.close();
                    failScanner("camera error " + error);
                }
            }, bg);
        } catch (SecurityException se) {
            failScanner(labels != null ? labels[4] : "camera permission");
        } catch (Throwable t) {
            failScanner("camera open failed");
        }
    }

    private void failScanner(String msg) {
        main.post(() -> {
            String permMsg = labels != null ? labels[4] : "";
            close(false);
            if (!permMsg.isEmpty() && msg != null && msg.equals(permMsg)) {
                activity.postToBlood(26, permMsg);
            } else {
                activity.postToBlood(28, "");
            }
        });
    }

    private Size pickPreviewSize(Size[] sizes) {
        if (sizes == null || sizes.length == 0) return null;
        int vw = texture != null && texture.getWidth() > 0 ? texture.getWidth() : 1080;
        int vh = texture != null && texture.getHeight() > 0 ? texture.getHeight() : 2400;
        float target = (float) vw / vh; // portrait width/height after 90-degree rotation
        Size best = null;
        double bestScore = 1e9;
        for (Size s : sizes) {
            if (s.getWidth() > 1920 || s.getHeight() > 1920) continue;
            float aspect = (float) s.getHeight() / s.getWidth();
            double score = Math.abs(aspect - target) + (s.getWidth() * s.getHeight() < 640 * 480 ? 10 : 0);
            if (score < bestScore) {
                bestScore = score;
                best = s;
            }
        }
        return best != null ? best : sizes[0];
    }

    private Size pickYuvSize(Size[] sizes) {
        if (sizes == null || sizes.length == 0) return null;
        Size best = null;
        for (Size s : sizes) {
            int w = s.getWidth(), h = s.getHeight();
            if (w >= 960 && w <= 1600 && h >= 540 && h <= 1200) {
                if (best == null || w * h < best.getWidth() * best.getHeight()) best = s;
            }
        }
        if (best != null) return best;
        for (Size s : sizes) {
            if (s.getWidth() <= 1280 && (best == null || s.getWidth() > best.getWidth())) best = s;
        }
        return best != null ? best : sizes[0];
    }

    private void createSession(CameraDevice device, SurfaceTexture st) {
        try {
            final Surface previewSurface = new Surface(st);
            final ImageReader ir = imageReader;
            List<Surface> targets = Arrays.asList(previewSurface, ir.getSurface());
            device.createCaptureSession(targets, new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession s) {
                    if (closed) {
                        s.close();
                        return;
                    }
                    session = s;
                    try {
                        CaptureRequest.Builder b = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                        b.addTarget(previewSurface);
                        b.addTarget(ir.getSurface());
                        b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                        b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
                        s.setRepeatingRequest(b.build(), null, bg);
                    } catch (Throwable t) {
                        failScanner("capture request failed");
                    }
                }
                @Override public void onConfigureFailed(CameraCaptureSession s) {
                    failScanner("capture session failed");
                }
            }, bg);
        } catch (Throwable t) {
            failScanner("session create failed");
        }
    }

    private void onImageAvailable(ImageReader r) {
        Image img = null;
        try {
            if (closed) return;
            img = r.acquireLatestImage();
            if (img == null) return;
            long now = SystemClock.uptimeMillis();
            if (now - lastDecodeMs < 140L) return;
            lastDecodeMs = now;

            int w = img.getWidth(), h = img.getHeight();
            byte[] y = extractLuma(img, w, h);
            if (y == null) return;

            Map<DecodeHintType, Object> hints = Collections.singletonMap(
                    DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
            Result result = tryDecode(new PlanarYUVLuminanceSource(y, w, h, 0, 0, w, h, false), hints);
            if (result == null || result.getText() == null || result.getText().isEmpty()) return;

            final String text = result.getText();
            main.post(() -> {
                if (closed) return;
                close(false);
                activity.performResultHaptic(true);
                activity.postToBlood(24, text);
            });
        } catch (Throwable ignored) {
        } finally {
            if (img != null) {
                try { img.close(); } catch (Throwable ignored) { }
            }
        }
    }

    private static Result tryDecode(com.google.zxing.LuminanceSource src, Map<DecodeHintType, Object> hints) {
        try {
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(src)), hints);
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] extractLuma(Image img, int w, int h) {
        try {
            Image.Plane plane = img.getPlanes()[0];
            ByteBuffer buf = plane.getBuffer();
            int rowStride = plane.getRowStride();
            int pixelStride = plane.getPixelStride();
            byte[] out = new byte[w * h];
            if (pixelStride == 1 && rowStride == w && buf.remaining() >= w * h) {
                buf.get(out, 0, w * h);
                return out;
            }
            byte[] row = new byte[rowStride];
            for (int y = 0; y < h; y++) {
                int pos = y * rowStride;
                if (pos >= buf.limit()) break;
                buf.position(pos);
                int avail = Math.min(rowStride, buf.remaining());
                buf.get(row, 0, avail);
                if (pixelStride == 1) {
                    int n = Math.min(w, avail);
                    System.arraycopy(row, 0, out, y * w, n);
                } else {
                    for (int x = 0; x < w; x++) {
                        int idx = x * pixelStride;
                        if (idx >= avail) break;
                        out[y * w + x] = row[idx];
                    }
                }
            }
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    void close(boolean notifyBlood) {
        closed = true;
        try { if (session != null) session.close(); } catch (Throwable ignored) { }
        session = null;
        try { if (camera != null) camera.close(); } catch (Throwable ignored) { }
        camera = null;
        try { if (imageReader != null) imageReader.close(); } catch (Throwable ignored) { }
        imageReader = null;
        HandlerThread t = thread;
        thread = null;
        bg = null;
        if (t != null) {
            try { t.quitSafely(); } catch (Throwable ignored) { }
        }
        if (overlay != null) {
            try {
                ViewGroup parent = (ViewGroup) overlay.getParent();
                if (parent != null) parent.removeView(overlay);
            } catch (Throwable ignored) { }
        }
        overlay = null;
        texture = null;
        finder = null;
        labels = null;
        if (notifyBlood) activity.postToBlood(23, null);
    }

    // --- Gallery QR decoding (no camera permission needed) ---

    static String decodeImageUri(Context ctx, Uri uri) {
        try {
            ContentResolver cr = ctx.getContentResolver();
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in1 = cr.openInputStream(uri);
            if (in1 == null) return null;
            try { BitmapFactory.decodeStream(in1, null, bounds); } finally { in1.close(); }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / (opts.inSampleSize * 2) > 1600
                    && opts.inSampleSize < 32) {
                opts.inSampleSize *= 2;
            }
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            InputStream in2 = cr.openInputStream(uri);
            if (in2 == null) return null;
            Bitmap bmp;
            try { bmp = BitmapFactory.decodeStream(in2, null, opts); } finally { in2.close(); }
            if (bmp == null) return null;

            int w = bmp.getWidth(), h = bmp.getHeight();
            int[] pixels = new int[w * h];
            bmp.getPixels(pixels, 0, w, 0, 0, w, h);
            bmp.recycle();

            Map<DecodeHintType, Object> hints = new java.util.HashMap<>();
            hints.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);

            // 0 degrees normal and inverted first.
            RGBLuminanceSource base = new RGBLuminanceSource(w, h, pixels);
            Result r = tryDecode(base, hints);
            if (r == null) r = tryDecode(new InvertedLuminanceSource(base), hints);
            if (r != null && r.getText() != null && !r.getText().isEmpty()) return r.getText();

            // Rotations 90, 180, 270 in case of EXIF orientation.
            int cw = w, ch = h;
            int[] cur = pixels;
            for (int rot = 0; rot < 3; rot++) {
                int[] next = rotate90(cur, cw, ch);
                cur = next;
                int tmp = cw; cw = ch; ch = tmp;
                r = tryDecode(new RGBLuminanceSource(cw, ch, cur), hints);
                if (r != null && r.getText() != null && !r.getText().isEmpty()) return r.getText();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static int[] rotate90(int[] src, int w, int h) {
        int[] dst = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                dst[x * h + (h - 1 - y)] = src[y * w + x];
            }
        }
        return dst;
    }

    // --- Viewfinder overlay ---

    private static final class FinderView extends View {
        private final String title;
        private final String hint;
        private final float d;
        private final Paint scrim = new Paint();
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint corner = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint scan = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint scanGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FinderView(Context ctx, String title, String hint) {
            super(ctx);
            this.title = title != null ? title : "";
            this.hint = hint != null ? hint : "";
            this.d = ctx.getResources().getDisplayMetrics().density;
            scrim.setColor(0xB8101412);
            scrim.setStyle(Paint.Style.FILL);

            rim.setColor(0x5574D874);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(1.5f * d);

            corner.setColor(0xFF74D874);
            corner.setStyle(Paint.Style.STROKE);
            corner.setStrokeWidth(4f * d);
            corner.setStrokeCap(Paint.Cap.ROUND);

            scan.setColor(0xCC9BD88F);
            scan.setStrokeWidth(2f * d);
            scanGlow.setColor(0x339BD88F);
            scanGlow.setStrokeWidth(12f * d);

            titlePaint.setColor(0xFFF5F5F5);
            titlePaint.setTextSize(19f * d);
            titlePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            titlePaint.setTextAlign(Paint.Align.CENTER);

            hintPaint.setColor(0xFFD0D0D0);
            hintPaint.setTextSize(13.5f * d);
            hintPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            hintPaint.setTextAlign(Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float size = Math.min(w * 0.72f, 290f * d);
            float left = (w - size) * 0.5f;
            float top = h * 0.45f - size * 0.5f;
            float right = left + size;
            float bottom = top + size;
            float rr = 22f * d;

            // Scrim in four rects around the cutout (works identically on GPU and CPU).
            canvas.drawRect(0, 0, w, top, scrim);
            canvas.drawRect(0, bottom, w, h, scrim);
            canvas.drawRect(0, top, left, bottom, scrim);
            canvas.drawRect(right, top, w, bottom, scrim);

            canvas.drawRoundRect(new RectF(left, top, right, bottom), rr, rr, rim);

            // Corner brackets.
            float cl = 34f * d;
            float cw = 3.5f * d;
            // top-left
            canvas.drawLine(left, top + rr + cl * 0.6f, left, top + rr, corner);
            canvas.drawLine(left, top + rr, left + rr * 0.6f, top, corner);
            canvas.drawLine(left + rr * 0.6f, top, left + cl, top, corner);
            // top-right
            canvas.drawLine(right - cl, top, right - rr * 0.6f, top, corner);
            canvas.drawLine(right - rr * 0.6f, top, right, top + rr, corner);
            canvas.drawLine(right, top + rr, right, top + rr + cl * 0.6f, corner);
            // bottom-left
            canvas.drawLine(left, bottom - rr - cl * 0.6f, left, bottom - rr, corner);
            canvas.drawLine(left, bottom - rr, left + rr * 0.6f, bottom, corner);
            canvas.drawLine(left + rr * 0.6f, bottom, left + cl, bottom, corner);
            // bottom-right
            canvas.drawLine(right - cl, bottom, right - rr * 0.6f, bottom, corner);
            canvas.drawLine(right - rr * 0.6f, bottom, right, bottom - rr, corner);
            canvas.drawLine(right, bottom - rr, right, bottom - rr - cl * 0.6f, corner);

            // Smooth ping-pong scan line (never jumps at cycle wrap).
            float phase = (SystemClock.uptimeMillis() % 2400L) / 2400f;
            float tri = phase < 0.5f ? phase * 2f : (1f - phase) * 2f;
            float ly = top + 18f * d + tri * (size - 36f * d);
            canvas.drawLine(left + 18f * d, ly, right - 18f * d, ly, scanGlow);
            canvas.drawLine(left + 20f * d, ly, right - 20f * d, ly, scan);

            drawWrapped(canvas, title, w * 0.5f, top - 52f * d, w - 56f * d, titlePaint, 24f * d);
            drawWrapped(canvas, hint, w * 0.5f, bottom + 40f * d, w - 64f * d, hintPaint, 20f * d);

            if (isShown()) postInvalidateOnAnimation();
        }

        private static void drawWrapped(Canvas c, String text, float cx, float y, float maxW, Paint p, float lineH) {
            if (text == null || text.isEmpty()) return;
            float cy = y;
            for (String para : text.split("\n")) {
                String s = para;
                while (s.length() > 0) {
                    int n = p.breakText(s, true, maxW, null);
                    if (n <= 0) n = 1;
                    c.drawText(s.substring(0, n), cx, cy, p);
                    s = s.substring(n).trim();
                    cy += lineH;
                    if (cy > y + lineH * 4) return;
                }
            }
        }
    }
}
