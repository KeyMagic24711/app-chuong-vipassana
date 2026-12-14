package vn.chuongthien.app

import android.app.AlarmManager
import android.content.pm.ActivityInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.MainActivity
import java.time.LocalDate
import java.time.LocalTime

/** Chạy trên máy ảo: mở app, đi qua từng màn, thêm một chuông, đặt chuông ngắn, xoay màn hình. */
@RunWith(AndroidJUnit4::class)
class UiFlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun launch(): ActivityScenario<MainActivity> {
        Prefs(ctx).lang = "vi"
        Lang.load(ctx)
        ctx.getSharedPreferences("ui", 0).edit().putBoolean("seenCheck", true).commit()
        return ActivityScenario.launch(MainActivity::class.java)
    }

    private fun waitText(t: String) = rule.waitUntil(10_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun menu(item: String) {
        rule.onNodeWithContentDescription("Mở menu").performClick()
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    @Test fun walkEveryMainScreen() {
        launch().use {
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

    @Test fun addBellFromToday() {
        launch().use {
            waitText("Ngày thường")
            val before = runBlocking { AppDb.get(ctx).bells().all().size }
            rule.onAllNodesWithContentDescription("Thêm chuông")[0].performClick()
            waitText("Giờ chuông")
            rule.onNodeWithText("Lưu").performScrollTo().performClick()
            rule.waitUntil(10_000) { runBlocking { AppDb.get(ctx).bells().all().size == before + 1 } }
            assertTrue(runBlocking { AppDb.get(ctx).bells().all().any { it.name.startsWith("Chuông ") } })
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
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            rule.waitForIdle(); waitText("Âm lượng chuông")
            sc.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            rule.waitForIdle(); waitText("Âm lượng chuông")
        }
    }
}
