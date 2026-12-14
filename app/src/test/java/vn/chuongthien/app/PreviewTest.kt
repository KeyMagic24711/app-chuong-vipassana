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
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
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
        val alarmBefore = shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm?.triggerAtTime
        val historyBefore = AppDb.get(app).history().observeRecent().first().size
        val pauseBefore = Prefs(app).pauseUntil
        val tone = AppDb.get(app).ringtones().all().firstOrNull()?.id ?: 0L

        RingService.previewWithScreen(app, listOf(tone), "Thức dậy", System.currentTimeMillis(), "Ngày thường")
        val started = shadowOf(app).nextStartedActivity
        assertEquals(RingActivity::class.java.name, started.component?.className)
        val svcIntent = shadowOf(app).nextStartedService
        val svc = Robolectric.buildService(RingService::class.java, svcIntent).create().startCommand(0, 1)
        idle()
        val st = RingService.state.value
        if (st != null) {
            assertTrue(st.preview)
            assertEquals("Thức dậy", st.title)
            assertEquals("Ngày thường", st.plan)
        }
        RingService.stop(app)
        svc.get().onStartCommand(shadowOf(app).nextStartedService, 0, 2)
        idle()
        svc.destroy()
        idle()

        assertNull(RingService.state.value)
        assertEquals(historyBefore, AppDb.get(app).history().observeRecent().first().size)
        // Chuông thật đến giờ ngay lúc chạy test thì lịch hẹn đổi theo, không do phát thử: bỏ qua so sánh lúc đó.
        if (alarmBefore == null || alarmBefore > startedAt + 120_000)
            assertEquals(alarmBefore, shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm?.triggerAtTime)
        assertEquals(pauseBefore, Prefs(app).pauseUntil)
    }

    private fun waitState(): RingService.RingState {
        repeat(100) {
            shadowOf(Looper.getMainLooper()).idle()
            RingService.state.value?.let { if (it.track.isNotEmpty() || it.title.isNotEmpty()) return it }
            Thread.sleep(50)
        }
        return RingService.state.value ?: error("Chuông không lên trạng thái")
    }

    private fun stopAll(svc: org.robolectric.android.controller.ServiceController<RingService>) {
        RingService.stop(app)
        svc.get().onStartCommand(shadowOf(app).nextStartedService, 0, 9)
        idle(); svc.destroy(); idle()
    }

    private fun preview(groupSit: Boolean): RingService.RingState {
        val tone = runBlocking { AppDb.get(app).ringtones().all().first().id }
        RingService.previewWithScreen(app, listOf(tone), "Thiền nhóm", System.currentTimeMillis(), "Ngày 1", groupSit)
        shadowOf(app).nextStartedActivity
        val svc = Robolectric.buildService(RingService::class.java, shadowOf(app).nextStartedService).create().startCommand(0, 1)
        val st = waitState()
        stopAll(svc)
        return st
    }

    @Test fun previewOfGroupSitProgramKeepsSeekBarFlag() = assertTrue(preview(true).groupSit)

    @Test fun previewOfNormalProgramHasNoSeekBarFlag() = assertFalse(preview(false).groupSit)

    private fun realRing(parts: String?, groupSit: Boolean): RingService.RingState {
        val tones = runBlocking { AppDb.get(app).ringtones().all().map { it.id } }
        val bellId = runBlocking {
            val db = AppDb.get(app)
            db.programs().get(1)?.let { db.programs().update(it.copy(groupSit = groupSit)) }
            db.bells().insert(Bell(hour = 5, minute = 0, name = "Thiền chung", ringtoneId = tones.first(), programId = 1, parts = parts))
        }
        val intent = android.content.Intent(app, RingService::class.java).setAction(RingService.ACTION_RING)
            .putExtra(Scheduler.EXTRA_BELL_ID, bellId).putExtra(Scheduler.EXTRA_AT, System.currentTimeMillis())
        val svc = Robolectric.buildService(RingService::class.java, intent).create().startCommand(0, 1)
        val st = waitState()
        stopAll(svc)
        return st
    }

    @Test fun realRingOfGroupSitProgramHasSeekBarFlag() {
        val st = realRing(null, true)
        assertFalse(st.preview)
        assertTrue(st.groupSit)
    }

    @Test fun realMultiPartRingOfGroupSitProgramHasSeekBarFlag() {
        val tones = runBlocking { AppDb.get(app).ringtones().all().map { it.id } }
        val ext = Ext(Ext.COMBO, listOf(Part(listOf(listOf(tones.first())), timing = Part.START), Part(listOf(listOf(tones.last())), timing = Part.AFTER)))
        assertTrue(realRing(ext.toJson(), true).groupSit)
    }

    @Test fun realRingOfNormalProgramHasNoSeekBarFlag() = assertFalse(realRing(null, false).groupSit)
}
