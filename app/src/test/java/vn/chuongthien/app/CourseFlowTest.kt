package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Prefs

import vn.chuongthien.app.ui.MainActivity

/** Bản Robolectric của luồng tạo khóa thiền: tạo chương trình → thêm ngày → chạm ngày để thêm chuông → xếp lịch. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class CourseFlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    /** Robolectric không tự chạy luồng chính khi chờ, nên mỗi vòng chờ cho giao diện rảnh rồi mới tìm chữ. */
    private fun waitText(t: String) {
        repeat(100) {
            rule.waitForIdle()
            if (rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(100)
        }
        throw AssertionError("Không thấy chữ: " + t)
    }

    /** Chờ dữ liệu: cho luồng chính chạy giữa các lần hỏi (Robolectric chỉ chạy việc của luồng chính khi được idle). */
    private fun waitDb(cond: () -> Boolean) {
        repeat(300) {
            rule.waitForIdle()
            if (cond()) return
            Thread.sleep(100)
        }
        throw AssertionError("Dữ liệu chưa như mong đợi")
    }

    @Test fun createCourseThenDaysThenBells() {
        // Không hỏi mật khẩu: bỏ tích mọi thao tác và tắt "Bật Mật khẩu" (khóa thiền mới tự bật Bảo vệ bằng mật khẩu).
        Lang.set(ctx, Lang.VI); Prefs(ctx).locked = emptySet(); Prefs(ctx).askPassword = false
        ctx.getSharedPreferences("ui", 0).edit().putBoolean("seenCheck", true).commit()
        try { ActivityScenario.launch(MainActivity::class.java).use {
            waitText("Ngày không có khóa thiền")
            rule.onNodeWithTag("nav-courses").performClick()
            waitText("Mẫu khóa")
            rule.onNodeWithText("Mẫu khóa").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("nav-add").performClick()
            waitText("Tên chương trình")
            rule.onAllNodes(hasSetTextAction())[0].performTextInput("Khóa thử ba ngày")
            rule.onAllNodes(isToggleable())[0].performClick()
            rule.onNodeWithText("Tạo").performClick()
            waitText("Chương trình chưa có chuông")
            rule.onAllNodesWithContentDescription("Thêm chuông").assertCountEquals(0)
            repeat(2) { rule.onAllNodesWithText("Thêm ngày")[0].performScrollTo().performClick(); rule.waitForIdle() }
            waitText("Từng ngày")
            rule.onNodeWithText("Hiện").performClick()
            waitText("Ngày 2")
            rule.onAllNodes(hasText("Ngày 1", substring = true) and hasClickAction())[0].performScrollTo().performClick()
            waitText("Ngày này chưa có chuông nào")
            rule.onNodeWithText("Thêm chuông").performClick()
            waitText("Tên chuông")
            val t = rule.onNodeWithTag("bell-time")
            t.performClick(); rule.waitForIdle()
            t.performTextInput("0500"); t.performImeAction()
            waitText("05:00")
            rule.onNodeWithText("Lưu").performClick()
            waitDb {
                runBlocking {
                    val p = AppDb.get(ctx).programs().all().firstOrNull { it.name == "Khóa thử ba ngày" }
                    p != null && p.isCourse && p.dayCount == 3 && AppDb.get(ctx).bells().program(p.id).any { it.day == 1 && it.hour == 5 && it.minute == 0 }
                }
            }
            waitDb { rule.onAllNodesWithTag("nav-courses").fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithTag("nav-courses").performClick()
            waitText("Lịch")
            rule.onNodeWithText("Lịch").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("nav-add").performClick()
            waitText("Xếp khóa thiền")
            waitText("· Khóa thiền")
            rule.onAllNodes(hasText("· Khóa thiền", substring = true) and hasClickAction())[0].performClick()
            rule.onNode(hasText("Khóa thử ba ngày") and hasAnyAncestor(isDialog())).performClick()
            rule.onNode(hasText("Chọn") and hasAnyAncestor(isDialog())).performClick()
            rule.onNodeWithText("Lưu").performClick()
            waitDb { runBlocking { AppDb.get(ctx).runs().all().any { it.name == "Khóa thử ba ngày" } } }
        } } finally { Prefs(ctx).askPassword = true }
    }
}
