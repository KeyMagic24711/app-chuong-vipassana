package vn.chuongthien.app

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Seed
import vn.chuongthien.app.ui.*

/**
 * Bản 1.6b — Bước 1 (mục B, UI):
 * Màn Mẫu có sẵn thu gọn cuối danh sách + nút Tải về có Hoàn tác, và màn Tạo mẫu khóa gọn 3 mục.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Ban16bBuoc1UiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)

    @After fun clean() {
        runBlocking {
            db.runs().all().forEach { Courses.delete(ctx, it) }
            db.programs().all().filter { it.id > 2L }.forEach { Courses.dropProgram(db, it.id) }
            Plan.setDefault(ctx, Seed.DEFAULT_ID)
        }
        Lang.set(ctx, Lang.VI)
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    @Test fun programsScreenShowsCollapsibleBuiltInTemplatesAndInstallsWithUndo() {
        Lang.set(ctx, Lang.VI)
        rule.setContent {
            ChuongTheme(1) {
                val undo = rememberUndoState()
                CompositionLocalProvider(LocalUndo provides undo) {
                    Box {
                        ProgramsScreen({}, {}, {})
                        UndoHost(undo)
                    }
                }
            }
        }
        rule.onNodeWithText("Mẫu có sẵn · 8 mẫu").assertExists()
        // Mặc định thu gọn: chưa thấy "Khóa Satipatthana"
        rule.onAllNodesWithText("Khóa Satipatthana").assertCountEquals(0)
        // Bấm Hiện: thấy đủ mẫu có sẵn
        rule.onNodeWithText("Hiện").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("Khóa Satipatthana").assertExists()
        rule.onNodeWithText("Nhạc thiền chung").assertExists()
        // Bấm Tải về ở Khóa 10 ngày → tạo bản "Khóa 10 ngày (2)"
        val downloadButtons = rule.onAllNodesWithText("Tải về")
        assertEquals(8, downloadButtons.fetchSemanticsNodes().size)
        downloadButtons[1].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain(5_000) { runBlocking { db.programs().all().any { it.name == "Khóa 10 ngày (2)" } } }
        // Hoàn tác xóa bản vừa thêm và chờ việc hẹn lại trong UndoState xong hẳn.
        rule.waitMain(5_000) { rule.onAllNodesWithText("Hoàn tác").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Hoàn tác").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain(5_000) {
            rule.onAllNodesWithText("Hoàn tác").fetchSemanticsNodes().isEmpty() &&
                runBlocking { db.programs().all().none { it.name == "Khóa 10 ngày (2)" } }
        }
        // Chờ Scheduler.reschedule trong UndoState (chạy trên UiMain) thả Mutex xong hẳn trước khi kết thúc test.
        var settled = false
        val settleJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            vn.chuongthien.app.alarm.Scheduler.reschedule(ctx, vn.chuongthien.app.alarm.Scheduler.Mode.PLAIN)
            settled = true
        }
        rule.waitMain(5_000) { settled }
        runBlocking { settleJob.join() }
        assertFalse(runBlocking { db.programs().all().any { it.name == "Khóa 10 ngày (2)" } })
    }

    @Test fun createProgramScreenHas3FieldsAndCreatesNDays() {
        Lang.set(ctx, Lang.VI)
        var createdId = 0L
        rule.setContent { ChuongTheme(1) { CreateProgramScreen(onBack = {}, onCreated = { createdId = it }) } }
        rule.onAllNodesWithText("Bắt đầu từ").assertCountEquals(0)
        rule.onNodeWithText("Tên chương trình").assertExists()
        rule.onNodeWithText("Số ngày").assertExists()
        rule.onNodeWithText("Dùng cho khóa thiền").assertExists()

        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextReplacement("Khóa 20 ngày")
        fields[1].performTextReplacement("22")
        rule.onAllNodes(isToggleable())[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("Ngày 0 đến Ngày 21").assertExists()
        rule.onNodeWithText("Tạo").performClick()
        rule.waitMain(5_000) { createdId > 0L }
        val p = runBlocking { db.programs().get(createdId)!! }
        assertEquals("Khóa 20 ngày", p.name)
        assertEquals(22, p.dayCount)
        assertTrue(p.isCourse)
    }
}
