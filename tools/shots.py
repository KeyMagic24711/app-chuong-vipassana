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

def launch():
    sh(f"am force-stop {PKG}"); time.sleep(0.5)
    sh(f"am start -W -n {PKG}/.ui.MainActivity"); time.sleep(4)
    # lần đầu app có thể mở màn Kiểm tra: quay về Hôm nay
    try:
        find("Hôm nay", timeout=2)
    except RuntimeError:
        pass

def menu(item):
    tap("Mở menu"); time.sleep(0.8); tap(item)

def dump_debug(name):
    try:
        open(os.path.join(OUT, name + ".txt"), "w").write("\n".join(f"{n['t']!r} {n['d']!r} {n['x']},{n['y']}" for n in nodes()))
    except Exception:
        pass

STEPS = []
def step(f): STEPS.append(f); return f

@step
def hom_nay():
    launch(); shot("00-mo-app")
    try:
        find("Mở menu", timeout=3)
        n = find("Hôm nay", timeout=2)
    except RuntimeError:
        pass
    menu("Hôm nay"); shot_scroll("01-hom-nay", 2)

@step
def menu_trai():
    launch(); menu("Hôm nay"); tap("Mở menu"); shot("02-menu")

@step
def tam_tat():
    launch(); menu("Tạm tắt chuông"); shot("03-tam-tat")

@step
def giu_lau_chuong():
    launch(); menu("Hôm nay"); longpress(r"^\d{1,2}:\d{2}$", regex=True); shot("04-giu-lau-chuong")
    tap("Xóa"); shot("05-xoa-chuong-hoi-lai"); tap("Không xóa")

@step
def sua_chuong():
    launch(); menu("Hôm nay"); tap(r"^\d{1,2}:\d{2}$", regex=True); shot_scroll("06-sua-chuong", 4)

@step
def them_chuong():
    launch(); menu("Hôm nay"); tap("Thêm chuông"); shot("07-them-chuong")

@step
def lich_khai_giang():
    launch(); menu("Lịch khai giảng"); shot("08-lich-khai-giang")
    tap("+ Thêm lịch khai giảng"); shot_scroll("09-them-lich", 2)

@step
def chuong_trinh():
    launch(); menu("Chương trình chuông"); shot_scroll("10-chuong-trinh", 2)

@step
def khoa_10_ngay():
    launch(); menu("Chương trình chuông"); tap("10 ngày", contains=True); shot_scroll("11-khoa-10-ngay", 3)
    sh("input swipe 540 600 540 1800 300"); sh("input swipe 540 600 540 1800 300"); time.sleep(1)
    tap("Tùy chọn chương trình"); shot("12-tuy-chon-chuong-trinh"); back()
    longpress("Ngày 1", contains=True); shot("13-tuy-chon-ngay"); back()
    tap("Ngày 1", contains=True); shot_scroll("14-mot-ngay", 2)
    sh("input swipe 540 600 540 1800 300"); time.sleep(1)
    tap("Tùy chọn của ngày"); shot("15-tuy-chon-cua-ngay")

@step
def ngay_thuong():
    launch(); menu("Chương trình chuông"); tap("Ngày thường", contains=True); shot_scroll("16-ngay-thuong", 2)

@step
def tao_chuong_trinh():
    launch(); menu("Chương trình chuông"); tap("Tạo chương trình"); shot_scroll("17-tao-chuong-trinh", 2)

@step
def nhac_chuong():
    launch(); menu("Nhạc chuông"); shot_scroll("18-nhac-chuong", 2)

@step
def lich_su():
    launch(); menu("Lịch sử chuông"); shot("19-lich-su")

@step
def kiem_tra():
    launch(); menu("Kiểm tra độ tin cậy"); shot_scroll("20-kiem-tra", 5)

@step
def cai_dat():
    launch(); menu("Cài đặt"); shot_scroll("21-cai-dat", 6)

@step
def quan_tri():
    launch(); menu("Cài đặt")
    n = scroll_to("Phiên bản", contains=True)
    for _ in range(7):
        sh(f"input tap {n['x']} {n['y']}"); time.sleep(0.25)
    time.sleep(1.5); shot("22-quan-tri")

@step
def chuong_keu():
    launch(); menu("Kiểm tra độ tin cậy")
    scroll_to("Thử chuông sau 2 phút"); tap("Thử chuông sau 2 phút")
    sh("input keyevent 3")  # về màn chính của máy, màn hình vẫn sáng
    for _ in range(30):
        time.sleep(5)
        top = sh("dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'")
        if "RingActivity" in top: break
    time.sleep(3); shot("23-chuong-keu")
    try:
        tap("Dừng", contains=True); time.sleep(1); shot("24-sau-khi-dung")
    except Exception:
        log("không bấm được Dừng")

for f in STEPS:
    try:
        log("==", f.__name__); f()
    except Exception:
        log("LỖI", f.__name__, traceback.format_exc().splitlines()[-1]); dump_debug("loi-" + f.__name__)
        try: shot("loi-" + f.__name__)
        except Exception: pass
