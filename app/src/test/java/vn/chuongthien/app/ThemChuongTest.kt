package vn.chuongthien.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.ExtEditor
import vn.chuongthien.app.ui.MarqueeText
import vn.chuongthien.app.ui.SelectAllField

/** Sửa màn Thêm chuông theo 6 ý anh góp 16/12/2026 (mockup ban-giao/mockup-v1.2/them-chuong.html, anh duyệt 16/12). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemChuongTest {
    @get:Rule val rule = createComposeRule()

    @Before fun vi() = Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)

    private val bell = Ringtone(id = 1, name = "1 tiếng chuông", uri = "raw:a", durationMs = 12_000)
    private val nine = Ringtone(id = 2, name = "9 tiếng chuông", uri = "raw:b", durationMs = 90_000)
    private val at1920 = (19 * 60 + 20) * 60_000L
    private val one = Timeline.Result(listOf(Timeline.Seg(at1920, 1, 12_000, 0, 0)), null)

    private var h by mutableStateOf(19)
    private var m by mutableStateOf(20)
    private var ext by mutableStateOf<Ext?>(null)

    private fun editor(tl: Timeline.Result = one) = rule.setContent {
        // Cuộn được: Phần 2 nằm dưới màn hình thử (chạm vào chỗ ngoài màn hình thì không trúng).
        ChuongTheme(1) { Column(Modifier.verticalScroll(rememberScrollState())) {
            ExtEditor(open = true, onToggleOpen = {}, ext = ext, ringtoneId = 1, ringtones = listOf(bell, nine),
                today = 0, timeline = tl, overlapPart = null, onChange = { ext = it },
                bellHour = h, bellMinute = m, onBellTime = { a, b -> h = a; m = b })
        } }
    }

    /** Ý 3: Nhạc chuông đổi theo ngày xếp trước Kết hợp nhạc chuông. */
    @Test fun rotateComesBeforeCombo() {
        editor()
        val top = { t: String -> rule.onNodeWithText(t).fetchSemanticsNode().boundsInRoot.top }
        assertTrue(top("1 bài") < top("Nhạc chuông đổi theo ngày"))
        assertTrue(top("Nhạc chuông đổi theo ngày") < top("Kết hợp nhạc chuông"))
    }

    /** Ý 1 (mockup A, B): kiểu 1 bài có ô chọn Phát lúc ▼ và ô giờ, không còn 2 nút. */
    @Test fun oneSoundHasDropdownLikePartOne() {
        editor()
        rule.onAllNodesWithText("Phát lúc giờ chuông").assertCountEquals(0)
        rule.onNodeWithTag("bell-time-small").assert(hasText("19:20"))
        rule.onNodeWithText("Phát lúc").performClick()
        rule.onNodeWithText("Phát lúc giờ chuông").assertExists()
        rule.onNodeWithText("Kết thúc lúc giờ chuông").performClick()
        rule.waitForIdle()
        assertEquals(Ext.ONE, ext!!.mode)
        assertEquals(Part.END, ext!!.parts.single().timing)
        rule.onNodeWithText("Kết thúc lúc").assertExists()
    }

    /** Ý 4 (mockup F): gõ ở ô giờ nhỏ thì giờ chuông đổi; đổi giờ chuông (ô to) thì ô nhỏ đổi theo. */
    @Test fun smallTimeIsTheBellTime() {
        editor()
        val f = rule.onNodeWithTag("bell-time-small")
        f.performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Gõ giờ rồi bấm Xong").assertExists()
        // Cả giờ đã bôi đen: gõ là thay luôn (không thành "19201905").
        f.performTextInput("1905")
        f.performImeAction()
        rule.waitForIdle()
        assertEquals(19 to 5, h to m)
        h = 6; m = 30
        rule.waitForIdle()
        f.assert(hasText("06:30"))
    }

    /** Ý 4 (mockup G): danh sách đổi theo ngày cũng gõ giờ ở ô nhỏ. */
    @Test fun rotateSmallTimeIsTheBellTime() {
        ext = Ext(Ext.ROTATE, listOf(Part(listOf(listOf(1L), listOf(2L)), rotate = true)))
        editor()
        val f = rule.onNodeWithTag("bell-time-small")
        f.performClick()
        f.performTextInput("1845")
        f.performImeAction()
        rule.waitForIdle()
        assertEquals(18 to 45, h to m)
    }

    private fun combo() {
        ext = Ext(Ext.COMBO, listOf(Part(listOf(listOf(1L))), Part(listOf(listOf(2L)), timing = Part.START, sec = 19 * 3600 + 30 * 60)))
        editor(Timeline.Result(listOf(Timeline.Seg(at1920, 1, 12_000, 0, 0), Timeline.Seg(19 * 3600_000L + 30 * 60_000L, 2, 90_000, 1, 588_000)), null))
    }

    /** Ý 2 (mockup C): giờ của Phần 2 gõ bằng bàn phím số ngay tại ô, không mở mặt đồng hồ. */
    @Test fun laterPartTimeIsTyped() {
        combo()
        val f = rule.onNodeWithTag("part-time-1")
        f.assert(hasText("19:30"))
        f.performClick()
        rule.waitForIdle()
        f.performTextInput("1945")
        f.performImeAction()
        rule.waitForIdle()
        assertEquals(19 * 3600 + 45 * 60, ext!!.parts[1].sec)
        rule.onAllNodes(isDialog()).assertCountEquals(0)
    }

    /** Mockup D: gõ giờ không có thật thì báo đỏ, bấm Xong vẫn giữ giờ cũ. */
    @Test fun laterPartWrongTimeKeepsOld() {
        combo()
        val f = rule.onNodeWithTag("part-time-1")
        f.performClick()
        f.performTextInput("2570")
        rule.onNodeWithText("Gõ giờ dạng 1930 hoặc 930 (09:30), giờ 00–23, phút 00–59.").assertExists()
        f.performImeAction()
        rule.waitForIdle()
        assertEquals(19 * 3600 + 30 * 60, ext!!.parts[1].sec)
        rule.onNodeWithText("không hợp lệ, vẫn giữ 19:30", substring = true).assertExists()
    }

    /** Chọn "Kết thúc lúc…" ở ô ▼ thì ô giờ tự mở để gõ, không có hộp đồng hồ. */
    @Test fun choosingTimedOpensTheField() {
        ext = Ext(Ext.COMBO, listOf(Part(listOf(listOf(1L))), Part(listOf(listOf(2L)), timing = Part.AFTER)))
        editor(Timeline.Result(listOf(Timeline.Seg(at1920, 1, 12_000, 0, 0), Timeline.Seg(at1920 + 12_000, 2, 90_000, 1, 0)), null))
        rule.onNodeWithText("Nối tiếp").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Kết thúc lúc…").performClick()
        rule.waitForIdle()
        assertEquals(Part.END, ext!!.parts[1].timing)
        rule.onNodeWithTag("part-time-1").assertIsFocused()
        rule.onAllNodes(isDialog()).assertCountEquals(0)
    }

    /** Ý 5 (mockup H): chạm lần đầu ô Tên hiển thị thì bôi đen cả tên, gõ là thay luôn. */
    @Test fun nameFieldSelectsAllOnFirstTap() {
        val long = "Minimal-Short-Instr_Tiếng Việt_English_Group Sitting_GroupSitting_VIA_1985"
        var name by mutableStateOf(long)
        rule.setContent { ChuongTheme(1) { SelectAllField(name, { name = it }, "Tên hiển thị") } }
        val f = rule.onNodeWithTag("name-field")
        f.performClick()
        rule.waitForIdle()
        f.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(0, long.length)))
        f.performTextInput("Thiền nhóm 1985")
        rule.waitForIdle()
        assertEquals("Thiền nhóm 1985", name)
    }

    /** Ý 6 (mockup I): tên loa dài không bị cắt "…", hiện đủ và tự chạy chữ. */
    @Test fun longSpeakerNameIsNotCut() {
        val n = "Bluetooth: UGREEN Clip Portable Speaker"
        rule.setContent { ChuongTheme(1) { Box(Modifier.width(150.dp)) { MarqueeText(n, androidx.compose.ui.graphics.Color.Black, 13.5) } } }
        val node = rule.onNodeWithTag("marquee")
        node.assert(hasText(n))
        val layouts = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertFalse(layouts.single().isLineEllipsized(0))
        assertEquals(1, layouts.single().lineCount)
    }
}
