package vn.chuongthien.app

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.Guide
import vn.chuongthien.app.ui.GuideScreen
import java.io.File

/**
 * Bản 1.2 (anh chuyển từ 1.3 sang ngày 16/12, duyệt bản dịch): Hướng dẫn sử dụng và Hướng dẫn quản trị
 * có bản tiếng Anh; app chọn tiếng Anh thì hai trang hiện tiếng Anh, đổi lại tiếng Việt thì trang đổi theo.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class GuideEnTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun backToVietnamese() {
        Lang.set(ctx, Lang.VI)
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    /** Lời tiếng Anh trong app đúng nguyên văn bản anh đã duyệt ở ban-giao/huong-dan. */
    @Test fun englishAssetsAreTheApprovedText() {
        for ((approved, inApp) in listOf(
            "huong-dan-su-dung-v1.3.1-en.md" to "huong-dan-su-dung-en.md",
            "huong-dan-quan-tri-v1.4-en.md" to "huong-dan-quan-tri-en.md",
            "huong-dan-quan-tri-v1.4.md" to "huong-dan-quan-tri.md",
        )) assertEquals(approved, File("../ban-giao/huong-dan/$approved").readText(), File("src/main/assets/$inApp").readText())
    }

    /** Cùng số mục với bản tiếng Việt, để link "Xem hướng dẫn đầy đủ" trong hộp ? mở đúng mục ở cả hai thứ tiếng. */
    @Test fun sameSectionsAsVietnamese() {
        for (file in listOf(Guide.USER, Guide.ADMIN))
            assertEquals(Guide.load(ctx, file, en = false).map { it.num }, Guide.load(ctx, file, en = true).map { it.num })
        assertEquals("Quick start", Guide.load(ctx, Guide.USER, en = true)[0].title)
        assertEquals("Home screen", Guide.load(ctx, Guide.ADMIN, en = true)[0].title)
    }

    /** Bản 1.4: mục 6 Điều khiển từ xa có ở cả hai thứ tiếng (Bell Remote mở thẳng mục này). */
    @Test fun remoteControlSection() {
        assertEquals("Điều khiển từ xa", Guide.load(ctx, Guide.ADMIN, en = false).single { it.num == 6 }.title)
        assertEquals("Remote control", Guide.load(ctx, Guide.ADMIN, en = true).single { it.num == 6 }.title)
    }

    /** Thẻ hãng máy giữ nguyên như bản tiếng Việt: cùng hãng, máy lạ mở thẻ Other brands. */
    @Test fun brandCardsKeptInEnglish() {
        fun cards(en: Boolean) = Guide.blocks(Guide.load(ctx, Guide.ADMIN, en)[0].lines)
            .filterIsInstance<Guide.Block.Cards>().single().cards
        assertEquals(cards(false).map { it.brands }, cards(true).map { it.brands })
        assertEquals("Other brands", Guide.pick(cards(true), listOf("robolectric")).first!!.name)
        assertEquals("Xiaomi, Redmi, Poco", Guide.pick(cards(true), listOf("xiaomi")).first!!.name)
    }

    /** Mỗi dòng "Image: ..." của trang sử dụng có ảnh tiếng Anh trong bảng, cùng tên file với ảnh tiếng Việt. */
    @Test fun everyEnglishImageLineHasAShot() {
        val lines = File("src/main/assets/huong-dan-su-dung-en.md").readLines().filter { it.startsWith("Image: ") }
        assertEquals(lines.toSet(), Guide.IMAGES_EN.keys)
        assertEquals(Guide.IMAGES.values.map { it.substringAfterLast('/') }, Guide.IMAGES_EN.values.map { it.substringAfterLast('/') })
        assertTrue(Guide.IMAGES_EN.values.all { it.startsWith("guide/en/") })
    }

    /** Đổi ngôn ngữ app thì trang hướng dẫn đang mở đổi theo. */
    @Test fun pageFollowsAppLanguage() {
        Lang.set(ctx, Lang.EN)
        rule.setContent { ChuongTheme(1) { GuideScreen(Guide.USER, tr("Hướng dẫn sử dụng", "User guide"), 0, onBack = {}, onOpen = {}) } }
        rule.onNodeWithText("Quick start").assertExists()
        rule.onAllNodesWithText("Bắt đầu nhanh").assertCountEquals(0)
        Lang.set(ctx, Lang.VI)
        rule.waitForIdle()
        rule.onNodeWithText("Bắt đầu nhanh").assertExists()
        rule.onAllNodesWithText("Quick start").assertCountEquals(0)
    }

    /** Hướng dẫn quản trị tiếng Anh: không lộ HTML, không hiện chữ "Image:" (hộp chọn màn hình chính không có ảnh). */
    @Test fun englishAdminPageShowsNoHtmlOrImageText() {
        Lang.set(ctx, Lang.EN)
        rule.setContent { ChuongTheme(1) { GuideScreen(Guide.ADMIN, "Admin guide", 1, {}, {}, brands = listOf("samsung")) } }
        rule.onNodeWithText("Choose default apps", substring = true).assertExists()
        rule.onAllNodesWithText("<", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Image:", substring = true).assertCountEquals(0)
    }
}
