package com.gravejack.game.rules;

import static org.junit.Assert.assertEquals;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Compares the Java rules with 3,000 random hands scored by the HTML game. */
public class ScoringMatchesHtmlTest {
    @Test
    public void everyHandMatches() throws Exception {
        JSONArray cases;
        try (InputStream in = getClass().getResourceAsStream("/scores.json")) {
            cases = new JSONArray(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals(3000, cases.length());
        for (int i = 0; i < cases.length(); i++) check("case " + i, cases.getJSONObject(i));
    }

    private void check(String at, JSONObject o) throws Exception {
        Game g = new Game(new Random(1));
        g.night = o.getInt("night");
        g.watch = o.getInt("watch");
        g.moon = o.getInt("moon");
        g.coins = o.getInt("coins");
        g.plays = o.getInt("plays");
        g.swaps = o.getInt("swaps");
        g.calm = o.getBoolean("calm");
        g.stormSuit = o.getInt("stormS");
        g.bonusBones = o.getInt("bw");
        g.bonusTimes = o.getDouble("bx");
        g.jinx = hand(o.getString("jinx"));
        for (Object s : list(o.getJSONArray("storms"))) g.storms.add(StormType.valueOf(up(s)));
        for (Object s : list(o.getJSONArray("used"))) g.used.add(hand(up(s)));
        for (String k : keys(o.getJSONObject("lv"))) g.levels.put(hand(k), o.getJSONObject("lv").getInt(k));
        for (String k : keys(o.getJSONObject("cnt"))) g.timesPlayed.put(hand(k), o.getJSONObject("cnt").getInt(k));
        for (Object m : list(o.getJSONArray("charms"))) {
            JSONObject j = (JSONObject) m;
            Charm c = charm(j);
            c.asleep = j.getBoolean("z");
            if (j.has("w")) c.fused = charm(j.getJSONObject("w"));
            g.charms.add(c);
        }
        List<Card> cards = new ArrayList<>();
        for (Object m : list(o.getJSONArray("cards"))) {
            JSONObject j = (JSONObject) m;
            String e = j.getString("e");
            cards.add(new Card(j.getInt("id"), j.getInt("r"), j.getInt("s"),
                    e.isEmpty() ? Card.Coat.NONE : Card.Coat.valueOf(up(e))));
        }

        JSONObject want = o.getJSONObject("want");
        ScoreResult r = Scorer.score(g, cards);
        assertEquals(at, hand(want.getString("t")), r.type);
        List<Object> ids = new ArrayList<>(), steps = new ArrayList<>();
        for (Card c : r.scoring) ids.add(c.id);
        for (ScoreStep s : r.steps) steps.add(s.text);
        assertEquals(at, list(want.getJSONArray("sc")), ids);
        assertEquals(at, list(want.getJSONArray("steps")), steps);
        assertEquals(at, want.getBoolean("dead"), r.dead);
        assertEquals(at, want.getDouble("w"), r.bones, 1e-6);
        assertEquals(at, want.getDouble("f"), r.curse, 1e-6);
        assertEquals(at, want.getLong("total"), r.total);
        assertEquals(at, want.getInt("pol"), r.coins);
        assertEquals(at, want.getLong("goal"), g.goalNow());
        assertEquals(at, hand(want.getString("fav")), g.favourite());
        List<Object> pay = new ArrayList<>(), wantPay = new ArrayList<>();
        for (Game.PayLine p : g.payout()) pay.add(p.coins);
        for (Object p : list(want.getJSONArray("pay"))) wantPay.add(((JSONArray) p).getInt(1));
        assertEquals(at, wantPay, pay);
    }

    private static List<Object> list(JSONArray a) {
        List<Object> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) out.add(a.opt(i));
        return out;
    }

    private static List<String> keys(JSONObject o) {
        List<String> out = new ArrayList<>();
        for (Iterator<?> it = o.keys(); it.hasNext(); ) out.add((String) it.next());
        return out;
    }

    private static Charm charm(JSONObject j) throws Exception {
        Charm c = new Charm(CharmType.valueOf(up(j.getString("id"))));
        c.growth = j.getInt("k");
        return c;
    }

    private static HandType hand(String s) {
        return HandType.valueOf(up(s));
    }

    private static String up(Object s) {
        return s.toString().toUpperCase(Locale.ROOT);
    }
}
