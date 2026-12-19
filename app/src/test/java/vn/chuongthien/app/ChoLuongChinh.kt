package vn.chuongthien.app

import androidx.compose.ui.test.junit4.ComposeTestRule

/**
 * Chờ [cond] đúng, mỗi vòng cho luồng chính chạy (waitForIdle) rồi mới xét.
 *
 * Từ bản 1.3.1 (Lần 1) mọi hiệu ứng và việc bấm nút của màn hình chạy tiếp ở luồng chính sau khi đọc, ghi dữ liệu
 * (`UiMain`, `MainEffect`). Dưới Robolectric luồng chính chỉ chạy khi test cho nó rảnh; `rule.waitUntil` với điều kiện
 * không đọc màn hình (biến, cơ sở dữ liệu) thì không làm việc đó nên chờ mãi (Kiểm thử run 50475349398, `LockUiTest`).
 */
fun ComposeTestRule.waitMain(timeoutMs: Long = 10_000, cond: () -> Boolean) {
    val end = System.currentTimeMillis() + timeoutMs
    while (true) {
        waitForIdle()
        if (cond()) return
        if (System.currentTimeMillis() > end) throw AssertionError("Quá ${timeoutMs / 1000} giây điều kiện vẫn chưa đạt")
        Thread.sleep(20)
    }
}
