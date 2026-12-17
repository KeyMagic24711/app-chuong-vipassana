package vn.chuongthien.app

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

    @Test fun rowsAreDimmedWhenMuteSpeakerIsOff() {
        Prefs(ctx).externalOnly = false
        rule.setContent { ChuongTheme(1) { SpeakerScreen {} } }
        rule.onNodeWithText("Kênh phát qua tai nghe").assertExists()
        rule.onNodeWithText("Đánh thức loa Bluetooth").assertExists()
        rule.onNodeWithTag("drop-channel").assertIsNotEnabled()
        rule.onNodeWithTag("drop-wake").assertIsNotEnabled()
        rule.onAllNodesWithText("Chỉ dùng khi bật Tắt loa ngoài.").assertCountEquals(2)
        // Hai dòng nằm ngay dưới công tắc Tắt loa ngoài, trên dòng Bluetooth.
        val mute = rule.onNodeWithText("Tắt loa ngoài").getBoundsInRoot()
        val channel = rule.onNodeWithText("Kênh phát qua tai nghe").getBoundsInRoot()
        val wake = rule.onNodeWithText("Đánh thức loa Bluetooth").getBoundsInRoot()
        val bt = rule.onNodeWithText("Bluetooth").getBoundsInRoot()
        assertTrue(mute.bottom <= channel.top && channel.bottom <= wake.top && wake.bottom <= bt.top)
        // Thụt vào ngang chữ của dòng Tắt loa ngoài (sau ô biểu tượng), như mockup M7b.
        assertTrue("thụt vào: $channel / $mute", channel.left >= mute.left - 1.dp && channel.left > 40.dp)
    }

    @Test fun choosingChannelAndWakeNeedsNoPassword() {
        val p = Prefs(ctx)
        p.externalOnly = true
        p.askPassword = true
        p.locked = Act.entries.toSet()
        p.externalAlarm = false
        p.btWakeMs = 1000
        rule.setContent { ChuongTheme(1) { SpeakerScreen {} } }
        rule.onAllNodesWithText("Chỉ dùng khi bật Tắt loa ngoài.").assertCountEquals(0)
        rule.onNodeWithTag("drop-channel").assertIsEnabled().assertTextContains("Kênh nhạc").performClick()
        settle("Kênh báo thức")
        rule.onNodeWithText("Kênh báo thức").performClick()
        rule.waitForIdle()
        assertTrue(p.externalAlarm)
        rule.onNodeWithTag("drop-channel").assertTextContains("Kênh báo thức")
        rule.onNodeWithTag("drop-wake").assertIsEnabled().assertTextContains("1 giây").performClick()
        settle("2 giây")
        rule.onNodeWithText("2 giây").performClick()
        rule.waitForIdle()
        assertEquals(2000, p.btWakeMs)
        for (t in listOf("Nhập mật khẩu", "Đặt mật khẩu")) rule.onAllNodesWithText(t).assertCountEquals(0)
        p.locked = Act.DEFAULTS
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
