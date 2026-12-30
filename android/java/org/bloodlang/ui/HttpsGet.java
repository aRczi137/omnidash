package org.bloodlang.ui;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * Small HTTPS GET helper. Never opens plain http, follows only https redirects
 * (GitHub asset URLs redirect 302 to release-assets.githubusercontent.com), and
 * bounds every response body size.
 */
final class HttpsGet {
    static final class HttpError extends Exception {
        final int code;
        HttpError(int code) {
            super("http " + code);
            this.code = code;
        }
    }

    private HttpsGet() {}

    static HttpURLConnection open200(String url, String accept, int connectMs, int readMs, long deadlineMs) throws Exception {
        String cur = url;
        for (int hop = 0; hop <= 5; hop++) {
            URL u = new URL(cur);
            if (!"https".equals(u.getProtocol().toLowerCase(Locale.US))) {
                throw new Exception("https required");
            }
            long rem = deadlineMs == Long.MAX_VALUE ? readMs : deadlineMs - System.currentTimeMillis();
            if (rem < 250L) throw new java.net.SocketTimeoutException("deadline");
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout((int) Math.min((long) connectMs, rem));
            c.setReadTimeout((int) Math.min((long) readMs, rem));
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent", "OmniDash-Android");
            c.setRequestProperty("Connection", "close");
            if (accept != null && !accept.isEmpty()) c.setRequestProperty("Accept", accept);

            int code = c.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = c.getHeaderField("Location");
                try { c.getInputStream().close(); } catch (Throwable ignored) { }
                c.disconnect();
                if (loc == null || loc.isEmpty()) throw new HttpError(code);
                cur = new URL(u, loc).toExternalForm();
                continue;
            }
            if (code != 200) {
                try { c.getErrorStream().close(); } catch (Throwable ignored) { }
                c.disconnect();
                throw new HttpError(code);
            }
            return c;
        }
        throw new HttpError(508);
    }

    static byte[] getBytes(String url, int maxBytes, String accept, int connectMs, int readMs, long deadlineMs) throws Exception {
        HttpURLConnection c = open200(url, accept, connectMs, readMs, deadlineMs);
        try {
            long len = c.getContentLengthLong();
            if (len > maxBytes) throw new Exception("too large");
            InputStream in = c.getInputStream();
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    if (out.size() > maxBytes) throw new Exception("too large");
                }
                return out.toByteArray();
            } finally {
                try { in.close(); } catch (Throwable ignored) { }
            }
        } finally {
            c.disconnect();
        }
    }
}
