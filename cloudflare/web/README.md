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
- Ảnh `hom-nay.webp`, `remote.webp`, `khoa.webp` là giao diện 1.6a. Ra 1.6b thì thay (bỏ Màn trực, Muộn 5 phút, Muộn 10 phút). Trang tiếng Anh đang dùng chung ảnh giao diện tiếng Việt.
- Không nhắc các phần giữ kín (xem `ban-giao/KE-HOACH-v1.6.md`).
