package vn.chuongthien.app

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.chuongthien.app.ui.dayRange

/** Cài đặt mở rộng: dòng tóm tắt "Đổi theo ngày: Bài thiền 1–22" đúng như mẫu anh Việt. */
class ExtSummaryTest {
    @Test fun numberedListShowsRange() = assertEquals("Bài thiền 1–22", dayRange("Bài thiền 1", "Bài thiền 22"))
    @Test fun differentNamesShowBoth() = assertEquals("Bài A – Bài B", dayRange("Bài A", "Bài B"))
    @Test fun singleItemShowsItsName() = assertEquals("Bài thiền 1", dayRange("Bài thiền 1", "Bài thiền 1"))
}
