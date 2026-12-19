# Bàn giao: chuẩn bị Firebase và Cloudflare cho bản 1.4 (Bell Remote)

Cập nhật 19/12/2026, 21:03 (giờ Việt Nam). Viết tiếp theo `CHUAN-BI-FIREBASE-CLOUDFLARE.md` (Bước 2 của `ban-giao/KE-HOACH-v1.4.md`).

**Gửi AI làm tiếp:** đừng tin hẳn file này. Trước khi viết mã, kiểm lại TỪNG mục ở phần "Việc AI tiếp theo phải kiểm lại" bên dưới. Chỉ kiểm TÊN secret, không bao giờ đọc hay yêu cầu chủ dự án gửi giá trị khóa, mã chủ, mã băm hay nội dung file `.json`.

## 1. Tình trạng từng bước

| Bước | Việc | Tình trạng | Ai xác nhận |
|---|---|---|---|
| 1 | Tạo dự án Firebase `Vipassana Bell`, tắt Analytics | Xong | Chủ dự án báo |
| 2 | Thêm 2 app Android `vn.chuongthien.app`, `vn.vipassanabell.remote` | Xong | Chủ dự án báo |
| 3 | Secret GitHub `GOOGLE_SERVICES_JSON` | Xong | AI thấy tên trong ảnh chụp của chủ dự án 19/12/2026 21:33; nội dung có đủ 2 mã gói chưa kiểm được |
| 4 | Bật FCM API (V1), tạo khóa tài khoản dịch vụ | Xong | Chủ dự án báo; file khóa có trên máy |
| 5 | Secret Cloudflare `FCM_SERVICE_ACCOUNT` | Xong | AI thấy trên trang Settings của Worker, loại Secret |
| 6 | Secret Cloudflare `MASTER_KEY_SHA256` | Xong (đã dán lại lần 2) | AI thấy loại Secret; chủ dự án xác nhận 19/12/2026 21:04 là đã dán đúng mã băm |
| 7 | D1 `vipassana-bell-remote` | Xong, AI tạo qua API | AI |

## 2. Chi tiết đã có

### Cloudflare
- Tài khoản Cloudflare của chủ dự án (AI xem qua connector Cloudflare).
- Worker `vipassana-bell-api` (tên miền `api.nguyenanhviet.ap.vn`), môi trường Production, hiện có:
  - Secret: `FCM_SERVICE_ACCOUNT`, `MASTER_KEY_SHA256`
  - Variable (loại thường, ai vào dashboard cũng thấy giá trị): `APK_KEY_SHA256`, `PROGRAM_KEY_SHA256`
  - R2 binding: `BUCKET` → `vipassana-bell-data`
- D1 mới tạo 19/12/2026 14:02 UTC:
  - Tên `vipassana-bell-remote`
  - UUID `ff728a69-e838-4888-a848-fc1d8b6378da`
  - Vùng APAC, read replication tắt
  - Trống, 0 bảng, **chưa gắn vào Worker**

### File khóa Firebase trên máy chủ dự án
- Trong thư mục riêng của chủ dự án trên máy (OneDrive), không nằm trong kho mã.
- Đây là khóa bí mật. Không mở đọc, không copy vào kho mã.
- Hướng dẫn gốc bảo cất file trong thư mục khóa ký (`APK app chuông/khoa-ky`), nhưng hiện file đang nằm ở thư mục trên. Nhắc chủ dự án có muốn chuyển chỗ không.
- Chưa rõ file `google-services.json` đang cất ở đâu.

### Mã chủ
- Chủ dự án tự đặt và tự giữ. AI không biết mã này.
- Cách băm: bỏ khoảng trắng hai đầu → UTF-8 → SHA-256 → hex chữ thường (giống cách Worker băm 2 khóa cũ).

## 3. Sự cố đã gặp (để khỏi lặp lại)

1. **Lần 1 secret `MASTER_KEY_SHA256` bị lưu sai giá trị.** Chủ dự án bấm deploy khi chưa chạy PowerShell để lấy mã băm. Đã sửa bằng cách Rotate rồi dán lại mã băm đúng. Nếu Worker sau này báo sai mã chủ, nghi chỗ này trước: nhờ chủ dự án băm lại và Rotate.
2. **Lệnh PowerShell bị mất dấu ngoặc kép** khi mở bằng `Start-Process powershell -ArgumentList ... -Command`, nên `ToString("x2")` thành `ToString(x2)` và báo lỗi. Cách chạy được: viết script với dấu nháy đơn, chuyển sang Base64 UTF-16LE, chạy bằng `-EncodedCommand`.

## 4. Việc AI tiếp theo phải kiểm lại

Làm hết danh sách này trước khi bắt tay vào Bước 3 (viết mã):

- [x] (AI kiểm 19/12/2026 21:30: đủ 5 binding đúng loại) **Cloudflare, Worker `vipassana-bell-api`:** liệt kê binding, chỉ xem tên và loại. Phải có `FCM_SERVICE_ACCOUNT` và `MASTER_KEY_SHA256` loại `secret_text`, `APK_KEY_SHA256` và `PROGRAM_KEY_SHA256`, `BUCKET` (r2_bucket). Lấy qua API settings của script, không đọc giá trị.
- [x] (AI kiểm 19/12/2026 21:30: còn, đúng UUID, 0 bảng) **D1:** `vipassana-bell-remote` còn đó, đúng UUID ở trên, vẫn 0 bảng.
- [x] (AI kiểm 19/12/2026 21:33 qua ảnh chụp của chủ dự án: có `GOOGLE_SERVICES_JSON` và 6 secret cũ; KHÔNG có `ADMIN_DEFAULT_PASSWORD` từ trước tới nay, app hỏi đặt mật khẩu lần đầu; không cần cho 1.4) **GitHub:** nhờ chủ dự án chụp màn hình Settings → Secrets and variables → Actions, hoặc tự kiểm nếu có quyền. Phải có `GOOGLE_SERVICES_JSON` cùng 7 secret cũ: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`, `ADMIN_DEFAULT_PASSWORD`, `DEFAULT_PROGRAM_UPLOAD_KEY`, `APK_UPLOAD_KEY`.
- [x] (chủ dự án xác nhận 19/12/2026 21:34: có đủ cả hai) **Nội dung `GOOGLE_SERVICES_JSON` có đủ cả 2 mã gói** `vn.chuongthien.app` và `vn.vipassanabell.remote`. AI không đọc được secret, nên phải hỏi chủ dự án: lúc dán, file đã Ctrl+F thấy cả hai chưa? Thiếu thì build Bell Remote sẽ lỗi.
- [ ] **Firebase:** dòng "Firebase Cloud Messaging API (V1)" là Enabled. Hỏi chủ dự án hoặc xem trên console.
- [ ] **`MASTER_KEY_SHA256` đúng là mã băm của mã chủ.** Khi Worker có endpoint kiểm mã chủ, nhờ chủ dự án gõ thử một lần. Nếu sai thì làm lại mục 6 của hướng dẫn gốc (Rotate secret).
- [ ] Hỏi chủ dự án có muốn đổi `APK_KEY_SHA256`, `PROGRAM_KEY_SHA256` từ Variable sang Secret không. Nếu đổi, phải giữ nguyên giá trị, không được làm mất.

## 5. Ghi chú cho Bước 3 trở đi

- Bước 3 (tạo bảng D1, gắn D1 vào Worker, viết mã Worker và app) **chỉ làm khi chủ dự án đồng ý triển khai.** Chưa ai đồng ý việc này.
- Triển khai Worker bằng API: dùng `keep_bindings` có `secret_text` (và các loại khác đang dùng) để không xóa mất secret. Sau khi deploy, kiểm lại danh sách binding như mục 4.
- Mã gói Bell Remote: `vn.vipassanabell.remote`. App chuông giữ `vn.chuongthien.app` để cài đè.
- `FCM_SERVICE_ACCOUNT` là toàn bộ JSON tài khoản dịch vụ (`project_id`, `client_email`, `private_key`). Worker tự ký JWT để lấy token OAuth, rồi gọi FCM HTTP v1.
- Bell Remote gửi nguyên chuỗi mã chủ người dùng gõ, không đổi hoa thường. Worker trim, băm, rồi so với `MASTER_KEY_SHA256`.
- Workflow ghi `GOOGLE_SERVICES_JSON` ra `app/google-services.json` (và phần `remote`) lúc build; file này nằm trong `.gitignore`.
- Chủ dự án là người không chuyên kỹ thuật. Hướng dẫn từng bước bằng tiếng Việt, bấm gì ở đâu. Trước khi thay đổi gì trên máy hay trên app đang chạy thì hỏi trước.
