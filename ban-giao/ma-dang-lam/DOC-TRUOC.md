# Mã đang sửa dở (chưa dựng, chưa kiểm tra)

Phần mã sửa theo mockup ở tài khoản cũ, làm tới 13/12/2026 14:55 thì anh bảo tạm dừng. Chưa từng dựng APK, có thể chưa biên dịch được.

- `0001-phan-du-lieu.patch` (commit be56d85): song ngữ (Lang.kt, hàm `tr(vi, en)`), Db.kt lên version 4 (Program.startIndex, startPinned, groupSit cho Thiền chung; MIGRATION_3_4), Chế độ mặc định không bắt buộc (`Plan.EMPTY`, `defaultProgramId = 0` là không có), Courses tính ngày đầu theo ngày bắt đầu khóa và `startNow`, Prefs thêm lang, askPassword, quickEdit, mật khẩu quản trị mã hóa bằng Android Keystore để xem lại được, Backup.autoList.
- `0002-mau-va-bieu-tuong.patch` (commit 10312ad): màu sáng/tối theo mockup (Theme.kt), bộ biểu tượng dùng chung (Ico.kt).
- `sua-theo-mockup.bundle`: cùng 2 commit ở dạng git bundle.

Cách lấy về, từ nhánh `main` (commit 68757ef):

```
git checkout -b sua-theo-mockup origin/main
git am ban-giao/ma-dang-lam/0001-phan-du-lieu.patch ban-giao/ma-dang-lam/0002-mau-va-bieu-tuong.patch
```

hoặc `git fetch ban-giao/ma-dang-lam/sua-theo-mockup.bundle sua-theo-mockup:sua-theo-mockup`.

Lưu ý: phần này làm TRƯỚC các ý ngày 14/12/2026, nên còn coi Chế độ mặc định là 1 ngày và Hôm nay còn theo ngày lịch. Phải sửa tiếp theo `../tai-lieu/thay-doi-14-12-2026.md` và `../tai-lieu/doi-chieu-ma-0.1.10.md`.
