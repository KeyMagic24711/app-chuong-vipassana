package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.ui.AddRunScreen
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.StartCourseScreen
import java.time.LocalDate

/** Màn Thêm/Sửa lịch khóa thiền và Bắt đầu khóa thiền: câu ngắn, lỗi hiện thẳng. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CourseTextTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun clean() = runBlocking { AppDb.get(ctx).runs().all().forEach { Courses.delete(ctx, it) } }

    @Test fun shortDatesInBothLanguages() {
        Lang.set(ctx, Lang.VI)
        assertEquals("CN 13/12/2026", Lang.shortWeekDate(LocalDate.of(2026, 12, 13)))
        assertEquals("T2 14/12/2026", Lang.shortWeekDate(LocalDate.of(2026, 12, 14)))
        assertEquals("Thứ Bảy 12/12/2026", Lang.longWeekDate(LocalDate.of(2026, 12, 12)))
        Lang.set(ctx, Lang.EN)
        assertEquals("Sun 13/12/2026", Lang.shortWeekDate(LocalDate.of(2026, 12, 13)))
        Lang.set(ctx, Lang.VI)
    }

    @Test fun overlapIsOneShortErrorCardAndReminderLineIsShort() {
        Lang.set(ctx, Lang.VI)
        val tomorrow = Courses.today() + 1
        runBlocking { Courses.add(ctx, 2, tomorrow, false) }
        rule.setContent { ChuongTheme(1) { AddRunScreen(0, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Trùng lịch", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Vui lòng chọn ngày khác hoặc sửa lịch cũ.", substring = true).assertExists()
        rule.onAllNodesWithText("Một lúc chỉ chạy được một khóa", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Lưu xong là xong", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Kết thúc:", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Chế độ mặc định", substring = true).assertCountEquals(0)
        rule.onNodeWithText("1 ngày trước · 20:00 · ", substring = true).assertExists()
        rule.onNodeWithText("Lưu").performScrollTo().assertIsNotEnabled()
    }

    @Test fun startScreenShowsOnlyShortOverlapError() {
        Lang.set(ctx, Lang.VI)
        runBlocking { Courses.add(ctx, 2, Courses.today(), false) }
        rule.setContent { ChuongTheme(1) { StartCourseScreen({}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Trùng lịch", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Sửa lịch kia").assertCountEquals(0)
        rule.onAllNodesWithText("Chuông chạy luôn từ chuông kế tiếp", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Kết thúc:", substring = true).assertCountEquals(0)
    }

    @Test fun bellsStartLineShowsShortDateAndDayName() {
        Lang.set(ctx, Lang.VI)
        val db = AppDb.get(ctx)
        val pid = runBlocking { db.programs().insert(vn.chuongthien.app.data.Program(name = "Khóa thử Ngày -1", isCourse = true, dayCount = 3, startIndex = 1)) }
        val start = Courses.today() + 40
        val id = runBlocking { Courses.add(ctx, pid, start, true) }
        rule.setContent { ChuongTheme(1) { AddRunScreen(id, {}) } }
        val want = "Bắt đầu chuông: " + Lang.shortWeekDate(LocalDate.ofEpochDay(start - 1)) + " (Ngày -1)"
        rule.waitUntil(10_000) { rule.onAllNodesWithText(want).fetchSemanticsNodes().isNotEmpty() }
        runBlocking { db.runs().all().forEach { Courses.delete(ctx, it) }; db.bells().deleteProgram(pid); db.programs().get(pid)?.let { db.programs().delete(it) } }
    }

    @Test fun pastCourseShowsShortError() {
        Lang.set(ctx, Lang.VI)
        val id = runBlocking { Courses.add(ctx, 2, Courses.today() - 100, false) }
        rule.setContent { ChuongTheme(1) { AddRunScreen(id, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Khóa này đã kết thúc. Chọn ngày khác.").fetchSemanticsNodes().isNotEmpty() }
    }
}
