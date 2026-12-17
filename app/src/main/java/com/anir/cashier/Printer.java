package com.anir.cashier;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class Printer {
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private Printer() {}

    public static void print(final MainActivity a, final String text) {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) {
            a.alert("الطابعة", "الموبايل مش بيدعم البلوتوث");
            return;
        }
        if (Build.VERSION.SDK_INT >= 31 && a.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != 0) {
            a.requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"}, 41);
            a.toast("اسمح بالبلوتوث وبعدها جرّب الطباعة تاني");
            return;
        }
        if (!adapter.isEnabled()) {
            a.alert("الطابعة", "شغّل البلوتوث الأول");
            return;
        }
        final List<BluetoothDevice> devices = new ArrayList<>();
        Set<BluetoothDevice> bonded = adapter.getBondedDevices();
        if (bonded != null) devices.addAll(bonded);
        if (devices.isEmpty()) {
            a.alert("الطابعة", "مفيش أجهزة بلوتوث متزاوجة. زاوج طابعة الإيصالات من إعدادات البلوتوث الأول.");
            return;
        }
        String[] names = new String[devices.size()];
        for (int i = 0; i < devices.size(); i++) {
            BluetoothDevice d = devices.get(i);
            names[i] = (d.getName() == null ? "جهاز" : d.getName()) + "\n" + d.getAddress();
        }
        new android.app.AlertDialog.Builder(a)
                .setTitle("اختار الطابعة")
                .setItems(names, (dlg, which) -> send(a, devices.get(which), text))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static void send(final MainActivity a, final BluetoothDevice device, final String text) {
        new Thread(() -> {
            BluetoothSocket socket = null;
            final String[] result = new String[1];
            try {
                socket = device.createRfcommSocketToServiceRecord(SPP);
                socket.connect();
                OutputStream out = socket.getOutputStream();
                out.write(new byte[]{0x1B, 0x40});
                out.write(new byte[]{0x1B, 0x61, 0x01});
                Charset cs;
                try {
                    cs = Charset.forName("IBM864");
                } catch (Exception e) {
                    cs = Charset.forName("UTF-8");
                }
                out.write(text.getBytes(cs));
                out.write(new byte[]{0x0A, 0x0A, 0x0A});
                out.write(new byte[]{0x1D, 0x56, 0x00});
                out.flush();
                result[0] = null;
            } catch (Exception e) {
                result[0] = e.getMessage() == null ? e.toString() : e.getMessage();
            } finally {
                try {
                    if (socket != null) socket.close();
                } catch (Exception ignored) {}
            }
            new Handler(Looper.getMainLooper()).post(() -> {
                if (result[0] == null) a.toast("اتبعت للطابعة");
                else a.alert("الطباعة فشلت", result[0] + "\n\nاتأكد إن الطابعة شغالة ومزاوجة، وإنها بتدعم العربية (CP864).");
            });
        }).start();
    }
}
