# Bàn giao bản 1.3.1 (nhánh `ban-1.3.1`)

Kế hoạch: `ban-giao/KE-HOACH-v1.3.1.md` (quy tắc, 25 mục đã chốt, thứ tự làm). Bản rà soát mã: `ban-giao/ra-soat-v1.3-claude.md`. Câu lệnh tiếp quản: `ban-giao/LENH-TIEP-TUC.md`.

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 19/12/2026, ĐÃ PHÁT HÀNH 1.3.1, HẾT ỦY QUYỀN)

**ĐÃ PHÁT HÀNH BẢN 1.3.1 (19/12/2026).** Release `v1.3.1` là Latest: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.3.1 (APK `VipassanaBell-1.3.1.apk`, versionCode 141, cùng chứng chỉ ký với 1.3). Xong 25 mục, Bước 0 đến 10. **Ủy quyền đã hết:** mọi việc tiếp theo (sửa lỗi 1.3.1, bản 1.4) phải chờ chủ dự án duyệt. Bản 1.4 chỉ bắt đầu khi chủ dự án ra lệnh "tiến hành".

Phần dưới là ghi chép lúc đang làm, giữ để đối chiếu.

**ĐANG THEO ỦY QUYỀN ĐẾN BẢN 1.3.1 CHÍNH THỨC** (chủ dự án gửi 19/12/2026). AI tự duyệt mọi việc (mockup, câu chữ, lời hướng dẫn, đẩy mã, dựng bản thử, dựng bản 1.3.1 chính thức) để làm xong 25 mục và ra bản 1.3.1. Ra xong bản 1.3.1 thì hết quyền: mọi việc sau đó (kể cả bản 1.4) phải chờ chủ dự án duyệt. Các quy tắc khác vẫn giữ (mục 1 của kế hoạch).

**Nguyên văn ủy quyền (19/12/2026):**

```
OK vậy toàn quyeehf thwucj hiện đến khi ra bản 1.3.1 nhé bạn tự quyệt bât cứ diều gi để ra bản đó cho tôi..

Sao đó xong abnr đó thì phải dợi t duyệt mưới được almf nhwunxg thứ tiếp thêo
```

Hiểu là: toàn quyền thực hiện đến khi ra bản 1.3.1, AI tự duyệt bất cứ điều gì để ra bản đó; xong bản đó thì phải đợi chủ dự án duyệt mới được làm những thứ tiếp theo.

**Nguyên văn lưu ý về Kiểm thử (19/12/2026):**

```
Lưu ý kieemt hử chỉ đầy từng lần 1 khoogn bản kiểm thử cũ sữ bị dừng lại và nwhunxg paahnf tải lên githun chỉ cập nhật thông tin thì không cần keiemr thử hãy sử lại ở githun cái này nhé
```

Hiểu là: mỗi lần chỉ đẩy một lượt (đẩy tiếp cùng nhánh khi Kiểm thử chưa xong thì lượt cũ bị hủy); lần đẩy chỉ cập nhật thông tin thì không cần Kiểm thử, sửa workflow cho đúng như vậy.

Danh sách bản 1.3.1 (25 mục) đã chốt ngày 19/12/2026. Kế hoạch bản 1.4 (điều khiển từ xa, app Bell Remote) đã nói và ghi ở nhánh `ban-1.4` (`ban-giao/BAN-GIAO-v1.4.md`, `ban-giao/KE-HOACH-v1.4.md`); 1.4 làm sau khi 1.3.1 phát hành và phải chờ duyệt riêng.

**Cần biết:** Kiểm thử trên mã v1.3 lúc đỏ lúc xanh (Lần 0b); nguyên nhân chung sửa ở Lần 1, các test còn đỏ sửa ở Lần 2, 3, 3b, 3c và Lần 4. Mockup M1–M6 và câu chữ (Bước 1) đã vẽ, AI tự duyệt theo ủy quyền: `ban-giao/mockup-v1.3.1/`. AI tiếp quản (19/12/2026) làm từ Lần 3c. Lần 4 làm Bước 4 (Room v8, vị trí phát "Đổi theo ngày", tự sao lưu giữ 30 bản, chạy bằng WorkManager). Lần 4 đỏ và treo, sửa test ở Lần 4b–4e (hết treo ở Lần 4e); Lần 4f sửa lỗi thật: tự sao lưu lỗi "chưa chọn thư mục" không được ghi; Lần 4f xanh, chạy lại 2 lần xanh (xong Bước 0, Bước 4). Lần 5 làm Bước 5; Lần 5b sửa test để lại dữ liệu, xanh (xong Bước 5). Lần 6 làm Bước 6, xanh; bản thử 1.3.1-thu1 đã dựng và kiểm (Lần 6b). Lần 7 làm Bước 7; Lần 7b sửa một test bấm nút theo thứ tự, xanh (xong Bước 7). Lần 8 làm Bước 8; Lần 8b chưa hết treo; Lần 8c đổi câu báo trùng khóa sang StateFlow (hết treo); Lần 8d đọc nó ở luồng chính, xanh (xong Bước 8). Lần 9 làm Bước 9 (lời hướng dẫn v1.3.1), xanh; bản thử 1.3.1-thu2 đã dựng và kiểm (Lần 9b). Chủ dự án nhắc làm từng bước một (nguyên văn ở Lần 4b) và lỗi do máy chủ thì chờ một lúc rồi mới chạy lại. **Việc tiếp theo:** không có; chờ chủ dự án (bản 1.3.1 đã phát hành, Lần 10).


**Nguyên văn yêu cầu (19/12/2026):**

```
OK nhé tọa luôn phương án kế ahojc code bản 1.3.1 từng bước 1 cái nào trước sau rõ ràng nhé, kiểm thử luôn đâte lên ghithub keiemr chứ không keiemr ở máy.

luôn cập nhật tiến độ hay ghi chép tương tụ nahnhs  ban 1.3

tạo nhánh kois trước đẩy ekes ahicj lên nwhugn chưa đực code tôi sẽ nói bản 1.4 đã rồi báo thujwcj hiện mưới được code
```

Hiểu là: (1) lập kế hoạch viết mã bản 1.3.1 theo từng bước, rõ cái nào trước cái nào sau; (2) kiểm thử bằng cách đẩy lên GitHub (workflow "Kiểm thử"), không kiểm ở máy; (3) luôn ghi tiến độ như nhánh `ban-1.3`; (4) tạo nhánh trước, đẩy kế hoạch lên nhánh; chưa viết mã cho tới khi nói xong kế hoạch 1.4 và báo thực hiện.

**Việc tiếp theo:** ô [ ] đầu tiên ở mục 4 của kế hoạch.

## Lần 0, 19/12/2026: tạo nhánh, đẩy kế hoạch (không đổi mã)

- Tạo nhánh `ban-1.3.1` từ đầu nhánh `ban-1.3` (commit `9b5dabb`, đúng tag `v1.3`).
- Thêm `ra-soat-v1.3-claude.md` (rà soát toàn bộ mã bản 1.3, kèm quyết định từng mục), `KE-HOACH-v1.3.1.md`, file này. Sửa `LENH-TIEP-TUC.md` cho bản 1.3.1.
- Đóng hồ sơ 1.3 trong `BAN-GIAO-v1.3.md`: Lần 12d xanh cả 3 job (run 50220948611), Dựng APK run 50222156100, release `v1.3` là Latest có `VipassanaBell-1.3.apk` (18/12/2026). Đọc từ GitHub ngày 19/12/2026.
- Đẩy riêng tài liệu theo yêu cầu trên (ngoại lệ của quy tắc "không đẩy riêng phần ghi bàn giao").
- Kiểm thử của lần đẩy này chạy trên mã v1.3 nguyên trạng, làm mốc cho 1.3.1. Kết quả (ghi ở Lần 0b): run 50469484475 (19/12/2026, chạy lúc 09:13 UTC) **không đạt**: Test Worker và Test giao diện trên máy ảo xanh; job "Dựng, lint, unit test" bị hủy vì quá 45 phút. 38 test giao diện chạy bằng Robolectric (từ `LockUiTest` trở đi theo thứ tự tên: `LockUiTest`, `LuongChinhTest`, `RaSoatThu5Test`, `SuaGiaoDienTest`, `TenHienThiTest`, `ThemChuongTest`, `UndoTest`, `UpdaterTest`) lỗi cùng một kiểu `AppNotIdleException: Compose did not get idle … in 60 SECONDS`, mỗi test chờ 60 giây. Cùng mã ở Lần 12d (18/12/2026, chạy lúc 03:56 UTC) xanh, cùng ảnh máy chạy (ubuntu-26.04, 20261214.36.1) và Java 17. Chưa rõ nguyên nhân: nghi phụ thuộc ngày giờ chạy hoặc một test trước đó để lại việc chạy mãi trong cùng JVM.

## Lần 0b, 19/12/2026: trỏ sang kế hoạch 1.4, ghi kết quả mốc (không đổi mã)

- Chủ dự án đã nói kế hoạch bản 1.4 (điều khiển từ xa, app Bell Remote). Ghi ở nhánh mới `ban-1.4` (tạo từ commit này): `BAN-GIAO-v1.4.md`, `KE-HOACH-v1.4.md`. Bản 1.4 làm sau khi 1.3.1 phát hành.
- Sửa "Đang ở đâu", `KE-HOACH-v1.3.1.md` (ô chờ kế hoạch 1.4, việc chủ dự án, Bước 0, rủi ro 6) và `LENH-TIEP-TUC.md` (trỏ sang nhánh `ban-1.4`).
- Ghi kết quả mốc của Lần 0 ở trên và thêm việc tìm nguyên nhân 38 test treo vào Bước 0 của kế hoạch.
- Đẩy cùng lúc với nhánh `ban-1.4` trong một lệnh đẩy; cả hai chỉ có tài liệu. (Sai quy tắc "mỗi lần chỉ đẩy một lượt"; chủ dự án đã nhắc, từ nay không làm.)
- Kiểm thử `939a989` (run 50473948628, nhánh `ban-1.3.1`): **xanh** cả 3 job. Kiểm thử `a03c34e` (run 50473948643, nhánh `ban-1.4`, cùng mã): **đỏ** 2 job: unit có `CloudTest.cloudScreenListsAndInstalls` lỗi `CalledFromWrongThreadException` (gọi từ luồng `arch_disk_io`), 440 test khác đạt; máy ảo có `UiFlowTest.previewShowsRealRingScreenWithoutTrace` văng `IndexOutOfBoundsException: Index 2, size 2` trong danh sách. Cùng mã mà lúc xanh lúc đỏ: test chập chờn.

## Lần 1, 19/12/2026: hết Kiểm thử chập chờn; Kiểm thử bỏ qua lần đẩy chỉ có tài liệu; ghi ủy quyền

**Nguyên nhân chung** của 3 kiểu lỗi (38 test treo "Compose did not get idle", `CalledFromWrongThreadException`, `IndexOutOfBounds` trong danh sách): khi chạy test, Compose chạy hiệu ứng (`LaunchedEffect`, `rememberCoroutineScope().launch`) bằng bộ điều phối Unconfined, gọi `Snapshot.sendApplyNotifications()` trước mỗi lần chạy tiếp. Sau khi đọc Room hay `withContext` nền, phần sau chạy tiếp ngay ở luồng phụ, nên thông báo đổi trạng thái và cả việc vẽ lại màn chạy ở luồng phụ, đua với luồng chính. Lỗi T1 bản 1.3 đã sửa cho `collectAsState` (dùng `UiMain`) nhưng chưa sửa cho hiệu ứng. Trên máy thật hiệu ứng vốn chạy ở luồng chính nên app không đổi hành vi.

**Sửa:**
- `ui/UiMain.kt`: thêm `MainEffect(keys) { … }` = `LaunchedEffect` chạy khối bằng `withContext(UiMain)`.
- 52 chỗ `LaunchedEffect` ở các màn đổi thành `MainEffect`; 59 chỗ `scope.launch {` / `cs.launch {` thành `launch(UiMain) {`. Giữ nguyên 3 hiệu ứng có `delay()` (đồng hồ màn chuông kêu, tự đóng màn chuông, đồng hồ 15 giây màn Hôm nay) vì test của chúng dựa vào đồng hồ giả của Compose; thanh Hoàn tác giữ hẹn 5 giây như cũ, phần hoàn tác / chốt chạy bằng `withContext(NonCancellable + UiMain)`.
- Test mới trong `LuongChinhTest`: `effectContinuesOnTheMainThreadAfterBackgroundWork` (hiệu ứng chờ kết quả từ luồng phụ rồi ghi vào màn ở luồng chính), `everyEffectAndLaunchRunsOnTheMainThread` (quét mã: mọi `LaunchedEffect` / `x.launch {` còn lại phải có `delay(`).
- `.github/workflows/kiem-thu.yml`: lần đẩy chỉ đổi `ban-giao/` (trừ `ban-giao/huong-dan/`, vì `GuideTest`, `GuideEnTest`, `HomeModeTest` so lời trong app với các file ở đó) hay `README.md` thì không chạy Kiểm thử (chủ dự án yêu cầu 19/12/2026).
- Ghi ủy quyền đến bản 1.3.1 chính thức và lưu ý Kiểm thử (nguyên văn ở "Đang ở đâu"); sửa quy tắc trong kế hoạch và `LENH-TIEP-TUC.md`.

**Không đổi:** giao diện, câu chữ, dữ liệu, test cũ.

**Kết quả:** Kiểm thử `5479c8e` (run 50475349398): Test Worker và Test giao diện trên máy ảo **xanh**; "Dựng, lint, unit test" **đỏ** nhưng hết treo (unit test chạy khoảng 4 phút thay vì quá 45 phút, không còn lỗi "Compose did not get idle"). 3 trên 443 test đỏ: `LockUiTest.createProgramNeverAsksPassword`, `LockUiTest.passwordOffRunsTickedActionsDirectly` (quá 5 giây chờ `created`), `SoSanhTest.changeDay` (chưa thấy nút "Đổi ngày hiện tại"). Lý do: phần chạy tiếp giờ về luồng chính, mà dưới Robolectric luồng chính chỉ chạy khi test cho nó rảnh; hai test chờ bằng `rule.waitUntil` với điều kiện là biến, test kia chụp ảnh sau một khoảng chờ cố định. Sửa ở Lần 2.

## Lần 2, 19/12/2026: sửa cách chờ của 3 test; Bước 2 (mục 18, 22, 25)

**Sửa test của Lần 1:**
- Thêm `ChoLuongChinh.kt` với `rule.waitMain { … }`: chờ điều kiện, mỗi vòng cho luồng chính chạy (`waitForIdle`) rồi mới xét. `LockUiTest` (2 chỗ) và test mới dùng cách chờ này. `SoSanhTest.changeDay` chờ có nút "Đổi ngày hiện tại" rồi mới bấm. Không bỏ, không nới điều kiện của test nào.

**Mục 18 (thông báo):**
- Thông báo cảnh báo hằng ngày dùng mã PendingIntent riêng `Checks.REQ_WARN = 104`; nút "Bật lại chuông" giữ `Scheduler.REQ_RESUME = 103`. Trước đây dùng chung 103 nên cái tạo sau đè nội dung cái trước.
- Đang tạm tắt thì hẹn một báo thức lúc hết tạm tắt (`Maint.schedulePauseEnd`, mã 111, lệnh `ACTION_PAUSE_END`, gọi sau mỗi lần hẹn chuông). Báo thức chạy thì `MaintReceiver` chỉ hẹn lại chuông (`Maint.onAlarm`, không chạy việc nền 0h/20h), thông báo cố định bỏ dòng "Đang tạm tắt chuông đến…" và nút Bật lại chuông. Không còn tạm tắt thì hủy báo thức đó.
- Bảng Tạm tắt: "1 giờ" tính từ lúc bấm Tạm tắt (sau cả bước hỏi mật khẩu), không phải lúc mở bảng.

**Mục 22:**
- Chạy thử nhanh: nhãn ngày khóa dùng tên ngày thật (`quickDayLabel`: Ngày -1, Ngày 0 hay tên tự đặt), không theo vị trí trong danh sách.
- `Courses.changeDay`: đọc lại khóa từ cơ sở dữ liệu rồi chỉ đổi ngày bắt đầu (bản khóa giữ trên màn có thể chưa có bản chạy riêng, ghi đè sẽ làm mất bản riêng); xong thì tạo bản riêng nếu khóa vừa thành đang chạy.

**Mục 25:**
- `ProgramOps.deleteDay` đọc lại chương trình từ cơ sở dữ liệu như `insertDay`. Làm thêm cho `renameDay`, `setStart` (cùng kiểu lỗi: dùng bản chương trình cũ trên màn thì ghi lại nhãn ngày, số ngày cũ).

**Test mới** (`LoiNhoTest`): nút Bật lại chuông giữ đúng lệnh sau thông báo cảnh báo, hai mã khác nhau; hết tạm tắt thì thông báo bỏ dòng tạm tắt và không còn báo thức; "1 giờ" đủ 1 giờ tính từ lúc bấm; nhãn Chạy thử nhanh có "Ngày -1"; đổi ngày khóa bằng bản khóa cũ vẫn giữ bản chạy riêng; xóa hai ngày liên tiếp bằng bản chương trình cũ vẫn đúng số ngày, nhãn, ngày bắt đầu khóa và chuông.

**Không đổi:** giao diện, câu chữ, dữ liệu.

**Kết quả:** Kiểm thử `fa29d9a` (run 50476390971): Test Worker **xanh**; unit **đỏ** 2/449: `KhoAmThanhTest.usesSavedListWhenOffline` (sau khi tắt máy chủ giả vẫn đọc được danh sách: cổng vừa đóng bị dùng lại, test chập chờn có sẵn), `LoiNhoTest.oneHourPauseCountsFromTheTap` (test mới: bấm nút Tạm tắt bằng chạm tọa độ trong bảng nổi không ăn); máy ảo **đỏ** 1/13: `UiFlowTest.typeTimeWithPhoneKeyboardThenSave` (quá 10 giây chưa thấy chuông 03:47 trong dữ liệu; Lần 1 cùng test xanh, chưa rõ nguyên nhân, theo dõi ở các lần chạy lại). 5 test mới khác của Bước 2 xanh; `LockUiTest`, `SoSanhTest` đã sửa ở Lần 2 xanh.

## Lần 3, 19/12/2026: sửa test của Lần 2; Bước 1 (mockup); Bước 3 (mục 14, 15, 16, 24)

**Sửa test của Lần 2:**
- `KhoAmThanhTest.usesSavedListWhenOffline`: sau khi tắt máy chủ giả, trỏ danh sách sang cổng 1 trên máy (không có gì nghe) để chắc là không có mạng. Điều kiện kiểm giữ nguyên.
- `LoiNhoTest.oneHourPauseCountsFromTheTap`: bấm nút qua thao tác ngữ nghĩa (như `RaSoatThu5Test.pickDeleteProgram`), chờ `pauseUntil` được ghi; quá giờ thì ghi rõ màn đang hiện gì.

**Bước 1:** `ban-giao/mockup-v1.3.1/mockup-1.3.1.html` (và ảnh `.png`): M1 Hôm nay ngày chung hai khóa, M2 Lịch khóa báo trùng, M3 hộp mật khẩu và khối Mật khẩu, M4 Đã sang ngày mới, M5 Chuông đang kêu khi cài bản mới, M6 Nhạc này đã có; bảng câu chữ Việt, Anh. AI tự duyệt theo ủy quyền. Lời hướng dẫn soạn ở Bước 9.

**Mục 14:** thư mục tạm của Hoàn tác chuyển sang `dps().filesDir/undo` (cùng vùng với thư mục nhạc). `BellOps.moveFile`: đổi chỗ, không được thì chép rồi mới xóa bản gốc; chép lỗi thì để file ở chỗ cũ (không xóa) cho tới khi chốt. Dọn cả thư mục tạm cũ trong `cacheDir`.

**Mục 15:** `Backup.load` giải nén nhạc vào `dps().filesDir/nhap-…` (cùng vùng với thư mục nhạc) trước khi ghi dữ liệu; lỗi chép (hết chỗ, file hỏng) thì báo "Không chép được nhạc trong file sao lưu… Dữ liệu đang có giữ nguyên." và không nhập. Ghi dữ liệu xong mới đổi chỗ nhạc vào thư mục nhạc (không chép lại). Mở app thì dọn chỗ giải nén còn sót.

**Mục 16:** thêm một file giống hệt nhạc đã có (so dung lượng rồi mã băm SHA-256, không so tên) thì hỏi bằng hộp M6 ("Nhạc này đã có", Hủy / Vẫn thêm); thêm nhiều file thì bỏ qua file trùng và ghi "Bỏ qua %d file đã có: …". Việc nền hằng ngày dọn file trong thư mục nhạc không thuộc nhạc nào, cũ hơn 1 ngày (bỏ qua `.part`, bài kho).

**Mục 24:** `Maint.playableDuration`: không đọc được thời lượng từ thông tin file thì mở thử bằng MediaPlayer; chỉ báo lỗi khi không phát được. Dùng khi thêm nhạc và khi điền thời lượng còn thiếu.

**Test mới** (`NhacSaoLuuTest`): xóa nhạc rồi Hoàn tác giữ file và chuông; chuyển file lỗi thì bản gốc còn; nhập file sao lưu hỏng giữa phần nhạc thì dữ liệu và thư mục nhạc giữ nguyên; nhập file tốt thì nhạc về đúng chỗ, không còn chỗ giải nén; nhận ra nhạc trùng theo nội dung; dọn file bỏ dở mà giữ file đang dùng, đang tải, bài kho, file mới; thời lượng lấy từ trình phát khi thông tin file không có.

**Không đổi:** dữ liệu, các màn khác. Giao diện mới: hộp M6.

## Lần 3b, 19/12/2026: sửa test máy ảo bấm Lưu; câu lệnh bàn giao cho AI khác

**Nguyên văn yêu cầu (19/12/2026):**

```
Đẩy các file lên và tạo câu lệnh để bàn giao cho AI khác tiếp tục làm việc

Kể cả nói về bản 1.4 nhé
```

**Kết quả Kiểm thử của Lần 3 (commit 1a1dd32):** run 50477365823 **xanh** cả 3 job (Dựng, lint, unit test; Test giao diện trên máy ảo; Test Worker Cloudflare). Test máy ảo bấm Lưu lần này cũng xanh (lỗi ở Lần 2 là chập chờn), vẫn sửa cho chắc ở Lần 3b.

**Đã sửa:**
- `androidTest/UiFlowTest.typeTimeWithPhoneKeyboardThenSave` (đỏ ở Lần 2, run 50476390971: quá 10 giây chưa thấy chuông 03:47 trong dữ liệu; Lần 1 xanh). Nghi bàn phím đang đóng che nút Lưu ở cuối màn nên chạm theo tọa độ bị trượt. Bấm Lưu bằng thao tác ngữ nghĩa (`SemanticsActions.OnClick`) thay cho chạm; chờ lưu bằng `waitSaved`, quá 10 giây thì báo màn đang hiện gì (hộp "Vẫn lưu", "Chưa lưu thay đổi"…) để lần sau đỏ biết ngay nguyên nhân. Không bỏ bước nào của test.
- `ban-giao/LENH-TIEP-TUC.md`: viết lại câu lệnh tiếp quản cho AI khác, gồm cả phần bản 1.4.
- Thêm mục "Phương án Bước 4 (chưa viết mã)" dưới đây: thiết kế đã tìm hiểu xong cho mục 7, 13, 23.

## Lần 3c, 19/12/2026: hai lần "Thêm ngày" chạy chồng nhau (AI tiếp quản)

**Kết quả Kiểm thử của Lần 3b (commit be0253c):** run 50478142810: Test Worker và Test giao diện trên máy ảo **xanh** (gồm `UiFlowTest.typeTimeWithPhoneKeyboardThenSave` đã sửa); "Dựng, lint, unit test" **đỏ** 1/456: `CourseFlowTest.createCourseThenDaysThenBells` "Không thấy chữ: Ngày 2". Test bấm "Thêm ngày" hai lần liền; hai lần `ProgramOps.insertDay` cùng đọc số ngày cũ trước khi lần kia ghi xong, nên chỉ thêm được một ngày. Lỗi thật trong app (người dùng bấm nhanh hai lần cũng mất một ngày), không phải lỗi test; Lần 3 xanh vì lúc đó hai lần không chồng nhau.

**Sửa:** `ProgramOps` thêm khóa `dayLock` (Mutex): `insertDay`, `deleteDay`, `setStart`, `renameDay` chạy lần lượt; lần sau chờ lần trước ghi xong rồi mới đọc lại chương trình. `CourseFlowTest` giữ nguyên (bấm nhanh hai lần là đúng điều cần kiểm).

**Test mới:** `LoiNhoTest.addingDaysAtTheSameTimeAddsEveryDay` (5 lần thêm ngày chạy cùng lúc thêm đủ 5 ngày).

**Không đổi:** giao diện, câu chữ, dữ liệu.

**Kết quả:** Kiểm thử `d639956` (run 50478977304): Test Worker và Test giao diện trên máy ảo **xanh**; unit **đỏ** 1/457: `HomeModeTest.unsavedEditAsksBeforeGoingHome` (gõ chữ khi màn sửa chuông chưa đọc xong dữ liệu nên chưa có ô nhập; các lần trước xanh, test chập chờn). `CourseFlowTest` và test mới xanh. Sửa ở Lần 4.

## Lần 4, 19/12/2026: Bước 4 (mục 7, 13, 23): vị trí phát "Đổi theo ngày", tự sao lưu

Làm theo "Phương án Bước 4" dưới đây (đã viết mã), chỗ khác phương án ghi rõ.

**Mục 7 (Room v7 → v8):**
- `data/PlayPos.kt` mới: bảng `play_pos(bellId, part, idx, played)` (khóa chính bellId + part), DAO, và các hàm: `key` (chuông gốc `originId ?: id`), `withPos` (đè vị trí trong bảng lên JSON khi đọc), `strip` (JSON không vị trí), `markPlayed` (chuông kêu), `keepChosen` (chỉ ghi bài chọn tay ở màn sửa, khác lúc mở màn, nên chuông kêu trong lúc đang sửa không bị lùi), `copy`, `convert` (chuyển dữ liệu cũ).
- `Bell.originId` (cột mới, trống với mọi chuông khác bản riêng Hôm nay). `AppDb` version 8, `MIGRATION_7_8` gọi `PlayPos.convert`: vị trí trong JSON sang bảng, JSON về mục 0, chưa phát; bản riêng Hôm nay nối với chuông gốc khi khớp đúng một chuông (ngày, giờ, phút, tên, nhạc), lấy bên đi xa hơn (ngày phát muộn hơn).
- Đọc vị trí: `Plan.allBellsOn` (Scheduler, Hôm nay, Chạy thử nhanh dùng chung), `RingService` (chuông kêu và Chạy thử nhanh theo chương trình), màn sửa chuông (chuông mở và các chuông cùng ngày khi kiểm đè giờ). `TodayScreen.soundLabel` không cần vị trí nên không đổi. `Overlap` nhận chuông đã có vị trí từ nơi gọi.
- Ghi: `RingService` chỉ ghi `play_pos`, không cập nhật chuông. `BellOps.direct` lưu JSON không vị trí và ghi bài chọn tay. `Undo.restoreBell` lưu JSON không vị trí (vị trí cũ còn trong bảng theo id cũ).
- `Courses.copyProgram`: bản riêng Hôm nay đặt `originId`; bản chạy riêng của khóa chép dòng vị trí của chuông gốc (chỉ có khi chọn tay) với `played = -1`. `applyToRunning` cũng vậy.
- `TodayEdit`: `key` so chuông không tính vị trí; `toToday` giữ `originId` và vị trí lúc mở màn; `saveToSource` chép vị trí sang chuông mới của lịch gốc; `restore` (khóa đang chạy) giữ vị trí của chuông cũ cùng giờ, cùng tên (thêm so với phương án: trước đây khôi phục ngày giữa khóa làm chuông đó về bài 1).
- Việc dọn hằng ngày xóa dòng vị trí của chuông không còn (`PlayPosDao.deleteOrphans`).
- Sao lưu: `SCHEMA = 8`, thêm bảng `play_pos` (xóa trước khi nhập); dấu nội dung không tính `play_pos`; nhập file schema < 8 thì chạy `PlayPos.convert`.

**Mục 13:** `Backup.autoInto` giữ `AUTO_KEEP = 30` bản mới nhất trong thư mục tự sao lưu; bản giữ trong app (`truoc-cai-cloud`) không tính.

**Mục 23:** `data/AutoBackup.kt` mới: `AutoBackup.schedule` hẹn một việc WorkManager duy nhất (`tu-sao-luu`, giữ việc cũ nếu đã hẹn); `AutoBackupWorker` gọi `Backup.auto` và ghi `lastBackupDay` khi được. `Maint.run` chỉ hẹn việc. `Cloud.kt` và nút ở Cài đặt giữ như cũ.

**Sửa test của Lần 3c:** `HomeModeTest.unsavedEditAsksBeforeGoingHome` chờ có ô nhập (`rule.waitMain`) rồi mới gõ; chờ `HomeMode.guard` bằng `rule.waitMain` thay cho `rule.waitUntil` (điều kiện là biến). Không bỏ bước nào.

**Bước 0 gộp vào Lần 4:** AI tiếp quản quyết định (theo ủy quyền) không đẩy riêng sửa test này rồi chạy lại 2 lần trên Lần 3c, mà chạy Kiểm thử của Lần 4 rồi chạy lại thêm 2 lần bằng tay trên chính Lần 4; ba lần xanh thì đánh dấu cả Bước 0 và Bước 4.

**Test mới** (`ViTriPhatTest`): chuông kêu không đổi dữ liệu chuông và dấu sao lưu; sửa ở Hôm nay rồi qua ngày không lặp bài; lưu ngày Hôm nay vào lịch gốc không quay về bài 1; mỗi khóa đi từ bài 1 hoặc bài chọn tay; lưu ở màn sửa không lùi vị trí chuông vừa kêu; migration 7 → 8 giữ đủ dữ liệu và vị trí; nhập file sao lưu schema 7 giữ vị trí; giữ 30 bản sao lưu; sao lưu chạy bằng một việc nền.

**Không đổi:** giao diện, câu chữ.

**Kết quả:** Kiểm thử `5a1e7e4` (run 50479825018): Test Worker và Test giao diện trên máy ảo **xanh**; "Dựng, lint, unit test" **bị hủy** vì quá 45 phút: `CloudTest.pushUploadsOwnSoundThenBackupWithoutMusic` đỏ (còn chờ sao lưu schema 7, nay là 8 theo Bước 4), rồi sau 11:15 không còn dòng nào tới khi hết giờ (một test treo). Không tải được báo cáo test (máy của AI không vào được kho file của GitHub), nên chưa chắc test nào treo; nghi `ViTriPhatTest.autoBackupRunsAsOneBackgroundJob` (chờ WorkManager ngay trên luồng chính). Sửa ở Lần 4b.

## Lần 4b, 19/12/2026: sửa 2 test của Lần 4 (chỉ test)

**Nguyên văn lưu ý của chủ dự án (19/12/2026):**

```
Hãy luuw ý nên làm từng bước 1 không sẽ bị troonhf chép và ảnh hướng tốn token mà pahur swuar code nhiwuf
```

Hiểu là: làm từng bước một, mỗi lần đẩy một bước, xanh rồi mới sang bước sau. AI đã viết trước mã Bước 5, 6, 7 nhưng không đẩy; cất ngoài kho, đẩy lần lượt từng bước sau khi Bước 4 xanh.

- `CloudTest.pushUploadsOwnSoundThenBackupWithoutMusic`: chờ schema 8.
- `ViTriPhatTest.autoBackupRunsAsOneBackgroundJob`: hẹn việc ở luồng phụ, có giới hạn thời gian; luồng chính vẫn được chạy trong lúc chờ. Điều kiện kiểm giữ nguyên.

**Kết quả Lần 4b:** run 50484116161: Worker và máy ảo **xanh**; unit không còn test đỏ nhưng lại treo sau 12:01 (AI hủy run lúc 12:10). Vậy test treo không phải test WorkManager.

## Lần 4c, 19/12/2026: in tên test lúc bắt đầu, giới hạn 25 phút (chỉ cấu hình test)

- `app/build.gradle.kts`: testLogging in thêm sự kiện "started" (test nào có dòng bắt đầu mà không xong là test treo); task unit test dừng sau 25 phút để job còn kịp in log (job giới hạn 45 phút).
- Kết quả Lần 4c (run 50485645555): lỗi dựng file Gradle (`java.time` trong khối `android` bị hiểu là phần mở rộng `java`), cả 2 job dựng đỏ. Sửa ở Lần 4d: nhập `java.time.Duration` ở đầu file.

**Kết quả Lần 4d** (run 50485803643): Worker **xanh**; máy ảo **đỏ** vì không tải được thư viện từ Maven (`junit:4.13.2`, lỗi máy chủ, không do mã; chủ dự án dặn lỗi máy chủ thì đợi một lúc rồi mới chạy lại); unit dừng sau 25 phút: test treo là `ViTriPhatTest.savingWithoutChoosingKeepsProgressMadeWhileEditing` (test đầu tiên của lớp chạy, các lớp trước không có test đỏ).

## Lần 4e, 19/12/2026: ViTriPhatTest không đi qua hẹn lại chuông (chỉ test)

- Nghi: test tạo chương trình bằng `ProgramOps.create` (hẹn lại chuông, giữ khóa `Scheduler.lock`); một việc của test trước có thể còn giữ khóa đó trên luồng chính đã bỏ, nên test chờ mãi. Chưa chắc.
- `ViTriPhatTest` tạo và xóa chương trình thẳng trong cơ sở dữ liệu (`db.programs().insert`, `Courses.dropProgram`), không qua hẹn lại chuông. Điều kiện kiểm giữ nguyên. Còn treo thì log (in tên test) sẽ chỉ ra chỗ khác.

- Kết quả Lần 4e (run 50488648905): Worker xanh, máy ảo xanh; unit hết treo, chạy xong 466 test trong 5 phút 48 giây, đỏ 1: `ViTriPhatTest.autoBackupRunsAsOneBackgroundJob` (dòng 275, `lastBackupError` rỗng). Vậy nghi ngờ khóa `Scheduler.lock` là đúng chỗ treo.

## Lần 4f, 19/12/2026: lỗi tự sao lưu "chưa chọn thư mục" không được ghi lại (lỗi thật của app)

- Test đỏ ở Lần 4e chỉ ra lỗi thật: `Backup.auto` trả về sớm khi chưa chọn thư mục hoặc không mở được thư mục, nên không ghi `lastBackupError`; Quản trị không hiện lỗi, người dùng tưởng vẫn đang tự sao lưu.
- Sửa `Backup.auto`: mọi kết quả (kể cả hai lỗi trên) đều ghi vào `lastBackupError`; sao lưu được thì xóa lỗi như cũ. Test giữ nguyên.

- Kết quả Lần 4f (run 50489659446): xanh cả 3 phần. Chạy lại bằng tay 2 lần, lần lượt (Bước 0): run 50490539456 và 50491239244, cả hai xanh đủ 3 phần. Xong Bước 0 và Bước 4.

## Lần 5, 19/12/2026: Bước 5 (mục 9, 10, 11, 20, 21): chuông kêu, Lịch sử, chồng giờ qua 0:00

- Mục 11: tới giờ chuông mà đang có chuông khác kêu thì `RingService` kiểm chuông mới còn và đang bật (`ringable`) rồi mới cắt; đã tắt hoặc xóa sau khi hẹn thì chuông đang kêu kêu tiếp.
- Mục 21: âm lượng gốc (`Prefs.volRestore`) và chuông đang kêu (`ringingName`, `ringingAt`) ghi ngay ra máy (commit). Dịch vụ bị hủy khi chuông còn kêu thì Lịch sử ghi "Bị ngắt" / "Cut off" (trạng thái `interrupted`). App bị tắt hẳn không kịp dọn thì lần mở app sau hoặc lần dịch vụ chạy lại (`RingService.recover`, gọi ở `App.onCreate` và `RingService.onCreate`) trả âm lượng, Không làm phiền và ghi Lịch sử đúng một lần. `Dnd.restore` chỉ trả khi máy còn ở "Chỉ báo thức" như app đặt.
- Mục 10: `Scheduler` ghi chuông đang hẹn (`Prefs.armedAt`, `armedName`); sửa lịch (chế độ EDITED) mà chuông đó đã qua giờ chưa kêu thì ghi Lịch sử "Bị lỡ" trước khi dời mốc đã kiểm tra.
- Mục 9: `Overlap.Around` gồm chuông ngày trước, ngày sau (khóa thiền dừng ở hai đầu; chương trình khác chạy vòng; Hôm nay theo ngày lịch). Dấu ⚠ và hộp khi Lưu so cả với chuông ngày kia, tên ghi thêm " (hôm trước)" / " (hôm sau)". Dùng ở màn chương trình, Hôm nay, sửa chuông.
- Mục 20: cài bản cập nhật khi chuông thật đang kêu (không tính nghe thử, Chạy thử nhanh) thì hiện hộp "Chuông đang kêu" (mockup M5), chọn "Vẫn cài" hoặc "Để sau".
- Test mới: `ChuongKeuTest` (6 test, mỗi mục ít nhất một test).
- Mã Bước 5, 6, 7 viết sẵn một lần trước đó nhưng chưa đẩy; theo lời chủ dự án làm từng bước, lần này chỉ đẩy phần Bước 5.

- Kết quả Lần 5 (run 50492175850): Worker xanh, máy ảo xanh; unit 472 test, đỏ 1: `HistoryLangTest.oldRowsFollowTheAppLanguage` không thấy dòng của nó trên màn Lịch sử. Nguyên nhân: `ChuongKeuTest` (chạy trước, cùng JVM, cùng cơ sở dữ liệu) để lại dòng Lịch sử có giờ chuông ngày mai; màn Lịch sử xếp theo giờ chuông nên các dòng đó đứng đầu, đẩy dòng của `HistoryLangTest` ra khỏi màn hình.

## Lần 5b, 19/12/2026: ChuongKeuTest dọn dòng Lịch sử của nó (chỉ test)

- `ChuongKeuTest` nhớ id Lịch sử lớn nhất lúc bắt đầu, xong mỗi test xóa các dòng mới hơn (xóa hai lần vì ghi Lịch sử chạy nền). Không sửa `HistoryLangTest`, không đổi mã app.

- Kết quả Lần 5b (run 50493057782): unit xanh (hết lỗi `HistoryLangTest`), Worker xanh; máy ảo đỏ 1 test `UiFlowTest.createCourseAddDaysThenBellsThenSchedule` (quá 10 giây, máy ảo báo lỗi ColorBuffer), mã app y như Lần 5 mà Lần 5 máy ảo xanh nên coi là chập chờn. Chờ 2 phút rồi chạy lại job lỗi: xanh cả 3 phần. Xong Bước 5.

## Lần 6, 19/12/2026: Bước 6 (mục 5, 8, 19): tên chuông, lưu sau 0:00, bấm thông báo khi đang sửa

- Mục 5: để trống ô Tên thì lưu "Chuông" / "Bell", gợi ý "Để trống: Chuông". `BellOps.isAutoName` nhận cả "Chuông", "Bell" và dạng cũ "Chuông HH:MM"; `fixAutoNames` (chạy lúc dọn hằng ngày) đổi dạng cũ thành "Chuông" / "Bell", đổi giờ không còn đổi tên.
- Mục 8 (mockup M4): mở sửa chuông từ Hôm nay của một ngày, bấm Lưu khi đã sang ngày khác thì hỏi "Đã sang ngày mới" (Ở lại / Không lưu / Lưu). Lưu thì áp dụng cho chuông tương ứng hôm nay (`TodayRetarget`: cùng chuông gốc, hoặc cùng giờ cùng tên; không có thì thêm chuông mới vào ngày hôm nay).
- Mục 19: bấm thông báo (mở Kiểm tra, Lịch khóa thiền, Bật lại chuông) khi đang sửa dở thì đi qua `HomeMode.guard`, hỏi như nút Home, không bỏ thay đổi.
- Test mới: `SuaChuongTest` (tên trống, đổi tên cũ, đổi giờ không đổi tên, lưu sau 0:00 cả phần chọn chuông và hộp hỏi) và `ThongBaoKhiSuaTest` (bấm thông báo khi đang sửa dở chuông; lịch khóa dùng chung `HomeMode.guard` nên không viết test riêng).
- Thay test theo quyết định: `RaSoatThu5Test.autoNamesFollowTheTime` (tên đổi theo giờ, cách của bản 1.3) đổi thành `autoNamesBecomePlainBell`; `editorLeavesAutoNameEmpty` chờ gợi ý mới "Để trống: Chuông". Lý do: mục 5 của bản 1.3.1 bỏ cách tên đổi theo giờ.

- Kết quả Lần 6 (run 50494545808): Worker xanh, máy ảo xanh; unit đỏ vì máy chủ Maven không trả thư viện (`junit:4.13.2`, `robolectric:4.14.1`…), không do mã. Chờ 5 phút rồi chạy lại: xanh cả 3 phần. Xong Bước 6.

## Lần 6b, 19/12/2026: bản thử 1.3.1-thu1 (chỉ tài liệu)

- Dựng bằng workflow "Dựng APK" trên nhánh `ban-1.3.1` (run 50496516534, số lần dựng 39), `phien_ban=1.3.1-thu1`, `ban_thu=true`: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.3.1-thu1 (bản thử, Latest vẫn là v1.3).
- Đã tải APK về kiểm: gói `vn.chuongthien.app`, versionCode 139 (bản 1.3 là 138), versionName `1.3.1-thu1`; chứng chỉ ký trùng bản 1.3; SHA-256 `318e91ff33773b1ef577807c55e6583cb075447588beabb066ad15f69e898dae` trùng `latest.json` của kênh thử (cả link chính và link dự phòng đều báo versionCode 139).

## Lần 7, 19/12/2026: Bước 7 (mục 1, 3, 4): mật khẩu theo phiên

- Mục 1: bỏ "Nhớ mật khẩu 10 phút" (công tắc, nút ?, `Prefs.rememberPw`, phần đếm 10 phút ở `Admin`; file sao lưu cũ có mục này thì bỏ qua). Thêm `Session` (`data/Lock.kt`): nhập đúng mật khẩu khi đang ở trong một chương trình (hoặc màn Hôm nay của một ngày) thì các lần sửa sau ở đó không hỏi lại, cho tới khi rời chỗ đó, sang ngày khác (Hôm nay) hoặc app ra nền (`MainActivity.onStop`). `MainActivity` đặt chỗ đang ở theo màn (`sessionScope`). `Gate` có `requireToday`, `requireProgram` dùng phiên, `passed`; việc hỏi mỗi lần (xóa chương trình, việc với khóa thiền, sao lưu, Tạm tắt, nhạc, loa…) không dùng phiên; menu từ danh sách chương trình hỏi mỗi lần. Hộp mật khẩu ghi dòng chữ theo trường hợp (mockup M3), việc hỏi mỗi lần thì không có dòng đó.
- Mục 3: máy cài mới (chưa cập nhật lần nào) tích sẵn thêm Tạm tắt chuông và Âm lượng, loa (`Act.NEW_DEVICE`); máy lên từ bản cũ giữ danh sách đã có.
- Mục 4: cài bản sao lưu từ cloud giữ danh sách việc cần mật khẩu của máy (`Backup.DEVICE_PREFS` thêm `locked`).
- Test: `MatKhauPhienTest` (12 test, có `MatKhauRaNenTest`) thay `RememberPasswordTest` (đã xóa vì tính năng Nhớ mật khẩu 10 phút bị bỏ theo quyết định mục 1). Sửa `HelpTest` (bỏ nút ? của công tắc đã bỏ), `SuaGiaoDienTest` (không còn đếm công tắc xám của nó), `LockUiTest` (`Admin.lock()` thay bằng `Session.lock()`).
- Lời hướng dẫn quản trị còn nói về Nhớ mật khẩu 10 phút: sửa ở Bước 9 (app và `ban-giao/huong-dan/` sửa cùng lúc).

- Kết quả Lần 7 (run 50497261720): Worker xanh, máy ảo xanh; unit 482 test, đỏ 1: `HomeModeTest.adminOpensAdminGuide` bấm nút ? theo thứ tự (nút thứ 5), mà công tắc Nhớ mật khẩu 10 phút cùng nút ? của nó đã bỏ nên nút đó thành nút khác.

## Lần 7b, 19/12/2026: HomeModeTest bấm đúng nút ? của khối Màn hình chính (chỉ test)

- Nút ? của khối Màn hình chính giờ là nút thứ 4 (trước là thứ 5). Điều kiện kiểm giữ nguyên.

- Kết quả Lần 7b (run 50498035668): xanh cả 3 phần. Xong Bước 7.

## Lần 8, 19/12/2026: Bước 8 (mục 6): hai khóa chung một ngày ở chỗ nối

- `Courses.clash(ctx, chương trình, ngày đầu, ngày cuối)`: so với từng khóa chưa xong, trả về trường hợp nặng nhất: `DAYS` (chung từ 2 ngày, hoặc không phải chỗ nối: ngày cuối khóa trước là ngày đầu khóa sau), `BELLS` (chung đúng một ngày ở chỗ nối nhưng có chuông khóa trước, tính cả độ dài bài kiểu dài nhất, chưa xong lúc chuông đầu khóa sau bắt đầu, hoặc giờ chuông không đứng trước giờ chuông đầu khóa sau), `SHARE` (chung hợp lệ). Tính cả chuông đang tắt để Hôm nay chia nhóm đúng.
- `Plan.of`: hai khóa cùng đang chạy (ngày chung) thì chia ngày: khóa trước từ 0:00 tới giờ chuông đầu của khóa sau, khóa sau từ đó tới hết ngày. Ngày chính (`main`) là khóa sau. `DayPlan.shared`; `rest` của ngày chung là null.
- Xếp lịch, Bắt đầu khóa ngay, Đổi ngày hiện tại: thẻ theo mockup M2 (`ClashCard`): chung hợp lệ thì dòng báo "khóa đó kêu đến…, khóa này kêu từ…", vẫn lưu được; trùng chuông hoặc chung từ 2 ngày thì thẻ đỏ, nút Lưu xám. `Courses.changeDayConflict` trả về `Clash`.
- Sửa chương trình (thêm, xóa, chép ngày, đặt ngày bắt đầu khóa) và lưu chuông (mọi đường qua `BellSaver`): chạy trong `Courses.checked`, làm phát sinh cặp khóa trùng mới thì hoàn lại cả giao dịch, báo bằng câu đã duyệt ("Không đổi được: khóa … sẽ trùng chuông với khóa … ở ngày …" / "Giờ này trùng chuông … của khóa … ở ngày chung …"); màn sửa chuông vẫn mở.
- Hôm nay ngày chung (mockup M1): dòng dưới tiêu đề "<ngày> · Hai khóa chung ngày này"; mỗi nhóm chuông có dòng "<khóa> (<ngày khai giảng>) · Ngày <n> · đến <giờ hết bài cuối>" / "… · từ <giờ chuông đầu>".
- `Courses.running` theo giờ ở ngày chung (trước giờ chuông đầu khóa sau là khóa trước); `runningOf` xét mọi khóa đang chạy (thẻ khóa đang chạy, Áp dụng cho khóa đang chạy). Báo "khóa đã kết thúc" (`Maint.afterBell`): ngày chung thì chuông cuối của khóa trước không báo về Chế độ mặc định, chỉ đánh dấu đã báo. Khóa sau chỉ một ngày (cũng kết thúc ngày đó) thì không có thông báo kết thúc: ghi lại, chưa sửa.
- Test mới `HaiKhoaTest` (6 test): ngày chung đúng hai phần; chuông trùng không cho xếp; chung 2 ngày hay nằm giữa không cho; thêm ngày làm trùng không lưu; dời giờ chuông ở ngày chung làm trùng không lưu (dời sang giờ không trùng thì lưu được); Dừng khóa trước ở ngày chung, Chế độ mặc định sau khóa sau. `CourseStartTest.changeDayCannotOverlapNextCourse` giữ nguyên điều kiện (khóa sau cách 1 ngày).

- Kết quả Lần 8 (run 50499322502): Worker xanh, máy ảo xanh; unit: `HaiKhoaTest` qua cả 6 test, nhưng mọi test giao diện chạy sau nó (từ `HelpTest`) lỗi "Compose did not get idle" 60 giây mỗi test, job treo; đã hủy lần chạy (chủ dự án cũng báo lần chạy hỏng).

## Lần 8b, 19/12/2026: HaiKhoaTest gửi thông báo trạng thái Compose (chỉ test)

- `ProgramOps.clashMsg` là trạng thái Compose. `HaiKhoaTest` ghi nó ngoài màn hình (không có Compose chạy) nên còn thay đổi chưa gửi; các test giao diện sau đó chờ Compose rảnh mãi. Sửa: `HaiKhoaTest` gọi `Snapshot.sendApplyNotifications()` sau khi ghi (như `HistoryLangTest` đã làm). Điều kiện kiểm giữ nguyên.

- Kết quả Lần 8b (run 50501352050): vẫn treo y như Lần 8: `HaiKhoaTest` qua cả 6 test, rồi từ `HelpTest` (chỉ vẽ màn Quản trị, không dùng mã Bước 8) mọi test giao diện chờ 60 giây "Compose did not get idle". Gửi thông báo trạng thái không đủ. Đã hủy lần chạy.

## Lần 8c, 19/12/2026: câu báo trùng khóa dùng StateFlow, không dùng trạng thái Compose

- Chỗ kẹt: `HaiKhoaTest.addingADayThatMakesCoursesOverlapIsRejected` là test đầu tiên ghi `ProgramOps.clashMsg` (trạng thái Compose `mutableStateOf`) từ ngoài màn hình. Ghi trạng thái Compose ở một lớp thường trước test giao diện thì các test giao diện chạy sau trong cùng JVM báo "Compose did not get idle" (lỗi đã biết khi chạy Robolectric cả bộ test; đổi sang `MutableStateFlow` thì hết).
- Sửa: `ProgramOps.clashMsg` và `BellSaver.clash` đổi sang `MutableStateFlow`, màn hình đọc bằng `collectAsState`. Bỏ phần gửi thông báo của Lần 8b trong `HaiKhoaTest`. Điều kiện kiểm giữ nguyên.

- Kết quả Lần 8c (run 50502927233): hết treo, unit chạy xong 488 test trong 6 phút 14 giây, Worker xanh, máy ảo xanh; đỏ 1: `LuongChinhTest.everyScreenCollectsOnTheMainThread` (quy tắc của dự án: mọi `collectAsState` ở màn hình phải chạy ở `UiMain`; 3 chỗ đọc câu báo trùng khóa mới thiếu).

## Lần 8d, 19/12/2026: đọc câu báo trùng khóa ở luồng chính

- 3 chỗ `collectAsState()` của Lần 8c thêm `UiMain` như mọi màn khác.

- Kết quả Lần 8d (run 50503915348): xanh cả 3 phần. Xong Bước 8.

## Lần 9, 19/12/2026: Bước 9: lời hướng dẫn bản 1.3.1 (VI, EN)

- AI soạn và tự duyệt theo ủy quyền. File đã duyệt: `ban-giao/huong-dan/huong-dan-su-dung-v1.3.1.md`, `huong-dan-su-dung-v1.3.1-en.md`, `huong-dan-quan-tri-v1.3.1.md`, `huong-dan-quan-tri-v1.3.1-en.md`; app dùng nguyên văn (`app/src/main/assets/`). `GuideTest`, `GuideEnTest`, `HomeModeTest` so với bản v1.3.1. Bản v1.3 giữ nguyên để đối chiếu.
- Hướng dẫn quản trị: phần Mật khẩu bỏ Nhớ mật khẩu 10 phút, thêm "Nhập một lần cho mỗi chỗ" (mục 1); máy cài mới chọn sẵn Tạm tắt, Âm lượng và loa (mục 3); cài từ cloud giữ danh sách việc cần mật khẩu (mục 4); tự sao lưu chạy nền, giữ 30 bản, báo lỗi đỏ (mục 13, 23).
- Hướng dẫn sử dụng: tên trống là "Chuông" (mục 5); lưu sau 0:00 thì hỏi, bấm thông báo khi đang sửa thì hỏi (mục 8, 19); chồng giờ với ngày trước, ngày sau và chuông đã tắt không ngắt chuông đang kêu (mục 9, 11); hai khóa chung một ngày (mục 6); tự sao lưu giữ 30 bản (mục 13); hỏi khi cài bản mới lúc chuông đang kêu (mục 20).
- Lời nút ? của Tự sao lưu mỗi ngày (Cài đặt) sửa theo: "Mỗi ngày sau 0:00…", "Giữ 30 bản mới nhất…"; `HelpTest` chờ câu mới.

- Kết quả Lần 9 (run 50505078053): xanh cả 3 phần. Xong Bước 9.

## Lần 9b, 19/12/2026: bản thử 1.3.1-thu2 (chỉ tài liệu)

- Dựng bằng "Dựng APK" trên `ban-1.3.1` (run 50505945153, số lần dựng 40), `phien_ban=1.3.1-thu2`, `ban_thu=true`: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.3.1-thu2.
- Đã tải APK về kiểm: versionCode 140, versionName `1.3.1-thu2`, chứng chỉ ký trùng bản 1.3; SHA-256 `cc85f0d198cce6527e0f3693d4474e7ea735a3053257e60213cbb4f16e6d4e9e` trùng `latest.json` kênh thử (link chính và dự phòng đều versionCode 140).
- Theo ủy quyền, AI tự duyệt ghi chú phát hành và dựng bản 1.3.1 chính thức ngay sau (Bước 10). AI không dùng thử được trên máy thật; chủ dự án dùng thử bản chính thức.

## Lần 10, 19/12/2026: phát hành bản 1.3.1 (chỉ tài liệu)

- Dựng bằng "Dựng APK" trên `ban-1.3.1` (run 50506353551, số lần dựng 41), `phien_ban=1.3.1`, `ban_thu=false`, ghi chú phát hành AI tự duyệt theo ủy quyền. Release: https://github.com/KeyMagic24711/app-chuong-vipassana/releases/tag/v1.3.1, là Latest.
- Đã tải APK về kiểm: gói `vn.chuongthien.app`, versionCode 141 (1.3 là 138), versionName `1.3.1`; chứng chỉ ký trùng bản 1.3; SHA-256 `0e170e718e01c3c0e0fa07cae4a4ab45153b6295a367ede3c1339cd0065c4382` trùng `latest.json` của kênh chính thức và kênh thử (link chính và dự phòng đều versionCode 141).
- Còn ghi lại, chưa sửa (chờ chủ dự án): ngày chung hai khóa mà khóa sau chỉ có một ngày thì không có thông báo "khóa đã kết thúc" (Lần 8). AI không dùng thử được trên máy thật; chủ dự án dùng thử bản này.
- Hết ủy quyền. Dừng, chờ chủ dự án.

## Phương án Bước 4 (đã viết mã ở Lần 4)

AI trước đã đọc mã và chốt cách làm như sau (theo ủy quyền). AI tiếp quản có thể theo luôn, thấy chỗ sai so với mã thì sửa và ghi lại.

**Mục 7: vị trí phát của chuông "Đổi theo ngày" (Room v7 → v8).**
- Hiện tại: vị trí (`Part.idx`, `Part.played`) nằm trong JSON cột `bell.parts`; `RingService.kt` (khoảng dòng 393–400) ghi lại cả chuông mỗi lần phát. Bản riêng Hôm nay (chương trình có `forDay`, tạo bởi `Courses.copyProgram` qua `TodayEdit.toToday`) có chuông riêng, không biết chuông gốc là chuông nào nên vị trí tách đôi.
- Thêm cột `bell.originId` (Long?, mặc định null): chỉ chuông của bản riêng Hôm nay mới có, trỏ về chuông gốc. Đặt trong `copyProgram` khi `forDay != null` (`originId = b.originId ?: b.id`); `TodayEdit.toToday` giữ `originId` cho cả chuông cũ và chuông mới; `EditBellScreen` tạo `draft` phải giữ `originId = original?.originId` (hiện `draft` dựng `Bell(...)` mới nên sẽ mất). `TodayEdit.saveToSource` chép vào lịch gốc thì `originId = null` và chuyển vị trí từ `originId` sang id chuông mới (không thì lịch gốc quay về bài 1).
- Thêm bảng `play_pos(bellId, part, idx, played)`, khóa chính (bellId, part). Chuông dùng vị trí của `originId ?: id`.
- JSON `idx/played` chỉ còn là dữ liệu cũ: app ghi mới luôn `idx = 0, played = -1`. Lúc đọc: có dòng `play_pos` thì dùng, không có thì dùng JSON (file sao lưu cũ). Nhờ vậy phát chuông không đổi dữ liệu chuông, `TodayEdit.same` không còn báo "khác lịch gốc" sai.
- Chỗ phải lấy vị trí từ bảng (tìm bằng `Ext.parse`, `itemOn`, `choose`, `played(`): `RingService` (dòng ~393, ~400 đổi sang ghi `play_pos`; ~466), `Scheduler.kt` ~81, `Overlap.kt` ~16, `TodayScreen.kt` ~92, `EditBellScreen.kt` ~258 (nạp), ~798/~802/~958 (chọn tay: lưu vào `play_pos` khi bấm Lưu, qua `BellOps.direct`).
- Khóa thiền: `Courses.ensureCopies` tạo bản chạy riêng thì chép dòng `play_pos` của chuông gốc (chỉ có khi người dùng chọn tay) với `played = -1`; không có thì bắt đầu từ bài 1. Khóa sau không đi tiếp vị trí của khóa trước.
- Migration 7 → 8: tạo bảng và cột; chuyển `idx/played` trong JSON sang `play_pos` rồi đưa JSON về `idx 0, played -1`; bản riêng Hôm nay đang có thì nối với chuông gốc theo (ngày, giờ, phút, tên, nhạc) nếu khớp đúng một chuông, lấy vị trí đi xa hơn. Viết thành một hàm dùng chung cho migration và nhập file sao lưu cũ.
- Sao lưu (`data/Backup.kt`): `SCHEMA = 8`; xuất và nhập thêm bảng `play_pos` (xóa trước khi nhập); `fingerprint` không tính `play_pos`; nhập file schema < 8 thì chạy hàm chuyển vị trí ở trên.

**Mục 13:** `Backup.autoInto` tạo file xong thì xóa các bản cũ, giữ 30 bản mới nhất trong thư mục tự sao lưu (`autoFiles(dir).drop(30)`). Bản giữ trong app (`truoc-cai-cloud`, tối đa 3) nằm thư mục khác, không tính.

**Mục 23:** hiện `Maint.kt` ~113 gọi `Backup.auto` ngay trong receiver. Đổi thành hẹn một việc WorkManager duy nhất (`enqueueUniqueWork`, như `data/MissingSounds.kt` đã làm, bọc `runCatching` vì test không dựng WorkManager); worker gọi `Backup.auto` và ghi `lastBackupDay`. `Cloud.kt` ~279 và nút ở `SettingsScreens.kt` ~354 giữ như cũ.

**Test cần có** (theo kế hoạch Bước 4): `MigrationTest` v7 → v8 giữ đủ dữ liệu và vị trí; sửa ở Hôm nay rồi qua ngày không lặp bài; lưu ngày Hôm nay vào lịch gốc không quay về bài 1; khóa mới bắt đầu từ bài 1; phát chuông không tạo bản sao lưu mới; quá 30 bản thì bản cũ nhất bị xóa; file sao lưu schema 7 vẫn nhập được và giữ vị trí.
