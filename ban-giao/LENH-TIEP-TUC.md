# Câu lệnh tiếp quản bản 1.2

Khi AI đang làm hết lượt giữa chừng, anh Việt chép nguyên khối dưới đây gửi cho AI khác. Câu lệnh dùng được ở mọi giai đoạn, cho tới khi release v1.2 có file APK.

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, package vn.chuongthien.app).
Repo private: github.com/KeyMagic24711/app-chuong-vipassana
Nhánh làm việc: ban-1.2

Mục tiêu: làm xong bản 1.2 cho tới khi có release v1.2 (Latest) đính kèm APK.

Các bước:
1. Đọc ban-giao/BAN-GIAO-v1.2.md trên nhánh ban-1.2, trước hết là mục "Đang ở đâu" ở đầu file (đã xong gì, đang dở gì, việc tiếp theo, đang chờ tôi việc gì). Sau đó đọc hết ban-giao/KE-HOACH-v1.2.md (quy tắc, quyết định đã chốt, các bước 0 đến 12, mockup).
2. Kiểm tra thực tế trước khi làm: git log nhánh ban-1.2 và kết quả workflow "Kiểm thử" mới nhất. Nếu file ghi chép khác với mã hoặc kết quả CI thì tin mã và CI, rồi sửa lại file ghi chép.
3. Làm tiếp từ "Việc tiếp theo". Mỗi lỗi hoặc tính năng mới thêm 1 test; test chạy trên GitHub Actions (workflow "Kiểm thử").
4. Mỗi lần đẩy lên GitHub: cập nhật mục "Đang ở đâu" và thêm mục "Lần N" (sửa gì, làm thêm gì) trong ban-giao/BAN-GIAO-v1.2.md, đẩy kèm cùng mã.
5. Bước cuối (Bước 12): chạy workflow "Dựng APK" với phiên bản 1.2, tạo release v1.2 (Latest), ghi chú tiếng Việt, đính kèm APK.

Quy tắc:
- Trả lời tôi bằng tiếng Việt, ngắn gọn. Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt.
- Giao diện đúng mockup đã duyệt (ban-giao/mockup-v1.2/index.html); màn mới hoặc đổi bố cục phải vẽ mockup cho tôi duyệt trước.
- Hỏi tôi trước khi đẩy mã lên GitHub.
- Quản trị không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh.
- Lời hướng dẫn trong ban-giao/huong-dan/ đã duyệt, dùng nguyên văn; trước khi sửa mã Bước 10 phải gửi tôi danh sách sẽ đổi gì để duyệt.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore hay mật khẩu. Không xóa release.
```
