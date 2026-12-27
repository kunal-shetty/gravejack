package com.gravejack.game;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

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
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        else v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= 30) v.post(() -> {
            WindowInsetsController bars = v.getWindowInsetsController();
            if (bars != null) bars.hide(WindowInsets.Type.systemBars());
        });
        v.setOnClickListener(x -> leave());
        setContentView(v);
        // Builds the graveyard meanwhile, so the title appears at once
        Context app = getApplicationContext();
        new Thread(() -> StageView.preload(app)).start();

        Sfx sfx = Sfx.get(this);
        handler.postDelayed(sfx::thump, IntroView.EYES + 200);
        handler.postDelayed(sfx::thump, IntroView.EYES + 480);
        double[] chuckle = {330, 294, 330, 262}; // a small, low laugh
        for (int i = 0; i < chuckle.length; i++) {
            double hz = chuckle[i];
            handler.postDelayed(() -> sfx.note(hz), IntroView.LAUGH + i * 210L);
        }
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
