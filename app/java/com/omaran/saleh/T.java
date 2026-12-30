package com.omaran.saleh;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Theme: colors, type, shapes and small view builders. Flat design, no shadows. */
public final class T {

    public static final int PRIMARY   = 0xFF4A8FC7;
    public static final int DARK      = 0xFF356E9E;
    public static final int BG        = 0xFFEEF4FA;
    public static final int INK       = 0xFF0E2A3D;
    public static final int MUTED     = 0xFF6E8CA6;
    public static final int LINE      = 0xFFDCE8F2;
    public static final int SOFT      = 0xFFE3EEF7;
    public static final int GREEN     = 0xFF12805C;
    public static final int GREEN_BG  = 0xFFE1F2EA;
    public static final int WHITE     = 0xFFFFFFFF;
    public static final int DIM       = 0x66A8C3D8;

    private static Typeface regular, medium, semi, bold;

    private T() {}

    public static Typeface reg(Context c) {
        if (regular == null) regular = Typeface.createFromAsset(c.getAssets(), "fonts/IBMPlexSansArabic-Regular.ttf");
        return regular;
    }

    public static Typeface med(Context c) {
        if (medium == null) medium = Typeface.createFromAsset(c.getAssets(), "fonts/IBMPlexSansArabic-Medium.ttf");
        return medium;
    }

    public static Typeface semi(Context c) {
        if (semi == null) semi = Typeface.createFromAsset(c.getAssets(), "fonts/IBMPlexSansArabic-SemiBold.ttf");
        return semi;
    }

    public static Typeface bold(Context c) {
        if (bold == null) bold = Typeface.createFromAsset(c.getAssets(), "fonts/IBMPlexSansArabic-Bold.ttf");
        return bold;
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    // ---------- shapes ----------

    public static GradientDrawable shape(int color, float radius, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radius));
        return g;
    }

    public static GradientDrawable shapeStroke(int color, float radius, int stroke, float w, Context c) {
        GradientDrawable g = shape(color, radius, c);
        g.setStroke(dp(c, w), stroke);
        return g;
    }

    public static GradientDrawable corners(int color, Context c, float tl, float tr, float br, float bl) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadii(new float[]{
                dp(c, tl), dp(c, tl), dp(c, tr), dp(c, tr),
                dp(c, br), dp(c, br), dp(c, bl), dp(c, bl)});
        return g;
    }

    public static GradientDrawable circle(int color, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    // ---------- text ----------

    public static TextView text(Context c, String s, float sp, Typeface tf, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(tf);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView reg(Context c, String s, float sp, int color) { return text(c, s, sp, reg(c), color); }
    public static TextView med(Context c, String s, float sp, int color) { return text(c, s, sp, med(c), color); }
    public static TextView semi(Context c, String s, float sp, int color) { return text(c, s, sp, semi(c), color); }
    public static TextView bold(Context c, String s, float sp, int color) { return text(c, s, sp, bold(c), color); }

    // ---------- layout ----------

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    public static LinearLayout.LayoutParams full(Context c, float h) {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, h));
    }

    public static LinearLayout.LayoutParams fullWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, w);
    }

    public static void pad(View v, Context c, float l, float t, float r, float b) {
        v.setPadding(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
    }

    public static View gap(Context c, float w) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, w), 1));
        return v;
    }

    public static View spacer(Context c, float h) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, h)));
        return v;
    }

    public static View flex(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    public static View divider(Context c, float padStart) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        p.setMarginStart(dp(c, padStart));
        v.setLayoutParams(p);
        return v;
    }

    // ---------- widgets ----------

    /** Filled primary button. */
    public static TextView button(Context c, String label, int bg, int fg) {
        TextView b = semi(c, label, 18, fg);
        b.setGravity(Gravity.CENTER);
        b.setBackground(shape(bg, 18, c));
        b.setClickable(true);
        b.setFocusable(true);
        b.setMinHeight(dp(c, 56));
        pad(b, c, 18, 16, 18, 16);
        return b;
    }

    public static TextView chip(Context c, String label) {
        TextView t = semi(c, label, 12.5f, DARK);
        t.setBackground(shape(SOFT, 12, c));
        pad(t, c, 12, 7, 12, 7);
        return t;
    }

    public static TextView chipGreen(Context c, String label) {
        TextView t = semi(c, label, 12.5f, GREEN);
        t.setBackground(shape(GREEN_BG, 12, c));
        pad(t, c, 12, 7, 12, 7);
        return t;
    }

    public static void onClick(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) { r.run(); }
        });
    }

    public static void onLongClick(View v, final Runnable r) {
        v.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View x) { r.run(); return true; }
        });
    }
}
