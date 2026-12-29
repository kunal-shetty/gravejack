package com.gravejack.game.rules;

/** The deck a run starts with. */
public enum DeckType {
    STANDARD("Standard", "All 52 cards", 1),
    PAUPER("Pauper’s Deck", "No J, Q or K, but one more swap. You owe a little more", 1.2),
    BLOOD("Blood Oath", "Only Blood and Skull, two of every card. You owe far more", 1.6),
    HOLLOW("Hollow Deck", "10 cards and a relic slot missing. Starts with a relic, and you owe less", 0.65);

    /** How many cards the Hollow Deck lacks. */
    static final int MISSING = 10;

    public final String label, text;
    /** Every goal is multiplied by this. */
    final double debt;

    DeckType(String label, String text, double debt) {
        this.label = label;
        this.text = text;
        this.debt = debt;
    }

    /** Puts the starting cards into a new run. */
    void fill(Game g, Rng chance) {
        for (int s = 0; s < 4; s++)
            for (int r = 2; r <= 14; r++) {
                if (this == PAUPER && r > 10 && r < 14) continue;
                int suit = this == BLOOD ? s % 2 * 2 + 1 : s;
                g.deck.add(new Card(g.nextId++, r, suit, Card.Coat.NONE));
            }
        if (this == HOLLOW) for (int i = 0; i < MISSING; i++) g.deck.remove(chance.nextInt(g.deck.size()));
    }

    int size() {
        return this == PAUPER ? 40 : this == HOLLOW ? 52 - MISSING : 52;
    }
}
