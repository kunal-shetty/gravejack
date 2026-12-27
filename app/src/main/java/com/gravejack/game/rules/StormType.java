package com.gravejack.game.rules;

/** The Reaper’s rules, active in the last round of each night. */
public enum StormType {
    FOG("Grave Fog", ""),
    STILL("No Mercy", "no swaps"),
    DAMP("Brittle Bones", "base bones and curse are halved"),
    RESTLESS("Restless Dead", "each hand type works once"),
    CLOUD("Blind Moon", "the moon has no effect"),
    HAIL("Grasping Hands", "each play drags away 2 cards"),
    JINX("Jinx", ""),
    THIEF("Grave Robber", "your priciest relic is silenced"),
    /** Only appears on the final night. */
    LONG("The Long Dark", "a random relic sleeps each play");

    public final String label;
    private final String text;

    StormType(String label, String text) {
        this.label = label;
        this.text = text;
    }

    public String describe(Game g) {
        if (this == FOG) return Card.SUITS[g.stormSuit] + " cards score nothing";
        if (this == JINX) {
            HandType h = g.watch == Game.STORM && g.screen != Game.Screen.SHOP ? g.jinx : g.favourite();
            return h.label + " (your most played) scores half";
        }
        return text;
    }
}
