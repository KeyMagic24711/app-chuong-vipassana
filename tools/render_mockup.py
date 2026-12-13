"""Vẽ từng màn mockup ra ảnh PNG bằng Chrome không giao diện."""
import json, os, re, subprocess, sys, tempfile
boards = json.load(open("mockup/canvas.json"))["boards"]
os.makedirs("out/mockup", exist_ok=True)
chrome = os.environ.get("CHROME", "google-chrome")
for f in sorted(os.listdir("mockup/src")):
    b = boards.get(f, {"h": 844, "w": 390})
    html = open(os.path.join("mockup/src", f), encoding="utf-8").read()
    html = re.sub(r'<script src="\./support\.js"></script>', "", html)
    tmp = os.path.join(tempfile.gettempdir(), f)
    open(tmp, "w", encoding="utf-8").write(html)
    out = os.path.abspath(os.path.join("out/mockup", f.replace(".dc.html", ".png")))
    subprocess.run([chrome, "--headless=new", "--no-sandbox", "--hide-scrollbars", "--force-device-scale-factor=2",
                    f"--window-size={b['w']},{b['h']}", "--virtual-time-budget=6000", f"--screenshot={out}", "file://" + tmp],
                   capture_output=True, timeout=120)
    print(f, os.path.exists(out))
