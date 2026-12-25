package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.both
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.DayShift
import vn.chuongthien.app.data.EditUndo
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.PlayPos
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.tr
import java.time.LocalDate

/** Khối các dòng chọn trong một bảng (menu ⋮, Chọn ngày). */
@Composable
fun SheetGroup(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape), content = content)
}

/** Một dòng chọn: biểu tượng, chữ, dòng nhỏ giải thích, phần bên phải. */
@Composable
fun SheetRow(title: String, onClick: () -> Unit, icon: ImageVector? = null, sub: String? = null, enabled: Boolean = true, danger: Boolean = false, right: (@Composable () -> Unit)? = null) {
    val c = when { !enabled -> pal.ink3; danger -> pal.danger; else -> pal.ink }
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick).heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = if (danger) pal.danger else if (enabled) pal.primary else pal.ink3, modifier = Modifier.size(21.dp)); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = c, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (sub != null) Muted(sub, size = 12)
        }
        right?.invoke()
    }
}

/* ---------- Dời giờ ---------- */

/**
 * Dời giờ các chuông còn lại (Mẫu 12.3): chọn số phút, xem trước giờ cũ, giờ mới; chỉ đổi hôm nay, có Hoàn tác.
 */
@Composable
fun ShiftSheet(gate: Gate, onDismiss: () -> Unit, start: Int = 10) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val undo = LocalUndo.current
    var delta by remember { mutableIntStateOf(start) }
    var all by remember { mutableStateOf(true) }
    var p by remember { mutableStateOf<DayShift.Preview?>(null) }
    var busy by remember { mutableStateOf(false) }
    MainEffect(delta, all) { p = DayShift.preview(ctx, delta, all) }
    val n = p?.items?.size ?: 0
    AppSheet(tr("Dời giờ chuông", "Shift the bells"), onDismiss, footer = {
        PrimaryButton(tr("Dời %d chuông", "Shift %d bells").format(n), {
            val now = p ?: return@PrimaryButton
            gate.requireToday(now.date, tr("Dời giờ chuông cần mật khẩu.", "Shifting the bells needs the password.")) {
                if (busy) return@requireToday
                busy = true
                scope.launch(UiMain) {
                    // Xem trước lại đúng lúc bấm: có chuông vừa kêu trong lúc bảng mở thì không dời chuông đó.
                    val fresh = DayShift.preview(ctx, now.delta, all)
                    if (fresh.error != null || fresh.items.isEmpty()) { p = fresh; busy = false; return@launch }
                    val snap = DayShift.apply(ctx, fresh)
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    undo?.offer(UndoState.Item(shiftedText(fresh.items.size, fresh.delta), undo = { EditUndo.restore(ctx, snap) }))
                    onDismiss()
                }
            }
        }, enabled = n > 0 && p?.error == null && !busy)
    }) {
        Stepper(
            tr("%d phút", "%d min").format(kotlin.math.abs(delta)), { d -> delta = step(delta, d) },
            tr("Bớt 5 phút", "5 min less"), tr("Thêm 5 phút", "5 min more"),
            sub = if (delta > 0) tr("Muộn hơn", "Later") else tr("Sớm hơn", "Earlier"), prev = "−5", next = "+5",
        )
        Segmented(listOf(tr("Chỉ chuông kế tiếp", "Next bell only"), tr("Đến hết ngày", "To the end of the day")), if (all) 1 else 0) { all = it == 1 }
        val items = p?.items.orEmpty()
        if (p != null && items.isEmpty()) Muted(tr("Hôm nay không còn chuông nào để dời.", "No bells left to shift today."))
        if (items.isNotEmpty()) SheetGroup {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items.take(5).forEach { i ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(i.old.hhmm(), color = pal.ink2, fontSize = 14.sp, style = TextStyle(fontFeatureSettings = "tnum"))
                        Text("  →  ", color = pal.ink3, fontSize = 14.sp)
                        Text(i.new?.hhmm() ?: "--:--", color = if (i.new == null) pal.danger else pal.title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, style = TextStyle(fontFeatureSettings = "tnum"))
                        Text(i.new?.shownName ?: i.old.shownName, Modifier.weight(1f).padding(start = 12.dp), color = pal.ink, fontSize = 14.sp)
                    }
                }
                if (items.size > 5) Muted(tr("và %d chuông nữa", "and %d more").format(items.size - 5), size = 13)
            }
        }
        p?.error?.let { ErrorText(it) }
        Muted(tr("Chỉ đổi hôm nay. Ngày mai về giờ cũ.", "Only today changes. Tomorrow goes back to the usual times."), Modifier.padding(horizontal = 6.dp), size = 13)
    }
}

/** Nấc 5 phút, bỏ qua 0. */
internal fun step(delta: Int, dir: Int): Int {
    val n = (delta + dir * 5).coerceIn(DayShift.MIN, DayShift.MAX)
    return if (n == 0) dir * 5 else n
}

fun shiftedText(n: Int, delta: Int): String =
    if (delta > 0) tr("Đã dời %d chuông muộn hơn %d phút", "Shifted %d bells %d min later").format(n, delta)
    else tr("Đã dời %d chuông sớm hơn %d phút", "Shifted %d bells %d min earlier").format(n, -delta)

/* ---------- Đánh chuông ngay, đánh bù ---------- */

/** Bốn tiếng chuông có sẵn của app: 1, 3, 6, 9 tiếng. */
val STRIKES = listOf("raw:bell_1", "raw:bell_3", "raw:bell_6", "raw:bell_9")

@Composable
fun RingNowSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val tones by remember { AppDb.get(ctx).ringtones().observeAll() }.collectAsState(emptyList(), UiMain)
    val strikes = tones.filter { it.builtIn && it.uri in STRIKES }.sortedBy { STRIKES.indexOf(it.uri) }
    var sel by remember { mutableIntStateOf(0) }
    val s = strikes.getOrNull(sel)
    AppSheet(tr("Đánh chuông ngay", "Ring now"), onDismiss, footer = {
        if (s != null) HoldButton(tr("Giữ để đánh chuông", "Hold to ring"), {
            RingService.ringNow(ctx, listOf(s.id), s.name, note = both { tr("Đánh ngay trên máy", "Rung now on the phone") })
            onDismiss()
        }, icon = Ico.Bell)
    }) {
        strikes.forEachIndexed { i, t -> RadioCard(sel == i, t.label, Timeline.length(t.durationMs)) { sel = i } }
        Muted(tr("Phải giữ nút 1 giây, để không đánh nhầm giữa giờ thiền.", "Hold the button for 1 second, so it is not rung by mistake during a sitting."), Modifier.padding(horizontal = 6.dp), size = 13)
    }
}

/** Đánh bù chuông lỡ [h]: đúng nhạc của chuông đó; chuông đã bị xóa thì 1 tiếng chuông. Dòng "Bị lỡ" không nhắc nữa. */
suspend fun makeUp(ctx: Context, h: HistoryEntry) {
    val db = AppDb.get(ctx)
    val bell = h.bellId?.let { db.bells().get(it) }?.let { PlayPos.withPos(db, it) }
    db.history().markHandled(h.id)
    val note = both { tr("Đánh bù chuông %s", "Rung late for the %s bell").format(Scheduler.hhmm(h.scheduledAt)) }
    if (bell == null) {
        val one = db.ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }
        RingService.ringNow(ctx, listOfNotNull(one?.id), h.bellName, note = note)
        return
    }
    playBell(ctx, bell, note)
}

/** Kêu ngay chuông [bell] với đúng nhạc, các phần cách nhau như lịch. */
suspend fun playBell(ctx: Context, bell: Bell, note: String) {
    val dur = Scheduler.durations(ctx)
    val ext = Ext.parse(bell.parts)
    val courseDay = AppDb.get(ctx).programs().get(bell.programId)?.num(bell.day)
    val tl = Timeline.of(bell, ext, dur, LocalDate.now().toEpochDay(), courseDay = courseDay)
    RingService.ringNow(ctx, tl.segs.map { it.ringtoneId }, bell.name, note = note, whole = if (ext != null) tl.whole() else null, bellId = bell.id)
}

/* ---------- Chọn ngày ---------- */

data class DayPick(val index: Int, val name: String, val date: LocalDate, val bells: Int, val today: Boolean)

@Composable
fun DayPickSheet(days: List<DayPick>, selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AppSheet(tr("Chọn ngày", "Pick a day"), onDismiss) {
        SheetGroup {
            days.forEach { d ->
                SheetRow(d.name, { onPick(d.index) }, sub = Lang.shortDate(d.date) + " · " + tr("%d chuông", "%d bells").format(d.bells)) {
                    if (d.today) Badge(tr("Hôm nay", "Today"))
                    if (d.index == selected) Icon(Ico.Check, null, tint = pal.primary, modifier = Modifier.padding(start = 8.dp).size(20.dp))
                }
            }
        }
    }
}
