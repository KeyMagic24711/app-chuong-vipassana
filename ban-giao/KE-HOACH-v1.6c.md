# Kế hoạch bản 1.6c

**Ủy quyền 25/12/2026:** chủ dự án duyệt và cho toàn quyền làm bản 1.6c đến khi ra file APK chính thức. Hết hiệu lực khi phát hành xong. Các quy tắc cấm trong `LENH-TIEP-TUC.md` vẫn giữ nguyên.

Chi tiết từng mục nằm ở `KE-HOACH-BAN-SAU.md`; bản cuối của từng màn: Mẫu 45 (kiểu 1), 46, 49, 50, 51, 52, 53, 55, 56, 57, 58, 59, 71 (hai bài xem 70.3), 72, 73.

- [x] Bước 1: lỗi A1 đến A9 (A9 cùng màn của máy chủ)
- [x] Bước 2: mẫu khóa, lịch, tải nhạc: B4 đến B12
- [x] Bước 3: Sửa chuông: B18
- [x] Bước 4: Worker: B13, B14, B16, B17, A10
- [x] Bước 5: Bell Remote và máy chủ: B1, B2, B3, B13 đến B17, B19
- [x] Bước 6: cải tiến nhỏ C5 đến C12, C14, C15, C17
- [x] Bước 7a: sửa và thêm test, chạy hết một lượt rồi sửa một lượt (khi giao diện không đổi nữa)
- [x] Bước 7b: hướng dẫn tiếng Việt, tiếng Anh, theo màn đã chốt
- [x] Bước 7c: triển khai Worker mới (phải lên trước app; app 1.6b vẫn chạy được)
- [ ] Bước 7d: đẩy mã, chờ "Kiểm thử" xanh, dựng, phát hành (versionCode từ 149), kiểm tra hai file APK

Thứ tự này do phần nào phần khác cần dùng thì làm trước: lỗi gộp tách ngày (1) là gốc của lịch (2) và Sửa chuông (3); Worker (4) phải có trước Bell Remote (5); các chỗ nhỏ (6) không phần nào phụ thuộc; test và hướng dẫn chờ giao diện chốt.

Không làm trong bản này: C1, C2 (đổi cách chuông kêu, cần chủ dự án chọn riêng), C3, C4, C18.
