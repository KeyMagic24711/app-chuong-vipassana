package vn.chuongthien.app

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.ScheduleScreen

/**
 * Bản 1.2 Bước 8 (mockup M9, M9a): Lịch khóa thiền là một danh sách, không còn thẻ Sắp tới / Đã qua.
 * Khóa đã qua nằm dưới dòng "Khóa đã qua (n)" cuối danh sách, bấm để mở hoặc thu gọn; không có khóa đã qua thì ẩn dòng này.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScheduleListTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @After fun clean() = runBlocking { AppDb.get(ctx).runs().all().forEach { AppDb.get(ctx).runs().delete(it) } }

    private fun open() {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { ScheduleScreen({}, {}, {}) } }
    }

    /** Lịch tháng nằm trên cùng nên phải cuộn danh sách tới dòng cần tìm. */
    private fun scrollTo(text: String) {
        repeat(100) {
            rule.waitForIdle()
            try { rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true)); return } catch (_: AssertionError) { Thread.sleep(50) }
        }
        throw AssertionError("Không thấy: $text")
    }

    private fun dateOf(state: Int) = runBlocking { Courses.list(ctx).first { it.state == state }.let { Courses.dmy(it.shownFirst) + " → " } }

    @Test fun pastCoursesHiddenUnderOneLineThatOpensAndCloses() {
        runBlocking {
            Courses.add(ctx, 2, Courses.today() - 60, false)
            Courses.add(ctx, 2, Courses.today() + 30, false)
        }
        val past = dateOf(Courses.DONE)
        val upcoming = dateOf(Courses.UPCOMING)
        open()
        scrollTo("Khóa đã kết thúc (1)")
        rule.onAllNodesWithText(past, substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Sắp tới").assertCountEquals(0)
        rule.onAllNodesWithText("Đã qua").assertCountEquals(0)

        rule.onNodeWithText("Khóa đã kết thúc (1)").tap()
        scrollTo(past)
        scrollTo("Khóa kết thúc hơn 6 tháng sẽ tự xóa khỏi lịch.")

        scrollTo("Khóa đã kết thúc (1)")
        rule.onNodeWithText("Khóa đã kết thúc (1)").tap()
        rule.waitForIdle()
        rule.onAllNodesWithText(past, substring = true).assertCountEquals(0)
    }

    @Test fun noPastCoursesNoLine() {
        runBlocking { Courses.add(ctx, 2, Courses.today() + 30, false) }
        val upcoming = dateOf(Courses.UPCOMING)
        open()
        scrollTo(upcoming)
        rule.onAllNodesWithText("Khóa đã kết thúc", substring = true).assertCountEquals(0)
    }

    @Test fun pastCourseCanBeDeleted() {
        runBlocking { Courses.add(ctx, 2, Courses.today() - 60, false) }
        val past = dateOf(Courses.DONE)
        open()
        scrollTo("Khóa đã kết thúc (1)")
        rule.onNodeWithText("Khóa đã kết thúc (1)").tap()
        scrollTo(past)
        rule.onNodeWithContentDescription("Xóa lịch").tap()
        rule.waitForIdle()
        rule.onNodeWithText("Khóa đã qua này sẽ bị xóa khỏi lịch.").assertExists()
        rule.onAllNodesWithText(past, substring = true).assertCountEquals(1)
    }
}
