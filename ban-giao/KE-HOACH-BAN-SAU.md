# Danh sách việc cho bản sau 1.6b

Lập 25/12/2026, sau khi phát hành 1.6b (mã `278d696`, versionCode 148). **Trạng thái: ĐANG GOM VIỆC, CHƯA ĐƯỢC SỬA MÃ.** Chủ dự án: tổng hợp hết lại rồi mới code ở phiên bản mới. Đủ danh sách và chủ dự án duyệt thì mới làm.

## A. Lỗi

| Mã | Lỗi | Nguyên nhân | Cách sửa | Kiểm chứng |
|---|---|---|---|---|
| A1 | **Gộp, tách ngày bấm xong không đổi gì, cũng không báo gì** (chủ dự án báo; nặng nhất) | `ui/DayGroupSheets.kt`: 6 nút ở `SplitDaySheet`, `JoinDaysSheet`, `ChooseSideSheet`, `MergeSplitSheet` gọi `onDismiss()` rồi mới `scope.launch`, mà `scope` là `rememberCoroutineScope()` của chính bảng đó. Bảng đóng thì việc bị hủy, giao dịch Room quay lại như cũ. Có hỏi PIN thì chắc chắn không chạy | Chạy bằng scope của màn cha (truyền vào), không dùng scope của bảng | Test bấm thật: 3 thao tác đều không đổi gì. Sửa thử thì tách, gộp giống, gộp khác, tách rồi gộp lại đều đúng |
| A2 | Đổi tên chương trình ở ⋮ có thể không lưu | `ProgramMenu` (`ProgramScreens.kt:469`): cùng kiểu với A1 | Như A1 | Mới thấy khi đọc mã |
| A3 | Đặt tên cho app ở máy chủ rồi bấm quay lại: tên có thể không lưu, hoặc danh sách còn tên cũ | `AppPage` (`ChuScreens.kt:201`): cùng kiểu với A1 | Lưu xong mới tải lại danh sách | Mới thấy khi đọc mã |
| A4 | Ngày cuối Khóa 10 ngày, dời chuông 6:30 từ Bell Remote từ 90 phút trở lên thì báo đã dời nhưng không kêu | `DayShift.preview` không xét `backFrom` | Báo không dời được | Test tạm |
| A5 | Chương trình ngày thường nhiều ngày: xóa khóa đã qua thì hôm nay nhảy sang ngày khác | `Plan.runRestarts` tính từ các khóa còn trong máy | Lưu mốc trước khi xóa | Test tạm |
| A6 | Giữ lâu một mẫu khóa trong danh sách: bảng tùy chọn không có **Thêm, bớt ngày** và **Gộp, tách ngày** như Hướng dẫn ghi | `ProgramScreens.kt:299` mở `ProgramMenu` mà không truyền `onDayCount`, `onMergeSplit` nên hai mục bị ẩn; chỉ có khi vào trong mẫu rồi bấm ⋮ | Truyền đủ hai việc này từ danh sách, đúng như Hướng dẫn | Đọc mã |
| A7 | Đổi thiền chung chiều Ngày 1 (14:30, 14:00) khi có chuông khác nằm đúng phút sẽ dời tới: chuông không dời mà vẫn báo đã đổi. Bị cả ở Hôm nay lẫn lệnh từ Bell Remote | `CourseOpt.setEarly` gặp trùng phút thì trả `false`; `CourseOpt.change` bỏ qua kết quả, lại đã ghi lựa chọn vào lịch khóa | Trùng thì không ghi gì và báo rõ trùng với chuông nào | Đọc mã |
| A8 | Mở sửa chuông từ Hôm nay trước 0:00, qua 0:00 mới bấm Lưu và chọn áp dụng cho ngày mới: nếu ngày mới không có lịch nào chạy thì không lưu, cũng không báo | `EditBellScreen.kt:427`: `TodayRetarget.of` trả `null` thì thoát lặng lẽ | Báo ngày mới không có lịch để lưu vào, giữ nguyên bảng đang sửa | Đọc mã. Rất hiếm gặp |

Phải thêm test bấm thật cho cả 6 nút của A1, gồm trường hợp có mã PIN: bản 1.6b chỉ test phần dữ liệu nên không lộ lỗi. Bell Remote dùng chung màn này nên cũng bị.

## B. Yêu cầu mới của chủ dự án

| Mã | Yêu cầu | Hiện trạng | Việc cần làm |
|---|---|---|---|
| B1 | Bell Remote: máy đã bật được khóa thiền thì xin quyền không bị cho ngủ, như Vipassana Bell | Chỉ hỏi khi chọn cách phát Tự động (`awake()` trong `khoa/KhoaUi.kt`); quyền đã có trong manifest | Hỏi ngay lần đầu vào sau khi được bật; từ chối thì còn dòng nhắc để bật sau |
| B2 | Máy chủ: mục cho app khác được bật hướng dẫn nằm ngay ở Cài đặt. Chạm 10 lần dòng Phiên bản chỉ để nhập mã và kích hoạt máy chủ | Mục này nằm sau dòng Phiên bản, lần nào cũng nhập mã (`MasterScreen`) | Dòng "App được dùng khóa ngắn ngày" ở đầu Cài đặt, dưới Khóa ngắn ngày. Máy thường không thấy dòng này. **Mẫu 53.3 đã vẽ, chờ duyệt** |
| B3 | Chỗ chưa gửi phải biết là những gì, xem lại rồi mới quyết gửi hay không | Bell Remote, màn Sửa app chuông: thanh dưới chỉ ghi "N chỗ chưa gửi" và nút Gửi sang máy (`RemoteActivity.kt`, `EditDeviceScreen`). Không xem được chi tiết, không có cách bỏ thay đổi. Số N đếm theo dòng dữ liệu (`RemoteCore.countChanges`): sửa một chuông của kiểu ngày gồm 7 ngày thì ghi 7 chỗ. Máy chủ, màn Soạn khóa, cũng chỉ có nút Gửi, không cho biết đã đổi gì | Chạm thanh đó mở bảng liệt kê: chuông nào, ngày nào, cũ thành mới, thêm, xóa, cài đặt nào đổi; sửa cùng lúc nhiều ngày thì gom một dòng và đếm là một. **Đếm theo việc người dùng làm, không theo số chuông đổi theo** (chủ dự án): đổi thiền chung chiều Ngày 1 từ 14:30 sang 14:00 là 1 chỗ, dù 3 chuông và lịch khóa cùng đổi; các chuông đổi kèm ghi chữ nhỏ dưới dòng đó. Tương tự: bật tắt Doha, gộp tách ngày, xếp khóa. Tính bằng cách so bản hiện tại với bản gốc (nhận ra các lựa chọn của `CourseOpt` trước, phần còn lại gom theo chuông), nên đổi rồi đổi lại như cũ thì về 0. Cuối bảng có Gửi sang máy và Bỏ thay đổi (hỏi lại trước khi bỏ). So với gói gốc đã lưu sẵn (`goc-<máy>.json`), không cần đổi Worker. Làm giống vậy cho Soạn khóa. Vẽ mẫu cho duyệt trước |
| B4 | Bỏ thanh 24 giờ và các vạch chuông ở mẫu khóa vì nhìn rối mắt | `DayStrip` ở danh sách Mẫu khóa và ở từng kiểu ngày (`ProgramScreens.kt:295` và `:773`) | **Chủ dự án đã chọn kiểu 1 của Mẫu 45 (45.1, 45.2): chỉ còn chữ.** Bỏ hẳn `DayStrip` |
| B5 | Dòng "Ngày cuối" có lá cờ không hiện ở ngoài, chỉ chọn trong nút ba chấm | `ProgramScreens.kt:700` hiện ở đầu màn của mọi mẫu khóa nhiều ngày | Bỏ dòng đó và lá cờ; thêm mục "Ngày cuối của khóa" vào `ProgramMenu`, dưới Thêm, bớt ngày, mở `LastDaySheet` như cũ. Sửa Hướng dẫn cho khớp. **Mẫu 46 đã vẽ, chờ duyệt** |
| B6 | Màn Lịch khóa thiền không luôn hiện bảng lịch tháng, bấm mới xổ ra | `MonthCalendar` ở `ScheduleScreens.kt:115` luôn hiện, nằm trên danh sách khóa sắp tới | Mặc định thu gọn thành dòng "Lịch tháng · Hiện", **nằm dưới khóa đang chạy, trên danh sách lịch đã xếp** (chủ dự án). Mỗi lần mở màn đều thu gọn. Dòng "Chạm một ngày trống…" chỉ hiện khi đã xổ. Bảng lịch lúc xếp khóa (`:409`) giữ nguyên. Sửa Hướng dẫn cho khớp. **Mẫu 49 đã vẽ (thay Mẫu 48), chờ duyệt** |
| B7 | Màn Lịch khóa thiền: thẻ khóa đang chạy nhỏ lại một chút và đứng yên khi vuốt danh sách | Thẻ này là một dòng trong `LazyColumn` nên trôi theo danh sách | Đưa thẻ ra ngoài phần cuộn, bớt khoảng trống, ngày gọn một hàng ("20/12 → 31/12/2026"), nút giữ cao tối thiểu 44. Màn quá thấp hoặc chữ hệ thống quá to (thẻ chiếm quá nửa phần cuộn) thì cho thẻ trôi theo như cũ để còn chỗ xem danh sách. Dòng "Sau đó…" vẫn cuộn. Vẽ chung ở Mẫu 49 |
| B8 | Mẫu có sẵn: tải về vẫn thêm luôn vào danh sách, nhưng nút phải cho biết đã tải (**chủ dự án đã đồng ý cách làm**) | Nút luôn ghi "Tải về", chỉ có chữ nhỏ "đã có"; bấm lại là ra thêm bản (2). Nhận "đã có" theo tên (`ProgramScreens.kt:317`) nên đổi tên là không nhận ra | Đã có thì nút thành "✓ Đã tải" màu nhạt; bấm vào hỏi "Tải thêm một bản nữa?". Xóa mẫu thì nút về "Tải về". Nhận theo `Presets.presetId(p)`, mẫu cũ chưa có mã thì mới so tên. Không tính bản chạy riêng của khóa (`runOf`). **Mẫu 50 đã vẽ, chờ duyệt** |
| B9 | Thêm mẫu khóa mà máy chưa có đủ nhạc thì báo để tải về | `Presets.install` chỉ tạo dòng nhạc, không báo gì. Lúc xếp lịch cũng không báo. Chỉ màn Hôm nay báo (`TodayScreen.kt:408`, `:452`) và chỉ tính mẫu đang là mặc định, đang chạy hoặc đã xếp lịch (`Library.missingUsed`) | Thêm xong mà thiếu nhạc thì mở bảng "Tải nhạc cho mẫu này?" ghi số bài, dung lượng, đang Wi-Fi hay dữ liệu di động (di động thì nhắc tốn phí). Để sau thì dưới mẫu có dòng "Thiếu n bài nhạc · Tải ngay", đủ rồi thì mất. Đủ nhạc thì không hỏi. Xếp lịch hoặc chọn mặc định mà còn thiếu cũng hỏi bằng bảng này. Cần hàm đếm thiếu theo một mẫu và cho `MissingSoundsWorker` tải theo mẫu được chọn (nay chỉ tải `missingUsed`). Bảng có Hoàn tác việc thêm mẫu như cũ sau khi đóng. Mẫu hiện cần nhạc: Khóa 10 ngày 11 bài (471 MB), Nhạc thiền chung 17 bài (619 MB). **Mẫu 51 đã vẽ, chờ duyệt** |
| B10 | Bắt đầu khóa thiền ngay hôm nay mà thiếu nhạc thì báo | `StartCourseScreen` (`ScheduleScreens.kt:611`) không báo gì, vào khóa rồi màn Hôm nay mới báo | Chọn khóa xong mà thiếu thì hiện khung "Thiếu n bài nhạc · Tải ngay", ghi dung lượng và giờ cần bài đầu tiên. Bảng hỏi lại có hai nút "Tải nhạc và bắt đầu" và "Bắt đầu, tải sau"; không chặn bắt đầu. Đang dùng dữ liệu di động thì nhắc tốn phí. Màn Xếp khóa dùng cùng khung này. **Mẫu 52.1, 52.2 đã vẽ, chờ duyệt** |
| B11 | Sửa chuông: cho biết còn bài chưa tải | `GroupedRingtoneItems` (`EditBellScreen.kt:714`) ẩn bài chưa tải, không giải thích | Cuối danh sách có dòng "Còn n bài chưa tải · Tải thêm", bấm sang Nhạc chuông, quay lại không mất phần đang sửa. Bell Remote giữ như cũ. **Mẫu 52.3 đã vẽ, chờ duyệt** |
| B12 | Lịch sử chuông ghi đúng lý do khi bài chưa tải | `RingService.kt:731` ghi "File nhạc lỗi hoặc đã bị xóa" cho cả bài chưa tải | Bài kho chưa có file thì ghi "Bài nhạc chưa tải về máy, đã phát 1 tiếng chuông thay thế" |
| B13 | Bell Remote: chỗ đổi mã PIN máy chuông thì xem được luôn mã đang dùng | `BellPinScreen` (`RemoteScreens.kt:318`) chỉ đổi, gõ một lần và bị che. Máy chuông đã cất được PIN để xem lại (`Pin.current`) | Thẻ "Mã PIN đang dùng" ở đầu màn, ẩn, bấm con mắt mới hỏi máy chuông, rời màn là ẩn. Ô mã mới hiện rõ số khi gõ. Lệnh mới `pin_get`; mã trả về được mã hóa cho đúng điện thoại đang hỏi, không ghi mã trần lên máy chủ, không đưa vào `status`. PIN đặt từ bản trước 1.6b chưa xem được thì ghi "Nhập đúng một lần ở máy chuông là xem được, hoặc đặt mã mới". Máy không trả lời thì báo không liên lạc được. Thay cho C13. **Mẫu 53.1 đã vẽ, chờ duyệt** |
| B14 | App chuông được bật hướng dẫn thiền: máy chủ chưa đặt mật khẩu thì để người dùng tự đặt | `PasswordView` (`khoa/KhoaUi.kt`) báo "Chưa có mật khẩu vào. Hỏi người đã cho bạn mã kích hoạt" và không vào được | Vừa kích hoạt xong, hoặc lần vào sau mà chưa có mật khẩu, thì hiện màn Đặt mật khẩu vào (hai ô, từ 4 ký tự). Máy chủ đã đặt thì không hỏi, dùng mật khẩu đó. Lưu bản băm trên máy rồi gửi lên; chưa gửi được thì giữ bản trên máy (`store()` nay xóa mật khẩu khi máy chủ trả về rỗng, phải sửa). Worker: đường mới cho app tự đặt, chỉ nhận khi `k_vao` chưa có hoặc do chính app đặt. Máy chủ đặt mật khẩu mới thì thay mật khẩu tự đặt, dùng khi họ quên. Màn của máy chủ ghi "Họ đã tự đặt mật khẩu". **Mẫu 53.2 đã vẽ, chờ duyệt** |
| B15 | Máy chủ phải có chỗ thu hồi quyền và xóa máy đã được cấp vào hướng dẫn thiền | Thu hồi đã có nhưng khó thấy: phải tắt công tắc của khóa trong trang của app (`ChuScreens.kt`, `AppPage`). Xóa máy: Worker đã có `DELETE /v1/khoa/chu/app/<mã>`, app chưa có nút | Cuối trang của app có hai nút đỏ: Thu hồi quyền và Xóa máy này, đều hỏi lại. Xóa thì thu hồi trước để máy đó được báo ngay, rồi mới xóa; xóa luôn mã và mật khẩu lưu ở `Chu.sp`. Máy tắt mạng thì mất quyền khi có mạng lại. App còn cài thì lần sau mở app sẽ hiện lại ở Các máy khác, không có quyền; bảng hỏi phải nói rõ. **Mẫu 53.3, 53.4 đã vẽ, chờ duyệt** |

## C. Đề xuất, chờ duyệt

- C1. Bài phát thêm (Doha) chưa tải về thì im, không đánh 1 tiếng chuông thay lúc 6:34.
- C2. Chuông bị máy cho chạy trễ quá 10 phút thì không kêu, ghi là chuông lỡ.
- C3. Dòng "Kêu ra" ở Hôm nay: tên loa dài thì xuống dòng, không cắt bằng "…".
- C4. Dọn mã không dùng (danh sách ở Lần 82 của `BAN-GIAO-v1.4.md`).

Rà thêm cả hai app ngày 25/12/2026, chỉ đọc mã, chưa chạy thử:

Vipassana Bell
- C5. Tạm tắt, Chọn giờ: giờ đã qua thì app hiểu là ngày mai mà nhãn chỉ ghi "Đến 09:00", dễ tắt chuông gần cả ngày. Ghi rõ "09:00 ngày mai" và hỏi lại (`PauseSheet.kt`).
- C6. Ngày cuối khóa: dòng "Hết khóa · sáng mai bắt đầu …" vẫn hiện khi lịch thường đã chạy lại trong ngày (`plan.backFrom`), trái với dòng "Từ 08:00 theo …". Có `backFrom` thì bỏ dòng này (`TodayScreen.kt`, mục "end").
- C7. Tự sao lưu bị lỗi: Cài đặt vẫn ghi "Tự động lúc 0:00", phải mở vào trong mới thấy lỗi. Báo đỏ ngay ở dòng Sao lưu và đổi máy.
- C8. Đổi ngày hiện tại của khóa: thêm Hoàn tác như Dừng khóa và Xóa lịch (`ChangeDayDialog`).
- C9. Nhạc chuông: mỗi nhóm kho có nút Tải hết, ghi số bài và dung lượng; hiện phải tải từng bài.
- C10. Tìm nhạc chuông không cần gõ dấu, như ô tìm trong Hướng dẫn.
- C11. Lịch sử chuông: thêm nút chỉ xem chuông lỡ, không kêu, bị ngắt.
- C12. Chữ bấm ở các dòng nhắc trên Hôm nay (Tải ngay, Đánh bù, Bỏ qua, Bật lại) cao khoảng 34dp: tăng vùng bấm lên 48dp (`StatusLine`).

Bell Remote
- C13. Bỏ, đã nằm trong B13.
- C14. Tạm tắt từ xa: ghi các chuông sẽ bị bỏ, đang có khóa thì xác nhận lần hai, như app chuông (`RemotePauseSheet`).
- C15. Kiểm tra máy: dòng có lỗi bấm được để xử lý (chỉnh âm lượng, tải nhạc còn thiếu); chưa cắm sạc chỉ tính là lỗi khi đang có khóa hoặc pin yếu; máy chưa liên lạc được thì không ghi là cần cập nhật (`RemoteCheckScreen`, `checkRows`).
- C16. Chạm ô chuông kế tiếp để xem các chuông sau đó; máy đã gửi sẵn tối đa 4 chuông (`later`).
- C17. Khóa Bell Remote: tắt khóa phải nhập mật mã; sai 5 lần thì chờ 30 giây.
- C18. Xem Lịch sử chuông của máy từ Bell Remote. Cần thêm lệnh mới ở cả hai app.
