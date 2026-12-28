package com.gravejack.game;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

/** Lets an app the player picks in the share sheet read the one card being shared, and nothing else. */
public class CardProvider extends ContentProvider {
    private static final String NAME = "gravejack-daily.png";

    static Uri save(Context context, Bitmap card) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file(context))) {
            card.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return Uri.parse("content://" + context.getPackageName() + ".cards/" + NAME);
    }

    private static File file(Context context) {
        return new File(context.getCacheDir(), NAME);
    }

    @Override
    public boolean onCreate() { return true; }

    @Override
    public String getType(Uri uri) { return "image/png"; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode) || !NAME.equals(uri.getLastPathSegment())) throw new FileNotFoundException(uri.toString());
        return ParcelFileDescriptor.open(file(getContext()), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] columns, String where, String[] args, String order) {
        String[] want = columns == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : columns;
        Object[] row = new Object[want.length];
        for (int i = 0; i < want.length; i++)
            row[i] = OpenableColumns.DISPLAY_NAME.equals(want[i]) ? NAME : OpenableColumns.SIZE.equals(want[i]) ? file(getContext()).length() : null;
        MatrixCursor c = new MatrixCursor(want, 1);
        c.addRow(row);
        return c;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }

    @Override
    public int delete(Uri uri, String where, String[] args) { throw new UnsupportedOperationException(); }

    @Override
    public int update(Uri uri, ContentValues values, String where, String[] args) { throw new UnsupportedOperationException(); }
}
