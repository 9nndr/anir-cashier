package com.anir.cashier;

import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class ProductsScreen {
    private final MainActivity a;
    private LinearLayout list;
    private EditText search;

    public ProductsScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        head.addView(Ui.tb(a, "المنتجات", 19, Ui.TXT), Ui.weight(1));
        head.addView(Ui.button(a, "منتج جديد", Ui.PRIMARY, 0xFF06110D, v -> editor(null)),
                new LinearLayout.LayoutParams(Ui.dp(a, 118), Ui.dp(a, 44)));
        root.addView(head);

        LinearLayout sr = Ui.row(a);
        sr.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 6));
        search = Ui.input(a, "ابحث بالاسم أو الباركود");
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
            public void afterTextChanged(Editable s) { render(); }
        });
        sr.addView(search, Ui.weight(1));
        root.addView(sr);

        ScrollView sv = new ScrollView(a);
        list = Ui.col(a);
        list.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 12));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        render();
        return root;
    }

    private void render() {
        list.removeAllViews();
        List<Model.Product> items = a.db.products(search.getText().toString(), "الكل");
        int threshold = (int) a.db.getLong("low_stock", 5);
        if (items.isEmpty()) {
            list.addView(Ui.t(a, "مفيش منتجات", 14, Ui.MUTED));
            return;
        }
        for (final Model.Product p : items) {
            LinearLayout row = Ui.row(a);
            row.setBackground(Ui.box(a, Ui.SURF, 14, Ui.STROKE));
            row.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));

            LinearLayout col = Ui.col(a);
            col.addView(Ui.tb(a, p.name, 15, Ui.TXT));
            String sub = p.category + (p.barcode.isEmpty() ? "" : " · " + p.barcode);
            col.addView(Ui.t(a, sub, 11.5f, Ui.MUTED));
            row.addView(col, Ui.weight(1));

            LinearLayout right = Ui.col(a);
            right.setGravity(Gravity.END);
            right.addView(Ui.tb(a, M.moneyCur(p.price, a.cur()), 14.5f, Ui.PRIMARY));
            TextView st = Ui.t(a, p.tracked ? ("مخزون " + p.stock) : "بدون مخزون", 11.5f,
                    p.lowStock(threshold) ? Ui.AMBER : Ui.MUTED);
            right.addView(st);
            row.addView(right);

            row.setOnClickListener(v -> editor(p));
            list.addView(row, lp);
        }
    }

    private void editor(final Model.Product existing) {
        LinearLayout form = Ui.col(a);
        int pad = Ui.dp(a, 18);
        form.setPadding(pad, Ui.dp(a, 6), pad, 0);

        final EditText name = Ui.input(a, "اسم المنتج");
        final EditText barcode = Ui.input(a, "الباركود");
        final EditText price = Ui.input(a, "السعر");
        final EditText stock = Ui.input(a, "الكمية في المخزون");
        final EditText category = Ui.input(a, "التصنيف");
        final CheckBox tracked = new CheckBox(a);
        tracked.setText("متابعة المخزون");
        tracked.setTextColor(Ui.MUTED);
        tracked.setChecked(existing == null || existing.tracked);

        if (existing != null) {
            name.setText(existing.name);
            barcode.setText(existing.barcode);
            price.setText(M.money(existing.price));
            stock.setText(String.valueOf(existing.stock));
            category.setText(existing.category);
        } else {
            category.setText("عام");
            stock.setText("0");
        }
        price.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        stock.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        String[] labels = {"الاسم", "الباركود", "السعر", "المخزون", "التصنيف"};
        EditText[] fields = {name, barcode, price, stock, category};
        for (int i = 0; i < fields.length; i++) {
            form.addView(Ui.t(a, labels[i], 12, Ui.MUTED));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(a, 4), 0, Ui.dp(a, 10));
            form.addView(fields[i], lp);
        }
        form.addView(tracked);

        ScrollView sv = new ScrollView(a);
        sv.addView(form);

        AlertDialog.Builder b = new AlertDialog.Builder(a)
                .setTitle(existing == null ? "منتج جديد" : "تعديل المنتج")
                .setView(sv)
                .setPositiveButton("حفظ", (d, w) -> {
                    Model.Product p = existing == null ? new Model.Product() : existing;
                    if (name.getText().toString().trim().isEmpty()) {
                        a.toast("اكتب اسم المنتج");
                        return;
                    }
                    p.name = name.getText().toString().trim();
                    p.barcode = barcode.getText().toString().trim();
                    p.price = M.parseMoney(price.getText().toString());
                    p.stock = (int) M.parseMoney(stock.getText().toString()) / 100;
                    p.category = category.getText().toString().trim().isEmpty() ? "عام" : category.getText().toString().trim();
                    p.tracked = tracked.isChecked();
                    a.db.saveProduct(p);
                    render();
                })
                .setNegativeButton("إلغاء", null);
        if (existing != null) {
            b.setNeutralButton("حذف", (d, w) -> a.confirm("حذف المنتج", "المنتج هيختفي من البيع (الفواتير القديمة مش هتتأثر)", () -> {
                a.db.archiveProduct(existing.id);
                render();
            }));
        }
        b.show();
    }
}
