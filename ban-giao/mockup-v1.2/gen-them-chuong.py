# Mockup sửa màn Thêm chuông, bản 1.2 (góp ý anh 16/12/2026), cùng kiểu mockup 60 màn.
# Chạy: python3 gen-them-chuong.py <đường dẫn tới ban-giao/mockup của nhánh mockup-14-12-2026>
import os, sys, runpy
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'mockup')
g = runpy.run_path(os.path.join(SRC, 'gen.py'))
globals().update({k: v for k, v in g.items() if not k.startswith('__')})
S = []
def add(n, title, note, html_, tall=False, grp='moi'): S.append((n, title, note, html_, tall, grp))

KEYS = ['1', '2', '3', '4', '5', '6', '7', '8', '9', '⌫', '0', 'Xong']
def keypad(): return '<div class="kpad">' + ''.join(f'<span class="k">{k}</span>' for k in KEYS) + '</div>'
SAVE = '<span class="btn primary sm">Lưu</span>'
def head(title='Thêm chuông'): return top(title, 'back', SAVE)
def timecard(t, sub='Ngày không có khóa thiền', changed=False):
    mark = ' style="outline:2px dashed var(--gold);outline-offset:4px;border-radius:8px"' if changed else ''
    return f'<div class="timec"><small>{sub}</small><div class="bigt"{mark}>{t}</div><span class="btn out sm">{ic("play",14,"var(--accent)")} Phát thử chuông này</span></div>'
def sound(v='1 tiếng chuông · 0:12'): return f'<div class="fl"><label>Nhạc chuông</label><div class="inp"><span>{v}</span>{chev()}</div></div>'
def radio(on, t): return f'<div class="opt{" on" if on else ""}"><span class="radio{" on" if on else ""}"></span><span class="lt"><b>{t}</b></span></div>'
def modes(sel, new=True):
    order = ['1 bài', 'Nhạc chuông đổi theo ngày', 'Kết hợp nhạc chuông'] if new else ['1 bài', 'Kết hợp nhạc chuông', 'Nhạc chuông đổi theo ngày']
    return sec('Kiểu nhạc chuông') + ''.join(radio(m == sel, m) for m in order)
def timebox(t, typing=False, err=False, hi=False):
    st = ' style="border:2px solid var(--gold)"' if typing else ''
    if err: st = ' style="border:2px solid var(--danger);color:var(--danger)"'
    v = f'<span class="sel">{t}</span>' if hi else t
    return f'<div class="inp c"{st}><b>{v}</b>{"<span class=caret2></span>" if typing and not hi else ""}</div>'
def when(mode, t, typing=False, err=False, hi=False, open_=False):
    return f'<div class="two"><div class="inp"><span>{mode} ▾</span></div>{timebox(t, typing, err, hi)}</div>'
def today(lines, end):
    return sec('Hôm nay sẽ phát') + ''.join(f'<p class="sm">{l}</p>' for l in lines) + f'<p class="sm mut">xong đúng {end}</p>'
def extcard(inner): return f'<div class="card"><div class="rowsb"><b>Cài đặt mở rộng</b><span class="mut sm">Thu gọn ▴</span></div>{inner}</div>'
def part(n, kind, song, mode, t, trash=True, **kw):
    tr_ = ic("trash", 17, "var(--danger)", 2) if trash else ''
    return f'<div class="part"><div class="rowsb"><span>{badge("Phần "+str(n))} {badge(kind)}</span>{tr_}</div><div class="inp"><span>{song}</span>{chev()}</div>{when(mode, t, **kw)}</div>'
def hint(t, red=False): return f'<p class="xs" style="color:var({"--danger" if red else "--ink-2"});text-align:center">{t}</p>'
def popm(items, top_, left): return f'<div class="popm" style="top:{top_}px;left:{left}px">' + ''.join(f'<div>{x}</div>' for x in items) + '</div>'

# ---------- Ý 1, 3: kiểu 1 bài ----------
cur1 = head() + '<div class="body">' + timecard('19:20') + sound() + extcard(
    modes('1 bài', new=False) + sec('Giờ phát') +
    '<div class="chips"><span class="chip on">Phát lúc giờ chuông</span><span class="chip">Kết thúc lúc giờ chuông</span></div>' +
    today(['19:20:00 – 19:20:12 1 tiếng chuông'], '19:20:12')) + '</div>'
add('0a', 'Hiện tại: 1 bài', 'Bản thu4. Kiểu 1 bài có hai nút Phát lúc giờ chuông / Kết thúc lúc giờ chuông, khác hẳn phần Kết hợp. Kiểu nhạc chuông xếp: 1 bài, Kết hợp, Đổi theo ngày.', cur1, tall=True, grp='cu')

a = head() + '<div class="body">' + timecard('19:20') + sound() + extcard(
    modes('1 bài') + sec('Giờ phát') + when('Phát lúc', '19:20') +
    today(['19:20:00 – 19:20:12 1 tiếng chuông'], '19:20:12')) + '</div>'
add('A', 'Mới: 1 bài', 'Ý 1: bỏ 2 nút, thay bằng ô chọn Phát lúc ▾ và ô giờ, giống hệt Phần 1 của Kết hợp. Ô giờ chính là giờ chuông (bấm vào gõ được, màn F). Ý 3: Nhạc chuông đổi theo ngày xếp lên trước Kết hợp nhạc chuông.', a, tall=True)

b = head() + '<div class="body">' + timecard('19:20') + sound() + extcard(
    modes('1 bài') + sec('Giờ phát') + when('Kết thúc lúc', '19:20') +
    today(['19:19:48 – 19:20:00 1 tiếng chuông'], '19:20:00')) + '</div>' + popm(['Phát lúc giờ chuông', 'Kết thúc lúc giờ chuông'], 640, 40)
add('B', 'Mới: bấm ô "Phát lúc ▾"', 'Hai lựa chọn như Phần 1 của Kết hợp. Chọn Kết thúc lúc thì chuông kêu sớm hơn để xong đúng 19:20.', b.replace('<div class="popm"', '<div class="popm nored"'), tall=True)

# ---------- Ý 2: giờ các phần sau ----------
combo_parts = lambda p2: sec('Các phần, phát theo thứ tự') + part(1, 'Một bài', '1 tiếng chuông · 0:12', 'Phát lúc', '19:20', trash=False) + p2
dial = '<div class="dlg"><h3>Phần 2 phát lúc</h3><div class="clock"><div class="clk">19 : 30</div><div class="face"></div></div><div class="brow3"><span class="btn ghost">Hủy</span><span class="btn ghost">Chọn</span></div></div>'
cur2 = head() + '<div class="body">' + timecard('19:20') + extcard(modes('Kết hợp nhạc chuông', new=False) + combo_parts(part(2, 'Một bài', '9 tiếng chuông · 1:30', 'Phát lúc…', '19:30'))) + '</div>' + scrim() + dial
add('0b', 'Hiện tại: giờ của Phần 2', 'Bản thu4. Bấm ô giờ của Phần 2 (kể cả phần mới thêm) thì mở mặt đồng hồ, không gõ số được.', cur2, tall=True, grp='cu')

c = head() + '<div class="body">' + timecard('19:20') + extcard(modes('Kết hợp nhạc chuông') + combo_parts(
    part(2, 'Một bài', '9 tiếng chuông · 1:30', 'Phát lúc…', '19:30', typing=True, hi=True) + hint('Gõ giờ rồi bấm Xong'))) + '</div>' + keypad()
add('C', 'Mới: bấm ô giờ Phần 2', 'Ý 2: không còn mặt đồng hồ. Ô giờ thành ô gõ, bàn phím số hiện ra, cả giờ được bôi sẵn nên gõ là thay luôn (vd gõ 1945 hoặc 945), bấm Xong là xong. Cách gõ giống ô giờ to phía trên. Chọn "Phát lúc…" hoặc "Kết thúc lúc…" trong ô ▾ thì ô giờ tự mở để gõ.', c, tall=True)

d = head() + '<div class="body">' + timecard('19:20') + extcard(modes('Kết hợp nhạc chuông') + combo_parts(
    part(2, 'Một bài', '9 tiếng chuông · 1:30', 'Phát lúc…', '25:70', typing=True, err=True) +
    hint('Gõ giờ dạng 1930 hoặc 930 (09:30), giờ 00–23, phút 00–59.', red=True))) + '</div>' + keypad()
add('D', 'Mới: gõ sai giờ', 'Gõ giờ không có thật thì báo đỏ ngay dưới ô. Bấm Xong khi còn sai thì giữ giờ cũ (19:30), như ô giờ to hiện nay.', d, tall=True)

# ---------- Ý 4: ô giờ nhỏ đi theo giờ to ----------
f = head('Sửa chuông') + '<div class="body">' + timecard('19:05', 'Ngày không có khóa thiền · chuông 19:20', changed=True) + extcard(
    modes('1 bài') + sec('Giờ phát') + when('Phát lúc', '19:05', typing=True) + hint('Gõ giờ rồi bấm Xong')) + '</div>' + keypad()
add('F', 'Mới: 1 bài, gõ giờ ở ô dưới', 'Ý 4: bấm ô giờ nhỏ (đang 19:20), gõ 1905: giờ to phía trên đổi luôn thành 19:05 (khung vàng chỉ để anh dễ thấy), không cần lên trên sửa. Sửa giờ to phía trên thì ô nhỏ cũng đổi theo. Gõ sai thì báo đỏ và giữ giờ cũ như màn D.', f, tall=True)

gg = head('Sửa chuông') + '<div class="body">' + timecard('18:45', 'Ngày không có khóa thiền · chuông 18:50', changed=True) + extcard(
    modes('Nhạc chuông đổi theo ngày') +
    f'<div class="part"><div class="rowsb"><span>{badge("Danh sách nhạc")} {badge("Một bài")}</span></div><div class="inp"><span>Đổi theo ngày: 3 tiếng chuông</span>{chev()}</div>{when("Phát lúc", "18:45", typing=True)}</div>' +
    hint('Gõ giờ rồi bấm Xong')) + '</div>' + keypad()
add('G', 'Mới: Đổi theo ngày, gõ giờ ở ô dưới', 'Ý 4 (màn anh chụp): ô 18:50 nay bấm vào gõ được. Gõ 1845 thì giờ to phía trên thành 18:45. Phần 1 của Kết hợp nhạc chuông cũng làm giống vậy.', gg, tall=True)

# ---------- Ý 5: tên nhạc dài ----------
longname = 'Minimal-Short-Instr_Tiếng Việt_English_Group Sitting_GroupSitting_VIA_1985'
h = top('Nhạc chuông', 'back') + '<div class="body"></div>' + scrim() + (
    '<div class="dlg"><h3>Thêm nhạc chuông</h3>'
    f'<p class="sm" style="word-break:break-all">{longname}.mp3</p><p class="sm mut">1:05:01 · 60 MB</p>'
    '<div class="fl"><label>Tên hiển thị</label><div class="inp" style="border:2px solid var(--gold);overflow:hidden;white-space:nowrap">'
    f'<span class="sel" style="overflow:hidden;text-overflow:clip">{longname}</span></div></div>'
    '<p class="xs mut">App chép file vào bộ nhớ riêng, xóa file gốc chuông vẫn kêu.</p>'
    '<div class="brow3"><span class="btn ghost">Hủy</span><span class="btn ghost">Lưu</span></div></div>')
add('H', 'Sửa lỗi: tên nhạc dài', 'Ý 5: ô Tên hiển thị vẫn một dòng. Chạm lần đầu: cả tên được bôi đen, gõ là thay luôn. Muốn sửa một chỗ thì chạm thêm rồi kéo con trỏ; ô tự cuộn tới cuối tên, không phải xóa bớt mới thấy phần bị che. Không có nút xóa. Ô Sửa nhạc chuông cũng vậy.', h)

# ---------- Ý 6: tên loa Bluetooth dài ----------
mq = '<span class="mq"><span>Bluetooth: UGREEN Clip Portable Speaker</span></span>'
iscr = xpage('Loa và tai nghe',
    xg(xr('hp', 'purple', 'Tắt loa ngoài', right=sw(True), sub='Khi nối tai nghe dây hoặc Bluetooth thì chuông chỉ phát ra tai nghe hoặc loa Bluetooth…'),
       '<div class="xr"><span class="xi">' + ic('bt', 19, 'currentColor', 2) + '</span><span class="xt">Đang nối<small class="mqw">' + mq + '</small></span></div>') +
    xg(xr('play', 'orange', 'Phát thử 1 tiếng chuông', right='')))
add('I', 'Sửa lỗi: tên loa Bluetooth dài', 'Ý 6 (màn anh chụp): tên loa không bị cắt "Bluetooth: UGREEN Clip…" nữa. Mở màn khoảng 1 giây thì tên tự chạy sang trái cho thấy hết, rồi lặp lại (trong mockup này chữ chạy thật). Tên ngắn vừa ô thì đứng yên. Dòng Loa và tai nghe trong Cài đặt cũng vậy.', iscr)

# ---------- E: Tạm tắt chuông (đã làm) ----------
e = top('Hôm nay', 'menu') + '<div class="body"></div>' + scrim() + (
    '<div class="dlg" style="top:34%"><h3>Tạm tắt đến</h3><div style="display:flex;justify-content:center">'
    '<div class="bigt" style="border-bottom:3px solid var(--gold)"><span class="sel">14:00</span></div></div>' +
    hint('Gõ giờ rồi bấm Chọn') + '<div class="brow3"><span class="btn ghost">Hủy</span><span class="btn ghost">Chọn</span></div></div>') + keypad().replace('class="kpad"', 'class="kpad top"')
add('E', 'Tạm tắt chuông › Chọn giờ… (đã làm)', 'Anh đã chọn "Đổi sang gõ số" ngày 16/12; đã làm ở Lần 30 đến 33, có trong bản thử tới. Đặt ở đây để anh xem cả app thống nhất.', e, grp='xong')

EXTRA = '''
.sel{background:rgba(201,165,92,.45);border-radius:3px;padding:0 1px}
.caret2{display:inline-block;width:2px;height:20px;background:var(--gold);margin-left:2px}
.chips{display:flex;gap:8px;flex-wrap:wrap}.chip{border:1px solid var(--line-2);border-radius:8px;padding:7px 10px;font-size:13.5px}.chip.on{background:var(--primary);color:var(--on-primary);border-color:var(--primary);font-weight:500}
.brow3{display:flex;justify-content:flex-end;gap:4px}
.kpad.top{z-index:7}
.popm.nored div:last-child{color:inherit}
.clock{display:flex;flex-direction:column;align-items:center;gap:12px}.clk{font-size:44px;color:var(--title);background:var(--surface-2);border-radius:12px;padding:4px 16px}
.face{width:220px;height:220px;border-radius:50%;background:var(--surface-2);position:relative}.face:after{content:"";position:absolute;left:50%;top:50%;width:80px;height:2px;background:var(--primary);transform-origin:0 0;transform:rotate(-60deg)}
.mqw{display:block;overflow:hidden;white-space:nowrap;max-width:250px}
.mq{display:inline-block;animation:mq 7s linear infinite}
@keyframes mq{0%,15%{transform:translateX(0)}70%,85%{transform:translateX(-35%)}100%{transform:translateX(0)}}
'''
GR = {'cu': ('Bản hiện tại (thu4)', 'Để so sánh.'), 'moi': ('Mới, chờ anh duyệt', 'Ý 1 đến 6 anh góp ngày 16/12. Khung vàng chỉ để anh dễ thấy, app không có.'), 'xong': ('Đã làm', 'Màn E anh đã chọn.')}
tiles = ''.join(f'<h2 class="grp">{v[0]}<small>{v[1]}</small></h2><main class="grid">' + ''.join(tile(n, t, no, ht, tall, 'N') for n, t, no, ht, tall, gp in S if gp == k) + '</main>' for k, v in GR.items())
page = f'''<!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Mockup sửa màn Thêm chuông - Vipassana Bell 1.2</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Roboto:wght@300;400;500;700&display=swap&subset=vietnamese"><style>{CSS}{EXTRA}</style></head>
<body><header class="pg"><div><h1>Mockup sửa màn Thêm chuông (bản 1.2)</h1><p>Theo 6 ý anh góp ngày 16/12/2026 sau khi cài thu4. Anh duyệt thì em mới làm mã. Bấm Sáng/Tối để xem cả hai giao diện.</p></div>
<div class="tg"><button id="bS" class="on" onclick="setD(0)">Sáng</button><button id="bT" onclick="setD(1)">Tối</button></div></header>{tiles}
<script>function setD(d){{document.body.classList.toggle('dark',!!d);bS.classList.toggle('on',!d);bT.classList.toggle('on',!!d)}}</script></body></html>'''
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'them-chuong.html')
open(out, 'w').write(page)
print(len(S), len(page))
