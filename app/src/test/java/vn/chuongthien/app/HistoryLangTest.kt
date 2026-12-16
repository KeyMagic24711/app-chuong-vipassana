package vn.chuongthien.app

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.HistoryScreen

/**
 * Lỗi anh báo 16/12: Lịch sử chuông giữ ngôn ngữ lúc chuông kêu. Giờ mỗi dòng lưu cả hai thứ tiếng
 * và hiện theo ngôn ngữ app đang dùng: đổi ngôn ngữ thì cả dòng cũ cũng đổi theo.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HistoryLangTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun backToVietnamese() {
        Lang.set(ctx, Lang.VI)
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    @Test fun bothKeepsTwoLanguagesAndShownPicksOne() {
        Lang.set(ctx, Lang.VI)
        val s = both { tr("Dừng sau 0:40", "Stopped after 0:40") }
        assertEquals("Dừng sau 0:40", shown(s, en = false))
        assertEquals("Stopped after 0:40", shown(s, en = true))
        // Lồng nhau (vd "Mất kết nối <loa>, rồi loa điện thoại") và ghép bằng ". " vẫn tách đúng.
        val lost = both { tr("Loa điện thoại", "Phone speaker") }
        val joined = listOf(both { tr("$lost, rồi loa điện thoại", "$lost, then phone speaker") }, s).joinToString(". ")
        assertEquals("Phone speaker, then phone speaker. Stopped after 0:40", shown(joined, en = true))
        assertEquals("Loa điện thoại, rồi loa điện thoại. Dừng sau 0:40", shown(joined, en = false))
        // Chữ không đổi theo tiếng (tên chuông, dòng cũ) giữ nguyên, không thêm mã.
        assertEquals("Bluetooth: UGREEN", both { "Bluetooth: UGREEN" })
        assertEquals("Thiền sáng", shown("Thiền sáng", en = true))
        // Ngôn ngữ app không bị đổi sau khi gọi both.
        assertEquals("Dừng", tr("Dừng", "Stop"))
    }

    /** Dòng ghi khi app đang tiếng Việt, đổi sang tiếng Anh thì hiện tiếng Anh, đổi lại thì về tiếng Việt. */
    @Test fun oldRowsFollowTheAppLanguage() {
        Lang.set(ctx, Lang.VI)
        runBlocking {
            AppDb.get(ctx).history().insert(HistoryEntry(
                bellName = both { tr("Thử chuông sau 2 phút", "Test a bell in 2 minutes") },
                scheduledAt = System.currentTimeMillis(), status = "stopped",
                output = both { tr("Loa điện thoại", "Phone speaker") },
                detail = both { tr("Dừng sau 0:40", "Stopped after 0:40") },
            ))
        }
        Lang.set(ctx, Lang.EN)
        rule.setContent { ChuongTheme(1) { HistoryScreen(onBack = {}) } }
        // Máy CI bận: lần vẽ màn đầu tiên của lớp test có lúc quá 5 giây (gặp 2 lần ngày 16/12), chờ như các test khác.
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Test a bell in 2 minutes").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Phone speaker · Stopped after 0:40").assertExists()
        rule.onAllNodesWithText("Dừng sau", substring = true).assertCountEquals(0)
        Lang.set(ctx, Lang.VI)
        rule.waitForIdle()
        rule.onNodeWithText("Thử chuông sau 2 phút").assertExists()
        rule.onNodeWithText("Loa điện thoại · Dừng sau 0:40").assertExists()
    }
}
