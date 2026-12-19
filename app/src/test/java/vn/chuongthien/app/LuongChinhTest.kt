package vn.chuongthien.app

import android.os.Looper
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.MainEffect
import vn.chuongthien.app.ui.UiMain
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.coroutines.resume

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

    /**
     * Bản 1.3.1 (Kiểm thử 19/12/2026 lúc đỏ lúc xanh trên cùng mã: test treo "Compose did not get idle",
     * CloudTest "CalledFromWrongThreadException", máy ảo IndexOutOfBounds): phần sau khi chờ việc ở luồng phụ
     * trong hiệu ứng phải chạy tiếp ở luồng chính.
     */
    @Test fun effectContinuesOnTheMainThreadAfterBackgroundWork() {
        val seen = CopyOnWriteArrayList<Thread>()
        rule.setContent {
            var v by remember { mutableStateOf("Đang tải") }
            MainEffect(Unit) {
                // Giống đọc Room: kết quả được trả về từ một luồng phụ.
                val r = suspendCancellableCoroutine<String> { c -> Thread { Thread.sleep(200); c.resume("Đã đọc xong") }.start() }
                seen += Thread.currentThread()
                v = r
            }
            Text(v)
        }
        repeat(8) { rule.waitForIdle(); Thread.sleep(100) }
        rule.onNodeWithText("Đã đọc xong").assertExists()
        assertTrue("phải chạy tiếp ở luồng chính, đang ở: $seen", seen.isNotEmpty() && seen.all { it == Looper.getMainLooper().thread })
    }

    /**
     * Mọi LaunchedEffect và scope.launch ở màn hình phải dùng MainEffect / launch(UiMain). Chỉ khối có delay() được
     * giữ nguyên, vì test của chúng dựa vào đồng hồ giả của Compose (mainClock); khối launch(Dispatchers.IO) chỉ xóa file.
     */
    @Test fun everyEffectAndLaunchRunsOnTheMainThread() {
        val ui = listOf(File("src/main/java/vn/chuongthien/app/ui"), File("app/src/main/java/vn/chuongthien/app/ui")).first { it.exists() }
        val bad = mutableListOf<String>()
        var effects = 0
        ui.walk().filter { it.extension == "kt" && it.name != "UiMain.kt" }.forEach { f ->
            val s = f.readText()
            effects += Regex("""MainEffect\(""").findAll(s).count()
            Regex("""LaunchedEffect\([^{}]*\)\s*\{|\b\w+\.launch\s*\{""").findAll(s).forEach { m ->
                if (!block(s, m.range.last).contains("delay(")) bad += f.name + ":" + (s.substring(0, m.range.first).count { it == '\n' } + 1)
            }
        }
        assertTrue("phải tìm thấy các hiệu ứng đã chuyển sang MainEffect", effects >= 40)
        assertTrue("các chỗ chưa chạy tiếp ở luồng chính: $bad", bad.isEmpty())
    }

    /** Khối { … } bắt đầu ở [open] (bỏ qua ngoặc trong chuỗi). */
    private fun block(s: String, open: Int): String {
        var depth = 0
        var i = open
        while (i < s.length) {
            when (s[i]) {
                '"' -> { i++; while (i < s.length && s[i] != '"') { if (s[i] == '\\') i++; i++ } }
                '{' -> depth++
                '}' -> { depth--; if (depth == 0) return s.substring(open, i + 1) }
            }
            i++
        }
        return s.substring(open)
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
