package com.anir.cashier;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class Db extends SQLiteOpenHelper {
    private static final String NAME = "cashier.db";
    private static final int VERSION = 2;
    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    public static synchronized void resetForTests() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    private Db(Context c) {
        super(c, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE products(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                + " barcode TEXT, price INTEGER NOT NULL DEFAULT 0, cost INTEGER NOT NULL DEFAULT 0,"
                + " stock INTEGER NOT NULL DEFAULT 0, tracked INTEGER NOT NULL DEFAULT 1,"
                + " unit TEXT, category TEXT, active INTEGER NOT NULL DEFAULT 1)");
        d.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL,"
                + " cashier TEXT, kind TEXT NOT NULL DEFAULT 'sale', subtotal INTEGER NOT NULL DEFAULT 0,"
                + " discount INTEGER NOT NULL DEFAULT 0, tax INTEGER NOT NULL DEFAULT 0,"
                + " total INTEGER NOT NULL DEFAULT 0, tender TEXT, paid INTEGER NOT NULL DEFAULT 0,"
                + " change INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL DEFAULT 'completed',"
                + " ref_sale INTEGER, note TEXT, shift_id INTEGER, demo INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE sale_items(id INTEGER PRIMARY KEY AUTOINCREMENT, sale_id INTEGER NOT NULL,"
                + " product_id INTEGER, name TEXT, price INTEGER, qty INTEGER, total INTEGER,"
                + " cost INTEGER NOT NULL DEFAULT 0, discount INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, opened_at INTEGER NOT NULL,"
                + " closed_at INTEGER, opening_cash INTEGER NOT NULL DEFAULT 0, counted_cash INTEGER,"
                + " cashier TEXT, status TEXT NOT NULL DEFAULT 'open')");
        d.execSQL("CREATE TABLE settings(k TEXT PRIMARY KEY, v TEXT)");
        d.execSQL("CREATE TABLE held(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL,"
                + " label TEXT, data TEXT)");
        d.execSQL("CREATE INDEX idx_sales_ts ON sales(ts)");
        d.execSQL("CREATE INDEX idx_items_sale ON sale_items(sale_id)");
        d.execSQL("CREATE INDEX idx_products_barcode ON products(barcode)");
        seed(d);
    }

    @Override
    public void onUpgrade(SQLiteDatabase d, int o, int n) {
        if (o < 2) {
            try { d.execSQL("ALTER TABLE sale_items ADD COLUMN cost INTEGER NOT NULL DEFAULT 0"); } catch (Exception ignored) {}
            try { d.execSQL("ALTER TABLE sale_items ADD COLUMN discount INTEGER NOT NULL DEFAULT 0"); } catch (Exception ignored) {}
            d.execSQL("CREATE TABLE IF NOT EXISTS held(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL,"
                    + " label TEXT, data TEXT)");
        }
    }

    private void seed(SQLiteDatabase d) {
        String[][] rows = {
                {"قهوة تركي", "1001", "25", "0", "60", "مشروبات"},
                {"شاي", "1002", "10", "0", "80", "مشروبات"},
                {"مياه معدنية", "1003", "5", "0", "120", "مشروبات"},
                {"عصير برتقال", "1004", "18", "0", "40", "مشروبات"},
                {"نسكافيه", "1005", "20", "0", "35", "مشروبات"},
                {"ساندويتش جبنة", "2001", "30", "0", "25", "أكل"},
                {"ساندويتش تونة", "2002", "35", "0", "20", "أكل"},
                {"بيتزا صغيرة", "2003", "45", "0", "15", "أكل"},
                {"شيبسي", "3001", "10", "0", "50", "سناكس"},
                {"بسكويت", "3002", "8", "0", "45", "سناكس"},
                {"شوكولاتة", "3003", "15", "0", "30", "حلويات"},
                {"كيكة", "3004", "22", "0", "12", "حلويات"},
        };
        for (String[] r : rows) {
            ContentValues v = new ContentValues();
            v.put("name", r[0]);
            v.put("barcode", r[1]);
            v.put("price", Long.parseLong(r[2]) * 100);
            v.put("cost", 0);
            v.put("stock", Integer.parseInt(r[4]));
            v.put("tracked", 1);
            v.put("unit", "قطعة");
            v.put("category", r[5]);
            d.insert("products", null, v);
        }
        ContentValues s = new ContentValues();
        s.put("k", "seeded");
        s.put("v", "1");
        d.insert("settings", null, s);
    }

    // ---------- settings ----------
    public String get(String k, String def) {
        Cursor c = getReadableDatabase().rawQuery("SELECT v FROM settings WHERE k=?", new String[]{k});
        String out = def;
        if (c.moveToFirst()) out = c.getString(0);
        c.close();
        return out;
    }

    public long getLong(String k, long def) {
        try {
            return Long.parseLong(get(k, String.valueOf(def)));
        } catch (Exception e) {
            return def;
        }
    }

    public void set(String k, String v) {
        ContentValues cv = new ContentValues();
        cv.put("k", k);
        cv.put("v", v);
        getWritableDatabase().insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public static String hashPin(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = md.digest(("anir-cashier:" + pin).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            return pin;
        }
    }

    public boolean checkPin(String pin) {
        return hashPin(pin).equals(get("pin_hash", hashPin("1234")));
    }

    // ---------- products ----------
    private Model.Product readProduct(Cursor c) {
        Model.Product p = new Model.Product();
        p.id = c.getLong(c.getColumnIndexOrThrow("id"));
        p.name = c.getString(c.getColumnIndexOrThrow("name"));
        p.barcode = c.getString(c.getColumnIndexOrThrow("barcode"));
        p.price = c.getLong(c.getColumnIndexOrThrow("price"));
        p.cost = c.getLong(c.getColumnIndexOrThrow("cost"));
        p.stock = c.getInt(c.getColumnIndexOrThrow("stock"));
        p.tracked = c.getInt(c.getColumnIndexOrThrow("tracked")) == 1;
        p.unit = c.getString(c.getColumnIndexOrThrow("unit"));
        p.category = c.getString(c.getColumnIndexOrThrow("category"));
        return p;
    }

    public List<Model.Product> products(String query, String category) {
        StringBuilder sql = new StringBuilder("SELECT * FROM products WHERE active=1");
        List<String> args = new ArrayList<>();
        if (category != null && !category.isEmpty() && !"الكل".equals(category)) {
            sql.append(" AND category=?");
            args.add(category);
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (name LIKE ? OR barcode LIKE ?)");
            args.add("%" + query.trim() + "%");
            args.add("%" + query.trim() + "%");
        }
        sql.append(" ORDER BY name");
        List<Model.Product> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) out.add(readProduct(c));
        c.close();
        return out;
    }

    public Model.Product byBarcode(String code) {
        if (code == null || code.trim().isEmpty()) return null;
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM products WHERE active=1 AND barcode=?", new String[]{code.trim()});
        Model.Product p = c.moveToFirst() ? readProduct(c) : null;
        c.close();
        return p;
    }

    public List<String> categories() {
        List<String> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT DISTINCT category FROM products WHERE active=1 AND category IS NOT NULL ORDER BY category", null);
        while (c.moveToNext()) out.add(c.getString(0));
        c.close();
        return out;
    }

    public long saveProduct(Model.Product p) {
        ContentValues v = new ContentValues();
        v.put("name", p.name);
        v.put("barcode", p.barcode);
        v.put("price", p.price);
        v.put("cost", p.cost);
        v.put("stock", p.stock);
        v.put("tracked", p.tracked ? 1 : 0);
        v.put("unit", p.unit);
        v.put("category", p.category);
        if (p.id > 0) {
            getWritableDatabase().update("products", v, "id=?", new String[]{String.valueOf(p.id)});
            return p.id;
        }
        return getWritableDatabase().insert("products", null, v);
    }

    public void archiveProduct(long id) {
        ContentValues v = new ContentValues();
        v.put("active", 0);
        getWritableDatabase().update("products", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void adjustStock(long id, int delta) {
        getWritableDatabase().execSQL("UPDATE products SET stock=stock+? WHERE id=?", new Object[]{delta, id});
    }

    public List<Model.Product> lowStock(int threshold) {
        List<Model.Product> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM products WHERE active=1 AND tracked=1 AND stock<=? ORDER BY stock", new String[]{String.valueOf(threshold)});
        while (c.moveToNext()) out.add(readProduct(c));
        c.close();
        return out;
    }

    // ---------- sales ----------
    public long saveSale(Model.Sale s, List<Model.Line> lines) {
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("ts", s.ts);
            v.put("cashier", s.cashier);
            v.put("kind", s.kind);
            v.put("subtotal", s.subtotal);
            v.put("discount", s.discount);
            v.put("tax", s.tax);
            v.put("total", s.total);
            v.put("tender", s.tender);
            v.put("paid", s.paid);
            v.put("change", s.change);
            v.put("status", s.status);
            v.put("ref_sale", s.refSale);
            v.put("note", s.note);
            v.put("shift_id", s.shiftId);
            v.put("demo", s.demo ? 1 : 0);
            long id = d.insertOrThrow("sales", null, v);
            for (Model.Line l : lines) {
                ContentValues iv = new ContentValues();
                iv.put("sale_id", id);
                iv.put("product_id", l.productId);
                iv.put("name", l.name);
                iv.put("price", l.price);
                iv.put("qty", l.qty);
                iv.put("total", l.total());
                iv.put("cost", l.cost);
                iv.put("discount", l.discount);
                d.insert("sale_items", null, iv);
                if (l.productId > 0 && !s.demo) {
                    d.execSQL("UPDATE products SET stock=stock+? WHERE id=? AND tracked=1",
                            new Object[]{s.kind.equals("refund") ? l.qty : -l.qty, l.productId});
                }
            }
            if (s.kind.equals("refund") && s.refSale > 0) {
                ContentValues sv = new ContentValues();
                sv.put("status", fullyRefunded(d, s.refSale) ? "refunded" : "partial");
                d.update("sales", sv, "id=?", new String[]{String.valueOf(s.refSale)});
            }
            d.setTransactionSuccessful();
            return id;
        } finally {
            d.endTransaction();
        }
    }

    private boolean fullyRefunded(SQLiteDatabase d, long saleId) {
        Cursor c = d.rawQuery("SELECT (SELECT SUM(qty) FROM sale_items WHERE sale_id=?),"
                + " (SELECT COALESCE(SUM(si.qty),0) FROM sale_items si JOIN sales s ON s.id=si.sale_id"
                + " WHERE s.kind='refund' AND s.ref_sale=?)", new String[]{String.valueOf(saleId), String.valueOf(saleId)});
        boolean done = false;
        if (c.moveToFirst()) {
            int sold = c.getInt(0);
            int back = c.getInt(1);
            done = sold > 0 && back >= sold;
        }
        c.close();
        return done;
    }

    public int refundedQty(long saleId, String name) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(si.qty),0) FROM sale_items si"
                + " JOIN sales s ON s.id=si.sale_id WHERE s.kind='refund' AND s.ref_sale=? AND si.name=?",
                new String[]{String.valueOf(saleId), name});
        int q = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return q;
    }

    public void saveHeld(String label, String data) {
        ContentValues v = new ContentValues();
        v.put("ts", System.currentTimeMillis());
        v.put("label", label);
        v.put("data", data);
        getWritableDatabase().insert("held", null, v);
    }

    public java.util.List<String[]> heldSales() {
        java.util.List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id, ts, label, data FROM held ORDER BY id DESC", null);
        while (c.moveToNext()) out.add(new String[]{c.getString(0), c.getString(1), c.getString(2), c.getString(3)});
        c.close();
        return out;
    }

    public void deleteHeld(long id) {
        getWritableDatabase().delete("held", "id=?", new String[]{String.valueOf(id)});
    }

    public long profit(long from, long to) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM((s.subtotal - s.discount)"
                        + " - (CASE WHEN s.kind='refund' THEN -1 ELSE 1 END) * COALESCE(it.cost,0)),0)"
                        + " FROM sales s LEFT JOIN"
                        + " (SELECT sale_id, SUM(cost*qty) AS cost FROM sale_items GROUP BY sale_id) it"
                        + " ON it.sale_id = s.id"
                        + " WHERE s.ts>=? AND s.ts<? AND s.demo=0",
                new String[]{String.valueOf(from), String.valueOf(to)});
        long p = c.moveToFirst() ? c.getLong(0) : 0;
        c.close();
        return p;
    }

    private Model.Sale readSale(Cursor c) {
        Model.Sale s = new Model.Sale();
        s.id = c.getLong(c.getColumnIndexOrThrow("id"));
        s.ts = c.getLong(c.getColumnIndexOrThrow("ts"));
        s.cashier = c.getString(c.getColumnIndexOrThrow("cashier"));
        s.kind = c.getString(c.getColumnIndexOrThrow("kind"));
        s.subtotal = c.getLong(c.getColumnIndexOrThrow("subtotal"));
        s.discount = c.getLong(c.getColumnIndexOrThrow("discount"));
        s.tax = c.getLong(c.getColumnIndexOrThrow("tax"));
        s.total = c.getLong(c.getColumnIndexOrThrow("total"));
        s.tender = c.getString(c.getColumnIndexOrThrow("tender"));
        s.paid = c.getLong(c.getColumnIndexOrThrow("paid"));
        s.change = c.getLong(c.getColumnIndexOrThrow("change"));
        s.status = c.getString(c.getColumnIndexOrThrow("status"));
        s.refSale = c.getLong(c.getColumnIndexOrThrow("ref_sale"));
        s.note = c.getString(c.getColumnIndexOrThrow("note"));
        s.shiftId = c.getLong(c.getColumnIndexOrThrow("shift_id"));
        s.demo = c.getInt(c.getColumnIndexOrThrow("demo")) == 1;
        return s;
    }

    public Model.Sale sale(long id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM sales WHERE id=?", new String[]{String.valueOf(id)});
        Model.Sale s = c.moveToFirst() ? readSale(c) : null;
        c.close();
        return s;
    }

    public List<Model.Line> items(long saleId) {
        List<Model.Line> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM sale_items WHERE sale_id=? ORDER BY id", new String[]{String.valueOf(saleId)});
        while (c.moveToNext()) {
            Model.Line l = new Model.Line();
            l.productId = c.getLong(c.getColumnIndexOrThrow("product_id"));
            l.name = c.getString(c.getColumnIndexOrThrow("name"));
            l.price = c.getLong(c.getColumnIndexOrThrow("price"));
            l.qty = c.getInt(c.getColumnIndexOrThrow("qty"));
            l.cost = c.getLong(c.getColumnIndexOrThrow("cost"));
            l.discount = c.getLong(c.getColumnIndexOrThrow("discount"));
            out.add(l);
        }
        c.close();
        return out;
    }

    public List<Model.Sale> sales(long from, long to, String query, int limit) {
        StringBuilder sql = new StringBuilder("SELECT * FROM sales WHERE ts>=? AND ts<?");
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(from));
        args.add(String.valueOf(to));
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (CAST(id AS TEXT) LIKE ? OR cashier LIKE ? OR note LIKE ?)");
            for (int i = 0; i < 3; i++) args.add("%" + query.trim() + "%");
        }
        sql.append(" ORDER BY ts DESC LIMIT ").append(limit);
        List<Model.Sale> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) out.add(readSale(c));
        c.close();
        return out;
    }

    public Model.Totals totals(long from, long to) {
        return totalsWhere("ts>=? AND ts<?", new String[]{String.valueOf(from), String.valueOf(to)});
    }

    public Model.Totals totalsForShift(long shiftId) {
        return totalsWhere("shift_id=?", new String[]{String.valueOf(shiftId)});
    }

    private Model.Totals totalsWhere(String where, String[] args) {
        Model.Totals t = new Model.Totals();
        Cursor c = getReadableDatabase().rawQuery("SELECT "
                + "SUM(CASE WHEN kind='sale' AND demo=0 THEN 1 ELSE 0 END),"
                + "SUM(CASE WHEN kind='sale' AND demo=0 THEN total ELSE 0 END),"
                + "SUM(CASE WHEN kind='sale' AND demo=0 AND tender='cash' THEN total ELSE 0 END),"
                + "SUM(CASE WHEN kind='sale' AND demo=1 THEN total ELSE 0 END),"
                + "SUM(CASE WHEN kind='refund' AND demo=0 THEN 1 ELSE 0 END),"
                + "SUM(CASE WHEN kind='refund' AND demo=0 THEN total ELSE 0 END),"
                + "SUM(CASE WHEN kind='refund' AND demo=0 AND tender='cash' THEN total ELSE 0 END),"
                + "SUM(CASE WHEN demo=0 THEN discount ELSE 0 END),SUM(CASE WHEN demo=0 THEN tax ELSE 0 END)"
                + " FROM sales WHERE " + where, args);
        if (c.moveToFirst()) {
            t.salesCount = c.getInt(0);
            t.salesTotal = c.getLong(1);
            t.cashTotal = c.getLong(2);
            t.cardTotal = c.getLong(3);
            t.refundCount = c.getInt(4);
            t.refundTotal = c.getLong(5);
            t.cashRefund = c.getLong(6);
            t.discount = c.getLong(7);
            t.tax = c.getLong(8);
        }
        c.close();
        return t;
    }

    public List<Model.Top> topProducts(long from, long to, int limit) {
        List<Model.Top> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT sale_items.name, SUM(sale_items.qty), SUM(sale_items.total)"
                + " FROM sale_items JOIN sales ON sales.id=sale_items.sale_id"
                + " WHERE sales.ts>=? AND sales.ts<? AND sales.kind='sale' AND sales.demo=0"
                + " GROUP BY sale_items.name ORDER BY SUM(sale_items.qty) DESC LIMIT " + limit,
                new String[]{String.valueOf(from), String.valueOf(to)});
        while (c.moveToNext()) {
            Model.Top t = new Model.Top();
            t.name = c.getString(0);
            t.qty = c.getInt(1);
            t.total = c.getLong(2);
            out.add(t);
        }
        c.close();
        return out;
    }

    public long[] dailyTotals(long from, int days) {
        long[] out = new long[days];
        for (int i = 0; i < days; i++) {
            long s = from + i * 86400000L;
            Cursor c = getReadableDatabase().rawQuery(
                    "SELECT SUM(total) FROM sales WHERE demo=0 AND ts>=? AND ts<?", new String[]{String.valueOf(s), String.valueOf(s + 86400000L)});
            out[i] = c.moveToFirst() ? c.getLong(0) : 0;
            c.close();
        }
        return out;
    }

    // ---------- shifts ----------
    public Model.Shift openShiftRow() {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM shifts WHERE status='open' ORDER BY id DESC LIMIT 1", null);
        Model.Shift s = c.moveToFirst() ? readShift(c) : null;
        c.close();
        return s;
    }

    private Model.Shift readShift(Cursor c) {
        Model.Shift s = new Model.Shift();
        s.id = c.getLong(c.getColumnIndexOrThrow("id"));
        s.openedAt = c.getLong(c.getColumnIndexOrThrow("opened_at"));
        s.closedAt = c.getLong(c.getColumnIndexOrThrow("closed_at"));
        s.openingCash = c.getLong(c.getColumnIndexOrThrow("opening_cash"));
        s.countedCash = c.getLong(c.getColumnIndexOrThrow("counted_cash"));
        s.cashier = c.getString(c.getColumnIndexOrThrow("cashier"));
        s.status = c.getString(c.getColumnIndexOrThrow("status"));
        return s;
    }

    public long openShift(long openingCash, String cashier) {
        ContentValues v = new ContentValues();
        v.put("opened_at", System.currentTimeMillis());
        v.put("opening_cash", openingCash);
        v.put("cashier", cashier);
        v.put("status", "open");
        return getWritableDatabase().insert("shifts", null, v);
    }

    public void closeShift(long id, long counted) {
        ContentValues v = new ContentValues();
        v.put("closed_at", System.currentTimeMillis());
        v.put("counted_cash", counted);
        v.put("status", "closed");
        getWritableDatabase().update("shifts", v, "id=?", new String[]{String.valueOf(id)});
    }

    public List<Model.Shift> shifts(int limit) {
        List<Model.Shift> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM shifts ORDER BY id DESC LIMIT " + limit, null);
        while (c.moveToNext()) out.add(readShift(c));
        c.close();
        return out;
    }

    /** Returns null when the file is a valid Anir Cashier database, otherwise a short Arabic reason. */
    public static String validateBackup(java.io.File f) {
        if (f == null || !f.exists()) return "الملف مش موجود";
        if (f.length() < 512) return "الملف صغير جداً أو مش قاعدة بيانات";
        if (f.length() > 200L * 1024L * 1024L) return "الملف أكبر من اللازم";
        SQLiteDatabase d = null;
        try {
            d = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            String[] required = {"products", "sales", "sale_items", "shifts", "settings"};
            for (String t : required) {
                Cursor c = d.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", new String[]{t});
                boolean ok = c.moveToFirst();
                c.close();
                if (!ok) return "الملف مش نسخة من أنير كاشير (جدول " + t + " ناقص)";
            }
            String[] cols = {"id", "ts", "kind", "total", "tender", "demo", "shift_id"};
            java.util.HashSet<String> have = new java.util.HashSet<>();
            Cursor tc = d.rawQuery("PRAGMA table_info(sales)", null);
            while (tc.moveToNext()) have.add(tc.getString(tc.getColumnIndexOrThrow("name")));
            tc.close();
            for (String c : cols) if (!have.contains(c)) return "نسخة قديمة أو مختلفة (عمود " + c + " ناقص)";
            Cursor sc = d.rawQuery("SELECT v FROM settings WHERE k='seeded'", null);
            boolean seeded = sc.moveToFirst();
            sc.close();
            if (!seeded) return "الملف مش نسخة من أنير كاشير";
            Cursor ic = d.rawQuery("PRAGMA integrity_check", null);
            String res = ic.moveToFirst() ? ic.getString(0) : "fail";
            ic.close();
            if (!"ok".equalsIgnoreCase(res)) return "الملف تالف (integrity_check: " + res + ")";
            return null;
        } catch (Exception e) {
            return "الملف مش قاعدة بيانات صالحة";
        } finally {
            if (d != null) {
                try { d.close(); } catch (Exception ignored) {}
            }
        }
    }

    public String dbPath() {
        return getWritableDatabase().getPath();
    }
}
