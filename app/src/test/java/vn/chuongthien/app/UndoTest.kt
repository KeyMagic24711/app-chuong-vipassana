package vn.chuongthien.app

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.data.Undo
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.UndoHost
import vn.chuongthien.app.ui.UndoState
import vn.chuongthien.app.ui.rememberUndoState
import java.io.File
import java.time.LocalDate

/** Hoàn tác xóa: chèn lại đúng như cũ (id, liên kết, Chế độ mặc định, khóa đang chạy, file nhạc). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UndoTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)

    @After fun clean() = runBlocking {
        db.runs().all().forEach { Courses.delete(ctx, it) }
        Plan.setDefault(ctx, Seed.DEFAULT_ID)
    }

    @Test fun bellComesBackWithSameId() = runBlocking {
        val b = db.bells().program(Seed.DEFAULT_ID).first()
        BellOps.direct(ctx, b, null)
        assertNull(db.bells().get(b.id))
        Undo.restoreBell(ctx, b)
        assertEquals(b, db.bells().get(b.id))
    }

    @Test fun programComesBackAsDefaultWithBells() = runBlocking {
        val p = db.programs().get(Seed.DEFAULT_ID)!!
        val bells = db.bells().program(p.id)
        val snap = Undo.snapProgram(ctx, p)
        assertTrue(snap.wasDefault)
        db.bells().deleteProgram(p.id); db.programs().delete(p); Plan.setDefault(ctx, 0)
        Undo.restoreProgram(ctx, snap)
        assertEquals(p, db.programs().get(p.id))
        assertEquals(bells, db.bells().program(p.id))
        assertEquals(p.id, Prefs(ctx).defaultProgramId)
    }

    @Test fun runningCourseComesBackRunningWithItsOwnEdits() = runBlocking {
        Courses.startNow(ctx, 2, 3)
        val info = Courses.running(ctx)!!
        val copyId = info.run.copyId
        val b = db.bells().program(copyId).first()
        BellOps.direct(ctx, b, b.copy(name = "sửa riêng"))
        val bells = db.bells().program(copyId)
        val snap = Undo.snapRun(ctx, info.run)
        Courses.delete(ctx, info.run)
        assertNull(Courses.running(ctx))
        Undo.restoreRun(ctx, snap)
        val back = Courses.running(ctx)!!
        assertEquals(info.run.id, back.run.id)
        assertEquals(copyId, back.run.copyId)
        assertEquals(bells, db.bells().program(copyId))
        assertEquals(copyId, Plan.of(ctx, LocalDate.now()).main.program.id)
        val logs = db.history().observeRecent().first().filter { it.status == "course" && it.id > snap.lastLog }
        assertTrue(logs.isEmpty())
    }

    @Test fun soundComesBackWithFileAndBells() = runBlocking {
        val dir = RingService.musicDir(ctx).apply { mkdirs() }
        File(dir, "undo_test.mp3").writeBytes(ByteArray(10))
        val id = db.ringtones().insert(Ringtone(name = "Thử hoàn tác", uri = "file:undo_test.mp3", builtIn = false, durationMs = 1000))
        val r = db.ringtones().get(id)!!
        val b = db.bells().program(Seed.DEFAULT_ID).first()
        db.bells().update(b.copy(ringtoneId = id))
        val snap = Undo.deleteSound(ctx, r)!!
        assertNull(db.ringtones().get(id))
        assertNotEquals(id, db.bells().get(b.id)!!.ringtoneId)
        assertFalse(File(dir, "undo_test.mp3").exists())
        Undo.restoreSound(ctx, snap)
        assertEquals(r, db.ringtones().get(id))
        assertEquals(id, db.bells().get(b.id)!!.ringtoneId)
        assertTrue(File(dir, "undo_test.mp3").exists())
        // không hoàn tác: chốt thì file tạm bị xóa
        val snap2 = Undo.deleteSound(ctx, db.ringtones().get(id)!!)!!
        Undo.commitSound(snap2)
        assertFalse(snap2.kept!!.exists())
        db.bells().update(b)
    }

    private var undone = 0
    private var committed = 0
    private lateinit var state: UndoState

    private fun host() {
        Lang.set(ctx, Lang.VI)
        rule.setContent {
            ChuongTheme(1) {
                state = rememberUndoState()
                UndoHost(state)
                Button(onClick = { state.offer(UndoState.Item("Đã xóa chuông 04:30", undo = { undone++ }, commit = { committed++ })) }) { Text("XÓA") }
            }
        }
    }

    @Test fun undoActionRestores() {
        host()
        rule.onNodeWithText("XÓA").performClick()
        rule.onNodeWithText("Đã xóa chuông 04:30").assertExists()
        rule.onNodeWithText("Hoàn tác").performClick()
        rule.waitUntil(5_000) { undone == 1 }
        assertEquals(0, committed)
    }

    @Test fun timeoutCommits() {
        host()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("XÓA").performClick()
        rule.mainClock.advanceTimeBy(UndoState.SHOW_MS + 1_000)
        rule.mainClock.autoAdvance = true
        rule.waitUntil(5_000) { committed == 1 }
        rule.onAllNodesWithText("Hoàn tác").assertCountEquals(0)
        assertEquals(0, undone)
    }

    @Test fun secondDeleteCommitsTheFirst() {
        host()
        rule.onNodeWithText("XÓA").performClick()
        rule.onNodeWithText("XÓA").performClick()
        rule.waitUntil(5_000) { committed == 1 }
        rule.onNodeWithText("Hoàn tác").performClick()
        rule.waitUntil(5_000) { undone == 1 }
        assertEquals(1, committed)
    }

    @Test fun leavingTheScreenCommits() {
        host()
        rule.onNodeWithText("XÓA").performClick()
        Thread.sleep(1_100)
        rule.runOnIdle { state.navigated() }
        rule.waitUntil(5_000) { committed == 1 }
    }
}
