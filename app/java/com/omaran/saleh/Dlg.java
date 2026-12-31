package com.omaran.saleh;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Rounded white sheets: product, customer name, payment and confirmations. */
public final class Dlg {

    public interface Done { void run(); }
    public interface TextDone { void run(String value); }

    private Dlg() {}

    public static Dialog sheet(Activity a, View content) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout wrap = T.col(a);
        T.pad(wrap, a, 18, 18, 18, 18);
        LinearLayout box = T.col(a);
        box.setBackground(T.shape(T.WHITE, 26, a));
        T.pad(box, a, 22, 22, 22, 20);
        wrap.addView(box, T.fullWrap());
        if (content != null) box.addView(content, T.fullWrap());
        d.setContentView(wrap);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0x00000000));
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.dimAmount = 0.45f;
            lp.gravity = Gravity.CENTER;
            w.setAttributes(lp);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        d.show();
        if (w != null) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        Ui.font(wrap);
        return d;
    }

    public static EditText field(Context c, String hint, int inputType, float size, boolean heavy) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(T.MUTED);
        e.setTypeface(heavy ? T.bold(c) : T.med(c));
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        e.setTextColor(T.INK);
        e.setBackground(T.shape(T.SOFT, 16, c));
        e.setPadding(T.dp(c, 16), T.dp(c, 14), T.dp(c, 16), T.dp(c, 14));
        e.setInputType(inputType);
        e.setSingleLine(true);
        e.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        return e;
    }

    public static void toast(Context c, String msg) {
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    // ---------- product ----------

    public static void product(final Activity a, final Db.Product p, final Done after) {
        final boolean edit = p != null;
        LinearLayout box = T.col(a);
        box.addView(T.semi(a, edit ? "تعديل المنتج" : "منتج جديد", 19, T.INK), T.wrap());

        final EditText name = field(a, "اسم المنتج", InputType.TYPE_CLASS_TEXT, 17, false);
        LinearLayout.LayoutParams nlp = T.wrap(); nlp.topMargin = T.dp(a, 16);
        nlp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(name, nlp);
        if (edit) name.setText(p.name);

        final EditText price = field(a, "السعر بالجنيه", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 17, false);
        LinearLayout.LayoutParams plp = T.wrap(); plp.topMargin = T.dp(a, 10);
        plp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(price, plp);
        if (edit) price.setText(Ui.money(p.price));

        final Dialog d = sheet(a, box);

        LinearLayout btns = T.row(a);
        LinearLayout.LayoutParams blp = T.wrap(); blp.topMargin = T.dp(a, 18); blp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(btns, blp);

        TextView save = T.button(a, edit ? "حفظ التعديل" : "حفظ المنتج", T.PRIMARY, T.WHITE);
        btns.addView(save, new LinearLayout.LayoutParams(0, T.dp(a, 54), 1f));
        T.onClick(save, new Runnable() {
            @Override public void run() {
                String n = name.getText().toString().trim();
                long pr = Ui.parseMoney(price.getText().toString());
                if (n.isEmpty()) { toast(a, "اكتب اسم المنتج"); return; }
                if (pr < 0) { toast(a, "اكتب سعر صح"); return; }
                Db db = Db.get(a);
                if (edit) db.updateProduct(p.id, n, pr); else db.addProduct(n, pr);
                d.dismiss();
                if (after != null) after.run();
            }
        });

        LinearLayout.LayoutParams clp = T.wrap(); clp.topMargin = T.dp(a, 10); clp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 14, 10, 14);
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });

        if (edit) {
            TextView del = T.semi(a, "امسح المنتج", 15, 0xFFC0392B);
            del.setGravity(Gravity.CENTER);
            T.pad(del, a, 10, 8, 10, 6);
            LinearLayout.LayoutParams dlp = T.wrap(); dlp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            box.addView(del, dlp);
            T.onClick(del, new Runnable() {
                @Override public void run() {
                    d.dismiss();
                    confirm(a, "امسح المنتج", "أمسح «" + p.name + "»؟ الحركات القديمة هتفضل زي ما هي.", "امسح", new Done() {
                        @Override public void run() {
                            Db.get(a).deleteProduct(p.id);
                            if (after != null) after.run();
                        }
                    });
                }
            });
        }
    }

    // ---------- customer name ----------

    public static void customerName(final Activity a, String title, String initial, final TextDone after) {
        LinearLayout box = T.col(a);
        box.addView(T.semi(a, title, 19, T.INK), T.wrap());
        final EditText name = field(a, "اسم العميل", InputType.TYPE_CLASS_TEXT, 17, false);
        LinearLayout.LayoutParams nlp = T.wrap(); nlp.topMargin = T.dp(a, 16);
        nlp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(name, nlp);
        if (initial != null) name.setText(initial);

        final Dialog d = sheet(a, box);

        TextView save = T.button(a, "حفظ", T.PRIMARY, T.WHITE);
        LinearLayout.LayoutParams slp = T.wrap(); slp.topMargin = T.dp(a, 18);
        slp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(save, slp);
        T.onClick(save, new Runnable() {
            @Override public void run() {
                String n = name.getText().toString().trim();
                if (n.isEmpty()) { toast(a, "اكتب اسم العميل"); return; }
                d.dismiss();
                if (after != null) after.run(n);
            }
        });

        LinearLayout.LayoutParams clp = T.wrap(); clp.topMargin = T.dp(a, 8); clp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 14, 10, 14);
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });
    }

    // ---------- payment ----------

    public static void pay(final Activity a, final Db.Customer cu, final long due, final Done after) {
        LinearLayout box = T.col(a);
        box.addView(T.semi(a, "دفع من " + cu.name, 19, T.INK), T.wrap());
        TextView cap = T.reg(a, "الفاضل عليه " + Ui.money(due) + " ج.م", 13.5f, T.MUTED);
        LinearLayout.LayoutParams clp = T.wrap(); clp.topMargin = T.dp(a, 4);
        box.addView(cap, clp);

        TextView fieldLabel = T.semi(a, "المبلغ اللي دفعه", 12.5f, T.MUTED);
        LinearLayout.LayoutParams flp = T.wrap(); flp.topMargin = T.dp(a, 16);
        box.addView(fieldLabel, flp);

        LinearLayout amtRow = T.row(a);
        LinearLayout.LayoutParams arlp = T.wrap(); arlp.topMargin = T.dp(a, 6);
        arlp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(amtRow, arlp);

        LinearLayout amtBox = T.row(a);
        amtBox.setBackground(T.shape(T.SOFT, 18, a));
        amtRow.addView(amtBox, new LinearLayout.LayoutParams(0, T.dp(a, 66), 1f));

        final EditText amount = new EditText(a);
        amount.setHint("0");
        amount.setHintTextColor(T.MUTED);
        amount.setTypeface(T.bold(a));
        amount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        amount.setTextColor(T.INK);
        amount.setBackgroundColor(0x00000000);
        amount.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        amount.setPadding(T.dp(a, 18), 0, T.dp(a, 18), 0);
        amount.setSingleLine(true);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amtBox.addView(amount, new LinearLayout.LayoutParams(0, T.dp(a, 66), 1f));
        TextView cur = T.semi(a, "ج.م", 15, T.DARK);
        LinearLayout.LayoutParams curlp2 = T.wrap();
        curlp2.setMarginStart(T.dp(a, 10));
        amtRow.addView(cur, curlp2);
        amount.setText(Ui.money(due));
        amount.setSelection(amount.getText().length());
        amount.setOnFocusChangeListener(new android.view.View.OnFocusChangeListener() {
            @Override public void onFocusChange(android.view.View v, boolean has) {
                if (has) amount.selectAll();
            }
        });

        final TextView preview = T.med(a, " ", 13.5f, T.MUTED);
        preview.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams prlp = T.wrap(); prlp.topMargin = T.dp(a, 8);
        prlp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(preview, prlp);

        LinearLayout quick = T.row(a);
        quick.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams qlp = T.wrap(); qlp.topMargin = T.dp(a, 12);
        qlp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(quick, qlp);

        final long[] options = {5000, 10000, 20000, due};
        final String[] labels = {"50", "100", "200", "كل اللي عليه"};
        for (int i = 0; i < options.length; i++) {
            final long v = options[i];
            TextView chip = T.chip(a, labels[i]);
            chip.setClickable(true);
            LinearLayout.LayoutParams lp = T.wrap();
            if (i > 0) lp.setMarginStart(T.dp(a, 8));
            quick.addView(chip, lp);
            T.onClick(chip, new Runnable() {
                @Override public void run() {
                    amount.setText(Ui.money(v));
                    amount.setSelection(amount.getText().length());
                }
            });
        }

        final Dialog d = sheet(a, box);

        TextView ok = T.button(a, "تم الدفع", T.PRIMARY, T.WHITE);
        LinearLayout.LayoutParams olp = T.wrap(); olp.topMargin = T.dp(a, 18);
        olp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(ok, olp);
        T.onClick(ok, new Runnable() {
            @Override public void run() {
                long v = Ui.parseMoney(amount.getText().toString());
                if (v <= 0) { toast(a, "اكتب المبلغ اللي دفعه"); return; }
                if (v > due) { toast(a, "المبلغ أكبر من اللي عليه"); return; }
                Db.get(a).addPayment(cu.id, v);
                d.dismiss();
                if (after != null) after.run();
            }
        });

        LinearLayout.LayoutParams clp2 = T.wrap(); clp2.topMargin = T.dp(a, 8); clp2.width = ViewGroup.LayoutParams.MATCH_PARENT;
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 14, 10, 14);
        box.addView(cancel, clp2);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });

        amount.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int cn, int af) {}
            @Override public void onTextChanged(CharSequence s, int st, int cn, int af) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                long v = Ui.parseMoney(s.toString());
                if (v > 0) preview.setText("هيفضل عليه " + Ui.money(Math.max(0, due - v)) + " ج.م");
                else preview.setText(" ");
            }
        });
    }

    // ---------- confirm ----------

    public static void confirm(final Activity a, String title, String msg, String okLabel, final Done ok) {
        LinearLayout box = T.col(a);
        box.addView(T.semi(a, title, 19, T.INK), T.wrap());
        TextView m = T.reg(a, msg, 14.5f, T.MUTED);
        LinearLayout.LayoutParams mlp = T.wrap(); mlp.topMargin = T.dp(a, 8);
        box.addView(m, mlp);

        final Dialog d = sheet(a, box);

        TextView yes = T.button(a, okLabel, 0xFFC0392B, T.WHITE);
        LinearLayout.LayoutParams ylp = T.wrap(); ylp.topMargin = T.dp(a, 18);
        ylp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        box.addView(yes, ylp);
        T.onClick(yes, new Runnable() {
            @Override public void run() { d.dismiss(); if (ok != null) ok.run(); }
        });

        LinearLayout.LayoutParams clp = T.wrap(); clp.topMargin = T.dp(a, 8); clp.width = ViewGroup.LayoutParams.MATCH_PARENT;
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 14, 10, 14);
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });
    }
}
