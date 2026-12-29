package com.gravejack.game;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.Card;
import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandEvaluator;
import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.ItemType;
import com.gravejack.game.rules.Progress;
import com.gravejack.game.rules.ScoreResult;
import com.gravejack.game.rules.ScoreStep;
import com.gravejack.game.rules.StormType;
import com.gravejack.game.view.CardView;
import com.gravejack.game.view.CharmView;
import com.gravejack.game.view.DeckGrid;
import com.gravejack.game.view.DeckView;
import com.gravejack.game.view.Fx;
import com.gravejack.game.view.HandView;
import com.gravejack.game.view.LiveTextView;
import com.gravejack.game.view.NightView;
import com.gravejack.game.view.SoulMeter;
import com.gravejack.game.view.TableView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
    /** Achievements from this hand that the player has not been told about. */
    private final List<Achievement> earned = new ArrayList<>();
    private final Banter banter = new Banter();
    private final Runnable hush = () -> findViewById(R.id.speech).setVisibility(View.INVISIBLE);
    private long saidAt;
    private HandType remarked;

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
            react();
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
        findViewById(R.id.deck).setOnClickListener(v -> deck());
        findViewById(R.id.rules).setOnClickListener(v -> rules());
        findViewById(R.id.coachNext).setOnClickListener(v -> lesson(game.lesson + 1));
        ((LiveTextView) findViewById(R.id.coachText)).setSpoken();
        ((LiveTextView) findViewById(R.id.speech)).setSpoken();
        spinCoin();
        List<Integer> all = new ArrayList<>();
        for (Card c : game.hand) all.add(c.id);
        render(all);
        announce(store.look(game));
        if (game.screen == Game.Screen.WON) won();
        else handler.postDelayed(() -> say(game.watch != Game.STORM ? Banter.HELLO : rival() == null ? Banter.ANGRY : Banter.hello(rival())), 900);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ---- Drawing the round ----

    private void render(List<Integer> fresh) {
        store.save(game);
        header(watchName(), nightName());
        NightView night = findViewById(R.id.night);
        night.setReaper(game.watch == Game.STORM);
        night.setMoon(game.moon);
        table().show(game.watch == Game.STORM, rival(), game.plays);
        ((DeckView) findViewById(R.id.deck)).show(game.draw);
        showScore(game.score);
        charmRow(this::inspect);
        pocket(R.id.pocket0, 0);
        pocket(R.id.pocket1, 1);
        LinearLayout moons = findViewById(R.id.moons);
        moons.removeAllViews();
        for (int i = 0; i < 4; i++) {
            ImageView v = picture("moon_" + i);
            v.setAlpha(i == game.moon ? 1 : 0.25f);
            moons.addView(v, new LinearLayout.LayoutParams((int) (24 * dp), (int) (22 * dp)));
        }
        String rules = game.moonOff() ? "The moon has no effect" : Game.MOONS[game.moon] + ": " + game.moonEffect();
        if (game.watch == Game.STORM) rules += "\n" + (game.calm ? "The Reaper’s rules are off" : reaperRules());
        if (game.twist != null) rules += "\n" + game.twist.label + ": " + game.twist.text;
        text(R.id.rules, rules);
        text(R.id.play, twoLines("Play hand", game.plays + " left"));
        text(R.id.swap, twoLines("Swap", game.swaps + " left"));
        text(R.id.sort, twoLines("Sort", game.sortBySuit ? "by rank" : "by suit"));
        hand.show(game, fresh);
        coach();
        preview();
    }

    /** The named Reaper across the table, or null. */
    private StormType rival() {
        return game.watch == Game.STORM ? game.reaper() : null;
    }

    private TableView table() {
        return findViewById(R.id.table);
    }

    private void showScore(long score) {
        boolean hidden = game.goalHidden();
        table().showSouls(hidden ? "?" : number(game.goal), number(score));
        ((SoulMeter) findViewById(R.id.progress)).setPaid(hidden ? 0 : (float) ((double) score / game.goal));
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

    // ---- The Reaper ----

    /** He says one of these lines, looking at the player. Silent while he is teaching. */
    private void say(String[] lines) {
        if (game.lesson >= 0 && lines != Banter.LOST) return;
        String line = banter.from(lines);
        TextView bubble = findViewById(R.id.speech);
        ViewGroup.LayoutParams p = bubble.getLayoutParams();
        p.width = (int) table().spot(TableView.SPEECH)[0];
        bubble.setLayoutParams(p);
        bubble.setText(line);
        bubble.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hush);
        handler.postDelayed(hush, 1900 + line.length() * 45L);
        saidAt = SystemClock.uptimeMillis();
        speak(line.length());
        table().stare(2600);
    }

    /** Moves his jaw and mumbles for a line of this length. */
    private void speak(int letters) {
        table().talk(letters * 32L + 150);
        for (int i = 0; i < Math.min(9, 1 + letters / 4); i++) {
            double hz = 220 + (i * 7 + letters) % 5 * 9;
            handler.postDelayed(() -> sfx.note(hz), i * 110L);
        }
    }

    /** Any touch of the cards gets his eyes, and often a remark. */
    private void react() {
        table().stare(2200);
        List<Card> cards = hand.chosen(game);
        HandType type = cards.isEmpty() ? null : HandEvaluator.evaluate(cards).type;
        boolean changed = type != remarked && type != HandType.HIGH, quiet = SystemClock.uptimeMillis() - saidAt > 2600;
        remarked = type;
        if (type != null && (changed || quiet)) say(Banter.about(type, cards.size()));
    }

    private void deck() {
        if (busy) return;
        say(Banter.DECK);
        show(new Sheet(this, game.draw.size() + " cards left in the deck")
                .text("Bright cards can still be drawn. Dark ones are in your hand or already gone.", R.color.soft, 18)
                .view(new DeckGrid(this, game.draw), LinearLayout.LayoutParams.MATCH_PARENT, (int) (148 * dp))
                .button("Back to the game", true, null), true);
    }

    private void rules() {
        Sheet s = new Sheet(this, "This round").text(((TextView) findViewById(R.id.rules)).getText());
        show(s.button("Got it", true, null), true);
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
            text(R.id.handName, twoLines(t.label, dead ? "Already used, earns 0" : !game.canPlay(cards.size()) ? "The Judge wants " + Game.JUDGE_MIN + " cards" : "Level " + game.level(t) + (ready.isEmpty() ? "" : ", " + ready)));
            totals(dead ? 0 : game.baseBones(t), dead ? 0 : game.baseCurse(t));
        }
        boolean wait = game.lesson >= 0 && game.lesson < LESSON.length - 1;
        enable(findViewById(R.id.play), !busy && game.canPlay(cards.size()) && (!wait || game.lesson == PLAY));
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
        if (!LESSON[game.lesson].contentEquals(((TextView) findViewById(R.id.coachText)).getText())) {
            speak(LESSON[game.lesson].length());
            table().stare(4000);
        }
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
        if (busy || !game.canPlay(cards.size())) return;
        HandType type = HandEvaluator.evaluate(cards).type;
        int bones = game.baseBones(type), curse = game.baseCurse(type);
        long before = game.score;
        if (game.lesson == PLAY) game.lesson++;
        // The result is settled and saved first, so closing the app mid-animation loses nothing.
        ScoreResult r = game.play(cards);
        if (game.screen == Game.Screen.WON) game.lesson = -1;
        store.save(game);
        earned.addAll(store.played(game, r));
        if (game.screen == Game.Screen.LOST) store.finish(game);
        else if (game.won()) store.settle(game);
        if (game.won() && game.mode != Game.Mode.PRACTICE) tierOpened = store.recordWin(game.tier);

        setBusy(true);
        say(rival() == null ? Banter.PLAY : Banter.play(rival()));
        table().stare(20000);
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
        handler.postDelayed(() -> settle(r), at + flight() + (long) (900 * slow) + 300);
    }

    private void step(ScoreStep s, int n) {
        ViewGroup charms = findViewById(R.id.charms);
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
        long flight = flight();
        table().glance(1, 0.4f, flight + 500);
        for (int i = 0; i < cards.size(); i++) fly(hand.find(cards.get(i).id), i * flight / 12, flight * 2 / 3);
        for (int id : new int[]{R.id.bones, R.id.curse}) {
            TextView from = findViewById(id), copy = label((id == R.id.curse ? "×" : "") + from.getText(), from.getCurrentTextColor(), 30);
            place(copy, from, 0);
            fly(copy, flight / 4, flight * 3 / 4);
            handler.postDelayed(() -> overlay().removeView(copy), flight + 60);
        }
        for (int id : r.hail) {
            CardView v = hand.find(id);
            effect(Fx.HANDS, v, 170);
            v.animate().alpha(0).translationY(80 * dp).setStartDelay(150).setDuration(400);
        }
        hand.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        long gain = game.score - before;
        for (int k = 1; k <= 12; k++) {
            int part = k;
            handler.postDelayed(() -> showScore(part == 12 ? game.score : before + gain * part / 12), flight + k * 35L);
        }
        handler.postDelayed(() -> {
            table().land();
            totals(0, 0);
            if (r.total > 0) {
                effect(Fx.BURST, TableView.PAID, 150);
                sfx.chord(523, 659, 784);
            }
            table().stare(3000);
            say(game.screen == Game.Screen.WON ? Banter.WON : Banter.paid(r.total, game.goal));
        }, flight);
    }

    /** How long the cards take to reach the paid stone. */
    private long flight() {
        return store.flag("fast") ? 300 : 620;
    }

    /** Sends a view into the paid stone, shrinking as it goes. */
    private void fly(View v, long delay, long time) {
        float[] a = centre(v), b = centre(TableView.PAID);
        v.setAlpha(1);
        v.animate().translationXBy(b[0] - a[0]).translationYBy(b[1] - a[1]).scaleX(0.15f).scaleY(0.15f)
                .setInterpolator(new AccelerateInterpolator()).setStartDelay(delay).setDuration(time).withEndAction(() -> v.setAlpha(0));
    }

    private void settle(ScoreResult r) {
        hand.clearSelection();
        setBusy(false);
        if (game.screen == Game.Screen.WON) {
            sfx.chord(392, 494, 587, 784);
            won();
        } else if (game.screen == Game.Screen.LOST) {
            sfx.hit(220);
            table().laugh();
            say(Banter.LOST);
            effect(Fx.HANDS, TableView.FACE, 320);
            lost();
        } else {
            render(r.drawn);
            announce(earned);
            earned.clear();
            if (game.plays == 1) say(Banter.LAST);
        }
    }

    private void swap() {
        List<Card> cards = hand.chosen(game);
        if (busy || cards.isEmpty() || game.swaps == 0) return;
        for (Card c : cards) hand.find(c.id).animate().alpha(0).translationY(70 * dp).setStartDelay(0).setDuration(170);
        if (game.lesson == SWAP) game.lesson++;
        say(Banter.SWAP);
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
        Sheet s = new Sheet(this, t.label).view(art, (int) (72 * dp), (int) (72 * dp)).text(t.text + ".");
        if (!ok) s.text(t == ItemType.INK ? "Select 2 or 3 cards first." : t == ItemType.CALM ? "Save it for the Reaper’s round."
                : t == ItemType.MOONSTONE ? "The moon is already full, or can’t help you right now." : "One is already waiting for your next hand.", R.color.blood, 19);
        show(s.button("Keep it", false, null).button("Use it", true, ok, () -> {
            List<Integer> fresh = game.useItem(slot, cards);
            if (!fresh.isEmpty()) hand.clearSelection();
            sfx.chord(587, 740, 880);
            effect(Fx.BURST, TableView.FACE, 200);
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
            effect(Fx.SOUL, TableView.FACE, 220);
        }
        honours(s);
        int sum = 0;
        for (Game.PayLine p : game.payout()) {
            s.line(p.label, signed(p.coins));
            sum += p.coins;
        }
        s.line("Coins earned", signed(sum));
        if (finale && game.daily()) {
            dailyEnd(s);
            return;
        }
        if (finale) s.button("Title screen", false, this::leave);
        show(s.button(finale ? "Keep going, endless" : "To the night market", true, () -> {
            game.openShop();
            store.save(game);
            go(MarketActivity.class);
        }), false);
    }

    private void honours(Sheet s) {
        for (Achievement a : earned) s.text(praise(a) + ".", R.color.gold, 20);
        earned.clear();
    }

    /** Ends a won run, which clears the save. */
    private void leave() {
        if (game.screen != Game.Screen.LOST) store.finish(game);
        game.screen = Game.Screen.LOST;
        store.save(game);
        finish();
    }

    /** A day's deal stops here, won or lost, with its score. */
    private void dailyEnd(Sheet s) {
        boolean scored = game.mode == Game.Mode.DAILY;
        s.line(scored ? "Daily score" : "Practice score", number(game.souls) + " souls");
        if (scored) {
            Daily.Result r = Daily.result(game);
            s.button("Share", false, () -> {
                share(r);
                dailyEnd(new Sheet(this, "Daily deal, " + Daily.name(game.date)));
            });
        }
        show(s.button("Practise", false, () -> begin(again())).button("Title screen", true, this::leave), false);
    }

    private void lost() {
        Sheet s = new Sheet(this, "Your soul is mine")
                .text("You reached " + watchName() + " on night " + game.night + " and were " + number(game.goal - game.score) + " souls short.")
                .text((game.best > 0 ? "Best hand: " + game.bestType.label + ", " + number(game.best) + " souls. " : "") + "Best ever: " + number(store.best()) + ".", R.color.soft, 19);
        if (game.endless()) {
            Progress p = store.progress();
            s.line("Endless record", "Night " + p.endlessNight + ", " + number(p.endlessSouls) + " souls");
        }
        honours(s);
        if (game.daily()) dailyEnd(s);
        else show(s.button("Title screen", false, this::finish).button("New run", true, () -> begin(again())), false);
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
        TextView t = label(text, getColor(color), big ? 32 : 25);
        place(t, on, -on.getHeight() / 2f - 13 * dp);
        t.animate().translationYBy(-24 * dp).alpha(0).setStartDelay(250).setDuration(450).withEndAction(() -> overlay().removeView(t));
    }

    /** Loose text on top of everything. */
    private TextView label(String text, int color, int sp) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(sp);
        t.setShadowLayer(1, 2 * dp, 2 * dp, 0xFF000000);
        overlay().addView(t, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        t.measure(0, 0);
        t.layout(0, 0, t.getMeasuredWidth(), t.getMeasuredHeight());
        return t;
    }

    /** Centres loose text on a view, moved down by an offset, without leaving the screen. */
    private void place(TextView t, View on, float down) {
        float[] c = centre(on);
        t.setX(Math.max(0, Math.min(overlay().getWidth() - t.getMeasuredWidth(), c[0] - t.getMeasuredWidth() / 2f)));
        t.setY(c[1] + down - t.getMeasuredHeight() / 2f);
    }
}
