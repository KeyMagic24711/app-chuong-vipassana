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

/** Bản 1.4 (R5): khóa Bell Remote bằng mật khẩu, mặc định tắt. */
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

    @Test fun unlockScreen() {
        Lang.set(ctx, Lang.VI)
        RemoteLock.set(ctx, "1357")
        var opened = false
        rule.setContent { ChuongTheme(1) { UnlockScreen(onOpen = { opened = true }) } }
        rule.onNodeWithText("Nhập mật khẩu để mở Bell Remote").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("0000")
        rule.onNodeWithText("Mở").performClick()
        rule.onNodeWithText("Mật khẩu không đúng.").assertExists()
        assertFalse(opened)
        rule.onNode(hasSetTextAction()).performTextClearance()
        rule.onNode(hasSetTextAction()).performTextInput("1357")
        rule.onNodeWithText("Mở").performClick()
        assertTrue(opened)
    }
}
