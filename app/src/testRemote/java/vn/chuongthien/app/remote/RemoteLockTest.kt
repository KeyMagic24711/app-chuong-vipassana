package vn.chuongthien.app.remote

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.Lang
import vn.chuongthien.app.ui.ChuongTheme

/** Khóa Bell Remote bằng mật mã hoặc vân tay, mặc định tắt. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RemoteLockTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun offByDefaultThenSetCheckClear() {
        assertFalse(RemoteLock.enabled(ctx))
        assertFalse(RemoteLock.check(ctx, ""))
        RemoteLock.set(ctx, "1357")
        assertTrue(RemoteLock.enabled(ctx))
        assertTrue(RemoteLock.check(ctx, "1357"))
        assertFalse(RemoteLock.check(ctx, "1358"))
        RemoteLock.clear(ctx)
        assertFalse(RemoteLock.enabled(ctx))
    }

    /** 1.6c, C17: sai 5 lần thì chờ 30 giây, đúng mật mã cũng chưa mở. */
    @Test fun fiveWrongTriesMeanWaiting() {
        RemoteLock.set(ctx, "1357")
        repeat(4) { assertFalse(RemoteLock.check(ctx, "0000")) }
        assertEquals(0, RemoteLock.wait(ctx))
        assertFalse(RemoteLock.check(ctx, "0000"))
        assertTrue(RemoteLock.wait(ctx) in 28..30)
        assertFalse(RemoteLock.check(ctx, "1357"))
        assertEquals(0, RemoteLock.wait(ctx, System.currentTimeMillis() + RemoteLock.WAIT_MS))
        RemoteLock.clear(ctx)
    }

    /** Tắt khóa phải nhập đúng mật mã. */
    @Test fun turningOffNeedsThePasscode() {
        Lang.set(ctx, Lang.VI)
        RemoteLock.clear(ctx); RemoteLock.set(ctx, "1357")
        rule.setContent { ChuongTheme(1) { RemoteLockScreen(onBack = {}) } }
        rule.onNodeWithText("Khóa khi mở app").performClick()
        assertTrue(RemoteLock.enabled(ctx))
        rule.onNode(hasSetTextAction()).performTextInput("9999")
        rule.onNode(hasText("Tắt khóa") and hasClickAction()).performClick()
        rule.onNodeWithText("Mật mã chưa đúng").assertExists(); assertTrue(RemoteLock.enabled(ctx))
        rule.onNode(hasSetTextAction()).performTextInput("1357")
        rule.onNode(hasText("Tắt khóa") and hasClickAction()).performClick()
        rule.waitForIdle(); assertFalse(RemoteLock.enabled(ctx))
    }

    @Test fun unlockScreen() {
        Lang.set(ctx, Lang.VI)
        RemoteLock.set(ctx, "1357")
        var opened = false
        rule.setContent { ChuongTheme(1) { UnlockScreen(onOpen = { opened = true }) } }
        rule.onNodeWithText("Bell Remote đang khóa").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("0000")
        rule.onNodeWithText("Mở").performClick()
        rule.onNodeWithText("Mật mã chưa đúng").assertExists()
        assertFalse(opened)
        rule.onNode(hasSetTextAction()).performTextInput("1357")
        rule.onNodeWithText("Mở").performClick()
        assertTrue(opened)
    }

    /** Đặt mật mã: ít nhất 4 ký tự, nhập hai lần giống nhau; tắt khóa thì vân tay cũng tắt. */
    @Test fun setUpPasscode() {
        Lang.set(ctx, Lang.VI)
        RemoteLock.clear(ctx)
        rule.setContent { ChuongTheme(1) { RemoteLockScreen(onBack = {}) } }
        rule.onNodeWithText("Khóa khi mở app").performClick()
        val f = rule.onAllNodes(hasSetTextAction())
        f[0].performTextInput("12a"); f[1].performTextInput("12a")
        rule.onNodeWithText("Lưu").performClick()
        rule.onNodeWithText("Mật mã cần ít nhất 4 ký tự.").assertExists()
        assertFalse(RemoteLock.enabled(ctx))
        f[0].performTextInput("bc"); f[1].performTextInput("bd")
        rule.onNodeWithText("Lưu").performClick()
        rule.onNodeWithText("Hai lần nhập chưa giống nhau.").assertExists()
        f[1].performTextClearance(); f[1].performTextInput("12abc")
        rule.onNodeWithText("Lưu").performClick()
        assertTrue(RemoteLock.check(ctx, "12abc"))
        rule.onNodeWithText("Đổi mật mã").assertExists()
        RemoteLock.setBio(ctx, true)
        RemoteLock.clear(ctx)
        assertFalse(RemoteLock.bio(ctx))
    }
}
