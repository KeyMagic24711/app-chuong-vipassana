package vn.chuongthien.app

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.data.*
import vn.chuongthien.app.ui.*

/** Bản 1.6b, Bước 2, các màn: ngày cuối, thêm bớt ngày, ô gõ ngày, hỏi bỏ chuông đầu. Có chụp ảnh để so với Mẫu 21, 24, 29. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w392dp-h850dp-420dpi")
class Ban16bBuoc2UiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private val today get() = Courses.today()

    @After fun clean() {
        runBlocking {
            db.runs().all().forEach { Courses.delete(ctx, it) }
            db.programs().all().filter { it.id > 2L }.forEach { Courses.dropProgram(db, it.id) }
            db.programs().get(2)?.let { db.programs().update(Presets.withLastDayCut(it, 480)) }
            Plan.setDefault(ctx, Seed.DEFAULT_ID)
        }
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    private fun shot(name: String) { rule.onAllNodes(isRoot()).onLast().captureRoboImage("${System.getProperty("shots.dir")}/b2-$name.png") }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(t: String) = rule.waitMain(10_000) { has(t) }
    private fun SemanticsNodeInteraction.click() = performSemanticsAction(SemanticsActions.OnClick)
    private fun show(c: @androidx.compose.runtime.Composable () -> Unit) {
        Prefs(ctx).locked = emptySet(); Prefs(ctx).askPassword = false
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { Box(Modifier.fillMaxSize().background(pal.bg)) { c() } } }
    }

    @Test fun templateScreenLastDay() {
        show { ProgramScreen(2, {}, {}, {}, { _, _ -> }, {}, {}) }
        wait("Kiểu ngày")
        assertFalse("1.6c, B5: ngày cuối không hiện ở đầu màn", has("về chuông ngày thường"))
        rule.onNodeWithText("Bắt đầu").assertExists()
        assertFalse(has("Ngày bắt đầu khóa"))
        rule.onAllNodesWithContentDescription("Bớt ngày cuối").assertCountEquals(0)
        shot("mau-khoa")
        rule.onNodeWithContentDescription("Tùy chọn chương trình").click()
        wait("Từ 08:00 về chuông ngày thường")
        rule.onNodeWithText("Ngày cuối của khóa").performScrollTo().click()
        wait("Cả ngày theo khóa")
        shot("ngay-cuoi")
        rule.onNodeWithContentDescription("Muộn hơn 15 phút").click()
        wait("Từ 08:15 chạy lại ngày thường")
        rule.onNodeWithText("Lưu").click()
        rule.waitMain(10_000) { runBlocking { Presets.lastDayCut(db.programs().get(2)!!) == 495 } }
        // Thêm, bớt ngày nằm trong ⋮.
        rule.onNodeWithContentDescription("Tùy chọn chương trình").click()
        wait("Từ 08:15 về chuông ngày thường")
        wait("Thêm, bớt ngày")
        rule.onNodeWithText("Thêm, bớt ngày").performScrollTo().performClick()
        rule.waitMain(10_000) { rule.onAllNodesWithContentDescription("Bớt ngày cuối").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun typingTheArrivalDay() {
        show { AddRunScreen(0, {}) }
        wait("Ngày nhập khóa (Ngày 0)")
        val f = rule.onNodeWithTag("start-date")
        f.performTextReplacement("06/01")
        wait("Gõ thêm năm")
        rule.onNodeWithText("Lưu").assertIsNotEnabled()
        shot("thieu-nam")
        f.performTextReplacement("06/01/2027".replace("2027", "${java.time.LocalDate.now().year + 1}"))
        wait(", xong khóa")
        rule.waitMain(10_000) { !has("Gõ thêm năm") }
        rule.onNodeWithText("Lưu").assertIsEnabled()
        shot("xep-khoa")
        rule.onNodeWithText("Lưu").click()
        rule.waitMain(10_000) { runBlocking { db.runs().all().size == 1 } }
        assertEquals(6, java.time.LocalDate.ofEpochDay(runBlocking { db.runs().all().single() }.startDay).dayOfMonth)
    }

    @Test fun joiningTheLastDayAsksToSkipBells() {
        val one = runBlocking {
            Courses.add(ctx, 2, today + 5, false)
            Presets.install(ctx, "khoa-1-ngay").first.also { id -> db.programs().all().filter { it.isCourse && it.id != id }.forEach { p -> db.programs().update(p.copy(isCourse = p.id == 2L)) } }
        }
        show { AddRunScreen(0, {}, today + 16) }
        wait("Chương trình chuông")
        rule.onNodeWithText("13 ngày", substring = true).performClick()
        wait("Chương trình dùng cho khóa thiền")
        rule.onAllNodesWithText("Khóa 1 ngày").onLast().performClick()
        rule.onNodeWithText("Chọn").performClick()
        wait("app hỏi bỏ 3 chuông đầu bị trùng")
        shot("noi-ngay-cuoi")
        rule.onNodeWithText("Lưu").click()
        wait("Bỏ 3 chuông đầu bị trùng?")
        shot("hoi-bo-chuong")
        rule.onNodeWithText("Bỏ 3 chuông và lưu").click()
        rule.waitMain(10_000) { runBlocking { db.runs().all().size == 2 } }
        assertEquals(530, runBlocking { db.runs().all().first { it.programId == one } }.let { Courses.cutOf(it, today + 16) })
    }

    @Test fun pendingCardLook() {
        runBlocking { Courses.startNow(ctx, 2, 5) }
        val b = runBlocking { db.bells().day(2, 9).first().also { db.bells().update(it.copy(minute = it.minute + 1)) } }
        show { ProgramScreen(2, {}, {}, {}, { _, _ -> }, {}, {}) }
        wait("Bạn vừa sửa mẫu này")
        shot("khung-ap-dung")
        rule.onNodeWithContentDescription("Bỏ qua").performClick()
        rule.waitMain(10_000) { !has("Bạn vừa sửa mẫu này") }
        runBlocking { db.bells().update(b) }
    }
}
