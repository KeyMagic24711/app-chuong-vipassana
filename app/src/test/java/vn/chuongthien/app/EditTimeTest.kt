package vn.chuongthien.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.TimeField
import vn.chuongthien.app.ui.TimeInput

/** Ô gõ giờ chuông (bàn phím số của máy) và công tắc Hiện Tạm tắt chuông. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditTimeTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    @Test fun parsesTypedTimes() {
        assertEquals(5 to 30, TimeInput.parse("530"))
        assertEquals(5 to 30, TimeInput.parse("0530"))
        assertEquals(5 to 0, TimeInput.parse("5"))
        assertEquals(5 to 0, TimeInput.parse("0500"))
        assertEquals(23 to 59, TimeInput.parse("23:59"))
        assertEquals(0 to 0, TimeInput.parse("0000"))
        assertNull(TimeInput.parse(""))
        assertNull(TimeInput.parse("2400"))
        assertNull(TimeInput.parse("1260"))
        assertNull(TimeInput.parse("25"))
        assertNull(TimeInput.parse("575"))
        assertEquals("05:30", TimeInput.shown("0530"))
        assertEquals("5:30", TimeInput.shown("530"))
    }

    private var h by mutableStateOf(4)
    private var m by mutableStateOf(0)

    private fun field() {
        Lang.set(app, Lang.VI)
        rule.setContent { ChuongTheme(1) { TimeField(h, m, { a, b -> h = a; m = b }) } }
    }

    @Test fun tapSelectsAllThenTypingReplaces() {
        field()
        val f = rule.onNodeWithTag("bell-time")
        f.performClick()
        rule.waitForIdle()
        f.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(0, 4)))
        f.performTextInput("530")
        f.performImeAction()
        rule.waitForIdle()
        assertEquals(5 to 30, h to m)
    }

    @Test fun leavingWithoutTypingKeepsTime() {
        field()
        rule.onNodeWithTag("bell-time").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bell-time").performImeAction()
        rule.waitForIdle()
        assertEquals(4 to 0, h to m)
        rule.onNodeWithText("04:00").assertExists()
    }

    @Test fun invalidTimeKeepsOldAndShowsError() {
        field()
        rule.onNodeWithTag("bell-time").performClick()
        rule.onNodeWithTag("bell-time").performTextInput("2575")
        rule.onNodeWithText("Nhập giờ dạng", substring = true).assertExists()
        rule.onNodeWithTag("bell-time").performImeAction()
        rule.waitForIdle()
        assertEquals(4 to 0, h to m)
        rule.onNodeWithText("không hợp lệ, vẫn giữ 04:00", substring = true).assertExists()
    }

    /** Màn E (anh chọn 16/12): Tạm tắt chuông › Chọn giờ… gõ số như ô giờ chuông, không còn mặt đồng hồ. */
    @Test fun pausePickTimeIsTypedWithNumberKeys() {
        Lang.set(app, Lang.VI)
        var picked = 0L
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.ui.PauseUntilDialog(onDismiss = {}, onPick = { picked = it }) } }
        rule.waitForIdle()
        val f = rule.onNodeWithTag("pause-time")
        f.performClick()
        rule.waitForIdle()
        f.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(0, 4)))
        rule.onNodeWithText("Nhập giờ rồi bấm Chọn").assertExists()
        f.performTextInput("1405")
        rule.waitForIdle()
        // Ô hiện đúng giờ vừa gõ (dấu hai chấm tự chèn)
        f.assert(hasText("14:05"))
        rule.onNodeWithText("Chọn").performClick()
        rule.waitForIdle()
        val t = java.time.Instant.ofEpochMilli(picked).atZone(java.time.ZoneId.systemDefault())
        assertEquals(14 to 5, t.hour to t.minute)
        assertTrue(picked > System.currentTimeMillis())
    }

    @Test fun pauseHiddenByDefaultAndTurningOffEndsPause() {
        val p = Prefs(app)
        assertFalse(p.showPause)
        assertEquals(false, p.exportMap()["showPause"])
        p.showPause = true
        assertTrue(Prefs.pauseShown.value)
        p.pauseFrom = System.currentTimeMillis()
        p.pauseUntil = System.currentTimeMillis() + 3_600_000
        assertTrue(p.hidePause())
        assertFalse(p.showPause)
        assertFalse(Prefs.pauseShown.value)
        assertEquals(0L, p.pauseUntil)
        assertFalse(p.hidePause())
        p.importMap(mapOf("showPause" to true))
        assertTrue(p.showPause)
    }

    @Test fun textSizePersistsAndRoundTripsThroughBackup() {
        val p = Prefs(app)
        assertEquals(1, p.textSize)
        vn.chuongthien.app.ui.TextSize.set(app, 3)
        assertEquals(1.3f, vn.chuongthien.app.ui.TextSize.factor)
        val saved = p.exportMap()
        assertEquals(3, saved["textSize"])
        vn.chuongthien.app.ui.TextSize.set(app, 0)
        p.importMap(saved)
        vn.chuongthien.app.ui.TextSize.load(app)
        assertEquals(3, vn.chuongthien.app.ui.TextSize.current)
        vn.chuongthien.app.ui.TextSize.set(app, 9)
        assertEquals(3, vn.chuongthien.app.ui.TextSize.current)
        vn.chuongthien.app.ui.TextSize.set(app, 1)
    }

    @Test fun textSizeMultipliesSystemFontScale() {
        vn.chuongthien.app.ui.TextSize.set(app, 2)
        var seen = 0f
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(3f, 1.3f)) {
                ChuongTheme(1) { seen = androidx.compose.ui.platform.LocalDensity.current.fontScale }
            }
        }
        rule.waitForIdle()
        assertEquals(1.3f * 1.15f, seen, 0.001f)
        vn.chuongthien.app.ui.TextSize.set(app, 1)
    }
}
