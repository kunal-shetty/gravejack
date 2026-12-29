package com.gravejack.game;

import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.gravejack.game.rules.Achievement;
import com.gravejack.game.rules.CharmType;
import com.gravejack.game.rules.Daily;
import com.gravejack.game.rules.DustType;
import com.gravejack.game.rules.ItemType;
import com.gravejack.game.rules.Progress;
import com.gravejack.game.rules.StormType;
import com.gravejack.game.view.CharmView;
import com.gravejack.game.view.LiveButton;
import com.gravejack.game.view.NightView;

/** The collection, the achievements and the last few runs. */
public class BookActivity extends BaseActivity {
    static final String[] TABS = {"Relics", "Reapers", "Dusts and items", "Achievements", "Past runs"};
    private Progress progress;
    private LinearLayout list;
    private int tab;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        progress = store.progress();
        content(R.layout.activity_book);
        ((NightView) findViewById(R.id.night)).hideMoon();
        list = findViewById(R.id.list);
        open(state == null ? 0 : state.getInt("tab"));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", tab);
    }

    private void open(int chosen) {
        tab = chosen;
        LinearLayout tabs = findViewById(R.id.tabs);
        tabs.removeAllViews();
        for (int i = 0; i <= TABS.length; i++) {
            int n = i;
            boolean back = i == TABS.length;
            LiveButton b = new LiveButton(new ContextThemeWrapper(this, R.style.Game), null, 0, i == tab ? R.style.PixelButton_Primary : R.style.PixelButton);
            b.setText(back ? getString(R.string.back) : TABS[i]);
            b.setTextSize(19);
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setSelected(i == tab);
            b.setOnClickListener(v -> {
                sfx.note(440);
                if (back) finish();
                else open(n);
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
            p.topMargin = (int) (4 * dp);
            tabs.addView(b, p);
        }
        list.removeAllViews();
        ((ScrollView) findViewById(R.id.scroll)).scrollTo(0, 0);
        if (tab == 0) things("the night market", CharmType.values());
        else if (tab == 1) reapers();
        else if (tab == 2) {
            Enum<?>[] all = new Enum<?>[DustType.values().length + ItemType.values().length];
            System.arraycopy(DustType.values(), 0, all, 0, DustType.values().length);
            System.arraycopy(ItemType.values(), 0, all, DustType.values().length, ItemType.values().length);
            things("the night market", all);
        } else if (tab == 3) achievements();
        else runs();
    }

    private boolean seen(Enum<?> e) {
        return progress.seen.contains(Progress.key(e));
    }

    private boolean won(Enum<?> e) {
        return progress.won.contains(Progress.key(e));
    }

    /** A grid of pictures. Each opens a sheet that says what it does. */
    private void things(String where, Enum<?>[] all) {
        int columns = Math.max(5, (int) ((getResources().getDisplayMetrics().widthPixels / dp - 230) / 76)), seen = 0, won = 0;
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(columns);
        for (Enum<?> e : all) {
            if (seen(e)) seen++;
            if (won(e)) won++;
            CharmView v = picture(e);
            v.setOnClickListener(x -> about(e, where));
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = p.height = (int) (68 * dp);
            p.setMargins(0, 0, (int) (6 * dp), (int) (6 * dp));
            grid.addView(v, p);
        }
        list.addView(grid);
        text(R.id.count, seen + " of " + all.length + " seen, " + won + (tab == 0 ? " held in a win" : " used in a win"));
    }

    private CharmView picture(Enum<?> e) {
        boolean seen = seen(e), won = won(e);
        CharmView v = new CharmView(this, null);
        String art = e instanceof CharmType ? "charm_" + e.name() : e instanceof ItemType ? "item_" + e.name()
                : e instanceof StormType ? reaperArt((StormType) e) : e == DustType.DYE ? "dust_dye_0" : "dust_" + e.name();
        v.show(art, seen ? name(e) + (won ? ", won with" : "") : "Not seen yet", e instanceof CharmType && ((CharmType) e).cursed(), seen, won ? "won" : null);
        return v;
    }

    private static String name(Enum<?> e) {
        return e instanceof CharmType ? ((CharmType) e).label : e instanceof ItemType ? ((ItemType) e).label
                : e instanceof StormType ? ((StormType) e).label : ((DustType) e).label;
    }

    private void about(Enum<?> e, String where) {
        boolean seen = seen(e);
        Sheet s = new Sheet(this, seen ? name(e) : "Not seen yet").view(picture(e), (int) (72 * dp), (int) (72 * dp));
        Achievement key = e instanceof CharmType ? Achievement.opening((CharmType) e) : null;
        if (seen) s.text((e instanceof CharmType ? ((CharmType) e).text : e instanceof ItemType ? ((ItemType) e).text : ((DustType) e).text) + ".")
                .text(won(e) ? "You have won a run with it." : "You have not won a run with it yet.", R.color.soft, 19);
        else if (key != null && !progress.earned.contains(key)) s.text("Locked. " + key.text + " to let it into the market.");
        else s.text("Look for it in " + where + ".");
        show(s.button("Close", true, null), true);
    }

    private void reapers() {
        int seen = 0, won = 0;
        for (StormType r : StormType.values()) {
            if (!r.named()) continue;
            boolean met = seen(r), beaten = won(r);
            if (met) seen++;
            if (beaten) won++;
            row(picture(r), met ? r.label : "Not met yet", beaten ? "Beaten" : met ? "Not beaten yet" : "", beaten ? R.color.gold : R.color.soft,
                    met ? Character.toUpperCase(r.text().charAt(0)) + r.text().substring(1) + "." : "He may take the chair from the second night on.");
        }
        text(R.id.count, seen + " of 5 met, " + won + " beaten");
    }

    private void achievements() {
        for (Achievement a : Achievement.values()) {
            boolean done = progress.earned.contains(a);
            String prize = a.reward() == null ? "" : done ? "Opened " + a.reward() : "Opens " + a.reward();
            row(null, a.label, (done ? "Done" : "Not done yet") + (prize.isEmpty() ? "" : ". " + prize), done ? R.color.gold : R.color.soft, a.text).setAlpha(done ? 1 : 0.75f);
        }
        text(R.id.count, progress.earned.size() + " of " + Achievement.values().length + " done");
    }

    private void runs() {
        for (Progress.Run r : progress.history) row(null, number(r.souls) + " souls", Daily.name(r.date) + ". " + r.kind, R.color.gold, r.end + ".\n" + r.relics);
        text(R.id.count, (progress.history.isEmpty() ? "Finish a run and it will be listed here" : "Your last " + progress.history.size() + (progress.history.size() == 1 ? " run" : " runs"))
                + (progress.endlessNight == 0 ? "" : ". Endless record: night " + progress.endlessNight + ", " + number(progress.endlessSouls) + " souls"));
    }

    private View row(CharmView art, String name, String kind, int colour, String text) {
        ViewGroup v = (ViewGroup) getLayoutInflater().inflate(R.layout.item_offer, list, false);
        v.removeView(v.findViewById(R.id.buy));
        View old = v.findViewById(R.id.art);
        v.removeView(old);
        if (art != null) {
            art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams((int) (76 * dp), (int) (76 * dp));
            p.setMarginEnd((int) (12 * dp));
            v.addView(art, 0, p);
        }
        ((TextView) v.findViewById(R.id.name)).setText(name);
        TextView k = v.findViewById(R.id.kind);
        k.setText(kind);
        k.setTextColor(getColor(colour));
        k.setVisibility(kind.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) v.findViewById(R.id.text)).setText(text);
        list.addView(v);
        return v;
    }
}
