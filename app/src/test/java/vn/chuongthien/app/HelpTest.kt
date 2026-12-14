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
        // Quên mật khẩu, Hỏi mật khẩu, nhóm Thao tác, 5 nhóm, mỗi việc một nút, 2 mục kênh/lặng, Tạm tắt
        val helps = rule.onAllNodesWithContentDescription("Giải thích")
        assertTrue(helps.fetchSemanticsNodes().size >= 3 + 5 + vn.chuongthien.app.data.Act.entries.size)
        helps[2].performScrollTo().performClick()
        rule.onNodeWithText(key, substring = true).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onAllNodesWithText(key, substring = true).assertCountEquals(0)
    }
}
