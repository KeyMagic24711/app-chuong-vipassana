package vn.chuongthien.app

import android.app.Application
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.Prefs

/** Kênh phát cho tai nghe/loa Bluetooth: mặc định kênh nhạc, chọn được kênh báo thức; loa điện thoại luôn báo thức. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChannelTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    @Test fun defaultIsMedia() = assertFalse(Prefs(app).externalAlarm)

    @Test fun wakeDefaultOneSecondAndBackedUp() {
        val p = Prefs(app)
        assertEquals(1000, p.btWakeMs)
        p.btWakeMs = 2000
        val saved = p.exportMap()
        p.btWakeMs = 0
        p.importMap(saved)
        assertEquals(2000, p.btWakeMs)
    }

    @Test fun streamSelection() {
        assertEquals(AudioManager.STREAM_ALARM, RingService.streamFor(external = false, externalAlarm = false))
        assertEquals(AudioManager.STREAM_ALARM, RingService.streamFor(external = false, externalAlarm = true))
        assertEquals(AudioManager.STREAM_MUSIC, RingService.streamFor(external = true, externalAlarm = false))
        assertEquals(AudioManager.STREAM_ALARM, RingService.streamFor(external = true, externalAlarm = true))
    }

    @Test fun roundTripsThroughBackup() {
        val p = Prefs(app)
        p.externalAlarm = true
        val saved = p.exportMap()
        p.externalAlarm = false
        p.importMap(saved)
        assertTrue(p.externalAlarm)
    }
}
