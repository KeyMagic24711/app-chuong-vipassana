# Web quản trị: bàn giao (28/12/2026, bản 2.0 theo Mẫu 118)

**Nền mã:** web 2.0 viết lại theo Mẫu 118 (`ban-giao/ban-2.0/mockup/mau-118.html`), không lấy mã web Đợt 2. Kế hoạch: `ban-giao/KE-HOACH-v2.0.md`.

## Mã và cách sửa
- Nguồn giao diện: `cloudflare/worker/web/` (`app.js`, `login.js`, `style.css`). Sửa xong chạy `node cloudflare/worker/tools/dung-web.mjs` để gói ra `src/web_app.js`. Không sửa thẳng `web_app.js`.
- Máy chủ: `src/web.js` (đăng nhập, phiên, các lệnh), `src/kho.js` (kho âm thanh, thùng rác, lịch mẫu), `src/khoa.js` (khóa ngắn ngày), `src/remote.js` (điều khiển máy chuông).
- Xem thử với dữ liệu giả: `node cloudflare/worker/tools/xem-thu.mjs`, mở `http://localhost:8799/quan-tri`.
- Test: `node --test cloudflare/worker/test/*.test.mjs`.

## Triển khai
- Một Worker `vipassana-bell-api`, các file: `index.js`, `remote.js`, `khoa.js`, `kho.js`, `web.js`, `web_app.js`. Lưu bản đang chạy trước khi thay. Mã không có dấu ` hay chuỗi `${`. Kiểm SHA-256 của mã tải lên khớp file trong kho.
- Binding bắt buộc giữ đủ: `APK_KEY_SHA256`, `BUCKET`, `CF_ACCOUNT_ID`, `DB`, `EMAIL`, `FCM_SERVICE_ACCOUNT`, `KHOA`, `MASTER_KEY_SHA256`, `PROGRAM_KEY_SHA256`. Cron `*/15 * * * *`. Xong đọc lại binding và gọi `/v1/ping`.

---

# Ghi chép cũ trước bản 2.0 (để tra cứu)

**Nền mã:** app lấy từ 1.6d; web mới lấy nền từ commit `016454c` (web đợt 1). Không tham khảo mã 1.7 trở đi, mã web Đợt 2, Mẫu 114, 115, 116.

## Tình trạng đang chạy thật
- Địa chỉ: `https://admin.nguyenanhviet.ap.vn` (và `/quan-tri` trên tên miền api).
- Bản đang chạy trên Cloudflare Worker `vipassana-bell-api`: **Đợt 2 (Mẫu 114)**. Chỉ để chạy tạm. App đang phát hành là 1.6d: lịch mẫu và chế độ mã hóa sửa trên web này không có tác dụng ở 1.6d.
  - Đã có API Worker Đợt 2 trong `cloudflare/worker/src/web.js`: `POST/PATCH /quan-tri/api/kho/nhom`, `PATCH /quan-tri/api/kho/item`, `GET/PUT /quan-tri/api/mau`; đã nạp sẵn `presets/chuong_mau.json` lên R2 `vipassana-bell-data`.
  - Test Worker: 71/71 đạt (`node --test cloudflare/worker/test/*.test.mjs`).

## Yêu cầu thiết kế lại mới của chủ dự án (28/12/2026 — CHƯA CODE, đang ở bước Mẫu 117)
Chủ dự án thấy giao diện Mẫu 114 vẫn còn gò bó (khung hẹp, thao tác nhiều bước như điện thoại, chưa tận dụng chuột & bàn phím) và muốn thiết kế lại toàn bộ Web theo tư duy UX/UI hiện đại, không phụ thuộc tông màu cũ:
1. **Bố cục Studio rộng toàn màn hình (Desktop-first + Mobile responsive):**
   - Thanh điều hướng trái + vùng làm việc rộng + ngăn chi tiết (Inspector) trượt bên phải; hỗ trợ Sáng / Tối Studio; phím tắt `Ctrl+K` (tìm nhanh), `Space` (nghe thử), sửa trực tiếp trên dòng (inline edit), bỏ `prompt()`/`confirm()` trình duyệt.
2. **Lịch mẫu có vòng đời Bản nháp → Phát hành → Thu hồi về nháp:**
   - Lưu nháp thoải mái trên web không ảnh hưởng máy chuông; bấm **Phát hành** mới xuất ra `presets/chuong_mau.json` cho app tải về; bấm **Thu hồi về nháp** để ẩn khỏi *Mẫu có sẵn* (máy đã tải giữ nguyên lịch đang chạy).
3. **Chuông kết hợp nhiều phần KHÔNG GIỚI HẠN số phần:**
   - Bộ ghép nhiều phần (Combo Composer) dùng được cho cả Lịch mẫu và Sửa lịch máy chuông: thêm/xóa/đổi thứ tự không giới hạn số phần; mỗi phần chọn độc lập (1 bài cố định / Xoay vòng nhóm / Mỗi ngày 1 bài) và cách tính giờ (Nối tiếp / Bắt đầu lúc / Kết thúc đúng lúc), có thanh xem trước trình tự phát.
4. **Kho âm thanh kiểu Media Studio (có thể thiết kế lại cả cấu trúc kho):**
   - Thanh nghe thử cố định ở đáy màn hình, hàng đợi tải lên nhiều file (kéo thả, đổi tên/chọn nhóm/bật mã hóa hàng loạt), tìm kiếm & lọc (`Để thường` / `Mã hóa` / `Chưa dùng`), chọn nhiều thao tác hàng loạt, hiển thị bài đang dùng ở mẫu nào, **thay file mới giữ nguyên liên kết**, **Thùng rác (xóa mềm)**.
5. **Tab "Tất cả thiết bị" (toàn bộ app đã cài):**
   - Xem hết mọi app *Vipassana Bell* và *Bell Remote* (mọi phiên bản cũ/mới): phiên bản đang cài, bao lâu chưa liên hệ, trạng thái bật **Hướng dẫn thiền (phần giữ kín)**.
   - Bấm vào từng máy mở Inspector để thao tác sâu tại chỗ: cấp/thu hồi quyền Hướng dẫn thiền, đặt/đổi mật khẩu vào, đặt/bỏ mã PIN, sao lưu, đẩy cập nhật app, đổi tên, xóa tạm/lấy lại.
6. **Tab "Hướng dẫn thiền" (chỉ hiện sau khi đăng nhập web):**
   - Tạo khóa mới, quản lý Bản nháp / Đang mở, thiết kế thời khóa biểu phát bài theo từng ngày trực tiếp bằng bảng, tải & nghe thử kho bài riêng, xem/thu hồi danh sách máy được cấp khóa đó ngay cột phải.

## Mẫu mới đã vẽ (không ghi đè mẫu cũ; mẫu tiếp theo đánh số từ 118)
- (đã bỏ) `ban-giao/ban-1.6b/mockup/mau-115.html`: bản xem trước tương tác Desktop/Mobile, Sáng/Tối Studio cho **Máy chuông**, **Lịch mẫu (Nháp/Phát hành/Thu hồi)**, **Kho âm thanh Studio (hàng đợi tải lên, chọn nhiều, thanh phát đáy)**, `Ctrl+K`.
- (đã bỏ) `ban-giao/ban-1.6b/mockup/mau-116.html`: bản xem trước tương tác bổ sung **Tất cả thiết bị + Inspector thao tác sâu**, **Bộ ghép chuông nhiều phần không giới hạn**, và **Soạn khóa Hướng dẫn thiền**.

### Mẫu 117 (chờ duyệt): `ban-giao/ban-1.6b/mockup/mau-117.html`
- Mỗi màn một nút chính. Lịch mẫu tự lưu nháp; "Thu hồi về nháp" nằm trong menu ⋯. Phát hành và Gửi tới máy đều hiện danh sách chỗ sửa trước.
- Đánh chuông: chọn số tiếng rồi mới bấm đánh.
- Ghép nhiều phần trong ngăn phải, có hình trình tự theo thời gian; phần bị đè báo đỏ, nói rõ giờ cần dời tới, và chặn phát hành.
- Giờ 24 giờ, sửa tại dòng. Lịch máy và lịch mẫu dùng chung một bộ sửa chuông.
- Việc lấy lại được có Hoàn tác; chỉ hỏi lại khi ảnh hưởng tới máy hoặc lịch đang phát hành.
- Trình phát chỉ hiện khi đang nghe. Điện thoại: bảng thành danh sách, ngăn chi tiết trượt từ dưới, 5 mục ở đáy.
- Cần thêm khi code: máy chủ có trạng thái nháp cho lịch mẫu và khóa riêng, thùng rác âm thanh, thay file giữ liên kết; app (từ 1.6d) nhận lịch mẫu từ xa và mã hóa bài khi tải.

## Mã hiện tại & triển khai
- `cloudflare/worker/src/web.js`, `web_app.js`: bản Đợt 2 (Mẫu 114), không dùng làm nền. Khi làm web mới có thể tách mã giao diện thành thư mục nguồn riêng (`cloudflare/web/` đã dùng cho trang giới thiệu) rồi đóng gói tự động ra `web_app.js` (vẫn giữ quy tắc không dùng dấu ` hay `${`, chạy trên đúng 1 Worker `vipassana-bell-api`).
- Binding bắt buộc giữ đủ: `APK_KEY_SHA256`, `BUCKET`, `CF_ACCOUNT_ID`, `DB`, `EMAIL`, `FCM_SERVICE_ACCOUNT`, `KHOA`, `MASTER_KEY_SHA256`, `PROGRAM_KEY_SHA256`. Cron `*/15 * * * *`.
