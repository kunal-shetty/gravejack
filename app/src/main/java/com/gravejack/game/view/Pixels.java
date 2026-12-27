package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.util.SparseArray;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

/** Loads pixel art without smoothing or density scaling, and keeps it in memory. */
public final class Pixels {
    private static final SparseArray<Bitmap> CACHE = new SparseArray<>();

    private static final Map<Bitmap, Bitmap> DEEP = new IdentityHashMap<>();

    private Pixels() {}

    public static Bitmap get(Context c, int res) {
        Bitmap b = CACHE.get(res);
        if (b == null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            b = BitmapFactory.decodeResource(c.getResources(), res, o);
            CACHE.put(res, b);
        }
        return b;
    }

    /** Finds art by name, for example charm_stone. */
    public static Bitmap named(Context c, String name) {
        int res = c.getResources().getIdentifier(name.toLowerCase(Locale.ROOT), "drawable", c.getPackageName());
        if (res == 0) throw new IllegalArgumentException("No art called " + name);
        return get(c, res);
    }

    /** Gives flat art voxel depth: the same picture stacked back along the isometric axis, sides darkened. */
    static Bitmap deep(Bitmap flat) {
        Bitmap b = DEEP.get(flat);
        if (b != null) return b;
        int w = flat.getWidth(), h = flat.getHeight(), depth = 4, bw = w + depth, bh = h + depth;
        int[] in = new int[w * h], out = new int[bw * bh];
        flat.getPixels(in, 0, w, 0, 0, w, h);
        for (int k = depth; k >= 0; k--)
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) {
                    int c = in[y * w + x];
                    if (c >>> 24 > 127) out[(y + 1 + k / 2) * bw + x + k] = k == 0 ? c : side(c);
                }
        b = Bitmap.createBitmap(out, bw, bh, Bitmap.Config.ARGB_8888);
        DEEP.put(flat, b);
        return b;
    }

    /** A darker side colour that still shows against the night. */
    private static int side(int c) {
        int r = (c >> 16 & 255) * 2 / 5 + 52, g = (c >> 8 & 255) * 2 / 5 + 40, b = (c & 255) * 2 / 5 + 82;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static Paint paint() {
        Paint p = new Paint();
        p.setAntiAlias(false);
        p.setFilterBitmap(false);
        return p;
    }
}
