# Câu lệnh tiếp quản bản 1.3

Khi AI đang làm hết lượt giữa chừng, anh Việt chép nguyên khối dưới đây gửi cho AI khác. Viết lại ngày 17/12/2026, sau bản thử `v1.3-thu3`; sửa 17/12 khi anh ủy quyền đến thu4 (đã hết) và khi anh ủy quyền đến thu5. (Câu lệnh cũ đến thu2 và của bản 1.2 xem lịch sử git của file này.)

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, package vn.chuongthien.app).
Repo: github.com/KeyMagic24711/app-chuong-vipassana
Nhánh làm việc: ban-1.3

Đang có ỦY QUYỀN ĐẾN THU5 (nguyên văn trong BAN-GIAO-v1.3.md, mục "Đang ở đâu"): tự làm hết các ô [ ] trong "Kế hoạch đến thu5" (mockup M7 tự duyệt, sửa chữ theo ban-giao/de-xuat-ngon-ngu-v1.3.md, 3 việc giao diện theo ban-giao/tong-hop-chinh-sua-ban-tiep-theo.md, sửa hướng dẫn, đẩy, Kiểm thử xanh, dựng v1.3-thu5, kiểm APK, gửi tôi, đẩy bàn giao). Ra thu5 và đẩy bàn giao xong thì hết quyền; sau đó hỏi tôi trước khi đẩy mã, dựng bản thử, triển khai Worker hay đổi giao diện.

Các bước:
1. Đọc ban-giao/BAN-GIAO-v1.3.md trên nhánh ban-1.3, trước hết mục "Đang ở đâu" (việc tiếp theo đang chờ tôi). Sau đó đọc ban-giao/KE-HOACH-v1.3.md (quy tắc, Q1–Q11 tôi đã chốt, mục 5 tiến độ các bước, mã băm 2 khóa ở mục 7) và mockup trong ban-giao/mockup-v1.3/.
2. Kiểm tra thực tế trước khi làm: git log nhánh ban-1.3, kết quả workflow "Kiểm thử" mới nhất, release mới nhất (v1.3-thu4 là pre-release, Latest vẫn là v1.2). Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Hỏi tôi việc cần làm tiếp, đề xuất theo danh sách "Việc tiếp theo (chờ anh)" và "Việc khác còn chờ anh". Mỗi tính năng hoặc lỗi thêm test; test chạy trên GitHub Actions ("Kiểm thử").
4. Mỗi lần đẩy (sau khi tôi đồng ý): chỉ đẩy khi run Kiểm thử trước đã chạy xong hẳn; gom sửa vào một lần đẩy; cập nhật "Đang ở đâu" và thêm mục "Lần N" trong BAN-GIAO-v1.3.md, đẩy kèm mã. Ghi đúng kết quả từng run (xanh, đỏ, bị hủy). Lỗi mạng Maven 429 hay test máy ảo quá giờ không do mã thì chạy lại job lỗi.
5. Dựng bản thử (khi tôi đồng ý): workflow "Dựng APK" với phien_ban=1.3-thuN (N tiếp theo), ban_thu=true, ghi chú tiếng Việt. Workflow tự đưa APK lên kênh thử apk/test/ để máy đang chạy bản thử tự báo. Tải APK về kiểm (versionCode tăng, cùng chứng chỉ ký với bản 1.2, SHA-256 khớp latest.json) rồi gửi tôi link và file.

Quy tắc:
- Trả lời tôi bằng tiếng Việt, ngắn gọn. Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt.
- Giao diện đúng mockup đã duyệt; màn mới hoặc đổi bố cục phải vẽ mockup cho tôi duyệt trước.
- Quản trị không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho. Không bao giờ hỏi khóa, mật khẩu hay token qua chat, không in giá trị khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh.
- Lời hướng dẫn trong ban-giao/huong-dan/ dùng nguyên văn (bản v1.3 do AI soạn, tôi đang soát; sửa lời phải hỏi tôi).
- Bản thử luôn tên 1.3-thuN, không bao giờ dùng phien_ban=1.3 cho bản thử. Bản 1.3 chính thức chỉ dựng khi tôi đồng ý.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore, khóa hay mật khẩu. Không xóa release.
```
