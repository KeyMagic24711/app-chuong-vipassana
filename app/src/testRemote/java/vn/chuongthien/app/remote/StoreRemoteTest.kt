package vn.chuongthien.app.remote

import android.app.AlarmManager
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.dps

/**
 * Bản 1.4, Bước 5 (KE-HOACH-v1.4.md mục 4.5, 4.6): Bell Remote giữ một bản dữ liệu riêng cho từng máy chuông; sửa ở máy A
 * không thấy ở máy B; sửa không hẹn báo thức nào trên điện thoại, chỉ đánh dấu có thay đổi chưa gửi của đúng máy đó.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoreRemoteTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val a = "aaaaaaaaaaaaaaaa"
    private val b = "bbbbbbbbbbbbbbbb"

    @After fun reset() = Store.select(ctx, null)

    @Test fun startsWithNoDevice() {
        Store.select(ctx, null)
        assertEquals(Store.NONE, Store.name)
        assertEquals("", Store.deviceId)
    }

    @Test fun eachDeviceHasItsOwnData() = runBlocking {
        Store.select(ctx, a)
        assertEquals(a, Store.deviceId)
        assertEquals("dev-$a.db", AppDb.get(ctx).openHelper.databaseName)
        AppDb.get(ctx).ringtones().insert(Ringtone(name = "Chỉ máy A", uri = "file:a.mp3", durationMs = 1))
        Prefs(ctx).volumePct = 33

        Store.select(ctx, b)
        assertEquals("dev-$b.db", AppDb.get(ctx).openHelper.databaseName)
        assertTrue(AppDb.get(ctx).ringtones().all().none { it.name == "Chỉ máy A" })
        assertEquals(80, Prefs(ctx).volumePct)

        Store.select(ctx, a)
        assertTrue(AppDb.get(ctx).ringtones().all().any { it.name == "Chỉ máy A" })
        assertEquals(33, Prefs(ctx).volumePct)
    }

    @Test fun editingSetsNoAlarmAndMarksOnlyThatDevice() = runBlocking {
        Store.select(ctx, b)
        Prefs(ctx).remoteDirtyAt = 0
        Store.select(ctx, a)
        Prefs(ctx).remoteDirtyAt = 0
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        Scheduler.reschedule(ctx, Scheduler.Mode.SYSTEM)
        val am = ctx.getSystemService(AlarmManager::class.java)
        assertTrue(shadowOf(am).scheduledAlarms.isEmpty())
        assertTrue(Prefs(ctx).remoteDirtyAt > 0)
        // Không ghi chuông lỡ vào Lịch sử bản dữ liệu của máy
        assertNull(AppDb.get(ctx).history().maxId())
        Store.select(ctx, b)
        assertEquals(0L, Prefs(ctx).remoteDirtyAt)
    }

    @Test fun noDeviceSelectedMarksNothing() = runBlocking {
        Store.select(ctx, null)
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        assertEquals(0L, Prefs(ctx).remoteDirtyAt)
    }

    @Test fun forgetDeletesThatDeviceOnly() = runBlocking {
        Store.select(ctx, b)
        AppDb.get(ctx).ringtones().all()
        Store.select(ctx, a)
        AppDb.get(ctx).ringtones().all()
        Store.forget(ctx, a)
        assertEquals(Store.NONE, Store.name)
        val dir = ctx.applicationContext.dps()
        assertFalse(dir.getDatabasePath("dev-$a.db").exists())
        assertTrue(dir.getDatabasePath("dev-$b.db").exists())
    }

    @Test fun rejectsBadId() {
        assertThrows(IllegalArgumentException::class.java) { Store.select(ctx, "../chuong") }
        assertThrows(IllegalArgumentException::class.java) { Store.select(ctx, "chuong") }
        assertThrows(IllegalArgumentException::class.java) { Store.forget(ctx, "ABCDEFABCDEFABCD") }
    }
}
