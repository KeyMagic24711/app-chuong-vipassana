# Bàn giao bản 1.1a (sửa lỗi) — Vipassana Bell

Ghi ngày 14/12/2026 lúc 23:16 (giờ VN). Nhánh làm việc: `sua-loi-v1.1a`, tách từ v1.1 (commit 7955fbc).

## Lỗi nghiêm trọng anh Việt báo trên máy thật (v1.1)
Đang ở **Chế độ mặc định**, bấm **Bắt đầu khóa thiền** hoặc **đặt lịch khóa thiền** thì giao diện app **không đổi**: app vẫn ở chế độ mặc định, không chuyển sang khóa thiền.

## Yêu cầu quan trọng
Không chỉ vá chỗ này. Phải đọc và suy nghĩ kỹ lại **toàn bộ phần code chạy khóa thiền**:
- tạo, sửa, xóa lịch khóa;
- bắt đầu khóa ngay;
- tự vào khóa khi đến ngày (gồm Ngày -1) và tự về Chế độ mặc định khi hết khóa;
- màn Hôm nay đọc chế độ hiện tại ra sao;
- lên lịch chuông sau mỗi lần đổi;
- khởi động lại máy, đổi giờ hệ thống, qua nửa đêm.
Dữ liệu phải có một nguồn duy nhất. Giao diện tự cập nhật khi dữ liệu đổi. Sửa tận gốc cho đúng và gọn, không chồng thêm bản vá.

## Việc cần làm
- [x] Tái hiện lỗi; so với v1.0 (commit abbedb8) xem bản 1.0 có bị không. Commit 124c270 của v1.1 đã viết lại màn Thêm/Sửa lịch và Bắt đầu khóa trong `ui/ScheduleScreens.kt`, nên xem kỹ.
- [x] Rà toàn bộ luồng khóa thiền như trên, ghi các lỗi tìm được vào cuối file này.
- [x] Sửa, giữ nguyên giao diện đã chốt ở v1.1.
- [x] Thêm test cho các luồng khóa thiền chính (mỗi lỗi một test).
- [x] Đẩy code, chờ workflow "Kiểm thử" trên GitHub chạy qua. ScreenshotTest thỉnh thoảng lỗi chập chờn, chạy lại job lỗi là được. Không chạy cả bộ test trên máy để tiết kiệm.
- [x] Chạy workflow "Dựng APK" với phiên bản 1.1a (versionCode tự tăng nên cài đè được mà giữ dữ liệu).
- [x] Tạo release `v1.1a` (bản chính thức, đặt Latest), ghi chú tiếng Việt, đính kèm APK. (Workflow tạo release từ commit 5f46c3c, kèm VipassanaBell-1.1a.apk, GitHub đang đặt Latest. Phiên làm việc này không sửa được ghi chú release, nên ghi chú chi tiết để anh Việt dán tay nằm ở mục "Ghi chú release v1.1a" dưới đây.)
- [x] Đánh dấu [x] vào file này sau mỗi bước rồi đẩy lên.

## Sau khi xong 1.1a
Làm bản 1.2 theo file `ban-giao/KE-HOACH-v1.2.md` trên chính nhánh này.

## Cấm
Không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup và các tag từ v0.1.16 trở về trước. Không commit APK, keystore hay mật khẩu.

## Kết quả rà soát (14/12/2026, ghi theo từng lần đẩy)

### Lần đẩy 1: sửa gốc lỗi và thêm test
Tái hiện: không dựng được app trên máy làm việc (không tải được Android SDK), nên tái hiện bằng test Robolectric chạy trên GitHub (`CourseStartTest`). So với 1.0 (abbedb8): `Plan.kt` và `Courses.kt` giống hệt 1.1, nên **bản 1.0 cũng bị lỗi 1**. Commit 124c270 chỉ đổi giao diện màn Thêm/Sửa lịch và Bắt đầu khóa, không gây lỗi.

Lỗi tìm được và đã sửa:
1. **Lỗi anh Việt báo.** `Plan.of` duyệt các khóa theo ngày khai giảng và dừng ở khóa đầu tiên dính hôm nay. Khóa đã **Dừng trong cùng ngày** (vẫn còn trong danh sách, ngày khai giảng sớm hơn) bị lấy trước, nên mọi khóa bắt đầu sau đó trong ngày (Bắt đầu khóa thiền, hoặc xếp lịch khai giảng hôm nay) bị che mất: Hôm nay vẫn ở Chế độ mặc định, chuông vẫn kêu theo Chế độ mặc định, trong khi Lịch khóa thiền lại ghi khóa mới "Đang diễn ra". Sửa: `Plan.of` giờ lấy trạng thái khóa từ `Courses.info` (một nguồn duy nhất cho Hôm nay, chuông và Lịch khóa thiền); khóa đang chạy luôn đứng trước khóa đã dừng trong ngày. Test: `startNowAfterStoppingTodaySwitchesToNewCourse`, `scheduleTodayAfterStoppingTodaySwitchesToNewCourse`.
2. **Đổi ngày đang ở không kiểm tra trùng lịch.** Chọn ngày nhỏ hơn làm khóa dài ra, có thể đè lên khóa đã xếp ngay sau; khóa sau mất ngày mà không báo. Sửa: thêm `Courses.changeDayConflict`; hộp thoại Đổi ngày đang ở hiện thẻ đỏ "Trùng lịch …" (cùng kiểu thẻ đỏ của v1.1) và tắt nút Đổi. Test: `changeDayCannotOverlapNextCourse`.
3. **Khóa đến ngày khi app vẫn mở chưa có bản chạy riêng.** Bản chạy riêng chỉ được tạo lúc mở app hoặc việc nền 0:00:30. Nếu việc nền đến trễ, chuông hẹn theo chương trình gốc và sửa chuông ở Hôm nay sẽ sửa thẳng chương trình gốc (ảnh hưởng mọi khóa sau). Sửa: mỗi lần hẹn chuông (`Scheduler.reschedule`, khi chuông kêu, khởi động lại máy, đổi giờ) và mỗi khi màn Hôm nay đọc lại ngày thì tạo bản chạy riêng trước. Test: `rescheduleCreatesCopyForCourseThatStartedToday`.

Đã rà và thấy đúng (không sửa): tạo/sửa/xóa lịch (có hỏi trước, có hoàn tác), Dừng khóa (về Chế độ mặc định từ phút kế tiếp), hết khóa tự nhiên (cả ngày cuối thuộc khóa, sáng hôm sau về Chế độ mặc định), Ngày -1, lên lịch lại chuông sau mỗi thay đổi, khởi động lại máy và đổi giờ (BootReceiver hẹn lại và ghi chuông lỡ), qua nửa đêm (màn Hôm nay đọc lại ngày mỗi 15 giây).

Giao diện: không đổi, trừ thẻ đỏ trùng lịch mới trong hộp thoại Đổi ngày đang ở (chỉ hiện khi trùng).

Release v1.0 và v1.1: phiên làm việc này bị GitHub chặn sửa release, chưa đổi tên được thành "bản lỗi"; anh Việt tự đổi trên GitHub.

### Lần đẩy 2: Kiểm thử đã qua
"Kiểm thử" chạy qua trên commit a56d1ee (dựng, lint, unit test và test trên máy ảo đều xanh). Không đổi mã.
Việc mới anh Việt giao (14/12): vẽ lại màn chuông đang kêu (bánh xe Dhamma, giờ to giữa màn hình, tên nhạc chuông nhỏ kèm dòng thời gian, nút Dừng gọn, 1 dòng nhỏ "Đang phát qua …"). Mẫu đã gửi anh duyệt; chỉ sửa mã sau khi anh duyệt, rồi mới dựng APK 1.1a.

### Lần đẩy 3: giao diện mới anh Việt giao thêm (14/12)
Ngoại lệ anh cho: hai màn dưới đây đổi giao diện trong 1.1a, còn lại vẫn giữ nguyên v1.1.

1. **Màn chuông đang kêu** (`ui/RingActivity.kt`, `RingContent`), theo mẫu anh duyệt (trang thiết kế "Màn chuông đang kêu: hiện tại và mẫu mới"):
   bánh xe Dhamma trong hai vòng tròn; giờ chuông 104sp ở giữa; tên nhạc chuông nhỏ; chuông thường có dòng thời gian dạng sóng âm (phần đã phát màu vàng),
   Thiền chung giữ thanh tua kéo được như cũ; thời gian còn lại to màu vàng, không có chữ "còn"; nút Dừng tròn, chữ "DỪNG" nằm trong nút;
   dưới cùng một dòng nhỏ "Đang phát qua …" có biểu tượng loa. Bỏ dòng kế hoạch (Ngày N · khóa) và tên chuông để ít chữ. Phát thử vẫn hiện dòng Âm lượng, cảnh báo đỏ vẫn hiện.
2. **Cài đặt mở rộng khi sửa chuông** (`ui/EditBellScreen.kt`, `ExtEditor`, `PartCard`, `PartSounds`), theo ảnh anh gửi:
   khung bo tròn nền be; nhãn mục màu vàng ("Kiểu nhạc chuông", "Các phần, phát theo thứ tự", "Hôm nay sẽ phát"); ba ô chọn kiểu có viền, ô đang chọn viền vàng (bỏ dòng giải thích nhỏ);
   mỗi phần là một thẻ trắng: nhãn "Phần N" và "Một bài"/"Đổi theo ngày", nút thùng rác đỏ; một dòng bài phát "Tên bài · thời lượng ›" (chạm mở hộp chọn bài, thêm bài nối tiếp, danh sách theo ngày, đổi mục hôm nay);
   hàng "Phát lúc ▾ / Kết thúc lúc ▾ / Nối tiếp ▾" và ô giờ (phần 1 theo giờ chuông; phần sau chạm ô giờ để đổi); nút "+ Thêm phần" viền tròn rộng hết bề ngang.
   Cách chạy không đổi (cùng dữ liệu Ext/Part), chỉ đổi giao diện.

Test: `RingUiTest` sửa theo màn mới (nút tròn có chữ DỪNG, thời gian còn lại 1:30 không kèm chữ, thanh tua vẫn có ở Thiền chung); `UiFlowTest` tìm nút "DỪNG".

## Lần đẩy 4 (14/12/2026)

Sửa:
- **Ngôn ngữ:** bỏ lựa chọn "Theo máy", chỉ còn Tiếng Việt và English (menu bên và Cài đặt), theo yêu cầu anh Việt. Máy đang để "Theo máy" từ bản cũ được đổi sang Tiếng Việt nếu máy để tiếng Việt, còn lại English. Android 13 trở lên: xóa ngôn ngữ riêng của app trong Cài đặt máy cũng ra một trong hai. Mục Giao diện (Theo máy, Sáng, Tối) giữ nguyên.
- **Cài đặt mở rộng:** dòng tóm tắt danh sách đổi theo ngày ghi như mẫu: "Đổi theo ngày: Bài thiền 1–22" (trước là "… · N ngày").
- **Test máy ảo:** `createCourseAddDaysThenBellsThenSchedule` lỗi ở lần đẩy 3 vì bấm nút menu khi màn chưa vẽ xong; hàm `menu()` giờ chờ nút "Mở menu" hiện ra rồi mới bấm. `switchLanguageBothWays` kiểm tra hộp chọn ngôn ngữ không còn "Theo máy" (mục Giao diện vẫn giữ "Theo máy").

Test mới: `LangTest` (3 test: chỉ hai ngôn ngữ, "Theo máy" cũ theo ngôn ngữ máy, hai lựa chọn giữ nguyên), `ExtSummaryTest` (3 test).

- **Màn chuông Thiền chung (có thanh kéo):** theo góp ý anh Việt, dưới thanh kéo hiện thời gian đang phát (trái) và tổng thời gian bài (phải), bỏ bộ đếm thời gian còn lại ở giữa. Test `RingUiTest.groupSitShowsSeekBarWithPositionAndLengthNoCountdown` kiểm tra 0:30 và 2:00 có, 1:30 không có.

Mẫu giao diện (màn chuông đang kêu, Cài đặt mở rộng, menu Ngôn ngữ) anh Việt duyệt 14/12/2026: https://claude.ai/artifact/MBKusDZabGDKYut1usunVo

## Lần đẩy 5 (14/12/2026): Cài đặt mở rộng đúng kích thước mẫu đã duyệt

- Khung: bo 22dp, lề 14dp, tiêu đề 16sp đậm, "Thu gọn ▴" 13sp; nhãn mục vàng 15sp.
- Ba ô kiểu nhạc chuông cao 42dp, bo 14dp, nút tròn nhỏ 18dp, chữ 15sp.
- Thẻ phần: bo 18dp, lề 10dp; nhãn nhỏ 12sp; nút xóa 20dp; các ô cao 46dp, bo 14dp, chữ 15sp; ô giờ rộng 87dp chữ đậm; "Phát lúc ▼".
- Nhãn thứ hai của thẻ phần là số bài mỗi lần phát ("Một bài" hoặc "Nhiều bài"), như mẫu; danh sách đổi theo ngày ghi ở dòng bài.
- "+ Thêm phần" cao 40dp, chữ 15sp. "Hôm nay sẽ phát" chữ 13sp.
- Test mới `ExtEditorUiTest`: đủ câu chữ của mẫu (Kiểu nhạc chuông, Các phần phát theo thứ tự, Bài tụng mở đầu · 12:30, Đổi theo ngày: Bài thiền 1–22, Phát lúc 18:00, Kết thúc lúc 19:00, + Thêm phần...).
- Test máy ảo `previewFromSoundsPlaysInline`: chờ nút "Nghe thử" hiện ra rồi mới bấm (danh sách nhạc nạp chậm có lúc làm test lỗi, app không sai).
- `Lang`: chỉ đặt ngôn ngữ cho app (LocaleManager) khi khác ngôn ngữ đang đặt, và không tự đặt lại khi người dùng xóa ngôn ngữ riêng của app trong Cài đặt máy (khi đó theo ngôn ngữ máy). Tránh màn hình vẽ lại liên tục; lần chạy unit test trước có 24 test treo vì việc này.
- `LangTest` không còn đổi ngôn ngữ thật của máy test (chỉ kiểm hàm đổi lựa chọn cũ), vì đổi ngôn ngữ trong Robolectric làm các test giao diện chạy sau bị treo. `build.gradle.kts`: test lỗi in đủ nguyên nhân ra log.

## Ghi chú release v1.1a (để dán vào trang release)

Vipassana Bell 1.1a, bản sửa lỗi của 1.1.

- Sửa lỗi nghiêm trọng: đang ở Chế độ mặc định, bấm "Bắt đầu khóa thiền" hoặc đặt lịch khóa thiền thì app không chuyển sang khóa thiền. Lỗi này có từ bản 1.0.
- Đổi ngày khóa thiền giờ báo khi trùng với khóa khác và không cho lưu.
- Khóa đến ngày khi app đang mở giờ tự vào khóa đúng.
- Màn chuông đang kêu làm lại: bánh xe Dhamma, giờ chuông to ở giữa, nút DỪNG tròn ở dưới, dòng nhỏ cho biết đang phát qua đâu. Thiền chung có thanh kéo, hiện thời gian đang phát và tổng thời gian bài.
- Cài đặt mở rộng khi đặt nhạc chuông làm lại theo mẫu mới.
- Ngôn ngữ chỉ còn Tiếng Việt và English (bỏ "Theo máy").

Cài đè lên bản cũ được, giữ nguyên dữ liệu.
