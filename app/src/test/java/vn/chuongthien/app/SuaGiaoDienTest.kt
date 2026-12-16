package vn.chuongthien.app

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.height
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
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.ui.*

/**
 * Sửa giao diện theo file yêu cầu anh gửi 16/12/2026, mục A đến F
 * (mockup ban-giao/mockup-v1.2/sua-16-12.html, anh duyệt 16/12 "Duyệt làm mã").
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SuaGiaoDienTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before fun vi() = Lang.set(ctx, Lang.VI)
    @After fun reset() { TextSize.set(ctx, 1); Prefs(ctx).askPassword = false }

    /** A1: chọn cỡ chữ chỉ đổi dòng Xem trước; Hủy giữ cỡ cũ; Áp dụng mới đổi cả app. */
    @Test fun textSizeAppliesOnlyAfterApply() {
        TextSize.set(ctx, 1)
        val open = mutableIntStateOf(1)
        rule.setContent { ChuongTheme(1) { if (open.intValue > 0) androidx.compose.runtime.key(open.intValue) { TextSizeDialog { open.intValue = 0 } } } }
        val before = rule.onNodeWithTag("size-preview").getBoundsInRoot().height
        rule.onNodeWithText("Rất lớn").performClick()
        rule.waitForIdle()
        assertEquals("chữ cả app chưa đổi", 1, TextSize.current)
        assertTrue("dòng xem trước to lên", rule.onNodeWithTag("size-preview").getBoundsInRoot().height > before)
        rule.onAllNodesWithText("Cỡ chữ đổi ngay", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Hủy").performClick()
        rule.waitForIdle()
        assertEquals("Hủy thì giữ cỡ cũ", 1, TextSize.current)
        rule.runOnIdle { open.intValue = 2 }
        rule.onNodeWithText("Lớn").performClick()
        rule.onNodeWithText("Áp dụng").performClick()
        rule.waitForIdle()
        assertEquals(2, TextSize.current)
    }

    /** A2, A3: đoạn giới thiệu Tắt loa ngoài nằm sau dấu ?; dòng trạng thái "Bluetooth" và "Chưa kết nối" cùng một dòng. */
    @Test fun speakerIntroBehindHelpAndStatusOnOneLine() {
        rule.setContent { ChuongTheme(1) { SpeakerScreen {} } }
        val intro = "Khi nối tai nghe dây hoặc loa Bluetooth, chuông chỉ phát ra đó."
        rule.onAllNodesWithText(intro, substring = true).assertCountEquals(0)
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onNodeWithText(intro, substring = true).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        val label = rule.onNodeWithText("Bluetooth").getBoundsInRoot()
        val value = rule.onNodeWithText("Chưa kết nối").getBoundsInRoot()
        assertTrue("cùng một dòng", value.top < label.bottom && label.top < value.bottom)
        assertTrue("tên thiết bị bên phải", value.left > label.right)
        rule.onAllNodesWithText("Đang nối").assertCountEquals(0)
    }

    /** A4: đoạn chữ mờ đầu màn Khôi phục bản tự sao lưu chuyển vào dấu ? trên thanh tiêu đề. */
    @Test fun restoreIntroBehindHelp() {
        rule.setContent { ChuongTheme(1) { RestoreScreen {} } }
        rule.onAllNodesWithText("App kiểm tra lúc 0h", substring = true).assertCountEquals(0)
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onNodeWithText("hoặc xóa bản không cần nữa", substring = true).assertExists()
    }

    /** B1: phần chọn ngày của khóa thu gọn thành dòng "Chọn ngày khác của khóa", có dấu ?, bấm mới xổ ra. */
    @Test fun startCourseDayPickerIsFolded() {
        rule.setContent { ChuongTheme(1) { StartCourseScreen {} } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Chọn ngày khác của khóa").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("(ngày bắt đầu khóa)", substring = true).assertExists()
        rule.onAllNodesWithText("Ngày 3").assertCountEquals(0)
        rule.onAllNodesWithText("Hôm nay là ngày nào của khóa").assertCountEquals(0)
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onNodeWithText("khóa đã bắt đầu từ trước", substring = true).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onNodeWithTag("other-day").performClick()
        rule.onNodeWithText("Ngày 3").performScrollTo().performClick()
        rule.onNodeWithText("Hôm nay là Ngày 3 của khóa", substring = true).assertExists()
        rule.onNodeWithTag("other-day").performClick()
        rule.onAllNodesWithText("Ngày 3").assertCountEquals(0)
    }

    /** C1: danh sách Chương trình chuông không còn dòng chữ mờ, chỉ còn dấu ?. */
    @Test fun programsListHasNoIntroLine() {
        rule.setContent { ChuongTheme(1) { ProgramsScreen({}, {}, {}) } }
        rule.onAllNodesWithText("Mỗi chương trình là một bộ giờ chuông", substring = true).assertCountEquals(0)
        rule.onNodeWithContentDescription("Giải thích").assertExists()
    }

    /** C2: chương trình một ngày luôn có hai nút Thêm chuông, Thêm ngày xếp dọc; không còn câu "chưa chạy" và nút tròn +. */
    @Test fun oneDayProgramAlwaysHasBothButtons() {
        val db = AppDb.get(ctx)
        val pid = runBlocking { db.programs().insert(Program(name = "Thiền buổi tối", isCourse = false, dayCount = 1)) }
        var added = 0
        val id = mutableIntStateOf(0)
        rule.setContent {
            ChuongTheme(1) {
                ProgramScreen(if (id.intValue == 0) pid else 1L, {}, {}, {}, { _, _ -> added++ }, {}, {})
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Ngày này chưa có chuông nào.").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("chưa chạy", substring = true).assertCountEquals(0)
        val add = rule.onNodeWithText("+ Thêm chuông").assertExists().getBoundsInRoot()
        val day = rule.onNodeWithText("Thêm ngày").assertExists().getBoundsInRoot()
        assertTrue("xếp dọc", day.top >= add.bottom)
        rule.onAllNodesWithText("Thêm chuông").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Thêm chuông").assertCountEquals(0)
        rule.onNodeWithText("+ Thêm chuông").performClick()
        assertEquals(1, added)
        // Chương trình đã có chuông (Ngày không có khóa thiền): vẫn đủ hai nút ở cuối.
        rule.runOnIdle { id.intValue = 1 }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Thêm ngày").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("+ Thêm chuông").performScrollTo().assertExists()
        rule.onAllNodesWithContentDescription("Thêm chuông").assertCountEquals(0)
        runBlocking { db.programs().get(pid)?.let { db.programs().delete(it) } }
    }

    /** D1: Lịch khóa thiền có dấu ? giải thích ngắn màn này dùng làm gì. */
    @Test fun scheduleHasHelp() {
        rule.setContent { ChuongTheme(1) { ScheduleScreen({}, {}, {}) } }
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onNodeWithText("app tự chạy chương trình chuông của khóa", substring = true).assertExists()
    }

    /** E1 đến E5: Quản trị. */
    @Test fun adminTextsAndPasswordSwitchGraysTheTwoRows() {
        Prefs(ctx).askPassword = false
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Lối vào: chạm 10 lần dòng Phiên bản ở cuối Cài đặt.").assertExists()
        rule.onAllNodesWithText("Không hỏi mật khẩu", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Màn hình chính").performScrollTo().assertExists()
        rule.onAllNodesWithText("Màn hình chính và Ghim").assertCountEquals(0)
        rule.onAllNodesWithText("Công tắc").assertCountEquals(0)
        // Các cài đặt khác giữ nguyên.
        listOf("Hiện Tạm tắt chuông ở menu", "Kênh phát cho tai nghe và loa Bluetooth", "Thời gian lặng đánh thức loa Bluetooth", "Các bản tự sao lưu")
            .forEach { rule.onNodeWithText(it).performScrollTo().assertExists() }
        // Bật Mật khẩu tắt: Nhớ mật khẩu 10 phút và Danh sách thao tác cần mật khẩu không bấm được.
        rule.onNodeWithText("Danh sách thao tác cần mật khẩu").performScrollTo().assertIsNotEnabled()
        val offSwitches = rule.onAllNodes(isToggleable() and isNotEnabled()).fetchSemanticsNodes().size
        assertTrue("$offSwitches", offSwitches >= 2)
        rule.onNodeWithText("Danh sách thao tác cần mật khẩu").performClick()
        rule.onAllNodesWithText("Về mặc định").assertCountEquals(0)
        // Bật lên thì dùng được.
        rule.onAllNodes(isToggleable() and isEnabled() and isOff())[0].performScrollTo().performClick()
        assertTrue(Prefs(ctx).askPassword)
        rule.onNodeWithText("Danh sách thao tác cần mật khẩu").performScrollTo().assertIsEnabled().performClick()
        rule.onNodeWithText("Về mặc định").performScrollTo().assertExists()
    }

    /** F1: hướng dẫn là một trang; bấm chủ đề thì xổ ra tại chỗ, bấm lại thì thu gọn; tìm thì tự xổ ra. */
    @Test fun guideTopicsFoldInPlace() {
        val body = "Giữ biểu tượng Vipassana Bell, chọn Ghim."
        rule.setContent { ChuongTheme(1) { GuideScreen(Guide.USER, "Hướng dẫn sử dụng", 0, onBack = {}) } }
        rule.onNodeWithText("Bắt đầu nhanh").assertExists()
        rule.onAllNodesWithText(body).assertCountEquals(0)
        rule.onNodeWithText("Ghim màn hình").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(body).assertExists()
        // Vẫn là trang cũ: không có thanh tiêu đề mới, các chủ đề khác vẫn còn.
        rule.onNodeWithText("Hướng dẫn sử dụng").assertExists()
        rule.onNodeWithText("Ghim màn hình").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText(body).assertCountEquals(0)
        rule.onNode(hasSetTextAction()).performTextInput("ghim")
        rule.waitForIdle()
        rule.onNodeWithText(body).performScrollTo().assertExists()
    }
}
