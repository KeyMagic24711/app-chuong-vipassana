# Kế hoạch bản 1.2 — Vipassana Bell

Chốt với anh Việt ngày 14/12/2026 lúc 22:46 (giờ VN). Kế hoạch này thay toàn bộ kế hoạch cũ của bản 1.2 (nút "?" ở mọi màn, dọn code) và bản 1.3 (launcher, rà soát toàn app). Kế hoạch cũ đã hủy.

**Chỉ bắt đầu code khi v1.1 đã phát hành.** Làm trên nhánh mới tách từ nhánh v1.1 (`apk-ban-1-1-sua-quan-tri`). Nhánh cũ `apk-giai-thich-toan-app` (gắn "?" ở mọi màn) chỉ dùng để tham khảo câu chữ, không gộp vào.

## Nguyên tắc
- Làm sao tốn ít token nhất: ít file, dùng lại thành phần sẵn có, không thêm thư viện.
- Test thì chạy trên GitHub Actions (workflow "Kiểm thử"), không chạy cả bộ test trên máy. Mỗi tính năng mới chỉ thêm 1 test.
- Lỗi, cảnh báo và trạng thái đang chạy luôn hiện thẳng ra, không giấu sau "?".
- versionCode phải tăng để cài đè lên bản cũ mà vẫn giữ dữ liệu. Phát hành bằng tag v1.2 (pre-release), kèm ghi chú tiếng Việt.

## 1. Nút "?" chỉ đặt ở chỗ hợp lý
- [ ] Rà từng màn. Chỉ gắn "?" khi lời giải thích dài, chen vào màn sẽ rối.
- [ ] Chỗ nào một dòng ghi chú nhỏ là đủ và màn vẫn đẹp thì để dòng ghi chú, không gắn "?". Nhiều "?" quá trông xấu.
- [ ] Liệt kê các chỗ có "?" vào cuối file này.

## 2. Sửa câu chữ trong các ô giải thích
- [ ] Rà lại câu văn trong mọi ô giải thích nổi cho mạch lạc, dễ hiểu.
- [ ] Chấm câu đúng, mỗi ý một đoạn, có xuống dòng cho dễ đọc. Làm cả bản tiếng Việt lẫn tiếng Anh.

## 3. Chế độ launcher (dùng app làm màn hình chính)
- [ ] Trong Quản trị có công tắc "Dùng làm màn hình chính", mặc định tắt. Công tắc này bật hoặc tắt một activity-alias HOME.
- [ ] Khi bật: nút Home về màn Hôm nay, bấm Back ở Hôm nay không thoát app, máy khởi động xong thì tự mở app.
- [ ] Trong Quản trị có các lối thoát, có hỏi mật khẩu nếu được tích: mở Cài đặt điện thoại, mở màn chọn ứng dụng màn hình chính, "Thôi dùng làm màn hình chính".
- [ ] Lưu ý ghi trong hướng dẫn: máy Xiaomi dùng cử chỉ có thể bị hạn chế với launcher bên thứ ba; chế độ này không thay cho cấp quyền và không khóa máy hoàn toàn (không dùng device-owner). Anh Việt tự thử trên máy Xiaomi thật.

## 4. Trang hướng dẫn trong Quản trị
- [ ] Mọi công tắc và hướng dẫn của chế độ launcher nằm trong Quản trị.
- [ ] Hướng dẫn dài thì làm thành một trang riêng (cuộn được), không nhét vào ô nổi.
- [ ] Có hình minh họa nếu làm được. Cách rẻ nhất là dùng ảnh chụp màn hình app từ test ScreenshotTest, nén nhỏ rồi đưa vào drawable.

## 5. Trang "Hướng dẫn sử dụng" cho người dùng
- [ ] Trang riêng hướng dẫn các tính năng bên ngoài (Hôm nay, lịch khóa thiền, chuông, Phát thử, Tạm tắt…), không có phần Quản trị.
- [ ] Luôn có mục "Hướng dẫn sử dụng" trong Cài đặt.
- [ ] Trong Quản trị có công tắc "Hiện Hướng dẫn sử dụng ở menu". Bật thì mục này hiện thêm ở menu chính. Tắt thì chỉ còn trong Cài đặt.
- [ ] Có hình minh họa nếu làm được (cách làm như mục 4).
- [ ] Gợi ý cho đỡ tốn: một màn `GuideScreen` dùng chung cho cả hai trang, nội dung là danh sách mục (tiêu đề, đoạn văn, ảnh) đặt trong strings.xml.

## Phát hành
- [ ] Đẩy code, chờ "Kiểm thử" chạy qua, chạy "Dựng APK" với phiên bản 1.2.
- [ ] Phát hành v1.2 (pre-release), ghi chú tiếng Việt, kèm ảnh màn hình mới.

## Cấm
Không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup và các tag từ v0.1.16 trở về trước. Không commit APK, keystore hay mật khẩu.
