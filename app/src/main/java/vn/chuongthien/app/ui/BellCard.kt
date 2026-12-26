package vn.chuongthien.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.tr

fun Bell.hhmm() = vn.chuongthien.app.Hours.hm(hour, minute)

/** Kết quả của một chuông đã qua: đã kêu (hay đã tắt từ trước), hoặc không kêu (viền đỏ). */
data class BellResult(val text: String, val bad: Boolean = false, /** Đã kêu: chỉ ghi ✓ và tên nhạc. */ val rang: Boolean = false)

/**
 * Một hàng chuông gọn (Mẫu 12.3): giờ, tên, nhạc, công tắc; nhìn được khoảng 10 chuông một lúc. Chạm để sửa, giữ lâu để
 * Sửa / Tạo bản sao / Xóa. Chuông kế tiếp [next] chỉ tô màu cả hàng. [locked]: đang khóa sửa, không có công tắc.
 * [result]: chuông đã qua, thay công tắc bằng dấu đã kêu hay không kêu. Tên dài thì xuống dòng, không cắt chữ.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    /** Chuông này trùng giờ phát với chuông khác (mục 7 bổ sung, mockup M6): mỗi chuông kia một dòng; null hay rỗng là không trùng. */
    warn: List<String>? = null,
    locked: Boolean = false,
    result: BellResult? = null,
    /** Chỉ xem (chuông ngày mai, ngày đã qua): không sửa, không công tắc. */
    readOnly: Boolean = false,
    /** Viền vàng: chuông vừa đổi theo lựa chọn của khóa (mục E). */
    mark: Boolean = false,
    /** Chuông đã kêu mà vừa đổi cho các ngày sau: "Từ mai: 04:25" (mục AM). */
    later: String? = null,
    /** Bản 1.6b: ghi đè tên/dòng phụ khi hiện chuông có giờ khác nhau giữa các ngày trong cùng nhóm. */
    titleOverride: String? = null,
    subOverride: String? = null,
) {
    var menu by remember { mutableStateOf(false) }
    var why by remember { mutableStateOf(false) }
    val dim = past || !b.enabled
    val shape = RoundedCornerShape(16.dp)
    val fg = if (next) pal.onNext else pal.ink
    Box {
        Row(
            Modifier.fillMaxWidth().clip(shape)
                .then(if (next) (if (pal.soft) Modifier.background(softRow(pal)) else if (pal.sky) Modifier.background(Sky.at(b.hour * 60 + b.minute).row()) else Modifier.background(pal.next)) else Modifier.background(pal.surface))
                .then(if (next) Modifier else Modifier.border(if (mark) 1.5.dp else 1.dp, if (result?.bad == true) pal.danger else if (mark) pal.gold else pal.edge, shape))
                .then(if (readOnly) Modifier else Modifier.combinedClickable(onClick = onEdit, onLongClick = { menu = true }))
                .heightIn(min = 58.dp).padding(start = 14.dp, end = 10.dp, top = 5.dp, bottom = 5.dp)
                .alpha(if (dim && result?.bad != true) 0.72f else 1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                b.hhmm(), Modifier.widthIn(min = 56.dp),
                style = TextStyle(fontSize = 18.5.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                color = if (next) pal.onNext else if (dim) pal.ink2 else pal.title, maxLines = 1,
            )
            Column(Modifier.weight(1f).padding(start = 8.dp, end = 6.dp)) {
                Text(titleOverride ?: b.shownName, color = fg, fontSize = 14.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                Muted(
                    result?.takeIf { !it.rang }?.text ?: subOverride ?: ((if (result?.rang == true) "✓ " else "♪ ") + ringtoneName + if (!b.enabled) tr(" · đang tắt", " · off") else ""),
                    size = 12, color = if (result?.bad == true) pal.danger else if (next) pal.onNext.copy(alpha = 0.92f) else pal.ink2,
                )
                if (later != null) Text(later, color = pal.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            // Nhãn test đặt trên chính nút (nút là một khối riêng), không bị gộp vào thẻ chuông bấm được.
            if (!warn.isNullOrEmpty()) IconButton(onClick = { why = true }, modifier = Modifier.testTag("overlap-warn").size(40.dp)) {
                Icon(Ico.Warn, tr("Chuông trùng giờ", "Overlapping bell"), tint = if (next) pal.onNext else pal.danger, modifier = Modifier.size(20.dp))
            }
            when {
                result?.bad == true -> Icon(Ico.X, null, tint = pal.danger, modifier = Modifier.padding(end = 6.dp).size(20.dp))
                locked || readOnly || past -> {}
                else -> CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 40.dp) { AppSwitch(b.enabled, onToggle, onNext = next) }
            }
        }
        if (why && !warn.isNullOrEmpty()) OverlapDialog(warn, onDismiss = { why = false })
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = pal.surface) {
            DropdownMenuItem(text = { Text(tr("Sửa", "Edit")) }, onClick = { menu = false; onEdit() })
            DropdownMenuItem(text = { Text(tr("Tạo bản sao", "Copy")) }, onClick = { menu = false; onDuplicate() })
            DropdownMenuItem(text = { Text(tr("Xóa", "Delete"), color = pal.danger) }, onClick = { menu = false; onDelete() })
        }
    }
}

/** Hỏi lại trước khi xóa chuông; [where] nói rõ xóa ở đâu, chương trình gốc có đổi hay không. */
@Composable
fun DeleteBellDialog(b: Bell, onDismiss: () -> Unit, where: String? = null, second: Boolean = false, onConfirm: () -> Unit) {
    AppDialog(
        title = tr("Xóa chuông ${b.hhmm()} ${b.shownName}?", "Delete bell ${b.hhmm()} ${b.shownName}?"),
        kicker = if (second) tr("Xác nhận lần 2", "Confirm again") else null,
        onDismiss = onDismiss, dismiss = tr("Quay lại", "Back"),
        confirm = tr("Xóa chuông", "Delete bell"), danger = true, onConfirm = onConfirm,
    ) { Muted(where ?: tr("Chuông này sẽ không kêu nữa.", "This bell will no longer ring.")) }
}

/**
 * Hộp giải thích chuông đè giờ (mockup M6b, M6c). Không có [onSave]: chỉ nút Đã hiểu. Có [onSave] (bấm Lưu ở màn sửa chuông):
 * hai nút "Sửa giờ" (ở lại màn sửa) và "Vẫn lưu" (không cấm lưu).
 */
@Composable
fun OverlapDialog(lines: List<String>, onDismiss: () -> Unit, onSave: (() -> Unit)? = null) {
    AppDialog(
        title = tr("Chuông trùng giờ", "Overlapping bell"), onDismiss = onDismiss,
        confirm = if (onSave == null) tr("Đã hiểu", "OK") else tr("Vẫn lưu", "Save anyway"),
        onConfirm = onSave ?: onDismiss,
        dismiss = if (onSave == null) null else tr("Sửa giờ", "Change time"),
    ) {
        lines.forEach { Text(it, color = pal.ink, fontSize = 14.5.sp) }
    }
}
