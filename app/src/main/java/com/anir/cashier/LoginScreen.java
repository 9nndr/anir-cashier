package com.anir.cashier;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

public class LoginScreen {
    private final MainActivity a;
    private final StringBuilder pin = new StringBuilder();
    private TextView dots;

    public LoginScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(Ui.dp(a, 24), Ui.dp(a, 60), Ui.dp(a, 24), Ui.dp(a, 24));

        LinearLayout logo = Ui.col(a);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(Ui.box(a, Ui.PRIMARY, 22));
        logo.addView(new Icon(a, Icon.RECEIPT, 0xFF06110D), new LinearLayout.LayoutParams(Ui.dp(a, 34), Ui.dp(a, 34)));
        root.addView(logo, new LinearLayout.LayoutParams(Ui.dp(a, 64), Ui.dp(a, 64)));

        TextView name = Ui.tb(a, a.merchant(), 22, Ui.TXT);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, Ui.dp(a, 16), 0, 0);
        root.addView(name);
        TextView sub = Ui.t(a, "أدخل رقم الكاشير", 14, Ui.MUTED);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Ui.dp(a, 6), 0, 0);
        root.addView(sub);

        dots = Ui.tb(a, "○  ○  ○  ○", 22, Ui.MUTED);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, Ui.dp(a, 26), 0, Ui.dp(a, 26));
        root.addView(dots);

        LinearLayout pad = Ui.col(a);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "حذف", "دخول"};
        for (int r = 0; r < 4; r++) {
            LinearLayout row = Ui.row(a);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (int c = 0; c < 3; c++) {
                String k = keys[r * 3 + c];
                TextView b;
                if (k.equals("دخول")) {
                    b = Ui.button(a, k, Ui.PRIMARY, 0xFF06110D, null);
                } else if (k.equals("حذف")) {
                    b = Ui.button(a, k, Ui.SURF2, Ui.MUTED, null);
                } else {
                    b = Ui.button(a, k, Ui.SURF, Ui.TXT, null);
                }
                b.setTextSize(19);
                b.setPadding(0, Ui.dp(a, 16), 0, Ui.dp(a, 16));
                b.setOnClickListener(v -> onKey(k));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                lp.setMargins(Ui.dp(a, 5), Ui.dp(a, 5), Ui.dp(a, 5), Ui.dp(a, 5));
                row.addView(b, lp);
            }
            pad.addView(row);
        }
        root.addView(pad);

        if (a.db.get("pin_hash", "").isEmpty()) {
            TextView hint = Ui.t(a, "الرقم الافتراضي 1234 — غيّره من الإعدادات", 12, Ui.AMBER);
            hint.setPadding(0, Ui.dp(a, 18), 0, 0);
            root.addView(hint);
        }
        return root;
    }

    private void onKey(String k) {
        if (k.equals("حذف")) {
            if (pin.length() > 0) pin.deleteCharAt(pin.length() - 1);
        } else if (k.equals("دخول")) {
            if (a.db.checkPin(pin.toString())) {
                a.onLoginOk();
                return;
            }
            pin.setLength(0);
            a.toast("رقم غير صحيح");
        } else if (pin.length() < 8) {
            pin.append(k);
        }
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 4; i++) s.append(i < pin.length() ? "●  " : "○  ");
        dots.setText(s.toString());
        dots.setTextColor(pin.length() > 0 ? Ui.TXT : Ui.MUTED);
    }
}
