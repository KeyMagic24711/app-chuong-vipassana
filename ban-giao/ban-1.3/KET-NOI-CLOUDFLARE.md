# Kết nối Cloudflare R2 cho Vipassana Bell (bàn giao)

Cập nhật 16/12/2026. Viết cho AI hoặc người tiếp quản khi tài khoản hiện tại hết hạn mức.

## Tài khoản và kết nối
- Tài khoản Cloudflare của anh Lucas. Claude truy cập qua connector "Cloudflare" trong Claude (anh kết nối 16/12 11:27). Tài khoản mới muốn làm tiếp: anh vào Cài đặt > Plugins (hoặc Connections) của tài khoản đó, kết nối Cloudflare, đăng nhập cùng tài khoản Cloudflare.
- Connector làm được: xem/tạo bucket R2, tạo Worker, đọc cấu hình (công cụ execute chạy JavaScript gọi Cloudflare API, chạy phía Cloudflare, fetch chỉ tới Cloudflare API).
- Connector KHÔNG có quyền thanh toán (billing:write): bật gói, thêm thẻ là anh tự làm trên trang Cloudflare.
- Không bao giờ hỏi anh khóa bí mật (token R2, mật khẩu) qua chat. Token nào cần thì anh tự tạo và tự dán vào GitHub Secrets.

## R2
- R2 đã bật (anh bật 16/12 11:37, gói tính theo mức dùng; miễn phí 10 GB/tháng, tải về không tính tiền).
- Bucket: vipassana-bell-data, vùng APAC, tạo 16/12 11:50. 16/12 12:47 anh đồng ý, đã bật đọc công khai qua r2.dev: https://pub-3f4b7a95332d47479bf5b7b673909172.r2.dev/<key> (ví dụ .../audio/list.json; dấu cách trong key mã hóa %20). Cloudflare giới hạn tốc độ r2.dev, chỉ hợp để thử; khi phát hành cho nhiều máy nên gắn tên miền riêng (hỏi anh).
- 16/12 12:40: anh đã tự tải đủ 47 mp3 (khớp dung lượng với danh sách, tổng 2.107.250.476 byte). Claude đã đưa audio/list.json lên R2 (bản sao: list.json cùng thư mục này). Mỗi bài có order, title (tên theo bảng anh gửi), key (đường dẫn trên R2), size_bytes, duration.
- Dự kiến cấu trúc trong bucket:
  (16/12 11:53 anh dặn tên thư mục để tiếng Anh; các thư mục dưới đã tạo sẵn)
  (16/12 11:55 anh dặn: file âm thanh giữ nguyên tên như trên máy anh khi tải lên; các file .json đặt tên tiếng Anh)
  - audio/<morning-chantings|dohas|special-chantings|group-sittings>/<tên file>.mp3  (47 bài; anh tự kéo thả qua dashboard)
  - audio/list.json                  (danh sách: tên, nhóm, dung lượng, thời lượng, khóa trên R2)
  - default-program/...              (Việc 14)
  - apk/ + apk/latest.json           (Việc 15, chỉ bản chính thức)

## Âm thanh
- Nguồn: OneDrive của anh, "UCENLIST_Visa thầy cô/Audio - Vipassana" (4 thư mục Dohas, Group_Sittings, Morning_Chantings, Special_Chantings; 47 file, 2.107.250.476 byte). Máy tính anh có sẵn bản đồng bộ tại C:\Users\nguye\OneDrive\UCENLIST_Visa thầy cô\Audio - Vipassana.
- Danh sách nháp: danh-sach-am-thanh.json (tên theo bảng Title anh gửi 16/12, nhóm theo Album). 7 file trên OneDrive còn tên cũ (Group Sittings 02–06, Dohas 09); app hiện tên theo danh sách nên tên file trên R2 không bắt buộc đổi.
- Connector Microsoft 365 của Claude không trả file .mp3, và mạng của phiên Claude chặn các host tải OneDrive, nên Claude không tự kéo mp3 về được. Cách tải lên đơn giản nhất: anh mở bucket trên trang Cloudflare, tạo 4 thư mục, kéo thả file từ máy.
- Có thể trùng (cùng dung lượng đến từng byte, chưa so mã băm): Dohas 01 và 09; Morning 09 và Special 13 (Mangala Sutta). Anh đặt tên riêng cho từng bài nên giữ cả hai.

## Việc còn lại
- Tải 47 file lên bucket (anh kéo thả, hoặc cách khác anh duyệt).
- Đọc công khai đã bật (r2.dev), list.json đã lên audio/.
- Phần app (Việc 12–15 và 17; Việc 16 sao lưu từng máy anh bỏ 16/12 12:19) theo KE-HOACH-v1.3.md, bắt đầu khi anh nói "bắt đầu" bản 1.3.
