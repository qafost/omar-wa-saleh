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
        if (frac % 10 == 0) return whole + "." + (frac / 10);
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

    private static final String[] DAYS = {
            "", "الأحد", "الاتنين", "التلات", "الأربع", "الخميس", "الجمعة", "السبت"
    };

    public static final long DAY = 24L * 60L * 60L * 1000L;

    /** First millisecond of the day that holds ts. */
    public static long dayStart(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static String dayName(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return DAYS[c.get(Calendar.DAY_OF_WEEK)];
    }

    /** "31 ديسمبر" */
    public static String date(long ts) {
        if (ts <= 0) return "";
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)];
    }

    /** "2:35 م" */
    public static String time(long ts) {
        if (ts <= 0) return "";
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int m = c.get(Calendar.MINUTE);
        String suffix = h < 12 ? "ص" : "م";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return h12 + ":" + (m < 10 ? "0" + m : String.valueOf(m)) + " " + suffix;
    }

    /** "النهاردة الأحد 31 ديسمبر" / "امبارح السبت 30 ديسمبر" / "الخميس 28 ديسمبر" */
    public static String dayLabel(long ts) {
        if (ts <= 0) return "";
        long today = dayStart(System.currentTimeMillis());
        long day = dayStart(ts);
        if (day == today) return "النهاردة " + dayName(ts);
        if (day == today - DAY) return "امبارح " + dayName(ts);
        return dayName(ts) + " " + date(ts);
    }

    /** "النهاردة" / "امبارح" / "من 4 أيام" — used under a name on lists. */
    public static String ago(long ts) {
        if (ts <= 0) return "";
        long today = dayStart(System.currentTimeMillis());
        long day = dayStart(ts);
        if (day == today) return "النهاردة";
        if (day == today - DAY) return "امبارح";
        long days = Math.max(1, (today - day) / DAY);
        if (days < 7) return "من " + daysWord((int) days);
        if (days < 30) return "من أسبوع";
        return "من " + (days / 30) + " شهر";
    }

    /** "يوم" / "يومين" / "5 أيام" */
    public static String daysWord(int n) {
        if (n <= 0) return "يوم";
        if (n == 1) return "يوم";
        if (n == 2) return "يومين";
        if (n <= 10) return n + " أيام";
        return n + " يوم";
    }

    /** Arabic plurals: 1, 2 and 3+. "many" carries %d for the number. */
    public static String plural(int n, String one, String two, String many) {
        if (n == 1) return one;
        if (n == 2) return two;
        return many.replace("%d", String.valueOf(n));
    }

    public static boolean sameDay(long a, long b) {
        return dayStart(a) == dayStart(b);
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
