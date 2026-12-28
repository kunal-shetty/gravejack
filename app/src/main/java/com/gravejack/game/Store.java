package com.gravejack.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandType;

import org.json.JSONException;
import org.json.JSONObject;

import java.security.SecureRandom;

/** Saves the current run, settings and records on the phone. */
final class Store {
    static final String RUN = "run", DAILY = "daily";
    private final SharedPreferences prefs;

    Store(Context c) {
        prefs = c.getSharedPreferences("gravejack", Context.MODE_PRIVATE);
    }

    /** A seed for a run nobody has played before. */
    static long freshSeed() {
        return new SecureRandom().nextLong();
    }

    /** Where a run is kept. The daily has its own place, so it never replaces a normal run. */
    private static String slot(Game g) {
        return g.daily() ? DAILY : RUN;
    }

    /** The run being played now, or null if there isn't one that can be read. */
    Game load() {
        return load(prefs.getString("slot", RUN));
    }

    Game load(String slot) {
        String json = prefs.getString(slot, null);
        if (json == null) return null;
        try {
            return SaveCodec.read(json);
        } catch (JSONException | IllegalArgumentException e) {
            Log.w("Store", "Dropping an unreadable save", e);
            prefs.edit().remove(slot).apply();
            return null;
        }
    }

    /** Makes a saved run the one the other screens open. */
    void open(Game g) {
        prefs.edit().putString("slot", slot(g)).apply();
    }

    void save(Game g) {
        SharedPreferences.Editor edit = prefs.edit();
        if (g.screen == Game.Screen.LOST) edit.remove(slot(g));
        else try {
            edit.putString(slot(g), SaveCodec.write(g));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        if (g.best > best()) edit.putLong("best", g.best);
        edit.apply();
    }

    /** Starts a run. An unfinished one in the same place ends here. */
    void start(Game g) {
        Game old = load(slot(g));
        if (old != null && !old.won()) finish(old);
        if (g.mode != Game.Mode.PRACTICE) prefs.edit().putInt("runs", runs() + 1).apply();
        open(g);
        save(g);
    }

    /** Records how a run ended. Called once for each run. */
    void finish(Game g) {
        if (g.mode == Game.Mode.DAILY) try {
            JSONObject all = new JSONObject(prefs.getString("dailies", "{}"));
            all.put(g.date, new JSONObject().put("souls", g.souls).put("best", g.best).put("bestType", g.bestType.name()).put("nights", g.nightsSurvived()));
            prefs.edit().putString("dailies", all.toString()).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The scored result for a day, or null if there isn't one. */
    Daily.Result daily(String date) {
        try {
            JSONObject o = new JSONObject(prefs.getString("dailies", "{}")).optJSONObject(date);
            return o == null ? null : new Daily.Result(date, o.getLong("souls"), o.getLong("best"), HandType.valueOf(o.getString("bestType")), o.getInt("nights"));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Counts a win and unlocks the next tier. Returns true if a new tier opened. */
    boolean recordWin(int tier) {
        boolean opened = tier == unlocked() && tier < Game.TIERS.length;
        prefs.edit().putInt("wins", wins() + 1).putInt("unlocked", opened ? tier + 1 : unlocked()).apply();
        return opened;
    }

    long best() { return prefs.getLong("best", 0); }

    int runs() { return prefs.getInt("runs", 0); }

    int wins() { return prefs.getInt("wins", 0); }

    int unlocked() { return prefs.getInt("unlocked", 1); }

    boolean flag(String name) { return prefs.getBoolean(name, false); }

    void flag(String name, boolean on) { prefs.edit().putBoolean(name, on).apply(); }
}
