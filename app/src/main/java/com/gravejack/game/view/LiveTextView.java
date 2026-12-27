package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.widget.TextView;

/** A TextView whose letters move. See {@link LiveText}. */
public class LiveTextView extends TextView {
    private final LiveText live = new LiveText(this, 1f);

    public LiveTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public LiveTextView(Context context, AttributeSet attrs, int styleAttr, int styleRes) {
        super(context, attrs, styleAttr, styleRes);
    }

    public void setSpoken() {
        live.spoken = true;
    }

    /** For headings: new text sharpens out of big blocks, at first after a delay. */
    public void setResolves(int delayMs) {
        live.notBefore = SystemClock.uptimeMillis() + delayMs;
        live.resolves = true;
        live.textChanged();
    }

    /** For the game's name: letters drag a violet trail. */
    public void setTrails() {
        live.trails = true;
    }

    @Override
    public void setText(CharSequence text, BufferType type) {
        boolean same = String.valueOf(text).contentEquals(getText() == null ? "" : getText());
        super.setText(text, type);
        if (live != null && !same) live.textChanged(); // null while the parent constructor runs
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!live.draw(canvas)) super.onDraw(canvas);
    }
}
