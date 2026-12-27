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
import android.view.ViewGroup;

import com.gravejack.game.R;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The isometric graveyard. The round's numbers live inside the scene: souls are carved on the two
 * headstones, each lit candle is a play left, and the draw pile shrinks. Flames and pocket items are
 * billboards, flat sprites that always face the player. Children are the pocket slots.
 */
public class StageView extends ViewGroup {
    /** The scene in art pixels, and the screen spot of the world's origin. */
    private static final int W = 200, H = 126, CX = 100, CY = 78;
    /** Art-pixel spots other code points at. */
    public static final int[] REAPER = {100, 42}, SOULS = {162, 52};
    private static final int[] POCKET_X = {28, 172};
    private static final int POCKET_BASE = 112;

    private static final Map<String, Bitmap> MODELS = new ConcurrentHashMap<>();
    private final Paint paint = Pixels.paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect from = new Rect();
    private final RectF to = new RectF();
    private final float touch;
    private final Bitmap hands;
    private long laughUntil;
    private Bitmap ground, reaper, blink, left, right, table, candle, pedestal, flame;
    private float scale, dx, dy;
    private String owed = "", souls = "";
    private int plays, cards = 44;
    private boolean angry, title;

    public StageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        touch = 44 * getResources().getDisplayMetrics().density;
        text.setTypeface(getResources().getFont(R.font.jersey));
        text.setTextAlign(Paint.Align.CENTER);
        left = model("left", () -> Models.stone(false));
        right = model("right", () -> Models.stone(true));
        candle = model("candle", Models::candle);
        pedestal = model("pedestal", Models::pedestal);
        flame = Pixels.get(context, Fx.SPIRIT.res);
        hands = Pixels.get(context, Fx.HANDS.res);
        build();
    }

    /** Models are drawn once and shared by every screen. */
    private static Bitmap model(String name, Supplier<Voxels> maker) {
        Bitmap b = MODELS.get(name);
        if (b == null) MODELS.put(name, b = maker.get().render());
        return b;
    }

    /** Draws the calm scene's models ahead of time. Safe to call from another thread. */
    public static void preload(Context context) {
        model("ground" + false, () -> Models.ground(false));
        model("reaper" + false, () -> Models.reaper(false, false));
        model("blink" + false, () -> Models.reaper(false, true));
        model("left", () -> Models.stone(false));
        model("right", () -> Models.stone(true));
    }

    /** The Reaper shakes with laughter. */
    public void laugh() {
        laughUntil = SystemClock.uptimeMillis() + 2600;
    }

    private void build() {
        ground = model("ground" + angry, () -> Models.ground(angry));
        reaper = model("reaper" + angry, () -> Models.reaper(angry, false));
        blink = model("blink" + angry, () -> Models.reaper(angry, true));
        table = model("table" + angry + (cards + 5) / 6, () -> Models.table(cards, angry));
    }

    /** The title screen shows the scene without any numbers. */
    public void showTitle() {
        title = true;
        plays = 5;
        owed = "R.I.P.";
        souls = "YOU?";
        invalidate();
    }

    public void show(boolean angry, int plays, int cards) {
        boolean mood = this.angry != angry, pile = (this.cards + 5) / 6 != (cards + 5) / 6;
        this.angry = angry;
        this.plays = plays;
        this.cards = cards;
        if (mood) build();
        else if (pile) table = model("table" + angry + (cards + 5) / 6, () -> Models.table(cards, angry));
        invalidate();
    }

    public void showSouls(String owed, String souls) {
        this.owed = owed;
        this.souls = souls;
        setContentDescription("Souls owed: " + owed + ". Your souls: " + souls + ". Plays left: " + plays + ".");
        invalidate();
    }

    /** Turns a scene spot into a point inside this view. */
    public float[] spot(int[] art) {
        return new float[]{dx + art[0] * scale, dy + art[1] * scale};
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
        fit(getMeasuredWidth(), getMeasuredHeight());
        int side = MeasureSpec.makeMeasureSpec((int) Math.max(touch, 30 * scale), MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(side, side);
    }

    private void fit(int w, int h) {
        scale = Math.min((float) w / W, (float) h / H);
        dx = (w - W * scale) / 2;
        dy = h - H * scale;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            int side = v.getMeasuredWidth(), x = (int) (dx + POCKET_X[i] * scale) - side / 2, y = (int) (dy + (POCKET_BASE - 4) * scale) - side;
            v.layout(x, y, x + side, y + side);
            ((CharmView) v).setBillboard(27 * scale);
        }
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
        boolean laughing = now < laughUntil;
        double bob = laughing ? -3 * Math.abs(Math.sin(now / 70.0)) : 1.4 * Math.sin(now / 620.0);
        // Blinks every few seconds, sometimes twice
        long wink = now % 4700;
        boolean shut = !laughing && (wink < 130 || wink > 330 && wink < 440 && now / 4700 % 3 == 0);
        c.drawBitmap(shut ? blink : reaper, CX - reaper.getWidth() / 2f - 4 + Math.round(1.2 * Math.sin(now / 1900.0)), CY - 107 + Math.round(bob), paint);
        c.drawBitmap(table, CX - table.getWidth() / 2f, CY - 25, paint);
        carve(c, 34, 53, -0.5f, title ? "" : "OWED", owed, 0xFFFFB3BC);
        carve(c, 166, 53, 0.5f, title ? "" : "PAID", souls, 0xFFFFFFFF);
        if (!title) for (int x : POCKET_X) c.drawBitmap(pedestal, x - pedestal.getWidth() / 2f, POCKET_BASE - 10, paint);

        int lit = Math.min(7, plays), all = Math.max(4, lit);
        for (int i = 0; i < all; i++) {
            float x = CX + (i - (all - 1) / 2f) * Math.min(17, 84f / all), y = 108 + (i % 2) * 4;
            c.drawBitmap(candle, x - candle.getWidth() / 2f, y - 6, paint);
            if (i < lit) billboard(c, x, y - 3, now + i * 370L);
        }
        if (LiveText.moving()) fog(c, now);
        c.restore();
        postInvalidateDelayed(LiveText.nextFrame());
    }

    /** Text laid flat on a headstone face by slanting it along the isometric axis. */
    private void carve(Canvas c, float x, float y, float slope, String label, String number, int color) {
        c.save();
        c.translate(x, y);
        c.skew(0, slope);
        text.setTextSize(9);
        text.setColor(0xFF221E33);
        c.drawText(label, 0.6f, -6.4f, text);
        text.setColor(0xFFC4BEDB);
        c.drawText(label, 0, -7, text);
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
            paint.setColor(angry ? 0x16FF9AA8 : 0x18B9A8FF);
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
