# Bàn giao bản v1.1 (Vipassana Bell)

Cập nhật: 14/12/2026 22:30 (giờ Việt Nam).

## Nhánh và gốc
- Nhánh làm v1.1: `apk-ban-1-1-sua-quan-tri` (local: `v11`), tách từ commit **abbedb8** (= bản v1.0).
- KHÔNG đụng: `main`, `mockup-14-12-2026`, `sua-theo-mockup`, các tag ≤ v0.1.16 (và v0.1.18, v0.1.19, v1.0).
- Tạm dừng: v1.2 (nhánh `apk-giai-thich-toan-app`: dấu "?" + dọn code) và v1.3 (launcher).

## Cách build
- JDK 17, Android SDK (compileSdk theo `app/build.gradle.kts`), chạy `./gradlew assembleDebug` (đặt `JAVA_HOME` trỏ JDK 17).
- Kiểm thử cục bộ: `./gradlew testDebugUnitTest lintDebug`.
- GitHub Actions: workflow **"Kiểm thử"** (tự chạy trên nhánh không phải main: build + lint + unit test, rồi job emulator), workflow **"Dựng APK"** (chạy tay, `workflow_dispatch`, nhập `phien_ban` = `1.1`; ký bằng secrets SIGNING_*, tạo release v1.1).
- Keystore KHÔNG nằm trong repo (ở `/workspace/android/_keystore/` trên box + secrets của GitHub).
- versionName lấy từ biến VERSION_NAME (CI), versionCode = 100 + số lần chạy workflow.

## Danh sách việc v1.1
- [x] 1. Chạm dòng "Phiên bản" 10 lần (trước là 7) → vào thẳng Quản trị, không bao giờ hỏi mật khẩu.
- [x] 2. Bỏ chữ "XAC NHAN" phải gõ: khi tắt "Hỏi mật khẩu quản trị" thì các việc đã tích chạy luôn. Giữ nguyên phần còn lại như v1.0.
- [x] 3. Gộp "Thao tác cần mật khẩu" thành một dòng, mặc định thu gọn.
- [x] 4. Mật khẩu Quản trị: MỘT ô, điền sẵn mật khẩu hiện tại, nút con mắt (chạm hiện, chạm lại ẩn), nút Lưu chỉ hiện khi có thay đổi; không gõ lại, không hỏi mật khẩu cũ.
- [x] 5. Mọi màn Thêm/Sửa: Lưu ở cuối; chế độ Sửa: Lưu rồi nút Xóa đỏ đặc dưới cùng; không còn Lưu ở thanh trên. (Đã đổi: Sửa/Thêm chuông, Sửa lịch khóa thiền. Các hộp thoại Lưu/Tạo khác vốn đã ở cuối.)
- [x] 6. Thêm/Sửa lịch khóa thiền gọn: "Bắt đầu chuông: CN 13/12/2026 (Ngày -1)"; báo trùng "Trùng lịch X (21/12 - 02/01/2027). Vui lòng chọn ngày khác hoặc sửa lịch cũ."; bỏ đoạn "Lưu xong là xong…" và dòng "Kết thúc…"; nhắc "1 ngày trước · 20:00 · Thứ Bảy 12/12/2026". Màn "Bắt đầu khóa" cũng rút gọn.
- [x] 7. Lỗi Phát thử chuông Thiền chung không có thanh tua: ĐÃ SỬA (RingService.preview/previewWithScreen có tham số groupSit; startPreview gán sau begin; EditBellScreen truyền groupSit của chương trình). Test: PreviewTest (cờ mang sang service), RingUiTest (thanh tua / đếm ngược / nút Dừng ở đáy). Robolectric không lên được trạng thái RingService nên không có test chạy dịch vụ thật.
- [x] 8. Màn chuông đang kêu: tên bài căn giữa; bỏ nút tròn và nhãn "DỪNG CHUÔNG"; một nút "Dừng chuông" rộng, bo góc, cao 64dp, ở sát đáy, thông tin phát ngay phía trên. (UiFlowTest androidTest đã đổi sang tìm chữ "Dừng chuông".)
- [x] 9. (XONG 14/12/2026 22:52) CI xanh (250 test, job emulator OK) → Dựng APK 1.1 (commit 7955fbc) → release v1.1 pre-release: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.1 . Việc cũ: CI xanh → chạy "Dựng APK" phiên bản 1.1 → release v1.1 (pre-release, ghi chú tiếng Việt: `/workspace/android/vipassana-docs/ghi-chu-v1.1.md`; thêm mục 7, 8 vào ghi chú) → tải APK về `/workspace/android/apk-out-vipassana/VipassanaBell-1.1.apk`, kiểm tra versionName 1.1, versionCode > 120, cùng chữ ký (SHA-256 5b541fdcb0d280a3c69b2a8a451dcb46c574e6302fb4485c123903ec9e796bbd).

## Ghi chú
- Ảnh màn hình: `/workspace/android/vipassana-docs/xem-truoc-v1.1/`.
- Test ảnh tạm: `RingShotTest` (chụp màn chuông, ra `app/build/shots/chuong`).
