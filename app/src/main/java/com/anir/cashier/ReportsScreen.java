package com.anir.cashier;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class ReportsScreen {
    private final MainActivity a;
    private int range = 0;

    public ReportsScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        head.addView(Ui.tb(a, "التقارير", 19, Ui.TXT), Ui.weight(1));
        head.addView(Ui.ghost(a, "تصدير", Ui.TXT, v -> export()), new LinearLayout.LayoutParams(Ui.dp(a, 92), Ui.dp(a, 42)));
        root.addView(head);

        LinearLayout chips = Ui.row(a);
        chips.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 8));
        String[] labels = {"اليوم", "٧ أيام", "٣٠ يوم"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView c = Ui.chip(a, labels[i], range == i, v -> {
                range = idx;
                a.showTab(3);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.setMarginEnd(Ui.dp(a, 6));
            chips.addView(c, lp);
        }
        root.addView(chips);

        ScrollView sv = new ScrollView(a);
        LinearLayout body = Ui.col(a);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 12));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        long from = range == 0 ? M.todayStart() : (range == 1 ? M.daysAgo(6) : M.daysAgo(29));
        long to = System.currentTimeMillis() + 1000;
        Model.Totals t = a.db.totals(from, to);

        LinearLayout grid1 = Ui.row(a);
        grid1.addView(kpi("الفواتير", String.valueOf(t.salesCount), Ui.TXT), kpiLp(0));
        grid1.addView(kpi("الصافي", M.money(t.net()), Ui.PRIMARY), kpiLp(1));
        body.addView(grid1);

        LinearLayout grid2 = Ui.row(a);
        grid2.addView(kpi("نقدي", M.money(t.cashTotal), Ui.TXT), kpiLp(0));
        grid2.addView(kpi("بطاقة تجريبي (مش محسوب)", M.money(t.cardTotal), Ui.AMBER), kpiLp(1));
        body.addView(grid2);

        LinearLayout grid3 = Ui.row(a);
        grid3.addView(kpi("مرتجعات", M.money(t.refundTotal), Ui.DANGER), kpiLp(0));
        grid3.addView(kpi("خصومات", M.money(t.discount), Ui.MUTED), kpiLp(1));
        body.addView(grid3);

        LinearLayout grid4 = Ui.row(a);
        grid4.addView(kpi("ربح تقديري", M.money(a.db.profit(from, to)), Ui.PRIMARY), kpiLp(0));
        grid4.addView(kpi("متوسط الفاتورة", M.money(t.salesCount > 0 ? t.salesTotal / t.salesCount : 0), Ui.TXT), kpiLp(1));
        body.addView(grid4);

        LinearLayout chartCard = Ui.card(a);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(0, Ui.dp(a, 8), 0, 0);
        chartCard.addView(Ui.tb(a, "آخر ٧ أيام (مبيعات حقيقية فقط)", 14, Ui.TXT));
        long[] days = a.db.dailyTotals(M.daysAgo(6), 7);
        long sum = 0;
        for (long d : days) sum += d;
        if (sum == 0) chartCard.addView(Ui.t(a, "مفيش مبيعات في آخر ٧ أيام", 12, Ui.MUTED));
        BarChart chart = new BarChart(a, days);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 130));
        blp.setMargins(0, Ui.dp(a, 10), 0, 0);
        chartCard.addView(chart, blp);
        body.addView(chartCard, clp);

        List<Model.Top> top = a.db.topProducts(from, to, 5);
        LinearLayout topCard = Ui.card(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(0, Ui.dp(a, 10), 0, 0);
        topCard.addView(Ui.tb(a, "الأكثر بيعاً", 14, Ui.TXT));
        if (top.isEmpty()) {
            topCard.addView(Ui.t(a, "مفيش بيانات في الفترة دي", 12.5f, Ui.MUTED));
        }
        for (Model.Top tp : top) {
            LinearLayout r = Ui.row(a);
            r.setPadding(0, Ui.dp(a, 8), 0, 0);
            r.addView(Ui.t(a, tp.name, 13.5f, Ui.TXT), Ui.weight(1));
            r.addView(Ui.tb(a, tp.qty + " ×", 13, Ui.MUTED));
            TextView v = Ui.tb(a, M.money(tp.total), 13, Ui.PRIMARY);
            v.setPadding(Ui.dp(a, 10), 0, 0, 0);
            r.addView(v);
            topCard.addView(r);
        }
        body.addView(topCard, tlp);

        int threshold = (int) a.db.getLong("low_stock", 5);
        List<Model.Product> low = a.db.lowStock(threshold);
        LinearLayout lowCard = Ui.card(a);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.setMargins(0, Ui.dp(a, 10), 0, 0);
        lowCard.addView(Ui.tb(a, "مخزون منخفض (" + low.size() + ")", 14, Ui.TXT));
        if (low.isEmpty()) lowCard.addView(Ui.t(a, "مفيش منتجات قربت تخلص", 12.5f, Ui.MUTED));
        for (Model.Product p : low) {
            LinearLayout r = Ui.row(a);
            r.setPadding(0, Ui.dp(a, 8), 0, 0);
            r.addView(Ui.t(a, p.name, 13.5f, Ui.TXT), Ui.weight(1));
            r.addView(Ui.tb(a, String.valueOf(p.stock), 13, Ui.AMBER));
            lowCard.addView(r);
        }
        body.addView(lowCard, llp);

        return root;
    }

    private LinearLayout kpi(String label, String value, int color) {
        LinearLayout c = Ui.card(a);
        c.addView(Ui.t(a, label, 12, Ui.MUTED));
        TextView v = Ui.tb(a, value, 20, color);
        v.setPadding(0, Ui.dp(a, 6), 0, 0);
        c.addView(v);
        return c;
    }

    private LinearLayout.LayoutParams kpiLp(int index) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(index == 0 ? 0 : Ui.dp(a, 4), Ui.dp(a, 4), index == 0 ? Ui.dp(a, 4) : 0, Ui.dp(a, 4));
        return lp;
    }

    private void export() {
        long from = range == 0 ? M.todayStart() : (range == 1 ? M.daysAgo(6) : M.daysAgo(29));
        long to = System.currentTimeMillis() + 1000;
        List<Model.Sale> sales = a.db.sales(from, to, "", 1000);
        StringBuilder b = new StringBuilder();
        b.append("id,date,kind,tender,total,status,cashier\n");
        for (Model.Sale s : sales) {
            b.append(s.id).append(',').append(M.dt(s.ts)).append(',').append(s.kind).append(',')
                    .append(s.tender).append(',').append(M.money(s.total)).append(',')
                    .append(s.status).append(',').append(s.cashier).append('\n');
        }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "تقرير المبيعات");
        i.putExtra(Intent.EXTRA_TEXT, b.toString());
        a.startActivity(Intent.createChooser(i, "تصدير التقرير"));
    }

    static class BarChart extends View {
        private final long[] data;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

        BarChart(Context c, long[] data) {
            super(c);
            this.data = data;
            text.setColor(Ui.MUTED);
            text.setTextSize(c.getResources().getDisplayMetrics().scaledDensity * 9f);
            text.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float labelH = h * 0.22f;
            float chartH = h - labelH;
            long max = 1;
            for (long v : data) max = Math.max(max, Math.abs(v));
            float slot = w / data.length;
            float barW = slot * 0.46f;
            p.setColor(Ui.STROKE);
            canvas.drawRect(0, chartH, w, chartH + 1, p);
            long now = System.currentTimeMillis();
            for (int i = 0; i < data.length; i++) {
                float bh = chartH * (Math.abs(data[i]) / (float) max) * 0.92f;
                float left = i * slot + (slot - barW) / 2f;
                p.setColor(i == data.length - 1 ? Ui.PRIMARY : Ui.PRIMARY_D);
                canvas.drawRoundRect(left, chartH - bh, left + barW, chartH, barW / 3f, barW / 3f, p);
                long day = M.daysAgo(data.length - 1 - i);
                canvas.drawText(M.d(day), i * slot + slot / 2f, h - 2, text);
            }
        }
    }
}
