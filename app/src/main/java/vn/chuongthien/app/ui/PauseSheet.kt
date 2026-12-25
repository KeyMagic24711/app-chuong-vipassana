package vn.chuongthien.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr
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
    var confirm by remember { mutableStateOf(false) }
    val gate = rememberGate()
    var running by remember { mutableStateOf(false) }
    var sel by remember { mutableIntStateOf(0) }
    /** Giờ chuông thứ ba sắp tới trong hôm nay: "Đến giờ đó" bỏ đúng hai chuông kế tiếp. */
    var third by remember { mutableLongStateOf(0L) }
    var tomorrowFirst by remember { mutableLongStateOf(0L) }
    MainEffect(Unit) {
        running = Courses.running(ctx) != null
        val today = Scheduler.between(ctx, now, endOfDay).filter { it.bell != null }
        third = today.getOrNull(2)?.at ?: 0L
        tomorrowFirst = Scheduler.computeNext(ctx, endOfDay - 1, includePaused = true)?.at ?: 0L
    }

    /** [forMs] > 0: tạm tắt một khoảng tính từ lúc bấm Tạm tắt, không phải lúc mở bảng (mục 18); [until] chỉ để hiện chuông bị bỏ. */
    data class Opt(val label: String, val until: Long, val fixedSub: String? = null, val forMs: Long = 0)
    val opts = buildList {
        add(Opt(tr("1 giờ", "1 hour"), now + 3600_000L, forMs = 3600_000L))
        if (third > now + 3600_000L) add(Opt(tr("Đến ", "Until ") + Scheduler.hhmm(third), third))
        add(Opt(tr("Đến hết ngày", "Until the end of the day"), endOfDay,
            if (tomorrowFirst > 0) tr("Bật lại lúc ${Scheduler.hhmm(tomorrowFirst)} ngày mai", "Back on at ${Scheduler.hhmm(tomorrowFirst)} tomorrow") else null))
        if (custom > 0) add(Opt(tr("Đến ", "Until ") + Scheduler.hhmm(custom) + if (custom > endOfDay) tr(" ngày mai", " tomorrow") else "", custom))
    }
    val skipped = remember { mutableStateMapOf<Long, String>() }
    MainEffect(opts.map { it.until }) {
        opts.forEach { o ->
            val list = Scheduler.between(ctx, now, o.until).filter { it.bell != null }
            skipped[o.until] = when {
                list.isEmpty() -> tr("Không có chuông nào trong lúc này", "No bells in this time")
                list.size <= 2 -> tr("Bỏ qua ", "Skips ") + list.joinToString(tr(" và ", " and ")) { "${Scheduler.hhmm(it.at)} ${it.bell!!.name}" }
                else -> tr("Bỏ qua ${list.size} chuông, từ ${Scheduler.hhmm(list.first().at)} đến ${Scheduler.hhmm(list.last().at)}",
                    "Skips ${list.size} bells, ${Scheduler.hhmm(list.first().at)} to ${Scheduler.hhmm(list.last().at)}")
            }
        }
    }
    val chosen = opts.getOrNull(sel.coerceAtMost(opts.lastIndex))

    fun apply(o: Opt) = gate.require(Act.PAUSE, tr("Tạm tắt chuông cần mật khẩu.", "Pausing bells needs the password.")) {
        val p = Prefs(ctx)
        val at = System.currentTimeMillis()
        p.pauseFrom = at
        p.pauseUntil = if (o.forMs > 0) at + o.forMs else o.until
        scope.launch(UiMain) {
            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = pal.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(tr("Tạm tắt chuông", "Pause bells"), fontSize = 20.sp, fontWeight = FontWeight.Medium, color = pal.title)
            Muted(tr("Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì tự bật lại.", "No bell rings while paused. They come back on by themselves."), size = 13)
            opts.forEachIndexed { i, o ->
                RadioCard(sel == i, o.label, o.fixedSub?.let { f -> f + (skipped[o.until]?.let { " · $it" } ?: "") } ?: skipped[o.until]) { sel = i }
            }
            RadioCard(false, tr("Chọn giờ…", "Pick a time…"), null) { pickTime = true }
            if (running) Muted(tr("Đang có khóa thiền nên cần xác nhận thêm một lần.", "A course is running, so this needs a second confirmation."), size = 12)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel"), color = pal.accent) }
                Spacer(Modifier.width(8.dp))
                PrimaryButton(tr("Tạm tắt", "Pause"), { chosen?.let { if (running || it.until > endOfDay && it.forMs == 0L) confirm = true else apply(it) } }, enabled = chosen != null, fill = false)
            }
        }
    }

    if (pickTime) PauseUntilDialog(onDismiss = { pickTime = false }) { t ->
        custom = t
        sel = opts.size - (if (custom > 0) 1 else 0)
        pickTime = false
    }
    MainEffect(custom) { if (custom > 0) sel = opts.lastIndex }

    GateDialog(gate)
    if (confirm) chosen?.let { o ->
        Confirm2Dialog(
            title = if (running) tr("Tạm tắt chuông khi đang có khóa thiền?", "Pause bells during a course?") else tr("Tạm tắt sang ngày mai?", "Pause into tomorrow?"),
            line = o.label + (skipped[o.until]?.let { " · $it" } ?: ""),
            note = tr("Hết giờ thì chuông tự bật lại.", "Bells come back on by themselves."),
            confirm = tr("Tạm tắt", "Pause"),
            onBack = { confirm = false },
        ) { confirm = false; apply(o) }
    }
}

/**
 * Hộp "Tạm tắt đến" (màn E, chọn 16/12): gõ giờ bằng bàn phím số như ô giờ chuông, không còn mặt đồng hồ.
 * Bàn phím mở sẵn, cả giờ bôi đen. Bấm Chọn: [onPick] nhận mốc giờ (đã qua giờ đó hôm nay thì là ngày mai).
 */
@Composable
fun PauseUntilDialog(onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    var h by remember { mutableIntStateOf((LocalTime.now().hour + 1) % 24) }
    var m by remember { mutableIntStateOf(0) }
    // Chữ trong ô: bấm Chọn khi còn đang gõ thì lấy giờ đang hiện; gõ sai thì giữ giờ cũ.
    val text = remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(TimeInput.field(h, m))) }
    AppDialog(
        title = tr("Tạm tắt đến", "Pause until"), onDismiss = onDismiss, confirm = tr("Chọn", "Choose"),
        onConfirm = {
            TimeInput.read(text.value.text, h)?.let { (nh, nm) -> h = nh; m = nm }
            var t = LocalDate.now().atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (t <= System.currentTimeMillis()) t += 24 * 3600_000L
            onPick(t)
        },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            TimeField(h, m, { nh, nm -> h = nh; m = nm }, text = text, autoFocus = true, tag = "pause-time",
                hint = tr("Nhập giờ rồi bấm Chọn", "Enter the time, then tap Choose"))
        }
    }
}
