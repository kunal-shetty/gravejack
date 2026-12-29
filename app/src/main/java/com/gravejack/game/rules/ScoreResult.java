package com.gravejack.game.rules;

import java.util.ArrayList;
import java.util.List;

public final class ScoreResult {
    public HandType type;
    public List<Card> scoring;
    public final List<ScoreStep> steps = new ArrayList<>();
    public double bones, curse;
    public long total;
    public int coins;
    /** True when a Reaper’s rule leaves the hand worth nothing: a repeat, or a second play that is too weak. */
    public boolean dead;
    /** Cards knocked away by Grasping Hands, and cards drawn afterwards. */
    public final List<Integer> hail = new ArrayList<>(), drawn = new ArrayList<>();
}
