# Chuẩn bị Firebase và Cloudflare cho bản 1.4 (Bell Remote)

Soạn 19/12/2026 theo `ban-giao/KE-HOACH-v1.4.md` (Bước 2). Chưa viết mã. Chủ dự án tự làm các bước cần tài khoản của mình.

**Quy tắc khóa:** không gửi khóa, mã chủ hay nội dung file khóa qua chat, email, Zalo; không bỏ vào kho mã. AI chỉ kiểm tra TÊN secret, không bao giờ đọc giá trị.

## 0. Đã có và còn thiếu (kiểm ngày 19/12/2026)

Đã có:
- Cloudflare: Worker `vipassana-bell-api` chạy ở `api.nguyenanhviet.ap.vn`, gắn kho R2 `vipassana-bell-data`, 2 biến mã băm `PROGRAM_KEY_SHA256`, `APK_KEY_SHA256`.
- GitHub (ảnh chụp 19/12/2026): có 6 secret `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`, `DEFAULT_PROGRAM_UPLOAD_KEY`, `APK_UPLOAD_KEY`. `ADMIN_DEFAULT_PASSWORD` chưa từng thêm (không cần cho 1.4).

Còn thiếu:
1. Dự án Firebase có 2 app Android: `vn.chuongthien.app` (Vipassana Bell) và `vn.vipassanabell.remote` (Bell Remote, chủ dự án chốt 19/12/2026; Firebase không cho đổi mã gói sau khi thêm app).
2. File `google-services.json` đưa vào GitHub secret `GOOGLE_SERVICES_JSON`.
3. Khóa tài khoản dịch vụ để Worker gửi tin, đưa vào secret Cloudflare `FCM_SERVICE_ACCOUNT`.
4. Mã chủ do chủ dự án tự đặt; mã băm đưa vào secret Cloudflare `MASTER_KEY_SHA256`.
5. Cơ sở dữ liệu D1 `vipassana-bell-remote` (AI tạo hộ được khi được đồng ý).

Không cần: vân tay SHA-1/SHA-256 của khóa ký (FCM không đòi), dịch vụ Huawei, gói trả phí.

## 1. Tạo dự án Firebase

1. Vào https://console.firebase.google.com, đăng nhập tài khoản Google sẽ làm chủ lâu dài.
2. Bấm **Create a project** (hoặc Add project). Tên: `Vipassana Bell`. Bấm Continue.
3. Ở màn Google Analytics: **tắt** "Enable Google Analytics for this project" (đã chốt không dùng thống kê). Bấm **Create project**, chờ xong bấm Continue.

## 2. Thêm 2 app Android

1. Ở trang tổng quan dự án, bấm biểu tượng **Android** (Add app).
2. Android package name: `vn.chuongthien.app`. App nickname: `Vipassana Bell`. Ô SHA-1 để trống. Bấm **Register app**.
3. Các bước sau (tải file, thêm SDK): bấm Next cho qua, cuối cùng **Continue to console**. Chưa cần tải file ở đây.
4. Bấm **Add app** → Android lần nữa. Package name: `vn.vipassanabell.remote`. Nickname: `Bell Remote`. Register, rồi Next cho qua như trên.

## 3. Tải file cấu hình và đưa vào GitHub

1. Bấm bánh răng cạnh "Project Overview" → **Project settings** → thẻ **General**.
2. Kéo xuống "Your apps", chọn một app, bấm nút **google-services.json** để tải. Tải sau khi đã thêm đủ 2 app thì file chứa cả hai.
3. Mở file bằng Notepad, kiểm thấy cả `vn.chuongthien.app` và `vn.vipassanabell.remote`.
   Lúc thêm từng app, Firebase cho tải một file riêng; file tải trước khi có đủ 2 app chỉ chứa 1 app. Chỉ cần MỘT file chứa đủ cả 2 mã gói (bấm Ctrl+F tìm cả hai). Không có file nào đủ cả hai thì tải lại ở bước 2 bên trên. Chỉ tạo một secret, không cần 2 secret riêng.
4. Vào https://github.com/KeyMagic24711/app-chuong-vipassana → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**.
5. Name: `GOOGLE_SERVICES_JSON`. Secret: trong Notepad bấm Ctrl+A, Ctrl+C rồi dán vào. Bấm **Add secret**.
6. Cất file vào thư mục khóa ký trên OneDrive (`APK app chuông/khoa-ky`), không để trong thư mục mã nguồn.

## 4. Bật gửi tin và tạo khóa tài khoản dịch vụ

1. Trong Project settings, thẻ **Cloud Messaging**: dòng "Firebase Cloud Messaging API (V1)" phải là **Enabled**. Nếu là Disabled: bấm dấu ⋮ cạnh dòng đó → Manage API in Google Cloud Console → **Enable**.
2. Thẻ **Service accounts** → mục Firebase Admin SDK → **Generate new private key** → **Generate key**. Máy tải về một file `.json`.
3. File này là khóa bí mật: ai có nó thì gửi tin tới mọi máy được. Cất cùng chỗ với khóa ký, không gửi cho ai, kể cả AI.

## 5. Đưa khóa gửi tin vào Cloudflare

1. Vào https://dash.cloudflare.com → **Workers & Pages** (có khi nằm trong mục Compute) → bấm `vipassana-bell-api`.
2. Thẻ **Settings** → **Variables and Secrets** → **Add**.
3. Type: **Secret**. Variable name: `FCM_SERVICE_ACCOUNT`. Value: mở file khóa `.json` ở bước 4 bằng Notepad, Ctrl+A, Ctrl+C, dán vào.
4. Bấm **Deploy** (hoặc Save). Cloudflare tạo bản triển khai mới với đúng mã cũ, app đang chạy không đổi gì.

## 6. Đặt mã chủ

1. Tự nghĩ mã từ 10 ký tự, dễ nhớ. Nên dùng chữ thường không dấu, số và dấu gạch ngang, không dấu cách (ví dụ kiểu `ba-tu-de-nho-2027`, đừng dùng ví dụ này). Phân biệt chữ hoa, chữ thường. Ghi ra nơi riêng.
2. Tính mã băm trên máy Windows: mở **PowerShell**, dán dòng dưới, Enter, gõ mã chủ khi được hỏi, Enter:

```
$m = (Read-Host "Nhap ma chu").Trim(); $b = [Text.Encoding]::UTF8.GetBytes($m); -join ([Security.Cryptography.SHA256]::Create().ComputeHash($b) | % { $_.ToString("x2") })
```

3. Kết quả là một dãy 64 ký tự chỉ gồm 0–9 và a–f. Đó là mã băm. Cách tính giống cách Worker đang băm 2 khóa hiện có (bỏ khoảng trắng hai đầu, UTF-8, SHA-256, chữ thường).
4. Về chỗ ở bước 5: **Add** → Type **Secret** → Variable name `MASTER_KEY_SHA256` → Value: dán dãy 64 ký tự → **Deploy**.
5. Đóng cửa sổ PowerShell. Mã băm không phải mã chủ, nhưng vẫn không commit vào kho công khai.
6. Lộ mã chủ: làm lại mục 6 với mã mới, rồi kích hoạt lại máy chủ; máy cũ mất quyền.

## 7. Cơ sở dữ liệu D1

AI tạo hộ được khi chủ dự án đồng ý. Tự làm thì:
1. Cloudflare → **Storage & Databases** → **D1 SQL Database** → **Create**.
2. Name: `vipassana-bell-remote`. Location: **Asia-Pacific**. Bấm **Create**.
3. Để trống. Bảng và việc gắn vào Worker làm ở Bước 3 (khi được đồng ý triển khai).

## 8. Kiểm tra sau khi làm

- GitHub → Settings → Secrets and variables → Actions: thấy `GOOGLE_SERVICES_JSON` cùng 6 secret cũ. Báo AI danh sách TÊN.
- Cloudflare → `vipassana-bell-api` → Variables and Secrets: thấy `FCM_SERVICE_ACCOUNT`, `MASTER_KEY_SHA256` (loại Secret) cùng `APK_KEY_SHA256`, `PROGRAM_KEY_SHA256`, `BUCKET`. AI kiểm được tên qua Cloudflare.
- D1: có `vipassana-bell-remote`.

## Ghi chú cho AI làm Bước 3 trở đi

- Mã gói Bell Remote: `vn.vipassanabell.remote` (chủ dự án chốt 19/12/2026, thay ví dụ `vn.chuongthien.remote` trong kế hoạch). App chuông giữ `vn.chuongthien.app` để cài đè.

- Mã chủ băm đúng quy tắc trên (trim, UTF-8, SHA-256 hex chữ thường); Bell Remote gửi nguyên chuỗi người dùng gõ, không đổi hoa thường.
- `FCM_SERVICE_ACCOUNT` là toàn bộ JSON tài khoản dịch vụ (có `project_id`, `client_email`, `private_key`); Worker tự ký JWT để lấy token OAuth gọi FCM HTTP v1.
- Khi triển khai Worker bằng API, phải giữ các secret đã có (dùng `keep_bindings` gồm `secret_text`), không ghi đè mất.
- Workflow ghi `GOOGLE_SERVICES_JSON` ra `app/google-services.json` (và phần `remote`) lúc dựng; file nằm trong `.gitignore`.
