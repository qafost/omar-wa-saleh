package com.omaran.saleh;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Pick products on cards: tap the card to add one, tap the badge to take one off. */
public class AddItemsActivity extends Activity {

    private long customerId;
    private String customerName = "";

    private final LinkedHashMap<Long, Integer> qty = new LinkedHashMap<>();
    private final HashMap<Long, Db.Product> byId = new HashMap<>();
    private final HashMap<Long, TextView> badges = new HashMap<>();
    private final HashMap<Long, LinearLayout> cards = new HashMap<>();

    private LinearLayout grid;
    private TextView totalView;
    private TextView button;
    private String query = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        customerId = getIntent().getLongExtra("customer_id", -1);
        customerName = getIntent().getStringExtra("customer_name");
        if (customerName == null) customerName = "";
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);

        LinearLayout top = T.col(this);
        T.pad(top, this, 20, 16, 20, 0);
        page.addView(top, T.fullWrap());

        LinearLayout bar = T.row(this);
        android.widget.ImageView back = W.icon(this, R.drawable.ic_back, T.INK, 26);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(T.dp(this, 40), T.dp(this, 40));
        blp.setMarginEnd(T.dp(this, 4));
        back.setLayoutParams(blp);
        back.setPadding(T.dp(this, 6), T.dp(this, 6), T.dp(this, 6), T.dp(this, 6));
        T.onClick(back, new Runnable() { @Override public void run() { finish(); } });
        bar.addView(back);

        LinearLayout titles = T.col(this);
        bar.addView(titles, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        titles.addView(T.bold(this, customerName + " خد إيه؟", 22, T.INK), T.wrap());
        titles.addView(T.reg(this, "دوس على المنتج يزيد واحد", 12.5f, T.MUTED), T.wrap());
        top.addView(bar, T.fullWrap());

        LinearLayout searchLp = W.searchField(this, "دوّر على منتج", new W.OnText() {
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

        // ---- bottom: total + add to invoice
        LinearLayout bottom = T.row(this);
        bottom.setBackgroundColor(T.WHITE);
        T.pad(bottom, this, 18, 12, 18, 16);

        LinearLayout sum = T.col(this);
        bottom.addView(sum, T.wrap());
        sum.addView(T.reg(this, "الإجمالي", 12, T.MUTED), T.wrap());
        totalView = T.bold(this, "0 ج.م", 22, T.INK);
        LinearLayout.LayoutParams tlp = T.wrap();
        tlp.topMargin = T.dp(this, 2);
        sum.addView(totalView, tlp);

        button = T.button(this, "أضف للفاتورة", T.PRIMARY, T.WHITE);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(0, T.dp(this, 56), 1f);
        btnLp.setMarginStart(T.dp(this, 16));
        bottom.addView(button, btnLp);
        T.onClick(button, new Runnable() { @Override public void run() { save(); } });

        page.addView(bottom, T.fullWrap());
        setContentView(page);
        fill();
    }

    private void fill() {
        grid.removeAllViews();
        badges.clear();
        cards.clear();
        byId.clear();

        List<Db.Product> items = Db.get(this).products(query);
        for (Db.Product p : items) byId.put(p.id, p);

        if (items.isEmpty()) {
            grid.addView(W.emptyCard(this, query.isEmpty()
                    ? "مفيش منتجات لسه.\nضيف منتجات من شاشة المنتجات الأول."
                    : "مفيش منتج بالاسم ده."), T.fullWrap());
            update();
            return;
        }

        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % 2 == 0) {
                row = T.row(this);
                row.setGravity(Gravity.TOP);
                grid.addView(row, T.fullWrap());
            }
            View card = productCard(items.get(i));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
            if (i % 2 == 0) clp.setMarginEnd(T.dp(this, 6));
            else clp.setMarginStart(T.dp(this, 6));
            clp.bottomMargin = T.dp(this, 12);
            row.addView(card, clp);
        }
        if (items.size() % 2 == 1) {
            View pad = new View(this);
            row.addView(pad, new LinearLayout.LayoutParams(0, 1, 1f));
        }
        update();
    }

    private View productCard(final Db.Product p) {
        final LinearLayout card = T.col(this);
        T.pad(card, this, 14, 16, 14, 14);
        card.setMinimumHeight(T.dp(this, 88));
        card.setGravity(Gravity.START);
        card.setBackground(T.shapeStroke(T.WHITE, 20, T.LINE, 1.2f, this));

        TextView name = T.semi(this, p.name, 16.5f, T.INK);
        name.setMaxLines(2);
        card.addView(name, T.wrap());
        card.addView(T.flex(this));

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        card.addView(amt, T.fullWrap());
        amt.addView(T.semi(this, Ui.money(p.price), 16.5f, T.DARK), T.wrap());
        TextView cur = T.semi(this, "ج.م", 11, T.MUTED);
        LinearLayout.LayoutParams cl = T.wrap();
        cl.setMarginStart(T.dp(this, 4));
        amt.addView(cur, cl);

        final TextView badge = T.bold(this, "", 12.5f, T.WHITE);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(T.shape(T.PRIMARY, 9, this));
        T.pad(badge, this, 8, 3, 8, 3);
        badge.setVisibility(View.GONE);

        amt.addView(T.flex(this));
        amt.addView(badge, T.wrap());

        View wrap = card;

        badges.put(p.id, badge);
        cards.put(p.id, card);

        T.onClick(card, new Runnable() {
            @Override public void run() {
                Integer q = qty.get(p.id);
                qty.put(p.id, (q == null ? 0 : q) + 1);
                paint(p.id);
                update();
            }
        });
        T.onClick(badge, new Runnable() {
            @Override public void run() {
                Integer q = qty.get(p.id);
                int v = (q == null ? 0 : q) - 1;
                if (v <= 0) qty.remove(p.id); else qty.put(p.id, v);
                paint(p.id);
                update();
            }
        });
        return wrap;
    }

    private void paint(long productId) {
        Integer q = qty.get(productId);
        int n = q == null ? 0 : q;
        TextView badge = badges.get(productId);
        LinearLayout card = cards.get(productId);
        if (badge != null) {
            badge.setText(n > 0 ? "× " + n : "");
            badge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        }
        if (card != null) {
            card.setBackground(n > 0
                    ? T.shapeStroke(T.SOFT, 20, T.PRIMARY, 2f, this)
                    : T.shapeStroke(T.WHITE, 20, T.LINE, 1.2f, this));
        }
    }

    private void update() {
        long total = 0;
        int count = 0;
        for (Map.Entry<Long, Integer> en : qty.entrySet()) {
            Db.Product p = byId.get(en.getKey());
            if (p == null) continue;
            total += p.price * en.getValue();
            count += en.getValue();
        }
        totalView.setText(Ui.money(total) + " ج.م");
        button.setText(count > 0 ? "أضف للفاتورة · " + count : "أضف للفاتورة");
        button.setAlpha(count > 0 ? 1f : 0.55f);
    }

    private void save() {
        long total = 0;
        int count = 0;
        for (Map.Entry<Long, Integer> en : qty.entrySet()) {
            Db.Product p = byId.get(en.getKey());
            if (p == null) continue;
            total += p.price * en.getValue();
            count += en.getValue();
        }
        if (count == 0) { Dlg.toast(this, "دوس على منتج واحد على الأقل"); return; }
        Db db = Db.get(this);
        for (Map.Entry<Long, Integer> en : qty.entrySet()) {
            Db.Product p = byId.get(en.getKey());
            if (p == null) continue;
            db.addItem(customerId, p.id, p.name, en.getValue(), p.price);
        }
        Dlg.toast(this, "اتضافت للفاتورة · " + Ui.money(total) + " ج.م");
        finish();
    }
}
