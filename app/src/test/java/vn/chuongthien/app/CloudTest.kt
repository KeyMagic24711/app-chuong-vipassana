package vn.chuongthien.app

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.CloudScreen
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Bản 1.3, việc 14 (Q5, Q11): sao lưu trên cloud của Quản trị. Worker giả trên máy (không ra mạng thật) làm như
 * cloudflare/worker/src/index.js: /v1/own, /v1/backups; /pub/ là đọc công khai R2 (link tải nhạc).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1600dp-mdpi")
class CloudTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)

    private lateinit var server: FakeServer
    /** R2 giả: khóa → nội dung. */
    private val r2 = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()
    private val meta = java.util.concurrent.ConcurrentHashMap<String, JSONObject>()
    private val ownPuts = java.util.concurrent.atomic.AtomicInteger()
    private var n = 0

    private val song = ByteArray(40_000) { (it % 97).toByte() }
    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }
    private val ownKey get() = Library.OWN_PREFIX + sha(song) + ".mp3"

    private fun json(code: Int, o: Any) = FakeServer.Resp(code, o.toString())

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = false
        runBlocking {
            db.ringtones().all().filter { !it.builtIn }.forEach { db.ringtones().delete(it) }
            db.bells().all().filter { it.name == "Chuông thử cloud" }.forEach { db.bells().delete(it) }
        }
        RingService.musicDir(ctx).listFiles()?.forEach { it.delete() }
        Backup.localDir(ctx).deleteRecursively()
        server = FakeServer { req ->
            val p = req.path
            val authed = req.headers["authorization"] == "Bearer test-key"
            when {
                p.startsWith("/pub/") -> r2[p.removePrefix("/pub/")]?.let { FakeServer.Resp(200, it) } ?: FakeServer.Resp(404)
                p.startsWith("/v1/own/") && req.method == "GET" ->
                    r2["audio/own/" + p.removePrefix("/v1/own/")]?.let { json(200, JSONObject().put("exists", true)) } ?: json(404, JSONObject().put("error", "Chưa có"))
                p.startsWith("/v1/own/") && req.method == "PUT" -> {
                    val name = p.removePrefix("/v1/own/")
                    when {
                        !authed -> json(401, JSONObject().put("error", "Khóa không đúng"))
                        sha(req.body) != name.substringBefore('.') -> json(400, JSONObject().put("error", "Nội dung không khớp mã băm"))
                        else -> { ownPuts.incrementAndGet(); r2["audio/own/$name"] = req.body; json(200, JSONObject().put("key", "audio/own/$name")) }
                    }
                }
                p == "/v1/backups" && req.method == "GET" -> json(200, JSONObject().put("items", JSONArray(meta.values.sortedByDescending { it.getString("id") })))
                p == "/v1/backups" && req.method == "PUT" -> {
                    if (!authed) json(401, JSONObject().put("error", "Khóa không đúng"))
                    else {
                        val id = "20261217-0930%02d-abcd".format(++n)
                        r2["default-program/$id.zip"] = req.body
                        val m = JSONObject().put("id", id).put("at", 1_797_500_000_000L + n).put("device", java.net.URLDecoder.decode(req.headers["x-device"].orEmpty(), "UTF-8"))
                            .put("size", req.body.size).put("programs", 1).put("bells", 2).put("runs", 0).put("own", 1)
                        meta[id] = m
                        json(200, JSONObject().put("item", m))
                    }
                }
                p.startsWith("/v1/backups/") -> r2["default-program/" + p.removePrefix("/v1/backups/") + ".zip"]?.let { FakeServer.Resp(200, it) } ?: FakeServer.Resp(404)
                else -> FakeServer.Resp(404)
            }
        }
        Cloud.api = server.base + "/v1/"
        Cloud.key = "test-key"
        Library.bases = listOf(server.base + "/pub/")
        Cloud.clearPush()
    }

    @After fun down() {
        runCatching { server.stop() }
        Cloud.api = Cloud.API
        Cloud.key = ""
        Library.bases = listOf(Library.PRIMARY, Library.FALLBACK)
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = true
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    /** Nhạc tự thêm có file trong thư mục nhạc của app; có một chuông dùng nhạc này. */
    private fun addOwn(name: String = "Bài tụng riêng", bytes: ByteArray = song): Ringtone = runBlocking {
        val f = File(RingService.musicDir(ctx), "1_" + name.replace(' ', '_') + ".mp3").apply { writeBytes(bytes) }
        val r = Ringtone(name = name, uri = "file:" + f.name, durationMs = 5000)
        val saved = r.copy(id = db.ringtones().insert(r))
        db.bells().insert(Bell(hour = 4, minute = 30, name = "Chuông thử cloud", ringtoneId = saved.id))
        saved
    }

    private fun dataOf(zip: ByteArray): Pair<JSONObject, List<String>> {
        var data: JSONObject? = null
        val names = ArrayList<String>()
        ZipInputStream(zip.inputStream()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                names += e.name
                if (e.name == "data.json") data = JSONObject(z.readBytes().toString(Charsets.UTF_8))
            }
        }
        return data!! to names
    }

    /** Đẩy lên: bài tự thêm lên audio/own/<sha256>.mp3 trước, file .zip sau, không kèm nhạc, dòng nhạc ghi đường dẫn cloud. */
    @Test fun pushUploadsOwnSoundThenBackupWithoutMusic() = runBlocking {
        val r = addOwn()
        val v = Cloud.push(ctx)
        assertArrayEquals(song, r2[ownKey])
        val (data, names) = dataOf(r2["default-program/${v.id}.zip"]!!)
        assertEquals(listOf("data.json"), names)
        // Bản 1.3.1 (Lần 4): sao lưu schema 8 (bảng vị trí phát "Đổi theo ngày").
        assertEquals(8, data.getInt("schema"))
        val rows = data.getJSONArray("ringtone")
        val row = (0 until rows.length()).map { rows.getJSONObject(it) }.first { it.getLong("id") == r.id }
        assertEquals(ownKey, row.getString("remoteKey"))
        assertEquals(Cloud.deviceName(ctx), v.device)
        assertTrue(Prefs(ctx).cloudLastPush > 0)
        // Trên máy đẩy, dòng nhạc vẫn là nhạc riêng của máy (không đổi).
        assertNull(db.ringtones().get(r.id)!!.remoteKey)
        // Đẩy lần 2: bài đã có trên cloud thì không đẩy lại.
        Cloud.push(ctx)
        assertEquals(1, ownPuts.get())
    }

    /** Bài quá 95 MB: báo trước, không đẩy gì. */
    @Test fun oversizeSoundStopsBeforeUploading() = runBlocking {
        val r = addOwn()
        RandomAccessFile(BellOps_file(r), "rw").use { it.setLength(Cloud.MAX_OWN + 1) }
        val e = runCatching { Cloud.push(ctx) }.exceptionOrNull()
        assertTrue(e is Cloud.Failure)
        assertTrue(e!!.message!!.contains("quá 95 MB"))
        assertTrue(r2.isEmpty())
    }

    private fun BellOps_file(r: Ringtone) = File(RingService.musicDir(ctx), r.uri.removePrefix("file:"))

    /** Khóa sai: báo rõ, không ghi gì. */
    @Test fun wrongKeyGivesClearMessage() = runBlocking {
        addOwn()
        Cloud.key = "sai"
        val e = runCatching { Cloud.push(ctx) }.exceptionOrNull()
        assertTrue(e is Cloud.Failure)
        assertTrue(e!!.message!!.contains("Mã truy cập cloud"))
        assertTrue(r2.keys.none { it.startsWith("default-program/") })
    }

    /** Cài bản cloud: thay dữ liệu, giữ cài đặt riêng của máy; file nhạc trùng bài cloud giữ lại, khỏi tải lại. */
    @Test fun installKeepsDeviceSettingsAndMatchingSound() = runBlocking {
        val r = addOwn()
        val p = Prefs(ctx)
        p.volumePct = 80
        p.showPause = true
        val v = Cloud.push(ctx)
        // Sau khi đẩy: máy đổi âm lượng (cài đặt riêng) và Hiện Tạm tắt (cài đặt chung), thêm một nhạc khác.
        p.volumePct = 33
        p.showPause = false
        addOwn("Bài thêm sau", ByteArray(500) { 7 })
        val res = Cloud.install(ctx, Cloud.list().first { it.id == v.id })
        assertEquals(33, p.volumePct)
        assertTrue(p.showPause)
        assertEquals(listOf("Bài tụng riêng"), db.ringtones().all().filter { !it.builtIn }.map { it.name })
        val row = db.ringtones().get(r.id)!!
        assertEquals(ownKey, row.remoteKey)
        assertTrue(Library.downloaded(ctx, row))
        assertTrue(res.missing.isEmpty())
    }

    /** Máy mới (chưa có file nhạc): cài xong bài tự thêm còn thiếu; tải từ cloud, đúng mã băm thì dùng được. */
    @Test fun newPhoneDownloadsOwnSoundAfterInstall() = runBlocking {
        val r = addOwn()
        val v = Cloud.push(ctx)
        RingService.musicDir(ctx).listFiles()?.forEach { it.delete() }
        val res = Cloud.install(ctx, Cloud.list().first { it.id == v.id })
        assertEquals(listOf(r.id), res.missing.map { it.id })
        val row = db.ringtones().get(r.id)!!
        assertFalse(Library.downloaded(ctx, row))
        val item = Library.itemFor(ctx, row)!!
        val got = Library.download(ctx, item)
        assertTrue(Library.downloaded(ctx, got))
        assertArrayEquals(song, File(RingService.musicDir(ctx), got.uri.removePrefix("file:")).readBytes())
        assertEquals("Bài tụng riêng", got.name)
        assertTrue(Library.missingUsed(ctx).isEmpty())
    }

    /** File nhạc trên cloud bị hỏng (sai mã băm): không dùng, báo lỗi. */
    @Test fun damagedCloudSoundIsRejected() = runBlocking {
        val r = addOwn()
        val v = Cloud.push(ctx)
        RingService.musicDir(ctx).listFiles()?.forEach { it.delete() }
        Cloud.install(ctx, Cloud.list().first { it.id == v.id })
        r2[ownKey] = ByteArray(40_000) { 1 }
        val e = runCatching { Library.download(ctx, Library.itemFor(ctx, db.ringtones().get(r.id)!!)!!) }.exceptionOrNull()
        assertTrue(e is Library.Failure)
        assertFalse(Library.downloaded(ctx, db.ringtones().get(r.id)!!))
    }

    /** Quản trị › Sao lưu cloud (bản 1.5 mở từ ô Sao lưu cloud): 3 dòng; đẩy lên qua hộp hỏi, xong thì báo. */
    @Test fun adminBlockUploads() {
        addOwn()
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Sao lưu cloud").performScrollTo().performClick()
        listOf("Tải bản sao lưu lên cloud", "Tải bản sao lưu từ cloud", "Các bản tự sao lưu trên máy này")
            .forEach { rule.onNodeWithText(it).performScrollTo().assertExists() }
        rule.onNodeWithText("Máy tự lưu một bản trước mỗi lần cài từ cloud. Nếu cài nhầm, khôi phục bản cũ ở đây.").assertExists()
        rule.onNodeWithText("Tải bản sao lưu lên cloud").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Tải lên").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("1 bài nhạc tự thêm", substring = true).assertExists()
        rule.onNodeWithText("Tải lên").performClick()
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Đã tải lên cloud", substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(r2.keys.any { it.startsWith("default-program/") })
        rule.onNodeWithText("Đóng").performClick()
        rule.waitForIdle()
    }

    /** Màn Bản sao lưu trên cloud (mockup M4d): danh sách bản, cài bản chọn. */
    @Test fun cloudScreenListsAndInstalls() {
        addOwn()
        runBlocking { Cloud.push(ctx) }
        rule.setContent { ChuongTheme(1) { CloudScreen(onBack = {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("1 bài tự thêm", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(Cloud.deviceName(ctx), substring = true).assertExists()
        rule.onNodeWithText("Cài").performClick()
        rule.onNodeWithText("Cài bản này").performClick()
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Đã cài bản", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * Rà soát 17/12/2026, mục 2 (anh chốt): trước khi cài bản cloud, app luôn giữ một bản dữ liệu đang có trong bộ nhớ riêng,
     * không cần thư mục tự sao lưu. Bản đó hiện trong Các bản tự sao lưu trên máy này và khôi phục lại được như cũ.
     */
    @Test fun installKeepsCopyInsideAppWithoutFolder() = runBlocking {
        Prefs(ctx).backupTreeUri = ""
        addOwn()
        val v = Cloud.push(ctx)
        // Sau khi đẩy, máy này thêm một bài và một chuông: đó là dữ liệu sẽ bị thay khi cài.
        val extra = addOwn("Bài chỉ máy này có", ByteArray(700) { 3 })
        val res = Cloud.install(ctx, Cloud.list().first { it.id == v.id })
        assertTrue(res.kept.isFile)
        assertFalse(db.ringtones().all().any { it.name == extra.name })
        val copies = Backup.autoList(ctx)
        assertEquals(1, copies.size)
        assertTrue(copies[0].local)
        // Khôi phục bản app đã giữ: bài và chuông của máy trở lại đủ, kèm cả file nhạc.
        Backup.importFrom(ctx, copies[0].uri)
        val back = db.ringtones().all().first { it.name == extra.name }
        assertArrayEquals(ByteArray(700) { 3 }, File(RingService.musicDir(ctx), back.uri.removePrefix("file:")).readBytes())
        assertEquals(2, db.bells().all().count { it.name == "Chuông thử cloud" })
    }

    /** Không giữ được bản dữ liệu (ví dụ bộ nhớ đầy): báo lỗi và không cài, dữ liệu trên máy để nguyên. */
    @Test fun installStopsWhenCopyCannotBeSaved() = runBlocking {
        addOwn()
        val v = Cloud.push(ctx)
        val extra = addOwn("Bài chỉ máy này có", ByteArray(700) { 3 })
        // Chỗ cất bản giữ bị chiếm bởi một file thường: không tạo được thư mục, không ghi được.
        Backup.localDir(ctx).apply { deleteRecursively(); writeText("chiếm chỗ") }
        val e = runCatching { Cloud.install(ctx, Cloud.list().first { it.id == v.id }) }.exceptionOrNull()
        Backup.localDir(ctx).delete()
        assertTrue(e is Cloud.Failure)
        assertTrue(e!!.message!!.startsWith("Không lưu được bản dữ liệu đang có nên chưa cài."))
        assertTrue(db.ringtones().all().any { it.name == extra.name })
        assertTrue(File(RingService.musicDir(ctx), extra.uri.removePrefix("file:")).isFile)
    }

    /** App giữ tối đa 3 bản mới nhất; tên có cả giây nên hai lần cài trong một phút không đè nhau. */
    @Test fun keepsAtMostThreeCopies() {
        addOwn()
        val t0 = 1_797_500_000_000L
        val files = (0 until 5).map { Backup.keepBeforeCloud(ctx, t0 + it * 1000L) }
        val left = Backup.localDir(ctx).listFiles()!!.map { it.name }.sorted()
        assertEquals(files.takeLast(3).map { it.name }.sorted(), left)
        assertFalse(left.any { it.endsWith(".tmp") })
    }
}
