package com.anir.cashier;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class ReceiptScreen {
    private final MainActivity a;
    private final long saleId;
    private Model.Sale sale;
    private List<Model.Line> items;

    public ReceiptScreen(MainActivity a, long saleId) {
        this.a = a;
        this.saleId = saleId;
    }

    public View build() {
        sale = a.db.sale(saleId);
        items = a.db.items(saleId);

        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 8));
        String title = sale != null && sale.kind.equals("refund") ? "إيصال إرجاع" : "الفاتورة";
        head.addView(Ui.tb(a, title, 19, Ui.TXT), Ui.weight(1));
        head.addView(Ui.ghost(a, "رجوع", Ui.MUTED, v -> a.pop()));
        root.addView(head);

        ScrollView sv = new ScrollView(a);
        LinearLayout body = Ui.col(a);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 10));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        if (sale == null) {
            body.addView(Ui.t(a, "الفاتورة مش موجودة", 14, Ui.MUTED));
            return root;
        }

        LinearLayout paper = Ui.col(a);
        paper.setBackground(Ui.box(a, 0xFFF7F9FB, 14));
        paper.setPadding(Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 16));
        paper.addView(mid(Ui.tb(a, a.merchant(), 17, 0xFF0E1116)));
        String branch = a.db.get("branch", "");
        if (!branch.isEmpty()) paper.addView(mid(Ui.t(a, branch, 12, 0xFF5A6472)));

        if (sale.demo) {
            LinearLayout demo = Ui.row(a);
            demo.setBackground(Ui.box(a, 0x22F5A524, 8));
            demo.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
            demo.setGravity(Gravity.CENTER);
            demo.addView(Ui.tb(a, "وضع تجريبي — لم يتم سحب أي مبلغ", 11.5f, 0xFF9A6209));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.gravity = Gravity.CENTER_HORIZONTAL;
            dlp.topMargin = Ui.dp(a, 10);
            paper.addView(demo, dlp);
        }

        paper.addView(Ui.space(a, 10));
        paper.addView(rowLine("رقم الفاتورة", "#" + sale.id, false));
        paper.addView(rowLine("التاريخ", M.dt(sale.ts), false));
        paper.addView(rowLine("الكاشير", sale.cashier, false));
        paper.addView(dash());
        for (Model.Line l : items) {
            LinearLayout r = Ui.row(a);
            r.setPadding(0, Ui.dp(a, 5), 0, Ui.dp(a, 5));
            LinearLayout col = Ui.col(a);
            col.addView(Ui.tb(a, l.name, 13.5f, 0xFF0E1116));
            col.addView(Ui.t(a, l.qty + " × " + M.money(l.price), 11.5f, 0xFF6B7482));
            r.addView(col, Ui.weight(1));
            r.addView(Ui.tb(a, M.money(l.total()), 13.5f, 0xFF0E1116));
            paper.addView(r);
        }
        paper.addView(dash());
        paper.addView(rowLine("الإجمالي قبل الخصم", M.money(sale.subtotal), false));
        if (sale.discount > 0) paper.addView(rowLine("الخصم", "−" + M.money(sale.discount), false));
        if (sale.tax > 0) paper.addView(rowLine("الضريبة", M.money(sale.tax), false));
        paper.addView(rowLine("الإجمالي", M.moneyCur(sale.total, a.cur()), true));
        paper.addView(rowLine("طريقة الدفع", sale.tender.equals("cash") ? "نقدي" : "بطاقة (تجريبي)", false));
        if (sale.tender.equals("cash")) {
            paper.addView(rowLine("المدفوع", M.money(sale.paid), false));
            paper.addView(rowLine("الباقي", M.money(sale.change), false));
        }
        paper.addView(dash());
        String footer = a.db.get("footer", "شكراً لتعاملكم معنا");
        if (!footer.isEmpty()) paper.addView(mid(Ui.t(a, footer, 12, 0xFF5A6472)));

        body.addView(paper);

        LinearLayout actions = Ui.row(a);
        actions.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 14));
        TextView share = Ui.ghost(a, "مشاركة", Ui.TXT, v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, Receipts.text(a, sale, items));
            a.startActivity(Intent.createChooser(i, "مشاركة الفاتورة"));
        });
        actions.addView(share, new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1));
        TextView print = Ui.ghost(a, "طباعة", Ui.TXT, v -> Printer.print(a, Receipts.text(a, sale, items)));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1);
        plp.setMarginStart(Ui.dp(a, 8));
        actions.addView(print, plp);
        TextView next = Ui.button(a, "فاتورة جديدة", Ui.PRIMARY, 0xFF06110D, v -> a.showTab(0));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1.2f);
        nlp.setMarginStart(Ui.dp(a, 8));
        actions.addView(next, nlp);
        root.addView(actions);

        if (sale.kind.equals("sale") && !"refunded".equals(sale.status)) {
            LinearLayout refundBox = Ui.col(a);
            refundBox.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 10));
            if ("partial".equals(sale.status)) {
                TextView st = Ui.pill(a, "مرتجع جزئياً", Ui.AMBER);
                refundBox.addView(st);
            } else {
                TextView full = Ui.button(a, "إرجاع الفاتورة كاملة", 0x33EF5350, Ui.DANGER, v ->
                        new android.app.AlertDialog.Builder(a).setTitle("إرجاع الفاتورة كاملة")
                                .setMessage("هيتم إرجاع كل الكميات وترجيعها للمخزون")
                                .setPositiveButton("تأكيد", (d, w) -> doRefund())
                                .setNegativeButton("إلغاء", null).show());
                LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 50));
                flp.setMargins(0, 0, 0, Ui.dp(a, 8));
                refundBox.addView(full, flp);
            }
            refundBox.addView(Ui.button(a, "إرجاع جزء من الفاتورة", 0x33EF5350, Ui.DANGER, v ->
                    a.push(new RefundScreen(a, sale.id).build())));
            root.addView(refundBox);
        }
        return root;
    }

    private void doRefund() {
        Model.Sale r = new Model.Sale();
        r.ts = System.currentTimeMillis();
        r.cashier = a.cashier();
        r.kind = "refund";
        r.subtotal = -sale.subtotal;
        r.discount = -sale.discount;
        r.tax = -sale.tax;
        r.total = -sale.total;
        r.tender = sale.tender;
        r.paid = -sale.total;
        r.change = 0;
        r.refSale = sale.id;
        r.demo = sale.demo;
        r.note = "إرجاع للفاتورة #" + sale.id;
        Model.Shift sh = a.db.openShiftRow();
        r.shiftId = sh == null ? 0 : sh.id;
        long id = a.db.saveSale(r, items);
        a.push(new ReceiptScreen(a, id).build(), true);
        a.toast("تم الإرجاع");
    }

    private View mid(View v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        v.setLayoutParams(p);
        return v;
    }

    private View dash() {
        View v = new View(a);
        v.setBackgroundColor(0xFFDCE3EB);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(a, 0.8f)));
        p.setMargins(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
        v.setLayoutParams(p);
        return v;
    }

    private View rowLine(String label, String value, boolean strong) {
        LinearLayout r = Ui.row(a);
        r.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        r.addView(Ui.t(a, label, strong ? 14 : 12.5f, 0xFF5A6472), Ui.weight(1));
        r.addView(Ui.tb(a, value, strong ? 16 : 12.5f, strong ? 0xFF0E1116 : 0xFF1D2430));
        return r;
    }
}
