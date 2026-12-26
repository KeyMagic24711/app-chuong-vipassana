package vn.chuongthien.app

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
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
import org.robolectric.shadows.ShadowToast
import vn.chuongthien.app.alarm.AlarmReceiver
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.*
import vn.chuongthien.app.tuxa.BellLink
import vn.chuongthien.app.ui.bellResult
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Bản 1.6d, bộ máy chuông: D1 bài phát thêm thiếu file, D2 trễ quá 10 phút, D5 mở lại app, E1, E2, E5. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Ban16dTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private val p get() = Prefs(ctx)
    private val today = LocalDate.now()
    private var pid = 0L
    private var start = 0L
    private var one = 0L
    private val made = mutableListOf<Long>()

    @Before fun up() = runBlocking {
        Lang.set(ctx, Lang.VI)
        p.firedAt = 0; p.firedBell = 0; p.lastCheckedAt = 0; p.pauseUntil = 0; p.ringingName = ""; p.ringingAt = 0; p.armedAt = 0
        start = db.history().maxId() ?: 0L
        pid = db.programs().insert(Program(name = "Thử 1.6d", isCourse = false, dayCount = 1))
        one = db.ringtones().all().first { it.uri == RingService.FALLBACK_URI }.id
        Plan.setDefault(ctx, pid)
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(600_000, 0) }
        BellLink.Conf(ctx).apply { enabled = true; id = "may-thu" }
        ctx.dps().getSharedPreferences("tuxa-viec", 0).edit().clear().commit()
        ShadowToast.reset()
        Unit
    }

    @After fun down() = runBlocking {
        BellLink.Conf(ctx).apply { enabled = false; id = "" }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        db.bells().deleteProgram(pid)
        db.programs().get(pid)?.let { db.programs().delete(it) }
        db.ringtones().all().filter { it.id in made }.forEach { db.ringtones().delete(it) }
        p.firedAt = 0; p.firedBell = 0; p.ringingName = ""; p.ringingAt = 0; p.armedAt = 0; p.lastCheckedAt = 0; p.pauseUntil = 0
        ShadowMediaPlayer.resetStaticState()
        repeat(2) { idle(); db.openHelper.writableDatabase.execSQL("DELETE FROM history WHERE id > ?", arrayOf<Any>(start)) }
    }

    private fun idle() = repeat(8) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }
    private fun log() = runBlocking { db.history().observeRecent().first().filter { it.id > start } }
    private fun waitLog(cond: (HistoryEntry) -> Boolean): HistoryEntry =
        (1..60).firstNotNullOfOrNull { log().firstOrNull(cond) ?: run { idle0(); null } } ?: throw AssertionError("Lịch sử: ${log()}")
    private fun idle0() { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(100) }
    private fun sent() = ctx.dps().getSharedPreferences("tuxa-viec", 0).getString("items", "[]")!!

    private fun ms(t: LocalTime) = today.atTime(t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Chuông cách đây [min] phút (làm tròn phút); test chạy sát nửa đêm thì bỏ qua. */
    private fun ago(min: Long, name: String, ext: Ext? = null): Pair<Bell, Long> {
        val now = LocalTime.now()
        org.junit.Assume.assumeTrue("sát nửa đêm", now.toSecondOfDay() > min * 60 + 3600 && now.toSecondOfDay() < 86_400 - 7200)
        val t = now.minusMinutes(min).withSecond(0).withNano(0)
        val b = Bell(hour = t.hour, minute = t.minute, name = name, ringtoneId = one, programId = pid, parts = ext?.toJson().orEmpty())
        return runBlocking { b.copy(id = db.bells().insert(b)) } to ms(t)
    }

    private fun alarm(b: Long, at: Long) = Intent(ctx, AlarmReceiver::class.java).setAction(Scheduler.ACTION_RING)
        .putExtra(Scheduler.EXTRA_BELL_ID, b).putExtra(Scheduler.EXTRA_AT, at).putExtra(Scheduler.EXTRA_DAY, today.toEpochDay())
    private fun ring(b: Long, at: Long) = Intent(ctx, RingService::class.java).setAction(RingService.ACTION_RING)
        .putExtra(Scheduler.EXTRA_BELL_ID, b).putExtra(Scheduler.EXTRA_AT, at).putExtra(Scheduler.EXTRA_DAY, today.toEpochDay())
    private fun stop() = Intent(ctx, RingService::class.java).setAction(RingService.ACTION_STOP)

    // ───────── D1 ─────────

    private fun missingTone(name: String) = runBlocking { db.ringtones().insert(Ringtone(name = name, uri = "file:${ctx.filesDir}/khong-co-$name.mp3", durationMs = 60_000)) }.also { made += it }

    private fun failMissing() = ShadowMediaPlayer.setMediaInfoProvider { s ->
        if (s.toString().contains("khong-co")) throw IllegalStateException("thiếu file") else ShadowMediaPlayer.MediaInfo(3_000, 0)
    }

    @Test fun missingExtraSongIsSilentAndNamedInHistory() {
        val lack = missingTone("Doha Ngày 3")
        val (b, at) = ago(0, "Chuông sáng", Ext(Ext.COMBO, listOf(Part(listOf(listOf(one))), Part(listOf(listOf(lack)), timing = Part.AFTER))))
        failMissing()
        val svc = Robolectric.buildService(RingService::class.java, ring(b.id, at)).create().startCommand(0, 1)
        idle()
        assertEquals("Chuông sáng", RingService.state.value!!.title)
        // Tua qua hết nhạc chuông chính, tới bài phát thêm.
        RingService.seekTo(RingService.progress()!!.second - 30_000)
        val h = waitLog { it.bellId == b.id }
        assertTrue(shown(h.detail), shown(h.detail).contains("Chưa có bài phát thêm trên máy, không phát: Doha Ngày 3"))
        assertFalse(shown(h.detail), shown(h.detail).contains("thay bằng"))
        svc.destroy(); idle()
    }

    @Test fun missingMainSoundStillStrikesOnce() {
        val lack = missingTone("Nhạc sáng")
        val (b, at) = ago(0, "Chuông thiếu nhạc")
        runBlocking { db.bells().update(b.copy(ringtoneId = lack)) }
        failMissing()
        val svc = Robolectric.buildService(RingService::class.java, ring(b.id, at)).create().startCommand(0, 1)
        idle()
        assertNotNull("vẫn phải đánh một tiếng chuông", RingService.state.value)
        svc.get().onStartCommand(stop(), 0, 2); idle(); svc.destroy(); idle()
    }

    // ───────── D2 ─────────

    @Test fun alarmDeliveredTooLateIsMissedNotRung() = runBlocking<Unit> {
        val (b, at) = ago(17, "Chuông trễ")
        p.lastCheckedAt = at - 60_000
        while (shadowOf(ctx).nextStartedService != null) { /* bỏ lệnh cũ */ }
        AlarmReceiver().onReceive(ctx, alarm(b.id, at))
        val h = waitLog { it.bellId == b.id }
        assertEquals("missed", h.status); assertEquals(at, h.scheduledAt)
        assertTrue(shown(h.detail), shown(h.detail).contains("trễ 17 phút"))
        idle()
        assertNull("không bật dịch vụ kêu", generateSequence { shadowOf(ctx).nextStartedService }.firstOrNull { it.action == RingService.ACTION_RING })
        assertTrue(sent(), sent().contains("Chuông trễ") && sent().contains("missed"))
        AlarmReceiver().onReceive(ctx, alarm(b.id, at)); idle()
        Scheduler.reschedule(ctx, Scheduler.Mode.OPEN)
        assertEquals("không ghi trùng", 1, log().count { it.bellId == b.id })
        assertNotNull("vẫn hẹn chuông kế tiếp", shadowOf(ctx.getSystemService(AlarmManager::class.java)).nextScheduledAlarm)
    }

    @Test fun tenMinutesLateStillRings() {
        val at = 1_000_000_000_000L
        assertFalse(Scheduler.tooLate(5, at, at + 10 * 60_000L)); assertTrue(Scheduler.tooLate(5, at, at + 10 * 60_000L + 1))
        assertFalse("chuông thử không tính", Scheduler.tooLate(Scheduler.TEST_BELL_ID, at, at + 3600_000L))
    }

    // ───────── D5 ─────────

    @Test fun openingTheAppRecordsMissedBellOnce() = runBlocking<Unit> {
        val (b, at) = ago(5, "Chuông lỡ")
        p.lastCheckedAt = at - 60_000; p.armedAt = at; p.armedName = b.name; p.armedBell = b.id
        Scheduler.reschedule(ctx, Scheduler.Mode.OPEN)
        assertEquals(listOf("missed"), log().filter { it.bellId == b.id }.map { it.status })
        assertEquals(1, db.history().missed(Missed.since()).count { it.bellId == b.id })
        Scheduler.reschedule(ctx, Scheduler.Mode.OPEN); Scheduler.reschedule(ctx, Scheduler.Mode.SYSTEM); Scheduler.onFired(ctx, System.currentTimeMillis(), 0)
        assertEquals(1, log().count { it.bellId == b.id })
        assertNull("mở app không tự kêu", RingService.state.value)
    }

    @Test fun openingTheAppWhileTheAlarmIsOnItsWayWaits() = runBlocking<Unit> {
        val now = System.currentTimeMillis()
        val (b, at) = ago(0, "Chuông vừa tới giờ")
        p.lastCheckedAt = at - 60_000; p.armedAt = maxOf(at, now - 20_000); p.armedName = b.name; p.armedBell = b.id
        Scheduler.reschedule(ctx, Scheduler.Mode.OPEN)
        assertTrue(log().none { it.bellId == b.id })
    }

    @Test fun openingTheAppWhilePausedIsNotAMiss() = runBlocking<Unit> {
        val (b, at) = ago(5, "Chuông đang tắt")
        p.lastCheckedAt = at - 60_000; p.pauseFrom = at - 120_000; p.pauseUntil = System.currentTimeMillis() + 3600_000
        Scheduler.reschedule(ctx, Scheduler.Mode.OPEN)
        assertEquals(listOf("off"), log().filter { it.bellId == b.id }.map { it.status })
        assertFalse(sent(), sent().contains("Chuông đang tắt"))
    }

    // ───────── E1, E2, E5 ─────────

    @Test fun quickTestAndRingNowNeverCutARealBell() {
        val (b, at) = ago(0, "Chuông thật")
        val svc = Robolectric.buildService(RingService::class.java, ring(b.id, at)).create().startCommand(0, 1)
        idle()
        while (shadowOf(ctx).nextStartedService != null) { /* bỏ lệnh cũ */ }
        for (go in listOf<() -> Unit>({ RingService.quickTest(ctx, pid, 0) }, { RingService.ringNow(ctx, listOf(one), "Đánh ngay") }, { RingService.preview(ctx, listOf(one)) })) {
            ShadowToast.reset(); go(); idle()
            assertNull(shadowOf(ctx).nextStartedService)
            assertEquals("Đang có chuông kêu", ShadowToast.getTextOfLatestToast())
        }
        // Lệnh đã nằm trong hàng chờ khi chuông bắt đầu kêu cũng không cắt.
        svc.get().onStartCommand(Intent(ctx, RingService::class.java).setAction(RingService.ACTION_QUICK).putExtra(RingService.EXTRA_PROGRAM, pid).putExtra(Scheduler.EXTRA_DAY, 0L), 0, 2)
        idle()
        assertEquals("Chuông thật", RingService.state.value?.title)
        assertTrue(log().none { it.bellId == b.id })
        svc.get().onStartCommand(stop(), 0, 3); idle(); svc.destroy(); idle()
    }

    @Test fun bellCutByThePhoneIsNotShownAsRung() {
        val (b, at) = ago(1, "Chuông bị ngắt")
        val svc = Robolectric.buildService(RingService::class.java, ring(b.id, at)).create().startCommand(0, 1)
        idle()
        assertEquals(b.id, p.ringingBell)
        // App bị tắt hẳn: dịch vụ không kịp dọn, lần chạy sau đọc lại dấu.
        val name = p.ringingName
        svc.get().onStartCommand(stop(), 0, 2); idle(); svc.destroy(); idle()
        runBlocking { db.openHelper.writableDatabase.execSQL("DELETE FROM history WHERE id > ?", arrayOf<Any>(start)) }
        p.ringingName = name; p.ringingAt = at; p.ringingBell = b.id
        RingService.recover(ctx)
        val h = waitLog { it.bellId == b.id }
        assertEquals(RingService.INTERRUPTED, h.status)
        val r = bellResult(b, log(), false)!!
        assertEquals("Bị ngắt giữa chừng", r.text); assertFalse(r.rang); assertTrue(r.bad)
        (1..30).firstOrNull { sent().contains("\"cut\":true").also { ok -> if (!ok) Thread.sleep(100) } }
        assertTrue(sent(), sent().contains("\"cut\":true") && sent().contains("Chuông bị ngắt"))
        assertEquals(0L, p.ringingBell)
    }
}
