# Câu lệnh tiếp quản bản 1.6b

Khi AI đang làm hết lượt giữa chừng, chủ dự án chép nguyên khối dưới đây gửi cho AI khác. Viết lại ngày 25/12/2026 (Lần 74, nhánh `ban-1.4`). Câu lệnh của các bản trước xem lịch sử git của file này.

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, mã gói vn.chuongthien.app) và "Bell Remote" (vn.vipassanabell.remote) để làm bản 1.6b.
Repo: github.com/KeyMagic24711/app-chuong-vipassana
Nhánh làm việc: ban-1.4. Đang phát hành: 1.6a (release v1.6a, versionCode 147). Bản sau từ 148 trở lên.

=== TÌNH TRẠNG: ĐÃ VIẾT XONG MÃ BƯỚC 1 (COMMIT faff623), CHỜ XÁC NHẬN CI XANH 5/5 ===
Bản 1.6a đã ra ngày 25/12/2026 (versionCode 147). Bản 1.6b có kế hoạch (KE-HOACH-v1.6b.md) và Mẫu 16 đến 44; mục 9 của kế hoạch ghi bản cuối của từng màn, mục 5 ghi thứ tự làm.
Việc được giao lần này: CHỈ hoàn tất Bước 1 ở mục 5, "Nền dữ liệu và mẫu có sẵn", gồm các mục A, B, C, D, I, AN, K. Bước 2 đến 7 chưa được làm. Mẫu 43, 44 chưa duyệt. Xong Bước 1 (5/5 việc Kiểm thử xanh + cập nhật sổ bàn giao) thì DỪNG, báo tôi, chờ tôi bảo mới sang Bước 2 (hỏi tôi muốn làm Bước 2 riêng hay gom Bước 2+3). Không dựng bản phát hành, không đổi versionCode, không triển khai Worker, không sửa dữ liệu trên Cloudflare.

Tình trạng mã và CI ngay lúc bàn giao (chi tiết ở Lần 74 của BAN-GIAO-v1.4.md):
- Mã Bước 1 đã đẩy đủ trên nhánh ban-1.4 (các commit 8731de5, 7fdbdad, dc01f81, faff623): 8 mẫu / 418 chuông, Room 9→10, Backup schema 10, Names.kt ("Ngày về" → "Last day", "Nhạc thiền chung" → "Group sitting audio"), DayOps/DayGroupSheets, ProgramsScreen/CreateProgramScreen, Library.missingUsed, Ban16bBuoc1Test + Ban16bBuoc1UiTest và các test cũ đã cập nhật.
- Lượt Kiểm thử gần nhất (run 51775858814 trên commit faff623) bị lỗi mạng tạm thời HTTP 429 (Too Many Requests từ Maven Central khi tải org.robolectric:nativeruntime-dist-compat:1.0.16) ở job "Dựng, lint, unit test" — không phải lỗi mã.
- Việc cần làm ngay:
  a. Kiểm tra run 51775858814 trên GitHub Actions; chạy lại job lỗi (POST .../actions/runs/51775858814/rerun-failed-jobs) hoặc chạy lại Kiểm thử cho tới khi cả 5/5 việc xanh. Nếu phát sinh lỗi test thật thì gom sửa một lượt, chỉ biên dịch tại chỗ cho hết lỗi dịch, đẩy 1 lần lên ban-1.4.
  b. Khi cả 5/5 việc xanh: đánh [x] cho Bước 1 (A, B, C, D, I, AN, K và dòng Bước 1 mục 5) trong KE-HOACH-v1.6b.md, cập nhật BAN-GIAO-v1.4.md và LENH-TIEP-TUC.md, đẩy lên ban-1.4 rồi DỪNG báo tôi.
  c. Ghi nhớ yêu cầu tôi đã chốt cho Bước 3, Mục E (đã ghi vào KE-HOACH-v1.6b.md, chưa làm giao diện ở Bước 1): riêng Ngày 1 khóa 10 ngày ở màn Hôm nay có nút chọn đổi thiền chung buổi chiều thành 14:00, mặc định 14:30.
  d. Bài Mở đầu thiền chung (mục F) thuộc Bước 6, chưa làm. Thiếu bài đó thì giờ các chuông vẫn phải đúng.

Các bước:
1. Đọc theo thứ tự: ban-giao/BAN-GIAO-v1.4.md (mục "Đang ở đâu" và "Lần" mới nhất), ban-giao/KE-HOACH-v1.6b.md, ban-giao/ban-1.6b/mockup/README.md, ban-giao/KE-HOACH-v1.6.md, ban-giao/ban-1.6/THAY-DOI-GIAO-DIEN.md, ban-giao/ban-1.6/mockup/README.md, ban-giao/ban-1.6/icon/README.md. Ngoài các mục của bước 1, ô [ ] thì không được làm khi tôi chưa bảo viết mã. Đọc mã liên quan trước khi sửa.
2. Kiểm thực tế: git log nhánh ban-1.4, lượt Kiểm thử mới nhất, release mới nhất. Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Cách test, làm sao cho ít tốn token: viết xong cả bước mới kiểm; tại chỗ chỉ dựng thử cho hết lỗi dịch, không chạy bộ test; đẩy lên GitHub một lần cho mỗi bước để Kiểm thử chạy toàn bộ; chỉ đọc dòng báo lỗi. Dựng tại chỗ cần JDK 17, Android SDK 35, Gradle 8.11.1: ./gradlew assembleChuongDebug assembleRemoteDebug (Windows không có sẵn gradlew.bat: dùng Android Studio hoặc Gradle đã cài). Không dựng được tại chỗ thì đẩy lên cho GitHub dựng.
   Kiểm thử trên GitHub phải xanh cả 5 việc (kể cả các việc nâng cấp từ bản cũ) rồi mới dựng bản. Lượt đỏ thì gom hết lỗi, sửa một lần rồi chạy lại. Máy AI cần mở mạng tới dl.google.com mới dựng được app. Test Worker chạy tại chỗ: node --test cloudflare/worker/test/
4. Mỗi lúc chỉ một AI làm trên nhánh ban-1.4: git fetch trước khi bắt đầu và ngay trước khi đẩy, nhánh trên GitHub có commit lạ thì dừng lại hỏi tôi. Không force-push. Mỗi lần đẩy: chỉ nhánh ban-1.4, một lượt, sau khi lượt Kiểm thử trước đã xong hẳn. Đẩy giữa chừng thì ghi [skip ci] trong commit cuối. Đẩy chỉ có tài liệu trong ban-giao/ (trừ huong-dan/) thì Kiểm thử tự không chạy. Mỗi lần đẩy đều cập nhật "Đang ở đâu", thêm mục "Lần N", đánh dấu ô trong kế hoạch và sửa câu lệnh này nếu cần.
5. Cloudflare: dùng công cụ API Cloudflare (connector) nếu có. Triển khai Worker phải giữ mọi binding cũ (APK_KEY_SHA256, BUCKET, FCM_SERVICE_ACCOUNT, MASTER_KEY_SHA256, PROGRAM_KEY_SHA256) D1 binding DB (vipassana-bell-remote, uuid ff728a69-e838-4888-a848-fc1d8b6378da) và R2 binding KHOA (vipassana-khoa-rieng), cron */15 * * * *; xong đọc lại binding và gọi /v1/ping. Không đổi, không đọc giá trị secret. Không xóa hay đổi đường dẫn cũ của Worker (app 1.3.1 đang dùng).
6. Không làm bản thử, ra thẳng bản chính thức. Kiểm 2 APK: versionCode từ 148, cùng chứng chỉ ký với 1.6a, SHA-256 khớp latest.json.
7. Bản 1.6b: versionCode từ 148, chỉ dựng khi tôi bảo. Bài Mở đầu thiền chung cần secret OPEN_GS_KEY do tôi tự thêm; không tạo khóa mới, không hỏi khóa qua chat, không ghi khóa vào mã, tài liệu hay log, không commit bản tài liệu có khóa. Chưa sửa list.json trên cloud.
8. Giữ kín: Hướng dẫn thiền và app chủ (kế hoạch, mục 4 và 5) không được nhắc ở README của kho, Hướng dẫn trong app, ghi chú phát hành hay màn thường. Không đưa file nhạc của phần này lên GitHub. Code xong tôi sẽ chuyển kho sang riêng tư.

Mẹo kỹ thuật đã gặp (chi tiết trong các mục "Lần" của BAN-GIAO-v1.3.1.md và v1.4):
- Test Robolectric: hiệu ứng màn hình chạy trên luồng chính (UiMain = Dispatchers.Main.immediate, MainEffect thay LaunchedEffect). Chờ điều kiện không đọc màn hình thì dùng rule.waitMain { } (test/ChoLuongChinh.kt), không dùng rule.waitUntil.
- Nút trong bottom sheet hoặc ở cuối màn: bấm bằng performSemanticsAction(SemanticsActions.OnClick).
- Mã PendingIntent đã dùng: 100 chuông, 101 hiện chuông, 102 mở trạng thái, 103 Bật lại chuông, 104 cảnh báo hằng ngày, 105 sắp kêu, 120 đến 122 gói khoa/, 110 dọn dẹp, 111 hết tạm tắt, 201/202 RingService, 300+ mở app từ dọn dẹp. Mã mới không được trùng.
- Worker: mã không được có dấu ` hay chuỗi ${ (có test giữ) vì triển khai bằng cách dán mã vào String.raw trong lệnh gọi API Cloudflare; luôn kiểm SHA-256 của mã tải lên khớp file trong kho trước khi tải (cách làm ở BAN-GIAO-v1.4.md, Lần 3). Máy AI không gọi thẳng được api.nguyenanhviet.ap.vn; kiểm Worker thật qua job "Test Worker Cloudflare".
- gh: chỉ dùng REST (gh api ...). GraphQL bị chặn: không dùng gh release download/list; tải file release bằng gh api -H "Accept: application/octet-stream" <url asset>. Danh sách secret của Actions không đọc được qua proxy.

Quy tắc chung:
- Trả lời tôi bằng tiếng Việt, ngắn gọn, gọi tôi là "bạn". Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt. Tôi hỏi thì trả lời câu hỏi trước rồi mới làm.
- Báo tiến độ ngắn mỗi khi xong một việc hoặc có kết quả Kiểm thử. Cần tôi làm gì thì báo ngay.
- Giao diện đúng mẫu ở ban-giao/ban-1.6/mockup/ và, phần đã duyệt, ban-giao/ban-1.6b/mockup/. Màn mới hoặc đổi bố cục phải vẽ mẫu cho tôi duyệt trước; mẫu đánh số, không ghi đè mẫu cũ. Tính năng mới thì đề xuất riêng.
- Quản trị của app chuông không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho; 2 app ký cùng khóa. Không bao giờ hỏi khóa, mật khẩu, token hay mã chủ qua chat, không in giá trị khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Test của tính năng bị bỏ theo quyết định thì thay bằng test mới và ghi rõ lý do trong mục "Lần N".
- Lời hướng dẫn trong ban-giao/huong-dan/ dùng nguyên văn trong app; app và file phải khớp nhau (GuideTest, GuideEnTest, HomeModeTest so sánh).
- Không ghi thông tin cá nhân của tôi vào kho mã; trong tài liệu gọi tôi là "chủ dự án". Không ghi tên mô hình AI vào commit.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore, khóa, mật khẩu, file cấu hình Firebase (google-services.json), khóa tài khoản dịch vụ, mã chủ hay mã băm của mã chủ. Không xóa release.
```
