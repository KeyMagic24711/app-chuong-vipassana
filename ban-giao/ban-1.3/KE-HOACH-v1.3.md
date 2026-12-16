# Kế hoạch bản 1.3 (bản ghép, 16/12/2026)

Nguồn: KE-HOACH-v1.2.md mục "Bản 1.3" trên nhánh ban-1.2 (commit b896641), ghép thêm các ý anh Lucas nói sáng 16/12/2026. File trong kho mã chưa sửa (thread bản 1.2 đang làm trên nhánh đó; hỏi anh trước khi đẩy).

## Thay đổi so với file trong kho mã
- 16/12 11:22: bỏ GitHub cho âm thanh, dùng Cloudflare R2. R2 đã bật trên tài khoản Cloudflare của anh (11:37). 11:50 đã tạo bucket vipassana-bell-data (vùng APAC). 12:40 anh tải xong 47 mp3, Claude đưa audio/list.json lên. 12:47 đã bật đọc công khai qua r2.dev (nhiều máy dùng thì nên gắn tên miền riêng của anh). Cách kết nối: xem KET-NOI-CLOUDFLARE.md.
- 16/12 10:39: âm thanh 47 bài, tên theo bảng Title anh gửi (không lấy từ tiêu đề trong file mp3), nhóm theo Album: Morning Chantings, Dohas, Special Chantings, Group Sittings. Danh sách: data-am-thanh/danh-sach-am-thanh.json.
- 16/12 11:37: anh hỏi đặt file chế độ mặc định chuẩn trên R2: được, thuộc Việc 14.
- 16/12 11:48: anh bảo tải âm thanh lên luôn (không đợi 1.3), và lưu kế hoạch, cách làm lên GitHub để hết hạn mức thì AI khác tiếp được.
- 16/12 11:44: anh nói bản sao lưu riêng của từng máy cũng đẩy lên R2 được (Việc 16). 16/12 12:19 anh bỏ: "Không cần backup đâu nhé". Việc 16 hủy, thư mục backup/ trên R2 đã xóa.
- 16/12 12:42: anh yêu cầu trang hướng dẫn cũng đổi được sang tiếng Anh (hiện không đổi được): thêm Việc 17 (số 16 đã dùng cho việc sao lưu từng máy, anh bỏ).
- 16/12 13:15: anh chọn app tự đẩy chế độ mặc định lên R2 (Việc 14), sao lưu trên máy giữ nguyên. Em đã nói rủi ro khóa ghi; cách giảm rủi ro chốt ở dòng 13:18 bên dưới.
- 16/12 13:18: anh yêu cầu trên R2 giữ 7 bản chế độ mặc định như bản sao lưu, chỉ Quản trị thao tác. 13:20 anh chọn chương trình nhỏ (Worker) để chỉ ghi được vào default-program/, giữ 1 kho.
- Việc 15 (APK tự cập nhật) trong file gốc đặt ở kho GitHub công khai. 16/12 11:45 anh chọn: đặt APK trên R2.

## Các việc
| Việc | Nội dung | Cần có trước |
| --- | --- | --- |
| 12 | Kho âm thanh trên Cloudflare R2 (47 bài, ~2,1 GB), app bấm tải về từng bài, tên theo bảng của anh | Đã xong phần kho: 47 file trên R2, audio/list.json, đọc công khai qua r2.dev. Còn: tên miền riêng (nếu anh muốn), thêm quyền INTERNET, mockup |
| 13 | Nhóm âm thanh: Chuông (4 nhạc có sẵn), Morning Chantings, Dohas, Special Chantings, Group Sittings, Tự thêm; nhóm trống thì ẩn | Mockup màn chọn âm thanh; anh xác nhận thứ tự nhóm |
| 14 | File "chế độ mặc định chuẩn" trên R2 (default-program/default-program.json). Quản trị có 2 nút: "Tải chế độ mặc định chuẩn" (tải về rồi cài vào máy) và "Đẩy chế độ mặc định lên" (hỏi xác nhận trước). Trên R2 giữ tối đa 7 bản chế độ mặc định (tên file có ngày giờ), bản thứ 8 đẩy lên thì tự xóa bản cũ nhất; Quản trị hiện danh sách 7 bản, chọn bản nào để tải về và cài (anh yêu cầu 16/12 13:18). Chỉ trong Quản trị mới thao tác được. Sao lưu trên máy (xuất/nhập, tự sao lưu 0h) giữ nguyên, không liên quan | Định dạng file giống sao lưu. Đẩy lên qua chương trình nhỏ trên Cloudflare (Worker, anh chọn 16/12 13:20): Worker giữ quyền vào bucket, app KHÔNG cầm khóa R2, chỉ cầm mật khẩu gọi Worker. Worker chỉ cho 3 việc: ghi bản mới vào default-program/, liệt kê các bản, xóa bản cũ nhất khi quá 7; mọi đường khác từ chối. Mật khẩu Worker đóng sẵn trong app (anh chốt 16/12 13:21: "chỉ ảnh hưởng ít nên không cần mk riêng"), không phải dán: anh tự đặt mật khẩu, thêm làm secret của Worker và secret của kho mã GitHub (ví dụ DEFAULT_PROGRAM_UPLOAD_KEY), workflow dựng APK đưa vào lúc dựng; KHÔNG ghi mật khẩu vào mã nguồn hay commit. Nút Đẩy lên chỉ trong Quản trị. Ai bóc APK lấy được mật khẩu thì cũng chỉ đẩy được bản chế độ mặc định sai, lấy lại từ 7 bản; đổi mật khẩu thì phải dựng APK mới. Tải về đọc công khai như âm thanh; mockup |
| 15 | Tự cập nhật app: chỉ bản chính thức + file thông tin bản mới (số phiên bản, ghi chú, SHA-256). Cài đặt có dòng "Có bản mới · Cập nhật": tải APK, kiểm tra mã, mở màn cài đặt của Android | APK đặt trên R2 (anh chọn 16/12); quyền REQUEST_INSTALL_PACKAGES, lần đầu cho phép "Cài ứng dụng không rõ nguồn gốc"; cùng khóa ký; workflow "Dựng APK" bản chính thức tự đưa APK và file thông tin lên R2 (cần anh tạo token R2 và thêm làm secret của kho mã); mockup |
| 17 | Trang Hướng dẫn sử dụng và Hướng dẫn quản trị đổi theo ngôn ngữ app: chọn tiếng Anh thì hai trang hiện tiếng Anh (anh yêu cầu 16/12 12:42, bản 1.2 chỉ có tiếng Việt) | Dịch lời 2 trang (ban-giao/huong-dan/) sang tiếng Anh, anh duyệt bản dịch trước; giữ thẻ thu gọn theo hãng máy; tên nút trong bản dịch khớp chữ tiếng Anh của app; có test kiểm tra đổi ngôn ngữ thì trang đổi theo |

Bắt đầu 1.3 sau khi v1.2 chạy ổn trên máy anh và anh nói "bắt đầu".
