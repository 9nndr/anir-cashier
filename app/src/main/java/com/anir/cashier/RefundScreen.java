package com.anir.cashier;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class RefundScreen {
    private final MainActivity a;
    private final long saleId;
    private Model.Sale sale;
    private final List<Model.Line> items = new ArrayList<>();
    private final List<Integer> picked = new ArrayList<>();
    private LinearLayout list;
    private TextView totalView;

    public RefundScreen(MainActivity a, long saleId) {
        this.a = a;
        this.saleId = saleId;
    }

    public View build() {
        sale = a.db.sale(saleId);
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 8));
        head.addView(Ui.tb(a, "إرجاع جزئي", 19, Ui.TXT), Ui.weight(1));
        head.addView(Ui.ghost(a, "رجوع", Ui.MUTED, v -> a.pop()));
        root.addView(head);

        if (sale == null) {
            root.addView(Ui.t(a, "الفاتورة مش موجودة", 14, Ui.MUTED));
            return root;
        }

        TextView hint = Ui.t(a, "اختار الكميات اللي هترجعها من فاتورة #" + sale.id, 12.5f, Ui.MUTED);
        hint.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 8));
        root.addView(hint);

        ScrollView sv = new ScrollView(a);
        list = Ui.col(a);
        list.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 8));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bottom = Ui.col(a);
        bottom.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 14));
        totalView = Ui.tb(a, "", 18, Ui.TXT);
        bottom.addView(totalView);
        TextView go = Ui.button(a, "تأكيد الإرجاع", 0x33EF5350, Ui.DANGER, v -> doRefund());
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54));
        glp.setMargins(0, Ui.dp(a, 8), 0, 0);
        bottom.addView(go, glp);
        root.addView(bottom);

        loadItems();
        render();
        return root;
    }

    private void loadItems() {
        items.clear();
        picked.clear();
        for (Model.Line l : a.db.items(saleId)) {
            int already = a.db.refundedQty(saleId, l.name);
            int remaining = l.qty - already;
            items.add(l);
            picked.add(Math.max(0, remaining));
        }
    }

    private void render() {
        list.removeAllViews();
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            final Model.Line l = items.get(i);
            final int remaining = l.qty - a.db.refundedQty(saleId, l.name);
            LinearLayout row = Ui.row(a);
            row.setBackground(Ui.box(a, Ui.SURF, 14, Ui.STROKE));
            row.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));

            LinearLayout col = Ui.col(a);
            col.addView(Ui.tb(a, l.name, 14.5f, Ui.TXT));
            col.addView(Ui.t(a, "اتبيع " + l.qty + " · متبقي " + Math.max(0, remaining), 11.5f, Ui.MUTED));
            row.addView(col, Ui.weight(1));

            if (remaining <= 0) {
                row.addView(Ui.pill(a, "مترجع", Ui.MUTED));
            } else {
                TextView plus = Ui.button(a, "+", Ui.SURF2, Ui.TXT, v -> {
                    if (picked.get(idx) < remaining) picked.set(idx, picked.get(idx) + 1);
                    render();
                });
                row.addView(plus, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
                TextView qty = Ui.tb(a, String.valueOf(picked.get(idx)), 15, Ui.TXT);
                qty.setGravity(android.view.Gravity.CENTER);
                row.addView(qty, new LinearLayout.LayoutParams(Ui.dp(a, 34), Ui.dp(a, 40)));
                TextView minus = Ui.button(a, "−", Ui.SURF2, Ui.TXT, v -> {
                    if (picked.get(idx) > 0) picked.set(idx, picked.get(idx) - 1);
                    render();
                });
                row.addView(minus, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
            }
            list.addView(row, lp);
        }
        long value = 0;
        for (int i = 0; i < items.size(); i++) value += items.get(i).price * picked.get(i);
        long disc = sale.subtotal > 0 ? Math.round(sale.discount * (double) value / sale.subtotal) : 0;
        long tax = sale.subtotal > 0 ? Math.round(sale.tax * (double) value / sale.subtotal) : 0;
        long total = value - disc + tax;
        totalView.setText("قيمة الإرجاع: " + M.moneyCur(total, a.cur()));
    }

    private void doRefund() {
        List<Model.Line> chosen = new ArrayList<>();
        long value = 0;
        for (int i = 0; i < items.size(); i++) {
            int q = picked.get(i);
            if (q <= 0) continue;
            Model.Line l = new Model.Line(items.get(i).productId, items.get(i).name, items.get(i).price, q);
            l.cost = items.get(i).cost;
            chosen.add(l);
            value += l.price * q;
        }
        if (chosen.isEmpty()) {
            a.toast("اختار كمية ترجعها");
            return;
        }
        final long v = value;
        a.confirm("تأكيد الإرجاع", "هيتم إرجاع " + M.moneyCur(v, a.cur()) + " وترجيع الكميات للمخزون", () -> {
            long disc = sale.subtotal > 0 ? Math.round(sale.discount * (double) v / sale.subtotal) : 0;
            long tax = sale.subtotal > 0 ? Math.round(sale.tax * (double) v / sale.subtotal) : 0;
            Model.Sale r = new Model.Sale();
            r.ts = System.currentTimeMillis();
            r.cashier = a.cashier();
            r.kind = "refund";
            r.subtotal = -v;
            r.discount = -disc;
            r.tax = -tax;
            r.total = -(v - disc + tax);
            r.tender = sale.tender;
            r.paid = r.total;
            r.refSale = sale.id;
            r.demo = sale.demo;
            r.note = "إرجاع للفاتورة #" + sale.id;
            Model.Shift sh = a.db.openShiftRow();
            r.shiftId = sh == null ? 0 : sh.id;
            long id = a.db.saveSale(r, chosen);
            a.push(new ReceiptScreen(a, id).build(), true);
            a.toast("تم الإرجاع");
        });
    }
}
