# Kế hoạch bản 1.4: điều khiển từ xa và app Bell Remote (lập 19/12/2026)

Gốc: bản 1.3.1 (chưa làm). Nhánh `ban-1.4` tạo từ nhánh `ban-1.3.1` lúc mới có tài liệu. Khi bắt đầu 1.4, đưa `ban-1.4` lên đầu bản 1.3.1 cuối cùng (gộp `ban-1.3.1` vào) rồi mới viết mã.
Nguồn: trao đổi với chủ dự án ngày 19/12/2026, nguyên văn trong `BAN-GIAO-v1.4.md`.

Kế hoạch chỉ là phương án. **Chưa viết mã. ĐANG TẠM HOÃN** (chủ dự án báo 19/12/2026, sau khi bản 1.3.1 phát hành): chỉ làm khi chủ dự án ra lệnh "tiến hành" cho 1.4.

## 1. Quy tắc (giữ như bản 1.3.1)

- Trả lời bằng tiếng Việt, ngắn gọn. Chủ dự án đặt yêu cầu và duyệt.
- Màn mới hoặc đổi bố cục phải vẽ mockup để duyệt trước. Câu chữ mới phải duyệt trước.
- Hỏi trước mỗi lần đẩy mã. Mỗi lần chỉ đẩy một lệnh và chờ Kiểm thử chạy hết rồi mới đẩy tiếp. Gom lỗi, sửa một lần. Báo mọi kết quả Kiểm thử, kể cả lần bị hủy.
- **Kiểm thử chạy trên GitHub Actions** (workflow "Kiểm thử"), không chạy ở máy.
- Quản trị của app chuông không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản; giữ nút xem mật khẩu.
- Không tự tạo khóa ký; dùng khóa trong secret của kho. Hai app ký cùng một khóa.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Mỗi việc hay lỗi có ít nhất 1 test.
- Lời hướng dẫn trong `ban-giao/huong-dan/` dùng nguyên văn; sửa lời phải hỏi trước.
- Cấm: sửa hay xóa nhánh `main`, `mockup-14-12-2026`, `sua-theo-mockup`, `sua-loi-v1.1a` và các tag từ v1.1a trở về trước. Không commit APK, keystore, mật khẩu, token, file cấu hình Firebase hay khóa tài khoản dịch vụ. Không xóa release. Không bao giờ hỏi khóa bí mật hay mã chủ qua chat, không in giá trị khóa.
- Bản thử là `1.4-thuN` (`ban_thu=true`). Không dùng `phien_ban=1.4` cho bản thử. Bản 1.4 chính thức chỉ dựng khi được đồng ý.
- Triển khai Worker Cloudflare và tạo tài nguyên Cloudflare (cơ sở dữ liệu, secret) chỉ khi được đồng ý.

## 2. Những gì đã có sẵn

- Worker Cloudflare (`cloudflare/worker/src/index.js`): kho R2 (`BUCKET`) cho nhạc riêng, bản sao lưu chương trình, kênh APK; 2 khóa lưu dạng mã băm (`PROGRAM_KEY_SHA256`, `APK_KEY_SHA256`). Chưa có cơ sở dữ liệu.
- App: sao lưu và khôi phục toàn bộ (`Backup.exportTo`, `Backup.restore`), tự cập nhật qua kênh `apk/` và `apk/test/` (`Updater`), WorkManager, xin bỏ tối ưu pin (`Checks`).
- Mọi màn đọc dữ liệu thẳng từ `AppDb.get(ctx)` (18 file). Bell Remote cần chọn được nguồn dữ liệu theo từng máy (Bước 4).
- Chưa dùng Firebase hay dịch vụ Google Play.

## 3. Quyết định đã chốt (19/12/2026)

| # | Việc |
|---|---|
| 1 | **Hai app trong cùng kho mã này**, không tạo dự án riêng: app chuông "Vipassana Bell" (giữ nguyên) và app điều khiển **"Bell Remote"** (tên ngắn để hiện đủ dưới biểu tượng). Bell Remote không reo chuông, không xin các quyền báo thức, màn khóa, Không làm phiền, tối ưu pin; không có thông báo chuông. |
| 2 | **Gửi lệnh tức thì qua Firebase Cloud Messaging.** Chỉ dùng phần nhận tin, tắt phần thống kê. Không có máy Huawei. |
| 3 | **Một máy chủ duy nhất, kích hoạt ẩn.** Bell Remote lần đầu mở không hỏi gì. Chạm 10 lần dòng Phiên bản → màn "Kích hoạt máy chủ" → nhập mã chủ. Mã chủ do chủ dự án đặt trên Cloudflare (chỉ lưu mã băm), dài từ 10 ký tự, dễ nhớ; nhập sai nhiều lần bị chặn một lúc. Kích hoạt trên máy mới thì máy cũ mất quyền ngay. Màn ẩn có nút "Bỏ quyền chủ". |
| 4 | **Máy chủ tự điều khiển mọi máy chuông**; máy mới cài app tự hiện trong danh sách, không cần ghép. Máy con **không gỡ, không tắt** được máy chủ, và **không hiện thông tin gì** về máy chủ. |
| 5 | **Máy điều khiển phụ** = Bell Remote chưa kích hoạt chủ. Ghép từng máy bằng mã 8 ký tự hoặc QR hiện ở Quản trị máy chuông (dùng một lần, hết hạn 10 phút, máy chuông bấm xác nhận). Toàn quyền như máy chủ trên máy đã ghép. Máy con gỡ được máy phụ. Máy chủ cũng thấy và gỡ được máy phụ của mọi máy. |
| 6 | **Toàn quyền như cầm máy**, kể cả phần Quản trị và nút Dừng chuông đang reo. Giới hạn của Android: cài bản cập nhật và cấp quyền hệ thống (pin, Không làm phiền…) vẫn cần người bấm trên máy chuông; từ xa chỉ tải sẵn bản mới và mở màn cài. |
| 7 | **Mỗi lần bấm Lưu là gửi ngay**, hiện "Đang gửi… / Máy đã nhận ✓ / Máy chưa nhận". Máy chuông áp dụng ngay, **không sao lưu trước khi áp dụng** (chủ dự án chốt 19/12/2026, thay cho "tự sao lưu trước, không lưu được thì không áp dụng"); đang reo thì đợi reo xong; nếu máy vừa bị sửa tại chỗ thì từ chối và báo Bell Remote tải lại. |
| 8 | **Lịch sử máy chuông ghi "Đã đổi từ xa"**, không nêu tên máy nào. Không hiện thông báo khi có thay đổi từ xa. |
| 9 | **Danh sách máy**: tên máy, lần cuối liên lạc, chuông kế tiếp, đang tạm tắt, khóa tu đang chạy, pin, phiên bản app. Đổi được tên máy. Xóa được dòng máy cũ (cài lại app hay xóa dữ liệu app thì hiện như máy mới). |
| 10 | **Khóa Bell Remote bằng mật khẩu**: tùy chọn, mặc định tắt. |
| 11 | **Chép chương trình** từ máy này sang máy khác; gửi một chương trình cho nhiều máy cùng lúc. |
| 12 | Các máy chuông thường có Internet (Wi‑Fi hoặc 4G). |
| 13 | **Giữ Cloudflare làm máy chủ trung gian** (Worker + D1), Firebase chỉ dùng phần "gõ cửa" (FCM). Không dùng Firestore (chủ dự án chốt 19/12/2026, kể cả không tính các khóa đã cài sẵn). Lý do: dùng toàn bộ Firebase vẫn phải có Cloud Functions để gửi tin và kiểm mã chủ, mà Cloud Functions bắt buộc gói trả theo dùng (gắn thẻ); Cloudflare miễn phí ở mức vài chục máy, tự kiểm quyền bằng mã, đã có bước "Test Worker Cloudflare" trong Kiểm thử; app chuông không phải mang thư viện Firestore. Hai máy không gọi thẳng được cho nhau (khác mạng), tin FCM chỉ chở khoảng 4 KB nên phải có chỗ giữ dữ liệu. |

## 4. Phương án kỹ thuật

- **Kho mã:** thêm phần `remote` (module hoặc flavor Gradle) có mã gói riêng, ví dụ `vn.chuongthien.remote`, cài được cùng lúc với app chuông. Dùng chung mã dữ liệu và các màn sửa (chương trình, chuông, lịch khóa, nhạc chuông, cài đặt). APK tên `BellRemote-<phiên bản>.apk`, kênh cập nhật riêng `apk/remote/` (bản thử `apk/remote/test/`). Hai app cùng số phiên bản, phát hành chung một release; có số "phiên bản giao thức" để Bell Remote báo khi máy chuông cần cập nhật.
- **Nguồn dữ liệu theo máy:** thay các chỗ gọi thẳng `AppDb.get(ctx)` bằng một lớp chọn nguồn. App chuông dùng cơ sở dữ liệu thật như cũ; Bell Remote mở một bản sao riêng cho từng máy chuông. Làm riêng một lần, không đổi hành vi app chuông.
- **Worker (cùng Worker hiện có):** thêm cơ sở dữ liệu D1: máy, khóa từng máy, máy chủ, ghép máy phụ, hàng lệnh, trạng thái, đếm nhập sai. Đường dẫn mới dưới `/v1/remote/`. Gửi tin FCM bằng API HTTP v1, khóa tài khoản dịch vụ lưu trong secret Cloudflare. Mã chủ lưu dạng mã băm (`MASTER_KEY_SHA256`), như 2 khóa hiện có.
- **Danh tính và khóa:** mỗi lần cài (app chuông hay Bell Remote) tự đăng ký với Worker và nhận khóa riêng, lưu ở vùng nhớ bảo vệ thiết bị như cơ sở dữ liệu. Không dùng khóa chung nhúng trong APK. Worker chỉ chuyển lệnh khi người gửi là máy chủ hoặc máy phụ đã ghép với máy đó.
- **Tin FCM chỉ để đánh thức**, không chứa dữ liệu. Máy chuông nhận tin thì lấy lệnh từ Worker qua HTTPS bằng khóa riêng.
- **Điều khiển dữ liệu:** Bell Remote xin bản sao (dữ liệu, danh sách nhạc, cài đặt; không gửi file nhạc) → máy chuông gửi lên → Bell Remote mở bằng các màn dùng chung. Mỗi lần Lưu gửi thay đổi kèm số hiệu bản; máy chuông kiểm số hiệu, áp dụng theo đường khôi phục sẵn có (không sao lưu trước, quyết định 7), ghi Lịch sử, báo kết quả kèm bản mới.
- **Lệnh trực tiếp** (không qua bản sao): dừng chuông đang reo, tạm tắt / hủy tạm tắt, âm lượng, thử chuông, phần Quản trị (mật khẩu, danh sách việc cần mật khẩu), sao lưu / khôi phục, tải bản cập nhật và mở màn cài.
- **Nhạc chuông mới từ xa:** Bell Remote tải file lên R2 (vùng tạm), máy chuông tải về như kho âm thanh.
- **Trạng thái:** máy chuông báo lên sau mỗi lần áp dụng, mỗi lần reo, khi khởi động, khi có mạng lại, và định kỳ bằng WorkManager.
- **Firebase:** `google-services.json` không commit (kho công khai); để trong GitHub secret, workflow ghi ra lúc dựng. Một dự án Firebase có 2 app Android.
- **Kiểm thử:** test Worker (đăng ký, mã chủ, chặn nhập sai, ghép, phân quyền, máy con không gỡ được máy chủ, máy phụ chỉ thấy máy đã ghép); unit test áp dụng, xung đột; test giao diện Bell Remote. FCM thật không chạy trong CI: tách lớp "đánh thức" để test giả lập, thử thật trên máy ở bản thử. Kiểm thử và Dựng APK dựng cả hai app.

## 5. Thứ tự làm

Nguyên tắc: chuẩn bị phía máy chủ và tách nguồn dữ liệu trước (không đổi giao diện), rồi app chuông, rồi Bell Remote; bản thử đầu chỉ xem, quyền sửa vào sau. Mỗi bước có mã là một lần đẩy.

**Tiến độ:**
- [x] Bước 0: ghi kế hoạch, tạo nhánh `ban-1.4` (Lần 0, chỉ tài liệu).
- [ ] **Tạm hoãn** (19/12/2026). Chờ lệnh "tiến hành".
- [ ] Chờ bản 1.3.1 phát hành và lệnh "tiến hành" cho 1.4. Khi bắt đầu: gộp `ban-1.3.1` cuối vào `ban-1.4`.
- [ ] Bước 1: mockup, câu chữ, biểu tượng Bell Remote (duyệt, chưa có mã).
- [x] Bước 2: hướng dẫn chủ dự án chuẩn bị Firebase và Cloudflare (làm trước Bước 1 theo yêu cầu chủ dự án, xong 19/12/2026; xem `ban-1.4/BAN-GIAO-CHUAN-BI-v1.4.md`). Mã gói Bell Remote chốt: `vn.vipassanabell.remote`.
- [ ] Bước 3: Worker điều khiển từ xa + test (Lần 1).
- [ ] Bước 4: tách nguồn dữ liệu, không đổi hành vi (Lần 2).
- [ ] Bước 5: app chuông nhận điều khiển (Lần 3).
- [ ] Bước 6: khung Bell Remote, chỉ xem (Lần 4) → bản thử `1.4-thu1`.
- [ ] Bước 7: điều khiển toàn quyền (Lần 5–6) → bản thử `1.4-thu2`.
- [ ] Bước 8: chép chương trình, nhạc từ xa, khóa app, lời hướng dẫn (Lần 7) → bản thử `1.4-thu3`.
- [ ] Bước 9: phát hành 1.4.

### Bước 1: mockup và câu chữ (duyệt trước khi viết mã)
Mockup để ở `ban-giao/mockup-v1.4/`.
- R1. Bell Remote: danh sách máy (tên, liên lạc, chuông kế tiếp, tạm tắt, khóa tu, pin), máy mất liên lạc, xóa dòng máy cũ, đổi tên máy.
- R2. Bell Remote: một máy, dải "Đang điều khiển: <tên máy>", trạng thái gửi sau khi Lưu, báo "máy vừa bị sửa tại chỗ, tải lại", báo máy cần cập nhật.
- R3. Bell Remote: thêm máy bằng mã 8 ký tự hoặc quét QR.
- R4. Bell Remote: màn ẩn "Kích hoạt máy chủ" (chạm 10 lần Phiên bản), báo nhập sai và bị chặn, nút "Bỏ quyền chủ".
- R5. Bell Remote: Cài đặt (khóa bằng mật khẩu, phiên bản, cập nhật).
- R6. Bell Remote: chép chương trình sang máy khác, gửi cho nhiều máy.
- R7. App chuông, Quản trị: mục "Điều khiển từ xa" (tên máy, mã ghép + QR, máy phụ đang ghép, nút Gỡ) và hộp xác nhận ghép. Không có gì về máy chủ.
- R8. App chuông: dòng Lịch sử "Đã đổi từ xa".
- Biểu tượng Bell Remote (khác biểu tượng app chuông để không nhầm).
- Câu chữ mới tiếng Việt và tiếng Anh. Xong khi: mockup, câu chữ và biểu tượng được duyệt.

### Bước 2: chuẩn bị Firebase và Cloudflare (chủ dự án làm theo hướng dẫn)
- Viết `ban-giao/ban-1.4/CHUAN-BI-FIREBASE-CLOUDFLARE.md`: tạo dự án Firebase, thêm 2 app Android, đưa `google-services.json` vào GitHub secret; tạo khóa tài khoản dịch vụ gửi tin, đưa vào secret Cloudflare; tự đặt mã chủ, lưu mã băm vào Cloudflare; tạo cơ sở dữ liệu D1.
- Xong khi: chủ dự án báo đã làm; AI kiểm được secret có tên đúng (không đọc giá trị).

### Bước 3: Worker (Lần 1)
- D1: bảng và migration. Đăng ký máy, khóa từng máy. Kích hoạt / bỏ máy chủ, chặn nhập sai. Mã ghép (một lần, 10 phút, xác nhận), gỡ máy phụ. Hàng lệnh, trạng thái, bản sao dữ liệu. Gửi tin FCM.
- Test Worker cho mọi đường dẫn mới và phân quyền. Triển khai Worker chỉ khi được đồng ý.

### Bước 4: tách nguồn dữ liệu (Lần 2, không đổi giao diện)
- Lớp chọn nguồn dữ liệu thay cho `AppDb.get(ctx)` ở các màn dùng chung. App chuông chạy y như cũ.
- Toàn bộ test cũ phải xanh nguyên, không sửa test để cho xanh.

### Bước 5: app chuông nhận điều khiển (Lần 3)
- Đăng ký máy, nhận tin Firebase, lấy và áp dụng lệnh (đợi reo xong, kiểm xung đột; không sao lưu trước), ghi Lịch sử "Đã đổi từ xa", báo trạng thái.
- Quản trị: mục Điều khiển từ xa, mã ghép + QR, xác nhận ghép, gỡ máy phụ.

### Bước 6: khung Bell Remote, chỉ xem (Lần 4) → bản thử `1.4-thu1`
- Phần `remote` trong Gradle, mã gói riêng, biểu tượng, kênh cập nhật `apk/remote/`.
- Danh sách máy, kích hoạt máy chủ ẩn, thêm máy phụ bằng mã/QR, xem trạng thái và bản sao (chưa sửa).
- Kiểm thử và Dựng APK ra hai file. Dựng bản thử khi được đồng ý.

### Bước 7: điều khiển toàn quyền (Lần 5–6) → bản thử `1.4-thu2`
- Sửa qua các màn dùng chung, Lưu gửi ngay, trạng thái gửi, xử lý xung đột.
- Lệnh trực tiếp: dừng chuông, tạm tắt, âm lượng, thử chuông, Quản trị, sao lưu / khôi phục, tải và mở màn cài bản cập nhật.

### Bước 8: phần thêm (Lần 7) → bản thử `1.4-thu3`
- Chép chương trình sang máy khác, gửi cho nhiều máy. Nhạc chuông mới từ xa. Khóa Bell Remote bằng mật khẩu (mặc định tắt).
- Hướng dẫn sử dụng Bell Remote và phần Điều khiển từ xa trong Hướng dẫn quản trị (tiếng Việt và tiếng Anh, duyệt lời trước).

### Bước 9: phát hành 1.4 (chỉ khi soát xong và được đồng ý)
- Release `v1.4` có cả `VipassanaBell-1.4.apk` và `BellRemote-1.4.apk`; cập nhật cả hai kênh.

## 5b. Đề xuất của AI, CHƯA DUYỆT (19/12/2026)

AI đọc lại kế hoạch sau khi 1.3.1 phát hành và nêu các điểm dưới đây. Chủ dự án mới chốt quyết định 13 và bỏ sao lưu trước khi áp dụng; các điểm còn lại chờ duyệt khi làm lại 1.4.

1. **Bell Remote giữ một bản dữ liệu riêng cho từng máy chuông** (cơ sở dữ liệu và cài đặt riêng, chọn máy nào thì mở bản của máy đó), thay cho việc sửa mọi màn để đọc "nguồn theo máy". Trên mã 1.3.1, sửa kiểu cũ đụng 18 file / 88 chỗ đọc dữ liệu, 28 file / 86 chỗ đọc cài đặt, 13 file / 33 chỗ hẹn chuông, 11 file / 35 chỗ phát nhạc, 7 file / 70 chỗ hỏi mật khẩu.
2. **Mỗi lần Lưu gửi cả gói dữ liệu** dạng như file sao lưu nhưng không có nhạc (vài chục KB) qua Cloudflare, FCM gõ cửa, máy chuông lấy về áp dụng; thường vài giây. Không gửi từng loại thay đổi (hàng chục loại lệnh, dễ sót). Máy chuông giữ phần riêng của nó: vị trí phát "Đổi theo ngày" (`play_pos`, bản 1.3.1), Lịch sử, âm lượng và loa, mật khẩu. Lệnh trực tiếp (dừng chuông, tạm tắt, âm lượng, thử chuông) vẫn là lệnh riêng.
3. **Một lớp "tác động" cho Bell Remote:** chỗ app chuông hẹn báo thức, phát nhạc thì Bell Remote đổi thành gửi lệnh; Bell Remote không hỏi mật khẩu của máy chuông (`Session`, bản 1.3.1).
4. **Công tắc "Cho phép điều khiển từ xa" ở Quản trị máy chuông**, máy mới cài thì tắt (cần chủ dự án quyết, sửa quyết định 4): APK công khai nên ai cài cũng sẽ hiện trong danh sách máy chủ, và người lạ có thể đăng ký máy giả.
5. **Chia làm 2 bản** (cần chủ dự án quyết): 1.4 gồm danh sách máy, trạng thái, sửa từ xa, lệnh trực tiếp, máy phụ; 1.5 gồm chép chương trình nhiều máy, nhạc từ xa, khóa Bell Remote bằng mật khẩu.
6. **Lệnh có hạn dùng:** dừng chuông, thử chuông quá vài phút chưa nhận thì hủy; thay đổi lịch thì giữ chờ gửi.
7. **Kiểm thử dùng file Firebase giả**, file thật (`GOOGLE_SERVICES_JSON`) chỉ dùng khi dựng APK.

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

- Ra lệnh "tiến hành" cho 1.4 (sau khi 1.3.1 phát hành).
- Duyệt mockup, câu chữ, biểu tượng ở Bước 1.
- Làm phần chuẩn bị ở Bước 2: dự án Firebase, các secret, mã chủ, cơ sở dữ liệu D1.
- Đồng ý từng lần đẩy mã, triển khai Worker và dựng bản; cài và soát bản thử thu1, thu2, thu3.
- Cài Bell Remote lên máy của mình, chạm 10 lần dòng Phiên bản để kích hoạt máy chủ.

## 8. Giữ việc khi hết token giữa chừng

- Kế hoạch này và `BAN-GIAO-v1.4.md` là nơi ghi tiến độ. AI đánh dấu [x] ngay sau mỗi bước.
- Mỗi lần đẩy ghi "Đang ở đâu" và một mục "Lần N": đã làm gì, Kiểm thử ra sao, việc tiếp theo.
- AI sau đọc `BAN-GIAO-v1.4.md` mục "Đang ở đâu", rồi làm tiếp từ ô [ ] đầu tiên của mục 5.
