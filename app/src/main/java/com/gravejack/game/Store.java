package com.gravejack.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.gravejack.game.rules.Game;

import org.json.JSONException;

import java.security.SecureRandom;

/** Saves the current run, settings and records on the phone. */
final class Store {
    private final SharedPreferences prefs;

    Store(Context c) {
        prefs = c.getSharedPreferences("gravejack", Context.MODE_PRIVATE);
    }

    /** A seed for a run nobody has played before. */
    static long freshSeed() {
        return new SecureRandom().nextLong();
    }

    /** The saved run, or null if there isn't one that can be read. */
    Game load() {
        String json = prefs.getString("run", null);
        if (json == null) return null;
        try {
            return SaveCodec.read(json);
        } catch (JSONException | IllegalArgumentException e) {
            Log.w("Store", "Dropping an unreadable save", e);
            prefs.edit().remove("run").apply();
            return null;
        }
    }

    void save(Game g) {
        SharedPreferences.Editor edit = prefs.edit();
        if (g.screen == Game.Screen.LOST) edit.remove("run");
        else try {
            edit.putString("run", SaveCodec.write(g));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        if (g.best > best()) edit.putLong("best", g.best);
        edit.apply();
    }

    void start(Game g) {
        prefs.edit().putInt("runs", runs() + 1).apply();
        save(g);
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
