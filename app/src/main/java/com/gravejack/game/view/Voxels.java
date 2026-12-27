package com.gravejack.game.view;

import android.graphics.Bitmap;

/**
 * A block of voxels, drawn in 2:1 isometric projection. Each voxel is 4 pixels wide: a one pixel top
 * and two side faces, so models stay crisp pixel art. +x runs down-right and +y runs down-left on screen.
 */
final class Voxels {
    final int w, d, h;
    private final int[] cells;

    Voxels(int w, int d, int h) {
        this.w = w;
        this.d = d;
        this.h = h;
        cells = new int[w * d * h];
    }

    private int at(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= w || y >= d || z >= h ? 0 : cells[(z * d + y) * w + x];
    }

    Voxels set(int x, int y, int z, int color) {
        if (x >= 0 && y >= 0 && z >= 0 && x < w && y < d && z < h) cells[(z * d + y) * w + x] = color;
        return this;
    }

    /** Fills a box. The end corner is included. */
    Voxels box(int x0, int y0, int z0, int x1, int y1, int z1, int color) {
        for (int z = z0; z <= z1; z++) for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) set(x, y, z, color);
        return this;
    }

    /** One flat, rounded layer. */
    Voxels disc(double cx, double cy, int z, double rx, double ry, int color) {
        for (int y = 0; y < d; y++)
            for (int x = 0; x < w; x++) {
                double a = (x - cx) / rx, b = (y - cy) / ry;
                if (a * a + b * b <= 1) set(x, y, z, color);
            }
        return this;
    }

    /** Pixel offset of a voxel's top face inside the rendered bitmap. */
    int pixelX(int x, int y) { return 2 * (x - y + d - 1); }

    int pixelY(int x, int y, int z) { return x + y + 2 * (h - 1 - z); }

    Bitmap render() {
        int bw = 2 * (w + d), bh = w + d + 2 * h;
        int[] px = new int[bw * bh];
        for (int z = 0; z < h; z++)
            for (int y = 0; y < d; y++)
                for (int x = 0; x < w; x++) {
                    int c = at(x, y, z);
                    if (c == 0) continue;
                    int sx = pixelX(x, y), sy = pixelY(x, y, z);
                    if (at(x, y, z + 1) == 0) fill(px, bw, sx, sy, 4, 1, shade(c, 1.28f));
                    if (at(x, y + 1, z) == 0) fill(px, bw, sx, sy + 1, 2, 2, c);
                    if (at(x + 1, y, z) == 0) fill(px, bw, sx + 2, sy + 1, 2, 2, shade(c, 0.66f));
                }
        return Bitmap.createBitmap(px, bw, bh, Bitmap.Config.ARGB_8888);
    }

    private static void fill(int[] px, int bw, int x, int y, int w, int h, int color) {
        for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) px[j * bw + i] = color;
    }

    static int shade(int c, float f) {
        int r = Math.min(255, (int) ((c >> 16 & 255) * f)), g = Math.min(255, (int) ((c >> 8 & 255) * f)), b = Math.min(255, (int) ((c & 255) * f));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
