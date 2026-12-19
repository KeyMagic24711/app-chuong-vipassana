# Câu lệnh tiếp quản bản 1.3.1

Khi AI đang làm hết lượt giữa chừng, chủ dự án chép nguyên khối dưới đây gửi cho AI khác. Viết lại ngày 19/12/2026 cho bản 1.3.1 (nhánh `ban-1.3.1`, tách từ tag `v1.3`). Câu lệnh của bản 1.3 và các bản trước xem lịch sử git của file này.

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, package vn.chuongthien.app).
Repo: github.com/KeyMagic24711/app-chuong-vipassana
Nhánh làm việc: ban-1.3.1

ĐANG CÓ ỦY QUYỀN đến bản 1.3.1 chính thức (tôi gửi 19/12/2026, nguyên văn trong BAN-GIAO-v1.3.1.md mục "Đang ở đâu"): tự duyệt mọi việc (mockup, câu chữ, lời hướng dẫn, đẩy mã, dựng bản thử, dựng bản 1.3.1 chính thức) để làm xong kế hoạch 1.3.1, gửi APK cho tôi và đẩy bàn giao. Xong thì hết quyền: từ đó hỏi tôi trước mọi việc. Kế hoạch bản 1.4 (điều khiển từ xa, app Bell Remote) đã ghi ở nhánh ban-1.4, chỉ làm khi tôi duyệt sau bản 1.3.1.

Các bước:
1. Đọc ban-giao/BAN-GIAO-v1.3.1.md trên nhánh ban-1.3.1, trước hết mục "Đang ở đâu" (việc tiếp theo và đang chờ tôi điều gì). Sau đó đọc ban-giao/KE-HOACH-v1.3.1.md (quy tắc, 25 mục đã chốt, thứ tự các bước có ô tiến độ) và ban-giao/ra-soat-v1.3-claude.md (bản rà soát gốc, mỗi mục có dòng quyết định). Kế hoạch 1.4 đọc ở nhánh ban-1.4: ban-giao/BAN-GIAO-v1.4.md và ban-giao/KE-HOACH-v1.4.md.
2. Kiểm tra thực tế trước khi làm: git log nhánh ban-1.3.1, kết quả workflow "Kiểm thử" mới nhất, release mới nhất (Latest là v1.3). Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Làm theo đúng thứ tự trong kế hoạch, ô [ ] đầu tiên là việc tiếp theo. Mỗi tính năng hoặc lỗi thêm test; test chạy trên GitHub Actions ("Kiểm thử"), không chạy trên máy.
4. Mỗi lần đẩy: mỗi lần chỉ đẩy một nhánh, một lượt; chỉ đẩy khi run Kiểm thử trước đã chạy xong hẳn (đẩy tiếp cùng nhánh thì lượt cũ bị hủy); lần đẩy chỉ đổi tài liệu trong ban-giao/ (trừ ban-giao/huong-dan/) không chạy Kiểm thử; gom sửa vào một lần đẩy; cập nhật "Đang ở đâu", đánh dấu ô tiến độ trong kế hoạch và thêm mục "Lần N" trong BAN-GIAO-v1.3.1.md, đẩy kèm mã. Ghi đúng kết quả từng run (xanh, đỏ, bị hủy). Lỗi mạng Maven 429 hay test máy ảo quá giờ không do mã thì chạy lại job lỗi.
5. Dựng bản thử (theo ủy quyền, sau Bước 6 và Bước 9 của kế hoạch): workflow "Dựng APK" với phien_ban=1.3.1-thuN (N tiếp theo), ban_thu=true, ghi chú tiếng Việt. Tải APK về kiểm (versionCode tăng, cùng chứng chỉ ký với bản 1.3, SHA-256 khớp latest.json) rồi gửi tôi link và file.

Quy tắc:
- Trả lời tôi bằng tiếng Việt, ngắn gọn. Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt.
- Giao diện đúng mockup đã duyệt; màn mới hoặc đổi bố cục phải vẽ mockup cho tôi duyệt trước.
- Quản trị không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho. Không bao giờ hỏi khóa, mật khẩu hay token qua chat, không in giá trị khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Test của tính năng bị bỏ theo quyết định thì thay bằng test mới và ghi rõ lý do trong mục "Lần N".
- Lời hướng dẫn trong ban-giao/huong-dan/ dùng nguyên văn; sửa lời phải hỏi tôi.
- Bản thử luôn tên 1.3.1-thuN, không bao giờ dùng phien_ban=1.3.1 cho bản thử. Bản 1.3.1 chính thức dựng theo ủy quyền khi đã làm xong kế hoạch và Kiểm thử xanh.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore, khóa hay mật khẩu. Không xóa release.
```
