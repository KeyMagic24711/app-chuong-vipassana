package vn.chuongthien.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

/**
 * LaunchedEffect mà phần sau mỗi lần chờ (đọc Room, withContext nền, tải mạng) luôn chạy tiếp ở luồng chính (bản 1.3.1).
 *
 * Cùng lý do với [UiMain]: khi chạy test, phần sau lệnh chờ chạy tiếp ở luồng phụ vừa trả kết quả, ghi vào màn từ đó,
 * gây IndexOutOfBounds, "CalledFromWrongThreadException" và test treo "Compose did not get idle" (Kiểm thử 19/12/2026).
 * Trên máy thật hiệu ứng vốn chạy ở luồng chính nên không đổi gì.
 * Khối có delay() dựa vào đồng hồ giả của test (mainClock) thì vẫn dùng LaunchedEffect (xem LuongChinhTest).
 */
@Composable
@NonRestartableComposable
internal fun MainEffect(vararg keys: Any?, block: suspend CoroutineScope.() -> Unit) {
    LaunchedEffect(*keys) { withContext(UiMain, block) }
}
