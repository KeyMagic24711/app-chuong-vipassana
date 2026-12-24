# Câu lệnh tiếp quản bản 1.6

Khi AI đang làm hết lượt giữa chừng, chủ dự án chép nguyên khối dưới đây gửi cho AI khác. Viết lại ngày 25/12/2026 (Lần 22, nhánh `ban-1.4`). Câu lệnh của các bản trước xem lịch sử git của file này.

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, mã gói vn.chuongthien.app) và "Bell Remote" (vn.vipassanabell.remote) để làm bản 1.6.
Repo: github.com/KeyMagic24711/app-chuong-vipassana
Nhánh làm việc: ban-1.4. Đang phát hành: 1.5 (release v1.5, versionCode 146). Bản sau từ 147 trở lên.

=== TÌNH TRẠNG: ĐANG CODE BẢN 1.6a, TÔI ĐÃ CHO TOÀN QUYỀN ĐẾN KHI RA APK ===
Được đẩy ban-1.4, triển khai Worker/D1, chạy kiểm thử và phát hành bản chính thức 1.6a mà không hỏi từng lần. Xong 2 file APK thì gửi link rồi DỪNG. Làm tới đâu xem "Đang ở đâu" và "Lần" mới nhất trong BAN-GIAO-v1.4.md.

Các bước:
1. Đọc theo thứ tự: ban-giao/BAN-GIAO-v1.4.md (mục "Đang ở đâu" và "Lần" mới nhất), ban-giao/KE-HOACH-v1.6.md, ban-giao/ban-1.6/THAY-DOI-GIAO-DIEN.md, ban-giao/ban-1.6/mockup/README.md, ban-giao/ban-1.6/icon/README.md. Ô [ ] đầu tiên trong kế hoạch là việc tiếp theo. Đọc mã liên quan trước khi sửa.
2. Kiểm thực tế: git log nhánh ban-1.4, lượt Kiểm thử mới nhất, release mới nhất. Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Kiểm thử gom còn 3 lượt: sau Bước 4, sau Bước 8, sau Bước 9 (kế hoạch, mục 1). Test viết cùng lúc với tính năng. Xong mỗi bước phải dựng được app; máy AI cần mở mạng tới dl.google.com mới dựng được. Lượt đỏ thì gom hết lỗi, sửa một lần rồi chạy lại. Test Worker chạy tại chỗ: node --test cloudflare/worker/test/
4. Mỗi lần đẩy: chỉ nhánh ban-1.4, một lượt, sau khi lượt Kiểm thử trước đã xong hẳn. Đẩy giữa chừng thì ghi [skip ci] trong commit cuối. Đẩy chỉ có tài liệu trong ban-giao/ (trừ huong-dan/) thì Kiểm thử tự không chạy. Mỗi lần đẩy đều cập nhật "Đang ở đâu", thêm mục "Lần N", đánh dấu ô trong kế hoạch và sửa câu lệnh này nếu cần.
5. Cloudflare: dùng công cụ API Cloudflare (connector) nếu có. Triển khai Worker phải giữ mọi binding cũ (APK_KEY_SHA256, BUCKET, FCM_SERVICE_ACCOUNT, MASTER_KEY_SHA256, PROGRAM_KEY_SHA256) và thêm D1 binding DB (vipassana-bell-remote, uuid ff728a69-e838-4888-a848-fc1d8b6378da); xong đọc lại binding và gọi /v1/ping. Không đổi, không đọc giá trị secret. Không xóa hay đổi đường dẫn cũ của Worker (app 1.3.1 đang dùng).
6. Bản thử: workflow "Dựng APK" với phien_ban=1.6-thuN, ban_thu=true, sau Lượt 1 và Lượt 2. Kiểm 2 APK (versionCode tăng, cùng chứng chỉ ký với 1.5, SHA-256 khớp latest.json của kênh thử) rồi gửi tôi link và các bước thử trên máy thật.
7. Bản chính thức: phien_ban=1.6a, ban_thu=false. Xong thì gửi tôi link rồi DỪNG.
8. Giữ kín: Hướng dẫn thiền và app chủ (kế hoạch, mục 4 và 5) không được nhắc ở README của kho, Hướng dẫn trong app, ghi chú phát hành hay màn thường. Không đưa file nhạc của phần này lên GitHub. Code xong tôi sẽ chuyển kho sang riêng tư.

Mẹo kỹ thuật đã gặp (chi tiết trong các mục "Lần" của BAN-GIAO-v1.3.1.md và v1.4):
- Test Robolectric: hiệu ứng màn hình chạy trên luồng chính (UiMain = Dispatchers.Main.immediate, MainEffect thay LaunchedEffect). Chờ điều kiện không đọc màn hình thì dùng rule.waitMain { } (test/ChoLuongChinh.kt), không dùng rule.waitUntil.
- Nút trong bottom sheet hoặc ở cuối màn: bấm bằng performSemanticsAction(SemanticsActions.OnClick).
- Mã PendingIntent đã dùng: 100 chuông, 101 hiện chuông, 102 mở trạng thái, 103 Bật lại chuông, 104 cảnh báo hằng ngày, 110 dọn dẹp, 111 hết tạm tắt, 201/202 RingService, 300+ mở app từ dọn dẹp. Mã mới không được trùng.
- Worker: mã không được có dấu ` hay chuỗi ${ (có test giữ) vì triển khai bằng cách dán mã vào String.raw trong lệnh gọi API Cloudflare; luôn kiểm SHA-256 của mã tải lên khớp file trong kho trước khi tải (cách làm ở BAN-GIAO-v1.4.md, Lần 3). Máy AI không gọi thẳng được api.nguyenanhviet.ap.vn; kiểm Worker thật qua job "Test Worker Cloudflare".
- gh: chỉ dùng REST (gh api ...). GraphQL bị chặn: không dùng gh release download/list; tải file release bằng gh api -H "Accept: application/octet-stream" <url asset>. Danh sách secret của Actions không đọc được qua proxy.

Quy tắc chung:
- Trả lời tôi bằng tiếng Việt, ngắn gọn, gọi tôi là "bạn". Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt. Tôi hỏi thì trả lời câu hỏi trước rồi mới làm.
- Báo tiến độ ngắn mỗi khi xong một việc hoặc có kết quả Kiểm thử. Cần tôi làm gì thì báo ngay.
- Giao diện đúng mẫu ở ban-giao/ban-1.6/mockup/. Màn mới hoặc đổi bố cục phải vẽ mẫu cho tôi duyệt trước; mẫu đánh số, không ghi đè mẫu cũ. Tính năng mới thì đề xuất riêng.
- Quản trị của app chuông không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho; 2 app ký cùng khóa. Không bao giờ hỏi khóa, mật khẩu, token hay mã chủ qua chat, không in giá trị khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Test của tính năng bị bỏ theo quyết định thì thay bằng test mới và ghi rõ lý do trong mục "Lần N".
- Lời hướng dẫn trong ban-giao/huong-dan/ dùng nguyên văn trong app; app và file phải khớp nhau (GuideTest, GuideEnTest, HomeModeTest so sánh).
- Không ghi thông tin cá nhân của tôi vào kho mã; trong tài liệu gọi tôi là "chủ dự án". Không ghi tên mô hình AI vào commit.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore, khóa, mật khẩu, file cấu hình Firebase (google-services.json), khóa tài khoản dịch vụ, mã chủ hay mã băm của mã chủ. Không xóa release.
```
