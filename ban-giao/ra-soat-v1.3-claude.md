# Rà soát mã bản 1.3 (19/12/2026)

Phạm vi: đọc toàn bộ mã bản 1.3 chính thức (tag `v1.3`, commit `9b5dabb`): app Android và Worker `cloudflare/worker/`. Chỉ đọc mã, không chạy trên máy. Đường dẫn tính từ `app/src/main/java/vn/chuongthien/app/`.

Mức: **Cao** = mất dữ liệu, lỡ chuông. **TB** = sai hành vi nhưng có cách khắc phục. **Thấp** = sai chữ, gây khó chịu.

Mỗi mục có dòng **Quyết định (19/12/2026)**: số mục trong danh sách bản 1.3.1 (`KE-HOACH-v1.3.1.md` mục 3), hoặc Giữ nguyên, hoặc Không làm.

---

## 1. Lỗi chưa ai phát hiện

### 1.1. Hoàn tác sau khi xóa nhạc chuông vẫn mất file nhạc (Cao)
`data/Undo.kt:89`, `:97`
- File nhạc nằm ở vùng lưu trữ đọc được trước khi mở khóa máy (`dps().filesDir/nhac`). Lúc xóa, app chuyển file sang `cacheDir/undo` ở vùng chỉ đọc sau khi mở khóa.
- Trên máy mã hóa theo file, hệ thống không cho đổi chỗ (`renameTo`) giữa hai vùng này. App bỏ qua kết quả báo lỗi rồi `BellOps.deleteRingtone` xóa luôn file gốc.
- Hậu quả: bấm Hoàn tác thì tên bài hiện lại nhưng file đã mất, chuông dùng bài đó chỉ kêu "1 tiếng chuông". Test Robolectric không bắt được.
- Đề xuất: thư mục tạm nằm cùng vùng với thư mục nhạc; kiểm kết quả chuyển file.
- **Quyết định:** mục 14.

### 1.2. Nút "Bật lại chuông" trên thông báo có thể mở sai (TB)
`alarm/Checks.kt:209`, `alarm/Scheduler.kt:313`
- Thông báo cảnh báo hằng ngày và nút "Bật lại chuông" dùng chung mã PendingIntent 103, cùng mở MainActivity. Cái tạo sau đè nội dung cái trước (`FLAG_UPDATE_CURRENT`).
- Hậu quả: bấm "Bật lại chuông" có khi chỉ mở app; bấm thông báo cảnh báo lại hiện hộp "Bật lại chuông?".
- Đề xuất: mỗi nút một mã riêng.
- **Quyết định:** mục 18.

### 1.3. Chuông "Đổi theo ngày" làm bản tự sao lưu phình ra mỗi ngày (Cao)
`alarm/RingService.kt:400`, `alarm/Maint.kt`
- Mỗi lần kêu, chuông loại này ghi lại vị trí đang phát vào cột `parts` của chuông. Dữ liệu đổi mỗi ngày nên lúc 0:00 luôn có một bản sao lưu mới, gồm cả nhạc tự thêm. Số bản không giới hạn.
- Việc sao lưu chạy trong lúc xử lý báo thức (receiver `goAsync`), file lớn có thể chạy quá thời gian hệ thống cho phép.
- Đề xuất: không tính vị trí đang phát khi so dữ liệu có đổi hay không; giới hạn số bản; chạy sao lưu bằng việc nền riêng.
- **Quyết định:** mục 7, 13, 23.

### 1.4. Chuông "Đổi theo ngày" phát lặp bài sau khi sửa ở màn Hôm nay (TB)
- Sửa ở Hôm nay thì app tạo bản riêng của hôm đó; bản riêng tiến sang bài mới, bản gốc đứng yên. Hôm sau bản gốc chỉ tiến một bước nên lặp bài. Bản riêng của khóa thiền cũng giữ vị trí riêng.
- Đề xuất: lưu vị trí phát một chỗ theo chuông gốc.
- **Quyết định:** mục 7 (mỗi khóa bắt đầu lại từ bài 1).

### 1.5. Bấm vào thông báo làm mất phần đang sửa dở (TB)
`ui/MainActivity.kt:146–149`
- Đang sửa chuông hay thêm khóa mà bấm thông báo (Bật lại chuông, Khắc phục sự cố, Xem lịch) thì app `stack.clear()` luôn, không hỏi như nút Home.
- **Quyết định:** mục 19.

### 1.6. Cài bản cập nhật trong lúc chuông đang kêu (TB)
`ui/UpdateScreen.kt` (`bellSoon`)
- App chỉ hỏi khi chuông kế tiếp còn dưới 10 phút. Đang phát Thiền chung mà bấm cài thì app tắt giữa chừng, âm lượng đã nâng không được trả lại.
- **Quyết định:** mục 20 (hỏi lại).

### 1.7. Lịch khóa sắp tới có thể bị chồng ngày (TB)
`ui/ProgramScreens.kt:93–143`, `data/Courses.kt:79`
- Khóa chưa chạy dùng thẳng chương trình gốc. Thêm, xóa ngày hay đổi ngày bắt đầu khóa làm đổi khoảng ngày của khóa mà không kiểm trùng với khóa khác. Hai khóa chồng nhau thì `running()` chỉ lấy khóa đầu tiên, khóa kia im lặng.
- **Quyết định:** mục 6 (cho chung một ngày ở chỗ nối nếu chuông không trùng giờ; kiểm lại cả khi sửa chương trình).

### 1.8. Thông báo "Đang tạm tắt đến…" còn sau khi hết giờ tạm tắt (Thấp)
`alarm/Scheduler.kt:292`, `:311`
- Không có báo thức nào chạy lúc hết tạm tắt để cập nhật thông báo.
- **Quyết định:** mục 18.

### 1.9. Hộp mật khẩu ghi "Không hỏi lại mật khẩu trong 10 phút" ngay cả khi tắt Nhớ mật khẩu (Thấp)
`ui/Guard.kt:102`
- **Quyết định:** thay bằng mục 1 (mở khóa theo chương trình, dòng chữ mới).

### 1.10. Chạy thử nhanh ghi sai số ngày của khóa (Thấp)
`ui/OtherScreens.kt:533`
- Nhãn "Ngày $d" lấy theo vị trí trong danh sách, không theo `p.dayName(d)`.
- **Quyết định:** mục 22.

---

## 2. Lỗi dễ gặp do người dùng thao tác, và hạn chế

- **2.1.** Tạm tắt, Sửa chuông hôm nay, Âm lượng/loa, Sửa nhạc mặc định không cần mật khẩu (`data/Lock.kt:11`). **Quyết định:** mục 3 (máy cài mới: Tạm tắt và Âm lượng/loa cần mật khẩu).
- **2.2.** Quản trị mở không cần mật khẩu, có nút xem mật khẩu. **Quyết định:** Giữ nguyên (quy tắc từ bản 1.1).
- **2.3.** Nút DỪNG một chạm, hiện cả trên màn khóa. **Quyết định:** Giữ nguyên (như báo thức).
- **2.4.** Mở sửa chuông trước 0:00, bấm Lưu sau 0:00 thì thay đổi rơi vào hôm qua. **Quyết định:** mục 8.
- **2.5.** Tên tự gõ dạng "Chuông 05:30" bị app đổi theo giờ (`fixAutoNames`). **Quyết định:** mục 5 (tên trống ghi "Chuông", không kèm giờ).
- **2.6.** Không giới hạn số lần nhập sai mật khẩu. **Quyết định:** Không làm (Quản trị mở tự do nên không thêm an toàn).
- **2.7.** Cài bản từ cloud ghi đè danh sách việc cần mật khẩu của máy nhận. **Quyết định:** mục 4.
- **2.8.** Thêm nhạc: không cảnh báo trùng; file hợp lệ mà không đọc được thời lượng từ thông tin file thì bị từ chối (`ui/OtherScreens.kt:67`). **Quyết định:** mục 16, 24.
- **2.9.** "Tạm tắt 1 giờ" tính từ lúc mở bảng chọn. **Quyết định:** mục 18.

---

## 3. Các trường hợp phát sinh

- **3.1.** Cuộc gọi đến khi đang phát: không nhường loa (`alarm/RingService.kt:585`). **Quyết định:** Giữ nguyên (máy dùng riêng cho chuông).
- **3.2.** Hệ thống tắt dịch vụ giữa chừng thì Lịch sử ghi "Đã dừng" như người dùng bấm (`RingService.kt:827`); app bị tắt hẳn thì âm lượng và Không làm phiền không được trả lại. **Quyết định:** mục 21.
- **3.3.** Trả lại Không làm phiền đè lên thay đổi người dùng tự làm trong lúc chuông kêu. **Quyết định:** mục 21.
- **3.4.** Giữ máy thức tối đa 6 giờ. **Quyết định:** Không làm.
- **3.5.** Nhạc chạy qua 0:00 không được kiểm chồng giờ với chuông sáng hôm sau. **Quyết định:** mục 9.
- **3.6.** Sửa lịch (`Mode.EDITED`) đặt mốc "đã kiểm tra" bằng giờ hiện tại, che chuông vừa lỡ khỏi Lịch sử. **Quyết định:** mục 10.
- **3.7.** Chuông bị tắt sau khi đã hẹn: tới giờ app vẫn cắt chuông đang kêu trước rồi mới thấy chuông kia không còn. **Quyết định:** mục 11.
- **3.8.** File nhạc bị bỏ dở (đang thêm thì nhảy màn hoặc app bị tắt) nằm lại trong thư mục nhạc và đi theo mọi bản sao lưu. **Quyết định:** mục 16.
- **3.9.** Lịch sử giữ 30 ngày, tối đa 500 dòng. **Quyết định:** Không làm.

---

## 4. Lỗi khi thao tác cụ thể

- **4.1.** Nhập hoặc khôi phục sao lưu khi máy gần đầy: dữ liệu ghi trước, nhạc chép sau; hết chỗ giữa chừng thì thiếu nhạc. **Quyết định:** mục 15.
- **4.2.** Cloud giữ 7 bản, cho đẩy 10 lần mỗi giờ: đẩy nhầm nhiều lần có thể đẩy văng hết bản tốt. **Quyết định:** Giữ nguyên.
- **4.3.** Nhạc tự thêm trên cloud (`audio/own`) không được dọn, đầy 2 GB thì phải xóa tay. **Quyết định:** Giữ nguyên.
- **4.4.** Đổi ngày đang chạy của khóa không kiểm lại bản riêng của khóa. **Quyết định:** mục 22.

---

## 5. Những thứ nên thay đổi

- **5.1.** Quyền đọc và ghi bản sao lưu trên cloud. **Quyết định:** Giữ nguyên (app dùng nội bộ, ít nơi cài).
- **5.2.** Mặc định mật khẩu cho máy đặt ở thiền đường. **Quyết định:** mục 3 (không làm nút "Máy thiền đường").
- **5.3.** Hỏi mật khẩu khi vào Quản trị. **Quyết định:** Giữ nguyên, không bao giờ hỏi.
- **5.4.** Tự sao lưu không giới hạn số bản. **Quyết định:** mục 13 (giữ 30 bản).
- **5.5.** Hồ sơ bàn giao 1.3 chưa đóng. **Quyết định:** đã đóng 19/12/2026 (Lần 12d xanh, bản 1.3 đã phát hành; xem `BAN-GIAO-v1.3.md`).

---

## 6. Phát hiện thêm khi đọc mã

- **6.1.** Xóa ngày dùng dữ liệu chương trình có thể đã cũ (`ui/ProgramScreens.kt:129`). Chèn ngày đọc lại dữ liệu mới nhất, xóa ngày thì không. **Quyết định:** mục 25.
- **6.2.** Hoàn tác xóa nhạc ghi lại mọi chuông kết hợp về đúng trạng thái lúc xóa (`data/Undo.kt:87`). Chỉ xảy ra khi có chuông kêu đúng trong 5 giây chờ Hoàn tác. **Quyết định:** tự hết khi làm mục 7, không sửa riêng.
