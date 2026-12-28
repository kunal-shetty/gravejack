package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import com.gravejack.game.R;
import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.Game;

import java.util.Locale;
import java.util.Random;

/** A square picture of a daily result, drawn on a grid of 270 art pixels. */
public final class ShareCard {
    private static final int GRID = 270, SCALE = 4, MID = GRID / 2;

    private final Canvas canvas;
    private final Paint paint = Pixels.paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);

    private ShareCard(Context context, Bitmap onto) {
        canvas = new Canvas(onto);
        canvas.scale(SCALE, SCALE);
        text.setTypeface(context.getResources().getFont(R.font.jersey));
        text.setTextAlign(Paint.Align.CENTER);
    }

    public static Bitmap draw(Context context, Daily.Result r) {
        Bitmap out = Bitmap.createBitmap(GRID * SCALE, GRID * SCALE, Bitmap.Config.ARGB_8888);
        new ShareCard(context, out).paint(context, r);
        return out;
    }

    private void paint(Context context, Daily.Result r) {
        canvas.drawBitmap(sky(), 0, 0, paint);
        rect(6, 6, GRID - 6, GRID - 6, 0xFF5A4A86);
        rect(8, 8, GRID - 8, GRID - 8, 0xFF0A0713);
        canvas.save();
        canvas.clipRect(10, 10, GRID - 10, GRID - 10);
        canvas.drawBitmap(sky(), 0, 0, paint);
        canvas.restore();

        write("GRAVEJACK", MID, 38, 32, 0xFFECE7F7);
        write("Daily deal, " + Daily.name(r.date), MID, 54, 16, 0xFFA69DC2);
        canvas.drawBitmap(Pixels.get(context, R.drawable.reaper), null, new RectF(MID - 48, 60, MID + 48, 156), paint);

        write(String.format(Locale.US, "%,d", r.souls), MID, 183, 42, 0xFFFFE9A6);
        write("souls paid", MID, 197, 16, 0xFFA69DC2);
        for (int i = 0; i < Game.NIGHTS; i++) candle(MID + (i - (Game.NIGHTS - 1) / 2f) * 20, 224, i < r.nights);
        write(r.won() ? "Survived all " + Game.NIGHTS + " nights" : "Nights survived: " + r.nights + " of " + Game.NIGHTS, MID, 239, 16, r.won() ? 0xFFF0B63C : 0xFFECE7F7);
        write(r.best > 0 ? "Best hand: " + r.bestType.label + String.format(Locale.US, ", %,d", r.best) : "No hand scored", MID, 254, 16, 0xFFC07BFF);
    }

    private void candle(float x, float foot, boolean lit) {
        rect(x - 6, foot - 2, x + 6, foot, 0xFF8A6A2E);
        rect(x - 4, foot - 13, x + 4, foot - 2, lit ? 0xFFEFE6C8 : 0xFF544B6B);
        rect(x - 1, foot - 15, x + 1, foot - 13, 0xFF231D33);
        if (!lit) return;
        rect(x - 2, foot - 20, x + 2, foot - 15, 0xFFA24BFF);
        rect(x - 1, foot - 22, x + 1, foot - 16, 0xFFF3E6FF);
    }

    private void write(String s, float x, float y, float size, int color) {
        text.setTextSize(size);
        float wide = text.measureText(s);
        if (wide > GRID - 32) text.setTextSize(size * (GRID - 32) / wide);
        text.setColor(0xFF0A0713);
        canvas.drawText(s, x + 1.5f, y + 1.5f, text);
        text.setColor(color);
        canvas.drawText(s, x, y, text);
    }

    private void rect(float l, float t, float r, float b, int color) {
        paint.setColor(color);
        canvas.drawRect(l, t, r, b, paint);
        paint.setColor(0xFFFFFFFF);
    }

    /** The same dithered night as the rest of the game, with stars. */
    private static Bitmap sky() {
        int[] tones = {0xFF07060D, 0xFF0D0A19, 0xFF141027, 0xFF1D1638, 0xFF2C2050};
        int[] px = new int[GRID * GRID];
        for (int y = 0; y < GRID; y++)
            for (int x = 0; x < GRID; x++) px[y * GRID + x] = tones[(int) (y * 3.9f / GRID + Dither.at(x, y))];
        Random r = new Random(5);
        for (int i = 0; i < 70; i++) px[r.nextInt(GRID / 2) * GRID + r.nextInt(GRID)] = 0xFF8F80C4;
        return Bitmap.createBitmap(px, GRID, GRID, Bitmap.Config.ARGB_8888);
    }
}
