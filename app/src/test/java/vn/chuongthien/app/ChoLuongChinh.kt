package vn.chuongthien.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performSemanticsAction

/** Bấm bằng thao tác ngữ nghĩa: bảng kéo lên (bản 1.6) nằm ở cửa sổ riêng, dưới Robolectric chạm theo tọa độ hay trượt. */
fun SemanticsNodeInteraction.tap() = performSemanticsAction(SemanticsActions.OnClick)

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
        if (System.currentTimeMillis() > end) {
            // Ghi luôn chữ đang có trên màn để lần sau biết màn kẹt ở đâu.
            val seen = runCatching { onAllNodes(androidx.compose.ui.test.SemanticsMatcher("có chữ") { androidx.compose.ui.semantics.SemanticsProperties.Text in it.config }).fetchSemanticsNodes().flatMap { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text] }.joinToString(" | ") }.getOrDefault("?")
            throw AssertionError("Quá ${timeoutMs / 1000} giây điều kiện vẫn chưa đạt. Trên màn: $seen")
        }
        Thread.sleep(20)
    }
}

/**
 * Test không có màn hình mà đổi trạng thái Compose (bộ màu, ngôn ngữ, kiểu giờ) thì gọi hàm này lúc dọn dẹp: chạy hết việc của
 * luồng chính, không thì mọi test giao diện chạy sau trong cùng JVM báo "Compose did not get idle".
 */
fun drainCompose() {
    androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
}
