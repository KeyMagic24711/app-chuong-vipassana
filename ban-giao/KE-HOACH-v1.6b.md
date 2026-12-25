# Kế hoạch bản 1.6b: chương trình chuông mẫu

Lập 25/12/2026, từ bản 1.6a (tag `v1.6a`, mã `12bd98e`, versionCode 147), nhánh `ban-1.4`.

**Trạng thái: CHỜ DUYỆT TẤT CẢ. Chưa code dòng nào.** Chủ dự án còn gửi thêm góp ý. Duyệt mục nào thì chỉ code mục đó; mục chưa duyệt không được làm kèm.

- Tài liệu đề xuất (phiên bản 7, bản không có khóa giải): nhánh `claude/de-xuat-chuong-trinh-chuong-mau`, file `ban-giao/CHUONG-TRINH-CHUONG-MAU.md`. Số mục 2.4, 7.1… bên dưới là số mục của tài liệu đó.
- Mẫu màn hình: **Mẫu 15**, 15 màn, xem [`ban-1.6b/mockup/README.md`](ban-1.6b/mockup/README.md).

---

## 1. Việc và trạng thái

| Mã | Việc | Cách làm | Mẫu | Trạng thái |
|---|---|---|---|---|
| A | 8 mẫu máy chuông, 6 mẫu máy thiền đường | Dữ liệu mới, đặt vào chỗ có sẵn | 15.12 | [ ] chờ duyệt |
| B | Mẫu có sẵn trong Tạo mẫu khóa (7.6) | Bổ sung | 15.12 | [ ] chờ duyệt |
| C | Tên chuông, tên mẫu, nhãn ngày có tiếng Anh (2.4) | Bổ sung | 15.14, 15.15 | [ ] chờ duyệt |
| D | "Departure day" thành "Last day" | Sửa một chữ | 15.15 | [ ] chờ duyệt |
| E | Chọn nhanh khóa 10 ngày (7.1) | Bổ sung | 15.1 đến 15.5 | [ ] chờ duyệt |
| F | Bài Mở đầu thiền chung, mã hóa (7.2) | Bổ sung | 15.13 | [ ] chờ duyệt |
| G | Ngày cuối về chuông ngày thường (7.3) | Bổ sung | 15.6, 15.10, 15.11 | [ ] chờ duyệt |
| H | Tự tính chuông thiền ngắn (7.5) | Bổ sung | 15.7, 15.8 | [ ] chờ duyệt |
| I | Giữ gom kiểu ngày khi Doha và giờ thiền ngắn khác nhau | Bổ sung, AI đề xuất | 15.9 | [ ] chờ duyệt |
| K | Chỉ tải nhạc của chương trình đang dùng | Sửa cách tính, AI đề xuất | không | [ ] chờ duyệt |
| L | Xếp khóa một lần cho hai máy (7.4) | Để bản sau | chưa vẽ | [ ] chờ duyệt |

Góp ý tiếp theo của chủ dự án ghi thêm vào đây, mã M trở đi.

## 2. Đã chốt, không hỏi lại

- Khóa 10 ngày mặc định phát Doha lúc 6:34 sau chuông ăn sáng, có nút tắt.
- Khóa 1 ngày bắt đầu 9:00, có thời thiền 13:30 (chuông 13:20).
- Chuông thiền ngắn tính theo độ dài pháp thoại từng ngày.
- Mọi mẫu đều sửa được, tên chuông có tiếng Việt và tiếng Anh.
- "Ngày về" tiếng Anh là "Last day".
- Mở đầu thiền chung là nhạc cloud đã mã hóa, nằm trong nhóm Group Sittings. Dùng đúng khóa đã có, không tạo khóa mới.
- Không ghi đè chương trình người dùng đang có.
- Chưa sửa `list.json` trên cloud khi chưa có bản app phát được file mã hóa.

Làm theo mẫu nhưng phải dễ sửa: độ dài pháp thoại khóa 10 ngày và 3 ngày, thời thiền 13:30 của khóa 1 ngày, các câu ở mục 6.

## 3. Cách làm từng mục

Đường dẫn tính từ `app/src/main/java/vn/chuongthien/app/`.

**A. Chương trình mẫu.** Để trong một file dữ liệu đóng gói cùng app, lấy từ phần 6 của tài liệu, có `phienBan`. Máy cài mới vẫn chỉ tạo sẵn 2 chương trình như bây giờ (Khóa 10 ngày, Ngày không có khóa thiền) nhưng theo nội dung mới; các mẫu còn lại lấy ở mục B. Tài liệu muốn cài mới tạo sẵn cả 8: AI đề nghị không làm vậy, vì danh sách dài và máy phải tải nhạc không dùng. **Bẫy:** `Db.kt` `MIGRATION_1_2` cũng gọi `Seed.course10`, nên giữ nguyên hàm cũ cho migration và viết hàm mới cho máy cài mới.

**B. Tạo mẫu khóa.** `ui/ProgramScreens.kt` `CreateProgramScreen` đã có "Bắt đầu từ". Thêm hai nhóm Máy chuông, Máy thiền đường. Trùng tên thì thêm "(2)" như `ProgramCopy.uniqueName`. Bell Remote dùng chung màn này nên có luôn.

**C, D. Tên hai thứ tiếng.** Dịch lúc hiện, dữ liệu vẫn lưu tiếng Việt. `Db.kt` `Program.label` và `shownLabel` mới dịch 2 tên chương trình và 3 nhãn; tên chuông chưa dịch. Bảng dịch lấy ở `banDich`, tách giờ ở cuối tên chuông, bỏ qua đuôi "(2)". Tên người dùng tự đặt giữ nguyên. Phải tra được hai chiều: hiện nay `ProgramOps.duplicate` và ô đổi tên lấy tên đã dịch, máy để tiếng Anh sẽ ghi tên tiếng Anh vào dữ liệu. "Departure day" ở `Db.kt` dòng 98.

**E. Chọn nhanh.**
- Chỗ hiện: màn Xếp khóa thiền (`ScheduleScreens.kt` `AddRunScreen`, `StartCourseScreen`); khung nhỏ ở Hôm nay từ Ngày 0 tới 13:40 Ngày 1; sau đó đổi Doha trong ⋮.
- Khóa chưa chạy: lưu lựa chọn vào lịch khóa, áp khi `Courses.ensureCopies` tạo bản riêng. Khóa đang chạy: sửa bản riêng. Không đụng mẫu gốc.
- Tắt Doha là đánh dấu tắt phần phát thêm của chuông, không xóa. Bật lại thì đủ như cũ.
- Mẫu tự khai nó có lựa chọn nào, app không dò theo tên khóa.
- Chuông liên quan đã bị sửa giờ hay bị xóa thì ẩn dòng chọn giờ. Khóa có mật khẩu hoặc Chống bấm nhầm thì hỏi như khi sửa chuông. Có Hoàn tác.
- Bật Doha lại sau 6:30: có từ sáng hôm sau, ghi rõ. Tắt lúc Doha đang phát: dừng Doha, không hỏi thêm.
- Thiếu bài Doha thì báo số bài và dung lượng, có Tải ngay.

**F. Mở đầu thiền chung.**
- Thông tin bài (đường dẫn, dung lượng, mã kiểm, 4:56) ghi trong app, nên **không cần sửa `list.json`** và app bản cũ không bị ảnh hưởng.
- Khóa giải: secret `OPEN_GS_KEY`, đưa vào lúc build như `ADMIN_DEFAULT_PASSWORD`, chỉ cho App chuông. Bell Remote chỉ hiện tên bài. Thiếu khóa thì ẩn bài.
- Tải bằng `data/Library.kt`. Phát ở `alarm/RingService.kt` `play`: giải trong bộ nhớ rồi đưa qua `MediaDataSource` (đã có cách làm tương tự ở `khoa/KhoaFile.kt`). Độ dài lấy từ thông tin ghi sẵn (`alarm/Maint.kt` `playableDuration`). Nghe thử trong Nhạc chuông cũng phải đi đường này.
- Thiếu bài hoặc giải lỗi thì bỏ qua, tụng sáng vẫn xong lúc 6:35, không đánh chuông thay.
- Không ghi bản đã giải ra máy. Không đưa khóa vào mã, log, tài liệu.

**G. Ngày cuối.** Thêm vào mẫu khóa ô "từ mấy giờ về chuông ngày thường". `data/Plan.kt` `of` đã chia được một ngày cho hai chương trình nên dùng lại. Khóa 10 ngày và nhạc thiền đường của khóa này để 8:00. Có khóa khác bắt đầu đúng ngày đó thì theo khóa đó. Khóa người dùng đang có: để trống, chạy như cũ.

**H. Thiền ngắn.** Màn Pháp thoại tối trong mẫu khóa: giờ bắt đầu, phút nghỉ, độ dài từng ngày; giờ chuông = bắt đầu + độ dài + nghỉ, làm tròn lên phút. Giờ trong tên chuông đổi theo. Chuông đã tự sửa giờ thì giữ, muốn tính lại phải bấm. Để trống độ dài thì không có chuông. **Bỏ nút "Pháp thoại bắt đầu lúc này"** của tài liệu: sau 19:05 chỉ còn một chuông, "Dời giờ các chuông còn lại" đang có làm đúng việc đó.

**I. Gom kiểu ngày.** Tài liệu ghi đúng là Ngày 1 đến 9 sẽ không gom được nữa, vì giờ thiền ngắn và bài Doha khác nhau: mẫu 13 ngày thành 13 dòng, mất tiện ích "sửa một lần đổi mọi ngày". Cách sửa: chuông phát thêm có kiểu "bài theo số ngày của khóa" (danh sách giống nhau ở mọi ngày), và `DayGroups.key` bỏ qua giờ của chuông do app tự tính. Còn 6 dòng. Kiểu "Mỗi ngày một bài" đang có không dùng thay được, vì mỗi ngày của khóa là một chuông riêng nên ngày nào cũng ra bài 1.

**K. Tải nhạc.** `Library.missingUsed` đang tính mọi chuông của mọi chương trình, nên chỉ cần tạo mẫu là máy tải (Doha khoảng 470 MB, nhạc thiền đường hơn 600 MB). Đổi thành: Chế độ mặc định, khóa đang chạy và khóa đã xếp lịch.

**L. Hai máy.** Để bản sau. Hai máy có khi tắt mạng lâu, gửi được máy này mà không được máy kia thì phải có màn báo và gửi lại. Bản 1.6b chưa làm gì cho mục này.

## 4. Ảnh hưởng tới dữ liệu và các máy

- **Cơ sở dữ liệu:** phiên bản 9 lên 10, chỉ thêm 2 cột chữ có giá trị mặc định rỗng: ở chương trình (ngày cuối, pháp thoại, lựa chọn) và ở lịch khóa (lựa chọn của khóa đó). "Bài theo số ngày" và "tắt phần phát thêm" nằm trong JSON của chuông. Không xóa, không đổi dữ liệu cũ.
- **Bản sao lưu:** gói số 9 lên 10. App mới đọc được gói 8 và 9. App cũ không đọc gói 10, báo cần cập nhật.
- **Bell Remote:** phải ra cùng lúc. Một bên 1.6b, một bên 1.6a thì sửa lịch từ xa báo cần cập nhật; đánh và dừng chuông vẫn chạy.
- **Máy đang dùng:** cài đè, giữ nguyên chương trình, lịch, nhạc. Muốn giờ mới thì tự tạo từ mẫu.
- **Worker và cloud:** không sửa.

## 5. Thứ tự làm khi được duyệt

1. Dữ liệu: file mẫu, migration 9→10, gói sao lưu 10, C, D, I, K. Có test nâng CSDL từ 1 lên 10.
2. B, G, H và màn mẫu khóa.
3. E.
4. F. Cần secret `OPEN_GS_KEY` có trước.
5. Hướng dẫn trong app (Việt, Anh), Kiểm thử đủ 5 việc và nâng cấp từ 1.6a, dựng 2 APK versionCode từ 148.

Test phải có: 14 mẫu, 445 chuông không trùng phút, không đè giờ; số ngày và Ngày 0 đúng; tụng sáng xong 6:35 kể cả thiếu bài mở đầu; khóa 1 ngày xếp được vào Ngày 11 khi có Doha; đổi 14:00 rồi đổi lại về đúng như cũ; tắt rồi bật Doha về đúng như cũ; giờ thiền ngắn khớp bảng của tài liệu; mọi tên trong mẫu có tiếng Anh; đổi ngôn ngữ không ghi tên dịch vào dữ liệu; tạo mẫu không tự tải nhạc.

Dữ liệu phần 6 của tài liệu đã được kiểm bằng máy ngày 25/12/2026: 445 chuông, không trùng, không đè, giờ thiền ngắn khớp công thức, đủ bản dịch.

## 6. Câu còn mở

Chưa trả lời thì làm theo cột phải. Các câu này chỉ là số liệu trong mẫu, sửa sau được.

| Câu | Đang chọn |
|---|---|
| Pháp thoại khóa 10 ngày: bản nào, dài bao nhiêu | Bản tiếng Việt 2012, độ dài ước tính |
| Pháp thoại khóa 3 ngày và khóa tự tu | Bản tiếng Việt 9/2020, dùng chung |
| Satipatthana Ngày 3, thiền chung chiều 14:00 hay 14:30 | 14:00 |
| Satipatthana Ngày 6, 7 có thiền ngắn không | Có, 20:50 và 20:55 |
| Khóa trẻ em bắt đầu 9:00 hay 10:00 | 9:00 |
| Ngày 10 có chuông 9:05 và 12:50 không | Có |
| Doha cho khóa 3 ngày và Satipatthana | Không |
| Ngày thường 13:20 đánh 3 hay 9 tiếng | 3 tiếng |

## 7. Chỗ tài liệu lệch với code hiện tại

Tài liệu viết theo `e1f81d3`. So với `12bd98e`:

- "Kết hợp" nhiều phần không còn tạo mới; thay bằng Phát thêm bài (`ui/ExtraSong.kt`). Chuông "3 tiếng + Doha" và chuông sáng thiền đường sửa được bằng màn này.
- Chuông thiền chung của thiền đường (bản thân nhạc chuông đổi theo ngày) vẫn kêu và sửa được bằng khung cũ, nhưng người dùng không tự tạo mới được.
- Công tắc Bảo vệ bằng mật khẩu chỉ còn hiện ở máy đang dùng mật khẩu cũ; máy mới dùng Chống bấm nhầm.
- Bảng 4.9 (file hướng dẫn từng khóa) thuộc phần giữ kín, không đưa vào mẫu, hướng dẫn hay ghi chú phát hành.

## 8. Khóa giải

Máy AI không xem được danh sách secret (proxy chặn, HTTP 403), nên chưa biết `OPEN_GS_KEY` đã có chưa và không thêm hộ được. Chủ dự án tự thêm: Settings › Secrets and variables › Actions › New repository secret. Đã có thì để nguyên.

Tuyệt đối không commit bản tài liệu có khóa, không ghi khóa vào mã, tài liệu, log hay sổ bàn giao.
