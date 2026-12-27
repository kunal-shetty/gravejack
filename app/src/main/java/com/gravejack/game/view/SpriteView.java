package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/** Plays one sprite sheet animation. */
public class SpriteView extends View {
    private final Paint paint = Pixels.paint();
    private final Rect from = new Rect();
    private final RectF to = new RectF();
    private Fx fx;
    private Bitmap sheet;
    private boolean loop;
    private long start;
    private Runnable onEnd;

    public SpriteView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void play(Fx fx, boolean loop, Runnable onEnd) {
        this.fx = fx;
        this.loop = loop;
        this.onEnd = onEnd;
        sheet = Pixels.get(getContext(), fx.res);
        start = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (fx == null) return;
        int frame = (int) ((SystemClock.uptimeMillis() - start) * fx.fps / 1000);
        if (frame >= fx.frames && !loop) {
            fx = null;
            if (onEnd != null) post(onEnd);
            return;
        }
        frame %= fx.frames;
        int x = frame % fx.columns * fx.w, y = frame / fx.columns * fx.h;
        from.set(x, y, x + fx.w, y + fx.h);
        float s = Math.min((float) getWidth() / fx.w, (float) getHeight() / fx.h);
        float left = (getWidth() - fx.w * s) / 2, top = (getHeight() - fx.h * s) / 2;
        to.set(left, top, left + fx.w * s, top + fx.h * s);
        canvas.drawBitmap(sheet, from, to, paint);
        postInvalidateDelayed(loop ? LiveText.nextFrame() : 1000 / fx.fps);
    }
}
