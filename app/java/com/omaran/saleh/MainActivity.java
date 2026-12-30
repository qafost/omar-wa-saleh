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

/** Home: the shop's total due, the two main doors, and the latest moves. */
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
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(T.BG);
        sv.setFillViewport(true);

        LinearLayout page = T.col(this);
        page.setBackgroundColor(T.BG);
        sv.addView(page, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));

        // ---- header band
        LinearLayout head = T.col(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setBackground(T.corners(T.PRIMARY, this, 0, 0, 32, 32));
        T.pad(head, this, 24, 24, 24, 30);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo_white_hdr);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        head.addView(logo, new LinearLayout.LayoutParams(T.dp(this, 124), T.dp(this, 99)));

        TextView sub = T.med(this, "دفتر حساب الكشك", 13.5f, 0xD9FFFFFF);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = T.wrap();
        subLp.topMargin = T.dp(this, 12);
        head.addView(sub, subLp);
        page.addView(head, T.fullWrap());

        // ---- body
        LinearLayout body = T.col(this);
        T.pad(body, this, 20, 0, 20, 30);
        page.addView(body, T.fullWrap());

        LinearLayout card = T.col(this);
        card.setBackground(T.shape(T.WHITE, 26, this));
        T.pad(card, this, 22, 20, 22, 20);
        LinearLayout.LayoutParams cardLp = T.fullWrap();
        cardLp.topMargin = T.dp(this, 14);
        body.addView(card, cardLp);

        card.addView(T.semi(this, "إجمالي اللي على العملاء", 13.5f, T.MUTED), T.wrap());

        LinearLayout amtRow = T.row(this);
        amtRow.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams amtLp = T.wrap();
        amtLp.topMargin = T.dp(this, 2);
        card.addView(amtRow, amtLp);
        amtRow.addView(T.bold(this, Ui.money(db.totalDue()), 40, T.INK), T.wrap());
        TextView cur = T.semi(this, "ج.م", 15, T.MUTED);
        LinearLayout.LayoutParams curLp = T.wrap();
        curLp.setMarginStart(T.dp(this, 6));
        curLp.bottomMargin = T.dp(this, 8);
        amtRow.addView(cur, curLp);

        View div = new View(this);
        div.setBackgroundColor(T.LINE);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(MATCH_PARENT, T.dp(this, 1));
        divLp.topMargin = T.dp(this, 14);
        divLp.bottomMargin = T.dp(this, 14);
        card.addView(div, divLp);

        LinearLayout chips = T.row(this);
        card.addView(chips, T.wrap());
        chips.addView(T.chip(this, db.customerCount() + " عميل"), T.wrap());
        LinearLayout.LayoutParams g1 = T.wrap();
        g1.setMarginStart(T.dp(this, 8));
        chips.addView(T.chip(this, db.productCount() + " منتج"), g1);

        // ---- two big doors
        LinearLayout tiles = T.row(this);
        LinearLayout.LayoutParams tilesLp = new LinearLayout.LayoutParams(MATCH_PARENT, T.dp(this, 126));
        tilesLp.topMargin = T.dp(this, 14);
        body.addView(tiles, tilesLp);

        LinearLayout cTile = tile("العملاء", "الحسابات والمتبقي", R.drawable.ic_users, true);
        LinearLayout.LayoutParams t1 = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1f);
        t1.setMarginEnd(T.dp(this, 6));
        tiles.addView(cTile, t1);
        T.onClick(cTile, new Runnable() {
            @Override public void run() { startActivity(new Intent(MainActivity.this, CustomersActivity.class)); }
        });

        LinearLayout pTile = tile("المنتجات", "الأسعار والكتالوج", R.drawable.ic_box, false);
        LinearLayout.LayoutParams t2 = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1f);
        t2.setMarginStart(T.dp(this, 6));
        tiles.addView(pTile, t2);
        T.onClick(pTile, new Runnable() {
            @Override public void run() { startActivity(new Intent(MainActivity.this, ProductsActivity.class)); }
        });

        // ---- latest moves
        TextView sect = T.semi(this, "آخر الحركة", 16, T.INK);
        LinearLayout.LayoutParams sectLp = T.wrap();
        sectLp.topMargin = T.dp(this, 26);
        sectLp.bottomMargin = T.dp(this, 12);
        body.addView(sect, sectLp);

        List<Db.Recent> recents = db.recent(5);
        if (recents.isEmpty()) {
            body.addView(W.emptyCard(this, "مفيش حركة لسه.\nابدأ من العملاء وافتح حساب لأول واحد."), T.fullWrap());
        } else {
            LinearLayout list = T.col(this);
            list.setBackground(T.shape(T.WHITE, 22, this));
            T.pad(list, this, 16, 6, 16, 6);
            body.addView(list, T.fullWrap());
            for (int i = 0; i < recents.size(); i++) {
                if (i > 0) list.addView(T.divider(this, 20));
                list.addView(recentRow(recents.get(i)), T.fullWrap());
            }
        }
        return sv;
    }

    private LinearLayout tile(String title, String caption, int iconRes, boolean filled) {
        LinearLayout t = T.col(this);
        t.setGravity(Gravity.START);
        t.setBackground(filled
                ? T.shape(T.PRIMARY, 24, this)
                : T.shapeStroke(T.WHITE, 24, T.LINE, 1.5f, this));
        T.pad(t, this, 16, 16, 16, 16);
        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setColorFilter(filled ? T.WHITE : T.DARK, PorterDuff.Mode.SRC_IN);
        t.addView(ic, new LinearLayout.LayoutParams(T.dp(this, 26), T.dp(this, 26)));
        t.addView(T.flex(this));
        t.addView(T.semi(this, title, 19, filled ? T.WHITE : T.INK), T.wrap());
        t.addView(T.reg(this, caption, 12, filled ? 0xCCFFFFFF : T.MUTED), T.wrap());
        return t;
    }

    private View recentRow(Db.Recent r) {
        boolean pay = Db.KIND_PAY.equals(r.kind);
        LinearLayout row = T.row(this);
        T.pad(row, this, 0, 14, 0, 14);

        View dot = new View(this);
        dot.setBackground(T.circle(pay ? T.GREEN : T.PRIMARY, this));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(T.dp(this, 8), T.dp(this, 8));
        dotLp.setMarginEnd(T.dp(this, 12));
        row.addView(dot, dotLp);

        LinearLayout col = T.col(this);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        col.addView(T.semi(this, pay ? "دفع لي" : r.name, 16, T.INK), T.wrap());
        col.addView(T.reg(this, r.customer + " · " + Ui.when(r.ts), 12.5f, T.MUTED), T.wrap());

        row.addView(T.semi(this, (pay ? "− " : "") + Ui.money(r.amount) + " ج.م", 16, pay ? T.GREEN : T.DARK), T.wrap());
        return row;
    }
}
