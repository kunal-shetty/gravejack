package com.gravejack.game.view;

import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.gravejack.game.R;

/** Sprite sheets exported from pixelfx (MIT, see assets/licenses.txt). */
public enum Fx {
    SPIRIT(R.drawable.fx_spirit_flame, 80, 124, 9, 45, 15),
    COIN(R.drawable.fx_coin_spin, 56, 56, 5, 24, 15),
    CURSED(R.drawable.fx_cursed, 64, 84, 7, 36, 15),
    BURST(R.drawable.fx_collect_burst, 112, 108, 7, 42, 30),
    SPARK(R.drawable.fx_hit_spark, 136, 80, 4, 16, 30),
    SOUL(R.drawable.fx_soul_rise, 96, 140, 9, 49, 15),
    HANDS(R.drawable.fx_grasping_hands, 200, 116, 6, 48, 15);

    final int res, w, h, columns, frames, fps;

    Fx(int res, int w, int h, int columns, int frames, int fps) {
        this.res = res;
        this.w = w;
        this.h = h;
        this.columns = columns;
        this.frames = frames;
        this.fps = fps;
    }

    /** Plays the effect once, centred on a point of the overlay. */
    public void playAt(FrameLayout overlay, float x, float y, int widthPx) {
        SpriteView v = new SpriteView(overlay.getContext(), null);
        int height = widthPx * h / w;
        overlay.addView(v, new FrameLayout.LayoutParams(widthPx, height));
        v.setX(x - widthPx / 2f);
        v.setY(y - height / 2f);
        v.play(this, false, () -> ((ViewGroup) v.getParent()).removeView(v));
    }
}
