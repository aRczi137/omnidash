package org.bloodlang.ui;

import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Checks GitHub directly from the phone (no PC helper needed):
 *   1. GET api.github.com/repos/aRczi137/omnidash/releases/latest
 *   2. GET the release's omnidash-release.json manifest asset
 * Posts one JSON result to Blood via EV_EXTERNAL event code 36 shaped for ApiUpdate.
 */
final class GithubUpdateCheck {
    static final int EV_META_RESULT = 36;
    private static final String RELEASES_LATEST_URL = "https://api.github.com/repos/aRczi137/omnidash/releases/latest";
    private static final String MANIFEST_ASSET = "omnidash-release.json";
    private static final String APK_ASSET = "OmniDash.apk";
    private static final String SIG_ASSET = "OmniDash.apk.sig";
    private static final long MAX_APK_BYTES = 256L * 1024L * 1024L;
    private static final long TOTAL_DEADLINE_MS = 40000L;

    private static final AtomicBoolean running = new AtomicBoolean(false);

    private GithubUpdateCheck() {}

    static void start(final OmnidashActivity activity) {
        if (activity == null) return;
        if (!running.compareAndSet(false, true)) return;
        final Handler main = new Handler(Looper.getMainLooper());
        Thread t = new Thread(() -> {
            String out;
            try {
                out = runCheck(activity);
            } catch (Throwable e) {
                out = errorJson("offline");
            }
            running.set(false);
            final String payload = out;
            main.post(() -> activity.postToBlood(EV_META_RESULT, payload));
        }, "omnidash-github-meta");
        t.setDaemon(true);
        t.start();
    }

    static boolean isSafeTag(String tag) {
        if (tag == null || tag.isEmpty() || tag.length() > 64 || tag.contains("..")) return false;
        for (int i = 0; i < tag.length(); i++) {
            char c = tag.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '.' || c == '_' || c == '-';
            if (!ok) return false;
        }
        return true;
    }

    private static long currentVersionCode(OmnidashActivity a) {
        try {
            PackageInfo pi = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
            return pi.getLongVersionCode();
        } catch (Throwable t) {
            return 0L;
        }
    }

    private static String runCheck(OmnidashActivity activity) throws Exception {
        long deadline = System.currentTimeMillis() + TOTAL_DEADLINE_MS;
        byte[] relBytes = HttpsGet.getBytes(RELEASES_LATEST_URL, 2 * 1024 * 1024, "application/vnd.github+json", 12000, 15000, deadline);
        JSONObject rel = new JSONObject(new String(relBytes, StandardCharsets.UTF_8));
        if (rel.optBoolean("draft", true)) return errorJson("offline");

        String tag = rel.optString("tag_name", "");
        if (!isSafeTag(tag)) return errorJson("offline");
        String notes = rel.optString("body", "");
        if (notes.length() > 4000) {
            notes = notes.substring(0, 4000);
            if (notes.endsWith("\\")) notes = notes.substring(0, notes.length() - 1);
        }

        String manifestUrl = null;
        String apkUrl = null;
        String sigUrl = null;
        JSONArray assets = rel.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.optJSONObject(i);
                if (a == null) continue;
                String name = a.optString("name", "");
                String u = a.optString("browser_download_url", "");
                if (!u.startsWith("https://github.com/")) continue;
                if (MANIFEST_ASSET.equals(name)) manifestUrl = u;
                else if (APK_ASSET.equals(name)) apkUrl = u;
                else if (SIG_ASSET.equals(name)) sigUrl = u;
            }
        }
        if (manifestUrl == null || apkUrl == null || sigUrl == null) return errorJson("no_assets");

        byte[] manBytes = HttpsGet.getBytes(manifestUrl, 65536, "application/octet-stream", 12000, 15000, deadline);
        JSONObject m = new JSONObject(new String(manBytes, StandardCharsets.UTF_8));
        long vc = m.optLong("app_version_code", 0L);
        String vn = m.optString("app_version_name", "");
        long size = m.optLong("apk_size", 0L);
        String sha = m.optString("apk_sha256", "").trim().toLowerCase(Locale.US);
        if (vc <= 0L || vn.isEmpty() || vn.length() > 64 || size <= 0L || size > MAX_APK_BYTES || !sha.matches("[0-9a-f]{64}")) {
            return errorJson("bad_manifest");
        }

        String hv = m.optString("helper_version", "").trim();
        if (!hv.matches("[0-9]+\\.[0-9]+\\.[0-9]+")) hv = "";

        JSONObject out = new JSONObject();
        out.put("ok", true);
        out.put("helper_version", "");
        out.put("helper_latest", hv);
        out.put("version_code", vc);
        out.put("version_name", vn);
        out.put("tag", tag);
        out.put("notes", notes);
        out.put("size", size);
        out.put("sha256", sha);
        out.put("update_available", vc > currentVersionCode(activity));
        out.put("apk_ready", true);
        out.put("apk_downloading", false);
        out.put("checking_meta", false);
        out.put("apk_error_code", "");
        out.put("meta_error_code", "");
        return out.toString();
    }

    private static String errorJson(String code) {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("helper_version", "");
            o.put("helper_latest", "");
            o.put("version_code", 0L);
            o.put("version_name", "");
            o.put("tag", "");
            o.put("notes", "");
            o.put("size", 0L);
            o.put("sha256", "");
            o.put("update_available", false);
            o.put("apk_ready", false);
            o.put("apk_downloading", false);
            o.put("checking_meta", false);
            o.put("apk_error_code", "");
            o.put("meta_error_code", code);
            return o.toString();
        } catch (Throwable t) {
            return "{\"ok\":true,\"version_code\":0,\"apk_ready\":false,\"meta_error_code\":\"offline\"}";
        }
    }
}
