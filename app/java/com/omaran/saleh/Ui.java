package com.omaran.saleh;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.Calendar;

/** Money formatting, Arabic date labels and small helpers. */
public final class Ui {

    private Ui() {}

    /** 125000 piasters -> "1250" ; 1250 -> "12.50" */
    public static String money(long piasters) {
        long whole = piasters / 100;
        long frac = Math.abs(piasters % 100);
        if (frac == 0) return String.valueOf(whole);
        return whole + "." + (frac < 10 ? "0" + frac : String.valueOf(frac));
    }

    /** "12.5" -> 1250 piasters, or -1 when it is not a valid amount. */
    public static long parseMoney(String raw) {
        if (raw == null) return -1;
        String s = raw.trim().replace("٫", ".").replace("٬", "").replace(",", "")
                .replace("٠", "0").replace("١", "1").replace("٢", "2").replace("٣", "3").replace("٤", "4")
                .replace("٥", "5").replace("٦", "6").replace("٧", "7").replace("٨", "8").replace("٩", "9");
        if (s.isEmpty()) return -1;
        try {
            if (s.indexOf('.') >= 0) {
                int dot = s.indexOf('.');
                String whole = s.substring(0, dot);
                String frac = s.substring(dot + 1);
                if (frac.length() > 2) frac = frac.substring(0, 2);
                while (frac.length() < 2) frac += "0";
                if (whole.isEmpty()) whole = "0";
                return Long.parseLong(whole) * 100 + Long.parseLong(frac);
            }
            return Long.parseLong(s) * 100;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static final String[] MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };

    public static String when(long ts) {
        if (ts <= 0) return "";
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(ts);
        if (sameDay(now, then)) return "النهاردة";
        Calendar y = (Calendar) now.clone();
        y.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(y, then)) return "امبارح";
        return then.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[then.get(Calendar.MONTH)];
    }

    public static String ago(long ts) {
        if (ts <= 0) return "";
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(ts);
        if (sameDay(now, then)) return "النهاردة";
        Calendar y = (Calendar) now.clone();
        y.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(y, then)) return "امبارح";
        long days = (now.getTimeInMillis() - then.getTimeInMillis()) / (24L * 60L * 60L * 1000L);
        if (days < 7) return "من " + days + " أيام";
        if (days < 30) return "من أسبوع";
        return "من " + (days / 30) + " شهر";
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    /** Applies the app typeface to every TextView under root (used on dialogs). */
    public static void font(View root) {
        if (root == null) return;
        Context c = root.getContext();
        if (root instanceof TextView) {
            TextView t = (TextView) root;
            int style = t.getTypeface() == null ? 0 : t.getTypeface().getStyle();
            t.setTypeface(style == android.graphics.Typeface.BOLD ? T.bold(c) : T.reg(c));
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) font(g.getChildAt(i));
        }
    }
}
