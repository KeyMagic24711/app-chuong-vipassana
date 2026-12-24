package vn.chuongthien.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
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
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Overlap
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.ui.BellCard
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.EditBellScreen
import vn.chuongthien.app.ui.EditTarget
import vn.chuongthien.app.ui.ProgramScreen

/**
 * Mục 7 bổ sung (anh chốt 17/12/2026, mockup `ban-giao/mockup-v1.3/canh-bao-chuong-de-gio.html`): chuông có giờ phát thật
 * (tính cả "Kết thúc lúc" và độ dài bài) đè lên chuông khác cùng ngày thì có dấu ⚠ ở màn chương trình và Hôm nay, bấm vào
 * thì giải thích; bấm Lưu thì hỏi "Sửa giờ" / "Vẫn lưu", không cấm lưu. Vẫn giữ cách 1: chuông sau cắt chuông trước.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class DeGioTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(app)

    private val fifteen = Ringtone(id = 951, name = "Bài tụng 15 phút", uri = "raw:a", durationMs = 15 * 60_000L)
    private val short = Ringtone(id = 952, name = "1 tiếng 12 giây", uri = "raw:b", durationMs = 12_000L)
    private val durs = mapOf(951L to 15 * 60_000L, 952L to 12_000L)
    private val dur: (Long) -> Long = { durs[it] ?: 0L }
    private val endAt = Ext(Ext.ONE, listOf(Part(listOf(listOf(951L)), timing = Part.END))).toJson()
    private var pid = 0L

    @Before fun up() {
        Lang.set(app, Lang.VI)
        pid = runBlocking {
            val have = db.ringtones().all().map { it.id }.toSet()
            listOf(fifteen, short).filter { it.id !in have }.forEach { db.ringtones().insert(it) }
            db.programs().insert(Program(name = "Thử đè giờ", isCourse = false, dayCount = 1))
        }
    }

    @After fun down() = runBlocking {
        db.bells().deleteProgram(pid)
        db.programs().get(pid)?.let { db.programs().delete(it) }
        Unit
    }

    private fun add(b: Bell): Bell = runBlocking { b.copy(id = db.bells().insert(b.copy(programId = pid))) }

    // ───────── Cách tính và lời ghi (câu anh chốt 17/12/2026) ─────────

    private val mark = "Phát 04:55–05:10, trùng với Thiền sáng (05:00) — chuông phát sau sẽ tự ngắt chuông trước."
    private val markOther = "Phát 05:00, trùng với Tụng kinh sáng (04:55–05:10) — chuông phát sau sẽ tự ngắt chuông trước."

    /** Ví dụ của anh: "Kết thúc lúc 05:10" bài 15 phút phát 04:55–05:10, trùng chuông 05:00 (bài dưới 1 phút: chỉ ghi giờ bắt đầu). */
    @Test fun endTimeBellOverlapsAndBothBellsAreMarked() {
        val chant = Bell(id = 2, hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951, parts = endAt)
        val sit = Bell(id = 1, hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952)
        val marks = Overlap.marks(listOf(sit, chant), dur, 0)
        // Cùng một câu cho chuông bị cắt và chuông cắt: cả hai đều có dấu.
        assertEquals(setOf(1L, 2L), marks.keys)
        assertEquals(listOf(mark), marks.getValue(2))
        assertEquals(listOf(markOther), marks.getValue(1))
        Lang.set(app, Lang.EN)
        assertEquals(listOf("Plays 04:55–05:10, overlaps Thiền sáng (05:00) — the bell that plays later will cut off the earlier one."),
            Overlap.marks(listOf(sit, chant), dur, 0).getValue(2))
        Lang.set(app, Lang.VI)
    }

    /** Không trùng: chuông sau bắt đầu đúng lúc chuông trước xong; chuông đang tắt không tính. Bắt đầu sớm hơn 1 phút thì trùng. */
    @Test fun noWarningWithoutRealOverlap() {
        val a = Bell(id = 1, hour = 5, minute = 0, name = "A", ringtoneId = 951)
        assertTrue(Overlap.marks(listOf(a, Bell(id = 2, hour = 5, minute = 15, name = "B", ringtoneId = 952)), dur, 0).isEmpty())
        assertTrue(Overlap.marks(listOf(a, Bell(id = 2, hour = 5, minute = 10, name = "B", ringtoneId = 952, enabled = false)), dur, 0).isEmpty())
        assertEquals(setOf(1L, 2L), Overlap.marks(listOf(a, Bell(id = 2, hour = 5, minute = 14, name = "B", ringtoneId = 952)), dur, 0).keys)
    }

    /** Hai chuông cùng bắt đầu một giây cũng là trùng. */
    @Test fun sameSecondStartIsAnOverlap() {
        val chant = Bell(id = 5, hour = 5, minute = 15, name = "Tụng", ringtoneId = 951, parts = endAt) // phát 05:00–05:15
        val sit = Bell(id = 3, hour = 5, minute = 0, name = "Thiền", ringtoneId = 952)
        val marks = Overlap.marks(listOf(sit, chant), dur, 0)
        assertEquals(setOf(3L, 5L), marks.keys)
        assertEquals(listOf("Phát 05:00, trùng với Tụng (05:00–05:15) — chuông phát sau sẽ tự ngắt chuông trước."), marks.getValue(3))
    }

    /** Trùng nhiều chuông: mỗi chuông kia một dòng, theo giờ. */
    @Test fun oneLinePerOtherBell() {
        val long = Bell(id = 1, hour = 5, minute = 0, name = "Tụng dài", ringtoneId = 951) // 05:00–05:15
        val b = Bell(id = 2, hour = 5, minute = 5, name = "Chuông B", ringtoneId = 952)
        val c = Bell(id = 3, hour = 5, minute = 10, name = "Chuông C", ringtoneId = 952)
        assertEquals(listOf(
            "Phát 05:00–05:15, trùng với Chuông B (05:05) — chuông phát sau sẽ tự ngắt chuông trước.",
            "Phát 05:00–05:15, trùng với Chuông C (05:10) — chuông phát sau sẽ tự ngắt chuông trước.",
        ), Overlap.marks(listOf(c, b, long), dur, 0).getValue(1))
        assertEquals(listOf(
            "Chuông này phát 05:00–05:15, trùng giờ với Chuông B (05:05). Khi hai chuông trùng giờ, chuông phát sau sẽ tự ngắt chuông trước.",
            "Chuông này phát 05:00–05:15, trùng giờ với Chuông C (05:10). Khi hai chuông trùng giờ, chuông phát sau sẽ tự ngắt chuông trước.",
        ), Overlap.forDraft(long, listOf(b, c), dur, 0))
    }

    // ───────── Dấu ⚠ ở màn chương trình ─────────

    @Test fun programScreenShowsMarkAndExplains() {
        add(Bell(hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952))
        add(Bell(hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951, parts = endAt))
        add(Bell(hour = 6, minute = 30, name = "Ăn sáng", ringtoneId = 952))
        rule.setContent { ChuongTheme(1) { ProgramScreen(pid, {}, {}, {}, { _, _ -> }, {}, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("overlap-warn").fetchSemanticsNodes().isNotEmpty() }
        // Hai dấu: Thiền sáng và Tụng kinh sáng; Ăn sáng không có.
        rule.onAllNodesWithTag("overlap-warn").assertCountEquals(2)
        // Thẻ Thiền sáng (05:00) đứng trước.
        rule.onAllNodesWithContentDescription("Chuông trùng giờ")[0].performClick()
        rule.onNodeWithText(markOther).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onAllNodesWithText("Đã hiểu").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Chuông trùng giờ")[1].performClick()
        rule.onNodeWithText(mark).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
    }

    /** Thẻ chuông (dùng chung cho màn chương trình và Hôm nay): có lời thì có dấu, không thì không. */
    @Test fun bellCardMarkOnlyWhenOverlapping() {
        val b = Bell(id = 7, hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951)
        var warn by androidx.compose.runtime.mutableStateOf<List<String>?>(null)
        rule.setContent { ChuongTheme(1) { BellCard(b, "Bài tụng 15 phút", false, {}, {}, {}, {}, warn = warn) } }
        rule.onAllNodesWithTag("overlap-warn").assertCountEquals(0)
        warn = emptyList()
        rule.waitForIdle()
        rule.onAllNodesWithTag("overlap-warn").assertCountEquals(0)
        warn = listOf(mark)
        rule.waitForIdle()
        rule.onAllNodesWithTag("overlap-warn").assertCountEquals(1)
    }

    // ───────── Hộp cảnh báo khi bấm Lưu ─────────

    /**
     * Chờ việc lưu xong. Lưu chuông chạy qua luồng chính (withContext(Main)); dưới Robolectric luồng chính chỉ chạy khi test
     * cho nó rảnh (waitForIdle), còn waitUntil với điều kiện không đọc màn hình thì không làm việc đó (lỗi Kiểm thử run 49972460593).
     */
    private fun waitFor(cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!cond()) {
            assertTrue("Quá 10 giây vẫn chưa lưu xong", System.currentTimeMillis() < end)
            rule.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun edit(b: Bell, done: IntArray) {
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(bellId = b.id), { done[0]++ }, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("bell-time") and hasText("%02d:%02d".format(b.hour, b.minute).let { if (b.parts == endAt) "04:55" else it })).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun saveAsksChangeTimeOrSaveAnyway() {
        add(Bell(hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952))
        val chant = add(Bell(hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951, parts = endAt))
        val done = IntArray(1)
        edit(chant, done)
        rule.onNodeWithText("Lưu").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Vẫn lưu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Chuông trùng giờ").assertExists()
        rule.onNodeWithText("Chuông này phát 04:55–05:10, trùng giờ với Thiền sáng (05:00). Khi hai chuông trùng giờ, chuông phát sau sẽ tự ngắt chuông trước.").assertExists()
        // Sửa giờ: đóng hộp, ở lại màn sửa, chưa lưu.
        rule.onNodeWithText("Sửa giờ").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Vẫn lưu").assertCountEquals(0)
        assertEquals(0, done[0])
        // Bấm Lưu lần nữa rồi Vẫn lưu: lưu như thường, không cấm.
        rule.onNodeWithText("Lưu").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Vẫn lưu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Vẫn lưu").performClick()
        waitFor { done[0] == 1 }
        assertNotNull(runBlocking { db.bells().get(chant.id) })
    }

    /** Chuông đang sửa bắt đầu khi chuông khác còn phát (chuông này cắt chuông kia): cùng một câu. */
    @Test fun saveWarnsWhenThisBellCutsAnother() {
        add(Bell(hour = 4, minute = 50, name = "Tụng kinh", ringtoneId = 951)) // phát 04:50–05:05
        val sit = add(Bell(hour = 4, minute = 55, name = "Thiền sáng", ringtoneId = 952))
        val done = IntArray(1)
        edit(sit, done)
        rule.onNodeWithText("Lưu").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Vẫn lưu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Chuông này phát 04:55, trùng giờ với Tụng kinh (04:50–05:05). Khi hai chuông trùng giờ, chuông phát sau sẽ tự ngắt chuông trước.").assertExists()
        rule.onNodeWithText("Vẫn lưu").performClick()
        waitFor { done[0] == 1 }
    }

    /** Không đè thì bấm Lưu là lưu ngay, không có hộp. */
    @Test fun saveWithoutOverlapHasNoDialog() {
        add(Bell(hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952))
        val later = add(Bell(hour = 6, minute = 0, name = "Ăn sáng", ringtoneId = 952))
        val done = IntArray(1)
        edit(later, done)
        rule.onNodeWithText("Lưu").performClick()
        waitFor { done[0] == 1 }
        rule.onAllNodesWithText("Chuông trùng giờ").assertCountEquals(0)
    }
}
