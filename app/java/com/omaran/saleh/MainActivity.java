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
import android.widget.TextView;

import java.util.List;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Home: one big number, the two doors, the customers and the latest moves. */
public class MainActivity extends Activity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(build());
    }

    @Override protected void onResume() {
        super.onResume();
        setContentView(build());
    }

    private View build() {
        final Db db = Db.get(this);
        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);

        page.addView(W.homeHeader(this, "أهلاً يا محمد"), T.fullWrap());

        // ---- the one big number
        LinearLayout big = T.col(this);
        big.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams bigLp = T.fullWrap();
        bigLp.topMargin = T.dp(this, 30);
        page.addView(big, bigLp);

        big.addView(T.med(this, "إجمالي اللي على العملاء", 12.5f, T.MUTED), T.wrap());

        String total = Ui.money(db.totalDue());
        TextView num = T.moneyBig(this, total, bigSize(total), 0.18f, T.INK, T.MUTED);
        LinearLayout.LayoutParams arlp = T.wrap();
        arlp.topMargin = T.dp(this, 6);
        big.addView(num, arlp);

        int count = db.customerCount();
        big.addView(T.reg(this, count == 1 ? "على عميل واحد" : "على " + count + " عملاء", 12, T.MUTED2), T.wrap());

        // ---- two doors
        LinearLayout acts = T.row(this);
        LinearLayout.LayoutParams actsLp = new LinearLayout.LayoutParams(MATCH_PARENT, T.dp(this, 54));
        actsLp.topMargin = T.dp(this, 26);
        actsLp.leftMargin = T.dp(this, 24);
        actsLp.rightMargin = T.dp(this, 24);
        page.addView(acts, actsLp);

        TextView took = T.capsule(this, "خد إيه؟", true, 54);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1.12f);
        acts.addView(took, tlp);
        T.onClick(took, new Runnable() {
            @Override public void run() { Dlg.pickCustomer(MainActivity.this, "خد إيه؟", Dlg.PICK_ITEM, null); }
        });

        TextView pay = T.capsule(this, "دفع", false, 54);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1f);
        plp.setMarginStart(T.dp(this, 12));
        acts.addView(pay, plp);
        T.onClick(pay, new Runnable() {
            @Override public void run() { Dlg.pickCustomer(MainActivity.this, "دفع", Dlg.PICK_PAY, null); }
        });

        // ---- customers
        LinearLayout sec = W.section(this, "العملاء", "الكل", new Runnable() {
            @Override public void run() {
                startActivity(new Intent(MainActivity.this, CustomersActivity.class));
            }
        });
        LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        secLp.topMargin = T.dp(this, 26);
        secLp.leftMargin = T.dp(this, 24);
        secLp.rightMargin = T.dp(this, 24);
        page.addView(sec, secLp);

        List<Db.Customer> customers = db.customers("");
        LinearLayout cards = T.row(this);
        cards.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        clp.topMargin = T.dp(this, 12);
        clp.leftMargin = T.dp(this, 24);
        clp.rightMargin = T.dp(this, 24);
        page.addView(cards, clp);

        if (customers.isEmpty()) {
            cards.addView(W.emptyCard(this, "مفيش عملاء لسه.\nدوس على الزرار اللي تحت وضيف أول عميل."), T.fullWrap());
        } else {
            int shown = Math.min(3, customers.size());
            for (int i = 0; i < shown; i++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
                if (i > 0) lp.setMarginStart(T.dp(this, 12));
                cards.addView(customerCard(customers.get(i)), lp);
            }
        }

        // ---- latest moves
        LinearLayout lh = W.section(this, "آخر الحركة", null, null);
        lh.addView(T.reg(this, "النهاردة", 11.5f, T.MUTED2), T.wrap());
        LinearLayout.LayoutParams lhlp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        lhlp.topMargin = T.dp(this, 24);
        lhlp.leftMargin = T.dp(this, 24);
        lhlp.rightMargin = T.dp(this, 24);
        page.addView(lh, lhlp);

        LinearLayout list = T.col(this);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        listLp.leftMargin = T.dp(this, 24);
        listLp.rightMargin = T.dp(this, 24);
        page.addView(list, listLp);

        List<Db.Recent> recents = db.recent(4);
        if (recents.isEmpty()) {
            LinearLayout.LayoutParams elp = T.fullWrap();
            elp.topMargin = T.dp(this, 10);
            list.addView(W.emptyCard(this, "مفيش حركة لسه.\nسجّل أول حاجة خدها عميل."), elp);
        } else {
            for (int i = 0; i < recents.size(); i++) {
                list.addView(recentRow(recents.get(i)), T.fullWrap());
                list.addView(T.hairline(this));
            }
        }

        W.barRoom(this, page);

        return W.page(this, page, W.TAB_HOME, new Runnable() {
            @Override public void run() {
                Dlg.pickCustomer(MainActivity.this, "إضافة على عميل", Dlg.PICK_FLOW, null);
            }
        });
    }

    private float bigSize(String money) {
        int n = money.length();
        if (n <= 3) return 84;
        if (n == 4) return 66;
        if (n == 5) return 54;
        if (n == 6) return 46;
        return 38;
    }

    private View customerCard(final Db.Customer cu) {
        LinearLayout card = T.col(this);
        card.setBackground(T.shape(T.SOFT, 20, this));
        T.pad(card, this, 14, 14, 14, 14);

        card.addView(T.avatar(this, cu.name, 30), T.wrap());

        TextView name = T.semi(this, cu.name, 12.5f, T.INK);
        W.ellipsize(name);
        LinearLayout.LayoutParams nlp = T.fullWrap();
        nlp.topMargin = T.dp(this, 10);
        card.addView(name, nlp);

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams al = T.wrap();
        al.topMargin = T.dp(this, 4);
        card.addView(amt, al);
        amt.addView(T.bold(this, Ui.money(cu.due), 17, cu.due > 0 ? T.DARK : 0xFFB6C2CD), T.wrap());
        TextView cur = T.semi(this, "ج.م", 10.5f, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 3));
        amt.addView(cur, cl);

        T.onClick(card, new Runnable() {
            @Override public void run() {
                Intent i = new Intent(MainActivity.this, CustomerActivity.class);
                i.putExtra("customer_id", cu.id);
                startActivity(i);
            }
        });
        return card;
    }

    private View recentRow(Db.Recent r) {
        final boolean pay = Db.KIND_PAY.equals(r.kind);
        LinearLayout row = T.row(this);
        T.pad(row, this, 0, 14, 0, 14);

        ImageView ic = new ImageView(this);
        ic.setImageResource(pay ? R.drawable.ic_minus : R.drawable.ic_plus);
        ic.setColorFilter(pay ? T.GREEN : T.PRIMARY, PorterDuff.Mode.SRC_IN);
        ic.setBackground(T.circle(T.SOFT2, this));
        ic.setPadding(T.dp(this, 9), T.dp(this, 9), T.dp(this, 9), T.dp(this, 9));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(T.dp(this, 32), T.dp(this, 32));
        ilp.setMarginEnd(T.dp(this, 12));
        row.addView(ic, ilp);

        LinearLayout col = T.col(this);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        TextView nm = T.semi(this, pay ? "دفع لي" : r.name, 14, pay ? T.GREEN : T.INK);
        W.ellipsize(nm);
        col.addView(nm, T.wrap());
        col.addView(T.reg(this, r.customer + " · " + Ui.when(r.ts), 11, T.MUTED2), T.wrap());

        row.addView(T.semi(this, (pay ? "− " : "") + Ui.money(r.amount) + " ج.م", 14, pay ? T.GREEN : T.DARK), T.wrap());
        return row;
    }
}
