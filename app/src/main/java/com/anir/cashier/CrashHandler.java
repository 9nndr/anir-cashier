package com.anir.cashier;

import android.content.Context;
import android.content.Intent;
import android.os.Process;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Keeps the app from vanishing: records the crash and reopens on the error screen. */
public final class CrashHandler implements Thread.UncaughtExceptionHandler {
    private static final String FILE = "last_crash.txt";
    private static boolean installed;

    private final Context ctx;

    private CrashHandler(Context c) {
        this.ctx = c.getApplicationContext();
    }

    public static void install(Context c) {
        if (installed) return;
        installed = true;
        Thread.setDefaultUncaughtExceptionHandler(new CrashHandler(c));
    }

    public static File file(Context c) {
        return new File(c.getFilesDir(), FILE);
    }

    public static String read(Context c) {
        try {
            File f = file(c);
            if (!f.exists()) return null;
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            in.close();
            return out.toString("UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    public static void clear(Context c) {
        try { file(c).delete(); } catch (Exception ignored) {}
    }

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String text = stamp + "\n" + e.getClass().getName() + ": " + e.getMessage() + "\n\n" + sw.toString();
        try (FileOutputStream out = new FileOutputStream(file(ctx))) {
            out.write(text.getBytes("UTF-8"));
        } catch (Exception ignored) {}
        try {
            Intent i = new Intent(ctx, MainActivity.class);
            i.putExtra("crash", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            ctx.startActivity(i);
            Thread.sleep(600);
        } catch (Exception ignored) {}
        Process.killProcess(Process.myPid());
        System.exit(10);
    }
}
