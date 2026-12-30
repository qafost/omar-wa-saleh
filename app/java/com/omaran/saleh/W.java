package com.omaran.saleh;

import android.app.Activity;
import android.content.Context;
import android.graphics.PorterDuff;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small shared widgets: search field, icon, empty state. */
public final class W {

    public interface OnText { void onText(String s); }

    private W() {}

    public static ImageView icon(Context c, int res, int tint, float sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        if (tint != 0) iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        iv.setLayoutParams(new LinearLayout.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp)));
        return iv;
    }

    public static LinearLayout searchField(Context c, String hint, final OnText cb) {
        LinearLayout box = T.row(c);
        box.setBackground(T.shape(T.WHITE, 18, c));
        T.pad(box, c, 16, 0, 16, 0);
        box.addView(icon(c, R.drawable.ic_search, T.MUTED, 20));

        final EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(T.MUTED);
        e.setTypeface(T.reg(c));
        e.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        e.setTextColor(T.INK);
        e.setBackgroundColor(0x00000000);
        e.setPadding(T.dp(c, 10), T.dp(c, 15), T.dp(c, 4), T.dp(c, 15));
        e.setSingleLine(true);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        box.addView(e, lp);
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c2) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c2) {}
            @Override public void afterTextChanged(Editable s) { if (cb != null) cb.onText(s.toString()); }
        });
        return box;
    }

    /** Title row with a back arrow, a title and an optional trailing chip. */
    public static LinearLayout topBar(final Activity a, String title, String chip) {
        LinearLayout row = T.row(a);
        ImageView back = icon(a, R.drawable.ic_back, T.INK, 26);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40));
        blp.setMarginEnd(T.dp(a, 6));
        back.setLayoutParams(blp);
        back.setPadding(T.dp(a, 6), T.dp(a, 6), T.dp(a, 6), T.dp(a, 6));
        back.setBackground(T.shape(0x00000000, 20, a));
        T.onClick(back, new Runnable() { @Override public void run() { a.finish(); } });
        row.addView(back);

        LinearLayout titles = T.col(a);
        row.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titles.addView(T.bold(a, title, 24, T.INK), T.wrap());
        if (chip != null) {
            LinearLayout.LayoutParams clp = T.wrap();
            clp.topMargin = T.dp(a, 4);
            titles.addView(T.reg(a, chip, 12.5f, T.MUTED), clp);
        }
        return row;
    }

    public static LinearLayout emptyCard(Context c, String text) {
        LinearLayout box = T.col(c);
        box.setBackground(T.shape(T.WHITE, 22, c));
        T.pad(box, c, 22, 26, 22, 26);
        box.setGravity(Gravity.CENTER);
        TextView t = T.reg(c, text, 14.5f, T.MUTED);
        t.setGravity(Gravity.CENTER);
        box.addView(t, T.wrap());
        return box;
    }
}
