# Câu lệnh tiếp quản bản 1.3

Khi AI đang làm hết lượt giữa chừng, anh Việt chép nguyên khối dưới đây gửi cho AI khác. Câu lệnh dùng được cho tới khi release `v1.3-thu2` có file APK. (Câu lệnh của bản 1.2 xem lịch sử git của file này.)

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, package vn.chuongthien.app).
Repo: github.com/KeyMagic24711/app-chuong-vipassana
Nhánh làm việc: ban-1.3

Ủy quyền (tôi nói 17/12/2026): toàn quyền tự quyết mọi việc để ra được file APK bản thử v1.3-thu2. Không cần hỏi tôi: tự vẽ mockup (ghi lại để tôi soát trên bản thử), tự đẩy mã, tự triển khai Worker trên Cloudflare bằng connector, tự dựng bản thử. Ra xong APK thu2 thì hết mọi ủy quyền: việc sau đó phải hỏi tôi.

Các bước:
1. Đọc ban-giao/BAN-GIAO-v1.3.md trên nhánh ban-1.3, trước hết mục "Đang ở đâu" (ủy quyền, kế hoạch đẩy đến thu2, ô [ ] chưa xong). Sau đó đọc hết ban-giao/KE-HOACH-v1.3.md (quy tắc, Q1–Q11 tôi đã chốt, Bước 5–7, mã băm 2 khóa ở mục 7) và mockup trong ban-giao/mockup-v1.3/.
2. Kiểm tra thực tế trước khi làm: git log nhánh ban-1.3, kết quả workflow "Kiểm thử" mới nhất, Worker trên Cloudflare (nếu đã tới Bước 5). Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Làm tiếp từ ô [ ] đầu tiên. Mỗi tính năng hoặc lỗi thêm test; test chạy trên GitHub Actions ("Kiểm thử").
4. Mỗi lần đẩy: chỉ đẩy khi run Kiểm thử trước đã chạy xong hẳn; cập nhật "Đang ở đâu" và thêm mục "Lần N" trong BAN-GIAO-v1.3.md, đẩy kèm mã. Ghi đúng kết quả từng run (xanh, đỏ, bị hủy). Lỗi mạng Maven 429 thì chạy lại job lỗi.
5. Cuối: chạy workflow "Dựng APK" với phien_ban=1.3-thu2, ban_thu=true, ghi chú tiếng Việt; tải APK về kiểm (versionCode tăng, cùng chứng chỉ ký với bản 1.2) rồi gửi tôi link và file.

Quy tắc:
- Trả lời tôi bằng tiếng Việt, ngắn gọn. Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt.
- Quản trị không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho. Không bao giờ hỏi khóa, mật khẩu hay token qua chat.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh.
- Lời hướng dẫn trong ban-giao/huong-dan/ đã duyệt, dùng nguyên văn.
- Bản thử luôn tên 1.3-thuN, không bao giờ dùng phien_ban=1.3 cho bản thử.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore, khóa hay mật khẩu. Không xóa release.
```
