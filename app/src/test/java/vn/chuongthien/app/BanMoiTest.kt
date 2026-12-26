package vn.chuongthien.app

import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.room.Room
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.*
import vn.chuongthien.app.tuxa.BellLink
import vn.chuongthien.app.tuxa.Events
import vn.chuongthien.app.tuxa.Link
import vn.chuongthien.app.ui.Gate
import vn.chuongthien.app.ui.ThemeSet
import vn.chuongthien.app.ui.palette
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Collections
import java.util.TimeZone

/** Bản 1.6: bộ màu, dời giờ trong ngày, sửa theo phạm vi, kiểu ngày, mã PIN, tự kiểm tra và lệnh Xử lý nhanh từ Bell Remote. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BanMoiTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val db get() = AppDb.get(ctx)
    private val today get() = LocalDate.now()
    private lateinit var zone: TimeZone

    /** Đặt múi giờ sao cho lúc chạy test luôn là khoảng 10 giờ sáng: chuông "một tiếng nữa" không bao giờ rơi sang ngày mai. */
    @Before fun morning() {
        zone = TimeZone.getDefault()
        val utc = java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).hour
        val off = (10 - utc).let { if (it < -11) it + 24 else it }
        TimeZone.setDefault(TimeZone.getTimeZone("GMT%+03d:00".format(off)))
        Lang.set(ctx, Lang.VI)
        Pin.open.value = false
    }

    @After fun clean() = runBlocking {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
        Prefs(ctx).apply { holdFrom = 0; holdUntil = 0; pinHash = ""; askPassword = false }
        Pin.open.value = false
        TimeZone.setDefault(zone)
        drainCompose()
    }

    // ───────── Bộ màu ─────────

    private fun contrast(a: Color, b: Color): Float { val x = a.luminance(); val y = b.luminance(); return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f) }

    @Test fun textIsReadableInAllFourPalettes() {
        // 1.6d: thêm bộ Bầu trời, màu đổi theo giờ nên xét mỗi 15 phút, kể cả nền tối của màn chạy khóa.
        val fixed = listOf(ThemeSet.CLASSIC, ThemeSet.MODERN).flatMap { set -> listOf(false, true).map { "bộ $set, tối=$it" to palette(set, it) } }
        val sky = (0 until 1440 step 15).flatMap { m -> listOf("trời $m sáng" to vn.chuongthien.app.ui.softPal(m, false), "trời $m tối" to vn.chuongthien.app.ui.softPal(m, true), "trời $m đêm" to vn.chuongthien.app.ui.softNight(m)) }
        for ((name, p) in fixed + sky) {
            val pairs = mapOf(
                "chữ trên nền" to (p.ink to p.bg), "chữ trên khối" to (p.ink to p.surface), "chữ trên khối đậm" to (p.ink to p.surface2),
                "chữ phụ trên nền" to (p.ink2 to p.bg), "chữ phụ trên khối" to (p.ink2 to p.surface), "chữ phụ trên khối đậm" to (p.ink2 to p.surface2),
                "chữ mờ trên nền" to (p.ink3 to p.bg), "chữ mờ trên khối" to (p.ink3 to p.surface),
                "tiêu đề" to (p.title to p.bg), "nút chính" to (p.onPrimary to p.primary), "màu chính trên khối" to (p.primary to p.surface),
                "báo lỗi trên khối" to (p.danger to p.surface), "báo lỗi trên nền báo lỗi" to (p.danger to p.dangerBg), "tốt trên nền tốt" to (p.ok to p.okBg),
                "chuông kế tiếp" to (p.onNext to p.next), "vàng trên khối" to (p.gold to p.surface),
            )
            val low = pairs.mapValues { contrast(it.value.first, it.value.second) }.filterValues { it < 4.5f }
            assertTrue("$name: $low", low.isEmpty())
        }
    }

    /** Máy lên từ 1.5: vào bộ Cổ điển, giữ Sáng hay Tối đang dùng; đổi bộ màu không đụng tới dữ liệu. */
    @Test fun upgradeKeepsLightDarkAndDataUntouchedByTheme() = runBlocking {
        val p = Prefs(ctx)
        p.themeMode = 2
        assertEquals(ThemeSet.CLASSIC, p.themeSet)
        val before = Backup.pack(Backup.snapshot(ctx).apply { remove("prefs") })
        ThemeSet.set(ctx, ThemeSet.MODERN)
        assertEquals(2, p.themeMode)
        assertEquals(before, Backup.pack(Backup.snapshot(ctx).apply { remove("prefs") }))
        ThemeSet.set(ctx, ThemeSet.CLASSIC)
    }

    // ───────── Cơ sở dữ liệu 8 lên 9 ─────────

    @Test fun upgradeFromVersion8KeepsEverything() = runBlocking {
        val file = ctx.getDatabasePath("mig8.db").also { it.parentFile?.mkdirs(); it.delete() }
        // Dựng đúng bản 8: lấy câu tạo bảng của bản hiện tại rồi bỏ các cột thêm từ bản 9 và bản 10.
        val sql = db.openHelper.readableDatabase.query("SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'").use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0)) }
        }.map {
            it.replace(Regex(",\\s*`dayGroups`[^,)]*DEFAULT ''"), "")
                .replace(Regex(",\\s*`meta`[^,)]*DEFAULT ''"), "")
                .replace(Regex(",\\s*`bellId` INTEGER(?=,\\s*`handled`)"), "")
                .replace(Regex(",\\s*`handled`[^,)]*DEFAULT 0"), "")
        }
        assertTrue(sql.none { "dayGroups" in it || "handled" in it || "`meta`" in it })
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(file, null).use { d ->
            sql.sortedBy { !it.startsWith("CREATE TABLE") }.forEach { d.execSQL(it) }
            d.execSQL("INSERT INTO ringtone(id, name, uri, durationMs, builtIn, createdAt) VALUES (1, '3 tiếng', 'raw:bell_3', 1, 1, 0)")
            d.execSQL("INSERT INTO program(id, name, isCourse, dayCount, dayLabels, createdAt) VALUES (7, 'Khóa 10 ngày', 1, 12, '', 0)")
            d.execSQL("INSERT INTO bell(id, hour, minute, name, ringtoneId, enabled, programId, day) VALUES (3, 4, 0, 'Thức dậy', 1, 1, 7, 2)")
            d.execSQL("INSERT INTO history(id, bellName, scheduledAt, status, output, detail, at) VALUES (5, 'Thức dậy', 9, 'missed', '', 'Máy tắt nguồn', 9)")
            d.execSQL("PRAGMA user_version = 8")
        }
        val m = Room.databaseBuilder(ctx, AppDb::class.java, "mig8.db").addMigrations(*AppDb.migrations(ctx)).allowMainThreadQueries().build()
        val p = m.programs().all().single()
        assertEquals("Khóa 10 ngày", p.name); assertEquals(12, p.dayCount); assertEquals("", p.dayGroups); assertEquals("", p.meta)
        assertEquals("Thức dậy", m.bells().all().single().name)
        val h = m.history().get(5)!!
        assertFalse(h.handled); assertNull(h.bellId); assertEquals("Máy tắt nguồn", h.detail)
        m.close()
    }

    // ───────── Dời giờ ─────────

    private suspend fun day(vararg b: Pair<String, String>): List<Long> {
        val main = Plan.of(ctx, today).main
        db.bells().day(main.program.id, main.day).forEach { BellOps.direct(ctx, it, null) }
        b.forEach { (t, n) -> BellOps.direct(ctx, null, Bell(hour = t.substringBefore(':').toInt(), minute = t.substringAfter(':').toInt(), name = n, ringtoneId = 1, programId = main.program.id, day = main.day)) }
        return db.bells().day(main.program.id, main.day).map { it.id }
    }
    private suspend fun list(date: LocalDate = today) = Plan.bellsOn(ctx, date).map { "%d:%02d %s".format(it.first.hour, it.first.minute, it.first.name) }
    private fun at(h: Int, m: Int = 0) = today.atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test fun shiftRestOfDayOnlyTouchesToday() = runBlocking {
        day("8:00" to "Thiền", "11:00" to "Ăn trưa 11:00", "14:30" to "Thiền chung", "21:30" to "Tắt đèn")
        val p = DayShift.preview(ctx, 10, true, at(9))
        assertNull(p.error); assertEquals(3, p.items.size)
        val snap = DayShift.apply(ctx, p)
        assertEquals(listOf("8:00 Thiền", "11:10 Ăn trưa 11:10", "14:40 Thiền chung", "21:40 Tắt đèn"), list())
        assertEquals("ngày mai về giờ cũ", listOf("8:00 Thiền", "11:00 Ăn trưa 11:00", "14:30 Thiền chung", "21:30 Tắt đèn"), list(today.plusDays(1)))
        EditUndo.restore(ctx, snap)
        assertEquals(listOf("8:00 Thiền", "11:00 Ăn trưa 11:00", "14:30 Thiền chung", "21:30 Tắt đèn"), list())
    }

    @Test fun shiftRefusesMidnightPastAndClash() = runBlocking {
        day("10:00" to "A", "10:30" to "B", "23:30" to "C")
        assertNotNull("qua 0 giờ thì không dời", DayShift.preview(ctx, 45, true, at(9)).error)
        assertNotNull("rơi vào giờ đã qua", DayShift.preview(ctx, -30, false, at(9, 45)).error)
        assertNotNull("trùng phút với chuông khác", DayShift.preview(ctx, 30, false, at(9)).error)
        assertNull(DayShift.preview(ctx, 25, true, at(9)).error)
    }

    @Test fun shiftMovesEveryPart() {
        val ext = Ext(Ext.COMBO, listOf(Part(listOf(listOf(1L))), Part(listOf(listOf(2L)), timing = Part.START, sec = 9 * 3600 + 1800)))
        val b = Bell(id = 1, hour = 9, minute = 0, name = "Pháp thoại", ringtoneId = 1, programId = 1, parts = ext.toJson())
        val n = DayShift.move(b, 15, { 60_000L }, 0)!!
        assertEquals(9 to 15, n.hour to n.minute)
        assertEquals("phần sau dời theo", 9 * 3600 + 1800 + 900, Ext.parse(n.parts)!!.parts[1].sec)
        assertNull(DayShift.move(b.copy(hour = 23, minute = 50), 15, { 60_000L }, 0))
    }

    // ───────── Phạm vi sửa và kiểu ngày ─────────

    private suspend fun course(days: Int): Long {
        val id = db.programs().insert(Program(name = "Khóa thử $days", isCourse = true, dayCount = days))
        for (d in 0 until days) listOf(4 * 60 to "Thức dậy", 21 * 60 to "Nghỉ").forEach { (t, n) -> db.bells().insert(Bell(hour = t / 60, minute = t % 60, name = n, ringtoneId = 1, programId = id, day = d)) }
        return id
    }

    @Test fun threeScopesLeavePastDaysAlone() = runBlocking {
        val src = course(10)
        Courses.startNow(ctx, src, 4)
        val run = Plan.of(ctx, today).slots.first { it.day.program.runOf == src }.day.program
        val now = Plan.of(ctx, today).slots.first { it.day.program.id == run.id }.day.day
        suspend fun times(pid: Long) = db.bells().all().filter { it.programId == pid && it.name == "Thức dậy" }.sortedBy { it.day }.map { it.hour * 60 + it.minute }
        suspend fun mine() = db.bells().day(run.id, now).first { it.name == "Thức dậy" }

        BellScope.apply(ctx, mine(), mine().copy(minute = 5), BellScope.DAY)
        assertEquals("chỉ ngày này", 1, times(run.id).count { it == 245 })

        BellScope.apply(ctx, mine(), mine().copy(minute = 10), BellScope.REST)
        assertEquals("ngày sau vẫn giờ cũ nên không cùng chuông với ngày đã sửa riêng", 1, times(run.id).count { it == 250 })

        BellScope.apply(ctx, mine(), mine().copy(minute = 0), BellScope.DAY)
        BellScope.apply(ctx, mine(), mine().copy(minute = 15), BellScope.REST)
        val r = times(run.id)
        assertTrue("ngày đã qua giữ nguyên", r.take(now).all { it == 240 })
        assertTrue("từ hôm nay đến hết khóa", r.drop(now).all { it == 255 })
        assertTrue("mẫu khóa chưa đổi", times(src).all { it == 240 })

        BellScope.apply(ctx, mine(), mine().copy(minute = 0), BellScope.REST)
        BellScope.apply(ctx, mine(), mine().copy(minute = 20), BellScope.ALL)
        assertTrue("cả khóa sau", times(src).all { it == 260 })
        assertTrue(times(run.id).take(now).all { it == 240 })
    }

    @Test fun dayKindsForLongCourses() = runBlocking {
        for (n in listOf(10, 20, 45)) {
            val id = course(n)
            fun p() = runBlocking { db.programs().get(id)!! }
            fun bells() = runBlocking { db.bells().all().filter { it.programId == id } }
            assertEquals("khóa $n ngày đều nhau thì một dòng", 1, DayGroups.of(p(), bells()).size)
            BellOps.direct(ctx, null, Bell(hour = 5, minute = 0, name = "Pháp thoại sáng", ringtoneId = 1, programId = id, day = n - 1))
            assertEquals(listOf(n - 1, 1), DayGroups.of(p(), bells()).map { it.days.size })
            DayGroups.split(ctx, id, 2)
            val g = DayGroups.of(p(), bells())
            assertEquals("ngày tách đứng riêng dù chuông còn giống", listOf(n - 2, 1, 1), g.map { it.days.size })
            // Sửa kiểu ngày: mọi ngày cùng kiểu đổi, ngày tách giữ nguyên.
            val b = g[0].bells.first { it.name == "Thức dậy" }
            assertEquals(n - 2, BellScope.applyDays(ctx, b, b.copy(minute = 30), g[0].days).days)
            assertEquals(0, db.bells().day(id, 2).first { it.name == "Thức dậy" }.minute)
            assertTrue(g[0].days.all { d -> runBlocking { db.bells().day(id, d) }.first { it.name == "Thức dậy" }.minute == 30 })
            DayGroups.join(ctx, id, 2)
            assertEquals("", p().dayGroups)
        }
        assertEquals("1,4", DayGroups.inserted("1,3", 2)); assertEquals("1,2", DayGroups.deleted("1,3,2", 2).split(',').sorted().joinToString(",") { it })
    }

    // ───────── Mã PIN ─────────

    @Test fun pinAsksOnceAndOldPasswordStaysUntilPinIsSet() {
        val p = Prefs(ctx); val gate = Gate(ctx)
        var ran = 0
        // Máy đang khóa bằng mật khẩu cũ có chữ: vẫn hỏi mật khẩu đó, chưa hỏi PIN.
        Admin.set(ctx, "thien2024"); p.askPassword = true; p.locked = setOf(Act.PAUSE)
        assertFalse(Pin.on(ctx)); assertTrue(Admin.verify(ctx, "thien2024"))
        gate.require(Act.PAUSE, "x") { ran++ }
        assertNotNull(gate.pending); gate.clear()
        gate.require(Act.SOUND, "x") { ran++ }
        assertEquals("việc không tích thì không hỏi", 1, ran)
        // Đặt PIN: từ đó mọi việc sửa hỏi PIN một lần.
        assertFalse(Pin.valid("12a4")); assertFalse(Pin.valid("123")); assertTrue(Pin.valid("0123"))
        Pin.set(ctx, "0123")
        assertTrue(Pin.locked(ctx)); assertTrue(Pin.check(ctx, "0123")); assertFalse(Pin.check(ctx, "0124"))
        gate.require(Act.SOUND, "x") { ran++ }
        assertNotNull(gate.pending)
        Pin.open.value = true; gate.passed()
        gate.require(Act.PAUSE, "x") { ran++ }
        assertEquals(3, ran)
        Session.lock()
        assertTrue("app ra nền thì khóa lại", Pin.locked(ctx))
        p.askPassword = false
        assertFalse("tắt Chống bấm nhầm thì thôi hỏi", Pin.locked(ctx))
    }

    // ───────── Tự kiểm tra ─────────

    @Test fun selfCheckInTheMorningAndOnTheEve() = runBlocking {
        shadowOf(ctx).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(android.app.NotificationChannel(App.CH_WARN, "x", NotificationManager.IMPORTANCE_DEFAULT))
        Prefs(ctx).lastWarnDay = 0
        val nm = shadowOf(ctx.getSystemService(NotificationManager::class.java))
        val d = today
        Maint.selfCheck(ctx, LocalDateTime.of(d, java.time.LocalTime.of(6, 59)))
        assertEquals("trước 7 giờ thì chưa", 0L, Prefs(ctx).lastWarnDay)
        Maint.selfCheck(ctx, LocalDateTime.of(d, java.time.LocalTime.of(7, 0)))
        assertEquals("máy test thiếu quyền nên phải báo", d.toEpochDay(), Prefs(ctx).lastWarnDay)
        ctx.getSystemService(NotificationManager::class.java).cancelAll()
        Maint.selfCheck(ctx, LocalDateTime.of(d, java.time.LocalTime.of(15, 0)))
        assertEquals("mỗi ngày một lần", 0, nm.size())
        // Ngày mai có khóa bắt đầu: chiều nay kiểm thêm một lần.
        Courses.add(ctx, course(3), d.toEpochDay() + 1, false)
        Maint.selfCheck(ctx, LocalDateTime.of(d, java.time.LocalTime.of(14, 59)))
        assertEquals(0, nm.size())
        Maint.selfCheck(ctx, LocalDateTime.of(d, java.time.LocalTime.of(15, 0)))
        assertEquals(1, nm.size()); ctx.getSystemService(NotificationManager::class.java).cancelAll()
        Maint.selfCheck(ctx, LocalDateTime.of(d, java.time.LocalTime.of(20, 0)))
        assertEquals("chiều chỉ một lần", 0, nm.size())
    }

    // ───────── Lệnh từ Bell Remote ─────────

    private val results = Collections.synchronizedList(ArrayList<JSONObject>())
    private val events = Collections.synchronizedList(ArrayList<JSONObject>())
    @Volatile private var queue = JSONArray()
    @Volatile private var reply = "done"
    private var n = 0

    private fun <T> withServer(block: suspend () -> T): T {
        val s = FakeServer { req ->
            val body = runCatching { JSONObject(String(req.body, Charsets.UTF_8)) }.getOrDefault(JSONObject())
            val p = req.path.removePrefix("/v1/remote/")
            when {
                p == "bell/commands" && req.method == "GET" -> { val q = queue; queue = JSONArray(); FakeServer.Resp(200, JSONObject().put("items", q).toString()) }
                p.startsWith("bell/commands/") -> { results += body; FakeServer.Resp(200, JSONObject().put("state", reply).toString()) }
                p == "bell/events" -> { body.getJSONArray("items").let { a -> repeat(a.length()) { events += a.getJSONObject(it) } }; FakeServer.Resp(200, "{}") }
                else -> FakeServer.Resp(200, "{}")
            }
        }
        Link.api = s.base + "/v1/remote/"
        BellLink.Conf(ctx).apply { enabled = true; id = "0123456789abcdef"; key = "k".repeat(43) }
        try { return runBlocking { block() } } finally { s.stop(); Link.api = Cloud.API + "remote/" }
    }

    /** Gửi một lệnh và trả lại lời đáp của máy chuông. */
    private suspend fun send(type: String, body: JSONObject = JSONObject(), left: Long? = 15_000): JSONObject {
        results.clear()
        queue = JSONArray().put(JSONObject().put("id", "c${++n}").put("type", type).put("body", body).apply { left?.let { put("left", it) } })
        BellLink.quick(ctx)
        return results.single()
    }
    private fun JSONObject.err() = getJSONObject("result").optString("error")

    @Test fun remoteShiftSkipAndUndo() = withServer {
        val l = LocalDateTime.now()
        val a = l.plusHours(1); val b = l.plusHours(2)
        day("%d:%02d".format(a.hour, a.minute) to "A", "%d:%02d".format(b.hour, b.minute) to "B")
        val old = list()
        val at = Scheduler.computeNext(ctx)!!.at
        assertEquals("moved", send("shift", JSONObject().put("delta", 5).put("at", at - 60_000)).err())
        val r = send("shift", JSONObject().put("delta", 5).put("all", false).put("at", at))
        assertTrue(r.toString(), r.getBoolean("ok"))
        assertEquals(at + 5 * 60_000, Scheduler.computeNext(ctx)!!.at)
        assertEquals("trạng thái mới đi kèm lời đáp", at + 5 * 60_000, r.getJSONObject("result").getJSONObject("status").getJSONObject("next").getLong("at"))
        assertEquals(old, list(today.plusDays(1)))
        val undo = r.getJSONObject("result").getString("undo")
        assertTrue(send("undo", JSONObject().put("id", undo)).getBoolean("ok"))
        assertEquals(old, list())
        assertEquals("hoàn tác hai lần thì thôi", "gone", send("undo", JSONObject().put("id", undo)).err())

        val s = send("skip", JSONObject().put("at", at))
        assertEquals("A", s.getJSONObject("result").getString("name"))
        assertEquals("B", Scheduler.computeNext(ctx)!!.bell!!.name)
        assertEquals("ngày mai vẫn kêu", old, list(today.plusDays(1)))
        // Máy đã bị sửa thêm sau lệnh: không hoàn tác đè.
        val id = s.getJSONObject("result").getString("undo")
        db.programs().get(Seed.DEFAULT_ID)!!.let { db.programs().update(it.copy(name = it.name + " mới")) }
        assertEquals("changed", send("undo", JSONObject().put("id", id)).err())
    }

    private fun rang(): Intent? = shadowOf(ctx).nextStartedService

    @Test fun remoteRingAndRefusals() = withServer {
        while (rang() != null) Unit
        val r = send("ring", JSONObject().put("uri", "raw:bell_6"))
        assertTrue(r.getBoolean("ok"))
        assertNotNull("chuông phải kêu", rang())
        // Lệnh tới trễ hơn hạn: báo trễ, không kêu.
        assertEquals("late", send("ring", JSONObject().put("uri", "raw:bell_3"), left = -1).err())
        assertNull(rang())
        // Máy đang được giữ yên: không lệnh nào làm máy kêu.
        Prefs(ctx).apply { holdFrom = System.currentTimeMillis() - 1000; holdUntil = System.currentTimeMillis() + 3600_000 }
        assertEquals("held", send("ring", JSONObject().put("uri", "raw:bell_3")).err())
        assertFalse(send("test_bell", JSONObject().put("uri", "raw:bell_1")).getBoolean("ok"))
        send("resume")
        assertTrue("Bật lại chuông từ xa không gỡ được", Prefs(ctx).held(System.currentTimeMillis()))
        assertNull(rang())
        assertEquals("unsupported", send("lenh-chua-co").err())
    }

    @Test fun remoteMissedPinAndOldAdminCommand() = withServer {
        val now = System.currentTimeMillis()
        val id = db.history().insert(HistoryEntry(bellName = "Thiền chung", scheduledAt = now - 60_000, status = "missed", detail = "Máy tắt nguồn", bellId = 1))
        assertEquals(id, BellLink.status(ctx).getJSONArray("missed").getJSONObject(0).getLong("id"))
        assertTrue(send("missed", JSONObject().put("id", id).put("do", "skip")).getBoolean("ok"))
        assertFalse(BellLink.status(ctx).has("missed"))

        assertEquals("pin", send("pin", JSONObject().put("pin", "12")).err())
        assertEquals(true, send("pin", JSONObject().put("pin", "4321").put("on", true)).getBoolean("ok"))
        assertTrue(Pin.check(ctx, "4321")); assertTrue(Pin.on(ctx))
        send("pin", JSONObject().put("on", false)); assertFalse(Pin.on(ctx))

        // Bell Remote 1.5 còn gửi lệnh "admin".
        assertTrue(send("admin", JSONObject().put("password", "matkhau1").put("askPassword", true).put("locked", JSONArray().put("PAUSE")), left = null).getBoolean("ok"))
        assertTrue(Admin.verify(ctx, "matkhau1")); assertEquals(setOf(Act.PAUSE), Prefs(ctx).locked)
    }

    @Test fun eventsWaitForNetworkAndRespectSettings() = withServer {
        val c = BellLink.Conf(ctx); val now = System.currentTimeMillis()
        Events.flush(ctx); events.clear()
        c.wantSoon = false; c.wantRang = false
        Events.missed(ctx, now, "Thiền chung", "Máy tắt nguồn")
        Events.add(ctx, Events.SOON, now + 60_000); Events.add(ctx, Events.RANG, now)
        Events.battery(ctx, Maint.Battery(12, false)); Events.battery(ctx, Maint.Battery(11, false))
        val good = Link.api
        Link.api = "http://127.0.0.1:9/v1/remote/"
        assertFalse("mất mạng thì giữ lại", Events.flush(ctx))
        Link.api = good
        assertTrue(Events.flush(ctx))
        assertEquals("pin yếu báo một lần, mục đang tắt không báo", listOf("missed", "battery"), events.map { it.getString("type") })
        Events.flush(ctx)
        assertEquals(2, events.size)
        fun e(t: String, at: Long) = JSONObject().put("type", t).put("at", at)
        assertEquals(listOf("missed", "soon"), Events.fresh(listOf(e("missed", 0), e("soon", now - 1), e("soon", now + 9_000), e("rang", now - 2 * 3600_000L)), now).map { it.getString("type") })
    }
}
