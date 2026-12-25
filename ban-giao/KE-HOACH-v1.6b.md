# Kế hoạch bản 1.6b: chương trình chuông mẫu

Lập 25/12/2026, từ bản 1.6a (tag `v1.6a`, mã `12bd98e`, versionCode 147), nhánh `ban-1.4`.

**Trạng thái: CHỜ DUYỆT TẤT CẢ. Chưa code dòng nào.** Chủ dự án còn gửi thêm góp ý. Duyệt mục nào thì chỉ code mục đó; mục chưa duyệt không được làm kèm.

- Tài liệu đề xuất (phiên bản 7, bản không có khóa giải): nhánh `claude/de-xuat-chuong-trinh-chuong-mau`, file `ban-giao/CHUONG-TRINH-CHUONG-MAU.md`. Số mục 2.4, 7.1… bên dưới là số mục của tài liệu đó.
- Mẫu màn hình: **Mẫu 16**, 14 màn (thay Mẫu 15), **Mẫu 17**, 3 màn Sửa chuông, **Mẫu 18**, 4 màn nhóm ngày, **Mẫu 19**, 5 màn mẫu khóa bản gọn, và **Mẫu 21**, 3 màn gõ ngày khi xếp khóa (thay Mẫu 20), **Mẫu 22**, 6 màn tự nhóm ngày và sửa chuông nhiều ngày, **Mẫu 23**, icon nốt nhạc, **Mẫu 24**, khung báo áp dụng và bắt đầu từ Ngày 0, **Mẫu 25**, xem PIN trong Quản trị, **Mẫu 26**, Khóa ngắn ngày trong Bell Remote, **Mẫu 27**, lịch của Khóa ngắn ngày, **Mẫu 28**, màn chạy của Khóa ngắn ngày (thay 27.6 và 27.9), xem [`ban-1.6b/mockup/README.md`](ban-1.6b/mockup/README.md).

---

## 1. Việc và trạng thái

| Mã | Việc | Cách làm | Mẫu | Trạng thái |
|---|---|---|---|---|
| A | 9 mẫu có sẵn: 8 mẫu chuông và Nhạc thiền chung | Dữ liệu mới | 19.2 | [ ] chờ duyệt |
| B | Mẫu có sẵn ẩn ở cuối danh sách, bấm Tải về; Tạo mẫu khóa chỉ còn 3 mục | Bổ sung, bớt | 19.1 đến 19.3 | [ ] chờ duyệt |
| C | Tên chuông, tên mẫu, nhãn ngày có tiếng Anh (2.4) | Bổ sung | 16.13, 16.14 | [ ] chờ duyệt |
| D | "Departure day" thành "Last day" | Sửa một chữ | 16.14 | [ ] chờ duyệt |
| E | Chọn nhanh khóa 10 ngày (7.1) | Bổ sung | 16.1 đến 16.5 | [ ] chờ duyệt |
| F | Bài Mở đầu thiền chung, mã hóa (7.2) | Bổ sung | 16.12 | [ ] chờ duyệt |
| G | Ngày cuối về chuông ngày thường (7.3) | Bổ sung | 19.4, 16.9, 16.10 | [ ] chờ duyệt |
| H | Tự tính chuông thiền ngắn (7.5) | Bỏ, giờ ghi sẵn trong mẫu | không | KHÔNG LÀM |
| I | Giữ gom kiểu ngày khi Doha và giờ thiền ngắn khác nhau; app tự nhóm, Ngày 1 để riêng; Nhóm ngày nằm trong ⋮ | Bổ sung | 22.1 đến 22.3, 18.4, 16.8 | [ ] chờ duyệt |
| K | Chỉ tải nhạc của chương trình đang dùng | Sửa cách tính, AI đề xuất | không | [ ] chờ duyệt |
| L | Xếp khóa một lần cho hai máy (7.4) | Bỏ, vì không còn tách máy chuông và máy thiền đường | không | KHÔNG LÀM |
| M | Đặt giờ kết thúc cho nhạc chuông, hai bài trong một chuông | Bổ sung | 17.1 đến 17.3 | [ ] chờ duyệt |
| N | Bỏ Dời giờ ở App chuông; Bell Remote chỉ lùi chuông kế tiếp | Bớt | chưa vẽ | [ ] chờ duyệt |
| P | Bỏ khung cộng trừ ngày, chuyển vào ⋮ | Bớt | 19.4, 19.5 | [ ] chờ duyệt |
| Q | Lịch chỉ tô đậm từ Ngày 0; gõ được ngày nhập khóa, có năm | Sửa cái đang có | 21.1 đến 21.3 | [ ] chờ duyệt |
| R | Sửa chuông ở Hôm nay: bấm Lưu thì hỏi đổi cho ngày nào, chỉ đổi khóa đang chạy | Sửa cái đang có | 22.4 đến 22.6 | [ ] chờ duyệt |
| S | Đổi icon nhạc hình sóng âm thành nốt nhạc | Sửa cái đang có | 23.1 đến 23.5 | [ ] chờ chọn kiểu |
| T | Khóa bắt đầu từ Ngày 0; ngày chuẩn bị để trống thì chuông ngày thường vẫn kêu | Sửa cái đang có | 24.4, 24.5 | [ ] chờ duyệt |
| U | Khung "Áp dụng cho khóa đang chạy": có sửa mẫu mới hiện, chữ ngắn, nút nằm dưới | Sửa cái đang có | 24.1 đến 24.3 | [ ] chờ duyệt |
| V | Quản trị › Mã PIN: xem được PIN đang dùng | Bổ sung | 25.1 đến 25.3 | [ ] chờ duyệt |
| X | Bell Remote đang là máy chủ thì giữ chữ Cài đặt 7 giây là vào, không cần tự cấp quyền | Sửa cái đang có | không đổi màn | [ ] chờ duyệt |
| Y | Đặt tên "Khóa ngắn ngày"; Bell Remote đã kích hoạt có mục này, ẩn trong Xem thêm ở Cài đặt | Bổ sung | 26.1 đến 26.4 | [ ] chờ duyệt (tên đã chốt) |
| Z | Bắt đầu khóa thì app khóa ở màn phát; mở lại app vẫn ở đó; Kết thúc khóa chỉ có trong ⋮ | Sửa cái đang có | 27.7, 28.9 | [ ] chờ duyệt |
| AA | Lịch của Khóa ngắn ngày dùng kiểu danh sách chuông của ngày; chỉ đặt giờ và chọn bài; phần Bài của khóa xổ ra để tải bài thiếu | Sửa cái đang có | 27.1 đến 27.5, 27.8 | [ ] chờ duyệt |
| AB | Màn đang phát có nút chuyển khung ngang để dễ tua | Bổ sung | 28.10 | [ ] chờ duyệt |
| AC | Màn chạy khóa: báo bài đang tới lượt, bài tiếp theo, giờ bấm phát; phát xong hay lỡ dừng vẫn phát lại được, không chuyển bài ngay; Tự động thì tự kêu như chuông | Sửa cái đang có | 28.1 đến 28.6, 28.8 | [ ] chờ duyệt |
| AD | Bắt đầu khóa là vào nền tối, nút và thanh tua nổi rõ | Sửa cái đang có | 28.1 đến 28.10 | [ ] chờ duyệt |
| AE | Khung ghi tên bài, tên file; chạm vào để đổi sang bài khác | Bổ sung | 28.3, 28.7 | [ ] chờ duyệt |
| AF | Thanh kéo nằm trên nút phát, lúc nào cũng có; kéo tới đoạn cần rồi bấm phát | Sửa cái đang có | 28.1 đến 28.6 | [ ] chờ duyệt |

Góp ý tiếp theo của chủ dự án ghi thêm vào đây, mã AG trở đi.

## 2. Đã chốt, không hỏi lại

- Khóa 10 ngày mặc định phát Doha lúc 6:34 sau chuông ăn sáng, có nút tắt.
- Khóa 1 ngày bắt đầu 9:00, có thời thiền 13:30 (chuông 13:20).
- Chuông thiền ngắn mỗi ngày một giờ, tính sẵn theo độ dài pháp thoại rồi ghi vào mẫu. App không có tính năng tự tính.
- Mọi mẫu đều sửa được, tên chuông có tiếng Việt và tiếng Anh.
- "Ngày về" tiếng Anh là "Last day".
- Mở đầu thiền chung là nhạc cloud đã mã hóa, nằm trong nhóm Group Sittings. Dùng đúng khóa đã có, không tạo khóa mới.
- Không ghi đè chương trình người dùng đang có.
- Chưa sửa `list.json` trên cloud khi chưa có bản app phát được file mã hóa.

Làm theo mẫu nhưng phải dễ sửa: độ dài pháp thoại khóa 10 ngày và 3 ngày, thời thiền 13:30 của khóa 1 ngày, các câu ở mục 6.

## 3. Cách làm từng mục

Đường dẫn tính từ `app/src/main/java/vn/chuongthien/app/`.

**A. Chương trình mẫu.** Để trong một file dữ liệu đóng gói cùng app, lấy từ phần 6 của tài liệu, có `phienBan`. Lấy 8 mẫu máy chuông và mẫu Nhạc thiền đường (đổi tên thành Nhạc thiền chung); bỏ 5 mẫu nhạc theo từng khóa, theo góp ý ở mục B. Máy cài mới vẫn chỉ tạo sẵn 2 chương trình như bây giờ (Khóa 10 ngày, Ngày không có khóa thiền) nhưng theo nội dung mới; các mẫu còn lại lấy ở mục B. Tài liệu muốn cài mới tạo sẵn cả 8: AI đề nghị không làm vậy, vì danh sách dài và máy phải tải nhạc không dùng. **Bẫy:** `Db.kt` `MIGRATION_1_2` cũng gọi `Seed.course10`, nên giữ nguyên hàm cũ cho migration và viết hàm mới cho máy cài mới.

**B. Mẫu có sẵn và Tạo mẫu khóa.** Chủ dự án góp ý ngày 25/12/2026 (nguyên văn): "Mẫu có sẵn thì có thể cài vào máy nhwung và cái đỏ wor trong mục ẩn đi bấm xổ mưới ra rồi chọn tải về mẫu kháo. Nhạc thì chỉ cò thiền chung thôi. CHứ không có nạc kháo trẻ em hay , gì kahcs cả. cũng khoogn cần atchs riêng là máy thiên đường ah máy chuông gì cả." và "Với tọa mẫu kháo thì đâu cần nheieuf mục chọn vậy nếu nwguofi ta tạo giống thì nwguoif ta coppy nagyf từ bên ngoài để tạ bản sai rồi. Càn mẫu kahos thì tạ thôi chứ chọn niều quá." Làm như sau, trong `ui/ProgramScreens.kt`:
- `ProgramsScreen`: thêm dòng "Mẫu có sẵn · 9 mẫu" ở cuối danh sách, mặc định ẩn, bấm Hiện mới xổ ra. Một danh sách, không chia nhóm. Mỗi mẫu có nút Tải về, bấm là thêm vào danh sách, có Hoàn tác. Mẫu nằm sẵn trong app nên không cần mạng; nhạc chỉ tải khi mẫu được dùng (mục K). Trùng tên thì thêm "(2)" như `ProgramCopy.uniqueName`.
- `CreateProgramScreen`: chỉ còn tên, số ngày và Dùng cho khóa thiền. Bỏ phần "Bắt đầu từ". Đánh số ngày tự động (mặc định bật) và Hiện thanh thời gian khi phát (mặc định tắt) chỉnh trong ⋮ của mẫu, đã có sẵn ở đó. Muốn chép mẫu cũ thì dùng ⋮ › Tạo bản sao chương trình, cũng đã có.
- Bell Remote dùng chung hai màn này nên có luôn.

**P. Khung cộng trừ ngày.** Góp ý (nguyên văn): "khoogn cần thiết ở màn các nagyf của kháo thiwenf có cái coongjt rừ thêm nagyf như vậy vì rất ít dùng". Bỏ khung −1/+1 ở đầu màn mẫu khóa, chuyển vào ⋮ › Thêm, bớt ngày. Cách thêm, bớt ngày và Hoàn tác giữ nguyên.

**Q. Chọn ngày khi xếp khóa.** Góp ý ngày 25/12/2026 (nguyên văn): "với chọn lịch kháo thiền thì chỉ cần chọn nagyf không tjhooi chứ nagyf -1 tức cac nagyf trức đó sẽ khoogn hiện đậm ở bảng lịch nhé . Vối liệu gõ nagyf thì ẽ nhanh hơn chọn nagyf theo hình lịch không?". Lịch tháng đã có từ bản 1.6a (`ui/CoursesScreen.kt` `MonthCalendar`). Làm như sau:
- Dải đậm trên lịch tính từ Ngày 0 (`Info.zero`) tới ngày cuối, ở cả màn Lịch và màn Xếp khóa. Dòng của khóa trong danh sách cũng ghi từ Ngày 0. Chạm vào Ngày -1 thì coi như ngày trống.
- Ngày -1 vẫn kêu chuông như cũ và vẫn được tính khi kiểm tra trùng khóa. Màn Xếp khóa giữ dòng "Bắt đầu chuông: … (Ngày -1)". Lịch nhắc trước khi khóa bắt đầu không đổi.
- Ô Ngày nhập khóa thành ô gõ số, **bắt buộc có năm**. Chủ dự án (nguyên văn): "nhập nagyf thì pahir nhập cả năm chuwsw nhiws lcus đang trong 2 năm kahcs nhâu thì sao". Nhận `06012027`, `060127`, `6/1/2027`. Gõ liền thì app tự thêm dấu gạch; rời ô thì viết lại đủ `06/01/2027`. App không tự đoán năm: thiếu năm thì báo "Gõ thêm năm" và không cho lưu; đang gõ dở `06/01/20` cũng tính là thiếu năm. Ngày không có thật thì báo.
- Dưới ô hiện thứ, ngày đủ năm và ngày xong khóa; lịch nhảy theo. Ngày bắt đầu, ngày xong ở màn này và ở danh sách khóa đều ghi đủ năm, ví dụ 28/12/2026 → 08/01/2027 (hiện `CourseRow` dùng `Courses.dm`, không có năm).
- Chạm một ngày trên lịch vẫn được, ô ngày đổi theo. Bỏ hộp lịch thứ hai (`DatePickerDialog`) đang mở ra khi chạm ô ngày.
- Bell Remote dùng chung màn này. Không đổi cơ sở dữ liệu, bản sao lưu.
- Test: gõ `06012027`, `060127`, `6/1/2027`, `0601`, `06/01/20`, `290228`, `29022027`, chữ, ngày đã qua; khóa bắc qua hai năm; Ngày -1 không tô nhưng vẫn báo trùng với khóa khác; khóa không có Ngày -1 hiện như cũ.

**R. Sửa chuông ở Hôm nay.** Góp ý ngày 25/12/2026 (nguyên văn): "RỒi lúc sủa ở home này thì nên hỏi là sảu cả cho cá nagyf ... không kieervaayj thì chỉ áp dụng cho kháo đang chyaj thôi nhé". Bản 1.6a có hàng "Đổi cho: Chỉ ngày này / Đến hết khóa / Cả khóa sau" ngay trên nút Lưu (`ui/EditBellScreen.kt`, `data/DayOps.kt` `BellScope`). Làm như sau:
- Bỏ hàng đó. Bấm Lưu thì hỏi "Đổi cho ngày nào?", hai lựa chọn: "Chỉ Ngày 5" và "Cả Ngày 5–10". Bảng ghi rõ số ngày thật.
- Các ngày được kể là từ hôm nay trở đi trong khóa đang chạy, có đúng chuông này (cùng giờ, cùng tên, như `BellScope.twin`). Ngày đã qua không đổi. Chỉ còn một ngày có chuông này, ví dụ thiền ngắn cuối ngày, thì lưu luôn, không hỏi.
- Xóa chuông cũng hỏi như vậy. Thêm chuông mới thì kể các ngày cùng kiểu với hôm nay. Công tắc bật tắt giữ như bây giờ, chỉ hôm nay.
- Chỉ đổi bản riêng của khóa đang chạy. Bỏ lựa chọn "Cả khóa sau"; muốn đổi các khóa sau thì sửa ở Khóa thiền › Mẫu khóa.
- Ngày không có khóa: hỏi "Chỉ hôm nay" hay "Mọi ngày thường", như hai lựa chọn đang có.
- Bài Doha của từng ngày giữ nguyên khi chỉ đổi giờ. Trùng phút với chuông khác thì bỏ qua ngày đó và báo như hiện nay. Có Hoàn tác.
- Bell Remote dùng chung màn này. Máy vẫn hiểu lệnh cũ từ Bell Remote 1.6a. Không đổi cơ sở dữ liệu, bản sao lưu.
- Test: sửa ở Ngày 5 chọn Ngày 5–10 thì Ngày 1–4 và mẫu khóa không đổi; chuông chỉ có một ngày thì không hỏi; xóa, hoàn tác về đúng như cũ.

**S. Icon nhạc.** Góp ý ngày 25/12/2026: icon nhạc hình sóng âm không đẹp, muốn nốt nhạc. Icon khai báo một chỗ, `ui/Ico.kt` `Music`, dùng ở nút Phát thêm bài, Cài đặt › Nhạc chuông, Chọn file khác, Bài ghép thêm, các ô báo tải nhạc; đổi nét vẽ là mọi nơi đổi theo, cả Bell Remote. Ba kiểu ở Mẫu 23: một nốt (23.1), hai nốt nối nhau (23.2, đề xuất), nốt có dấu cộng chỉ cho nút Thêm bài 2 (23.3). Không đổi dữ liệu.

**T. Khóa bắt đầu từ Ngày 0.** Góp ý ngày 25/12/2026: bấm bắt đầu hôm nay thì bắt đầu ở Ngày 0, là ngày được đánh dấu Ngày bắt đầu khóa trong mẫu, không phải Ngày -1. Đối chiếu mã 1.6a: `StartCourseScreen` đã chọn sẵn Ngày 0; nhưng Xếp khóa thiền (`AddRunScreen`) chọn sẵn ngày nhập khóa là ngày mai, nên với mẫu có Ngày -1 thì hôm nay thành Ngày -1 và hiện "Đang chạy". Ngày -1 trống chuông thì `Plan.of` vẫn cho khóa phủ trọn ngày, nên cả ngày im lặng. Làm như sau:
- Bắt đầu khóa hôm nay: luôn chọn sẵn Ngày 0; "Chọn ngày khác của khóa" chỉ có từ Ngày 0 trở đi.
- Xếp lịch trước: các ngày trước Ngày 0 không tính là khóa đang chạy, không có nhãn Đang chạy, không tô đậm ở lịch (mục Q).
- Ngày trước Ngày 0 có chuông (như Ngày -1 của mẫu 10 ngày) thì hôm đó vẫn kêu theo chuông chuẩn bị. Không có chuông thì chạy chuông ngày thường.
- Không đổi cơ sở dữ liệu. Khóa đã xếp trên máy đang dùng theo luôn cách mới.
- Test: Ngày -1 trống thì `Plan.of` trả về ngày thường; có chuông thì trả về Ngày -1; bắt đầu hôm nay ra Ngày 0 với mẫu có và không có Ngày -1.

**U. Khung áp dụng cho khóa đang chạy.** Góp ý ngày 25/12/2026: khung hiện suốt và quá dài, có thay đổi mới hiện, nút Áp dụng đặt bên dưới chữ. Bản 1.6a: `RunningCourseCard` (`ui/ProgramScreens.kt`) luôn hiện khi có khóa chạy bằng mẫu này, `InfoCard` xếp nút cạnh chữ nên chữ bị ép thành cột hẹp. Làm như sau:
- Chỉ hiện khi mẫu đã sửa sau lúc khóa bắt đầu, hoặc sau lần áp dụng gần nhất, ở những ngày còn áp dụng được (`Courses.applyRange`). Sửa ở Hôm nay không làm khung hiện, vì đó là sửa bản riêng của khóa.
- Cách biết: lưu dấu nội dung chuông của mẫu trong Prefs theo từng khóa, so với hiện tại. Không đổi cơ sở dữ liệu. Máy đang chạy khóa lúc nâng cấp thì lấy mẫu lúc đó làm mốc.
- Chữ: "Bạn vừa sửa mẫu này. Khóa đang chạy vẫn dùng chuông cũ.", nút rộng hết khung ở dưới, dấu X để bỏ qua; lần sửa sau lại hiện. Áp dụng vẫn từ ngày mai như hiện nay, bảng hỏi lại ghi rõ từ ngày nào đến ngày nào.
- `InfoCard` ở các màn khác có nút dài thì cũng cho nút xuống dưới chữ.
- Khung "Ngày bắt đầu khóa" thu lại thành nhãn "Bắt đầu" ở dòng Ngày 0. Đổi ngày bắt đầu vẫn ở ⋮ của từng ngày.

**V. Xem PIN đang dùng.** Góp ý ngày 25/12/2026: trong Quản trị cần xem được PIN hiện tại, không chỉ đổi PIN. Bản 1.6a chỉ lưu dạng băm (`data/Pin.kt`, `Prefs.pinHash`) nên không đọc lại được. Làm như mật khẩu cũ (`data/Admin.kt` `adminEnc`):
- `Pin.set` cất thêm một bản mã hóa bằng khóa trong Android Keystore của máy. Màn Mã PIN hiện 4 chấm, bấm con mắt mới hiện số; rời màn thì ẩn lại.
- PIN đặt từ 1.6a: nhập đúng một lần ở bất kỳ đâu thì cất bản xem lại. Chưa nhập thì màn Mã PIN có nút "Nhập PIN đang dùng".
- `Pin.clear` xóa cả bản mã hóa. Không đưa PIN vào bản sao lưu, Bell Remote, Lịch sử hay log. Không đổi cơ sở dữ liệu.
- Vào Quản trị vẫn chỉ chạm 10 lần dòng Phiên bản, không hỏi mật khẩu. Người vào được đây vốn đã bỏ hay đặt lại được PIN.
- Test: đặt rồi xem đúng số; PIN cũ chưa có bản mã hóa thì không hiện số sai; bỏ PIN thì mất cả hai; bản sao lưu không có PIN.

**X. Máy chủ luôn vào được.** Góp ý ngày 25/12/2026 (nguyên văn): "Máy chủ thì luôn ấn cài đặt 7 s để vao đưuọc chứ nhỉ". Bản 1.6a: quyền tính theo `k_quyen` cho từng app, máy chủ không được tính riêng (`cloudflare/worker/src/khoa.js` `stateOf`), nên Bell Remote của máy chủ cũng phải tự cấp và nhập mã kích hoạt. Làm như sau:
- `Khoa.hello` ở Bell Remote gửi kèm danh tính đăng ký điều khiển từ xa. Worker xác thực danh tính đó và so với `masterId`; đúng là máy chủ thì trả trạng thái đã kích hoạt với mọi khóa đã có bài. Không tin cờ `master` do app tự báo.
- Tải bài và lưu lịch riêng cũng kiểm quyền theo cách trên.
- Bỏ quyền chủ, hoặc máy khác thành máy chủ, thì máy cũ mất quyền này như khi bị thu hồi. Quyền đã cấp riêng thì giữ.
- Chỉ áp dụng cho Bell Remote. App chuông, kể cả trên cùng điện thoại, vẫn cấp riêng và vẫn hỏi mật khẩu vào.
- Worker phải nhận được cả app 1.6a (không gửi danh tính thì chạy như cũ). Triển khai Worker trước khi ra app, giữ mọi binding.
- Test: máy chủ vào được khi chưa cấp; app khác tự báo là máy chủ thì bị từ chối; mất quyền chủ thì hết vào.

**Y. Khóa ngắn ngày.** Tên chủ dự án đã chọn ngày 25/12/2026, tiếng Anh "Short courses", thay cho "Hướng dẫn thiền". Chỗ đặt (nguyên văn): "pahanf này thì ở menu hay chỗ nào phù hợp ấy nó cũng ẩn đi xổ ra mưới thấy". Làm như sau:
- `RemoteSettingsScreen`: nhóm Khác có thêm dòng "Xem thêm" ở cuối, bấm mới xổ ra mục "Khóa ngắn ngày". Rời màn Cài đặt là tự thu lại. Bấm mục này vào thẳng như giữ chữ Cài đặt 7 giây (`Khoa.knock`).
- Dòng "Xem thêm" chỉ có khi app đã kích hoạt, hoặc đang là máy chủ (mục X). App chưa được cấp thì màn Cài đặt như cũ, không có dấu hiệu gì. Bị thu hồi thì dòng này mất.
- Giữ chữ Cài đặt 7 giây vẫn dùng được; lần đầu nhập mã kích hoạt vẫn vào bằng cách này.
- `TwoView` có tiêu đề "Khóa ngắn ngày" và câu "Hôm nay dùng khóa nào?".
- Phần chủ đổi chữ: "Quyền dùng khóa ngắn ngày", "App được dùng khóa ngắn ngày". Chưa đổi tên trong mã, đường Worker và bảng D1.
- App chuông: đề xuất giữ như cũ, không có mục, giữ 7 giây rồi nhập mật khẩu vào. Chờ chủ dự án trả lời.
- Test: chưa cấp thì không có "Xem thêm" và không có chữ "Khóa ngắn ngày"; kích hoạt thì có và mặc định thu gọn; thu hồi thì mất.

**Z. Giữ màn khóa đang chạy.** Góp ý ngày 25/12/2026 (nguyên văn): "neus bắt đàu kahos thiền rồi thì trử khi kết thúc kháo thiền không thù thoát app ra khi vào lại thì vẫn ở ggiao diện cảu kháo nagawns nagyf này nhé". Bản 1.6a: `KhoaRun` đã lưu buổi đang chạy, nhưng `KhoaHost` luôn mở màn thường nên phải giữ 7 giây và nhập mật khẩu lại. Làm như sau:
- `KhoaHost`: lúc mở app hoặc quay lại app, `KhoaRun.restore` có buổi đang chạy thì mở thẳng màn khóa, không hỏi mật khẩu vào. Khóa Bell Remote bằng mật mã, vân tay vẫn hỏi trước.
- Góp ý thêm (nguyên văn): "nhớ nhé bát đàu kháo thiền thì sẽ sẽ kahos app ở giao diện pahts kháo như vậy" và "Dừng kahos pahir chọn ở ba chám deer khoogn chnj nhầm bên ngoài".
- Cả hai app: đang chạy thì không có nút Thoát, nút Quay lại của máy chỉ đưa app xuống nền. Muốn dùng phần khác của Bell Remote (đánh chuông cho máy khác) thì phải kết thúc khóa trước.
- Kết thúc khóa nằm trong ⋮, tách riêng, bấm rồi còn hỏi lại. Màn ngoài, khung ngang và màn Hết bài hôm nay không có nút này. Đổi Tự bấm, Tự động và đổi nền sáng, tối cũng chuyển vào ⋮.
- Hết khi bấm Kết thúc khóa, sang hôm sau, hoặc bị thu hồi quyền. Bài đang phát dở lúc app bị tắt hẳn thì mở lại ở trạng thái tạm dừng, đúng chỗ cũ, như bản 1.6a.
- Test: bắt đầu rồi tạo lại màn thì vào thẳng; kết thúc thì về màn thường; qua 0:00 thì về màn thường; chưa bắt đầu thì App chuông vẫn hỏi mật khẩu.

**AA. Lịch của Khóa ngắn ngày.** Góp ý (nguyên văn): "cái thiết kế chuống kahso thwnf thì nên gióng như giao diện thiết kế kiểu caaif chuông cảu nagyf áy chứ giao diện mưới kacs quá . Sẽ có set giwof và chọn chuông thôi". Làm như sau:
- Gộp `ChooseView` và `ListView` thành một màn: khối chuông có giờ, tên bài, độ dài, công tắc, nút + tròn, dùng lại thành phần của danh sách chuông trong ngày. Khóa nhiều ngày vẫn đổi ngày bằng mũi tên như cũ.
- Bảng Sửa chuông: −5, −1, +1, +5, chọn bài, Nghe thử, Xóa chuông, Lưu. Giờ chồng lên bài khác thì báo một dòng, vẫn lưu được.
- Bỏ: Các bài sau dời theo, Riêng bài này (Tự bấm, Tự động), Dời còn lại +5, Dời cho vừa. Đổi giờ bắt đầu cả khóa và Đặt về lịch mặc định chuyển vào ⋮.
- Tự bấm hay Tự động chọn ở bảng Bắt đầu khóa thiền; đang chạy vẫn đổi được như cũ.
- Công tắc tắt một bài: lưu trên máy cùng chỗ với cách phát riêng từng bài (`m-<khóa>`), không đổi Worker. Bài tắt thì bỏ qua khi chạy.
- Dòng "Bài của khóa" ở cuối danh sách, mặc định thu gọn. Thiếu bài thì ghi "thiếu N bài", xổ ra có nút Tải về từng bài; bảng Chọn bài cũng có nút này. Lần đầu vào khóa app vẫn tự tải đủ (`LoadView`), phần này phòng khi lỗi. Còn thiếu bài đang dùng trong lịch thì chưa bắt đầu được.
- Màn soạn khóa của app chủ (`CoursePage`) dùng chung khối và bảng này.
- Test: thêm, sửa, xóa, hoàn tác, tắt một bài; xóa file bài thì báo thiếu và tải lại được; lịch đã sửa ở bản 1.6a đọc đúng.

**AB. Khung ngang.** Góp ý (nguyên văn): "Có thể xoay nga lúc giao dienj đang pahts kháo thiền đẻ dễ tia nhé sẽ có nút chuển khung ngang". Màn đang phát có nút xoay ở góc trên. Khung ngang có thanh tua dài, −10 giây, +10 giây, âm lượng, Giữ để dừng, nút Khung dọc. Đổi bằng `requestedOrientation` lúc đang ở màn này, rời màn thì trả về như cũ. Xoay không được làm ngắt bài đang phát. Kết thúc khóa chỉ có ở khung dọc để khỏi bấm nhầm. Test: xoay lúc đang phát, tua, xoay về, vẫn đúng chỗ.

**AC. Màn chạy khóa.** Góp ý ngày 25/12/2026 (nguyên văn): "Giao diện cài đặt thì như là ds chuông nwung giao dienj bắt đàu kháo thiền nó sẽ là giao diện báo và tiếp alf gì rồi bấm play là được" và "Kinwhunx thời gian hiện kiểu gì để vùa bấm xong có lỗi bấm lại vẫn đưuọc chứ khoogn lại chuyeenrn bài luôn nhé. Tự tư duy và chj thời gian hiện bài tếp thoe cho phù hợp". Bản 1.6a: phát hết là `KhoaRun.next(ended = true)` chuyển bài ngay. Đổi như sau:
- Trạng thái mới `St.DONE`: phát hết bài thì giữ nguyên bài đó 5 phút, nút lớn thành Phát lại. Sau đó mới hiện bài kế. Bài kế sắp tới giờ thì chuyển sớm hơn, 2 phút trước giờ của nó; đã quá giờ thì chuyển ngay.
- Giữ để dừng: vẫn ở bài đó, nhớ chỗ dừng (bản 1.6a về đầu bài), có Phát tiếp và Phát từ đầu. Còn 2 phút tới giờ bài kế mới chuyển. Đang bấm Tạm dừng mà để Tự bấm thì không tự chuyển, muốn đi tiếp thì bấm Phát luôn; để Tự động thì tới giờ bài kế app phát bài kế.
- Tự động: đến giờ thì tự kêu như chuông, kể cả màn hình tắt hay app ở nền (báo thức `arm` và `KhoaService` đã có). Tự bấm: đến giờ chỉ hiện Đến giờ, không kêu.
- Đã sang bài kế vẫn có ô Bài trước với nút Phát lại, hoặc Phát tiếp nếu dừng dở. Bỏ qua bài thì có Hoàn tác.
- Bài đang chờ bấm phát sớm được. Bài đang phát lấn sang giờ bài kế thì phát hết rồi mới tới bài kế, như bản 1.6a.
- Dưới khung tên bài ghi giờ bấm phát (để Tự động thì ghi "Tự phát lúc") và giờ xong hoặc chỗ dừng.
- `Run` thêm: giờ bấm phát, giờ xong, bài trước và chỗ dừng của nó. Lưu cùng chỗ cũ, đọc được bản lưu của 1.6a. Báo thức `arm` phải hẹn cả mốc chuyển bài để Tự động vẫn đúng giờ khi máy ngủ.
- Vòng tròn các bài trong ngày bỏ đi, thay bằng nút phát lớn và ô bài tiếp theo.
- Test: hết bài rồi phát lại trong 5 phút; bài kế cách dưới 5 phút; bài kế đã quá giờ; dừng dở rồi phát tiếp; tắt app giữa lúc giữ 5 phút; bài cuối trong ngày; Tự động phát đúng giờ sau khi giữ bài.

**AD. Nền tối khi chạy khóa.** Góp ý (nguyên văn): "Goa diện bấm bài dó nên để tối 1 chút và lcus đó ở trong thiền dduwongf sẽ tối. Nên các nút và thanh tua pahir nổi với nền tối. - quan tâm đến giao diện tối vào nhé. mạc định abwts đàu kháo là tự vào giao diện tối luôn". Mỗi lần bắt đầu khóa là đặt nền tối, dù app đang để Sáng; bảng xổ và danh sách bài mở từ màn này cũng tối. Vẫn có nút đổi sang nền sáng, chỉ giữ cho lần chạy đó. Màn lịch của khóa theo màu app. Độ tương phản trong mẫu: nút lớn trên nền từ 12 lần, chữ từ 10 lần, thanh tua trên nền từ 3,7 lần.

**AE. Khung tên bài, đổi bài.** Góp ý (nguyên văn): "nói rõ là bài dang pahts alf bài gì file nào  - bấm lúc mấy h ,kiểu vây ròi có 1 khung chọn để thay bài nế muons ấy". Khung ghi tên bài và tên file (`Bai.title`, `Bai.file`). Chạm vào mở bảng Đổi bài; chọn xong phải bấm nút ở dưới mới đổi, để chạm nhầm không ngắt bài đang phát. Đang phát thì phát bài mới từ đầu; đang chờ thì chỉ thay bài, giữ giờ. Có Hoàn tác, trả về bài cũ đúng chỗ cũ. Chỉ đổi cho hôm nay, không sửa lịch của khóa. Bài chưa tải về thì có nút Tải về như mục AA.

**AF. Thanh kéo.** Góp ý (nguyên văn): "thanh kéo lê ở trên và nút pahst hây không thì đều có thanh kéo nhé" và "để nìu lúc kéo rồi mưới chọn phát đúng ddaonj cần ấy". Thanh kéo đặt trên nút phát, có ở mọi trạng thái: chờ, đến giờ, đang phát, tạm dừng, đã dừng, đã phát xong. Chưa phát thì kéo chỉ chọn chỗ, chữ dưới nút thành "Phát từ 1:30", bấm mới phát. Nút −10, +10 giây cũng dùng được lúc chưa phát. Kéo lúc vừa phát xong thì tính lại 5 phút giữ bài. Tự động đến giờ luôn phát từ đầu bài, để lỡ kéo nhầm không mất đoạn đầu. `KhoaRun.seek` hiện chỉ nhận khi đang phát: mở cho mọi trạng thái, `play` bắt đầu từ `pos`; độ dài lấy từ `Bai.ms`. Test: kéo rồi phát ở từng trạng thái; kéo rồi để Tự động tới giờ.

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

**G. Ngày cuối.** Thêm vào mẫu khóa ô "từ mấy giờ về chuông ngày thường". `data/Plan.kt` `of` đã chia được một ngày cho hai chương trình nên dùng lại. Khóa 10 ngày để 8:00. Có khóa khác bắt đầu đúng ngày đó thì theo khóa đó. Khóa người dùng đang có: để trống, chạy như cũ.

**H. Tự tính thiền ngắn: KHÔNG LÀM.** Chủ dự án quyết ngày 25/12/2026 (nguyên văn): "app tự tính tức là tự tính rồi cài giwof pahts chuông vào máy chứ không ần app vipassan bell có ti nhs nawg tự tính nahcj chuông giwof cuối đâu". Giờ thiền ngắn từng ngày tính sẵn trong tài liệu (Ngày 1 là 20:27, Ngày 2 là 20:28…) và ghi thẳng vào mẫu như chuông thường, sửa tay được. App không có màn Pháp thoại tối, không giữ độ dài pháp thoại, không có nút "Pháp thoại bắt đầu lúc này". Hôm nào pháp thoại kéo dài thì sửa chuông kế tiếp, chọn Chỉ hôm nay (mục N).

**I. Gom kiểu ngày.** Giờ thiền ngắn và bài Doha khác nhau làm Ngày 1 đến 9 không gom được nữa: mẫu 13 ngày thành 13 dòng, mất tiện ích "sửa một lần đổi mọi ngày". Cách sửa: (1) chuông phát thêm có kiểu "bài theo số ngày của khóa", danh sách giống nhau ở mọi ngày; (2) `DayGroups` coi hai ngày là cùng kiểu khi chúng chỉ khác nhau giờ của chuông cuối ngày. Khóa 10 ngày còn 7 dòng (có Ngày 1 riêng). Chạm chuông cuối ngày trong kiểu ngày thì hiện giờ từng ngày để sửa riêng. Quy tắc này so chuông, không dò theo tên. Kiểu "Mỗi ngày một bài" đang có không dùng thay được, vì mỗi ngày của khóa là một chuông riêng nên ngày nào cũng ra bài 1.

Chủ dự án góp ý (nguyên văn): "CÒn nagyf 1 thì nên để iêng vì nó có chế độ chọn đổi thiền chung buổi chiều mà?" và "Với các khóa thiwenf khác ấy cũng tự động có cái đổi chuông nhiều nagyf giống nhau bạn tự nhận biết nagyf nhé , ahojc cho thêm nwguof dùng gõ nagyf muốn nhóm nếu có , có thể 1,2,3 để tách nagyf gọc gõ 6-12 để biết alf liên tieeos các nagyf ấy". Làm như sau:
- **Khóa 10 ngày:** Ngày 1 để riêng (ghi sẵn trong `dayGroups` của mẫu). Nhóm chính là Ngày 2–3, 5–9. Ngày 4 vẫn riêng vì là ngày Vipassana, giờ thiền chung chiều và chuông 15:07 khác hẳn.
- **Khóa khác:** app tự nhận ngày giống nhau (`DayGroups.of` đang có). Đã thử với 14 mẫu: Khóa 3 ngày ra Ngày 1–2; Satipatthana ra Ngày 1–2, 4–7.
- **Nhóm ngày nằm trong ⋮** của mẫu khóa, không hiện ở màn các ngày. Chủ dự án (nguyên văn): "nếu khoogn hóm thì pahnf mềm tự động nhóm nhé có được không nếu không muốn thì mưới vào sủa nhóm nagyf sai nên để ở 3 chấm ấy chứ không nên hiện rõ ra." Không ai chỉnh thì app tự nhóm. Đã chỉnh thì trong bảng có thêm "Để app tự nhóm lại" (về `dayGroups` ban đầu của mẫu, không đổi chuông). Cách gõ: gõ `1, 2, 3` hoặc `6-12`, ghép được cả hai (`2, 3, 5-9`). Dấu phẩy tách từng ngày, dấu gạch là các ngày liên tiếp. Nhận cả Ngày -1. Hiện ngay kết quả bên dưới; gõ sai hoặc quá số ngày của khóa thì báo và không cho lưu.
- Gõ một số thì tách riêng ngày đó. Gõ một phần của nhóm thì thành nhóm mới, phần còn lại app tự gom.
- Các ngày đang khác chuông thì hỏi lấy theo ngày nào rồi mới đổi. Nhãn ngày, giờ chuông cuối ngày và bài Doha của từng ngày giữ nguyên. Có Hoàn tác, hỏi mật khẩu như khi sửa chuông.
- `dayGroups` hiện chỉ ghi ngày tách riêng, ví dụ `1,3`. Nhóm nhiều ngày ghi thêm dạng `5+6+7`, vẫn trong cột cũ. Chèn, xóa ngày (`inserted`, `deleted`) phải đổi số cả trong nhóm.
- Test: gõ `1,2,3`, `6-12`, `2, 3, 5-9`, `-1-0`, chữ, số quá khóa; nhóm ngày khác chuông rồi hoàn tác về đúng như cũ; chèn, xóa ngày giữa nhóm; dữ liệu `dayGroups` của bản 1.6a đọc đúng.

**K. Tải nhạc.** `Library.missingUsed` đang tính mọi chuông của mọi chương trình, nên chỉ cần tạo mẫu là máy tải (Doha khoảng 470 MB, nhạc thiền chung hơn 600 MB). Đổi thành: Chế độ mặc định, khóa đang chạy và khóa đã xếp lịch.

**L. Hai máy: KHÔNG LÀM.** Chủ dự án không tách máy chuông và máy thiền đường nên không còn lịch thứ hai để xếp.

**M. Giờ kết thúc.** Góp ý ngày 25/12/2026 (nguyên văn): "Sét nahcj chuông cần có cái mà kết thúc luc chứ ddeerc ài keieur như thiền chung nbuoori snags aasi=ý có 2 file". Bản 1.6a có "Kết thúc lúc" nhưng chỉ cho bài phát thêm, và chỉ hiện sau khi bấm Phát thêm bài rồi chọn bài (`ui/ExtraSong.kt`). Chuông một bài kết thúc đúng giờ và chuông mà chính nhạc chuông đổi theo ngày thì không tạo mới được. Sửa màn Sửa chuông, Thêm chuông:
- Nhạc chuông là bài dài (trên 2 phút) hoặc đang chọn Mỗi ngày một bài thì hiện thêm Một bài / Mỗi ngày một bài và Bắt đầu lúc giờ trên / Kết thúc lúc. Tiếng chuông ngắn thì màn giữ như bây giờ, vẫn có lối chọn Mỗi ngày một bài khi đổi nhạc.
- "Phát thêm bài" đổi tên thành "Thêm bài 2"; có bài 2 thì hai bài ghi rõ Bài 1, Bài 2.
- Ô giờ to luôn là lúc bắt đầu kêu, như quyết định cũ.
- Lưu bằng `Ext` ONE, COMBO, ROTATE và `Part.END` đang có, nên không đổi cơ sở dữ liệu, bản sao lưu hay cách chuông kêu. Khung cũ chỉ còn dùng cho chuông 3 phần trở lên. Bell Remote dùng chung màn này.
- Test: tạo mới được cả 3 kiểu trong Mẫu 17; mở chuông cũ cùng kiểu thì ra đúng màn mới và lưu lại không đổi gì; đủ 11 bài đều hết đúng 6:35.

**N. Dời giờ.** Chủ dự án nêu (nguyên văn): "pháp thoại chieuf kéo dài thì cũng chỉ ảnh hownsg nagy giwof kế tiế ị nagwns đi thoi chứu không được swuar ccas giwof sau đó nên tính nag rời chuông còn cần không nhỉ?". Giờ phía sau cố định nên không có lúc nào cần dời cả loạt. Đề nghị:
- App chuông: bỏ dòng "Dời giờ các chuông còn lại" trong ⋮ và bảng của nó (`ui/TodaySheets.kt` `ShiftSheet`). Cần lùi thì chạm chuông, đổi giờ, chọn Chỉ hôm nay. Mẫu 16.5 còn vẽ dòng này, coi như bỏ.
- Bell Remote: giữ nút dời giờ nhưng chỉ cho chuông kế tiếp, bỏ lựa chọn Đến hết ngày.
- App chuông vẫn hiểu lệnh dời cả ngày từ Bell Remote 1.6a để không báo lỗi. Không đổi cơ sở dữ liệu, bản sao lưu.
- Sửa hướng dẫn Việt, Anh cho khớp; test của phần bị bỏ thay bằng test cách mới, ghi rõ lý do.

## 4. Ảnh hưởng tới dữ liệu và các máy

- **Cơ sở dữ liệu:** phiên bản 9 lên 10, chỉ thêm 2 cột chữ có giá trị mặc định rỗng: ở chương trình (ngày cuối, lựa chọn) và ở lịch khóa (lựa chọn của khóa đó). "Bài theo số ngày" và "tắt phần phát thêm" nằm trong JSON của chuông. Không xóa, không đổi dữ liệu cũ.
- **Bản sao lưu:** gói số 9 lên 10. App mới đọc được gói 8 và 9. App cũ không đọc gói 10, báo cần cập nhật.
- **Bell Remote:** phải ra cùng lúc. Một bên 1.6b, một bên 1.6a thì sửa lịch từ xa báo cần cập nhật; đánh và dừng chuông vẫn chạy.
- **Máy đang dùng:** cài đè, giữ nguyên chương trình, lịch, nhạc. Muốn giờ mới thì tự tạo từ mẫu.
- **Worker và cloud:** không sửa.

## 5. Thứ tự làm khi được duyệt

1. Dữ liệu: file mẫu, migration 9→10, gói sao lưu 10, C, D, I, K. Có test nâng CSDL từ 1 lên 10.
2. B, G, M, N, P, Q, R, S, T, U, V, X, Y, Z, AA, AB, AC, AD, AE, AF và màn mẫu khóa.
3. E.
4. F. Cần secret `OPEN_GS_KEY` có trước.
5. Hướng dẫn trong app (Việt, Anh), Kiểm thử đủ 5 việc và nâng cấp từ 1.6a, dựng 2 APK versionCode từ 148.

Test phải có: 9 mẫu, 428 chuông không trùng phút, không đè giờ; số ngày và Ngày 0 đúng; tụng sáng xong 6:35 kể cả thiếu bài mở đầu; khóa 1 ngày xếp được vào Ngày 11 khi có Doha; đổi 14:00 rồi đổi lại về đúng như cũ; tắt rồi bật Doha về đúng như cũ; giờ thiền ngắn trong mẫu đúng bảng của tài liệu; mọi tên trong mẫu có tiếng Anh; đổi ngôn ngữ không ghi tên dịch vào dữ liệu; tạo mẫu không tự tải nhạc.

Dữ liệu phần 6 của tài liệu đã được kiểm bằng máy ngày 25/12/2026: 445 chuông, không trùng, không đè, giờ thiền ngắn khớp công thức, đủ bản dịch.

## 6. Câu còn mở

Chưa trả lời thì làm theo cột phải. Các câu này chỉ là số liệu trong mẫu, sửa sau được.

Riêng câu này cần chủ dự án trả lời: khi đang có khóa thiền, máy phát Nhạc thiền chung có phải im không? 5 mẫu nhạc theo khóa vừa bỏ là để máy tự im từ Ngày 1. Chỉ còn một mẫu chạy mỗi ngày thì 5:30, 13:30, 19:00 máy vẫn phát cả trong khóa. Tạm tắt chuông của app dài nhất chỉ hết ngày.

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
- Chuông thiền chung của thiền đường (bản thân nhạc chuông đổi theo ngày) vẫn kêu và sửa được bằng khung cũ, nhưng người dùng không tự tạo mới được. Mục M sửa chỗ này.
- Công tắc Bảo vệ bằng mật khẩu chỉ còn hiện ở máy đang dùng mật khẩu cũ; máy mới dùng Chống bấm nhầm.
- Bảng 4.9 (file hướng dẫn từng khóa) thuộc phần giữ kín, không đưa vào mẫu, hướng dẫn hay ghi chú phát hành.

## 8. Khóa giải

Máy AI không xem được danh sách secret (proxy chặn, HTTP 403), nên chưa biết `OPEN_GS_KEY` đã có chưa và không thêm hộ được. Chủ dự án tự thêm: Settings › Secrets and variables › Actions › New repository secret. Đã có thì để nguyên.

Tuyệt đối không commit bản tài liệu có khóa, không ghi khóa vào mã, tài liệu, log hay sổ bàn giao.
