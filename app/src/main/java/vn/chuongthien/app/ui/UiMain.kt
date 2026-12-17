package vn.chuongthien.app.ui

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

/**
 * Luồng để đổ dữ liệu (Room, StateFlow) vào màn hình: luôn là luồng chính.
 *
 * Trên máy thật thì collectAsState vốn chạy ở luồng chính. Nhưng khi chạy test, Compose chạy hiệu ứng bằng
 * bộ điều phối "Unconfined", nên giá trị mới được ghi ở chính luồng phụ đã gửi nó (luồng đọc Room, luồng tải nhạc),
 * trùng lúc luồng chính đang đo danh sách. Danh sách khi đó đọc hai lần ra hai số dòng khác nhau và hỏng
 * IndexOutOfBounds ("Index 1, size 1") — lỗi T1 thỉnh thoảng làm đỏ test. Ghi rõ luồng chính thì hết đua.
 */
internal val UiMain: CoroutineContext get() = Dispatchers.Main.immediate
