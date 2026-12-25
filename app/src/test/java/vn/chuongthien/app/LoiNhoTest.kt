package vn.chuongthien.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.PauseSheet
import vn.chuongthien.app.ui.ProgramOps
import vn.chuongthien.app.ui.quickDayLabel
import java.time.LocalDate

/** Bản 1.3.1, Bước 2: các lỗi nhỏ độc lập (mục 18, 22, 25 trong `ban-giao/KE-HOACH-v1.3.1.md`). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w400dp-h1600dp-mdpi")
class LoiNhoTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val made = mutableListOf<Long>()
    private val nm get() = shadowOf(ctx.getSystemService(NotificationManager::class.java))
    private val am get() = shadowOf(ctx.getSystemService(AlarmManager::class.java))

    @Before fun grant() {
        Lang.set(ctx, Lang.VI)
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @After fun clean() = runBlocking<Unit> {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
        made.forEach { id -> db.programs().get(id)?.let { ProgramOps.delete(ctx, it) } }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        val p = Prefs(ctx)
        p.locked = Act.DEFAULTS; p.pauseUntil = 0; p.pauseFrom = 0; p.lastWarnDay = 0
        Lang.set(ctx, Lang.VI)
    }

    private fun statusText(): String =
        nm.getNotification(App.NOTIF_STATUS).extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString()

    private fun pauseEndAlarms() =
        am.scheduledAlarms.filter { a -> a.operation?.let { shadowOf(it).savedIntent.action } == Maint.ACTION_PAUSE_END }

    // ───────── Mục 18 ─────────

    /**
     * Nút "Bật lại chuông" và thông báo cảnh báo hằng ngày trước đây dùng chung mã 103: thông báo cảnh báo tạo sau xóa mất
     * lệnh mở hộp Bật lại chuông của nút. Giờ mỗi cái một mã, nút vẫn giữ đúng lệnh.
     */
    @Test fun resumeButtonKeepsItsIntentAfterTheDailyWarning() = runBlocking<Unit> {
        val p = Prefs(ctx)
        val now = System.currentTimeMillis()
        p.pauseFrom = now; p.pauseUntil = now + 3_600_000L
        Scheduler.postStatus(ctx, Scheduler.Next(now + 7_200_000L, db.bells().program(Seed.DEFAULT_ID).first()))
        p.lastWarnDay = 0
        // Dưới Robolectric app chưa được bỏ hạn chế pin nên luôn có ít nhất một cảnh báo.
        assertTrue(Checks.banners(ctx).isNotEmpty())
        Checks.dailyCheck(ctx)
        val warn = nm.getNotification(App.NOTIF_WARN)
        assertNotNull(warn)
        val resume = nm.getNotification(App.NOTIF_STATUS).actions.single().actionIntent
        assertEquals(Scheduler.REQ_RESUME, shadowOf(resume).requestCode)
        assertEquals(Checks.REQ_WARN, shadowOf(warn.contentIntent).requestCode)
        assertNotEquals(Scheduler.REQ_RESUME, Checks.REQ_WARN)
        assertEquals(Maint.SCREEN_RESUME, shadowOf(resume).savedIntent.getStringExtra(Maint.EXTRA_SCREEN))
        assertNull(shadowOf(warn.contentIntent).savedIntent.getStringExtra(Maint.EXTRA_SCREEN))
    }

    /**
     * Đang tạm tắt thì có báo thức đúng lúc hết tạm tắt. Báo thức chạy thì thông báo cố định bỏ dòng "Đang tạm tắt chuông
     * đến…" và nút Bật lại chuông ngay, không chờ tới chuông kế tiếp; hết tạm tắt rồi thì không còn báo thức đó.
     */
    @Test fun statusNotificationDropsThePauseLineWhenThePauseEnds() = runBlocking<Unit> {
        val p = Prefs(ctx)
        val now = System.currentTimeMillis()
        p.pauseFrom = now; p.pauseUntil = now + 3_600_000L
        Scheduler.reschedule(ctx, Scheduler.Mode.PLAIN)
        val alarm = pauseEndAlarms().single()
        assertEquals(p.pauseUntil + 1000L, alarm.triggerAtTime)
        assertTrue(statusText(), statusText().contains("Đang tạm tắt chuông đến"))
        assertNotNull(nm.getNotification(App.NOTIF_STATUS).actions)

        // Tới giờ hết tạm tắt: báo thức gọi MaintReceiver với đúng lệnh đã hẹn.
        p.pauseUntil = System.currentTimeMillis() - 1
        Maint.onAlarm(ctx, shadowOf(alarm.operation).savedIntent.action)
        assertFalse(statusText(), statusText().contains("tạm tắt"))
        assertNull(nm.getNotification(App.NOTIF_STATUS).actions)
        assertTrue(pauseEndAlarms().isEmpty())
    }

    /** "1 giờ" tính từ lúc bấm Tạm tắt, không phải lúc mở bảng: để bảng mở một lúc rồi mới bấm vẫn đủ 1 giờ. */
    @Test fun oneHourPauseCountsFromTheTap() {
        Prefs(ctx).locked = emptySet()
        var closed = false
        rule.setContent { ChuongTheme(1) { PauseSheet(onDismiss = { closed = true }) } }
        rule.waitUntil(10_000) { runCatching { rule.onNodeWithText("1 giờ").assertExists() }.isSuccess }
        // Để bảng mở một lúc rồi mới bấm.
        Thread.sleep(50)
        // Bấm qua thao tác ngữ nghĩa (như RaSoatThu5Test.pickDeleteProgram): bảng nằm trong cửa sổ riêng, chạm theo tọa độ dễ trượt.
        rule.onNodeWithText("Tạm tắt").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        val p = Prefs(ctx)
        // pauseUntil được ghi ngay khi bấm (trước khi hẹn lại chuông); quá giờ thì ghi rõ màn đang hiện gì.
        val end = System.currentTimeMillis() + 10_000
        while (p.pauseUntil == 0L) {
            rule.waitForIdle()
            if (System.currentTimeMillis() > end) {
                val shown = listOf("Nhập mật khẩu", "Tạm tắt chuông khi đang có khóa thiền?", "Tạm tắt chuông")
                    .filter { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
                fail("Bấm Tạm tắt mà chưa tạm tắt; đang hiện: $shown")
            }
            Thread.sleep(20)
        }
        assertEquals(3_600_000L, p.pauseUntil - p.pauseFrom)
        rule.waitMain(10_000) { closed }
    }

    // ───────── Mục 22 ─────────

    /** Chạy thử nhanh ghi tên ngày thật của khóa: có ngày trước Ngày 0 thì ngày đầu là "Ngày -1", không phải "Ngày 0". */
    @Test fun quickTestLabelUsesTheRealCourseDayName() = runBlocking<Unit> {
        val id = ProgramOps.create(ctx, "Khóa thử nhãn", isCourse = true).also { made += it }
        // Thêm một ngày ở đầu: ngày bắt đầu khóa dời xuống vị trí 1, ngày đầu thành Ngày -1.
        ProgramOps.insertDay(ctx, db.programs().get(id)!!, 0)
        val p = db.programs().get(id)!!
        assertEquals(1, p.startIndex)
        assertEquals("Ngày -1 · Khóa thử nhãn", quickDayLabel(p, 0))
        assertEquals("Ngày 0 · Khóa thử nhãn", quickDayLabel(p, 1))
        val plain = db.programs().get(Seed.DEFAULT_ID)!!
        assertEquals(plain.name, quickDayLabel(plain, 0))
    }

    /**
     * Đổi ngày hiện tại của khóa bằng bản khóa cũ trên màn (chưa có bản chạy riêng) không được xóa bản chạy riêng đã tạo
     * sau đó: nếu mất, sửa chuông ở Hôm nay sẽ sửa luôn chương trình gốc.
     */
    @Test fun changeDayKeepsTheCourseCopy() = runBlocking<Unit> {
        val today = LocalDate.now().toEpochDay()
        // Khóa xếp trước 5 ngày (mẫu có Ngày -1): chưa có bản chạy riêng. Màn hình giữ bản khóa này.
        val runId = Courses.add(ctx, 2, today + 5, remind = false)
        val stale = db.runs().get(runId)!!
        assertEquals(0L, stale.copyId)
        // Khóa bắt đầu (như qua 0 giờ): bản chạy riêng được tạo trong cơ sở dữ liệu.
        db.runs().update(stale.copy(startDay = today - 3))
        Courses.ensureCopies(ctx)
        val copyId = db.runs().get(runId)!!.copyId
        assertTrue(copyId > 0)
        Courses.changeDay(ctx, stale, 4)
        val now = db.runs().get(runId)!!
        assertEquals(copyId, now.copyId)
        assertEquals(today - 4, now.startDay)
        assertEquals(copyId, Plan.of(ctx, LocalDate.now()).main.program.id)
    }

    // ───────── Mục 25 ─────────

    /**
     * Xóa hai ngày liên tiếp khi màn chưa kịp đọc lại chương trình (cùng một bản cũ): số ngày, nhãn ngày, ngày bắt đầu khóa
     * và chuông vẫn đúng.
     */
    @Test fun deletingTwoDaysInARowWithAStaleProgramKeepsLabelsAndStart() = runBlocking<Unit> {
        val id = ProgramOps.create(ctx, "Khóa thử xóa ngày", isCourse = true).also { made += it }
        repeat(4) { ProgramOps.insertDay(ctx, db.programs().get(id)!!, Int.MAX_VALUE) }
        for (d in 0 until 5) {
            ProgramOps.renameDay(ctx, db.programs().get(id)!!, d, "L$d")
            db.bells().insert(Bell(hour = 5 + d, minute = 0, name = "B$d", ringtoneId = 1, programId = id, day = d))
        }
        ProgramOps.setStart(ctx, db.programs().get(id)!!, 2)
        val stale = db.programs().get(id)!!
        assertEquals(listOf("L0", "L1", "L2", "L3", "L4"), stale.labels())
        ProgramOps.deleteDay(ctx, stale, 0)
        ProgramOps.deleteDay(ctx, stale, 0)
        val p = db.programs().get(id)!!
        assertEquals(3, p.dayCount)
        assertEquals(listOf("L2", "L3", "L4"), p.labels())
        assertEquals(0, p.startIndex)
        assertEquals(listOf("B2", "B3", "B4"), (0 until 3).map { d -> db.bells().day(id, d).single().name })
    }

    /** Lần 3c: bấm "Thêm ngày" nhiều lần thật nhanh (các lần chạy chồng lên nhau) vẫn thêm đủ ngày, nhãn đúng số ngày. */
    @Test fun addingDaysAtTheSameTimeAddsEveryDay() = runBlocking<Unit> {
        val id = ProgramOps.create(ctx, "Khóa thử thêm ngày nhanh", isCourse = true).also { made += it }
        val before = db.programs().get(id)!!
        (1..5).map { async(Dispatchers.IO) { ProgramOps.insertDay(ctx, before, Int.MAX_VALUE) } }.awaitAll()
        val p = db.programs().get(id)!!
        assertEquals(before.dayCount + 5, p.dayCount)
    }
}
