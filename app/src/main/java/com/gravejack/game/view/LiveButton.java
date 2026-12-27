package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.widget.Button;

/** A Button whose letters move. See {@link LiveText}. */
public class LiveButton extends Button {
    private final LiveText live = new LiveText(this, 0.7f);

    public LiveButton(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public LiveButton(Context context, AttributeSet attrs, int styleAttr, int styleRes) {
        super(context, attrs, styleAttr, styleRes);
    }

    public void setSpoken() {
        live.spoken = true;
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
