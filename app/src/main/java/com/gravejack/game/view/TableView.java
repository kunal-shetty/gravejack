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
import com.gravejack.game.rules.StormType;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Reaper across the table, face to face. What you owe is carved on the headstone to the left and what
 * you have paid on the one to the right. Each lit candle is a play left. His eyes wander until something
 * makes him look straight at the player. A named Reaper wears his own robe and mask.
 */
public class TableView extends View {
    /** The scene in art pixels. */
    private static final int W = 320, H = 156, CX = 160;
    private static final int SKULL_X = CX - 48, SKULL_Y = 14, STONE_W = 74, STONE_H = 78, STONE_Y = 64, OWED_X = 4, PAID_X = W - 4 - STONE_W;
    /** Art-pixel spots other code points at. */
    public static final int[] FACE = {CX, 72}, PAID = {PAID_X + STONE_W / 2, 104}, SPEECH = {102, 0};
    /** Where bored eyes go: the cards, the stones, the player. */
    private static final float[][] GLANCES = {{0, 1}, {-1, 0.5f}, {0, 0}, {0.5f, 1}, {1, 0.4f}, {-0.5f, 1}};
    private static final int BONE = 0xFFEFE6C8, BONE_DARK = 0xFFA8926A, INK = 0xFF0A0712;

    private static final Map<StormType, int[]> ROBES = new EnumMap<>(StormType.class);
    static {
        ROBES.put(StormType.COLLECTOR, new int[]{0xFF0D1F16, 0xFF1C3A2A, 0xFF2F5A41, 0xFF47805D});
        ROBES.put(StormType.TWIN, new int[]{0xFF131834, 0xFF232C58, 0xFF3B4A86, 0xFF5A6CB8});
        ROBES.put(StormType.TAILOR, new int[]{0xFF260B14, 0xFF4A1828, 0xFF7A2F3F, 0xFFA8495C});
        ROBES.put(StormType.JUDGE, new int[]{0xFF17161F, 0xFF2A2938, 0xFF4B4A5C, 0xFF6F6E84});
        ROBES.put(StormType.QUIET, new int[]{0xFF0A1C21, 0xFF143038, 0xFF23505A, 0xFF3F7480});
    }
    private static final Map<StormType, Bitmap> NAMED_ROBES = new EnumMap<>(StormType.class);
    private static Bitmap calmRobe, angryRobe, stone;
    private final Paint paint = Pixels.paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect from = new Rect();
    private final RectF to = new RectF();
    private final Bitmap skull, jaw, flame;
    private float scale = 1, dx, dy, eyeX, eyeY = 1;
    private long stareUntil, talkUntil, laughUntil, glanceUntil, paidAt;
    private float glanceX, glanceY;
    private String owed = "", paid = "";
    private int plays;
    private boolean angry;
    private Bitmap robe, mask;

    public TableView(Context context, AttributeSet attrs) {
        super(context, attrs);
        skull = Pixels.get(context, R.drawable.intro_skull);
        jaw = Pixels.get(context, R.drawable.intro_jaw);
        flame = Pixels.get(context, Fx.SPIRIT.res);
        text.setTypeface(getResources().getFont(R.font.jersey));
        text.setTextAlign(Paint.Align.CENTER);
        if (stone == null) {
            stone = drawStone();
            calmRobe = drawRobe(new int[]{0xFF17102C, 0xFF241A45, 0xFF3A2B66, 0xFF54418C});
            angryRobe = drawRobe(new int[]{0xFF1C0A18, 0xFF331329, 0xFF55203D, 0xFF7A3150});
        }
    }

    /** Takes the named Reaper who plays this round, or null for Death himself. */
    public void show(boolean angry, StormType named, int plays) {
        this.angry = angry;
        robe = named != null ? NAMED_ROBES.computeIfAbsent(named, n -> drawRobe(ROBES.get(n))) : angry ? angryRobe : calmRobe;
        mask = named == null ? null : Pixels.named(getContext(), "mask_" + named.name());
        this.plays = plays;
        invalidate();
    }

    public void showSouls(String owed, String paid) {
        this.owed = owed;
        this.paid = paid;
        setContentDescription("Souls owed: " + owed + ". Souls paid: " + paid + ". Plays left: " + plays + ".");
        invalidate();
    }

    /** Looks the player in the eye. */
    public void stare(long ms) {
        glanceUntil = 0;
        stareUntil = SystemClock.uptimeMillis() + ms;
        invalidate();
    }

    /** Looks aside, from -1 to 1 each way, and then goes back to what he was doing. */
    public void glance(float x, float y, long ms) {
        glanceX = x;
        glanceY = y;
        glanceUntil = SystemClock.uptimeMillis() + ms;
    }

    /** Moves the jaw for as long as a line takes to say. */
    public void talk(long ms) {
        talkUntil = SystemClock.uptimeMillis() + ms;
        invalidate();
    }

    public void laugh() {
        laughUntil = SystemClock.uptimeMillis() + 2600;
        stare(6000);
    }

    /** The paid stone jolts as souls land in it. */
    public void land() {
        paidAt = SystemClock.uptimeMillis();
    }

    /** Turns a scene spot into a point inside this view. */
    public float[] spot(int[] art) {
        return new float[]{dx + art[0] * scale, dy + art[1] * scale};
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
        boolean moving = LiveText.moving(), laughing = now < laughUntil, staring = now < stareUntil;
        c.save();
        c.translate(dx, dy);
        c.scale(scale, scale);
        scythe(c);

        float bob = !moving ? 0 : laughing ? -4 * (float) Math.abs(Math.sin(now / 75.0)) : Math.round(1.5 * Math.sin(now / 640.0));
        if (robe != null) c.drawBitmap(robe, CX - calmRobe.getWidth() / 2f, bob, paint);
        face(c, now, bob, staring, laughing, moving);

        table(c);
        hands(c, now, moving && !staring);
        int all = Math.max(4, plays), side = (all + 1) / 2;
        for (int i = 0; i < all; i++) {
            float step = Math.min(14, 28f / side), x = (i % 2 == 0 ? CX - 62 - i / 2 * step : CX + 62 + i / 2 * step);
            candle(c, x, 145 + i / 2 % 2 * 3, i < plays, now + i * 370L);
        }
        float jolt = moving ? Math.max(0, 1 - (now - paidAt) / 260f) : 0;
        stone(c, OWED_X, "OWED", owed, 0xFFFFB3BC, 0);
        stone(c, PAID_X, "PAID", paid, jolt > 0 ? 0xFFFFE9A6 : 0xFFFFFFFF, jolt);
        c.restore();
        if (moving) postInvalidateDelayed(LiveText.nextFrame());
    }

    private void face(Canvas c, long now, float bob, boolean staring, boolean laughing, boolean moving) {
        float[] want = now < glanceUntil ? new float[]{glanceX, glanceY} : staring || !moving ? new float[]{0, 0} : GLANCES[(int) (now / 2300 % GLANCES.length)];
        float ease = staring ? 0.6f : 0.3f;
        eyeX += (want[0] - eyeX) * ease;
        eyeY += (want[1] - eyeY) * ease;
        // The whole face turns a little with the eyes, inside the hood
        float x = SKULL_X + Math.round(eyeX * 4), y = SKULL_Y + bob + Math.round(eyeY * 3);
        float open = laughing ? (float) Math.abs(Math.sin(now / 75.0)) : now < talkUntil ? (float) Math.abs(Math.sin(now / 62.0) * Math.cos(now / 151.0)) : 0;
        c.drawBitmap(jaw, x, y + 70 + Math.round(9 * open), paint);
        c.drawBitmap(skull, x, y, paint);

        long wink = now % 4300;
        boolean shut = moving && !staring && !laughing && (wink < 120 || wink > 300 && wink < 400 && now / 4300 % 3 == 0);
        int core = angry ? 0xFFFFE0E4 : 0xFFF3E6FF, glow = angry ? 0xFFFF3B55 : 0xFFA24BFF, haze = angry ? 0x60FF3B55 : 0x607A35C8;
        int big = staring ? 2 : -1;
        for (int s = -1; s <= 1; s += 2) {
            float ex = x + 48 + s * 18 + Math.round(eyeX * 4), ey = y + 52 + Math.round(eyeY * 3);
            if (shut) {
                rect(c, ex - 9, ey, ex + 9, ey + 2, glow);
                continue;
            }
            rect(c, ex - 8 - big, ey - 8 - big, ex + 8 + big, ey + 8 + big, haze);
            rect(c, ex - 5 - big, ey - 5 - big, ex + 5 + big, ey + 5 + big, glow);
            rect(c, ex - 2 - big / 2f, ey - 2 - big / 2f, ex + 2 + big / 2f, ey + 2 + big / 2f, core);
        }
        paint.setColor(0xFFFFFFFF);
        if (mask != null) c.drawBitmap(mask, x, y, paint);
    }

    /** A blade that hangs over the paid stone. */
    private void scythe(Canvas c) {
        rect(c, 229, 6, 234, 146, 0xFF3F2B20);
        rect(c, 230, 6, 232, 146, 0xFF7A5638);
        for (int i = 0; i < 74; i++) {
            float top = 6 + i * i / 210f, deep = Math.max(1, 13 - i * i / 440f);
            rect(c, 230 + i, Math.round(top), 231 + i, Math.round(top + deep), 0xFF8D92A6);
            rect(c, 230 + i, Math.round(top + deep) - 2, 231 + i, Math.round(top + deep), 0xFFE6EAF5);
        }
        rect(c, 226, 4, 237, 21, 0xFF514E68);
    }

    private void table(Canvas c) {
        int felt = angry ? 0xFF5E1A2B : 0xFF1F5145, light = angry ? 0xFF7A2439 : 0xFF2A6A5A;
        for (int x = 0; x < W; x += 2) {
            // The ends break up into the dark
            float inside = Math.min(x, W - 2 - x) / 40f;
            for (int y = 138; y < H; y += 2)
                if (inside > Dither.at(x / 2, y / 2)) rect(c, x, y, x + 2, y + 2, y < 140 ? light : y < 150 ? felt : y < 152 ? 0xFF7A5638 : 0xFF4A3223);
        }
    }

    /** Bony fingers over the edge. When he is bored they drum. */
    private void hands(Canvas c, long now, boolean drum) {
        for (int s = -1; s <= 1; s += 2)
            for (int f = 0; f < 4; f++) {
                float x = CX + s * (26 + f * 7) - 3;
                int lift = drum && now / 1900 % 2 == 0 && now / 110 % 8 == f ? 4 : 0, y = 131 + (f == 0 || f == 3 ? 2 : 0) - lift;
                rect(c, x - 1, y - 1, x + 6, y + 16, INK);
                rect(c, x, y, x + 5, y + 15, BONE);
                rect(c, x, y + 5, x + 5, y + 6, BONE_DARK);
                rect(c, x, y + 10, x + 5, y + 11, BONE_DARK);
            }
    }

    private void candle(Canvas c, float x, float foot, boolean lit, long time) {
        rect(c, x - 6, foot - 2, x + 6, foot, 0xFF8A6A2E);
        rect(c, x - 4, foot - 12, x + 4, foot - 2, BONE);
        rect(c, x + 2, foot - 12, x + 4, foot - 2, 0xFFCDBF9A);
        rect(c, x - 0.5f, foot - 14, x + 0.5f, foot - 12, 0xFF231D33);
        paint.setColor(0xFFFFFFFF);
        if (!lit) return;
        Fx f = Fx.SPIRIT;
        int frame = (int) (time * f.fps / 1000 % f.frames), sx = frame % f.columns * f.w, sy = frame / f.columns * f.h;
        float s = 0.3f, base = foot - 12;
        from.set(sx, sy, sx + f.w, sy + f.h);
        to.set(x - 40 * s, base - 94 * s, x + 40 * s, base + 30 * s);
        c.drawBitmap(flame, from, to, paint);
    }

    private void stone(Canvas c, int x, String label, String number, int color, float jolt) {
        c.save();
        float grow = 1 + 0.1f * jolt;
        c.scale(grow, grow, x + STONE_W / 2f, STONE_Y + STONE_H);
        c.drawBitmap(stone, x, STONE_Y, paint);
        float mid = x + STONE_W / 2f;
        text.setTextSize(15);
        carve(c, label, mid, STONE_Y + 24, 0xFFC4BEDB);
        text.setTextSize(30);
        float wide = text.measureText(number);
        if (wide > STONE_W - 12) text.setTextSize(30 * (STONE_W - 12) / wide);
        carve(c, number, mid, STONE_Y + 51, color);
        c.restore();
    }

    private void carve(Canvas c, String s, float x, float y, int color) {
        text.setColor(0xFF1A1628);
        c.drawText(s, x + 1.5f, y + 1.5f, text);
        text.setColor(color);
        c.drawText(s, x, y, text);
    }

    private void rect(Canvas c, float l, float t, float r, float b, int color) {
        paint.setColor(color);
        c.drawRect(l, t, r, b, paint);
        paint.setColor(0xFFFFFFFF);
    }

    private static Bitmap drawStone() {
        int[] tones = {0xFF3D3A52, 0xFF57546E, 0xFF6D6A86, 0xFF8D8AA8};
        int[] px = new int[STONE_W * STONE_H];
        for (int y = 0; y < STONE_H; y++)
            for (int x = 0; x < STONE_W; x++) {
                int side = Math.min(x, STONE_W - 1 - x), foot = STONE_H - 1 - y;
                boolean plinth = foot < 8;
                double corner = Math.max(0, 22 - (side - 4)), arch = 22 - Math.sqrt(Math.max(0, 22 * 22 - corner * corner));
                if (!plinth && (side < 4 || y < arch)) continue;
                boolean edge = plinth ? side == 0 || foot == 0 || foot == 7 : side == 4 || y < arch + 1.5;
                double lit = plinth ? 1.2 : 2.3 - x / 60.0 - y / 90.0 + (x < 8 || y < arch + 4 ? 0.8 : 0);
                int tone = tones[(int) Math.max(0, Math.min(3, lit + Dither.at(x, y)))];
                if (!plinth && foot < 11 && (x * 7 + foot * 3) % 5 < 3) tone = 0xFF3F5B43; // moss
                px[y * STONE_W + x] = edge ? 0xFF1A1628 : tone;
            }
        return Bitmap.createBitmap(px, STONE_W, STONE_H, Bitmap.Config.ARGB_8888);
    }

    /** The hood and shoulders, with a dark hollow for the face. */
    private static Bitmap drawRobe(int[] tones) {
        int w = 184, h = 150;
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                double nx = x + 0.5 - w / 2.0, half = robe(y);
                if (Math.abs(nx) > half) continue;
                double hollow = Math.hypot(nx / 55, (y - 72) / 62.0);
                int color;
                if (hollow < 1) color = INK;
                else if (hollow < 1.07) color = tones[0];
                else {
                    double fold = 0.35 * Math.sin(nx / 6 + y / 26.0) * Math.min(1, Math.max(0, (y - 70) / 40.0));
                    double lit = 1.7 - nx / 70 - y / 95.0 + fold + (hollow < 1.16 ? 0.7 : 0);
                    color = tones[(int) Math.max(0, Math.min(3, lit + Dither.at(x, y)))];
                }
                if (half - Math.abs(nx) < 2 || y < 1.5) color = INK;
                px[y * w + x] = color;
            }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Half the width of the robe at a height: a slightly pointed hood that spreads into shoulders. */
    private static double robe(int y) {
        double t = (y - 74) / 74.0, hood = 68 * Math.pow(Math.max(0, 1 - Math.pow(Math.abs(t), 2.1)), 0.55);
        return Math.max(y > 74 ? 60 : hood, y > 96 ? 60 + 30 * Math.sqrt((y - 96) / 54.0) : hood);
    }
}
