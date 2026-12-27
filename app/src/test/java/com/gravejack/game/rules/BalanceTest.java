package com.gravejack.game.rules;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * A competent bot plays full runs, to keep the difficulty honest when numbers change. A normal test checks the
 * first and last tiers. For a full report on every tier: gradlew testDebugUnitTest --tests "*BalanceTest" -Druns=100
 */
public class BalanceTest {
    private static final int RUNS = Integer.getInteger("runs", 40);
    private static final boolean FULL = System.getProperty("runs") != null;

    @Test
    public void tiersGetHarder() {
        int[] wins = new int[Game.TIERS.length];
        for (int t = 1; t <= wins.length; t++) {
            if (!FULL && t > 1 && t < wins.length) continue;
            int tier = t;
            int[] nights = IntStream.range(0, RUNS).parallel().map(i -> run(tier, i)).toArray();
            int[] died = new int[6];
            for (int n : nights) {
                if (n > Game.NIGHTS) wins[t - 1]++;
                else died[n]++;
            }
            System.out.println("Tier " + t + ": won " + wins[t - 1] + " of " + RUNS + ", deaths by night 1-5: "
                    + died[1] + " " + died[2] + " " + died[3] + " " + died[4] + " " + died[5]);
        }
        assertTrue("tier 1 is winnable but not free", wins[0] >= RUNS * 0.3 && wins[0] <= RUNS * 0.7);
        assertTrue("the last tier is clearly harder", wins[5] < wins[0] * 0.7);
    }

    /** Returns the night the run ended on, or 6 for a win. */
    private static int run(int tier, int seed) {
        Random r = new Random(seed * 31L + 5);
        Game g = Game.newRun(r, tier);
        while (true) {
            if (g.screen == Game.Screen.LOST) return g.night;
            if (g.screen == Game.Screen.WON) {
                if (g.finalWin()) return 6;
                g.openShop();
                shop(g, r);
                g.startRound();
            } else turn(g, r);
        }
    }

    private static void turn(Game g, Random r) {
        List<Card> best = best(g, g.hand);
        double now = Scorer.score(g, best).total, need = g.goal - g.score;
        for (int i = 0; i < g.pocket.size(); i++) {
            ItemType t = g.pocket.get(i);
            boolean good = t == ItemType.CALM || t == ItemType.SPARE || t == ItemType.INK ? t != ItemType.INK : now * g.plays < need;
            if (good && g.canUse(t, 0) && (t != ItemType.CALM || g.watch == Game.STORM)) {
                g.useItem(i, new ArrayList<>());
                return;
            }
        }
        if (now >= need || g.swaps == 0) {
            g.play(best);
            return;
        }
        List<Card> bestDrop = null;
        double top = now * 1.05;
        for (List<Card> keep : plans(g, best)) {
            List<Card> drop = new ArrayList<>(g.hand);
            drop.removeAll(keep);
            Collections.sort(drop, (a, b) -> a.rank - b.rank);
            if (drop.size() > 5) drop = new ArrayList<>(drop.subList(0, 5));
            if (drop.isEmpty() || g.draw.size() < drop.size()) continue;
            double sum = 0;
            for (int k = 0; k < 4; k++) {
                List<Card> pile = new ArrayList<>(g.draw), hand = new ArrayList<>(g.hand);
                Collections.shuffle(pile, r);
                hand.removeAll(drop);
                hand.addAll(pile.subList(0, drop.size()));
                sum += Scorer.score(g, best(g, hand)).total;
            }
            if (sum / 4 > top) {
                top = sum / 4;
                bestDrop = drop;
            }
        }
        if (bestDrop != null) g.swap(bestDrop);
        else g.play(best);
    }

    private static List<List<Card>> plans(Game g, List<Card> best) {
        List<List<Card>> out = new ArrayList<>();
        out.add(HandEvaluator.evaluate(best).scoring);
        int[] suits = new int[4], ranks = new int[15];
        for (Card c : g.hand) {
            suits[c.suit]++;
            ranks[c.rank]++;
        }
        int s = 0;
        for (int i = 1; i < 4; i++) if (suits[i] > suits[s]) s = i;
        List<Card> suit = new ArrayList<>(), sets = new ArrayList<>();
        for (Card c : g.hand) {
            if (c.suit == s) suit.add(c);
            if (ranks[c.rank] > 1) sets.add(c);
        }
        out.add(suit);
        out.add(sets);
        return out;
    }

    private static List<Card> best(Game g, List<Card> hand) {
        List<Card> top = null;
        double most = -1;
        for (int m = 1; m < 1 << hand.size(); m++) {
            if (Integer.bitCount(m) > 5) continue;
            List<Card> cs = new ArrayList<>(5);
            for (int i = 0; i < hand.size(); i++) if ((m >> i & 1) == 1) cs.add(hand.get(i));
            double v = Scorer.score(g, cs).total;
            if (v > most) {
                most = v;
                top = cs;
            }
        }
        return top;
    }

    // ---- Market: measure what each purchase does to a few sample hands ----

    private static double power(Game g, long seed) {
        Random r = new Random(seed);
        int watch = g.watch, plays = g.plays, swaps = g.swaps, moon = g.moon;
        g.watch = 0;
        g.plays = 2;
        g.swaps = Math.max(0, 1 - g.count(CharmType.XGLASS));
        double sum = 0;
        for (int k = 0; k < 10; k++) {
            g.moon = k % 4;
            List<Card> deck = new ArrayList<>(g.deck);
            Collections.shuffle(deck, r);
            sum += Math.sqrt(Scorer.score(g, best(g, deck.subList(0, 9))).total);
        }
        g.watch = watch;
        g.plays = plays;
        g.swaps = swaps;
        g.moon = moon;
        double f = Math.pow(sum, 2) * Math.pow(1.25, g.count(CharmType.CLOCK) - g.count(CharmType.XBELL)) * Math.pow(1.12, g.count(CharmType.BAG))
                * Math.pow(0.75, g.count(CharmType.XCHAIN)) * Math.pow(0.8, g.count(CharmType.XGLASS));
        return g.night < 3 ? f * (1 + 0.2 * g.count(CharmType.TOOTH)) : f;
    }

    private static void shop(Game g, Random r) {
        for (int round = 0; round < 6; round++) {
            long seed = r.nextLong();
            double base = power(g, seed), top = 1.06;
            int pick = -1, sell = -1;
            for (int i = 0; i < g.stock.size(); i++) {
                Offer o = g.stock.get(i);
                if (o.sold || o.cost() > g.coins) continue;
                if (o.charm != null) {
                    Charm c = new Charm(o.charm);
                    c.growth = o.charm == CharmType.CANDLE ? 8 : o.charm == CharmType.YARN ? 50 : 0;
                    if (g.charms.size() < g.charmSlots()) {
                        g.charms.add(c);
                        double v = power(g, seed) / base;
                        g.charms.remove(c);
                        if (v > top) { top = v; pick = i; sell = -1; }
                    } else {
                        for (int j = 0; j < g.charms.size(); j++) {
                            if (g.charms.get(j).cursed()) continue;
                            Charm old = g.charms.set(j, c);
                            double v = power(g, seed) / base;
                            g.charms.set(j, old);
                            if (v > top * 1.1) { top = v; pick = i; sell = j; }
                        }
                    }
                } else if (o.wick != null) {
                    g.levels.put(o.wick, g.level(o.wick) + 1);
                    double v = power(g, seed) / base;
                    g.levels.put(o.wick, g.level(o.wick) - 1);
                    if (v > top) { top = v; pick = i; sell = -1; }
                } else if (o.item != null && g.pocket.size() < Game.POCKETS && o.item != ItemType.INK && top < 1.1 && g.coins > 9) {
                    top = 1.1;
                    pick = i;
                    sell = -1;
                } else if (o.dust != null && (o.dust == DustType.WAXED || o.dust == DustType.FLARING || o.dust == DustType.PRISM) && top < 1.08 && g.coins > 8) {
                    top = 1.08;
                    pick = i;
                    sell = -1;
                }
            }
            if (pick >= 0) {
                if (sell >= 0) g.sell(sell);
                g.buy(pick);
                if (g.pendingDust >= 0) {
                    int max = g.stock.get(g.pendingDust).dust.max;
                    g.applyDust(new java.util.HashSet<>(g.pendingCards.subList(0, max)));
                }
                // Additions first, multipliers last
                Collections.sort(g.charms, (a, b) -> Boolean.compare(a.type.text.startsWith("×"), b.type.text.startsWith("×")));
            } else if (!g.fusedHere && g.charms.size() == g.charmSlots() && g.coins >= Game.FUSE_COST + 5 && fuse(g)) {
                continue;
            } else if (g.coins >= g.restockCost + 8) g.restock();
            else return;
        }
    }

    private static boolean fuse(Game g) {
        for (int i = g.charms.size() - 1; i > 0; i--)
            for (int j = i - 1; j >= 0; j--) if (g.fuse(j, i)) return true;
        return false;
    }
}
