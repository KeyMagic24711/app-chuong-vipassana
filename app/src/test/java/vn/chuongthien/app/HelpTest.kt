package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.ChuongTheme

/** Quản trị: lời giải thích dài ẩn sau nút ?, chạm thì hiện hộp thoại, Đã hiểu để đóng. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HelpTest {
    @get:Rule val rule = createComposeRule()

    @Test fun helpOpensAndCloses() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        rule.setContent { ChuongTheme(1) { AdminScreen {} } }
        val key = "Tích: việc đó phải nhập mật khẩu quản trị"
        rule.onAllNodesWithText(key, substring = true).assertCountEquals(0)
        // Quên mật khẩu, Hỏi mật khẩu, mục Thao tác (danh sách thu gọn), kênh/lặng, Tạm tắt
        val helps = rule.onAllNodesWithContentDescription("Giải thích")
        assertTrue(helps.fetchSemanticsNodes().size >= 3)
        helps[2].performScrollTo().performClick()
        rule.onNodeWithText(key, substring = true).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onAllNodesWithText(key, substring = true).assertCountEquals(0)
        // Mở danh sách: thêm 5 nhóm và mỗi việc một nút ?
        val before = helps.fetchSemanticsNodes().size
        rule.onNodeWithContentDescription("Mở danh sách").performScrollTo().performClick()
        assertTrue(rule.onAllNodesWithContentDescription("Giải thích").fetchSemanticsNodes().size >= before + 5 + vn.chuongthien.app.data.Act.entries.size)
    }
}
