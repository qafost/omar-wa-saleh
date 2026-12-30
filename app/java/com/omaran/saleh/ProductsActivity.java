package com.omaran.saleh;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** The shop catalogue: name and price at the same weight, tap to edit. */
public class ProductsActivity extends Activity {

    private LinearLayout list;
    private android.widget.TextView subtitle;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);

        LinearLayout top = T.col(this);
        T.pad(top, this, 20, 16, 20, 0);
        page.addView(top, T.fullWrap());

        LinearLayout bar = T.row(this);
        android.widget.ImageView back = W.icon(this, R.drawable.ic_back, T.INK, 26);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(T.dp(this, 40), T.dp(this, 40));
        blp.setMarginEnd(T.dp(this, 4));
        back.setLayoutParams(blp);
        back.setPadding(T.dp(this, 6), T.dp(this, 6), T.dp(this, 6), T.dp(this, 6));
        T.onClick(back, new Runnable() { @Override public void run() { finish(); } });
        bar.addView(back);
        LinearLayout titles = T.col(this);
        bar.addView(titles, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        titles.addView(T.bold(this, "المنتجات", 24, T.INK), T.wrap());
        subtitle = T.reg(this, "", 12.5f, T.MUTED);
        titles.addView(subtitle, T.wrap());
        top.addView(bar, T.fullWrap());

        LinearLayout searchLp = W.searchField(this, "دوّر على منتج بالاسم", new W.OnText() {
            @Override public void onText(String s) { query = s; fill(); }
        });
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 14);
        top.addView(searchLp, slp);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        list = T.col(this);
        T.pad(list, this, 20, 14, 20, 14);
        sv.addView(list, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));

        LinearLayout bottom = T.col(this);
        bottom.setBackgroundColor(T.WHITE);
        T.pad(bottom, this, 20, 12, 20, 16);
        TextView add = T.button(this, "+  منتج جديد", T.PRIMARY, T.WHITE);
        bottom.addView(add, T.full(this, 56));
        T.onClick(add, new Runnable() {
            @Override public void run() {
                Dlg.product(ProductsActivity.this, null, new Dlg.Done() {
                    @Override public void run() { fill(); }
                });
            }
        });
        page.addView(bottom, T.fullWrap());

        setContentView(page);
        fill();
    }

    @Override protected void onResume() { super.onResume(); fill(); }

    private void fill() {
        if (list == null) return;
        list.removeAllViews();
        List<Db.Product> items = Db.get(this).products(query);
        if (subtitle != null) subtitle.setText(query.isEmpty() ? items.size() + " منتج بالسعر" : items.size() + " نتيجة");
        if (items.isEmpty()) {
            list.addView(W.emptyCard(this, query.isEmpty()
                    ? "مفيش منتجات لسه.\nاضغط «منتج جديد» وضيف أول منتج بالسعر."
                    : "مفيش منتج بالاسم ده."), T.fullWrap());
            return;
        }
        LinearLayout card = T.col(this);
        card.setBackground(T.shape(T.WHITE, 22, this));
        T.pad(card, this, 18, 4, 18, 4);
        list.addView(card, T.fullWrap());

        for (int i = 0; i < items.size(); i++) {
            if (i > 0) card.addView(T.divider(this, 0));
            card.addView(row(items.get(i)), T.fullWrap());
        }
    }

    private View row(final Db.Product p) {
        LinearLayout row = T.row(this);
        T.pad(row, this, 0, 16, 0, 16);

        TextView name = T.semi(this, p.name, 18, T.INK);
        name.setMaxLines(2);
        row.addView(name, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));

        LinearLayout amt = T.row(this);
        row.addView(amt, T.wrap());
        amt.addView(T.semi(this, Ui.money(p.price), 18, T.DARK), T.wrap());
        TextView cur = T.semi(this, "ج.م", 12, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 4));
        amt.addView(cur, cl);

        T.onClick(row, new Runnable() {
            @Override public void run() {
                Dlg.product(ProductsActivity.this, p, new Dlg.Done() {
                    @Override public void run() { fill(); }
                });
            }
        });
        return row;
    }
}
