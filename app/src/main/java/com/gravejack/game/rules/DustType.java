package com.gravejack.game.rules;

/** Market dusts that change cards in the deck. */
public enum DustType {
    WAXED("Bone Dust", 4, 2, "Coat up to 2 cards: +40 bones when scored"),
    FLARING("Blood Dust", 4, 2, "Coat up to 2 cards: +5 curse when scored"),
    PRISM("Ghost Dust", 5, 1, "Coat 1 card: ×1.5 curse when scored"),
    SNUFF("Gravedigger", 4, 2, "Remove up to 2 cards. A deck can lose " + Game.MAX_LOST + " at most"),
    SPORE("Grave Twin", 5, 1, "Add a copy of 1 card to your deck"),
    DYE("Suit Dye", 4, 3, "Turn up to 3 cards into ");

    public final String label, text;
    public final int cost, max;

    DustType(String label, int cost, int max, String text) {
        this.label = label;
        this.cost = cost;
        this.max = max;
        this.text = text;
    }
}
