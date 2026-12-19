# Kế hoạch bản 1.4: điều khiển từ xa và app Bell Remote (lập 19/12/2026)

Gốc: bản 1.3.1 đã phát hành (release `v1.3.1`, versionCode 141). Nhánh `ban-1.4` đã gộp `ban-1.3.1` cuối cùng (19/12/2026, Lần 1).
Nguồn: trao đổi với chủ dự án ngày 19/12/2026, nguyên văn trong `BAN-GIAO-v1.4.md`.

**ĐANG LÀM, CÓ ỦY QUYỀN TOÀN BỘ (19/12/2026).** Quyết định 4 chốt phương án B ở Lần 3. Chủ dự án duyệt các đề xuất ở mục 5b (trừ việc chia 2 bản: chỉ làm một bản 1.4) và ủy quyền AI tự làm hết để ra 2 file APK: app chuông 1.4 và Bell Remote 1.4. Nguyên văn ở `BAN-GIAO-v1.4.md`, mục "Đang ở đâu". Ra xong bản 1.4 thì DỪNG, chờ chủ dự án duyệt việc tiếp theo.

## 1. Quy tắc (giữ như bản 1.3.1)

- Trả lời bằng tiếng Việt, ngắn gọn. Chủ dự án đặt yêu cầu và duyệt.
- Màn mới hoặc đổi bố cục phải vẽ mockup trước; câu chữ mới phải duyệt trước. **Theo ủy quyền 19/12/2026, AI tự duyệt** mockup, câu chữ, lời hướng dẫn, đẩy mã, triển khai Worker, dựng bản thử và bản 1.4 chính thức.
- Mỗi lần chỉ đẩy một nhánh, một lượt, và chờ Kiểm thử chạy hết rồi mới đẩy tiếp. Gom lỗi, sửa một lần. Ghi mọi kết quả Kiểm thử, kể cả lần bị hủy.
- **Kiểm thử chạy trên GitHub Actions** (workflow "Kiểm thử"), không chạy ở máy.
- Quản trị của app chuông không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản; giữ nút xem mật khẩu.
- Không tự tạo khóa ký; dùng khóa trong secret của kho. Hai app ký cùng một khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Mỗi việc hay lỗi có ít nhất 1 test.
- Lời hướng dẫn trong `ban-giao/huong-dan/` dùng nguyên văn trong app (app và file phải khớp).
- Cấm: sửa hay xóa nhánh `main`, `mockup-14-12-2026`, `sua-theo-mockup`, `sua-loi-v1.1a` và các tag từ v1.1a trở về trước. Không commit APK, keystore, mật khẩu, token, file cấu hình Firebase hay khóa tài khoản dịch vụ. Không xóa release. Không bao giờ hỏi khóa bí mật hay mã chủ qua chat, không in giá trị khóa.
- Bản thử là `1.4-thuN` (`ban_thu=true`). Không dùng `phien_ban=1.4` cho bản thử. Bản 1.4 chính thức dựng khi xong kế hoạch và Kiểm thử xanh.
- Triển khai Worker: giữ nguyên mọi binding cũ (kể cả secret), triển khai xong đọc lại danh sách binding. Không đổi giá trị secret. Không đổi hay xóa đường dẫn cũ của Worker (app 1.3.1 đang dùng).

## 2. Những gì đã có sẵn

- Worker Cloudflare (`cloudflare/worker/src/index.js`): kho R2 (`BUCKET`) cho nhạc riêng, bản sao lưu chương trình, kênh APK; 2 khóa lưu dạng mã băm (`PROGRAM_KEY_SHA256`, `APK_KEY_SHA256`). Chưa có cơ sở dữ liệu.
- App: sao lưu và khôi phục toàn bộ (`Backup.exportTo`, `Backup.restore`), tự cập nhật qua kênh `apk/` và `apk/test/` (`Updater`), WorkManager, xin bỏ tối ưu pin (`Checks`).
- Mọi màn đọc dữ liệu thẳng từ `AppDb.get(ctx)` (18 file). Bell Remote cần chọn được nguồn dữ liệu theo từng máy (Bước 4).
- Chưa dùng Firebase hay dịch vụ Google Play.
- Đã chuẩn bị (Lần 0b, chủ dự án làm): dự án Firebase có 2 app Android (`vn.chuongthien.app`, `vn.vipassanabell.remote`); GitHub secret `GOOGLE_SERVICES_JSON` (có cả 2 mã gói); secret Cloudflare `FCM_SERVICE_ACCOUNT`, `MASTER_KEY_SHA256`; D1 `vipassana-bell-remote` (uuid `ff728a69-e838-4888-a848-fc1d8b6378da`, chưa có bảng, chưa gắn vào Worker).

## 3. Quyết định đã chốt (19/12/2026)

| # | Việc |
|---|---|
| 1 | **Hai app trong cùng kho mã này**, không tạo dự án riêng: app chuông "Vipassana Bell" (giữ nguyên) và app điều khiển **"Bell Remote"** (tên ngắn để hiện đủ dưới biểu tượng). Bell Remote không reo chuông, không xin các quyền báo thức, màn khóa, Không làm phiền, tối ưu pin; không có thông báo chuông. |
| 2 | **Gửi lệnh tức thì qua Firebase Cloud Messaging.** Chỉ dùng phần nhận tin, tắt phần thống kê. Không có máy Huawei. |
| 3 | **Một máy chủ duy nhất, kích hoạt ẩn.** Bell Remote lần đầu mở không hỏi gì. Chạm 10 lần dòng Phiên bản → màn "Kích hoạt máy chủ" → nhập mã chủ. Mã chủ do chủ dự án đặt trên Cloudflare (chỉ lưu mã băm), dài từ 10 ký tự, dễ nhớ; nhập sai nhiều lần bị chặn một lúc. Kích hoạt trên máy mới thì máy cũ mất quyền ngay. Màn ẩn có nút "Bỏ quyền chủ". |
| 4 | **Máy chủ tự điều khiển mọi máy chuông**, không cần máy chuông đồng ý; máy chuông cài bản 1.4 có mạng thì tự đăng ký và hiện trong danh sách của máy chủ, không cần ghép. **Công tắc "Cho phép điều khiển từ xa"** ở Quản trị máy chuông (ẩn sau 10 lần chạm), **mặc định BẬT** (cả máy cài mới lẫn máy lên từ 1.3.1); tắt thì máy đó không còn ai điều khiển được (cả máy chủ lẫn máy phụ), dùng khi cho người ngoài mượn máy hay lỡ lộ mã chủ (chủ dự án chọn phương án B ngày 19/12/2026, Lần 3). Máy con **không gỡ được** máy chủ và **không hiện thông tin gì** về máy chủ. Máy phụ vẫn phải ghép và được máy chuông xác nhận (quyết định 5). |
| 5 | **Máy điều khiển phụ** = Bell Remote chưa kích hoạt chủ. Ghép từng máy bằng mã 8 ký tự hoặc QR hiện ở Quản trị máy chuông (dùng một lần, hết hạn 10 phút, máy chuông bấm xác nhận). Toàn quyền như máy chủ trên máy đã ghép. Máy con gỡ được máy phụ. Máy chủ cũng thấy và gỡ được máy phụ của mọi máy. |
| 6 | **Toàn quyền như cầm máy**, kể cả phần Quản trị và nút Dừng chuông đang reo. Giới hạn của Android: cài bản cập nhật và cấp quyền hệ thống (pin, Không làm phiền…) vẫn cần người bấm trên máy chuông; từ xa chỉ tải sẵn bản mới và mở màn cài. |
| 7 | **Mỗi lần bấm Lưu là gửi ngay**, hiện "Đang gửi… / Máy đã nhận ✓ / Máy chưa nhận". Máy chuông áp dụng ngay, **không sao lưu trước khi áp dụng** (chủ dự án chốt 19/12/2026, thay cho "tự sao lưu trước, không lưu được thì không áp dụng"); đang reo thì đợi reo xong; nếu máy vừa bị sửa tại chỗ thì từ chối và báo Bell Remote tải lại. |
| 8 | **Lịch sử máy chuông ghi "Đã đổi từ xa"**, không nêu tên máy nào. Không hiện thông báo khi có thay đổi từ xa. |
| 9 | **Danh sách máy**: tên máy, lần cuối liên lạc, chuông kế tiếp, đang tạm tắt, khóa tu đang chạy, pin, phiên bản app. Đổi được tên máy. Xóa được dòng máy cũ (cài lại app hay xóa dữ liệu app thì hiện như máy mới). |
| 10 | **Khóa Bell Remote bằng mật khẩu**: tùy chọn, mặc định tắt. Làm trong 1.4 (không chia bản 1.5). |
| 11 | **Chép chương trình** từ máy này sang máy khác; gửi một chương trình cho nhiều máy cùng lúc. Làm trong 1.4. |
| 12 | Các máy chuông thường có Internet (Wi‑Fi hoặc 4G). |
| 13 | **Giữ Cloudflare làm máy chủ trung gian** (Worker + D1), Firebase chỉ dùng phần "gõ cửa" (FCM). Không dùng Firestore (chủ dự án chốt 19/12/2026, kể cả không tính các khóa đã cài sẵn). Lý do: dùng toàn bộ Firebase vẫn phải có Cloud Functions để gửi tin và kiểm mã chủ, mà Cloud Functions bắt buộc gói trả theo dùng (gắn thẻ); Cloudflare miễn phí ở mức vài chục máy, tự kiểm quyền bằng mã, đã có bước "Test Worker Cloudflare" trong Kiểm thử; app chuông không phải mang thư viện Firestore. Hai máy không gọi thẳng được cho nhau (khác mạng), tin FCM chỉ chở khoảng 4 KB nên phải có chỗ giữ dữ liệu. |

## 4. Phương án kỹ thuật (chốt 19/12/2026, theo đề xuất 5b đã duyệt)

### 4.1. Hai app trong một module Gradle: 2 flavor
- Module `:app` có chiều flavor `app` với 2 flavor: `chuong` (mã gói `vn.chuongthien.app`, giữ nguyên) và `remote` (mã gói `vn.vipassanabell.remote`, tên "Bell Remote", biểu tượng riêng). `namespace` giữ `vn.chuongthien.app` cho cả hai (một lớp `R`), nên mã dùng chung không phải đổi.
- Mã dùng chung ở `src/main`. Phần riêng: `src/chuong/` (manifest có báo thức, khởi động, màn khóa, màn hình chính; dịch vụ nhận tin FCM của máy chuông) và `src/remote/` (manifest xóa các quyền và thành phần chuông bằng `tools:node="remove"`; màn danh sách máy). Cờ `BuildConfig.REMOTE` để mã chung biết đang chạy app nào.
- Tên task đổi: `assembleChuongDebug`, `testChuongDebugUnitTest`, `connectedChuongDebugAndroidTest`, `assembleRemoteRelease`… Kiểm thử và Dựng APK sửa cùng lần đẩy với việc thêm flavor.
- Unit test trong `src/test` chạy đủ cho `chuong` (giữ toàn bộ test cũ). Với `remote`, Gradle chỉ chạy các test trong gói `vn.chuongthien.app.remote` (lọc trong `testOptions`), để không chạy đôi 380 test.
- Hai app cùng `versionName`/`versionCode` (cùng một lượt dựng), ký cùng khóa trong secret.

### 4.2. Firebase không dùng plugin google-services
- `build.gradle.kts` đọc `google-services.json` (workflow Dựng APK ghi ra từ secret `GOOGLE_SERVICES_JSON`; file nằm ngoài kho, đã có trong `.gitignore`) và lấy `project_id`, `mobilesdk_app_id`, `api_key`, `project_number` theo mã gói của từng flavor đưa vào `BuildConfig`. Không có file (máy AI, Kiểm thử) thì để trống: app chạy bình thường, chỉ không nhận tin FCM (vẫn hỏi Worker định kỳ). Kiểm thử không cần file Firebase giả.
- App tự gọi `FirebaseApp.initializeApp(ctx, options)` khi có cấu hình; tắt thu thập tự động (`firebase_messaging_auto_init_enabled=false`, app tự lấy token sau khi đăng ký với Worker, `firebase_analytics_collection_deactivated=true`).
- Dựng APK chính thức kiểm: secret `GOOGLE_SERVICES_JSON` phải có cả 2 mã gói, thiếu thì dừng (không ra APK thiếu Firebase).

### 4.3. Lớp "đánh thức" và hỏi định kỳ
- Giao diện `Wake` (đăng ký token, nhận tin). Bản thật dùng FCM; test dùng bản giả. Tin FCM không chở dữ liệu, chỉ là "có việc".
- Máy chuông còn tự hỏi Worker khi mở app, khi có mạng lại và mỗi 15 phút (WorkManager, việc duy nhất `dieu-khien-tu-xa`), để vẫn nhận lệnh khi FCM chậm hay bị chặn.

### 4.4. Worker và D1 (cùng Worker `vipassana-bell-api`)
- Gắn D1 `vipassana-bell-remote` vào Worker với tên binding `DB`. Bảng: `device` (id, loại bell/remote, khóa dạng băm, token FCM, tên, bật điều khiển, trạng thái JSON, lần cuối liên lạc, phiên bản app, phiên bản giao thức), `master` (một dòng: id máy chủ), `pair` (máy chuông ↔ máy phụ), `pair_code` (mã 8 ký tự, hạn 10 phút, trạng thái chờ / chờ xác nhận / xong), `snapshot` (gói dữ liệu mới nhất của máy chuông + số hiệu bản), `command` (hàng lệnh: loại, nội dung, hạn dùng, trạng thái, kết quả), `fail` (đếm nhập sai mã chủ). Tạo bảng bằng `CREATE TABLE IF NOT EXISTS` lúc Worker chạy lần đầu (không cần công cụ migration).
- Đường dẫn mới dưới `/v1/remote/` (đường cũ giữ nguyên). Mỗi máy (cả hai app) tự `register` lấy id + khóa riêng (khóa ngẫu nhiên 32 byte, Worker chỉ lưu mã băm). Mọi lệnh khác gửi `Authorization: Device <id>:<khóa>`.
- Quyền: máy chủ thấy và điều khiển mọi máy chuông đang bật công tắc (mặc định bật); máy phụ chỉ máy đã ghép; máy chuông gỡ được máy phụ của mình, không thấy máy chủ. Mã chủ: trim → UTF-8 → SHA-256 → so với `MASTER_KEY_SHA256`; sai 5 lần thì chặn máy đó 15 phút, cả hệ thống sai quá 20 lần/giờ thì chặn mọi lần thử 1 giờ.
- Gửi FCM HTTP v1: ký JWT RS256 bằng `FCM_SERVICE_ACCOUNT` (WebCrypto), đổi lấy access token (giữ trong bộ nhớ đến khi hết hạn), gửi tin dữ liệu `priority: high`. Có đường kiểm `validate_only` (chỉ máy chủ gọi được) để biết API FCM đã bật chưa.
- Nhạc từ xa: Bell Remote tải file lên R2 `remote/sound/<id ngẫu nhiên>.<đuôi>` (giới hạn như nhạc riêng), máy chuông tải về; xóa sau 7 ngày bằng kiểm tra lúc ghi.

### 4.5. Bell Remote: dữ liệu riêng cho từng máy chuông (đề xuất 5b.1)
- `AppDb.get` và `Prefs` trong app Remote mở file theo máy đang chọn: `dev-<id>.db`, cài đặt `dev-<id>`. Chọn máy khác thì đóng bản đang mở rồi mở bản kia. Cài đặt riêng của Bell Remote (máy đang chọn, khóa mật khẩu, id/khóa của chính nó) ở `remote`.
- Mở một máy: tải gói dữ liệu mới nhất từ Worker, nạp vào bản của máy đó bằng đường khôi phục sẵn có (`Backup.restore` phần dữ liệu, không có nhạc); nhạc riêng chỉ có tên (phát thử trên Bell Remote thì tải từ R2 nếu có).
- Mọi màn dùng chung (chương trình, chuông, lịch khóa, nhạc chuông, cài đặt, Quản trị) chạy y như trên máy chuông, trên bản dữ liệu của máy đó.

### 4.6. Lớp "tác động" (đề xuất 5b.3)
- Các chỗ app chuông hẹn chuông (`Scheduler.reschedule`), phát nhạc chuông thật (`RingService`), hỏi mật khẩu (`Session`/Gate), xin quyền hệ thống đi qua một đối tượng `Effects`. App chuông: làm như cũ. Bell Remote: hẹn chuông → đánh dấu "có thay đổi chưa gửi" và gửi gói dữ liệu; không hỏi mật khẩu; không xin quyền hệ thống; phát thử chuông → gửi lệnh "thử chuông" cho máy chuông.
- Test: trong flavor `remote`, mọi thao tác sửa không đặt báo thức nào (kiểm AlarmManager của Robolectric).

### 4.7. Gửi cả gói dữ liệu (đề xuất 5b.2)
- Bell Remote bấm Lưu → tạo gói như file sao lưu nhưng không có nhạc (`Backup.content` phần JSON, nén gzip, thường 10–30 KB) kèm số hiệu bản gốc → lệnh `apply` lên Worker → FCM gõ cửa → máy chuông lấy lệnh.
- Máy chuông: số hiệu bản gốc khác số hiệu hiện tại (máy vừa bị sửa tại chỗ) → từ chối, báo "Máy vừa bị sửa tại chỗ" và gửi gói mới để Bell Remote tải lại. Đang reo → đợi reo xong. Áp dụng theo đường khôi phục, **giữ phần riêng của máy**: `play_pos`, Lịch sử, âm lượng, loa, kênh phát, mật khẩu Quản trị và danh sách việc cần mật khẩu chỉ đổi bằng lệnh riêng, công tắc điều khiển từ xa (chỉ đổi tại máy). Không sao lưu trước (quyết định 7). Áp dụng xong: hẹn lại chuông, ghi Lịch sử trạng thái `remote` ("Đã đổi từ xa"; bảng `history` đã có cột `status`, không đổi cấu trúc dữ liệu), gửi gói mới + trạng thái.
- Máy chuông cũng gửi gói mới sau mỗi lần sửa tại chỗ để Bell Remote luôn có bản mới.
- Lệnh trực tiếp riêng: `stop` (dừng chuông đang reo), `pause`/`resume`, `volume`, `test_bell`, `admin` (đổi mật khẩu, việc cần mật khẩu), `backup_now`, `update` (tải bản mới và mở màn cài), `status`. Hạn dùng: `stop`, `test_bell` 2 phút; `pause`, `volume` 10 phút; `apply` giữ đến khi máy nhận (lệnh `apply` mới thay lệnh cũ chưa nhận).
- Số phiên bản giao thức `PROTO = 1` gửi kèm mọi lệnh; máy chuông có giao thức cũ hơn thì Bell Remote báo "Máy cần cập nhật" và không gửi.

### 4.8. Cập nhật
- `Updater` chọn kênh theo app: chuông `apk/` và `apk/test/` như cũ; Remote `apk/remote/` và `apk/remote/test/`, tên file `BellRemote-<phiên bản>.apk`. Worker nhận thêm 2 kênh này (cùng khóa APK).

## 5. Thứ tự làm (chi tiết từng bước nhỏ)

**Nguyên tắc để bản thử không trùng nhau, không lỗi**
1. Mỗi bước có mã là một lần đẩy; lần sau chỉ đẩy khi Kiểm thử lần trước chạy xong. Bước nào cũng giữ toàn bộ test cũ xanh nguyên. Phần điều khiển từ xa của app chuông chạy riêng ở nền: mất mạng, Worker lỗi hay FCM lỗi không bao giờ làm lệch, trễ hay mất chuông (có test chạy chuông khi mọi lệnh gọi mạng đều lỗi).
2. Hai mã gói khác nhau, tên và biểu tượng khác nhau: cài cả hai lên cùng một máy được, cập nhật app này không đụng app kia.
3. Hai kênh cập nhật tách hẳn: app chuông không bao giờ thấy file Bell Remote và ngược lại (test `Updater` cho cả hai kênh).
4. Bell Remote không bao giờ đặt báo thức, không phát chuông, không có quyền báo thức (manifest Remote bị kiểm bằng test).
5. Một lượt Dựng APK ra cả hai file, cùng `versionCode`; bản thử lên `apk/test/` và `apk/remote/test/`, bản chính thức lên `apk/` và `apk/remote/`. Máy đang dùng 1.3.1 kênh chính thức không thấy bản thử.
6. Worker chỉ thêm đường mới; test Worker cũ giữ nguyên; triển khai xong gọi lại `/v1/ping`, `/v1/auth` bằng 2 khóa cũ (bước sẵn có trong Kiểm thử) và đọc lại binding.
7. Không đổi cấu trúc dữ liệu của app chuông (Room giữ v8). Nếu buộc phải đổi thì có `MIGRATION_8_9` và test migration.

**Tiến độ:**
- [x] Bước 0: ghi kế hoạch, tạo nhánh `ban-1.4` (Lần 0, chỉ tài liệu).
- [x] Bước 2: chủ dự án chuẩn bị Firebase và Cloudflare (Lần 0b, 19/12/2026; xem `ban-1.4/BAN-GIAO-CHUAN-BI-v1.4.md`). Mã gói Bell Remote: `vn.vipassanabell.remote`.
- [x] Bước 1a: gộp `ban-1.3.1` cuối vào `ban-1.4`, ghi ủy quyền, viết lại kế hoạch chi tiết (Lần 1).
- [x] Bước 1b: mockup R1–R8, biểu tượng Bell Remote, câu chữ VI/EN (Lần 2, chỉ tài liệu, AI tự duyệt). `ban-giao/mockup-v1.4/`.
- [x] Bước 3: Worker điều khiển từ xa + D1 + test; triển khai (19/12/2026); kiểm API FCM bằng bước mới trong Kiểm thử (Lần 3).
- [x] Bước 4: 2 flavor Gradle, workflow ra 2 APK, Bell Remote mới có khung (Lần 4, Kiểm thử xanh).
- [x] Bước 5: dữ liệu theo máy + lớp tác động, không đổi hành vi app chuông (Lần 5; phần phát thử, mật khẩu, xin quyền của lớp tác động làm cùng màn Bell Remote ở Bước 7).
- [x] Bước 6: app chuông nhận điều khiển: công tắc (mặc định bật), đăng ký, FCM, áp dụng gói, lệnh trực tiếp, ghép máy phụ, Lịch sử (Lần 6a, 6b; lệnh `update` làm ở Bước 8).
- [x] Bước 7: Bell Remote đầy đủ: danh sách máy, máy chủ, ghép, sửa toàn quyền, trạng thái gửi, lệnh trực tiếp (Lần 7–8) → bản thử `1.4-thu1`. Lần 7 xong R1–R5, sửa và gửi gói, xung đột; Lần 8 xong QR camera, Quản trị từ xa, cập nhật từ xa, phát thử; bản thử `1.4-thu1` đã dựng (Lần 8b).
- [x] Bước 8: chép chương trình, gửi nhiều máy, nhạc từ xa, khóa Bell Remote, lời hướng dẫn (Lần 9) → bản thử `1.4-thu2`. Lần 9a R6, nhạc từ xa, khóa; Lần 9b, 9c lời hướng dẫn, sửa test; Lần 9d `1.4-thu2`.
- [x] Bước 9: phát hành 1.4 (2 APK) rồi DỪNG chờ duyệt. Lần 10: release `v1.4` là Latest, versionCode 144.

### Bước 1b: mockup và câu chữ (Lần 2, chỉ tài liệu)
Mockup ở `ban-giao/mockup-v1.4/` (HTML + ảnh PNG), câu chữ ở `ban-giao/mockup-v1.4/cau-chu-v1.4.md`.
- R1 danh sách máy (tên, liên lạc, chuông kế tiếp, tạm tắt, khóa tu, pin, phiên bản; mất liên lạc; xóa dòng; đổi tên). R2 một máy (dải "Đang điều khiển: <tên>", trạng thái gửi, "máy vừa bị sửa tại chỗ", "máy cần cập nhật", lệnh nhanh: Dừng chuông, Tạm tắt, Âm lượng, Thử chuông). R3 thêm máy bằng mã/QR. R4 màn ẩn Kích hoạt máy chủ. R5 Cài đặt Bell Remote. R6 chép chương trình / gửi nhiều máy. R7 Quản trị máy chuông: mục "Điều khiển từ xa" (công tắc mặc định bật, tên máy, mã ghép + QR, máy phụ, Gỡ) và hộp xác nhận ghép. R8 Lịch sử "Đã đổi từ xa".
- Biểu tượng Bell Remote: chuông + sóng tín hiệu, nền khác màu app chuông.
- Xong khi: có ảnh PNG từng màn, câu chữ VI/EN, đẩy lên.

### Bước 3: Worker (Lần 3)
1. `cloudflare/worker/src/remote.js`: bảng D1, đăng ký, xác thực máy, máy chủ + chặn nhập sai, ghép (tạo mã, nhận mã, xác nhận, gỡ), danh sách máy, gói dữ liệu, hàng lệnh + kết quả + hạn dùng, trạng thái, nhạc từ xa, FCM (JWT, token, gửi, `validate_only`). `index.js` chỉ thêm một nhánh `remote` và 2 kênh APK `remote`, `remote/test`.
2. Test `cloudflare/worker/test/remote.test.mjs` với D1 giả (bộ SQL nhỏ chạy bằng `node:sqlite` của Node 22) và FCM giả: mọi đường mới, mọi trường hợp phân quyền (máy lạ, máy phụ chưa ghép, máy con gỡ máy chủ bị từ chối, máy phụ chỉ thấy máy đã ghép, máy chủ thấy mọi máy chuông kể cả chưa ghép với ai, máy tắt công tắc biến khỏi mọi danh sách và từ chối mọi lệnh), chặn nhập sai, mã ghép hết hạn và dùng một lần, lệnh hết hạn, `apply` mới thay `apply` cũ. Test cũ `worker.test.mjs` giữ nguyên.
3. Đẩy, Kiểm thử xanh (job Worker). Triển khai bằng API Cloudflare: thêm binding `DB`, giữ mọi binding cũ; đọc lại binding; gọi `/v1/ping`, `/v1/auth` (2 khóa cũ) và `/v1/remote/ping`.
4. Kiểm API FCM: đường `/v1/remote/fcm-check` (chỉ khóa APK gọi được, khóa này có trong secret GitHub) gửi một tin `validate_only` tới token giả, chỉ trả "API đã bật / chưa bật / khóa tài khoản dịch vụ lỗi", không gửi tin thật. Gọi từ một bước của workflow Kiểm thử (job Worker). Chưa bật thì báo chủ dự án bật "Firebase Cloud Messaging API (V1)".

### Bước 4: 2 flavor (Lần 4)
1. `build.gradle.kts`: flavor `chuong` / `remote`, `BuildConfig.REMOTE`, đọc cấu hình Firebase (4.2), lọc unit test cho Remote (4.1), thêm thư viện `firebase-messaging` (chỉ cần cho cả hai vì cả hai nhận tin).
2. `src/remote/AndroidManifest.xml`: xóa quyền báo thức, khởi động, màn khóa, Không làm phiền, overlay, pin; xóa `RingActivity`, `RingService`, các receiver, `HomeAlias`. Tên app và biểu tượng riêng.
3. `src/remote/.../RemoteActivity`: màn tạm "Bell Remote" + dòng Phiên bản (mở được Cập nhật).
4. Workflow Kiểm thử: `assembleChuongDebug assembleRemoteDebug lintChuongDebug testChuongDebugUnitTest testRemoteDebugUnitTest` (Lần 4: chưa chạy `lintRemoteDebug` vì mã chuông dùng chung bị gỡ quyền ở manifest remote, lint sẽ báo nhầm MissingPermission; xem lại ở Bước 7 khi mã Remote tách xong); máy ảo `connectedChuongDebugAndroidTest`; tải lên cả 2 APK debug. Workflow Dựng APK: `assembleChuongRelease assembleRemoteRelease`, đổi tên 2 file, kiểm chữ ký cả hai, tải lên 2 kênh, release kèm 2 file; ghi `google-services.json` từ secret và kiểm có đủ 2 mã gói.
5. Test: `app/src/testRemote/.../remote/RemoteAppTest.kt` (mã gói, không quyền và thành phần chuông, chỉ một màn mở app, không hẹn báo thức, kênh cập nhật riêng, màn chính), `UpdaterTest.bellAppIgnoresRemoteChannel`, `WorkflowTest.buildMakesTwoApksWithSeparateRemoteChannels` và `kiemThuCoversBothFlavors`.
6. Xong khi: Kiểm thử xanh cả 3 job, có 2 APK debug; toàn bộ test cũ xanh nguyên.

### Bước 5: dữ liệu theo máy + lớp tác động (Lần 5)
1. `AppDb.get`, `Prefs`: tên file theo `Store.name()` (app chuông: `chuong.db`, `chuong` như cũ; Remote: theo máy đang chọn). `AppDb.close()` khi đổi máy.
2. `Effects`: gom các chỗ hẹn chuông, phát chuông thật, hỏi mật khẩu, xin quyền. App chuông gọi y như cũ.
3. Test: app chuông không đổi gì (test cũ); Remote: hai máy có hai bản dữ liệu riêng, sửa ở máy A không thấy ở máy B, không đặt báo thức nào.

### Bước 6: app chuông nhận điều khiển (Lần 6)
1. `remote/Link.kt` (dùng chung): gọi Worker (đăng ký, xác thực, các đường của 4.4), giữ id/khóa trong cài đặt riêng.
2. Quản trị › "Điều khiển từ xa" (R7): công tắc "Cho phép điều khiển từ xa" (mặc định bật; tắt thì báo Worker, Worker hủy lệnh chờ và giấu máy), tên máy, nút "Tạo mã ghép" (mã 8 ký tự + QR, 10 phút), danh sách máy phụ + Gỡ, hộp xác nhận ghép.
3. Nhận lệnh: FCM `onMessageReceived` hoặc hỏi định kỳ → lấy hàng lệnh → làm lần lượt → gửi kết quả. `apply` theo 4.7 (đợi reo xong, kiểm số hiệu, giữ phần riêng, Lịch sử `remote`, hẹn lại chuông). Lệnh trực tiếp gọi đúng hàm sẵn có (dừng chuông, tạm tắt, âm lượng, thử chuông…).
4. Gửi trạng thái: sau áp dụng, sau mỗi lần reo, khởi động, có mạng lại, 15 phút.
5. Test: áp dụng gói giữ `play_pos`/Lịch sử/âm lượng/mật khẩu; xung đột số hiệu; đang reo thì đợi; mạng hay Worker lỗi thì chuông vẫn kêu đúng giờ; công tắc tắt thì không nhận lệnh nào; lệnh hết hạn bỏ qua; Lịch sử hiện "Đã đổi từ xa".

### Bước 7: Bell Remote đầy đủ (Lần 7–8) → bản thử `1.4-thu1`
1. Lần 7: danh sách máy (R1), màn ẩn Kích hoạt máy chủ (R4), thêm máy bằng mã/QR (R3), mở một máy (tải gói, R2), dải "Đang điều khiển", lệnh nhanh, Cài đặt (R5).
2. Lần 8: sửa qua các màn dùng chung, Lưu gửi gói, trạng thái "Đang gửi… / Máy đã nhận ✓ / Máy chưa nhận", xử lý "máy vừa bị sửa tại chỗ" (tải lại), Quản trị từ xa, cập nhật từ xa.
3. Test giao diện Remote (Robolectric) cho từng màn; test máy ảo chỉ cho app chuông.
4. Dựng `1.4-thu1` (2 APK). Kiểm cả hai: versionCode tăng, cùng chứng chỉ với 1.3.1, SHA-256 khớp `latest.json` của từng kênh. Gửi chủ dự án 2 link và các bước thử trên 2 máy thật.

### Bước 8: phần thêm (Lần 9) → bản thử `1.4-thu2`
- Chép chương trình sang máy khác, gửi một chương trình cho nhiều máy (R6). Nhạc chuông mới từ xa (tải lên R2, máy chuông tải về). Khóa Bell Remote bằng mật khẩu (mặc định tắt). Hướng dẫn sử dụng Bell Remote và mục Điều khiển từ xa trong Hướng dẫn quản trị (VI, EN) ở `ban-giao/huong-dan/`, khớp trong app.
- Sửa các lỗi chủ dự án báo từ `1.4-thu1` (nếu có).

### Bước 9: phát hành 1.4
- Kiểm thử xanh trên mã cuối. Dựng `phien_ban=1.4`, `ban_thu=false`: release `v1.4` có `VipassanaBell-1.4.apk` và `BellRemote-1.4.apk`, cập nhật kênh `apk/` và `apk/remote/`. Kiểm như bản thử, kiểm `v1.4` là Latest. Ghi bàn giao, gửi chủ dự án 2 link rồi **DỪNG**.

## 5b. Đề xuất của AI (DUYỆT 19/12/2026, trừ mục 5)

Chủ dự án duyệt các mục 1, 2, 3, 6, 7; mục 4 đổi thành công tắc mặc định bật (Lần 3); mục 5 (chia 2 bản) không làm: mọi thứ vào một bản 1.4. Đã đưa vào mục 3 (quyết định 4, 10, 11) và mục 4.

1. Bell Remote giữ một bản dữ liệu riêng cho từng máy chuông (mục 4.5).
2. Mỗi lần Lưu gửi cả gói dữ liệu (mục 4.7).
3. Lớp "tác động" (mục 4.6).
4. Công tắc "Cho phép điều khiển từ xa": Lần 3 chốt phương án B, công tắc **mặc định BẬT** (quyết định 4).
5. ~~Chia làm 2 bản 1.4 và 1.5~~: không làm.
6. Lệnh có hạn dùng (mục 4.7).
7. Kiểm thử không cần file Firebase thật; nay không cần cả file giả vì không dùng plugin google-services (mục 4.2).

## 6. Rủi ro và cách xử lý

1. **Tách nguồn dữ liệu đụng 18 file:** làm riêng một lần đẩy (Bước 4), không đổi giao diện, test cũ phải xanh nguyên.
2. **Firebase không giao tin** khi app bị Buộc dừng hoặc máy Xiaomi, Oppo, Vivo chặn tự khởi động: hướng dẫn bật tự khởi động như đang làm cho chuông; danh sách máy hiện lần cuối liên lạc để thấy máy mất liên lạc.
3. **Google hạ ưu tiên tin không kèm thông báo:** máy cắm sạc vẫn nhận tức thì; máy chạy pin nằm yên lâu có thể chậm vài phút. Đã chốt không hiện thông báo.
4. **Ai đứng ở máy chuông cũng ghép được máy phụ toàn quyền** (Quản trị không có mật khẩu, đã chốt). Máy con và máy chủ gỡ được máy phụ.
5. **Lộ mã chủ:** đổi mã trên Cloudflare rồi kích hoạt lại; máy cũ mất quyền.
6. **Hai app lệch phiên bản:** số phiên bản giao thức; Bell Remote báo máy cần cập nhật, không gửi lệnh máy không hiểu.
7. **Mức miễn phí** của Cloudflare (Workers, D1) và Firebase: đủ cho vài chục máy theo bảng giá hiện nay; kiểm lại con số khi làm.
8. **Kho công khai:** không commit file cấu hình Firebase, khóa tài khoản dịch vụ, mã chủ hay mã băm của nó.

## 7. Việc chủ dự án cần làm

- Không cần làm gì cho đến bản thử `1.4-thu1` (đã ủy quyền, Firebase/Cloudflare đã chuẩn bị). Nếu API FCM chưa bật, AI sẽ báo để bật "Firebase Cloud Messaging API (V1)" trong Google Cloud (khoảng 1 phút).
- Khi có bản thử: cài app chuông thử lên một máy chuông (có mạng); cài Bell Remote lên điện thoại của mình, chạm 10 lần dòng Phiên bản, nhập mã chủ (đồng thời kiểm `MASTER_KEY_SHA256` đúng). FCM thật không chạy được trong CI nên phải thử trên máy thật.

## 8. Giữ việc khi hết token giữa chừng

- Kế hoạch này và `BAN-GIAO-v1.4.md` là nơi ghi tiến độ. AI đánh dấu [x] ngay sau mỗi bước.
- Mỗi lần đẩy ghi "Đang ở đâu" và một mục "Lần N": đã làm gì, Kiểm thử ra sao, việc tiếp theo.
- AI sau đọc `BAN-GIAO-v1.4.md` mục "Đang ở đâu", rồi làm tiếp từ ô [ ] đầu tiên của mục 5 (bước nhỏ trong mục con của bước đó).
