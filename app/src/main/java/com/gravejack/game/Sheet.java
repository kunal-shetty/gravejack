package com.gravejack.game;

import android.app.Activity;
import android.app.Dialog;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gravejack.game.view.LiveButton;
import com.gravejack.game.view.LiveTextView;

/** A pop-up panel built up line by line. Every button closes it before acting. */
final class Sheet {
    private final Activity activity;
    private final Dialog dialog;
    private final LinearLayout body;
    private final int dp;
    private LinearLayout row;

    Sheet(Activity activity, CharSequence title) {
        this.activity = activity;
        dp = Math.round(activity.getResources().getDisplayMetrics().density);
        dialog = new Dialog(activity, R.style.SheetDialog);
        dialog.setContentView(R.layout.sheet);
        body = dialog.findViewById(R.id.body);
        LiveTextView heading = dialog.findViewById(R.id.sheetTitle);
        heading.setText(title);
        heading.setResolves(80);
    }

    Sheet text(CharSequence s) { return text(s, R.color.text, 19); }

    Sheet text(CharSequence s, int color, int sp) {
        TextView t = new TextView(activity);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(activity.getColor(color));
        return view(t, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** A line with a label on the left and a value on the right. */
    Sheet line(String left, String right) {
        LinearLayout l = new LinearLayout(activity);
        for (String s : new String[]{left, right}) {
            TextView t = new TextView(activity);
            t.setText(s);
            t.setTextSize(20);
            t.setTextColor(activity.getColor(s == right ? R.color.gold : R.color.text));
            l.addView(t, new LinearLayout.LayoutParams(s == right ? ViewGroup.LayoutParams.WRAP_CONTENT : 0, ViewGroup.LayoutParams.WRAP_CONTENT, s == right ? 0 : 1));
        }
        return view(l, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    Sheet view(View v, int w, int h) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.bottomMargin = 8 * dp;
        p.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(v, p);
        row = null;
        return this;
    }

    Sheet row() {
        row = null;
        return this;
    }

    Sheet button(CharSequence label, boolean primary, Runnable action) { return button(label, primary, true, action); }

    /** Adds to the current row of buttons. */
    Sheet button(CharSequence label, boolean primary, boolean enabled, Runnable action) {
        if (row == null) {
            LinearLayout r = new LinearLayout(activity);
            view(r, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            row = r;
        }
        Button b = new LiveButton(new ContextThemeWrapper(activity, R.style.Game), null, 0, primary ? R.style.PixelButton_Primary : R.style.PixelButton);
        b.setText(label);
        BaseActivity.enable(b, enabled);
        b.setOnClickListener(v -> {
            dialog.dismiss();
            if (action != null) action.run();
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        if (row.getChildCount() > 0) p.setMarginStart(8 * dp);
        row.addView(b, p);
        return this;
    }

    Dialog show(boolean cancelable) {
        dialog.setCancelable(cancelable);
        dialog.show();
        BaseActivity.fullScreen(dialog.getWindow());
        return dialog;
    }
}
