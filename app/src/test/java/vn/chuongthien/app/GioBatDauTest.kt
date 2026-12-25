package vn.chuongthien.app

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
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
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.EditBellScreen
import vn.chuongthien.app.ui.EditTarget
import vn.chuongthien.app.ui.ExtEditor

/**
 * Góp ý anh Việt khi soát bản thử thu7 (16/12/2026):
 * ô giờ to ở màn sửa chuông là lúc nhạc bắt đầu kêu (cách A); gõ ô to thì dời cả bộ chuông, có dòng ghi chú luôn hiện;
 * phần sau chọn "Phát lúc…"/"Kết thúc lúc…" thì tự điền giờ sớm nhất không chồng phần trước.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GioBatDauTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    @Before fun vi() = Lang.set(app, Lang.VI)

    private val durs = mapOf(1L to 180_000L, 2L to 40 * 60_000L, 3L to 200_000L, 4L to 90_000L, 5L to 300_000L)
    private val dur: (Long) -> Long = { durs[it] ?: 0L }
    private fun bell(h: Int, m: Int) = Bell(hour = h, minute = m, name = "", ringtoneId = 1)
    private fun sec(h: Int, m: Int) = h * 3600 + m * 60

    /** Giờ sớm nhất: Phát lúc = lúc phần trước xong; Kết thúc lúc = lúc đó cộng độ dài phần này; làm tròn lên phút. */
    @Test fun earliestTimeDoesNotOverlap() {
        val ext = Ext(Ext.COMBO, listOf(Part(listOf(listOf(1L))), Part(listOf(listOf(2L)), timing = Part.AFTER)))
        // Phần 1 dài 3 phút bắt đầu 4:00, Phần 2 dài 40 phút.
        assertEquals(sec(4, 3), Timeline.earliestSec(bell(4, 0), ext, dur, 0, 1, Part.START))
        assertEquals(sec(4, 43), Timeline.earliestSec(bell(4, 0), ext, dur, 0, 1, Part.END))
        // Phần 1 dài 3:20 thì làm tròn lên 4:04.
        val odd = ext.copy(parts = listOf(Part(listOf(listOf(3L))), ext.parts[1]))
        assertEquals(sec(4, 4), Timeline.earliestSec(bell(4, 0), odd, dur, 0, 1, Part.START))
        // Phần trước đổi theo ngày: lấy bài dài nhất (40 phút), để ngày nào cũng không chồng.
        val rot = Ext(Ext.COMBO, listOf(Part(listOf(listOf(1L), listOf(2L)), rotate = true), Part(listOf(listOf(1L)), timing = Part.AFTER)))
        assertEquals(sec(4, 40), Timeline.earliestSec(bell(4, 0), rot, dur, 0, 1, Part.START))
    }

    /** Dời cả bộ: mọi giờ cùng dời một khoảng, khoảng lặng giữa các phần giữ nguyên. */
    @Test fun shiftMovesEverythingKeepingGaps() {
        val ext = Ext(Ext.COMBO, listOf(
            Part(listOf(listOf(4L))),
            Part(listOf(listOf(5L)), timing = Part.END, sec = sec(18, 0)),
            Part(listOf(listOf(1L)), timing = Part.AFTER),
        ))
        val b = bell(17, 50)
        val before = Timeline.of(b, ext, dur, 0)
        val r = Timeline.shift(b, ext, dur, 0, 60)!!
        assertEquals(18 to 50, r.hour to r.minute)
        assertEquals(sec(19, 0), r.ext!!.parts[1].sec)
        assertEquals(Part.AFTER, r.ext!!.parts[2].timing)
        val after = Timeline.of(b.copy(hour = r.hour, minute = r.minute), r.ext, dur, 0)
        assertEquals(before.startMs + 3_600_000, after.startMs)
        assertEquals(before.whole(), after.whole())
        // 1 bài "Kết thúc lúc": dời 20 phút sớm hơn thì giờ chuông (giờ kết thúc) cũng sớm hơn 20 phút.
        val one = Ext(Ext.ONE, listOf(Part(listOf(listOf(2L)), timing = Part.END)))
        val s = Timeline.shift(bell(14, 0), one, dur, 0, -20)!!
        assertEquals(13 to 40, s.hour to s.minute)
    }

    /** Dời làm một giờ qua 0 giờ đêm thì không dời. */
    @Test fun shiftPastMidnightIsRefused() {
        val ext = Ext(Ext.COMBO, listOf(Part(listOf(listOf(1L))), Part(listOf(listOf(1L)), timing = Part.START, sec = sec(23, 50))))
        assertNull(Timeline.shift(bell(23, 30), ext, dur, 0, 15))
        assertNull(Timeline.shift(bell(0, 10), null, dur, 0, -15))
        // Phần đầu "Kết thúc lúc" 40 phút: bắt đầu trước 0:00 là không được.
        val end = Ext(Ext.ONE, listOf(Part(listOf(listOf(2L)), timing = Part.END)))
        assertNull(Timeline.shift(bell(1, 0), end, dur, 0, -30))
        assertNotNull(Timeline.shift(bell(1, 0), end, dur, 0, -20))
    }

    private fun open(b: Bell, vararg tones: Ringtone): Long {
        val db = AppDb.get(app)
        val id = runBlocking {
            // Cơ sở dữ liệu dùng chung giữa các test trong lớp: bài nào có rồi thì không thêm lại (trùng mã).
            val have = db.ringtones().all().map { it.id }.toSet()
            tones.filter { it.id !in have }.forEach { db.ringtones().insert(it) }
            db.bells().insert(b)
        }
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(bellId = id), {}, {}) } }
        return id
    }

    /** 1.6c, B18: bảng mặc định rất gọn, các lựa chọn khác nằm sau "Tùy chọn thêm". */
    private fun more() {
        if (rule.onAllNodesWithText("Tùy chọn thêm").fetchSemanticsNodes().isNotEmpty()) rule.onNodeWithText("Tùy chọn thêm").performScrollTo().tap()
        rule.waitForIdle()
    }

    private fun waitTime(tag: String, text: String) =
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag(tag) and hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private val forty = Ringtone(id = 901, name = "Bài tụng 40 phút", uri = "raw:a", durationMs = 40 * 60_000L)
    private val nine = Ringtone(id = 902, name = "9 tiếng chuông", uri = "raw:b", durationMs = 90_000L)
    private val five = Ringtone(id = 903, name = "Bài 5 phút", uri = "raw:c", durationMs = 300_000L)

    /** Ví dụ của anh: 1 bài 40 phút kết thúc lúc 14:00 thì ô to hiện 13:20, ô nhỏ vẫn 14:00; gõ ô to 13:00 thì ô nhỏ 13:40. */
    @Test fun bigTimeIsWhenTheSoundStarts() {
        open(Bell(hour = 14, minute = 0, name = "Tụng", ringtoneId = 901, programId = 1, day = 0,
            parts = Ext(Ext.ONE, listOf(Part(listOf(listOf(901L)), timing = Part.END))).toJson()), forty)
        waitTime("bell-time", "13:20")
        // 1.6c: mặc định chỉ có nhạc chuông; giờ kết thúc nằm trong Tùy chọn thêm.
        more()
        rule.onNodeWithTag("part-time-0").assert(hasText("14:00"))
        // Bản 1.6b: chỉ có một bài thì không có "các phần" để dời, nên không còn dòng ghi chú.
        rule.onAllNodesWithTag("shift-note").assertCountEquals(0)
        val big = rule.onNodeWithTag("bell-time")
        big.performClick()
        big.performTextInput("1300")
        big.performImeAction()
        rule.waitForIdle()
        waitTime("part-time-0", "13:40")
        big.assert(hasText("13:00"))
    }

    /** Chuông kết hợp: gõ ô to thì cả bộ dời, Phần 2 cũng dời; qua 0 giờ đêm thì báo đỏ, giữ giờ cũ. */
    @Test fun typingBigTimeMovesTheWholeBell() {
        open(Bell(hour = 17, minute = 50, name = "Thiền chung", ringtoneId = 902, programId = 1, day = 0,
            parts = Ext(Ext.COMBO, listOf(Part(listOf(listOf(902L))), Part(listOf(listOf(903L)), timing = Part.END, sec = sec(18, 0)), Part(listOf(listOf(902L)), timing = Part.AFTER))).toJson()),
            nine, five)
        waitTime("bell-time", "17:50")
        val big = rule.onNodeWithTag("bell-time")
        big.performClick()
        big.performTextInput("1850")
        big.performImeAction()
        rule.waitForIdle()
        waitTime("part-time-1", "19:00")
        rule.onNodeWithTag("bell-time-small").assert(hasText("18:50"))
        big.performClick()
        big.performTextInput("2355")
        big.performImeAction()
        rule.waitForIdle()
        rule.onNodeWithText("Dời đến 23:55 thì chuông kéo sang ngày hôm sau", substring = true).assertExists()
        big.assert(hasText("18:50"))
        rule.onNodeWithTag("part-time-1").assert(hasText("19:00"))
    }

    /** Dòng ghi chú chỉ hiện khi chuông có phần phát thêm (bản 1.6b: Thêm bài 2). */
    @Test fun noteShowsWithAdvancedSettings() {
        open(Bell(hour = 6, minute = 0, name = "Thường", ringtoneId = 902, programId = 1, day = 0), nine)
        waitTime("bell-time", "06:00")
        rule.onAllNodesWithTag("shift-note").assertCountEquals(0)
        rule.onAllNodesWithText("Cài đặt mở rộng").assertCountEquals(0)
        // Bản 1.6b (mục M): bấm Thêm bài 2 là có ngay phần Bài 2, không còn bước chọn Không / Một bài.
        rule.onAllNodesWithText("Thêm bài 2").assertCountEquals(0)
        more()
        rule.onNodeWithText("Thêm bài 2").performScrollTo().tap()
        rule.waitForIdle()
        rule.onNodeWithTag("shift-note").assertExists()
    }

    /** Bản 1.6 (Mẫu 12.3): tiếng chuông rồi phát thêm một bài, lưu đúng cách cũ (Kết hợp 2 phần); Bỏ bài này thì về chuông thường. */
    @Test fun addOneSongThenRemoveIt() {
        val id = open(Bell(hour = 7, minute = 0, name = "Thêm bài", ringtoneId = 902, programId = 1, day = 0), nine, five)
        waitTime("bell-time", "07:00")
        more()
        rule.onNodeWithText("Thêm bài 2").performScrollTo().tap()
        rule.waitForIdle()
        // Gợi ý sau giờ chuông 10 phút; chưa chọn bài thì chưa lưu được.
        waitTime("part-time-1", "07:10")
        rule.onNodeWithText("Chọn bài rồi mới lưu được.").assertExists()
        rule.onNodeWithText("Lưu").assertIsNotEnabled()
        rule.onNodeWithText("Chọn bài").performScrollTo().tap()
        rule.waitForIdle()
        rule.onNode(hasText("Bài 5 phút · 5:00") and hasAnyAncestor(hasTestTag("tone-menu"))).tap()
        rule.waitForIdle()
        rule.onNodeWithText("Phát 07:10 đến 07:15").assertExists()
        // Đổi sang Kết thúc lúc: bài vẫn ở chỗ cũ. Lùi giờ chuông thì bài lùi theo.
        rule.onNodeWithTag("song-time-kind-1").performScrollTo().tap(); rule.waitForIdle()
        rule.onNodeWithTag("song-time-kind-1-1").tap()
        waitTime("part-time-1", "07:15")
        rule.onNodeWithTag("bell-time").performScrollTo().let { it.performTextReplacement("0705"); it.performImeAction() }
        waitTime("part-time-1", "07:20")
        rule.onNodeWithTag("part-time-1").performScrollTo().let { it.performTextReplacement("0725"); it.performImeAction() }
        waitTime("part-time-1", "07:25")
        rule.onAllNodesWithText("Chưa lưu thay đổi").assertCountEquals(0)
        rule.onNodeWithText("Lưu").tap()
        val db = AppDb.get(app)
        rule.waitMain { runBlocking { db.bells().get(id)!!.parts != null } }
        val b = runBlocking { db.bells().get(id)!! }
        assertEquals(7 to 5, b.hour to b.minute)
        val e = Ext.parse(b.parts)!!
        assertEquals(Ext.COMBO, e.mode)
        assertEquals(listOf(listOf(listOf(902L)), listOf(listOf(903L))), e.parts.map { it.items })
        assertEquals(listOf(Part.START, Part.END), e.parts.map { it.timing })
        assertEquals(sec(7, 25), e.parts[1].sec)
    }

    /** Bỏ bài này thì bỏ bài 2; đổi tiếng chuông thì bài phát thêm vẫn còn. */
    @Test fun noneRemovesTheSong() {
        val id = open(Bell(hour = 8, minute = 0, name = "Bỏ bài", ringtoneId = 902, programId = 1, day = 0,
            parts = Ext(Ext.COMBO, listOf(Part(listOf(listOf(902L))), Part(listOf(listOf(903L)), timing = Part.AFTER))).toJson()), nine, five)
        waitTime("part-time-1", "08:01")
        rule.onNodeWithContentDescription("Bỏ bài 2").performScrollTo().tap()
        rule.waitForIdle()
        rule.onNodeWithText("Lưu").tap()
        rule.waitMain { runBlocking { AppDb.get(app).bells().get(id)!!.parts == null } }
        assertEquals(902L, runBlocking { AppDb.get(app).bells().get(id)!!.ringtoneId })
    }

    /** Bài phát thêm trùng tiếng chuông: báo giờ sớm nhất, chưa lưu được. */
    @Test fun addedSongOverlapTellsEarliest() {
        open(Bell(hour = 17, minute = 50, name = "Chồng 2", ringtoneId = 902, programId = 1, day = 0,
            parts = Ext(Ext.COMBO, listOf(Part(listOf(listOf(902L))), Part(listOf(listOf(903L)), timing = Part.START, sec = sec(17, 50)))).toJson()), nine, five)
        waitTime("part-time-1", "17:50")
        rule.onNodeWithText("Bài 2 trùng giờ với bài 1. Sớm nhất: 17:52.").assertExists()
        rule.onNodeWithText("Lưu").assertIsNotEnabled()
    }

    /** Mỗi ngày một bài: thêm ngày, chọn lại bài của hôm nay. */
    @Test fun oneSongPerDay() {
        val id = open(Bell(hour = 9, minute = 0, name = "Mỗi ngày", ringtoneId = 902, programId = 1, day = 0,
            parts = Ext(Ext.COMBO, listOf(Part(listOf(listOf(902L))), Part(listOf(listOf(903L)), timing = Part.START, sec = sec(9, 10)))).toJson()), nine, five)
        waitTime("part-time-1", "09:10")
        rule.onNodeWithTag("song-kind-1").performScrollTo().tap(); rule.waitForIdle()
        rule.onNodeWithTag("song-kind-1-1").tap(); rule.waitForIdle()
        // Chọn kiểu xong không tự nhảy sang danh sách; bấm vào bài mới mở.
        rule.onNodeWithText("Chạm để chọn bài cho từng ngày").performScrollTo().tap()
        rule.waitForIdle()
        rule.onNodeWithText("Thêm Ngày 2").performScrollTo().tap(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Quay lại").tap(); rule.waitForIdle()
        rule.onNodeWithText("Xong").tap()
        rule.waitForIdle()
        rule.onNodeWithText("Hôm nay: bài 1 trong 2 bài").assertExists()
        rule.onNodeWithText("Lưu").tap()
        rule.waitMain { runBlocking { Ext.parse(AppDb.get(app).bells().get(id)!!.parts)!!.parts[1].let { it.rotate && it.items.size == 2 } } }
    }

    /** Phần 2 chồng Phần 1: câu báo lỗi có giờ sớm nhất. */
    @Test fun overlapMessageTellsEarliestTime() {
        open(Bell(hour = 17, minute = 50, name = "Chồng", ringtoneId = 902, programId = 1, day = 0,
            parts = Ext(Ext.COMBO, listOf(Part(listOf(listOf(902L))), Part(listOf(listOf(903L)), timing = Part.START, sec = sec(17, 50)), Part(listOf(listOf(902L)), timing = Part.AFTER))).toJson()),
            nine, five)
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Sớm nhất: 17:52.", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Phần 2 trùng giờ với phần trước", substring = true).assertExists()
    }

    private var ext by mutableStateOf<Ext?>(null)

    /** Chọn "Phát lúc…" hay "Kết thúc lúc…" ở Phần 2 thì ô giờ tự điền giờ sớm nhất. */
    @Test fun choosingTimedFillsEarliest() {
        val bell1 = Ringtone(id = 1, name = "1 tiếng chuông", uri = "raw:a", durationMs = 12_000)
        val nine1 = Ringtone(id = 2, name = "9 tiếng chuông", uri = "raw:b", durationMs = 90_000)
        ext = Ext(Ext.COMBO, listOf(Part(listOf(listOf(1L))), Part(listOf(listOf(2L)), timing = Part.AFTER)))
        rule.setContent {
            ChuongTheme(1) { Column(Modifier.verticalScroll(rememberScrollState())) {
                val e = ext
                ExtEditor(open = true, onToggleOpen = {}, ext = e, ringtoneId = 1, ringtones = listOf(bell1, nine1),
                    today = 0, timeline = Timeline.of(Bell(hour = 19, minute = 20, name = "", ringtoneId = 1), e, { if (it == 1L) 12_000L else 90_000L }, 0),
                    overlapPart = null, onChange = { ext = it }, bellHour = 19, bellMinute = 20, onBellTime = { _, _ -> })
            } }
        }
        rule.onNodeWithText("Nối tiếp").performScrollTo().performClick()
        rule.onNodeWithText("Phát lúc…").performClick()
        rule.waitForIdle()
        // Phần 1 xong lúc 19:20:12, làm tròn lên 19:21.
        assertEquals(Part.START, ext!!.parts[1].timing)
        assertEquals(sec(19, 21), ext!!.parts[1].sec)
        rule.onNodeWithTag("part-time-1").assert(hasText("19:21"))
        rule.onAllNodesWithText("Phát lúc")[1].performScrollTo().performClick()
        rule.onNodeWithText("Kết thúc lúc…").performClick()
        rule.waitForIdle()
        // Kết thúc lúc: 19:20:12 + 1:30 = 19:21:42, làm tròn lên 19:22.
        assertEquals(Part.END, ext!!.parts[1].timing)
        assertEquals(sec(19, 22), ext!!.parts[1].sec)
    }
}
