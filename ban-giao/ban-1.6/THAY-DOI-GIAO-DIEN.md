# Bản 1.6: từng ý thay đổi giao diện

So với bản 1.5 đang phát hành. Cột "Màn" là số thứ tự trong ảnh ở [`mockup/README.md`](mockup/README.md).
Kế hoạch code: [`../KE-HOACH-v1.6.md`](../KE-HOACH-v1.6.md)

## Chung cho 2 app

| # | Bản 1.5 | Bản 1.6 |
|---|---|---|
| C1 | Một bộ màu Chánh Điện | Hai bộ: **Cổ điển** và **Hiện đại**, chọn trong Cài đặt |
| C2 | Sáng, Tối, Theo máy | Giữ, có ở cả hai bộ |
| C3 | Phông của máy | Plus Jakarta Sans |
| C4 | Màn chuông đang kêu | Giữ nguyên bố cục, chỉ đổi màu |
| C5 | Icon nền kem | Icon nền xanh đen, hình vàng đồng: [xem ảnh](icon/README.md) |

## App chuông (Mẫu 12.3)

| # | Bản 1.5 | Bản 1.6 | Màn |
|---|---|---|---|
| A1 | Menu 4 mục | Còn 3: Hôm nay, Khóa thiền, Cài đặt | 1 |
| A2 | Thẻ Chuông kế tiếp riêng, danh sách bên dưới | Danh sách gọn, chuông kế tiếp tô màu ngay trong hàng | 1 |
| A3 | Chuông đã qua làm mờ | Gom thành một dòng, bấm Hiện mới sổ ra | 1, 3 |
| A4 | Hết ngày thì trống | Nối sang chuông ngày mai | 3 |
| A5 | Lịch sử chuông là màn riêng | Bấm ‹ về ngày trước, thấy chuông nào đã kêu | 4 |
| A6 | Chuông lỡ chỉ ghi trong Lịch sử | Báo ngay ở Hôm nay, có Đánh bù | 2 |
| A7 | Dời giờ phải sửa từng chuông | Dời giờ các chuông còn lại, xem trước, có Hoàn tác | 5, 6, 7 |
| A8 | Chưa có | Đánh chuông ngay, giữ 1 giây | 8 |
| A9 | Tạm tắt chuông trong ⋮ | Giữ | 9 |
| A10 | Sửa chuông mở cả màn | Bảng kéo lên, nút ±1, ±5 phút | 10 |
| A11 | Sửa ở Hôm nay rồi mới chọn cập nhật lịch gốc | Chọn phạm vi ngay khi sửa: hôm nay, hết khóa, cả khóa sau | 10 |
| A12 | Kết hợp nhiều phần | Phát thêm bài. Chuông cũ 3 phần trở lên vẫn dùng được | 11 |
| A13 | 13 thao tác chọn cần mật khẩu | Một công tắc Chống bấm nhầm, PIN 4 số | 12, 13, 36 |
| A14 | Ghim màn hình, Màn hình chính nằm rời | Màn trực: đồng hồ to, đặt ngang được, giữ để thoát | 15, 16, 17, 31 |
| A15 | Lịch và Chương trình là 2 mục | Khóa thiền, 2 thẻ Lịch và Mẫu khóa | 18, 21 |
| A16 | Xếp khóa qua hộp chọn ngày | Lịch tháng nằm sẵn trên màn, chạm ngày trống là xếp, thấy ngay các khóa đã xếp | 18, 19 |
| A17 | Mỗi ngày của khóa một thẻ | Ngày giống nhau gom thành kiểu ngày, tách ra được | 22, 23, 24 |
| A18 | Tạo chương trình với nhiều công tắc | Tạo mẫu khóa: tên và chép từ khóa có sẵn | 25 |
| A19 | Khắc phục sự cố, thử chuông, chạy thử | Kiểm tra máy, app tự kiểm mỗi sáng | 28 |
| A20 | Loa và tai nghe, có chọn kênh | Chuông kêu ở đâu, app tự chọn kênh | 29 |
| A21 | Nhạc chuông | Giữ đủ như cũ (tìm, thêm, sửa, tải từ kho), sắp gọn lại | 30 |
| A22 | Nhiều chỗ sao lưu | Sao lưu và đổi máy, một màn | 32 |
| A23 | Thiết lập ban đầu | 3 bước: quyền, nghe thử, khóa đang chạy | 37, 38, 39 |
| A24 | Quản trị 6 ô | 4 ô. Lối vào giữ nguyên | 35 |

## Bell Remote (Mẫu 13.6)

| # | Bản 1.5 | Bản 1.6 | Màn |
|---|---|---|---|
| R1 | Một màn dài phải cuộn, nhiều thẻ | Màn chính vừa một màn hình, dưới cùng 2 nút nhỏ: Sửa app chuông, Cài đặt | 1 |
| R2 | Nút "Thử chuông" và "Dừng chuông" nằm giữa màn | Hai nút vuông bằng nhau: Đánh chuông, Dừng chuông | 1, 3 |
| R3 | Lệnh chờ tới 2 phút | Quá 15 giây tự hủy, không kêu trễ | 2, 7 |
| R4 | Đang gửi thì các nút bị mờ, không hủy được | Bấm Dừng là hủy | 2 |
| R5 | Không rõ máy có mạng không | Dòng liên lạc trên cùng, nút Kiểm tra | 1, 10, 11 |
| R6 | Dời, bỏ qua phải vào sửa chuông | Muộn 5, Muộn 10, Bỏ qua ngay ở màn chính | 5 |
| R7 | Tạm tắt, âm lượng | Giữ, thêm Dời cả buổi | 9, 14 |
| R8 | Không báo chuông lỡ | Báo và Đánh bù ngay | 6, 26 |
| R9 | Máy mất mạng hiện như lỗi | "Máy đang tự chạy", không báo đỏ | 10, 12 |
| R10 | Sửa xong bấm Gửi cho máy | Giữ cách này, thêm số chỗ chưa gửi và nhắc ở màn chính | 15, 16, 20 |
| R11 | Khóa bằng mật khẩu | Giữ mật mã, thêm vân tay | 22, 23, 24 |
| R12 | Không có thông báo | Chuông không kêu, máy yếu pin, có mạng lại | 21, 26 |
| R13 | Chưa có | Máy này luôn có mạng, Người ở gần máy | 21 |

## Hướng dẫn thiền và app chủ (Mẫu 14.12, giữ kín)

| # | Ý | Màn |
|---|---|---|
| H1 | Giữ chữ Cài đặt 7 giây để vào, màn thường không có dấu gì | 4 |
| H2 | Màn Kích hoạt có một ô nhập và nút, không dùng bàn phím số kiểu màn khóa | 5 đến 9 |
| H3 | Chọn khóa, chọn Tự bấm hoặc Tự động | 26, 27, 39 |
| H4 | Màn phát có thanh kéo, sáng và tối | 36 đến 41 |
| H5 | Tự sửa lịch, đổi bài, đặt về mặc định | 28 đến 35, 42 |
| H6 | App chủ: danh sách app được dùng nằm trên cùng | 14 đến 17 |
| H7 | App chủ: soạn khóa và kho bài | 21 đến 25 |
| H8 | App chủ: các máy khác để ẩn | 18, 19, 20 |
| H9 | Màn 10 lần chạm Phiên bản không còn hiện "Kích hoạt máy chủ" với người thường | |

Bộ Hiện đại cho phần này chưa có mẫu.
