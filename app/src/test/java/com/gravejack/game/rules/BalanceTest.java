package com.gravejack.game.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Assume;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A competent bot plays full runs, to keep the difficulty honest when numbers change. A normal test takes a quick
 * look at the first and last tiers and at every deck. For a full report: gradlew testDebugUnitTest --tests "*BalanceTest" -Druns=300
 */
public class BalanceTest {
    private static final int RUNS = Integer.getInteger("runs", 40);
    private static final boolean FULL = System.getProperty("runs") != null;
    /** How far a deck's win rate may be from Standard's. Few runs say little, so the quick look allows more. */
    private static final double DECK_GAP = FULL ? 0.1 : 0.3;

    @Test
    public void tiersGetHarder() {
        int last = Game.TIERS.length;
        double first = 0, hardest = 0;
        for (int t = 1; t <= last; t++) {
            if (!FULL && t > 1 && t < last) continue;
            double rate = rate(t, DeckType.STANDARD);
            if (t == 1) first = rate;
            hardest = rate;
        }
        assertTrue("tier 1 is winnable but not free", first >= 0.3 && first <= 0.7);
        assertTrue("the last tier is clearly harder", hardest < first * 0.7);
    }

    @Test
    public void decksAreFair() {
        double standard = rate(1, DeckType.STANDARD);
        for (DeckType d : DeckType.values())
            if (d != DeckType.STANDARD) assertEquals(d.label, standard, rate(1, d), DECK_GAP);
    }

    /** Among the bot's wins, no new relic is always taken or hardly ever taken. Needs many runs to say anything. */
    @Test
    public void newRelicsAreWorthTaking() {
        Assume.assumeTrue(FULL);
        List<Set<CharmType>> wins = Collections.synchronizedList(new ArrayList<>());
        IntStream.range(0, RUNS).parallel().forEach(i -> {
            Set<CharmType> taken = EnumSet.noneOf(CharmType.class);
            if (run(1, DeckType.STANDARD, i, taken).won()) wins.add(taken);
        });
        for (CharmType t : CharmType.values()) {
            double share = wins.stream().filter(w -> w.contains(t)).count() / (double) wins.size();
            System.out.println(t.label + ": taken in " + Math.round(share * 100) + "% of wins");
            boolean fresh = t.ordinal() > CharmType.CLOCK.ordinal() && !t.cursed() || t == CharmType.XDEBT || t == CharmType.XVOW;
            if (fresh) assertTrue(t.label + " " + share, share >= 0.05 && share <= 0.6);
        }
    }

    /** The share of runs the bot wins. */
    private static double rate(int tier, DeckType deck) {
        List<Game> ends = IntStream.range(0, RUNS).parallel().mapToObj(i -> run(tier, deck, i)).collect(Collectors.toList());
        int wins = 0;
        int[] died = new int[Game.NIGHTS + 1];
        for (Game g : ends) {
            if (g.won()) wins++;
            else died[g.night]++;
        }
        System.out.println("Tier " + tier + ", " + deck.label + ": won " + wins + " of " + RUNS + ", deaths by night 1-5: "
                + died[1] + " " + died[2] + " " + died[3] + " " + died[4] + " " + died[5]);
        return (double) wins / RUNS;
    }

    /** Plays until the run is won or lost. */
    static Game run(int tier, DeckType deck, int seed) {
        return run(tier, deck, seed, EnumSet.noneOf(CharmType.class));
    }

    /** Also notes every relic the bot takes along the way. */
    static Game run(int tier, DeckType deck, int seed, Set<CharmType> taken) {
        Random r = new Random(seed * 31L + 5);
        Game g = Game.newRun(seed, tier, deck);
        while (true) {
            if (g.screen == Game.Screen.LOST || g.won()) return g;
            if (g.screen == Game.Screen.WON) {
                g.openShop();
                shop(g, r, taken);
                g.startRound();
            } else turn(g, r);
        }
    }

    private static void turn(Game g, Random r) {
        List<Card> best = best(g, g.hand);
        double now = Scorer.score(g, best).total, need = g.goalHidden() ? Double.MAX_VALUE : g.goal - g.score;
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
                sum += Scorer.worth(g, best(g, hand));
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
            if (Integer.bitCount(m) > 5 || !g.canPlay(Integer.bitCount(m))) continue;
            List<Card> cs = new ArrayList<>(5);
            for (int i = 0; i < hand.size(); i++) if ((m >> i & 1) == 1) cs.add(hand.get(i));
            double v = Scorer.worth(g, cs);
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
        List<Card> draw = new ArrayList<>(g.draw);
        for (int k = 0; k < 10; k++) {
            g.moon = k % 4;
            List<Card> deck = new ArrayList<>(g.deck);
            Collections.shuffle(deck, r);
            g.draw.clear();
            g.draw.addAll(deck.subList(12, deck.size()));
            sum += Math.sqrt(Scorer.worth(g, best(g, deck.subList(0, 9))));
        }
        g.draw.clear();
        g.draw.addAll(draw);
        g.watch = watch;
        g.plays = plays;
        g.swaps = swaps;
        g.moon = moon;
        double f = Math.pow(sum, 2) * Math.pow(1.25, g.count(CharmType.CLOCK) - g.count(CharmType.XBELL)) * Math.pow(1.12, g.count(CharmType.BAG))
                * Math.pow(0.75, g.count(CharmType.XCHAIN)) * Math.pow(0.8, g.count(CharmType.XGLASS))
                * Math.pow(1.1, g.count(CharmType.GLOVES)) * Math.pow(1 / 1.25, g.count(CharmType.XDEBT)) * Math.pow(0.85, g.count(CharmType.XVOW));
        return g.night < 3 ? f * (1 + 0.2 * g.count(CharmType.TOOTH)) : f;
    }

    private static void shop(Game g, Random r, Set<CharmType> taken) {
        for (int round = 0; round < 6; round++) {
            long seed = r.nextLong();
            double base = power(g, seed), top = 1.06;
            int pick = -1, sell = -1;
            for (int i = 0; i < g.stock.size(); i++) {
                Offer o = g.stock.get(i);
                if (o.sold || g.price(o) > g.coins) continue;
                if (o.charm != null) {
                    Charm c = new Charm(o.charm);
                    c.growth = o.charm == CharmType.CANDLE ? 8 : o.charm == CharmType.YARN ? 50 : o.charm == CharmType.URN ? 12 : 0;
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
                if (g.stock.get(pick).charm != null) taken.add(g.stock.get(pick).charm);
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
