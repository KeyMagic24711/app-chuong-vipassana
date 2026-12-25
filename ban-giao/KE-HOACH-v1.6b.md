# Kế hoạch bản 1.6b: chương trình chuông mẫu

Lập 25/12/2026, từ bản 1.6a (tag `v1.6a`, mã `12bd98e`, versionCode 147), nhánh `ban-1.4`.

**Trạng thái: ĐÃ PHÁT HÀNH ngày 25/12/2026 (release `v1.6b`, versionCode 148).** Đã duyệt toàn bộ trước khi làm. Chủ dự án, 25/12/2026 (nguyên văn): "Toàn quyền mọi thứ đến khi ra file apk 1.6b nhé - tôi phê duyệt hết nhé". Gồm Mẫu 43, 44, bước 2 đến 7, triển khai Worker và phát hành. Mục AG chưa có trả lời riêng nên giữ như 1.6a. Bước 1 xong mã; ô [ ] là chưa viết mã, không còn phải chờ lệnh.

- Tài liệu đề xuất (phiên bản 7, bản không có khóa giải): nhánh `claude/de-xuat-chuong-trinh-chuong-mau`, file `ban-giao/CHUONG-TRINH-CHUONG-MAU.md`. Số mục 2.4, 7.1… bên dưới là số mục của tài liệu đó.
- Mẫu màn hình: **Mẫu 16**, 14 màn (thay Mẫu 15), **Mẫu 17**, 3 màn Sửa chuông, **Mẫu 18**, 4 màn nhóm ngày, **Mẫu 19**, 5 màn mẫu khóa bản gọn, và **Mẫu 21**, 3 màn gõ ngày khi xếp khóa (thay Mẫu 20), **Mẫu 22**, 6 màn tự nhóm ngày và sửa chuông nhiều ngày, **Mẫu 23**, icon nốt nhạc, **Mẫu 24**, khung báo áp dụng và bắt đầu từ Ngày 0, **Mẫu 25**, xem PIN trong Quản trị, **Mẫu 26**, Khóa ngắn ngày trong Bell Remote, **Mẫu 27**, lịch của Khóa ngắn ngày, **Mẫu 28**, màn chạy của Khóa ngắn ngày (thay 27.6 và 27.9), **Mẫu 29**, khóa nối vào ngày cuối khóa trước, **Mẫu 30**, chiều cao ô chuông, **Mẫu 31**, sửa chuông đã kêu, **Mẫu 32**, gộp ngày trong mẫu khóa, **Mẫu 33**, màn Hôm nay gọn hơn, **Mẫu 34**, Khóa ngắn ngày trên máy chủ, **Mẫu 35**, 8 màn sửa chỗ dễ bấm nhầm, **Mẫu 36**, 9 màn bắt đầu khóa và màn chạy rút gọn, **Mẫu 40**, 7 màn một khóa nhiều thời khóa biểu (thay Mẫu 37, 38, 39), **Mẫu 41**, 8 màn tự thêm thời khóa biểu và lối vào Soạn khóa, **Mẫu 42**, 4 màn tên bài pháp thoại khóa 1 ngày, **Mẫu 43**, 8 màn bỏ Màn trực, bỏ Dời giờ hàng loạt và màn điều khiển Bell Remote gọn lại (chờ duyệt), **Mẫu 44**, 3 màn ô thông tin Bell Remote canh thẳng hàng, thay 43.6 và 43.8 (chờ duyệt), xem [`ban-1.6b/mockup/README.md`](ban-1.6b/mockup/README.md).

---

## 1. Việc và trạng thái

| Mã | Việc | Cách làm | Mẫu | Trạng thái |
|---|---|---|---|---|
| A | 8 mẫu có sẵn: 7 mẫu chuông và Nhạc thiền chung; chỉ một mẫu Khóa 1 ngày | Dữ liệu mới | 19.2 | [x] xong mã bước 1 |
| AK | Khóa mới bắt đầu đúng ngày cuối khóa trước mà trùng chuông thì hỏi, đồng ý thì bỏ các chuông đầu; ngày khác không hỏi | Sửa cái đang có | 29.1 đến 29.3 | [x] xong mã và test (Lần 76) |
| B | Mẫu có sẵn ẩn ở cuối danh sách, bấm Tải về; Tạo mẫu khóa chỉ còn 3 mục | Bổ sung, bớt | 19.1 đến 19.3 | [x] xong mã bước 1 |
| C | Tên chuông, tên mẫu, nhãn ngày có tiếng Anh (2.4) | Bổ sung | 16.13, 16.14 | [x] xong mã bước 1 |
| D | "Departure day" thành "Last day" | Sửa một chữ | 16.14 | [x] xong mã bước 1 |
| E | Chọn nhanh khóa 10 ngày (7.1). Ghi chú chủ dự án chốt (Lần 74): riêng Ngày 1 khóa 10 ngày ở màn Hôm nay có nút chọn đổi thiền chung buổi chiều thành 14:00, mặc định 14:30 | Bổ sung | 16.1 đến 16.5 | [x] xong 25/12/2026 (Lần 77) |
| F | Bài Mở đầu thiền chung, mã hóa (7.2) | Bổ sung | 16.12 | [x] xong 25/12/2026 (Lần 77) |
| G | Ngày cuối về chuông ngày thường (7.3) | Bổ sung | 24.1, 16.9, 16.10 | [x] xong mã và test (Lần 76) |
| H | Tự tính chuông thiền ngắn (7.5) | Bỏ, giờ ghi sẵn trong mẫu | không | KHÔNG LÀM |
| I | Giữ gom kiểu ngày khi Doha và giờ thiền ngắn khác nhau; app tự nhóm, Ngày 1 để riêng; Nhóm ngày nằm trong ⋮ | Bổ sung | 24.1, 22.2, 22.3, 18.4, 16.8 | [x] xong mã bước 1 |
| K | Chỉ tải nhạc của chương trình đang dùng | Sửa cách tính | không | [x] xong mã bước 1 |
| L | Xếp khóa một lần cho hai máy (7.4) | Bỏ, vì không còn tách máy chuông và máy thiền đường | không | KHÔNG LÀM |
| M | Đặt giờ kết thúc cho nhạc chuông, hai bài trong một chuông | Bổ sung | 17.1 đến 17.3 | [x] xong 25/12/2026 (Lần 77) |
| N | Bỏ Dời giờ ở App chuông; Bell Remote chỉ dời chuông kế tiếp | Bớt | 43.1, 43.7 | [x] xong 25/12/2026 (Lần 78) |
| P | Bỏ khung cộng trừ ngày, chuyển vào ⋮ | Bớt | 24.1, 22.2 | [x] xong mã và test (Lần 76) |
| Q | Lịch chỉ tô đậm từ Ngày 0; gõ được ngày nhập khóa, có năm | Sửa cái đang có | 21.1 đến 21.3 | [x] xong mã và test (Lần 76) |
| R | Sửa chuông ở Hôm nay: bấm Lưu thì hỏi đổi cho ngày nào, chỉ đổi khóa đang chạy | Sửa cái đang có | 22.4 đến 22.6 | [x] xong 25/12/2026 (Lần 77) |
| S | Đổi icon nhạc hình sóng âm thành nốt nhạc | Sửa cái đang có | 23.2, 23.5 (hai nốt) | [x] xong 25/12/2026 (Lần 77) |
| T | Khóa bắt đầu từ Ngày 0; ngày chuẩn bị để trống thì chuông ngày thường vẫn kêu | Sửa cái đang có | 24.4, 24.5 | [x] xong mã và test (Lần 76) |
| U | Khung "Áp dụng cho khóa đang chạy": có sửa mẫu mới hiện, chữ ngắn, nút nằm dưới | Sửa cái đang có | 24.1 đến 24.3 | [x] xong mã và test (Lần 76) |
| V | Quản trị › Mã PIN: xem được PIN đang dùng | Bổ sung | 25.1 đến 25.3 | [x] xong 25/12/2026 (Lần 78) |
| X | Bell Remote đang là máy chủ thì hiện thẳng mục Khóa ngắn ngày ở đầu Cài đặt, không cần giữ 7 giây, không cần tự cấp quyền | Sửa cái đang có | 34.1, 36.1 | [x] xong 25/12/2026 (Lần 78) |
| Y | Đặt tên "Khóa ngắn ngày"; Bell Remote đã kích hoạt có mục này, ẩn trong Xem thêm ở Cài đặt (máy chủ theo mục X) | Bổ sung | 26.1 đến 26.4, 34.3, 34.4 | [x] xong 25/12/2026 (Lần 78) |
| Z | Bắt đầu khóa thì app khóa ở màn phát; mở lại app vẫn ở đó; Kết thúc khóa chỉ có trong ⋮ | Sửa cái đang có | 27.7, 28.9 | [x] xong 25/12/2026 (Lần 79) |
| AA | Lịch của Khóa ngắn ngày dùng kiểu danh sách chuông của ngày; chỉ đặt giờ và chọn bài; phần File âm thanh xổ ra để tải file thiếu | Sửa cái đang có | 40.1, 27.2, 27.3, 40.4, 40.5, 27.8 | [x] xong 25/12/2026 (Lần 79) |
| AB | Màn đang phát có nút chuyển khung ngang để dễ tua | Bổ sung | 28.10 | [x] xong 25/12/2026 (Lần 79) |
| AC | Màn chạy khóa: hiện bài có giờ gần bây giờ nhất, kèm giờ phát, tên, tên file nhỏ; bài kế chỉ báo khi còn 5 phút; phát xong hay lỡ dừng vẫn phát lại được, không chuyển bài ngay; Tự động thì tự kêu như chuông | Sửa cái đang có | 28.1 đến 28.6, 28.8, 28.11 đến 28.13 | [x] xong 25/12/2026 (Lần 79) |
| AD | Bắt đầu khóa là vào nền tối, nút và thanh tua nổi rõ | Sửa cái đang có | 28.1 đến 28.10 | [x] xong 25/12/2026 (Lần 79) |
| AE | Tên bài là chữ thường, không đóng khung; danh sách bài chỉ mở từ nút ☰ ở góc, có giờ, tên, thời lượng | Bổ sung | 28.3, 28.7 | [x] xong 25/12/2026 (Lần 79) |
| AF | Thanh kéo nằm trên nút phát, lúc nào cũng có; kéo tới đoạn cần rồi bấm phát | Sửa cái đang có | 28.1 đến 28.6 | [x] xong 25/12/2026 (Lần 79) |
| AG | Bỏ nút âm lượng trong màn chạy khóa, dùng nút âm lượng của điện thoại, chỉ cho phần phát nhạc | Bớt | 28.1 đến 28.13 | [x] xong 25/12/2026 (Lần 79) |
| AH | Bỏ Màn trực; giữ Ghim màn hình và Dùng app làm màn hình chính, chuyển ra Cài đặt | Bớt | 43.1 đến 43.5 | [x] xong 25/12/2026 (Lần 77) |
| AL | Ô chuông trong danh sách cao thêm một chút | Sửa cái đang có | 30.3 (58 dp) | [x] xong 25/12/2026 (Lần 77) |
| AM | Chuông đã kêu không có công tắc, chạm vào để sửa như chuông thường, giờ mới có từ ngày mai; chuông chưa kêu gạt là tắt ngay, chỉ hôm nay | Sửa cái đang có | 31.1 đến 31.7 | [x] xong 25/12/2026 (Lần 77) |
| AN | Mẫu khóa: Tách và Gộp có ở cả màn danh sách ngày (⋮ hoặc giữ lâu vào ô) lẫn màn đang mở một ngày, một nhóm; khác chuông thì hỏi lấy theo mẫu chung hay theo ngày vừa gộp | Bổ sung | 32.1 đến 32.8 | [x] xong mã bước 1 |
| AO | Màn Hôm nay: ngày không có khóa cũng căn giữa; bỏ chữ "Máy sẵn sàng", chỉ giữ dòng "Kêu ra: tên loa" có hình loa, màu xanh | Sửa cái đang có | 33.1 đến 33.4 | [x] xong 25/12/2026 (Lần 77) |
| AP | Hai câu hỏi khi sửa chuông xếp cùng thứ tự: lựa chọn một ngày ở trên, các ngày sau ở dưới | Sửa cái đang có | 35.1, 35.2 | [x] xong 25/12/2026 (Lần 77) |
| AQ | Màn chạy khóa bỏ "Giữ để dừng", chỉ còn Tạm dừng; đang dừng thì có "Phát từ đầu" | Bớt | 35.3, 35.4, 35.7 | [x] xong 25/12/2026 (Lần 79) |
| AR | Kéo nhầm thanh nhạc khi đang phát thì có nút "Về chỗ cũ" trong vài giây | Bổ sung | 35.5 | [x] xong 25/12/2026 (Lần 79) |
| AS | "Bỏ qua bài" chuyển vào ⋮; nút −10 giây, +10 giây to hơn | Sửa cái đang có | 35.3 đến 35.7 | [x] xong 25/12/2026 (Lần 79) |
| AT | Kích hoạt xong báo một lần chỗ vào lần sau | Bổ sung | 35.8 | [x] xong 25/12/2026 (Lần 78) |
| AU | Màn chạy khóa: để Tự bấm thì màn hình luôn sáng; để Tự động thì tắt như bình thường | Bổ sung | không đổi màn | [x] xong 25/12/2026 (Lần 79) |
| AV | Màn chạy khóa, khung dọc: rút gọn còn giờ hiện tại, giờ và tên bài, tên file, thanh nhạc, nút phát | Bớt | 36.4 đến 36.9 | [x] xong 25/12/2026 (Lần 79) |
| AW | Màn chọn khóa đổi thành "Chọn khóa thiền", bỏ câu hỏi | Sửa cái đang có | 36.1 | [x] xong 25/12/2026 (Lần 79) |
| AX | Khóa ngắn ngày: một khóa có nhiều thời khóa biểu (8:30, 9:00, 9:30...), dùng chung một bộ file âm thanh; người dùng tự thêm được | Bổ sung | 40.1 đến 40.7, 41.1 đến 41.4 | [x] xong 25/12/2026 (Lần 79) |
| AY | Máy chủ vào Soạn khóa từ nút ba chấm trong lịch của khóa | Sửa cái đang có | 41.5 đến 41.8 | [x] xong 25/12/2026 (Lần 79) |
| AZ | Bài pháp thoại của khóa ghi rõ "Pháp thoại khóa 1 ngày" và là bản song ngữ hay bản tiếng Việt | Sửa cái đang có | 42.1 đến 42.4 | [x] xong 25/12/2026 (Lần 79) |
| BA | Bell Remote, màn điều khiển: liên lạc, pin, âm lượng nằm trong ô chuông kế tiếp; bỏ Muộn 5 phút, Muộn 10 phút; Bỏ qua xuống hàng nút; nút Đánh chuông, Dừng chuông nhỏ lại | Sửa cái đang có | 44.1 đến 44.3 | [x] xong 25/12/2026 (Lần 78) |
| BB | Chọn giờ 24 giờ hoặc 12 giờ (AM/PM) trong Cài đặt | Bổ sung | theo dòng chọn có sẵn trong Cài đặt | [x] xong 25/12/2026 (Lần 77) |

Góp ý tiếp theo của chủ dự án ghi thêm vào đây, mã BB trở đi.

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

**A. Chương trình mẫu.** Để trong một file dữ liệu đóng gói cùng app, lấy từ phần 6 của tài liệu, có `phienBan`. Lấy 7 mẫu máy chuông và mẫu Nhạc thiền đường (đổi tên thành Nhạc thiền chung); bỏ 5 mẫu nhạc theo từng khóa, theo góp ý ở mục B. Máy cài mới vẫn chỉ tạo sẵn 2 chương trình như bây giờ (Khóa 10 ngày, Ngày không có khóa thiền) nhưng theo nội dung mới; các mẫu còn lại lấy ở mục B. Tài liệu muốn cài mới tạo sẵn cả 8: AI đề nghị không làm vậy, vì danh sách dài và máy phải tải nhạc không dùng. **Bẫy:** `Db.kt` `MIGRATION_1_2` cũng gọi `Seed.course10`, nên giữ nguyên hàm cũ cho migration và viết hàm mới cho máy cài mới.

*Một mẫu Khóa 1 ngày.* Chủ dự án chốt ngày 25/12/2026 (nguyên văn): "sao lại có 2 kháo như này chỉ để 1 khoa thôi vì bản chất 9h00 thì avanx nói được mà". Giữ một mẫu "Khóa 1 ngày" đủ 13 chuông (5:00 đến 18:50, khai khóa 8:50 cho giờ 9:00). Bỏ bản "nối Ngày 11"; xếp vào ngày cuối của khóa trước thì theo mục AK. Còn 8 mẫu, 418 chuông. Mẫu 19 vẽ trước quyết định này nên còn ghi 9 mẫu và hai dòng Khóa 1 ngày; khi làm thì theo mục này.

**B. Mẫu có sẵn và Tạo mẫu khóa.** Chủ dự án góp ý ngày 25/12/2026 (nguyên văn): "Mẫu có sẵn thì có thể cài vào máy nhwung và cái đỏ wor trong mục ẩn đi bấm xổ mưới ra rồi chọn tải về mẫu kháo. Nhạc thì chỉ cò thiền chung thôi. CHứ không có nạc kháo trẻ em hay , gì kahcs cả. cũng khoogn cần atchs riêng là máy thiên đường ah máy chuông gì cả." và "Với tọa mẫu kháo thì đâu cần nheieuf mục chọn vậy nếu nwguofi ta tạo giống thì nwguoif ta coppy nagyf từ bên ngoài để tạ bản sai rồi. Càn mẫu kahos thì tạ thôi chứ chọn niều quá." Làm như sau, trong `ui/ProgramScreens.kt`:
- `ProgramsScreen`: thêm dòng "Mẫu có sẵn · 8 mẫu" ở cuối danh sách, mặc định ẩn, bấm Hiện mới xổ ra. Một danh sách, không chia nhóm. Mỗi mẫu có nút Tải về, bấm là thêm vào danh sách, có Hoàn tác. Mẫu nằm sẵn trong app nên không cần mạng; nhạc chỉ tải khi mẫu được dùng (mục K). Trùng tên thì thêm "(2)" như `ProgramCopy.uniqueName`.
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

Góp ý thêm về cách chọn (nguyên văn): "vừa gõ được nagyf vùa chọn đưuọc thoehinhf lịch thì sao". Đã gồm trong cách làm ở trên: ô gõ và lịch cùng một màn, đổi bên nào bên kia theo.

**R. Sửa chuông ở Hôm nay.** Góp ý ngày 25/12/2026 (nguyên văn): "RỒi lúc sủa ở home này thì nên hỏi là sảu cả cho cá nagyf ... không kieervaayj thì chỉ áp dụng cho kháo đang chyaj thôi nhé". Bản 1.6a có hàng "Đổi cho: Chỉ ngày này / Đến hết khóa / Cả khóa sau" ngay trên nút Lưu (`ui/EditBellScreen.kt`, `data/DayOps.kt` `BellScope`). Làm như sau:
- Bỏ hàng đó. Bấm Lưu thì hỏi "Đổi cho ngày nào?", hai lựa chọn: "Chỉ hôm nay" và "Hôm nay và các ngày sau", dòng nhỏ ghi ngày dương lịch và số ngày. (Mẫu 22 vẽ "Chỉ Ngày 5", "Cả Ngày 5–10"; đổi lời theo Mẫu 31 để khỏi phải biết số ngày của khóa. Cách làm không đổi.)
- Các ngày được kể là từ hôm nay trở đi trong khóa đang chạy, có đúng chuông này (cùng giờ, cùng tên, như `BellScope.twin`). Ngày đã qua không đổi. Chỉ còn một ngày có chuông này, ví dụ thiền ngắn cuối ngày, thì lưu luôn, không hỏi.
- Xóa chuông cũng hỏi như vậy. Thêm chuông mới thì kể các ngày cùng kiểu với hôm nay. Công tắc bật tắt thì không hỏi, đổi ngay và chỉ cho ngày đang xem (mục AM).
- Chỉ đổi bản riêng của khóa đang chạy. Bỏ lựa chọn "Cả khóa sau"; muốn đổi các khóa sau thì sửa ở Khóa thiền › Mẫu khóa.
- Ngày không có khóa: hỏi "Chỉ hôm nay" hay "Mọi ngày thường", như hai lựa chọn đang có.
- Bài Doha của từng ngày giữ nguyên khi chỉ đổi giờ. Trùng phút với chuông khác thì bỏ qua ngày đó và báo như hiện nay. Có Hoàn tác.
- Bell Remote dùng chung màn này. Máy vẫn hiểu lệnh cũ từ Bell Remote 1.6a. Không đổi cơ sở dữ liệu, bản sao lưu.
- Test: sửa ở Ngày 5 chọn Ngày 5–10 thì Ngày 1–4 và mẫu khóa không đổi; chuông chỉ có một ngày thì không hỏi; xóa, hoàn tác về đúng như cũ.

**S. Icon nhạc.** Góp ý ngày 25/12/2026 (nguyên văn): "Icon nahjc kia nhìn không đpẹ nên để iocn kahcs ấy iocn nahcj theo kỉa mã âm thanh tôi không thích lắm ví dụ nwhus chỗ thêm chuông ấy nên là iocn nốt nahcj hay gì sso thì ok hơn". Icon khai báo một chỗ, `ui/Ico.kt` `Music`, dùng ở nút Phát thêm bài, Cài đặt › Nhạc chuông, Chọn file khác, Bài ghép thêm, các ô báo tải nhạc; đổi nét vẽ là mọi nơi đổi theo, cả Bell Remote. Ba kiểu ở Mẫu 23: một nốt (23.1), hai nốt nối nhau (23.2, chốt: dùng cho mọi chỗ, như màn vẽ cuối 23.5), nốt có dấu cộng chỉ cho nút Thêm bài 2 (23.3). Không đổi dữ liệu.

**T. Khóa bắt đầu từ Ngày 0.** Góp ý ngày 25/12/2026 (nguyên văn): "Khi bấm bắt đàu agyf hôm nay tức alf bắt đàu nagyf 0 luôn nhé chứ không abwts đàu angyf -1 tức alf bắt đàu nagyf nào mà ở t=chưng tỉnh chịn afl nagyf bắt đàu ấy.". Hiểu là: bấm bắt đầu hôm nay thì bắt đầu ở Ngày 0, là ngày được đánh dấu Ngày bắt đầu khóa trong mẫu, không phải Ngày -1. Đối chiếu mã 1.6a: `StartCourseScreen` đã chọn sẵn Ngày 0; nhưng Xếp khóa thiền (`AddRunScreen`) chọn sẵn ngày nhập khóa là ngày mai, nên với mẫu có Ngày -1 thì hôm nay thành Ngày -1 và hiện "Đang chạy". Ngày -1 trống chuông thì `Plan.of` vẫn cho khóa phủ trọn ngày, nên cả ngày im lặng. Làm như sau:
- Bắt đầu khóa hôm nay: luôn chọn sẵn Ngày 0; "Chọn ngày khác của khóa" chỉ có từ Ngày 0 trở đi.
- Xếp lịch trước: các ngày trước Ngày 0 không tính là khóa đang chạy, không có nhãn Đang chạy, không tô đậm ở lịch (mục Q).
- Ngày trước Ngày 0 có chuông (như Ngày -1 của mẫu 10 ngày) thì hôm đó vẫn kêu theo chuông chuẩn bị. Không có chuông thì chạy chuông ngày thường.
- Không đổi cơ sở dữ liệu. Khóa đã xếp trên máy đang dùng theo luôn cách mới.
- Test: Ngày -1 trống thì `Plan.of` trả về ngày thường; có chuông thì trả về Ngày -1; bắt đầu hôm nay ra Ngày 0 với mẫu có và không có Ngày -1.

**U. Khung áp dụng cho khóa đang chạy.** Góp ý ngày 25/12/2026 (nguyên văn): "VỚi giao diện cáo thông báo áp dụng cho khóa dang chyaj gì đó ấy có thya đổi thì mưới hiện mà nên vẽ lại chứ hiện tại đang bị dài úa không ổn đâu" và "có thể để nút áp dụng bên dưới text vhanrg hạn". Hiểu là: khung hiện suốt và quá dài, có thay đổi mới hiện, nút Áp dụng đặt bên dưới chữ. Bản 1.6a: `RunningCourseCard` (`ui/ProgramScreens.kt`) luôn hiện khi có khóa chạy bằng mẫu này, `InfoCard` xếp nút cạnh chữ nên chữ bị ép thành cột hẹp. Làm như sau:
- Chỉ hiện khi mẫu đã sửa sau lúc khóa bắt đầu, hoặc sau lần áp dụng gần nhất, ở những ngày còn áp dụng được (`Courses.applyRange`). Sửa ở Hôm nay không làm khung hiện, vì đó là sửa bản riêng của khóa.
- Cách biết: lưu dấu nội dung chuông của mẫu trong Prefs theo từng khóa, so với hiện tại. Không đổi cơ sở dữ liệu. Máy đang chạy khóa lúc nâng cấp thì lấy mẫu lúc đó làm mốc.
- Chữ: "Bạn vừa sửa mẫu này. Khóa đang chạy vẫn dùng chuông cũ.", nút rộng hết khung ở dưới, dấu X để bỏ qua; lần sửa sau lại hiện. Áp dụng vẫn từ ngày mai như hiện nay, bảng hỏi lại ghi rõ từ ngày nào đến ngày nào.
- `InfoCard` ở các màn khác có nút dài thì cũng cho nút xuống dưới chữ.
- Khung "Ngày bắt đầu khóa" thu lại thành nhãn "Bắt đầu" ở dòng Ngày 0. Đổi ngày bắt đầu vẫn ở ⋮ của từng ngày.

**V. Xem PIN đang dùng.** Góp ý ngày 25/12/2026 (nguyên văn): "với trong quản trị nên xem đưuọc phin hiện tịa nữa nhé chú không chỉ mỗi đỏi pin". Hiểu là: trong Quản trị cần xem được PIN hiện tại, không chỉ đổi PIN. Bản 1.6a chỉ lưu dạng băm (`data/Pin.kt`, `Prefs.pinHash`) nên không đọc lại được. Làm như mật khẩu cũ (`data/Admin.kt` `adminEnc`):
- `Pin.set` cất thêm một bản mã hóa bằng khóa trong Android Keystore của máy. Màn Mã PIN hiện 4 chấm, bấm con mắt mới hiện số; rời màn thì ẩn lại.
- PIN đặt từ 1.6a: nhập đúng một lần ở bất kỳ đâu thì cất bản xem lại. Chưa nhập thì màn Mã PIN có nút "Nhập PIN đang dùng".
- `Pin.clear` xóa cả bản mã hóa. Không đưa PIN vào bản sao lưu, Bell Remote, Lịch sử hay log. Không đổi cơ sở dữ liệu.
- Vào Quản trị vẫn chỉ chạm 10 lần dòng Phiên bản, không hỏi mật khẩu. Người vào được đây vốn đã bỏ hay đặt lại được PIN.
- Test: đặt rồi xem đúng số; PIN cũ chưa có bản mã hóa thì không hiện số sai; bỏ PIN thì mất cả hai; bản sao lưu không có PIN.

**X. Máy chủ luôn vào được.** Góp ý ngày 25/12/2026 (nguyên văn): "Máy chủ thì luôn ấn cài đặt 7 s để vao đưuọc chứ nhỉ". Góp ý sau, cùng ngày, thay ý trên: "Máy chủ thì hiện luôn chứ đâu cần 7s nhỉ?"; chủ dự án đã đồng ý cách làm dưới đây. Bản 1.6a: quyền tính theo `k_quyen` cho từng app, máy chủ không được tính riêng (`cloudflare/worker/src/khoa.js` `stateOf`), nên Bell Remote của máy chủ cũng phải tự cấp và nhập mã kích hoạt. Làm như sau:
- `RemoteSettingsScreen`: máy chủ có dòng "Khóa ngắn ngày" ở trên cùng, bấm là vào, không có "Xem thêm" (34.1). Đang chạy khóa thì vào thẳng màn phát (mục Z). Chỉ một khóa có bài thì bỏ qua màn chọn khóa 34.2, như 1.6a. Giữ chữ Cài đặt 7 giây vẫn vào được, không cần nhắc trong app.
- Máy chủ đã xác nhận rồi thì mất mạng vẫn hiện và vào được, trong hạn ngoại tuyến như máy được cấp.
- `Khoa.hello` ở Bell Remote gửi kèm danh tính đăng ký điều khiển từ xa. Worker xác thực danh tính đó và so với `masterId`; đúng là máy chủ thì trả trạng thái đã kích hoạt với mọi khóa đã có bài. Không tin cờ `master` do app tự báo.
- Tải bài và lưu lịch riêng cũng kiểm quyền theo cách trên.
- Bỏ quyền chủ, hoặc máy khác thành máy chủ, thì máy cũ mất quyền này như khi bị thu hồi. Quyền đã cấp riêng thì giữ.
- Chỉ áp dụng cho Bell Remote. App chuông, kể cả trên cùng điện thoại, vẫn cấp riêng và vẫn hỏi mật khẩu vào.
- Worker phải nhận được cả app 1.6a (không gửi danh tính thì chạy như cũ). Triển khai Worker trước khi ra app, giữ mọi binding.
- Test: máy chủ thấy mục ngay, không có Xem thêm; máy chủ vào được khi chưa cấp; app khác tự báo là máy chủ thì bị từ chối; mất quyền chủ thì hết vào.

**Y. Khóa ngắn ngày.** Tên chủ dự án đã chọn ngày 25/12/2026, tiếng Anh "Short courses", thay cho "Hướng dẫn thiền". Chỗ đặt (nguyên văn): "pahanf này thì ở menu hay chỗ nào phù hợp ấy nó cũng ẩn đi xổ ra mưới thấy". Làm như sau:
- `RemoteSettingsScreen`: nhóm Khác có thêm dòng "Xem thêm" ở cuối, bấm mới xổ ra mục "Khóa ngắn ngày". Rời màn Cài đặt là tự thu lại. Bấm mục này vào thẳng như giữ chữ Cài đặt 7 giây (`Khoa.knock`).
- Dòng "Xem thêm" chỉ có khi app đã kích hoạt. Máy chủ không dùng dòng này, mục hiện thẳng (mục X). App chưa được cấp thì màn Cài đặt như cũ, không có dấu hiệu gì. Bị thu hồi thì dòng này mất.
- Giữ chữ Cài đặt 7 giây vẫn dùng được; lần đầu nhập mã kích hoạt vẫn vào bằng cách này.
- `TwoView` có tiêu đề "Chọn khóa thiền", không có câu hỏi (mục AW).
- Phần chủ đổi chữ: "Quyền dùng khóa ngắn ngày", "App được dùng khóa ngắn ngày". Chưa đổi tên trong mã, đường Worker và bảng D1.
- App chuông: đề xuất giữ như cũ, không có mục, giữ 7 giây rồi nhập mật khẩu vào. Chốt theo Mẫu 26: chỉ Bell Remote có mục này.
- Test: chưa cấp thì không có "Xem thêm" và không có chữ "Khóa ngắn ngày"; kích hoạt thì có và mặc định thu gọn; thu hồi thì mất.

Các tên đã cân nhắc trước khi chốt "Khóa ngắn ngày": Âm thanh khóa thiền, Bắt đầu khóa thiền, Lời dẫn khóa thiền. Yêu cầu về tên (nguyên văn): "tên houwnsg dãn thiền ucngx không phù hợp mà chỉ là kháo thiền hay gì đó thôi tước là cái này sẽ là file âm thanh cuownsh dãn ấy đề xuất tên nhé", "KHoogn pahri dùng biểu hiện hành động và là danh từ thể hiện vào đay sẽ là vào để bật hướng dãn 1 kahos thiền".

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
- Bỏ (AI suy từ câu "Sẽ có set giwof và chọn chuông thôi", bảng Sửa chuông ở Mẫu 27.2 vẽ như vậy, giao diện đã duyệt): Các bài sau dời theo, Riêng bài này (Tự bấm, Tự động), Dời còn lại +5, Dời cho vừa. Đổi giờ bắt đầu cả khóa và Đặt về lịch mặc định chuyển vào ⋮.
- Tự bấm hay Tự động chọn ở bảng Bắt đầu khóa thiền; đang chạy vẫn đổi được như cũ.
- Công tắc tắt một bài: lưu trên máy cùng chỗ với cách phát riêng từng bài (`m-<khóa>`), không đổi Worker. Bài tắt thì bỏ qua khi chạy.
- Dòng "File âm thanh" ("File âm thanh · 8 file", tiếng Anh "Audio files") ở cuối danh sách, mặc định thu gọn. Tên cũ trong Mẫu 27, 36, 37 là "Bài của khóa". AI đề nghị chỉ hiện khi thiếu, chủ dự án chốt ngày 25/12/2026: "thôi tôi vẫn muốn để nhé và nói ten là file âm thanh". Mỗi file hai dòng: tên bài là dòng chính, dưới là tên file mp3 nguyên bản và thời lượng chữ nhỏ; bên phải là dấu đã có hoặc nút Tải về (40.5). Góp ý cùng ngày: "File âm thanh thì hiện tên file chứ nhỉ kiểu tên nguyen abnr file mp3 ấy", rồi chốt "OK nhé để 2 dòn như vậy tên file thì nhỏ thôi". Không để tên file làm dòng chính vì trong tên có giờ gốc, lệch với thời khóa biểu khác. Tên dài thì xuống dòng, không cắt. Danh sách giờ và bảng Chọn bài vẫn ghi tên bài. Trang Soạn khóa cũng hai dòng như vậy (40.6), và đổi "Kho bài của khóa này" thành "File âm thanh". Thiếu thì ghi "thiếu N file", xổ ra có nút Tải về từng bài; bảng Chọn bài cũng có nút này. Lần đầu vào khóa app vẫn tự tải đủ (`LoadView`), phần này phòng khi lỗi. Còn thiếu bài đang dùng trong lịch thì chưa bắt đầu được.
- Màn soạn khóa của app chủ (`CoursePage`) dùng chung khối và bảng này.
- Test: thêm, sửa, xóa, hoàn tác, tắt một bài; xóa file bài thì báo thiếu và tải lại được; lịch đã sửa ở bản 1.6a đọc đúng.

**AB. Khung ngang.** Góp ý (nguyên văn): "Có thể xoay nga lúc giao dienj đang pahts kháo thiền đẻ dễ tia nhé sẽ có nút chuển khung ngang". Màn đang phát có nút xoay ở góc trên. Khung ngang có thanh tua dài, −10 giây, +10 giây, dòng Tiếp theo, nút Khung dọc; các nút theo mục AQ, AR, AS. Đổi bằng `requestedOrientation` lúc đang ở màn này, rời màn thì trả về như cũ. Xoay không được làm ngắt bài đang phát. Kết thúc khóa chỉ có ở khung dọc để khỏi bấm nhầm. Test: xoay lúc đang phát, tua, xoay về, vẫn đúng chỗ.

**AC. Màn chạy khóa.** Góp ý ngày 25/12/2026 (nguyên văn): "Giao diện cài đặt thì như là ds chuông nwung giao dienj bắt đàu kháo thiền nó sẽ là giao diện báo và tiếp alf gì rồi bấm play là được" và "Kinwhunx thời gian hiện kiểu gì để vùa bấm xong có lỗi bấm lại vẫn đưuọc chứ khoogn lại chuyeenrn bài luôn nhé. Tự tư duy và chj thời gian hiện bài tếp thoe cho phù hợp". Bản 1.6a: phát hết là `KhoaRun.next(ended = true)` chuyển bài ngay. Góp ý thêm ngày 25/12/2026 (nguyên văn): "Dọc thì khoogn càn hiện tiếp thoe nữa.", "và là kieeyr sắp tdeens anhchj tiếp thoe thì hiện thông tin nahcj tiếp thoe là gì đó.", "kể cả bài trước chưa pahts thì khi bật app giao diện cũng sẽ hện luôn bài sẽ sáp pahts hạc như anof đó cách tính thì căn cứ vào xem 2 chuông nào gần hơn ấy" và "Có giwof hiện tịa có giwof sẽ phát chuông của file đó có tên giwof chuong gcos tên file nhỉ nhỏ". Đổi như sau:
- **Màn dọc hiện, từ trên xuống:** giờ hiện tại; tình trạng; "Giờ phát 14:30" là giờ của bài trong lịch; tên; tên file chữ nhỏ; giờ bấm phát. Màn ngang ghi giờ phát liền trước tên.
- **Chọn bài nào để hiện:** khi không có bài đang phát, tạm dừng hay đang giữ 5 phút, lấy bài có giờ gần bây giờ nhất, kể cả khi bài trước chưa phát. Ví dụ 11:10 và 14:30: tới 12:50 thì đổi sang bài 14:30. Cách đều thì lấy bài sau. Dùng một cách tính này cho lúc bắt đầu khóa, lúc mở lại app và lúc màn đang mở. Bài trước chưa phát vẫn có nút Phát bài trước.
- **Bài kế, màn dọc:** bình thường không ghi. Còn 5 phút tới giờ bài kế mà bài này chưa xong thì hiện dòng "Sắp đến 14:30 Bắt đầu thiền chung"; quá giờ thì thành "Đã đến giờ". Mốc 5 phút do AI chọn, chủ dự án chưa nêu con số. Màn ngang giữ dòng Tiếp theo vì góp ý chỉ nói màn dọc.
- **Lỗi thấy trong mã 1.6a, sửa cùng mục này:** để Tự động mà một bài bị trễ quá 2 phút (`St.LATE`) thì `KhoaRun.arm` không hẹn báo thức cho các bài sau, nên các bài sau không tự phát tới khi có người bấm. Cách mới phải hẹn báo thức cho bài kế cả khi bài trước chưa phát.
- Trạng thái mới `St.DONE`: phát hết bài thì giữ nguyên bài đó 5 phút, nút lớn thành Phát lại. Sau đó mới hiện bài kế. Bài kế sắp tới giờ thì chuyển sớm hơn, 2 phút trước giờ của nó; đã quá giờ thì chuyển ngay.
- Không còn Giữ để dừng (mục AQ). Đang bấm Tạm dừng mà để Tự bấm thì không tự chuyển; để Tự động thì tới giờ bài kế app phát bài kế.
- Tự động: đến giờ thì tự kêu như chuông, kể cả màn hình tắt hay app ở nền (báo thức `arm` và `KhoaService` đã có). Tự bấm: đến giờ chỉ hiện Đến giờ, không kêu, không rung. AI đề xuất rung nhẹ, chủ dự án chốt ngày 25/12/2026: "còn cái này thì không cần rung nhé".
- Đã sang bài kế vẫn có nút Phát lại bài trước, hoặc Phát tiếp bài trước nếu dừng dở. Đang tạm dừng mà có dòng bài kế thì có nút Phát luôn bài tiếp theo. Bỏ qua bài nằm trong ⋮ (mục AS), có Hoàn tác.
- Bài đang chờ bấm phát sớm được. Bài đang phát lấn sang giờ bài kế thì phát hết rồi mới tới bài kế, như bản 1.6a.
- Dưới tên file ghi giờ bấm phát (để Tự động thì ghi "Tự phát lúc") và giờ xong hoặc chỗ dừng.
- `Run` thêm: giờ bấm phát, giờ xong, bài trước và chỗ dừng của nó. Lưu cùng chỗ cũ, đọc được bản lưu của 1.6a. Báo thức `arm` phải hẹn cả mốc chuyển bài để Tự động vẫn đúng giờ khi máy ngủ.
- Vòng tròn các bài trong ngày bỏ đi, thay bằng nút phát lớn.
- Test: hết bài rồi phát lại trong 5 phút; bài kế cách dưới 5 phút; bài kế đã quá giờ; dừng dở rồi phát tiếp; tắt app giữa lúc giữ 5 phút; bài cuối trong ngày; Tự động phát đúng giờ sau khi giữ bài; mở app lúc 12:49 và 12:50 khi bài 11:10 chưa phát; cách đều hai giờ; bỏ lỡ nhiều bài liền; bắt đầu khóa giữa chừng; Tự động lỡ một bài thì bài sau vẫn tự phát; dòng Sắp đến hiện đúng từ 5 phút.

**AD. Nền tối khi chạy khóa.** Góp ý (nguyên văn): "Goa diện bấm bài dó nên để tối 1 chút và lcus đó ở trong thiền dduwongf sẽ tối. Nên các nút và thanh tua pahir nổi với nền tối. - quan tâm đến giao diện tối vào nhé. mạc định abwts đàu kháo là tự vào giao diện tối luôn". Mỗi lần bắt đầu khóa là đặt nền tối, dù app đang để Sáng; bảng xổ và danh sách bài mở từ màn này cũng tối. Vẫn có nút đổi sang nền sáng, chỉ giữ cho lần chạy đó. Màn lịch của khóa theo màu app. Độ tương phản trong mẫu: nút lớn trên nền từ 12 lần, chữ từ 10 lần, thanh tua trên nền từ 3,7 lần.

**AE. Tên bài, danh sách bài.** Góp ý (nguyên văn): "nói rõ là bài dang pahts alf bài gì file nào  - bấm lúc mấy h ,kiểu vây ròi có 1 khung chọn để thay bài nế muons ấy". Góp ý thêm (nguyên văn): "ô danh sach thì chỉ nên là 3 dấu agchj nagng ở trên góc thôi còn màn hình thì khoogn hiwuwj thong tin bài đang pahst ahojc sắt pahst luôn toeng ô danh sách", "ô ds thì chỉ có thời gian và tên coa giò đó như thiền chugn - kết thuc sthieenf chung ,... kiểu vậy", "à có thòi lwoungj nnhes", "nhwung khoogn có tên file thôi". Làm như sau:
- Trên màn, tên bài (`Bai.title`), tên file (`Bai.file`) chữ nhỏ bên dưới, và dòng bài kế khi có đều là chữ thường: không đóng khung, chạm vào không mở gì.
- Nút ☰ ở góc trên, có ở cả khung dọc và khung ngang, mở Danh sách bài. Mỗi dòng chỉ có giờ, tên bài, thời lượng; không có tên file. Bài đang phát được tô màu. Khung ngang xếp hai cột để thấy đủ tám bài.
- Nút ☰ ở bản 1.6a mở màn sửa giờ các bài trong ngày; lối đó chuyển vào ⋮ › Sửa giờ các bài hôm nay.
- Chọn một bài rồi phải bấm nút ở dưới mới đổi, để chạm nhầm không ngắt bài đang phát. Đang phát thì phát bài mới từ đầu; đang chờ thì chỉ thay bài, giữ giờ. Có Hoàn tác, trả về bài cũ đúng chỗ cũ. Chỉ đổi cho hôm nay, không sửa lịch của khóa. Bài chưa tải về thì có nút Tải về như mục AA.

**AF. Thanh kéo.** Góp ý (nguyên văn): "thanh kéo lê ở trên và nút pahst hây không thì đều có thanh kéo nhé" và "để nìu lúc kéo rồi mưới chọn phát đúng ddaonj cần ấy". Thanh kéo đặt trên nút phát, có ở mọi trạng thái: chờ, đến giờ, đang phát, tạm dừng, đã dừng, đã phát xong. Chưa phát thì kéo chỉ chọn chỗ, chữ dưới nút thành "Phát từ 1:30", bấm mới phát. Nút −10, +10 giây cũng dùng được lúc chưa phát. Kéo lúc vừa phát xong thì tính lại 5 phút giữ bài. Tự động đến giờ luôn phát từ đầu bài, để lỡ kéo nhầm không mất đoạn đầu. `KhoaRun.seek` hiện chỉ nhận khi đang phát: mở cho mọi trạng thái, `play` bắt đầu từ `pos`; độ dài lấy từ `Bai.ms`. Test: kéo rồi phát ở từng trạng thái; kéo rồi để Tự động tới giờ.

**AG. Âm lượng.** Góp ý ngày 25/12/2026 (nguyên văn): "âm thanh thì tự bấm nút của ddienj thoại thôi là được. và áp dụng qua phát nahcj thôi vì lcus đó cầm chuông mà và cũng cắn thì khoogn pahts qua loa" và "để không cần cáo cài đặt âm lượng nữa.". Làm như sau:
- Bỏ `VolumeRow` ở cả khung dọc và khung ngang. Không thêm cài đặt âm lượng nào khác.
- Đang ở màn này thì nút âm lượng của điện thoại chỉnh tiếng nhạc, kể cả lúc chưa phát (`volumeControlStream = STREAM_MUSIC`); rời màn thì trả về như cũ. Không đụng tới âm lượng chuông trong Cài đặt.
- AI hiểu phần sau của góp ý là: trong khóa thì chuông đang nghỉ nên nút chỉ tác động tới nhạc; cắm loa hay tai nghe ngoài thì không phát ra loa điện thoại. Chờ chủ dự án xác nhận. Bản 1.6a đã chạy như vậy: `KhoaRun.hold` cho chuông nghỉ, nhạc phát theo đường tiếng của máy, rút dây hay mất Bluetooth thì tạm dừng (`KhoaService.noisy`). Không cắm gì thì vẫn phát ra loa điện thoại.
- Test: không còn nút âm lượng; rút tai nghe thì tạm dừng; rời màn thì nút âm lượng về như cũ.

**AH. Màn trực.** Chủ dự án hỏi ngày 25/12/2026 (nguyên văn): "dời giwof chuông còn lại có cần không nhỉ và màn trực có càn không?". Phần dời giờ đã thành mục N. Phần Màn trực AI trả lời là không cần, hỏi lại hai lần, chưa có trả lời; trước Lần 46 chỉ ghi ở sổ bàn giao, chưa có trong kế hoạch này. **Chủ dự án chốt bỏ ngày 25/12/2026** ("Theo đề xuất, đẩy luôn"). Bỏ Màn trực (`ui/DutyActivity.kt`, đồng hồ to luôn sáng), vì chuông không phụ thuộc màn này và Hôm nay đã hiện chuông kế tiếp. Giữ Ghim màn hình và Dùng app làm màn hình chính, chuyển ra Cài đặt. Không đổi dữ liệu, bản sao lưu. Mẫu Cài đặt mới: 43.2 đến 43.5, chờ duyệt. Bỏ luôn dòng "Mở màn trực" trong ⋮ ở Hôm nay, chữ "Màn trực" cạnh dòng Máy sẵn sàng (16.3 đến 16.5), và phần PIN để thoát Màn trực; sửa mục 8 của hướng dẫn và hướng dẫn quản trị, tiếng Việt và tiếng Anh, cho khớp.

Theo Mẫu 43, khi được bảo viết mã:
- Cài đặt có nhóm "Máy đặt cố định" ngay dưới Nhạc chuông và Chống bấm nhầm, gồm hai dòng. "Dùng app làm màn hình chính" là công tắc: bật thì gọi hộp hỏi của điện thoại (`HomeMode.requestIntent`, máy dưới Android 10 thì mở trang cài đặt), tắt thì `HomeMode.stop`; người dùng bấm Hủy thì công tắc vẫn tắt. "Ghim màn hình" mở trang đang có (`PinScreen`), không đổi trang đó.
- Đang dùng làm màn hình chính thì dòng Ghim màn hình mờ đi, ghi "Tắt vì đang dùng làm màn hình chính".
- Hai dòng này không hỏi mã PIN, giống bản 1.6a. Bỏ `HomeBlock`, `DutySettingsScreen`, `Sub.Duty`, công tắc "Thoát phải nhập mã PIN"; cài đặt `dutyPin` cũ để yên, không đọc nữa.
- Bỏ chữ "và thoát màn trực" trong câu giải thích mã PIN của Bell Remote (`remote/RemoteScreens.kt`).
- Test đang gọi Màn trực (`GuideTest`, `HomeModeTest`, `SuaGiaoDienTest`) đổi sang màn mới, ghi rõ lý do, không xóa phần kiểm tra Ghim và màn hình chính.

**BB. Giờ 12 giờ hoặc 24 giờ.** Góp ý ngày 25/12/2026 (nguyên văn): "thêm vào nwaux là có thể chuản đổi thời gian sang hệ PM và AM hệ 12 giwof ấy ở cài đạt nhé". Làm như sau:
- Cài đặt có dòng "Kiểu giờ": "24 giờ" (mặc định, như hiện nay) hoặc "12 giờ (AM/PM)". Lưu trong Prefs, có trong bản sao lưu.
- Chỉ đổi cách hiện: 14:30 thành 2:30 PM ở Hôm nay, Khóa thiền, màn chuông kêu, thông báo, widget, và ô nhập giờ. Giờ lưu trong dữ liệu, nhật ký và lệnh Bell Remote không đổi.
- Giờ nằm trong tên chuông của mẫu ("Thiền chung 14:30") là chữ của tên, khi hiện thì đổi theo; tên lưu giữ nguyên.
- Mỗi máy chọn riêng; Bell Remote theo lựa chọn của chính nó.

**E, nhắc lại ngày 25/12/2026** (nguyên văn): "ở giao diện hôm nay của ngày 1 chỉ riêng kháo 10 nagyf sẽ có chọn đổi 1 cách rễ dàng chuyển cthiwnf chung từ 14: sang 14; 30 nhé". Đúng như Mẫu 16.3, 16.4: nút chọn 14:30 | 14:00 ở Hôm nay của Ngày 1, chỉ khóa 10 ngày, đổi qua lại được.

**AK. Khóa mới nối vào ngày cuối khóa trước.** Góp ý ngày 25/12/2026 (nguyên văn): "Ví dụ chạt kahso 1 nagyf mà chuông đầu trùng thì tự bỏ qua 2 chuông đó ấy. Xme xét cái này nhé và chỉ trong TH vào nagyf cuối kahos thôi sẽ có hỏi đẻ xác nahanj ấy". Bản 1.6a: hai khóa chung một ngày thì `Plan.of` cắt ngày ở chuông đầu của khóa sau, và `Courses.fit` không cho xếp nếu khóa trước còn chuông sau mốc đó. Khóa 1 ngày xếp vào Ngày 11 của khóa 10 ngày bị chặn vì 5:00 đứng trước 6:30. Làm như sau:
- **Khi nào hỏi:** chỉ khi ngày đầu của khóa này đúng là ngày cuối của khóa kia và chuông chồng nhau, xếp khóa nào trước cũng vậy. Bấm Lưu mới hỏi. Ngày khác thì lưu luôn, đủ chuông, không hỏi. Trùng từ hai ngày trở lên vẫn báo trùng lịch như 1.6a.
- **Bỏ chuông nào:** mẫu có sẵn tự khai giờ khai khóa (Khóa 1 ngày 8:50, trẻ em 9:25), bỏ mọi chuông trước giờ đó. Với Khóa 1 ngày là **ba** chuông: 5:00 Dậy, 5:20 Thiền chung, 7:00 Ăn sáng. Chủ dự án nói "2 chuông"; chuông 7:00 cũng phải bỏ vì khóa trước đã gọi ăn sáng lúc 6:30 và Doha còn phát tới 7:22. Mẫu không khai giờ này (người dùng tự tạo) thì bỏ các chuông của khóa sau đứng trước lúc chuông cuối của khóa trước kêu xong. Bỏ rồi vẫn còn chồng thì báo trùng chuông như 1.6a.
- **Câu chữ (Mẫu 29.2):** "Bỏ 3 chuông đầu bị trùng?", kê giờ và tên từng chuông sẽ bỏ, "Khóa 1 ngày kêu từ 8:50. Chỉ bỏ ở lần xếp này, mẫu khóa giữ nguyên."; nút "Bỏ 3 chuông và lưu" và "Chọn ngày khác". Số chuông, giờ, tên khóa lấy theo dữ liệu thật.
- **Lưu ở đâu:** mốc giờ cắt ghi vào cột lựa chọn của lịch khóa (cột đã thêm cho mục E), không thêm cột. `Plan.of` dùng mốc này làm chỗ chia ngày chung; `fit` và `compare` chỉ xét chuông của khóa sau từ mốc trở đi. Không sửa mẫu, không xóa chuông nào.
- Khóa trước bị dừng, dời hay xóa thì ngày đó không còn chung, các chuông đã bỏ tự kêu lại. Dời khóa sang ngày chung khác thì hỏi lại.
- "Bắt đầu khóa thiền ngay hôm nay" rơi vào ngày cuối khóa trước cũng hỏi như vậy, và chỉ kể các chuông chưa tới giờ. Bell Remote dùng chung hai màn này. Hôm nay hiện hai nhóm như 1.6a, nhóm sau ghi "từ 8:50".
- Ngày cuối về chuông ngày thường (mục G) nhường cho khóa mới: từ 8:00 đến 8:50 không có chuông.
- Test: Khóa 1 ngày vào Ngày 11 kêu đúng 4:00, 4:20, 6:30 rồi 8:50, không có 5:00, 5:20, 7:00, có và không có Doha; ngày thường thì đủ 13 chuông và không hỏi; chọn ngày khác thì không lưu gì; xếp khóa trước sau khóa sau; xóa khóa trước thì đủ chuông lại; trẻ em 1 ngày; mẫu tự tạo; bản sao lưu giữ mốc.

**AL. Chiều cao ô chuông.** Góp ý ngày 25/12/2026 (nguyên văn): "Các chuông - các ô chuông thì pahir cao thêm chút nữa nhé chứ giwof chiều cao từng ô thời gian đang bị nhỏ quá và cảm giác bị dài quá" và "tạo goa diện hôm nay để xme thưa ra nhienf ntn nhé. hơn chút thôi khoogn nhìn lại xấu quá". Bản 1.6a: `ui/BellCard.kt` đặt cao tối thiểu 50 dp, đệm trên dưới 5 dp; danh sách ở Hôm nay cách nhau 5 dp. Mẫu 30 đặt ba mức cạnh nhau, chữ giữ nguyên cỡ:

| Mức | Cao | Cách nhau | Thấy trọn trên màn 360 x 800 |
|---|---|---|---|
| 30.1, như 1.6a | 50 dp | 5 dp | 11 chuông |
| 30.2 | 54 dp | 6 dp | 10 chuông |
| 30.3, **đã chọn** | 58 dp | 6 dp | 9 chuông |

- `BellCard` dùng chung cho Hôm nay, các ngày của mẫu khóa và Bell Remote, nên đổi một chỗ. Danh sách ngày của mẫu khóa đang cách nhau 8 dp, giữ nguyên. Lịch Khóa ngắn ngày (mục AA) dùng lại ô này nên cao theo.
- Chủ dự án chọn mức 58 ngày 25/12/2026, 11:48 (nguyên văn): "Mức 58". Các danh sách chuông khác dùng cùng mức. Tên chuông dài hay cỡ chữ lớn thì ô vẫn tự cao thêm như bây giờ.

**AM. Chuông đã kêu vẫn sửa giờ được.** Góp ý ngày 25/12/2026, 11:49 (nguyên văn): "chuong kêu rồi mạc định sẽ ản mà mờ đi nwhugn vẫn sẽ bấm thay dooit bật agtws dudocj để sẽ ấp dụng cho các nagyf tiếp thoe nhé. Kiểu hô nay alf nagyf 3 nwung tôi musoosn sử 1 chuông vào lcus 5h nên cần bật ắt được và để nó sẽ có tỳ chịn luuw tahy đkỉ chocas nagyf kahcs nữa ấy". Bản 1.6a (`ui/TodayScreen.kt`, `ui/BellCard.kt`): chuông đã qua thu vào một dòng, bấm Hiện mới xổ ra, có làm mờ; chạm vào sửa được, nhưng công tắc bị thay bằng dấu tích nên không bật tắt được, và "Đổi cho" chọn sẵn chỉ ngày này, là ngày không còn tác dụng. Làm như sau:
- **Đổi chốt ngày 25/12/2026, 12:42 đến 12:44.** Nguyên văn: "OK thế thì sẽ không tắt tắt bật chuông nữa nhé. Những có bấm vào đê ehcinhr giwof đưojc không nhỉ", "Vì nhiều khi là ngày gioonhs nhau nên sẽ còn ngày sau đó niwac ấy", "Hiện của rnagyf 4 thì ẩn quả sswx khó cho ngưoif dùng", "Ngưoif dùng sẽ không hiểu như vậy đâu dễ nhầm lẫn"; phương án đơn giản dưới đây thì "OK nhé phiwong ná này ok đó". Bỏ cách cũ là giữ công tắc ở chuông đã kêu.
- Vẫn thu gọn lúc mới mở. Bấm Hiện thì chuông đã kêu mờ đi, có dấu ✓, ghi đủ nhạc như chuông chưa kêu ("✓ 9 tiếng chuông"). Không có công tắc. Chuông không kêu thì ghi "Không kêu", màu đỏ.
- **Chạm vào ô** là mở bảng Sửa chuông y như chuông thường, không nhắc số ngày, không có nút Sửa riêng, không có dòng giải thích.
- **Bấm Lưu** mới khác: hỏi "Đổi từ khi nào?", câu dẫn "Hôm nay chuông này đã kêu rồi.", hai lựa chọn "Chỉ ngày mai" (ở trên) và "Tất cả các ngày sau" (ở dưới), thứ tự theo mục AP, dòng nhỏ ghi ngày dương lịch, ví dụ "8 ngày, từ 25/12 đến 01/01". Không chọn sẵn. Ngày kế tiếp có chuông này không phải ngày mai thì ghi ngày thật, ví dụ "Chỉ 27/12". Xóa thì hỏi "Xóa từ khi nào?". Chỉ còn một ngày thì lưu luôn, không hỏi. Có Hoàn tác.
- **Hôm nay giữ nguyên,** không ghi vào hôm nay, để đổi sang giờ muộn hơn không làm chuông kêu lại. Muốn kêu thêm hôm nay thì thêm chuông mới.
- Lưu xong thì vẫn ở màn Hôm nay, dưới tên chuông ghi thêm "Từ mai: 04:25", "Ngày mai: 04:25" hoặc "Từ mai: đã xóa". Chạm lại thì bảng mở với giờ mới.
- **Muốn tắt cho ngày mai:** bấm mũi tên sang ngày mai rồi gạt công tắc ở đó; đổi ngay, chỉ ngày đó, như bản 1.6a.
- **Chuông chưa kêu:** chủ dự án chốt ngày 25/12/2026, 12:32: "Tắt ngay nhé". Gạt công tắc là tắt hay bật ngay, chỉ cho hôm nay, không hỏi, như bản 1.6a; báo "Đã tắt cho hôm nay", có Hoàn tác. Sửa giờ, xóa chuông chưa kêu thì vẫn hỏi cho ngày nào, theo mục R.
- **Ngày cuối khóa, hoặc không còn ngày sau nào có chuông này:** chạm vào thì báo không còn ngày nào có chuông này, có nút Mở mẫu khóa để sửa cho các khóa sau.
- Ngày thường: chuông đã kêu chỉ có một lựa chọn là đổi cho mọi ngày thường từ mai, nên hỏi lại một lần. **Bẫy:** hôm nay chưa có bản riêng thì sửa chương trình gốc là hôm nay đổi theo; phải tạo bản riêng của hôm nay trước (`TodayEdit`).
- **Bẫy:** `BellScope.apply` luôn ghi ngày đang xem trước rồi mới lan sang ngày khác; cần cách gọi bỏ qua hôm nay. Ngày sau đã đổi giờ thì `twin` (cùng giờ, cùng tên) không nhận ra nữa: tìm thêm theo cùng tên, gần giờ nhất, không trùng với chuông khác của hôm nay.
- Bell Remote dùng chung màn này. Không đổi cơ sở dữ liệu.
- Test: chuông đã kêu không có công tắc; đổi giờ chuông 4:20 đã kêu cho tất cả các ngày sau thì lịch sử và chuông hôm nay không đổi, mai kêu giờ mới; chỉ ngày mai thì ngày kia vẫn giờ cũ; đổi sang giờ còn ở phía trước thì hôm nay không kêu lại; đổi giờ rồi sửa tiếp từ hôm nay; xóa; Hoàn tác; ngày cuối; ngày chung hai khóa; ngày thường.

**AN. Gộp ngày.** Góp ý ngày 25/12/2026, 11:53 (nguyên văn): "Phần cài đạt chương trình mẫu thì có chỗ atchs rồi nwhung chứ co chỗ goppj ấy . atacs là ác nagyf đã gộp rồi thì có chọn tahcs còn này chưa tahc thì chũng càn co chỗ gộp nhé" và "ý alf tách xon ròi ahocj chnj gọ nagyf dược nhé. Giipj thì chọn mẫu gpwj thoe mâu chung hay theo nagyf vừa gộp kiểu vậy". Góp ý thêm lúc 12:07, 12:08: "Ủa phần gộp có cả ở giao diện chỉnh sửa màu chương trình nữa ấy" và "Nhẫn giwux ngày thì nên cho tách với gộp luoonnnhes", kèm ảnh chụp bản 1.6a: màn đang mở nhóm Ngày 1–3, 5–9 và màn Kiểu ngày. Bản 1.6a (`ui/ProgramScreens.kt` `ProgramDayScreen`, `DayMenu`; `data/DayOps.kt` `DayGroups`): nhóm ngày có "Tách một ngày ra sửa riêng"; ngày riêng chỉ có "Gộp lại với các ngày giống" khi chính ngày đó từng được tách tay, và đã sửa chuông sau khi tách thì bấm cũng không gộp được. Ngày vốn khác chuông thì không có lối nào. Nhóm ngày ở ⋮ của mẫu khóa (mục I) gộp được nhưng nằm chỗ khác. Làm như sau:
- **Có ở những màn nào,** cùng tên gọi, cùng cách hỏi:

| Màn | Lối vào |
|---|---|
| Danh sách Kiểu ngày của mẫu khóa (32.6, 32.7) | Mỗi ô ngày có nút ⋮ thay mũi tên; giữ lâu vào ô ra cùng menu. Chạm vào ô vẫn mở ngày đó |
| Đang mở một ngày hay một nhóm để sửa chuông (32.1, 32.5) | ⋮ ở góc trên |
| Cả mẫu khóa (32.8) | ⋮ › "Gộp, tách ngày", thay "Nhóm ngày" của mục I (22.2, 22.3): chạm chọn nhiều ngày hoặc gõ, rồi Gộp hay Tách riêng; có "Để app tự nhóm lại" |
| Từng ngày (lưới ngày ở cuối màn 1.6a) | ⋮ của ngày, dùng chung `DayMenu` nên có luôn |
| Chương trình ngày thường nhiều ngày | Như trên, vì dùng chung `ProgramScreen`, `ProgramDayScreen`. Chỉ một ngày thì không có |
| Tạo mẫu khóa | Không cần: mẫu mới chưa có chuông nên app để chung một nhóm, tạo xong vào thẳng danh sách Kiểu ngày |
| Bell Remote | Dùng chung các màn trên |

- **Nhóm** thì có "Tách một ngày ra sửa riêng" rồi "Gộp với ngày khác". **Ngày riêng** thì có "Gộp với ngày khác" (thay "Gộp lại với các ngày giống"), không có Tách, như menu của app vẫn ẩn dòng không dùng được. Mẫu chỉ có một ngày thì không có cả hai.
- Gộp, tách từ danh sách Kiểu ngày thì ở lại danh sách; từ màn đang mở ngày thì ở lại ngày đó.
- Bấm vào hiện các ngày và nhóm còn lại, gần giống nhất lên đầu, ghi "Chuông giống nhau, gộp luôn" hoặc "Khác 4 chuông". Chạm một dòng là chọn; hoặc gõ ngày, cách gõ như mục I (`2, 3, 5-9`).
- **Hai bên giống nhau:** gộp luôn, không hỏi. Giống nghĩa là chỉ khác giờ thiền ngắn cuối ngày và bài Doha.
- **Hai bên khác nhau:** hỏi "Lấy chuông theo bên nào?": "Theo mẫu chung, Ngày 2–3, 5–9" (chọn sẵn, là bên đông ngày hơn) hoặc "Theo Ngày 4" (ngày vừa gộp). Dưới mỗi lựa chọn ghi ngày nào đổi, đổi mấy chuông, chuông nào đổi giờ, bỏ, thêm; dài quá năm dòng thì ghi "và N chuông nữa". Hai bên đều một ngày thì ghi "Theo Ngày 10", "Theo Ngày 11". Gõ nhiều ngày thuộc ba kiểu trở lên thì mỗi kiểu một lựa chọn.
- Giờ thiền ngắn cuối ngày, bài Doha và nhãn của từng ngày giữ nguyên. Ngày không có chuông thiền ngắn mà lấy theo ngày có thì nhận giờ của bên đó.
- Có Hoàn tác, trả cả chuông lẫn cách nhóm. Hỏi mật khẩu như khi sửa chuông. Chỉ đổi mẫu khóa; khóa đang chạy theo mục U.
- Nhóm ghi vào `dayGroups` dạng `5+6+7` như mục I. Gộp một phần của nhóm khác thì phần còn lại của nhóm đó giữ nguyên là một nhóm. Tách ngày giữ như 1.6a, thêm Hoàn tác.
- Test: gộp Ngày 4 vào Ngày 2–3, 5–9 theo từng bên rồi Hoàn tác về đúng như cũ; gộp Ngày 1 không hỏi; tách, sửa một chuông rồi gộp lại; gõ một phần của nhóm; Ngày 10, 11 có số chuông khác; giữ lâu vào ô ra menu mà không mở ngày; chọn nhiều ngày rồi tách, gộp lại, tự nhóm lại; nhãn, Doha, thiền ngắn không đổi.

**C, D. Tên hai thứ tiếng.** Dịch lúc hiện, dữ liệu vẫn lưu tiếng Việt. `Db.kt` `Program.label` và `shownLabel` mới dịch 2 tên chương trình và 3 nhãn; tên chuông chưa dịch. Bảng dịch lấy ở `banDich`, tách giờ ở cuối tên chuông, bỏ qua đuôi "(2)". Tên người dùng tự đặt giữ nguyên. Phải tra được hai chiều: hiện nay `ProgramOps.duplicate` và ô đổi tên lấy tên đã dịch, máy để tiếng Anh sẽ ghi tên tiếng Anh vào dữ liệu. "Departure day" ở `Db.kt` dòng 98.

**AO. Màn Hôm nay gọn hơn.** Góp ý ngày 25/12/2026, 12:46 đến 12:47 (nguyên văn), kèm ảnh chụp bản 1.6a: "Ở màn hình hôm này ấy khi ngày không có kháo thiền thì cũng hiện ngày căn giwux nhé. Và nêua và máy sẵn sàng thì không cần ghi gì đâu chỉ khi lỗi thì mới báo thôi", rồi "Đăng kêu ra xx nên có nhé chỉ máy swnx snag rhif không hiện niwax thôi" và "Hình iocn loa phái trưics câu đó". Bản 1.6a (`ui/TodayScreen.kt`): tên ngày chỉ căn giữa khi `canArrows`; dòng "Máy sẵn sàng · tên loa · Màn trực" chỉ hiện khi không có lỗi nào. Làm như sau:
- Ngày không có khóa: tên ngày và dòng dưới căn giữa màn, bên trái chừa một khoảng bằng nút ⋮. Lịch chỉ có một ngày thì không có mũi tên.
- Bỏ chữ "Máy sẵn sàng", dấu ✓ và nút Màn trực (mục AH). Còn một dòng nhỏ, màu xanh như dòng cũ: hình loa (`Ico.Vol` đang có) rồi "Kêu ra: Loa điện thoại" hoặc "Kêu ra: tên loa". Một dòng, tên dài thì cắt bằng dấu ba chấm. Bỏ chữ "Bluetooth:" đứng trước tên loa.
- Có lỗi (chuông không kêu, máy hạn chế app, thiếu nhạc) hay đang tạm tắt thì dòng báo hiện như bây giờ, và dòng loa vẫn còn bên dưới. Đang xem ngày khác thì không có dòng loa.
- **Bẫy:** `Output.pick` luôn trả về loa điện thoại khi chọn Loa điện thoại, dù cài đặt này phát cả hai khi có loa ngoài. Lúc đó ghi cả hai: "Kêu ra: Loa điện thoại và tên loa".
- Danh sách thu gọn ghi "4 chuông đã qua" như bản 1.6a, không phải "đã kêu" như các mẫu cũ, vì có thể có chuông đã tắt từ trước.
- **Loa Bluetooth chưa nối hay bị ngắt (33.3):** không có dòng báo đỏ; dòng loa tự đổi thành "Kêu ra: Loa điện thoại", vẫn màu xanh. Chủ dự án chốt ngày 25/12/2026, 12:53: "Không cần nhé dòng này màu xanh là đưojcnhes", thay lựa chọn "Có, báo đỏ" ngay trước đó.
- Bell Remote không có dòng loa, chỉ đổi phần căn giữa. Không đổi cơ sở dữ liệu.
- Test: ngày không khóa căn giữa ở chữ lớn; nối, ngắt loa thì dòng loa đổi ngay; hai kiểu cài đặt loa; tên loa dài; có lỗi thì còn đủ hai dòng; xem ngày khác.

**AP đến AT. Chỗ dễ bấm nhầm.** Chủ dự án hỏi ngày 25/12/2026 (nguyên văn): "Tư duy xem còn phần nào mà sẽ khó kahwn traong thao tác với ngưoif dùng nhỉ?". AI nêu 6 chỗ, chủ dự án duyệt 5, bỏ ý rung khi đến giờ. Mẫu 35. Các con số (8 giây, 5 giây, cỡ nút) do AI chọn. Chỗ nào khác Mẫu 22, 28, 31 thì theo Mẫu 35.

**AP. Thứ tự lựa chọn.** Chuông chưa kêu: "Chỉ hôm nay" rồi "Hôm nay và các ngày sau". Chuông đã kêu: "Chỉ ngày mai" rồi "Tất cả các ngày sau". Hỏi khi xóa, và hỏi ở ngày thường, cũng để một ngày ở trên. Không chọn sẵn. Test: thứ tự ở cả bốn trường hợp sửa, xóa, đã kêu, chưa kêu.

**AQ. Chỉ còn Tạm dừng.** Bỏ nút Giữ để dừng ở khung dọc và khung ngang, bỏ trạng thái đã dừng riêng.
- Tạm dừng nhớ đúng chỗ; nút lớn thành "Phát từ 12:00". Có thêm "Phát từ đầu", đặt dưới hai nút 10 giây; khung ngang đặt bên trái. Bấm Phát từ đầu thì cũng có nút Về chỗ cũ (mục AR).
- Để Tự bấm: tạm dừng thì ở nguyên bài đó, không tự chuyển. Muốn sang bài khác thì Phát luôn bài tiếp theo (khi còn 5 phút), Bỏ qua bài này trong ⋮, hoặc chọn ở ☰. Để Tự động: tới giờ bài kế thì phát bài kế.
- Bản lưu của 1.6a hay buổi đang dừng dở mở lại thì về tạm dừng, đúng chỗ.
- Test: tạm dừng rồi phát tiếp, phát từ đầu; tạm dừng qua giờ bài kế ở cả hai cách phát; tắt app lúc tạm dừng.

**AR. Về chỗ cũ.** Đang phát mà kéo thanh nhạc lệch từ 5 giây trở lên thì hiện nút "Về chỗ cũ 12:00", 8 giây sau tự ẩn. Kéo nhiều lần liền thì vẫn về chỗ trước lần kéo đầu. Chưa phát hoặc đang tạm dừng thì không có nút, vì lúc đó là chủ ý kéo để chọn đoạn (mục AF). Chỗ của nút chừa sẵn nên màn không xô lệch. Test: kéo một lần, hai lần, về đúng chỗ; hết 8 giây; sang bài khác thì mất.

**AS. Bỏ qua bài và nút 10 giây.** ⋮ có "Bỏ qua bài này", dòng nhỏ ghi tên bài, nằm trên cùng, cách xa Kết thúc khóa. Có khi bài đang chờ, đến giờ hoặc đang tạm dừng; đang phát, đã phát xong thì không có. Có Hoàn tác. Khung ngang không có ⋮ nên phải về khung dọc. −10 giây, +10 giây cao 60 dp, chữ 17 sp, chỉ hai nút này một hàng. Test: có, không có dòng này theo từng trạng thái; Hoàn tác về đúng bài và đúng chỗ dừng.

**AT. Báo chỗ vào.** Nhập đúng mã kích hoạt ở Bell Remote thì hiện "Lần sau vào ở Cài đặt, Xem thêm", nút Đã hiểu. Hiện một lần, bấm mới mất. Máy chủ không có vì mục hiện thẳng (mục X); App chuông không có vì vẫn giữ 7 giây. Bị thu hồi rồi kích hoạt lại thì báo lại. Test: báo đúng một lần; máy chủ và App chuông không báo.

**AU. Màn hình luôn sáng.** Góp ý ngày 25/12/2026 (nguyên văn): "Mnaf hình kháo thiền đang chyaj nếu là bấm thủ coocng ấy. Nó luôn sáng nhé. Còn tự động phát thì không cần luôn sáng". Bản 1.6a không giữ sáng ở màn này. Làm như sau:
- Để Tự bấm: đang mở màn chạy khóa thì màn hình không tự tắt, cả lúc chờ, đến giờ, đang phát, tạm dừng, khung dọc và khung ngang. Dùng `FLAG_KEEP_SCREEN_ON` như `RingActivity`, không cần thêm quyền.
- Để Tự động: màn hình tắt theo cài đặt của điện thoại, bài vẫn tự phát đúng giờ (mục AC). Đổi cách phát trong ⋮ thì đổi theo ngay.
- Hết bài hôm nay, kết thúc khóa hoặc rời app thì thôi giữ sáng. Người dùng bấm nút nguồn vẫn tắt được màn hình. Không đụng tới độ sáng của máy, không thêm cài đặt.
- Áp dụng cho cả hai app.
- Test: có giữ sáng ở từng trạng thái khi Tự bấm; không có khi Tự động; đổi qua lại; hết bài, kết thúc, rời màn thì bỏ.

**AV. Màn chạy khóa rút gọn.** Góp ý ngày 25/12/2026 (nguyên văn): "Man fhinhf dịc bị nhieuf thông tin quá ví dụ / 11:22 là giwof hinrj tại / 11;10 Hướng dẫn Vipasaana / tên file / thnah tua / nút dạm dừng và phát." Chỉ đổi khung dọc; khung ngang giữ theo 35.7. Chỗ nào khác mục AC, AQ, AS và Mẫu 28, 35 thì theo mục này.
- **Luôn có:** giờ hiện tại, "11:10 Hướng dẫn Vipassana", tên file chữ nhỏ, thanh nhạc, nút lớn; ba nút ở góc trên giữ như cũ.
- **Bỏ khỏi khung dọc:** nhãn Đang phát, Tiếp theo; chữ "Giờ phát"; dòng "Bấm phát lúc"; dòng "Tự bấm, Tự động" (có trong ⋮); hai nút 10 giây (còn ở khung ngang).
- **Chữ dưới nút lớn** chỉ có khi cần: "Chưa đến giờ" (nút có viền), "Đến giờ, bấm để phát" (nút đậm), "Phát lại". Đang phát và tạm dừng thì không ghi gì.
- **Dưới nút lớn mỗi lúc nhiều nhất một nút:** Về chỗ cũ, hoặc Phát từ đầu khi tạm dừng, hoặc Phát luôn bài tiếp theo khi đang tạm dừng mà còn 5 phút tới giờ bài kế. Dòng "Sắp đến" chỉ có trong 5 phút cuối.
- "Phát lại bài trước" chuyển vào ⋮, dưới Bỏ qua bài này.
- Nút lớn vẫn có tên cho trình đọc màn hình ở mọi trạng thái.
- Test: chữ hiện đúng theo từng trạng thái; không quá một nút phụ; tên bài dài xuống dòng, không cắt.

**AW. Chọn khóa thiền.** Góp ý cùng tin (nguyên văn): "Dao diện kia thì cá câu hoomnayf dùng kahos anof không hợp và là chọn khóa thiền hay chọn loại kahos ấy ." Tiêu đề màn là "Chọn khóa thiền", tiếng Anh "Choose a course", bỏ câu "Hôm nay dùng khóa nào?". Tên mục trong Cài đặt vẫn là "Khóa ngắn ngày". Nút "Bắt đầu khóa thiền" nằm cuối màn lịch của khóa (27.1, vẽ lại ở 36.2), không đổi.

**AX. Nhiều thời khóa biểu.** Góp ý ngày 25/12/2026 (nguyên văn): "nếu về sau kháo 1 nagyf có nhiều keieur thời kháo biểu thì sau.""Có lại bắt đàu lúc 9j có loại abwts đàu lcus 8h30 coa loại sowmhown ay muộn hon wthif sao?" và "Am thanh thì đương nhiên chugn 1 nộ mp3 thôi nhwung bộ giwof khác nhau ấy". Bản 1.6a: mỗi khóa chỉ có một lịch (`k_khoa.lich`), mỗi app một lịch riêng cho mỗi khóa (`k_lich`, `m-<khóa>`). Tên gọi do chủ dự án chốt cùng ngày: "Còn bộ giwof thì nên đỏi đi keiemr thời kháo biểu hay là giò đó chũ bộ giwof là văn nói thôi". Tiếng Anh "Timetable". Làm như sau:
- **Người dùng:** đầu màn lịch của khóa có dòng "Thời khóa biểu, Bắt đầu 9:00" (40.1). Bấm vào chọn cái khác, danh sách đổi giờ ngay (40.2, 40.3). Nhớ cái dùng lần trước trên từng máy. Bảng Bắt đầu khóa thiền ghi rõ thời khóa biểu đang dùng (40.4). Dòng Thời khóa biểu luôn hiện, kể cả khi khóa mới có một, vì nút Thêm nằm trong đó; bảng Bắt đầu chỉ ghi tên khi có từ hai cái trở lên.
- **Người dùng tự thêm:** góp ý ngày 25/12/2026: "Ngwuoif dùng cũng tự thêm đưuọc thời kháo birut mưới chứ hỉ". Bảng Chọn thời khóa biểu có nút "Thêm thời khóa biểu" (41.1), chép từ cái đang chọn, chọn giờ bài đầu, tên tự đặt và sửa được (41.2). Tạo xong thì chọn luôn cái đó (41.3), có Hoàn tác. Cái tự thêm ghi "Bạn thêm", chỉ có trên máy đó, máy khác không thấy; lưu cùng chỗ và gửi lên như lịch riêng đang có. Nút ba chấm có Đổi tên, Xóa cho cái tự thêm (41.4); cái máy chủ gửi thì chỉ có Đặt về lịch mặc định, không xóa được. Trùng tên thì chặn.
- Sửa giờ, thêm, xóa, tắt bài là sửa riêng cho cái đang chọn, trên máy đó; các cái khác không đổi. "Đặt về lịch mặc định" cũng chỉ cho cái đang chọn. Khóa đang chạy thì không đổi thời khóa biểu; muốn đổi thì kết thúc khóa.
- **Máy chủ:** trang Soạn khóa có phần Thời khóa biểu thay Lịch mặc định (40.6); bấm một dòng để sửa lịch, đổi tên, xóa. Thêm thời khóa biểu (40.7): chép từ cái có sẵn, chọn giờ bài đầu, tên tự đặt theo giờ và sửa được. Bài trước 12:00 dời theo, bài từ 12:00 trở đi giữ nguyên; bài buổi sáng bị đẩy chồng lên bài chiều thì báo như phần chồng giờ đang có. Trùng giờ bắt đầu với cái khác thì báo. Phải còn ít nhất một cái.
- **File âm thanh, quyền, mã kích hoạt** vẫn theo khóa, không theo thời khóa biểu: máy đã được cấp tự nhận cái mới, không tải lại file. Khóa nhiều ngày: một thời khóa biểu gồm lịch của mọi ngày.
- **Worker:** thêm bảng mới cho các thời khóa biểu thêm vào và lịch riêng theo từng cái. Cái đầu tiên vẫn là `k_khoa.lich` và `k_lich`, nên app 1.6a chạy như cũ với cái đầu tiên. Triển khai Worker trước app, giữ mọi binding. App không đổi cơ sở dữ liệu Room; lịch đã sửa ở 1.6a thành của cái đầu tiên.
- Chuông của Khóa 1 ngày trong App chuông là phần khác: muốn có loại 8:30 thì dùng Tạo bản sao chương trình rồi sửa giờ, đã có sẵn.
- Test: đổi thời khóa biểu rồi bắt đầu thì chạy đúng giờ; sửa cái này, cái kia không đổi; máy chủ thêm, xóa thì máy được cấp cập nhật; cái đang chọn bị xóa thì về cái đầu tiên và báo một lần; app 1.6a với Worker mới; mất mạng vẫn đổi được; chỉ có một thì vẫn thêm được; cái tự thêm không hiện ở máy khác, còn nguyên sau khi máy chủ sửa khóa; máy bị thu quyền thì mất theo khóa.

**AY. Lối vào Soạn khóa.** Góp ý ngày 25/12/2026 (nguyên văn): "bấm chỗ nào để vaod saonj kháo nhỉ tôi chưa thấy chỗ bấm". Bản 1.6a chỉ có một đường: Bell Remote, Cài đặt, chạm 10 lần dòng Phiên bản và giữ lần cuối, nhập mã, phần Các khóa, bấm khóa có chữ "Soạn". Làm như sau:
- Trên máy chủ, nút ba chấm ở lịch của khóa có thêm dòng "Soạn khóa, Sửa cho mọi máy được cấp" (41.7), bấm là vào thẳng trang Soạn khóa (41.8). Đường đi: Cài đặt, Khóa ngắn ngày, chọn khóa, ba chấm, Soạn khóa. Bấm Quay lại thì về lịch của khóa.
- Không hỏi mã ở lối này: máy đã là máy chủ, Worker vẫn kiểm `masterId` ở mọi lệnh `chu/`. Trang quyền dùng (cấp app, mã kích hoạt) vẫn vào như cũ, có hỏi mã.
- Đường cũ qua dòng Phiên bản giữ nguyên. Thêm khóa mới vẫn ở trang đó.
- Máy được cấp nhưng không phải máy chủ thì không có dòng này. Chỉ Bell Remote có.
- Test: máy chủ thấy dòng Soạn khóa, máy được cấp không thấy; mất quyền chủ thì dòng mất và Worker từ chối; sửa chưa lưu mà quay lại thì hỏi như trang đang có.

**AZ. Tên bài pháp thoại.** Góp ý ngày 25/12/2026 (nguyên văn): "Cái pahsp thoại khi pahir ghi rõ là pháp thoại kahso 1 nagyf nhé. Sẽ có pahsp thoại chỉ có tiếng việt tôi sẽ thêm sau còn hiện đó alf bản pahsp lại song nhữu". Làm như sau:
- **Dữ liệu trên máy chủ đã làm xong ngày 25/12/2026** (chủ dự án tải file lên và đồng ý), không cần làm lại khi viết mã:
  - `D01_1610_Disc_eng-vie_1d.mp3` đổi tên bài thành "Pháp thoại khóa 1 ngày (song ngữ Anh - Việt)", 34:17.
  - `D01_1610_Disc_vie_1d.mp3` là bài mới, tên "Pháp thoại khóa 1 ngày (tiếng Việt)", 19:57, 23,9 MB. File nằm ở kho `vipassana-khoa-rieng`, thư mục `khoa-1-ngay`. Bài chỉ có trong danh sách file, chưa xếp vào lịch; lịch 16:10 vẫn dùng bản song ngữ.
- Ngôn ngữ nằm trong tên bài, không thêm trường mới. Tên bài là dữ liệu trên máy chủ (`k_bai.title`), không nằm trong mã; đổi trong Soạn khóa, bấm vào bài, ô Tên bài. AI chỉ sửa dữ liệu trên máy chủ khi chủ dự án đồng ý.
- Tên dài thì xuống dòng ở lịch của khóa, bảng Chọn bài, File âm thanh, màn chạy cả hai khung và danh sách bài; không cắt, không bị nút che (42.1, 42.2).
- Có đủ hai bản thì bấm bài 16:10, Bài phát, chọn bản muốn dùng (42.3, 42.4). Mỗi thời khóa biểu chọn riêng được; độ dài và giờ kết thúc tính theo bản đang chọn.
- Bản 1.6a tự xếp file tải lên vào lịch theo giờ trong tên file (`Chu.placeOf`), nên file `D01_1610_...` thứ hai sẽ bị xếp chồng vào 16:10. Sửa: giờ đó đã có bài thì chỉ đưa vào File âm thanh, không xếp vào lịch, và báo "Đã thêm vào File âm thanh, chưa xếp vào lịch". Áp dụng cho mọi bài.
- Chuông của Khóa 1 ngày trong App chuông không đổi tên; tên bài của các khóa khác không đổi.
- Test: tên dài ở cỡ chữ lớn nhất không bị cắt; tải lên file trùng giờ thì lịch giữ nguyên; đổi bản trong một thời khóa biểu thì cái khác không đổi; thiếu bản không dùng trong lịch thì vẫn bắt đầu được.

**E. Chọn nhanh.**
- Chỗ hiện (đổi ngày 25/12/2026): chỉ khung nhỏ ở Hôm nay từ Ngày −1 tới 13:40 Ngày 1; sau đó đổi Doha trong ⋮. Không hỏi lúc xếp lịch hay bắt đầu khóa. Bell Remote đặt được từ xa. Góp ý (nguyên văn): "đổi "Doha sau ăn sáng'  thành "Bật Doha buổi sáng"  hoạc tương tụ như vậy nhé. Cái chuông ngày 1 thì khoogn nên hỏi nagyf lúc chuẩn bị kháo thiền hay set lịch kháo thiền đau lúc đó không quyết được. Thienf sư huwogs dẫn khóa sẽ uyết vào tối nagyf 0 haojc khi đén trung tâm vào nagyf -1 nên cú dể sau mưới quyết nhé. Remote cũng sẽ cài đưuọc cái này từ xa nhé"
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
- Các ngày đang khác chuông thì hỏi lấy theo ngày nào rồi mới đổi, dùng chung hộp hỏi với mục AN (32.3, thay 18.4 khi được duyệt). Nhãn ngày, giờ chuông cuối ngày và bài Doha của từng ngày giữ nguyên. Có Hoàn tác, hỏi mật khẩu như khi sửa chuông.
- `dayGroups` hiện chỉ ghi ngày tách riêng, ví dụ `1,3`. Nhóm nhiều ngày ghi thêm dạng `5+6+7`, vẫn trong cột cũ. Chèn, xóa ngày (`inserted`, `deleted`) phải đổi số cả trong nhóm.
- Test: gõ `1,2,3`, `6-12`, `2, 3, 5-9`, `-1-0`, chữ, số quá khóa; nhóm ngày khác chuông rồi hoàn tác về đúng như cũ; chèn, xóa ngày giữa nhóm; dữ liệu `dayGroups` của bản 1.6a đọc đúng.

**K. Tải nhạc.** Chủ dự án chốt ngày 25/12/2026 ("Theo đề xuất, đẩy luôn"). `Library.missingUsed` đang tính mọi chuông của mọi chương trình, nên chỉ cần tạo mẫu là máy tải (Doha khoảng 470 MB, nhạc thiền chung hơn 600 MB). Đổi thành: Chế độ mặc định, khóa đang chạy và khóa đã xếp lịch.

**L. Hai máy: KHÔNG LÀM.** Chủ dự án không tách máy chuông và máy thiền đường nên không còn lịch thứ hai để xếp.

**M. Giờ kết thúc.** Góp ý ngày 25/12/2026 (nguyên văn): "Sét nahcj chuông cần có cái mà kết thúc luc chứ ddeerc ài keieur như thiền chung nbuoori snags aasi=ý có 2 file". Bản 1.6a có "Kết thúc lúc" nhưng chỉ cho bài phát thêm, và chỉ hiện sau khi bấm Phát thêm bài rồi chọn bài (`ui/ExtraSong.kt`). Chuông một bài kết thúc đúng giờ và chuông mà chính nhạc chuông đổi theo ngày thì không tạo mới được. Sửa màn Sửa chuông, Thêm chuông:
- Nhạc chuông là bài dài (trên 2 phút) hoặc đang chọn Mỗi ngày một bài thì hiện thêm Một bài / Mỗi ngày một bài và Bắt đầu lúc giờ trên / Kết thúc lúc. Tiếng chuông ngắn thì màn giữ như bây giờ, vẫn có lối chọn Mỗi ngày một bài khi đổi nhạc.
- "Phát thêm bài" đổi tên thành "Thêm bài 2"; có bài 2 thì hai bài ghi rõ Bài 1, Bài 2.
- Ô giờ to luôn là lúc bắt đầu kêu, như quyết định cũ.
- Lưu bằng `Ext` ONE, COMBO, ROTATE và `Part.END` đang có, nên không đổi cơ sở dữ liệu, bản sao lưu hay cách chuông kêu. Khung cũ chỉ còn dùng cho chuông 3 phần trở lên. Bell Remote dùng chung màn này.
- Test: tạo mới được cả 3 kiểu trong Mẫu 17; mở chuông cũ cùng kiểu thì ra đúng màn mới và lưu lại không đổi gì; đủ 11 bài đều hết đúng 6:35.

**N. Dời giờ.** Chủ dự án nêu (nguyên văn): "pháp thoại chieuf kéo dài thì cũng chỉ ảnh hownsg nagy giwof kế tiế ị nagwns đi thoi chứu không được swuar ccas giwof sau đó nên tính nag rời chuông còn cần không nhỉ?". Giờ phía sau cố định nên không có lúc nào cần dời cả loạt. **Chủ dự án chốt ngày 25/12/2026** ("OK chốt cái này nhé"). Làm như sau:
- App chuông: bỏ dòng "Dời giờ các chuông còn lại" trong ⋮ và bảng của nó (`ui/TodaySheets.kt` `ShiftSheet`). Cần lùi thì chạm chuông, đổi giờ, chọn Chỉ hôm nay. ⋮ ở Hôm nay theo 43.1, thay 16.5.
- Bell Remote: nút "Dời cả buổi" đổi tên thành "Dời giờ", chỉ dời chuông kế tiếp, bỏ lựa chọn Đến hết ngày (43.7). Vẫn chỉnh từng 5 phút, muộn hơn hay sớm hơn; giờ mới đã qua hoặc sang ngày sau thì nút dời mờ đi.
- App chuông vẫn hiểu lệnh dời cả ngày từ Bell Remote 1.6a để không báo lỗi. Không đổi cơ sở dữ liệu, bản sao lưu.
- Sửa hướng dẫn Việt, Anh cho khớp; test của phần bị bỏ thay bằng test cách mới, ghi rõ lý do.

**BA. Bell Remote, màn điều khiển gọn lại.** Góp ý ngày 25/12/2026 (nguyên văn), kèm ảnh màn điều khiển bản 1.6a: "các thoont in như liên lakc hay gì sso nên cho vào o tỏng tiin bên sduois ấy", "cái muộn 5 phút 10 phút hay bỏ qua thì có vẻ không cần đâu", "haojc chuorn xuongs các nút bên dưới.", "Nút đánh chugng và dừng đang to quá". Làm như sau (`remote/ControlScreen.kt`), theo 44.1 đến 44.3:
- Đầu màn chỉ còn tên máy. Dòng liên lạc, pin, âm lượng và chữ Kiểm tra chuyển vào phần dưới của ô chuông kế tiếp, cách bằng một vạch mảnh; chạm vào đó để hỏi lại máy. Không còn ô liên lạc riêng.
- Góp ý tiếp cho 43.6 (nguyên văn): "Nên cân đối vào nehs cảm giác cứ lệnh ấy các dòng cùng nahuc ứ lệnh ấy". Trong ô, mọi dòng thẳng một mép trái, tên máy ở trên cũng thẳng mép đó. Dấu có mạng nằm góc phải, cùng hàng chữ "Chuông kế tiếp"; Kiểm tra thẳng mép phải đó. Tên chuông và nhạc chuông nằm giữa theo chiều cao của giờ. Dòng dưới ghi "Liên lạc 1 phút trước", rồi pin và âm lượng; máy tắt mạng thì ghi "Liên lạc lần cuối" kèm giờ.
- Bỏ Muộn 5 phút, Muộn 10 phút vì Dời giờ làm được. Bỏ qua chuyển xuống hàng nút dưới: Dời giờ, Bỏ qua, Tạm tắt, Âm lượng. Bấm Bỏ qua vẫn có Hoàn tác như bản 1.6a. Lúc máy đang kêu, hàng nút là Nhỏ lại, To lên, Tạm tắt như bản 1.6a.
- Nút Đánh chuông, Dừng chuông không còn hình vuông, cao 88 dp, nằm ngay trên hàng chọn số tiếng.
- Các khung báo (chuông không kêu, mất liên lạc, pin yếu, máy tắt mạng) giữ như bản 1.6a, nằm trên ô chuông kế tiếp. Ô không có chuông nào sắp tới vẫn có dòng liên lạc.
- Nút "Muộn 10 phút" trong thông báo "Sắp kêu" không đổi. Không đổi Worker, không đổi lệnh gửi đi.

## 4. Ảnh hưởng tới dữ liệu và các máy

- **Cơ sở dữ liệu:** phiên bản 9 lên 10, chỉ thêm 2 cột chữ có giá trị mặc định rỗng: ở chương trình (ngày cuối, giờ khai khóa, lựa chọn) và ở lịch khóa (lựa chọn của khóa đó, mốc bỏ chuông trùng). "Bài theo số ngày" và "tắt phần phát thêm" nằm trong JSON của chuông. Không xóa, không đổi dữ liệu cũ.
- **Bản sao lưu:** gói số 9 lên 10. App mới đọc được gói 8 và 9. App cũ không đọc gói 10, báo cần cập nhật.
- **Bell Remote:** phải ra cùng lúc. Một bên 1.6b, một bên 1.6a thì sửa lịch từ xa báo cần cập nhật; đánh và dừng chuông vẫn chạy.
- **Máy đang dùng:** cài đè, giữ nguyên chương trình, lịch, nhạc. Mẫu Khóa 10 ngày cũ trên máy vẫn chạy như trước, nhưng không có chọn 14:00 và Doha (E), ngày cuối về chuông ngày thường (G), giờ khai khóa (AK): các phần này đọc `meta`, mẫu cũ để trống. Muốn có thì bấm Tải về ở Mẫu có sẵn, máy tạo thêm "Khóa 10 ngày (2)", rồi xếp khóa bằng mẫu đó. Hướng dẫn và ghi chú phát hành (bước 7) phải nói rõ.
- **Worker:** sửa cho X (máy chủ dùng được mọi khóa) và AX (nhiều thời khóa biểu, thêm bảng D1). Gom làm một lần triển khai, giữ mọi binding, app 1.6a vẫn chạy với Worker mới. Triển khai phải được chủ dự án duyệt riêng.
- **Cloud:** chưa sửa `list.json`. Dữ liệu bài pháp thoại của mục AZ đã đổi xong ngày 25/12/2026.

## 5. Thứ tự làm khi được duyệt

**Cách làm từ bước 3 (sắp lại ngày 25/12/2026).** Chủ dự án (nguyên văn): "Toàn quyền tư duy và lên lại phương án sao cho code nhanh nhất nhưng vẫn tiết kiện token và ít lỗi nhé." Gom việc theo file mã phải đọc, mỗi đợt đọc một lần, viết trọn, chạy test liên quan lúc viết, cuối đợt chạy cả bộ một lần rồi đẩy một lần:
- **Đợt 1:** bước 3 (Hôm nay, Sửa chuông, Cài đặt, kiểu giờ BB) và bước 6 (mục F), vì cùng đụng phần phát nhạc và sửa chuông.
- **Đợt 2:** bước 4 (Quản trị, Bell Remote, Worker). Worker triển khai một lần.
- **Đợt 3:** bước 5 (Khóa ngắn ngày), làm trọn 5a và 5b.
- **Đợt 4:** bước 7 (hướng dẫn, GitHub kiểm đủ 5 việc một lần, dựng và phát hành).
- Chạy cả bộ tại chỗ chia 3 luồng (`maxParallelForks = 3` trong tệp init của Gradle, không đổi cấu hình trong kho): khoảng 4 phút.

Đề xuất làm từng bước, xong và Kiểm thử xanh mới sang bước sau. Chủ dự án bảo làm bước nào thì làm bước đó.

**Cách test, làm sao cho ít tốn token** (chủ dự án nêu ngày 25/12/2026: không thích cách của bản 1.6a, test và sửa nhiều lượt trong môi trường làm việc của AI, vì "tón token lắm"):
- **Đổi cách từ sau bước 1** (chủ dự án, 25/12/2026, nguyên văn): "Sau bước đợi này ở gihub thì bạn đổi sang chạy test ở máy ảo của bạn nhé."
- Viết xong cả bước mới kiểm: chạy bộ test chính một lượt trong môi trường làm việc của AI, gom lỗi sửa một lần, chạy lại. Không sửa một chỗ chạy một lần.
- Xanh rồi mới đẩy, một lần cho mỗi bước. GitHub tự chạy lại, không phải ngồi chờ mới sang việc khác.
- Chỉ đọc dòng báo lỗi, không đọc cả nhật ký. Ảnh màn hình gộp lại xem một lần ở cuối bước.
- Không bớt test nào. Trước khi phát hành, GitHub phải xanh đủ 5 việc (có test trên máy ảo Android và nâng cấp từ bản cũ).

1. **[x] Nền dữ liệu và mẫu có sẵn (xong 25/12/2026):** A, B, C, D, I, AN, K. File mẫu, migration 9→10, gói sao lưu 10; có test nâng CSDL từ 1 lên 10.
2. **Lịch và mẫu khóa:** G, P, Q, T, U, AK.
3. **Hôm nay và Sửa chuông:** E, M, N (App chuông), R, S, AH, AL, AM, AO, AP. N, AH theo Mẫu 43, chờ chủ dự án duyệt mẫu.
4. **Quản trị và Bell Remote:** V, X, Y, AT, BA, N (Bell Remote, 43.7, cùng màn điều khiển với BA). Phần Worker của X và AX viết và triển khai chung một lần ở đây, trước app. BA theo Mẫu 44, chờ duyệt.
5. **Khóa ngắn ngày,** chia hai lần đẩy cho dễ soát:
   - 5a, màn chạy khóa: Z, AB đến AG, AQ, AR, AS, AU, AV. Phần của X, Y mở lại vào màn đang chạy thì nối ở đây.
   - 5b, lịch và thời khóa biểu: AA, AW, AX (phần app), AY, AZ.
6. **Mở đầu thiền chung:** F. Chủ dự án phải thêm secret `OPEN_GS_KEY` trước. Dựng bản phát hành mà thiếu khóa này thì phải báo lỗi và dừng: thiếu bài mở đầu, mẫu Nhạc thiền chung im từ 5:30 tới lúc tụng.
7. Hướng dẫn trong app (Việt, Anh), Kiểm thử đủ 5 việc và nâng cấp từ 1.6a, dựng 2 APK versionCode từ 148.

Test phải có: 8 mẫu, 418 chuông không trùng phút, không đè giờ; số ngày và Ngày 0 đúng; tụng sáng xong 6:35 kể cả thiếu bài mở đầu; khóa 1 ngày xếp được vào Ngày 11 khi có Doha (mục AK); đổi 14:00 rồi đổi lại về đúng như cũ; tắt rồi bật Doha về đúng như cũ; giờ thiền ngắn trong mẫu đúng bảng của tài liệu; mọi tên trong mẫu có tiếng Anh; đổi ngôn ngữ không ghi tên dịch vào dữ liệu; tạo mẫu không tự tải nhạc.

Dữ liệu phần 6 của tài liệu đã được kiểm bằng máy ngày 25/12/2026: 445 chuông (sau khi chủ dự án chốt còn một mẫu Khóa 1 ngày thì là 418), không trùng, không đè, giờ thiền ngắn khớp công thức, đủ bản dịch.

## 6. Câu còn mở

Chưa trả lời thì làm theo cột phải. Các câu này chỉ là số liệu trong mẫu, sửa sau được.

**Nhạc thiền chung là chương trình thường.** Chủ dự án nói rõ ngày 25/12/2026, 11:43 (nguyên văn): "nahcj thiền chung này cũng alf 1 chương tình pahir chon mẵ định mưới tự động pahts và nó ẽ khoogn xếp vào lịch kháo thiền nehs". Hiểu là: phải đặt làm Chế độ mặc định thì mới tự phát, và không xếp được vào lịch khóa thiền. Đã đối chiếu mã 1.6a, chạy đúng như vậy, không làm tính năng im riêng:
- Mẫu tạo ra với "Dùng cho khóa thiền" tắt (`isCourse = false`). Màn Xếp khóa và Bắt đầu khóa chỉ liệt kê chương trình khóa thiền (`ScheduleScreens.kt`), nên không thấy nó.
- Tải mẫu về chưa phát gì; phải bấm Đặt làm Chế độ mặc định (`Plan.setDefault`).
- Máy có khóa đang chạy thì khóa phủ trọn ngày (`Plan.of`), nhạc tự im; hết khóa thì phát lại. Ngày cuối theo mục G.
- Máy không xếp khóa mà đặt nó làm mặc định thì ngày nào cũng phát 5:30, 13:30, 19:00, kể cả khi trung tâm đang có khóa.
- Mỗi máy chỉ có một chương trình mặc định, nên máy chọn Nhạc thiền chung thì không kêu chuông của Ngày không có khóa thiền.
- Test: tải về chưa đặt mặc định thì không phát; không có trong danh sách xếp khóa; có khóa đang chạy thì im, hết khóa thì phát lại.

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

## 9. Đã đồng ý, chưa trả lời, chưa quyết (rà ngày 25/12/2026, Lần 49)

Đọc lại đủ 35 tin của chủ dự án trong phiên cũ, từ 09:07 (lập kế hoạch, ngay sau khi ra 1.6a) đến 10:57. Đồng ý với mẫu chưa phải lệnh viết mã.

**Duyệt giao diện, 25/12/2026, 11:36.** Nguyên văn: "các giao diện abnj vẽ mà tôi chwua dyệt thì chnj giao diện vẽ cuosois ấy nehs vì bản đó on rồi nên tôi wmois khoogn hỏi để swuar thêm." Hiểu là: màn nào chưa nói đồng ý thì lấy bản vẽ cuối của màn đó. Đây là duyệt giao diện, **chưa phải lệnh viết mã**.

**Duyệt Mẫu 36, 40, 41, 42, ngày 25/12/2026.** Nguyên văn: "Đẩy hết nhưng diao diện mói nahst mà tôi đòng ý lê ke shaochj nhé". Đây là duyệt giao diện mục AV, AW, AX, AY, AZ và phần File âm thanh của mục AA, **chưa phải lệnh viết mã**. Bảng dưới đã sửa theo mẫu mới nhất.

Đã nói đồng ý riêng từ trước: tên "Khóa ngắn ngày" (10:33), Mẫu 28 bản 13 màn (11:26, "OK rồi đó"), một mẫu Khóa 1 ngày (11:33).

**Bản cuối của từng màn:**

| Màn | Bản cuối, đã duyệt | Bản cũ, bỏ |
|---|---|---|
| Các màn của Mẫu 15 | Mẫu 16 | Mẫu 15 |
| Lịch, gõ ngày nhập khóa | 21.1 đến 21.3 | Mẫu 20; phần chọn ngày trong 16.1, 16.2 |
| Khung "Riêng khóa này", chọn 14:00 và Doha | 16.1 đến 16.5 | |
| Danh sách mẫu, mẫu có sẵn, Tạo mẫu khóa | 19.1 đến 19.3, riêng số mẫu là 8 | 16.11 |
| Các ngày trong mẫu khóa | 24.1 | 16.6, 18.1, 19.4, 22.1 |
| ⋮ của mẫu khóa, Nhóm ngày | 22.2, 22.3, 18.4 | 18.3, 19.5; nút Nhóm ngày ở 18.2 |
| Sửa chung một kiểu ngày, chuông cuối ngày | 16.8, các ngày gom theo 24.1 | 16.7 |
| Ngày cuối | 16.9, 16.10 | |
| Nhạc chuông, tiếng Anh | 16.12 đến 16.14 | |
| Sửa chuông | 17.1 đến 17.3, 22.4 | |
| Màn Hôm nay | 33.1 đến 33.4 | |
| ⋮ ở Hôm nay | 43.1, chờ duyệt | bảng ⋮ ở 16.5 |
| Cài đặt App chuông, Ghim màn hình, màn hình chính | 43.2 đến 43.5, chờ duyệt | chữ Màn trực ở 16.3 đến 16.5 |
| Bell Remote, màn điều khiển và dời giờ | 44.1 đến 44.3, dời giờ 43.7, chờ duyệt | 43.6, 43.8; màn cũ của bản 1.6a |
| Ô chuông trong danh sách | 30.3 | 30.1, 30.2 |
| Chuông đã kêu ở Hôm nay | 31.1 đến 31.3, 31.5 đến 31.7; bấm Lưu theo 35.2 | 31.4 |
| Tách, gộp ngày trong mẫu khóa | 32.1 đến 32.8 | |
| Khóa nối vào ngày cuối khóa trước | 29.1 đến 29.3 | |
| Hỏi đổi cho ngày nào | 35.1, 35.2 | 22.5, 22.6; thứ tự lựa chọn ở 31.4 |
| Icon nhạc | 23.2, 23.5 | hình sóng âm còn vẽ ở Mẫu 17, 22, 24; 23.1, 23.3, 23.4 |
| Khung áp dụng, bắt đầu khóa | 24.2 đến 24.5 | |
| Mã PIN | 25.1 đến 25.3 | |
| Khóa ngắn ngày trong Bell Remote | 26.1, 26.2, 26.4; máy chủ 34.1; máy được cấp 34.3; máy chưa được cấp 34.4; vừa kích hoạt 35.8 | |
| Chọn khóa thiền | 36.1 | 26.3, 34.2 (còn câu "Hôm nay dùng khóa nào?") |
| Lịch của Khóa ngắn ngày | 40.1; tên bài pháp thoại theo 42.1 | 27.1, 36.2; Mẫu 37, 38, 39 |
| Chọn, tự thêm, đổi tên, xóa thời khóa biểu | 41.1 đến 41.4, 40.3 | 40.2 |
| Sửa giờ, chọn bài trong lịch khóa | 27.2, 27.3; hai bản pháp thoại theo 42.3, 42.4 | |
| File âm thanh, thiếu file | 40.5 | 27.4; tên "Bài của khóa" |
| Bấm Bắt đầu khóa thiền | 40.4 | 27.5, 36.3 |
| Máy chủ vào Soạn khóa | 41.5 đến 41.8, 40.7 | 40.6 |
| Đã thoát app, danh sách khi đang chạy | 27.7, 27.8 | |
| Màn chạy Khóa ngắn ngày | Khung dọc và ⋮: 36.4 đến 36.9; Về chỗ cũ: 35.5, vẽ theo khung 36.4; khung ngang: 35.7; danh sách bài: 28.7 | 27.6, 27.9; bố cục khung dọc của Mẫu 28, 35 (cách chạy ở 28.8, 28.11, 28.12 giữ nguyên) |

Mẫu 29 vẽ sau tin duyệt này. Đã gửi xem lúc 11:41, chủ dự án không góp ý; cách làm của mục AK do chủ dự án nêu.

**Câu đã chốt theo bản vẽ cuối:**

| Câu cũ | Chốt | Theo |
|---|---|---|
| 2. Icon nhạc | Hai nốt nối nhau, dùng cho mọi chỗ. Mẫu 23 vẽ ba kiểu cạnh nhau; AI lấy kiểu của màn vẽ cuối, cũng là kiểu đã đề xuất | 23.5 |
| 4. App chuông có mục Khóa ngắn ngày không | Không, chỉ Bell Remote có. App chuông vẫn giữ 7 giây rồi nhập mật khẩu | Mẫu 26 |
| 5. Bell Remote lúc khóa ngắn ngày đang chạy | Khóa ở màn phát; ⋮ không có lối đánh chuông máy khác | 28.9 |
| 6. Lịch Khóa ngắn ngày | Bỏ nút dời giờ hàng loạt; Tự bấm hay Tự động chọn một lần lúc bắt đầu | 27.2, 27.5 |
| 7. Ngày 4 của khóa 10 ngày | Để riêng | 24.1 |

Câu 9 (số liệu trong mẫu) không cần trả lời để làm: theo cột "Đang chọn" ở mục 6, sửa sau được.

**Câu chủ dự án trả lời, 25/12/2026, 11:42.** Nguyên văn: "Theo đề xuất, đẩy luôn".

| Câu | Chốt |
|---|---|
| 1. Màn trực (AH) | Bỏ, giữ Ghim màn hình và Dùng app làm màn hình chính |
| 2. Đang có khóa thiền, máy phát Nhạc thiền chung | Im, vì khóa thay chương trình mặc định; mã đã vậy, không làm thêm (mục 6) |
| 3. Tải nhạc (K) | Chỉ tải nhạc của chương trình đang dùng hoặc đã xếp lịch |
| 4. Đẩy mẫu và kế hoạch lên GitHub | Đẩy, chỉ tài liệu |

Câu còn mở duy nhất: mục AG, không cắm loa hay tai nghe thì có phát ra loa điện thoại không (mục 10). Lần trả lời này không gồm lệnh viết mã. Mục X đã đồng ý ở Lần 57, mục N chốt ở Lần 68. Mẫu 43 (mục N, AH) và Mẫu 44 (mục BA) đang chờ duyệt.

**Đối chiếu từng yêu cầu** (42 yêu cầu). Tin 10:10 chỉ hỏi cách vào phần khóa trên bản 1.6a, không phải yêu cầu sửa.

| Giờ | Yêu cầu | Mục | Trong kế hoạch |
|---|---|---|---|
| 09:07 | Khóa 10 ngày phát Doha 6:34, có nút tắt | E | đủ |
| 09:07 | Khóa 1 ngày bắt đầu 9:00, có thời thiền 13:30 | A, AK | đủ |
| 09:07 | Giờ thiền ngắn khác nhau từng ngày | I | đủ, cách làm theo tin 09:24 |
| 09:07 | Mẫu sửa được hết, tên chuông có tiếng Việt và tiếng Anh | A, C | đủ |
| 09:07 | "Departure day" thành "Last day" | D | đủ |
| 09:07 | Mở đầu thiền chung trong Group Sittings, dùng khóa đã có | F | đủ |
| 09:07 | Không ghi đè chương trình đang có, chưa sửa list.json | mục 2 | đủ |
| 09:24 | App không tự tính giờ, giờ ghi sẵn vào mẫu | H, I | đủ |
| 09:27 | Màn trực có cần không | AH | THIẾU, vừa thêm |
| 09:27, 09:29 | Dời giờ các chuông còn lại có cần không | N | đủ |
| 09:28 | Đặt giờ kết thúc cho nhạc chuông, một chuông 2 file | M | đủ |
| 09:31 | Gom các ngày giống nhau, Ngày 1 để riêng | I | đủ; Ngày 4 để riêng theo bản vẽ cuối |
| 09:31 | App tự nhận ngày giống nhau, gõ được 1,2,3 và 6-12 | I | đủ |
| 09:36 | Mẫu có sẵn ẩn đi, bấm xổ ra rồi tải về | B | đủ |
| 09:36 | Nhạc chỉ có thiền chung, không chia hai loại máy | A, B, L | đủ |
| 09:36 | Tạo mẫu khóa ít mục chọn | B | đủ |
| 09:36 | Bỏ khung cộng trừ ngày | P | đủ |
| 09:39 | Ngày -1 không tô đậm trên lịch | Q | đủ |
| 09:39, 09:40 | Vừa gõ ngày vừa chọn trên lịch | Q | thiếu lời gốc, vừa thêm |
| 09:43 | Gõ ngày phải có năm | Q | đủ |
| 09:48 | Không nhóm thì app tự nhóm, chỗ sửa nằm trong ⋮ | I | đủ |
| 09:48 | Sửa ở Hôm nay thì hỏi đổi ngày nào, chỉ khóa đang chạy | R | đủ |
| 09:51 | Đổi icon nhạc thành nốt nhạc | S | thiếu lời gốc, vừa thêm |
| 09:55 | Bấm bắt đầu hôm nay là Ngày 0 | T | thiếu lời gốc, vừa thêm |
| 09:55 | Khung áp dụng có sửa mới hiện, gọn lại, nút ở dưới | U | thiếu lời gốc, vừa thêm |
| 09:57 | Quản trị xem được PIN đang dùng | V | thiếu lời gốc, vừa thêm |
| 10:17 | Máy chủ giữ 7 giây là vào | X | đủ, sau đổi thành hiện thẳng (Lần 57) |
| 10:27, 10:33 | Thành một mục riêng, ẩn, bấm xổ ra mới thấy | Y | đủ |
| 10:28 đến 10:33 | Đổi tên "Hướng dẫn thiền", chốt "Khóa ngắn ngày" | Y | thiếu lời gốc, vừa thêm |
| 10:36 | Bắt đầu khóa rồi thì mở lại app vẫn ở màn khóa | Z | đủ |
| 10:36 | Lịch của khóa giống danh sách chuông, chỉ đặt giờ và chọn bài | AA | đủ |
| 10:36 | Bài thiếu thì có danh sách xổ ra để tải | AA | đủ |
| 10:38 | Nút xoay ngang để dễ tua | AB | đủ |
| 10:50 | Màn chạy khóa báo bài rồi bấm phát | AC | đủ |
| 10:50 | Bấm lỗi thì bấm lại được, không chuyển bài ngay | AC | đủ |
| 10:51 | Nền tối, nút và thanh tua nổi rõ | AD | đủ |
| 10:53 | Ghi rõ tên bài, tên file, giờ bấm phát; đổi được bài | AE | đủ, cách mở theo tin 10:56 |
| 10:54 | Bắt đầu khóa thì khóa app ở màn phát | Z | đủ |
| 10:54 | Tự động thì tự kêu như chuông, thủ công thì tự bấm | AC | đủ |
| 10:54 | Kết thúc khóa chỉ ở nút ba chấm | Z | đủ |
| 10:55 | Thanh kéo ở trên, luôn có; kéo trước rồi phát đúng đoạn | AF | đủ |
| 10:56, 10:57 | Danh sách sau nút ☰, có giờ, tên, thời lượng, không tên file | AE | đủ từ Lần 44 |

## 10. Rà lại toàn bộ kế hoạch (25/12/2026, Lần 75)

Chủ dự án yêu cầu (nguyên văn): "hyax xme xét lại toàn bộ kế hoạch nhé". Đã đọc lại hết và so với mã bước 1. Các mục không mâu thuẫn nhau; đã sửa ngay trong kế hoạch này:

- Mục 4 ghi "không sửa Worker" là sai: X và AX cần sửa Worker. Gom một lần triển khai ở bước 4.
- Phần Bell Remote của N chuyển từ bước 3 sang bước 4, vì cùng sửa một màn với BA.
- Bước 5 có 17 mục, chia thành 5a và 5b.
- Ghi rõ mẫu cũ trên máy đang dùng không tự có tính năng mới của E, G, AK.
- Thiếu `OPEN_GS_KEY` thì không được dựng bản phát hành.

**Đã duyệt hết ngày 25/12/2026** (xem Trạng thái ở đầu file), gồm Mẫu 43 và 44. Mục AG giữ như 1.6a: không cắm loa hay tai nghe thì phát ra loa điện thoại. Chủ dự án còn phải tự thêm secret `OPEN_GS_KEY` trước khi dựng bản cuối.
