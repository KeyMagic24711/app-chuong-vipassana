package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.Pin
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.ChuongTheme

/** Bản 1.6b, mục V (Mẫu 25): xem PIN đang dùng ở Quản trị › Mã PIN. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class XemPinTest {
    @get:Rule val rule = createComposeRule()
    private val ctx: android.content.Context = ApplicationProvider.getApplicationContext()

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        Pin.set(ctx, "2580")
    }
    @After fun down() { Pin.clear(ctx); Prefs(ctx).askPassword = false; Pin.open.value = false }

    private fun sees(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun open() {
        rule.setContent { ChuongTheme(1) { AdminScreen({}, {}) } }
        rule.waitMain { sees("Bỏ mã PIN") }
    }
    @OptIn(ExperimentalRoborazziApi::class)
    private fun shot(n: String) { rule.waitForIdle(); captureScreenRoboImage((System.getProperty("shots.dir") ?: "build/shots") + "/b4-$n.png") }

    @Test fun hiddenUntilEyeIsTapped() {
        assertFalse("không cất chữ thường", "2580" in Prefs(ctx).pinEnc)
        assertFalse("không vào bản sao lưu", Prefs(ctx).exportMap().keys.any { "pin" in it.lowercase() })
        open()
        rule.waitMain { sees("PIN đang dùng") }
        assertFalse(sees("2 5 8 0"))
        rule.onNodeWithContentDescription("Hiện mã PIN").tap()
        rule.waitMain { sees("2 5 8 0") }
        shot("xem-pin")
        rule.onNodeWithContentDescription("Ẩn mã PIN").tap()
        rule.waitMain { !sees("2 5 8 0") }
    }

    /** PIN đặt từ bản trước chỉ có bản băm: nhập đúng một lần thì xem được; nhập sai thì không. */
    @Test fun oldPinIsEnteredOnce() {
        Prefs(ctx).pinEnc = ""
        assertNull(Pin.current(ctx))
        open()
        rule.waitMain { sees("PIN này đặt từ bản trước") }
        shot("pin-cu")
        rule.onNodeWithText("Nhập PIN đang dùng").tap()
        "1111".forEach { rule.onNodeWithText("$it").tap(); rule.waitForIdle() }
        rule.waitMain { sees("Sai mã PIN") }
        assertNull(Pin.current(ctx))
        listOf("2", "5", "8", "0").forEach { rule.onNodeWithText(it).tap(); rule.waitForIdle() }
        rule.waitMain { sees("PIN đang dùng") && !sees("Nhập PIN") }
        assertEquals("2580", Pin.current(ctx))
        // Bỏ mã PIN nằm ngay màn ngoài nên hỏi lại trước.
        rule.onNodeWithText("Bỏ mã PIN").performScrollTo().tap(); rule.waitMain { sees("Bỏ mã PIN?") }
        assertTrue(Pin.isSet(ctx))
        rule.onAllNodesWithText("Bỏ mã PIN").onLast().tap(); rule.waitMain { !Pin.isSet(ctx) }
        assertEquals("", Prefs(ctx).pinEnc)
    }
}
