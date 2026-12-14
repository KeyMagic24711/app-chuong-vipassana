# Đối chiếu app Vipassana Bell với mockup

Nguồn mockup: `vipassana-docs/mockup-hoan-chinh-tu-anh-Viet.md` (các mục #m1…#m46a). Đã so với mockup trong repo (`ban-giao/mockup/gen.py`, nhánh `mockup-14-12-2026`): cùng bộ màn và cùng câu chữ chính (Sửa ngay, Về hôm nay, Tìm nhạc chuông, Chưa lưu thay đổi, Mật khẩu dùng khi, Chỉ đổi cho hôm nay…). Không thấy khác biệt nội dung, chỉ khác cách xuất (HTML và Markdown).

Nhánh: `apk-hoan-chinh-14-12-2026`. Ảnh chụp từng màn (Roborazzi): `app/build/shots`. Bản sao trên box ở `/workspace/android/app-chuong-vipassana-shots/`, gồm 7 biến thể: sáng, tối, chữ nhỏ, chữ lớn, **rất lớn (cỡ chữ app Rất lớn × cỡ chữ máy 1.3)**, EN sáng, EN tối.

Ký hiệu: **đúng** = đã khớp từ trước. **sửa** = có nhưng lệch, đã sửa trong đợt này. **thiếu → đã làm** = chưa có, đã thêm trong đợt này. **theo chat** = yêu cầu sau của anh Việt thay cho mockup.

Thứ tự ưu tiên: yêu cầu trong chat > mockup.
- Tạm tắt chuông ẩn mặc định.
- Câu giải thích lịch khóa.
- Phát thử hiện màn chuông đang kêu.
- Gõ giờ bằng bàn phím số của máy, không dùng bàn phím tự vẽ.

## Bảng đối chiếu

| Mục | Yêu cầu chính | Trạng thái |
|---|---|---|
| 1 Hôm nay | Thẻ ngày: tên ngày, chương trình, ngày lịch. Dòng Kế tiếp kèm thời gian còn lại. Danh sách chuông, chuông đã qua làm mờ. FAB Thêm chuông | đúng |
| 1a Xem ngày khác | Mũi tên ‹ › xem các ngày khác **của chương trình** (không phải ngày lịch). Thẻ "Đang xem…" có nút **Về hôm nay** | đúng |
| 2 Menu ☰ | Hôm nay, Lịch khóa thiền, Chương trình chuông, Nhạc chuông, Lịch sử, Khắc phục sự cố, Cài đặt, Ngôn ngữ | đúng. **Tạm tắt chuông chỉ hiện khi Quản trị bật** (theo chat) |
| 3 Tạm tắt chuông | Sheet chọn 1 giờ / 2 giờ / Hết hôm nay ("Bật lại 04:00 sáng mai") / Chọn giờ | đúng. Ẩn mặc định (theo chat) |
| 4 Giữ lâu một chuông | Menu Sửa, Nhân bản, Tắt/Bật, Xóa | đúng |
| 5 Xóa chuông, hỏi lại | "Xóa chuông 09:00 Thiền tự do?", nút Không xóa / Xóa | đúng |
| 6 Sửa chuông | TopBar có ⋮ (Nhân bản) và nút Lưu. Thẻ giờ: dòng "Ngày N · chương trình", giờ lớn, nút **Phát thử chuông này**. Tên chuông (để trống: Chuông HH:MM). Nhạc chuông. Cài đặt mở rộng. Xóa chuông | **sửa**: làm lại đúng bố cục. Bỏ công tắc "Bật chuông này", bỏ hộp chọn giờ và nút Lưu dưới đáy. **Ô giờ dùng bàn phím số của máy (theo chat)**: chạm là bôi đen hết, gõ 530 → 05:30, rời ô mà không gõ thì giữ giờ cũ, giờ sai thì báo rõ |
| 7 Thêm chuông | Như màn 6, tiêu đề Thêm chuông, không có Xóa | **sửa** (dùng chung màn 6) |
| 8 Lịch khóa thiền | Tab Sắp tới / Đã qua. Thẻ "Đang diễn ra" có Đổi ngày đang ở và Dừng khóa. Dòng "Sau đó: Chế độ mặc định · X". Nhóm theo tháng. Thẻ khóa có nút sửa và xóa. FAB **Thêm lịch mới** | **sửa**: làm lại toàn màn. Thêm câu giải thích tự chạy (theo chat, xem dưới) |
| 9 Thêm lịch mới | Chọn chương trình (PickCard, "N ngày · Khóa thiền"). Ngày khai giảng (Ngày 0). "Bắt đầu kêu chuông … (Ngày -1)". Ngày kết thúc. Nhắc trước khi khóa bắt đầu. Báo trùng | **sửa** |
| 9a Khai giảng hôm nay hoặc đã qua | Hỏi lại "Khóa bắt đầu từ ngày đã qua" / "Bắt đầu từ hôm nay", nút Chọn lại / Đúng, lưu lịch | **thiếu → đã làm** |
| 10 Chương trình chuông | Câu giới thiệu. Thẻ chương trình có huy hiệu Chế độ mặc định / Khóa thiền. Dòng "N ngày · a–b chuông mỗi ngày". Mũi tên › | **sửa**. Câu giới thiệu giữ nguyên như mockup (anh Việt chốt) |
| 11 Một chương trình | "13 ngày, từ Ngày -1 đến Ngày 11" kèm huy hiệu. Thẻ "Ngày bắt đầu khóa: Ngày 0". Các dòng ngày có › | **sửa** |
| 11a Chọn ngày bắt đầu khóa | Giữ lâu một ngày → "Đặt làm ngày bắt đầu khóa" | **sửa** (menu hiện ngay tại chỗ giữ) |
| 12 / 12a Tùy chọn chương trình | Chế độ mặc định, Đổi tên, Nhân bản, Xóa. Công tắc Khóa thiền / Thiền chung loại trừ nhau. Giữ lâu thì menu hiện tại chỗ | **sửa** |
| 12b Bỏ Chế độ mặc định | Hỏi lại, nút **Bỏ mặc định** | **sửa** |
| 13 Tùy chọn của ngày | Đặt làm ngày bắt đầu khóa, Hôm nay chạy theo ngày này, Chèn ngày trước/sau, Đổi tên ngày, Sao chép chuông sang…, Xóa ngày | **sửa** |
| 14 Một ngày | Danh sách chuông của ngày, FAB Thêm chuông | đúng |
| 15 / 15a Tạo chương trình | Tên ("Ví dụ: Khóa 3 ngày"), số ngày. Ô Khóa thiền / Thiền chung loại trừ nhau, kèm giải thích theo ô đã tích | **sửa** |
| 16 Nhạc chuông | Ô **Tìm nhạc chuông**. Nhóm Có sẵn N / Đã thêm N. Mỗi dòng: tên, thời lượng, nghe thử. Bài đã thêm có đổi tên và xóa. FAB **Thêm nhạc chuông** | **sửa**: làm lại toàn màn |
| 17 Lịch sử chuông | Câu đầu "Ghi lại 30 ngày gần nhất…". Nhóm theo ngày (Hôm nay · Thứ…). Nhãn Đã kêu / Dừng tay / Bị lỡ / Đã tắt | **sửa** |
| 18 Khắc phục sự cố | Thẻ đỏ "Còn N việc…, mỗi ngày app tự kiểm tra lại". Mục có ✓/!. Nút nhỏ mở cài đặt máy. Thử thật trên máy (Thử chuông sau 2 phút). Chạy thử nhanh một ngày | **sửa**: đổi sang kiểu thẻ của mockup |
| 19 / 19d Cài đặt | Nhóm Âm thanh, Hiển thị (Giao diện, Ngôn ngữ), Dữ liệu, Bảo mật. Ẩn dòng Đổi mật khẩu khi không hỏi mật khẩu. Dòng Phiên bản (chạm 7 lần vào Quản trị) | đúng. **Thêm Cỡ chữ** (theo chat, xem dưới) |
| 19a Đổi mật khẩu quản trị | Mật khẩu cũ, mới, nhập lại | đúng |
| 19b Loa và tai nghe | Chọn loa phát, cảnh báo khi mất loa | đúng |
| 19c Sao lưu và khôi phục | Xuất file, nhập file, tự sao lưu | đúng. Bản sao lưu có thêm showPause và textSize |
| 20 Quản trị (ẩn) | Mật khẩu hiện tại + nút Hiện. Câu "**Bấm Hiện để xem mật khẩu đang dùng, phòng khi quên.**" Ô mật khẩu mới. Danh sách **Mật khẩu dùng khi** (4 dòng). Công tắc Hỏi mật khẩu, Sửa nhanh | **thiếu → đã làm** (câu và danh sách). **Thêm công tắc "Hiện tính năng Tạm tắt chuông"** (theo chat) |
| 20c Quản trị khi bật Sửa nhanh | Công tắc Hỏi mật khẩu xám, có câu giải thích | đúng |
| 20a Xác nhận lần 2 | Gõ chữ XAC NHAN | đúng |
| 20b Sửa chuông khi bật Sửa nhanh | Thẻ "**Chỉ đổi cho hôm nay, Ngày N (Thứ… dd/MM). Chương trình gốc X giữ nguyên.**" | **thiếu → đã làm** |
| 21 / 21a Chuông đang kêu | Màn tối, giờ lớn, tên chuông, chương trình, bài đang phát, loa, nút Dừng | đúng. **Phát thử cũng mở màn này**, có nhãn "PHÁT THỬ · không ghi lịch sử" (theo chat) |
| 22 Cài đặt mở rộng | Kiểu nhạc (Một bài / Đổi theo ngày / Nhiều phần). Nhãn "**Các phần, phát theo thứ tự**". Phần N có Phát lúc / Kết thúc lúc. Lịch phát hôm nay. Báo chồng giờ | **sửa** (thêm nhãn) |
| 23 Đổi ngày đang ở | Chọn ngày, hỏi lại | đúng |
| 24 Dừng khóa | "Dừng Khóa 10 ngày?", về Chế độ mặc định | đúng |
| 25 Thông báo trên máy | "Mai bắt đầu …, Chuông đầu tiên …", nút Khắc phục sự cố / Xem lịch. Thông báo hết khóa | đúng (giao diện thông báo do Android vẽ, xem mục dưới) |
| 26 Đặt mật khẩu lần đầu | | đúng |
| 27 Sửa lịch khóa thiền | Như 9, thêm nút Xóa lịch này | **sửa** |
| 28 Chọn khóa thiền | Hộp chọn có RadioCard, dòng phụ "N ngày · …". Chỉ liệt kê chương trình có tích Khóa thiền | **sửa** |
| 29 Chọn ngày khai giảng | Lịch chọn ngày có tiêu đề "Chọn ngày khai giảng" | **sửa** (dùng DatePicker Material, xem mục dưới) |
| 30 Thiết lập ban đầu | Danh sách quyền, nút Xong, "Mục nào chưa cho phép vẫn xem lại được…" | **sửa** (kiểu thẻ) |
| 31 Hôm nay khi không có khóa | Nút **Bắt đầu khóa thiền**. Thẻ "**X khai giảng ngày mai, Thứ… Chuông đầu tiên HH:MM.**" | **sửa**: thêm giờ chuông đầu tiên. Có Ngày -1 thì ghi "bắt đầu … (Ngày -1, trước ngày khai giảng)". Thêm câu "Đến ngày, app tự chuyển sang chương trình của khóa, không cần bấm gì." (theo chat) |
| 31a Không có chương trình nào | Câu hướng dẫn tạo chương trình | đúng |
| 32 Cảnh báo trên Hôm nay | **Chỉ một cảnh báo chung** kèm nút **Sửa ngay** → Khắc phục sự cố. Không có báo lỡ chuông hay mất loa riêng | đúng |
| 33 Nhập mật khẩu quản trị | | đúng |
| 34 Đổi tên chương trình | | đúng |
| 35 Nhân bản chương trình | Ô **Tên bản sao**, nút **Tạo bản sao** | **thiếu → đã làm** |
| 36 Xóa chương trình | "Xóa luôn N ngày và toàn bộ chuông…", nút Không xóa / Xóa chương trình | **sửa** câu chữ. Chương trình đang có lịch thì app chặn xóa (xem mục dưới) |
| 37 Nhập file sao lưu | Hỏi lại trước khi ghi đè | đúng |
| 38 Thêm nhạc chuông | Sau khi chọn file: hộp **Thêm nhạc chuông** có tên file, thời lượng, dung lượng, ô **Tên hiển thị**, nút Hủy / Lưu | **thiếu → đã làm**. Chọn nhiều file một lúc thì thêm thẳng, không hỏi tên |
| 39 Lịch bị trùng | "Trùng với … Một lúc chỉ chạy được một khóa…" | **sửa** |
| 47a / 47b / 47c Bắt đầu khóa ngay | Chọn chương trình, chọn hôm nay là ngày nào của khóa. Hỏi "Bắt đầu X?". Báo trùng lịch đã xếp kèm nút Sửa lịch kia | **sửa** |
| 41 Nhắc sạc pin | Thông báo 20:00 khi pin dưới 30% và chưa sạc | đúng. **Không có nút "Tạm tắt 1 giờ"** vì tính năng tạm tắt ẩn mặc định (theo chat) |
| 42 Ngày cuối khóa | "Hôm nay là ngày cuối. Khóa kết thúc sau chuông HH:MM … **Từ sáng mai dd/MM app chạy <tên Chế độ mặc định>.**" Dòng cuối danh sách "**Hết khóa · sáng mai bắt đầu <tên>**" | **sửa**: thêm ngày và tên chương trình mặc định |
| 43 Ghim màn hình | | đúng |
| 44 Khôi phục bản tự sao lưu | Danh sách bản sao lưu theo ngày, nút Khôi phục | đúng |
| 45 Về nhanh Hôm nay | Biểu tượng nhà ở góc trên. Nút quay lại ở màn mở từ menu về thẳng Hôm nay. **Đang sửa dở thì hỏi "Chưa lưu thay đổi"** (Hủy / Lưu) | **thiếu → đã làm** (hộp hỏi ở màn Sửa/Thêm chuông) |
| 46 / 46a Bản tiếng Anh | Chọn English thì đổi ngay. Tên do người dùng đặt giữ nguyên | đúng |

## Quyết định thêm theo góp ý của anh Việt (14/12)

- **Giữ lâu → menu nhỏ ngay tại chỗ, kiểu v0.1.16.** Áp dụng khi giữ lâu một ngày (#m11a, #m13: Đặt làm ngày bắt đầu khóa, Chèn ngày trước/sau, Đổi tên ngày, Sao chép, Xóa ngày) và khi giữ lâu một chương trình (#m12a: Chế độ mặc định, Đổi tên, Nhân bản, Xóa).
  - Menu sổ ra ngay dưới dòng vừa giữ. Có dòng tiêu đề nhỏ, mỗi mục có biểu tượng và một dòng giải thích ngắn. Màu và chữ theo mockup.
  - **Chạm thường giữ nguyên như v0.1.19**: nút ⋮ vẫn mở bảng tùy chọn trượt từ dưới.
  - Đổi ngày đang ở (#m23) vẫn là hộp thoại giữa màn như v0.1.16, nền theo bộ màu mockup.
  - Sửa lỗi của v0.1.16: các ô ngày luôn đếm từ Ngày 0, nên lệch khi khóa có Ngày -1. Nay đánh số đúng theo chương trình (từ Ngày -1), và ngày kết thúc mới tính đúng.
- **Tạo khóa thiền đúng thứ tự.**
  1. Tạo chương trình, tích Khóa thiền. Không hỏi chuông lúc tạo.
  2. Màn chương trình luôn hiện danh sách ngày, kể cả khi mới có Ngày 0 (ngày bắt đầu khóa). Có thẻ hướng dẫn "Chương trình chưa có chuông · Bước 1 thêm ngày, Bước 2 chạm từng ngày để thêm chuông" kèm nút **Thêm ngày** nổi bật. Không còn nút thêm chuông ở cấp chương trình.
  3. Chạm một ngày thì mở danh sách chuông của ngày. Ngày trống có nút **Thêm chuông**.
  - Chương trình thường một ngày (Chế độ mặc định) vẫn hiện thẳng danh sách chuông như cũ. Có thêm test máy ảo cho cả luồng: tạo khóa → thêm 3 ngày → thêm chuông → xếp lịch.
- **Lỗi chạm Hôm nay tự mở Tạm tắt chuông (v0.1.19).**
  - Nguyên nhân: cờ mở bảng Tạm tắt được lưu qua lần dựng lại màn (xoay, đổi ngôn ngữ, quay lại app) và không hạ khi chuyển màn, nên bảng tự hiện lại.
  - Đã làm như cách sửa của v0.1.16: cờ chỉ bật đúng lúc chọn mục menu, không lưu qua lần dựng lại, tự hạ khi chuyển màn hoặc mở màn con. Chọn mục menu khác cũng hạ cờ.
  - Có test máy ảo canh lỗi này.

## Câu giải thích lịch khóa (theo chat, dùng đúng câu anh Việt duyệt)

Màn **Chương trình chuông** giữ nguyên câu của mockup #m10 (anh Việt chốt). Chỉ màn **Lịch khóa thiền** có câu giải thích mới:

**Lịch khóa thiền:**
- VI: "Đến ngày đã xếp, app tự chạy chương trình khóa thiền; hết khóa tự về Chế độ mặc định."
- EN: "On the scheduled day, the app runs the course's program, then returns to Default mode when it ends."

Đối chiếu với code (`Plan.of`):
- Khóa phủ trọn các ngày từ ngày đầu đến ngày cuối của khóa. Nếu chương trình có Ngày -1 thì ngày đầu là hôm trước ngày khai giảng.
- Từ 0:00 hôm sau ngày cuối, app chạy Chế độ mặc định.
- Chữ "sáng hôm sau" khớp với thực tế vì chuông đầu ngày luôn sau 0:00.

## Bổ sung ngoài mockup

- **Công tắc "Hiện tính năng Tạm tắt chuông"** trong Quản trị, mặc định tắt. Anh Việt yêu cầu trong chat.
  - Tắt công tắc khi đang tạm tắt thì hết tạm tắt ngay và có thông báo.
  - Máy cập nhật từ bản cũ mà đang tạm tắt thì thẻ tạm tắt vẫn hiện ở Hôm nay đến khi hết giờ.
- **Cỡ chữ** trong Cài đặt › Hiển thị: Nhỏ / Vừa / Lớn / Rất lớn (0.9 / 1.0 / 1.15 / 1.3).
  - Nhân thêm vào cỡ chữ của máy, đổi ngay, có dòng xem trước.
  - Được lưu lại và có trong bản sao lưu. Anh Việt yêu cầu trong chat.
- **Nhãn "PHÁT THỬ · không ghi lịch sử"** trên màn chuông đang kêu khi phát thử, để người dùng không nhầm với chuông thật.
- **Báo lỗi ô giờ**: "Giờ … không hợp lệ, vẫn giữ HH:MM" và gợi ý "Gõ giờ dạng 0530 hoặc 530". Thay cho bàn phím tự vẽ của mockup.
- **Thêm nhiều nhạc một lúc**: chọn nhiều file thì thêm thẳng và báo số bài, file hỏng thì nêu tên. Mockup chỉ vẽ trường hợp một file.
- **Nút nghe thử** ở từng dòng của màn Nhạc chuông. Mockup chỉ ghi thời lượng, nhưng không nghe được thì khó chọn bài.
- **Chương trình chưa có Chế độ mặc định**: Hôm nay và Lịch khóa thiền ghi rõ "chưa chọn Chế độ mặc định, không chuông nào kêu", để không hiểu nhầm.

## Mockup có nhưng app có thể không hiển thị

| Mockup | Lý do | Đề xuất |
|---|---|---|
| #m6 / #m7 bàn phím số tự vẽ trong màn Sửa chuông | Anh Việt đã yêu cầu bỏ: bản v0.1.16 dùng bàn phím tự vẽ bị lỗi | Giữ bàn phím số của máy (đã làm) |
| #m3 sheet Tạm tắt chuông, mục Tạm tắt trong menu | Ẩn mặc định theo yêu cầu sau | Bật trong Quản trị khi cần |
| #m41 nút "Tạm tắt 1 giờ" trên thông báo pin | Tạm tắt ẩn mặc định, có nút trên thông báo thì lại thành lối vào ẩn | Không thêm. Nếu muốn thì chỉ hiện khi công tắc Quản trị bật |
| #m25, #m41 hình thông báo trên thanh trạng thái | Android tự vẽ thông báo theo máy (Xiaomi, Samsung…). App chỉ quyết định tiêu đề, nội dung và nút | Chữ đã khớp. Không giả lập hình |
| #m29 lịch chọn ngày | Dùng hộp chọn ngày chuẩn của Material 3, trông hơi khác hình vẽ | Giữ, vì quen tay và không lỗi |
| #m36 xóa chương trình đang có lịch "xóa luôn lịch" | App chặn xóa chương trình đang được xếp lịch hoặc đang chạy, để không mất lịch khóa sắp tới vì bấm nhầm | Giữ cách chặn. Muốn xóa thì xóa lịch trước |
| #m43 hình ghim màn hình của hệ thống | Do Android hiển thị, app chỉ hướng dẫn và mở cài đặt | Giữ hướng dẫn |
| Số liệu mẫu trong mockup (giờ, tên khóa, % pin, số bản sao lưu…) | Là dữ liệu minh họa | App hiện số thật |
