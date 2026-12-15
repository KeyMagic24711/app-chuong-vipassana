package vn.chuongthien.app

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.Gate

/**
 * Quản trị › Nhớ mật khẩu 10 phút (anh chốt 15/12/2026, mockup M1a, M1b):
 * mặc định tắt, lần nào làm thao tác cần mật khẩu cũng hỏi, kể cả vừa nhập đúng; bật thì 10 phút sau không hỏi lại.
 * Công tắc xám khi tắt Bật Mật khẩu.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RememberPasswordTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val protectedProgram = Program(id = 98, name = "Thử nhớ mật khẩu", isCourse = true, dayCount = 1, protect = true)

    @Before fun setUp() {
        Lang.set(ctx, Lang.VI)
        Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        runBlocking { Admin.set(ctx, "matkhau1") }
        Prefs(ctx).askPassword = true
        Prefs(ctx).locked = Act.DEFAULTS
    }

    @After fun clean() {
        Prefs(ctx).rememberPw = false
        Prefs(ctx).askPassword = true
        Prefs(ctx).adminHash = ""; Prefs(ctx).adminEnc = ""
        Admin.lock()
    }

    /** Thử một thao tác: trả về true nếu làm luôn, false nếu phải hỏi mật khẩu. */
    private fun runsDirectly(program: Boolean): Boolean {
        val gate = Gate(ctx)
        var done = false
        if (program) gate.requireProgram(protectedProgram, "Cần mật khẩu") { done = true }
        else gate.require(Act.COURSE_STOP, "Cần mật khẩu") { done = true }
        assertEquals(!done, gate.pending != null)
        return done
    }

    /** Máy chưa từng bật công tắc: mặc định tắt. */
    @Test fun offByDefault() = assertFalse(Prefs(ctx).rememberPw)

    @Test fun offAsksEveryTimeEvenRightAfterCorrectPassword() {
        Prefs(ctx).rememberPw = false
        assertTrue(runBlocking { Admin.verify(ctx, "matkhau1") })
        assertFalse(runsDirectly(program = true))
        assertFalse(runsDirectly(program = true))
        assertFalse(runsDirectly(program = false))
    }

    @Test fun onSkipsPasswordAfterCorrectEntry() {
        Prefs(ctx).rememberPw = true
        Admin.lock()
        assertFalse(runsDirectly(program = true))
        assertTrue(runBlocking { Admin.verify(ctx, "matkhau1") })
        assertTrue(runsDirectly(program = true))
        assertTrue(runsDirectly(program = false))
    }

    @Test fun travelsWithBackupSettings() {
        Prefs(ctx).rememberPw = true
        val m = Prefs(ctx).exportMap()
        assertEquals(true, m["rememberPw"])
        Prefs(ctx).rememberPw = false
        Prefs(ctx).importMap(m)
        assertTrue(Prefs(ctx).rememberPw)
    }

    private val switches get() = rule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))

    @Test fun adminSwitchUnderTurnOnPasswordAndGreyWhenPasswordOff() {
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Nhớ mật khẩu 10 phút").performScrollTo().assertExists()
        rule.onNodeWithText("Tắt: lần nào cũng hỏi mật khẩu").assertExists()
        // Công tắc thứ 1 là Bật Mật khẩu, thứ 2 là Nhớ mật khẩu 10 phút.
        switches[1].performScrollTo().assertIsOff().assertIsEnabled().performClick()
        rule.runOnIdle { assertTrue(Prefs(ctx).rememberPw) }
        switches[0].performScrollTo().performClick()
        rule.runOnIdle { assertFalse(Prefs(ctx).askPassword) }
        switches[1].assertIsNotEnabled()
        switches[0].performClick()
        switches[1].assertIsEnabled().assertIsOn().performClick()
        rule.runOnIdle { assertFalse(Prefs(ctx).rememberPw) }
    }
}
