package com.anir.cashier;

import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

public class PayScreen {
    private final MainActivity a;
    private final long discount;
    private final long subtotal;
    private final long tax;
    private final long total;

    private String tender = "cash";
    private final StringBuilder paid = new StringBuilder();
    private LinearLayout body;
    private TextView paidView;
    private TextView changeView;
    private TextView cashChip;
    private TextView cardChip;
    private LinearLayout confirmBox;

    public PayScreen(MainActivity a, long discount) {
        this.a = a;
        this.discount = discount;
        this.subtotal = a.cartSubtotal();
        this.tax = Math.round((subtotal - discount) * a.taxPercent() / 100.0);
        this.total = subtotal - discount + tax;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 8));
        head.addView(Ui.tb(a, "الدفع", 19, Ui.TXT), Ui.weight(1));
        head.addView(Ui.ghost(a, "رجوع", Ui.MUTED, v -> a.pop()));
        root.addView(head);

        LinearLayout amount = Ui.card(a);
        amount.setGravity(Gravity.CENTER);
        amount.setPadding(Ui.dp(a, 14), Ui.dp(a, 18), Ui.dp(a, 14), Ui.dp(a, 18));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 8));
        amount.addView(Ui.t(a, "المطلوب دفعه", 13, Ui.MUTED));
        TextView big = Ui.tb(a, M.moneyCur(total, a.cur()), 34, Ui.TXT);
        big.setPadding(0, Ui.dp(a, 6), 0, 0);
        amount.addView(big);
        if (discount > 0 || tax > 0) {
            String sub = (discount > 0 ? "خصم " + M.money(discount) : "") + (tax > 0 ? "   ضريبة " + M.money(tax) : "");
            amount.addView(Ui.t(a, sub, 11.5f, Ui.MUTED));
        }
        root.addView(amount, alp);

        LinearLayout tenderRow = Ui.row(a);
        tenderRow.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 6));
        cashChip = Ui.chip(a, "نقدي", true, v -> setTender("cash"));
        cardChip = Ui.chip(a, "بطاقة (تجريبي)", false, v -> setTender("card_demo"));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        clp.setMarginEnd(Ui.dp(a, 8));
        tenderRow.addView(cashChip, clp);
        tenderRow.addView(cardChip, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(tenderRow);

        body = Ui.col(a);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 6));
        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        confirmBox = Ui.col(a);
        confirmBox.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 14));
        root.addView(confirmBox);

        renderTender();
        return root;
    }

    private void setTender(String t) {
        tender = t;
        cashChip.setBackground(Ui.box(a, "cash".equals(t) ? Ui.PRIMARY : Ui.SURF2, 20, "cash".equals(t) ? 0 : Ui.STROKE));
        cashChip.setTextColor("cash".equals(t) ? 0xFF06110D : Ui.MUTED);
        cardChip.setBackground(Ui.box(a, "card_demo".equals(t) ? Ui.AMBER : Ui.SURF2, 20, "card_demo".equals(t) ? 0 : Ui.STROKE));
        cardChip.setTextColor("card_demo".equals(t) ? 0xFF1A1204 : Ui.MUTED);
        renderTender();
    }

    private void renderTender() {
        body.removeAllViews();
        confirmBox.removeAllViews();
        if ("cash".equals(tender)) renderCash();
        else renderCard();
    }

    private void renderCash() {
        LinearLayout info = Ui.row(a);
        LinearLayout left = Ui.col(a);
        left.addView(Ui.t(a, "المدفوع", 12, Ui.MUTED));
        paidView = Ui.tb(a, paid.length() == 0 ? "0.00" : paid.toString(), 22, Ui.TXT);
        left.addView(paidView);
        info.addView(left, Ui.weight(1));
        LinearLayout right = Ui.col(a);
        right.setGravity(Gravity.END);
        right.addView(Ui.t(a, "الباقي", 12, Ui.MUTED));
        changeView = Ui.tb(a, M.money(0), 22, Ui.AMBER);
        right.addView(changeView);
        info.addView(right, Ui.weight(1));
        body.addView(info);

        LinearLayout quick = Ui.row(a);
        String[] qs = {"المبلغ", "50", "100", "200"};
        for (String q : qs) {
            TextView b = Ui.ghost(a, q, Ui.TXT, v -> {
                if ("المبلغ".equals(q)) paid.setLength(0);
                else paid.setLength(0);
                if (!"المبلغ".equals(q)) paid.append(q);
                refreshPaid();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(a, 42), 1);
            lp.setMargins(Ui.dp(a, 3), Ui.dp(a, 10), Ui.dp(a, 3), Ui.dp(a, 6));
            quick.addView(b, lp);
        }
        body.addView(quick);

        LinearLayout pad = Ui.col(a);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "."};
        for (int r = 0; r < 4; r++) {
            LinearLayout row = Ui.row(a);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (int c = 0; c < 3; c++) {
                String k = keys[r * 3 + c];
                TextView b = Ui.button(a, k, Ui.SURF, Ui.TXT, null);
                b.setTextSize(19);
                b.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 14));
                b.setOnClickListener(v -> onKey(k));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                lp.setMargins(Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4));
                row.addView(b, lp);
            }
            pad.addView(row);
        }
        body.addView(pad);

        TextView confirm = Ui.button(a, "تأكيد الدفع النقدي", Ui.PRIMARY, 0xFF06110D, v -> {
            long p = paid.length() == 0 ? total : M.parseMoney(paid.toString());
            if (p < total) {
                a.toast("المبلغ المدفوع أقل من المطلوب");
                return;
            }
            commit("cash", p, p - total, false);
        });
        confirmBox.addView(confirm, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54)));
        refreshPaid();
    }

    private void onKey(String k) {
        if ("C".equals(k)) paid.setLength(0);
        else if (".".equals(k)) {
            if (paid.indexOf(".") < 0) paid.append(paid.length() == 0 ? "0." : ".");
        } else if (paid.length() < 9) paid.append(k);
        refreshPaid();
    }

    private void refreshPaid() {
        if (paidView == null) return;
        paidView.setText(paid.length() == 0 ? "0.00" : paid.toString());
        long p = paid.length() == 0 ? 0 : M.parseMoney(paid.toString());
        long ch = p - total;
        changeView.setText(M.money(ch > 0 ? ch : 0));
        changeView.setTextColor(ch >= 0 ? Ui.AMBER : Ui.DANGER);
    }

    private void renderCard() {
        LinearLayout banner = Ui.col(a);
        banner.setBackground(Ui.box(a, 0x22F5A524, 14, 0x55F5A524));
        banner.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        banner.addView(Ui.tb(a, "وضع تجريبي بالكامل", 15, Ui.AMBER));
        TextView note = Ui.t(a, "الشاشة دي بتحاكي جهاز الكارت للعرض فقط. مفيش قراءة كروت ولا سحب فلوس، ومتكتبش بيانات كارت حقيقية.", 12.5f, Ui.TXT);
        note.setPadding(0, Ui.dp(a, 6), 0, 0);
        banner.addView(note);
        body.addView(banner);

        final LinearLayout steps = Ui.col(a);
        steps.setPadding(0, Ui.dp(a, 14), 0, 0);
        body.addView(steps);

        TextView start = Ui.button(a, "بدء محاكاة الدفع", Ui.SURF2, Ui.TXT, null);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 52));
        slp.setMargins(0, Ui.dp(a, 12), 0, 0);
        body.addView(start, slp);

        start.setOnClickListener(v -> {
            start.setEnabled(false);
            start.setAlpha(0.5f);
            steps.removeAllViews();
            final Handler h = new Handler(Looper.getMainLooper());
            final String[] msgs = {"ضع البطاقة على الجهاز (محاكاة)", "جارٍ الاتصال بالشبكة (محاكاة)", "النتيجة: موافقة تجريبية"};
            for (int i = 0; i < msgs.length; i++) {
                final String m = msgs[i];
                h.postDelayed(() -> {
                    LinearLayout line = Ui.row(a);
                    line.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
                    line.addView(new Icon(a, Icon.RECEIPT, Ui.PRIMARY), new LinearLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18)));
                    TextView tv = Ui.t(a, m, 14, Ui.TXT);
                    tv.setPadding(Ui.dp(a, 10), 0, 0, 0);
                    line.addView(tv);
                    steps.addView(line);
                }, 700L * (i + 1));
            }
            h.postDelayed(() -> {
                confirmBox.removeAllViews();
                confirmBox.addView(Ui.button(a, "حفظ الفاتورة (تجريبي)", Ui.AMBER, 0xFF1A1204,
                        vv -> commit("card_demo", total, 0, true)),
                        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54)));
            }, 700L * 4);
        });
    }

    private void commit(String tenderCode, long paidAmount, long change, boolean demo) {
        Model.Sale s = new Model.Sale();
        s.ts = System.currentTimeMillis();
        s.cashier = a.cashier();
        s.kind = "sale";
        s.subtotal = subtotal;
        s.discount = discount;
        s.tax = tax;
        s.total = total;
        s.tender = tenderCode;
        s.paid = paidAmount;
        s.change = change;
        s.demo = demo;
        Model.Shift sh = a.db.openShiftRow();
        s.shiftId = sh == null ? 0 : sh.id;
        long id = a.db.saveSale(s, a.cart);
        a.clearCart();
        a.push(new ReceiptScreen(a, id).build(), true);
    }
}
