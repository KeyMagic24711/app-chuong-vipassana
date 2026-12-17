package vn.chuongthien.app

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

    private fun dateOf(state: Int) = runBlocking { Courses.list(ctx).first { it.state == state }.let { Courses.dm(it.first) + " → " } }

    @Test fun pastCoursesHiddenUnderOneLineThatOpensAndCloses() {
        runBlocking {
            Courses.add(ctx, 2, Courses.today() - 60, false)
            Courses.add(ctx, 2, Courses.today() + 30, false)
        }
        val past = dateOf(Courses.DONE)
        val upcoming = dateOf(Courses.UPCOMING)
        open()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Khóa đã kết thúc (1)").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(upcoming, substring = true).assertExists()
        rule.onAllNodesWithText(past, substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Sắp tới").assertCountEquals(0)
        rule.onAllNodesWithText("Đã qua").assertCountEquals(0)

        rule.onNodeWithText("Khóa đã kết thúc (1)").performScrollTo().performClick()
        rule.onNodeWithText(past, substring = true).assertExists()
        rule.onNodeWithText("Khóa kết thúc hơn 6 tháng sẽ tự xóa khỏi lịch.").assertExists()

        rule.onNodeWithText("Khóa đã kết thúc (1)").performScrollTo().performClick()
        rule.onAllNodesWithText(past, substring = true).assertCountEquals(0)
    }

    @Test fun noPastCoursesNoLine() {
        runBlocking { Courses.add(ctx, 2, Courses.today() + 30, false) }
        val upcoming = dateOf(Courses.UPCOMING)
        open()
        rule.waitUntil(5_000) { rule.onAllNodesWithText(upcoming, substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Khóa đã kết thúc", substring = true).assertCountEquals(0)
    }

    @Test fun pastCourseCanBeDeleted() {
        runBlocking { Courses.add(ctx, 2, Courses.today() - 60, false) }
        val past = dateOf(Courses.DONE)
        open()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Khóa đã kết thúc (1)").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Khóa đã kết thúc (1)").performClick()
        rule.onNodeWithContentDescription("Xóa lịch").performClick()
        rule.onNodeWithText("Khóa đã qua này sẽ bị xóa khỏi lịch.").assertExists()
        rule.onAllNodesWithText(past, substring = true).assertCountEquals(1)
    }
}
