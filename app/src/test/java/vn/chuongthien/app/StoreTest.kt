package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Effects
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Store

/**
 * Bản 1.4, Bước 5 (KE-HOACH-v1.4.md nguyên tắc 1): app chuông giữ nguyên nơi để dữ liệu (`chuong.db`, cài đặt `chuong`),
 * không đổi được sang máy khác, và lớp tác động không làm gì trên app chuông.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class StoreTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun bellAppKeepsItsOwnFiles() {
        assertFalse(BuildConfig.REMOTE)
        assertEquals("chuong", Store.name)
        assertEquals("chuong.db", Store.dbName())
        assertEquals("chuong", Store.prefsName())
        assertEquals("", Store.deviceId)
        assertEquals("chuong.db", AppDb.get(ctx).openHelper.databaseName)
    }

    @Test fun bellAppCannotSwitchOrForgetData() {
        assertThrows(IllegalStateException::class.java) { Store.select(ctx, "0123456789abcdef") }
        assertThrows(IllegalStateException::class.java) { Store.forget(ctx, "0123456789abcdef") }
        assertEquals("chuong", Store.name)
    }

    @Test fun effectsDoNothingOnBellApp() {
        val before = Effects.changed.value
        Effects.edited(ctx)
        assertEquals(before, Effects.changed.value)
        assertEquals(0L, Prefs(ctx).remoteDirtyAt)
    }
}
