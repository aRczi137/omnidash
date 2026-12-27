package org.bloodlang.ui;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Read-only ContentProvider exposing only verified APK files inside this app's
 * private cache/dash_update directory to Android's package installer.
 * No androidx dependency needed in this plain javac/d8 build.
 */
public final class ApkProvider extends ContentProvider {
    private static final String APK_MIME = "application/vnd.android.package-archive";

    @Override public boolean onCreate() {
        return true;
    }

    private File resolveApk(Uri uri) throws FileNotFoundException {
        try {
            String seg = uri.getLastPathSegment();
            if (seg == null || seg.isEmpty() || !seg.endsWith(".apk")) {
                throw new FileNotFoundException("bad name");
            }
            if (!new File(seg).getName().equals(seg)) {
                throw new FileNotFoundException("bad segment");
            }
            File base = new File(getContext().getCacheDir(), "dash_update");
            File f = new File(base, seg);
            String basePath = base.getCanonicalPath() + File.separator;
            if (!f.getCanonicalPath().startsWith(basePath) || !f.isFile()) {
                throw new FileNotFoundException("outside apk cache");
            }
            return f;
        } catch (FileNotFoundException e) {
            throw e;
        } catch (Throwable t) {
            throw new FileNotFoundException("resolve failed");
        }
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode == null || !mode.contains("r")) {
            throw new FileNotFoundException("read-only");
        }
        return ParcelFileDescriptor.open(resolveApk(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) {
        return APK_MIME;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        try {
            File f = resolveApk(uri);
            String[] cols = projection == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : projection;
            MatrixCursor c = new MatrixCursor(cols, 1);
            Object[] row = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = f.getName();
                else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
            }
            c.addRow(row);
            return c;
        } catch (Throwable t) {
            return null;
        }
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
