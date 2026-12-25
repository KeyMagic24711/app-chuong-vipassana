package vn.chuongthien.app

import androidx.compose.runtime.mutableIntStateOf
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
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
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
        val before = previewFontSize()
        rule.onNodeWithText("Rất lớn").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("chữ cả app chưa đổi", 1, TextSize.current)
        assertTrue("dòng xem trước to lên", previewFontSize() > before)
        rule.onAllNodesWithText("Cỡ chữ đổi ngay", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Hủy").performClick()
        rule.waitForIdle()
        assertEquals("Hủy thì giữ cỡ cũ", 1, TextSize.current)
        rule.runOnIdle { open.intValue = 2 }
        rule.onNodeWithText("Lớn").performScrollTo().performClick()
        rule.onNodeWithText("Áp dụng").performClick()
        rule.waitForIdle()
        assertEquals(2, TextSize.current)
    }

    /** Cỡ chữ (sp) của dòng Xem trước, đọc từ chữ đã vẽ: không phụ thuộc khung có bị cắt hay không. */
    private fun previewFontSize(): Float {
        val node = rule.onNodeWithTag("size-preview").fetchSemanticsNode()
        val res = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(res)
        return res.first().layoutInput.style.fontSize.value
    }

    /** Bản 1.6: chọn nơi kêu bằng hai thẻ có lời giải thích sẵn, không còn dấu ?; "Bluetooth" và "Chưa kết nối" cùng một dòng. */
    @Test fun speakerChoicesAreExplainedAndStatusOnOneLine() {
        rule.setContent { ChuongTheme(1) { SpeakerScreen {} } }
        rule.onNodeWithText("Có loa Bluetooth hay tai nghe thì phát cả hai").assertExists()
        rule.onNodeWithText("Mất kết nối thì chuông về loa điện thoại, không mất chuông").assertExists()
        val label = rule.onNodeWithText("Bluetooth").getBoundsInRoot()
        val value = rule.onNodeWithText("Chưa kết nối").getBoundsInRoot()
        assertTrue("cùng một dòng", value.top < label.bottom && label.top < value.bottom)
        assertTrue("tên thiết bị bên phải", value.left > label.right)
        rule.onAllNodesWithText("Đang nối").assertCountEquals(0)
    }

    /** A4: đoạn chữ mờ đầu màn Khôi phục bản tự sao lưu chuyển vào dấu ? trên thanh tiêu đề. */
    @Test fun restoreIntroBehindHelp() {
        rule.setContent { ChuongTheme(1) { RestoreScreen {} } }
        rule.onAllNodesWithText("kiểm tra lúc 0:00", substring = true).assertCountEquals(0)
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onNodeWithText("kiểm tra lúc 0:00", substring = true).assertExists()
        rule.onNodeWithText("Chọn một bản để khôi phục hoặc xóa.", substring = true).assertExists()
    }

    /** B1: phần chọn ngày của khóa thu gọn thành dòng "Chọn ngày khác của khóa", có dấu ?, bấm mới xổ ra. */
    @Test fun startCourseDayPickerIsFolded() {
        rule.setContent { ChuongTheme(1) { StartCourseScreen {} } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Chọn ngày khác của khóa").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("(ngày nhập khóa)", substring = true).assertExists()
        rule.onAllNodesWithText("Ngày 3").assertCountEquals(0)
        rule.onAllNodesWithText("Hôm nay là ngày nào của khóa").assertCountEquals(0)
        rule.onNodeWithContentDescription("Giải thích").tap()
        rule.onNodeWithText("cài app lúc khóa đã bắt đầu", substring = true).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onNodeWithTag("other-day").tap()
        // Bản 1.6b (mục T): không có ngày trước Ngày 0.
        rule.onAllNodesWithText("Ngày -1").assertCountEquals(0)
        rule.onNodeWithText("Ngày 3").tap()
        rule.onNodeWithText("là Ngày 3. Ngày nhập khóa", substring = true).assertExists()
        rule.onNodeWithTag("other-day").tap()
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
        val many = runBlocking {
            val id2 = db.programs().insert(Program(name = "Chương trình nhiều chuông", isCourse = false, dayCount = 1))
            db.bells().insertAll((1..10).map { Bell(hour = 5 + it, minute = 0, name = "Chuông thử $it", ringtoneId = 0, programId = id2) })
            id2
        }
        var added = 0
        val id = androidx.compose.runtime.mutableLongStateOf(pid)
        rule.setContent {
            ChuongTheme(1) {
                ProgramScreen(id.longValue, {}, {}, {}, { _, _ -> added++ }, {}, {})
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
        // Chương trình đã có nhiều chuông: vẫn đủ hai nút ở cuối danh sách (danh sách cuộn, phải cuộn xuống mới thấy).
        rule.runOnIdle { id.longValue = many }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Chuông thử 1", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("+ Thêm chuông"))
        rule.onNodeWithText("+ Thêm chuông").assertExists()
        rule.onNodeWithText("Thêm ngày").assertExists()
        rule.onAllNodesWithContentDescription("Thêm chuông").assertCountEquals(0)
        runBlocking {
            for (x in listOf(pid, many)) { db.bells().deleteProgram(x); db.programs().get(x)?.let { db.programs().delete(it) } }
        }
    }

    /** D1: Lịch khóa thiền có dấu ? giải thích ngắn màn này dùng làm gì. */
    @Test fun scheduleHasHelp() {
        rule.setContent { ChuongTheme(1) { ScheduleScreen({}, {}, {}) } }
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onNodeWithText("app tự chạy chuông của khóa", substring = true).assertExists()
    }

    /** E1 đến E5: Quản trị bản 1.6 còn 4 ô; Màn hình chính chuyển sang Cài đặt › Màn trực; khối mật khẩu cũ nằm trong ô Mã PIN khi máy còn mật khẩu cũ. */
    @Test fun adminTextsAndPasswordSwitchGraysTheTwoRows() {
        vn.chuongthien.app.data.Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        runBlocking { vn.chuongthien.app.data.Admin.set(ctx, "matkhau1") }
        Prefs(ctx).askPassword = false
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Cách mở: chạm 10 lần vào dòng Phiên bản ở cuối Cài đặt.").assertExists()
        rule.onAllNodesWithText("Không hỏi mật khẩu", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Màn hình chính").assertCountEquals(0)
        rule.onAllNodesWithText("Màn hình chính và Ghim").assertCountEquals(0)
        rule.onAllNodesWithText("Công tắc").assertCountEquals(0)
        listOf("Mã PIN", "Điều khiển từ xa", "Sao lưu cloud", "Hướng dẫn quản trị")
            .forEach { rule.onNodeWithText(it).performScrollTo().assertExists() }
        // Mở ô Mã PIN để kiểm tra Yêu cầu mật khẩu và Danh sách thao tác cần mật khẩu.
        rule.onNodeWithText("Mã PIN").performScrollTo().performClick()
        rule.onNodeWithText("Danh sách thao tác cần mật khẩu").performScrollTo().assertIsNotEnabled()
        rule.onAllNodesWithText("Nhớ mật khẩu 10 phút").assertCountEquals(0)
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
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Máy đặt cố định và chống bấm nhầm"))
        rule.onNodeWithText("Máy đặt cố định và chống bấm nhầm").performClick()
        rule.waitForIdle()
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(body))
        rule.onNodeWithText(body).assertExists()
        // Vẫn là trang cũ: không có thanh tiêu đề mới, các chủ đề khác vẫn còn.
        rule.onNodeWithText("Hướng dẫn sử dụng").assertExists()
        rule.onNodeWithText("Máy đặt cố định và chống bấm nhầm").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText(body).assertCountEquals(0)
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        rule.onNode(hasSetTextAction()).performTextInput("ghim")
        rule.waitForIdle()
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(body))
        rule.onNodeWithText(body).assertExists()
    }
}
