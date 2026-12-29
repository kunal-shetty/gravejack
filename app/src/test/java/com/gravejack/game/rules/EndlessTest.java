package com.gravejack.game.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Endless play and the relics that came with it. */
public class EndlessTest {
    @Test
    public void newTwistEveryThirdNight() {
        for (int seed = 0; seed < 100; seed++) {
            Game g = Game.newRun(seed);
            g.mode = Game.Mode.ENDLESS;
            Set<TwistType> met = EnumSet.noneOf(TwistType.class);
            for (int night = 1; night <= 15; night++) {
                TwistType before = g.twist;
                if (night < 3) assertNull(g.twist);
                nextNight(g);
                assertFalse("an endless run is never over", g.cleared);
                if (g.night % 3 == 0) {
                    assertNotEquals(before, g.twist);
                    assertTrue("none returns before all have been", met.add(g.twist));
                } else assertEquals(before, g.twist);
            }
            assertEquals(TwistType.values().length, met.size());
        }
    }

    @Test
    public void normalRunsTwistOnlyAfterWinning() {
        Game g = Game.newRun(4);
        while (g.night < 6) {
            assertNull(g.twist);
            nextNight(g);
        }
        assertTrue(g.cleared && g.endless());
        assertTrue(g.twist != null);
    }

    @Test
    public void twistsDoWhatTheySay() {
        Game g = Game.newRun(4);
        long goal = g.goalNow();
        g.twist = TwistType.SHADOWS;
        assertEquals(goal * 1.25, g.goalNow(), goal * 0.03);
        int pay = 0;
        for (Game.PayLine p : g.payout()) pay += p.coins;
        g.twist = null;
        for (Game.PayLine p : g.payout()) pay -= p.coins;
        assertEquals(4, pay);
        g.twist = TwistType.VEIL;
        g.startRound();
        assertEquals(3, g.plays);
        g.twist = TwistType.GRAVE;
        g.startRound();
        assertEquals(10, g.hand.size());
        assertEquals(2, g.swaps);
        g.twist = TwistType.FAIR;
        g.goal = 0;
        g.play(new ArrayList<>(g.hand.subList(0, 1)));
        g.openShop();
        assertEquals(8, g.stock.size());
        assertEquals(g.stock.get(0).cost() + 1, g.price(g.stock.get(0)));
    }

    @Test
    public void redMoonOnlyHelpsWhenFull() {
        Game g = Game.newRun(4);
        g.twist = TwistType.MOON;
        List<Card> one = hand(9);
        for (int moon = 0; moon < 4; moon++) {
            g.moon = moon;
            ScoreResult r = Scorer.score(g, one);
            assertEquals(moon == Game.FULL_MOON ? 45 : 15, r.total);
            assertEquals(0, r.coins);
        }
    }

    @Test
    public void newRelicsScore() {
        assertEquals("44 cards left", 15 * 12, with(CharmType.SPADE, 9));
        assertEquals("a straight", (36 + 5 + 6 + 7 + 8 + 9) * 18, with(CharmType.NAIL, 5, 6, 7, 8, 9));
        assertEquals("a pair", 12 * 2 + 20 * 2, with(CharmType.NAIL, 10, 10) );
        assertEquals((12 + 14 + 40) * 2, with(CharmType.DICE, 7, 7));
        assertEquals(Math.round(15 * 1.5), with(CharmType.VEIL, 9));
        assertEquals(16, with(CharmType.VEIL, 12));
        assertEquals(15 * 11, with(CharmType.ROSARY, 9));
        assertEquals(15 * 5, with(CharmType.QUILL, 9));
        assertEquals((12 + 9 * 3) * 2, with(CharmType.HEARSE, 9, 9));
        assertEquals((22 + 9 * 2 + 8 * 2) * 4, with(CharmType.EPITAPH, 9, 9, 8, 8));
        assertEquals("not grown yet", 15, with(CharmType.URN, 9));
        assertEquals(Math.round(15 * 2.5), with(CharmType.XDEBT, 9));
        assertEquals(30, with(CharmType.XVOW, 9));
    }

    @Test
    public void newRelicsChangeTheRun() {
        Game g = Game.newRun(4);
        long goal = g.goalNow();
        for (CharmType t : new CharmType[]{CharmType.GLOVES, CharmType.XDEBT, CharmType.XVOW, CharmType.URN}) g.charms.add(new Charm(t));
        assertEquals(goal * 1.25, g.goalNow(), goal * 0.03);
        g.startRound();
        assertEquals(4, g.swaps);
        g.coins = 30;
        assertEquals("only the round itself pays", 1, g.payout().size());
        g.goal = 0;
        g.play(new ArrayList<>(g.hand.subList(0, 1)));
        g.openShop();
        assertEquals(4, g.charms.get(3).growth);
    }

    /** What a hand of these ranks pays at new moon with one relic. */
    private static long with(CharmType relic, int... ranks) {
        Game g = Game.newRun(4);
        g.charms.add(new Charm(relic));
        return Scorer.score(g, hand(ranks)).total;
    }

    private static List<Card> hand(int... ranks) {
        List<Card> out = new ArrayList<>();
        for (int i = 0; i < ranks.length; i++) out.add(new Card(100 + i, ranks[i], i % 4, Card.Coat.NONE));
        return out;
    }

    private static void nextNight(Game g) {
        int night = g.night;
        while (g.night == night) {
            g.goal = 0;
            g.play(new ArrayList<>(g.hand.subList(0, Math.min(3, g.hand.size()))));
            g.openShop();
            g.startRound();
        }
    }
}
