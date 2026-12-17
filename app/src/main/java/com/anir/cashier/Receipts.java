package com.anir.cashier;

import java.util.List;

public final class Receipts {
    private Receipts() {}

    public static String text(MainActivity a, Model.Sale s, List<Model.Line> items) {
        StringBuilder b = new StringBuilder();
        String line = "--------------------------------";
        b.append(a.merchant()).append("\n");
        String branch = a.db.get("branch", "");
        if (!branch.isEmpty()) b.append(branch).append("\n");
        String phone = a.db.get("phone", "");
        if (!phone.isEmpty()) b.append(phone).append("\n");
        b.append(line).append("\n");
        b.append(s.kind.equals("refund") ? "إيصال إرجاع" : "فاتورة").append(" رقم ").append(s.id).append("\n");
        b.append(M.dt(s.ts)).append("\n");
        b.append("الكاشير: ").append(s.cashier).append("\n");
        if (s.demo) b.append("*** وضع تجريبي - لم يتم سحب أي مبلغ ***\n");
        b.append(line).append("\n");
        for (Model.Line l : items) {
            b.append(l.name).append("\n");
            b.append("  ").append(l.qty).append(" x ").append(M.money(l.price)).append(" = ").append(M.money(l.total())).append("\n");
        }
        b.append(line).append("\n");
        b.append("الإجمالي قبل الخصم: ").append(M.money(s.subtotal)).append("\n");
        if (s.discount > 0) b.append("الخصم: ").append(M.money(s.discount)).append("\n");
        if (s.tax > 0) b.append("الضريبة: ").append(M.money(s.tax)).append("\n");
        b.append("الإجمالي: ").append(M.money(s.total)).append(" ").append(a.cur()).append("\n");
        b.append("طريقة الدفع: ").append(s.tender.equals("cash") ? "نقدي" : "بطاقة (تجريبي)").append("\n");
        if (s.tender.equals("cash")) {
            b.append("المدفوع: ").append(M.money(s.paid)).append("\n");
            b.append("الباقي: ").append(M.money(s.change)).append("\n");
        }
        b.append(line).append("\n");
        String footer = a.db.get("footer", "شكراً لتعاملكم معنا");
        if (!footer.isEmpty()) b.append(footer).append("\n");
        b.append("\n\n");
        return b.toString();
    }
}
