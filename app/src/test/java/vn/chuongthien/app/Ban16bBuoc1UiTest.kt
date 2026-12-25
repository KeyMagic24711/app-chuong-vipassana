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
                        SoundAskHost()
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
        // 1.6c, B8: hai mẫu máy đã có thì ghi Đã tải; bấm lại ở Khóa 10 ngày thì hỏi rồi mới tạo bản "Khóa 10 ngày (2)"
        rule.onAllNodesWithText("Tải về").assertCountEquals(6)
        rule.onAllNodesWithText("Đã tải").assertCountEquals(2)
        rule.onAllNodesWithText("Đã tải")[1].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain(5_000) { rule.onAllNodesWithText("Tải thêm một bản nữa?").fetchSemanticsNodes().isNotEmpty() }
        assertTrue("chưa đồng ý thì chưa thêm", runBlocking { db.programs().all().none { it.name == "Khóa 10 ngày (2)" } })
        rule.onNodeWithText("Tải thêm").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitMain(5_000) { runBlocking { db.programs().all().any { it.name == "Khóa 10 ngày (2)" } } }
        // 1.6c, B9: máy chưa có nhạc của mẫu thì hỏi tải; để sau thì mẫu vẫn ở lại và có Hoàn tác.
        rule.waitMain(5_000) { rule.onAllNodesWithText("Tải nhạc cho mẫu này?").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Để sau").performSemanticsAction(SemanticsActions.OnClick)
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

    @Test fun createProgramScreenHas3FieldsAndValidatesHint() {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { CreateProgramScreen(onBack = {}, onCreated = {}) } }
        rule.onAllNodesWithText("Bắt đầu từ").assertCountEquals(0)
        rule.onNodeWithText("Tên chương trình").assertExists()
        rule.onNodeWithText("Số ngày").assertExists()
        rule.onNodeWithText("Dùng cho khóa thiền").assertExists()
        rule.onNodeWithText("Lặp lại mỗi ngày").assertExists()

        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("Khóa 20 ngày")
        fields[1].performTextReplacement("22")
        rule.waitForIdle()
        rule.onNodeWithText("Ngày 1 đến Ngày 22").assertExists()
        rule.onAllNodes(isToggleable())[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("Ngày 0 đến Ngày 21").assertExists()
        rule.onNodeWithText("Tạo").assertIsEnabled()
    }

    @Test fun everyPresetNameLabelAndBellHasEnglishTranslationAndRoundTripsToVi() {
        val cat = vn.chuongthien.app.data.Presets.load(ctx)
        try {
            Lang.set(ctx, Lang.EN)
            for (t in cat.templates) {
                val enProg = vn.chuongthien.app.data.Names.program(t.name)
                assertNotEquals("Thiếu bản dịch mẫu ${t.name}", t.name, enProg)
                assertEquals("Quy ngược mẫu ${t.name}", t.name, vn.chuongthien.app.data.Names.programToVi(enProg))
                assertEquals("${t.name} (2)", vn.chuongthien.app.data.Names.programToVi("$enProg (2)"))
                assertEquals("$enProg (2)", vn.chuongthien.app.data.Names.program("${t.name} (2)"))
                assertEquals("${t.name} (bản sao)", vn.chuongthien.app.data.Names.programToVi("$enProg (copy)"))
                for (d in t.days) {
                    if (d.label.isNotEmpty()) {
                        assertTrue("Thiếu bản dịch nhãn ${d.label}", d.label in vn.chuongthien.app.data.Names.DAY_LABELS)
                        assertEquals(d.label, vn.chuongthien.app.data.Names.dayLabelToVi(vn.chuongthien.app.data.Names.dayLabel(d.label)))
                    }
                    for (b in d.bells) {
                        val base = vn.chuongthien.app.data.Names.stripTime(b.name)
                        assertTrue("Thiếu bản dịch chuông $base", base in vn.chuongthien.app.data.Names.BELL_BASES)
                        val enBell = vn.chuongthien.app.data.Names.bell(b.name)
                        assertEquals("Quy ngược chuông ${b.name}", b.name, vn.chuongthien.app.data.Names.bellToVi(enBell))
                    }
                }
            }
            // Mục D: "Ngày về" là "Last day", không phải "Departure day"; "Nhạc thiền chung" là "Group sitting audio".
            assertEquals("Last day", vn.chuongthien.app.data.Names.dayLabel("Ngày về"))
            assertEquals("Metta, last day", vn.chuongthien.app.data.Names.dayLabel("Metta, ngày về"))
            assertEquals("Group sitting audio", vn.chuongthien.app.data.Names.program("Nhạc thiền chung"))
            // Tên tự đặt không bị đổi.
            assertEquals("My custom bell 7:15", vn.chuongthien.app.data.Names.bellToVi("My custom bell 7:15"))
            assertEquals("Khóa đặc biệt", vn.chuongthien.app.data.Names.programToVi("Khóa đặc biệt"))
        } finally {
            Lang.set(ctx, Lang.VI)
        }
    }
}
