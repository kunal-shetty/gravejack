package com.gravejack.game;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.Charm;
import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.DeckType;
import com.gravejack.game.rules.Game;
import com.gravejack.game.rules.HandType;
import com.gravejack.game.rules.StormType;
import com.gravejack.game.view.CharmView;
import com.gravejack.game.view.DissolveView;
import com.gravejack.game.view.Fx;
import com.gravejack.game.view.LiveTextView;
import com.gravejack.game.view.Pixels;
import com.gravejack.game.view.ShareCard;
import com.gravejack.game.view.SpriteView;
import com.gravejack.game.view.TableView;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Shared pieces of the screens: edge-to-edge layout, header, relic row, menus and saving. */
abstract class BaseActivity extends Activity {
    private static final float MAX_FONT_SCALE = 1.15f;
    Store store;
    Sfx sfx;
    Game game;
    float dp;
    private Dialog open;

    /** The round has to fit on one screen, so very large system text is capped here. */
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        if (base.getResources().getConfiguration().fontScale <= MAX_FONT_SCALE) return;
        Configuration c = new Configuration();
        c.fontScale = MAX_FONT_SCALE;
        applyOverrideConfiguration(c);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        sfx = Sfx.get(this);
        dp = getResources().getDisplayMetrics().density;
    }

    /** Sets the layout and keeps its content clear of system bars and cutouts. */
    void content(int layout) {
        setContentView(layout);
        addContentView(new DissolveView(this), new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        LiveTextView heading = findViewById(R.id.title);
        heading.setResolves(400); // when the dissolve has cleared the top
        View content = findViewById(R.id.content);
        fullScreen(getWindow());
        int side = (int) (12 * dp), edge = (int) (8 * dp);
        content.setPadding(side, edge, side, edge);
        content.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(side + i.left, edge + i.top, side + i.right, edge + i.bottom);
            } else {
                v.setPadding(side + in.getSystemWindowInsetLeft(), edge + in.getSystemWindowInsetTop(), side + in.getSystemWindowInsetRight(), edge + in.getSystemWindowInsetBottom());
            }
            return in;
        });
    }

    /** Hides the system bars, which a sideways phone has no room for, and uses the space beside the camera. */
    static void fullScreen(Window w) {
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams p = w.getAttributes();
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(p);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController bars = w.getDecorView().getWindowInsetsController();
            if (bars == null) return;
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            bars.hide(WindowInsets.Type.systemBars());
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) fullScreen(getWindow());
    }

    @Override
    protected void onDestroy() {
        close();
        super.onDestroy();
    }

    void close() {
        if (open != null) open.dismiss();
        open = null;
    }

    void show(Sheet s, boolean cancelable) {
        close();
        open = s.show(cancelable);
    }

    boolean sheetOpen() {
        return open != null && open.isShowing();
    }

    void go(Class<?> screen) {
        startActivity(new Intent(this, screen));
        if (!(this instanceof TitleActivity)) finish();
    }

    void begin(Game g) {
        store.start(g);
        go(GameActivity.class);
    }

    void header(String title, String subtitle) {
        text(R.id.title, title);
        text(R.id.subtitle, subtitle);
        TextView coins = findViewById(R.id.coins);
        coins.setText(String.valueOf(game.coins));
        coins.setContentDescription(game.coins + " coins");
        findViewById(R.id.help).setOnClickListener(v -> help());
        findViewById(R.id.menu).setOnClickListener(v -> menu());
    }

    void spinCoin() {
        ((SpriteView) findViewById(R.id.coin)).play(Fx.COIN, true, null);
    }

    void text(int id, CharSequence s) {
        ((TextView) findViewById(id)).setText(s);
    }

    /** Fills the relic row, or grid three wide, and calls back with the tapped slot. */
    void charmRow(java.util.function.IntConsumer onTap) {
        ViewGroup row = findViewById(R.id.charms);
        int gap = (int) (6 * dp), cell = (getResources().getDimensionPixelSize(R.dimen.side) - 2 * gap) / 3;
        row.removeAllViews();
        for (int i = 0; i < Math.max(game.charmSlots(), game.charms.size()); i++) {
            CharmView v = new CharmView(this, null);
            if (row instanceof GridLayout) {
                GridLayout.LayoutParams p = new GridLayout.LayoutParams();
                p.width = p.height = cell;
                p.setMargins(0, 0, i % 3 < 2 ? gap : 0, gap);
                row.addView(v, p);
            } else {
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
                if (i > 0) p.setMarginStart(gap);
                row.addView(v, p);
            }
            if (i >= game.charms.size()) {
                v.clear("Empty relic slot");
                continue;
            }
            Charm c = game.charms.get(i);
            v.show(c);
            int slot = i;
            v.setOnClickListener(x -> onTap.accept(slot));
        }
    }

    /** Where the middle of a view sits inside the overlay. */
    float[] centre(View v) {
        int[] a = new int[2], b = new int[2];
        v.getLocationInWindow(a);
        overlay().getLocationInWindow(b);
        return new float[]{a[0] - b[0] + v.getWidth() / 2f, a[1] - b[1] + v.getHeight() / 2f};
    }

    FrameLayout overlay() {
        return findViewById(R.id.overlay);
    }

    void effect(Fx fx, View on, int widthDp) {
        float[] c = centre(on);
        fx.playAt(overlay(), c[0], c[1], (int) (widthDp * dp));
    }

    /** Plays an effect at a spot on the table. */
    void effect(Fx fx, int[] spot, int widthDp) {
        float[] c = centre(spot);
        fx.playAt(overlay(), c[0], c[1], (int) (widthDp * dp));
    }

    /** Where a spot on the table sits inside the overlay. */
    float[] centre(int[] spot) {
        TableView table = findViewById(R.id.table);
        float[] c = centre(table), s = table.spot(spot);
        return new float[]{c[0] - table.getWidth() / 2f + s[0], c[1] - table.getHeight() / 2f + s[1]};
    }

    static void enable(View v, boolean on) {
        v.setEnabled(on);
        v.setAlpha(on ? 1 : 0.45f);
    }

    /** A button label with a smaller second line. */
    static CharSequence twoLines(String top, String bottom) {
        SpannableString s = new SpannableString(top + "\n" + bottom);
        s.setSpan(new RelativeSizeSpan(0.76f), top.length(), s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(0xFFCFC5E6), top.length(), s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    static String number(double n) {
        if (n >= 1e7) return String.format(Locale.US, "%.2e", n).replace("e+0", "e").replace("e+", "e");
        return n == Math.rint(n) ? String.format(Locale.US, "%,d", (long) n) : String.format(Locale.US, "%,.1f", n);
    }

    static String signed(int n) {
        return n < 0 ? "−" + -n : "+" + n;
    }

    String nightName() {
        return "Night " + game.night + (game.endless() ? ", endless" : " of " + Game.NIGHTS) + (game.tier > 1 ? " · Tier " + game.tier : "")
                + (game.mode == Game.Mode.DAILY ? " · Daily" : game.mode == Game.Mode.PRACTICE ? " · Practice" : "");
    }

    /** The name of the round being played, or coming up in the market. */
    String watchName() {
        return game.watch == Game.STORM && game.reaper() != null ? game.reaper().label : Game.WATCHES[game.watch];
    }

    static String reaperArt(StormType named) {
        return named == null ? "reaper" : "reaper_" + named.name();
    }

    /** Pixel art kept sharp at any size. */
    ImageView picture(String art) {
        ImageView v = new ImageView(this);
        BitmapDrawable d = new BitmapDrawable(getResources(), Pixels.named(this, art));
        d.setFilterBitmap(false);
        v.setImageDrawable(d);
        return v;
    }

    String reaperRules() {
        StringBuilder s = new StringBuilder();
        for (StormType t : game.rules()) s.append(s.length() == 0 ? "" : "\n").append(t.label).append(": ").append(t.describe(game));
        return s.toString();
    }

    Sheet charmSheet(int slot) {
        Charm c = game.charms.get(slot);
        CharmView art = new CharmView(this, null);
        art.show(c);
        Sheet s = new Sheet(this, c.label()).view(art, (int) (72 * dp), (int) (72 * dp));
        for (Charm p : c.parts())
            s.text(p.type.text + "." + (p.type.growthUnit() == null ? "" : " Now at +" + p.growth + " " + p.type.growthUnit() + "."));
        if (c.cursed()) s.text("Cursed. It can’t be sold.", R.color.blood, 19);
        if (c.asleep) s.text("Asleep for this play because of a Reaper’s rule.", R.color.soft, 19);
        return s;
    }

    /** Shows new achievements at the top of the screen for a few seconds. */
    void announce(List<Achievement> earned) {
        if (earned.isEmpty()) return;
        StringBuilder s = new StringBuilder();
        for (Achievement a : earned) s.append(s.length() == 0 ? "" : "\n").append(praise(a));
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(19);
        t.setTextColor(getColor(R.color.gold));
        t.setGravity(Gravity.CENTER);
        t.setBackgroundResource(R.drawable.panel);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        p.topMargin = (int) (56 * dp); // below the speech bubble
        overlay().addView(t, p);
        t.setTranslationY(-90 * dp);
        t.animate().translationY(0).setDuration(260);
        t.postDelayed(() -> t.animate().alpha(0).setDuration(400).withEndAction(() -> overlay().removeView(t)), 3500);
        overlay().announceForAccessibility(s);
        sfx.chord(523, 659, 988);
    }

    static String praise(Achievement a) {
        return "Achievement: " + a.label + (a.reward() == null ? "" : ". Opens " + a.reward());
    }

    /** A new run without the relics the player still has to earn. */
    Game deal(int tier, DeckType deck, Game.Mode mode) {
        Game g = Game.newRun(Store.freshSeed(), tier, deck, store.progress().locked());
        g.mode = mode;
        return g;
    }

    Game lesson() {
        Game g = Game.newLesson(Store.freshSeed());
        g.locked.addAll(store.progress().locked());
        return g;
    }

    /** Another run of the same kind. A day's deal can only be tried again as practice. */
    Game again() {
        return game.daily() ? Daily.start(LocalDate.parse(game.date), false) : deal(game.tier, game.deckType, game.mode);
    }

    /** Offers a picture of a daily result to other apps. */
    void share(Daily.Result r) {
        try {
            Uri card = CardProvider.save(this, ShareCard.draw(this, r));
            Intent send = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, card)
                    .putExtra(Intent.EXTRA_TEXT, "Gravejack daily, " + Daily.name(r.date) + ": " + number(r.souls) + " souls")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri(null, card)); // gives the share sheet its preview
            startActivity(Intent.createChooser(send, "Share your daily"));
        } catch (IOException e) {
            show(new Sheet(this, "Couldn’t make the card").text("Your phone may be out of space.").button("Close", true, null), true);
        }
    }

    void help() {
        Sheet s = new Sheet(this, "How to play")
                .text("Play poker hands of 1 to 5 cards. Each hand earns souls: bones × curse. Pay what you owe before you run out of plays.")
                .text("Swap throws away chosen cards and draws new ones. Relics add power to every hand and work from left to right.")
                .text("The moon moves one step after every play and every swap. A waxing moon gives +20 bones, a full moon ×1.5 curse and a waning moon +2 coins.")
                .text("Pocket items are used once, during a round. Fusing puts two relics in one slot, once per market. Cursed relics are strong, have a cost and can’t be sold.")
                .text("The Reaper plays the third round of each night, with rules of his own. From the second night on, one of his five brothers may take the chair. Survive " + Game.NIGHTS + " nights to win.")
                .text("An endless run has no last night. Every third night brings a twist that lasts until the next one.")
                .text("Hands", R.color.gold, 24);
        for (HandType h : HandType.values()) {
            int l = game == null ? 1 : game.level(h);
            s.line(h.label + "  lv " + l, h.bonesAt(l) + " × " + h.curseAt(l));
        }
        s.text("Number cards are worth their number, J, Q and K are 10 and an ace is 11. Only cards that form the hand score.", R.color.soft, 17);
        show(s.button("Got it", true, null), true);
    }

    void menu() {
        show(new Sheet(this, "Menu")
                .button(twoLines("Scoring speed", store.flag("fast") ? "Fast" : "Normal"), false, () -> {
                    store.flag("fast", !store.flag("fast"));
                    menu();
                })
                .button(twoLines("Sound", sfx.muted ? "Off" : "On"), false, () -> {
                    sfx.muted = !sfx.muted;
                    store.flag("muted", sfx.muted);
                    menu();
                })
                .row()
                .button(twoLines("Intro", store.flag(SplashActivity.NO_INTRO) ? "Off" : "On"), false, () -> {
                    store.flag(SplashActivity.NO_INTRO, !store.flag(SplashActivity.NO_INTRO));
                    menu();
                })
                .row()
                .button("Restart run", false, () -> show(new Sheet(this, "Restart this run?")
                        .text(game.mode == Game.Mode.DAILY ? "This ends your scored attempt at " + number(game.souls) + " souls. You can play the same deal again as practice."
                                : "Your current run will be lost.")
                        .button("Keep playing", false, null).button("Restart", true, () -> begin(again())), true))
                .button("Title screen", false, this::finish)
                .row().button("Back to the game", true, null), true);
    }
}
