package com.gravejack.game.rules;

import java.util.ArrayList;
import java.util.List;

/** Scores a hand without changing the game. */
public final class Scorer {
    private Scorer() {}

    public static ScoreResult score(Game g, List<Card> played) {
        return score(g, played, true);
    }

    /** What a hand would pay, without the steps to get there. Much quicker when comparing many hands. */
    public static long worth(Game g, List<Card> played) {
        return score(g, played, false).total;
    }

    private static ScoreResult score(Game g, List<Card> played, boolean show) {
        HandEvaluator.Result hand = HandEvaluator.evaluate(played);
        ScoreResult r = new ScoreResult();
        r.type = hand.type;
        r.scoring = hand.scoring;
        if (g.storm(StormType.RESTLESS) && g.used.contains(hand.type)) {
            r.dead = true;
            return r;
        }
        Tally t = new Tally(g, hand.type, played, show ? r.steps : null);
        t.bones = g.baseBones(hand.type);
        t.curse = g.baseCurse(hand.type);

        List<List<Charm>> live = new ArrayList<>();
        int extra = 0, encore = 0;
        for (int i = 0; i < g.charms.size(); i++) {
            List<Charm> powers = powers(g, i);
            live.add(powers);
            for (Charm p : powers) {
                if (p.type == CharmType.WHISTLE) extra += 2;
                if (p.type == CharmType.HEARSE) encore++;
            }
        }

        for (int n = 0; n < hand.scoring.size(); n++) {
            Card c = hand.scoring.get(n);
            t.from(ScoreStep.Source.CARD, -1, c.id);
            if (g.fogged(c)) {
                t.say(ScoreStep.Kind.NOTE, "Fogged");
                continue;
            }
            int again = (n == 0 ? extra : 0) + (n == hand.scoring.size() - 1 ? encore : 0);
            for (int rep = 0; rep <= again; rep++) {
                t.from(ScoreStep.Source.CARD, -1, c.id);
                if (g.bare(c)) t.say(ScoreStep.Kind.NOTE, "No bones");
                else t.addBones(c.pips() + (c.coat == Card.Coat.WAXED ? 40 : 0));
                if (c.coat == Card.Coat.FLARING) t.addCurse(5);
                if (c.coat == Card.Coat.PRISM) t.timesCurse(1.5);
                for (int i = 0; i < live.size(); i++) {
                    t.from(ScoreStep.Source.CHARM, i, c.id);
                    for (Charm p : live.get(i)) p.type.onCard(c, t);
                }
            }
        }

        t.from(ScoreStep.Source.POCKET, -1, -1);
        if (g.bonusBones > 0) t.addBones(g.bonusBones);
        for (int i = 0; i < live.size(); i++) {
            t.from(ScoreStep.Source.CHARM, i, -1);
            for (Charm p : live.get(i)) {
                t.charm = p;
                p.type.onHand(t);
            }
        }
        t.from(ScoreStep.Source.POCKET, -1, -1);
        if (g.bonusTimes > 1) t.timesCurse(g.bonusTimes);

        t.from(ScoreStep.Source.MOON, -1, -1);
        if (g.twist == TwistType.MOON) {
            if (g.moon == Game.FULL_MOON && !g.moonOff()) t.timesCurse(3);
        } else if (!g.moonOff()) {
            if (g.moon == 1) t.addBones(20);
            if (g.moon == Game.FULL_MOON) t.timesCurse(1.5);
            if (g.moon == 3) {
                r.coins = 2;
                t.say(ScoreStep.Kind.NOTE, "+2 coins");
            }
        }
        if (g.twist == TwistType.VEIL) {
            t.from(ScoreStep.Source.STORM, -1, -1);
            t.timesCurse(1.5);
        }
        if (g.storm(StormType.JINX) && hand.type == g.jinx) {
            t.from(ScoreStep.Source.STORM, -1, -1);
            t.timesCurse(0.5);
        }
        r.bones = t.bones;
        r.curse = t.curse;
        r.total = Math.round(t.bones * t.curse);
        if (g.storm(StormType.TWIN) && g.made == 1 && r.total <= g.firstScore) {
            t.from(ScoreStep.Source.STORM, -1, -1);
            t.say(ScoreStep.Kind.NOTE, "Too weak");
            r.dead = true;
            r.total = 0;
        }
        return r;
    }

    /** The charms that act from slot i. A mirror borrows from the first non-mirror to its right. */
    private static List<Charm> powers(Game g, int i) {
        if (g.charms.get(i).asleep) return new ArrayList<>();
        int j = i;
        while (j < g.charms.size() && g.charms.get(j).type == CharmType.MIRROR) j++;
        if (j >= g.charms.size() || g.charms.get(j).asleep) return new ArrayList<>();
        return g.charms.get(j).parts();
    }
}
