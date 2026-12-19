# Câu lệnh tiếp quản bản 1.3.1 và bản 1.4

Khi AI đang làm hết lượt giữa chừng, chủ dự án chép nguyên khối dưới đây gửi cho AI khác. Viết lại ngày 19/12/2026 (Lần 3b, nhánh `ban-1.3.1`). Câu lệnh của bản 1.3 và các bản trước xem lịch sử git của file này.

```
Tiếp quản app Android "Vipassana Bell" (Kotlin + Jetpack Compose, package vn.chuongthien.app).
Repo: github.com/KeyMagic24711/app-chuong-vipassana (kho công khai)
Nhánh làm việc bây giờ: ban-1.3.1 (tách từ tag v1.3). Kế hoạch bản 1.4 nằm ở nhánh ban-1.4.

=== BẢN 1.3.1: ĐÃ PHÁT HÀNH 19/12/2026, HẾT ỦY QUYỀN ===
Bản 1.3.1 đã phát hành (release v1.3.1 là Latest, versionCode 141; ghi ở ban-giao/BAN-GIAO-v1.3.1.md, mục "Lần 10"). Ủy quyền dưới đây đã hết: từ nay hỏi tôi trước mọi việc. Phần dưới giữ để đối chiếu.

Tôi đã ủy quyền ngày 19/12/2026 (nguyên văn trong ban-giao/BAN-GIAO-v1.3.1.md, mục "Đang ở đâu"): bạn tự duyệt mọi việc (mockup, câu chữ, lời hướng dẫn, đẩy mã, dựng bản thử, dựng bản 1.3.1 chính thức) để làm xong 25 mục và ra bản 1.3.1. Ra xong bản 1.3.1, gửi tôi link APK, đẩy bàn giao thì DỪNG: hết quyền, từ đó hỏi tôi trước mọi việc, kể cả bản 1.4.

Các bước:
1. Đọc ban-giao/BAN-GIAO-v1.3.1.md, trước hết mục "Đang ở đâu" (việc tiếp theo), mục "Lần" mới nhất và mục "Phương án Bước 4 (chưa viết mã)" ở cuối file. Rồi đọc ban-giao/KE-HOACH-v1.3.1.md (quy tắc, 25 mục đã chốt, thứ tự các bước có ô tiến độ; ô [ ] đầu tiên là việc tiếp theo) và ban-giao/ra-soat-v1.3-claude.md (bản rà soát gốc, mỗi mục có dòng quyết định).
2. Kiểm tra thực tế trước khi làm: git log nhánh ban-1.3.1, kết quả workflow "Kiểm thử" mới nhất (gh run list --branch ban-1.3.1), release mới nhất (Latest đang là v1.3). Ghi chép khác với mã hoặc CI thì tin mã và CI, rồi sửa ghi chép.
3. Lúc bàn giao (19/12/2026): đã xong Bước 1, 2, 3 (Lần 1–3); Lần 3b sửa test máy ảo bấm Lưu. Việc tiếp theo: Kiểm thử của lần đẩy mới nhất xanh thì chạy lại thêm 2 lần bằng tay, lần lượt (gh workflow run kiem-thu.yml --ref ban-1.3.1), để chắc hết chập chờn, đánh dấu Bước 0; rồi làm Bước 4 theo phương án đã ghi (Room v7 → v8, bảng vị trí phát, giữ 30 bản tự sao lưu, sao lưu qua WorkManager), tiếp Bước 5 → 10.
4. Mỗi tính năng hoặc lỗi thêm test. Test chạy trên GitHub Actions ("Kiểm thử", 3 job: "Dựng, lint, unit test", "Test giao diện trên máy ảo", "Test Worker Cloudflare"), không chạy trên máy: máy của AI không tải được thư viện Android từ Google nên không dựng được Gradle.
5. Mỗi lần đẩy: chỉ đẩy một nhánh, một lượt; chỉ đẩy khi run Kiểm thử trước đã chạy xong hẳn (đẩy tiếp cùng nhánh thì lượt cũ bị hủy). Lần đẩy chỉ đổi tài liệu trong ban-giao/ (trừ ban-giao/huong-dan/) hoặc README.md thì Kiểm thử không chạy (đã cài trong workflow). Gom sửa vào một lần đẩy; cập nhật "Đang ở đâu", đánh dấu ô tiến độ trong kế hoạch và thêm mục "Lần N" trong BAN-GIAO-v1.3.1.md, đẩy kèm mã. Ghi đúng kết quả từng run (xanh, đỏ, bị hủy). Lỗi mạng Maven 429 hay máy ảo quá giờ không do mã thì chạy lại job lỗi.
6. Bản thử (sau Bước 6 và Bước 9): workflow "Dựng APK" với phien_ban=1.3.1-thuN (N tiếp theo), ban_thu=true, ghi chú tiếng Việt. Tải APK về kiểm (versionCode tăng, cùng chứng chỉ ký với bản 1.3, SHA-256 khớp latest.json) rồi gửi tôi link.
7. Bản chính thức (Bước 10): phien_ban=1.3.1, ban_thu=false, khi đã làm xong kế hoạch và Kiểm thử xanh. Kiểm như bản thử, kiểm release v1.3.1 là Latest. Ghi tài liệu, gửi tôi link APK rồi dừng chờ tôi duyệt.

Mẹo kỹ thuật đã gặp (chi tiết trong các mục "Lần"):
- Test Robolectric: hiệu ứng màn hình chạy trên luồng chính (UiMain = Dispatchers.Main.immediate, MainEffect thay LaunchedEffect). Chờ điều kiện không đọc màn hình (biến, dữ liệu) thì dùng rule.waitMain { } (test/ChoLuongChinh.kt), không dùng rule.waitUntil.
- Nút nằm trong bottom sheet hoặc ở cuối màn lúc bàn phím đang đóng: bấm bằng performSemanticsAction(SemanticsActions.OnClick) cho chắc.
- Mã PendingIntent đã dùng: 100 chuông, 101 hiện chuông, 102 mở trạng thái, 103 Bật lại chuông, 104 cảnh báo hằng ngày, 110 dọn dẹp, 111 hết tạm tắt, 201/202 RingService, 300+ mở app từ dọn dẹp. Mã mới không được trùng.
- gh: dùng REST (gh api repos/KeyMagic24711/app-chuong-vipassana/actions/runs/<id>/jobs, .../actions/jobs/<id>/logs); lệnh liệt kê release kiểu GraphQL hay lỗi, dùng gh api .../releases/latest.

=== BẢN 1.4: CHỈ CÓ KẾ HOẠCH, CHƯA ĐƯỢC VIẾT MÃ ===
Bản 1.4: điều khiển máy chuông từ xa qua Firebase Cloud Messaging và app điều khiển riêng tên "Bell Remote" (cùng kho mã này, mã gói riêng, ký cùng khóa). Có một máy chủ duy nhất kích hoạt ẩn (chạm 10 lần dòng Phiên bản trong Bell Remote, nhập mã chủ), máy chủ tự điều khiển mọi máy; máy điều khiển phụ ghép từng máy bằng mã 8 ký tự hoặc QR; toàn quyền như cầm máy; Lịch sử ghi "Đã đổi từ xa". 12 quyết định, phương án kỹ thuật (Worker Cloudflare + D1, FCM chỉ để đánh thức) và thứ tự 9 bước ghi ở nhánh ban-1.4: ban-giao/KE-HOACH-v1.4.md và ban-giao/BAN-GIAO-v1.4.md (có nguyên văn trao đổi).
- CHỈ bắt đầu khi bản 1.3.1 đã phát hành VÀ tôi ra lệnh "tiến hành" cho 1.4. Ủy quyền của 1.3.1 không áp dụng cho 1.4: bản 1.4 phải hỏi tôi trước mỗi lần đẩy, mockup và câu chữ phải để tôi duyệt.
- Khi bắt đầu: gộp nhánh ban-1.3.1 cuối cùng vào ban-1.4, rồi làm theo ô [ ] đầu tiên trong KE-HOACH-v1.4.md, ghi tiến độ vào BAN-GIAO-v1.4.md và sửa câu lệnh này cho 1.4.
- Không commit file cấu hình Firebase (google-services.json), khóa tài khoản dịch vụ, mã chủ hay mã băm của mã chủ. Tạo dự án Firebase, tài nguyên Cloudflare (D1, secret) và triển khai Worker chỉ khi tôi đồng ý; tôi tự nhập các khóa vào secret, không bao giờ hỏi khóa qua chat.
- Bản thử là 1.4-thuN; bản 1.4 chính thức chỉ dựng khi tôi đồng ý.

Quy tắc chung:
- Trả lời tôi bằng tiếng Việt, ngắn gọn, gọi tôi là "bạn". Tôi không phải lập trình viên: tôi đặt yêu cầu và duyệt. Tôi hỏi thì trả lời câu hỏi trước rồi mới làm.
- Báo tiến độ ngắn mỗi khi xong một việc hoặc có kết quả Kiểm thử.
- Giao diện đúng mockup đã duyệt; màn mới hoặc đổi bố cục phải vẽ mockup trước (1.3.1: tự duyệt theo ủy quyền; 1.4: chờ tôi duyệt).
- Quản trị không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho. Không bao giờ hỏi khóa, mật khẩu hay token qua chat, không in giá trị khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Test của tính năng bị bỏ theo quyết định thì thay bằng test mới và ghi rõ lý do trong mục "Lần N".
- Lời hướng dẫn trong ban-giao/huong-dan/ dùng nguyên văn trong app; app và file phải khớp nhau (GuideTest, GuideEnTest, HomeModeTest so sánh). Bản 1.3.1 được sửa theo ủy quyền (Bước 9); bản 1.4 sửa lời phải hỏi tôi.
- Không ghi thông tin cá nhân của tôi vào kho mã; trong tài liệu gọi tôi là "chủ dự án". Không ghi tên mô hình AI vào commit.

Cấm: không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không commit APK, keystore, khóa hay mật khẩu. Không xóa release.
```
