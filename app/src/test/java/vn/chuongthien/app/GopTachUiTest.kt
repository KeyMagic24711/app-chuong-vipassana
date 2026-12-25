package vn.chuongthien.app

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.data.*
import vn.chuongthien.app.ui.*

/**
 * Bản 1.6c, lỗi A1: bấm thật từng nút gộp, tách ngày rồi xem dữ liệu có đổi không. Bản 1.6b chỉ thử phần dữ liệu nên không lộ
 * lỗi bảng đóng trước làm việc ghi bị hủy.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w392dp-h1400dp-420dpi")
class GopTachUiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private var id = 0L

    /** 5 ngày: ngày 0 chuông 5:00, ngày 1 đến 4 giống nhau chuông 6:00. */
    @Before fun make() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).locked = emptySet(); Prefs(ctx).askPassword = false
        id = runBlocking {
            db.programs().insert(Program(name = "Thử gộp", isCourse = false, dayCount = 5)).also { id ->
                for (d in 0 until 5) db.bells().insert(Bell(hour = if (d == 0) 5 else 6, minute = 0, name = "Dậy", ringtoneId = 1, programId = id, day = d))
            }
        }
    }

    @After fun clean() {
        Pin.clear(ctx); Prefs(ctx).askPassword = false; Pin.open.value = false
        runBlocking { Courses.dropProgram(db, id) }
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    private fun p() = runBlocking { db.programs().get(id)!! }
    private fun groups() = runBlocking { DayGroups.of(db.programs().get(id)!!, db.bells().program(id)).map { it.days.toList() } }
    private fun has(t: String) = rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty()
    private fun press(t: String) { rule.waitMain { has(t) }; rule.onAllNodesWithText(t).onLast().tap() }
    private fun until(g: List<List<Int>>) = try { rule.waitMain { groups() == g } } catch (e: AssertionError) { throw AssertionError("muốn $g, có ${groups()}. ${e.message}") }
    private fun menuOf(days: List<Int>) {
        val d = "Tùy chọn của " + DayGroups.title(p(), days)
        rule.waitMain { rule.onAllNodesWithContentDescription(d).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription(d).tap()
    }
    private fun open() = rule.setContent { ChuongTheme(1) { Box(Modifier.fillMaxSize().background(pal.bg)) { ProgramScreen(id, {}, {}, {}, { _, _ -> }, {}, {}) } } }
    private fun tool() { rule.waitMain { rule.onAllNodesWithContentDescription("Tùy chọn chương trình").fetchSemanticsNodes().isNotEmpty() }; rule.onNodeWithContentDescription("Tùy chọn chương trình").tap(); press("Gộp, tách ngày"); rule.waitMain { has("Hoặc gõ ngày") } }

    @Test fun splitThenJoinFromTheRow() {
        open()
        menuOf(listOf(1, 2, 3, 4))
        press("Tách một ngày ra sửa riêng")
        press(p().fullDayName(2))
        until(listOf(listOf(0), listOf(1, 3, 4), listOf(2)))
        // Gộp lại: chuông giống nhau thì gộp luôn, không hỏi.
        menuOf(listOf(1, 3, 4))
        press("Gộp với ngày khác")
        press(DayGroups.fullTitle(p(), listOf(2)))
        until(listOf(listOf(0), listOf(1, 2, 3, 4)))
    }

    @Test fun joiningDifferentDaysAsksWhichBells() {
        open()
        menuOf(listOf(1, 2, 3, 4))
        press("Gộp với ngày khác")
        press(DayGroups.fullTitle(p(), listOf(0)))
        rule.waitMain { has("Lấy chuông theo bên nào?") }
        press("Gộp 5 ngày")
        until(listOf(listOf(0, 1, 2, 3, 4)))
        assertTrue(runBlocking { db.bells().program(id) }.all { it.hour == 6 })
    }

    @Test fun toolSplitsMergesAndResets() {
        open()
        tool()
        rule.onNode(hasSetTextAction()).performTextInput(DayGroups.formatSpec(p(), listOf(1, 2)))
        press("Tách riêng 2 ngày")
        until(listOf(listOf(0), listOf(1), listOf(2), listOf(3, 4)))
        tool()
        rule.onNode(hasSetTextAction()).performTextInput(DayGroups.formatSpec(p(), listOf(1, 2)))
        press("Gộp 2 ngày")
        until(listOf(listOf(0), listOf(1, 2), listOf(3, 4)))
        tool()
        press("Để app tự nhóm lại")
        until(listOf(listOf(0), listOf(1, 2, 3, 4)))
    }

    /** Có mã PIN: bảng nhập PIN hiện sau khi bảng ngày đã đóng, nhập đúng thì vẫn phải tách. */
    @Test fun worksAfterThePin() {
        Pin.set(ctx, "2468"); Prefs(ctx).askPassword = true; Pin.open.value = false
        open()
        menuOf(listOf(1, 2, 3, 4))
        press("Tách một ngày ra sửa riêng")
        press(p().fullDayName(4))
        rule.waitMain { has("Nhập mã PIN") }
        assertEquals("chưa nhập mã thì chưa đổi", listOf(listOf(0), listOf(1, 2, 3, 4)), groups())
        "2468".forEach { press("$it") }
        until(listOf(listOf(0), listOf(1, 2, 3), listOf(4)))
    }
}
