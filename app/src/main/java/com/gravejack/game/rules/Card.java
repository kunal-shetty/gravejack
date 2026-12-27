package com.gravejack.game.rules;

/** One playing card. Rank runs from 2 to 14 (ace high). */
public final class Card {
    public static final String[] SUITS = {"Moon", "Blood", "Vine", "Skull"};

    /** A permanent coating added by market dust. */
    public enum Coat {
        NONE("", ""), WAXED("+40", "+40 bones"), FLARING("+5", "+5 curse"), PRISM("×1.5", "×1.5 curse");

        public final String tag, label;

        Coat(String tag, String label) {
            this.tag = tag;
            this.label = label;
        }
    }

    public final int id, rank;
    public int suit;
    public Coat coat;

    public Card(int id, int rank, int suit, Coat coat) {
        this.id = id;
        this.rank = rank;
        this.suit = suit;
        this.coat = coat;
    }

    public String rankName() {
        switch (rank) {
            case 11: return "J";
            case 12: return "Q";
            case 13: return "K";
            case 14: return "A";
            default: return String.valueOf(rank);
        }
    }

    /** bones this card adds when it scores. */
    public int pips() {
        return rank == 14 ? 11 : Math.min(10, rank);
    }
}
