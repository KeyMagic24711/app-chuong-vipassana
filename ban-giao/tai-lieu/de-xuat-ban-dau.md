# Đề xuất app Chuông Vipassana cho Android

Dec 12, 2026 · @Lucas

App báo chuông tự động cho khóa thiền Vipassana: chọn Chương trình chuông của khóa thiền và Ngày bắt đầu, app tự đánh chuông đúng giờ theo từng ngày, hết khóa thì về Chế độ mặc định. Bản này để anh duyệt trước khi viết mã và làm APK.

## App làm gì

App chạy ngầm 24/24 như một app báo thức chuyên dụng: đến giờ thì phát Nhạc chuông, sáng màn hình, hiện toàn màn hình, phát hết file rồi tự dừng.

- **Nhạc chuông:** file âm thanh anh tự thêm vào app (1 tiếng chuông đến 9 tiếng chuông, bài ngồi thiền, bài nghe khi ngủ…). Mỗi file có tên hiển thị riêng, khác tên file gốc được.
- **Chuông:** một mốc giờ trong ngày, giống một báo thức. Mặc định chỉ chọn 1 Nhạc chuông và Phát lúc giờ đó.
- **Cài đặt mở rộng:** bấm vào mới hiện thêm Kết thúc lúc, Kết hợp nhạc chuông (phát liên tiếp nhiều file) và Nhạc chuông đổi theo ngày (mỗi ngày 1 file hoặc 1 tổ hợp file, hết danh sách thì quay vòng).
- **Chương trình chuông:** cách kết hợp chuông theo từng ngày cho một khóa thiền, gồm n ngày, mỗi ngày có Tên ngày ("Ngày 0", "Ngày Vipassana"…) và danh sách Chuông riêng. Sao chép được cả ngày. Có thể bật tùy chọn Khóa thiền.
- **Lịch khai giảng:** hẹn trước "khóa X bắt đầu ngày Y", xếp được nhiều khóa liên tiếp trong nhiều tháng.
- **Khóa đang diễn ra:** bản sao riêng của Chương trình chuông, sinh ra khi khóa bắt đầu. Sửa ở đây không làm đổi chương trình gốc.
- **Chế độ mặc định:** một Chương trình chuông (1 ngày, 2 ngày…) chạy lặp vòng khi không có khóa nào. Chọn chương trình nào làm mặc định cũng được.

Màn hình chính luôn hiện "Tên ngày - Tên khóa" (ví dụ "Ngày 3 - Khóa 10 ngày") và danh sách Chuông của hôm nay: bật/tắt ngay ở danh sách, chạm vào một chuông để mở màn Sửa chuông, kể cả chuông đã qua giờ. Danh sách bên ngoài không có nút phát thử để tránh bấm nhầm; Phát thử nằm trong màn Sửa chuông.

**Thêm, sửa, nhân bản, xóa chuông ngay ở màn Hôm nay** (anh duyệt 12/12/2026):

- **Thêm:** nút + mở màn Thêm chuông, đã điền sẵn giờ trống kế tiếp và nhạc "1 tiếng chuông".
- **Sửa, nhân bản, xóa:** chạm vào chuông để sửa. Nhấn giữ chuông, hoặc bấm nút ⋮ trong màn Sửa chuông, sẽ hiện Sửa / Nhân bản / Xóa. Bản nhân bản giữ nguyên mọi cài đặt, giờ đặt sau bản gốc 30 phút để sửa tiếp.
- **Lưu vào đâu:** bấm Lưu thì app hỏi "Riêng khóa đang chạy" hay "Cả chương trình gốc". Chương trình có bật Khóa thiền thì sửa bản gốc cần mật khẩu. Ở Chế độ mặc định thì hỏi "Chỉ hôm nay" hay "Mọi ngày".
- **Xác nhận lần 2:** trong lúc khóa đang chạy, mọi lần thêm, sửa, xóa đều hỏi thêm một lần.

## Cách tổ chức dữ liệu

Mọi thứ xoay quanh một nguyên tắc: Chương trình chuông là bản gốc, Khóa đang diễn ra là bản sao để chạy, nên sửa bản chạy không bao giờ làm hỏng bản gốc.

| Phần | Gồm những gì | Ghi chú |
| --- | --- | --- |
| Nhạc chuông | Tên hiển thị, file âm thanh, độ dài (app tự đọc khi thêm) | App chép file vào bộ nhớ riêng, nên xóa file gốc trong máy không làm mất chuông |
| Chuông | Giờ, tên chuông, bật/tắt, kiểu nhạc (1 bài, Kết hợp nhạc chuông, Nhạc chuông đổi theo ngày), Phát lúc hoặc Kết thúc lúc | Thuộc về một ngày của Chương trình chuông hoặc của Khóa đang diễn ra |
| Chương trình chuông | Tên khóa, số ngày, từng ngày có Tên ngày và danh sách Chuông, tùy chọn Khóa thiền | Sao chép cả ngày sang ngày khác; đặt được làm Chế độ mặc định |
| Lịch khai giảng | Chương trình nào, Ngày bắt đầu; ngày kết thúc app tự tính | Xếp nhiều khóa liên tiếp nhiều tháng; sửa, xóa được |
| Khóa đang diễn ra | Bản sao của Chương trình chuông, tạo lúc 0h của Ngày bắt đầu | Sửa hôm nay và các ngày chưa chạy; hết khóa thì xóa bản sao, về Chế độ mặc định |
| Chế độ mặc định | Một Chương trình chuông bất kỳ, chạy lặp vòng | Chương trình 1 ngày thì ngày nào cũng giống nhau; 2 ngày thì xen kẽ |

**Thứ tự ưu tiên mỗi ngày:** có Khóa đang diễn ra thì chạy khóa; không có thì chạy Chế độ mặc định. Ngày mới bắt đầu lúc 0h.

**Nhạc chuông đổi theo ngày:** mỗi Chuông giữ số thứ tự riêng, tăng lúc 0h mỗi ngày, hết danh sách thì quay về bài 1. Mỗi mục trong danh sách có thể là 1 file hoặc một Kết hợp nhạc chuông (ví dụ Ngày 1: a + b, Ngày 2: c + d, Ngày 3: a). Có nút "Hôm nay phát bài số…" để chỉnh lại khi cần.

**Hai lớp bảo vệ:**

1. **Mật khẩu quản trị:** đặt một lần khi mở app lần đầu. Cần khi cập nhật chương trình gốc (lấy một ngày, hoặc cả khóa đang chạy, làm bản gốc mới) và khi đổi mật khẩu.
2. **Khóa thiền (tùy chọn trong từng Chương trình chuông):** khi khóa có bật tùy chọn này đang diễn ra, mọi thay đổi phải qua 2 bước: hỏi "Lưu thay đổi này?", rồi bắt gõ đúng một chữ (ví dụ DONG Y) mới cho lưu. Chương trình không bật Khóa thiền thì sửa tự do. Việc dừng hoặc đổi khóa đang chạy cần mật khẩu hay chỉ 2 bước là điểm anh cần chốt ở phần dưới.

## Chuông kêu đúng giờ

App sẽ dùng đúng cơ chế mà app Đồng hồ báo thức của Android dùng, nên chuông kêu đúng giờ cả khi máy khóa màn hình, đang ngủ sâu hay vừa khởi động lại. Có một giới hạn thật: một số hãng máy có lớp quản lý pin riêng, app không tự tắt được, chỉ hướng dẫn anh tắt.

**Những gì app tự làm được:**

- **Hẹn giờ kiểu báo thức:** mỗi Chuông được hẹn bằng lệnh báo thức chính xác của Android (loại hiện biểu tượng đồng hồ trên thanh trạng thái). Loại này được phép đánh thức máy ngay cả khi máy đang tiết kiệm pin. Chuông kêu xong thì app hẹn chuông kế tiếp, và lúc 0h hẹn lại cả ngày mới.
- **Thông báo cố định:** luôn có một dòng trên thanh thông báo, ví dụ "Ngày 3 - Khóa 10 ngày · Chuông kế tiếp 04:30".
- **Tự chạy lại sau khi khởi động máy:** app nhận tín hiệu máy vừa bật và hẹn lại toàn bộ chuông, kể cả trước khi anh mở khóa màn hình lần đầu. Cũng hẹn lại khi đổi giờ, đổi múi giờ hoặc vừa cập nhật app.
- **Hiện toàn màn hình:** đến giờ, màn hình sáng lên, hiện giờ lớn, tên Chuông, tên Nhạc chuông, bánh xe Pháp và nút Dừng, ngay cả trên màn hình khóa. Phát hết file thì tự tắt, màn hình tắt lại.
- **Kêu cả khi máy để im lặng:** âm thanh phát qua kênh báo thức, nên chế độ im lặng hay Không làm phiền không chặn chuông. App có thanh âm lượng riêng.
- **Tự xin quyền:** lần đầu mở app sẽ có một màn hình "Kiểm tra độ tin cậy" liệt kê từng quyền kèm nút Cấp quyền: hiện thông báo, hẹn giờ chuông, hiện chuông lên màn hình khóa, không cho máy tắt app để tiết kiệm pin. Quyền nào bị tắt thì màn Hôm nay hiện một dải đỏ nói rõ cái gì bị tắt, hậu quả và nút bật lại (câu chữ ở mục "Câu cảnh báo trên màn hình" bên dưới).

### Quyền hẹn giờ chuông theo từng đời Android

Đây là quyền Android gọi là "Báo thức và lời nhắc" (trong Cài đặt > Ứng dụng > Quyền truy cập đặc biệt). Không có nó, Android 12 trở lên không cho app hẹn chuông đúng giờ.

| Đời Android | Quyền này ra sao | App làm gì |
| --- | --- | --- |
| 8 đến 11 | Chưa có quyền này, máy cho hẹn giờ luôn | Không cần làm gì |
| 12 | Có sẵn khi cài app, nhưng người dùng hoặc máy có thể tắt | Khai quyền SCHEDULE\_EXACT\_ALARM (chỉ cho Android 12). Mỗi ngày và khi mở máy, app kiểm tra; nếu bị tắt thì hiện dải đỏ ở màn Hôm nay |
| 13 trở lên | App khai quyền USE\_EXACT\_ALARM, được cấp tự động khi cài và không tắt được | Không cần làm gì |

Vì app cài bằng file APK, không qua Google Play, nên không vướng giới hạn của Play về quyền USE\_EXACT\_ALARM. Dải cảnh báo đỏ chỉ hiện khi quyền thật sự bị tắt, nên trên thực tế chỉ máy Android 12 mới có thể gặp. Nguồn: hướng dẫn "Schedule alarms" của Android Developers.

### Câu cảnh báo trên màn hình (viết bằng lời thường)

Mỗi câu nói rõ ba điều: cái gì bị tắt, chuông sẽ ra sao, bấm vào đâu để sửa.

| Chỗ hiện | Câu cũ | Câu mới |
| --- | --- | --- |
| Dải đỏ màn Hôm nay | Báo thức chính xác vừa bị tắt. Chuông có thể không kêu. \[Sửa ngay\] | Máy đã tắt quyền hẹn giờ chuông của app. Chuông có thể kêu trễ hoặc không kêu. \[Bật lại quyền\] |
| Dòng loa màn Hôm nay | Bluetooth mất kết nối · chuông sẽ ra loa điện thoại | Chưa nối được loa Bluetooth. Chuông sẽ kêu ở loa điện thoại. |
| Đầu màn Kiểm tra | Còn 3 mục chưa xong. App tự kiểm tra lại mỗi ngày và khi mở máy… Chuông có thể không kêu khi máy tắt màn hình lâu. | Còn 3 việc cần làm để chuông kêu đúng giờ. Nếu để vậy, chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu. Mỗi ngày app tự kiểm tra lại, việc nào bị máy tắt đi sẽ báo ở màn Hôm nay. |
| Kiểm tra: thông báo | Hiện thông báo / Để có thông báo cố định | Cho app hiện thông báo / Để luôn thấy chuông kế tiếp trên thanh thông báo |
| Kiểm tra: hẹn giờ | Báo thức chính xác / Chuông kêu đúng giây | Quyền hẹn giờ chuông / Để chuông kêu đúng giờ, kể cả khi máy đang khóa |
| Kiểm tra: màn hình | Hiện toàn màn hình / Sáng màn hình khi chuông kêu | Hiện chuông lên màn hình khóa / Màn hình tự sáng và có nút Dừng chuông |
| Kiểm tra: pin | Bỏ qua tối ưu pin / Android không hoãn chuông \[Cấp quyền\] | Không cho máy tắt app để tiết kiệm pin / Nếu máy tắt app, chuông có thể kêu trễ hoặc không kêu \[Cho phép\] |
| Kiểm tra: Xiaomi | Tự khởi chạy (Xiaomi) / Cài đặt riêng của hãng, app chỉ mở trang và hướng dẫn | Cho app tự chạy khi bật máy (Xiaomi) / Xiaomi tắt sẵn mục này. Bấm Mở cài đặt rồi bật lên, nếu không thì sau khi khởi động lại máy chuông sẽ không kêu |
| Kiểm tra: giờ máy | Giờ tự động theo mạng / Đồng hồ máy đúng giờ | Giờ của máy tự lấy theo mạng / Giờ máy đúng thì chuông mới đúng giờ |
| Kiểm tra: pin yếu | Pin 22%, chưa cắm sạc. Sau 20:00 app nhắc cắm sạc cho chuông 04:00 | Pin còn 22% và chưa cắm sạc. Cần cắm sạc qua đêm để chuông 04:00 không bị lỡ. 20:00 app sẽ nhắc lại. |

Các câu khác giữ nguyên vì đã dễ hiểu: Lịch sử chuông ("Bị lỡ · Máy tắt nguồn 20:10 đến 20:31", "Loa điện thoại · Bluetooth chưa kết nối") và Tạm tắt chuông ("Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì tự bật lại.").

**Những điều anh duyệt thêm ngày 12/12/2026:**

1. **Biết chuông sẽ ra loa nào:** màn Hôm nay và thông báo ghi chuông kế tiếp phát qua dây cắm, Bluetooth hay loa điện thoại; mất kết nối thì báo đỏ ngay.
2. **File nhạc hỏng hoặc bị mất:** app phát "1 tiếng chuông" có sẵn thay vào và ghi lại để anh biết.
3. **Kiểm tra quyền mỗi ngày:** hãng máy tự tắt quyền hoặc bật lại tiết kiệm pin thì màn Hôm nay hiện dải đỏ, bấm vào là tới chỗ sửa.
4. **Lịch sử chuông:** ghi 30 ngày gần nhất, chuông nào đã kêu, bị lỡ hay bị dừng tay, phát ra loa nào.
5. **Chạy thử nhanh một ngày:** phát lần lượt mọi chuông của một ngày, mỗi chuông 5 giây, đúng thứ tự và đúng loa.
6. **Nhắc trước ngày khai giảng:** tối hôm trước báo giờ chuông đầu tiên và nhắc kiểm tra loa; hết khóa thì báo đã về Chế độ mặc định.
7. **Nút Dừng:** bấm một lần là dừng ngay (anh đổi lại, bỏ việc giữ 2 giây).
8. **Tạm tắt chuông:** tắt đến một giờ hẹn hoặc hết hôm nay, rồi tự bật lại. Khóa đang chạy thì phải xác nhận lần 2.
9. **Nhắc cắm sạc:** sau 20:00 mà pin dưới 30% và chưa cắm sạc thì app nhắc.
10. **Giờ tự động:** máy tắt giờ tự động theo mạng thì app cảnh báo.
11. **Câu cảnh báo mới:** các câu về pin, thông báo, màn hình khóa, thông báo cảnh báo hằng ngày và lý do chuông lỡ trong Lịch sử dùng được.

Không làm chế độ khóa màn hình trong khóa thiền: Android có sẵn Ghim màn hình, cách dùng sẽ ghi trong hướng dẫn.

**Những gì app không tự làm được:** Xiaomi, Oppo, Realme, Vivo, Samsung, Huawei có thêm cài đặt "Tự khởi chạy", "Chạy nền" hoặc "Ứng dụng không bao giờ ngủ". Android không cho app tự bật những mục này. App sẽ nhận ra hãng máy, mở thẳng trang cài đặt đó nếu hãng cho phép, và hiện hướng dẫn từng bước cho đúng hãng. Ngoài ra có nút "Thử chuông sau 2 phút" để anh tắt màn hình và kiểm tra thật.

**Cài đặt theo hãng máy.** Lần đầu mở app, màn Kiểm tra độ tin cậy dẫn anh làm từng bước theo đúng hãng:

- **Xiaomi (MIUI, HyperOS):** bật Tự khởi chạy cho app; Tiết kiệm pin chọn Không giới hạn; trong màn đa nhiệm, kéo app xuống để khóa lại.
- **Oppo (ColorOS):** cho phép Tự khởi chạy và Hoạt động trong nền; Tối ưu hóa pin chọn Không tối ưu; khóa app trong màn đa nhiệm.
- **Samsung (One UI):** Pin của app chọn Không hạn chế; gỡ app khỏi danh sách Ứng dụng ngủ và Ứng dụng ngủ sâu.

Tên mục có thể khác đôi chút theo đời máy. Cả ba hãng còn cần cho phép thông báo và quyền hẹn giờ chuông (Android gọi là "Báo thức và lời nhắc", chỉ có trên Android 12 trở lên); app tự hỏi hai quyền này.

**Chế độ Chỉ phát qua dây cắm / Bluetooth (ưu tiên số 1).** Khi anh nối điện thoại với bộ khuếch đại bằng dây cắm tai nghe (máy không có jack thì dùng đầu chuyển USB-C) hoặc bằng Bluetooth, và bật công tắc này trong Cài đặt, chuông chỉ phát ra bộ khuếch đại. Loa của điện thoại im hoàn toàn.

- **Cách làm:** âm báo thức của Android luôn kêu cả ở loa của điện thoại khi đang cắm dây, nên ở chế độ này app phát chuông qua kênh âm thanh thường và chỉ thẳng vào thiết bị đang nối (dây cắm hoặc Bluetooth). Lúc chuông kêu, app tự đặt âm lượng theo mức anh chọn rồi trả lại như cũ.
- **Vẫn đúng giờ:** giờ chuông vẫn hẹn như báo thức, nên màn hình tắt vẫn kêu. Nếu anh bật Không làm phiền thì mục âm thanh phương tiện phải được phép (thường mặc định là được).
- **Bluetooth tự ngủ:** nhiều bộ khuếch đại Bluetooth mất 1 đến 2 giây mới nhận tiếng sau khi im lâu, nên app phát trước khoảng 1 giây im lặng để đánh thức, tránh mất tiếng chuông đầu.
- **Theo hãng:** Xiaomi, Oppo, Samsung từ Android 8 đều làm được. Samsung có sẵn mục Tách âm thanh ứng dụng nhưng app không cần dùng.
- **Dự phòng:** tới giờ mà chưa nối dây hoặc Bluetooth, hoặc bị ngắt giữa chừng, app xử lý theo điểm 13 và 14 anh chốt.
- **Phát thử:** nút "Phát thử chuông này" chỉ nằm trong màn Sửa chuông (chạm vào chuông để mở), không đặt ở danh sách bên ngoài để tránh bấm nhầm. Dùng để kiểm tra bộ khuếch đại trước buổi thiền.

**Khi máy tắt nguồn:** máy tắt thì không phát được. Bật lại sau giờ chuông thì app ghi "đã lỡ" và không phát bù (đề xuất mặc định, anh xem ở phần cần chốt).

**Cách tính Kết thúc lúc:** app đọc độ dài file khi thêm Nhạc chuông, rồi lấy giờ kết thúc trừ độ dài để ra giờ bắt đầu, chính xác đến giây. Ví dụ file 3 tiếng chuông dài khoảng 32 giây, Kết thúc lúc 06:00 thì app phát lúc khoảng 05:59:28. Nếu file có đoạn im lặng ở cuối thì "kết thúc" là hết cả đoạn im lặng đó.

Với Kết hợp nhạc chuông, mỗi phần có thể có mốc giờ riêng. Ví dụ file a Phát lúc 06:00, file b Kết thúc lúc 08:00: app phát a lúc 6h, hết a thì im lặng chờ, rồi phát b sao cho b xong đúng 8h. Nếu các phần chồng giờ lên nhau, app báo đỏ ngay lúc cài và khóa nút Lưu cho tới khi sửa xong (anh đã chốt 12/12/2026).

## Các màn hình

Tám màn hình mẫu nằm trong [Mockup app Chuông Vipassana](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d), mỗi màn có bản sáng và bản tối. Phong cách theo app Vipassana Meditation chính thức: nền trắng, toàn bộ chữ dùng phông Roboto (phông hệ thống của Android, dễ đọc, đủ dấu tiếng Việt), tiêu đề màu xanh navy, đề mục nhỏ màu vàng đồng, thanh tab màu be có gạch chân vàng, danh sách kẻ dòng mảnh không đóng khung, không có thanh điều hướng dưới cùng để danh sách chuông thấy được nhiều nhất; chuyển màn bằng menu ☰ (ngăn kéo bên trái) gồm Hôm nay, Tạm tắt chuông, Lịch khai giảng, Chương trình chuông, Nhạc chuông, Lịch sử chuông, Kiểm tra độ tin cậy, Cài đặt. Biểu tượng duy nhất là bánh xe Pháp nét mảnh màu vàng, không dùng hoa sen.

| Màn hình | Nội dung chính |
| --- | --- |
| [1. Hôm nay](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-Main) | Nút menu ☰ góc trái, tiêu đề "Ngày 3 · Khóa 10 ngày" có ‹ › hai bên để xem trước chuông ngày khác, nút + thêm chuông, dải mỏng Chuông kế tiếp kèm dòng loa sẽ phát (dây cắm, Bluetooth hay loa điện thoại; mất kết nối thì chữ đỏ). Quyền bị tắt thì hiện dải cảnh báo đỏ trên cùng. Danh sách Chuông mỗi chuông hai dòng: giờ chữ lớn, tên chuông, ♪ Nhạc chuông, công tắc. Không có nút phát thử hay nút sửa ở dòng; chạm vào chuông để mở Sửa chuông, nhấn giữ để chọn Sửa / Nhân bản / Xóa. Không có thanh dưới cùng. Dòng chuông để thoáng, dễ đọc; không hết thì cuộn xuống |
| [2. Chuông đang kêu](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-ChuongKeu) | Toàn màn hình: bánh xe Pháp, giờ lớn, tên Chuông, Nhạc chuông, thời gian đã phát, nút tròn lớn Dừng chuông (bấm một lần là dừng), dòng nhỏ cho biết đang phát qua loa nào |
| [3. Lịch](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-Lich) | Tab Sắp tới / Đã qua, khóa đang diễn ra và khoảng ngày, các khóa sắp tới theo tháng, sửa, xóa, thêm lịch khai giảng |
| [4. Chương trình chuông](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-LichMau) | Danh sách chương trình gọn: tên, số ngày, nhãn Khóa thiền hoặc Chế độ mặc định. Chạm một chương trình thì ra danh sách ngày dạng dòng ngắn (4a); chạm một ngày thì ra danh sách chuông của ngày đó (4b). Tùy chọn ít dùng (Khóa thiền, đặt làm mặc định, đổi tên, nhân bản, xóa) và sao chép ngày nằm sau nút ba chấm (4c, 4d) |
| [5. Thêm/Sửa Chuông](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-SuaChuong) | Giờ, nút "Phát thử chuông này" (nơi duy nhất phát thử một chuông), Tên chuông, Nhạc chuông; mở Cài đặt mở rộng thì có Kết hợp nhạc chuông, Nhạc chuông đổi theo ngày, Phát lúc / Kết thúc lúc và bảng "Hôm nay sẽ phát". Nút ⋮ góc trên để Nhân bản hoặc Xóa |
| [6. Nhạc chuông](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-NhacChuong) | Hai nhóm. Có sẵn trong app: 1, 3, 6, 9 tiếng chuông (dài khoảng 12, 32, 61 và 90 giây, đóng gói sẵn), chỉ phát thử, không xóa hay đổi tên để chương trình chuông luôn có nhạc dùng được (anh đã chốt). Đã thêm: file anh thêm vào, có độ dài, phát thử, đổi tên, xóa; nút thêm file. 4 file anh gửi đã đóng gói vào app từ bản 0.1.4 |
| [7. Giải thích](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-GiaiThich) | Bảng trượt lên khi bấm dấu (i) cạnh một tùy chọn trong Cài đặt mở rộng |
| [8. Kiểm tra độ tin cậy](https://claude.ai/artifact/Be1vW8aWqDnj2TnDqyup1d#artboard-KiemTra) | Màn hình Claude đề xuất thêm: từng quyền đã cấp hay chưa, nút mở cài đặt của hãng, nút thử chuông sau 2 phút, Chạy thử nhanh một ngày, dòng Pin và Giờ tự động theo mạng; app tự kiểm tra lại mỗi ngày và khi bật máy |

Mockup còn có các màn phụ: 4a–4d cho Chương trình chuông, 5a–5i cho các trường hợp của Cài đặt mở rộng (1 bài, kết hợp, đổi theo ngày, phần đổi theo ngày nằm trong chuỗi nối tiếp, giờ từng phần, chỉnh tay mục hôm nay), 9 Cài đặt và 10 Quản trị. Các màn A–I vẽ cách thêm, sửa, nhân bản, xóa chuông ngay ở màn Hôm nay (cả hộp hỏi lưu vào đâu và hộp xác nhận lần 2), dải cảnh báo trên màn Hôm nay, Tạm tắt chuông và Lịch sử chuông.

**Giao diện tối.** Cùng bố cục với bản sáng, chỉ đổi màu: nền xanh đêm rất đậm, chữ trắng ngà, công tắc và nút chính màu vàng đồng, để mở máy lúc 4 giờ sáng không bị chói. Mặc định app đi theo cài đặt sáng/tối của máy; trong Cài đặt app có thêm lựa chọn Theo máy / Luôn sáng / Luôn tối.

**Chữ trên màn hình.** Mọi chữ trong app viết trung tính, không xưng hô anh, chị hay bạn với người dùng. Ví dụ hộp xác nhận hỏi "Lưu thay đổi này?".

**Tên gọi.** "Chương trình chuông" (menu ☰ cũng ghi đầy đủ như vậy) là tên chính thức, anh đã chốt ngày 12/12/2026.

**Prompt cho AI khác vẽ giao diện.** Đoạn dưới viết bằng tiếng Anh vì các AI vẽ hình hiểu tiếng Anh tốt hơn; mọi chữ hiện trên màn hình vẫn là tiếng Việt, đúng thuật ngữ anh chọn. Dán nguyên đoạn này vào AI tạo ảnh hoặc AI thiết kế giao diện, nó sẽ ra 16 ảnh (8 màn hình, mỗi màn bản sáng và tối) cùng một phong cách. Bản file nằm trong thư mục dự án: app-chuong-vipassana/prompt-giao-dien.md.

```text
Design a consistent set of 20 Android phone screens (10 screens × light and dark theme) for a meditation bell app named "Chuông Thiền". All on-screen text must be in Vietnamese exactly as written below. Frame size 1080×2400 (or 390×844 pt), portrait, Android status bar on top.

STYLE (match the official "Vipassana Meditation" app by Dhamma.org: quiet, clean, dignified, lots of white space)
- Light theme: white background #FFFFFF; ALL text uses Roboto, the standard Android system font, because it is plain and easy to read with Vietnamese accents (no serif or decorative fonts anywhere); titles Roboto Medium #1F2D5C, page titles 26px top-left; body text Roboto #1C2541, secondary text #6A6F7E.
- Section headings in gold-bronze Roboto Medium #A8813A (like "Discourse recordings" in the official app).
- Tab strip under the title: light beige band #EFE6D3, Roboto labels, active tab bold with a 3px gold underline #A8813A.
- Lists are plain rows separated by thin hairlines #E7E2D7, no cards, no shadows. Icons are thin line icons in navy, no circular button backgrounds.
- NO bottom navigation bar on any screen, so the bell list has more room. Navigation is a left drawer opened by a ☰ icon at the top-left of every top-level screen: white sheet, navy items "Hôm nay", "Tạm tắt chuông", "Lịch khai giảng", "Chương trình chuông", "Nhạc chuông", "Lịch sử chuông", "Kiểm tra độ tin cậy", "Cài đặt", the current item on a beige band with a gold left edge.
- Primary buttons: navy fill, white text, small corner radius 6px. Floating add button: gold #A8813A pill with white text.
- Switches: navy when on, light grey when off.
- Symbol: a thin-line gold Dharma wheel (8 spokes) only. NO lotus, NO leaves, NO green decoration (green only for the check marks on screen 8), NO gradients, NO photos, NO English text. All on-screen wording is neutral: never address the user as "anh", "chị" or "bạn".
- Dark theme (same layouts, same components): background #0F1426, surfaces #161C33, beige band becomes #1C2340, hairlines #262E4A, body text #E6E8F0, secondary #A3A9BC, titles warm ivory #EDE4CF, accents and switches gold #C9A55C, drawer sheet #161C33 with active band #1C2340. Calm, low glare for use at 4 a.m.

SCREENS
1. "Hôm nay" (home): compact top bar 56px: ☰ at left; centred title "Ngày 3 · Khóa 10 ngày" with a small grey line under it "Thứ Bảy 12/12 · Khóa thiền", small ‹ › arrows on both sides of the title to preview another day; a + icon at right (add bell). Under it one thin beige strip in two lines: "Kế tiếp 09:00 · Thiền tự do" with "còn 20 phút" at the right, and below it a small speaker icon with "Ra loa Bluetooth: Loa hội trường" (when the connection is lost this line turns red: "Chưa nối được loa Bluetooth. Chuông sẽ kêu ở loa điện thoại."). When a permission was turned off, a red banner sits above the strip: "Máy đã tắt quyền hẹn giờ chuông của app. Chuông có thể kêu trễ hoặc không kêu." (first sentence bold) with "Bật lại quyền" at the right. The bell list fills the rest of the screen and scrolls when there are more bells; keep the rows comfortable to read and never shrink text or spacing just to fit more bells. Each bell is a two-line row about 72px tall: time in Roboto Medium 22px on the left; bell name (16px) and under it the ringtone line "♪ …" (13px grey); only an on/off switch on the right. NO play button and NO edit icon on the rows: tapping a row opens screen 5; a long press opens a small bottom sheet with "Sửa", "Nhân bản", "Xóa" (Xóa in red). Past bells are dimmed, the next bell has a beige background with a gold left edge, a switched-off bell shows a grey switch. Rows: 04:00 Thức dậy ♪ 9 tiếng chuông; 04:30 Thiền sáng ♪ 3 tiếng chuông; 06:30 Ăn sáng ♪ 1 tiếng chuông; 08:00 Thiền nhóm ♪ 3 tiếng chuông · kết thúc lúc 08:00 (these four dimmed); 09:00 Thiền tự do ♪ 1 tiếng chuông (next); 11:00 Ăn trưa ♪ 1 tiếng chuông; 13:00 Thiền tự do ♪ 1 tiếng chuông; 14:30 Thiền nhóm chiều ♪ 3 tiếng chuông; 15:30 Thiền tự do ♪ 1 tiếng chuông; 17:00 Ăn nhẹ ♪ 1 tiếng chuông; 18:00 Thiền nhóm tối ♪ Kết hợp: tụng mở đầu + bài thiền 3; 19:00 Bài giảng ♪ Đổi theo ngày · bài 3 / 11; 20:15 Thiền nhóm ♪ 3 tiếng chuông; 21:00 Đi nghỉ ♪ Bài nghe số 5 / 22 (switched off).
2. Ringing (full screen, no nav): small "Ngày 3 - Khóa 10 ngày", large gold Dharma wheel, huge "10:00", short gold rule, "Thiền tự do", "♪ 1 tiếng chuông", thin progress line "0:43 … Tự tắt lúc 10:03", big round navy stop button with a white square, caption "DỪNG CHUÔNG" (one tap stops the bell), and under it a small grey line "Đang phát qua Loa hội trường (Bluetooth)".
3. "Lịch": tab strip "Sắp tới (active) | Đã qua"; beige panel "Đang diễn ra", large "Khóa 10 ngày", "10/12/2026 → 21/12/2026 · đang ở Ngày 3", buttons "Đổi ngày đang ở" (navy) and "Dừng khóa" (red outline); small note "Sau đó: Chế độ mặc định · Ngày thường"; gold month headings with rows: "Tháng 1/2027": "Khóa 3 ngày 08/01 → 11/01 · 4 ngày", "Khóa 10 ngày 20/01 → 31/01 · 12 ngày"; "Tháng 2/2027": "Khóa 10 ngày 03/02 → 14/02 · 12 ngày"; each row has edit and delete icons; gold pill "+ Thêm lịch khai giảng".
4. "Chương trình chuông" (☰ at top-left): one short grey line "Mỗi chương trình là cách xếp chuông theo từng ngày của một khóa thiền."; three simple rows, each with a chevron on the right and nothing else to tap: "Khóa 10 ngày" (12 ngày · 9 chuông mỗi ngày, small lock icon + "Khóa thiền"), "Khóa 3 ngày" (4 ngày · 9 chuông mỗi ngày, lock icon + "Khóa thiền"), "Ngày thường" (1 ngày, lặp hằng ngày · 4 chuông, small navy tag "Chế độ mặc định"). Gold pill "+ Tạo chương trình". (Tapping a program opens a plain list of short day rows "Ngày 0 · Ngày đến · 3 chuông · 16:00 – 21:00" … "Ngày 11 · Ngày về"; tapping a day opens that day's bell list; rarely used options such as Khóa thiền, Đặt làm Chế độ mặc định, Đổi tên, Nhân bản, Xóa and copying a day sit behind a ⋮ menu. These sub-screens are not part of the 8 images.)
5. "Sửa chuông" (opened by tapping a bell row; back arrow, a ⋮ icon that opens "Nhân bản" / "Xóa", navy "Lưu" button): small "Ngày 3 · Khóa 10 ngày", large time "18:00", directly under it a full-width outline button "▶ Phát thử chuông này" (the only place in the app where a bell can be test-played), field "Tên chuông", field "Nhạc chuông" (one file by default). An expandable section "Cài đặt mở rộng" (shown open, link "Thu gọn ▴"): gold heading "Kiểu nhạc chuông" with three choices, each with an (i) info icon: "Phát một Nhạc chuông", "Kết hợp nhạc chuông – Phát liên tiếp nhiều phần" (selected), "Nhạc chuông đổi theo ngày – Mỗi ngày một bài, hết thì quay vòng"; gold heading "Các phần, phát theo thứ tự": "Phần 1 · Bài tụng mở đầu · 12:30 · Phát lúc 18:00", "Phần 2 · Đổi theo ngày: Bài thiền 1–22 · hôm nay bài 21 · Kết thúc lúc 19:00", button "+ Thêm phần"; a beige box "Hôm nay sẽ phát: 18:00:00 Bài tụng mở đầu (12:30) / 18:12:30 – 18:14:00 im lặng chờ / 18:14:00 Bài thiền 21 (46:00), xong đúng 19:00:00"; red text button "Xóa chuông" at the bottom.
6. "Nhạc chuông": search field "Tìm nhạc chuông", note "File thêm vào được chép vào app, xóa file gốc trong máy không ảnh hưởng"; gold section heading "Có sẵn trong app" with small grey "4 nhạc chuông · không xóa, không đổi tên", rows "1 tiếng chuông", "3 tiếng chuông", "6 tiếng chuông", "9 tiếng chuông", with lengths "0:12", "0:32", "1:01", "1:30" followed by " · đi kèm app", a small outline tag "Có sẵn" and only a play icon; gold section heading "Đã thêm" with "28 nhạc chuông", rows with display name and "length · file name": "Bài tụng mở đầu 12:30 · tung_mo_dau.mp3", "Bài thiền 01 46:00", "Bài thiền 02 45:10", "Bài nghe khi ngủ 05 30:00", each with play, rename and delete icons; gold pill "+ Thêm file".
7. Explanation bottom sheet over a dimmed screen 5: title "Nhạc chuông đổi theo ngày", text "Mỗi ngày Chuông phát một mục trong danh sách. Sang 0h app tự chuyển sang mục kế tiếp, hết danh sách thì quay lại mục 1.", small table "Ngày 1 → nhạc a + nhạc b / Ngày 2 → nhạc c + nhạc d (hôm nay) / Ngày 3 → nhạc a / Ngày 4 → quay lại Ngày 1", two shorter explanations "Kết hợp nhạc chuông" and "Phát lúc / Kết thúc lúc", navy button "Đã hiểu".
8. "Kiểm tra độ tin cậy": warning line "Còn 3 việc cần làm để chuông kêu đúng giờ. Nếu để vậy, chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu. Mỗi ngày app tự kiểm tra lại, việc nào bị máy tắt đi sẽ báo ở màn Hôm nay."; checklist rows with a green check or red mark and a short reason: "Cho app hiện thông báo" (Để luôn thấy chuông kế tiếp trên thanh thông báo), "Quyền hẹn giờ chuông" (Để chuông kêu đúng giờ, kể cả khi máy đang khóa), "Hiện chuông lên màn hình khóa" (Màn hình tự sáng và có nút Dừng chuông), "Không cho máy tắt app để tiết kiệm pin" (red, "Nếu máy tắt app, chuông có thể kêu trễ hoặc không kêu", button "Cho phép"), "Cho app tự chạy khi bật máy (Xiaomi)" (red, "Xiaomi tắt sẵn mục này. Bấm Mở cài đặt rồi bật lên, nếu không thì sau khi khởi động lại máy chuông sẽ không kêu", button "Mở cài đặt"); "Giờ của máy tự lấy theo mạng" (green check, "Giờ máy đúng thì chuông mới đúng giờ"), "Pin" (red: "Pin còn 22% và chưa cắm sạc. Cần cắm sạc qua đêm để chuông 04:00 không bị lỡ. 20:00 app sẽ nhắc lại."); a beige panel "Thử thật trên máy" with navy button "Thử chuông sau 2 phút"; a white panel "Chạy thử nhanh một ngày" with the text "Phát lần lượt mọi chuông của một ngày, mỗi chuông 5 giây, đúng thứ tự và đúng loa.", a day picker "Ngày 4 · Khóa 10 ngày · 14 chuông" and a navy button "Chạy thử nhanh (khoảng 1 phút 10 giây)".
9. "Lịch sử chuông" (☰ at top-left): grey line "Ghi lại 30 ngày gần nhất: chuông đã kêu, bị lỡ hay bị dừng, phát ra loa nào."; gold date headings "Hôm nay · Thứ Bảy 12/12" and "Thứ Sáu 11/12"; each row has the time, the bell name, a small grey line with the speaker used, and a small status pill at the right: "Đã kêu" (green), "Dừng tay" or "Đã tắt" (beige), "Bị lỡ" (red, with "Máy tắt nguồn 20:10 đến 20:31").
10. "Tạm tắt chuông" bottom sheet over a dimmed screen 1: title "Tạm tắt chuông", text "Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì tự bật lại."; radio rows "1 giờ" (Đến 09:40), "Đến 12:00" (selected, "Bỏ 09:00 Thiền tự do và 11:00 Ăn trưa"), "Hết hôm nay" (Bật lại 04:00 sáng mai), "Chọn giờ…"; buttons "Hủy" (outline) and "Tạm tắt" (navy).

CONSISTENCY RULES: identical status bar, title position, margins (16px), row heights, icon set, fonts and colors on every screen; no screen has a bottom navigation bar; top-level screens show ☰ at the top-left and sub-screens a back arrow; bell rows never carry a play button; light and dark versions of a screen must have the exact same layout. Output each screen as a separate image, named 01-hom-nay-sang.png, 01-hom-nay-toi.png, and so on.
```

Màn bổ sung (13/12/2026, anh dặn tính năng phát sinh thì cứ thêm giao diện mới): dán thêm đoạn này sau đoạn trên để AI vẽ 5 màn J đến N.

```
ADDITIONAL SCREENS (same style, light and dark, app name "Chuông Vipassana"):
J. "Thêm lịch khai giảng": back arrow, title, navy "Lưu" pill; pickers "Chương trình chuông" (Khóa 10 ngày · 12 ngày · Khóa thiền) and "Ngày khai giảng (Ngày 0)" (Thứ Tư 03/02/2027); beige info box "Kết thúc: Chủ Nhật 14/02/2027 (Ngày 11), ngay sau chuông 06:30 Ăn sáng. Sau đó app tự về Chế độ mặc định: Ngày thường."; switch row "Nhắc trước ngày khai giảng" (1 ngày trước, lúc 20:00); small red example box for an overlapping course.
K. "Tạo chương trình": name field "Khóa 3 ngày"; radio "Khóa thiền" / "Chế độ mặc định"; day count stepper (− 5 +, "Ngày 0 đến Ngày 4"); radio "Chương trình trống" / "Sao chép từ chương trình có sẵn" (Khóa 10 ngày); navy "Tạo" pill.
L. Bottom sheet "Đổi ngày đang ở" over the Lịch screen: 4-column grid of buttons Ngày 0 … Ngày 11 (Ngày 4 selected), note on the new end date, password field "Mật khẩu quản trị" (dots), navy button "Đổi sang Ngày 4".
M. Dialog "Dừng Khóa 10 ngày?": text that the remaining bells stop and the app returns to Chế độ mặc định; password field; buttons "Không dừng" (outline) and "Dừng khóa" (red).
N. Phone lock screen (20:00, Thứ Ba 2 tháng 2) with two notifications from "Chuông Vipassana": "Mai khai giảng Khóa 10 ngày" (actions "Kiểm tra độ tin cậy", "Xem lịch") and "Khóa 10 ngày đã kết thúc" at 06:31 (action "Mở app").
```

## Điểm cần anh chốt

Mỗi điểm đã có đề xuất mặc định; anh chỉ cần ghi "đồng ý" hoặc sửa lại. Năm điểm đầu ảnh hưởng nhiều nhất.

| # | Điểm cần chốt | Đã chốt hoặc đề xuất |
| --- | --- | --- |
| 1 | Mục 3 nói đổi khóa đang chạy cần mật khẩu; mục 5 nói chỉ cần xác nhận 2 lần | Anh đã chốt: app có sẵn một mật khẩu mặc định. Muốn đổi thì vào màn Quản trị ẩn: chạm 7 lần vào dòng Phiên bản ở cuối Cài đặt rồi nhập mật khẩu hiện tại, giống cách bật Tùy chọn nhà phát triển của Android. Mật khẩu dùng khi dừng hoặc đổi sang khóa khác, đổi "đang ở ngày mấy", sửa chương trình gốc đã bật Khóa thiền và nhập file sao lưu đè dữ liệu cũ. Sửa chuông của hôm nay và các ngày chưa chạy vẫn xác nhận 2 lần. Chương trình không bật Khóa thiền: sửa tự do |
| 2 | Nhạc chuông đổi theo ngày tính theo ngày lịch hay theo số lần đã phát | Anh đã chốt: chỉ ngày nào chuông thật sự kêu mới tính là qua một bài, và bài đổi lúc 0h. Hôm tắt chuông hoặc máy tắt nguồn cả ngày thì giữ nguyên bài, hôm sau phát tiếp bài đó |
| 3 | Hai chuông trùng giờ, hoặc chuông mới đến khi chuông cũ đang phát | Anh đã đồng ý: app cảnh báo ngay lúc cài. Nếu vẫn trùng thì chuông mới dừng chuông cũ và phát |
| 4 | Hai lịch khai giảng chồng ngày nhau | Anh đã chốt: không cho lưu, báo trùng với khóa nào |
| 5 | Máy anh sẽ dùng (hãng, đời Android) | Anh đã chốt: máy Xiaomi, Oppo, Samsung, Android 8.0 trở lên. Hướng dẫn cài đặt pin cho từng hãng có ở mục Chuông kêu đúng giờ |
| 6 | Máy tắt nguồn lúc đến giờ chuông | Anh đã chốt: không phát bù, ghi "đã lỡ" trong lịch sử |
| 7 | Ngày của khóa đổi lúc mấy giờ | Anh đã chốt: 0h. Chuông 04:00 sáng thuộc ngày mới |
| 8 | Sao lưu, chuyển sang máy khác | Anh đã chốt: rất cần. Có nút Xuất file sao lưu (gồm cả lịch, cài đặt và file âm thanh) và Nhập từ file trên máy khác. Thêm tùy chọn tự sao lưu mỗi ngày lúc 0h vào thư mục anh chọn, giữ 7 bản gần nhất |
| 9 | Quên mật khẩu quản trị | Anh đã chốt: chỉ xóa được bằng cách cài lại app rồi nhập file sao lưu. Không có mật khẩu "cửa sau" |
| 10 | Ngôn ngữ, tên app | Anh đã chốt: chỉ tiếng Việt. Tên "Chuông Vipassana" (anh đổi từ "Chuông Thiền" ngày 13/12/2026), biểu tượng bánh xe Pháp |
| 11 | Âm lượng | Anh đã chốt: luôn phát qua kênh báo thức, kêu cả khi máy để im lặng; có thanh âm lượng riêng trong app. Riêng khi bật chế độ Chỉ phát qua dây cắm / Bluetooth và đang nối thì phát qua kênh âm thanh thường, loa của điện thoại im |
| 12 | Chỉ số bài của Nhạc chuông đổi theo ngày | Anh đã chốt: mỗi Chuông giữ chỉ số riêng; cùng danh sách nhưng ở hai Chuông khác nhau thì chạy độc lập |
| 13 | Đã bật chế độ Chỉ phát qua dây cắm / Bluetooth nhưng tới giờ chuông chưa nối gì | Anh đã chốt: phát ở loa của điện thoại để không mất chuông |
| 14 | Dây cắm hoặc Bluetooth ngắt giữa chừng (rút dây, Bluetooth rớt) | Anh đã chốt: chuyển sang loa của điện thoại phát tiếp |
| 15 | Bật chế độ Chỉ phát qua dây cắm / Bluetooth cho cả app hay từng Chuông | Đề xuất: một công tắc chung trong Cài đặt, áp dụng cho mọi Chuông |

## Chương trình có sẵn "Khoá 10 ngày"

Anh chốt ngày 13/12/2026, lấy từ file sao lưu Smart Alarm (nhóm "Khoá thiền 10 ngày" và "Ngày 0"). Chương trình này sửa, nhân bản, xóa được như chương trình tự tạo. Giờ kêu giữ như app cũ, tên chuông theo thời khóa biểu. Nhạc ghi số tiếng chuông. Dữ liệu đã soạn sẵn để nạp vào app ở giai đoạn 2.

- Ngày 0 (7 chuông): 05:00 Dậy (9), 05:20 Thiền chung 5:30 (9), 07:00 Ăn sáng (3), 11:30 Ăn trưa (3), 17:30 Ăn tối (3), 18:45 Họp định hướng 19:00 (3), 19:45 Lên thiền đường 20:00 (3).
- Ngày 1 đến 3 và 5 đến 9 (14 chuông): 04:00 Dậy (9), 04:20 Thiền 4:30 (9), 06:30 Ăn sáng (3), 07:50 Thiền chung 8:00 (9), 09:05 Thiền 9:00 (3), 11:00 Ăn trưa (3), 12:50 Thiền 13:00 (9), 14:15 Thiền 14:30 (1), 14:20 Thiền chung 14:30 (3), 15:55 Thiền 15:30 (3), 17:00 Ăn tối (3), 17:50 Thiền chung 18:00 (6), 19:05 Pháp thoại 19:00 (3), 21:00 Thiền ngắn cuối ngày 20:15 (3).
- Ngày 4 Vipassana (13 chuông): như trên, chuông 14:15 đổi thành 13:40 "Thiền 14:00" (1), chuông 14:20 đổi thành 13:50 "Thiền chung Vipassana 14:00" (3), bỏ chuông 15:55.
- Ngày 10 (9 chuông): 04:00, 04:20, 06:30 Ăn sáng, 07:50 Thiền chung, 11:00 Ăn trưa, 14:20 Thiền chung, 17:00 Ăn tối, 17:50 Thiền chung, 19:05 Pháp thoại.
- Ngày 11 (3 chuông): 04:00 Dậy, 04:20, 06:30 Ăn sáng. Ngay sau chuông 06:30, khóa kết thúc và app tự về Chế độ mặc định, nên các chuông mặc định còn lại trong ngày hôm đó vẫn kêu.

## Đối chiếu tính năng với bản 0.1.4

Bảng dưới gom mọi tính năng trong doc đề xuất, trong mockup và các chốt mới đến 13/12/2026, rồi so với mã bản 0.1.4 (em đọc mã thật, không đoán). "Có" là đã làm, "Một phần" là làm được một đoạn, "Chưa" là chưa có dòng mã nào. Cột GĐ là giai đoạn sẽ làm.

| # | Tính năng | Bản 0.1.4 | GĐ |
| --- | --- | --- | --- |
| 1 | Hẹn giờ kiểu báo thức, kêu khi máy ngủ, sau khi khởi động lại hoặc đổi giờ | Có | 1 |
| 2 | Chỉ phát qua dây cắm / Bluetooth, loa điện thoại im | Có | 1 |
| 3 | Chưa nối thì kêu ở loa điện thoại; ngắt giữa chừng thì chuyển loa phát tiếp | Có | 1 |
| 4 | Phát 1 giây im để đánh thức loa Bluetooth | Có | 1 |
| 5 | Dòng "loa sẽ phát", chữ đỏ khi mất kết nối | Có | 1 |
| 6 | Kênh báo thức, thanh âm lượng riêng trong app | Có | 1 |
| 7 | Nhạc dự phòng khi file hỏng hoặc mất | Có | 1 |
| 8 | Chuông mới đến khi chuông cũ đang kêu thì thay chuông cũ | Có | 1 |
| 9 | Máy tắt nguồn thì không phát bù, ghi "đã lỡ" kèm lý do | Có | 1 |
| 10 | Lịch sử chuông 30 ngày | Có | 1 |
| 11 | Màn Kiểm tra độ tin cậy: từng quyền, tự khởi động theo hãng, thử chuông sau 2 phút | Có | 1 |
| 12 | Tự kiểm tra quyền mỗi ngày, báo khi có quyền bị tắt | Có | 1 |
| 13 | Màn Hôm nay: danh sách chuông, Chuông kế tiếp, dải cảnh báo quyền | Có | 1 |
| 14 | Thêm, sửa, nhân bản, xóa chuông; xóa có hỏi lại | Có | 1 |
| 15 | Màn sửa chuông: giờ, tên, nhạc, Phát thử (nơi duy nhất), bật/tắt, ⋮ nhân bản/xóa | Có | 1 |
| 16 | 4 nhạc có sẵn, không đổi tên, không xóa | Có | 1 |
| 17 | Thêm file nhạc, đổi tên, xóa; xóa nhạc đang dùng thì chuông về "1 tiếng chuông" | Có | 1 |
| 18 | Giao diện theo máy / sáng / tối | Có | 1 |
| 19 | Biểu tượng bánh xe Pháp | Có (bản tạm) | 4 |
| 20 | Tên app "Chuông Vipassana" | Có từ bản dựng sau | 1 |
| 21 | Màn chuông đang kêu | Một phần: có giờ, tên, loa, nút Dừng; thiếu bánh xe Pháp, thời gian đã phát | 4 |
| 22 | Thông báo cố định trên thanh trạng thái | Một phần: có Chuông kế tiếp, thiếu "Ngày 3 · Khóa 10 ngày" | 2 |
| 23 | Nhân bản chuông | Một phần: đã cộng 30 phút, chưa cảnh báo trùng giờ khi Lưu | 2 |
| 24 | Giờ tự động theo mạng | Một phần: có trong màn Kiểm tra, chưa có dải cảnh báo ở Hôm nay | 3 |
| 25 | Màu và bố cục theo mockup | Một phần: đã dùng màu navy và vàng đồng, bố cục còn đơn giản | 4 |
| 26 | Phiên bản ở cuối Cài đặt | Một phần: có dòng, chưa chạm 7 lần mở Quản trị | 2 |
| 27 | Chương trình chuông: danh sách, tạo, đổi tên, nhân bản, xóa | Chưa | 2 |
| 28 | Ngày trong chương trình: tên ngày, thêm, sao chép sang nhiều ngày, xóa | Chưa | 2 |
| 29 | Nhãn Khóa thiền và Chế độ mặc định | Chưa | 2 |
| 30 | Chương trình có sẵn "Khoá 10 ngày" | Chưa (dữ liệu đã soạn xong) | 2 |
| 31 | Lịch khai giảng: Sắp tới / Đã qua, thêm, sửa, xóa, không cho chồng ngày | Chưa | 2 |
| 32 | Khóa đang diễn ra: đổi ngày đang ở, dừng khóa, hết khóa tự về mặc định | Chưa | 2 |
| 33 | Màn Hôm nay: tiêu đề "Ngày 3 · Khóa 10 ngày", ‹ › xem ngày khác | Chưa | 2 |
| 34 | Hỏi lưu riêng khóa đang chạy hay cả chương trình gốc (mặc định: chỉ hôm nay hay mọi ngày) | Chưa | 2 |
| 35 | Xác nhận lần 2 khi sửa chuông lúc khóa đang chạy | Chưa | 2 |
| 36 | Mật khẩu quản trị, màn Quản trị ẩn | Chưa | 2 |
| 37 | Nhắc trước ngày khai giảng | Chưa | 2 |
| 38 | Cài đặt mở rộng: Kết thúc lúc | Chưa | 3 |
| 39 | Kết hợp nhạc chuông, giờ từng phần | Chưa | 3 |
| 40 | Nhạc chuông đổi theo ngày | Chưa | 3 |
| 41 | Bảng "Hôm nay sẽ phát", chỉnh tay mục hôm nay | Chưa | 3 |
| 42 | Các phần chồng giờ thì báo đỏ, khóa nút Lưu | Chưa | 3 |
| 43 | Bảng giải thích (i) | Chưa | 3 |
| 44 | Tạm tắt chuông (1 giờ, đến 12:00, hết hôm nay, chọn giờ) và dải "Đang tạm tắt" | Chưa | 3 |
| 45 | Chạy thử nhanh một ngày | Chưa | 3 |
| 46 | Dòng Pin và nhắc cắm sạc | Chưa | 3 |
| 47 | Sao lưu: xuất, nhập, tự sao lưu 0h giữ 7 bản | Chưa | 3 |
| 48 | Phát thử và độ dài bài trong màn Nhạc chuông | Chưa | 3 |
| 49 | Khóa ký cố định (cài đè, không phải gỡ app) | Chưa, chờ anh thêm 4 secret | 1 |

Tổng: 20 có, 6 một phần, 23 chưa có. Phần đã có là toàn bộ lõi chuông kêu đúng giờ; phần chưa có gần như trọn bộ khóa thiền (giai đoạn 2) và cài đặt mở rộng (giai đoạn 3). Vì thế bản 0.1.4 mới giống một app báo thức một danh sách chuông mỗi ngày.

Chỗ mockup và doc vênh nhau (em đề xuất theo cột bên phải):

| Chỗ | Mockup | Đề xuất |
| --- | --- | --- |
| Chạm một chuông ở Hôm nay | Bảng chạm có nút Phát thử | Bỏ, vì anh đã chốt chỉ phát thử trong màn sửa |
| Âm lượng trong Cài đặt | Hai chỗ (70% và "Kênh báo thức 80%") | Một thanh duy nhất |
| Ô tìm nhạc ở màn Nhạc chuông | Có | Doc không nhắc; làm ở giai đoạn 4 nếu anh muốn |
| Phiên bản | Ghi 1.0.0 | Chỉ là hình minh họa, app ghi số thật |
| Thêm lịch khai giảng, Tạo chương trình, thông báo nhắc khai giảng | Chưa vẽ | Vẽ thêm trước khi làm giai đoạn 2 |

Ngày 13/12/2026 em đã vẽ thêm vào mockup 5 màn còn thiếu cho Khóa thiền, mỗi màn có bản sáng và tối: J. Thêm lịch khai giảng, K. Tạo chương trình, L. Đổi ngày đang ở, M. Dừng khóa, N. Thông báo nhắc khai giảng và kết thúc khóa. Từ nay tính năng nào phát sinh mà mockup chưa có thì vẽ màn mới để anh xem trước rồi mới làm mã.

## Kế hoạch làm APK

Làm theo 4 giai đoạn, mỗi giai đoạn ra một file APK để anh cài thử trên máy thật trước khi làm tiếp. Giai đoạn 1 làm phần khó nhất trước: chuông kêu đúng giờ.

1. **Lõi chuông:** ưu tiên số 1 là chế độ Chỉ phát qua dây cắm / Bluetooth. Bản APK thử đầu tiên phải cho anh thấy trên máy anh: chuông ra bộ khuếch đại qua dây cắm và qua Bluetooth, loa của điện thoại im. Kèm luôn dòng loa sẽ phát, cảnh báo mất kết nối, nhạc dự phòng khi file hỏng, kiểm tra quyền mỗi ngày và Lịch sử chuông. Kèm theo: thêm Nhạc chuông, tạo Chuông 1 bài, chạy ngầm, thông báo cố định, toàn màn hình, tự chạy lại sau khởi động, màn hình Kiểm tra độ tin cậy. Anh thử 2–3 ngày, kể cả để qua đêm và khởi động lại máy.
2. **Khóa thiền:** Chương trình chuông, Tên ngày, sao chép ngày, Lịch khai giảng, Khóa đang diễn ra, Chế độ mặc định, mật khẩu và xác nhận 2 lần, cập nhật chương trình gốc, thêm, sửa, nhân bản, xóa chuông ở màn Hôm nay, nhắc trước ngày khai giảng.
3. **Cài đặt mở rộng:** Kết thúc lúc, Kết hợp nhạc chuông, Nhạc chuông đổi theo ngày, bảng "Hôm nay sẽ phát", sao lưu và nhập lại, Tạm tắt chuông, Chạy thử nhanh một ngày, nhắc cắm sạc, cảnh báo giờ tự động.
4. **Hoàn thiện:** giao diện theo mockup đã duyệt, biểu tượng app, bản chính thức.

**Cách anh nhận và cài:** Claude dựng mỗi bản APK trên GitHub; file có ở trang phát hành của kho và được lưu cả vào thư mục OneDrive "APK app chuông" (anh đã chốt). Anh tải về điện thoại, bấm mở, cho phép "Cài ứng dụng không rõ nguồn gốc" một lần, rồi cài. Bản sau cài đè lên bản trước, giữ nguyên dữ liệu, với điều kiện mọi bản đều ký bằng cùng một khóa ký. Khóa ký cố định do anh tự tạo và tự thêm vào 4 secret của kho: SIGNING\_KEYSTORE\_BASE64, SIGNING\_STORE\_PASSWORD, SIGNING\_KEY\_ALIAS, SIGNING\_KEY\_PASSWORD. Quy trình dựng chỉ ký bằng khóa này khi có đủ cả 4; thiếu thì ký bằng khóa tạm và mỗi bản mới phải gỡ app cũ. Anh cất một bản sao khóa ở chỗ riêng; mất khóa thì bản sau phải gỡ app cũ mới cài được.

**Cách thử chuông:**

- Nối bộ khuếch đại bằng dây cắm, rồi bằng Bluetooth, bật chế độ Chỉ phát qua dây cắm / Bluetooth, tắt màn hình và chờ chuông: chuông phải ra bộ khuếch đại, loa điện thoại im. Thử cả rút dây và tắt Bluetooth giữa lúc chuông kêu.
- Bấm "Thử chuông sau 2 phút", tắt màn hình, đặt máy xuống.
- Cài một chuông lúc nửa đêm, khởi động lại máy rồi để máy khóa màn hình.
- Bật chế độ tiết kiệm pin và chế độ im lặng, xem chuông còn kêu không.
- Để máy qua đêm không cắm sạc, sáng hôm sau xem chuông 04:00.

**Môi trường làm APK (đã kiểm tra 12/12/2026):** máy làm việc của Claude có sẵn Java 21 và Gradle 8.14, tải được thư viện từ Maven Central. Nhưng máy chủ tải bộ công cụ Android và thư viện Android của Google (dl.google.com) đang bị chặn trong cài đặt mạng, nên hiện chưa dựng được APK ở đây. Có 3 cách mở (anh đã chọn cách 2, dựng trên GitHub từ bản 0.1.2):

1. Anh cho phép máy chủ dl.google.com và maven.google.com trong cài đặt mạng của môi trường Claude. Đây là cách gọn nhất.
2. Dựng APK tự động trên GitHub (GitHub Actions) trong một kho riêng của anh. Không cài gì lên máy anh.
3. Nhờ Claude Desktop trên máy Windows của anh cài Android Studio và dựng. Cách này cài phần mềm nặng lên máy, chỉ làm khi anh đồng ý.

Mã viết bằng Kotlin, giao diện Jetpack Compose (bộ công cụ chính thức của Android), dữ liệu lưu trong máy, không cần Internet và không gửi dữ liệu đi đâu.
