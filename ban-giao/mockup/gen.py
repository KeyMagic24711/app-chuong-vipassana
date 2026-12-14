import os
# Sinh trang mockup hoàn chỉnh Vipassana Bell (29 màn + Thiết lập ban đầu)
import html
E=html.escape
def ic(name,size=22,color="var(--accent)",sw=2.2):
    P={'menu':'<path d="M4 7h16M4 12h16M4 17h16"/>','back':'<path d="M15 5l-7 7 7 7"/>','prev':'<path d="M15 5l-7 7 7 7"/>','next':'<path d="M9 5l7 7-7 7"/>',
    'plus':'<path d="M12 5v14M5 12h14"/>','more':'<circle cx="12" cy="5" r="1.4"/><circle cx="12" cy="12" r="1.4"/><circle cx="12" cy="19" r="1.4"/>',
    'chev':'<path d="M9 6l6 6-6 6"/>','down':'<path d="M6 9l6 6 6-6"/>','play':'<path d="M8 5l11 7-11 7z"/>','edit':'<path d="M4 20h4L19 9l-4-4L4 16z"/>',
    'trash':'<path d="M5 7h14M10 11v6M14 11v6M7 7l1 13h8l1-13M9 7V4h6v3"/>','bell':'<path d="M6 16V11a6 6 0 0 1 12 0v5l2 2H4z"/><path d="M10 20a2 2 0 0 0 4 0"/>',
    'pause':'<path d="M9 5v14M15 5v14"/>','flag':'<path d="M5 21V4M5 4h11l-2 4 2 4H5"/>','cal':'<rect x="4" y="5" width="16" height="15" rx="2"/><path d="M4 10h16M9 3v4M15 3v4"/>',
    'list':'<path d="M9 7h11M9 12h11M9 17h11M4 7h1M4 12h1M4 17h1"/>','music':'<path d="M9 18V6l10-2v12"/><circle cx="7" cy="18" r="2"/><circle cx="17" cy="16" r="2"/>',
    'hist':'<path d="M4 12a8 8 0 1 0 3-6.2"/><path d="M4 4v4h4M12 8v4l3 2"/>','shield':'<path d="M12 3l7 3v6c0 4-3 7-7 9-4-2-7-5-7-9V6z"/><path d="M9 12l2 2 4-4"/>',
    'gear':'<path d="M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"/><circle cx="12" cy="12" r="3"/>',
    'spk':'<path d="M4 9v6h4l5 4V5L8 9z"/><path d="M16 9a4 4 0 0 1 0 6"/>','warn':'<path d="M12 4l9 16H3z"/><path d="M12 10v4M12 17v.5"/>',
    'check':'<path d="M5 12l5 5 9-10"/>','x':'<path d="M6 6l12 12M18 6L6 18"/>','search':'<circle cx="11" cy="11" r="6"/><path d="M20 20l-4-4"/>',
    'stop':'<rect x="7" y="7" width="10" height="10" rx="1.5"/>','bt':'<path d="M7 7l10 10-5 4V3l5 4L7 17"/>','hp':'<path d="M4 15v-3a8 8 0 0 1 16 0v3"/><rect x="3" y="14" width="4" height="6" rx="1.5"/><rect x="17" y="14" width="4" height="6" rx="1.5"/>',
    'vol':'<path d="M4 9v6h4l5 4V5L8 9z"/><path d="M16 8a6 6 0 0 1 0 8M18.5 5.5a9.5 9.5 0 0 1 0 13"/>','lock':'<rect x="5" y="11" width="14" height="9" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>',
    'batt':'<rect x="3" y="7" width="16" height="10" rx="2"/><path d="M21 10v4"/>','clock':'<circle cx="12" cy="12" r="8"/><path d="M12 8v4l3 2"/>','globe':'<circle cx="12" cy="12" r="8.5"/><path d="M3.5 12h17M12 3.5c2.5 2.5 2.5 14.5 0 17M12 3.5c-2.5 2.5-2.5 14.5 0 17"/>','theme':'<circle cx="12" cy="12" r="8"/><path d="M12 4a8 8 0 0 1 0 16z" fill="currentColor"/>','save':'<path d="M12 4v10M8 10l4 4 4-4"/><path d="M5 16v3h14v-3"/>','key':'<circle cx="8" cy="14" r="3.5"/><path d="M10.5 11.5L19 3M16 6l2 2M14 8l2 2"/>','pin':'<path d="M9 3h6l-1 6 3 3H7l3-3z"/><path d="M12 12v9"/>','info':'<circle cx="12" cy="12" r="8.5"/><path d="M12 11v6M12 7.5v.5"/>','home':'<path d="M4 11l8-7 8 7"/><path d="M6 9.5V20h12V9.5"/><path d="M10 20v-5h4v5"/>'}
    fill='fill="none"'
    if name in('play','stop'): fill=f'style="fill:{color}"'
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" {fill} stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="stroke:{color};{"fill:"+color if name in("play","stop") else ""};flex:none">{P[name]}</svg>'
def sw(on=True): return f'<span class="sw{"" if on else " off"}"><span></span></span>'
def top(title,left='back',right=''):
    l=f'<span class="ib">{ic(left)}</span>' if left else ''
    h=f'<span class="ib home">{ic("home")}</span>' if left else ''
    return f'<div class="top">{l}<span class="ttl">{E(title)}</span>{h}{right}</div>'
def homehead(t1="Ngày 3 · Khóa 10 ngày",t2="Thứ Bảy 12/12 · Khóa thiền",left='menu',right=None,arrows=True):
    r=right if right is not None else f'<span class="ib">{ic("plus")}</span>'
    pv=f'<span class="ib s">{ic("prev",16,"var(--ink-2)")}</span>' if arrows else ''
    nx=f'<span class="ib s">{ic("next",16,"var(--ink-2)")}</span>' if arrows else ''
    return f'''<div class="top"><span class="ib">{ic(left)}</span><div class="hc">{pv}<div class="hct"><b>{t1}</b><small>{t2}</small></div>{nx}</div>{r}</div>'''
BELLS=[("04:00","Thức dậy","9 tiếng chuông",True,'past'),("04:30","Thiền sáng","3 tiếng chuông",True,'past'),("06:30","Ăn sáng","1 tiếng chuông",True,'past'),
 ("08:00","Thiền nhóm","3 tiếng chuông",True,'past'),("09:00","Thiền tự do","1 tiếng chuông",True,'next'),("11:00","Ăn trưa","1 tiếng chuông",True,''),
 ("13:00","Thiền tự do","1 tiếng chuông",True,''),("14:30","Thiền nhóm chiều","3 tiếng chuông",False,''),("15:30","Thiền tự do","1 tiếng chuông",True,''),("17:00","Ăn nhẹ","1 tiếng chuông",True,'')]
def bell(t,n,m,on=True,st=''):
    return f'<div class="bell {st}"><span class="bt">{t}</span><span class="bn"><b>{E(n)}</b><small>♪ {E(m)}</small></span>{sw(on)}</div>'
def bells(lst=BELLS,start=0,n=99): return '<div class="bells">'+''.join(bell(*b) for b in lst[start:start+n])+'</div>'
def nextcard(): return f'<div class="nextc"><div><span>Kế tiếp <b>09:00</b> · Thiền tự do</span><span class="mut">còn 20 phút</span></div><div class="mut sm">{ic("spk",14,"var(--ink-2)",2)} Ra loa Bluetooth: Loa hội trường</div></div>'
def warn(text,btn="Sửa"): return f'<div class="warnc">{ic("warn",18,"var(--danger-ink)",2)}<span>{E(text)}</span><span class="wbtn">{btn}</span></div>'
def fab(label,icon='plus'): return f'<div class="fab">{ic(icon,20,"var(--on-primary)")}{E(label)}</div>'
def scrim(): return '<div class="scrim"></div>'
def sheet(inner): return f'<div class="sheet"><div class="handle"></div>{inner}</div>'
def dialog(inner): return f'<div class="dlg">{inner}</div>'
def btns(a,b,bstyle='primary'): return f'<div class="brow"><span class="btn ghost">{a}</span><span class="btn {bstyle}">{b}</span></div>'
def field(label,val,ph=False,trail=''): return f'<div class="fl"><label>{E(label)}</label><div class="inp{" ph" if ph else ""}"><span>{E(val)}</span>{trail}</div></div>'
def sec(t,r=''): return f'<div class="sec"><span>{E(t)}</span>{f"<small>{E(r)}</small>" if r else ""}</div>'
def lrow(title,sub='',right='',cls=''): 
    s=f'<small>{E(sub)}</small>' if sub else ''
    return f'<div class="lrow {cls}"><span class="lt"><b>{E(title)}</b>{s}</span>{right}</div>'
def chev(): return ic('chev',18,'var(--ink-3)',2.2)
def badge(t,k=''): return f'<span class="badge {k}">{E(t)}</span>'
HOME_BODY=lambda: nextcard()+bells()
def home(extra='',warnings=True,body=None):
    w=warn("Điện thoại đang hạn chế app. Chuông có thể kêu trễ hoặc không kêu.","Sửa ngay") if warnings else ''
    return homehead()+'<div class="body">'+w+(body if body is not None else HOME_BODY())+'</div>'+extra

S=[]
GRP=['A']
def add(n,title,note,html_,tall=False): S.append((n,title,note,html_,tall,GRP[0]))

# 1 Hôm nay
add("1","Hôm nay","Theo mockup; mỗi chuông là một thẻ bo tròn như app. Khi máy chặn app chạy nền, đầu màn chỉ hiện một cảnh báo chung kèm nút Sửa ngay; bấm là mở Khắc phục sự cố. Không hiện báo chuông bị lỡ, không hiện báo mất kết nối loa. Hôm nay chỉ hiện chương trình đang chạy: có khóa thiền thì chạy chương trình khóa thiền, không có thì chạy Chế độ mặc định; đổi chương trình là màn này đổi theo ngay, không giữ lịch cũ. Mũi tên ‹ › hai bên tên ngày là xem ngày trước, ngày sau trong chương trình đang chạy (Ngày 2, Ngày 4…), không phải chuyển ngày theo lịch.",home()+f'<div class="fabs">{fab("")}</div>'.replace('<div class="fab">','<div class="fab round">'))
VIEW=[(a,b,c,d,'') for a,b,c,d,e in BELLS]
add("1a","Xem ngày khác của chương trình","Mới: bấm mũi tên › ở màn Hôm nay để xem Ngày 4 của khóa đang chạy. Chỉ để xem trước, chuông vẫn kêu theo ngày hôm nay. Bấm dòng Về hôm nay hoặc biểu tượng nhà để quay lại.",homehead("Ngày 4 · Khóa 10 ngày","Đang xem · hôm nay là Ngày 3")+'<div class="body"><div class="infoc">'+ic("cal",18,"var(--gold)",2)+'<span>Đang xem Ngày 4. Chuông vẫn kêu theo Ngày 3 hôm nay.</span><span class="btn tonal xs">Về hôm nay</span></div>'+bells(VIEW)+'</div>')
# 2 Menu
menu_items=[('bell','Hôm nay',True),('pause','Tạm tắt chuông',False),('cal','Lịch khóa thiền',False),('list','Chương trình chuông',False),None,('gear','Cài đặt',False)]
mi=''.join('<div class="dv"></div>' if x is None else f'<div class="mi{" on" if x[2] else ""}">{ic(x[0],20,"var(--title)" if x[2] else "var(--ink-2)",2)}<span>{x[1]}</span></div>' for x in menu_items)
def dset(l1,a,l2,b):
    return f'<div class="dset"><small>{l1}</small><div class="seg sm">{a}</div><small>{l2}</small><div class="seg sm">{b}</div></div>'
DSET_VI=dset("Ngôn ngữ",'<span class="on">Tiếng Việt</span><span>English</span>',"Giao diện",'<span class="on">Theo máy</span><span>Sáng</span><span>Tối</span>')
add("2","Menu ☰","Theo mockup; mục \"Lịch khai giảng\" đổi thành \"Lịch khóa thiền\". Đầu menu chỉ có tên app, không hiện thông tin khóa đang chạy. Menu chỉ còn Hôm nay, Tạm tắt chuông, Lịch khóa thiền, Chương trình chuông, Cài đặt; Nhạc chuông, Khắc phục sự cố, Lịch sử chuông mở từ Cài đặt. Cuối menu có chọn Ngôn ngữ (Tiếng Việt, English) và Giao diện (Theo máy, Sáng, Tối), bấm là đổi ngay, không cần vào Cài đặt.",home(warnings=False)+scrim()+f'<div class="drawer"><div class="dh"><div class="wheel"></div><b>Vipassana Bell</b></div>{mi}{DSET_VI}</div>')
# 3 Tạm tắt
opts=[("1 giờ","Đến 10:20",False),("Đến 12:00","Bỏ 09:00 Thiền tự do và 11:00 Ăn trưa",True),("Hết hôm nay","Bật lại 04:00 sáng mai",False),("Chọn giờ…","",False)]
o=''.join(f'<div class="opt{" on" if s else ""}"><span class="radio{" on" if s else ""}"></span><span class="lt"><b>{a}</b>{f"<small>{b}</small>" if b else ""}</span></div>' for a,b,s in opts)
add("3","Tạm tắt chuông","Theo mockup.",home(warnings=False)+scrim()+sheet(f'<h3>Tạm tắt chuông</h3><p class="mut sm">Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì tự bật lại.</p>{o}<p class="mut xs">Khóa đang chạy nên cần xác nhận lần 2.</p>'+btns("Hủy","Tạm tắt")))
# 4 Giữ lâu
pm='<div class="popm" style="top:268px;left:24px"><div>Sửa</div><div>Nhân bản</div><div>Xóa</div></div>'
add("4","Giữ lâu một chuông","Giữ như app: menu nhỏ sổ ra ngay chỗ vừa giữ.",home(warnings=False)+pm)
# 5 Xóa
add("5","Xóa chuông, hỏi lại","Theo mockup.",home(warnings=False)+scrim()+dialog('<div class="kick">XÁC NHẬN LẦN 2</div><h3>Xóa chuông 09:00 Thiền tự do?</h3><p class="mut sm">Chỉ xóa ở Ngày 3 của khóa đang chạy (Thứ Bảy 12/12). Chương trình gốc Khóa 10 ngày giữ nguyên.</p>'+btns("Quay lại","Xóa chuông","danger")))
# 6 Sửa chuông
def editbell(title,t,name,ph,keypad=False,delete=True):
    timecard=f'<div class="timec{" focus" if keypad else ""}"><small>Ngày 3 · Khóa 10 ngày</small><div class="bigt">{t}{"<span class=caret></span>" if keypad else ""}</div><span class="btn out sm">{ic("play",14,"var(--accent)")} Phát thử chuông này</span></div>'
    f=field("Tên chuông",name,ph)
    nh=f'<div class="fl"><label>Nhạc chuông</label><div class="inp"><span>3 tiếng chuông · 0:32</span>{chev()}</div></div>'
    ext=f'<div class="inp"><span><b>Cài đặt mở rộng</b></span><span class="mut sm">Mở ▾</span></div>'
    dl='<span class="btn dout full">Xóa chuông</span>' if delete else ''
    kp=''
    if keypad:
        keys=''.join(f'<span class="k">{k}</span>' for k in ['1','2','3','4','5','6','7','8','9','⌫','0','Xong'])
        kp=f'<div class="kpad">{keys}</div>'
    return top(title,'back','<span class="btn primary sm">Lưu</span>')+f'<div class="body">{timecard}{f}{nh}{ext}{dl}</div>'+kp
add("6","Sửa chuông","Theo mockup, bỏ các dòng giải thích. Tên chuông không bắt buộc: để trống thì app tự đặt tên theo giờ.",editbell("Sửa chuông","04:30","Thiền sáng",False))
add("7","Thêm chuông","Cùng một màn với Sửa chuông. Bấm vào giờ thì hiện bàn phím số để gõ.",editbell("Thêm chuông","05:2","Để trống: Chuông 05:20",True,keypad=True,delete=False))
# 8 Lịch khóa thiền
lich=top("Lịch khóa thiền",'menu')+'<div class="tabs"><a class="on">Sắp tới</a><a>Đã qua</a></div><div class="body">'+ \
 '<div class="card run"><small class="mut">Đang diễn ra</small><b class="h">Khóa 10 ngày</b><small>10/12/2026 → 21/12/2026 · đang ở Ngày 3</small><div class="prog"><span style="width:28%"></span></div><div class="brow"><span class="btn primary sm">Đổi ngày đang ở</span><span class="btn dout sm">Dừng khóa</span></div></div>'+ \
 '<div class="after">Sau đó: Chế độ mặc định · Ngày thường</div>'+sec("Tháng 1/2027")+ \
 lrow("Khóa 3 ngày","08/01 → 11/01 · 4 ngày",f'<span class="acts">{ic("edit",18,"var(--accent)",2)}{ic("trash",18,"var(--danger)",2)}</span>')+ \
 lrow("Khóa 10 ngày","20/01 → 31/01 · 12 ngày",f'<span class="acts">{ic("edit",18,"var(--accent)",2)}{ic("trash",18,"var(--danger)",2)}</span>')+ \
 sec("Tháng 2/2027")+lrow("Khóa 10 ngày","03/02 → 14/02 · 12 ngày",f'<span class="acts">{ic("edit",18,"var(--accent)",2)}{ic("trash",18,"var(--danger)",2)}</span>')+'</div><div class="fabs">'+fab("Thêm lịch mới")+'</div>'
add("8","Lịch khóa thiền","Theo mockup. Tên đổi từ \"Lịch khai giảng\". Nút + ghi \"Thêm lịch mới\".",lich)
# 9 Thêm lịch
def themlich(title,dt,extra='',pre=False,end='Thứ Sáu 25/12/2026'):
    return top(title,'back')+'<div class="body">'+ \
     f'<div class="fl"><label>Chương trình chuông</label><div class="inp"><span class="lt"><b>Khóa 10 ngày</b><small>{"13 ngày, từ Ngày -1" if pre else "12 ngày"} · Khóa thiền</small></span>{ic("down",18,"var(--ink-2)",2)}</div></div>'+ \
     f'<div class="fl"><label>Ngày khai giảng (Ngày 0)</label><div class="inp"><span><b>{dt}</b></span>{ic("cal",18,"var(--ink-2)",2)}</div></div>'+ \
     (f'<p class="sm">Bắt đầu kêu chuông: Chủ Nhật 13/12/2026 (Ngày -1, trước ngày khai giảng).</p>' if pre else '')+f'<p class="sm">Kết thúc: {end} (Ngày 11), sau chuông 06:30 Ăn sáng. Từ sáng hôm sau app tự về Chế độ mặc định: Ngày thường.</p>'+ \
     f'<div class="lrow"><span class="lt"><b>Nhắc trước khi khóa bắt đầu</b><small>1 ngày trước, lúc 20:00 · {"Thứ Bảy 12/12/2026" if pre else "Chủ Nhật 13/12/2026"}</small></span>{sw(True)}</div>'+ \
     '<span class="btn primary full">Lưu</span>'+extra+'</div>'
add("9","Thêm lịch mới","Màu theo mockup, chữ giữ như app hiện tại. Ví dụ chương trình có Ngày -1: vẫn chọn ngày khai giảng là Ngày 0; app ghi Ngày -1 rơi vào hôm nào. Nhắc trước và kiểm tra trùng lịch tính từ Ngày -1.",themlich("Thêm lịch khóa thiền","Thứ Hai 14/12/2026",pre=True))
add("9a","Ngày khai giảng là hôm nay hoặc đã qua","Mới. Chọn hôm nay hoặc một ngày đã qua vẫn được. Bấm Lưu thì app hỏi lại để xác nhận; chuông chạy luôn từ chuông kế tiếp hôm nay theo đúng ngày của khóa, các chuông đã qua không kêu bù. Chọn hôm nay thì câu hỏi là: Bắt đầu từ hôm nay, Chủ Nhật 13/12/2026. Hôm nay là Ngày 0 của Khoá 10 ngày.",themlich("Thêm lịch khóa thiền","Thứ Năm 10/12/2026",end="Thứ Hai 21/12/2026")+scrim()+dialog('<h3>Khóa bắt đầu từ ngày đã qua</h3><p>Bắt đầu từ Thứ Năm 10/12/2026. Hôm nay, Chủ Nhật 13/12/2026, là <b>Ngày 3</b> của Khoá 10 ngày.</p><p class="sm mut">Chuông chạy luôn theo Ngày 3, từ chuông kế tiếp hôm nay. Các chuông đã qua không kêu bù.</p>'+btns("Chọn lại","Đúng, lưu lịch")))
# 10 Chương trình chuông
ct=top("Chương trình chuông",'menu')+'<div class="body"><p class="sm mut">Mỗi chương trình là một bộ giờ chuông xếp theo ngày. Chế độ mặc định là chương trình áp dụng khi không có khóa thiền nào được cài.</p>'+ \
 f'<div class="card lc"><span class="lt"><b>Khóa 10 ngày</b><small>12 ngày · 3–14 chuông mỗi ngày</small></span>{badge("Khóa thiền")}{chev()}</div>'+ \
 f'<div class="card lc"><span class="lt"><b>Khóa 3 ngày</b><small>4 ngày · 9 chuông mỗi ngày</small></span>{badge("Khóa thiền")}{chev()}</div>'+ \
 f'<div class="card lc"><span class="lt"><b>Ngày thường</b><small>1 ngày · 7 chuông</small></span>{badge("Chế độ mặc định","dark")}{chev()}</div>'+ \
 f'<div class="card lc"><span class="lt"><b>Thiền chung tối</b><small>1 ngày · 2 chuông</small></span>{badge("Thiền chung")}{chev()}</div>'+'</div><div class="fabs">'+fab("Tạo chương trình")+'</div>'
add("10","Chương trình chuông","Bố cục như app, màu theo mockup, câu giải thích mới. Mũi tên › cho biết bấm vào được để mở danh sách ngày.",ct)
# 11 Một chương trình
SDROW='<div class="card lc"><span class="lt"><b>'+ic('flag',16,'var(--gold)')+' Ngày bắt đầu khóa: Ngày 0 · Ngày đến</b><small>Là ngày khai giảng khi xếp lịch. Giữ lâu một ngày để chọn ngày khác.</small></span></div>'
days=[("Ngày -1","6 chuông · 05:00 – 21:00","Chuẩn bị"),("Ngày 0","7 chuông · 05:00 – 19:45","Ngày đến"),("Ngày 1","14 chuông · 04:00 – 21:00",""),("Ngày 2","14 chuông · 04:00 – 21:00",""),("Ngày 3","14 chuông · 04:00 – 21:00",""),("Ngày 4","13 chuông · 04:00 – 21:00","Ngày Vipassana"),("Ngày 5","14 chuông · 04:00 – 21:00",""),("Ngày 6","14 chuông · 04:00 – 21:00",""),("Ngày 7","14 chuông · 04:00 – 21:00","")]
dd=''.join(f'<div class="card lc"><span class="lt"><b>{a}</b><small>{b}</small></span>{badge(c) if c else ""}{badge("Bắt đầu khóa","dark") if a=="Ngày 0" else ""}{chev()}</div>' for a,b,c in days)
add("11","Một chương trình (Khoá 10 ngày)","Bố cục như app, màu theo mockup. Mỗi ngày có mũi tên › để mở danh sách chuông. Bấm ⋮ ở một ngày để chèn ngày trước hoặc sau ngày đó. Ngày có nhãn Bắt đầu khóa là Ngày 0 (ngày khai giảng); các ngày đứng trước đánh số âm (Ngày -1), có chuông riêng như mọi ngày. Dòng Ngày bắt đầu khóa ở đầu danh sách. Mặc định ngày bắt đầu là ngày đầu tiên trong danh sách; chèn ngày lên đầu thì ngày mới thành ngày bắt đầu. Muốn chọn ngày khác thì giữ lâu ngày đó. Ví dụ ở đây đã chọn Ngày đến làm ngày bắt đầu nên Chuẩn bị là Ngày -1.",top("Khoá 10 ngày",'back',f'<span class="ib">{ic("more")}</span>')+f'<div class="body"><div class="rowsb"><span class="mut sm">13 ngày, từ Ngày -1 đến Ngày 11</span>{badge("Khóa thiền")}</div>{SDROW}{dd}<span class="btn out full">{ic("plus",16,"var(--accent)")} Thêm ngày</span></div>',tall=True)
pmd='<div class="popm" style="top:300px;left:40px"><div>'+ic('flag',14,'var(--gold)')+' Đặt làm ngày bắt đầu khóa</div><div>Chèn ngày trước</div><div>Chèn ngày sau</div><div>Đổi tên ngày</div><div>Xóa ngày</div></div>'
add("11a","Giữ lâu một ngày: chọn ngày bắt đầu khóa","Mới. Giữ lâu một ngày thì menu nhỏ sổ ra ngay chỗ vừa giữ, có mục Đặt làm ngày bắt đầu khóa. Chưa chọn tay thì ngày bắt đầu luôn là ngày đầu tiên: chèn ngày lên đầu thì ngày mới thành Ngày 0, các ngày sau đánh số lại. Đã chọn tay thì ngày bắt đầu giữ ở ngày đã chọn, ngày chèn lên trước đánh số âm. Chọn xong, số ngày tự đánh lại; chuông trong từng ngày giữ nguyên.",top("Khoá 10 ngày",'back',f'<span class="ib">{ic("more")}</span>')+f'<div class="body"><div class="rowsb"><span class="mut sm">13 ngày, từ Ngày -1 đến Ngày 11</span>{badge("Khóa thiền")}</div>{SDROW}{dd}</div>'+pmd,tall=True)
# 12 Tùy chọn chương trình
tc=sheet('<h3>Tùy chọn chương trình</h3><p class="mut sm">Khóa 10 ngày</p>'+lrow("Khóa thiền","Chạy theo Lịch khóa thiền; khi khóa đang chạy, mỗi thay đổi phải xác nhận 2 lần",sw(True))+lrow("Đặt làm Chế độ mặc định","Chạy lặp mỗi ngày khi không có khóa nào")+lrow("Đổi tên chương trình")+lrow("Nhân bản chương trình","Tạo bản sao để sửa thành chương trình khác")+'<div class="lrow"><b class="danger">Xóa chương trình</b></div>')
add("12","Tùy chọn chương trình","Theo mockup.",top("Khoá 10 ngày",'back',f'<span class="ib">{ic("more")}</span>')+f'<div class="body"><div class="rowsb"><span class="mut sm">12 ngày</span>{badge("Khóa thiền")}</div>{dd}</div>'+scrim()+tc)
pmp='<div class="popm" style="top:__T__px;left:40px"><div>Bỏ Chế độ mặc định</div><div>Đổi tên</div><div>Nhân bản</div><div>Xóa</div></div>'
add("12a","Giữ lâu một chương trình","Sửa theo ý anh: trong danh sách Chương trình chuông, giữ lâu một chương trình thì menu nhỏ sổ ra ngay chỗ vừa giữ, chọn là làm luôn, không cần mở bảng tùy chọn. Chương trình đang là Chế độ mặc định có mục Bỏ Chế độ mặc định; chương trình khác có mục Đặt làm Chế độ mặc định (chỉ với chương trình không tích Khóa thiền).",ct+pmp.replace('__T__','320'))
add("12b","Bỏ Chế độ mặc định, hỏi lại","Mới. Chọn Bỏ Chế độ mặc định trong menu giữ lâu thì app hỏi lại một lần, nói rõ hậu quả.",ct+scrim()+dialog('<h3>Bỏ Chế độ mặc định?</h3><p class="sm mut">Ngày thường sẽ không còn là Chế độ mặc định. Khi không có khóa thiền nào chạy, sẽ không có chuông nào kêu.</p>'+btns("Hủy","Bỏ mặc định","danger")))
# 13 Tùy chọn của ngày
chips=''.join(f'<span class="chip">Ngày {i}</span>' for i in [0,2,3,4,5,6,7,8,9,10,11])
tn=dialog(f'<h3>Tùy chọn của ngày</h3><p class="mut sm">Ngày 1 · Khóa 10 ngày</p><div class="inp ph"><span>Tên ngày</span></div><div class="lrow tight"><span class="lt"><b>{ic("flag",16,"var(--accent)")} Đặt làm ngày bắt đầu khóa</b><small>Ngày này thành Ngày 0 (ngày khai giảng khi xếp lịch); các ngày đứng trước đánh số âm: Ngày -1, Ngày -2</small></span></div><div class="lrow tight"><span class="lt"><b>{ic("plus",16,"var(--accent)")} Chèn ngày trước</b><small>Thêm một ngày trống trước Ngày 1; các ngày sau tự đánh số lại</small></span></div><div class="lrow tight"><span class="lt"><b>{ic("plus",16,"var(--accent)")} Chèn ngày sau</b><small>Thêm một ngày trống sau Ngày 1</small></span></div><p class="sm">Sao chép chuông của Ngày 1 sang</p><div class="chips">{chips}</div><p class="mut xs">Chuông cũ của các ngày được chọn sẽ được thay bằng chuông của Ngày 1.</p><div class="rowsb"><b class="danger sm">Xóa ngày này</b><b class="accent sm">Đóng</b></div>')
add("13","Tùy chọn của ngày","Giữ như app, thêm 3 mục mới: Đặt làm ngày bắt đầu khóa, Chèn ngày trước, Chèn ngày sau. Chèn ngày lên đầu: nếu ngày bắt đầu chưa chọn tay thì ngày mới thành ngày bắt đầu (Ngày 0); nếu đã chọn tay thì ngày mới là Ngày -1. Các mục này cũng có trong menu khi giữ lâu một ngày.",homehead("Ngày 1 · Khóa 10 ngày","14 chuông · 04:00 – 21:00",'back',f'<span class="ib">{ic("more")}</span>')+'<div class="body">'+bells([(a,b,c,d,'') for a,b,c,d,e in BELLS])+'</div>'+scrim()+tn)
# 14 Một ngày
add("14","Một ngày (danh sách chuông)","Trình bày giống màn Hôm nay: thẻ chuông bo tròn, nút + thêm chuông. ⋮ mở Tùy chọn của ngày.",'<div class="top"><span class="ib">'+ic("back")+'</span><div class="hc"><div class="hct"><b>Ngày 1 · Khóa 10 ngày</b><small>14 chuông · 04:00 – 21:00</small></div></div><span class="ib">'+ic("more")+'</span></div><div class="body">'+bells([(a,b,c,d,'') for a,b,c,d,e in BELLS])+'</div><div class="fabs"><div class="fab round">'+ic("plus",22,"var(--on-primary)")+'</div></div>')
# 15 Tạo chương trình
tao=top("Tạo chương trình",'back')+'<div class="body">'+field("Tên chương trình","Ví dụ: Khóa 3 ngày",True)+ \
 '<div class="chk on"><span class="box">'+ic("check",16,"var(--on-primary)",3)+'</span><span class="lt"><b>Khóa thiền</b><small>Tích ô này nếu chương trình dùng cho một khóa thiền.</small></span></div>'+ \
 '<div class="chk" style="border-color:var(--line);background:transparent"><span class="box off"></span><span class="lt"><b>Thiền chung</b><small>Tích ô này nếu chương trình dùng cho buổi thiền chung.</small></span></div>'+ \
 '<div class="note"><b>Khi tích "Khóa thiền":</b><ul><li>Chương trình chạy theo ngày: Ngày 0 là ngày khai giảng, rồi Ngày 1, Ngày 2…</li><li>Chỉ chạy khi được xếp vào Lịch khóa thiền. Ngoài thời gian đó app dùng Chế độ mặc định.</li><li>Sửa chương trình cần mật khẩu quản trị. Khi khóa đang chạy, mỗi thay đổi phải xác nhận 2 lần.</li><li>Đổi ngày đang ở hoặc dừng khóa cũng cần mật khẩu.</li><li>Hết chuông cuối của ngày cuối, từ sáng hôm sau app tự về Chế độ mặc định.</li></ul><b>Không tích ô nào:</b> chương trình thường. Có thể đặt làm Chế độ mặc định trong danh sách chương trình.</div>'+ \
 '<span class="btn primary full">Tạo</span></div>'
add("15","Tạo chương trình","Làm mới: chỉ có tên và hai ô tích Khóa thiền, Thiền chung (chỉ tích được một ô). Không chọn mặc định, không đặt số ngày, không sao chép (đã có Nhân bản chương trình). Chương trình Khóa thiền mới thì ngày đầu tiên là ngày bắt đầu khóa (Ngày 0); đổi được sau trong chương trình.",tao,tall=True)
tao2=top("Tạo chương trình",'back')+'<div class="body">'+field("Tên chương trình","Thiền chung tối",False)+ \
 '<div class="chk" style="border-color:var(--line);background:transparent"><span class="box off"></span><span class="lt"><b>Khóa thiền</b><small>Tích ô này nếu chương trình dùng cho một khóa thiền.</small></span></div>'+ \
 '<div class="chk on"><span class="box">'+ic("check",16,"var(--on-primary)",3)+'</span><span class="lt"><b>Thiền chung</b><small>Tích ô này nếu chương trình dùng cho buổi thiền chung.</small></span></div>'+ \
 '<div class="note"><b>Khi tích "Thiền chung":</b><ul><li>Đặt làm Chế độ mặc định được.</li><li>Thêm, sửa, xóa chuông không cần mật khẩu, không phải xác nhận 2 lần.</li><li>Khi chuông kêu, màn hình có thanh chạy cho thấy nhạc đã phát tới đâu, kéo thanh để tua tới hoặc lùi như nghe nhạc.</li></ul></div><span class="btn primary full">Tạo</span></div>'
add("15a","Tạo chương trình Thiền chung","Mới: loại chương trình thứ hai bên cạnh Khóa thiền. Không khóa gì khi sửa; khi chuông kêu có thanh tua.",tao2,tall=True)
# 16 Nhạc chuông
def tr(n,d,builtin):
    a=f'<span class="acts">{ic("play",16,"var(--accent)")}{"" if builtin else ic("edit",17,"var(--accent)",2)+ic("trash",17,"var(--danger)",2)}</span>'
    return lrow(n,d,a)
nc=top("Nhạc chuông",'back')+f'<div class="body"><div class="inp ph">{ic("search",18,"var(--ink-3)",2)}<span style="flex:1;margin-left:8px">Tìm nhạc chuông</span></div>'+sec("Có sẵn","4")+ \
 tr("1 tiếng chuông","0:12",1)+tr("3 tiếng chuông","0:32",1)+tr("6 tiếng chuông","1:01",1)+tr("9 tiếng chuông","1:30",1)+sec("Đã thêm","28")+ \
 tr("Bài tụng mở đầu","12:30",0)+tr("Bài thiền 01","46:00",0)+tr("Bài thiền 02","45:10",0)+tr("Bài nghe khi ngủ 05","30:00",0)+'</div><div class="fabs">'+fab("Thêm nhạc chuông")+'</div>'
add("16","Nhạc chuông","Theo mockup, gọn lại: chỉ hai nhóm Có sẵn và Đã thêm, mỗi nhạc chỉ ghi thời lượng. Không còn trong menu ☰, mở từ Cài đặt.",nc)
# 17 Lịch sử
def hs(t,n,s,b,k): return f'<div class="lrow"><span class="bt sm2">{t}</span><span class="lt"><b>{n}</b><small>{s}</small></span>{badge(b,k)}</div>'
ls=top("Lịch sử chuông",'back')+'<div class="body"><p class="mut sm">Ghi lại 30 ngày gần nhất: chuông đã kêu, bị lỡ hay bị dừng, phát ra loa nào.</p>'+sec("Hôm nay · Thứ Bảy 12/12")+ \
 hs("08:00","Thiền nhóm","Loa Bluetooth: Loa hội trường · phát hết 0:32","Đã kêu","ok")+hs("06:30","Ăn sáng","Loa Bluetooth: Loa hội trường","Đã kêu","ok")+hs("04:30","Thiền sáng","Loa Bluetooth · dừng sau 0:40","Dừng tay","")+hs("04:00","Thức dậy","Loa điện thoại · Bluetooth chưa kết nối","Đã kêu","ok")+ \
 sec("Thứ Sáu 11/12")+hs("21:00","Đi nghỉ","Chuông đang tắt, không phát","Đã tắt","")+hs("20:15","Thiền nhóm","Máy tắt nguồn 20:10 đến 20:31","Bị lỡ","bad")+'</div>'
add("17","Lịch sử chuông","Theo mockup. Không còn trong menu ☰, chỉ mở từ Cài đặt.",ls)
# 18 Khắc phục sự cố
def kt(ok,t,s,b=''): 
    i=f'<span class="kti ok">{ic("check",14,"var(--ok)",3)}</span>' if ok else f'<span class="kti bad">!</span>'
    return f'<div class="lrow">{i}<span class="lt"><b>{t}</b><small>{s}</small></span>{f"<span class=\"btn primary xs\">{b}</span>" if b else ""}</div>'
kp=top("Khắc phục sự cố",'back')+'<div class="body"><div class="warnc block">Còn 2 việc cần làm để chuông kêu đúng giờ. Nếu để vậy, chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu. Mỗi ngày app tự kiểm tra lại.</div>'+ \
 kt(1,"Cho app hiện thông báo","Để luôn thấy chuông kế tiếp trên thanh thông báo")+kt(1,"Quyền hẹn giờ chuông","Để chuông kêu đúng giờ, kể cả khi máy đang khóa")+kt(1,"Hiện chuông lên màn hình khóa","Màn hình tự sáng và có nút Dừng chuông")+ \
 kt(0,"Không cho máy tắt app để tiết kiệm pin","Nếu máy tắt app, chuông có thể kêu trễ hoặc không kêu","Cho phép")+kt(0,"Cho app tự chạy khi bật máy (Xiaomi)","Nếu không bật, khởi động lại máy xong chuông sẽ không kêu","Mở cài đặt")+kt(1,"Giờ của máy tự lấy theo mạng","Giờ máy đúng thì chuông mới đúng giờ")+ \
 '<div class="card"><b>Thử thật trên máy</b><p class="sm mut">Bấm nút, tắt màn hình và đặt máy xuống. Sau 2 phút chuông phải kêu và màn hình phải sáng.</p><span class="btn tonal full">Thử chuông sau 2 phút</span></div>'+ \
 '<div class="card"><b>Chạy thử nhanh một ngày</b><p class="sm mut">Phát lần lượt mọi chuông của một ngày, mỗi chuông 5 giây, đúng thứ tự và đúng loa.</p><div class="inp"><span>Ngày 4 · Khóa 10 ngày · 14 chuông</span>'+ic("down",18,"var(--ink-2)",2)+'</div><span class="btn primary full">Chạy thử nhanh</span></div></div>'
add("18","Khắc phục sự cố","Theo mockup, đổi tên từ \"Kiểm tra độ tin cậy\". Không còn trong menu ☰; mở từ Cài đặt hoặc nút Sửa ngay trên màn Hôm nay.",kp,tall=True)
# 19 Cài đặt
XC={"red":"#F2564B","blue":"#3D8AF7","orange":"#FF9A2E","purple":"#8C6CF0","green":"#2FBF68","teal":"#17AFA8","indigo":"#5B6CE0","grey":"#8E8E99","slate":"#6E7FA3"}
def xr(icon,col,t,v='',right=None,sub=''):
    vv=f'<span class="xv">{v}</span>' if v else ''
    ss=f'<small>{E(sub)}</small>' if sub else ''
    return f'<div class="xr"><span class="xi{" r" if col=="red" else ""}">{ic(icon,19,"currentColor",2)}</span><span class="xt">{E(t)}{ss}</span>{vv}{right if right is not None else chev()}</div>'
def xg(*rows,label=''): return (f'<div class="xl">{E(label)}</div>' if label else '')+'<div class="xg">'+''.join(rows)+'</div>'
def xpage(title,inner): return top(title,'back')+'<div class="body xp">'+inner+'</div>'
VOLC='<div class="xg xpad"><div class="xvh"><span class="xi">'+ic("vol",19,"currentColor",2)+'</span><b>Âm lượng chuông</b><span class="xv vp">80%</span></div><div class="slider big vs"><span style="width:80%"></span><em>'+ic("vol",22,"#fff",2.2)+'</em><i style="left:80%"></i></div><small class="mut xs">Kêu cả khi máy để im lặng · kéo để chỉnh</small></div>'
cd=xpage("Cài đặt",VOLC+ xg(xr("shield","red","Khắc phục sự cố",'<i class="rdot"></i>2 việc'),xr("hist","blue","Lịch sử chuông"),xr("music","orange","Nhạc chuông","32 nhạc"),xr("spk","purple","Loa và tai nghe","Loa ngoài"),label="Chuông")+
 xg(xr("theme","indigo","Giao diện","Theo máy"),xr("globe","teal","Ngôn ngữ","Tiếng Việt"),label="Hiển thị")+
 xg(xr("save","green","Sao lưu và khôi phục","Tự động 0h"),xr("key","grey","Đổi mật khẩu quản trị"),xr("pin","slate","Ghim màn hình","Chưa bật"),label="Dữ liệu và bảo mật")+'<p class="ver">Vipassana Bell · Phiên bản 0.1.10</p>')
add("19","Cài đặt","Bố cục theo kiểu menu cài đặt của Android, giống máy Xiaomi, màu theo bộ màu chung của app: nền be nhạt, các mục gom thành từng nhóm trong khung trắng bo tròn, tên nhóm màu vàng đồng, biểu tượng xanh navy trên ô be (riêng Khắc phục sự cố màu đỏ cảnh báo). Âm lượng chuông nằm đầu tiên, thanh âm lượng dạng thanh màu to như máy Xiaomi: phần đã tô màu là mức âm lượng, kéo ngang ngay trên thanh để chỉnh (trong mockup kéo thử được). Bên dưới mỗi mục một dòng, giá trị đang chọn ghi nhạt bên phải, bấm là mở. Khắc phục sự cố có chấm đỏ khi còn việc cần làm. Giao diện và Ngôn ngữ bấm thì hiện danh sách chọn nhỏ. Dòng phiên bản chỉ là chữ nhỏ ở cuối màn, không có khung. Chạm 7 lần dòng này để vào Quản trị. Dòng Đổi mật khẩu quản trị chỉ hiện khi app còn hỏi mật khẩu.",cd,tall=True)
cd2=cd.replace(xr("key","grey","Đổi mật khẩu quản trị"),'')
assert cd2!=cd
add("19d","Cài đặt khi không hỏi mật khẩu quản trị","Mới: khi tắt Hỏi mật khẩu quản trị, hoặc bật Sửa nhanh (khi đó app cũng không hỏi mật khẩu), dòng Đổi mật khẩu quản trị trong Cài đặt ẩn đi. Bật lại việc hỏi mật khẩu thì dòng này hiện lại.",cd2,tall=True)
au=xpage("Loa và tai nghe",
 xg(xr("hp","purple","Tắt loa ngoài",right=sw(False),sub="Khi nối tai nghe dây hoặc Bluetooth thì chuông chỉ phát ra tai nghe hoặc loa Bluetooth. Mất kết nối hoặc rút dây thì phát ra loa ngoài."),xr("bt","blue","Đang nối","Loa hội trường",right=''))+
 xg(xr("play","orange","Phát thử 1 tiếng chuông",right='')))
add("19b","Loa và tai nghe","Mở từ Cài đặt. Công tắc Tắt loa ngoài, loa đang nối và nút phát thử. Không bật Tắt loa ngoài: chuông phát ra loa ngoài, có tai nghe thì phát cả hai.",au)
sl=xpage("Sao lưu và khôi phục",
 xg(xr("save","green","Tự sao lưu mỗi ngày",right=sw(True),sub="Lúc 0h, chỉ lưu bản mới khi dữ liệu có thay đổi so với bản trước, giữ 7 bản gần nhất · bản mới nhất 13/12/2026 00:00"),xr("list","grey","Thư mục sao lưu","Download/VipassanaBell"),xr("hist","blue","Khôi phục bản tự sao lưu","7 bản"))+
 xg(xr("save","teal","Xuất file sao lưu"),xr("down","indigo","Nhập từ file"),label="Sao lưu bằng file"))
add("19c","Sao lưu và khôi phục","Mở từ Cài đặt. Tự sao lưu lúc 0h chỉ khi dữ liệu có thay đổi, không đổi thì không thêm bản. Công tắc tự sao lưu, thư mục, khôi phục bản tự sao lưu, xuất và nhập file.",sl)

dmk=top("Đổi mật khẩu quản trị",'back')+'<div class="body">'+field("Mật khẩu hiện tại","••••••")+field("Mật khẩu mới","••••••")+field("Nhập lại mật khẩu mới","••••••")+'<span class="btn primary full">Lưu mật khẩu mới</span>'+sec("Mật khẩu dùng khi")+'<ul class="sm"><li>Dừng khóa đang chạy hoặc đổi sang khóa khác</li><li>Đổi ngày đang ở của khóa đang chạy</li><li>Sửa chương trình Khóa thiền</li><li>Nhập file sao lưu đè lên dữ liệu hiện có</li></ul></div>'
add("19a","Đổi mật khẩu quản trị (trong Cài đặt)","Mục ai cũng thấy trong Cài đặt. Phải nhập đúng mật khẩu hiện tại mới đổi được.",dmk)
# 20 Quản trị
qt=top("Quản trị",'back')+'<div class="body"><div class="note">Lối vào ngầm: chạm 7 lần dòng Phiên bản ở cuối Cài đặt. Không hiện câu báo nào khi chạm, không cần mật khẩu.</div>'+sec("Mật khẩu quản trị hiện tại")+ \
 '<div class="inp"><span style="font-size:20px;letter-spacing:3px">••••••</span><span class="btn tonal xs">Hiện</span></div><p class="xs mut">Bấm Hiện để xem mật khẩu đang dùng, phòng khi quên.</p>'+ \
 field("Mật khẩu mới","••••••")+field("Nhập lại mật khẩu mới","••••••")+'<span class="btn primary full">Lưu mật khẩu mới</span>'+sec("Công tắc")+ \
 lrow("Hỏi mật khẩu quản trị","Tắt công tắc này thì sửa hoặc xóa chuông, sửa chương trình Khóa thiền, đổi ngày, dừng khóa, nhập file sao lưu không cần mật khẩu nữa, chỉ cần gõ chữ để xác nhận lần 2.",sw(True))+ \
 lrow("Sửa nhanh khi khóa đang chạy","Bật: thêm, sửa, xóa chuông ở màn Hôm nay không cần mật khẩu quản trị, không phải xác nhận lần 2 và không hỏi có lưu vào chương trình gốc. Thay đổi chỉ áp dụng cho hôm đó, chương trình gốc giữ nguyên.",sw(False))+sec("Mật khẩu dùng khi")+ \
 '<ul class="sm"><li>Dừng khóa đang chạy hoặc đổi sang khóa khác</li><li>Đổi ngày đang ở của khóa đang chạy</li><li>Sửa chương trình Khóa thiền</li><li>Nhập file sao lưu đè lên dữ liệu hiện có</li></ul></div>'
add("20","Quản trị (ẩn)","Chạm 7 lần dòng Phiên bản là vào thẳng, không có câu báo đếm lần, không cần mật khẩu. Mật khẩu hiện tại và ô đặt mật khẩu mới nằm liền nhau ở đầu màn, bên dưới là công tắc tắt việc hỏi mật khẩu và công tắc sửa nhanh.",qt,tall=True)
qt2=qt.replace(lrow("Hỏi mật khẩu quản trị","Tắt công tắc này thì sửa hoặc xóa chuông, sửa chương trình Khóa thiền, đổi ngày, dừng khóa, nhập file sao lưu không cần mật khẩu nữa, chỉ cần gõ chữ để xác nhận lần 2.",sw(True)),lrow("Hỏi mật khẩu quản trị","Không chỉnh được khi Sửa nhanh đang bật, vì Sửa nhanh đã bỏ qua việc hỏi mật khẩu. Tắt Sửa nhanh để chỉnh lại.",sw(True),"dis"))
qt2=qt2.replace(lrow("Sửa nhanh khi khóa đang chạy","Bật: thêm, sửa, xóa chuông ở màn Hôm nay không cần mật khẩu quản trị, không phải xác nhận lần 2 và không hỏi có lưu vào chương trình gốc. Thay đổi chỉ áp dụng cho hôm đó, chương trình gốc giữ nguyên.",sw(False)),lrow("Sửa nhanh khi khóa đang chạy","Bật: thêm, sửa, xóa chuông ở màn Hôm nay không cần mật khẩu quản trị, không phải xác nhận lần 2 và không hỏi có lưu vào chương trình gốc. Thay đổi chỉ áp dụng cho hôm đó, chương trình gốc giữ nguyên.",sw(True)))
assert qt2.count('lrow dis')==1 and qt2!=qt
add("20c","Quản trị khi bật Sửa nhanh","Mới: Sửa nhanh đã bỏ qua việc hỏi mật khẩu, nên khi Sửa nhanh bật thì dòng Hỏi mật khẩu quản trị chuyển màu xám, không bấm được. Tắt Sửa nhanh thì dòng này dùng lại bình thường.",qt2,tall=True)
# 21 Chuông đang kêu
ck='<div class="ring"><small class="mut">Ngày 3 · Khóa 10 ngày</small><div class="wheel big"></div><div class="rt">10:00</div><div class="gl"></div><div class="rn">Thiền tự do</div><small class="mut">♪ 1 tiếng chuông</small><div class="cd"><b>0:43</b></div><div class="stopb">'+ic("stop",34,"var(--on-primary)")+'</div><div class="kick2">DỪNG CHUÔNG</div><small class="mut">Đang phát qua Loa hội trường (Bluetooth)</small></div>'
x2=home(warnings=False)+scrim()+dialog('<div class="kick">XÁC NHẬN LẦN 2</div><h3>Xóa chuông 09:00 Thiền tự do?</h3><p class="sm mut">Chỉ xóa ở Ngày 3 của khóa đang chạy (Thứ Bảy 12/12). Chương trình gốc Khóa 10 ngày giữ nguyên.</p><p class="sm">Gõ <b>XAC NHAN</b> vào ô dưới để xóa:</p><div class="inp"><span>XAC NHAN</span>'+ic("check",18,"var(--ok)",3)+'</div><p class="xs mut">Không cần dấu, chữ hoa hay chữ thường đều được.</p>'+btns("Quay lại","Xóa chuông","danger"))
add("20a","Xác nhận lần 2 bằng cách gõ chữ","Khi đã tắt Hỏi mật khẩu quản trị: mọi việc trước đây cần mật khẩu giờ chỉ cần gõ đúng chữ XAC NHAN thì nút mới bấm được. Ví dụ ở đây là xóa chuông khi khóa đang chạy.",x2)
x3=editbell("Sửa chuông","09:30","Thiền tự do",False).replace('<div class="body">','<div class="body"><div class="infoc">'+ic("cal",18,"var(--gold)",2)+'<span>Chỉ đổi cho hôm nay, Ngày 3 (Thứ Bảy 12/12). Chương trình gốc Khóa 10 ngày giữ nguyên.</span></div>',1)
add("20b","Sửa chuông khi bật Sửa nhanh","Khi bật Sửa nhanh trong Quản trị: bấm Lưu là xong, không xác nhận lần 2, không hỏi có lưu vào chương trình gốc. Mặc định không lưu vào chương trình gốc.",x3)
add("21","Chuông đang kêu","Theo mockup. Bỏ thanh chạy, chỉ còn số đếm ngược từ độ dài chuông về 0, không kèm chữ.",ck)
ck2='<div class="ring"><small class="mut">Thiền chung tối</small><div class="wheel big"></div><div class="rt">19:00</div><div class="gl"></div><div class="rn">Thiền chung</div><small class="mut">♪ Bài thiền 01</small><div style="width:100%;margin:26px 0 30px"><div class="slider" style="height:8px"><span style="width:34%"></span><i style="left:34%;top:-8px;width:24px;height:24px;margin-left:-12px"></i></div><div class="rowsb" style="margin-top:10px"><span class="sm mut">15:38</span><span class="sm mut">46:00</span></div></div><div class="stopb">'+ic("stop",34,"var(--on-primary)")+'</div><div class="kick2">DỪNG CHUÔNG</div><small class="mut">Đang phát qua Loa hội trường (Bluetooth)</small></div>'
add("21a","Chuông đang kêu (chương trình Thiền chung)","Mới: có thanh chạy cho thấy nhạc đã phát tới đâu, kéo được để tua tới hoặc lùi như nghe nhạc. Chương trình thường và Khóa thiền vẫn chỉ hiện số đếm ngược.",ck2)
# 22 Cài đặt mở rộng
def part(n,song,mode,t):
    return f'<div class="part"><div class="rowsb"><span>{badge("Phần "+str(n))} {badge("Một bài")}</span>{ic("trash",17,"var(--danger)",2)}</div><div class="inp"><span>{song}</span>{chev()}</div><div class="two"><div class="inp"><span>{mode} ▾</span></div><div class="inp c"><b>{t}</b></div></div></div>'
mr=top("Sửa chuông",'back','<span class="btn primary sm">Lưu</span>')+'<div class="body"><div class="timec"><small>Ngày 3 · Khóa 10 ngày</small><div class="bigt">18:00</div></div>'+ \
 '<div class="card"><div class="rowsb"><b>Cài đặt mở rộng</b><span class="mut sm">Thu gọn ▴</span></div>'+sec("Kiểu nhạc chuông")+ \
 '<div class="opt"><span class="radio"></span><span class="lt"><b>1 bài</b></span></div><div class="opt on"><span class="radio on"></span><span class="lt"><b>Kết hợp nhạc chuông</b></span></div><div class="opt"><span class="radio"></span><span class="lt"><b>Nhạc chuông đổi theo ngày</b></span></div>'+ \
 sec("Các phần, phát theo thứ tự")+part(1,"Bài tụng mở đầu · 12:30","Phát lúc","18:00")+part(2,"Đổi theo ngày: Bài thiền 1–22","Kết thúc lúc","19:00")+'<span class="btn out full">+ Thêm phần</span></div></div>'
add("22","Cài đặt mở rộng của một chuông","Theo mockup, bỏ các dòng giải thích. Hai phần chồng giờ thì báo đỏ và khóa nút Lưu.",mr,tall=True)
# 23 Đổi ngày
dch=''.join(f'<span class="chip{" on" if i==4 else ""}">Ngày {i}</span>' for i in range(-1,12))
add("23","Đổi ngày đang ở","Theo mockup. Giữ nguyên chữ \"Đổi ngày đang ở\".",lich+scrim()+sheet(f'<h3>Đổi ngày đang ở</h3><p class="mut sm">Khóa 10 ngày · hôm nay 12/12 đang là Ngày 3</p><div class="chips g4">{dch}</div><p class="sm mut">Chọn Ngày 4: từ hôm nay chuông chạy theo Ngày 4, khóa kết thúc sớm hơn 1 ngày (20/12).</p>'+field("Mật khẩu quản trị","••••••")+'<span class="btn primary full">Đổi sang Ngày 4</span>'))
# 24 Dừng khóa
add("24","Dừng khóa đang chạy","Theo mockup.",lich+scrim()+dialog('<h3>Dừng Khóa 10 ngày?</h3><p class="sm mut">Các chuông còn lại của khóa sẽ không kêu nữa. App về Chế độ mặc định: Ngày thường, từ chuông kế tiếp.</p>'+field("Mật khẩu quản trị","••••••")+btns("Không dừng","Dừng khóa","danger")))
# 25 Thông báo
tb='<div class="shade"><div class="qs"><span>12:08</span><span>Chủ Nhật, 13/12</span></div><div class="notif"><div class="nh">'+ic("bell",16,"var(--title)",2)+'<small>Vipassana Bell · bây giờ</small></div><b>Chuông kế tiếp 12:50 · Thiền 13:00</b><small>Ngày 2 · Khóa 10 ngày</small></div><div class="notif"><div class="nh">'+ic("cal",16,"var(--title)",2)+'<small>Vipassana Bell · 20:00 hôm qua</small></div><b>Ngày mai khai giảng Khóa 10 ngày</b><small>Ngày 0 bắt đầu lúc 05:00 · Thứ Hai 14/12</small></div></div>'
add("25","Thông báo trên máy","Giữ như app (thanh thông báo do Android vẽ).",tb)
# 26 Đặt mật khẩu
add("26","Đặt mật khẩu quản trị lần đầu","Giữ như app, đổi sang màu của bộ mockup.",'<div class="body">'+''.join(f'<div class="card lc"><span class="lt"><b>{a}</b><small>{b}</small></span>{chev()}</div>' for a,b,c in days[:4])+'</div>'+scrim()+dialog('<h3>Đặt mật khẩu quản trị</h3><p class="sm mut">Sửa chương trình khóa thiền cần mật khẩu quản trị.</p><p class="sm mut">Máy này chưa có mật khẩu quản trị. Đặt mật khẩu để dùng cho các việc như dừng khóa, đổi ngày, sửa chương trình khóa thiền, nhập file sao lưu.</p><div class="inp ph"><span>Mật khẩu mới</span></div><div class="inp ph"><span>Nhập lại mật khẩu</span></div>'+btns("Hủy","Xác nhận")))
# 27 Sửa lịch
add("27","Sửa lịch khóa thiền","Theo phong cách mockup: giống màn Thêm lịch, thêm nút Xóa lịch.",themlich("Sửa lịch khóa thiền","Thứ Tư 20/01/2027",'<span class="btn dout full">Xóa lịch này</span>'))
# 28 Chọn khóa thiền
ck_opts=[("Khóa 10 ngày","12 ngày · 3–14 chuông mỗi ngày",True),("Khóa 3 ngày","4 ngày · 9 chuông mỗi ngày",False),("Khóa 1 ngày","2 ngày · 10 chuông mỗi ngày",False)]
o=''.join(f'<div class="opt{" on" if s else ""}"><span class="radio{" on" if s else ""}"></span><span class="lt"><b>{a}</b><small>{b}</small></span></div>' for a,b,s in ck_opts)
add("28","Chọn khóa thiền","Vẽ mới. Chỉ liệt kê các chương trình đã tích Khóa thiền.",themlich("Thêm lịch khóa thiền","Thứ Hai 14/12/2026")+scrim()+sheet(f'<h3>Chọn khóa thiền</h3><p class="mut sm">Chương trình có tích Khóa thiền</p>{o}'+btns("Hủy","Chọn")))
# 29 Chọn ngày
cal='<div class="dp"><small>Chọn ngày khai giảng</small><div class="dpt">Thứ Hai, 14/12/2026</div><div class="rowsb"><b class="sm">Tháng 12/2026</b><span>'+ic("prev",16,"var(--ink-2)")+' '+ic("next",16,"var(--ink-2)")+'</span></div><div class="grid">'+''.join(f'<span class="h">{d}</span>' for d in ["CN","T2","T3","T4","T5","T6","T7"])+''.join('<span></span>' for _ in range(2))+''.join(f'<span class="{"sel" if d==14 else ("tod" if d==13 else "")}">{d}</span>' for d in range(1,32))+'</div><div class="rowsb end"><b class="accent sm">Hủy</b><b class="accent sm">Chọn</b></div></div>'
add("29","Chọn ngày khai giảng","Giữ như app (lịch chọn ngày của Android), đổi sang màu của bộ mockup.",themlich("Thêm lịch khóa thiền","Thứ Hai 14/12/2026")+scrim()+dialog(cal))
# 30 Thiết lập ban đầu
tl=top("Thiết lập ban đầu",'')+'<div class="body"><p class="sm">Cho phép các mục dưới đây để chuông kêu đúng giờ, kể cả khi máy khóa màn hình hoặc để yên lâu.</p>'+ \
 kt(1,"Cho app hiện thông báo","Để luôn thấy chuông kế tiếp trên thanh thông báo")+kt(0,"Quyền hẹn giờ chuông","Để chuông kêu đúng giờ, kể cả khi máy đang khóa","Cho phép")+kt(0,"Hiện chuông đè lên ứng dụng khác","Để màn hình chuông hiện ngay khi tới giờ","Cho phép")+kt(0,"Không cho máy tắt app để tiết kiệm pin","Nếu máy tắt app, chuông có thể kêu trễ hoặc không kêu","Cho phép")+kt(0,"Cho app tự chạy khi bật máy (Xiaomi)","Nếu không bật, khởi động lại máy xong chuông sẽ không kêu","Mở cài đặt")+ \
 '<span class="btn primary full">Xong</span><p class="mut xs" style="text-align:center">Mục nào chưa cho phép vẫn xem lại được ở Khắc phục sự cố.</p></div>'
add("30","Thiết lập ban đầu","Màn cấp quyền khi mở app lần đầu (tên anh đã chọn), cùng kiểu với Khắc phục sự cố.",tl)

# ================= NHÓM B: màn app đang có =================
GRP[0]='B'
START_BTN='<span class="btn primary full">'+ic('play',16,'var(--on-primary)')+' Bắt đầu khóa thiền</span>'
ND=[(a,b,c,d,('past' if i<2 else ('next' if i==2 else ''))) for i,(a,b,c,d,e) in enumerate([("05:00","Thức dậy","9 tiếng chuông",True,''),("05:20","Thiền chung","9 tiếng chuông",True,''),("07:00","Ăn sáng","3 tiếng chuông",True,''),("11:30","Ăn trưa","3 tiếng chuông",True,''),("13:20","Thiền chung","3 tiếng chuông",True,''),("17:30","Ăn tối","3 tiếng chuông",True,''),("18:50","Thiền chung","3 tiếng chuông",True,'')])]
nd_next='<div class="nextc"><div><span>Kế tiếp <b>07:00</b> · Ăn sáng</span><span class="mut">còn 1 giờ 14 phút</span></div></div>'
add("31","Hôm nay khi không có khóa thiền","App đang có. Chạy Chế độ mặc định; nếu sắp có khóa thì báo ở đầu màn. Mới: nút Bắt đầu khóa thiền nằm ngay đầu màn, luôn hiện khi đang chạy Chế độ mặc định, để chạy một khóa ngay mà không cần xếp lịch. Chế độ mặc định chỉ có 1 ngày nên không có mũi tên ‹ ›, hôm nào cũng hiện đúng ngày đó. Nếu chương trình mặc định có nhiều ngày thì có mũi tên như màn 1.",homehead("Ngày thường","Chủ Nhật 13/12 · Chế độ mặc định",arrows=False)+'<div class="body">'+START_BTN+'<div class="infoc">'+ic("cal",18,"var(--gold)",2)+'<span>Khóa 10 ngày khai giảng ngày mai, Thứ Hai 14/12. Chuông đầu tiên 05:00.</span></div>'+nd_next+bells(ND)+'</div><div class="fabs"><div class="fab round">'+ic("plus",22,"var(--on-primary)")+'</div></div>')
empty=homehead("Không có chuông","Chủ Nhật 13/12 · Không có chương trình nào",arrows=False)+'<div class="body">'+START_BTN+'<div class="card" style="align-items:center;text-align:center;padding:28px 18px;margin-top:24px">'+ic("bell",40,"var(--ink-3)",1.6)+'<b class="h" style="font-size:17px">Hôm nay không có chuông nào</b><p class="sm mut">Không có khóa thiền nào đang chạy và chưa chọn Chế độ mặc định.</p><span class="btn out full">Chọn Chế độ mặc định</span><span class="btn out full">Thêm lịch khóa thiền</span></div></div>'
add("31a","Hôm nay khi không có chương trình nào","Mới: không có khóa thiền đang chạy và không chọn Chế độ mặc định thì không có chuông nào kêu. Màn Hôm nay báo rõ và có nút chọn nhanh. Nút Bắt đầu khóa thiền nằm ngay đầu màn như màn 31.",empty)
def wb(icon,text,btn): return f'<div class="warnc">{ic(icon,18,"var(--danger-ink)",2)}<span>{E(text)}</span><span class="wbtn">{btn}</span></div>'
allw=warn("Điện thoại đang hạn chế app. Chuông có thể kêu trễ hoặc không kêu.","Sửa ngay")
add("32","Cảnh báo trên màn Hôm nay","Dù máy chặn app vì lý do gì (tắt app để tiết kiệm pin, tắt quyền hẹn giờ chuông, không cho tự chạy khi bật máy), màn Hôm nay chỉ hiện một cảnh báo chung. Bấm Sửa ngay thì mở Khắc phục sự cố, ở đó liệt kê từng việc cần làm và nút sửa của từng việc. Không báo chuông bị lỡ, không báo mất kết nối loa. Giờ chỉnh tay, mất file nhạc, pin yếu chỉ xem trong Khắc phục sự cố.",homehead()+'<div class="body">'+allw+nextcard()+bells(BELLS,3,6)+'</div>')
add("33","Nhập mật khẩu quản trị","App đang có. Hiện khi sửa chương trình Khóa thiền, đổi ngày, dừng khóa, nhập file sao lưu.",top("Khoá 10 ngày",'back',f'<span class="ib">{ic("more")}</span>')+f'<div class="body">{dd}</div>'+scrim()+dialog('<h3>Nhập mật khẩu quản trị</h3><p class="sm mut">Sửa chương trình Khóa thiền cần mật khẩu quản trị.</p>'+field("Mật khẩu","••••••")+'<p class="xs mut">Mở khóa sửa trong 10 phút, không phải nhập lại.</p>'+btns("Hủy","Mở khóa")))
add("34","Đổi tên chương trình","App đang có.",ct+scrim()+dialog('<h3>Đổi tên chương trình</h3>'+field("Tên chương trình","Khóa 3 ngày")+btns("Hủy","Lưu")))
add("35","Nhân bản chương trình","App đang có. Bản sao giữ nguyên mọi ngày và chuông, sửa tiếp thành chương trình khác.",ct+scrim()+dialog('<h3>Nhân bản chương trình</h3><p class="sm mut">Tạo bản sao của Khóa 10 ngày, gồm 12 ngày và toàn bộ chuông.</p>'+field("Tên bản sao","Khóa 10 ngày (bản sao)")+btns("Hủy","Tạo bản sao")))
add("36","Xóa chương trình","App đang có. Không xóa được chương trình đang chạy hoặc đã xếp lịch.",ct+scrim()+dialog('<h3>Xóa chương trình Khóa 3 ngày?</h3><p class="sm mut">Xóa luôn 4 ngày và toàn bộ chuông trong chương trình. Không lấy lại được, trừ khi nhập lại file sao lưu.</p><div class="warnc">'+ic("warn",18,"var(--danger-ink)",2)+'<span>Chương trình này đang có 1 lịch (08/01 → 11/01). Lịch đó sẽ bị xóa theo.</span></div>'+btns("Không xóa","Xóa chương trình","danger")))
add("37","Nhập file sao lưu","App đang có. Nhập đè dữ liệu hiện có nên cần mật khẩu.",sl+scrim()+dialog('<h3>Nhập file sao lưu?</h3><p class="sm mut">File: VipassanaBell-2026-12-12.json · lưu lúc 00:00 12/12/2026</p><p class="sm">Toàn bộ chương trình, lịch khóa thiền, nhạc đã thêm và cài đặt trên máy sẽ được thay bằng nội dung trong file.</p>'+field("Mật khẩu quản trị","••••••")+btns("Hủy","Nhập file")),tall=True)
# ================= NHÓM C: tính năng em đề xuất thêm =================
GRP[0]='C'
add("38","Thêm nhạc chuông","Sau khi chọn file trên máy: đặt tên, nghe thử, xem thời lượng rồi lưu.",nc+scrim()+sheet('<h3>Thêm nhạc chuông</h3><div class="inp"><span class="lt"><b>bai-thien-03.mp3</b><small>Download · 44:50 · 41 MB</small></span>'+ic("play",18,"var(--accent)")+'</div>'+field("Tên hiển thị","Bài thiền 03")+'<p class="xs mut">App chép file vào bộ nhớ riêng, xóa file gốc trong Download chuông vẫn kêu.</p>'+btns("Hủy","Lưu")))
add("39","Lịch khóa thiền bị trùng","Hai khóa trùng ngày thì báo đỏ ngay dưới ngày và khóa nút Lưu.",top("Thêm lịch khóa thiền",'back')+'<div class="body">'+ \
 f'<div class="fl"><label>Chương trình chuông</label><div class="inp"><span class="lt"><b>Khóa 3 ngày</b><small>4 ngày · Khóa thiền</small></span>{ic("down",18,"var(--ink-2)",2)}</div></div>'+ \
 f'<div class="fl"><label>Ngày khai giảng (Ngày 0)</label><div class="inp err"><span><b>Thứ Bảy 23/01/2027</b></span>{ic("cal",18,"var(--danger)",2)}</div></div>'+ \
 '<div class="warnc">'+ic("warn",18,"var(--danger-ink)",2)+'<span>Trùng với Khóa 10 ngày (20/01 → 31/01/2027). Một lúc chỉ chạy được một khóa. Chọn ngày khác hoặc sửa lịch kia trước.</span></div><span class="btn primary full" style="opacity:.4">Lưu</span></div>')
sk_chips=lambda on: ''.join(f'<span class="chip{" on" if i==on else ""}">Ngày {i}</span>' for i in range(-1,12))
def batdau(on=0,extra='',err=False):
    w=('<div class="warnc">'+ic("warn",18,"var(--danger-ink)",2)+'<span>Trùng với Khóa 10 ngày đã xếp lịch (14/12 → 25/12/2026). Một lúc chỉ chạy được một khóa. Sửa hoặc xóa lịch kia trước.</span></div><span class="btn out full">Sửa lịch kia</span>') if err else ''
    return top("Bắt đầu khóa thiền",'back')+'<div class="body">'+ \
     f'<div class="fl"><label>Chương trình chuông</label><div class="inp"><span class="lt"><b>Khóa 10 ngày</b><small>13 ngày, từ Ngày -1 · Khóa thiền</small></span>{ic("down",18,"var(--ink-2)",2)}</div></div>'+ \
     f'<div class="fl"><label>Hôm nay là ngày nào của khóa</label></div><div class="chips g4">{sk_chips(on)}</div>'+ \
     '<p class="sm">Ngày bắt đầu khóa (Ngày 0): Chủ Nhật 13/12/2026, hôm nay.</p><p class="sm">Kết thúc: Thứ Năm 24/12/2026 (Ngày 11), sau chuông 06:30 Ăn sáng. Từ sáng hôm sau app về Chế độ mặc định: Ngày thường.</p><p class="sm mut">Chuông chạy luôn từ chuông kế tiếp hôm nay. Khóa cũng hiện trong Lịch khóa thiền như một lịch đã xếp.</p>'+ \
     w+f'<span class="btn primary full"{" style=\"opacity:.4\"" if err else ""}>Bắt đầu khóa</span>'+'</div>'+extra
add("47a","Bắt đầu khóa thiền ngay","Mới. Mở từ nút Bắt đầu khóa thiền trên màn Hôm nay khi đang chạy Chế độ mặc định. Chạy một khóa ngay mà không cần vào Lịch khóa thiền. Chọn chương trình, rồi chọn hôm nay là ngày nào của khóa (mặc định Ngày 0; chọn Ngày -1 thì ngày bắt đầu khóa là ngày mai). App tính ngày bắt đầu và ngày kết thúc. Chỉ liệt kê chương trình đã tích Khóa thiền.",batdau(0),tall=True)
add("47b","Xác nhận bắt đầu khóa","Mới. Bấm Bắt đầu khóa thì app hỏi lại một lần.",batdau(0,scrim()+dialog('<h3>Bắt đầu Khóa 10 ngày?</h3><p>Bắt đầu từ hôm nay, Chủ Nhật 13/12/2026. Hôm nay là <b>Ngày 0</b> của Khoá 10 ngày.</p><p class="sm mut">Chuông chạy theo Ngày 0 từ chuông kế tiếp. Chế độ mặc định tạm dừng đến hết khóa.</p>'+btns("Hủy","Bắt đầu"))))
add("47c","Bắt đầu khóa bị trùng lịch đã xếp","Mới. Nếu khóa sắp chạy trùng ngày với một lịch đã xếp thì báo đỏ, khóa nút Bắt đầu và có nút mở lịch kia để sửa.",batdau(0,err=True),tall=True)
def shade(*ns):
    out='<div class="shade"><div class="qs"><span>21:30</span><span>Chủ Nhật, 13/12</span></div>'
    for i,t,b,s_,a in ns:
        out+=f'<div class="notif"><div class="nh">{ic(i,16,"#C9D3F2",2)}<small>Vipassana Bell · {t}</small></div><b>{b}</b><small>{s_}</small>{f"<div class=na>{a}</div>" if a else ""}</div>'
    return out+'</div>'
add("41","Nhắc sạc pin trên thanh thông báo","Buổi tối pin dưới 30% mà chưa cắm sạc thì nhắc. Chuông bị lỡ không báo lên đây, chỉ ghi trong Lịch sử chuông.",'<div class="sb" style="background:#1A1D27;color:#E8EAF0"><span>21:30</span><span>▾ ▴ ▮</span></div>'+shade(("batt","bây giờ","Pin còn 22%, chưa cắm sạc","Cắm sạc để chuông 04:00 sáng mai không bị lỡ.",""),("bell","bây giờ","Chuông kế tiếp 21:00 · Đi nghỉ","Ngày 3 · Khóa 10 ngày","<span>Tạm tắt 1 giờ</span>")))
add("42","Ngày cuối khóa","Ngày cuối báo trước giờ khóa kết thúc và chương trình chạy từ sáng hôm sau.",homehead("Ngày 11 · Khóa 10 ngày","Thứ Sáu 25/12 · Ngày cuối")+'<div class="body"><div class="infoc">'+ic("cal",18,"var(--gold)",2)+'<span>Hôm nay là ngày cuối. Khóa kết thúc sau chuông 06:30 Ăn sáng. Từ sáng mai 26/12 app chạy Ngày thường.</span></div>'+bells([("04:00","Thức dậy","9 tiếng chuông",True,'past'),("04:20","Thiền chung","9 tiếng chuông",True,'past'),("06:30","Ăn sáng","3 tiếng chuông",True,'next')])+'<div class="lsep">Hết khóa · sáng mai bắt đầu Ngày thường</div></div>')
pin=top("Giữ app trên màn hình",'back')+'<div class="body"><p class="sm">Dùng khi để điện thoại ở hội trường: ghim app lên màn hình để không ai mở app khác hay vô tình tắt chuông. Chuông vẫn kêu bình thường.</p>'+sec("Cách ghim")+ \
 '<div class="note"><ul><li>Bật Ghim màn hình trong cài đặt của máy (nút bên dưới mở đúng chỗ).</li><li>Mở Vipassana Bell, vào màn ứng dụng gần đây, giữ biểu tượng app và chọn Ghim.</li><li>Muốn bỏ ghim: giữ đồng thời nút Quay lại và nút Gần đây, rồi nhập mã khóa của máy.</li></ul></div>'+ \
 '<span class="btn primary full">Mở cài đặt Ghim màn hình</span>'+lrow("Ghim màn hình","Đang tắt trên máy này",badge("Chưa bật","bad"))+'</div>'
add("43","Giữ app trên màn hình (Ghim màn hình)","Thay cho tính năng khóa màn hình đã bỏ: hướng dẫn và nút mở đúng chỗ cài đặt. Mở từ Cài đặt, mục Ghim màn hình.",pin)
bk=top("Khôi phục bản tự sao lưu",'back')+'<div class="body"><p class="sm mut">App kiểm tra lúc 0h mỗi ngày, chỉ lưu bản mới khi dữ liệu có thay đổi, và giữ 7 bản gần nhất. Chọn một bản để khôi phục; cần mật khẩu quản trị.</p>'+ \
 ''.join(lrow(d,s_,f'<span class="btn out xs">Khôi phục</span>') for d,s_ in [("13/12/2026 · 00:00","3 chương trình · 4 lịch · 28 nhạc"),("11/12/2026 · 00:00","3 chương trình · 3 lịch · 28 nhạc"),("10/12/2026 · 00:00","3 chương trình · 3 lịch · 27 nhạc"),("07/12/2026 · 00:00","2 chương trình · 3 lịch · 27 nhạc"),("03/12/2026 · 00:00","2 chương trình · 2 lịch · 26 nhạc"),("28/11/2026 · 00:00","2 chương trình · 2 lịch · 25 nhạc"),("20/11/2026 · 00:00","1 chương trình · 2 lịch · 25 nhạc")])+'</div>'
add("44","Khôi phục bản tự sao lưu","Chọn lại một trong 7 bản tự sao lưu ngay trong app, không cần tìm file. Ngày nào dữ liệu không đổi thì không có bản mới, nên các bản không liền ngày. Mở từ Cài đặt › Sao lưu và khôi phục.",bk)
ve=editbell("Sửa chuông","09:30","Thiền tự do",False)+scrim()+dialog('<h3>Chưa lưu thay đổi</h3><p class="mut sm">Chọn Lưu hoặc Hủy, app về màn Hôm nay ngay.</p>'+btns("Hủy","Lưu"))
add("45","Về nhanh màn Hôm nay","Mọi màn (trừ Hôm nay và Thiết lập ban đầu) có biểu tượng nhà ở góc trên, bấm một lần là về Hôm nay. Ở các màn mở từ menu ☰ (Lịch khóa thiền, Chương trình chuông, Cài đặt), bấm nút quay lại của điện thoại hoặc vuốt cạnh màn hình cũng về thẳng Hôm nay. Nếu đang sửa dở mà chưa lưu, app hỏi Lưu hay Hủy; chọn cái nào cũng về Hôm nay luôn.",ve)
mi_en=''.join('<div class="dv"></div>' if x is None else f'<div class="mi{" on" if x[2] else ""}">{ic(x[0],20,"var(--title)" if x[2] else "var(--ink-2)",2)}<span>{x[1]}</span></div>' for x in [('bell','Today',True),('pause','Pause bells',False),('cal','Course schedule',False),('list','Bell programs',False),None,('gear','Settings',False)])
en_home=homehead("Day 3 · 10-day course","Saturday, Dec 12 · Meditation course")+'<div class="body">'+bells([("04:00","Wake up","9 bells",True,'past'),("04:30","Morning meditation","3 bells",True,'past'),("06:30","Breakfast","1 bell",True,'past'),("08:00","Group sitting","3 bells",True,'past'),("09:00","Free meditation","1 bell",True,'next'),("11:00","Lunch","1 bell",True,''),("13:00","Free meditation","1 bell",True,'')]).replace('♪ ','♪ ')+'</div>'
en_menu=en_home+scrim()+f'<div class="drawer"><div class="dh"><div class="wheel"></div><b>Vipassana Bell</b></div>{mi_en}'+dset("Language",'<span>Tiếng Việt</span><span class="on">English</span>',"Theme",'<span class="on">Auto</span><span>Light</span><span>Dark</span>')+'</div>'
add("46","Bản tiếng Anh: Menu","Chọn English ở cuối menu thì mọi chữ trong app đổi sang tiếng Anh ngay. Tên chuông, tên chương trình do người dùng đặt giữ nguyên như đã gõ; 4 nhạc có sẵn và chương trình có sẵn đổi tên theo ngôn ngữ.",en_menu)
add("46a","Bản tiếng Anh: Today","Màn Hôm nay khi chọn English. Ngày tháng viết theo kiểu tiếng Anh.",en_home)

WHEEL=("<svg viewBox='0 0 100 100' xmlns='http://www.w3.org/2000/svg'><g fill='none' stroke='%23A8813A' stroke-width='5'><circle cx='50' cy='50' r='34'/><circle cx='50' cy='50' r='9'/>"
 +"".join(f"<line x1='50' y1='50' x2='{50+34*__import__('math').cos(i*0.7854):.1f}' y2='{50+34*__import__('math').sin(i*0.7854):.1f}'/>" for i in range(8))
 +"".join(f"<circle cx='{50+42*__import__('math').cos(i*0.7854):.1f}' cy='{50+42*__import__('math').sin(i*0.7854):.1f}' r='4' fill='%23A8813A'/>" for i in range(8))+"</g></svg>")
CSS=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'style.css')).read().replace('__WHEEL__',"url(\"data:image/svg+xml;utf8,"+WHEEL+"\")")
GN={'A':('Bộ 29 màn đã chọn, cộng Thiết lập ban đầu','Làm theo lựa chọn và danh sách sửa anh đã duyệt.'),'B':('Màn app đang có mà mockup cũ chưa vẽ','Vẽ lại theo cùng bộ màu và kiểu thẻ.'),'C':('Tính năng em đề xuất thêm','Các màn mới cho tính năng em thấy còn thiếu, để anh xem rồi quyết định có làm hay không.')}
def tile(n,t,no,h,tall,g):
    sbar='' if 'class="sb"' in h or 'class="shade"' in h else '<div class="sb"><span>13:42</span><span>▾ ▴ ▮</span></div>'
    return f'<section class="tile{" new" if g!="A" else ""}" id="m{n}"><div class="cap"><span class="no">{n}</span><div><b>{E(t)}</b><p>{E(no)}</p></div></div><div class="phone{" tall2" if tall==2 else (" tall" if tall else "")}"><div class="scr">{sbar}{h}</div></div></section>'
tiles=''
for g in 'ABC':
    tiles+=f'<h2 class="grp" id="g{g}">{GN[g][0]}<small>{GN[g][1]}</small></h2><main class="grid">'+''.join(tile(*x) for x in S if x[5]==g)+'</main>'
nav=''.join(f'<a href="#m{n}">{n}. {E(t)}</a>' for n,t,no,h,tall,g in S)
page=f'''<!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Mockup hoàn chỉnh Vipassana Bell</title><meta name="claude:search" content="Bộ mockup giao diện app Android Vipassana Bell, app chuông theo lịch khóa thiền. Mỗi ô là một màn hình điện thoại có số màn và ghi chú, xem được ở giao diện sáng và tối. Giống bản thiết kế màn hình app, wireframe hoặc UI mockup.">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;700&display=swap&subset=vietnamese"><style>{CSS}</style></head>
<body><header class="pg"><div><h1>Mockup hoàn chỉnh Vipassana Bell</h1><p>Phần 1: 29 màn theo lựa chọn ngày 13/12/2026 và màn Thiết lập ban đầu. Phần 2: màn app đang có mà mockup cũ chưa vẽ. Phần 3: tính năng em đề xuất thêm. Cùng một bộ màu, chữ và kiểu thẻ cho mọi màn. Bấm Sáng/Tối để xem cả hai giao diện.</p></div>
<div class="tg"><button id="bS" class="on" onclick="setD(0)">Sáng</button><button id="bT" onclick="setD(1)">Tối</button></div></header>
<nav class="toc">{nav}</nav>{tiles}
<footer class="pg2"><h2>Ngôn ngữ thiết kế dùng chung</h2><ul>
<li><b>Màu:</b> nền trắng, chữ và nút chính xanh navy, đề mục và điểm nhấn vàng đồng, nền thẻ be nhạt. Giao diện tối dùng nền xanh đêm, nút chính vàng đồng.</li>
<li><b>Chữ:</b> Roboto cho mọi chữ. Tiêu đề màn 22, giờ chuông 22 đậm vừa, đề mục 15 vàng đồng, chữ phụ 13 xám.</li>
<li><b>Thẻ:</b> mọi danh sách (chuông, ngày, chương trình) là thẻ bo tròn 14, cách nhau 8. Thẻ bấm mở được có mũi tên ›.</li>
<li><b>Nút:</b> nút chính hình viên thuốc màu navy; nút phụ viền navy; nút xóa, dừng viền hoặc nền đỏ. Nút nổi ở góc dưới phải ghi rõ việc làm (Thêm lịch mới, Tạo chương trình, Thêm nhạc chuông).</li>
<li><b>Bảng và hộp thoại:</b> bảng trượt từ dưới có vạch kéo, hộp thoại bo tròn 24, hai nút cuối: bên trái Hủy/Quay lại, bên phải việc chính.</li>
<li><b>Về Hôm nay:</b> biểu tượng nhà ở góc trên mọi màn; nút quay lại của điện thoại ở màn mở từ menu về thẳng Hôm nay.</li>
<li><b>Cảnh báo:</b> thẻ nền hồng nhạt, chữ đỏ đậm, luôn kèm nút sửa ngay.</li></ul></footer>
<script>function setD(d){{document.body.classList.toggle('dark',!!d);bS.classList.toggle('on',!d);bT.classList.toggle('on',!!d)}}document.querySelectorAll('.vs').forEach(function(sl){{var c=sl.closest('.xg'),lab=c&&c.querySelector('.vp');function mv(e){{var r=sl.getBoundingClientRect(),v=Math.round(Math.max(0,Math.min(1,(e.clientX-r.left)/r.width))*100);sl.firstChild.style.width=v+'%';sl.lastChild.style.left=v+'%';if(lab)lab.textContent=v+'%'}}sl.addEventListener('pointerdown',function(e){{sl.setPointerCapture(e.pointerId);mv(e);sl.onpointermove=mv}});sl.addEventListener('pointerup',function(){{sl.onpointermove=null}})}});</script></body></html>'''
open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'index.html'),'w').write(page)
print(len(S),len(page))
