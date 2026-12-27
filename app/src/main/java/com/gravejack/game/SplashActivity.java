package com.gravejack.game;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.gravejack.game.view.IntroView;
import com.gravejack.game.view.StageView;

/** Plays the opening, or goes straight to the title if it is turned off. A tap skips it. */
public class SplashActivity extends Activity {
    static final String NO_INTRO = "no-intro";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean left;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (new Store(this).flag(NO_INTRO)) {
            leave();
            return;
        }
        IntroView v = new IntroView(this);
        v.setOnClickListener(x -> leave());
        setContentView(v);
        BaseActivity.fullScreen(getWindow());
        // Builds the graveyard meanwhile, so the title appears at once
        Context app = getApplicationContext();
        new Thread(() -> StageView.preload(app)).start();

        Sfx sfx = Sfx.get(this);
        for (int i = 0; i < IntroView.CARDS; i++) handler.postDelayed(() -> sfx.note(260), IntroView.DEAL + i * IntroView.DEAL_GAP + 150L);
        for (int i = 0; i < IntroView.CARDS - 1; i++) {
            double hz = 330 * Math.pow(1.122, i);
            handler.postDelayed(() -> sfx.note(hz), IntroView.FLIP + i * IntroView.FLIP_GAP + 110L);
        }
        handler.postDelayed(sfx::thump, IntroView.DEATH + 190);
        handler.postDelayed(sfx::thump, IntroView.DEATH + 460);
        handler.postDelayed(() -> sfx.hit(700), IntroView.CUT);
        handler.postDelayed(() -> sfx.chord(262, 311, 392), IntroView.TITLE);
        handler.postDelayed(this::leave, IntroView.END);
    }

    private void leave() {
        if (left) return;
        left = true;
        startActivity(new Intent(this, TitleActivity.class));
        finish();
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacksAndMessages(null);
        if (!left) finish(); // left the app during the intro
    }
}
