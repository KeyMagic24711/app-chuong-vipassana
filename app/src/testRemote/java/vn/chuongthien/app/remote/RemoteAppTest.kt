package vn.chuongthien.app.remote

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.data.Updater
import vn.chuongthien.app.ui.ChuongTheme

/**
 * Bản 1.4, Bước 4 (KE-HOACH-v1.4.md, nguyên tắc 2–4): Bell Remote là app riêng, không có quyền và thành phần chuông,
 * không hẹn báo thức, đọc kênh cập nhật riêng. Chạy trong testRemoteDebugUnitTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemoteAppTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    // Không gọi Worker thật: cổng 9 trên máy test luôn từ chối kết nối.
    @Before fun noRealWorker() { vn.chuongthien.app.tuxa.Link.api = "http://127.0.0.1:9/v1/remote/" }
    @After fun restore() { vn.chuongthien.app.tuxa.Link.api = vn.chuongthien.app.data.Cloud.API + "remote/" }

    @Test fun packageAndFlag() {
        assertTrue(BuildConfig.REMOTE)
        assertEquals("vn.vipassanabell.remote", ctx.packageName)
        assertEquals("Bell Remote", ctx.getString(vn.chuongthien.app.R.string.app_name))
    }

    @Test fun noBellPermissionsOrComponents() {
        val pm = ctx.packageManager
        val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS or PackageManager.GET_SERVICES or PackageManager.GET_ACTIVITIES)
        val perms = info.requestedPermissions?.toSet() ?: emptySet()
        for (p in listOf("SCHEDULE_EXACT_ALARM", "USE_EXACT_ALARM", "RECEIVE_BOOT_COMPLETED", "SYSTEM_ALERT_WINDOW", "USE_FULL_SCREEN_INTENT",
            "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "ACCESS_NOTIFICATION_POLICY", "FOREGROUND_SERVICE_MEDIA_PLAYBACK", "POST_NOTIFICATIONS")) {
            assertFalse("Bell Remote không được xin quyền $p", "android.permission.$p" in perms)
        }
        assertTrue("android.permission.INTERNET" in perms)
        val names = info.receivers.orEmpty().map { it.name } + info.services.orEmpty().map { it.name } + info.activities.orEmpty().map { it.name }
        for (c in listOf("vn.chuongthien.app.alarm.AlarmReceiver", "vn.chuongthien.app.alarm.BootReceiver", "vn.chuongthien.app.alarm.MaintReceiver",
            "vn.chuongthien.app.alarm.RingService", "vn.chuongthien.app.ui.RingActivity", "vn.chuongthien.app.ui.MainActivity")) {
            assertFalse("Bell Remote không được có $c", c in names)
        }
        val launcher = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(ctx.packageName), 0)
        assertEquals(listOf(RemoteActivity::class.java.name), launcher.map { it.activityInfo.name })
    }

    @Test fun startingAppSetsNoAlarm() {
        // App.onCreate đã chạy khi Robolectric dựng ứng dụng: không được hẹn báo thức nào.
        val am = ctx.getSystemService(AlarmManager::class.java)
        assertNull(shadowOf(am).nextScheduledAlarm)
        assertTrue(shadowOf(am).scheduledAlarms.isEmpty())
    }

    @Test fun ownUpdateChannel() {
        assertEquals("apk/remote/test/", Updater.channel("1.4-thu1"))
        assertEquals("apk/remote/", Updater.channel("1.4"))
        val ok = JSONObject().put("versionCode", 150).put("versionName", "1.4-thu1").put("file", "BellRemote-1.4-thu1.apk")
            .put("sha256", "a".repeat(64)).put("size", 10).toString()
        assertNotNull(Updater.parse(ok))
        assertNull("Bell Remote không nhận APK của app chuông", Updater.parse(JSONObject(ok).put("file", "VipassanaBell-1.4-thu1.apk").toString()))
    }

    @Test fun homeShowsTitle() {
        rule.setContent { ChuongTheme { RemoteHome() } }
        rule.onNodeWithText("Bell Remote").assertExists()
    }
}
