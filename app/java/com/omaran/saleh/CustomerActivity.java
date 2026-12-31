package com.omaran.saleh;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** One customer: the balance, the two actions and everything he took, day by day. */
public class CustomerActivity extends Activity {

    private long id;
    private LinearLayout column;
    private Db.Customer cu;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getLongExtra("customer_id", -1);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        cu = Db.get(this).customer(id);
        if (cu == null) { finish(); return; }

        column = T.col(this);
        column.setBackgroundColor(T.BG);
        setContentView(W.page(this, column, W.TAB_CUSTOMERS, null));
    }

    @Override protected void onResume() {
        super.onResume();
        cu = Db.get(this).customer(id);
        if (cu == null) { finish(); return; }
        render();
    }

    private void render() {
        Db db = Db.get(this);
        column.removeAllViews();
        column.addView(W.header(this, true), T.fullWrap());

        long[] t = db.totals(id);
        final long due = t[0] - t[1];
        Db.Customer fresh = null;
        for (Db.Customer c : db.customers("")) if (c.id == id) fresh = c;
        int days = fresh == null ? 0 : fresh.days;
        long lastAt = fresh == null ? 0 : fresh.lastAt;

        LinearLayout hero = T.row(this);
        T.pad(hero, this, 20, 14, 20, 0);
        hero.addView(T.avatar(this, cu.name, 42));

        LinearLayout tx = T.col(this);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        tlp.setMarginStart(T.dp(this, 11));
        hero.addView(tx, tlp);
        TextView name = T.bold(this, cu.name, 20, T.INK);
        name.setLetterSpacing(-0.02f);
        W.ellipsize(name);
        tx.addView(name, T.fullWrap());
        tx.addView(T.reg(this, (due > 0 ? "بقاله " + Ui.daysWord(days) + " · " : "")
                + "آخر حركة " + Ui.ago(lastAt), 11.5f, T.MUTED), T.wrap());

        TextView menu = T.semi(this, "تعديل", 11.5f, T.PRIMARY);
        menu.setBackground(T.shape(T.TAB_BG, 14, this));
        T.pad(menu, this, 12, 7, 12, 7);
        menu.setClickable(true);
        hero.addView(menu, T.wrap());
        T.onClick(menu, new Runnable() {
            @Override public void run() {
                Dlg.customerMenu(CustomerActivity.this, cu, new Dlg.Done() {
                    @Override public void run() { render(); }
                });
            }
        });
        column.addView(hero, T.fullWrap());

        LinearLayout big = T.col(this);
        big.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams blp = T.fullWrap();
        blp.topMargin = T.dp(this, 22);
        column.addView(big, blp);
        TextView k = T.med(this, "الفاضل عليه", 12, T.MUTED);
        k.setGravity(Gravity.CENTER);
        big.addView(k, T.wrap());
        TextView amount = T.moneyBig(this, Ui.money(due), 70, 0.2f, due > 0 ? T.INK : 0xFFB6C2CD, T.MUTED);
        LinearLayout.LayoutParams alp = T.wrap();
        alp.topMargin = T.dp(this, 2);
        big.addView(amount, alp);

        LinearLayout acts = T.row(this);
        T.pad(acts, this, 20, 22, 20, 0);
        TextView addMore = T.capsule(this, "يزود عليه حاجة", true, 52);
        addMore.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14.5f);
        acts.addView(addMore, new LinearLayout.LayoutParams(0, T.dp(this, 52), 1.15f));
        TextView pay = T.capsule(this, "عايز يدفع", false, 52);
        pay.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14.5f);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, T.dp(this, 52), 1f);
        plp.setMarginStart(T.dp(this, 12));
        acts.addView(pay, plp);
        column.addView(acts, T.fullWrap());
        T.onClick(addMore, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(CustomerActivity.this, AddItemsActivity.class);
                i.putExtra("customer_id", id);
                i.putExtra("customer_name", cu.name);
                startActivity(i);
            }
        });
        T.onClick(pay, new Runnable() {
            @Override public void run() {
                if (due <= 0) { Dlg.toast(CustomerActivity.this, "مفيش حاجة عليه"); return; }
                Dlg.pay(CustomerActivity.this, cu, due, new Dlg.Done() {
                    @Override public void run() { render(); }
                });
            }
        });

        List<Db.Entry> entries = db.entries(id);
        if (entries.isEmpty()) {
            LinearLayout.LayoutParams elp = T.fullWrap();
            elp.topMargin = T.dp(this, 20);
            elp.setMarginStart(T.dp(this, 20));
            elp.setMarginEnd(T.dp(this, 20));
            column.addView(W.emptyCard(this, "لسه مأخدش حاجة."), elp);
            W.barRoom(this, column);
            return;
        }

        long group = -1;
        for (int i = 0; i < entries.size(); i++) {
            Db.Entry e = entries.get(i);
            long day = Ui.dayStart(e.ts);
            if (day != group) {
                if (group != -1) column.addView(T.spacer(this, 6), T.wrap());
                column.addView(dayHead(entries, day), T.fullWrap());
                group = day;
            }
            column.addView(entryRow(e), T.fullWrap());
        }
        W.barRoom(this, column);
    }

    private View dayHead(List<Db.Entry> all, long day) {
        long taken = 0, paid = 0;
        for (Db.Entry e : all) {
            if (Ui.dayStart(e.ts) != day) continue;
            if (Db.KIND_ITEM.equals(e.kind)) taken += e.amount;
            else if (Db.KIND_PAY.equals(e.kind)) paid += e.amount;
        }
        LinearLayout row = T.row(this);
        T.pad(row, this, 20, 18, 20, 6);
        row.addView(T.semi(this, Ui.dayLabel(day), 12.5f, T.DARK), T.wrap());
        row.addView(T.flex(this));
        StringBuilder sb = new StringBuilder();
        if (taken > 0) sb.append("واخد ").append(Ui.money(taken));
        if (paid > 0) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append("دفع ").append(Ui.money(paid));
        }
        row.addView(T.reg(this, sb.toString(), 11, T.MUTED2), T.wrap());
        return row;
    }

    private View entryRow(final Db.Entry e) {
        LinearLayout row = T.row(this);
        T.pad(row, this, 20, 13, 20, 13);
        row.setBackgroundColor(T.WHITE);
        row.setClickable(true);
        T.onLongClick(row, new Runnable() {
            @Override public void run() {
                Dlg.confirm(CustomerActivity.this, "امسح الحركة",
                        "أمسح «" + label(e) + "»؟ الحساب هيتظبط لوحده.", "امسح", new Dlg.Done() {
                            @Override public void run() {
                                Db.get(CustomerActivity.this).deleteEntry(e.id);
                                render();
                            }
                        });
            }
        });

        if (Db.KIND_NOTE.equals(e.kind)) {
            LinearLayout box = T.col(this);
            box.setBackground(T.shape(T.SOFT, 14, this));
            T.pad(box, this, 12, 9, 12, 9);
            row.addView(box, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
            box.addView(T.semi(this, "ملاحظة", 10.5f, T.DARK), T.wrap());
            TextView note = T.reg(this, e.note == null ? "" : e.note, 12.5f, 0xFF5C6B7A);
            LinearLayout.LayoutParams nlp = T.wrap();
            nlp.topMargin = T.dp(this, 2);
            box.addView(note, nlp);
            return row;
        }

        LinearLayout tx = T.col(this);
        row.addView(tx, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        TextView name = T.semi(this, label(e), 13.5f, T.INK);
        W.ellipsize(name);
        tx.addView(name, T.fullWrap());
        LinearLayout.LayoutParams mlp = T.wrap();
        mlp.topMargin = T.dp(this, 3);
        tx.addView(T.reg(this, Ui.time(e.ts), 10.5f, T.MUTED2), mlp);

        boolean pay = Db.KIND_PAY.equals(e.kind);
        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        amt.addView(T.bold(this, (pay ? "− " : "") + Ui.money(e.amount), 15, pay ? T.GREEN : T.INK), T.wrap());
        TextView cur = T.semi(this, "ج.م", 9.5f, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 3));
        amt.addView(cur, cl);
        row.addView(amt, T.wrap());
        return row;
    }

    private static String label(Db.Entry e) {
        if (Db.KIND_PAY.equals(e.kind)) return "دفع لي";
        String n = e.name == null ? "" : e.name;
        return e.qty > 1 ? n + " × " + e.qty : n;
    }
}
