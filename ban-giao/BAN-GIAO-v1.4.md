# Bàn giao bản 1.4 (nhánh `ban-1.4`)

Kế hoạch: `ban-giao/KE-HOACH-v1.4.md` (quy tắc, 13 quyết định, phương án kỹ thuật, các bước nhỏ). Bản 1.4 làm sau bản 1.3.1 (`ban-giao/BAN-GIAO-v1.3.1.md`, nhánh `ban-1.3.1`). Câu lệnh tiếp quản: `ban-giao/LENH-TIEP-TUC.md`.

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 19/12/2026, Lần 2)

**TẠM DỪNG (19/12/2026, sau Lần 2).** Chủ dự án nhắn: "Tạm dừng. Có nên để máy chủ điều khainr mọi máy không?". Chờ chủ dự án chốt quyết định 4 rồi mới làm tiếp; không viết mã, không triển khai Worker. Bản nháp Worker (viết dở, chưa test, chưa gắn vào `index.js`) cất ở `ban-giao/ban-1.4/nhap/remote.js.txt`; khi làm tiếp chép về `cloudflare/worker/src/remote.js` và sửa theo quyết định 4 mới.

**Ủy quyền toàn bộ (vẫn còn hiệu lực khi làm lại).** Chủ dự án ra lệnh ngày 19/12/2026 (nguyên văn):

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

AI trả lời đúng: máy chủ thấy và điều khiển mọi máy chuông cài bản 1.4 có mạng, máy chuông không chặn được; bỏ công tắc "Cho phép điều khiển từ xa". Máy phụ vẫn phải ghép bằng mã/QR và được máy chuông bấm "Cho phép"; máy chuông gỡ được máy phụ.

**Việc chủ dự án cần làm:** chưa có gì. Khi có bản thử `1.4-thu1`: cài app chuông thử lên một máy chuông (có mạng); cài Bell Remote lên điện thoại, chạm 10 lần dòng Phiên bản, nhập mã chủ. Nếu API FCM chưa bật, AI sẽ báo để bật.

**Đã xong:** Lần 1 gộp `ban-1.3.1` cuối vào `ban-1.4` và viết lại kế hoạch chi tiết. Lần 2: mockup R1–R8, biểu tượng Bell Remote, câu chữ VI/EN (`ban-giao/mockup-v1.4/`); bỏ công tắc theo lời chốt lại.

**Việc tiếp theo:** Bước 3: Worker + D1 + test (bản nháp ở `ban-giao/ban-1.4/nhap/remote.js.txt`), triển khai, kiểm API FCM. Xem ô [ ] đầu tiên trong mục 5 của `KE-HOACH-v1.4.md`.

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
