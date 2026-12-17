# Tổng hợp chỉnh sửa cho phiên bản tiếp theo (chưa làm gì)

Trạng thái: **chỉ ghi nhận**. Chưa sửa mã, chưa vẽ mockup, chưa đẩy lên GitHub.

## Phần 1. Bản chữ mới — anh đã duyệt

File: `ban-giao/de-xuat-ngon-ngu-v1.3.md` (khoảng 120 câu). Gồm:
- 20 quy ước chung (A1–A20). Ví dụ: "hội trường" đổi thành "thiền đường, văn phòng"; "đè" thành "trùng giờ"; "Gõ" thành "Nhập"; "Đẩy lên cloud" thành "Tải lên".
- "Ngày khai giảng" đổi thành **Ngày 0** hoặc **ngày nhập khóa**.
- Tách hai nghĩa của "Hôm nay": tên màn hình viết là **màn hình "Hôm nay"**; nghĩa ngày dùng **trong ngày / ngày hiện tại / ngày mai** (mục F).
- Kiểu nhạc chuông: **Một bài / Đổi theo ngày / Kết hợp nhiều phần**.
- Các tên anh chốt sau: **ⓘ Tìm hiểu về sửa chuông trong ngày** (F1.7), **Đánh thức loa Bluetooth** (Q6), **Kênh phát qua tai nghe** (Q18).

## Phần 2. Thay đổi giao diện (phải có mockup anh duyệt trước khi làm)

### Việc 1. Menu ⋮ của màn hình "Hôm nay"
- Dòng "Sửa chuông hôm nay hoạt động thế nào?" đổi thành **ⓘ Tìm hiểu về sửa chuông trong ngày**. Dòng này chỉ mở phần giải thích, không làm thay đổi gì.
- Thêm **Tạm tắt chuông** vào menu ⋮ này. Mục luôn có sẵn, không cần bật.
- Bỏ Tạm tắt chuông khỏi menu chính ☰.
- Bỏ công tắc "Hiện Tạm tắt chuông ở menu" trong Quản trị.
- Giữ nguyên: thao tác "Tạm tắt chuông và bật lại" vẫn nằm trong danh sách cần mật khẩu.

### Việc 2. Cài đặt › Loa và tai nghe
Chuyển 2 mục từ Quản trị ra đây và bỏ chúng khỏi Quản trị.

```
Tắt loa ngoài                         [công tắc]
    Kênh phát qua tai nghe        ?   [Kênh nhạc      ▾]
    Đánh thức loa Bluetooth       ?   [1 giây         ▾]
─────────────────────────────────────────────
Danh sách tai nghe / loa Bluetooth
Phát thử 1 tiếng chuông
```

- Dùng **dòng cài đặt chuẩn**: tiêu đề ngắn, chọn giá trị bằng **ô sổ xuống**. Không dùng dãy nút lớn.
- Hai dòng này nằm **ngay dưới** công tắc Tắt loa ngoài và thụt vào một chút.
- Khi Tắt loa ngoài đang tắt, hai dòng **hiện mờ**, không chọn được, kèm dòng *"Chỉ dùng khi bật Tắt loa ngoài."* Lý do: em đã kiểm tra mã, lúc đó app luôn dùng loa điện thoại và kênh báo thức.
- Giá trị chọn được:
  - Kênh phát qua tai nghe: Kênh nhạc (mặc định) / Kênh báo thức.
  - Đánh thức loa Bluetooth: Tắt / 0,5 giây / 1 giây (mặc định) / 2 giây.
- Giải thích trong nút ?: viết rõ từng kênh, xem mục Q6 và Q18 trong file bản chữ mới.
- **Anh đã chốt: không cần mật khẩu** cho cả hai mục. Nguyên tắc của anh: cài đặt chỉ liên quan tới cách app chạy, không ảnh hưởng lịch chuông, thì không đặt mật khẩu.

### Việc 3. Ô sổ xuống chọn nhạc chuông
- **Hiện tại:** khi có nhiều bài, danh sách bung ra chiếm hết màn hình. Lý do là ô này chưa giới hạn chiều cao.
- **Sửa:** danh sách nằm trong khung tương đối lớn, khoảng nửa màn hình, hiện được khoảng 7–8 bài; kéo lên xuống để chọn.
- Khi mở ra, danh sách tự cuộn tới bài đang chọn.
- Áp dụng cho mọi chỗ chọn nhạc.

## Phần 3. Quy tắc: không nhắc tới Quản trị ngoài màn Quản trị

- Ở màn hình thường, thông báo và **Hướng dẫn sử dụng**: không bao giờ nhắc tới Quản trị. Chữ "Quản trị" chỉ có trong màn Quản trị và Hướng dẫn quản trị.
- "mật khẩu quản trị" → **mật khẩu** (17 câu báo và hộp nhập mật khẩu).
- Bỏ 2 dòng nhắc Quản trị trong giải thích "Bảo vệ bằng mật khẩu"; "Xóa bớt bản cũ trong Quản trị › Sao lưu" → "Cài đặt › Khôi phục bản tự sao lưu".
- Hướng dẫn sử dụng: sửa 2 câu "mật khẩu quản trị", bỏ câu "quản trị viên dùng Sao lưu trên cloud (Hướng dẫn quản trị, mục 6)".
- Chi tiết: mục G trong file bản chữ mới.

## Phần 4. Hướng dẫn cần sửa theo các thay đổi

Cả bản tiếng Việt và tiếng Anh; bản trong app và bản trong ban-giao/huong-dan/ giữ giống hệt nhau.

**Hướng dẫn sử dụng**
- Toàn bộ: sửa chữ theo bản chữ mới (Hôm nay, ngày nhập khóa, Nhập giờ, Tải lên…).
- Mục 1 Bắt đầu nhanh: "mật khẩu quản trị" → "mật khẩu".
- Mục 2 Màn "Hôm nay": Tạm tắt chuông nay ở menu ⋮ (không còn ở ☰); thêm dòng ⓘ Tìm hiểu về sửa chuông trong ngày.
- Mục 3 Chương trình chuông: tiêu đề "Chuông đè giờ" → "Chuông trùng giờ"; câu mẫu theo bản chữ mới; "mật khẩu quản trị" → "mật khẩu".
- Mục 4 Lịch khóa thiền: "ngày khai giảng" → "ngày nhập khóa"; "Bắt đầu khóa ngay hôm nay" theo quy ước "Hôm nay".
- Mục 5 Cài đặt mở rộng: tiêu đề "Nhạc chuông đổi theo ngày" → "Đổi theo ngày", "Kết hợp nhạc chuông" → "Kết hợp nhiều phần"; ô chọn nhạc mới (khung cuộn).
- Mục 6 Loa và tai nghe: **thêm** Kênh phát qua tai nghe và Đánh thức loa Bluetooth (chuyển từ Hướng dẫn quản trị), ghi rõ chỉ dùng khi bật Tắt loa ngoài.
- Mục 7 Sao lưu: bỏ câu nhắc quản trị viên / Hướng dẫn quản trị.
- Mục 8 Ghim màn hình: "hội trường" → "thiền đường, văn phòng".
- Mục 9: tiêu đề "Kiểm tra trước ngày khai giảng" → "Kiểm tra trước ngày nhập khóa"; Lịch sử "Dừng tay" → "Đã dừng".

**Hướng dẫn quản trị**
- Mục 2 Việc cần mật khẩu: tên thao tác theo bản chữ mới (Sửa chuông trên màn hình "Hôm nay"…); "tích" → "chọn".
- Mục 3 Các công tắc ở menu: bỏ "Hiện Tạm tắt chuông ở menu".
- Mục 4 Kênh phát và loa Bluetooth: bỏ cả mục (đã chuyển ra Hướng dẫn sử dụng, mục 6).
- Mục 6 Sao lưu trên cloud: "Đẩy lên / Lấy về" → "Tải lên / Tải về".

## Phần 5. Cách làm khi anh cho bắt đầu

1. Vẽ mockup cho việc 1, 2, 3 và gửi anh duyệt.
2. Sửa chữ theo bản chữ mới, cả tiếng Việt và tiếng Anh. Hướng dẫn sử dụng và Hướng dẫn quản trị sửa theo cho khớp.
3. Làm việc 1, 2, 3 theo mockup đã duyệt.
4. Viết test cho từng thay đổi và sửa các test đang kiểm tra câu cũ. Không bỏ test nào.
5. Gom tất cả vào một lần đẩy, **hỏi anh trước khi đẩy**, rồi báo kết quả Kiểm thử.
6. Dựng bản thử (1.3-thuN): chỉ làm khi anh cho phép.
