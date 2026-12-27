package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * The graveyard behind every screen, drawn on a grid 120 pixels wide: a dithered sky, a moon,
 * tombstones, drifting wisps, and rain with lightning in the Reaper's round.
 */
public class NightView extends View {
    private static final int COLUMNS = 120, FRAME_MS = 100;
    private final Paint paint = Pixels.paint();
    private final Rect all = new Rect();
    private Bitmap scene;
    private int rows;
    private boolean reaper;

    public NightView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setReaper(boolean reaper) {
        if (this.reaper == reaper) return;
        this.reaper = reaper;
        paintScene();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w == 0 || h == 0) return;
        rows = Math.max(1, h * COLUMNS / w);
        all.set(0, 0, w, h);
        paintScene();
    }

    private void paintScene() {
        if (rows == 0) return;
        int[] px = new int[COLUMNS * rows];
        int[] sky = reaper ? new int[]{0xFF08050C, 0xFF12070F, 0xFF1E0A17, 0xFF2B0E1E} : new int[]{0xFF07060D, 0xFF0D0A19, 0xFF141027, 0xFF1D1638};
        for (int y = 0; y < rows; y++)
            for (int x = 0; x < COLUMNS; x++) {
                float level = (float) y / rows * 3;
                int band = (int) level;
                boolean up = level - band > ((x & 1) * 2 + (y & 1) * 3) / 5f * 0.8f + 0.15f;
                px[y * COLUMNS + x] = sky[Math.min(3, band + (up ? 1 : 0))];
            }
        disc(px, 98, 41, 13, reaper ? 0xFF4A1524 : 0xFF2A2347);
        disc(px, 98, 41, 11, reaper ? 0xFF7A2036 : 0xFF3D3463);
        Random r = new Random(7);
        int hill = reaper ? 0xFF170812 : 0xFF0D091A, stone = reaper ? 0xFF220C19 : 0xFF150F27;
        for (int x = 0; x < COLUMNS; x++) {
            int top = rows - 30 - (int) (6 * Math.sin(x / 17.0) + 3 * Math.sin(x / 6.0));
            block(px, x, top, 1, rows - top, hill);
        }
        for (int i = 0; i < 9; i++) {
            int x = 4 + i * 13 + r.nextInt(5), y = rows - 36 + r.nextInt(16), w = 6 + r.nextInt(4), h = 8 + r.nextInt(5);
            block(px, x + 1, y - 1, w - 2, 1, stone);
            block(px, x, y, w, h, stone);
        }
        scene = Bitmap.createBitmap(px, COLUMNS, rows, Bitmap.Config.ARGB_8888);
        invalidate();
    }

    private void disc(int[] px, int cx, int cy, int radius, int color) {
        for (int y = -radius; y <= radius; y++)
            for (int x = -radius; x <= radius; x++) if (x * x + y * y <= radius * radius) block(px, cx + x, cy + y, 1, 1, color);
    }

    private void block(int[] px, int x, int y, int w, int h, int color) {
        for (int j = Math.max(0, y); j < Math.min(rows, y + h); j++)
            for (int i = Math.max(0, x); i < Math.min(COLUMNS, x + w); i++) px[j * COLUMNS + i] = color;
    }

    @Override
    protected void onDraw(Canvas c) {
        if (scene == null) return;
        paint.setColor(Color.WHITE);
        c.drawBitmap(scene, null, all, paint);
        float u = (float) getWidth() / COLUMNS;
        long tick = SystemClock.uptimeMillis() / FRAME_MS;
        Random r = new Random(11);
        for (int i = 0; i < 26; i++) {
            int x = r.nextInt(COLUMNS), y = r.nextInt(rows * 6 / 10), phase = r.nextInt(50);
            dot(c, u, x, y, 1, 1, (tick + phase) % 50 < 5 ? 0x30FFFFFF : 0x70C9BDF0);
        }
        if (reaper) {
            for (int i = 0; i < 46; i++) {
                int speed = 5 + r.nextInt(4), y = (int) ((r.nextInt(rows) + tick * speed) % (rows + 6)) - 6;
                int x = Math.floorMod(r.nextInt(COLUMNS) - y / 5, COLUMNS);
                dot(c, u, x, y, 1, 5, 0x40A9B4E8);
            }
            // A soft, slow glow rather than a hard flash
            long bolt = tick % 95;
            if (bolt < 6) dot(c, u, 0, 0, COLUMNS, rows, ((int) (26 - bolt * 4) << 24) | 0xC9B8FF);
        } else {
            for (int i = 0; i < 9; i++) {
                double t = tick / 14.0 + i * 5.1;
                int x = (int) (COLUMNS * (0.5 + 0.48 * Math.sin(t * 0.21 + i * 2))), y = (int) (rows * (0.62 + 0.33 * Math.sin(t * 0.17 + i * 1.3)));
                int glow = (int) (90 + 80 * Math.sin(t)), color = i % 3 == 0 ? 0x7DE8D8 : 0xB06CFF;
                dot(c, u, x - 1, y - 1, 3, 3, (glow / 4) << 24 | color);
                dot(c, u, x, y, 1, 1, Math.min(255, glow + 60) << 24 | color);
            }
        }
        postInvalidateDelayed(LiveText.nextFrame() + LiveText.FRAME);
    }

    private void dot(Canvas c, float u, int x, int y, int w, int h, int color) {
        paint.setColor(color);
        c.drawRect(x * u, y * u, (x + w) * u, (y + h) * u, paint);
    }
}
