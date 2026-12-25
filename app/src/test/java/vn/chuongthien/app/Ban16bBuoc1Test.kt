package vn.chuongthien.app

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.*
import vn.chuongthien.app.ui.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Bản 1.6b — Bước 1 (mục A, B, C, D, I, AN, K):
 * 8 mẫu có sẵn (418 chuông), màn Mẫu có sẵn + Tạo mẫu khóa gọn, dịch hai chiều & "Last day",
 * nhóm ngày (Doha theo ngày + chuông cuối khác giờ), gộp/tách ngày (Mẫu 32), tải nhạc đúng mẫu đang dùng,
 * nâng CSDL 9→10 và sao lưu schema 10.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Ban16bBuoc1Test {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)

    @After fun clean() {
        runBlocking {
            db.runs().all().forEach { Courses.delete(ctx, it) }
            db.programs().all().filter { it.id > 2L }.forEach { ProgramOps.delete(ctx, it) }
            // Khôi phục dayGroups mặc định của Khóa 10 ngày nếu test gộp/tách đã sửa.
            db.programs().get(2L)?.let { k ->
                val def = Presets.defaultDayGroups(k)
                if (k.dayGroups != def) db.programs().update(k.copy(dayGroups = def))
            }
            Plan.setDefault(ctx, Seed.DEFAULT_ID)
        }
        Lang.set(ctx, Lang.VI)
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    // ───────── Mục A: 8 mẫu có sẵn, 418 chuông, không trùng phút, không chồng giờ ─────────

    @Test fun catalogHas8Templates418BellsNoOverlapAndExactChantingEnd() = runBlocking {
        val cat = Presets.load(ctx)
        assertEquals(8, cat.templates.size)
        assertEquals(418, cat.templates.sumOf { it.bellCount })

        val installed = mutableListOf<Long>()
        try {
            val tonesAfter = HashMap<Long, Ringtone>()
            for (t in cat.templates) {
                val (pid, _) = Presets.install(ctx, t.id)
                installed += pid
                val p = db.programs().get(pid)!!
                val bells = db.bells().program(pid)
                assertEquals(t.days.size, p.dayCount)
                assertEquals(t.startIndex, p.startIndex)
                assertEquals(t.bellCount, bells.size)
                db.ringtones().all().forEach { tonesAfter[it.id] = it }
                val dur: (Long) -> Long = { id ->
                    val r = tonesAfter[id]
                    when {
                        r == null -> 0L
                        r.durationMs > 0 -> r.durationMs
                        r.uri == "raw:bell_1" -> 12_000L
                        r.uri == "raw:bell_3" -> 32_000L
                        r.uri == "raw:bell_6" -> 61_000L
                        r.uri == "raw:bell_9" -> 90_000L
                        else -> 0L
                    }
                }
                for (d in 0 until p.dayCount) {
                    val dayBells = bells.filter { it.day == d }.sortedBy { it.minuteOfDay }
                    // Không trùng phút trong cùng một ngày.
                    assertEquals("${t.name} day $d trùng phút", dayBells.size, dayBells.map { it.minuteOfDay }.distinct().size)
                    // Không chồng giờ (kể cả bài dài nhất).
                    val pairs = Overlap.pairs(dayBells, dur, 0L, conservative = true)
                    assertTrue("${t.name} day $d chồng giờ: $pairs", pairs.isEmpty())
                }
                if (t.id == Presets.ID_GROUP_SITTING) {
                    assertFalse("Nhạc thiền chung không phải khóa thiền", p.isCourse)
                    assertTrue("Nhạc thiền chung bật thanh thời gian", p.showSeek)
                    // Cả 11 bài chanting buổi sáng đều kết thúc đúng 06:35.
                    val morning = bells.first { it.hour == 6 && it.minute == 35 }
                    val ext = Ext.parse(morning.parts)!!
                    assertEquals(11, ext.parts[0].items.size)
                    for (i in 0 until 11) {
                        val mod = ext.copy(parts = listOf(ext.parts[0].choose(i)))
                        val tl = Timeline.of(morning, mod, dur, 0L)
                        assertEquals("Chanting #${i + 1} phải kết thúc 06:35", (6 * 3600L + 35 * 60L) * 1000L, tl.endMs)
                    }
                }
            }
        } finally {
            installed.forEach { id -> db.programs().get(id)?.let { ProgramOps.delete(ctx, it) } }
        }
    }

    @Test fun freshInstallHasTwoUpdatedTemplatesAndPerDayDoha() = runBlocking {
        val visible = db.programs().all()
        assertEquals(listOf(Seed.K10_NAME, Seed.DEFAULT_NAME), visible.map { it.name })
        val k10 = visible.first { it.name == Seed.K10_NAME }
        assertEquals(13, k10.dayCount)
        assertEquals(1, k10.startIndex)
        assertEquals("2", k10.dayGroups)
        assertEquals("2", Presets.defaultDayGroups(k10))
        assertEquals("Chuẩn bị", k10.label(0))
        assertEquals("Ngày đến", k10.label(1))
        assertEquals("Vipassana", k10.label(5))
        assertEquals("Metta", k10.label(11))
        assertEquals("Ngày về", k10.label(12))

        // Kiểm tra giờ Thiền ngắn cuối ngày của Ngày 1..9 khớp bảng đề xuất.
        val expectedShort = mapOf(
            2 to "20:27", 3 to "20:28", 4 to "20:26", 5 to "20:22",
            6 to "20:30", 7 to "20:26", 8 to "20:31", 9 to "20:27", 10 to "20:32",
        )
        val k10Bells = db.bells().program(k10.id)
        for ((d, hhmm) in expectedShort) {
            val last = k10Bells.filter { it.day == d }.maxBy { it.minuteOfDay }
            assertEquals("Ngày ${k10.num(d)}", hhmm, last.hhmm())
        }
        // Kiểm tra Doha theo ngày: Ngày 1 → D1, Ngày 4 → D4, Ngày 11 → D11, bắt đầu 06:34.
        val tones = db.ringtones().all().associateBy { it.id }
        val dur: (Long) -> Long = { tones[it]?.durationMs ?: 32_000L }
        for (courseDay in listOf(1, 4, 11)) {
            val idx = courseDay + k10.startIndex
            val breakfast = k10Bells.first { it.day == idx && it.hour == 6 && it.minute == 30 }
            val tl = Timeline.of(breakfast, Ext.parse(breakfast.parts), dur, 0L, courseDay = courseDay)
            assertEquals(2, tl.segs.size)
            assertEquals(Presets.DOHA_START_SEC * 1000L, tl.segs[1].startMs)
            val key = tones[tl.segs[1].ringtoneId]?.remoteKey.orEmpty()
            assertTrue("Ngày $courseDay phải đúng bài Doha #$courseDay, thực tế $key", key.contains("/%02d ".format(courseDay)))
        }
    }

    // ───────── CSDL 9→10 và Sao lưu schema 10 ─────────

    @Test fun migration9To10KeepsOldUserDataUntouched() = runBlocking {
        val file = ctx.getDatabasePath("mig9.db").also { it.parentFile?.mkdirs(); it.delete() }
        val sql = db.openHelper.readableDatabase.query("SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'").use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0)) }
        }.map { it.replace(Regex(",\\s*`meta`[^,)]*DEFAULT ''"), "") }
        assertTrue(sql.none { "`meta`" in it })
        SQLiteDatabase.openOrCreateDatabase(file, null).use { d ->
            sql.sortedBy { !it.startsWith("CREATE TABLE") }.forEach { d.execSQL(it) }
            d.execSQL("INSERT INTO ringtone(id, name, uri, durationMs, builtIn, createdAt) VALUES (1, '3 tiếng chuông', 'raw:bell_3', 1000, 1, 0)")
            d.execSQL("INSERT INTO program(id, name, isCourse, dayCount, dayLabels, createdAt, dayGroups) VALUES (2, 'Khóa 10 ngày', 1, 12, '', 0, '1,3')")
            d.execSQL("INSERT INTO bell(id, hour, minute, name, ringtoneId, enabled, programId, day) VALUES (5, 4, 0, 'Chuông cũ của tôi', 1, 1, 2, 0)")
            d.execSQL("INSERT INTO course_run(id, programId, name, startDay, copyId, dayCount, remind, remindSent, endedAt, endNotified, createdAt) VALUES (1, 2, 'Khóa 10 ngày', 20500, 0, 12, 1, 0, 0, 0, 0)")
            d.execSQL("PRAGMA user_version = 9")
        }
        val m = Room.databaseBuilder(ctx, AppDb::class.java, "mig9.db").addMigrations(*AppDb.migrations(ctx)).allowMainThreadQueries().build()
        try {
            assertEquals(10, m.openHelper.readableDatabase.version)
            val p = m.programs().get(2)!!
            assertEquals("Không ghi đè mẫu cũ của người dùng", 12, p.dayCount)
            assertEquals("1,3", p.dayGroups)
            assertEquals("", p.meta)
            assertEquals("Chuông cũ của tôi", m.bells().all().single().name)
            assertEquals("", m.runs().all().single().meta)
        } finally {
            m.close()
        }
    }

    @Test fun backupSchema10ExportsAndReadsSchema9() = runBlocking {
        val out = ByteArrayOutputStream().also { Backup.write(ctx, it) }
        val json = ZipInputStream(out.toByteArray().inputStream()).use { z ->
            var s = ""
            while (true) {
                val e = z.nextEntry ?: break
                if (e.name == "data.json") s = z.readBytes().toString(Charsets.UTF_8)
            }
            JSONObject(s)
        }
        assertEquals(10, json.getInt("schema"))
        val snap = Backup.snapshot(ctx)
        assertEquals(10, snap.getInt("schema"))

        // Đọc gói từ bản cũ (schema 9, chưa có cột meta) vẫn thành công.
        val v9 = JSONObject(snap.toString()).put("schema", 9)
        val progs = v9.getJSONArray("program")
        for (i in 0 until progs.length()) progs.getJSONObject(i).remove("meta")
        Backup.applySnapshot(ctx, v9)
        assertTrue(db.programs().all().all { it.meta == "" })

        // Nhập lại file schema 10 gốc để khôi phục meta.
        val f = File(ctx.cacheDir, "sao-luu-10.zip").apply { writeBytes(out.toByteArray()) }
        try {
            Backup.importFrom(ctx, Uri.fromFile(f))
            assertTrue(db.programs().get(2L)!!.meta.contains("lastDayCut"))
        } finally {
            f.delete()
        }
    }

    // ───────── Mục C & D: dịch hai chiều & "Last day" ─────────

    @Test fun everyPresetNameLabelAndBellHasEnglishTranslationAndRoundTripsToVi() {
        val cat = Presets.load(ctx)
        Lang.set(ctx, Lang.EN)
        for (t in cat.templates) {
            val enProg = Names.program(t.name)
            assertNotEquals("Thiếu bản dịch mẫu ${t.name}", t.name, enProg)
            assertEquals("Quy ngược mẫu ${t.name}", t.name, Names.programToVi(enProg))
            assertEquals("${t.name} (2)", Names.programToVi("$enProg (2)"))
            assertEquals("$enProg (2)", Names.program("${t.name} (2)"))
            assertEquals("${t.name} (bản sao)", Names.programToVi("$enProg (copy)"))
            for (d in t.days) {
                if (d.label.isNotEmpty()) {
                    assertTrue("Thiếu bản dịch nhãn ${d.label}", d.label in Names.DAY_LABELS)
                    assertEquals(d.label, Names.dayLabelToVi(Names.dayLabel(d.label)))
                }
                for (b in d.bells) {
                    val base = Names.stripTime(b.name)
                    assertTrue("Thiếu bản dịch chuông $base", base in Names.BELL_BASES)
                    val enBell = Names.bell(b.name)
                    assertEquals("Quy ngược chuông ${b.name}", b.name, Names.bellToVi(enBell))
                }
            }
        }
        // Mục D: "Ngày về" là "Last day", không phải "Departure day"; "Nhạc thiền chung" là "Group sitting audio".
        assertEquals("Last day", Names.dayLabel("Ngày về"))
        assertEquals("Metta, last day", Names.dayLabel("Metta, ngày về"))
        assertEquals("Group sitting audio", Names.program("Nhạc thiền chung"))
        // Tên tự đặt không bị đổi.
        assertEquals("My custom bell 7:15", Names.bellToVi("My custom bell 7:15"))
        assertEquals("Khóa đặc biệt", Names.programToVi("Khóa đặc biệt"))
    }

    // ───────── Mục K: chỉ tải nhạc của mẫu đang chạy / mặc định / đã xếp lịch ─────────

    @Test fun missingUsedIgnoresUnscheduledTemplatesAndTracksActiveOnes() = runBlocking {
        // Mới cài: Khóa 10 ngày chưa xếp lịch, Ngày không có khóa thiền là mặc định (chỉ dùng chuông có sẵn) → không tải bài nào.
        assertTrue("Chưa xếp Khóa 10 ngày thì không tải Doha", Library.missingUsed(ctx).isEmpty())

        // Tải mẫu Nhạc thiền chung (chưa chọn làm mặc định) → vẫn không tải bài nào!
        val (gsId, _) = Presets.install(ctx, Presets.ID_GROUP_SITTING)
        assertTrue("Chưa đặt Nhạc thiền chung làm mặc định thì không tải nhạc", Library.missingUsed(ctx).isEmpty())

        // Chọn Nhạc thiền chung làm Chế độ mặc định → lúc này mới cần tải 16 bài (11 morning chantings + 5 group sittings).
        Plan.setDefault(ctx, gsId)
        assertEquals(16, Library.missingUsed(ctx).size)

        // Về lại Ngày không có khóa thiền, rồi xếp lịch Khóa 10 ngày sắp tới → cần tải đúng 11 bài Doha.
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        assertTrue(Library.missingUsed(ctx).isEmpty())
        val runId = Courses.add(ctx, 2L, Courses.today() + 10, remind = false)
        val missing = Library.missingUsed(ctx)
        assertEquals(11, missing.size)
        assertTrue(missing.all { it.remoteKey?.contains("/dohas/") == true })

        // Xóa lịch khóa → lại không còn bài thiếu.
        Courses.delete(ctx, db.runs().get(runId)!!)
        assertTrue(Library.missingUsed(ctx).isEmpty())
    }

    @Test fun groupSittingTemplateSilencedDuringCourseAndResumesAfter() = runBlocking {
        val (gsId, _) = Presets.install(ctx, Presets.ID_GROUP_SITTING)
        val gs = db.programs().get(gsId)!!
        assertFalse(gs.isCourse)
        // Không nằm trong danh sách chọn khi xếp khóa thiền (chỉ lấy isCourse == true).
        assertFalse(db.programs().all().filter { it.isCourse }.any { it.id == gsId })
        // Chưa đặt làm mặc định → hôm nay không phát nhạc thiền chung.
        assertEquals(Seed.DEFAULT_ID, Plan.of(ctx, LocalDate.now()).main.origin.id)
        // Đặt làm mặc định → hôm nay chạy Nhạc thiền chung.
        Plan.setDefault(ctx, gsId)
        assertEquals(gsId, Plan.of(ctx, LocalDate.now()).main.origin.id)
        // Có khóa đang chạy → nhạc thiền chung im, chạy theo khóa; sau khi khóa xong tự chạy lại.
        val start = Courses.today() + 2
        val runId = Courses.add(ctx, 2L, start, remind = false)
        val during = LocalDate.ofEpochDay(start + 2)
        val after = LocalDate.ofEpochDay(start + 13)
        assertEquals(2L, Plan.of(ctx, during).main.program.let { it.runOf ?: it.id })
        assertEquals(gsId, Plan.of(ctx, after).main.origin.id)
        Courses.delete(ctx, db.runs().get(runId)!!)
    }

    // ───────── Mục I & AN: nhóm ngày, đọc chuỗi ngày, gộp & tách ngày ─────────

    @Test fun k10AutoGroupsInto7GroupsWithVariableLastBell() = runBlocking {
        val k10 = db.programs().get(2L)!!
        val bells = db.bells().program(k10.id)
        val groups = DayGroups.of(k10, bells)
        assertEquals("Khóa 10 ngày có đúng 7 nhóm ngày", 7, groups.size)
        assertEquals(
            listOf(
                listOf(0),                   // Ngày -1
                listOf(1),                   // Ngày 0
                listOf(2),                   // Ngày 1 (tách riêng)
                listOf(3, 4, 6, 7, 8, 9, 10),// Ngày 2–3, 5–9 (gộp dù Doha & chuông cuối khác giờ)
                listOf(5),                   // Ngày 4 (Vipassana)
                listOf(11),                  // Ngày 10 (Metta)
                listOf(12),                  // Ngày 11 (Ngày về)
            ),
            groups.map { it.days },
        )
        val mainGroup = groups[3]
        assertEquals("Ngày 2–3, 5–9", DayGroups.title(k10, mainGroup.days))
        val vl = DayGroups.variableLast(mainGroup.days, bells)!!
        assertEquals("Thiền ngắn cuối ngày", vl.baseName)
        assertEquals(20 * 60 + 26, vl.minMin)
        assertEquals(20 * 60 + 32, vl.maxMin)
        assertEquals(7, vl.perDay.size)
    }

    @Test fun parseSpecSupportsListsRangesNegativeAndRejectsInvalid() = runBlocking {
        val k10 = db.programs().get(2L)!! // Ngày -1..Ngày 11 (chỉ số 0..12)
        assertEquals(listOf(2, 3, 4), DayGroups.parseSpec(k10, "1, 2, 3").indices)
        assertEquals(listOf(7, 8, 9, 10, 11, 12), DayGroups.parseSpec(k10, "6-11").indices)
        assertEquals(listOf(3, 4, 6, 7, 8, 9, 10), DayGroups.parseSpec(k10, "2, 3, 5-9").indices)
        assertEquals(listOf(0, 1), DayGroups.parseSpec(k10, "-1-0").indices)
        assertEquals(listOf(0, 1), DayGroups.parseSpec(k10, "-1 – 0").indices)
        assertNotNull(DayGroups.parseSpec(k10, "abc").error)
        assertNotNull(DayGroups.parseSpec(k10, "6-12").error) // quá Ngày 11
        assertNotNull(DayGroups.parseSpec(k10, "-2").error)   // nhỏ hơn Ngày -1
    }

    @Test fun mergeSplitUndoAndIndexShiftPreserveLabelsDohaAndVariableLastBell() = runBlocking {
        val (pid, _) = Presets.install(ctx, Presets.ID_K10)
        fun p() = runBlocking { db.programs().get(pid)!! }
        fun bells() = runBlocking { db.bells().program(pid) }

        // 1. Gộp Ngày 1 (chỉ số 2) với Ngày 2–3, 5–9 (chuông giống nhau): không đổi chuông nào, còn 6 nhóm.
        val snap1 = EditUndo.programs(ctx, listOf(pid))
        DayGroups.mergeDays(ctx, pid, listOf(2, 3, 4, 6, 7, 8, 9, 10), sourceDay = 3)
        assertEquals(6, DayGroups.of(p(), bells()).size)
        assertEquals("Ngày 1–3, 5–9", DayGroups.title(p(), DayGroups.groupOf(p(), bells(), 2)!!.days))
        // Hoàn tác trả về 7 nhóm.
        EditUndo.restore(ctx, snap1)
        assertEquals(7, DayGroups.of(p(), bells()).size)

        // 2. Gộp Ngày 4 (chỉ số 5, Vipassana) vào Ngày 2–3, 5–9 theo mẫu chung (sourceDay = 3):
        // nhãn "Vipassana", Doha theo ngày, và giờ Thiền ngắn cuối ngày 20:22 của Ngày 4 phải giữ nguyên!
        val snap2 = EditUndo.programs(ctx, listOf(pid))
        DayGroups.mergeDays(ctx, pid, listOf(3, 4, 5, 6, 7, 8, 9, 10), sourceDay = 3)
        assertEquals("Vipassana", p().label(5))
        val day4Bells = db.bells().day(pid, 5)
        assertTrue("Ngày 4 đổi sang Thiền chung 14:30", day4Bells.any { it.hour == 14 && it.minute == 20 })
        val day4Last = day4Bells.maxBy { it.minuteOfDay }
        assertEquals("Giờ thiền ngắn cuối ngày 20:22 của Ngày 4 giữ nguyên", "20:22", day4Last.hhmm())
        val day4Breakfast = day4Bells.first { it.hour == 6 && it.minute == 30 }
        assertTrue("Doha theo ngày giữ nguyên", Ext.parse(day4Breakfast.parts)!!.parts[1].byDay)
        // Hoàn tác trả lại Ngày 4 (13:50 Thiền chung 14:00).
        EditUndo.restore(ctx, snap2)
        assertTrue(db.bells().day(pid, 5).any { it.hour == 13 && it.minute == 50 })

        // 3. Tách riêng Ngày 5 (chỉ số 6), sửa rồi gộp lại lấy theo Ngày 5.
        DayGroups.splitDays(ctx, pid, listOf(6))
        assertEquals(8, DayGroups.of(p(), bells()).size)
        val wake5 = db.bells().day(pid, 6).first { it.hour == 4 && it.minute == 0 }
        db.bells().update(wake5.copy(minute = 5))
        DayGroups.mergeDays(ctx, pid, listOf(3, 4, 6), sourceDay = 6)
        assertEquals(5, db.bells().day(pid, 3).first { it.hour == 4 }.minute)
        assertEquals(5, db.bells().day(pid, 4).first { it.hour == 4 }.minute)

        // 4. Chèn/xóa ngày giữa nhóm gộp tay "2+3+4" vẫn dịch chỉ số đúng và đọc được chuỗi 1.6a "1,3".
        assertEquals("1,3+4+5", DayGroups.inserted("1,2+3+4", 2))
        assertEquals("1,2+3", DayGroups.deleted("1,2+3+4", 3))
        assertEquals(listOf(listOf(1), listOf(3)), DayGroups.parseRaw("1,3", 10))

        // 5. Để app tự nhóm lại đưa dayGroups về mặc định mẫu ("2").
        DayGroups.resetAuto(ctx, pid)
        assertEquals("2", p().dayGroups)
    }

    // ───────── Mục B: UI Mẫu có sẵn & Tạo mẫu khóa gọn ─────────

    @Test fun programsScreenShowsCollapsibleBuiltInTemplatesAndInstallsWithUndo() {
        Lang.set(ctx, Lang.VI)
        rule.setContent {
            ChuongTheme(1) {
                val undo = rememberUndoState()
                CompositionLocalProvider(LocalUndo provides undo) {
                    Box {
                        ProgramsScreen({}, {}, {})
                        UndoHost(undo)
                    }
                }
            }
        }
        rule.onNodeWithText("Mẫu có sẵn · 8 mẫu").assertExists()
        // Mặc định thu gọn: chưa thấy "Khóa Satipatthana"
        rule.onAllNodesWithText("Khóa Satipatthana").assertCountEquals(0)
        // Bấm Hiện: thấy đủ mẫu có sẵn
        rule.onNodeWithText("Hiện").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("Khóa Satipatthana").assertExists()
        rule.onNodeWithText("Nhạc thiền chung").assertExists()
        // Bấm Tải về ở Khóa 10 ngày → tạo bản "Khóa 10 ngày (2)"
        val downloadButtons = rule.onAllNodesWithText("Tải về")
        assertEquals(8, downloadButtons.fetchSemanticsNodes().size)
        downloadButtons[1].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain(5_000) { runBlocking { db.programs().all().any { it.name == "Khóa 10 ngày (2)" } } }
        // Hoàn tác xóa bản vừa thêm.
        rule.waitMain(5_000) { rule.onAllNodesWithText("Hoàn tác").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Hoàn tác").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain(5_000) { runBlocking { db.programs().all().none { it.name == "Khóa 10 ngày (2)" } } }
        assertFalse(runBlocking { db.programs().all().any { it.name == "Khóa 10 ngày (2)" } })
    }

    @Test fun createProgramScreenHas3FieldsAndCreatesNDays() {
        Lang.set(ctx, Lang.VI)
        var createdId = 0L
        rule.setContent { ChuongTheme(1) { CreateProgramScreen(onBack = {}, onCreated = { createdId = it }) } }
        rule.onAllNodesWithText("Bắt đầu từ").assertCountEquals(0)
        rule.onNodeWithText("Tên chương trình").assertExists()
        rule.onNodeWithText("Số ngày").assertExists()
        rule.onNodeWithText("Dùng cho khóa thiền").assertExists()

        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("Khóa 20 ngày")
        fields[1].performTextClearance()
        fields[1].performTextInput("22")
        rule.onAllNodes(isToggleable())[0].performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Ngày 0 đến Ngày 21").assertExists()
        rule.onNodeWithText("Tạo").performClick()
        rule.waitMain(5_000) { createdId > 0L }
        val p = runBlocking { db.programs().get(createdId)!! }
        assertEquals("Khóa 20 ngày", p.name)
        assertEquals(22, p.dayCount)
        assertTrue(p.isCourse)
    }
}
