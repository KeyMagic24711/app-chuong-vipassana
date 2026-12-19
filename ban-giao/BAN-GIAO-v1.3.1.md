# Bàn giao bản 1.3.1 (nhánh `ban-1.3.1`)

Kế hoạch: `ban-giao/KE-HOACH-v1.3.1.md` (quy tắc, 25 mục đã chốt, thứ tự làm). Bản rà soát mã: `ban-giao/ra-soat-v1.3-claude.md`. Câu lệnh tiếp quản: `ban-giao/LENH-TIEP-TUC.md`.

## Đang ở đâu (cập nhật mỗi lần đẩy; lần cuối: 19/12/2026, CHƯA ĐƯỢC VIẾT MÃ)

**CHƯA ĐƯỢC VIẾT MÃ.** Danh sách bản 1.3.1 (25 mục) đã chốt ngày 19/12/2026. Kế hoạch bản 1.4 (điều khiển từ xa, app Bell Remote) đã nói và ghi ở nhánh `ban-1.4` (`ban-giao/BAN-GIAO-v1.4.md`, `ban-giao/KE-HOACH-v1.4.md`); 1.4 làm sau khi 1.3.1 phát hành. Đang chờ lệnh "tiến hành".

**Cần biết:** Kiểm thử mốc trên mã v1.3 ngày 19/12/2026 không đạt (38 test giao diện Robolectric treo, xem Lần 0b), dù cùng mã ngày 18/12 xanh. Việc đầu tiên sau lệnh "tiến hành" là tìm nguyên nhân (Bước 0 của kế hoạch).

Trước đó chỉ ghi nhận: không đẩy mã, không dựng bản, không triển khai Worker.

**Nguyên văn yêu cầu (19/12/2026):**

```
OK nhé tọa luôn phương án kế ahojc code bản 1.3.1 từng bước 1 cái nào trước sau rõ ràng nhé, kiểm thử luôn đâte lên ghithub keiemr chứ không keiemr ở máy.

luôn cập nhật tiến độ hay ghi chép tương tụ nahnhs  ban 1.3

tạo nhánh kois trước đẩy ekes ahicj lên nwhugn chưa đực code tôi sẽ nói bản 1.4 đã rồi báo thujwcj hiện mưới được code
```

Hiểu là: (1) lập kế hoạch viết mã bản 1.3.1 theo từng bước, rõ cái nào trước cái nào sau; (2) kiểm thử bằng cách đẩy lên GitHub (workflow "Kiểm thử"), không kiểm ở máy; (3) luôn ghi tiến độ như nhánh `ban-1.3`; (4) tạo nhánh trước, đẩy kế hoạch lên nhánh; chưa viết mã cho tới khi nói xong kế hoạch 1.4 và báo thực hiện.

**Việc tiếp theo:** ô [ ] đầu tiên ở mục 4 của kế hoạch.

## Lần 0, 19/12/2026: tạo nhánh, đẩy kế hoạch (không đổi mã)

- Tạo nhánh `ban-1.3.1` từ đầu nhánh `ban-1.3` (commit `9b5dabb`, đúng tag `v1.3`).
- Thêm `ra-soat-v1.3-claude.md` (rà soát toàn bộ mã bản 1.3, kèm quyết định từng mục), `KE-HOACH-v1.3.1.md`, file này. Sửa `LENH-TIEP-TUC.md` cho bản 1.3.1.
- Đóng hồ sơ 1.3 trong `BAN-GIAO-v1.3.md`: Lần 12d xanh cả 3 job (run 50220948611), Dựng APK run 50222156100, release `v1.3` là Latest có `VipassanaBell-1.3.apk` (18/12/2026). Đọc từ GitHub ngày 19/12/2026.
- Đẩy riêng tài liệu theo yêu cầu trên (ngoại lệ của quy tắc "không đẩy riêng phần ghi bàn giao").
- Kiểm thử của lần đẩy này chạy trên mã v1.3 nguyên trạng, làm mốc cho 1.3.1. Kết quả (ghi ở Lần 0b): run 50469484475 (19/12/2026, chạy lúc 09:13 UTC) **không đạt**: Test Worker và Test giao diện trên máy ảo xanh; job "Dựng, lint, unit test" bị hủy vì quá 45 phút. 38 test giao diện chạy bằng Robolectric (từ `LockUiTest` trở đi theo thứ tự tên: `LockUiTest`, `LuongChinhTest`, `RaSoatThu5Test`, `SuaGiaoDienTest`, `TenHienThiTest`, `ThemChuongTest`, `UndoTest`, `UpdaterTest`) lỗi cùng một kiểu `AppNotIdleException: Compose did not get idle … in 60 SECONDS`, mỗi test chờ 60 giây. Cùng mã ở Lần 12d (18/12/2026, chạy lúc 03:56 UTC) xanh, cùng ảnh máy chạy (ubuntu-26.04, 20261214.36.1) và Java 17. Chưa rõ nguyên nhân: nghi phụ thuộc ngày giờ chạy hoặc một test trước đó để lại việc chạy mãi trong cùng JVM.

## Lần 0b, 19/12/2026: trỏ sang kế hoạch 1.4, ghi kết quả mốc (không đổi mã)

- Chủ dự án đã nói kế hoạch bản 1.4 (điều khiển từ xa, app Bell Remote). Ghi ở nhánh mới `ban-1.4` (tạo từ commit này): `BAN-GIAO-v1.4.md`, `KE-HOACH-v1.4.md`. Bản 1.4 làm sau khi 1.3.1 phát hành.
- Sửa "Đang ở đâu", `KE-HOACH-v1.3.1.md` (ô chờ kế hoạch 1.4, việc chủ dự án, Bước 0, rủi ro 6) và `LENH-TIEP-TUC.md` (trỏ sang nhánh `ban-1.4`).
- Ghi kết quả mốc của Lần 0 ở trên và thêm việc tìm nguyên nhân 38 test treo vào Bước 0 của kế hoạch.
- Đẩy cùng lúc với nhánh `ban-1.4` trong một lệnh đẩy; cả hai chỉ có tài liệu.
