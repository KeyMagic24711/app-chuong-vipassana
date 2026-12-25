package vn.chuongthien.app

import android.app.NotificationManager
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.data.TodayEdit
import vn.chuongthien.app.data.Undo
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.EditBellScreen
import vn.chuongthien.app.ui.EditTarget
import vn.chuongthien.app.ui.ProgramOps
import vn.chuongthien.app.ui.ProgramScreen
import vn.chuongthien.app.ui.TodayMenu
import vn.chuongthien.app.ui.TodayScreen
import vn.chuongthien.app.ui.bellPast
import vn.chuongthien.app.ui.bellSoon
import vn.chuongthien.app.ui.nextWhen
import vn.chuongthien.app.ui.rememberGate
import vn.chuongthien.app.ui.viewTarget
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * Các mục sửa theo bản rà soát `ban-giao/ra-soat-v1.3-thu5.md` (anh duyệt hết 18/12/2026) và nút hủy tạm tắt chuông.
 */
@RunWith(RobolectricTestRunner::class)
// Màn cao để bảng tùy chọn và danh sách ngày vẽ đủ.
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w400dp-h1600dp-mdpi")
class RaSoatThu5Test {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val today get() = LocalDate.now()
    private val d get() = today.toEpochDay()
    private val made = mutableListOf<Long>()

    @After fun clean() = runBlocking<Unit> {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
        made.forEach { id -> db.programs().get(id)?.let { ProgramOps.delete(ctx, it) } }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        val p = Prefs(ctx)
        p.locked = Act.DEFAULTS; p.pauseUntil = 0; p.pauseFrom = 0; p.externalOnly = false; p.askPassword = true
        Backup.localDir(ctx).deleteRecursively()
        Lang.set(ctx, Lang.VI)
    }

    /** Chương trình 3 ngày làm Chế độ mặc định, mỗi ngày một chuông. */
    private suspend fun threeDayDefault(): Program {
        val id = ProgramOps.create(ctx, "Ba ngày thử rà soát", isCourse = false)
        made += id
        repeat(2) { ProgramOps.insertDay(ctx, db.programs().get(id)!!, Int.MAX_VALUE) }
        for (day in 0 until 3) db.bells().insert(Bell(hour = 5 + day, minute = 0, name = "Ngày $day", ringtoneId = 1, programId = id, day = day))
        Plan.setDefault(ctx, id)
        return db.programs().get(id)!!
    }

    /** Sửa một chuông hôm nay như màn Hôm nay làm: có bản riêng của hôm nay. */
    private suspend fun editToday() {
        val main = Plan.of(ctx, today).main
        val b = db.bells().day(main.program.id, main.day).first()
        val (o, n) = TodayEdit.toToday(ctx, main.program, d, b, b.copy(name = "sửa riêng hôm nay"))
        BellOps.direct(ctx, o, n)
    }

    // ───────── A1, B1: xem ngày khác ở Hôm nay ─────────

    /** A1: hôm nay đã sửa riêng, xem ngày khác thì thao tác ghi vào chương trình gốc, không vào bản riêng sẽ bị bỏ. */
    @Test fun viewingAnotherDayTargetsTheOriginalEvenAfterTodayWasEdited() = runBlocking<Unit> {
        val p = threeDayDefault()
        editToday()
        val main = Plan.of(ctx, today).main
        assertNotEquals("hôm nay chạy bản riêng", p.id, main.program.id)
        assertEquals(p.id, viewTarget(main).id)
        // Sửa ngày khác vào chương trình gốc: còn nguyên sau khi bỏ bản riêng của hôm nay.
        val other = (main.day + 1) % 3
        val b = db.bells().day(p.id, other).first()
        BellOps.direct(ctx, b, b.copy(name = "sửa ngày khác"))
        db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
        assertEquals("sửa ngày khác", db.bells().day(p.id, other).first().name)
    }

    /** Khóa đang chạy: xem ngày khác thì ghi vào bản chạy riêng của khóa (chương trình gốc không đổi). */
    @Test fun viewingAnotherDayOfARunningCourseTargetsItsCopy() = runBlocking<Unit> {
        Courses.startNow(ctx, 2, 3)
        val main = Plan.of(ctx, today).main
        assertEquals(Courses.running(ctx)!!.run.copyId, viewTarget(main).id)
    }

    /** A1, B1 (mockup M8c): màn Hôm nay khi xem ngày khác ghi rõ sửa là đổi chương trình gốc, nút + thêm vào chương trình gốc. */
    @Test fun todayViewingShowsNoteAndAddsToTheOriginal() {
        Lang.set(ctx, Lang.VI)
        val p = runBlocking { threeDayDefault().also { editToday() } }
        var target: EditTarget? = null
        val n: () -> Unit = {}
        rule.setContent { ChuongTheme(1) { TodayScreen(n, { target = it }, n, n, n, n, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription("Xem ngày sau").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Xem ngày sau").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Sửa ở đây đổi luôn lịch gốc", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Thêm chuông").performClick()
        rule.waitUntil(5_000) { target != null }
        assertEquals(p.id, target!!.programId)
        assertNull(target!!.date)
    }

    // ───────── A2: hộp Chưa lưu thay đổi ─────────

    /** A2 (mockup M8f): bấm Quay lại khi chưa lưu thì hỏi Ở lại / Không lưu / Lưu, không còn nút "Hủy" dễ nhầm. */
    @Test fun unsavedBellAsksStayDontSaveOrSave() {
        Lang.set(ctx, Lang.VI)
        val b = runBlocking { db.bells().program(Seed.DEFAULT_ID).first() }
        var done = 0
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(bellId = b.id), onDone = { done++ }, onDuplicate = {}) } }
        val nameField = hasSetTextAction() and hasText(b.name)
        rule.waitUntil(10_000) { rule.onAllNodes(nameField).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(nameField)[0].performTextReplacement("Tên mới chưa lưu")
        rule.onNodeWithContentDescription("Quay lại").performClick()
        rule.onNodeWithText("trước khi thoát?", substring = true).assertExists()
        rule.onAllNodesWithText("Hủy").assertCountEquals(0)
        rule.onNodeWithText("Ở lại").performClick()
        rule.waitForIdle()
        assertEquals(0, done)
        rule.onNodeWithContentDescription("Quay lại").performClick()
        rule.onNodeWithText("Không lưu").performClick()
        rule.waitUntil(5_000) { done == 1 }
        assertEquals(b.name, runBlocking { db.bells().get(b.id)!!.name })
    }

    // ───────── A3: giữ bản trước khi nhập, khôi phục ─────────

    @Test fun restoreKeepsTheCurrentDataFirst() = runBlocking<Unit> {
        val zip = File(ctx.cacheDir, "rasoat-thu5.zip")
        zip.outputStream().use { Backup.write(ctx, it) }
        val added = db.bells().insert(Bell(hour = 23, minute = 7, name = "Chỉ có sau khi sao lưu", ringtoneId = 1, programId = Seed.DEFAULT_ID, day = 0))
        Backup.restore(ctx, Uri.fromFile(zip), now = 1_797_500_000_000L)
        assertNull("file sao lưu không có chuông này", db.bells().get(added))
        val kept = Backup.autoList(ctx).single { it.local }
        assertTrue(kept.beforeRestore)
        // Khôi phục bản app vừa giữ: chuông trở lại.
        Backup.restore(ctx, kept.uri, now = 1_797_500_100_000L)
        assertEquals("Chỉ có sau khi sao lưu", db.bells().get(added)?.name)
        db.bells().get(added)?.let { db.bells().delete(it) }
        zip.delete()
    }

    /** Đã đủ 3 bản giữ, khôi phục bản cũ nhất: bản đó không bị dọn mất trước khi nhập. */
    @Test fun restoringTheOldestKeptCopyStillWorks() = runBlocking<Unit> {
        val t0 = 1_797_500_000_000L
        repeat(3) { Backup.keepBeforeCloud(ctx, t0 + it * 1000L) }
        val oldest = Backup.autoList(ctx).filter { it.local }.minBy { it.name }
        Backup.restore(ctx, oldest.uri, now = t0 + 10_000L)
        assertEquals(Backup.LOCAL_KEEP, Backup.autoList(ctx).count { it.local })
        assertTrue(Backup.autoList(ctx).any { it.beforeRestore })
    }

    /** Không giữ được bản dữ liệu (chỗ lưu bị chiếm): báo lỗi, không nhập, dữ liệu để nguyên. */
    @Test fun restoreStopsWhenCopyCannotBeSaved() = runBlocking<Unit> {
        Lang.set(ctx, Lang.VI)
        val zip = File(ctx.cacheDir, "rasoat-thu5-b.zip")
        zip.outputStream().use { Backup.write(ctx, it) }
        val added = db.bells().insert(Bell(hour = 23, minute = 8, name = "Phải còn", ringtoneId = 1, programId = Seed.DEFAULT_ID, day = 0))
        Backup.localDir(ctx).apply { deleteRecursively(); writeText("chiếm chỗ") }
        val e = runCatching { Backup.restore(ctx, Uri.fromFile(zip)) }.exceptionOrNull()
        Backup.localDir(ctx).delete()
        assertNotNull(e)
        assertTrue(e!!.message!!.startsWith("Không lưu được bản dữ liệu đang có nên chưa nhập."))
        assertEquals("Phải còn", db.bells().get(added)?.name)
        db.bells().get(added)?.let { db.bells().delete(it) }
        zip.delete()
    }

    // ───────── B2: chương trình của khóa đang chạy ─────────

    @Test fun applyToRunningCopiesFromTomorrowOnly() = runBlocking<Unit> {
        Courses.startNow(ctx, 2, 3)
        val i = Courses.running(ctx)!!
        val idx = (Courses.today() - i.first).toInt()
        val copyToday = db.bells().day(i.run.copyId, idx)
        // Sửa chương trình gốc ở hôm nay và ngày mai.
        val o1 = db.bells().day(2, idx).first()
        val o2 = db.bells().day(2, idx + 1).first()
        db.bells().update(o1.copy(name = "gốc hôm nay"))
        db.bells().update(o2.copy(name = "gốc ngày mai"))
        assertFalse(db.bells().day(i.run.copyId, idx + 1).any { it.name == "gốc ngày mai" })
        val n = Courses.applyToRunning(ctx, 2)
        assertEquals(db.programs().get(2)!!.dayCount - idx - 1, n)
        assertTrue(db.bells().day(i.run.copyId, idx + 1).any { it.name == "gốc ngày mai" })
        assertEquals("hôm nay không đổi", copyToday, db.bells().day(i.run.copyId, idx))
        assertEquals("program", db.history().observeRecent().first().maxBy { it.id }.status)
        db.bells().update(o1); db.bells().update(o2)
    }

    /** B2, C5 (mockup M8d): màn chương trình của khóa đang chạy có thẻ báo, nút Áp dụng và nhãn Đang chạy. */
    @Test fun programScreenOfRunningCourseShowsCard() {
        Lang.set(ctx, Lang.VI)
        runBlocking { Courses.startNow(ctx, 2, 3) }
        rule.setContent { ChuongTheme(1) { ProgramScreen(2, {}, {}, {}, { _, _ -> }, {}, {}) } }
        // Bản 1.6b (mục U): chưa sửa mẫu thì không có khung; sửa mẫu ở ngày còn lại thì khung hiện.
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Đang chạy").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Áp dụng cho khóa đang chạy").assertCountEquals(0)
        val edited = runBlocking { db.bells().day(2, 9).first().also { db.bells().update(it.copy(minute = it.minute + 1)) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Áp dụng cho khóa đang chạy").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Khóa đang chạy vẫn dùng chuông cũ.").assertExists()
        assertTrue(rule.onAllNodesWithText("Đang chạy").fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithText("Áp dụng cho khóa đang chạy").performClick()
        // Hộp hiện sau khi đọc bản chạy riêng từ DB: chờ nó hiện (Lần 9b, run 50527226267 hụt nhịp ở đây).
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Hôm nay, Ngày 3, giữ nguyên", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Hôm nay, Ngày 3, giữ nguyên", substring = true).assertExists()
        runBlocking { db.bells().update(edited) }
    }

    // ───────── B3, D1: chữ ở màn chương trình ─────────

    @Test fun scheduledProgramSaysOnlyDeleteIsBlocked() {
        Lang.set(ctx, Lang.VI)
        runBlocking { Courses.add(ctx, 2, Courses.today() + 20, remind = false) }
        rule.setContent { ChuongTheme(1) { ProgramScreen(2, {}, {}, {}, { _, _ -> }, {}, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription("Tùy chọn chương trình").fetchSemanticsNodes().isNotEmpty() }
        pickDeleteProgram()
        settle("không xóa hay tắt Dùng cho khóa thiền được")
        rule.onNodeWithText("không xóa hay tắt Dùng cho khóa thiền được", substring = true).assertExists()
        rule.onAllNodesWithText("không sửa hay xóa được", substring = true).assertCountEquals(0)
    }

    @Test fun englishCourseStartDay() {
        Lang.set(ctx, Lang.EN)
        rule.setContent { ChuongTheme(1) { ProgramScreen(2, {}, {}, {}, { _, _ -> }, {}, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Start").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Opening", substring = true).assertCountEquals(0)
    }

    // ───────── B5, C4: Hoàn tác dừng khóa, xóa ngày ─────────

    @Test fun stoppedCourseComesBackRunning() = runBlocking<Unit> {
        Courses.startNow(ctx, 2, 3)
        val i = Courses.running(ctx)!!
        val snap = Undo.snapRun(ctx, i.run)
        Courses.stop(ctx, i.run)
        assertNull(Courses.running(ctx))
        Undo.restoreStoppedRun(ctx, snap)
        val back = Courses.running(ctx)!!
        assertEquals(i.run, back.run)
        assertEquals(i.run.copyId, Plan.of(ctx, today).main.program.id)
        assertTrue(db.history().observeRecent().first().none { it.status == "course" && it.id > snap.lastLog })
    }

    @Test fun deletedDayComesBack() = runBlocking<Unit> {
        val p = threeDayDefault()
        val anchor = Prefs(ctx).defaultAnchor
        val bells = db.bells().program(p.id).sortedBy { it.id }
        val snap = Undo.snapProgram(ctx, p)
        ProgramOps.deleteDay(ctx, p, 1)
        assertEquals(2, db.programs().get(p.id)!!.dayCount)
        Undo.restoreProgramState(ctx, snap)
        assertEquals(p, db.programs().get(p.id))
        assertEquals(bells, db.bells().program(p.id).sortedBy { it.id })
        assertEquals(anchor, Prefs(ctx).defaultAnchor)
    }

    // ───────── B6, C1, C3: giờ chuông ─────────

    /** B6: chuông "Kết thúc lúc 05:00" dài 10 phút bắt đầu 04:50, lúc 04:52 đã tính là đã qua. */
    @Test fun endsAtBellIsPastFromItsRealStart() {
        val ext = Ext(Ext.ONE, listOf(Part(listOf(listOf(9L)), timing = Part.END)))
        val b = Bell(hour = 5, minute = 0, name = "Thiền", ringtoneId = 9, parts = ext.toJson())
        val dur: (Long) -> Long = { 10 * 60_000L }
        val at = { h: Int, m: Int -> today.atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        assertTrue(bellPast(today, b, dur, at(4, 52)))
        assertFalse(bellPast(today, b, dur, at(4, 45)))
        assertFalse(bellPast(today, b.copy(parts = null), dur, at(4, 52)))
    }

    @Test fun nextLineNamesTomorrow() {
        Lang.set(ctx, Lang.VI)
        val at = { day: LocalDate -> day.atTime(4, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        assertEquals("04:00", nextWhen(at(today), today))
        assertEquals("ngày mai 04:00", nextWhen(at(today.plusDays(1)), today))
        assertEquals(Lang.dm(today.plusDays(3)) + " 04:00", nextWhen(at(today.plusDays(3)), today))
    }

    @Test fun updateWarnsOnlyWhenABellIsClose() {
        val now = 1_797_500_000_000L
        assertTrue(bellSoon(Scheduler.Next(now + 5 * 60_000L, null), now))
        assertFalse(bellSoon(Scheduler.Next(now + 30 * 60_000L, null), now))
        assertFalse(bellSoon(null, now))
    }

    // ───────── C2: tên chuông tự đặt ─────────

    /** Bản 1.3.1 mục 5 thay cách cũ (tên đổi theo giờ): tên dạng "Chuông HH:MM" thành "Chuông", không theo giờ nữa. */
    @Test fun autoNamesBecomePlainBell() = runBlocking<Unit> {
        assertTrue(BellOps.isAutoName("Chuông 05:30"))
        assertTrue(BellOps.isAutoName("Bell 05:30"))
        assertFalse(BellOps.isAutoName("Thiền sáng 05:30"))
        val a = db.bells().insert(Bell(hour = 6, minute = 0, name = "Chuông 05:30", ringtoneId = 1, programId = Seed.DEFAULT_ID, day = 0))
        val e = db.bells().insert(Bell(hour = 7, minute = 15, name = "Bell 05:30", ringtoneId = 1, programId = Seed.DEFAULT_ID, day = 0))
        val k = db.bells().insert(Bell(hour = 7, minute = 20, name = "Thiền sáng", ringtoneId = 1, programId = Seed.DEFAULT_ID, day = 0))
        assertTrue(BellOps.fixAutoNames(ctx) >= 2)
        assertEquals("Chuông", db.bells().get(a)!!.name)
        assertEquals("Bell", db.bells().get(e)!!.name)
        assertEquals("Thiền sáng", db.bells().get(k)!!.name)
        listOf(a, e, k).forEach { id -> db.bells().get(id)?.let { db.bells().delete(it) } }
    }

    /** C2: mở chuông có tên tự đặt thì ô Tên để trống. Bản 1.3.1 mục 5: gợi ý là "Để trống: Chuông" (không kèm giờ). */
    @Test fun editorLeavesAutoNameEmpty() {
        Lang.set(ctx, Lang.VI)
        val id = runBlocking { db.bells().insert(Bell(hour = 22, minute = 41, name = "Chuông 22:41", ringtoneId = 1, programId = Seed.DEFAULT_ID, day = 0)) }
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(bellId = id), onDone = {}, onDuplicate = {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Để trống: Chuông").fetchSemanticsNodes().isNotEmpty() }
        runBlocking { db.bells().get(id)?.let { db.bells().delete(it) } }
    }

    // ───────── Tạm tắt: nút bật lại (anh dặn 18/12/2026), B7, B8 ─────────

    /** Đang tạm tắt: dòng đầu menu ⋮ là Bật lại chuông, bấm là bật lại ngay (mockup M8a). */
    @Test fun todayMenuResumesWhenPaused() {
        Lang.set(ctx, Lang.VI)
        val until = System.currentTimeMillis() + 3_600_000L
        Prefs(ctx).pauseFrom = System.currentTimeMillis(); Prefs(ctx).pauseUntil = until
        val main = runBlocking { Plan.of(ctx, today).main }
        var resumed = 0
        rule.setContent { ChuongTheme(1) { TodayMenu(main, null, rememberGate(), {}, pauseUntil = until, onResumed = { resumed++ }) } }
        rule.onNodeWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").performClick()
        rule.onAllNodesWithText("Tạm tắt chuông").assertCountEquals(0)
        rule.onNodeWithText("Bật lại chuông").tap()
        rule.waitMain(5_000) { resumed == 1 }
        assertEquals(0L, Prefs(ctx).pauseUntil)
    }

    /** Thông báo khi đang tạm tắt có nút Bật lại chuông (mockup M8b); thiếu thiết bị thì không chỉ nói Bluetooth (B7). */
    @Test fun statusNotificationHasResumeAndNeutralDeviceText() = runBlocking<Unit> {
        Lang.set(ctx, Lang.VI)
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val p = Prefs(ctx)
        p.externalOnly = true
        p.pauseFrom = System.currentTimeMillis(); p.pauseUntil = System.currentTimeMillis() + 3_600_000L
        Scheduler.postStatus(ctx, Scheduler.Next(System.currentTimeMillis() + 7_200_000L, db.bells().program(Seed.DEFAULT_ID).first()))
        val n = shadowOf(ctx.getSystemService(NotificationManager::class.java)).getNotification(App.NOTIF_STATUS)
        assertEquals("Bật lại chuông", n.actions.single().title.toString())
        val text = n.extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT).toString()
        assertTrue(text, text.contains("Chưa có tai nghe hay loa Bluetooth"))
        p.pauseUntil = 0; p.pauseFrom = 0
        Scheduler.postStatus(ctx, Scheduler.Next(System.currentTimeMillis() + 7_200_000L, db.bells().program(Seed.DEFAULT_ID).first()))
        assertNull(shadowOf(ctx.getSystemService(NotificationManager::class.java)).getNotification(App.NOTIF_STATUS).actions)
    }

    /** B8: "Đến hết ngày" ghi "Bật lại lúc … ngày mai", không còn "sáng mai" (chuông đầu ngày mai có thể là buổi chiều). */
    @Test fun pauseUntilEndOfDaySaysTomorrowNotMorning() {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.ui.PauseSheet(onDismiss = {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("ngày mai", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Bật lại lúc", substring = true).assertExists()
        rule.onAllNodesWithText("sáng mai", substring = true).assertCountEquals(0)
    }

    /** B4: hộp xóa chương trình nói tới Hoàn tác, không còn "Chỉ lấy lại được bằng file sao lưu" như trước. */
    @Test fun deleteProgramMentionsUndo() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).locked = emptySet()
        val id = runBlocking { ProgramOps.create(ctx, "Chương trình thử xóa", isCourse = false).also { made += it } }
        rule.setContent { ChuongTheme(1) { ProgramScreen(id, {}, {}, {}, { _, _ -> }, {}, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithContentDescription("Tùy chọn chương trình").fetchSemanticsNodes().isNotEmpty() }
        pickDeleteProgram()
        settle("bấm Hoàn tác ngay sau khi xóa")
        rule.onNodeWithText("bấm Hoàn tác ngay sau khi xóa", substring = true).assertExists()
    }

    /**
     * Mở menu ⋮ rồi chọn Xóa chương trình. Việc kiểm lịch chạy qua cơ sở dữ liệu rồi về luồng chính; dưới Robolectric luồng
     * chính chỉ chạy khi test cho nó rảnh (waitForIdle), nên chờ bằng [settle] (lỗi Kiểm thử run 50219841407).
     */
    private fun pickDeleteProgram() {
        rule.onNodeWithContentDescription("Tùy chọn chương trình").performClick()
        settle("Xóa chương trình")
        rule.onNodeWithText("Xóa chương trình").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    }

    private fun settle(text: String) {
        for (i in 0 until 200) {
            rule.waitForIdle()
            if (rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(50)
        }
    }
}
