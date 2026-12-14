# Đối chiếu mã 0.1.10 với mockup 64 màn (14/12/2026)

Mã gốc: nhánh main, commit 68757ef (bản 0.1.10). Bản sửa dở chưa đẩy: nhánh cục bộ sua-theo-mockup (2 commit be56d85, 10312ad: dữ liệu, song ngữ, mật khẩu xem lại được, màu, biểu tượng). Chỉ đọc mã, chưa sửa.

## A. Logic phải sửa theo 17 thay đổi đã ghi

1. **Hôm nay theo chương trình, không theo ngày lịch (thay đổi 15–17).** TodayScreen.kt giữ `offset` là số ngày lịch tính từ hôm nay; mũi tên ‹ › nhảy sang ngày lịch trước/sau, tiêu đề ghi thứ và ngày tháng. Sửa: `offset` thành số ngày trong chương trình đang chạy (xem trước, xem sau), có nút Về hôm nay; chương trình 1 ngày thì ẩn mũi tên. Chuông vẫn kêu theo ngày hôm nay.
2. **Chương trình thường nhiều ngày chạy vòng (thay đổi 5–6).** Plan.of luôn lấy Ngày 0 của Chế độ mặc định (`Day(defaultProgram, 0, date)`). Màn Tạo chương trình ép "không phải Khóa thiền = 1 ngày"; Tùy chọn chương trình báo "Chương trình nhiều ngày phải là khóa thiền". Sửa: thêm mốc bắt đầu cho Chế độ mặc định (Prefs, ví dụ `defaultStartDay`), ngày chạy = (hôm nay − mốc) chia lấy dư cho số ngày; bỏ các chỗ ép 1 ngày. Scheduler, nhắc sạc pin, chuông kế tiếp đều gọi Plan.of(ngày) nên tự đúng theo.
3. **Một cảnh báo chung ở Hôm nay (thay đổi 1).** Checks.banners trả tối đa 5 cảnh báo riêng (quyền hẹn giờ, pin, thông báo, màn hình khóa, giờ tự động); Hôm nay hiện từng thẻ, thêm dòng loa đỏ khi mất kết nối và nút "Xem màn Kiểm tra độ tin cậy". Sửa: còn đúng 1 thẻ "Điện thoại đang hạn chế app. Chuông có thể kêu trễ hoặc không kêu." + nút Sửa ngay mở Khắc phục sự cố; bỏ dòng loa và báo chuông lỡ ở Hôm nay. Danh sách chi tiết chuyển vào Khắc phục sự cố (Cài đặt ghi "2 việc").
4. **Nút Bắt đầu khóa thiền ở Hôm nay (thay đổi 2).** Bản dở đã có Courses.startNow; cần nút ở Hôm nay khi chạy Chế độ mặc định và khi không có chương trình.
5. **Menu (thay đổi 3).** MainActivity lấy cả enum Screen làm menu (có Nhạc chuông, Kiểm tra độ tin cậy, Lịch sử). Sửa: menu còn Hôm nay, Lịch khóa thiền, Chương trình chuông, Tạm tắt chuông, Cài đặt (biểu tượng bánh răng), Ngôn ngữ, Giao diện; không có thẻ khóa đang chạy ở trên.
6. **Giữ lâu một chương trình (thay đổi 4):** mở menu tại chỗ, bỏ bảng tùy chọn.
7. **Cài đặt kiểu danh sách (thay đổi 7, 13, 14).** Viết lại SettingsScreen thành các nhóm dòng có biểu tượng; trang con Loa và tai nghe, Sao lưu và khôi phục; Phiên bản là chữ nhỏ cuối màn, chạm 7 lần vào Quản trị. Âm lượng chuông đứng đầu, giữ thanh gạt Slider như mã cũ (10–100%).
8. **Tự sao lưu chỉ khi dữ liệu đổi (thay đổi 10).** Backup.auto ghi một bản mỗi ngày rồi xóa từ bản thứ 8. Sửa: tính mã băm nội dung xuất (bỏ trường giờ xuất), trùng bản trước thì không ghi; vẫn giữ 7 bản.
9. **Mật khẩu quản trị (thay đổi 9, 11, 12).** Bản dở đã có Prefs.askPassword, quickEdit, mật khẩu xem lại được. Còn: Cài đặt ẩn dòng Đổi mật khẩu quản trị khi askPassword tắt; Quản trị: quickEdit bật thì dòng Hỏi mật khẩu xám và bỏ qua hỏi mật khẩu; hai ô mật khẩu đặt liền nhau.
10. **Lỗi bảng Tạm tắt tự hiện lại** (anh báo 13/12): MainActivity giữ `pauseAsk` > 0, Hôm nay dựng lại là mở bảng. Sửa bằng sự kiện một lần.

## B. Chỗ cần sửa mà ghi chú chưa có

1. **"Sửa riêng ngày này" đang gắn với ngày lịch.** Thêm/sửa chuông ở Hôm nay khi chạy Chế độ mặc định tạo bản chép riêng cho đúng ngày lịch đó (Program.forDay, Courses.overrideFor, BellOps). Hôm nay không còn ngày lịch thì phần này không còn chỗ đứng. Đề xuất: sửa thẳng vào ngày đang xem của chương trình (như sửa trong Chương trình chuông), bỏ bản chép theo ngày, dữ liệu cũ dọn khi cập nhật. **Cần anh chọn.**
2. **Chế độ mặc định nhiều ngày tính Ngày 1 từ lúc nào.** Đề xuất: Ngày 1 là ngày chọn làm Chế độ mặc định; sau một khóa thiền quay về thì bắt đầu lại Ngày 1. Cách khác: chạy tiếp như chưa có khóa. **Cần anh chọn.**
3. **Đổi ngày đang ở cho Chế độ mặc định nhiều ngày.** Hiện chỉ khóa thiền có; chương trình chạy vòng cũng cần (dời mốc bắt đầu).
4. **Thêm, xóa, chèn ngày khi chương trình đang chạy vòng** làm lệch "hôm nay là Ngày mấy". Cần giữ ngày hôm nay đứng yên (dời mốc), giống khóa thiền đang chạy.
5. **Bản dở chưa tính các ý mới:** Plan và Prefs ở nhánh sua-theo-mockup vẫn coi Chế độ mặc định là 1 ngày; startIndex chỉ dùng cho khóa thiền.
6. **File sao lưu** phải mang thêm mốc bắt đầu Chế độ mặc định; tự sao lưu chỉ khi đổi thì mốc này cũng tính là dữ liệu.
7. **Khắc phục sự cố** vẫn dùng Checks.banners để đếm việc ("2 việc") và liệt kê chi tiết; báo mất kết nối loa chuyển vào Loa và tai nghe, không hiện ở Hôm nay.
8. **Chữ trỏ tới màn** như "Xem màn Kiểm tra độ tin cậy" còn trong mã, phải bỏ hết.
