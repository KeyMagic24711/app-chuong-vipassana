package vn.chuongthien.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr
import java.time.LocalDate
import java.time.YearMonth

/** Mục Khóa thiền (Mẫu 12.3): thẻ Lịch và thẻ Mẫu khóa; nút + là xếp khóa hoặc tạo mẫu khóa. */
@Composable
fun CoursesScreen(
    tab: Int, onTab: (Int) -> Unit, onAddRun: (Long) -> Unit, onOpenRun: (Long) -> Unit, onStartNow: () -> Unit,
    onOpenProgram: (Long) -> Unit, onCreate: () -> Unit,
) {
    val header: @Composable () -> Unit = {
        Column(Modifier.background(pal.page)) {
            TopBar(tr("Khóa thiền", "Courses"), help = if (tab == 0) scheduleHelp() else programsHelp(), guide = if (tab == 0) 4 else 3)
            Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp)) {
                Segmented(listOf(tr("Lịch", "Schedule"), tr("Mẫu khóa", "Templates")), tab, onTab)
            }
        }
    }
    if (tab == 0) ScheduleScreen({}, onAdd = { onAddRun(0) }, onOpen = onOpenRun, header = header, onPickDay = onAddRun, onStartNow = onStartNow)
    else ProgramsScreen({}, onOpen = onOpenProgram, onCreate = onCreate, header = header)
}

fun scheduleHelp() = tr(
    "Xếp lịch các khóa thiền ở đây.\nĐến ngày đã xếp, app tự chạy chuông của khóa, không cần bấm Bắt đầu.\nNgày không có khóa thì chạy lịch ngày thường.",
    "Schedule your courses here.\nOn the scheduled day the app runs the course's bells by itself; there is no need to tap Start.\nDays without a course use the everyday schedule.",
)

/** Một khóa trên lịch tháng; [now]: đang chạy. */
data class CalRun(val first: Long, val last: Long, val now: Boolean, val preview: Boolean = false, /** Ngày chung với khóa khác là được (nối vào ngày cuối): viền tròn, không tô đỏ. */ val shareOk: Boolean = false)

/**
 * Lịch tháng, tuần bắt đầu Thứ Hai: ngày có khóa tô nền, hôm nay viền đậm; bấm một ngày thì gọi [onPick].
 * [ym] là tháng đang xem (năm * 12 + tháng - 1).
 */
@Composable
fun MonthCalendar(runs: List<CalRun>, onPick: (Long) -> Unit, modifier: Modifier = Modifier, start: LocalDate = LocalDate.now(), key: Any? = Unit) {
    var ym by rememberSaveable(key) { mutableIntStateOf(start.year * 12 + start.monthValue - 1) }
    val m = YearMonth.of(ym / 12, ym % 12 + 1)
    val today = LocalDate.now().toEpochDay()
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Ico.Prev, tr("Tháng trước", "Previous month"), { ym-- }, tint = pal.ink2)
            Text(tr("Tháng %d/%d", "%d/%d").format(m.monthValue, m.year), Modifier.weight(1f), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconBtn(Ico.Next, tr("Tháng sau", "Next month"), { ym++ }, tint = pal.ink2)
        }
        Row {
            (if (Lang.en) listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su") else listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")).forEach {
                Text(it, Modifier.weight(1f).padding(vertical = 4.dp), color = pal.ink2, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        val lead = m.atDay(1).dayOfWeek.value - 1
        val cells = lead + m.lengthOfMonth()
        for (w in 0 until (cells + 6) / 7) Row {
            for (c in 0 until 7) {
                val d = w * 7 + c - lead + 1
                if (d !in 1..m.lengthOfMonth()) { Spacer(Modifier.weight(1f)); continue }
                val date = m.atDay(d)
                val e = date.toEpochDay()
                val hit = runs.filter { e in it.first..it.last }
                val now = hit.any { it.now }
                val pre = hit.any { it.preview }
                val join = pre && hit.size > 1 && hit.any { it.preview && it.shareOk }
                val bg = when { join -> pal.chip; hit.isEmpty() -> Color.Transparent; pre && hit.size > 1 -> pal.dangerBg; now || pre -> pal.primary; else -> pal.chip }
                val fg = when { join -> pal.onChip; hit.isEmpty() -> if (e < today) pal.ink3 else pal.ink; pre && hit.size > 1 -> pal.danger; now || pre -> pal.onPrimary; else -> pal.onChip }
                // Các ngày liền nhau của một khóa nối thành dải; bo tròn ở ngày đầu và ngày cuối.
                val l = hit.isEmpty() || c == 0 || d == 1 || hit.any { it.first == e }
                val r = hit.isEmpty() || c == 6 || d == m.lengthOfMonth() || hit.any { it.last == e }
                val cell = RoundedCornerShape(topStart = if (l) 17.dp else 0.dp, bottomStart = if (l) 17.dp else 0.dp, topEnd = if (r) 17.dp else 0.dp, bottomEnd = if (r) 17.dp else 0.dp)
                Box(
                    Modifier.weight(1f).padding(vertical = 2.dp).height(36.dp).clip(cell).background(bg)
                        .clickable(role = Role.Button) { onPick(e) }.semantics { contentDescription = Lang.shortDate(date) + if (hit.isNotEmpty()) tr(", có khóa", ", course") else "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(34.dp).then(if (join) Modifier.border(2.dp, pal.primary, CircleShape) else if (e == today) Modifier.border(2.dp, if (hit.isEmpty()) pal.gold else fg, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                        Text("$d", color = fg, fontSize = 14.sp, fontWeight = if (e == today || hit.isNotEmpty()) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}

/** Các đoạn ngày của khóa đang chạy: đã qua, hôm nay, sắp tới. Khóa 45 ngày cũng vừa một hàng. */
@Composable
fun RunSegments(total: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(if (total > 24) 1.dp else 3.dp)) {
        repeat(total) { i -> Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(if (i == current) pal.fab else if (i < current) pal.primary else pal.swOff)) }
    }
}
