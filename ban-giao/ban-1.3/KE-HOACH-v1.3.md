# Kế hoạch bản 1.3 (bản ghép, 16/12/2026)

Nguồn: KE-HOACH-v1.2.md mục "Bản 1.3" trên nhánh ban-1.2 (commit b896641), ghép thêm các ý anh Lucas nói sáng 16/12/2026. File trong kho mã chưa sửa (thread bản 1.2 đang làm trên nhánh đó; hỏi anh trước khi đẩy).

## Thay đổi so với file trong kho mã
- 16/12 11:22: bỏ GitHub cho âm thanh, dùng Cloudflare R2. R2 đã bật trên tài khoản Cloudflare của anh (11:37). 11:50 đã tạo bucket vipassana-bell-data (vùng APAC), chưa bật đọc công khai. Cách kết nối: xem KET-NOI-CLOUDFLARE.md.
- 16/12 10:39: âm thanh 47 bài, tên theo bảng Title anh gửi (không lấy từ tiêu đề trong file mp3), nhóm theo Album: Morning Chantings, Dohas, Special Chantings, Group Sittings. Danh sách: data-am-thanh/danh-sach-am-thanh.json.
- 16/12 11:37: anh hỏi đặt file chế độ mặc định chuẩn trên R2: được, thuộc Việc 14.
- 16/12 11:48: anh bảo tải âm thanh lên luôn (không đợi 1.3), và lưu kế hoạch, cách làm lên GitHub để hết hạn mức thì AI khác tiếp được.
- 16/12 11:44: anh nói bản sao lưu riêng của từng máy cũng đẩy lên R2 được: thêm Việc 16.
- Việc 15 (APK tự cập nhật) trong file gốc đặt ở kho GitHub công khai. 16/12 11:45 anh chọn: đặt APK trên R2.

## Các việc
| Việc | Nội dung | Cần có trước |
| --- | --- | --- |
| 12 | Kho âm thanh trên Cloudflare R2 (47 bài, ~2,1 GB), app bấm tải về từng bài, tên theo bảng của anh | Bucket vipassana-bell-data (đã tạo), bật đọc công khai; đưa file lên (connector Cloudflare khó đẩy file lớn, thử 1 file nhỏ trước; dự phòng: anh kéo thả trên trang R2); thêm quyền INTERNET; mockup |
| 13 | Nhóm âm thanh: Chuông (4 nhạc có sẵn), Morning Chantings, Dohas, Special Chantings, Group Sittings, Tự thêm; nhóm trống thì ẩn | Mockup màn chọn âm thanh; anh xác nhận thứ tự nhóm |
| 14 | File "chế độ mặc định chuẩn" trên R2, nút tải trong Quản trị, nút xuất file trong Quản trị | Định dạng file giống sao lưu |
| 15 | Tự cập nhật app: chỉ bản chính thức + file thông tin bản mới (số phiên bản, ghi chú, SHA-256). Cài đặt có dòng "Có bản mới · Cập nhật": tải APK, kiểm tra mã, mở màn cài đặt của Android | APK đặt trên R2 (anh chọn 16/12); quyền REQUEST_INSTALL_PACKAGES, lần đầu cho phép "Cài ứng dụng không rõ nguồn gốc"; cùng khóa ký; workflow "Dựng APK" bản chính thức tự đưa APK và file thông tin lên R2 (cần anh tạo token R2 và thêm làm secret của kho mã); mockup |
| 16 | Sao lưu riêng từng máy đẩy lên R2 (anh yêu cầu 16/12/2026), mỗi máy một chỗ riêng, lấy lại được khi đổi máy hoặc cài lại | Không nhét khóa ghi R2 vào APK: dùng một Worker nhỏ trên Cloudflare nhận file, mỗi máy một mã riêng; cách làm trình bày cho anh duyệt trước khi code; mockup |

Bắt đầu 1.3 sau khi v1.2 chạy ổn trên máy anh và anh nói "bắt đầu".
