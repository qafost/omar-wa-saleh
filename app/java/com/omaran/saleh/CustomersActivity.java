package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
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

/** All customers as two cards per row. */
public class CustomersActivity extends Activity {

    private LinearLayout grid;
    private TextView totalView;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);

        page.addView(W.topBar(this, "العملاء", W.addButton(this, new Runnable() {
            @Override public void run() { newCustomer(); }
        })), T.fullWrap());

        LinearLayout body = T.col(this);
        T.pad(body, this, 20, 0, 20, 0);
        page.addView(body, T.fullWrap());

        LinearLayout search = W.searchField(this, "دوّر على عميل", new W.OnText() {
            @Override public void onText(String s) { query = s; fill(); }
        });
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 16);
        body.addView(search, slp);

        LinearLayout sum = T.row(this);
        LinearLayout.LayoutParams sumLp = T.fullWrap();
        sumLp.topMargin = T.dp(this, 18);
        body.addView(sum, sumLp);
        sum.addView(T.reg(this, "إجمالي اللي على العملاء", 12, T.MUTED), T.wrap());
        sum.addView(T.flex(this));
        totalView = T.bold(this, "0 ج.م", 15, T.DARK);
        sum.addView(totalView, T.wrap());

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        grid = T.col(this);
        T.pad(grid, this, 20, 14, 20, 0);
        sv.addView(grid, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));

        W.barRoom(this, grid);

        setContentView(W.page(this, page, W.TAB_CUSTOMERS, new Runnable() {
            @Override public void run() {
                Dlg.pickCustomer(CustomersActivity.this, "إضافة على عميل", Dlg.PICK_FLOW, null);
            }
        }));
        fill();
    }

    @Override protected void onResume() { super.onResume(); fill(); }

    private void newCustomer() {
        Dlg.customerName(this, "عميل جديد", null, new Dlg.TextDone() {
            @Override public void run(String name) {
                Db.get(CustomersActivity.this).addCustomer(name);
                fill();
            }
        });
    }

    private void fill() {
        if (grid == null) return;
        grid.removeAllViews();
        Db db = Db.get(this);
        List<Db.Customer> list = db.customers(query);
        if (totalView != null) totalView.setText(Ui.money(db.totalDue()) + " ج.م");

        if (list.isEmpty()) {
            grid.addView(W.emptyCard(this, query.isEmpty()
                    ? "مفيش عملاء لسه.\nدوس على الزرار اللي فوق وضيف أول عميل."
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
            LinearLayout card = card(list.get(i));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
            if (i % 2 == 0) clp.setMarginEnd(T.dp(this, 6));
            else clp.setMarginStart(T.dp(this, 6));
            row.addView(card, clp);
        }
        if (list.size() % 2 == 1 && row != null) {
            View pad = new View(this);
            row.addView(pad, new LinearLayout.LayoutParams(0, 1, 1f));
        }
    }

    private LinearLayout card(final Db.Customer cu) {
        LinearLayout card = T.col(this);
        card.setBackground(T.shapeStroke(T.WHITE, 20, 0xFFE9F0F6, 1, this));
        T.pad(card, this, 15, 15, 15, 16);

        LinearLayout top = T.row(this);
        card.addView(top, T.fullWrap());
        top.addView(T.avatar(this, cu.name, 30));

        TextView name = T.semi(this, cu.name, 13.5f, T.INK);
        W.ellipsize(name);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        nlp.setMarginStart(T.dp(this, 9));
        top.addView(name, nlp);

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams al = T.wrap();
        al.topMargin = T.dp(this, 14);
        card.addView(amt, al);
        amt.addView(T.bold(this, Ui.money(cu.due), 23, cu.due > 0 ? T.DARK : 0xFFB6C2CD), T.wrap());
        TextView cur = T.semi(this, "ج.م", 11, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 4));
        amt.addView(cur, cl);

        LinearLayout.LayoutParams wlp = T.wrap();
        wlp.topMargin = T.dp(this, 4);
        card.addView(T.reg(this, "آخر حركة " + Ui.ago(cu.lastAt), 10.5f, T.MUTED2), wlp);

        T.onClick(card, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(CustomersActivity.this, CustomerActivity.class);
                i.putExtra("customer_id", cu.id);
                startActivity(i);
            }
        });
        T.onLongClick(card, new Runnable() {
            @Override public void run() { options(cu); }
        });
        return card;
    }

    private void options(final Db.Customer cu) {
        LinearLayout box = T.col(this);
        T.pad(box, this, 20, 0, 20, 24);
        box.addView(T.semi(this, cu.name, 16, T.INK), T.wrap());

        final android.app.Dialog d = Dlg.bottom(this, box);

        TextView rename = T.button(this, "تعديل الاسم", T.SOFT, T.DARK);
        LinearLayout.LayoutParams rlp = T.fullWrap();
        rlp.topMargin = T.dp(this, 16);
        box.addView(rename, rlp);
        T.onClick(rename, new Runnable() {
            @Override public void run() {
                d.dismiss();
                Dlg.customerName(CustomersActivity.this, "تعديل اسم العميل", cu.name, new Dlg.TextDone() {
                    @Override public void run(String name) {
                        Db.get(CustomersActivity.this).renameCustomer(cu.id, name);
                        fill();
                    }
                });
            }
        });

        TextView del = T.button(this, "امسح العميل", T.WHITE, T.RED);
        del.setBackground(T.shapeStroke(T.WHITE, 18, 0xFFE9C9C4, 1.5f, this));
        LinearLayout.LayoutParams dlp = T.fullWrap();
        dlp.topMargin = T.dp(this, 10);
        box.addView(del, dlp);
        T.onClick(del, new Runnable() {
            @Override public void run() {
                d.dismiss();
                Dlg.confirm(CustomersActivity.this, "امسح العميل", "أمسح «" + cu.name + "» وكل حركاته؟", "امسح", new Dlg.Done() {
                    @Override public void run() {
                        Db.get(CustomersActivity.this).deleteCustomer(cu.id);
                        fill();
                    }
                });
            }
        });

        TextView cancel = T.semi(this, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, this, 10, 12, 10, 6);
        LinearLayout.LayoutParams clp = T.fullWrap();
        clp.topMargin = T.dp(this, 6);
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });
    }
}
