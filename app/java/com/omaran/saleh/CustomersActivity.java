package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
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
    private LinearLayout subtitle;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);

        LinearLayout top = T.col(this);
        T.pad(top, this, 20, 16, 20, 0);
        page.addView(top, T.fullWrap());

        subtitle = T.col(this);
        LinearLayout bar = T.row(this);
        android.widget.ImageView back = W.icon(this, R.drawable.ic_back, T.INK, 26);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(T.dp(this, 40), T.dp(this, 40));
        blp.setMarginEnd(T.dp(this, 4));
        back.setLayoutParams(blp);
        back.setPadding(T.dp(this, 6), T.dp(this, 6), T.dp(this, 6), T.dp(this, 6));
        T.onClick(back, new Runnable() { @Override public void run() { finish(); } });
        bar.addView(back);
        bar.addView(T.bold(this, "العملاء", 24, T.INK), T.wrap());
        top.addView(bar, T.fullWrap());

        LinearLayout searchLp = W.searchField(this, "دوّر على عميل بالاسم", new W.OnText() {
            @Override public void onText(String s) { query = s; fill(); }
        });
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 14);
        top.addView(searchLp, slp);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        grid = T.col(this);
        T.pad(grid, this, 14, 14, 14, 14);
        sv.addView(grid, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));

        LinearLayout bottom = T.col(this);
        bottom.setBackgroundColor(T.WHITE);
        T.pad(bottom, this, 20, 12, 20, 16);
        TextView add = T.button(this, "+  عميل جديد", T.PRIMARY, T.WHITE);
        bottom.addView(add, T.full(this, 56));
        T.onClick(add, new Runnable() {
            @Override public void run() {
                Dlg.customerName(CustomersActivity.this, "عميل جديد", null, new Dlg.TextDone() {
                    @Override public void run(String name) {
                        Db.get(CustomersActivity.this).addCustomer(name);
                        fill();
                    }
                });
            }
        });
        page.addView(bottom, T.fullWrap());

        setContentView(page);
        fill();
    }

    @Override protected void onResume() { super.onResume(); fill(); }

    private void fill() {
        if (grid == null) return;
        grid.removeAllViews();
        List<Db.Customer> list = Db.get(this).customers(query);
        if (list.isEmpty()) {
            grid.addView(W.emptyCard(this, query.isEmpty()
                    ? "مفيش عملاء لسه.\nاضغط «عميل جديد» وابدأ أول حساب."
                    : "مفيش عميل بالاسم ده."), T.fullWrap());
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < list.size(); i++) {
            if (i % 2 == 0) {
                row = T.row(this);
                row.setGravity(Gravity.TOP);
                grid.addView(row, T.fullWrap());
            }
            LinearLayout card = card(list.get(i));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
            if (i % 2 == 0) clp.setMarginEnd(T.dp(this, 6));
            else clp.setMarginStart(T.dp(this, 6));
            clp.bottomMargin = T.dp(this, 12);
            row.addView(card, clp);
        }
        if (list.size() % 2 == 1) {
            View pad = new View(this);
            row.addView(pad, new LinearLayout.LayoutParams(0, 1, 1f));
        }
    }

    private LinearLayout card(final Db.Customer cu) {
        LinearLayout card = T.col(this);
        card.setBackground(T.shape(T.WHITE, 22, this));
        T.pad(card, this, 16, 16, 16, 16);
        card.setMinimumHeight(T.dp(this, 118));
        card.setGravity(Gravity.START);

        TextView name = T.semi(this, cu.name, 17, T.INK);
        name.setMaxLines(1);
        name.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(name, T.wrap());
        card.addView(T.flex(this));

        if (cu.due > 0) {
            card.addView(T.reg(this, "عليه", 12, T.MUTED), T.wrap());
            LinearLayout amt = T.row(this);
            amt.setGravity(Gravity.BOTTOM);
            LinearLayout.LayoutParams al = T.wrap();
            al.topMargin = T.dp(this, 2);
            card.addView(amt, al);
            amt.addView(T.bold(this, Ui.money(cu.due), 22, T.DARK), T.wrap());
            TextView cur = T.semi(this, "ج.م", 11.5f, T.MUTED);
            LinearLayout.LayoutParams cl = T.wrap();
            cl.setMarginStart(T.dp(this, 4));
            cl.bottomMargin = T.dp(this, 4);
            amt.addView(cur, cl);
        } else {
            card.addView(T.chipGreen(this, "مسدد"), T.wrap());
        }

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
        box.addView(T.semi(this, cu.name, 19, T.INK), T.wrap());

        TextView rename = T.button(this, "تعديل الاسم", T.SOFT, T.DARK);
        LinearLayout.LayoutParams rlp = T.wrap();
        rlp.topMargin = T.dp(this, 16);
        rlp.width = MATCH_PARENT;
        box.addView(rename, rlp);

        final android.app.Dialog d = Dlg.sheet(this, box);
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

        TextView del = T.button(this, "امسح العميل", T.WHITE, 0xFFC0392B);
        del.setBackground(T.shapeStroke(T.WHITE, 18, 0xFFE9C9C4, 1.5f, this));
        LinearLayout.LayoutParams dlp = T.wrap();
        dlp.topMargin = T.dp(this, 10);
        dlp.width = MATCH_PARENT;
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
        T.pad(cancel, this, 10, 14, 10, 8);
        LinearLayout.LayoutParams clp = T.wrap();
        clp.topMargin = T.dp(this, 6);
        clp.width = MATCH_PARENT;
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });
    }
}
