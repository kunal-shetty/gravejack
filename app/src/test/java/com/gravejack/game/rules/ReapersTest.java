package com.gravejack.game.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The rules of the named Reapers and the starting decks. */
public class ReapersTest {
    @Test
    public void collectorTakesACoinForEachCard() {
        Game g = facing(StormType.COLLECTOR);
        g.coins = 4;
        g.swap(first(g, 3));
        assertEquals(1, g.coins);
        g.swap(first(g, 3));
        assertEquals("never below nothing", 0, g.coins);
    }

    @Test
    public void twinWantsABetterSecondPlay() {
        Game g = facing(StormType.TWIN);
        long one = g.play(first(g, 1)).total; // the highest card
        assertTrue(one > 0);
        g.moon = 0;
        ScoreResult weak = g.play(new ArrayList<>(g.hand.subList(g.hand.size() - 1, g.hand.size())));
        assertTrue(weak.dead);
        assertEquals(0, weak.total);
        assertTrue("the third play is free again", g.play(first(g, 1)).total > 0);
    }

    @Test
    public void tailorPicksANewSuitEachPlay() {
        Game g = facing(StormType.TAILOR);
        for (int i = 0; i < 3; i++) {
            int suit = g.bareSuit;
            Card cut = null;
            for (Card c : g.hand) if (c.suit == suit) cut = c;
            if (cut != null) {
                ScoreResult r = Scorer.score(g, List.of(cut));
                assertEquals("only the hand's own bones", g.baseBones(HandType.HIGH) + (g.moon == 1 ? 20 : 0), r.bones, 0);
            }
            g.play(first(g, 1));
            assertNotEquals(suit, g.bareSuit);
        }
    }

    @Test
    public void judgeRefusesSmallHands() {
        Game g = facing(StormType.JUDGE);
        assertFalse(g.canPlay(2));
        assertTrue(g.canPlay(3));
        assertThrows(IllegalArgumentException.class, () -> g.play(first(g, 2)));
        g.hand.subList(2, g.hand.size()).clear();
        assertTrue("a player with two cards left is not stuck", g.canPlay(2));
        g.calm = true;
        assertTrue("Holy Water works on him", g.canPlay(1));
    }

    @Test
    public void quietOneShowsTheGoalOnTheLastPlay() {
        Game g = facing(StormType.QUIET);
        assertTrue(g.goalHidden());
        g.plays = 1;
        assertFalse(g.goalHidden());
    }

    @Test
    public void everyNamedReaperComesBeforeOneReturns() {
        for (int seed = 0; seed < 300; seed++) {
            Game g = Game.newRun(seed, 1 + seed % 6);
            assertNull("the first night is Death's own", g.reaper());
            Set<StormType> met = EnumSet.noneOf(StormType.class);
            while (g.night < 6 || g.watch < Game.STORM) {
                g.goal = 0;
                g.play(first(g, Math.min(3, g.hand.size())));
                g.openShop();
                if (g.watch == 0) {
                    assertNotNull(g.reaper());
                    assertTrue("seed " + seed, met.add(g.reaper()));
                    assertFalse(g.storms.contains(StormType.STILL) && g.reaper() == StormType.COLLECTOR);
                }
                g.startRound();
            }
            assertEquals(5, met.size());
        }
    }

    @Test
    public void decksHoldTheRightCards() {
        for (int seed = 0; seed < 50; seed++) {
            Game pauper = Game.newRun(seed, 1, DeckType.PAUPER), blood = Game.newRun(seed, 1, DeckType.BLOOD), hollow = Game.newRun(seed, 1, DeckType.HOLLOW);
            assertEquals(40, pauper.deck.size());
            assertEquals(4, pauper.swaps);
            for (Card c : pauper.deck) assertTrue(c.rank <= 10 || c.rank == 14);
            assertEquals(52, blood.deck.size());
            for (Card c : blood.deck) assertTrue(c.suit == 1 || c.suit == 3);
            assertTrue(blood.goal > Game.newRun(seed).goal);
            assertTrue("fog always covers cards that exist", blood.stormSuit == 1 || blood.stormSuit == 3);
            assertEquals(42, hollow.deck.size());
            assertEquals(1, hollow.charms.size());
            assertFalse(hollow.charms.get(0).cursed());
            assertEquals(Game.CHARM_SLOTS - 1, hollow.charmSlots());
        }
    }

    private static List<Card> first(Game g, int n) {
        return new ArrayList<>(g.hand.subList(0, n));
    }

    private static Game facing(StormType reaper) {
        Game g = Game.newRun(3);
        g.night = 2;
        g.watch = Game.STORM;
        g.storms.clear();
        g.storms.add(reaper);
        g.startRound();
        g.goal = Long.MAX_VALUE;
        return g;
    }
}
