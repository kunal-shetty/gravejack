package com.gravejack.game.rules;

/** One visible change while a hand scores, so the screen can play it back. */
public final class ScoreStep {
    public enum Source { CARD, CHARM, POCKET, MOON, STORM }

    public enum Kind { BONES, CURSE, TIMES, NOTE }

    public final Source source;
    /** -1 when the step has no charm or card. */
    public final int charmSlot, cardId;
    public final Kind kind;
    public final String text;
    public final double bones, curse;

    ScoreStep(Source source, int charmSlot, int cardId, Kind kind, String text, double bones, double curse) {
        this.source = source;
        this.charmSlot = charmSlot;
        this.cardId = cardId;
        this.kind = kind;
        this.text = text;
        this.bones = bones;
        this.curse = curse;
    }
}
