package vn.chuongthien.app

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
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Seed
import java.time.LocalDate
import java.time.ZoneId

/**
 * Rà soát 17/12/2026, mục 7 (anh chốt cách 1: giữ chuông sau cắt chuông trước đang kêu).
 * (a) Hai chuông bắt đầu trùng đúng giây (một chuông "Kết thúc lúc" bắt đầu sớm hơn giờ ghi) thì cả hai đều được tính:
 *     chuông còn lại được hẹn ngay sau, quá lâu không kêu được thì ghi Lịch sử là lỡ, không chuông nào bị bỏ mà không ghi.
 * (b) Lịch sử của chuông bị cắt ghi rõ "Bị chuông HH:MM … cắt lúc HH:MM".
 */
@RunWith(RobolectricTestRunner::class)
// Application trơn: không chạy việc nền của App.onCreate (hẹn lại chuông) chen vào giữa test.
@Config(sdk = [34], application = android.app.Application::class)
class TrungGiayTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private val day = LocalDate.now().plusDays(1)
    private val at = day.atTime(6, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private var pid = 0L
    private lateinit var x: Bell
    private lateinit var y: Bell
    private lateinit var z: Bell

    @Before fun up() = runBlocking {
        Lang.set(ctx, Lang.VI)
        val p = Prefs(ctx)
        p.firedAt = 0; p.firedBell = 0; p.lastCheckedAt = 0; p.pauseUntil = 0
        pid = db.programs().insert(Program(name = "Thử trùng giây", isCourse = false, dayCount = 1))
        val bell = db.ringtones().all().first { it.uri == RingService.FALLBACK_URI }
        // Bài dài đúng 10 phút: chuông 06:10 "Kết thúc lúc" bắt đầu đúng 06:00:00, trùng giây với chuông 06:00.
        val ten = db.ringtones().insert(Ringtone(name = "Bài 10 phút", uri = "raw:bell_1", durationMs = 600_000))
        x = Bell(hour = 6, minute = 0, name = "Chuông sáng", ringtoneId = bell.id, programId = pid).let { it.copy(id = db.bells().insert(it)) }
        val end = Ext(Ext.ONE, listOf(Part(items = listOf(listOf(ten)), timing = Part.END))).toJson()
        y = Bell(hour = 6, minute = 10, name = "Tụng kinh", ringtoneId = ten, programId = pid, parts = end).let { it.copy(id = db.bells().insert(it)) }
        z = Bell(hour = 6, minute = 30, name = "Ngồi thiền", ringtoneId = bell.id, programId = pid).let { it.copy(id = db.bells().insert(it)) }
        Plan.setDefault(ctx, pid)
    }

    @After fun down() = runBlocking {
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        db.bells().deleteProgram(pid)
        db.programs().get(pid)?.let { db.programs().delete(it) }
        db.ringtones().all().filter { it.name == "Bài 10 phút" }.forEach { db.ringtones().delete(it) }
        val p = Prefs(ctx)
        p.firedAt = 0; p.firedBell = 0
        ShadowMediaPlayer.resetStaticState()
    }

    @Test fun bothBellsOfTheSameSecondAreScheduled() = runBlocking {
        // Hai chuông cùng bắt đầu 06:00:00.
        assertEquals(listOf(at, at), Scheduler.onDate(ctx, day, Scheduler.durations(ctx)).filter { it.bell!!.id in listOf(x.id, y.id) }.map { it.at })
        val first = Scheduler.computeNext(ctx, at - 1000)!!
        assertEquals(x.id, first.bell!!.id)
        // Chuông 06:00 kêu: chuông kế tiếp là chuông trùng giây còn lại, không phải 06:30.
        Scheduler.onFired(ctx, at, x.id)
        val second = Scheduler.computeNext(ctx, at)!!
        assertEquals(y.id, second.bell!!.id)
        assertEquals(at, second.at)
        // Mở app vài phút sau (hẹn lại) vẫn còn chờ chuông đó.
        assertEquals(y.id, Scheduler.computeNext(ctx, at + 3 * 60_000)!!.bell!!.id)
        // Chuông đó kêu xong thì tới 06:30.
        Scheduler.onFired(ctx, at, y.id)
        assertEquals(z.id, Scheduler.computeNext(ctx, at)!!.bell!!.id)
    }

    @Test fun sameSecondBellThatNeverRangIsLoggedAsMissed() = runBlocking {
        val before = db.history().observeRecent().first().map { it.id }.toSet()
        Scheduler.onFired(ctx, at, x.id)
        // Máy tắt ngay sau đó, chuông trùng giây không kêu được; quá 10 phút thì thôi chờ.
        assertEquals(z.id, Scheduler.computeNext(ctx, at + Scheduler.TIE_WINDOW)!!.bell!!.id)
        // Chuông 06:30 kêu: chuông trùng giây kia được ghi là lỡ, đúng một lần.
        val atZ = at + 30 * 60_000
        Scheduler.onFired(ctx, atZ, z.id)
        val added = db.history().observeRecent().first().filter { it.id !in before }
        val missed = added.filter { it.status == "missed" }
        assertEquals(listOf("Tụng kinh"), missed.map { it.bellName })
        assertEquals(at, missed.single().scheduledAt)
        assertFalse(added.any { it.bellName == "Chuông sáng" })
    }

    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }

    private fun ring(bellId: Long, start: Long) = Intent(ctx, RingService::class.java).setAction(RingService.ACTION_RING)
        .putExtra(Scheduler.EXTRA_BELL_ID, bellId).putExtra(Scheduler.EXTRA_AT, start).putExtra(Scheduler.EXTRA_DAY, day.toEpochDay())

    @Test fun cutBellHistorySaysWhichBellCutItAndWhen() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(600_000, 0) }
        val before = runBlocking { db.history().observeRecent().first().map { it.id }.toSet() }
        val svc = Robolectric.buildService(RingService::class.java, ring(x.id, at)).create().startCommand(0, 1)
        idle()
        assertEquals("Chuông sáng", RingService.state.value!!.title)
        svc.get().onStartCommand(ring(y.id, at), 0, 2)
        idle()
        assertEquals("Tụng kinh", RingService.state.value!!.title)
        val cut = (1..50).firstNotNullOfOrNull {
            runBlocking { db.history().observeRecent().first() }.firstOrNull { it.id !in before && it.bellName == "Chuông sáng" } ?: run { Thread.sleep(100); null }
        }
        assertNotNull(cut)
        assertEquals("replaced", cut!!.status)
        val detail = shown(cut.detail)
        // Giờ chuông là giờ ghi trên chuông (06:10), "ngắt lúc" là giờ thật lúc bị cắt.
        assertTrue(detail, Regex("Bị chuông 06:10 Tụng kinh ngắt lúc \\d\\d:\\d\\d \\(đã phát \\d+:\\d\\d\\)").containsMatchIn(detail))
        Lang.set(ctx, Lang.EN)
        assertTrue(shown(cut.detail), shown(cut.detail).contains("Cut off by the 06:10 Tụng kinh bell at "))
        Lang.set(ctx, Lang.VI)
        RingService.stop(ctx)
        svc.get().onStartCommand(Intent(ctx, RingService::class.java).setAction(RingService.ACTION_STOP), 0, 3)
        idle()
        svc.destroy()
        idle()
    }
}
