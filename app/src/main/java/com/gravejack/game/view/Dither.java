package com.gravejack.game.view;

/** The ordered pattern that decides which pixels switch first when one shade fades into another. */
final class Dither {
    private Dither() {}

    /** A threshold between 0 and 1 for this pixel, repeating every 8 pixels. */
    static float at(int x, int y) {
        int v = 0;
        for (int bit = 0; bit < 3; bit++) {
            int a = x >> bit & 1, b = y >> bit & 1;
            v |= ((a ^ b) << 1 | b) << (2 * (2 - bit));
        }
        return (v + 0.5f) / 64;
    }
}
