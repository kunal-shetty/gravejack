package com.gravejack.game.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Plays thousands of careless runs to prove no sequence of actions breaks the game state. */
public class RandomRunsTest {
    @Test
    public void statesStayValid() {
        int markets = 0, fusions = 0, dusts = 0, items = 0;
        for (int seed = 0; seed < 3000; seed++) {
            Random r = new Random(seed);
            Game g = Game.newRun(seed, 1 + seed % 6, DeckType.values()[seed % 4]);
            for (int step = 0; step < 600 && g.screen != Game.Screen.LOST; step++) {
                if (g.screen == Game.Screen.ROUND) {
                    if (r.nextInt(4) == 0) g.goal = Math.min(g.goal, 50); // helps weak play reach later nights
                    List<Card> some = new ArrayList<>(g.hand);
                    Collections.shuffle(some, r);
                    some = new ArrayList<>(some.subList(0, Math.min(some.size(), 1 + r.nextInt(5))));
                    if (!g.pocket.isEmpty() && g.canUse(g.pocket.get(0), some.size()) && r.nextBoolean()) {
                        g.useItem(0, some);
                        items++;
                    } else if (g.swaps > 0 && r.nextBoolean()) g.swap(some);
                    else {
                        while (!g.canPlay(some.size())) some = new ArrayList<>(g.hand.subList(0, some.size() + 1));
                        g.play(some);
                    }
                    if (!g.charms.isEmpty()) {
                        int n = g.charms.size();
                        assertFalse("no selling mid-round", g.screen == Game.Screen.ROUND && g.sell(0));
                        assertEquals(n, g.charms.size());
                    }
                } else if (g.screen == Game.Screen.WON) {
                    g.openShop();
                    markets++;
                } else {
                    g.coins += r.nextInt(12);
                    for (int i = 0; i < g.stock.size(); i++) {
                        if (!r.nextBoolean() || !g.buy(i) || g.pendingDust < 0) continue;
                        Set<Integer> ids = new HashSet<>();
                        for (int n = g.stock.get(i).dust.max; n > 0; n--) ids.add(g.pendingCards.get(r.nextInt(8)));
                        g.applyDust(ids);
                        dusts++;
                    }
                    if (g.charms.size() > 1 && g.fuse(0, 1)) {
                        fusions++;
                        Charm c = g.charms.get(0);
                        assertFalse("one curse per fusion", c.type.cursed() && c.fused.type.cursed());
                    }
                    if (g.charms.size() == g.charmSlots()) g.sell(r.nextInt(g.charms.size()));
                    g.restock();
                    g.startRound();
                }
                valid(seed, g);
            }
        }
        assertTrue(markets > 1000 && fusions > 100 && dusts > 500 && items > 500);
    }

    private static void valid(int seed, Game g) {
        String at = "seed " + seed;
        assertTrue(at, g.coins >= 0);
        assertTrue(at, g.deck.size() >= g.minDeck());
        assertTrue(at, g.charms.size() <= g.charmSlots() && g.pocket.size() <= Game.POCKETS);
        assertTrue(at, g.moon >= 0 && g.moon < 4 && g.swaps >= 0 && g.plays >= 0);
        Set<Integer> ids = new HashSet<>();
        for (Card c : g.deck) assertTrue(at, ids.add(c.id));
        if (g.screen != Game.Screen.ROUND) return;
        assertTrue(at, !g.hand.isEmpty() && g.hand.size() <= g.handSize && g.plays > 0);
        Set<Integer> dealt = new HashSet<>();
        for (Card c : g.hand) assertTrue(at, dealt.add(c.id) && ids.contains(c.id));
        for (Card c : g.draw) assertTrue(at, dealt.add(c.id) && ids.contains(c.id));
    }
}
