# Bàn giao dự án (nhánh chính `main`, tiếp nối từ `ban-1.4`)

Kế hoạch: `ban-giao/KE-HOACH-v1.4.md` (quy tắc, 13 quyết định, phương án kỹ thuật, các bước nhỏ). Bản 1.4 làm sau bản 1.3.1 (`ban-giao/BAN-GIAO-v1.3.1.md`). Câu lệnh tiếp quản: `ban-giao/LENH-TIEP-TUC.md`.

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 01/01/2027, Lần 196)

**BẢN 2.0 (29/12/2026): đã phát hành chính thức (release v2.0, versionCode 155), web quản trị và máy chủ mới đã chạy. Viết tiếp từ 1.6d.** Kế hoạch: `KE-HOACH-v2.0.md`. Web quản trị viết lại theo Mẫu 118, app theo Mẫu 119. Tình trạng phát hành xem Lần 194 trở đi ở cuối file.

**NỀN MÃ:** mã trên `main` là bản 2.0, viết tiếp từ 1.6d (tag `v1.6d`). Bản sau làm tiếp từ `main`. Không lấy, không mở, không tham khảo mã 1.7, 1.7.1, 1.7.2-thu1, 1.7.2-thu2, kể cả trong lịch sử git; tính năng nào của các bản đó được yêu cầu lại thì viết mới. Mẫu 114, 115, 117 đã bỏ.

**TRẠNG THÁI 01/01/2027:** dự án còn đang phát triển, chưa triển khai thật. Cả 47 bài trong kho đang bật mã hóa, máy dưới 2.0 không tải được. 4 trong 8 lịch mẫu đã phát hành. Từ khi ra 2.0 chưa thấy lệnh điều khiển từ web nào chạy xong trên máy thật, cần chủ dự án thử.

**VIỆC TIẾP THEO (CHƯA CODE, CHỜ DUYỆT):** mục "Sau bản 2.0" ở cuối `KE-HOACH-BAN-SAU.md`. Bản app sau có versionCode từ 156. Mẫu mới đánh số từ 120.

**TÊN KHO:** chủ dự án đổi từ `app-chuong-vipassana` sang `vipassana-bell` (01/01/2027). GitHub tự chuyển link cũ sang tên mới; không tạo kho khác mang tên cũ.

*Từ đây xuống là ghi chép trước bản 2.0, để tra cứu.*

**ĐÃ PHÁT HÀNH BẢN 1.6d (26/12/2026) — NHÁNH LÀM VIỆC DUY NHẤT: `main`.**
- Release `v1.6d`, versionCode 150: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.6d
  - App chuông (`vn.chuongthien.app`, SHA-256 `50eab840…`, 13.432.045 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.6d/VipassanaBell-1.6d.apk
  - Bell Remote (`vn.vipassanabell.remote`, SHA-256 `06ad531a…`, 13.887.442 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.6d/BellRemote-1.6d.apk
- Các bản `v1.7`, `v1.7.1`, `v1.7.2-thu1`, `v1.7.2-thu2` đã thu hồi & xóa khỏi GitHub Releases và R2 theo quyết định của chủ dự án (do Google Play Protect chặn bản APK mới dựng ngoài CH Play; đã chứng minh bằng `1.7.2-thu2` dùng 100% mã `1.6d` vẫn bị báo đỏ). Mã app trên `main` hiện ở đúng mã `1.6d`; R2 `apk/latest.json` và `apk/remote/latest.json` đã trả về `1.6d`.
- **Nhánh & kho mã:** Đã gộp `ban-1.4` và `trang-web-bell` (`cloudflare/web/`) vào **`main`**, xóa sạch 19 nhánh thừa (kho chỉ còn 1 nhánh duy nhất `main`). `build.yml` chỉ dựng APK khi bấm tay; `kiem-thu.yml` chạy trên `main`. Đã chuẩn hóa tác giả commit trên `main` về duy nhất `KeyMagic24711` (xóa toàn bộ `Co-Authored-By`).
- Web quản trị đang chạy: `https://admin.nguyenanhviet.ap.vn` (Đợt 2, Mẫu 114). Trang giới thiệu: `bell.nguyenanhviet.ap.vn` (`cloudflare/web/`).

**Ủy quyền "Bản APK này sẽ là 1.6d" đã hết:** việc của bản sau phải hỏi chủ dự án trước khi sửa mã. Còn chờ chủ dự án: thử trên máy thật (mở Cài đặt, bộ màu Bầu trời, chuông trễ, Bell Remote); chuyển kho sang riêng tư. Bản sau có versionCode từ 155.

**ĐÃ PHÁT HÀNH CHÍNH THỨC BẢN 1.6b (25/12/2026).** Release `v1.6b` là Latest, versionCode 148, mã `278d696`: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.6b . Ủy quyền "đến khi ra file apk 1.6b" đã hết: việc của bản sau phải hỏi chủ dự án trước khi sửa mã. **Mọi việc cho bản sau gom ở `ban-giao/KE-HOACH-BAN-SAU.md`; chủ dự án duyệt xong mới được code.**

**ĐÃ PHÁT HÀNH CHÍNH THỨC BẢN 1.6a (25/12/2026).** Release `v1.6a` là Latest: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.6a
- `VipassanaBell-1.6a.apk` (`vn.chuongthien.app`, versionCode 147, 13.198.781 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.6a/VipassanaBell-1.6a.apk
- `BellRemote-1.6a.apk` (`vn.vipassanabell.remote`, versionCode 147, 13.489.002 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.6a/BellRemote-1.6a.apk

Cùng chứng chỉ ký với 1.5, cài đè được. Kênh cập nhật của cả hai app đã lên 147.

**Còn chờ chủ dự án:** chuyển kho sang riêng tư (Bước 10 trong `KE-HOACH-v1.6.md`); cài thử trên máy thật; xem các màn chưa có mẫu ghi ở Lần 25. Bản sau phải có versionCode từ 148.

Đọc theo thứ tự: `KE-HOACH-v1.6.md`, `ban-1.6/THAY-DOI-GIAO-DIEN.md`, `ban-1.6/mockup/README.md`, rồi các mục Lần 22 đến 80 ở cuối file này.

Các bản trước:


**ĐÃ PHÁT HÀNH CHÍNH THỨC BẢN 1.5 (24/12/2026): Giao diện mới "Chánh Điện" cho cả App chuông và Bell Remote.** Release `v1.5` là Latest: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.5
- `VipassanaBell-1.5.apk` (`vn.chuongthien.app`, versionCode 146, 12.671.461 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.5/VipassanaBell-1.5.apk
- `BellRemote-1.5.apk` (`vn.vipassanabell.remote`, versionCode 146, 12.823.681 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.5/BellRemote-1.5.apk

Cả hai file cùng chứng chỉ ký cố định với 1.3.1 / 1.4 / 1.4.1 nên cài đè trực tiếp không mất dữ liệu; các kênh cập nhật trong app (`apk/`, `apk/remote/` và kênh thử) đã cập nhật sang bản `1.5`.

**Ủy quyền đã hết:** mọi việc tiếp theo phải chờ chủ dự án duyệt. Chi tiết ở mục "Lần 18" và "Lần 19".

**Lần 13 (chưa phát hành):** chủ dự án báo (nguyên văn): "Remote khi bân vào phiên bản thì hiện nổi Nhuế nút bấm rễ bị lộ cửa vào nhé. Hãy xem và điều chỉnh lại. Thêm nueax thì nên để phiên bản căn giwuax". Đã sửa trên `ban-1.4`, Kiểm thử xanh (run 50554638381); chờ chủ dự án bảo có ra bản 1.4.2 không. Chưa có lệnh phát hành thì KHÔNG dựng.

**Lần 14:** thêm skill `ui-ux-pro-max` (tra cứu thiết kế giao diện, có phần Jetpack Compose) vào `.claude/skills/` theo yêu cầu chủ dự án (nguyên văn): "đưa vào cả 2 nhé". Không đổi mã app.

**Lần 15 (chỉ tài liệu):** 2 bộ giao diện mới cho cả 2 app, chưa duyệt, chưa code: "Rêu và Đá" và "Bình Minh" ở `ban-giao/mockup-giao-dien-moi/` (đọc README.md trong đó trước). **Lần 16:** chỉ thiết kế lại giao diện theo đúng mã đang có, không thêm tính năng; README liệt kê 6 chỗ mockup vẽ vượt mã phải bỏ. **Lần 17:** làm app chuông trước; Bell Remote chưa làm gì, giữ nguyên.

**Đang chờ chủ dự án quyết (chưa làm gì):** chọn bộ giao diện nào (hoặc gộp), có đổi icon theo bộ đó không (thay cho câu hỏi icon phương án 1 hay 2 ở Lần 14); máy ảo test hiện trong Bell Remote; các đề xuất cải thiện (chi tiết ở Lần 14). Chủ dự án dặn (nguyên văn): "Chưa code vội đợt nói hết đã".


**ĐÃ PHÁT HÀNH BẢN 1.4.1 (19/12/2026): icon mới cho 2 app.** Release `v1.4.1` là Latest: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.4.1
- `VipassanaBell-1.4.1.apk` (versionCode 145): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.4.1/VipassanaBell-1.4.1.apk
- `BellRemote-1.4.1.apk` (versionCode 145): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.4.1/BellRemote-1.4.1.apk

**Ủy quyền đã hết:** mọi việc tiếp theo phải chờ chủ dự án duyệt. Chi tiết ở mục "Lần 12".

Ghi chép lúc làm 1.4.1: Chủ dự án gửi mẫu icon, AI làm ảnh xem trước, chủ dự án duyệt (nguyên văn): "OK duyệt mẫu này làm luôn bản 1.4.1 chính thức luôn nhé". Chỉ đổi icon, không đổi dữ liệu hay giao diện; làm tiếp trên nhánh `ban-1.4`. Không làm bản thử (chủ dự án bảo ra thẳng bản chính thức). Ra xong 1.4.1: gửi 2 link rồi DỪNG.

**Việc tiếp theo:** KHÔNG có. Chờ chủ dự án; trước mọi việc phải hỏi.

Phần dưới là tình trạng lúc ra bản 1.4, giữ để tra cứu.


**ĐÃ PHÁT HÀNH BẢN 1.4 (19/12/2026).** Release `v1.4` là Latest: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.4, có 2 file:
- `VipassanaBell-1.4.apk` (app chuông, `vn.chuongthien.app`, versionCode 144): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.4/VipassanaBell-1.4.apk
- `BellRemote-1.4.apk` (Bell Remote, `vn.vipassanabell.remote`, versionCode 144): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.4/BellRemote-1.4.apk

Cả hai cùng chứng chỉ ký với 1.3.1. Kênh cập nhật `apk/`, `apk/remote/` (và kênh thử) đã báo 144. Xong Bước 0 đến 9 của kế hoạch. **Ủy quyền đã hết:** mọi việc tiếp theo (sửa lỗi 1.4, tính năng mới) phải chờ chủ dự án duyệt. Chi tiết ở mục "Lần 10".

Phần dưới là ghi chép lúc đang làm, giữ để tra cứu.

**ĐÃ LÀM XONG (ghi chép cũ).** Sau Lần 2 chủ dự án tạm dừng và hỏi: "Tạm dừng. Có nên để máy chủ điều khainr mọi máy không?". AI nêu 3 cách (A: máy chủ điều khiển mọi máy, không chặn được; B: như A nhưng Quản trị máy chuông có công tắc "Cho phép điều khiển từ xa" mặc định BẬT, tắt được từng máy; C: công tắc mặc định TẮT). Chủ dự án trả lời (nguyên văn): "Phương án B nhé". Đã ghi vào quyết định 4 (Lần 3).

**Ủy quyền toàn bộ.** Chủ dự án ra lệnh ngày 19/12/2026 (nguyên văn):

```
Duyệt đề xuất cuae AI nhưng không làm bản 1.5 mà chỉ làm 1 bản 1.4 thôi.
Duyệt toàn quyền để làm ra 2 file APK, bản 1.5 và APK remote.
Xem ngay ngưoif dùng cần làm gì không thì báo ngưoif dùng làm luôn còn lại vạn thực hiện và thiết kế kê shaohcj từng bước mokyj để đảm báo ra app kiểm thứ không trồng nhau không lỗi
```

Hiểu là (AI đã báo lại chủ dự án): "bản 1.5" ở dòng 2 là gõ nhầm, chỉ có **một bản 1.4** ra **2 APK**: app chuông 1.4 và Bell Remote 1.4. Các đề xuất ở mục 5b của kế hoạch được duyệt, trừ việc chia 2 bản. (Công tắc "Cho phép điều khiển từ xa" của đề xuất 5b.4 đã bỏ ở Lần 2, xem dưới.) AI tự duyệt mọi việc (kế hoạch, mockup, câu chữ, lời hướng dẫn, mã, triển khai Worker, bản thử, bản 1.4 chính thức). Như ủy quyền bản 1.3.1: **ra xong bản 1.4 thì DỪNG**, gửi link 2 APK, từ đó hỏi chủ dự án trước mọi việc.

Chốt lại cùng ngày (Lần 2, nguyên văn):

```
Ghi nhận lại nhé. Máy chủ có thể điều khiển mọi máy, kể cả máy kia có đồng ý hay không
```
```
Đang làm theo hướng này phải không?
```

AI trả lời đúng: máy chủ thấy và điều khiển mọi máy chuông cài bản 1.4 có mạng, máy chuông không chặn được; bỏ công tắc "Cho phép điều khiển từ xa". (Sau đó chủ dự án chọn phương án B: có công tắc, mặc định bật; xem trên.) Máy phụ vẫn phải ghép bằng mã/QR và được máy chuông bấm "Cho phép"; máy chuông gỡ được máy phụ.

**Việc chủ dự án cần làm:** cài `VipassanaBell-1.4.apk` lên các máy chuông (máy đang có 1.3.1 hoặc bản thử sẽ tự báo có bản mới) và `BellRemote-1.4.apk` lên điện thoại; trên Bell Remote chạm 10 lần dòng Phiên bản, nhập mã chủ; dùng thử rồi báo lỗi nếu có.

**Đã xong:** Lần 1 gộp 1.3.1 và kế hoạch chi tiết; Lần 2 mockup, câu chữ; Lần 3 Worker điều khiển từ xa (`cloudflare/worker/src/remote.js`, 26 test) đã triển khai lên Cloudflare, gắn D1 `DB`, giữ đủ binding cũ, API FCM bật; Lần 4 hai flavor (`chuong`, `remote`) và 2 workflow ra 2 APK, Bell Remote có khung; Lần 5 dữ liệu riêng theo từng máy trong Bell Remote (`Store`) và lớp tác động (`Effects`); Lần 6a máy chuông nhận điều khiển (đăng ký, báo trạng thái, gửi gói, nhận lệnh, áp dụng gói, FCM, hỏi 15 phút); Lần 6b màn Quản trị › Điều khiển từ xa (R7, R7b); Lần 7 Bell Remote dùng được: danh sách máy (R1), kích hoạt máy chủ (R4), thêm máy bằng mã (R3), một máy với lệnh nhanh (R2), sửa toàn quyền qua các màn app chuông rồi gửi cả gói, Cài đặt (R5); Lần 8 quét QR, Quản trị từ xa, cập nhật từ xa, nút Phát thử trên Bell Remote cho máy chuông phát; Lần 9a gửi chương trình sang máy khác (R6), nhạc tự thêm gửi từ xa, khóa Bell Remote bằng mật khẩu; Lần 9b, 9c hướng dẫn mục 6 Điều khiển từ xa và sửa test; Lần 9d bản thử `1.4-thu2`.

**Việc tiếp theo:** KHÔNG có. Chờ chủ dự án báo kết quả dùng thử hoặc ra lệnh mới; trước mọi việc phải hỏi.

**Kiểm thử:** xem mục "Lần" mới nhất.

**Nguyên văn trao đổi (19/12/2026, theo thứ tự):**

```
Kế hoạch bản 1.4 là như sau.

máy chuông sẽ đưuọc điều kheienr cài đặt từ xa từ 1 máy ddienj thoại khác.

Ví dụ 1 máy ở aunr trị sẽ hiện 1 mã máy chỉ sẽ nhập mã của may đó thì diểu khiển được máy từ xa này.

haojc kiểu dạn hiện QR máy chủ quate QR thì điều kahrn được

đây chỉ là ý tưởng về việc kết nối thôi.

Nhưng sẽ có 1 máy là chủ toàn bộ các máy đang cài.

có quyền diều kheien mọi máy .

còn các máy kahcs vơi snhau thì gheo snois như trên .

ĐÓ là ý tưởng hay nếu giải pahps haowjc kết hoạch nhé
```

```
tôi muoeoen sngay lập tức ấy thế có pahir cân firebase cảu google không
```

```
chọn cachs Firebase đi cho nhanh vì cũng khoogn có máy huawei đâu.

Và toi muốn có 1 apk app máy chủ ấy. apk đó sẽ vào và xem ddwoucj ds máy bấm vào thì hiện và điều kheienr cài đặt máy như là đang cầm máy ấy.

Có thể khoogn cần cùng giao diện cùng được
 gairn lwucj nwhuxng cái thông abso các thữ cái a nỳ chỉ là để thao tác tính nwag thôi hay ntn đó abwnj xem xét pwhuogna ns có cần tạo 1 apk riêng không?
```

```
1 máy chru sẽ diều khển aoij máy akmf saodder ích haojt máy chr mày và các máy con sẽ khoogn gwor dduojc máy chủ mặc ddihj này không hiện thoogn tinmays chru mạc định mày sẽ chủ gỡ đưuọc máy ddieur kheirn tự thêm thôi.

Mặc định máy chủ sẽ tự điều khiển  hya afl cho máy con quyền tắt bật ddieuf kheienr.

Vì toi là quản trị cuối cùng toàn qyê f vê fpahnf chuông ấy
```

```
1. Lịch sử nên ghi nhé.
2. Interner thường thì uxngc sẽ có inertnet nhé.
3. Phạm vị máy chủ sẽ toàn uyền nhé.
4. Máy điều khiển phụ toàn uyền hết như máy chủ - chri là ahrt ự kết nối thôi
5. APP máy chỉ có thể baaj MK ahojc khoogn ngwuoif dùng tùy chọn
6. tên gì tiếng anh nehs
7. ok có chép được nhé.

Ví dụ mã máy chủ có đơn giản không?

và kiển để đặt nó là máy chủ khi cài app điều kheienr ấy thì không hỏi lần cài đầu tiền mà vào chọn 10 lần ở phiên bản để nhập code máy chri ấy. kiểu vậy
```

```
OK tọa kế haojc nahnhs mưới 1.4 nhé

tên app chủ là Bell Remote nhé khoogn dài quá lại khog hiện hết tên máy.

Cái này thì tọa 1 dự án khắc pahir không?
```

Hiểu là:
1. Máy chuông được điều khiển và cài đặt từ xa từ điện thoại khác, ghép bằng mã máy hoặc QR.
2. Muốn nhận lệnh ngay lập tức; chọn Firebase (không có máy Huawei).
3. Có một app riêng cho máy điều khiển, tên **Bell Remote**: xem danh sách máy, bấm vào một máy thì điều khiển như đang cầm máy đó; bỏ những phần chỉ cần cho máy reo chuông (thông báo, quyền…). Chung kho mã với app chuông, không tạo dự án riêng.
4. Một máy chủ duy nhất, mặc định điều khiển mọi máy; máy con không gỡ, không tắt được máy chủ và không thấy thông tin máy chủ, vì chủ dự án là người quản trị cuối cùng, toàn quyền phần chuông. Máy con chỉ gỡ được máy điều khiển phụ do nó tự thêm.
5. Trả lời 7 câu: (1) Lịch sử máy chuông có ghi; (2) các máy thường có Internet; (3) máy chủ toàn quyền; (4) máy phụ toàn quyền như máy chủ, chỉ khác là phải tự ghép; (5) Bell Remote có thể bật mật khẩu hay không, tùy người dùng; (6) tên tiếng Anh, chốt "Bell Remote"; (7) có chép chương trình giữa các máy.
6. Mã chủ: không nên quá đơn giản (từ 10 ký tự, dễ nhớ), Cloudflare chặn khi nhập sai nhiều lần. Kích hoạt máy chủ không hỏi lúc cài, mà chạm 10 lần dòng Phiên bản trong Bell Remote rồi nhập mã.
7. Đề xuất AI nêu trong trao đổi và chủ dự án không phản đối: mã ghép dùng một lần, hết hạn 10 phút, máy chuông xác nhận; máy chủ thấy và gỡ được máy phụ; Lịch sử ghi "Đã đổi từ xa" không nêu tên máy; không hiện thông báo khi đổi từ xa; khóa mật khẩu Bell Remote mặc định tắt; cài cập nhật và cấp quyền hệ thống vẫn cần người bấm trên máy chuông (giới hạn của Android).

**Đã chuẩn bị sẵn (19/12/2026, Lần 0b):** dự án Firebase 2 app, secret GitHub `GOOGLE_SERVICES_JSON`, secret Cloudflare `FCM_SERVICE_ACCOUNT` và `MASTER_KEY_SHA256`, D1 `vipassana-bell-remote` (trống, chưa gắn Worker). Mã gói Bell Remote: `vn.vipassanabell.remote`. Chi tiết và việc phải kiểm lại trước Bước 3: `ban-1.4/BAN-GIAO-CHUAN-BI-v1.4.md`.

**Việc tiếp theo:** ô [ ] đầu tiên ở mục 5 của kế hoạch (chờ 1.3.1 phát hành và lệnh "tiến hành").

## Lần 0, 19/12/2026: tạo nhánh, ghi kế hoạch (không đổi mã)

- Tạo nhánh `ban-1.4` từ nhánh `ban-1.3.1` (mới có tài liệu, mã vẫn là tag `v1.3`).
- Thêm `KE-HOACH-v1.4.md` và file này.
- Đẩy riêng tài liệu theo yêu cầu "tạo kế hoạch nhánh mới 1.4" (ngoại lệ của quy tắc "không đẩy riêng phần ghi bàn giao").
- Kiểm thử của lần đẩy này chạy trên mã v1.3 nguyên trạng. Kết quả ghi ở lần đẩy sau.

## Lần 0b, 19/12/2026: chuẩn bị Firebase và Cloudflare (chỉ tài liệu, không đổi mã)

- Chủ dự án yêu cầu chuẩn bị điều kiện cho 1.4 trước, chưa viết mã. Làm Bước 2 trước Bước 1.
- Thêm `ban-1.4/CHUAN-BI-FIREBASE-CLOUDFLARE.md` (hướng dẫn từng bước) và `ban-1.4/BAN-GIAO-CHUAN-BI-v1.4.md` (tình trạng, sự cố, việc phải kiểm lại).
- Chủ dự án tự tạo Firebase và các secret. AI kiểm tên binding Worker và D1 qua Cloudflare, tên secret GitHub qua ảnh chụp; không đọc giá trị.
- Chỉ đổi tài liệu trong `ban-giao/`, Kiểm thử không chạy.

## Lần 0c, 19/12/2026: tạm hoãn; giữ Cloudflare; không sao lưu trước khi áp dụng (chỉ tài liệu)

**Nguyên văn (19/12/2026, theo thứ tự):**

```
Tạm hoãn bản 1.4
```

```
Tiếp tục nói đến bản 1.4 nếu chuyển như file sao luuw thì đâu cần cloudflare đâu và nó cjngx không đáp ứng đưocj thao tác sửa ngay lập tức
```

```
Ủa vậy dùng Claude Hay firrw base OK hơn không sét đến việc các mã khoá hiện đã có sẵn
```

```
OK vậy giữ Cloudflare, ghi vào kế hoạch 1.4 nhé.

Xem đến việc phải sao lưu bản cũ rồi mới bạn bản của máy chủ khuên sapp không cập nhật ngày hạoc không lưu bản cũ thì không cập nhật tôi nghĩ không cần thiết
```

Hiểu là: (1) tạm hoãn bản 1.4; (2) AI giải thích "gửi như file sao lưu" chỉ là dạng dữ liệu, vẫn gửi tự động trong vài giây qua Cloudflare và FCM; (3) "Claude" trong câu hỏi là Cloudflare: so Cloudflare với toàn bộ Firebase (Firestore), không tính khóa đã có; (4) chốt giữ Cloudflare; bỏ quy định máy chuông phải sao lưu bản cũ trước khi nhận bản từ máy chủ (và không lưu được thì không cập nhật).

**Đã ghi vào `KE-HOACH-v1.4.md`:** quyết định 13 (giữ Cloudflare, lý do); sửa quyết định 7, phần phương án kỹ thuật, Bước 5 và phần kiểm thử theo việc bỏ sao lưu trước khi áp dụng; mục 5b (đề xuất của AI chưa duyệt); ô tiến độ "Tạm hoãn".

Chỉ đổi tài liệu trong `ban-giao/`, Kiểm thử không chạy.

## Lần 1, 19/12/2026: ủy quyền làm bản 1.4; gộp 1.3.1; kế hoạch chi tiết

- Chủ dự án duyệt đề xuất mục 5b (trừ chia bản 1.5) và ủy quyền làm hết bản 1.4 ra 2 APK (nguyên văn ở "Đang ở đâu").
- Gộp nhánh `ban-1.3.1` cuối (65353e3, đúng mã của release `v1.3.1`) vào `ban-1.4`, không xung đột.
- Kiểm tài nguyên Cloudflare qua API: Worker `vipassana-bell-api` có binding `APK_KEY_SHA256`, `BUCKET`, `FCM_SERVICE_ACCOUNT` (secret), `MASTER_KEY_SHA256` (secret), `PROGRAM_KEY_SHA256`; D1 `vipassana-bell-remote` có, 0 bảng, chưa gắn vào Worker.
- Viết lại `KE-HOACH-v1.4.md`: bỏ tạm hoãn; quyết định 4 thành công tắc; 10, 11 làm trong 1.4; mục 4 phương án kỹ thuật (2 flavor trong `:app`, Firebase không dùng plugin google-services, lớp đánh thức, bảng D1 và đường `/v1/remote/`, dữ liệu theo máy, lớp tác động, gửi cả gói, kênh cập nhật); mục 5 các bước nhỏ, 7 nguyên tắc chống trùng, lỗi.
- Kiểm thử: chạy do có mã 1.3.1 gộp vào; kết quả ghi ở lần sau.

## Lần 2, 19/12/2026: mockup, câu chữ; máy chủ điều khiển mọi máy (chỉ tài liệu)

- Mockup `ban-giao/mockup-v1.4/mockup-1.4.html` + `.png` (R1–R8, biểu tượng Bell Remote), câu chữ `cau-chu-v1.4.md`. AI tự duyệt theo ủy quyền.
- Chủ dự án chốt lại: máy chủ điều khiển mọi máy, máy chuông có đồng ý hay không (nguyên văn ở "Đang ở đâu"). Bỏ công tắc "Cho phép điều khiển từ xa": sửa quyết định 4, mục 4, mục 5, 5b của kế hoạch, mockup R7 và câu chữ.
- Kiểm thử của Lần 1 (gộp mã 1.3.1): ghi ở dưới khi có kết quả. Lần 2 chỉ đổi tài liệu nên không chạy.

## Lần 3, 19/12/2026: Worker điều khiển từ xa, triển khai; chủ dự án chọn phương án B

- Chủ dự án chọn phương án B cho quyết định 4 (nguyên văn ở "Đang ở đâu"): máy chủ điều khiển mọi máy không cần ghép; Quản trị máy chuông có công tắc "Cho phép điều khiển từ xa" mặc định bật. Đã sửa kế hoạch, mockup R7, câu chữ.
- `cloudflare/worker/src/remote.js` (mới) và `index.js` (thêm nhánh `/v1/remote/`, 2 kênh APK `remote` → `apk/remote/`, `remote-test` → `apk/remote/test/`, tên `BellRemote-<phiên bản>.apk`; 2 câu báo lỗi đổi từ chuỗi mẫu sang cộng chuỗi, nội dung như cũ). Bảng D1 tự tạo lúc chạy (`CREATE TABLE IF NOT EXISTS`).
- Test `cloudflare/worker/test/remote.test.mjs` (D1 giả bằng `node:sqlite`, FCM giả có ký JWT thật): 14 test mới, 12 test cũ giữ nguyên, 26/26 xanh ở máy AI (chạy 5 lần liền).
- **Triển khai** (19/12/2026) bằng API Cloudflare (connector): trước khi tải lên, kiểm mã đang chạy trùng đúng `index.js` của commit trước (SHA-256 4ed13508…); bản tải lên được kiểm SHA-256 khớp file trong kho (`index.js` 1e69efd8…, `remote.js` 532ac2e8…), không khớp thì không tải. Metadata: `main_module` index.js, `compatibility_date` 2025-11-01, binding mới `d1:DB` (uuid ff728a69-…), `keep_bindings` plain_text, secret_text, r2_bucket. Đọc lại binding sau khi triển khai: APK_KEY_SHA256, BUCKET, DB, FCM_SERVICE_ACCOUNT, MASTER_KEY_SHA256, PROGRAM_KEY_SHA256 (đủ).
- Cách triển khai lần sau: dán mã vào `String.raw` trong lệnh gọi API, nên mã Worker **không được có dấu ` và chuỗi ${** (có test giữ). Máy AI không gọi thẳng được `api.nguyenanhviet.ap.vn` (mạng chặn); kiểm Worker thật qua job "Test Worker Cloudflare" của Kiểm thử.
- Kiểm thử: thêm bước gọi `/v1/remote/ping` và `/v1/remote/fcm-check` (khóa APK) trên Worker thật; FCM chưa bật thì chỉ cảnh báo. `.gitignore` thêm `google-services.json`.
- Kiểm thử Lần 1 (run 50515602945): xanh cả 3 job. Kiểm thử Lần 3 (run 50517527360): job Worker xanh, log in `remote/ping {"ok":true,"proto":1}` và `fcm-check {"fcm":"on","code":400}` (API FCM đã bật, khóa tài khoản dịch vụ đúng); job máy ảo xanh; job dựng, lint, unit test xanh. Cả 3 job xanh.

## Lần 4, 19/12/2026: hai flavor, workflow ra 2 APK, khung Bell Remote

- `app/build.gradle.kts`: flavor `chuong` (mã gói `vn.chuongthien.app`, như cũ) và `remote` (`vn.vipassanabell.remote`), `BuildConfig.REMOTE`; đọc `google-services.json` (đường dẫn ở biến `GOOGLE_SERVICES_JSON_PATH`, mặc định `app/google-services.json`, không có file thì để trống) ra `FB_APP_ID`, `FB_API_KEY`, `FB_PROJECT_ID`, `FB_SENDER_ID` theo mã gói; thêm `firebase-messaging` (BoM 33.7.0); lọc unit test: `testRemote…` chỉ chạy gói `vn.chuongthien.app.remote`, `testChuong…` chạy mọi test khác như cũ.
- Manifest chính: gỡ `FirebaseInitProvider` (app tự khởi tạo Firebase ở Bước 6), tắt tự lấy token và thống kê. `app/src/remote/AndroidManifest.xml`: gỡ mọi quyền và thành phần chuông, `RemoteActivity` là màn mở app duy nhất. Tên "Bell Remote", biểu tượng nền kem, chuông xanh đậm, sóng vàng.
- `App.kt`: Bell Remote dừng sau `Lang.load` (không tạo kênh thông báo, không hẹn chuông). `Updater`: Bell Remote đọc `apk/remote/` hoặc `apk/remote/test/`, chỉ nhận file `BellRemote-*.apk`; app chuông không đổi.
- Kiểm thử: `assembleChuongDebug assembleRemoteDebug lintChuongDebug testChuongDebugUnitTest testRemoteDebugUnitTest`, máy ảo chạy `connectedChuongDebugAndroidTest`, tải lên 2 APK debug. Chưa chạy lint Bell Remote (lý do ở kế hoạch, Bước 4 mục 4).
- Dựng APK: bước "Cấu hình Firebase" ghi secret `GOOGLE_SERVICES_JSON` ra thư mục tạm, kiểm đủ 2 mã gói (thiếu thì dừng); `assembleChuongRelease assembleRemoteRelease`; đổi tên `VipassanaBell-<v>.apk` và `BellRemote-<v>.apk`; kiểm hai APK cùng chứng chỉ và đúng mã gói; release kèm 2 file; Bell Remote lên kênh riêng `remote-test` (bản thử) hoặc `remote remote-test` (chính thức) với `latest.json` riêng.
- Test mới: `RemoteAppTest` (5 test, chạy trong `testRemoteDebugUnitTest`), `UpdaterTest.bellAppIgnoresRemoteChannel`, `WorkflowTest` thêm 2 test. Không tắt, không sửa test cũ.
- Kiểm thử Lần 4 (run 50518511507): xanh cả 3 job; log có `RemoteAppTest > … STARTED` trong `testRemoteDebugUnitTest` (test Bell Remote chạy thật).

## Lần 5, 19/12/2026: dữ liệu riêng theo từng máy (Bell Remote), lớp tác động

- `data/Store.kt` (mới): app chuông luôn dùng `chuong.db` và cài đặt `chuong` (như mọi bản trước; gọi `select`/`forget` thì báo lỗi). Bell Remote dùng `dev-<id>.db` và cài đặt `dev-<id>` của máy đang chọn, `dev-none` khi chưa chọn; `select` đóng bản đang mở (`AppDb.closeCurrent`), `forget` xóa bản của một máy. Id phải đúng 16 ký tự hex (chặn tên file lạ).
- `AppDb.get` mở `Store.dbName()`, `Prefs` mở `Store.prefsName()`: mọi màn dùng chung tự theo máy đang chọn, app chuông không đổi gì.
- Lớp tác động (`Effects` trong `Store.kt`): `Scheduler.reschedule` trên Bell Remote không hẹn báo thức, không ghi chuông lỡ, chỉ đánh dấu `Prefs.remoteDirtyAt` của máy đang chọn và báo qua `Effects.changed`. Máy chuông vẫn như cũ (thêm đúng một dòng `if (BuildConfig.REMOTE)` ở đầu hàm). Phát thử, hỏi mật khẩu, xin quyền trên Bell Remote làm ở Bước 7 cùng các màn.
- Test: `StoreTest` (app chuông: tên file giữ nguyên, không đổi được, `Effects` không làm gì), `remote/StoreRemoteTest` (2 máy 2 bản dữ liệu và cài đặt riêng, sửa không đặt báo thức và chỉ đánh dấu đúng máy, chưa chọn máy thì không đánh dấu, `forget` chỉ xóa máy đó, id lạ bị từ chối).
- Kiểm thử Lần 5 (run 50519668773): xanh cả 3 job.

## Lần 6a, 19/12/2026: máy chuông nhận điều khiển (chưa có giao diện)

- `tuxa/Link.kt`: gọi `/v1/remote/` của Worker; lỗi mạng trả mã 0, không ném lỗi.
- `tuxa/BellLink.kt` (chỉ chạy trên app chuông): cài đặt riêng `tuxa` (id, khóa, công tắc mặc định bật, số hiệu và dấu gói, tên máy). `sync`: đăng ký nếu chưa có; báo phiên bản, giao thức, token FCM, trạng thái (chuông kế tiếp, tạm tắt, đang kêu, âm lượng, pin); gửi gói khi dữ liệu đổi (số hiệu tăng); lấy hàng lệnh và làm lần lượt: `apply`, `stop`, `pause` (`until`), `resume`, `volume` (`pct` 5–100), `test_bell`, `admin` (mật khẩu, hỏi mật khẩu, việc cần mật khẩu), `backup_now`, `status`; lệnh lạ trả lỗi `unsupported` (`update` làm ở Bước 7/8). Công tắc tắt: báo Worker một lần (`enabled:false`), không lấy lệnh. Worker trả 401 (máy chủ đã xóa máy): quên id, lần sau đăng ký lại.
- `apply`: đang reo thì để lệnh chờ (hẹn hỏi lại sau 1 phút). Dữ liệu trên máy khác gói đã gửi (vừa sửa tại chỗ) hoặc `baseRev` khác số hiệu hiện tại: từ chối (`conflict`), gửi gói mới. Áp dụng bằng `Backup.applySnapshot`: thay chương trình, chuông, khóa, danh sách nhạc; giữ vị trí phát, Lịch sử, file nhạc, cài đặt riêng (`DEVICE_PREFS` + `askPassword`), mật khẩu. Rồi hẹn lại chuông, ghi Lịch sử trạng thái `remote` ("Đã đổi từ xa", R8), gửi gói mới.
- `Backup`: tách đoạn chép bảng thành `insertTables` (khôi phục dùng y như cũ); thêm `snapshot` (bảng trừ vị trí phát, cài đặt chung), `snapshotHash`, `pack`/`unpack` (gzip + base64), `applySnapshot`.
- `tuxa/Wake.kt`: khởi tạo Firebase từ `BuildConfig.FB_*` (không có thì bỏ qua), lấy token; việc nền `dieu-khien-tu-xa` mỗi 15 phút (cần mạng) và `dieu-khien-tu-xa-ngay` (tin FCM, mở app, sửa tại chỗ sau 10 giây); `WakeService` nhận tin FCM. Không dùng việc expedited (Android dưới 12 đòi thông báo riêng).
- `App.kt`: khởi tạo Firebase (cả hai app); app chuông hẹn việc nền và hỏi ngay lúc mở. `Scheduler.reschedule` chế độ EDITED (app chuông) hẹn gửi gói sau 10 giây; Bell Remote vẫn dừng ở đầu hàm như Lần 5.
- Lịch sử: nhãn "Đã đổi từ xa" / "Changed remotely" cho trạng thái `remote`.
- Test `TuXaBellTest` (Worker giả trên FakeServer, 7 test): đăng ký, báo, gửi gói một lần; áp dụng giữ âm lượng, vị trí phát, ghi Lịch sử, gửi gói số hiệu 2; sửa tại chỗ hoặc gói cũ thì từ chối; công tắc tắt; lệnh trực tiếp; bị máy chủ xóa thì đăng ký lại; mất mạng không lỗi.
- Kiểm thử Lần 6a (run 50520694136): xanh cả 3 job; log có `TuXaBellTest`, `StoreRemoteTest` chạy.

## Lần 6b, 19/12/2026: màn Quản trị › Điều khiển từ xa (R7, R7b)

- Quản trị có dòng mới "Điều khiển từ xa" (Đang cho phép / Đang tắt) mở màn `ui/TuXaScreen.kt` (`Sub.Remote`).
- Màn: công tắc "Cho phép điều khiển từ xa" (mặc định bật; đổi thì báo Worker ngay), tên máy, nút "Tạo mã ghép" (tắt công tắc thì báo "Bật … trước."), mã 2 nhóm 4 ký tự + QR (`VBPAIR:<mã>`, thư viện `com.google.zxing:core` chỉ để vẽ), đếm ngược 10 phút; đang hiện mã thì hỏi Worker mỗi 3 giây, có máy phụ nhận mã thì hiện hộp R7b (Không · Cho phép). Danh sách máy điều khiển phụ (ngày ghép, Gỡ có hỏi lại). Máy chủ không hiện. Lỗi mạng: "Không có mạng." hoặc "Không liên lạc được máy chủ. Thử lại sau."
- Mở màn khi máy chưa đăng ký không gọi mạng (test kiểm), nên các test giao diện cũ không chạm Worker thật.
- Test `TuXaUiTest` (6 test): công tắc mặc định bật và không gọi mạng; tắt thì không tạo mã; Quản trị có dòng mới; danh sách máy phụ và hộp R7b, bấm Không gửi `ok:false`; các lệnh ghép; định dạng mã và QR.
- Kiểm thử Lần 6b: run 50521722959 xanh cả 3 job; log có TuXaUiTest chạy.

## Lần 7, 19/12/2026: Bell Remote dùng được (R1–R5)

- `app/src/remote/.../remote/RemoteCore.kt`: lõi nói chuyện với Worker (đăng ký `kind=remote` một lần, khóa bị xóa thì đăng ký lại; danh sách máy, giữ bản lần trước để mất mạng vẫn thấy; kích hoạt / bỏ máy chủ; nhận mã ghép, hỏi trạng thái ghép; đổi tên, xóa máy; tải gói vào bản dữ liệu riêng của máy; so dấu để biết "có thay đổi chưa gửi"; gửi lệnh, gửi cả gói `apply` kèm số hiệu gốc; chờ kết quả 20 giây; xung đột thì tải lại gói mới).
- `RemoteActivity.kt` thay khung Lần 4: R1 danh sách máy (liên lạc, đang kêu, tạm tắt, chuông kế tiếp, pin, "Máy cần cập nhật"; ⋮ đổi tên, xóa khỏi danh sách), R3 thêm máy bằng mã (nhận cả nội dung QR `VBPAIR:`; chờ máy chuông cho phép, hỏi mỗi 2 giây chỉ khi đang chờ), R4 màn ẩn kích hoạt máy chủ (chạm 10 lần dòng Phiên bản; báo còn mấy lần thử, bị chặn mấy phút; bỏ quyền chủ có hỏi lại), R2 một máy (dải "Đang điều khiển: <tên>", lệnh nhanh Dừng chuông / Thử chuông / Tạm tắt hoặc Bật lại / Âm lượng, kết quả "Máy đã nhận ✓ / Máy chưa nhận… / Máy không nhận kịp…"), màn sửa (chính các màn Hôm nay, Lịch khóa, Chương trình của app chuông trên bản dữ liệu của máy đó; thanh dưới "Có thay đổi chưa gửi" · "Gửi cho máy", xung đột thì báo "Máy vừa bị sửa tại chỗ…" và vẽ lại trên bản mới), R5 Cài đặt (ngôn ngữ, giao diện, cập nhật ứng dụng, phiên bản).
- Mã dùng chung, chỉ đổi khi `BuildConfig.REMOTE`: `Prefs` để ngôn ngữ, giao diện, cỡ chữ, kiểm cập nhật của Bell Remote ở tệp `remote-ui` (app chuông vẫn tệp cũ, không đổi gì); thêm `remoteBaseRev`, `remoteBaseHash`, `remotePendingCmd` (theo máy). `Gate` không hỏi mật khẩu máy chuông trên Bell Remote. Màn Hôm nay không cảnh báo quyền điện thoại và không có Tạm tắt / Bật lại (đi bằng lệnh ở R2). Menu bên không có Cài đặt và Hướng dẫn, tên "Bell Remote".
- Đổi tên máy dùng `PATCH` như Worker; Android cho `PATCH`, JVM khi test thì không (trả lỗi mạng, không treo), nên test không gọi đổi tên.
- Test mới (chạy trong `testRemoteDebugUnitTest`): `RemoteCoreTest` (7 test, Worker giả: đăng ký một lần, danh sách và mất mạng, máy chủ, ghép bằng mã/QR, tải – sửa – gửi – xác nhận, xung đột tải lại, máy cũ cần cập nhật, lệnh chưa nhận), `RemoteUiTest` (4 test: danh sách và "Máy cần cập nhật", mở máy thấy dải điều khiển, chạm 10 lần mở kích hoạt máy chủ và báo sai mã, câu chữ kết quả). `RemoteAppTest` trỏ Worker về cổng đóng để không gọi Worker thật.
- Chưa làm (Lần 8): quét QR bằng camera, Quản trị từ xa, lệnh cập nhật từ xa, nút phát thử trên Bell Remote (hiện bấm không kêu gì vì Bell Remote không có dịch vụ chuông).
- Kiểm thử Lần 7: run 50523281914 xanh cả 3 job; log có đủ RemoteCoreTest (7), RemoteUiTest (4), RemoteAppTest (5) chạy.

## Lần 8, 19/12/2026: quét QR, Quản trị từ xa, cập nhật từ xa, phát thử

- Lỗi tránh trước: nút Phát thử của chuông (màn sửa chuông) mở màn chuông đang kêu; Bell Remote không có màn đó nên sẽ văng app. Nay `RingService.preview`, `previewWithScreen`, `stop` trên Bell Remote không đụng dịch vụ hay màn chuông; `Effects.remotePreview` (Bell Remote gắn khi mở) gửi lệnh `test_bell` với các bài của nút đó tới máy đang chọn, báo bằng Toast ("Đang gửi lệnh phát thử…", "Máy chuông đang phát thử.", "Máy đang kêu chuông thật…", "Máy chưa nhận…").
- Máy chuông: `test_bell` nhận `ringtoneIds` (bỏ bài máy chưa có, giữ thứ tự; không còn bài nào thì phát chuông mặc định). Trạng thái gửi Bell Remote thêm `askPassword` (không gửi mật khẩu). Lệnh mới `update`: kiểm kênh cập nhật của máy, có bản mới thì tải về và hiện thông báo "Có bản cập nhật … Bấm để cài." (Android không cho tự cài); đang dùng bản mới nhất thì trả `latest`.
- Bell Remote, màn một máy (R2): nút "Cập nhật app chuông" (kết quả: "Máy đang dùng bản mới nhất (…)", "Máy đã tải bản … Ở máy chuông, bấm thông báo để cài.", "Đã gửi. Máy sẽ tự tải bản mới khi nhận lệnh."); nhóm "Quản trị máy chuông": Hỏi mật khẩu (Đang bật / Đang tắt, bấm để đổi), Đổi mật khẩu quản trị (nhập 2 lần, ít nhất 4 ký tự).
- Bell Remote, thêm máy (R3): nút "Quét mã QR" (thư viện `com.journeyapps:zxing-android-embedded:4.3.0`, chỉ flavor remote, camera chỉ hỏi khi bấm), quét được mã thì ghép luôn; vẫn gõ mã được. Manifest remote cho màn quét xoay theo máy.
- Test mới: `TuXaBellTest.adminFromRemoteAndStatusShowsAskPassword`, `testBellPlaysTheSoundsBellRemoteAsked`, `bellAppHasNoCameraPermission`; `RemoteUiTest` thêm kiểm nút cập nhật, nhóm Quản trị và câu chữ kết quả cập nhật. Lệnh `update` không có test gọi thật (sẽ hỏi kênh cập nhật thật); thử ở bản `1.4-thu1`.
- Kiểm thử Lần 8: run 50524303071 xanh cả 3 job; log có 3 test mới của TuXaBellTest và updateWording chạy.

## Lần 8b, 19/12/2026: bản thử 1.4-thu1 (chỉ tài liệu)

- Dựng bằng "Dựng APK" trên `ban-1.4` (run 50525898861, số lần dựng 42), `phien_ban=1.4-thu1`, `ban_thu=true`: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.4-thu1 (bản thử, Latest vẫn là v1.3.1).
- Đã tải 2 APK về kiểm (qua API release, `Accept: application/octet-stream`):
  - `VipassanaBell-1.4-thu1.apk`: gói `vn.chuongthien.app`, versionCode 142 (1.3.1 là 141), SHA-256 `728cbaf2657dd128a597c0275fe6737e174fb6cae67c23a65ef0f34bdf6c56e4` trùng `apk/test/latest.json` (link chính và dự phòng đều báo 142). Không có quyền camera.
  - `BellRemote-1.4-thu1.apk`: gói `vn.vipassanabell.remote`, versionCode 142, SHA-256 `9f5381c25f1500b8915401e5096cb27688a5dcc83e431408309e71be9fee57a1` trùng `apk/remote/test/latest.json` (cả 2 link báo 142). Không có quyền báo thức.
  - Chứng chỉ ký (khối ký v2) của cả hai trùng bản 1.3.1: SHA-256 chứng chỉ `5b541fdcb0d280a3c69b2a8a451dcb46c574e6302fb4485c123903ec9e796bbd`.
- Đã gửi chủ dự án 2 link và các bước thử.

## Lần 9a, 19/12/2026: gửi chương trình sang máy khác (R6), nhạc từ xa, khóa Bell Remote

- `data/ProgramCopy.kt` (dùng chung, chỉ làm trên JSON của gói): chép một chương trình cùng các chuông sang gói máy khác; trùng tên thì "{tên} (2)", "(3)"… (bản chạy riêng của khóa không tính); số mới cho chương trình, chuông, nhạc thêm vào; nhạc đối chiếu: nhạc có sẵn theo đường dẫn, nhạc kho và nhạc tự thêm theo khóa cloud; cài đặt mở rộng đổi theo số nhạc mới. Dữ liệu cũ của máy nhận giữ nguyên.
- Bell Remote: menu chương trình có thêm "Gửi sang máy khác" (chỉ hiện trên Bell Remote) → hộp "Gửi chương trình" chọn các máy, "Gửi cho {n} máy", rồi hiện kết quả từng máy. Mỗi máy: lấy gói mới nhất trên Worker, ghép, gửi `apply` với số hiệu của gói đó, chờ tối đa 10 giây.
- Nhạc từ xa: dùng lại chỗ nhạc tự thêm trên cloud (`audio/own/<sha256>.<đuôi>`, khóa chương trình có sẵn trong bản dựng), không thêm đường Worker. Trước khi gửi gói hay gửi chương trình, Bell Remote tải lên các bài tự thêm có file trên điện thoại mà chưa có trên cloud (`Cloud.pushOwnForRemote`), đổi dòng nhạc sang khóa cloud và tên file `kho_own_…` như máy chuông sẽ tải về (tải xong gói không "khác", không gây xung đột). Máy chuông áp dụng gói xong thấy bài thiếu thì tải ngay (`MissingSounds.startNow`); trong lúc chờ chuông đánh "1 tiếng chuông" (có sẵn từ 1.3), không bao giờ im. Tải lên lỗi thì không gửi, báo lỗi để gửi lại.
- Khóa Bell Remote (R5, mặc định tắt): Cài đặt › "Khóa bằng mật khẩu" (đặt mật khẩu 2 lần, ít nhất 4 ký tự; mã băm có muối chỉ trên điện thoại). Mở app, hoặc quay lại sau hơn 1 phút ở ngoài, thì hiện "Nhập mật khẩu để mở Bell Remote". Quên thì xóa dữ liệu Bell Remote rồi ghép / kích hoạt lại.
- Test mới: `ProgramCopyTest` (4 test, app chuông), `RemoteLockTest` (2 test), `RemoteCoreTest.sendProgramToAnotherDevice`.
- Kiểm thử Lần 9a: run 50527226267 đỏ ở job Dựng, lint, unit test: `RaSoatThu5Test.programScreenOfRunningCourseShowsCard` tìm chữ hộp Áp dụng ngay sau khi bấm, hộp chưa kịp hiện (đọc DB). Máy ảo và Worker xanh. Sửa ở Lần 9b.

## Lần 9b, 19/12/2026: lời hướng dẫn Điều khiển từ xa (VI, EN)

- `ban-giao/huong-dan/huong-dan-quan-tri-v1.4.md` và `-en.md`: bản 1.3.1 giữ nguyên, thêm **mục 6 Điều khiển từ xa** (trên máy chuông; máy chủ; dùng Bell Remote: thêm máy, danh sách, lệnh nhanh, cập nhật, Quản trị máy chuông, sửa và gửi, gửi sang máy khác, nhạc tự thêm, cài đặt riêng không đổi, khóa bằng mật khẩu; Nếu gặp). AI tự duyệt theo ủy quyền. Bản trong app (`assets/huong-dan-quan-tri*.md`) chép nguyên văn.
- Bell Remote: Cài đặt có dòng **Hướng dẫn** (Điều khiển từ xa) mở thẳng mục 6 của hướng dẫn quản trị.
- Test: `GuideEnTest.englishAssetsAreTheApprovedText` nay so cả 2 file hướng dẫn quản trị bản 1.4 (VI, EN); thêm `remoteControlSection`. `HomeModeTest` nay so lời trong app với bản 1.4 và đếm 6 mục (5 mục cũ giữ nguyên, kiểm thêm tên mục 6).
- Sửa test chờ: `RaSoatThu5Test` chờ (waitUntil 10 giây) hộp "Hôm nay (Ngày 3) không đổi" hiện rồi mới kiểm, như cách Lần 12d đã làm với hộp Xóa chương trình. Không bỏ hay tắt test.
- Kiểm thử Lần 9b: run 50528546883 đỏ ở `RemoteCoreTest.sendProgramToAnotherDevice` (test mới của Lần 9a, lần đầu được chạy vì Lần 9a dừng ở test bản chuông). App đúng, test sai: máy nhận đã có chương trình mẫu "Khóa 10 ngày" nên bản gửi sang thành "Khóa 10 ngày (2)", test lại tìm tên cũ. Sửa ở Lần 9c.

## Lần 9c, 19/12/2026: sửa test gửi chương trình

- `RemoteCoreTest.sendProgramToAnotherDevice` tìm bản "Khóa 10 ngày (2)" và kiểm bản "Khóa 10 ngày" của máy nhận còn đúng một (không ghi đè).
- Kiểm thử Lần 9c: run 50529816392 xanh cả 3 job. Log có đủ test mới: `ProgramCopyTest` (4), `RemoteLockTest` (2), `sendProgramToAnotherDevice`, `remoteControlSection`, `adminGuideHasFiveSectionsHomeFirst`, `programScreenOfRunningCourseShowsCard`; không test nào FAILED.

## Lần 9d, 19/12/2026: bản thử 1.4-thu2 (chỉ tài liệu)

- Dựng bằng "Dựng APK" trên `ban-1.4` (run 50530771114, số lần dựng 43, mã `4c5102a`), `phien_ban=1.4-thu2`, `ban_thu=true`: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.4-thu2 (bản thử, Latest vẫn là v1.3.1).
- Đã tải 2 APK về kiểm (đọc AndroidManifest nhị phân và khối ký v2 bằng script Python nhỏ, không cần Android SDK):
  - `VipassanaBell-1.4-thu2.apk`: gói `vn.chuongthien.app`, versionCode 143, versionName `1.4-thu2`, SHA-256 `25832033a24153a8c1d2b88f6f5aee430b960e3a9b71a1bf860b5a94420b6ff3`. Không có quyền camera.
  - `BellRemote-1.4-thu2.apk`: gói `vn.vipassanabell.remote`, versionCode 143, SHA-256 `1af5f58a9d30d677a8ea22c920ad061d29b169abde3c9aa4b6c46054a463e867`. Có camera (quét QR), không có quyền báo thức, dịch vụ chuông hay khởi động cùng máy.
  - Chứng chỉ ký (v2) của cả hai trùng bản 1.3.1: `5b541fdcb0d280a3c69b2a8a451dcb46c574e6302fb4485c123903ec9e796bbd`.
  - Kênh cập nhật: log bước dựng in `latest.json` đã đẩy (SHA-256 trùng 2 file trên) và đọc lại từ link chính lẫn dự phòng: `apk/test/latest.json` và `apk/remote/test/latest.json` đều báo versionCode 143. (Máy ảo của AI không mở được 2 link đó; log CI là đủ.)
- Hướng dẫn Bell Remote: không làm file riêng; nút Hướng dẫn trong Bell Remote mở mục 6 Điều khiển từ xa của hướng dẫn quản trị (có phần "Dùng Bell Remote").
- Chủ dự án chưa báo lỗi từ `1.4-thu1`. Đã gửi chủ dự án 2 link `1.4-thu2`.

## Lần 10, 19/12/2026: phát hành 1.4 (chỉ tài liệu), HẾT ỦY QUYỀN

- Kiểm thử trên mã cuối (`4c5102a`, Lần 9c): run 50529816392 xanh cả 3 job. Lần 9d và lần này chỉ đổi tài liệu.
- Dựng bằng "Dựng APK" trên `ban-1.4` (run 50531561412, số lần dựng 44, mã `8d4c25b`), `phien_ban=1.4`, `ban_thu=false`, ghi chú tiếng Việt 8 dòng (Bell Remote, máy chủ và máy phụ, Quản trị › Điều khiển từ xa, gửi chương trình, nhạc tự thêm, cài đặt riêng không đổi, khóa Bell Remote, hướng dẫn mục 6).
- Release `v1.4`: Latest, không phải bản thử, không nháp, đủ 2 file. Đã tải về kiểm:
  - `VipassanaBell-1.4.apk`: `vn.chuongthien.app`, versionCode 144, versionName `1.4`, SHA-256 `83c3630b3e5df1c6409bba998913fedc9cb8f6afe73b405cfbdc101215535b18`. Không có quyền camera.
  - `BellRemote-1.4.apk`: `vn.vipassanabell.remote`, versionCode 144, versionName `1.4`, SHA-256 `5a56b7b00863f24561123e70f1d4a1e3a69f9b731c68d80480a191de404c39f4`. Có camera, không có quyền báo thức.
  - Chứng chỉ ký (v2) cả hai: `5b541fdcb0d280a3c69b2a8a451dcb46c574e6302fb4485c123903ec9e796bbd`, trùng 1.3.1 nên cài đè được, không mất dữ liệu.
  - Log bước dựng: `apk/latest.json` (SHA-256 trùng app chuông) và `apk/remote/latest.json` (trùng Bell Remote) đọc lại từ link chính lẫn dự phòng đều báo 144; kênh thử `apk/test/`, `apk/remote/test/` cũng báo 144 nên máy đang cài bản thử được mời lên 1.4.
- Kế hoạch: đánh dấu Bước 9 xong. Câu lệnh tiếp quản (`LENH-TIEP-TUC.md`) ghi đã phát hành, hết ủy quyền. README (nhánh `ban-1.4`) thêm dòng Điều khiển từ xa và file `BellRemote-….apk`.
- Đã gửi chủ dự án 2 link. **DỪNG**, chờ duyệt.

## Lần 11, 19/12/2026: bản 1.4.1, icon mới cho 2 app

- Chủ dự án gửi 2 mẫu icon: mẫu 1 (chuông nét vàng) AI vẽ lại bằng vector và gửi xem trước; chủ dự án gửi tiếp mẫu 2 (chuông vàng nổi khối có sóng âm; Bell Remote: chuông nhỏ, sóng, núm xoay có nút phát, thanh trượt) với lời "Theo âmux này nữa nhé". Vẽ vector không giống được ánh kim nên AI dùng thẳng ảnh mẫu, gửi xem trước; chủ dự án duyệt và bảo ra thẳng 1.4.1 chính thức.
- Mẫu, script tạo icon và ảnh xem trước: `ban-giao/mockup-v1.4.1/` (xem README trong đó).
- `app/src/main/res/mipmap-*/ic_launcher_art.png`, `ic_launcher_mono.png` (app chuông) và cùng tên trong `app/src/remote/res/mipmap-*` (Bell Remote), đủ 5 mật độ. `mipmap-anydpi/ic_launcher.xml`: nền là ảnh, lớp trước trong suốt, đơn sắc là ảnh mono. Bỏ 4 file vector icon cũ (`drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml` của cả 2 app).
- Test mới `IconTest` (3 test): đủ 5 mật độ, đúng cỡ cho cả 2 app; icon Bell Remote khác app chuông; file icon dùng ảnh mới, vector cũ đã bỏ.
- Kiểm thử Lần 11: run 50552234808 đỏ. Lượt đầu: Maven trả 429 (quá nhiều yêu cầu), không do mã; chạy lại job thì lỗi dịch `IconTest`: máy test Android không có `javax.imageio`. Máy ảo và Worker xanh.

## Lần 11b, 19/12/2026: sửa IconTest

- `IconTest` đọc rộng, cao ở khối IHDR đầu file PNG thay cho `ImageIO`.
- Kiểm thử Lần 11b: run 50553136525 xanh cả 3 job; log có 3 test `IconTest`, không test nào FAILED.

## Lần 12, 19/12/2026: phát hành 1.4.1 (chỉ tài liệu), HẾT ỦY QUYỀN

- Trong lúc Kiểm thử Lần 11b đang chạy, chủ dự án hỏi (nguyên văn): "Không chạy mà đóng gói luôn đc không vì thấy có mỗi icon code đâu có thấy đâu". AI đồng ý: chỉ đổi ảnh icon và test, bước dựng tự dịch lại cả app nên ảnh hỏng sẽ báo lỗi; vẫn để Kiểm thử chạy song song (sau đó xanh).
- Dựng bằng "Dựng APK" trên `ban-1.4` (run 50553171861, số lần dựng 45, mã `d5f49f2`), `phien_ban=1.4.1`, `ban_thu=false`, ghi chú 3 dòng (icon mới, không đổi dữ liệu).
- Release `v1.4.1`: Latest, không phải bản thử, đủ 2 file. Đã tải về kiểm:
  - `VipassanaBell-1.4.1.apk`: `vn.chuongthien.app`, versionCode 145, SHA-256 `cf2a30a11083ec65936e8d1f63f11295ef61677ce7a3317878659bef22542405`.
  - `BellRemote-1.4.1.apk`: `vn.vipassanabell.remote`, versionCode 145, SHA-256 `68ebf265eab9a1f804f3589da318c5d15a32b9d0ca9b5ab0b07a49ef31e5815e`.
  - Chứng chỉ ký (v2) cả hai trùng 1.3.1, 1.4: `5b541fdcb0d280a3c69b2a8a451dcb46c574e6302fb4485c123903ec9e796bbd`.
  - Ảnh icon trong APK (bản dựng đổi tên file tài nguyên, ví dụ `res/EH.png`, nên tìm theo cỡ 432×432): mở ra xem, app chuông là chuông vàng, Bell Remote là núm phát vàng; kèm ảnh đơn sắc tương ứng.
  - Log bước dựng: `apk/latest.json`, `apk/remote/latest.json` và 2 kênh thử đọc lại từ link chính lẫn dự phòng đều báo 145, SHA-256 trùng 2 file.
- Đã gửi chủ dự án 2 link. **DỪNG**, chờ duyệt.

## Lần 13, 19/12/2026: dòng Phiên bản của Bell Remote không lộ lối vào, căn giữa

- `RemoteActivity.VersionLine`: chạm không hiện hiệu ứng nút (`indication = null`), chữ căn giữa, như dòng Phiên bản của app chuông. Phải chạm 10 lần liền nhau, mỗi lần cách dưới 1,5 giây (lớp `SecretTaps`), ngừng lâu thì đếm lại.
- Test mới `RemoteUiTest.versionTapsMustBeQuick`; `tenTapsOnVersionOpenMasterScreen` giữ nguyên.
- Kiểm thử Lần 13: run 50554638381 xanh cả 3 job.

## Lần 14, 20/12/2026: thêm skill ui-ux-pro-max (không đổi mã app)

- Chủ dự án yêu cầu cài skill từ https://github.com/nextlevelbuilder/ui-ux-pro-max-skill (bản v2.15.0, commit c0bde09, giấy phép MIT). AI đã đọc qua trước khi cài: chỉ có dữ liệu CSV/JSON và script Python tra cứu chạy tại máy, không gọi mạng, không cài thêm gì; lời hướng dẫn không có gì đáng ngại.
- Chép vào `.claude/skills/ui-ux-pro-max/` (SKILL.md, data/, references/, scripts/, LICENSE), bỏ thư mục test của script. Mọi phiên Claude Code mở kho này đều có skill. Cách dùng: `python3 -I .claude/skills/ui-ux-pro-max/scripts/search.py "<từ khóa>" --design-system` hoặc `--stack jetpack-compose`.
- Chủ dự án cũng cài trên máy tính của mình bằng 2 lệnh `/plugin marketplace add nextlevelbuilder/ui-ux-pro-max-skill` và `/plugin install ui-ux-pro-max@ui-ux-pro-max-skill` (chủ dự án tự gõ).
- Việc đang chờ chủ dự án quyết, ghi lại để AI khác tiếp quản:
  - Icon: phương án 1 (mẫu 3 nền xanh than cho cả 2 app) hay phương án 2 (chuông của mẫu 2 trên nền tối, Bell Remote theo mẫu 3). Ảnh xem trước nằm ở máy phiên cũ, chưa đưa lên kho.
  - Máy ảo test hiện trong danh sách Bell Remote: do test máy ảo của CI chạy bản debug app chuông, công tắc điều khiển từ xa mặc định bật nên đăng ký lên Worker thật. Phương án: (1) bản debug/test không gọi máy chủ thật (đề xuất); (2a) chủ dự án tự xóa bằng ⋮ → "Xóa máy khỏi danh sách"; (2b) AI xóa một lần các máy tên máy ảo trên D1 (đề xuất); (3) máy chủ tự bỏ máy không thấy 30 ngày. 1 và 3 cần bản 1.4.2.
  - Lần 13 chưa phát hành; gộp vào 1.4.2 khi chủ dự án bảo.
- Kiểm thử Lần 14: run 50638723732 xanh cả 3 job.

## Lần 15, 20/12/2026: 2 bộ giao diện mới (chỉ tài liệu)

- Chủ dự án yêu cầu dùng skill `ui-ux-pro-max` vẽ lại giao diện. Lượt đầu AI giữ bộ màu cũ (xanh than, vàng đồng); chủ dự án không chọn, yêu cầu (nguyên văn): "không tham khảo màu của app cũ hay là icon cũ. Hãy tự suy luật 1 bộ hoàn toàn mưới luôn maug sắc vaung cnhuw giao dinej mới haonf toàn không liên quan gì đến phần cũ / chỉ dựa vào dề cài app này là app chung dùng cho trung tâm thiền", rồi (nguyên văn): "thêm 1 bộ khác với điều kheienj tien qiuyrrt slaf apahir hiện đại".
- Thêm `ban-giao/mockup-giao-dien-moi/`: `ru-va-da.html` + `.png` (bộ "Rêu và Đá"), `binh-minh.html` + `.png` (bộ "Bình Minh"), `README.md` (yêu cầu nguyên văn, so sánh 2 bộ, việc chờ quyết, việc phải làm khi đã duyệt).
- Bảng màu skill gợi ý sẵn cho app thiền (tím lavender) không hợp bối cảnh trung tâm thiền nên không dùng; chỉ dùng các quy tắc của skill (tương phản, cỡ nút, trạng thái có chữ). Tỉ số tương phản trong file đã tính.
- Chưa sửa mã app. Lần đẩy chỉ có tài liệu trong `ban-giao/` nên Kiểm thử không chạy.

## Lần 16, 20/12/2026: luật không thêm tính năng khi làm giao diện (chỉ tài liệu)

- Chủ dự án dặn (nguyên văn): "Lưu ý là bảo nó đọc code rồi thiết kế giao diện mới cho app chứ không phải lại bịa thêm tính năg mà code chưa có".
- AI đối chiếu 2 bộ mockup với mã, thấy 6 chỗ vẽ vượt mã (tiếng thứ mấy khi đang kêu, vạch nhảy theo âm thanh, tự đổi tối theo giờ, Bell Remote tự sắp xếp máy, đếm số chuông đã kêu ở Hôm nay, dải ngày trên Lịch khóa). Ghi vào mục "LUẬT" của `ban-giao/mockup-giao-dien-moi/README.md`; thêm luật vào `LENH-TIEP-TUC.md`.
- Mockup HTML/PNG chưa sửa; khi chủ dự án chọn bộ nào thì sửa bộ đó cho khớp mã trước khi trình duyệt lại.

## Lần 17, 20/12/2026: giao diện mới làm app chuông trước (chỉ tài liệu)

- Chủ dự án dặn (nguyên văn): "Làm app chương trước còn ảpemot thì chưa làm gì ảc nhé". Ghi vào README của `ban-giao/mockup-giao-dien-moi/` và `LENH-TIEP-TUC.md`: chỉ làm giao diện app chuông; Bell Remote giữ nguyên, không vẽ, không sửa mã cho tới khi chủ dự án bảo.

## Lần 18, 24/12/2026: giao diện mới "Chánh Điện" cho App chuông và Bell Remote (chuẩn bị bản 1.5)

- **Bảng màu & biểu tượng (`Theme.kt`, `Ico.kt`):**
  - Chế độ Sáng (Giấy Trầm & Đồng Hun): `bg = #F6F1E7`, `surface = #FFFDF9`, `surface2 = #F3E4D2`, `primary = accent = gold = #9A5525`, `onPrimary = #FFFDF9`, `ok = #285E4B`, `danger = #B5382A`.
  - Chế độ Tối (Gỗ Trầm Ấm): `bg = #26201C`, `surface = #312924`, `surface2 = #3E332B`, `primary = accent = gold = #DF9F66`, `onPrimary = #221B17`, `ok = #8BD0B6`, `danger = #F0988E`.
  - Bộ biểu tượng vẽ tay nét mảnh `1.8dp` trong `Ico.kt`, bổ sung `Sliders`, `Qr`.
- **App chuông:**
  - Bỏ ngăn kéo `☰` (`ModalNavigationDrawer`), thay bằng thanh nổi đáy `FloatingBottomBar` 4 mục (`Hôm nay · Lịch · Chương trình · Cài đặt`; ẩn `Cài đặt` khi nhúng trong Bell Remote), nút `+` nổi ở góc dưới phải.
  - Màn `Hôm nay` (`TodayScreen.kt`, `BellCard.kt`): bấm tiêu đề xổ dải chọn ngày viết đầy đủ (`Ngày 0`, `Ngày 1`, `Ngày 2`…), thẻ Chuông kế tiếp gọn có số `tnum`, danh sách chuông trục dọc phẳng — chuông đã qua giờ chỉ làm mờ nhẹ (`alpha 0.56f`), không ẩn.
  - Màn `Lịch khóa thiền` (`ScheduleScreens.kt`): thẻ khóa đang chạy hiển thị dải ngày tên đầy đủ; gom `"Đổi ngày hiện tại"` và `"Dừng khóa"` vào menu `⋮` góc phải thẻ để tránh bấm nhầm.
  - Màn `Chương trình chuông` (`ProgramScreens.kt`): chương trình nhiều ngày hiển thị dạng lưới 2 cột các thẻ ngày có viền rõ ràng.
  - Màn `Cài đặt` (`SettingsScreens.kt`) & `Khắc phục sự cố` (`OtherScreens.kt`): 3 ô ưu tiên trên cùng (`Âm lượng chuông` ngang + 2 ô `Loa và tai nghe` | `Khắc phục sự cố`); màn Khắc phục sự cố có vòng tiến độ `đã xong/tổng`, việc chưa xong nổi phía trên, việc đã xong thu gọn bên dưới.
  - Màn `Quản trị` (`AdminScreen.kt`): chia lưới 6 ô 2×3 theo công việc (*Mật khẩu*, *Màn hình chính*, *Điều khiển từ xa*, *Sao lưu cloud*, *Bản tự sao lưu*, *Hướng dẫn quản trị*). Giao diện thường tuyệt đối không nhắc chữ `"Quản trị"`, chỉ giữ dòng `Vipassana Bell · Phiên bản <v>` căn giữa không hiệu ứng chạm.
  - Màn chuông đang kêu (`RingActivity.kt`): giữ nguyên bố cục 5a/5b đã chốt, áp dụng bảng màu mới và số `tnum`.
- **Bell Remote (`RemoteActivity.kt`, `RemoteCore.kt`, `BellLink.kt`, `Library.kt`, `EditBellScreen.kt`):**
  - Tự mở thẳng máy chuông trung tâm đang chọn (`Conf.primaryId`), bấm `Đổi máy` để chọn hoặc ghép máy khác.
  - Chọn phát thử trực tiếp 1 trong 4 file chuông có sẵn (`1 · 3 · 6 · 9 tiếng`) gửi `uri = "raw:bell_<n>"` (`BellLink` hỗ trợ chọn theo `uri`); nút `Dừng chuông` luôn hiển thị cố định, bỏ dòng `"Đang kêu"` (vì trạng thái đồng bộ định kỳ 15 phút, không phải tức thời); thêm thanh kéo `Âm lượng` + nút `Gửi` trực tiếp trên màn điều khiển.
  - Giao diện thường của Bell Remote tuyệt đối không hiển thị `"Máy chủ"`, `"Máy phụ"` hay `"Quản trị"` (chỉ có trong màn ẩn khi chạm 10 lần dòng Phiên bản).
  - Chọn nhạc chuông từ Bell Remote (`EditBellScreen.kt` + `Library.ensureRemoteEntry`): liệt kê đủ mọi bài âm thanh trên đám mây (`audio/list.json`); khi máy chuông nhận gói sẽ tự động tải bài còn thiếu qua `MissingSounds`.
- **Kiểm thử tự động đã cập nhật và bổ sung:**
  - Cập nhật đường đi điều hướng theo thanh đáy mới (thay ngăn kéo `☰`) ở `CourseFlowTest`, `UiFlowTest`, `SoSanhTest`.
  - Cập nhật thao tác mở ô con trong `AdminScreen` 6 ô và menu `⋮` khóa đang chạy ở `LockUiTest`, `CloudTest`, `HomeModeTest`, `HelpTest`, `MatKhauPhienTest`, `SuaGiaoDienTest`, `SoSanhTest`.
  - Cập nhật `RemoteUiTest` và bổ sung test kiểm tra ẩn tuyệt đối `"Quản trị"` / `"Máy chủ"` / `"Máy phụ"`, gửi `uri = "raw:bell_6"` từ Bell Remote (`RemoteUiTest.testBellSendsSelectedStrikesUri`, `TuXaBellTest.testBellSupportsBuiltInStrikeUri`), và chọn bài đám mây (`TuXaBellTest.ensureRemoteEntryMarksMissingUsedUntilDownloaded`). Không tắt hay xóa bất kỳ bài test nào.
- Kiểm thử Lần 18: run 51558515167 đỏ 2/520 test (`SoSanhTest.scheduleRunning`, `SoSanhTest.changeDay`) do `LazyRow` lồng trong `SoftCard` (IntrinsicSize). Đã đổi sang `Row` kết hợp `horizontalScroll` ở commit `0c98110`; Kiểm thử run `51560861503` **xanh cả 3 job** (`Dựng, lint, unit test`, `Test giao diện trên máy ảo`, `Test Worker Cloudflare`).

## Lần 19, 24/12/2026: phát hành chính thức bản 1.5 (chỉ tài liệu), HẾT ỦY QUYỀN

- Dựng bằng "Dựng APK" trên `ban-1.4` (run `51563107881`, số lần dựng `46`, mã `0c98110`), `phien_ban=1.5`, `ban_thu=false`. Cả 15 bước (khóa ký cố định, Firebase đủ 2 mã gói, ảnh hướng dẫn, dựng 2 APK, kiểm cùng chứng chỉ & mã gói, tạo Release `v1.5`, cập nhật kênh R2 cho cả app chuông và Bell Remote) đều **xanh**.
- Release `v1.5` (Latest, không phải bản thử, không nháp):
  - `VipassanaBell-1.5.apk` (12.671.461 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.5/VipassanaBell-1.5.apk
  - `BellRemote-1.5.apk` (12.823.681 byte): https://github.com/KeyMagic24711/app-chuong-vipassana/releases/download/v1.5/BellRemote-1.5.apk
- Đã gửi chủ dự án 2 link tải. **DỪNG**, ủy quyền đã hết, chờ chỉ dẫn tiếp theo.

## Lần 20, 24/12/2026: kế hoạch và mẫu giao diện bản 1.6 (chỉ tài liệu)

- Chủ dự án yêu cầu (nguyên văn): "OK tạo kế ahojc code nhé. Xem có karh thi không khi code hét rồi chyaj thử 1 lần - 2 làn ahojc 3 lần thôi để giảm nhiều lwuotj chyaj thử mỗi tính năng. / Đẩy từng ý chuyển dổi gioa diện lên và kê sahojc triển khai code bản 1.6 lên nhé. Mokup mẫu cũng gửi lên luôn".
- Về phần giữ kín (nguyên văn): "À bí mật đưua lên luôn vì code xong t sẽ khóa kho lại thnahf privet nhé". Vì vậy kế hoạch và Mẫu 14.12 có trong kho; vẫn không nhắc tới ở README của kho, Hướng dẫn trong app, ghi chú phát hành. File nhạc, mã chủ, khóa không đưa lên.
- Thêm `KE-HOACH-v1.6.md`, `ban-1.6/THAY-DOI-GIAO-DIEN.md`, `ban-1.6/mockup/` (3 file bấm thử, 11 ảnh; App chuông và Bell Remote đủ 2 bộ màu, sáng và tối). Sửa `LENH-TIEP-TUC.md` cho bản 1.6.
- Mẫu 12.3 là 12.2 đổi tên bộ màu thành Cổ điển, Hiện đại. Mẫu 13.6 là 13.5 thêm màn khóa bằng mật mã, vân tay. Bấm thử bằng Playwright đều đạt.
- Trả lời câu hỏi kiểm thử: gom được còn 3 lượt (sau Bước 4, sau Bước 8, sau Bước 9). Đẩy giữa chừng ghi `[skip ci]`. Lượt đỏ thì sửa rồi chạy lại nên con số thật có thể nhiều hơn 3.
- Phát hiện khi đọc mã: lệnh từ Bell Remote đang đi qua WorkManager nên có thể trễ quá 15 giây, phải sửa ở Bước 6; `pauseUntil` bị nút Bật lại, lệnh `resume` và nhập sao lưu xóa nên không dùng cho lúc khóa thiền chạy (kế hoạch, mục 4.3).
- Không đổi mã app nên Kiểm thử không chạy.

## Lần 21, 24/12/2026: chốt icon phương án 1 cho bản 1.6 (chỉ tài liệu)

- Chủ dự án chọn (nguyên văn): "phương án 1 nhé và đưua len github luôn". Câu hỏi icon ở Lần 14 đã xong.
- Thêm `ban-1.6/icon/`: ảnh xem trước, mẫu gốc, script và bộ ảnh đủ cỡ của 2 app. Đã chạy lại script, ảnh ra khớp ảnh đã duyệt.
- Icon trong app chưa đổi, thay ở Bước 1.

## Lần 22, 25/12/2026: code Bước 1 đến 4 của bản 1.6a (App chuông), đẩy giữa chừng `[skip ci]`

- Bước 1: icon phương án 1, phông Plus Jakarta Sans, 4 bảng màu (`ui/Theme.kt`, `ThemeSet`), thanh dưới 3 mục và nút + (`ui/Shell.kt`), `Prefs.themeSet`.
- Bước 2: CSDL 9 (`MIGRATION_8_9`), Hôm nay viết lại, `data/DayOps.kt` (dời giờ, phạm vi sửa, kiểu ngày, chuông lỡ, hoàn tác), đánh chuông ngay (`RingService.ringNow`), Sửa chuông thành bảng kéo lên.
- Bước 3: `ui/CoursesScreen.kt` (Lịch, Mẫu khóa), lịch tháng, kiểu ngày trong `ProgramScreens.kt`.
- Bước 4: `data/Pin.kt` (PIN 4 số; mật khẩu cũ giữ nguyên tới khi đặt PIN), `ui/SetupScreens.kt` (Bộ màu, Chống bấm nhầm, Màn trực, mở lần đầu 3 bước), `ui/DutyActivity.kt`, tự kiểm tra máy 7:00 và 15:00 hôm trước khóa (`Maint.selfCheck`), Quản trị còn 4 ô.
- Hai app biên dịch được. Test cũ đang được sửa theo bố cục mới, chưa chạy đủ một lượt xanh.
- Mẹo chạy test ở máy AI: `LC_ALL=C.UTF-8` (thiếu thì test có tên file tiếng Việt hỏng); bảng `SheetPage` bo góc nên test chạm theo tọa độ cần `@GraphicsMode(NATIVE)`, dòng trong `AppSheet` thì bấm bằng `tap()`; Maven Central từ chối thì đổi sang gương `maven-central.storage-download.googleapis.com/maven2/`.

## Lần 23, 25/12/2026: bản 1.6a, Bước 5 (Worker), test App chuông theo bố cục mới

- App chuông: sửa lỗi thanh Hoàn tác che thanh dưới và nút + (`MainActivity.kt`, `UndoHost` cách đáy 82 dp). Các test cũ đổi theo bố cục mới, không bỏ test nào. Robolectric: màn có tờ bo góc cần `@GraphicsMode(NATIVE)` mới bấm theo tọa độ được.
- Worker `remote.js`: `ring` và `ping` hết hạn sau 15 giây, `shift`/`skip`/`undo` 60 giây, app gửi `ttl` ngắn hơn được; `stop` hủy luôn lệnh đánh chuông còn chờ; lệnh trả về có `left` (mili giây còn lại, máy chuông so bằng thời gian trôi, không so đồng hồ); sự kiện của máy chuông (`bell/events`, `events?after=N`); máy đặt "luôn có mạng" im quá 60 phút thì cron báo `lost` một lần; giấu máy ảo khỏi danh sách trừ khi đã ghép.
- Worker `khoa.js` (mới, `/v1/khoa/`): quyền hướng dẫn thiền theo từng app, mã kích hoạt 6 số dùng một lần, sai 5 lần khóa 15 phút, lịch riêng, tải bài có kiểm quyền từ kho R2 riêng (binding `KHOA`), phần soạn khóa của app chủ.
- Cần có khi triển khai: binding cũ giữ nguyên, thêm R2 `KHOA` = `vipassana-khoa-rieng`, cron `*/15 * * * *`.
- Test Worker: `node --test cloudflare/worker/test/*.test.mjs` (40 test xanh); đồ giả dùng chung ở `test/gia.mjs`.

## Lần 24, 25/12/2026: bản 1.6a, App chuông nhận lệnh mới của Bell Remote

- `tuxa/BellActs.kt` (mới): lệnh `ring`, `missed` (Đánh bù, Bỏ qua chuông lỡ), `shift`, `skip`, `undo`, `pin`. `shift` và `skip` gửi kèm `at` để chỉ đúng chuông Bell Remote đang thấy; `undo` chỉ làm khi máy chưa bị sửa thêm.
- `tuxa/Events.kt` (mới): hàng chờ sự kiện gửi Bell Remote (lỡ, pin yếu, sắp kêu, vừa kêu xong). Báo thức "sắp kêu" dùng mã PendingIntent 105, chỉ hẹn khi có Bell Remote bật mục đó.
- `BellLink.quick()`: `WakeService` lấy và làm lệnh ngay khi có tin gõ cửa, WorkManager chỉ là đường dự phòng. Lệnh có `left` mà đã quá hạn thì bỏ, không kêu trễ. Dừng đúng lúc máy vừa nhận lệnh đánh thì chuông vừa đánh cũng im.
- `Prefs.held(at)`: máy đang được giữ yên cho một khóa đang hướng dẫn (dùng ở Bước 7). `paused(at)` đã tính cả phần này.
- Worker: thêm lệnh `missed` (hạn 60 giây).

## Lần 25, 25/12/2026: bản 1.6a, Bell Remote, phần giữ kín, app chủ, hướng dẫn

**Máy chủ (đã triển khai, mã của commit `e1f81d3`)**
- Worker `vipassana-bell-api`: giữ mọi binding cũ, thêm R2 `KHOA` = `vipassana-khoa-rieng`, cron `*/15 * * * *`. Bảng của `/v1/khoa/` đã có trong D1; khóa 1 ngày đủ bài và lịch, khóa trẻ em và khóa 3 ngày để trống chờ soạn trong app chủ.
- Từ đó tới nay không sửa mã Worker. Sửa `remote.js` hay `khoa.js` thì phải triển khai lại.

**Bell Remote** (`app/src/remote/java/.../remote/`)
- `ControlScreen.kt`, `Control.kt`: màn chính 2 nút vuông Đánh chuông và Dừng chuông, dòng liên lạc có Kiểm tra. `RemoteScreens.kt`: Cài đặt, Xử lý nhanh, Hướng dẫn riêng (`src/remote/assets/huong-dan-bell-remote*.md`). `RemoteLock.kt`: khóa bằng mật mã hoặc vân tay. `Notify.kt`: thông báo lỡ chuông, pin yếu, mất liên lạc.
- Số trên nút sửa lịch là số chỗ chưa gửi (`RemoteCore.changes`).
- Khác bản nhau: Bell Remote 1.6 đọc được gói của app chuông 1.5 (gói số 8). Gửi gói mới sang app chuông 1.5, hoặc Bell Remote 1.5 mở app chuông 1.6, thì báo cần cập nhật. Nên cập nhật cả hai app.

**Phần giữ kín** (`app/src/main/java/vn/chuongthien/app/khoa/`, dùng chung 2 app)
- `Khoa.kt` quyền và mã, `KhoaFile.kt` tải và mã hóa bài, `KhoaRun.kt` và `KhoaService.kt` chạy khóa, `Lich.kt` lịch, `KhoaUi.kt` các màn. Mã PendingIntent 120 đến 122, thông báo số 9.
- App chủ: `remote/Chu.kt`, `remote/ChuScreens.kt`. Vào bằng 10 lần chạm dòng Phiên bản, lần thứ 10 giữ tay, rồi nhập mã.

**App chuông**
- Sửa chuông có **Phát thêm bài** (`ui/ExtraSong.kt`, Mẫu 12.3), vẫn lưu bằng `Ext` kiểu 2 phần. Chuông có cách phát khác (3 phần trở lên, đổi bài theo ngày, kết thúc đúng giờ chuông) vẫn sửa bằng khung Cài đặt mở rộng, chỉ không tạo mới.
- Công tắc Bảo vệ bằng mật khẩu chỉ còn hiện ở máy đang khóa bằng mật khẩu cũ. Màn Khắc phục sự cố đổi tên thành Kiểm tra máy. Lịch sử chuông chỉ còn mở từ Kiểm tra máy.
- Tiêu đề màn dài thì tự thu nhỏ rồi xuống dòng, không cắt chữ.

**Màn chưa có mẫu, tự quyết, cần báo chủ dự án:** đường "Kết thúc khóa" ở màn chọn bài; màn Nhập mã, chi tiết một app, tải file lên, "Bỏ quyền chủ trên điện thoại này" nằm trong Các máy khác; bảng Xếp khóa, Bắt đầu, Tạo mẫu giữ nội dung cũ theo kiểu bảng kéo lên.

**Hướng dẫn:** `ban-giao/huong-dan/*-v1.6*.md` (App chuông, Quản trị, Bell Remote; Việt và Anh), khớp từng chữ với bản trong app. Hướng dẫn quản trị còn 5 mục (bỏ mục công tắc ở menu vì không còn menu ☰).

**Test**
- Mới: `KhoaTest`, `ChuTest`, `BanMoiTest`, `RemoteLockTest`, nâng CSDL từ phiên bản 1 lên 9, DỪNG không hỏi PIN, số chỗ chưa gửi, Phát thêm bài. Test cũ đổi theo chữ và bố cục mới, không bỏ test nào.
- `SoSanhTest.changeDay` từng đỏ vì khóa do test khác để lại trùng ngày; nay test tự dọn trước khi tạo khóa.
- Việc mới `nang-cap` trong `kiem-thu.yml` và `.github/nang-cap.sh`: dựng bản 1.4.1 và 1.5 thật, ghi dữ liệu mẫu trên máy ảo, cài đè bản mới rồi so từng dòng.
- Lượt Kiểm thử đầu (commit `b4f5d81`): việc `nang-cap` báo đạt nhưng câu so dữ liệu viết `diff ... && echo`, dữ liệu lệch vẫn đạt. Đã sửa để lệch là đỏ, kèm kiểm 3 dòng dữ liệu mẫu, rồi chạy lại. Đọc nhật ký lượt đầu: cả 2 máy ảo thật ra khớp đủ 171 dòng.
- `KhoaTest.nothingLeaksIntoBackup` đỏ trên GitHub vì tên khóa thử trùng tiền tố với khóa do test khác tạo (chung một CSDL); đã đổi sang tên riêng, câu kiểm giữ nguyên.

## Lần 26, 25/12/2026: phát hành 1.6a

- Màn chính Bell Remote, màn Cài đặt và thanh dưới của App chuông chỉnh lại cho khớp Mẫu 13.6 và 12.3 (có trong commit `b4f5d81`).
- Kiểm thử run 51704427024 (commit `12bd98e`) xanh cả 5 việc. Cài đè từ 1.4.1 và 1.5 đều giữ đủ 171 dòng dữ liệu, CSDL phiên bản 9.
- Dựng APK run 51705579481, số 47, versionCode 147. SHA-256 App chuông `c0429209406cc95b58f2b82bd5372804adf3de0481a88b3535a0380de19ade97`, Bell Remote `945b3fed114b8241155da9382f47dcb2d55695954befadef3f4b6ad769a0ec19`, khớp `latest.json` trên kênh cập nhật.
- Chưa thử trên điện thoại thật: vân tay, giữ 7 giây, kích hoạt với máy chủ thật, tải và nghe bài qua loa ngoài.

## Lần 27, 25/12/2026: kế hoạch bản 1.6b (chỉ tài liệu, chờ duyệt)

Chủ dự án giao (nguyên văn, trích): "Lên kế haochj cho bane 1.6b … chưa làm nhé, tôi sẽ báo thêm các phần gips ý tiếp theo thì bao giwor t duyệt ok thì mưới chạy được", kèm tài liệu chương trình chuông mẫu phiên bản 7 và lệnh "Tôi duyệt mục nào thì mới code mục đó."

- Đã đối chiếu tài liệu với mã `12bd98e`, ghi 11 mục (A đến L) vào `KE-HOACH-v1.6b.md`, tất cả chờ duyệt. Vẽ Mẫu 15 (15 màn, 4 kiểu màu) ở `ban-1.6b/mockup/`.
- Dữ liệu trong tài liệu đã kiểm bằng máy: 14 chương trình, 445 chuông, không trùng phút, không đè giờ.
- Không sửa mã app, Worker, `list.json`; không dựng bản.
- Bản đọc được là bản không có khóa, ở nhánh `claude/de-xuat-chuong-trinh-chuong-mau`. File đính kèm có khóa không tới máy AI; nếu nhận được cũng không được commit.
- Secret `OPEN_GS_KEY`: máy AI không xem được danh sách secret (proxy chặn), chủ dự án tự thêm. Chưa có xác nhận.
- Việc tiếp theo: ghi thêm góp ý của chủ dự án vào mục 1 của kế hoạch, sửa mẫu nếu cần (số mới, không ghi đè Mẫu 15), rồi chờ duyệt.

## Lần 28, 25/12/2026: bỏ tính năng tự tính thiền ngắn (chỉ tài liệu)

- Chủ dự án không cần app tự tính giờ chuông thiền ngắn; giờ tính sẵn được ghi vào mẫu (nguyên văn ở mục H của `KE-HOACH-v1.6b.md`). Mục H ghi KHÔNG LÀM; mục I đổi cách gom kiểu ngày cho hợp.
- Vẽ Mẫu 16 (14 màn) thay Mẫu 15; Mẫu 15 giữ ở `ban-1.6b/mockup/mau-15.html`.
- Các mục còn lại vẫn chờ duyệt. Chưa sửa mã.

## Lần 29, 25/12/2026: thêm mục M, giờ kết thúc của nhạc chuông (chỉ tài liệu)

- Chủ dự án góp ý phải đặt được giờ kết thúc cho nhạc chuông, như thiền chung sáng có 2 file. Ghi mục M vào `KE-HOACH-v1.6b.md`, vẽ Mẫu 17 (3 màn). Chờ duyệt, chưa sửa mã.
- Đang chờ trả lời: AI đề nghị bỏ Màn trực (giữ Ghim màn hình và Dùng app làm màn hình chính, chuyển ra Cài đặt), giữ Dời giờ chuông nhưng chọn sẵn "Chỉ chuông kế tiếp". Chưa ghi vào kế hoạch vì chưa có quyết định.

## Lần 30, 25/12/2026: thêm mục N, bớt Dời giờ (chỉ tài liệu)

- Ghi mục N vào `KE-HOACH-v1.6b.md`: bỏ Dời giờ ở App chuông, Bell Remote chỉ lùi chuông kế tiếp. Thay cho đề nghị về Dời giờ ở Lần 29. Chờ duyệt, chưa sửa mã.
- Màn trực vẫn chờ chủ dự án trả lời.

## Lần 31, 25/12/2026: nhóm ngày, Ngày 1 để riêng (chỉ tài liệu)

- Theo góp ý của chủ dự án, viết lại mục I của `KE-HOACH-v1.6b.md`: Ngày 1 của khóa 10 ngày để riêng, khóa khác app tự nhận, thêm nút Nhóm ngày để gõ `1, 2, 3` hoặc `6-12`. Vẽ Mẫu 18 (4 màn). Chờ duyệt, chưa sửa mã.

## Lần 32, 25/12/2026: mẫu khóa bản gọn (chỉ tài liệu)

- Theo góp ý của chủ dự án: mẫu có sẵn ẩn ở cuối danh sách, bấm mới xổ ra; nhạc chỉ còn một mẫu Nhạc thiền chung, không tách máy chuông và máy thiền đường (bỏ mục L); Tạo mẫu khóa chỉ còn tên, số ngày, Dùng cho khóa thiền; khung cộng trừ ngày chuyển vào ⋮ (mục P). Vẽ Mẫu 19 (5 màn). Chờ duyệt, chưa sửa mã.
- Đang chờ chủ dự án trả lời: máy phát nhạc thiền chung có im khi có khóa không; có bỏ Màn trực không.

## Lần 33, 25/12/2026: gõ ngày khi xếp khóa (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục Q: lịch chỉ tô đậm từ Ngày 0, ô Ngày nhập khóa gõ được (`0601`), bỏ hộp lịch thứ hai. Vẽ Mẫu 20 (3 màn). Chờ duyệt, chưa sửa mã. Hai câu hỏi ở Lần 32 vẫn chờ trả lời.

## Lần 34, 25/12/2026: ngày nhập khóa phải có năm (chỉ tài liệu)

- Theo góp ý của chủ dự án, sửa mục Q: ô Ngày nhập khóa bắt buộc gõ năm, app không tự đoán; mọi ngày của khóa ghi đủ năm. Mẫu 21 thay Mẫu 20. Chờ duyệt, chưa sửa mã. Hai câu hỏi ở Lần 32 vẫn chờ trả lời.

## Lần 35, 25/12/2026: tự nhóm ngày, sửa chuông nhiều ngày (chỉ tài liệu)

- Theo góp ý của chủ dự án: app tự nhóm ngày, Nhóm ngày chuyển vào ⋮ (mục I); sửa chuông ở Hôm nay thì bấm Lưu mới hỏi đổi cho ngày nào, chỉ đổi khóa đang chạy (mục R). Vẽ Mẫu 22 (6 màn). Chờ duyệt, chưa sửa mã. Hai câu hỏi ở Lần 32 vẫn chờ trả lời.

## Lần 36, 25/12/2026: icon nốt nhạc (chỉ tài liệu)

- Theo góp ý của chủ dự án: thay icon nhạc hình sóng âm bằng nốt nhạc (mục S). Vẽ Mẫu 23 với ba kiểu, chờ chọn. Chưa sửa mã.

## Lần 37, 25/12/2026: bắt đầu từ Ngày 0, khung áp dụng gọn lại (chỉ tài liệu)

- Theo góp ý của chủ dự án kèm ảnh bản 1.6a: khóa bắt đầu từ Ngày 0 (mục T), khung "Áp dụng cho khóa đang chạy" chỉ hiện khi có sửa mẫu, nút nằm dưới chữ (mục U). Vẽ Mẫu 24 (5 màn). Chờ duyệt, chưa sửa mã.
- Lỗi thấy trong mã 1.6a, sửa cùng mục T: xếp khóa cho ngày mai mà Ngày -1 không có chuông thì cả hôm nay im lặng.

## Lần 38, 25/12/2026: xem PIN trong Quản trị (chỉ tài liệu)

- Theo góp ý của chủ dự án: Quản trị › Mã PIN xem được PIN đang dùng (mục V). Vẽ Mẫu 25 (3 màn). Chờ duyệt, chưa sửa mã.

## Lần 39, 25/12/2026: máy chủ luôn vào được Hướng dẫn thiền (chỉ tài liệu)

- Theo góp ý của chủ dự án: Bell Remote đang là máy chủ thì giữ chữ Cài đặt 7 giây là vào, không phải tự cấp quyền (mục X). Không đổi màn nên không vẽ mẫu. Chờ duyệt, chưa sửa mã, chưa sửa Worker.

## Lần 40, 25/12/2026: Khóa ngắn ngày trong Bell Remote (chỉ tài liệu)

- Chủ dự án chọn tên "Khóa ngắn ngày" (Short courses) thay cho "Hướng dẫn thiền", và muốn có mục này nhưng ẩn, bấm mới xổ ra. Ghi thành mục Y, vẽ Mẫu 26 (4 màn). Chờ duyệt, chưa sửa mã.

## Lần 41, 25/12/2026: lịch, màn chạy, khung ngang của Khóa ngắn ngày (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục Z (mở lại app là về màn khóa đang chạy), AA (lịch giống danh sách chuông của ngày, tải lại bài thiếu), AB (khung ngang để tua). Vẽ Mẫu 27 (9 màn). Chờ duyệt, chưa sửa mã.

## Lần 42, 25/12/2026: màn chạy của Khóa ngắn ngày (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AC (báo bài tiếp theo, giữ bài 5 phút để phát lại), AD (bắt đầu khóa là vào nền tối), AE (khung tên bài, tên file, đổi bài). Vẽ Mẫu 28 (8 màn), thay màn 27.6 và 27.9. Chờ duyệt, chưa sửa mã.

## Lần 43, 25/12/2026: khóa app ở màn phát, thanh kéo (chỉ tài liệu)

- Mục Z sửa: app khóa ở màn phát khi khóa đang chạy, Kết thúc khóa chuyển vào ⋮. Thêm mục AF: thanh kéo trên nút phát, kéo trước rồi mới phát. Mẫu 28 vẽ lại, nay 10 màn. Chờ duyệt, chưa sửa mã.

## Lần 44, 25/12/2026: danh sách bài sau nút ☰ (chỉ tài liệu)

- Theo góp ý của chủ dự án, sửa mục AE: tên bài đang phát và bài tiếp theo là chữ thường, danh sách bài chỉ mở từ nút ☰, mỗi dòng có giờ, tên, thời lượng, không có tên file. Sửa lối vào màn sửa giờ trong ngày (vào ⋮). Mẫu 28 vẽ lại, vẫn 10 màn; đã thử hai bộ màu, nền sáng và tối, khung dọc và ngang. Chờ duyệt, chưa sửa mã.
- Phiên AI trước dừng giữa chừng vì hết lượt; lần này do phiên khác làm tiếp từ commit 774d1d0.

## Lần 45, 25/12/2026: chọn bài gần giờ hơn, bỏ nút âm lượng (chỉ tài liệu)

- Theo góp ý của chủ dự án, sửa mục AC (hiện giờ phát của bài; mở app thì hiện bài có giờ gần nhất, kể cả bài trước chưa phát; màn dọc chỉ báo bài kế khi còn 5 phút), thêm mục AG (bỏ nút âm lượng, dùng nút của điện thoại). Mẫu 28 vẽ lại, thêm 28.11 đến 28.13. Chờ duyệt, chưa sửa mã.
- Ghi vào mục AC một lỗi của 1.6a: để Tự động, lỡ một bài quá 2 phút thì các bài sau không tự phát.

## Lần 46, 25/12/2026: rà lại mọi góp ý từ lúc ra 1.6a (chỉ tài liệu)

- Theo yêu cầu của chủ dự án, đọc lại đủ 35 tin của phiên trước và đối chiếu với kế hoạch: bảng ở mục 9 của `KE-HOACH-v1.6b.md`. Thiếu một việc là Màn trực, thêm thành mục AH. Bổ sung lời gốc ở mục Q, S, T, U, V, Y. Không có mục nào ghi sai.
- Đã đồng ý: tên "Khóa ngắn ngày" và Mẫu 28 (bản 13 màn). Các mẫu khác chưa được trả lời. Còn 9 câu chờ quyết ở mục 9. Chưa có mục nào được duyệt viết mã.

## Lần 47, 25/12/2026: chỉ một mẫu Khóa 1 ngày (chỉ tài liệu)

- Chủ dự án chốt chỉ để một mẫu Khóa 1 ngày. Mẫu này bắt đầu từ chuông 8:50; đứng riêng thì chuông sáng lấy của ngày thường, nối Ngày 11 thì lấy của khóa 10 ngày. Sửa mục A, B, phần test (8 mẫu, 415 chuông). Chưa sửa mã.

## Lần 48, 25/12/2026: duyệt giao diện theo bản vẽ cuối, bỏ chuông trùng khi nối khóa (chỉ tài liệu)

- Chủ dự án duyệt giao diện: màn nào chưa trả lời thì lấy bản vẽ cuối. Bảng màn nào thay màn nào ở mục 9 của `KE-HOACH-v1.6b.md`. Chưa phải lệnh viết mã.
- Năm câu chốt theo bản vẽ: icon hai nốt; App chuông không có mục Khóa ngắn ngày; Bell Remote khóa ở màn phát; lịch Khóa ngắn ngày bỏ dời giờ hàng loạt; Ngày 4 để riêng. Còn 4 câu mở: Màn trực, Nhạc thiền chung khi có khóa, tải nhạc, đẩy GitHub.
- Thêm mục AK và Mẫu 29, thay cách làm ghi ở Lần 47: mẫu Khóa 1 ngày giữ đủ 13 chuông; xếp vào ngày cuối khóa trước thì hỏi rồi bỏ ba chuông 5:00, 5:20, 7:00. 8 mẫu, 418 chuông. Chưa sửa mã.

## Lần 49, 25/12/2026: chốt các câu còn mở, đẩy tài liệu (chỉ tài liệu)

- Chủ dự án trả lời "Theo đề xuất, đẩy luôn": bỏ Màn trực, giữ Ghim màn hình và Dùng app làm màn hình chính; Nhạc thiền chung là chương trình thường, đặt làm mặc định mới phát, không xếp vào lịch khóa, máy có khóa đang chạy thì tự im (mã 1.6a đã vậy); chỉ tải nhạc của chương trình đang dùng hoặc đã xếp lịch.
- Mục 5 của kế hoạch viết lại thành 7 bước, làm lần lượt. Mục X, N chưa có lời đồng ý riêng; AH phải vẽ mẫu Cài đặt; F chờ secret `OPEN_GS_KEY`.
- Đẩy Lần 44 đến 49 một lượt theo lời đồng ý trên. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 50, 25/12/2026: chiều cao ô chuông (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AL và Mẫu 30: màn Hôm nay với ô chuông cao 50 (như 1.6a), 54 và 58 dp. Chủ dự án chọn 58, dùng cho mọi danh sách chuông. Chưa sửa mã.

## Lần 51, 25/12/2026: chuông đã kêu vẫn sửa được (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AM và Mẫu 31: chuông đã kêu vẫn bật tắt, sửa được, thay đổi có từ các ngày sau. Mục R đổi theo: gạt công tắc ở Hôm nay cũng hỏi cho ngày nào. Chờ duyệt, chưa sửa mã.

## Lần 52, 25/12/2026: gộp ngày trong mẫu khóa (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AN và Mẫu 32: ⋮ của ngày có Gộp với ngày khác, cạnh Tách; khác chuông thì hỏi lấy theo mẫu chung hay theo ngày vừa gộp. Chờ duyệt, chưa sửa mã.

## Lần 53, 25/12/2026: Gộp, Tách ở màn sửa mẫu khóa (chỉ tài liệu)

- Theo góp ý và ảnh chụp của chủ dự án, mục AN thêm chỗ Gộp, Tách ở danh sách Kiểu ngày (⋮ hoặc giữ lâu vào ô) và ⋮ của cả mẫu. Mẫu 32 nay có 8 màn. Chờ duyệt, chưa sửa mã.
- Theo lời chủ dự án, đẩy Lần 50 đến 53 một lượt, chỉ tài liệu. Còn chờ: chốt Mẫu 31 (gạt công tắc ở chuông chưa kêu thì hỏi hay tắt ngay), chốt Mẫu 32, lệnh viết mã bước 1.

## Lần 54, 25/12/2026: chốt Mẫu 31, 32 (chỉ tài liệu)

- Chủ dự án chọn "Tắt ngay" cho công tắc của chuông chưa kêu: chỉ đổi hôm nay, không hỏi. Chuông đã kêu vẫn hỏi cho ngày nào. Mẫu 31 sửa theo. Mẫu 31, 32 không còn góp ý nên lấy bản vẽ cuối, theo cách chủ dự án đã chốt ở Lần 48.
- Chủ dự án bảo đẩy các mẫu và phương án cải tiến lên, và dặn "Chưa code gì". Đã soát: đủ Mẫu 16 đến 32 bản cuối. Còn chưa có lời đồng ý riêng: mục N, X. Chưa vẽ: mẫu Cài đặt cho AH. Chưa sửa mã.

## Lần 55, 25/12/2026: chuông đã kêu bỏ công tắc, chạm vào để sửa (chỉ tài liệu)

- Chủ dự án đổi chốt mục AM: chuông đã kêu không có công tắc, chạm vào mở bảng Sửa chuông như chuông thường, Lưu thì hỏi "Đổi từ khi nào?". Mẫu 31 vẽ lại, nay 7 màn, lời trong màn không nhắc số ngày của khóa. Mục R sửa theo: công tắc không hỏi, đổi ngay. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 56, 25/12/2026: màn Hôm nay gọn hơn (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AO và Mẫu 33 (4 màn): ngày không có khóa căn giữa, bỏ chữ "Máy sẵn sàng", giữ dòng loa kèm hình loa. Mẫu 31 đổi theo dòng loa mới. Dòng loa màu xanh; loa Bluetooth bị ngắt thì dòng tự đổi, không báo đỏ. Chưa sửa mã, chưa có lệnh viết mã.
- Theo lời chủ dự án, đẩy Lần 55 và 56 một lượt, chỉ tài liệu.

## Lần 57, 25/12/2026: máy chủ thấy ngay Khóa ngắn ngày (chỉ tài liệu)

- Theo góp ý của chủ dự án, sửa mục X và Y: Bell Remote của máy chủ hiện thẳng mục Khóa ngắn ngày ở đầu Cài đặt, không cần giữ 7 giây. Máy được cấp vẫn để trong Xem thêm, máy chưa được cấp không thấy gì, App chuông như cũ. Vẽ Mẫu 34 (4 màn).
- Sửa ba chỗ ghi chép cũ: mã góp ý tiếp theo là AP, danh sách mẫu có Mẫu 33, đầu sổ không còn ghi Mẫu 31, 32 chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 58, 25/12/2026: sửa năm chỗ dễ bấm nhầm (chỉ tài liệu)

- Chủ dự án duyệt 5 ý, thêm mục AP đến AT và Mẫu 35 (8 màn): hai câu hỏi sửa chuông cùng thứ tự; bỏ Giữ để dừng; nút Về chỗ cũ; Bỏ qua bài vào ⋮, nút 10 giây to hơn; kích hoạt xong báo chỗ vào. Các mục AB, AC, AM sửa theo.
- Chủ dự án không chọn ý rung khi đến giờ: Tự bấm thì chỉ hiện trên màn hình. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 59, 25/12/2026: màn chạy khóa luôn sáng khi Tự bấm (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AU: để Tự bấm thì màn chạy khóa luôn sáng, để Tự động thì tắt như bình thường. Không đổi bố cục nên không vẽ mẫu. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 60, 25/12/2026: màn chạy khóa rút gọn, Chọn khóa thiền (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AV, AW và Mẫu 36 (9 màn, nối liền từ chọn khóa đến màn chạy). Khung dọc chỉ còn giờ, bài, tên file, thanh nhạc, nút phát. Câu "Hôm nay dùng khóa nào?" đổi thành "Chọn khóa thiền". Mẫu 36 chờ duyệt.
- AI đề xuất màn hình tự mờ bớt khi luôn sáng (thêm vào mục AU), chủ dự án chưa trả lời nên chưa ghi vào mục AU. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 61, 25/12/2026: một khóa nhiều bộ giờ (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AX và Mẫu 37 (6 màn): Khóa ngắn ngày có nhiều bộ giờ, dùng chung một bộ file âm thanh. Mẫu 37 chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 62, 25/12/2026: đổi tên Thời khóa biểu, File âm thanh (chỉ tài liệu)

- Chủ dự án chốt tên: "Bộ giờ" thành "Thời khóa biểu", "Bài của khóa" thành "File âm thanh"; dòng File âm thanh vẫn luôn hiện ở cuối lịch khóa. Mẫu 38 (7 màn) thay Mẫu 37, chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 63, 25/12/2026: File âm thanh ghi tên file mp3 (chỉ tài liệu)

- Theo góp ý của chủ dự án, phần File âm thanh ghi tên file mp3 nguyên bản thay tên bài. Mẫu 39 (7 màn) thay Mẫu 38, chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 64, 25/12/2026: File âm thanh hai dòng (chỉ tài liệu)

- Chủ dự án chốt phần File âm thanh ghi hai dòng: tên bài ở trên, tên file mp3 chữ nhỏ bên dưới. Mẫu 40 (7 màn) thay Mẫu 39. Các màn còn lại của Mẫu 40 chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 65, 25/12/2026: tự thêm thời khóa biểu, lối vào Soạn khóa (chỉ tài liệu)

- Theo góp ý của chủ dự án: người dùng tự thêm được thời khóa biểu trên máy mình (bổ sung mục AX); máy chủ vào Soạn khóa từ nút ba chấm trong lịch của khóa (mục AY). Mẫu 41 (8 màn) bổ sung cho Mẫu 40, chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 66, 25/12/2026: tên bài Pháp thoại khóa 1 ngày (chỉ tài liệu)

- Theo góp ý của chủ dự án, thêm mục AZ và Mẫu 42 (4 màn): bài pháp thoại ghi rõ "Pháp thoại khóa 1 ngày" và là bản song ngữ hay bản tiếng Việt. Bản tiếng Việt chủ dự án sẽ thêm sau. Tên bài trên máy chủ chưa đổi. Mẫu 42 chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 67, 25/12/2026: duyệt giao diện Mẫu 36, 40, 41, 42 (chỉ tài liệu)

- Chủ dự án đồng ý giao diện Mẫu 36, 40, 41, 42 (mục AV đến AZ) và bảo đưa hết bản mới nhất vào kế hoạch. Bảng "Bản cuối của từng màn" ở mục 9 của `KE-HOACH-v1.6b.md` đã rà lại, thêm các màn còn thiếu.
- Còn mở: mục N chờ duyệt, mục AH chưa vẽ mẫu Cài đặt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 68, 25/12/2026: chốt mục N, vẽ Mẫu 43, thêm mục BA (chỉ tài liệu)

- Chủ dự án chốt mục N: App chuông bỏ "Dời giờ các chuông còn lại", Bell Remote chỉ dời chuông kế tiếp. Vẽ Mẫu 43 (8 màn): ⋮ ở Hôm nay, Cài đặt sau khi bỏ Màn trực (mục AH), Bell Remote dời giờ.
- Theo góp ý mới, thêm mục BA: màn điều khiển Bell Remote đưa liên lạc, pin, âm lượng vào ô chuông kế tiếp, bỏ Muộn 5 phút, Muộn 10 phút, Bỏ qua xuống hàng nút, nút Đánh chuông và Dừng chuông nhỏ lại.
- Mẫu 43 chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 69, 25/12/2026: canh thẳng ô thông tin Bell Remote (chỉ tài liệu)

- Theo góp ý của chủ dự án, ô chuông kế tiếp trong màn điều khiển Bell Remote canh lại: mọi dòng thẳng một mép trái, một mép phải. Mẫu 44 (3 màn) thay 43.6 và 43.8; 43.1 đến 43.5 và 43.7 giữ nguyên. Chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 70, 25/12/2026: thêm bài pháp thoại tiếng Việt trên máy chủ (dữ liệu và tài liệu)

- Chủ dự án tải file pháp thoại tiếng Việt lên kho `vipassana-khoa-rieng`. Theo yêu cầu, đổi tên file thành `khoa-1-ngay/D01_1610_Disc_vie_1d.mp3` (chép, so mã khớp rồi mới bỏ tên cũ).
- Chủ dự án đồng ý, thêm một dòng vào bảng `k_bai`: "Pháp thoại khóa 1 ngày (tiếng Việt)", 1197000 ms, 23944387 byte, không xếp vào lịch; bài đang có đổi tên từ "Pháp thoại" thành "Pháp thoại khóa 1 ngày (song ngữ Anh - Việt)". Lịch, Worker và 7 bài còn lại không đổi. Mục AZ của kế hoạch đã cập nhật.
- Chưa thử trên điện thoại thật. Mẫu 43, 44 vẫn chờ duyệt. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 71, 25/12/2026: ghi cách test bản 1.6b (chỉ tài liệu)

- Theo lời chủ dự án: test và sửa lỗi xong trong môi trường làm việc rồi mới đẩy lên GitHub chạy lượt cuối. Ghi ở đầu mục 5 của `KE-HOACH-v1.6b.md`. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 72, 25/12/2026: đổi cách test bản 1.6b (chỉ tài liệu)

- Thay Lần 71, AI đã hiểu nhầm ý: chủ dự án không thích test nhiều lượt trong môi trường làm việc vì tốn token. Cách mới ở đầu mục 5 của `KE-HOACH-v1.6b.md`: chỉ dựng thử tại chỗ, bộ test để GitHub chạy, mỗi bước đẩy một lần. Chưa sửa mã, chưa có lệnh viết mã.

## Lần 73, 25/12/2026: giao bước 1 cho AI khác viết mã (chỉ tài liệu)

- Chủ dự án quyết định chuyển phần viết mã bản 1.6b cho AI khác và xin câu lệnh chuyển. `LENH-TIEP-TUC.md` viết lại: được làm bước 1 (A, B, C, D, I, AN, K), xong thì dừng chờ duyệt. Bước 2 đến 7, Mẫu 43, 44, việc phát hành, Worker và dữ liệu trên Cloudflare chưa được làm.
- Trong lúc AI khác viết mã, không AI nào khác đẩy lên `ban-1.4`. Chưa sửa mã.

## Lần 74, 25/12/2026: viết xong mã Bước 1 bản 1.6b, tạm dừng bàn giao trước khi chạy lại job bị 429

- **Các commit đã đẩy trên `ban-1.4`:**
  - `8731de5`: toàn bộ mã Bước 1 (A, B, C, D, I, AN, K), gồm:
    - Mới: `app/src/main/assets/chuong_mau.json` (8 mẫu có sẵn, 418 chuông, 27 âm thanh cloud), `Names.kt` (dịch hai chiều Việt–Anh cho tên mẫu, nhãn ngày, tên chuông; "Ngày về" → "Last day", "Nhạc thiền chung" → "Group sitting audio"), `Presets.kt` (đọc mẫu, seed cài mới, cài mẫu vào CSDL), `DayGroupSheets.kt` (giao diện Gộp/Tách nhóm ngày trong menu ⋮), `Ban16bBuoc1Test.kt`.
    - Sửa: `Db.kt` (Room nâng 9 → 10, `MIGRATION_9_10` thêm cột `meta`, `seedFresh`), `Backup.kt` (`SCHEMA = 10`, đọc được bản 9), `Ext.kt` (`byDay`/`disabled`/`courseDay`), `Library.kt` (`missingUsed` chỉ xét chương trình đang dùng/mặc định/đã xếp lịch), `DayOps.kt` (tự nhóm ngày, Gộp/Tách/parseSpec, giữ Ngày 1 riêng, hỗ trợ chuông cuối biến thiên), `ProgramScreens.kt` (mục Mẫu có sẵn thu gọn cuối danh sách + nút Tải về có Hoàn tác, màn Tạo mẫu khóa gọn 3 mục, menu Gộp/Tách), `BellCard`, `TodayScreen`, `EditBellScreen`, `ExtraSong`, `RingService`, `Scheduler`, `Maint`, `Overlap`, `TodaySheets`, `OtherScreens`, `DutyActivity`, và phía Bell Remote (`Control.kt`, `ControlScreen.kt`).
    - Sửa test cũ theo đặc tả mới: `MigrationTest`, `BanMoiTest`, `LockUiTest`, `CourseStartTest`.
  - `7fdbdad`: cập nhật `.github/nang-cap.sh` (kiểm `user_version = 10`), `CloudTest` (schema 10), `RemoteCoreTest` (gói bản 8 không có `dayGroups`/`meta`, gói đời mới số 11); sửa `CreateProgramScreen` (tách `daysHint` thành `Text` riêng thay `supportingText`); tách test giao diện sang `Ban16bBuoc1UiTest.kt`.
  - `dc01f81`: sửa nút Hoàn tác khi tải mẫu trong `ProgramScreens.kt` dùng `Courses.dropProgram` (tránh gọi `Scheduler.reschedule` 2 lần); trong `Ban16bBuoc1UiTest.kt` chờ `Scheduler.reschedule` thả `Mutex` xong hẳn trước khi kết thúc test (hết treo `BanMoiTest`).
  - `faff623`: chuyển test gọi `Lang.set` (`everyPresetNameLabelAndBellHasEnglishTranslationAndRoundTripsToVi`) sang `Ban16bBuoc1UiTest.kt` (có `createComposeRule` và dọn trạng thái như Lần 28 trong `DefaultNameTest.kt`), bỏ `Lang.set` khỏi `Ban16bBuoc1Test.kt` (hết lỗi `Compose did not get idle` ở `CloudTest`); thêm `createProgramWithDayCountCreatesNDays` trong `Ban16bBuoc1Test.kt` và giữ `createProgramScreenHas3FieldsAndValidatesHint` kiểm tra giao diện 3 ô ở `Ban16bBuoc1UiTest.kt`.
- **Các lượt Kiểm thử (GitHub Actions):**
  - `51765367384` (`8731de5`): đã hủy (lỗi `.github/nang-cap.sh` còn kiểm bản 9, lỗi `supportingText`, treo test do khóa `Scheduler`).
  - `51770369916` (`7fdbdad`): đã hủy (2 job nâng cấp, máy ảo, Worker đã xanh; job unit test kẹt khóa `Scheduler` sau `Ban16bBuoc1UiTest`).
  - `51773487156` (`dc01f81`): đã hủy (hết treo `BanMoiTest` — 14/14 bài `BanMoiTest`, `ChannelTest`, `ChuongKeuTest` đều qua; tới `CloudTest` lỗi `Compose did not get idle` do `Ban16bBuoc1Test` gọi `Lang.set` không có Compose rule).
  - `51775858814` (`faff623`): chủ dự án bảo tạm dừng để bàn giao. Ở lượt này, job `Dựng, lint, unit test` (`160063708387`) chỉ lỗi mạng tạm thời `HTTP 429 Too Many Requests` khi tải `org.robolectric:nativeruntime-dist-compat:1.0.16` từ Maven Central (không phải lỗi mã).
- **Quyết định chủ dự án đã chốt trong phiên này:**
  - Đồng ý tiếng Anh của "Nhạc thiền chung" là `"Group sitting audio"`.
  - Bổ sung cho **Bước 3, Mục E** (đã ghi vào `KE-HOACH-v1.6b.md`, chưa dựng giao diện ở Bước 1): riêng Ngày 1 khóa 10 ngày ở màn Hôm nay có nút chọn đổi thiền chung buổi chiều thành 14:00, mặc định 14:30 (dữ liệu `thienChungNgay1` đã nằm sẵn trong `meta` của mẫu).
  - Giữ nguyên chưa tăng `versionCode` (147), chưa phát hành, chưa đụng Cloudflare, chưa sang Bước 2.
- **Việc tiếp theo cho AI tiếp quản:**
  1. Kiểm tra run `51775858814`; chạy lại job lỗi (rerun failed jobs) hoặc kích hoạt Kiểm thử cho `faff623` và theo dõi tới khi cả 5/5 việc xanh. Nếu có lỗi test thật thì sửa gọn một lượt, biên dịch tại chỗ rồi đẩy lại.
  2. Khi cả 5/5 việc xanh: đánh `[x]` cho Bước 1 (các mục A, B, C, D, I, AN, K và dòng Bước 1 ở mục 5) trong `KE-HOACH-v1.6b.md`, cập nhật `BAN-GIAO-v1.4.md` và `LENH-TIEP-TUC.md`, đẩy lên `ban-1.4`.
  3. DỪNG, báo chủ dự án và hỏi chọn làm Bước 2 riêng hay gom Bước 2+3 (cần chủ dự án duyệt Mẫu 43 trước nếu gom).

## Lần 75, 25/12/2026: nhận lại dự án, soát mã bước 1 và rà lại kế hoạch

- Chủ dự án giao lại dự án (nguyên văn): "Tieps nhận lại dự án xem AI khác làm đến đâu rồi" và "hyax xme xét lại toàn bộ kế hoạch nhé".
- **Test bước 1:** chạy đủ bộ test chính hai app trong máy ảo của AI (573 + 55 bài). Trượt 2: `LoiNhoTest.changeDayKeepsTheCourseCopy` do mẫu 10 ngày mới có Ngày -1 nên khóa xếp ngày mai đã tính là đang chạy (sửa test: xếp trước 5 ngày); `NhacSaoLuuTest.orphanMusicIsCleanedButUsedFilesStay` do máy ảo không để UTF-8 (đặt `LC_ALL=C.UTF-8` là xanh, app không lỗi). Chạy lại cả hai: xanh.
- **Soát mã bước 1** (`8731de5` đến `faff623`): so 8 mẫu, 418 chuông với mục 6 của tài liệu đề xuất bằng máy, khớp giờ, tên, tiếng chuông; khác biệt đều có chủ đích (Doha theo ngày khóa, tên Nhạc thiền chung). Migration 9→10 chỉ thêm cột. Gộp, tách ngày có Hoàn tác. Tắt hay bật chuông cuối ở một nhóm giữ nguyên giờ từng ngày. Không test nào bị xóa.
- **Sửa 4 chỗ còn hiện tên chuông tiếng Việt khi app để tiếng Anh** (mục C): thẻ trùng chuông khi xếp khóa (`ScheduleScreens.kt`), câu trùng giờ ở ngày chung (`Courses.kt`), dấu ⚠ với chuông hôm trước, hôm sau (`Overlap.kt`), dòng Lịch sử khi Bell Remote bỏ qua chuông (`BellActs.kt`). Tiếng Việt không đổi.
- **Rà kế hoạch:** kết quả ở mục 10 của `KE-HOACH-v1.6b.md`.
- Chưa phát hành, không đổi versionCode, không đụng Cloudflare.
- **Cách test đổi từ sau bước 1:** chạy bộ test chính trong môi trường làm việc của AI, xanh rồi mới đẩy; GitHub kiểm lại đủ 5 việc trước khi phát hành (mục 5 của kế hoạch).
- Chủ dự án phê duyệt hết, làm liền đến APK 1.6b (nguyên văn): "Toàn quyền mọi thứ đến khi ra file apk 1.6b nhé - tôi phê duyệt hết nhé".
- Thêm mục BB (giờ 12 giờ AM/PM hoặc 24 giờ trong Cài đặt), làm ở bước 3; nhắc lại nút chọn 14:30 hoặc 14:00 ở Hôm nay của Ngày 1 (mục E).

## Lần 76, 25/12/2026: bản 1.6b, bước 2 (lịch và mẫu khóa)

- **G:** `Presets.lastDayCut` đọc, ghi giờ về chuông ngày thường trong `Program.meta`; `Plan.of` chia ngày cuối thành hai phần (`DayPlan.backFrom`). Có khóa khác bắt đầu đúng ngày đó thì theo khóa đó. Chế độ mặc định nhiều ngày bắt đầu lại từ chính ngày đó. Chuông thêm ở Hôm nay sau giờ chuyển được ghi vào chuông ngày thường; dời chuông qua giờ chuyển thì báo, không lưu (`BellSaver.submit`).
- **T:** `Courses.Info.live` (từ Ngày 0) và `prep` (ngày chuẩn bị). Ngày chuẩn bị trống chuông thì chạy ngày thường và chưa tạo bản riêng.
- **Q:** ô gõ ngày `ui/DateInput.kt`; lịch và danh sách tính từ `Info.shownFirst`; bỏ hộp lịch thứ hai.
- **U:** dấu nội dung mẫu theo từng khóa trong Prefs (`runMark`), `Courses.pendingEdit`; nút dài của `InfoCard` nằm dưới chữ.
- **AK:** `Courses.cuts`, `cutOf`, `withCut`; mốc cắt ghi vào `course_run.meta` (`catNgay`, `catTu`), chỉ có hiệu lực đúng ngày đã hỏi. Bảng hỏi `CutSheet`.
- **P:** ⋮ › Thêm, bớt ngày.
- Test mới: `Ban16bBuoc2Test` (15), `Ban16bBuoc2UiTest` (4, có ảnh). Test sửa theo bố cục mới: `ScheduleListTest`, `SuaGiaoDienTest`, `RaSoatThu5Test`. Cả bộ chạy tại chỗ trượt 7 (6 do chữ, bố cục đã đổi, 1 lỗi thật: ô ngày để trống), sửa xong chạy lại các lớp đó đều xanh.
- Hướng dẫn trong app chưa sửa theo, làm ở bước 7. Mẫu đã cài từ 1.6a chưa có giờ ngày cuối: bật ở Ngày cuối của mẫu, hoặc tải lại mẫu.

## Lần 77, 25/12/2026: bản 1.6b, đợt 1 (bước 3 Hôm nay, Sửa chuông, Cài đặt; bước 6 Mở đầu thiền chung)

- **R, AM, AP:** `BellScope` trong `data/DayOps.kt`, bảng hỏi `ui/ScopeAsk.kt`, ghi chú "Từ mai" `data/LaterNote.kt`. Chuông chưa kêu: Chỉ hôm nay / Hôm nay và các ngày sau. Chuông đã kêu: Chỉ ngày mai / Tất cả các ngày sau. Mẫu khóa không đổi.
- **E:** `data/CourseOpt.kt`, `ui/CourseOptUi.kt`. Mặc định 14:30 và có Doha. Khung hỏi ở Hôm nay từ Ngày 0 tới 13:40 Ngày 1, sau đó Doha chỉ còn trong ⋮. Lưu trong `course_run.meta` và `Program.meta`, chỉ mẫu có `tuyChon` mới có.
- **M:** `ui/ExtraSong.kt`: nhạc dài hơn 2 phút có Một bài / Mỗi ngày một bài và Kết thúc lúc; nút Thêm bài 2, Bỏ bài này.
- **N, AH:** bỏ Dời giờ ở App chuông và Màn trực (`DutyActivity`). Dùng app làm màn hình chính, Ghim màn hình ra Cài đặt, nhóm Máy đặt cố định. App chuông vẫn hiểu lệnh dời cả ngày của Bell Remote cũ.
- **BB:** `Hours.kt`: chỉ đổi cách hiện; dữ liệu, Lịch sử, lệnh từ xa luôn 24 giờ (`Hours.stored`, `Hours.raw`).
- **F:** `data/OpenGs.kt`. Khóa giải lấy từ biến môi trường `OPEN_GS_KEY` lúc dựng, chỉ ở App chuông; không có khóa thì ẩn bài và mẫu Nhạc thiền chung chỉ còn phần tụng. File trong máy vẫn mã hóa, giải trong bộ nhớ lúc phát. `build.yml` báo lỗi và dừng khi dựng bản phát hành mà thiếu secret.
- Worker (`cloudflare/worker/src/khoa.js`): X (header `X-Device`), AX (bảng `k_tkb`, `k_rieng`; đường `lich/<khóa>/<mã>`, `chu/khoa/<khóa>/tkb`). 44 test xanh. Chưa triển khai.
- Test mới: `Ban16bBuoc3Test` (9), `Ban16bBuoc3UiTest` (10, có ảnh), `tkb.test.mjs` (4). Chạy cả bộ tại chỗ hai app: trượt 10, đều do chữ và bố cục đã đổi hoặc test để lại dữ liệu cho nhau; sửa xong chạy lại các lớp đó đều xanh.
- Hướng dẫn trong app chưa sửa theo, làm ở đợt 4.

## Lần 78, 25/12/2026: bản 1.6b, đợt 2 (bước 4 Quản trị, Bell Remote, Worker)

- **Worker đã triển khai:** thay đúng `khoa.js`, giữ đủ 7 binding, cron 15 phút, ngày tương thích 2025-11-01; SHA-256 của ba file trên máy chủ khớp kho mã. Đường cũ của app 1.6a không đổi.
- **V:** `data/Pin.kt`, `Prefs.pinEnc`: PIN lưu thêm một bản mã hóa để xem lại ở Quản trị; không vào bản sao lưu. PIN đặt từ bản cũ thì đặt lại một lần mới xem được.
- **X, Y:** `Khoa.device`, header `X-Device`: máy chủ có mục Khóa ngắn ngày ở đầu Cài đặt, máy được cấp thì nằm trong Xem thêm, máy khác không thấy gì. **AT:** báo chỗ vào một lần sau khi kích hoạt.
- **BA, N:** màn điều khiển: liên lạc, pin, âm lượng vào trong ô chuông kế tiếp; hai nút Đánh, Dừng thấp lại; hàng nút Dời giờ, Bỏ qua, Tạm tắt, Âm lượng; Dời giờ chỉ dời chuông kế tiếp.
- Test mới: `XemPinTest` (2), `ChuTest` thêm 3, `RemoteUiTest` sửa theo bố cục mới. Chạy cả bộ tại chỗ: 671 bài, không trượt.

## Lần 79, 25/12/2026: bản 1.6b, đợt 3 (bước 5 Khóa ngắn ngày; đổi cách hỏi Doha)

- **Doha, thiền chung Ngày 1 (mục E, đổi theo góp ý mới):** đổi tên thành "Bật Doha buổi sáng". Không hỏi lúc xếp lịch hay chuẩn bị khóa nữa; chỉ hỏi ở Hôm nay từ Ngày −1 tới 13:40 Ngày 1. Bell Remote đặt được từ xa: lệnh `course_opt`, trạng thái `opt` (`tuxa/BellActs.kt`, `BellLink.kt`, `remote/Control.kt`).
- **Worker đã triển khai:** thêm một dòng hạn lệnh `course_opt` trong `remote.js`; giữ đủ 7 binding, cron 15 phút; SHA-256 ba file khớp kho mã.
- **Màn chạy khóa (Z, AB đến AG, AQ đến AS, AU, AV):** `khoa/KhoaRun.kt` viết lại (bài gần giờ nhất, giữ bài vừa xong 5 phút, nhảy bài, đổi bài, sửa giờ hôm nay, hoàn tác), giao diện ở `khoa/KhoaRunUi.kt`. Sửa lỗi 1.6a: để Tự động mà lỡ một bài thì các bài sau không được hẹn giờ. Buổi lưu từ 1.6a vẫn đọc được.
- **Lịch của khóa (AA, AW, AX, AZ):** `khoa/KhoaLichUi.kt`: ô như chuông trong ngày, chọn và thêm thời khóa biểu, File âm thanh, nút Bắt đầu khóa thiền.
- **Máy chủ (AX, AY, AZ):** `remote/ChuScreens.kt`: mỗi thời khóa biểu một trang; vào Soạn khóa từ ⋮ của lịch khóa (`KhoaLink`); tải file lên mà giờ đó đã có bài thì chỉ thêm vào File âm thanh.
- Test: `KhoaTest`, `ChuTest`, `Ban16bBuoc3UiTest`, `RemoteUiTest` thêm và sửa theo màn mới; bài Dời cho vừa và kiểu phát riêng từng bài bỏ theo quyết định, thay bằng bài mới cho thời khóa biểu và chạy khóa. Chạy cả bộ tại chỗ: 689 bài, không trượt.
- Hướng dẫn trong app chưa sửa theo, làm ở đợt 4.

## Lần 80, 25/12/2026: bản 1.6b, đợt 4 (hướng dẫn, kiểm thử)

- **Hướng dẫn 1.6b, Việt và Anh:** 6 file `huong-dan/*-v1.6b*.md` (bản 1.6 giữ nguyên để xem lại), chép y nguyên vào app; GuideTest, GuideEnTest, HomeModeTest, RemoteAppTest so với file mới. Mục 8 đổi tên "Máy đặt cố định và chống bấm nhầm". Có đoạn dặn máy cập nhật từ 1.6a phải bấm Tải về ở Mẫu có sẵn mới có mẫu Khóa 10 ngày mới.
- **Test máy ảo:** lượt 51785999388 trượt 3 bài của UiFlowTest vì app đổi theo kế hoạch: bấm Lưu thì hỏi "Thêm cho ngày nào?", màn mẫu khóa không còn dòng "Ngày bắt đầu khóa". Sửa test bấm theo màn mới, điều kiện kiểm dữ liệu giữ nguyên.
- **Kiểm thử nâng cấp:** thêm bản cũ v1.6a, nên trên GitHub giờ có 6 việc.
- Không chạy lint cùng lúc với bộ test trong môi trường làm việc của AI: máy hết bộ nhớ, Gradle bị tắt.

## Lần 81, 25/12/2026: sửa test treo trên GitHub

- Kiểm thử run 51790344772 (commit `e5cc915`): 5 việc xanh (máy ảo, Worker, nâng cấp từ v1.4.1, v1.5, v1.6a), đỏ "Dựng, lint, unit test": từ `CloudTest` trở đi mọi test giao diện báo "Compose did not get idle".
- Nguyên nhân ở test, không ở app: `BanMoiTest` đổi bộ màu (trạng thái Compose) mà không chạy hết việc của luồng chính. Trước đây không lộ vì chưa có test giao diện nào chạy trước nó trong cùng JVM. Sửa: hàm chung `drainCompose()` ở `ChoLuongChinh.kt`, gọi lúc dọn dẹp. Điều kiện kiểm giữ nguyên.
- Test tại chỗ chạy 3 luồng nên không thấy lỗi này. Trước khi đẩy lần cuối phải chạy 1 luồng như GitHub (`maxParallelForks = 1`): đã chạy, cả hai app xanh.
- Chủ dự án báo đã thêm secret `OPEN_GS_KEY`.

## Lần 82, 25/12/2026: phát hành 1.6b, rà lại logic

- **Kiểm thử** run 51795421182 (commit `278d696`): đủ 6 việc xanh.
- **Dựng APK** run 51796909026 (số 48): lần 1 trượt vì Maven Central báo 429 (quá nhiều lượt tải), chưa phát hành gì; lần 2 xong. Log ghi "Khóa bài Mở đầu thiền chung: có".
- **Đã kiểm hai APK tải từ release:** versionCode 148, 1.6b, đúng mã gói, cùng chứng chỉ ký với 1.6a (`5b541fdcb0d2…`), SHA-256 khớp `latest.json` (App chuông `f23a1f30f102…`, Bell Remote `e221961b2344…`). Bốn kênh cập nhật đều trả versionCode 148.
- **Chưa thử trên điện thoại thật:** chuông khi tắt màn hình, loa Bluetooth, Bell Remote, bài Mở đầu thiền chung.
- **Rà lại logic (chỉ đọc và thử, chưa sửa mã). Hai lỗi nhỏ đã tái hiện bằng test tạm:**
  1. `DayShift.preview` không xét giờ về chuông ngày thường (`Plan.DayPlan.backFrom`): ngày cuối Khóa 10 ngày, dời chuông 6:30 từ Bell Remote từ 90 phút trở lên thì chuông qua mốc 8:00, máy báo đã dời nhưng chuông biến mất. Sửa chuông ở Hôm nay đã chặn việc này (`BellSaver.submit`), lệnh dời thì chưa.
  2. `Plan.runRestarts` tính vòng ngày thường từ các lịch khóa còn trong máy: chương trình ngày thường nhiều ngày mà xóa một khóa đã qua (hay tự dọn sau 6 tháng) thì hôm nay nhảy sang ngày khác. Chương trình một ngày không bị.
- **Đề xuất, chờ chủ dự án duyệt:** bài phát thêm (Doha) chưa tải về thì im thay vì đánh 1 tiếng lúc 6:34; chuông trễ quá lâu thì không kêu nữa mà ghi là lỡ (hiện trễ bao lâu vẫn kêu); dòng "Kêu ra" ở Hôm nay đang cắt tên loa dài bằng "…".
- **Dọn mã đầu bản sau (không ai gọi):** `durText`, `duty`, `wakeHelp`, `noCourseDay`, `unhandle`, `usesActive`, `dismissRingFailed`. Chỉ test gọi: `openFromNotification`, `numberedHelp`, `protectHelp`, `seekHelp`, `Updater.reset`, `Updater.setState`, `Prefs.hidePause`.

## Lần 83, 25/12/2026: lỗi gộp, tách ngày của 1.6b, gom việc cho bản sau

- Chủ dự án báo gộp, tách ngày không có tác dụng. Đã tái hiện bằng test bấm thật và tìm ra nguyên nhân (mục A1 của `KE-HOACH-BAN-SAU.md`). Chưa sửa mã theo yêu cầu: gom hết rồi code ở bản mới.
- Soát cả app tìm chỗ viết cùng kiểu: thêm A2, A3. Ghi hai yêu cầu mới B1, B2.
- Quy tắc từ nay: việc ghi dữ liệu bấm từ bảng kéo lên hay hộp thoại không được chạy bằng scope của chính bảng đó nếu bảng đóng trước khi ghi xong.

## Lần 84, 25/12/2026: thêm yêu cầu xem lại chỗ chưa gửi

- Thêm mục B3 vào `KE-HOACH-BAN-SAU.md`: xem được từng thay đổi chưa gửi rồi mới gửi hoặc bỏ. Chưa sửa mã.

## Lần 85, 25/12/2026: cách đếm chỗ chưa gửi

- B3: một việc người dùng làm là một chỗ, dù kéo theo nhiều chuông. Chưa sửa mã.

## Lần 86, 25/12/2026: thêm A6 đến A8, bỏ thanh vạch chuông (Mẫu 45)

- Soát tiếp các chỗ bấm mà không có tác dụng, chỉ đọc mã: thêm A6, A7, A8 vào `KE-HOACH-BAN-SAU.md`. Chủ dự án dặn giai đoạn này chỉ ghi nhận lỗi, không chạy thử; bài thử bấm tự động đã dừng giữa chừng và gỡ khỏi kho.
- Yêu cầu mới B4: bỏ thanh 24 giờ ở mẫu khóa. Đã vẽ Mẫu 45 (3 kiểu, 6 màn), chờ chọn. Chưa sửa mã.

## Lần 87, 25/12/2026: chọn kiểu 1 của Mẫu 45

- Chủ dự án chọn kiểu 1 (chỉ còn chữ) cho thẻ mẫu khóa. Thêm đề xuất C5 về dòng "Ngày cuối", chờ duyệt. Chưa sửa mã.

## Lần 88, 25/12/2026: Ngày cuối vào nút ba chấm (Mẫu 46)

- Chủ dự án muốn chỗ chọn Ngày cuối nằm trong nút ba chấm, không hiện ở ngoài. Đề xuất C5 chuyển thành yêu cầu B5. Đã vẽ Mẫu 46 (3 màn), chờ duyệt. Chưa sửa mã.

## Lần 89, 25/12/2026: thu gọn lịch tháng (Mẫu 47)

- Yêu cầu mới B6: màn Lịch khóa thiền không luôn hiện bảng lịch tháng. Đã vẽ Mẫu 47 (3 màn), chờ duyệt. Chưa sửa mã.

## Lần 90, 25/12/2026: chỗ đặt lịch tháng (Mẫu 48)

- B6: lịch tháng nằm dưới khóa đang chạy, trên danh sách lịch đã xếp. Mẫu 48 (3 màn) thay Mẫu 47, chờ duyệt. Chưa sửa mã.

## Lần 91, 25/12/2026: khóa đang chạy đứng yên khi vuốt (Mẫu 49)

- Yêu cầu mới B7: thẻ khóa đang chạy nhỏ lại và đứng yên ở trên khi vuốt lịch. Mẫu 49 (3 màn) gồm cả B6, thay Mẫu 48, chờ duyệt. Chưa sửa mã.

## Lần 92, 25/12/2026: nút Đã tải ở Mẫu có sẵn (Mẫu 50)

- Yêu cầu mới B8: tải mẫu về vẫn thêm vào danh sách, nút đổi thành Đã tải. Chủ dự án đồng ý cách làm. Đã vẽ Mẫu 50 (3 màn). Chưa sửa mã.

## Lần 93, 25/12/2026: thêm mẫu thiếu nhạc thì hỏi tải (Mẫu 51)

- Yêu cầu mới B9: thêm mẫu khóa mà máy chưa có đủ nhạc thì báo để tải. Đã vẽ Mẫu 51 (3 màn), chờ duyệt. Chưa sửa mã.

## Lần 94, 25/12/2026: báo thiếu nhạc ở đủ các chỗ (Mẫu 52)

- Yêu cầu mới B10 (bắt đầu khóa ngay hôm nay), B11 (sửa chuông), B12 (câu ghi trong Lịch sử chuông). Đã vẽ Mẫu 52 (3 màn), chờ duyệt. Chưa sửa mã.

## Lần 95, 25/12/2026: rà thêm hai app, 14 đề xuất

- Chủ dự án nhờ xem còn chỗ nào nên chỉnh ở cả hai app. Đã đọc mã các màn, ghi C5–C18 vào `KE-HOACH-BAN-SAU.md`, tất cả chờ duyệt. Chưa chạy thử, chưa sửa mã.

## Lần 96, 25/12/2026: mã PIN từ xa, tự đặt mật khẩu, thu hồi quyền (Mẫu 53)

- Yêu cầu mới B13 (Bell Remote xem được mã PIN máy chuông), B14 (người dùng tự đặt mật khẩu vào khi máy chủ chưa đặt), B15 (máy chủ có nút Thu hồi quyền và Xóa máy). Vẽ luôn phần còn thiếu của B2. Mẫu 53 (4 màn), chờ duyệt. C13 gộp vào B13. Chưa sửa mã.

## Lần 97, 25/12/2026: mục cấp quyền hiện ngay sau khi kích hoạt máy chủ

- Chủ dự án nói rõ thêm B2: kích hoạt máy chủ xong là mục xem và cho phép các app dùng khóa ngắn ngày hiện luôn ở ngoài Cài đặt. Đã ghi cách làm vào B2, dùng Mẫu 53.3, không vẽ mẫu mới. Chưa sửa mã.

## Lần 98, 25/12/2026: thu hồi quyền ngay trong danh sách máy (Mẫu 54)

- Chủ dự án muốn xem và thu hồi ngay tại danh sách máy đã cho phép. Ghi thêm vào B15, vẽ Mẫu 54 (3 màn) thay màn danh sách của Mẫu 53, chờ duyệt. Chưa sửa mã.

## Lần 99, 25/12/2026: đặt tên máy, nhấn giữ để thu hồi hoặc xóa (Mẫu 55)

- Chủ dự án muốn bấm vào máy là đặt được tên để biết của ai, và nhấn giữ thì hiện Thu hồi quyền, Xóa máy. Ghi vào B15, vẽ Mẫu 55 (4 màn) thay Mẫu 54 và màn 53.4, chờ duyệt. Ô tên đã có ở bản 1.6b nhưng có lỗi A3 (bấm quay lại có thể không lưu). Chưa sửa mã.

## Lần 100, 25/12/2026: lỗi Tạo mã khác và lấy lại máy đã xóa (Mẫu 56)

- Chủ dự án báo bấm Tạo mã khác không thấy mã mới: ghi lỗi A9 (tìm bằng đọc mã, chưa test). Hỏi cách lấy lại máy đã xóa: đề xuất B16, mục Máy đã xóa giữ 30 ngày. Vẽ Mẫu 56 (4 màn), chờ duyệt. Chưa sửa mã.

## Lần 101, 25/12/2026: Máy đã xóa để dưới cùng, luôn thu gọn (Mẫu 57)

- Chủ dự án muốn mục Máy đã xóa nằm dưới cùng và luôn ẩn. Sửa B16, vẽ Mẫu 57 (3 màn) thay 56.3 và 56.4, chờ duyệt. Chưa sửa mã.

## Lần 102, 25/12/2026: lấy lại cả máy chuông đã xóa (Mẫu 58)

- Chủ dự án duyệt Mẫu 53.1, 53.2, 53.3, 55, 56.1, 56.2, 57 và nói Máy đã xóa phải gồm cả máy chuông đang điều khiển. Ghi B17, lỗi A10 (tìm bằng đọc mã, chưa test), vẽ Mẫu 58 (4 màn), chờ duyệt. Duyệt mẫu chưa phải là cho code; chưa sửa mã.

## Lần 103, 25/12/2026: xóa hẳn máy chuông (Mẫu 59)

- Chủ dự án đồng ý: xóa hẳn máy chuông thì không tự hiện lại dù có mạng, muốn dùng lại phải ghép lại; máy chuông trong Máy đã xóa không tự mất sau 30 ngày. Sửa B17, vẽ Mẫu 59 (3 màn) đổi câu chữ của Mẫu 58. Chưa sửa mã.

## Lần 104, 25/12/2026: Mẫu 60, màn Sửa chuông gọn lại

- Chủ dự án yêu cầu: bài 1 cũng chọn được mỗi ngày một bài; Bắt đầu lúc / Kết thúc lúc nằm ngang ô giờ, kiểu xổ chọn; vẽ lại cho bớt rối. Ghi thành B18.
- Đọc mã: `MainSong` ẩn lựa chọn khi bài 1 từ 2 phút trở xuống, đó là lý do chuông ngắn không thấy "Mỗi ngày một bài".
- Mẫu 60 bỏ phím −1, +1, đưa Tạo bản sao và Xóa chuông vào nút ba chấm. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 105, 25/12/2026: Mẫu 61, ô lớn hiện thời gian phát của chuông

- Chủ dự án góp ý Mẫu 60: cần một ô lớn hiện thời gian phát của chuông. Mẫu 61 thêm ô này ở đầu màn, chỉ để xem; sửa giờ ở thẻ từng bài. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 106, 25/12/2026: Mẫu 62, chỉnh giờ ngay trong ô lớn

- Chủ dự án góp ý: ô lớn không chỉ để xem mà phải sửa giờ được, xem lại màn sửa giờ hiện tại. Mẫu 62 giữ hàng −5, −1, giờ, +1, +5 của app, gắn chỗ xổ Bắt đầu lúc / Kết thúc lúc vào cùng ô, bỏ ô giờ lặp ở bài 1. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 107, 25/12/2026: Mẫu 63, bỏ phím cộng trừ, gõ thẳng giờ

- Chủ dự án: khóa thiền nhiều khu cần lệch 1 phút hoặc nhiều hơn, bỏ hẳn phím cộng trừ cho đỡ rối. Mẫu 63 bỏ hết các phím này ở ô lớn và ở bài 2, chạm ô giờ là gõ. Thẻ Bài 1 thêm dòng "Phát … đến …".
- Gõ ô lớn vẫn dời cả bộ chuông như bản 1.6b (`Timeline.shift`). Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 108, 25/12/2026: Mẫu 64, độ dài cùng dòng tên bài

- Chủ dự án góp ý Mẫu 63: độ dài bài để cùng dòng với tên bài, không xuống dòng. Mẫu 64 sửa đúng chỗ đó, còn lại như Mẫu 63. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 109, 25/12/2026: Mẫu 65, giờ to nằm chính giữa

- Chủ dự án góp ý Mẫu 64: giờ to phải căn giữa, không lệch phải. Mẫu 65 căn giữa giờ to, chỗ xổ Bắt đầu lúc / Kết thúc lúc nằm ngay trên giờ. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 110, 25/12/2026: Mẫu 66, Mỗi ngày một bài lấy cả nhóm nhạc

- Chủ dự án hỏi bảng Mỗi ngày một bài có còn thêm cả nhóm như app hiện tại không. Có: `ExtraSong.kt` có nút "Lấy cả nhóm" cho mọi nhóm có từ 2 bài đã tải. Các mẫu trước chỉ vẽ một nút với tên nhóm sai; Mẫu 66 vẽ đủ bốn nhóm với tên và số bài theo `ban-1.3/list.json`. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 111, 25/12/2026: Mẫu 67, giờ to chỉ là giờ bắt đầu phát

- Chủ dự án: ô giờ to không có lựa chọn Bắt đầu lúc / Kết thúc lúc, chỉ hiện lúc bắt đầu phát; lựa chọn để ở phần nhạc chuông. Mẫu 67 đưa lựa chọn vào thẻ từng bài, ô giờ kết thúc của bài 1 chỉ hiện khi chọn Kết thúc lúc. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 112, 25/12/2026: Mẫu 68, chọn cả nhóm hoặc từng bài, có nhạc tự thêm

- Chủ dự án nhắc bảng Mỗi ngày một bài phải có cả lấy cả nhóm, chọn từng bài và nhạc tự thêm. Mẫu 68 gộp màn Sửa chuông của Mẫu 67 với bảng này, thêm nhóm Tự thêm và gập các nhóm lại. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 113, 25/12/2026: Mẫu 69, giờ bắt đầu của bài 1 in mờ

- Chủ dự án: không ghi "Bắt đầu lúc giờ trên", chỉ ghi "Bắt đầu lúc" kèm giờ, in mờ khi trùng giờ to. Mẫu 69 sửa đúng chỗ đó. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 114, 25/12/2026: Mẫu 70, mặc định đơn giản, có Tùy chọn thêm

- Chủ dự án: mặc định chỉ hiện chọn chuông thật đơn giản, bấm tùy chọn thêm mới hiện Bắt đầu lúc, Thêm bài 2. Mẫu 70 làm đúng vậy; chuông đang dùng các phần đó thì mở sẵn. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 115, 25/12/2026: Mẫu 71, chọn Mỗi ngày một bài vẫn ở màn Sửa chuông

- Chủ dự án: chọn Mỗi ngày một bài thì màn giữ nguyên, chạm vào nhạc chuông mới hiện danh sách, trong đó có lấy cả nhóm. Mẫu 71 sửa đúng vậy. Cập nhật B18. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 116, 25/12/2026: Mẫu 72, Bell Remote hiện các chuông sau đó

- Chủ dự án báo khoảng trống giữa màn điều khiển Bell Remote bị phí. Thêm mục B19 và Mẫu 72: hiện tối đa 4 chuông sau chuông kế tiếp, dữ liệu máy chuông đã gửi sẵn. Đề xuất C16 gộp vào B19. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 117, 25/12/2026: Mẫu 73, xem các thay đổi trước khi gửi

- Chủ dự án muốn xem có bao nhiêu lệnh gửi và từng lệnh là gì. Mẫu 73 vẽ mục B3: danh sách thay đổi cũ thành mới, bỏ từng cái, bỏ tất cả, kết quả sau khi gửi. Đổi thiền chung chiều 14:30 sang 14:00 tính là 1. Chờ duyệt.
- Chỉ sửa tài liệu và mockup, chưa sửa mã app, không chạy test app.

## Lần 118, 25/12/2026: bản 1.6c, viết xong toàn bộ mã

- Chủ dự án duyệt làm bản 1.6c, giao toàn quyền tới khi ra file APK. Kế hoạch và thứ tự làm: `KE-HOACH-v1.6c.md`. Làm: A1 đến A10, B1 đến B19, C5 đến C12, C14, C15, C17. Không làm: C1, C2, C18 (đổi cách chuông kêu, cần chủ dự án chọn riêng), C3, C4.
- **Bước 1:** 6 nút gộp, tách ngày và các bảng cùng kiểu chạy xong việc rồi mới đóng bảng (`DayGroupSheets.kt`, `ProgramScreens.kt`); `Plan.keepAnchor` giữ mốc ngày khi xóa khóa đã qua; đổi thiền chung Ngày 1 gặp trùng phút thì báo (`CourseOpt.SameMinute`).
- **Bước 2:** mẫu khóa bỏ thanh 24 giờ, Ngày cuối vào ⋮, lịch tháng thu gọn, thẻ khóa đang chạy đứng yên, Đã tải ở Mẫu có sẵn, báo thiếu nhạc và tải ngay (`ui/SoundNeed.kt` mới).
- **Bước 3:** Sửa chuông theo Mẫu 62 đến 71 (`EditBellScreen.kt`, `ExtraSong.kt`).
- **Bước 4:** Worker: xóa tạm và lấy lại máy (bảng `gone`, `k_xoa`), xem PIN (`pin_get`, mã hóa cho đúng máy hỏi), tải nhạc từ xa (`sounds_get`), app tự đặt mật khẩu vào. Đường dẫn cũ giữ nguyên. 50 test Worker xanh.
- **Bước 5:** Bell Remote: danh sách thay đổi chưa gửi (`Changes.kt`, `ChangesUi.kt`), khung Sau đó, Máy đã xóa, xem và đổi PIN, xử lý âm lượng và thiếu nhạc ngay ở Kiểm tra máy, khóa app chờ 30 giây sau 5 lần sai.
- **Bước 6:** Tạm tắt qua nửa đêm hỏi lại, Hoàn tác khi đổi ngày khóa, tìm không dấu trong Hướng dẫn, Tải hết cả nhóm, lọc Lịch sử chuông.
- **Test:** thêm `ChangesTest`, `Ban16cTest` và test bấm thật cho gộp tách ngày. Test Sửa chuông và khóa app sửa theo bố cục mới đã duyệt, không bỏ test nào.
- Hướng dẫn mới `huong-dan/*-v1.6c*.md`, khớp nguyên văn với app.
- **Test tại chỗ:** 636 test App chuông, 78 test Bell Remote, 50 test Worker, tất cả xanh. `GopTachUiTest` mới bấm thật cả các nút gộp, tách, có mã PIN. `FakeServer` cho Java trên máy tính gửi được PATCH như Android, nên test lưu tên chạy thật.
- **Worker đã triển khai** (25/12/2026): sửa đúng phần khác trên mã đang chạy, SHA-256 cả ba file khớp kho (`index.js` fba2d032…, `khoa.js` afc81c76…, `remote.js` 55d31fbb…) rồi mới tải; giữ đủ 7 binding, cron 15 phút, ngày tương thích 2025-11-01.

## Lần 119, 25/12/2026: sửa test máy ảo theo bố cục 1.6c

- Kiểm thử run 51822046823 (mã `f01898e`): 5 việc xanh, "Test giao diện trên máy ảo" đỏ 4 trên 13 test vì tìm chữ của bố cục cũ. `UiFlowTest` sửa theo mẫu đã duyệt: lịch tháng thu gọn (kiểm cả lúc bấm Hiện thì xổ ra), nút "Phát thử chuông này" nay là "Phát thử". Mã app không đổi, không bỏ test nào.

## Lần 120, 25/12/2026: phát hành 1.6c

- Kiểm thử run 51823677961 (mã `d1cdcdf`): xanh cả 6 việc. Dựng APK run 51825102719, số 49, versionCode 149. Release `v1.6c`, chính thức.
- **Đã kiểm hai APK tải từ release:** versionCode 149, 1.6c, đúng mã gói, cùng chứng chỉ ký với 1.6b (`5b541fdcb0d2…`), SHA-256 App chuông `4e3a20900c4c…`, Bell Remote `567b9d2ac484…`, khớp log bước dựng. Bốn kênh cập nhật, cả link chính lẫn dự phòng, đều trả 149.
- Chưa thử trên điện thoại thật: gộp tách ngày, xem PIN từ xa, tải nhạc từ xa, lấy lại máy đã xóa. Nhờ chủ dự án thử.
- Để lại cho bản sau: C1, C2, C18 (đổi cách chuông kêu, chủ dự án chọn), C3, C4.
- Phê duyệt của bản 1.6c hết từ đây.

## Lần 121, 26/12/2026: chốt việc cho bản tiếp theo

- Chủ dự án nhận C1 (bài phát thêm thiếu thì im), C2 (trễ quá 10 phút thì bỏ), C4 (dọn mã); bỏ C3 và C18. Ghi thành mục D của `KE-HOACH-BAN-SAU.md`. Chưa sửa mã, chưa có lệnh code.

## Lần 122, 26/12/2026: chốt D2, thêm D4 và Mẫu 74

- D2: chuông có bài phát thêm là một khối, trễ quá 10 phút thì bỏ cả khối.
- D4: Cổ điển nền tối chuyển sang đen như bộ Hiện đại. Mẫu 74 chụp từ app thật với màu thử, mã đã trả về như cũ. Chờ duyệt, chưa có lệnh code.

## Lần 123, 26/12/2026: bổ sung D4, thêm đề xuất D5

- D4: thêm nền thanh dưới (`Pal.nav`) còn ghi cứng màu navy. D5: mở lại app thì báo ngay chuông vừa lỡ, chờ chọn. Chưa sửa mã.

## Lần 124, 26/12/2026: Mẫu 75, bảng so màu

- Bảng so màu Cổ điển bây giờ, Cổ điển mới, Hiện đại, cả nền tối và nền sáng, có ô màu thật. Chỉ tài liệu, chưa sửa mã.

## Lần 125, 26/12/2026: nhận D5

- Chủ dự án nhận D5: mở lại app thì báo ngay chuông vừa lỡ, có Đánh bù, không tự kêu. Chưa sửa mã, chưa có lệnh code.

## Lần 126, 26/12/2026: Mẫu 76, nền tối Cổ điển tinh tế hơn

- Chủ dự án gửi ảnh app tối để tham khảo chữ và khung. Mẫu 76 chụp từ app thật với màu thử, có cách A và B cho chuông kế tiếp. Mã đã trả về như cũ. D4 cập nhật mã màu mới.
- Ghi thêm một test phụ thuộc giờ máy cần sửa ở bản sau.

## Lần 127, 26/12/2026: Mẫu 77, cảnh báo đóng khung

- D6: cảnh báo ở Hôm nay đóng khung, Khắc phục và Đánh bù thành nút. Mẫu 77 chụp từ app thật với giao diện thử, mã đã trả về như cũ. Chờ duyệt.

## Lần 128, 26/12/2026: Mẫu 78, chữ to thì nút xuống dưới

- D6: chữ cảnh báo quá 2 dòng thì nút xuống dưới, rộng bằng khung. Chụp từ app thật với giao diện thử, mã đã trả về như cũ. Chờ duyệt.

## Lần 129, 26/12/2026: Mẫu 79, chuông lỡ vuốt bỏ được

- D6: chủ dự án chốt khung Khắc phục luôn hiện, khung chuông lỡ vuốt bỏ được. App chuông bỏ nút Đánh bù, Bell Remote giữ. Mẫu 79 chụp từ app thật với giao diện thử, mã đã trả về như cũ. Chờ duyệt mẫu.

## Lần 130, 26/12/2026: duyệt Mẫu 79 và nền tối cách B

- Chủ dự án duyệt Mẫu 79 (D6). Mẫu này chụp với nền tối Mẫu 76 cách B nên D4 ghi theo cách B. Chưa code, chờ lệnh làm bản sau.

## Lần 131, 26/12/2026: Mẫu 80, thứ tự danh sách mẫu khóa

- D7: chủ dự án muốn Chế độ mặc định lên đầu, rồi 10 ngày, Sati, khóa ngắn, trẻ em, khóa dài, mục khác. Mẫu 80 chụp từ app thật với thứ tự thử, mã đã trả về như cũ. Chờ duyệt.

## Lần 132, 26/12/2026: ghi rõ phạm vi Mẫu 80

- D7: thứ tự mới áp dụng cả cho các mẫu khóa đã tải về máy, kể cả mẫu tải từ trước. Vẫn chờ duyệt Mẫu 80.

## Lần 133, 26/12/2026: Mẫu 81, Quản trị hiện hết ra

- D8: chủ dự án muốn màn Quản trị hiện hết các việc, không gom vào 4 ô. Mẫu 81 chụp từ app thật với giao diện thử, mã đã trả về như cũ. Chờ duyệt.

## Lần 134, 26/12/2026: duyệt Mẫu 81

- Chủ dự án duyệt Mẫu 81 (D8, Quản trị hiện hết ra một màn). Mẫu 80 (D7) còn chờ. Chưa code.

## Lần 135, 26/12/2026: Mẫu 82, cho Bell Remote khác vào Khóa ngắn ngày

- D9: nút Gửi cho họ ở máy chủ, ô nhập 6 số tự hiện ở máy nhận. Mẫu 82 chụp từ app thật với giao diện thử, mã đã trả về như cũ. Chờ duyệt.

## Lần 136, 26/12/2026: Mẫu 83, máy chủ gọn lại

- D9 viết lại: màn máy chủ hai thẻ, cho thêm máy trong một bảng, Bell Remote bỏ mã 6 số, app chuông giữ. Mẫu 83 thay Mẫu 82. Mã app đã trả về như cũ, Worker chưa đổi. Chờ duyệt.

## Lần 137, 26/12/2026: Mẫu 84, máy chủ có thẻ Tất cả máy

- D9: ba thẻ Đã cho phép, Tất cả máy, Khóa; bỏ mục Đang chờ. Mẫu 84 thay Mẫu 83. Ghi thêm việc gộp câu hỏi D1 ở `listApps`. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 138, 26/12/2026: Mẫu 85, máy đã cài app ẩn đi

- D9: hai thẻ Máy và Khóa; danh sách máy đã cài app chỉ mở từ Cho thêm máy hoặc nút ba chấm; thêm bằng 4 ký tự hoặc chọn từ danh sách. Mẫu 85 thay Mẫu 84. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 139, 26/12/2026: Mẫu 86, tên máy tự nhận

- D9: máy chưa đặt tên thì hiện tên của điện thoại (đã có sẵn trong `model`), chủ đổi được sau. Mẫu 86 thay Mẫu 85. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 140, 26/12/2026: Mẫu 87, tách hai app

- D9: máy đã cho phép chia hai nhóm Vipassana Bell và Bell Remote. Mẫu 87 thay Mẫu 86. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 141, 26/12/2026: Mẫu 88, mã và mật khẩu của Vipassana Bell

- D9: vẽ thêm trang máy Vipassana Bell (gửi mã, tình trạng mật khẩu, đặt lại mật khẩu). Cách hoạt động giữ như bản 1.6c. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 142, 26/12/2026: Mẫu 89, bỏ mã 6 số cho cả hai app

- D9: Vipassana Bell không gửi mã nữa, chủ đặt mật khẩu lúc cho phép, họ nhập mật khẩu là vào. Bell Remote cho phép là vào. Mẫu 89 thay Mẫu 88. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 143, 26/12/2026: Mẫu 90, họ tự đặt mật khẩu được

- D9: chủ để trống mật khẩu thì họ tự đặt ở lần vào đầu; máy Vipassana Bell được cấp quyền thì không báo gì. Mẫu 90 bổ sung Mẫu 89. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 144, 26/12/2026: Mẫu 91, đánh dấu sao máy chuông

- Thêm mục D10: máy mới tự vào danh sách đã cài, chủ đánh dấu sao thì máy chuông đó mới hiện ở màn chính và mới báo. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 145, 26/12/2026: Mẫu 92, dựng lại trên màn thật

- Chủ dự án báo Mẫu 91 không khớp giao diện đã duyệt. Mẫu 92 chụp từ chính màn Bell Remote (có danh sách "Sau đó"), chỉ đổi bảng Chọn máy chuông; danh sách máy đã cài chia hai nhóm, bỏ hàng nút lọc. Khi vẽ mẫu tiếp: chụp màn thật có đủ dữ liệu, chỉ thay phần cần đổi. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 146, 26/12/2026: Mẫu 93, danh sách máy đã cài

- D10: hai mục Tất cả và Có sao, hai nhóm thu gọn được, vuốt để xóa, máy mở app lại thì tự hiện như máy mới. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 147, 26/12/2026: Mẫu 94, một màn dùng chung

- D10: trang Máy đã cài app chỉ có một bản, mở từ ba chỗ đều như nhau, có Máy đã xóa ở cuối; bỏ các danh sách trùng. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 148, 26/12/2026: chốt một nguồn máy đã cài app

- Chủ dự án chốt: giao diện từng chỗ có thể khác nhau, nhưng danh sách máy đã cài app chỉ lấy ở một nơi. Đã sửa D10 trong kế hoạch. Mã app và Worker chưa đổi. Mẫu 92, 93, 94 vẫn chờ duyệt.

## Lần 149, 26/12/2026: Mẫu 95, hai màn riêng theo việc

- Chủ dự án làm rõ: màn máy chuông có sao và màn cho phép khóa ngắn ngày khác nhau; chỉ chung nguồn dữ liệu và phần Máy đã xóa. Chữ "Có sao" đổi thành "Hay dùng". D10 viết lại theo thao tác. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 150, 26/12/2026: trả lại câu tả thẻ Khóa ở D9

- Lần 149 lỡ bỏ câu này trong kế hoạch, đã thêm lại. Không đổi gì khác.

## Lần 151, 26/12/2026: Mẫu 96, khi có gần trăm máy

- Màn Chọn máy để cho phép có hai mục Chưa cho phép và Đã cho phép; danh sách dài thì thu gọn. Ghi thêm việc gộp câu hỏi D1 cho danh sách mở nhanh khi nhiều máy (D10). Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 152, 26/12/2026: thử với 100 máy

- Chạy thử Worker giả lập với 100 và 200 máy: đăng ký, danh sách, điều khiển, báo cùng lúc đều không lỗi. Ghi ba chỗ cần sửa cho nhanh vào D10. Chưa thử trên máy chủ thật và điện thoại thật. Mã app và Worker chưa đổi.

## Lần 153, 26/12/2026: Mẫu 97, trang web quản trị

- Chủ dự án hỏi làm web để điều khiển và cài đặt máy, đăng nhập bằng ID admin và mật khẩu giống mã chủ, có cả sửa lịch chuông từng máy. Ghi thành D11. Mới là hình vẽ, mã app và Worker chưa đổi. Chờ duyệt.

## Lần 154, 26/12/2026: Mẫu 98, quản trị toàn hệ thống

- Chủ dự án muốn web quản trị mọi mặt cho hàng trăm trung tâm. Ghi thành D12, vẽ Mẫu 98 bấm thử được. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 155, 26/12/2026: Quy mô thật là 3 trung tâm

- Chủ dự án nói hiện chỉ có 3 trung tâm ở Việt Nam, khoảng 6 đến 12 máy. D12 (Mẫu 98) để tương lai. Chỉ sửa tài liệu.

## Lần 156, 26/12/2026: Mẫu 99, hai kiểu Ít máy và Nhiều máy

- Chủ dự án muốn có hai kiểu màn quản trị để chọn, sau này nhiều máy không phải sửa app. Ghi vào kế hoạch, vẽ Mẫu 99. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 157, 26/12/2026: Mẫu 100, web quản trị thiết kế riêng

- Chủ dự án muốn web theo UI UX của web, không theo app Android. Vẽ Mẫu 100 bấm thử được, ghi vào D11. Mã app và Worker chưa đổi. Chờ duyệt.

## Lần 158, 26/12/2026: Mẫu 101, ba kiểu web để chọn

- Chủ dự án loại Mẫu 100 vì nhìn loạn. Vẽ lại thoáng thành ba kiểu A, B, C cho màn Máy chuông. Mã app và Worker chưa đổi. Chờ chọn.

## Lần 159, 26/12/2026: Tạm hoãn web quản trị

- Chủ dự án tạm hoãn kế hoạch web (D11, D12). Mẫu 97 đến 101 giữ lại để xem sau. Việc còn lại là bản app sắp tới. Chỉ sửa tài liệu.

## Lần 160, 26/12/2026: Duyệt Mẫu 95

- Chủ dự án chọn Mẫu 95 cho D10. Mẫu 96, 99 và việc tăng tốc cho 100 máy để sau. Còn chờ duyệt: Mẫu 80 (D7), Mẫu 89 và 90 (D9). Chỉ sửa tài liệu, chưa code.

## Lần 161, 26/12/2026: Tổng hợp bản 1.6d (Mẫu 102)

- Bản tiếp theo tên 1.6d, 12 thay đổi (D1 đến D10): 9 đã duyệt, 3 chờ duyệt (D7 và hai phần của D9). Mẫu 102 gom danh sách và hình. Chưa có lệnh code, mã app và Worker chưa đổi.

## Lần 162, 26/12/2026: Bản 1.6d duyệt hết, Mẫu 103

- Chủ dự án duyệt mọi mẫu từ 95 trở xuống, mỗi màn lấy mẫu vẽ sau cùng. D7 và D9 chuyển sang đã duyệt. Mẫu 103 là giao diện chốt. Chưa có lệnh code, mã app và Worker chưa đổi.

## Lần 163, 26/12/2026: Rà soát tính năng, thao tác, logic

- Đọc mã cả hai app, ghi 13 đề xuất E1 đến E13 ở mục E của `KE-HOACH-BAN-SAU.md`, chờ chủ dự án chọn. Chưa chạy thử, chưa code; 1.6d vẫn gồm D1 đến D10.

## Lần 164, 26/12/2026: Chốt đề xuất rà soát

- Vào bản 1.6d: E1, E2, E4, E5, E6, E7, E10, E11. Bỏ: E3, E8, E9, E12, E13. E1, E6, E7, E10, E11 cần vẽ mẫu trước khi code. Chưa có lệnh code, mã app và Worker chưa đổi.

## Lần 165, 26/12/2026: Mẫu 105, màn phát bài

- Chủ dự án gửi ảnh màn phát bài trên máy thật và yêu cầu làm lại khung dọc, khung ngang (D13). Vẽ Mẫu 105, chờ duyệt. Mẫu 104 (mục E) vẽ sau. Mã app và Worker chưa đổi.

## Lần 166, 26/12/2026: Mẫu 106, nút phát ở dưới thanh

- Theo góp ý của chủ dự án, khung ngang của màn phát bài đưa nút xuống dưới thanh, thông tin ở trên (D13). Mẫu 106 chờ duyệt. Mã app và Worker chưa đổi.

## Lần 167, 26/12/2026: Mẫu 107, nâng nút khung ngang

- Chủ dự án báo nút khung ngang của Mẫu 106 sát mép dưới. Mẫu 107 chừa 30 dp ở dưới, chờ duyệt. Mã app và Worker chưa đổi.

## Lần 168, 26/12/2026: Tự chuyển bài khi đang tạm dừng

- Thêm D14 vào bản 1.6d: Khóa ngắn ngày, chế độ Tự bấm, đang tạm dừng mà tới giờ bài kế thì tự chuyển, vẫn chờ bấm phát. Chưa có lệnh code, mã app và Worker chưa đổi.

## Lần 169, 26/12/2026: Mẫu 108, tên bài về cạnh đồng hồ

- Theo ý chủ dự án: khung ngang của màn phát bài để tên bài ở chỗ cũ, thêm dấu gạch, giờ in màu khác. Mẫu 108 chờ duyệt. Mã app và Worker chưa đổi.

## Lần 170, 26/12/2026: Duyệt Mẫu 108

- Chủ dự án duyệt Mẫu 108, D13 vào bản 1.6d. Còn phải vẽ Mẫu 104 cho E1, E6, E7, E10, E11. Chưa có lệnh code, mã app và Worker chưa đổi.

## Lần 171, 26/12/2026: Mẫu 109, bộ màu thứ ba

- Chủ dự án muốn thêm một bộ màu hiện đại hơn, đứng cạnh Bình minh. Mẫu 109 "Tối giản" (D15), chờ duyệt. Mã app và Worker chưa đổi.

## Lần 172, 26/12/2026: Mẫu 110, bộ màu Tươi sáng

- Chủ dự án thấy Bình minh đơn điệu, muốn nhiều màu, tươi sáng, không chói, nền sáng nổi hơn. Mẫu 110 (D15) thay Mẫu 109, chờ duyệt. Mã app và Worker chưa đổi.

## Lần 173, 26/12/2026: Mẫu 111, bộ màu Bầu trời

- Chủ dự án muốn mỗi lúc một tông nhạt cho cả màn, đổi dần từ sáng đến tối, có mặt trời đi từ trái sang phải. Mẫu 111 (D15) thay Mẫu 110, chờ duyệt. Mã app và Worker chưa đổi.

## Lần 174, 26/12/2026: duyệt Mẫu 111, vẽ Mẫu 112

- Chủ dự án duyệt Mẫu 111, đưa bộ màu Bầu trời (D15) vào bản 1.6d. Mẫu 112 vẽ bộ màu này cho Bell Remote và Khóa ngắn ngày, chờ duyệt. Mã app và Worker chưa đổi.

## Lần 175, 26/12/2026: được lệnh làm 1.6d, xong phần chuông và giao diện

- Chủ dự án duyệt Mẫu 112 và cho toàn quyền làm bản 1.6d tới khi ra APK.
- Đã code: D1 đến D8, D13, D14, D15, E1, E2, E4, E5, E6, E7, E11; hướng dẫn trong app và `huong-dan/*-v1.6d*.md` của Vipassana Bell. Test mới: `Ban16dTest`, `Ban16dUiTest`. `ScreenshotTest`, `GuideShotsTest` cố định giờ 04:00 qua `TodayScreen.clock`.
- Mẹo: test giao diện nối nhau trong một máy ảo phải chờ `Scheduler.reschedule` (chạy trên UiMain) xong hẳn ở `@After`, không thì bài sau đứng chờ khóa (xem `Ban16dUiTest.clean`).
- Chưa làm: D9, D10, E10 (máy chủ, Bell Remote, Worker), hướng dẫn Bell Remote 1.6d. Chưa chạy đủ bộ test, chưa dựng.

## Lần 176, 26/12/2026: xong phần máy chủ và Bell Remote, triển khai Worker

- D9, D10: `MayUi.kt` (mới: `May` giữ danh sách, `BellListScreen` màn Máy chuông, `PickPage` Chọn máy để cho phép, `AllowSheet`, `SentSheet`, `GoneAll`), `ChuScreens.kt` viết lại `ChuApp`, `MainPage`, `AppPage`; `Chu.kt` dùng `chu/may`. Bỏ mã kích hoạt ở app chủ; màn nhập mã cũ còn trong `KhoaUi.kt` cho máy chủ chưa đổi.
- `Khoa.hello`: App chuông gửi kèm X-Device; `open: true` chỉ khi có người vừa mở app (cờ `moGui`). Bell Remote vừa được cho phép thì báo một lần (cờ `nhan`). Câu trên bảng ghi "Cài đặt › Xem thêm › Khóa ngắn ngày" vì mục này nằm trong Xem thêm với máy thường.
- Máy chủ xóa máy chuông ở màn Máy chuông; bảng Chọn máy chuông của máy chủ chỉ còn đổi tên và bỏ hay thêm Hay dùng.
- E10: ghép xong hỏi một lần "Máy này luôn có mạng không?" (`AddDeviceScreen`).
- **Worker đã triển khai:** đổi `khoa.js` (ee6bb9e0…) và `remote.js` (5cac80d3…), SHA-256 cả ba file khớp kho; đủ 7 binding, cron 15 phút; bảng mới `sao`, `k_noi`, `k_lai` đã có trên D1. Dùng đường `PUT …/scripts/vipassana-bell-api/content` nên binding không bị đụng tới.
- Hướng dẫn `huong-dan-bell-remote-v1.6d{,-en}.md`.
- Test tại chỗ: App chuông 659, Bell Remote 84, Worker 61, đạt hết.

## Lần 177, 26/12/2026: Mẫu 104, chờ Kiểm thử

- Mẫu 104 (E1, E6, E7, E10, E11) chụp từ mã 1.6d. README của kho ghi 3 bộ màu. Mã app không đổi so với `150a891`.
- Kiểm thử run 51992158756 trên `150a891`: việc máy ảo trượt ở bài đầu (`switchLanguageBothWays`), log ghi "device 'emulator-5554' not found", 12 bài sau chưa chạy. Chưa thấy lỗi của app trong log; chạy lại việc này để biết chắc. Xanh đủ 6 việc mới dựng v1.6d.

## Lần 178, 26/12/2026: máy ảo tắt giữa bài thử, tìm nguyên nhân

- Chạy lại lần 2 vẫn trượt đúng bài `switchLanguageBothWays`, máy ảo tắt hẳn. Cùng phiên bản máy ảo và máy chạy, lượt của 1.6c (run 51823677961) qua đủ 13 bài. Nghi do mã mới của 1.6d, chưa rõ chỗ nào. Năm việc còn lại xanh. **Chưa dựng v1.6d.**
- Thêm `.github/test-may-ao.sh`: vẫn chạy đủ bài như cũ, trượt thì in lỗi test, logcat và dmesg ra log của việc.

## Lần 179, 26/12/2026: nhật ký máy ảo, chạy đối chứng 1.6c

- Run 51994669277 (`8ae842c`): máy ảo lại tắt, khoảng 4 giây sau khi bắt đầu `switchLanguageBothWays`. Logcat không có lỗi của app, dmesg không có dòng nào, máy chạy còn thừa bộ nhớ. Chưa rõ nguyên nhân.
- Cùng run, `WorkflowTest.kiemThuCoversBothFlavors` trượt vì lệnh test đã dời khỏi `kiem-thu.yml`. Sửa: lệnh ghi lại trong `kiem-thu.yml`, truyền cho `.github/test-may-ao.sh`; không sửa test. WorkflowTest tại chỗ đạt 6 bài.
- Đang chạy lại việc máy ảo của 1.6c (run 51823677961, lần 2) để đối chứng: cũng sập thì do máy ảo, vẫn qua thì do mã 1.6d. Đẩy mã không ghi [skip ci] lúc này sẽ hủy lượt đối chứng (cùng nhóm concurrency).

## Lần 180, 26/12/2026: đối chứng 1.6c qua, lỗi do mã 1.6d

- Việc máy ảo của 1.6c chạy lại hôm nay vẫn qua đủ. Vậy phần mới của 1.6d làm máy ảo tắt. Nghi thẻ "Bầu trời" ở Cài đặt (`ThemeSetPicker`), chưa chắc.
- Tệp TẠM `.github/workflows/tam-chan-doan.yml` và `.github/tam/bien-the.py`: chạy 4 biến thể của màn Cài đặt để khoanh chỗ. **Phải xóa cả hai trước khi dựng v1.6d.**

## Lần 181, 26/12/2026: tìm ra chỗ làm máy ảo tắt và sửa

- 4 biến thể (run 51997057477): giữ nguyên và bỏ viền trắng thì sập; bỏ dải màu hoặc bỏ thẻ thì qua. Thủ phạm: `horizontalGradient` 4 màu cách đều trên thẻ Bầu trời (`ThemeSetPicker`). Đổi sang 4 mốc lệch nhau (0, .3, .7, 1), cùng kiểu dải màu bộ Hiện đại đang chạy được; chờ máy ảo xác nhận. Chưa biết điện thoại thật có bị không. Từ nay không dùng dải 4 màu cách đều.
- Thêm bài máy ảo `skyThemeOnMainScreens`: bộ Bầu trời, sáng và tối, qua Hôm nay, Mẫu khóa, Cài đặt. Đã xóa hai tệp chẩn đoán tạm.
- Kiểm thử run 51997057354: "Nâng cấp từ v1.5" trượt vì kho Maven trả 429 lúc tải thư viện, chưa chạy tới app.

## Lần 182, 26/12/2026: máy ảo hết tắt, cập nhật chữ trong bài thử

- Kiểm thử run 51997983778 (`2519ace`): năm việc xanh; máy ảo chạy hết 14 bài, 13 đạt, gồm `switchLanguageBothWays` và `skyThemeOnMainScreens`. Vậy dải 4 mốc lệch nhau đã sửa được lỗi máy ảo tắt.
- Bài trượt `createCourseAddDaysThenBellsThenSchedule` chờ chữ cũ "Tên chương trình"; E6 đã đổi thành "Tên mẫu khóa", "Mẫu khóa chưa có chuông". Đã cập nhật hai chữ trong bài thử, các bước giữ nguyên. Mã app không đổi.

## Lần 183, 26/12/2026: máy ảo lại tắt, kết luận ở Lần 181 và 182 chưa đúng

- Kiểm thử run 51999859835 (`dac2f97`): máy ảo tắt lại ở `switchLanguageBothWays` dù đã dùng 4 mốc lệch nhau. Lỗi lúc có lúc không; các biến thể ở Lần 181 mới chạy mỗi kiểu một lần nên chưa đủ để kết luận. Việc unit test trượt vì kho Maven trả 429, 8 bài đầu không tải được thư viện Robolectric.
- Mã app: dải màu ghép từ 3 đoạn 2 màu. Chưa xác nhận.
- Tệp TẠM `.github/workflows/tam-chan-doan.yml`, `.github/tam/`: 3 kiểu (3 đoạn, một màu, 4 màu như cũ), mỗi kiểu 4 máy ảo, mỗi máy chạy 2 bài tối đa 6 lần. **Xóa trước khi dựng v1.6d.**

## Lần 184, 26/12/2026: xác nhận chỗ sửa, Kiểm thử xanh đủ 6 việc

- Chạy lặp (run 52001146762): dải ghép 3 đoạn 2 màu đạt 24/24 lần trên 4 máy ảo; một màu trơn cũng 24/24; dải 4 màu cũ làm cả 4 máy ảo tắt ngay lần đầu. Giữ cách ghép 3 đoạn. Trên máy ảo Android 14 không dùng một dải từ 4 màu trở lên.
- Còn để ý: bộ Hiện đại lúc bình minh (`Sky.DAWN`) cũng có dải 4 màu từ bản cũ, bài máy ảo chưa mở bộ này. Chưa có báo lỗi trên máy thật.
- Kiểm thử run 52001146721 trên `32f821f`: xanh đủ 6 việc. Commit này chỉ xóa hai tệp chẩn đoán tạm và ghi sổ, sau đó dựng v1.6d.

## Lần 185, 26/12/2026: phát hành v1.6d, hết ủy quyền

- Dựng run 52003047103 (số 50) trên `8a451ee`: thành công. Mã app giống `32f821f`, commit đã xanh đủ 6 việc Kiểm thử.
- Đã tải hai APK về kiểm: versionCode 150, versionName 1.6d, cùng chứng chỉ ký `5b541fdcb0d2…` với 1.6c. SHA-256 khớp số ghi lúc dựng: App chuông `50eab840…` (13.432.045 byte), Bell Remote `06ad531a…` (13.887.442 byte).
- Bốn kênh cập nhật (App chuông, Bell Remote, mỗi app có kênh thử), qua cả hai địa chỉ: đều trả versionCode 150.
- Chưa thử trên điện thoại thật.

## Lần 186, 27/12/2026: vẽ Mẫu 113, web quản trị

- Chủ dự án nhắc lại web quản trị (D11). Đã vẽ Mẫu 113 tông Cổ điển và ghi yêu cầu mới vào D11. Chưa sửa mã; chờ duyệt.
- Cũng hỏi về nền tối: chưa bộ màu nào đen 100% (`#0B0B0B`, `#0B0B0D`, màn phát bài `#060607`). Chủ dự án chưa quyết có đổi không.

## Lần 187, 27/12/2026: web quản trị đợt 1

Chủ dự án cho toàn quyền code và đưa web lên tới khi chạy được, gồm bật gửi thư cho tên miền và thêm email của chủ dự án làm địa chỉ nhận; sau đó yêu cầu địa chỉ ngắn `admin.…`. Đợt 1 không ra APK mới.

- Địa chỉ: `https://admin.nguyenanhviet.ap.vn` (cùng Worker `vipassana-bell-api`; `/quan-tri` trên tên miền api vẫn mở được). Mã: `cloudflare/worker/src/web.js`, `web_app.js`; test `test/web.test.mjs`.
- Đăng nhập `admin` + mã chủ; đổi mật khẩu trên web thì Bell Remote dùng cùng mật khẩu (bảng `web_mk`). Quên mật khẩu: đường dẫn một lần, hạn 15 phút. Email mới phải bấm xác nhận.
- Web gọi lại đường của `remote.js`, `khoa.js` qua `env.ACTOR` (chỉ web.js đặt, sau khi kiểm phiên).
- Cloudflare: thêm binding `EMAIL` (send_email), `CF_ACCOUNT_ID`; đã onboard Email Sending. Chưa có secret `CF_EMAIL_TOKEN` (chủ dự án tự tạo nếu muốn web tự thêm email mới).
- Triển khai: trong `execute`, đọc từng file từ raw GitHub ở đúng commit qua Browser Rendering `/content`, kiểm SHA-256, tải lên giữ secret (`keep_bindings`).
- Để sau (đợt 2, cần app mới): sửa mẫu khóa từ xa, mã hóa khi tải, tạo nhóm nhạc.

Cùng Lần 187, phần còn lại: thêm chuông lỡ (đánh bù, bỏ qua), hoàn tác, sao lưu máy, cập nhật app, tự đăng xuất khi không chạm 30 phút; CI gọi thử `https://admin.nguyenanhviet.ap.vn/` (chạy 52171674415: đạt). Đã gửi thư báo địa chỉ tới email khôi phục. Chưa có trên web: tùy chọn nhanh khóa đang chạy, bật mã PIN, xóa máy, đánh sao (làm trên Bell Remote). Đang chờ chủ dự án dùng thử.

## Lần 188, 28/12/2026: bàn giao cho AI khác

Chủ dự án: "Giao diện cũng chưa ổn lắm đau nhé hãy bàn giao lại hết lên githun rồi tạo câu lệnh để cho AI khác tiếp quan và làm việc tiếp". Thêm `ban-giao/WEB-QUAN-TRI.md`, công cụ xem thử `cloudflare/worker/tools/xem-thu.mjs`, viết lại `LENH-TIEP-TUC.md`. Không đổi mã đang chạy.

## Lần 189, 28/12/2026: Web quản trị Mẫu 114 + Đợt 2 cho cả hai app (bản 1.7)

- **Mẫu 114** (`ban-giao/ban-1.6b/mockup/mau-114.html`): thiết kế lại web quản trị tông Cổ điển, gọn 1 hàng 4 nút chính (`Đánh chuông`, `Dừng`, `Âm lượng`, `Sửa lịch`) + ngăn `⋯ Thêm` (Tạm tắt, Bỏ qua/Muộn 10p, PIN, Sao lưu, Cập nhật, Đổi tên, Xóa máy), nút đánh dấu `★ Hay dùng`, sửa lịch bấm từng dòng hiện nhãn `Đã đổi từ HH:MM`, kéo thả âm thanh, bản di động gọn.
- **Worker Đợt 2** (`cloudflare/worker/src/web.js`, `web_app.js`, `test/web.test.mjs`): thêm `POST/PATCH /quan-tri/api/kho/nhom` (tạo/đổi tên nhóm nhạc), `PATCH /quan-tri/api/kho/item` (bật/tắt `encrypted` và đổi tên bài), `GET/PUT /quan-tri/api/mau` (lịch mẫu từ xa `presets/chuong_mau.json`, tự tăng `phienBan`, lưu bản trước `presets/chuong_mau.truoc.json`). Test Worker: 71/71 đạt.
- **App chuông & Bell Remote (bản 1.7):**
  - `Library.kt`, `OtherScreens.kt`, `BellOps.kt`, `RingService.kt`, `Maint.kt`: hỗ trợ nhóm nhạc động từ `list.json` (`Library.groupOrder`), tải bài có `encrypted: true` được mã hóa AES-CTR ngay khi ghi (khóa bọc bằng `KhoaFile.vault` / Android Keystore trong `noBackupFilesDir/kho_k/`), phát giải mã tại chỗ qua `MediaDataSource`, xóa bài tự dọn khóa, hiện nhãn `Mã hóa`.
  - `Presets.kt`, `ProgramScreens.kt`: đồng bộ `presets/chuong_mau.json` khi mở "Mẫu có sẵn" (máy đã tải mẫu cũ giữ nguyên, lần tải sau nhận bản mới), hỗ trợ gán trực tiếp bài kho `audio/...` trong lịch mẫu.
  - Test mới: `Ban17Test.kt`.
- **Phát hành v1.7** (run `52287698406` Kiểm thử xanh 6/6, run `52289960234` Dựng APK thành công): `VipassanaBell-1.7.apk` & `BellRemote-1.7.apk` (`versionCode 151`, cùng chứng chỉ ký `5b541fdcb0d2…`, SHA-256 khớp `latest.json`), Worker triển khai giữ đủ 9 binding + cron 15 phút, đã nạp sẵn `presets/chuong_mau.json` lên R2.

## Lần 190, 28/12/2026: vẽ Mẫu 115 & Mẫu 116 (Web quản trị Studio), đẩy bàn giao

- Chủ dự án thấy giao diện Web Mẫu 114 vẫn gò bó và muốn thiết kế lại hoàn toàn theo tư duy UX/UI Studio rộng toàn màn hình, tối ưu chuột & bàn phím, không phụ thuộc tông màu cũ; bổ sung: Bản nháp / Phát hành / Thu hồi cho Lịch mẫu; Kho âm thanh kiểu Studio; màn Tất cả thiết bị (mọi app đã cài, phiên bản, bao lâu chưa liên hệ, trạng thái Hướng dẫn thiền + Inspector thao tác sâu đổi mật khẩu/PIN/quyền); Bộ ghép chuông nhiều phần không giới hạn; và màn Soạn khóa Hướng dẫn thiền.
- Đã tạo 2 mockup tương tác: `ban-giao/ban-1.6b/mockup/mau-115.html` và `ban-giao/ban-1.6b/mockup/mau-116.html`; cập nhật `ban-giao/WEB-QUAN-TRI.md` và `ban-giao/LENH-TIEP-TUC.md`. **Chỉ tài liệu & mockup, chưa sửa mã app hay Worker.**

## Lần 191, 28/12/2026: bản 1.7.1 — tách phần mã hóa ra khỏi `Library.fetchTo`

- Chủ dự án báo Play Protect cảnh báo nhầm Vipassana Bell 1.7 (Bell Remote 1.7 và 1.6d không bị). Đã tách hàm tải nhạc mã hóa sang `KhoaFile.fetchEncrypted`, trả `Library.fetchTo` (được `Updater.kt` dùng khi tải APK) về nguyên bản không dính `Cipher`.
- Đã chạy Kiểm thử CI 6/6 xanh và dựng `v1.7.1` (versionCode 152), nhưng trên máy thật Play Protect vẫn báo đỏ.

## Lần 192, 28/12/2026: khoanh vùng Play Protect, thu hồi 1.7 về 1.6d, gộp toàn bộ về nhánh `main`, dọn tác giả commit

- **Khoanh vùng Play Protect:** Dựng 2 bản thử nội bộ (`v1.7.2-thu1` gỡ sạch mã hóa bài kho chung; `v1.7.2-thu2` dùng **100% mã nguồn y hệt `1.6d`**, chỉ tăng số phiên bản) — cả hai vẫn bị Play Protect gắn đỏ. Kết luận 100%: không phải do mã mới của 1.7 mà do bộ lọc Play Protect hiện chặn các file APK mới dựng (SHA-256 mới, 0 lượt cài ngoài CH Play) của `vn.chuongthien.app` có bộ 3 quyền nhạy cảm (`REQUEST_INSTALL_PACKAGES` + `SYSTEM_ALERT_WINDOW` + `USE_FULL_SCREEN_INTENT`). Cần gửi kháng nghị Play Protect (hoặc đưa lên Google Play Console / rà lại quyền).
- **Thu hồi 1.7 theo yêu cầu chủ dự án:** Xóa 4 release & tag `v1.7`, `v1.7.1`, `v1.7.2-thu1`, `v1.7.2-thu2` trên GitHub; xóa 4 file APK 1.7/1.7.1 trên Cloudflare R2; trả `apk/latest.json`, `apk/remote/latest.json` và GitHub Latest về lại **`v1.6d`** (versionCode 150); mã app trên nhánh chính hiện giữ nguyên đúng mã `1.6d`.
- **Thu gọn nhánh (20 nhánh → duy nhất 1 nhánh `main`):**
  - Sửa `.github/workflows/build.yml` (chỉ chạy khi bấm tay `workflow_dispatch`, không tự dựng khi đẩy lên `main`) và `.github/workflows/kiem-thu.yml` (chạy kiểm thử trên `main`).
  - Gộp `ban-1.4` và `trang-web-bell` (`cloudflare/web/` — trang giới thiệu `bell.nguyenanhviet.ap.vn`) vào **`main`**, xóa sạch 19 nhánh thừa.
- **Chuẩn hóa tác giả (Contributors):** Viết lại toàn bộ lịch sử tác giả/committer trên `main` về duy nhất `KeyMagic24711`, gỡ sạch các dòng `Co-Authored-By:` cũ (đối chiếu cây thư mục trước và sau giống hệt 100%). Thêm quy tắc vào `ban-giao/LENH-TIEP-TUC.md` cấm AI thêm `Co-Authored-By` hoặc đổi tác giả git.

## Lần 193, 28/12/2026: chốt nền mã 1.6d, vẽ Mẫu 117 (chỉ tài liệu và mockup)

- Chủ dự án chốt: các bản sau lấy mã 1.6d làm nền, không lấy và không tham khảo 1.7, 1.7.1 hay các bản 1.7 thử. Đã ghi ở đầu "Đang ở đâu", `LENH-TIEP-TUC.md`, `WEB-QUAN-TRI.md`; sửa chỗ còn ghi versionCode từ 151 thành 155.
- Máy đã cài 1.7 hoặc 1.7.1 không cài đè 1.6d được (versionCode thấp hơn); chờ bản có versionCode từ 155, không gỡ app vì mất dữ liệu trong máy.
- Play Protect: theo Lần 192, bản dựng lại từ mã 1.6d vẫn bị báo đỏ, nên bản sau cũng có thể bị. Nguyên nhân nêu ở Lần 192 là suy đoán, chưa được Google xác nhận. Cần chủ dự án chọn hướng xử lý trước khi ra bản mới.
- Mẫu 117: web quản trị đủ các màn, bấm thử được. Đã thử 24 thao tác bằng trình duyệt tự động ở bề rộng máy tính, không lỗi JS; bố cục đã xem ở 1440, 820 và 390 điểm ảnh. Bố cục phát triển từ Mẫu 115, 116; khi code thì viết mã mới.
- Không đổi mã app, web hay Cloudflare.

## Lần 194, 28/12/2026: viết bản 2.0 (web quản trị, máy chủ, hai app)

- Chủ dự án duyệt làm 2.0 từ 1.6d, web theo bố cục và tính năng của Mẫu 116 cho hiện đại hơn (Mẫu 118), app theo Mẫu 119, và cho phép đẩy `main`, thay web và máy chủ (lưu bản cũ), phát hành hai APK 2.0 khi mọi bài thử đạt (nguyên văn: "Cho làm cả ba").
- Nội dung: `KE-HOACH-v2.0.md`. Không mở mã 1.7.
- Test mới: `Ban20KhoTest` (nhóm, đổi tên, thay file, bài cần bảo vệ, 8 mẫu trên web ra đúng như mẫu đóng sẵn), `KhoaServiceTest` (dịch vụ phát thật trên máy phát giả lập), thêm vào `KhoaTest`, `ChuTest`; Worker thêm `kho.test.mjs`.
- Test sửa theo quyết định mới: vào khóa thiếu nhạc thì hỏi chứ không tự tải (`KhoaTest.holdingTitle`), nút Bắt đầu vẫn bấm được và báo phải tải xong (`KhoaTest.scheduleScreen`).
- Chạy tại chỗ: `testChuongDebugUnitTest`, `testRemoteDebugUnitTest`, `lintChuongDebug` đạt; Worker 81/81.
- Hai máy đang cài 1.7: gói dữ liệu gửi lên có `schema` 10 và đủ cột như 2.0 nên cài đè được, không phải gỡ app.
- Mã PendingIntent mới: 123 (báo thức canh của gói `khoa/`).

## Lần 195, 29/12/2026: thay máy chủ, web và phát hành 2.0

- Commit `8ac9196`: Kiểm thử số 201 đạt cả 6 việc (có nâng cấp từ v1.4.1, v1.5, v1.6a trên máy ảo).
- Worker `vipassana-bell-api`: 6 file từ `8ac9196`, đã so SHA-256 trước khi đưa lên. Đọc lại đủ 9 binding và cron `*/15 * * * *`; `/v1/ping` và trang đăng nhập chạy. Quay lại bản cũ: version `131dbe7a-a896-4f24-a0ef-94d06a2ef1c1` (mã giống `ff2b563`). D1 chỉ thêm bảng nên quay lại không phải sửa dữ liệu.
- Dựng APK số 55: `VipassanaBell-2.0.apk` (SHA-256 `7b8f617c…`), `BellRemote-2.0.apk` (`96c9ec27…`), versionCode 155, cùng khóa ký với bản trước. Cả 4 kênh cập nhật đọc lại đúng 155.
- Chưa kiểm được: chạy trên điện thoại thật (cuộc gọi, loa Bluetooth, máy tự tắt app), Play Protect có báo đỏ không, và web sau khi đăng nhập trên địa chỉ thật (mới bấm thử với dữ liệu giả).
- App chỉ lấy lịch mẫu từ web sau khi chủ dự án bấm Phát hành lần đầu; trước đó dùng 8 mẫu đóng sẵn.

## Lần 196, 01/01/2027: kiểm tra sau bản 2.0, đổi tên kho (chỉ tài liệu)

- Đã kiểm: mã Worker đang chạy khớp SHA-256 với `main`, đủ 9 binding, hai kênh cập nhật chính đọc lại đúng 2.0 (155), không có lỗi máy chủ từ 28/12; test Worker và web giới thiệu 87/87.
- Bài đã tải rồi mới bật mã hóa: app giữ file thường và vẫn phát, `Library.stale` không tính trường hợp này. Gỡ mã hóa: file `.mh` trên máy giữ nguyên và vẫn phát.
- Thêm mục "Sau bản 2.0" vào `KE-HOACH-BAN-SAU.md`; sửa các chỗ sổ và câu lệnh còn ghi theo 1.6d.
- Chủ dự án yêu cầu đổi tên kho sang `vipassana-bell`. App, web và máy chủ không có chỗ nào trỏ vào tên kho.
- Không đổi mã app, web hay Cloudflare.
