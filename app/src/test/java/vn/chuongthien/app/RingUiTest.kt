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

/** Màn chuông: thanh tua cho Thiền chung, đếm ngược cho chuông thường, nút Dừng chuông rộng nằm cuối màn hình. */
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

    @Test fun groupSitShowsSeekBarNotCountdown() {
        show(state(true))
        rule.onNode(seekBar).assertExists()
        rule.onNodeWithText("0:30").assertExists()
        rule.onNodeWithText("2:00").assertExists()
    }

    @Test fun normalBellShowsCountdownNotSeekBar() {
        show(state(false))
        rule.onAllNodes(seekBar).assertCountEquals(0)
        rule.onNodeWithText("0:30").assertDoesNotExist()
    }

    @Test fun stopButtonIsWideLastElementAtTheBottomAndStops() {
        val stops = IntArray(1)
        show(state(false), stops)
        val root = rule.onRoot().getBoundsInRoot()
        val b = rule.onNodeWithText("Dừng chuông").assertExists().getBoundsInRoot()
        // Nút nằm sát đáy (chừa lề 24dp + thanh hệ thống) và rộng gần hết bề ngang.
        assertTrue("đáy nút ${b.bottom} so với ${root.bottom}", root.bottom - b.bottom < 80.dp)
        assertTrue(b.right - b.left > 200.dp)
        rule.onNodeWithText("Dừng chuông").performClick()
        assertEquals(1, stops[0])
        rule.onNodeWithText("DỪNG CHUÔNG").assertDoesNotExist()
    }

    @Test fun veryLargeFontStillScrollsToTheStopButton() {
        TextSize.set(ctx, 3)
        try {
            show(state(true).copy(warning = "Mức âm lượng đang thấp", plan = "Ngày 3 · Khoá 10 ngày"))
            rule.onNodeWithText("Dừng chuông").performScrollTo().assertIsDisplayed()
        } finally { TextSize.set(ctx, 1) }
    }
}
