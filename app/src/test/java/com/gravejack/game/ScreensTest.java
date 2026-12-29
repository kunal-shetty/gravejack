package com.gravejack.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.Card;
import com.gravejack.game.rules.Charm;
import com.gravejack.game.rules.CharmType;
import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.DeckType;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.ItemType;
import com.gravejack.game.rules.Progress;
import com.gravejack.game.rules.StormType;
import com.gravejack.game.rules.TwistType;
import com.gravejack.game.view.HandView;
import com.gravejack.game.view.ShareCard;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.time.Duration;
import java.time.LocalDate;

/** Drives the real screens and saves a picture of each one to build/shots. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w800dp-h360dp-land-xhdpi")
public class ScreensTest {
    private Store store;

    @Before
    public void setUp() {
        store = new Store(RuntimeEnvironment.getApplication());
    }

    @Test
    public void titleThenTutorialThenMarket() throws Exception {
        TitleActivity title = Robolectric.setupActivity(TitleActivity.class);
        idle(1500);
        shot(title.getWindow().getDecorView(), "1-title");
        title.findViewById(R.id.fresh).performClick();
        assertEquals(GameActivity.class.getName(), Shadows.shadowOf(title).getNextStartedActivity().getComponent().getClassName());

        GameActivity a = Robolectric.setupActivity(GameActivity.class);
        idle(1500);
        shot(a.getWindow().getDecorView(), "2-tutorial");
        press(a, R.id.coachNext);
        press(a, R.id.coachNext);
        HandView hand = a.findViewById(R.id.hand);
        for (int i = 0; i < 2; i++) hand.getChildAt(i).performClick();
        assertEquals("both kings move the lesson on", 3, a.game.lesson);
        press(a, R.id.coachNext);
        idle(300);
        shot(a.getWindow().getDecorView(), "3-kings");
        press(a, R.id.play);
        assertEquals("saved before the animation ends", 3, store.load().plays);
        idle(2650);
        shot(a.getWindow().getDecorView(), "4-flying");
        idle(700);
        shot(a.getWindow().getDecorView(), "4-scoring");
        idle(5000);
        assertEquals(64, a.game.score);
        hand.getChildAt(7).performClick();
        press(a, R.id.swap);
        idle(1500);
        press(a, R.id.coachNext);
        a.game.goal = 65;
        hand.getChildAt(0).performClick();
        press(a, R.id.play);
        idle(8000);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "5-won");
        tap(ShadowDialog.getLatestDialog(), "To the night market");

        MarketActivity m = Robolectric.setupActivity(MarketActivity.class);
        tap(ShadowDialog.getLatestDialog(), "Let’s see");
        idle(1500);
        shot(m.getWindow().getDecorView(), "6-market");
    }

    @Test
    public void reaperRoundWithFullLoadout() throws Exception {
        Game g = loaded();
        store.save(g);
        GameActivity a = Robolectric.setupActivity(GameActivity.class);
        idle(1500);
        HandView hand = a.findViewById(R.id.hand);
        for (int i = 0; i < 3; i++) hand.getChildAt(i * 2).performClick();
        idle(300);
        shot(a.getWindow().getDecorView(), "7-reaper");
        a.findViewById(R.id.deck).performClick();
        idle(700);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "19-deck");
        ShadowDialog.getLatestDialog().dismiss();
        a.findViewById(R.id.pocket0).performClick();
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "8-item");
        tap(ShadowDialog.getLatestDialog(), "Use it");
        assertEquals(1, a.game.pocket.size());
        a.game.plays = 1;
        a.game.goal = Long.MAX_VALUE / 200;
        press(a, R.id.play);
        idle(12000);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "9-lost");
        assertNull("a lost run is gone", store.load());
    }

    @Test
    public void marketSheets() throws Exception {
        store.flag("market-seen", true);
        Game g = loaded();
        g.screen = Game.Screen.WON;
        g.coins = 60;
        g.pocket.clear();
        g.openShop();
        store.save(g);
        MarketActivity m = Robolectric.setupActivity(MarketActivity.class);
        idle(1500);
        shot(m.getWindow().getDecorView(), "10-market-full");
        ((ViewGroup) m.findViewById(R.id.charms)).getChildAt(1).performClick();
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "11-relic");
        tap(ShadowDialog.getLatestDialog(), "Fuse\n8 coins");
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "12-fuse");
        tap(ShadowDialog.getLatestDialog(), null);
        assertEquals(4, m.game.charms.size());
        ShadowDialog.getLatestDialog().dismiss();
        ViewGroup stock = m.findViewById(R.id.stock);
        stock.getChildAt(stock.getChildCount() - 1).findViewById(R.id.buy).performClick();
        assertTrue(m.game.pendingDust >= 0);
        assertTrue("a paid dust survives closing the app", store.load().pendingDust >= 0);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "13-dust");
    }

    @Test
    @Config(sdk = 35, qualifiers = "w640dp-h320dp-land-xhdpi")
    public void smallPhone() throws Exception {
        Game g = loaded();
        store.save(g);
        GameActivity a = Robolectric.setupActivity(GameActivity.class);
        idle(1500);
        shot(a.getWindow().getDecorView(), "14-small");
        View swap = a.findViewById(R.id.swap);
        int[] at = new int[2];
        swap.getLocationInWindow(at);
        assertTrue("cards stay big enough to read and tap", hand(a).getChildAt(0).getHeight() >= 60 * a.dp);
        assertTrue("buttons stay on screen", at[1] + swap.getHeight() <= a.getWindow().getDecorView().getHeight());
    }

    /** The text size and display zoom of a real test phone. */
    @Test
    @Config(sdk = 35, qualifiers = "w868dp-h411dp-land-280dpi", fontScale = 1.5f)
    public void hugeText() throws Exception {
        store.save(loaded());
        GameActivity a = Robolectric.setupActivity(GameActivity.class);
        idle(1500);
        shot(a.getWindow().getDecorView(), "17-huge-text");
        TitleActivity t = Robolectric.setupActivity(TitleActivity.class);
        idle(1500);
        shot(t.getWindow().getDecorView(), "18-title-huge");
    }

    @Test
    public void introThenTitle() throws Exception {
        SplashActivity s = Robolectric.setupActivity(SplashActivity.class);
        View v = s.getWindow().getDecorView();
        long at = 20;
        for (int[] stop : new int[][]{{900, 1}, {1500, 2}, {2450, 3}, {2750, 4}, {3900, 5}}) {
            idle(stop[0] - at);
            shot(v, "splash-" + stop[1]);
            at = stop[0] + 20;
        }
        assertNull(Shadows.shadowOf(s).getNextStartedActivity());
        idle(1000);
        assertEquals(TitleActivity.class.getName(), Shadows.shadowOf(s).getNextStartedActivity().getComponent().getClassName());
        assertTrue(s.isFinishing());

        store.flag(SplashActivity.NO_INTRO, true);
        SplashActivity quiet = Robolectric.buildActivity(SplashActivity.class).create().get();
        assertTrue("the intro can be turned off", quiet.isFinishing());
    }

    @Test
    public void tiersAfterWinning() throws Exception {
        store.recordWin(1);
        store.recordWin(2);
        store.start(Game.newRun(2));
        TitleActivity t = Robolectric.setupActivity(TitleActivity.class);
        idle(1500);
        shot(t.getWindow().getDecorView(), "15-title-records");
        t.findViewById(R.id.fresh).performClick();
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "26-decks");
        tap(ShadowDialog.getLatestDialog(), DeckType.STANDARD.label + "\n" + DeckType.STANDARD.text);
        idle(700);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "16-tiers");
        assertEquals(3, store.unlocked());
    }

    @Test
    public void dailyDealThenShare() throws Exception {
        store.start(Game.newRun(9));
        TitleActivity t = Robolectric.setupActivity(TitleActivity.class);
        idle(1500);
        shot(t.getWindow().getDecorView(), "20-title-daily");
        press(t, R.id.daily);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "21-daily");
        tap(ShadowDialog.getLatestDialog(), "Play today’s deal\nYour one scored try");
        assertEquals("the normal run is still there", Game.Mode.NORMAL, store.load(Store.RUN).mode);
        String date = store.load().date;

        GameActivity a = Robolectric.setupActivity(GameActivity.class);
        idle(1500);
        assertEquals(Game.Mode.DAILY, a.game.mode);
        a.game.plays = 1;
        hand(a).getChildAt(0).performClick();
        press(a, R.id.play);
        assertEquals("scored before the animation ends", a.game.souls, store.daily(date).souls);
        idle(9000);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "22-daily-lost");
        tap(ShadowDialog.getLatestDialog(), "Share");
        Intent chooser = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
        Uri card = chooser.<Intent>getParcelableExtra(Intent.EXTRA_INTENT).getParcelableExtra(Intent.EXTRA_STREAM);
        assertEquals("content://com.gravejack.game.cards/gravejack-daily.png", card.toString());
        CardProvider provider = Robolectric.setupContentProvider(CardProvider.class, "com.gravejack.game.cards");
        try (ParcelFileDescriptor file = provider.openFile(card, "r")) {
            assertTrue(file.getStatSize() > 1000);
        }
        assertThrows(FileNotFoundException.class, () -> provider.openFile(card, "w"));
        assertThrows(FileNotFoundException.class, () -> provider.openFile(Uri.parse("content://com.gravejack.game.cards/../shared_prefs/gravejack.xml"), "r"));

        t = Robolectric.setupActivity(TitleActivity.class);
        press(t, R.id.daily);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "23-daily-done");
        assertNull("one scored try a day", find((ViewGroup) ShadowDialog.getLatestDialog().getWindow().getDecorView(), "Play today’s deal\nYour one scored try"));
        long scored = store.daily(date).souls;
        tap(ShadowDialog.getLatestDialog(), "Practise\nDoesn’t count");
        Game practice = store.load();
        practice.souls = 999999;
        store.finish(practice);
        assertEquals("practice never changes the score", scored, store.daily(date).souls);
    }

    /** A scored run from an earlier day keeps its own date, and starting today's settles it. */
    @Test
    public void dailyBelongsToItsStartDate() {
        LocalDate before = LocalDate.now().minusDays(1);
        Game old = Daily.start(before, true);
        store.start(old);
        old.souls = 321;
        store.save(old);
        TitleActivity t = Robolectric.setupActivity(TitleActivity.class);
        press(t, R.id.daily);
        tap(ShadowDialog.getLatestDialog(), "Play today’s deal\nEnds the other run");
        assertEquals(321, store.daily(before.toString()).souls);
        assertNull(store.daily(LocalDate.now().toString()));
        assertEquals(LocalDate.now().toString(), store.load().date);
    }

    /** Each named Reaper warns the player in the market, then sits down in his own robe. */
    @Test
    public void namedReapers() throws Exception {
        store.flag("market-seen", true);
        for (StormType named : StormType.values()) {
            if (!named.named()) continue;
            Game g = loaded();
            g.storms.clear();
            g.storms.add(named);
            g.storms.add(StormType.HAIL);
            g.screen = Game.Screen.SHOP;
            store.save(g);
            MarketActivity m = Robolectric.setupActivity(MarketActivity.class);
            press(m, R.id.start);
            idle(700);
            shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "27-warning-" + named.name().toLowerCase());
            tap(ShadowDialog.getLatestDialog(), "Sit down");
            GameActivity a = Robolectric.setupActivity(GameActivity.class);
            idle(1500);
            assertEquals(named.label, ((TextView) a.findViewById(R.id.title)).getText().toString());
            hand(a).getChildAt(0).performClick();
            idle(300);
            assertEquals("only the Judge refuses one card", named != StormType.JUDGE, a.findViewById(R.id.play).isEnabled());
            assertEquals("only the Quiet One hides the goal", named == StormType.QUIET, a.findViewById(R.id.table).getContentDescription().toString().contains("owed: ?"));
            shot(a.getWindow().getDecorView(), "28-" + named.name().toLowerCase());
        }
    }

    /** Every page of the collection, on a phone that has seen some of it and one that has seen nothing. */
    @Test
    public void collection() throws Exception {
        pages("29-book-new");
        fillBook();
        pages("30-book");
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land-xhdpi")
    public void smallPhoneBookAndTitle() throws Exception {
        fillBook();
        store.recordWin(1);
        store.start(Game.newRun(2));
        TitleActivity t = Robolectric.setupActivity(TitleActivity.class);
        idle(1500);
        shot(t.getWindow().getDecorView(), "31-title-small");
        press(t, R.id.fresh);
        idle(700);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "31-decks-small");
        pages("31-book-small");
    }

    private void pages(String name) throws Exception {
        BookActivity b = Robolectric.setupActivity(BookActivity.class);
        for (int i = 0; i < BookActivity.TABS.length; i++) {
            find((ViewGroup) b.getWindow().getDecorView(), BookActivity.TABS[i]).performClick();
            idle(1500);
            shot(b.getWindow().getDecorView(), name + "-" + i);
        }
        find((ViewGroup) b.getWindow().getDecorView(), "Back").performClick();
        assertTrue(b.isFinishing());
    }

    /** Plays through the store the way the screens do. */
    private void fillBook() {
        for (int seed = 0; seed < 6; seed++) {
            Game g = loaded();
            g.usedItems.add(ItemType.CALM);
            if (seed == 0) g.night = Game.NIGHTS;
            if (seed == 1) g.mode = Game.Mode.ENDLESS;
            g.storms.clear();
            g.storms.add(StormType.values()[StormType.COLLECTOR.ordinal() + seed % 3]);
            store.start(g);
            store.look(g);
            g.goal = seed < 2 ? 0 : Long.MAX_VALUE / 200;
            g.plays = 1;
            store.played(g, g.play(new java.util.ArrayList<>(g.hand.subList(0, 3))));
            g.openShop();
            store.look(g);
        }
    }

    /** Locked decks say how to open them, and an endless run shows its twist and its record. */
    @Test
    public void endlessAfterFirstWin() throws Exception {
        store.start(Game.newRun(2));
        TitleActivity t = Robolectric.setupActivity(TitleActivity.class);
        press(t, R.id.fresh);
        String locked = DeckType.PAUPER.label + "\nLocked. Win a run to open it";
        assertTrue("not before a win", !find((ViewGroup) ShadowDialog.getLatestDialog().getWindow().getDecorView(), locked).isEnabled());
        idle(700);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "32-decks-locked");

        store.recordWin(1);
        t = Robolectric.setupActivity(TitleActivity.class);
        press(t, R.id.fresh);
        tap(ShadowDialog.getLatestDialog(), DeckType.PAUPER.label + "\n" + DeckType.PAUPER.text);
        tap(ShadowDialog.getLatestDialog(), "Endless\nTier 1 with no last night. How far can you get?");
        tap(ShadowDialog.getLatestDialog(), "Start over");
        Game g = store.load();
        assertEquals(Game.Mode.ENDLESS, g.mode);
        assertTrue("relics still to earn stay out", g.locked.contains(CharmType.URN));

        store.flag("market-seen", true);
        g.night = 5;
        g.watch = Game.STORM;
        g.goal = 0;
        g.play(new java.util.ArrayList<>(g.hand.subList(0, 3)));
        g.openShop();
        assertEquals(6, g.night);
        store.save(g);
        MarketActivity m = Robolectric.setupActivity(MarketActivity.class);
        idle(700);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "33-twist");
        tap(ShadowDialog.getLatestDialog(), "So be it");
        idle(5000);
        shot(m.getWindow().getDecorView(), "34-endless-market");
        press(m, R.id.start);

        GameActivity a = Robolectric.setupActivity(GameActivity.class);
        a.game.twist = TwistType.MOON;
        a.game.plays = 2;
        idle(1500);
        a.game.night = 8; // reached night 8
        hand(a).getChildAt(0).performClick();
        press(a, R.id.play);
        ViewGroup over = a.findViewById(R.id.overlay);
        for (int i = 0; i < 60 && !says(over, "Achievement: " + Achievement.NIGHTS.label); i++) idle(100);
        assertTrue("the banner shows", says(over, "Achievement: " + Achievement.NIGHTS.label));
        idle(300);
        shot(a.getWindow().getDecorView(), "35-achievement");
        assertTrue(store.progress().earned.contains(Achievement.NIGHTS));
        idle(6000);
        hand(a).getChildAt(0).performClick();
        a.game.goal = Long.MAX_VALUE / 200;
        press(a, R.id.play);
        idle(12000);
        shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "36-endless-lost");
        Progress p = store.progress();
        assertEquals(8, p.endlessNight);
        assertEquals("the run it replaced, then this one", 2, p.history.size());
        assertTrue(p.history.get(0).kind, p.history.get(0).kind.startsWith("Endless, "));
        assertTrue(p.history.get(1).end, p.history.get(1).end.startsWith("Gave up"));
    }

    @Test
    public void shareCards() throws Exception {
        android.content.Context c = RuntimeEnvironment.getApplication();
        save(ShareCard.draw(c, new Daily.Result("2026-12-28", 48215, 12930, HandType.FULL, 3)), "24-card");
        save(ShareCard.draw(c, new Daily.Result("2027-09-30", 123456789012L, 98765432109L, HandType.SFLUSH, 5)), "25-card-won");
    }

    private static HandView hand(Activity a) {
        return a.findViewById(R.id.hand);
    }

    private static Game loaded() {
        Game g = Game.newRun(4);
        g.night = 3;
        g.watch = Game.STORM;
        g.storms.clear();
        g.storms.add(StormType.FOG);
        g.storms.add(StormType.THIEF);
        g.coins = 14;
        for (CharmType t : new CharmType[]{CharmType.STONE, CharmType.CROWN, CharmType.CANDLE, CharmType.YARN, CharmType.XBELL}) g.charms.add(new Charm(t));
        g.charms.get(0).fused = new Charm(CharmType.LEAF);
        g.charms.get(2).growth = 7;
        g.charms.get(3).growth = 45;
        g.pocket.add(ItemType.SPARK);
        g.pocket.add(ItemType.CALM);
        g.deck.get(3).coat = Card.Coat.WAXED;
        for (Card c : g.deck) c.coat = c.rank % 4 == 0 ? Card.Coat.PRISM : c.rank % 5 == 0 ? Card.Coat.FLARING : c.coat;
        g.startRound();
        return g;
    }

    private static void press(Activity a, int id) {
        View v = a.findViewById(id);
        assertTrue("button is enabled", v.isEnabled() && v.getVisibility() == View.VISIBLE);
        v.performClick();
    }

    /** Taps the sheet button with this label, or the first one. */
    private static void tap(Dialog d, String label) {
        Button b = find((ViewGroup) d.getWindow().getDecorView(), label);
        assertNotNull(label, b);
        b.performClick();
    }

    private static boolean says(ViewGroup g, String text) {
        for (int i = 0; i < g.getChildCount(); i++)
            if (g.getChildAt(i) instanceof TextView && ((TextView) g.getChildAt(i)).getText().toString().equals(text)) return true;
        return false;
    }

    private static Button find(ViewGroup g, String label) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v instanceof Button && (label == null || ((Button) v).getText().toString().equals(label))) return (Button) v;
            Button b = v instanceof ViewGroup ? find((ViewGroup) v, label) : null;
            if (b != null) return b;
        }
        return null;
    }

    static void idle(long ms) {
        ShadowLooper.idleMainLooper(ms, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    static void shot(View v, String name) throws Exception {
        idle(20);
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        save(b, name);
    }

    private static void save(Bitmap b, String name) throws Exception {
        File dir = new File(System.getProperty("shots"));
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
