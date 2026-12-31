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

        TextView add = W.addChip(this, "عميل جديد", true, new Runnable() {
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

        setContentView(W.page(this, column, W.TAB_CUSTOMERS));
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
        for (int i = 0; i < list.size(); i++) {
            LinearLayout.LayoutParams clp = T.fullWrap();
            clp.bottomMargin = T.dp(this, 14);
            grid.addView(card(list.get(i)), clp);
        }
    }

    private View card(final Db.Customer cu) {
        LinearLayout card = T.col(this);
        card.setBackground(T.shapeStroke(T.WHITE, 20, T.CARD_LINE, 1, this));
        T.pad(card, this, 16, 15, 16, 15);
        card.setClickable(true);

        LinearLayout top = T.row(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(top, T.fullWrap());

        top.addView(T.avatar(this, cu.name, 36));

        LinearLayout tx = T.col(this);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        tlp.setMarginStart(T.dp(this, 11));
        top.addView(tx, tlp);

        TextView name = T.semi(this, cu.name, 15, T.INK);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(name, T.fullWrap());

        LinearLayout.LayoutParams dlp = T.wrap();
        dlp.topMargin = T.dp(this, 4);
        tx.addView(T.reg(this, cu.due > 0 ? "بقاله " + Ui.daysWord(cu.days) : "مفيش عليه حاجة", 11, T.MUTED2), dlp);

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        top.addView(amt, T.wrap());
        amt.addView(T.bold(this, Ui.money(cu.due), 21, cu.due > 0 ? T.INK : 0xFFB6C6D6), T.wrap());
        TextView cur = T.semi(this, "ج.م", 10, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 3));
        amt.addView(cur, cl);

        TextView plus = T.bold(this, "+", 19, T.WHITE);
        plus.setGravity(Gravity.CENTER);
        plus.setBackground(T.circle(T.PRIMARY, this));
        plus.setClickable(true);
        plus.setContentDescription("ضيف عليه");
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(T.dp(this, 34), T.dp(this, 34));
        plp.setMarginStart(T.dp(this, 11));
        top.addView(plus, plp);
        T.onClick(plus, new Runnable() {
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
