package com.gravejack.game.rules;

/** Poker hands, strongest first, with base values and the gain per level. */
public enum HandType {
    FIVE("Five of a Kind", 95, 8, 28, 2),
    SFLUSH("Straight Flush", 105, 8, 36, 3),
    FOUR("Four of a Kind", 52, 5, 22, 2),
    FULL("Full House", 44, 4, 24, 2),
    FLUSH("Flush", 38, 4, 18, 2),
    STRAIGHT("Straight", 36, 4, 28, 2),
    THREE("Three of a Kind", 24, 3, 16, 1),
    TWO("Two Pair", 22, 2, 18, 1),
    PAIR("Pair", 12, 2, 14, 1),
    HIGH("High Card", 6, 1, 10, 1);

    public final String label;
    public final int bones, curse, bonesUp, curseUp;

    HandType(String label, int bones, int curse, int bonesUp, int curseUp) {
        this.label = label;
        this.bones = bones;
        this.curse = curse;
        this.bonesUp = bonesUp;
        this.curseUp = curseUp;
    }

    public int bonesAt(int level) {
        return bones + bonesUp * (level - 1);
    }

    public int curseAt(int level) {
        return curse + curseUp * (level - 1);
    }

    public boolean hasPair() {
        return this == PAIR || this == TWO || this == FULL || hasThree();
    }

    public boolean hasThree() {
        return this == THREE || this == FULL || this == FOUR || this == FIVE;
    }

    public boolean hasStraight() {
        return this == STRAIGHT || this == SFLUSH;
    }

    /** True for hands in which all five cards score. */
    public boolean usesFive() {
        return this == FIVE || this == FULL || hasStraight() || hasFlush();
    }

    public boolean hasFlush() {
        return this == FLUSH || this == SFLUSH;
    }
}
