# Icon mới cho bản 1.6

Chủ dự án chọn **phương án 1** ngày 24/12/2026 (nguyên văn: "phương án 1 nhé"). Cả 2 app nền xanh đen, hình vàng đồng.

![Phương án 1, đã chọn](phuong-an-1-da-chon.png)

| File | Là gì |
|---|---|
| `chuong/`, `remote/` | Ảnh icon đủ 5 cỡ, kèm bản một màu cho Android 13 trở lên |
| `mau-goc.png` | Mẫu chủ dự án gửi |
| `tao-icon.py` | Tạo lại ảnh: `python3 tao-icon.py mau-goc.png <thư mục ra>` |
| [`phuong-an-2.png`](phuong-an-2.png) | Phương án không chọn, giữ để xem lại |

**Đưa vào app (Bước 1 của kế hoạch):** chép `chuong/mipmap-*` vào `app/src/main/res/`, `remote/mipmap-*` vào `app/src/remote/res/`. Tên và cỡ file giống icon đang dùng nên không phải sửa `ic_launcher.xml`; `IconTest` vẫn áp dụng.

Icon không đổi theo bộ màu Cổ điển hay Hiện đại.
