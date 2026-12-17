package vn.chuongthien.app

import android.os.Looper
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.onEach
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.UiMain
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Lỗi T1: thỉnh thoảng test màn Lịch sử / Hôm nay hỏng "IndexOutOfBounds: Index 1, size 1" trong danh sách.
 * Nguyên nhân: khi chạy test, dữ liệu mới từ Room được ghi vào màn ở luồng phụ, trùng lúc luồng chính đang đo danh sách.
 * Sửa: mọi chỗ đổ dữ liệu vào màn đều chạy ở luồng chính (UiMain).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LuongChinhTest {
    @get:Rule val rule = createComposeRule()

    @Test fun dataSentFromAnotherThreadReachesTheScreenOnTheMainThread() {
        val seen = CopyOnWriteArrayList<Thread>()
        // Giống Room: màn đang chờ thì giá trị mới được gửi tới từ một luồng phụ.
        val flow = callbackFlow {
            Thread { Thread.sleep(300); trySend("Đã có 2 dòng") }.start()
            awaitClose()
        }.onEach { seen += Thread.currentThread() }
        rule.setContent {
            val v by flow.collectAsState(null, UiMain)
            Text(v ?: "Đang tải")
        }
        repeat(8) { rule.waitForIdle(); Thread.sleep(100) }
        rule.onNodeWithText("Đã có 2 dòng").assertExists()
        assertTrue("giá trị phải tới màn", seen.isNotEmpty())
        assertTrue("phải ghi ở luồng chính, đang ghi ở: $seen", seen.all { it == Looper.getMainLooper().thread })
    }

    @Test fun everyScreenCollectsOnTheMainThread() {
        val ui = listOf(File("src/main/java/vn/chuongthien/app/ui"), File("app/src/main/java/vn/chuongthien/app/ui")).first { it.exists() }
        val calls = ui.walk().filter { it.extension == "kt" }.flatMap { f ->
            Regex("""collectAsState(WithLifecycle)?\(([^()]|\([^()]*\))*\)""").findAll(f.readText()).map { f.name to it.value }
        }.toList()
        assertTrue("phải tìm thấy các chỗ đổ dữ liệu vào màn", calls.size >= 30)
        val bad = calls.filter { !it.second.contains("UiMain") }
        assertTrue("các chỗ chưa chạy ở luồng chính: $bad", bad.isEmpty())
    }
}
