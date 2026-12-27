package com.gravejack.game.rules;

/** One thing for sale in the night market. Exactly one of the type fields is set. */
public final class Offer {
    public final CharmType charm;
    public final ItemType item;
    public final HandType wick;
    public final DustType dust;
    /** Target suit for Suit Dye. */
    public final int suit;
    public boolean sold;

    public Offer(CharmType charm, ItemType item, HandType wick, DustType dust, int suit) {
        this.charm = charm;
        this.item = item;
        this.wick = wick;
        this.dust = dust;
        this.suit = suit;
    }

    public int cost() {
        return charm != null ? charm.cost : item != null ? item.cost : wick != null ? 3 : dust.cost;
    }

    public String label() {
        return charm != null ? charm.label : item != null ? item.label : wick != null ? wick.label + " Rite" : dust.label;
    }

    public String text() {
        if (charm != null) return charm.text;
        if (item != null) return item.text;
        if (wick != null) return "Level up " + wick.label + ": +" + wick.bonesUp + " bones, +" + wick.curseUp + " curse";
        return dust == DustType.DYE ? dust.text + Card.SUITS[suit] : dust.text;
    }
}
