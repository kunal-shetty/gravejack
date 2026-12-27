package com.gravejack.game;

import android.os.Bundle;
import android.view.View;

import com.gravejack.game.rules.Game;
import com.gravejack.game.view.LiveTextView;

import java.io.IOException;
import java.io.InputStream;
import java.util.Random;
import java.util.Scanner;

public class TitleActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        content(R.layout.activity_title);
        ((LiveTextView) findViewById(R.id.title)).setTrails();
        findViewById(R.id.resume).setOnClickListener(v -> go(game.screen == Game.Screen.SHOP ? MarketActivity.class : GameActivity.class));
        findViewById(R.id.fresh).setOnClickListener(v -> {
            if (store.runs() == 0) replacing(() -> begin(Game.newLesson(new Random())));
            else if (store.unlocked() > 1) tiers();
            else replacing(() -> begin(Game.newRun(new Random())));
        });
        findViewById(R.id.learn).setOnClickListener(v -> replacing(() -> begin(Game.newLesson(new Random()))));
        findViewById(R.id.credits).setOnClickListener(v -> credits());
    }

    @Override
    protected void onResume() {
        super.onResume();
        game = store.load();
        findViewById(R.id.resume).setVisibility(game == null ? View.GONE : View.VISIBLE);
        findViewById(R.id.fresh).setBackgroundResource(game == null ? R.drawable.button_primary : R.drawable.button);
        text(R.id.records, store.runs() == 0 ? "" : "Runs won: " + store.wins() + " of " + store.runs()
                + (store.best() > 0 ? "\nBest hand: " + number(store.best()) + " souls" : ""));
    }

    /** Asks first if a saved run would be lost. */
    private void replacing(Runnable start) {
        if (game == null) start.run();
        else show(new Sheet(this, "Start over?").text("Your saved run will be lost.")
                .button("Cancel", false, null).button("Start over", true, start), true);
    }

    private void tiers() {
        Sheet s = new Sheet(this, "Choose a bargain").text("Each tier keeps the rules of the tiers above it. Win to unlock the next.", R.color.soft, 18);
        for (int t = 1; t <= Game.TIERS.length; t++) {
            int tier = t;
            boolean on = t <= store.unlocked();
            if (t % 2 == 1) s.row();
            s.button(twoLines("Tier " + t, on ? Game.TIERS[t - 1] : "Locked"), t == store.unlocked(), on,
                    () -> replacing(() -> begin(Game.newRun(new Random(), tier))));
        }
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
