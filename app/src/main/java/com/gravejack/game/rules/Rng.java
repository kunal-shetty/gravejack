package com.gravejack.game.rules;

import java.util.List;

/**
 * A small random generator (SplitMix64). It is our own so that a seed gives the same run on every
 * Android version, and its whole state is one number that can be saved.
 */
public final class Rng {
    private static final long STEP = 0x9E3779B97F4A7C15L;
    public long state;

    public Rng(long seed) {
        state = seed;
    }

    /** Scrambles a number so that seeds next to each other share nothing. */
    public static long mix(long z) {
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    /** A new seed made from an old one and a number, for example a night. */
    public static long seed(long from, long number) {
        return mix(mix(from + STEP) + number * STEP);
    }

    public long nextLong() {
        return mix(state += STEP);
    }

    /** A whole number from 0 up to, but not including, the bound. */
    public int nextInt(int bound) {
        return (int) ((nextLong() >>> 33) * bound >>> 31);
    }

    /** From 0 up to, but not including, 1. */
    public double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    public <T> T pick(List<T> from) {
        return from.get(nextInt(from.size()));
    }

    public <T> T pick(T[] from) {
        return from[nextInt(from.length)];
    }

    public <T> void shuffle(List<T> list) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = nextInt(i + 1);
            T t = list.get(i);
            list.set(i, list.get(j));
            list.set(j, t);
        }
    }

    /**
     * Shuffles cards by giving each one its own random place. Adding or removing a card leaves
     * the order of all the others alone.
     */
    public void shuffleCards(List<Card> cards) {
        long key = nextLong();
        cards.sort((a, b) -> {
            int order = Long.compare(seed(key, a.id), seed(key, b.id));
            return order != 0 ? order : a.id - b.id;
        });
    }
}
