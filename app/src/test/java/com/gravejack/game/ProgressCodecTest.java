package com.gravejack.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.Card;
import com.gravejack.game.rules.Charm;
import com.gravejack.game.rules.CharmType;
import com.gravejack.game.rules.DeckType;
import com.gravejack.game.rules.DustType;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.Progress;
import com.gravejack.game.rules.ScoreResult;
import com.gravejack.game.rules.StormType;

import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class ProgressCodecTest {
    @Test
    public void thereAreTwentyAndEachUnlocksOnce() {
        assertEquals(20, Achievement.values().length);
        Progress p = new Progress();
        Game g = Game.newRun(1);
        g.goal = 0;
        ScoreResult r = g.play(one(g));
        List<Achievement> first = p.played(g, r);
        assertEquals(EnumSet.of(Achievement.PAID, Achievement.ONCE), EnumSet.copyOf(first));
        assertTrue(p.played(g, r).isEmpty());
    }

    @Test
    public void achievementsOpenDecksAndRelics() {
        Progress p = new Progress();
        assertTrue(p.open(DeckType.STANDARD));
        assertFalse(p.open(DeckType.PAUPER));
        assertEquals(EnumSet.of(CharmType.HEARSE, CharmType.QUILL, CharmType.URN, CharmType.XDEBT), p.locked());
        ScoreResult r = new ScoreResult();
        r.type = HandType.FOUR;
        r.total = 10000;
        assertTrue(p.played(Game.newRun(1), r).contains(Achievement.FOUR));
        assertEquals(EnumSet.of(CharmType.URN, CharmType.XDEBT), p.locked());

        for (int seed = 0; seed < 300; seed++) {
            Game g = Game.newRun(seed, 1, DeckType.HOLLOW, p.locked());
            for (int i = 0; i < 3; i++) {
                assertFalse("a locked relic is never given or sold", p.locked().contains(g.charms.get(0).type));
                for (com.gravejack.game.rules.Offer o : g.stock) assertFalse(o.charm != null && p.locked().contains(o.charm));
                g.goal = 0;
                g.play(new ArrayList<>(g.hand.subList(0, 3)));
                g.openShop();
                if (i < 2) g.startRound();
            }
        }
    }

    @Test
    public void winningMarksWhatWasHeldAndUsed() {
        Progress p = new Progress();
        Game g = Game.newRun(1, 3);
        g.night = Game.NIGHTS;
        g.watch = Game.STORM;
        g.storms.clear();
        g.storms.add(StormType.QUIET);
        g.charms.add(new Charm(CharmType.STONE));
        g.usedDusts.add(DustType.PRISM);
        g.startRound();
        p.look(g);
        assertTrue(p.seen.contains(Progress.key(StormType.QUIET)));
        assertFalse(p.won.contains(Progress.key(StormType.QUIET)));
        g.goal = 0;
        List<Achievement> got = p.played(g, g.play(one(g)));
        assertTrue(got.contains(Achievement.FREE) && got.contains(Achievement.TIER) && got.contains(Achievement.LIGHT));
        for (Enum<?> e : new Enum<?>[]{StormType.QUIET, CharmType.STONE, DustType.PRISM}) assertTrue(p.won.contains(Progress.key(e)));
        p.finished(g, "2026-12-29");
        assertEquals("Walked free", p.history.get(0).end);
        assertEquals("Grave Stone", p.history.get(0).relics);
    }

    @Test
    public void keepsTheLastTwentyRunsAndSurvivesSaving() throws Exception {
        Progress p = new Progress();
        for (int i = 1; i <= 25; i++) {
            Game g = Game.newRun(i);
            g.plays = 1;
            g.goal = 1000000;
            p.played(g, g.play(one(g)));
            g.souls = i;
            p.finished(g, "2026-12-29");
        }
        assertEquals(20, p.history.size());
        assertEquals(25, p.history.get(0).souls);
        assertTrue(p.history.get(0).end, p.history.get(0).end.startsWith("Fell to Dusk on night 1, 999,"));
        Game endless = Game.newRun(1);
        endless.mode = Game.Mode.ENDLESS;
        endless.night = 9;
        endless.souls = 77;
        assertTrue(p.look(endless).contains(Achievement.NIGHTS));
        assertEquals(9, p.endlessNight);
        String saved = ProgressCodec.write(p);
        assertEquals(new JSONObject(saved).toString(), new JSONObject(ProgressCodec.write(ProgressCodec.read(saved))).toString());
        assertEquals(77, ProgressCodec.read(saved).endlessSouls);
    }

    private static List<Card> one(Game g) {
        return new ArrayList<>(g.hand.subList(0, 1));
    }
}
