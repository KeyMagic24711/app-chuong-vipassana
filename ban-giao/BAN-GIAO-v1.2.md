# Bàn giao bản 1.2 Vipassana Bell

> **AI mới nhận việc:** đọc mục "Đang ở đâu" ngay dưới đây trước, rồi `ban-giao/KE-HOACH-v1.2.md` từ đầu đến cuối. Câu lệnh tiếp quản nằm trong `ban-giao/LENH-TIEP-TUC.md`.

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 16/12/2026, Lần 50)

**Đã xong (mã đã trên nhánh `ban-1.2`):**
- Bản 1.1a: release v1.1a (Latest) có APK.
- Bước 0, 1: nhánh `ban-1.2`, sửa tên Hôm nay (việc 20, 22), workflow Dựng APK có ô ghi chú và bản thử (việc 7).
- Bước 2: mockup bản 1.2 trong `ban-giao/mockup-v1.2/index.html` (tạo bằng `gen12.py`), anh duyệt ngày 15/12. Các chỉnh sửa anh chốt sau đó ghi ở Lần 5 bên dưới.
- Khóa đã qua giữ 6 tháng (Lần 4).
- Bước 3: chữ nút "?" (anh duyệt bảng chữ 15/12; chữ đã nằm trong mã, coi mã là bản chuẩn).
- Bước 4: Quản trị 3 khối. Bước 5: tự sao lưu không giới hạn.
- Bản thử `v1.2-thu1` (pre-release): anh cài thử, nói "OK rồi làm tiếp đi".
- Bước 6a (Lần 11): dữ liệu và migration của 3 công tắc, bỏ 2 quyền Sửa chương trình.
- Bước 6b (Lần 12): giao diện M5, M5b, M6, M7. Kiểm thử xanh (sau khi chạy lại test máy ảo). Lời "?" của 4 công tắc anh duyệt ở Lần 13.
- Bước 7 (Lần 13): chuông kết hợp tính cả bộ như một file (M8). Kiểm thử xanh cả 2 job (commit `bea17ce`).
- Bước 8 (Lần 14): Lịch khóa thiền một danh sách, dòng "Khóa đã qua (n)" (M9, M9a). Lần đẩy đầu (`dfcc1da`) không dựng được (lỗi biên dịch ở hộp xóa trong màn sửa lịch), đã sửa ở `13bd4d3`; Kiểm thử xanh cả 2 job.
- Bản thử `v1.2-thu2` (Lần 15, pre-release) có Bước 6 đến 8, đã có APK.
- Bước 9 (Lần 19): màn Hướng dẫn sử dụng (lời nguyên văn), Cài đặt › Trợ giúp, công tắc Quản trị "Hiện Hướng dẫn sử dụng ở menu", link "Xem hướng dẫn đầy đủ ›" trong hộp ?, câu bỏ ghim mới. Lần 19 không dựng được test (HelpTest thiếu một dòng), máy ảo xanh; đã sửa ở Lần 20: Kiểm thử xanh cả 2 job (commit `38030c0`, sau 1 lần chạy lại vì Maven 429).
- Bước 10 (Lần 21, anh duyệt danh sách 15/12 22:25): chế độ màn hình chính, khối Màn hình chính và Ghim trong Quản trị, hộp Chưa lưu thay đổi khi bấm Home (M11), trang Hướng dẫn quản trị có thẻ hãng máy. Lần 21 lỗi 1 test do test viết sai (đã sửa ở Lần 22) và 1 lỗi ngẫu nhiên trên máy ảo; Lần 22 test đó vẫn lỗi (mở Cài đặt qua menu không ổn định trong Robolectric), sửa lại ở Lần 23: Kiểm thử xanh cả 2 job (commit `6eb92c5`, sau 1 lần chạy lại vì lỗi ngẫu nhiên `previewShowsRealRingScreenWithoutTrace` trên máy ảo).
- Bản thử `v1.2-thu3` (pre-release, từ `6eb92c5`, có Bước 10, chưa có ảnh hướng dẫn): anh bảo dựng 15/12 23:18, đã có APK. Đang chờ anh cài thử chế độ màn hình chính trên máy thật.
- Bước 11 (Lần 24): ảnh minh họa cho Hướng dẫn sử dụng. Lần 24 không dựng được test (dùng java.awt, test Android không có); sửa ở Lần 25: Kiểm thử xanh cả 2 job (commit `2bdfcf3`, sau 1 lần chạy lại vì lỗi ngẫu nhiên `createCourseAddDaysThenBellsThenSchedule` trên máy ảo). Bước chụp ra đủ 7 ảnh, tổng khoảng 400 KB (30 đến 80 KB mỗi ảnh).
- Đổi tên chương trình mặc định "Ngày thường" thành "Ngày không có khóa thiền" (Lần 27, anh yêu cầu 16/12 02:53): CSDL 6 có migration chỉ đổi tên, file sao lưu cũ nhập vào cũng đổi. Lần 27 Kiểm thử lỗi `DefaultNameTest` (hàm test trả giá trị khác Unit nên JUnit không nhận), sửa ở Lần 28. Lần 28 Kiểm thử treo (43 test giao diện chờ quá giờ sau `DefaultNameTest`), sửa ở Lần 29: Kiểm thử xanh cả 2 job (commit `b896641`).
- Bản thử thu4 (16/12 03:51 UTC, từ `b896641`): AI trước dựng nhầm với `phien_ban=1.2`, nên bản thử mang tên **v1.2** (pre-release, file `VipassanaBell-1.2.apk`); lần đó không ghi vào file này. Anh đã cài và góp ý (Lần 30). Anh chọn đổi tên bản đó thành `v1.2-thu4`; phiên AI không có quyền sửa release nên chạy "Dựng APK" với ô `doi_ten_tu=v1.2`, `doi_ten_sang=v1.2-thu4` (chỉ đổi tên, không dựng). **Đã đổi 16/12 10:26 UTC:** giờ là bản thử `v1.2-thu4` (file vẫn tên `VipassanaBell-1.2.apk`), nhãn `v1.2` đã gỡ, tên v1.2 để dành cho bản chính thức.
- Lần 30: Hướng dẫn tiếng Anh (anh chuyển từ 1.3 sang, duyệt bản dịch 16/12), Lịch sử chuông đổi theo ngôn ngữ app, Tạm tắt chuông › Chọn giờ gõ số (màn E). Kiểm thử Lần 30 (`9c36ec7`): máy ảo xanh; job unit test lỗi 3 test: `EditTimeTest.pausePickTimeIsTypedWithNumberKeys` (test mới, không mở được hộp trong bảng trượt Robolectric, sửa ở Lần 31), `PreviewTest.previewOpensRingScreenAndLeavesNoTrace` và `SoSanhTest.holdProgram` (lỗi ngẫu nhiên đã gặp, không đụng mã Lần 30). Kiểm thử Lần 31 (`14c582c`): máy ảo xanh, unit test chỉ còn lỗi `pausePickTimeIsTypedWithNumberKeys` (bấm Chọn ra 10:00, giờ mặc định, thay vì 14:05 vừa gõ). Lần 32: ô hiện đúng "14:05" mà Chọn vẫn ra 10:00; nguyên nhân và cách sửa ở Lần 33. Kiểm thử Lần 33 (`c0e30f0`) xanh cả 2 job (sau 1 lần chạy lại vì lỗi ngẫu nhiên `PreviewTest.previewOpensRingScreenAndLeavesNoTrace`).
- Công tắc Nhớ mật khẩu 10 phút (Lần 16, mockup M1a, M1b trong `ban-giao/mockup-v1.2/m1a-nho-mat-khau.html`, anh duyệt 15/12): Kiểm thử xanh cả 2 job (commit `b7f4990`, sau 2 lần chạy lại job lỗi ngẫu nhiên).

**Kiểm thử:** lần xanh gần nhất là commit `b7f4990` (Lần 16): lần đầu lỗi `CourseFlowTest.createCourseThenDaysThenBells` (không thấy "Ngày 2") và `UiFlowTest.previewShowsRealRingScreenWithoutTrace` ("No compose hierarchies found"), chạy lại thì lỗi `SoSanhTest.history` (IndexOutOfBounds trong danh sách), chạy lại lần nữa thì xanh; cả 3 test đều không liên quan tới mã Lần 16. `13bd4d3` (Bước 8) xanh ngay. `bea17ce` (Bước 7) cũng xanh ngay lần đầu. Trước đó `ed06cc2` (Bước 6b) lần đầu lỗi `UiFlowTest.createCourseAddDaysThenBellsThenSchedule` trên máy ảo, chạy lại job lỗi thì xanh. Test này lỗi ngẫu nhiên 2 trong 3 lần chạy gần nhất, mỗi lần một kiểu (hết giờ chờ, "multithreaded access to SnapshotStateObserver"); nếu lỗi tiếp thì nên xem lại cách test chờ màn hình. Lỗi ngẫu nhiên đã gặp, chạy lại thì qua, không do mã 1.2 (`LogicTest.backupFingerprintChangesOnlyWithData` đã sửa ở Lần 12): `PreviewTest.previewOpensRingScreenAndLeavesNoTrace` (phụ thuộc giờ chạy), `UiFlowTest.createCourseAddDaysThenBellsThenSchedule` trên máy ảo ("performMeasureAndLayout called during measure layout"), tải thư viện Maven báo 429. Gặp lại thì chạy lại job lỗi (`rerun-failed-jobs`) trước khi sửa.

- Lần 35: sửa màn Thêm chuông theo mockup `ban-giao/mockup-v1.2/them-chuong.html` (tạo bằng `gen-them-chuong.py`; anh duyệt 16/12 "Duyệt, làm mã"), 6 ý, test `ThemChuongTest`. Lần 36 sửa lỗi biên dịch, Lần 37 sửa test. Kiểm thử Lần 37 (`c99f36b`) xanh cả 2 job (sau 1 lần chạy lại vì lỗi ngẫu nhiên cũ `CourseFlowTest.createCourseThenDaysThenBells`, "Không thấy chữ: Ngày 2").
- Bản thử `v1.2-thu5` (pre-release, từ `c99f36b`, file `VipassanaBell-1.2-thu5.apk`): anh bảo dựng 16/12, đã có APK. Latest vẫn là v1.1a.

- Lần 39: anh soát thu5 báo chuông kết hợp bấm Phát thử không hiện giống lúc kêu thật; đã sửa cho phát thử như phát thật. Kiểm thử Lần 39 (`82d2113`) xanh cả 2 job.
- Lần 40: anh báo kéo thanh tua (Thiền chung, chuông kết hợp) thì thanh và số nhảy về chỗ cũ một cái rồi mới tới chỗ mới, tiếng khựng; đã sửa. Lần 41 sửa test. Kiểm thử Lần 41 (`d28cef9`) xanh cả 2 job (sau 1 lần chạy lại vì lỗi ngẫu nhiên `HistoryLangTest.oldRowsFollowTheAppLanguage` hết 5 giây chờ).
- Bản thử `v1.2-thu6` (pre-release, từ `d28cef9`, file `VipassanaBell-1.2-thu6.apk`), có Lần 39 đến 41: anh bảo dựng 16/12. Lần dựng đầu lỗi vì Maven báo 429 (quá tải), chạy lại thì xong. Latest vẫn là v1.1a.

- Lần 42 (chỉ tài liệu) Kiểm thử lỗi `PreviewTest.previewOpensRingScreenAndLeavesNoTrace`, em báo sót. Nguyên nhân thật (Lần 44): test đọc hẹn giờ bằng `nextScheduledAlarm` của Robolectric, hàm này lấy hẹn giờ ra khỏi danh sách nên lần đọc sau thấy hẹn khác; chỉ qua khi app kịp hẹn lại. Đã đổi sang `peekNextScheduledAlarm()` (chỉ xem). Không phải lỗi của app.
- Lần 43: anh gửi file yêu cầu sửa giao diện (mục A đến F). Mockup `ban-giao/mockup-v1.2/sua-16-12.html` (tạo bằng `gen-sua-16-12.py`), anh sửa 2 lần rồi duyệt 16/12 "Duyệt làm mã". Đã làm mã A1–A4, B1, C1–C2, D1, E1–E5, F1; test `SuaGiaoDienTest`. Kiểm thử Lần 43 (`45e5a1a`) không dịch được `SuaGiaoDienTest` (thiếu import `height`, thiếu tham số `Program`), sửa ở Lần 45. Em đẩy liên tiếp 4 lần (Lần 43, 44, 45 và một lần chỉ ghi bàn giao) khi lần trước chưa chạy xong, nên 3 lần chạy bị hủy; anh nhắc. Lần chạy đủ (`0b8a88c`): máy ảo xanh, unit test 357 test lỗi 5, sửa hết ở Lần 46. **Kiểm thử Lần 46 (`8586381`) xanh cả 2 job** (run 49822702387, lần thử 4). Đường đi: lần thử 1 GitHub không chạy (tài khoản lỗi thanh toán hoặc hết hạn mức Actions); anh chuyển kho sang **công khai** 16/12 (Actions miễn phí; em soát trước: lịch sử không có khóa ký, mật khẩu hay email riêng); lần thử 2 máy ảo xanh, máy dựng lỗi Maven 429; lần thử 3 máy dựng kẹt: từ `GuideShotsTest.days` trở đi mọi test chụp ảnh (sandbox NATIVE) báo "Compose did not get idle after … 60 SECONDS", 36 phút thì bị hủy; cùng test đó ở bước chụp ảnh riêng thì qua, nên là test chạy trước để lại việc chạy mãi trong sandbox, chưa rõ test nào; lần thử 4 chạy lại thì xanh. Gặp lại thì tách các lớp test chụp ảnh (`GuideShotsTest`, `ScreenshotTest`, `SoSanhTest`, `CourseFlowTest`) ra bước riêng trong `kiem-thu.yml` (em đề xuất, hỏi anh trước khi làm). F2 (gộp mục) và F3 (viết lại lời hướng dẫn) chưa làm: phải soạn lời mới đưa anh duyệt chữ trước (lời hướng dẫn đã duyệt dùng nguyên văn).

- Lần 47 (Bước 2, F2 và F3): anh duyệt lời hướng dẫn mới tiếng Việt rồi tiếng Anh 16/12. Hướng dẫn sử dụng 9 mục, Hướng dẫn quản trị 5 mục; bản duyệt nằm ở `ban-giao/huong-dan/huong-dan-*-v1.2*.md` (thay bản cũ, bản cũ xem trong lịch sử git), chép y nguyên vào assets. **Kiểm thử Lần 47 (`5d763ed`) xanh cả 2 job ngay lần đầu** (run 49839365175). Bước 1 và Bước 2 xong; tiếp theo Bước 3 (báo cáo theo danh sách kiểm tra) rồi Bước 4 (bản thử thu7, hỏi anh trước).

- Bản thử `v1.2-thu7` (pre-release, từ `5d763ed`, file `VipassanaBell-1.2-thu7.apk`, run 49842204313), có đủ 16 mục A1–F3: anh bảo dựng 16/12, dựng xong ngay lần đầu. Latest vẫn là v1.1a.

**ĐÃ PHÁT HÀNH v1.2 (16/12/2026 khuya).** Anh nói "Phát hành bản này là 1.2 chính thức. Cho phép toàn quyền đến khi ra bản 1.2". Dựng từ `3adc778` (cùng mã với thu8, Kiểm thử run 49860122261 xanh), run 49863833299; release `v1.2` là Latest, file `VipassanaBell-1.2.apk`; ghi chú phát hành là bản anh duyệt thêm 2 dòng cho các sửa của thu8. **Quyền anh ủy quyền hết khi ra bản 1.2: từ đây mọi việc lại hỏi anh trước.** Việc còn lại (chờ anh): lỗi hiếm ở danh sách màn Hôm nay (B6, chưa thấy nguyên nhân); các việc của bản 1.3.

(Ghi chép cũ:) anh soát thu7, đã báo lỗi; phát hành v1.2 tạm dừng (anh nói "À khoan nhé").

**Anh ủy quyền 16/12 khuya:** "toàn quyền chấp thuận bất kỳ thao tác gì để ra được kết quả cuối cùng là file APK bản kiểm thử thứ 8", anh không trả lời trong lúc làm. Điều kiện anh đặt: kế hoạch đẩy rõ ràng, ghi đúng kết quả Kiểm thử, lần đẩy mới chỉ khi lần trước đã xong. **Ra xong APK thu8 thì quyền này hết: mọi việc lại hỏi anh như cũ.** Vì vậy mockup và lời hướng dẫn của các góp ý thu7 do AI tự soạn theo đúng ý anh đã nói, anh soát lại trên bản thu8. Lần 48 làm các góp ý dưới đây.

**Góp ý khi soát thu7 (ghi nhận 16/12, chờ anh duyệt mới làm):**
1. Ô **Tên hiển thị** (hộp Thêm nhạc chuông, Sửa tên nhạc chuông; `SelectAllField` trong `Kit.kt`): tên dài thì kéo con trỏ ra mép không tới được chữ cuối (video của anh). Cách anh chọn: kéo con trỏ ra mép thì ô tự cuộn như app khác; vẫn một dòng, giữ hình dáng, chạm lần đầu chọn hết chữ (anh không muốn ô xuống dòng). Hướng làm: dùng ô gõ chữ có sẵn của Android (EditText). Có bản sửa dở chưa commit trong `Kit.kt`; phải sửa `ThemChuongTest.nameFieldSelectsAllOnFirstTap`. Kéo con trỏ chỉ thử được trên máy thật (thu8).
2. **Chuông kết hợp, giờ tự điền:** ở Phần 2 trở đi, chọn "Phát lúc…" hay "Kết thúc lúc…" thì app tự điền giờ sớm nhất mà hai phần không chồng nhau (Phát lúc = lúc phần trước xong; Kết thúc lúc = lúc phần trước xong + độ dài phần này; làm tròn lên phút; phần đổi theo ngày lấy bài dài nhất). Người dùng tự chỉnh muộn hơn để thêm khoảng lặng. Chỉnh sớm hơn mức đó thì báo lỗi đỏ, không cho lưu (đã có sẵn); đề xuất thêm "Sớm nhất: H:MM" vào câu báo lỗi. Giờ không tự dời. Cần thêm 1 câu vào hướng dẫn mục 5 bước 3 (VI và EN), đưa anh duyệt trước.
3. **Ô giờ to ở màn Thêm/Sửa chuông: anh chọn CÁCH A** (16/12). Ô to luôn hiện lúc nhạc bắt đầu kêu: 1 bài "Kết thúc lúc" thì = giờ chuông − độ dài bài (vd 40 phút, kết thúc 14:00 → ô to 13:20); chuông kết hợp phần đầu "Phát lúc" thì = giờ chuông như cũ; phần đầu "Kết thúc lúc" thì = lúc Phần 1 bắt đầu; đổi theo ngày thì theo bài hôm nay. Ô nhỏ cạnh "Kết thúc lúc ▾" vẫn là giờ chuông. Danh sách chuông và màn Hôm nay vẫn hiện giờ chuông (không đổi). Phải sửa câu hướng dẫn mục 5 "Giờ phát" (VI, rồi EN đưa anh duyệt) thành: "Ô giờ bên cạnh chính là giờ chuông. Giờ to phía trên là lúc nhạc bắt đầu kêu: với Phát lúc thì giống ô này, với Kết thúc lúc thì sớm hơn đúng bằng độ dài bài." Không đổi bố cục nên không cần mockup.
4. **Gõ ô giờ to = dời cả bộ chuông** (anh muốn 16/12; AI khuyên áp dụng từ lần cài đầu, không chỉ khi sửa lại). Gõ ô to: mọi phần dời cùng một khoảng, khoảng lặng giữ nguyên (vd Phần 1 phát lúc 17:50, Phần 2 kết thúc lúc 18:00; gõ ô to 18:50 → 18:50 và 19:00; 1 bài 40 phút kết thúc 14:00, ô to 13:20, gõ 13:00 → ô nhỏ 13:40). Gõ ô nhỏ hay ô giờ từng phần: chỉ sửa riêng phần đó. Dời làm một phần qua 0 giờ đêm thì báo lỗi đỏ, không cho lưu. Thêm vào hướng dẫn mục 5 câu "Gõ giờ to để dời cả bộ; khoảng cách giữa các phần giữ nguyên" (VI, EN, anh duyệt).
   **Kèm dòng ghi chú luôn hiện** ngay dưới ô giờ to khi đang mở Cài đặt mở rộng: chữ thật, ngắn, không giấu sau biểu tượng (anh dặn). Lời đề xuất: "Gõ giờ này để dời cả bộ chuông". Thêm dòng = đổi bố cục, nên **phải vẽ mockup cho anh duyệt trước**.
5. Cũng ở Bước 5: xem lỗi hiếm IndexOutOfBounds ở danh sách màn Hôm nay (từng gặp ở `GuideShotsTest.today`).

**Kế hoạch bản thu8 (AI lập 16/12 khuya, CHỜ ANH DUYỆT; các bước 1–5 của kế hoạch cũ đã xong: Lần 46, 47 xanh, đã báo cáo, đã dựng thu7).** Số "Góp ý" là danh sách góp ý ở trên. Mỗi bước có điều kiện "xong khi"; AI đánh dấu [x] ngay khi xong để AI sau biết đang ở đâu.

Giai đoạn A, duyệt trước (chưa đụng mã):
- [x] A1. (Anh ủy quyền, AI tự vẽ: `ban-giao/mockup-v1.2/gio-bat-dau-thu8.html`.) Mockup dòng ghi chú dưới ô giờ to (Góp ý 4): thêm vào `ban-giao/mockup-v1.2/index.html` 2 khung: chuông kết hợp, và 1 bài "Kết thúc lúc" (ô to 13:20, ô nhỏ 14:00). Xong khi: anh duyệt.
- [x] A2. (Anh ủy quyền, AI tự soạn, xem Lần 48.) Lời hướng dẫn mục 5 (Góp ý 2, 3, 4): sửa câu "Giờ phát", thêm câu dời cả bộ, thêm câu giờ tự điền ở bước 3. VI trước, rồi EN. Xong khi: anh duyệt cả hai.
- [x] A3. Anh nói "duyệt làm mã".

Giai đoạn B, làm mã trên máy, theo thứ tự này (phần lõi trước, giao diện sau; mỗi bước commit riêng trên máy, chưa đẩy):
- [x] B1. Phần tính giờ dùng chung trong `data/Ext.kt` (không giao diện): giờ bắt đầu thật của chuông; giờ sớm nhất của một phần; dời cả bộ một khoảng; báo lỗi khi qua 0 giờ. Test JVM thuần (nhanh, dễ soát). Làm trước vì Góp ý 2, 3, 4 đều dùng.
- [x] B2. Góp ý 3, ô to hiện giờ bắt đầu (`EditBellScreen.kt`) + test.
- [x] B3. Góp ý 4, gõ ô to dời cả bộ + dòng ghi chú theo mockup + lỗi qua 0 giờ + test. Sau B2 vì dùng con số B2 hiện ra.
- [x] B4. Góp ý 2, giờ tự điền + câu lỗi có "Sớm nhất: H:MM" + test.
- [x] B5. Góp ý 1, ô Tên hiển thị (bản sửa dở trong `Kit.kt`) + viết lại `ThemChuongTest.nameFieldSelectsAllOnFirstTap` cho ô mới (vẫn kiểm đúng việc chạm lần đầu chọn hết chữ; không xóa, không bỏ qua test). Làm riêng vì không dính phần giờ.
- [x] B6. (Đã xem `TodayScreen.kt`: danh sách có khóa riêng từng mục, không thấy chỗ đọc sai chỉ số; lỗi chỉ gặp trong Robolectric, có thể là lỗi của Compose. Ghi lại, chưa sửa.) Góp ý 5, lỗi hiếm ở danh sách màn Hôm nay: tìm nguyên nhân tối đa một buổi; thấy thì sửa + test, không thấy thì ghi lại, không chặn bản thu8.
- [x] B7. Chép lời hướng dẫn đã duyệt vào assets (VI, EN); chữ mới có đủ tiếng Anh trong strings.
- [x] B8. Tự soát: đọc lại toàn bộ thay đổi; đủ import (bài học Lần 43); không đổi cấu trúc dữ liệu (nếu buộc phải đổi thì phải có migration Room); mọi nút ? vẫn đúng mục; ghi "Lần 48" và "Đang ở đâu".

Giai đoạn C, đẩy và kiểm:
- [x] C1. (Lần 48 + Lần 49 sửa test; Kiểm thử `3adc778` run 49860122261 xanh cả 2 job ngay lần đầu.) Hỏi anh, đẩy MỘT lần (Lần 48). Chờ Kiểm thử chạy hết cả 2 job, báo anh. Lỗi mạng hay lỗi ngẫu nhiên đã biết thì chạy lại job lỗi một lần; lỗi thật thì gom sửa hết, hỏi anh, đẩy một lần nữa.
- [x] C2. (Dựng xong 16/12 khuya, run 49861794487, pre-release `v1.2-thu8`, file `VipassanaBell-1.2-thu8.apk`; Latest vẫn v1.1a. Quyền anh ủy quyền đã hết: từ đây mọi việc hỏi anh.) Hỏi anh, dựng `v1.2-thu8` (`phien_ban=1.2-thu8`, `ban_thu=true`).
- [ ] C3. Anh soát trên máy thật: kéo con trỏ ô Tên tới chữ cuối; 1 bài 40 phút kết thúc 14:00 thì ô to 13:20; gõ ô to thì cả bộ dời; dòng ghi chú luôn hiện; giờ tự điền phần 2; chỉnh sớm quá thì báo lỗi, không lưu được; dời qua 0 giờ thì báo lỗi.

Giai đoạn D, phát hành (chỉ khi anh nói soát xong và đồng ý):
- [x] D1. (Xong 16/12 khuya, xem Lần 50.) Thêm vào ghi chú phát hành đã duyệt một dòng cho các ý mới; anh duyệt lại. Dựng `phien_ban=1.2`, `ban_thu=false`; xem v1.2 là Latest và có APK.

Giữ việc khi hết token giữa chừng:
- Kế hoạch và danh sách [ ] nằm ở file này; AI đánh dấu ngay sau mỗi bước.
- Mỗi bước B commit riêng trên máy (commit không phải đẩy). Nhưng máy làm việc của AI bị thu hồi khi bỏ lâu, nên commit trên máy có thể mất. **Đề xuất (chờ anh cho phép):** khi sắp hết phiên, đẩy lên một nhánh dự phòng riêng `ban-1.2-dang-lam`, commit có `[skip ci]` để không chạy Kiểm thử. Nhánh `ban-1.2` không đổi. AI sau lấy nhánh đó làm tiếp.
- AI sau: đọc "Đang ở đâu", danh sách Góp ý và kế hoạch này; `git log` nhánh dự phòng nếu có; làm tiếp từ ô [ ] đầu tiên.

**Tài liệu tham khảo cho Bước 9, 10:** `ban-giao/huong-dan/dan-trang-chi-chu-v1.2.txt` (cây giao diện chỉ chữ của mọi màn, có mã HN-, CD-, PG-…) và `thong-bao-va-ghi-chu-v1.2.txt` (chỉ thông báo và chữ giải thích). Đây là bản trích từ mã ở commit `b7f4990` để anh soát chữ, không phải bản chuẩn: mã vẫn là chuẩn.

**Quy tắc đẩy (anh dặn 16/12):** lần đẩy chính (việc mới, thay đổi lớn) thì hỏi anh trước. Lần đẩy phụ để sửa lỗi nhỏ (vd test lỗi sau lần đẩy chính) thì tự đẩy, không cần xin phép. Nên gom việc thành một lần đẩy rồi để Kiểm thử chạy cả bộ. **Anh dặn thêm 16/12 tối:** (anh cho tự đẩy rồi lại dừng: "hoãn không chạy tự động nữa", nên lần đẩy nào cũng HỎI ANH TRƯỚC.) Gom mọi lỗi đã thấy, sửa xong mới đẩy một lần; chờ Kiểm thử chạy hết rồi mới đẩy tiếp; không đẩy riêng phần ghi bàn giao. AI phải theo dõi kết quả Kiểm thử của MỌI lần đẩy (kể cả lần bị hủy vì có lần đẩy sau: xem log xem đã lộ lỗi gì chưa), không được bỏ sót lần nào; lỗi thì báo anh ngay và sửa.

**Ghi chú kỹ thuật cho AI sau:**
- Máy làm việc của AI thường không có Android SDK: chỉ kiểm tra được bằng workflow "Kiểm thử" (tự chạy khi đẩy lên nhánh khác `main`).
- Dựng APK: `gh api -X POST repos/KeyMagic24711/app-chuong-vipassana/actions/workflows/build.yml/dispatches -f ref=ban-1.2 -f 'inputs[phien_ban]=1.2' -f 'inputs[ghi_chu]=...' -f 'inputs[ban_thu]=false'`.
- Khóa ký nằm trong secret của kho; không tự tạo khóa ký.


## Lần 1, 15/12/2026: chỉ tài liệu, chưa có mã

**Sửa:**
- `ban-giao/KE-HOACH-v1.2.md`: thay toàn bộ bằng kế hoạch chi tiết anh Việt đã duyệt ngày 15/12/2026. Bản cũ còn trong lịch sử git (commit 8b23977).

**Làm thêm:**
- Kế hoạch mới gồm: quy tắc bắt buộc, quyết định đã chốt (Q1 đến Q15 theo đề xuất), danh sách 23 việc, thứ tự làm từ bước 0 đến bước 12, các xung đột đã rà và cách xử lý, 11 mockup cần vẽ (M1 đến M11), bản đồ mã, phần để dành cho bản 1.3.
- File bàn giao này.

**Không đổi:** mã nguồn, workflow, mockup, release.

**Việc tiếp theo:** chờ anh Việt nói "bắt đầu", rồi làm từ Bước 0 trong `ban-giao/KE-HOACH-v1.2.md`.

## Lần 2, 15/12/2026: Bước 0 và Bước 1 (nhánh `ban-1.2`)

**Bước 0:** anh nói "bắt đầu". Phiên làm 1.2 là phiên đã làm 1.1a. Tạo nhánh `ban-1.2` từ `sua-loi-v1.1a`, ghi vào `KE-HOACH-v1.2.md`.

**Sửa:**
- Việc 20: Hôm nay đã sửa riêng (có bản sao của ngày) thì tên vẫn lấy từ chương trình gốc, đổi tên chương trình là Hôm nay hiện tên mới. `Plan.Day` thêm `origin` (chương trình gốc) và `label`; tiêu đề, "Sau đó: Chế độ mặc định · …" và thông báo về Chế độ mặc định đều đọc `label`.
- Việc 22: dòng dưới tên ở Hôm nay chỉ còn ngày (vd "Thứ Ba 15/12"), bỏ "Chế độ mặc định" / "Khóa thiền". Ngày cuối khóa vẫn hiện "Ngày cuối". Bỏ thuộc tính `Plan.Day.kind` không còn dùng.

**Làm thêm:**
- Việc 7: workflow "Dựng APK" chạy tay có thêm ô "Ghi chú phát hành" (tiếng Việt, gõ `\n` để xuống dòng; để trống thì ghi số commit như cũ) và ô "Bản thử" (pre-release, không đặt Latest). Ghi chú đi qua biến môi trường để không chèn được lệnh.
- Test: `TodayNameTest` (đổi tên chương trình mặc định khi hôm nay đã sửa riêng; dòng dưới tên chỉ còn ngày), `WorkflowTest` (workflow có 2 ô mới).

**Không đổi:** dữ liệu, giao diện khác, mockup, release.

**Việc tiếp theo:** Bước 2, vẽ mockup M1 đến M11 xin anh duyệt. Chạy thử workflow tạo bản thử có ghi chú tiếng Việt khi anh cho phép.

## Lần 3, 15/12/2026: Bước 2, mockup M1 đến M11 (chờ anh duyệt)

**Làm thêm:**
- `ban-giao/mockup-v1.2/gen12.py`: sinh mockup bản 1.2, dùng lại hàm vẽ và `style.css` của bộ 60 màn (`ban-giao/mockup/` trên nhánh `mockup-14-12-2026`). Chạy: `python3 gen12.py <thư mục ban-giao/mockup của nhánh đó>`.
- `ban-giao/mockup-v1.2/index.html`: 19 màn: M1 Quản trị, M2 Cài đặt, M3 và M3a Hướng dẫn sử dụng, M4 hộp "?", M5 đến M5b Tạo chương trình và Tùy chọn chương trình, M6 và M6a chương trình nhiều ngày, M7 đến M7b Hôm nay, M8 và M8a chuông kết hợp, M9 và M9a Lịch khóa thiền, M10 Menu, M11 Chưa lưu thay đổi.

**Không đổi:** mã nguồn. Bước 3 trở đi chỉ làm màn nào anh đã duyệt.

## Lần 4, 15/12/2026: khóa đã qua giữ 6 tháng (anh đổi quy tắc)

**Sửa gì:** khóa thiền đã qua quá 6 tháng mới tự xóa khỏi lịch, thay cho 60 ngày. Tính theo tháng lịch (`LocalDate.minusMonths(6)`), trong `data/Courses.kt` hàm `housekeeping`.
**Cập nhật kèm:** `KE-HOACH-v1.2.md` (việc 23, câu hỏi 6, bảng file) và mockup M9, M9a ghi "6 tháng".
**Test mới:** `PastCourseCleanupTest`: khóa xong khoảng 110 ngày trước còn; khóa xong gần 8 tháng trước bị xóa.

## Lần 5, 15/12/2026: anh sửa mockup M5 (chưa có mã)

- M5, M5a: bỏ chữ "Công tắc"; "Dùng cho khóa thiền" và "Đánh số ngày tự động" thành công tắc như 2 dòng kia, đều có "?".
- Khóa thiền cũng tắt được "Đánh số ngày tự động": bật thì đánh số từ Ngày 0 (ngày khai giảng), tắt thì tự đặt tên từng ngày. Ngày khai giảng vẫn giữ. Đã ghi vào `KE-HOACH-v1.2.md` (bảng quyết định, Bước 6) và mockup M3a, M5, M5a.
- Bỏ màn M5a và khối chữ "Khóa thiền:" trên màn Tạo chương trình; giải thích nằm trong nút "?" (anh chốt 15/12). Bật Dùng cho khóa thiền thì Bảo vệ bằng mật khẩu tự bật sẵn, tắt được.
- Mục "Hôm nay là ngày này" ở menu ngày chỉ hiện khi chương trình đang là Chế độ mặc định (anh chốt 15/12).
- Bỏ M8a. M8: thanh thời gian chuông kết hợp là tổng cả bộ gồm khoảng lặng, không ghi đang ở phần mấy hay khoảng lặng (anh chốt 15/12).
- Hướng dẫn quản trị tách riêng (anh chốt 15/12): mockup M3b, chỉ mở từ trong Quản trị; Hướng dẫn sử dụng (M3) bỏ các mục quản trị, mục "Màn hình chính và Ghim màn hình" thành "Ghim màn hình". Ghi vào Bước 10 của kế hoạch.
- Thêm M3c: mục mẫu "Cài app làm màn hình chính" (cài và thôi dùng), đặt đầu Hướng dẫn quản trị; anh nói đây là phần quan trọng nhất.

## Lần 6, 15/12/2026: Bước 5 (sao lưu) và Bước 4 (Quản trị), chưa chạy Kiểm thử

**Bước 5, sửa gì:** `data/Backup.kt`: bỏ giới hạn 7 bản tự sao lưu. Bản mới chỉ tạo khi dữ liệu khác bản gần nhất (so mã băm như cũ), nên không cần xóa bản cũ. Thêm `usageText` (số bản và dung lượng) và `deleteAuto` (xóa một bản). Cài đặt › Sao lưu và màn Khôi phục bỏ câu "giữ 7 bản gần nhất".
**Test mới:** `BackupKeepAllTest`: hai lần sao lưu không đổi gì chỉ có 1 bản; đổi dữ liệu 8 lần thì có đủ 9 bản, không bản nào bị xóa.

**Bước 4, sửa gì (mockup M1, M2):**
- `ui/AdminScreen.kt` chia 3 khối nền be: Mật khẩu (ô mật khẩu, Hỏi mật khẩu, Việc cần mật khẩu kèm "n/15 việc đang tích"), Công tắc (Hiện Tạm tắt chuông ở menu, kênh phát, thời gian lặng), Sao lưu (dòng "Các bản tự sao lưu" với số bản và dung lượng, mở danh sách khôi phục).
- Đổi tên "Thao tác cần mật khẩu" thành "Việc cần mật khẩu" ở mọi chỗ.
- Cài đặt: bỏ dòng "Đổi mật khẩu quản trị" (Q1, đổi mật khẩu chỉ trong Quản trị); nhóm "Dữ liệu và bảo mật" đổi tên thành "Dữ liệu". Xóa màn `ChangePasswordScreen` và đường dẫn `Sub.ChangePw`.
- Lời giải thích trong nút "?" giữ nguyên chữ cũ; sẽ đổi theo bảng chữ ở Bước 3 khi anh duyệt.
- Chưa làm (để bước sau): "Hiện Hướng dẫn sử dụng ở menu" (Bước 9), khối Màn hình chính và Ghim (Bước 10), danh sách việc 15 thành 13 (Bước 6).
**Test mới:** `LockUiTest.adminHasThreeBlocksAndSettingsHasNoChangePassword`. Sửa `LockUiTest`, `LockTest` theo tên mới.

## Lần 7, 15/12/2026: Bước 3, chữ nút "?" theo bảng anh duyệt, chưa chạy Kiểm thử

Nguồn chữ: Claude Doc "Bảng chữ nút ? bản 1.2 Vipassana Bell" (anh duyệt 15/12). Chữ tiếng Anh dịch theo bản tiếng Việt.

**Sửa gì:**
- `ui/Kit.kt`: thêm `HelpText`: hộp "?" tách đoạn theo dòng, dòng bắt đầu "- " thành gạch đầu dòng có dấu chấm tròn, thụt lề treo (việc 10); cuộn được khi dài. `TopBar` có thêm tham số `help`.
- `ui/AdminScreen.kt`: "Hỏi mật khẩu" đổi thành "Bật Mật khẩu"; "Việc cần mật khẩu" đổi thành "Danh sách thao tác cần mật khẩu", dòng đếm "n/15 thao tác đang tích". Lời "?" mới cho ô mật khẩu, công tắc, danh sách, ba mục Công tắc.
- Danh sách thao tác: chỉ nhóm Chương trình chuông và 7 thao tác có nút "?" (Sửa chuông của hôm nay, Cập nhật ngày này vào lịch gốc, Đổi ngày đang ở của khóa, Đặt/đổi/bỏ Chế độ mặc định, Xóa chương trình, Xóa nhạc chuông, Nhập file sao lưu). Các nhóm, thao tác khác tên đã đủ rõ nên bỏ nút "?". Bỏ mọi câu "Mặc định tích".
- Bỏ phần Quên mật khẩu ở mọi chỗ (Quản trị và hộp nhập mật khẩu), xóa hàm `forgotHelp`, vì Quản trị xem được mật khẩu đang dùng.
- `ui/TodayScreen.kt`: lời "Sửa chuông hôm nay hoạt động thế nào?" theo bảng mới, có gạch đầu dòng.
- 3 nút "?" mới: cạnh tiêu đề màn Chương trình chuông; dòng Tự sao lưu mỗi ngày (bỏ dòng giải thích nhỏ, chỉ còn "Bản mới nhất ..." khi có); dòng Ghim màn hình ở Cài đặt.
- Chữ "bấm ... chọn" trong lời Sửa chuông của hôm nay ghi bằng ký hiệu ⋮ cho khớp nút menu trên app.
- Hai thao tác Sửa chương trình Khóa thiền và Tạo, sửa chương trình thường chưa có nút "?" vì Bước 6 (Q6) sẽ bỏ hai mục này.

**Còn lại:** lời "?" nói "Xóa bớt bản cũ trong Quản trị › Sao lưu" nhưng nút xóa từng bản chưa có trên màn (cần mockup danh sách bản sao lưu trước).

**Test:** viết lại `HelpTest` theo chữ mới (đếm đúng 6 nút "?" khi thu gọn, 14 khi mở danh sách; không còn Quên mật khẩu). Test mới `HelpTest.helpShowsBulletLines` (gạch đầu dòng hiện thành dòng riêng có dấu chấm) và `HelpTest.newHelpButtons` (3 nút "?" mới). Sửa `LockUiTest`, `LockTest` theo tên mới.
**Sửa sau lần chạy Kiểm thử đầu:** `HelpTest` gọi `AdminScreen {}` nên lambda rơi vào tham số `onOpenBackups` mới (Bước 4), thiếu `onBack`; đổi thành `AdminScreen(onBack = {})`.

## Lần 8, 15/12/2026: mục "Đang ở đâu" và câu lệnh tiếp quản, sửa HelpTest

**Làm thêm:** theo yêu cầu anh, đầu file này có mục "Đang ở đâu" (cập nhật mỗi lần đẩy) và file mới `ban-giao/LENH-TIEP-TUC.md` chứa câu lệnh gửi AI khác để làm tiếp ở bất kỳ giai đoạn nào cho tới khi có release v1.2.
**Sửa:** `HelpTest.newHelpButtons` bấm thẳng nút "?" trên thanh tiêu đề màn Chương trình chuông (thanh tiêu đề không cuộn nên `performScrollTo` báo lỗi).
**Kết quả Kiểm thử lần chạy trước:** 269 test, 2 lỗi (`HelpTest.newHelpButtons` đã sửa ở đây; `PreviewTest` xem mục Đang ở đâu).

## Lần 9, 15/12/2026: Kiểm thử xanh, cập nhật mục Đang ở đâu

**Chỉ tài liệu:** Kiểm thử trên `bd36d6e` xanh hết sau khi chạy lại 2 job lỗi ngẫu nhiên (mạng Maven 429, test máy ảo). Mục "Đang ở đâu" ghi lại các lỗi ngẫu nhiên này và việc tiếp theo.

## Lần 10, 15/12/2026: bản thử v1.2-thu1

**Làm thêm:** anh chọn dựng bản thử. Chạy workflow "Dựng APK" trên nhánh `ban-1.2` (commit `3087e48`), phiên bản `1.2-thu1`, ô "Bản thử" bật: release `v1.2-thu1` là pre-release, có file `VipassanaBell-1.2-thu1.apk`; Latest vẫn là v1.1a. Ghi chú tiếng Việt liệt kê những gì đã có và chưa có.
**Không đổi:** mã nguồn.

## Lần 11, 15/12/2026: Bước 6a, dữ liệu 3 công tắc và bỏ 2 quyền Sửa chương trình

**Sửa:**
- `data/Db.kt`: CSDL lên phiên bản 5 (`migration45`). Chương trình có thêm `protect` (Bảo vệ bằng mật khẩu) và `numbered` (Đánh số ngày tự động, mặc định bật). "Hiện thanh thời gian khi phát" là `showSeek`, dùng lại cột cũ `groupSit` (Thiền chung bản 1.1 đã có thanh tua) nên không phải đổi cột. Không xóa dữ liệu, nhãn ngày giữ nguyên.
- Bảo vệ lấy đúng như 2 quyền cũ trong danh sách thao tác cần mật khẩu: tích "Sửa chương trình Khóa thiền" thì khóa thiền được bảo vệ, tích "Tạo, sửa chương trình thường" thì chương trình thường được bảo vệ (`Lock.oldProgramLocks`). Máy cài mới: Khoá 10 ngày có sẵn bật bảo vệ.
- `data/Lock.kt`: bỏ `COURSE_PROGRAM`, `PROGRAM_EDIT` (Q6), còn 13 thao tác. Tên cũ còn lưu trong máy được bỏ qua. Sửa chương trình hỏi mật khẩu khi và chỉ khi chương trình bật bảo vệ (`Lock.askProgram`, `Gate.requireProgram`); tắt "Bật Mật khẩu" hoặc vừa mở khóa thì không hỏi. Tạo và nhân bản chương trình không hỏi mật khẩu.
- `data/Backup.kt`: file sao lưu phiên bản 5. Nhập file cũ (trước 1.2) thì bảo vệ lấy theo 2 quyền cũ ghi trong file.
- `Program.dayName`: tắt đánh số thì tên ngày là tên tự đặt (chưa đặt thì vẫn "Ngày 3"). Thêm `fullDayName`: "Ngày 2 · Vipassana".
- Giao diện mới chỉ sửa đủ để chạy (Tạo chương trình vẫn kiểu cũ), làm đúng mockup ở Bước 6b.

**Test mới:** `MigrationTest.upgradeFromVersion4SetsSwitches` (CSDL bản 1.1a mở được, đúng công tắc, nhãn giữ nguyên), `LockTest.thirteenActsAndProtectAsks`, `LockTest.oldProgramLocksMapToProtect`, `LockUiTest.createProgramNeverAsksPassword`, `protectedProgramAsksPassword`, `unprotectedProgramEditsDirectly`. `CourseFlowTest`, `UiFlowTest` tắt "Bật Mật khẩu" trong lúc tạo khóa thử (khóa thiền mới tự bật bảo vệ).

**Không đổi:** mockup, release, workflow.

**Việc tiếp theo:** chờ Kiểm thử, rồi Bước 6b.

## Lần 12, 15/12/2026: Bước 6b, giao diện chương trình và ngày theo mockup M5, M5b, M6, M7

**Sửa:**
- Màn Tạo chương trình (M5): tên và 4 công tắc Dùng cho khóa thiền, Đánh số ngày tự động (bật sẵn), Bảo vệ bằng mật khẩu, Hiện thanh thời gian khi phát. Mỗi công tắc có nút "?", không có dòng giải thích nhỏ. Bật Dùng cho khóa thiền thì Bảo vệ tự bật theo, tắt được. Bỏ 2 ô tích cũ và khung giải thích.
- Tùy chọn chương trình (M5b): tiêu đề "Tùy chọn chương trình", dưới là tên chương trình; Đặt làm Chế độ mặc định, 4 công tắc, Đổi tên, Nhân bản, Xóa. Đổi công tắc theo Bảo vệ bằng mật khẩu của chính chương trình đó.
- Danh sách ngày (M6): tên "Ngày 2 · Vipassana" (tắt đánh số thì chỉ tên tự đặt), nhãn Bắt đầu khóa hoặc Hôm nay, nút ⋮ thay mũi tên. Giữ lâu vẫn mở menu. Chế độ mặc định nhiều ngày ghi "3 ngày, chạy vòng · Chế độ mặc định". Bỏ nhãn "Thiền chung".
- Chương trình một ngày vẫn hiện thẳng danh sách chuông, có nút "Thêm ngày" ở cuối.
- Menu ngày (M6a) là menu nhỏ ngay tại ngày: Đặt làm ngày bắt đầu khóa (khóa thiền), Thêm nhãn hoặc Đổi nhãn/Xóa nhãn (đánh số) hoặc Đổi tên ngày (tắt đánh số), Hôm nay là ngày này (chỉ Chế độ mặc định), Chèn ngày trước/sau, Sao chép chuông sang…, Xóa ngày.
- Hôm nay (M7, M7a, M7b): Chế độ mặc định giữ tên chương trình, dòng dưới là ngày và tên ngày ("15/12 · Ngày 2 · Vipassana"); xem ngày khác ghi "Đang xem Ngày 3 · hôm nay là Ngày 2". Khóa thiền tắt đánh số thì dùng tên tự đặt.
- `LogicTest.backupFingerprintChangesOnlyWithData`: chờ việc nền lúc mở app xong rồi mới so dấu (lỗi ngẫu nhiên ở commit b67d6e9, test sai chứ app không sai).
- `MigrationTest`: sửa kỳ vọng thanh thời gian (chương trình 3 mới là Thiền chung cũ).

**Test mới:** `LogicTest.numberedSwitchKeepsDayNamesAsLabels` (tắt, bật đánh số giữ tên thành nhãn; tiêu đề Hôm nay của Chế độ mặc định nhiều ngày), `LogicTest.newCourseIsProtectedByDefault`.

**Chờ anh duyệt:** lời "?" của 4 công tắc.

**Không đổi:** mockup (M5 trong mockup còn dòng giải thích nhỏ dưới công tắc; mã làm theo quy tắc của anh: có "?" thì không có dòng nhỏ), release, workflow.

**Việc tiếp theo:** chờ Kiểm thử, rồi Bước 7 (chuông kết hợp phát như một file).

## Lần 13, 15/12/2026: Bước 7, chuông kết hợp tính cả bộ như một file (mockup M8)

Phiên mới tiếp quản (task "Làm xong Vipassana Bell bản 1.2"). Trước khi làm: chạy lại job máy ảo lỗi của Lần 12, xanh.

**Sửa:**
- `data/Ext.kt`: thêm `Timeline.Whole` (chỗ bắt đầu và độ dài từng bài tính từ đầu bộ): `total` là tổng cả bộ gồm khoảng lặng, `seek(x)` cho biết phát bài nào từ đâu hoặc chờ bao lâu tới bài sau, `position(...)` cho biết đang ở đâu. `Timeline.Result.whole()` tạo từ lịch phát.
- `alarm/RingService.kt`: chuông có cài đặt mở rộng thì giữ `whole`. `progress()` trả về vị trí và tổng của cả bộ, kể cả khi đang im lặng chờ phần sau (thời gian vẫn chạy). `seekTo()` tua trên cả bộ: tua vào một bài thì phát đúng chỗ đó; tua vào khoảng lặng thì im, hết khoảng lặng phát bài sau. Tua dời giờ các bài sau (`shift`) chỉ trong lần kêu này, không đổi chuông đã lưu. Kéo tới cuối thanh thì phát giây cuối chứ không dừng ngay. Tua lùi thì giữ máy thức tới hết bộ (`holdAwake`).
- Dòng nhỏ dưới giờ chuông: chuông kết hợp hiện tên chuông, không đổi theo phần. Chuông một bài vẫn hiện tên nhạc như cũ.
- `ui/RingActivity.kt`: đếm ngược (khi tắt Hiện thanh thời gian) lấy theo cả bộ, gồm khoảng lặng và các lần tua.

- Lời "?" của 4 công tắc (`courseHelp`, `numberedHelp`, `protectHelp`, `seekHelp` cuối `ui/ProgramScreens.kt`): anh duyệt cả 4 ngày 15/12, dặn xuống dòng hợp lý và có gạch đầu dòng cho dễ đọc. Đã chia dòng, giữ nguyên ý.

**Test mới:** `HelpTest.switchHelpIsSplitIntoShortLinesWithBullets`, `WholeBellTest` (bộ 3 phần có lặng tổng 1:12:00; tua vào bài; tua vào khoảng lặng chờ đúng 3 phút; đếm ngược gồm khoảng lặng; tua quá cuối), `RingUiTest.combinedBellShowsWholeSetTime`, `RingUiTest.combinedBellWithoutSeekBarCountsDownWholeSet`.

**Không đổi:** dữ liệu, mockup, release, workflow. Phát thử và Chạy thử nhanh giữ như cũ.

**Việc tiếp theo:** chờ Kiểm thử, rồi Bước 8 (Lịch khóa thiền, mockup M9, M9a).

## Lần 14, 15/12/2026: Bước 8, Lịch khóa thiền (mockup M9, M9a)

**Sửa:**
- `ui/ScheduleScreens.kt`: bỏ 2 thẻ Sắp tới / Đã qua. Một danh sách: khóa đang chạy ở đầu, dòng "Sau đó", các khóa sắp tới theo tháng. Cuối danh sách có dòng nhỏ "Khóa đã qua (n) ▾", bấm để mở hoặc thu gọn (khóa mới nhất trước, chữ nhạt, nút Xóa); dưới cùng dòng "Khóa đã qua quá 6 tháng tự xóa khỏi lịch.". Không có khóa đã qua thì ẩn dòng này.
- Bỏ câu giải thích nhỏ dưới thẻ khóa đang chạy (`courseAutoNote`), vì mockup M9 không có.
- Hộp xóa khóa đã qua ghi "Khóa đã qua này sẽ bị xóa khỏi lịch." (khóa sắp tới giữ câu cũ).
- `UiFlowTest`: chờ chữ "Thêm lịch mới" / "New course" thay cho thẻ Sắp tới / Upcoming đã bỏ.

- Sửa sau lần đẩy đầu: lần thay chữ hộp xóa lỡ áp vào cả hộp xóa trong màn sửa lịch (chỗ đó không có biến `i`, nên không biên dịch được); trả hộp đó về câu cũ.

**Test mới:** `ScheduleListTest` (khóa đã qua ẩn dưới một dòng, mở và thu gọn; không có khóa đã qua thì không có dòng; xóa được khóa đã qua).

**Không đổi:** dữ liệu, thời hạn tự xóa 6 tháng (đã có từ Lần 4), release, workflow.

## Lần 15, 15/12/2026: bản thử v1.2-thu2

**Làm thêm:** anh chọn dựng bản thử sau Bước 8. Chạy workflow "Dựng APK" trên nhánh `ban-1.2`, phiên bản `1.2-thu2`, ô "Bản thử" bật: release `v1.2-thu2` là pre-release, có file APK; Latest vẫn là v1.1a. Ghi chú tiếng Việt liệt kê những gì có thêm so với `v1.2-thu1` và những gì chưa có.
**Không đổi:** mã nguồn (lần đẩy này chỉ sửa file bàn giao).

## Lần 16, 15/12/2026: công tắc Nhớ mật khẩu 10 phút (anh yêu cầu thêm)

Anh nói: nhập mật khẩu một lần thì 10 phút không hỏi lại phải thành công tắc trong Quản trị, bật mới có; mặc định lần nào cũng phải nhập. Anh chọn "Hỏi mỗi lần sửa": khi tắt, sửa chương trình được bảo vệ thì mỗi lần thêm, sửa, xóa một chuông đều hỏi. Mockup M1a, M1b: `ban-giao/mockup-v1.2/m1a-nho-mat-khau.html` (anh duyệt cùng lúc chọn cách hỏi).

**Sửa:**
- `data/Prefs.kt`: thêm `rememberPw` (mặc định tắt), đi theo file sao lưu như `askPassword`. Không đổi CSDL.
- `ui/Guard.kt`: `Gate` chỉ tính lần nhập mật khẩu vừa rồi (`Admin.unlocked()`) khi bật `rememberPw`; tắt thì thao tác nào cần mật khẩu cũng hỏi.
- `ui/AdminScreen.kt`: khối Mật khẩu thêm công tắc "Nhớ mật khẩu 10 phút" dưới Bật Mật khẩu, dòng nhỏ "Tắt: lần nào cũng hỏi mật khẩu", nút ? (`rememberHelp`). Xám khi tắt Bật Mật khẩu. Tắt công tắc thì quên luôn lần nhập trước.

**Test mới:** `RememberPasswordTest` (mặc định tắt; tắt thì vừa nhập đúng vẫn hỏi lại; bật thì không hỏi lại; đi theo sao lưu; công tắc dưới Bật Mật khẩu, xám khi tắt Bật Mật khẩu), `HelpTest.rememberPasswordHelp`. `HelpTest` đếm thêm 1 nút ? ở Quản trị.

**Không đổi:** dữ liệu CSDL, release, workflow.

## Lần 17, 15/12/2026: lời hai trang hướng dẫn anh đã duyệt (chưa có mã Bước 9)

Anh sắp hết hạn mức, dặn đẩy ngay để AI khác tiếp quản được.

**Sửa:** mục "Đang ở đâu": ghi lần xanh của `b7f4990` và 3 test lỗi ngẫu nhiên, viết lại "Việc tiếp theo" cho Bước 9, 10.

**Làm thêm:** thư mục `ban-giao/huong-dan/`:
- `huong-dan-su-dung-v1.2.md`: lời Hướng dẫn sử dụng 10 mục, anh duyệt 15/12.
- `huong-dan-quan-tri-v1.2.md`: lời Hướng dẫn quản trị 9 mục, bản anh tự sửa và duyệt 15/12, cuối file có ghi chú việc lập trình.
- `dan-trang-chi-chu-v1.2.txt`, `thong-bao-va-ghi-chu-v1.2.txt`: bản trích chữ trong app để anh soát.

**Không đổi:** mã nguồn, test, workflow, mockup, release.

## Lần 18, 15/12/2026: thêm 1 quy tắc vào câu lệnh tiếp quản

**Sửa:** `ban-giao/LENH-TIEP-TUC.md` thêm dòng quy tắc anh đồng ý: lời hướng dẫn trong `ban-giao/huong-dan/` dùng nguyên văn; trước khi sửa mã Bước 10 gửi anh danh sách sẽ đổi gì để duyệt.

**Không đổi:** mã nguồn, test, mockup, release.

## Lần 19, 15/12/2026: Bước 9, trang Hướng dẫn sử dụng (mockup M2, M3, M3a, M4, M10)

AI mới tiếp quản (anh gửi câu lệnh tiếp quản lúc 21:25). Đã kiểm tra: mã và CI khớp ghi chép Lần 18; Kiểm thử của `adce8f0` (chỉ đổi tài liệu) đang chạy lúc nhận việc.

**Làm thêm:**
- `ui/GuideScreen.kt` (mới): một màn dùng chung cho trang hướng dẫn. Mục lục có ô tìm (gõ không dấu vẫn tìm ra, hiện dòng có chữ cần tìm dưới tên mục), mỗi mục một màn: tiêu đề nhỏ vàng, bước đánh số, gạch đầu dòng, chữ đậm, ví dụ in nghiêng, hộp lưu ý (dòng "> "), chỗ "Ảnh: …" là khung trống chờ Bước 11.
- Lời lấy nguyên văn: `app/src/main/assets/huong-dan-su-dung.md` là bản chép của `ban-giao/huong-dan/huong-dan-su-dung-v1.2.md`; test `GuideTest.assetIsTheApprovedTextVerbatim` báo lỗi nếu hai bản khác nhau. Sửa lời thì sửa file trong ban-giao rồi chép sang assets.
- Cài đặt có nhóm "Trợ giúp › Hướng dẫn sử dụng" (luôn hiện).
- Quản trị › Công tắc: "Hiện Hướng dẫn sử dụng ở menu" (mặc định tắt). Có nút ? nên không có dòng giải thích nhỏ (theo quy tắc anh chốt; mockup M1 còn dòng nhỏ). Lời ?: "Tắt (mặc định): menu không có mục Hướng dẫn sử dụng, mục này chỉ còn trong Cài đặt. / Bật: menu có thêm mục Hướng dẫn sử dụng, dưới Cài đặt." Khóa `showGuide` có trong exportMap/importMap. Bật thì menu ☰ có mục Hướng dẫn sử dụng dưới Cài đặt (M10).
- Hộp ? có link "Xem hướng dẫn đầy đủ ›" bên trái nút Đã hiểu (M4): Chương trình chuông, Dùng cho khóa thiền, Bảo vệ, Hiện thanh thời gian → mục 3; Đánh số ngày tự động → mục 4; Tự sao lưu mỗi ngày → mục 8; Ghim màn hình → mục 9. Link vẫn mở được khi công tắc ở Quản trị tắt (Q13). Hộp ? của Quản trị chưa có link (sẽ mở Hướng dẫn quản trị ở Bước 10).
- Trang hướng dẫn chỉ có tiếng Việt (lời anh duyệt là tiếng Việt); để tiếng Anh thì tiêu đề màn đổi, nội dung vẫn tiếng Việt.

**Sửa:**
- Câu bỏ ghim ở hộp ? Ghim màn hình (Cài đặt) và bước 3 màn Ghim: "Bỏ ghim: giữ nút Quay lại (máy dùng 3 nút thì giữ cùng lúc Quay lại và Gần đây), rồi nhập mã khóa của máy. Lúc ghim, máy cũng hiện cách bỏ ghim." (anh đã đồng ý).
- `HelpTest`: Quản trị thêm 1 nút ? nên đếm 8 thay 7.

**Test mới:** `GuideTest` (lời nguyên văn, 10 mục đúng thứ tự và không có mục quản trị, tìm không dấu, mục lục mở mục và lọc khi tìm, không còn ký hiệu Markdown, link trong hộp ? mở đúng mục, Cài đặt có Hướng dẫn sử dụng và câu bỏ ghim mới, màn Ghim, công tắc Quản trị lưu và sao lưu).

**Không đổi:** mockup, release, workflow, cơ sở dữ liệu.

## Lần 20, 15/12/2026: sửa test của Bước 9

**Sửa:**
- `HelpTest.kt`: Lần 19 lỡ xóa dòng khai báo `val helps = …` khi đổi số nút ? ở Quản trị từ 7 lên 8, nên job "Dựng, lint, unit test" không biên dịch được test (mã app vẫn dựng được). Thêm lại dòng đó. Job "Test giao diện trên máy ảo" của Lần 19 đã xanh.

**Làm thêm:** không.

## Lần 21, 15/12/2026: Bước 10, chế độ màn hình chính và Hướng dẫn quản trị (mockup M1, M3b, M3c, M11)

Anh duyệt danh sách thay đổi lúc 22:25 ngày 15/12 (gửi trong thread task).

**Làm thêm:**
- `AndroidManifest.xml`: activity-alias `.ui.HomeAlias` (HOME + DEFAULT) trỏ tới MainActivity, **mặc định tắt**, nên cài app không tự thành màn hình chính.
- `ui/HomeMode.kt` (mới): bật/tắt alias; kiểm tra đang là màn hình chính (Android 10 trở lên dùng RoleManager.isRoleHeld, máy cũ dùng resolveActivity); hộp hỏi RoleManager.createRequestRoleIntent(ROLE_HOME); Mở Cài đặt điện thoại = Settings.ACTION_HOME_SETTINGS, không có thì ACTION_SETTINGS; **Thôi dùng** = tắt alias rồi gửi lệnh Home để máy về hoặc hỏi màn hình chính cũ (chắc hơn chỉ mở Cài đặt, nhất là máy Xiaomi).
- `ui/MainActivity.kt`: bấm Home khi app là màn hình chính (onNewIntent có CATEGORY_HOME) thì về Hôm nay từ bất cứ màn nào, đóng menu; Quay lại ở Hôm nay không thoát app. Khởi động lại máy thì hệ thống tự mở màn hình chính, tức app. Đọc lại trạng thái mỗi lần app trở lại (onResume).
- Hộp **Chưa lưu thay đổi** khi bấm Home (M11): màn Sửa chuông hỏi Ở lại / Bỏ / Lưu ("Bạn vừa bấm nút Home. Lưu thay đổi của chuông 09:30 Thiền tự do trước khi về Hôm nay?"); Lưu hoặc Bỏ thì về Hôm nay. Màn sửa Lịch khóa thiền dùng lại hộp "Bỏ thay đổi?" có sẵn (lưu ở đó còn qua hỏi ngày đã qua và mật khẩu nên không có nút Lưu trong hộp này); Bỏ thay đổi thì về Hôm nay. Cách làm: màn đang sửa dở đăng ký `HomeMode.guard`.
- Quản trị: khối **Màn hình chính và Ghim** đặt giữa khối Mật khẩu và Công tắc (như M1): dòng Dùng app làm màn hình chính (Đang dùng · bấm nút Home là về Hôm nay / Chưa dùng, nút Thôi dùng khi đang dùng), Chọn ứng dụng màn hình chính (Mở hộp chọn của điện thoại), Mở Cài đặt điện thoại; khi đang dùng có dòng "Đang dùng làm màn hình chính nên Ghim màn hình tắt." Không hỏi mật khẩu. Bỏ câu lưu ý Xiaomi về cử chỉ trong mockup vì lời đã duyệt (thẻ Xiaomi) nói khác; anh đã biết.
  - Lời ? của khối (mới, ghép từ câu đã duyệt ở Hướng dẫn quản trị mục 1 và Lưu ý): "Khi Vipassana Bell là màn hình chính, bấm Home ở đâu cũng về màn Hôm nay, bấm Quay lại không thoát được app. Hợp với máy chỉ dùng để báo chuông ở thiền đường. / Đang là màn hình chính thì Ghim màn hình tự tắt." Cần đưa anh xem.
- Quản trị: nút **Hướng dẫn quản trị** trong thẻ "Lối vào…" ở đầu màn (M1). Hộp ? của Quản trị có link "Xem hướng dẫn đầy đủ ›" mở **Hướng dẫn quản trị** đúng mục: Mật khẩu, Bật Mật khẩu, Nhớ mật khẩu 10 phút → mục 4; Danh sách thao tác và nhóm Chương trình chuông → 5; Màn hình chính và Ghim → 1; 2 công tắc menu → 7; Kênh phát, Thời gian lặng → 8. Hướng dẫn quản trị không mở được từ Cài đặt, menu hay Hướng dẫn sử dụng.
- `app/src/main/assets/huong-dan-quan-tri.md`: phần trên dấu `---` của `ban-giao/huong-dan/huong-dan-quan-tri-v1.2.md`, nguyên văn (không có phần ghi chú cho AI lập trình). Sửa lời thì sửa file trong ban-giao rồi chép lại; test so hai bản.
- `ui/GuideScreen.kt`: dùng cho cả hai trang (ô tìm "Tìm trong hướng dẫn quản trị" ở trang quản trị). Thẻ `<details data-brand>` hiện thành thẻ chạm để mở/đóng, không lộ mã HTML. Thẻ của máy đang dùng (Build.MANUFACTURER, Build.BRAND) mở sẵn; không khớp hãng nào thì mở thẻ Hãng khác; các thẻ còn lại gom vào thẻ **Xem hãng khác** (đóng sẵn). Dòng tìm thấy cũng bỏ mã HTML.
- Màn Ghim màn hình: khi đang là màn hình chính có thẻ "Đang dùng làm màn hình chính nên Ghim màn hình tắt."
- Đối chiếu tên nút (ghi chú việc 3): các tên trong hướng dẫn đặt đúng như vậy trong app; Tạm tắt chuông nằm ở menu ☰, khớp mục 7.

**Test mới / sửa:**
- `HomeModeTest.kt` (mới): lời Hướng dẫn quản trị đúng bản duyệt; 9 mục, mục 1 là Cài app làm màn hình chính; chọn đúng thẻ hãng; thẻ không lộ HTML và Xem hãng khác đóng sẵn; nút và link ? của Quản trị mở Hướng dẫn quản trị; Thôi dùng tắt chế độ; Chọn ứng dụng bật alias; Ghim màn hình báo tắt; bấm Home về Hôm nay; sửa chuông dở mà bấm Home thì hỏi Ở lại / Bỏ.
- `HelpTest.kt`: Quản trị có 9 nút ? (thêm khối Màn hình chính và Ghim), Kênh phát giờ là nút thứ 8.
- Hướng dẫn sử dụng không có mục quản trị: đã có test ở `GuideTest` (Lần 19).

**Chưa làm được trong test máy ảo / Robolectric:** hộp hỏi thật của Android (RoleManager) và việc máy về màn hình chính cũ sau Thôi dùng; cần anh cài thử trên máy thật.

## Lần 22, 15/12/2026: sửa test của Bước 10

**Sửa:**
- `HomeModeTest.homePressGoesBackToToday`: test chờ nút "Về Hôm nay" ở màn Cài đặt, nhưng màn mở từ menu có nút ☰ chứ không có nút đó (mã app đúng, test sai). Đổi sang nhận màn Cài đặt bằng dòng "Âm lượng chuông".
- Kiểm thử Lần 21 trên máy ảo lỗi `UiFlowTest.addBellFromToday` ("performMeasureAndLayout called during measure layout"), cùng kiểu lỗi ngẫu nhiên đã ghi ở mục Kiểm thử; không do mã Bước 10.

**Làm thêm:** không.

## Lần 23, 15/12/2026: sửa lại test bấm Home

**Sửa:**
- `HomeModeTest.homePressGoesBackToToday`: Lần 22 vẫn lỗi vì bấm menu rồi Cài đặt trong Robolectric không mở được màn Cài đặt (menu chưa mở xong). Đổi sang mở màn Lịch khóa thiền bằng yêu cầu như khi bấm thông báo (`openRequest = "SCHEDULE"`), nhận màn bằng nút "Thêm lịch mới", bấm Home thì nút đó phải mất.
- Kiểm thử Lần 22 trên máy ảo lỗi `UiFlowTest.longPressDayShowsDayOptions` (hết 5 giây chờ), không liên quan Bước 10 (app chưa là màn hình chính trong test máy ảo); ghi thêm vào danh sách lỗi ngẫu nhiên nếu lặp lại.

**Làm thêm:** không.

## Lần 24, 15/12/2026: Bước 11, ảnh cho trang hướng dẫn

**Bản thử:** anh bảo "Dựng bản thử" (23:18): đã dựng `v1.2-thu3` (pre-release) từ `6eb92c5` (Bước 10), có APK. Lần 23 Kiểm thử xanh cả 2 job.

**Làm thêm (Bước 11, việc 5):**
- 7 dòng "Ảnh: …" của Hướng dẫn sử dụng giờ hiện ảnh chụp thật của app (tiếng Việt, giao diện sáng), rộng khoảng 3/4 màn, bo góc. Lời hướng dẫn giữ nguyên văn; chữ "Ảnh: …" không hiện trên màn nữa, chỉ làm mô tả cho người đọc màn hình (TalkBack).
- Bảng dòng → ảnh: `Guide.IMAGES` trong `ui/GuideScreen.kt` (Thiết lập ban đầu, Hôm nay, Tạo chương trình, danh sách ngày (lấy màn Khóa 10 ngày), Thêm lịch khóa thiền, chuông kết hợp 2 phần (Cài đặt mở rộng theo đúng ví dụ 17:50 và 18:00 trong hướng dẫn), Khắc phục sự cố).
- Ảnh không commit vào kho: `GuideShotsTest` chụp bằng Robolectric/Roborazzi, thu về 540 điểm ảnh ngang, nén JPEG 0.75 (cách nén sửa ở Lần 25) (mỗi ảnh dưới 150 KB, tổng dưới 700 KB). Workflow "Dựng APK" và "Kiểm thử" có bước "Chụp ảnh cho trang hướng dẫn" chạy test này với `GUIDE_DIR=app/src/main/assets/guide` ngay trước khi dựng, nên ảnh luôn khớp giao diện của chính bản đó. `.gitignore` có `app/src/main/assets/guide/`. Thiếu ảnh (dựng ở máy không chạy bước này) thì dòng ảnh ẩn đi.
- Hướng dẫn quản trị: dòng "Ảnh: hộp chọn ứng dụng màn hình chính." không có ảnh (đó là hộp của Android, mỗi hãng một kiểu, test không chụp được), nên ẩn.
- Test mới: `GuideImagesTest` (mỗi dòng Ảnh có trong bảng, không quá 8 ảnh, dòng quản trị ẩn, ảnh không commit), `GuideShotsTest` (chụp và kiểm cỡ file). `GuideTest.sectionShowsNoMarkdownSymbols` sửa: không còn chữ "Ảnh:" trên màn.

## Lần 25, 15/12/2026: sửa test chụp ảnh hướng dẫn (Bước 11)

- Lần 24: `GuideShotsTest` không biên dịch được vì dùng `java.awt` và `javax.imageio` (test Android không có). Giờ Roborazzi thu nhỏ ảnh (resizeScale 0.5, còn 540 điểm ảnh ngang), rồi `Bitmap.compress` nén JPEG 75; Robolectric không nén được thì giữ PNG (app vẫn mở được). Log in cỡ từng ảnh ("Ảnh hướng dẫn: … KB").
- Máy ảo Lần 24 lỗi ngẫu nhiên `tappingTodayNeverOpensPause` (hết 5 giây chờ) và `createCourseAddDaysThenBellsThenSchedule`, không liên quan Bước 11.

## Lần 26, 15/12/2026: chỉ cập nhật bàn giao

- Bước 11 xong: Kiểm thử xanh ở Lần 25.
- Ghi chú phát hành v1.2 dự kiến (chưa dùng, hỏi anh trước):
  "Vipassana Bell 1.2\n\n- Quản trị gọn 3 khối; mở bằng chạm 10 lần dòng Phiên bản, không cần mật khẩu.\n- Có thể dùng app làm màn hình chính: bấm Home ở đâu cũng về Hôm nay.\n- Trang Hướng dẫn sử dụng có ảnh minh họa, và Hướng dẫn quản trị theo hãng máy.\n- Tạo chương trình có 4 công tắc; chuông kết hợp tính cả bộ như một bài.\n- Lịch khóa thiền một danh sách; khóa đã qua tự xóa sau 6 tháng.\n- Tự sao lưu không giới hạn.\n\nCài đè lên bản cũ, dữ liệu giữ nguyên."

## Lần 27, 16/12/2026: đổi tên chương trình mặc định thành "Ngày không có khóa thiền"

AI mới tiếp quản (anh gửi câu lệnh tiếp quản 16/12 02:50). Đã kiểm tra: mã và CI khớp ghi chép Lần 26, Kiểm thử của `8c52a42` xanh. Anh chưa cài thử `v1.2-thu3`.

Anh yêu cầu (16/12 02:53): đổi tên chương trình mặc định "Ngày thường" thành "Ngày không có khóa thiền" (ở trung tâm, những ngày không có khóa không gọi là "ngày thường"); bản dựng tiếp theo là bản thử `v1.2-thu4`, anh soát xong các bản thử mới phát hành v1.2.

**Sửa:**
- `data/Seed.kt`: `DEFAULT_NAME` và `NO_COURSE_NAME` là "Ngày không có khóa thiền"; thêm `OLD_DEFAULT_NAME` = "Ngày thường". Tiếng Anh hiện "Between courses" (`Program.label`).
- `data/Db.kt`: CSDL lên phiên bản 6, `MIGRATION_5_6` chỉ đổi tên mọi chương trình tên đúng "Ngày thường" (kể cả bản sao hôm nay) thành tên mới (`AppDb.renameOldDefault`). Không đổi cột, không xóa dữ liệu, chuông giữ nguyên. Máy cài từ bản cũ hơn (CSDL 1 đến 4) đi qua đủ các bước nên cũng ra tên mới.
- `data/Backup.kt`: file sao lưu phiên bản 6. Nhập file cũ hơn (đến bản thử thu3) thì đổi tên như khi cài đè.
- Ô tên ở Tạo chương trình: gợi ý "Ví dụ: Ngày lễ" thay cho "Ví dụ: Ngày thường".
- Lời Hướng dẫn sử dụng (`ban-giao/huong-dan/huong-dan-su-dung-v1.2.md` và bản chép trong assets): 2 ví dụ ở mục 3 và mục 5 đổi "Ngày thường" thành "Ngày không có khóa thiền", còn lại giữ nguyên văn.
- Mockup `ban-giao/mockup-v1.2/` (index.html, gen12.py): đổi tên trong hình cho khớp app, không đổi bố cục.
- Test cũ dùng tên "Ngày thường" (`MigrationTest`, `CourseFlowTest`, `PreviewTest`, `ScreenshotTest`, `UiFlowTest` máy ảo) đổi sang tên mới.

**Test mới:** `DefaultNameTest` (cài mới ra tên mới, tiếng Anh "Between courses"; CSDL 5 cài đè thì đổi tên mà chuông và chương trình khác giữ nguyên; nhập file sao lưu cũ thì đổi tên).

**Không đổi:** bố cục màn hình, release, workflow. Hai file trích chữ `ban-giao/huong-dan/*.txt` là bản chụp lúc `b7f4990`, không sửa.

**Lưu ý:** tên mới dài hơn; ở Hôm nay tiêu đề một dòng, chữ cỡ lớn trên máy màn hẹp có thể bị cắt "…". Anh xem trên máy thật khi cài thu4.

## Lần 28, 16/12/2026: sửa DefaultNameTest (Lần 27 Kiểm thử lỗi)

Anh cho thread trong kênh Claude làm tiếp (16/12 8:54), duyệt đẩy lúc 9:21.

**Sửa:** `DefaultNameTest`: 3 hàm test dùng `runBlocking<Unit>` thay `runBlocking`. Hàm `importingOldBackupRenamesOldDefault` trước đó trả về giá trị của dòng cuối (`f.delete()`, kiểu Boolean), JUnit báo "should be void" và không chạy test nào trong lớp. Nội dung kiểm tra giữ nguyên.

**Không đổi:** mã app, test khác, mockup, release.

**Việc tiếp theo:** Kiểm thử xanh thì dựng bản thử `v1.2-thu4` (`ban_thu=true`).

## Lần 29, 16/12/2026: sửa Kiểm thử treo sau DefaultNameTest; thêm việc 15 vào kế hoạch 1.3

Anh duyệt đẩy lúc 10:23.

**Lỗi Lần 28:** job "Dựng, lint, unit test" treo khoảng 50 phút, đã hủy lượt chạy. Từ `EditTimeTest` trở đi 43 test giao diện (EditTimeTest 7, ExtEditorUiTest 1, GuideImagesTest 3, GuideTest 9, HelpTest 5, HomeModeTest 10, LockUiTest 8) đều lỗi "AppNotIdleException: Compose did not get idle". Nguyên nhân (suy đoán, chưa chạy được ở máy AI): `DefaultNameTest` chạy lần đầu, ghi vào state Compose (`Lang.set`, `TextSize.load` khi nhập sao lưu) mà không có rule Compose, để lại thay đổi snapshot treo nên các test sau không rảnh. Job máy ảo lần đó lỗi `UiFlowTest.addBellFromToday` (lỗi ngẫu nhiên, mã app không đổi so với `f336612` xanh).

**Sửa:** `DefaultNameTest` có `createComposeRule()` và hàm `@After` đặt lại tiếng Việt, gửi `Snapshot.sendApplyNotifications()`, chờ `waitForIdle()`. Nội dung kiểm tra giữ nguyên. Workflow Kiểm thử: job "Dựng, lint, unit test" có `timeout-minutes: 45`.

**Kế hoạch:** `KE-HOACH-v1.2.md` mục Bản 1.3 thêm việc 15 (tự cập nhật app, anh yêu cầu 16/12). Chỉ là phương án, chưa làm.

**Không đổi:** mã app, test khác, mockup, release.

**Việc tiếp theo:** Kiểm thử xanh thì dựng bản thử `v1.2-thu4` (`ban_thu=true`). Nếu vẫn treo thì xem lại cách `DefaultNameTest` đổi ngôn ngữ.

## Lần 30, 16/12/2026: hướng dẫn tiếng Anh, Lịch sử chuông theo ngôn ngữ, Tạm tắt gõ giờ, workflow đổi tên bản thử

AI mới tiếp quản (16/12 chiều). Đã kiểm tra: Kiểm thử Lần 29 xanh; bản thử thu4 đã dựng nhưng mang tên `v1.2` (xem "Đang ở đâu"). Anh gửi 4 file trao đổi với AI làm kế hoạch 1.3 (16/12): góp ý sau khi cài thu4, mockup "Sửa màn Thêm chuông", bản dịch hướng dẫn tiếng Anh, bàn giao kho âm thanh R2 (cho bản 1.3, chưa dùng ở 1.2).

**Góp ý của anh cho bản 1.2 (16/12), tình trạng:**
- Hướng dẫn tiếng Anh (việc 17 cũ của 1.3): anh duyệt bản dịch và cả 5 điểm chốt (tên chương trình có sẵn giữ tiếng Việt; đường dẫn cài đặt theo máy tiếng Anh; ảnh chụp giao diện tiếng Anh; tên nút lấy đúng chữ tiếng Anh trên app; thẻ hãng máy giữ như bản tiếng Việt). **Đã làm.**
- Lịch sử chuông đổi theo ngôn ngữ app, cả dòng cũ. **Đã làm.**
- Màn E: Tạm tắt chuông › Chọn giờ… gõ số thay mặt đồng hồ (anh chọn "Đổi sang gõ số"). **Đã làm.**
- Mockup "Sửa màn Thêm chuông" (6 ý, xem Việc tiếp theo mục 2): anh trả lời "Cần sửa mockup", chưa nói sửa gì. **Chưa làm.** Mockup gốc là file `Mockup_sửa_màn_Thêm_chuông_16_12_1.md` anh gửi (AI 1.3 vẽ); khi anh nói sửa gì thì vẽ lại vào `ban-giao/mockup-v1.2/` để duyệt.

**Làm thêm:**
- `ban-giao/huong-dan/huong-dan-su-dung-v1.2-en.md`, `huong-dan-quan-tri-v1.2-en.md`: lời tiếng Anh anh duyệt, nguyên văn; thẻ hãng máy viết lại thành `<details data-brand>` cùng hãng như bản tiếng Việt. Chép vào `assets/huong-dan-su-dung-en.md`, `huong-dan-quan-tri-en.md`. Đã đối chiếu: mọi tên nút in đậm có trong chữ tiếng Anh của app.
- `ui/GuideScreen.kt`: app đang tiếng Anh thì mở file `-en` (`Guide.localized`), đổi ngôn ngữ thì trang đang mở đổi theo. Dòng "Image: …" dùng ảnh trong `assets/guide/en/` (`Guide.IMAGES_EN`), cùng tên file với ảnh tiếng Việt. Số mục giữ như bản Việt nên link "Xem hướng dẫn đầy đủ" mở đúng mục ở cả hai thứ tiếng.
- `GuideShotsTest`: mỗi ảnh chụp 2 lần, tiếng Việt vào `guide/`, tiếng Anh vào `guide/en/` (mỗi thứ tiếng tối đa 8 ảnh, tổng dưới 700 KB). Workflow in `ls -lR` thư mục ảnh.
- Lịch sử chuông: `Lang.kt` thêm `both { … }` (tính chữ hai lần, tiếng Việt và tiếng Anh, lưu cả hai trong một chuỗi có mã ngăn cách) và `shown(…)` (lấy phần đúng ngôn ngữ đang dùng). Mọi chỗ ghi Lịch sử (`RingService`, `Scheduler`, `Receivers`, `Dnd`, `Courses.logEnd`, `TodayEdit.log`) dùng `both`; màn Lịch sử chuông, màn chuông đang kêu và thông báo dùng `shown`. Không đổi cấu trúc dữ liệu (không cần migration). Dòng ghi trước bản này vẫn giữ ngôn ngữ lúc ghi (tự xóa sau 30 ngày). Tên chuông do người dùng đặt không đổi.
- Tạm tắt chuông › Chọn giờ…: hộp "Tạm tắt đến" có ô giờ gõ số (dùng lại `TimeField`, thêm tham số `live`, `autoFocus`, `hint`, cỡ chữ), bàn phím mở sẵn, cả giờ bôi đen, nhắc "Gõ giờ rồi bấm Chọn".
- `.github/workflows/doi-ten-ban-thu.yml` (mới, chạy tay): đổi tên một bản thử (`tu`, `sang`), giữ bản phát hành và APK, gỡ nhãn cũ; từ chối nếu không phải bản thử. Dùng để đổi `v1.2` thành `v1.2-thu4`.

**Test mới:** `GuideEnTest` (bản tiếng Anh đúng nguyên văn, cùng số mục, thẻ hãng máy, ảnh, đổi ngôn ngữ thì trang đổi), `HistoryLangTest` (lưu hai thứ tiếng, dòng cũ đổi theo ngôn ngữ), `CourseEndTest.stopLogReadsInBothLanguages`, `EditTimeTest.pausePickTimeIsTypedWithNumberKeys`, `WorkflowTest.renamePrereleaseOnlyTouchesPrereleases`.

**Không đổi:** cấu trúc dữ liệu, versionCode (tự tăng khi dựng), mockup, release.

## Lần 31, 16/12/2026: sửa test Tạm tắt gõ giờ, chuyển lệnh đổi tên bản thử vào Dựng APK

**Sửa:**
- `EditTimeTest.pausePickTimeIsTypedWithNumberKeys` lỗi ở Lần 30 (bấm "Chọn giờ…" trong bảng trượt không mở được hộp trong Robolectric). Hộp "Tạm tắt đến" tách thành `PauseUntilDialog` (`ui/PauseSheet.kt`), test gọi thẳng hộp: bấm ô, cả giờ bôi đen, gõ 1405, bấm Chọn thì ra 14:05. Giao diện không đổi.
- Workflow riêng "Đổi tên bản thử" (Lần 30) không chạy tay được: GitHub chỉ cho chạy tay workflow đã có trên `main`, mà không được sửa `main`. Đã xóa file đó, chuyển việc đổi tên vào "Dựng APK" (đã có trên `main`, chạy tay trên nhánh `ban-1.2` thì dùng bản của nhánh): 2 ô mới `doi_ten_tu`, `doi_ten_sang`; có điền thì chỉ chạy job `doi-ten` (từ chối nếu không phải bản thử, giữ bản phát hành và APK, gỡ nhãn cũ), không dựng APK. `WorkflowTest` sửa theo.

**Không đổi:** mã app khác, dữ liệu, mockup, release.

## Lần 32, 16/12/2026: tìm lỗi test Tạm tắt gõ giờ

- Kiểm thử Lần 31: 335/336 qua, chỉ lỗi `EditTimeTest.pausePickTimeIsTypedWithNumberKeys`: hộp mở được, ô bôi đen cả giờ đúng, nhưng bấm Chọn trả về 10:00 (giờ mặc định) thay vì 14:05. Chưa rõ số gõ không vào ô hay ô không báo giờ mới lên hộp.
- Test thêm bước kiểm tra ô hiện "14:05" ngay sau khi gõ, để biết lỗi nằm ở đâu. Chưa đổi mã app.

## Lần 33, 16/12/2026: sửa hộp Tạm tắt đến lấy đúng giờ vừa gõ

- **Lỗi (do mã Lần 30, chưa lên bản nào):** tham số `live` thêm vào `TimeField` bị biến cục bộ cùng tên `live` (báo chữ gõ sai) che mất, nên hộp "Tạm tắt đến" không nhận giờ vừa gõ: bấm Chọn ra giờ mặc định. Test Lần 32 cho thấy ô hiện đúng 14:05 mà Chọn ra 10:00.
- **Sửa:** bỏ tham số `live`. `TimeField` nhận `text` (chữ trong ô do nơi gọi giữ); `PauseUntilDialog` giữ chữ đó, bấm Chọn thì đọc thẳng giờ đang hiện, gõ sai thì giữ giờ cũ. Ô giờ chuông không đổi.
- Test: `EditTimeTest.pausePickTimeIsTypedWithNumberKeys` giữ nguyên (gõ 1405, bấm Chọn phải ra 14:05).

## Lần 34, 16/12/2026: chỉ cập nhật bàn giao

- Kiểm thử Lần 33 xanh. Hộp Tạm tắt đến đã lấy đúng giờ vừa gõ.
- Đã chạy "Dựng APK" chế độ đổi tên: bản thử lỡ tên `v1.2` giờ là `v1.2-thu4`, giữ APK, nhãn `v1.2` đã gỡ.
- Ghi quy tắc đẩy mới của anh (lần đẩy phụ sửa lỗi nhỏ thì tự đẩy) vào "Đang ở đâu".

## Lần 35, 16/12/2026: sửa màn Thêm chuông (mockup them-chuong.html, anh duyệt 16/12)

Mockup: `ban-giao/mockup-v1.2/them-chuong.html`, tạo bằng `python3 gen-them-chuong.py <thư mục mockup của nhánh mockup-14-12-2026>`. Màn 0a, 0b là màn hiện tại; A, B, C, D, F, G, H, I là màn mới; E (Tạm tắt › Chọn giờ) đã làm ở Lần 30.
- Ý 1 (A, B): kiểu 1 bài có ô chọn "Phát lúc ▼ / Kết thúc lúc ▼" và ô giờ như Phần 1 của Kết hợp, thay 2 nút.
- Ý 2 (C, D): giờ các phần sau gõ số ngay tại ô (bàn phím số, bôi đen cả giờ), bỏ mặt đồng hồ. Chọn "Phát lúc…"/"Kết thúc lúc…" thì ô tự mở để gõ. Gõ sai báo đỏ, giữ giờ cũ.
- Ý 3: "Nhạc chuông đổi theo ngày" xếp trước "Kết hợp nhạc chuông".
- Ý 4 (F, G): ô giờ nhỏ của kiểu 1 bài, Phần 1 và danh sách đổi theo ngày chính là giờ chuông: gõ ở đó thì giờ to đổi, sửa giờ to thì ô nhỏ đổi.
- Ý 5 (H): ô Tên hiển thị (nhạc chuông, file) chạm lần đầu bôi đen cả tên, gõ là thay.
- Ý 6 (I): tên loa dài ở dòng "Đang nối" (Loa và tai nghe) và dòng "Loa và tai nghe" (Cài đặt) tự chạy chữ, không cắt "…".
- Mã: `EditBellScreen.kt` (`TimeField` thêm kiểu ô nhỏ có khung `boxed`, `WhenRow`, `BellTimeBox`), `Kit.kt` (`MarqueeText`, `SelectAllField`, `SettingRow(marquee=)`), `OtherScreens.kt`, `SettingsScreens.kt`. Không đổi dữ liệu.
- Câu báo gõ sai ở ô giờ nhỏ đúng mockup D: "Gõ giờ dạng 1930 hoặc 930 (09:30)…" (ô giờ to giữ câu cũ "0530 hoặc 530").
- Test: `ThemChuongTest` (9 test cho 6 ý). Kiểm thử Lần 34 (chỉ tài liệu) chưa chạy xong lúc đẩy Lần 35.

## Lần 36, 16/12/2026: sửa lỗi biên dịch của Lần 35

- Kiểm thử Lần 35 (`ae5494e`) không dựng được: `Kit.kt` gọi `MarqueeText(size = 12)` (số nguyên) trong khi hàm nhận số thập phân. Sửa thành `12.0`. Không đổi gì khác.

## Lần 37, 16/12/2026: sửa test ThemChuongTest

- Kiểm thử Lần 36 (`5664437`): máy ảo xanh; unit test 345, lỗi 2: `ThemChuongTest.choosingTimedOpensTheField` (test mới: Phần 2 nằm dưới màn hình thử nên chạm "Nối tiếp" không trúng, menu không mở) và `ScreenshotTest.edit[chu-lon]` (lỗi luồng "CalledFromWrongThreadException" từ luồng đọc CSDL, chưa gặp trước đây; chờ lần chạy này xem có lặp lại không).
- Sửa test: đặt Cài đặt mở rộng trong khung cuộn được và cuộn tới "Nối tiếp" trước khi chạm. Không đổi mã app.

## Lần 38, 16/12/2026: chỉ cập nhật bàn giao

- Kiểm thử Lần 37 xanh (sau 1 lần chạy lại lỗi ngẫu nhiên). `ScreenshotTest.edit[chu-lon]` lỗi ở Lần 36 không lặp lại.
- Đã dựng bản thử `v1.2-thu5` có APK, chờ anh cài soát.

## Lần 39, 16/12/2026: phát thử chuông kết hợp giống phát thật (anh báo khi soát thu5)

- **Lỗi:** nút "Phát thử chuông này" của chuông có Cài đặt mở rộng phát các bài nối liền nhau, màn chuông hiện tên từng bài và đếm theo từng bài. Chuông thật thì các phần chờ đúng lịch (khoảng lặng), dòng nhỏ là tên chuông, thanh và đồng hồ đếm ngược tính cả bộ như một file (mockup M8).
- **Sửa:** `RingService.preview(..., whole)` mang theo lịch cả bộ (`EXTRA_REL`, `EXTRA_DUR`); phát thử bắt đầu từ lúc bấm, các phần sau chờ đúng khoảng cách như thật, tua được (chương trình Thiền chung) như thật. Giờ to trên màn chuông là lúc bài đầu bắt đầu, như chuông thật. Chuông một bài và nút nghe thử trong danh sách Nhạc chuông không đổi. Phát thử vẫn không ghi Lịch sử, không đổi lịch hẹn.
- Test: `PreviewLikeRealTest`.

## Lần 40, 16/12/2026: kéo thanh tua liền mạch (anh báo khi soát thu5)

- **Lỗi:** chuông kết hợp dài 6 phút, đang 1:42 kéo tới 3:27 thì thanh và số nhảy về 1:42 một cái rồi mới tới 3:27, tiếng khựng.
- **Nguyên nhân 1 (màn chuông):** buông tay thì màn bỏ ngay chỗ vừa kéo, hiện lại vị trí đọc lần trước (1:42) cho tới lần đọc sau (4 lần một giây). **Sửa:** giữ chỗ vừa kéo tới khi nhạc thật sự tới đó (tối đa 3 giây).
- **Nguyên nhân 2 (phát nhạc):** mỗi lần tua chuông kết hợp, app dừng rồi mở lại file nhạc, ra loa Bluetooth còn phát thêm đoạn im đánh thức loa. **Sửa:** tua trong bài đang phát chỉ dời chỗ phát; tua sang bài khác khi loa đang kêu thì không phát đoạn im đánh thức loa.
- Test: `RingUiTest.seekHoldsTheDraggedPlaceUntilPlaybackGetsThere`, thêm bước tua trong `PreviewLikeRealTest`.

## Lần 41, 16/12/2026: sửa test thanh tua của Lần 40

- Kiểm thử Lần 40 (`de4370b`): unit test 348, lỗi 2: `RingUiTest.seekHoldsTheDraggedPlaceUntilPlaybackGetsThere` (test mới: phần giữ 3:27 đã qua; bước sau không cho đồng hồ thử chạy nên màn không đọc lại vị trí, sửa test) và `ScreenshotTest.history[rat-lon]` (IndexOutOfBounds trong danh sách, cùng kiểu lỗi ngẫu nhiên `SoSanhTest.history`). Máy ảo lỗi `UiFlowTest.previewShowsRealRingScreenWithoutTrace` ("Compose Runtime internal error", lỗi ngẫu nhiên đã gặp của test này). Không đổi mã app.

## Lần 42, 16/12/2026: chỉ cập nhật bàn giao

- Kiểm thử Lần 41 xanh. Đã dựng bản thử `v1.2-thu6` có APK (lần đầu lỗi Maven 429, chạy lại job thì qua).
- Ghi chú cho AI sau: theo dõi workflow bằng lệnh chạy nền (`gh run watch` chạy nền) để được báo ngay khi xong hoặc hỏng; đừng ngủ chờ cố định 10 phút (anh phàn nàn báo chậm 16/12).

## Lần 43, 16/12/2026: sửa giao diện theo file yêu cầu của anh (mục A đến F, trừ F2, F3)

Mockup: `ban-giao/mockup-v1.2/sua-16-12.html` (`python3 gen-sua-16-12.py <thư mục mockup của nhánh mockup-14-12-2026>`), anh duyệt 16/12.
- A1 (`SettingsScreens.kt`, `TextSizeDialog`): chọn cỡ chữ chỉ đổi dòng Xem trước; Áp dụng mới đổi cả app, Hủy hay thoát thì giữ cỡ cũ. Bỏ dòng chữ mờ.
- A2, A3 (`SettingsScreens.kt` SpeakerScreen, `Output.connected`, `rememberConnected` trong `TodayScreen.kt`): đoạn giới thiệu Tắt loa ngoài chuyển vào dấu ?. Dòng trạng thái: chữ "Bluetooth" (cắm dây thì "Tai nghe dây") bên trái, tên thiết bị bên phải cùng một dòng, dài thì chạy chữ; không có thì "Chưa kết nối"; dây không tên thì "Đã cắm". Dòng này hiện thiết bị đang nối dù Tắt loa ngoài bật hay tắt.
- A4 (`SettingsScreens.kt` RestoreScreen): mỗi bản tự sao lưu có nút Xóa (hỏi lại, cần mật khẩu như Khôi phục: việc Nhập file sao lưu). Đoạn chữ mờ đầu màn chuyển vào dấu ? trên thanh tiêu đề (`PageScaffold` thêm `help`).
- B1 (`ScheduleScreens.kt` StartCourseScreen): dòng "Hôm nay là Ngày 0 (ngày bắt đầu khóa): …"; chọn ngày khác thu gọn thành dòng chữ nhỏ "Chọn ngày khác của khóa ▾" có dấu ?, bấm mới xổ ra các ngày.
- C1 (`ProgramScreens.kt`): bỏ dòng chữ mờ ở danh sách Chương trình chuông.
- C2 (`ProgramScreens.kt`): chương trình một ngày không còn câu "Chương trình này chưa chạy…" và nút tròn +; luôn có hai nút "+ Thêm chuông", "Thêm ngày" xếp dọc ở cuối.
- D1 (`ScheduleScreens.kt`): dấu ? ở Lịch khóa thiền.
- E1–E5 (`AdminScreen.kt`): bỏ "Không hỏi mật khẩu"; ô mật khẩu nền trắng; Bật Mật khẩu tắt thì Nhớ mật khẩu 10 phút và Danh sách thao tác cần mật khẩu xám, không bấm được; tiêu đề "Màn hình chính"; khối công tắc không còn tiêu đề "Công tắc". Mọi cài đặt khác giữ nguyên.
- F1 (`GuideScreen.kt`): hai trang hướng dẫn thành một trang cuộn; bấm chủ đề thì xổ ra tại chỗ và cuộn tới, bấm lại thì thu gọn; link trong hộp ? mở sẵn đúng chủ đề; tìm thì tự xổ ra các chủ đề có chữ đó.
- Test: `SuaGiaoDienTest` (9 test). Sửa theo yêu cầu mới: `LockUiTest` (không còn chữ "Công tắc"), chú thích trong `HelpTest`, `HomeModeTest`.

Lần 43 còn có 2 file bản nháp hướng dẫn (`ban-giao/huong-dan/huong-dan-su-dung-v1.2b.md`, `huong-dan-quan-tri-v1.2b.md`), chưa đưa vào app, chờ anh duyệt.

## Lần 44, 16/12/2026: sửa test PreviewTest (lỗi ở Kiểm thử Lần 42)

**Sửa:** `PreviewTest.previewOpensRingScreenAndLeavesNoTrace` đọc hẹn giờ bằng `peekNextScheduledAlarm()` thay vì `nextScheduledAlarm`. Hàm cũ của Robolectric lấy hẹn giờ ra khỏi danh sách: lần đọc trước khi phát thử lấy mất chuông kế tiếp, lần đọc sau ra hẹn 20:00 nên báo khác. Test chỉ qua khi app kịp hẹn lại chuông, vì vậy trước đây tưởng là lỗi ngẫu nhiên "phụ thuộc giờ chạy". Test vẫn kiểm tra đủ: phát thử không đổi hẹn chuông, không ghi lịch sử, không đổi tạm tắt.
**Không đổi:** mã app.

## Lần 45, 16/12/2026: sửa lỗi biên dịch test SuaGiaoDienTest của Lần 43

**Sửa:** thêm `import androidx.compose.ui.unit.height` (đo chiều cao dòng Xem trước) và truyền đủ `isCourse`, `dayCount` khi tạo `Program` trong test.
**Không đổi:** mã app.

## Lần 46, 16/12/2026: sửa 5 test lỗi ở lần chạy đủ của Lần 45 (gom một lần đẩy, anh dặn)

Lần chạy `0b8a88c`: máy ảo xanh; unit test 357 test, lỗi 5:
- `GuideTest.tocOpensSectionAndSearchFilters`, `SuaGiaoDienTest.guideTopicsFoldInPlace`: trang hướng dẫn giờ là một danh sách cuộn (F1), chủ đề ở xa chưa được vẽ nên `performScrollTo` không tìm thấy "Ghim màn hình". Sửa test: cuộn danh sách tới chủ đề (`performScrollToNode`), cuộn về đầu trước khi gõ ô tìm.
- `SuaGiaoDienTest.textSizeAppliesOnlyAfterApply`: hộp Cỡ chữ cao hơn màn hình Robolectric nên dòng Xem trước bị cắt, đo khung không thấy to lên. Sửa app (`SettingsScreens.kt`, `TextSizeDialog`): nội dung hộp cuộn được, máy nhỏ hay chữ to vẫn thấy dòng Xem trước. Sửa test: đo cỡ chữ của dòng Xem trước thay vì đo khung, cuộn tới ô trước khi bấm.
- `SuaGiaoDienTest.oneDayProgramAlwaysHasBothButtons`: test đổi sang chương trình 1 rồi chờ chữ "Thêm ngày", mà chữ đó còn của màn cũ nên chờ xong ngay, rồi màn đổi làm mất nút. Sửa test: tự tạo chương trình 10 chuông, chờ đúng chuông của nó hiện, cuộn danh sách xuống cuối rồi kiểm tra hai nút; xóa dữ liệu test khi xong.
- `HistoryLangTest.oldRowsFollowTheAppLanguage`: hết 5 giây chờ màn Lịch sử (gặp 2 lần 16/12). Chờ 15 giây như các test khác.

## Lần 47, 16/12/2026: lời hướng dẫn mới (F2 gộp mục, F3 viết gọn), anh duyệt VI và EN

- Lời: `ban-giao/huong-dan/huong-dan-su-dung-v1.2.md`, `-en.md`, `huong-dan-quan-tri-v1.2.md`, `-en.md` thay bằng bản anh duyệt 16/12 (bản nháp v1.2b đã gộp vào, xóa file nháp); chép y nguyên vào `app/src/main/assets/`. Hướng dẫn sử dụng 9 mục (gộp Chương trình nhiều ngày vào mục 3 Chương trình chuông); Hướng dẫn quản trị 5 mục (1 Màn hình chính gồm Cài, Thôi dùng, Màn hình chính hay Ghim; 2 Vào Quản trị và mật khẩu; 3 Các công tắc ở menu; 4 Kênh phát và loa Bluetooth; 5 Các bản tự sao lưu). Thẻ hãng máy giữ nguyên, chỉ sửa câu chỉ sang Ghim màn hình. Dòng ảnh giữ nguyên. Bản tiếng Anh gọi chương trình mặc định là "Between courses" (đúng tên app hiện khi để tiếng Anh).
- Số mục của nút ? (`guide = N`): `AdminScreen.kt` Mật khẩu và Việc cần mật khẩu 4, 5→2, công tắc menu 7→3, kênh phát và lặng Bluetooth 8→4; `ProgramScreens.kt` Đánh số ngày tự động 4→3; `ScheduleScreens.kt` Lịch khóa thiền và Chọn ngày khác của khóa 5→4; `SettingsScreens.kt` Ghim màn hình 9→8, Tự sao lưu mỗi ngày 8→7.
- Test: `GuideTest` (9 mục, tìm "bo ghim" ra mục 8, link Ghim mục 8; test mới `everyHelpLinkPointsToTheRightSection` đọc mã, mọi `guide = N` phải trỏ đúng tên mục), `HomeModeTest` (5 mục quản trị), `GuideEnTest` (tên mục 1 quản trị "Home screen").

## Lần 48, 16/12/2026: góp ý của anh khi soát thu7 (anh ủy quyền làm đến bản thu8)

- **Ô giờ to là lúc nhạc bắt đầu kêu (cách A anh chọn):** `EditBellScreen.kt`. 1 bài "Kết thúc lúc" 14:00 dài 40 phút thì ô to 13:20, ô nhỏ vẫn 14:00. Chuông kết hợp phần đầu "Phát lúc" thì ô to là giờ chuông như cũ.
- **Gõ ô to thì dời cả bộ chuông:** giờ chuông và giờ riêng của các phần sau dời cùng một khoảng, khoảng lặng giữ nguyên (`Timeline.shift` trong `Ext.kt`). Dời qua 0 giờ đêm thì báo đỏ dưới ô to "Dời tới HH:MM thì chuông qua 0 giờ đêm. Chọn giờ khác." và giữ giờ cũ (`TimeField` thêm tham số `reject`). Dòng ghi chú "Gõ giờ này để dời cả bộ chuông" luôn hiện dưới ô to khi mở Cài đặt mở rộng (mockup `ban-giao/mockup-v1.2/gio-bat-dau-thu8.html`).
- **Giờ tự điền ở chuông kết hợp:** chọn "Phát lúc…"/"Kết thúc lúc…" ở Phần 2 trở đi thì điền giờ sớm nhất không chồng phần trước (`Timeline.earliestSec`, làm tròn lên phút, phần đổi theo ngày lấy bài dài nhất). Câu báo chồng giờ có thêm "Sớm nhất: H:MM."
- **Ô Tên hiển thị** (hộp Thêm/Sửa nhạc chuông, `SelectAllField` trong `Kit.kt`): dùng ô gõ chữ có sẵn của Android (EditText), một dòng, cuộn ngang, chạm lần đầu chọn hết chữ; kéo con trỏ ra mép thì ô tự cuộn tới chữ cuối. Kéo con trỏ chỉ thử được trên máy thật.
- **Lời hướng dẫn mục 5** (VI và EN, `ban-giao/huong-dan/huong-dan-su-dung-v1.2*.md`, chép y nguyên vào assets): câu "Giờ phát" viết lại (giờ to là lúc nhạc bắt đầu kêu, gõ giờ to để dời cả bộ); bước 3 Kết hợp thêm câu giờ tự điền và báo đỏ khi gõ sớm hơn.
- **Test mới:** `GioBatDauTest` (giờ sớm nhất, dời cả bộ giữ khoảng lặng, qua 0 giờ đêm không dời, ô to 13:20 rồi gõ 13:00 thì ô nhỏ 13:40, chuông kết hợp dời cả Phần 2, báo đỏ qua 0 giờ, dòng ghi chú chỉ hiện khi mở Cài đặt mở rộng, câu "Sớm nhất", chọn Phát lúc…/Kết thúc lúc… tự điền 19:21/19:22). `TenHienThiTest` (chạm lần đầu chọn hết chữ, gõ là thay; ô một dòng, cuộn ngang). Test `nameFieldSelectsAllOnFirstTap` chuyển từ `ThemChuongTest` sang `TenHienThiTest`, vẫn kiểm đúng việc cũ (không xóa).
- **Không đổi:** cấu trúc dữ liệu (không cần migration), danh sách chuông và màn Hôm nay vẫn hiện giờ chuông.

## Lần 49, 16/12/2026: sửa test GioBatDauTest (Kiểm thử Lần 48)

Kiểm thử Lần 48 (`5c7642a`, run 49856910981): máy ảo xanh. Unit test lần 1 lỗi mạng (Maven 429 khi tải thư viện, mã app đã biên dịch qua), chạy lại job lỗi: 367 test, lỗi 2 (`GioBatDauTest.noteShowsWithAdvancedSettings`, `typingBigTimeMovesTheWholeBell`): cơ sở dữ liệu dùng chung giữa các test trong lớp nên test sau thêm lại bài nhạc thử bị trùng mã. Sửa test: bài nào có rồi thì không thêm lại. Các test khác của tính năng mới đã xanh.
**Không đổi:** mã app.

## Lần 50, 16/12/2026: phát hành v1.2 chính thức

- Kiểm thử Lần 49 (`3adc778`, run 49860122261) xanh cả 2 job ngay lần đầu. Bản thử `v1.2-thu8` (run 49861794487) dựng xong ngay lần đầu.
- Anh bảo phát hành bản này là 1.2 chính thức: chạy "Dựng APK" với `phien_ban=1.2`, `ban_thu=false` từ `3adc778` (run 49863833299, xanh). Release `v1.2` là Latest, có `VipassanaBell-1.2.apk`. Không xóa release nào, không đụng nhánh và tag cấm.
- Lần đẩy này chỉ có bàn giao (ghi kết quả thu8 và phát hành).
