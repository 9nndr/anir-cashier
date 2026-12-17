package com.anir.cashier;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class InvoicesScreen {
    private final MainActivity a;
    private LinearLayout list;
    private LinearLayout summary;
    private int range = 0; // 0 today, 1 week, 2 all

    public InvoicesScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        head.addView(Ui.tb(a, "الفواتير", 19, Ui.TXT), Ui.weight(1));
        root.addView(head);

        LinearLayout chips = Ui.row(a);
        chips.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 6));
        String[] labels = {"اليوم", "٧ أيام", "الكل"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView c = Ui.chip(a, labels[i], range == i, v -> {
                range = idx;
                a.showTab(2);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.setMarginEnd(Ui.dp(a, 6));
            chips.addView(c, lp);
        }
        root.addView(chips);

        summary = Ui.row(a);
        summary.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 6));
        root.addView(summary);

        ScrollView sv = new ScrollView(a);
        list = Ui.col(a);
        list.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 12));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        render();
        return root;
    }

    private long from() {
        if (range == 0) return M.todayStart();
        if (range == 1) return M.daysAgo(6);
        return 0;
    }

    private void render() {
        list.removeAllViews();
        summary.removeAllViews();
        long from = from();
        long to = System.currentTimeMillis() + 1000;
        List<Model.Sale> sales = a.db.sales(from, to, "", 300);
        Model.Totals t = a.db.totals(from, to);

        TextView c1 = Ui.pill(a, t.salesCount + " فاتورة", Ui.PRIMARY);
        TextView c2 = Ui.pill(a, "صافي " + M.moneyCur(t.net(), a.cur()), Ui.TXT);
        summary.addView(c1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(Ui.dp(a, 8));
        summary.addView(c2, lp);

        if (sales.isEmpty()) {
            list.addView(Ui.t(a, "مفيش فواتير في الفترة دي", 14, Ui.MUTED));
            return;
        }
        for (final Model.Sale s : sales) {
            LinearLayout row = Ui.row(a);
            row.setBackground(Ui.box(a, Ui.SURF, 14, Ui.STROKE));
            row.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));

            LinearLayout col = Ui.col(a);
            String kind = s.kind.equals("refund") ? "إرجاع #" + s.id : "فاتورة #" + s.id;
            col.addView(Ui.tb(a, kind, 14.5f, s.kind.equals("refund") ? Ui.DANGER : Ui.TXT));
            col.addView(Ui.t(a, M.dt(s.ts) + " · " + s.cashier, 11.5f, Ui.MUTED));
            row.addView(col, Ui.weight(1));

            LinearLayout right = Ui.col(a);
            right.setGravity(Gravity.END);
            right.addView(Ui.tb(a, M.moneyCur(s.total, a.cur()), 14.5f, s.kind.equals("refund") ? Ui.DANGER : Ui.TXT));
            String tender = s.tender.equals("cash") ? "نقدي" : "بطاقة تجريبي";
            if ("refunded".equals(s.status)) tender = "تم الإرجاع";
            else if ("partial".equals(s.status)) tender = "مرتجع جزئياً";
            boolean warn = s.demo || "partial".equals(s.status);
            right.addView(Ui.t(a, tender, 11.5f, warn ? Ui.AMBER : Ui.MUTED));
            row.addView(right);

            row.setOnClickListener(v -> a.push(new ReceiptScreen(a, s.id).build()));
            list.addView(row, rlp);
        }
    }
}
