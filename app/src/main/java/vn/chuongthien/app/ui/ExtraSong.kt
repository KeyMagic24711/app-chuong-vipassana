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

/** Chuông không có gì thêm, hoặc một tiếng chuông rồi thêm một bài (hay mỗi ngày một bài): sửa được bằng Phát thêm bài. */
internal fun Ext?.isExtraSong(): Boolean {
    if (this == null) return true
    if (mode != Ext.COMBO || parts.size != 2) return false
    val a = parts[0]
    return !a.rotate && a.timing != Part.END && a.items.size == 1 && a.items[0].size == 1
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

/**
 * Phát thêm bài (Mẫu 12.3): chuông xong thì phát thêm một bài, hoặc mỗi ngày một bài, bắt đầu hay kết thúc đúng một giờ.
 * Lưu bằng [Ext] kiểu Kết hợp 2 phần như trước, nên bản cũ và Bell Remote 1.5 vẫn hiểu.
 */
@Composable
internal fun ExtraSong(ext: Ext?, bell: Bell, ringtones: List<Ringtone>, today: Long, durOf: (Long) -> Long, timeline: Timeline.Result, courseDay: Int? = null, onChange: (Ext?) -> Unit) {
    val ctx = LocalContext.current
    val names = ringtones.associate { it.id to it.label }
    val song = ext?.parts?.getOrNull(1)
    var pick by remember { mutableStateOf(false) }
    var list by remember { mutableStateOf(false) }
    var today2 by remember { mutableStateOf(false) }

    fun put(p: Part) { ext?.let { e -> onChange(e.copy(parts = listOf(e.parts[0], p))) } }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val multi = song != null && (song.rotate || song.byDay)
        Segmented(
            listOf(tr("Không", "None"), tr("Một bài", "One sound"), tr("Mỗi ngày một bài", "One per day")),
            if (song == null) 0 else if (multi) 2 else 1,
        ) { i ->
            when {
                i == 0 -> onChange(null)
                song == null -> {
                    val head = Part(listOf(listOf(bell.ringtoneId)))
                    // Mặc định sau giờ chuông 10 phút, như mẫu; tiếng chuông dài hơn thì ngay khi chuông xong.
                    val e = Ext(Ext.COMBO, listOf(head, Part(emptyList(), rotate = i == 2, timing = Part.START)))
                    val sec = maxOf(Timeline.earliestSec(bell, e, durOf, today, 1, Part.START), (bell.hour * 60 + bell.minute + 10) * 60).coerceAtMost(86_340)
                    onChange(e.copy(parts = listOf(head, e.parts[1].copy(sec = sec))))
                }
                i == 1 && multi -> put(song.copy(items = listOfNotNull(song.items.getOrNull(song.itemFor(today, courseDay))), rotate = false, byDay = false, idx = 0, played = -1))
                i == 2 && !multi -> put(song.copy(rotate = true, idx = 0, played = -1))
            }
        }
        if (song != null) {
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
            val timing = if (end) Part.END else Part.START
            fun at(sec: Int) = put(song.copy(timing = timing, sec = sec.coerceIn(0, 86_340)))
            val msg = remember { mutableStateOf<TimeMsg?>(null) }
            Row(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StepKey("−5", Ico.Prev, tr("Bài phát thêm sớm hơn 5 phút", "Added sound 5 min earlier"), 60.dp) { at(shown - 300) }
                BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    TimeField(shown / 3600, shown / 60 % 60, { h, m -> at((h * 60 + m) * 60) }, fontSize = 26.sp, width = maxWidth, message = msg, tag = "part-time-1")
                }
                StepKey("+5", Ico.Next, tr("Bài phát thêm muộn hơn 5 phút", "Added sound 5 min later"), 60.dp) { at(shown + 300) }
            }
            TimeMsgLine(msg.value)
            if (!empty && segs.isNotEmpty() && timeline.overlapPart == null) Muted(
                tr("Bài phát %s đến %s.", "Plays %s to %s.").format(Timeline.clock(segs.first().startMs, seconds = false), Timeline.clock(segs.last().let { it.startMs + it.durMs }, seconds = false)),
                Modifier.padding(horizontal = 6.dp), size = 13,
            )
        }
    }

    if (list && song != null) AlertDialog(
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
    if (today2 && song != null) AlertDialog(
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
