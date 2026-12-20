# Câu lệnh tiếp quản bản 1.4

Khi AI đang làm hết lượt giữa chừng, chủ dự án chép nguyên khối dưới đây gửi cho AI khác. Viết lại ngày 19/12/2026 (Lần 1 của bản 1.4, nhánh `ban-1.4`). Câu lệnh của bản 1.3.1 và các bản trước xem lịch sử git của file này.

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, package vn.chuongthien.app) và app điều khiển "Bell Remote" (mã gói vn.vipassanabell.remote) của bản 1.4.
Repo: github.com/KeyMagic24711/app-chuong-vipassana (kho công khai)
Nhánh làm việc: ban-1.4. Bản 1.4 phát hành 19/12/2026 (versionCode 144); bản 1.4.1 (chỉ đổi icon 2 app) phát hành cùng ngày: release v1.4.1 là Latest (VipassanaBell-1.4.1.apk và BellRemote-1.4.1.apk, versionCode 145).

=== TÌNH TRẠNG: ĐÃ PHÁT HÀNH 1.4.1, ỦY QUYỀN ĐÃ HẾT ===
Không tự làm gì thêm. Đọc mục "Đang ở đâu" của ban-giao/BAN-GIAO-v1.4.md, báo tôi tình trạng rồi hỏi tôi muốn làm gì; mọi việc (sửa lỗi 1.4, tính năng mới) phải chờ tôi duyệt. Bản mới thì versionCode tiếp tục tăng (bản dựng sau 1.4.1 là 146 trở lên). Icon: ban-giao/mockup-v1.4.1/. Việc đang chờ tôi quyết ghi ở BAN-GIAO-v1.4.md, Lần 14 và Lần 15. Giao diện mới: 2 bộ đề xuất "Rêu và Đá" và "Bình Minh" ở ban-giao/mockup-giao-dien-moi/ (đọc README.md trong đó), chờ tôi chọn; chưa được code. Làm giao diện: đọc mã trước, chỉ trình bày lại đúng chức năng app đang có, KHÔNG thêm tính năng mã chưa có (README.md trong thư mục đó liệt kê 6 chỗ mockup vẽ vượt mã phải bỏ). Làm app chuông trước; Bell Remote chưa làm gì, giữ nguyên cho tới khi tôi bảo. Skill thiết kế giao diện ui-ux-pro-max có sẵn ở .claude/skills/ (dùng khi rà soát hay vẽ mockup).

=== ỦY QUYỀN BẢN 1.4 (19/12/2026, đã dùng xong) ===
Tôi đã duyệt các đề xuất của AI (mục 5b kế hoạch), trừ việc chia bản 1.5: chỉ làm MỘT bản 1.4 ra HAI file APK (app chuông 1.4 và Bell Remote 1.4). Bạn tự duyệt mọi việc (mockup, câu chữ, lời hướng dẫn, đẩy mã, triển khai Worker Cloudflare, dựng bản thử, dựng bản 1.4 chính thức). Nguyên văn trong ban-giao/BAN-GIAO-v1.4.md, mục "Đang ở đâu". Ra xong bản 1.4: gửi tôi link 2 APK, đẩy bàn giao rồi DỪNG; từ đó hỏi tôi trước mọi việc.

Các bước:
1. Đọc ban-giao/BAN-GIAO-v1.4.md, trước hết mục "Đang ở đâu" và mục "Lần" mới nhất. Rồi đọc ban-giao/KE-HOACH-v1.4.md: quy tắc (mục 1), 13 quyết định (mục 3), phương án kỹ thuật (mục 4), các bước nhỏ và 7 nguyên tắc chống trùng, lỗi (mục 5; ô [ ] đầu tiên là việc tiếp theo). Phần chuẩn bị Firebase/Cloudflare ở ban-giao/ban-1.4/BAN-GIAO-CHUAN-BI-v1.4.md.
2. Kiểm tra thực tế trước khi làm: git log nhánh ban-1.4, kết quả "Kiểm thử" mới nhất (gh run list --branch ban-1.4), release mới nhất (gh api repos/KeyMagic24711/app-chuong-vipassana/releases/latest). Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Mỗi tính năng hoặc lỗi thêm test. Test chạy trên GitHub Actions ("Kiểm thử", 3 job: "Dựng, lint, unit test", "Test giao diện trên máy ảo", "Test Worker Cloudflare"), không chạy trên máy: máy của AI không tải được thư viện Android từ Google nên không dựng được Gradle. Test Worker chạy được ở máy bằng: node --test cloudflare/worker/test/
4. Mỗi lần đẩy: chỉ đẩy một nhánh, một lượt; chỉ đẩy khi run Kiểm thử trước đã chạy xong hẳn (đẩy tiếp cùng nhánh thì lượt cũ bị hủy). Lần đẩy chỉ đổi tài liệu trong ban-giao/ (trừ ban-giao/huong-dan/) hoặc README.md thì Kiểm thử không chạy. MỖI lần đẩy đều cập nhật "Đang ở đâu", thêm mục "Lần N" trong BAN-GIAO-v1.4.md, đánh dấu ô tiến độ trong kế hoạch và sửa câu lệnh này nếu cần, để AI khác tiếp quản được bất cứ lúc nào. Ghi đúng kết quả từng run (xanh, đỏ, bị hủy). Lỗi mạng Maven 429 hay máy ảo quá giờ không do mã thì chạy lại job lỗi.
5. Cloudflare: dùng công cụ API Cloudflare (connector) nếu có. Triển khai Worker phải giữ mọi binding cũ (APK_KEY_SHA256, BUCKET, FCM_SERVICE_ACCOUNT, MASTER_KEY_SHA256, PROGRAM_KEY_SHA256) và thêm D1 binding DB (vipassana-bell-remote, uuid ff728a69-e838-4888-a848-fc1d8b6378da); xong đọc lại binding và gọi /v1/ping. Không đổi, không đọc giá trị secret. Không xóa hay đổi đường dẫn cũ của Worker (app 1.3.1 đang dùng).
6. Bản thử: workflow "Dựng APK" với phien_ban=1.4-thuN (N tiếp theo), ban_thu=true, ghi chú tiếng Việt. Kiểm cả 2 APK (versionCode tăng, cùng chứng chỉ ký với 1.3.1, SHA-256 khớp latest.json của kênh apk/test/ và apk/remote/test/) rồi gửi tôi link và các bước thử trên máy thật.
7. Bản chính thức (Bước 9): phien_ban=1.4, ban_thu=false, khi đã xong kế hoạch và Kiểm thử xanh. Kiểm như bản thử, kiểm release v1.4 là Latest và có đủ 2 file. Ghi tài liệu, gửi tôi link rồi DỪNG.

Mẹo kỹ thuật đã gặp (chi tiết trong các mục "Lần" của BAN-GIAO-v1.3.1.md và v1.4):
- Test Robolectric: hiệu ứng màn hình chạy trên luồng chính (UiMain = Dispatchers.Main.immediate, MainEffect thay LaunchedEffect). Chờ điều kiện không đọc màn hình thì dùng rule.waitMain { } (test/ChoLuongChinh.kt), không dùng rule.waitUntil.
- Nút trong bottom sheet hoặc ở cuối màn: bấm bằng performSemanticsAction(SemanticsActions.OnClick).
- Mã PendingIntent đã dùng: 100 chuông, 101 hiện chuông, 102 mở trạng thái, 103 Bật lại chuông, 104 cảnh báo hằng ngày, 110 dọn dẹp, 111 hết tạm tắt, 201/202 RingService, 300+ mở app từ dọn dẹp. Mã mới không được trùng.
- Worker: mã không được có dấu ` hay chuỗi ${ (có test giữ) vì triển khai bằng cách dán mã vào String.raw trong lệnh gọi API Cloudflare; luôn kiểm SHA-256 của mã tải lên khớp file trong kho trước khi tải (cách làm ở BAN-GIAO-v1.4.md, Lần 3). Máy AI không gọi thẳng được api.nguyenanhviet.ap.vn; kiểm Worker thật qua job "Test Worker Cloudflare".
- gh: chỉ dùng REST (gh api ...). GraphQL bị chặn: không dùng gh release download/list; tải file release bằng gh api -H "Accept: application/octet-stream" <url asset>. Danh sách secret của Actions không đọc được qua proxy.

Quy tắc chung:
- Trả lời tôi bằng tiếng Việt, ngắn gọn, gọi tôi là "bạn". Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt. Tôi hỏi thì trả lời câu hỏi trước rồi mới làm.
- Báo tiến độ ngắn mỗi khi xong một việc hoặc có kết quả Kiểm thử. Cần tôi làm gì thì báo ngay.
- Giao diện đúng mockup (ban-giao/mockup-v1.4/); màn mới hoặc đổi bố cục phải vẽ mockup trước (1.4: tự duyệt theo ủy quyền).
- Quản trị của app chuông không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho; 2 app ký cùng khóa. Không bao giờ hỏi khóa, mật khẩu, token hay mã chủ qua chat, không in giá trị khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Test của tính năng bị bỏ theo quyết định thì thay bằng test mới và ghi rõ lý do trong mục "Lần N".
- Lời hướng dẫn trong ban-giao/huong-dan/ dùng nguyên văn trong app; app và file phải khớp nhau (GuideTest, GuideEnTest, HomeModeTest so sánh).
- Không ghi thông tin cá nhân của tôi vào kho mã; trong tài liệu gọi tôi là "chủ dự án". Không ghi tên mô hình AI vào commit.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore, khóa, mật khẩu, file cấu hình Firebase (google-services.json), khóa tài khoản dịch vụ, mã chủ hay mã băm của mã chủ. Không xóa release.
```
