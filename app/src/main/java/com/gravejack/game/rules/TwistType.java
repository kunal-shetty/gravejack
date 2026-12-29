package com.gravejack.game.rules;

/** Lasting changes in endless play. A new one replaces the last every third night. */
public enum TwistType {
    SHADOWS("Long Shadows", "You owe 25% more, but each round pays 4 more coins"),
    VEIL("Thin Veil", "×1.5 curse on every hand, but one fewer play each round"),
    GRAVE("Wide Grave", "+2 hand size, but one fewer swap each round"),
    MOON("Red Moon", "The full moon gives ×3 curse, but the other phases give nothing"),
    FAIR("Night Fair", "The market sells 2 more relics, but everything costs 1 more");

    public final String label, text;

    TwistType(String label, String text) {
        this.label = label;
        this.text = text;
    }
}
