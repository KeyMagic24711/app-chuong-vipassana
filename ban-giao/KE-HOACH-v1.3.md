# Kế hoạch bản 1.3 (lập 16/12/2026; thu1 xong 16/12; 17/12 anh ủy quyền toàn quyền đến bản thử v1.3-thu2, xem BAN-GIAO-v1.3.md "Đang ở đâu")

Bản 1.2 đã phát hành (tag `v1.2`, Latest). Kế hoạch này gộp:
- mục "Bản 1.3" trong `KE-HOACH-v1.2.md`;
- nhánh `ke-hoach-1.3` (`ban-giao/ban-1.3/KE-HOACH-v1.3.md`, `KET-NOI-CLOUDFLARE.md`, `list.json`, `danh-sach-am-thanh.json`);
- file bàn giao kho âm thanh R2 anh gửi 16/12 (`BAN-GIAO-Audio-Vipassana-R2.md`);
- các việc còn tồn của bản 1.2.

Kế hoạch chỉ là phương án. **Chưa làm gì cho đến khi anh nói "bắt đầu" bản 1.3.**

## 1. Quy tắc (giữ nguyên như bản 1.2)

- Trả lời anh bằng tiếng Việt, ngắn gọn. Anh đặt yêu cầu và duyệt.
- Màn mới hoặc đổi bố cục phải vẽ mockup cho anh duyệt trước.
- Hỏi anh trước mỗi lần đẩy mã. Mỗi lần chỉ đẩy một lệnh và chờ Kiểm thử chạy hết rồi mới đẩy tiếp. Gom lỗi, sửa một lần. Không đẩy riêng phần ghi bàn giao. Báo mọi kết quả Kiểm thử, kể cả lần bị hủy.
- Quản trị không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Không tự tạo khóa ký; dùng khóa trong secret của kho.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Mỗi việc hay lỗi có ít nhất 1 test.
- Lời hướng dẫn anh đã duyệt thì dùng nguyên văn.
- Cấm: sửa hay xóa nhánh `main`, `mockup-14-12-2026`, `sua-theo-mockup`, `sua-loi-v1.1a` và các tag từ v1.1a trở về trước. Không commit APK, keystore, mật khẩu hay token. Không xóa release.
- Bản thử là `1.3-thuN` (`ban_thu=true`). Không dùng `phien_ban=1.3` cho bản thử.
- Không bao giờ hỏi anh khóa bí mật qua chat. Token hay mật khẩu nào cần thì anh tự tạo, tự dán vào GitHub Secrets hoặc Cloudflare.

## 2. Những gì đã có sẵn

- **R2:** bucket `vipassana-bell-data` (APAC), đọc công khai.
  - Link chính: `https://audio.nguyenanhviet.ap.vn/` (tên miền riêng, qua CDN).
  - Link dự phòng: `https://pub-3f4b7a95332d47479bf5b7b673909172.r2.dev/` (bị giới hạn tốc độ, không tắt).
- **Âm thanh:** 47 bài, khoảng 2,1 GB, chia 4 thư mục: `audio/morning-chantings` (11), `dohas` (12), `special-chantings` (18), `group-sittings` (6).
  - `audio/list.json` (version 1) có `order`, `title`, `key`, `size_bytes`; `duration` còn để `null`.
  - Thư mục trống `default-program/` và `apk/` để dành cho bản 1.3.
- **Tên miền** `nguyenanhviet.ap.vn` (P.A Việt Nam), nameserver đã chuyển sang Cloudflare. **Hết hạn 16-12-2027: phải gia hạn trước ngày này**, nếu không link chính ngừng chạy.
- **Kết nối:** Claude vào Cloudflare qua connector "Cloudflare" (tạo bucket, Worker, đọc cấu hình). Connector không có quyền thanh toán.

## 3. Các việc của bản 1.3

| Việc | Nội dung | Anh đã chốt |
| --- | --- | --- |
| 12 | **Kho âm thanh:** app đọc `audio/list.json`, bấm bài nào thì tải bài đó về máy, dùng làm nhạc chuông. Thử link chính trước; lỗi mạng hoặc 5xx thì thử link dự phòng. | R2 thay GitHub; tên bài theo bảng của anh, không lấy tag trong mp3; file .json tên tiếng Anh, file âm thanh giữ tên cũ |
| 13 | **Nhóm âm thanh:** Chuông (4 nhạc có sẵn), Morning Chantings, Dohas, Special Chantings, Group Sittings, Tự thêm. Nhóm trống thì ẩn. | Nhóm theo Album |
| 14 | **Sao lưu trên cloud (trước gọi là "Chế độ mặc định chuẩn"; anh chốt lại 16/12 khuya, xem Q5):** bản trên cloud chính là một file sao lưu như nút Xuất sao lưu. Khối Sao lưu trong Quản trị dùng để đẩy bản sao lưu lên cloud và lấy bản sao lưu từ cloud về cài. R2 giữ tối đa 7 bản, bản thứ 8 thì xóa bản cũ nhất. Sao lưu bằng file và tự sao lưu trên máy (Cài đặt › Sao lưu và khôi phục) giữ nguyên. | Đẩy qua chương trình nhỏ (Worker); app không cầm khóa R2; mật khẩu gọi Worker đóng sẵn trong app qua secret lúc dựng; chỉ Quản trị thao tác |
| 15 | **Tự cập nhật app:** Cài đặt có dòng "Có bản mới · Cập nhật": tải APK, kiểm tra SHA-256, mở màn cài của Android. Chỉ đưa bản chính thức lên. | APK đặt trên R2, thư mục `apk/` với file `apk/latest.json` |
| — | Việc 16 (sao lưu từng máy lên R2): **anh đã bỏ**. Việc 17 (hướng dẫn tiếng Anh): **đã làm ở 1.2**. | |
| T1 | Còn tồn từ 1.2: lỗi hiếm IndexOutOfBounds ở danh sách màn Hôm nay (chỉ gặp trong Robolectric, chưa thấy nguyên nhân); test chụp ảnh thỉnh thoảng treo ("Compose did not get idle"). | |

## 4. Câu hỏi (anh chốt 16/12 khuya: Q1–Q4, Q6–Q10 theo đề xuất; Q5 theo ý anh)

| Mã | Câu hỏi | Đề xuất |
| --- | --- | --- |
| Q1 | Sao lưu hiện chép mọi file nhạc vào file sao lưu. Tải đủ 47 bài (2 GB) thì mỗi bản sao lưu cũng 2 GB. | Không chép file tải từ kho, chỉ ghi tên bài. Khôi phục xong thì bài nào chưa có, app báo và tải lại khi bấm. Nhạc "Tự thêm" vẫn chép như cũ. |
| Q2 | Mỗi bài 12–96 phút, nặng khoảng 12–90 MB. Tải bằng dữ liệu di động có thể tốn tiền. | Không có Wi-Fi thì hỏi trước khi tải. Luôn hiện dung lượng bài, phần trăm đang tải, nút Hủy, và tổng dung lượng đã tải để xóa bớt. |
| Q3 | Tên nhóm khi app để tiếng Việt? | 4 nhóm kho giữ tên tiếng Anh như Album; "Chuông" và "Tự thêm" đổi theo ngôn ngữ app (Bells, Added by you). |
| Q4 | Tên bài Morning Chantings và Dohas có thêm "D1", "D2"… như tag trong file không? | Thêm "D1"… vào trước tên cho dễ chọn theo ngày khóa (sửa `list.json`). |
| Q5 | Bản trên cloud gồm gì, cài vào máy thế nào? | **Anh chốt (16/12 khuya):** giống hệt bản sao lưu, chỉ khác là đẩy lên và tải về qua cloud. Máy mới hay máy ở đâu cũng cài được bản anh vừa đẩy. Đẩy lên: app tạo file sao lưu như nút Xuất, gửi lên R2. Tải về: chọn 1 trong 7 bản; app tự sao lưu dữ liệu đang có trước; thay chương trình, chuông, lịch khóa thiền, nhạc tự thêm, Chế độ mặc định và danh sách việc cần mật khẩu; bài kho chưa có thì tự tải. Giữ nguyên cài đặt riêng từng máy (ngôn ngữ, cỡ chữ, sáng/tối, loa và kênh phát, âm lượng). Không bao giờ thay mật khẩu quản trị và thư mục tự sao lưu. ~~Nhạc tự thêm đi kèm trong file; Cloudflare nhận tối đa 100 MB mỗi lần, quá thì báo không đẩy được.~~ **Phần nhạc nay theo Q11** (file .zip không kèm nhạc; nhạc tự thêm đẩy từng bài, tối đa 100 MB mỗi bài). |
| Q6 | Chương trình dùng nhạc "Tự thêm" thì đẩy lên thế nào? | Bỏ câu này. **Nay theo Q11** (anh duyệt 16/12): nhạc tự thêm đẩy riêng từng bài vào `audio/own/`, file cloud không kèm nhạc. |
| Q7 | Khi nào app kiểm tra bản mới? | Mỗi ngày một lần khi mở app, cộng nút "Kiểm tra bản mới" trong Cài đặt. Không tự tải: chỉ hiện dòng "Có bản mới", người dùng bấm mới tải. |
| Q8 | Thử tính năng tự cập nhật trước khi phát hành thế nào? | Thêm "kênh thử" `apk/test/latest.json`, chỉ bản thử đọc. Bản chính thức chỉ đọc `apk/latest.json`. |
| Q9 | Bản dựng đưa APK lên R2 bằng cách nào? | Qua cùng Worker của Việc 14 nhưng bằng một khóa riêng `APK_UPLOAD_KEY`, chỉ nằm trong GitHub Secrets và Worker, không đóng vào app. Lộ khóa trong app thì cũng không ghi được APK. |
| Q10 | Máy đang chạy 1.2 chưa có tính năng tự cập nhật. | Lần này cài tay bản 1.3 (như 1.2). Từ 1.3 trở đi app tự báo bản mới. |

### Q11 (ý anh 16/12/2026 khuya; **ANH ĐÃ DUYỆT** 16/12: dùng file **.zip**, kèm 3 chỉnh bên dưới. Q11 thay phần nhạc của Q5)

**Anh chốt cuối (thay các điểm 1, 6, 7 của phương án ban đầu bên dưới):**
- **File cloud là .zip** cùng dạng file Xuất sao lưu (có `data.json`) nhưng **không có thư mục nhạc**. Lý do: dùng lại mã tạo và đọc .zip sẵn có; một loại file cho cả cloud và Cài đặt (tải file cloud về rồi Nhập sao lưu ở Cài đặt cũng được). Không ảnh hưởng giao diện (không chỗ nào hiện đuôi file). Worker mở .zip kiểm có `data.json` đúng dạng; file tối đa 5 MB.
- **Chỉnh 1, chuông không bao giờ im (bắt buộc):** cài xong, đang Wi-Fi thì tự tải hết bài còn thiếu; dữ liệu di động thì hỏi trước (Q2). Màn Hôm nay báo "còn n bài chưa tải". Đến giờ mà bài chưa có file thì đánh "1 tiếng chuông" thay.
- **Chỉnh 2:** bản 1.3 **chưa tự xóa** nhạc trong `audio/own/` (tránh xóa nhầm); chỉ ghi dung lượng đang dùng. Tính chuyện dọn sau.
- **Danh sách 7 bản:** Worker giữ một file mục lục nhỏ (ngày giờ, tên máy đẩy, dung lượng, số chương trình, số bài nhạc). App chỉ đọc mục lục để hiện danh sách; chọn bản nào mới tải file bản đó.

Ý anh: chỉ ở **Quản trị** (sao lưu cloud): nhạc tự thêm đẩy lên lần lượt vào một thư mục riêng trong `audio/`; bản sao lưu cloud **chỉ là file dữ liệu, không kèm nhạc**; máy tải bản về chỉ tải file đó, nhạc (cả nhạc kho lẫn nhạc tự thêm) tải sau. **Cài đặt › Sao lưu và khôi phục giữ như cũ** (file .zip kèm nhạc tự thêm).

Phương án AI đề xuất:
1. ~~**Định dạng file cloud:** `.json`, nội dung đúng bằng `data.json` trong file .zip sao lưu hiện nay (cùng schema), thêm danh sách nhạc trên cloud. Tên: `VipassanaBell-cloud-<ngày-giờ>.json`. Lý do: chỉ vài chục KB; app dùng chung bộ đọc với Nhập sao lưu; Worker đọc và kiểm JSON dễ, khó gửi nhầm file rác. (Phương án khác: giữ .zip bỏ thư mục nhạc, hoặc đuôi riêng `.vbell`: không lợi gì thêm, Worker phải giải nén mới kiểm được.)~~ → anh chốt .zip.
2. **Thư mục nhạc tự thêm:** `audio/own/`. Mỗi file đặt tên theo mã băm nội dung (vd `audio/own/3f9a…c2.mp3`): cùng một file chỉ đẩy một lần dù đẩy nhiều bản hay từ nhiều máy; tên hiển thị vẫn nằm trong file dữ liệu. Không ghi vào `list.json` của kho (không hiện cho người khác).
3. **Thứ tự đẩy:** đẩy từng bài còn thiếu trước (có phần trăm, mất mạng thì lần sau đẩy tiếp các bài còn lại), **đẩy file dữ liệu sau cùng**. Như vậy bản nào hiện trong danh sách 7 bản thì nhạc của nó đã có đủ trên cloud.
4. **Giới hạn:** mỗi bài tối đa 100 MB (thay cho "100 MB mỗi lần" của Q5); file dữ liệu tối đa 1 MB.
5. **Máy nhận:** cài file dữ liệu (giữ các điều của Q5: sao lưu máy trước, giữ cài đặt riêng của máy, không đổi mật khẩu quản trị). Nhạc tự thêm chưa có thì hiện "Tải về" trong nhóm Tự thêm ở Cài đặt › Nhạc chuông, giống bài kho.
6. **An toàn tiếng chuông (đề xuất thêm):** cài xong mà còn bài chưa tải thì hỏi ngay "Còn n bài chưa có trên máy (x MB). Tải luôn?" (dữ liệu di động thì hỏi như Q2). Đến giờ chuông mà bài chưa có file thì đánh "1 tiếng chuông" thay, không im lặng; màn Hôm nay báo còn bài chưa tải.
7. ~~**Dọn cloud:** khi bản thứ 8 đẩy lên và bản cũ nhất bị xóa, Worker xóa luôn các bài trong `audio/own/` không còn bản nào trong 7 bản dùng.~~ → chỉnh 2: bản 1.3 chưa tự xóa.
8. **Lưu ý:** file trong `audio/own/` cũng công khai như kho (ai có đúng link mới tải được; tên là mã băm nên không đoán được).

### Quyết định sau rà soát mã (anh chốt 17/12/2026)

Sửa (Lần 9, xem `BAN-GIAO-v1.3.md`): mục 1, 2, 3, 4, 7 (cách 1), 8; mức 3: phần trăm tải, màn cài tự bật lại, nâng công cụ dựng, Bước 9 (T1); mật khẩu quản trị mặc định: anh tự đặt secret `ADMIN_DEFAULT_PASSWORD` theo hướng dẫn của AI.

Không sửa, giữ như hiện nay (lựa chọn của anh):
- **Mục 5:** file sao lưu ở Cài đặt không chứa nhạc tự thêm lấy từ cloud. Khôi phục xong thì app báo để tải các bài đó về từ cloud.
- **Mục 6, chọn (a):** cài từ cloud thay cả các công tắc Bật Mật khẩu, Nhớ mật khẩu 10 phút, Hiện Tạm tắt, Hiện Hướng dẫn theo máy đã đẩy lên.
- **Mức 3, bản sao lưu cloud tải được không cần khóa:** chấp nhận. Ai biết đường dẫn đều tải được bản sao lưu; chỉ đẩy lên mới cần khóa.

### Ủy quyền đến thu4 (anh gửi 17/12/2026, sau Lần 9; ĐÃ HẾT khi ra v1.3-thu4 cùng ngày)

Toàn quyền đến khi ra xong `v1.3-thu4` và gửi APK; xong thì hết quyền. Nguyên văn và tiến độ: `BAN-GIAO-v1.3.md` mục "Đang ở đâu". Gồm: đẩy và làm xanh Lần 9; kiểm dung lượng R2 rồi đưa Worker mới lên (nâng trần 4 GB nếu `audio/own/` quá 1,5 GB: 17/12 là 0 MB nên giữ 2 GB); **mục 7 bổ sung** (thay "Không thêm cảnh báo ở màn sửa chuông"): dấu ⚠ chuông đè giờ ở màn chương trình và Hôm nay, hộp "Sửa giờ" / "Vẫn lưu" khi Lưu, vẫn giữ cách 1; dựng thu4.

## 5. Thứ tự làm

Mỗi bước có điều kiện "xong khi". AI đánh dấu [x] ngay khi xong để AI sau biết đang ở đâu. Mỗi bước có mã là một lần đẩy riêng.

**Tiến độ (17/12/2026, sau bản thử v1.3-thu3):**
- [x] Bước 0–4: xong, bản thử `v1.3-thu1`.
- [x] Bước 5: Worker `vipassana-bell-api` chạy thật (Lần 5).
- [x] Bước 6: sao lưu trên cloud trong Quản trị (Lần 6).
- [x] Bước 7: tự cập nhật, workflow đưa APK lên kênh cập nhật (Lần 7); bản thử `v1.3-thu2` (versionCode 134) rồi `v1.3-thu3` (135) trên kênh thử. **Còn chờ:** anh cập nhật thật thu2 → thu3 trên máy.
- [~] Bước 8: lời hướng dẫn VI và EN đã soạn và vào app (Lần 8, trong thu3), nút ? trỏ đúng mục. **Còn chờ:** anh soát lời; ảnh minh họa mới; sửa `thong-bao-va-ghi-chu`, `dan-trang` cho 1.3 (QT-16).
- [ ] Bước 9: việc tồn T1.
- [ ] Bước 10: phát hành 1.3.

### Bước 0: chuẩn bị (chưa có mã)
- [x] Anh chốt Q1–Q10 (16/12 khuya).
- [x] Anh nói làm (16/12 khuya: toàn quyền đến bản thử v1.3-thu1).
- [x] Tạo nhánh `ban-1.3` (từ đầu nhánh `ban-1.2`, gồm mã v1.2). Chép tài liệu từ nhánh `ke-hoach-1.3` vào `ban-giao/ban-1.3/`. Tạo `ban-giao/BAN-GIAO-v1.3.md` (mục "Đang ở đâu" và "Lần N" như bản 1.2).
- [x] Kiểm tra connector Cloudflare còn dùng được (đọc, ghi được `list.json`). Đọc lại `audio/list.json` trên R2.
- Xong khi: anh chốt xong, nhánh có tài liệu, Kiểm thử xanh.

### Bước 1: mockup (anh duyệt trước khi viết mã)
- M1. Màn Nhạc chuông chia nhóm: bài đã tải và chưa tải (nút tải, dung lượng), đang tải (phần trăm, Hủy), dòng tổng dung lượng đã tải.
- M2. Ô chọn nhạc ở màn Thêm/Sửa chuông chia nhóm; bài chưa tải thì có chữ "Tải về".
- M3. Hộp hỏi khi tải bằng dữ liệu di động; hộp báo hết chỗ trống.
- M4. Quản trị, khối "Sao lưu" (anh dặn 16/12 khuya): Đẩy bản sao lưu lên cloud; Lấy bản sao lưu từ cloud về (danh sách tối đa 7 bản có ngày giờ, chọn để cài); hộp xác nhận; báo lỗi mạng và file quá 100 MB.
  - **Anh chốt 16/12/2026: giữ dòng "Các bản tự sao lưu"**, đặt dưới 2 dòng cloud, đổi tên "Các bản tự sao lưu trên máy này"; chữ mờ: "Máy tự lưu một bản trước mỗi lần cài từ cloud. Cài nhầm thì mở đây để quay lại." (sửa QT-16 trong ghi chú khi làm Bước 8).
- M5. Cài đặt, dòng "Có bản mới · Cập nhật"; màn tải bản mới; hộp nhắc cho phép "Cài ứng dụng không rõ nguồn gốc".
- M1–M3 AI vẽ theo ủy quyền thu1 (`mockup-v1.3/kho-am-thanh.html`); M4–M5 AI vẽ theo ủy quyền thu2 (`mockup-v1.3/sao-luu-cloud-cap-nhat.html`). Anh soát trên bản thử.

### Bước 2: dữ liệu (một lần đẩy)
- Room v6 → v7: bảng Ringtone thêm `groupId` và `remoteKey` (bài kho, có thể trống). Migration giữ nguyên dữ liệu cũ: nhạc có sẵn vào nhóm Chuông, nhạc tự thêm vào nhóm Tự thêm.
- Sao lưu schema 7 theo Q1. File sao lưu cũ (schema 6) vẫn nhập được.
- Test: `MigrationTest` (DB v6 mở được ở v7, dữ liệu còn đủ); test sao lưu không chép bài kho; test nhập sao lưu cũ.
- Xong khi: Kiểm thử xanh.

### Bước 3: phần tải kho âm thanh (một lần đẩy)
- Thêm quyền INTERNET và ACCESS_NETWORK_STATE.
- Đọc `list.json` (lưu bản tạm để mở app không mạng vẫn thấy danh sách); link chính rồi link dự phòng.
- Tải bằng WorkManager để rời màn hình vẫn tải tiếp, tải tiếp từ chỗ dở (Range). Kiểm tra đủ `size_bytes`, chỉ lưu vào bộ nhớ riêng của app khi đã đủ. Lấy thời lượng bằng cách đọc file như nhạc tự thêm hiện nay.
- Không thêm thư viện mạng mới cho app: dùng HttpURLConnection. Test dùng máy chủ giả MockWebServer: tải đủ, link chính lỗi thì chuyển link dự phòng, tải dở rồi tiếp, thiếu byte thì báo lỗi và không lưu.
- Xong khi: Kiểm thử xanh.

### Bước 4: giao diện kho và nhóm (một lần đẩy) → bản thử thu1
- Làm M1, M2, M3. Nhóm trống thì ẩn. Xóa bài kho đã tải thì chuông đang dùng bài đó báo như khi xóa nhạc hiện nay.
- Test giao diện cho từng màn. Hỏi anh, dựng `v1.3-thu1`, anh thử tải vài bài trên máy thật.
- Xong khi: anh soát thu1.

### Bước 5: Worker trên Cloudflare (một lần đẩy)
- Mã Worker để trong kho (`cloudflare/worker/`) kèm test.
- Worker chỉ cho các việc sau:
  - (theo Q11) kiểm một bài nhạc tự thêm đã có chưa và `PUT` bài vào `audio/own/<mã băm>.<đuôi>` (cần `DEFAULT_PROGRAM_UPLOAD_KEY`, tối đa 100 MB mỗi bài, kiểm mã băm khớp nội dung);
  - `PUT` bản sao lưu mới (.zip không kèm nhạc) vào `default-program/` (cần `DEFAULT_PROGRAM_UPLOAD_KEY`), mở .zip kiểm `data.json`, tối đa 5 MB, từ chối nếu bài `audio/own/` nào bản đó dùng chưa có trên R2;
  - ghi mục lục các bản (ngày giờ, tên máy, dung lượng, số chương trình, số bài); tự xóa bản cũ nhất khi quá 7 (không xóa nhạc, Q11 chỉnh 2);
  - `PUT` APK và `latest.json` vào `apk/` (cần `APK_UPLOAD_KEY`, Q9).
  - Mọi đường khác bị từ chối. Tải về vẫn đọc công khai như âm thanh.
- Khóa: anh bảo AI tạo (16/12). AI gửi file khóa cho anh, anh dán vào GitHub Secrets; Worker chỉ giữ mã băm (xem Bước 5 ở mục 7). Không hỏi khóa qua chat.
- AI dùng connector triển khai Worker (17/12 anh đã ủy quyền, không cần hỏi lại đến thu2). Worker tên `vipassana-bell-api`, tên miền `api.nguyenanhviet.ap.vn`.
- Xong khi: test Worker xanh, gọi thử từ máy dựng GitHub được.

### Bước 6: Sao lưu trên cloud trong app (một lần đẩy)
- Workflow đưa `DEFAULT_PROGRAM_UPLOAD_KEY` vào BuildConfig lúc dựng (như `ADMIN_DEFAULT_PASSWORD`). Không ghi khóa vào mã nguồn.
- Làm M4 theo Q5 và Q11. Dùng lại mã Xuất/Nhập sao lưu (thêm tùy chọn không kèm nhạc), thêm phần giữ cài đặt riêng của máy. Đẩy: từng bài nhạc tự thêm còn thiếu trước (có phần trăm, đẩy tiếp được), file .zip sau cùng. Cài: chỉ tải file .zip; nhạc tự thêm thành bài có nút Tải về trong nhóm Tự thêm; chỉnh 1 của Q11 (tự tải khi Wi-Fi, báo ở Hôm nay, chuông thay khi thiếu bài). Test bằng máy chủ giả: đẩy lên, đẩy tiếp khi mất mạng, danh sách 7 bản, cài bản chọn, có sao lưu trước khi cài, cài đặt riêng giữ nguyên, bài quá 100 MB thì báo, bài thiếu file thì đánh chuông thay.
- Xong khi: Kiểm thử xanh.

### Bước 7: tự cập nhật (một lần đẩy) → bản thử thu2
- Workflow "Dựng APK": bản chính thức đưa APK và `apk/latest.json` (số phiên bản, versionCode, ghi chú, SHA-256, kích thước) lên R2 qua Worker. Bản thử đưa vào kênh thử `apk/test/` (Q8).
- App theo Q7: so versionCode, tải APK vào bộ nhớ riêng, kiểm tra SHA-256, mở màn cài qua FileProvider. Thêm quyền REQUEST_INSTALL_PACKAGES. Lần đầu dẫn người dùng tới chỗ cho phép.
- Test: so phiên bản; sai SHA-256 thì không mở màn cài; workflow có bước kiểm tra `latest.json` đúng dạng.
- Dựng `v1.3-thu2` (trong ủy quyền 17/12). Sau đó hỏi anh mới dựng `v1.3-thu3` để anh thử cập nhật thật từ thu2 lên thu3 qua kênh thử.
- Xong khi: anh cập nhật được trên máy thật.

### Bước 8: hướng dẫn và ảnh (một lần đẩy)
- Thêm mục mới vào Hướng dẫn sử dụng: kho âm thanh và nhóm, cập nhật app.
- Thêm mục mới vào Hướng dẫn quản trị: Sao lưu trên cloud.
- Soạn tiếng Việt, anh duyệt; dịch tiếng Anh, anh duyệt. Ảnh chụp tự động như 1.2. Nút ? trỏ đúng mục (test `everyHelpLinkPointsToTheRightSection`).
- Xong khi: Kiểm thử xanh, anh soát bản thử kế tiếp.

### Bước 9: việc tồn T1 (Lần 9: đã tìm ra nguyên nhân và sửa, chờ đẩy)
- Tìm nguyên nhân lỗi hiếm ở màn Hôm nay. **17/12:** do dữ liệu ghi vào màn ở luồng phụ khi chạy test; sửa bằng `UiMain`, test `LuongChinhTest`.
- Nếu test chụp ảnh lại treo thì đề xuất tách các lớp chụp ảnh sang bước riêng (hỏi anh trước).

### Bước 10: phát hành 1.3 (chỉ khi anh soát xong và đồng ý)
- Ghi chú phát hành đưa anh duyệt. Dựng `phien_ban=1.3`, `ban_thu=false`.
- Xem release `v1.3` là Latest, có APK, và `apk/latest.json` trên R2 đúng bản 1.3.

### Ủy quyền đến thu5 (anh gửi 17/12/2026, sau khi duyệt bản chữ mới; ĐÃ HẾT sau bản thử `v1.3-thu5`)

Toàn quyền duyệt mọi việc để ra bản thử `v1.3-thu5`, gửi APK và đẩy bàn giao lên GitHub; xong thì hết quyền. Nguyên văn và tiến độ: `BAN-GIAO-v1.3.md` mục "Đang ở đâu". Gồm (Lần 11): sửa chữ theo `de-xuat-ngon-ngu-v1.3.md` (A–G); 3 việc giao diện theo `tong-hop-chinh-sua-ban-tiep-theo.md` (Tạm tắt chuông và ⓘ Tìm hiểu vào menu ⋮ của màn hình "Hôm nay"; Kênh phát qua tai nghe và Đánh thức loa Bluetooth ra Cài đặt › Loa và tai nghe, ô sổ xuống, mờ khi tắt Tắt loa ngoài, không cần mật khẩu; ô chọn nhạc giới hạn chiều cao, cuộn tới bài đang chọn); không nhắc Quản trị ngoài màn Quản trị; sửa hướng dẫn; mockup M7 AI tự duyệt.

### Ủy quyền đến bản 1.3 chính thức (anh gửi 18/12/2026, sau bản rà soát thu5; ĐANG CHẠY)

Toàn quyền duyệt mọi việc để sửa hết các mục trong `ra-soat-v1.3-thu5.md` (A1–A3, B1–B8, C1–C6, D1–D2; C7 để sau), thêm nút hủy khi đang tạm tắt chuông, bỏ mật khẩu khi tải nhạc từ kho, rồi dựng **bản 1.3 chính thức** (phien_ban=1.3), gửi APK và đẩy bàn giao; xong thì hết quyền. Nguyên văn và tiến độ: `BAN-GIAO-v1.3.md` mục "Đang ở đâu". Mockup M8 AI tự duyệt.

## 6. Rủi ro và cách xử lý

1. **Sao lưu phình 2 GB:** xử lý theo Q1.
2. **Hết chỗ trống trên máy:** kiểm tra chỗ trống trước khi tải; hiện tổng dung lượng đã tải để xóa bớt.
3. **r2.dev bị giới hạn tốc độ:** dùng link chính; r2.dev chỉ để dự phòng.
4. **Tên miền hết hạn 16-12-2027:** link chính chết thì app tự chuyển sang link dự phòng. Anh nên đặt nhắc gia hạn.
5. **Khóa Worker trong app bị bóc:** người lấy được chỉ đẩy được một bản sao lưu sai lên cloud; lấy lại từ 7 bản. Không ghi được âm thanh hay APK (Q9). Đổi khóa thì dựng APK mới.
6. **Cập nhật cài sai file:** kiểm tra SHA-256 và cùng khóa ký. Android cũng từ chối cài đè APK khác khóa.
7. **Play Protect cảnh báo khi cài APK ngoài cửa hàng:** ghi vào hướng dẫn cách bấm "Vẫn cài".
8. **Kiểm thử không vào được R2 thật:** mọi test dùng máy chủ giả. Thử thật trên bản thử.
9. **Maven trả 429 khi Kiểm thử:** chạy lại job lỗi một lần như 1.2.
10. **Chi phí Cloudflare:** gói miễn phí đủ dùng (10 GB lưu, tải về miễn phí). Anh nên bật cảnh báo chi phí trên Cloudflare và đổi mật khẩu Cloudflare (đã lộ trong một ảnh chụp, theo file bàn giao R2).

## 7. Việc anh cần tự làm (AI hướng dẫn từng bước khi tới bước đó)

- Bước 0: chốt Q1–Q10; nếu dùng tài khoản Claude khác thì kết nối lại connector Cloudflare.
- Bước 5: đặt 2 khóa `DEFAULT_PROGRAM_UPLOAD_KEY`, `APK_UPLOAD_KEY`, thêm vào Worker và GitHub Secrets.
  - 16/12/2026: anh bảo AI tự tạo khóa. Phiên AI không ghi được GitHub Secrets (proxy chặn), nên AI tạo 2 khóa ngẫu nhiên (32 byte) vào một file gửi anh. Giá trị khóa không đi qua cuộc trò chuyện. Anh tự dán 2 khóa vào GitHub Secrets.
  - Worker **không giữ khóa thật**, chỉ giữ SHA-256 của khóa và so mã băm của khóa nhận được (so kiểu hằng thời gian). Mã băm không lộ khóa, ghi ở đây được:
    - `DEFAULT_PROGRAM_UPLOAD_KEY` sha256 = `13650bca0a69bf6b4cae031ad0f48ed387a6c77b32a90b477abdab7b3795ad45`
    - `APK_UPLOAD_KEY` sha256 = `cd91cf9e453853cf80cc80613cc9f74d3bc0edc032a1d390803f6b6aa7de5e6a`
  - Mất khóa thì tạo cặp mới, thay ở GitHub Secrets và thay mã băm ở Worker; app dựng sau đó dùng khóa mới.
- Bước 4, 7: cài và soát bản thử trên máy thật.
- Ngoài kế hoạch: gia hạn tên miền trước 16-12-2027; bật cảnh báo chi phí Cloudflare.

## 8. Giữ việc khi hết token giữa chừng

- Kế hoạch này và `BAN-GIAO-v1.3.md` là nơi ghi tiến độ. AI đánh dấu [x] ngay sau mỗi bước.
- Mỗi lần đẩy ghi "Đang ở đâu" và một mục "Lần N": đã làm gì, Kiểm thử ra sao, việc tiếp theo.
- AI sau đọc `BAN-GIAO-v1.3.md` mục "Đang ở đâu", rồi làm tiếp từ ô [ ] đầu tiên của mục 5.
