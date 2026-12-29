package com.gravejack.game;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gravejack.game.rules.Charm;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.ItemType;
import com.gravejack.game.rules.Offer;
import com.gravejack.game.view.CardView;
import com.gravejack.game.view.CharmView;
import com.gravejack.game.view.Fx;
import com.gravejack.game.view.NightView;

import java.util.LinkedHashSet;
import java.util.Set;

/** The night market between rounds. */
public class MarketActivity extends BaseActivity {
    private final Set<Integer> picked = new LinkedHashSet<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        game = store.load();
        if (game == null || game.screen != Game.Screen.SHOP) {
            finish();
            return;
        }
        content(R.layout.activity_market);
        ((NightView) findViewById(R.id.night)).hideMoon(); // the relics stand where it would be
        spinCoin();
        findViewById(R.id.restock).setOnClickListener(v -> {
            if (!game.restock()) return;
            sfx.note(330);
            render();
        });
        findViewById(R.id.start).setOnClickListener(v -> {
            if (game.watch == Game.STORM) warn();
            else start();
        });
        render();
        if (game.pendingDust >= 0) dust();
        else if (game.twist != null && game.watch == 0 && game.night % 3 == 0) {
            show(new Sheet(this, "A new twist: " + game.twist.label).text(game.twist.text + ".")
                    .text("It lasts until night " + (game.night + 3) + " brings another.", R.color.soft, 19).button("So be it", true, null), true);
        } else if (!store.flag("market-seen")) {
            store.flag("market-seen", true);
            show(new Sheet(this, "The night market")
                    .text("Spend coins here before the next round.")
                    .text("Relics help every hand you play, so buy one first. Rites level up a hand, dusts change your cards, and pocket items are used once in a round.")
                    .button("Let’s see", true, null), true);
        }
    }

    private void start() {
        game.startRound();
        store.save(game);
        go(GameActivity.class);
    }

    /** Shows who holds the next round, while there is still time to shop. */
    private void warn() {
        show(new Sheet(this, watchName() + " waits")
                .view(picture(reaperArt(game.reaper())), (int) (112 * dp), (int) (112 * dp))
                .text(reaperRules(), R.color.blood, 19)
                .button("Not yet", false, null).button("Sit down", true, this::start), true);
    }

    private void render() {
        store.save(game);
        announce(store.look(game));
        header("Night market", "Next: " + watchName() + ", " + (game.goalHidden() ? "debt unknown" : number(game.goalNow()) + " souls"));
        charmRow(this::inspect);
        LinearLayout list = findViewById(R.id.stock);
        list.removeAllViews();
        for (int i = 0; i < game.stock.size(); i++) list.addView(offer(list, i));

        boolean full = game.charms.size() >= game.charmSlots();
        StringBuilder pockets = new StringBuilder();
        for (ItemType t : game.pocket) pockets.append(pockets.length() == 0 ? "" : ", ").append(t.label);
        text(R.id.notes, (full ? "Your relic slots are full. Tap a relic to sell or fuse it." : "Tap a relic above to move, sell or fuse it.")
                + "\nPockets: " + (pockets.length() == 0 ? "empty" : pockets) + (game.pocket.size() >= Game.POCKETS ? " (full)" : "")
                + (game.twist == null ? "" : "\n\n" + game.twist.label + ": " + game.twist.text)
                + "\n\n" + (game.reaper() == null ? "The Reaper’s" : game.reaper().label + "’s") + " rules on night " + game.night + "\n" + reaperRules());
        text(R.id.restock, twoLines("Restock", game.restockCost + " coins"));
        enable(findViewById(R.id.restock), game.coins >= game.restockCost);
        text(R.id.start, twoLines("Start " + watchName(), nightName()));
    }

    private View offer(LinearLayout list, int slot) {
        Offer o = game.stock.get(slot);
        View v = getLayoutInflater().inflate(R.layout.item_offer, list, false);
        boolean cursed = o.charm != null && o.charm.cursed();
        CharmView art = v.findViewById(R.id.art);
        art.show(o);
        ((TextView) v.findViewById(R.id.name)).setText(o.label());
        TextView kind = v.findViewById(R.id.kind);
        kind.setText(cursed ? "Cursed relic, can’t be sold" : o.charm != null ? "Relic" : o.item != null ? "Pocket item" : o.wick != null ? "Rite" : "Dust");
        kind.setTextColor(getColor(cursed ? R.color.blood : o.item != null ? R.color.bones : R.color.curse));
        ((TextView) v.findViewById(R.id.text)).setText(o.text());
        if (cursed) v.setBackgroundResource(R.drawable.panel_curse);
        Button buy = v.findViewById(R.id.buy);
        buy.setText(o.sold ? "Sold" : String.valueOf(game.price(o)));
        buy.setContentDescription(o.sold ? "Sold" : "Buy " + o.label() + " for " + game.price(o) + " coins");
        enable(buy, game.canBuy(o));
        if (o.sold) v.setAlpha(0.45f);
        buy.setOnClickListener(x -> {
            if (sheetOpen() || !game.buy(slot)) return;
            sfx.chord(523, 659);
            effect(cursed ? Fx.CURSED : Fx.BURST, art, 120);
            picked.clear();
            render();
            if (game.pendingDust >= 0) dust();
        });
        return v;
    }

    /** Lets the player choose cards for a dust they just bought. */
    private void dust() {
        Offer o = game.stock.get(game.pendingDust);
        GridLayout grid = new GridLayout(this);
        int columns = Math.max(4, Math.min(8, game.pendingCards.size()));
        grid.setColumnCount(columns);
        int w = (int) Math.min(70 * dp, (getResources().getDisplayMetrics().widthPixels * 0.72f - 90 * dp) / columns);
        for (int id : game.pendingCards) {
            CardView c = new CardView(this, game.card(id), null);
            c.setSelected(picked.contains(id));
            c.setTranslationY(c.isSelected() ? -5 * dp : 0);
            c.setOnClickListener(x -> {
                if (!picked.remove(id)) {
                    if (picked.size() == o.dust.max) return;
                    picked.add(id);
                }
                dust();
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = w;
            p.height = w * 34 / 24;
            p.setMargins((int) (3 * dp), (int) (5 * dp), (int) (3 * dp), (int) (5 * dp));
            grid.addView(c, p);
        }
        show(new Sheet(this, o.label()).text(o.text() + ".")
                .view(grid, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                .button(picked.isEmpty() ? "Pick a card" : "Use on " + picked.size() + (picked.size() == 1 ? " card" : " cards"), true, !picked.isEmpty(), () -> {
                    game.applyDust(picked);
                    picked.clear();
                    sfx.chord(440, 660, 880);
                    render();
                }), false);
    }

    private void inspect(int slot) {
        Charm c = game.charms.get(slot);
        boolean partner = false;
        for (Charm o : game.charms) partner |= c.canFuseWith(o);
        String no = c.fused != null ? "Already fused" : !c.canFuse() ? "Can’t be fused" : !partner ? "No partner"
                : game.fusedHere ? "Once per market" : game.coins < Game.FUSE_COST ? "Needs " + Game.FUSE_COST + " coins" : null;
        show(charmSheet(slot)
                .button("Move left", false, slot > 0, () -> move(slot, slot - 1))
                .button("Move right", false, slot < game.charms.size() - 1, () -> move(slot, slot + 1))
                .button(c.cursed() ? "Can’t sell" : "Sell for " + c.sellValue(), false, !c.cursed(), () -> {
                    game.sell(slot);
                    sfx.note(260);
                    render();
                })
                .button(twoLines("Fuse", no == null ? Game.FUSE_COST + " coins" : no), false, no == null, () -> fuse(slot))
                .row().button("Done", true, null), true);
    }

    private void move(int from, int to) {
        game.moveCharm(from, to);
        render();
        inspect(to);
    }

    private void fuse(int slot) {
        Charm c = game.charms.get(slot);
        Sheet s = new Sheet(this, "Fuse " + c.label() + " with")
                .text("Both powers share one slot. This can’t be undone, and a fused relic can’t be fused again. Two cursed relics refuse to join.", R.color.soft, 18);
        for (int i = 0; i < game.charms.size(); i++) {
            Charm other = game.charms.get(i);
            if (!c.canFuseWith(other)) continue;
            int j = i;
            s.row().button(twoLines(other.label(), other.type.text), false, () -> {
                if (!game.fuse(slot, j)) return;
                sfx.chord(392, 523, 659, 784);
                render();
                inspect(Math.min(slot, j));
            });
        }
        show(s.row().button("Cancel", true, null), true);
    }
}
