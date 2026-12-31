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
    private TextView subtitle;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);

        page.addView(W.topBar(this, "المنتجات", W.addButton(this, new Runnable() {
            @Override public void run() { newProduct(); }
        })), T.fullWrap());

        LinearLayout body = T.col(this);
        T.pad(body, this, 20, 0, 20, 0);
        page.addView(body, T.fullWrap());

        LinearLayout search = W.searchField(this, "دوّر على منتج", new W.OnText() {
            @Override public void onText(String s) { query = s; fill(); }
        });
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 16);
        body.addView(search, slp);

        subtitle = T.reg(this, "", 12, T.MUTED);
        LinearLayout.LayoutParams stlp = T.fullWrap();
        stlp.topMargin = T.dp(this, 18);
        body.addView(subtitle, stlp);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list = T.col(this);
        T.pad(list, this, 20, 6, 20, 0);
        sv.addView(list, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));

        W.barRoom(this, list);

        setContentView(W.page(this, page, W.TAB_PRODUCTS, new Runnable() {
            @Override public void run() {
                Dlg.pickCustomer(ProductsActivity.this, "إضافة على عميل", Dlg.PICK_FLOW, null);
            }
        }));
        fill();
    }

    @Override protected void onResume() { super.onResume(); fill(); }

    private void newProduct() {
        Dlg.product(this, null, new Dlg.Done() {
            @Override public void run() { fill(); }
        });
    }

    private void fill() {
        if (list == null) return;
        list.removeAllViews();
        List<Db.Product> items = Db.get(this).products(query);
        if (subtitle != null) {
            subtitle.setText(query.isEmpty() ? items.size() + " منتج بالسعر" : items.size() + " نتيجة");
        }
        if (items.isEmpty()) {
            list.addView(W.emptyCard(this, query.isEmpty()
                    ? "مفيش منتجات لسه.\nدوس على الزرار اللي فوق وضيف أول منتج بالسعر."
                    : "مفيش منتج بالاسم ده."), T.fullWrap());
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            list.addView(row(items.get(i)), T.fullWrap());
            list.addView(T.hairline(this));
        }
    }

    private View row(final Db.Product p) {
        LinearLayout row = T.row(this);
        T.pad(row, this, 2, 16, 2, 16);

        TextView name = T.semi(this, p.name, 18, T.INK);
        name.setMaxLines(2);
        row.addView(name, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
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
