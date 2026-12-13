@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package vn.chuongthien.app.ui

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Program
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Output
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Tăng mỗi khi quay lại app, để đọc lại quyền và loa. */
@Composable
fun rememberResumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    return tick
}

/** Dòng loa sẽ phát, cập nhật khi cắm / rút dây hoặc nối / ngắt Bluetooth. */
@Composable
fun rememberOutputLine(): Pair<String, Boolean> {
    val ctx = LocalContext.current
    var devTick by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val am = ctx.getSystemService(AudioManager::class.java)
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) { devTick++ }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) { devTick++ }
        }
        am.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
        onDispose { am.unregisterAudioDeviceCallback(cb) }
    }
    val resume = rememberResumeTick()
    return remember(devTick, resume) {
        val p = Prefs(ctx)
        val t = Output.pick(ctx, p.externalOnly)
        when {
            t.external -> "Chuông sẽ phát qua ${t.label}" to false
            p.externalOnly -> "Chưa nối được loa Bluetooth. Chuông sẽ kêu ở loa điện thoại." to true
            else -> "Chuông sẽ phát ở loa điện thoại" to false
        }
    }
}

/** Dòng ngắn mô tả nhạc của chuông. */
fun soundLabel(b: Bell, names: Map<Long, String>): String {
    val e = Ext.parse(b.parts) ?: return names[b.ringtoneId] ?: "1 tiếng chuông"
    return when (e.mode) {
        Ext.ROTATE -> "Nhạc đổi theo ngày · " + (e.parts.firstOrNull()?.items?.size ?: 0) + " mục"
        Ext.COMBO -> "Kết hợp ${e.parts.size} phần"
        else -> names[e.parts.firstOrNull()?.items?.firstOrNull()?.firstOrNull() ?: b.ringtoneId] ?: "1 tiếng chuông"
    }
}

/** Một cảnh báo ở đầu màn Hôm nay: chữ, nút sửa ngay, việc khi bấm nút. */
private data class Warn(val key: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val text: String, val button: String, val act: () -> Unit)

private fun Checks.Kind.icon() = when (this) {
    Checks.Kind.AUTOTIME -> Ic.Clock
    Checks.Kind.BATTERY -> Ic.Batt
    else -> Ic.Lock
}

/** Đầu màn Hôm nay: nút menu, giữa là tên ngày (hai dòng) và hai mũi tên xem ngày trước, ngày sau, phải là nút thêm. */
@Composable
private fun TodayHead(
    t1: String, t2: String, openDrawer: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit, onTitle: () -> Unit, onAdd: (() -> Unit)?,
) {
    Row(
        Modifier.fillMaxWidth().background(Tok.bg).statusBarsPadding().heightIn(min = 56.dp).padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = openDrawer) { Icon(Ic.Menu, "Mở menu", tint = Tok.accent) }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = onPrev, Modifier.size(32.dp)) { Icon(Ic.Prev, "Ngày trước", Modifier.size(16.dp), tint = Tok.ink2) }
            Column(Modifier.weight(1f, fill = false).clickable(onClick = onTitle).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(t1, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Tok.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t2, fontSize = 12.5.sp, color = Tok.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onNext, Modifier.size(32.dp)) { Icon(Ic.Next, "Ngày sau", Modifier.size(16.dp), tint = Tok.ink2) }
        }
        if (onAdd != null) IconButton(onClick = onAdd) { Icon(Ic.Plus, "Thêm chuông", tint = Tok.accent) }
        else Spacer(Modifier.width(48.dp))
    }
}

/** "còn 1 giờ 14 phút" */
fun leftText(ms: Long): String {
    val mins = ((ms + 59_999) / 60_000).coerceAtLeast(0)
    return if (mins >= 60) "${mins / 60} giờ" + (if (mins % 60 > 0) " ${mins % 60} phút" else "") else "$mins phút"
}

@Composable
fun TodayScreen(
    openDrawer: () -> Unit,
    onEdit: (EditTarget) -> Unit,
    onOpenCheck: () -> Unit,
    pauseAsk: Int,
    onPauseHandled: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onAddRun: () -> Unit = {},
    onStartCourse: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val names = remember(ringtones) { ringtones.associate { it.id to it.name } }
    val allBells by db.bells().observeAll().collectAsState(initial = emptyList())
    val progIds by db.programs().observeIds().collectAsState(initial = emptyList())
    val runs by db.runs().observeAll().collectAsState(initial = emptyList())
    val history by db.history().observeRecent().collectAsState(initial = emptyList())
    val resume = rememberResumeTick()
    val banners = remember(resume) { Checks.banners(ctx) }
    val (outputText, outputWarn) = rememberOutputLine()
    val prefs = remember { Prefs(ctx) }
    val saver = rememberBellSaver()

    var now by remember { mutableStateOf(LocalTime.now()) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(20_000)
        }
    }
    val pauseUntil = remember(tick, now, resume) { prefs.pauseUntil.takeIf { it > System.currentTimeMillis() } ?: 0L }

    /** Ngày đang xem, tính từ hôm nay */
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val today = LocalDate.now()
    val date = today.plusDays(offset.toLong())
    var plan by remember { mutableStateOf<Plan.DayPlan?>(null) }
    var bells by remember { mutableStateOf<List<Pair<Bell, Plan.Day>>?>(null) }
    /** Khóa sắp tới trong 7 ngày (khi đang chạy Chế độ mặc định) */
    var soon by remember { mutableStateOf<String?>(null) }
    /** Ngày cuối khóa: dòng báo và dòng cuối danh sách */
    var lastDay by remember { mutableStateOf<Pair<String, String>?>(null) }
    var missingMusic by remember { mutableStateOf<Warn?>(null) }
    LaunchedEffect(offset, resume, progIds, runs, allBells, ringtones) {
        val pln = Plan.of(ctx, date)
        plan = pln
        val list = Plan.allBellsOn(ctx, date)
        bells = list
        val main = pln.main
        soon = null
        lastDay = null
        if (main.run == null) {
            val t = date.toEpochDay()
            val up = Courses.list(ctx).filter { it.run.endedAt == 0L && it.first > t && it.first <= t + 7 }.minByOrNull { it.first }
            if (up != null) {
                val d = LocalDate.ofEpochDay(up.first)
                val whenText = when (up.first - t) {
                    1L -> "ngày mai, ${weekday(d)} ${Courses.dm(up.first)}"
                    else -> "${weekday(d)} ${Courses.dm(up.first)}"
                }
                val verb = if (up.first == up.run.startDay) "khai giảng" else "bắt đầu Ngày ${up.firstNum}"
                val first = Plan.bellsOn(ctx, d).firstOrNull()?.first
                soon = "${up.run.name} $verb $whenText." + (first?.let { " Chuông đầu tiên ${it.hhmm()}." } ?: "")
            }
        } else {
            val r = main.run
            if (date.toEpochDay() == Courses.lastDay(r, main.program) && r.endedAt == 0L) {
                val last = list.lastOrNull { it.second.run != null && it.first.enabled }?.first
                val def = Plan.defaultProgram(ctx)
                val tm = date.plusDays(1)
                val after = if (def != null) "Từ sáng mai ${Courses.dm(tm.toEpochDay())} app chạy ${def.name}."
                else "Từ sáng mai ${Courses.dm(tm.toEpochDay())} không có chuông nào vì chưa chọn Chế độ mặc định."
                lastDay = ("Hôm nay là ngày cuối. " + (last?.let { "Khóa kết thúc sau chuông ${it.hhmm()} ${it.name}. " } ?: "") + after) to
                    (if (def != null) "Hết khóa · sáng mai bắt đầu ${def.name}" else "Hết khóa")
            }
        }
        // Nhạc chuông bị mất file: chuông sẽ kêu bằng nhạc dự phòng
        missingMusic = null
        if (offset == 0) {
            val byId = db.ringtones().all().associateBy { it.id }
            val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
            val upcoming = list.filter { it.first.enabled && it.first.hour * 60 + it.first.minute >= nowMin } +
                Plan.bellsOn(ctx, date.plusDays(1))
            for ((b, _) in upcoming) {
                val ids = Ext.parse(b.parts)?.parts?.flatMap { p -> p.items.flatten() } ?: listOf(b.ringtoneId)
                val lost = ids.mapNotNull { byId[it] }.firstOrNull { RingService.uriFor(ctx, it.uri) == null }
                if (lost != null) {
                    missingMusic = Warn(
                        "music", Ic.Music,
                        "Không tìm thấy nhạc \"${lost.name}\" trên máy. Chuông ${b.hhmm()} sẽ kêu bằng 1 tiếng chuông.",
                        "Chọn lại",
                    ) { onEdit(EditTarget(bellId = b.id, date = date.toEpochDay())) }
                    break
                }
            }
        }
    }
    val pl = plan?.main

    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(bells, now, tick) { next = Scheduler.computeNext(ctx) }

    // Chuông bị lỡ chưa xem
    val missed = remember(history, tick) {
        history.filter { it.status == "missed" && it.at > prefs.missedSeenAt }.sortedBy { it.scheduledAt }
    }

    // Pin yếu, chưa cắm sạc, sắp có chuông
    val battery = remember(resume, now) { Maint.battery(ctx) }

    var deleteAsk by remember { mutableStateOf<Pair<Bell, Plan.Day>?>(null) }
    var pickDefault by remember { mutableStateOf(false) }
    var showPause by remember { mutableStateOf(false) }
    // Yêu cầu mở Tạm tắt chuông chỉ dùng một lần: mở bảng xong thì xóa yêu cầu, để về lại Hôm nay không tự hiện nữa.
    LaunchedEffect(pauseAsk) { if (pauseAsk > 0) { showPause = true; onPauseHandled() } }

    val canAdd = pl != null && !pl.none
    val add: () -> Unit = { if (pl != null) onEdit(EditTarget(programId = pl.program.id, day = pl.day, date = date.toEpochDay())) }
    val isLast = lastDay != null
    val t1 = when {
        pl == null -> ""
        pl.none -> "Không có chuông"
        else -> pl.title
    }
    val t2 = weekday(date) + " " + Courses.dm(date.toEpochDay()) + " · " + when {
        pl == null -> ""
        pl.none -> "Không có chương trình nào"
        isLast -> "Ngày cuối"
        else -> pl.kind
    }

    Scaffold(
        containerColor = Tok.bg,
        topBar = { TodayHead(t1, t2, openDrawer, { offset-- }, { offset++ }, { offset = 0 }, if (canAdd) add else null) },
        floatingActionButton = { if (canAdd) RoundFab(add, "Thêm chuông") },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (pauseUntil > 0) item(key = "pause") {
                InfoCard(
                    "Đang tạm tắt chuông đến ${Scheduler.hhmm(pauseUntil)}" +
                        (if (Plan.dateOf(pauseUntil) != today) " ngày ${Scheduler.dayText(pauseUntil)}" else "") + ".",
                    icon = Ic.Pause, button = "Bật lại",
                ) {
                    prefs.pauseUntil = 0; prefs.pauseFrom = 0; tick++
                    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.EDITED)
                }
            }
            if (offset == 0) {
                if (missed.isNotEmpty()) item(key = "missed") {
                    val first = missed.first()
                    val dayWord = when (Plan.dateOf(first.scheduledAt)) {
                        today -> "Hôm nay"
                        today.minusDays(1) -> "Hôm qua"
                        else -> "Ngày ${Scheduler.dayText(first.scheduledAt)}"
                    }
                    val what = if (missed.size == 1) "${Scheduler.hhmm(first.scheduledAt)} ${first.bellName}"
                    else missed.take(3).joinToString(", ") { "${Scheduler.hhmm(it.scheduledAt)} ${it.bellName}" } + if (missed.size > 3) "…" else ""
                    val why = first.detail.takeIf { it.isNotBlank() }?.let { ", vì " + it.replaceFirstChar { c -> c.lowercase() } } ?: ""
                    WarnCard("$dayWord lỡ ${missed.size} chuông: $what$why.", "Xem", Ic.Hist) {
                        prefs.missedSeenAt = System.currentTimeMillis(); tick++
                        onOpenHistory()
                    }
                }
                val warns = buildList {
                    banners.forEach { b -> add(Warn("b" + b.kind, b.kind.icon(), b.text, b.button) { Checks.open(ctx, b.kind) }) }
                    if (outputWarn) add(Warn("bt", Ic.Bt, outputText, "Nối lại") {
                        try { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                    })
                    missingMusic?.let { add(it) }
                    val n = next
                    if (!battery.charging && battery.pct < 30 && prefs.batteryOkDay != today.toEpochDay() && n != null &&
                        n.at - System.currentTimeMillis() < 16 * 3600_000L
                    ) {
                        val whenText = if (Plan.dateOf(n.at) == today) "" else " sáng mai"
                        add(Warn("batt", Ic.Batt, "Pin còn ${battery.pct}%. Cắm sạc để chuông ${Scheduler.hhmm(n.at)}$whenText không bị lỡ.", "Đã hiểu") {
                            prefs.batteryOkDay = today.toEpochDay(); tick++
                        })
                    }
                }
                items(warns, key = { it.key }) { w -> WarnCard(w.text, w.button, w.icon, w.act) }
            }
            soon?.let { s -> item(key = "soon") { InfoCard(s) } }
            lastDay?.let { (s, _) -> item(key = "last") { InfoCard(s) } }
            if (offset == 0 && pl != null && pl.run == null) item(key = "start") {
                PBtn("Bắt đầu khóa thiền", onStartCourse, Modifier.fillMaxWidth(), kind = BK.OUT, icon = Ic.Play)
            }
            if (offset == 0) item(key = "next") {
                val n = next
                if (n != null) Column(
                    Modifier.fillMaxWidth().clip(R14).background(Tok.surface2).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val tc = Tok.title
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            androidx.compose.ui.text.buildAnnotatedString {
                                append("Kế tiếp ")
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = tc, fontWeight = FontWeight.Bold))
                                append(Scheduler.hhmm(n.at))
                                pop()
                                append(" · " + (n.bell?.name ?: Scheduler.TEST_NAME))
                            },
                            Modifier.weight(1f), fontSize = 14.sp, color = Tok.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text("còn " + leftText(n.at - System.currentTimeMillis()), fontSize = 14.sp, color = Tok.ink2)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Ic.Spk, null, Modifier.size(14.dp), tint = Tok.ink2)
                        Text(if (outputWarn) "Ra loa điện thoại" else outputText, fontSize = 13.sp, color = Tok.ink2)
                    }
                }
            }
            val list = bells
            if (pl != null && pl.none) item(key = "none") {
                MCard(Modifier.padding(top = 40.dp), pad = PaddingValues(horizontal = 18.dp, vertical = 28.dp), gap = 10.dp) {
                    Icon(Ic.Bell, null, Modifier.size(40.dp).align(Alignment.CenterHorizontally), tint = Tok.ink3)
                    Text(
                        if (offset == 0) "Hôm nay không có chuông nào" else "Ngày này không có chuông nào",
                        Modifier.fillMaxWidth(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Tok.title, textAlign = TextAlign.Center,
                    )
                    Mut("Không có khóa thiền nào đang chạy và chưa chọn Chế độ mặc định.", Modifier.fillMaxWidth(), align = TextAlign.Center)
                    PBtn("Chọn Chế độ mặc định", { pickDefault = true }, Modifier.fillMaxWidth())
                    PBtn("Thêm lịch khóa thiền", onAddRun, Modifier.fillMaxWidth(), kind = BK.OUT)
                }
            } else if (list != null && list.isEmpty()) item(key = "empty") {
                Mut("Ngày này chưa có chuông nào. Bấm + để thêm chuông.", Modifier.fillMaxWidth().padding(vertical = 32.dp), align = TextAlign.Center)
            }
            val nowMin = now.hour * 60 + now.minute
            items(list.orEmpty(), key = { it.first.id }) { (b, d) ->
                val ep = date.toEpochDay()
                val bm = b.hour * 60 + b.minute
                val n = next
                BellRow(
                    time = b.hhmm(),
                    name = b.name,
                    sub = soundLabel(b, names) + if (d.run == null && pl?.run != null) " · Chế độ mặc định" else "",
                    enabled = b.enabled,
                    past = offset == 0 && bm < nowMin,
                    next = offset == 0 && n?.bell?.id == b.id && Plan.dateOf(n.at) == today,
                    onClick = { onEdit(EditTarget(bellId = b.id, date = ep)) },
                    onToggle = { on -> saver.launch(b, b.copy(enabled = on), date) },
                    menu = listOf(
                        "Sửa" to { onEdit(EditTarget(bellId = b.id, date = ep)) },
                        "Nhân bản" to { onEdit(EditTarget(copyOf = b.id, date = ep)) },
                        "Xóa" to { deleteAsk = b to d },
                    ),
                )
            }
            lastDay?.let { (_, end) -> item(key = "lsep") { LSep(end) } }
        }
    }

    deleteAsk?.let { (b, d) ->
        DeleteBellDialog(b, d, onDismiss = { deleteAsk = null }) { direct ->
            deleteAsk = null
            if (direct) scope.launch { BellOps.direct(ctx, b, null); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED) }
            else saver.launch(b, null, date)
        }
    }
    if (pickDefault) PickDefaultSheet(onDismiss = { pickDefault = false })
    BellSaverDialogs(saver)
    if (showPause) PauseSheet(onDismiss = { showPause = false; tick++ })
}

/** Chọn nhanh Chế độ mặc định từ màn Hôm nay khi không có chương trình nào chạy. */
@Composable
fun PickDefaultSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var progs by remember { mutableStateOf<List<Program>>(emptyList()) }
    LaunchedEffect(Unit) { progs = AppDb.get(ctx).programs().all().filter { !it.isCourse && !it.hidden } }
    var sel by remember { mutableStateOf<Program?>(null) }
    MSheet(onDismiss) {
        H3("Chọn Chế độ mặc định")
        Mut("Chương trình này chạy lặp mỗi ngày khi không có khóa thiền nào.")
        if (progs.isEmpty()) Mut("Chưa có chương trình nào không phải khóa thiền. Vào Chương trình chuông để tạo.")
        progs.forEach { p -> OptRow(p.name, if (p.isShared) "Thiền chung" else "", sel?.id == p.id) { sel = p } }
        BRow {
            PBtn("Hủy", onDismiss, kind = BK.GHOST)
            PBtn("Chọn", {
                val p = sel ?: return@PBtn
                scope.launch {
                    ProgramOps.setDefault(ctx, p)
                    onDismiss()
                }
            }, enabled = sel != null)
        }
    }
}
