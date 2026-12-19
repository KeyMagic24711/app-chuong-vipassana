# Bàn giao bản 1.3 (nhánh `ban-1.3`)

Kế hoạch: `ban-giao/KE-HOACH-v1.3.md` (mọi bước, câu hỏi Q1–Q11 anh đã chốt, rủi ro). Mockup: `ban-giao/mockup-v1.3/`. Tài liệu kho R2: `ban-giao/ban-1.3/` (`KET-NOI-CLOUDFLARE.md`, `list.json` bản đang ở trên R2, kế hoạch ghép cũ). Quy tắc: như bản 1.2 (xem mục 1 của kế hoạch).

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 19/12/2026, ĐÃ XONG BẢN 1.3, HẾT ỦY QUYỀN)

**ĐÃ XONG (ghi 19/12/2026):** bản 1.3 chính thức đã phát hành (release `v1.3`, Latest), ủy quyền bên dưới đã hết. Bản tiếp theo là 1.3.1, theo dõi ở `ban-giao/BAN-GIAO-v1.3.1.md` trên nhánh `ban-1.3.1`. Phần dưới giữ nguyên để tra cứu.

**(Đã hết) ỦY QUYỀN ĐẾN BẢN 1.3 CHÍNH THỨC** (anh gửi 18/12/2026, sau bản rà soát `ban-giao/ra-soat-v1.3-thu5.md`). AI tự duyệt mọi việc (mockup, câu chữ, đẩy mã, dựng bản) để sửa hết các mục rà soát, dựng **bản 1.3 chính thức** (phien_ban=1.3, không ban_thu), gửi APK cho anh và đẩy bàn giao. Xong thì hết quyền. Các quy tắc cũ vẫn giữ (danh sách "VẪN GIỮ NGUYÊN CÁC QUY TẮC" ở ủy quyền thu4 bên dưới). Câu lệnh tiếp quản: `ban-giao/LENH-TIEP-TUC.md`.

**Nguyên văn ủy quyền 1.3 chính thức (anh gửi 18/12/2026):**

```
đang tạm ắt chung sẽ có nít hay gì đó để hủy nhé.

bỏ MK ải nahcj từ kho.

OK toàn quyeent=f duteej hết để cho ra bản cuối cùng sau khi sảu những cái này thì nó là bản cuối cùng chính thức.

ỦY quỳn đén khi ra fiel apk và bàn giao thong tin lên github xongnhes
```

Hiểu là: (1) khi đang tạm tắt chuông phải có nút hủy tạm tắt dễ thấy; (2) bỏ mật khẩu khi tải nhạc từ kho âm thanh (mục C6); (3) anh duyệt hết các mục trong bản rà soát (A1–A3, B1–B8, C1–C6, D1–D2), sửa xong thì dựng bản 1.3 chính thức; (4) ủy quyền đến khi ra file APK và đẩy bàn giao lên GitHub. C7 (máy yếu tắt app ngầm khi chọn file) bản rà soát đề xuất để sau nên không làm.

**Kế hoạch đến 1.3 chính thức (ô [ ] đầu tiên là việc tiếp theo):**
- [x] Ghi ủy quyền.
- [x] Mockup M8 `ban-giao/mockup-v1.3/ra-soat-thu5.html` (+ ảnh `.png`): M8a menu ⋮ khi đang tạm tắt, M8b nút trên thông báo, M8c dòng Đang xem, M8d thẻ khóa đang chạy, M8e Kế tiếp ngày mai, M8f hộp Chưa lưu và hộp Nhập file. AI tự duyệt theo ủy quyền.
- [x] Sửa A1–A3 + test (Lần 12).
- [x] Sửa B1–B8, C1–C6, D1–D2, nút hủy tạm tắt + test (Lần 12).
- [x] Sửa Hướng dẫn sử dụng và quản trị (VI + EN) theo câu mới, chép sang `ban-giao/huong-dan/`.
- [x] Đẩy Lần 12, Kiểm thử xanh cả 3 job (Lần 12d, run 50220948611).
- [x] Dựng `v1.3` (phien_ban=1.3, ban_thu=false): workflow Dựng APK run 50222156100 thành công; release `v1.3` là Latest, có `VipassanaBell-1.3.apk` (18/12/2026 04:10 UTC). Phần kiểm APK (versionCode, chứng chỉ, SHA-256) không có ghi chép trong kho.
- [x] Ghi kết quả, đẩy bàn giao: các dòng trên ghi bổ sung ngày 19/12/2026 từ GitHub (lượt làm trước hết token trước khi ghi). **Hết ủy quyền.** Việc tiếp theo chuyển sang bản 1.3.1: `ban-giao/BAN-GIAO-v1.3.1.md` trên nhánh `ban-1.3.1`.

## Lần 12, 18/12/2026: sửa theo bản rà soát thu5 (theo ủy quyền đến bản 1.3 chính thức)

Bản rà soát: `ban-giao/ra-soat-v1.3-thu5.md`. Mockup M8: `ban-giao/mockup-v1.3/ra-soat-thu5.html`. Test mới: `RaSoatThu5Test.kt` (và một test trong `KhoAmThanhTest.kt`). Không đổi cấu trúc dữ liệu (không cần migration Room).

- **Nút hủy tạm tắt (anh dặn):** đang tạm tắt thì dòng đầu menu ⋮ ở Hôm nay là **Bật lại chuông** (kèm "Đang tạm tắt đến …"); thông báo chuông kế tiếp có nút **Bật lại chuông** (mở Hôm nay, hỏi lại rồi bật); thẻ "Đang tạm tắt … · Bật lại" giữ như cũ. Mật khẩu như Tạm tắt.
- **A1, B1:** xem ngày khác ở Hôm nay (Chế độ mặc định) thì sửa, thêm, xóa, bật/tắt ghi vào chương trình gốc, kể cả khi hôm nay đã sửa riêng (trước đây ghi vào bản riêng của hôm nay rồi mất qua đêm). Dòng Đang xem thêm "Sửa ở đây đổi luôn chương trình gốc."; hộp xóa ghi rõ. Khóa đang chạy: như cũ, chỉ đổi khóa đang chạy. Lời ⓘ của menu ⋮ thêm một dòng.
- **A2:** hộp "Chưa lưu thay đổi" khi bấm Quay lại ở màn sửa chuông: 3 nút **Ở lại · Không lưu · Lưu**, câu "… trước khi thoát?" (bỏ nút "Hủy" dễ nhầm).
- **A3:** **Nhập từ file** và **Khôi phục bản tự sao lưu** giữ một bản dữ liệu đang có trong bộ nhớ riêng của app trước khi thay (như cài từ cloud; chung giới hạn 3 bản; tên đuôi `-khoiphuc.zip`, danh sách ghi "Trước khi khôi phục"); không giữ được thì không nhập. Khôi phục bản cũ nhất không bị dọn mất giữa chừng.
- **B2, C5:** màn chương trình của khóa đang chạy có thẻ "Khóa đang chạy (Ngày N) dùng bản riêng của khóa…" và nút **Áp dụng cho khóa đang chạy** (chép các ngày từ ngày mai, hỏi lại; mật khẩu như Sửa chuông trên màn hình "Hôm nay"; ghi Lịch sử). Màn một ngày của chương trình đó có thẻ (không nút). Nhãn **Đang chạy** ở danh sách Chương trình chuông và ở ngày đang chạy.
- **B3, B4:** câu "không sửa hay xóa được" đổi thành "không xóa hay tắt Dùng cho khóa thiền được"; hộp xóa chương trình nói tới Hoàn tác.
- **B5:** Dừng khóa có thanh Hoàn tác (khóa chạy tiếp như trước, bỏ dòng Lịch sử "đã dừng").
- **B6:** chuông đã qua trên Hôm nay tính theo giờ bắt đầu kêu thật (chuông "Kết thúc lúc").
- **B7:** thông báo khi chưa có thiết bị: "Chưa có tai nghe hay loa Bluetooth. Chuông sẽ kêu ở loa điện thoại."; dòng loa tự viết lại khi cắm, rút, nối, ngắt (lúc app còn trong bộ nhớ).
- **B8:** Tạm tắt "Đến hết ngày" ghi "Bật lại lúc … ngày mai".
- **C1:** hết chuông hôm nay thì thẻ Kế tiếp ghi "Kế tiếp ngày mai 04:00 · …" (xa hơn thì ghi ngày/tháng).
- **C2:** tên tự đặt "Chuông 05:30" đi theo giờ: mở chuông thì ô Tên để trống; việc dọn hằng ngày sửa tên tự đặt đã lệch giờ.
- **C3:** sắp có chuông trong 10 phút thì hỏi lại trước khi mở màn cài bản cập nhật.
- **C4:** xóa ngày có Hoàn tác; xóa chuông ở màn chương trình cũng có Hoàn tác (đồng bộ).
- **C6 (anh chốt):** tải bài từ kho âm thanh không cần mật khẩu; Quản trị ghi rõ ở mục "Thêm, sửa nhạc chuông".
- **D1:** EN "Opening day" đổi thành "Course start day" (sát nghĩa "Ngày bắt đầu khóa" của bản VI; bản rà soát đề xuất "Arrival day" nhưng "arrival day" đã dùng cho "ngày nhập khóa"). **C7** để sau như đề xuất.
- Hướng dẫn sử dụng và quản trị (VI + EN) sửa theo các mục trên, chép sang `ban-giao/huong-dan/`.
- Kiểm thử `13196d1` (run 50217427857): **đỏ** job "Dựng, lint, unit test", 3 test lỗi (416 test khác đạt; máy ảo và Worker xanh):
  - `RaSoatThu5Test` không chạy được: 2 test viết `= runBlocking { … }` kết thúc bằng giá trị khác Unit (JUnit đòi hàm trả về void). Sửa: `runBlocking<Unit>`.
  - `HelpTest.helpOpensAndCloses` đếm 15 nút ? ở Quản trị, nay là 16 vì mục "Thêm, sửa nhạc chuông" có thêm nút ? theo C6 (đúng ý). Sửa số trong test, ghi lý do.
  - `UpdaterTest.installerOpensOnlyOnceAndDoesNotSayAnh`: C3 làm hộp xin quyền cài hiện chậm (xem chuông kế tiếp trước). Sửa mã: chưa được phép cài thì hiện hộp xin quyền ngay (chưa cài gì); đã được phép thì xem chuông rồi mới mở màn cài; quay lại từ chỗ cho phép cũng xem chuông. Thêm test `UpdaterTest.warnsWhenABellIsComingUp` (hộp "Sắp có chuông", Vẫn cài mới mở màn cài).
- Kiểm thử `db01aaa` (Lần 12b, run 50219132799): **đỏ** job unit do lỗi biên dịch test: lệnh thay `runBlocking` → `runBlocking<Unit>` lỡ đổi cả 5 chỗ `val x = runBlocking { … }` cần giá trị. Máy ảo và Worker xanh. Sửa ở Lần 12c: chỉ giữ `<Unit>` ở dòng khai báo test.
- Kiểm thử `7557937` (Lần 12c, run 50219841407): **đỏ** job unit, 2 test mới lỗi (439 test khác đạt, kể cả các test sửa ở 12b; máy ảo và Worker xanh): `RaSoatThu5Test.scheduledProgramSaysOnlyDeleteIsBlocked` và `deleteProgramMentionsUndo` chờ hộp sau khi chọn Xóa chương trình bằng `waitUntil`, mà việc kiểm lịch chạy qua cơ sở dữ liệu rồi về luồng chính, Robolectric chỉ chạy luồng chính khi test gọi `waitForIdle`. Sửa ở Lần 12d: chờ bằng vòng `waitForIdle` (như `DeGioTest`, `LoaTaiNgheTest`), bấm mục menu bằng thao tác ngữ nghĩa.
- Kiểm thử `9b5dabb` (Lần 12d, run 50220948611, 18/12/2026 03:56 UTC): **xanh** cả 3 job. Đây là mã của tag `v1.3` (ghi bổ sung 19/12/2026).

## Lịch sử thu5 (ủy quyền thu5 đã hết)

**Nguyên văn ủy quyền thu5 (anh gửi 17/12/2026, sau khi duyệt bản chữ mới và tổng hợp chỉnh sửa):**

```
OK tôi toàn quyền phê duyệt tát cả tác vụ để bạn tạo đưojc file APK thưt iếp theo và bàn giao tiếp độ lên githun xong
```

Hiểu là: AI tự duyệt mọi việc (kể cả mockup M7 cho các thay đổi giao diện, đẩy mã, dựng bản thử) để ra bản thử tiếp theo `1.3-thu5`, gửi APK cho anh và đẩy bàn giao tiến độ lên GitHub. Các quy tắc cũ vẫn giữ (danh sách "VẪN GIỮ NGUYÊN CÁC QUY TẮC" ở ủy quyền thu4 bên dưới).

**Nội dung Lần 11** (anh đã duyệt từng ý trong chat):
- Bản chữ mới: `ban-giao/de-xuat-ngon-ngu-v1.3.md` (mục A–G, ★ là chỗ đổi theo góp ý).
- Tổng hợp chỉnh sửa: `ban-giao/tong-hop-chinh-sua-ban-tiep-theo.md` (3 việc giao diện, quy tắc không nhắc Quản trị, danh sách hướng dẫn cần sửa). Ghi góp ý theo thứ tự: `ban-giao/gop-y-ngon-ngu-v1.3.md`.

**Kế hoạch đến thu5 (ô [ ] đầu tiên là việc tiếp theo):**
- [x] Ghi ủy quyền thu5.
- [x] Mockup M7 `ban-giao/mockup-v1.3/menu-loa-chon-nhac.html` (menu ⋮ Hôm nay, Cài đặt › Loa và tai nghe, ô chọn nhạc), AI tự duyệt theo ủy quyền.
- [x] Sửa chữ theo bản chữ mới (VI + EN), sửa test theo câu mới.
- [x] 3 việc giao diện + test.
- [x] Sửa Hướng dẫn sử dụng và quản trị (VI + EN), chép sang `ban-giao/huong-dan/`.
- [x] Đẩy Lần 11, Kiểm thử xanh cả 3 job (run 50134301110, `1fb05a0`).
- [x] Dựng `v1.3-thu5` (phien_ban=1.3-thu5, ban_thu=true), kiểm APK (versionCode tăng, cùng chứng chỉ, SHA-256 khớp latest.json, kênh thử ra bản mới), gửi APK cho anh.
- [x] Ghi kết quả, đẩy bàn giao. Hết ủy quyền.

## Lần 11, 17/12/2026: bản chữ mới và 3 việc giao diện (theo ủy quyền đến thu5)

Mã và tài liệu (chưa dựng bản thử khi đẩy):
- **Bản chữ mới** (`ban-giao/de-xuat-ngon-ngu-v1.3.md`, mục A–G) áp vào toàn app, VI và EN: "ngày khai giảng" thành "Ngày 0"/"ngày nhập khóa" (EN "arrival day"); "Hôm nay" chỉ dùng cho tên màn hình (viết `màn hình "Hôm nay"`), nghĩa ngày thì "trong ngày", "ngày hiện tại", "ngày mai"; kiểu nhạc "Một bài / Đổi theo ngày / Kết hợp nhiều phần"; "Chuông trùng giờ" thay "Chuông đè giờ"; "Tạo bản sao" thay "Nhân bản"; "Tải lên / Tải … từ cloud" thay "Đẩy / Lấy về"; "Yêu cầu mật khẩu" thay "Bật Mật khẩu"; "Khắc phục" thay "Sửa ngay"; "Đã dừng" thay "Dừng tay"; "Khóa 10 ngày" (dữ liệu cũ "Khoá 10 ngày" vẫn hiện "10-day course" khi chọn tiếng Anh).
- **Không nhắc Quản trị** ngoài màn Quản trị và Hướng dẫn quản trị: "mật khẩu quản trị" thành "mật khẩu"; bỏ câu chỉ sang Hướng dẫn quản trị trong Hướng dẫn sử dụng.
- **Việc giao diện 1 (mockup M7a):** Tạm tắt chuông nằm đầu menu ⋮ của màn hình "Hôm nay"; cuối menu có "ⓘ Tìm hiểu về sửa chuông trong ngày". Bỏ mục Tạm tắt ở menu ☰ và công tắc "Hiện Tạm tắt chuông ở menu" ở Quản trị. Thao tác "Tạm tắt chuông và bật lại" vẫn có trong danh sách cần mật khẩu. Cờ `showPause` vẫn giữ trong cài đặt và file sao lưu (bản cũ đọc được), chỉ không dùng nữa.
- **Việc giao diện 2 (mockup M7b, M7c):** "Kênh phát qua tai nghe" (Kênh nhạc / Kênh báo thức) và "Đánh thức loa Bluetooth" (Tắt / 0,5 / 1 / 2 giây) chuyển từ Quản trị ra Cài đặt › Loa và tai nghe, ngay dưới Tắt loa ngoài, thụt vào, có nút ? và ô sổ xuống. Tắt loa ngoài đang tắt thì hai dòng mờ, không bấm được, có dòng "Chỉ dùng khi bật Tắt loa ngoài.". Không hỏi mật khẩu (anh chốt: cài đặt chỉ của app, không ảnh hưởng lịch chuông thì không đặt mật khẩu).
- **Việc giao diện 3 (mockup M7d):** ô chọn nhạc (chọn nhạc chuông và "+ Thêm bài nối tiếp") cao tối đa nửa màn hình, kéo để chọn, mở ra tự cuộn tới bài đang chọn; bài đang chọn tô nền và chữ đậm.
- **Hướng dẫn:** sửa cả 4 file (VI, EN) theo bản chữ mới; Hướng dẫn quản trị bỏ mục 4 "Kênh phát và loa Bluetooth" (nay 5 mục: 1 Màn hình chính, 2 Vào Quản trị và mật khẩu, 3 Các công tắc ở menu, 4 Các bản tự sao lưu, 5 Sao lưu trên cloud); Hướng dẫn sử dụng mục 6 thêm 2 dòng mới, mục 2 thêm Tạm tắt và Tìm hiểu ở menu ⋮, mục 5 thêm ô chọn nhạc nửa màn hình. Chép nguyên văn sang `ban-giao/huong-dan/*-v1.3*.md`.
- **Test:** sửa các test theo câu mới (HelpTest, GuideTest, HomeModeTest, CloudTest, LockUiTest, SuaGiaoDienTest, RememberPasswordTest, ScheduleListTest, ThemChuongTest, EditTimeTest, GioBatDauTest, DeGioTest, ExtEditorUiTest, TrungGiayTest, CourseFlowTest, SoSanhTest, UiFlowTest); test mới: `LockUiTest.todayMenuHasPauseAndAbout`, `LockUiTest.adminNoLongerHasPauseChannelOrWake`, `LoaTaiNgheTest` (2 dòng mờ khi tắt Tắt loa ngoài, chọn được và không hỏi mật khẩu khi bật, ô chọn nhạc nửa màn hình và tự cuộn tới bài đang chọn), `UiFlowTest.pauseNeverInDrawer` (máy ảo: menu ☰ không có Tạm tắt kể cả khi cờ cũ bật; luồng Tạm tắt đi qua menu ⋮).

Các lần chạy Kiểm thử (ghi đủ, kể cả đỏ):
- Run 49978837207 (550ad90, đẩy tài liệu cuối thu4): job "Dựng, lint, unit test" ĐỎ do Maven Central trả 429 (Too Many Requests) khi tải thư viện test; không do mã. Hai job kia xanh.
- Run 50129299144 (b62a811, Lần 11): lần 1 và lần 2 job unit test ĐỎ cùng lỗi 429; lần 3 tải được thư viện thì lộ lỗi biên dịch thật ở test mới `LoaTaiNgheTest` (`DpRect.height` thiếu import) → sửa bằng `bottom - top`, đẩy lại. Máy ảo và Worker xanh cả 3 lần.
- Run 50132686266 (5ef72f7): máy ảo, Worker xanh; unit test ĐỎ 4/417 do test chưa khớp bản mới: ExtEditorUiTest (kiểu "Một bài" giờ có 3 chỗ), GioBatDauTest (câu "Dời đến … kéo sang ngày hôm sau"), GuideTest (link `guide = 6` của 2 dòng mới viết theo tên), LoaTaiNgheTest (dòng phụ thụt ngang chữ tiêu đề như mockup, không thụt sâu hơn). Sửa test và cách gọi, đẩy lại.
- Run 50134301110 (`1fb05a0`): **xanh cả 3 job** (417 test unit).

## Bản thử v1.3-thu5, 17/12/2026 (theo ủy quyền đến thu5)

- Dựng APK run 50135888628 (run_number 37, từ `1fb05a0`, phien_ban=1.3-thu5, ban_thu=true): lần 1 và lần 2 ĐỎ do Maven Central trả 429 khi tải thư viện Robolectric (bước chụp ảnh hướng dẫn), không do mã; lần 3 thành công. Release `v1.3-thu5` pre-release; Latest vẫn `v1.2`. File `VipassanaBell-1.3-thu5.apk` (11,5 MB).
- Kiểm file: versionCode 137 (thu4 là 136), cùng chứng chỉ ký với 1.2 (`5b541fdc…`), SHA-256 `8c50a073…f447` khớp `latest.json`; `apk/test/latest.json` qua 2 link (audio.nguyenanhviet.ap.vn và r2.dev) ra 137, `1.3-thu5`.
- Mới so với thu4: Lần 11 (bản chữ mới VI và EN; Tạm tắt chuông và Tìm hiểu ở menu ⋮ màn hình "Hôm nay"; Kênh phát qua tai nghe và Đánh thức loa Bluetooth ở Cài đặt › Loa và tai nghe, không hỏi mật khẩu; ô chọn nhạc nửa màn hình, tự cuộn tới bài đang chọn; hướng dẫn sửa theo).
- Đã gửi APK cho anh. **Ủy quyền đến thu5 đã hết.**

## Lịch sử thu4 (ủy quyền thu4 đã hết)

Ủy quyền đến thu4 (nguyên văn ở dưới) đã hết khi ra `v1.3-thu4` và gửi APK cho anh (17/12/2026).

**Kế hoạch đến thu4 (Lần 10; ô [ ] đầu tiên là việc tiếp theo):**
- [x] Lần 9: mã + test các mục rà soát; đẩy `5dc5823` (Kiểm thử run 49969629366 **đỏ**: lỗi biên dịch `Backup.kt`, máy ảo đỏ theo, Worker xanh); đẩy bản sửa `0475c1e` (run 49970158119 **xanh cả 3 job**).
- [x] Kiểm dung lượng R2 (17/12, trước khi đưa Worker lên): tổng 1,98 GB / 60 file. Kho âm thanh `audio/` (trừ own) 2.009,6 MB / 54 file; `audio/own/` **0 file, 0 MB**; bản sao lưu cloud `default-program/` chỉ có thư mục rỗng (chưa ai đẩy); `apk/` chính thức chỉ có thư mục rỗng; `apk/test/` 21,5 MB (thu2, thu3, latest.json); `backup/` 1 file 6,8 KB (bản list.json cũ). `audio/own/` dưới 1,5 GB nên **giữ trần 2 GB** (không nâng lên 4 GB). Tổng tối đa ước tính ~4 GB, dưới 10 GB miễn phí.
- [x] Mục 7 bổ sung (mã, test, mockup M6 `ban-giao/mockup-v1.3/canh-bao-chuong-de-gio.html`, hướng dẫn sử dụng mục 3 "Chuông đè giờ"): xem mục Lần 10.
- [x] Đẩy Lần 10 `8a632d5` (gồm ghi chép Lần 9): Kiểm thử run 49972460593 **đỏ** job unit (5 test DeGioTest: nhãn test của dấu ⚠ bị gộp vào thẻ chuông bấm được; test chờ lưu bằng waitUntil không cho luồng chính chạy nên việc lưu đứng yên); máy ảo xanh, Worker xanh.
- [x] Đẩy Lần 10b `07a0a66`: sửa 2 lỗi trên + câu cảnh báo mới anh chốt (xem mục Lần 10). Kiểm thử run 49975266456 **xanh cả 3 job** ngay lần đầu.
- [x] Đẩy Lần 10c `869687f` (câu hộp khi Lưu anh sửa tiếp): Kiểm thử run 49976318046 **xanh cả 3 job** ngay lần đầu.
- [x] Đưa Worker mới lên Cloudflare (17/12, ~04:33 UTC, sau Kiểm thử Lần 10b xanh; mã Worker không đổi từ `5dc5823`): bản cũ đang chạy trước đó đọc lại có SHA-256 `dd3ecd0c…14e8` = `cloudflare/worker/src/index.js` ở `217779a` (dùng để đưa lại nếu sự cố). Bản mới: so SHA-256 trước khi gửi và đọc lại sau khi gửi đều `4ed13508…7fafb` = file ở `869687f`; 3 liên kết giữ nguyên (BUCKET, PROGRAM_KEY_SHA256, APK_KEY_SHA256), compatibility_date 2025-11-01. Kiểm trả lời: máy AI không vào được api.nguyenanhviet.ap.vn (proxy chặn) nên chạy lại job "Test Worker Cloudflare" của run 49976318046 (job 154050262847, 04:39 UTC, **xanh**): `/v1/ping` → `{"ok":true}`, khóa chương trình → `{"role":"program"}`, khóa APK → `{"role":"apk"}`. Không có sự cố, không phải đưa lại bản cũ.
- [x] Dựng `v1.3-thu4`: run 49977646162 (run_number 36, từ `869687f`) **thành công**; release `v1.3-thu4` là pre-release, Latest vẫn `v1.2`. Kiểm APK: versionName 1.3-thu4, versionCode 136 (thu3 là 135), cùng chứng chỉ ký với 1.2 và thu3 (`5b541fdc…`), SHA-256 `d2f97ed3…27cc` khớp `latest.json` (file trên R2 và file trên GitHub giống hệt), có hướng dẫn "Chuông đè giờ". `apk/test/latest.json` đọc lại qua `audio.nguyenanhviet.ap.vn` và r2.dev đều ra 136 / 1.3-thu4: máy chạy thu3 sẽ tự báo cập nhật. Đã gửi APK cho anh. **Hết ủy quyền.**
- [ ] Anh tự đặt secret `ADMIN_DEFAULT_PASSWORD` (AI đã gửi các bước; không hỏi mật khẩu qua chat). Không chặn thu4.

**Nguyên văn ủy quyền (anh gửi 17/12/2026, sau Lần 9):**

```
ỦY QUYỀN TOÀN QUYỀN đến khi ra xong bản thử v1.3-thu4 và gửi APK cho tôi. Ra xong thu4 thì hết quyền. Mọi việc sau đó (phát hành 1.3 chính thức...) phải hỏi tôi.

Trong thời gian ủy quyền, được tự quyết và tự làm, không cần hỏi tôi:

1. VIỆC CŨ (Lần 9):
- Đẩy các commit còn trên máy (ghi chép bàn giao).
- Kiểm thử đỏ thì sửa lỗi, đẩy lại, chạy lại phần lỗi mạng hoặc quá giờ, cho đến khi xanh cả 3 phần.

2. WORKER MỚI (mục 4):
- Trước khi đưa lên: kiểm dung lượng từng thư mục trên R2 (kho âm thanh, audio/own/, backups/, apk/) và ghi vào bàn giao.
- Nếu audio/own/ đã quá 1,5 GB thì nâng trần lên 4 GB (sửa mã, sửa test, chạy lại test), sao cho tổng R2 vẫn dưới 10 GB miễn phí.
- Đưa Worker lên Cloudflare khi Kiểm thử xanh, kiểm mã nguồn đưa lên đúng bản đã test.
- Đưa lên xong thì kiểm Worker vẫn trả lời bình thường.
- Có sự cố thì đưa lại bản Worker cũ.

3. MỤC 7 BỔ SUNG (thay dòng "Không thêm cảnh báo ở màn sửa chuông" trong yêu cầu trước):
- Dấu cảnh báo nhỏ cạnh chuông có giờ phát thật (tính cả "Kết thúc lúc" và độ dài bài) đè lên chuông khác cùng ngày, ở màn chương trình và màn Hôm nay. Bấm vào dấu thì giải thích ngắn, ví dụ: "Chuông này phát 04:55–05:10, đè lên chuông 05:00 Thiền sáng. Đến 05:00 chuông này sẽ bị cắt."
- Hộp cảnh báo khi bấm Lưu một chuông có giờ phát thật đè lên chuông khác, cùng lời giải thích như trên, có 2 nút "Sửa giờ" và "Vẫn lưu". Không cấm lưu.
- Vẫn giữ cách 1: chuông sau cắt chuông trước.
- Tự vẽ mockup, tự duyệt theo ủy quyền, lưu vào ban-giao/mockup-v1.3/, gửi tôi xem lại trên bản thử.
- Thêm test cho cả dấu cảnh báo và hộp cảnh báo khi lưu.
- Cập nhật lời hướng dẫn sử dụng cho phần này.

4. DỰNG v1.3-thu4:
- Khi tất cả ở trên xong và Kiểm thử xanh cả 3 phần: dựng bản thử với phien_ban=1.3-thu4, ban_thu=true.
- Kiểm APK: versionCode tăng, cùng chứng chỉ ký với 1.2, SHA-256 khớp latest.json.
- Kiểm kênh thử: apk/test/latest.json đọc lại qua cả 2 link ra bản mới, để máy chạy thu3 tự báo cập nhật.
- Gửi APK cho tôi, kèm danh sách những gì mới so với thu3.

5. GHI CHÉP:
- Ghi tiến độ vào BAN-GIAO-v1.3.md ("Đang ở đâu", "Lần N"), KE-HOACH-v1.3.md và LENH-TIEP-TUC.md, đủ để AI khác làm tiếp nếu hết token giữa chừng.
- Ghi đúng mọi lần chạy, kể cả lần đỏ và lần bị hủy.
- Ghi lại nguyên văn ủy quyền này.
- Tài liệu đẩy cùng mã.

VẪN GIỮ NGUYÊN CÁC QUY TẮC:
- Mỗi lỗi sửa đều có test. Không tắt, bỏ qua hay xóa test để cho xanh.
- Mỗi lần chỉ đẩy một lần, chờ Kiểm thử lần trước chạy xong hẳn mới đẩy tiếp. Gom các bản sửa vào một lần đẩy.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không sửa hay xóa nhánh main, mockup-14-12-2026, sua-theo-mockup, sua-loi-v1.1a và các tag từ v1.1a trở về trước. Không xóa release. Không commit APK, keystore hay mật khẩu.
- Không tự tạo khóa ký, dùng khóa trong secret của kho. Không hỏi mật khẩu, khóa hay token qua chat.
- Quản trị không bao giờ hỏi mật khẩu, chỉ mở bằng chạm 10 lần dòng Phiên bản.
- Bản thử đặt tên 1.3-thuN, không dùng phien_ban=1.3 cho bản thử.
- Không đổi tên file, không xóa file nhạc và không sửa audio/list.json trên R2.
- Trả lời tôi bằng tiếng Việt, ngắn gọn.
```

**Việc tiếp theo (chờ anh):**
- Anh cập nhật thu3 → thu4 trên máy (Cài đặt › Cập nhật ứng dụng) và soát trên bản thử: dấu ⚠ và hộp "Sửa giờ / Vẫn lưu" (mockup M6), hướng dẫn mục 3 "Chuông đè giờ", giữ bản trước khi cài từ cloud, tự tải nhạc khi có Wi-Fi, Lịch sử ghi chuông bị cắt.
- Anh tự đặt secret `ADMIN_DEFAULT_PASSWORD` nếu muốn mật khẩu quản trị mặc định (có hiệu lực từ lần dựng sau).

**Việc khác còn chờ anh:**
1. Anh cập nhật thật thu2 → thu3 trên máy (Cài đặt › Cập nhật ứng dụng › Kiểm tra lại › Tải và cài). Báo kết quả để đánh dấu xong Bước 7.
2. Anh soát lời hướng dẫn mới trên bản thử: Hướng dẫn sử dụng mục 2, 5 (Kho âm thanh trên mạng), 7, 10 (Cập nhật ứng dụng); Hướng dẫn quản trị mục 5, 6 (Sao lưu trên cloud). Sửa theo ý anh. Lưu ý: Lần 9 đổi cách giữ bản dữ liệu trước khi cài từ cloud (giữ trong app, không cần thư mục) và cách tải nhạc thiếu (tự tải khi có Wi-Fi), lời hướng dẫn mục 6 quản trị cần soát lại cho khớp.
3. Phần còn của Bước 8: ảnh minh họa mới; sửa `thong-bao-va-ghi-chu`, `dan-trang` cho 1.3 (gồm QT-16).
4. Bước 10 (phát hành 1.3, ghi chú phát hành đưa anh duyệt trước).

**Kế hoạch đến thu3 (đã xong):**
- [x] **Lần 8:** lời hướng dẫn 1.3 (xem mục Lần 8), nút ? mới, test theo lời mới.
- [x] Kiểm thử Lần 8 xanh cả 3 job (sau chạy lại).
- [x] Dựng `v1.3-thu3` (phien_ban=1.3-thu3, ban_thu=true): workflow tự đưa lên `apk/test/`; kiểm `latest.json` đọc lại có versionCode mới; tải APK kiểm chứng chỉ, gửi anh. **Xong thì hết quyền.**

**Ủy quyền đến thu3 (anh nói 17/12/2026, sau thu2; ĐÃ HẾT khi ra thu3):** "Rà soát bổ sung những hướng dẫn mới phù hợp cho bản có tự cập nhật rồi cả hướng dẫn quản trị cho việc soạn lưu chương trình hay tải chương trình từ cloud nhé. Toàn quyền cho đến khi xong bản thử 3. Tự đưa thử 3 vào cloud để thu2 tự cập nhật."
- Nghĩa là: AI tự soạn lời hướng dẫn mới (Hướng dẫn sử dụng: kho âm thanh, cập nhật ứng dụng; Hướng dẫn quản trị: đẩy/lấy sao lưu cloud), ghi lại để anh soát trên bản thử, tự đẩy mã, tự dựng `v1.3-thu3` (bước workflow tự đưa thu3 lên kênh thử `apk/test/` để máy chạy thu2 tự báo bản mới) và gửi anh. **Xong thu3 thì hết quyền.**
- Ủy quyền trước (đến thu2) đã dùng xong.

**Ủy quyền trước (17/12/2026, ĐÃ HẾT khi ra thu2):** "Ủy quyền toàn quyền tự quyết mọi việc để ra được file APK 1.3 thu 2" và "Ủy quyền toàn bộ những công việc ưu tiên đó… phương án lên GitHub để hết token giữa chừng thì có AI khác làm tiếp được. Ghi nhớ ủy quyền này."
- Nghĩa là: AI (kể cả AI khác tiếp quản) tự quyết, tự vẽ mockup (ghi lại để anh soát trên bản thử), tự đẩy mã, tự triển khai Worker trên Cloudflare, tự dựng bản thử, **cho đến khi có release `v1.3-thu2` kèm APK** và gửi APK cho anh.
- Vẫn giữ: mọi quy tắc ở mục 1 của kế hoạch (không xóa test, migration, không đụng nhánh/tag cấm, không commit khóa/APK); mỗi lần đẩy phải chờ Kiểm thử chạy xong hẳn mới đẩy tiếp; ghi kết quả thật (kể cả lần đỏ, lần bị hủy).
- **Ra xong APK thu2 thì quyền này hết** (anh nói 17/12: "Đến khi xong thu 2 sẽ hết các ủy quyền"). Dựng thu3 (để thử cập nhật thu2 → thu3) và mọi việc sau phải hỏi anh.

**Đã xong:** bản thử `v1.3-thu1` (Bước 0–4: kho âm thanh, nhóm nhạc). Anh đã chốt Q11 (file cloud .zip không kèm nhạc, nhạc tự thêm lên `audio/own/`), giữ dòng "Các bản tự sao lưu", và **đã dán 2 khóa** vào GitHub Secrets (17/12; bước "Kiểm 2 khóa cloud" trong Kiểm thử xác nhận khớp mã băm).

**Kế hoạch đẩy đến thu2** (mỗi lần một lần đẩy, chờ Kiểm thử xanh cả 2 job rồi mới làm lần sau; lỗi thì gom sửa trong một lần đẩy):
- [x] **Lần 4:** tài liệu ủy quyền và kế hoạch này, mockup M4, M5 (`ban-giao/mockup-v1.3/sao-luu-cloud-cap-nhat.html`), bước "Kiểm 2 khóa cloud" trong `kiem-thu.yml`, câu lệnh tiếp quản `ban-giao/LENH-TIEP-TUC.md` cho 1.3.
- [x] **Lần 5 (Bước 5)** (Worker đã chạy thật, Kiểm thử gọi được bằng cả 2 khóa): mã Worker trong `cloudflare/worker/` + test (Node, R2 giả) + job chạy test Worker trong Kiểm thử. Sau khi xanh: triển khai Worker `vipassana-bell-api` bằng connector Cloudflare, gắn R2 `vipassana-bell-data`, tên miền riêng `api.nguyenanhviet.ap.vn` (tài khoản chưa có workers.dev; zone `nguyenanhviet.ap.vn` đang active). Mã băm khóa để ở biến thường của Worker (không phải bí mật).
- [x] **Lần 6 (Bước 6)** (đã đẩy, xem mục Lần 6): app: sao lưu trên cloud trong Quản trị theo Q5, Q11, M4; workflow đưa `DEFAULT_PROGRAM_UPLOAD_KEY` vào BuildConfig; bước Kiểm thử gọi thử Worker thật bằng khóa (chỉ đường kiểm khóa, không ghi gì).
- [x] **Lần 7 (Bước 7)** (đã đẩy, xem mục Lần 7): tự cập nhật theo Q7, Q8, M5; `build.yml` đưa APK + `latest.json` lên R2 qua Worker (bản thử vào `apk/test/`).
- [x] **Dựng `v1.3-thu2`** (phien_ban=1.3-thu2, ban_thu=true), tải APK về kiểm (versionCode tăng, cùng chứng chỉ ký với 1.2), gửi anh. Ghi mục "Bản thử v1.3-thu2". **Quyền hết.**

**Nếu AI khác tiếp quản giữa chừng:** đọc câu lệnh `ban-giao/LENH-TIEP-TUC.md`; tìm ô [ ] đầu tiên ở danh sách trên; đối chiếu `git log` nhánh `ban-1.3` và run Kiểm thử mới nhất (tin mã và CI hơn ghi chép). Việc triển khai Worker cần connector Cloudflare của anh; nếu AI mới không có connector, nhờ anh kết nối lại (Claude › Connectors › Cloudflare), không hỏi khóa Cloudflare qua chat.

## Lần 1, 16/12/2026: kho âm thanh và nhóm nhạc (Bước 0–4)

- **R2:** `audio/list.json` điền đủ thời lượng 47 bài; Morning Chantings và Dohas (trừ "Dohas for Dwarkoji") thêm "D1"… vào đầu tên (Q4). Bản cũ để ở `audio/list-v1-backup.json`. Bản sao trong kho mã: `ban-giao/ban-1.3/list.json`.
- **Dữ liệu:** Room 6 → 7, bảng `ringtone` thêm cột `remoteKey` (đường dẫn bài trong kho; nhạc cũ để trống). Nhóm suy ra từ dữ liệu (`Library.groupOf`): nhạc có sẵn là Chuông, bài kho theo thư mục trong kho, còn lại là Tự thêm.
- **Tải bài** (`data/Library.kt`): đọc `list.json` (lưu bản tạm để mất mạng vẫn thấy danh sách); link chính `audio.nguyenanhviet.ap.vn` trước, lỗi mạng hoặc 5xx thì link dự phòng r2.dev; tải tiếp từ chỗ dở (Range); chỉ lưu khi đủ `size_bytes`; kiểm tra chỗ trống; file bài kho tên `kho_…` trong thư mục nhạc của app. Không thêm thư viện mạng mới. Quyền mới: INTERNET, ACCESS_NETWORK_STATE.
- **Sao lưu** (schema 7, Q1): không chép file `kho_…`; nhập sao lưu không xóa bài kho đã tải. Máy khác khôi phục thì bài kho hiện "Tải về" lại.
- **Giao diện:** Cài đặt › Nhạc chuông chia nhóm; nhóm kho thu gọn, có "đã tải x/n"; bài chưa tải có Tải về, đang tải có phần trăm và nút hủy, lỗi có Thử lại; dùng dữ liệu di động thì hỏi trước (Q2); dòng tổng dung lượng đã tải. Ô chọn nhạc ở màn Thêm/Sửa chuông chia nhóm, chỉ hiện bài đã tải.
- **Test mới:** `KhoAmThanhTest` (máy chủ giả: đọc danh sách, link dự phòng, tải tiếp, thiếu byte thì bỏ, mất mạng dùng danh sách đã lưu, sao lưu bỏ qua bài kho, màn Nhạc chuông mở nhóm và tải bài); `MigrationTest.upgradeFromVersion6AddsRemoteKey`. Test máy ảo `UiFlowTest.previewFromSoundsPlaysInline` chờ nhóm "Chuông" (trước là "Có sẵn").
- **Không đổi:** lời hướng dẫn (mục kho âm thanh làm ở Bước 8).

## Lần 2, 16/12/2026: sửa lỗi biên dịch test

- Kiểm thử Lần 1 (run 49871762200): máy ảo **xanh**; job dựng **đỏ** ở bước chụp ảnh hướng dẫn vì `KhoAmThanhTest` không biên dịch được (2 lỗi kiểu dữ liệu ở máy chủ giả: `ranges += range`, `responseBody.use`). Mã app biên dịch được. Sửa: `ranges.add(range)`, ghi rồi đóng luồng trả lời bằng lệnh thường.

## Lần 3, 16/12/2026: máy chủ giả trong test

- Kiểm thử Lần 2 (run 49873394788): job dựng **đỏ**: test vẫn không biên dịch vì `com.sun.net.httpserver` không có trong bộ Android mà unit test biên dịch theo. Máy ảo **đỏ** do lỗi hạ tầng (tải ảnh hệ thống máy ảo hỏng: "Error reading Zip content", adb không nối được), không phải do mã.
- Sửa: `KhoAmThanhTest` dùng máy chủ giả tự viết (`FakeServer`, `java.net.ServerSocket`); đã chạy thử máy chủ này ngoài CI (500, 200, 206 tải tiếp, 404, mất mạng đều đúng). Màn test cao 1600dp để danh sách vẽ hết các bài.
- Kiểm thử Lần 3 (run 49875623726): **xanh cả hai job** (dựng, lint, unit test toàn bộ; máy ảo).

## Bản thử v1.3-thu1, 16/12/2026

- Dựng APK run 49877800633 (từ `08de438`, ban_thu=true): thành công. Release `v1.3-thu1` là pre-release; Latest vẫn là `v1.2`. File `VipassanaBell-1.3-thu1.apk` (11,2 MB).
- Đã kiểm file: gói `vn.chuongthien.app`, versionName 1.3-thu1, versionCode 133 (1.2 là 132), cùng chứng chỉ ký với bản 1.2 (cài đè được, không mất dữ liệu), thêm đúng 2 quyền INTERNET và ACCESS_NETWORK_STATE.
- **Quyền ủy thác "đến bản thử v1.3-thu1" đã hết.** Mọi việc tiếp theo phải hỏi anh. Ghi chú này chỉ commit trên máy, đẩy cùng lần mã sau.
- Còn chờ anh: (1) giữ dòng "Các bản tự sao lưu" trong khối Sao lưu của Quản trị không (AI đề xuất giữ, đặt dưới 2 dòng cloud); (2) Bước 5: anh tạo khóa DEFAULT_PROGRAM_UPLOAD_KEY và APK_UPLOAD_KEY (AI hướng dẫn, anh tự dán vào GitHub Secrets và Cloudflare).

## 17/12/2026: khóa

- Anh báo đã dán 2 secret `DEFAULT_PROGRAM_UPLOAD_KEY`, `APK_UPLOAD_KEY` vào GitHub Secrets. AI chưa kiểm được trực tiếp (proxy chặn API secrets); sẽ kiểm qua một bước trong workflow (chỉ báo có hay không, không in khóa) ở lần đẩy Bước 5.

## Lần 4, 17/12/2026: ủy quyền đến thu2, kế hoạch đẩy, mockup M4–M5, kiểm khóa

- Ghi ủy quyền và kế hoạch đẩy đến thu2 (mục "Đang ở đâu"). Câu lệnh tiếp quản `LENH-TIEP-TUC.md` viết lại cho bản 1.3.
- Mockup M4 (Quản trị › Sao lưu cloud: đẩy lên, danh sách 7 bản, cài, báo bài chưa tải) và M5 (cập nhật ứng dụng), AI tự vẽ theo ủy quyền.
- `kiem-thu.yml`: bước "Kiểm 2 khóa cloud" so SHA-256 của 2 secret với mã băm trong kế hoạch, chỉ in khớp hay không.
- Kiểm thử Lần 4 (run 49938794336): **xanh cả hai job**; bước "Kiểm 2 khóa cloud" báo cả 2 khóa có và khớp mã băm.

## Lần 5, 17/12/2026: Worker trên Cloudflare (Bước 5)

- Mã: `cloudflare/worker/src/index.js`; test `cloudflare/worker/test/worker.test.mjs` (R2 giả, 7 test, chạy `node --test cloudflare/worker/test/*.test.mjs`; đã chạy qua trên máy AI, và thử đọc file .zip do Java `ZipOutputStream` tạo).
- **Đã triển khai** bằng connector Cloudflare: Worker `vipassana-bell-api` (compatibility_date 2025-11-01), binding R2 `BUCKET` = `vipassana-bell-data`, biến thường `PROGRAM_KEY_SHA256`, `APK_KEY_SHA256` (mã băm ở mục 7 kế hoạch). Tên miền riêng `api.nguyenanhviet.ap.vn` (Workers Custom Domain, zone `nguyenanhviet.ap.vn`). Tài khoản chưa có workers.dev. Nội dung triển khai đúng bằng file trong kho (đã so SHA-256 `dd3ecd0c…14e8` trước khi gửi).
- **Sửa Worker sau này:** sửa file trong kho, chạy test, rồi gửi lại bằng connector: `PUT /accounts/{id}/workers/scripts/vipassana-bell-api` (multipart: metadata như trên + `index.js`), xem mẫu trong lịch sử phiên. Đổi khóa: chỉ đổi 2 biến mã băm.
- Các đường (`/v1/…`): `GET ping`; `GET auth` (Bearer khóa → vai trò); `GET own/<sha256>.<đuôi>` (có chưa), `PUT own/…` (khóa chương trình, ≤95 MB vì Cloudflare miễn phí nhận tối đa 100 MB mỗi lần gửi, R2 tự kiểm SHA-256 khớp tên); `GET backups` (danh sách, mới nhất trước, lấy từ customMetadata nên không cần file mục lục), `GET backups/<id>` (tải .zip), `PUT backups` (khóa chương trình, ≤5 MB, mở .zip kiểm `data.json` schema ≥7, không có `nhac/`, mọi bài `audio/own/` phải có sẵn; header `X-Device` là tên máy; giữ 7 bản); `PUT apk/<release|test>/<VipassanaBell-x.apk|latest.json>` (khóa APK; latest.json phải trỏ tới APK đã có).
- Giới hạn mỗi bài nhạc tự thêm là **95 MB** (Q11 ghi 100 MB; hạ một chút vì giới hạn 100 MB của Cloudflare tính cả phần đầu thư).
- Kiểm thử thêm job "Test Worker Cloudflare": chạy test Worker và gọi Worker thật bằng 2 khóa (`/v1/auth`, chỉ đọc).
- Kiểm thử Lần 5 (run 49940559084): job "Test Worker Cloudflare" **xanh** (test R2 giả qua; gọi Worker thật `/v1/auth` bằng 2 khóa đều đúng vai trò); job dựng **xanh**; job máy ảo **đỏ** ở `UiFlowTest.typeTimeWithPhoneKeyboardThenSave` (chờ quá 10 giây), cùng mã app đã xanh ở Lần 4 nên coi là chập chờn; đã chạy lại job lỗi: lần chạy 2 **xanh cả 3 job**.

## Lần 6, 17/12/2026: sao lưu trên cloud trong app (Bước 6; Q5, Q11, mockup M4)

- `data/Cloud.kt`: gọi Worker `https://api.nguyenanhviet.ap.vn/v1/`. Đẩy lên: nhạc tự thêm (kể cả bài đã lấy từ cloud) băm SHA-256, bài chưa có thì `PUT own/<sha256>.<đuôi>` (có phần trăm, hủy được, mất mạng thì lần sau chỉ đẩy bài còn thiếu), cuối cùng `PUT backups` file .zip (chỉ `data.json`; dòng nhạc tự thêm ghi `remoteKey` = đường dẫn cloud), header `X-Device` = tên máy. Bài quá 95 MB báo trước, không đẩy gì. Đẩy chạy nền (rời màn Quản trị vẫn chạy khi app còn mở).
- Lấy về (`CloudScreen`, Quản trị › Lấy bản sao lưu từ cloud về): danh sách 7 bản (ngày giờ, tên máy, số chương trình, chuông, bài tự thêm, dung lượng); Cài: tự sao lưu máy trước (nếu đã chọn thư mục tự sao lưu; chưa chọn thì hộp hỏi báo đỏ), `Backup.importFrom(cloud = true)` giữ cài đặt riêng của máy (`Backup.DEVICE_PREFS`: externalOnly, externalAlarm, btWakeMs, volumePct, themeMode, lang, textSize); file nhạc tự thêm trên máy trùng mã băm bài cloud thì giữ lại (đổi tên thành `kho_own_…`). Bài còn thiếu: Wi-Fi tự tải, dữ liệu di động thì hỏi.
- Bài thiếu file: màn Hôm nay báo "Còn n bài nhạc chưa tải về máy…" + Tải ngay (chỉ bài đang có chuông dùng). Đến giờ chuông mà thiếu file thì RingService đã sẵn đánh "1 tiếng chuông" thay (có từ bản 1.2). Màn Nhạc chuông: nhạc tự thêm chưa có file hiện nút Tải về trong nhóm Tự thêm. Tải bài cloud kiểm mã băm đúng tên.
- Quản trị › Sao lưu: 3 dòng như M4a (Đẩy lên / Lấy về / Các bản tự sao lưu trên máy này + chữ mờ anh chốt). Test cũ `SuaGiaoDienTest`, `LockUiTest` đổi chữ dòng này theo tên mới (anh chốt 16/12), không bỏ kiểm tra nào.
- Khóa: `app/build.gradle.kts` đọc `DEFAULT_PROGRAM_UPLOAD_KEY` (chỉ workflow Dựng APK có), che XOR vào `BuildConfig.CLOUD_UPLOAD_MASKED`. Kiểm thử không đưa khóa vào APK debug (kho công khai, ai cũng tải được artifact).
- Lưu ý: file nhạc lấy từ cloud tên `kho_own_…` nên sao lưu ở Cài đặt không chép (như bài kho, Q1); khôi phục thì tải lại từ cloud.
- Test mới: `CloudTest` (Worker giả: đẩy lên đúng thứ tự và không kèm nhạc, đẩy lần 2 không đẩy lại bài, bài quá 95 MB, khóa sai, cài giữ cài đặt riêng và giữ file trùng, máy mới tải bài sau, file cloud hỏng bị bỏ, khối Quản trị đẩy qua giao diện, màn cloud cài qua giao diện). Máy chủ giả tách thành `FakeServer.kt` dùng chung với `KhoAmThanhTest`.
- Kiểm thử Lần 6 (run 49942802684): **xanh cả 3 job** ngay lần đầu.

## Lần 7, 17/12/2026: tự cập nhật ứng dụng (Bước 7; Q7, Q8, Q10, mockup M5)

- `data/Updater.kt`: đọc `latest.json` công khai (link chính rồi dự phòng như kho âm thanh); bản tên có "-thu" đọc `apk/test/`, bản chính thức đọc `apk/` (Q8). Mở app thì kiểm nếu lần trước cách hơn 20 giờ (bản debug không kiểm); không bao giờ tự tải. Tải: vào `filesDir/update/`, tải tiếp từ chỗ dở, kiểm đủ cỡ và SHA-256 rồi mở màn cài của Android qua FileProvider (`${applicationId}.update`, `res/xml/update_paths.xml`). Quyền mới `REQUEST_INSTALL_PACKAGES`; lần đầu chưa được phép thì hộp M5c mở đúng chỗ "Cho phép từ nguồn này", quay lại thì mở màn cài luôn. File cập nhật cũ tự dọn khi mở app.
- Giao diện: Cài đặt › Trợ giúp có dòng "Cập nhật ứng dụng" (có bản mới: chấm đỏ + "Có bản mới X · Cập nhật"; không có: "Đang dùng bản mới nhất · kiểm tra lúc …"). Màn Cập nhật ứng dụng (M5b): bản đang dùng, bản mới + ghi chú + dung lượng, Tải và cài (phần trăm, hủy), Kiểm tra lại. Không có thông báo hệ thống (mockup M5a đã sửa chữ cho khớp).
- Workflow Dựng APK: bước "Đưa APK lên kênh cập nhật": tạo `latest.json` (versionCode = 100 + số lần dựng, versionName, file, sha256, size, notes = ghi chú) bằng jq, `PUT` APK rồi `latest.json` qua Worker bằng `APK_UPLOAD_KEY`, rồi đọc lại qua 2 link công khai. Bản thử vào `apk/test/`, bản chính thức vào `apk/`. Chưa có secret thì chỉ cảnh báo.
- Q10: máy đang chạy 1.2 hoặc thu1 chưa có tính năng này, phải cài tay thu2; từ thu2 trở đi app tự báo.
- Test mới `UpdaterTest` (kênh, đọc latest.json, chỉ báo bản mới hơn, mất mạng báo lỗi, tải đúng/sai mã băm, dòng Cài đặt và màn cập nhật).
- Kiểm thử Lần 7 (run 49944028835): **xanh cả 3 job** ngay lần đầu.

## Bản thử v1.3-thu2, 17/12/2026

- Dựng APK run 49945306626 (từ `7f44306`, ban_thu=true): thành công. Release `v1.3-thu2` là pre-release; Latest vẫn là `v1.2`. File `VipassanaBell-1.3-thu2.apk` (11,3 MB).
- Bước "Đưa APK lên kênh cập nhật": APK và `latest.json` (versionCode 134) lên `apk/test/` qua Worker; đọc lại qua `audio.nguyenanhviet.ap.vn` và r2.dev đều ra versionCode 134.
- Đã kiểm file: versionName 1.3-thu2, versionCode 134 (thu1 là 133), cùng chứng chỉ ký với 1.2 (cài đè được), SHA-256 `4332fc97…bf0c` khớp `latest.json`; quyền mới REQUEST_INSTALL_PACKAGES, có FileProvider. Khóa sao lưu cloud đã đóng vào bản này ("Khóa sao lưu cloud: có").
- Cảnh báo "Chưa có secret ADMIN_DEFAULT_PASSWORD" có từ trước (thu1 cũng vậy): app hỏi đặt mật khẩu quản trị lần đầu.
- **Ủy quyền 17/12 đã hết** (anh: "Đến khi xong thu 2 sẽ hết các ủy quyền"). Mọi việc tiếp theo phải hỏi anh. Ghi chú này chỉ commit trên máy, đẩy cùng lần mã sau.
- Việc tiếp theo (chờ anh): anh cài tay thu2 và soát; nếu anh đồng ý thì dựng `v1.3-thu3` để thử tự cập nhật thu2 → thu3 (Bước 7); Bước 8 (lời hướng dẫn và ảnh cho kho âm thanh, sao lưu cloud, cập nhật: phải gửi anh duyệt lời trước), Bước 9 (T1), Bước 10 (phát hành 1.3).

## Lần 8, 17/12/2026: lời hướng dẫn bản 1.3 (Bước 8, theo ủy quyền đến thu3)

- AI soạn lời mới theo ủy quyền (anh soát trên bản thử thu3, chưa phải bản anh duyệt từng chữ). Bản gốc: `ban-giao/huong-dan/huong-dan-su-dung-v1.3*.md`, `huong-dan-quan-tri-v1.3*.md` (giống hệt file trong app). Bản v1.2 giữ nguyên để đối chiếu.
- Hướng dẫn sử dụng: mục 2 thêm băng "Còn … bài nhạc chưa tải về máy"; mục 5 thêm "Kho âm thanh trên mạng"; mục 7 ghi nhạc của kho không chép vào file sao lưu; **mục 10 mới "Cập nhật ứng dụng"** (lần đầu cho phép cài, nếu gặp lỗi).
- Hướng dẫn quản trị: mục 5 đổi tên dòng thành "Các bản tự sao lưu trên máy này", thêm câu máy tự lưu trước khi cài từ cloud; **mục 6 mới "Sao lưu trên cloud"** (đẩy lên, lấy về, nếu gặp).
- Nút ? mới: Quản trị › khối Sao lưu (link mục 6 quản trị), màn Cập nhật ứng dụng (link mục 10).
- Test sửa theo lời mới (không bỏ test nào): GuideTest (10 mục, link ?), GuideEnTest, HomeModeTest (6 mục), HelpTest (thêm 1 nút ? ở Quản trị).
- Chưa làm: ảnh minh họa mới; file `thong-bao-va-ghi-chu`, `dan-trang` chưa cập nhật cho 1.3.
- Kiểm thử Lần 8 (run 49948076535): lần 1 **đỏ 2 job**: unit có 8 test GuideShotsTest lỗi Maven 429 (không tải được thư viện Robolectric), máy ảo có UiFlowTest.createCourseAddDaysThenBellsThenSchedule quá giờ 10 s; Worker xanh. Chạy lại job lỗi: **xanh cả 3 job**.

## Bản thử v1.3-thu3, 17/12/2026

- Dựng APK run 49950251514 (từ `ebeba15`, ban_thu=true): thành công. Release `v1.3-thu3` là pre-release; Latest vẫn là `v1.2`. File `VipassanaBell-1.3-thu3.apk` (11,3 MB).
- Bước "Đưa APK lên kênh cập nhật": `apk/test/latest.json` versionCode 135, đọc lại qua `audio.nguyenanhviet.ap.vn` và r2.dev đều ra 135. Máy chạy thu2 (134) sẽ báo có bản mới.
- Đã kiểm file: versionName 1.3-thu3, versionCode 135, cùng chứng chỉ ký với 1.2, SHA-256 `f570d5b9…d7ae` khớp `latest.json`, có lời hướng dẫn mục 10.
- **Ủy quyền đến thu3 đã hết.** Mọi việc tiếp theo phải hỏi anh. Ghi chú này chỉ commit trên máy, đẩy cùng lần mã sau.
- Việc tiếp theo (chờ anh): anh thử tự cập nhật thu2 → thu3 (Cài đặt › Cập nhật ứng dụng); soát lời hướng dẫn mới (mục 10, mục 5 kho âm thanh; quản trị mục 6); Bước 9 (T1), Bước 10 (phát hành 1.3).

## 17/12/2026: đổi tên 6 bài Thiền nhóm trên R2 (theo yêu cầu anh, không đụng mã)

- Sửa ô "title" trong `audio/list.json` (bài 01 đã đúng sẵn, đổi 5 bài). Giữ nguyên tên file, đường dẫn, thứ tự, dung lượng, thời lượng.
- Bản cũ để khôi phục: R2 `backup/list-truoc-khi-sua-2026-12-17.json`. Đọc lại qua link chính và r2.dev: 47 bài, tên mới đã lên.
- Bài đã tải về máy từ trước vẫn giữ tên cũ trên máy đó (app giữ tên lúc tải).

## Lần 9, 17/12/2026: sửa các mục rà soát lỗi theo quyết định của anh (đã đẩy)

Anh quyết định 17/12 (sau bản rà soát toàn bộ mã). Mỗi lỗi sửa có test mới; không tắt, bỏ hay xóa test nào. Không đổi bố cục màn nào nên không cần mockup (chỉ đổi chữ, bỏ một dòng cảnh báo đỏ).

- **Mục 1 (bản chính thức lên cả 2 kênh):** `build.yml` bản chính thức (`ban_thu=false`) đưa APK + `latest.json` lên cả `apk/` và `apk/test/`, đọc lại cả hai. Máy đang chạy bản thử cũng được báo bản chính thức. Test: `WorkflowTest.releaseGoesToBothUpdateChannels`.
- **Mục 2 (giữ dữ liệu trước khi cài từ cloud):** trước khi cài, app luôn lưu một file .zip đầy đủ (gồm nhạc tự thêm) vào bộ nhớ riêng của app (`truoc-cai-cloud/`, giữ 3 bản mới nhất), đọc lại kiểm tra được mới cài. Lưu không được thì dừng, báo lỗi, dữ liệu giữ nguyên. Có thư mục tự sao lưu thì vẫn lưu thêm vào đó như cũ. Các bản này hiện ở Quản trị › Các bản tự sao lưu trên máy này và ở Khôi phục (ghi "Trước khi cài từ cloud"), xóa được. Bỏ dòng cảnh báo đỏ "chưa chọn thư mục". Test: `CloudTest.installKeepsCopyInsideAppWithoutFolder`, `installStopsWhenCopyCannotBeSaved`, `keepsAtMostThreeCopies`.
- **Mục 3 (tải nhạc thiếu chạy nền):** thêm WorkManager (`androidx.work` 2.9.1). `MissingSounds`: có Wi-Fi (mạng không tính tiền) thì tự tải các bài nhạc chuông đang dùng mà còn thiếu, app bị tắt vẫn tải tiếp, lỗi mạng thì thử lại (tối đa 8 lần, giãn dần). Dữ liệu di động: vẫn hỏi như cũ, đồng ý thì tải ngay bằng mạng bất kỳ. Test: `MissingSoundsTest` (5 test).
- **Mục 4 (Worker):** trần tổng nhạc tự thêm 2 GB (413), tối đa 60 bài nhạc mới mỗi giờ và 10 bản sao lưu mỗi giờ (429, báo đợi bao nhiêu phút). Bài đã có trên cloud thì không tính. Test Worker 8–11 (chạy trên máy: 11/11 đạt). **Chưa triển khai lên Cloudflare** (chờ anh cho phép, sau Kiểm thử xanh).
- **Mục 7 (chuông trùng giây):** giữ cách chuông sau cắt chuông trước. (a) Hai chuông cùng đúng một giây thì cả hai đều được hẹn và ghi Lịch sử; chuông nào không kêu được thì ghi "Bị lỡ", không bỏ mà không ghi. (b) Chuông bị cắt ghi trong Lịch sử: "Bị chuông HH:MM Tên cắt lúc HH:MM, đã kêu m:ss". Không thêm cảnh báo ở màn sửa chuông. Test: `TrungGiayTest` (3 test).
- **Mục 8:** hộp xin quyền cài bản cập nhật bỏ chữ "anh": "Android cần được cho phép để Vipassana Bell cài bản cập nhật. …". Test: `UpdaterTest.installerOpensOnlyOnceAndDoesNotSayAnh`.
- **Mức 3, phần trăm tải hiện sai:** nhiều bài tải cùng lúc ghi đè tiến độ của nhau; nay ghi nguyên tử. Test: `MissingSoundsTest.progressOfManyDownloadsDoesNotOverwrite`.
- **Mức 3, màn cài tự bật lại:** màn cài của Android chỉ tự mở một lần khi tải xong, không bật lại mỗi lần mở màn Cập nhật ứng dụng (vẫn có nút Cài). Test: như mục 8.
- **Mức 3, công cụ dựng:** `checkout@v6`, `setup-java@v5`, `setup-gradle@v5`, `upload-artifact@v6`, `setup-node@v6` (Node 24). Test: `WorkflowTest.workflowsUseNode24Actions`.
- **Bước 9 (T1):** đọc log run 49793744034 (ScreenshotTest.history[rat-lon]): `IndexOutOfBoundsException: Index 1, size 1` trong LazyColumn. Nguyên nhân: khi chạy test, Compose chạy hiệu ứng bằng bộ điều phối "Unconfined", nên dữ liệu mới từ Room/StateFlow được ghi vào màn ngay ở luồng phụ, trùng lúc luồng chính đang đo danh sách (đọc số dòng hai lần ra hai số khác nhau). Trên máy thật không xảy ra (luôn ở luồng chính). Sửa: mọi `collectAsState` trong app chạy ở luồng chính (`ui/UiMain.kt`). Test: `LuongChinhTest` (giá trị gửi từ luồng phụ tới màn ở luồng chính; mọi chỗ đổ dữ liệu vào màn đều dùng `UiMain`). Còn lại: các chỗ `withContext(Dispatchers.IO)` rồi gán vào màn trong `LaunchedEffect` vẫn có thể ghi ở luồng phụ khi chạy test (ít gặp, chưa thấy lỗi); nếu còn đỏ ngẫu nhiên thì sửa tiếp theo cách này.
- **Mật khẩu quản trị mặc định:** AI gửi anh các bước tự đặt secret `ADMIN_DEFAULT_PASSWORD` trên GitHub (không hỏi mật khẩu qua chat). Có hiệu lực từ lần dựng APK sau; máy đã tự đặt mật khẩu riêng thì giữ mật khẩu đó.
- **Không sửa (anh chọn):** mục 5, mục 6 (a), sao lưu cloud tải được không cần khóa. Ghi ở `KE-HOACH-v1.3.md` mục 4.
- Kiểm tra: chỉ chạy được test Worker trên máy (11/11 đạt). Mã Kotlin chưa biên dịch ở đây (không có Android SDK); Kiểm thử trên GitHub sẽ biên dịch và chạy test khi anh cho đẩy.
- Kiểm thử lần đẩy đầu (run 49969629366, `5dc5823`): **đỏ** do lỗi biên dịch ở `Backup.deleteAuto`. Sửa trong lần đẩy tiếp theo; AI đã soát lại toàn bộ mã và test mới của Lần 9 trước khi đẩy.
- Kiểm thử lần đẩy sửa (run 49970158119, `0475c1e`): **xanh cả 3 job** ngay lần đầu.

## Lần 10, 17/12/2026: mục 7 bổ sung, cảnh báo chuông đè giờ (theo ủy quyền đến thu4)

- Mockup M6 (AI tự vẽ, tự duyệt theo ủy quyền; anh xem lại trên bản thử): `ban-giao/mockup-v1.3/canh-bao-chuong-de-gio.html`. Bố cục thẻ chuông giữ nguyên, chỉ thêm dấu ⚠ đỏ trước công tắc.
- `data/Overlap.kt`: giờ phát thật = `Timeline` (tính cả "Kết thúc lúc", độ dài bài; nhiều phần). Chuông A bị B cắt nếu B bắt đầu khi A đang phát, hoặc cùng giây mà A có id nhỏ hơn (A kêu trước, như Scheduler). Chỉ xét chuông đang bật, cùng ngày. Màn chương trình (không có ngày thật) tính bài đổi theo ngày bằng bài dài nhất.
- Dấu ⚠ ở màn chương trình (`DayBells`) và màn Hôm nay (cả khi xem ngày khác); bấm thì hộp "Chuông đè giờ", nút "Đã hiểu".
- Màn sửa chuông, bấm Lưu: trùng giờ thì hộp "Chuông đè giờ" có 2 nút "Sửa giờ" (ở lại) và "Vẫn lưu" (lưu như thường). Không cấm lưu. Vẫn giữ cách 1.
- Đẩy `8a632d5` với câu cũ ("Chuông này phát …, đè lên chuông … Đến … chuông này sẽ bị cắt."), dấu chỉ ở chuông bị cắt.
- **Anh đổi câu (17/12, sau khi đã đẩy `8a632d5`; làm ở lần đẩy kế tiếp, trước thu4):**
  - Dấu ⚠: "Phát [Bắt đầu]–[Kết thúc], trùng với [Tên chuông kia] ([Khung giờ kia]) — chuông phát sau sẽ tự ngắt chuông trước."
  - Hộp khi Lưu: "Chuông này phát [Bắt đầu]–[Kết thúc], trùng lịch với [Tên chuông kia] ([Khung giờ kia]). Khi hai chuông đè lên nhau, chuông đến sau sẽ cắt chuông trước."
  - **Anh sửa tiếp câu hộp khi Lưu (17/12, khi Lần 10b đang chạy Kiểm thử; đẩy ở Lần 10c):** "Chuông này phát [Bắt đầu]–[Kết thúc], trùng lịch với [Tên chuông kia] ([Khung giờ kia]). Khi hai chuông đè lên nhau, chuông phát sau sẽ tự ngắt chuông trước." Tiếng Anh: "This bell plays … and overlaps … (…). When two bells overlap, the bell that plays later will cut off the earlier one." Câu ở dấu ⚠, 2 nút và các quy ước giữ nguyên.
  - Giờ là giờ phát thật; bài dưới 1 phút chỉ ghi giờ bắt đầu, ví dụ "(05:00)". Cùng câu cho chuông bị cắt và chuông cắt (nên **cả hai chuông có dấu ⚠**). Trùng nhiều chuông: mỗi chuông kia một dòng. Có tiếng Anh. Đã sửa test, hướng dẫn sử dụng, mockup.
- Hướng dẫn sử dụng mục 3 thêm "### Chuông đè giờ" (VI và EN; `ban-giao/huong-dan/huong-dan-su-dung-v1.3*.md` chép giống hệt).
- Test mới `DeGioTest` (9 test, theo câu mới): cách tính và lời ghi (ví dụ của anh, tiếng Anh, không trùng, cùng giây, mỗi chuông một dòng), dấu ở màn chương trình (2 dấu) và bấm xem lời, thẻ chuông chỉ có dấu khi trùng, hộp khi Lưu (Sửa giờ / Vẫn lưu), chuông đang sửa cắt chuông khác, không trùng thì lưu ngay.
- Kiểm thử `8a632d5` (run 49972460593): **đỏ** job "Dựng, lint, unit test": 5 test DeGioTest (bellCardMarkOnlyWhenOverlapping, programScreenShowsMarkAndExplains: không thấy nhãn `overlap-warn` vì nhãn đặt trên Box bị gộp vào thẻ chuông; saveAsksChangeTimeOrSaveAnyway, saveWarnsWhenThisBellCutsAnother, saveWithoutOverlapHasNoDialog: chờ `done` bằng waitUntil, Robolectric không chạy việc luồng chính nên lưu đứng yên). 406 test khác đạt; máy ảo và Worker xanh. Sửa ở Lần 10b: nhãn đặt trên chính nút ⚠; test chờ lưu bằng waitForIdle.
- Kiểm thử `07a0a66` (Lần 10b, run 49975266456): **xanh cả 3 job** ngay lần đầu.

## Bản thử v1.3-thu4, 17/12/2026 (theo ủy quyền đến thu4)

- Dựng APK run 49977646162 (run_number 36, từ `869687f`, phien_ban=1.3-thu4, ban_thu=true): thành công. Release `v1.3-thu4` pre-release; Latest vẫn `v1.2`. File `VipassanaBell-1.3-thu4.apk` (11,5 MB).
- Kiểm file: versionCode 136, cùng chứng chỉ ký với 1.2, SHA-256 `d2f97ed3…27cc` khớp `latest.json`; `apk/test/latest.json` qua 2 link ra 136.
- Mới so với thu3: Lần 9 (giữ bản dữ liệu trong app trước khi cài từ cloud; tự tải nhạc thiếu khi Wi-Fi bằng WorkManager; hai chuông trùng giây đều được tính, Lịch sử ghi chuông bị cắt; phần trăm tải đúng; màn cài chỉ tự mở một lần; bỏ chữ "anh"; bản chính thức lên cả kênh thử; công cụ dựng Node 24; sửa lỗi T1 test) và Lần 10 (cảnh báo chuông đè giờ). Worker mới (trần 2 GB, giới hạn mỗi giờ) đã chạy trên Cloudflare.
- **Ủy quyền đến thu4 đã hết.**
- Kiểm thử lần đẩy ghi chép `46a2b2c` (run 49977770912): **xanh cả 3 job**.
