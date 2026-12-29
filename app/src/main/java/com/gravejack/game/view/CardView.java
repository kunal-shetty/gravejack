package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import com.gravejack.game.R;
import com.gravejack.game.rules.Card;

/** A playing card drawn on a 24 by 34 grid of chunky pixels. */
public class CardView extends View {
    private static final int[] SUIT_COLOR = {0xFF3D55C4, 0xFFB81F38, 0xFF2C7A45, 0xFF6A3B96};
    private static final int INK = 0xFF120C1F;

    public final Card card;
    /** What is wrong with the card this round, or null. */
    private final String flaw;
    private final Paint paint = Pixels.paint(), text = new Paint();
    private final RectF box = new RectF();
    private final Bitmap suit;

    public CardView(Context context, Card card, String flaw) {
        super(context);
        this.card = card;
        this.flaw = flaw;
        suit = Pixels.named(context, "suit_" + card.suit);
        Typeface face = context.getResources().getFont(R.font.jersey);
        text.setTypeface(face);
        setClickable(true);
        setFocusable(true);
        describe();
    }

    private void describe() {
        String s = card.rankName() + " of " + Card.SUITS[card.suit];
        if (card.coat != Card.Coat.NONE) s += ", " + card.coat.label;
        if (flaw != null) s += ", " + flaw;
        setContentDescription(s);
    }

    @Override
    protected void onDraw(Canvas c) {
        float u = getWidth() / 24f, h = getHeight() / u;
        int paper = card.coat == Card.Coat.WAXED ? 0xFFFFF4C9 : card.coat == Card.Coat.FLARING ? 0xFFF3BDBD
                : card.coat == Card.Coat.PRISM ? 0xFFC4EEF0 : 0xFFE4DCC8;
        int edge = isSelected() ? 0xFFA66BFF : INK;
        fill(c, u, 1, 0, 23, h, edge);
        fill(c, u, 0, 1, 24, h - 1, edge);
        fill(c, u, 1, 1, 23, h - 1, paper);
        fill(c, u, 1, h - 2, 23, h - 1, 0xFFA89D86);

        text.setColor(SUIT_COLOR[card.suit]);
        text.setTextAlign(Paint.Align.LEFT);
        text.setTextSize(15 * u);
        c.drawText(card.rankName(), 2.2f * u, 11.2f * u, text);
        icon(c, u, 2.5f, 13, 7);
        icon(c, u, 10, h - 16, 12);
        if (card.coat != Card.Coat.NONE) {
            fill(c, u, 1, h - 10, 12, h - 2, INK);
            text.setColor(0xFFFFFFFF);
            text.setTextSize(7.5f * u);
            c.drawText(card.coat.tag, 1.6f * u, (h - 3.8f) * u, text);
        }
        if (flaw != null) fill(c, u, 1, 1, 23, h - 1, 0xA0302A40);
    }

    private void fill(Canvas c, float u, float l, float t, float r, float b, int color) {
        paint.setColor(color);
        c.drawRect(l * u, t * u, r * u, b * u, paint);
        paint.setColor(0xFFFFFFFF);
    }

    private void icon(Canvas c, float u, float x, float y, float size) {
        box.set(x * u, y * u, (x + size) * u, (y + size) * u);
        c.drawBitmap(suit, null, box, paint);
    }
}
