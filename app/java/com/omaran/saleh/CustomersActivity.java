package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** The home screen: customers on cards, each with what he owes and a button to add items. */
public class CustomersActivity extends Activity {

    private LinearLayout column;
    private LinearLayout grid;
    private TextView sub;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        column = T.col(this);
        column.setBackgroundColor(T.BG);
        column.addView(W.header(this, false), T.fullWrap());

        TextView add = W.addChip(this, "عميل جديد", false, new Runnable() {
            @Override public void run() {
                Dlg.customerName(CustomersActivity.this, "عميل جديد", null, new Dlg.TextDone() {
                    @Override public void run(String name) {
                        Db.get(CustomersActivity.this).addCustomer(name);
                        fill();
                    }
                });
            }
        });
        column.addView(W.titleBlock(this, "العملاء", " ", add), T.fullWrap());
        sub = (TextView) ((LinearLayout) ((LinearLayout) column.getChildAt(1)).getChildAt(0)).getChildAt(1);

        LinearLayout search = W.searchField(this, "دور على عميل بالاسم", new W.OnText() {
            @Override public void onText(String s) { query = s; fill(); }
        });
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 14);
        slp.setMarginStart(T.dp(this, 20));
        slp.setMarginEnd(T.dp(this, 20));
        column.addView(search, slp);

        grid = T.col(this);
        T.pad(grid, this, 20, 16, 20, 0);
        column.addView(grid, T.fullWrap());
        W.barRoom(this, column);

        setContentView(W.page(this, column, W.TAB_CUSTOMERS, new Runnable() {
            @Override public void run() {
                Dlg.pickCustomer(CustomersActivity.this, "إضافة على عميل", Dlg.PICK_FLOW, new Dlg.Done() {
                    @Override public void run() { fill(); }
                });
            }
        }));
    }

    @Override protected void onResume() {
        super.onResume();
        fill();
    }

    private void fill() {
        List<Db.Customer> list = Db.get(this).customers(query);
        sub.setText(Ui.plural(list.size(), "عميل واحد", "عميلين", "%d عملاء") + " · إجمالي " + Ui.money(Db.get(this).totalDue()) + " ج.م");

        grid.removeAllViews();
        if (list.isEmpty()) {
            grid.addView(W.emptyCard(this, query.trim().isEmpty()
                    ? "مفيش عملاء لسه.\nدوس «+ عميل جديد» وابدأ."
                    : "مفيش عميل بالاسم ده."), T.fullWrap());
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < list.size(); i++) {
            if (i % 2 == 0) {
                row = T.row(this);
                row.setGravity(Gravity.TOP);
                LinearLayout.LayoutParams rlp = T.fullWrap();
                rlp.bottomMargin = T.dp(this, 12);
                grid.addView(row, rlp);
            }
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
            if (i % 2 == 0) clp.setMarginEnd(T.dp(this, 6));
            else clp.setMarginStart(T.dp(this, 6));
            row.addView(card(list.get(i)), clp);
        }
        if (list.size() % 2 == 1 && row != null) {
            View pad = new View(this);
            row.addView(pad, new LinearLayout.LayoutParams(0, 1, 1f));
        }
    }

    private View card(final Db.Customer cu) {
        LinearLayout card = T.col(this);
        card.setBackground(T.shapeStroke(T.WHITE, 20, 0xFFE9F0F6, 1.2f, this));
        T.pad(card, this, 13, 13, 13, 12);
        card.setClickable(true);

        LinearLayout top = T.row(this);
        card.addView(top, T.fullWrap());
        top.addView(T.avatar(this, cu.name, 28));
        TextView name = T.semi(this, cu.name, 13, T.INK);
        W.ellipsize(name);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        nlp.setMarginStart(T.dp(this, 8));
        top.addView(name, nlp);

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams al = T.wrap();
        al.topMargin = T.dp(this, 12);
        card.addView(amt, al);
        amt.addView(T.bold(this, Ui.money(cu.due), 25, cu.due > 0 ? T.INK : 0xFFB6C2CD), T.wrap());
        TextView cur = T.semi(this, "ج.م", 10.5f, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 4));
        amt.addView(cur, cl);

        LinearLayout.LayoutParams dlp = T.wrap();
        dlp.topMargin = T.dp(this, 5);
        card.addView(T.reg(this, cu.due > 0 ? "بقاله " + Ui.daysWord(cu.days) : "مفيش عليه حاجة", 10.5f, T.MUTED2), dlp);

        TextView add = T.semi(this, "+ ضيف عليه", 12, T.DARK);
        add.setGravity(Gravity.CENTER);
        add.setBackground(T.shape(T.TAB_BG, 17, this));
        add.setMinimumHeight(T.dp(this, 33));
        LinearLayout.LayoutParams alp = T.fullWrap();
        alp.topMargin = T.dp(this, 10);
        card.addView(add, alp);
        T.onClick(add, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(CustomersActivity.this, AddItemsActivity.class);
                i.putExtra("customer_id", cu.id);
                i.putExtra("customer_name", cu.name);
                startActivity(i);
            }
        });

        T.onClick(card, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(CustomersActivity.this, CustomerActivity.class);
                i.putExtra("customer_id", cu.id);
                startActivity(i);
            }
        });
        return card;
    }

    @Override public void onBackPressed() {
        moveTaskToBack(true);
    }
}
