package vn.chuongthien.app

import android.app.Application
import android.media.AudioManager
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
import vn.chuongthien.app.data.Prefs

/** Phát thử ở loa điện thoại: luồng báo thức theo mức của app, hiện mức thật x/max, kêu xong trả mức cũ. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AudioInfoTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val am get() = app.getSystemService(AudioManager::class.java)
    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(50) }

    @After fun reset() = ShadowMediaPlayer.resetStaticState()

    @Test fun previewShowsRealStreamAndLevel() {
        // Máy thử không có bộ giải mã: coi mọi file nhạc là bài dài 60 giây.
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
        am.setStreamVolume(AudioManager.STREAM_ALARM, 1, 0)
        Prefs(app).volumePct = 100
        Prefs(app).volumeCapPct = 40
        val tone = runBlocking { AppDb.get(app).ringtones().all().first().id }
        RingService.preview(app, listOf(tone))
        val svc = Robolectric.buildService(RingService::class.java, shadowOf(app).nextStartedService).create().startCommand(0, 1)
        idle()
        val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val st = RingService.state.value
        assertNotNull(st)
        assertTrue(st!!.audio, st.audio.endsWith("$max/$max"))
        assertEquals(max, am.getStreamVolume(AudioManager.STREAM_ALARM))
        assertEquals("đặt đủ mức thì xóa cảnh báo cũ", 0, Prefs(app).volumeCapPct)
        RingService.stop(app)
        svc.get().onStartCommand(shadowOf(app).nextStartedService, 0, 2)
        idle()
        svc.destroy()
        idle()
        assertEquals(1, am.getStreamVolume(AudioManager.STREAM_ALARM))
    }
}
