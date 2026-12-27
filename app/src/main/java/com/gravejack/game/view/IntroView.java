package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import com.gravejack.game.R;

/**
 * The opening: eyes open in the dark, a skull fades in around them, chuckles, and the title appears.
 * Everything fades. There are no flashes, lunges or loud noises.
 */
public class IntroView extends View {
    /** Moments in milliseconds. */
    public static final int EYES = 250, SKULL = 1250, LAUGH = 1950, TITLE = 2800, END = 4100;
    private static final String WHISPER = "fancy a game?", TITLE_TEXT = "GRAVEJACK";

    private final Paint paint = Pixels.paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Bitmap skull, jaw;
    private final long start = SystemClock.uptimeMillis();

    public IntroView(Context context) {
        super(context);
        skull = Pixels.get(context, R.drawable.intro_skull);
        jaw = Pixels.get(context, R.drawable.intro_jaw);
        text.setTypeface(getResources().getFont(R.font.jersey));
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription("Gravejack");
    }

    @Override
    protected void onDraw(Canvas c) {
        long t = SystemClock.uptimeMillis() - start;
        c.drawColor(0xFF000000);
        float leave = ramp(END - t, 0, 350);
        if (t >= EYES) skull(c, t, leave);
        if (t >= TITLE) {
            text.setTextSize(getWidth() * 0.15f);
            letters(c, TITLE_TEXT, getWidth() / 2f, getHeight() * 0.74f, t - TITLE, 45, (int) (255 * leave) << 24 | 0xC07BFF, getWidth() * 0.003f);
        } else if (t >= SKULL) {
            text.setTextSize(getWidth() * 0.085f);
            letters(c, WHISPER, getWidth() / 2f, getHeight() * 0.74f, t - SKULL, 55, 0xFFB9AEC9, getWidth() * 0.002f);
        }
        if (t < END) postInvalidateOnAnimation();
    }

    /** Rises from 0 to 1 between two moments. */
    private static float ramp(float t, float from, float to) {
        return Math.max(0, Math.min(1, (t - from) / (to - from)));
    }

    private void skull(Canvas c, long t, float leave) {
        float w = getWidth(), size = w * 0.6f, u = size / 96, laugh = ramp(t, LAUGH, LAUGH + 80) * (1 - ramp(t, LAUGH + 800, LAUGH + 900));
        float chuckle = laugh * (float) Math.abs(Math.sin((t - LAUGH) / 75.0));
        float left = (w - size) / 2, top = getHeight() * 0.3f + (float) Math.sin(t / 420.0) * 1.5f * u - chuckle * 2 * u;
        paint.setAlpha((int) (255 * ramp(t, SKULL, SKULL + 700) * leave));
        box.set(left, top + (70 + 8 * chuckle) * u, left + size, top + (110 + 8 * chuckle) * u);
        c.drawBitmap(jaw, null, box, paint);
        box.set(left, top, left + size, top + 96 * u);
        c.drawBitmap(skull, null, box, paint);

        // Eyes open slowly, with one blink
        float open = ramp(t, EYES, EYES + 700) * (1 - 0.9f * (ramp(t, 1500, 1570) - ramp(t, 1590, 1660)));
        for (int side = -1; side <= 1; side += 2)
            for (int k = 2; k >= 0; k--) {
                float x = w / 2 + side * 18 * u, y = top + 53 * u, half = (2 + k * 2) * u;
                paint.setColor((int) (new int[]{255, 190, 70}[k] * leave) << 24 | new int[]{0xF3E6FF, 0xA24BFF, 0x7A35C8}[k]);
                c.drawRect(x - half, y - half * open, x + half, y + half * open, paint);
            }
        paint.setColor(0xFFFFFFFF);
    }

    /** Letters arrive one at a time and never keep still. */
    private void letters(Canvas c, String s, float centre, float y, long t, int each, int color, float shake) {
        float x = centre - text.measureText(s) / 2;
        text.setColor(color);
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            float cw = text.measureText(ch);
            long age = t - (long) i * each;
            if (age >= 0) {
                float slam = age < 120 ? 1 + 0.4f * (1 - age / 120f) : 1;
                c.save();
                c.translate(x + cw / 2 + (float) Math.sin(t * 0.05 + i * 9) * shake, y + (float) Math.cos(t * 0.043 + i * 5) * shake);
                c.scale(slam, slam);
                c.drawText(ch, 0, 0, text);
                c.restore();
            }
            x += cw;
        }
    }
}
