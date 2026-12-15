package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.data.TodayEdit
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.TodayScreen
import java.time.LocalDate

/** Bản 1.2, việc 20 và 22: Hôm nay hiện tên mới của chương trình gốc, dòng dưới chỉ còn ngày. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TodayNameTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val today get() = LocalDate.now()
    private var oldName: String? = null

    @After fun clean() = runBlocking {
        db.programs().overrides().forEach { Courses.dropProgram(db, it.id) }
        oldName?.let { n -> db.programs().get(Seed.DEFAULT_ID)?.let { db.programs().update(it.copy(name = n)) } }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
    }

    /** Việc 20: hôm nay đã sửa riêng (có bản sao), đổi tên chương trình gốc thì Hôm nay hiện tên mới. */
    @Test fun renameDefaultShowsNewNameEvenWhenTodayWasEdited() = runBlocking {
        Lang.set(ctx, Lang.VI)
        val main = Plan.of(ctx, today).main
        val b = db.bells().day(main.program.id, main.day).first()
        val (o, n) = TodayEdit.toToday(ctx, main.program, today.toEpochDay(), b, b.copy(name = b.name + " (hôm nay)"))
        BellOps.direct(ctx, o, n)
        assertEquals(Seed.DEFAULT_ID, Plan.of(ctx, today).main.program.runOf)
        val src = db.programs().get(Seed.DEFAULT_ID)!!
        oldName = src.name
        db.programs().update(src.copy(name = "Tên mới của chương trình"))
        val now = Plan.of(ctx, today).main
        assertTrue(now.title, now.title.contains("Tên mới của chương trình"))
        assertEquals("Tên mới của chương trình", now.courseName)
    }

    /** Việc 22: dòng dưới tên chỉ còn ngày, không còn chữ "Chế độ mặc định". */
    @Test fun subLineShowsOnlyTheDate() {
        Lang.set(ctx, Lang.VI)
        val n: () -> Unit = {}
        rule.setContent { ChuongTheme(1) { TodayScreen(n, {}, n, n, n, n, {}) } }
        val date = Lang.shortDate(today)
        rule.waitUntil(10_000) { rule.onAllNodesWithText(date).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(date).onFirst().assertExists()
        rule.onAllNodesWithText("Chế độ mặc định", substring = true).assertCountEquals(0)
    }
}
