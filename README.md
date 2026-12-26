<div align="center">

# 🔔 Vipassana Bell

**Ứng dụng chuông hẹn giờ cho thiền viện và khóa thiền Vipassana — chạy trên điện thoại Android, không cần mạng.**

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Ngôn ngữ](https://img.shields.io/badge/Giao%20di%E1%BB%87n-Ti%E1%BA%BFng%20Vi%E1%BB%87t%20%2F%20English-1F2A44)
![Quyền riêng tư](https://img.shields.io/badge/Không%20quảng%20cáo-Không%20theo%20dõi-C29B57)

<img src="docs/anh/01-hom-nay-sang.jpg" width="200"> <img src="docs/anh/03-khoa-10-ngay-sang.jpg" width="200"> <img src="docs/anh/17-chuong-dang-keu-sang.jpg" width="200"> <img src="docs/anh/01-hom-nay-toi.jpg" width="200">

</div>

---

## ✨ App làm được gì

| | |
|---|---|
| 🕰️ **Chuông đúng giờ** | Hẹn bằng đồng hồ báo thức của Android, kêu cả khi máy khóa màn hình, để im lặng hay để yên cả đêm. |
| 📋 **Hôm nay** | Khoảng 10 chuông trên một màn, chuông kế tiếp tô màu. Dời giờ các chuông còn lại, đánh chuông ngay, đánh bù chuông lỡ, có Hoàn tác. |
| 📅 **Khóa thiền** | Xếp trước các khóa trên lịch tháng; tới ngày app tự chạy, hết khóa tự về **Chế độ mặc định**. Các ngày giống nhau gom thành một kiểu ngày, sửa một lần là đổi hết. |
| 🎵 **Nhạc chuông và bài tụng** | 1, 3, 6, 9 tiếng chuông có sẵn, kho âm thanh trên mạng, thêm file riêng. Chuông xong phát thêm một bài, hoặc mỗi ngày một bài. |
| 🎧 **Chuông kêu ở đâu** | Loa điện thoại, hoặc chỉ loa Bluetooth và tai nghe; mất kết nối thì tự về loa máy để không lỡ chuông. |
| 🛡️ **Kiểm tra máy** | Kiểm quyền, pin, âm lượng, nhạc và mở đúng chỗ để sửa. App tự kiểm mỗi sáng và chiều hôm trước khóa. |
| 🕯️ **Màn trực** | Đồng hồ to và chuông kế tiếp, cho máy đặt cố định ở thiền đường. |
| 🔐 **Chống bấm nhầm** | Một mã PIN 4 số khi sửa. Xem lịch và nút DỪNG không bao giờ hỏi. |
| 💾 **Sao lưu và đổi máy** | Tự lưu mỗi ngày khi có thay đổi, xuất và nhập file, sao lưu cloud. |
| 🎨 **3 bộ màu** | Cổ điển, Hiện đại và Bầu trời (đổi dần theo giờ trong ngày), mỗi bộ có Sáng, Tối, Theo máy. |
| 🌐 **Tiếng Việt / English** | Đổi ngay trong Cài đặt, không cần cài lại. |
| 📡 **Bell Remote** | App riêng trên điện thoại mang theo người: đánh và dừng chuông, dời giờ, sửa lịch, nhận báo khi máy chuông lỡ chuông hay yếu pin. |

## 📲 Cài đặt

1. Vào mục [**Releases**](../../releases), tải file `VipassanaBell-….apk` mới nhất về điện thoại. Điện thoại dùng để điều khiển từ xa thì tải thêm `BellRemote-….apk` (từ bản 1.4).
2. Mở file APK. Nếu Android báo chặn, bấm **Cài đặt** → bật **Cho phép từ nguồn này** (cài ứng dụng không rõ nguồn gốc) → quay lại bấm **Cài đặt**.
3. Mở app lần đầu: làm theo 3 bước để cho phép thông báo, báo thức chính xác, bỏ tối ưu pin… Làm hết để chuông kêu đúng giờ.

> Bản mới ký cùng khóa với bản cũ nên **cài đè được, giữ nguyên dữ liệu**.

## 🧭 Các màn chính

| Hôm nay | Khóa thiền | Cài đặt | Chế độ tối |
|---|---|---|---|
| <img src="docs/anh/01-hom-nay-sang.jpg" width="180"> | <img src="docs/anh/02-chuong-trinh-sang.jpg" width="180"> | <img src="docs/anh/08-cai-dat-sang.jpg" width="180"> | <img src="docs/anh/01-hom-nay-toi.jpg" width="180"> |

## 🔒 Quyền riêng tư

Không quảng cáo, không theo dõi, không cần tài khoản. Chương trình chuông, lịch và nhạc nằm trên máy. App chỉ dùng mạng để tải nhạc, cập nhật, sao lưu cloud và nhận lệnh từ Bell Remote (tắt được); không có mạng chuông vẫn kêu đúng giờ.

## 🛠️ Dựng từ mã nguồn

```bash
# Cần JDK 17 và Android SDK 35
gradle assembleChuongDebug assembleRemoteDebug   # APK debug: app/build/outputs/apk/
gradle lintChuongDebug testChuongDebugUnitTest testRemoteDebugUnitTest   # lint, test Robolectric và ảnh chụp Roborazzi (app/build/shots/)
gradle connectedChuongDebugAndroidTest     # test giao diện trên máy thật hoặc máy ảo
```

- **Kotlin + Jetpack Compose (Material 3)**, dữ liệu Room, hẹn giờ bằng `AlarmManager.setAlarmClock`, phát chuông bằng foreground service.
- **GitHub Actions**: `Dựng APK` (nhánh main: dựng APK release đã ký, tạo bản phát hành) và `Kiểm thử` (các nhánh khác: lint, unit test, ảnh chụp, test giao diện trên máy ảo Android 14).
- Khóa ký nằm trong secret của kho, không có trong mã nguồn.

---

<div align="center"><sub>Làm cho Công ty CP Cung ứng Nhân lực Tâm Đức · Sādhu sādhu sādhu 🙏</sub></div>
