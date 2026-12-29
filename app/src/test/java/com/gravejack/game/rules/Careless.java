package com.gravejack.game.rules;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

/** A player who presses anything that can be pressed. Its choices depend only on its own seed. */
public final class Careless {
    private final Random r;
    public int markets, dusts;

    public Careless(long seed) {
        r = new Random(seed);
    }

    /** Takes one action. Goals are kept low so that runs last. */
    public void step(Game g) {
        if (g.screen == Game.Screen.ROUND) {
            g.goal = Math.min(g.goal, 60);
            int most = Math.min(5, g.hand.size());
            List<Card> some = new ArrayList<>(g.hand.subList(0, 1 + r.nextInt(most)));
            if (!g.pocket.isEmpty() && g.canUse(g.pocket.get(0), some.size())) g.useItem(0, some);
            else if (g.swaps > 0 && r.nextBoolean()) g.swap(some);
            else {
                while (!g.canPlay(some.size())) some = new ArrayList<>(g.hand.subList(0, some.size() + 1));
                g.play(some);
            }
        } else if (g.screen == Game.Screen.WON) {
            g.openShop();
            markets++;
        } else if (g.pendingDust >= 0) {
            dusts++;
            g.applyDust(new HashSet<>(g.pendingCards.subList(0, 1)));
        } else {
            g.coins += 10;
            int slot = r.nextInt(g.stock.size());
            if (g.buy(slot)) return;
            if (r.nextInt(3) == 0) g.restock();
            else if (!(g.charms.size() > 1 && g.fuse(0, 1))) g.startRound();
        }
    }
}
