package vn.chuongthien.app

import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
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
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Lock
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Session
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.EditTarget
import vn.chuongthien.app.ui.Gate
import vn.chuongthien.app.ui.MainActivity
import vn.chuongthien.app.ui.Screen
import vn.chuongthien.app.ui.Sub
import vn.chuongthien.app.ui.sessionScope
import java.io.File
import java.time.LocalDate

/**
 * Bản 1.3.1, Bước 7: mật khẩu theo phiên (mục 1), danh sách mặc định của máy cài mới (mục 3), cài từ cloud giữ danh sách
 * của máy (mục 4). Thay `RememberPasswordTest` của bản 1.2–1.3: công tắc "Nhớ mật khẩu 10 phút" đã bỏ theo quyết định mục 1.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class MatKhauPhienTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val prog = Program(id = 98, name = "Thử mật khẩu phiên", isCourse = true, dayCount = 1, protect = true)
    private val other = Program(id = 99, name = "Chương trình khác", isCourse = false, dayCount = 1, protect = true)
    private val today = LocalDate.now()

    @Before fun setUp() {
        Lang.set(ctx, Lang.VI)
        Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        runBlocking { Admin.set(ctx, "matkhau1") }
        Prefs(ctx).askPassword = true
        Prefs(ctx).locked = Act.DEFAULTS + Act.TODAY_BELLS
        Session.at(null)
    }

    @After fun clean() {
        Prefs(ctx).askPassword = true
        Prefs(ctx).locked = Act.DEFAULTS
        Prefs(ctx).adminHash = ""; Prefs(ctx).adminEnc = ""
        Session.at(null)
        Session.lock()
    }

    /** Làm thử: true là làm luôn; false là phải hỏi (khi đó nhập đúng mật khẩu nếu [pass]). */
    private fun tryProgram(gate: Gate, p: Program = prog, pass: Boolean = true): Boolean {
        var done = false
        gate.requireProgram(p, "Cần mật khẩu") { done = true }
        if (done) return true
        assertNotNull(gate.pending)
        if (pass) { gate.passed(); assertTrue(done) }
        return false
    }

    @Test fun insideAProgramAsksOnlyOnce() {
        val gate = Gate(ctx)
        Session.at(Session.Scope.program(prog.id))
        assertFalse(tryProgram(gate))
        repeat(5) { assertTrue(tryProgram(gate)) }
    }

    @Test fun leavingTheProgramOrGoingToBackgroundLocksAgain() {
        val gate = Gate(ctx)
        Session.at(Session.Scope.program(prog.id))
        assertFalse(tryProgram(gate))
        // Sang chương trình khác: hỏi lại, và chương trình cũ cũng phải hỏi lại khi quay về.
        Session.at(Session.Scope.program(other.id))
        assertFalse(tryProgram(gate, other))
        Session.at(Session.Scope.program(prog.id))
        assertFalse(tryProgram(gate))
        // App ra nền.
        Session.lock()
        assertFalse(tryProgram(gate))
    }

    @Test fun menuFromTheListAsksEveryTime() {
        val gate = Gate(ctx)
        Session.at(null)
        assertFalse(tryProgram(gate))
        assertFalse(tryProgram(gate))
        assertNull(Session.unlocked)
    }

    @Test fun eachTimeActionsStillAskInsideASession() {
        val gate = Gate(ctx)
        Session.at(Session.Scope.program(prog.id))
        assertFalse(tryProgram(gate))
        var done = false
        gate.require(Act.PROGRAM_DELETE, "Xóa chương trình") { done = true }
        assertFalse(done)
        assertNull(gate.pending!!.note)
    }

    @Test fun todayAsksOnceUntilLeavingToday() {
        val gate = Gate(ctx)
        val s = Session.Scope.today(today.toEpochDay())
        Session.at(s)
        var n = 0
        gate.requireToday(today, "Sửa chuông hôm nay") { n++ }
        assertEquals(0, n)
        assertEquals("Không hỏi lại khi sửa chuông hôm nay, cho tới khi rời màn Hôm nay hoặc tắt màn hình.", gate.pending!!.note)
        gate.passed()
        repeat(4) { gate.requireToday(today, "Sửa chuông hôm nay") { n++ } }
        assertEquals(5, n)
        // Ngày mới: hỏi lại.
        gate.requireToday(today.plusDays(1), "Sửa chuông hôm nay") { n++ }
        assertEquals(5, n)
        gate.clear()
        Session.at(null)
        Session.at(s)
        gate.requireToday(today, "Sửa chuông hôm nay") { n++ }
        assertEquals(5, n)
    }

    @Test fun passwordDialogNoteMatchesTheCase() {
        val gate = Gate(ctx)
        Session.at(Session.Scope.program(prog.id))
        gate.requireProgram(prog, "Cần mật khẩu") {}
        assertEquals("Không hỏi lại cho tới khi rời chương trình này hoặc tắt màn hình.", gate.pending!!.note)
        gate.clear()
        Session.at(null)
        gate.requireProgram(prog, "Cần mật khẩu") {}
        assertNull(gate.pending!!.note)
    }

    @Test fun whereTheUserIsComesFromTheScreens() {
        val d = today.toEpochDay()
        assertEquals(Session.Scope.today(d), sessionScope(Screen.TODAY, emptyList()))
        assertEquals(Session.Scope.program(5), sessionScope(Screen.PROGRAMS, listOf(Sub.Prog(5), Sub.Edit(EditTarget(bellId = 3)))))
        assertEquals(Session.Scope.program(5), sessionScope(Screen.PROGRAMS, listOf(Sub.Prog(5), Sub.Day(5, 2), Sub.Edit(EditTarget(bellId = 3)))))
        assertEquals(Session.Scope.today(d - 1), sessionScope(Screen.TODAY, listOf(Sub.Edit(EditTarget(bellId = 3, date = d - 1)))))
        assertNull(sessionScope(Screen.PROGRAMS, emptyList()))
        assertNull(sessionScope(Screen.SETTINGS, listOf(Sub.Admin)))
    }

    @Test fun newDeviceListIncludesPauseAndSound() {
        assertEquals(Act.DEFAULTS + Act.PAUSE + Act.SOUND, Lock.initial(oldQuickEdit = false, fresh = true))
        assertEquals(Act.DEFAULTS, Lock.initial(oldQuickEdit = false, fresh = false))
        assertTrue(Lock.initial(oldQuickEdit = true, fresh = true).isEmpty())
    }

    @Test fun cloudInstallKeepsTheDevicePasswordList() {
        val p = Prefs(ctx)
        p.locked = setOf(Act.PAUSE)
        val f = File(ctx.cacheDir, "cloud-131.zip")
        try {
            f.outputStream().use { Backup.write(ctx, it) }
            p.locked = setOf(Act.SOUND, Act.COURSE_STOP)
            Backup.importFrom(ctx, Uri.fromFile(f), cloud = true)
            assertEquals(setOf(Act.SOUND, Act.COURSE_STOP), p.locked)
            // Nhập file sao lưu thường (không phải cloud) thì vẫn lấy danh sách trong file như cũ.
            Backup.importFrom(ctx, Uri.fromFile(f))
            assertEquals(setOf(Act.PAUSE), p.locked)
        } finally { f.delete() }
    }

    @Test fun adminHasNoRememberSwitch() {
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Mật khẩu").performClick()
        rule.onNodeWithText("Yêu cầu mật khẩu").performScrollTo().assertExists()
        rule.onAllNodesWithText("Nhớ mật khẩu 10 phút").assertCountEquals(0)
    }
}

/** Mục 1: app ra nền (màn hình tắt, bấm Home) thì khóa lại. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MatKhauRaNenTest {
    @Test fun stoppingTheAppLocksTheSession() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("ui", 0).edit().putBoolean("seenCheck", true).commit()
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            val s = Session.Scope.today(LocalDate.now().toEpochDay())
            sc.onActivity { Session.at(s); Session.unlockedAt(s) }
            assertEquals(s, Session.unlocked)
            sc.moveToState(Lifecycle.State.CREATED)
            assertNull(Session.unlocked)
        }
    }
}
