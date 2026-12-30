package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** One customer: what he owes, his ledger, and the two actions. */
public class CustomerActivity extends Activity {

    private long id;
    private Db.Customer cu;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getLongExtra("customer_id", -1);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    @Override protected void onResume() {
        super.onResume();
        cu = Db.get(this).customer(id);
        if (cu == null) { finish(); return; }
        setContentView(build());
    }

    private View build() {
        final Db db = Db.get(this);
        long[] t = db.totals(id);
        long total = t[0];
        long paid = t[1];
        long due = total - paid;

        // ---- band
        LinearLayout head = T.col(this);
        head.setBackground(T.corners(T.PRIMARY, this, 0, 0, 32, 32));
        T.pad(head, this, 22, 16, 22, 26);

        LinearLayout bar = T.row(this);
        ImageView back = W.icon(this, R.drawable.ic_back, T.WHITE, 26);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(T.dp(this, 40), T.dp(this, 40));
        back.setLayoutParams(blp);
        back.setPadding(T.dp(this, 6), T.dp(this, 6), T.dp(this, 6), T.dp(this, 6));
        T.onClick(back, new Runnable() { @Override public void run() { finish(); } });
        bar.addView(back);
        bar.addView(T.flex(this));
        ImageView trash = W.icon(this, R.drawable.ic_trash, 0xD9FFFFFF, 24);
        bar.addView(trash);
        T.onClick(trash, new Runnable() {
            @Override public void run() {
                Dlg.confirm(CustomerActivity.this, "امسح العميل",
                        "أمسح «" + cu.name + "» وكل حركاته؟", "امسح", new Dlg.Done() {
                            @Override public void run() {
                                Db.get(CustomerActivity.this).deleteCustomer(id);
                                finish();
                            }
                        });
            }
        });
        head.addView(bar, T.fullWrap());

        LinearLayout nameLp = T.row(this);
        LinearLayout.LayoutParams nlp = T.fullWrap();
        nlp.topMargin = T.dp(this, 4);
        head.addView(nameLp, nlp);
        nameLp.addView(T.semi(this, cu.name, 26, T.WHITE), T.wrap());

        TextView cap = T.med(this, "الفاضل عليه", 13, 0xCCFFFFFF);
        LinearLayout.LayoutParams clp = T.wrap();
        clp.topMargin = T.dp(this, 16);
        head.addView(cap, clp);

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        head.addView(amt, T.wrap());
        amt.addView(T.bold(this, Ui.money(due), 38, T.WHITE), T.wrap());
        TextView cur = T.semi(this, "ج.م", 15, 0xD9FFFFFF);
        LinearLayout.LayoutParams curlp = T.wrap();
        curlp.setMarginStart(T.dp(this, 6));
        curlp.bottomMargin = T.dp(this, 7);
        amt.addView(cur, curlp);

        // ---- body
        LinearLayout body = T.col(this);
        T.pad(body, this, 18, 0, 18, 26);

        LinearLayout stats = T.row(this);
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 14);
        body.addView(stats, slp);

        LinearLayout s1 = stat("الحساب", Ui.money(total) + " ج.م", T.INK);
        LinearLayout.LayoutParams s1lp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        s1lp.setMarginEnd(T.dp(this, 5));
        stats.addView(s1, s1lp);

        LinearLayout s2 = stat("دفع", Ui.money(paid) + " ج.م", paid > 0 ? T.GREEN : T.INK);
        LinearLayout.LayoutParams s2lp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        s2lp.setMarginStart(T.dp(this, 5));
        stats.addView(s2, s2lp);

        // ---- ledger
        List<Db.Entry> entries = db.entries(id);
        LinearLayout head2 = T.row(this);
        LinearLayout.LayoutParams h2lp = T.fullWrap();
        h2lp.topMargin = T.dp(this, 24);
        h2lp.bottomMargin = T.dp(this, 12);
        body.addView(head2, h2lp);
        head2.addView(T.semi(this, "كشف الحساب", 16, T.INK), T.wrap());
        head2.addView(T.flex(this));
        head2.addView(T.chip(this, entries.size() + " حركة"), T.wrap());

        if (entries.isEmpty()) {
            body.addView(W.emptyCard(this, "مفيش حركات لسه.\nاضغط «خد إيه؟» وسجّل اللي خده."), T.fullWrap());
        } else {
            LinearLayout card = T.col(this);
            card.setBackground(T.shape(T.WHITE, 22, this));
            T.pad(card, this, 16, 6, 16, 6);
            body.addView(card, T.fullWrap());
            for (int i = 0; i < entries.size(); i++) {
                if (i > 0) card.addView(T.divider(this, 20));
                card.addView(entryRow(entries.get(i)), T.fullWrap());
            }
        }

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(T.BG);
        sv.setFillViewport(true);
        sv.addView(body, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));

        LinearLayout page2 = T.col(this);
        page2.setBackgroundColor(T.BG);
        page2.addView(head, T.fullWrap());
        page2.addView(sv, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));

        // ---- actions
        LinearLayout bottom = T.row(this);
        bottom.setBackgroundColor(T.WHITE);
        T.pad(bottom, this, 18, 12, 18, 16);

        TextView took = T.button(this, "خد إيه؟", T.PRIMARY, T.WHITE);
        bottom.addView(took, new LinearLayout.LayoutParams(0, T.dp(this, 56), 1f));
        T.onClick(took, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(CustomerActivity.this, AddItemsActivity.class);
                i.putExtra("customer_id", id);
                i.putExtra("customer_name", cu.name);
                startActivity(i);
            }
        });

        TextView pay = T.button(this, "دفع", T.WHITE, T.DARK);
        pay.setBackground(T.shapeStroke(T.WHITE, 18, T.PRIMARY, 1.8f, this));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, T.dp(this, 56), 0.72f);
        plp.setMarginStart(T.dp(this, 10));
        bottom.addView(pay, plp);
        T.onClick(pay, new Runnable() {
            @Override public void run() {
                long[] tt = Db.get(CustomerActivity.this).totals(id);
                final long d = tt[0] - tt[1];
                if (d <= 0) { Dlg.toast(CustomerActivity.this, "مفيش حاجة عليه"); return; }
                Dlg.pay(CustomerActivity.this, cu, d, new Dlg.Done() {
                    @Override public void run() {
                        cu = Db.get(CustomerActivity.this).customer(id);
                        setContentView(build());
                    }
                });
            }
        });
        page2.addView(bottom, T.fullWrap());
        return page2;
    }

    private LinearLayout stat(String label, String value, int valueColor) {
        LinearLayout box = T.col(this);
        box.setBackground(T.shape(T.WHITE, 20, this));
        T.pad(box, this, 16, 14, 16, 14);
        box.addView(T.reg(this, label, 12, T.MUTED), T.wrap());
        LinearLayout.LayoutParams vlp = T.wrap();
        vlp.topMargin = T.dp(this, 4);
        box.addView(T.semi(this, value, 19, valueColor), vlp);
        return box;
    }

    private View entryRow(final Db.Entry e) {
        final boolean isPay = Db.KIND_PAY.equals(e.kind);
        LinearLayout row = T.row(this);
        T.pad(row, this, 0, 14, 0, 14);

        View dot = new View(this);
        dot.setBackground(T.circle(isPay ? T.GREEN : T.PRIMARY, this));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(T.dp(this, 8), T.dp(this, 8));
        dotLp.setMarginEnd(T.dp(this, 12));
        row.addView(dot, dotLp);

        LinearLayout col = T.col(this);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        col.addView(T.semi(this, isPay ? "دفع لي" : e.name, 16, isPay ? T.GREEN : T.INK), T.wrap());
        String sub = isPay
                ? Ui.when(e.ts)
                : Ui.money(e.unitPrice) + " ج.م × " + e.qty + " · " + Ui.when(e.ts);
        col.addView(T.reg(this, sub, 12.5f, T.MUTED), T.wrap());

        row.addView(T.semi(this, (isPay ? "− " : "") + Ui.money(e.amount) + " ج.م", 16, isPay ? T.GREEN : T.DARK), T.wrap());

        T.onLongClick(row, new Runnable() {
            @Override public void run() {
                Dlg.confirm(CustomerActivity.this, "امسح الحركة", "أمسح الحركة دي من الكشف؟", "امسح", new Dlg.Done() {
                    @Override public void run() {
                        Db.get(CustomerActivity.this).deleteEntry(e.id);
                        setContentView(build());
                    }
                });
            }
        });
        return row;
    }
}
