package com.gravejack.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.Progress;
import com.gravejack.game.rules.ScoreResult;

import org.json.JSONException;
import org.json.JSONObject;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;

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
        if (old != null) finish(old);
        if (g.mode != Game.Mode.PRACTICE && g.mode != Game.Mode.ENDLESS) prefs.edit().putInt("runs", runs() + 1).apply();
        open(g);
        save(g);
    }

    /** Records a run that is over for good. Called once for each run. */
    void finish(Game g) {
        settle(g);
        Progress p = progress();
        p.finished(g, LocalDate.now().toString());
        keep(p);
    }

    /** Fixes a scored daily's result, which happens at its last hand. */
    void settle(Game g) {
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

    /** The collection, achievements and past runs. */
    Progress progress() {
        String json = prefs.getString("progress", null);
        if (json != null) try {
            return ProgressCodec.read(json);
        } catch (JSONException | IllegalArgumentException e) {
            Log.w("Store", "Dropping unreadable progress", e);
        }
        Progress p = new Progress();
        // Wins from before there were achievements still count
        if (wins() > 0) p.earned.add(Achievement.FREE);
        if (unlocked() > 3) p.earned.add(Achievement.TIER);
        return p;
    }

    private void keep(Progress p) {
        try {
            prefs.edit().putString("progress", ProgressCodec.write(p)).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Notes what is on show, and returns any new achievements. */
    List<Achievement> look(Game g) {
        Progress p = progress();
        List<Achievement> out = p.look(g);
        keep(p);
        return out;
    }

    /** Notes a played hand, and returns any new achievements. */
    List<Achievement> played(Game g, ScoreResult r) {
        Progress p = progress();
        List<Achievement> out = p.played(g, r);
        keep(p);
        return out;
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
