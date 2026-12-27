package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import com.gravejack.game.R;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * The isometric graveyard on the title screen. Flames are billboards, flat sprites that always face the player.
 */
public class StageView extends View {
    /** The scene in art pixels, and the screen spot of the world's origin. */
    private static final int W = 200, H = 126, CX = 100, CY = 78, CANDLES = 5;

    private static final Map<String, Bitmap> MODELS = new ConcurrentHashMap<>();
    private final Paint paint = Pixels.paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect from = new Rect();
    private final RectF to = new RectF();
    private final Bitmap hands;
    private final Bitmap ground, reaper, blink, left, right, table, candle, flame;
    private float scale, dx, dy;

    public StageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        text.setTypeface(getResources().getFont(R.font.jersey));
        text.setTextAlign(Paint.Align.CENTER);
        left = model("left", () -> Models.stone(false));
        right = model("right", () -> Models.stone(true));
        candle = model("candle", Models::candle);
        flame = Pixels.get(context, Fx.SPIRIT.res);
        hands = Pixels.get(context, Fx.HANDS.res);
        ground = model("ground", Models::ground, StageView::fadeEdges);
        reaper = model("reaper", () -> Models.reaper(false));
        blink = model("blink", () -> Models.reaper(true));
        table = model("table", Models::table);
    }

    /** Models are drawn once and shared by every screen. */
    private static Bitmap model(String name, Supplier<Voxels> maker) {
        return model(name, maker, UnaryOperator.identity());
    }

    private static Bitmap model(String name, Supplier<Voxels> maker, UnaryOperator<Bitmap> finish) {
        Bitmap b = MODELS.get(name);
        if (b == null) MODELS.put(name, b = finish.apply(maker.get().render()));
        return b;
    }

    /** Breaks the ground up into the night at the sides and the front, where the scene ends beside other things. */
    private static Bitmap fadeEdges(Bitmap ground) {
        int w = ground.getWidth(), h = ground.getHeight(), left = CX - w / 2, top = CY - 116;
        int[] px = new int[w * h];
        ground.getPixels(px, 0, w, 0, 0, w, h);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                float inside = Math.min(Math.min(x + left, W - 1 - x - left) / 26f, (H - 1 - y - top) / 12f);
                if (inside < Dither.at(x, y)) px[y * w + x] = 0;
            }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Draws the models ahead of time. Safe to call from another thread. */
    public static void preload(Context context) {
        model("ground", Models::ground, StageView::fadeEdges);
        model("reaper", () -> Models.reaper(false));
        model("blink", () -> Models.reaper(true));
        model("left", () -> Models.stone(false));
        model("right", () -> Models.stone(true));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        scale = Math.min((float) w / W, (float) h / H);
        dx = (w - W * scale) / 2;
        dy = h - H * scale;
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        c.save();
        c.clipRect(0, -getHeight(), getWidth(), getHeight());
        c.translate(dx, dy);
        c.scale(scale, scale);
        // The ground fades into the night at its far edges because only its diamond is drawn
        c.drawBitmap(ground, CX - ground.getWidth() / 2f, CY - 116, paint);
        // Back to front
        c.drawBitmap(left, 6, 20, paint);
        c.drawBitmap(right, W - 6 - right.getWidth(), 20, paint);
        if (LiveText.moving()) reach(c, now);
        double bob = 1.4 * Math.sin(now / 620.0);
        // Blinks every few seconds, sometimes twice
        long wink = now % 4700;
        boolean shut = wink < 130 || wink > 330 && wink < 440 && now / 4700 % 3 == 0;
        c.drawBitmap(shut ? blink : reaper, CX - reaper.getWidth() / 2f - 4 + Math.round(1.2 * Math.sin(now / 1900.0)), CY - 107 + Math.round(bob), paint);
        c.drawBitmap(table, CX - table.getWidth() / 2f, CY - 25, paint);
        carve(c, 34, 53, -0.5f, "R.I.P.", 0xFFFFB3BC);
        carve(c, 166, 53, 0.5f, "YOU?", 0xFFFFFFFF);
        for (int i = 0; i < CANDLES; i++) {
            float x = CX + (i - (CANDLES - 1) / 2f) * 84f / CANDLES, y = 108 + (i % 2) * 4;
            c.drawBitmap(candle, x - candle.getWidth() / 2f, y - 6, paint);
            billboard(c, x, y - 3, now + i * 370L);
        }
        if (LiveText.moving()) fog(c, now);
        c.restore();
        postInvalidateDelayed(LiveText.nextFrame());
    }

    /** Text laid flat on a headstone face by slanting it along the isometric axis. */
    private void carve(Canvas c, float x, float y, float slope, String number, int color) {
        c.save();
        c.translate(x, y);
        c.skew(0, slope);
        text.setTextSize(19);
        float wide = text.measureText(number);
        if (wide > 40) text.setTextSize(19 * 40 / wide);
        text.setColor(0xFF1A1628);
        float at = -text.measureText(number) / 2;
        double t = LiveText.moving() ? SystemClock.uptimeMillis() / 1000.0 : 0;
        text.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < number.length(); i++) {
            String ch = number.substring(i, i + 1);
            float lift = t == 0 ? 0 : (float) Math.sin(t * 2.4 + i * 0.9);
            text.setColor(0xFF1A1628);
            c.drawText(ch, at + 1, 9 + lift * 0.4f, text);
            text.setColor(color);
            c.drawText(ch, at, 8 + lift, text);
            at += text.measureText(ch);
        }
        text.setTextAlign(Paint.Align.CENTER);
        c.restore();
    }

    /** Every so often, hands claw up out of the ground somewhere. */
    private void reach(Canvas c, long now) {
        Fx f = Fx.HANDS;
        long cycle = now % 7300, turn = now / 7300;
        int frame = (int) (cycle * f.fps / 1000);
        if (frame >= f.frames) return;
        int[][] spots = {{74, 104}, {134, 58}, {66, 56}, {128, 104}, {100, 36}};
        int[] at = spots[(int) (turn % spots.length)];
        int sx = frame % f.columns * f.w, sy = frame / f.columns * f.h;
        float s = 0.36f;
        from.set(sx, sy, sx + f.w, sy + f.h);
        to.set(at[0] - 100 * s, at[1] - 100 * s, at[0] + 100 * s, at[1] + 16 * s);
        c.drawBitmap(hands, from, to, paint);
    }

    /** Low fog in slow, overlapping bands. */
    private void fog(Canvas c, long now) {
        for (int i = 0; i < 7; i++) {
            float drift = (now / (60f + i * 9) + i * 67) % 300 - 50, y = 58 + i * 10, wide = 34 + i % 3 * 14;
            paint.setColor(0x18B9A8FF);
            for (int k = 0; k < 3; k++) c.drawRect(drift - wide + k * 9, y + k * 2, drift + wide - k * 6, y + 2 + k * 2, paint);
        }
        paint.setColor(0xFFFFFFFF);
    }

    /** Draws one flame upright with its foot on a scene spot, whatever the ground's angle. */
    private void billboard(Canvas c, float x, float foot, long time) {
        Fx f = Fx.SPIRIT;
        int frame = (int) (time * f.fps / 1000 % f.frames), sx = frame % f.columns * f.w, sy = frame / f.columns * f.h;
        float s = 0.42f;
        from.set(sx, sy, sx + f.w, sy + f.h);
        to.set(x - 40 * s, foot - 94 * s, x + 40 * s, foot + 30 * s);
        c.drawBitmap(flame, from, to, paint);
    }
}
