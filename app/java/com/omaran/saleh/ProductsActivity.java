package com.omaran.saleh;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Products: name, price and an optional wholesale price. */
public class ProductsActivity extends Activity {

    private LinearLayout column;
    private LinearLayout list;
    private TextView sub;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        column = T.col(this);
        column.setBackgroundColor(T.BG);
        column.addView(W.header(this, false), T.fullWrap());

        TextView add = W.addChip(this, "منتج جديد", true, new Runnable() {
            @Override public void run() {
                Dlg.product(ProductsActivity.this, null, new Dlg.Done() {
                    @Override public void run() { fill(); }
                });
            }
        });
        column.addView(W.titleBlock(this, "المنتجات", " ", add), T.fullWrap());
        sub = (TextView) ((LinearLayout) ((LinearLayout) column.getChildAt(1)).getChildAt(0)).getChildAt(1);

        LinearLayout search = W.searchField(this, "دور على منتج", new W.OnText() {
            @Override public void onText(String s) { query = s; fill(); }
        });
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 14);
        slp.setMarginStart(T.dp(this, 20));
        slp.setMarginEnd(T.dp(this, 20));
        column.addView(search, slp);

        list = T.col(this);
        T.pad(list, this, 20, 8, 20, 0);
        column.addView(list, T.fullWrap());
        W.barRoom(this, column);

        setContentView(W.page(this, column, W.TAB_PRODUCTS));
    }

    @Override protected void onResume() {
        super.onResume();
        fill();
    }

    private void fill() {
        List<Db.Product> items = Db.get(this).products(query);
        sub.setText(Ui.plural(items.size(), "منتج واحد", "منتجين", "%d منتجات") + " · الجملة اختيارية");

        list.removeAllViews();
        if (items.isEmpty()) {
            list.addView(W.emptyCard(this, query.trim().isEmpty()
                    ? "مفيش منتجات لسه.\nدوس «+ منتج جديد»."
                    : "مفيش منتج بالاسم ده."), T.fullWrap());
            return;
        }
        LinearLayout box = T.col(this);
        box.setBackground(T.shapeStroke(T.WHITE, 20, T.CARD_LINE, 1, this));
        T.pad(box, this, 2, 4, 2, 4);
        for (int i = 0; i < items.size(); i++) {
            final Db.Product p = items.get(i);
            if (i > 0) {
                LinearLayout hw = T.col(this);
                T.pad(hw, this, 14, 0, 14, 0);
                View h = new View(this);
                h.setBackgroundColor(T.LINE);
                hw.addView(h, new LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        Math.max(1, T.dp(this, 1))));
                box.addView(hw, T.fullWrap());
            }
            box.addView(row(p), T.fullWrap());
        }
        list.addView(box, T.fullWrap());
    }

    private View row(final Db.Product p) {
        LinearLayout row = T.row(this);
        T.pad(row, this, 14, 15, 14, 15);
        row.setClickable(true);

        LinearLayout tx = T.col(this);
        row.addView(tx, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        TextView name = T.semi(this, p.name, 14.5f, T.INK);
        W.ellipsize(name);
        tx.addView(name, T.fullWrap());
        if (p.wholesale > 0) {
            LinearLayout.LayoutParams wlp = T.wrap();
            wlp.topMargin = T.dp(this, 3);
            tx.addView(T.reg(this, "الجملة " + Ui.money(p.wholesale) + " ج.م", 11, T.MUTED2), wlp);
        }

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams alp = T.wrap();
        alp.setMarginStart(T.dp(this, 10));
        row.addView(amt, alp);
        amt.addView(T.bold(this, Ui.money(p.price), 17, T.INK), T.wrap());
        TextView cur = T.semi(this, "ج.م", 10, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 3));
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

    @Override public void onBackPressed() {
        moveTaskToBack(true);
    }
}
