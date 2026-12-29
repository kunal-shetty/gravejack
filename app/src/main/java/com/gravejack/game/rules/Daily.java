package com.gravejack.game.rules;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The deal of the day: the same cards, market and Reapers for everyone who plays the same version. */
public final class Daily {
    /** Raise this whenever new content or rules would change what a seed deals. */
    public static final int CONTENT = 2;

    /** How a scored daily run went. */
    public static final class Result {
        public final String date;
        public final long souls, best;
        public final HandType bestType;
        /** Nights survived, out of {@link Game#NIGHTS}. */
        public final int nights;

        public Result(String date, long souls, long best, HandType bestType, int nights) {
            this.date = date;
            this.souls = souls;
            this.best = best;
            this.bestType = bestType;
            this.nights = nights;
        }

        public boolean won() {
            return nights >= Game.NIGHTS;
        }
    }

    private Daily() {}

    public static long seed(LocalDate date) {
        return Rng.seed(date.toEpochDay(), CONTENT);
    }

    /** Starts a day's deal. The run keeps this date, even if it ends after midnight. */
    public static Game start(LocalDate date, boolean scored) {
        Game g = Game.newRun(seed(date));
        g.mode = scored ? Game.Mode.DAILY : Game.Mode.PRACTICE;
        g.date = date.toString();
        return g;
    }

    public static Result result(Game g) {
        return new Result(g.date, g.souls, g.best, g.bestType, g.nightsSurvived());
    }

    /** A date the way people write it: 28 December 2026. */
    public static String name(String date) {
        return LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
    }
}
