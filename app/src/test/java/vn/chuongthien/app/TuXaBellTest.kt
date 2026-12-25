package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tuxa.BellLink
import vn.chuongthien.app.tuxa.Link
import java.util.Collections

/**
 * Bản 1.4, Bước 6 (KE-HOACH-v1.4.md mục 4.7, Bước 6 mục 5): máy chuông nhận điều khiển từ xa qua một Worker giả.
 * Áp dụng gói giữ phần riêng của máy, xung đột số hiệu thì từ chối, công tắc tắt thì không nhận lệnh, mạng lỗi thì thôi.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TuXaBellTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var server: FakeServer

    /** Worker giả: ghi lại mọi yêu cầu, trả hàng lệnh [queue] một lần. */
    private val calls = Collections.synchronizedList(ArrayList<Pair<String, JSONObject>>())
    private val results = Collections.synchronizedList(ArrayList<Pair<String, JSONObject>>())
    private val snapshots = Collections.synchronizedList(ArrayList<JSONObject>())
    @Volatile private var queue = JSONArray()
    @Volatile private var meCode = 200

    private fun json(code: Int, o: Any) = FakeServer.Resp(code, o.toString())

    @Before fun up() {
        server = FakeServer { req ->
            val body = runCatching { JSONObject(String(req.body, Charsets.UTF_8)) }.getOrDefault(JSONObject())
            val p = req.path.removePrefix("/v1/remote/")
            calls += (req.method + " " + p) to body
            when {
                p == "register" -> json(200, JSONObject().put("id", "0123456789abcdef").put("key", "k".repeat(43)))
                req.headers["authorization"] != "Device 0123456789abcdef." + "k".repeat(43) -> json(401, JSONObject().put("error", "khóa"))
                p == "me" -> json(meCode, JSONObject().put("id", "0123456789abcdef").put("kind", "bell").put("name", "Thiền đường").put("enabled", body.optBoolean("enabled", true)))
                p == "bell/snapshot" -> { snapshots += body; json(200, JSONObject().put("rev", body.optInt("rev"))) }
                p == "bell/commands" && req.method == "GET" -> { val q = queue; queue = JSONArray(); json(200, JSONObject().put("items", q)) }
                p.startsWith("bell/commands/") -> { results += p.removePrefix("bell/commands/") to body; json(200, JSONObject().put("state", "done")) }
                else -> json(404, JSONObject().put("error", "không có"))
            }
        }
        Link.api = server.base + "/v1/remote/"
        BellLink.tokenSource = { "token-gia" }
    }

    @After fun down() {
        server.stop()
        Link.api = vn.chuongthien.app.data.Cloud.API + "remote/"
    }

    private fun cmd(id: String, type: String, body: JSONObject? = null, baseRev: Long? = null) =
        JSONObject().put("id", id).put("type", type).put("body", body ?: JSONObject.NULL).put("baseRev", baseRev ?: JSONObject.NULL)

    private fun count(what: String) = calls.count { it.first == what }

    @Test fun registersReportsAndSendsSnapshotOnce() = runBlocking {
        val r = BellLink.sync(ctx)
        assertTrue(r.reached)
        assertEquals(1, count("POST register"))
        val me = calls.first { it.first == "POST me" }.second
        assertTrue(me.getBoolean("enabled"))
        assertEquals(1, me.getInt("proto"))
        assertEquals("token-gia", me.getString("token"))
        assertTrue(me.getJSONObject("status").has("volume"))
        assertEquals(1, snapshots.size)
        assertEquals(1, snapshots[0].getInt("rev"))
        val data = Backup.unpack(snapshots[0].getString("data"))
        assertTrue(data.has("program") && data.has("bell") && data.has("ringtone"))
        assertFalse("Vị trí phát là phần riêng của máy", data.has("play_pos"))
        assertEquals("Thiền đường", BellLink.Conf(ctx).name)
        // Lần sau dữ liệu không đổi: không gửi lại gói, không đăng ký lại.
        BellLink.sync(ctx)
        assertEquals(1, snapshots.size)
        assertEquals(1, count("POST register"))
    }

    @Test fun applyReplacesProgramsButKeepsDeviceParts() = runBlocking {
        BellLink.sync(ctx)
        val db = AppDb.get(ctx)
        val prog = db.programs().all().first()
        val bell = db.bells().all().first()
        val w = db.openHelper.writableDatabase
        w.execSQL("INSERT OR REPLACE INTO play_pos(bellId, part, idx, played) VALUES(?, 0, 3, 1)", arrayOf<Any>(bell.id))
        Prefs(ctx).volumePct = 55
        val historyBefore = db.history().maxId() ?: 0L

        // Bell Remote sửa trên gói vừa nhận: đổi tên chương trình, gói mang âm lượng khác.
        val data = Backup.unpack(snapshots.last().getString("data"))
        val progs = data.getJSONArray("program")
        for (i in 0 until progs.length()) if (progs.getJSONObject(i).getLong("id") == prog.id) progs.getJSONObject(i).put("name", "Đổi từ xa")
        data.getJSONObject("prefs").put("volumePct", 10)
        queue = JSONArray().put(cmd("c1", "apply", JSONObject().put("data", Backup.pack(data)), baseRev = 1))
        val r = BellLink.sync(ctx)

        assertEquals(listOf("apply"), r.done)
        val res = results.single { it.first == "c1" }.second
        assertTrue(res.getBoolean("ok"))
        assertEquals("Đổi từ xa", db.programs().all().first { it.id == prog.id }.name)
        assertEquals(55, Prefs(ctx).volumePct)
        w.query("SELECT idx FROM play_pos WHERE bellId = ${bell.id} AND part = 0").use { c -> assertTrue(c.moveToFirst()); assertEquals(3, c.getInt(0)) }
        val logged = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM history WHERE status = 'remote' AND id > $historyBefore").use { c -> c.moveToFirst(); c.getInt(0) }
        assertEquals(1, logged)
        // Gói mới (số hiệu 2) gửi lại để Bell Remote có bản mới nhất.
        assertEquals(2, snapshots.last().getInt("rev"))
        assertEquals(2L, res.getJSONObject("result").getLong("rev"))
    }

    @Test fun localEditOrOldBaseIsRefused() = runBlocking {
        BellLink.sync(ctx)
        val db = AppDb.get(ctx)
        val prog = db.programs().all().first()
        val sent = Backup.unpack(snapshots.last().getString("data"))
        // Sửa tại chỗ sau khi đã gửi gói (chưa kịp gửi gói mới).
        db.openHelper.writableDatabase.execSQL("UPDATE program SET name = 'Sửa tại chỗ' WHERE id = ${prog.id}")
        queue = JSONArray().put(cmd("c2", "apply", JSONObject().put("data", Backup.pack(sent)), baseRev = 1))
        BellLink.sync(ctx)
        val res = results.single { it.first == "c2" }.second
        assertFalse(res.getBoolean("ok"))
        assertTrue(res.getJSONObject("result").getBoolean("conflict"))
        assertEquals("Sửa tại chỗ", db.programs().all().first { it.id == prog.id }.name)
        assertEquals(2, snapshots.last().getInt("rev"))

        // Bell Remote gửi trên gói cũ (số hiệu 1) dù máy đã ở số hiệu 2.
        queue = JSONArray().put(cmd("c3", "apply", JSONObject().put("data", Backup.pack(sent)), baseRev = 1))
        BellLink.sync(ctx)
        assertFalse(results.single { it.first == "c3" }.second.getBoolean("ok"))
        assertEquals("Sửa tại chỗ", db.programs().all().first { it.id == prog.id }.name)
    }

    @Test fun switchOffTellsWorkerAndTakesNoCommands() = runBlocking {
        BellLink.sync(ctx)
        BellLink.Conf(ctx).enabled = false
        queue = JSONArray().put(cmd("c4", "volume", JSONObject().put("pct", 20)))
        val before = count("GET bell/commands")
        BellLink.sync(ctx)
        val off = calls.last { it.first == "POST me" }.second
        assertFalse(off.getBoolean("enabled"))
        assertEquals(before, count("GET bell/commands"))
        assertNotEquals(20, Prefs(ctx).volumePct)
        // Đã báo thì không báo lại mỗi lần.
        val n = count("POST me")
        BellLink.sync(ctx)
        assertEquals(n, count("POST me"))
        // Bật lại: nhận lệnh như thường.
        BellLink.Conf(ctx).enabled = true
        BellLink.sync(ctx)
        assertEquals(20, Prefs(ctx).volumePct)
    }

    @Test fun directCommands() = runBlocking {
        val until = System.currentTimeMillis() + 3_600_000
        queue = JSONArray()
            .put(cmd("v", "volume", JSONObject().put("pct", 40)))
            .put(cmd("p", "pause", JSONObject().put("until", until)))
            .put(cmd("x", "lam-gi-do", null))
            .put(cmd("bad", "volume", JSONObject().put("pct", 500)))
        val r = BellLink.sync(ctx)
        assertEquals(listOf("volume", "pause", "lam-gi-do", "volume"), r.done)
        assertEquals(40, Prefs(ctx).volumePct)
        assertEquals(until, Prefs(ctx).pauseUntil)
        assertFalse(results.single { it.first == "x" }.second.getBoolean("ok"))
        assertFalse(results.single { it.first == "bad" }.second.getBoolean("ok"))
        queue = JSONArray().put(cmd("r", "resume"))
        BellLink.sync(ctx)
        assertEquals(0L, Prefs(ctx).pauseUntil)
    }

    @Test fun adminFromRemoteAndStatusShowsAskPassword() = runBlocking {
        queue = JSONArray()
            .put(cmd("a1", "admin", JSONObject().put("password", "12")))
            .put(cmd("a2", "admin", JSONObject().put("password", "ab4321z").put("askPassword", false)))
        BellLink.sync(ctx)
        assertFalse("mật khẩu dưới 4 ký tự thì từ chối", results.single { it.first == "a1" }.second.getBoolean("ok"))
        assertTrue(results.single { it.first == "a2" }.second.getBoolean("ok"))
        assertTrue(vn.chuongthien.app.data.Admin.verify(ctx, "ab4321z"))
        assertFalse(Prefs(ctx).askPassword)
        BellLink.sync(ctx)
        val st = calls.last { it.first == "POST me" }.second.getJSONObject("status")
        assertFalse(st.getBoolean("askPassword"))
        assertFalse("không gửi mật khẩu đi", st.toString().contains("ab4321z"))
    }

    @Test fun testBellPlaysTheSoundsBellRemoteAsked() = runBlocking {
        val db = AppDb.get(ctx)
        val a = db.ringtones().insert(vn.chuongthien.app.data.Ringtone(name = "A", uri = "file:a.mp3", durationMs = 1))
        val b = db.ringtones().insert(vn.chuongthien.app.data.Ringtone(name = "B", uri = "file:b.mp3", durationMs = 1))
        val app = org.robolectric.Shadows.shadowOf(ctx as android.app.Application)
        app.clearStartedServices()
        queue = JSONArray().put(cmd("t", "test_bell", JSONObject().put("ringtoneIds", JSONArray().put(b).put(999_999).put(a))))
        BellLink.sync(ctx)
        assertTrue(results.single { it.first == "t" }.second.getBoolean("ok"))
        val i = app.nextStartedService
        assertNotNull(i)
        assertEquals("bài máy chưa có thì bỏ, giữ thứ tự", listOf(b, a), i.getLongArrayExtra(vn.chuongthien.app.alarm.RingService.EXTRA_RINGTONE_IDS)!!.toList())
    }

    /** Bản 1.5: Bell Remote chọn trực tiếp 1, 3, 6 hoặc 9 tiếng chuông bằng uri (raw:bell_1/3/6/9). */
    @Test fun testBellSupportsBuiltInStrikeUri() = runBlocking {
        val db = AppDb.get(ctx)
        val six = db.ringtones().all().first { it.uri == "raw:bell_6" }
        val app = org.robolectric.Shadows.shadowOf(ctx as android.app.Application)
        app.clearStartedServices()
        queue = JSONArray().put(cmd("u6", "test_bell", JSONObject().put("uri", "raw:bell_6")))
        BellLink.sync(ctx)
        assertTrue(results.single { it.first == "u6" }.second.getBoolean("ok"))
        val i = app.nextStartedService
        assertNotNull(i)
        assertEquals(listOf(six.id), i.getLongArrayExtra(vn.chuongthien.app.alarm.RingService.EXTRA_RINGTONE_IDS)!!.toList())
    }

    /** Bản 1.5: bài đám mây chọn từ Bell Remote (chưa có file trên máy chuông) được MissingSounds nhận diện để tự tải. */
    @Test fun ensureRemoteEntryMarksMissingUsedUntilDownloaded() = runBlocking {
        val db = AppDb.get(ctx)
        val item = vn.chuongthien.app.data.Library.Item("dohas", 1, "Doha thử", "audio/dohas/doha_thu.mp3", 1024, 60_000)
        val id1 = vn.chuongthien.app.data.Library.ensureRemoteEntry(ctx, item)
        val id2 = vn.chuongthien.app.data.Library.ensureRemoteEntry(ctx, item)
        assertEquals("gọi lại cùng bài trả về đúng id cũ", id1, id2)
        val row = db.ringtones().get(id1)!!
        assertEquals(item.key, row.remoteKey)
        assertFalse(vn.chuongthien.app.data.Library.downloaded(ctx, row))
        val bellId = db.bells().insert(vn.chuongthien.app.data.Bell(hour = 6, minute = 0, name = "Chuông cloud", ringtoneId = id1))
        try {
            assertTrue(vn.chuongthien.app.data.Library.missingUsed(ctx).any { it.id == id1 })
        } finally {
            db.bells().get(bellId)?.let { db.bells().delete(it) }
            db.ringtones().delete(row)
        }
    }

    @Test fun bellAppHasNoCameraPermission() {
        // Thư viện quét QR chỉ thuộc flavor remote (Lần 8): app chuông không xin camera.
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
        assertFalse("android.permission.CAMERA" in info.requestedPermissions.orEmpty())
    }

    @Test fun removedByMasterRegistersAgain() = runBlocking {
        BellLink.sync(ctx)
        meCode = 401
        BellLink.sync(ctx)
        assertEquals("", BellLink.Conf(ctx).id)
        meCode = 200
        BellLink.sync(ctx)
        assertEquals(2, count("POST register"))
    }

    @Test fun noNetworkDoesNothingAndThrowsNothing() = runBlocking {
        server.stop()
        val r = BellLink.sync(ctx)
        assertFalse(r.reached)
        assertEquals("", BellLink.Conf(ctx).id)
    }
}
