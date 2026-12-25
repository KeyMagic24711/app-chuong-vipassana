package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.ui.*

/** Màn chuông (mẫu 14/12/2026): thanh tua cho Thiền chung, đếm ngược to cho chuông thường, nút Dừng tròn có chữ DỪNG ở cuối màn hình. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class RingUiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val seekBar = SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo)

    private fun state(groupSit: Boolean) = RingService.RingState(
        title = "Thiền nhóm", at = System.currentTimeMillis(), output = "Loa ngoài", preview = true, track = "Chuông chùa",
        autoOffAt = System.currentTimeMillis() + 90_000, groupSit = groupSit,
    )

    private fun show(st: RingService.RingState, stops: IntArray = IntArray(1)) {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { RingContent(st, { stops[0]++ }, { 30_000 to 120_000 }) } }
        repeat(3) { rule.waitForIdle(); Thread.sleep(300) }
    }

    @Test fun groupSitShowsSeekBarWithPositionAndLengthNoCountdown() {
        show(state(true))
        rule.onNode(seekBar).assertExists()
        // Dưới thanh kéo: đang phát tới 0:30 (trái), bài dài 2:00 (phải); không có bộ đếm còn lại 1:30 ở giữa.
        rule.onNodeWithText("0:30").assertExists()
        rule.onNodeWithText("2:00").assertExists()
        rule.onNodeWithText("1:30").assertDoesNotExist()
        rule.onNodeWithText("còn", substring = true).assertDoesNotExist()
    }

    /** Bản 1.6: đang bật Chống bấm nhầm thì nút DỪNG vẫn dừng ngay, không hỏi mã PIN. */
    @Test fun stopNeverAsksForPin() {
        val p = vn.chuongthien.app.data.Prefs(ctx)
        vn.chuongthien.app.data.Pin.set(ctx, "2468"); p.askPassword = true; vn.chuongthien.app.data.Pin.open.value = false
        try {
            assertTrue(vn.chuongthien.app.data.Pin.locked(ctx))
            val stops = IntArray(1)
            show(state(false), stops)
            rule.onNodeWithText("DỪNG").performClick()
            rule.waitForIdle()
            assertEquals(1, stops[0])
            rule.onNodeWithText("Nhập mã PIN").assertDoesNotExist()
        } finally { vn.chuongthien.app.data.Pin.clear(ctx); p.askPassword = false }
    }

    @Test fun normalBellShowsCountdownNotSeekBar() {
        show(state(false))
        rule.onAllNodes(seekBar).assertCountEquals(0)
        rule.onNodeWithText("0:30").assertDoesNotExist()
    }

    /** Bản 1.2 (mockup M8): chuông kết hợp như một file; thanh thời gian và đếm ngược tính cả bộ gồm khoảng lặng. */
    @Test fun combinedBellShowsWholeSetTime() {
        Lang.set(ctx, Lang.VI)
        val st = state(true).copy(track = "Thiền buổi chiều", autoOffAt = System.currentTimeMillis() + 52 * 60_000L)
        // Đang ở phút 20 (khoảng lặng giữa phần 1 và phần 2) của bộ dài 1:12:00.
        rule.setContent { ChuongTheme(1) { RingContent(st, {}, { 20 * 60_000 to 72 * 60_000 }) } }
        repeat(3) { rule.waitForIdle(); Thread.sleep(300) }
        rule.onNode(seekBar).assertExists()
        rule.onNodeWithText("20:00").assertExists()
        rule.onNodeWithText("1:12:00").assertExists()
        rule.onNodeWithText("♪ Thiền buổi chiều").assertExists()
    }

    @Test fun combinedBellWithoutSeekBarCountsDownWholeSet() {
        Lang.set(ctx, Lang.VI)
        val st = state(false).copy(autoOffAt = 0)
        rule.setContent { ChuongTheme(1) { RingContent(st, {}, { 20 * 60_000 to 72 * 60_000 }) } }
        repeat(3) { rule.waitForIdle(); Thread.sleep(300) }
        rule.onAllNodes(seekBar).assertCountEquals(0)
        // Còn 52 phút, gồm cả hai khoảng lặng.
        rule.onNodeWithText("52:00").assertExists()
    }

    /** Anh báo 16/12: đang 1:42 kéo tới 3:27 thì thanh và số nhảy về 1:42 một cái rồi mới tới 3:27. */
    @Test fun seekHoldsTheDraggedPlaceUntilPlaybackGetsThere() {
        Lang.set(ctx, Lang.VI)
        var pos = 102_000
        rule.setContent { ChuongTheme(1) { RingContent(state(true), {}, { pos to 360_000 }) } }
        repeat(2) { rule.waitForIdle(); Thread.sleep(300) }
        rule.onNodeWithText("1:42").assertExists()
        rule.onNode(seekBar).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(207_000f) }
        // Nhạc chưa kịp tới chỗ mới: vẫn hiện chỗ vừa kéo, không quay về 1:42.
        repeat(3) { rule.waitForIdle(); Thread.sleep(300) }
        rule.onNodeWithText("3:27").assertExists()
        rule.onNodeWithText("1:42").assertDoesNotExist()
        // Nhạc tới nơi rồi chạy tiếp: hiện đúng chỗ đang phát. Màn đọc vị trí 4 lần một giây theo đồng hồ của Compose,
        // nên phải cho đồng hồ thử chạy thì màn mới đọc lại.
        pos = 207_300
        repeat(4) { rule.mainClock.advanceTimeBy(300); rule.waitForIdle() }
        pos = 210_000
        repeat(4) { rule.mainClock.advanceTimeBy(300); rule.waitForIdle() }
        rule.onNodeWithText("3:30").assertExists()
    }

    @Test fun stopButtonIsRoundWithTextInsideAtTheBottomAndStops() {
        val stops = IntArray(1)
        show(state(false), stops)
        val root = rule.onRoot().getBoundsInRoot()
        // Chữ DỪNG nằm trong nút tròn (cùng một nút bấm), nút ở phần dưới màn hình.
        val b = rule.onNodeWithText("DỪNG").assertExists().assertHasClickAction().getBoundsInRoot()
        assertTrue("đáy nút ${b.bottom} so với ${root.bottom}", root.bottom - b.bottom < 160.dp)
        assertTrue("rộng ${b.right - b.left}", b.right - b.left > 100.dp && b.right - b.left < 140.dp)
        rule.onNodeWithText("DỪNG").performClick()
        assertEquals(1, stops[0])
        rule.onNodeWithText("DỪNG CHUÔNG").assertDoesNotExist()
    }

    @Test fun veryLargeFontStillScrollsToTheStopButton() {
        TextSize.set(ctx, 3)
        try {
            show(state(true).copy(warning = "Mức âm lượng đang thấp", plan = "Ngày 3 · Khoá 10 ngày"))
            rule.onNodeWithText("DỪNG").performScrollTo().assertIsDisplayed()
        } finally { TextSize.set(ctx, 1) }
    }
}
