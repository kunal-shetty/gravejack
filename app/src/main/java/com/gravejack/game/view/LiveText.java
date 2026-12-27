package com.gravejack.game.view;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.Layout;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a text view one letter at a time so every letter can move: a slow drift, a rare twitch,
 * and a small pop when the text changes. Stands still if the phone has animations turned off.
 */
final class LiveText {
    static final int FRAME = 50;
    private static final Paint SMOOTH = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final TextView view;
    private final float power;
    private final TextPaint paint = new TextPaint();
    private static final Map<Long, Glyph> GLYPHS = new HashMap<>();
    private List<Letter> letters;
    private Layout lettersOf;
    private int lettersColor;
    private Bitmap lettersSheet;
    private long changed;
    /** Letters appear one by one, like speech. */
    boolean spoken;
    /** New letters start as a few big blocks and sharpen. */
    boolean resolves;
    /** Holds sharpening letters back until this time, for example while the screen is still covered. */
    long notBefore;
    /** Letters drag fading copies of themselves behind them. */
    boolean trails;
    private static final int RESOLVE_MS = 420;
    private static final int[] BLOCKS = {4, 6, 10}; // blocks across the height of a letter, coarse to fine
    private static final Paint HARD = Pixels.paint();
    private static final Paint[] TRAIL = {tint(0xFF2A1250), tint(0xFF4A1F86), tint(0xFF7A3FD0)};

    /**
     * A letter drawn once onto a sheet shared by all text. Turning a picture is cheap, while turning a font
     * redraws it for every new angle, and one shared sheet lets the phone draw every letter in one batch.
     */
    private static final class Glyph {
        private static final int SIDE = 1024;
        private static Bitmap sheet;
        private static int x, y, row;
        final Rect from;
        final RectF to;
        final float width;
        private final Bitmap source;
        private final Bitmap[] rough = new Bitmap[BLOCKS.length];

        private Glyph(char ch, TextPaint paint) {
            Paint p = new Paint(paint);
            p.setTextAlign(Paint.Align.LEFT);
            Paint.FontMetrics m = p.getFontMetrics();
            String s = String.valueOf(ch);
            width = p.measureText(s);
            int w = (int) Math.ceil(width) + 4, h = (int) Math.ceil(m.bottom - m.top) + 4;
            if (x + w > SIDE) {
                x = 0;
                y += row;
                row = 0;
            }
            if (sheet == null || y + h > SIDE) { // full: start a new sheet and let letters come back as needed
                sheet = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888);
                GLYPHS.clear();
                x = y = row = 0;
            }
            from = new Rect(x, y, x + w, y + h);
            float left = -width / 2 - 2, top = m.top - 2;
            to = new RectF(left, top, left + w, top + h);
            new Canvas(sheet).drawText(s, x + 2, y + 2 - m.top, p);
            x += w;
            row = Math.max(row, h);
            source = sheet;
        }

        /** The letter shrunk to a few solid blocks, to be drawn back at full size. */
        Bitmap rough(int step) {
            if (rough[step] != null) return rough[step];
            int h = BLOCKS[step] * 3 / 2, w = Math.max(2, Math.round((float) h * from.width() / from.height()));
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            int area = from.width() * from.height();
            int[] in = new int[area], out = new int[w * h], sum = new int[w * h], count = new int[w * h];
            source.getPixels(in, 0, from.width(), from.left, from.top, from.width(), from.height());
            int ink = 0;
            for (int i = 0; i < area; i++) {
                int to = i / from.width() * h / from.height() * w + i % from.width() * w / from.width();
                sum[to] += in[i] >>> 24;
                count[to]++;
                if (in[i] >>> 24 > 200) ink = in[i];
            }
            for (int i = 0; i < out.length; i++) {
                int cover = count[i] == 0 ? 0 : sum[i] / count[i];
                out[i] = cover > 110 ? ink : cover > 40 ? ink & 0xFFFFFF | 0x80000000 : 0;
            }
            b.setPixels(out, 0, w, 0, 0, w, h);
            return rough[step] = b;
        }

        static Glyph of(char ch, TextPaint p) {
            long key = (long) p.getColor() << 32 | (long) (Math.round(p.getTextSize() * 4) & 0xFFFF) << 16 | ch;
            Glyph g = GLYPHS.get(key);
            if (g == null) {
                g = new Glyph(ch, p);
                GLYPHS.put(key, g);
            }
            return g;
        }
    }

    LiveText(TextView view, float power) {
        this.view = view;
        this.power = power;
    }

    private static Paint tint(int color) {
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        p.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        return p;
    }

    static boolean moving() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    /** Waits for the next shared tick, so all moving things redraw in the same frames. */
    static long nextFrame() {
        return FRAME - SystemClock.uptimeMillis() % FRAME;
    }

    void textChanged() {
        changed = Math.max(SystemClock.uptimeMillis(), notBefore);
        letters = null;
    }

    /** Looks up where every letter sits. This is slow, so it only happens when something changed. */
    private void measure(Layout layout, int color) {
        CharSequence s = layout.getText();
        Spanned spans = s instanceof Spanned ? (Spanned) s : null;
        List<Letter> found = new ArrayList<>();
        for (int line = 0; line < layout.getLineCount(); line++) {
            int base = layout.getLineBaseline(line);
            for (int i = layout.getLineStart(line); i < layout.getLineEnd(line); i++) {
                char ch = s.charAt(i);
                if (ch <= ' ') continue;
                paint.set(view.getPaint());
                paint.setColor(color);
                if (spans != null) for (CharacterStyle p : spans.getSpans(i, i + 1, CharacterStyle.class)) p.updateDrawState(paint);
                Glyph g = Glyph.of(ch, paint);
                found.add(new Letter(i, g, layout.getPrimaryHorizontal(i) + g.width / 2, base, paint.getTextSize()));
            }
        }
        letters = found;
        lettersOf = layout;
        lettersColor = color;
        lettersSheet = Glyph.sheet;
    }

    /** Returns false if the view should draw itself normally. */
    boolean draw(Canvas c) {
        Layout layout = view.getLayout();
        if (layout == null || !moving()) return false;
        int color = view.getCurrentTextColor();
        // Measured again if the letter sheet filled up partway and was replaced
        for (int tries = 0; tries < 2 && (letters == null || lettersOf != layout || lettersColor != color || lettersSheet != Glyph.sheet); tries++)
            measure(layout, color);
        long now = SystemClock.uptimeMillis(), age = now - changed, beat = now / 110;
        double t = now / 1000.0;
        c.save();
        c.translate(view.getTotalPaddingLeft(), view.getTotalPaddingTop());
        if (trails) trail(c, t);
        for (int n = 0; n < letters.size(); n++) {
            Letter l = letters.get(n);
            int i = l.index;
            long mine = age - i * (spoken ? 24L : 9L);
            if (spoken && mine < 0) break;
            float dy = (float) Math.sin(t * 2.6 + i * 0.6) * l.size * 0.045f * power, turn = (float) Math.sin(t * 1.7 + i * 1.3) * 2.2f * power;
            // About one letter in thirty jerks out of place for a moment
            if (beat % 9 < 2 && Math.floorMod((beat / 9 * 7919 + i * 104729L) ^ 0x5bd1, 31) == 0) {
                turn += (beat % 2 == 0 ? 9 : -9) * power;
                dy -= l.size * 0.07f * power;
            }
            float grow = mine < 0 || mine > 170 ? 1 : 1 + 0.4f * power * (1 - mine / 170f), middle = -l.size * 0.3f;
            c.save();
            c.translate(l.x, l.base + dy);
            c.rotate(turn, 0, middle);
            if (grow != 1) c.scale(grow, grow, 0, middle);
            long sharp = age - i * 26L;
            if (!resolves || sharp >= RESOLVE_MS) c.drawBitmap(lettersSheet, l.glyph.from, l.glyph.to, SMOOTH);
            else if (sharp >= 0) c.drawBitmap(l.glyph.rough((int) (sharp * BLOCKS.length / RESOLVE_MS)), null, l.glyph.to, HARD);
            c.restore();
        }
        c.restore();
        view.postInvalidateDelayed(nextFrame());
        return true;
    }

    /** Each copy sits lower and repeats an earlier moment of a slow wave, so the word seems to pull itself along. */
    private void trail(Canvas c, double t) {
        for (int k = 0; k < TRAIL.length; k++) {
            int behind = TRAIL.length - k;
            for (Letter l : letters) {
                double then = t - behind * 0.16;
                c.save();
                c.translate(l.x + (float) Math.sin(then * 1.1 + l.index * 0.35) * l.size * 0.035f * behind,
                        l.base + l.size * (0.055f * behind + 0.02f * behind * (float) Math.sin(then * 1.9 + l.index * 0.5)));
                c.drawBitmap(lettersSheet, l.glyph.from, l.glyph.to, TRAIL[k]);
                c.restore();
            }
        }
    }

    private static final class Letter {
        final int index;
        final Glyph glyph;
        final float x, base, size;

        Letter(int index, Glyph glyph, float x, float base, float size) {
            this.index = index;
            this.glyph = glyph;
            this.x = x;
            this.base = base;
            this.size = size;
        }
    }
}
