package com.gravejack.game;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.gravejack.game.rules.Card;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandEvaluator;
import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.ItemType;
import com.gravejack.game.rules.ScoreResult;
import com.gravejack.game.rules.ScoreStep;
import com.gravejack.game.rules.StormType;
import com.gravejack.game.view.CardView;
import com.gravejack.game.view.CharmView;
import com.gravejack.game.view.Fx;
import com.gravejack.game.view.HandView;
import com.gravejack.game.view.LiveTextView;
import com.gravejack.game.view.NightView;
import com.gravejack.game.view.Pixels;
import com.gravejack.game.view.StageView;

import android.graphics.drawable.BitmapDrawable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** A round of cards. */
public class GameActivity extends BaseActivity {
    /** Guided first round. Steps that wait for the player have no Next button. */
    private static final String[] LESSON = {
            "You died. But I like card games, so here is a deal: pay me in souls, and you may leave.",
            "You owe 150 souls this round. You have 4 plays to earn them.",
            "Tap both Kings. Two of the same rank make a Pair.",
            "A Pair is worth 12 bones × 2 curse, and each King adds 10 bones. Bones × curse is what you earn.",
            "Now press Play hand.",
            "Bad cards? Pick the ones you don’t want, up to 5, and press Swap.",
            "The moon moves after every play and swap. Play your best hand under a full moon for ×1.5 curse.",
            "You know enough. Earn the rest of the 150 souls. Bigger hands pay far more."};
    private static final int PICK_KINGS = 2, PLAY = 4, SWAP = 5;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private HandView hand;
    private boolean busy;
    private boolean tierOpened;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        game = store.load();
        if (game == null || game.screen == Game.Screen.SHOP) {
            finish();
            return;
        }
        content(R.layout.activity_game);
        hand = findViewById(R.id.hand);
        hand.onSelectionChange(() -> {
            sfx.note(hand.chosen(game).isEmpty() ? 350 : 440);
            if (game.lesson == PICK_KINGS && kingsPicked()) lesson(PICK_KINGS + 1);
            preview();
        });
        findViewById(R.id.play).setOnClickListener(v -> play());
        findViewById(R.id.swap).setOnClickListener(v -> swap());
        findViewById(R.id.sort).setOnClickListener(v -> {
            game.sortBySuit = !game.sortBySuit;
            game.sortHand();
            render(Collections.emptyList());
        });
        findViewById(R.id.coachNext).setOnClickListener(v -> lesson(game.lesson + 1));
        ((LiveTextView) findViewById(R.id.coachText)).setSpoken();
        spinCoin();
        List<Integer> all = new ArrayList<>();
        for (Card c : game.hand) all.add(c.id);
        render(all);
        if (game.screen == Game.Screen.WON) won();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ---- Drawing the round ----

    private void render(List<Integer> fresh) {
        store.save(game);
        header(Game.WATCHES[game.watch], nightName());
        ((NightView) findViewById(R.id.night)).setReaper(game.watch == Game.STORM);
        stage().show(game.watch == Game.STORM, game.plays, game.draw.size());
        showScore(game.score);
        charmRow(this::inspect);
        pocket(R.id.pocket0, 0);
        pocket(R.id.pocket1, 1);
        LinearLayout moons = findViewById(R.id.moons);
        moons.removeAllViews();
        for (int i = 0; i < 4; i++) {
            ImageView v = new ImageView(this);
            BitmapDrawable d = new BitmapDrawable(getResources(), Pixels.named(this, "moon_" + i));
            d.setFilterBitmap(false);
            v.setImageDrawable(d);
            v.setAlpha(i == game.moon ? 1 : 0.25f);
            moons.addView(v, new LinearLayout.LayoutParams((int) (26 * dp), (int) (24 * dp)));
        }
        String rules = game.moonOff() ? "The moon has no effect" : Game.MOONS[game.moon] + ": " + Game.MOON_EFFECTS[game.moon];
        if (game.watch == Game.STORM) rules += "\n" + (game.calm ? "The Reaper’s rules are off" : reaperRules());
        text(R.id.rules, rules);
        text(R.id.play, twoLines("Play hand", game.plays + " left"));
        text(R.id.swap, twoLines("Swap", game.swaps + " left"));
        text(R.id.sort, twoLines("Sort", game.sortBySuit ? "by rank" : "by suit"));
        hand.show(game, fresh);
        coach();
        preview();
    }

    private StageView stage() {
        return findViewById(R.id.stage);
    }

    private void showScore(long score) {
        stage().showSouls(number(game.goal), number(score));
        ((ProgressBar) findViewById(R.id.progress)).setProgress((int) Math.min(100, score * 100 / game.goal));
    }

    private void pocket(int id, int slot) {
        CharmView v = findViewById(id);
        if (slot >= game.pocket.size()) {
            v.clear("Empty pocket");
            return;
        }
        v.show(game.pocket.get(slot));
        v.setOnClickListener(x -> {
            if (!busy) item(slot);
        });
    }

    private void preview() {
        List<Card> cards = hand.chosen(game);
        String ready = (game.bonusBones > 0 ? "+80 bones ready" : "") + (game.bonusTimes > 1 ? (game.bonusBones > 0 ? ", " : "") + "×1.5 ready" : "");
        if (cards.isEmpty()) {
            text(R.id.handName, twoLines("Pick 1 to 5 cards", ready.isEmpty() ? "Play or swap them" : ready));
            totals(0, 0);
        } else {
            HandType t = HandEvaluator.evaluate(cards).type;
            boolean dead = game.storm(StormType.RESTLESS) && game.used.contains(t);
            text(R.id.handName, twoLines(t.label, dead ? "Already used, earns 0" : "Level " + game.level(t) + (ready.isEmpty() ? "" : ", " + ready)));
            totals(dead ? 0 : game.baseBones(t), dead ? 0 : game.baseCurse(t));
        }
        boolean wait = game.lesson >= 0 && game.lesson < LESSON.length - 1;
        enable(findViewById(R.id.play), !busy && !cards.isEmpty() && (!wait || game.lesson == PLAY));
        enable(findViewById(R.id.swap), !busy && !cards.isEmpty() && game.swaps > 0 && (!wait || game.lesson == SWAP));
        enable(findViewById(R.id.sort), !busy);
    }

    private void totals(double bones, double curse) {
        text(R.id.bones, number(bones));
        text(R.id.curse, number(curse));
    }

    // ---- The guided round ----

    private void coach() {
        boolean on = game.lesson >= 0;
        findViewById(R.id.coach).setVisibility(on ? View.VISIBLE : View.GONE);
        findViewById(R.id.charms).setVisibility(on ? View.GONE : View.VISIBLE);
        if (!on) return;
        text(R.id.coachText, LESSON[game.lesson]);
        boolean waits = game.lesson == PICK_KINGS || game.lesson == PLAY || game.lesson == SWAP || game.lesson == LESSON.length - 1;
        findViewById(R.id.coachNext).setVisibility(waits ? View.GONE : View.VISIBLE);
    }

    private void lesson(int step) {
        game.lesson = step == PICK_KINGS && kingsPicked() ? step + 1 : step;
        store.save(game);
        coach();
        preview();
    }

    private boolean kingsPicked() {
        List<Card> c = hand.chosen(game);
        return c.size() == 2 && c.get(0).rank == 13 && c.get(1).rank == 13;
    }

    // ---- Actions ----

    private void play() {
        List<Card> cards = hand.chosen(game);
        if (busy || cards.isEmpty()) return;
        HandType type = HandEvaluator.evaluate(cards).type;
        int bones = game.baseBones(type), curse = game.baseCurse(type);
        long before = game.score;
        boolean finale = game.finalWin();
        if (game.lesson == PLAY) game.lesson++;
        // The result is settled and saved first, so closing the app mid-animation loses nothing.
        ScoreResult r = game.play(cards);
        if (game.screen == Game.Screen.WON) game.lesson = -1;
        store.save(game);
        if (game.screen == Game.Screen.WON && finale) tierOpened = store.recordWin(game.tier);

        setBusy(true);
        for (int i = 0; i < hand.getChildCount(); i++) {
            CardView v = (CardView) hand.getChildAt(i);
            if (!cards.contains(v.card)) v.setAlpha(0.45f);
        }
        totals(r.dead ? 0 : bones, r.dead ? 0 : curse);
        double slow = store.flag("fast") ? 0.4 : 1;
        long at = (long) (260 * slow), gap = (long) (310 * slow * Math.max(0.4, Math.min(1, 12.0 / Math.max(1, r.steps.size()))));
        for (int i = 0; i < r.steps.size(); i++) {
            ScoreStep s = r.steps.get(i);
            int n = i;
            handler.postDelayed(() -> step(s, n), at);
            at += gap;
        }
        handler.postDelayed(() -> total(r, before, cards), at);
        handler.postDelayed(() -> settle(r), at + (long) (1000 * slow) + 150);
    }

    private void step(ScoreStep s, int n) {
        LinearLayout charms = findViewById(R.id.charms);
        View on = s.charmSlot >= 0 ? charms.getChildAt(s.charmSlot) : s.cardId >= 0 ? hand.find(s.cardId)
                : findViewById(s.source == ScoreStep.Source.MOON ? R.id.moons : R.id.handName);
        View card = s.cardId >= 0 ? hand.find(s.cardId) : null;
        bump(on);
        if (card != null && card != on) bump(card);
        boolean times = s.kind == ScoreStep.Kind.TIMES;
        pop(on, s.text, s.kind == ScoreStep.Kind.BONES ? R.color.bones : s.kind == ScoreStep.Kind.NOTE ? R.color.gold : R.color.curse, times);
        totals(s.bones, s.curse);
        bump(findViewById(s.kind == ScoreStep.Kind.BONES ? R.id.bones : R.id.curse));
        if (s.kind == ScoreStep.Kind.NOTE) return;
        double hz = 300 * Math.pow(1.059, Math.min(24, n));
        if (times) {
            sfx.hit(hz);
            effect(Fx.SPARK, on, 150);
            shake();
        } else sfx.note(hz);
    }

    private void total(ScoreResult r, long before, List<Card> cards) {
        text(R.id.handName, twoLines(r.dead ? "No souls" : "+" + number(r.total) + " souls", r.type.label));
        text(R.id.coins, String.valueOf(game.coins));
        for (Card c : cards) hand.find(c.id).animate().alpha(0).translationY(-120 * dp).setStartDelay(0).setDuration(250);
        for (int id : r.hail) {
            CardView v = hand.find(id);
            effect(Fx.HANDS, v, 170);
            v.animate().alpha(0).translationY(80 * dp).setStartDelay(150).setDuration(400);
        }
        if (r.total > 0) effect(Fx.BURST, StageView.SOULS, 130);
        hand.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        long gain = game.score - before;
        for (int k = 1; k <= 12; k++) {
            int part = k;
            handler.postDelayed(() -> showScore(part == 12 ? game.score : before + gain * part / 12), k * 30L);
        }
    }

    private void settle(ScoreResult r) {
        hand.clearSelection();
        setBusy(false);
        if (game.screen == Game.Screen.WON) {
            sfx.chord(392, 494, 587, 784);
            won();
        } else if (game.screen == Game.Screen.LOST) {
            sfx.hit(220);
            stage().laugh();
            effect(Fx.HANDS, StageView.REAPER, 320);
            lost();
        } else render(r.drawn);
    }

    private void swap() {
        List<Card> cards = hand.chosen(game);
        if (busy || cards.isEmpty() || game.swaps == 0) return;
        for (Card c : cards) hand.find(c.id).animate().alpha(0).translationY(70 * dp).setStartDelay(0).setDuration(170);
        if (game.lesson == SWAP) game.lesson++;
        List<Integer> fresh = game.swap(cards);
        store.save(game);
        setBusy(true);
        sfx.note(220);
        handler.postDelayed(() -> {
            hand.clearSelection();
            setBusy(false);
            render(fresh);
        }, 190);
    }

    private void setBusy(boolean on) {
        busy = on;
        hand.setLocked(on);
        for (int id : new int[]{R.id.play, R.id.swap, R.id.sort, R.id.menu, R.id.help}) enable(findViewById(id), !on);
    }

    private void item(int slot) {
        ItemType t = game.pocket.get(slot);
        List<Card> cards = hand.chosen(game);
        boolean ok = game.canUse(t, cards.size());
        CharmView art = new CharmView(this, null);
        art.show(t);
        Sheet s = new Sheet(this, t.label).view(art, (int) (96 * dp), (int) (96 * dp)).text(t.text + ".");
        if (!ok) s.text(t == ItemType.INK ? "Select 2 or 3 cards first." : t == ItemType.CALM ? "Save it for the Reaper’s round."
                : t == ItemType.MOONSTONE ? "The moon is already full, or can’t help you right now." : "One is already waiting for your next hand.", R.color.blood, 19);
        show(s.button("Keep it", false, null).button("Use it", true, ok, () -> {
            List<Integer> fresh = game.useItem(slot, cards);
            if (!fresh.isEmpty()) hand.clearSelection();
            sfx.chord(587, 740, 880);
            effect(Fx.BURST, StageView.REAPER, 200);
            render(fresh);
        }), true);
    }

    private void inspect(int slot) {
        if (busy) return;
        show(charmSheet(slot)
                .button("Move left", false, slot > 0, () -> move(slot, slot - 1))
                .button("Move right", false, slot < game.charms.size() - 1, () -> move(slot, slot + 1))
                .row().button("Done", true, null), true);
    }

    private void move(int from, int to) {
        game.moveCharm(from, to);
        render(Collections.emptyList());
        inspect(to);
    }

    // ---- The end of a round ----

    private void won() {
        boolean finale = game.finalWin();
        Sheet s = new Sheet(this, finale ? "You walk free" : Game.WATCHES[game.watch] + " survived");
        if (finale) {
            s.text("Five nights paid in full. The Reaper tips his hood and deals someone else in.");
            s.text("Best hand: " + game.bestType.label + ", " + number(game.best) + " souls.", R.color.soft, 19);
            if (tierOpened) s.text("Tier " + (game.tier + 1) + " unlocked: " + Game.TIERS[game.tier] + ".", R.color.gold, 21);
            effect(Fx.SOUL, StageView.REAPER, 220);
        }
        int sum = 0;
        for (Game.PayLine p : game.payout()) {
            s.line(p.label, signed(p.coins));
            sum += p.coins;
        }
        s.line("Coins earned", signed(sum));
        if (finale) s.button("Title screen", false, () -> {
            game.screen = Game.Screen.LOST; // ends the run, which clears the save
            store.save(game);
            finish();
        });
        show(s.button(finale ? "Keep going, endless" : "To the night market", true, () -> {
            game.openShop();
            store.save(game);
            go(MarketActivity.class);
        }), false);
    }

    private void lost() {
        show(new Sheet(this, "Your soul is mine")
                .text("You reached " + Game.WATCHES[game.watch] + " on night " + game.night + " and were " + number(game.goal - game.score) + " souls short.")
                .text((game.best > 0 ? "Best hand: " + game.bestType.label + ", " + number(game.best) + " souls. " : "") + "Best ever: " + number(store.best()) + ".", R.color.soft, 19)
                .button("Title screen", false, this::finish)
                .button("New run", true, () -> begin(Game.newRun(new Random(), game.tier))), false);
    }

    // ---- Small animations ----

    private void bump(View v) {
        v.animate().cancel();
        v.setScaleX(1.18f);
        v.setScaleY(1.18f);
        v.animate().scaleX(1).scaleY(1).setStartDelay(0).setDuration(170);
    }

    private void shake() {
        View c = findViewById(R.id.content);
        c.setTranslationX(5 * dp);
        c.animate().translationX(0).setInterpolator(t -> 1 - (float) Math.cos(t * 14) * (1 - t)).setDuration(220);
    }

    private void pop(View on, String text, int color, boolean big) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(getColor(color));
        t.setTextSize(big ? 32 : 25);
        t.setShadowLayer(1, 2 * dp, 2 * dp, 0xFF000000);
        overlay().addView(t, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        t.measure(0, 0);
        float[] c = centre(on);
        float x = Math.max(0, Math.min(overlay().getWidth() - t.getMeasuredWidth(), c[0] - t.getMeasuredWidth() / 2f));
        t.setX(x);
        t.setY(c[1] - on.getHeight() / 2f - 26 * dp);
        t.animate().translationYBy(-24 * dp).alpha(0).setStartDelay(250).setDuration(450).withEndAction(() -> overlay().removeView(t));
    }
}
