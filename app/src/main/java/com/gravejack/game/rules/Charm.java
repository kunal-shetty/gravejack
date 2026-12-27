package com.gravejack.game.rules;

import java.util.ArrayList;
import java.util.List;

/** A charm the player holds. A fused charm carries a second one. */
public final class Charm {
    public final CharmType type;
    public int growth;
    public Charm fused;
    /** Silenced by a storm for this play. */
    public boolean asleep;

    public Charm(CharmType type) {
        this.type = type;
    }

    public List<Charm> parts() {
        List<Charm> out = new ArrayList<>(2);
        out.add(this);
        if (fused != null) out.add(fused);
        return out;
    }

    public int cost() {
        return type.cost + (fused == null ? 0 : fused.type.cost);
    }

    public int sellValue() {
        return cost() / 2;
    }

    public boolean cursed() {
        return type.cursed() || fused != null && fused.type.cursed();
    }

    public boolean canFuse() {
        return fused == null && type != CharmType.MIRROR;
    }

    /** Two cursed charms can't share a slot. */
    public boolean canFuseWith(Charm other) {
        return other != this && canFuse() && other.canFuse() && !(cursed() && other.cursed());
    }

    public String label() {
        return fused == null ? type.label : type.label + " + " + fused.type.label;
    }
}
