package com.anir.cashier;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class CrashScreen {
    private final MainActivity a;

    public CrashScreen(MainActivity a) {
        this.a = a;
    }

    public View build() {
        String details = CrashHandler.read(a);
        if (details == null) details = "مفيش تفاصيل محفوظة";

        LinearLayout root = Ui.col(a);
        root.setBackgroundColor(Ui.BG);
        root.setPadding(Ui.dp(a, 16), Ui.dp(a, 24), Ui.dp(a, 16), Ui.dp(a, 14));

        root.addView(Ui.tb(a, "التطبيق وقف", 20, Ui.TXT));
        TextView sub = Ui.t(a, "حصل خطأ ومقدرناش نكمل. التفاصيل تحت، تقدر تبعتها وأنا أصلحها.", 13, Ui.MUTED);
        sub.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 12));
        root.addView(sub);

        LinearLayout box = Ui.col(a);
        box.setBackground(Ui.box(a, Ui.SURF, 14, Ui.STROKE));
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));
        final String text = details;
        TextView tv = Ui.t(a, details, 11.5f, Ui.TXT);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        ScrollView sv = new ScrollView(a);
        sv.addView(tv);
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout actions = Ui.row(a);
        TextView copy = Ui.ghost(a, "نسخ التفاصيل", Ui.TXT, v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    a.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("crash", text));
            a.toast("اتنسخت");
        });
        actions.addView(copy, new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1));
        TextView share = Ui.ghost(a, "مشاركة", Ui.TXT, v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            a.startActivity(Intent.createChooser(i, "مشاركة الخطأ"));
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1);
        slp.setMarginStart(Ui.dp(a, 8));
        actions.addView(share, slp);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(0, Ui.dp(a, 12), 0, 0);
        root.addView(actions, alp);

        TextView again = Ui.button(a, "فتح التطبيق تاني", Ui.PRIMARY, 0xFF06110D, v -> {
            CrashHandler.clear(a);
            a.showTab(0);
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54));
        glp.setMargins(0, Ui.dp(a, 10), 0, 0);
        root.addView(again, glp);
        return root;
    }
}
