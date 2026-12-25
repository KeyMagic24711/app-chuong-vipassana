# Kế hoạch code bản 1.6 (App chuông và Bell Remote)

Lập 24/12/2026, từ bản 1.5 (tag `v1.5`, mã `0c98110`, versionCode 146), nhánh làm việc `ban-1.4`.
**Trạng thái: ĐANG CODE (bản 1.6a, từ 24/12/2026).** Chủ dự án duyệt kế hoạch này rồi mới bắt đầu Bước 1.

- Danh sách từng ý thay đổi giao diện: [`ban-1.6/THAY-DOI-GIAO-DIEN.md`](ban-1.6/THAY-DOI-GIAO-DIEN.md)
- Mẫu giao diện, có ảnh: [`ban-1.6/mockup/README.md`](ban-1.6/mockup/README.md)
- Icon mới của 2 app: [`ban-1.6/icon/README.md`](ban-1.6/icon/README.md)

> **Tạm thời để công khai.** Kế hoạch này có cả phần Hướng dẫn thiền và phần máy chủ, là hai phần phải giữ kín với người dùng. Chủ dự án cho đưa lên kho để AI khác làm tiếp được, và sẽ chuyển kho sang riêng tư khi code xong (Bước 10). Không chép nội dung mục 4, 5 vào README của kho, Hướng dẫn trong app, ghi chú phát hành hay câu chữ của màn thường.

---

## 1. Có gom kiểm thử lại còn 1 đến 3 lượt được không?

**Được. Chọn 3 lượt.** Một lượt "Kiểm thử" trên GitHub mất khoảng 12 phút và chạy hơn 500 bài test, chạy sau từng tính năng thì tốn hơn nhiều.

| Lượt | Khi nào | Kiểm gì | Ra gì |
|---|---|---|---|
| 1 | Xong Bước 1 đến 4 | Toàn bộ App chuông mới | Bản thử 1 |
| 2 | Xong Bước 5 đến 8 | Máy chủ, Bell Remote, Hướng dẫn thiền | Bản thử 2 |
| 3 | Xong Bước 9 | Tất cả, sau khi sửa lỗi từ 2 bản thử | Bản 1.6 |

Vì sao không gom còn 1 lượt: lỗi của 8 bước dồn vào một chỗ, khó biết lỗi do bước nào, và chủ dự án không có bản nào để thử sớm trên máy thật.

Để 3 lượt là đủ thì phải giữ các điều sau:

1. **Viết test cùng lúc với tính năng**, không để dành tới cuối.
2. **Xong mỗi bước phải dựng được app.** Lỗi biên dịch không được để dồn. Máy AI hiện chưa dựng được app Android vì mạng chặn `dl.google.com`. Mở được địa chỉ này thì dựng và chạy unit test ngay tại máy AI; test trên máy ảo vẫn chạy ở GitHub.
3. **Vẫn đẩy mã sau mỗi bước** để không mất việc và AI khác làm tiếp được. Lần đẩy giữa chừng ghi `[skip ci]` trong commit cuối cùng của lần đẩy đó thì GitHub không chạy kiểm thử.
4. **Một lượt đỏ thì gom hết lỗi, sửa một lần, rồi chạy lại.** Lượt chạy lại không tính vào 3 lượt, nên con số thật có thể là 4 hoặc 5.
5. Không tắt, bỏ qua hay xóa test để cho xanh. Test Worker chạy tại chỗ mỗi khi sửa Worker: `node --test cloudflare/worker/test/`.

Nếu chưa mở được `dl.google.com` thì chạy thêm lượt "Dựng APK" để bắt lỗi biên dịch, hoặc chấp nhận nhiều lượt kiểm thử hơn.

---

## 2. Hai app sẽ đổi gì

### 2.1. Chung

- Hai bộ giao diện: **Cổ điển** (xanh navy, mặc định) và **Hiện đại** (Bình Minh). Mỗi bộ có Sáng, Tối, Theo máy. Bộ Chánh Điện của 1.5 bỏ.
- Icon mới cho cả 2 app: nền xanh đen, hình vàng đồng (phương án 1).
- Cài đè từ 1.5, không mất chuông, khóa, lịch, nhạc, máy đã ghép.

### 2.2. App chuông

| Mới | Gộp hoặc đổi | Bỏ |
|---|---|---|
| Dời giờ các chuông còn lại | Menu 3 mục: Hôm nay, Khóa thiền, Cài đặt | Chọn kênh nhạc, kênh báo thức (app tự chọn) |
| Đánh chuông ngay (giữ 1 giây) | Lịch sử chuông nằm trong Hôm nay | Các công tắc của chương trình (app tự biết) |
| Báo chuông lỡ, Đánh bù | Khắc phục sự cố, thử chuông, chạy thử thành **Kiểm tra máy** | |
| Chọn phạm vi khi sửa chuông | Lưu, khôi phục, đổi máy thành **Sao lưu và đổi máy** | |
| Kiểu ngày | 13 thao tác cần mật khẩu thành **Chống bấm nhầm** với PIN 4 số | |
| Màn trực | Kết hợp nhiều phần thành **Phát thêm bài** | |
| 3 bước khi mở lần đầu | | |

Giữ nguyên: bố cục màn chuông đang kêu (chỉ đổi màu), lối vào Quản trị (chạm 10 lần dòng Phiên bản, không hỏi mật khẩu), mũi tên ‹ › và danh sách ngày, Tạm tắt chuông trong ⋮. Chuông cũ có 3 phần trở lên vẫn kêu và sửa được. Nút DỪNG không bao giờ hỏi PIN.

### 2.3. Bell Remote

- Màn chính có hai nút vuông: **Đánh chuông**, **Dừng chuông**, bấm một cái là đi. Dừng khi lệnh chưa tới máy thì hủy lệnh.
- Dòng liên lạc trên cùng, có nút Kiểm tra. Lệnh đánh chuông quá 15 giây thì tự hủy, không kêu trễ.
- Xử lý nhanh: muộn 5 hoặc 10 phút, bỏ qua, dời cả buổi, tạm tắt, âm lượng. Đi ngay, có Hoàn tác.
- **Sửa app chuông**: sửa xong bấm **Gửi sang máy** mới có tác dụng.
- Khóa app bằng mật mã hoặc vân tay.
- Thông báo khi chuông không kêu, máy sắp hết pin. Máy tắt mạng không bị coi là lỗi, trừ khi bật **Máy này luôn có mạng**. Lưu số **Người ở gần máy**.

---

## 3. Thứ tự làm

| Bước | Việc | Kiểm |
|---|---|---|
| 1 | Icon mới, hai bộ giao diện, phông chữ, menu 3 mục | Dựng được |
| 2 | Hôm nay, sửa chuông, dời giờ, chuông lỡ | Dựng được |
| 3 | Khóa thiền, kiểu ngày, phát thêm bài | Dựng được |
| 4 | Cài đặt, PIN, Màn trực, Kiểm tra máy, mở lần đầu | **Lượt 1**, Bản thử 1 |
| 5 | Máy chủ Cloudflare | Test Worker tại chỗ |
| 6 | Bell Remote: màn chính, khóa, thông báo, gửi sửa đổi | Dựng được |
| 7 | Hướng dẫn thiền cho cả 2 app | Dựng được |
| 8 | App chủ: cấp quyền, mã kích hoạt, soạn khóa | **Lượt 2**, Bản thử 2 |
| 9 | Hướng dẫn sử dụng, thử nâng cấp, sửa lỗi | **Lượt 3**, bản 1.6 |
| 10 | Chuyển kho sang riêng tư | Cập nhật trong app vẫn chạy |

### Bước 1. Giao diện chung

- [x] Icon mới cho 2 app (phương án 1): chép ảnh từ `ban-1.6/icon/`, sửa ghi chú trong `ic_launcher.xml`.
- [x] `ui/Theme.kt`: thay `LightPal`, `DarkPal` (Chánh Điện) bằng 4 bảng màu theo mục 7. `ChuongTheme` nhận thêm bộ màu.
- [x] `data/Prefs.kt`: thêm `themeSet` (0 Cổ điển, 1 Hiện đại), mặc định 0, có trong `exportMap`/`importMap`. `data/Backup.kt`: thêm vào `DEVICE_PREFS` để bản sao lưu cloud không đổi màu của máy.
- [x] Phông Plus Jakarta Sans đóng trong `res/font`, kèm file giấy phép OFL. Kiểm đủ dấu tiếng Việt và số thẳng cột (`tnum`).
- [x] `ui/MainActivity.kt`: `Screen` còn `TODAY, COURSES, SETTINGS`; `FloatingBottomBar` 3 mục, thêm nút + tròn bên phải. Đường mở từ thông báo (`CHECK`, `SCHEDULE`) vẫn tới đúng chỗ.
- [x] `ui/Kit.kt`: sửa các mẩu dùng chung theo mẫu, để màn cũ chưa làm lại vẫn dùng được.
- [x] `ui/RingActivity.kt`: chỉ đổi màu.
- [x] Chọn bộ màu ở Cài đặt › Hiển thị, chạm là đổi ngay. Bell Remote cũng có.
- Test: 4 bảng màu đều đạt tương phản chữ từ 4,5:1; đổi bộ màu không đổi dữ liệu; cài đè từ 1.5 ra Cổ điển và giữ Sáng/Tối đã chọn; các test đi bằng thanh menu (`UiFlowTest`, `CourseFlowTest`, `MatKhauPhienTest`) sửa theo menu mới.

### Bước 2. Hôm nay và sửa chuông

- [x] CSDL lên phiên bản 9 (mục 6).
- [x] `ui/TodayScreen.kt`, `ui/BellCard.kt`: hàng gọn, khoảng 10 chuông một màn; chuông kế tiếp tô màu; chuông đã kêu gom thành một dòng, bấm **Hiện**; cuối ngày nối sang ngày mai. Không đếm ngược.
- [x] Bấm ‹ về ngày trước thấy chuông nào đã kêu, chuông nào không và lý do (đọc bảng `history`). Bỏ màn Lịch sử riêng.
- [x] **Dời giờ**: dùng lại `Timeline.shift` (đã giữ khoảng lặng giữa các phần) cho mọi chuông còn lại, ghi bằng `TodayEdit` nên ngày mai về giờ cũ. Tên có giờ ("Ăn trưa 11:00") đổi giờ theo. Chuông nào bị đẩy qua 0 giờ thì báo và không cho dời.
- [x] **Đánh chuông ngay**: giữ 1 giây; chọn 1, 3, 6, 9 tiếng. Ghi vào lịch sử là đánh tay.
- [x] **Chuông lỡ**: lấy từ `history.status = missed` mà `Scheduler` đã ghi. Hiện dòng đỏ, có **Đánh bù** và **Bỏ qua**; xử lý xong thì không nhắc lại.
- [x] **Sửa chuông** thành bảng kéo lên thay cho `EditBellScreen` toàn màn: ±1, ±5 phút, tên, nhạc, xóa, tạo bản sao. Phạm vi: *Chỉ hôm nay*, *Đến hết khóa* (các ngày sau của bản đang chạy), *Cả khóa sau* (thêm lịch gốc).
- [x] Mọi thay đổi có Hoàn tác (`data/Undo.kt`).
- Test: dời giờ qua 0 giờ, dời khi có chuông nhiều phần, 3 phạm vi sửa ghi đúng chỗ, ngày đã qua không đổi, đánh bù rồi thì hết báo.

### Bước 3. Khóa thiền

- [x] Gộp `ScheduleScreen` và `ProgramsScreen` thành **Khóa thiền** với 2 thẻ: Lịch, Mẫu khóa.
- [x] Lịch tháng: chạm ngày trống để xếp khóa, báo trùng ngày. Đổi ngày hiện tại, Dừng khóa ở thẻ khóa đang chạy.
- [x] **Kiểu ngày**: các ngày có chuông giống nhau gom thành một dòng. Sửa một lần đổi mọi ngày cùng kiểu, có nút tách một ngày ra. Nhóm ngày lưu ở `program.dayGroups`; nếu chỉ so chuông thì ngày vừa tách, chưa kịp sửa, sẽ tự nhập lại nhóm cũ.
- [x] Tạo mẫu khóa: chép từ khóa có sẵn hoặc để trống.
- [x] **Phát thêm bài**: một bài hoặc mỗi ngày một bài, bắt đầu lúc hoặc kết thúc lúc. Vẫn lưu bằng `Ext` hiện có, không đổi định dạng.
- [x] Chuông cũ có 3 phần trở lên: vẫn kêu, vẫn sửa được. Cần vẽ mẫu trước (mục 8).
- Test: gom nhóm cho khóa 10, 20, 45 ngày; sửa nhóm; tách ngày; chuông 3 phần của 1.5 phát y như cũ.

### Bước 4. Cài đặt và máy đặt cố định

- [x] Cài đặt: Âm lượng, Chuông kêu ở đâu, Kiểm tra máy trên cùng; dưới là các nhóm mục.
- [x] **Kiểm tra máy**: gộp `alarm/Checks.kt`, thử chuông, chạy thử. App tự kiểm mỗi sáng và chiều trước ngày khóa bắt đầu, thêm vào `alarm/Maint.kt`.
- [x] **Chống bấm nhầm**: một công tắc và PIN 4 số thay cho tập `Act`. Xem lịch và nút DỪNG không hỏi. Mật khẩu cũ có chữ và dài ngắn bất kỳ nên không tự đổi sang PIN được: máy đang bật khóa thì giữ khóa bằng mật khẩu cũ tới khi đặt PIN mới. Lệnh `admin` cũ từ Bell Remote 1.5 vẫn phải nhận.
- [x] **Màn trực**: đồng hồ to, chuông kế tiếp, sáng màn, đặt ngang được, giữ nút để thoát. Gom Ghim màn hình và `HomeMode` vào đây.
- [x] Sao lưu và đổi máy; Nhạc chuông có ô tìm; Hướng dẫn; Cập nhật.
- [x] Mở app lần đầu: 3 bước, xin lần lượt 7 quyền.
- [x] Kênh nhạc hay kênh báo thức do app tự chọn; máy đang chọn tay thì giữ như đang dùng.
- Test: khóa rồi thì sửa phải hỏi PIN còn DỪNG thì không; nâng cấp từ máy đang bật mật khẩu; tự kiểm đúng giờ.
- **Lượt kiểm thử 1, Bản thử 1.**

### Bước 5. Máy chủ Cloudflare

Sửa `cloudflare/worker/src/`. Phần mới viết ở file riêng `khoa.js`, đường dẫn `/v1/khoa/`. **Không đổi đường dẫn cũ, app 1.5 vẫn phải chạy.**

- [x] Hạn lệnh: app 1.6 gửi kèm hạn mong muốn, máy chủ lấy số nhỏ hơn. App 1.5 không gửi thì vẫn 2 phút như cũ.
- [x] Lệnh Dừng tới thì hủy luôn lệnh đánh chuông còn chờ của máy đó, làm trong một giao dịch D1.
- [x] Lệnh mới: `ring`, `shift`, `skip`, `undo`, `pin`, `ping`. App chuông cũ trả `unsupported`, Bell Remote báo "Cần cập nhật app chuông".
- [x] App chuông báo sự kiện (đã kêu, lỡ, pin yếu); máy chủ gõ cửa các Bell Remote đã ghép.
- [x] Việc định kỳ (Cron Trigger): máy bật "Luôn có mạng" mà im quá 60 phút thì báo một lần.
- [x] Các bảng và đường dẫn của Hướng dẫn thiền theo mục 4.4.
- [x] Triển khai: gắn thêm kho R2 riêng `vipassana-khoa-rieng` với tên `KHOA`, giữ mọi binding cũ, rồi đọc lại binding và gọi `/v1/ping`. Mã Worker không có dấu huyền hay chuỗi `${`.
- Test (Node, chạy tại chỗ): hạn 15 giây, dừng hủy lệnh chờ, app 1.5 không đổi, toàn bộ quyền ở mục 4.

### Bước 6. Bell Remote

- [x] Màn chính theo mẫu. Trạng thái lệnh: đang gửi, máy đang kêu, đã dừng, không tới máy.
- [x] **Nhận lệnh trong vài giây.** Hiện `WakeService` nhận tin rồi giao cho WorkManager, Android có thể để chờ lâu hơn 15 giây. Bản 1.6 xử lý ngay trong `onMessageReceived`, WorkManager chỉ để dự phòng. App chuông kiểm lại hạn trước khi kêu, tính bằng số giây còn lại do máy chủ gửi chứ không so đồng hồ hai máy.
- [x] Bốn tình trạng liên lạc: có mạng, tắt mạng, không trả lời, điện thoại này mất mạng. Nút Kiểm tra gửi `ping`.
- [x] Xử lý nhanh đi ngay. Phần Sửa app chuông giữ cách gửi cả gói của 1.5 (`RemoteCore.sendAll`), thêm số chỗ chưa gửi. Máy chuông vừa bị sửa tại chỗ thì báo và tải lại như hiện nay. Giữ Gửi chương trình sang máy khác.
- [x] Khóa app: thêm vân tay vào `RemoteLock.kt` bằng `BiometricPrompt` có sẵn của Android 9 trở lên. Máy Android 8 chỉ có mật mã.
- [x] Manifest `app/src/remote/`: trả lại quyền thông báo. Bell Remote hiện chưa gửi mã nhận tin (FCM) cho máy chủ và `Wake` đang bỏ qua app này; bản 1.6 gửi mã đó và cho `WakeService` hiện thông báo.
- [x] Bỏ hết chữ "máy chủ" ở màn thường: các câu "Không liên lạc được máy chủ" thành "Không có liên lạc. Thử lại sau."; Hướng dẫn của Bell Remote thôi mở mục 6 của `huong-dan-quan-tri.md` (đang có tiêu đề "Máy chủ").
- Test: bấm Dừng khi đang gửi, lệnh quá hạn không kêu, 4 tình trạng liên lạc, sửa rồi chưa gửi, khóa bằng mật mã.

### Bước 7. Hướng dẫn thiền

Theo mục 4. Viết một lần ở `app/src/main/java/vn/chuongthien/app/khoa/`, hai app dùng chung.

- [x] Lối vào ẩn, màn Kích hoạt, mật khẩu vào (App chuông).
- [x] Tải và mã hóa bài, máy phát có thanh kéo, Tự bấm và Tự động.
- [x] Sửa lịch riêng, Đặt về mặc định.
- [x] App chuông: dừng mọi chuông khi khóa đang chạy.
- Test: danh sách ở mục 4.6.

### Bước 8. App chủ

Theo mục 5.

- [x] Cài đặt quyền, Cho thêm app, mã kích hoạt, mật khẩu vào, thu hồi.
- [x] Soạn khóa, tải file nhạc lên, tự xếp lịch theo tên file, gửi lịch.
- [x] Danh sách máy khác để ẩn; không hiện máy ảo của kiểm thử.
- **Lượt kiểm thử 2, Bản thử 2.**

### Bước 9. Hoàn thiện

- [x] Viết lại Hướng dẫn trong app và `ban-giao/huong-dan/` (Việt, Anh). Không nhắc Hướng dẫn thiền, app chủ.
- [x] Dịch tiếng Anh cho câu chữ mới, chụp lại ảnh trong `docs/anh/`.
- [ ] Thử nâng cấp thật: 1.4.1 lên 1.6 và 1.5 lên 1.6, giữ đủ dữ liệu.
- [x] Sửa lỗi chủ dự án báo từ 2 bản thử. (Không làm bản thử: chủ dự án bảo ra thẳng bản chính thức 1.6a.)
- **Lượt kiểm thử 3.** Chủ dự án đồng ý mới dựng bản 1.6 chính thức (`phien_ban=1.6`, versionCode từ 147).

### Bước 10. Khóa kho

- [ ] Chủ dự án chuyển kho sang riêng tư, ngay khi code xong.
- [ ] Kiểm: app cũ vẫn tự cập nhật (app tải từ Cloudflare R2, không tải từ GitHub), GitHub Actions vẫn chạy trong hạn mức của kho riêng tư.
- [ ] Link tải APK ở trang Releases sẽ hết mở được với người ngoài, đổi sang link Cloudflare nếu còn cần chia sẻ.

---

## 4. Hướng dẫn thiền (giữ kín)

### 4.1. Cách vào

| Thứ tự | Ai | Việc |
|---|---|---|
| 1 | Người dùng | Đọc cho chủ dự án 4 ký tự ở cuối dòng Phiên bản trong Cài đặt, ví dụ K7M2 |
| 2 | Chủ dự án | App chủ › **Cho thêm app**, gõ K7M2, bật khóa cho dùng |
| 3 | Chủ dự án | Đưa **mã kích hoạt** 6 số. App chuông thì đưa thêm **mật khẩu vào** |
| 4 | Người dùng | Có mạng, mở Cài đặt, giữ chữ **Cài đặt** ở đầu màn 7 giây |
| 5 | App | Hỏi máy chủ; đã được cấp thì mở màn **Kích hoạt**, có một ô nhập và nút Kích hoạt |
| 6 | Người dùng | Gõ 6 số, bấm **Kích hoạt** |

- App chưa được cấp: giữ bao lâu cũng không có gì, không rung, không đổi màu, không báo lỗi.
- Các lần sau: **Bell Remote** giữ 7 giây là vào. **App chuông** giữ 7 giây rồi nhập mật khẩu vào, lần nào cũng hỏi.

| Tên | Dùng để | Gồm | Ai đặt |
|---|---|---|---|
| Mã kích hoạt | Kích hoạt lần đầu, mỗi app một mã | 6 số, dùng một lần | App chủ tạo |
| Mật khẩu vào | Vào trên App chuông, mỗi lần | Chữ và số, từ 4 ký tự, không phân biệt hoa thường | Chỉ app chủ |
| PIN | Chống bấm nhầm trong App chuông | 4 số | Người giữ máy chuông |
| Mật mã, vân tay | Mở Bell Remote | Từ 4 ký tự | Người giữ điện thoại |

### 4.2. Khi đã vào

- Có Khóa 1 ngày. Khóa trẻ em và Khóa 3 ngày có sẵn chỗ, chờ bài và giờ.
- Chọn **Tự bấm** hoặc **Tự động** lúc bắt đầu; đổi giữa chừng phải xác nhận. Thanh phát kéo được.
- Tự đổi giờ, đổi bài, thêm, bỏ, hoặc Đặt về mặc định. Lịch đã sửa lưu trên máy chủ, cài lại app vẫn còn.
- Lịch mới của chủ dự án không đè lên lịch người dùng đã sửa.

Lịch mặc định Khóa 1 ngày:

| Giờ | Bài | Dài |
|---|---|---|
| 09:00 | Hướng dẫn Anapana | 44:45 |
| 10:00 | Hướng dẫn thiền chung | 3:03 |
| 10:58 | Kết thúc thời thiền | 1:00 |
| 11:10 | Hướng dẫn Vipassana | 49:55 |
| 14:30 | Bắt đầu thiền chung | 4:56 |
| 15:25 | Kết thúc thiền chung | 3:43 |
| 15:40 | Metta | 24:35 |
| 16:10 | Pháp thoại | 34:17 |

### 4.3. Riêng App chuông: khóa chạy thì mọi chuông dừng

- Bấm **Bắt đầu khóa thiền**, xác nhận một lần, thì mọi chuông bình thường dừng, kể cả đánh từ Bell Remote. Mới vào xem thì chuông vẫn chạy.
- Chuông chạy lại khi bấm **Kết thúc khóa**. Không bấm thì tới 0:00 hôm sau (khóa nhiều ngày: hôm sau của ngày cuối).
- Chuông trong lúc này không tính là lỡ, không kêu bù. Khởi động lại máy vẫn nhớ.
- Hôm nay chỉ ghi "Đang tạm tắt chuông". Bị thu hồi giữa chừng thì phát hết bài đang phát rồi chuông chạy lại.

Cách làm: lưu mốc bắt đầu và mốc hết của khóa ở Prefs riêng, `Prefs.paused(at)` trả đúng trong khoảng đó. `Scheduler` đang bỏ qua chuông tạm tắt và ghi lịch sử là "off" nên dùng lại được. Không dùng chung `pauseUntil`: nút Bật lại chuông, lệnh `resume` từ xa và lúc nhập bản sao lưu đều xóa giá trị đó, chuông sẽ kêu giữa khóa. Đánh chuông ngay và lệnh `ring`, `test_bell` cũng phải từ chối.

### 4.4. Máy chủ

| Bảng D1 mới | Giữ gì |
|---|---|
| `k_app` | Từng app đã cài: mã 4 ký tự, loại app, mã băm máy, tên do chủ đặt, lần cuối có mạng |
| `k_quyen` | App nào được dùng khóa nào |
| `k_ma` | Mã kích hoạt (băm), đã dùng chưa, số lần sai, khóa tới lúc nào |
| `k_vao` | Mật khẩu vào của từng App chuông |
| `k_khoa`, `k_bai` | Khóa, lịch mặc định, danh sách bài |
| `k_lich` | Lịch riêng của từng app |

- Nhận ra máy khi cài lại: băm `ANDROID_ID` cùng tên gói. Hai app ký cùng khóa nên có cùng `ANDROID_ID`, thiếu tên gói thì hai app bị coi là một. Đặt lại máy về ban đầu thì phải cấp lại.
- Mã 4 ký tự tính từ mã băm đó nên hiện được cả khi chưa có mạng. Trùng mã thì app chủ hiện cả hai kèm đời máy để chọn.
- App chuông báo mã lên khi mở app có mạng, kể cả khi tắt điều khiển từ xa. Việc này không cho ai điều khiển máy.
- Nhập sai 5 lần thì khóa 15 phút, tính ở máy chủ; tạo mã khác thì nhập lại được ngay. Mật khẩu vào sai 5 lần thì khóa 15 phút, tính ở máy.
- Bài tải qua Worker, mỗi lần đều kiểm quyền. Kho R2 không mở công khai.
- 30 ngày không có mạng thì phần này tự khóa, có mạng là mở. Chuông không bị ảnh hưởng.

### 4.5. Giữ kín và bảo vệ bài

- Bài mã hóa ngay khi ghi xuống máy: AES-CTR với khóa riêng cho từng file để tua được, khóa đó bọc bằng Android Keystore. Phát qua `MediaDataSource`, không ghi bản gốc ra bộ nhớ.
- Tên khóa, lịch, bài chỉ lấy từ máy chủ, không để trong APK.
- Lịch và trạng thái để trong thư mục riêng, **không** vào CSDL chuông. Nếu không, chúng sẽ lọt vào bản sao lưu, gói gửi Bell Remote và Lịch sử.
- Thông báo khi phát chỉ ghi "Đang phát".
- Thu hồi: phát hết bài đang phát, đóng, xóa file đã tải. Cấp lại có mã kích hoạt mới.
- File nhạc không đưa lên GitHub, không để ở kho nhạc công khai.

### 4.6. Test phải có

App chưa được cấp giữ mãi không hiện gì; mã đúng, sai, sai 5 lần, dùng lại mã cũ; cài lại không mất quyền; thu hồi lúc đang phát; 30 ngày mất mạng; tua file mã hóa đúng chỗ; bắt đầu khóa thì chuông không kêu kể cả sau khởi động lại và sau lệnh `resume`; kết thúc khóa và qua 0:00 thì chuông kêu lại; bản sao lưu và gói gửi Bell Remote không chứa gì của phần này.

---

## 5. App chủ (chỉ trên điện thoại của chủ dự án)

Vào bằng cách chạm Phiên bản 10 lần trong Bell Remote, lần thứ 10 giữ lại, rồi nhập mã chủ. Bản 1.5 chạm 10 lần đã hiện "Kích hoạt máy chủ" cho mọi người thấy, bản 1.6 phải hết.

**Cài đặt quyền hướng dẫn khóa thiền** (trên cùng)
- App được dùng hướng dẫn thiền: ghi rõ App chuông hay Bell Remote, khóa nào, đã kích hoạt chưa.
- Cho thêm app bằng mã 4 ký tự hoặc chọn trong danh sách. Bật từng khóa cho từng app.
- Mã kích hoạt hiện khi cấp, có nút Tạo mã khác.
- Mật khẩu vào của từng App chuông, do chủ dự án đặt. Đổi thì máy chuông nhận khi có mạng.
- Thu hồi từ xa. Điện thoại cài cả 2 app thì cấp riêng từng app.

**Soạn khóa**
- Thêm khóa, số ngày, lịch từng ngày, kho bài. File tên dạng `D01_0900_…` thì tự xếp vào ngày 1 lúc 09:00.
- Bấm Gửi thì các app nhận lịch mặc định mới.

**Các máy khác**: để ẩn, bấm Xem mới sổ ra, để xem và đặt tên.

---

## 6. Dữ liệu

CSDL Room từ 8 lên 9, chỉ thêm cột, không xóa gì:

| Bảng | Cột mới | Để làm gì |
|---|---|---|
| `program` | `dayGroups` TEXT, mặc định rỗng | Nhóm kiểu ngày. Rỗng thì app tự gom theo chuông giống nhau |
| `history` | `bellId` INTEGER, cho phép trống | Biết chuông nào lỡ để Đánh bù đúng nhạc |
| `history` | `handled` INTEGER, mặc định 0 | Chuông lỡ đã xử lý thì không nhắc nữa |

- `Backup.SCHEMA` lên 9. File sao lưu của mọi bản cũ vẫn nhập được.
- **Hai app phải cùng lên 1.6.** Bell Remote 1.5 không đọc được gói dữ liệu của App chuông 1.6 và sẽ báo cập nhật.
- Test: nâng cấp từ CSDL 8 có dữ liệu thật mẫu, và từ 1 lên thẳng 9.

---

## 7. Bảng màu

| | Cổ điển sáng | Cổ điển tối | Hiện đại sáng | Hiện đại tối |
|---|---|---|---|---|
| Nền | `#FFFFFF` | `#0F1426` | `#F4F4F6` | `#0B0B0D` |
| Khối | `#FAF7F0` | `#161C33` | `#FFFFFF` | `#17171B` |
| Khối đậm hơn | `#F1ECE0` | `#232B49` | `#EAEAEE` | `#25252C` |
| Đường kẻ | `#E7E2D7` | `#262E4A` | `#E1E1E6` | `#2C2C33` |
| Chữ chính | `#1C2541` | `#E6E8F0` | `#111114` | `#F4F4F6` |
| Chữ phụ | `#5F6474` | `#A3A9BC` | `#55555F` | `#B9B9C2` |
| Chữ nhạt | `#6A6F7E` | `#8D94AA` | `#6B6B76` | `#8E8E99` |
| Màu chính | `#1F2D5C` | `#C9A55C` | `#0B7A62` | `#7EE0C3` |
| Chữ trên màu chính | `#FFFFFF` | `#0F1426` | `#FFFFFF` | `#06261D` |
| Nền nhấn nhẹ | `#EFE6D3` | `#2A3354` | `#D3F2E8` | `#123B31` |
| Chữ trên nền nhấn | `#1F2D5C` | `#EDE4CF` | `#053D30` | `#A6F0DA` |
| Đỏ | `#B3261E` | `#F2B8B5` | `#C62828` | `#FF8A80` |
| Nền đỏ nhạt | `#FBE7E5` | `#3A1E22` | `#FCE4E2` | `#3A1614` |
| Công tắc tắt | `#A9A9B2` | `#4A5170` | `#9A9AA5` | `#62626E` |
| Chuông kế tiếp | `#1F2D5C` | `#C9A55C` | `#24659A` | `#24659A` |

Bộ Cổ điển có thêm vàng đồng `#A8813A` (sáng), `#C9A55C` (tối) cho nút +. Bộ Hiện đại đổi màu trời theo giờ ở chuông kế tiếp, Màn trực và màn chuông đang kêu; các dải màu lấy đúng trong file mẫu.

---

## 8. Màn chưa có mẫu, phải vẽ và duyệt trước khi làm

| Màn | Trước bước |
|---|---|
| Sửa chuông cũ có 3 phần trở lên | 3 |
| Đổi từ mật khẩu cũ sang PIN sau khi cập nhật | 4 |
| Hướng dẫn thiền trong App chuông, câu hỏi lại trước khi bắt đầu, ô mật khẩu vào | 7 |
| Hướng dẫn thiền và app chủ ở bộ Hiện đại | 7 |
| Trang Hướng dẫn sử dụng viết lại | 9 |

---

## 9. Rủi ro cần để ý

| Rủi ro | Cách xử lý |
|---|---|
| Lệnh đánh chuông tới sau 15 giây do Android tiết kiệm pin | Xử lý ngay khi nhận tin; quá hạn thì không kêu và báo rõ. Thử trên máy thật ở Bản thử 2 |
| Đổi sang PIN làm người đang dùng bị khóa ngoài | Mật khẩu cũ dùng được tới khi đặt PIN |
| Chuông kêu giữa lúc phát bài hướng dẫn | Trạng thái khóa tách khỏi Tạm tắt, có test riêng |
| Một app 1.6, một app 1.5 | Báo cập nhật rõ ràng, không làm hỏng dữ liệu |
| Tự động phát trên Bell Remote bị máy tắt ngầm | Thêm báo thức chính xác, dịch vụ phát nhạc và mục xin bỏ tối ưu pin, chỉ hỏi khi người dùng chọn Tự động |
| Kho đang công khai | Người ngoài đọc và chép được mục 4, 5 và mã. Chuyển sang riêng tư không lấy lại được bản đã bị chép |
| Người dùng ghi âm từ loa | Không chặn được, chỉ chặn được việc chép file |

---

## 10. Quy tắc

- Màn mới hoặc đổi bố cục phải có mẫu được duyệt. Mẫu đánh số, không ghi đè mẫu cũ.
- Đổi cấu trúc dữ liệu phải có migration, không xóa dữ liệu cũ. versionCode phải tăng.
- Hỏi chủ dự án trước mỗi lần đẩy, trừ khi được cho phép sẵn. Mỗi lần đẩy cập nhật `BAN-GIAO-v1.4.md` và `LENH-TIEP-TUC.md`.
- Không tự phát hành. Không commit APK, file nhạc, khóa, mật khẩu, mã chủ hay mã băm của nó, `google-services.json`.
- Không sửa, xóa nhánh `main`, `mockup-14-12-2026`, `sua-theo-mockup`, `sua-loi-v1.1a` và các tag từ v1.1a trở về trước. Không xóa release.
