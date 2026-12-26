package vn.chuongthien.app

import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Seed
import android.app.AlarmManager
import android.content.pm.ActivityInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextRange
import vn.chuongthien.app.ui.MainActivity
import vn.chuongthien.app.ui.ThemeSet
import java.time.LocalDate
import java.time.LocalTime

/** Chạy trên máy ảo: mở app, đi qua từng màn, thêm một chuông, đặt chuông ngắn, xoay màn hình. */
@RunWith(AndroidJUnit4::class)
class UiFlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun launch(showPause: Boolean = false): ActivityScenario<MainActivity> {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { Lang.set(ctx, Lang.VI); Prefs(ctx).showPause = showPause }
        ctx.getSharedPreferences("ui", 0).edit().putBoolean("seenCheck", true).commit()
        return ActivityScenario.launch(MainActivity::class.java)
    }

    /** Bản 1.3-thu5 (mockup M7a): Tạm tắt chuông nằm trong menu ⋮ của màn hình "Hôm nay", không còn ở menu ☰. */
    private fun pauseFromTodayMenu() {
        rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").performClick()
        rule.onNodeWithText("Tạm tắt chuông").performClick()
        rule.waitForIdle()
    }

    private fun closePause() = back()
    private fun back() { InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK); rule.waitForIdle() }

    private fun waitText(t: String) = rule.waitUntil(10_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    /** Chờ [cond] (thường là dữ liệu đã lưu); quá 10 giây thì ghi rõ màn đang hiện gì (Kiểm thử run 50476390971 chỉ báo "quá 10 giây"). */
    private fun waitSaved(what: String, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!cond()) {
            if (System.currentTimeMillis() > end) {
                val shown = listOf("Vẫn lưu", "Sửa giờ", "Chưa lưu thay đổi", "Nhập mật khẩu", "Tên chuông", "Lưu")
                    .filter { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
                throw AssertionError("Quá 10 giây chưa lưu $what; màn đang hiện: $shown")
            }
            rule.waitForIdle()
            Thread.sleep(100)
        }
    }

    /** Danh sách dài chỉ dựng phần đang thấy: cuộn tới dòng có chữ [t]. */
    private fun reach(t: String, part: Boolean = false) { rule.onAllNodes(hasScrollToIndexAction())[0].performScrollToNode(hasText(t, substring = part)); rule.waitForIdle() }
    private fun openDays() { reach("Từng ngày", true); rule.onNodeWithText("Hiện").performClick(); rule.waitForIdle() }

    /** Nút ở chân bảng (Lưu, Tạo): bấm qua thao tác ngữ nghĩa vì bàn phím đang đóng lại có thể che. */
    private fun press(t: String) = rule.onNode(hasText(t) and hasClickAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)

    /** Dòng trong màn Cài đặt (chữ giống nhãn trong menu bên nên lọc theo vùng cuộn). */
    private fun settingsRow(t: String) = rule.onNode(hasText(t) and hasAnyAncestor(hasScrollAction())).performScrollTo().performClick()

    /** Chụp cả màn máy ảo (kể cả màn chuông đang kêu ở task riêng) vào /sdcard/Download/vip-shots, CI kéo về làm artifact. */
    private fun screencap(name: String) {
        rule.waitForIdle(); Thread.sleep(800)
        val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
        for (cmd in listOf("mkdir -p /sdcard/Download/vip-shots", "screencap -p /sdcard/Download/vip-shots/$name.png")) {
            android.os.ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(cmd)).use { it.readBytes() }
        }
    }

    private fun inDialog(t: String) = rule.onNode(hasText(t) and hasAnyAncestor(isDialog())).performClick()

    private fun menu(item: String) {
        val tag = when (item) {
            "Hôm nay", "Today" -> "nav-today"
            "Lịch khóa thiền", "Mẫu khóa", "Course schedule", "Templates" -> "nav-courses"
            "Cài đặt", "Settings" -> "nav-settings"
            else -> error("Không có mục thanh đáy: $item")
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
        // Bản 1.6: Lịch và Mẫu khóa là hai thẻ của màn Khóa thiền.
        when (item) {
            "Lịch khóa thiền" -> rule.onNodeWithText("Lịch").performClick()
            "Mẫu khóa" -> rule.onNodeWithText("Mẫu khóa").performClick()
            "Course schedule" -> rule.onNodeWithText("Schedule").performClick()
            "Templates" -> rule.onNodeWithText("Templates").performClick()
        }
        rule.waitForIdle()
    }

    @Test fun walkEveryMainScreen() {
        launch().use {
            waitText("Ngày không có khóa thiền")
            menu("Lịch khóa thiền"); waitText("Lịch tháng")
            // 1.6c, B6: lịch tháng thu gọn, bấm dòng Lịch tháng mới xổ ra.
            rule.onAllNodesWithText("xếp khóa từ ngày đó", substring = true).assertCountEquals(0)
            rule.onNode(hasText("Hiện") and hasAnyAncestor(hasTestTag("cal-toggle"))).performClick(); waitText("Ẩn")
            menu("Mẫu khóa"); waitText("Khóa 10 ngày")
            rule.onNodeWithText("Khóa 10 ngày").performClick(); waitText("Kiểu ngày")
            rule.onNodeWithContentDescription("Quay lại").performClick()
            menu("Cài đặt"); waitText("Âm lượng chuông")
            rule.onNodeWithText("Kiểm tra máy").performScrollTo().performClick(); waitText("Cho phép")
            rule.onNodeWithContentDescription("Quay lại").performClick()
            rule.onNodeWithText("Sao lưu và đổi máy").performScrollTo().performClick(); waitText("Xuất file sao lưu")
            rule.onNodeWithContentDescription("Quay lại").performClick()
            menu("Hôm nay"); waitText("Ngày không có khóa thiền")
            pauseFromTodayMenu(); waitText("Đến hết ngày")
            closePause()
        }
    }

    /** Giữ lâu một ngày: bảng Tùy chọn của ngày (như v0.1.19), có Đặt làm ngày bắt đầu khóa và Chèn ngày. */
    @Test fun longPressDayShowsDayOptions() {
        launch().use {
            waitText("Ngày không có khóa thiền")
            menu("Mẫu khóa"); waitText("Khóa 10 ngày")
            rule.onNodeWithText("Khóa 10 ngày").performClick(); waitText("Kiểu ngày")
            // Bản 1.6: danh sách từng ngày xếp gọn dưới các kiểu ngày.
            openDays()
            reach("Ngày 3"); rule.onNodeWithText("Ngày 3").performTouchInput { longClick() }
            waitText("Đặt làm ngày bắt đầu khóa")
            rule.onNodeWithText("Chèn ngày trước").assertIsDisplayed()
            rule.onNodeWithText("Chèn ngày sau").assertIsDisplayed()
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
            rule.waitUntil(5_000) { rule.onAllNodesWithText("Chèn ngày trước").fetchSemanticsNodes().isEmpty() }
        }
    }

    @Test fun switchLanguageBothWays() {
        launch().use {
            waitText("Ngày không có khóa thiền")
            menu("Cài đặt"); waitText("Âm lượng chuông")
            settingsRow("Ngôn ngữ")
            waitText("English")
            // 1.1a: chỉ còn Tiếng Việt và English, không còn "Theo máy".
            // (Mục Giao diện vẫn có "Theo máy" nên chỉ xét trong hộp chọn ngôn ngữ.)
            rule.onAllNodes(hasText("Theo máy") and hasAnyAncestor(isDialog())).assertCountEquals(0)
            inDialog("English")
            waitText("Bell volume")
            menu("Templates")
            waitText("10-day course")
            menu("Course schedule")
            waitText("Month calendar")
            menu("Settings")
            settingsRow("Language")
            inDialog("Tiếng Việt")
            waitText("Âm lượng chuông")
        }
    }

    /** Bản 1.6b: thêm chuông ở Hôm nay, bấm Lưu thì hỏi "Thêm cho ngày nào?"; chọn dòng nào là lưu ngay. */
    private fun chooseTodayOnly() { waitText("Thêm cho ngày nào?"); press("Chỉ hôm nay"); rule.waitForIdle() }

    /** Thêm chuông ở Hôm nay, chọn Chỉ hôm nay: chỉ hôm nay có thêm chuông, lịch gốc giữ nguyên. */
    @Test fun addBellFromToday() {
        val db = AppDb.get(ctx)
        val today = java.time.LocalDate.now()
        try {
            launch().use {
                waitText("Ngày không có khóa thiền")
                val todayBefore = runBlocking { Plan.allBellsOn(ctx, today).size }
                val srcBefore = runBlocking { db.bells().program(Seed.DEFAULT_ID).size }
                rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
                waitText("Tên chuông")
                press("Lưu"); chooseTodayOnly()
                rule.waitUntil(10_000) { runBlocking { Plan.allBellsOn(ctx, today).size == todayBefore + 1 } }
                assertEquals(srcBefore, runBlocking { db.bells().program(Seed.DEFAULT_ID).size })
                waitText("Đã sửa riêng trong ngày")
            }
        } finally {
            runBlocking { db.programs().overrides().forEach { Courses.dropProgram(db, it.id) } }
        }
    }

    @Test fun previewShowsRealRingScreenWithoutTrace() {
        launch().use {
            waitText("Ngày không có khóa thiền")
            val history = runBlocking { AppDb.get(ctx).history().observeRecent().first().size }
            val alarm = ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Tên chuông")
            rule.onNodeWithText("Phát thử").performClick()
            waitText("DỪNG")
            assertTrue(RingService.state.value?.preview == true)
            screencap("phat-thu-tu-sua-chuong")
            rule.onNodeWithText("DỪNG").performClick()
            rule.waitUntil(10_000) { RingService.state.value == null }
            waitText("Tên chuông")
            assertEquals(history, runBlocking { AppDb.get(ctx).history().observeRecent().first().size })
            assertEquals(alarm, ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime)
        }
    }

    /** Lỗi cũ (v0.1.19): chạm Hôm nay hoặc tiêu đề ngày lại tự mở bảng Tạm tắt chuông. */
    @Test fun tappingTodayNeverOpensPause() {
        launch().use { sc ->
            waitText("Ngày không có khóa thiền")
            pauseFromTodayMenu(); waitText("Đến hết ngày")
            closePause()
            rule.waitUntil(5_000) { rule.onAllNodesWithText("Đến hết ngày").fetchSemanticsNodes().isEmpty() }
            rule.onAllNodesWithText("Ngày không có khóa thiền")[0].performClick()
            menu("Hôm nay")
            menu("Cài đặt"); waitText("Âm lượng chuông")
            menu("Hôm nay"); waitText("Ngày không có khóa thiền")
            rule.onAllNodesWithText("Ngày không có khóa thiền")[0].performClick()
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            waitText("Ngày không có khóa thiền")
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            waitText("Ngày không có khóa thiền")
            rule.waitForIdle()
            rule.onAllNodesWithText("Đến hết ngày").assertCountEquals(0)
        }
    }

    /** Tạo khóa thiền đúng thứ tự: tạo chương trình → thêm ngày → chạm một ngày để thêm chuông → xếp lịch. */
    @Test fun createCourseAddDaysThenBellsThenSchedule() {
        // Không hỏi mật khẩu: bỏ tích mọi thao tác và tắt "Yêu cầu mật khẩu" (khóa thiền mới tự bật Bảo vệ bằng mật khẩu).
        InstrumentationRegistry.getInstrumentation().runOnMainSync { Prefs(ctx).locked = emptySet(); Prefs(ctx).askPassword = false }
        try {
            launch().use {
                waitText("Ngày không có khóa thiền")
                menu("Mẫu khóa"); waitText("Khóa 10 ngày")
                rule.onNodeWithTag("nav-add").performClick()
                waitText("Tên chương trình")
                rule.onAllNodes(hasSetTextAction())[0].performTextInput("Khóa thử ba ngày")
                rule.onAllNodes(isToggleable())[0].performClick()
                press("Tạo")
                // Khóa thiền mới: không có nút thêm chuông ngay, chỉ có hướng dẫn thêm ngày.
                waitText("Chương trình chưa có chuông")
                rule.onAllNodesWithContentDescription("Thêm chuông").assertCountEquals(0)
                // Số ngày ghi vào cơ sở dữ liệu rồi màn mới vẽ lại: chờ từng lần, bấm liền hai cái có thể chỉ tính một.
                for (n in 2..3) {
                    rule.onAllNodesWithText("Thêm ngày")[0].performScrollTo().performClick()
                    rule.waitUntil(10_000) { runBlocking { AppDb.get(ctx).programs().all().first { it.name == "Khóa thử ba ngày" }.dayCount == n } }
                    rule.waitForIdle()
                }
                openDays()
                reach("Ngày 1")
                rule.onNodeWithText("Ngày 1").performClick()
                waitText("Ngày này chưa có chuông nào")
                rule.onNodeWithText("Thêm chuông").performClick()
                waitText("Tên chuông")
                val t = rule.onNodeWithTag("bell-time")
                t.performClick(); rule.waitForIdle()
                t.performTextInput("0500")
                t.performImeAction()
                waitText("05:00")
                press("Lưu")
                rule.waitUntil(10_000) {
                    runBlocking {
                        val p = AppDb.get(ctx).programs().all().firstOrNull { it.name == "Khóa thử ba ngày" }
                        p != null && p.isCourse && p.dayCount == 3 && AppDb.get(ctx).bells().program(p.id).any { it.day == 1 && it.hour == 5 && it.minute == 0 }
                    }
                }
                while (rule.onAllNodesWithContentDescription("Quay lại").fetchSemanticsNodes().isNotEmpty()) { rule.onAllNodesWithContentDescription("Quay lại")[0].performClick(); rule.waitForIdle() }
                menu("Lịch khóa thiền"); waitText("Lịch tháng")
                rule.onNodeWithTag("nav-add").performClick()
                // Màn thêm lịch chọn sẵn một khóa; chạm ô chương trình để đổi sang khóa vừa tạo.
                waitText("Xếp khóa thiền")
                waitText("· Khóa thiền")
                rule.onAllNodes(hasText("· Khóa thiền", substring = true) and hasClickAction())[0].performClick()
                inDialog("Khóa thử ba ngày")
                inDialog("Chọn")
                press("Lưu")
                rule.waitUntil(10_000) { runBlocking { AppDb.get(ctx).runs().all().any { it.name == "Khóa thử ba ngày" } } }
            }
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync { Prefs(ctx).locked = vn.chuongthien.app.data.Act.DEFAULTS; Prefs(ctx).askPassword = true }
        }
    }

    /** Nghe thử ở màn Nhạc chuông chỉ phát tiếng ngay tại dòng đó (bấm lại để dừng), không mở màn chuông đang kêu. */
    @Test fun previewFromSoundsPlaysInline() {
        launch().use {
            waitText("Ngày không có khóa thiền")
            menu("Cài đặt"); waitText("Âm lượng chuông")
            settingsRow("Nhạc chuông")
            // Bản 1.3: nhóm "Có sẵn" đổi tên thành "Chuông" (nhóm nhạc, việc 13).
            waitText("Chuông")
            // Danh sách nhạc nạp từ cơ sở dữ liệu nên chờ nút Nghe thử hiện ra rồi mới bấm.
            rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription("Nghe thử").fetchSemanticsNodes().isNotEmpty() }
            rule.onAllNodesWithContentDescription("Nghe thử")[0].performClick()
            rule.waitUntil(10_000) { RingService.state.value?.preview == true }
            rule.onAllNodesWithContentDescription("Dừng nghe thử").assertCountEquals(1)
            rule.onAllNodesWithText("DỪNG").assertCountEquals(0)
            screencap("nghe-thu-nhac-chuong")
            rule.onNodeWithContentDescription("Dừng nghe thử").performClick()
            rule.waitUntil(10_000) { RingService.state.value == null }
        }
    }

    /** Bản 1.5: bỏ ngăn kéo ☰, thay bằng thanh nổi đáy (bản 1.6: 3 mục và nút +); không bao giờ có Tạm tắt chuông trên thanh điều hướng. */
    @Test fun pauseNeverInDrawer() {
        launch(showPause = true).use {
            waitText("Ngày không có khóa thiền")
            rule.onAllNodesWithContentDescription("Mở menu").assertCountEquals(0)
            for (tag in listOf("nav-today", "nav-courses", "nav-settings", "nav-add")) {
                rule.onNodeWithTag(tag).assertExists()
            }
            rule.onAllNodesWithText("Tạm tắt chuông").assertCountEquals(0)
        }
    }

    @Test fun typeTimeWithPhoneKeyboardThenSave() {
        launch().use {
            waitText("Ngày không có khóa thiền")
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Tên chuông")
            val t = rule.onNodeWithTag("bell-time")
            t.performClick()
            rule.waitForIdle()
            t.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(0, 4)))
            t.performTextInput("347")
            t.performImeAction()
            waitText("03:47")
            // Bấm qua thao tác ngữ nghĩa: bàn phím đang đóng lại có thể che nút Lưu ở cuối màn, chạm theo tọa độ thì trượt.
            press("Lưu"); chooseTodayOnly()
            waitSaved("chuông 03:47") { runBlocking { AppDb.get(ctx).bells().all().any { it.hour == 3 && it.minute == 47 } } }
            runBlocking { AppDb.get(ctx).let { db -> db.programs().overrides().forEach { Courses.dropProgram(db, it.id) } } }
        }
    }

    @Test fun tapTimeAndLeaveKeepsTime() {
        launch().use {
            waitText("Ngày không có khóa thiền")
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Tên chuông")
            val shown = { rule.onNodeWithTag("bell-time").fetchSemanticsNode().config[SemanticsProperties.EditableText].text }
            rule.waitUntil(5_000) { shown().isNotEmpty() }
            val before = shown()
            rule.onNodeWithTag("bell-time").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("bell-time").performImeAction()
            rule.waitForIdle()
            assertEquals(before, shown())
        }
    }

    @Test fun shortBellIsScheduledWithAlarmClock() = runBlocking {
        val t = LocalTime.now().plusMinutes(2)
        val day = Plan.defaultDay(ctx, LocalDate.now())
        AppDb.get(ctx).bells().insert(Bell(hour = t.hour, minute = t.minute, name = "Chuông thử", ringtoneId = AppDb.get(ctx).ringtones().all().first().id, programId = day.program.id, day = day.day))
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        val next = ctx.getSystemService(AlarmManager::class.java).nextAlarmClock
        assertTrue("Chưa hẹn chuông", next != null && next.triggerTime - System.currentTimeMillis() in 0..180_000)
    }

    /** Bản 1.6d: bộ màu Bầu trời vẽ được bằng bộ vẽ thật ở mọi màn chính, nền sáng và nền tối (test Robolectric không chạy qua bộ vẽ của máy). */
    @Test fun skyThemeOnMainScreens() {
        val old = Prefs(ctx).themeSet; val mode = Prefs(ctx).themeMode
        fun set(set: Int, m: Int) = InstrumentationRegistry.getInstrumentation().runOnMainSync { Prefs(ctx).themeMode = m; ThemeSet.set(ctx, set) }
        try {
            for (m in 1..2) {
                set(ThemeSet.SKY, m)
                launch().use {
                    waitText("Ngày không có khóa thiền"); screencap("bau-troi-hom-nay-$m")
                    menu("Mẫu khóa"); waitText("Khóa 10 ngày"); rule.waitForIdle()
                    menu("Cài đặt"); waitText("Âm lượng chuông"); screencap("bau-troi-cai-dat-$m")
                }
            }
        } finally { set(old, mode) }
    }

    @Test fun survivesRotation() {
        launch().use { sc ->
            waitText("Ngày không có khóa thiền")
            menu("Cài đặt"); waitText("Âm lượng chuông")
            rule.onNodeWithText("Chuông kêu ở đâu").performScrollTo().performClick(); waitText("Chỉ loa Bluetooth, tai nghe")
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            rule.waitForIdle(); waitText("Chỉ loa Bluetooth, tai nghe")
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            rule.waitForIdle(); waitText("Chỉ loa Bluetooth, tai nghe")
        }
    }
}
