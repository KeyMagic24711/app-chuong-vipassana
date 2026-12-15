# Sinh mockup bản 1.2 (M1 đến M11) theo cùng kiểu mockup 60 màn (nhánh mockup-14-12-2026, ban-giao/mockup/gen.py).
# Chạy: python3 gen12.py <đường dẫn tới ban-giao/mockup của nhánh mockup-14-12-2026>
import os, sys, runpy
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'mockup')
g = runpy.run_path(os.path.join(SRC, 'gen.py'))  # lấy lại các hàm vẽ có sẵn (ic, top, homehead, bells, lrow, xr, xg...)
globals().update({k: v for k, v in g.items() if not k.startswith('__')})
S = []
GRP = ['1']
def add(n, title, note, html_, tall=False): S.append((n, title, note, html_, tall, GRP[0]))
def help_icon(): return '<span class="qh">?</span>'
def chkbox(on, title, sub=''):
    b = f'<span class="box">{ic("check",16,"var(--on-primary)",3)}</span>' if on else '<span class="box off"></span>'
    st = '' if on else ' style="border-color:var(--line);background:transparent"'
    return f'<div class="chk{" on" if on else ""}"{st}>{b}<span class="lt"><b>{E(title)}</b>{f"<small>{E(sub)}</small>" if sub else ""}</span></div>'
def swrow(title, sub='', on=True, q=False, cls=''):
    t = f'<span class="tq"><b>{E(title)}</b>{help_icon() if q else ""}</span>'
    s = f'<small>{E(sub)}</small>' if sub else ''
    return f'<div class="lrow {cls}"><span class="lt">{t}{s}</span>{sw(on)}</div>'
def ckrow(title, on=True):
    return f'<div class="lrow tight"><span class="lt"><span class="tq"><b class="n">{E(title)}</b>{help_icon()}</span></span><span class="cbx{" on" if on else ""}">{ic("check",14,"var(--on-primary)",3) if on else ""}</span></div>'

# ---------- M1 Quản trị ----------
ACTS = [("Hôm nay", ["Sửa chuông của hôm nay", "Cập nhật ngày này vào lịch gốc", "Tạm tắt chuông và bật lại"], [0, 1, 0]),
        ("Lịch khóa thiền", ["Xếp lịch, sửa lịch, bắt đầu khóa", "Dừng khóa đang chạy", "Xóa lịch khóa thiền", "Đổi ngày đang ở của khóa"], [1, 1, 1, 1]),
        ("Chương trình chuông", ["Đặt, đổi, bỏ Chế độ mặc định", "Xóa chương trình"], [1, 1]),
        ("Nhạc chuông", ["Thêm, sửa nhạc chuông", "Xóa nhạc chuông"], [0, 1]),
        ("Cài đặt và dữ liệu", ["Âm lượng và loa phát", "Nhập file sao lưu"], [0, 1])]
assert sum(len(a[1]) for a in ACTS) == 13
acts = ''.join(f'<div class="ag"><b>{E(t)}</b>{help_icon()}</div>' + ''.join(ckrow(x, bool(o)) for x, o in zip(items, on)) for t, items, on in ACTS)
pwbox = ('<div class="blk"><div class="blkh">' + ic("key", 18, "var(--gold)", 2) + '<b>Mật khẩu</b></div>'
         '<div class="inp"><span style="font-size:20px;letter-spacing:3px">••••••</span><span class="btn tonal xs eye">Hiện</span></div>'
         '<p class="xs mut">Sửa thẳng trong ô để đổi mật khẩu; nút Lưu hiện ra khi mật khẩu mới có từ 4 ký tự.</p>'
         + swrow("Hỏi mật khẩu", "Tắt: mọi việc dưới đây làm luôn, không hỏi.", True, q=True)
         + '<div class="lrow"><span class="lt"><span class="tq"><b>Việc cần mật khẩu</b>' + help_icon() + '</span><small>9/13 việc đang tích</small></span>' + ic("down", 18, "var(--ink-3)", 2) + '</div>'
         + acts + '<span class="btn ghost sm" style="align-self:flex-start">Về mặc định</span></div>')
home_blk = ('<div class="blk"><div class="blkh">' + ic("home", 18, "var(--gold)", 2) + '<b>Màn hình chính và Ghim</b>' + help_icon() + '</div>'
            + lrow("Dùng app làm màn hình chính", "Đang dùng · bấm nút Home là về Hôm nay", '<span class="btn dout xs">Thôi dùng</span>')
            + lrow("Chọn ứng dụng màn hình chính", "Mở hộp chọn của điện thoại", chev())
            + lrow("Mở Cài đặt điện thoại", "", chev())
            + '<p class="xs mut">Đang dùng làm màn hình chính nên Ghim màn hình tắt. Máy Xiaomi: dùng cử chỉ thì phải tắt "Cử chỉ toàn màn hình" mới dùng được.</p></div>')
other_blk = ('<div class="blk"><div class="blkh">' + ic("gear", 18, "var(--gold)", 2) + '<b>Công tắc</b></div>'
             + swrow("Hiện Tạm tắt chuông ở menu", "", False, q=True)
             + swrow("Hiện Hướng dẫn sử dụng ở menu", "Tắt thì mục này chỉ còn trong Cài đặt", True, q=True)
             + sec("Kênh phát cho tai nghe và loa Bluetooth") + '<div class="seg"><span class="on">Kênh nhạc</span><span>Kênh báo thức</span></div>'
             + sec("Thời gian lặng đánh thức loa Bluetooth") + '<div class="seg"><span>Tắt</span><span>0,5 giây</span><span class="on">1 giây</span><span>2 giây</span></div></div>')
bk_blk = ('<div class="blk"><div class="blkh">' + ic("save", 18, "var(--gold)", 2) + '<b>Sao lưu</b></div>'
          + lrow("Các bản tự sao lưu", "42 bản · 3,8 MB trong Download/VipassanaBell", chev())
          + '<p class="xs mut">Không giới hạn số bản vì chỉ lưu khi dữ liệu thay đổi. Mở để xóa bớt bản cũ khi cần.</p></div>')
guide_link = '<div class="infoc">' + ic("info", 18, "var(--gold)", 2) + '<span>Lối vào: chạm 10 lần dòng Phiên bản ở cuối Cài đặt. Không hỏi mật khẩu.</span><span class="btn tonal xs">Hướng dẫn quản trị</span></div>'
qt = top("Quản trị", 'back') + '<div class="body">' + guide_link + pwbox + home_blk + other_blk + bk_blk + '</div>'
add("M1", "Quản trị", "Thay màn 20. Gom mọi thứ về mật khẩu vào một khối Mật khẩu: ô mật khẩu (sửa thẳng), công tắc Hỏi mật khẩu, danh sách 13 việc cần mật khẩu (bỏ 2 việc Sửa chương trình theo Q6; chương trình nào cần mật khẩu thì bật Bảo vệ bằng mật khẩu ở chính chương trình đó). Thêm khối Màn hình chính và Ghim: thôi dùng làm màn hình chính, mở hộp chọn, mở Cài đặt điện thoại, không có danh sách ứng dụng, không hỏi mật khẩu. Thêm công tắc Hiện Hướng dẫn sử dụng ở menu và dòng tổng dung lượng các bản sao lưu. Vào Quản trị vẫn chỉ bằng 10 lần chạm, không mật khẩu.", qt, tall=2)

# ---------- M2 Cài đặt ----------
cd2 = xpage("Cài đặt", VOLC + xg(xr("shield", "red", "Khắc phục sự cố", '<i class="rdot"></i>2 việc'), xr("hist", "blue", "Lịch sử chuông"), xr("music", "orange", "Nhạc chuông", "32 nhạc"), xr("spk", "purple", "Loa và tai nghe", "Loa ngoài"), label="Chuông")
            + xg(xr("theme", "indigo", "Giao diện", "Theo máy"), xr("globe", "teal", "Ngôn ngữ", "Tiếng Việt"), xr("info", "slate", "Cỡ chữ", "Vừa"), label="Hiển thị")
            + xg(xr("save", "green", "Sao lưu và khôi phục", "Tự động 0h"), xr("pin", "slate", "Ghim màn hình", "Chưa bật"), label="Dữ liệu")
            + xg(xr("info", "blue", "Hướng dẫn sử dụng"), label="Trợ giúp") + '<p class="ver">Vipassana Bell · Phiên bản 1.2</p>')
add("M2", "Cài đặt", "Thay màn 19. Bỏ dòng Đổi mật khẩu quản trị (Q1: đổi mật khẩu chỉ trong Quản trị). Nhóm Dữ liệu và bảo mật đổi tên thành Dữ liệu. Thêm nhóm Trợ giúp có mục Hướng dẫn sử dụng, luôn hiện ở đây dù công tắc ở Quản trị tắt.", cd2, tall=True)

# ---------- M3 Trang hướng dẫn ----------
toc = ['Bắt đầu nhanh', 'Màn Hôm nay', 'Chương trình chuông', 'Chương trình nhiều ngày', 'Lịch khóa thiền', 'Cài đặt mở rộng của chuông', 'Loa và tai nghe', 'Sao lưu và khôi phục', 'Ghim màn hình', 'Khi chuông không kêu']
g1 = top("Hướng dẫn sử dụng", 'back') + '<div class="body"><div class="inp ph">' + ic("search", 18, "var(--ink-3)", 2) + '<span style="flex:1;margin-left:8px">Tìm trong hướng dẫn</span></div>' + \
    ''.join(f'<div class="card lc"><span class="gn">{i+1}</span><span class="lt"><b>{E(t)}</b></span>{chev()}</div>' for i, t in enumerate(toc)) + '</div>'
add("M3", "Hướng dẫn sử dụng: mục lục", "Mới. Mở từ Cài đặt › Hướng dẫn sử dụng, từ menu ☰ (khi công tắc ở Quản trị bật) hoặc từ link trong hộp ?. Mỗi mục một màn. Có ô tìm. Không có mục nào của Quản trị (mật khẩu, việc cần mật khẩu, màn hình chính, các công tắc Quản trị); ô tìm cũng không tìm ra các mục đó (anh chốt 15/12).", g1, tall=True)
toc_qt = ['Cài app làm màn hình chính', 'Thôi dùng app làm màn hình chính', 'Vào Quản trị', 'Mật khẩu và Hỏi mật khẩu', 'Việc cần mật khẩu', 'Màn hình chính hay Ghim màn hình', 'Các công tắc ở menu', 'Kênh phát và loa Bluetooth', 'Các bản tự sao lưu']
g1q = top("Hướng dẫn quản trị", 'back') + '<div class="body"><div class="inp ph">' + ic("search", 18, "var(--ink-3)", 2) + '<span style="flex:1;margin-left:8px">Tìm trong hướng dẫn quản trị</span></div>' + \
    ''.join(f'<div class="card lc"><span class="gn">{i+1}</span><span class="lt"><b>{E(t)}</b></span>{chev()}</div>' for i, t in enumerate(toc_qt)) + '</div>'
add("M3b", "Hướng dẫn quản trị: mục lục", "Mới (anh chốt 15/12). Chỉ mở được từ trong Quản trị: nút Hướng dẫn ở đầu màn Quản trị, và link Xem hướng dẫn đầy đủ trong các hộp ? của Quản trị. Không có ở Cài đặt, menu hay trang Hướng dẫn sử dụng. Cùng kiểu trình bày với M3 (mở đầu, các bước, ví dụ, lưu ý). Ô tìm chỉ tìm trong các mục quản trị.", g1q, tall=True)
g3q = top("Cài app làm màn hình chính", 'back') + '<div class="body guide">' + \
    '<p>Khi app là màn hình chính, bấm nút Home ở đâu cũng về màn Hôm nay, bấm Back không thoát được app. Hợp với máy chỉ dùng để báo chuông ở thiền đường.</p>' + \
    '<h4>Cài làm màn hình chính</h4><ol><li>Vào Quản trị: chạm 10 lần dòng Phiên bản ở cuối Cài đặt.</li><li>Bấm <b>Chọn ứng dụng màn hình chính</b>.</li><li>Hộp chọn của điện thoại hiện ra: chọn <b>Vipassana Bell</b>, rồi chọn <b>Luôn luôn</b>.</li><li>Bấm nút Home để thử: app phải về màn Hôm nay.</li></ol>' + \
    '<div class="shot"><div class="ph2">Ảnh: hộp chọn ứng dụng màn hình chính</div></div>' + \
    '<h4>Thôi dùng, trả lại màn hình chính cũ</h4><ol><li>Vào Quản trị như trên.</li><li>Bấm <b>Thôi dùng</b> ở dòng Dùng app làm màn hình chính.</li><li>Hộp chọn hiện ra: chọn màn hình chính cũ của máy, rồi chọn <b>Luôn luôn</b>.</li><li>Bấm nút Home để thử: phải về màn hình chính cũ.</li></ol>' + \
    '<h4>Không thấy hộp chọn</h4><ol><li>Bấm <b>Mở Cài đặt điện thoại</b> trong Quản trị (hoặc kéo thanh thông báo xuống, bấm hình bánh răng).</li><li>Tìm <b>Ứng dụng mặc định</b>, rồi <b>Ứng dụng màn hình chính</b>.</li><li>Chọn Vipassana Bell để cài, hoặc chọn màn hình chính cũ để thôi dùng.</li></ol>' + \
    '<h4>Lưu ý</h4><ul class="hang"><li>Vào Quản trị không cần mật khẩu, nên lúc nào cũng thôi dùng được.</li><li>Tên mục trong Cài đặt điện thoại khác nhau tùy hãng; gõ "màn hình chính" vào ô tìm của Cài đặt cho nhanh.</li><li>Máy Xiaomi đang dùng cử chỉ thì phải tắt "Cử chỉ toàn màn hình" mới dùng được.</li></ul></div>'
add("M3c", "Hướng dẫn quản trị: Cài app làm màn hình chính", "Mục quan trọng nhất của Hướng dẫn quản trị, đặt đầu mục lục (anh chốt 15/12): cách cài và cách thôi dùng app làm màn hình chính, cả khi không thấy hộp chọn. Chữ chính thức sẽ đưa anh duyệt ở Bước 10.", g3q, tall=True)
g2 = top("Chương trình nhiều ngày", 'back') + '<div class="body guide">' + \
    '<p>Một chương trình có thể có nhiều ngày, mỗi ngày một bộ chuông riêng. Chế độ mặc định chạy lần lượt Ngày 1, Ngày 2… rồi quay lại Ngày 1.</p>' + \
    '<h4>Các bước</h4><ol><li>Mở Chương trình chuông, chọn một chương trình.</li><li>Bấm <b>Thêm ngày</b> ở cuối danh sách.</li><li>Chạm vào ngày mới để thêm chuông.</li><li>Muốn ghi chú cho ngày, bấm ⋮ ở ngày đó, chọn <b>Thêm nhãn</b>.</li></ol>' + \
    '<div class="shot"><div class="ph2">Ảnh: danh sách 3 ngày</div></div>' + \
    '<h4>Ví dụ</h4><p>Chương trình Ngày không có khóa thiền có 3 ngày. Đặt làm Chế độ mặc định hôm Thứ Ba 15/12 thì Thứ Ba là Ngày 1, Thứ Tư là Ngày 2, Thứ Năm là Ngày 3, Thứ Sáu lại là Ngày 1.</p>' + \
    '<h4>Lưu ý</h4><ul class="hang"><li>Hôm nay đang chạy sai ngày thì bấm ⋮ ở ngày đúng, chọn <b>Hôm nay là ngày này</b>.</li><li>Thêm hoặc xóa ngày không làm ngày hôm nay nhảy sang ngày khác.</li><li>Khóa thiền bật Đánh số ngày tự động thì đánh số từ Ngày 0 (ngày khai giảng).</li></ul></div>'
add("M3a", "Hướng dẫn sử dụng: một mục", "Mẫu một mục theo kiểu anh chốt: đoạn mở đầu, các bước đánh số, ảnh minh họa (chỉ tiếng Việt, nén nhỏ, cả bộ tối đa 8 ảnh), ví dụ, lưu ý. Trang hướng dẫn Quản trị dùng cùng màn này.", g2, tall=True)

# ---------- M4 Hộp ? ----------
hp = dialog('<h3>Chương trình chuông</h3><div class="hlp"><p>Chương trình là một bộ giờ chuông, chia theo ngày.</p><ul class="hang"><li><b>Chế độ mặc định:</b> chương trình chạy mỗi ngày khi không có khóa thiền.</li><li><b>Khóa thiền:</b> chỉ chạy khi được xếp vào Lịch khóa thiền.</li><li>Giữ lâu một chương trình để đặt làm mặc định, đổi tên, nhân bản hoặc xóa.</li></ul><p>Muốn tạo mới, bấm Tạo chương trình ở góc dưới.</p></div>'
            '<div class="rowsb"><span class="lnk">Xem hướng dẫn đầy đủ ›</span><b class="accent sm">Đã hiểu</b></div>')
add("M4", "Hộp ? mới", "Thay hộp ? cũ (một khối chữ). Chữ chia đoạn ngắn, gạch đầu dòng thụt lề treo (dòng thứ hai thẳng hàng với chữ, không thẳng hàng với dấu chấm). Cuối hộp có link Xem hướng dẫn đầy đủ mở đúng mục trong trang hướng dẫn (vẫn mở được khi đã ẩn mục ở menu, Q13). Thêm ? ở 3 chỗ: đầu Chương trình chuông (ví dụ trong ảnh), dòng Tự sao lưu mỗi ngày, đầu màn Ghim màn hình.", ct + scrim() + hp)

# ---------- M5 Tạo chương trình ----------
def tao(name, ph, course, numbered, protect, seek):
    return top("Tạo chương trình", 'back') + '<div class="body">' + field("Tên chương trình", name, ph) + \
        swrow("Dùng cho khóa thiền", "Chạy theo Lịch khóa thiền", course, q=True) + \
        swrow("Đánh số ngày tự động", ("Ngày 0, Ngày 1, Ngày 2…" if course else "Ngày 1, Ngày 2, Ngày 3…") + "; tắt để tự đặt tên từng ngày", numbered, q=True) + \
        swrow("Bảo vệ bằng mật khẩu", "Sửa chương trình này phải nhập mật khẩu quản trị", protect, q=True) + \
        swrow("Hiện thanh thời gian khi phát", "Khi chuông kêu, có thanh kéo để tua như nghe nhạc", seek, q=True) + \
        '<span class="btn primary full">Tạo</span></div>'
add("M5", "Tạo chương trình", "Thay màn 15 và 15a. Bỏ 3 loại (thường, Khóa thiền, Thiền chung), thay bằng 4 công tắc cùng kiểu: Dùng cho khóa thiền (giữ riêng, Q5), Đánh số ngày tự động (mặc định bật, Q9), Bảo vệ bằng mật khẩu, Hiện thanh thời gian khi phát. Bỏ khối chữ dài, giải thích nằm trong nút ?. Bật Dùng cho khóa thiền thì Bảo vệ bằng mật khẩu tự bật sẵn, tắt được; Đánh số ngày tự động vẫn tắt được (bật thì đánh số từ Ngày 0). Không có màn riêng cho khóa thiền (anh chốt 15/12).", tao("Ví dụ: Ngày lễ", True, False, True, False, False), tall=True)
tc12 = sheet('<h3>Tùy chọn chương trình</h3><p class="mut sm">Ngày không có khóa thiền</p>' + lrow("Đặt làm Chế độ mặc định", "Chạy lặp mỗi ngày khi không có khóa nào") + lrow("Dùng cho khóa thiền", "Chạy theo Lịch khóa thiền", sw(False)) +
             lrow("Đánh số ngày tự động", "Bỏ thì tự đặt tên từng ngày; tên cũ giữ lại thành nhãn khi bật lại", sw(True)) + lrow("Bảo vệ bằng mật khẩu", "", sw(False)) + lrow("Hiện thanh thời gian khi phát", "", sw(True)) +
             lrow("Đổi tên chương trình") + lrow("Nhân bản chương trình") + '<div class="lrow"><b class="danger">Xóa chương trình</b></div>')
add("M5b", "Tùy chọn chương trình", "Thay màn 12. Ô Khóa thiền, Thiền chung cũ thay bằng các công tắc như màn Tạo. Đổi kiểu đặt tên ngày sau khi tạo được (Q10).", top("Ngày không có khóa thiền", 'back', f'<span class="ib">{ic("more")}</span>') + '<div class="body"></div>' + scrim() + tc12, tall=True)

# ---------- M6 Chương trình nhiều ngày ----------
dl = [("Ngày 1", "7 chuông · 04:30 – 21:00", "", True), ("Ngày 2", "7 chuông · 04:30 – 21:00", "Vipassana", False), ("Ngày 3", "5 chuông · 05:00 – 20:00", "Nghỉ", False)]
def dcard(a, b, lab, today, custom=False):
    name = (lab if custom else a + (f' · {lab}' if lab else ''))
    return f'<div class="card lc"><span class="lt"><b>{E(name)}</b><small>{E(b)}</small></span>{badge("Hôm nay","dark") if today else ""}<span class="ib s">{ic("more",18,"var(--ink-2)")}</span></div>'
pg = lambda custom: top("Ngày không có khóa thiền", 'back', f'<span class="ib">{ic("more")}</span>') + f'<div class="body"><div class="rowsb"><span class="mut sm">3 ngày, chạy vòng · Chế độ mặc định</span>{badge("Mặc định","dark")}</div>' + \
    ''.join(dcard(a, b, (["Sáng sớm", "Vipassana", "Nghỉ"][i] if custom else l), t, custom) for i, (a, b, l, t) in enumerate(dl)) + f'<span class="btn out full">{ic("plus",16,"var(--accent)")} Thêm ngày</span></div>'
m6 = '<div class="popm" style="top:250px;left:120px"><div>Thêm nhãn</div><div>Hôm nay là ngày này</div><div>Chèn ngày trước</div><div>Chèn ngày sau</div><div>Sao chép chuông sang…</div><div>Xóa ngày</div></div>'
add("M6", "Chương trình nhiều ngày", "Mới cho chương trình thường: thêm, xóa, chèn ngày như khóa thiền. Đánh số tự động thì tên là Ngày 1, Ngày 2 kèm nhãn (Ngày 2 · Vipassana). Bấm ⋮ ở một ngày: Thêm nhãn (đã có nhãn thì Đổi nhãn, Xóa nhãn), Hôm nay là ngày này (Q15, chỉ hiện khi chương trình đang là Chế độ mặc định), chèn, sao chép, xóa. Chế độ mặc định quay vòng: ngày đặt làm mặc định là Ngày 1.", pg(False) + m6, tall=True)
m6b = '<div class="popm" style="top:250px;left:120px"><div>Đổi tên ngày</div><div>Hôm nay là ngày này</div><div>Chèn ngày trước</div><div>Chèn ngày sau</div><div>Sao chép chuông sang…</div><div>Xóa ngày</div></div>'
add("M6a", "Chương trình tự đặt tên ngày", "Bỏ tích Đánh số ngày tự động thì mỗi ngày mang tên tự đặt, menu có Đổi tên ngày thay cho các mục nhãn. Chuyển lại sang đánh số thì tên tự đặt thành nhãn.", pg(True) + m6b, tall=True)

# ---------- M7 Hôm nay ----------
def today(t1, t2, mark=''):
    h = homehead(t1, t2, arrows=('·' in t1 or 'Ngày' in t2 and 'Ngày cuối' not in t2))
    return h + '<div class="body">' + (mark) + nextcard() + bells(start=0, n=7) + '</div><div class="fabs"><div class="fab round">' + ic("plus", 22, "var(--on-primary)") + '</div></div>'
add("M7", "Hôm nay: chương trình một ngày", "Thay màn 31. Dòng dưới tên chỉ còn ngày, bỏ chữ Chế độ mặc định (đã làm ở Bước 1). Tên lấy từ chương trình gốc, đổi tên là đổi theo (việc 20).", today("Ngày không có khóa thiền", "Thứ Ba 15/12"))
add("M7a", "Hôm nay: chương trình nhiều ngày", "Chế độ mặc định nhiều ngày (Q12): tên là tên chương trình, dòng dưới thêm ngày thứ mấy và nhãn: Thứ Ba 15/12 · Ngày 2 · Vipassana. Mũi tên ‹ › xem ngày trước, ngày sau.", today("Ngày không có khóa thiền", "Thứ Ba 15/12 · Ngày 2 · Vipassana"))
add("M7b", "Hôm nay: khóa thiền, ngày cuối", "Khóa thiền giữ tên Ngày 3 · Khóa 10 ngày, dòng dưới là ngày thật (Q7). Ngày cuối khóa vẫn hiện Ngày cuối.", today("Ngày 11 · Khóa 10 ngày", "Thứ Sáu 25/12 · Ngày cuối"))

# ---------- M8 Chuông đang kêu, kết hợp ----------
WHL = '<div class="rw"><div class="rw2"><div class="wheel big"></div></div></div>'
def ringk(sub, bar, extra=''):
    return f'<div class="rk">{WHL}<div class="rmid"><div class="rbig">18:00</div><div class="rsub">{sub}</div>{bar}</div><div class="rbot"><div class="rstop"><span></span>DỪNG</div><div class="rout">{ic("vol",14,"var(--ink-2)",2)} Đang phát qua Loa ngoài</div></div></div>'
segbar = ('<div class="rbar"><div class="rtrack"><span class="seg1" style="left:0;width:100%"></span>'
          '<span class="fill" style="width:18.5%"></span><i style="left:18.5%"></i></div><div class="rowsb rtm"><span>13:20</span><span>1:12:00</span></div></div>')
add("M8", "Chuông đang kêu: chuông kết hợp", "Giữ màn 21a, chỉ đổi cách tính thanh thời gian: thời gian hiện là tổng cả bộ, gồm các phần và các khoảng lặng (ví dụ 1:12:00). Người dùng coi cả bộ như 1 file âm thanh: dòng nhỏ là tên chuông, không đổi theo phần, không ghi phần mấy hay khoảng lặng. Kéo hay tua tới đâu thì phát đúng chỗ đó; rơi vào khoảng lặng thì không phát gì nhưng thời gian vẫn chạy, hết khoảng lặng thì phát phần sau. Tua chỉ đổi lần kêu này. Tắt Hiện thanh thời gian thì giữ như màn chuông bản 1.1a, số đếm ngược là thời gian còn lại của cả bộ, gồm khoảng lặng (anh chốt 15/12, bỏ M8a).", ringk("♪ Thiền buổi chiều", segbar))

# ---------- M9 Lịch khóa thiền ----------
run = '<div class="card run"><small class="mut">Đang diễn ra</small><b class="h">Khóa 10 ngày</b><small>10/12/2026 → 21/12/2026 · đang ở Ngày 5</small><div class="prog"><span style="width:45%"></span></div><div class="brow"><span class="btn primary sm">Đổi ngày đang ở</span><span class="btn dout sm">Dừng khóa</span></div></div><div class="after">Sau đó: Chế độ mặc định · Ngày không có khóa thiền</div>'
act = f'<span class="acts">{ic("edit",18,"var(--accent)",2)}{ic("trash",18,"var(--danger)",2)}</span>'
up = sec("Tháng 1/2027") + lrow("Khóa 3 ngày", "08/01 → 11/01 · 4 ngày", act) + lrow("Khóa 10 ngày", "20/01 → 31/01 · 12 ngày", act)
past_c = '<div class="pastl">Khóa đã qua (3) ' + ic("down", 16, "var(--ink-2)", 2) + '</div>'
past_o = '<div class="pastl">Khóa đã qua (3) <span style="transform:rotate(180deg);display:inline-flex">' + ic("down", 16, "var(--ink-2)", 2) + '</span></div>' + \
    ''.join(lrow(a, b, ic("trash", 18, "var(--danger)", 2), 'past') for a, b in [("Khóa 10 ngày", "26/11 → 07/12 · 12 ngày"), ("Khóa 3 ngày", "13/11 → 16/11 · đã dừng sớm"), ("Khóa 10 ngày", "29/10 → 09/11 · 12 ngày")]) + \
    '<p class="xs mut">Khóa đã qua quá 6 tháng tự xóa khỏi lịch.</p>'
lk = lambda tail: top("Lịch khóa thiền", 'menu') + '<div class="body">' + run + up + tail + '</div><div class="fabs">' + fab("Thêm lịch mới") + '</div>'
add("M9", "Lịch khóa thiền", "Thay màn 8. Bỏ 2 thẻ Sắp tới / Đã qua: một danh sách, khóa đang chạy ở đầu. Cuối lịch có dòng nhỏ Khóa đã qua (3) ▾; không có khóa đã qua thì ẩn.", lk(past_c))
add("M9a", "Lịch khóa thiền: mở Khóa đã qua", "Bấm dòng Khóa đã qua thì xổ ra danh sách khóa đã qua trong 6 tháng gần nhất (chữ nhạt hơn), bấm lại thì thu gọn.", lk(past_o))

# ---------- M10 Menu ----------
mi10 = [('bell', 'Hôm nay', True), ('pause', 'Tạm tắt chuông', False), ('cal', 'Lịch khóa thiền', False), ('list', 'Chương trình chuông', False), None, ('gear', 'Cài đặt', False), ('info', 'Hướng dẫn sử dụng', False)]
mi = ''.join('<div class="dv"></div>' if x is None else f'<div class="mi{" on" if x[2] else ""}">{ic(x[0],20,"var(--title)" if x[2] else "var(--ink-2)",2)}<span>{x[1]}</span></div>' for x in mi10)
DSET = dset("Ngôn ngữ", '<span class="on">Tiếng Việt</span><span>English</span>', "Giao diện", '<span class="on">Theo máy</span><span>Sáng</span><span>Tối</span>')
add("M10", "Menu ☰ có Hướng dẫn sử dụng", "Thay màn 2. Khi Quản trị bật Hiện Hướng dẫn sử dụng ở menu thì có mục Hướng dẫn sử dụng dưới Cài đặt. Ngôn ngữ chỉ Tiếng Việt và English (như bản 1.1a).", today("Ngày không có khóa thiền", "Thứ Ba 15/12") + scrim() + f'<div class="drawer"><div class="dh"><div class="wheel"></div><b>Vipassana Bell</b></div>{mi}{DSET}</div>')

# ---------- M11 Chưa lưu thay đổi ----------
m11 = editbell("Sửa chuông", "09:30", "Thiền tự do", False) + scrim() + dialog('<h3>Chưa lưu thay đổi</h3><p class="mut sm">Bạn vừa bấm nút Home. Lưu thay đổi của chuông 09:30 Thiền tự do trước khi về Hôm nay?</p><div class="brow3"><span class="btn ghost">Ở lại</span><span class="btn ghost danger-t">Bỏ</span><span class="btn primary">Lưu</span></div>')
add("M11", "Hộp Chưa lưu thay đổi", "Mới, khi app đang làm màn hình chính: đang sửa dở mà bấm nút Home thì hỏi Lưu / Bỏ / Ở lại. Lưu hoặc Bỏ thì về Hôm nay; Ở lại thì ở nguyên màn đang sửa.", m11)

EXTRA = '''
.qh{display:inline-flex;width:18px;height:18px;border:1.5px solid var(--ink-3);border-radius:50%;font-size:11px;font-weight:700;color:var(--ink-2);align-items:center;justify-content:center;margin-left:6px;flex:none}
.tq{display:flex;align-items:center}.tq b{font-weight:500}.tq b.n{font-weight:400;font-size:14.5px}
.cbx{width:20px;height:20px;border-radius:5px;border:2px solid var(--ink-3);display:flex;align-items:center;justify-content:center;flex:none}.cbx.on{background:var(--primary);border-color:var(--primary)}
.blk{background:var(--surface-2);border-radius:16px;padding:12px 14px;display:flex;flex-direction:column;gap:6px}
.blkh{display:flex;align-items:center;gap:8px;font-size:16px;color:var(--title)}
.ag{display:flex;align-items:center;margin-top:8px;font-size:14px;color:var(--title)}.ag b{font-weight:500}
.eye{margin-left:auto}
.gn{width:28px;height:28px;border-radius:50%;background:var(--chip);color:var(--title);display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600;flex:none}
.guide p,.guide li{font-size:14.5px;line-height:1.55}.guide h4{color:var(--gold);font-size:15px;margin:10px 0 2px}.guide ol{padding-left:22px;margin:4px 0}
ul.hang{list-style:none;padding-left:0;margin:6px 0}ul.hang li{position:relative;padding-left:16px;margin:4px 0;line-height:1.5}ul.hang li:before{content:"•";position:absolute;left:2px;color:var(--gold)}
.shot{border:1px solid var(--line);border-radius:12px;padding:8px;background:var(--surface-2)}.ph2{height:150px;border-radius:8px;background:repeating-linear-gradient(45deg,var(--chip),var(--chip) 8px,var(--surface-2) 8px,var(--surface-2) 16px);display:flex;align-items:center;justify-content:center;color:var(--ink-2);font-size:13px}
.hlp p{font-size:15px;line-height:1.5;margin:6px 0}.hlp li{font-size:15px}
.lnk{color:var(--accent);font-weight:500;font-size:14px;text-decoration:underline}
.pastl{display:flex;align-items:center;justify-content:center;gap:4px;font-size:13.5px;color:var(--ink-2);padding:12px 0 4px}
.lrow.past b{color:var(--ink-2);font-weight:500}
.brow3{display:flex;justify-content:flex-end;gap:4px}.danger-t{color:var(--danger)}
.rk{flex:1;background:var(--surface-2);display:flex;flex-direction:column;align-items:center;justify-content:space-between;padding:40px 28px 30px}
.rw{width:148px;height:148px;border-radius:50%;border:1px solid var(--line-2);display:flex;align-items:center;justify-content:center}.rw2{width:116px;height:116px;border-radius:50%;background:var(--bg);display:flex;align-items:center;justify-content:center}.rw2 .wheel.big{width:76px;height:76px;margin:0}
.rmid{display:flex;flex-direction:column;align-items:center;gap:16px;width:100%}.rbig{font-size:100px;font-weight:300;color:var(--title);line-height:1;letter-spacing:-2px}.rsub{font-size:14px;color:var(--ink-2)}
.rcd{font-size:56px;color:var(--gold);font-variant-numeric:tabular-nums}
.rbar{width:280px}.rtrack{position:relative;height:24px}.rtrack span{position:absolute;top:10px;height:4px;border-radius:2px}.rtrack .seg1{background:var(--line-2)}.rtrack .gap{background:repeating-linear-gradient(90deg,var(--line-2) 0 2px,transparent 2px 5px)}.rtrack .fill{left:0;background:var(--title)}
.rtrack i{position:absolute;top:2px;width:20px;height:20px;border-radius:50%;background:var(--title);margin-left:-10px}.rtm{font-size:14px;color:var(--ink-2);font-variant-numeric:tabular-nums}
.rbot{display:flex;flex-direction:column;align-items:center;gap:22px}.rstop{width:112px;height:112px;border-radius:50%;border:8px solid var(--tab);background:var(--primary);color:var(--on-primary);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px;font:500 15px Roboto,sans-serif;letter-spacing:3px}.rstop span{width:20px;height:20px;border-radius:4px;background:var(--on-primary)}
.rout{display:flex;align-items:center;gap:6px;font-size:12px;color:var(--ink-2)}
'''
GN12 = {'1': ('Mockup bản 1.2 (M1 đến M11)', 'Theo kế hoạch đã duyệt ngày 15/12/2026. Mỗi màn ghi rõ thay màn số mấy trong bộ 60 màn.')}
tiles = ''.join(f'<h2 class="grp" id="g{k}">{v[0]}<small>{v[1]}</small></h2><main class="grid">' + ''.join(tile(*x) for x in S if x[5] == k) + '</main>' for k, v in GN12.items())
nav = ''.join(f'<a href="#m{n}">{n}. {E(t)}</a>' for n, t, no, h, tall, gg in S)
page = f'''<!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Mockup bản 1.2 Vipassana Bell</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Roboto:wght@300;400;500;700&display=swap&subset=vietnamese"><style>{CSS}{EXTRA}.phone.tall2{{height:1700px}}</style></head>
<body><header class="pg"><div><h1>Mockup bản 1.2 Vipassana Bell</h1><p>11 nhóm màn (M1 đến M11) cho bản 1.2, cùng bộ màu và kiểu thẻ với mockup 60 màn. Anh duyệt từng màn; màn nào chưa duyệt thì bước dùng màn đó chưa làm. Bấm Sáng/Tối để xem cả hai giao diện.</p></div>
<div class="tg"><button id="bS" class="on" onclick="setD(0)">Sáng</button><button id="bT" onclick="setD(1)">Tối</button></div></header>
<nav class="toc">{nav}</nav>{tiles}
<script>function setD(d){{document.body.classList.toggle('dark',!!d);bS.classList.toggle('on',!d);bT.classList.toggle('on',!!d)}}</script></body></html>'''
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'index.html')
open(out, 'w').write(page)
print(len(S), len(page))
