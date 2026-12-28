# Web quản trị: bàn giao (28/12/2026)

## Tình trạng
- Đang chạy: `https://admin.nguyenanhviet.ap.vn` (và `/quan-tri` trên tên miền api). Đợt 1 đã triển khai.
- **Chủ dự án chưa ưng giao diện** (nguyên văn 28/12: "Giao diện cũng chưa ổn lắm đau nhé"). Chưa nói cụ thể chỗ nào: hỏi, hoặc vẽ mẫu mới (đánh số từ 114) cho duyệt **trước khi code**.
- Quyền "toàn quyền làm web" đã xong việc. Sửa tiếp phải được duyệt.

## Web đang khác Mẫu 113 (đã duyệt) ở đâu (AI tự đối chiếu, chưa phải ý chủ dự án)
Mẫu: `ban-giao/ban-1.6b/mockup/mau-113.html`, ảnh `anh/mau-113.jpg`.
- Máy chuông: mẫu có 1 hàng 4 nút (Đánh chuông, Dừng, Âm lượng, Sửa lịch) rồi danh sách giờ; web có 4 đến 5 hàng nút, rối.
- Sửa lịch: mẫu là danh sách gọn, mỗi dòng có chữ "Sửa", dòng đổi ghi "Đã đổi từ 12:50", có "Bỏ thay đổi"; web để mọi ô nhập mở sẵn.
- Âm thanh: mẫu có ô kéo thả lớn; web chỉ có ô chọn file.
- Thứ tự mục: mẫu là Máy chuông, Lịch mẫu, Âm thanh, Cho phép; web là Máy chuông, Cho phép, Âm thanh, Cài đặt (Lịch mẫu là đợt 2).
- Chữ: mẫu dùng Be Vietnam Pro; web dùng chữ hệ thống.

## Mã
- `cloudflare/worker/src/web.js`: đăng nhập, phiên (30 phút không dùng, tối đa 12 giờ), khóa khi sai nhiều, đổi và đặt lại mật khẩu, email khôi phục, tải bài vào kho chung; chuyển tiếp sang `remote.js`, `khoa.js` bằng `env.ACTOR`.
- `cloudflare/worker/src/web_app.js`: toàn bộ giao diện (CSS và mã trình duyệt viết thành hàm, gửi bằng `toString()`). Sửa giao diện chỉ cần sửa file này. Không dùng dấu ` hay `${`.
- Sửa `remote.js`: bảng `web_mk`, hàm `checkMaster` (một mật khẩu cho web và Bell Remote). Sửa `index.js`: đường `/quan-tri`, tên miền `admin.`.
- Bảng D1 mới: `web_mk`, `web_phien`, `web_link`, `web_cai` (khóa `email`).

## Kiểm
- `node --test cloudflare/worker/test/*.test.mjs` (69 test, có `web.test.mjs`).
- Xem thử giao diện với dữ liệu giả: `node cloudflare/worker/tools/xem-thu.mjs`, chụp bằng Playwright ở bề rộng 1100 và 390.
- CI job "Test Worker Cloudflare" gọi thử trang thật.

## Triển khai (không có token Cloudflare trong máy AI)
1. Đẩy lên `ban-1.4`, lấy mã commit đầy đủ.
2. Trong công cụ `execute` của connector Cloudflare: file đổi thì đọc từ raw.githubusercontent ở đúng commit qua `POST /accounts/{id}/browser-rendering/content` (lấy phần trong `<pre>`, giải mã `&lt; &gt; &quot; &amp;`); file không đổi lấy từ `GET /workers/scripts/vipassana-bell-api/content/v2`.
3. So SHA-256 của cả 5 file với kho rồi mới `PUT` (multipart, `main_module: index.js`, liệt kê lại binding không phải secret, `keep_bindings: ["secret_text"]`). Đọc lại binding và cron.
- Mỗi lần gọi `execute` tối đa 60 giây; gói miễn phí đọc được 1 trang mỗi 10 giây, nên nhiều file thì chia lượt.
- Binding phải đủ: APK_KEY_SHA256, BUCKET, CF_ACCOUNT_ID, DB, EMAIL (send_email), FCM_SERVICE_ACCOUNT, KHOA, MASTER_KEY_SHA256, PROGRAM_KEY_SHA256. Cron `*/15 * * * *`. Tên miền Worker: api. và admin.

## Chưa kiểm trên đồ thật
- Chủ dự án chưa báo kết quả: đăng nhập, đánh chuông vào máy thật, sửa lịch rồi gửi (chưa so gói web tạo với gói app tạo), tải bài thật, thư quên mật khẩu.

## Còn thiếu
- Trên web chưa có: tùy chọn nhanh khóa đang chạy, mã PIN, xóa máy chuông, đánh sao.
- Đổi email khôi phục sang địa chỉ mới: cần secret `CF_EMAIL_TOKEN` (chủ dự án tự tạo và dán vào Cloudflare, chỉ quyền Email Routing Addresses), chưa có.
- Đợt 2 (cần bản app mới, chưa được duyệt): sửa mẫu khóa từ xa, mã hóa khi tải về, tạo nhóm nhạc.
