package vn.chuongthien.app

import android.app.Application
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.shadows.ShadowMediaPlayer
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Prefs

/** Đổi loa giữa lúc kêu: rút/cắm lại tai nghe, loa Bluetooth được đánh thức bằng 1 giây im lặng nối liền sang chuông. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RouteTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val am get() = app.getSystemService(AudioManager::class.java)
    private fun idle() = repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
    private lateinit var svc: ServiceController<RingService>

    @Before fun setUp() {
        // Máy thử không có bộ giải mã: coi mọi file (cả chuông lẫn khoảng lặng) là bài dài 60 giây.
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
        Prefs(app).externalOnly = true
    }

    @After fun tearDown() {
        if (::svc.isInitialized) { RingService.stop(app); svc.get().onStartCommand(shadowOf(app).nextStartedService, 0, 9); idle(); svc.destroy() }
        ShadowMediaPlayer.resetStaticState()
    }

    private fun device(type: Int) = AudioDeviceInfoBuilder.newBuilder().setType(type).build()

    private fun field(name: String): MediaPlayer? =
        RingService::class.java.getDeclaredField(name).apply { isAccessible = true }.get(svc.get()) as MediaPlayer?

    private fun startPreview() {
        val tone = runBlocking { AppDb.get(app).ringtones().all().first().id }
        RingService.preview(app, listOf(tone))
        svc = Robolectric.buildService(RingService::class.java, shadowOf(app).nextStartedService).create().startCommand(0, 1)
        idle()
    }

    @Test fun wiredHasNoWarmUp() {
        shadowOf(am).addOutputDevice(device(AudioDeviceInfo.TYPE_WIRED_HEADPHONES), false)
        startPreview()
        assertNull(field("silence"))
        assertTrue(field("player")!!.isPlaying)
    }

    @Test fun bluetoothStartsWithSilenceThenBell() {
        shadowOf(am).addOutputDevice(device(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP), false)
        startPreview()
        val silence = field("silence")
        assertNotNull("phải phát khoảng lặng trước", silence)
        assertTrue(silence!!.isPlaying)
        assertFalse("chuông chờ khoảng lặng xong mới kêu", field("player")!!.isPlaying)
    }

    @Test fun unplugThenReplugReturnsToHeadset() {
        val wired = device(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
        shadowOf(am).addOutputDevice(wired, false)
        startPreview()
        assertTrue(RingService.state.value!!.output.startsWith("Dây cắm"))
        repeat(2) {
            shadowOf(am).removeOutputDevice(wired, true); idle()
            assertTrue(RingService.state.value!!.output.contains("loa điện thoại"))
            shadowOf(am).addOutputDevice(wired, true); idle()
            assertEquals("Dây cắm", RingService.state.value!!.output)
            assertTrue(field("player")!!.isPlaying)
        }
    }

    @Test fun bluetoothDropsDuringWarmUpThenReconnects() {
        val bt = device(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        shadowOf(am).addOutputDevice(bt, false)
        startPreview()
        assertNotNull(field("silence"))
        shadowOf(am).removeOutputDevice(bt, true); idle()
        assertNull("mất loa giữa lúc đánh thức: bỏ khoảng lặng", field("silence"))
        assertTrue(field("player")!!.isPlaying)
        shadowOf(am).addOutputDevice(bt, true); idle()
        assertNotNull("nối lại Bluetooth: đánh thức lại", field("silence"))
        assertTrue(RingService.state.value!!.output.startsWith("Bluetooth"))
    }

    @Test fun wakeOffStartsBellDirectly() {
        Prefs(app).btWakeMs = 0
        shadowOf(am).addOutputDevice(device(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP), false)
        startPreview()
        assertNull(field("silence"))
        assertTrue(field("player")!!.isPlaying)
    }

    @Test fun wakeLengthFollowsSetting() {
        Prefs(app).btWakeMs = 500
        shadowOf(am).addOutputDevice(device(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP), false)
        startPreview()
        val s = field("silence")!!
        // Tua sẵn trước khi phát để chỉ còn đúng 0,5 giây im lặng.
        assertTrue(s.currentPosition >= s.duration - 600)
    }
}
