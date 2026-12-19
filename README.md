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
| 📅 **Lịch khóa thiền** | Xếp trước các khóa (Khóa 10 ngày…); tới ngày app tự chạy chương trình chuông của khóa, hết khóa tự về **Chế độ mặc định**. |
| ▶️ **Bắt đầu khóa ngay** | Khóa đã bắt đầu mà chưa xếp lịch: chọn chương trình và "hôm nay là Ngày mấy" là xong. |
| 🔁 **Chương trình nhiều ngày chạy vòng** | Chế độ mặc định có thể có nhiều ngày, chạy vòng; sau mỗi khóa bắt đầu lại từ Ngày 1. |
| ⏸️ **Tạm tắt chuông** | 1 giờ, đến một chuông, hết hôm nay hoặc chọn giờ — báo rõ những chuông sẽ bị bỏ. |
| 🎵 **Nhạc chuông & bài tụng** | 1/3/6/9 tiếng chuông có sẵn, thêm file nhạc riêng; chương trình *Thiền chung* có thanh tua bài tụng. |
| 🎧 **Loa và tai nghe** | Chọn phát ra loa ngoài hay chỉ ra tai nghe/loa Bluetooth; mất kết nối thì tự quay về loa máy để không lỡ chuông. |
| 🛡️ **Khắc phục sự cố** | Kiểm tra quyền, pin, tự khởi động… và mở đúng chỗ cài đặt để sửa. |
| 💾 **Sao lưu tự động** | 0h mỗi ngày, chỉ khi dữ liệu thay đổi, giữ 7 bản; xuất/nhập file khi đổi máy. |
| 🔐 **Quản trị** | Mật khẩu bảo vệ khóa đang chạy; chế độ *Sửa nhanh* cho người trực. |
| 🌗 **Sáng / Tối** | Theo máy hoặc chọn tay. |
| 🌐 **Tiếng Việt / English / Theo máy** | Đổi ngay trong Cài đặt hoặc menu, không cần cài lại; Android 13+ còn đổi được ở *Cài đặt máy › Ứng dụng › Ngôn ngữ*. Thông báo, ngày tháng, tên nhạc có sẵn đổi theo. |
| 📡 **Điều khiển từ xa (1.4)** | App riêng **Bell Remote** trên điện thoại xem và sửa chương trình, chuông, lịch khóa thiền của các máy chuông qua mạng; dừng chuông, thử chuông, tạm dừng, cập nhật từ xa. Máy chuông tắt được ở *Quản trị › Điều khiển từ xa*. |

## 📲 Cài đặt

1. Vào mục [**Releases**](../../releases), tải file `VipassanaBell-….apk` mới nhất về điện thoại. Điện thoại dùng để điều khiển từ xa thì tải thêm `BellRemote-….apk` (từ bản 1.4).
2. Mở file APK. Nếu Android báo chặn, bấm **Cài đặt** → bật **Cho phép từ nguồn này** (cài ứng dụng không rõ nguồn gốc) → quay lại bấm **Cài đặt**.
3. Mở app lần đầu: màn **Thiết lập ban đầu** hướng dẫn cho phép thông báo, báo thức chính xác, bỏ tối ưu pin… Làm hết để chuông kêu đúng giờ.

> Bản mới ký cùng khóa với bản cũ nên **cài đè được, giữ nguyên dữ liệu**.

## 🧭 Các màn chính

| Hôm nay | Chương trình chuông | Cài đặt | Chế độ tối |
|---|---|---|---|
| <img src="docs/anh/01-hom-nay-sang.jpg" width="180"> | <img src="docs/anh/02-chuong-trinh-sang.jpg" width="180"> | <img src="docs/anh/08-cai-dat-sang.jpg" width="180"> | <img src="docs/anh/01-hom-nay-toi.jpg" width="180"> |

## 🔒 Quyền riêng tư

Không quảng cáo, không theo dõi, không gửi dữ liệu đi đâu. Mọi chương trình chuông, lịch và nhạc nằm trên máy (và trong file sao lưu do anh chọn chỗ lưu). App không cần quyền Internet.

## 🛠️ Dựng từ mã nguồn

```bash
# Cần JDK 17 và Android SDK 35
./gradlew assembleDebug          # APK debug: app/build/outputs/apk/debug/
./gradlew lintDebug testDebugUnitTest   # lint, test Robolectric và ảnh chụp Roborazzi (app/build/shots/)
./gradlew connectedDebugAndroidTest     # test giao diện trên máy thật hoặc máy ảo
```

- **Kotlin + Jetpack Compose (Material 3)**, dữ liệu Room, hẹn giờ bằng `AlarmManager.setAlarmClock`, phát chuông bằng foreground service.
- **GitHub Actions**: `Dựng APK` (nhánh main: dựng APK release đã ký, tạo bản phát hành) và `Kiểm thử` (các nhánh khác: lint, unit test, ảnh chụp, test giao diện trên máy ảo Android 14).
- Khóa ký nằm trong secret của kho, không có trong mã nguồn.

---

<div align="center"><sub>Làm cho Công ty CP Cung ứng Nhân lực Tâm Đức · Sādhu sādhu sādhu 🙏</sub></div>
