package com.gravejack.game.rules;

/** One-use pocket items. */
public enum ItemType {
    MOONSTONE("Moonstone", 3, "Turn the moon full right now"),
    BREEZE("Cold Draft", 3, "Shuffle your whole hand back and draw a new one"),
    SPARE("Borrowed Breath", 4, "+1 play this round"),
    FLASK("Marrow Flask", 3, "Your next hand gets +80 bones"),
    SPARK("Black Spark", 4, "Your next hand gets ×1.5 curse"),
    INK("Ink Drop", 3, "Selected cards (2 or 3) all take the suit of the leftmost one, for good"),
    CALM("Holy Water", 4, "Switch off every Reaper’s rule this round");

    public final String label, text;
    public final int cost;

    ItemType(String label, int cost, String text) {
        this.label = label;
        this.cost = cost;
        this.text = text;
    }
}
