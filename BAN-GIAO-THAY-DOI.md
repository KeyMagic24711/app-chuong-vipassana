# Bàn giao thay đổi: nhánh sua-theo-mockup

Ghi lại cụ thể mỗi lần đẩy đã sửa gì, làm thêm gì. Lần mới ghi lên đầu.
Bản gốc so sánh: `main` = 0.1.10 (commit `68757ef`). Kế hoạch sửa: `ban-giao/tai-lieu/danh-sach-sua-ma.md` ở nhánh `ban-giao`.

---

## Lần 4 · commit `b4100c6` đến `1ac059c` · Nhóm 7 đến 11 và các chọn lựa ở mục 12

### Nhóm 7: Màn chuông đang kêu (mockup 2, 2a)
**Sửa**
- Màn chuông kêu làm lại: nền chuyển màu, bánh xe Pháp vàng, giờ to, tên chuông, tên bài; nút DỪNG CHUÔNG tròn lớn ở dưới; dòng "Đang phát qua …".
- Chuông thường: hiện số đếm lùi tới lúc tự tắt.

**Làm thêm**
- Chương trình Thiền chung có một bài: có thanh kéo để tua tới, lui trong bài, hiện thời gian đã phát / tổng.

### Nhóm 8: Nhạc chuông (mockup 5, 37, 38)
**Sửa**
- Ô tìm nhạc chuông (gõ không dấu vẫn tìm được); hai phần "Có sẵn" và "Đã thêm" có số lượng; mỗi bài có thời lượng, nút nghe thử / dừng.
- Nút "Thêm nhạc chuông" ở góc dưới.

**Làm thêm**
- Bảng thêm nhạc: nghe thử file vừa chọn, hiện thời lượng và dung lượng, đặt "Tên hiển thị". Bấm Hủy thì xóa file vừa chép vào.
- Đổi tên, xóa bài đã thêm; xóa thì các chuông đang dùng bài đó chuyển sang chuông mặc định.

### Nhóm 9: Cài đặt (mockup 4, 19a, 43, 44)
**Sửa**
- Cài đặt chia phần: Giao diện; Chuông (âm lượng, Tắt loa ngoài kèm loa đang nối, Phát thử 1 tiếng chuông); Sao lưu; Bảo mật; Khác (Khắc phục sự cố kèm số việc còn lại, Lịch sử chuông, Giữ app trên màn hình). Cuối màn là phiên bản; chạm 7 lần mở Quản trị, không hiện số đếm.

**Làm thêm**
- Màn "Khôi phục": liệt kê các bản sao lưu tự động, bấm Khôi phục thì hỏi lại rồi xác nhận quản trị.
- Màn "Đổi mật khẩu quản trị": mật khẩu hiện tại, mật khẩu mới, nhập lại.
- Màn "Giữ app trên màn hình": báo đã bật hay chưa, nút mở cài đặt máy.

### Nhóm 10: Quản trị và mật khẩu (mockup 20, 20a, 20b, 26, 33)
**Sửa**
- Màn Quản trị: xem mật khẩu hiện tại (nút Hiện/Ẩn), đặt mật khẩu mới, hai công tắc.
- Hộp nhập mật khẩu làm lại theo mockup; mở khóa sửa trong 10 phút (trước là 5).

**Làm thêm**
- Công tắc "Hỏi mật khẩu": tắt thì thay bằng gõ chữ XAC NHAN (gõ có dấu hay không đều được).
- Công tắc "Sửa nhanh": sửa chuông của khóa đang chạy thì chỉ đổi cho hôm nay, không hỏi lần 2; màn sửa chuông hiện dòng "Chỉ đổi cho hôm nay, Ngày N…".
- Mật khẩu được lưu mã hóa trong máy (Android Keystore) để Quản trị xem lại được.

### Mục 12: các chọn lựa anh đã duyệt
- "Tắt loa ngoài" mặc định **tắt** khi cài mới; máy đang dùng bản cũ thì giữ nguyên như trước.
- Chưa đổi mật khẩu thì Quản trị hiện được mật khẩu mặc định (đọc từ trong APK, đã che bớt).

### Nhóm 11: Khắc phục sự cố, Thiết lập ban đầu, Lịch sử, thông báo (mockup 17, 18, 30, 31)
**Sửa**
- Khắc phục sự cố: thẻ đỏ "Còn N việc cần làm…" hoặc thẻ xanh khi đã xong; mỗi quyền một dòng có dấu tích hoặc chấm than, nút bên phải; dòng pin; thẻ "Thử thật trên máy" và "Chạy thử nhanh một ngày".
- Lịch sử chuông: có nút quay lại (về màn đã mở nó), nhóm theo ngày "Hôm nay · Thứ … dd/MM", mỗi dòng có nhãn Đã kêu / Dừng tay / Bị lỡ / Không kêu được…
- Thông báo pin yếu: "Cắm sạc để chuông HH:mm không bị lỡ."

**Làm thêm**
- Màn "Thiết lập ban đầu" khi mở app lần đầu mà còn quyền chưa cho (không có nút quay lại, nút nhà); nút Xong vào Hôm nay. Thay cho việc mở thẳng Khắc phục sự cố như trước.
- Thông báo "Lỡ N chuông lúc HH:mm" có nút "Xem lịch sử".

### Em tự quyết, anh xem lại giúp
- Khi tắt "Hỏi mật khẩu", các hộp hỏi lần 2 (xóa chuông, đổi chuông khóa đang chạy) cũng đòi gõ XAC NHAN, theo mockup 20a.
- Bật "Sửa nhanh" thì xóa chuông của khóa đang chạy ở Hôm nay cũng không hỏi lần 2.
- Cài đặt, Khắc phục sự cố vẫn mở menu ☰ ở góc trái như các màn trong menu (mockup vẽ mũi tên quay lại).

### Chưa làm
- Chọn ngôn ngữ (Việt, Anh) ở Cài đặt và menu: làm cùng bước tách chữ Việt và Anh (mockup 46, 46a).

### Chưa kiểm tra
- Nhóm 7 đến 11 chưa được biên dịch (máy này không dựng được app). Lần đẩy này sẽ chạy dựng thử trên GitHub để bắt lỗi.

---

## Lần 3 · commit `8c2dea1` đến `b2ede7e` · Nhóm 3 đến 6

Các màn dưới đây làm lại theo mockup đã duyệt, dùng chung bộ thành phần mới `ui/Kit.kt` (thẻ, nút viên thuốc, hộp thoại bo 24, bảng kéo lên, ô tích, nhãn, cảnh báo đỏ, dòng chuông...).

### Nhóm 3: Hôm nay (mockup 1, 32, 47)
**Sửa**
- Đầu màn: ☰, tiêu đề hai dòng ở giữa với nút ngày trước, ngày sau; chạm tiêu đề là về hôm nay; nút + bên phải.
- Thẻ "Kế tiếp HH:MM · tên chuông, còn X" và dòng loa đang phát. Mỗi chuông là một thẻ bo tròn; giữ lâu có menu Sửa, Nhân bản, Xóa.
- Bảng Tạm tắt chuông làm lại: 1 giờ, Đến giờ…, Hết hôm nay, Chọn giờ…; khóa đang chạy thì xác nhận lần 2.
- Bỏ dòng "Khắc phục sự cố" cuối màn (đã có trong menu).

**Làm thêm**
- Cảnh báo đầu màn, mỗi cái có nút sửa ngay: lỡ chuông (Xem → Lịch sử), mất kết nối loa Bluetooth (Nối lại), mất file nhạc (Chọn lại), pin yếu khi sắp có chuông (Đã hiểu), cùng các cảnh báo cũ.
- Thẻ báo khóa sắp bắt đầu (trong 7 ngày), ngày cuối khóa.
- Không có chuông: thẻ với hai nút "Chọn Chế độ mặc định" và "Thêm lịch khóa thiền".
- Nút "Bắt đầu khóa thiền" khi không có khóa nào chạy.
- Xóa chuông ở một ngày của khóa đang chạy: hỏi lần 2, chỉ xóa ở ngày đó, chương trình gốc giữ nguyên.

### Nhóm 4: Thêm / Sửa chuông (mockup 6, 7, 22)
**Sửa**
- Giờ chuông hiện to; bấm vào là hiện bàn phím số để gõ. Thêm chuông mới mở sẵn bàn phím.
- Tên chuông không bắt buộc: để trống thì tự đặt "Chuông HH:MM".
- Nút Lưu ở góc trên; nút "Xóa chuông" ở cuối (chỉ khi sửa).
- Cài đặt mở rộng thu gọn thành một ô; mở ra mới thấy Kiểu nhạc chuông và các phần. Hai phần chồng giờ: viền đỏ, báo rõ, khóa nút Lưu.
- Bỏ các dòng giải thích dài, bỏ danh sách "Hôm nay sẽ phát", bỏ công tắc bật tắt và menu ⋮ trên màn sửa (bật tắt ở thẻ chuông, nhân bản ở menu giữ lâu).

### Nhóm 5: Chương trình chuông (mockup 10 đến 15a, 34 đến 36)
**Sửa**
- Danh sách chương trình: câu giải thích mới, nhãn Khóa thiền / Chế độ mặc định / Thiền chung, mũi tên ›, nút "Tạo chương trình".
- Một chương trình Khóa thiền: dòng "N ngày, từ Ngày -1 đến Ngày 11", dòng "Ngày bắt đầu khóa: Ngày 0 · tên ngày", mỗi ngày có nhãn tên ngày, nhãn "Bắt đầu khóa" và mũi tên ›; nút "Thêm ngày".
- Một ngày, và chương trình một ngày: trình bày như Hôm nay (thẻ chuông, nút + tròn, ⋮ mở Tùy chọn của ngày).
- Tùy chọn chương trình (bảng kéo lên), Đổi tên, Nhân bản (có ô tên bản sao), Xóa (báo rõ số ngày; có lịch đã xếp thì cảnh báo đỏ và xóa lịch đó theo; đang chạy thì không cho xóa).
- Tạo chương trình làm mới: chỉ có tên và hai ô tích Khóa thiền, Thiền chung (chỉ tích được một), kèm giải thích. Không đặt số ngày, không sao chép.

**Làm thêm**
- Giữ lâu một ngày: menu Đặt làm ngày bắt đầu khóa, Chèn ngày trước, Chèn ngày sau, Đổi tên ngày, Xóa ngày.
- Tùy chọn của ngày thêm 3 mục: Đặt làm ngày bắt đầu khóa, Chèn ngày trước, Chèn ngày sau.
- Tùy chọn của chương trình mặc định có "Bỏ Chế độ mặc định".
- Tạo chương trình: gõ tên rồi bấm quay lại hoặc bấm nhà thì hỏi Tạo hay Hủy.

### Nhóm 6: Lịch khóa thiền (mockup 8, 9, 9a, 23, 24, 27 đến 29, 39, 47 đến 47c)
**Sửa**
- Hai thẻ Sắp tới / Đã qua; thẻ khóa đang diễn ra có thanh tiến độ, nút "Đổi ngày đang ở" và "Dừng khóa", dòng "Sau đó: Chế độ mặc định · …". Lịch nhóm theo tháng, mỗi dòng có nút sửa và xóa.
- Thêm / Sửa lịch: chọn chương trình qua bảng mới "Chọn khóa thiền" (chỉ chương trình đã tích Khóa thiền); chọn ngày khai giảng bằng lịch Android đổi sang màu mockup; dòng ngày kết thúc; công tắc nhắc trước. Màn Sửa có nút "Xóa lịch này".
- Trùng lịch: báo đỏ ngay dưới ngày, khóa nút Lưu.
- Đổi ngày đang ở (bảng kéo lên) và Dừng khóa: nhập mật khẩu ngay trong bảng, không mở hộp riêng. Đổi ngày có cả các ngày âm.

**Làm thêm**
- Ngày khai giảng là hôm nay hoặc ngày đã qua vẫn chọn được; bấm Lưu thì hỏi lại "Bắt đầu từ …. Hôm nay là Ngày … của …".
- Màn mới "Bắt đầu khóa thiền": chọn khóa thiền, chọn hôm nay là ngày nào của khóa (mặc định Ngày 0), app ghi ngày bắt đầu và ngày kết thúc, bấm Bắt đầu khóa thì hỏi lại một lần. Trùng lịch đã xếp thì báo đỏ, khóa nút, có nút "Sửa lịch kia". Mở từ màn Hôm nay và từ thẻ đầu menu (khi không có khóa nào chạy).

### Em tự quyết, anh xem lại giúp
- Hôm nay: chạm tiêu đề để về hôm nay (thay cho nút riêng); cảnh báo pin khi pin dưới 30%; báo khóa sắp bắt đầu trong vòng 7 ngày.
- Xóa chương trình đã xếp lịch (chưa chạy): mockup 36 vẽ hộp xóa kèm cảnh báo "lịch đó sẽ bị xóa theo", nên em cho xóa cả lịch đó. Chỉ chặn khi khóa đang chạy.
- Chương trình Khóa thiền bấm "Đặt làm Chế độ mặc định" thì báo không được (Chế độ mặc định chỉ một ngày).

### Chưa kiểm tra
- Trên máy này không dựng được app (bị chặn tải thư viện Android), nên nhóm 3 đến 6 chưa được biên dịch. Lần đẩy này sẽ chạy dựng thử trên GitHub để bắt lỗi.

---

## Lần 2 · commit `903f2e2` · Nhóm 2: khung chung của app

**Sửa**
- Màu cả app theo đúng bộ mockup, chế độ sáng và tối (nền trắng, tiêu đề navy, điểm nhấn vàng; tối: nền xanh đêm, chữ kem). Bo góc thẻ 14, hộp thoại 24. File `ui/Theme.kt`.
- Thanh trên mọi màn: nền trắng, tiêu đề navy 22sp, biểu tượng nét mảnh vẽ lại đúng mockup (`ui/MockIcons.kt`).
- Menu ☰ làm lại như mockup: bánh xe Pháp và tên app ở đầu; thẻ "Đang chạy" (khóa đang chạy, hoặc Chế độ mặc định); các mục Hôm nay, Tạm tắt chuông, Lịch khóa thiền, Chương trình chuông, Nhạc chuông, vạch ngăn, Khắc phục sự cố, Cài đặt; cuối menu chọn Giao diện (Theo máy, Sáng, Tối), bấm là đổi ngay.
- Bỏ Lịch sử chuông khỏi menu (vẫn mở được từ Cài đặt).
- Đổi tên: "Lịch khai giảng" thành "Lịch khóa thiền"; "Kiểm tra độ tin cậy" thành "Khắc phục sự cố" (cả trên thông báo). Nút thêm lịch ghi "Thêm lịch mới". Màn sửa lịch: "Thêm/Sửa lịch khóa thiền".
- Bỏ câu "Xem màn Kiểm tra độ tin cậy" ở Hôm nay, thay bằng nút "Khắc phục sự cố".

**Làm thêm**
- Biểu tượng nhà ở góc trên mọi màn (trừ Hôm nay): bấm một lần là về Hôm nay.
- Đang sửa chuông hoặc lịch khóa thiền mà chưa lưu, bấm nhà thì hỏi "Chưa lưu thay đổi" với Hủy và Lưu; chọn nút nào cũng về Hôm nay. Lưu mà bị lỗi (vd. trùng giờ) thì ở lại màn để thấy lỗi.
- Biểu tượng bánh xe Pháp `res/drawable/ic_wheel.xml` (lấy từ biểu tượng app).

**Chưa làm trong nhóm 2 (để bước sau)**
- Chọn Ngôn ngữ ở cuối menu: làm cùng bước tách chữ Việt và Anh.
- Nút "Bắt đầu khóa thiền" trong thẻ menu: làm ở nhóm 6.
- Màn Thiết lập ban đầu (không có nút nhà): nhóm 11. Màn Tạo chương trình hỏi "Chưa lưu": nhóm 5.

---

## Lần 1 · commit `0fd5d5b` · Dữ liệu và lỗi Tạm tắt (đã dựng thành v0.1.11 thử và v0.1.12 trên Releases)

**Làm thêm (dữ liệu)**
- Chương trình có **ngày bắt đầu khóa (Ngày 0)**; các ngày trước đó đánh số âm (Ngày -1...). Cột mới `startIndex`, `startManual`.
- Loại chương trình **Thiền chung** (cột `isShared`): sửa chuông không phải xác nhận lần 2.
- **Chế độ mặc định không bắt buộc**: bỏ trống thì ngày không có khóa sẽ "Hôm nay không có chuông nào".
- Cơ sở dữ liệu lên bản 4 (tự nâng từ bản 3, giữ dữ liệu). File sao lưu lên bản 4; file cũ vẫn nhập được.
- Lịch khóa thiền tính đúng ngày đầu khi chương trình có ngày âm: báo "Bắt đầu kêu chuông: ... (Ngày -1, trước ngày khai giảng)", kiểm tra trùng lịch tính từ ngày âm đầu tiên, nhắc tối hôm trước ngày đầu tiên.
- Chèn ngày, xóa ngày giữ đúng ngày bắt đầu (xóa đúng ngày bắt đầu thì ngày kế tiếp thành Ngày 0).

**Sửa lỗi**
- Bảng Tạm tắt chuông tự hiện lại mỗi lần quay về Hôm nay.

**Lưu ý**
- Đã cài bản này thì muốn quay lại 0.1.10 phải gỡ app rồi cài lại (cơ sở dữ liệu bản 4).
