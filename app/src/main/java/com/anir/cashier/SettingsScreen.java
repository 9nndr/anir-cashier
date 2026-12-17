package com.anir.cashier;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class SettingsScreen {
    private final MainActivity a;

    public SettingsScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);

        LinearLayout head = Ui.row(a);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        head.addView(Ui.tb(a, "المزيد", 19, Ui.TXT), Ui.weight(1));
        root.addView(head);

        ScrollView sv = new ScrollView(a);
        LinearLayout body = Ui.col(a);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 14));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        Model.Shift sh = a.db.openShiftRow();
        LinearLayout shiftCard = Ui.card(a);
        shiftCard.addView(Ui.tb(a, sh == null ? "الوردية مقفولة" : "وردية مفتوحة", 15, sh == null ? Ui.AMBER : Ui.PRIMARY));
        shiftCard.addView(Ui.t(a, sh == null ? "افتح وردية قبل ما تبدأ تبيع" : "بدأت " + M.dt(sh.openedAt), 12, Ui.MUTED));
        shiftCard.addView(Ui.ghost(a, "إدارة الوردية", Ui.TXT, v -> a.push(new ShiftScreen(a).build())));
        body.addView(shiftCard);

        body.addView(section("المتجر"));
        body.addView(rowSetting("اسم المتجر", "merchant", "متجري", false));
        body.addView(rowSetting("الفرع", "branch", "", false));
        body.addView(rowSetting("رقم الهاتف", "phone", "", false));
        body.addView(rowSetting("العملة", "currency", "ج.م", false));
        body.addView(rowSetting("نسبة الضريبة %", "tax_percent", "0", true));
        body.addView(rowSetting("رسالة أسفل الفاتورة", "footer", "شكراً لتعاملكم معنا", false));
        body.addView(rowSetting("حد تنبيه المخزون", "low_stock", "5", true));
        body.addView(rowSetting("اسم الكاشير", "cashier", "أنير", false));

        body.addView(section("الأمان"));
        body.addView(rowAction("تغيير رقم الدخول", "PIN", v -> a.prompt("رقم دخول جديد", "٤ أرقام", "", s -> {
            if (s.length() < 4) {
                a.toast("الرقم قصير");
                return;
            }
            a.db.set("pin_hash", Db.hashPin(s));
            a.toast("تم تغيير الرقم");
        })));
        body.addView(rowAction("قفل الدخول", a.db.get("pin_enabled", "1").equals("1") ? "مفعّل" : "مقفول", v -> {
            boolean on = a.db.get("pin_enabled", "1").equals("1");
            a.db.set("pin_enabled", on ? "0" : "1");
            a.showTab(4);
        }));

        body.addView(section("البيانات"));
        body.addView(rowAction("نسخة احتياطية من البيانات", "حفظ ملف", v -> a.exportBackup()));
        body.addView(rowAction("استرجاع نسخة احتياطية", "اختيار ملف", v -> a.restoreBackup()));
        body.addView(rowAction("تصدير المنتجات", "CSV", v -> exportProducts()));

        body.addView(section("عن التطبيق"));
        LinearLayout about = Ui.card(a);
        about.addView(Ui.tb(a, "أنير كاشير 1.0", 14, Ui.TXT));
        TextView note = Ui.t(a, "تطبيق كاشير للموبايل بواجهة عربية: بيع، مرتجعات، إيصالات، ورديات وتقارير. الدفع بالبطاقة هنا محاكاة للعرض فقط — التطبيق مش بيقرأ كروت ولا بيسحب فلوس.", 12, Ui.MUTED);
        note.setPadding(0, Ui.dp(a, 8), 0, 0);
        about.addView(note);
        body.addView(about);

        return root;
    }

    private View section(String title) {
        TextView t = Ui.tb(a, title, 12.5f, Ui.MUTED);
        t.setPadding(Ui.dp(a, 4), Ui.dp(a, 16), 0, Ui.dp(a, 6));
        return t;
    }

    private View rowSetting(final String label, final String key, final String def, final boolean numeric) {
        LinearLayout row = Ui.row(a);
        row.setBackground(Ui.box(a, Ui.SURF, 12, Ui.STROKE));
        row.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(a, 3), 0, Ui.dp(a, 3));
        row.addView(Ui.t(a, label, 13.5f, Ui.TXT), Ui.weight(1));
        String value = a.db.get(key, def);
        row.addView(Ui.tb(a, value.isEmpty() ? "—" : value, 13, Ui.MUTED));
        row.setClickable(true);
        row.setOnClickListener(v -> a.prompt(label, numeric ? "رقم" : "القيمة", a.db.get(key, def), s -> {
            a.db.set(key, s.trim());
            a.showTab(4);
        }));
        row.setLayoutParams(lp);
        return row;
    }

    private View rowAction(String label, String value, View.OnClickListener l) {
        LinearLayout row = Ui.row(a);
        row.setBackground(Ui.box(a, Ui.SURF, 12, Ui.STROKE));
        row.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(a, 3), 0, Ui.dp(a, 3));
        row.addView(Ui.t(a, label, 13.5f, Ui.TXT), Ui.weight(1));
        row.addView(Ui.tb(a, value, 13, Ui.MUTED));
        row.setClickable(true);
        row.setOnClickListener(l);
        row.setLayoutParams(lp);
        return row;
    }

    private void exportProducts() {
        StringBuilder b = new StringBuilder();
        b.append("name,barcode,price,stock,category\n");
        for (Model.Product p : a.db.products("", "الكل")) {
            b.append(p.name).append(',').append(p.barcode).append(',').append(M.money(p.price)).append(',')
                    .append(p.stock).append(',').append(p.category).append('\n');
        }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "المنتجات");
        i.putExtra(Intent.EXTRA_TEXT, b.toString());
        a.startActivity(Intent.createChooser(i, "تصدير المنتجات"));
    }
}
