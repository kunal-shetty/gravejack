package com.gravejack.game.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class RngTest {
    /** Published SplitMix64 results. If these change, every shared seed and daily run changes with them. */
    @Test
    public void numbersNeverChange() {
        Rng r = new Rng(1234567);
        for (long want : new long[]{6457827717110365317L, 3203168211198807973L, -8629252141511181193L, 4593380528125082431L, -2037821214251327795L})
            assertEquals(want, r.nextLong());
    }

    @Test
    public void numbersAreEven() {
        Rng r = new Rng(5);
        int[] seen = new int[7];
        for (int i = 0; i < 70000; i++) seen[r.nextInt(7)]++;
        for (int n : seen) assertEquals(10000, n, 500);
        double sum = 0;
        for (int i = 0; i < 10000; i++) {
            double d = r.nextDouble();
            assertTrue(d >= 0 && d < 1);
            sum += d;
        }
        assertEquals(5000, sum, 150);
    }

    /** What a player buys must not change the cards dealt or the rules met later on. */
    @Test
    public void marketLeavesOtherStreamsAlone() {
        for (int seed = 0; seed < 200; seed++) {
            Game quiet = Game.newRun(seed), busy = Game.newRun(seed);
            for (Game g : new Game[]{quiet, busy}) {
                g.goal = 1;
                if (g == busy) g.swap(new ArrayList<>(g.hand.subList(0, 3)));
                g.play(new ArrayList<>(g.hand.subList(0, 1)));
                g.openShop();
            }
            busy.coins = 100;
            for (int i = 0; i < 4; i++) {
                busy.restock();
                busy.buy(0);
            }
            busy.deck.remove(busy.card(30));
            quiet.startRound();
            busy.startRound();
            assertEquals(quiet.storms, busy.storms);
            List<Integer> a = order(quiet), b = order(busy);
            a.remove((Integer) 30);
            assertEquals("one lost card leaves the rest in order", a, b);
        }
    }

    /** The whole deck as shuffled for this round, by card id. */
    private static List<Integer> order(Game g) {
        List<Card> cards = new ArrayList<>(g.deck);
        new Rng(Rng.seed(g.seed, g.night * 100L + g.watch * 10L + 2)).shuffleCards(cards);
        assertTrue("the hand comes off the top", g.hand.containsAll(cards.subList(cards.size() - g.handSize, cards.size())));
        List<Integer> ids = new ArrayList<>();
        for (Card c : cards) ids.add(c.id);
        return ids;
    }
}
