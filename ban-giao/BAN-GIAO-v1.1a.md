# Bàn giao bản 1.1a (sửa lỗi) — Vipassana Bell

Ghi ngày 14/12/2026 lúc 23:16 (giờ VN). Nhánh làm việc: `sua-loi-v1.1a`, tách từ v1.1 (commit 7955fbc).

## Lỗi nghiêm trọng anh Việt báo trên máy thật (v1.1)
Đang ở **Chế độ mặc định**, bấm **Bắt đầu khóa thiền** hoặc **đặt lịch khóa thiền** thì giao diện app **không đổi**: app vẫn ở chế độ mặc định, không chuyển sang khóa thiền.

## Yêu cầu quan trọng
Không chỉ vá chỗ này. Phải đọc và suy nghĩ kỹ lại **toàn bộ phần code chạy khóa thiền**:
- tạo, sửa, xóa lịch khóa;
- bắt đầu khóa ngay;
- tự vào khóa khi đến ngày (gồm Ngày -1) và tự về Chế độ mặc định khi hết khóa;
- màn Hôm nay đọc chế độ hiện tại ra sao;
- lên lịch chuông sau mỗi lần đổi;
- khởi động lại máy, đổi giờ hệ thống, qua nửa đêm.
Dữ liệu phải có một nguồn duy nhất. Giao diện tự cập nhật khi dữ liệu đổi. Sửa tận gốc cho đúng và gọn, không chồng thêm bản vá.

## Việc cần làm
- [ ] Tái hiện lỗi; so với v1.0 (commit abbedb8) xem bản 1.0 có bị không. Commit 124c270 của v1.1 đã viết lại màn Thêm/Sửa lịch và Bắt đầu khóa trong `ui/ScheduleScreens.kt`, nên xem kỹ.
- [ ] Rà toàn bộ luồng khóa thiền như trên, ghi các lỗi tìm được vào cuối file này.
- [ ] Sửa, giữ nguyên giao diện đã chốt ở v1.1.
- [ ] Thêm test cho các luồng khóa thiền chính (mỗi lỗi một test).
- [ ] Đẩy code, chờ workflow "Kiểm thử" trên GitHub chạy qua. ScreenshotTest thỉnh thoảng lỗi chập chờn, chạy lại job lỗi là được. Không chạy cả bộ test trên máy để tiết kiệm.
- [ ] Chạy workflow "Dựng APK" với phiên bản 1.1a (versionCode tự tăng nên cài đè được mà giữ dữ liệu).
- [ ] Tạo release `v1.1a` (bản chính thức, đặt Latest), ghi chú tiếng Việt, đính kèm APK.
- [ ] Đánh dấu [x] vào file này sau mỗi bước rồi đẩy lên.

## Sau khi xong 1.1a
Làm bản 1.2 theo file `ban-giao/KE-HOACH-v1.2.md` trên chính nhánh này.

## Cấm
Không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup và các tag từ v0.1.16 trở về trước. Không commit APK, keystore hay mật khẩu.
