package com.gravejack.game.rules;

/** Things worth doing once. Some open a deck or let a relic appear in the market. */
public enum Achievement {
    PAID("First Payment", "Survive a round"),
    REAPED("Not Today", "Survive a Reaper’s round"),
    FREE("You Walk Free", "Win a run", DeckType.PAUPER, null),
    FLUSHES("Bad Blood", "Play 4 flushes in one run", DeckType.BLOOD, null),
    LIGHT("Travel Light", "Survive a Reaper’s round on night 2 or later with 2 relics or fewer", DeckType.HOLLOW, null),
    FOUR("Four Horsemen", "Play Four of a Kind", null, CharmType.HEARSE),
    SFLUSH("Royal Funeral", "Play a Straight Flush"),
    FIVE("Dead Man’s Hand", "Play Five of a Kind"),
    BIG("Soul Broker", "Earn 10,000 souls with one hand", null, CharmType.QUILL),
    HUGE("Soul Baron", "Earn 100,000 souls with one hand"),
    FUSED("Better Together", "Fuse two relics"),
    CURSED("Cursed Company", "Hold 3 cursed relics at once", null, CharmType.XDEBT),
    RICH("Grave Goods", "Hold 40 coins"),
    LAST("Final Breath", "Survive a round on your last play", null, CharmType.URN),
    ONCE("One and Done", "Pay a whole round with one hand"),
    MOON("By Moonlight", "Finish a Reaper’s round under a full moon"),
    DAILY("Every Day Is Your Last", "Finish a scored daily run"),
    BROTHERS("Family Reunion", "Beat all five named Reapers"),
    TIER("Hard Bargain", "Win a run on tier 3 or higher"),
    NIGHTS("No Rest", "Reach night 8");

    public final String label, text;
    /** What this opens, or null. */
    public final DeckType deck;
    public final CharmType relic;

    Achievement(String label, String text) {
        this(label, text, null, null);
    }

    Achievement(String label, String text, DeckType deck, CharmType relic) {
        this.label = label;
        this.text = text;
        this.deck = deck;
        this.relic = relic;
    }

    /** What the player gets for it, or null. */
    public String reward() {
        if (this == FREE) return deck.label + " and endless runs";
        return deck != null ? deck.label : relic != null ? relic.label + " in the market" : null;
    }

    /** The achievement that opens a deck, or null if it was never closed. */
    public static Achievement opening(DeckType deck) {
        for (Achievement a : values()) if (a.deck == deck) return a;
        return null;
    }

    public static Achievement opening(CharmType relic) {
        for (Achievement a : values()) if (a.relic == relic) return a;
        return null;
    }
}
