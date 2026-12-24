"""Tạo icon từ mẫu nền tối: tách phần hình vàng (màu ấm) ra khỏi nền xanh đen, đặt lên nền xanh đen mới làm sạch."""
import sys, os, numpy as np
from PIL import Image, ImageFilter
SRC, OUT = sys.argv[1], sys.argv[2]
im = np.asarray(Image.open(SRC).convert("RGB")).astype(float)
TILES = {"chuong": (147, 145), "remote": (730, 145)}
T, INSET = 464, 12
# Tỉ lệ hình so với vùng hiện của icon, và dời dọc (âm = dời lên), theo từng app.
FIT = {"chuong": (0.84, 0.0), "remote": (0.80, -0.025)}
DENS = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
N = 1296  # lớp 108dp vẽ ở cỡ lớn rồi thu nhỏ; vùng hiện (72dp) = N*2/3

def background(n):
    y, x = np.mgrid[0:n, 0:n] / n
    d = np.clip(np.hypot(x - 0.3, y - 0.25) / 1.0, 0, 1)[..., None]
    light, dark = np.array([44, 54, 70.]), np.array([12, 18, 27.])
    return light * (1 - d) + dark * d

for name, (x0, y0) in TILES.items():
    t = im[y0 + INSET:y0 + T - INSET, x0 + INSET:x0 + T - INSET]
    warm = t[..., 0] - t[..., 2]
    alpha = np.clip((warm + 2) / 40, 0, 1)
    # Bỏ vệt sáng viền khung ở 4 góc: chỉ giữ hình trong hình tròn lớn giữa khung.
    h = t.shape[0]; yy, xx = np.mgrid[0:h, 0:h]
    alpha *= np.clip((h * 0.62 - np.hypot(xx - h / 2, yy - h / 2)) / 12, 0, 1)
    rgba = Image.fromarray(np.dstack([t, alpha * 255]).astype(np.uint8), "RGBA")
    fit, dy = FIT[name]
    side = int(N * 2 / 3 * fit)
    art = rgba.resize((side, side), Image.LANCZOS)
    bg = Image.fromarray(background(N).astype(np.uint8), "RGB").convert("RGBA")
    off = (N - side) // 2
    bg.alpha_composite(art, (off, off + int(N * 2 / 3 * dy)))
    full = bg.convert("RGB")
    # Đơn sắc (icon theo chủ đề): chính độ "vàng" của hình.
    mono = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    # Giữ nét khắc: phần vàng tối (rãnh, viền) nhạt đi để icon một màu không thành khối đặc.
    lum = t.mean(2)
    ma = Image.fromarray((alpha * np.clip((lum - 120) / 60, 0.15, 1) * 255).astype(np.uint8)).resize((side, side), Image.LANCZOS)
    black = Image.new("RGBA", (side, side), (0, 0, 0, 255)); black.putalpha(ma)
    mono.alpha_composite(black, (off, off + int(N * 2 / 3 * dy)))
    for d, px in DENS.items():
        dd = f"{OUT}/{name}/mipmap-{d}"; os.makedirs(dd, exist_ok=True)
        full.resize((px, px), Image.LANCZOS).save(f"{dd}/ic_launcher_art.png", optimize=True)
        mono.resize((px, px), Image.LANCZOS).save(f"{dd}/ic_launcher_mono.png", optimize=True)
