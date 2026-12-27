package com.gravejack.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.gravejack.game.rules.Card;
import com.gravejack.game.rules.Game;

import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SaveCodecTest {
    /** Reloads the game after every action. A save written, read and written again must not change. */
    @Test
    public void runsSurviveReloadingAfterEveryAction() throws Exception {
        int markets = 0, pending = 0;
        for (int seed = 0; seed < 150; seed++) {
            Random r = new Random(seed);
            Game g = seed % 5 == 0 ? Game.newLesson(r) : Game.newRun(r, 1 + seed % 6);
            for (int step = 0; step < 120 && g.screen != Game.Screen.LOST; step++) {
                if (g.screen == Game.Screen.ROUND) {
                    g.goal = Math.min(g.goal, 60);
                    List<Card> some = new ArrayList<>(g.hand.subList(0, 1 + r.nextInt(Math.min(5, g.hand.size()))));
                    if (!g.pocket.isEmpty() && g.canUse(g.pocket.get(0), some.size())) g.useItem(0, some);
                    else if (g.swaps > 0 && r.nextBoolean()) g.swap(some);
                    else g.play(some);
                } else if (g.screen == Game.Screen.WON) {
                    g.openShop();
                    markets++;
                } else if (g.pendingDust >= 0) {
                    pending++;
                    g.applyDust(new java.util.HashSet<>(g.pendingCards.subList(0, 1)));
                } else {
                    g.coins += 10;
                    int slot = r.nextInt(g.stock.size());
                    if (!g.buy(slot) && !(g.charms.size() > 1 && g.fuse(0, 1))) g.startRound();
                }
                String saved = SaveCodec.write(g);
                Game back = SaveCodec.read(saved, r);
                assertEquals("seed " + seed, new JSONObject(saved).toString(), new JSONObject(SaveCodec.write(back)).toString());
                assertEquals(g.hand.size(), back.hand.size());
                g = back;
            }
        }
        assertTrue(markets > 300 && pending > 50);
    }
}
