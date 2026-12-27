package com.gravejack.game.rules;

import java.util.ArrayList;
import java.util.List;

/** Works out which poker hand a set of 1 to 5 cards makes, and which cards score. */
public final class HandEvaluator {
    public static final class Result {
        public final HandType type;
        /** Scoring cards, in the order they were played. */
        public final List<Card> scoring;

        Result(HandType type, List<Card> scoring) {
            this.type = type;
            this.scoring = scoring;
        }
    }

    private HandEvaluator() {}

    public static Result evaluate(List<Card> cards) {
        int[] count = new int[15];
        for (Card c : cards) count[c.rank]++;
        int first = 0, second = 0, topRank = 0, distinct = 0, low = 15, high = 0;
        for (int r = 14; r >= 2; r--) {
            int n = count[r];
            if (n == 0) continue;
            distinct++;
            low = Math.min(low, r);
            high = Math.max(high, r);
            if (n > first) {
                second = first;
                first = n;
                topRank = r;
            } else if (n > second) {
                second = n;
            }
        }
        boolean flush = cards.size() == 5;
        for (Card c : cards) flush &= c.suit == cards.get(0).suit;
        boolean wheel = count[14] > 0 && count[2] > 0 && count[3] > 0 && count[4] > 0 && count[5] > 0;
        boolean straight = distinct == 5 && (high - low == 4 || wheel);

        if (first == 5) return new Result(HandType.FIVE, cards);
        if (straight && flush) return new Result(HandType.SFLUSH, cards);
        if (first == 4) return new Result(HandType.FOUR, ofRank(cards, topRank));
        if (first == 3 && second == 2) return new Result(HandType.FULL, cards);
        if (flush) return new Result(HandType.FLUSH, cards);
        if (straight) return new Result(HandType.STRAIGHT, cards);
        if (first == 3) return new Result(HandType.THREE, ofRank(cards, topRank));
        if (first == 2 && second == 2) {
            List<Card> pairs = new ArrayList<>();
            for (Card c : cards) if (count[c.rank] == 2) pairs.add(c);
            return new Result(HandType.TWO, pairs);
        }
        return new Result(first == 2 ? HandType.PAIR : HandType.HIGH, ofRank(cards, topRank));
    }

    private static List<Card> ofRank(List<Card> cards, int rank) {
        List<Card> out = new ArrayList<>();
        for (Card c : cards) if (c.rank == rank) out.add(c);
        return out;
    }
}
