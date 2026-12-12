package vn.chuongthien.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Prefs
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Tạm tắt chuông: không chuông nào kêu trong lúc tạm tắt, hết giờ thì tự bật lại. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PauseSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = remember { System.currentTimeMillis() }
    val zone = ZoneId.systemDefault()
    val endOfDay = remember { LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() }
    var custom by remember { mutableLongStateOf(0L) }
    var pickTime by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Long?>(null) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { running = Courses.running(ctx) != null }

    data class Opt(val label: String, val until: Long)
    val opts = buildList {
        add(Opt("1 giờ", now + 3600_000L))
        add(Opt("2 giờ", now + 2 * 3600_000L))
        add(Opt("Hết hôm nay", endOfDay))
        if (custom > 0) add(Opt("Đến ${Scheduler.hhmm(custom)}", custom))
    }
    val skipped = remember { mutableStateMapOf<Long, String>() }
    LaunchedEffect(opts.map { it.until }) {
        opts.forEach { o ->
            val list = Scheduler.between(ctx, now, o.until).filter { it.bell != null }
            skipped[o.until] = when {
                list.isEmpty() -> "Không có chuông nào trong lúc này"
                list.size <= 3 -> "Bỏ " + list.joinToString(", ") { "${Scheduler.hhmm(it.at)} ${it.bell!!.name}" }
                else -> "Bỏ ${list.size} chuông, từ ${Scheduler.hhmm(list.first().at)} đến ${Scheduler.hhmm(list.last().at)}"
            }
        }
    }

    fun apply(until: Long) {
        val p = Prefs(ctx)
        p.pauseFrom = System.currentTimeMillis()
        p.pauseUntil = until
        scope.launch {
            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            onDismiss()
        }
    }
    fun choose(until: Long) { if (running) confirm = until else apply(until) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Tạm tắt chuông", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Text("Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì tự bật lại.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            opts.forEach { o ->
                Column(Modifier.fillMaxWidth().clickable { choose(o.until) }.padding(vertical = 10.dp)) {
                    Text(o.label, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    val sub = when (o.label) {
                        "Hết hôm nay" -> "Bật lại lúc 0:00 đêm nay"
                        else -> "Đến ${Scheduler.hhmm(o.until)}"
                    }
                    Text(sub + (skipped[o.until]?.let { " · $it" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
                HorizontalDivider()
            }
            Column(Modifier.fillMaxWidth().clickable { pickTime = true }.padding(vertical = 10.dp)) {
                Text("Chọn giờ…", fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text("Tạm tắt đến giờ tự chọn", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            }
        }
    }

    if (pickTime) {
        val st = rememberTimePickerState(initialHour = (LocalTime.now().hour + 1) % 24, initialMinute = 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            title = { Text("Tạm tắt đến") },
            text = { TimePicker(state = st) },
            confirmButton = {
                TextButton(onClick = {
                    var t = LocalDate.now().atTime(st.hour, st.minute).atZone(zone).toInstant().toEpochMilli()
                    if (t <= System.currentTimeMillis()) t += 24 * 3600_000L
                    custom = t
                    pickTime = false
                }) { Text("Chọn") }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("Hủy") } },
        )
    }

    confirm?.let { until ->
        Confirm2Dialog(
            title = "Tạm tắt chuông khi đang có khóa thiền?",
            line = "Đến ${Scheduler.hhmm(until)}" + (skipped[until]?.let { " · $it" } ?: ""),
            note = "Khóa đang chạy nên cần xác nhận hai lần. Hết giờ thì chuông tự bật lại.",
            confirm = "Tạm tắt",
            onBack = { confirm = null },
        ) { confirm = null; apply(until) }
    }
}
