package vn.chuongthien.app

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Timeline

/**
 * Anh báo 16/12 (bản thu5): chuông kết hợp bấm Phát thử thì màn chuông không giống lúc kêu thật.
 * Phát thử phải như phát thật: dòng nhỏ là tên chuông, cả bộ tính như một file (gồm khoảng lặng), phần sau chờ đúng lịch.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreviewLikeRealTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }

    @After fun reset() = ShadowMediaPlayer.resetStaticState()

    @Test fun comboPreviewShowsTheWholeSetLikeARealRing() {
        // Máy thử không có bộ giải mã: coi mọi file nhạc là bài dài 60 giây.
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
        val tones = runBlocking { AppDb.get(app).ringtones().all() }
        val a = tones[0].id
        val b = tones.getOrElse(1) { tones[0] }.id
        // Phần 1 dài 60 giây, im lặng 10 phút, rồi Phần 2 dài 60 giây: cả bộ 11 phút 60 giây.
        val whole = Timeline.Whole(listOf(0L, 660_000L), listOf(60_000L, 60_000L))
        val at = System.currentTimeMillis()
        RingService.preview(app, listOf(a, b), "Tụng kinh tối", at, "Ngày 1", whole = whole)
        val svc = Robolectric.buildService(RingService::class.java, shadowOf(app).nextStartedService).create().startCommand(0, 1)
        idle()
        val st = RingService.state.value
        assertNotNull(st)
        assertTrue(st!!.preview)
        // Như chuông thật (mockup M8): dòng nhỏ là tên chuông, không phải tên bài đang phát.
        assertEquals("Tụng kinh tối", st.track)
        // Thanh và đồng hồ đếm ngược tính cả bộ, kể cả khoảng lặng giữa hai phần.
        assertEquals(720_000, RingService.progress()?.second)
        assertTrue(st.autoOffAt >= at + 720_000)
        // Anh báo 16/12: tua bị khựng. Tua trong bài đang phát chỉ dời chỗ phát, không mở lại file nhạc.
        val f = RingService::class.java.getDeclaredField("player").apply { isAccessible = true }
        val before = f.get(svc.get())
        assertNotNull(before)
        RingService.seekTo(30_000)
        idle()
        assertSame(before, f.get(svc.get()))
        assertTrue("${RingService.progress()}", RingService.progress()!!.first in 30_000..35_000)
        RingService.stop(app)
        svc.get().onStartCommand(shadowOf(app).nextStartedService, 0, 2)
        idle()
        svc.destroy()
        idle()
        assertNull(RingService.state.value)
    }

    @Test fun singleSoundPreviewStaysAsBefore() {
        RingService.preview(app, listOf(1L, 2L), "Chuông", 0, "")
        val i = shadowOf(app).nextStartedService
        assertNull(i.getLongArrayExtra(RingService.EXTRA_REL))
        RingService.preview(app, listOf(1L, 2L), "Chuông", 0, "", whole = Timeline.Whole(listOf(0L, 5_000L), listOf(5_000L, 5_000L)))
        val j = shadowOf(app).nextStartedService
        assertArrayEquals(longArrayOf(0L, 5_000L), j.getLongArrayExtra(RingService.EXTRA_REL))
        assertArrayEquals(longArrayOf(5_000L, 5_000L), j.getLongArrayExtra(RingService.EXTRA_DUR))
    }
}
