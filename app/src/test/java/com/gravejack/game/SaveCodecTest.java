package com.gravejack.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.gravejack.game.rules.Careless;
import com.gravejack.game.rules.CharmType;
import com.gravejack.game.rules.DeckType;
import com.gravejack.game.rules.Game;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.IntStream;

public class SaveCodecTest {
    private static final int STEPS = 120;

    /** Reloads the game after every action. A save written, read and written again must not change. */
    @Test
    public void runsSurviveReloadingAfterEveryAction() {
        int markets = 0, dusts = 0, twists = 0;
        for (int seed = 0; seed < 150; seed++) {
            Careless player = new Careless(seed);
            Game g = start(seed);
            for (int step = 0; step < STEPS && g.screen != Game.Screen.LOST; step++) {
                player.step(g);
                Game back = read(text(g));
                assertEquals("seed " + seed, text(g), text(back));
                assertEquals(g.hand.size(), back.hand.size());
                g = back;
            }
            markets += player.markets;
            dusts += player.dusts;
            if (g.twist != null) twists++;
        }
        assertTrue(markets > 300 && dusts > 50 && twists > 5);
    }

    /** The same seed and the same actions give the same run, whether or not the app was closed on the way. */
    @Test
    public void thousandSeededRunsReplayIdentically() {
        IntStream.range(0, 1000).parallel().forEach(seed -> {
            Careless first = new Careless(seed), second = new Careless(seed), third = new Careless(seed);
            Game played = start(seed), replayed = start(seed), reloaded = start(seed);
            for (int step = 0; step < 80 && played.screen != Game.Screen.LOST; step++) {
                first.step(played);
                second.step(replayed);
                third.step(reloaded);
                String saved = text(reloaded);
                reloaded = read(saved);
                if (step % 4 == 0) assertEquals("seed " + seed + " with reloads", text(played), saved);
            }
            assertEquals("seed " + seed, text(played), text(replayed));
            assertEquals("seed " + seed + " with reloads", text(played), text(reloaded));
        });
        assertNotEquals(text(Game.newRun(1)), text(Game.newRun(2)));
    }

    /** These two saves were written by version 1 of the game: one in a round, one choosing cards for a dust. */
    @Test
    public void versionOneSavesOpenAndContinue() throws Exception {
        JSONArray saves;
        try (InputStream in = getClass().getResourceAsStream("/saves-v1.json")) {
            saves = new JSONArray(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals(2, saves.length());
        for (int i = 0; i < saves.length(); i++) {
            String old = saves.getJSONObject(i).toString();
            Game g = read(old), again = read(old);
            assertEquals("opening it twice gives the same future", text(g), text(again));
            JSONObject before = new JSONObject(old), after = new JSONObject(text(g));
            assertEquals(1, before.getInt("v"));
            assertEquals(2, after.getInt("v"));
            JSONArray keys = before.names();
            for (int k = 0; k < keys.length(); k++) {
                String key = keys.getString(k);
                if (!key.equals("v")) assertEquals(key, before.get(key).toString(), after.get(key).toString());
            }
            Careless one = new Careless(i), two = new Careless(i);
            for (int step = 0; step < STEPS && g.screen != Game.Screen.LOST; step++) {
                one.step(g);
                two.step(again);
                assertEquals(text(g), text(again));
                again = read(text(again));
            }
            assertTrue("it plays on past the next market", one.markets > 0);
        }
    }

    /** The first saves of version 2 came before endless play, so they lack four entries. */
    @Test
    public void earlierVersionTwoSavesOpen() throws Exception {
        for (int seed = 0; seed < 8; seed++) {
            Game g = Game.newRun(seed, 1, DeckType.values()[seed % 4]);
            JSONObject old = new JSONObject(text(g));
            for (String key : new String[]{"twist", "locked", "usedDusts", "usedItems"}) old.remove(key);
            assertEquals(text(g), text(read(old.toString())));
        }
    }

    private static Game start(int seed) {
        if (seed % 5 == 0) return Game.newLesson(seed);
        Game g = Game.newRun(seed, 1 + seed % 6, DeckType.values()[seed % 4]);
        if (seed % 7 == 3) { // an endless run about to meet its first twist
            g.mode = Game.Mode.ENDLESS;
            g.night = 2;
            g.watch = Game.STORM;
            g.locked.add(CharmType.URN);
        }
        return g;
    }

    private static Game read(String json) {
        try {
            return SaveCodec.read(json);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static String text(Game g) {
        try {
            return SaveCodec.write(g);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
