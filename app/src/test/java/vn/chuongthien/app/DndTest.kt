package vn.chuongthien.app

import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Dnd
import vn.chuongthien.app.data.Prefs

/** Chuông kêu xuyên Không làm phiền như báo thức, rồi trả lại chế độ cũ. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DndTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val nm get() = app.getSystemService(NotificationManager::class.java)

    private fun silence(access: Boolean) {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
        shadowOf(nm).setNotificationPolicyAccessGranted(access)
    }

    @Test fun withAccessOpensForBellThenRestores() {
        silence(access = true)
        assertNull(Dnd.open(app, external = false))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALARMS, nm.currentInterruptionFilter)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, Prefs(app).dndRestore)
        // Phát bài thứ hai trong cùng phiên: không ghi đè chế độ gốc.
        assertNull(Dnd.open(app, external = false))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, Prefs(app).dndRestore)
        Dnd.restore(app)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, nm.currentInterruptionFilter)
        assertEquals(-1, Prefs(app).dndRestore)
    }

    @Test fun killedMidBellRestoresOnNextStart() {
        silence(access = true)
        Dnd.open(app, external = true)
        // Dịch vụ bị tắt: chế độ gốc vẫn nằm trong Prefs, lần chạy sau (hoặc khởi động máy) trả lại.
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, Prefs(app).dndRestore)
        Dnd.restore(app)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, nm.currentInterruptionFilter)
    }

    @Test fun withoutAccessRingsAnywayAndLogs() {
        silence(access = false)
        val note = Dnd.open(app, external = false)
        assertNotNull(note)
        assertTrue(note!!.contains("Không làm phiền") || note.contains("Do Not Disturb"))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, nm.currentInterruptionFilter)
        assertEquals(-1, Prefs(app).dndRestore)
    }

    @Test fun noDndNoChange() {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        assertNull(Dnd.open(app, external = false))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        assertEquals(-1, Prefs(app).dndRestore)
    }

    @Test fun checkListHasDndItem() {
        shadowOf(nm).setNotificationPolicyAccessGranted(false)
        assertFalse(Checks.items(app).first { it.kind == Checks.Kind.DND }.ok)
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        assertTrue(Checks.items(app).first { it.kind == Checks.Kind.DND }.ok)
    }
}
