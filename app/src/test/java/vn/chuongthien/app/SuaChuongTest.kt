package vn.chuongthien.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.EditBellScreen
import vn.chuongthien.app.ui.EditTarget
import vn.chuongthien.app.ui.MainActivity
import vn.chuongthien.app.ui.TodayRetarget
import java.time.LocalDate

/** Bản 1.3.1, Bước 6: mục 5 (tên trống ghi "Chuông"), mục 8 (bấm Lưu sau 0:00), mục 19 (bấm thông báo khi đang sửa dở). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w400dp-h1600dp-mdpi")
class SuaChuongTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private var pid = 0L

    @Before fun up() = runBlocking {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).locked = emptySet()
        pid = db.programs().insert(Program(name = "Thử sửa chuông 1.3.1", isCourse = false, dayCount = 1))
        Plan.setDefault(ctx, pid)
    }

    @After fun down() = runBlocking {
        db.programs().overrides().forEach { vn.chuongthien.app.data.Courses.dropProgram(db, it.id) }
        db.programs().all().filter { it.runOf == pid }.forEach { vn.chuongthien.app.data.Courses.dropProgram(db, it.id) }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
        db.bells().deleteProgram(pid)
        db.programs().get(pid)?.let { db.programs().delete(it) }
        Prefs(ctx).locked = vn.chuongthien.app.data.Act.DEFAULTS
    }

    private fun bell(name: String, h: Int = 5, m: Int = 0) = runBlocking { db.bells().insert(Bell(hour = h, minute = m, name = name, ringtoneId = 1, programId = pid)) }

    /** Mục 5: tên dạng cũ "Chuông HH:MM" đổi thành "Chuông"; tên khác giữ; đổi giờ không đổi tên. */
    @Test fun oldAutoNamesBecomePlainBell() = runBlocking<Unit> {
        val a = bell("Chuông 05:30", 6, 0)
        val e = bell("Bell 05:30", 7, 15)
        val k = bell("Thiền sáng 05:30", 7, 20)
        assertTrue(BellOps.isAutoName("Chuông"))
        assertTrue(BellOps.isAutoName("Bell"))
        assertTrue(BellOps.fixAutoNames(ctx) >= 2)
        assertEquals("Chuông", db.bells().get(a)!!.name)
        assertEquals("Bell", db.bells().get(e)!!.name)
        assertEquals("Thiền sáng 05:30", db.bells().get(k)!!.name)
        db.bells().update(db.bells().get(a)!!.copy(hour = 9))
        BellOps.fixAutoNames(ctx)
        assertEquals("Chuông", db.bells().get(a)!!.name)
    }

    /** Mục 5: để trống ô Tên thì lưu tên "Chuông", ô Tên ghi gợi ý "Để trống: Chuông". */
    @Test fun emptyNameSavesAsBell() {
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(programId = pid), {}, {}) } }
        rule.waitMain { rule.onAllNodesWithText("Để trống: Chuông").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Lưu").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain { runBlocking { db.bells().program(pid) }.isNotEmpty() }
        assertEquals("Chuông", runBlocking { db.bells().program(pid) }.single().name)
    }

    /** Mục 8: chuông mở sửa từ Hôm nay của hôm qua, Lưu sau 0:00 thì áp dụng cho chuông tương ứng hôm nay. */
    @Test fun savingAfterMidnightTargetsToday() = runBlocking<Unit> {
        val today = LocalDate.now()
        val b = db.bells().get(bell("Thiền sáng"))!!
        val (o, n) = TodayRetarget.of(ctx, b, b.copy(name = "Thiền sáng mới"), today)!!
        assertEquals(b.id, o!!.id)
        assertEquals(b.id, n.id)
        assertEquals("Thiền sáng mới", n.name)
        // Chuông hôm qua không còn trong lịch hôm nay: thêm chuông mới vào ngày hôm nay.
        val gone = b.copy(id = 9_999_999, hour = 3, name = "Không có hôm nay")
        val (o2, n2) = TodayRetarget.of(ctx, gone, gone, today)!!
        assertNull(o2)
        assertEquals(0L, n2.id)
        assertEquals(pid, n2.programId)
    }

    /** Mục 8: bấm Lưu khi đã sang ngày khác ngày mở màn thì hỏi (hộp M4). */
    @Test fun savingAfterMidnightAsks() {
        val id = bell("Thiền sáng")
        val yesterday = LocalDate.now().minusDays(1).toEpochDay()
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(bellId = id, programId = pid, date = yesterday), {}, {}) } }
        rule.waitMain { rule.onAllNodes(hasSetTextAction() and hasText("Thiền sáng")).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasSetTextAction() and hasText("Thiền sáng"))[0].performTextReplacement("Thiền sáng sửa")
        rule.onNodeWithText("Lưu").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain { rule.onAllNodesWithText("Đã sang ngày mới").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Ở lại").performClick()
        rule.waitForIdle()
        assertEquals("Thiền sáng", runBlocking { db.bells().get(id) }!!.name)
    }
}

/** Mục 19: bấm thông báo khi đang sửa dở chuông thì hỏi như nút Home, không bỏ thay đổi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class ThongBaoKhiSuaTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun notificationWhileEditingAsksFirst() {
        Lang.set(ctx, Lang.VI); Prefs(ctx).locked = emptySet()
        ctx.getSharedPreferences("ui", 0).edit().putBoolean("seenCheck", true).commit()
        try {
            ActivityScenario.launch(MainActivity::class.java).use { sc ->
                rule.waitMain { rule.onAllNodesWithContentDescription("Thêm chuông").fetchSemanticsNodes().isNotEmpty() }
                rule.onAllNodesWithContentDescription("Thêm chuông")[0].performSemanticsAction(SemanticsActions.OnClick)
                rule.waitMain { rule.onAllNodesWithText("Để trống: Chuông").fetchSemanticsNodes().isNotEmpty() }
                rule.onAllNodes(hasSetTextAction() and hasText("Để trống: Chuông"))[0].performTextInput("Đang sửa dở")
                rule.waitForIdle()
                sc.onActivity { it.openFromNotification(Maint.SCREEN_RESUME) }
                rule.waitMain { rule.onAllNodesWithText("Chưa lưu thay đổi").fetchSemanticsNodes().isNotEmpty() }
                rule.onNodeWithText("Ở lại").performClick()
                rule.waitForIdle()
                // Vẫn ở màn sửa, chữ đang gõ còn nguyên.
                assertTrue(rule.onAllNodesWithText("Đang sửa dở").fetchSemanticsNodes().isNotEmpty())
            }
        } finally { Prefs(ctx).locked = vn.chuongthien.app.data.Act.DEFAULTS }
    }
}
