package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import com.gravejack.game.R;
import com.gravejack.game.rules.Charm;
import com.gravejack.game.rules.ItemType;
import com.gravejack.game.rules.Offer;
import com.gravejack.game.rules.DustType;

/** A square slot holding a relic, a fused pair of relics, a pocket item or anything else for sale. */
public class CharmView extends View {
    private final Paint paint = Pixels.paint(), text = new Paint();
    private final RectF box = new RectF();
    private final double phase = Math.random() * 6;
    private Bitmap first, second;
    private boolean asleep, still;
    private String badge;

    public CharmView(Context context, AttributeSet attrs) {
        super(context, attrs);
        text.setTypeface(getResources().getFont(R.font.jersey));
        text.setColor(0xFFFFFFFF);
        text.setTextAlign(Paint.Align.RIGHT);
        clear(null);
    }

    public void clear(String description) {
        put(null, null, false, false, null, description);
    }

    public void show(Charm c) {
        StringBuilder grown = new StringBuilder();
        for (Charm p : c.parts()) if (p.type.growthUnit() != null) grown.append("+").append(p.growth);
        put(Pixels.named(getContext(), "charm_" + c.type.name()),
                c.fused == null ? null : Pixels.named(getContext(), "charm_" + c.fused.type.name()),
                c.cursed(), c.asleep, grown.length() == 0 ? null : grown.toString(),
                c.label() + (c.asleep ? ", asleep" : ""));
    }

    public void show(ItemType i) {
        put(Pixels.named(getContext(), "item_" + i.name()), null, false, false, null, i.label);
    }

    public void show(Offer o) {
        String art = o.charm != null ? "charm_" + o.charm.name() : o.item != null ? "item_" + o.item.name() : o.wick != null ? "rite"
                : o.dust == DustType.DYE ? "dust_dye_" + o.suit : "dust_" + o.dust.name();
        put(Pixels.named(getContext(), art), null, o.charm != null && o.charm.cursed(), false, null, null);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** An entry in the collection: a dark shape until it has been seen, marked once it has been part of a win. */
    public void show(String art, String label, boolean cursed, boolean seen, String mark) {
        put(Pixels.named(getContext(), art), null, seen && cursed, false, mark, label);
        text.setColor(getContext().getColor(R.color.gold));
        paint.setColorFilter(seen ? null : new PorterDuffColorFilter(getContext().getColor(R.color.panel_edge), PorterDuff.Mode.SRC_IN));
        still = !seen;
    }

    private void put(Bitmap a, Bitmap b, boolean cursed, boolean asleep, String badge, String description) {
        first = a == null ? null : Pixels.deep(a);
        second = b == null ? null : Pixels.deep(b);
        this.asleep = asleep;
        this.badge = badge;
        setBackgroundResource(cursed ? R.drawable.panel_curse : R.drawable.slot);
        setContentDescription(description);
        setClickable(false);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        if (first == null) return;
        float w = getWidth(), h = getHeight(), s = Math.min(w, h) * 0.8f, x = (w - s) / 2, y = (h - s) / 2;
        boolean alive = LiveText.moving() && !still;
        double t = SystemClock.uptimeMillis() / 1000.0 + phase;
        if (alive && !asleep) {
            // Breathing: a slow swell and a slight tilt
            float swell = 1 + 0.035f * (float) Math.sin(t * 2.1);
            c.scale(swell, swell, w / 2, y + s);
            c.rotate(2.5f * (float) Math.sin(t * 1.3), w / 2, h / 2);
        }
        paint.setAlpha(asleep ? 70 : 255);
        if (second == null) draw(c, first, x, y, s);
        else {
            draw(c, first, x, y, s * 0.64f);
            draw(c, second, x + s * 0.36f, y + s * 0.36f, s * 0.64f);
        }
        text.setTextSize(h * 0.3f);
        if (asleep) c.drawText("zzz", w * 0.9f, h * (0.35f + (alive ? 0.05f * (float) Math.sin(t * 2) : 0)), text);
        if (badge != null) c.drawText(badge, w * 0.92f, h * 0.92f, text);
        if (alive) postInvalidateDelayed(LiveText.nextFrame());
    }

    private void draw(Canvas c, Bitmap b, float x, float y, float s) {
        box.set(x, y, x + s, y + s);
        c.drawBitmap(b, null, box, paint);
    }
}
