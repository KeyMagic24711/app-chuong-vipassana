@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Timeline
import java.time.LocalDate

/** Thẻ giờ của màn sửa chuông: nhãn ngày, giờ lớn (chạm để gõ), nút Phát thử. */
@Composable
private fun TimeCard(label: String, text: String, focus: Boolean, onTap: () -> Unit, play: (@Composable () -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Tok.surface2).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (label.isNotEmpty()) Text(label, fontSize = 12.5.sp, color = Tok.ink2)
        val gold = Tok.gold
        Row(
            Modifier.clickable(onClick = onTap).then(
                if (focus) Modifier.drawBehind { drawRect(gold, topLeft = Offset(0f, size.height - 3.dp.toPx()), size = Size(size.width, 3.dp.toPx())) }
                else Modifier
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, fontSize = 60.sp, color = Tok.title, letterSpacing = 1.sp)
            if (focus) Box(Modifier.padding(start = 3.dp).size(3.dp, 52.dp).background(Tok.gold))
        }
        play?.invoke()
    }
}

/** Bàn phím số để gõ giờ chuông (màn Thêm chuông). */
@Composable
private fun KeyPad(onKey: (String) -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "Xong")
    Column(
        Modifier.fillMaxWidth().background(Tok.surface2).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 22.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider(color = Tok.line)
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    val done = k == "Xong"
                    Box(
                        Modifier.weight(1f).clip(R12).background(if (done) Tok.primary else Tok.bg).clickable { onKey(k) }.padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(k, fontSize = if (done) 16.sp else 22.sp, color = if (done) Tok.onPrimary else Tok.ink) }
                }
            }
        }
    }
}

/** Gõ số giờ: trả về chữ hiện ("05:2") hoặc null nếu phím không hợp lệ. */
private fun typeKey(cur: String, k: String): String? = when {
    k == "⌫" -> cur.dropLast(1)
    cur.length >= 4 -> null
    cur.isEmpty() && k.toInt() > 2 -> "0$k"
    cur.length == 1 && cur[0] == '2' && k.toInt() > 3 -> null
    cur.length == 2 && k.toInt() > 5 -> null
    else -> cur + k
}

private fun showTyped(d: String): String = when {
    d.length <= 1 -> d
    d.length == 2 -> "$d:"
    else -> d.substring(0, 2) + ":" + d.substring(2)
}

/** Chọn nhạc chuông: ô bấm, mở bảng danh sách nhạc kèm thời lượng. */
@Composable
fun RingtonePicker(ringtones: List<Ringtone>, selected: Long, label: String? = null, onPick: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    InputBox(onClick = { open = true }) {
        Text(
            label ?: ringtones.firstOrNull { it.id == selected }?.let { "${it.name} · ${Timeline.length(it.durationMs)}" } ?: "Chọn nhạc chuông",
            Modifier.weight(1f), fontSize = 15.sp, color = Tok.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Icon(Ic.Chev, null, Modifier.size(18.dp), tint = Tok.ink3)
    }
    if (open) MSheet({ open = false }) {
        H3("Nhạc chuông")
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ringtones.forEach { r ->
                OptRow(r.name, Timeline.length(r.durationMs), r.id == selected) { onPick(r.id); open = false }
            }
        }
    }
}

@Composable
fun EditBellScreen(target: EditTarget, onDone: () -> Unit, onDuplicate: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val ringing by RingService.state.collectAsState()
    val saver = rememberBellSaver()
    val date = target.date?.let { LocalDate.ofEpochDay(it) }

    var loaded by remember(target) { mutableStateOf(false) }
    var hour by remember(target) { mutableIntStateOf(4) }
    var minute by remember(target) { mutableIntStateOf(0) }
    var name by remember(target) { mutableStateOf("") }
    var ringtoneId by remember(target) { mutableLongStateOf(0L) }
    var enabled by remember(target) { mutableStateOf(true) }
    var original by remember(target) { mutableStateOf<Bell?>(null) }
    var programId by remember(target) { mutableLongStateOf(target.programId) }
    var day by remember(target) { mutableIntStateOf(target.day) }
    var ext by remember(target) { mutableStateOf<Ext?>(null) }
    /** Chuông lúc mới mở màn, để biết có sửa gì chưa lưu */
    var base by remember(target) { mutableStateOf<Bell?>(null) }
    /** Dòng nhỏ trên thẻ giờ: "Ngày 3 · Khóa 10 ngày" */
    var dayLabel by remember(target) { mutableStateOf("") }
    var quickNote by remember(target) { mutableStateOf<String?>(null) }
    /** Đang gõ giờ bằng bàn phím số: các số đã gõ */
    var typing by remember(target) { mutableStateOf<String?>(null) }

    LaunchedEffect(target) {
        val src = when {
            target.bellId > 0 -> db.bells().get(target.bellId)
            target.copyOf > 0 -> db.bells().get(target.copyOf)
            else -> null
        }
        if (src != null) {
            var h = src.hour
            var m = src.minute
            if (target.copyOf > 0) {
                val t = (h * 60 + m + 30) % (24 * 60)
                h = t / 60; m = t % 60
            }
            hour = h; minute = m; name = src.name; ringtoneId = src.ringtoneId; enabled = src.enabled
            programId = src.programId; day = src.day
            ext = Ext.parse(src.parts)
            if (target.bellId > 0) original = src
        } else {
            ringtoneId = db.ringtones().all().firstOrNull()?.id ?: 0L
            typing = ""
        }
        val prog = db.programs().get(programId)
        val run = prog?.runOf?.let { o -> db.runs().all().firstOrNull { it.copyId == prog.id } }
        dayLabel = when {
            prog == null -> ""
            run != null -> "Ngày ${prog.num(day)} · ${run.name}"
            prog.isCourse -> "Ngày ${prog.num(day)} · ${prog.name}"
            prog.forDay != null -> "${weekday(LocalDate.ofEpochDay(prog.forDay))} ${vn.chuongthien.app.data.Courses.dm(prog.forDay)}"
            else -> prog.name
        }
        // Sửa nhanh khi khóa đang chạy (mockup 20b): chỉ đổi cho hôm đó, chương trình gốc giữ nguyên
        if (prog?.runOf != null && vn.chuongthien.app.data.Prefs(ctx).quickEdit) {
            val d = date ?: LocalDate.now()
            val orig = db.programs().get(prog.runOf)?.name ?: run?.name.orEmpty()
            val whenText = if (d == LocalDate.now()) "hôm nay" else "ngày ${vn.chuongthien.app.data.Courses.dm(d.toEpochDay())}"
            quickNote = "Chỉ đổi cho $whenText, Ngày ${prog.num(day)} (${weekday(d)} ${vn.chuongthien.app.data.Courses.dm(d.toEpochDay())}). Chương trình gốc $orig giữ nguyên."
        }
        base = Bell(
            id = original?.id ?: 0, hour = hour, minute = minute, name = name.trim(), ringtoneId = ringtoneId,
            enabled = enabled, programId = programId, day = day, parts = ext?.toJson(),
        )
        loaded = true
    }

    var askDelete by remember { mutableStateOf(false) }
    var extOpen by remember(target) { mutableStateOf(false) }
    LaunchedEffect(loaded) { if (loaded && ext != null) extOpen = true }

    DisposableEffect(Unit) {
        onDispose { if (RingService.state.value?.preview == true) RingService.stop(ctx) }
    }

    val title = when {
        target.bellId > 0 -> "Sửa chuông"
        target.copyOf > 0 -> "Nhân bản chuông"
        else -> "Thêm chuông"
    }
    val durOf: (Long) -> Long = { id -> ringtones.firstOrNull { it.id == id }?.durationMs ?: 0L }
    val today = (date ?: LocalDate.now()).toEpochDay()
    val hhmm = "%02d:%02d".format(hour, minute)
    val draft = Bell(
        id = original?.id ?: 0, hour = hour, minute = minute, name = name.trim(), ringtoneId = ringtoneId,
        enabled = enabled, programId = programId, day = day, parts = ext?.toJson(),
    )
    val timeline = remember(draft, ringtones) { Timeline.of(draft, ext, durOf, today) }
    val overlapAny = remember(draft, ringtones) { ext?.let { Timeline.of(draft, it, durOf, today, conservative = true).overlapPart } }
    val emptyPart = ext?.parts?.any { p -> p.items.isEmpty() || p.items.any { it.isEmpty() } } == true
    val canSave = overlapAny == null && !emptyPart

    /** Gõ xong giờ: nhận giờ nếu đủ số, rồi ẩn bàn phím. */
    fun finishTyping() {
        val d = typing ?: return
        if (d.length >= 3) {
            val digits = d.padEnd(4, '0')
            hour = digits.substring(0, 2).toInt().coerceIn(0, 23)
            minute = digits.substring(2, 4).toInt().coerceIn(0, 59)
        }
        typing = null
    }

    val save: (() -> Unit) -> Unit = save@{ done ->
        finishTyping()
        if (!canSave) return@save
        val first = ext?.parts?.firstOrNull()?.items?.firstOrNull()?.firstOrNull()
        val nm = name.trim().ifEmpty { "Chuông %02d:%02d".format(hour, minute) }
        val b = draft.copy(ringtoneId = first ?: ringtoneId, name = nm)
        saver.launch(original, b, date, done)
    }
    RegisterUnsaved(dirty = { loaded && base != null && base != draft }, save = save)

    Scaffold(
        containerColor = Tok.bg,
        topBar = {
            TopBar(title, onBack = onDone) {
                PBtn("Lưu", { save(onDone) }, Modifier.padding(end = 8.dp), size = 1, enabled = canSave)
            }
        },
        bottomBar = { if (typing != null) KeyPad { k -> if (k == "Xong") finishTyping() else typeKey(typing!!, k)?.let { typing = it } } },
    ) { pad ->
        if (!loaded) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val previewing = ringing?.preview == true
            quickNote?.let { InfoCard(it) }
            TimeCard(
                label = dayLabel,
                text = typing?.let { showTyped(it) } ?: hhmm,
                focus = typing != null,
                onTap = { typing = "" },
                play = {
                    PBtn(
                        if (previewing) "Dừng phát thử" else "Phát thử chuông này",
                        {
                            if (previewing) RingService.stop(ctx)
                            else RingService.preview(ctx, timeline.segs.map { it.ringtoneId }.ifEmpty { listOf(ringtoneId) })
                        },
                        kind = BK.OUT, size = 1, icon = if (previewing) Ic.Stop else Ic.Play,
                    )
                    if (previewing) Mut("Đang phát ${ringing?.track.orEmpty()} qua ${ringing?.output}", size = 12.5f)
                },
            )

            MField("Tên chuông") {
                MText(name, { name = it }, placeholder = "Để trống: Chuông $hhmm")
            }

            if (ext == null || ext?.mode == Ext.ONE) MField("Nhạc chuông") {
                RingtonePicker(ringtones, ringtoneId) { id ->
                    ringtoneId = id
                    ext = ext?.let { e -> e.copy(parts = listOf(e.parts.first().copy(items = listOf(listOf(id))))) }
                }
            }

            ExtEditor(
                open = extOpen, onToggleOpen = { extOpen = !extOpen },
                ext = ext, ringtoneId = ringtoneId, ringtones = ringtones, today = today,
                timeline = timeline, overlapPart = overlapAny, onChange = { ext = it },
            )
            if (emptyPart) Text("Có phần hoặc ngày chưa chọn bài nào.", fontSize = 13.5.sp, color = Tok.danger)

            if (original != null) PBtn("Xóa chuông", { askDelete = true }, Modifier.fillMaxWidth(), kind = BK.DOUT)
        }
    }

    if (askDelete) {
        val b = original
        DeleteBellDialog(b ?: draft, onDismiss = { askDelete = false }) {
            askDelete = false
            if (b != null) saver.launch(b, null, date, onDone)
        }
    }
    BellSaverDialogs(saver)
}

/** Cài đặt mở rộng: thu gọn thì là một ô "Mở ▾"; mở ra có kiểu nhạc chuông và các phần phát theo thứ tự. */
@Composable
fun ExtEditor(
    open: Boolean,
    onToggleOpen: () -> Unit,
    ext: Ext?,
    ringtoneId: Long,
    ringtones: List<Ringtone>,
    today: Long,
    timeline: Timeline.Result,
    overlapPart: Int?,
    onChange: (Ext?) -> Unit,
) {
    val names = ringtones.associate { it.id to it.name }
    val durOf: (Long) -> Long = { id -> ringtones.firstOrNull { it.id == id }?.durationMs ?: 0L }
    var timeFor by remember { mutableStateOf<Pair<Int, Int>?>(null) } // phần, kiểu
    var chooseFor by remember { mutableStateOf<Int?>(null) }

    if (!open) {
        InputBox(onClick = onToggleOpen) {
            Text("Cài đặt mở rộng", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Tok.ink)
            Text("Mở ▾", fontSize = 13.sp, color = Tok.ink2)
        }
    } else MCard(gap = 10.dp) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggleOpen), verticalAlignment = Alignment.CenterVertically) {
            Text("Cài đặt mở rộng", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Tok.ink)
            Text("Thu gọn ▴", fontSize = 13.sp, color = Tok.ink2)
        }
        Sec("Kiểu nhạc chuông")
        val mode = ext?.mode ?: Ext.ONE
        listOf(Ext.ONE to "1 bài", Ext.COMBO to "Kết hợp nhạc chuông", Ext.ROTATE to "Nhạc chuông đổi theo ngày").forEach { (m, head) ->
            OptRow(head, "", mode == m) {
                if (mode != m) {
                    val base = ext?.parts?.firstOrNull()?.items?.firstOrNull()?.firstOrNull() ?: ringtoneId
                    onChange(
                        when (m) {
                            Ext.ONE -> null
                            Ext.COMBO -> Ext(Ext.COMBO, listOf(Part(listOf(listOf(base)))))
                            else -> Ext(Ext.ROTATE, listOf(Part(listOf(listOf(base)), rotate = true)))
                        }
                    )
                }
            }
        }

        if (ext == null || ext.mode == Ext.ONE) {
            val end = ext?.parts?.firstOrNull()?.timing == Part.END
            Sec("Giờ phát")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MChip("Phát lúc giờ chuông", !end, { onChange(null) }, Modifier.weight(1f))
                MChip("Kết thúc lúc giờ chuông", end, {
                    onChange(Ext(Ext.ONE, listOf(Part(listOf(listOf(ringtoneId)), timing = Part.END))))
                }, Modifier.weight(1f))
            }
        } else {
            Sec(if (ext.mode == Ext.ROTATE) "Danh sách nhạc" else "Các phần, phát theo thứ tự")
            ext.parts.forEachIndexed { pi, p ->
                PartCard(
                    pi = pi, p = p, single = ext.mode == Ext.ROTATE, names = names, ringtones = ringtones, durOf = durOf,
                    today = today, overlap = overlapPart == pi, timeline = timeline,
                    onChange = { np -> onChange(ext.copy(parts = ext.parts.toMutableList().also { it[pi] = np })) },
                    onRemove = if (ext.parts.size > 1) ({ onChange(ext.copy(parts = ext.parts.filterIndexed { i, _ -> i != pi })) }) else null,
                    onTiming = { kind -> timeFor = pi to kind },
                    onChooseToday = { chooseFor = pi },
                )
            }
            if (ext.mode == Ext.COMBO) {
                var addOpen by remember { mutableStateOf(false) }
                Box {
                    PBtn("+ Thêm phần", { addOpen = true }, Modifier.fillMaxWidth(), kind = BK.OUT)
                    DropdownMenu(expanded = addOpen, onDismissRequest = { addOpen = false }, containerColor = Tok.bg) {
                        DropdownMenuItem(text = { Text("Một bài") }, onClick = {
                            addOpen = false
                            onChange(ext.copy(parts = ext.parts + Part(listOf(listOf(ringtoneId)), timing = Part.AFTER)))
                        })
                        DropdownMenuItem(text = { Text("Đổi theo ngày") }, onClick = {
                            addOpen = false
                            onChange(ext.copy(parts = ext.parts + Part(listOf(listOf(ringtoneId)), rotate = true, timing = Part.AFTER)))
                        })
                    }
                }
            }
        }
    }

    val tf = timeFor
    val tp = tf?.let { ext?.parts?.getOrNull(it.first) }
    if (tf != null && tp != null && ext != null) {
        val (pi, kind) = tf
        val st = rememberTimePickerState(initialHour = tp.sec / 3600, initialMinute = tp.sec / 60 % 60, is24Hour = true)
        MDialog(
            onDismiss = { timeFor = null },
            title = if (kind == Part.END) "Phần ${pi + 1} kết thúc lúc" else "Phần ${pi + 1} phát lúc",
            buttons = {
                PBtn("Hủy", { timeFor = null }, kind = BK.GHOST)
                PBtn("Chọn", {
                    val np = tp.copy(timing = kind, sec = st.hour * 3600 + st.minute * 60)
                    onChange(ext.copy(parts = ext.parts.toMutableList().also { it[pi] = np }))
                    timeFor = null
                })
            },
        ) { TimeInput(state = st) }
    }

    val cf = chooseFor
    val cp = cf?.let { ext?.parts?.getOrNull(it) }
    if (cf != null && cp != null && ext != null) {
        MDialog(
            onDismiss = { chooseFor = null },
            title = "Đổi mục hôm nay",
            buttons = { PBtn("Đóng", { chooseFor = null }, kind = BK.GHOST) },
        ) {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cp.items.forEachIndexed { i, item ->
                    OptRow("Ngày ${i + 1}", item.joinToString(" + ") { names[it] ?: "?" }, cp.itemOn(today) == i) {
                        onChange(ext.copy(parts = ext.parts.toMutableList().also { it[cf] = cp.choose(i) }))
                        chooseFor = null
                    }
                }
            }
        }
    }
}

/** Một phần của Cài đặt mở rộng (.part): nhãn Phần N và kiểu, nút xóa, bài, kiểu giờ và giờ. */
@Composable
private fun PartCard(
    pi: Int,
    p: Part,
    single: Boolean,
    names: Map<Long, String>,
    ringtones: List<Ringtone>,
    durOf: (Long) -> Long,
    today: Long,
    overlap: Boolean,
    timeline: Timeline.Result,
    onChange: (Part) -> Unit,
    onRemove: (() -> Unit)?,
    onTiming: (Int) -> Unit,
    onChooseToday: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clip(R12).background(Tok.bg).border(1.dp, if (overlap) Tok.danger else Tok.line, R12).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!single) MBadge("Phần ${pi + 1}")
            MBadge(if (p.rotate) "Đổi theo ngày" else "Một bài")
            Spacer(Modifier.weight(1f))
            if (onRemove != null) Icon(Ic.Trash, "Xóa phần ${pi + 1}", Modifier.size(17.dp).clickable(onClick = onRemove), tint = Tok.danger)
        }
        if (!p.rotate) {
            ItemRow(null, p.items.firstOrNull().orEmpty(), names, ringtones, durOf,
                onChange = { onChange(p.copy(items = listOf(it))) }, onRemove = null)
        } else {
            p.items.forEachIndexed { i, item ->
                ItemRow("Ngày ${i + 1}", item, names, ringtones, durOf,
                    onChange = { new -> onChange(p.copy(items = p.items.toMutableList().also { it[i] = new })) },
                    onRemove = if (p.items.size > 1) ({
                        val items = p.items.filterIndexed { k, _ -> k != i }
                        onChange(p.copy(items = items, idx = p.idx.coerceAtMost(items.size - 1)))
                    }) else null)
            }
            PBtn("+ Thêm ngày", { onChange(p.copy(items = p.items + listOf(p.items.lastOrNull().orEmpty()))) }, kind = BK.TONAL, size = 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Hôm nay phát Ngày ${p.itemOn(today) + 1} / ${p.items.size}", Modifier.weight(1f), fontSize = 13.5.sp, color = Tok.ink)
                PBtn("Đổi", onChooseToday, kind = BK.GHOST, size = 2)
            }
        }
        // Kiểu giờ (menu) và giờ
        var timingOpen by remember { mutableStateOf(false) }
        val seg = timeline.segs.firstOrNull { it.part == pi }
        val shown = when {
            p.timing == Part.END && pi == 0 -> null
            p.timing == Part.START || p.timing == Part.END -> Timeline.clock(p.sec * 1000L, seconds = false)
            else -> seg?.let { Timeline.clock(it.startMs, seconds = false) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                InputBox(onClick = { timingOpen = true }) {
                    Text(timingMode(pi, p) + " ▾", fontSize = 14.sp, color = Tok.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(expanded = timingOpen, onDismissRequest = { timingOpen = false }, containerColor = Tok.bg) {
                    if (pi == 0) {
                        DropdownMenuItem(text = { Text("Phát lúc giờ chuông") }, onClick = { timingOpen = false; onChange(p.copy(timing = Part.START)) })
                        DropdownMenuItem(text = { Text("Kết thúc lúc giờ chuông") }, onClick = { timingOpen = false; onChange(p.copy(timing = Part.END)) })
                    } else {
                        DropdownMenuItem(text = { Text("Nối ngay sau phần trước") }, onClick = { timingOpen = false; onChange(p.copy(timing = Part.AFTER)) })
                        DropdownMenuItem(text = { Text("Phát lúc…") }, onClick = { timingOpen = false; onTiming(Part.START) })
                        DropdownMenuItem(text = { Text("Kết thúc lúc…") }, onClick = { timingOpen = false; onTiming(Part.END) })
                    }
                }
            }
            InputBox(
                onClick = if (pi > 0 && p.timing != Part.AFTER) ({ onTiming(p.timing) }) else null,
                error = overlap, modifier = Modifier.width(90.dp),
            ) {
                Text(
                    shown ?: (seg?.let { Timeline.clock(it.startMs + durOf(it.ringtoneId), seconds = false) } ?: "--:--"),
                    Modifier.fillMaxWidth(), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = if (overlap) Tok.danger else Tok.title, textAlign = TextAlign.Center,
                )
            }
        }
        if (overlap) Text("Phần ${pi + 1} chồng giờ với phần trước. Sửa giờ rồi mới lưu được.", fontSize = 13.sp, color = Tok.danger)
    }
}

private fun timingMode(pi: Int, p: Part): String = when {
    pi == 0 && p.timing == Part.END -> "Kết thúc lúc"
    pi == 0 -> "Phát lúc"
    p.timing == Part.START -> "Phát lúc"
    p.timing == Part.END -> "Kết thúc lúc"
    else -> "Nối sau phần trước"
}

/** Một mục: một hay nhiều bài phát nối tiếp. */
@Composable
private fun ItemRow(
    label: String?,
    item: List<Long>,
    names: Map<Long, String>,
    ringtones: List<Ringtone>,
    durOf: (Long) -> Long,
    onChange: (List<Long>) -> Unit,
    onRemove: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null || item.size > 1) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (label?.let { "$it · " } ?: "") + "${item.size} bài · ${Timeline.length(item.sumOf(durOf))}",
                Modifier.weight(1f), fontSize = 12.5.sp, color = Tok.ink2,
            )
            if (onRemove != null) PBtn("Xóa ngày", onRemove, kind = BK.GHOST, size = 2)
        }
        item.forEachIndexed { k, id ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    RingtonePicker(ringtones, id) { nid -> onChange(item.toMutableList().also { it[k] = nid }) }
                }
                if (item.size > 1) IconButton(onClick = { onChange(item.filterIndexed { i, _ -> i != k }) }) {
                    Icon(Ic.Close, "Bỏ bài ${names[id] ?: ""}", tint = Tok.ink2)
                }
            }
        }
        var addOpen by remember { mutableStateOf(false) }
        Box {
            PBtn("+ Thêm bài nối tiếp", { addOpen = true }, kind = BK.GHOST, size = 2)
            DropdownMenu(expanded = addOpen, onDismissRequest = { addOpen = false }, containerColor = Tok.bg) {
                ringtones.forEach { r ->
                    DropdownMenuItem(text = { Text("${r.name} · ${Timeline.length(r.durationMs)}") }, onClick = { addOpen = false; onChange(item + r.id) })
                }
            }
        }
    }
}
