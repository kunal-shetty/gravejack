package com.gravejack.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import com.gravejack.game.R;

/**
 * How much of the debt is paid, as a row of cells. New souls arrive pale and then settle to violet,
 * the cell being filled is dithered, and a paid debt turns gold.
 */
public class SoulMeter extends View {
    private static final int CELLS = 24, HOLD_MS = 450;
    private static final int[] VIOLET = {0xFFC9A0FF, 0xFF8E4FE0, 0xFF5A249E}, GOLD = {0xFFFFE9A6, 0xFFF0B63C, 0xFFA86A1C},
            FRESH = {0xFFFFFFFF, 0xFFECE0FF, 0xFFC9A0FF}, EMPTY = {0xFF352A58, 0xFF292046, 0xFF1F1838};
    private final Paint paint = Pixels.paint();
    private float paid = -1, settled;
    private long changed;
    private final RectF box = new RectF();
    private Bitmap cells;
    private int[] px;

    public SoulMeter(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundResource(R.drawable.slot);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Takes the paid part of the debt, from 0 to 1. */
    public void setPaid(float part) {
        part = Math.max(0, Math.min(1, part));
        if (part == paid) return;
        if (paid < 0 || part < paid || !LiveText.moving()) settled = part; // a new round has nothing to celebrate
        paid = part;
        changed = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float u = 2 * getResources().getDisplayMetrics().density, inset = 2 * u;
        int wide = (int) ((getWidth() - 2 * inset) / u), high = Math.max(1, (int) ((getHeight() - 2 * inset) / u));
        if (wide <= 0) return;
        if (cells == null || cells.getWidth() != wide || cells.getHeight() != high) {
            cells = Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888);
            px = new int[wide * high];
        }
        long now = SystemClock.uptimeMillis();
        boolean moving = LiveText.moving();
        if (settled < paid && now - changed > HOLD_MS) settled = Math.min(paid, settled + 0.03f);
        int shine = moving && paid > 0 ? (int) (now / LiveText.FRAME % 60) - 6 : -99;
        for (int x = 0; x < wide; x++) {
            int cell = x * CELLS / wide;
            if ((x + 1) * CELLS / wide != cell && x < wide - 1) continue; // the gap between cells
            int[] full = cell < Math.round(settled * CELLS) || settled == paid ? paid >= 1 ? GOLD : VIOLET : FRESH;
            float part = paid * CELLS - cell;
            for (int y = 0; y < high; y++) {
                int[] tone = part >= 1 || part > Dither.at(x, y) ? full : EMPTY;
                int shade = y == 0 ? 0 : y == high - 1 ? 2 : 1;
                if (tone != EMPTY && Math.abs(cell - shine) < 1) shade = 0;
                px[y * wide + x] = tone[shade];
            }
        }
        cells.setPixels(px, 0, wide, 0, 0, wide, high);
        box.set(inset, inset, inset + wide * u, inset + high * u);
        c.drawBitmap(cells, null, box, paint);
        if (moving && paid > 0) postInvalidateDelayed(LiveText.nextFrame());
    }
}
