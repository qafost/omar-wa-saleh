package com.omaran.saleh;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Day close: one card per customer with what he took, what he paid and a note. */
public class DayCloseActivity extends Activity {

    private LinearLayout column;
    private LinearLayout body;
    private TextView sub;
    private TextView dateLabel;
    private long day = Ui.dayStart(System.currentTimeMillis());

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        column = T.col(this);
        column.setBackgroundColor(T.BG);
        column.addView(W.header(this, false), T.fullWrap());

        LinearLayout chip = T.row(this);
        chip.setBackground(T.shape(T.SOFT2, 16, this));
        T.pad(chip, this, 10, 0, 6, 0);

        TextView prev = T.semi(this, "›", 17, T.DARK);
        T.pad(prev, this, 8, 2, 8, 2);
        prev.setClickable(true);
        chip.addView(prev, T.wrap());
        T.onClick(prev, new Runnable() {
            @Override public void run() { day -= Ui.DAY; fill(); }
        });

        dateLabel = T.semi(this, "", 11.5f, T.DARK);
        chip.addView(dateLabel, T.wrap());

        final TextView next = T.semi(this, "‹", 17, T.DARK);
        T.pad(next, this, 8, 2, 8, 2);
        next.setClickable(true);
        chip.addView(next, T.wrap());
        T.onClick(next, new Runnable() {
            @Override public void run() {
                long today = Ui.dayStart(System.currentTimeMillis());
                if (day >= today) return;
                day += Ui.DAY;
                if (day > today) day = today;
                fill();
            }
        });

        column.addView(W.titleBlock(this, "تقفيل اليومية", " ", chip), T.fullWrap());
        sub = (TextView) ((LinearLayout) ((LinearLayout) column.getChildAt(1)).getChildAt(0)).getChildAt(1);

        body = T.col(this);
        T.pad(body, this, 20, 0, 20, 0);
        column.addView(body, T.fullWrap());
        W.barRoom(this, column);

        setContentView(W.page(this, column, W.TAB_DAYCLOSE, new Runnable() {
            @Override public void run() {
                Dlg.pickCustomer(DayCloseActivity.this, "إضافة على عميل", Dlg.PICK_FLOW, new Dlg.Done() {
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
        long start = day;
        long end = day + Ui.DAY;
        Db db = Db.get(this);
        List<Db.DayRow> rows = db.dayClose(start, end);
        long[] totals = db.dayTotals(start, end);
        int moves = 0;
        for (Db.DayRow r : rows) if (r.items != null) moves++;

        dateLabel.setText(Ui.dayLabel(day) + " " + Ui.date(day));
        sub.setText(Ui.plural(rows.size(), "عميل واحد", "عميلين", "%d عملاء") + " · "
                + Ui.plural(moves, "حركة واحدة", "حركتين", "%d حركات"));

        body.removeAllViews();

        LinearLayout stats = T.row(this);
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 14);
        body.addView(stats, slp);
        stats.addView(stat("واخدين النهاردة", Ui.money(totals[0]), T.INK), weight(1f, 0));
        stats.addView(stat("اتحصل", Ui.money(totals[1]), T.GREEN), weight(1f, 10));
        stats.addView(stat("الباقي", Ui.money(totals[0] - totals[1]), T.INK), weight(1f, 10));

        if (rows.isEmpty()) {
            LinearLayout.LayoutParams elp = T.fullWrap();
            elp.topMargin = T.dp(this, 16);
            body.addView(W.emptyCard(this, "مفيش حركات في اليوم ده."), elp);
            return;
        }

        for (Db.DayRow r : rows) {
            LinearLayout.LayoutParams clp = T.fullWrap();
            clp.topMargin = T.dp(this, 12);
            body.addView(card(r), clp);
        }
    }

    private LinearLayout.LayoutParams weight(float w, float start) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, w);
        if (start > 0) lp.setMarginStart(T.dp(this, start));
        return lp;
    }

    private View stat(String label, String value, int color) {
        LinearLayout box = T.col(this);
        box.setBackground(T.shape(T.SOFT, 16, this));
        T.pad(box, this, 12, 12, 12, 13);
        box.addView(T.reg(this, label, 10.5f, T.MUTED), T.wrap());

        LinearLayout amt = T.row(this);
        amt.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams alp = T.wrap();
        alp.topMargin = T.dp(this, 6);
        box.addView(amt, alp);
        amt.addView(T.bold(this, value, 19, color), T.wrap());
        TextView cur = T.semi(this, "ج.م", 9.5f, T.MUTED);
        LinearLayout.LayoutParams clp = T.wrap();
        clp.setMarginStart(T.dp(this, 3));
        amt.addView(cur, clp);
        return box;
    }

    private View card(final Db.DayRow r) {
        LinearLayout card = T.col(this);
        card.setBackground(T.shapeStroke(T.WHITE, 20, 0xFFE9F0F6, 1.2f, this));
        T.pad(card, this, 14, 14, 14, 14);

        LinearLayout head = T.row(this);
        card.addView(head, T.fullWrap());
        TextView name = T.semi(this, r.customer, 14.5f, T.INK);
        W.ellipsize(name);
        head.addView(name, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));

        LinearLayout rem = T.row(this);
        rem.setGravity(Gravity.BOTTOM);
        head.addView(rem, T.wrap());
        rem.addView(T.bold(this, Ui.money(r.due), 14, r.due > 0 ? T.DARK : 0xFFB6C2CD), T.wrap());
        TextView cur = T.semi(this, "باقي عليه", 9.5f, T.MUTED);
        LinearLayout.LayoutParams clp = T.wrap();
        clp.setMarginStart(T.dp(this, 4));
        rem.addView(cur, clp);

        if (r.items != null) card.addView(line("واخد", r.items, T.INK));
        if (r.firstTs > 0) card.addView(line("اليوم", Ui.dayLabel(r.firstTs) + " · " + Ui.time(r.firstTs), T.INK));
        if (r.items != null) card.addView(line("الحساب", Ui.money(r.total) + " ج.م", T.INK));
        card.addView(line("دفع", Ui.money(r.paid) + " ج.م", r.paid > 0 ? T.GREEN : T.MUTED));

        LinearLayout note = T.col(this);
        note.setBackground(T.shape(T.SOFT, 12, this));
        T.pad(note, this, 10, 8, 10, 8);
        LinearLayout.LayoutParams nlp = T.fullWrap();
        nlp.topMargin = T.dp(this, 10);
        card.addView(note, nlp);
        note.setClickable(true);

        boolean has = r.note != null && r.note.trim().length() > 0;
        TextView noteText = T.reg(this, has ? "ملاحظة: " + r.note : "+ اكتب ملاحظة", 11.5f, has ? 0xFF5C6B7A : T.MUTED2);
        note.addView(noteText, T.fullWrap());
        T.onClick(note, new Runnable() {
            @Override public void run() {
                Dlg.note(DayCloseActivity.this, r.customerId, day, r.note, new Dlg.Done() {
                    @Override public void run() { fill(); }
                });
            }
        });
        return card;
    }

    private View line(String label, String value, int color) {
        LinearLayout row = T.row(this);
        LinearLayout.LayoutParams rlp = T.fullWrap();
        rlp.topMargin = T.dp(this, 9);
        row.setLayoutParams(rlp);
        TextView l = T.reg(this, label, 12, 0xFF5C6B7A);
        row.addView(l, T.wrap());
        row.addView(T.flex(this));
        TextView v = T.semi(this, value, 12, color);
        v.setGravity(Gravity.END);
        row.addView(v, T.wrap());
        LinearLayout wrap = T.col(this);
        wrap.addView(row, T.fullWrap());
        return wrap;
    }

    @Override public void onBackPressed() {
        moveTaskToBack(true);
    }
}
