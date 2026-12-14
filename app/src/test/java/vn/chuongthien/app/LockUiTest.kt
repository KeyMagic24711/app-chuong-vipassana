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
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.TodayEdit
import vn.chuongthien.app.ui.AdminGate
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.CreateProgramScreen
import vn.chuongthien.app.ui.TodayMenu
import vn.chuongthien.app.ui.rememberGate
import java.time.LocalDate

/** Việc được tích thì hỏi mật khẩu, bỏ tích thì làm luôn; menu ⋮ Hôm nay chỉ cho cập nhật khi hôm nay khác lịch gốc. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LockUiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun clean() = runBlocking {
        Prefs(ctx).locked = Act.DEFAULTS
        AppDb.get(ctx).runs().all().forEach { Courses.delete(ctx, it) }
    }

    private fun createProgram(): () -> Boolean {
        Lang.set(ctx, Lang.VI)
        var created = false
        rule.setContent { ChuongTheme(1) { CreateProgramScreen(onBack = {}, onCreated = { created = true }) } }
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Thử khóa mật khẩu")
        rule.onNodeWithText("Tạo").performScrollTo().performClick()
        rule.waitForIdle()
        return { created }
    }

    @Test fun uncheckedActionRunsWithoutPassword() {
        Prefs(ctx).locked = Act.DEFAULTS - Act.PROGRAM_EDIT
        val created = createProgram()
        rule.waitUntil(5_000) { created() }
        rule.onAllNodesWithText("Tạo chương trình cần mật khẩu quản trị.").assertCountEquals(0)
    }

    @Test fun checkedActionAsksForPassword() {
        Prefs(ctx).locked = Act.DEFAULTS + Act.PROGRAM_EDIT
        Prefs(ctx).askPassword = true
        Admin.lock()
        val created = createProgram()
        rule.onNodeWithText("Tạo chương trình cần mật khẩu quản trị.").assertExists()
        assertFalse(created())
    }

    @Test fun passwordOffAsksOnlyConfirmWord() {
        Prefs(ctx).locked = Act.DEFAULTS + Act.PROGRAM_EDIT
        Prefs(ctx).askPassword = false
        try {
            val created = createProgram()
            rule.onNodeWithText("Gõ XAC NHAN vào ô dưới để tiếp tục:").assertExists()
            rule.onAllNodes(hasSetTextAction()).onLast().performTextInput("xac nhan")
            rule.onAllNodesWithText("Xác nhận").filter(hasClickAction()).onLast().performClick()
            rule.waitUntil(5_000) { created() }
        } finally {
            Prefs(ctx).askPassword = true
        }
    }

    @Test fun adminAlwaysAsksEvenWhenUnlockedOrPasswordOff() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = false
        try {
            rule.setContent { ChuongTheme(1) { AdminGate(onBack = {}) { androidx.compose.material3.Text("NỘI DUNG QUẢN TRỊ") } } }
            rule.onAllNodesWithText("NỘI DUNG QUẢN TRỊ").assertCountEquals(0)
            rule.onNodeWithText("Mở Quản trị cần mật khẩu quản trị.").assertExists()
        } finally {
            Prefs(ctx).askPassword = true
        }
    }

    @Test fun todayMenuOffersUpdateOnlyWhenDayDiffers() {
        Lang.set(ctx, Lang.VI)
        val main = runBlocking { Plan.of(ctx, LocalDate.now()).main }
        val same = runBlocking { TodayEdit.state(ctx, main) }
        rule.setContent { ChuongTheme(1) { TodayMenu(main, same, rememberGate(), {}) } }
        rule.onNodeWithContentDescription("Tùy chọn hôm nay").performClick()
        rule.onNodeWithText("Cập nhật ngày này vào lịch gốc").assertIsNotEnabled()
        rule.onNodeWithText("Khôi phục ngày này theo lịch gốc").assertIsNotEnabled()
    }

    @Test fun todayMenuEnabledAfterTodayEdit() {
        Lang.set(ctx, Lang.VI)
        val (main, st) = runBlocking {
            Courses.startNow(ctx, 2, 3)
            val m = Plan.of(ctx, LocalDate.now()).main
            val b = AppDb.get(ctx).bells().day(m.program.id, m.day).first()
            BellOps.direct(ctx, b, b.copy(enabled = !b.enabled))
            m to TodayEdit.state(ctx, m)
        }
        rule.setContent { ChuongTheme(1) { TodayMenu(main, st, rememberGate(), {}) } }
        rule.onNodeWithContentDescription("Tùy chọn hôm nay").performClick()
        rule.onNodeWithText("Cập nhật ngày này vào lịch gốc").assertIsEnabled().performClick()
        rule.onNodeWithText("Cập nhật ngày này vào lịch gốc?").assertExists()
    }
}
