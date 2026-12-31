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

/** Shared widgets: the shell with the bottom bar, search field, headers and empty states. */
public final class W {

    public interface OnText { void onText(String s); }

    public static final int TAB_HOME = 0;
    public static final int TAB_CUSTOMERS = 1;
    public static final int TAB_PRODUCTS = 2;
    public static final int TAB_MORE = 3;

    /** Space the scrolling content leaves for the floating bar. */
    public static final float BAR_ROOM = 112f;

    private W() {}

    public static ImageView icon(android.content.Context c, int res, int tint, float sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        if (tint != 0) iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        iv.setLayoutParams(new LinearLayout.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp)));
        return iv;
    }

    public static ImageView logo(android.content.Context c, float heightDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(R.drawable.logo_sky_hdr);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, T.dp(c, heightDp)));
        return iv;
    }

    // ---------- shell ----------

    /** Wraps a screen with the floating bottom bar and the separate round button. */
    public static View shell(final Activity a, View content, int activeTab, final Runnable onFab) {
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(T.BG);
        root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, T.dp(a, 68));
        navLp.gravity = Gravity.BOTTOM;
        navLp.leftMargin = T.dp(a, 94);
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

        bar.addView(tab(a, TAB_HOME, R.drawable.ic_home, "الرئيسية", active == TAB_HOME));
        bar.addView(tab(a, TAB_CUSTOMERS, R.drawable.ic_users, "العملاء", active == TAB_CUSTOMERS));
        bar.addView(tab(a, TAB_PRODUCTS, R.drawable.ic_box, "المنتجات", active == TAB_PRODUCTS));
        bar.addView(tab(a, TAB_MORE, R.drawable.ic_more, "المزيد", active == TAB_MORE));
        return bar;
    }

    private static View tab(final Activity a, final int id, int res, String label, boolean on) {
        LinearLayout item = T.col(a);
        item.setGravity(Gravity.CENTER);
        item.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        LinearLayout cir = T.col(a);
        cir.setGravity(Gravity.CENTER);
        cir.setBackground(T.circle(on ? T.TAB_BG : 0x00000000, a));
        cir.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 34), T.dp(a, 34)));
        ImageView ic = icon(a, res, on ? T.DARK : T.MUTED2, 20);
        cir.addView(ic);
        item.addView(cir);

        TextView t = T.semi(a, label, 9.5f, on ? T.DARK : T.MUTED2);
        LinearLayout.LayoutParams tlp = T.wrap();
        tlp.topMargin = T.dp(a, 2);
        item.addView(t, tlp);

        T.onClick(item, new Runnable() {
            @Override public void run() {
                if (id == TAB_MORE) { Dlg.more(a); return; }
                Class<?> target = id == TAB_HOME ? MainActivity.class
                        : id == TAB_CUSTOMERS ? CustomersActivity.class : ProductsActivity.class;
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

    /** Small header for the home screen: the name on the right, a greeting on the left. */
    public static LinearLayout homeHeader(Activity a, String greeting) {
        LinearLayout head = T.row(a);
        T.pad(head, a, 24, 22, 24, 0);
        head.addView(logo(a, 34));
        head.addView(T.flex(a));
        head.addView(T.med(a, greeting, 13, T.MUTED), T.wrap());
        return head;
    }

    /** Header for inner screens: round back button, title, optional trailing action. */
    public static LinearLayout topBar(final Activity a, String title, View trailing) {
        LinearLayout head = T.row(a);
        T.pad(head, a, 20, 20, 20, 0);

        ImageView back = new ImageView(a);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(T.INK, PorterDuff.Mode.SRC_IN);
        back.setBackground(T.circle(T.SOFT, a));
        back.setPadding(T.dp(a, 10), T.dp(a, 10), T.dp(a, 10), T.dp(a, 10));
        back.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36)));
        back.setClickable(true);
        T.onClick(back, new Runnable() { @Override public void run() { a.finish(); } });
        head.addView(back);

        TextView t = T.semi(a, title, 17, T.INK);
        LinearLayout.LayoutParams tlp = T.wrap();
        tlp.setMarginStart(T.dp(a, 12));
        head.addView(t, tlp);

        head.addView(T.flex(a));
        if (trailing != null) head.addView(trailing);
        return head;
    }

    /** Round primary button with a plus, used to add a customer or a product. */
    public static View addButton(Activity a, Runnable r) {
        ImageView iv = new ImageView(a);
        iv.setImageResource(R.drawable.ic_plus);
        iv.setColorFilter(T.WHITE, PorterDuff.Mode.SRC_IN);
        iv.setBackground(T.circle(T.PRIMARY, a));
        iv.setPadding(T.dp(a, 11), T.dp(a, 11), T.dp(a, 11), T.dp(a, 11));
        iv.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 38), T.dp(a, 38)));
        iv.setClickable(true);
        T.onClick(iv, r);
        return iv;
    }

    // ---------- pieces ----------

    public static LinearLayout searchField(android.content.Context c, String hint, final OnText cb) {
        LinearLayout box = T.row(c);
        box.setBackground(T.shape(T.SOFT, 23, c));
        T.pad(box, c, 16, 0, 16, 0);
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

    /** Section title with an optional link on the far side. */
    public static LinearLayout section(android.content.Context c, String title, String link, Runnable onLink) {
        LinearLayout row = T.row(c);
        row.addView(T.semi(c, title, 15.5f, T.INK), T.wrap());
        row.addView(T.flex(c));
        if (link != null) {
            TextView l = T.semi(c, link, 11.5f, T.PRIMARY);
            l.setPadding(T.dp(c, 6), T.dp(c, 4), T.dp(c, 6), T.dp(c, 4));
            if (onLink != null) { l.setClickable(true); T.onClick(l, onLink); }
            row.addView(l, T.wrap());
        }
        return row;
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
