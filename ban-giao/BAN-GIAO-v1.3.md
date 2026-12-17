# Bàn giao bản 1.3 (nhánh `ban-1.3`)

Kế hoạch: `ban-giao/KE-HOACH-v1.3.md` (mọi bước, câu hỏi Q1–Q10 anh đã chốt, rủi ro). Tài liệu kho R2: `ban-giao/ban-1.3/` (`KET-NOI-CLOUDFLARE.md`, `list.json` bản đang ở trên R2, kế hoạch ghép cũ). Quy tắc: như bản 1.2 (xem mục 1 của kế hoạch).

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 16/12/2026, Lần 1)

- Bản 1.2 đã phát hành (tag `v1.2`, Latest). Nhánh `ban-1.3` tạo từ đầu nhánh `ban-1.2` (`c718750`, gồm mã v1.2 và bàn giao).
- **Anh ủy quyền 16/12 khuya:** "toàn quyền để làm ra bản thử đầu tiên của v1.3", tức bản `v1.3-thu1` (anh gọi "v1.3-t1"; theo quy ước bản thử dùng tên `thuN`). Ra xong APK thu1 thì quyền này hết, mọi việc lại hỏi anh.
- Phạm vi thu1 = Bước 0–4 của kế hoạch: kho âm thanh (việc 12) và nhóm nhạc (việc 13). Chưa có sao lưu trên cloud (việc 14) và tự cập nhật (việc 15): hai việc này cần anh đặt khóa cho Worker (Bước 5).
- Mockup M1–M3 AI tự vẽ theo ủy quyền: `ban-giao/mockup-v1.3/kho-am-thanh.html`. Anh soát trên bản thử.

## Lần 1, 16/12/2026: kho âm thanh và nhóm nhạc (Bước 0–4)

- **R2:** `audio/list.json` điền đủ thời lượng 47 bài; Morning Chantings và Dohas (trừ "Dohas for Dwarkoji") thêm "D1"… vào đầu tên (Q4). Bản cũ để ở `audio/list-v1-backup.json`. Bản sao trong kho mã: `ban-giao/ban-1.3/list.json`.
- **Dữ liệu:** Room 6 → 7, bảng `ringtone` thêm cột `remoteKey` (đường dẫn bài trong kho; nhạc cũ để trống). Nhóm suy ra từ dữ liệu (`Library.groupOf`): nhạc có sẵn là Chuông, bài kho theo thư mục trong kho, còn lại là Tự thêm.
- **Tải bài** (`data/Library.kt`): đọc `list.json` (lưu bản tạm để mất mạng vẫn thấy danh sách); link chính `audio.nguyenanhviet.ap.vn` trước, lỗi mạng hoặc 5xx thì link dự phòng r2.dev; tải tiếp từ chỗ dở (Range); chỉ lưu khi đủ `size_bytes`; kiểm tra chỗ trống; file bài kho tên `kho_…` trong thư mục nhạc của app. Không thêm thư viện mạng mới. Quyền mới: INTERNET, ACCESS_NETWORK_STATE.
- **Sao lưu** (schema 7, Q1): không chép file `kho_…`; nhập sao lưu không xóa bài kho đã tải. Máy khác khôi phục thì bài kho hiện "Tải về" lại.
- **Giao diện:** Cài đặt › Nhạc chuông chia nhóm; nhóm kho thu gọn, có "đã tải x/n"; bài chưa tải có Tải về, đang tải có phần trăm và nút hủy, lỗi có Thử lại; dùng dữ liệu di động thì hỏi trước (Q2); dòng tổng dung lượng đã tải. Ô chọn nhạc ở màn Thêm/Sửa chuông chia nhóm, chỉ hiện bài đã tải.
- **Test mới:** `KhoAmThanhTest` (máy chủ giả: đọc danh sách, link dự phòng, tải tiếp, thiếu byte thì bỏ, mất mạng dùng danh sách đã lưu, sao lưu bỏ qua bài kho, màn Nhạc chuông mở nhóm và tải bài); `MigrationTest.upgradeFromVersion6AddsRemoteKey`. Test máy ảo `UiFlowTest.previewFromSoundsPlaysInline` chờ nhóm "Chuông" (trước là "Có sẵn").
- **Không đổi:** lời hướng dẫn (mục kho âm thanh làm ở Bước 8).

## Lần 2, 16/12/2026: sửa lỗi biên dịch test

- Kiểm thử Lần 1 (run 49871762200): máy ảo **xanh**; job dựng **đỏ** ở bước chụp ảnh hướng dẫn vì `KhoAmThanhTest` không biên dịch được (2 lỗi kiểu dữ liệu ở máy chủ giả: `ranges += range`, `responseBody.use`). Mã app biên dịch được. Sửa: `ranges.add(range)`, ghi rồi đóng luồng trả lời bằng lệnh thường.

## Lần 3, 16/12/2026: máy chủ giả trong test

- Kiểm thử Lần 2 (run 49873394788): job dựng **đỏ**: test vẫn không biên dịch vì `com.sun.net.httpserver` không có trong bộ Android mà unit test biên dịch theo. Máy ảo **đỏ** do lỗi hạ tầng (tải ảnh hệ thống máy ảo hỏng: "Error reading Zip content", adb không nối được), không phải do mã.
- Sửa: `KhoAmThanhTest` dùng máy chủ giả tự viết (`FakeServer`, `java.net.ServerSocket`); đã chạy thử máy chủ này ngoài CI (500, 200, 206 tải tiếp, 404, mất mạng đều đúng). Màn test cao 1600dp để danh sách vẽ hết các bài.
- Kiểm thử Lần 3 (run 49875623726): **xanh cả hai job** (dựng, lint, unit test toàn bộ; máy ảo).

## Bản thử v1.3-thu1, 16/12/2026

- Dựng APK run 49877800633 (từ `08de438`, ban_thu=true): thành công. Release `v1.3-thu1` là pre-release; Latest vẫn là `v1.2`. File `VipassanaBell-1.3-thu1.apk` (11,2 MB).
- Đã kiểm file: gói `vn.chuongthien.app`, versionName 1.3-thu1, versionCode 133 (1.2 là 132), cùng chứng chỉ ký với bản 1.2 (cài đè được, không mất dữ liệu), thêm đúng 2 quyền INTERNET và ACCESS_NETWORK_STATE.
- **Quyền ủy thác "đến bản thử v1.3-thu1" đã hết.** Mọi việc tiếp theo phải hỏi anh. Ghi chú này chỉ commit trên máy, đẩy cùng lần mã sau.
- Còn chờ anh: (1) giữ dòng "Các bản tự sao lưu" trong khối Sao lưu của Quản trị không (AI đề xuất giữ, đặt dưới 2 dòng cloud); (2) Bước 5: anh tạo khóa DEFAULT_PROGRAM_UPLOAD_KEY và APK_UPLOAD_KEY (AI hướng dẫn, anh tự dán vào GitHub Secrets và Cloudflare).

## 17/12/2026: khóa

- Anh báo đã dán 2 secret `DEFAULT_PROGRAM_UPLOAD_KEY`, `APK_UPLOAD_KEY` vào GitHub Secrets. AI chưa kiểm được trực tiếp (proxy chặn API secrets); sẽ kiểm qua một bước trong workflow (chỉ báo có hay không, không in khóa) ở lần đẩy Bước 5.
