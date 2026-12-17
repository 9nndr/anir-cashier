package com.anir.cashier;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class CartScreen {
    private final MainActivity a;
    private LinearLayout list;
    private LinearLayout totalsBox;
    private long discount;

    public CartScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 10));
        head.addView(Ui.tb(a, "السلة", 19, Ui.TXT), Ui.weight(1));
        head.addView(Ui.ghost(a, "رجوع", Ui.MUTED, v -> a.pop()));
        root.addView(head);

        ScrollView sv = new ScrollView(a);
        list = Ui.col(a);
        list.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 10));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        totalsBox = Ui.col(a);
        totalsBox.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 12));
        root.addView(totalsBox);

        LinearLayout actions = Ui.row(a);
        actions.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 14));
        TextView clear = Ui.ghost(a, "تفريغ", Ui.DANGER, v -> a.confirm("تفريغ السلة", "هيتم مسح كل العناصر", () -> {
            a.clearCart();
            a.pop();
        }));
        actions.addView(clear, new LinearLayout.LayoutParams(Ui.dp(a, 96), Ui.dp(a, 52)));
        TextView go = Ui.button(a, "متابعة الدفع", Ui.PRIMARY, 0xFF06110D, v -> {
            if (a.cart.isEmpty()) {
                a.toast("السلة فاضية");
                return;
            }
            a.push(new PayScreen(a, discount).build(), true);
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1);
        glp.setMarginStart(Ui.dp(a, 10));
        actions.addView(go, glp);
        root.addView(actions);

        render();
        return root;
    }

    private void render() {
        list.removeAllViews();
        for (int i = 0; i < a.cart.size(); i++) {
            final Model.Line l = a.cart.get(i);
            LinearLayout row = Ui.row(a);
            row.setBackground(Ui.box(a, Ui.SURF, 14, Ui.STROKE));
            row.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, Ui.dp(a, 5), 0, Ui.dp(a, 5));

            LinearLayout info = Ui.col(a);
            info.addView(Ui.tb(a, l.name, 14.5f, Ui.TXT));
            info.addView(Ui.t(a, M.money(l.price) + " × " + l.qty + " = " + M.money(l.total()), 12, Ui.MUTED));
            row.addView(info, Ui.weight(1));

            TextView plus = Ui.button(a, "+", Ui.SURF2, Ui.TXT, v -> {
                l.qty++;
                render();
            });
            row.addView(plus, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
            TextView minus = Ui.button(a, "−", Ui.SURF2, Ui.TXT, v -> {
                l.qty--;
                if (l.qty <= 0) a.cart.remove(l);
                render();
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40));
            plp.setMarginStart(Ui.dp(a, 6));
            row.addView(minus, plp);
            list.addView(row, rlp);
        }
        if (a.cart.isEmpty()) {
            TextView empty = Ui.t(a, "السلة فاضية", 14, Ui.MUTED);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(a, 40), 0, 0);
            list.addView(empty);
        }
        renderTotals();
    }

    private void renderTotals() {
        totalsBox.removeAllViews();
        long sub = a.cartSubtotal();
        long tax = Math.round((sub - discount) * a.taxPercent() / 100.0);
        long total = sub - discount + tax;

        LinearLayout disc = Ui.row(a);
        disc.addView(Ui.t(a, "خصم", 13, Ui.MUTED), Ui.weight(1));
        disc.addView(Ui.ghost(a, discount > 0 ? M.moneyCur(discount, a.cur()) : "إضافة خصم", Ui.TXT, v -> a.prompt("خصم", "قيمة الخصم", "", s -> {
            discount = Math.min(M.parseMoney(s), sub);
            render();
        })), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(a, 40)));
        totalsBox.addView(disc);

        addRow("الإجمالي قبل الضريبة", M.moneyCur(sub - discount, a.cur()), Ui.MUTED);
        if (a.taxPercent() > 0) addRow("ضريبة " + a.taxPercent() + "%", M.moneyCur(tax, a.cur()), Ui.MUTED);
        addRow("الإجمالي", M.moneyCur(total, a.cur()), Ui.TXT);
    }

    private void addRow(String label, String value, int color) {
        LinearLayout r = Ui.row(a);
        r.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        r.addView(Ui.t(a, label, 13, Ui.MUTED), Ui.weight(1));
        r.addView(Ui.tb(a, value, 15, color));
        totalsBox.addView(r);
    }
}
