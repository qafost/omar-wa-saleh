package com.omaran.saleh;

import android.app.Activity;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/**
 * Day close: the money still open at the end of a day. One box per customer, tap to open the
 * whole ledger (day by day: what he took, what he paid, what is left) and register a payment.
 */
public class DayCloseActivity extends Activity {

    private LinearLayout column;
    private LinearLayout body;
    private TextView sub;
    private TextView dateLabel;
    private long day = Ui.dayStart(System.currentTimeMillis());
    private long openId = -1;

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
            @Override public void run() { day -= Ui.DAY; openId = -1; fill(); }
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
                openId = -1;
                fill();
            }
        });

        column.addView(W.titleBlock(this, "تقفيل اليومية", " ", chip), T.fullWrap());
        sub = (TextView) ((LinearLayout) ((LinearLayout) column.getChildAt(1)).getChildAt(0)).getChildAt(1);

        body = T.col(this);
        T.pad(body, this, 20, 0, 20, 0);
        column.addView(body, T.fullWrap());
        W.barRoom(this, column);

        setContentView(W.page(this, column, W.TAB_DAYCLOSE));
    }

    @Override protected void onResume() {
        super.onResume();
        fill();
    }

    private void fill() {
        final long end = day + Ui.DAY;
        final Db db = Db.get(this);
        final List<Db.Customer> list = db.debts(end);
        long[] totals = db.dayTotals(day, end);
        long owed = 0;
        for (Db.Customer cu : list) owed += cu.due;

        dateLabel.setText(Ui.dayLabel(day) + " " + Ui.date(day));
        sub.setText(Ui.plural(list.size(), "عميل واحد", "عميلين", "%d عملاء") + " لسه عليهم فلوس");

        body.removeAllViews();

        LinearLayout stats = T.row(this);
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(this, 14);
        body.addView(stats, slp);
        stats.addView(stat("عليهم دلوقتي", Ui.money(owed), T.INK), weight(1f, 0));
        stats.addView(stat("اتحصل النهاردة", Ui.money(totals[1]), T.GREEN), weight(1f, 10));

        if (list.isEmpty()) {
            LinearLayout.LayoutParams elp = T.fullWrap();
            elp.topMargin = T.dp(this, 16);
            body.addView(W.emptyCard(this, "مفيش حد عليه فلوس. اليومية مقفولة."), elp);
            return;
        }

        for (Db.Customer cu : list) {
            LinearLayout.LayoutParams clp = T.fullWrap();
            clp.topMargin = T.dp(this, 14);
            body.addView(box(cu, db, end), clp);
        }
    }

    private LinearLayout.LayoutParams weight(float w, float start) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, w);
        if (start > 0) lp.setMarginStart(T.dp(this, start));
        return lp;
    }

    private View stat(String label, String value, int color) {
        LinearLayout box = T.col(this);
        box.setBackground(T.shapeStroke(T.WHITE, 18, T.CARD_LINE, 1, this));
        T.pad(box, this, 14, 13, 14, 14);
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

    private View box(final Db.Customer cu, final Db db, final long end) {
        final boolean open = openId == cu.id;
        final List<Db.Entry> all = db.entriesUpTo(cu.id, end);

        final LinearLayout card = T.col(this);
        card.setBackground(T.shapeStroke(T.WHITE, 20, T.CARD_LINE, 1, this));
        T.pad(card, this, 16, 15, 16, 15);

        LinearLayout head = T.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setClickable(true);
        card.addView(head, T.fullWrap());

        TextView name = T.semi(this, cu.name, 15, T.INK);
        W.ellipsize(name);
        head.addView(name, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));

        LinearLayout rem = T.row(this);
        rem.setGravity(Gravity.BOTTOM);
        head.addView(rem, T.wrap());
        rem.addView(T.bold(this, Ui.money(cu.due), 17, T.DARK), T.wrap());
        TextView cur = T.semi(this, "ج.م", 9.5f, T.MUTED);
        LinearLayout.LayoutParams clp = T.wrap();
        clp.setMarginStart(T.dp(this, 3));
        rem.addView(cur, clp);

        ImageView chev = new ImageView(this);
        chev.setImageResource(R.drawable.ic_chevron);
        chev.setColorFilter(T.MUTED, PorterDuff.Mode.SRC_IN);
        chev.setRotation(open ? 90 : -90);
        LinearLayout.LayoutParams vclp = new LinearLayout.LayoutParams(T.dp(this, 15), T.dp(this, 15));
        vclp.setMarginStart(T.dp(this, 8));
        head.addView(chev, vclp);

        T.onClick(head, new Runnable() {
            @Override public void run() {
                openId = open ? -1 : cu.id;
                fill();
            }
        });

        // the last day he actually took something, and what
        long lastDay = 0, lastTs = 0;
        List<Db.Entry> lastItems = new ArrayList<>();
        for (Db.Entry e : all) {
            if (!Db.KIND_ITEM.equals(e.kind)) continue;
            long d = Ui.dayStart(e.ts);
            if (d != lastDay) { lastDay = d; lastItems = new ArrayList<>(); }
            lastTs = e.ts;
            lastItems.add(e);
        }
        if (!open && lastDay > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lastItems.size(); i++) {
                if (i > 0) sb.append(" · ");
                sb.append(lastItems.get(i).name == null ? "" : lastItems.get(i).name);
            }
            card.addView(line("خد", sb.toString(), T.INK, true));
            card.addView(line("خد يوم", Ui.dayLabel(lastDay) + " · " + Ui.time(lastTs), T.INK, false));
        }

        if (!open) return card;

        LinearLayout ext = T.col(this);
        LinearLayout.LayoutParams elp = T.fullWrap();
        elp.topMargin = T.dp(this, 11);
        card.addView(ext, elp);

        long created = db.createdAt(cu.id);
        int age = created > 0 ? (int) ((end - Ui.dayStart(created)) / Ui.DAY) : 0;
        String ageTxt = age <= 0 ? "العميل اتضاف النهاردة" : "العميل معانا من " + Ui.daysWord(age);
        TextView ageView = T.reg(this, ageTxt, 11, T.MUTED);
        ext.addView(ageView, T.fullWrap());

        Map<Long, List<Db.Entry>> groups = new LinkedHashMap<>();
        for (Db.Entry e : all) {
            if (Db.KIND_NOTE.equals(e.kind)) continue;
            long d = Ui.dayStart(e.ts);
            List<Db.Entry> l = groups.get(d);
            if (l == null) { l = new ArrayList<>(); groups.put(d, l); }
            l.add(e);
        }
        Map<Long, Long> after = new HashMap<>();
        long run = 0;
        for (Db.Entry e : all) {
            if (Db.KIND_ITEM.equals(e.kind)) run += e.amount;
            else if (Db.KIND_PAY.equals(e.kind)) run -= e.amount;
            else continue;
            after.put(e.id, run);
        }

        long taken = 0, paid = 0;
        List<Long> days = new ArrayList<>(groups.keySet());
        Collections.sort(days, Collections.<Long>reverseOrder());
        int n = 0;
        for (long d : days) {
            List<Db.Entry> es = groups.get(d);
            long daySum = 0;
            for (Db.Entry e : es) if (Db.KIND_ITEM.equals(e.kind)) daySum += e.amount;
            ext.addView(dayHead(d, daySum, n == 0));
            n++;
            for (Db.Entry e : es) {
                if (Db.KIND_ITEM.equals(e.kind)) { taken += e.amount; ext.addView(itemRow(e)); }
                else if (Db.KIND_PAY.equals(e.kind)) { paid += e.amount; ext.addView(payLine(e, after.get(e.id))); }
            }
        }

        LinearLayout sum = T.row(this);
        sum.setBackground(T.shape(T.FIELD, 14, this));
        T.pad(sum, this, 10, 9, 10, 9);
        LinearLayout.LayoutParams sumlp = T.fullWrap();
        sumlp.topMargin = T.dp(this, 12);
        sum.addView(cell("خد", Ui.money(taken), T.INK), weight(1f, 0));
        sum.addView(cell("دفع", Ui.money(paid), T.GREEN), weight(1f, 8));
        sum.addView(cell("الباقي", Ui.money(taken - paid), T.DARK), weight(1f, 8));
        ext.addView(sum, sumlp);

        final String note = db.note(cu.id, day);
        LinearLayout noteBox = T.col(this);
        noteBox.setBackground(T.shape(T.FIELD, 12, this));
        T.pad(noteBox, this, 10, 8, 10, 8);
        LinearLayout.LayoutParams nlp = T.fullWrap();
        nlp.topMargin = T.dp(this, 10);
        noteBox.setClickable(true);
        boolean has = note != null && note.trim().length() > 0;
        TextView noteText = T.reg(this, has ? "ملاحظة: " + note : "+ اكتب ملاحظة", 11.5f, has ? 0xFF5C7C97 : T.MUTED2);
        noteBox.addView(noteText, T.fullWrap());
        T.onClick(noteBox, new Runnable() {
            @Override public void run() {
                Dlg.note(DayCloseActivity.this, cu.id, day, note, new Dlg.Done() {
                    @Override public void run() { fill(); }
                });
            }
        });
        ext.addView(noteBox, nlp);

        LinearLayout pay = T.row(this);
        pay.setGravity(Gravity.CENTER_VERTICAL);
        TextView payLabel = T.reg(this, "هيدفع كام", 11, T.MUTED);
        final EditText amount = new EditText(this);
        amount.setHint("هيدفع كام");
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setTextSize(14.5f);
        amount.setMaxLines(1);
        amount.setTypeface(T.reg(this));
        amount.setHintTextColor(T.MUTED2);
        amount.setTextColor(T.INK);
        amount.setBackground(T.shape(T.FIELD, 14, this));
        amount.setPadding(T.dp(this, 12), 0, T.dp(this, 12), 0);
        amount.setGravity(Gravity.CENTER_VERTICAL);
        amount.setLayoutParams(new LinearLayout.LayoutParams(0, T.dp(this, 44), 1f));

        TextView btn = T.semi(this, "دفع", 14.5f, T.WHITE);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(T.shape(T.PRIMARY, 14, this));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(T.dp(this, 84), T.dp(this, 44));
        blp.setMarginStart(T.dp(this, 8));
        btn.setClickable(true);
        T.onClick(btn, new Runnable() {
            @Override public void run() {
                long v = Ui.parseMoney(amount.getText().toString());
                if (v <= 0) {
                    Toast.makeText(DayCloseActivity.this, "اكتب المبلغ الأول", Toast.LENGTH_SHORT).show();
                    return;
                }
                db.addPayment(cu.id, v);
                long left = cu.due - v;
                openId = -1;
                fill();
                Toast.makeText(DayCloseActivity.this,
                        left > 0 ? "اتسجل " + Ui.money(v) + " ج.م · الباقي " + Ui.money(left)
                                 : "اتسجل " + Ui.money(v) + " ج.م · خلص حسابه",
                        Toast.LENGTH_LONG).show();
            }
        });
        pay.addView(amount);
        pay.addView(btn, blp);
        LinearLayout.LayoutParams lblp = T.fullWrap();
        lblp.topMargin = T.dp(this, 12);
        ext.addView(payLabel, lblp);
        LinearLayout.LayoutParams plp = T.fullWrap();
        plp.topMargin = T.dp(this, 6);
        ext.addView(pay, plp);

        return card;
    }

    private View dayHead(long d, long sum, boolean first) {
        LinearLayout wrap = T.col(this);
        LinearLayout.LayoutParams wlp = T.fullWrap();
        wlp.topMargin = T.dp(this, first ? 10 : 14);
        wrap.setLayoutParams(wlp);

        LinearLayout row = T.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        wrap.addView(row, T.fullWrap());
        row.addView(T.semi(this, Ui.dayLabel(d), 11, T.DARK), T.wrap());
        row.addView(T.flex(this));
        if (sum > 0) {
            TextView s = T.reg(this, Ui.money(sum) + " ج.م", 10.5f, T.MUTED2);
            s.setTextDirection(View.TEXT_DIRECTION_LTR);
            row.addView(s, T.wrap());
        }
        LinearLayout.LayoutParams hlp = T.fullWrap();
        hlp.height = Math.max(1, T.dp(this, 0.7f));
        hlp.topMargin = T.dp(this, 6);
        wrap.addView(T.hairline(this), hlp);
        return wrap;
    }

    private View itemRow(Db.Entry e) {
        LinearLayout wrap = T.col(this);
        LinearLayout row = T.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = T.fullWrap();
        rlp.topMargin = T.dp(this, 8);
        wrap.addView(row, rlp);

        TextView n = T.reg(this, e.name == null ? "" : e.name, 12.5f, T.INK);
        n.setGravity(Gravity.START);
        n.setMaxLines(1);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, 1f);
        nlp.setMarginEnd(T.dp(this, 8));
        row.addView(n, nlp);

        if (e.qty > 1) {
            TextView q = T.reg(this, e.qty + " × " + Ui.money(e.unitPrice), 10.5f, T.MUTED2);
            q.setTextDirection(View.TEXT_DIRECTION_LTR);
            LinearLayout.LayoutParams qlp = T.wrap();
            qlp.setMarginStart(T.dp(this, 8));
            row.addView(q, qlp);
        }

        TextView a = T.semi(this, Ui.money(e.amount), 12.5f, T.INK);
        a.setTextDirection(View.TEXT_DIRECTION_LTR);
        a.setGravity(Gravity.END);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(T.dp(this, 64), WRAP_CONTENT);
        alp.setMarginStart(T.dp(this, 8));
        row.addView(a, alp);
        return wrap;
    }

    private View payLine(Db.Entry e, Long after) {
        LinearLayout wrap = T.col(this);
        LinearLayout row = T.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = T.fullWrap();
        rlp.topMargin = T.dp(this, 8);
        wrap.addView(row, rlp);

        TextView tag = T.semi(this, "دفع", 10, T.GREEN);
        tag.setBackground(T.shape(T.GREEN_BG, 8, this));
        T.pad(tag, this, 8, 3, 8, 3);
        row.addView(tag, T.wrap());

        TextView t = T.reg(this, Ui.time(e.ts), 10.5f, T.MUTED2);
        t.setTextDirection(View.TEXT_DIRECTION_LTR);
        LinearLayout.LayoutParams tlp = T.wrap();
        tlp.setMarginStart(T.dp(this, 7));
        row.addView(t, tlp);

        row.addView(T.flex(this));

        TextView a = T.semi(this, Ui.money(e.amount), 12.5f, T.GREEN);
        a.setTextDirection(View.TEXT_DIRECTION_LTR);
        row.addView(a, T.wrap());

        if (after != null) {
            TextView left = T.reg(this, "· الباقي " + Ui.money(after), 10.5f, T.MUTED2);
            LinearLayout.LayoutParams llp = T.wrap();
            llp.setMarginStart(T.dp(this, 6));
            row.addView(left, llp);
        }
        return wrap;
    }

    private View cell(String label, String value, int color) {
        LinearLayout c = T.col(this);
        c.addView(T.reg(this, label, 9.5f, T.MUTED), T.wrap());
        TextView v = T.semi(this, value, 13.5f, color);
        v.setTextDirection(View.TEXT_DIRECTION_LTR);
        LinearLayout.LayoutParams lp = T.wrap();
        lp.topMargin = T.dp(this, 3);
        c.addView(v, lp);
        return c;
    }

    private View line(String label, String value, int color, boolean ellipsize) {
        LinearLayout row = T.row(this);
        LinearLayout.LayoutParams rlp = T.fullWrap();
        rlp.topMargin = T.dp(this, 8);
        row.setLayoutParams(rlp);
        row.addView(T.reg(this, label, 11.5f, 0xFF5C6B7A), T.wrap());
        row.addView(T.gap(this, 8));
        TextView v = T.semi(this, value, 11.5f, color);
        v.setGravity(Gravity.END);
        if (ellipsize) {
            v.setGravity(Gravity.START);
            v.setMaxLines(1);
            v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(v, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));
        } else {
            row.addView(T.flex(this));
            row.addView(v, T.wrap());
        }
        LinearLayout wrap = T.col(this);
        wrap.addView(row, T.fullWrap());
        return wrap;
    }
}
