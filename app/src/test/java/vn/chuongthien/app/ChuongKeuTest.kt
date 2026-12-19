package vn.chuongthien.app

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import vn.chuongthien.app.alarm.Dnd
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Overlap
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.ui.ringingForUpdate
import java.time.LocalDate
import java.time.ZoneId

/** Bản 1.3.1, Bước 5: mục 11, 21, 10, 9, 20 (chuông kêu, Lịch sử, chồng giờ qua 0:00, cài bản cập nhật khi chuông kêu). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ChuongKeuTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private val day = LocalDate.now().plusDays(1)
    private val at = day.atTime(6, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private var pid = 0L
    private var historyStart = 0L
    private lateinit var x: Bell
    private lateinit var y: Bell
    private val am get() = ctx.getSystemService(AudioManager::class.java)

    @Before fun up() = runBlocking {
        Lang.set(ctx, Lang.VI)
        val p = Prefs(ctx)
        p.firedAt = 0; p.firedBell = 0; p.lastCheckedAt = 0; p.pauseUntil = 0; p.volRestore = ""; p.ringingName = ""; p.ringingAt = 0; p.dndRestore = -1
        historyStart = db.history().maxId() ?: 0L
        pid = db.programs().insert(Program(name = "Thử chuông kêu 1.3.1", isCourse = false, dayCount = 1))
        val bell = db.ringtones().all().first { it.uri == RingService.FALLBACK_URI }
        x = Bell(hour = 6, minute = 0, name = "Chuông sáng", ringtoneId = bell.id, programId = pid).let { it.copy(id = db.bells().insert(it)) }
        y = Bell(hour = 6, minute = 5, name = "Tụng kinh", ringtoneId = bell.id, programId = pid).let { it.copy(id = db.bells().insert(it)) }
        Plan.setDefault(ctx, pid)
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(600_000, 0) }
    }

    @After fun down() = runBlocking {
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        db.bells().deleteProgram(pid)
        db.programs().get(pid)?.let { db.programs().delete(it) }
        db.ringtones().all().filter { it.name == "Bài 20 phút" }.forEach { db.ringtones().delete(it) }
        val p = Prefs(ctx)
        p.firedAt = 0; p.firedBell = 0; p.volRestore = ""; p.ringingName = ""; p.ringingAt = 0; p.dndRestore = -1; p.armedAt = 0
        ShadowMediaPlayer.resetStaticState()
        // Lần 5b: xóa dòng Lịch sử test này ghi (giờ chuông là ngày mai nên đứng đầu màn Lịch sử, đẩy dòng của test sau
        // ra khỏi màn hình: HistoryLangTest đỏ ở Lần 5). Dòng ghi chậm (ghi Lịch sử chạy nền) thì xóa thêm một lần.
        repeat(2) {
            idle()
            db.openHelper.writableDatabase.execSQL("DELETE FROM history WHERE id > ?", arrayOf<Any>(historyStart))
        }
    }

    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }

    private fun ring(bellId: Long, start: Long) = Intent(ctx, RingService::class.java).setAction(RingService.ACTION_RING)
        .putExtra(Scheduler.EXTRA_BELL_ID, bellId).putExtra(Scheduler.EXTRA_AT, start).putExtra(Scheduler.EXTRA_DAY, day.toEpochDay())

    private suspend fun added(before: Set<Long>): List<HistoryEntry> = db.history().observeRecent().first().filter { it.id !in before }

    private fun waitHistory(before: Set<Long>, cond: (HistoryEntry) -> Boolean): HistoryEntry? =
        (1..50).firstNotNullOfOrNull { runBlocking { added(before) }.firstOrNull(cond) ?: run { Thread.sleep(100); null } }

    /** Mục 11: chuông tới giờ mà đã bị tắt (hoặc xóa) sau khi hẹn thì chuông đang kêu kêu tiếp. */
    @Test fun disabledOrDeletedBellDoesNotCutTheRingingBell() {
        val svc = Robolectric.buildService(RingService::class.java, ring(x.id, at)).create().startCommand(0, 1)
        idle()
        assertEquals("Chuông sáng", RingService.state.value!!.title)
        runBlocking { db.bells().update(y.copy(enabled = false)) }
        svc.get().onStartCommand(ring(y.id, at + 300_000), 0, 2)
        idle()
        assertEquals("Chuông sáng", RingService.state.value?.title)
        runBlocking { db.bells().delete(y) }
        svc.get().onStartCommand(ring(y.id, at + 300_000), 0, 3)
        idle()
        assertEquals("Chuông sáng", RingService.state.value?.title)
        assertNotNull(ringingForUpdate())
        svc.get().onStartCommand(Intent(ctx, RingService::class.java).setAction(RingService.ACTION_STOP), 0, 4)
        idle()
        assertNull(ringingForUpdate())
        svc.destroy()
        idle()
    }

    /** Mục 21: dịch vụ bị hủy khi chuông đang kêu: Lịch sử ghi "Bị ngắt", âm lượng trả lại, không còn dấu chuông đang kêu. */
    @Test fun serviceKilledWhileRingingIsLoggedAndVolumeRestored() {
        am.setStreamVolume(AudioManager.STREAM_ALARM, 2, 0)
        val before = runBlocking { db.history().observeRecent().first().map { it.id }.toSet() }
        val svc = Robolectric.buildService(RingService::class.java, ring(x.id, at)).create().startCommand(0, 1)
        idle()
        assertEquals("Chuông sáng", Prefs(ctx).ringingName)
        svc.destroy()
        idle()
        val h = waitHistory(before) { it.bellName == "Chuông sáng" }
        assertNotNull(h)
        assertEquals(RingService.INTERRUPTED, h!!.status)
        assertTrue(shown(h.detail), shown(h.detail).contains("Máy tự tắt app khi chuông đang kêu"))
        assertEquals(2, am.getStreamVolume(AudioManager.STREAM_ALARM))
        assertEquals("", Prefs(ctx).volRestore)
        assertEquals("", Prefs(ctx).ringingName)
    }

    /** Mục 21: app bị máy tắt hẳn giữa lúc kêu (không kịp dọn): lần chạy sau trả âm lượng gốc và ghi Lịch sử đúng một lần. */
    @Test fun killedProcessIsRecoveredOnNextStart() {
        val p = Prefs(ctx)
        am.setStreamVolume(AudioManager.STREAM_ALARM, 7, 0)
        p.volRestore = "${AudioManager.STREAM_ALARM}:3"
        p.ringingName = "Tụng kinh"
        p.ringingAt = at
        val before = runBlocking { db.history().observeRecent().first().map { it.id }.toSet() }
        RingService.recover(ctx)
        RingService.recover(ctx)
        assertEquals(3, am.getStreamVolume(AudioManager.STREAM_ALARM))
        val h = waitHistory(before) { it.bellName == "Tụng kinh" }
        assertNotNull(h)
        assertEquals(RingService.INTERRUPTED, h!!.status)
        assertEquals(at, h.scheduledAt)
        Thread.sleep(300)
        assertEquals(1, runBlocking { added(before) }.count { it.bellName == "Tụng kinh" })
    }

    /** Mục 21: Không làm phiền chỉ được trả lại khi máy còn ở chế độ app đặt; người dùng tự đổi thì giữ lựa chọn của họ. */
    @Test fun dndIsRestoredOnlyWhenTheUserDidNotChangeIt() {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        val p = Prefs(ctx)
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        p.dndRestore = NotificationManager.INTERRUPTION_FILTER_PRIORITY
        Dnd.restore(ctx)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.currentInterruptionFilter)
        // Người dùng tự tắt Không làm phiền trong lúc chuông kêu.
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        p.dndRestore = NotificationManager.INTERRUPTION_FILTER_PRIORITY
        Dnd.restore(ctx)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        assertEquals(-1, p.dndRestore)
    }

    /** Mục 10: sửa lịch khi chuông đã hẹn quá giờ mà chưa kêu: chuông đó vẫn có trong Lịch sử là lỡ. */
    @Test fun editingTheScheduleKeepsAJustMissedBellInHistory() = runBlocking<Unit> {
        val p = Prefs(ctx)
        val now = System.currentTimeMillis()
        p.lastCheckedAt = now - 10 * 60_000
        p.armedAt = now - 2 * 60_000
        p.armedName = "Chuông lỡ khi sửa"
        val before = db.history().observeRecent().first().map { it.id }.toSet()
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        val missed = added(before).filter { it.bellName == "Chuông lỡ khi sửa" }
        assertEquals(listOf("missed"), missed.map { it.status })
        assertEquals(now - 2 * 60_000, missed.single().scheduledAt)
        // Chuông đã kêu (mốc kiểm tra đã qua giờ của nó) thì không ghi lỡ.
        p.lastCheckedAt = now
        p.armedAt = now - 60_000
        p.armedName = "Chuông đã kêu"
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        assertTrue(added(before).none { it.bellName == "Chuông đã kêu" })
    }

    /** Mục 9: nhạc chạy qua 0:00 đè chuông sáng hôm sau thì có cảnh báo, cả lúc lưu và dấu ⚠. */
    @Test fun overlapAcrossMidnightIsFound() = runBlocking<Unit> {
        val long = db.ringtones().insert(Ringtone(name = "Bài 20 phút", uri = "raw:bell_1", durationMs = 20 * 60_000))
        val night = Bell(hour = 23, minute = 50, name = "Tụng khuya", ringtoneId = long, programId = pid).let { it.copy(id = db.bells().insert(it)) }
        val early = Bell(hour = 0, minute = 5, name = "Chuông nửa đêm", ringtoneId = long, programId = pid).let { it.copy(id = db.bells().insert(it)) }
        val dur = Scheduler.durations(ctx)
        // Chương trình một ngày chạy vòng: ngày trước và ngày sau chính là ngày này.
        val around = Overlap.around(db, db.programs().get(pid)!!, 0)
        assertEquals(4, around.prev.size)
        val lines = Overlap.forDraft(night, emptyList(), dur, day.toEpochDay(), around = around)
        assertTrue(lines.toString(), lines.any { it.contains("Chuông nửa đêm (hôm sau)") })
        val marks = Overlap.marks(listOf(night, early), dur, day.toEpochDay(), around = around)
        assertTrue(marks.toString(), marks.getValue(night.id).any { it.contains("Chuông nửa đêm (hôm sau)") })
        assertTrue(marks.toString(), marks.getValue(early.id).any { it.contains("Tụng khuya (hôm trước)") })
        // Không có ngày kia thì như cũ: hai chuông cách nhau gần một ngày không trùng.
        assertTrue(Overlap.forDraft(night, listOf(early), dur, day.toEpochDay()).isEmpty())
        // Khóa thiền: ngày cuối không có ngày sau.
        val course = db.programs().insert(Program(name = "Khóa thử qua đêm", isCourse = true, dayCount = 1))
        try {
            assertTrue(Overlap.around(db, db.programs().get(course)!!, 0).isEmpty)
        } finally {
            db.programs().get(course)?.let { db.programs().delete(it) }
        }
    }
}
