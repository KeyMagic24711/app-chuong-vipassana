package vn.chuongthien.app

import android.app.AlarmManager
import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.RingActivity

/** Phát thử một chuông: mở màn chuông đang kêu, nhưng không ghi lịch sử, không đổi lịch hẹn, không đụng Tạm tắt. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreviewTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }

    @Test fun previewOpensRingScreenAndLeavesNoTrace() = runBlocking {
        val startedAt = System.currentTimeMillis()
        Scheduler.reschedule(app, Scheduler.Mode.PLAIN)
        val alarmBefore = shadowOf(app.getSystemService(AlarmManager::class.java)).peekNextScheduledAlarm()?.triggerAtTime
        val historyBefore = AppDb.get(app).history().observeRecent().first().size
        val pauseBefore = Prefs(app).pauseUntil
        val tone = AppDb.get(app).ringtones().all().firstOrNull()?.id ?: 0L

        RingService.previewWithScreen(app, listOf(tone), "Thức dậy", System.currentTimeMillis(), "Ngày không có khóa thiền")
        val started = shadowOf(app).nextStartedActivity
        assertEquals(RingActivity::class.java.name, started.component?.className)
        val svcIntent = shadowOf(app).nextStartedService
        val svc = Robolectric.buildService(RingService::class.java, svcIntent).create().startCommand(0, 1)
        idle()
        val st = RingService.state.value
        if (st != null) {
            assertTrue(st.preview)
            assertEquals("Thức dậy", st.title)
            assertEquals("Ngày không có khóa thiền", st.plan)
        }
        RingService.stop(app)
        svc.get().onStartCommand(shadowOf(app).nextStartedService, 0, 2)
        idle()
        svc.destroy()
        idle()

        assertNull(RingService.state.value)
        assertEquals(historyBefore, AppDb.get(app).history().observeRecent().first().size)
        // peek chỉ xem, không lấy hẹn giờ ra khỏi danh sách (nextScheduledAlarm lấy ra luôn, lần đọc sau thấy hẹn khác).
        // Chuông thật đến giờ ngay lúc chạy test thì lịch hẹn đổi theo, không do phát thử: bỏ qua so sánh lúc đó.
        if (alarmBefore == null || alarmBefore > startedAt + 120_000)
            assertEquals(alarmBefore, shadowOf(app.getSystemService(AlarmManager::class.java)).peekNextScheduledAlarm()?.triggerAtTime)
        assertEquals(pauseBefore, Prefs(app).pauseUntil)
    }

    private fun previewIntentFlag(groupSit: Boolean): Boolean {
        RingService.preview(app, listOf(1L), "Thiền nhóm", System.currentTimeMillis(), "Ngày 1", groupSit)
        return shadowOf(app).nextStartedService.getBooleanExtra(RingService.EXTRA_GROUP_SIT, !groupSit)
    }

    /** Phát thử chuông của chương trình Thiền chung phải mang cờ này sang service để màn chuông hiện thanh tua. */
    @Test fun previewOfGroupSitProgramCarriesSeekBarFlag() = assertTrue(previewIntentFlag(true))

    @Test fun previewOfNormalProgramCarriesNoSeekBarFlag() = assertFalse(previewIntentFlag(false))
}
