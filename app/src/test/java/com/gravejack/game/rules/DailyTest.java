package com.gravejack.game.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DailyTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 28);

    @Test
    public void everyoneGetsTheSameDealOnADay() {
        Game scored = Daily.start(DAY, true), practice = Daily.start(DAY, false);
        assertEquals(ids(scored.hand), ids(practice.hand));
        assertEquals(ids(scored.draw), ids(practice.draw));
        assertEquals(scored.storms, practice.storms);
        assertEquals(Game.Mode.DAILY, scored.mode);
        assertEquals(Game.Mode.PRACTICE, practice.mode);
        assertEquals("2026-12-28", scored.date);
        assertNotEquals(ids(scored.hand), ids(Daily.start(DAY.plusDays(1), true).hand));
    }

    @Test
    public void daysNeverShareASeed() {
        Set<Long> seeds = new HashSet<>();
        for (int i = 0; i < 4000; i++) seeds.add(Daily.seed(DAY.plusDays(i)));
        assertEquals(4000, seeds.size());
    }

    @Test
    public void resultCountsSoulsAndWholeNights() {
        Game g = Daily.start(DAY, true);
        long first = g.play(new ArrayList<>(g.hand.subList(0, 1))).total;
        assertEquals(first, Daily.result(g).souls);
        assertEquals(0, Daily.result(g).nights);
        g.night = Game.NIGHTS;
        g.watch = Game.STORM;
        assertEquals(Game.NIGHTS - 1, Daily.result(g).nights);
        g.startRound();
        g.storms.clear();
        g.goal = 1;
        long second = g.play(new ArrayList<>(g.hand.subList(0, 1))).total;
        assertEquals("souls add up over rounds", first + second, Daily.result(g).souls);
        assertEquals(true, Daily.result(g).won());
        assertEquals("28 December 2026", Daily.name(g.date));
    }

    private static List<Integer> ids(List<Card> cards) {
        List<Integer> out = new ArrayList<>();
        for (Card c : cards) out.add(c.id);
        return out;
    }
}
