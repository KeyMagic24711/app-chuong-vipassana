package vn.chuongthien.app.remote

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
import vn.chuongthien.app.FakeServer
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.tuxa.Link
import java.util.Collections

/**
 * Bản 1.4, Bước 7 (KE-HOACH-v1.4.md mục 4.5–4.7): phần lõi của Bell Remote nói chuyện với một Worker giả.
 * Đăng ký một lần, kích hoạt máy chủ, ghép máy phụ, tải gói, biết có thay đổi chưa gửi, gửi gói và xử lý xung đột.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RemoteCoreTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var server: FakeServer
    private val calls = Collections.synchronizedList(ArrayList<Pair<String, JSONObject>>())
    private val bell = "00000000000000aa"
    private val me = "0123456789abcdef"
    private val auth = "Device $me." + "r".repeat(43)

    @Volatile private var snapshot: JSONObject? = null
    @Volatile private var cmdState = "done"
    @Volatile private var cmdResult = JSONObject().put("rev", 4)
    @Volatile private var pairState = "claimed"

    private fun json(code: Int, o: Any) = FakeServer.Resp(code, o.toString())
    private fun count(what: String) = calls.count { it.first == what }

    @Before fun up() {
        vn.chuongthien.app.Lang.set(ctx, vn.chuongthien.app.Lang.VI)
        server = FakeServer { req ->
            val body = runCatching { JSONObject(String(req.body, Charsets.UTF_8)) }.getOrDefault(JSONObject())
            val p = req.path.removePrefix("/v1/remote/")
            calls += (req.method + " " + p) to body
            when {
                p == "register" -> json(200, JSONObject().put("id", me).put("key", "r".repeat(43)))
                req.headers["authorization"] != auth -> json(401, JSONObject().put("error", "khóa"))
                p == "master/activate" ->
                    if (body.optString("code") == "dung-ma") json(200, JSONObject().put("master", true))
                    else json(403, JSONObject().put("error", "sai").put("left", 4))
                p == "devices" -> json(200, JSONObject().put("master", true).put("proto", 1).put("items", JSONArray()
                    .put(JSONObject().put("id", bell).put("name", "Thiền đường").put("seen", System.currentTimeMillis()).put("app", "1.4")
                        .put("proto", 1).put("status", JSONObject().put("battery", 80)).put("rev", 3))
                    .put(JSONObject().put("id", "00000000000000bb").put("name", "Máy cũ").put("proto", 0).put("status", JSONObject()))))
                p == "pair/claim" ->
                    if (body.optString("code") == "ABCD2345") json(200, JSONObject().put("state", "claimed").put("bell", JSONObject().put("name", "Thiền đường")))
                    else json(404, JSONObject().put("error", "không có"))
                p.startsWith("pair/status") -> json(200, JSONObject().put("state", pairState).put("bell", JSONObject().put("id", bell).put("name", "Thiền đường")))
                p == "devices/$bell/snapshot" -> snapshot?.let { json(200, it) } ?: json(404, JSONObject().put("error", "chưa có"))
                p == "devices/$bell/commands" -> json(200, JSONObject().put("id", "c1").put("state", "pending"))
                p == "devices/$bell/commands/c1" -> json(200, JSONObject().put("id", "c1").put("state", cmdState).put("result", cmdResult))
                p == "devices/00000000000000bb/commands" -> json(409, JSONObject().put("error", "cần cập nhật"))
                else -> json(404, JSONObject().put("error", "không có"))
            }
        }
        Link.api = server.base + "/v1/remote/"
    }

    @After fun down() {
        server.stop()
        Link.api = Cloud.API + "remote/"
        Store.select(ctx, null)
    }

    /** Gói của máy chuông: một bài chuông riêng để nhận ra. */
    private fun bellSnapshot(rev: Long, song: String): JSONObject {
        val prev = Store.deviceId.ifEmpty { null }
        Store.select(ctx, "00000000000000ff")
        runBlocking { AppDb.get(ctx).ringtones().insert(Ringtone(name = song, uri = "file:x.mp3", durationMs = 1)) }
        val data = Backup.pack(Backup.snapshot(ctx))
        Store.select(ctx, prev)
        Store.forget(ctx, "00000000000000ff")
        return JSONObject().put("rev", rev).put("data", data).put("at", 1)
    }

    private fun songs() = runBlocking { AppDb.get(ctx).ringtones().all().map { it.name } }

    @Test fun registersOnceAndListsDevices() = runBlocking {
        val d = RemoteCore.devices(ctx)
        assertTrue(d.master)
        assertEquals(listOf("Thiền đường", "Máy cũ"), d.items.map { it.name })
        assertFalse(d.items[0].needsUpdate)
        assertTrue("máy chưa lên 1.4 thì cần cập nhật", d.items[1].needsUpdate)
        RemoteCore.devices(ctx)
        assertEquals(1, count("POST register"))
        // Mất mạng vẫn thấy danh sách lần trước.
        server.stop()
        val off = RemoteCore.devices(ctx)
        assertTrue(off.offline)
        assertEquals(2, off.items.size)
    }

    @Test fun masterActivation() = runBlocking {
        val wrong = RemoteCore.activate(ctx, "sai")
        assertEquals(RemoteCore.Activate.Wrong(4), wrong)
        assertFalse(RemoteCore.Conf(ctx).master)
        assertEquals(RemoteCore.Activate.Ok, RemoteCore.activate(ctx, " dung-ma "))
        assertTrue(RemoteCore.Conf(ctx).master)
    }

    @Test fun pairingByCodeOrQr() = runBlocking {
        assertEquals("ABCD2345", RemoteCore.normCode("VBPAIR:ABCD2345"))
        assertEquals("ABCD2345", RemoteCore.normCode(" abcd 2345 "))
        assertEquals(RemoteCore.Pairing.Waiting("Thiền đường"), RemoteCore.claim(ctx, "abcd-2345"))
        assertEquals(RemoteCore.Pairing.Wrong, RemoteCore.claim(ctx, "ZZZZ9999"))
        assertEquals(RemoteCore.Pairing.Waiting("Thiền đường"), RemoteCore.pairStatus(ctx, "ABCD2345"))
        pairState = "done"
        assertEquals(RemoteCore.Pairing.Done(bell, "Thiền đường"), RemoteCore.pairStatus(ctx, "ABCD2345"))
        pairState = "denied"
        assertEquals(RemoteCore.Pairing.Denied, RemoteCore.pairStatus(ctx, "ABCD2345"))
    }

    @Test fun loadEditSendAndConfirm() = runBlocking {
        assertEquals(RemoteCore.Load.NoData, RemoteCore.load(ctx, bell))
        snapshot = bellSnapshot(3, "Chuông thiền đường")
        assertEquals(RemoteCore.Load.Ok, RemoteCore.load(ctx, bell))
        assertEquals(bell, Store.deviceId)
        assertTrue("Chuông thiền đường" in songs())
        assertEquals(3L, Prefs(ctx).remoteBaseRev)
        assertFalse(RemoteCore.dirty(ctx))

        AppDb.get(ctx).ringtones().insert(Ringtone(name = "Thêm từ xa", uri = "file:y.mp3", durationMs = 1))
        assertTrue(RemoteCore.dirty(ctx))
        val s = RemoteCore.sendAll(ctx)
        assertEquals(RemoteCore.Send.Sent("c1"), s)
        val sent = calls.last { it.first == "POST devices/$bell/commands" }.second
        assertEquals("apply", sent.getString("type"))
        assertEquals(3L, sent.getLong("baseRev"))
        val names = Backup.unpack(sent.getJSONObject("body").getString("data")).getJSONArray("ringtone").let { a -> List(a.length()) { a.getJSONObject(it).getString("name") } }
        assertTrue("Thêm từ xa" in names)
        assertEquals("c1", Prefs(ctx).remotePendingCmd)

        val st = RemoteCore.settle(ctx, RemoteCore.await(ctx, bell, "c1"))
        assertTrue(st is RemoteCore.State.Done)
        assertEquals(4L, Prefs(ctx).remoteBaseRev)
        assertEquals("", Prefs(ctx).remotePendingCmd)
        assertFalse("gửi xong thì hết thay đổi chưa gửi", RemoteCore.dirty(ctx))
    }

    @Test fun conflictReloadsFreshData() = runBlocking {
        snapshot = bellSnapshot(3, "Bản cũ")
        RemoteCore.load(ctx, bell)
        AppDb.get(ctx).ringtones().insert(Ringtone(name = "Sửa dở", uri = "file:y.mp3", durationMs = 1))
        RemoteCore.sendAll(ctx)
        // Máy chuông vừa bị sửa tại chỗ: từ chối, Worker có gói mới hơn.
        snapshot = bellSnapshot(5, "Sửa tại chỗ")
        cmdState = "failed"; cmdResult = JSONObject().put("conflict", true).put("rev", 5)
        val st = RemoteCore.settle(ctx, RemoteCore.await(ctx, bell, "c1"))
        assertTrue(st is RemoteCore.State.Failed)
        assertTrue("Sửa tại chỗ" in songs())
        assertFalse("Sửa dở" in songs())
        assertEquals(5L, Prefs(ctx).remoteBaseRev)
        assertFalse(RemoteCore.dirty(ctx))
    }

    @Test fun sendProgramToAnotherDevice() = runBlocking {
        snapshot = bellSnapshot(3, "Chuông thiền đường")
        // Máy nguồn: một bản dữ liệu khác trên Bell Remote, có một chương trình riêng.
        Store.select(ctx, "00000000000000cc")
        val db = AppDb.get(ctx)
        val pid = db.programs().insert(vn.chuongthien.app.data.Program(name = "Khóa 10 ngày", isCourse = true, dayCount = 12))
        val rid = db.ringtones().insert(Ringtone(name = "1 tiếng", uri = "raw:bell_1", durationMs = 1, builtIn = true))
        db.bells().insert(vn.chuongthien.app.data.Bell(hour = 4, minute = 0, name = "Thức chúng", ringtoneId = rid, programId = pid, day = 1))
        val target = RemoteCore.Dev(bell, "Thiền đường", 0, "1.4", 1, JSONObject(), 3)
        val res = RemoteCore.sendProgram(ctx, pid, listOf(target))
        assertEquals("Máy đã nhận ✓", res.single().second)
        val sent = calls.last { it.first == "POST devices/$bell/commands" }.second
        assertEquals(3L, sent.getLong("baseRev"))
        val data = Backup.unpack(sent.getJSONObject("body").getString("data"))
        val progs = data.getJSONArray("program").let { a -> List(a.length()) { a.getJSONObject(it) } }
        // Máy nhận đã có "Khóa 10 ngày" (chương trình mẫu): bản gửi sang thành "Khóa 10 ngày (2)", bản cũ giữ nguyên.
        assertEquals(1, progs.count { it.getString("name") == "Khóa 10 ngày" })
        val copy = progs.single { it.getString("name") == "Khóa 10 ngày (2)" }
        val bells = data.getJSONArray("bell").let { a -> List(a.length()) { a.getJSONObject(it) } }.filter { it.getLong("programId") == copy.getLong("id") }
        assertEquals(listOf("Thức chúng"), bells.map { it.getString("name") })
        val songs = data.getJSONArray("ringtone").let { a -> List(a.length()) { a.getJSONObject(it).getString("name") } }
        assertTrue("nhạc của máy nhận còn nguyên", "Chuông thiền đường" in songs)
        assertEquals("máy nguồn vẫn là máy đang chọn", "00000000000000cc", Store.deviceId)
    }

    @Test fun oldBellNeedsUpdate() = runBlocking {
        assertEquals(RemoteCore.Send.NeedsUpdate, RemoteCore.command(ctx, "00000000000000bb", "stop"))
    }

    @Test fun pendingWaitsThenReportsNotYet() = runBlocking {
        cmdState = "pending"
        val st = RemoteCore.await(ctx, bell, "c1", waitMs = 0)
        assertEquals(RemoteCore.State.Pending, st)
        assertEquals(RemoteCore.State.Pending, RemoteCore.settle(ctx, st))
    }
}
