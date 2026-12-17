#!/usr/bin/env python3
"""Drive the installed app on a real Android runtime through adb and report crashes.

Every step records a screenshot plus the visible text, so a miss can be diagnosed
from the artifact instead of guessed at. Toasts make uiautomator dumps flaky, so
every lookup retries for a while before it gives up.
"""
import subprocess, sys, time, re, os, xml.etree.ElementTree as ET

PKG = "com.anir.cashier"
ACT = f"{PKG}/.MainActivity"
OUT = "/tmp/device"
os.makedirs(OUT, exist_ok=True)
misses = []
done = []


def sh(cmd, timeout=120):
    p = subprocess.run(cmd, shell=True, capture_output=True, text=True, timeout=timeout)
    return p.returncode, p.stdout, p.stderr


def alive():
    rc, out, _ = sh(f"adb shell pidof {PKG}")
    return rc == 0 and out.strip() != ""


def screen(name):
    sh(f"adb exec-out screencap -p > {OUT}/{name}.png")


def dump(retries=8):
    for _ in range(retries):
        sh("adb shell uiautomator dump --compressed /sdcard/ui.xml >/dev/null 2>&1")
        _, out, _ = sh("adb shell cat /sdcard/ui.xml")
        if "<hierarchy" in out and "</hierarchy>" in out:
            return out
        time.sleep(0.7)
    return ""


def nodes():
    xml = dump()
    try:
        root = ET.fromstring(xml)
    except Exception:
        return []
    res = []
    for n in root.iter("node"):
        b = re.findall(r"\d+", n.get("bounds", ""))
        if len(b) != 4:
            continue
        x1, y1, x2, y2 = map(int, b)
        res.append({
            "text": (n.get("text") or "").strip(),
            "desc": (n.get("content-desc") or "").strip(),
            "cls": n.get("class") or "",
            "c": ((x1 + x2) // 2, (y1 + y2) // 2),
        })
    return res


def visible():
    seen = []
    for n in nodes():
        t = n["text"] or n["desc"]
        if t and t not in seen:
            seen.append(t)
    return seen


def snapshot(name):
    texts = visible()
    with open(f"{OUT}/{name}.txt", "w") as f:
        f.write("\n".join(texts))
    return texts


def _match(n, label, contains):
    if contains:
        return label in n["text"] or label in n["desc"]
    return label == n["text"] or label == n["desc"]


def wait_node(label, contains=False, timeout=10):
    end = time.time() + timeout
    while time.time() < end:
        for n in nodes():
            if _match(n, label, contains):
                return n
        time.sleep(0.6)
    return None


def tap_node(n, settle=1.3):
    sh(f"adb shell input tap {n['c'][0]} {n['c'][1]}")
    time.sleep(settle)


def tap(label, contains=False, timeout=10, required=True, settle=1.3, note=None):
    n = wait_node(label, contains, timeout)
    if n:
        tap_node(n, settle)
        if note:
            done.append(note)
        return True
    misses.append(label)
    print(f"!! could not find '{label}' -- screen: {' | '.join(visible())[:500]}")
    if required:
        return False
    return False


def has(label, contains=False):
    return wait_node(label, contains, 1.5) is not None


def type_text(s):
    sh(f"adb shell input text '{s}'")
    time.sleep(0.8)


def type_into_field(s, index=0):
    edits = [n for n in nodes() if "EditText" in n["cls"]]
    if len(edits) > index:
        tap_node(edits[index], settle=0.7)
    else:
        print(f"!! no EditText on screen (wanted #{index}) -- {' | '.join(visible())[:400]}")
    type_text(s)


def key(code, wait=1.0):
    sh(f"adb shell input keyevent {code}")
    time.sleep(wait)


NAV = ["بيع", "المنتجات", "الفواتير", "التقارير", "المزيد"]


def nav_visible():
    texts = visible()
    return all(t in texts for t in NAV)


def goto_tab(name, timeout=12):
    for _ in range(7):
        if nav_visible():
            break
        key(4, 0.8)
    if not nav_visible():
        print(f"!! bottom nav not visible -- {' | '.join(visible())[:400]}")
        return False
    return tap(name, timeout=timeout)


def home():
    return goto_tab("بيع")


def login_if_needed():
    if has("دخول"):
        for d in "1234":
            tap(d)
        tap("دخول", settle=2.0)


def pay_cash(tendered="100"):
    if not tap("الدفع", required=False, settle=2.0):
        if has("متابعة الدفع"):
            done.append("cart already open, went straight to payment")
    tap("متابعة الدفع", settle=2.0)
    tap(tendered, required=False, settle=1.0)
    tap("تأكيد الدفع النقدي", settle=2.5, note="cash payment confirmed")


def check(step):
    if alive():
        return True
    _, out, _ = sh("adb logcat -d -v brief")
    fatal = [l for l in out.splitlines() if "FATAL" in l or "AndroidRuntime" in l or "at com.anir" in l]
    print(f"\n### CRASH after step: {step}")
    print("\n".join(fatal[-80:]))
    screen(f"crash-{step}")
    with open(f"{OUT}/crash-{step}.txt", "w") as f:
        f.write("\n".join(fatal[-300:]))
    return False


steps = []


def step(name):
    def deco(fn):
        steps.append((name, fn))
        return fn
    return deco


@step("launch")
def _():
    sh(f"adb shell am force-stop {PKG}")
    sh(f"adb shell am start -W -n {ACT}")
    time.sleep(3)


@step("login")
def _():
    login_if_needed()
    done.append("pin login")


@step("shift-open")
def _():
    goto_tab("المزيد")
    if tap("إدارة الوردية", settle=2.0):
        if tap("فتح وردية", required=False, settle=2.0):
            type_into_field("500")
            tap("حفظ", settle=2.0)
            done.append("shift opened")
    home()


@step("free-amount")
def _():
    tap("مبلغ حر", settle=1.8)
    type_into_field("12.5")
    tap("حفظ", settle=1.8)


@step("sell-items")
def _():
    tap("قهوة تركي", settle=1.6)
    tap("شاي", settle=1.6)
    done.append("items added to cart")


@step("cart-hold-resume")
def _():
    if tap("تعليق", required=False, settle=2.0):
        type_into_field("Test")
        tap("حفظ", required=False, settle=2.0, note="sale held")
        if tap("تعليق", required=False, settle=2.0):
            if has("الفواتير المعلّقة"):
                done.append("held list opened")
            tap("Test", contains=True, required=False, settle=2.0, note="held sale restored")
    tap("الدفع", settle=2.0)


@step("cart-and-discount")
def _():
    if has("السلة فاضية"):
        print("!! cart empty before discount step")
        tap("قهوة تركي", settle=1.6)
    tap("إضافة خصم", settle=1.8)
    type_into_field("2")
    tap("حفظ", settle=1.8, note="discount applied")


@step("cash-pay")
def _():
    pay_cash("100")


@step("receipt-actions")
def _():
    if tap("مشاركة", required=False, settle=2.0):
        done.append("share chooser opened")
        key(4)
    tap("طباعة", required=False, settle=2.5)
    if has("إلغاء"):
        tap("إلغاء", required=False, settle=1.2)
    tap("تمام", required=False, settle=1.5)
    tap("فاتورة جديدة", required=False, settle=2.0)


@step("card-demo")
def _():
    home()
    tap("قهوة تركي", settle=1.6)
    tap("الدفع", settle=2.0)
    tap("متابعة الدفع", settle=2.0)
    if tap("بطاقة (تجريبي)", settle=1.6):
        done.append("card demo selected")
    tap("بدء محاكاة الدفع", required=False, settle=7.0)
    tap("حفظ الفاتورة (تجريبي)", required=False, settle=2.5)
    if has("وضع تجريبي"):
        done.append("demo receipt shows demo banner")
    key(4)
    time.sleep(1.2)


@step("scan-camera")
def _():
    sh(f"adb shell pm grant {PKG} android.permission.CAMERA")
    home()
    scan = None
    for n in nodes():
        if "مسح" in n["desc"] or "مسح" in n["text"]:
            scan = n
            break
    if scan:
        tap_node(scan, settle=4.0)
        done.append("scanner opened")
        time.sleep(1.5)
        key(4)
        time.sleep(1.5)
    else:
        misses.append("desc:مسح")
        print("!! scan button not found")


@step("products-crud")
def _():
    goto_tab("المنتجات")
    if tap("منتج جديد", settle=2.0):
        type_into_field("TestItem", 0)
        type_into_field("7.5", 1)
        tap("حفظ", settle=2.0)
        if has("TestItem"):
            done.append("product created")
        if tap("TestItem", required=False, settle=2.0):
            tap("حذف", required=False, settle=1.6)
            tap("تأكيد", required=False, settle=2.0, note="product deleted")
    home()


@step("invoices")
def _():
    goto_tab("الفواتير")
    tap("٧ أيام", required=False, settle=1.5)
    texts = snapshot("invoices-visible")
    if any("#1" in t for t in texts):
        done.append("seeded v1.0 invoice still visible after upgrade")
    tap("اليوم", required=False, settle=1.2)


@step("reports")
def _():
    goto_tab("التقارير")
    tap("٣٠ يوم", required=False, settle=1.5)
    if has("ربح تقديري"):
        done.append("profit tile present")
    if has("متوسط الفاتورة"):
        done.append("average ticket tile present")
    if tap("تصدير", required=False, settle=2.5):
        done.append("report export triggered")
        key(4)
        time.sleep(1.0)
    tap("اليوم", required=False, settle=1.2)


@step("settings-rows")
def _():
    goto_tab("المزيد")
    if tap("اسم المتجر", settle=1.5):
        type_into_field("Shop")
        tap("حفظ", settle=1.8)
    if tap("نسبة الضريبة %", settle=1.5):
        type_into_field("14")
        tap("حفظ", settle=1.8, note="tax rate saved")
    tap("تغيير رقم الدخول", required=False, settle=1.5)
    tap("إلغاء", required=False, settle=1.2)
    sh("adb shell input swipe 360 1250 360 450 300")
    time.sleep(1.2)
    if tap("نسخة احتياطية من البيانات", required=False, settle=3.0):
        done.append("backup triggered")
        key(4)
        time.sleep(1.5)
    if tap("استرجاع نسخة احتياطية", required=False, settle=3.0):
        done.append("restore picker opened")
        key(4)
        time.sleep(1.5)
    home()


@step("refund-full")
def _():
    home()
    tap("قهوة تركي", settle=1.6)
    pay_cash("100")
    if tap("إرجاع الفاتورة كاملة", required=False, settle=2.0):
        tap("تأكيد", required=False, settle=2.5, note="full refund confirmed")
    tap("فاتورة جديدة", required=False, settle=2.0)


@step("refund-partial")
def _():
    home()
    tap("قهوة تركي", settle=1.6)
    tap("قهوة تركي", settle=1.2)
    pay_cash("100")
    if tap("إرجاع جزء من الفاتورة", required=False, settle=2.5):
        done.append("partial refund screen opened")
        if tap("−", required=False, settle=1.2):
            done.append("refund quantity reduced to make it a partial refund")
        if tap("تأكيد الإرجاع", required=False, settle=2.0):
            tap("تأكيد", required=False, settle=2.5, note="partial refund confirmed")
        if has("مرتجع جزئياً") or has("إيصال إرجاع"):
            done.append("partial refund recorded")
    tap("فاتورة جديدة", required=False, settle=2.0)


@step("verify-persisted")
def _():
    goto_tab("الفواتير")
    tap("٧ أيام", required=False, settle=1.5)
    joined = " | ".join(snapshot("invoices-after-refunds"))
    screen("invoices-after-refunds")
    if "مرتجع" in joined:
        done.append("refund status visible in the invoice list")
    else:
        misses.append("refund status in invoice list")
    goto_tab("التقارير")
    j2 = " | ".join(snapshot("reports-after-refunds"))
    screen("reports-after-refunds")
    if "مرتجعات" in j2:
        done.append("reports show the refunds figure after refunds")
    goto_tab("بيع")


@step("stress-taps")
def _():
    home()
    tap("قهوة تركي", settle=1.4)
    # rapid repeated taps on the pay button, then on nav tabs
    for _i in range(6):
        sh("adb shell input tap 226 1272")
        time.sleep(0.12)
    time.sleep(2.0)
    for name in ["الفواتير", "التقارير", "المنتجات", "بيع", "المزيد", "بيع"]:
        for _j in range(3):
            n = wait_node(name, timeout=3)
            if n:
                sh(f"adb shell input tap {n['c'][0]} {n['c'][1]}")
            time.sleep(0.15)
    time.sleep(2.0)
    done.append("rapid tap stress finished")


@step("crash-screen")
def _():
    sh("adb root")
    time.sleep(2)
    sh("adb wait-for-device")
    with open("/tmp/fake_crash.txt", "w") as f:
        f.write("2026-12-17 10:00:00\njava.lang.RuntimeException: demo\n\n"
                "at com.anir.cashier.SellScreen.onClick(SellScreen.java:123)\n"
                "at android.view.View.performClick(View.java:7000)\n"
                "at com.example.other.Thing.run(Thing.java:9)\n")
    sh("adb push /tmp/fake_crash.txt /data/local/tmp/fake_crash.txt")
    rc, uid, _ = sh(f"adb shell dumpsys package {PKG} | grep -m1 userId")
    u = re.search(r"userId=(\d+)", uid)
    if u:
        uidn = u.group(1)
        sh(f"adb shell mkdir -p /data/data/{PKG}/files")
        sh(f"adb shell cp /data/local/tmp/fake_crash.txt /data/data/{PKG}/files/last_crash.txt")
        sh(f"adb shell chown {uidn}:{uidn} /data/data/{PKG}/files/last_crash.txt")
        sh(f"adb shell chmod 600 /data/data/{PKG}/files/last_crash.txt")
    sh(f"adb shell am force-stop {PKG}")
    sh(f"adb shell am start -W -n {ACT} --ez crash true")
    time.sleep(3)
    texts = snapshot("crash-screen-visible")
    joined = "\n".join(texts)
    if "التطبيق وقف" in joined:
        done.append("crash screen rendered")
    if "<path>" in joined:
        done.append("crash summary redacted absolute paths")
    if "com.example" in joined:
        print("!! crash summary leaked a third-party frame")
        misses.append("crash summary leak")
    else:
        done.append("crash summary dropped third-party frames")
    tap("نسخ التفاصيل", required=False, settle=1.5, note="crash copy button tapped")
    tap("فتح التطبيق تاني", required=False, settle=2.5, note="crash screen reopened the app")


@step("back-navigation")
def _():
    for _i in range(4):
        key(4, 0.9)


@step("relaunch")
def _():
    sh(f"adb shell am force-stop {PKG}")
    time.sleep(1)
    sh(f"adb shell am start -W -n {ACT}")
    time.sleep(3)
    login_if_needed()
    goto_tab("التقارير")
    if has("الصافي"):
        done.append("reports still render after relaunch")


def seed():
    sh(f"adb shell am force-stop {PKG}")
    sh(f"adb shell am start -W -n {ACT}")
    time.sleep(3)
    login_if_needed()
    tap("قهوة تركي", settle=1.8)
    tap("الدفع", settle=2)
    tap("متابعة الدفع", settle=2)
    tap("المبلغ", required=False, settle=1.2)
    tap("تأكيد الدفع النقدي", settle=2.5)
    print("seeded one cash sale")
    sys.exit(0)


def main():
    if "--seed" in sys.argv:
        seed()
    print(sh("adb devices")[1])
    ok = True
    for name, fn in steps:
        print(f"--- {name}")
        try:
            fn()
        except Exception as e:
            print(f"!! step {name} raised {e}")
        screen(name)
        snapshot(name)
        if not check(name):
            ok = False
            break
    print("\nALL STEPS COMPLETED WITHOUT A CRASH" if ok else "\nSTOPPED ON A CRASH")
    print("EXERCISED:", done)
    print("MISSING ELEMENTS:", misses if misses else "none")
    sh(f"adb logcat -d -v brief > {OUT}/logcat.txt")
    sys.exit(0 if ok else 1)


main()
