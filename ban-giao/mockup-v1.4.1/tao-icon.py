import sys, os, numpy as np
from PIL import Image, ImageFilter, ImageDraw
SRC, OUT = sys.argv[1], sys.argv[2]
im = Image.open(SRC).convert("RGB")
TILES = {"chuong": (148, 146), "remote": (731, 146)}
T, INSET = 464, 22
DENS = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
for name, (x0, y0) in TILES.items():
    c = im.crop((x0 + INSET, y0 + INSET, x0 + T - INSET, y0 + T - INSET))  # 420 x 420
    n = c.size[0]
    # Góc khung kính bo tròn: thay bằng bản làm mờ của chính hình (máy nào cắt icon vuông cũng không lộ viền).
    blur = c.filter(ImageFilter.GaussianBlur(28))
    m = Image.new("L", (n, n), 0); ImageDraw.Draw(m).rounded_rectangle((6, 6, n - 7, n - 7), radius=70, fill=255)
    c = Image.composite(c, blur, m.filter(ImageFilter.GaussianBlur(6)))
    # Lớp 108dp: vùng giữa 72dp là hình, phần ngoài (chỉ lộ khi icon rung, thu phóng) kéo dài màu mép.
    a = np.asarray(c); pad = n // 4
    full = Image.fromarray(np.pad(a, ((pad, pad), (pad, pad), (0, 0)), mode="edge"))
    full = full.resize((n + 2 * pad,) * 2)
    # Lớp đơn sắc (icon theo chủ đề Android 13+): độ đậm theo màu vàng.
    f = np.asarray(full).astype(float) / 255
    sat = f.max(2) - f.min(2)
    alpha = np.clip((sat - 0.10) / 0.25, 0, 1)
    mono = np.zeros(f.shape[:2] + (4,), np.uint8); mono[..., 3] = (alpha * 255).astype(np.uint8)
    mono = Image.fromarray(mono, "RGBA")
    for d, px in DENS.items():
        dd = f"{OUT}/{name}/mipmap-{d}"; os.makedirs(dd, exist_ok=True)
        full.resize((px, px), Image.LANCZOS).save(f"{dd}/ic_launcher_art.png", optimize=True)
        mono.resize((px, px), Image.LANCZOS).save(f"{dd}/ic_launcher_mono.png", optimize=True)
    full.save(f"{OUT}/{name}-full.png")
