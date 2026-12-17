package com.anir.cashier;

import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class SellScreen {
    private final MainActivity a;
    private LinearLayout grid;
    private LinearLayout chipsRow;
    private TextView countText;
    private TextView totalText;
    private EditText search;
    private String category = "الكل";

    public SellScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        // header
        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        LinearLayout titleBox = Ui.col(a);
        titleBox.addView(Ui.tb(a, a.merchant(), 17, Ui.TXT));
        Model.Shift sh = a.db.openShiftRow();
        String shiftLabel = sh == null ? "لا توجد وردية مفتوحة" : "وردية مفتوحة · " + M.hm(sh.openedAt);
        TextView st = Ui.t(a, shiftLabel, 11.5f, sh == null ? Ui.AMBER : Ui.PRIMARY);
        st.setPadding(0, Ui.dp(a, 3), 0, 0);
        titleBox.addView(st);
        head.addView(titleBox, Ui.weight(1));
        TextView free = Ui.ghost(a, "مبلغ حر", Ui.TXT, v -> freeAmount());
        head.addView(free);
        TextView hold = Ui.ghost(a, "تعليق", Ui.TXT, v -> holdSale());
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.setMarginStart(Ui.dp(a, 6));
        head.addView(hold, hlp);
        root.addView(head);

        // search
        LinearLayout searchRow = Ui.row(a);
        searchRow.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 6));
        search = Ui.input(a, "ابحث عن منتج أو امسح باركود");
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        search.setOnEditorActionListener((v, actionId, event) -> {
            addByBarcode(search.getText().toString());
            return true;
        });
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
            public void afterTextChanged(Editable s) { renderGrid(); }
        });
        searchRow.addView(search, Ui.weight(1));
        LinearLayout scanBtn = Ui.col(a);
        scanBtn.setGravity(Gravity.CENTER);
        scanBtn.setBackground(Ui.box(a, Ui.SURF2, 12, Ui.STROKE));
        scanBtn.addView(new Icon(a, Icon.SCAN, Ui.PRIMARY), new LinearLayout.LayoutParams(Ui.dp(a, 20), Ui.dp(a, 20)));
        scanBtn.setOnClickListener(v -> {
            try {
                com.google.zxing.integration.android.IntentIntegrator ii =
                        new com.google.zxing.integration.android.IntentIntegrator(a);
                ii.setDesiredBarcodeFormats(com.google.zxing.integration.android.IntentIntegrator.ALL_CODE_TYPES);
                ii.setPrompt("وجّه الكاميرا ناحية الباركود");
                ii.setBeepEnabled(true);
                ii.setOrientationLocked(false);
                ii.initiateScan();
            } catch (Exception e) {
                a.toast("الكاميرا مش متاحة، اكتب الباركود");
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48));
        slp.setMarginStart(Ui.dp(a, 8));
        searchRow.addView(scanBtn, slp);
        root.addView(searchRow);

        // category chips
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        chipsRow = Ui.row(a);
        chipsRow.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 6));
        hs.addView(chipsRow);
        root.addView(hs);

        // grid
        ScrollView sv = new ScrollView(a);
        grid = Ui.col(a);
        grid.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 10));
        sv.addView(grid);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // cart bar
        LinearLayout bar = Ui.row(a);
        bar.setBackground(Ui.box(a, Ui.SURF, 18, Ui.STROKE));
        bar.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.setMargins(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 10));

        LinearLayout info = Ui.col(a);
        countText = Ui.tb(a, "", 13, Ui.MUTED);
        totalText = Ui.tb(a, "", 20, Ui.TXT);
        info.addView(countText);
        info.addView(totalText);
        bar.addView(info, Ui.weight(1));

        TextView pay = Ui.button(a, "الدفع", Ui.PRIMARY, 0xFF06110D, v -> {
            if (a.cart.isEmpty()) {
                a.toast("السلة فاضية");
                return;
            }
            a.push(new CartScreen(a).build());
        });
        bar.addView(pay, new LinearLayout.LayoutParams(Ui.dp(a, 120), Ui.dp(a, 52)));
        root.addView(bar, barLp);

        renderChips();
        renderGrid();
        updateBar();
        return root;
    }

    private void renderChips() {
        chipsRow.removeAllViews();
        java.util.List<String> cats = a.db.categories();
        cats.add(0, "الكل");
        for (String c : cats) {
            final String cc = c;
            TextView chip = Ui.chip(a, c, c.equals(category), v -> {
                category = cc;
                renderChips();
                renderGrid();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(a, 8));
            chipsRow.addView(chip, lp);
        }
    }

    private void renderGrid() {
        if (grid == null) return;
        grid.removeAllViews();
        String q = search == null ? "" : search.getText().toString();
        List<Model.Product> list = a.db.products(q, category);
        if (list.isEmpty()) {
            TextView empty = Ui.t(a, "مفيش نتائج", 14, Ui.MUTED);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(a, 30), 0, 0);
            grid.addView(empty);
            return;
        }
        int perRow = 2;
        for (int i = 0; i < list.size(); i += perRow) {
            LinearLayout row = Ui.row(a);
            row.setGravity(Gravity.TOP);
            for (int j = 0; j < perRow; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                lp.setMargins(Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4));
                if (i + j < list.size()) row.addView(productCard(list.get(i + j)), lp);
                else row.addView(new View(a), lp);
            }
            grid.addView(row);
        }
    }

    private View productCard(Model.Product p) {
        LinearLayout card = Ui.col(a);
        card.setBackground(Ui.box(a, Ui.SURF, 14, Ui.STROKE));
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        card.setClickable(true);

        TextView name = Ui.tb(a, p.name, 14, Ui.TXT);
        name.setMaxLines(2);
        card.addView(name);
        TextView price = Ui.tb(a, M.moneyCur(p.price, a.cur()), 15, Ui.PRIMARY);
        price.setPadding(0, Ui.dp(a, 8), 0, 0);
        card.addView(price);
        TextView stock = Ui.t(a, p.tracked ? ("المخزون " + p.stock) : "بدون مخزون", 11,
                p.lowStock((int) a.db.getLong("low_stock", 5)) ? Ui.AMBER : Ui.MUTED);
        stock.setPadding(0, Ui.dp(a, 4), 0, 0);
        card.addView(stock);
        card.setOnClickListener(v -> {
            a.addToCart(p);
            updateBar();
            a.toast(p.name + " اتضاف");
        });
        return card;
    }

    public void handleBarcode(String code) {
        addByBarcode(code);
    }

    private void addByBarcode(String code) {
        if (code == null || code.trim().isEmpty()) return;
        Model.Product p = a.db.byBarcode(code);
        if (p == null) {
            List<Model.Product> res = a.db.products(code, "الكل");
            if (res.size() == 1) p = res.get(0);
        }
        if (p == null) {
            a.toast("مفيش منتج بالباركود ده");
            return;
        }
        a.addToCart(p);
        search.setText("");
        updateBar();
        a.toast(p.name + " اتضاف");
    }

    private void holdSale() {
        if (a.cart.isEmpty()) {
            java.util.List<String[]> held = a.db.heldSales();
            if (held.isEmpty()) {
                a.toast("مفيش فواتير معلّقة");
                return;
            }
            final android.app.AlertDialog[] dialogHolder = new android.app.AlertDialog[1];
            LinearLayout box = Ui.col(a);
            box.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), 0);
            for (final String[] h : held) {
                LinearLayout row = Ui.row(a);
                row.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
                row.addView(Ui.tb(a, h[2] + " · " + M.hm(Long.parseLong(h[1])), 14, Ui.TXT), Ui.weight(1));
                row.setClickable(true);
                row.setOnClickListener(v -> {
                    if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                    restoreHeld(h);
                });
                box.addView(row);
                box.addView(Ui.divider(a));
            }
            dialogHolder[0] = new android.app.AlertDialog.Builder(a).setTitle("الفواتير المعلّقة").setView(box)
                    .setNegativeButton("إلغاء", null).create();
            dialogHolder[0].show();
            return;
        }
        StringBuilder data = new StringBuilder();
        for (Model.Line l : a.cart) {
            data.append(l.productId).append("|").append(l.name.replace("|", " ")).append("|")
                    .append(l.price).append("|").append(l.cost).append("|").append(l.qty).append(";");
        }
        final String payload = data.toString();
        a.prompt("تعليق الفاتورة", "اسم أو رقم للفاتورة", "", label -> {
            a.db.saveHeld(label.isEmpty() ? "فاتورة" : label, payload);
            a.clearCart();
            a.showTab(0);
            a.toast("اتعلقت");
        });
    }

    private void restoreHeld(String[] h) {
        a.clearCart();
        for (String part : h[3].split(";")) {
            if (part.isEmpty()) continue;
            String[] f = part.split(java.util.regex.Pattern.quote("|"));
            if (f.length < 5) continue;
            Model.Line l = new Model.Line(Long.parseLong(f[0]), f[1], Long.parseLong(f[2]), Integer.parseInt(f[4]));
            l.cost = Long.parseLong(f[3]);
            a.cart.add(l);
        }
        a.db.deleteHeld(Long.parseLong(h[0]));
        a.showTab(0);
        a.toast("رجعت للسلة");
    }

    private void freeAmount() {
        a.prompt("مبلغ حر", "المبلغ", "", v -> {
            long amt = M.parseMoney(v);
            if (amt <= 0) {
                a.toast("مبلغ غير صحيح");
                return;
            }
            a.cart.add(new Model.Line(0, "مبلغ حر", amt, 1));
            updateBar();
        });
    }

    private void updateBar() {
        int count = 0;
        for (Model.Line l : a.cart) count += l.qty;
        countText.setText(count == 0 ? "السلة فاضية" : count + " عنصر");
        totalText.setText(M.moneyCur(a.cartSubtotal(), a.cur()));
    }
}
