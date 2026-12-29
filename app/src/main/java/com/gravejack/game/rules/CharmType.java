package com.gravejack.game.rules;

/** Every relic (called charms in code). onCard runs for each scoring card, onHand once after all the cards. */
public enum CharmType {
    STONE("Grave Stone", 4, "+5 curse") {
        @Override void onHand(Tally t) { t.addCurse(5); }
    },
    RING("Blood Ring", 5, "Each scored Blood card gives +3 curse") {
        @Override void onCard(Card c, Tally t) { if (c.suit == 1) t.addCurse(3); }
    },
    KEY("Moon Key", 5, "Each scored Moon card gives +3 curse") {
        @Override void onCard(Card c, Tally t) { if (c.suit == 0) t.addCurse(3); }
    },
    LEAF("Dead Vine", 5, "Each scored Vine card gives +30 bones") {
        @Override void onCard(Card c, Tally t) { if (c.suit == 2) t.addBones(30); }
    },
    JAM("Pickled Skull", 5, "Each scored Skull card gives +30 bones") {
        @Override void onCard(Card c, Tally t) { if (c.suit == 3) t.addBones(30); }
    },
    BELLS("Funeral Bells", 4, "+9 curse if the hand contains a pair") {
        @Override void onHand(Tally t) { if (t.type.hasPair()) t.addCurse(9); }
    },
    LADDER("Grave Ladder", 5, "+90 bones and +6 curse if the hand contains a straight") {
        @Override void onHand(Tally t) {
            if (!t.type.hasStraight()) return;
            t.addBones(90);
            t.addCurse(6);
        }
    },
    FAN("Widow’s Fan", 7, "×2 curse if the hand contains a flush") {
        @Override void onHand(Tally t) { if (t.type.hasFlush()) t.timesCurse(2); }
    },
    CLOVER("Wilted Clover", 7, "×1.5 curse if the hand contains three of a kind") {
        @Override void onHand(Tally t) { if (t.type.hasThree()) t.timesCurse(1.5); }
    },
    SPOOL("Thread of Fate", 5, "+4 curse for each swap you have left") {
        @Override void onHand(Tally t) { if (t.game.swaps > 0) t.addCurse(4 * t.game.swaps); }
    },
    MATCH("Last Match", 7, "×3 curse on the final play of a round") {
        @Override void onHand(Tally t) { if (t.game.plays == 1) t.timesCurse(3); }
    },
    DIAL("Moon Dial", 7, "×2 curse while the moon is full") {
        @Override void onHand(Tally t) { if (t.game.moon == Game.FULL_MOON && !t.game.moonOff()) t.timesCurse(2); }
    },
    PURSE("Ferryman’s Purse", 6, "+2 curse for every 4 coins you hold") {
        @Override void onHand(Tally t) { if (t.game.coins > 3) t.addCurse(2 * (t.game.coins / 4)); }
    },
    ACORN("Rotten Acorn", 5, "Each scored 2, 3, 4 or 5 gives +10 bones and +3 curse") {
        @Override void onCard(Card c, Tally t) {
            if (c.rank > 5) return;
            t.addBones(10);
            t.addCurse(3);
        }
    },
    CROWN("Bone Crown", 6, "Each scored J, Q or K gives +4 curse") {
        @Override void onCard(Card c, Tally t) { if (c.rank > 10 && c.rank < 14) t.addCurse(4); }
    },
    CANDLE("Wake Candle", 6, "Gains +1 curse every time you play a hand") {
        @Override void onHand(Tally t) { if (t.charm.growth > 0) t.addCurse(t.charm.growth); }
    },
    YARN("Cobweb Ball", 6, "Gains +3 bones for every card you swap away") {
        @Override void onHand(Tally t) { if (t.charm.growth > 0) t.addBones(t.charm.growth); }
    },
    BUTTON("Doll’s Button", 6, "×2 curse if you play 3 cards or fewer") {
        @Override void onHand(Tally t) { if (t.played.size() < 4) t.timesCurse(2); }
    },
    BRACE("Relic Bracelet", 5, "+3 curse for each relic you hold") {
        @Override void onHand(Tally t) { t.addCurse(3 * t.game.charms.size()); }
    },
    WHISTLE("Bone Whistle", 7, "The first scored card scores two more times"),
    MIRROR("Haunted Mirror", 8, "Copies the scoring power of the relic to its right"),
    TOOTH("Gold Tooth", 5, "Earn 4 extra coins after each round"),
    BAG("Coffin Case", 6, "+1 hand size"),
    CLOCK("Stopped Clock", 7, "+1 play each round"),
    SPADE("Gravedigger’s Spade", 5, "+1 curse for every 4 cards left in the deck") {
        @Override void onHand(Tally t) { if (t.game.draw.size() > 3) t.addCurse(t.game.draw.size() / 4); }
    },
    NAIL("Coffin Nail", 5, "+14 curse if all 5 cards score") {
        @Override void onHand(Tally t) { if (t.type.usesFive()) t.addCurse(14); }
    },
    DICE("Knucklebones", 5, "Each scored 6, 7, 8 or 9 gives +20 bones") {
        @Override void onCard(Card c, Tally t) { if (c.rank > 5 && c.rank < 10) t.addBones(20); }
    },
    VEIL("Widow’s Veil", 5, "×1.5 curse if you play no J, Q or K") {
        @Override void onHand(Tally t) {
            for (Card c : t.played) if (c.rank > 10 && c.rank < 14) return;
            t.timesCurse(1.5);
        }
    },
    ROSARY("Black Rosary", 5, "+10 curse the first time you play each hand in a round") {
        @Override void onHand(Tally t) { if (!t.game.used.contains(t.type)) t.addCurse(10); }
    },
    QUILL("Raven Quill", 6, "+4 curse for each level of the hand you play") {
        @Override void onHand(Tally t) { t.addCurse(4 * t.game.level(t.type)); }
    },
    HEARSE("Hearse", 5, "The last scored card scores one more time"),
    EPITAPH("Epitaph", 6, "×2 curse if you play Two Pair or a Full House") {
        @Override void onHand(Tally t) { if (t.type == HandType.TWO || t.type == HandType.FULL) t.timesCurse(2); }
    },
    URN("Ash Urn", 6, "Gains +4 curse after each round you survive") {
        @Override void onHand(Tally t) { if (t.charm.growth > 0) t.addCurse(t.charm.growth); }
    },
    GLOVES("Pickpocket’s Gloves", 4, "+1 swap each round"),
    XBELL("Cracked Bell", 5, "×3 curse, but one fewer play each round") {
        @Override void onHand(Tally t) { t.timesCurse(3); }
    },
    XCOIN("Cursed Coin", 4, "×2.5 curse while you hold 4 or more coins, but costs 4 coins after each round") {
        @Override void onHand(Tally t) { if (t.game.coins >= 4) t.timesCurse(2.5); }
    },
    XGLASS("Black Hourglass", 4, "+20 curse, but two fewer swaps each round") {
        @Override void onHand(Tally t) { t.addCurse(20); }
    },
    XCHAIN("Iron Chain", 5, "×3 curse, but hand size drops by 2") {
        @Override void onHand(Tally t) { t.timesCurse(3); }
    },
    XEYE("Glass Eye", 4, "×2 curse, but the moon never helps you") {
        @Override void onHand(Tally t) { t.timesCurse(2); }
    },
    XDEBT("Blood Debt", 6, "×2.5 curse, but you owe 25% more each round") {
        @Override void onHand(Tally t) { t.timesCurse(2.5); }
    },
    XVOW("Vow of Silence", 5, "×2 curse, but interest and unused plays pay nothing") {
        @Override void onHand(Tally t) { t.timesCurse(2); }
    };

    public final String label, text;
    public final int cost;

    CharmType(String label, int cost, String text) {
        this.label = label;
        this.cost = cost;
        this.text = text;
    }

    void onCard(Card c, Tally t) {}

    void onHand(Tally t) {}

    /** Cursed charms are strong, have a drawback and can't be sold. */
    public boolean cursed() {
        return ordinal() >= XBELL.ordinal();
    }

    /** What the charm gains as it grows, or null if it doesn't. */
    public String growthUnit() {
        return this == CANDLE || this == URN ? "curse" : this == YARN ? "bones" : null;
    }
}
