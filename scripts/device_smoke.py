#!/usr/bin/env python3
"""Drive the installed app on a real Android runtime through adb and report crashes."""
import subprocess, sys, time, re, os, xml.etree.ElementTree as ET

PKG = "com.anir.cashier"
ACT = f"{PKG}/.MainActivity"
OUT = "/tmp/device"
os.makedirs(OUT, exist_ok=True)
misses = []

def sh(cmd, timeout=90):
    p = subprocess.run(cmd, shell=True, capture_output=True, text=True, timeout=timeout)
    return p.returncode, p.stdout, p.stderr

def alive():
    rc, out, _ = sh(f"adb shell pidof {PKG}")
    return rc == 0 and out.strip() != ""

def screen(name):
    sh(f"adb exec-out screencap -p > {OUT}/{name}.png")

def dump():
    for _ in range(3):
        sh("adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1")
        rc, out, _ = sh("adb shell cat /sdcard/ui.xml")
        if "<hierarchy" in out:
            return out
        time.sleep(0.8)
    return ""

def nodes(xml):
    try:
        root = ET.fromstring(xml)
    except Exception:
        return []
    return [n.attrib for n in root.iter("node")]

def find(text, contains=False):
    for n in nodes(dump()):
        t = ((n.get("text") or "") + " " + (n.get("content-desc") or "")).strip()
        if (text in t) if contains else (t == text):
            b = re.findall(r"\d+", n.get("bounds", ""))
            if len(b) == 4:
                x1, y1, x2, y2 = map(int, b)
                return ((x1 + x2) // 2, (y1 + y2) // 2)
    return None

def tap(text, contains=False, wait=1.4, required=True):
    for attempt in range(3):
        pos = find(text, contains)
        if pos:
            sh(f"adb shell input tap {pos[0]} {pos[1]}")
            time.sleep(wait)
            return True
        time.sleep(1.0)
    misses.append(text)
    if required:
        print(f"!! could not find '{text}'")
    return False

def tap_desc(desc, wait=1.4):
    for n in nodes(dump()):
        if desc in (n.get("content-desc") or ""):
            b = re.findall(r"\d+", n.get("bounds", ""))
            if len(b) == 4:
                x1, y1, x2, y2 = map(int, b)
                sh(f"adb shell input tap {(x1+x2)//2} {(y1+y2)//2}")
                time.sleep(wait)
                return True
    misses.append("desc:" + desc)
    return False

def type_text(s):
    sh(f"adb shell input text {s}")
    time.sleep(0.6)

def key(code, wait=1.0):
    sh(f"adb shell input keyevent {code}")
    time.sleep(wait)

def check(step):
    if not alive():
        _, out, _ = sh("adb logcat -d -v brief")
        fatal = [l for l in out.splitlines() if "FATAL" in l or "AndroidRuntime" in l or "at com.anir" in l]
        print(f"\n### CRASH after step: {step}")
        print("\n".join(fatal[-80:]))
        screen(f"crash-{step}")
        with open(f"{OUT}/crash-{step}.txt", "w") as f:
            f.write("\n".join(fatal[-300:]))
        return False
    return True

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
    for d in "1234":
        tap(d)
    tap("دخول", wait=2)

@step("free-amount")
def _():
    tap("مبلغ حر", wait=1.5)
    type_text("12.5")
    tap("حفظ", wait=1.5)

@step("sell-items")
def _():
    tap("قهوة تركي", wait=1.8)
    tap("شاي", wait=1.8)

@step("cart-and-discount")
def _():
    tap("الدفع", wait=2)
    tap("إضافة خصم", wait=1.5)
    type_text("2")
    tap("حفظ", wait=1.8)
    tap("+", required=False, wait=1.2)

@step("cash-pay")
def _():
    tap("متابعة الدفع", wait=2)
    tap("100", wait=1.2)
    tap("تأكيد الدفع النقدي", wait=2.5)

@step("receipt-actions")
def _():
    tap("مشاركة", required=False, wait=2)
    key(4)
    tap("طباعة", required=False, wait=2.5)   # bluetooth path, no printer paired
    if find("إلغاء"):
        tap("إلغاء", wait=1.2)
    tap("فاتورة جديدة", required=False, wait=2)

@step("card-demo")
def _():
    tap("قهوة تركي", wait=1.8)
    tap("الدفع", wait=2)
    tap("متابعة الدفع", wait=2)
    tap("بطاقة (تجريبي)", wait=1.5)
    tap("بدء محاكاة الدفع", wait=6)
    tap("حفظ الفاتورة (تجريبي)", wait=2.5)
    key(4)

@step("scan-camera")
def _():
    sh(f"adb shell pm grant {PKG} android.permission.CAMERA")
    time.sleep(0.5)
    tap_desc("مسح", wait=4)      # scan button
    if find("السماح") or find("Allow"):
        tap("السماح", required=False, wait=3)
        tap("Allow", required=False, wait=3)
    time.sleep(2)
    key(4)                        # leave the scanner
    time.sleep(1.5)

@step("products-crud")
def _():
    tap("المنتجات", wait=2)
    tap("منتج جديد", wait=2)
    tap("اسم المنتج", required=False, wait=0.8)
    type_text("TestItem")
    tap("السعر", required=False, wait=0.8)
    type_text("7.5")
    tap("حفظ", wait=2)
    tap("TestItem", wait=2)      # open it again
    tap("حذف", wait=1.5)
    tap("تأكيد", wait=2)

@step("invoices")
def _():
    tap("الفواتير", wait=2)
    tap("٧ أيام", required=False, wait=1.5)

@step("reports")
def _():
    tap("التقارير", wait=2)
    tap("٣٠ يوم", required=False, wait=1.5)
    tap("تصدير", required=False, wait=2)
    key(4)

@step("settings-rows")
def _():
    tap("المزيد", wait=2)
    tap("اسم المتجر", wait=1.5)
    type_text("Shop")
    tap("حفظ", wait=1.8)
    tap("نسبة الضريبة %", wait=1.5)
    type_text("14")
    tap("حفظ", wait=1.8)
    tap("تغيير رقم الدخول", required=False, wait=1.5)
    tap("إلغاء", required=False, wait=1.2)
    tap("نسخة احتياطية من البيانات", required=False, wait=3)
    key(4)
    time.sleep(1.5)
    tap("استرجاع نسخة احتياطية", required=False, wait=3)
    key(4)
    time.sleep(1.5)

@step("shift")
def _():
    tap("إدارة الوردية", wait=2)
    if find("فتح وردية"):
        tap("فتح وردية", wait=2)
        type_text("500")
        tap("حفظ", wait=2)
    if find("إغلاق الوردية وتقرير Z"):
        tap("إغلاق الوردية وتقرير Z", wait=2)
        type_text("500")
        tap("حفظ", wait=2.5)
        tap("تمام", required=False, wait=2)
    key(4)

@step("refund")
def _():
    tap("بيع", wait=2)
    tap("قهوة تركي", wait=1.8)
    tap("الدفع", wait=2)
    tap("متابعة الدفع", wait=2)
    tap("المبلغ", wait=1.2)
    tap("تأكيد الدفع النقدي", wait=2.5)
    tap("إرجاع الفاتورة كاملة", required=False, wait=2)
    tap("تأكيد", required=False, wait=2.5)
    tap("فاتورة جديدة", required=False, wait=2)

@step("back-navigation")
def _():
    for _i in range(4):
        key(4)

@step("relaunch")
def _():
    sh(f"adb shell am force-stop {PKG}")
    time.sleep(1)
    sh(f"adb shell am start -W -n {ACT}")
    time.sleep(3)
    for d in "1234":
        tap(d)
    tap("دخول", wait=2)
    tap("التقارير", wait=2)

def seed():
    sh(f"adb shell am force-stop {PKG}")
    sh(f"adb shell am start -W -n {ACT}")
    time.sleep(3)
    for d in "1234":
        tap(d)
    tap("دخول", wait=2)
    tap("قهوة تركي", wait=1.8)
    tap("الدفع", wait=2)
    tap("متابعة الدفع", wait=2)
    tap("المبلغ", wait=1.2)
    tap("تأكيد الدفع النقدي", wait=2.5)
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
        if not check(name):
            ok = False
            break
    print("\nALL STEPS COMPLETED WITHOUT A CRASH" if ok else "\nSTOPPED ON A CRASH")
    print("MISSING ELEMENTS:", misses if misses else "none")
    sh(f"adb logcat -d -v brief > {OUT}/logcat.txt")
    sys.exit(0 if ok else 1)

main()
