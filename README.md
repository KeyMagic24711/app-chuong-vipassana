# Chuông Thiền

App Android báo chuông theo giờ cho khóa thiền Vipassana. Giai đoạn 1: lõi chuông.

- Kotlin, Jetpack Compose, Room. Android 8 trở lên (minSdk 26), targetSdk 35.
- Dựng APK bằng GitHub Actions (`.github/workflows/build.yml`), mỗi lần đẩy lên nhánh `main`.
- Khóa ký lấy từ secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Mọi bản phải ký cùng một khóa để cài đè giữ dữ liệu.
- Nhạc chuông có sẵn trong `app/src/main/res/raw/` hiện là âm thanh tạm, sẽ thay bằng 4 file thật.
