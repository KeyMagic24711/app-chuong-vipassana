package vn.chuongthien.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.tr

/** Chuông có một hay hai bài: sửa được bằng màn đơn giản. 3 phần trở lên, hay một lượt nhiều bài nối tiếp thì dùng [ExtEditor]. */
internal fun Ext?.isExtraSong(): Boolean {
    if (this == null) return true
    if (parts.isEmpty() || parts.size > 2) return false
    val a = parts[0]
    return a.rotate || a.items.size == 1 && a.items[0].size == 1
}

/** Bài 2: mặc định sau giờ chuông 10 phút, như mẫu; bài 1 dài hơn thì ngay khi bài 1 xong. */
internal fun secondSong(ext: Ext?, bell: Bell, durOf: (Long) -> Long, today: Long): Ext {
    val head = ext?.parts?.firstOrNull() ?: Part(listOf(listOf(bell.ringtoneId)))
    val e = Ext(Ext.COMBO, listOf(head, Part(emptyList(), timing = Part.START)))
    val sec = maxOf(Timeline.earliestSec(bell, e, durOf, today, 1, Part.START), (bell.hour * 60 + bell.minute + 10) * 60).coerceAtMost(86_340)
    return e.copy(parts = listOf(head, e.parts[1].copy(sec = sec)))
}

/** Bỏ bài 2, giữ nguyên cách phát của bài 1. */
internal fun firstOnly(ext: Ext?): Ext? = ext?.parts?.firstOrNull()?.let(::oneSong)

private fun oneSong(p: Part): Ext? = if (!p.rotate && p.timing != Part.END) null else Ext(if (p.rotate) Ext.ROTATE else Ext.ONE, listOf(p))

/** Kết quả đổi ở [MainSong]: giờ chuông, cách phát, và nhạc chuông mới (nếu đổi). */
internal class MainEdit(val hour: Int, val minute: Int, val ext: Ext?, val ringtoneId: Long? = null)

private const val LONG_MS = 120_000L

/**
 * Tiếng chuông là bài dài (trên 2 phút) hay mỗi ngày một bài (bản 1.6b, mục M, Mẫu 17): chọn một bài hay đổi theo ngày, bắt đầu
 * lúc giờ trên hay kết thúc đúng một giờ. Chuông ngắn thì không hiện gì.
 */
@Composable
internal fun MainSong(ext: Ext?, bell: Bell, ringtones: List<Ringtone>, today: Long, durOf: (Long) -> Long, timeline: Timeline.Result, courseDay: Int?, onChange: (MainEdit) -> Unit) {
    val p = ext?.parts?.firstOrNull() ?: Part(listOf(listOf(bell.ringtoneId)))
    val end = p.timing == Part.END
    if (!p.rotate && !end && p.items.first().sumOf(durOf) <= LONG_MS) return
    val segs = timeline.segs.filter { it.part == 0 }
    fun put(q: Part, h: Int = bell.hour, m: Int = bell.minute, tone: Long? = null) {
        onChange(MainEdit(h, m, if (ext != null && ext.parts.size == 2) ext.copy(parts = listOf(q, ext.parts[1])) else oneSong(q), tone))
    }
    Segmented(listOf(tr("Một bài", "One sound"), tr("Mỗi ngày một bài", "One per day")), if (p.rotate) 1 else 0) { i ->
        if (i == 0 && p.rotate) p.items.getOrNull(p.itemFor(today, courseDay)).orEmpty().take(1).ifEmpty { listOf(bell.ringtoneId) }
            .let { put(p.copy(items = listOf(it), rotate = false, byDay = false, idx = 0, played = -1), tone = it.first()) }
        if (i == 1 && !p.rotate) put(p.copy(rotate = true, idx = 0, played = -1))
    }
    if (p.rotate) SongCard(p, ringtones, today, durOf, courseDay) { put(it) }
    val startMin = ((segs.firstOrNull()?.startMs ?: timeline.startMs) / 60_000).toInt()
    val endMin = ((segs.lastOrNull()?.let { it.startMs + it.durMs } ?: 0L) + 59_999).div(60_000).toInt()
    Segmented(listOf(tr("Bắt đầu lúc giờ trên", "Starts at the time above"), tr("Kết thúc lúc", "Ends at")), if (end) 1 else 0) { i ->
        // Đổi cách tính thì bài vẫn ở đúng chỗ đang phát, chỉ đổi giờ được giữ.
        if (i == 1 && !end) endMin.coerceIn(0, 1439).let { put(p.copy(timing = Part.END), it / 60, it % 60) }
        if (i == 0 && end) startMin.coerceIn(0, 1439).let { put(p.copy(timing = Part.AFTER), it / 60, it % 60) }
    }
    if (end) {
        val at = bell.hour * 60 + bell.minute
        fun move(min: Int) { if (min in 0..1439) put(p, min / 60, min % 60) }
        SongTime(at, "part-time-0", tr("Kết thúc sớm hơn 5 phút", "Ends 5 min earlier"), tr("Kết thúc muộn hơn 5 phút", "Ends 5 min later")) { move(it) }
        if (segs.isNotEmpty()) Muted(
            tr("Bài phát %s đến %s. Đổi bài khác vẫn hết đúng %s.", "Plays %s to %s. Another sound still ends at %s.")
                .format(Timeline.clock(segs.first().startMs, seconds = false), bell.hhmm(), bell.hhmm()),
            Modifier.padding(horizontal = 6.dp), size = 13,
        )
    }
}

/** Ô giờ nhỏ với phím −5, +5; [min] là phút trong ngày. */
@Composable
private fun SongTime(min: Int, tag: String, less: String, more: String, onChange: (Int) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val msg = remember { mutableStateOf<TimeMsg?>(null) }
    Row(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        StepKey("−5", Ico.Prev, less, 60.dp) { onChange(min - 5) }
        BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            TimeField(min / 60, min % 60, { h, m -> onChange(h * 60 + m) }, fontSize = 26.sp, width = maxWidth, message = msg, tag = tag)
        }
        StepKey("+5", Ico.Next, more, 60.dp) { onChange(min + 5) }
    }
    TimeMsgLine(msg.value)
}

/** Phím vuông có hình trên, chữ dưới trong bảng Sửa chuông. */
@Composable
internal fun ActTile(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, on: Boolean = false, danger: Boolean = false) {
    val shape = RoundedCornerShape(20.dp)
    val fg = if (danger) pal.danger else if (on) pal.primary else pal.ink
    Column(
        modifier.clip(shape).background(pal.surface).border(if (on) 1.5.dp else 1.dp, if (on) pal.primary else pal.edge, shape)
            .clickable(role = Role.Button, onClick = onClick).semantics { selected = on }
            .heightIn(min = 64.dp).padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = fg)
        Text(text, color = fg, fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** Bài 2 (Mẫu 12.3, 17): bài 1 xong thì phát thêm một bài, hoặc mỗi ngày một bài, bắt đầu hay kết thúc đúng một giờ. */
@Composable
internal fun ExtraSong(ext: Ext?, bell: Bell, ringtones: List<Ringtone>, today: Long, durOf: (Long) -> Long, timeline: Timeline.Result, courseDay: Int? = null, onChange: (Ext?) -> Unit) {
    val song = ext?.parts?.getOrNull(1) ?: return
    fun put(p: Part) = onChange(ext.copy(parts = listOf(ext.parts[0], p)))
    val multi = song.rotate || song.byDay
    val empty = song.items.isEmpty() || song.items.any { it.isEmpty() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Bài 2", "Sound 2"), Modifier.weight(1f), color = pal.ink2, fontSize = 12.5.sp)
            Text(tr("Bỏ bài này", "Remove"), Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onChange(firstOnly(ext)) }.padding(horizontal = 10.dp, vertical = 8.dp),
                color = pal.danger, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Segmented(listOf(tr("Một bài", "One sound"), tr("Mỗi ngày một bài", "One per day")), if (multi) 1 else 0) { i ->
            if (i == 0 && multi) put(song.copy(items = listOfNotNull(song.items.getOrNull(song.itemFor(today, courseDay))), rotate = false, byDay = false, idx = 0, played = -1))
            if (i == 1 && !multi) put(song.copy(rotate = true, idx = 0, played = -1))
        }
        SongCard(song, ringtones, today, durOf, courseDay) { put(it) }
        val segs = timeline.segs.filter { it.part == 1 }
        val startSec = segs.firstOrNull()?.let { (it.startMs / 1000).toInt() } ?: song.sec
        val endSec = segs.lastOrNull()?.let { ((it.startMs + it.durMs + 59_999) / 60_000 * 60).toInt() } ?: startSec
        val end = song.timing == Part.END
        Segmented(listOf(tr("Bắt đầu lúc", "Starts at"), tr("Kết thúc lúc", "Ends at")), if (end) 1 else 0) { i ->
            // Đổi cách tính thì bài vẫn ở đúng chỗ đang phát, chỉ đổi giờ được giữ.
            if (i == 1 && !end) put(song.copy(timing = Part.END, sec = maxOf(endSec, Timeline.earliestSec(bell, ext, durOf, today, 1, Part.END)).coerceAtMost(86_340)))
            if (i == 0 && end) put(song.copy(timing = Part.START, sec = maxOf(startSec / 60 * 60, Timeline.earliestSec(bell, ext, durOf, today, 1, Part.START))))
        }
        val shown = if (song.timing == Part.AFTER) startSec else song.sec
        SongTime(shown / 60, "part-time-1", tr("Bài 2 sớm hơn 5 phút", "Sound 2 5 min earlier"), tr("Bài 2 muộn hơn 5 phút", "Sound 2 5 min later")) { m ->
            put(song.copy(timing = if (end) Part.END else Part.START, sec = (m * 60).coerceIn(0, 86_340)))
        }
        if (!empty && segs.isNotEmpty() && timeline.overlapPart == null) Muted(
            tr("Bài phát %s đến %s.", "Plays %s to %s.").format(Timeline.clock(segs.first().startMs, seconds = false), Timeline.clock(segs.last().let { it.startMs + it.durMs }, seconds = false)),
            Modifier.padding(horizontal = 6.dp), size = 13,
        )
    }
}

/** Thẻ bài đang chọn của một phần, bấm để đổi bài hoặc mở danh sách mỗi ngày một bài. */
@Composable
private fun SongCard(song: Part, ringtones: List<Ringtone>, today: Long, durOf: (Long) -> Long, courseDay: Int?, put: (Part) -> Unit) {
    val ctx = LocalContext.current
    val names = ringtones.associate { it.id to it.label }
    val multi = song.rotate || song.byDay
    var pick by remember { mutableStateOf(false) }
    var list by remember { mutableStateOf(false) }
    var today2 by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    val empty = song.items.isEmpty() || song.items.any { it.isEmpty() }
    val label = { item: List<Long> -> item.joinToString(" + ") { names[it] ?: "?" } }
    Box {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape)
                .clickable(role = Role.Button) { if (multi) list = true else pick = true }
                .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ico.Music, null, Modifier.size(20.dp), tint = pal.primary)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                if (empty) Text(tr("Chọn bài", "Choose a sound"), color = pal.ink2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                else {
                    Text(if (multi) dayRange(label(song.items.first()), label(song.items.last())) else label(song.items[0]), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Muted(when {
                        song.byDay && courseDay != null -> tr("Ngày %d: %s", "Day %d: %s").format(courseDay, label(song.items[song.itemFor(today, courseDay)]))
                        song.byDay -> tr("%d bài theo ngày khóa", "%d sounds by course day").format(song.items.size)
                        song.rotate -> tr("Hôm nay: bài %d trong %d bài", "Today: sound %d of %d").format(song.itemOn(today) + 1, song.items.size)
                        else -> Timeline.length(song.items[0].sumOf(durOf))
                    }, size = 12)
                }
            }
            Text(tr("Đổi", "Change"), color = pal.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        ToneMenu(pick, { pick = false }, ringtones, song.items.firstOrNull()?.firstOrNull()) { id -> pick = false; put(song.copy(items = listOf(listOf(id)))) }
    }

    if (list) AlertDialog(
        onDismissRequest = { list = false }, containerColor = pal.surface,
        title = { Text(tr("Mỗi ngày một bài", "One sound per day")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Lấy cả nhóm của kho một lượt: Ngày 1 bài 1, Ngày 2 bài 2…
                ringtones.filter { it.remoteKey != null && (vn.chuongthien.app.BuildConfig.REMOTE || Library.downloaded(ctx, it)) }.groupBy { Library.groupOf(it) }.filter { it.value.size > 1 }.forEach { (g, l) ->
                    OutlineButton(tr("Lấy cả nhóm %s (%d bài)", "Use all of %s (%d)").format(Library.groupName(g), l.size), {
                        put(song.copy(items = l.sortedBy { it.remoteKey }.map { listOf(it.id) }, idx = 0, played = -1))
                    })
                }
                PartSounds(p = if (song.items.isEmpty()) song.copy(items = listOf(emptyList())) else song, names = names, ringtones = ringtones, durOf = durOf, today = today,
                    onChange = { put(it) }, onChooseToday = { list = false; today2 = true })
            }
        },
        confirmButton = { TextButton(onClick = { list = false }) { Text(tr("Xong", "Done")) } },
    )
    if (today2) AlertDialog(
        onDismissRequest = { today2 = false }, containerColor = pal.surface,
        title = { Text(tr("Bài của hôm nay", "Today's sound")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                song.items.forEachIndexed { i, item ->
                    Row(Modifier.fillMaxWidth().clickable { put(song.choose(i)); today2 = false }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = song.itemOn(today) == i, onClick = null, modifier = Modifier.padding(end = 8.dp))
                        Text(tr("Ngày ${i + 1}: ", "Day ${i + 1}: ") + item.joinToString(" + ") { names[it] ?: "?" })
                    }
                }
                Muted(tr("Các ngày sau tiếp tục từ bài này.", "Following days continue from this one."), size = 13)
            }
        },
        confirmButton = { TextButton(onClick = { today2 = false }) { Text(tr("Đóng", "Close")) } },
    )
}
