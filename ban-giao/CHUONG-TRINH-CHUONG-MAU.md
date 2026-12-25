# Vipassana Bell: thời khóa biểu, nguyên lý đặt chuông và chương trình chuông mẫu

> **Đây là tài liệu đề xuất.** Chưa có gì trong code app hay code Worker bị sửa theo tài liệu này. Trên Cloudflare chỉ thêm bài Open GS đã mã hóa (mục 7.2). Người hoặc AI viết code app đọc, đối chiếu với code hiện tại rồi tự quyết định làm phần nào và làm thế nào. Nhận xét về code dựa trên nhánh `ban-1.4`, commit `e1f81d3`.

Tài liệu cho người và AI lập trình app Vipassana Bell. Đọc mục 1 và 2 trước, sau đó lấy dữ liệu ở mục 6. **Khóa 10 ngày là khóa chính và dùng nhiều nhất**, nên các nút chọn nhanh ở mục 7.1 cần làm trước. Bảng chuông ở mục 4 và JSON ở mục 6 sinh từ cùng một nguồn. Nếu sửa thì sửa cả hai.

**Nguồn, xếp theo mức tin cậy khi có chỗ khác nhau:**

1. File "Hướng dẫn đặt chuông" của trung tâm: có giờ chuông cho khóa 10 ngày, Ngày -1, Ngày 0 và ngày không có khóa.
2. Thời khóa biểu từng khóa của trung tâm.
3. Bản sao lưu của một app báo thức cũ (Smart Alarm, 2023). **Đây không phải dữ liệu của Vipassana Bell**, chỉ dùng để học hai thứ mà nguồn 1 không ghi: số tiếng chuông, và cách phát nhạc thiền chung.

Ký hiệu độ chắc chắn dùng trong mục 4:

- **[TT]**: giờ lấy nguyên từ hướng dẫn đặt chuông của trung tâm.
- **[SUY]**: trung tâm chưa có bảng chuông cho khóa này. Giờ được suy từ thời khóa biểu theo nguyên lý ở mục 1, cần người phụ trách duyệt.

---

## 1. Nguyên lý

### 1.1. Giờ chuông khác giờ thiền

Chuông gọi người đến, nên phải kêu **trước** giờ bắt đầu. Thời khóa biểu ghi 8:00 thì chuông kêu 7:50. Tên chuông ghi giờ của hoạt động, ô giờ ghi giờ kêu.

Mỗi lần chuyển hoạt động có ba khoảng:

```
hết thời trước ──(giải lao)── CHUÔNG ──(đi vào, ổn định chỗ ngồi)── bắt đầu thời sau
```

| Tình huống | Chuông kêu | Ví dụ |
|---|---|---|
| Thiền sinh ở phòng, vừa ăn hoặc nghỉ dài | Trước giờ thiền **10 phút** | 7:50 cho 8:00; 12:50 cho 13:00; 17:50 cho 18:00 |
| Tối Ngày 0, thiền sinh mới, phải xếp chỗ | Trước **15 phút** | 19:45 cho 20:00 |
| Vừa xong thiền chung, thời sau nối ngay | Sau khi hết **5 phút** (đó là giờ giải lao) | Hết 9:00, chuông 9:05; hết 15:30, chuông 15:35; hết 19:00, chuông 19:05 |
| Giải lao 10 phút ghi rõ trong thời khóa biểu | Trước giờ thiền **5 phút** | Nghỉ 14:00–14:10, chuông 14:05 |
| Bữa ăn | **Đúng giờ** ăn | 6:30, 11:00, 17:00 |
| Thức dậy | Đúng giờ dậy, rồi chuông thứ hai sau **20 phút** | 4:00 dậy, 4:20 gọi lên thiền 4:30 |

Buổi tối là chỗ dễ hiểu nhầm nhất. Thiền chung hết lúc 19:00, nhưng 19:00 **không phải** giờ bắt đầu pháp thoại:

| Giờ | Việc |
|---|---|
| 18:00–19:00 | Thiền chung |
| 19:00–19:05 | Thiền sinh ra giải lao |
| **19:05** | **Chuông** gọi vào |
| 19:05–19:10 | Đi vào, ổn định chỗ ngồi |
| khoảng 19:10 | Pháp thoại bắt đầu |
| 19:10 + độ dài pháp thoại | Hết pháp thoại, ra giải lao 5 phút |
| **sau 5 phút** | **Chuông** thiền ngắn cuối ngày |
| 5 phút tiếp | Vào chỗ, bắt đầu thiền |

Chuông 9:05 và 15:35 cũng theo cách này. Thời khóa biểu khóa 10 ngày ghi pháp thoại 19:00 là ghi gọn; thời khóa biểu khóa 3 ngày ghi thẳng 19:10.

### 1.2. Số tiếng chuông

App có 4 nhạc chuông. Số tiếng tùy vào việc người nghe đang ngủ, ở xa, hay đang ở gần và đã tỉnh.

| Số tiếng | Dài trong app | Khi nào dùng | Chuông |
|---|---|---|---|
| **9** | 1:30 | Cần đánh thức hoặc gọi từ xa: thiền sinh đang ngủ, nghỉ trong phòng, sau quãng nghỉ dài | Dậy 4:00/5:00; gọi lần hai 4:20/5:20; 7:50; 12:50 |
| **6** | 1:01 | Gọi tập trung khi mọi người đã tỉnh nhưng ở rải rác | 17:50, sau bữa chiều |
| **3** | 0:32 | Báo ăn, báo hết giải lao, báo chuyển thời. Người nghe ở quanh thiền đường | 6:30, 9:05, 11:00, 14:20, 15:35, 17:00, 19:05, thiền ngắn cuối ngày |
| **1** | 0:12 | Báo nhẹ, không làm giật mình người đang ngồi thiền | 14:10, báo sắp đến thiền chung |

Quy tắc chọn nhanh: **có thể đang ngủ thì 9; đã tỉnh nhưng ở xa thì 6; ở gần thì 3; đang ngồi thiền thì 1.**

Buổi sáng luôn có hai chuông 9 tiếng cách nhau 20 phút. Chuông đầu để dậy, chuông sau để gọi người ngủ lại và nhắc lên thiền đường. Không bỏ chuông nào.

### 1.3. Nhạc thiền đường là chương trình riêng, trên máy riêng

Có hai máy, mỗi máy cài app và chạy chương trình của mình:

| | Máy chuông | Máy thiền đường |
|---|---|---|
| Nối với | Loa chuông của trung tâm | Loa trong thiền đường |
| Phát | Chuông; khóa 10 ngày có thêm Doha, tắt được (mục 1.6) | **Chỉ** nhạc thiền, không có chuông |
| Ngày không có khóa | "Ngày không có khóa thiền" | "Nhạc thiền đường" |
| Trong khóa 10 ngày | "Khóa 10 ngày" | "Nhạc thiền đường: khóa 10 ngày" |

Không gộp nhạc thiền vào chương trình chuông. Người ở ngoài nghe chuông gọi từ máy chuông lúc 13:20; đến 13:30 máy thiền đường phát bản thiền.

**Nhạc thiền chung trưa và tối:** mỗi ngày **một bài** (62–65 phút), hôm sau tự sang bài kế tiếp, hết danh sách thì quay lại đầu. Danh sách trưa (A) và tối (B) gồm cùng 5 bài nhưng lệch nhau, để trong ngày không nghe trùng bài.

**Buổi sáng 5:30–6:35** là một mục gồm hai phần:

| Phần | Bài | Giờ |
|---|---|---|
| 1 | Mở đầu thiền chung (Open GS), khoảng 5 phút | **Bắt đầu** 5:30 |
| | Im lặng, ngồi thiền | |
| 2 | Chanting, mỗi ngày tự đổi một bài trong 11 bài | **Kết thúc đúng 6:35** |

Mỗi bài chanting dài khác nhau, nên cố định giờ **kết thúc** chứ không cố định giờ bắt đầu. App tự lùi giờ bắt đầu theo độ dài bài:

| Bài | Dài | Tự bắt đầu lúc | Kết thúc |
|---|---|---|---|
| D1 Atanatiya Sutta | 33:21 | 6:01:39 | 6:35 |
| D2 Ratana Sutta | 30:02 | 6:04:58 | 6:35 |
| D3 Karaniya Metta Sutta | 30:22 | 6:04:38 | 6:35 |
| D4 Jayamangala Atthagatha | 32:48 | 6:02:12 | 6:35 |
| D5 Tikapatthana | 40:27 | 5:54:33 | 6:35 |
| D6 Paticcasamuppada | 32:32 | 6:02:28 | 6:35 |
| D7 Bojjhanga Paritta | 33:00 | 6:02:00 | 6:35 |
| D8 Mittanisamsa | 32:49 | 6:02:11 | 6:35 |
| D9 Mangala Sutta | 30:07 | 6:04:53 | 6:35 |
| D10 Metta Bhavana | 35:17 | 5:59:43 | 6:35 |
| D11 Homage | 18:01 | 6:16:59 | 6:35 |

Tính năng này **đã có** trong app: phần sau chọn "Kết thúc lúc…" (`Part.END`) cùng "Đổi theo ngày" (`rotate`). Không cần viết mới. App cũ bật chanting cố định lúc 5:40 nên giờ kết thúc mỗi ngày một khác; mẫu này thay cách đó.

**Trong khóa**, thiền chung do thiền sư điều hành ở thiền đường, nên máy thiền đường im lặng. Máy chỉ phát ở Ngày -1, Ngày 0 và tối ngày về, khi có chuông gọi thiền chung dành cho người phục vụ (mục 4.1b).

### 1.4. Chuông thiền ngắn cuối ngày: tính theo độ dài pháp thoại

Sau pháp thoại tối còn một thời thiền ngắn đến 21:00. Pháp thoại mỗi ngày dài khác nhau nên chuông này **mỗi ngày một giờ, tính từ độ dài pháp thoại của đúng ngày đó. Không đặt một giờ cố định cho mọi ngày.**

```
giờ chuông = 19:10 + độ dài pháp thoại + 5 phút giải lao   (làm tròn LÊN phút)
```

- 19:10 = hết thiền chung 19:00 + 5 phút giải lao + 5 phút vào chỗ, ổn định (xem bảng ở mục 1.1).
- Làm tròn lên, vì chuông kêu lúc pháp thoại chưa xong thì tệ hơn kêu muộn một phút.
- Thiền ngắn bắt đầu khoảng 5 phút sau chuông. Tên chuông ghi giờ này.

**Khóa 10 ngày:**

| Ngày | Dài (file bản 2012) | Hết pháp thoại | **Chuông** | Dài (album đã phát hành) | Chuông nếu dùng bản album |
|---|---|---|---|---|---|
| 1 | 71:55 | 20:21 | **20:27** | 65:58 | 20:21 |
| 2 | 72:10 | 20:22 | **20:28** | 66:32 | 20:22 |
| 3 | 70:02 | 20:20 | **20:26** | 62:43 | 20:18 |
| 4 | 66:43 | 20:16 | **20:22** | 67:48 | 20:23 |
| 5 | 74:07 | 20:24 | **20:30** | 73:36 | 20:29 |
| 6 | 70:50 | 20:20 | **20:26** | 62:47 | 20:18 |
| 7 | 75:51 | 20:25 | **20:31** | 65:09 | 20:21 |
| 8 | 71:06 | 20:21 | **20:27** | 65:55 | 20:21 |
| 9 | 76:51 | 20:26 | **20:32** | 67:28 | 20:23 |
| 10 | 79:26 | 20:29 | không có | 69:04 | không có |

Cách cũ đặt 20:30 cho mọi ngày là sai: có ngày chuông kêu khi pháp thoại chưa xong, có ngày thiền sinh phải chờ.

**Khóa 3 ngày (cả khóa tự tu):**

| Ngày | Bản tiếng Việt 9/2020 (mẫu dùng) | **Chuông** | Bản tiếng Việt 6/2020 | Chuông | Bản tiếng Anh | Chuông |
|---|---|---|---|---|---|---|
| 1 | 50:09 | **20:06** | 58:40 | 20:14 | 60:26 | 20:16 |
| 2 | 41:07 | **19:57** | 50:27 | 20:06 | 49:32 | 20:05 |
| 3 | 60:27 | không có | 73:02 | không có | 64:52 | không có |

Thời khóa biểu khóa 3 ngày ghi pháp thoại đến 20:30, nhưng các file đều ngắn hơn. Chuông theo độ dài file, không theo dòng này.

**Khóa Satipatthana:**

| Ngày | Dài | Hết pháp thoại | Chuông | Còn lại đến 21:00 |
|---|---|---|---|---|
| 1 | 57:14 | 20:07 | **20:13** | 47 phút |
| 2 | 61:23 | 20:11 | **20:17** | 43 phút |
| 3 | 80:02 | 20:30 | **20:36** | 24 phút |
| 4 | 60:20 | 20:10 | **20:16** | 44 phút |
| 5 | 74:50 | 20:24 | **20:30** | 30 phút |
| 6 | 94:21 | 20:44 | **20:50** | 10 phút |
| 7 | 99:16 | 20:49 | **20:55** | 5 phút |

**Độ dài lấy ở đâu.** Các file pháp thoại quá lớn nên chưa mở ra đo được. Số ở trên tính từ dung lượng file và tốc độ mã hóa:

| Khóa | Tốc độ mã hóa | Căn cứ |
|---|---|---|
| 10 ngày | 64 kbps (Ngày 1: 128) | Suy ra khi so với độ dài album đã phát hành. Chưa đo file nào của bộ này |
| 3 ngày | 128 kbps | Suy từ bộ khóa 1 ngày: 5 bài đều đúng 128 kbps. Chưa đo file nào của bộ 3 ngày |
| Satipatthana | 64 kbps | Đã đo một file cùng bộ (Ngày 9), đúng 64 kbps |

Tốc độ đúng thì sai số dưới 1 phút. Tốc độ sai thì lệch rất nhiều, nên **phải mở file trung tâm thật sự phát, xem độ dài rồi thay số trước khi dùng**. Phát bản khác, hoặc phát lần lượt hai thứ tiếng, thì tính lại theo công thức.

Pháp thoại Satipatthana Ngày 6 và Ngày 7 rất dài, gần như không còn thời thiền ngắn. Xem câu hỏi 3 ở mục 5.

### 1.5. Khi nào chuông phải đổi

- **Ngày Vipassana** (Ngày 4 khóa 10 ngày): thiền chung chiều dời từ 14:30–15:30 sang 14:00–15:00. Các chuông 14:10, 14:20, 15:35 thành 13:40, 13:50, 15:07.
- **Ngày 1 khóa 10 ngày**: có thể đổi giống Ngày 4 nếu chỉ có một thiền sư phụ trách. Phải hỏi thiền sư. Mẫu để giờ thường, đổi bằng nút chọn nhanh (mục 7.1).
- **Ngày Metta** (Ngày 10): tắt 14:10; 15:35 thành 15:50 (họp cuối khóa 16:00); không có thiền ngắn cuối ngày.
- **Ngày về** (Ngày 11): sau chuông ăn sáng 6:30 chuyển sang chuông ngày thường (cách làm ở mục 2.1).
- **Chuông ăn**: trung tâm chỉ báo khi bài tụng trên thiền đường đã xong và bếp đã sẵn sàng. App kêu theo giờ cố định, nên người trực dùng "Dời giờ các chuông còn lại" khi cần.

### 1.6. Doha sau chuông ăn sáng (khóa 10 ngày, mặc định bật, tắt được)

- Chuông ăn sáng 6:30 kêu xong lúc 6:30:32. Khoảng 3 phút sau, lúc **6:34**, phát Doha.
- Ngày 1 đến Ngày 11, mỗi ngày đúng bài của ngày đó (Doha D1 cho Ngày 1, …, D11 cho Ngày 11). Bài dài nhất 48:15, hết lúc 7:22, không chạm chuông 7:50.
- Doha là **phần 2 của chuông ăn sáng**, không phải một chuông riêng. Bếp chậm, người trực dời chuông ăn 10 phút thì Doha tự dời theo. Nếu tách thành chuông riêng, Doha sẽ kêu trước cả chuông ăn.
- **Mặc định có phát.** Khóa nào không cần thì tắt bằng một nút (mục 7.1); tắt rồi thì chuông 6:30 chỉ còn 3 tiếng.
- App chỉ có một mức âm lượng chung cho cả máy, nên Doha to bằng chuông. App cũ để chanting nhỏ bằng nửa chuông. Cần nghe thử tại chỗ.

---

## 2. Quy tắc của app mà chương trình mẫu phải theo

Đọc từ mã nguồn nhánh `ban-1.4`:

| Quy tắc | Hệ quả cho chương trình mẫu |
|---|---|
| Không cho hai chuông cùng phút trong một ngày | Đã kiểm, không có cặp nào trùng |
| Hai chuông chồng giờ phát thì chuông sau **cắt** chuông trước | Đã kiểm bằng độ dài bài dài nhất, kể cả khi bật Doha và khi đổi giờ Ngày 1 |
| Mỗi máy chỉ có **một** Chế độ mặc định | Nhạc thiền đường phải chạy trên **máy khác** với máy chuông, đúng như cách dùng ở mục 1.3 |
| Ngày thuộc khóa thì **cả ngày** thuộc khóa, Chế độ mặc định chạy lại từ sáng hôm sau (`Plan.of`) | Xem mục 2.1 |
| Hai khóa nối nhau chung một ngày chỉ xếp được khi **mọi** chuông của khóa trước xong trước chuông đầu của khóa sau (`Courses.fit`) | Ngày 11 chỉ có chuông đến 6:30, không thêm chuông chiều. Khóa 1 ngày tổ chức vào Ngày 11 dùng bản "nối Ngày 11", chuông đầu 8:50 |
| `startIndex`: vị trí của Ngày 0 trong danh sách | Khóa có Ngày -1 thì `startIndex = 1` |
| `Program.dayGroups` tự gom ngày có chuông giống nhau | Vì chuông thiền ngắn khác nhau, các ngày 1–9 sẽ **không gom được** thành một kiểu ngày như trước |

### 2.1. Ngày 11 và chuông ngày thường

Hướng dẫn của trung tâm: sau chuông ăn sáng Ngày 11 thì chuyển sang chuông ngày thường. App hiện chưa tự làm việc này. Sau 6:30 Ngày 11, máy im đến sáng hôm sau.

- **Cách dùng ngay**: nếu không có khóa 1 ngày nối vào, người trực bấm **Dừng khóa** sau khoảng 7:30. Chuông ngày thường chạy tiếp từ phút sau đó. Không bấm trước 7:00, vì chuông "Ăn sáng 7:00" của ngày thường sẽ kêu thừa. Máy thiền đường cũng làm vậy.
- **Không** thêm sẵn chuông chiều vào Ngày 11, vì sẽ không xếp được khóa 1 ngày vào ngày đó.
- **Cách lâu dài**: đề xuất 7.3.

### 2.2. Khác với chương trình đang có trong `Seed.kt`

`Seed.kt` đang lấy giờ từ app cũ năm 2023. Mẫu này lấy theo hướng dẫn của trung tâm:

| Chỗ khác | `Seed.kt` | Mẫu này |
|---|---|---|
| Báo sắp thiền chung chiều | 14:15 | 14:10 |
| Sau thiền chung chiều | 15:55 | 15:35 |
| Thiền ngắn cuối ngày | 21:00 mọi ngày | 20:22–20:32 theo từng ngày |
| Ngày 4, sau thiền chung 14:00 | không có | 15:07 |
| Ngày 10 | không có 9:05, 12:50, 15:50 | có |
| Ngày 0, ăn tối | 17:30 | 17:00 |
| Ngày 0, họp định hướng | 18:45 | 18:50 |
| Ngày -1 | không có | có |
| Doha sau ăn sáng, khóa 10 ngày | không có | có, tắt được |
| Nhạc thiền đường | không có | hai chương trình riêng |

### 2.3. Mẫu là chương trình thường, sửa được mọi phần

Các mẫu chỉ là **giá trị ban đầu**. Sau khi tạo, chúng là chương trình bình thường như chương trình người dùng tự làm:

- Đổi được tên, giờ, nhạc, nhãn ngày; thêm, bớt ngày; xóa cả chương trình; đặt chương trình khác làm Chế độ mặc định.
- Không viết cứng giờ hay tên vào chỗ khác trong app. Phần nào cần nhận ra chuông của mẫu (ví dụ nút chọn nhanh ở mục 7.1) phải chịu được việc chuông đã bị sửa hoặc xóa.
- Cập nhật app không ghi đè chương trình đang có trên máy.
- Mẫu khóa thiền có sẵn hiện được bật "Bảo vệ bằng mật khẩu" khi cài mới. Vẫn sửa được, và tắt được công tắc này.

### 2.4. Tên có bản dịch

App đổi ngôn ngữ thì mọi tên trong mẫu phải đổi theo. Hiện app mới dịch tên hai chương trình có sẵn, ba nhãn ngày và bốn nhạc chuông. **Tên chuông chưa được dịch**: chọn English thì vẫn hiện "Dậy 4:00".

**Tên chương trình**

| Tiếng Việt | Tiếng Anh |
|---|---|
| Ngày không có khóa thiền | Between courses |
| Khóa 10 ngày | 10-day course |
| Khóa 3 ngày | 3-day course |
| Khóa 3 ngày tự tu | 3-day self-course |
| Khóa 1 ngày | 1-day course |
| Khóa 1 ngày (nối Ngày 11) | 1-day course (on Day 11) |
| Khóa Satipatthana | Satipatthana course |
| Khóa thiền trẻ em 1 ngày | 1-day children's course |
| Nhạc thiền đường | Meditation hall audio |
| Nhạc thiền đường: khóa 10 ngày | Meditation hall audio: 10-day course |
| Nhạc thiền đường: khóa 3 ngày | Meditation hall audio: 3-day course |
| Nhạc thiền đường: khóa Satipatthana | Meditation hall audio: Satipatthana course |
| Nhạc thiền đường: khóa 1 ngày, trẻ em | Meditation hall audio: 1-day and children's courses |
| Nhạc thiền đường: khóa 1 ngày (nối Ngày 11) | Meditation hall audio: 1-day course (on Day 11) |

**Nhãn ngày** (`Ngày 3` thành `Day 3` thì app đã tự làm)

| Tiếng Việt | Tiếng Anh |
|---|---|
| Chuẩn bị | Preparation |
| Ngày đến | Arrival day |
| Ngày về | Last day |
| Metta, ngày về | Metta, last day |
| Metta | Metta |
| Vipassana | Vipassana |

**Không dùng "Departure day".** App đang có chữ này ở `Db.kt:98` (bản dịch của "Ngày về"), đổi thành "Last day" cho khớp với hướng dẫn tiếng Anh trong app.

**Tên chuông** (phần giờ ở cuối giữ nguyên: "Thiền chung 14:30" thành "Group sitting 14:30")

| Tiếng Việt | Tiếng Anh |
|---|---|
| Dậy | Wake up |
| Hướng dẫn Vipassana | Vipassana instructions |
| Họp cuối khóa | Closing meeting |
| Họp đầu khóa | Opening meeting |
| Họp định hướng | Orientation talk |
| Khai khóa, Anapana | Opening, Anapana |
| Lên thiền đường | Go to the meditation hall |
| Metta | Metta |
| Pháp thoại | Discourse |
| Pháp thoại và Metta | Discourse and Metta |
| Sắp thiền chung | Group sitting soon |
| Thiền | Meditation |
| Thiền chung | Group sitting |
| Thiền chung sáng | Morning group sitting |
| Thiền ngắn cuối ngày | Short evening sitting |
| Thiền theo hướng dẫn | Meditation as instructed |
| Tiết 2 | Session 2 |
| Tiết 3 | Session 3 |
| Tiết 4 | Session 4 |
| Tiết cuối và Metta | Last session and Metta |
| Vipassana | Vipassana |
| Xem phim | Film |
| Ôn tập | Review |
| Ăn sáng | Breakfast |
| Ăn trưa | Lunch |
| Ăn tối | Evening meal |

**Cách làm đề xuất:** giữ nguyên tên gốc trong cơ sở dữ liệu, chỉ dịch lúc hiện, giống `Program.label` đang làm.

- Tách phần giờ ở cuối tên, tra phần còn lại trong bảng. Có trong bảng thì dịch, không có thì hiện nguyên văn. Nhờ vậy người dùng đổi giờ thì tên vẫn dịch được, còn tên tự đặt không bị đụng tới.
- Tra **cả hai chiều**. Hiện ô đổi tên chương trình điền sẵn tên đã dịch; đang dùng English mà bấm Lưu là tên tiếng Anh bị ghi vào máy, sau đó không đổi về tiếng Việt được nữa.
- Những chỗ hiện tên chuông: thẻ chuông, Hôm nay, Màn trực, màn đang kêu, thông báo, câu báo trùng giờ, Bell Remote. Lịch sử thì lưu bằng `both { }` như các dòng khác.
- Test nên có: mọi tên trong JSON mục 6 đều có bản dịch.

---

## 3. Thời khóa biểu các khóa

### 3.1. Ngày không có khóa
5:00 dậy · 5:30–6:30 thiền chung · 7:00 ăn sáng · 11:30 ăn trưa · 13:30–14:30 thiền chung · 17:30 ăn tối · 19:00–20:00 thiền chung.

### 3.2. Khóa 10 ngày

| Giờ | Ngày thường trong khóa |
|---|---|
| 4:00 | Thức dậy |
| 4:30–6:30 | Thiền ở thiền đường hoặc trong phòng |
| 6:30–8:00 | Ăn sáng, nghỉ |
| 8:00–9:00 | **Thiền chung** |
| 9:00–11:00 | Thiền theo hướng dẫn |
| 11:00–13:00 | Ăn trưa, nghỉ, tham vấn thiền sư |
| 13:00–14:30 | Thiền ở thiền đường hoặc trong phòng |
| 14:30–15:30 | **Thiền chung** |
| 15:30–17:00 | Thiền theo hướng dẫn |
| 17:00–18:00 | Trà chiều |
| 18:00–19:00 | **Thiền chung** |
| 19:00–20:15 | Pháp thoại |
| 20:15–21:00 | Thiền ngắn cuối ngày |
| 21:00–21:30 | Hỏi đáp |
| 22:00 | Tắt đèn |

- **Ngày -1** (người phục vụ chuẩn bị): như ngày không có khóa, nhưng ăn tối 17:00, thiền chung 18:00–19:00, sau đó nghe pháp thoại cho người phục vụ và họp.
- **Ngày 0**: thiền chung 5:30; nhận thiền sinh từ 13:00 nên không có thiền chung chiều; 17:00 ăn nhẹ; 19:00 họp định hướng; 20:00–21:00 khai khóa, Anapana.
- **Ngày 4**: thiền chung chiều 14:00–15:00, sau đó hướng dẫn Vipassana đến khoảng 17:00.
- **Ngày 10**: Metta sau thiền chung 8:00–9:00; khoảng 10:00 được nói chuyện; 13:00 xem phim; 14:30 thiền chung; 16:00 họp cuối khóa; tối vẫn có thiền chung và pháp thoại.
- **Ngày 11**: thiền 4:30–6:30, ăn sáng, dọn dẹp, ra về.

### 3.3. Khóa 3 ngày (bản "New 2022")

| Giờ | Ngày 1 và 2 | Giờ | Ngày 3 |
|---|---|---|---|
| 4:00 | Dậy | 4:00 | Dậy |
| 4:30–6:30 | Thiền | 4:30–6:30 | Thiền |
| 6:30–7:15 | Ăn sáng | 6:30 | Ăn sáng |
| 8:00–9:00 | **Thiền chung** | 8:00–9:00 | **Thiền chung** |
| 9:00–11:00 | Hướng dẫn (Ngày 2: Vipassana) | 9:00–10:30 | Tự hành |
| 11:00–12:40 | Ăn trưa, nghỉ | 10:30–11:00 | Metta |
| 13:00–14:15 | Tự hành | 11:00–12:40 | Ăn trưa, hết im lặng |
| 14:30–15:30 | **Thiền chung** | 13:00–14:00 | Tự hành |
| 15:40–17:00 | Hướng dẫn | 14:00–15:00 | **Thiền chung** |
| 17:00 | Nghỉ, trà | 15:00–16:30 | Pháp thoại, Metta cuối khóa |
| 18:00–19:00 | **Thiền chung** | 16:30–17:00 | Dọn dẹp, ra về |
| 19:10–20:30 | Pháp thoại | | |
| 20:35–21:00 | Thiền ngắn | | |

Ngày 0: nhận thiền sinh từ 13:00; 17:00 ăn nhẹ; 19:00 họp định hướng; 20:00–21:00 Anapana.

### 3.4. Khóa 3 ngày tự tu (bản 2020)
Ngày 0, 1, 2 như khóa 10 ngày, nghỉ lúc 21:00, Vipassana vào Ngày 2 (9:00–10:00). Ngày Metta: 8:00–9:00 và 9:00–10:00 thiền chung; 10:00 Metta; 11:00 ăn trưa; 14:00–15:00 thiền chung; 15:00–16:30 pháp thoại, Metta.

### 3.5. Khóa 1 ngày
**Bản mẫu dùng (bắt đầu 9:00)**, theo giờ các bài hướng dẫn ở mục 4.9: 9:00 khai khóa, Anapana · 10:00–11:00 thiền chung · 11:10–12:00 Vipassana · 12:00 ăn trưa · 13:30 thiền · 14:30–15:30 thiền chung · 15:40 Metta · 16:10–16:45 pháp thoại.

Ba bản khác đang lưu hành, **không dùng**:

- **Bản 15/3/2026**: 8:00–8:30 ghi tên · 8:30–9:20 khai khóa, Anapana · nghỉ · 9:30–10:20 thiền chung · nghỉ · 10:30–11:30 Vipassana · 11:30–13:00 ăn trưa, tham vấn · 13:00–14:00 thiền chung · nghỉ · 14:10–15:10 thiền chung · nghỉ · 15:20–16:20 pháp thoại, kết thúc.
- **Bản song ngữ**: 8:30 ghi tên · 9:00 Anapana · 10:00 thiền chung · 11:00 Vipassana · 12:00 ăn trưa · 13:00 thiền chung · 14:00–15:30 pháp thoại, Metta.
- **Bản cũ**: 8:30–9:15 khai khóa · 9:25–10:25 · 10:35–11:25 Vipassana · 11:25 ăn trưa · 12:30–13:30 · 13:40–14:40 · 14:50–15:50 · 16:00–17:00 Metta, pháp thoại · 17:00–17:30 dọn.

### 3.6. Khóa Satipatthana (8 ngày)
Ngày thường như khóa 10 ngày. **Ngày 3** là ngày Vipassana. **Ngày 8**: 8:00–9:00 thiền chung; 9:00–9:45 Metta, hết im lặng; 11:00 ăn trưa; 13:30–14:30 thiền chung; 14:30–15:30 pháp thoại, kết thúc.

### 3.7. Khóa thiền trẻ em (Anapana 1 ngày)
9:00–9:30 nhập khóa, ăn nhẹ · 9:30–9:45 họp đầu khóa · 9:45–10:15 Tiết 1 · 10:15–10:25 hỏi đáp · 10:25–10:35 nghỉ · 10:35–11:05 Tiết 2 · 11:05–11:30 hỏi đáp, sinh hoạt nhóm · 11:30–11:45 trò chơi · 11:45–12:15 ăn trưa · 12:15–12:55 Tiết 3 · nghỉ · 13:05–13:45 Tiết 4 · nghỉ · 13:55–14:15 ôn tập · 14:15–14:30 trò chơi · 14:30–14:45 nghỉ · 14:45–15:15 tiết cuối, Metta · 15:15–15:45 phản hồi, ăn nhẹ.

Trẻ cần nhắc đi vệ sinh trước mỗi tiết, nên chuông kêu trước tiết 5 phút.

### 3.8. Khóa khác
- **Khóa công tác, lao động**: tài liệu không ghi giờ. Đề xuất dùng "Ngày không có khóa thiền".
- **Khóa 20 ngày**: có danh sách chuông riêng (4:00, 4:20, 6:30, 7:50, 9:00, 11:00, 12:50, 14:20, 15:30, 17:00, 17:50, 21:00; các giờ 9:00, 15:30, 21:00 là chuông **hết** thời thiền). Chưa làm mẫu.

---

## 4. Chương trình chuông mẫu

### 4.1. Ngày không có khóa thiền (máy chuông, Chế độ mặc định) [TT]

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 05:00 | Dậy 5:00 | Wake up 5:00 | 9 tiếng |
| 05:20 | Thiền chung 5:30 | Group sitting 5:30 | 9 tiếng |
| 07:00 | Ăn sáng 7:00 | Breakfast 7:00 | 3 tiếng |
| 11:30 | Ăn trưa 11:30 | Lunch 11:30 | 3 tiếng |
| 13:20 | Thiền chung 13:30 | Group sitting 13:30 | 3 tiếng |
| 17:30 | Ăn tối 17:30 | Evening meal 17:30 | 3 tiếng |
| 18:50 | Thiền chung 19:00 | Group sitting 19:00 | 3 tiếng |

### 4.1b. Nhạc thiền đường (máy thiền đường)

**Ngày không có khóa** (Chế độ mặc định của máy này):

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 05:30 | Thiền chung sáng 5:30 | Morning group sitting 5:30 | ♪ Open GS lúc 5:30, rồi chanting trong ngày, kết thúc 6:35 |
| 13:30 | Thiền chung 13:30 | Group sitting 13:30 | ♪ Thiền chung A, mỗi ngày một bài |
| 19:00 | Thiền chung 19:00 | Group sitting 19:00 | ♪ Thiền chung B, mỗi ngày một bài |

**Khi có khóa**, xếp lịch cùng ngày với máy chuông. Ngày -1 và Ngày 0 nằm sẵn trong chương trình của khóa:

| Chương trình | Ngày -1 | Ngày 0 | Trong khóa | Ngày về |
|---|---|---|---|---|
| Khóa 10 ngày | 5:30, 13:30, **18:00** | 5:30 | im | im (mục 2.1) |
| Khóa 3 ngày (dùng cả cho 3 ngày tự tu) | 5:30, 13:30, **18:00** | 5:30 | im | 19:00 |
| Khóa Satipatthana | 5:30, 13:30, **18:00** | 5:30 | im | 19:00 |
| Khóa 1 ngày, trẻ em | không cần | không cần | 5:30, 19:00 | |
| Khóa 1 ngày (nối Ngày 11) | không cần | không cần | 19:00 | |

**Trong khóa phải gán bài cố định cho từng ngày, không dùng "Đổi theo ngày".** App nhớ vị trí bài theo **từng chuông**. Ngày -1 và Ngày 0 là hai chuông khác nhau, nên nếu để tự đổi thì cả hai ngày đều phát bài 1. Mẫu đã gán: Ngày -1 chanting D1, Ngày 0 chanting D2. Ngày không có khóa chỉ có một chuông lặp lại mỗi ngày nên tự đổi đúng.

### 4.2. Ngày -1 và Ngày 0 (nằm trong khóa 10 ngày, 3 ngày, Satipatthana)

Không làm chương trình riêng cho hai ngày này. Quy tắc:

- Khác ngày thường thì **đưa luôn vào chương trình của khóa**. Ngày -1 của ba loại khóa trên khác ngày thường ở hai chuông: ăn tối 17:00 (thường 17:30) và thiền chung 18:00 (thường 19:00).
- Giống ngày thường thì **bỏ**. Khóa 1 ngày và khóa trẻ em không có Ngày -1, Ngày 0; hôm trước chạy chuông ngày thường.
- Nếu Ngày -1 rơi đúng vào ngày về của khóa trước, app không cho xếp vì trùng chuông. Khi đó tạo bản sao của khóa và xóa Ngày -1 trong bản sao.

**Ngày -1 [TT]**, khác ngày thường ở bữa tối 17:00 và thiền chung 18:00:

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 05:00 | Dậy 5:00 | Wake up 5:00 | 9 tiếng |
| 05:20 | Thiền chung 5:30 | Group sitting 5:30 | 9 tiếng |
| 07:00 | Ăn sáng 7:00 | Breakfast 7:00 | 3 tiếng |
| 11:30 | Ăn trưa 11:30 | Lunch 11:30 | 3 tiếng |
| 13:20 | Thiền chung 13:30 | Group sitting 13:30 | 3 tiếng |
| 17:00 | Ăn tối 17:00 | Evening meal 17:00 | 3 tiếng |
| 17:50 | Thiền chung 18:00 | Group sitting 18:00 | 6 tiếng |

**Ngày 0 [TT]**, không có thiền chung chiều:

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 05:00 | Dậy 5:00 | Wake up 5:00 | 9 tiếng |
| 05:20 | Thiền chung 5:30 | Group sitting 5:30 | 9 tiếng |
| 07:00 | Ăn sáng 7:00 | Breakfast 7:00 | 3 tiếng |
| 11:30 | Ăn trưa 11:30 | Lunch 11:30 | 3 tiếng |
| 17:00 | Ăn tối 17:00 | Evening meal 17:00 | 3 tiếng |
| 18:50 | Họp định hướng 19:00 | Orientation talk 19:00 | 3 tiếng |
| 19:45 | Lên thiền đường 20:00 | Go to the meditation hall 20:00 | 3 tiếng |

### 4.3. Khóa 10 ngày [TT]

Từ Ngày 1 đến Ngày 11, chuông 6:30 mặc định phát tiếp Doha của ngày đó lúc 6:34. Ngày 1 là bài D1, Ngày 2 là D2, cứ thế đến Ngày 11.

**Ngày 1, 2, 3, 5, 6, 7, 8, 9.** Bảng dưới là Ngày 1. Các ngày khác chỉ đổi chuông cuối: Ngày 2 20:28 · Ngày 3 20:26 · Ngày 5 20:30 · Ngày 6 20:26 · Ngày 7 20:31 · Ngày 8 20:27 · Ngày 9 20:32.

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng, rồi ♪ Doha D1 lúc 6:34 |
| 07:50 | Thiền chung 8:00 | Group sitting 8:00 | 9 tiếng |
| 09:05 | Thiền theo hướng dẫn 9:10 | Meditation as instructed 9:10 | 3 tiếng |
| 11:00 | Ăn trưa 11:00 | Lunch 11:00 | 3 tiếng |
| 12:50 | Thiền 13:00 | Meditation 13:00 | 9 tiếng |
| 14:10 | Sắp thiền chung 14:30 | Group sitting soon 14:30 | 1 tiếng |
| 14:20 | Thiền chung 14:30 | Group sitting 14:30 | 3 tiếng |
| 15:35 | Thiền theo hướng dẫn 15:40 | Meditation as instructed 15:40 | 3 tiếng |
| 17:00 | Ăn tối 17:00 | Evening meal 17:00 | 3 tiếng |
| 17:50 | Thiền chung 18:00 | Group sitting 18:00 | 6 tiếng |
| 19:05 | Pháp thoại 19:10 | Discourse 19:10 | 3 tiếng |
| 20:27 | Thiền ngắn cuối ngày 20:32 | Short evening sitting 20:32 | 3 tiếng |

**Ngày 4, Vipassana:**

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng, rồi ♪ Doha D4 lúc 6:34 |
| 07:50 | Thiền chung 8:00 | Group sitting 8:00 | 9 tiếng |
| 09:05 | Thiền theo hướng dẫn 9:10 | Meditation as instructed 9:10 | 3 tiếng |
| 11:00 | Ăn trưa 11:00 | Lunch 11:00 | 3 tiếng |
| 12:50 | Thiền 13:00 | Meditation 13:00 | 9 tiếng |
| 13:40 | Sắp thiền chung 14:00 | Group sitting soon 14:00 | 1 tiếng |
| 13:50 | Thiền chung 14:00 | Group sitting 14:00 | 3 tiếng |
| 15:07 | Hướng dẫn Vipassana 15:10 | Vipassana instructions 15:10 | 3 tiếng |
| 17:00 | Ăn tối 17:00 | Evening meal 17:00 | 3 tiếng |
| 17:50 | Thiền chung 18:00 | Group sitting 18:00 | 6 tiếng |
| 19:05 | Pháp thoại 19:10 | Discourse 19:10 | 3 tiếng |
| 20:22 | Thiền ngắn cuối ngày 20:27 | Short evening sitting 20:27 | 3 tiếng |

**Ngày 10, Metta.** Hướng dẫn của trung tâm chỉ nói đổi ba chuông buổi chiều và tối, nên 9:05 và 12:50 được giữ:

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng, rồi ♪ Doha D10 lúc 6:34 |
| 07:50 | Thiền chung 8:00 | Group sitting 8:00 | 9 tiếng |
| 09:05 | Metta 9:10 | Metta 9:10 | 3 tiếng |
| 11:00 | Ăn trưa 11:00 | Lunch 11:00 | 3 tiếng |
| 12:50 | Xem phim 13:00 | Film 13:00 | 9 tiếng |
| 14:20 | Thiền chung 14:30 | Group sitting 14:30 | 3 tiếng |
| 15:50 | Họp cuối khóa 16:00 | Closing meeting 16:00 | 3 tiếng |
| 17:00 | Ăn tối 17:00 | Evening meal 17:00 | 3 tiếng |
| 17:50 | Thiền chung 18:00 | Group sitting 18:00 | 6 tiếng |
| 19:05 | Pháp thoại 19:10 | Discourse 19:10 | 3 tiếng |

**Ngày 11, ngày về** (sau đó xem mục 2.1):

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng, rồi ♪ Doha D11 lúc 6:34 |

### 4.4. Khóa 3 ngày [SUY]

Ngày -1, Ngày 0 như mục 4.2.

**Ngày 1 và 2:**

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng |
| 07:50 | Thiền chung 8:00 | Group sitting 8:00 | 9 tiếng |
| 09:05 | Thiền theo hướng dẫn 9:10 | Meditation as instructed 9:10 | 3 tiếng |
| 11:00 | Ăn trưa 11:00 | Lunch 11:00 | 3 tiếng |
| 12:50 | Thiền 13:00 | Meditation 13:00 | 9 tiếng |
| 14:15 | Sắp thiền chung 14:30 | Group sitting soon 14:30 | 1 tiếng |
| 14:20 | Thiền chung 14:30 | Group sitting 14:30 | 3 tiếng |
| 15:35 | Thiền theo hướng dẫn 15:40 | Meditation as instructed 15:40 | 3 tiếng |
| 17:00 | Ăn tối 17:00 | Evening meal 17:00 | 3 tiếng |
| 17:50 | Thiền chung 18:00 | Group sitting 18:00 | 6 tiếng |
| 19:05 | Pháp thoại 19:10 | Discourse 19:10 | 3 tiếng |
| 20:06 | Thiền ngắn cuối ngày 20:11 | Short evening sitting 20:11 | 3 tiếng |

Bảng trên là Ngày 1. **Ngày 2 chỉ khác chuông cuối: 19:57**, vì pháp thoại Ngày 2 ngắn hơn (bảng ở mục 1.4).

**Ngày 3, Metta, ngày về:**

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng |
| 07:50 | Thiền chung 8:00 | Group sitting 8:00 | 9 tiếng |
| 09:05 | Thiền 9:10 | Meditation 9:10 | 3 tiếng |
| 10:20 | Metta 10:30 | Metta 10:30 | 3 tiếng |
| 11:00 | Ăn trưa 11:00 | Lunch 11:00 | 3 tiếng |
| 12:50 | Thiền 13:00 | Meditation 13:00 | 9 tiếng |
| 13:50 | Thiền chung 14:00 | Group sitting 14:00 | 3 tiếng |
| 15:05 | Pháp thoại và Metta 15:10 | Discourse and Metta 15:10 | 3 tiếng |
| 17:30 | Ăn tối 17:30 | Evening meal 17:30 | 3 tiếng |
| 18:50 | Thiền chung 19:00 | Group sitting 19:00 | 3 tiếng |

### 4.5. Khóa 3 ngày tự tu [SUY]

Ngày -1, Ngày 0 như mục 4.2. Ngày 1 và 2 như Ngày 1 khóa 10 ngày, nhưng chuông cuối theo pháp thoại khóa 3 ngày: **Ngày 1 20:06, Ngày 2 19:57**. **Ngày Metta:**

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng |
| 07:50 | Thiền chung 8:00 | Group sitting 8:00 | 9 tiếng |
| 09:05 | Thiền chung 9:10 | Group sitting 9:10 | 3 tiếng |
| 11:00 | Ăn trưa 11:00 | Lunch 11:00 | 3 tiếng |
| 13:50 | Thiền chung 14:00 | Group sitting 14:00 | 9 tiếng |
| 15:05 | Pháp thoại và Metta 15:10 | Discourse and Metta 15:10 | 3 tiếng |
| 17:30 | Ăn tối 17:30 | Evening meal 17:30 | 3 tiếng |
| 18:50 | Thiền chung 19:00 | Group sitting 19:00 | 3 tiếng |

### 4.6. Khóa 1 ngày, bắt đầu 9:00 [SUY]

Chuông khớp giờ các bài hướng dẫn (mục 4.9), không chuông nào kêu khi bài đang phát. Riêng thời thiền 13:30 do chủ dự án thêm, vì các bài hướng dẫn không có gì từ 12:00 đến 14:30. Trung tâm đổi giờ thì sửa sau.

**Bản tổ chức riêng** (kèm chuông sáng và tối cho người phục vụ ở lại trung tâm):

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 05:00 | Dậy 5:00 | Wake up 5:00 | 9 tiếng |
| 05:20 | Thiền chung 5:30 | Group sitting 5:30 | 9 tiếng |
| 07:00 | Ăn sáng 7:00 | Breakfast 7:00 | 3 tiếng |
| 08:50 | Khai khóa, Anapana 9:00 | Opening, Anapana 9:00 | 9 tiếng |
| 09:55 | Thiền chung 10:00 | Group sitting 10:00 | 3 tiếng |
| 11:05 | Vipassana 11:10 | Vipassana 11:10 | 3 tiếng |
| 12:00 | Ăn trưa 12:00 | Lunch 12:00 | 3 tiếng |
| 13:20 | Thiền 13:30 | Meditation 13:30 | 9 tiếng |
| 14:20 | Thiền chung 14:30 | Group sitting 14:30 | 3 tiếng |
| 15:35 | Metta 15:40 | Metta 15:40 | 3 tiếng |
| 16:05 | Pháp thoại 16:10 | Discourse 16:10 | 3 tiếng |
| 17:30 | Ăn tối 17:30 | Evening meal 17:30 | 3 tiếng |
| 18:50 | Thiền chung 19:00 | Group sitting 19:00 | 3 tiếng |

**Bản nối Ngày 11 của khóa 10 ngày**: giống hệt nhưng bỏ 3 chuông trước 8:50, vì buổi sáng đã có chuông 4:00, 4:20, 6:30 của Ngày 11. Doha xong lúc 7:22 nên không vướng. Từ 8:50 app tự chuyển sang khóa 1 ngày.

### 4.7. Khóa Satipatthana [SUY]

Ngày -1, Ngày 0 như mục 4.2. Ngày 1, 2, 4, 5, 6, 7 như Ngày 1 khóa 10 ngày, chuông cuối theo bảng Satipatthana ở mục 1.4. **Ngày 3** như Ngày 4 khóa 10 ngày, chuông cuối 20:36. **Ngày 8:**

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 04:00 | Dậy 4:00 | Wake up 4:00 | 9 tiếng |
| 04:20 | Thiền 4:30 | Meditation 4:30 | 9 tiếng |
| 06:30 | Ăn sáng 6:30 | Breakfast 6:30 | 3 tiếng |
| 07:50 | Thiền chung 8:00 | Group sitting 8:00 | 9 tiếng |
| 09:05 | Metta 9:10 | Metta 9:10 | 3 tiếng |
| 11:00 | Ăn trưa 11:00 | Lunch 11:00 | 3 tiếng |
| 13:20 | Thiền chung 13:30 | Group sitting 13:30 | 9 tiếng |
| 14:35 | Pháp thoại 14:40 | Discourse 14:40 | 3 tiếng |
| 17:30 | Ăn tối 17:30 | Evening meal 17:30 | 3 tiếng |
| 18:50 | Thiền chung 19:00 | Group sitting 19:00 | 3 tiếng |

### 4.8. Khóa thiền trẻ em 1 ngày [SUY]

| Giờ kêu | Tên chuông | Tên tiếng Anh | Phát |
|---|---|---|---|
| 05:00 | Dậy 5:00 | Wake up 5:00 | 9 tiếng |
| 05:20 | Thiền chung 5:30 | Group sitting 5:30 | 9 tiếng |
| 07:00 | Ăn sáng 7:00 | Breakfast 7:00 | 3 tiếng |
| 09:25 | Họp đầu khóa 9:30 | Opening meeting 9:30 | 3 tiếng |
| 10:30 | Tiết 2 10:35 | Session 2 10:35 | 3 tiếng |
| 11:45 | Ăn trưa 11:45 | Lunch 11:45 | 3 tiếng |
| 12:05 | Tiết 3 12:15 | Session 3 12:15 | 6 tiếng |
| 13:00 | Tiết 4 13:05 | Session 4 13:05 | 3 tiếng |
| 13:50 | Ôn tập 13:55 | Review 13:55 | 3 tiếng |
| 14:40 | Tiết cuối và Metta 14:45 | Last session and Metta 14:45 | 3 tiếng |
| 17:30 | Ăn tối 17:30 | Evening meal 17:30 | 3 tiếng |
| 18:50 | Thiền chung 19:00 | Group sitting 19:00 | 3 tiếng |

Chuông 12:05 kêu trước 10 phút với 6 tiếng, vì trẻ vừa ăn trưa xong và ở rải rác.

### 4.9. Mỗi khóa cần chương trình nào, file nào

| Khóa | Máy chuông | Máy thiền đường |
|---|---|---|
| Không có khóa | Ngày không có khóa thiền | Nhạc thiền đường |
| 10 ngày | Khóa 10 ngày | Nhạc thiền đường: khóa 10 ngày |
| 3 ngày | Khóa 3 ngày | Nhạc thiền đường: khóa 3 ngày |
| 3 ngày tự tu | Khóa 3 ngày tự tu | Nhạc thiền đường: khóa 3 ngày |
| Satipatthana | Khóa Satipatthana | Nhạc thiền đường: khóa Satipatthana |
| 1 ngày | Khóa 1 ngày | Nhạc thiền đường: khóa 1 ngày, trẻ em |
| 1 ngày, đúng Ngày 11 | Khóa 1 ngày (nối Ngày 11) | Nhạc thiền đường: khóa 1 ngày (nối Ngày 11) |
| Trẻ em | Khóa thiền trẻ em 1 ngày | Nhạc thiền đường: khóa 1 ngày, trẻ em |

**File cho máy chuông**

| Khóa | File | Ở đâu |
|---|---|---|
| Mọi khóa | 1, 3, 6, 9 tiếng chuông | Có sẵn trong app |
| 10 ngày (mặc định có Doha) | 11 bài Doha D1–D11, khoảng 470 MB | Kho nhạc, nhóm Dohas |

**File cho máy thiền đường**

| Khóa | Buổi sáng 5:30 | Trưa, tối |
|---|---|---|
| Không có khóa | Open GS + 11 bài chanting D1–D11 (320 MB) | 5 bài Group Sittings (294 MB) |
| 10 ngày | Open GS + chanting D1 (Ngày -1), D2 (Ngày 0) | Ngày -1: 13:30 Dhamma Setu 2000; 18:00 Dhamma Khetta 1984 |
| 3 ngày, Satipatthana | như khóa 10 ngày | như khóa 10 ngày, thêm tối ngày về 19:00 Dhamma Salila 1998 |
| 1 ngày, trẻ em | Open GS + chanting D1 | 19:00 Dhamma Khetta 1984 |
| 1 ngày, đúng Ngày 11 | không có | 19:00 Dhamma Khetta 1984 |

Máy thiền đường chỉ cần tải một lần: các khóa đều dùng lại bài của ngày không có khóa.

**Bài hướng dẫn của khóa 1 ngày** nằm ở kho riêng `vipassana-khoa-rieng`, thư mục `khoa-1-ngay/`, và thuộc màn bí mật (`KE-HOACH-v1.6.md` mục 4). **Không** đưa vào chương trình chuông:

| Giờ | Bài | Dài | File |
|---|---|---|---|
| 09:00 | Hướng dẫn Anapana | 44:45 | `D01_0900_Anapana_eng-vie_1d.mp3` |
| 10:00 | Hướng dẫn thiền chung | 3:03 | `D01_1000_Instr_eng-vie_1d.mp3` |
| 10:58 | Kết thúc thời thiền | 1:00 | `D01_1058_BSM_eng-vie_1d.mp3` |
| 11:10 | Hướng dẫn Vipassana | 49:55 | `D01_1110_Vipassana_eng-vie_1d.mp3` |
| **14:30** | **Bắt đầu thiền chung (Open GS)** | 4:56 | `D01_1430_GS_eng-vie_1d.mp3` |
| 15:25 | Kết thúc thiền chung | 3:43 | `D01_1525_GS_eng-vie_1d.mp3` |
| 15:40 | Metta | 24:35 | `D01_1540_Metta_eng-vie_1d.mp3` |
| 16:10 | Pháp thoại | 34:17 | `D01_1610_Disc_eng-vie_1d.mp3` |

Chuông mẫu mục 4.6 đã theo đúng giờ bảng này. Lưu ý từ kế hoạch 1.6: bắt đầu khóa bằng màn bí mật trên máy nào thì mọi chuông của máy đó dừng. Muốn vừa phát bài vừa có chuông thì phát bài trên máy khác.

Chưa có file hướng dẫn trong kho cho khóa trẻ em, khóa 3 ngày, khóa 10 ngày và khóa Satipatthana.

---

## 5. Chỗ cần người phụ trách chốt

| # | Câu hỏi | Mẫu đang chọn |
|---|---|---|
| 1 | Pháp thoại khóa 10 ngày: trung tâm phát bản nào, dài bao nhiêu? | Bản tiếng Việt 2012, độ dài ước tính |
| 2 | Khóa Satipatthana, Ngày 3: thiền chung chiều 14:00 (bảng thông báo) hay 14:30 (thời khóa biểu)? | 14:00, giống ngày Vipassana khóa 10 ngày |
| 3 | Khóa Satipatthana, Ngày 6 và 7: có thiền ngắn sau pháp thoại không? Chỉ còn 10 và 5 phút | Vẫn có chuông 20:50 và 20:55 |
| 4 | Khóa 1 ngày: dùng bản nào? | **Đã chốt: bản 9:00**, thêm thời thiền 13:30 (chuông 13:20). Có đổi thì sửa sau |
| 5 | Khóa trẻ em: bắt đầu 9:00 hay 10:00? Một tài liệu phân công ghi đăng ký 9:00–9:45, khóa bắt đầu 10:00 | 9:00 |
| 6 | Ngày 10: có cần chuông 9:05 (Metta) và 12:50 (xem phim) không? | Có |
| 7 | Khóa 10 ngày: mặc định có Doha không? | **Đã chốt: có**, kèm nút tắt |
| 8 | Doha có dùng cho khóa Satipatthana và khóa 3 ngày không? | Chỉ khóa 10 ngày |
| 9 | Ngày không có khóa, 13:20: app cũ để 3 tiếng, trong khi 12:50 trong khóa là 9 tiếng. Có cần tăng để đánh thức người ngủ trưa không? | 3 tiếng |
| 10 | Khóa 3 ngày (chưa chắc, cứ làm theo mẫu rồi sửa sau): trung tâm phát bản pháp thoại nào? Khóa tự tu có dùng cùng bộ không? | Bản tiếng Việt 9/2020, khóa tự tu dùng chung |

---

## 6. Dữ liệu cho app

Mỗi chuông là `[giờ kêu, tên, phát]`. `phát` là một trong bốn loại:

| `phát` | Nghĩa | Lưu trong app |
|---|---|---|
| Số 1, 3, 6, 9 | Nhạc chuông có sẵn | `ringtoneId` = nhạc có `uri` `raw:bell_N`, `parts = null` |
| `3+DOHA#n` | 3 tiếng lúc 6:30, rồi Doha bài thứ n lúc 6:34. Tên file ở `tuyChon.doha.baiTheoNgay` | `Ext(COMBO, [Part([[bell_3]], timing = START), Part([[dohaN]], timing = START, sec = 23640)])` |
| `THIEN_CHUNG_A`, `THIEN_CHUNG_B` | Danh sách đổi theo ngày | `Ext(ROTATE, [Part(items = [[id1],[id2],…], rotate = true, timing = START)])` |
| `SANG_THIEN_DUONG` | Hai phần: Open GS, rồi chanting đổi theo ngày, kết thúc 6:35 | `Ext(COMBO, [Part([[openGs]], timing = START), Part([[c1],…,[c11]], rotate = true, timing = END, sec = 23700)])` |

Đuôi `#n` (ví dụ `THIEN_CHUNG_B#2`, `SANG_THIEN_DUONG#1`) nghĩa là **cố định bài thứ n** của danh sách, `rotate = false`. Dùng trong khóa, vì lý do ghi ở mục 4.1b.

`thienNganCuoiNgay` chứa công thức và độ dài pháp thoại từng ngày. Giờ chuông "Thiền ngắn cuối ngày" trong `chuongTrinh` là kết quả tính sẵn từ đây; sửa độ dài thì phải tính lại chuông, không sửa riêng một chỗ.

`banDich` là bảng dịch ở mục 2.4.

Tổng cộng 445 mục. `day` tính từ 0 theo thứ tự trong `ngay`. `nhan` ghép vào `dayLabels`. `may` cho biết chương trình dành cho máy nào.

`tuyChon` của khóa 10 ngày chứa hai lựa chọn nhanh ở mục 7.1:

- `thienChungNgay1`: bảng đổi giờ từng chuông của Ngày 1.
- `doha`: mặc định bật. Tắt thì chuông 6:30 của 11 ngày về còn 3 tiếng, `parts = null`.

**Lưu ý cho người viết code:**

- Tạo dòng nhạc trước khi tải xong là được: `Library.ensureRemoteEntry` tạo dòng kèm độ dài lấy từ `list.json`, đủ để tính giờ "Kết thúc lúc", rồi `MissingSounds` tự tải khi có Wi-Fi. Trong lúc chưa tải xong, app đánh 1 tiếng chuông thay.
- Vì vậy **chỉ tạo mẫu nhạc thiền đường trên máy thiền đường**. App tự tải mọi bài mà một chuông bất kỳ đang dùng, kể cả chương trình không chạy. Tạo sẵn trên máy chuông là máy đó tải thừa hơn 600 MB. Riêng Doha mặc định bật, nên máy chuông tải 11 bài (khoảng 470 MB) ngay khi có mẫu khóa 10 ngày. Phải tải xong **trước Ngày 1**: thiếu bài thì lúc 6:34 app đánh 1 tiếng chuông thay.
- Cài mới: tạo sẵn 8 chương trình của máy chuông. Chuông có sẵn trong app, chỉ Doha phải tải. Máy đang dùng: không ghi đè, xem mục 7.6.
- `OPEN_GS` xem mục 7.2. Chưa làm 7.2 thì mục 5:30 chỉ có phần chanting: một bài, giờ chuông 6:35, kết thúc lúc giờ chuông.
- Test nên có: không trùng phút, không chồng giờ (`Overlap.pairs` với `conservative = true`), đúng số ngày, `startIndex` trỏ vào Ngày 0; cả 11 bài chanting đều kết thúc 6:35; xếp được khóa 1 ngày vào Ngày 11 khi Doha bật; tắt Doha thì cả 11 chuông 6:30 chỉ còn 3 tiếng, bật lại thì đúng bài từng ngày; mọi tên có bản dịch.

```json
{
 "phienBan": 7,
 "loai": "chuong-trinh-chuong-mau",
 "nhacCoSan": {
  "1": "raw:bell_1",
  "3": "raw:bell_3",
  "6": "raw:bell_6",
  "9": "raw:bell_9"
 },
 "danhSachDoiTheoNgay": {
  "CHANTING_SANG": [
   "audio/morning-chantings/01 Atanatiya Sutta (short).mp3",
   "audio/morning-chantings/02 Ratana Sutta.mp3",
   "audio/morning-chantings/03 Karaniya Metta Sutta.mp3",
   "audio/morning-chantings/04 Jayamangala Atthagatha.mp3",
   "audio/morning-chantings/05 Tikapatthana (short).mp3",
   "audio/morning-chantings/06 Paticcasamuppada.mp3",
   "audio/morning-chantings/07 Bojjhanga Paritta.mp3",
   "audio/morning-chantings/08 Mittanisamsa.mp3",
   "audio/morning-chantings/09 Mangala Sutta.mp3",
   "audio/morning-chantings/10 Metta Bhavana.mp3",
   "audio/morning-chantings/11 Homage.mp3"
  ],
  "THIEN_CHUNG_A": [
   "audio/group-sittings/02 Dhamma Setu 2000 - Long Instr.mp3",
   "audio/group-sittings/03 Dhamma Giri 1985 - Minimal Short Instr.mp3",
   "audio/group-sittings/04 Dhamma Khetta 1984 - Short Instr.mp3",
   "audio/group-sittings/05 Dhamma Salila 1998 - Short Instr.mp3",
   "audio/group-sittings/06 Dhamma Sikhara 1998 - Short Instr.mp3"
  ],
  "THIEN_CHUNG_B": [
   "audio/group-sittings/04 Dhamma Khetta 1984 - Short Instr.mp3",
   "audio/group-sittings/05 Dhamma Salila 1998 - Short Instr.mp3",
   "audio/group-sittings/06 Dhamma Sikhara 1998 - Short Instr.mp3",
   "audio/group-sittings/02 Dhamma Setu 2000 - Long Instr.mp3",
   "audio/group-sittings/03 Dhamma Giri 1985 - Minimal Short Instr.mp3"
  ]
 },
 "nhacBaoVe": {
  "OPEN_GS": {
   "tenVi": "Mở đầu thiền chung",
   "tenEn": "Group sitting opening",
   "key": "audio/group-sittings/00 GS Opening.enc",
   "maHoa": "AES-256-GCM",
   "dai": "4:56",
   "xem": "mục 7.2"
  }
 },
 "banDich": {
  "chuongTrinh": {
   "Ngày không có khóa thiền": "Between courses",
   "Khóa 10 ngày": "10-day course",
   "Khóa 3 ngày": "3-day course",
   "Khóa 3 ngày tự tu": "3-day self-course",
   "Khóa 1 ngày": "1-day course",
   "Khóa 1 ngày (nối Ngày 11)": "1-day course (on Day 11)",
   "Khóa Satipatthana": "Satipatthana course",
   "Khóa thiền trẻ em 1 ngày": "1-day children's course",
   "Nhạc thiền đường": "Meditation hall audio",
   "Nhạc thiền đường: khóa 10 ngày": "Meditation hall audio: 10-day course",
   "Nhạc thiền đường: khóa 3 ngày": "Meditation hall audio: 3-day course",
   "Nhạc thiền đường: khóa Satipatthana": "Meditation hall audio: Satipatthana course",
   "Nhạc thiền đường: khóa 1 ngày, trẻ em": "Meditation hall audio: 1-day and children's courses",
   "Nhạc thiền đường: khóa 1 ngày (nối Ngày 11)": "Meditation hall audio: 1-day course (on Day 11)"
  },
  "nhanNgay": {
   "Chuẩn bị": "Preparation",
   "Ngày đến": "Arrival day",
   "Ngày về": "Last day",
   "Metta, ngày về": "Metta, last day",
   "Metta": "Metta",
   "Vipassana": "Vipassana"
  },
  "tenChuong": {
   "Dậy": "Wake up",
   "Hướng dẫn Vipassana": "Vipassana instructions",
   "Họp cuối khóa": "Closing meeting",
   "Họp đầu khóa": "Opening meeting",
   "Họp định hướng": "Orientation talk",
   "Khai khóa, Anapana": "Opening, Anapana",
   "Lên thiền đường": "Go to the meditation hall",
   "Metta": "Metta",
   "Pháp thoại": "Discourse",
   "Pháp thoại và Metta": "Discourse and Metta",
   "Sắp thiền chung": "Group sitting soon",
   "Thiền": "Meditation",
   "Thiền chung": "Group sitting",
   "Thiền chung sáng": "Morning group sitting",
   "Thiền ngắn cuối ngày": "Short evening sitting",
   "Thiền theo hướng dẫn": "Meditation as instructed",
   "Tiết 2": "Session 2",
   "Tiết 3": "Session 3",
   "Tiết 4": "Session 4",
   "Tiết cuối và Metta": "Last session and Metta",
   "Vipassana": "Vipassana",
   "Xem phim": "Film",
   "Ôn tập": "Review",
   "Ăn sáng": "Breakfast",
   "Ăn trưa": "Lunch",
   "Ăn tối": "Evening meal"
  }
 },
 "thienNganCuoiNgay": {
  "congThuc": "gioPhat + dai + nghi, làm tròn lên phút",
  "gioPhat": "19:10",
  "nghiPhut": 5,
  "thienSauChuongPhut": 5,
  "tenChuong": "Thiền ngắn cuối ngày",
  "phapThoai": {
   "Khóa 10 ngày": {
    "Ngày 1": {
     "dai": "71:55",
     "chuong": "20:27"
    },
    "Ngày 2": {
     "dai": "72:10",
     "chuong": "20:28"
    },
    "Ngày 3": {
     "dai": "70:02",
     "chuong": "20:26"
    },
    "Ngày 4": {
     "dai": "66:43",
     "chuong": "20:22"
    },
    "Ngày 5": {
     "dai": "74:07",
     "chuong": "20:30"
    },
    "Ngày 6": {
     "dai": "70:50",
     "chuong": "20:26"
    },
    "Ngày 7": {
     "dai": "75:51",
     "chuong": "20:31"
    },
    "Ngày 8": {
     "dai": "71:06",
     "chuong": "20:27"
    },
    "Ngày 9": {
     "dai": "76:51",
     "chuong": "20:32"
    },
    "Ngày 10": {
     "dai": "79:26",
     "chuong": null
    }
   },
   "Khóa 3 ngày": {
    "Ngày 1": {
     "dai": "50:09",
     "chuong": "20:06"
    },
    "Ngày 2": {
     "dai": "41:07",
     "chuong": "19:57"
    }
   },
   "Khóa 3 ngày tự tu": {
    "Ngày 1": {
     "dai": "50:09",
     "chuong": "20:06"
    },
    "Ngày 2": {
     "dai": "41:07",
     "chuong": "19:57"
    }
   },
   "Khóa Satipatthana": {
    "Ngày 1": {
     "dai": "57:14",
     "chuong": "20:13"
    },
    "Ngày 2": {
     "dai": "61:23",
     "chuong": "20:17"
    },
    "Ngày 3": {
     "dai": "80:02",
     "chuong": "20:36"
    },
    "Ngày 4": {
     "dai": "60:20",
     "chuong": "20:16"
    },
    "Ngày 5": {
     "dai": "74:50",
     "chuong": "20:30"
    },
    "Ngày 6": {
     "dai": "94:21",
     "chuong": "20:50"
    },
    "Ngày 7": {
     "dai": "99:16",
     "chuong": "20:55"
    }
   }
  }
 },
 "nhieuPhan": {
  "SANG_THIEN_DUONG": [
   {
    "bai": "OPEN_GS",
    "kieu": "BAT_DAU",
    "gio": "05:30"
   },
   {
    "danhSach": "CHANTING_SANG",
    "kieu": "KET_THUC",
    "gio": "06:35"
   }
  ]
 },
 "chuongTrinh": [
  {"ten": "Ngày không có khóa thiền", "dungChoKhoaThien": false, "startIndex": 0, "may": "chuong", "hienThanhThoiGian": false, "ngay": [
   {"ten": "Ngày 1", "nhan": "", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["13:20", "Thiền chung 13:30", 3], ["17:30", "Ăn tối 17:30", 3], ["18:50", "Thiền chung 19:00", 3]]}
  ]},
  {"ten": "Khóa 10 ngày", "dungChoKhoaThien": true, "startIndex": 1, "may": "chuong", "hienThanhThoiGian": false, "tuyChon": {"thienChungNgay1": {"ngay": "Ngày 1", "macDinh": "14:30", "khac": "14:00", "doi": [["14:10", "13:40", "Sắp thiền chung 14:00"], ["14:20", "13:50", "Thiền chung 14:00"], ["15:35", "15:07", "Thiền theo hướng dẫn 15:10"]]}, "doha": {"macDinh": true, "khiTat": "phát 3, không có Doha", "sauChuong": "06:30", "phatLuc": "06:34", "baiTheoNgay": {"Ngày 1": "audio/dohas/01 Hindi Dohas 1.mp3", "Ngày 2": "audio/dohas/02 Hindi Dohas 2.mp3", "Ngày 3": "audio/dohas/03 Rajasthani Dohas 1.mp3", "Ngày 4": "audio/dohas/04 Rajasthani Dohas 2.mp3", "Ngày 5": "audio/dohas/05 Anicca Dohas.mp3", "Ngày 6": "audio/dohas/06 Samatha Dohas.mp3", "Ngày 7": "audio/dohas/07 Jo Dhare So Paya 1.mp3", "Ngày 8": "audio/dohas/08 Jo Dhare So Paya 2.mp3", "Ngày 9": "audio/dohas/09 Hindi Dohas 1.mp3", "Ngày 10": "audio/dohas/10 Awakening & Inspiring Dohas.mp3", "Ngày 11": "audio/dohas/11 Homage Dohas.mp3"}}}, "ngay": [
   {"ten": "Ngày -1", "nhan": "Chuẩn bị", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["13:20", "Thiền chung 13:30", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6]]},
   {"ten": "Ngày 0", "nhan": "Ngày đến", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["17:00", "Ăn tối 17:00", 3], ["18:50", "Họp định hướng 19:00", 3], ["19:45", "Lên thiền đường 20:00", 3]]},
   {"ten": "Ngày 1", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#1"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:27", "Thiền ngắn cuối ngày 20:32", 3]]},
   {"ten": "Ngày 2", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#2"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:28", "Thiền ngắn cuối ngày 20:33", 3]]},
   {"ten": "Ngày 3", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#3"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:26", "Thiền ngắn cuối ngày 20:31", 3]]},
   {"ten": "Ngày 4", "nhan": "Vipassana", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#4"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["13:40", "Sắp thiền chung 14:00", 1], ["13:50", "Thiền chung 14:00", 3], ["15:07", "Hướng dẫn Vipassana 15:10", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:22", "Thiền ngắn cuối ngày 20:27", 3]]},
   {"ten": "Ngày 5", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#5"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:30", "Thiền ngắn cuối ngày 20:35", 3]]},
   {"ten": "Ngày 6", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#6"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:26", "Thiền ngắn cuối ngày 20:31", 3]]},
   {"ten": "Ngày 7", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#7"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:31", "Thiền ngắn cuối ngày 20:36", 3]]},
   {"ten": "Ngày 8", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#8"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:27", "Thiền ngắn cuối ngày 20:32", 3]]},
   {"ten": "Ngày 9", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#9"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:32", "Thiền ngắn cuối ngày 20:37", 3]]},
   {"ten": "Ngày 10", "nhan": "Metta", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#10"], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Metta 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Xem phim 13:00", 9], ["14:20", "Thiền chung 14:30", 3], ["15:50", "Họp cuối khóa 16:00", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3]]},
   {"ten": "Ngày 11", "nhan": "Ngày về", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", "3+DOHA#11"]]}
  ]},
  {"ten": "Khóa 3 ngày", "dungChoKhoaThien": true, "startIndex": 1, "may": "chuong", "hienThanhThoiGian": false, "ngay": [
   {"ten": "Ngày -1", "nhan": "Chuẩn bị", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["13:20", "Thiền chung 13:30", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6]]},
   {"ten": "Ngày 0", "nhan": "Ngày đến", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["17:00", "Ăn tối 17:00", 3], ["18:50", "Họp định hướng 19:00", 3], ["19:45", "Lên thiền đường 20:00", 3]]},
   {"ten": "Ngày 1", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:15", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:06", "Thiền ngắn cuối ngày 20:11", 3]]},
   {"ten": "Ngày 2", "nhan": "Vipassana", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:15", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["19:57", "Thiền ngắn cuối ngày 20:02", 3]]},
   {"ten": "Ngày 3", "nhan": "Metta, ngày về", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền 9:10", 3], ["10:20", "Metta 10:30", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["13:50", "Thiền chung 14:00", 3], ["15:05", "Pháp thoại và Metta 15:10", 3], ["17:30", "Ăn tối 17:30", 3], ["18:50", "Thiền chung 19:00", 3]]}
  ]},
  {"ten": "Khóa 3 ngày tự tu", "dungChoKhoaThien": true, "startIndex": 1, "may": "chuong", "hienThanhThoiGian": false, "ngay": [
   {"ten": "Ngày -1", "nhan": "Chuẩn bị", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["13:20", "Thiền chung 13:30", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6]]},
   {"ten": "Ngày 0", "nhan": "Ngày đến", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["17:00", "Ăn tối 17:00", 3], ["18:50", "Họp định hướng 19:00", 3], ["19:45", "Lên thiền đường 20:00", 3]]},
   {"ten": "Ngày 1", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:06", "Thiền ngắn cuối ngày 20:11", 3]]},
   {"ten": "Ngày 2", "nhan": "Vipassana", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["19:57", "Thiền ngắn cuối ngày 20:02", 3]]},
   {"ten": "Ngày 3", "nhan": "Metta, ngày về", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền chung 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["13:50", "Thiền chung 14:00", 9], ["15:05", "Pháp thoại và Metta 15:10", 3], ["17:30", "Ăn tối 17:30", 3], ["18:50", "Thiền chung 19:00", 3]]}
  ]},
  {"ten": "Khóa 1 ngày", "dungChoKhoaThien": true, "startIndex": 0, "may": "chuong", "hienThanhThoiGian": false, "ngay": [
   {"ten": "Ngày 1", "nhan": "", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["08:50", "Khai khóa, Anapana 9:00", 9], ["09:55", "Thiền chung 10:00", 3], ["11:05", "Vipassana 11:10", 3], ["12:00", "Ăn trưa 12:00", 3], ["13:20", "Thiền 13:30", 9], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Metta 15:40", 3], ["16:05", "Pháp thoại 16:10", 3], ["17:30", "Ăn tối 17:30", 3], ["18:50", "Thiền chung 19:00", 3]]}
  ]},
  {"ten": "Khóa 1 ngày (nối Ngày 11)", "dungChoKhoaThien": true, "startIndex": 0, "may": "chuong", "hienThanhThoiGian": false, "ngay": [
   {"ten": "Ngày 1", "nhan": "", "chuong": [["08:50", "Khai khóa, Anapana 9:00", 9], ["09:55", "Thiền chung 10:00", 3], ["11:05", "Vipassana 11:10", 3], ["12:00", "Ăn trưa 12:00", 3], ["13:20", "Thiền 13:30", 9], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Metta 15:40", 3], ["16:05", "Pháp thoại 16:10", 3], ["17:30", "Ăn tối 17:30", 3], ["18:50", "Thiền chung 19:00", 3]]}
  ]},
  {"ten": "Khóa Satipatthana", "dungChoKhoaThien": true, "startIndex": 1, "may": "chuong", "hienThanhThoiGian": false, "ngay": [
   {"ten": "Ngày -1", "nhan": "Chuẩn bị", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["13:20", "Thiền chung 13:30", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6]]},
   {"ten": "Ngày 0", "nhan": "Ngày đến", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["11:30", "Ăn trưa 11:30", 3], ["17:00", "Ăn tối 17:00", 3], ["18:50", "Họp định hướng 19:00", 3], ["19:45", "Lên thiền đường 20:00", 3]]},
   {"ten": "Ngày 1", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:13", "Thiền ngắn cuối ngày 20:18", 3]]},
   {"ten": "Ngày 2", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:17", "Thiền ngắn cuối ngày 20:22", 3]]},
   {"ten": "Ngày 3", "nhan": "Vipassana", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["13:40", "Sắp thiền chung 14:00", 1], ["13:50", "Thiền chung 14:00", 3], ["15:07", "Hướng dẫn Vipassana 15:10", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:36", "Thiền ngắn cuối ngày 20:41", 3]]},
   {"ten": "Ngày 4", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:16", "Thiền ngắn cuối ngày 20:21", 3]]},
   {"ten": "Ngày 5", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:30", "Thiền ngắn cuối ngày 20:35", 3]]},
   {"ten": "Ngày 6", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:50", "Thiền ngắn cuối ngày 20:55", 3]]},
   {"ten": "Ngày 7", "nhan": "", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Thiền theo hướng dẫn 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["12:50", "Thiền 13:00", 9], ["14:10", "Sắp thiền chung 14:30", 1], ["14:20", "Thiền chung 14:30", 3], ["15:35", "Thiền theo hướng dẫn 15:40", 3], ["17:00", "Ăn tối 17:00", 3], ["17:50", "Thiền chung 18:00", 6], ["19:05", "Pháp thoại 19:10", 3], ["20:55", "Thiền ngắn cuối ngày 21:00", 3]]},
   {"ten": "Ngày 8", "nhan": "Metta, ngày về", "chuong": [["04:00", "Dậy 4:00", 9], ["04:20", "Thiền 4:30", 9], ["06:30", "Ăn sáng 6:30", 3], ["07:50", "Thiền chung 8:00", 9], ["09:05", "Metta 9:10", 3], ["11:00", "Ăn trưa 11:00", 3], ["13:20", "Thiền chung 13:30", 9], ["14:35", "Pháp thoại 14:40", 3], ["17:30", "Ăn tối 17:30", 3], ["18:50", "Thiền chung 19:00", 3]]}
  ]},
  {"ten": "Khóa thiền trẻ em 1 ngày", "dungChoKhoaThien": true, "startIndex": 0, "may": "chuong", "hienThanhThoiGian": false, "ngay": [
   {"ten": "Ngày 1", "nhan": "", "chuong": [["05:00", "Dậy 5:00", 9], ["05:20", "Thiền chung 5:30", 9], ["07:00", "Ăn sáng 7:00", 3], ["09:25", "Họp đầu khóa 9:30", 3], ["10:30", "Tiết 2 10:35", 3], ["11:45", "Ăn trưa 11:45", 3], ["12:05", "Tiết 3 12:15", 6], ["13:00", "Tiết 4 13:05", 3], ["13:50", "Ôn tập 13:55", 3], ["14:40", "Tiết cuối và Metta 14:45", 3], ["17:30", "Ăn tối 17:30", 3], ["18:50", "Thiền chung 19:00", 3]]}
  ]},
  {"ten": "Nhạc thiền đường", "dungChoKhoaThien": false, "startIndex": 0, "may": "thien-duong", "hienThanhThoiGian": true, "ngay": [
   {"ten": "Ngày 1", "nhan": "", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG"], ["13:30", "Thiền chung 13:30", "THIEN_CHUNG_A"], ["19:00", "Thiền chung 19:00", "THIEN_CHUNG_B"]]}
  ]},
  {"ten": "Nhạc thiền đường: khóa 10 ngày", "dungChoKhoaThien": true, "startIndex": 1, "may": "thien-duong", "hienThanhThoiGian": true, "ngay": [
   {"ten": "Ngày -1", "nhan": "Chuẩn bị", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG#1"], ["13:30", "Thiền chung 13:30", "THIEN_CHUNG_A#1"], ["18:00", "Thiền chung 18:00", "THIEN_CHUNG_B#1"]]},
   {"ten": "Ngày 0", "nhan": "Ngày đến", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG#2"]]},
   {"ten": "Ngày 1", "nhan": "", "chuong": []},
   {"ten": "Ngày 2", "nhan": "", "chuong": []},
   {"ten": "Ngày 3", "nhan": "", "chuong": []},
   {"ten": "Ngày 4", "nhan": "Vipassana", "chuong": []},
   {"ten": "Ngày 5", "nhan": "", "chuong": []},
   {"ten": "Ngày 6", "nhan": "", "chuong": []},
   {"ten": "Ngày 7", "nhan": "", "chuong": []},
   {"ten": "Ngày 8", "nhan": "", "chuong": []},
   {"ten": "Ngày 9", "nhan": "", "chuong": []},
   {"ten": "Ngày 10", "nhan": "Metta", "chuong": []},
   {"ten": "Ngày 11", "nhan": "Ngày về", "chuong": []}
  ]},
  {"ten": "Nhạc thiền đường: khóa 3 ngày", "dungChoKhoaThien": true, "startIndex": 1, "may": "thien-duong", "hienThanhThoiGian": true, "ngay": [
   {"ten": "Ngày -1", "nhan": "Chuẩn bị", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG#1"], ["13:30", "Thiền chung 13:30", "THIEN_CHUNG_A#1"], ["18:00", "Thiền chung 18:00", "THIEN_CHUNG_B#1"]]},
   {"ten": "Ngày 0", "nhan": "Ngày đến", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG#2"]]},
   {"ten": "Ngày 1", "nhan": "", "chuong": []},
   {"ten": "Ngày 2", "nhan": "Vipassana", "chuong": []},
   {"ten": "Ngày 3", "nhan": "Metta, ngày về", "chuong": [["19:00", "Thiền chung 19:00", "THIEN_CHUNG_B#2"]]}
  ]},
  {"ten": "Nhạc thiền đường: khóa Satipatthana", "dungChoKhoaThien": true, "startIndex": 1, "may": "thien-duong", "hienThanhThoiGian": true, "ngay": [
   {"ten": "Ngày -1", "nhan": "Chuẩn bị", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG#1"], ["13:30", "Thiền chung 13:30", "THIEN_CHUNG_A#1"], ["18:00", "Thiền chung 18:00", "THIEN_CHUNG_B#1"]]},
   {"ten": "Ngày 0", "nhan": "Ngày đến", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG#2"]]},
   {"ten": "Ngày 1", "nhan": "", "chuong": []},
   {"ten": "Ngày 2", "nhan": "", "chuong": []},
   {"ten": "Ngày 3", "nhan": "Vipassana", "chuong": []},
   {"ten": "Ngày 4", "nhan": "", "chuong": []},
   {"ten": "Ngày 5", "nhan": "", "chuong": []},
   {"ten": "Ngày 6", "nhan": "", "chuong": []},
   {"ten": "Ngày 7", "nhan": "", "chuong": []},
   {"ten": "Ngày 8", "nhan": "Metta, ngày về", "chuong": [["19:00", "Thiền chung 19:00", "THIEN_CHUNG_B#2"]]}
  ]},
  {"ten": "Nhạc thiền đường: khóa 1 ngày, trẻ em", "dungChoKhoaThien": true, "startIndex": 0, "may": "thien-duong", "hienThanhThoiGian": true, "ngay": [
   {"ten": "Ngày 1", "nhan": "", "chuong": [["05:30", "Thiền chung sáng 5:30", "SANG_THIEN_DUONG#1"], ["19:00", "Thiền chung 19:00", "THIEN_CHUNG_B#1"]]}
  ]},
  {"ten": "Nhạc thiền đường: khóa 1 ngày (nối Ngày 11)", "dungChoKhoaThien": true, "startIndex": 0, "may": "thien-duong", "hienThanhThoiGian": true, "ngay": [
   {"ten": "Ngày 1", "nhan": "", "chuong": [["19:00", "Thiền chung 19:00", "THIEN_CHUNG_B#1"]]}
  ]}
 ]
}
```

## 7. Đề xuất cho bản app tới

Các mục này **chưa có trong app** và chỉ là gợi ý. Người viết code quyết định cách làm; phần đổi giao diện nên có mẫu màn hình để chủ dự án duyệt trước. Xếp theo thứ tự nên làm.

### 7.1. Nút chọn nhanh cho khóa 10 ngày (quan trọng nhất)

Hai lựa chọn thay đổi theo từng khóa, hiện phải sửa tay từng chuông:

| Lựa chọn | Mặc định | Tác dụng |
|---|---|---|
| Thiền chung chiều Ngày 1 | 14:30 | Chọn 14:00 thì ba chuông Ngày 1 đổi: 14:10→13:40, 14:20→13:50, 15:35→15:07 |
| Phát Doha sau ăn sáng | **Có** | Ngày 1–11 phát Doha lúc 6:34. Chọn Không thì chỉ còn 3 tiếng chuông |

**Hiện ở hai chỗ:**

1. **Lúc xếp khóa**, ngay dưới ngày nhập khóa.
2. **Màn Hôm nay**, từ Ngày 0 đến Ngày 1, một thẻ nhỏ phía trên danh sách chuông:

```
┌──────────────────────────────────────────┐
│ Khóa 10 ngày · Ngày 1                    │
│ Thiền chung chiều nay  [ 14:30 ] [ 14:00 ]│
│ Doha sau ăn sáng       [  Có  ] [ Không ]│
└──────────────────────────────────────────┘
```

Hiện từ Ngày 0 vì Doha Ngày 1 phát lúc 6:34 sáng, và người trực thường hỏi thiền sư từ tối Ngày 0. Sau Ngày 1 thẻ ẩn đi; Doha vẫn đổi được trong nút ⋮ của màn Hôm nay.

**Quy tắc:**

- Chỉ đổi khóa đang chạy, không đổi mẫu gốc. Khóa đang chạy đã có bản riêng (`Courses.ensureCopies`), nên ghi vào bản đó.
- Khóa chưa chạy thì chưa có bản riêng. Cần lưu lựa chọn vào lịch khóa (thêm cột ở `course_run`, ví dụ `options`), rồi áp vào lúc tạo bản riêng. Thêm cột phải kèm nâng phiên bản CSDL và sao lưu.
- Sau 13:40 Ngày 1 thì khóa nút đổi sang 14:00, vì chuông đầu đã qua giờ. Đã chọn 14:00 và chuông 13:40 đã kêu thì cũng không đổi ngược.
- Tắt Doha trước 6:30 thì có tác dụng ngay sáng đó. Tắt khi Doha đang phát thì hỏi có dừng luôn không. Bật lại sau 6:30 thì có tác dụng từ sáng hôm sau, và ghi rõ điều đó.
- Lúc xếp khóa mà chưa tải đủ 11 bài Doha thì báo còn thiếu mấy bài, có nút tải ngay.
- Người dùng đã sửa hoặc xóa chuông liên quan thì không tự ghi đè: hỏi lại, hoặc ẩn lựa chọn đó.
- Có Hoàn tác. Khóa có "Bảo vệ bằng mật khẩu" thì vẫn hỏi như khi sửa chuông.
- Bell Remote có cùng hai lựa chọn.

### 7.2. Open GS: nhạc cloud mã hóa trong nhóm Group Sittings

Open GS chỉ là **một bài nhạc trên cloud** như các bài Group Sittings khác: cần thì tải về, không cài sẵn trong app. Khác một điểm: file luôn mã hóa, cả trên mạng lẫn trong máy. **App có sẵn khóa giải.**

**Đã làm:** bài mã hóa đã ở trên cloud. App chưa thấy bài này, vì chưa khai trong `list.json`.

| | |
|---|---|
| Bài mã hóa | Kho `vipassana-bell-data`, `audio/group-sittings/00 GS Opening.enc`, 4.761.308 byte |
| SHA-256 của file mã hóa | `7be51bda45e655e9591960937f8110a14fdc732ce0f43ddc6c9df6c978a5f01a` |
| Kiểu mã hóa | AES-256-GCM. File gồm: 12 byte IV, bản mã, 16 byte tag |
| Khóa giải | Không ghi ở bản này vì kho GitHub công khai. Lấy ở file bàn giao riêng của chủ dự án, hoặc kho **riêng** `vipassana-khoa-rieng`, `khoa-giai/open-gs.json`, trường `khoaBase64` |
| Bản gốc | Giữ nguyên ở kho riêng: `khoa-1-ngay/D01_1430_GS_eng-vie_1d.mp3`, dài 4:56 |

**Việc còn lại trong app:**

1. **Đưa khóa vào app lúc build.** Thêm khóa vào GitHub Secrets, tên `OPEN_GS_KEY`; thêm vào `env:` của bước build trong `build.yml`; đọc trong `app/build.gradle.kts` bằng `System.getenv` rồi `buildConfigField`, giống cách đang làm với `ADMIN_DEFAULT_PASSWORD`. **Không ghi khóa vào mã nguồn hay log build**, vì kho GitHub đang công khai. Bản build thiếu khóa thì ẩn bài này. Giải mã:

   ```kotlin
   val b = file.readBytes()
   val key = SecretKeySpec(Base64.decode(BuildConfig.OPEN_GS_KEY, Base64.NO_WRAP), "AES")
   val c = Cipher.getInstance("AES/GCM/NoPadding")
   c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, b, 0, 12))
   val mp3 = c.doFinal(b, 12, b.size - 12)   // SHA-256: a0fa0355…aed7, 4.761.280 byte
   ```

2. **Khai bài trong `list.json`** ở một khóa mới, ví dụ `"protected"`, không đưa vào `groups`: app bản cũ chỉ đọc `groups`, thấy bài này sẽ tải về mà không phát được. Phải khai `duration` là `4:56`, vì không đọc được độ dài từ file mã hóa.
3. **Hiện trong nhóm Group Sittings**, tên "Mở đầu thiền chung" (Group sitting opening).
4. **Lúc phát thì giải mã trong bộ nhớ** (file dưới 5 MB) rồi đưa cho máy phát qua `MediaDataSource`. Không ghi bản đã giải ra bộ nhớ máy. Chỗ mở file để phát là `RingService.play`; chỗ đọc độ dài là `Maint.playableDuration`.
5. Thiếu bài hoặc giải mã lỗi thì bỏ qua Open GS, chanting vẫn kết thúc 6:35. Không đánh chuông thay trong thiền đường.

Bản sao lưu đã bỏ qua nhạc kho (file tên `kho_…`), nên bài này không lọt ra ngoài.

**Giới hạn:** cách này chặn người tải link hoặc chép file từ máy. Không chặn được người biết mổ app để lấy khóa. Nếu lộ khóa: mã hóa lại bằng khóa mới, đặt tên file mới, rồi ra bản app mới.

### 7.3. Ngày cuối khóa tự về chuông ngày thường

Thêm vào mẫu khóa một ô "Ngày cuối, từ mấy giờ chạy lại ngày thường". Khóa 10 ngày để **8:00**: sau chuông ăn sáng và Doha, qua chuông 7:00 của ngày thường. Nếu có khóa 1 ngày nối vào Ngày 11 thì khóa đó được ưu tiên. Làm xong thì bỏ được bước bấm Dừng khóa ở mục 2.1.

### 7.4. Xếp khóa một lần cho cả hai máy

Khi xếp khóa 10 ngày trên máy chuông bằng Bell Remote, hỏi luôn: xếp "Nhạc thiền đường: khóa 10 ngày" cùng ngày cho máy thiền đường. Nếu quên, máy thiền đường sẽ phát nhạc ngày thường giữa khóa.

### 7.5. Tự tính chuông thiền ngắn cuối ngày

App giữ **độ dài pháp thoại của từng ngày**, còn giờ chuông do app tính theo công thức mục 1.4. Người dùng không phải tự cộng giờ.

```
┌──────────────────────────────────────────┐
│ Pháp thoại tối · Khóa 10 ngày            │
│ Bắt đầu 19:10 · nghỉ 5 phút              │
│ Ngày 1   71:55   →  chuông 20:27         │
│ Ngày 2   72:10   →  chuông 20:28         │
│ Ngày 3   70:02   →  chuông 20:26         │
└──────────────────────────────────────────┘
```

- Sửa được độ dài từng ngày, giờ bắt đầu và số phút nghỉ. Đổi số nào thì chuông của ngày đó đổi theo, kể cả giờ trong tên chuông.
- Chọn file pháp thoại trong máy thì app tự đọc độ dài, khỏi gõ tay. Chỉ đọc độ dài, không phát.
- Hôm nào pháp thoại bắt đầu muộn: ở màn Hôm nay có nút "Pháp thoại bắt đầu lúc này", app tính lại riêng chuông tối đó.
- Người dùng đã tự sửa giờ chuông này thì giữ giờ của họ, và hỏi trước khi tính lại.
- Ngày không có thiền ngắn (Ngày 10, ngày về) thì để trống độ dài, không tạo chuông.

### 7.6. Mẫu có sẵn trong màn "Tạo mẫu khóa"

Màn này đã có mục "Bắt đầu từ" để chép một chương trình đang có. Đề xuất thêm các mẫu của tài liệu này vào danh sách đó, chia hai nhóm: Máy chuông và Máy thiền đường. Được ba việc:

- Máy đang dùng lấy được mẫu mới mà không bị ghi đè chương trình cũ.
- Người dùng sửa hỏng hoặc xóa mẫu thì tạo lại được.
- Máy thiền đường chỉ tạo mẫu nhạc khi cần, máy chuông không phải tải nhạc thừa.

Trùng tên thì thêm "(2)" như `ProgramCopy.uniqueName`; khi dịch tên phải bỏ qua đuôi này.
