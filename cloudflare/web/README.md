# Trang giới thiệu bell.nguyenanhviet.ap.vn

Hai trang: `/` (tiếng Việt, `public/index.html`) và `/en` (tiếng Anh, `public/en.html`), dùng chung `public/a/`. Nhánh `trang-web-bell`.

## Link tải cố định

- `https://bell.nguyenanhviet.ap.vn/tai/vipassana-bell`
- `https://bell.nguyenanhviet.ap.vn/tai/bell-remote`

Worker `vipassana-bell-web` (`src/index.js`) đọc `apk/latest.json` và `apk/remote/latest.json` trong bucket `vipassana-bell-data`, hai file mà bản dựng chính thức tự ghi. Ra bản mới thì link, số bản, dung lượng, ngày trên trang tự đổi. Không phụ thuộc GitHub.

## Sửa trang

1. Sửa cả `index.html` và `en.html`, chạy `node --test` trong thư mục này.
2. Đẩy lên GitHub, rồi chép file đổi vào bucket dưới `web/` (ví dụ `web/index.html`, `web/a/remote.webp`): tải tay trên trang Cloudflare R2, hoặc qua API Cloudflare.
3. Ảnh, phông được trình duyệt giữ 1 ngày. Muốn đổi ngay thì đặt tên file mới.
4. Đổi `src/index.js` thì triển khai lại Worker, giữ binding R2 `BUCKET`, compatibility_date 2025-11-01.

## Lưu ý

- Câu giới thiệu "do Thiền sư S.N. Goenka giảng dạy theo truyền thống của Sayagyi U Ba Khin" theo cách gọi trên dhamma.org.
- **Nội dung hiện tại (Mẫu 5, bỏ Khóa thiền trẻ em) đã được chủ dự án duyệt ngày 25/12/2026, viết cho bản 1.6b, chỉ đưa lên khi 1.6b đã phát hành**, vì 1.6a mới có sẵn Khóa 10 ngày. Trang đang chạy là bản ở commit 95c27eb.
- Các ảnh `*-16b.webp` vẽ từ mẫu giao diện đã duyệt (33.4, 44.1, 19.2). Trước khi đưa lên thì thay bằng ảnh chụp từ app 1.6b, giữ tỉ lệ 560 x 1246.
- Riêng `mau-khoa-5.webp` chủ dự án dặn chỉ để 5 dòng: Khóa 10 ngày, Satipatthana, 1 ngày, 3 ngày, Ngày không có khóa thiền. Khi thay ảnh chụp từ app cũng giữ đúng 5 dòng này.
- Chủ dự án dặn: nói chung app phục vụ khóa thiền và điều khiển thế nào, không đi vào chi tiết, không đưa mốc giờ chuông vào trang.
- Không nhắc các phần giữ kín (xem `ban-giao/KE-HOACH-v1.6.md`).
