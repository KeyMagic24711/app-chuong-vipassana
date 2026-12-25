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
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class HelpTest {
    @get:Rule val rule = createComposeRule()

    /** Bài không có màn hình mà đổi ngôn ngữ thì để lại thay đổi chưa báo, làm bài sau chờ mãi: báo ngay và trả về tiếng Việt. */
    @org.junit.After fun down() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
    }

    @Test fun helpOpensAndCloses() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        // Bản 1.6: khối Mật khẩu chỉ còn ở máy đang dùng mật khẩu cũ, chưa đặt mã PIN.
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        vn.chuongthien.app.data.Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        kotlinx.coroutines.runBlocking { vn.chuongthien.app.data.Admin.set(ctx, "matkhau1") }
        vn.chuongthien.app.data.Prefs(ctx).askPassword = true
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        val key = "Bỏ chọn thao tác nào thì thao tác đó không cần mật khẩu."
        rule.onAllNodesWithText(key).assertCountEquals(0)
        // Bản 1.5: mở ô Mật khẩu — có 3 nút ?: Mật khẩu, Yêu cầu mật khẩu, Danh sách thao tác (thu gọn).
        rule.onNodeWithText("Mã PIN").performClick()
        val helps = rule.onAllNodesWithContentDescription("Giải thích")
        assertEquals(3, helps.fetchSemanticsNodes().size)
        helps[2].performScrollTo().performClick()
        rule.onNodeWithText(key).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onAllNodesWithText(key).assertCountEquals(0)
        // Mở danh sách: chỉ nhóm Chương trình chuông và 8 thao tác có điều khó thấy mới có nút ?
        // (rà soát thu5, C6: thêm nút ? cho Thêm, sửa nhạc chuông, ghi rõ tải từ kho âm thanh không cần mật khẩu).
        rule.onNodeWithContentDescription("Mở danh sách").performScrollTo().performClick()
        assertEquals(3 + 1 + 8, rule.onAllNodesWithContentDescription("Giải thích").fetchSemanticsNodes().size)
        // Không còn phần Quên mật khẩu
        rule.onAllNodesWithText("Quên mật khẩu", substring = true).assertCountEquals(0)
    }

    /** Bước 3: hộp ? tách dòng gạch đầu dòng thành dòng riêng có dấu chấm tròn (thụt lề treo). */
    @Test fun helpShowsBulletLines() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        // Mở ô Sao lưu cloud: nút ? đầu tiên có 3 dòng gạch đầu dòng.
        rule.onNodeWithText("Sao lưu cloud").performScrollTo().performClick()
        rule.onAllNodesWithContentDescription("Giải thích")[0].performScrollTo().performClick()
        rule.onNodeWithText("Tải bản sao lưu lên cloud: dùng ở máy đã soạn chương trình; cloud giữ 7 bản mới nhất.").assertExists()
        rule.onNodeWithText("Các bản tự sao lưu trên máy này: khôi phục bản trước khi cài nhầm.").assertExists()
        rule.onAllNodesWithText("•").assertCountEquals(3)
        rule.onAllNodesWithText("- ", substring = true).assertCountEquals(0)
    }

    /** Bước 3: ba nút ? mới (Chương trình chuông, Tự sao lưu mỗi ngày, Chống bấm nhầm). */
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
            // Bản 1.3.1 (mục 13): tự sao lưu giữ 30 bản mới nhất (bản 1.3 không giới hạn).
            "Giữ 30 bản mới nhất; xóa bớt ở Cài đặt › Sao lưu và đổi máy › Khôi phục bản tự sao lưu. File sao lưu không chứa mật khẩu.",
            "Bật thì mọi thao tác sửa chuông, lịch khóa, cài đặt đều hỏi mã PIN một lần, dùng tới khi rời app.",
        ).forEachIndexed { i, line ->
            rule.runOnIdle { screen.intValue = i }
            // Bản 1.6b: Cài đặt có thêm nút ? của Ghim màn hình, nút đầu là Chống bấm nhầm.
            val btn = rule.onAllNodesWithContentDescription("Giải thích")[0]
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
