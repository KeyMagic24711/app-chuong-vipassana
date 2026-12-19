# Icon bản 1.4.1

- `mau-icon-duyet.png`: mẫu chủ dự án gửi và duyệt ngày 19/12/2026 ("OK duyệt mẫu này làm luôn bản 1.4.1 chính thức luôn nhé"). Trước đó có một mẫu vẽ nét (chuông nét vàng); mẫu này thay hẳn.
- `tao-icon.py`: script tạo ảnh icon từ mẫu. Cắt phần trong của mỗi khung (bỏ viền kính 22 điểm ảnh, vì máy tự cắt khung icon), làm mờ góc bo để máy cắt icon vuông không lộ viền, kéo dài màu mép ra lớp 108dp, tạo ảnh đơn sắc theo độ vàng. Chạy: `python3 tao-icon.py mau-icon-duyet.png <thư mục ra>`, rồi chép `chuong/mipmap-*` vào `app/src/main/res/` và `remote/mipmap-*` vào `app/src/remote/res/`.
- `xem-truoc-icon.png`: ảnh xem trước đã gửi chủ dự án (cắt tròn, bo góc, vuông; cỡ thật; icon theo chủ đề; nền tối).
- Lưu ý: máy cắt icon tròn thì mép vòng gợn dưới chuông và thanh trượt của Bell Remote bị lẹm nhẹ (đã báo chủ dự án).
