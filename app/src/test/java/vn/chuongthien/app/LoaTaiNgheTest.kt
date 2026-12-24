package vn.chuongthien.app

import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.SpeakerScreen
import vn.chuongthien.app.ui.ToneMenu

/**
 * Bản 1.3-thu5 (mockup M7b, M7c, M7d, anh duyệt 17/12/2026):
 * - Kênh phát qua tai nghe và Đánh thức loa Bluetooth nằm ở Cài đặt › Loa và tai nghe, ngay dưới Tắt loa ngoài;
 *   tắt Tắt loa ngoài thì hai dòng mờ, không chọn được; chọn không hỏi mật khẩu.
 * - Ô chọn nhạc cao tối đa nửa màn hình, cuộn được, mở ra tự cuộn tới bài đang chọn.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoaTaiNgheTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before fun vi() = Lang.set(ctx, Lang.VI)

    private fun settle(text: String) {
        for (i in 0 until 100) {
            rule.waitForIdle()
            if (rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(50)
        }
    }

    /** Bản 1.6: hai thẻ chọn nơi kêu; câu hỏi loa mất tiếng đầu chỉ hiện khi chọn loa ngoài. */
    @Test fun wakeQuestionShowsOnlyForExternalSpeaker() {
        val p = Prefs(ctx)
        p.externalOnly = false; p.externalAlarm = false; p.askPassword = false
        try {
            rule.setContent { ChuongTheme(1) { SpeakerScreen {} } }
            rule.onAllNodesWithText("Loa Bluetooth mất tiếng đầu?").assertCountEquals(0)
            rule.onNodeWithText("Chỉ loa Bluetooth, tai nghe").performScrollTo().performClick()
            rule.waitForIdle()
            assertTrue(p.externalOnly)
            rule.onNodeWithText("Loa Bluetooth mất tiếng đầu?").performScrollTo().assertExists()
            // App tự chọn kênh nhạc nên không còn dòng chọn kênh.
            rule.onAllNodesWithTag("drop-channel").assertCountEquals(0)
            rule.onNodeWithText("Loa điện thoại").performScrollTo().performClick()
            rule.waitForIdle()
            org.junit.Assert.assertFalse(p.externalOnly)
        } finally { p.askPassword = true; p.externalOnly = false }
    }

    /** Máy đang chọn tay kênh báo thức thì giữ như đang dùng và vẫn đổi lại được; đổi kênh, đánh thức không hỏi mật khẩu. */
    @Test fun choosingChannelAndWakeNeedsNoPassword() {
        val p = Prefs(ctx)
        p.externalOnly = true
        p.askPassword = true
        p.locked = Act.entries.toSet()
        p.externalAlarm = true
        p.btWakeMs = 1000
        rule.setContent { ChuongTheme(1) { SpeakerScreen {} } }
        rule.onNodeWithTag("drop-channel").performScrollTo().assertIsEnabled().assertTextContains("Kênh báo thức").performClick()
        settle("Kênh nhạc")
        rule.onNodeWithText("Kênh nhạc").performClick()
        rule.waitForIdle()
        org.junit.Assert.assertFalse(p.externalAlarm)
        rule.onNodeWithTag("drop-channel").assertTextContains("Kênh nhạc")
        rule.onNodeWithText("2 giây").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(2000, p.btWakeMs)
        for (t in listOf("Nhập mật khẩu", "Đặt mật khẩu")) rule.onAllNodesWithText(t).assertCountEquals(0)
        p.locked = Act.DEFAULTS
        p.externalOnly = false
    }

    @Test fun toneMenuIsHalfScreenAndScrollsToSelected() {
        val tones = (1L..40L).map { Ringtone(id = it, name = "Bài %02d".format(it), uri = "file:bai$it.mp3", durationMs = 60_000) }
        var screenH = 0
        rule.setContent {
            screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
            ChuongTheme(1) { ToneMenu(true, {}, tones, 35L) {} }
        }
        settle("Bài 01 ·")
        val menu = rule.onNodeWithTag("tone-menu").getBoundsInRoot()
        val h = menu.bottom - menu.top
        assertTrue("$h > ${screenH / 2}", h <= (screenH / 2).dp + 1.dp)
        val sel = rule.onNodeWithText("Bài 35 ·", substring = true).getBoundsInRoot()
        assertTrue("bài đang chọn nằm trong khung: $sel / $menu", sel.top >= menu.top && sel.bottom <= menu.bottom)
    }
}
