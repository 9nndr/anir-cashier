#!/usr/bin/env python3
"""Drive the installed app on a real Android runtime through adb and report crashes."""
import subprocess, sys, time, re, os, xml.etree.ElementTree as ET

PKG = "com.anir.cashier"
ACT = f"{PKG}/.MainActivity"
OUT = "/tmp/device"
os.makedirs(OUT, exist_ok=True)
log = []

def sh(cmd, timeout=60):
    p = subprocess.run(cmd, shell=True, capture_output=True, text=True, timeout=timeout)
    return p.returncode, p.stdout, p.stderr

def alive():
    rc, out, _ = sh(f"adb shell pidof {PKG}")
    return rc == 0 and out.strip() != ""

def screen(name):
    sh(f"adb exec-out screencap -p > {OUT}/{name}.png")

def dump():
    sh("adb shell uiautomator dump /sdcard/ui.xml")
    rc, out, _ = sh("adb shell cat /sdcard/ui.xml")
    return out

def nodes(xml):
    try:
        root = ET.fromstring(xml)
    except Exception:
        return []
    out = []
    for n in root.iter("node"):
        out.append(n.attrib)
    return out

def find(text, contains=False):
    for n in nodes(dump()):
        t = (n.get("text") or "") + " " + (n.get("content-desc") or "")
        if (text in t) if contains else (t.strip() == text):
            b = re.findall(r"\d+", n.get("bounds", ""))
            if len(b) == 4:
                x1, y1, x2, y2 = map(int, b)
                return ((x1 + x2) // 2, (y1 + y2) // 2)
    return None

def tap_text(text, contains=False, wait=0.8, required=True):
    pos = find(text, contains)
    if pos is None:
        log.append(f"MISSING: {text}")
        if required:
            print(f"!! could not find '{text}'")
        return False
    sh(f"adb shell input tap {pos[0]} {pos[1]}")
    time.sleep(wait)
    return True

def check(step):
    if not alive():
        rc, out, _ = sh("adb logcat -d -v brief")
        fatal = [l for l in out.splitlines() if "FATAL" in l or "AndroidRuntime" in l or "at com.anir" in l]
        print(f"\n### CRASH after step: {step}")
        print("\n".join(fatal[-60:]))
        screen(f"crash-{step}")
        with open(f"{OUT}/crash-{step}.txt", "w") as f:
            f.write("\n".join(fatal[-200:]))
        return False
    return True

def key(code):
    sh(f"adb shell input keyevent {code}")
    time.sleep(0.6)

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
    time.sleep(2.5)

@step("login")
def _():
    for d in "1234":
        tap_text(d)
    tap_text("دخول", wait=1.5)

@step("sell-screen")
def _():
    tap_text("قهوة تركي", wait=1.0)
    tap_text("شاي", wait=1.0)

@step("cart")
def _():
    tap_text("الدفع", wait=1.2)

@step("cash-pay")
def _():
    tap_text("متابعة الدفع", wait=1.2)
    tap_text("100", wait=0.8)
    tap_text("تأكيد الدفع النقدي", wait=2.0)

@step("receipt")
def _():
    tap_text("مشاركة", required=False)
    key(4)  # back

@step("card-demo")
def _():
    tap_text("قهوة تركي", wait=1.0)
    tap_text("الدفع", wait=1.2)
    tap_text("متابعة الدفع", wait=1.2)
    tap_text("بطاقة (تجريبي)", wait=1.0)
    tap_text("بدء محاكاة الدفع", wait=4.5)
    tap_text("حفظ الفاتورة (تجريبي)", wait=2.0)
    key(4)

@step("products")
def _():
    tap_text("المنتجات", wait=1.5)
    tap_text("منتج جديد", wait=1.2)
    tap_text("إلغاء", wait=1.0)

@step("invoices")
def _():
    tap_text("الفواتير", wait=1.5)

@step("reports")
def _():
    tap_text("التقارير", wait=1.5)
    tap_text("٧ أيام", required=False, wait=1.0)
    tap_text("٣٠ يوم", required=False, wait=1.0)

@step("settings")
def _():
    tap_text("المزيد", wait=1.5)

@step("shift")
def _():
    tap_text("إدارة الوردية", wait=1.5)
    if find("فتح وردية"):
        tap_text("فتح وردية", wait=1.2)
        # prompt dialog: type into the focused field
        sh("adb shell input text 500")
        tap_text("حفظ", wait=1.5)
    if find("إغلاق الوردية وتقرير Z"):
        tap_text("إغلاق الوردية وتقرير Z", wait=1.2)
        sh("adb shell input text 500")
        tap_text("حفظ", wait=1.5)
        tap_text("تمام", wait=1.2)

@step("back-navigation")
def _():
    for _i in range(3):
        key(4)

@step("relaunch")
def _():
    sh(f"adb shell am force-stop {PKG}")
    time.sleep(1)
    sh(f"adb shell am start -W -n {ACT}")
    time.sleep(2.5)
    tap_text("1"); tap_text("2"); tap_text("3"); tap_text("4"); tap_text("دخول", wait=1.5)

def main():
    rc, out, _ = sh("adb devices")
    print(out)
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
    if ok:
        print("\nALL STEPS COMPLETED WITHOUT A CRASH")
    print("\nMISSING ELEMENTS:", log if log else "none")
    sh(f"adb logcat -d -v brief > {OUT}/logcat.txt")
    sys.exit(0 if ok else 1)

main()
