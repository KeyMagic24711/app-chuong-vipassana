package vn.chuongthien.app.ui

import vn.chuongthien.app.data.Undo
import vn.chuongthien.app.data.Bell
import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.tr

/**
 * Thanh "Đã xóa … · Hoàn tác" sau khi xóa chuông, chương trình, lịch khóa hay nhạc chuông.
 * Hiện khoảng 5 giây; bấm Hoàn tác thì [Item.undo] chèn lại đúng như cũ rồi hẹn lại chuông.
 * Hết giờ, xóa thêm việc khác, hoặc rời màn thì việc trước được chốt ([Item.commit]).
 */
class UndoState(private val ctx: Context, private val scope: CoroutineScope) {
    class Item(val message: String, val undo: suspend () -> Unit, val commit: suspend () -> Unit = {})

    val host = SnackbarHostState()
    private var current: Item? = null
    private var offeredAt = 0L

    fun offer(item: Item) {
        commitNow()
        current = item
        offeredAt = SystemClock.uptimeMillis()
        scope.launch {
            val timer = launch { delay(SHOW_MS); host.currentSnackbarData?.dismiss() }
            val res = host.showSnackbar(item.message, actionLabel = tr("Hoàn tác", "Undo"), duration = SnackbarDuration.Indefinite)
            timer.cancel()
            if (current !== item) return@launch
            current = null
            // Khối này giữ đồng hồ giả của test cho delay ở trên; phần đọc ghi Room thì chạy tiếp ở luồng chính (xem MainEffect).
            withContext(NonCancellable + UiMain) {
                if (res == SnackbarResult.ActionPerformed) {
                    item.undo()
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                } else item.commit()
            }
        }
    }

    /** Chốt việc đang chờ (nếu có) và ẩn thanh. */
    fun commitNow() {
        val c = current ?: return
        current = null
        host.currentSnackbarData?.dismiss()
        scope.launch(UiMain) { withContext(NonCancellable) { c.commit() } }
    }

    /**
     * Gọi mỗi khi đổi màn. Việc xóa hay tự đóng màn (xóa chương trình, xóa lịch, xóa chuông ở màn sửa chuông),
     * nên lần đổi màn ngay sau khi xóa không tính là rời màn.
     */
    fun navigated() {
        if (current != null && SystemClock.uptimeMillis() - offeredAt > SETTLE_MS) commitNow()
    }

    companion object {
        const val SHOW_MS = 5_000L
        private const val SETTLE_MS = 1_000L
    }
}

val LocalUndo = staticCompositionLocalOf<UndoState?> { null }

/** Hoàn tác xóa một chuông: chèn lại đúng dòng cũ. */
fun UndoState?.bellDeleted(ctx: Context, b: Bell) {
    this?.offer(UndoState.Item(tr("Đã xóa chuông %s", "Bell %s deleted").format(b.hhmm()), undo = { Undo.restoreBell(ctx, b) }))
}

@Composable
fun rememberUndoState(): UndoState {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember { UndoState(ctx.applicationContext, scope) }
}

/** Thanh hoàn tác nền sáng (be nhạt, viền mảnh), chữ đậm màu chính; giao diện tối dùng bảng màu tối tương ứng. */
@Composable
fun UndoHost(state: UndoState, modifier: Modifier = Modifier) {
    SnackbarHost(state.host, modifier) { data ->
        val shape = RoundedCornerShape(12.dp)
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth().heightIn(min = 52.dp)
                .clip(shape).background(pal.surface2).border(1.dp, pal.line2, shape).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(data.visuals.message, Modifier.weight(1f).padding(vertical = 8.dp), color = pal.ink, fontSize = 14.sp)
            data.visuals.actionLabel?.let { label ->
                TextButton(onClick = { data.performAction() }) { Text(label, color = pal.primary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp) }
            }
        }
    }
}
