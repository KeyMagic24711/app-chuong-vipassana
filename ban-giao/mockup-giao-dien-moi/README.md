# Giao diện mới cho 2 app: 2 bộ đề xuất (CHƯA DUYỆT, CHƯA CODE)

> **Đã có mẫu mới hơn (24/12/2026).** Bản 1.6 làm theo [`../ban-1.6/mockup/README.md`](../ban-1.6/mockup/README.md). Trang này chỉ để xem lại.

Ngày 20/12/2026. AI vẽ bằng skill `ui-ux-pro-max` (có sẵn trong kho ở `.claude/skills/ui-ux-pro-max/`). Chủ dự án đang chọn; **chưa được sửa code** khi chủ dự án chưa duyệt.

## Chủ dự án yêu cầu (nguyên văn, theo thứ tự)

1. "Dựa vào cái vừa cài thiết kế giao diện lại mẫu 1 vai f giao diện nhé". AI vẽ lại icon phương án 1 (nền xanh than, vàng đồng) và giao diện theo bộ màu cũ. **Chủ dự án không chọn hướng này**, nên không đưa lên kho.
2. "không tham khảo màu của app cũ hay là icon cũ. Hãy tự suy luật 1 bộ hoàn toàn mưới luôn maug sắc vaung cnhuw giao dinej mới haonf toàn không liên quan gì đến phần cũ / chỉ dựa vào dề cài app này là app chung dùng cho trung tâm thiền". Kết quả: bộ **"Rêu và Đá"**.
3. "thêm 1 bộ khác với điều kheienj tien qiuyrrt slaf apahir hiện đại" (thêm một bộ khác, điều kiện tiên quyết là phải hiện đại). Kết quả: bộ **"Bình Minh"**.

## Các file

| File | Nội dung |
|---|---|
| `ru-va-da.html`, `ru-va-da.png` | Bộ 1 "Rêu và Đá": 8 luật, bảng màu tối và sáng, icon, 7 màn (A–G) |
| `binh-minh.html`, `binh-minh.png` | Bộ 2 "Bình Minh": 8 luật, bảng màu tối, sáng và 4 màu trời, icon, 7 màn (A–G) |

File HTML lấy phông chữ từ Google Fonts (cần mạng). Ảnh PNG xem được không cần mạng.

## Tóm tắt 2 bộ

| | Rêu và Đá | Bình Minh |
|---|---|---|
| Tinh thần | Tĩnh, ấm, mộc | Hiện đại, kiểu Android mới (Material 3 Expressive), bố cục ô ghép (bento) |
| Nền tối | Than gỗ #161513 | Đen sâu #0B0B0D |
| Nền sáng | Giấy #F4F1EA | Xám nhạt #F4F4F6 |
| Màu thao tác | Rêu (#9DBA9F tối, #3E5C48 sáng) | Bạc hà (#7EE0C3 tối, #0B7A62 sáng) |
| Màu nhấn | Đất nung, chỉ cho chuông sắp kêu, đang kêu | Màu trời theo giờ của chuông (đêm, bình minh, ban ngày, hoàng hôn) |
| Đỏ | Chỉ lỗi và Dừng | Chỉ lỗi và Dừng |
| Phông | Lora (tiêu đề, giờ) + Be Vietnam Pro (nội dung) | Plus Jakarta Sans (một phông) |
| Hôm nay | Vòng tròn đồng hồ ngày + chuông nhóm theo buổi | Ô lớn màu trời + ô nhỏ (tiến độ khóa, đã kêu, Tạm tắt, Âm lượng) + danh sách viên bo tròn |
| Chuông đang kêu | Nút Dừng tròn 132 giữa màn, gợn sóng | Cả màn là bầu trời, giờ cỡ 84, nút Dừng rộng hết màn cao 76 |
| Icon | Chuông nét trên nền rêu / nền than | Chuông trắng đặc trên trời bình minh / khung bo tròn trên nền đen |

Cả hai: chữ tương phản tối thiểu 4,5 : 1 (đã tính, ghi trong file), nút tối thiểu 48dp, trạng thái máy ở Bell Remote luôn có chữ và biểu tượng, thanh 4 mục ở đáy (Hôm nay, Lịch khóa, Chương trình, Cài đặt) thay cho ngăn kéo ☰. Quản trị vẫn chỉ mở bằng chạm 10 lần dòng Phiên bản. Chức năng, dữ liệu, câu chữ trên nút phải giữ nguyên (xem luật bên dưới: 6 chỗ mockup vẽ vượt mã).

## Thứ tự: app chuông trước, Bell Remote chưa làm

Chủ dự án dặn (nguyên văn): "Làm app chương trước còn ảpemot thì chưa làm gì ảc nhé". Chỉ làm giao diện mới cho app chuông (Vipassana Bell). Bell Remote giữ nguyên, không vẽ thêm, không sửa mã, cho tới khi chủ dự án bảo làm. Các màn F, G (Bell Remote) trong 2 bộ mockup chỉ để tham khảo.

## LUẬT: chỉ thiết kế lại giao diện, KHÔNG thêm tính năng

Chủ dự án dặn (nguyên văn): "Lưu ý là bảo nó đọc code rồi thiết kế giao diện mới cho app chứ không phải lại bịa thêm tính năg mà code chưa có".

Nghĩa là: đọc mã trước, giao diện mới chỉ trình bày lại đúng những gì app đang có (màn, nút, dữ liệu, câu chữ). Được đổi màu, phông, bố cục, vị trí nút; không được thêm chức năng, dữ liệu hay hành vi mới.

AI vẽ 2 bộ này đã đối chiếu với mã (20/12/2026) và thấy **6 chỗ vẽ vượt quá mã hiện có**. Khi làm tiếp phải bỏ hoặc sửa các chỗ này cho khớp mã, trừ khi chủ dự án duyệt riêng từng mục như một tính năng mới:

| # | Chỗ trong mockup | Mã hiện có |
|---|---|---|
| 1 | "Tiếng 2 / 3" trên màn chuông đang kêu (cả 2 bộ) | `RingActivity` không biết đang ở tiếng thứ mấy; chỉ có tên chuông, "Đang phát qua …", âm lượng, nút DỪNG |
| 2 | Các vạch nhảy theo tiếng chuông (Bình Minh, màn C) | Không có hình nhảy theo âm thanh |
| 3 | Giao diện "Tự đổi theo giờ (tối từ 18:00 đến 6:00)" (Rêu và Đá, màn E) | Chỉ có 3 lựa chọn: Theo máy, Sáng, Tối. Nút "Tự động" ở Bình Minh màn E phải ghi là "Theo máy" |
| 4 | Bell Remote tự xếp máy đang kêu hoặc có vấn đề lên đầu (cả 2 bộ, màn F) | Danh sách giữ thứ tự máy chủ trả về, không sắp xếp |
| 5 | Ô "Đã kêu hôm nay 2 / 12" ở Hôm nay (Bình Minh, màn A) và "2 / 2 đã kêu" theo buổi (Rêu và Đá) | Hôm nay không đếm số chuông đã kêu (Lịch sử có ghi từng lần kêu, nhưng màn Hôm nay không dùng) |
| 6 | Dải ngày cuộn ngang trên Lịch khóa, bấm một ngày để xem chuông ngày đó (Bình Minh, màn D) | Lịch khóa là danh sách khóa; xem chuông theo ngày đi qua màn khóa/chương trình |

Không vượt mã (chỉ trình bày lại): đếm ngược "còn … phút" (đã có ở Hôm nay), Tạm tắt (đang nằm trong menu ⋮ của Hôm nay, được đưa ra ô bấm nhanh), âm lượng, trạng thái máy ở Bell Remote (đang kêu, tạm tắt đến, pin, liên lạc lần cuối, cần cập nhật), 4 nút Dừng chuông, Tạm tắt, Âm lượng, Thử chuông của Bell Remote, nhóm chuông theo buổi, vòng tròn đồng hồ ngày (vẽ từ giờ các chuông có sẵn), thanh 4 mục thay ngăn kéo.

## Đang chờ chủ dự án quyết

1. Chọn "Rêu và Đá", "Bình Minh", hay gộp ý của cả hai (AI đã gợi ý: màu trời của Bình Minh + danh sách theo buổi của Rêu và Đá).
2. Có đổi icon theo bộ được chọn không.
3. Các mục nhỏ: giao diện tự chuyển tối theo giờ; thanh 4 mục ở đáy thay ngăn kéo.

## Khi đã duyệt: việc phải làm (gợi ý, không tự làm khi chưa duyệt)

- Vẽ thêm mockup cho các màn chưa có (sửa chuông, chương trình, Quản trị, các hộp hỏi) nếu chủ dự án muốn xem trước.
- Bộ màu mới thay `LightPal`, `DarkPal` trong `app/src/main/java/vn/chuongthien/app/ui/Theme.kt` (giữ cấu trúc `Pal` để không phải sửa từng màn).
- Phông: tải file phông (giấy phép SIL OFL, được đóng gói vào app) vào `app/src/main/res/font/`, khai báo trong `Typography` của `Theme.kt`.
- Ngăn kéo ☰ ở `MainActivity.kt` chứa cả Hướng dẫn, Ngôn ngữ, Giao diện: chuyển các mục này vào Cài đặt trước khi bỏ ngăn kéo.
- Icon: vẽ lại dạng vector (adaptive icon: nền, hình, bản một màu) cho cả `app/src/main/res` và `app/src/remote/res`; sửa `IconTest`.
- Test giao diện (Robolectric, máy ảo) tìm theo chữ: đổi bố cục thì cập nhật test cho đúng, không xóa hay tắt test.
- Không đổi dữ liệu nên không cần migration Room; versionCode vẫn phải tăng.
