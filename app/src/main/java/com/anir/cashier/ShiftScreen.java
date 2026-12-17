package com.anir.cashier;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class ShiftScreen {
    private final MainActivity a;

    public ShiftScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 8));
        head.addView(Ui.tb(a, "الوردية", 19, Ui.TXT), Ui.weight(1));
        head.addView(Ui.ghost(a, "رجوع", Ui.MUTED, v -> a.pop()));
        root.addView(head);

        ScrollView sv = new ScrollView(a);
        LinearLayout body = Ui.col(a);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 14));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        final Model.Shift open = a.db.openShiftRow();
        if (open == null) {
            LinearLayout card = Ui.card(a);
            card.addView(Ui.tb(a, "مفيش وردية مفتوحة", 16, Ui.TXT));
            TextView note = Ui.t(a, "الوردية بتجمع مبيعات الكاشير من لحظة الفتح لحد الإغلاق، وتطلع تقرير Z في الآخر.", 12.5f, Ui.MUTED);
            note.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 12));
            card.addView(note);
            card.addView(Ui.button(a, "فتح وردية", Ui.PRIMARY, 0xFF06110D, v ->
                    a.prompt("فتح وردية", "النقدية الافتتاحية في الدرج", "", s -> {
                        long cash = M.parseMoney(s);
                        a.db.openShift(cash, a.cashier());
                        a.push(new ShiftScreen(a).build());
                    })), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 52)));
            body.addView(card);
        } else {
            Model.Totals t = a.db.totalsForShift(open.id);
            LinearLayout card = Ui.card(a);
            card.addView(Ui.tb(a, "وردية مفتوحة", 16, Ui.PRIMARY));
            card.addView(Ui.t(a, "من " + M.dt(open.openedAt) + " · " + a.cashier(), 12, Ui.MUTED));
            card.addView(Ui.space(a, 10));
            addRow(card, "النقدية الافتتاحية", M.moneyCur(open.openingCash, a.cur()), Ui.TXT);
            addRow(card, "عدد الفواتير", String.valueOf(t.salesCount), Ui.TXT);
            addRow(card, "مبيعات نقدي", M.moneyCur(t.cashTotal, a.cur()), Ui.TXT);
            addRow(card, "مبيعات بطاقة (تجريبي)", M.moneyCur(t.cardTotal, a.cur()), Ui.AMBER);
            addRow(card, "مرتجعات", M.moneyCur(t.refundTotal, a.cur()), Ui.DANGER);
            addRow(card, "المتوقع في الدرج", M.moneyCur(t.expectedCash(open.openingCash), a.cur()), Ui.PRIMARY);
            TextView close = Ui.button(a, "إغلاق الوردية وتقرير Z", Ui.SURF2, Ui.TXT, v ->
                    a.prompt("إغلاق الوردية", "النقدية الفعلية المعدودة", "", s -> closeShift(open, M.parseMoney(s))));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 52));
            clp.setMargins(0, Ui.dp(a, 12), 0, 0);
            card.addView(close, clp);
            body.addView(card);
        }

        body.addView(Ui.space(a, 14));
        body.addView(Ui.tb(a, "الورديات السابقة", 15, Ui.TXT));
        List<Model.Shift> shifts = a.db.shifts(12);
        if (shifts.isEmpty()) body.addView(Ui.t(a, "مفيش ورديات مسجلة", 12.5f, Ui.MUTED));
        for (Model.Shift s : shifts) {
            if ("open".equals(s.status)) continue;
            Model.Totals t = a.db.totalsForShift(s.id);
            LinearLayout row = Ui.row(a);
            row.setBackground(Ui.box(a, Ui.SURF, 14, Ui.STROKE));
            row.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
            LinearLayout col = Ui.col(a);
            col.addView(Ui.tb(a, "وردية #" + s.id + " · " + M.d(s.openedAt), 13.5f, Ui.TXT));
            col.addView(Ui.t(a, M.dt(s.openedAt) + " ← " + M.hm(s.closedAt), 11.5f, Ui.MUTED));
            row.addView(col, Ui.weight(1));
            LinearLayout right = Ui.col(a);
            right.addView(Ui.tb(a, M.money(t.net()), 13.5f, Ui.TXT));
            long diff = s.countedCash - t.expectedCash(s.openingCash);
            right.addView(Ui.t(a, (diff == 0 ? "مطابق" : (diff > 0 ? "زيادة " : "عجز ") + M.money(Math.abs(diff))), 11.5f,
                    diff == 0 ? Ui.PRIMARY : Ui.DANGER));
            row.addView(right);
            body.addView(row, lp);
        }
        return root;
    }

    private void closeShift(Model.Shift open, long counted) {
        Model.Totals t = a.db.totalsForShift(open.id);
        long expected = t.expectedCash(open.openingCash);
        long diff = counted - expected;
        a.db.closeShift(open.id, counted);
        LinearLayout msg = Ui.col(a);
        msg.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), 0);
        addRow(msg, "مبيعات الفترة", M.moneyCur(t.net(), a.cur()), Ui.TXT);
        addRow(msg, "المتوقع في الدرج", M.moneyCur(expected, a.cur()), Ui.TXT);
        addRow(msg, "المعدود فعلياً", M.moneyCur(counted, a.cur()), Ui.TXT);
        addRow(msg, diff == 0 ? "النتيجة: مطابق" : (diff > 0 ? "زيادة" : "عجز"), M.moneyCur(Math.abs(diff), a.cur()),
                diff == 0 ? Ui.PRIMARY : Ui.DANGER);
        new android.app.AlertDialog.Builder(a)
                .setTitle("تقرير Z — وردية #" + open.id)
                .setView(msg)
                .setPositiveButton("تمام", (d, w) -> a.push(new ShiftScreen(a).build()))
                .show();
    }

    private void addRow(LinearLayout parent, String label, String value, int color) {
        LinearLayout r = Ui.row(a);
        r.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        r.addView(Ui.t(a, label, 13, Ui.MUTED), Ui.weight(1));
        r.addView(Ui.tb(a, value, 14, color));
        parent.addView(r);
    }
}
