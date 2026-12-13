# Bàn giao thay đổi: nhánh sua-theo-mockup

Ghi lại cụ thể mỗi lần đẩy đã sửa gì, làm thêm gì. Lần mới ghi lên đầu.
Bản gốc so sánh: `main` = 0.1.10 (commit `68757ef`). Kế hoạch sửa: `ban-giao/tai-lieu/danh-sach-sua-ma.md` ở nhánh `ban-giao`.

---

## Lần 2 · commit `903f2e2` · Nhóm 2: khung chung của app

**Sửa**
- Màu cả app theo đúng bộ mockup, chế độ sáng và tối (nền trắng, tiêu đề navy, điểm nhấn vàng; tối: nền xanh đêm, chữ kem). Bo góc thẻ 14, hộp thoại 24. File `ui/Theme.kt`.
- Thanh trên mọi màn: nền trắng, tiêu đề navy 22sp, biểu tượng nét mảnh vẽ lại đúng mockup (`ui/MockIcons.kt`).
- Menu ☰ làm lại như mockup: bánh xe Pháp và tên app ở đầu; thẻ "Đang chạy" (khóa đang chạy, hoặc Chế độ mặc định); các mục Hôm nay, Tạm tắt chuông, Lịch khóa thiền, Chương trình chuông, Nhạc chuông, vạch ngăn, Khắc phục sự cố, Cài đặt; cuối menu chọn Giao diện (Theo máy, Sáng, Tối), bấm là đổi ngay.
- Bỏ Lịch sử chuông khỏi menu (vẫn mở được từ Cài đặt).
- Đổi tên: "Lịch khai giảng" thành "Lịch khóa thiền"; "Kiểm tra độ tin cậy" thành "Khắc phục sự cố" (cả trên thông báo). Nút thêm lịch ghi "Thêm lịch mới". Màn sửa lịch: "Thêm/Sửa lịch khóa thiền".
- Bỏ câu "Xem màn Kiểm tra độ tin cậy" ở Hôm nay, thay bằng nút "Khắc phục sự cố".

**Làm thêm**
- Biểu tượng nhà ở góc trên mọi màn (trừ Hôm nay): bấm một lần là về Hôm nay.
- Đang sửa chuông hoặc lịch khóa thiền mà chưa lưu, bấm nhà thì hỏi "Chưa lưu thay đổi" với Hủy và Lưu; chọn nút nào cũng về Hôm nay. Lưu mà bị lỗi (vd. trùng giờ) thì ở lại màn để thấy lỗi.
- Biểu tượng bánh xe Pháp `res/drawable/ic_wheel.xml` (lấy từ biểu tượng app).

**Chưa làm trong nhóm 2 (để bước sau)**
- Chọn Ngôn ngữ ở cuối menu: làm cùng bước tách chữ Việt và Anh.
- Nút "Bắt đầu khóa thiền" trong thẻ menu: làm ở nhóm 6.
- Màn Thiết lập ban đầu (không có nút nhà): nhóm 11. Màn Tạo chương trình hỏi "Chưa lưu": nhóm 5.

---

## Lần 1 · commit `0fd5d5b` · Dữ liệu và lỗi Tạm tắt (đã dựng thành v0.1.11 thử và v0.1.12 trên Releases)

**Làm thêm (dữ liệu)**
- Chương trình có **ngày bắt đầu khóa (Ngày 0)**; các ngày trước đó đánh số âm (Ngày -1...). Cột mới `startIndex`, `startManual`.
- Loại chương trình **Thiền chung** (cột `isShared`): sửa chuông không phải xác nhận lần 2.
- **Chế độ mặc định không bắt buộc**: bỏ trống thì ngày không có khóa sẽ "Hôm nay không có chuông nào".
- Cơ sở dữ liệu lên bản 4 (tự nâng từ bản 3, giữ dữ liệu). File sao lưu lên bản 4; file cũ vẫn nhập được.
- Lịch khóa thiền tính đúng ngày đầu khi chương trình có ngày âm: báo "Bắt đầu kêu chuông: ... (Ngày -1, trước ngày khai giảng)", kiểm tra trùng lịch tính từ ngày âm đầu tiên, nhắc tối hôm trước ngày đầu tiên.
- Chèn ngày, xóa ngày giữ đúng ngày bắt đầu (xóa đúng ngày bắt đầu thì ngày kế tiếp thành Ngày 0).

**Sửa lỗi**
- Bảng Tạm tắt chuông tự hiện lại mỗi lần quay về Hôm nay.

**Lưu ý**
- Đã cài bản này thì muốn quay lại 0.1.10 phải gỡ app rồi cài lại (cơ sở dữ liệu bản 4).
