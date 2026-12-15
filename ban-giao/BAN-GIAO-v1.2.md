# Bàn giao bản 1.2 Vipassana Bell

> **AI mới nhận việc:** đọc mục "Đang ở đâu" ngay dưới đây trước, rồi `ban-giao/KE-HOACH-v1.2.md` từ đầu đến cuối. Câu lệnh tiếp quản nằm trong `ban-giao/LENH-TIEP-TUC.md`.

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 15/12/2026, Lần 10)

**Đã xong (mã đã trên nhánh `ban-1.2`):**
- Bản 1.1a: release v1.1a (Latest) có APK.
- Bước 0, 1: nhánh `ban-1.2`, sửa tên Hôm nay (việc 20, 22), workflow Dựng APK có ô ghi chú và bản thử (việc 7).
- Bước 2: mockup bản 1.2 trong `ban-giao/mockup-v1.2/index.html` (tạo bằng `gen12.py`), anh duyệt ngày 15/12. Các chỉnh sửa anh chốt sau đó ghi ở Lần 5 bên dưới.
- Khóa đã qua giữ 6 tháng (Lần 4).
- Bước 3: chữ nút "?" (anh duyệt bảng chữ 15/12; chữ đã nằm trong mã, coi mã là bản chuẩn).
- Bước 4: Quản trị 3 khối. Bước 5: tự sao lưu không giới hạn.

**Kiểm thử:** xanh hết trên commit `bd36d6e` (15/12/2026): 269 unit test và test giao diện trên máy ảo. Ghi chú lỗi ngẫu nhiên đã gặp, chạy lại thì qua, không do mã 1.2: `PreviewTest.previewOpensRingScreenAndLeavesNoTrace` (phụ thuộc giờ chạy), `UiFlowTest.createCourseAddDaysThenBellsThenSchedule` trên máy ảo ("performMeasureAndLayout called during measure layout"), tải thư viện Maven báo 429. Gặp lại thì chạy lại job lỗi (`rerun-failed-jobs`) trước khi sửa.

**Việc tiếp theo, theo thứ tự:**
1. Bản thử `v1.2-thu1` đã có trên Releases (pre-release, commit `3087e48`, Latest vẫn là v1.1a); anh đang cài thử. Ý kiến của anh về bản thử thì sửa trước khi làm tiếp.
2. Bước 6 đến Bước 12 trong `KE-HOACH-v1.2.md` (Bước 6 là bước lớn nhất: đổi cấu trúc dữ liệu, cần migration).

**Đang chờ anh:** nút xóa từng bản tự sao lưu (Quản trị › Sao lưu) cần mockup màn danh sách bản sao lưu trước; lời "?" của Tự sao lưu mỗi ngày đã nói tới việc xóa này.

**Ghi chú kỹ thuật cho AI sau:**
- Máy làm việc của AI thường không có Android SDK: chỉ kiểm tra được bằng workflow "Kiểm thử" (tự chạy khi đẩy lên nhánh khác `main`).
- Dựng APK: `gh api -X POST repos/KeyMagic24711/app-chuong-vipassana/actions/workflows/build.yml/dispatches -f ref=ban-1.2 -f 'inputs[phien_ban]=1.2' -f 'inputs[ghi_chu]=...' -f 'inputs[ban_thu]=false'`.
- Khóa ký nằm trong secret của kho; không tự tạo khóa ký.


## Lần 1, 15/12/2026: chỉ tài liệu, chưa có mã

**Sửa:**
- `ban-giao/KE-HOACH-v1.2.md`: thay toàn bộ bằng kế hoạch chi tiết anh Việt đã duyệt ngày 15/12/2026. Bản cũ còn trong lịch sử git (commit 8b23977).

**Làm thêm:**
- Kế hoạch mới gồm: quy tắc bắt buộc, quyết định đã chốt (Q1 đến Q15 theo đề xuất), danh sách 23 việc, thứ tự làm từ bước 0 đến bước 12, các xung đột đã rà và cách xử lý, 11 mockup cần vẽ (M1 đến M11), bản đồ mã, phần để dành cho bản 1.3.
- File bàn giao này.

**Không đổi:** mã nguồn, workflow, mockup, release.

**Việc tiếp theo:** chờ anh Việt nói "bắt đầu", rồi làm từ Bước 0 trong `ban-giao/KE-HOACH-v1.2.md`.

## Lần 2, 15/12/2026: Bước 0 và Bước 1 (nhánh `ban-1.2`)

**Bước 0:** anh nói "bắt đầu". Phiên làm 1.2 là phiên đã làm 1.1a. Tạo nhánh `ban-1.2` từ `sua-loi-v1.1a`, ghi vào `KE-HOACH-v1.2.md`.

**Sửa:**
- Việc 20: Hôm nay đã sửa riêng (có bản sao của ngày) thì tên vẫn lấy từ chương trình gốc, đổi tên chương trình là Hôm nay hiện tên mới. `Plan.Day` thêm `origin` (chương trình gốc) và `label`; tiêu đề, "Sau đó: Chế độ mặc định · …" và thông báo về Chế độ mặc định đều đọc `label`.
- Việc 22: dòng dưới tên ở Hôm nay chỉ còn ngày (vd "Thứ Ba 15/12"), bỏ "Chế độ mặc định" / "Khóa thiền". Ngày cuối khóa vẫn hiện "Ngày cuối". Bỏ thuộc tính `Plan.Day.kind` không còn dùng.

**Làm thêm:**
- Việc 7: workflow "Dựng APK" chạy tay có thêm ô "Ghi chú phát hành" (tiếng Việt, gõ `\n` để xuống dòng; để trống thì ghi số commit như cũ) và ô "Bản thử" (pre-release, không đặt Latest). Ghi chú đi qua biến môi trường để không chèn được lệnh.
- Test: `TodayNameTest` (đổi tên chương trình mặc định khi hôm nay đã sửa riêng; dòng dưới tên chỉ còn ngày), `WorkflowTest` (workflow có 2 ô mới).

**Không đổi:** dữ liệu, giao diện khác, mockup, release.

**Việc tiếp theo:** Bước 2, vẽ mockup M1 đến M11 xin anh duyệt. Chạy thử workflow tạo bản thử có ghi chú tiếng Việt khi anh cho phép.

## Lần 3, 15/12/2026: Bước 2, mockup M1 đến M11 (chờ anh duyệt)

**Làm thêm:**
- `ban-giao/mockup-v1.2/gen12.py`: sinh mockup bản 1.2, dùng lại hàm vẽ và `style.css` của bộ 60 màn (`ban-giao/mockup/` trên nhánh `mockup-14-12-2026`). Chạy: `python3 gen12.py <thư mục ban-giao/mockup của nhánh đó>`.
- `ban-giao/mockup-v1.2/index.html`: 19 màn: M1 Quản trị, M2 Cài đặt, M3 và M3a Hướng dẫn sử dụng, M4 hộp "?", M5 đến M5b Tạo chương trình và Tùy chọn chương trình, M6 và M6a chương trình nhiều ngày, M7 đến M7b Hôm nay, M8 và M8a chuông kết hợp, M9 và M9a Lịch khóa thiền, M10 Menu, M11 Chưa lưu thay đổi.

**Không đổi:** mã nguồn. Bước 3 trở đi chỉ làm màn nào anh đã duyệt.

## Lần 4, 15/12/2026: khóa đã qua giữ 6 tháng (anh đổi quy tắc)

**Sửa gì:** khóa thiền đã qua quá 6 tháng mới tự xóa khỏi lịch, thay cho 60 ngày. Tính theo tháng lịch (`LocalDate.minusMonths(6)`), trong `data/Courses.kt` hàm `housekeeping`.
**Cập nhật kèm:** `KE-HOACH-v1.2.md` (việc 23, câu hỏi 6, bảng file) và mockup M9, M9a ghi "6 tháng".
**Test mới:** `PastCourseCleanupTest`: khóa xong khoảng 110 ngày trước còn; khóa xong gần 8 tháng trước bị xóa.

## Lần 5, 15/12/2026: anh sửa mockup M5 (chưa có mã)

- M5, M5a: bỏ chữ "Công tắc"; "Dùng cho khóa thiền" và "Đánh số ngày tự động" thành công tắc như 2 dòng kia, đều có "?".
- Khóa thiền cũng tắt được "Đánh số ngày tự động": bật thì đánh số từ Ngày 0 (ngày khai giảng), tắt thì tự đặt tên từng ngày. Ngày khai giảng vẫn giữ. Đã ghi vào `KE-HOACH-v1.2.md` (bảng quyết định, Bước 6) và mockup M3a, M5, M5a.
- Bỏ màn M5a và khối chữ "Khóa thiền:" trên màn Tạo chương trình; giải thích nằm trong nút "?" (anh chốt 15/12). Bật Dùng cho khóa thiền thì Bảo vệ bằng mật khẩu tự bật sẵn, tắt được.
- Mục "Hôm nay là ngày này" ở menu ngày chỉ hiện khi chương trình đang là Chế độ mặc định (anh chốt 15/12).
- Bỏ M8a. M8: thanh thời gian chuông kết hợp là tổng cả bộ gồm khoảng lặng, không ghi đang ở phần mấy hay khoảng lặng (anh chốt 15/12).
- Hướng dẫn quản trị tách riêng (anh chốt 15/12): mockup M3b, chỉ mở từ trong Quản trị; Hướng dẫn sử dụng (M3) bỏ các mục quản trị, mục "Màn hình chính và Ghim màn hình" thành "Ghim màn hình". Ghi vào Bước 10 của kế hoạch.
- Thêm M3c: mục mẫu "Cài app làm màn hình chính" (cài và thôi dùng), đặt đầu Hướng dẫn quản trị; anh nói đây là phần quan trọng nhất.

## Lần 6, 15/12/2026: Bước 5 (sao lưu) và Bước 4 (Quản trị), chưa chạy Kiểm thử

**Bước 5, sửa gì:** `data/Backup.kt`: bỏ giới hạn 7 bản tự sao lưu. Bản mới chỉ tạo khi dữ liệu khác bản gần nhất (so mã băm như cũ), nên không cần xóa bản cũ. Thêm `usageText` (số bản và dung lượng) và `deleteAuto` (xóa một bản). Cài đặt › Sao lưu và màn Khôi phục bỏ câu "giữ 7 bản gần nhất".
**Test mới:** `BackupKeepAllTest`: hai lần sao lưu không đổi gì chỉ có 1 bản; đổi dữ liệu 8 lần thì có đủ 9 bản, không bản nào bị xóa.

**Bước 4, sửa gì (mockup M1, M2):**
- `ui/AdminScreen.kt` chia 3 khối nền be: Mật khẩu (ô mật khẩu, Hỏi mật khẩu, Việc cần mật khẩu kèm "n/15 việc đang tích"), Công tắc (Hiện Tạm tắt chuông ở menu, kênh phát, thời gian lặng), Sao lưu (dòng "Các bản tự sao lưu" với số bản và dung lượng, mở danh sách khôi phục).
- Đổi tên "Thao tác cần mật khẩu" thành "Việc cần mật khẩu" ở mọi chỗ.
- Cài đặt: bỏ dòng "Đổi mật khẩu quản trị" (Q1, đổi mật khẩu chỉ trong Quản trị); nhóm "Dữ liệu và bảo mật" đổi tên thành "Dữ liệu". Xóa màn `ChangePasswordScreen` và đường dẫn `Sub.ChangePw`.
- Lời giải thích trong nút "?" giữ nguyên chữ cũ; sẽ đổi theo bảng chữ ở Bước 3 khi anh duyệt.
- Chưa làm (để bước sau): "Hiện Hướng dẫn sử dụng ở menu" (Bước 9), khối Màn hình chính và Ghim (Bước 10), danh sách việc 15 thành 13 (Bước 6).
**Test mới:** `LockUiTest.adminHasThreeBlocksAndSettingsHasNoChangePassword`. Sửa `LockUiTest`, `LockTest` theo tên mới.

## Lần 7, 15/12/2026: Bước 3, chữ nút "?" theo bảng anh duyệt, chưa chạy Kiểm thử

Nguồn chữ: Claude Doc "Bảng chữ nút ? bản 1.2 Vipassana Bell" (anh duyệt 15/12). Chữ tiếng Anh dịch theo bản tiếng Việt.

**Sửa gì:**
- `ui/Kit.kt`: thêm `HelpText`: hộp "?" tách đoạn theo dòng, dòng bắt đầu "- " thành gạch đầu dòng có dấu chấm tròn, thụt lề treo (việc 10); cuộn được khi dài. `TopBar` có thêm tham số `help`.
- `ui/AdminScreen.kt`: "Hỏi mật khẩu" đổi thành "Bật Mật khẩu"; "Việc cần mật khẩu" đổi thành "Danh sách thao tác cần mật khẩu", dòng đếm "n/15 thao tác đang tích". Lời "?" mới cho ô mật khẩu, công tắc, danh sách, ba mục Công tắc.
- Danh sách thao tác: chỉ nhóm Chương trình chuông và 7 thao tác có nút "?" (Sửa chuông của hôm nay, Cập nhật ngày này vào lịch gốc, Đổi ngày đang ở của khóa, Đặt/đổi/bỏ Chế độ mặc định, Xóa chương trình, Xóa nhạc chuông, Nhập file sao lưu). Các nhóm, thao tác khác tên đã đủ rõ nên bỏ nút "?". Bỏ mọi câu "Mặc định tích".
- Bỏ phần Quên mật khẩu ở mọi chỗ (Quản trị và hộp nhập mật khẩu), xóa hàm `forgotHelp`, vì Quản trị xem được mật khẩu đang dùng.
- `ui/TodayScreen.kt`: lời "Sửa chuông hôm nay hoạt động thế nào?" theo bảng mới, có gạch đầu dòng.
- 3 nút "?" mới: cạnh tiêu đề màn Chương trình chuông; dòng Tự sao lưu mỗi ngày (bỏ dòng giải thích nhỏ, chỉ còn "Bản mới nhất ..." khi có); dòng Ghim màn hình ở Cài đặt.
- Chữ "bấm ... chọn" trong lời Sửa chuông của hôm nay ghi bằng ký hiệu ⋮ cho khớp nút menu trên app.
- Hai thao tác Sửa chương trình Khóa thiền và Tạo, sửa chương trình thường chưa có nút "?" vì Bước 6 (Q6) sẽ bỏ hai mục này.

**Còn lại:** lời "?" nói "Xóa bớt bản cũ trong Quản trị › Sao lưu" nhưng nút xóa từng bản chưa có trên màn (cần mockup danh sách bản sao lưu trước).

**Test:** viết lại `HelpTest` theo chữ mới (đếm đúng 6 nút "?" khi thu gọn, 14 khi mở danh sách; không còn Quên mật khẩu). Test mới `HelpTest.helpShowsBulletLines` (gạch đầu dòng hiện thành dòng riêng có dấu chấm) và `HelpTest.newHelpButtons` (3 nút "?" mới). Sửa `LockUiTest`, `LockTest` theo tên mới.
**Sửa sau lần chạy Kiểm thử đầu:** `HelpTest` gọi `AdminScreen {}` nên lambda rơi vào tham số `onOpenBackups` mới (Bước 4), thiếu `onBack`; đổi thành `AdminScreen(onBack = {})`.

## Lần 8, 15/12/2026: mục "Đang ở đâu" và câu lệnh tiếp quản, sửa HelpTest

**Làm thêm:** theo yêu cầu anh, đầu file này có mục "Đang ở đâu" (cập nhật mỗi lần đẩy) và file mới `ban-giao/LENH-TIEP-TUC.md` chứa câu lệnh gửi AI khác để làm tiếp ở bất kỳ giai đoạn nào cho tới khi có release v1.2.
**Sửa:** `HelpTest.newHelpButtons` bấm thẳng nút "?" trên thanh tiêu đề màn Chương trình chuông (thanh tiêu đề không cuộn nên `performScrollTo` báo lỗi).
**Kết quả Kiểm thử lần chạy trước:** 269 test, 2 lỗi (`HelpTest.newHelpButtons` đã sửa ở đây; `PreviewTest` xem mục Đang ở đâu).

## Lần 9, 15/12/2026: Kiểm thử xanh, cập nhật mục Đang ở đâu

**Chỉ tài liệu:** Kiểm thử trên `bd36d6e` xanh hết sau khi chạy lại 2 job lỗi ngẫu nhiên (mạng Maven 429, test máy ảo). Mục "Đang ở đâu" ghi lại các lỗi ngẫu nhiên này và việc tiếp theo.

## Lần 10, 15/12/2026: bản thử v1.2-thu1

**Làm thêm:** anh chọn dựng bản thử. Chạy workflow "Dựng APK" trên nhánh `ban-1.2` (commit `3087e48`), phiên bản `1.2-thu1`, ô "Bản thử" bật: release `v1.2-thu1` là pre-release, có file `VipassanaBell-1.2-thu1.apk`; Latest vẫn là v1.1a. Ghi chú tiếng Việt liệt kê những gì đã có và chưa có.
**Không đổi:** mã nguồn.
