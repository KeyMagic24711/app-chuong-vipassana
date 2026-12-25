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
