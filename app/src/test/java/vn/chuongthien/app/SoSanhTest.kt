package vn.chuongthien.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.ui.*

/** Ảnh so sánh từng màn (có thao tác: giữ lâu, mở menu, hộp thoại) để anh Việt chọn giữa bản 0.1.19 và mockup. Cùng một file chạy ở cả hai bản. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class SoSanhTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dir = (System.getProperty("shots.dir") ?: "build/shots") + "/so-sanh"
    private val n = {}

    private fun shot(name: String, act: () -> Unit = {}, content: @Composable () -> Unit) {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { content() } }
        repeat(3) { rule.waitForIdle(); Thread.sleep(150) }
        act()
        repeat(3) { rule.waitForIdle(); Thread.sleep(150) }
        captureScreenRoboImage("$dir/$name.png")
    }

    /** Giữ lâu một dòng; danh sách đọc từ cơ sở dữ liệu nên chờ dòng đó hiện ra đã. */
    private fun hold(text: String) {
        val row = hasText(text, substring = true) and hasClickAction()
        // Dòng có thể nằm dưới màn (đang có khóa chạy thì phía trên thêm một khung), danh sách chưa vẽ dòng đó: vừa chờ vừa cuộn tới.
        fun reach() = runCatching { rule.onAllNodes(hasScrollToIndexAction())[0].performScrollToNode(row) }.isSuccess
        rule.waitMain { reach() }
        repeat(3) { rule.waitForIdle(); Thread.sleep(150) }
        rule.waitMain { reach() }
        rule.onAllNodes(row)[0].performTouchInput { longClick() }
    }

    private fun course() = runBlocking {
        if (Courses.list(ctx).any { it.state == Courses.RUNNING }) return@runBlocking
        // Test khác chạy trước có thể để lại khóa xếp vào ngày mai: khóa đó trùng ngày thì khóa ở đây không bắt đầu được.
        Courses.list(ctx).forEach { Courses.delete(ctx, it.run) }
        Courses.startNow(ctx, 2, 3)
    }

    @Test fun todayCourse() { course(); shot("hom-nay-khoa") { TodayScreen(n, {}, n, n, n, n, {}) } }
    @Test fun menu() = shot("menu") { AppRoot(false, 1, {}) }
    @Test fun editExisting() {
        val id = runBlocking { AppDb.get(ctx).bells().all().filter { it.programId == 1L }.minBy { it.hour * 60 + it.minute }.id }
        shot("sua-chuong-co-san") { EditBellScreen(EditTarget(bellId = id), n, {}) }
    }
    @Test fun scheduleRunning() { course(); runBlocking { Courses.add(ctx, 2, Courses.today() + 30, false); Courses.add(ctx, 2, Courses.today() + 60, false) }; shot("lich-khoa-dang-chay") { ScheduleScreen(n, n, {}) } }
    @Test fun changeDay() {
        course()
        shot("doi-ngay-dang-o", {
            // Danh sách khóa đọc từ cơ sở dữ liệu rồi mới hiện; bản 1.6: nút Đổi ngày nằm ngay trên thẻ khóa.
            rule.waitMain { rule.onAllNodesWithText("Đổi ngày").fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText("Đổi ngày").performClick()
        }) { ScheduleScreen(n, n, {}) }
    }
    @Test fun holdDay() = shot("giu-lau-ngay", { hold("Ngày 1") }) {
        ProgramScreen(2, n, {}, {}, { _, _ -> }, {}, {})
    }
    @Test fun holdProgram() = shot("giu-lau-chuong-trinh", { hold("Khóa 10 ngày") }) {
        ProgramsScreen(n, {}, n)
    }
    @Test fun programOptions() = shot("tuy-chon-chuong-trinh", { rule.onNodeWithContentDescription("Tùy chọn chương trình").performClick() }) {
        ProgramScreen(2, n, {}, {}, { _, _ -> }, {}, {})
    }
    @Test fun pause() = shot("tam-tat") { PauseSheet(n) }
    @Test fun ringtones() = shot("nhac-chuong") { RingtonesScreen(n) }
    @Test fun history() {
        runBlocking {
            val h = AppDb.get(ctx).history()
            val now = System.currentTimeMillis()
            listOf(
                vn.chuongthien.app.data.HistoryEntry(bellName = "Thiền nhóm", scheduledAt = now - 3_600_000, status = "played", output = "Loa Bluetooth: Loa hội trường"),
                vn.chuongthien.app.data.HistoryEntry(bellName = "Ăn sáng", scheduledAt = now - 7_200_000, status = "stopped", output = "Loa điện thoại", detail = "Dừng sau 0:40"),
                vn.chuongthien.app.data.HistoryEntry(bellName = "Thiền sáng", scheduledAt = now - 10_800_000, status = "missed", detail = "Máy tắt nguồn lúc đó"),
                vn.chuongthien.app.data.HistoryEntry(bellName = "Thức dậy", scheduledAt = now - 90_000_000, status = "failed", output = "Loa điện thoại", detail = "Không đọc được file nhạc"),
            ).forEach { h.insert(it) }
        }
        shot("lich-su") { HistoryScreen(n) }
    }
    @Test fun firstSetup() = shot("thiet-lap-ban-dau") { CheckScreen(n, true) }
    @Test fun addRun() = shot("them-lich") { AddRunScreen(0, n) }
    @Test fun create() = shot("tao-chuong-trinh") { CreateProgramScreen(n, {}) }
    @Test fun settings() = shot("cai-dat") { SettingsScreen(n, 0, {}, {}) }
    @Test fun admin() = shot("quan-tri") { AdminScreen(n) }
    @Test fun adminOpen() = shot("quan-tri-mo-danh-sach", {
        rule.onNodeWithText("Mã PIN").performClick()
    }) { AdminScreen(n) }
    @Test fun check() = shot("khac-phuc") { CheckScreen(n, false) }
    @Test fun add() = shot("them-chuong") { EditBellScreen(EditTarget(programId = 1), n, {}) }
    private fun ring(groupSit: Boolean) = vn.chuongthien.app.alarm.RingService.RingState(
        title = "Thiền nhóm buổi sáng", at = System.currentTimeMillis(), output = "Loa Bluetooth: Loa hội trường", preview = true,
        warning = "Mức âm lượng đang thấp, có thể nghe không rõ", plan = "Ngày 3 · Khóa 10 ngày", track = "Chuông chùa buổi sáng rất dài để thử xuống dòng cho chữ căn giữa",
        autoOffAt = System.currentTimeMillis() + 95_000, audio = "Báo thức · 12/15", groupSit = groupSit,
    )
    @Test fun ringGroupSit() = shot("man-chuong-thien-chung") { RingContent(ring(true), {}, { 30_000 to 120_000 }) }
    @Test fun ringCountdown() = shot("man-chuong-dem-nguoc") { RingContent(ring(false), {}) }
}
