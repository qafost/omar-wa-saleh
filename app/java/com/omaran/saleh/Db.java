package com.omaran.saleh;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Local, offline database: products, customers and the ledger entries. */
public class Db extends SQLiteOpenHelper {

    public static final String KIND_ITEM = "item";
    public static final String KIND_PAY = "pay";

    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) {
        super(c, "omar.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE products(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "price INTEGER NOT NULL DEFAULT 0," +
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
                "ts INTEGER)");
        db.execSQL("CREATE INDEX idx_entries_customer ON entries(customer_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 — nothing to migrate yet
    }

    // ---------- models ----------

    public static class Product {
        public long id;
        public String name;
        public long price;
    }

    public static class Customer {
        public long id;
        public String name;
        public long due;
        public long lastAt;
    }

    public static class Entry {
        public long id;
        public String kind;
        public String name;
        public int qty;
        public long unitPrice;
        public long amount;
        public long ts;
    }

    // ---------- products ----------

    public List<Product> products(String query) {
        List<Product> out = new ArrayList<>();
        String q = query == null ? "" : query.trim();
        Cursor c;
        if (q.isEmpty()) {
            c = getReadableDatabase().rawQuery("SELECT _id,name,price FROM products ORDER BY name COLLATE NOCASE", null);
        } else {
            c = getReadableDatabase().rawQuery(
                    "SELECT _id,name,price FROM products WHERE name LIKE ? ORDER BY name COLLATE NOCASE",
                    new String[]{"%" + q + "%"});
        }
        while (c.moveToNext()) {
            Product p = new Product();
            p.id = c.getLong(0);
            p.name = c.getString(1);
            p.price = c.getLong(2);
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
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("price", price);
        v.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("products", null, v);
    }

    public void updateProduct(long id, String name, long price) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("price", price);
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
                        " IFNULL(MAX(e.ts), c.created_at) AS last" +
                        " FROM customers c LEFT JOIN entries e ON e.customer_id=c._id" +
                        where +
                        " GROUP BY c._id ORDER BY last DESC", args);
        while (c.moveToNext()) {
            Customer cu = new Customer();
            cu.id = c.getLong(0);
            cu.name = c.getString(1);
            cu.due = c.getLong(2) - c.getLong(3);
            cu.lastAt = c.getLong(4);
            out.add(cu);
        }
        c.close();
        return out;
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
                "SELECT IFNULL(SUM(CASE WHEN kind='" + KIND_ITEM + "' THEN amount ELSE -amount END),0) FROM entries", null);
        long v = c.moveToFirst() ? c.getLong(0) : 0;
        c.close();
        return v;
    }

    // ---------- ledger ----------

    public List<Entry> entries(long customerId) {
        List<Entry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT _id,kind,name,qty,unit_price,amount,ts FROM entries WHERE customer_id=? ORDER BY ts DESC, _id DESC",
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


    public static class Recent {
        public String name;
        public String customer;
        public String kind;
        public long amount;
        public long ts;
    }

    public int customerCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM customers", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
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

    public void deleteEntry(long entryId) {
        getWritableDatabase().delete("entries", "_id=?", new String[]{String.valueOf(entryId)});
    }
}
