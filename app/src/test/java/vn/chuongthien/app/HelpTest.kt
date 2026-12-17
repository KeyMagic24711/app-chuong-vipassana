package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.BackupScreen
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.ProgramsScreen
import vn.chuongthien.app.ui.SettingsScreen
import vn.chuongthien.app.ui.courseHelp
import vn.chuongthien.app.ui.numberedHelp
import vn.chuongthien.app.ui.protectHelp
import vn.chuongthien.app.ui.seekHelp

/** Nút ?: lời giải thích ẩn sau nút, chạm thì hiện hộp thoại, Đã hiểu để đóng (chữ đã duyệt ở bản 1.2 Bước 3). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HelpTest {
    @get:Rule val rule = createComposeRule()

    @Test fun helpOpensAndCloses() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        val key = "Bỏ tích để cho phép thực hiện thao tác mà không cần mật khẩu."
        rule.onAllNodesWithText(key).assertCountEquals(0)
        // Mật khẩu, Bật Mật khẩu, Nhớ mật khẩu 10 phút, Danh sách thao tác (thu gọn), Màn hình chính, Tạm tắt, Hiện Hướng dẫn sử dụng, Kênh phát, Thời gian lặng, Sao lưu (bản 1.3)
        val helps = rule.onAllNodesWithContentDescription("Giải thích")
        assertEquals(10, helps.fetchSemanticsNodes().size)
        helps[3].performScrollTo().performClick()
        rule.onNodeWithText(key).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onAllNodesWithText(key).assertCountEquals(0)
        // Mở danh sách: chỉ nhóm Chương trình chuông và 7 thao tác có điều khó thấy mới có nút ?
        rule.onNodeWithContentDescription("Mở danh sách").performScrollTo().performClick()
        assertEquals(10 + 1 + 7, rule.onAllNodesWithContentDescription("Giải thích").fetchSemanticsNodes().size)
        // Không còn phần Quên mật khẩu
        rule.onAllNodesWithText("Quên mật khẩu", substring = true).assertCountEquals(0)
    }

    /** Bước 3: hộp ? tách dòng gạch đầu dòng thành dòng riêng có dấu chấm tròn (thụt lề treo). */
    @Test fun helpShowsBulletLines() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onAllNodesWithContentDescription("Giải thích")[7].performScrollTo().performClick()
        rule.onNodeWithText("Kênh nhạc (mặc định): loa điện thoại im khi có tai nghe hoặc loa Bluetooth.").assertExists()
        rule.onNodeWithText("Kênh báo thức: kêu được cả khi bật Không làm phiền, nhưng vài máy kêu cả loa điện thoại.").assertExists()
        rule.onAllNodesWithText("•").assertCountEquals(2)
        rule.onAllNodesWithText("- ", substring = true).assertCountEquals(0)
    }

    /** Nhớ mật khẩu 10 phút (mockup M1b): hộp ? có 2 dòng gạch đầu dòng. */
    @Test fun rememberPasswordHelp() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onAllNodesWithContentDescription("Giải thích")[2].performScrollTo().performClick()
        rule.onNodeWithText("Bật: nhập đúng mật khẩu một lần thì trong 10 phút sau, các thao tác cần mật khẩu làm luôn, không hỏi lại.").assertExists()
        rule.onNodeWithText("Tắt (mặc định): lần nào làm thao tác cần mật khẩu cũng phải nhập.").assertExists()
        rule.onNodeWithText("Chỉ dùng được khi Bật Mật khẩu đang bật.").assertExists()
        rule.onAllNodesWithText("•").assertCountEquals(2)
    }

    /** Bước 3: ba nút ? mới (Chương trình chuông, Tự sao lưu mỗi ngày, Ghim màn hình). */
    @Test fun newHelpButtons() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        val screen = androidx.compose.runtime.mutableIntStateOf(0)
        rule.setContent {
            ChuongTheme(1) {
                when (screen.intValue) {
                    0 -> ProgramsScreen({}, {}, {})
                    1 -> BackupScreen({}, {})
                    else -> SettingsScreen({}, 0, {}, {})
                }
            }
        }
        listOf(
            "Chương trình chuông là bộ giờ chuông theo từng ngày.",
            "Không giới hạn số bản. Xóa bớt bản cũ trong Quản trị › Sao lưu. File sao lưu không chứa mật khẩu.",
            "Ghim màn hình giữ Vipassana Bell luôn trên màn hình, người khác không chuyển sang app khác được.",
        ).forEachIndexed { i, line ->
            rule.runOnIdle { screen.intValue = i }
            val btn = rule.onNodeWithContentDescription("Giải thích")
            if (i == 0) btn.performClick() else btn.performScrollTo().performClick()
            rule.onNodeWithText(line).assertExists()
            rule.onNodeWithText("Đã hiểu").performClick()
        }
        // Dòng giải thích nhỏ dưới Tự sao lưu mỗi ngày đã bỏ (đã có nút ?)
        rule.runOnIdle { screen.intValue = 1 }
        rule.onAllNodesWithText("chỉ lưu bản mới khi dữ liệu có thay đổi", substring = true).assertCountEquals(0)
    }

    /** Lời "?" của 4 công tắc chương trình (anh duyệt 15/12): chia dòng, có gạch đầu dòng, không dòng nào quá dài. */
    @Test fun switchHelpIsSplitIntoShortLinesWithBullets() {
        for (lang in listOf(Lang.VI, Lang.EN)) {
            Lang.set(ApplicationProvider.getApplicationContext(), lang)
            for (h in listOf(courseHelp(), numberedHelp(), protectHelp(), seekHelp())) {
                val lines = h.split("\n")
                org.junit.Assert.assertTrue(h, lines.size >= 3)
                org.junit.Assert.assertTrue(h, lines.any { it.startsWith("- ") })
                org.junit.Assert.assertTrue(h, lines.all { it.length <= 120 })
            }
        }
    }
}
