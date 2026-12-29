package com.gravejack.game;

import com.gravejack.game.rules.Card;
import com.gravejack.game.rules.Charm;
import com.gravejack.game.rules.CharmType;
import com.gravejack.game.rules.DeckType;
import com.gravejack.game.rules.DustType;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.ItemType;
import com.gravejack.game.rules.Offer;
import com.gravejack.game.rules.Rng;
import com.gravejack.game.rules.StormType;
import com.gravejack.game.rules.TwistType;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

/** Turns a run into JSON and back. Saves from older versions of the game are brought up to date first. */
final class SaveCodec {
    private static final int VERSION = 2;

    private SaveCodec() {}

    static String write(Game g) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("v", VERSION).put("tier", g.tier).put("lesson", g.lesson).put("night", g.night).put("watch", g.watch)
                .put("coins", g.coins).put("moon", g.moon).put("nextId", g.nextId).put("stormSuit", g.stormSuit)
                .put("best", g.best).put("bestType", g.bestType.name()).put("sortBySuit", g.sortBySuit)
                .put("cleared", g.cleared).put("screen", g.screen.name()).put("score", g.score).put("goal", g.goal)
                .put("plays", g.plays).put("swaps", g.swaps).put("handSize", g.handSize).put("bonusBones", g.bonusBones)
                .put("bonusTimes", g.bonusTimes).put("calm", g.calm).put("jinx", g.jinx.name())
                .put("restockCost", g.restockCost).put("fusedHere", g.fusedHere).put("pendingDust", g.pendingDust)
                // As text, because JSON readers may round numbers this long
                .put("seed", Long.toString(g.seed)).put("dealing", Long.toString(g.dealing.state))
                .put("market", Long.toString(g.market.state)).put("reaping", Long.toString(g.reaping.state))
                .put("twist", g.twist == null ? "" : g.twist.name()).put("locked", names(g.locked))
                .put("usedDusts", names(g.usedDusts)).put("usedItems", names(g.usedItems)).put("deckType", g.deckType.name()).put("bareSuit", g.bareSuit).put("made", g.made).put("firstScore", g.firstScore)
                .put("mode", g.mode.name()).put("date", g.date).put("souls", g.souls);
        JSONArray deck = new JSONArray(), charms = new JSONArray(), stock = new JSONArray();
        for (Card c : g.deck)
            deck.put(new JSONObject().put("id", c.id).put("r", c.rank).put("s", c.suit).put("c", c.coat.name()));
        for (Charm c : g.charms) {
            JSONObject j = charm(c).put("asleep", c.asleep);
            if (c.fused != null) j.put("fused", charm(c.fused));
            charms.put(j);
        }
        for (Offer f : g.stock) {
            JSONObject j = new JSONObject().put("suit", f.suit).put("sold", f.sold);
            if (f.charm != null) j.put("charm", f.charm.name());
            if (f.item != null) j.put("item", f.item.name());
            if (f.wick != null) j.put("rite", f.wick.name());
            if (f.dust != null) j.put("dust", f.dust.name());
            stock.put(j);
        }
        JSONArray pending = new JSONArray();
        for (int id : g.pendingCards) pending.put(id);
        return o.put("deck", deck).put("charms", charms).put("stock", stock).put("pending", pending)
                .put("hand", ids(g.hand)).put("draw", ids(g.draw)).put("levels", counts(g.levels))
                .put("timesPlayed", counts(g.timesPlayed)).put("pocket", names(g.pocket))
                .put("storms", names(g.storms)).put("used", names(g.used)).toString();
    }

    static Game read(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        int version = o.getInt("v");
        if (version < 1 || version > VERSION) throw new JSONException("Unknown save version");
        if (version == 1) {
            addSeed(o, json);
            o.put("mode", Game.Mode.NORMAL.name()).put("date", "").put("souls", o.getLong("score"))
                    .put("deckType", DeckType.STANDARD.name()).put("bareSuit", 0).put("made", o.getJSONArray("used").length()).put("firstScore", 0);
        }
        if (!o.has("twist")) { // written before endless play was added
            o.put("twist", "").put("locked", new JSONArray()).put("usedDusts", new JSONArray()).put("usedItems", new JSONArray());
        }
        Game g = new Game(Long.parseLong(o.getString("seed")));
        g.dealing.state = Long.parseLong(o.getString("dealing"));
        g.market.state = Long.parseLong(o.getString("market"));
        g.reaping.state = Long.parseLong(o.getString("reaping"));
        g.mode = Game.Mode.valueOf(o.getString("mode"));
        g.date = o.getString("date");
        g.souls = o.getLong("souls");
        g.tier = o.getInt("tier");
        g.deckType = DeckType.valueOf(o.getString("deckType"));
        g.bareSuit = o.getInt("bareSuit");
        g.made = o.getInt("made");
        g.firstScore = o.getLong("firstScore");
        g.lesson = o.getInt("lesson");
        g.night = o.getInt("night");
        g.watch = o.getInt("watch");
        g.coins = o.getInt("coins");
        g.moon = o.getInt("moon");
        g.nextId = o.getInt("nextId");
        g.stormSuit = o.getInt("stormSuit");
        g.best = o.getLong("best");
        g.bestType = HandType.valueOf(o.getString("bestType"));
        g.sortBySuit = o.getBoolean("sortBySuit");
        g.cleared = o.getBoolean("cleared");
        g.screen = Game.Screen.valueOf(o.getString("screen"));
        g.score = o.getLong("score");
        g.goal = o.getLong("goal");
        g.plays = o.getInt("plays");
        g.swaps = o.getInt("swaps");
        g.handSize = o.getInt("handSize");
        g.bonusBones = o.getInt("bonusBones");
        g.bonusTimes = o.getDouble("bonusTimes");
        g.calm = o.getBoolean("calm");
        g.jinx = HandType.valueOf(o.getString("jinx"));
        g.restockCost = o.getInt("restockCost");
        g.fusedHere = o.getBoolean("fusedHere");
        g.pendingDust = o.getInt("pendingDust");
        JSONArray a = o.getJSONArray("deck");
        for (int i = 0; i < a.length(); i++) {
            JSONObject c = a.getJSONObject(i);
            g.deck.add(new Card(c.getInt("id"), c.getInt("r"), c.getInt("s"), Card.Coat.valueOf(c.getString("c"))));
        }
        a = o.getJSONArray("charms");
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            Charm c = charm(j);
            c.asleep = j.getBoolean("asleep");
            if (j.has("fused")) c.fused = charm(j.getJSONObject("fused"));
            g.charms.add(c);
        }
        a = o.getJSONArray("stock");
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            Offer f = new Offer(j.has("charm") ? CharmType.valueOf(j.getString("charm")) : null,
                    j.has("item") ? ItemType.valueOf(j.getString("item")) : null,
                    j.has("rite") ? HandType.valueOf(j.getString("rite")) : null,
                    j.has("dust") ? DustType.valueOf(j.getString("dust")) : null, j.getInt("suit"));
            f.sold = j.getBoolean("sold");
            g.stock.add(f);
        }
        a = o.getJSONArray("pending");
        for (int i = 0; i < a.length(); i++) g.pendingCards.add(a.getInt(i));
        cards(g, o.getJSONArray("hand"), g.hand);
        cards(g, o.getJSONArray("draw"), g.draw);
        JSONObject levels = o.getJSONObject("levels"), played = o.getJSONObject("timesPlayed");
        for (HandType h : HandType.values()) {
            if (levels.has(h.name())) g.levels.put(h, levels.getInt(h.name()));
            if (played.has(h.name())) g.timesPlayed.put(h, played.getInt(h.name()));
        }
        a = o.getJSONArray("pocket");
        for (int i = 0; i < a.length(); i++) g.pocket.add(ItemType.valueOf(a.getString(i)));
        a = o.getJSONArray("storms");
        for (int i = 0; i < a.length(); i++) g.storms.add(StormType.valueOf(a.getString(i)));
        if (!o.getString("twist").isEmpty()) g.twist = TwistType.valueOf(o.getString("twist"));
        a = o.getJSONArray("locked");
        for (int i = 0; i < a.length(); i++) g.locked.add(CharmType.valueOf(a.getString(i)));
        a = o.getJSONArray("usedDusts");
        for (int i = 0; i < a.length(); i++) g.usedDusts.add(DustType.valueOf(a.getString(i)));
        a = o.getJSONArray("usedItems");
        for (int i = 0; i < a.length(); i++) g.usedItems.add(ItemType.valueOf(a.getString(i)));
        a = o.getJSONArray("used");
        for (int i = 0; i < a.length(); i++) g.used.add(HandType.valueOf(a.getString(i)));
        return g;
    }

    /** Version 1 had no seed. One made from the save itself is the same however often the save is opened. */
    private static void addSeed(JSONObject o, String json) throws JSONException {
        long seed = 0;
        for (int i = 0; i < json.length(); i++) seed = Rng.seed(seed, json.charAt(i));
        o.put("seed", Long.toString(seed));
        String[] streams = {"dealing", "market", "reaping"};
        for (int i = 0; i < streams.length; i++) o.put(streams[i], Long.toString(Rng.seed(seed, i)));
    }

    private static JSONObject charm(Charm c) throws JSONException {
        return new JSONObject().put("type", c.type.name()).put("growth", c.growth);
    }

    private static Charm charm(JSONObject j) throws JSONException {
        Charm c = new Charm(CharmType.valueOf(j.getString("type")));
        c.growth = j.getInt("growth");
        return c;
    }

    private static JSONArray ids(List<Card> cards) {
        JSONArray a = new JSONArray();
        for (Card c : cards) a.put(c.id);
        return a;
    }

    private static JSONArray names(Iterable<? extends Enum<?>> values) {
        JSONArray a = new JSONArray();
        for (Enum<?> e : values) a.put(e.name());
        return a;
    }

    private static JSONObject counts(Map<HandType, Integer> map) throws JSONException {
        JSONObject o = new JSONObject();
        for (Map.Entry<HandType, Integer> e : map.entrySet()) o.put(e.getKey().name(), e.getValue().intValue());
        return o;
    }

    private static void cards(Game g, JSONArray ids, List<Card> into) throws JSONException {
        for (int i = 0; i < ids.length(); i++) {
            Card c = g.card(ids.getInt(i));
            if (c == null) throw new JSONException("Card missing from deck");
            into.add(c);
        }
    }
}
