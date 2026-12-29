package com.gravejack.game;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.Progress;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Turns lasting progress into JSON and back. */
final class ProgressCodec {
    private ProgressCodec() {}

    static String write(Progress p) throws JSONException {
        JSONArray seen = new JSONArray(), won = new JSONArray(), earned = new JSONArray(), history = new JSONArray();
        for (String s : p.seen) seen.put(s);
        for (String s : p.won) won.put(s);
        for (Achievement a : p.earned) earned.put(a.name());
        for (Progress.Run r : p.history)
            history.put(new JSONObject().put("date", r.date).put("kind", r.kind).put("souls", r.souls).put("relics", r.relics).put("end", r.end));
        return new JSONObject().put("v", 1).put("seen", seen).put("won", won).put("earned", earned).put("history", history)
                .put("endlessNight", p.endlessNight).put("endlessSouls", p.endlessSouls).toString();
    }

    static Progress read(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        Progress p = new Progress();
        JSONArray a = o.getJSONArray("seen");
        for (int i = 0; i < a.length(); i++) p.seen.add(a.getString(i));
        a = o.getJSONArray("won");
        for (int i = 0; i < a.length(); i++) p.won.add(a.getString(i));
        a = o.getJSONArray("earned");
        for (int i = 0; i < a.length(); i++) p.earned.add(Achievement.valueOf(a.getString(i)));
        a = o.getJSONArray("history");
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.getJSONObject(i);
            p.history.add(new Progress.Run(r.getString("date"), r.getString("kind"), r.getLong("souls"), r.getString("relics"), r.getString("end")));
        }
        p.endlessNight = o.getInt("endlessNight");
        p.endlessSouls = o.getLong("endlessSouls");
        return p;
    }
}
