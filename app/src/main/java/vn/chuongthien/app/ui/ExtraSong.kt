package vn.chuongthien.app.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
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

internal fun oneSong(p: Part): Ext? = if (!p.rotate && p.timing != Part.END) null else Ext(if (p.rotate) Ext.ROTATE else Ext.ONE, listOf(p))

/** Mở màn Nhạc chuông mà không mất phần đang sửa (1.6c, B11); null là không mở được từ đây. */
internal val LocalOpenSounds = compositionLocalOf<(() -> Unit)?> { null }

/** Kết quả đổi ở một thẻ bài: giờ chuông, cách phát, và nhạc chuông mới (nếu đổi). */
internal class MainEdit(val hour: Int, val minute: Int, val ext: Ext?, val ringtoneId: Long? = null)

/** Đang nhiều bài ([Part.rotate], [Part.byDay]) thì về một bài của hôm nay; ngược lại giữ bài đang có làm Ngày 1. */
internal fun Part.toSingle(today: Long, courseDay: Int?, spare: Long?): Part =
    copy(items = listOfNotNull(items.getOrNull(itemFor(today, courseDay))?.take(1)?.ifEmpty { null } ?: spare?.let(::listOf)), rotate = false, byDay = false, idx = 0, played = -1)

/**
 * Một thẻ bài trong bảng Sửa chuông (1.6c, Mẫu 69 đến 71): kiểu bài ở góc thẻ, hàng bài, hàng giờ. [index] 0 là nhạc chuông (Bài 1),
 * 1 là Bài 2. [more]: đang mở Tùy chọn thêm, không thì chỉ có hàng bài. [onList]: mở danh sách mỗi ngày một bài.
 */
@Composable
internal fun SongBox(
    index: Int, two: Boolean, more: Boolean, ext: Ext?, bell: Bell, ringtones: List<Ringtone>, today: Long, durOf: (Long) -> Long,
    timeline: Timeline.Result, courseDay: Int?, onList: () -> Unit, onChange: (MainEdit) -> Unit,
) {
    val p = ext?.parts?.getOrNull(index) ?: Part(listOf(listOf(bell.ringtoneId)))
    val multi = p.rotate || p.byDay
    val end = p.timing == Part.END
    val segs = timeline.segs.filter { it.part == index }
    val startMin = ((segs.firstOrNull()?.startMs ?: timeline.startMs) / 60_000).toInt().coerceIn(0, 1439)
    val endMin = ((segs.lastOrNull()?.let { it.startMs + it.durMs } ?: 0L) + 59_999).div(60_000).toInt().coerceIn(0, 1439)
    fun put(q: Part, h: Int = bell.hour, m: Int = bell.minute, tone: Long? = null) = onChange(MainEdit(h, m,
        if (ext != null && ext.parts.size == 2) ext.copy(parts = ext.parts.mapIndexed { i, o -> if (i == index) q else o }) else oneSong(q), tone))
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 8.dp).testTag("song-$index")) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (two) tr("Bài %d", "Sound %d").format(index + 1) else tr("Nhạc chuông", "Bell sound"), Modifier.weight(1f), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            if (more) TextPick(listOf(tr("Một bài", "One sound"), tr("Mỗi ngày một bài", "One per day")), if (multi) 1 else 0, "song-kind-$index") { i ->
                if (i == 0 && multi) p.toSingle(today, courseDay, bell.ringtoneId.takeIf { index == 0 }).let { q -> put(q, tone = q.items.firstOrNull()?.firstOrNull().takeIf { index == 0 }) }
                if (i == 1 && !multi) put(p.copy(rotate = true, idx = 0, played = -1))
            }
            if (index == 1) IconBtn(Ico.X, tr("Bỏ bài 2", "Remove sound 2"), { onChange(MainEdit(bell.hour, bell.minute, firstOnly(ext))) }, tint = pal.ink2, size = 18.dp)
        }
        SongLine(p, ringtones, today, durOf, courseDay, onList) { id -> put(p.copy(items = listOf(listOf(id))), tone = id.takeIf { index == 0 }) }
        if (!more) return@Column
        HorizontalDivider(Modifier.padding(end = 8.dp), color = pal.line)
        val msg = remember { mutableStateOf<TimeMsg?>(null) }
        Row(Modifier.fillMaxWidth().padding(end = 8.dp).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
            TextPick(listOf(tr("Bắt đầu lúc", "Starts at"), tr("Kết thúc lúc", "Ends at")), if (end) 1 else 0, "song-time-kind-$index") { i ->
                // Đổi cách tính thì bài vẫn ở đúng chỗ đang phát, chỉ đổi giờ được giữ.
                if (index == 0) {
                    if (i == 1 && !end) put(p.copy(timing = Part.END), endMin / 60, endMin % 60)
                    if (i == 0 && end) put(p.copy(timing = Part.START), startMin / 60, startMin % 60)
                } else if (ext != null) {
                    if (i == 1 && !end) put(p.copy(timing = Part.END, sec = maxOf(endMin * 60, Timeline.earliestSec(bell, ext, durOf, today, 1, Part.END)).coerceAtMost(86_340)))
                    if (i == 0 && end) put(p.copy(timing = Part.START, sec = maxOf(startMin * 60, Timeline.earliestSec(bell, ext, durOf, today, 1, Part.START))))
                }
            }
            Spacer(Modifier.weight(1f))
            val at = if (index == 0) bell.hour * 60 + bell.minute else if (p.timing == Part.AFTER) startMin else p.sec / 60
            // Bài 1 bắt đầu đúng giờ to ở trên nên giờ ở đây in mờ, không sửa hai chỗ.
            if (index == 0 && !end) Text(vn.chuongthien.app.Hours.hm(startMin), Modifier.testTag("part-time-$index"), color = pal.ink3, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            else TimeField(at / 60, at % 60, { h, m ->
                if (index == 0) put(p, h, m) else put(p.copy(timing = if (end) Part.END else Part.START, sec = (h * 60 + m) * 60))
            }, fontSize = 22.sp, width = 108.dp, boxed = true, message = msg, tag = "part-time-$index")
        }
        TimeMsgLine(msg.value)
        val empty = p.items.isEmpty() || p.items.any { it.isEmpty() }
        if ((index == 1 || end) && !empty && segs.isNotEmpty() && timeline.overlapPart == null) Muted(
            tr("Phát %s đến %s", "Plays %s to %s").format(Timeline.clock(segs.first().startMs, seconds = false), Timeline.clock(segs.last().let { it.startMs + it.durMs }, seconds = false)), size = 13)
    }
}

/** Chữ đậm có mũi tên xuống: bấm thì sổ các lựa chọn. */
@Composable
private fun TextPick(options: List<String>, selected: Int, tag: String, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.DropdownList) { open = true }.testTag(tag).heightIn(min = 44.dp).padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(options[selected], color = pal.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Icon(Ico.Down, null, Modifier.padding(start = 4.dp).size(17.dp), tint = pal.title)
        }
        DropdownMenu(open, { open = false }, containerColor = pal.surface) {
            options.forEachIndexed { i, t ->
                DropdownMenuItem(text = { Text(t, fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal) }, onClick = { open = false; onPick(i) },
                    trailingIcon = if (i == selected) ({ Icon(Ico.Check, null, Modifier.size(18.dp), tint = pal.primary) }) else null, modifier = Modifier.testTag("$tag-$i"))
            }
        }
    }
}

/** Hàng bài: tên bên trái, độ dài sát phải; tên dài thì xuống dòng. Nhiều bài thì ghi bài đầu đến bài cuối và bài của hôm nay. */
@Composable
private fun SongLine(p: Part, ringtones: List<Ringtone>, today: Long, durOf: (Long) -> Long, courseDay: Int?, onList: () -> Unit, onPick: (Long) -> Unit) {
    val names = ringtones.associate { it.id to it.label }
    val label = { item: List<Long> -> item.joinToString(" + ") { names[it] ?: "?" } }
    val multi = p.rotate || p.byDay
    val empty = p.items.isEmpty() || p.items.any { it.isEmpty() }
    var open by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { if (multi) onList() else open = true }.testTag("song-pick").heightIn(min = 52.dp).padding(end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ico.Music, null, Modifier.size(19.dp), tint = pal.primary)
            Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                if (empty) Text(tr("Chọn bài", "Choose a sound"), color = pal.ink2, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                else Text(if (multi && p.items.size > 1) dayRange(label(p.items.first()), label(p.items.last())) else label(p.items[0]), color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                if (multi) Muted(when {
                    empty || p.items.size == 1 -> tr("Chạm để chọn bài cho từng ngày", "Tap to choose a sound for each day")
                    p.byDay && courseDay != null -> tr("Ngày %d: %s", "Day %d: %s").format(courseDay, label(p.items[p.itemFor(today, courseDay)]))
                    p.byDay -> tr("%d bài theo ngày khóa", "%d sounds by course day").format(p.items.size)
                    else -> tr("Hôm nay: bài %d trong %d bài", "Today: sound %d of %d").format(p.itemOn(today) + 1, p.items.size)
                }, size = 12)
            }
            if (!multi && !empty) Muted(Timeline.length(p.items[0].sumOf(durOf)), Modifier.padding(end = 6.dp), size = 14)
            Icon(if (multi) Ico.Next else Ico.Down, null, Modifier.size(17.dp), tint = pal.title)
        }
        ToneMenu(open, { open = false }, ringtones, p.items.firstOrNull()?.firstOrNull()) { open = false; onPick(it) }
    }
}

/** Một nhóm nhạc để chọn: bài đã có dòng trong máy ([PickTone.id]), hoặc bài trên đám mây (chỉ Bell Remote, [PickTone.item]). */
internal class PickTone(val id: Long?, val label: String, val ms: Long, val key: String?, val item: Library.Item? = null)
internal class ToneGroup(val id: String, val tones: List<PickTone>) { val name get() = Library.groupName(id) }

/**
 * Các nhóm nhạc chọn được: Chuông, bốn nhóm kho, Tự thêm. App chuông: bài kho chưa tải về thì không hiện (trừ [selected]).
 * Bell Remote: đủ mọi bài trên đám mây; chọn bài chưa có trên máy chuông thì máy chuông tự tải khi nhận gói.
 */
@Composable
internal fun rememberToneGroups(ringtones: List<Ringtone>, selected: Long?): List<ToneGroup> {
    val ctx = LocalContext.current
    val remote = vn.chuongthien.app.BuildConfig.REMOTE
    var cloud by remember { mutableStateOf<List<Library.Group>>(emptyList()) }
    if (remote) MainEffect(Unit) { cloud = Library.load(ctx).groups }
    return remember(ringtones, selected, cloud) {
        val shown = if (remote) ringtones else ringtones.filter { it.id == selected || Library.downloaded(ctx, it) }
        val keys = shown.mapNotNull { it.remoteKey }.toSet()
        val extra = cloud.associate { g -> g.id to g.items.filter { i -> i.key !in keys && i.was.none { it in keys } } }
        (Library.order() + shown.map { Library.groupOf(it) } + extra.keys).distinct().mapNotNull { gid ->
            val rs = shown.filter { Library.groupOf(it) == gid }.let { if (it.any { r -> r.remoteKey != null }) it.sortedWith(compareBy({ r -> r.remoteKey?.let(Library::known)?.order ?: Int.MAX_VALUE }, { r -> r.remoteKey })) else it }
                .map { PickTone(it.id, it.label, it.durationMs, it.remoteKey) }
            (rs + extra[gid].orEmpty().map { PickTone(null, it.title, it.durationMs, it.key, it) }).takeIf { it.isNotEmpty() }?.let { ToneGroup(gid, it) }
        }
    }
}

/** Dòng "Còn n bài chưa tải · Tải thêm" (B11, Mẫu 52.3); null: đủ bài, hoặc là Bell Remote. */
@Composable
internal fun rememberNotHere(ringtones: List<Ringtone>): Int {
    val ctx = LocalContext.current
    var n by remember { mutableIntStateOf(0) }
    if (!vn.chuongthien.app.BuildConfig.REMOTE) MainEffect(ringtones) { n = Library.notHere(ctx) }
    return n
}

/** Danh sách mỗi ngày một bài (Mẫu 70.4, 71.3), và chọn bài cho một ngày (Mẫu 69.4). Thay cho bảng Sửa chuông khi đang mở. */
@Composable
internal fun DaySongs(p: Part, ringtones: List<Ringtone>, durOf: (Long) -> Long, today: Long, courseDay: Int?, onChange: (Part) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val names = ringtones.associate { it.id to it.label }
    val label = { item: List<Long> -> if (item.isEmpty()) tr("Chọn bài", "Choose a sound") else item.joinToString(" + ") { names[it] ?: "?" } }
    val items = p.items.ifEmpty { listOf(emptyList()) }
    val now = if (p.byDay && courseDay == null) -1 else p.itemFor(today, courseDay)
    var day by remember { mutableIntStateOf(-1) }
    fun setItem(i: Int, l: List<Long>) = onChange(p.copy(items = items.toMutableList().also { it[i] = l }))
    if (day in items.indices) {
        DaySong(items[day], tr("Ngày %d", "Day %d").format(day + 1), ringtones, names, durOf, canToday = !p.byDay && day != now,
            onToday = { onChange(p.copy(items = items).choose(day)); day = -1 }, onChange = { setItem(day, it) }, onClose = { day = -1 })
        return
    }
    androidx.activity.compose.BackHandler { onClose() }
    SheetPage(tr("Mỗi ngày một bài", "One sound per day"), onClose, back = true, footer = { PrimaryButton(tr("Xong", "Done"), onClose) }) {
        // Lấy cả nhóm của kho một lượt: Ngày 1 bài 1, Ngày 2 bài 2…
        val groups = rememberToneGroups(ringtones, null).map { g -> ToneGroup(g.id, g.tones.filter { it.key != null }) }.filter { it.tones.size > 1 }
        if (groups.isNotEmpty()) {
            Muted(tr("Lấy cả nhóm", "Use a whole group"), Modifier.padding(horizontal = 6.dp), size = 13)
            groups.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { g ->
                        val on = g.tones.map { it.id } == items.map { it.singleOrNull() }
                        val shape = RoundedCornerShape(18.dp)
                        Column(Modifier.weight(1f).fillMaxHeight().clip(shape).background(if (on) pal.chip else pal.surface2).then(if (on) Modifier.border(1.dp, pal.gold, shape) else Modifier)
                            .clickable(role = Role.Button) {
                                scope.launch(UiMain) {
                                    val ids = g.tones.map { t -> t.id ?: Library.ensureRemoteEntry(ctx, t.item!!) }
                                    onChange(p.copy(items = ids.map { listOf(it) }, idx = 0, played = -1))
                                }
                            }.semantics { selected = on }.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 9.dp), verticalArrangement = Arrangement.Center) {
                            Text(g.name, color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Muted(tr("%d bài", "%d sounds").format(g.tones.size), size = 12)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        SettingGroup(null) {
            items.forEachIndexed { i, item ->
                if (i > 0) HorizontalDivider(color = pal.line)
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { day = i }.testTag("day-song-$i").heightIn(min = 54.dp).padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Ngày %d", "Day %d").format(i + 1), Modifier.widthIn(min = 56.dp), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(label(item), Modifier.weight(1f).padding(horizontal = 4.dp), color = if (item.isEmpty()) pal.ink2 else pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (i == now) Badge(tr("Hôm nay", "Today"))
                    if (items.size > 1) IconBtn(Ico.X, tr("Bỏ ngày %d", "Remove day %d").format(i + 1), {
                        val left = items.filterIndexed { k, _ -> k != i }
                        onChange(p.copy(items = left, idx = (if (i < p.idx) p.idx - 1 else p.idx).coerceIn(0, left.size - 1)))
                    }, tint = pal.ink2, size = 17.dp) else Spacer(Modifier.width(10.dp))
                }
            }
            HorizontalDivider(color = pal.line)
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onChange(p.copy(items = items + listOf(items.last()))); day = items.size }.heightIn(min = 54.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ico.Plus, null, Modifier.size(18.dp), tint = pal.title)
                Text(tr("Thêm Ngày %d", "Add Day %d").format(items.size + 1), Modifier.padding(start = 12.dp), color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Muted(if (p.byDay) tr("Phát theo ngày của khóa: Ngày 1 của khóa phát bài Ngày 1.", "Follows the course: Day 1 of the course plays Day 1.")
            else tr("Hết danh sách thì quay lại Ngày 1. Hôm nào chuông không kêu thì hôm sau vẫn phát bài đó.", "At the end it goes back to Day 1. If the bell does not ring one day, the next day plays that sound."), Modifier.padding(horizontal = 6.dp), size = 13)
        MissingTones(ringtones)
    }
}

/** Dòng cuối danh sách nhạc: còn bài chưa tải về máy (B11). */
@Composable
private fun MissingTones(ringtones: List<Ringtone>) {
    val n = rememberNotHere(ringtones)
    val go = LocalOpenSounds.current
    if (n > 0 && go != null) StatusLine(tr("Còn %d bài chưa tải", "%d songs not downloaded").format(n), tr("Tải thêm", "Get more"), Modifier.padding(horizontal = 6.dp), onClick = go)
}

/** Bài của một ngày: một hay nhiều bài phát nối tiếp. [item] rỗng là chưa chọn. */
@Composable
private fun DaySong(item: List<Long>, title: String, ringtones: List<Ringtone>, names: Map<Long, String>, durOf: (Long) -> Long, canToday: Boolean, onToday: () -> Unit, onChange: (List<Long>) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    /** Đang chọn bài thứ mấy trong ngày; bằng [item].size là thêm bài nối tiếp. */
    var slot by remember { mutableIntStateOf(0) }
    val cur = item.getOrNull(slot)
    val groups = rememberToneGroups(ringtones, cur)
    var open by remember(slot) { mutableStateOf(cur?.let { c -> ringtones.firstOrNull { it.id == c }?.let { Library.groupOf(it) } } ?: Library.BELLS) }
    androidx.activity.compose.BackHandler { onClose() }
    SheetPage(title, onClose, back = true) {
        SettingGroup(null) {
            if (canToday) {
                SettingRow(Ico.Play, tr("Phát bài này hôm nay", "Play this today"), sub = tr("Các ngày sau đi tiếp từ đây", "The following days continue from here"), onClick = onToday)
                HorizontalDivider(color = pal.line)
            }
            SettingRow(Ico.Plus, tr("Thêm bài nối tiếp", "Add a following sound"), sub = tr("Trong ngày này phát các bài liền nhau", "Sounds play one after another on this day"), onClick = { slot = item.size })
        }
        if (item.size > 1 || slot > 0) SettingGroup(tr("Thứ tự phát trong ngày", "Playing order")) {
            item.forEachIndexed { k, id ->
                if (k > 0) HorizontalDivider(color = pal.line)
                Row(Modifier.fillMaxWidth().background(if (k == slot) pal.chip else pal.surface).clickable(role = Role.Button) { slot = k }.semantics { selected = k == slot }.heightIn(min = 50.dp).padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${k + 1}. ${names[id] ?: "?"}", Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Muted(Timeline.length(durOf(id)), size = 13)
                    if (item.size > 1) IconBtn(Ico.X, tr("Bỏ bài %s", "Remove %s").format(names[id].orEmpty()), { onChange(item.filterIndexed { i, _ -> i != k }); slot = 0 }, tint = pal.ink2, size = 17.dp)
                    else Spacer(Modifier.width(10.dp))
                }
            }
        }
        Muted(if (slot >= item.size && item.isNotEmpty()) tr("Chọn bài phát tiếp theo", "Choose the next sound") else tr("Chọn bài", "Choose a sound"), Modifier.padding(horizontal = 6.dp), size = 13)
        SettingGroup(null) {
            groups.forEachIndexed { gi, g ->
                if (gi > 0) HorizontalDivider(color = pal.line)
                val on = open == g.id
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = if (on) "" else g.id }.testTag("tone-group-${g.id}").heightIn(min = 54.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(g.name, Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Muted(tr("%d bài", "%d sounds").format(g.tones.size), size = 13)
                    Icon(Ico.Down, null, Modifier.padding(start = 8.dp).size(17.dp).rotate(if (on) 180f else 0f), tint = pal.title)
                }
                if (on) g.tones.forEach { t ->
                    HorizontalDivider(color = pal.line)
                    val mine = t.id != null && t.id == cur
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        scope.launch(UiMain) {
                            val id = t.id ?: Library.ensureRemoteEntry(ctx, t.item!!)
                            val single = item.size <= 1 && slot == 0
                            onChange(if (slot < item.size) item.toMutableList().also { it[slot] = id } else item + id)
                            if (single) onClose() else slot = minOf(slot, item.size)
                        }
                    }.semantics { selected = mine }.heightIn(min = 50.dp).padding(start = 28.dp, end = 16.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(t.label, Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = if (mine) FontWeight.Bold else FontWeight.Medium)
                        Muted(Timeline.length(t.ms) + if (t.id == null) " · Cloud" else "", size = 13)
                        if (mine) Icon(Ico.Check, null, Modifier.padding(start = 8.dp).size(18.dp), tint = pal.primary)
                    }
                }
            }
        }
        MissingTones(ringtones)
    }
}
