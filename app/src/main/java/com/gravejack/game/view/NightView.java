package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * The graveyard behind every screen, drawn on a grid 120 pixels high: a dithered sky, a moon with moving light,
 * tombstones, drifting wisps, and rain with lightning in the Reaper's round.
 */
public class NightView extends View {
    private static final int ROWS = 120, FRAME_MS = 100;
    private final Paint paint = Pixels.paint();
    private final Rect all = new Rect();
    private Bitmap scene;
    private int rows, columns;
    private boolean reaper;
    private static final int MOON_R = 13, MOON_SIDE = MOON_R * 2 + 1;
    private final int[] moonPx = new int[MOON_SIDE * MOON_SIDE];
    private final Bitmap moon = Bitmap.createBitmap(MOON_SIDE, MOON_SIDE, Bitmap.Config.ARGB_8888);
    private final RectF moonBox = new RectF();
    /** The phase to show, -1 to drift through all of them, or -2 for no moon. */
    private int phase = -1;
    /** Where the light comes from: 0 is a full moon, half a turn is a new one. NaN until first drawn. */
    private double light = Double.NaN;
    private boolean moonDrawnReaper;

    public NightView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setReaper(boolean reaper) {
        if (this.reaper == reaper) return;
        this.reaper = reaper;
        paintScene();
    }

    public void hideMoon() {
        setMoon(-2);
    }

    /** Turns the moon to a phase: new, waxing, full or waning. */
    public void setMoon(int phase) {
        this.phase = phase;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w == 0 || h == 0) return;
        rows = ROWS;
        columns = Math.max(1, (w * ROWS + h - 1) / h);
        all.set(0, 0, columns * h / ROWS, h);
        paintScene();
    }

    private void paintScene() {
        if (rows == 0) return;
        int[] px = new int[columns * rows];
        int[] sky = reaper ? new int[]{0xFF08050C, 0xFF12070F, 0xFF1E0A17, 0xFF2B0E1E} : new int[]{0xFF07060D, 0xFF0D0A19, 0xFF141027, 0xFF1D1638};
        for (int y = 0; y < rows; y++)
            for (int x = 0; x < columns; x++) {
                float level = (float) y / rows * 3;
                int band = (int) level;
                boolean up = level - band > ((x & 1) * 2 + (y & 1) * 3) / 5f * 0.8f + 0.15f;
                px[y * columns + x] = sky[Math.min(3, band + (up ? 1 : 0))];
            }
        Random r = new Random(7);
        int hill = reaper ? 0xFF170812 : 0xFF0D091A, stone = reaper ? 0xFF220C19 : 0xFF150F27;
        for (int x = 0; x < columns; x++) {
            int top = rows - 30 - (int) (6 * Math.sin(x / 17.0) + 3 * Math.sin(x / 6.0));
            block(px, x, top, 1, rows - top, hill);
        }
        for (int i = 0; i * 13 < columns; i++) {
            int x = 4 + i * 13 + r.nextInt(5), y = rows - 36 + r.nextInt(16), w = 6 + r.nextInt(4), h = 8 + r.nextInt(5);
            block(px, x + 1, y - 1, w - 2, 1, stone);
            block(px, x, y, w, h, stone);
        }
        scene = Bitmap.createBitmap(px, columns, rows, Bitmap.Config.ARGB_8888);
        invalidate();
    }

    /** Moves the light a little towards its phase and shades the moon as a dithered ball. */
    private void turnMoon(long tick) {
        double turn = 2 * Math.PI, goal = phase < 0 ? -(tick % 400) / 400.0 * turn : Math.PI * (1 - phase / 2.0);
        // The light only travels one way, so the phases follow each other as in the sky
        double left = Double.isNaN(light) || phase < 0 || !LiveText.moving() ? 0 : ((light - goal) % turn + turn) % turn;
        double before = light;
        light = left < 0.02 || turn - left < 0.02 ? goal : light - Math.max(0.02, left * 0.14);
        if (light == before && moonDrawnReaper == reaper) return;
        moonDrawnReaper = reaper;
        int[] tones = reaper ? new int[]{0xFF2A0C18, 0xFF4A1524, 0xFF7A2036, 0xFFB0384C} : new int[]{0xFF1C1633, 0xFF2F2750, 0xFF544782, 0xFF8F80C4};
        double lx = Math.sin(light) * 0.97, ly = -0.24, lz = Math.cos(light) * 0.97;
        for (int y = -MOON_R; y <= MOON_R; y++)
            for (int x = -MOON_R; x <= MOON_R; x++) {
                int at = (y + MOON_R) * MOON_SIDE + x + MOON_R;
                double nx = x / (MOON_R + 0.5), ny = y / (MOON_R + 0.5), flat = nx * nx + ny * ny;
                if (flat > 1) {
                    moonPx[at] = 0;
                    continue;
                }
                double lit = Math.max(0, nx * lx + ny * ly + Math.sqrt(1 - flat) * lz) * 3;
                if (crater(x, y, -4, -3, 3) || crater(x, y, 5, 3, 2) || crater(x, y, -2, 7, 2)) lit *= 0.6;
                moonPx[at] = tones[(int) Math.min(3, lit + Dither.at(x + MOON_R, y + MOON_R))];
            }
        moon.setPixels(moonPx, 0, MOON_SIDE, 0, 0, MOON_SIDE, MOON_SIDE);
    }

    private static boolean crater(int x, int y, int cx, int cy, int r) {
        return (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r;
    }

    private void block(int[] px, int x, int y, int w, int h, int color) {
        for (int j = Math.max(0, y); j < Math.min(rows, y + h); j++)
            for (int i = Math.max(0, x); i < Math.min(columns, x + w); i++) px[j * columns + i] = color;
    }

    @Override
    protected void onDraw(Canvas c) {
        if (scene == null) return;
        paint.setColor(Color.WHITE);
        c.drawBitmap(scene, null, all, paint);
        float u = (float) getHeight() / ROWS;
        long tick = SystemClock.uptimeMillis() / FRAME_MS;
        if (phase > -2) turnMoon(tick);
        int mx = phase < 0 ? 20 : columns * 66 / 100, my = phase < 0 ? 31 : 17; // in a round it hangs behind the scythe
        moonBox.set((mx - MOON_R) * u, (my - MOON_R) * u, (mx + MOON_R + 1) * u, (my + MOON_R + 1) * u);
        Random r = new Random(11);
        for (int i = 0; i < columns / 5; i++) {
            int x = r.nextInt(columns), y = r.nextInt(rows * 6 / 10), phase = r.nextInt(50);
            dot(c, u, x, y, 1, 1, (tick + phase) % 50 < 5 ? 0x30FFFFFF : 0x70C9BDF0);
        }
        paint.setColor(Color.WHITE);
        if (phase > -2) c.drawBitmap(moon, null, moonBox, paint);
        if (reaper) {
            for (int i = 0; i < columns * 3 / 8; i++) {
                int speed = 5 + r.nextInt(4), y = (int) ((r.nextInt(rows) + tick * speed) % (rows + 6)) - 6;
                int x = Math.floorMod(r.nextInt(columns) - y / 5, columns);
                dot(c, u, x, y, 1, 5, 0x40A9B4E8);
            }
            // A soft, slow glow rather than a hard flash
            long bolt = tick % 95;
            if (bolt < 6) dot(c, u, 0, 0, columns, rows, ((int) (26 - bolt * 4) << 24) | 0xC9B8FF);
        } else {
            for (int i = 0; i < 9; i++) {
                double t = tick / 14.0 + i * 5.1;
                int x = (int) (columns * (0.5 + 0.48 * Math.sin(t * 0.21 + i * 2))), y = (int) (rows * (0.62 + 0.33 * Math.sin(t * 0.17 + i * 1.3)));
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
