package vn.chuongthien.app.khoa

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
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
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.FakeServer
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tap
import vn.chuongthien.app.ui.*
import vn.chuongthien.app.waitMain
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.Collections
import kotlin.random.Random

/** Bản 1.6, KE-HOACH-v1.6.md mục 4.6: hướng dẫn thiền trong app chuông, với Worker giả giữ đúng cách trả lời của khoa.js. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class KhoaTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private lateinit var server: FakeServer
    private val calls = Collections.synchronizedList(ArrayList<String>())

    // Trạng thái của Worker giả.
    @Volatile private var granted = false
    @Volatile private var active = false
    @Volatile private var used = false
    @Volatile private var fails = 0
    @Volatile private var ver = 1
    @Volatile private var days = 1
    @Volatile private var mine: JSONArray? = null
    @Volatile private var vao: JSONObject? = null
    @Volatile private var cut = 0
    /** Thời khóa biểu máy chủ thêm, lịch riêng của app theo từng cái, và cái app tự thêm. */
    private val more = Collections.synchronizedMap(LinkedHashMap<String, JSONObject>())
    private val own = Collections.synchronizedMap(LinkedHashMap<String, JSONObject>())
    private val audio = List(3) { Random(it).nextBytes(200_000 + it * 7) }
    private val ids = List(3) { "%016x".format(it + 1) }
    private val names = listOf("Bài mở đầu", "Bài giữa", "Bài cuối")
    private val lens = listOf(30 * 60_000L, 183_000L, 60_000L)
    private val lich = """[{"t":"09:00","b":"${ids[0]}"},{"t":"10:00","b":"${ids[1]}"},{"t":"10:58","b":"${ids[2]}"}]"""

    private fun json(code: Int, o: JSONObject) = FakeServer.Resp(code, o.toString())
    private fun state(): JSONObject = when {
        !granted -> JSONObject().put("state", "none")
        !active -> JSONObject().put("state", "wait")
        else -> JSONObject().put("state", "on").put("vao", vao ?: JSONObject.NULL).put("khoa", JSONArray().put(JSONObject()
            .put("id", "khoa-thu").put("name", "Khóa kín của máy chủ giả").put("days", days).put("ver", ver).put("sort", 1)
            .put("lich", JSONArray(List(days) { JSONArray(lich) })).put("mine", mine ?: JSONObject.NULL)
            .put("tkb", JSONArray(more.map { (id, o) -> JSONObject(o.toString()).put("id", id).put("ver", 1).put("mine", own[id]?.getJSONArray("lich") ?: JSONObject.NULL) }))
            .put("rieng", JSONArray(own.filterKeys { it.startsWith("r") }.map { (id, o) -> JSONObject(o.toString()).put("id", id) }))
            .put("bai", JSONArray(ids.indices.map { i -> JSONObject().put("id", ids[i]).put("file", "D01_$i.mp3").put("title", names[i]).put("ms", lens[i]).put("size", audio[i].size).put("ver", 1) }))))
    }

    /** Máy phát giả. */
    private class Fake : Player {
        val log = ArrayList<String>(); @Volatile var at = 0L
        override fun play(ctx: android.content.Context, id: String, from: Long) { log += "play $id $from"; at = from }
        override fun pause() { log += "pause" }
        override fun seek(ms: Long) { log += "seek $ms"; at = ms }
        override fun stop(ctx: android.content.Context) { log += "stop"; at = 0 }
        override fun pos() = at
        @Volatile var call = false
        override fun inCall(ctx: android.content.Context) = call
    }
    private val player = Fake()
    @Volatile private var now = 0L
    private fun at(h: Int, m: Int, day: Long = 0) = LocalDate.now().plusDays(day).atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        ctx.getSystemService(android.app.AlarmManager::class.java).let { am -> org.robolectric.Shadows.shadowOf(am).scheduledAlarms.toList().forEach { a -> a.operation?.let(am::cancel) } }
        Khoa.sp(ctx).edit().clear().commit()
        File(ctx.noBackupFilesDir, "kh").deleteRecursively()
        Prefs(ctx).apply { holdFrom = 0; holdUntil = 0; pauseUntil = 0 }
        server = FakeServer { r ->
            val p = r.path.removePrefix("/v1/khoa/").substringBefore('?')
            calls += r.method + " " + p
            val ok = r.headers["authorization"] == "Khoa " + Khoa.key(ctx)
            when {
                !ok -> json(401, JSONObject())
                p == "hello" -> json(200, state())
                p == "activate" -> when {
                    !granted -> json(404, JSONObject())
                    active -> json(200, state())
                    fails >= 5 -> json(429, JSONObject().put("minutes", 15))
                    used || JSONObject(String(r.body)).optString("ma") != "482915" -> { fails++; if (fails >= 5) json(429, JSONObject().put("minutes", 15)) else json(403, JSONObject().put("left", 5 - fails)) }
                    else -> { used = true; active = true; json(200, state()) }
                }
                p.startsWith("lich/khoa-thu/") -> { p.substringAfterLast('/').let { if (r.method == "PUT") own[it] = JSONObject(String(r.body)) else own.remove(it) }; json(200, JSONObject()) }
                p.startsWith("lich/") -> { mine = if (r.method == "PUT") JSONObject(String(r.body)).getJSONArray("lich") else null; json(200, JSONObject()) }
                p.startsWith("bai/") -> {
                    val b = audio[ids.indexOf(p.removePrefix("bai/"))]
                    val from = Regex("bytes=(\\d+)-").find(r.headers["range"].orEmpty())?.groupValues?.get(1)?.toInt() ?: 0
                    if (cut > 0) { cut--; json(503, JSONObject()) } else FakeServer.Resp(if (from > 0) 206 else 200, b.copyOfRange(from, b.size))
                }
                else -> json(404, JSONObject())
            }
        }
        Khoa.api = server.base + "/v1/khoa/"
        now = at(8, 50)
        Khoa.clock = { now }
        KhoaRun.player = player
        KhoaRun.forget()
        KhoaFile.vault = object : Vault {
            override fun wrap(b: ByteArray) = android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP)
            override fun unwrap(s: String): ByteArray = android.util.Base64.decode(s, android.util.Base64.NO_WRAP)
        }
    }

    @After fun down() {
        server.stop()
        Khoa.api = Cloud.API + "khoa/"; Khoa.clock = { System.currentTimeMillis() }
        KhoaRun.player = KhoaService.Main; KhoaFile.vault = KeystoreVault
        KhoaRun.forget()
        Prefs(ctx).apply { holdFrom = 0; holdUntil = 0 }
        ThemeSet.set(ctx, ThemeSet.CLASSIC)
    }

    private fun on() { granted = true; active = true; runBlocking { assertTrue(Khoa.hello(ctx)) } }
    private val k get() = Khoa.list(ctx).single()
    private fun ready() { on(); runBlocking { assertTrue(KhoaFile.fetch(ctx, k)) } }

    // ───────── Quyền ─────────

    @Test fun codeMatchesWorker() = assertEquals("PE6W", Khoa.code("0123456789abcdef".repeat(4)))

    @Test fun ungrantedNeverOpens() = runBlocking {
        assertNull(Khoa.knock(ctx))
        server.stop()
        assertNull("mất mạng cũng không lộ gì", Khoa.knock(ctx))
    }

    @Test fun activationCode() = runBlocking {
        granted = true
        assertEquals(Khoa.Door.ACTIVATE, Khoa.knock(ctx))
        assertEquals(Khoa.Activate.Wrong(4), Khoa.activate(ctx, "111111"))
        assertEquals(Khoa.Activate.Ok, Khoa.activate(ctx, "482915"))
        assertEquals(Khoa.Door.PASSWORD, Khoa.knock(ctx))
        // Thu hồi rồi cấp lại: mã cũ không dùng lại được.
        granted = false; active = false; Khoa.hello(ctx)
        assertNull(Khoa.knock(ctx))
        granted = true
        assertEquals(Khoa.Door.ACTIVATE, Khoa.knock(ctx))
        assertTrue(Khoa.activate(ctx, "482915") is Khoa.Activate.Wrong)
    }

    @Test fun fiveWrongCodesLock() = runBlocking {
        granted = true; Khoa.hello(ctx)
        repeat(4) { assertTrue(Khoa.activate(ctx, "000000") is Khoa.Activate.Wrong) }
        assertEquals(Khoa.Activate.Blocked(15), Khoa.activate(ctx, "000000"))
        assertEquals(Khoa.Activate.Blocked(15), Khoa.activate(ctx, "482915"))
    }

    @Test fun reinstallKeepsRight() = runBlocking {
        on()
        Khoa.sp(ctx).edit().clear().commit()
        assertTrue(Khoa.list(ctx).isEmpty())
        assertEquals(Khoa.Door.PASSWORD, Khoa.knock(ctx))
        assertEquals("Khóa kín của máy chủ giả", k.name)
    }

    @Test fun thirtyDaysOffline() = runBlocking {
        on(); server.stop()
        now += 29 * 86_400_000L
        assertEquals(Khoa.Door.PASSWORD, Khoa.knock(ctx))
        now += 2 * 86_400_000L
        assertEquals(Khoa.Door.NET, Khoa.knock(ctx))
        now -= 20 * 86_400_000L
        assertEquals("lùi đồng hồ cũng không mở được", Khoa.Door.NET, Khoa.knock(ctx))
    }

    @Test fun entryPassword() = runBlocking {
        vao = JSONObject().put("salt", "ab12").put("iter", 10_000).put("hash", Khoa.derive("Anicca08", "ab12", 10_000))
        on(); server.stop()
        assertTrue("không phân biệt hoa thường, không cần mạng", Khoa.checkVao(ctx, "aNICCA08 "))
        repeat(5) { assertFalse(Khoa.checkVao(ctx, "sai sai")) }
        assertEquals(15, Khoa.vaoBlocked(ctx))
        assertFalse(Khoa.checkVao(ctx, "anicca08"))
        now += 16 * 60_000
        assertTrue(Khoa.checkVao(ctx, "anicca08"))
    }

    // ───────── File mã hóa ─────────

    @Test fun encryptedFileSeeksAndResumes() = runBlocking {
        on()
        cut = 1
        assertFalse(KhoaFile.fetch(ctx, k))
        assertTrue(KhoaFile.fetch(ctx, k))
        val dir = File(ctx.noBackupFilesDir, "kh")
        val raw = File(dir, ids[0] + ".d").readBytes()
        assertEquals(audio[0].size, raw.size)
        assertFalse("bản trên máy phải là bản mã hóa", raw.copyOf(64).contentEquals(audio[0].copyOf(64)))
        KhoaFile.source(ctx, ids[0])!!.use { s ->
            for (p in listOf(0L, 1L, 15L, 16L, 17L, 4096L, 99_999L, 199_990L)) {
                val b = ByteArray(5000); val n = s.readAt(p, b, 0, b.size)
                assertTrue(n > 0)
                assertArrayEquals("tua tới $p", audio[0].copyOfRange(p.toInt(), p.toInt() + n), b.copyOf(n))
            }
            assertEquals(-1, s.readAt(audio[0].size.toLong(), ByteArray(10), 0, 10))
        }
        // Tải dở thì tải tiếp từ chỗ dừng.
        val half = 70_001
        File(dir, ids[1] + ".d").renameTo(File(dir, ids[1] + ".p")); File(dir, ids[1] + ".k").renameTo(File(dir, ids[1] + ".pk"))
        java.io.RandomAccessFile(File(dir, ids[1] + ".p"), "rw").use { it.setLength(half.toLong()) }
        assertTrue(KhoaFile.fetch(ctx, k))
        KhoaFile.source(ctx, ids[1])!!.use { s -> val b = ByteArray(audio[1].size); var o = 0; while (o < b.size) o += s.readAt(o.toLong(), b, o, b.size - o); assertArrayEquals(audio[1], b) }
    }

    // ───────── Chuông nghỉ trong lúc chạy khóa ─────────

    @Test fun bellsRestUntilFinishOrMidnight() = runBlocking {
        ready()
        KhoaRun.start(ctx, k, 0, Run.TAY)
        val p = Prefs(ctx)
        assertTrue(p.held(at(12, 0)))
        assertTrue("sát 0:00 vẫn nghỉ", p.held(at(0, 0, 1) - 1))
        assertFalse("0:00 hôm sau chuông chạy lại", p.held(at(0, 0, 1)))
        // Khởi động lại máy: vẫn nhớ.
        KhoaRun.forget()
        assertEquals("khoa-thu", KhoaRun.restore(ctx)!!.khoa)
        assertTrue(KhoaRun.active(ctx))
        assertTrue(Prefs(ctx).paused(at(12, 0)))
        // Bật lại chuông (cả từ xa) không gỡ được.
        p.pauseUntil = 0
        assertTrue(p.paused(at(12, 0)))
        now = at(12, 0)
        KhoaRun.finish(ctx)
        assertFalse(p.paused(now)); assertTrue("chuông trong lúc nghỉ không tính là lỡ", p.paused(at(11, 0)))
        assertNull(KhoaRun.state.value)
    }

    @Test fun multiDayHoldsToTheLastDay() = runBlocking {
        days = 3; ready()
        KhoaRun.start(ctx, k, 0, Run.TAY)
        assertTrue(Prefs(ctx).held(at(23, 0, 2))); assertFalse(Prefs(ctx).held(at(0, 0, 3)))
        // Sang hôm sau: buổi cũ tự đóng, chuông vẫn nghỉ, mở ra là đúng ngày 2.
        now = at(6, 0, 1)
        KhoaRun.tick(ctx)
        assertNull(KhoaRun.state.value)
        assertTrue(KhoaRun.active(ctx))
        assertEquals(1, KhoaRun.suggest(ctx, k))
    }

    @Test fun nothingLeaksIntoBackup() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY)
        val text = Backup.snapshot(ctx).toString()
        for (s in names + listOf("Khóa kín của máy chủ giả", "khoa-thu", "holdFrom", "holdUntil") + ids) assertFalse(s, s in text)
    }

    // ───────── Chạy trong ngày ─────────

    @Test fun byHandWaitsAutoPlays() = runBlocking {
        ready()
        KhoaRun.start(ctx, k, 0, Run.TAY)
        now = at(9, 0); KhoaRun.tick(ctx)
        assertEquals(St.DUE, KhoaRun.state.value!!.st); assertTrue(player.log.isEmpty())
        KhoaRun.play(ctx); assertEquals("play ${ids[0]} 0", player.log.last())
        player.at = 60_000; KhoaRun.pause(ctx); assertEquals(60_000, KhoaRun.state.value!!.pos)
        KhoaRun.play(ctx); assertEquals("play ${ids[0]} 60000", player.log.last())
        KhoaRun.mode(ctx, Run.DONG)
        KhoaRun.next(ctx)
        // Bản 1.6b, mục AC: hết bài thì giữ bài đó 5 phút.
        assertEquals(St.DONE, st.st); assertEquals(0, st.i)
        now = at(10, 0) + 500; KhoaRun.tick(ctx)
        assertEquals("play ${ids[1]} 0", player.log.last())
        KhoaRun.next(ctx)
        now = at(11, 10); KhoaRun.tick(ctx)
        assertEquals("trễ thì không tự phát", St.LATE, st.st); assertEquals(2, st.i)
        assertNotNull(KhoaRun.skip(ctx))
        assertEquals(St.END, st.st)
    }

    private val st get() = KhoaRun.state.value!!
    private fun go(h: Int, m: Int, s: Int = 0) { now = at(h, m) + s * 1000; KhoaRun.tick(ctx) }
    private fun alarm(want: Long): Long? = org.robolectric.Shadows.shadowOf(ctx.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms.firstOrNull { it.triggerAtTime == want }?.triggerAtTime
    private fun alarm(): Long? = org.robolectric.Shadows.shadowOf(ctx.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms
        .firstOrNull { a -> org.robolectric.Shadows.shadowOf(a.operation).savedIntent.component?.className == KhoaAlarm::class.java.name }?.triggerAtTime

    /** Mục AC: chưa phát gì thì hiện bài gần giờ nhất, cách đều thì lấy bài sau (9:00 và 10:00 đổi ở 9:30). */
    @Test fun showsNearestTrack() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY)
        go(9, 29, 59); assertEquals(0, st.i); assertEquals(St.DUE, st.st)
        go(9, 30); assertEquals(1, st.i); assertEquals(St.WAIT, st.st); assertEquals(0, st.prev)
        // App đóng lâu, bỏ lỡ nhiều bài liền.
        go(10, 50); assertEquals(2, st.i)
        KhoaRun.playPrev(ctx); assertEquals("bài trước chưa phát vẫn phát được", "play ${ids[1]} 0", player.log.last())
        KhoaRun.next(ctx); go(10, 57); assertEquals("phát xong thì về bài đang chờ", 2, st.i)
    }

    @Test fun holdsFinishedTrack() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx)
        now = at(9, 30); KhoaRun.next(ctx); assertEquals(St.DONE, st.st)
        go(9, 34, 59); assertEquals(0, st.i)
        // Tắt app giữa lúc giữ bài rồi mở lại.
        KhoaRun.forget(); KhoaRun.restore(ctx); assertEquals(St.DONE, st.st)
        KhoaRun.play(ctx); assertEquals("play ${ids[0]} 0", player.log.last())
        now = at(9, 40); KhoaRun.next(ctx)
        // Kéo thanh nhạc thì tính lại 5 phút, và phát từ chỗ kéo.
        go(9, 44); KhoaRun.seek(ctx, 90_000); go(9, 48); assertEquals(0, st.i)
        go(9, 49); assertEquals(1, st.i); assertEquals(St.WAIT, st.st); assertEquals(0L, st.prevPos)
        KhoaRun.playPrev(ctx); now = at(9, 57); KhoaRun.next(ctx)
        go(9, 57, 59); assertEquals(0, st.i); go(9, 58); assertEquals("bài kế sắp tới thì chuyển sớm hơn", 1, st.i)
        // Bài cuối trong ngày.
        go(10, 58); KhoaRun.play(ctx); now = at(10, 59); KhoaRun.next(ctx); assertEquals(St.DONE, st.st)
        go(11, 4); assertEquals(St.END, st.st)
        KhoaRun.playPrev(ctx); assertEquals("play ${ids[2]} 0", player.log.last())
    }

    @Test fun nextAlreadyDueShowsAtOnce() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx)
        now = at(10, 3); KhoaRun.next(ctx)
        assertEquals(1, st.i); assertEquals(St.DUE, st.st)
        // Tự động: bài trước lấn giờ thì phát tiếp ngay, trễ quá 10 phút thì chờ bấm.
        KhoaRun.mode(ctx, Run.DONG); KhoaRun.play(ctx)
        now = at(11, 5); KhoaRun.next(ctx); assertEquals("play ${ids[2]} 0", player.log.last())
    }

    /** Lỗi của bản 1.6a: lỡ một bài tự động thì các bài sau không hẹn giờ nữa. */
    @Test fun missedAutoTrackStillArmsNext() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.DONG)
        assertEquals(at(9, 0), alarm())
        go(9, 10); assertEquals(St.LATE, st.st); assertEquals(at(10, 0), alarm())
        go(10, 0); assertEquals("play ${ids[1]} 0", player.log.last())
        KhoaRun.next(ctx); assertEquals(St.DONE, st.st); assertEquals(at(10, 58), alarm())
    }

    /** D14 (1.6d): để Tự bấm, đang tạm dừng mà tới giờ bài kế thì hiện bài kế và chờ bấm, không tự phát; bài cũ giữ chỗ dừng. */
    @Test fun byHandPausedMovesOnAtNextTime() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx)
        // Bài đang phát lấn giờ thì không bị ngắt.
        go(10, 1); assertEquals(St.PLAY, st.st)
        // Tạm dừng khi đã quá giờ bài kế: giữ lại 5 phút rồi mới chuyển.
        player.at = 60_000; KhoaRun.pause(ctx)
        go(10, 5); assertEquals(0, st.i); assertEquals(St.PAUSE, st.st)
        val n = player.log.count { it.startsWith("play") }
        go(10, 6); assertEquals(1, st.i); assertEquals(St.DUE, st.st); assertEquals(n, player.log.count { it.startsWith("play") })
        KhoaRun.playPrev(ctx); assertEquals("play ${ids[0]} 60000", player.log.last())
        // Đang chờ loa cũng vậy.
        KhoaRun.finish(ctx)
        now = at(8, 50); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx); player.at = 30_000; KhoaRun.pause(ctx, lost = true)
        go(9, 59); assertEquals(St.LOST, st.st)
        go(10, 0); assertEquals(1, st.i); assertEquals(St.DUE, st.st); assertEquals(30_000L, st.prevPos)
    }

    // ───────── Bản 2.0: cuộc gọi, mất loa, app bị tắt (Mẫu 119.6 tới 119.8) ─────────

    private fun plays() = player.log.count { it.startsWith("play") }

    @Test fun callPausesThenResumes() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx)
        player.at = 60_000; player.call = true; KhoaRun.pause(ctx, call = true)
        assertEquals(St.CALL, st.st); assertEquals(60_000, st.pos); assertEquals("pause", player.log.last())
        assertTrue(hintText(st, now, true)!!.contains("Hết cuộc gọi tự phát tiếp"))
        go(9, 20); assertEquals(St.CALL, st.st)
        player.call = false; KhoaRun.callEnded(ctx)
        assertEquals("play ${ids[0]} 60000", player.log.last()); assertEquals(St.PLAY, st.st)
        // Tự bấm Tạm dừng thì hết cuộc gọi cũng đứng yên.
        KhoaRun.pause(ctx); val n = plays(); KhoaRun.callEnded(ctx); KhoaRun.speakerBack(ctx); assertEquals(n, plays()); assertEquals(St.PAUSE, st.st)
        // Đang chờ hết cuộc gọi mà bấm Tạm dừng: không tự phát nữa.
        KhoaRun.play(ctx); player.call = true; KhoaRun.pause(ctx, call = true); KhoaRun.pause(ctx); assertEquals(St.PAUSE, st.st)
        player.call = false; val m = plays(); KhoaRun.callEnded(ctx); assertEquals(m, plays())
    }

    @Test fun longCallAutoPlaysNext() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.DONG); go(9, 0); player.at = 60_000
        player.call = true; now = at(9, 20); KhoaRun.pause(ctx, call = true)
        assertEquals("trong cuộc gọi vẫn hẹn bài kế", at(10, 0), alarm(at(10, 0)))
        val n = plays(); go(10, 0); assertEquals("đang gọi thì không phát", n, plays()); assertEquals(1, st.i); assertEquals(St.CALL, st.st)
        player.call = false; now = at(10, 7); KhoaRun.callEnded(ctx)
        assertEquals("play ${ids[1]} 0", player.log.last()); assertEquals(60_000L, st.prevPos)
        // Máy ngủ cả cuộc gọi, không nhịp nào chạy: hết cuộc gọi vẫn chọn đúng bài đã tới giờ.
        player.at = 5_000; KhoaRun.pause(ctx, call = true); now = at(10, 59); KhoaRun.callEnded(ctx)
        assertEquals("play ${ids[2]} 0", player.log.last())
    }

    @Test fun longCallByHandWaits() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx); player.at = 844_000
        player.call = true; now = at(9, 40); KhoaRun.pause(ctx, call = true)
        val n = plays(); go(10, 3); player.call = false; KhoaRun.callEnded(ctx)
        assertEquals(1, st.i); assertEquals(St.DUE, st.st); assertTrue(st.called); assertEquals(n, plays())
        assertTrue(hintText(st, now, true)!!.startsWith("Cuộc gọi kéo qua giờ"))
        KhoaRun.playPrev(ctx); assertEquals("play ${ids[0]} 844000", player.log.last()); assertFalse(st.called)
    }

    @Test fun startDuringCallWaits() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.DONG); player.call = true
        go(9, 0); assertEquals(St.CALL, st.st); assertEquals(0, plays())
        player.call = false; now = at(9, 4); KhoaRun.callEnded(ctx); assertEquals("play ${ids[0]} 0", player.log.last())
        // Bấm phát thêm lần nữa trong lúc gọi thì vẫn phát.
        player.at = 9_000; player.call = true; KhoaRun.pause(ctx, call = true); KhoaRun.play(ctx); assertEquals("play ${ids[0]} 9000", player.log.last()); assertEquals(St.PLAY, st.st)
    }

    @Test fun speakerBackResumes() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.DONG); go(9, 0); player.at = 30_000
        KhoaRun.pause(ctx, lost = true); assertEquals(St.LOST, st.st)
        KhoaRun.callEnded(ctx); assertEquals(St.LOST, st.st)
        KhoaRun.speakerBack(ctx); assertEquals("play ${ids[0]} 30000", player.log.last())
        // Mất loa qua giờ bài kế: không tự kêu bằng loa điện thoại, loa về thì phát bài kế.
        player.at = 40_000; KhoaRun.pause(ctx, lost = true); val n = plays()
        go(10, 0); assertEquals(1, st.i); assertEquals(St.LOST, st.st); assertEquals(n, plays())
        KhoaRun.speakerBack(ctx); assertEquals("play ${ids[1]} 0", player.log.last())
        // Bấm Phát bằng loa điện thoại.
        player.at = 7_000; KhoaRun.pause(ctx, lost = true); KhoaRun.play(ctx); assertEquals("play ${ids[1]} 7000", player.log.last())
    }

    @Test fun killedMidTrackResumes() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx)
        player.at = 100_000; now += 6_000; KhoaRun.beat(ctx)
        player.at = 101_000; now += 1_000; KhoaRun.beat(ctx)
        assertNotNull("luôn có báo thức canh khi đang phát", alarm())
        KhoaRun.forget(); now += 50_000
        assertTrue(KhoaRun.revive(ctx)); assertEquals("play ${ids[0]} 97000", player.log.last()); assertEquals(St.PLAY, st.st)
        // Mở lại app sau quá 10 phút, hay sau khi khởi động lại máy: có sẵn chỗ đang phát dở, chờ bấm.
        KhoaRun.forget(); now += 11 * 60_000; val n = plays(); assertFalse(KhoaRun.revive(ctx)); assertEquals(St.PAUSE, st.st); assertEquals(97_000, st.pos); assertEquals(n, plays())
        // Người dùng tự tạm dừng rồi app bị tắt: không tự phát.
        KhoaRun.play(ctx); KhoaRun.pause(ctx); KhoaRun.forget(); assertFalse(KhoaRun.revive(ctx))
        assertNull("tạm dừng thì thôi canh", alarm())
    }

    @Test fun notificationWords() {
        val r = Run("x", 0, 1, 0, Run.DONG, listOf(Muc(540, "a"), Muc(600, "b")))
        val t = St.entries.associateWith { KhoaService.notifTitle(r.copy(st = it)) }
        assertEquals("Đang phát", t[St.PLAY]); assertEquals("Bài kế lúc 09:00", t[St.WAIT]); assertEquals("Bài kế lúc 10:00", t[St.DONE])
        assertTrue(t[St.CALL]!!.contains("cuộc gọi")); assertTrue(t[St.LOST]!!.contains("Mất loa"))
    }

    // ───────── Bản 2.0: hỏi trước khi tải (Mẫu 119.1 tới 119.3) ─────────

    @Test fun laterMeansNoSilentDownload() = runBlocking {
        on()
        assertFalse("chưa hỏi thì chưa tự tải", KhoaFile.auto(ctx, k))
        KhoaFile.choose(ctx, "khoa-thu", KhoaFile.LATER); assertFalse(KhoaFile.auto(ctx, k))
        KhoaFile.wait(ctx, k); assertTrue(KhoaFile.auto(ctx, k))
        // Lên từ bản cũ: đã có sẵn nhạc thì vẫn tự cập nhật như trước.
        KhoaFile.choose(ctx, "khoa-thu", KhoaFile.ASK); assertTrue(KhoaFile.fetch(ctx, k)); assertTrue(KhoaFile.auto(ctx, k))
    }

    @Test fun askSheetLaterThenDownload() {
        on()
        rule.setContent { ChuongTheme(1) { KhoaTheme { KhoaScreen(Khoa.Door.IN) {} } } }
        wait("Tải bằng 4G?"); rule.onNodeWithText("Để sau").tap()
        rule.waitMain { KhoaFile.choice(ctx, "khoa-thu") == KhoaFile.LATER && !sees("Tải bằng 4G?") }
        wait("Chưa tải 3 bài, 586 KB"); assertFalse(calls.any { it.startsWith("GET bai/") })
        // Vẫn xem, sửa lịch được. Mất mạng giữa chừng thì báo và cho thử lại.
        cut = 1; rule.onNodeWithText("Tải về").tap(); wait("Tải luôn bằng 4G"); rule.onNodeWithText("Tải luôn bằng 4G").tap()
        wait("Chưa tải xong, còn 3 bài")
        rule.onNodeWithText("Thử lại").tap(); wait("Tải luôn bằng 4G"); rule.onNodeWithText("Tải luôn bằng 4G").tap()
        rule.waitMain { KhoaFile.missing(ctx, k).isEmpty() }; rule.waitMain { !sees("Chưa tải") }
    }

    /** Mục AQ: tạm dừng qua giờ bài kế, để Tự bấm thì chuyển sang bài kế và chờ bấm, để Tự động thì phát bài kế. */
    @Test fun pausedPastNext() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx); player.at = 60_000; KhoaRun.pause(ctx)
        go(10, 1); assertEquals(1, st.i); assertEquals(St.DUE, st.st)
        KhoaRun.play(ctx); assertEquals("play ${ids[1]} 0", player.log.last()); assertEquals(60_000L, st.prevPos)
        player.at = 5_000; KhoaRun.pause(ctx); KhoaRun.mode(ctx, Run.DONG); assertEquals(at(10, 58), alarm())
        go(10, 58); assertEquals("play ${ids[2]} 0", player.log.last())
        player.at = 7_000; KhoaRun.pause(ctx); KhoaRun.playFromStart(ctx); assertEquals("play ${ids[2]} 0", player.log.last())
    }

    /** Mục AF: chưa phát thì kéo chỉ chọn chỗ; tới giờ tự động thì vẫn phát từ đầu. */
    @Test fun seekBeforePlaying() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY)
        KhoaRun.seek(ctx, 90_000); assertTrue(player.log.isEmpty()); assertEquals("Phát từ 1:30", hintText(st, now, true))
        KhoaRun.play(ctx); assertEquals("play ${ids[0]} 90000", player.log.last())
        KhoaRun.seek(ctx, 100_000); assertEquals("seek 100000", player.log.last())
        KhoaRun.finish(ctx)
        KhoaRun.start(ctx, k, 0, Run.DONG); KhoaRun.seek(ctx, 90_000); go(9, 0); assertEquals("play ${ids[0]} 0", player.log.last())
    }

    /** Mục AS, AE: bỏ qua và đổi bài đều hoàn tác được, đúng chỗ dừng. */
    @Test fun skipAndSwapUndo() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); go(9, 0); KhoaRun.play(ctx)
        assertNull("đang phát thì không bỏ qua", KhoaRun.skip(ctx))
        player.at = 42_000; KhoaRun.pause(ctx)
        val a = KhoaRun.skip(ctx)!!; assertEquals(1, st.i)
        KhoaRun.undo(ctx, a); assertEquals(0, st.i); assertEquals(42_000, st.pos); assertEquals(St.PAUSE, st.st)
        KhoaRun.play(ctx); player.at = 50_000
        val b = KhoaRun.swap(ctx, ids[2])!!; assertEquals("play ${ids[2]} 0", player.log.last()); assertEquals(540, st.cur!!.t); assertEquals(lens[2], st.ms)
        KhoaRun.undo(ctx, b); assertEquals("play ${ids[0]} 50000", player.log.last())
        assertEquals("lịch của khóa không đổi", ids[0], k.day(0)[0].b)
    }

    @Test fun editToday() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.DONG); go(9, 0)
        assertEquals(St.PLAY, st.st)
        // Đang phát: dời bài kế, thêm bài, bài đang phát không bị ngắt.
        KhoaRun.edit(ctx, listOf(st.items[0] to 0, st.items[1].copy(t = 660) to 1, st.items[2] to 2, Muc(570, ids[2]) to -1))
        assertEquals(listOf(540, 570, 658, 660), st.items.map { it.t }); assertEquals(St.PLAY, st.st); assertEquals(1, st.nxt)
        // Bài đang chờ dời về giờ đã qua thì không tự kêu.
        now = at(9, 20); KhoaRun.next(ctx); go(9, 28); val n = player.log.size
        KhoaRun.edit(ctx, st.items.mapIndexed { i, x -> (if (i == 1) x.copy(t = 565) else x) to i }); KhoaRun.tick(ctx)
        assertEquals(St.LATE, st.st); assertEquals(n, player.log.size)
        assertEquals("lịch của khóa không đổi", 600, k.day(0)[1].t)
    }

    /** Mục AA: bài đang tắt thì không có trong buổi. Buổi lưu từ bản 1.6a đọc được. */
    @Test fun offTrackAndOldSave() = runBlocking {
        ready(); Khoa.saveMine(ctx, k, listOf(k.day(0).with(1, k.day(0)[1].copy(off = true))))
        assertTrue(k.day(0)[1].off); assertNull("chỉ tắt bài thì không gửi gì", k.mine)
        KhoaRun.start(ctx, k, 0, Run.TAY); assertEquals(listOf(540, 658), st.items.map { it.t })
        KhoaRun.finish(ctx)
        Khoa.sp(ctx).edit().putString("run", """{"khoa":"khoa-thu","day":0,"days":1,"date":${LocalDate.now().toEpochDay()},"mode":0,"items":[{"t":540,"b":"${ids[0]}","m":1},{"t":600,"b":"${ids[1]}"}],"i":0,"st":"PLAY","pos":5000,"ms":0}""").commit()
        KhoaRun.forget(); KhoaRun.restore(ctx)
        assertEquals(St.PAUSE, st.st); assertEquals(5000, st.pos); assertEquals(lens[0], st.ms); assertEquals(1, st.nxt)
    }

    // ───────── Thời khóa biểu (mục AX) ─────────

    @Test fun timetables() = runBlocking {
        more["t0001"] = JSONObject().put("name", "Bắt đầu 8:30").put("lich", JSONArray().put(JSONArray(lich.replace("09:00", "08:30"))))
        on()
        assertEquals(listOf("Bắt đầu 9:00", "Bắt đầu 8:30"), k.tkb.map { it.title })
        // Sửa cái này, cái kia không đổi.
        Khoa.pick(ctx, k, "t0001"); Khoa.saveMine(ctx, k, listOf(Lich.shift(k.day(0), 5))); Khoa.push(ctx)
        assertEquals(515, k.day(0)[0].t); assertNotNull(own["t0001"]); assertNull(mine)
        Khoa.pick(ctx, k, Khoa.FIRST); assertEquals(540, k.day(0)[0].t)
        // Tự thêm: chọn luôn, buổi chiều giữ nguyên, còn sau khi hỏi lại máy chủ, mất mạng vẫn có.
        val id = Khoa.addTkb(ctx, k, "Của tôi", Lich.startAt(k.use, 525)); assertEquals("Của tôi", k.cur.title); assertEquals(525, k.day(0)[0].t)
        Khoa.push(ctx); Khoa.hello(ctx); assertTrue(k.cur.own); assertEquals(3, k.tkb.size)
        Khoa.dropTkb(ctx, k, id); Khoa.push(ctx); assertEquals(2, k.tkb.size); assertFalse(id in own)
        // Cái đang chọn bị máy chủ xóa: về cái đầu tiên, báo đúng một lần.
        Khoa.pick(ctx, k, "t0001"); more.clear(); Khoa.hello(ctx)
        assertEquals(540, k.day(0)[0].t); assertTrue(Khoa.lost(ctx, k)); assertFalse(Khoa.lost(ctx, k))
    }

    @Test fun rebootKeepsPlace() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); now = at(9, 1); KhoaRun.tick(ctx); KhoaRun.play(ctx)
        player.at = 90_000; KhoaRun.pause(ctx); KhoaRun.play(ctx)
        KhoaRun.forget()
        val r = KhoaRun.restore(ctx)!!
        assertEquals(St.PAUSE, r.st); assertEquals(90_000, r.pos)
    }

    @Test fun startLateSkipsPassed() = runBlocking {
        ready(); now = at(10, 30)
        KhoaRun.start(ctx, k, 0, Run.DONG)
        assertEquals("cách đều thì lấy bài sau: 10:58 gần 10:30 hơn 10:00", 2, st.i); assertEquals(St.WAIT, KhoaRun.state.value!!.st)
    }

    @Test fun revokedWhilePlayingFinishesTrack() = runBlocking {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); now = at(9, 0); KhoaRun.tick(ctx); KhoaRun.play(ctx)
        granted = false; active = false
        assertTrue(Khoa.hello(ctx))
        assertEquals(St.PLAY, KhoaRun.state.value!!.st)
        assertTrue("bài đang phát chưa bị xóa", KhoaFile.playable(ctx, ids[0])); assertFalse(KhoaFile.playable(ctx, ids[2]))
        KhoaRun.next(ctx, ended = true)
        assertNull(KhoaRun.state.value)
        assertFalse(KhoaFile.playable(ctx, ids[0]))
        assertFalse("chuông chạy lại", Prefs(ctx).held(now))
    }

    // ───────── Lịch riêng ─────────

    @Test fun ownScheduleSurvivesNewDefault() = runBlocking {
        on()
        Khoa.saveMine(ctx, k, listOf(Lich.shift(k.day(0), 30).mapIndexed { i, x -> x.copy(off = i == 0) }))
        // Chưa gửi được mà hỏi lại quyền: bản trên máy không bị đè.
        assertEquals(9 * 60 + 30, k.day(0)[0].t); assertTrue(k.day(0)[0].off)
        Khoa.push(ctx)
        assertEquals("09:30", mine!!.getJSONArray(0).getJSONObject(0).getString("t"))
        ver = 2; Khoa.hello(ctx)
        assertEquals(9 * 60 + 30, k.day(0)[0].t); assertTrue(Khoa.newer(ctx, k))
        Khoa.resetMine(ctx, k); Khoa.push(ctx)
        assertNull(mine); assertEquals(9 * 60, k.day(0)[0].t); assertFalse(k.day(0)[0].off); assertFalse(Khoa.newer(ctx, k))
    }

    @Test fun editTools() {
        val l = listOf(Muc(540, "a"), Muc(600, "b"), Muc(658, "c"))
        val ms: (String) -> Long = { if (it == "a") 65 * 60_000L else 60_000L }
        assertEquals(5, Lich.overlap(l, 1, ms))
        assertEquals("bài trước đang tắt thì không chồng", 0, Lich.overlap(l.with(0, l[0].copy(off = true)), 1, ms))
        assertEquals(669, Lich.suggest(l, "a", ms).t)
        // Dời giờ bắt đầu: bài từ 12:00 trở đi giữ nguyên.
        assertEquals(listOf(listOf(525, 585, 643, 870)), Lich.startAt(listOf(l + Muc(870, "d")), 525).map { d -> d.map { it.t } })
    }

    // ───────── Màn hình ─────────

    @Test fun holdingTitle() {
        rule.setContent { ChuongTheme(1) { KhoaHost { SettingsScreen({}, 0, {}, {}) } } }
        fun hold(ms: Long) {
            rule.onNodeWithText("Cài đặt").performTouchInput { down(center) }
            rule.mainClock.advanceTimeBy(ms)
            rule.onNodeWithText("Cài đặt").performTouchInput { up() }
        }
        hold(9_000)
        rule.waitMain { "POST hello" in calls }
        repeat(5) { rule.waitForIdle(); Thread.sleep(40) }
        rule.onNodeWithText("Kích hoạt").assertDoesNotExist()
        granted = true
        hold(3_000)
        repeat(5) { rule.waitForIdle(); Thread.sleep(40) }
        rule.onNodeWithText("Mã kích hoạt").assertDoesNotExist()
        hold(7_300)
        rule.waitMain { rule.onAllNodesWithText("Mã kích hoạt").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Mã kích hoạt").performTextInput("482915")
        rule.onAllNodesWithText("Kích hoạt")[1].tap()
        // 1.6c, B14: máy chủ chưa đặt mật khẩu vào thì tự đặt, gõ lệch hai lần thì không cho qua.
        wait("Đặt mật khẩu vào")
        rule.onNodeWithContentDescription("Mật khẩu, từ 4 ký tự").performTextInput("Metta10")
        rule.onNodeWithContentDescription("Nhập lại").performTextInput("metta11")
        rule.onNodeWithText("Lưu và vào").tap(); wait("Hai lần nhập chưa giống nhau.")
        rule.onNodeWithContentDescription("Nhập lại").performTextReplacement("metta10")
        rule.onNodeWithText("Lưu và vào").tap()
        // Bản 2.0: vào khóa mà chưa có nhạc thì hỏi, không tự tải. Máy thử đang dùng mạng tính tiền.
        wait("Tải bằng 4G?"); assertTrue(sees("Đợi có Wi-Fi rồi tự tải")); assertFalse(calls.any { it.startsWith("GET bai/") })
        rule.onNodeWithText("Tải luôn bằng 4G").tap()
        rule.waitMain { KhoaFile.missing(ctx, k).isEmpty() }; rule.waitMain { !sees("Đang tải") }
        rule.onNodeWithText("Bắt đầu khóa thiền").tap()
        wait("Đến giờ app tự phát"); assertFalse(Prefs(ctx).held(now))
        rule.onNodeWithText("Bắt đầu").tap()
        wait("Chưa đến giờ")
        assertTrue(Prefs(ctx).held(now))
        assertTrue(runBlocking { Khoa.checkVao(ctx, "METTA10") }); assertFalse(runBlocking { Khoa.checkVao(ctx, "metta11") })
        rule.waitMain { "PUT vao" in calls }
    }

    private fun sees(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(t: String) = rule.waitMain { sees(t) }

    /** Mục Z: đang chạy thì mở app là vào thẳng, không nút thoát, không hỏi mật khẩu; kết thúc hay sang ngày thì về màn thường. */
    @Test fun runningCourseOpensStraight() {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY); KhoaRun.forget()
        rule.setContent { ChuongTheme(1) { KhoaHost { androidx.compose.material3.Text("man thuong") } } }
        wait("Chưa đến giờ")
        rule.onNodeWithContentDescription("Thoát").assertDoesNotExist(); assertFalse(sees("Kết thúc khóa"))
        rule.onNodeWithText("man thuong").assertDoesNotExist()
        rule.onNodeWithContentDescription("Tùy chọn của khóa").tap()
        wait("Bỏ qua bài này"); assertTrue(sees("Đang để Tự bấm"))
        rule.onNodeWithText("Kết thúc khóa").tap()
        wait("Kết thúc khóa?"); rule.onNodeWithText("Kết thúc").tap()
        rule.waitMain { sees("man thuong") }
        assertNull(KhoaRun.state.value); assertFalse(Prefs(ctx).held(now))
        // Bắt đầu lại rồi sang hôm sau.
        KhoaRun.start(ctx, k, 0, Run.TAY); wait("Chưa đến giờ")
        now = at(0, 0, 1); KhoaRun.tick(ctx)
        rule.waitMain { sees("man thuong") }
    }

    /** Mục AV, AR, AQ: chữ và nút phụ theo từng trạng thái, mỗi lúc nhiều nhất một nút phụ. */
    @Test fun runScreenButtons() {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY)
        rule.setContent { ChuongTheme(1) { KhoaHost { } } }
        // Đồng hồ của màn chạy theo giờ giả của test.
        fun tick(h: Int, m: Int) { now = at(h, m); rule.mainClock.advanceTimeBy(600) }
        val aux = { rule.onAllNodesWithTag("nut-phu").fetchSemanticsNodes().size }
        wait("Chưa đến giờ"); assertTrue(sees("D01_0.mp3")); assertEquals(0, aux())
        tick(9, 0); wait("Đến giờ, bấm để phát")
        rule.onNodeWithContentDescription("Phát").tap()
        rule.waitMain { !sees("Đến giờ, bấm") }; assertEquals(0, aux())
        player.at = 60_000; tick(9, 1)
        val slide = { f: Float -> rule.onNodeWithContentDescription("Kéo để tới chỗ cần phát").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(f) } }
        rule.waitMain { sees("1:00") }
        slide(.5f); wait("Về chỗ cũ 1:00"); assertEquals(1, aux())
        slide(.8f); rule.waitForIdle(); assertTrue(sees("Về chỗ cũ 1:00"))
        rule.onNodeWithText("Về chỗ cũ 1:00").tap(); assertEquals("seek 60000", player.log.last())
        rule.onNodeWithContentDescription("Tạm dừng").tap(); wait("Phát từ đầu"); assertEquals(1, aux())
        tick(9, 56); wait("Phát luôn bài tiếp theo"); assertEquals(1, aux()); assertTrue(sees("Sắp đến"))
        // D14: tới giờ bài kế thì hiện bài kế, chờ bấm.
        tick(10, 1); wait("Đến giờ, bấm để phát"); assertTrue(sees("Bài giữa"))
        // Danh sách bài: chọn rồi bấm nút mới đổi.
        rule.onNodeWithContentDescription("Danh sách bài").tap(); wait("Thay bằng bài này")
        rule.onNodeWithText("Bài cuối").tap(); assertEquals(ids[1], st.cur!!.b)
        rule.onNodeWithText("Thay bằng bài này").tap(); rule.waitMain { st.cur!!.b == ids[2] }
        wait("Hoàn tác")
    }

    /** Mục AU: để Tự bấm thì giữ màn hình sáng, Tự động thì không. */
    @Test fun screenStaysOnByHand() {
        ready(); KhoaRun.start(ctx, k, 0, Run.TAY)
        var view: android.view.View? = null
        rule.setContent { view = androidx.compose.ui.platform.LocalView.current; ChuongTheme(1) { KhoaHost { } } }
        rule.waitMain { view!!.keepScreenOn }
        KhoaRun.mode(ctx, Run.DONG); rule.waitMain { !view!!.keepScreenOn }
        KhoaRun.mode(ctx, Run.TAY); rule.waitMain { view!!.keepScreenOn }
        KhoaRun.finish(ctx); rule.waitMain { !view!!.keepScreenOn }
    }

    /** Mục AA, AX: lịch của khóa. Sửa, tắt, xóa có hoàn tác; thêm thời khóa biểu; thiếu file thì chưa bắt đầu được. */
    @Test fun scheduleScreen() {
        ready()
        rule.setContent { ChuongTheme(1) { KhoaTheme { KhoaScreen(Khoa.Door.IN) {} } } }
        wait("Bắt đầu 9:00"); wait("Bài mở đầu")
        rule.onNodeWithTag("bai-1").tap(); wait("Sửa chuông")
        rule.onNodeWithContentDescription("Muộn hơn 5 phút").tap(); rule.onNodeWithText("Lưu").tap()
        rule.waitMain { k.day(0)[1].t == 605 }
        wait("Đã đổi 10:05"); rule.onNodeWithText("Hoàn tác").tap()
        rule.waitMain { k.day(0)[1].t == 600 && k.mine == null }
        rule.onNodeWithTag("bai-2").tap(); wait("Xóa chuông"); rule.onNodeWithText("Xóa chuông").tap()
        rule.waitMain { k.day(0).size == 2 }
        rule.waitMain { sees("Hoàn tác") }; rule.onNodeWithText("Hoàn tác").tap(); rule.waitMain { k.day(0).size == 3 }
        rule.onNodeWithTag("tkb").tap(); wait("3 bài, từ 09:00 đến 10:59"); rule.onNodeWithText("Thêm thời khóa biểu").tap()
        wait("Chép từ Bắt đầu 9:00."); rule.onNodeWithContentDescription("Muộn hơn 15 phút").tap()
        wait("Đã có thời khóa biểu tên này"); rule.onNodeWithText("Tạo").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Muộn hơn 15 phút").tap(); rule.onNodeWithText("Tạo").tap()
        rule.waitMain { k.cur.title == "Bắt đầu 9:15" && k.day(0)[0].t == 555 }
        File(ctx.noBackupFilesDir, "kh/${ids[1]}.d").delete(); Khoa.changed()
        // Bản 2.0, Mẫu 119.1: thiếu nhạc thì bấm Bắt đầu mới báo và cho tải.
        wait("Chưa tải 1 bài"); rule.onNodeWithText("Bắt đầu khóa thiền").tap()
        wait("Tải xong mới bắt đầu được"); assertTrue(sees("Còn 1 bài, 195 KB của hôm nay chưa có trên máy."))
        rule.onNodeWithText("Tải luôn bằng 4G").tap(); rule.waitMain { KhoaFile.playable(ctx, ids[1]) }
        rule.waitMain { !sees("Chưa tải") && !sees("Đang tải") }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun shots(from: Int, to: Int, land: Boolean) {
        ready()
        val dir = (System.getProperty("shots.dir") ?: "build/shots") + "/khoa"
        val step = mutableIntStateOf(from)
        val day = LocalDate.now().toEpochDay()
        rule.setContent {
            val s = step.intValue
            androidx.compose.runtime.key(s) {
                ChuongTheme(if (s / 8 == 0) 1 else 2) {
                    val undo = rememberUndoState()
                    val run = when (s % 8) {
                        2 -> Run("khoa-thu", 0, 1, day, Run.TAY, k.day(0), 1, St.PLAY, 60_000, lens[1], from = at(10, 0))
                        3 -> Run("khoa-thu", 0, 1, day, Run.DONG, k.day(0), 0, St.WAIT, 0, lens[0])
                        4 -> Run("khoa-thu", 0, 1, day, Run.TAY, k.day(0), 1, St.PAUSE, 60_000, lens[1], from = at(10, 0))
                        5 -> Run("khoa-thu", 0, 1, day, Run.TAY, k.day(0), 1, St.DONE, lens[1], lens[1], light = true)
                        6 -> Run("khoa-thu", 0, 2, day, Run.TAY, k.day(0), 3, St.END)
                        else -> null
                    }
                    KhoaTheme(run) {
                        when (s % 8) {
                            0 -> ActivateView({}, {}, {})
                            1 -> LichView(k, 0, {}, undo, {}, {}) {}
                            7 -> androidx.compose.foundation.layout.Column { SheetBody("Sửa chuông") { }; ModeCards(0) {} }
                            else -> MainView(run!!, k, at(10, if (s % 8 == 4) 54 else 2), undo, {}, {}, {})
                        }
                    }
                }
            }
        }
        for (set in 0..2) for (i in listOf(0, 8).flatMap { b -> (from until to).map { b + it } }) {
            ThemeSet.set(ctx, set); step.intValue = i
            repeat(3) { rule.waitForIdle(); Thread.sleep(60) }
            captureScreenRoboImage("$dir/${if (land) "ngang-" else ""}${listOf("co-dien", "hien-dai", "bau-troi")[set]}-${if (i < 8) "sang" else "toi"}-${i % 8}.png")
        }
    }

    /** Mẫu 119: các màn mới của bản 2.0. */
    @OptIn(ExperimentalRoborazziApi::class)
    @Test fun shots20() {
        ready()
        val dir = (System.getProperty("shots.dir") ?: "build/shots") + "/khoa20"
        val step = mutableIntStateOf(0)
        val day = LocalDate.now().toEpochDay()
        val base = Run("khoa-thu", 0, 1, day, Run.TAY, k.day(0), 0, St.CALL, 844_000, lens[0])
        rule.setContent {
            val s = step.intValue
            androidx.compose.runtime.key(s) {
                ChuongTheme(1) {
                    val undo = rememberUndoState()
                    val run = when (s) { 0 -> base; 1 -> base.copy(i = 1, nxt = 2, st = St.DUE, called = true, prev = 0, prevPos = 844_000, pos = 0, ms = lens[1]); 2 -> base.copy(st = St.LOST); else -> null }
                    KhoaTheme(run) { if (run != null) MainView(run, k, at(9, 40), undo, {}, {}, {}) else LichView(k, 0, {}, undo, {}, null) {} }
                }
            }
        }
        for (i in 0..5) {
            if (i == 3) { File(ctx.noBackupFilesDir, "kh").deleteRecursively(); KhoaFile.choose(ctx, "khoa-thu", KhoaFile.LATER) }
            step.intValue = minOf(i, 3)
            if (i == 4) wait("Tải bằng 4G?")
            if (i == 5) { rule.onNodeWithText("Để sau").tap(); rule.waitMain { !sees("Tải bằng 4G?") }; rule.onNodeWithText("Bắt đầu khóa thiền").tap(); wait("Tải xong mới bắt đầu được") }
            repeat(3) { rule.waitForIdle(); Thread.sleep(80) }
            captureScreenRoboImage("$dir/$i.png")
        }
    }

    @Test fun shots() = shots(0, 7, false)
    @Test @Config(sdk = [34], qualifiers = "w800dp-h360dp-land-xxhdpi") fun shotsLandscape() = shots(2, 6, true)
}
