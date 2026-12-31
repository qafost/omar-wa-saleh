package com.omaran.saleh;

import android.content.Context;
import android.content.SharedPreferences;

/** Small settings store: the shop name shown in the top bar. */
public final class Prefs {

    private static final String FILE = "omar_prefs";
    private static final String KEY_SHOP = "shop_name";
    public static final String DEFAULT_SHOP = "عمران وصالح";

    private Prefs() {}

    private static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String shop(Context c) {
        String v = p(c).getString(KEY_SHOP, DEFAULT_SHOP);
        return v == null || v.trim().isEmpty() ? DEFAULT_SHOP : v.trim();
    }

    public static void setShop(Context c, String name) {
        p(c).edit().putString(KEY_SHOP, name == null ? "" : name.trim()).apply();
    }
}
