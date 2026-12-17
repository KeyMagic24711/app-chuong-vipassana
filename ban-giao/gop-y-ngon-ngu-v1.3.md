# Góp ý của anh Việt về đề xuất ngôn ngữ (ghi nhận, chưa sửa)

1. A17 — thay "ngày khai giảng" bằng **"Ngày 0"** hoặc **"ngày nhập khóa"** (không dùng "ngày đến").
2. Chữ "Hôm nay" bị dùng lẫn hai nghĩa: tên màn hình và ngày hiện tại. Phải phân biệt rõ.
   - Gợi ý của anh: Thay đổi chuông trên màn hình "HÔM NAY" chỉ áp dụng cho ngày đó. Sang ngày hôm sau, chuông sẽ theo lịch gốc. (anh thấy câu này vẫn còn văn nói, nhờ em chỉnh)
   - Đề xuất của em (chờ anh chốt khi tổng hợp):
     - Tên màn hình luôn viết: màn hình "Hôm nay" (có chữ "màn hình", có ngoặc kép).
     - Nghĩa ngày: không dùng "hôm nay"; dùng "trong ngày", "ngày hiện tại", "ngày mai".
     - Câu mẫu: Thay đổi trên màn hình "Hôm nay" chỉ áp dụng trong ngày. Từ ngày mai, chuông chạy lại theo lịch gốc.
     - Áp cho mọi câu có chữ "Hôm nay"/"hôm nay" (khoảng 40 câu), em sẽ liệt kê từng câu khi tổng hợp.
3. E4 — Kiểu nhạc chuông thống nhất: **Một bài** / **Đổi theo ngày** / **Kết hợp nhiều phần** (thay cho "Nhiều phần" em đề xuất).

**Anh đã duyệt bản chữ mới (de-xuat-ngon-ngu-v1.3.md, đã gộp 3 góp ý).** Chưa làm, chưa đẩy.

# Các điều chỉnh cho phiên bản tiếp theo (ghi nhận, chưa làm)
1. Dòng menu ⋮ "Sửa chuông hôm nay hoạt động thế nào?" (F1.7): phải đọc ra là **xem thông tin/giải thích**, không giống một thao tác.
   **Anh đã chốt: ⓘ Tìm hiểu về sửa chuông trong ngày** (có biểu tượng ⓘ ở đầu dòng; đã cập nhật vào de-xuat-ngon-ngu-v1.3.md, mục F1.7).
   Tiêu đề hộp giải thích giữ: Sửa chuông trên màn hình "Hôm nay".
2. **Tạm tắt chuông chuyển vào menu ⋮ của màn hình "Hôm nay"** (cùng danh sách với ⓘ Tìm hiểu về sửa chuông trong ngày).
   - Bỏ khỏi menu chính (☰).
   - Bỏ công tắc "Hiện Tạm tắt chuông ở menu" trong Quản trị (luôn có trong ⋮, không cần bật).
   - Lý do: tạm tắt chỉ là một phần nhỏ của màn hình "Hôm nay".
   - Giữ: thao tác "Tạm tắt chuông và bật lại" vẫn nằm trong danh sách cần mật khẩu của Quản trị.
   - Đổi bố cục menu → em vẽ mockup cho anh duyệt trước khi làm. Hướng dẫn sử dụng và quản trị sửa theo.
3. **Chuyển 2 mục từ Quản trị ra Cài đặt › Loa và tai nghe** (anh gửi ảnh chụp):
   - "Kênh phát cho tai nghe và loa Bluetooth" (Kênh nhạc / Kênh báo thức).
   - "Thời gian lặng đánh thức loa Bluetooth" (Tắt / 0,5 / 1 / 2 giây) — tên mới theo Q6: "Khoảng lặng trước khi phát qua loa Bluetooth".
   - Bỏ 2 mục này khỏi Quản trị.
   - Em đề xuất: đổi 2 mục này cũng theo thao tác "Âm lượng và loa phát" trong danh sách cần mật khẩu (chờ anh chốt khi tổng hợp).
   - Đổi bố cục → vẽ mockup Cài đặt › Loa và tai nghe cho anh duyệt trước. Hướng dẫn sử dụng và quản trị sửa theo.
   - **Bổ sung của anh cho điều 3:**
     - Trong Cài đặt, thiết kế theo kiểu dòng cài đặt chuẩn của app: một dòng tiêu đề ngắn + giá trị đang chọn bên dưới, chạm vào thì mở hộp chọn. Không dùng dãy nút lớn như ảnh (kiểu đó chỉ hợp màn menu).
     - Tiêu đề phải ngắn, chỉ nêu điều cần thiết; phần giải thích để trong nút ? bên cạnh. "Thời gian lặng đánh thức loa Bluetooth" quá dài, không phù hợp.
     - Đề xuất tiêu đề (chờ anh chốt):
       - **Anh đã chốt: Kênh phát qua tai nghe** — giá trị: Kênh nhạc / Kênh báo thức; giải thích viết rõ từng kênh (đã cập nhật vào de-xuat-ngon-ngu-v1.3.md, mục Q18)
       - **Anh đã chốt: Đánh thức loa Bluetooth** — giá trị: Tắt / 0,5 giây / 1 giây / 2 giây (đã cập nhật vào de-xuat-ngon-ngu-v1.3.md, mục Q6)
   - Đã kiểm tra mã: Kênh phát chỉ có tác dụng khi bật "Tắt loa ngoài" và đang có tai nghe/loa Bluetooth; còn lại luôn loa điện thoại + kênh báo thức. "Đánh thức loa Bluetooth" cũng chỉ chạy khi phát ra loa Bluetooth. → Hai dòng này hiện mờ khi Tắt loa ngoài đang tắt (ghi trong Q18).
   - Thứ tự trong Cài đặt › Loa và tai nghe: công tắc **Tắt loa ngoài** → ngay bên dưới, liền nhau: **Kênh phát qua tai nghe**, **Đánh thức loa Bluetooth** (thụt vào một chút, hiện mờ khi công tắc tắt) → sau đó mới tới danh sách thiết bị và nút Phát thử. Thể hiện trong mockup.
   - Giá trị của **Kênh phát qua tai nghe** và **Đánh thức loa Bluetooth** chọn bằng **ô sổ xuống** (dropdown), không mở hộp thoại riêng.
4. **Ô sổ xuống chọn nhạc chuông** (Sửa chuông và các chỗ chọn nhạc khác):
   - Hiện tại: danh sách bung ra chiếm hết màn hình khi có nhiều bài.
   - Sửa: danh sách có chiều cao giới hạn — khung tương đối lớn (khoảng nửa màn hình, hiện được ~7–8 bài), không quá nhỏ; kéo lên xuống để chọn.
   - Mở ra thì tự cuộn tới bài đang chọn.
   - Đã kiểm tra mã: ô này (RingtonePicker) chưa đặt giới hạn chiều cao nên mới chiếm hết màn hình.
   - Đổi giao diện → có mockup cho anh duyệt trước.
5. Mật khẩu: **Kênh phát qua tai nghe** và **Đánh thức loa Bluetooth** không cần mật khẩu. Nguyên tắc của anh: cài đặt chỉ liên quan tới cách app chạy, không ảnh hưởng lịch chuông, thì không đặt mật khẩu.
6. Hướng dẫn sử dụng và quản trị phải sửa theo mọi thay đổi trên (danh sách mục ở tong-hop-chinh-sua-ban-tiep-theo.md, Phần 4).
7. **Không bao giờ nhắc tới Quản trị** ở màn hình thường, thông báo và Hướng dẫn sử dụng; "mật khẩu quản trị" → "mật khẩu" (mục G trong de-xuat-ngon-ngu-v1.3.md).
