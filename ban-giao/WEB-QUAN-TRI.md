# Web quản trị: bàn giao (28/12/2026 — Đợt 2, Mẫu 114)

## Tình trạng
- Đang chạy: `https://admin.nguyenanhviet.ap.vn` (và `/quan-tri` trên tên miền api).
- **Đã làm lại toàn bộ giao diện theo Mẫu 114** (`ban-giao/ban-1.6b/mockup/mau-114.html`) và hoàn thiện **Đợt 2** khớp với app bản `1.7` (versionCode ≥ 151):
  - **Máy chuông:** 1 hàng 4 nút chính (`Đánh chuông`, `Dừng`, `Âm lượng`, `Sửa lịch`) + ngăn `⋯ Thêm` gọn (`Tạm tắt`, `Bỏ qua / Muộn 10p`, `Đặt/Bỏ mã PIN`, `Sao lưu`, `Cập nhật app`, `Đổi tên`, `Xóa máy`), nút đánh dấu `★ Hay dùng` trực tiếp ở tiêu đề.
  - **Sửa lịch máy chuông:** danh sách gọn, bấm `Sửa` mới mở dòng đó; hiện nhãn `Đã đổi từ HH:MM` / `Mới thêm`, nút `Bỏ thay đổi`.
  - **Lịch mẫu (mới):** sửa bộ mẫu khóa từ xa (`presets/chuong_mau.json` trên R2, sao lưu bản trước ở `presets/chuong_mau.truoc.json`), thêm mẫu mới, thêm ngày, chọn nhạc chuông hoặc bài kho, tự tăng `phienBan`. Máy đã tải giữ nguyên lịch đang dùng; lần tải sau nhận bản mới.
  - **Âm thanh (mới):** khung kéo thả file lớn, nút `+ Tạo nhóm mới` và `Đổi tên nhóm`, công tắc từng bài `Để thường | Mã hóa khi tải về`, tuỳ chọn mã hóa ngay khi tải lên.
  - **Cho phép:** thêm ô tìm kiếm máy, mục `Máy đã xóa` thu gọn có nút `Lấy lại`.
  - **Di động:** tự chuyển danh sách bên thành ô chọn gọn khi màn hình ≤ 760px.

## Mã
- `cloudflare/worker/src/web.js`: thêm `POST/PATCH /quan-tri/api/kho/nhom`, `PATCH /quan-tri/api/kho/item`, `GET/PUT /quan-tri/api/mau`; hỗ trợ `?enc=1` khi tải bài; vẫn không dùng dấu ` hay `${`.
- `cloudflare/worker/src/web_app.js`: giao diện mới theo Mẫu 114; giữ CSP chặt (`default-src 'none'`), không tải font/script ngoài.
- `cloudflare/worker/tools/xem-thu.mjs`: cập nhật dữ liệu giả có sẵn Lịch mẫu và bài đánh dấu mã hóa.

## Kiểm
- `node --test cloudflare/worker/test/*.test.mjs` (71 test, gồm 2 bài mới cho Đợt 2).
- CI job "Test Worker Cloudflare" kiểm trang thật `https://admin.nguyenanhviet.ap.vn/`.

## Triển khai
- Cập nhật Worker qua `PUT /accounts/{id}/workers/scripts/vipassana-bell-api/content` (không chạm binding hay cron), so SHA-256 trước khi đẩy, đọc lại 9 binding và cron `*/15 * * * *`, kiểm `/v1/ping`.
- Nạp `presets/chuong_mau.json` khởi tạo từ `app/src/main/assets/chuong_mau.json` lên bucket `vipassana-bell-data`.
