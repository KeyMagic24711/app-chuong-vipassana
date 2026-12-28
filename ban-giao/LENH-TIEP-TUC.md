# Câu lệnh tiếp quản (web quản trị Studio, nhánh chính main, đang phát hành 1.6d)

Chủ dự án chép nguyên khối dưới đây gửi cho AI khác. Viết lại ngày 28/12/2026 (Lần 193, nhánh `main`). Câu lệnh cũ xem lịch sử git của file này.

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, mã gói vn.chuongthien.app) và "Bell Remote" (vn.vipassanabell.remote).
Repo: github.com/KeyMagic24711/app-chuong-vipassana
Nhánh làm việc duy nhất: main (đã gộp cả app, web quản trị cloudflare/worker/ và trang giới thiệu cloudflare/web/). Đang phát hành chính thức: 1.6d (release v1.6d, versionCode 150). Các bản 1.7/1.7.1 đã thu hồi khỏi phát hành chính thức do Google Play Protect đánh cờ bản APK mới dựng ngoài CH Play. Bản chính thức tiếp theo từ 155 trở lên.

=== NỀN MÃ, ĐỌC TRƯỚC TIÊN ===
- Mọi bản sau làm từ mã 1.6d (tag v1.6d). Mã app trên main hiện giống hệt 1.6d.
- KHÔNG lấy, không mở, không tham khảo mã 1.7, 1.7.1, 1.7.2-thu1, 1.7.2-thu2, kể cả trong lịch sử git. Tôi đã bỏ các bản đó. Tính năng nào của 1.7 mà tôi yêu cầu lại thì viết mới từ 1.6d.
- Mẫu 114, 115, 116 đã bỏ, không tham khảo.
- Web quản trị đang chạy là bản tôi không ưng, chỉ để chạy tạm. Web mới lấy nền từ commit 016454c (web đợt 1), không lấy web.js và web_app.js hiện có trên main.
- Tài liệu nào trong kho nói khác các dòng trên thì theo các dòng trên.

=== TÌNH TRẠNG (28/12/2026) ===
- App: Đang giữ nguyên phát hành chính thức 1.6d (mã app trên nhánh main đang ở đúng mã 1.6d; R2 latest.json và GitHub Latest đều đã đưa về 1.6d). Web quản trị Đợt 2 (Mẫu 114) đang chạy ở https://admin.nguyenanhviet.ap.vn; trang giới thiệu bell.nguyenanhviet.ap.vn ở cloudflare/web/.
- VIỆC TIẾP THEO: Chủ dự án muốn thiết kế lại Web quản trị theo hướng Studio rộng toàn màn hình, tối ưu chuột & bàn phím, có Nháp/Phát hành/Thu hồi lịch mẫu, Kho âm thanh kiểu Studio, Tất cả thiết bị (phiên bản, liên hệ cuối, trạng thái Hướng dẫn thiền + Inspector sâu), Ghép chuông nhiều phần không giới hạn, và Soạn khóa Hướng dẫn thiền.
- Đọc ban-giao/WEB-QUAN-TRI.md và xem Mẫu 117: ban-giao/ban-1.6b/mockup/mau-117.html (đang chờ tôi duyệt). Mẫu mới đánh số từ 118, không ghi đè mẫu cũ. TÔI DUYỆT MẪU RỒI MỚI CODE.
- Play Protect: bản dựng lại từ đúng mã 1.6d vẫn bị báo đỏ (Lần 192), nên chưa chắc lỗi do mã 1.7. Tìm hướng xử lý và hỏi tôi trước khi ra bản mới.
- Không có quyền nào đang mở: chưa được sửa mã, triển khai hay đổi Cloudflare tới khi tôi duyệt.
- Để sau: D12, Mẫu 96, 98, 99. Đã bỏ hẳn, đừng đề xuất lại: C3, C18, E3, E8, E9, E12, E13.
- Secret OPEN_GS_KEY tôi đã thêm trên GitHub. Lúc dựng báo thiếu thì nhắc tôi, không hỏi giá trị.

Tự tư duy: bạn không phải làm theo mẫu và ghi chép cũ 100%. Thấy cách nào tốt hơn (bố cục, kiến trúc kho, cách làm) thì đề xuất, nói rõ khác gì và vì sao, tôi duyệt rồi làm. Mẫu 117 là điểm tham khảo mới nhất cho web. Các quy tắc an toàn (khóa, mật khẩu, dữ liệu, nhánh, duyệt trước khi code) vẫn giữ nguyên.

Các bước:
1. Đọc: ban-giao/WEB-QUAN-TRI.md, ban-giao/BAN-GIAO-v1.4.md (mục "Đang ở đâu" và Lần 187, 192, 193), ban-giao/KE-HOACH-BAN-SAU.md (D11). Việc về app Android thì đọc thêm ban-giao/KE-HOACH-v1.6c.md, KE-HOACH-v1.6b.md, KE-HOACH-v1.6.md và mockup trong ban-giao/ban-1.6*/. Đọc mã liên quan trước khi sửa.
2. Kiểm thực tế: git log nhánh main, lượt Kiểm thử mới nhất, release mới nhất. Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Cách test, làm sao cho ít tốn token: viết xong cả bước mới kiểm; chạy bộ test chính một lượt tại chỗ (./gradlew testChuongDebugUnitTest testRemoteDebugUnitTest), gom lỗi sửa một lần; xanh rồi mới đẩy, một lần cho mỗi bước, không cần ngồi chờ GitHub; máy Linux đặt LC_ALL=C.UTF-8 trước khi chạy, không thì test có tên file tiếng Việt trượt; chỉ đọc dòng báo lỗi. Dựng tại chỗ cần JDK 17, Android SDK 35, Gradle 8.11.1: ./gradlew assembleChuongDebug assembleRemoteDebug (Windows không có sẵn gradlew.bat: dùng Android Studio hoặc Gradle đã cài). Không dựng được tại chỗ thì đẩy lên cho GitHub dựng.
   Kiểm thử trên GitHub phải xanh cả 6 việc (kể cả các việc nâng cấp từ bản cũ) rồi mới dựng bản. Lượt đỏ thì gom hết lỗi, sửa một lần rồi chạy lại. Máy AI cần mở mạng tới dl.google.com mới dựng được app. Test Worker chạy tại chỗ: node --test cloudflare/worker/test/
4. Mỗi lúc chỉ một AI làm trên nhánh main: git fetch trước khi bắt đầu và ngay trước khi đẩy, nhánh trên GitHub có commit lạ thì dừng lại hỏi tôi. Không force-push. Mỗi lần đẩy: chỉ nhánh main, một lượt. Đẩy giữa chừng thì ghi [skip ci] trong commit cuối. Đẩy chỉ có tài liệu trong ban-giao/ (trừ huong-dan/) thì Kiểm thử tự không chạy. Mỗi lần đẩy đều cập nhật "Đang ở đâu", thêm mục "Lần N", đánh dấu ô trong kế hoạch và sửa câu lệnh này nếu cần.
5. Cloudflare: dùng công cụ API Cloudflare (connector) nếu có. Triển khai Worker phải giữ mọi binding cũ (APK_KEY_SHA256, BUCKET, CF_ACCOUNT_ID, EMAIL, FCM_SERVICE_ACCOUNT, MASTER_KEY_SHA256, PROGRAM_KEY_SHA256) D1 binding DB (vipassana-bell-remote, uuid ff728a69-e838-4888-a848-fc1d8b6378da) và R2 binding KHOA (vipassana-khoa-rieng), cron */15 * * * *; xong đọc lại binding và gọi /v1/ping. Không đổi, không đọc giá trị secret. Không xóa hay đổi đường dẫn cũ của Worker (app 1.3.1 đang dùng).
6. Không làm bản thử, ra thẳng bản chính thức. Kiểm 2 APK: versionCode từ 155, cùng chứng chỉ ký với 1.6d, SHA-256 khớp latest.json.
7. Bài Mở đầu thiền chung cần secret OPEN_GS_KEY do tôi tự thêm; không tạo khóa mới, không hỏi khóa qua chat, không ghi khóa vào mã, tài liệu hay log, không commit bản tài liệu có khóa. Chưa sửa list.json trên cloud.
8. Giữ kín: Hướng dẫn thiền và app chủ (kế hoạch, mục 4 và 5) không được nhắc ở README của kho, Hướng dẫn trong app, ghi chú phát hành hay màn thường. Không đưa file nhạc của phần này lên GitHub. Code xong tôi sẽ chuyển kho sang riêng tư.

Mẹo kỹ thuật đã gặp (chi tiết trong các mục "Lần" của BAN-GIAO-v1.3.1.md và v1.4):
- Test Robolectric: hiệu ứng màn hình chạy trên luồng chính (UiMain = Dispatchers.Main.immediate, MainEffect thay LaunchedEffect). Chờ điều kiện không đọc màn hình thì dùng rule.waitMain { } (test/ChoLuongChinh.kt), không dùng rule.waitUntil.
- Nút trong bottom sheet hoặc ở cuối màn: bấm bằng performSemanticsAction(SemanticsActions.OnClick).
- Mã PendingIntent đã dùng: 100 chuông, 101 hiện chuông, 102 mở trạng thái, 103 Bật lại chuông, 104 cảnh báo hằng ngày, 105 sắp kêu, 120 đến 122 gói khoa/, 110 dọn dẹp, 111 hết tạm tắt, 201/202 RingService, 300+ mở app từ dọn dẹp. Mã mới không được trùng.
- Worker: mã không được có dấu ` hay chuỗi ${ (có test giữ) vì triển khai bằng cách dán mã vào String.raw trong lệnh gọi API Cloudflare; luôn kiểm SHA-256 của mã tải lên khớp file trong kho trước khi tải (cách làm ở ban-giao/WEB-QUAN-TRI.md, mục Triển khai). Máy AI không gọi thẳng được api.nguyenanhviet.ap.vn; kiểm Worker thật qua job "Test Worker Cloudflare".
- gh: chỉ dùng REST (gh api ...). GraphQL bị chặn: không dùng gh release download/list; tải file release bằng gh api -H "Accept: application/octet-stream" <url asset>. Danh sách secret của Actions không đọc được qua proxy.

Quy tắc chung:
- Trả lời tôi bằng tiếng Việt, ngắn gọn, gọi tôi là "bạn". Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt. Tôi hỏi thì trả lời câu hỏi trước rồi mới làm.
- Báo tiến độ ngắn mỗi khi xong một việc hoặc có kết quả Kiểm thử. Cần tôi làm gì thì báo ngay.
- Web quản trị: tham khảo Mẫu 117, được đề xuất hướng khác. App: giao diện đúng mẫu ở ban-giao/ban-1.6/mockup/ và, phần đã duyệt, ban-giao/ban-1.6b/mockup/. Màn mới hoặc đổi bố cục phải vẽ mẫu cho tôi duyệt trước; mẫu đánh số, không ghi đè mẫu cũ. Tính năng mới thì đề xuất riêng.
- Quản trị của app chuông không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho; 2 app ký cùng khóa. Không bao giờ hỏi khóa, mật khẩu, token hay mã chủ qua chat, không in giá trị khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Test của tính năng bị bỏ theo quyết định thì thay bằng test mới và ghi rõ lý do trong mục "Lần N".
- Lời hướng dẫn trong ban-giao/huong-dan/ dùng nguyên văn trong app; app và file phải khớp nhau (GuideTest, GuideEnTest, HomeModeTest so sánh).
- Không ghi thông tin cá nhân của tôi vào kho mã; trong tài liệu gọi tôi là "chủ dự án". Không ghi tên mô hình AI vào commit, không thêm dòng Co-Authored-By và không đổi tác giả git (luôn giữ tác giả là KeyMagic24711).

Cấm: không xóa nhánh main và các tag từ v1.1a trở về trước (và 3 tag CI: v1.4.1, v1.5, v1.6a). Không commit APK, keystore, khóa, mật khẩu, file cấu hình Firebase (google-services.json), khóa tài khoản dịch vụ, mã chủ hay mã băm của mã chủ. Không xóa release nếu chưa được chủ dự án duyệt.
```
