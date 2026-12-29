package com.gravejack.game;

import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.StormType;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/** What the Reaper says. Lines are short enough to fit his speech bubble, and never repeat back to back. */
final class Banter {
    static final String[] HELLO = {"Sit. Let us play.", "You again.", "Shall we begin?", "Your deal, mortal."};
    static final String[] ANGRY = {"My table. My rules.", "No more games.", "Now I play for real."};
    static final String[] SINGLE = {"That one? Really?", "One lonely card.", "I saw that.", "Hmm. Go on.", "Are you sure?"};
    static final String[] NOTHING = {"I see no hand there.", "Is that a plan?", "Bold. And bad.", "Bluffing Death?"};
    static final String[] SMALL = {"A pair. How sweet.", "I have seen better.", "Cute.", "That is a start."};
    static final String[] GOOD = {"Oh. That is a hand.", "Careful now.", "I do not like that.", "Hm. You can play."};
    static final String[] GREAT = {"Where did you get that?!", "You are cheating.", "Impossible.", "Put those down."};
    static final String[] PLAY = {"Show me.", "Let us see it.", "So be it.", "Look at me. Now play."};
    static final String[] POOR = {"Is that all?", "Crumbs.", "My candles pay more.", "I felt nothing."};
    static final String[] FAIR = {"Fine. I will count it.", "Souls are souls.", "Not bad. For you."};
    static final String[] RICH = {"My souls!", "Stop that.", "That one hurt.", "You will regret this."};
    static final String[] SWAP = {"Running from them?", "New cards, same fate.", "Take these, then.", "Picky, picky."};
    static final String[] LAST = {"One hand left. Tick tock.", "Last chance.", "Make it count."};
    static final String[] DECK = {"Counting cards?", "I shuffled. Trust me."};
    static final String[] LOST = {"Mine."};
    static final String[] WON = {"Bah. Paid in full."};
    static final String[][] ALL = {HELLO, ANGRY, SINGLE, NOTHING, SMALL, GOOD, GREAT, PLAY, POOR, FAIR, RICH, SWAP, LAST, DECK, LOST, WON};

    /** The named Reapers, each with lines for sitting down and for a hand being played. */
    private static final Map<StormType, String[][]> NAMED = new EnumMap<>(StormType.class);
    static {
        NAMED.put(StormType.COLLECTOR, new String[][]{{"Every card has its price.", "I take coins. Many coins."}, {"Clink, clink.", "On the ledger it goes.", "Swap. Go on. Swap."}});
        NAMED.put(StormType.TWIN, new String[][]{{"We will watch you.", "One of us is kind."}, {"He was not impressed.", "Do better. We said better.", "Again! No, again!"}});
        NAMED.put(StormType.TAILOR, new String[][]{{"Hold still. A stitch.", "That suit does not fit."}, {"Snip.", "I will take that in.", "Out of fashion."}});
        NAMED.put(StormType.JUDGE, new String[][]{{"All rise. Now sit.", "Three cards. No fewer."}, {"Let the record show it.", "Hm. I will allow it.", "Order! Order!"}});
        NAMED.put(StormType.QUIET, new String[][]{{"...", "Shh."}, {"...", "Hm.", "Not telling."}});
    }

    private final Random random = new Random();
    private String last = "";

    String from(String[] lines) {
        String s;
        do s = lines[random.nextInt(lines.length)]; while (lines.length > 1 && s.equals(last));
        return last = s;
    }

    static String[] hello(StormType reaper) { return NAMED.get(reaper)[0]; }

    static String[] play(StormType reaper) { return NAMED.get(reaper)[1]; }

    /** A comment on the cards the player is holding up. */
    static String[] about(HandType type, int cards) {
        if (type == HandType.HIGH) return cards < 2 ? SINGLE : NOTHING;
        if (type == HandType.PAIR || type == HandType.TWO) return SMALL;
        return type.ordinal() <= HandType.FULL.ordinal() ? GREAT : GOOD;
    }

    /** A comment on a scored hand, by how much of the debt it paid. */
    static String[] paid(long souls, long goal) {
        return souls * 8 < goal ? POOR : souls * 3 < goal ? FAIR : RICH;
    }
}
