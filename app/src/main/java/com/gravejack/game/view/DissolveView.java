package com.gravejack.game.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

/** Covers a new screen in ink, then breaks up into dithered blocks from the top down and removes itself. */
public class DissolveView extends View {
    private static final int BLOCK_DP = 8, INK = 0xFF07060D, EDGE = 0xFF3D1773;
    /** How much later the bottom row starts than the top one. */
    private static final float SLOPE = 0.8f, EDGE_WIDTH = 0.16f;
    private final Paint paint = Pixels.paint();
    private final Rect all = new Rect();
    private final ValueAnimator clock = ValueAnimator.ofFloat(0, 1);
    private Bitmap blocks;
    private int[] px;

    public DissolveView(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        clock.setStartDelay(100);
        clock.setDuration(520);
        clock.setInterpolator(null);
        clock.addUpdateListener(a -> invalidate());
        clock.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                setVisibility(GONE);
                post(() -> {
                    if (getParent() != null) ((ViewGroup) getParent()).removeView(DissolveView.this);
                });
            }
        });
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        clock.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        clock.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w == 0 || h == 0) return;
        int side = Math.max(1, Math.round(BLOCK_DP * getResources().getDisplayMetrics().density));
        int columns = (w + side - 1) / side, rows = (h + side - 1) / side;
        blocks = Bitmap.createBitmap(columns, rows, Bitmap.Config.ARGB_8888);
        px = new int[columns * rows];
        all.set(0, 0, columns * side, rows * side);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (blocks == null) return;
        int columns = blocks.getWidth(), rows = blocks.getHeight();
        float reach = (float) clock.getAnimatedValue() * (1 + SLOPE + EDGE_WIDTH);
        for (int y = 0; y < rows; y++)
            for (int x = 0; x < columns; x++) {
                float past = reach - SLOPE * y / rows - Dither.at(x, y);
                px[y * columns + x] = past <= 0 ? INK : past < EDGE_WIDTH ? EDGE : 0;
            }
        blocks.setPixels(px, 0, columns, 0, 0, columns, rows);
        c.drawBitmap(blocks, null, all, paint);
    }
}
