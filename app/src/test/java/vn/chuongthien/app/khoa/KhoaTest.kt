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
    }
    private val player = Fake()
    @Volatile private var now = 0L
    private fun at(h: Int, m: Int, day: Long = 0) = LocalDate.now().plusDays(day).atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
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
        KhoaRun.next(ctx, ended = true)
        assertEquals(St.WAIT, KhoaRun.state.value!!.st)
        now = at(10, 0) + 500; KhoaRun.tick(ctx)
        assertEquals("play ${ids[1]} 0", player.log.last())
        KhoaRun.next(ctx, ended = true)
        now = at(11, 10); KhoaRun.tick(ctx)
        assertEquals("trễ thì không tự phát", St.LATE, KhoaRun.state.value!!.st)
        KhoaRun.next(ctx)
        assertEquals(St.END, KhoaRun.state.value!!.st)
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
        assertEquals(2, KhoaRun.state.value!!.i); assertEquals(St.WAIT, KhoaRun.state.value!!.st)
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
        Khoa.saveMine(ctx, k, listOf(Lich.shift(k.day(0), 30).mapIndexed { i, x -> if (i == 0) x.copy(m = Run.DONG) else x }))
        // Chưa gửi được mà hỏi lại quyền: bản trên máy không bị đè.
        assertEquals(9 * 60 + 30, k.day(0)[0].t); assertEquals(Run.DONG, k.day(0)[0].m)
        Khoa.push(ctx)
        assertEquals("09:30", mine!!.getJSONArray(0).getJSONObject(0).getString("t"))
        ver = 2; Khoa.hello(ctx)
        assertEquals(9 * 60 + 30, k.day(0)[0].t); assertTrue(Khoa.newer(ctx, k))
        Khoa.resetMine(ctx, k); Khoa.push(ctx)
        assertNull(mine); assertEquals(9 * 60, k.day(0)[0].t); assertNull(k.day(0)[0].m); assertFalse(Khoa.newer(ctx, k))
    }

    @Test fun editTools() {
        val l = listOf(Muc(540, "a"), Muc(600, "b"), Muc(658, "c"))
        val ms: (String) -> Long = { if (it == "a") 65 * 60_000L else 60_000L }
        assertEquals(5, Lich.overlap(l, 1, ms))
        assertEquals(listOf(540, 605, 658), Lich.fit(l, 0, ms).map { it.t })
        assertEquals(listOf(545, 605, 663), Lich.move(l, 0, 5, true).list.map { it.t })
        val o = Lich.move(l, 0, 90, false); assertEquals(listOf("b", "a", "c"), o.list.map { it.b }); assertEquals(1, o.at)
        assertEquals(669, Lich.add(l, "a", ms).list.last().t)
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
        // Lần đầu: tải bài rồi tới màn chọn cách phát.
        rule.waitMain { rule.onAllNodesWithText("Tự động").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Tự bấm").tap()
        rule.waitMain { rule.onAllNodesWithText("Bắt đầu khóa thiền?").fetchSemanticsNodes().isNotEmpty() }
        assertFalse(Prefs(ctx).held(now))
        rule.onNodeWithText("Bắt đầu").tap()
        rule.waitMain { rule.onAllNodesWithText("Bài mở đầu").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(Prefs(ctx).held(now))
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test fun shots() {
        ready()
        val dir = (System.getProperty("shots.dir") ?: "build/shots") + "/khoa"
        val step = mutableIntStateOf(0)
        var name = ""
        rule.setContent {
            val s = step.intValue
            androidx.compose.runtime.key(s) {
                ChuongTheme(if (s / 6 % 2 == 0) 1 else 2) {
                    KhoaTheme {
                        when (s % 6) {
                            0 -> ActivateView({}, {}, {})
                            1 -> ChooseView(k, 0, {}, {}, {}, {})
                            2 -> MainView(Run("khoa-thu", 0, 1, LocalDate.now().toEpochDay(), Run.TAY, k.day(0), 1, St.PLAY, 60_000, lens[1]), k, at(10, 1), {}, {}, {}, {})
                            3 -> MainView(Run("khoa-thu", 0, 1, LocalDate.now().toEpochDay(), Run.DONG, k.day(0), 1, St.LATE), k, at(10, 12), {}, {}, {}, {})
                            4 -> ListView(k, 0, {}, null) {}
                            else -> SheetBody("Bài giữa") { }
                        }
                    }
                }
            }
        }
        for (set in 0..1) for (i in 0 until 12) {
            if (i % 6 == 5) continue
            ThemeSet.set(ctx, set); step.intValue = i
            name = "$dir/${if (set == 0) "co-dien" else "hien-dai"}-${if (i < 6) "sang" else "toi"}-${i % 6}.png"
            repeat(3) { rule.waitForIdle(); Thread.sleep(60) }
            captureScreenRoboImage(name)
        }
    }
}
