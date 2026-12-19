package vn.chuongthien.app

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Updater
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.SettingsScreen
import vn.chuongthien.app.ui.UpdateScreen
import java.security.MessageDigest

/** Bản 1.3, việc 15 (Q7, Q8, mockup M5): kiểm bản mới, tải APK, kiểm mã băm. Máy chủ giả thay R2 công khai. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1600dp-mdpi")
class UpdaterTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    private lateinit var server: FakeServer
    private val files = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()
    private val apk = ByteArray(120_000) { (it % 211).toByte() }
    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    private fun latest(code: Int, name: String, sum: String = sha(apk)) = JSONObject()
        .put("versionCode", code).put("versionName", name).put("file", "VipassanaBell-$name.apk")
        .put("sha256", sum).put("size", apk.size).put("notes", "Bản thử $name").toString()

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).updateJson = ""
        Prefs(ctx).updateCheckedAt = 0
        server = FakeServer { req -> files[req.path.removePrefix("/pub/")]?.let { FakeServer.Resp(200, it) } ?: FakeServer.Resp(404) }
        Library.bases = listOf(server.base + "/pub/")
        Updater.currentCode = 133
        Updater.currentName = "1.3-thu2"
        Updater.reset()
        Updater.cleanup(ctx, null)
    }

    @After fun down() {
        runCatching { server.stop() }
        Library.bases = listOf(Library.PRIMARY, Library.FALLBACK)
        Updater.currentCode = BuildConfig.VERSION_CODE
        Updater.currentName = BuildConfig.VERSION_NAME
        Prefs(ctx).updateJson = ""
        Updater.load(ctx)
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    /** Q8: bản thử đọc kênh apk/test/, bản chính thức đọc apk/. latest.json sai dạng thì bỏ. */
    @Test fun channelsAndParsing() {
        assertEquals("apk/test/", Updater.channel("1.3-thu2"))
        assertEquals("apk/", Updater.channel("1.3"))
        assertNotNull(Updater.parse(latest(134, "1.3-thu3")))
        assertNull(Updater.parse(latest(134, "1.3-thu3", sum = "abc")))
        assertNull(Updater.parse("{}"))
        assertNull(Updater.parse("không phải json"))
    }

    /** Bản 1.4: app chuông không bao giờ đọc kênh Bell Remote, không nhận file BellRemote-*.apk. */
    @Test fun bellAppIgnoresRemoteChannel() {
        assertFalse(BuildConfig.REMOTE)
        assertEquals("apk/remote/test/", Updater.channel("1.4-thu1", remote = true))
        assertEquals("apk/remote/", Updater.channel("1.4", remote = true))
        assertEquals("apk/test/", Updater.channel("1.4-thu1"))
        val remoteFile = JSONObject(latest(150, "1.4-thu1")).put("file", "BellRemote-1.4-thu1.apk").toString()
        assertNull(Updater.parse(remoteFile))
        assertEquals("vn.chuongthien.app", ctx.packageName)
    }

    /** Có bản mới hơn thì báo và nhớ; cùng bản hoặc chưa có latest.json thì không báo; mất mạng thì báo lỗi. */
    @Test fun checkFindsNewerVersionOnly() = runBlocking {
        assertNull(Updater.check(ctx))
        files["apk/test/latest.json"] = latest(134, "1.3-thu3").toByteArray()
        files["apk/latest.json"] = latest(500, "2.0").toByteArray()
        val i = Updater.check(ctx)
        assertEquals("1.3-thu3", i?.versionName)
        assertEquals(i, Updater.available.value)
        assertEquals(i, Updater.saved(ctx))
        assertTrue(Prefs(ctx).updateCheckedAt > 0)
        files["apk/test/latest.json"] = latest(133, "1.3-thu2").toByteArray()
        assertNull(Updater.check(ctx))
        assertNull(Updater.saved(ctx))
        server.stop()
        assertTrue(runCatching { Updater.check(ctx) }.exceptionOrNull() is Updater.Failure)
    }

    /** Tải APK: đúng mã băm thì xong; sai thì bỏ file và báo. */
    @Test fun downloadChecksChecksum() = runBlocking {
        val good = Updater.parse(latest(134, "1.3-thu3"))!!
        files["apk/test/VipassanaBell-1.3-thu3.apk"] = apk
        val f = Updater.download(ctx, good)
        assertArrayEquals(apk, f.readBytes())
        f.delete()
        files["apk/test/VipassanaBell-1.3-thu3.apk"] = ByteArray(apk.size) { 3 }
        val e = runCatching { Updater.download(ctx, good) }.exceptionOrNull()
        assertTrue(e is Updater.Failure)
        assertFalse(Updater.apkFile(ctx, good).exists())
    }

    /** Mockup M5a–b: Cài đặt có dòng Cập nhật ứng dụng; có bản mới thì ghi "Có bản mới"; màn cập nhật có nút Tải và cài. */
    @Test fun settingsAndUpdateScreen() {
        files["apk/test/latest.json"] = latest(134, "1.3-thu3").toByteArray()
        runBlocking { Updater.check(ctx) }
        val screen = androidx.compose.runtime.mutableIntStateOf(0)
        rule.setContent { ChuongTheme(1) { if (screen.intValue == 0) SettingsScreen({}, 0, {}, {}) else UpdateScreen(onBack = {}) } }
        rule.onNodeWithText("Cập nhật ứng dụng").performScrollTo().assertExists()
        rule.onNodeWithText("Có bản mới 1.3-thu3 · Cập nhật").assertExists()
        rule.runOnIdle { screen.intValue = 1 }
        rule.onNodeWithText("1.3-thu2").assertExists()
        rule.onNodeWithText("Bản mới: 1.3-thu3", substring = true).assertExists()
        rule.onNodeWithText("Tải và cài").assertExists()
        rule.onNodeWithText("Kiểm tra lại").assertExists()
    }

    /**
     * Rà soát 17/12/2026: mục 8, hộp xin quyền cài không xưng "anh"; mức 3, tải xong thì màn cài (hay hộp xin quyền) chỉ tự bật
     * một lần, mở lại màn Cập nhật ứng dụng thì chỉ còn nút Cài bản ….
     */
    @Test fun installerOpensOnlyOnceAndDoesNotSayAnh() {
        files["apk/test/latest.json"] = latest(134, "1.3-thu3").toByteArray()
        runBlocking { Updater.check(ctx) }
        val f = java.io.File(ctx.filesDir, "thu.apk").apply { writeBytes(apk) }
        Updater.setState(Updater.State.Ready(f))
        val show = androidx.compose.runtime.mutableStateOf(true)
        rule.setContent { ChuongTheme(1) { if (show.value) UpdateScreen(onBack = {}) } }
        // Máy thử chưa cho app cài bản cập nhật: hộp xin quyền tự hiện lần đầu.
        rule.onNodeWithText("Cho phép cài bản cập nhật").assertExists()
        rule.onNodeWithText("Android cần được cho phép để Vipassana Bell cài bản cập nhật.", substring = true).assertExists()
        rule.onAllNodesWithText("cần anh", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Để sau").performClick()
        // Rời màn rồi mở lại: không tự bật nữa, chỉ còn nút Cài bản 1.3-thu3.
        rule.runOnIdle { show.value = false }
        rule.waitForIdle()
        rule.runOnIdle { show.value = true }
        rule.waitForIdle()
        rule.onAllNodesWithText("Cho phép cài bản cập nhật").assertCountEquals(0)
        rule.onNodeWithText("Cài bản 1.3-thu3").assertExists()
        // Bấm nút thì vẫn mở (hộp xin quyền vì chưa được cho phép).
        rule.onNodeWithText("Cài bản 1.3-thu3").performClick()
        rule.onNodeWithText("Cho phép cài bản cập nhật").assertExists()
        Updater.setState(null)
        f.delete()
    }

    /**
     * Rà soát thu5, C3: đã được phép cài mà chuông kế tiếp còn dưới 10 phút thì hỏi "Sắp có chuông" trước, chưa mở màn cài;
     * bấm Vẫn cài mới mở. Chưa được phép cài thì hộp xin quyền hiện ngay (test trên), vì lúc đó chưa cài gì.
     */
    @Test fun warnsWhenABellIsComingUp() {
        val db = vn.chuongthien.app.data.AppDb.get(ctx)
        val soon = java.time.LocalTime.now().plusMinutes(5)
        val pid = runBlocking {
            Prefs(ctx).pauseUntil = 0
            val id = db.programs().insert(vn.chuongthien.app.data.Program(name = "Thử sắp có chuông", isCourse = false, dayCount = 1))
            val tone = db.ringtones().all().first { it.uri == vn.chuongthien.app.alarm.RingService.FALLBACK_URI }
            db.bells().insert(vn.chuongthien.app.data.Bell(hour = soon.hour, minute = soon.minute, name = "Chuông thử cài", ringtoneId = tone.id, programId = id))
            vn.chuongthien.app.data.Plan.setDefault(ctx, id)
            id
        }
        org.robolectric.Shadows.shadowOf(ctx.packageManager).setCanRequestPackageInstalls(true)
        val app = org.robolectric.Shadows.shadowOf(ctx)
        while (app.nextStartedActivity != null) Unit
        val f = java.io.File(java.io.File(ctx.filesDir, "update").apply { mkdirs() }, "thu-sap.apk").apply { writeBytes(apk) }
        try {
            Updater.setState(Updater.State.Ready(f))
            rule.setContent { ChuongTheme(1) { UpdateScreen(onBack = {}) } }
            rule.waitUntil(5_000) { rule.onAllNodesWithText("Sắp có chuông").fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText("Chuông thử cài", substring = true).assertExists()
            rule.onAllNodesWithText("Cho phép cài bản cập nhật").assertCountEquals(0)
            assertNull(app.nextStartedActivity)
            rule.onNodeWithText("Vẫn cài").performClick()
            rule.waitForIdle()
            rule.onAllNodesWithText("Sắp có chuông").assertCountEquals(0)
            assertEquals(android.content.Intent.ACTION_VIEW, app.nextStartedActivity?.action)
        } finally {
            Updater.setState(null)
            f.delete()
            org.robolectric.Shadows.shadowOf(ctx.packageManager).setCanRequestPackageInstalls(false)
            runBlocking {
                vn.chuongthien.app.data.Plan.setDefault(ctx, vn.chuongthien.app.data.Seed.DEFAULT_ID)
                db.bells().deleteProgram(pid)
                db.programs().get(pid)?.let { db.programs().delete(it) }
            }
        }
    }
}
