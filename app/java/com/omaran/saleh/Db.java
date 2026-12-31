package com.omaran.saleh;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Local, offline database: products, customers and the ledger entries. */
public class Db extends SQLiteOpenHelper {

    public static final String KIND_ITEM = "item";
    public static final String KIND_PAY = "pay";
    public static final String KIND_NOTE = "note";

    private static final int VERSION = 2;

    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) {
        super(c, "omar.db", null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE products(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "price INTEGER NOT NULL DEFAULT 0," +
                "wholesale_price INTEGER NOT NULL DEFAULT 0," +
                "created_at INTEGER)");
        db.execSQL("CREATE TABLE customers(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "created_at INTEGER)");
        db.execSQL("CREATE TABLE entries(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "customer_id INTEGER NOT NULL," +
                "kind TEXT NOT NULL," +
                "product_id INTEGER," +
                "name TEXT," +
                "qty INTEGER NOT NULL DEFAULT 1," +
                "unit_price INTEGER NOT NULL DEFAULT 0," +
                "amount INTEGER NOT NULL DEFAULT 0," +
                "note TEXT," +
                "ts INTEGER)");
        db.execSQL("CREATE INDEX idx_entries_customer ON entries(customer_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 -> v2: wholesale price on products, free note on entries. Nothing is dropped.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE products ADD COLUMN wholesale_price INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE entries ADD COLUMN note TEXT");
        }
    }

    // ---------- models ----------

    public static class Product {
        public long id;
        public String name;
        public long price;
        public long wholesale;
    }

    public static class Customer {
        public long id;
        public String name;
        public long due;
        public long lastAt;
        public long firstDueAt;
        public int days;
    }

    public static class Entry {
        public long id;
        public String kind;
        public String name;
        public String note;
        public int qty;
        public long unitPrice;
        public long amount;
        public long ts;
    }

    /** One line of the day-close screen: what a customer took that day. */
    public static class DayRow {
        public long customerId;
        public String customer;
        public String items;
        public long firstTs;
        public long total;
        public long paid;
        public long due;
        public String note;
    }

    // ---------- products ----------

    public List<Product> products(String query) {
        List<Product> out = new ArrayList<>();
        String q = query == null ? "" : query.trim();
        Cursor c;
        if (q.isEmpty()) {
            c = getReadableDatabase().rawQuery(
                    "SELECT _id,name,price,IFNULL(wholesale_price,0) FROM products ORDER BY _id ASC", null);
        } else {
            c = getReadableDatabase().rawQuery(
                    "SELECT _id,name,price,IFNULL(wholesale_price,0) FROM products WHERE name LIKE ? ORDER BY _id ASC",
                    new String[]{"%" + q + "%"});
        }
        while (c.moveToNext()) {
            Product p = new Product();
            p.id = c.getLong(0);
            p.name = c.getString(1);
            p.price = c.getLong(2);
            p.wholesale = c.getLong(3);
            out.add(p);
        }
        c.close();
        return out;
    }

    public int productCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM products", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public long addProduct(String name, long price) {
        return addProduct(name, price, 0);
    }

    public long addProduct(String name, long price, long wholesale) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("price", price);
        v.put("wholesale_price", wholesale);
        v.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("products", null, v);
    }

    public void updateProduct(long id, String name, long price) {
        updateProduct(id, name, price, 0);
    }

    public void updateProduct(long id, String name, long price, long wholesale) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("price", price);
        v.put("wholesale_price", wholesale);
        getWritableDatabase().update("products", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public void deleteProduct(long id) {
        getWritableDatabase().delete("products", "_id=?", new String[]{String.valueOf(id)});
    }

    // ---------- customers ----------

    public List<Customer> customers(String query) {
        List<Customer> out = new ArrayList<>();
        String q = query == null ? "" : query.trim();
        String where = q.isEmpty() ? "" : " WHERE c.name LIKE ?";
        String[] args = q.isEmpty() ? null : new String[]{"%" + q + "%"};
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT c._id, c.name," +
                        " IFNULL(SUM(CASE WHEN e.kind='" + KIND_ITEM + "' THEN e.amount ELSE 0 END),0) AS total," +
                        " IFNULL(SUM(CASE WHEN e.kind='" + KIND_PAY + "' THEN e.amount ELSE 0 END),0) AS paid," +
                        " IFNULL(MAX(CASE WHEN e.kind<>'" + KIND_NOTE + "' THEN e.ts END), c.created_at) AS last" +
                        " FROM customers c LEFT JOIN entries e ON e.customer_id=c._id" +
                        where +
                        " GROUP BY c._id ORDER BY last DESC, c._id DESC", args);
        while (c.moveToNext()) {
            Customer cu = new Customer();
            cu.id = c.getLong(0);
            cu.name = c.getString(1);
            cu.due = c.getLong(2) - c.getLong(3);
            cu.lastAt = c.getLong(4);
            out.add(cu);
        }
        c.close();
        applyDebtStart(out);
        return out;
    }

    /** When each customer's still-unpaid debt started, so the app can count the days by itself. */
    private void applyDebtStart(List<Customer> list) {
        if (list.isEmpty()) return;
        Map<Long, Customer> byId = new HashMap<>();
        for (Customer cu : list) byId.put(cu.id, cu);

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT customer_id, kind, amount, ts FROM entries WHERE kind<>'" + KIND_NOTE + "' ORDER BY ts ASC, _id ASC", null);
        Map<Long, Long> running = new HashMap<>();
        Map<Long, Long> first = new HashMap<>();
        while (c.moveToNext()) {
            long id = c.getLong(0);
            if (!byId.containsKey(id)) continue;
            String kind = c.getString(1);
            long amount = c.getLong(2);
            long ts = c.getLong(3);
            Long r = running.get(id);
            long bal = r == null ? 0 : r;
            if (KIND_ITEM.equals(kind)) {
                bal += amount;
                if (bal > 0 && !first.containsKey(id)) first.put(id, ts);
            } else if (KIND_PAY.equals(kind)) {
                bal -= amount;
                if (bal <= 0) first.remove(id);
            }
            running.put(id, bal);
        }
        c.close();

        long today = Ui.dayStart(System.currentTimeMillis());
        for (Customer cu : list) {
            Long f = first.get(cu.id);
            cu.firstDueAt = f == null ? 0 : f;
            cu.days = f == null ? 0 : (int) Math.max(0, (today - Ui.dayStart(f)) / (24L * 60L * 60L * 1000L));
        }
    }

    public Customer customer(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT _id,name FROM customers WHERE _id=?",
                new String[]{String.valueOf(id)});
        Customer cu = null;
        if (c.moveToFirst()) {
            cu = new Customer();
            cu.id = c.getLong(0);
            cu.name = c.getString(1);
        }
        c.close();
        return cu;
    }

    public long addCustomer(String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("customers", null, v);
    }

    public void renameCustomer(long id, String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        getWritableDatabase().update("customers", v, "_id=?", new String[]{String.valueOf(id)});
    }

    public void deleteCustomer(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("entries", "customer_id=?", new String[]{String.valueOf(id)});
        db.delete("customers", "_id=?", new String[]{String.valueOf(id)});
    }

    public long totalDue() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(CASE WHEN kind='" + KIND_ITEM + "' THEN amount WHEN kind='" + KIND_PAY + "' THEN -amount ELSE 0 END),0) FROM entries", null);
        long v = c.moveToFirst() ? c.getLong(0) : 0;
        c.close();
        return v;
    }

    public int customerCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM customers", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    // ---------- ledger ----------

    public List<Entry> entries(long customerId) {
        List<Entry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id,kind,name,qty,unit_price,amount,ts,note FROM entries WHERE customer_id=? ORDER BY ts DESC, _id DESC",
                new String[]{String.valueOf(customerId)});
        while (c.moveToNext()) {
            Entry e = new Entry();
            e.id = c.getLong(0);
            e.kind = c.getString(1);
            e.name = c.getString(2);
            e.qty = c.getInt(3);
            e.unitPrice = c.getLong(4);
            e.amount = c.getLong(5);
            e.ts = c.getLong(6);
            e.note = c.getString(7);
            out.add(e);
        }
        c.close();
        return out;
    }

    public long[] totals(long customerId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(CASE WHEN kind='" + KIND_ITEM + "' THEN amount ELSE 0 END),0)," +
                        " IFNULL(SUM(CASE WHEN kind='" + KIND_PAY + "' THEN amount ELSE 0 END),0)" +
                        " FROM entries WHERE customer_id=?", new String[]{String.valueOf(customerId)});
        long total = 0, paid = 0;
        if (c.moveToFirst()) {
            total = c.getLong(0);
            paid = c.getLong(1);
        }
        c.close();
        return new long[]{total, paid};
    }

    public long lastPayment(long customerId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT IFNULL(MAX(ts),0) FROM entries WHERE customer_id=? AND kind='" + KIND_PAY + "'",
                new String[]{String.valueOf(customerId)});
        long ts = c.moveToFirst() ? c.getLong(0) : 0;
        c.close();
        return ts;
    }

    public void addItem(long customerId, long productId, String name, int qty, long unitPrice) {
        ContentValues v = new ContentValues();
        v.put("customer_id", customerId);
        v.put("kind", KIND_ITEM);
        v.put("product_id", productId);
        v.put("name", name);
        v.put("qty", qty);
        v.put("unit_price", unitPrice);
        v.put("amount", unitPrice * qty);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insert("entries", null, v);
    }

    public void addPayment(long customerId, long amount) {
        ContentValues v = new ContentValues();
        v.put("customer_id", customerId);
        v.put("kind", KIND_PAY);
        v.put("name", "");
        v.put("qty", 1);
        v.put("unit_price", amount);
        v.put("amount", amount);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insert("entries", null, v);
    }

    /** The note saved for one customer on one day, or null. */
    public String note(long customerId, long ts) {
        long start = Ui.dayStart(ts);
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT note FROM entries WHERE customer_id=? AND kind=? AND ts>=? AND ts<?" +
                        " ORDER BY _id DESC LIMIT 1",
                new String[]{String.valueOf(customerId), KIND_NOTE, String.valueOf(start),
                        String.valueOf(start + Ui.DAY)});
        String v = c.moveToFirst() ? c.getString(0) : null;
        c.close();
        return v;
    }

    /** One note per customer per day: writing again the same day replaces it. */
    public void setNote(long customerId, long ts, String text) {
        SQLiteDatabase db = getWritableDatabase();
        long start = Ui.dayStart(ts);
        long end = start + 24L * 60L * 60L * 1000L;
        ContentValues v = new ContentValues();
        v.put("note", text);
        int n = db.update("entries", v,
                "customer_id=? AND kind=? AND ts>=? AND ts<?",
                new String[]{String.valueOf(customerId), KIND_NOTE, String.valueOf(start), String.valueOf(end)});
        if (n > 0) return;
        ContentValues ins = new ContentValues();
        ins.put("customer_id", customerId);
        ins.put("kind", KIND_NOTE);
        ins.put("name", "");
        ins.put("qty", 1);
        ins.put("unit_price", 0);
        ins.put("amount", 0);
        ins.put("note", text);
        ins.put("ts", ts);
        db.insert("entries", null, ins);
    }

    public void deleteEntry(long entryId) {
        getWritableDatabase().delete("entries", "_id=?", new String[]{String.valueOf(entryId)});
    }

    // ---------- day close ----------

    public List<DayRow> dayClose(long start, long end) {
        Map<Long, DayRow> rows = new HashMap<>();
        List<DayRow> order = new ArrayList<>();

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT e.customer_id, cu.name, e.kind, e.name, e.qty, e.amount, e.ts, e.note" +
                        " FROM entries e JOIN customers cu ON cu._id=e.customer_id" +
                        " WHERE e.ts>=? AND e.ts<? ORDER BY e.ts ASC, e._id ASC",
                new String[]{String.valueOf(start), String.valueOf(end)});
        while (c.moveToNext()) {
            long id = c.getLong(0);
            DayRow r = rows.get(id);
            if (r == null) {
                r = new DayRow();
                r.customerId = id;
                r.customer = c.getString(1);
                rows.put(id, r);
                order.add(r);
            }
            String kind = c.getString(2);
            String name = c.getString(3);
            int qty = c.getInt(4);
            long amount = c.getLong(5);
            long ts = c.getLong(6);
            String note = c.getString(7);
            if (KIND_ITEM.equals(kind)) {
                String bit = (name == null ? "" : name) + (qty > 1 ? " × " + qty : "");
                r.items = r.items == null ? bit : r.items + "، " + bit;
                r.total += amount;
                if (r.firstTs == 0) r.firstTs = ts;
            } else if (KIND_PAY.equals(kind)) {
                r.paid += amount;
                if (r.firstTs == 0) r.firstTs = ts;
            } else if (KIND_NOTE.equals(kind)) {
                r.note = note;
            }
        }
        c.close();

        for (DayRow r : order) {
            Cursor t = getReadableDatabase().rawQuery(
                    "SELECT IFNULL(SUM(CASE WHEN kind='" + KIND_ITEM + "' THEN amount WHEN kind='" + KIND_PAY + "' THEN -amount ELSE 0 END),0)" +
                            " FROM entries WHERE customer_id=?", new String[]{String.valueOf(r.customerId)});
            r.due = t.moveToFirst() ? t.getLong(0) : 0;
            t.close();
        }
        return order;
    }

    /** Customers who still owed money at the end of the given day (end is exclusive). */
    public List<Customer> debts(long end) {
        List<Customer> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id, name, bal FROM (SELECT c._id AS _id, c.name AS name," +
                        " IFNULL(SUM(CASE WHEN e.kind='" + KIND_ITEM + "' AND e.ts<? THEN e.amount ELSE 0 END),0)" +
                        " - IFNULL(SUM(CASE WHEN e.kind='" + KIND_PAY + "' AND e.ts<? THEN e.amount ELSE 0 END),0) AS bal" +
                        " FROM customers c LEFT JOIN entries e ON e.customer_id=c._id GROUP BY c._id)" +
                        " WHERE bal>0 ORDER BY bal DESC, _id ASC",
                new String[]{String.valueOf(end), String.valueOf(end)});
        while (c.moveToNext()) {
            Customer cu = new Customer();
            cu.id = c.getLong(0);
            cu.name = c.getString(1);
            cu.due = c.getLong(2);
            out.add(cu);
        }
        c.close();
        return out;
    }

    /** Every entry for one customer before the given moment, oldest first. */
    public List<Entry> entriesUpTo(long customerId, long end) {
        List<Entry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id,kind,name,qty,unit_price,amount,ts,note FROM entries WHERE customer_id=? AND ts<?" +
                        " ORDER BY ts ASC, _id ASC",
                new String[]{String.valueOf(customerId), String.valueOf(end)});
        while (c.moveToNext()) {
            Entry e = new Entry();
            e.id = c.getLong(0);
            e.kind = c.getString(1);
            e.name = c.getString(2);
            e.qty = c.getInt(3);
            e.unitPrice = c.getLong(4);
            e.amount = c.getLong(5);
            e.ts = c.getLong(6);
            e.note = c.getString(7);
            out.add(e);
        }
        c.close();
        return out;
    }

    /** When the customer was added to the book. */
    public long createdAt(long customerId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT IFNULL(created_at,0) FROM customers WHERE _id=?",
                new String[]{String.valueOf(customerId)});
        long v = c.moveToFirst() ? c.getLong(0) : 0;
        c.close();
        return v;
    }

    /** Totals for one day: what was taken, what was collected, what is still open. */
    public long[] dayTotals(long start, long end) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(CASE WHEN kind='" + KIND_ITEM + "' THEN amount ELSE 0 END),0)," +
                        " IFNULL(SUM(CASE WHEN kind='" + KIND_PAY + "' THEN amount ELSE 0 END),0)" +
                        " FROM entries WHERE ts>=? AND ts<?",
                new String[]{String.valueOf(start), String.valueOf(end)});
        long taken = 0, paid = 0;
        if (c.moveToFirst()) { taken = c.getLong(0); paid = c.getLong(1); }
        c.close();
        return new long[]{taken, paid};
    }

    public List<Entry> entriesOn(long customerId, long start, long end) {
        List<Entry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id,kind,name,qty,unit_price,amount,ts,note FROM entries WHERE customer_id=? AND ts>=? AND ts<?" +
                        " ORDER BY ts DESC, _id DESC",
                new String[]{String.valueOf(customerId), String.valueOf(start), String.valueOf(end)});
        while (c.moveToNext()) {
            Entry e = new Entry();
            e.id = c.getLong(0);
            e.kind = c.getString(1);
            e.name = c.getString(2);
            e.qty = c.getInt(3);
            e.unitPrice = c.getLong(4);
            e.amount = c.getLong(5);
            e.ts = c.getLong(6);
            e.note = c.getString(7);
            out.add(e);
        }
        c.close();
        return out;
    }

    // ---------- backup ----------

    /** Whole ledger as CSV, ready to share. */
    public String csv() {
        StringBuilder sb = new StringBuilder();
        sb.append("النوع,العميل,الصنف,الكمية,سعر الوحدة,الإجمالي,التاريخ,الوقت,ملاحظة\n");
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT e.kind, cu.name, e.name, e.qty, e.unit_price, e.amount, e.ts, e.note" +
                        " FROM entries e JOIN customers cu ON cu._id=e.customer_id ORDER BY e.ts ASC, e._id ASC", null);
        while (c.moveToNext()) {
            String kind = c.getString(0);
            String label = KIND_ITEM.equals(kind) ? "خد" : KIND_PAY.equals(kind) ? "دفع" : "ملاحظة";
            long ts = c.getLong(6);
            sb.append(csvCell(label)).append(',')
                    .append(csvCell(c.getString(1))).append(',')
                    .append(csvCell(c.getString(2))).append(',')
                    .append(c.getInt(3)).append(',')
                    .append(Ui.money(c.getLong(4))).append(',')
                    .append(Ui.money(c.getLong(5))).append(',')
                    .append(Ui.date(ts)).append(',')
                    .append(Ui.time(ts)).append(',')
                    .append(csvCell(c.getString(7))).append('\n');
        }
        c.close();
        sb.append('\n').append("العميل,الفاضل عليه\n");
        for (Customer cu : customers("")) {
            sb.append(csvCell(cu.name)).append(',').append(Ui.money(cu.due)).append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String s) {
        if (s == null) return "";
        String v = s.replace("\"", "\"\"");
        if (v.indexOf(',') >= 0 || v.indexOf('\n') >= 0) v = "\"" + v + "\"";
        return v;
    }

    public void wipe() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("entries", null, null);
        db.delete("customers", null, null);
        db.delete("products", null, null);
    }

    public static class Recent {
        public String name;
        public String customer;
        public String kind;
        public long amount;
        public long ts;
    }

    public List<Recent> recent(int limit) {
        List<Recent> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT e.name, e.kind, e.amount, e.ts, cu.name FROM entries e" +
                        " JOIN customers cu ON cu._id = e.customer_id" +
                        " ORDER BY e.ts DESC, e._id DESC LIMIT " + Math.max(1, limit), null);
        while (c.moveToNext()) {
            Recent r = new Recent();
            r.name = c.getString(0);
            r.kind = c.getString(1);
            r.amount = c.getLong(2);
            r.ts = c.getLong(3);
            r.customer = c.getString(4);
            out.add(r);
        }
        c.close();
        return out;
    }

    /** Unused helper kept for calendar maths in one place. */
    static Calendar cal(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c;
    }
}
