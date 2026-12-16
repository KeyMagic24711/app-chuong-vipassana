# Mockup sửa giao diện theo file "yeu-cau-chinh-sua-vipassana-bell.md" anh gửi 16/12/2026 (mục A đến F).
# Chạy: python3 gen-sua-16-12.py <đường dẫn tới ban-giao/mockup của nhánh mockup-14-12-2026>
import os, sys, runpy
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'mockup')
g = runpy.run_path(os.path.join(SRC, 'gen.py'))
globals().update({k: v for k, v in g.items() if not k.startswith('__')})
S = []
def add(n, title, note, html_, tall=False, grp='moi'): S.append((n, title, note, html_, tall, grp))
EYE = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color:var(--ink-3)"><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>'
def topq(title, left='back', right=''):
    l = f'<span class="ib">{ic(left)}</span>'
    return f'<div class="top">{l}<span class="ttl tq2">{E(title)}{qh()}</span><span class="ib home">{ic("home")}</span>{right}</div>'
def qh(): return '<span class="qh">?</span>'
def tq(t, q=True, cls=''): return f'<span class="tq {cls}"><b>{E(t)}</b>{qh() if q else ""}</span>'
def swrow(title, sub='', on=True, q=False, dim=False):
    s = f'<small>{E(sub)}</small>' if sub else ''
    return f'<div class="lrow{" dim" if dim else ""}"><span class="lt">{tq(title, q)}{s}</span>{sw(on)}</div>'
def help_dlg(title, paras, link=True):
    body = ''.join(f'<p>{E(p)}</p>' for p in paras)
    l = '<span class="lnk">Xem hướng dẫn đầy đủ ›</span>' if link else '<span></span>'
    return scrim() + dialog(f'<h3>{E(title)}</h3><div class="hlp">{body}</div><div class="rowsb">{l}<b class="accent sm">Đã hiểu</b></div>')
def radio(on, t, sub=''):
    return f'<div class="opt{" on" if on else ""}"><span class="radio{" on" if on else ""}"></span><span class="lt"><b>{E(t)}</b>{f"<small>{E(sub)}</small>" if sub else ""}</span></div>'

# ---------- A. Cài đặt ----------
cd = xpage("Cài đặt", xg(xr("theme", "indigo", "Giao diện", "Theo máy"), xr("globe", "teal", "Ngôn ngữ", "Tiếng Việt"), xr("info", "slate", "Cỡ chữ", "Vừa"), label="Hiển thị"))
def cochu(sel, cur='Vừa'):
    sizes = [('Nhỏ', 14), ('Vừa', 17), ('Lớn', 20), ('Rất lớn', 23)]
    opts = ''.join(radio(n == sel, n, 'Mặc định' if n == 'Vừa' else '') for n, _ in sizes)
    px = dict(sizes)[sel]
    return dialog(f'<h3>Cỡ chữ</h3>{opts}<p class="xs mut" style="margin-top:8px">Xem trước:</p>'
                  f'<div class="prev" style="font-size:{px}px">04:30&nbsp; Thiền sáng · còn 20 phút</div>'
                  '<div class="brow3"><span class="btn ghost">Hủy</span><span class="btn primary">Áp dụng</span></div>')
add('A1', 'Cỡ chữ: chọn Lớn', 'Chọn cỡ khác thì chỉ dòng Xem trước đổi theo; chữ cả app (phía sau hộp) vẫn cỡ cũ. Bấm Áp dụng mới đổi cả app. Bấm Hủy, bấm ra ngoài hoặc nút Back thì giữ cỡ cũ. Bỏ dòng chữ mờ "Cỡ chữ đổi ngay trên mọi màn…".', cd + scrim() + cochu('Lớn'))

def loa(line, q_open=False, label='Bluetooth', icon='bt'):
    page = xpage("Loa và tai nghe", xg(
        f'<div class="xr"><span class="xi">{ic("hp",19,"currentColor",2)}</span><span class="xt">{tq("Tắt loa ngoài")}</span>{sw(True)}</div>',
        f'<div class="xr"><span class="xi">{ic(icon,19,"currentColor",2)}</span><span class="xt" style="flex:none">{label}</span><span class="xv mqw1" style="flex:0 1 auto;margin-left:auto">{line}</span></div>',
        xr('play', 'orange', 'Phát thử 1 tiếng chuông', right='')))
    if q_open:
        page += help_dlg('Tắt loa ngoài', ['Khi nối tai nghe dây hoặc loa Bluetooth, chuông chỉ phát ra đó.', 'Mất kết nối thì chuông phát lại ra loa điện thoại.'])
    return page
mq = '<span class="mq"><span>UGREEN Clip Portable Speaker</span></span>'
add('A2', 'Loa và tai nghe', 'A2: bỏ đoạn giới thiệu dưới "Tắt loa ngoài", thay bằng dấu ? cạnh tên. A3: dòng trạng thái: chữ "Bluetooth" cố định bên trái, tên thiết bị đang kết nối bên phải, cùng một dòng. Tên dài thì chữ tự chạy ngang để đọc hết (trong mockup chữ chạy thật), tên ngắn thì đứng yên. Cắm tai nghe dây: xem màn A2b.', loa(mq))
add('A2b', 'Loa và tai nghe: cắm tai nghe dây', 'Cắm tai nghe dây (hoặc dây cắm loa) thì dòng này đổi biểu tượng và chữ bên trái thành "Tai nghe dây", bên phải ghi "Đã cắm". Tai nghe dây USB có tên thì bên phải ghi tên đó. Rút dây ra thì quay về dòng Bluetooth.', loa('Đã cắm', label='Tai nghe dây', icon='hp'))
add('A3', 'Loa và tai nghe: chưa kết nối', 'Không có thiết bị nào kết nối thì bên phải ghi "Chưa kết nối".', loa('Chưa kết nối'))
add('A2a', 'Loa và tai nghe: bấm ?', 'Nội dung lấy từ đoạn cũ, rút gọn thành 2 câu.', loa(mq, True))

def kp(del_ask=False):
    rows = ''.join(f'<div class="xr"><span class="xi">{ic("save",19,"currentColor",2)}</span><span class="xt">{d}<small>{s}</small></span>'
                   f'<span class="btn tonal xs">Khôi phục</span><span class="ib s">{ic("trash",18,"var(--danger)",2)}</span></div>'
                   for d, s in [('16/12/2026 00:00', '0,1 MB'), ('15/12/2026 00:00', '0,1 MB'), ('14/12/2026 00:00', '0,1 MB'), ('12/12/2026 00:00', '0,1 MB')])
    p = topq('Khôi phục bản tự sao lưu') + '<div class="body xp">' + xg(rows) + '</div>'
    if del_ask:
        p += scrim() + dialog('<h3>Xóa bản sao lưu?</h3><p class="sm mut">Xóa bản 14/12/2026 00:00 khỏi thư mục sao lưu. Không lấy lại được.</p><div class="brow3"><span class="btn ghost">Hủy</span><span class="btn ghost danger-t">Xóa</span></div>')
    return p
add('A4', 'Sao lưu: Khôi phục bản tự sao lưu', 'Mở từ Cài đặt › Sao lưu và khôi phục. Mỗi bản có nút Khôi phục và nút thùng rác Xóa. Đoạn chữ mờ đầu màn ("App kiểm tra lúc 0h…") chuyển vào dấu ? trên thanh tiêu đề.', kp())
add('A4a', 'Bấm Xóa một bản', 'Hỏi lại trước khi xóa. Xóa xong danh sách tự cập nhật. Xóa cần mật khẩu như Khôi phục (nếu việc "Nhập file sao lưu" đang tích trong Quản trị).', kp(True))

# ---------- B. Bắt đầu khóa thiền ----------
def batdau(open_, q=False):
    head = (top("Bắt đầu khóa thiền", 'back') + '<div class="body">'
            f'<div class="fl"><label>Chương trình chuông</label><div class="inp"><span class="lt"><b>Khóa 10 ngày</b><small>12 ngày, từ Ngày 0 · Khóa thiền</small></span>{ic("down",18,"var(--ink-2)",2)}</div></div>')
    arrow = f'<span style="transform:rotate(180deg);display:inline-flex">{ic("down",18,"var(--accent)",2)}</span>' if open_ else ic("down", 18, "var(--accent)", 2)
    line = f'<div class="foldl"><span>Chọn ngày khác của khóa</span>{arrow}{qh()}</div>'
    chips = ''
    if open_:
        chips = '<div class="chips g4">' + ''.join(f'<span class="chip{" on" if i == 0 else ""}">Ngày {i}</span>' for i in range(12)) + '</div>'
    sel = 3 if open_ else 0
    if open_:
        chips = '<div class="chips g4">' + ''.join(f'<span class="chip{" on" if i == sel else ""}">Ngày {i}</span>' for i in range(12)) + '</div>'
    info = ('<p class="sm">Hôm nay là Ngày 3 của khóa. Ngày bắt đầu khóa (Ngày 0): Chủ Nhật 13/12/2026.</p>' if open_
            else '<p class="sm">Hôm nay là Ngày 0 (ngày bắt đầu khóa): Thứ Tư 16/12/2026.</p>')
    out = head + info + line + chips + '<span class="btn primary full">Bắt đầu khóa</span></div>'
    if q:
        out += help_dlg('Chọn ngày khác của khóa', ['Dùng khi khóa đã bắt đầu từ trước, ví dụ khóa đang ở ngày 3 thì mới cài app.', 'Chọn hôm nay là ngày mấy của khóa. App tính ra ngày bắt đầu khóa và chạy chuông từ ngày đó.'])
    return out
add('B1', 'Bắt đầu khóa thiền', 'Mặc định hôm nay là Ngày 0. Phần chọn ngày thu gọn thành một dòng chữ nhỏ "Chọn ngày khác của khóa ▾", không có khung, có dấu ? bên cạnh.', batdau(False))
add('B1a', 'Bắt đầu khóa thiền: bấm "Chọn ngày khác"', 'Bấm thì xổ ra các ngày để chọn như hiện nay, bấm lại thì thu gọn. Chọn ngày khác thì dòng trên đổi theo, ví dụ "Hôm nay là Ngày 3 của khóa". Cạnh dòng có dấu ? giải thích (màn B1b).', batdau(True))
add('B1b', 'Bắt đầu khóa thiền: bấm ?', 'Giải thích ngắn khi nào cần chọn ngày khác.', batdau(True, True))

# ---------- C. Chương trình chuông ----------
def pcard(n, s, b=''):
    return f'<div class="card lc"><span class="lt"><b>{E(n)}</b><small>{E(s)}</small></span>{badge(b,"dark") if b else ""}{chev()}</div>'
ct = topq('Chương trình chuông', 'menu') + '<div class="body">' + pcard('Ngày không có khóa thiền', '7 chuông · 04:30 – 21:00', 'Mặc định') + pcard('Khóa 10 ngày', '12 ngày · Khóa thiền') + pcard('Khóa 3 ngày', '5 ngày · Khóa thiền') + '</div><div class="fabs">' + fab('Tạo chương trình') + '</div>'
add('C1', 'Chương trình chuông', 'Bỏ mấy dòng chữ mờ dưới tiêu đề ("Mỗi chương trình là một bộ giờ chuông…"). Chỉ giữ dấu ? trên thanh tiêu đề.', ct)

two = f'<div class="two2"><span class="btn primary">{ic("plus",16,"var(--on-primary)")} Thêm chuông</span><span class="btn out">{ic("plus",16,"var(--accent)")} Thêm ngày</span></div>'
p_top = top('Thiền buổi tối', 'back', f'<span class="ib">{ic("more")}</span>') + '<div class="body"><div class="rowsb"><span class="mut sm">1 ngày</span></div>'
add('C2', 'Chương trình mới, chưa có chuông', 'Bỏ câu "Chương trình này chưa chạy. Muốn dùng hằng ngày thì bấm ⋮…". Chỉ còn "Ngày này chưa có chuông nào." và hai nút Thêm chuông, Thêm ngày, xếp dọc, mỗi nút một hàng.', p_top + '<p class="mut" style="margin:18px 0 6px">Ngày này chưa có chuông nào.</p>' + two + '</div>')
BL = [('18:00', 'Tụng kinh', '9 tiếng chuông'), ('18:45', 'Thiền tối', '3 tiếng chuông'), ('20:00', 'Pháp thoại', '1 tiếng chuông')]
add('C2a', 'Chương trình đã có chuông', 'Luôn có cả hai nút ở cuối danh sách. Bấm Thêm chuông là thêm tiếp vào ngày này (chương trình vẫn 1 ngày). Chỉ khi bấm Thêm ngày thì mới thành chương trình nhiều ngày, như hiện nay. Bỏ nút tròn + ở góc dưới vì đã có nút Thêm chuông.', p_top + bells(BL) + two + '</div>')

# ---------- D. Lịch khóa thiền ----------
lk = topq('Lịch khóa thiền', 'menu') + '<div class="body">' + '<div class="card run"><small class="mut">Đang diễn ra</small><b class="h">Khóa 10 ngày</b><small>10/12/2026 → 21/12/2026 · đang ở Ngày 5</small><div class="prog"><span style="width:45%"></span></div></div>' + sec('Tháng 1/2027') + lrow('Khóa 3 ngày', '08/01 → 11/01 · 4 ngày') + '</div>'
add('D1', 'Lịch khóa thiền: bấm ?', 'Thêm dấu ? cạnh tiêu đề. Nội dung chỉ nói màn này dùng làm gì; link mở mục Lịch khóa thiền trong Hướng dẫn sử dụng.', lk + help_dlg('Lịch khóa thiền', ['Xếp lịch các khóa thiền ở đây.', 'Đến ngày đã xếp, app tự chạy chương trình chuông của khóa, không cần bấm Bắt đầu.']))

# ---------- E. Quản trị ----------
def qtri(ask_on):
    info = '<div class="infoc">' + ic("info", 18, "var(--gold)", 2) + '<span>Lối vào: chạm 10 lần dòng Phiên bản ở cuối Cài đặt.</span><span class="btn tonal xs">Hướng dẫn quản trị</span></div>'
    pw = ('<div class="blk"><div class="blkh">' + ic("key", 18, "var(--gold)", 2) + '<b>Mật khẩu</b>' + qh() + '</div>'
          '<div class="inp white"><span style="font-size:20px;letter-spacing:3px">••••••</span><span class="eye2">' + EYE + '</span></div>'
          + swrow("Bật Mật khẩu", on=ask_on, q=True)
          + swrow("Nhớ mật khẩu 10 phút", "Tắt: lần nào cũng hỏi mật khẩu", on=False, q=True, dim=not ask_on)
          + f'<div class="lrow{"" if ask_on else " dim"}"><span class="lt">{tq("Danh sách thao tác cần mật khẩu")}<small>9/13 thao tác đang tích</small></span>{ic("down",18,"var(--ink-3)",2)}</div></div>')
    home = ('<div class="blk"><div class="blkh">' + ic("home", 18, "var(--gold)", 2) + '<b>Màn hình chính</b>' + qh() + '</div>'
            + lrow("Dùng app làm màn hình chính", "Chưa dùng", chev()) + lrow("Chọn ứng dụng màn hình chính", "Mở hộp chọn của điện thoại", chev()) + lrow("Mở Cài đặt điện thoại", "", chev()) + '</div>')
    sw_ = ('<div class="blk">' + swrow("Hiện Tạm tắt chuông ở menu", on=False, q=True) + swrow("Hiện Hướng dẫn sử dụng ở menu", on=True, q=True)
           + sec("Kênh phát cho tai nghe và loa Bluetooth") + '<div class="seg"><span class="on">Kênh nhạc</span><span>Kênh báo thức</span></div>'
           + sec("Thời gian lặng đánh thức loa Bluetooth") + '<div class="seg"><span>Tắt</span><span>0,5 giây</span><span class="on">1 giây</span><span>2 giây</span></div></div>')
    bk = ('<div class="blk"><div class="blkh">' + ic("save", 18, "var(--gold)", 2) + '<b>Sao lưu</b></div>'
          + lrow("Các bản tự sao lưu", "42 bản · 3,8 MB trong Download/VipassanaBell", chev())
          + '<p class="xs mut">Không giới hạn số bản vì chỉ lưu khi dữ liệu thay đổi. Mở để xóa bớt bản cũ khi cần.</p></div>')
    return top("Quản trị", 'back') + '<div class="body">' + info + pw + home + sw_ + bk + '</div>'
add('E1', 'Quản trị: Bật Mật khẩu đang tắt', 'E1: bỏ "Không hỏi mật khẩu" ở dòng Lối vào. E2: ô mật khẩu nền trắng cho nổi trên nền be. E3: Bật Mật khẩu tắt thì "Nhớ mật khẩu 10 phút" và "Danh sách thao tác cần mật khẩu" xám, bấm không được (nút ? vẫn bấm xem được). E4: tiêu đề "Màn hình chính". E5: khối các công tắc không còn tiêu đề "Công tắc". Mọi dòng và cài đặt khác của Quản trị giữ nguyên như bản hiện tại (3 dòng của Màn hình chính, Kênh phát, Thời gian lặng đánh thức loa, Sao lưu).', qtri(False), tall=2)
add('E1a', 'Quản trị: Bật Mật khẩu đang bật', 'Bật thì hai mục kia hiện màu bình thường và dùng được như hiện nay.', qtri(True), tall=2)

# ---------- F. Hướng dẫn ----------
SD = ['Bắt đầu nhanh', 'Màn Hôm nay', 'Chương trình chuông', 'Lịch khóa thiền', 'Cài đặt mở rộng của chuông', 'Loa và tai nghe', 'Sao lưu và khôi phục', 'Ghim màn hình', 'Khi chuông không kêu']
QT = ['Màn hình chính', 'Vào Quản trị và mật khẩu', 'Các công tắc ở menu', 'Kênh phát và loa Bluetooth', 'Các bản tự sao lưu']
def guide(title, toc, open_i=None, body=''):
    s = top(title, 'back') + '<div class="body">' + '<div class="inp ph">' + ic("search", 18, "var(--ink-3)", 2) + '<span style="flex:1;margin-left:8px">Tìm trong hướng dẫn</span></div>'
    for i, t in enumerate(toc):
        o = i == open_i
        arrow = f'<span style="transform:rotate(180deg);display:inline-flex">{ic("down",18,"var(--ink-2)",2)}</span>' if o else ic("down", 18, "var(--ink-2)", 2)
        s += f'<div class="gsec{" on" if o else ""}"><div class="gh"><span class="gn">{i+1}</span><b>{E(t)}</b>{arrow}</div>' + (f'<div class="guide">{body}</div>' if o else '') + '</div>'
    return s + '</div>'
body_ct = ('<p>Chương trình chuông là một bộ giờ chuông, chia theo ngày.</p><h4>Tạo chương trình</h4><ol><li>Mở Chương trình chuông, bấm Tạo chương trình.</li><li>Đặt tên, bấm Tạo.</li><li>Bấm Thêm chuông, chọn giờ và nhạc, bấm Lưu.</li></ol>'
           '<h4>Chương trình nhiều ngày</h4><p>Bấm Thêm ngày. Mỗi ngày có chuông riêng.</p><h4>Khi app không cho làm</h4><p>…</p>')
add('F1', 'Hướng dẫn sử dụng: một trang', 'Một trang cuộn. Đầu trang là danh sách chủ đề (không ghi chữ Mục lục). Bấm một chủ đề thì nội dung xổ ra ngay dưới tên, bấm lại thì thu gọn. Xổ hết thì cả trang thành một tờ dài, cuộn đọc liền. Giữ ô tìm ở đầu trang: gõ chữ thì chỉ còn các chủ đề có chữ đó và tự xổ ra.', guide('Hướng dẫn sử dụng', SD), tall=True)
add('F1a', 'Bấm một chủ đề', 'Nội dung xổ ra tại chỗ và trang tự cuộn để tên chủ đề lên đầu màn. Link "Xem hướng dẫn đầy đủ" trong các hộp ? cũng mở trang này, xổ sẵn đúng chủ đề và cuộn tới đó.', guide('Hướng dẫn sử dụng', SD, 2, body_ct), tall=True)
add('F2', 'Hướng dẫn quản trị: một trang', 'Cùng kiểu F1. Gộp từ 9 mục còn 5: Màn hình chính (gộp Cài app làm màn hình chính, Thôi dùng, Màn hình chính hay Ghim màn hình); Vào Quản trị và mật khẩu (gộp Vào Quản trị, Mật khẩu và Bật Mật khẩu, Việc cần mật khẩu); Các công tắc ở menu; Kênh phát và loa Bluetooth; Các bản tự sao lưu.', guide('Hướng dẫn quản trị', QT), tall=True)

EXTRA = '''
.qh{display:inline-flex;width:18px;height:18px;border:1.5px solid var(--ink-3);border-radius:50%;font-size:11px;font-weight:700;color:var(--ink-2);align-items:center;justify-content:center;margin-left:6px;flex:none}
.tq2{display:flex;align-items:center}.tq2 .qh{margin-left:8px}
.tq{display:flex;align-items:center}.tq b{font-weight:500}
.blk{background:var(--surface-2);border-radius:16px;padding:12px 14px;display:flex;flex-direction:column;gap:6px}
.blkh{display:flex;align-items:center;gap:8px;font-size:16px;color:var(--title)}
.gn{width:28px;height:28px;border-radius:50%;background:var(--chip);color:var(--title);display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600;flex:none}
.guide p,.guide li{font-size:14.5px;line-height:1.55}.guide h4{color:var(--gold);font-size:15px;margin:10px 0 2px}.guide ol{padding-left:22px;margin:4px 0}
.hlp p{font-size:15px;line-height:1.5;margin:6px 0}
.lnk{color:var(--accent);font-weight:500;font-size:14px;text-decoration:underline}
.brow3{display:flex;justify-content:flex-end;gap:4px;margin-top:10px}.danger-t{color:var(--danger)}
.prev{color:var(--title);font-weight:500;background:var(--surface-2);border-radius:10px;padding:10px 12px;margin:4px 0}
.mqw1{overflow:hidden;white-space:nowrap;min-width:0;flex:1}
.mq{display:inline-block;animation:mq 7s linear infinite}
@keyframes mq{0%,15%{transform:translateX(0)}70%,85%{transform:translateX(-38%)}100%{transform:translateX(0)}}
.fold{display:flex;align-items:center;justify-content:space-between;border:1px solid var(--line-2);border-radius:12px;padding:11px 14px;font-size:15px;color:var(--ink);margin:6px 0}
.fold b{color:var(--title)}
.foldl{display:flex;align-items:center;gap:4px;font-size:14px;color:var(--accent);font-weight:500;margin:2px 0 6px}
.two2{display:flex;flex-direction:column;gap:10px;margin-top:10px}.two2 .btn{justify-content:center}
.lrow.dim{opacity:.4}
.inp.white{background:#fff}.eye2{margin-left:auto;display:inline-flex}
.gsec{border-radius:14px;background:var(--surface-2);margin-top:8px}.gsec .gh{display:flex;align-items:center;gap:12px;padding:12px}.gsec .gh b{flex:1;font-weight:500;font-size:15px;color:var(--ink)}
.gsec .guide{padding:0 14px 12px}.gsec.on{background:var(--bg);border:1px solid var(--line)}
'''
GR = {'moi': ('Mới, chờ anh duyệt', 'Theo file yêu cầu anh gửi 16/12. Mỗi màn ghi mục A–F tương ứng.')}
tiles = ''.join(f'<h2 class="grp">{v[0]}<small>{v[1]}</small></h2><main class="grid">' + ''.join(tile(n, t, no, ht, tall, 'N') for n, t, no, ht, tall, gp in S if gp == k) + '</main>' for k, v in GR.items())
page = f'''<!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Mockup sửa giao diện 16/12 - Vipassana Bell 1.2</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Roboto:wght@300;400;500;700&display=swap&subset=vietnamese"><style>{CSS}{EXTRA}.phone.tall2{{height:1500px}}</style></head>
<body><header class="pg"><div><h1>Mockup sửa giao diện (bản 1.2, yêu cầu 16/12/2026)</h1><p>Các mục A đến F trong file yêu cầu anh gửi. Lời hướng dẫn viết lại (F3) em gửi riêng để anh duyệt chữ. Bấm Sáng/Tối để xem cả hai giao diện.</p></div>
<div class="tg"><button id="bS" class="on" onclick="setD(0)">Sáng</button><button id="bT" onclick="setD(1)">Tối</button></div></header>{tiles}
<script>function setD(d){{document.body.classList.toggle('dark',!!d);bS.classList.toggle('on',!d);bT.classList.toggle('on',!!d)}}</script></body></html>'''
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sua-16-12.html')
open(out, 'w').write(page)
print(len(S), len(page))
