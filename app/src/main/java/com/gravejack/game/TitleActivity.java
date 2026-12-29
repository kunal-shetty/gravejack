package com.gravejack.game;

import android.os.Bundle;
import android.view.View;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.DeckType;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.Progress;
import com.gravejack.game.view.LiveTextView;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Scanner;

public class TitleActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        content(R.layout.activity_title);
        ((LiveTextView) findViewById(R.id.title)).setTrails();
        findViewById(R.id.resume).setOnClickListener(v -> resume(game));
        findViewById(R.id.fresh).setOnClickListener(v -> {
            if (store.runs() == 0) replacing(() -> begin(lesson()));
            else decks();
        });
        findViewById(R.id.learn).setOnClickListener(v -> replacing(() -> begin(lesson())));
        findViewById(R.id.daily).setOnClickListener(v -> daily());
        findViewById(R.id.book).setOnClickListener(v -> go(BookActivity.class));
        findViewById(R.id.credits).setOnClickListener(v -> credits());
    }

    @Override
    protected void onResume() {
        super.onResume();
        game = store.load(Store.RUN);
        findViewById(R.id.resume).setVisibility(game == null ? View.GONE : View.VISIBLE);
        findViewById(R.id.fresh).setBackgroundResource(game == null ? R.drawable.button_primary : R.drawable.button);
        text(R.id.records, store.runs() == 0 ? "" : "Runs won: " + store.wins() + " of " + store.runs()
                + (store.best() > 0 ? "\nBest hand: " + number(store.best()) + " souls" : ""));
    }

    private void resume(Game g) {
        store.open(g);
        go(g.screen == Game.Screen.SHOP ? MarketActivity.class : GameActivity.class);
    }

    /** Today's deal: one scored attempt, then as much practice as you like. */
    private void daily() {
        LocalDate today = LocalDate.now();
        Game open = store.load(Store.DAILY);
        Daily.Result done = store.daily(today.toString());
        boolean scoring = open != null && open.mode == Game.Mode.DAILY && !open.won();
        Sheet s = new Sheet(this, "Daily deal, " + Daily.name(today.toString()));
        if (done == null && !(scoring && open.date.equals(today.toString())))
            s.text("Everyone gets the same cards, market and Reapers today. Your first try is the one that counts. After that you can practise the same deal.");
        if (done != null) {
            s.line("Your score", number(done.souls) + " souls").line("Best hand", done.best == 0 ? "None" : done.bestType.label + ", " + number(done.best))
                    .line("Nights survived", done.nights + " of " + Game.NIGHTS);
        }
        if (scoring) s.text("Your scored run for " + Daily.name(open.date) + " isn’t finished. It is on night " + open.night + " with " + number(open.souls) + " souls.", R.color.gold, 19);
        if (open != null) s.button(twoLines("Continue", scoring ? "Scored run" : "Practice"), true, () -> resume(open));
        if (done != null) {
            s.button(twoLines("Practise", "Doesn’t count"), open == null, () -> begin(Daily.start(today, false)));
            s.button("Share", false, () -> share(done));
        } else if (!scoring || !open.date.equals(today.toString())) {
            // Leaving yesterday's scored run settles it at its present score
            s.button(twoLines("Play today’s deal", scoring ? "Ends the other run" : "Your one scored try"), open == null, () -> begin(Daily.start(today, true)));
        }
        show(s.row().button("Close", false, null), true);
    }

    /** Asks first if a saved run would be lost. */
    private void replacing(Runnable start) {
        if (game == null) start.run();
        else show(new Sheet(this, "Start over?").text("Your saved run will be lost.")
                .button("Cancel", false, null).button("Start over", true, start), true);
    }

    private void decks() {
        Sheet s = new Sheet(this, "Choose a deck");
        Progress progress = store.progress();
        for (DeckType d : DeckType.values()) {
            if (d.ordinal() % 2 == 0) s.row();
            boolean on = progress.open(d);
            s.button(twoLines(d.label, on ? d.text : "Locked. " + Achievement.opening(d).text + " to open it"), d == DeckType.STANDARD, on, () -> {
                if (progress.earned.contains(Achievement.FREE)) tiers(d);
                else replacing(() -> begin(deal(1, d, Game.Mode.NORMAL)));
            });
        }
        show(s, true);
    }

    private void tiers(DeckType deck) {
        Sheet s = new Sheet(this, "Choose a bargain").text("Each tier keeps the rules of the tiers above it. Win to unlock the next.", R.color.soft, 18);
        for (int t = 1; t <= Game.TIERS.length; t++) {
            int tier = t;
            boolean on = t <= store.unlocked();
            if (t % 2 == 1) s.row();
            s.button(twoLines("Tier " + t, on ? Game.TIERS[t - 1] : "Locked"), t == store.unlocked(), on,
                    () -> replacing(() -> begin(deal(tier, deck, Game.Mode.NORMAL))));
        }
        int night = store.progress().endlessNight;
        s.row().button(twoLines("Endless", "Tier 1 with no last night. " + (night == 0 ? "How far can you get?" : "Your record is night " + night)), false,
                () -> replacing(() -> begin(deal(1, deck, Game.Mode.ENDLESS))));
        show(s, true);
    }

    private void credits() {
        String text;
        try (InputStream in = getAssets().open("licenses.txt"); Scanner scan = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
            text = scan.hasNext() ? scan.next() : "";
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        show(new Sheet(this, "Credits").text(text, R.color.soft, 15).button("Close", true, null), true);
    }
}
