package app.morphe.extension.shared.updater;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Self-contained read-only {@link ContentProvider} exposing downloaded update
 * APKs from {@code cache/updates/} to the Android package installer.
 *
 * <p>Many target apps either lack an {@code androidx.core.content.FileProvider}
 * authority matching {@code .fileprovider}/{@code .provider} or restrict their
 * XML paths to unrelated folders (excluding {@code cache/updates/}). Declaring
 * this provider in {@code AndroidManifest.xml} under
 * {@code ${packageName}.morphe.updater.provider} guarantees every patched app can
 * hand a valid {@code content://} URI to the system installer without relying
 * on the host app's FileProvider configuration.</p>
 */
public class MorpheUpdateFileProvider extends ContentProvider {

    private static final String APK_MIME_TYPE = "application/vnd.android.package-archive";
    private static final String[] DEFAULT_PROJECTION = {
            OpenableColumns.DISPLAY_NAME,
            OpenableColumns.SIZE
    };

    static boolean isRegistered(Context context, String authority) {
        try {
            return context != null && authority != null
                    && context.getPackageManager().resolveContentProvider(authority, 0) != null;
        } catch (Exception e) {
            return false;
        }
    }

    static Uri getUriForFile(String authority, File file) {
        return new Uri.Builder()
                .scheme("content")
                .authority(authority)
                .appendPath(file.getName())
                .build();
    }

    private File resolveApkFile(Uri uri) {
        Context ctx = getContext();
        if (ctx == null || uri == null) {
            return null;
        }
        String name = uri.getLastPathSegment();
        if (name == null || name.isEmpty() || ".".equals(name) || "..".equals(name)
                || name.contains("/") || name.contains("\\") || !name.endsWith(".apk")) {
            return null;
        }
        try {
            File updatesDir = new File(ctx.getCacheDir(), "updates").getCanonicalFile();
            File target = new File(updatesDir, name).getCanonicalFile();
            String prefix = updatesDir.getPath();
            if (!prefix.endsWith(File.separator)) {
                prefix += File.separator;
            }
            if (!target.getPath().startsWith(prefix) || !target.isFile()) {
                return null;
            }
            return target;
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return resolveApkFile(uri) != null ? APK_MIME_TYPE : null;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        File file = resolveApkFile(uri);
        if (file == null) {
            return null;
        }
        String[] cols = (projection != null && projection.length > 0) ? projection : DEFAULT_PROJECTION;
        MatrixCursor cursor = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) {
                row[i] = file.getName();
            } else if (OpenableColumns.SIZE.equals(cols[i])) {
                row[i] = file.length();
            }
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) {
            throw new SecurityException("MorpheUpdateFileProvider is read-only");
        }
        File file = resolveApkFile(uri);
        if (file == null) {
            throw new FileNotFoundException("Update APK not found for URI: " + uri);
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("No external inserts");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("No external deletes");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("No external updates");
    }
}
