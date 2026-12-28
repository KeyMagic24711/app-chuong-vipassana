# Kế hoạch bản 2.0 (chủ dự án duyệt 28/12/2026)

Nền mã: 1.6d. Gồm web quản trị viết lại, phần máy chủ đi kèm và hai APK. Mẫu: `ban-2.0/mockup/mau-118.html` (web, theo bố cục và tính năng của Mẫu 116 cho hiện đại hơn), `ban-2.0/mockup/mau-119.html` (app). Mẫu 117 không dùng.

## 1. Web quản trị (Mẫu 118)
- Mã nguồn ở `cloudflare/worker/web/` (`app.js`, `login.js`, `style.css`). `node cloudflare/worker/tools/dung-web.mjs` gói ra `src/web_app.js`; có test giữ hai bên khớp nhau. Xem thử với dữ liệu giả: `node cloudflare/worker/tools/xem-thu.mjs`, mở `http://localhost:8799/quan-tri`.
- Sáu màn: Máy chuông, Lịch mẫu, Kho âm thanh, Khóa ngắn ngày, Thiết bị, Cài đặt.

## 2. Máy chủ (`cloudflare/worker/src/kho.js`)
- Kho âm thanh: `audio/list.json` vẫn là danh sách duy nhất, app cũ đọc như trước. Trường thêm: `was` (đường dẫn cũ của bài đã thay file), `encrypted` (bài cần bảo vệ, file chuyển sang R2 riêng, chỉ tải qua `/v1/kho/<đường dẫn>`).
- Thùng rác giữ 30 ngày. Hết hạn mà máy nào, lịch nào hay app cũ còn dùng thì vẫn chưa xóa file.
- Lịch mẫu: bảng D1 `w_mau` giữ bản nháp và bản đã phát hành, `w_mau_cu` giữ các bản trước. Phát hành ghi ra `presets/mau-2.json`. Không đụng `presets/chuong_mau.json` cũ.
- Khóa ngắn ngày: trạng thái nháp (bảng `k_nhap`), app không thấy khóa nháp.
- D1 chỉ thêm bảng, không đổi bảng cũ. Mọi đường dẫn cũ giữ nguyên.

## 3. App
- Lịch mẫu lấy từ `presets/mau-2.json` (`Presets.refresh`), chưa có thì dùng 8 mẫu đóng sẵn. Mẫu đã tải về máy không tự đổi.
- Nhóm nhạc, thứ tự, tên bài theo `list.json`. Bài thay file: tự tải lại khi có Wi-Fi và không có khóa đang chạy, file cũ phát tới khi tải xong (`Library.follow`, `Library.stale`).
- Bài cần bảo vệ: `Sealed.kt`, mã hóa ngay khi ghi xuống máy, chỉ giải lúc phát.
- Hỏi lại danh sách trên mạng nhiều nhất 6 tiếng một lần (`Library.refresh`), và mỗi khi mở màn Nhạc chuông, Mẫu khóa.
- Khóa ngắn ngày theo Mẫu 119:
  - Vào khóa thiếu nhạc thì hỏi tải, để sau được; chọn Để sau thì không tự tải ngầm.
  - Bell Remote có trang xin quyền ghi rõ mục đích (`KhoaQuyen.kt`).
  - Dịch vụ phát sống suốt buổi. App khác phát tiếng thì vẫn phát. Cuộc gọi và mất loa thì tạm nghỉ, hết chuyện tự phát tiếp. Máy tắt app giữa bài thì tự phát tiếp gần chỗ dừng, nếu máy cho phép.
- Không đổi cấu trúc CSDL (vẫn bản 10).

## 4. Android không cho làm
- Đang có cuộc gọi thì Android bắt mọi app im tiếng.
- Tắt nguồn, hết pin hay bấm Buộc dừng thì không app nào tự phát lại được.
- App không tắt được tiếng của app khác: hai tiếng chồng nhau.
