package com.anir.cashier;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class M {
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00", new DecimalFormatSymbols(Locale.US));
    private static final DecimalFormat PLAIN = new DecimalFormat("0.##", new DecimalFormatSymbols(Locale.US));

    private M() {}

    public static String money(long piastres) {
        return MONEY.format(piastres / 100.0);
    }

    public static String moneyCur(long piastres, String cur) {
        return money(piastres) + " " + cur;
    }

    public static String plain(double v) {
        return PLAIN.format(v);
    }

    public static long parseMoney(String s) {
        if (s == null) return 0;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '٠' && c <= '٩') b.append((char) ('0' + (c - '٠')));
            else if (c >= '۰' && c <= '۹') b.append((char) ('0' + (c - '۰')));
            else if (c >= '0' && c <= '9') b.append(c);
            else if (c == '.' || c == '٫') b.append('.');
        }
        String t = b.toString();
        if (t.isEmpty()) return 0;
        try {
            return Math.round(Double.parseDouble(t) * 100.0);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String digitsOnly(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') b.append(c);
            else if (c >= '٠' && c <= '٩') b.append((char) ('0' + (c - '٠')));
        }
        return b.toString();
    }

    public static long dayStart(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long todayStart() {
        return dayStart(System.currentTimeMillis());
    }

    public static long daysAgo(int days) {
        return todayStart() - days * 86400000L;
    }

    public static String dt(long ts) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(ts));
    }

    public static String d(long ts) {
        return new SimpleDateFormat("dd/MM", Locale.US).format(new Date(ts));
    }

    public static String hm(long ts) {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(ts));
    }

    public static String duration(long ms) {
        long mins = ms / 60000L;
        long h = mins / 60;
        long m = mins % 60;
        if (h <= 0) return m + " دقيقة";
        return h + " ساعة " + (m > 0 ? m + " دقيقة" : "");
    }
}
