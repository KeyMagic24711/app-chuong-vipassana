package vn.chuongthien.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.Guide
import vn.chuongthien.app.ui.GuideScreen
import java.io.File

/** Bản 1.2, Bước 11: mỗi dòng "Ảnh: ..." của Hướng dẫn sử dụng có ảnh chụp; dòng không có ảnh thì ẩn, không hiện chữ. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class GuideImagesTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun everyUserImageLineHasAShot() {
        val lines = File("src/main/assets/huong-dan-su-dung.md").readLines().filter { it.startsWith("Ảnh: ") }
        assertEquals(7, lines.size)
        assertEquals(lines.toSet(), Guide.IMAGES.keys)
        assertTrue(Guide.IMAGES.size <= 8)
        assertTrue(Guide.IMAGES.values.all { it.startsWith("guide/") && it.endsWith(".jpg") })
    }

    /** Ảnh hộp chọn màn hình chính là hộp của Android, không chụp được trong test: dòng này ẩn. */
    @Test fun adminChooserLineIsHidden() {
        assertNull(Guide.image(ctx, "Ảnh: hộp chọn ứng dụng màn hình chính."))
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { GuideScreen(Guide.ADMIN, "Hướng dẫn quản trị", 1, onBack = {}, onOpen = {}) } }
        rule.onAllNodesWithText("Ảnh:", substring = true).assertCountEquals(0)
    }

    /** Ảnh do workflow chụp không được commit vào kho. */
    @Test fun shotsAreNotCommitted() {
        assertTrue(File("../.gitignore").readText().contains("app/src/main/assets/guide/"))
    }
}
