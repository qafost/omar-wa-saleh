package com.omaran.saleh;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Bottom sheets: pick a customer, product, name, payment and confirmations. */
public final class Dlg {

    public interface Done { void run(); }
    public interface TextDone { void run(String value); }

    public static final int PICK_FLOW = 0;   // pick, then choose what happened
    public static final int PICK_ITEM = 1;   // pick, then add items straight away
    public static final int PICK_PAY = 2;    // pick, then record a payment straight away

    private Dlg() {}

    /** White sheet that slides up from the bottom. */
    public static Dialog bottom(Activity a, View content) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = T.col(a);
        box.setBackground(T.corners(T.WHITE, a, 26, 26, 0, 0));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        View grab = new View(a);
        grab.setBackground(T.shape(0xFFE1E9F0, 2, a));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 4));
        glp.topMargin = T.dp(a, 10);
        glp.bottomMargin = T.dp(a, 14);
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(grab, glp);

        box.addView(content, T.fullWrap());
        d.setContentView(box);

        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0x00000000));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.dimAmount = 0.38f;
            lp.gravity = Gravity.BOTTOM;
            lp.width = MATCH_PARENT;
            lp.height = WRAP_CONTENT;
            w.setAttributes(lp);
        }
        d.show();
        if (w != null) {
            w.setLayout(MATCH_PARENT, WRAP_CONTENT);
            w.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }
        return d;
    }

    public static Dialog sheet(Activity a, View content) {
        return bottom(a, content);
    }

    public static EditText field(Context c, String hint, int inputType, float size, boolean heavy) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(T.MUTED2);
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

    private static LinearLayout sheetHead(Context c, String title, String hint) {
        LinearLayout head = T.row(c);
        T.pad(head, c, 20, 0, 20, 0);
        head.addView(T.semi(c, title, 15.5f, T.INK), T.wrap());
        head.addView(T.flex(c));
        if (hint != null) head.addView(T.reg(c, hint, 11.5f, T.MUTED2), T.wrap());
        return head;
    }

    // ---------- add to a customer (two steps) ----------

    public static void pickCustomer(final Activity a, String title, final int mode, final Done after) {
        LinearLayout box = T.col(a);
        final LinearLayout holder = T.col(a);
        box.addView(holder, T.fullWrap());
        final Dialog d = bottom(a, box);
        stepOne(a, d, holder, title, mode, after);
    }

    private static void stepOne(final Activity a, final Dialog d, final LinearLayout holder,
                                String title, final int mode, final Done after) {
        holder.removeAllViews();

        LinearLayout head = sheetHead(a, title, "اختر العميل الأول");
        holder.addView(head, T.fullWrap());

        LinearLayout body = T.col(a);
        T.pad(body, a, 20, 0, 20, 20);
        holder.addView(body, T.fullWrap());

        final LinearLayout listBox = T.col(a);
        LinearLayout search = W.searchField(a, "دوّر على عميل", new W.OnText() {
            @Override public void onText(String s) { fillCustomers(a, d, listBox, s, mode, after); }
        });
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(a, 12);
        body.addView(search, slp);

        ScrollView sv = new ScrollView(a);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout.LayoutParams svlp = new LinearLayout.LayoutParams(MATCH_PARENT, T.dp(a, 330));
        svlp.topMargin = T.dp(a, 6);
        body.addView(sv, svlp);
        sv.addView(listBox, new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));

        fillCustomers(a, d, listBox, "", mode, after);
    }

    private static void fillCustomers(final Activity a, final Dialog d, final LinearLayout listBox,
                                      String q, final int mode, final Done after) {
        listBox.removeAllViews();
        List<Db.Customer> list = Db.get(a).customers(q);
        if (list.isEmpty()) {
            LinearLayout.LayoutParams lp = T.fullWrap();
            lp.topMargin = T.dp(a, 8);
            listBox.addView(W.emptyCard(a, q.trim().isEmpty()
                    ? "مفيش عملاء لسه.\nضيف عميل من شاشة العملاء."
                    : "مفيش عميل بالاسم ده."), lp);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            final Db.Customer cu = list.get(i);
            if (i > 0) listBox.addView(T.hairline(a));
            listBox.addView(customerRow(a, d, cu, mode, after), T.fullWrap());
        }
    }

    private static View customerRow(final Activity a, final Dialog d, final Db.Customer cu,
                                    final int mode, final Done after) {
        LinearLayout row = T.row(a);
        T.pad(row, a, 2, 13, 2, 13);
        row.setClickable(true);

        row.addView(T.avatar(a, cu.name, 34));

        LinearLayout tx = T.col(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        tlp.setMarginStart(T.dp(a, 12));
        row.addView(tx, tlp);
        TextView n = T.semi(a, cu.name, 14.5f, T.INK);
        n.setMaxLines(1);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(n, T.fullWrap());
        tx.addView(T.reg(a, "آخر حركة " + Ui.ago(cu.lastAt), 11, T.MUTED2), T.wrap());

        LinearLayout amt = T.row(a);
        amt.setGravity(Gravity.BOTTOM);
        amt.addView(T.bold(a, Ui.money(cu.due), 14, cu.due > 0 ? T.DARK : 0xFFB6C2CD), T.wrap());
        TextView cur = T.semi(a, "ج.م", 10, T.MUTED);
        LinearLayout.LayoutParams clp = T.wrap();
        clp.setMarginStart(T.dp(a, 3));
        amt.addView(cur, clp);
        row.addView(amt, T.wrap());

        T.onClick(row, new Runnable() {
            @Override public void run() {
                if (mode == PICK_ITEM) {
                    d.dismiss();
                    openItems(a, cu.id, cu.name, after);
                } else if (mode == PICK_PAY) {
                    d.dismiss();
                    openPay(a, cu.id, cu.name, after);
                } else {
                    stepTwo(a, d, cu, after);
                }
            }
        });
        return row;
    }

    private static void stepTwo(final Activity a, final Dialog d, final Db.Customer cu, final Done after) {
        final LinearLayout holder = T.col(a);
        LinearLayout wrap = T.col(a);
        wrap.setBackground(T.corners(T.WHITE, a, 26, 26, 0, 0));

        View grab = new View(a);
        grab.setBackground(T.shape(0xFFE1E9F0, 2, a));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 4));
        glp.topMargin = T.dp(a, 10);
        glp.bottomMargin = T.dp(a, 14);
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        wrap.addView(grab, glp);
        wrap.addView(holder, T.fullWrap());
        d.setContentView(wrap);
        Window w2 = d.getWindow();
        if (w2 != null) w2.setLayout(MATCH_PARENT, WRAP_CONTENT);

        LinearLayout content = T.col(a);
        T.pad(content, a, 20, 0, 20, 24);
        holder.addView(content, T.fullWrap());

        content.addView(sheetHead(a, "إضافة على عميل", "العميل اتحدد"));

        LinearLayout picked = T.row(a);
        picked.setBackground(T.shape(T.SOFT, 18, a));
        T.pad(picked, a, 14, 14, 14, 14);
        LinearLayout.LayoutParams plp = T.fullWrap();
        plp.topMargin = T.dp(a, 12);
        content.addView(picked, plp);

        picked.addView(T.avatar(a, cu.name, 34));
        LinearLayout tx = T.col(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        tlp.setMarginStart(T.dp(a, 12));
        picked.addView(tx, tlp);
        tx.addView(T.semi(a, cu.name, 15, T.INK), T.wrap());
        tx.addView(T.reg(a, "عليه " + Ui.money(cu.due) + " ج.م", 11.5f, T.MUTED), T.wrap());

        TextView change = T.semi(a, "تغيير", 11.5f, T.PRIMARY);
        change.setPadding(T.dp(a, 8), T.dp(a, 6), T.dp(a, 8), T.dp(a, 6));
        change.setClickable(true);
        picked.addView(change, T.wrap());

        TextView took = T.capsule(a, "خد إيه؟", true, 56);
        LinearLayout.LayoutParams tklp = T.fullWrap();
        tklp.topMargin = T.dp(a, 18);
        content.addView(took, tklp);
        T.onClick(took, new Runnable() {
            @Override public void run() { d.dismiss(); openItems(a, cu.id, cu.name, after); }
        });

        TextView pay = T.capsule(a, "دفع", false, 56);
        LinearLayout.LayoutParams pplp = T.fullWrap();
        pplp.topMargin = T.dp(a, 10);
        content.addView(pay, pplp);
        T.onClick(pay, new Runnable() {
            @Override public void run() { d.dismiss(); openPay(a, cu.id, cu.name, after); }
        });

        T.onClick(change, new Runnable() {
            @Override public void run() { d.dismiss(); pickCustomer(a, "إضافة على عميل", PICK_FLOW, after); }
        });
    }

    private static void openItems(final Activity a, long id, String name, final Done after) {
        Intent i = new Intent(a, AddItemsActivity.class);
        i.putExtra("customer_id", id);
        i.putExtra("customer_name", name);
        a.startActivity(i);
    }

    private static void openPay(final Activity a, final long id, String name, final Done after) {
        Db.Customer cu = Db.get(a).customer(id);
        if (cu == null) return;
        long[] t = Db.get(a).totals(id);
        long due = t[0] - t[1];
        if (due <= 0) { toast(a, "مفيش حاجة عليه"); return; }
        pay(a, cu, due, after);
    }

    // ---------- more ----------

    public static void more(final Activity a) {
        LinearLayout box = T.col(a);
        T.pad(box, a, 20, 0, 20, 24);
        box.addView(sheetHead(a, "المزيد", null));

        box.addView(moreRow(a, R.drawable.ic_person_add, "عميل جديد", new Runnable() {
            @Override public void run() {
                customerName(a, "عميل جديد", null, new TextDone() {
                    @Override public void run(String name) {
                        Db.get(a).addCustomer(name);
                        a.recreate();
                    }
                });
            }
        }), rowLp(a, 12));

        box.addView(moreRow(a, R.drawable.ic_box, "منتج جديد", new Runnable() {
            @Override public void run() {
                product(a, null, new Done() {
                    @Override public void run() { a.recreate(); }
                });
            }
        }), rowLp(a, 10));

        box.addView(moreRow(a, R.drawable.ic_cloud, "تحقق من التحديث", new Runnable() {
            @Override public void run() { Upd.flow(a); }
        }), rowLp(a, 10));

        TextView foot = T.reg(a, "آخر نسخة " + Upd.installedName(a), 11.5f, T.MUTED2);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = T.fullWrap();
        flp.topMargin = T.dp(a, 18);
        box.addView(foot, flp);

        bottom(a, box);
    }

    private static LinearLayout.LayoutParams rowLp(Activity a, float top) {
        LinearLayout.LayoutParams lp = T.fullWrap();
        lp.topMargin = T.dp(a, top);
        return lp;
    }

    private static View moreRow(Activity a, int iconRes, String label, final Runnable r) {
        LinearLayout row = T.row(a);
        row.setBackground(T.shape(T.SOFT, 18, a));
        T.pad(row, a, 16, 15, 16, 15);
        row.setClickable(true);

        ImageView ic = new ImageView(a);
        ic.setImageResource(iconRes);
        ic.setColorFilter(T.DARK, PorterDuff.Mode.SRC_IN);
        ic.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 22), T.dp(a, 22)));
        row.addView(ic);

        TextView t = T.semi(a, label, 14.5f, T.INK);
        LinearLayout.LayoutParams tlp = T.wrap();
        tlp.setMarginStart(T.dp(a, 12));
        row.addView(t, tlp);
        row.addView(T.flex(a));

        ImageView ch = new ImageView(a);
        ch.setImageResource(R.drawable.ic_chevron);
        ch.setColorFilter(0xFFC2CBD4, PorterDuff.Mode.SRC_IN);
        ch.setLayoutParams(new LinearLayout.LayoutParams(T.dp(a, 16), T.dp(a, 16)));
        row.addView(ch);

        T.onClick(row, r);
        return row;
    }

    // ---------- product ----------

    public static void product(final Activity a, final Db.Product p, final Done after) {
        final boolean edit = p != null;
        LinearLayout box = T.col(a);
        T.pad(box, a, 20, 0, 20, 24);
        box.addView(sheetHead(a, edit ? "تعديل المنتج" : "منتج جديد", null));

        final EditText name = field(a, "اسم المنتج", InputType.TYPE_CLASS_TEXT, 17, false);
        LinearLayout.LayoutParams nlp = T.fullWrap();
        nlp.topMargin = T.dp(a, 16);
        box.addView(name, nlp);
        if (edit) { name.setText(p.name); name.setTypeface(T.med(a)); }

        final EditText price = field(a, "السعر بالجنيه", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 17, false);
        LinearLayout.LayoutParams plp = T.fullWrap();
        plp.topMargin = T.dp(a, 10);
        box.addView(price, plp);
        if (edit) { price.setText(Ui.money(p.price)); price.setTypeface(T.med(a)); }

        final Dialog d = bottom(a, box);

        TextView save = T.button(a, edit ? "حفظ التعديل" : "حفظ المنتج", T.PRIMARY, T.WHITE);
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(a, 18);
        box.addView(save, slp);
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

        LinearLayout.LayoutParams clp = T.fullWrap();
        clp.topMargin = T.dp(a, 10);
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 12, 10, 8);
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });

        if (edit) {
            TextView del = T.semi(a, "امسح المنتج", 15, T.RED);
            del.setGravity(Gravity.CENTER);
            T.pad(del, a, 10, 8, 10, 4);
            LinearLayout.LayoutParams dlp = T.fullWrap();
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
        T.pad(box, a, 20, 0, 20, 24);
        box.addView(sheetHead(a, title, null));

        final EditText name = field(a, "اسم العميل", InputType.TYPE_CLASS_TEXT, 17, false);
        LinearLayout.LayoutParams nlp = T.fullWrap();
        nlp.topMargin = T.dp(a, 16);
        box.addView(name, nlp);
        if (initial != null) {
            name.setText(initial);
            name.setTypeface(T.med(a));
            name.setSelection(initial.length());
        }

        final Dialog d = bottom(a, box);

        TextView save = T.button(a, "حفظ", T.PRIMARY, T.WHITE);
        LinearLayout.LayoutParams slp = T.fullWrap();
        slp.topMargin = T.dp(a, 18);
        box.addView(save, slp);
        T.onClick(save, new Runnable() {
            @Override public void run() {
                String n = name.getText().toString().trim();
                if (n.isEmpty()) { toast(a, "اكتب اسم العميل"); return; }
                d.dismiss();
                if (after != null) after.run(n);
            }
        });

        LinearLayout.LayoutParams clp = T.fullWrap();
        clp.topMargin = T.dp(a, 10);
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 12, 10, 8);
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });
    }

    // ---------- payment ----------

    public static void pay(final Activity a, final Db.Customer cu, final long due, final Done after) {
        LinearLayout box = T.col(a);
        T.pad(box, a, 20, 0, 20, 24);
        box.addView(sheetHead(a, "دفع من " + cu.name, "الفاضل " + Ui.money(due) + " ج.م"));

        TextView fieldLabel = T.semi(a, "المبلغ اللي دفعه", 12.5f, T.MUTED);
        LinearLayout.LayoutParams flp = T.wrap();
        flp.topMargin = T.dp(a, 18);
        box.addView(fieldLabel, flp);

        LinearLayout amtRow = T.row(a);
        LinearLayout.LayoutParams arlp = T.fullWrap();
        arlp.topMargin = T.dp(a, 8);
        box.addView(amtRow, arlp);

        LinearLayout amtBox = T.row(a);
        amtBox.setBackground(T.shape(T.SOFT, 18, a));
        amtRow.addView(amtBox, new LinearLayout.LayoutParams(0, T.dp(a, 66), 1f));

        final EditText amount = new EditText(a);
        amount.setHint("0");
        amount.setHintTextColor(T.MUTED2);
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
        amount.setTypeface(T.bold(a));
        amount.setSelection(amount.getText().length());
        amount.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean has) {
                if (has) amount.selectAll();
            }
        });

        final TextView preview = T.med(a, " ", 13.5f, T.MUTED);
        preview.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams prlp = T.fullWrap();
        prlp.topMargin = T.dp(a, 8);
        box.addView(preview, prlp);

        LinearLayout quick = T.row(a);
        quick.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams qlp = T.fullWrap();
        qlp.topMargin = T.dp(a, 10);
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

        final Dialog d = bottom(a, box);

        TextView ok = T.button(a, "تم الدفع", T.PRIMARY, T.WHITE);
        LinearLayout.LayoutParams olp = T.fullWrap();
        olp.topMargin = T.dp(a, 18);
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

        LinearLayout.LayoutParams clp2 = T.fullWrap();
        clp2.topMargin = T.dp(a, 8);
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 12, 10, 8);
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
        T.pad(box, a, 20, 0, 20, 24);
        box.addView(sheetHead(a, title, null));

        TextView m = T.reg(a, msg, 14, T.MUTED);
        LinearLayout.LayoutParams mlp = T.fullWrap();
        mlp.topMargin = T.dp(a, 10);
        box.addView(m, mlp);

        final Dialog d = bottom(a, box);

        TextView yes = T.button(a, okLabel, T.RED, T.WHITE);
        LinearLayout.LayoutParams ylp = T.fullWrap();
        ylp.topMargin = T.dp(a, 18);
        box.addView(yes, ylp);
        T.onClick(yes, new Runnable() {
            @Override public void run() { d.dismiss(); if (ok != null) ok.run(); }
        });

        LinearLayout.LayoutParams clp = T.fullWrap();
        clp.topMargin = T.dp(a, 8);
        TextView cancel = T.semi(a, "إلغاء", 16, T.MUTED);
        cancel.setGravity(Gravity.CENTER);
        T.pad(cancel, a, 10, 12, 10, 8);
        box.addView(cancel, clp);
        T.onClick(cancel, new Runnable() { @Override public void run() { d.dismiss(); } });
    }
}
