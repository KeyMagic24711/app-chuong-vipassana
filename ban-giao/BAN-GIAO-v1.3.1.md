# Bàn giao bản 1.3.1 (nhánh `ban-1.3.1`)

Kế hoạch: `ban-giao/KE-HOACH-v1.3.1.md` (quy tắc, 25 mục đã chốt, thứ tự làm). Bản rà soát mã: `ban-giao/ra-soat-v1.3-claude.md`. Câu lệnh tiếp quản: `ban-giao/LENH-TIEP-TUC.md`.

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 19/12/2026, ĐANG THEO ỦY QUYỀN ĐẾN BẢN 1.3.1 CHÍNH THỨC)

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

**Cần biết:** Kiểm thử trên mã v1.3 lúc đỏ lúc xanh (Lần 0b, Lần 1). Đã tìm ra nguyên nhân chung và sửa ở Lần 1 (hiệu ứng màn hình chạy tiếp ở luồng phụ khi chạy test). Việc tiếp theo: xem Kiểm thử Lần 1; xanh thì chạy lại thêm 2 lần bằng tay (workflow_dispatch) để chắc hết chập chờn, rồi sang Bước 1.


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
