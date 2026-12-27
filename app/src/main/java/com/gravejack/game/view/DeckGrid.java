package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.gravejack.game.R;
import com.gravejack.game.rules.Card;

import java.util.List;

/** Every rank and suit in a grid. Cards still in the deck are bright, the rest are gone or in hand. */
public class DeckGrid extends View {
    private static final int[] COLOR = {0xFF3D55C4, 0xFFB81F38, 0xFF2C7A45, 0xFF6A3B96};
    private final Paint paint = Pixels.paint(), text = new Paint();
    private final RectF box = new RectF();
    private final int[][] left = new int[4][15];

    public DeckGrid(Context context, List<Card> draw) {
        super(context);
        text.setTypeface(getResources().getFont(R.font.jersey));
        text.setTextAlign(Paint.Align.CENTER);
        for (Card c : draw) left[c.suit][c.rank]++;
        StringBuilder s = new StringBuilder();
        for (int suit = 0; suit < 4; suit++) {
            s.append(Card.SUITS[suit]).append(": ");
            for (int r = 14; r >= 2; r--) if (left[suit][r] > 0) s.append(name(r)).append(left[suit][r] > 1 ? " times " + left[suit][r] : "").append(", ");
        }
        setContentDescription(s);
    }

    private static String name(int rank) {
        return new Card(0, rank, 0, Card.Coat.NONE).rankName();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth() / 14f, h = getHeight() / 4f, gap = w * 0.07f, icon = Math.min(w, h) * 0.6f;
        for (int suit = 0; suit < 4; suit++) {
            float y = suit * h;
            fill(c, gap, y + gap, w - gap, y + h - gap, 0xFFE4DCC8);
            box.set((w - icon) / 2, y + (h - icon) / 2, (w + icon) / 2, y + (h + icon) / 2);
            c.drawBitmap(Pixels.named(getContext(), "suit_" + suit), null, box, paint);
            for (int i = 0; i < 13; i++) {
                int rank = 14 - i, n = left[suit][rank];
                float x = (i + 1) * w;
                fill(c, x + gap, y + gap, x + w - gap, y + h - gap, n > 0 ? 0xFFE4DCC8 : 0xFF0F0B1C);
                text.setColor(n > 0 ? COLOR[suit] : 0xFF453B66);
                text.setTextSize(h * 0.62f);
                c.drawText(name(rank), x + w / 2, y + h * 0.7f, text);
                if (n < 2) continue;
                text.setTextSize(h * 0.36f);
                fill(c, x + w * 0.52f, y + h * 0.6f, x + w - gap, y + h - gap, 0xFF120C1F);
                text.setColor(0xFFFFFFFF);
                c.drawText("×" + n, x + w * 0.73f, y + h * 0.88f, text);
            }
        }
    }

    private void fill(Canvas c, float l, float t, float r, float b, int color) {
        paint.setColor(color);
        c.drawRect(l, t, r, b, paint);
        paint.setColor(0xFFFFFFFF);
    }
}
