package vn.chuongthien.app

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

    private fun waitText(t: String) = rule.waitUntil(10_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    /** Dòng trong màn Cài đặt (chữ giống nhãn trong menu bên nên lọc theo vùng cuộn). */
    private fun settingsRow(t: String) = rule.onNode(hasText(t) and hasAnyAncestor(hasScrollAction())).performScrollTo().performClick()

    private fun inDialog(t: String) = rule.onNode(hasText(t) and hasAnyAncestor(isDialog())).performClick()

    private fun menu(item: String) {
        rule.onNodeWithContentDescription("Mở menu").performClick()
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    @Test fun walkEveryMainScreen() {
        launch(showPause = true).use {
            waitText("Ngày thường")
            menu("Lịch khóa thiền"); waitText("Sắp tới")
            menu("Chương trình chuông"); waitText("Khoá 10 ngày")
            rule.onNodeWithText("Khoá 10 ngày").performClick(); waitText("Bắt đầu khóa")
            rule.onNodeWithContentDescription("Quay lại").performClick()
            menu("Cài đặt"); waitText("Âm lượng chuông")
            rule.onNodeWithText("Khắc phục sự cố").performScrollTo().performClick(); waitText("Cho phép")
            rule.onNodeWithContentDescription("Quay lại").performClick()
            rule.onNodeWithText("Sao lưu và khôi phục").performScrollTo().performClick(); waitText("Xuất file sao lưu")
            rule.onNodeWithContentDescription("Về Hôm nay").performClick()
            waitText("Bắt đầu khóa thiền")
            menu("Tạm tắt chuông"); waitText("Hết hôm nay")
            rule.onNodeWithText("Hủy").performClick()
        }
    }

    @Test fun switchLanguageBothWays() {
        launch().use {
            waitText("Ngày thường")
            menu("Cài đặt"); waitText("Âm lượng chuông")
            settingsRow("Ngôn ngữ")
            waitText("Theo máy")
            inDialog("English")
            waitText("Bell volume")
            rule.onNodeWithContentDescription("Open menu").performClick()
            rule.onNodeWithText("Bell programs").performClick()
            waitText("10-day course")
            rule.onNodeWithContentDescription("Open menu").performClick()
            rule.onNodeWithText("Course schedule").performClick()
            waitText("Upcoming")
            rule.onNodeWithContentDescription("Open menu").performClick()
            rule.onNodeWithText("Settings").performClick()
            settingsRow("Language")
            inDialog("Tiếng Việt")
            waitText("Âm lượng chuông")
        }
    }

    @Test fun addBellFromToday() {
        launch().use {
            waitText("Ngày thường")
            val before = runBlocking { AppDb.get(ctx).bells().all().size }
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Giờ chuông")
            rule.onNodeWithText("Lưu").performClick()
            rule.waitUntil(10_000) { runBlocking { AppDb.get(ctx).bells().all().size == before + 1 } }
            assertTrue(runBlocking { AppDb.get(ctx).bells().all().any { it.name.startsWith("Chuông ") } })
        }
    }

    @Test fun previewShowsRealRingScreenWithoutTrace() {
        launch().use {
            waitText("Ngày thường")
            val history = runBlocking { AppDb.get(ctx).history().observeRecent().first().size }
            val alarm = ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Giờ chuông")
            rule.onNodeWithText("Phát thử chuông này").performClick()
            waitText("DỪNG CHUÔNG"); waitText("PHÁT THỬ")
            assertTrue(RingService.state.value?.preview == true)
            rule.onNodeWithContentDescription("Dừng chuông").performClick()
            rule.waitUntil(10_000) { RingService.state.value == null }
            waitText("Giờ chuông")
            assertEquals(history, runBlocking { AppDb.get(ctx).history().observeRecent().first().size })
            assertEquals(alarm, ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime)
        }
    }

    @Test fun pauseHiddenByDefault() {
        launch().use {
            waitText("Ngày thường")
            rule.onNodeWithContentDescription("Mở menu").performClick()
            waitText("Lịch khóa thiền")
            rule.onAllNodesWithText("Tạm tắt chuông").assertCountEquals(0)
        }
    }

    @Test fun typeTimeWithPhoneKeyboardThenSave() {
        launch().use {
            waitText("Ngày thường")
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Tên chuông")
            val t = rule.onNodeWithTag("bell-time")
            t.performClick()
            rule.waitForIdle()
            t.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(0, 4)))
            t.performTextInput("347")
            t.performImeAction()
            waitText("03:47")
            rule.onNodeWithText("Lưu").performClick()
            rule.waitUntil(10_000) { runBlocking { AppDb.get(ctx).bells().all().any { it.hour == 3 && it.minute == 47 } } }
        }
    }

    @Test fun tapTimeAndLeaveKeepsTime() {
        launch().use {
            waitText("Ngày thường")
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Tên chuông")
            rule.onNodeWithTag("bell-time").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("bell-time").performImeAction()
            waitText("04:00")
            rule.onNodeWithText("04:00").assertExists()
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

    @Test fun survivesRotation() {
        launch().use { sc ->
            waitText("Ngày thường")
            menu("Cài đặt"); waitText("Âm lượng chuông")
            rule.onNodeWithText("Loa và tai nghe").performScrollTo().performClick(); waitText("Tắt loa ngoài")
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            rule.waitForIdle(); waitText("Tắt loa ngoài")
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            rule.waitForIdle(); waitText("Tắt loa ngoài")
        }
    }
}
