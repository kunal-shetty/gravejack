package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.gravejack.game.R;
import com.gravejack.game.rules.Card;

import java.util.List;

/** The draw pile: how many cards are left, and how many of each suit. Never shows the order. */
public class DeckView extends View {
    private final Paint paint = Pixels.paint(), text = new Paint();
    private final RectF box = new RectF();
    private final Bitmap[] suits = new Bitmap[4];
    private final int[] left = new int[4];
    private int total;

    public DeckView(Context context, AttributeSet attrs) {
        super(context, attrs);
        text.setTypeface(getResources().getFont(R.font.jersey));
        for (int i = 0; i < 4; i++) suits[i] = Pixels.named(context, "suit_" + i);
        setBackgroundResource(R.drawable.panel);
    }

    public void show(List<Card> draw) {
        java.util.Arrays.fill(left, 0);
        for (Card c : draw) left[c.suit]++;
        total = draw.size();
        StringBuilder s = new StringBuilder(total + " cards left in the deck: ");
        for (int i = 0; i < 4; i++) s.append(i == 0 ? "" : ", ").append(left[i]).append(' ').append(Card.SUITS[i]);
        setContentDescription(s);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), u = h / 44, cardW = 20 * u, cardH = 27 * u;
        int layers = (total + 8) / 9;
        float x = 7 * u, y = h - 7 * u - cardH;
        for (int i = 0; i < Math.max(1, layers); i++) back(c, x + i * 0.6f * u, y - i * 0.8f * u, u, layers == 0);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(17 * u);
        float cx = x + cardW / 2 + layers * 0.6f * u, cy = y + cardH / 2 + 5 * u - layers * 0.8f * u;
        text.setColor(0xFF14062B);
        c.drawText(String.valueOf(total), cx + u, cy + u, text);
        text.setColor(0xFFFFFFFF);
        c.drawText(String.valueOf(total), cx, cy, text);

        float from = x + cardW + 9 * u, wide = (w - from - 5 * u) / 2, high = (h - 12 * u) / 2, icon = Math.min(11 * u, wide * 0.45f);
        text.setTextAlign(Paint.Align.LEFT);
        text.setTextSize(Math.min(13 * u, wide * 0.55f));
        for (int i = 0; i < 4; i++) {
            float sx = from + i % 2 * wide, sy = 6 * u + i / 2 * high + high / 2;
            box.set(sx, sy - icon / 2, sx + icon, sy + icon / 2);
            fill(c, box.left - u, box.top - u, box.right + u, box.bottom + u, 0xFFE4DCC8);
            c.drawBitmap(suits[i], null, box, paint);
            text.setColor(left[i] == 0 ? 0xFF6D6A86 : 0xFFECE7F7);
            c.drawText(String.valueOf(left[i]), sx + icon + 2.5f * u, sy + text.getTextSize() * 0.32f, text);
        }
    }

    /** One face-down card. */
    private void back(Canvas c, float x, float y, float u, boolean empty) {
        fill(c, x, y, x + 20 * u, y + 27 * u, 0xFF14062B);
        fill(c, x + u, y + u, x + 19 * u, y + 26 * u, empty ? 0xFF1D1636 : 0xFFA66BFF);
        fill(c, x + 2 * u, y + 2 * u, x + 18 * u, y + 25 * u, empty ? 0xFF150F2A : 0xFF4A1F86);
    }

    private void fill(Canvas c, float l, float t, float r, float b, int color) {
        paint.setColor(color);
        c.drawRect(l, t, r, b, paint);
        paint.setColor(0xFFFFFFFF);
    }
}
