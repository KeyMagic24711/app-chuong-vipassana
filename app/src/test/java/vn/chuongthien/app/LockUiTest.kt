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
import vn.chuongthien.app.data.Session
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.TodayEdit
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.SettingsScreen
import vn.chuongthien.app.ui.Sub
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.CreateProgramScreen
import vn.chuongthien.app.ui.TodayMenu
import vn.chuongthien.app.ui.rememberGate
import vn.chuongthien.app.ui.GateDialog
import java.time.LocalDate

/** Việc được tích thì hỏi mật khẩu, bỏ tích thì làm luôn; menu ⋮ Hôm nay chỉ cho cập nhật khi hôm nay khác lịch gốc. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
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
        // Chờ danh sách "Bắt đầu từ" nạp xong, nếu không nút Tạo còn đang dời chỗ.
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Khóa 10 ngày", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Tạo").performClick()
        rule.waitForIdle()
        return { created }
    }

    /** Bản 1.2 (Q6): tạo chương trình không còn hỏi mật khẩu, dù tích mọi thao tác. */
    @Test fun createProgramNeverAsksPassword() {
        Prefs(ctx).locked = Act.entries.toSet()
        Prefs(ctx).askPassword = true
        Session.lock() // Bản 1.3.1: thay Admin.lock() (bỏ Nhớ mật khẩu 10 phút)
        val created = createProgram()
        rule.waitMain(5_000) { created() }
        rule.onAllNodesWithText("mật khẩu quản trị", substring = true).assertCountEquals(0)
    }

    /** Sửa chương trình bật Bảo vệ bằng mật khẩu thì hỏi; tắt bảo vệ thì làm luôn. */
    private fun editProgram(protect: Boolean): () -> Boolean {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = true
        Session.lock() // Bản 1.3.1: thay Admin.lock() (bỏ Nhớ mật khẩu 10 phút)
        val p = Program(id = 99, name = "Thử bảo vệ", isCourse = false, dayCount = 1, protect = protect)
        var done = false
        rule.setContent {
            ChuongTheme(1) {
                val gate = rememberGate()
                androidx.compose.material3.Button(onClick = { gate.requireProgram(p, "Cần mật khẩu để sửa") { done = true } }) {
                    androidx.compose.material3.Text("Sửa")
                }
                GateDialog(gate)
            }
        }
        rule.onNodeWithText("Sửa").performClick()
        rule.waitForIdle()
        return { done }
    }

    @Test fun protectedProgramAsksPassword() {
        val done = editProgram(protect = true)
        rule.onNodeWithText("Cần mật khẩu để sửa").assertExists()
        assertFalse(done())
    }

    @Test fun unprotectedProgramEditsDirectly() {
        val done = editProgram(protect = false)
        rule.onAllNodesWithText("Cần mật khẩu để sửa").assertCountEquals(0)
        assertTrue(done())
    }

    @Test fun passwordOffRunsTickedActionsDirectly() {
        Prefs(ctx).locked = Act.entries.toSet()
        Prefs(ctx).askPassword = false
        try {
            val created = createProgram()
            rule.waitMain(5_000) { created() }
            rule.onAllNodesWithText("mật khẩu quản trị", substring = true).assertCountEquals(0)
            rule.onAllNodesWithText("XAC NHAN", substring = true).assertCountEquals(0)
        } finally {
            Prefs(ctx).askPassword = true
        }
    }

    private fun adminScreenWithPassword(pw: String) {
        Lang.set(ctx, Lang.VI)
        Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        runBlocking { Admin.set(ctx, pw) }
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.waitUntil(10_000) { runBlocking { Admin.current(ctx) } == pw }
        rule.waitForIdle(); Thread.sleep(500); rule.waitForIdle()
        rule.onNodeWithText("Mã PIN").performClick()
        rule.waitForIdle()
    }

    @Test fun passwordFieldIsPrefilledHiddenAndEyeTogglesWithOneTap() {
        try {
            adminScreenWithPassword("matkhau1")
            rule.onAllNodes(hasSetTextAction()).assertCountEquals(1)
            rule.onAllNodesWithText("Nhập lại", substring = true).assertCountEquals(0)
            rule.onAllNodesWithText("matkhau1").assertCountEquals(0)
            rule.onNodeWithContentDescription("Hiện mật khẩu").performClick()
            rule.onNodeWithText("matkhau1").assertExists()
            rule.onNodeWithContentDescription("Ẩn mật khẩu").performClick()
            rule.onAllNodesWithText("matkhau1").assertCountEquals(0)
            rule.onAllNodesWithText("Hiện", substring = false).assertCountEquals(0)
        } finally {
            Prefs(ctx).adminHash = ""; Prefs(ctx).adminEnc = ""
        }
    }

    @Test fun saveAppearsOnlyWhenChangedAndValidThenSaves() {
        try {
            adminScreenWithPassword("matkhau1")
            val field = rule.onAllNodes(hasSetTextAction())[0]
            rule.onAllNodesWithText("Lưu").assertCountEquals(0)
            field.performTextInput("x")
            rule.onAllNodesWithText("Lưu").assertCountEquals(1)
            field.performTextReplacement("abc")
            rule.onAllNodesWithText("Lưu").assertCountEquals(0)
            rule.onNodeWithText("Mật khẩu cần ít nhất 4 ký tự").assertExists()
            field.performTextReplacement("matkhau1")
            rule.onAllNodesWithText("Lưu").assertCountEquals(0)
            field.performTextReplacement("moi12345")
            rule.onNodeWithText("Lưu").performScrollTo().performClick()
            rule.waitUntil(10_000) { rule.onAllNodesWithText("Đã lưu mật khẩu mới.").fetchSemanticsNodes().isNotEmpty() }
            rule.onAllNodesWithText("Lưu").assertCountEquals(0)
            assertTrue(runBlocking { Admin.verify(ctx, "moi12345") })
        } finally {
            Prefs(ctx).adminHash = ""; Prefs(ctx).adminEnc = ""
        }
    }

    @Test fun unsavedEditIsDiscardedOnReopen() {
        try {
            adminScreenWithPassword("matkhau1")
            rule.onAllNodes(hasSetTextAction())[0].performTextInput("zzz")
            assertFalse(runBlocking { Admin.verify(ctx, "matkhau1zzz") })
            assertTrue(runBlocking { Admin.verify(ctx, "matkhau1") })
        } finally {
            Prefs(ctx).adminHash = ""; Prefs(ctx).adminEnc = ""
        }
    }

    private fun settings(): () -> Sub? {
        Lang.set(ctx, Lang.VI)
        var opened: Sub? = null
        rule.setContent { ChuongTheme(1) { SettingsScreen({}, 0, {}, { opened = it }) } }
        return { opened }
    }

    private fun tapVersion(n: Int) = repeat(n) {
        rule.onNodeWithText("Phiên bản", substring = true).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test fun tenTapsOpenAdminWithoutPassword() {
        Prefs(ctx).askPassword = true
        Prefs(ctx).locked = Act.entries.toSet()
        Session.lock() // Bản 1.3.1: thay Admin.lock() (bỏ Nhớ mật khẩu 10 phút)
        val opened = settings()
        tapVersion(10)
        assertEquals(Sub.Admin, opened())
        rule.onAllNodesWithText("Mở Quản trị cần mật khẩu quản trị.").assertCountEquals(0)
    }

    @Test fun nineTapsDoNotOpenAdmin() {
        val opened = settings()
        tapVersion(9)
        assertNull(opened())
    }

    @Test fun adminScreenOpensDirectlyEvenWhenPasswordOff() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = false
        try {
            rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
            rule.onNodeWithText("Mã PIN").performClick()
            rule.onNodeWithText("Đặt mã PIN").assertExists()
            rule.onAllNodesWithText("Mở Quản trị cần mật khẩu quản trị.").assertCountEquals(0)
        } finally {
            Prefs(ctx).askPassword = true
        }
    }

    /** Bản 1.6: Quản trị còn 4 ô; Cài đặt tuyệt đối không nhắc chữ Quản trị và không có dòng Đổi mật khẩu. */
    @Test fun adminHasThreeBlocksAndSettingsHasNoChangePassword() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = true
        val screen = androidx.compose.runtime.mutableIntStateOf(0)
        rule.setContent { ChuongTheme(1) { if (screen.intValue == 0) AdminScreen(onBack = {}) else SettingsScreen({}, 0, {}, {}) } }
        listOf("Mã PIN", "Điều khiển từ xa", "Sao lưu cloud", "Hướng dẫn quản trị")
            .forEach { rule.onNodeWithText(it).performScrollTo().assertExists() }
        rule.onNodeWithText("Mã PIN").performScrollTo().performClick()
        rule.onNodeWithText("Chưa đặt mã PIN.").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Quay lại").performClick()
        rule.onNodeWithText("Sao lưu cloud").performScrollTo().performClick()
        rule.onNodeWithText("Các bản tự sao lưu trên máy này").performScrollTo().assertExists()
        rule.runOnIdle { screen.intValue = 1 }
        rule.onAllNodesWithText("Quản trị", substring = true, ignoreCase = true).assertCountEquals(0)
        rule.onAllNodesWithText("Đổi mật khẩu quản trị").assertCountEquals(0)
        rule.onAllNodesWithText("Dữ liệu và bảo mật").assertCountEquals(0)
        rule.onNodeWithText("Sao lưu và đổi máy").performScrollTo().assertExists()
    }

    /** Danh sách thao tác chỉ còn ở máy đang khóa bằng mật khẩu cũ (chưa đặt mã PIN). */
    @Test fun actionListIsCollapsedByDefaultAndExpands() = try {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = true
        adminScreenWithPassword("matkhau1")
        rule.onAllNodesWithText("Sửa chuông trên màn hình \"Hôm nay\"").assertCountEquals(0)
        rule.onNodeWithText("Danh sách thao tác cần mật khẩu").assertExists()
        rule.onNodeWithContentDescription("Mở danh sách").performScrollTo().performClick()
        rule.onNodeWithText("Sửa chuông trên màn hình \"Hôm nay\"").performScrollTo().assertExists()
        rule.onNodeWithContentDescription("Thu gọn danh sách").performScrollTo().performClick()
        rule.onAllNodesWithText("Sửa chuông trên màn hình \"Hôm nay\"").assertCountEquals(0)
        Unit
    } finally {
        Prefs(ctx).adminHash = ""; Prefs(ctx).adminEnc = ""
    }

    @Test fun todayMenuOffersUpdateOnlyWhenDayDiffers() {
        Lang.set(ctx, Lang.VI)
        val main = runBlocking { Plan.of(ctx, LocalDate.now()).main }
        val same = runBlocking { TodayEdit.state(ctx, main) }
        rule.setContent { ChuongTheme(1) { TodayMenu(main, same, rememberGate(), {}) } }
        rule.onNodeWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").performClick()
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
        rule.onNodeWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").performClick()
        rule.onNodeWithText("Cập nhật ngày này vào lịch gốc").assertIsEnabled().tap()
        rule.onNodeWithText("Cập nhật ngày này vào lịch gốc?").assertExists()
    }

    /** Bản 1.3-thu5 (mockup M7a): Tạm tắt chuông nằm đầu menu ⋮ của màn hình "Hôm nay", Tìm hiểu ở cuối; bấm Tạm tắt thì mở hộp chọn thời gian. */
    @Test fun todayMenuHasPauseAndAbout() {
        Lang.set(ctx, Lang.VI)
        val main = runBlocking { Plan.of(ctx, LocalDate.now()).main }
        val same = runBlocking { TodayEdit.state(ctx, main) }
        rule.setContent { ChuongTheme(1) { TodayMenu(main, same, rememberGate(), {}) } }
        rule.onNodeWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").performClick()
        rule.onNodeWithText("Tìm hiểu về sửa chuông trong ngày").assertIsEnabled()
        rule.onNodeWithText("Tạm tắt chuông").assertIsEnabled().tap()
        for (i in 0 until 100) {
            rule.waitForIdle()
            if (rule.onAllNodesWithText("Đến hết ngày").fetchSemanticsNodes().isNotEmpty()) break
            Thread.sleep(50)
        }
        rule.onNodeWithText("Đến hết ngày").assertExists()
    }

    /** Bản 1.3-thu5 (mockup M7): Quản trị không còn công tắc Tạm tắt, Kênh phát và Đánh thức loa Bluetooth. */
    @Test fun adminNoLongerHasPauseChannelOrWake() {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Hướng dẫn quản trị").performScrollTo().assertExists()
        for (gone in listOf("Hiện Hướng dẫn sử dụng ở menu", "Hiện Tạm tắt chuông ở menu", "Kênh phát", "Đánh thức loa Bluetooth", "Thời gian lặng"))
            rule.onAllNodesWithText(gone, substring = true).assertCountEquals(0)
    }
}
