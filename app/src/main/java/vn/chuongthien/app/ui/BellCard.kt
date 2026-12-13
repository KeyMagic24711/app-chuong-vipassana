@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package vn.chuongthien.app.ui

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import java.time.DayOfWeek
import java.time.LocalDate

fun Bell.hhmm() = "%02d:%02d".format(hour, minute)

fun weekday(d: LocalDate): String = when (d.dayOfWeek) {
    DayOfWeek.MONDAY -> "Thứ Hai"
    DayOfWeek.TUESDAY -> "Thứ Ba"
    DayOfWeek.WEDNESDAY -> "Thứ Tư"
    DayOfWeek.THURSDAY -> "Thứ Năm"
    DayOfWeek.FRIDAY -> "Thứ Sáu"
    DayOfWeek.SATURDAY -> "Thứ Bảy"
    else -> "Chủ Nhật"
}

/** Một dòng chuông: chạm để sửa, giữ lâu để Sửa / Nhân bản / Xóa, công tắc để bật tắt. */
@Composable
fun BellCard(
    b: Bell,
    ringtoneName: String,
    past: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit,
    next: Boolean = false,
) = BellRow(
    time = b.hhmm(), name = b.name, sub = ringtoneName, enabled = b.enabled, past = past, next = next,
    onClick = onEdit, onToggle = onToggle,
    menu = listOf("Sửa" to onEdit, "Nhân bản" to onDuplicate, "Xóa" to onDelete),
)

/** Xóa chuông trong một chương trình (mở từ Chương trình chuông). */
@Composable
fun DeleteBellDialog(b: Bell, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    MDialog(
        onDismiss = onDismiss,
        title = "Xóa chuông ${b.hhmm()} ${b.name}?",
        buttons = {
            PBtn("Quay lại", onDismiss, kind = BK.GHOST)
            PBtn("Xóa chuông", onConfirm, kind = BK.DANGER)
        },
    ) { Mut("Chuông này sẽ không kêu nữa.") }
}

/**
 * Xóa chuông từ màn Hôm nay. Ngày của khóa đang chạy: hỏi lại một lần (xác nhận lần 2), nói rõ chỉ xóa ở ngày đó của khóa,
 * chương trình gốc giữ nguyên; bấm Xóa thì xóa luôn (onConfirm(true)). Ngày khác: hỏi như thường rồi để BellSaver hỏi phạm vi.
 */
@Composable
fun DeleteBellDialog(b: Bell, d: Plan.Day, onDismiss: () -> Unit, onConfirm: (direct: Boolean) -> Unit) {
    val ctx = LocalContext.current
    val inRun = d.run != null && d.program.runOf != null
    // Sửa nhanh (Quản trị): không xác nhận lần 2; tắt Hỏi mật khẩu: phải gõ XAC NHAN
    val quick = remember { vn.chuongthien.app.data.Prefs(ctx).quickEdit }
    val typedMode = remember { !vn.chuongthien.app.data.Admin.ask(ctx) }
    val twice = inRun && !quick
    var typed by remember { mutableStateOf("") }
    var orig by remember { mutableStateOf("") }
    LaunchedEffect(d.program.runOf) { d.program.runOf?.let { orig = AppDb.get(ctx).programs().get(it)?.name ?: d.run?.name.orEmpty() } }
    val when_ = "${weekday(d.date)} ${Courses.dm(d.epochDay)}"
    MDialog(
        onDismiss = onDismiss,
        title = "Xóa chuông ${b.hhmm()} ${b.name}?",
        kick = if (twice) "XÁC NHẬN LẦN 2" else null,
        buttons = {
            PBtn("Quay lại", onDismiss, kind = BK.GHOST)
            PBtn(
                "Xóa chuông", { onConfirm(inRun) }, kind = BK.DANGER,
                enabled = !(twice && typedMode) || vn.chuongthien.app.data.Admin.typedOk(typed),
            )
        },
    ) {
        Mut(
            when {
                inRun -> "Chỉ xóa ở Ngày ${d.num} của khóa đang chạy ($when_). Chương trình gốc ${orig.ifEmpty { d.courseName }} giữ nguyên."
                d.isCourse -> "Xóa ở Ngày ${d.num} của ${d.courseName}."
                else -> "Chuông này sẽ không kêu nữa."
            }
        )
        if (twice && typedMode) TypedField(typed, { typed = it }, "xóa")
    }
}
