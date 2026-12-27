package com.gravejack.game;

import static com.gravejack.game.ScreensTest.idle;
import static com.gravejack.game.ScreensTest.shot;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import com.gravejack.game.rules.Game;
import com.gravejack.game.view.DissolveView;
import com.gravejack.game.view.NightView;
import com.gravejack.game.view.SoulMeter;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowChoreographer;
import java.time.Duration;
import java.util.Random;

/** Checks and pictures the animations partway through. Kept apart so it runs beside the other screen tests. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w800dp-h360dp-land-xhdpi")
public class MotionTest {
    /** Frames from the moving parts: the dissolve, the sharpening title, each moon phase and the meter. */
    @Test
    public void motion() throws Exception {
        ShadowChoreographer.setPaused(true); // otherwise animations finish before the first picture
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
        Game g = Game.newRun(new Random(3));
        new Store(RuntimeEnvironment.getApplication()).save(g);
        GameActivity a = Robolectric.buildActivity(GameActivity.class).create().start().postCreate(null).resume().visible().get();
        ViewGroup root = a.findViewById(android.R.id.content);
        assertTrue("the new screen starts covered", root.getChildAt(root.getChildCount() - 1) instanceof DissolveView);
        for (int i = 0; i < 6; i++) {
            shot(a.getWindow().getDecorView(), "motion-dissolve-" + i);
            idle(80);
        }
        idle(1500);
        assertEquals("the cover removes itself", 1, root.getChildCount());
        NightView night = a.findViewById(R.id.night);
        SoulMeter meter = a.findViewById(R.id.progress);
        for (int phase = 0; phase < 4; phase++) {
            night.setMoon(phase);
            meter.setPaid(0.1f + phase * 0.3f);
            for (int i = 0; i < 60; i++) {
                idle(30);
                night.draw(new Canvas(Bitmap.createBitmap(night.getWidth(), night.getHeight(), Bitmap.Config.ARGB_8888)));
                if (phase < 3) meter.draw(new Canvas(Bitmap.createBitmap(meter.getWidth(), meter.getHeight(), Bitmap.Config.ARGB_8888)));
            }
            shot(a.getWindow().getDecorView(), "motion-moon-" + phase);
        }
    }

    /** Played cards, bones and curse fly into the paid stone, and only then does the score rise. */
    @Test
    public void cardsFlyToThePaidStone() throws Exception {
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
        new Store(RuntimeEnvironment.getApplication()).save(Game.newRun(new Random(3)));
        GameActivity a = Robolectric.buildActivity(GameActivity.class).create().start().postCreate(null).resume().visible().get();
        idle(1500);
        ViewGroup hand = a.findViewById(R.id.hand);
        for (int i = 1; i < 3; i++) hand.getChildAt(i).performClick(); // two jacks
        idle(400);
        shot(a.getWindow().getDecorView(), "motion-fly-0");
        View card = hand.getChildAt(1);
        a.findViewById(R.id.play).performClick();
        int waited = 0;
        while (card.getScaleX() > 0.6f && waited++ < 200) idle(20);
        assertTrue("the card sets off", card.getScaleX() <= 0.6f);
        assertEquals("nothing is paid while cards are in the air", "0", paid(a));
        shot(a.getWindow().getDecorView(), "motion-fly-1");
        idle(420);
        shot(a.getWindow().getDecorView(), "motion-fly-2");
        idle(600);
        assertEquals(String.valueOf(a.game.score), paid(a));
        shot(a.getWindow().getDecorView(), "motion-fly-3");
    }

    private static String paid(GameActivity a) {
        String s = a.findViewById(R.id.table).getContentDescription().toString();
        return s.replaceAll(".*Souls paid: ([0-9,]+)\\..*", "$1");
    }
}
