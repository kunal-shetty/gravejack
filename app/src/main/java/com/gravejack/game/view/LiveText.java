package com.gravejack.game.view;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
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

    static boolean moving() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    /** Waits for the next shared tick, so all moving things redraw in the same frames. */
    static long nextFrame() {
        return FRAME - SystemClock.uptimeMillis() % FRAME;
    }

    void textChanged() {
        changed = SystemClock.uptimeMillis();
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
            c.drawBitmap(lettersSheet, l.glyph.from, l.glyph.to, SMOOTH);
            c.restore();
        }
        c.restore();
        view.postInvalidateDelayed(nextFrame());
        return true;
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
