package vn.chuongthien.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.Guide
import vn.chuongthien.app.ui.GuideScreen
import vn.chuongthien.app.ui.HelpButton
import vn.chuongthien.app.ui.LocalOpenGuide
import vn.chuongthien.app.ui.PinScreen
import vn.chuongthien.app.ui.SettingsScreen
import vn.chuongthien.app.ui.Sub
import java.io.File

/** Bản 1.2, Bước 9: trang Hướng dẫn sử dụng (mockup M3, M3a, M10), link từ hộp ?, công tắc ở Quản trị. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class GuideTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val unpin = "Bỏ ghim: giữ nút Quay lại (máy có 3 nút thì giữ cùng lúc Quay lại và Gần đây), rồi nhập mã mở máy. Khi ghim, máy cũng hướng dẫn cách bỏ ghim."

    /** Lời trong app phải đúng nguyên văn bản ở ban-giao/huong-dan (bản 1.3: AI soạn thêm theo ủy quyền 17/12, anh soát trên bản thử). */
    @Test fun assetIsTheApprovedTextVerbatim() {
        val approved = File("../ban-giao/huong-dan/huong-dan-su-dung-v1.6b.md")
        val inApp = File("src/main/assets/huong-dan-su-dung.md")
        assertTrue(approved.absolutePath, approved.exists())
        assertEquals(approved.readText(), inApp.readText())
    }

    /** F2 (anh duyệt 16/12): "Chương trình nhiều ngày" gộp vào mục 3. Bản 1.3: thêm mục 10 Cập nhật ứng dụng, Kho âm thanh trong mục 5. */
    @Test fun tenSectionsInOrderWithoutAdminSections() {
        val s = Guide.load(ctx, Guide.USER)
        assertEquals((1..10).toList(), s.map { it.num })
        assertEquals("Cập nhật ứng dụng", s[9].title)
        assertTrue(s[4].lines.contains("### Kho âm thanh trên mạng"))
        assertEquals("Bắt đầu nhanh", s[0].title)
        assertEquals("Chương trình chuông", s[2].title)
        assertTrue(s[2].lines.contains("### Chương trình nhiều ngày"))
        assertEquals("Lịch khóa thiền", s[3].title)
        assertEquals("Máy đặt cố định và chống bấm nhầm", s[7].title)
        assertTrue(s[7].lines.contains("### Ghim màn hình"))
        assertEquals("Khi chuông không kêu", s[8].title)
        // Các mục của Hướng dẫn quản trị không có ở đây (anh chốt 15/12)
        // Bản 1.3-thu5: Kênh phát qua tai nghe đã ra Cài đặt nên có ở mục 6; trang này không bao giờ nhắc Quản trị (anh chốt 17/12).
        for (admin in listOf("Vào Quản trị", "màn hình chính", "Việc cần mật khẩu", "Quản trị", "mật khẩu quản trị"))
            assertTrue(admin, s.none { Guide.fold(admin) in it.plain })
    }

    /**
     * F2: sau khi gộp mục, số mục của mọi nút ? (`guide = N` trong mã) trỏ đúng tên mục.
     * Màn Quản trị dùng Hướng dẫn quản trị, các màn khác dùng Hướng dẫn sử dụng.
     */
    @Test fun everyHelpLinkPointsToTheRightSection() {
        val user = Guide.load(ctx, Guide.USER, en = false).associate { it.num to it.title }
        val admin = Guide.load(ctx, Guide.ADMIN, en = false).associate { it.num to it.title }
        val expected = mapOf(
            "AdminScreen.kt" to (admin to setOf("Vào Quản trị và mã PIN", "Sao lưu trên cloud")),
            "UpdateScreen.kt" to (user to setOf("Cập nhật ứng dụng")),
            "ProgramScreens.kt" to (user to setOf("Chương trình chuông")),
            "ScheduleScreens.kt" to (user to setOf("Lịch khóa thiền")),
            "SettingsScreens.kt" to (user to setOf("Sao lưu và đổi máy", "Chuông kêu ở đâu")),
            "SetupScreens.kt" to (user to setOf("Máy đặt cố định và chống bấm nhầm")),
        )
        for ((file, pair) in expected) {
            val (titles, want) = pair
            val nums = Regex("""guide = (\d+)""").findAll(File("src/main/java/vn/chuongthien/app/ui/$file").readText())
                .map { it.groupValues[1].toInt() }.toSet()
            assertTrue(file, nums.isNotEmpty())
            assertEquals(file, want, nums.map { titles[it] ?: "không có mục $it" }.toSet())
        }
    }

    @Test fun searchIgnoresAccents() {
        val s = Guide.load(ctx, Guide.USER)
        val hit = Guide.search(s, "bo ghim")
        assertEquals(listOf(8), hit.map { it.first.num })
        assertTrue(hit[0].second!!.startsWith("Bỏ ghim:"))
        assertEquals(10, Guide.search(s, "  ").size)
        assertTrue(Guide.search(s, "quản trị viên xyz").isEmpty())
    }

    @Test fun tocOpensSectionAndSearchFilters() {
        Lang.set(ctx, Lang.VI)
        val section = androidx.compose.runtime.mutableIntStateOf(0)
        rule.setContent { ChuongTheme(1) { GuideScreen(Guide.USER, "Hướng dẫn sử dụng", section.intValue, onBack = {}, onOpen = { section.intValue = it }) } }
        rule.onNodeWithText("Bắt đầu nhanh").assertExists()
        // Hướng dẫn là một danh sách cuộn (F1): chủ đề ở xa chưa được vẽ, phải cuộn tới rồi mới bấm.
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Máy đặt cố định và chống bấm nhầm"))
        rule.onNodeWithText("Máy đặt cố định và chống bấm nhầm").performClick()
        rule.waitForIdle()
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Giữ biểu tượng Vipassana Bell, chọn Ghim."))
        rule.onNodeWithText("Giữ biểu tượng Vipassana Bell, chọn Ghim.").assertExists()
        rule.runOnIdle { section.intValue = 0 }
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        rule.onNode(hasSetTextAction()).performTextInput("sao luu")
        rule.waitForIdle()
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Sao lưu và đổi máy"))
        rule.onNodeWithText("Sao lưu và đổi máy").assertExists()
        rule.onAllNodesWithText("Bắt đầu nhanh").assertCountEquals(0)
    }

    /** Mục có hộp lưu ý, ví dụ in nghiêng, bước đánh số, chữ đậm: không còn ký hiệu Markdown trên màn. */
    @Test fun sectionShowsNoMarkdownSymbols() {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { GuideScreen(Guide.USER, "Hướng dẫn sử dụng", 2, onBack = {}, onOpen = {}) } }
        rule.onNodeWithText("Thay đổi trên màn hình \"Hôm nay\" chỉ áp dụng trong ngày. Từ ngày mai, chuông chạy lại theo lịch gốc.").assertExists()
        rule.onAllNodesWithText("**", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("> ", substring = true).assertCountEquals(0)
        // Dòng "Ảnh: ..." không hiện chữ: có ảnh thì hiện ảnh (Bước 11), không có thì ẩn.
        rule.onAllNodesWithText("Ảnh:", substring = true).assertCountEquals(0)
    }

    /** Hộp ? có link Xem hướng dẫn đầy đủ mở đúng mục; không có nơi mở thì không hiện link. */
    @Test fun helpLinkOpensSection() {
        Lang.set(ctx, Lang.VI)
        var opened = -1
        val withLink = androidx.compose.runtime.mutableStateOf(true)
        rule.setContent {
            ChuongTheme(1) {
                CompositionLocalProvider(LocalOpenGuide provides if (withLink.value) ({ n: Int -> opened = n }) else null) {
                    HelpButton("Ghim màn hình", "Lời giải thích", guide = 8)
                }
            }
        }
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onNodeWithText("Xem hướng dẫn đầy đủ ›").performClick()
        assertEquals(8, opened)
        rule.onAllNodesWithText("Lời giải thích").assertCountEquals(0)
        rule.runOnIdle { withLink.value = false }
        rule.onNodeWithContentDescription("Giải thích").performClick()
        rule.onAllNodesWithText("Xem hướng dẫn đầy đủ ›").assertCountEquals(0)
    }

    /** Cài đặt luôn có Hướng dẫn sử dụng (bản 1.6: nằm trong nhóm Khác). */
    @Test fun settingsHasGuideAndNewUnpinText() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).showGuide = false
        var opened: Sub? = null
        rule.setContent { ChuongTheme(1) { SettingsScreen({}, 0, {}, { opened = it }) } }
        rule.onNodeWithText("Khác").performScrollTo().assertExists()
        rule.onNodeWithText("Hướng dẫn sử dụng").performScrollTo().performClick()
        assertEquals(Sub.Guide(), opened)
    }

    /** Hộp ? của Ghim màn hình (bản 1.6b: ở Cài đặt, nhóm Máy đặt cố định) dùng câu bỏ ghim mới và link mục 8. */
    @Test fun dutyPinHelpUsesNewUnpinText() {
        Lang.set(ctx, Lang.VI)
        var guide = -1
        rule.setContent {
            ChuongTheme(1) {
                CompositionLocalProvider(LocalOpenGuide provides { n: Int -> guide = n }) { androidx.compose.foundation.layout.Column { vn.chuongthien.app.ui.FixedPhoneGroup {} } }
            }
        }
        rule.onAllNodesWithContentDescription("Giải thích")[0].performClick()
        rule.onNodeWithText(unpin).assertExists()
        rule.onNodeWithText("Xem hướng dẫn đầy đủ ›").performClick()
        assertEquals(8, guide)
    }

    @Test fun pinScreenUsesNewUnpinText() {
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { PinScreen(onBack = {}) } }
        rule.onNodeWithText(unpin, substring = true).assertExists()
        rule.onAllNodesWithText("giữ đồng thời", substring = true).assertCountEquals(0)
    }

    /** Cờ showGuide của bản cũ (bản 1.6 không còn công tắc) vẫn đọc, ghi được trong file sao lưu. */
    @Test fun adminSwitchIsSavedAndBackedUp() {
        Lang.set(ctx, Lang.VI)
        val prefs = Prefs(ctx)
        prefs.showGuide = false
        assertFalse(prefs.showGuide)
        prefs.showGuide = true
        assertTrue(Prefs.guideShown.value)
        val m = prefs.exportMap()
        assertEquals(true, m["showGuide"])
        prefs.showGuide = false
        prefs.importMap(m)
        assertTrue(prefs.showGuide)
        prefs.showGuide = false
        assertFalse(Prefs.guideShown.value)
    }
}
