package com.gravejack.game.rules;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Everything that outlives a run: the collection, achievements, the endless record and past runs. */
public final class Progress {
    public static final int HISTORY = 20;

    /** One finished run. */
    public static final class Run {
        public final String date, kind, relics, end;
        public final long souls;

        public Run(String date, String kind, long souls, String relics, String end) {
            this.date = date;
            this.kind = kind;
            this.souls = souls;
            this.relics = relics;
            this.end = end;
        }
    }

    /** Collection entries by {@link #key}. */
    public final Set<String> seen = new TreeSet<>(), won = new TreeSet<>();
    public final Set<Achievement> earned = EnumSet.noneOf(Achievement.class);
    /** Newest first. */
    public final List<Run> history = new ArrayList<>();
    public int endlessNight;
    public long endlessSouls;

    /** The name a relic, dust, item or Reaper is stored under. */
    public static String key(Enum<?> thing) {
        String kind = thing instanceof CharmType ? "relic" : thing instanceof DustType ? "dust" : thing instanceof ItemType ? "item" : "reaper";
        return kind + "." + thing.name();
    }

    public boolean open(DeckType deck) {
        Achievement a = Achievement.opening(deck);
        return a == null || earned.contains(a);
    }

    /** Relics the player still has to earn. */
    public Set<CharmType> locked() {
        Set<CharmType> out = EnumSet.noneOf(CharmType.class);
        for (Achievement a : Achievement.values()) if (a.relic != null && !earned.contains(a)) out.add(a.relic);
        return out;
    }

    /** Notes whatever is on show right now, and returns any new achievements. Safe to call at any time. */
    public List<Achievement> look(Game g) {
        int cursed = 0;
        boolean fused = false;
        for (Charm c : g.charms) {
            fused |= c.fused != null;
            for (Charm p : c.parts()) {
                seen.add(key(p.type));
                if (p.type.cursed()) cursed++;
            }
        }
        for (ItemType i : g.pocket) seen.add(key(i));
        if (g.screen == Game.Screen.SHOP)
            for (Offer o : g.stock)
                if (o.wick == null) seen.add(key(o.charm != null ? o.charm : o.item != null ? o.item : o.dust));
        if (g.watch == Game.STORM && g.screen != Game.Screen.SHOP && g.reaper() != null) seen.add(key(g.reaper()));
        List<Achievement> out = new ArrayList<>();
        earn(out, Achievement.FUSED, fused);
        earn(out, Achievement.CURSED, cursed >= 3);
        earn(out, Achievement.RICH, g.coins >= 40);
        earn(out, Achievement.NIGHTS, g.night >= 8);
        if (g.endless() && g.night > endlessNight) endlessNight = g.night;
        if (g.endless() && g.souls > endlessSouls) endlessSouls = g.souls;
        return out;
    }

    /** Call once after each hand, with its result. */
    public List<Achievement> played(Game g, ScoreResult r) {
        List<Achievement> out = look(g);
        earn(out, Achievement.FLUSHES, g.timesPlayed.getOrDefault(HandType.FLUSH, 0) + g.timesPlayed.getOrDefault(HandType.SFLUSH, 0) >= 4);
        earn(out, Achievement.FOUR, r.type == HandType.FOUR);
        earn(out, Achievement.SFLUSH, r.type == HandType.SFLUSH);
        earn(out, Achievement.FIVE, r.type == HandType.FIVE);
        earn(out, Achievement.BIG, r.total >= 10000);
        earn(out, Achievement.HUGE, r.total >= 100000);
        earn(out, Achievement.DAILY, g.mode == Game.Mode.DAILY && (g.screen == Game.Screen.LOST || g.won()));
        if (g.screen != Game.Screen.WON) return out;

        boolean storm = g.watch == Game.STORM;
        int relics = 0;
        for (Charm c : g.charms) relics += c.parts().size();
        earn(out, Achievement.PAID, true);
        earn(out, Achievement.REAPED, storm);
        earn(out, Achievement.LIGHT, storm && g.night > 1 && relics <= 2);
        earn(out, Achievement.LAST, g.plays == 0);
        earn(out, Achievement.ONCE, g.made == 1);
        earn(out, Achievement.MOON, storm && (g.moon + 3) % 4 == Game.FULL_MOON && !g.moonOff()); // it has moved on since
        if (storm && g.reaper() != null) won.add(key(g.reaper()));
        boolean all = true;
        for (StormType s : StormType.values()) all &= !s.named() || won.contains(key(s));
        earn(out, Achievement.BROTHERS, all);
        if (!g.won()) return out;

        earn(out, Achievement.FREE, true);
        earn(out, Achievement.TIER, g.tier >= 3);
        for (Charm c : g.charms) for (Charm p : c.parts()) won.add(key(p.type));
        for (DustType d : g.usedDusts) won.add(key(d));
        for (ItemType i : g.usedItems) won.add(key(i));
        return out;
    }

    private void earn(List<Achievement> fresh, Achievement a, boolean done) {
        if (done && earned.add(a)) fresh.add(a);
    }

    /** Writes a finished run into the history. */
    public void finished(Game g, String date) {
        StringBuilder relics = new StringBuilder();
        for (Charm c : g.charms) relics.append(relics.length() == 0 ? "" : ", ").append(c.label());
        String kind = g.mode == Game.Mode.DAILY ? "Daily" : g.mode == Game.Mode.PRACTICE ? "Practice"
                : (g.mode == Game.Mode.ENDLESS ? "Endless, " : "") + g.deckType.label + (g.tier > 1 ? ", tier " + g.tier : "");
        history.add(0, new Run(g.date.isEmpty() ? date : g.date, kind, g.souls, relics.length() == 0 ? "No relics" : relics.toString(), end(g)));
        while (history.size() > HISTORY) history.remove(history.size() - 1);
    }

    private static String end(Game g) {
        String at = g.watch < Game.STORM ? Game.WATCHES[g.watch] : g.reaper() != null ? g.reaper().label : Game.WATCHES[g.watch];
        if (g.won()) return "Walked free";
        if (g.screen == Game.Screen.LOST) return (g.cleared ? "Walked free, then fell to " : "Fell to ") + at + " on night " + g.night
                + ", " + String.format(Locale.US, "%,d", g.goal - g.score) + " souls short";
        return (g.cleared ? "Walked free, then left" : "Gave up") + " on night " + g.night;
    }
}
