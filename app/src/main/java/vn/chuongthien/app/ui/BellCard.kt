package vn.chuongthien.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.data.Bell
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
    else -> "Chủ nhật"
}

/** Một dòng chuông: chạm để sửa, giữ lâu để Sửa / Nhân bản / Xóa, công tắc để bật tắt. */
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
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Card(
            modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onEdit, onLongClick = { menu = true }),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            b.hhmm(), fontSize = 24.sp, fontWeight = FontWeight.Medium,
                            color = if (!b.enabled || past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(b.name, fontSize = 18.sp, color = if (b.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "♪ " + ringtoneName + if (!b.enabled) " · Đang tắt" else if (past) " · Đã qua giờ hôm nay" else "",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    )
                }
                Switch(checked = b.enabled, onCheckedChange = onToggle)
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Sửa") }, onClick = { menu = false; onEdit() })
            DropdownMenuItem(text = { Text("Nhân bản") }, onClick = { menu = false; onDuplicate() })
            DropdownMenuItem(text = { Text("Xóa") }, onClick = { menu = false; onDelete() })
        }
    }
}

@Composable
fun DeleteBellDialog(b: Bell, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Xóa chuông ${b.hhmm()} ${b.name}?") },
        text = { Text("Xóa chuông ${b.hhmm()} ${b.name} khỏi danh sách này. Chương trình gốc không đổi nếu đây là chuông riêng của một ngày.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Xóa", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Không xóa") } },
    )
}
