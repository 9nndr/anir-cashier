package com.anir.cashier;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    public interface StrCb { void on(String value); }

    public final ArrayList<Model.Line> cart = new ArrayList<>();
    public Db db;

    private FrameLayout content;
    private LinearLayout nav;
    private final ArrayDeque<View> stack = new ArrayDeque<>();
    private SellScreen sellScreen;
    private int tab = 0;
    private final int[] icons = {Icon.CART, Icon.BOX, Icon.RECEIPT, Icon.CHART, Icon.GEAR};
    private final String[] names = {"بيع", "المنتجات", "الفواتير", "التقارير", "المزيد"};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashHandler.install(this);
        db = Db.get(this);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        nav = Ui.row(this);
        nav.setBackgroundColor(Ui.SURF);
        nav.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        root.addView(nav, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 62)));
        setContentView(root);

        if (getIntent() != null && getIntent().getBooleanExtra("crash", false)) {
            nav.setVisibility(View.GONE);
            content.removeAllViews();
            content.addView(new CrashScreen(this).build());
            return;
        }
        if (db.get("pin_enabled", "1").equals("1")) showLogin();
        else showTab(0);
    }

    // ---------- navigation ----------
    private void showLogin() {
        nav.setVisibility(View.GONE);
        content.removeAllViews();
        content.addView(new LoginScreen(this).build());
    }

    public void onLoginOk() {
        nav.setVisibility(View.VISIBLE);
        showTab(0);
    }

    public void showTab(int i) {
        tab = i;
        stack.clear();
        nav.setVisibility(View.VISIBLE);
        buildNav();
        content.removeAllViews();
        content.addView(buildTab(i));
    }

    private View buildTab(int i) {
        switch (i) {
            case 0:
                sellScreen = new SellScreen(this);
                return sellScreen.build();
            case 1: return new ProductsScreen(this).build();
            case 2: return new InvoicesScreen(this).build();
            case 3: return new ReportsScreen(this).build();
            default: return new SettingsScreen(this).build();
        }
    }

    public void push(View v) {
        push(v, false);
    }

    public void push(View v, boolean full) {
        if (content.getChildCount() > 0) stack.push(content.getChildAt(0));
        nav.setVisibility(full ? View.GONE : View.VISIBLE);
        content.removeAllViews();
        content.addView(v);
    }

    public void pop() {
        if (stack.isEmpty()) {
            showTab(tab);
            return;
        }
        View v = stack.pop();
        content.removeAllViews();
        content.addView(v);
        nav.setVisibility(View.VISIBLE);
    }

    @Override
    public void onBackPressed() {
        if (!stack.isEmpty()) pop();
        else if (tab != 0) showTab(0);
        else super.onBackPressed();
    }

    private void buildNav() {
        nav.removeAllViews();
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            item.setClickable(true);
            boolean on = idx == tab;
            Icon ic = new Icon(this, icons[i], on ? Ui.PRIMARY : Ui.MUTED);
            item.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 23), Ui.dp(this, 23)));
            TextView label = Ui.tb(this, names[i], 10.5f, on ? Ui.PRIMARY : Ui.MUTED);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Ui.dp(this, 3), 0, 0);
            item.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            item.setOnClickListener(v -> showTab(idx));
            nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
    }

    // ---------- state helpers ----------
    public String cur() {
        return db.get("currency", "ج.م");
    }

    public String cashier() {
        return db.get("cashier", "أنير");
    }

    public String merchant() {
        return db.get("merchant", "متجري");
    }

    public int taxPercent() {
        return (int) db.getLong("tax_percent", 0);
    }

    public long cartSubtotal() {
        long s = 0;
        for (Model.Line l : cart) s += l.total();
        return s;
    }

    public void addToCart(Model.Product p) {
        for (Model.Line l : cart) {
            if (l.productId == p.id) {
                l.qty++;
                return;
            }
        }
        Model.Line line = new Model.Line(p.id, p.name, p.price, 1);
        line.cost = p.cost;
        cart.add(line);
    }

    public void clearCart() {
        cart.clear();
    }

    // ---------- ui helpers ----------
    public void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    public void alert(String title, String msg) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("تمام", null)
                .show();
    }

    public void confirm(String title, String msg, final Runnable yes) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("تأكيد", (d, w) -> yes.run())
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public void onScanResult(String code) {
        if (sellScreen != null) sellScreen.handleBarcode(code);
        else toast("امسح الباركود من شاشة البيع");
    }

    public void restoreBackup() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, 78);
        } catch (Exception e) {
            toast("مش قادر أفتح شاشة الملفات");
        }
    }

    private void doRestore(final android.net.Uri uri) {
        confirm("استرجاع نسخة احتياطية", "البيانات الحالية هتتستبدل بالنسخة اللي هتختارها. متكملش لو مش متأكد.", () -> {
            final java.io.File target = getDatabasePath("cashier.db");
            final java.io.File tmp = new java.io.File(target.getPath() + ".restore");
            final java.io.File bak = new java.io.File(target.getPath() + ".bak");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 OutputStream out = new java.io.FileOutputStream(tmp)) {
                if (in == null) throw new java.io.IOException("مفيش ملف");
                byte[] buf = new byte[8192];
                int r;
                long total = 0;
                while ((r = in.read(buf)) > 0) {
                    total += r;
                    if (total > 200L * 1024L * 1024L) throw new java.io.IOException("الملف أكبر من اللازم");
                    out.write(buf, 0, r);
                }
                out.flush();
            } catch (Exception e) {
                tmp.delete();
                alert("الاسترجاع فشل", String.valueOf(e.getMessage()));
                return;
            }

            String problem = Db.validateBackup(tmp);
            if (problem != null) {
                tmp.delete();
                alert("الملف مرفوض", problem + "\n\nالبيانات الحالية زي ما هي، مفيش حاجة اتغيرت.");
                return;
            }

            db.close();
            Db.resetForTests();
            boolean hadTarget = target.exists();
            if (hadTarget && !copyFile(target, bak)) {
                tmp.delete();
                alert("الاسترجاع فشل", "مش قادر أعمل نسخة أمان قبل الاسترجاع");
                return;
            }
            java.io.File journal = new java.io.File(target.getPath() + "-journal");
            if (journal.exists()) journal.delete();
            if (target.exists()) target.delete();
            if (!tmp.renameTo(target)) {
                if (hadTarget) copyFile(bak, target);
                alert("الاسترجاع فشل", "مش قادر أستبدل ملف البيانات، والنسخة القديمة رجعت زي ما كانت");
                return;
            }
            toast("تم الاسترجاع");
            recreate();
        });
    }

    private boolean copyFile(java.io.File from, java.io.File to) {
        try (InputStream in = new FileInputStream(from); OutputStream out = new java.io.FileOutputStream(to)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void exportBackup() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/octet-stream");
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
        i.putExtra(Intent.EXTRA_TITLE, "cashier-backup-" + stamp + ".db");
        try {
            startActivityForResult(i, 77);
        } catch (Exception e) {
            toast("مش قادر أفتح شاشة الحفظ");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        com.google.zxing.integration.android.IntentResult scan =
                com.google.zxing.integration.android.IntentIntegrator.parseActivityResult(req, res, data);
        if (scan != null) {
            if (scan.getContents() != null) onScanResult(scan.getContents());
            return;
        }
        if (req == 78 && res == RESULT_OK && data != null && data.getData() != null) {
            doRestore(data.getData());
            return;
        }
        if (req == 77 && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream in = new FileInputStream(db.dbPath());
                 OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.flush();
                toast("اتعملت نسخة احتياطية");
            } catch (Exception e) {
                alert("النسخة الاحتياطية فشلت", String.valueOf(e.getMessage()));
            }
        }
    }

    public void prompt(String title, String hint, String initial, final StrCb cb) {
        final EditText e = Ui.input(this, hint);
        if (initial != null) e.setText(initial);
        FrameLayout wrap = new FrameLayout(this);
        int p = Ui.dp(this, 20);
        wrap.setPadding(p, Ui.dp(this, 8), p, 0);
        wrap.addView(e, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("حفظ", (d, w) -> cb.on(e.getText().toString()))
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
