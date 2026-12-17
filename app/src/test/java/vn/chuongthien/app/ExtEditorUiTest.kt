package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.ExtEditor

/** Cài đặt mở rộng: câu chữ đúng như mẫu anh Việt duyệt ngày 14/12/2026. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExtEditorUiTest {
    @get:Rule val rule = createComposeRule()

    @Test fun comboLooksLikeTheApprovedMockup() {
        Lang.set(ApplicationProvider.getApplicationContext(), Lang.VI)
        val chant = Ringtone(id = 1, name = "Bài tụng mở đầu", uri = "raw:a", durationMs = 750_000)
        val talks = (1..22).map { Ringtone(id = 1L + it, name = "Bài thiền $it", uri = "raw:t$it", durationMs = 1_800_000) }
        val ext = Ext(Ext.COMBO, listOf(
            Part(listOf(listOf(1L))),
            Part(talks.map { listOf(it.id) }, rotate = true, timing = Part.END, sec = 19 * 3600),
        ))
        val h18 = 18 * 3600_000L
        val tl = Timeline.Result(listOf(
            Timeline.Seg(h18, 1, 750_000, 0, 0),
            Timeline.Seg(h18 + 1_800_000, 2, 1_800_000, 1, 1_050_000),
        ), null)
        rule.setContent {
            ChuongTheme(1) {
                ExtEditor(open = true, onToggleOpen = {}, ext = ext, ringtoneId = 1, ringtones = listOf(chant) + talks,
                    today = 0, timeline = tl, overlapPart = null, onChange = {})
            }
        }
        listOf(
            "Cài đặt mở rộng", "Thu gọn ▴", "Kiểu nhạc chuông", "Một bài", "Kết hợp nhiều phần", "Đổi theo ngày",
            "Các phần, phát theo thứ tự", "Phần 1", "Phần 2", "Bài tụng mở đầu · 12:30", "Đổi theo ngày: Bài thiền 1–22",
            "Phát lúc", "Kết thúc lúc", "18:00", "19:00", "+ Thêm phần",
        ).forEach { rule.onAllNodesWithText(it)[0].assertExists() }
        // Bản 1.3-thu5: kiểu nhạc "1 bài" đổi tên thành "Một bài" nên có 3 chỗ (ô chọn kiểu và nhãn của 2 phần).
        rule.onAllNodesWithText("Một bài").assertCountEquals(3)
        // Nhãn thứ hai của mỗi phần là số bài mỗi lần phát (như mẫu: cả hai phần đều "Một bài"); đổi theo ngày ghi ở dòng bài.
        rule.onNode(hasText("Kết hợp nhiều phần") and isSelectable()).assertIsSelected()
        rule.onAllNodesWithContentDescription("Xóa phần", substring = true).assertCountEquals(2)
    }
}
