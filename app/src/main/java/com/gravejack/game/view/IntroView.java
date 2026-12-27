package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import com.gravejack.game.R;
import com.gravejack.game.rules.Card;

/**
 * The opening: five cards are dealt face down and turn over one by one, 10 J Q K of skulls. The fifth is
 * Death. A scythe cuts the whole hand in two and the title sharpens in the gap. No flashes or loud noises.
 */
public class IntroView extends View {
    /** Moments in milliseconds. */
    public static final int DEAL = 250, FLIP = 1050, DEATH = 1800, CUT = 2500, TITLE = 2900, END = 4400;
    public static final int DEAL_GAP = 110, FLIP_GAP = 140, CARDS = 5;
    private static final int FLIP_MS = 220;
    private static final String NAME = "GRAVEJACK";

    private final Paint paint = Pixels.paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Path half = new Path();
    private final Bitmap reaper;
    private final Bitmap[] faces = new Bitmap[CARDS - 1];
    private final long start = SystemClock.uptimeMillis();

    public IntroView(Context context) {
        super(context);
        reaper = Pixels.get(context, R.drawable.reaper);
        text.setTypeface(getResources().getFont(R.font.jersey));
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription("Gravejack");
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (h == 0) return;
        int cw = Math.max(24, Math.round(cardWidth())), ch = cw * 34 / 24;
        for (int i = 0; i < faces.length; i++) {
            CardView v = new CardView(getContext(), new Card(i, 10 + i, 3, Card.Coat.NONE), false);
            v.layout(0, 0, cw, ch);
            faces[i] = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
            v.draw(new Canvas(faces[i]));
        }
    }

    private float cardWidth() {
        return Math.min(getHeight() * 0.32f, getWidth() * 0.15f);
    }

    @Override
    protected void onDraw(Canvas c) {
        long t = SystemClock.uptimeMillis() - start;
        float w = getWidth(), h = getHeight();
        c.drawColor(0xFF000000);
        if (t < CUT) hand(c, t);
        else {
            float gone = ramp(t, CUT + 80, CUT + 900), slide = gone * gone;
            // The cut runs from low on the left to high on the right
            for (int side = -1; side <= 1; side += 2) {
                c.save();
                c.translate(-side * slide * w * 0.1f, side * slide * h * 0.8f);
                half.reset();
                half.moveTo(0, h * 0.68f);
                half.lineTo(w, h * 0.32f);
                half.lineTo(w, side < 0 ? -h : 2 * h);
                half.lineTo(0, side < 0 ? -h : 2 * h);
                half.close();
                c.clipPath(half);
                hand(c, t);
                c.restore();
            }
            blade(c, t);
        }
        if (t >= TITLE) title(c, t - TITLE, ramp(END - t, 0, 350));
        if (t < END) postInvalidateOnAnimation();
    }

    private void hand(Canvas c, long t) {
        float cw = cardWidth(), ch = cw * 34 / 24, step = cw * 1.12f, h = getHeight();
        for (int i = 0; i < CARDS; i++) {
            float in = ramp(t, DEAL + i * DEAL_GAP, DEAL + i * DEAL_GAP + 260);
            if (in == 0) continue;
            in = 1 - (1 - in) * (1 - in);
            boolean death = i == CARDS - 1;
            float turn = death ? ramp(t, DEATH, DEATH + 380) : ramp(t, FLIP + i * FLIP_GAP, FLIP + i * FLIP_GAP + FLIP_MS);
            c.save();
            c.translate(getWidth() / 2f + (i - 2) * step, h / 2 + (1 - in) * h * 0.8f - (float) Math.sin(turn * Math.PI) * ch * 0.08f);
            c.rotate((1 - in) * (40 - i * 20) + (float) Math.sin(t / 500.0 + i) * 0.8f);
            c.scale(Math.max(0.03f, Math.abs(1 - 2 * turn)), 1);
            box.set(-cw / 2, -ch / 2, cw / 2, ch / 2);
            if (turn < 0.5f) back(c, cw, ch);
            else if (death) death(c, cw, ch, ramp(t, DEATH + 300, DEATH + 600));
            else c.drawBitmap(faces[i], null, box, paint);
            c.restore();
        }
    }

    /** A violet card back with a stepped diamond. */
    private void back(Canvas c, float cw, float ch) {
        float u = cw / 24;
        fill(c, -cw / 2, -ch / 2, cw / 2, ch / 2, 0xFF14062B);
        fill(c, -11 * u, -16 * u, 11 * u, 16 * u, 0xFFA66BFF);
        fill(c, -10 * u, -15 * u, 10 * u, 15 * u, 0xFF3D1773);
        for (int i = 0; i < 8; i++) {
            float wide = (8 - i) * u;
            fill(c, -wide, -(i + 1) * u, wide, (i + 1) * u, i % 2 == 0 ? 0xFF6A2FB5 : 0xFF4A1F86);
        }
        fill(c, -2 * u, -2 * u, 2 * u, 2 * u, 0xFFE6D4FF);
    }

    /** The fifth card. Its eyes light up slowly. */
    private void death(Canvas c, float cw, float ch, float glow) {
        float u = cw / 24;
        fill(c, -cw / 2, -ch / 2, cw / 2, ch / 2, 0xFFA66BFF);
        fill(c, -11 * u, -16 * u, 11 * u, 16 * u, 0xFF120C1F);
        float s = 21 * u;
        box.set(-s / 2, 15.5f * u - s, s / 2, 15.5f * u);
        c.drawBitmap(reaper, null, box, paint);
        text.setTextSize(9 * u);
        text.setColor(0xFFC07BFF);
        c.drawText("DEATH", 0, -8.5f * u, text);
        for (int s2 = -1; s2 <= 1; s2 += 2) {
            // The art's eyes sit at 23.5 and 32 of 64 across, 24.5 of 64 down
            float x = box.left + (s2 < 0 ? 23.5f : 32f) / 64 * s, y = box.top + 24.5f / 64 * s, r = (0.6f + 0.8f * glow) * u;
            fill(c, x - r, y - r, x + r, y + r, (int) (glow * 150) << 24 | 0xC07BFF);
        }
    }

    /** The edge of the scythe passing through, drawn as a thin line that tapers off behind. */
    private void blade(Canvas c, long t) {
        float head = ramp(t, CUT - 60, CUT + 200), tail = ramp(t, CUT + 40, CUT + 420), w = getWidth(), h = getHeight();
        int steps = 90;
        for (int i = (int) (tail * steps); i < head * steps; i++) {
            float x = w * i / steps, y = h * (0.68f - 0.36f * i / steps), thick = h * 0.012f * (i / (float) steps - tail + 0.15f);
            fill(c, x, y - thick, x + w / steps + 1, y + thick, 0xFFD9C8FF);
        }
    }

    private void title(Canvas c, long t, float leave) {
        float h = getHeight(), size = Math.min(h * 0.3f, getWidth() * 0.15f), y = h * 0.58f;
        text.setTextSize(size);
        float x = getWidth() / 2f - text.measureText(NAME) / 2;
        for (int i = 0; i < NAME.length(); i++) {
            String s = NAME.substring(i, i + 1);
            float wide = text.measureText(s), in = ramp(t, i * 45, i * 45 + 260);
            if (in > 0) {
                float cx = x + wide / 2, sway = (float) Math.sin(t / 260.0 + i * 0.6) * size * 0.015f;
                for (int k = 3; k >= 0; k--) {
                    text.setColor((int) (255 * in * leave) << 24 | new int[]{0xECE7F7, 0x7A3FD0, 0x4A1F86, 0x2A1250}[k]);
                    c.drawText(s, cx, y + sway + (1 - in) * size * 0.4f + k * size * 0.045f, text);
                }
            }
            x += wide;
        }
        text.setTextSize(size * 0.26f);
        text.setColor((int) (255 * ramp(t, 520, 900) * leave) << 24 | 0xA69DC2);
        c.drawText("Death deals first", getWidth() / 2f, y + size * 0.55f, text);
    }

    private void fill(Canvas c, float l, float t, float r, float b, int color) {
        paint.setColor(color);
        c.drawRect(l, t, r, b, paint);
        paint.setColor(0xFFFFFFFF);
    }

    /** Rises from 0 to 1 between two moments. */
    private static float ramp(float t, float from, float to) {
        return Math.max(0, Math.min(1, (t - from) / (to - from)));
    }
}
