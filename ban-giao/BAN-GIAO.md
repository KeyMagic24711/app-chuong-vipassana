# Bàn giao dự án Vipassana Bell

Cập nhật: 13/12/2026, 14:50 (giờ Việt Nam). Người đặt yêu cầu: anh Lucas.

File này để một phiên Claude khác (tài khoản khác) đọc rồi làm tiếp dự án mà không cần lịch sử trò chuyện cũ.

## Cách bắt đầu ở tài khoản mới

1. Kết nối GitHub có quyền vào kho riêng tư `KeyMagic24711/app-chuong-vipassana`.
2. Gửi Claude câu: "Đọc file ban-giao/BAN-GIAO.md ở nhánh ban-giao của kho KeyMagic24711/app-chuong-vipassana rồi làm tiếp dự án."
3. Claude đọc hết file này, xem mockup (`ban-giao/mockup/index.html`) và danh sách sửa mã (`ban-giao/tai-lieu/danh-sach-sua-ma.md`), rồi báo anh đang làm tới đâu trước khi sửa gì.

## Trong thư mục ban-giao có gì

| Đường dẫn | Nội dung |
|---|---|
| `BAN-GIAO.md` | File này: tình trạng, việc dở, quy tắc anh đã chốt, cách dựng APK |
| `mockup/index.html` | Bộ mockup hoàn chỉnh anh đã duyệt lúc 14:46 ngày 13/12/2026: 60 màn (màn 1 đến 47 và 13 màn phụ 9a, 11a, 12a, 15a, 19a, 20a, 20b, 21a, 31a, 46a, 47a, 47b, 47c), có nút đổi Sáng/Tối. Mở bằng trình duyệt. Đây là chuẩn giao diện |
| `mockup/gen.py`, `mockup/style.css` | Mã sinh ra `index.html`. Sửa mockup thì sửa ở đây rồi chạy lại `python3 gen.py` |
| `tai-lieu/danh-sach-sua-ma.md` | Danh sách việc cần sửa mã theo mockup đã duyệt, 12 nhóm. Đây là việc đang làm |
| `tai-lieu/de-xuat-ban-dau.md` | Doc đề xuất ban đầu (12/12/2026). Nhiều chỗ đã cũ; chỗ nào khác với mockup, danh sách sửa mã hoặc file này thì theo ba thứ kia |
| `chuong-trinh-co-san/khoa-10-ngay.json` | Dữ liệu chương trình có sẵn "Khoá 10 ngày" (đã nạp sẵn trong app, file `data/Seed.kt`) |

Mã app nằm ở thư mục gốc của kho (nhánh `main`), không nằm trong `ban-giao`.

## Tình trạng hiện tại

- Bản đã phát hành mới nhất: **VipassanaBell-0.1.10** (commit `68757ef` trên `main`, release `v0.1.10`), ký bằng khóa cố định. Anh đã cài thử.
- Mockup hoàn chỉnh: anh đã duyệt (14:46 ngày 13/12/2026), kể cả các ý mới về Ngày -1, ngày bắt đầu khóa và Bắt đầu khóa thiền ngay.
- **Việc đang làm:** sửa mã theo `tai-lieu/danh-sach-sua-ma.md`, bắt đầu từ phần dữ liệu (ngày bắt đầu khóa, loại Thiền chung). Phần mã đang sửa ở tài khoản cũ CHƯA được đẩy lên GitHub (lúc viết file này anh chưa cho phép đẩy nhánh `sua-theo-mockup`). Nếu nhánh `sua-theo-mockup` chưa có trên kho thì coi như làm lại từ `main`.
- Thứ tự còn lại: sửa mã theo 12 nhóm, tách chữ ra hai ngôn ngữ (Việt và Anh), báo anh trước khi đẩy mã lên GitHub, dựng APK, kiểm tra, gửi anh.

## Quy tắc làm việc anh đã chốt

- Trả lời anh bằng tiếng Việt, ngắn gọn.
- Đổi giao diện hoặc tính năng: cho anh xem trước (câu chữ, mockup) và chờ anh duyệt hết rồi mới code. Tính năng phát sinh chưa có màn thì vẽ thêm vào mockup cho anh xem trước.
- Giao diện app phải đúng như mockup đã duyệt.
- Đẩy mã lên GitHub phải hỏi anh trước. Nhánh `main` mỗi lần đẩy sẽ dựng APK và tạo bản phát hành.
- Claude không tự tạo khóa ký. Khóa ký do anh giữ.
- Mỗi bản phát hành: sao mã nguồn (zip) vào OneDrive "0. Tâm Đức/5. IT & SAO LƯU/Phần mềm/APK app chuông", lưu cả file APK vào đó nếu tải lên được.

## Quy tắc về câu chữ và giao diện

- Tên app: **Vipassana Bell**. Mã gói giữ `vn.chuongthien.app` để cài đè được, không đổi.
- Chữ trong app trung tính, không xưng anh/chị/bạn với người dùng.
- Câu cảnh báo dễ hiểu, lời thường: nói rõ cái gì bị tắt, hậu quả là gì, bấm đâu để sửa. Không dùng thuật ngữ kiểu "báo thức chính xác".
- Không có câu nào trong app ghi "xem màn ..." (app không có số màn).
- Tên gọi đúng: "Chương trình chuông" (không dùng "Lịch mẫu"); "Lịch khóa thiền" (thay "Lịch khai giảng"), nút "Thêm lịch mới"; "Khắc phục sự cố" (thay "Kiểm tra độ tin cậy"); "Thiết lập ban đầu" (màn cấp quyền lần đầu); chương trình mặc định tên "Ngày thường"; giữ nguyên chữ "Đổi ngày đang ở".
- Phong cách theo app Vipassana Meditation chính thức: nền trắng, tiêu đề navy, điểm nhấn vàng; có chế độ tối. Bánh xe Pháp, không dùng hoa sen. Font Roboto.
- App có hai ngôn ngữ Tiếng Việt và English; chọn ngôn ngữ và Sáng/Tối ngay ở cuối menu ☰ (và trong Cài đặt).

## Những điều về tính năng anh đã chốt (tóm tắt)

Chi tiết từng màn xem mockup và danh sách sửa mã. Các điểm chính:

- Máy dùng: Xiaomi, Oppo, Samsung; Android 8 trở lên.
- Quyền hẹn giờ: Android 13+ khai `USE_EXACT_ALARM`, Android 12 khai `SCHEDULE_EXACT_ALARM`. Có quyền hiện chuông đè lên ứng dụng khác và hướng dẫn mục cửa sổ bật lên của Xiaomi.
- Nút Dừng chuông bấm một lần là dừng.
- 4 nhạc có sẵn: 1, 3, 6, 9 tiếng chuông (12, 32, 61, 90 giây), nằm ở `res/raw/bell_1/3/6/9`. Không cho đổi tên, không cho xóa. App không giới hạn thời lượng phát.
- Chương trình mặc định "Ngày thường": 7 chuông 5:00, 5:20 (9 tiếng); 7:00, 11:30, 13:20, 17:30, 18:50 (3 tiếng). Chế độ mặc định không bắt buộc; không có khóa chạy và không có mặc định thì không có chuông nào kêu.
- "Khoá 10 ngày" có sẵn (sửa, xóa được). Ngày 4 đổi 14:15 thành 13:40, 14:20 thành 13:50, bỏ 15:55. Ngày 11: 4:00, 4:20, 6:30 ăn sáng rồi kết thúc.
- Ngày cuối khóa: Chế độ mặc định chạy từ sáng hôm sau (không kêu lại cùng ngày). Dừng khóa giữa chừng thì về mặc định từ chuông kế tiếp.
- Ngày bắt đầu khóa là Ngày 0. Ngày đứng trước đánh số âm (Ngày -1...) có chuông riêng. Mặc định ngày bắt đầu là ngày đầu tiên trong danh sách; chèn ngày lên đầu thì ngày mới thành ngày bắt đầu, trừ khi đã chọn tay (giữ lâu một ngày, "Đặt làm ngày bắt đầu khóa").
- Xếp lịch được cả hôm nay hoặc ngày đã qua; app hỏi lại "Bắt đầu từ ..., hôm nay là Ngày ... của ...". Chuông đã qua không kêu bù.
- Bắt đầu khóa thiền ngay khi đang ở Chế độ mặc định; trùng lịch đã xếp thì báo đỏ, khóa nút, có nút sửa lịch kia.
- Loại chương trình "Thiền chung": một ngày lặp lại; thêm, sửa, xóa không bị khóa; khi chuông kêu có thanh tua kéo được.
- Màn Chuông đang kêu chỉ còn số đếm ngược.
- Mật khẩu quản trị: Cài đặt có "Đổi mật khẩu quản trị" (cần mật khẩu hiện tại). Chạm 7 lần dòng Phiên bản vào thẳng Quản trị, không hiện câu đếm lần, xem và đổi được mật khẩu (anh chấp nhận ai biết mẹo cũng xem được). Trong Quản trị: công tắc "Hỏi mật khẩu quản trị" (tắt thì gõ chữ XAC NHAN thay mật khẩu) và "Sửa nhanh khi khóa đang chạy" (mặc định tắt).
- Sao lưu: xuất, nhập file; tự sao lưu 0h giữ 7 bản. Lịch sử chuông chỉ mở từ Cài đặt.
- Không làm khóa màn hình; dùng Ghim màn hình của Android.
- Về nhanh Hôm nay: biểu tượng nhà góc trên mọi màn và nút quay lại từ màn mở từ menu. Đang sửa chưa lưu mà bấm nhà thì hỏi Lưu hoặc Hủy, chọn nào cũng về Hôm nay.
- Lỗi cần sửa ở 0.1.10: đã mở Tạm tắt chuông một lần thì mỗi lần về Hôm nay bảng Tạm tắt lại tự hiện (bộ đếm `pauseAsk` trong `MainActivity` không về 0).

## Dựng APK

- Kotlin, Jetpack Compose, Room; minSdk 26, targetSdk 35. Mã ở `app/src/main/java/vn/chuongthien/app/` (`alarm/`, `data/`, `ui/`).
- Dựng bằng GitHub Actions (`.github/workflows/build.yml`): đẩy lên `main` là dựng và tạo bản phát hành; chạy tay (workflow_dispatch) có tùy chọn dựng thử không phát hành. Máy của Claude không dựng APK được (không tải được bộ công cụ Android), nên muốn biết mã có biên dịch được thì phải để GitHub dựng.
- Khóa ký cố định lấy từ 4 secret của kho: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` (anh đã thêm). File khóa anh giữ ở OneDrive "APK app chuông/khoa-ky". Mọi bản phải ký cùng khóa này để cài đè giữ dữ liệu.
- Secret `ADMIN_DEFAULT_PASSWORD` (mật khẩu quản trị mặc định) chưa có lúc viết file này; thiếu thì app hỏi đặt mật khẩu lần đầu.
- Tên file APK: `VipassanaBell-0.1.<số lần chạy>.apk`.

## Các nhánh trên kho

- `main`: mã app, bản 0.1.10.
- `ban-giao`: nhánh này, chỉ thêm thư mục `ban-giao`, không đổi mã app.
- `chup-man-hinh`: công cụ chụp màn hình app trên máy ảo. `anh-so-sanh`, `anh-bo-sung`: ảnh app 0.1.10 đã chụp.
- `sua-theo-mockup`: nhánh dự kiến cho phần sửa mã theo mockup (có thể chưa tồn tại).

## Những thứ chỉ có ở tài khoản cũ

Các trang trên claude.ai (doc đề xuất, mockup, danh sách sửa mã, trang ảnh app, trang so sánh giao diện), cuộc trò chuyện và bộ nhớ dự án chỉ mở được bằng tài khoản cũ. Nội dung cần thiết đã chép vào thư mục này.
