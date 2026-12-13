@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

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

    // Lựa chọn: 0 = 1 giờ, 1 = Đến giờ đã chọn, 2 = Hết hôm nay
    var sel by remember { mutableIntStateOf(0) }
    val oneHour = now + 3600_000L
    fun untilOf(i: Int) = when (i) { 0 -> oneHour; 1 -> custom; else -> endOfDay }
    var skipText by remember { mutableStateOf("") }
    var morning by remember { mutableStateOf("") }
    LaunchedEffect(custom) {
        if (custom > 0) {
            val list = Scheduler.between(ctx, now, custom).filter { it.bell != null }
            skipText = when {
                list.isEmpty() -> "Không có chuông nào trong lúc này"
                list.size <= 3 -> {
                    val parts = list.map { "${Scheduler.hhmm(it.at)} ${it.bell!!.name}" }
                    "Bỏ " + if (parts.size == 1) parts[0] else parts.dropLast(1).joinToString(", ") + " và " + parts.last()
                }
                else -> "Bỏ ${list.size} chuông, từ ${Scheduler.hhmm(list.first().at)} đến ${Scheduler.hhmm(list.last().at)}"
            }
        }
    }
    LaunchedEffect(Unit) {
        val first = Scheduler.between(ctx, endOfDay, endOfDay + 24 * 3600_000L).firstOrNull { it.bell != null }
        morning = first?.let { "Bật lại ${Scheduler.hhmm(it.at)} sáng mai" } ?: "Bật lại lúc 0:00 đêm nay"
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
    fun go() {
        val until = untilOf(sel)
        if (until <= 0) return
        if (running) confirm = until else apply(until)
    }

    MSheet(onDismiss) {
        H3("Tạm tắt chuông")
        Mut("Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì tự bật lại.")
        OptRow("1 giờ", "Đến ${Scheduler.hhmm(oneHour)}", sel == 0) { sel = 0 }
        if (custom > 0) OptRow("Đến ${Scheduler.hhmm(custom)}", skipText, sel == 1) { sel = 1 }
        OptRow("Hết hôm nay", morning, sel == 2) { sel = 2 }
        OptRow("Chọn giờ…", "", false) { pickTime = true }
        if (running) Mut("Khóa đang chạy nên cần xác nhận lần 2.", size = 12.5f, color = Tok.ink3)
        BRow {
            PBtn("Hủy", onDismiss, kind = BK.GHOST)
            PBtn("Tạm tắt", { go() })
        }
    }

    if (pickTime) {
        val st = rememberTimePickerState(initialHour = (LocalTime.now().hour + 1) % 24, initialMinute = 0, is24Hour = true)
        MDialog(
            onDismiss = { pickTime = false },
            title = "Tạm tắt đến",
            buttons = {
                PBtn("Hủy", { pickTime = false }, kind = BK.GHOST)
                PBtn("Chọn", {
                    var t = LocalDate.now().atTime(st.hour, st.minute).atZone(zone).toInstant().toEpochMilli()
                    if (t <= System.currentTimeMillis()) t += 24 * 3600_000L
                    custom = t
                    sel = 1
                    pickTime = false
                })
            },
        ) {
            TimeInput(
                state = st,
                colors = TimePickerDefaults.colors(
                    timeSelectorSelectedContainerColor = Tok.surface2,
                    timeSelectorSelectedContentColor = Tok.title,
                    timeSelectorUnselectedContainerColor = Tok.chip,
                    timeSelectorUnselectedContentColor = Tok.ink,
                ),
            )
        }
    }

    confirm?.let { until ->
        Confirm2Dialog(
            title = "Tạm tắt chuông khi đang có khóa thiền?",
            line = "Đến ${Scheduler.hhmm(until)}" + (if (until == custom && skipText.isNotEmpty()) " · $skipText" else ""),
            note = "Khóa đang chạy nên cần xác nhận hai lần. Hết giờ thì chuông tự bật lại.",
            confirm = "Tạm tắt",
            onBack = { confirm = null },
        ) { confirm = null; apply(until) }
    }
}
