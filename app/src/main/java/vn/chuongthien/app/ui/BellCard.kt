package vn.chuongthien.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.tr

fun Bell.hhmm() = "%02d:%02d".format(hour, minute)

/** Một thẻ chuông: chạm để sửa, giữ lâu để Sửa / Nhân bản / Xóa (menu nhỏ ngay chỗ giữ), công tắc để bật tắt. */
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
) {
    var menu by remember { mutableStateOf(false) }
    var why by remember { mutableStateOf(false) }
    Box {
        SoftCard(highlight = next, onClick = onEdit, onLongClick = { menu = true }) {
            Row(Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val dim = past || !b.enabled
                Text(
                    b.hhmm(), Modifier.widthIn(min = 64.dp), fontSize = 22.sp, fontWeight = FontWeight.Medium,
                    color = if (dim) pal.ink3 else pal.title,
                )
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(
                        b.name, color = if (dim) pal.ink2 else pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Muted(
                        "♪ " + ringtoneName + when {
                            !b.enabled -> tr(" · đang tắt", " · off")
                            past -> tr(" · đã qua giờ", " · passed")
                            else -> ""
                        },
                        size = 12,
                    )
                }
                // Nhãn test đặt trên chính nút (nút là một khối riêng), không bị gộp vào thẻ chuông bấm được.
                if (!warn.isNullOrEmpty()) IconButton(onClick = { why = true }, modifier = Modifier.testTag("overlap-warn")) {
                    Icon(Ico.Warn, tr("Chuông trùng giờ", "Overlapping bell"), tint = pal.danger, modifier = Modifier.size(20.dp))
                }
                AppSwitch(b.enabled, onToggle)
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
        title = tr("Xóa chuông ${b.hhmm()} ${b.name}?", "Delete bell ${b.hhmm()} ${b.name}?"),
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
