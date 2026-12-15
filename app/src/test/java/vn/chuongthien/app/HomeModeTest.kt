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
        val approved = File("../ban-giao/huong-dan/huong-dan-quan-tri-v1.2.md").readText()
        val inApp = File("src/main/assets/huong-dan-quan-tri.md").readText()
        assertEquals(approved.split("\n---\n")[0].trimEnd() + "\n", inApp)
        assertFalse(inApp.contains("GHI CHÚ CHO AI"))
    }

    @Test fun adminGuideHasNineSectionsHomeFirst() {
        val s = Guide.load(ctx, Guide.ADMIN)
        assertEquals((1..9).toList(), s.map { it.num })
        assertEquals("Cài app làm màn hình chính", s[0].title)
        assertEquals("Thôi dùng app làm màn hình chính", s[1].title)
        assertEquals("Các bản tự sao lưu", s[8].title)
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

    /** Hướng dẫn quản trị chỉ mở từ Quản trị: nút ở đầu màn và link trong hộp ?. */
    @Test fun adminOpensAdminGuide() {
        var opened = -1
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}, onGuide = { opened = it }) } }
        rule.onNodeWithText("Hướng dẫn quản trị").performClick()
        assertEquals(0, opened)
        // Nút ? thứ 5 là của khối Màn hình chính và Ghim
        rule.onAllNodesWithContentDescription("Giải thích")[4].performScrollTo().performClick()
        rule.onNodeWithText("Xem hướng dẫn đầy đủ ›").performClick()
        assertEquals(1, opened)
    }

    @Test fun stopUsingTurnsHomeModeOff() {
        HomeMode.check = { HomeMode.aliasOn(it) }
        HomeMode.setAlias(ctx, true)
        HomeMode.refresh(ctx)
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Đang dùng · bấm nút Home là về Hôm nay").performScrollTo().assertExists()
        rule.onNodeWithText("Đang dùng làm màn hình chính nên Ghim màn hình tắt.").assertExists()
        rule.onNodeWithText("Thôi dùng").performClick()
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
        rule.setContent { ChuongTheme(1) { AppRoot(false, 1, {}, homePress = press.intValue) } }
        rule.onNodeWithContentDescription("Mở menu").performClick()
        rule.onNodeWithText("Cài đặt").performClick()
        // Màn Cài đặt (mở từ menu) không có nút Về Hôm nay, nên nhận ra bằng dòng Âm lượng chuông.
        rule.onNodeWithText("Âm lượng chuông").assertExists()
        rule.runOnIdle { press.intValue = 1 }
        rule.waitForIdle()
        rule.onAllNodesWithText("Âm lượng chuông").assertCountEquals(0)
    }

    /** Mockup M11: đang sửa chuông dở mà bấm Home thì hỏi Ở lại / Bỏ / Lưu; Bỏ thì về Hôm nay. */
    @Test fun unsavedEditAsksBeforeGoingHome() {
        var wentHome = false
        rule.setContent { ChuongTheme(1) { EditBellScreen(EditTarget(programId = 1), {}, {}) } }
        rule.waitForIdle()
        rule.onAllNodes(hasSetTextAction()).onLast().performTextInput("Thử")
        rule.waitUntil(5_000) { HomeMode.guard.value != null }
        rule.runOnIdle { HomeMode.guard.value!!.invoke { wentHome = true } }
        rule.onNodeWithText("Bạn vừa bấm nút Home", substring = true).assertExists()
        rule.onNodeWithText("Ở lại").performClick()
        rule.onAllNodesWithText("Bạn vừa bấm nút Home", substring = true).assertCountEquals(0)
        assertFalse(wentHome)
        rule.runOnIdle { HomeMode.guard.value!!.invoke { wentHome = true } }
        rule.onNodeWithText("Bỏ").performClick()
        rule.runOnIdle { assertTrue(wentHome) }
    }
}
