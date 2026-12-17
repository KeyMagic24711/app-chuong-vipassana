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

    // ───────── Cách tính ─────────

    /** Ví dụ của anh: "Kết thúc lúc 05:10" bài 15 phút phát 04:55–05:10, đè lên chuông 05:00. */
    @Test fun endTimeBellOverlapsTheNextOne() {
        val chant = Bell(id = 2, hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951, parts = endAt)
        val sit = Bell(id = 1, hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952)
        val hits = Overlap.hits(listOf(sit, chant), dur, 0)
        assertEquals(setOf(2L), hits.keys)
        assertEquals("Chuông này phát 04:55–05:10, đè lên chuông 05:00 Thiền sáng. Đến 05:00 chuông này sẽ bị cắt.", Overlap.text(hits.getValue(2)))
        Lang.set(app, Lang.EN)
        assertEquals("This bell plays 04:55–05:10 and runs into the 05:00 Thiền sáng bell. At 05:00 this bell will be cut off.", Overlap.text(hits.getValue(2)))
        Lang.set(app, Lang.VI)
    }

    /** Không đè: chuông sau bắt đầu đúng lúc chuông trước xong; chuông đang tắt không tính. Chuông sau bắt đầu sớm hơn 1 phút thì có. */
    @Test fun noWarningWithoutRealOverlap() {
        val a = Bell(id = 1, hour = 5, minute = 0, name = "A", ringtoneId = 951)
        assertTrue(Overlap.hits(listOf(a, Bell(id = 2, hour = 5, minute = 15, name = "B", ringtoneId = 952)), dur, 0).isEmpty())
        assertTrue(Overlap.hits(listOf(a, Bell(id = 2, hour = 5, minute = 10, name = "B", ringtoneId = 952, enabled = false)), dur, 0).isEmpty())
        assertEquals(setOf(1L), Overlap.hits(listOf(a, Bell(id = 2, hour = 5, minute = 14, name = "B", ringtoneId = 952)), dur, 0).keys)
    }

    /** Hai chuông cùng bắt đầu một giây: chuông kêu trước (id nhỏ) bị chuông kia cắt ngay, có dấu. */
    @Test fun sameSecondStartWarnsTheBellThatRingsFirst() {
        val chant = Bell(id = 5, hour = 5, minute = 15, name = "Tụng", ringtoneId = 951, parts = endAt) // phát 05:00–05:15
        val sit = Bell(id = 3, hour = 5, minute = 0, name = "Thiền", ringtoneId = 952)
        val hits = Overlap.hits(listOf(sit, chant), dur, 0)
        assertEquals(setOf(3L), hits.keys)
        assertEquals(5L, hits.getValue(3).by.id)
    }

    // ───────── Dấu ⚠ ở màn chương trình ─────────

    @Test fun programScreenShowsMarkAndExplains() {
        add(Bell(hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952))
        add(Bell(hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951, parts = endAt))
        add(Bell(hour = 6, minute = 30, name = "Ăn sáng", ringtoneId = 952))
        rule.setContent { ChuongTheme(1) { ProgramScreen(pid, {}, {}, {}, { _, _ -> }, {}, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("overlap-warn").fetchSemanticsNodes().isNotEmpty() }
        // Chỉ một dấu: ở chuông Tụng kinh sáng (chuông sẽ bị cắt).
        rule.onAllNodesWithTag("overlap-warn").assertCountEquals(1)
        rule.onNodeWithContentDescription("Chuông đè giờ").performClick()
        rule.onNodeWithText("Chuông này phát 04:55–05:10, đè lên chuông 05:00 Thiền sáng. Đến 05:00 chuông này sẽ bị cắt.").assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onAllNodesWithText("Đã hiểu").assertCountEquals(0)
    }

    /** Thẻ chuông (dùng chung cho màn chương trình và Hôm nay): có lời giải thích thì có dấu, không thì không. */
    @Test fun bellCardMarkOnlyWhenOverlapping() {
        val b = Bell(id = 7, hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951)
        var warn by androidx.compose.runtime.mutableStateOf<String?>(null)
        rule.setContent { ChuongTheme(1) { BellCard(b, "Bài tụng 15 phút", false, {}, {}, {}, {}, warn = warn) } }
        rule.onAllNodesWithTag("overlap-warn").assertCountEquals(0)
        warn = "Chuông này phát 04:55–05:10, đè lên chuông 05:00 Thiền sáng. Đến 05:00 chuông này sẽ bị cắt."
        rule.waitForIdle()
        rule.onAllNodesWithTag("overlap-warn").assertCountEquals(1)
    }

    // ───────── Hộp cảnh báo khi bấm Lưu ─────────

    private fun edit(b: Bell, done: IntArray) {
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(bellId = b.id), { done[0]++ }, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("bell-time") and hasText("%02d:%02d".format(b.hour, b.minute).let { if (b.parts == endAt) "04:55" else it })).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun saveAsksChangeTimeOrSaveAnyway() {
        add(Bell(hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952))
        val chant = add(Bell(hour = 5, minute = 10, name = "Tụng kinh sáng", ringtoneId = 951, parts = endAt))
        val done = IntArray(1)
        edit(chant, done)
        rule.onNodeWithText("Lưu").performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Vẫn lưu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Chuông đè giờ").assertExists()
        rule.onNodeWithText("Chuông này phát 04:55–05:10, đè lên chuông 05:00 Thiền sáng. Đến 05:00 chuông này sẽ bị cắt.").assertExists()
        // Sửa giờ: đóng hộp, ở lại màn sửa, chưa lưu.
        rule.onNodeWithText("Sửa giờ").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Vẫn lưu").assertCountEquals(0)
        assertEquals(0, done[0])
        // Bấm Lưu lần nữa rồi Vẫn lưu: lưu như thường, không cấm.
        rule.onNodeWithText("Lưu").performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Vẫn lưu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Vẫn lưu").performClick()
        rule.waitUntil(10_000) { done[0] == 1 }
        assertNotNull(runBlocking { db.bells().get(chant.id) })
    }

    /** Chuông đang sửa bắt đầu khi chuông khác còn phát: lời ghi nói rõ chuông kia bị cắt lúc nào. */
    @Test fun saveWarnsWhenThisBellCutsAnother() {
        add(Bell(hour = 4, minute = 50, name = "Tụng kinh", ringtoneId = 951)) // phát 04:50–05:05
        val sit = add(Bell(hour = 4, minute = 55, name = "Thiền sáng", ringtoneId = 952))
        val done = IntArray(1)
        edit(sit, done)
        rule.onNodeWithText("Lưu").performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Vẫn lưu").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Chuông 04:50 Tụng kinh phát 04:50–05:05, bị chuông này đè lên. Đến 04:55 chuông 04:50 Tụng kinh sẽ bị cắt.").assertExists()
        rule.onNodeWithText("Vẫn lưu").performClick()
        rule.waitUntil(10_000) { done[0] == 1 }
    }

    /** Không đè thì bấm Lưu là lưu ngay, không có hộp. */
    @Test fun saveWithoutOverlapHasNoDialog() {
        add(Bell(hour = 5, minute = 0, name = "Thiền sáng", ringtoneId = 952))
        val later = add(Bell(hour = 6, minute = 0, name = "Ăn sáng", ringtoneId = 952))
        val done = IntArray(1)
        edit(later, done)
        rule.onNodeWithText("Lưu").performScrollTo().performClick()
        rule.waitUntil(10_000) { done[0] == 1 }
        rule.onAllNodesWithText("Chuông đè giờ").assertCountEquals(0)
    }
}
