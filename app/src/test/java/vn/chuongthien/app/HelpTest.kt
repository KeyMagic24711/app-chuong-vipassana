package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
        rule.onAllNodesWithText("Bật: thêm, sửa, xóa chuông", substring = true).assertCountEquals(0)
        val helps = rule.onAllNodesWithContentDescription("Giải thích")
        helps.assertCountEquals(5)
        helps[1].performScrollTo().performClick()
        rule.onNodeWithText("Bật: thêm, sửa, xóa chuông", substring = true).assertExists()
        rule.onNodeWithText("Đã hiểu").performClick()
        rule.onAllNodesWithText("Bật: thêm, sửa, xóa chuông", substring = true).assertCountEquals(0)
    }
}
