package com.gravejack.game.view;

import java.util.Random;

/** The voxel models in the graveyard scene. */
final class Models {
    private Models() {}

    /** The hooded Reaper, facing down-left across the table. */
    static Voxels reaper(boolean angry, boolean blink) {
        int robe = 0xFF3A2B66, fold = 0xFF2C2050, dark = 0xFF0A0712, bone = 0xFFEFE6C8, shadowBone = 0xFFCDBF9A, eye = angry ? 0xFFFF3B55 : 0xFFB45CFF;
        Voxels v = new Voxels(26, 16, 46);
        for (int z = 0; z < 20; z++) {
            double t = z / 19.0;
            v.disc(10, 7, z, 10 - 4 * t * t, 6.5 - 1.5 * t, z % 5 == 0 ? fold : robe);
        }
        for (int z = 17; z < 34; z++) {
            double t = Math.max(0, (z - 27) / 7.0), k = Math.sqrt(Math.max(0.06, 1 - t * t));
            v.disc(10, 7, z, 7 * k, 6 * k, robe);
        }
        v.box(9, 3, 33, 11, 6, 34, robe);
        // Hollow of the hood, then the skull set inside it
        v.box(5, 9, 18, 14, 15, 29, 0);
        v.box(5, 8, 18, 14, 9, 29, dark);
        v.box(6, 10, 20, 13, 10, 28, bone);
        v.set(6, 10, 28, 0).set(13, 10, 28, 0).set(6, 10, 20, 0).set(13, 10, 20, 0).set(6, 10, 21, 0).set(13, 10, 21, 0);
        v.box(7, 10, 24, 8, 10, 26, dark).box(11, 10, 24, 12, 10, 26, dark);
        if (blink) v.box(7, 10, 25, 8, 10, 26, shadowBone).box(11, 10, 25, 12, 10, 26, shadowBone);
        else v.set(8, 10, 25, eye).set(11, 10, 25, eye).set(8, 10, 24, eye).set(11, 10, 24, eye);
        v.box(9, 10, 23, 10, 10, 23, dark);
        v.set(8, 10, 20, dark).set(10, 10, 20, dark).set(12, 10, 20, dark).set(7, 10, 21, shadowBone).set(12, 10, 21, shadowBone);
        // Sleeve, hand and scythe
        v.box(16, 5, 13, 20, 8, 17, robe).box(21, 4, 14, 23, 7, 16, bone);
        v.box(22, 4, 0, 22, 4, 43, 0xFF7A5638);
        for (int i = 0; i < 21; i++) {
            int z = 44 - i * i / 45;
            v.box(22 - i, 4, z - (i < 14 ? 2 : i < 18 ? 1 : 0), 22 - i, 4, z, i > 2 ? 0xFFC9CFDF : 0xFF8D92A6);
        }
        return v;
    }

    /** A headstone 5 deep and 23 wide. Its big face points down-right, or down-left if turned. */
    static Voxels stone(boolean turned) {
        int rock = 0xFF6D6A86, base = 0xFF514E68, moss = 0xFF3F5B43;
        int w = turned ? 25 : 7, d = turned ? 7 : 25;
        Voxels v = new Voxels(w, d, 26);
        v.box(0, 0, 0, w - 1, d - 1, 1, base);
        for (int i = 1; i <= 23; i++) {
            int rise = Math.min(Math.min(i - 1, 23 - i), 4), top = 21 + rise;
            for (int z = 2; z <= top; z++)
                for (int k = 1; k <= 5; k++) {
                    int c = z == 2 && i % 3 != 0 ? moss : rock;
                    if (turned) v.set(i, k, z, c);
                    else v.set(k, i, z, c);
                }
        }
        return v;
    }

    /** The card table with a draw pile that is taller the more cards are left. */
    static Voxels table(int cards, boolean angry) {
        int felt = angry ? 0xFF5E1A2B : 0xFF1F5145, rim = 0xFF5C3F2C;
        Voxels v = new Voxels(20, 20, 18);
        v.box(1, 1, 0, 3, 3, 6, 0xFF3F2B20).box(16, 1, 0, 18, 3, 6, 0xFF3F2B20).box(1, 16, 0, 3, 18, 6, 0xFF3F2B20).box(16, 16, 0, 18, 18, 6, 0xFF3F2B20);
        v.box(0, 0, 7, 19, 19, 8, rim).box(1, 1, 8, 18, 18, 8, felt);
        int pile = (cards + 5) / 6;
        for (int i = 0; i < pile; i++) v.box(12, 4, 9 + i, 16, 9, 9 + i, i % 2 == 0 ? 0xFFE4DCC8 : 0xFFB9AD90);
        if (pile > 0) v.box(12, 4, 8 + pile, 16, 9, 8 + pile, 0xFF7A35C8).box(13, 5, 8 + pile, 15, 8, 8 + pile, 0xFFA66BFF);
        for (int i = 0; i < 3; i++) v.box(3, 5 + i * 4, 9, 7, 7 + i * 4, 9, 0xFFE4DCC8).box(5, 6 + i * 4, 9, 5, 6 + i * 4, 9, i == 1 ? 0xFFB81F38 : 0xFF3D55C4);
        return v;
    }

    static Voxels candle() {
        return new Voxels(5, 5, 6).box(0, 0, 0, 4, 4, 0, 0xFF8A6A2E).box(1, 1, 1, 3, 3, 4, 0xFFEFE6C8).set(2, 2, 5, 0xFF231D33);
    }

    static Voxels pedestal() {
        return new Voxels(11, 11, 5).box(0, 0, 0, 10, 10, 0, 0xFF3D3A52).box(1, 1, 1, 9, 9, 3, 0xFF57546E).box(0, 0, 4, 10, 10, 4, 0xFF6D6A86);
    }

    /** A square of cemetery ground with paths, tufts and small far-off graves. */
    static Voxels ground(boolean angry) {
        int size = 96;
        int[] grass = angry ? new int[]{0xFF2B1220, 0xFF321525, 0xFF26101C} : new int[]{0xFF1C2136, 0xFF20273D, 0xFF191D30};
        Voxels v = new Voxels(size, size, 10);
        Random r = new Random(3);
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                v.set(x, y, 0, grass[(x / 4 + y / 4 + r.nextInt(2)) % 3]);
                if (r.nextInt(46) == 0) v.set(x, y, 1, angry ? 0xFF5A2036 : 0xFF35514A);
            }
        int far = angry ? 0xFF4A2036 : 0xFF3A3856;
        for (int[] g : new int[][]{{34, 14}, {48, 9}, {14, 34}, {9, 48}, {26, 24}, {62, 14}, {14, 62}})
            v.box(g[0], g[1], 1, g[0] + 4, g[1] + 1, 7, far).box(g[0] + 1, g[1], 8, g[0] + 3, g[1] + 1, 8, far);
        return v;
    }
}
