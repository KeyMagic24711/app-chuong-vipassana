# Kế hoạch bản 1.3.1 (lập 19/12/2026)

Gốc: bản 1.3 chính thức (tag `v1.3`, Latest, phát hành 18/12/2026). Nhánh `ban-1.3.1` tạo từ đầu nhánh `ban-1.3` (commit `9b5dabb`, đúng tag `v1.3`).
Nguồn: bản rà soát mã `ban-giao/ra-soat-v1.3-claude.md` và các quyết định chốt ngày 19/12/2026 (mục 3).

**Đang theo ủy quyền đến bản 1.3.1 chính thức (19/12/2026)**: AI tự duyệt mọi việc trong kế hoạch này; ra xong 1.3.1 thì dừng, chờ duyệt. Kế hoạch bản 1.4 đã ghi ngày 19/12/2026 ở nhánh `ban-1.4` (`ban-giao/KE-HOACH-v1.4.md`): làm sau khi 1.3.1 phát hành, không đổi thứ tự dưới đây.

## 1. Quy tắc (giữ như bản 1.3)

- Trả lời bằng tiếng Việt, ngắn gọn. Chủ dự án đặt yêu cầu và duyệt.
- Màn mới hoặc đổi bố cục phải vẽ mockup để duyệt trước. Câu chữ mới phải duyệt trước.
- Theo ủy quyền 19/12/2026, AI tự duyệt mockup, câu chữ, lời hướng dẫn, đẩy mã và dựng bản đến hết bản 1.3.1. Mỗi lần chỉ đẩy **một nhánh, một lượt**, chờ Kiểm thử chạy hết rồi mới đẩy tiếp (đẩy tiếp cùng nhánh khi chưa xong thì lượt cũ bị hủy). Gom lỗi, sửa một lần. Báo mọi kết quả Kiểm thử, kể cả lần bị hủy.
- **Kiểm thử chạy trên GitHub Actions** (workflow "Kiểm thử"), không chạy ở máy. Lần đẩy chỉ đổi tài liệu trong `ban-giao/` (trừ `ban-giao/huong-dan/`) hay `README.md` thì không chạy Kiểm thử (sửa workflow 19/12/2026 theo yêu cầu).
- Quản trị không bao giờ hỏi mật khẩu; chỉ mở bằng chạm 10 lần dòng Phiên bản; giữ nút xem mật khẩu.
- Không tự tạo khóa ký; dùng khóa trong secret của kho.
- Đổi cấu trúc dữ liệu phải có migration Room, không xóa dữ liệu cũ; versionCode phải tăng.
- Không tắt, bỏ qua hay xóa test để cho xanh. Mỗi việc hay lỗi có ít nhất 1 test. Test của tính năng bị bỏ theo quyết định (ví dụ Nhớ mật khẩu 10 phút) được thay bằng test của cách mới, ghi rõ lý do trong mục "Lần N".
- Lời hướng dẫn trong `ban-giao/huong-dan/` dùng nguyên văn; sửa lời phải hỏi trước.
- Cấm: sửa hay xóa nhánh `main`, `mockup-14-12-2026`, `sua-theo-mockup`, `sua-loi-v1.1a` và các tag từ v1.1a trở về trước. Không commit APK, keystore, mật khẩu hay token. Không xóa release. Không bao giờ hỏi khóa bí mật qua chat.
- Bản thử là `1.3.1-thuN` (`ban_thu=true`). Không dùng `phien_ban=1.3.1` cho bản thử. Bản 1.3.1 chính thức chỉ dựng khi được đồng ý.
- Lần đẩy đầu tiên (19/12/2026) chỉ có tài liệu, theo yêu cầu "tạo nhánh trước, đẩy kế hoạch lên nhánh". Đây là ngoại lệ của quy tắc cũ "không đẩy riêng phần ghi bàn giao".

## 2. Những gì đã có sẵn

- Bản 1.3: release `v1.3` (Latest) có `VipassanaBell-1.3.apk`. Kiểm thử Lần 12d xanh cả 3 job (run 50220948611), Dựng APK run 50222156100.
- Cơ sở dữ liệu Room v7. WorkManager đã dùng cho việc tải nhạc (`MissingSoundsWorker`, kho âm thanh).
- Ngày có thể chia nhiều phần (`Plan.of` trả `DayPlan` gồm các `Slot`), đang dùng khi bấm Dừng khóa giữa ngày.

## 3. Quyết định đã chốt (19/12/2026)

Cột "Rà soát" là số mục trong `ra-soat-v1.3-claude.md`.

| # | Việc | Rà soát |
|---|---|---|
| 1 | Mật khẩu mở khóa theo chương trình và theo màn Hôm nay (chi tiết bên dưới). Bỏ công tắc "Nhớ mật khẩu 10 phút". Không có khóa lại sau mấy phút không chạm. | 1.9 |
| 2 | Quản trị giữ nguyên: không hỏi mật khẩu, giữ nút xem mật khẩu. Không có việc mã. | 2.2, 5.3 |
| 3 | Máy cài mới: Tạm tắt và Âm lượng/loa nằm trong danh sách cần mật khẩu. Máy đang dùng giữ nguyên danh sách. Không làm nút "Máy thiền đường". | 2.1, 5.2 |
| 4 | Cài bản từ cloud không ghi đè danh sách việc cần mật khẩu của máy nhận. | 2.7 |
| 5 | Để trống tên thì ghi "Chuông" (không kèm giờ). Tên dạng "Chuông HH:MM" / "Bell HH:MM" đã có được đổi thành "Chuông" / "Bell"; tên khác giữ nguyên. Đổi giờ không còn đổi tên. | 2.5 |
| 6 | Hai khóa được chung một ngày ở chỗ nối nếu chuông không trùng giờ (chi tiết bên dưới). | 1.7 |
| 7 | Chuông "Đổi theo ngày": vị trí phát lưu một chỗ theo chuông gốc (hết lặp bài khi sửa ở Hôm nay); mỗi khóa bắt đầu lại từ bài 1; việc phát không làm đổi dữ liệu chuông nữa. | 1.3, 1.4 |
| 8 | Mở sửa chuông trước 0:00, bấm Lưu sau 0:00: hỏi có lưu cho hôm nay không. | 2.4 |
| 9 | Kiểm chồng giờ cả khi nhạc chạy qua 0:00. | 3.5 |
| 10 | Chuông bị lỡ không bị che khỏi Lịch sử khi sửa lịch. | 3.6 |
| 11 | Chuông đã tắt hoặc đã xóa không cắt ngang chuông đang kêu. | 3.7 |
| 12 | Nút DỪNG giữ một chạm; không nhường loa cho cuộc gọi. Không có việc mã. | 2.3, 3.1 |
| 13 | Tự sao lưu giữ 30 bản mới nhất và hết phình mỗi ngày. | 1.3, 5.4 |
| 14 | Hoàn tác sau khi xóa nhạc không làm mất file nhạc. | 1.1 |
| 15 | Nhập sao lưu: chép nhạc trước, ghi dữ liệu sau. | 4.1 |
| 16 | Cảnh báo khi thêm nhạc trùng (không giới hạn dung lượng). Dọn file nhạc bị bỏ dở. | 2.8, 3.8 |
| 17 | Cloud giữ nguyên hoàn toàn (quyền đọc ghi, 7 bản, nhạc tự thêm trên cloud). Không có việc mã. | 4.2, 4.3, 5.1 |
| 18 | Nút "Bật lại chuông" mở đúng chỗ; thông báo tạm tắt tự cập nhật khi hết giờ; "Tạm tắt 1 giờ" tính từ lúc bấm. | 1.2, 1.8, 2.9 |
| 19 | Bấm thông báo khi đang sửa dở: hỏi Ở lại / Không lưu / Lưu như nút Home. | 1.5 |
| 20 | Bấm cài bản cập nhật khi chuông đang kêu: hỏi lại. | 1.6 |
| 21 | Hệ thống ngắt chuông giữa chừng: Lịch sử ghi đúng lý do, trả lại âm lượng; không đè Không làm phiền người dùng tự chỉnh. | 3.2, 3.3 |
| 22 | Nhãn ngày trong Chạy thử nhanh; kiểm lại khi đổi ngày đang chạy của khóa. | 1.10, 4.4 |
| 23 | Tự sao lưu lúc 0:00 chạy bằng việc nền riêng (WorkManager), không chạy trong receiver báo thức. | 1.3 |
| 24 | Thêm nhạc mà không đọc được thời lượng từ thông tin file thì thử phát để lấy; chỉ báo lỗi khi file không phát được. | 2.8 |
| 25 | Xóa ngày đọc lại chương trình mới nhất trước khi xóa (như chèn ngày). | 6.1 |

**Không làm:** giới hạn số lần nhập sai mật khẩu; tăng thời gian giữ Lịch sử (30 ngày, 500 dòng); bài dài trên 6 giờ.

### Chi tiết mục 1: mật khẩu theo phiên

| Tình huống | Hỏi mật khẩu |
|---|---|
| Trong một chương trình (màn chương trình, màn một ngày, màn sửa chuông mở từ đó): sửa, thêm, bật/tắt, xóa chuông; đổi tên, chèn, sao chép, xóa ngày; công tắc của chương trình | Lần đầu, sau đó không hỏi lại |
| Màn Hôm nay: sửa chuông hôm nay (`TODAY_BELLS`) | Lần đầu, sau đó không hỏi lại |
| Rời chương trình (về danh sách, mở chương trình khác, sang tab khác) | Khóa lại |
| Rời màn Hôm nay, hoặc qua ngày mới | Khóa lại |
| App ra nền (màn hình tắt, bấm Home, chuyển app; kể cả màn chuông kêu che app) | Khóa lại |
| Menu ⋮ của chương trình mở từ danh sách (chưa vào trong) | Hỏi mỗi lần |
| Xóa chương trình; thêm, dừng, xóa, đổi ngày khóa; đổi Chế độ mặc định; khôi phục, nhập sao lưu; "Cập nhật vào lịch gốc" từ Hôm nay | Hỏi mỗi lần |
| Các việc khác trong danh sách cần mật khẩu (Tạm tắt, nhạc, loa…) | Hỏi mỗi lần |

- Trạng thái mở khóa chỉ giữ trong bộ nhớ khi app đang chạy.
- Dòng chữ hộp mật khẩu: trong chương trình "Không hỏi lại cho tới khi rời chương trình này hoặc tắt màn hình."; ở Hôm nay "Không hỏi lại khi sửa chuông hôm nay, cho tới khi rời màn Hôm nay hoặc tắt màn hình."; việc hỏi mỗi lần thì không có dòng này.
- Máy đang bật "Nhớ 10 phút": sau khi cập nhật, công tắc biến mất, dùng cách mới.

### Chi tiết mục 6: hai khóa chung một ngày

1. Hai khóa chỉ được chung **một ngày ở chỗ nối**: ngày cuối của khóa trước là ngày đầu của khóa sau.
2. Trong ngày đó, mọi chuông của khóa trước (tính cả thời lượng bài) phải kết thúc trước chuông đầu tiên của khóa sau.
3. Ngày đó chia hai phần: khóa trước kêu đến hết chuông cuối, khóa sau kêu từ chuông đầu tiên của nó. Màn Hôm nay hiện cả hai, ghi rõ chuông nào thuộc khóa nào.
4. Kiểm lại điểm 2 khi: xếp lịch, sửa lịch, bắt đầu khóa ngay; thêm, xóa ngày, đổi ngày bắt đầu khóa của chương trình; sửa giờ chuông trong ngày chung. Trùng thì không cho lưu và báo trùng với khóa nào.
5. Chung từ 2 ngày trở lên, hoặc khóa nằm giữa khóa khác: vẫn không cho.

## 4. Thứ tự làm

Nguyên tắc: việc nhỏ, ít rủi ro trước; giữ an toàn dữ liệu sớm; đổi cấu trúc dữ liệu trước khi làm việc phụ thuộc vào nó; hai việc lớn (mật khẩu, hai khóa chung ngày) để sau khi nền đã ổn. Mỗi bước có mã là **một lần đẩy "Lần N"**, chạy Kiểm thử trên GitHub (số Lần lệch một so với số Bước vì Lần 1 dùng để sửa Kiểm thử chập chờn). **Xong khi:** Kiểm thử xanh cả 3 job. AI đánh dấu [x] ngay khi xong.

Bước 2 không đổi giao diện nên làm được ngay sau lệnh tiến hành. Các bước có hộp thoại hay màn mới chờ mockup và câu chữ của Bước 1 được duyệt.

**Tiến độ:**
- [x] Bước 0: nhánh, kế hoạch, bản rà soát (Lần 0, chỉ tài liệu).
- [x] Kế hoạch bản 1.4 đã ghi (nhánh `ban-1.4`, 19/12/2026).
- [x] Lệnh: ủy quyền đến bản 1.3.1 chính thức (19/12/2026).
- [x] Bước 1: mockup và câu chữ (`ban-giao/mockup-v1.3.1/`, AI tự duyệt 19/12/2026; lời hướng dẫn soạn ở Bước 9).
- [x] Bước 2: lỗi nhỏ độc lập (Lần 2; test mới của bước này sửa lại ở Lần 3, xanh).
- [x] Bước 3: nhạc và nhập sao lưu (Lần 3, Kiểm thử run 50477365823 xanh).
- [x] Bước 4: Đổi theo ngày và tự sao lưu (Lần 4 đến 4f; Lần 4f xanh, 2 lần chạy lại bằng tay xanh). Xem `BAN-GIAO-v1.3.1.md` mục "Lần 4".
- [x] Bước 5: chuông kêu và Lịch sử (Lần 5, 5b; Lần 5b xanh).
- [x] Bước 6: sửa chuông và điều hướng (Lần 6, xanh) → bản thử `1.3.1-thu1` đã dựng (19/12/2026).
- [x] Bước 7: mật khẩu theo phiên (Lần 7, 7b; Lần 7b xanh).
- [x] Bước 8: hai khóa chung một ngày (Lần 8 đến 8d; Lần 8d xanh).
- [x] Bước 9: lời hướng dẫn và rà soát cuối (Lần 9, xanh) → bản thử `1.3.1-thu2` đã dựng (19/12/2026).
- [x] Bước 10: phát hành 1.3.1 (19/12/2026, release `v1.3.1` là Latest, versionCode 141).

### Bước 0: chuẩn bị (chưa có mã)
- [x] Chốt danh sách 25 mục (19/12/2026).
- [x] Tạo nhánh `ban-1.3.1` từ `ban-1.3`. Thêm `ra-soat-v1.3-claude.md`, kế hoạch này, `BAN-GIAO-v1.3.1.md`; sửa `LENH-TIEP-TUC.md` cho 1.3.1.
- [x] Đóng hồ sơ 1.3: ghi Lần 12d xanh và bản 1.3 đã phát hành vào `BAN-GIAO-v1.3.md`.
- [x] Kiểm thử của lần đẩy tài liệu chạy trên mã v1.3 nguyên trạng làm mốc: run 50469484475 (19/12/2026, chạy lúc 09:13 UTC) **không đạt**: Test Worker và Test giao diện trên máy ảo xanh; job "Dựng, lint, unit test" bị hủy vì quá 45 phút. 38 test giao diện chạy bằng Robolectric (từ `LockUiTest` trở đi theo thứ tự tên: `LockUiTest`, `LuongChinhTest`, `RaSoatThu5Test`, `SuaGiaoDienTest`, `TenHienThiTest`, `ThemChuongTest`, `UndoTest`, `UpdaterTest`) lỗi cùng một kiểu `AppNotIdleException: Compose did not get idle … in 60 SECONDS`, mỗi test chờ 60 giây. Cùng mã ở Lần 12d (18/12/2026, chạy lúc 03:56 UTC) xanh, cùng ảnh máy chạy (ubuntu-26.04, 20261214.36.1) và Java 17. Chưa rõ nguyên nhân: nghi phụ thuộc ngày giờ chạy hoặc một test trước đó để lại việc chạy mãi trong cùng JVM.
- [x] Tìm nguyên nhân test treo: hiệu ứng màn hình chạy tiếp ở luồng phụ khi chạy test (thêm 2 kiểu lỗi chập chờn cùng gốc ở Lần 0b). Sửa ở Lần 1 (`MainEffect`, `launch(UiMain)`), chỉ ảnh hưởng khi chạy test.
- [x] Kiểm thử xanh, chạy lại thêm 2 lần bằng tay vẫn xanh: Lần 4f (run 50489659446), chạy lại run 50490539456 và 50491239244, cả 3 xanh đủ 3 phần. (Lần 1: hết treo, 3 test chờ kiểu cũ đỏ; Lần 2: 2 test chập chờn có sẵn và 1 test mới đỏ; sửa ở Lần 3; test máy ảo bấm Lưu sửa ở Lần 3b; `CourseFlowTest` (lỗi thật, thêm ngày chạy chồng) sửa ở Lần 3c; `HomeModeTest` chập chờn sửa ở Lần 4. Theo quyết định của AI tiếp quản, 2 lần chạy lại làm trên lần đẩy xanh mới nhất, là Lần 4f.)

### Bước 1: mockup và câu chữ (duyệt trước khi viết mã)
Mockup để ở `ban-giao/mockup-v1.3.1/`.
- M1. Hôm nay vào ngày chung hai khóa: hai nhóm chuông, ghi tên từng khóa (mục 6).
- M2. Lịch khóa thiền: báo khi hai khóa trùng chuông ở ngày chung, chỉ ra chuông trùng; báo khi chung từ 2 ngày (mục 6).
- M3. Hộp nhập mật khẩu với 3 kiểu dòng chữ; khối Mật khẩu ở Quản trị sau khi bỏ công tắc 10 phút (mục 1).
- M4. Hộp "Đã sang ngày mới" ở màn sửa chuông (mục 8).
- M5. Hộp "Chuông đang kêu" khi bấm cài bản cập nhật (mục 20).
- M6. Hộp cảnh báo thêm nhạc trùng (mục 16).
- Câu chữ không cần mockup: nhãn Lịch sử khi hệ thống ngắt chuông (mục 21); ô Tên "Để trống: Chuông" (mục 5); câu báo trùng khi thêm, xóa ngày chương trình hay sửa giờ chuông ở ngày chung (mục 6).
- Lời hướng dẫn cần sửa (soạn tiếng Việt và tiếng Anh, duyệt xong mới đưa vào app ở Bước 9): Hướng dẫn quản trị phần Mật khẩu (mục 1, 3, 4); Hướng dẫn sử dụng phần tên chuông (mục 5), tự sao lưu (mục 13), Lịch khóa thiền (mục 6).
- Xong khi: mockup, câu chữ và lời hướng dẫn được duyệt.

### Bước 2: lỗi nhỏ độc lập (Lần 2, không đổi giao diện)
- Mục 18: PendingIntent riêng cho nút "Bật lại chuông" (`Scheduler.kt`) và thông báo cảnh báo (`Checks.kt`); hẹn một lần cập nhật thông báo đúng lúc hết tạm tắt; "1 giờ" ở bảng Tạm tắt tính lúc bấm (`PauseSheet.kt`).
- Mục 22: nhãn Chạy thử nhanh dùng tên ngày thật (`OtherScreens.kt`); đổi ngày khóa kiểm lại bản riêng (`Courses.changeDay`).
- Mục 25: `ProgramOps.deleteDay` đọc lại chương trình từ cơ sở dữ liệu.
- Test: hai PendingIntent khác nhau và giữ đúng nội dung; hết tạm tắt thì thông báo không còn dòng tạm tắt; nhãn ngày khóa có ngày trước Ngày 0; xóa hai ngày liên tiếp giữ đúng nhãn và ngày bắt đầu khóa.

### Bước 3: nhạc và nhập sao lưu (Lần 3)
- Mục 14: thư mục Hoàn tác nằm trong `dps().filesDir`; kiểm kết quả chuyển file, không được thì chép rồi mới xóa.
- Mục 15: `Backup.importFrom` chép nhạc vào chỗ tạm trước, ghi dữ liệu sau; chép lỗi thì không nhập.
- Mục 16: cảnh báo khi thêm file đã có (hộp M6); dọn file trong thư mục nhạc không thuộc nhạc chuông nào (bỏ qua file `.part` và bài kho) trong việc dọn hằng ngày.
- Mục 24: không đọc được thời lượng từ thông tin file thì thử `MediaPlayer`; chỉ báo lỗi khi không phát được.
- Test: xóa nhạc rồi Hoàn tác thì file còn và chuông dùng lại bài đó; nhập sao lưu khi chép nhạc lỗi thì dữ liệu cũ còn nguyên; thêm file trùng thì có cảnh báo; file bỏ dở bị dọn, file đang dùng không bị đụng.

### Bước 4: Đổi theo ngày và tự sao lưu (Lần 4, đổi cấu trúc dữ liệu)
- Mục 7: Room v7 → v8, thêm bảng lưu vị trí phát theo chuông gốc. Bản riêng của Hôm nay dùng chung vị trí với chuông gốc; mỗi khóa có vị trí riêng, bắt đầu từ bài 1. Migration chuyển vị trí đang có trong `parts` sang bảng mới. RingService không ghi lại chuông khi phát nữa.
- Mục 13: tự sao lưu giữ 30 bản mới nhất (không tính 3 bản app giữ trước khi khôi phục hay cài từ cloud); vị trí phát không tính vào việc so dữ liệu có đổi hay không.
- Mục 23: tự sao lưu chạy bằng WorkManager (một việc duy nhất), receiver chỉ hẹn việc.
- Test: `MigrationTest` v7 → v8 giữ đủ dữ liệu và vị trí phát; sửa ở Hôm nay rồi qua ngày không lặp bài; khóa mới bắt đầu từ bài 1; phát chuông không tạo bản sao lưu mới; quá 30 bản thì bản cũ nhất bị xóa; file sao lưu cũ (schema 7) vẫn nhập được.

### Bước 5: chuông kêu và Lịch sử (Lần 5)
- Mục 11: tới giờ chuông, kiểm chuông còn và đang bật trước khi cắt chuông đang kêu.
- Mục 21: ghi âm lượng và Không làm phiền gốc trước khi đổi; lần chạy sau thấy còn dấu chưa trả thì trả lại. Lịch sử ghi nhãn riêng khi hệ thống ngắt (câu chữ ở Bước 1). Chỉ trả Không làm phiền khi người dùng chưa tự đổi trong lúc chuông kêu.
- Mục 10: sửa lịch không đẩy mốc "đã kiểm tra" qua chuông vừa lỡ.
- Mục 9: kiểm chồng giờ giữa chuông cuối ngày (nhạc chạy qua 0:00) và chuông sáng hôm sau.
- Mục 20: đang có chuông kêu (không phải nghe thử) mà bấm cài bản cập nhật thì hỏi lại (hộp M5).
- Test: cho từng mục, gồm chuông bị tắt sau khi hẹn, dịch vụ bị hủy giữa chừng, chuông lỡ lúc đang sửa lịch, chồng giờ qua 0:00, hộp khi cài lúc chuông kêu.

### Bước 6: sửa chuông và điều hướng (Lần 6) → bản thử 1.3.1-thu1
- Mục 5: tên trống thì ghi "Chuông" / "Bell" theo ngôn ngữ; việc dọn hằng ngày đổi tên dạng "Chuông HH:MM" / "Bell HH:MM" thành "Chuông" / "Bell" thay cho đổi theo giờ. Lưu ý: tên gõ tay đúng dạng "Chuông HH:MM" cũng được coi là tên tự động.
- Mục 8: lúc bấm Lưu mà đã qua ngày mở màn sửa (mở từ Hôm nay) thì hỏi (hộp M4).
- Mục 19: lệnh mở từ thông báo đi qua bước hỏi Ở lại / Không lưu / Lưu như nút Home (`MainActivity.kt`).
- Test: tên trống, đổi tên cũ, đổi giờ không đổi tên; lưu sau 0:00; bấm thông báo khi đang sửa dở chuông và lịch khóa.
- Dựng bản thử `1.3.1-thu1` khi được đồng ý, cài lên máy thật.

### Bước 7: mật khẩu theo phiên (Lần 7)
- Mục 1: thêm phiên mở khóa (chương trình hoặc Hôm nay của một ngày) trong `data/Lock.kt`; bỏ phần đếm 10 phút ở `data/Admin.kt`; `ui/Guard.kt` hỏi theo bảng ở mục 3, dòng chữ theo từng trường hợp; `ui/MainActivity.kt` khóa lại khi rời chương trình, rời Hôm nay, qua ngày, app ra nền (`ON_STOP`); `ui/AdminScreen.kt` bỏ công tắc và lời giải thích; `data/Prefs.kt` bỏ `rememberPw` (bản sao lưu cũ có mục này thì bỏ qua).
- Mục 3: danh sách mặc định cho máy cài mới thêm `PAUSE` và `SOUND`; máy đã có danh sách giữ nguyên.
- Mục 4: `Cloud.install` giữ danh sách việc cần mật khẩu của máy.
- Test: thay `RememberPasswordTest` (tính năng bị bỏ) bằng test mới; sửa `LockUiTest`, `HelpTest`, `SuaGiaoDienTest`. Test mới: sửa 5 chuông trong một chương trình chỉ hỏi 1 lần; sang chương trình khác hỏi lại; app ra nền hỏi lại; xóa chương trình vẫn hỏi trong phiên; Hôm nay sửa 4 chuông hỏi 1 lần, rời Hôm nay hỏi lại; menu từ danh sách hỏi mỗi lần; máy mới có `PAUSE`, `SOUND`; cài từ cloud giữ danh sách.

### Bước 8: hai khóa chung một ngày (Lần 8)
- Mục 6: `Plan.of` chia ngày chung thành hai phần theo quy tắc ở mục 3; `Courses.overlap` cho chung một ngày ở chỗ nối khi chuông không trùng; màn Lịch khóa thiền báo theo M2; Hôm nay hiện theo M1; kiểm lại khi sửa chương trình (`ProgramOps.insertDay`, `deleteDay`, `setStart`) và khi lưu chuông ở ngày chung. Rà các chỗ dùng `Courses.running()` (tiêu đề Hôm nay, thông báo, thẻ khóa đang chạy) để ngày chung hiện đúng khóa theo giờ.
- Test: ngày chung đúng hai phần; chuông trùng thì không cho xếp; chung 2 ngày không cho; thêm ngày làm trùng thì không cho; dời giờ chuông làm trùng thì không cho; Dừng khóa trước ở ngày chung; Chế độ mặc định sau khóa sau vẫn đúng. Các test cũ về trùng lịch (ví dụ `CourseStartTest.changeDayCannotOverlapNextCourse`) chạy lại theo quy tắc mới; test nào đổi kết quả vì quy tắc mới thì ghi rõ trong "Lần N".

### Bước 9: lời hướng dẫn và rà soát cuối (Lần 9) → bản thử 1.3.1-thu2
- Đưa lời hướng dẫn đã duyệt (VI, EN) vào app và chép sang `ban-giao/huong-dan/` bản v1.3.1. Nút ? trỏ đúng mục (`everyHelpLinkPointsToTheRightSection`).
- Rà lại toàn bộ thay đổi, sửa ghi chép.
- Dựng bản thử `1.3.1-thu2` khi được đồng ý, dùng thử trên máy thật.

### Bước 10: phát hành 1.3.1 (chỉ khi soát xong và được đồng ý)
- Ghi chú phát hành đưa duyệt. Dựng `phien_ban=1.3.1`, `ban_thu=false`.
- Kiểm APK: versionCode tăng, cùng chứng chỉ ký, SHA-256 khớp `apk/latest.json`; release `v1.3.1` là Latest. Ghi kết quả, đóng bàn giao.

## 5. Rủi ro và cách xử lý

1. **Mục 6 đổi phần lõi chọn chuông theo ngày:** nhiều test cho ngày chung, ngày bấm Dừng khóa, Chế độ mặc định sau khóa; thử trên bản thử thu2 trước khi phát hành.
2. **Migration v8 (mục 7):** `MigrationTest`; sao lưu cũ vẫn nhập được; không xóa dữ liệu cũ.
3. **Khóa lại khi app ra nền (mục 1):** dùng sự kiện `ON_STOP`; test Robolectric giả lập ra nền.
4. **Thay test của tính năng bị bỏ:** ghi rõ trong "Lần N" test nào thay, vì sao.
5. **Kiểm thử chập chờn** (Maven 429, máy ảo quá giờ): chạy lại job lỗi một lần, ghi lại.
6. **Mốc Kiểm thử trên mã v1.3 không đạt** (38 test Robolectric treo, xem Bước 0): phải tìm ra nguyên nhân trước Bước 2, nếu không mọi lần đẩy sau đều đỏ và không phân biệt được lỗi mới.

## 6. Việc chủ dự án cần làm

- Đã ủy quyền đến bản 1.3.1 chính thức (19/12/2026). Nhận APK bản 1.3.1, rồi duyệt việc tiếp theo (bản 1.4).
- Duyệt mockup, câu chữ, lời hướng dẫn ở Bước 1.
- Đồng ý từng lần đẩy mã và từng lần dựng bản; cài và soát bản thử thu1, thu2.

## 7. Giữ việc khi hết token giữa chừng

- Kế hoạch này và `BAN-GIAO-v1.3.1.md` là nơi ghi tiến độ. AI đánh dấu [x] ngay sau mỗi bước.
- Mỗi lần đẩy ghi "Đang ở đâu" và một mục "Lần N": đã làm gì, Kiểm thử ra sao, việc tiếp theo.
- AI sau đọc `BAN-GIAO-v1.3.1.md` mục "Đang ở đâu", rồi làm tiếp từ ô [ ] đầu tiên của mục 4.
