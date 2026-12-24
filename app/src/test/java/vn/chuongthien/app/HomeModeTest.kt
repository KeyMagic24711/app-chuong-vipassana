package vn.chuongthien.app

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.AppRoot
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.DutySettingsScreen
import vn.chuongthien.app.ui.EditBellScreen
import vn.chuongthien.app.ui.EditTarget
import vn.chuongthien.app.ui.Guide
import vn.chuongthien.app.ui.GuideScreen
import vn.chuongthien.app.ui.HomeMode
import vn.chuongthien.app.ui.PinScreen
import java.io.File

/** Bản 1.2, Bước 10: dùng app làm màn hình chính (mockup M1, M11) và trang Hướng dẫn quản trị (M3b, M3c). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HomeModeTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val realCheck = HomeMode.check

    @Before fun vi() { Lang.set(ctx, Lang.VI) }

    @After fun reset() {
        HomeMode.check = realCheck
        HomeMode.setAlias(ctx, false)
        HomeMode.on.value = false
        HomeMode.guard.value = null
    }

    /** Lời trong app là phần trên dấu --- của bản anh đã duyệt, không có phần ghi chú cho AI lập trình. */
    @Test fun adminAssetIsTheApprovedTextAboveTheLine() {
        val approved = File("../ban-giao/huong-dan/huong-dan-quan-tri-v1.4.md").readText()
        val inApp = File("src/main/assets/huong-dan-quan-tri.md").readText()
        assertEquals(approved.split("\n---\n")[0].trimEnd() + "\n", inApp)
        assertFalse(inApp.contains("GHI CHÚ CHO AI"))
    }

    /**
     * F2 (anh duyệt 16/12): Cài, Thôi dùng, Màn hình chính hay Ghim gộp vào mục 1; Vào Quản trị và mật khẩu gộp vào mục 2.
     * Bản 1.4 thêm mục 6 Điều khiển từ xa ở cuối, 5 mục cũ giữ nguyên.
     */
    @Test fun adminGuideHasFiveSectionsHomeFirst() {
        val s = Guide.load(ctx, Guide.ADMIN)
        assertEquals((1..6).toList(), s.map { it.num })
        assertEquals("Điều khiển từ xa", s[5].title)
        assertEquals("Màn hình chính", s[0].title)
        assertTrue(s[0].lines.contains("### Thôi dùng"))
        assertEquals("Vào Quản trị và mật khẩu", s[1].title)
        // Bản 1.3-thu5: bỏ mục Kênh phát và loa Bluetooth (đã ra Cài đặt › Loa và tai nghe).
        assertEquals("Các công tắc ở menu", s[2].title)
        assertEquals("Các bản tự sao lưu", s[3].title)
        assertEquals("Sao lưu trên cloud", s[4].title)
        assertEquals(listOf(1), Guide.search(s, "xiaomi").map { it.first.num })
    }

    /** Ghi chú cho AI lập trình, việc 2: thẻ đúng hãng mở sẵn, không khớp thì thẻ Hãng khác. */
    @Test fun brandCardMatchesThisPhone() {
        val cards = Guide.blocks(Guide.load(ctx, Guide.ADMIN)[0].lines).filterIsInstance<Guide.Block.Cards>()
        assertEquals(1, cards.size)
        val all = cards[0].cards
        assertEquals(8, all.size)
        assertEquals("Xiaomi, Redmi, Poco", Guide.pick(all, listOf("xiaomi", "redmi")).first!!.name)
        assertEquals("Samsung", Guide.pick(all, listOf("samsung")).first!!.name)
        val (mine, others) = Guide.pick(all, listOf("robolectric"))
        assertEquals("Hãng khác", mine!!.name)
        assertEquals(7, others.size)
    }

    @Test fun brandCardsShowWithoutHtmlAndOthersAreFolded() {
        rule.setContent { ChuongTheme(1) { GuideScreen(Guide.ADMIN, "Hướng dẫn quản trị", 1, {}, {}, brands = listOf("samsung")) } }
        rule.onNodeWithText("Ứng dụng màn hình chờ", substring = true).performScrollTo().assertExists()
        rule.onAllNodesWithText("<", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Cài đặt khác", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Xem hãng khác").performScrollTo().performClick()
        rule.onNodeWithText("Xiaomi, Redmi, Poco").performScrollTo().performClick()
        rule.onNodeWithText("Cài đặt khác", substring = true).performScrollTo().assertExists()
    }

    /** Hướng dẫn quản trị chỉ mở từ Quản trị: ô Hướng dẫn quản trị và link trong hộp ?. */
    @Test fun adminOpensAdminGuide() {
        var opened = -1
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}, onGuide = { opened = it }) } }
        rule.onNodeWithText("Hướng dẫn quản trị").performScrollTo().performClick()
        assertEquals(0, opened)
        // Nút ? của khối Sao lưu mở mục 5 của Hướng dẫn quản trị.
        rule.onNodeWithText("Sao lưu cloud").performScrollTo().performClick()
        rule.onAllNodesWithContentDescription("Giải thích")[0].performScrollTo().performClick()
        rule.onNodeWithText("Xem hướng dẫn đầy đủ ›").performClick()
        assertEquals(5, opened)
    }

    @Test fun stopUsingTurnsHomeModeOff() {
        HomeMode.check = { HomeMode.aliasOn(it) }
        HomeMode.setAlias(ctx, true)
        HomeMode.refresh(ctx)
        // Bản 1.6: khối Màn hình chính chuyển từ Quản trị sang Cài đặt › Màn trực.
        rule.setContent { ChuongTheme(1) { DutySettingsScreen({}, {}) } }
        rule.onNodeWithText("Đang dùng · nút Home mở màn hình \"Hôm nay\"").performScrollTo().assertExists()
        rule.onNodeWithText("Đang dùng làm màn hình chính nên Ghim màn hình tắt.").assertExists()
        rule.onNodeWithText("Thôi dùng").performScrollTo().performClick()
        rule.runOnIdle { assertFalse(HomeMode.aliasOn(ctx)); assertFalse(HomeMode.on.value) }
        rule.onNodeWithText("Chưa dùng").assertExists()
        rule.onAllNodesWithText("Thôi dùng").assertCountEquals(0)
    }

    @Test fun chooseTurnsAliasOn() {
        assertFalse(HomeMode.aliasOn(ctx))
        HomeMode.requestIntent(ctx)
        assertTrue(HomeMode.aliasOn(ctx))
    }

    @Test fun pinScreenSaysPinningIsOffInHomeMode() {
        HomeMode.check = { true }
        rule.setContent { ChuongTheme(1) { PinScreen(onBack = {}) } }
        rule.onNodeWithText("Đang dùng làm màn hình chính nên Ghim màn hình tắt.").assertExists()
    }

    /** Bấm Home (app là màn hình chính) thì về Hôm nay từ bất cứ màn nào. */
    @Test fun homePressGoesBackToToday() {
        val press = mutableIntStateOf(0)
        // Mở màn Lịch khóa thiền như khi bấm thông báo (không qua menu để test không phụ thuộc hiệu ứng mở menu).
        rule.setContent { ChuongTheme(1) { AppRoot(false, 1, {}, openRequest = "SCHEDULE", homePress = press.intValue) } }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Mẫu khóa").fetchSemanticsNodes().isNotEmpty() }
        rule.runOnIdle { press.intValue = 1 }
        rule.waitForIdle()
        rule.onAllNodesWithText("Mẫu khóa").assertCountEquals(0)
    }

    /** Mockup M11: đang sửa chuông dở mà bấm Home thì hỏi Ở lại / Bỏ / Lưu; Bỏ thì về Hôm nay. */
    @Test fun unsavedEditAsksBeforeGoingHome() {
        var wentHome = false
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(programId = 1), {}, {}) } }
        // Màn sửa chuông hiện ô nhập sau khi đọc xong dữ liệu (luồng phụ rồi về luồng chính): chờ có ô rồi mới gõ.
        rule.waitMain { rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasSetTextAction()).onLast().performTextInput("Thử")
        rule.waitMain { HomeMode.guard.value != null }
        rule.runOnIdle { HomeMode.guard.value!!.invoke { wentHome = true } }
        rule.onNodeWithText("trước khi về màn hình \"Hôm nay\"?", substring = true).assertExists()
        rule.onNodeWithText("Ở lại").performClick()
        rule.onAllNodesWithText("trước khi về màn hình \"Hôm nay\"?", substring = true).assertCountEquals(0)
        assertFalse(wentHome)
        rule.runOnIdle { HomeMode.guard.value!!.invoke { wentHome = true } }
        rule.onNodeWithText("Không lưu").performClick()
        rule.runOnIdle { assertTrue(wentHome) }
    }
}
