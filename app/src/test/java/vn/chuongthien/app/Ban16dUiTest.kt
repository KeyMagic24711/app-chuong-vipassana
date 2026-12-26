package vn.chuongthien.app

import android.app.Application
import android.content.Intent
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.*
import vn.chuongthien.app.ui.*
import java.time.LocalDate

/** Bản 1.6d, giao diện: D6 khung báo, D7 thứ tự mẫu khóa, D8 Quản trị một màn, E1, E4, E7, E11. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w392dp-h850dp-420dpi")
class Ban16dUiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private val today = LocalDate.now()

    @After fun clean() {
        // Chờ việc hẹn lại chuông (chạy trên UiMain) thả khóa hẳn, không thì test sau trong cùng máy ảo đứng chờ.
        repeat(8) { rule.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(40) }
        runBlocking {
            db.runs().all().forEach { Courses.delete(ctx, it) }
            db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
            db.programs().all().filter { it.id > 2L }.forEach { Courses.dropProgram(db, it.id) }
            Plan.setDefault(ctx, Seed.DEFAULT_ID)
            db.openHelper.writableDatabase.execSQL("DELETE FROM history")
        }
        Pin.clear(ctx); Pin.open.value = false
        ThemeSet.set(ctx, ThemeSet.CLASSIC); Lang.set(ctx, Lang.VI)
        ctx.removeStickyBroadcast(Intent(Intent.ACTION_BATTERY_CHANGED))
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    private val dir = (System.getProperty("shots.dir") ?: "build/shots") + "/d16"
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(80) }; rule.onAllNodes(isRoot()).onLast().captureRoboImage("$dir/$name.png") }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(t: String) = rule.waitMain(10_000) { has(t) }
    private fun show(scale: Float = 1f, mode: Int = 1, c: @androidx.compose.runtime.Composable () -> Unit) {
        Prefs(ctx).locked = emptySet(); Prefs(ctx).askPassword = false
        rule.setContent {
            val undo = rememberUndoState()
            CompositionLocalProvider(LocalUndo provides undo, androidx.compose.ui.platform.LocalDensity provides Density(androidx.compose.ui.platform.LocalDensity.current.density, scale)) {
                ChuongTheme(mode) { Box(Modifier.fillMaxSize().background(pal.bg)) { c(); UndoHost(undo) } }
            }
        }
    }
    private fun todayScreen(scale: Float = 1f, mode: Int = 1) = show(scale, mode) { TodayScreen({}, {}, {}, {}, {}, {}, {}) }
    private fun missed() = runBlocking {
        db.history().insert(HistoryEntry(bellId = 1, bellName = "Thiền chung 5:30", scheduledAt = Missed.since(today) + 60_000, status = "missed", output = "", detail = "Máy tắt nguồn", at = System.currentTimeMillis()))
    }
    private fun battery(pct: Int, plugged: Int) = ctx.sendStickyBroadcast(Intent(Intent.ACTION_BATTERY_CHANGED).putExtra(BatteryManager.EXTRA_LEVEL, pct).putExtra(BatteryManager.EXTRA_SCALE, 100).putExtra(BatteryManager.EXTRA_PLUGGED, plugged))

    // ───────── D6 ─────────

    @Test fun missedBoxIsDismissedByX() {
        missed(); todayScreen()
        wait("Chuông 00:01 không kêu")
        assertFalse(has("Đánh bù")); assertFalse(has("Bỏ qua"))
        shot("hom-nay-lo")
        rule.onNodeWithContentDescription("Bỏ thông báo").tap()
        rule.waitMain(10_000) { !has("Chuông 00:01 không kêu") }
        assertTrue(runBlocking { db.history().range(Missed.since(today), Missed.since(today.plusDays(1))) }.single().handled)
    }

    @Test fun missedBoxIsDismissedBySwipe() {
        missed(); todayScreen()
        wait("Chuông 00:01 không kêu")
        rule.onNodeWithText("Chuông 00:01 không kêu", substring = true).performTouchInput { swipeRight(startX = left, endX = right * 1.5f, durationMillis = 120) }
        rule.waitMain(10_000) { !has("Chuông 00:01 không kêu") }
    }

    @Test fun boxesInAllThemesAndBigText() {
        missed(); battery(12, 0)
        var mode by androidx.compose.runtime.mutableIntStateOf(1); var scale by androidx.compose.runtime.mutableFloatStateOf(1f)
        rule.setContent {
            CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides Density(androidx.compose.ui.platform.LocalDensity.current.density, scale)) {
                ChuongTheme(mode) { Box(Modifier.fillMaxSize().background(pal.bg)) { TodayScreen({}, {}, {}, {}, {}, {}, {}) } }
            }
        }
        wait("Pin còn 12%")
        for (set in 0..2) for (m in 1..2) { ThemeSet.set(ctx, set); mode = m; rule.waitForIdle(); wait("Pin còn 12%"); shot("khung-$set-$m") }
        ThemeSet.set(ctx, 0); mode = 1; scale = 1.69f; rule.waitForIdle(); wait("Pin còn 12%"); shot("khung-chu-lon")
    }

    // ───────── E11 ─────────

    @Test fun lowBatteryBoxComesAndGoesWithTheCharger() {
        battery(15, 0); todayScreen()
        wait("Pin còn 15%, chưa cắm sạc. Hết pin thì chuông không kêu.")
        battery(15, BatteryManager.BATTERY_PLUGGED_AC)
        rule.waitMain(10_000) { !has("chưa cắm sạc") }
        battery(60, 0); rule.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(has("chưa cắm sạc"))
    }

    // ───────── D15 ─────────

    /** Bộ Bầu trời: màn có thanh tiêu đề và nút ở chân vẫn bấm được như hai bộ kia. */
    @Test fun skyThemeKeepsButtonsWorking() {
        ThemeSet.set(ctx, ThemeSet.SKY)
        var made = false
        show { CreateProgramScreen({}, { made = true }) }
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Khóa thử bộ trời")
        rule.onNodeWithText("Tạo").performClick()
        rule.waitMain(10_000) { made }
    }

    @Test fun skyThemeSettingsTitleIsReachable() {
        ThemeSet.set(ctx, ThemeSet.SKY)
        show { SettingsScreen({}, 0, {}, {}) }
        rule.onNodeWithText("Cài đặt").performTouchInput { down(center); up() }
    }

    // ───────── D7 ─────────

    @Test fun templatesSortedByCourseLengthThenOther() {
        fun p(id: Long, name: String, course: Boolean = true) = Program(id = id, name = name, isCourse = course, dayCount = 1, createdAt = id)
        val l = listOf(
            p(1, "Ngày không có khóa thiền", false), p(2, "Tên tự đặt"), p(3, "Khóa 1 ngày"), p(4, "Nhạc thiền chung", false), p(5, "Khóa 3 ngày"),
            p(6, "Khóa trẻ em 1 ngày"), p(7, "Khóa Satipatthana"), p(8, "Khóa 10 ngày"), p(9, "Khóa 10 ngày (2)"), p(10, "Khóa 1 ngày tự tu"),
        )
        assertEquals(listOf(1L, 8, 9, 7, 5, 3, 10, 6, 4, 2), sortPrograms(l, 1).map { it.id })
        // Mẫu đang mặc định luôn đứng đầu, kể cả khi là loại khác.
        assertEquals(2L, sortPrograms(l, 2).first().id)
        val en = listOf(p(1, "1-day course"), p(2, "Children's 1-day course"), p(3, "10-day course"), p(4, "Satipatthana course"), p(5, "3-day course"))
        assertEquals(listOf(3L, 4, 5, 1, 2), sortPrograms(en).map { it.id })
    }

    @Test fun templateListShowsOtherHeader() {
        runBlocking { Plan.setDefault(ctx, Seed.DEFAULT_ID); db.programs().insert(Program(name = "Khóa phục vụ", isCourse = true, dayCount = 1, createdAt = 5)) }
        show { ProgramsScreen({}, {}, {}) }
        wait("Khóa phục vụ"); wait("Khác")
        shot("mau-khoa")
    }

    // ───────── D8 ─────────

    @Test fun adminIsOnePage() {
        Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        Pin.set(ctx, "2580")
        show { AdminScreen({}, {}) }
        listOf("Điều khiển từ xa", "Mã PIN của Chống bấm nhầm", "Đặt mã PIN khác", "Bỏ mã PIN", "Tải bản sao lưu lên cloud", "Tải bản sao lưu từ cloud", "Các bản tự sao lưu trên máy này", "Hướng dẫn quản trị")
            .forEach { rule.onNodeWithText(it).performScrollTo().assertExists() }
        rule.onNodeWithText("Điều khiển từ xa").performScrollTo()
        shot("quan-tri")
        // Bỏ mã PIN: hỏi lại, Hủy thì còn nguyên.
        rule.onNodeWithText("Bỏ mã PIN").performScrollTo().tap(); wait("Bỏ mã PIN?")
        rule.onNodeWithText("Hủy").tap(); rule.waitForIdle()
        assertTrue(Pin.isSet(ctx))
    }

    // ───────── E4 ─────────

    private fun key(b: Bell) = Triple(b.hour * 60 + b.minute, b.name, b.enabled)
    private fun day(pid: Long, d: Int) = runBlocking { db.bells().day(pid, d).map(::key).sortedBy { it.toString() } }
    private fun editToday() = runBlocking {
        val m = Plan.of(ctx, today).main; val b = db.bells().day(m.program.id, m.day).first()
        val (o, n) = TodayEdit.toToday(ctx, m.program, today.toEpochDay(), b, b.copy(name = "Đổi riêng hôm nay"))
        BellOps.direct(ctx, o, n)
    }
    private fun menu(row: String, confirm: String) {
        rule.onNodeWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").tap()
        wait(row); rule.waitMain(10_000) { rule.onAllNodes(hasText(row) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(row).onLast().tap(); wait("$row?")
        rule.onAllNodesWithText(confirm).onLast().tap()
    }
    private fun undone(said: String, ok: () -> Boolean) { wait(said); rule.onNodeWithText("Hoàn tác").tap(); rule.waitMain(10_000) { ok() } }

    @Test fun saveToTemplateCanBeUndone() {
        editToday(); val before = day(1, 0)
        todayScreen(); wait("Đã sửa riêng trong ngày")
        menu("Cập nhật ngày này vào mẫu khóa", "Cập nhật")
        rule.waitMain(10_000) { day(1, 0) != before }
        undone("Đã cập nhật ngày này vào mẫu khóa") { day(1, 0) == before && runBlocking { Plan.of(ctx, today).main.program.forDay } != null }
        val m = runBlocking { Plan.of(ctx, today).main }
        assertTrue(day(m.program.id, m.day).any { it.second == "Đổi riêng hôm nay" })
    }

    @Test fun restoreFromTemplateCanBeUndone() {
        editToday()
        todayScreen(); wait("Đã sửa riêng trong ngày")
        menu("Khôi phục ngày này theo mẫu khóa", "Khôi phục")
        rule.waitMain(10_000) { runBlocking { Plan.of(ctx, today).main.program.forDay } == null }
        undone("Đã khôi phục ngày này theo mẫu khóa") { runBlocking { Plan.allBellsOn(ctx, today).any { it.first.name == "Đổi riêng hôm nay" } } }
    }

    // ───────── E7 ─────────

    @Test fun editScheduleHasNoDeleteButton() {
        val id = runBlocking { db.runs().insert(CourseRun(programId = 2, name = "", startDay = today.plusDays(20).toEpochDay())) }
        show { AddRunScreen(id, {}) }
        wait("Lưu"); rule.waitForIdle()
        assertFalse(has("Xóa lịch này"))
    }

    // ───────── E1 ─────────

    @Test fun quickTestAsksFirst() {
        show { CheckScreen({}, false) }
        rule.waitMain(10_000) { rule.onAllNodes(hasText("Chạy thử nhanh (khoảng", substring = true) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Chạy thử nhanh (khoảng", substring = true).performScrollTo().tap()
        wait("Chạy thử nhanh?"); assertNull(vn.chuongthien.app.alarm.RingService.state.value)
        assertTrue(has("mọi người đều nghe thấy"))
        assertNull(org.robolectric.Shadows.shadowOf(ctx).peekNextStartedService())
        rule.onNodeWithText("Chạy thử").tap(); rule.waitForIdle()
        rule.waitMain(5_000) { org.robolectric.Shadows.shadowOf(ctx).peekNextStartedService() != null }
    }
}
