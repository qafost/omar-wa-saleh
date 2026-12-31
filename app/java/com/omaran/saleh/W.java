package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shared widgets: the shell with the bottom bar, headers, search field and empty states. */
public final class W {

    public interface OnText { void onText(String s); }

    public static final int TAB_CUSTOMERS = 0;
    public static final int TAB_PRODUCTS = 1;
    public static final int TAB_DAYCLOSE = 2;

    /** Space the scrolling content leaves for the floating bar. */
    public static final float BAR_ROOM = 120f;

    private W() {}

    public static ImageView icon(android.content.Context c, int res, int tint, float sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        if (tint != 0) iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        iv.setLayoutParams(new LinearLayout.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp)));
        return iv;
    }

    // ---------- shell ----------

    /** Wraps a screen with the floating three-tab bar and the separate round button. */
    public static View shell(final Activity a, View content, int activeTab, final Runnable onFab) {
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(T.BG);
        root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, T.dp(a, 68));
        navLp.gravity = Gravity.BOTTOM;
        navLp.leftMargin = T.dp(a, onFab == null ? 16 : 94);
        navLp.rightMargin = T.dp(a, 16);
        navLp.bottomMargin = T.dp(a, 20);
        root.addView(navBar(a, activeTab), navLp);

        if (onFab != null) {
            ImageView fab = new ImageView(a);
            fab.setImageResource(R.drawable.ic_person_add);
            fab.setColorFilter(T.WHITE, PorterDuff.Mode.SRC_IN);
            fab.setBackground(T.circle(T.PRIMARY, a));
            fab.setPadding(T.dp(a, 18), T.dp(a, 18), T.dp(a, 18), T.dp(a, 18));
            fab.setClickable(true);
            fab.setContentDescription("إضافة على عميل");
            T.onClick(fab, onFab);
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(T.dp(a, 62), T.dp(a, 62));
            flp.gravity = Gravity.BOTTOM | Gravity.LEFT;
            flp.leftMargin = T.dp(a, 16);
            flp.bottomMargin = T.dp(a, 23);
            root.addView(fab, flp);
        }
        return root;
    }

    private static View navBar(final Activity a, int active) {
        LinearLayout bar = T.row(a);
        bar.setBackground(T.shapeStroke(T.WHITE, 34, T.LINE2, 1, a));
        bar.setPadding(T.dp(a, 4), 0, T.dp(a, 4), 0);
        bar.addView(tab(a, TAB_CUSTOMERS, R.drawable.ic_users, "العملاء", active == TAB_CUSTOMERS));
        bar.addView(tab(a, TAB_PRODUCTS, R.drawable.ic_box, "المنتجات", active == TAB_PRODUCTS));
        bar.addView(tab(a, TAB_DAYCLOSE, R.drawable.ic_receipt, "تقفيل اليومية", active == TAB_DAYCLOSE));
        return bar;
    }

    private static View tab(final Activity a, final int id, int res, String label, boolean on) {
        LinearLayout item = T.col(a);
        item.setGravity(Gravity.CENTER);
        item.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        LinearLayout cir = T.col(a);
        cir.setGravity(Gravity.CENTER);
        cir.setBackground(T.shape(on ? T.TAB_BG : 0x00000000, 17, a));
        cir.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 30)));
        cir.addView(icon(a, res, on ? T.DARK : T.MUTED2, 20));
        item.addView(cir);

        TextView t = T.semi(a, label, 9.5f, on ? T.DARK : T.MUTED2);
        LinearLayout.LayoutParams tlp = T.wrap();
        tlp.topMargin = T.dp(a, 2);
        item.addView(t, tlp);

        T.onClick(item, new Runnable() {
            @Override public void run() {
                Class<?> target = id == TAB_CUSTOMERS ? CustomersActivity.class
                        : id == TAB_PRODUCTS ? ProductsActivity.class : DayCloseActivity.class;
                if (a.getClass() == target) return;
                Intent i = new Intent(a, target);
                i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                a.startActivity(i);
                a.overridePendingTransition(0, 0);
                a.finish();
            }
        });
        return item;
    }

    /** Scrolling page with the shell already applied. */
    public static View page(Activity a, LinearLayout column, int activeTab, Runnable onFab) {
        ScrollView sv = new ScrollView(a);
        sv.setBackgroundColor(T.BG);
        sv.setFillViewport(true);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.addView(column, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return shell(a, sv, activeTab, onFab);
    }

    public static void barRoom(android.content.Context c, LinearLayout column) {
        column.addView(T.spacer(c, BAR_ROOM));
    }

    // ---------- headers ----------

    /** Top bar: the shop name with the settings button, or a back button on inner screens. */
    public static LinearLayout header(final Activity a, boolean back) {
        LinearLayout bar = T.row(a);
        T.pad(bar, a, 20, 14, 20, 0);
        bar.setMinimumHeight(T.dp(a, 46));

        if (back) {
            bar.addView(T.flex(a));
            ImageView b = new ImageView(a);
            b.setImageResource(R.drawable.ic_back);
            b.setColorFilter(T.INK, PorterDuff.Mode.SRC_IN);
            b.setBackground(T.shape(T.SOFT2, 12, a));
            b.setPadding(T.dp(a, 10), T.dp(a, 10), T.dp(a, 10), T.dp(a, 10));
            b.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 38), T.dp(a, 38)));
            b.setClickable(true);
            b.setContentDescription("رجوع");
            T.onClick(b, new Runnable() { @Override public void run() { a.finish(); } });
            bar.addView(b);
            return bar;
        }

        bar.addView(T.semi(a, Prefs.shop(a), 14, 0xFF5B9BCB), T.wrap());
        bar.addView(T.flex(a));
        ImageView gear = new ImageView(a);
        gear.setImageResource(R.drawable.ic_settings);
        gear.setColorFilter(T.DARK, PorterDuff.Mode.SRC_IN);
        gear.setBackground(T.shape(T.SOFT2, 12, a));
        gear.setPadding(T.dp(a, 9), T.dp(a, 9), T.dp(a, 9), T.dp(a, 9));
        gear.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 38), T.dp(a, 38)));
        gear.setClickable(true);
        gear.setContentDescription("الإعدادات");
        T.onClick(gear, new Runnable() { @Override public void run() { Dlg.settings(a); } });
        bar.addView(gear);
        return bar;
    }

    /** Screen title, a small line under it and an optional action on the far side. */
    public static LinearLayout titleBlock(android.content.Context c, String title, String sub, View action) {
        LinearLayout row = T.row(c);
        T.pad(row, c, 20, 10, 20, 0);

        LinearLayout tx = T.col(c);
        row.addView(tx, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView t = T.bold(c, title, 25, T.INK);
        t.setLetterSpacing(-0.03f);
        tx.addView(t, T.wrap());
        if (sub != null) {
            TextView s = T.med(c, sub, 11.5f, T.MUTED);
            LinearLayout.LayoutParams slp = T.wrap();
            slp.topMargin = T.dp(c, 4);
            tx.addView(s, slp);
        }
        if (action != null) {
            LinearLayout.LayoutParams alp = T.wrap();
            alp.setMarginStart(T.dp(c, 10));
            row.addView(action, alp);
        }
        return row;
    }

    /** Small pill action: "+ عميل جديد" or "+ منتج جديد". */
    public static TextView addChip(android.content.Context c, String label, boolean filled, Runnable r) {
        TextView b = T.semi(c, "+ " + label, 12.5f, filled ? T.WHITE : T.DARK);
        b.setGravity(Gravity.CENTER);
        b.setBackground(filled ? T.shape(T.PRIMARY, 18, c) : T.shape(T.TAB_BG, 18, c));
        T.pad(b, c, 14, 9, 14, 9);
        b.setClickable(true);
        if (r != null) T.onClick(b, r);
        return b;
    }

    // ---------- pieces ----------

    public static LinearLayout searchField(android.content.Context c, String hint, final OnText cb) {
        LinearLayout box = T.row(c);
        box.setBackground(T.shape(T.SOFT, 16, c));
        T.pad(box, c, 14, 0, 14, 0);
        box.setMinimumHeight(T.dp(c, 46));
        box.addView(icon(c, R.drawable.ic_search, T.MUTED2, 16));

        FrameLayout holder = new FrameLayout(c);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        box.addView(holder, hlp);

        final EditText e = new EditText(c);
        e.setHintTextColor(T.MUTED2);
        e.setTypeface(T.reg(c));
        e.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13.5f);
        e.setTextColor(T.INK);
        e.setBackgroundColor(0x00000000);
        e.setPadding(T.dp(c, 9), 0, T.dp(c, 4), 0);
        e.setSingleLine(true);
        e.setGravity(Gravity.CENTER_VERTICAL);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        holder.addView(e, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final TextView placeholder = T.reg(c, hint, 13.5f, T.MUTED2);
        placeholder.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        plp.setMarginStart(T.dp(c, 9));
        holder.addView(placeholder, plp);

        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c2) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c2) {}
            @Override public void afterTextChanged(Editable s) {
                placeholder.setVisibility(s.length() == 0 ? View.VISIBLE : View.GONE);
                if (cb != null) cb.onText(s.toString());
            }
        });
        return box;
    }

    public static LinearLayout emptyCard(android.content.Context c, String text) {
        LinearLayout box = T.col(c);
        box.setBackground(T.shape(T.SOFT, 20, c));
        T.pad(box, c, 22, 24, 22, 24);
        box.setGravity(Gravity.CENTER);
        TextView t = T.reg(c, text, 14, T.MUTED);
        t.setGravity(Gravity.CENTER);
        box.addView(t, T.wrap());
        return box;
    }

    public static void ellipsize(TextView t) {
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
    }
}
