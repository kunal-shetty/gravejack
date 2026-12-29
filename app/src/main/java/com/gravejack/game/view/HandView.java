package com.gravejack.game.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import com.gravejack.game.rules.Card;
import com.gravejack.game.rules.Game;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The player's cards, overlapped to fit one row. Selected cards rise. */
public class HandView extends ViewGroup {
    private static final int MAX_PICK = 5;
    private final Set<Integer> selected = new LinkedHashSet<>();
    private final float dp;
    private Runnable onChange;
    private boolean locked;

    public HandView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
    }

    /** Cards sway a little on their own, and strain harder when picked. */
    private final Runnable sway = new Runnable() {
        @Override
        public void run() {
            if (!LiveText.moving()) return;
            double t = android.os.SystemClock.uptimeMillis() / 1000.0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                v.setRotation((float) (Math.sin(t * (v.isSelected() ? 5 : 1.6) + i * 0.8) * (v.isSelected() ? 2.2 : 1.1)));
            }
            postDelayed(this, LiveText.nextFrame());
        }
    };

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(sway);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(sway);
        super.onDetachedFromWindow();
    }

    public void onSelectionChange(Runnable r) {
        onChange = r;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public void clearSelection() {
        selected.clear();
    }

    /** Chosen cards in hand order. */
    public List<Card> chosen(Game g) {
        List<Card> out = new ArrayList<>();
        for (Card c : g.hand) if (selected.contains(c.id)) out.add(c);
        return out;
    }

    public void show(Game g, List<Integer> fresh) {
        removeAllViews();
        int n = 0;
        for (Card c : g.hand) {
            CardView v = new CardView(getContext(), c, g.fogged(c) ? "scores nothing" : g.bare(c) ? "gives no bones" : null);
            v.setSelected(selected.contains(c.id));
            v.setTranslationY(v.isSelected() ? -14 * dp : 0);
            v.setOnClickListener(x -> toggle(v));
            addView(v);
            if (fresh.contains(c.id)) {
                v.setAlpha(0);
                v.setTranslationX(-getWidth() * 0.6f); // from the deck, at the bottom left
                v.setTranslationY(30 * dp);
                v.animate().alpha(1).translationX(0).translationY(0).setStartDelay(45L * n++).setDuration(220);
            }
        }
    }

    public CardView find(int id) {
        for (int i = 0; i < getChildCount(); i++) {
            CardView v = (CardView) getChildAt(i);
            if (v.card.id == id) return v;
        }
        return null;
    }

    private void toggle(CardView v) {
        if (locked) return;
        if (!selected.remove(v.card.id)) {
            if (selected.size() == MAX_PICK) return;
            selected.add(v.card.id);
        }
        v.setSelected(selected.contains(v.card.id));
        v.invalidate();
        v.animate().alpha(1).translationY(v.isSelected() ? -14 * dp : 0).setStartDelay(0).setDuration(90);
        if (onChange != null) onChange.run();
    }

    private int cardWidth(int width, int height) {
        return (int) Math.min(Math.min(84 * dp, width / 4.6f), (height - 16 * dp) * 24 / 34);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec), h = MeasureSpec.getSize(heightSpec), cw = Math.max(1, cardWidth(w, h)), ch = cw * 34 / 24;
        for (int i = 0; i < getChildCount(); i++)
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY));
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int n = getChildCount(), w = r - l;
        if (n == 0) return;
        int cw = getChildAt(0).getMeasuredWidth(), ch = getChildAt(0).getMeasuredHeight();
        float step = n > 1 ? Math.min(cw + 6 * dp, (float) (w - cw) / (n - 1)) : 0, x = (w - cw - step * (n - 1)) / 2;
        for (int i = 0; i < n; i++) {
            View v = getChildAt(i);
            int left = Math.round(x + step * i);
            v.layout(left, b - t - ch, left + cw, b - t);
        }
    }
}
