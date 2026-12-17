package com.anir.cashier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AppFlowTest {

    private static final String SHOTS = "/downloads/shots";

    private MainActivity activity;

    @Before
    public void setUp() {
        Db.resetForTests();
        RuntimeEnvironment.getApplication().deleteDatabase("cashier.db");
        new File(SHOTS).mkdirs();
    }

    private MainActivity launch() {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        activity = c.get();
        return activity;
    }

    private MainActivity launchNoPin() {
        Db.get(RuntimeEnvironment.getApplication()).set("pin_enabled", "0");
        return launch();
    }

    // ---------- helpers ----------
    private TextView findText(View root, String text) {
        TextView exact = find(root, text, true);
        return exact != null ? exact : find(root, text, false);
    }

    private TextView find(View root, String text, boolean exact) {
        if (root instanceof TextView) {
            CharSequence t = ((TextView) root).getText();
            if (t != null && (exact ? t.toString().equals(text) : t.toString().contains(text))) return (TextView) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = find(g.getChildAt(i), text, exact);
                if (r != null) return r;
            }
        }
        return null;
    }

    private boolean clickText(String text) {
        View root = activity.getWindow().getDecorView();
        TextView v = findText(root, text);
        if (v == null) return false;
        View target = v;
        while (target != null) {
            if (target.isClickable()) {
                target.performClick();
                settle();
                return true;
            }
            target = (target.getParent() instanceof View) ? (View) target.getParent() : null;
        }
        v.performClick();
        settle();
        return true;
    }

    private void settle() {
        ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS);
    }

    private void layout() {
        View root = activity.getWindow().getDecorView();
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
    }

    private void shot(String name) {
        layout();
        View root = activity.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        root.draw(canvas);
        try (FileOutputStream out = new FileOutputStream(new File(SHOTS, name + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ---------- tests ----------
    @Test
    public void loginWithPin() {
        launch();
        shot("01-login");
        assertNotNull(findText(activity.getWindow().getDecorView(), "أدخل رقم الكاشير"));
        clickText("1");
        clickText("2");
        clickText("3");
        clickText("4");
        clickText("دخول");
        assertNotNull("sell screen after login", findText(activity.getWindow().getDecorView(), "السلة"));
    }

    @Test
    public void cashSaleEndToEnd() {
        launchNoPin();
        shot("02-sell");
        assertTrue(clickText("قهوة تركي"));
        assertTrue(clickText("شاي"));
        shot("03-sell-cart");

        assertTrue(clickText("الدفع"));
        shot("04-cart");
        assertTrue(clickText("متابعة الدفع"));
        shot("05-pay-cash");

        assertTrue(clickText("100"));
        assertTrue(clickText("تأكيد الدفع النقدي"));
        shot("06-receipt");

        List<Model.Sale> sales = Db.get(activity).sales(0, System.currentTimeMillis() + 1000, "", 10);
        assertEquals(1, sales.size());
        Model.Sale s = sales.get(0);
        assertEquals("cash", s.tender);
        assertEquals(3500, s.total); // 25.00 + 10.00
        assertEquals(10000, s.paid);
        assertEquals(6500, s.change);

        Model.Product coffee = Db.get(activity).byBarcode("1001");
        assertEquals(59, coffee.stock);
    }

    @Test
    public void cardDemoIsMarkedDemo() {
        launchNoPin();
        clickText("قهوة تركي");
        clickText("الدفع");
        clickText("متابعة الدفع");
        assertTrue(clickText("بطاقة (تجريبي)"));
        shot("07-pay-card");
        assertTrue(clickText("بدء محاكاة الدفع"));
        ShadowLooper.idleMainLooper(5, TimeUnit.SECONDS);
        shot("08-pay-card-result");
        assertTrue(clickText("حفظ الفاتورة (تجريبي)"));
        shot("09-receipt-demo");

        List<Model.Sale> sales = Db.get(activity).sales(0, System.currentTimeMillis() + 1000, "", 10);
        assertEquals(1, sales.size());
        assertTrue(sales.get(0).demo);
        assertEquals("card_demo", sales.get(0).tender);
        String receipt = Receipts.text(activity, sales.get(0), Db.get(activity).items(sales.get(0).id));
        assertTrue(receipt.contains("وضع تجريبي"));
        // a simulated card sale must not touch real stock or real money totals
        assertEquals(60, Db.get(activity).byBarcode("1001").stock);
        Model.Totals t = Db.get(activity).totals(0, System.currentTimeMillis() + 1000);
        assertEquals(0, t.salesTotal);
        assertEquals(0, t.net());
        assertEquals(2500, t.cardTotal);
        assertEquals(0, t.expectedCash(0));
    }

    @Test
    public void refundRestoresStock() {
        launchNoPin();
        clickText("قهوة تركي");
        clickText("الدفع");
        clickText("متابعة الدفع");
        clickText("المبلغ");
        clickText("تأكيد الدفع النقدي");
        assertEquals(59, Db.get(activity).byBarcode("1001").stock);

        assertTrue(clickText("إرجاع جزء من الفاتورة"));
        assertTrue(clickText("تأكيد الإرجاع"));
        assertTrue(clickInDialog("تأكيد"));
        shot("10-refund-receipt");

        assertEquals(60, Db.get(activity).byBarcode("1001").stock);
        List<Model.Sale> sales = Db.get(activity).sales(0, System.currentTimeMillis() + 1000, "", 10);
        assertEquals(2, sales.size());
        Model.Sale refund = null;
        for (Model.Sale s : sales) if (s.kind.equals("refund")) refund = s;
        assertNotNull(refund);
        assertEquals(-2500, refund.total);
    }

    @Test
    public void demoRefundDoesNotTouchStock() {
        launchNoPin();
        clickText("قهوة تركي");
        clickText("الدفع");
        clickText("متابعة الدفع");
        clickText("بطاقة (تجريبي)");
        clickText("بدء محاكاة الدفع");
        ShadowLooper.idleMainLooper(5, TimeUnit.SECONDS);
        clickText("حفظ الفاتورة (تجريبي)");
        assertTrue(clickText("إرجاع جزء من الفاتورة"));
        assertTrue(clickText("تأكيد الإرجاع"));
        assertTrue(clickInDialog("تأكيد"));
        assertEquals(60, Db.get(activity).byBarcode("1001").stock);
        Model.Totals t = Db.get(activity).totals(0, System.currentTimeMillis() + 1000);
        assertEquals(0, t.net());
        assertEquals(0, t.salesCount);
        assertEquals(0, t.refundCount);
    }

    @Test
    public void scannedBarcodeAddsProduct() {
        launchNoPin();
        activity.onScanResult("1001");
        settle();
        assertEquals(1, activity.cart.size());
        assertEquals("قهوة تركي", activity.cart.get(0).name);
    }

    private void oneCashSale() {
        activity.showTab(0);
        settle();
        clickText("قهوة تركي");
        clickText("الدفع");
        clickText("متابعة الدفع");
        clickText("المبلغ");
        clickText("تأكيد الدفع النقدي");
    }

    private void copy(java.io.File from, java.io.File to) throws Exception {
        try (java.io.FileInputStream in = new java.io.FileInputStream(from);
             java.io.FileOutputStream out = new java.io.FileOutputStream(to)) {
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
        }
    }

    @Test
    public void upgradesV1DatabaseInPlace() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        app.deleteDatabase("cashier.db");
        Db.resetForTests();
        java.io.File f = app.getDatabasePath("cashier.db");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        android.database.sqlite.SQLiteDatabase d = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(f, null);
        d.execSQL("CREATE TABLE products(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, barcode TEXT,"
                + " price INTEGER NOT NULL DEFAULT 0, cost INTEGER NOT NULL DEFAULT 0, stock INTEGER NOT NULL DEFAULT 0,"
                + " tracked INTEGER NOT NULL DEFAULT 1, unit TEXT, category TEXT, active INTEGER NOT NULL DEFAULT 1)");
        d.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL, cashier TEXT,"
                + " kind TEXT NOT NULL DEFAULT 'sale', subtotal INTEGER NOT NULL DEFAULT 0, discount INTEGER NOT NULL DEFAULT 0,"
                + " tax INTEGER NOT NULL DEFAULT 0, total INTEGER NOT NULL DEFAULT 0, tender TEXT, paid INTEGER NOT NULL DEFAULT 0,"
                + " change INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL DEFAULT 'completed', ref_sale INTEGER, note TEXT,"
                + " shift_id INTEGER, demo INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE sale_items(id INTEGER PRIMARY KEY AUTOINCREMENT, sale_id INTEGER NOT NULL,"
                + " product_id INTEGER, name TEXT, price INTEGER, qty INTEGER, total INTEGER)");
        d.execSQL("CREATE TABLE shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, opened_at INTEGER NOT NULL, closed_at INTEGER,"
                + " opening_cash INTEGER NOT NULL DEFAULT 0, counted_cash INTEGER, cashier TEXT, status TEXT NOT NULL DEFAULT 'open')");
        d.execSQL("CREATE TABLE settings(k TEXT PRIMARY KEY, v TEXT)");
        d.execSQL("INSERT INTO products(name,barcode,price,stock,tracked,category) VALUES('قهوة','1001',2500,10,1,'مشروبات')");
        d.execSQL("INSERT INTO sales(ts,cashier,kind,subtotal,total,tender,status,demo) VALUES(1,'أنير','sale',2500,2500,'cash','completed',0)");
        d.execSQL("INSERT INTO sale_items(sale_id,product_id,name,price,qty,total) VALUES(1,1,'قهوة',2500,1,2500)");
        d.execSQL("INSERT INTO settings(k,v) VALUES('seeded','1')");
        d.setVersion(1);
        d.close();

        Db db = Db.get(app);
        assertEquals(1, db.sales(0, System.currentTimeMillis() + 1000, "", 10).size());
        java.util.HashSet<String> cols = new java.util.HashSet<>();
        android.database.Cursor c = db.getReadableDatabase().rawQuery("PRAGMA table_info(sale_items)", null);
        while (c.moveToNext()) cols.add(c.getString(c.getColumnIndexOrThrow("name")));
        c.close();
        assertTrue("cost column added", cols.contains("cost"));
        assertTrue("discount column added", cols.contains("discount"));
        assertEquals(2500, db.items(1).get(0).price);
        assertEquals(10, db.byBarcode("1001").stock);
    }

    @Test
    public void backupValidationAcceptsRealBackupAndRejectsOthers() throws Exception {
        launchNoPin();
        oneCashSale();
        java.io.File live = activity.getDatabasePath("cashier.db");
        java.io.File good = new java.io.File("/tmp/good-backup.db");
        copy(live, good);
        assertNull(Db.validateBackup(good));

        java.io.File other = new java.io.File("/tmp/unrelated.db");
        if (other.exists()) other.delete();
        android.database.sqlite.SQLiteDatabase od =
                android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(other, null);
        od.execSQL("CREATE TABLE foo(id INTEGER PRIMARY KEY, name TEXT)");
        od.execSQL("INSERT INTO foo(name) VALUES('x')");
        od.close();
        assertNotNull("unrelated sqlite must be rejected", Db.validateBackup(other));

        java.io.File bad = new java.io.File("/tmp/corrupt.db");
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(bad)) {
            out.write("this is not a database".getBytes("UTF-8"));
        }
        assertNotNull("non-sqlite must be rejected", Db.validateBackup(bad));

        assertNotNull("missing file must be rejected", Db.validateBackup(new java.io.File("/tmp/nope.db")));
    }

    @Test
    public void replacingDatabaseWithValidBackupRollsDataBack() throws Exception {
        launchNoPin();
        oneCashSale();
        java.io.File live = activity.getDatabasePath("cashier.db");
        java.io.File snap = new java.io.File("/tmp/roundtrip.db");
        copy(live, snap);
        assertEquals(1, Db.get(activity).sales(0, System.currentTimeMillis() + 1000, "", 10).size());

        oneCashSale();
        assertEquals(2, Db.get(activity).sales(0, System.currentTimeMillis() + 1000, "", 10).size());

        Db.resetForTests();
        copy(snap, live);
        java.io.File journal = new java.io.File(live.getPath() + "-journal");
        if (journal.exists()) journal.delete();
        assertEquals(1, Db.get(activity).sales(0, System.currentTimeMillis() + 1000, "", 10).size());
    }

    @Test
    public void shiftZReportMath() {
        launchNoPin();
        clickText("المزيد");
        shot("11-more");
        assertTrue(clickText("إدارة الوردية"));
        assertTrue(clickText("فتح وردية"));
        android.widget.EditText input = dialogInput();
        assertNotNull(input);
        input.setText("500");
        assertTrue(clickInDialog("حفظ"));
        settle();
        shot("12-shift-open");

        clickText("بيع");
        clickText("قهوة تركي");
        clickText("الدفع");
        clickText("متابعة الدفع");
        clickText("المبلغ");
        clickText("تأكيد الدفع النقدي");

        clickText("المزيد");
        clickText("إدارة الوردية");
        shot("13-shift-running");
        assertTrue(clickText("إغلاق الوردية وتقرير Z"));
        android.widget.EditText counted = dialogInput();
        assertNotNull(counted);
        counted.setText("3000");
        assertTrue(clickInDialog("حفظ"));
        settle();
        shotDialog("14-z-report");

        Model.Shift closed = Db.get(activity).shifts(5).get(0);
        assertEquals("closed", closed.status);
        assertEquals(50000, closed.openingCash);
        assertEquals(300000, closed.countedCash);
        List<Model.Sale> all = Db.get(activity).sales(0, System.currentTimeMillis() + 1000, "", 10);
        assertEquals(1, all.size());
        assertEquals(closed.id, all.get(0).shiftId);
        Model.Totals t = Db.get(activity).totalsForShift(closed.id);
        assertEquals(2500, t.salesTotal);
        assertEquals(52500, t.expectedCash(closed.openingCash));
    }

    @Test
    public void otherScreensRender() {
        launchNoPin();
        clickText("المنتجات");
        shot("15-products");
        clickText("الفواتير");
        shot("16-invoices");
        clickText("التقارير");
        shot("17-reports");
        clickText("المزيد");
        shot("18-settings");
    }

    private android.app.Dialog latestDialog() {
        return org.robolectric.shadows.ShadowDialog.getLatestDialog();
    }

    private boolean clickInDialog(String text) {
        android.app.Dialog d = latestDialog();
        if (d == null) return false;
        TextView v = findText(d.getWindow().getDecorView(), text);
        if (v == null) return false;
        View target = v;
        while (target != null) {
            if (target.isClickable()) {
                target.performClick();
                settle();
                return true;
            }
            target = (target.getParent() instanceof View) ? (View) target.getParent() : null;
        }
        return false;
    }

    private android.widget.EditText dialogInput() {
        android.app.Dialog d = latestDialog();
        if (d == null) return null;
        return findEdit(d.getWindow().getDecorView());
    }

    private void shotDialog(String name) {
        android.app.Dialog d = latestDialog();
        if (d == null) {
            shot(name);
            return;
        }
        View root = d.getWindow().getDecorView();
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(Math.max(1, root.getWidth()), Math.max(1, root.getHeight()), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(0xFF101418);
        root.draw(canvas);
        try (FileOutputStream out = new FileOutputStream(new File(SHOTS, name + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private android.widget.EditText findEdit(View root) {
        if (root instanceof android.widget.EditText) return (android.widget.EditText) root;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.EditText e = findEdit(g.getChildAt(i));
                if (e != null) return e;
            }
        }
        return null;
    }

    @Test
    public void profitCountsDiscountsAndRefunds() {
        Db db = Db.get(RuntimeEnvironment.getApplication());
        Model.Line line = new Model.Line(0, "Test", 10000, 1);
        line.cost = 4000;
        Model.Sale sale = new Model.Sale();
        sale.ts = System.currentTimeMillis();
        sale.cashier = "t";
        sale.kind = "sale";
        sale.subtotal = 10000;
        sale.discount = 1000;
        sale.tax = 0;
        sale.total = 9000;
        sale.tender = "cash";
        sale.paid = 9000;
        long saleId = db.saveSale(sale, java.util.Collections.singletonList(line));
        assertEquals(5000, db.profit(0, Long.MAX_VALUE));
        Model.Sale refund = new Model.Sale();
        refund.ts = System.currentTimeMillis();
        refund.cashier = "t";
        refund.kind = "refund";
        refund.subtotal = -10000;
        refund.discount = -1000;
        refund.total = -9000;
        refund.tender = "cash";
        refund.paid = -9000;
        refund.refSale = saleId;
        db.saveSale(refund, java.util.Collections.singletonList(line));
        assertEquals(0, db.profit(0, Long.MAX_VALUE));
    }

    @Test
    public void crashSummaryIsSanitized() throws Exception {
        android.content.Context c = RuntimeEnvironment.getApplication();
        String raw = "2026-12-17 10:00:00\njava.lang.RuntimeException: boom\n\n"
                + "at com.anir.cashier.SellScreen.onClick(SellScreen.java:123)\n"
                + "at android.view.View.performClick(View.java:7000)\n"
                + "at com.example.other.Thing.run(Thing.java:9)\n"
                + "Caused by: java.io.FileNotFoundException: /data/user/0/com.anir.cashier/files/cashier.db\n";
        FileOutputStream out = new FileOutputStream(CrashHandler.file(c));
        out.write(raw.getBytes("UTF-8"));
        out.close();
        String s = CrashHandler.summary(c);
        assertTrue(s.contains("com.anir.cashier.SellScreen"));
        assertTrue("absolute paths must be redacted", s.contains("<path>"));
        assertFalse("paths must not survive", s.contains("/data/user"));
        assertFalse("foreign frames must be dropped", s.contains("com.example"));
        assertFalse("platform frames must be dropped", s.contains("View.performClick"));
        CrashHandler.clear(c);
        assertEquals("\u0645\u0641\u064a\u0634 \u062a\u0641\u0627\u0635\u064a\u0644 \u0645\u062d\u0641\u0648\u0638\u0629", CrashHandler.summary(c));
    }
}
