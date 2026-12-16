# Kế hoạch chi tiết bản 1.2 Vipassana Bell

Cập nhật 15/12/2026

## Tình trạng

Bản 1.2 gồm 23 việc anh Việt đưa ra ngày 14 và 15/12/2026. **Kế hoạch đã được anh duyệt ngày 15/12/2026, kể cả Q1 đến Q15 theo đề xuất. Anh nói "bắt đầu" ngày 15/12/2026; đang làm.** Phiên làm 1.2: task "Sửa lỗi 1.1a và làm 1.2" (phiên đã làm 1.1a), trên nhánh `ban-1.2`. File này thay cho bản kế hoạch 1.2 cũ (bản cũ xem trong lịch sử git, commit 8b23977); AI nào nhận việc đọc tài liệu này từ đầu đến cuối rồi làm theo các bước ở mục Thứ tự làm.

| Thông tin | Giá trị |
| --- | --- |
| Ứng dụng | Vipassana Bell, Android, Kotlin + Jetpack Compose, gói `vn.chuongthien.app` |
| Kho | `KeyMagic24711/app-chuong-vipassana` (riêng tư) |
| Nhánh làm việc | `ban-1.2`, tạo từ `sua-loi-v1.1a` (bản v1.1a đã phát hành, commit 8b23977) |
| Mã nguồn | `app/src/main/java/vn/chuongthien/app/` |
| Bàn giao trước | `ban-giao/BAN-GIAO-v1.1a.md`, `ban-giao/doi-chieu-mockup.md` |
| Mockup đã duyệt | nhánh `mockup-14-12-2026`, file `ban-giao/mockup/index.html` |
| Người dùng | anh Việt, không phải lập trình viên: anh đặt yêu cầu và duyệt, AI viết mã. Trả lời tiếng Việt, ngắn gọn. |

## Quy tắc bắt buộc

Mọi quy tắc dưới đây là lời anh Việt, áp dụng cho mọi bước.

1. **Chỉ làm khi anh nói "bắt đầu".** Trước đó chỉ được ghi ý vào kế hoạch.
2. **Giao diện đúng mockup đã duyệt.** Màn mới hoặc màn đổi bố cục phải vẽ mockup và được anh duyệt trước khi viết mã.
3. **Hỏi anh trước khi đẩy mã lên GitHub.** Mỗi lần đẩy kèm một file .md bàn giao (`ban-giao/BAN-GIAO-v1.2.md`) ghi cụ thể đã sửa gì, làm thêm gì.
4. **Quản trị không bao giờ hỏi mật khẩu.** Chỉ mở bằng chạm 10 lần dòng Phiên bản. Lối thoát chế độ màn hình chính cũng không hỏi mật khẩu.
5. **Không tự tạo khóa ký.** Dùng khóa đã có trong secret của kho.
6. **Cấm:** không sửa hay xóa nhánh `main`, `mockup-14-12-2026`, `sua-theo-mockup` và các tag từ v0.1.16 trở về trước. Không commit APK, keystore hay mật khẩu.
7. **Tốn ít nhất:** ít file, dùng lại thành phần sẵn có (`ui/Kit.kt`), không thêm thư viện. Chữ hai thứ tiếng viết ngay trong mã bằng `tr("tiếng Việt", "English")`, không dùng strings.xml.
8. **Kiểm thử chạy trên GitHub Actions** (workflow "Kiểm thử"), không chạy cả bộ trên máy. Mỗi tính năng mới thêm 1 test.
9. **Lỗi, cảnh báo, trạng thái đang chạy luôn hiện thẳng,** không giấu sau nút "?".
10. **Chỗ nào đã có nút "?" thì không có dòng giải thích nhỏ bên dưới nữa** (anh chốt 15/12/2026). Lời giải thích nằm trong nút "?". Số đếm hay trạng thái (vd "9/13 việc đang tích") không phải lời giải thích, vẫn giữ.
11. **versionCode phải tăng** để cài đè mà giữ dữ liệu. Đổi cấu trúc dữ liệu thì phải có migration Room, không xóa dữ liệu cũ.
12. **Nhánh `sua-loi-v1.1a` đang do một phiên khác giữ** (task 1.1a và 1.2). Trước khi làm, hỏi anh phiên nào làm 1.2 để hai phiên không sửa chồng lên nhau.

## Quyết định đã chốt và còn chờ

### Đã chốt (anh Việt đã nói rõ)

| Nội dung | Anh chốt |
| --- | --- |
| Mở Quản trị | Chạm 10 lần dòng Phiên bản, không mật khẩu, kể cả lối thoát chế độ màn hình chính |
| Bấm Home khi đang sửa dở | Hiện "Chưa lưu thay đổi" (Lưu / Bỏ / Ở lại) |
| Chế độ màn hình chính | Không có danh sách ứng dụng; giữ cả chế độ màn hình chính và Ghim màn hình, có đoạn hướng dẫn |
| Ảnh trong hướng dẫn | Chỉ ảnh tiếng Việt, tối đa 8 ảnh, nén nhỏ |
| Nút "?" | Thêm ở 3 chỗ: giới thiệu Chương trình chuông, dòng sao lưu tự động, giới thiệu Ghim màn hình |
| Ghi chú phát hành | Workflow nhận ghi chú tiếng Việt và cờ bản thử (pre-release) |
| Tên 2 công tắc thay cho 3 loại chương trình | "Bảo vệ bằng mật khẩu" và "Hiện thanh thời gian khi phát" |
| Đặt tên ngày | Công tắc khi tạo chương trình: đánh số tự động (Ngày 1, 2, 3, chỉ "Thêm nhãn") hoặc tự đặt tên ("Đổi tên ngày"). Khóa thiền cũng bật tắt được (anh chốt 15/12): bật thì đánh số từ Ngày 0 (ngày khai giảng), tắt thì tự đặt tên |
| Chuông kết hợp | Thanh thời gian, thanh tua và đếm ngược tính cả bộ, gồm khoảng lặng. Tua vào khoảng lặng thì chờ đến phần sau. Tua chỉ ảnh hưởng lần kêu hiện tại |
| Trang Hôm nay | Dòng dưới tên chỉ hiện ngày, bỏ tên chế độ. Giữ chữ "Ngày cuối" |
| Lịch khóa thiền | Bỏ 2 thẻ Sắp tới / Đã qua. Khóa đã qua thành 1 dòng nhỏ cuối lịch "Khóa đã qua (3) ▾", bấm mới xổ ra, ẩn khi không có |
| Trang hướng dẫn | Chi tiết để hiểu hết nhưng không dài dòng; mỗi mục: mở đầu, các bước đánh số, ví dụ, lưu ý; nút "?" có link "Xem hướng dẫn đầy đủ" |

### Đã chốt theo đề xuất của em (anh duyệt 15/12)

Anh Việt duyệt cả danh sách này theo cột Đề xuất ngày 15/12/2026. **Không cần hỏi lại**, cứ làm theo cột Đề xuất.

| Số | Câu hỏi | Đề xuất |
| --- | --- | --- |
| Q1 | Bỏ "Đổi mật khẩu quản trị" trong Cài đặt? | Bỏ, gom vào khối "Mật khẩu" trong Quản trị |
| Q2 | Kho âm thanh trên mạng là kho công khai riêng? | Có, sau khi kiểm tra quyền dùng bản ghi |
| Q3 | Việc 12, 13, 14 làm ở bản nào? | Bản 1.3 |
| Q4 | Nút tải "chế độ mặc định chuẩn" đặt ở đâu? | Trong Quản trị |
| Q5 | Giữ ô "Dùng cho khóa thiền" riêng với 2 công tắc? | Giữ riêng |
| Q6 | Bỏ 2 quyền "Sửa chương trình" trong danh sách khóa? | Bỏ, thay bằng công tắc "Bảo vệ bằng mật khẩu" của từng chương trình |
| Q7 | Khóa thiền hiện ngày thật kèm số ngày, ví dụ "Ngày 3 · 18/12"? | Có |
| Q8 | Việc 15 đến 18 làm trong bản 1.2? | Có |
| Q9 | Tên ô tích đặt tên ngày | "Đánh số ngày tự động", mặc định đã tích |
| Q10 | Đổi kiểu đặt tên sau khi tạo được không? | Được; tên tự đặt cũ thành nhãn khi chuyển sang đánh số |
| Q11 | Tên các mục menu ngày | Thêm nhãn / Đổi nhãn / Xóa nhãn / Đổi tên ngày |

## Danh sách 23 việc

Việc 1 đến 7 đến từ bản nhận xét kế hoạch cũ. Việc 8 đến 23 là ý anh Việt thêm ngày 15/12. Cột "Bước" cho biết việc nằm ở bước nào trong mục Thứ tự làm.

| Số | Việc | Bản | Bước |
| --- | --- | --- | --- |
| 1 | Lối thoát chế độ màn hình chính nằm trong Quản trị, không hỏi mật khẩu | 1.2 | 10 |
| 2 | Bấm Home khi đang sửa dở: hiện hộp "Chưa lưu thay đổi" | 1.2 | 10 |
| 3 | Chế độ màn hình chính không có danh sách ứng dụng | 1.2 | 10 |
| 4 | Giữ cả chế độ màn hình chính và Ghim màn hình, có đoạn hướng dẫn chọn cách nào | 1.2 | 10 |
| 5 | Ảnh hướng dẫn: chỉ tiếng Việt, tối đa 8 ảnh, nén nhỏ, lấy từ test chụp màn hình | 1.2 | 11 |
| 6 | Thêm nút "?" ở 3 chỗ: Chương trình chuông, sao lưu tự động, Ghim màn hình | 1.2 | 3 |
| 7 | Workflow dựng APK nhận ghi chú phát hành tiếng Việt và cờ bản thử | 1.2 | 1 |
| 8 | Gọn trang Quản trị: gom các mục mật khẩu thành một khối "Mật khẩu", bỏ mục trùng | 1.2 | 4 |
| 9 | Viết lại toàn bộ lời giải thích cho thẳng, dễ hiểu, không vòng vo | 1.2 | 3 |
| 10 | Hộp "?" chia đoạn, gạch đầu dòng thụt lề treo | 1.2 | 3 |
| 11 | Sao lưu tự động: bỏ giới hạn 7 bản, chỉ lưu khi dữ liệu có thay đổi | 1.2 | 5 |
| 12 | Kho âm thanh trên mạng (GitHub), tải về khi bấm, tên lấy từ tiêu đề trong file mp3 | 1.3 | Bản 1.3 |
| 13 | Chia nhóm âm thanh: Chuông / Bài tụng buổi sáng / Thiền chung / Tự thêm; nhóm trống thì ẩn | 1.3 | Bản 1.3 |
| 14 | File "chế độ mặc định chuẩn" trên mạng, tải về để dùng | 1.3 | Bản 1.3 |
| 15 | Chương trình thường và thiền chung có nhiều ngày | 1.2 | 6 |
| 16 | Chế độ mặc định chạy lần lượt các ngày rồi quay vòng | 1.2 | 6 |
| 17 | Đặt tên ngày: ô tích đánh số tự động hoặc tự đặt tên | 1.2 | 6 |
| 18 | Thay 3 loại chương trình bằng 2 công tắc "Bảo vệ bằng mật khẩu" và "Hiện thanh thời gian khi phát" | 1.2 | 6 |
| 19 | Chuông kết hợp: thời gian, thanh tua, đếm ngược tính cả bộ kể cả khoảng lặng | 1.2 | 7 |
| 20 | Lỗi: đổi tên chương trình mặc định thì trang Hôm nay vẫn hiện tên cũ | 1.2 | 1 |
| 21 | Trang hướng dẫn chi tiết theo mẫu: mở đầu, bước đánh số, ví dụ, lưu ý | 1.2 | 9 |
| 22 | Trang Hôm nay: dòng dưới tên chỉ hiện ngày, giữ "Ngày cuối" | 1.2 | 1 |
| 23 | Lịch khóa thiền: bỏ 2 thẻ, khóa đã qua thành dòng nhỏ xổ ra ở cuối | 1.2 | 8 |

Ngoài 23 việc trên, kế hoạch gốc còn 5 mục vẫn giữ: vị trí "?", viết lại chữ, chế độ màn hình chính, trang hướng dẫn Quản trị có ảnh, trang "Hướng dẫn sử dụng" (mở từ Cài đặt, Quản trị có công tắc "Hiện Hướng dẫn sử dụng ở menu"). Các mục này đã nằm trong bước 3, 9, 10, 11.

## Thứ tự làm: các bước 0 đến 12

Làm đúng thứ tự. Bước 1 và bước 2 chạy song song được. Từ bước 3 trở đi, mỗi bước chỉ bắt đầu khi mockup của bước đó đã được anh duyệt. Hết mỗi bước: đẩy test lên Actions, test xanh, ghi vào BAN-GIAO-v1.2.md, hỏi anh rồi mới đẩy.

**Lý do thứ tự:** sửa lỗi nhỏ trước để anh dùng được ngay; chữ và Quản trị trước vì các bước sau viết thêm chữ theo cùng giọng; phần chương trình nhiều ngày đổi cấu trúc dữ liệu nên làm một lần, có migration; trang hướng dẫn làm gần cuối vì phải mô tả giao diện đã xong; ảnh chụp làm sau cùng vì giao diện phải ổn định.

### Bước 0. Chuẩn bị (chưa viết mã)

- **Làm gì:** đọc tài liệu này, BAN-GIAO.md, ban-giao/KE-HOACH-v1.2.md gốc. Q1 đến Q15 anh đã duyệt theo đề xuất, không hỏi lại. Hỏi anh phiên nào làm 1.2 trên nhánh `sua-loi-v1.1a` để không sửa chồng. Tạo nhánh làm việc mới từ `sua-loi-v1.1a` (ví dụ `ban-1.2`), không làm trên main.
- **Xong khi:** anh đã nói "bắt đầu", đã rõ phiên nào làm, có nhánh làm việc, đã ghi lại vào tài liệu này.
- **Đã xong (15/12/2026):** anh nói "bắt đầu"; phiên của task "Sửa lỗi 1.1a và làm 1.2" làm 1.2; nhánh làm việc `ban-1.2` tạo từ `sua-loi-v1.1a` (commit d1bfb8f).

### Bước 1. Sửa lỗi nhỏ và workflow (không cần mockup)

- **Việc 20:** trang Hôm nay lấy tên từ chương trình gốc (`runOf`) thay vì tên của bản sao hôm nay. Bản sao tạo trong `TodayEdit.toToday` qua `Courses.copyProgram`. Thêm 1 test: đổi tên chương trình mặc định thì Hôm nay hiện tên mới.
- **Việc 22:** dòng dưới tên ở Hôm nay (`TodayScreen.kt`, khoảng dòng 167 đến 177) chỉ còn `Lang.shortDate(today)`, bỏ `main.kind`. Ngày cuối khóa vẫn hiện "Ngày cuối".
- **Việc 7:** `.github/workflows/build.yml` thêm 2 đầu vào khi chạy tay: ghi chú phát hành (tiếng Việt) và ô bản thử (pre-release).
- **Xong khi:** 2 test mới xanh, chạy tay workflow tạo được bản thử có ghi chú tiếng Việt.

### Bước 2. Vẽ toàn bộ mockup và xin duyệt

- **Làm gì:** vẽ M1 đến M10 (mục Mockup cần vẽ), cùng kiểu với mockup 60 màn trên nhánh ban-giao. Gửi anh một lần, sửa theo góp ý.
- **Xong khi:** anh duyệt từng mockup. Mockup nào chưa duyệt thì bước dùng nó chưa được làm.

### Bước 3. Chữ và nút "?" (việc 9, 10, 6)

- **Làm gì:** viết lại các lời giải thích cho thẳng, ngắn, tiếng Việt và tiếng Anh, trong `tr("vi","en")`. Hộp "?" (HelpButton trong `ui/Kit.kt`) nhận đoạn văn và gạch đầu dòng thụt lề treo. Thêm "?" ở 3 chỗ của việc 6. Sửa danh sách cũ trong màn đổi mật khẩu cho khớp.
- **Trình bày đề xuất cho anh duyệt trước:** bảng chữ cũ và chữ mới.
- **Xong khi:** anh duyệt bảng chữ, test chụp màn hình xanh.

### Bước 4. Gọn trang Quản trị (việc 8, Q1)

- **Làm gì:** trong `ui/AdminScreen.kt` gom các mục mật khẩu thành một khối "Mật khẩu", bỏ mục trùng. Theo Q1, bỏ "Đổi mật khẩu quản trị" ở Cài đặt. Không thêm bất kỳ chỗ hỏi mật khẩu nào để vào Quản trị.
- **Xong khi:** giống mockup M1, M2; test mở Quản trị bằng 10 lần chạm vẫn xanh.

### Bước 5. Sao lưu tự động (việc 11)

- **Làm gì:** trong `data/Backup.kt` (`Backup.auto`) bỏ giới hạn 7 bản; chỉ tạo bản mới khi dữ liệu khác bản gần nhất (so sánh nội dung hoặc mã băm).
- **Xong khi:** test: hai lần sao lưu liền không đổi gì thì chỉ có 1 bản; đổi dữ liệu thì có bản mới.

### Bước 6. Chương trình nhiều ngày và 2 công tắc (việc 15, 16, 17, 18)

Đây là bước lớn nhất, đổi cấu trúc dữ liệu. Làm theo thứ tự con:

1. **Dữ liệu (`data/Db.kt`):** thêm cột cho Program: `protect` (Bảo vệ bằng mật khẩu), `showSeek` (Hiện thanh thời gian khi phát), `numbered` (đánh số ngày tự động). Tăng phiên bản DB, viết migration: chương trình thiền chung (`groupSit`) thì `showSeek = true`; khóa thiền (`isCourse`) thì `protect = true`; mọi chương trình cũ `numbered = true`, tên ngày tự đặt cũ thành nhãn. Không xóa dữ liệu.
2. **Quyền khóa (`data/Lock.kt`):** bỏ 2 quyền `PROGRAM_EDIT` và `COURSE_PROGRAM` (theo Q6). Sửa chương trình hỏi mật khẩu khi và chỉ khi `protect = true`.
3. **Tạo chương trình (`ui/ProgramScreens.kt`, CreateProgramScreen):** thay 3 loại bằng 4 công tắc cùng kiểu (anh chốt 15/12): "Dùng cho khóa thiền" (giữ riêng, Q5), "Đánh số ngày tự động" (Q9, hiện cả khi là khóa thiền), "Bảo vệ bằng mật khẩu", "Hiện thanh thời gian khi phát".
4. **Nhiều ngày:** chương trình thường và thiền chung thêm, xóa, sắp xếp ngày như khóa thiền. Menu ngày (gần dòng 625): Thêm nhãn / Đổi nhãn / Xóa nhãn khi đánh số, hiện "Ngày 3 · Vipassana"; "Đổi tên ngày" khi tự đặt tên. Khóa thiền cũng tắt được đánh số (anh chốt 15/12): bật thì từ Ngày 0, tắt thì tự đặt tên; ngày khai giảng vẫn giữ (dấu "Bắt đầu khóa").
5. **Chế độ mặc định quay vòng (`data/Plan.kt`):** `Plan.defaultDay` đã có `cycleIndex`; kiểm tra đúng với chương trình thường nhiều ngày. Thêm, xóa ngày thì ngày hôm nay không nhảy.
6. **Hôm nay:** hiện tên ngày của chương trình nhiều ngày; khóa thiền hiện ngày thật kèm số ngày (Q7).

- **Xong khi:** test migration (DB cũ mở được, đúng công tắc), test quay vòng 3 ngày, test đổi nhãn; giống mockup M5, M6, M7.

### Bước 7. Chuông kết hợp tính cả bộ (việc 19)

- **Làm gì:** trong `alarm/RingService.kt` thêm hàm cho biết vị trí và tổng thời lượng của cả bộ theo `Ext/Timeline` (đếm ngược đã dùng `tl.endMs`). Trong `ui/RingActivity.kt` (khoảng dòng 99 đến 135) thanh tua dùng tổng của cả bộ; tua vào khoảng lặng thì chờ đến phần sau; tua chỉ ảnh hưởng lần kêu này. Người dùng coi cả bộ như 1 file âm thanh: màn chuông hiện tên chuông, không ghi đang ở phần mấy hay khoảng lặng, thời gian là tổng cả bộ; tua vào khoảng lặng thì không phát gì nhưng thời gian vẫn chạy; tắt thanh thì số đếm ngược cũng là thời gian còn lại của cả bộ, gồm khoảng lặng (anh chốt 15/12).
- **Xong khi:** test: bộ 3 phần có khoảng lặng, tổng hiện đúng (ví dụ 1:12:00), tua vào khoảng lặng thì phát phần sau đúng giờ; giống mockup M8.

### Bước 8. Lịch khóa thiền (việc 23)

- **Làm gì:** trong `ui/ScheduleScreens.kt` bỏ Segmented Sắp tới / Đã qua. Cuối danh sách thêm dòng nhỏ "Khóa đã qua (n) ▾", bấm thì xổ ra; không có khóa đã qua thì ẩn. Khóa đã qua quá 6 tháng mới tự xóa (anh đổi ngày 15/12/2026, trước là 60 ngày; `Courses.kt` hàm `housekeeping`).
- **Xong khi:** giống mockup M9, test chụp màn hình xanh.

### Bước 9. Trang hướng dẫn dùng chung và Hướng dẫn sử dụng (mục 5 gốc, việc 21)

- **Làm gì:** một màn GuideScreen dùng chung cho cả hai trang. Nội dung theo mẫu: mở đầu, các bước đánh số, ví dụ, lưu ý; mỗi mục một màn. Mở từ Cài đặt; Quản trị có công tắc "Hiện Hướng dẫn sử dụng ở menu" (M10). Hộp "?" có link "Xem hướng dẫn đầy đủ" tới đúng mục.
- **Trình bày cho anh duyệt trước:** toàn bộ chữ của hướng dẫn.
- **Xong khi:** anh duyệt chữ, giống mockup M3, M10.

### Bước 10. Chế độ màn hình chính và hướng dẫn Quản trị (mục 3, 4 gốc, việc 1 đến 4)

- **Làm gì:** activity-alias HOME trong manifest; Home đưa về Hôm nay; Back không thoát; mở lại sau khi bật máy. Đang sửa dở mà bấm Home thì hiện "Chưa lưu thay đổi". Trong Quản trị (không mật khẩu): mở Cài đặt điện thoại, mở hộp chọn ứng dụng màn hình chính, nút "Thôi dùng làm màn hình chính". Không có danh sách ứng dụng, không dùng device-owner. Ghi lưu ý cử chỉ máy Xiaomi. Trang Hướng dẫn quản trị (mockup M3b, anh chốt 15/12): chỉ mở từ trong Quản trị (nút Hướng dẫn quản trị và link trong hộp ? của Quản trị); các mục quản trị không có trong Hướng dẫn sử dụng và ô tìm ở đó không tìm ra. Quan trọng nhất là cách cài app làm màn hình chính và cách thôi dùng (mockup M3c), đặt đầu mục lục. Các mục: Cài app làm màn hình chính, Thôi dùng app làm màn hình chính, Vào Quản trị, Mật khẩu và Hỏi mật khẩu, Việc cần mật khẩu, Màn hình chính hay Ghim màn hình, Các công tắc ở menu, Kênh phát và loa Bluetooth, Các bản tự sao lưu.
- **Trình bày cho anh duyệt trước:** toàn bộ chữ của Hướng dẫn quản trị.
- **Xong khi:** test Home về Hôm nay, test thoát chế độ, test Hướng dẫn sử dụng không có mục quản trị; giống mockup M3b; anh cài thử trên máy thật.

### Bước 11. Ảnh cho hướng dẫn (việc 5)

- **Làm gì:** lấy ảnh từ ScreenshotTest (Roborazzi), chỉ tiếng Việt, tối đa 8 ảnh, nén nhỏ, đặt vào trang hướng dẫn.
- **Xong khi:** APK không tăng quá nhiều, ảnh khớp giao diện mới.

### Bước 12. Phát hành v1.2

- **Làm gì:** tăng versionCode, versionName 1.2. Chạy toàn bộ test trên Actions. Viết `ban-giao/BAN-GIAO-v1.2.md` (sửa gì, thêm gì, migration, cách thử). Hỏi anh rồi mới đẩy. Chạy tay workflow tạo tag v1.2 bản thử, ghi chú tiếng Việt.
- **Xong khi:** anh tải APK từ Releases, cài đè lên 1.1a, dữ liệu cũ còn nguyên.

## Xung đột đã rà và cách xử lý

Em đã đối chiếu 23 việc với nhau và với mã nguồn hiện tại (nhánh sua-loi-v1.1a). Có 4 chỗ cần anh chốt (Q12 đến Q15); anh đã duyệt cả 4 theo đề xuất ngày 15/12/2026. Các chỗ còn lại đã có cách xử lý, AI làm tiếp cứ theo.

### Đã chốt theo đề xuất (anh duyệt 15/12)

| Số | Xung đột | Đề xuất |
| --- | --- | --- |
| Q12 | Việc 22 nói dòng dưới tên ở Hôm nay chỉ hiện ngày. Nhưng việc 15 đến 17 (nhiều ngày) và Q7 cần hiện ngày thứ mấy, ví dụ "Ngày 3 · Vipassana" | Vẫn bỏ chữ "Chế độ mặc định", nhưng chương trình nhiều ngày thì thêm tên ngày: "Thứ Ba 15/12 · Ngày 3 · Vipassana". Chương trình một ngày chỉ hiện ngày tháng |
| Q13 | Việc 21 cho nút "?" có link "Xem hướng dẫn đầy đủ". Nhưng Quản trị có công tắc ẩn Hướng dẫn sử dụng khỏi menu | Công tắc chỉ ẩn mục ở menu; link trong "?" vẫn mở được hướng dẫn |
| Q14 | Việc 11 bỏ giới hạn 7 bản sao lưu. Không giới hạn thì lâu ngày có thể đầy bộ nhớ máy | Không giới hạn số bản (vì chỉ lưu khi có thay đổi), Quản trị hiện tổng dung lượng các bản để anh tự xóa khi cần |
| Q15 | Việc 16 quay vòng ngày ở chế độ mặc định, nhưng chưa nói ngày nào là Ngày 1 | Hôm đặt chương trình làm mặc định là Ngày 1. Menu ngày có thêm "Hôm nay là ngày này" để đổi; mục này chỉ hiện khi chương trình đang là Chế độ mặc định (anh chốt 15/12) |

### Đã có cách xử lý (không cần hỏi)

1. **"Bảo vệ bằng mật khẩu" (việc 18) với quy tắc Quản trị không mật khẩu:** không đụng nhau. Quản trị vẫn mở bằng 10 lần chạm và sửa được mọi chương trình mà không hỏi. Mật khẩu chỉ hỏi người dùng thường khi họ sửa chương trình đã bật bảo vệ. Nếu Quản trị tắt "Hỏi mật khẩu" thì công tắc bảo vệ cũng không hỏi gì.
2. **Bỏ 2 quyền "Sửa chương trình" (Q6):** máy đang dùng còn lưu tên 2 quyền này trong cài đặt. Khi đọc phải bỏ qua tên không còn (kiểm tra `Act.parse` trong `data/Lock.kt`). Sửa luôn các test đang dùng `PROGRAM_EDIT` (`LockUiTest.kt`, `LockTest.kt`). Số quyền trong Quản trị đổi từ 15 xuống 13, mockup M1 vẽ theo số mới.
3. **Việc 20 (tên cũ ở Hôm nay) với chương trình nhiều ngày:** tên ở Hôm nay lấy từ chương trình gốc, tên ngày lấy từ ngày đang chạy. Sửa việc 20 ở Bước 1 trước, Bước 6 giữ nguyên cách lấy tên này.
4. **Việc 19 (tính cả bộ) với công tắc "Hiện thanh thời gian khi phát" tắt:** đếm ngược vẫn tính cả bộ, chỉ không hiện thanh. Bước 7 làm sau Bước 6 vì công tắc thay cho kiểu "thiền chung" cũ.
5. **Việc 22 sửa giao diện ở Bước 1 khi chưa có mockup:** tin nhắn kèm ảnh của anh ngày 15/12 là lời duyệt. Ở Bước 2 vẽ lại mockup Hôm nay theo đúng thay đổi này để mockup khớp với app.
6. **Việc 23 với quy tắc tự xóa khóa đã qua:** anh đổi ngày 15/12/2026 thành quá 6 tháng mới tự xóa (trước là 60 ngày), nên dòng "Khóa đã qua (n)" đếm các khóa trong 6 tháng gần nhất. Hướng dẫn ghi rõ điều này.
7. **Chế độ màn hình chính với Ghim màn hình:** không bật cùng lúc. Bật cái này thì app nhắc tắt cái kia; hướng dẫn nói khi nào dùng cái nào.
8. **Hai phiên cùng làm 1.2:** task "1.1a và 1.2" của phiên khác cũng có 1.2. Bước 0 hỏi anh phiên nào làm, phiên còn lại dừng phần 1.2.
9. **Bản 1.3 cần quyền INTERNET:** app hiện không có. Không thêm trong 1.2.

### Chỉnh kế hoạch sau khi rà

- **Bước 6 chia làm 2 lần đẩy:** 6a dữ liệu và migration (có test DB cũ mở được), 6b giao diện. Nếu migration lỗi thì phát hiện sớm, chưa đụng giao diện.
- **Thêm 2 bản thử giữa chừng (hỏi anh trước khi tạo):** v1.2-thu1 sau Bước 5 (sửa lỗi, chữ, Quản trị, sao lưu), v1.2-thu2 sau Bước 8 (nhiều ngày, chuông kết hợp, lịch). Anh cài thử thật trên máy trước khi làm hướng dẫn và ảnh, vì hướng dẫn phải tả giao diện đã ổn.
- **Bước 0 hỏi một lần cả Q1 đến Q15.**

## Mockup cần vẽ

Vẽ cùng kiểu với mockup 60 màn trên nhánh ban-giao. Mỗi mockup ghi số màn cũ nó thay (nếu có).

| Mã | Màn | Nội dung chính | Dùng ở bước |
| --- | --- | --- | --- |
| M1 | Quản trị | Khối "Mật khẩu" gộp, danh sách 13 quyền, khối chế độ màn hình chính, công tắc "Hiện Hướng dẫn sử dụng ở menu", dung lượng sao lưu | 4, 5, 10 |
| M2 | Cài đặt | Bỏ "Đổi mật khẩu quản trị", mục Hướng dẫn sử dụng | 4, 9 |
| M3 | Trang hướng dẫn | Mục lục, một mục mẫu: mở đầu, bước đánh số, ví dụ, lưu ý, ảnh | 9 |
| M3b | Hướng dẫn quản trị | Mục lục riêng, chỉ mở từ trong Quản trị (anh chốt 15/12) | 10 |
| M3c | Mục Cài app làm màn hình chính | Cài và thôi dùng, cả khi không thấy hộp chọn | 10 |
| M4 | Hộp "?" mới | Đoạn văn, gạch đầu dòng thụt lề treo, link "Xem hướng dẫn đầy đủ" | 3 |
| M5 | Tạo chương trình | 2 công tắc, ô "Dùng cho khóa thiền", ô "Đánh số ngày tự động" | 6 |
| M6 | Chi tiết chương trình nhiều ngày | Danh sách ngày, menu ngày (Thêm nhãn / Đổi nhãn / Xóa nhãn / Đổi tên ngày / Hôm nay là ngày này, mục cuối chỉ hiện khi là Chế độ mặc định) | 6 |
| M7 | Hôm nay | Dòng dưới tên chỉ ngày (một ngày) và có tên ngày (nhiều ngày), "Ngày cuối" | 1, 6 |
| M8 | Màn chuông đang kêu | Thanh thời gian tính tổng cả bộ gồm khoảng lặng, không ghi phần mấy | 7 |
| M9 | Lịch khóa thiền | Không thẻ, dòng "Khóa đã qua (3) ▾" đóng và mở | 8 |
| M10 | Menu ☰ | Mục Hướng dẫn sử dụng khi công tắc bật | 9 |
| M11 | Hộp "Chưa lưu thay đổi" | Lưu / Bỏ / Ở lại khi bấm Home | 10 |

## Bản đồ mã

Đường dẫn tính từ `app/src/main/java/vn/chuongthien/app/`.

| File | Chứa gì | Bước |
| --- | --- | --- |
| `data/Db.kt` | Room, bảng Program (isCourse, groupSit, dayCount, dayLabels, startIndex, runOf, forDay), migration | 6 |
| `data/Lock.kt` | Danh sách quyền `Act`, `Lock.ask`, `Act.parse`, `Act.editProgram` | 4, 6 |
| `data/Prefs.kt` | Cài đặt: `locked`, `askPassword`, công tắc hiện mục menu | 4, 9 |
| `data/Admin.kt` | Mở khóa 10 phút sau khi nhập đúng mật khẩu | 4 |
| `data/TodayEdit.kt` | `toToday` tạo bản sao hôm nay (gốc lỗi việc 20) | 1 |
| `data/Courses.kt` | `copyProgram`, xóa khóa đã qua quá 6 tháng (hàm `housekeeping`) | 1, 8 |
| `data/Plan.kt` | `defaultDay`, `cycleIndex`, `overrideOf` | 6 |
| `data/Backup.kt` | `Backup.auto`, giới hạn 7 bản | 5 |
| `alarm/RingService.kt` | `startRing`, `autoOffAt`, `progress()`, `seekTo` | 7 |
| `ui/RingActivity.kt` | Thanh tua (khoảng dòng 99 đến 135) | 7 |
| `ui/TodayScreen.kt` | Tên và dòng dưới tên (khoảng dòng 167 đến 177) | 1, 6 |
| `ui/ProgramScreens.kt` | `ProgramOps`, CreateProgramScreen, menu ngày (khoảng dòng 625) | 6 |
| `ui/ScheduleScreens.kt` | Lịch khóa thiền, Segmented 2 thẻ | 8 |
| `ui/AdminScreen.kt` | Trang Quản trị | 4, 5, 10 |
| `ui/SettingsScreens.kt` | Cài đặt, mục đổi mật khẩu | 4, 9 |
| `ui/Kit.kt` | `HelpButton` ("?"), thành phần dùng chung | 3, 9 |
| `ui/MainActivity.kt` | Điều hướng, Home, Back | 10 |
| `ui/OtherScreens.kt` | Màn phụ, màn cấp quyền | 3 |
| `ui/Guard.kt` | Hỏi mật khẩu trước thao tác bị khóa | 6 |
| `AndroidManifest.xml` | Thêm activity-alias HOME | 10 |
| `.github/workflows/build.yml` | Dựng APK, tạo release, secret `ADMIN_DEFAULT_PASSWORD` | 1, 12 |
| `app/src/test/...` | Test Robolectric, ScreenshotTest (Roborazzi), `LockUiTest.kt`, `LockTest.kt` | mọi bước |

Cách viết chữ: `tr("tiếng Việt", "English")` ngay trong mã. Ngày: `Lang.dayName(n)`, `Lang.shortDate(d)`.

## Bản 1.3 (chưa làm trong 1.2)

| Việc | Nội dung | Cần có trước |
| --- | --- | --- |
| 12 | Kho âm thanh trên mạng, tải về khi bấm, tên lấy từ tiêu đề trong file mp3 | Kho GitHub công khai riêng; kiểm tra quyền dùng các bản ghi; thêm quyền INTERNET; mockup |
| 13 | Nhóm âm thanh: Chuông / Bài tụng buổi sáng / Thiền chung / Tự thêm, nhóm trống thì ẩn | Mockup màn chọn âm thanh |
| 14 | File "chế độ mặc định chuẩn" trên mạng, nút tải trong Quản trị, nút xuất file trong Quản trị | Kho công khai ở việc 12; định dạng file giống sao lưu |
| 15 | Tự cập nhật app (anh yêu cầu 16/12/2026): kho công khai ở việc 12 giữ APK bản ổn định (chỉ bản chính thức, không đưa bản thử) và 1 file thông tin bản mới (số phiên bản, ghi chú, mã kiểm tra SHA-256). Cài đặt có dòng "Có bản mới · Cập nhật": bấm thì tải APK, kiểm tra mã, mở màn cài đặt của Android để người dùng bấm Cài đặt. | Kho công khai ở việc 12; APK đặt ở mục Release của kho công khai, không commit APK; workflow "Dựng APK" bản chính thức tự đưa APK lên đó (cần anh thêm secret token có quyền ghi kho công khai); thêm quyền cài ứng dụng (REQUEST_INSTALL_PACKAGES), lần đầu người dùng phải cho phép "Cài ứng dụng không rõ nguồn gốc"; cùng khóa ký để cài đè; mockup |

Bắt đầu 1.3 sau khi v1.2 chạy ổn trên máy anh và anh nói "bắt đầu" cho 1.3.
