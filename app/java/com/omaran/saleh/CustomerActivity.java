package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
import android.graphics.PorterDuff;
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
        final long total = t[0];
        final long paid = t[1];
        final long due = total - paid;

        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);

        ImageView trash = new ImageView(this);
        trash.setImageResource(R.drawable.ic_trash);
        trash.setColorFilter(T.MUTED, PorterDuff.Mode.SRC_IN);
        trash.setBackground(T.circle(T.SOFT, this));
        trash.setPadding(T.dp(this, 9), T.dp(this, 9), T.dp(this, 9), T.dp(this, 9));
        trash.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 36), T.dp(this, 36)));
        trash.setClickable(true);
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
        page.addView(W.topBar(this, cu.name, trash), T.fullWrap());

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body = T.col(this);
        T.pad(body, this, 24, 0, 24, 0);
        sv.addView(body, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));

        // ---- the number
        LinearLayout big = T.col(this);
        big.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams bigLp = T.fullWrap();
        bigLp.topMargin = T.dp(this, 26);
        body.addView(big, bigLp);
        big.addView(T.med(this, "الفاضل عليه", 12.5f, T.MUTED), T.wrap());

        String money = Ui.money(due);
        TextView num = T.moneyBig(this, money, bigSize(money), 0.24f, T.INK, T.MUTED);
        LinearLayout.LayoutParams arlp = T.wrap();
        arlp.topMargin = T.dp(this, 6);
        big.addView(num, arlp);

        // ---- two small figures
        LinearLayout stats = T.row(this);
        stats.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stlp = T.fullWrap();
        stlp.topMargin = T.dp(this, 18);
        body.addView(stats, stlp);
        stats.addView(stat("الحساب", Ui.money(total) + " ج.م", T.INK));
        stats.addView(T.gap(this, 18));
        stats.addView(stat("دفع", Ui.money(paid) + " ج.م", paid > 0 ? T.GREEN : T.MUTED));

        // ---- ledger
        LinearLayout head = W.section(this, "كشف الحساب", null, null);
        LinearLayout.LayoutParams hlp = T.fullWrap();
        hlp.topMargin = T.dp(this, 26);
        body.addView(head, hlp);

        List<Db.Entry> entries = db.entries(id);
        if (entries.isEmpty()) {
            LinearLayout.LayoutParams elp = T.fullWrap();
            elp.topMargin = T.dp(this, 10);
            body.addView(W.emptyCard(this, "مفيش حركات لسه.\nدوس «خد إيه؟» وسجّل اللي خده."), elp);
        } else {
            for (int i = 0; i < entries.size(); i++) {
                body.addView(entryRow(entries.get(i)), T.fullWrap());
                body.addView(T.hairline(this));
            }
        }

        body.addView(T.spacer(this, 24), T.wrap());

        // ---- actions
        LinearLayout bottom = T.row(this);
        bottom.setBackgroundColor(T.WHITE);
        T.pad(bottom, this, 18, 12, 18, 18);

        TextView took = T.capsule(this, "خد إيه؟", true, 56);
        bottom.addView(took, new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.12f));
        T.onClick(took, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(CustomerActivity.this, AddItemsActivity.class);
                i.putExtra("customer_id", id);
                i.putExtra("customer_name", cu.name);
                startActivity(i);
            }
        });

        TextView pay = T.capsule(this, "دفع", false, 56);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1f);
        plp.setMarginStart(T.dp(this, 12));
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

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(MATCH_PARENT, T.dp(this, 56 + 12 + 18));
        page.addView(bottom, blp);
        return page;
    }

    private float bigSize(String money) {
        int n = money.length();
        if (n <= 3) return 64;
        if (n == 4) return 54;
        if (n == 5) return 46;
        if (n == 6) return 40;
        return 34;
    }

    private View stat(String label, String value, int color) {
        LinearLayout box = T.row(this);
        box.setGravity(Gravity.BOTTOM);
        box.addView(T.reg(this, label + " ", 12, T.MUTED), T.wrap());
        box.addView(T.semi(this, value, 13, color), T.wrap());
        return box;
    }

    private View entryRow(final Db.Entry e) {
        final boolean isPay = Db.KIND_PAY.equals(e.kind);
        LinearLayout row = T.row(this);
        T.pad(row, this, 0, 14, 0, 14);

        LinearLayout col = T.col(this);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        TextView nm = T.semi(this, isPay ? "دفع لي" : e.name, 14, isPay ? T.GREEN : T.INK);
        W.ellipsize(nm);
        col.addView(nm, T.wrap());
        String sub = isPay
                ? Ui.when(e.ts)
                : Ui.money(e.unitPrice) + " ج.م × " + e.qty + " · " + Ui.when(e.ts);
        col.addView(T.reg(this, sub, 11, T.MUTED2), T.wrap());

        row.addView(T.semi(this, (isPay ? "− " : "") + Ui.money(e.amount) + " ج.م", 14, isPay ? T.GREEN : T.DARK), T.wrap());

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
