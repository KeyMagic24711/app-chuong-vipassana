# Rà soát bản 1.3-thu5 (18/12/2026)

Phạm vi: rà toàn bộ cách người dùng thao tác trên bản 1.3-thu5: Hôm nay, Chương trình, Lịch khóa thiền, sửa chuông, Tạm tắt, Nhạc chuông, Loa và tai nghe, Sao lưu, Cloud, Cập nhật, Khắc phục sự cố, Lịch sử, màn chuông kêu và thông báo.
Lần này chỉ đọc mã và đề xuất, **chưa sửa gì**.

Ký hiệu: 🖼 = cần vẽ mockup cho anh duyệt trước · ✏ = đổi chữ, cần anh duyệt câu chữ.
Không mục nào phải đổi cấu trúc dữ liệu, nên không cần migration Room.

---

## A. Lỗi thật: người dùng mất thay đổi hoặc mất dữ liệu mà không biết

### A1. Sửa một ngày khác ở màn Hôm nay thì thay đổi tự mất (Chế độ mặc định nhiều ngày)
- **Cách gặp lỗi:**
  1. Chế độ mặc định là chương trình nhiều ngày.
  2. Hôm nay anh đã sửa một chuông, ví dụ tắt chuông 05:30.
  3. Anh bấm mũi tên sang xem ngày mai, rồi sửa hoặc thêm chuông ở ngày đó.
- **Chuyện gì xảy ra:** thay đổi được ghi vào bản tạm của hôm nay. Qua nửa đêm app tự bỏ bản tạm này, nên ngày mai chuông vẫn như cũ. App không báo gì.
- **Vì sao nguy hiểm:** người dùng tin là đã sửa xong, đến giờ chuông vẫn kêu sai.
- **Đề xuất:** khi đang xem ngày khác (không phải hôm nay), mọi thao tác sửa, thêm, xóa ghi thẳng vào **lịch gốc** (gộp với B1 bên dưới). Có test cho đúng tình huống này.

### A2. Hộp "Chưa lưu thay đổi" khi sửa chuông: nút "Hủy" lại là **bỏ thay đổi** ✏
- **Chuyện gì xảy ra:** đang sửa chuông mà bấm Quay lại, app hỏi với hai nút "Lưu" và "Hủy". Nhiều người hiểu "Hủy" là "đóng hộp này, ở lại sửa tiếp". Thực ra nút này bỏ hết thay đổi và thoát.
- Câu trong hộp ("…để về màn hình Hôm nay") cũng sai khi anh mở chuông từ Chương trình chuông, vì lúc đó app quay về màn ngày của chương trình.
- **Đề xuất:** dùng 3 nút như hộp khi bấm nút Home: **Ở lại · Không lưu · Lưu**. Câu chữ: "Lưu thay đổi của chuông 05:30 Thiền sáng trước khi thoát?"

### A3. Khôi phục hoặc nhập file sao lưu không giữ lại dữ liệu đang có
- **Chuyện gì xảy ra:** cài bản từ cloud thì app tự lưu một bản trước khi thay. Nhưng **Nhập từ file** và **Khôi phục bản tự sao lưu** thay ngay toàn bộ dữ liệu.
- **Vì sao nguy hiểm:** nếu bấm nhầm một bản cũ, những gì sửa từ lần sao lưu gần nhất (hoặc tất cả, nếu chưa bật tự sao lưu) sẽ mất hẳn.
- **Đề xuất:** dùng chung cách của cloud. Trước khi nhập hoặc khôi phục, app tự lưu một bản "Trước khi khôi phục" trong máy; không lưu được thì không nhập. Bản này hiện trong danh sách Khôi phục bản tự sao lưu.

---

## B. Logic không thuận với cách nghĩ của người dùng

### B1. Màn Hôm nay khi xem ngày khác: sửa là đổi lịch gốc mãi mãi, mà không nói 🖼 ✏
- **Hiện nay:**
  - Ở Chế độ mặc định, khi chưa sửa gì hôm nay, xem ngày khác rồi sửa thì app đổi thẳng chương trình gốc, áp dụng cho mọi vòng sau.
  - Trong khi đó, sửa ở ngày hôm nay thì chỉ đổi hôm nay.
  - Hai cách xử lý khác nhau trên cùng một màn, mà không có lời nào báo.
- **Đề xuất:** khi đang xem ngày khác, dòng "Đang xem…" thêm một câu ngắn: "Sửa ở đây đổi luôn chương trình gốc". Cách ghi cũng thống nhất như A1.

### B2. Sửa chương trình khóa thiền trong lúc khóa đang chạy: không ăn vào khóa đang chạy 🖼 ✏
- **Hiện nay:** khi khóa bắt đầu, app chép ra một bản chạy riêng. Vào Chương trình chuông › Khóa 10 ngày để sửa ngày 7 thì khóa đang chạy **không đổi**; chỉ lần khóa sau mới dùng bản sửa. Màn chương trình không báo gì.
- **Vì sao không thuận:** người dùng sẽ nghĩ đã sửa xong cho khóa đang chạy.
- **Đề xuất:**
  - Khi chương trình đang được một khóa dùng, đầu màn chương trình hiện một thẻ: "Khóa đang chạy dùng bản riêng. Sửa ở đây áp dụng cho lần khóa sau. Muốn sửa khóa đang chạy: vào Hôm nay."
  - Trong thẻ có thể thêm nút **"Áp dụng cho khóa đang chạy"**: chép các ngày từ ngày mai trở đi vào bản đang chạy.

### B3. Thông báo "không sửa hay xóa được" khi chương trình có trong Lịch khóa thiền là sai ✏
- **Hiện nay:** câu báo nói không sửa hay xóa được. Thực tế chỉ bị chặn **xóa chương trình** và **tắt "Dùng cho khóa thiền"**; sửa chuông vẫn được.
- **Đề xuất:** "Chương trình đang có trong Lịch khóa thiền nên không xóa hay tắt Dùng cho khóa thiền được." Sửa câu tương ứng trong hướng dẫn.

### B4. Hộp xóa chương trình nói "chỉ lấy lại được bằng file sao lưu", nhưng thật ra có nút Hoàn tác ✏
- **Đề xuất:** "Bấm Hoàn tác ngay sau khi xóa nếu nhầm; sau đó chỉ lấy lại được bằng file sao lưu."

### B5. Dừng khóa không hoàn tác được
- **Hiện nay:** xóa khóa thì có Hoàn tác, nhưng **Dừng khóa** thì không. Bấm nhầm thì phải tạo lại khóa và chỉnh ngày hiện tại bằng tay.
- **Đề xuất:** sau khi dừng, hiện thanh "Đã dừng khóa · Hoàn tác" 5 giây như các chỗ xóa khác. Đây là kiểu thanh đã có sẵn nên không cần mockup.

### B6. Chuông "Kết thúc lúc" bị đánh dấu đã qua hoặc kế tiếp theo giờ kết thúc
- **Hiện nay:** màn Hôm nay so giờ của chuông, không so giờ chuông thật sự bắt đầu kêu. Ví dụ chuông "Kết thúc lúc 05:00" dài 10 phút, thật ra bắt đầu kêu 04:50. Lúc 04:52 app vẫn ghi chuông này là "kế tiếp", dù chuông đang kêu.
- **Đề xuất:** tính theo giờ bắt đầu thật, giống cách app hẹn chuông.

### B7. Thông báo thường trực ghi "Bluetooth" cả khi dùng tai nghe dây ✏
- **Hiện nay:** khi bật Tắt loa ngoài mà chưa có thiết bị, thông báo ghi "Chưa kết nối được loa Bluetooth…" dù có thể người dùng dùng tai nghe dây. Dòng này chỉ được tính lúc hẹn chuông, nên cắm hoặc rút tai nghe xong vẫn hiện chữ cũ.
- **Đề xuất:**
  - Đổi chữ thành "Chưa có tai nghe hay loa Bluetooth, chuông sẽ kêu ở loa điện thoại".
  - Tính lại dòng này mỗi khi cắm hoặc rút tai nghe, hay kết nối hoặc ngắt Bluetooth.

### B8. Tạm tắt "Đến hết ngày" ghi "Bật lại 14:00 sáng mai" ✏
- **Hiện nay:** chữ "sáng mai" luôn được ghi kèm, kể cả khi chuông đầu tiên ngày mai là buổi chiều.
- **Đề xuất:** "Bật lại lúc 14:00 ngày mai".

---

## C. Nên bổ sung

### C1. Hết chuông hôm nay thì màn Hôm nay không cho biết chuông kế tiếp 🖼
- **Hiện nay:** sau chuông cuối ngày, thẻ "Kế tiếp" biến mất. Người dùng không biết sáng mai chuông đầu tiên là mấy giờ (phải kéo thông báo xuống mới thấy).
- **Đề xuất:** thẻ Kế tiếp ghi "Ngày mai 04:00 · Thức dậy".

### C2. Tên chuông tự đặt "Chuông 05:30" không đổi theo giờ
- **Hiện nay:** để trống tên thì app lưu sẵn chữ "Chuông 05:30". Đổi giờ sang 06:00 thì tên vẫn là "Chuông 05:30".
- **Đề xuất:** để trống tên thì không lưu chữ; app tự hiện "Chuông + giờ hiện tại". Chuông cũ đang có tên tự đặt trùng đúng mẫu đó cũng được tự sửa theo.

### C3. Cảnh báo trước khi cập nhật app nếu sắp có chuông ✏
- **Hiện nay:** trong lúc Android cài bản mới, app bị tắt vài giây. Nếu đúng lúc đó tới giờ chuông thì có thể lỡ chuông. Sau khi cài xong app tự hẹn lại, nên chỉ lo đúng chuông trùng lúc cài.
- **Đề xuất:** nếu trong 10 phút tới có chuông, hoặc đang có khóa thiền, bấm "Tải và cài" sẽ hỏi: "Sắp có chuông 05:30. Nên cài sau chuông. Vẫn cài?"

### C4. Hoàn tác khi xóa một ngày của chương trình
- **Hiện nay:** xóa chuông, xóa chương trình hay xóa nhạc đều có Hoàn tác; riêng xóa ngày thì không.
- **Đề xuất:** thêm thanh Hoàn tác như các chỗ khác.

### C5. Nhãn "Hiện tại" cho chương trình khóa đang chạy
- **Hiện nay:** ở danh sách Chương trình chuông, nhãn "Hiện tại" chỉ có ở Chế độ mặc định. Khi khóa đang chạy, chương trình của khóa không có nhãn, nên khó biết chuông hôm nay lấy từ đâu.
- **Đề xuất:** gắn nhãn "Đang chạy" cho chương trình đó.

### C6. Tải nhạc từ kho âm thanh đang cần mật khẩu
- **Hiện nay:** tải một bài về máy chỉ thêm nhạc vào danh sách, không đổi chuông nào. Theo quy tắc anh đặt (việc không đổi lịch chuông thì không cần mật khẩu), có thể bỏ mật khẩu ở bước này.
- Anh quyết giữ hay bỏ.

### C7. (Nhẹ) Đang sửa chuông mà máy yếu tắt app ngầm thì mất màn đang sửa
- **Hiện nay:** khi chọn file nhạc, app sang trình chọn file. Máy ít RAM có thể tắt app ngầm; quay lại thì về màn Hôm nay và mất phần đang sửa dở.
- Tình huống ít gặp. Sửa được nhưng tốn công; đề xuất để sau.

---

## D. Chữ

- **D1.** Bản tiếng Anh còn "Opening day / Set as opening day", chưa theo cách gọi mới "ngày nhập khóa". Đề xuất "Arrival day / Set as arrival day". ✏
- **D2.** Các câu ở A2, B3, B4, B7, B8, C3 như trên. ✏

---

## Thứ tự đề xuất làm

1. Làm trước: **A1, A2, A3** (lỗi mất dữ liệu).
2. Tiếp theo: **B1–B8**. B1 và B2 cần mockup.
3. Làm khi có thời gian: **C1–C6** và **D1**. C1 cần mockup.

Mỗi mục sửa có test đi kèm. Câu chữ mới và mockup gửi anh duyệt trước khi làm. Bản thử tiếp theo đặt tên 1.3-thu6.
