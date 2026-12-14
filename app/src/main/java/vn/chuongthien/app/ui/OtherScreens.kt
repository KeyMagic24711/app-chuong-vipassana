package vn.chuongthien.app.ui

import android.Manifest
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.tr
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ───────────────────────── Nhạc chuông ─────────────────────────

private fun displayName(ctx: Context, uri: Uri): String {
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) return c.getString(0) ?: "nhac"
    }
    return uri.lastPathSegment ?: "nhac"
}

/** Chép file nhạc vào bộ nhớ riêng của app để xóa file gốc vẫn kêu. */
private fun importOne(ctx: Context, uri: Uri): Ringtone? {
    val shown = displayName(ctx, uri)
    val base = shown.substringBeforeLast('.', shown)
    val ext = shown.substringAfterLast('.', "mp3").take(5)
    val safe = base.replace(Regex("[^\\p{L}\\p{N} _-]"), "_").take(60)
    val fileName = "${System.currentTimeMillis()}_$safe.$ext"
    val dest = File(RingService.musicDir(ctx), fileName)
    ctx.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { input.copyTo(it) } } ?: return null
    var dur = 0L
    try {
        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(dest.absolutePath)
        dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        mmr.release()
    } catch (_: Exception) {
    }
    if (dur <= 0L) {
        dest.delete()
        return null
    }
    return Ringtone(name = base, uri = "file:$fileName", durationMs = dur)
}

private fun durText(ms: Long): String {
    if (ms <= 0) return ""
    val s = (ms + 500) / 1000
    return if (s >= 60) tr("${s / 60} phút ${s % 60} giây", "${s / 60} min ${s % 60} s") else tr("$s giây", "$s s")
}

@Composable
fun RingtonesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val list by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf<Ringtone?>(null) }
    var delete by remember { mutableStateOf<Pair<Ringtone, Int>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            var ok = 0
            val bad = mutableListOf<String>()
            withContext(Dispatchers.IO) {
                uris.forEach { u ->
                    val r = try { importOne(ctx, u) } catch (_: Exception) { null }
                    if (r != null) { db.ringtones().insert(r); ok++ } else bad += displayName(ctx, u)
                }
            }
            message = buildString {
                if (ok > 0) append(tr("Đã thêm $ok nhạc chuông.", "Added $ok sounds."))
                if (bad.isNotEmpty()) append(tr(" Không đọc được: ", " Could not read: ") + bad.joinToString(", ") + tr(". File này không phải nhạc hoặc bị hỏng.", ". The file is not audio or is damaged."))
            }.trim()
        }
    }

    Scaffold(
        containerColor = pal.surface2,
        topBar = { TopBar(tr("Nhạc chuông", "Bell sounds"), onBack = onBack) },
        floatingActionButton = {
            GoldFab(tr("Thêm nhạc", "Add sound"), { picker.launch(arrayOf("audio/*")) })
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            message?.let { m ->
                item { Text(m, color = MaterialTheme.colorScheme.secondary) }
            }
            val groups = listOf(tr("Có sẵn", "Built in") to list.filter { it.builtIn }, tr("Đã thêm", "Added") to list.filter { !it.builtIn })
            groups.forEach { (head, rs) ->
                if (rs.isNotEmpty()) item(key = "h$head") {
                    Text(head, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                }
            items(rs, key = { it.id }) { r ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.label, fontSize = 17.sp)
                            Text(
                                durText(r.durationMs) + if (r.builtIn) tr(" · không đổi tên, không xóa", " · cannot be renamed or deleted") else "",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                            )
                        }
                        if (!r.builtIn) {
                            TextButton(onClick = { rename = r }) { Text(tr("Đổi tên", "Rename")) }
                            TextButton(onClick = {
                                scope.launch { delete = r to BellOps.usesRingtone(ctx, r.id) }
                            }) { Text(tr("Xóa", "Delete"), color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            }
            item {
                Text(
                    tr("Bấm Thêm nhạc để chọn file nhạc trong máy (mp3, m4a, wav, ogg). App chép file vào bộ nhớ riêng, nên xóa file gốc chuông vẫn kêu. Muốn nghe thử, mở một chuông rồi bấm Phát thử.", "Tap Add sound to pick audio files on the phone (mp3, m4a, wav, ogg). The app copies them into its own storage, so bells still ring if the original is deleted. To listen, open a bell and tap Preview."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }

    rename?.let { r ->
        var text by remember(r.id) { mutableStateOf(r.name) }
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text(tr("Đổi tên nhạc chuông", "Rename sound")) },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val n = text.trim()
                    rename = null
                    if (n.isNotEmpty()) scope.launch { db.ringtones().update(r.copy(name = n)) }
                }) { Text(tr("Lưu", "Save")) }
            },
            dismissButton = { TextButton(onClick = { rename = null }) { Text(tr("Hủy", "Cancel")) } },
        )
    }

    delete?.let { (r, used) ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text(tr("Xóa nhạc chuông ${r.label}?", "Delete sound ${r.label}?")) },
            text = {
                Text(
                    if (used > 0) tr("Đang có $used chuông dùng nhạc này. Các chuông đó sẽ chuyển sang 1 tiếng chuông.", "$used bells use this sound. They will switch to 1 bell strike.")
                    else tr("File nhạc sẽ bị xóa khỏi app.", "The sound file will be removed from the app.")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    delete = null
                    scope.launch {
                        val fallback = db.ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }
                        BellOps.replaceRingtone(ctx, r.id, fallback?.id ?: 0)
                        db.ringtones().delete(r)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        withContext(Dispatchers.IO) { File(RingService.musicDir(ctx), r.uri.removePrefix("file:")).delete() }
                    }
                }) { Text(tr("Xóa", "Delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { delete = null }) { Text(tr("Không xóa", "Keep")) } },
        )
    }
}

// ───────────────────────── Kiểm tra độ tin cậy ─────────────────────────

@Composable
fun CheckScreen(onBack: () -> Unit, firstRun: Boolean = false) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    val items = remember(resume, refresh) { Checks.items(ctx) }
    var testAt by remember(resume, refresh) { mutableLongStateOf(prefs.testAt) }
    var opened by remember { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Checks.open(ctx, Checks.Kind.NOTIF)
        refresh++
        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
    }

    val todo = items.count { !it.ok }
    Scaffold(containerColor = pal.bg, topBar = { TopBar(if (firstRun) tr("Thiết lập ban đầu", "First setup") else tr("Khắc phục sự cố", "Troubleshooting"), onBack = if (firstRun) null else onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (todo > 0)
                    if (firstRun) tr("Cho phép các mục dưới đây để chuông kêu đúng giờ, kể cả khi máy khóa màn hình hoặc để yên lâu. Còn $todo việc.", "Allow the items below so bells ring on time, even when the phone is locked or idle for long. $todo left.") else tr("Còn $todo việc cần làm để chuông kêu đúng giờ. Nếu để vậy, chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu.", "$todo things left to do so bells ring on time. Otherwise bells may ring late or not at all when the phone sits idle.")
                else
                    tr("Đã xong mọi việc. Mỗi ngày app tự kiểm tra lại, việc nào bị máy tắt đi sẽ có cảnh báo ở đầu Hôm nay.", "All done. The app checks again every day; anything the phone turns off shows a warning at the top of Today."),
                color = if (todo > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            items.forEach { it ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            if (it.ok) Ico.Check else Ico.Warn, null,
                            tint = if (it.ok) pal.ok else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(end = 12.dp, top = 2.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(it.title, fontWeight = FontWeight.Medium)
                            Text(it.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            if (!it.ok) {
                                Row {
                                    TextButton(onClick = {
                                        if (it.kind == Checks.Kind.NOTIF && Build.VERSION.SDK_INT >= 33) {
                                            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            Checks.open(ctx, it.kind)
                                            if (it.manual) opened = true
                                        }
                                    }) { Text(it.button) }
                                    if (it.manual && opened) {
                                        TextButton(onClick = { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = true else prefs.autostartDone = true; refresh++ }) { Text(tr("Đã bật xong", "Done")) }
                                    }
                                }
                            } else if (it.manual) {
                                TextButton(onClick = { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = false else prefs.autostartDone = false; refresh++ }) { Text(tr("Làm lại", "Redo")) }
                            }
                        }
                    }
                }
            }

            BatteryCard(resume)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(tr("Thử chuông thật", "Test a real bell"), style = MaterialTheme.typography.titleMedium)
            if (testAt > System.currentTimeMillis()) {
                Text(tr("Chuông thử sẽ kêu lúc ${Scheduler.hhmm(testAt)}. Tắt màn hình và đặt máy xuống, chờ chuông kêu.", "The test bell will ring at ${Scheduler.hhmm(testAt)}. Turn the screen off, put the phone down and wait."))
                OutlinedButton(onClick = {
                    prefs.testAt = 0; testAt = 0
                    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
                }) { Text(tr("Hủy chuông thử", "Cancel test bell")) }
            } else {
                Text(
                    tr("Bấm nút dưới đây, rồi tắt màn hình và đặt máy xuống. Sau 2 phút chuông phải kêu, ra đúng loa đang chọn.", "Tap the button below, then turn the screen off and put the phone down. After 2 minutes the bell must ring through the chosen speaker."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = {
                    val t = System.currentTimeMillis() + 2 * 60_000L
                    prefs.testAt = t; testAt = t
                    scope.launch { Scheduler.reschedule(ctx, Scheduler.Mode.PLAIN) }
                }) { Text(tr("Thử chuông sau 2 phút", "Test a bell in 2 minutes")) }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            QuickTestCard()
            if (firstRun) {
                PrimaryButton(tr("Xong", "Done"), onBack)
                Muted(tr("Mục nào chưa cho phép vẫn xem lại được ở Cài đặt › Khắc phục sự cố.", "Anything left can be done later in Settings › Troubleshooting."), size = 12)
            }
        }
    }
}

@Composable
private fun BatteryCard(resume: Int) {
    val ctx = LocalContext.current
    val b = remember(resume) { Maint.battery(ctx) }
    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(resume) { next = Scheduler.computeNext(ctx) }
    val low = !b.charging && b.pct in 0 until 30
    Card(colors = CardDefaults.cardColors(containerColor = if (low) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                if (low) Ico.Warn else Ico.Check, null,
                tint = if (low) MaterialTheme.colorScheme.error else pal.ok,
                modifier = Modifier.padding(end = 12.dp, top = 2.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        b.pct < 0 -> tr("Không đọc được mức pin", "Battery level unknown")
                        b.charging -> tr("Pin còn ${b.pct}%, đang cắm sạc", "Battery ${b.pct}%, charging")
                        else -> tr("Pin còn ${b.pct}% và chưa cắm sạc", "Battery ${b.pct}%, not charging")
                    },
                    fontWeight = FontWeight.Medium,
                )
                val n = next
                Text(
                    if (low && n != null) tr("Cần cắm sạc qua đêm để chuông ${Scheduler.hhmm(n.at)} không bị lỡ. 20:00 app sẽ nhắc lại.", "Charge overnight so the ${Scheduler.hhmm(n.at)} bell is not missed. The app reminds again at 20:00.")
                    else tr("Máy nên cắm sạc suốt khóa thiền. Pin dưới 30% mà chưa sạc thì 20:00 app nhắc.", "Keep the phone charging during the course. Below 30% and not charging, the app reminds at 20:00."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                )
            }
        }
    }
}

/** Chạy thử nhanh một ngày: phát lần lượt mọi chuông, mỗi chuông 5 giây. */
@Composable
private fun QuickTestCard() {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringing by RingService.state.collectAsState()
    data class Opt(val label: String, val programId: Long, val day: Long, val count: Int)
    var opts by remember { mutableStateOf<List<Opt>>(emptyList()) }
    var sel by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val out = mutableListOf<Opt>()
        val today = java.time.LocalDate.now()
        val plan = Plan.on(ctx, today)
        out += Opt(tr("Hôm nay · ${plan.title}", "Today · ${plan.title}"), 0, today.toEpochDay(), Plan.bellsOn(ctx, today).size)
        db.programs().all().forEach { p ->
            for (d in 0 until p.dayCount) {
                val n = db.bells().day(p.id, d).count { it.enabled }
                val label = if (p.isCourse) tr("Ngày $d · ${p.name}", "Day $d · ${p.name}") else p.name
                out += Opt(label, p.id, d.toLong(), n)
            }
        }
        opts = out
    }
    Text(tr("Chạy thử nhanh một ngày", "Quick test of one day"), style = MaterialTheme.typography.titleMedium)
    Text(
        tr("Phát lần lượt mọi chuông của một ngày, mỗi chuông 5 giây, đúng thứ tự và đúng loa. Dùng để soát file trước khi khai giảng.", "Plays every bell of one day in order, 5 seconds each, through the right speaker. Use it to check the files before a course."),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val o = opts.getOrNull(sel)
    Box {
        OutlinedCard(Modifier.fillMaxWidth().clickable { open = true }) {
            Text(o?.let { tr("${it.label} · ${it.count} chuông", "${it.label} · ${it.count} bells") } ?: "…", Modifier.padding(14.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            opts.forEachIndexed { i, x ->
                DropdownMenuItem(text = { Text(tr("${x.label} · ${x.count} chuông", "${x.label} · ${x.count} bells")) }, onClick = { sel = i; open = false })
            }
        }
    }
    val q = ringing?.quick.orEmpty()
    if (q.isNotEmpty()) {
        Text(tr("Chạy thử nhanh $q · ${ringing?.track} · qua ${ringing?.output}", "Quick test $q · ${ringing?.track} · through ${ringing?.output}"), color = MaterialTheme.colorScheme.secondary)
        OutlinedButton(onClick = { RingService.stop(ctx) }) { Text(tr("Dừng chạy thử", "Stop test")) }
    } else {
        val secs = (o?.count ?: 0) * 5
        Button(enabled = (o?.count ?: 0) > 0, onClick = { o?.let { RingService.quickTest(ctx, it.programId, it.day) } }) {
            Text(tr("Chạy thử nhanh (khoảng ", "Quick test (about ") + (if (secs >= 60) tr("${secs / 60} phút ${secs % 60} giây", "${secs / 60} min ${secs % 60} s") else tr("$secs giây", "$secs s")) + ")")
        }
    }
}

// ───────────────────────── Lịch sử chuông ─────────────────────────

private fun statusText(h: HistoryEntry): String = when (h.status) {
    "played" -> tr("Đã kêu", "Rang")
    "stopped" -> tr("Đã kêu, bị dừng tay", "Rang, stopped by hand")
    "missed" -> tr("Bị lỡ", "Missed")
    "replaced" -> tr("Đã kêu, bị chuông sau thay", "Rang, replaced by the next bell")
    "failed" -> tr("Không kêu được", "Could not ring")
    "off" -> tr("Không kêu vì đang tạm tắt chuông", "Did not ring: bells paused")
    else -> h.status
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val list by db.history().observeRecent().collectAsState(initial = null)
    val dayFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    Scaffold(topBar = { TopBar(tr("Lịch sử chuông", "Bell history"), onBack = onBack) }) { pad ->
        val l = list
        if (l != null && l.isEmpty()) {
            Text(
                tr("Chưa có chuông nào kêu. Lịch sử giữ 30 ngày gần nhất.", "No bells have rung yet. History keeps the last 30 days."),
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(pad).padding(16.dp),
            )
            return@Scaffold
        }
        val sorted = l.orEmpty().sortedByDescending { it.scheduledAt }
        val groups = sorted.groupBy { Instant.ofEpochMilli(it.scheduledAt).atZone(ZoneId.systemDefault()).toLocalDate() }
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp)) {
            groups.forEach { (day, entries) ->
                item(key = "d$day") {
                    Text(
                        day.format(dayFmt), style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    )
                }
                items(entries, key = { it.id }) { h ->
                    val bad = h.status == "missed" || h.status == "failed"
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row {
                            Text(Scheduler.hhmm(h.scheduledAt), fontWeight = FontWeight.Medium, modifier = Modifier.width(64.dp))
                            Text(h.bellName)
                        }
                        val line = listOf(statusText(h), h.output).filter { it.isNotEmpty() }.joinToString(" · ")
                        Text(
                            line, fontSize = 14.sp, modifier = Modifier.padding(start = 64.dp),
                            color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (h.detail.isNotEmpty()) {
                            Text(
                                h.detail, fontSize = 13.sp, modifier = Modifier.padding(start = 64.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

// ───────────────────────── Cài đặt ─────────────────────────
