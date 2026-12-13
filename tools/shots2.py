"""Chụp màn hình app trên máy Android ảo. Mỗi bước độc lập: lỗi một bước thì ghi lại rồi làm bước sau."""
import os, re, subprocess, sys, time, traceback, xml.etree.ElementTree as ET

PKG = "vn.chuongthien.app"
MODE = sys.argv[1] if len(sys.argv) > 1 else "sang"
OUT = os.path.join("out", "app", MODE)
os.makedirs(OUT, exist_ok=True)
LOG = open(os.path.join(OUT, "_log.txt"), "a")

def log(*a):
    s = " ".join(str(x) for x in a); print(s, flush=True); LOG.write(s + "\n"); LOG.flush()

def run(*a, binary=False):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=120)
    return r.stdout if binary else r.stdout.decode("utf-8", "replace")

def sh(cmd): return run("shell", cmd)

def nodes():
    for _ in range(4):
        sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml >/dev/null 2>&1")
        x = run("exec-out", "cat", "/sdcard/u.xml", binary=True)
        if x.strip().startswith(b"<?xml"):
            break
        time.sleep(1)
    else:
        return []
    out = []
    for n in ET.fromstring(x).iter("node"):
        b = re.findall(r"\d+", n.get("bounds", ""))
        if len(b) != 4: continue
        x1, y1, x2, y2 = map(int, b)
        out.append(dict(t=n.get("text", ""), d=n.get("content-desc", ""), x=(x1 + x2) // 2, y=(y1 + y2) // 2, y1=y1, y2=y2))
    return out

def find(label, contains=False, regex=False, timeout=8):
    end = time.time() + timeout
    while True:
        for n in nodes():
            for v in (n["t"], n["d"]):
                if not v: continue
                if (regex and re.search(label, v)) or (contains and label in v) or v == label:
                    return n
        if time.time() > end:
            raise RuntimeError("không thấy: " + label)
        time.sleep(1)

def tap(label, **k):
    n = find(label, **k); sh(f"input tap {n['x']} {n['y']}"); time.sleep(1.5); return n

def longpress(label, **k):
    n = find(label, **k); sh(f"input swipe {n['x']} {n['y']} {n['x']} {n['y']} 900"); time.sleep(1.5)

def scroll_to(label, **k):
    for _ in range(8):
        try:
            return find(label, timeout=1, **k)
        except RuntimeError:
            sh("input swipe 540 1700 540 900 400"); time.sleep(1)
    raise RuntimeError("cuộn không thấy: " + label)

def shot(name):
    time.sleep(1.2)
    png = run("exec-out", "screencap", "-p", binary=True)
    open(os.path.join(OUT, name + ".png"), "wb").write(png)
    log("chụp", name, len(png))
    return png

def shot_scroll(name, pages=4):
    last = None
    for i in range(1, pages + 1):
        png = shot(f"{name}-{i}")
        if last is not None and png == last:
            os.remove(os.path.join(OUT, f"{name}-{i}.png")); break
        last = png
        sh("input swipe 540 1800 540 700 600"); time.sleep(1.2)

def back(): sh("input keyevent 4"); time.sleep(1.2)

def clear_anr():
    # máy ảo hay hiện "... isn't responding" của màn hình chính: bấm Wait cho tắt
    for _ in range(3):
        hit = [n for n in nodes() if n["t"] in ("Wait", "Close app")]
        w = [n for n in hit if n["t"] == "Wait"]
        if not hit: return
        n = w[0] if w else hit[0]; sh(f"input tap {n['x']} {n['y']}"); time.sleep(1.5)

def launch():
    clear_anr()
    sh(f"am force-stop {PKG}"); time.sleep(0.5)
    sh(f"am start -W -n {PKG}/.ui.MainActivity"); time.sleep(4)
    # lần đầu app có thể mở màn Kiểm tra: quay về Hôm nay
    try:
        find("Hôm nay", timeout=2)
    except RuntimeError:
        pass

def menu(item):
    clear_anr()
    tap("Mở menu"); time.sleep(0.8); tap(item)

def dump_debug(name):
    try:
        open(os.path.join(OUT, name + ".txt"), "w").write("\n".join(f"{n['t']!r} {n['d']!r} {n['x']},{n['y']}" for n in nodes()))
    except Exception:
        pass


STEPS = []
def step(f): STEPS.append(f); return f
DONE_FLAG = os.path.join("out", "app", ".da-them-khoa")

def tap_fab():
    # nút nổi góc dưới phải (chữ trong nút không hiện trong bản đọc màn hình)
    sh("input tap 804 2221"); time.sleep(1.5)

@step
def tao_chuong_trinh():
    launch(); menu("Chương trình chuông")
    try: tap("Tạo chương trình", timeout=2)
    except RuntimeError: tap_fab()
    shot_scroll("17-tao-chuong-trinh", 2)

@step
def sua_chuong_2():
    if MODE != "toi": return
    launch(); menu("Hôm nay"); tap(r"^\d{1,2}:\d{2}$", regex=True); shot_scroll("06-sua-chuong", 4)

@step
def them_khoa():
    launch(); menu("Lịch khai giảng")
    if os.path.exists(DONE_FLAG): return
    try: tap("+ Thêm lịch khai giảng", timeout=2)
    except RuntimeError: tap_fab()
    shot_scroll("09-them-lich-co-khoa", 2)
    sh("input swipe 540 600 540 1800 300"); time.sleep(1)
    try:
        tap("ngày · Khóa thiền", contains=True); shot("27-chon-chuong-trinh-khoa"); back()
    except Exception as e: log("không mở được hộp chọn chương trình", e)
    try:
        tap(r"(Thứ|Chủ nhật).*\d{4}", regex=True); shot("28-chon-ngay-khai-giang"); back()
    except Exception as e: log("không mở được lịch chọn ngày", e)
    sh("input swipe 540 600 540 1800 300"); time.sleep(1)
    scroll_to("Lưu"); tap("Lưu"); time.sleep(2)
    open(DONE_FLAG, "w").write("1")
    shot("08b-lich-khai-giang-sap-toi")
    try:
        tap("10 ngày", contains=True); shot_scroll("29-sua-lich-khai-giang", 2); back()
    except Exception as e: log("không mở được Sửa lịch khai giảng", e)
    menu("Hôm nay"); shot_scroll("01b-hom-nay-truoc-khai-giang", 2)

@step
def sang_ngay_2():
    # đẩy đồng hồ máy ảo lên 3 ngày để khóa đang ở Ngày 2 (chỉ làm một lần)
    flag = os.path.join("out", "app", ".da-doi-ngay")
    if os.path.exists(flag): return
    sh("settings put global auto_time 0")
    now = int(sh("date +%s").strip())
    sh(f"date @{now + 3 * 86400}")
    sh("am broadcast -a android.intent.action.TIME_SET")
    open(flag, "w").write("1"); time.sleep(3)
    log("giờ máy ảo:", sh("date").strip())

@step
def khoa_dang_chay():
    launch(); menu("Hôm nay"); shot_scroll("01c-hom-nay-khoa-dang-chay", 3)
    menu("Lịch khai giảng"); shot("08c-lich-khai-giang-dang-dien-ra")
    tap("Đổi ngày đang ở"); shot("25-doi-ngay-dang-o"); back()
    sh("cmd statusbar expand-notifications"); time.sleep(2); shot("32b-thong-bao-khoa-dang-chay"); sh("cmd statusbar collapse"); time.sleep(1)
    launch(); menu("Lịch khai giảng")
    tap("Dừng khóa"); shot("26-dung-khoa"); back()

@step
def mat_khau_va_doi_ten():
    launch(); menu("Chương trình chuông"); tap("10 ngày", contains=True)
    tap("Tùy chọn chương trình"); tap("Đổi tên chương trình"); shot("30-hoi-mat-khau"); back(); back()

@step
def cai_dat_mo_rong():
    launch(); menu("Hôm nay"); tap(r"^\d{1,2}:\d{2}$", regex=True)
    scroll_to("Cài đặt mở rộng"); tap("Cài đặt mở rộng"); time.sleep(1)
    shot_scroll("31-cai-dat-mo-rong", 4)

@step
def thong_bao():
    sh("cmd statusbar expand-notifications"); time.sleep(2); shot("32-thong-bao")
    sh("cmd statusbar collapse"); time.sleep(1)

@step
def chuong_keu_va_lich_su():
    launch(); menu("Kiểm tra độ tin cậy")
    scroll_to("Thử chuông sau 2 phút"); tap("Thử chuông sau 2 phút")
    sh("input keyevent 3")
    for _ in range(36):
        time.sleep(5)
        top = sh("dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'")
        if "RingActivity" in top: break
    time.sleep(2)
    try: tap("Dừng", contains=True); time.sleep(1)
    except Exception: log("không bấm được Dừng")
    launch(); menu("Lịch sử chuông"); shot("19b-lich-su-co-chuong")

for f in STEPS:
    try:
        log("==", f.__name__); f()
    except Exception:
        log("LỖI", f.__name__, traceback.format_exc().splitlines()[-1]); dump_debug("loi-" + f.__name__)
        try: shot("loi-" + f.__name__)
        except Exception: pass
