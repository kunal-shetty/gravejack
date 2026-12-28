package com.gravejack.game.rules;

import java.util.List;

/** The running bones and curse for one hand. Charms change it, and every change is recorded as a step. */
public final class Tally {
    public final Game game;
    public final HandType type;
    public final List<Card> played;
    public double bones, curse;
    /** The charm acting right now. */
    Charm charm;
    int charmSlot = -1, cardId = -1;
    ScoreStep.Source source = ScoreStep.Source.CARD;
    /** Null when nobody will watch the hand score. */
    private final List<ScoreStep> steps;

    Tally(Game game, HandType type, List<Card> played, List<ScoreStep> steps) {
        this.game = game;
        this.type = type;
        this.played = played;
        this.steps = steps;
    }

    void addBones(int n) {
        bones += n;
        if (steps != null) say(ScoreStep.Kind.BONES, "+" + n + " bones");
    }

    void addCurse(int n) {
        curse += n;
        if (steps != null) say(ScoreStep.Kind.CURSE, "+" + n + " curse");
    }

    void timesCurse(double n) {
        curse = Math.round(curse * n * 10) / 10.0;
        if (steps != null) say(ScoreStep.Kind.TIMES, "×" + (n == Math.rint(n) ? String.valueOf((int) n) : String.valueOf(n)) + " curse");
    }

    void say(ScoreStep.Kind kind, String text) {
        if (steps != null) steps.add(new ScoreStep(source, charmSlot, cardId, kind, text, bones, curse));
    }

    void from(ScoreStep.Source source, int charmSlot, int cardId) {
        this.source = source;
        this.charmSlot = charmSlot;
        this.cardId = cardId;
    }
}
