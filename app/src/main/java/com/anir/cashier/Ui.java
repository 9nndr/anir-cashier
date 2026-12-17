package com.anir.cashier;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ColorDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    public static final int BG = 0xFF0B0F14;
    public static final int SURF = 0xFF141A22;
    public static final int SURF2 = 0xFF1C242F;
    public static final int STROKE = 0xFF27313D;
    public static final int TXT = 0xFFE9EFF6;
    public static final int MUTED = 0xFF8B97A8;
    public static final int PRIMARY = 0xFF16C098;
    public static final int PRIMARY_D = 0xFF0C7A62;
    public static final int AMBER = 0xFFF5A524;
    public static final int DANGER = 0xFFEF5350;
    public static final int OK = 0xFF22C55E;

    public static final Typeface REG = Typeface.create("sans-serif", Typeface.NORMAL);
    public static final Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable box(Context c, int fill, float radiusDp) {
        return box(c, fill, radiusDp, 0);
    }

    public static GradientDrawable box(Context c, int fill, float radiusDp, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) d.setStroke(dp(c, 1), stroke);
        return d;
    }

    public static TextView t(Context c, String s, float sp, int color) {
        TextView v = new TextView(c);
        v.setText(s);
        if (s != null && s.length() > 0 && (Character.isDigit(s.charAt(0)) || s.charAt(0) == '#'))
            v.setTextDirection(View.TEXT_DIRECTION_LTR);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(REG);
        v.setIncludeFontPadding(false);
        return v;
    }

    public static TextView tb(Context c, String s, float sp, int color) {
        TextView v = t(c, s, sp, color);
        v.setTypeface(MED);
        return v;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static View space(Context c, int hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, hDp)));
        return v;
    }

    public static View gap(Context c, int wDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), 1));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(STROKE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        v.setLayoutParams(p);
        return v;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = col(c);
        l.setBackground(box(c, SURF, 16, STROKE));
        int p = dp(c, 14);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static void ripple(View v, int color) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(v.getContext(), 14));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(color), v.getBackground(), mask));
    }

    public static TextView button(Context c, String label, int bg, int fg, View.OnClickListener l) {
        TextView b = tb(c, label, 15, fg);
        b.setGravity(Gravity.CENTER);
        b.setBackground(box(c, bg, 14));
        b.setPadding(dp(c, 18), dp(c, 14), dp(c, 18), dp(c, 14));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(l);
        ripple(b, 0x33FFFFFF);
        return b;
    }

    public static TextView ghost(Context c, String label, int fg, View.OnClickListener l) {
        TextView b = tb(c, label, 14, fg);
        b.setGravity(Gravity.CENTER);
        b.setBackground(box(c, SURF2, 12, STROKE));
        b.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        b.setClickable(true);
        b.setOnClickListener(l);
        ripple(b, 0x22FFFFFF);
        return b;
    }

    public static TextView pill(Context c, String label, int color) {
        TextView v = tb(c, label, 11, color);
        int bg = (color & 0x00FFFFFF) | 0x1A000000;
        v.setBackground(box(c, bg, 8));
        v.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        return v;
    }

    public static TextView chip(Context c, String label, boolean on, View.OnClickListener l) {
        TextView v = tb(c, label, 13, on ? 0xFF06110D : MUTED);
        v.setBackground(box(c, on ? PRIMARY : SURF2, 20, on ? 0 : STROKE));
        v.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        v.setClickable(true);
        v.setOnClickListener(l);
        ripple(v, 0x33FFFFFF);
        return v;
    }

    public static EditText input(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(0xFF5E6A7A);
        e.setTextColor(TXT);
        e.setTextSize(15);
        e.setTypeface(REG);
        e.setBackground(box(c, SURF2, 12, STROKE));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        e.setSingleLine(true);
        return e;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    public static View margin(Context c, View v, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                v.getLayoutParams() == null ? ViewGroup.LayoutParams.MATCH_PARENT : v.getLayoutParams().width,
                v.getLayoutParams() == null ? ViewGroup.LayoutParams.WRAP_CONTENT : v.getLayoutParams().height);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        v.setLayoutParams(p);
        return v;
    }

    public static LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static View rowItem(Context c, String title, String sub, String value, int valueColor, View.OnClickListener l) {
        LinearLayout r = row(c);
        r.setPadding(0, dp(c, 12), 0, dp(c, 12));
        LinearLayout texts = col(c);
        texts.addView(tb(c, title, 15, TXT));
        if (sub != null && !sub.isEmpty()) {
            TextView s = t(c, sub, 12, MUTED);
            s.setPadding(0, dp(c, 4), 0, 0);
            texts.addView(s);
        }
        r.addView(texts, weight(1));
        if (value != null) r.addView(tb(c, value, 15, valueColor));
        if (l != null) {
            r.setClickable(true);
            r.setOnClickListener(l);
        }
        return r;
    }
}
