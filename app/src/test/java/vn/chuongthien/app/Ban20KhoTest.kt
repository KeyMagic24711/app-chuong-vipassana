package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.*
import vn.chuongthien.app.khoa.Khoa
import vn.chuongthien.app.khoa.KhoaFile
import vn.chuongthien.app.khoa.Vault
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/** Bản 2.0: nhóm nhạc, tên bài, bài thay file, bài cần bảo vệ và lịch mẫu đều lấy theo web quản trị. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Ban20KhoTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private lateinit var server: FakeServer
    private val files = ConcurrentHashMap<String, ByteArray>()
    private val calls = java.util.Collections.synchronizedList(ArrayList<String>())
    @Volatile private var known = true
    private val a = Random(1).nextBytes(150_000)
    private val b = Random(2).nextBytes(90_000)
    private val web by lazy { javaClass.classLoader!!.getResource("mau-2.json")!!.readText() }

    private fun list(items: String, more: String = "") = files.set("audio/list.json", """{"version":1,"groups":[$more{"id":"dohas","name":"Dohas","items":[$items]}]}""".toByteArray())
    private fun song(title: String, key: String, size: Int, x: String = "") = """{"order":1,"title":"$title","key":"$key","size_bytes":$size,"duration":"1:00"$x}"""

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        runBlocking { AppDb.get(ctx).ringtones().all().filter { it.remoteKey != null }.forEach { AppDb.get(ctx).ringtones().delete(it) } }
        RingService.musicDir(ctx).listFiles()?.forEach { it.delete() }
        listOf("kho-list.json", "mau-2.json").forEach { File(ctx.filesDir, it).delete() }
        KhoaFile.vault = object : Vault {
            override fun wrap(b: ByteArray) = android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP)
            override fun unwrap(s: String): ByteArray = android.util.Base64.decode(s, android.util.Base64.NO_WRAP)
        }
        server = FakeServer { req ->
            calls += req.method + " " + req.path + " " + (req.headers["range"] ?: "")
            val p = java.net.URLDecoder.decode(req.path, "UTF-8")
            val body = when {
                p.startsWith("/a/") -> files[p.substring(3)]
                p.startsWith("/kho/") && !known -> return@FakeServer FakeServer.Resp(401)
                p.startsWith("/kho/") -> files["rieng/" + p.substring(5)].takeIf { req.headers["authorization"].orEmpty() == "Khoa " + Khoa.key(ctx) }
                p == "/khoa/hello" -> { known = true; "{\"state\":\"none\"}".toByteArray() }
                else -> null
            } ?: return@FakeServer FakeServer.Resp(404)
            val from = req.headers["range"]?.removePrefix("bytes=")?.removeSuffix("-")?.toIntOrNull() ?: 0
            FakeServer.Resp(if (from > 0) 206 else 200, body.copyOfRange(from, body.size))
        }
        Library.bases = listOf("http://127.0.0.1:${server.port}/a/")
        Sealed.api = "http://127.0.0.1:${server.port}/kho/"
        Khoa.api = "http://127.0.0.1:${server.port}/khoa/"
    }

    @After fun down() {
        // Trả danh sách đang nhớ về như mặc định cho lớp test khác.
        files["audio/list.json"] = """{"groups":[]}""".toByteArray()
        runBlocking { Library.load(ctx) }
        File(ctx.filesDir, "kho-list.json").delete()
        File(ctx.filesDir, "mau-2.json").delete()
        server.stop(0)
        Library.bases = listOf(Library.PRIMARY, Library.FALLBACK)
        Sealed.api = Cloud.API + "kho/"
        Khoa.api = Cloud.API + "khoa/"
    }

    @Test fun nhomTheoWeb() = runBlocking {
        list(song("Một", "audio/dohas/1.mp3", 5), """{"id":"nhom-moi","name":"Nhóm mới","items":[${song("Hai", "audio/dohas/2.mp3", 5)}]},""")
        Library.load(ctx)
        // Nhóm mới đứng trước Dohas như trên web; Chuông luôn đầu, Tự thêm luôn cuối.
        assertEquals(listOf("bells", "nhom-moi", "dohas"), Library.order().take(3))
        assertEquals(Library.OWN, Library.order().last())
        assertEquals("Nhóm mới", Library.groupName("nhom-moi"))
        // Bài 2 nằm ở thư mục dohas nhưng web đã chuyển sang nhóm mới.
        assertEquals("nhom-moi", Library.groupOf(Ringtone(name = "", uri = "file:x", remoteKey = "audio/dohas/2.mp3")))
        assertEquals(Library.OWN, Library.groupOf(Ringtone(name = "", uri = "file:x", remoteKey = "audio/own/x.mp3")))
    }

    @Test fun doiTenVaThayFile() = runBlocking {
        val k1 = "audio/dohas/1.mp3"; val k2 = "audio/dohas/1 (2).mp3"
        files[k1] = a; files[k2] = b
        list(song("Bài cũ", k1, a.size))
        val old = Library.download(ctx, Library.load(ctx).groups[0].items[0])
        list(song("Bài mới", k2, b.size, ""","was":["$k1"]"""))
        Library.load(ctx)
        val dao = AppDb.get(ctx).ringtones()
        dao.get(old.id)!!.let {
            assertEquals("Bài mới", it.name); assertEquals(k2, it.remoteKey)
            // File cũ vẫn phát tới khi có file mới.
            assertEquals(old.uri, it.uri); assertTrue(Library.downloaded(ctx, it))
        }
        assertEquals(listOf(old.id), Library.stale(ctx).map { it.id })
        // Mạng tính tiền thì chưa tải lại; có Wi-Fi mới tải.
        assertTrue(Library.metered(ctx)); assertFalse(old.id in MissingSounds.todo(ctx).map { it.id })
        val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
        org.robolectric.Shadows.shadowOf(cm).setNetworkCapabilities(cm.activeNetwork, org.robolectric.shadows.ShadowNetworkCapabilities.newInstance().also {
            org.robolectric.Shadows.shadowOf(it).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED) })
        assertTrue(old.id in MissingSounds.todo(ctx).map { it.id })
        Library.download(ctx, Library.itemFor(ctx, dao.get(old.id)!!)!!)
        val now = dao.all().filter { it.remoteKey != null }
        assertEquals(listOf(old.id), now.map { it.id })
        assertArrayEquals(b, BellOps.musicFile(ctx, now[0])!!.readBytes())
        assertFalse(BellOps.musicFile(ctx, old)!!.exists())
        assertTrue(Library.stale(ctx).isEmpty())
    }

    @Test fun thayFileKhiChuaTaiVaBaiBiBo() = runBlocking {
        val k1 = "audio/dohas/1.mp3"; val k2 = "audio/dohas/9.mp3"
        list(song("Một", k1, a.size))
        val item = Library.load(ctx).groups[0].items[0]
        val id = Library.ensureRemoteEntry(ctx, item)
        list(song("Một", k2, b.size, ""","was":["$k1"]"""))
        val i2 = Library.load(ctx).groups[0].items[0]
        val r = AppDb.get(ctx).ringtones().get(id)!!
        assertEquals("file:" + Library.fileName(k2), r.uri)
        assertFalse(Library.downloaded(ctx, r))
        assertEquals(id, Library.ensureRemoteEntry(ctx, i2))
        // Bài bị bỏ khỏi kho: dòng nhạc giữ nguyên.
        list(song("Khác", "audio/dohas/3.mp3", 5))
        Library.load(ctx)
        assertEquals(r, AppDb.get(ctx).ringtones().get(id))
    }

    @Test fun baiCanBaoVe() = runBlocking {
        val k = "audio/dohas/7 kín.mp3"
        files["rieng/$k"] = a
        list(song("Kín", k, a.size, ""","encrypted":true"""))
        val item = Library.load(ctx).groups[0].items[0]
        assertTrue(item.sealed)
        // Máy chủ chưa biết app: app tự báo mã rồi tải lại.
        known = false
        val r = Library.download(ctx, item)
        assertTrue(calls.any { it.startsWith("POST /khoa/hello") })
        val f = BellOps.musicFile(ctx, r)!!
        assertTrue(f.name.endsWith(Sealed.EXT))
        assertEquals(a.size + Sealed.HEAD, f.length().toInt())
        // Trên máy không có đoạn nào của bản gốc.
        val raw = String(f.readBytes(), Charsets.ISO_8859_1)
        assertFalse(raw.contains(String(a.copyOfRange(1000, 1032), Charsets.ISO_8859_1)))
        fun read(at: Int, n: Int) = ByteArray(n).also { Sealed.source(ctx, r.uri).use { s -> assertEquals(n, s.readAt(at.toLong(), it, 0, n)) } }
        assertArrayEquals(a.copyOfRange(0, 5000), read(0, 5000))
        assertArrayEquals(a.copyOfRange(77_777, 78_000), read(77_777, 223))
        assertTrue(Library.downloaded(ctx, r))
        assertEquals(f, Library.local(ctx, k))
    }

    @Test fun baiCanBaoVeTaiTiep() = runBlocking {
        val k = "audio/dohas/8.mp3"
        files["rieng/$k"] = a
        val item = Library.Item("dohas", 1, "Tám", k, a.size.toLong(), 0, sealed = true)
        val part = File(RingService.musicDir(ctx), Library.localName(item) + ".part")
        Sealed.fetch(ctx, item, part) { _, _ -> }
        java.io.RandomAccessFile(part, "rw").use { it.setLength(Sealed.HEAD + 100_003L) }
        calls.clear()
        val r = Library.download(ctx, item)
        assertTrue(calls.any { it.endsWith("bytes=100003-") })
        val all = ByteArray(a.size)
        Sealed.source(ctx, r.uri).use { s -> var at = 0; while (at < all.size) at += s.readAt(at.toLong(), all, at, all.size - at) }
        assertArrayEquals(a, all)
    }

    /** 8 mẫu chuyển sang dạng mới trên web phải ra đúng những chuông như mẫu đóng sẵn trong app. */
    @Test fun mauTrenWebGiongMauTrongApp() = runBlocking {
        val db = AppDb.get(ctx)
        val key = OpenGs.key
        suspend fun all(): Map<String, String> = Presets.all(ctx).associate { t ->
            val (id, _) = Presets.install(ctx, t.id)
            val p = db.programs().get(id)!!
            val rings = db.ringtones().all().associateBy { it.id }
            val names = { i: Long -> rings[i]?.let { it.remoteKey ?: it.uri } ?: "?" }
            t.id to listOf(p.isCourse, p.dayCount, p.dayLabels, p.startIndex, p.startPinned, p.showSeek, p.dayGroups, JSONObject(p.meta).keys().asSequence().sorted().toList()).toString() +
                db.bells().program(id).sortedWith(compareBy({ it.day }, { it.minuteOfDay })).joinToString("\n") { b ->
                    listOf(b.day, b.hour, b.minute, b.name, names(b.ringtoneId), b.enabled, Ext.parse(b.parts)?.let { e -> e.mode to e.parts.map { x -> x.copy(items = emptyList()) to x.items.map { l -> l.map(names) } } }).toString()
                }
        }
        try {
            for (on in listOf(false, true)) {
                OpenGs.key = if (on) ByteArray(32) else ByteArray(0)
                File(ctx.filesDir, "mau-2.json").delete()
                val base = all()
                files[Presets.WEB_KEY] = web.toByteArray()
                assertTrue(Presets.refresh(ctx)); assertFalse(Presets.refresh(ctx))
                val now = all()
                assertEquals(base.keys.toList(), now.keys.toList())
                base.forEach { (k, v) -> assertEquals("$k mở đầu $on", v, now[k]) }
            }
        } finally { OpenGs.key = key }
    }

    @Test fun mauSuaTrenWeb() = runBlocking {
        files[Presets.WEB_KEY] = """{"v":2,"at":1,"templates":[{"id":"m1","ver":3,"name":"Khóa thử","course":true,"startIndex":0,"seek":false,"dayGroups":"","meta":{},
            "days":[{"name":"Ngày 1","label":"","bells":[
             {"id":"b1","t":"04:00","n":"Dậy","on":false,"p":[{"items":[["raw:bell_9"]],"when":"seq"}]},
             {"id":"b2","t":"06:30","n":"Ăn sáng","on":true,"p":[{"items":[["raw:bell_3"]],"when":"seq"},{"items":[["audio/dohas/1.mp3"]],"when":"at","at":"06:34"},{"items":[["raw:bell_1"]],"when":"seq"}]},
             {"id":"b3","t":"19:00","n":"Tối","on":true,"p":[{"items":[["audio/dohas/1.mp3","raw:bell_1"]],"when":"end"}]}]}]}]}""".toByteArray()
        list(song("Một mới", "audio/dohas/1b.mp3", 5, ""","was":["audio/dohas/1.mp3"]"""))
        Library.load(ctx)
        assertTrue(Presets.refresh(ctx))
        val (id, name) = Presets.install(ctx, "m1")
        assertEquals("Khóa thử", name)
        val db = AppDb.get(ctx)
        val l = db.bells().program(id).sortedBy { it.minuteOfDay }
        assertFalse(l[0].enabled); assertNull(l[0].parts)
        val song = db.ringtones().byKey("audio/dohas/1b.mp3")!!
        assertEquals("Một mới", song.name)
        val e = Ext.parse(l[1].parts)!!
        assertEquals(Ext.COMBO, e.mode)
        assertEquals(listOf(Part.START, Part.START, Part.AFTER), e.parts.map { it.timing })
        assertEquals(6 * 3600 + 34 * 60, e.parts[1].sec)
        assertEquals(listOf(listOf(song.id)), e.parts[1].items)
        Ext.parse(l[2].parts)!!.let { assertEquals(Ext.ONE, it.mode); assertEquals(Part.END, it.parts[0].timing); assertEquals(2, it.parts[0].items[0].size) }
        assertEquals("m1", Presets.presetId(db.programs().get(id)!!))
        // File trên mạng hỏng thì giữ bản đang có.
        files[Presets.WEB_KEY] = "{".toByteArray()
        assertFalse(Presets.refresh(ctx))
        assertEquals(listOf("m1"), Presets.all(ctx).map { it.id })
    }
}
