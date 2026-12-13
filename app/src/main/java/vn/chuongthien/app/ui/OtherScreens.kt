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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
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
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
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
    return if (s >= 60) "${s / 60} phút ${s % 60} giây" else "$s giây"
}

@Composable
fun RingtonesScreen(openDrawer: () -> Unit, onHome: (() -> Unit)? = null) {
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
                if (ok > 0) append("Đã thêm $ok nhạc chuông.")
                if (bad.isNotEmpty()) append(" Không đọc được: ${bad.joinToString(", ")}. File này không phải nhạc hoặc bị hỏng.")
            }.trim()
        }
    }

    Scaffold(
        topBar = { TopBar("Nhạc chuông", openDrawer, onHome = onHome) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { picker.launch(arrayOf("audio/*")) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Thêm nhạc chuông") },
            )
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
            val groups = listOf("Có sẵn" to list.filter { it.builtIn }, "Đã thêm" to list.filter { !it.builtIn })
            groups.forEach { (head, rs) ->
                if (rs.isNotEmpty()) item(key = "h$head") {
                    Text(head, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                }
            items(rs, key = { it.id }) { r ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, fontSize = 17.sp)
                            Text(
                                durText(r.durationMs) + if (r.builtIn) " · không đổi tên, không xóa" else "",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                            )
                        }
                        if (!r.builtIn) {
                            TextButton(onClick = { rename = r }) { Text("Đổi tên") }
                            TextButton(onClick = {
                                scope.launch { delete = r to BellOps.usesRingtone(ctx, r.id) }
                            }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            }
            item {
                Text(
                    "Bấm Thêm nhạc để chọn file nhạc trong máy (mp3, m4a, wav, ogg). App chép file vào bộ nhớ riêng, nên xóa file gốc chuông vẫn kêu. Muốn nghe thử, mở một chuông rồi bấm Phát thử.",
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
            title = { Text("Đổi tên nhạc chuông") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val n = text.trim()
                    rename = null
                    if (n.isNotEmpty()) scope.launch { db.ringtones().update(r.copy(name = n)) }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Hủy") } },
        )
    }

    delete?.let { (r, used) ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Xóa nhạc chuông ${r.name}?") },
            text = {
                Text(
                    if (used > 0) "Đang có $used chuông dùng nhạc này. Các chuông đó sẽ chuyển sang 1 tiếng chuông."
                    else "File nhạc sẽ bị xóa khỏi app."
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
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Không xóa") } },
        )
    }
}

// ───────────────────────── Kiểm tra độ tin cậy ─────────────────────────

@Composable
fun CheckScreen(openDrawer: () -> Unit, onHome: (() -> Unit)? = null) {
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
    Scaffold(topBar = { TopBar("Khắc phục sự cố", openDrawer, onHome = onHome) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (todo > 0)
                    "Còn $todo việc cần làm để chuông kêu đúng giờ. Nếu để vậy, chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu. Mỗi ngày app tự kiểm tra lại, việc nào bị máy tắt đi sẽ báo ở màn Hôm nay."
                else
                    "Đã xong mọi việc. Mỗi ngày app tự kiểm tra lại, việc nào bị máy tắt đi sẽ báo ở màn Hôm nay.",
                color = if (todo > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            items.forEach { it ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            if (it.ok) Icons.Filled.CheckCircle else Icons.Filled.Warning, null,
                            tint = if (it.ok) Ok else MaterialTheme.colorScheme.error,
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
                                        TextButton(onClick = { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = true else prefs.autostartDone = true; refresh++ }) { Text("Đã bật xong") }
                                    }
                                }
                            } else if (it.manual) {
                                TextButton(onClick = { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = false else prefs.autostartDone = false; refresh++ }) { Text("Làm lại") }
                            }
                        }
                    }
                }
            }

            BatteryCard(resume)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Thử chuông thật", style = MaterialTheme.typography.titleMedium)
            if (testAt > System.currentTimeMillis()) {
                Text("Chuông thử sẽ kêu lúc ${Scheduler.hhmm(testAt)}. Tắt màn hình và đặt máy xuống, chờ chuông kêu.")
                OutlinedButton(onClick = {
                    prefs.testAt = 0; testAt = 0
                    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
                }) { Text("Hủy chuông thử") }
            } else {
                Text(
                    "Bấm nút dưới đây, rồi tắt màn hình và đặt máy xuống. Sau 2 phút chuông phải kêu, ra đúng loa đang chọn.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = {
                    val t = System.currentTimeMillis() + 2 * 60_000L
                    prefs.testAt = t; testAt = t
                    scope.launch { Scheduler.reschedule(ctx, Scheduler.Mode.PLAIN) }
                }) { Text("Thử chuông sau 2 phút") }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            QuickTestCard()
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
                if (low) Icons.Filled.Warning else Icons.Filled.CheckCircle, null,
                tint = if (low) MaterialTheme.colorScheme.error else Ok,
                modifier = Modifier.padding(end = 12.dp, top = 2.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        b.pct < 0 -> "Không đọc được mức pin"
                        b.charging -> "Pin còn ${b.pct}%, đang cắm sạc"
                        else -> "Pin còn ${b.pct}% và chưa cắm sạc"
                    },
                    fontWeight = FontWeight.Medium,
                )
                val n = next
                Text(
                    if (low && n != null) "Cần cắm sạc qua đêm để chuông ${Scheduler.hhmm(n.at)} không bị lỡ. 20:00 app sẽ nhắc lại."
                    else "Máy nên cắm sạc suốt khóa thiền. Pin dưới 30% mà chưa sạc thì 20:00 app nhắc.",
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
        out += Opt("Hôm nay · ${plan.title}", 0, today.toEpochDay(), Plan.bellsOn(ctx, today).size)
        db.programs().all().forEach { p ->
            for (d in 0 until p.dayCount) {
                val n = db.bells().day(p.id, d).count { it.enabled }
                val label = if (p.isCourse) "Ngày ${p.num(d)} · ${p.name}" else p.name
                out += Opt(label, p.id, d.toLong(), n)
            }
        }
        opts = out
    }
    Text("Chạy thử nhanh một ngày", style = MaterialTheme.typography.titleMedium)
    Text(
        "Phát lần lượt mọi chuông của một ngày, mỗi chuông 5 giây, đúng thứ tự và đúng loa. Dùng để soát file trước khi khai giảng.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val o = opts.getOrNull(sel)
    Box {
        OutlinedCard(Modifier.fillMaxWidth().clickable { open = true }) {
            Text(o?.let { "${it.label} · ${it.count} chuông" } ?: "…", Modifier.padding(14.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            opts.forEachIndexed { i, x ->
                DropdownMenuItem(text = { Text("${x.label} · ${x.count} chuông") }, onClick = { sel = i; open = false })
            }
        }
    }
    val q = ringing?.quick.orEmpty()
    if (q.isNotEmpty()) {
        Text("Chạy thử nhanh $q · ${ringing?.track} · qua ${ringing?.output}", color = MaterialTheme.colorScheme.secondary)
        OutlinedButton(onClick = { RingService.stop(ctx) }) { Text("Dừng chạy thử") }
    } else {
        val secs = (o?.count ?: 0) * 5
        Button(enabled = (o?.count ?: 0) > 0, onClick = { o?.let { RingService.quickTest(ctx, it.programId, it.day) } }) {
            Text("Chạy thử nhanh (khoảng " + (if (secs >= 60) "${secs / 60} phút ${secs % 60} giây" else "$secs giây") + ")")
        }
    }
}

// ───────────────────────── Lịch sử chuông ─────────────────────────

private fun statusText(h: HistoryEntry): String = when (h.status) {
    "played" -> "Đã kêu"
    "stopped" -> "Đã kêu, bị dừng tay"
    "missed" -> "Bị lỡ"
    "replaced" -> "Đã kêu, bị chuông sau thay"
    "failed" -> "Không kêu được"
    "off" -> "Không kêu vì đang tạm tắt chuông"
    else -> h.status
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val list by db.history().observeRecent().collectAsState(initial = null)
    val dayFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    Scaffold(topBar = { TopBar("Lịch sử chuông", onBack = onBack) }) { pad ->
        val l = list
        if (l != null && l.isEmpty()) {
            Text(
                "Chưa có chuông nào kêu. Lịch sử giữ 30 ngày gần nhất.",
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

@Composable
fun SettingsScreen(openDrawer: () -> Unit, onThemeChange: (Int) -> Unit, onOpenAdmin: () -> Unit, onOpenCheck: () -> Unit, onOpenHistory: () -> Unit, onHome: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var externalOnly by remember { mutableStateOf(prefs.externalOnly) }
    var volume by remember { mutableFloatStateOf(prefs.volumePct.toFloat()) }
    var theme by remember { mutableIntStateOf(prefs.themeMode) }
    val (outputText, outputWarn) = rememberOutputLine()

    Scaffold(topBar = { TopBar("Cài đặt", openDrawer, onHome = onHome) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Chỉ phát qua dây cắm / Bluetooth", fontWeight = FontWeight.Medium)
                    Text(
                        "Loa điện thoại im khi đã nối bộ khuếch đại. Không nối gì thì chuông kêu ở loa điện thoại để không mất chuông.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    )
                }
                Switch(checked = externalOnly, onCheckedChange = {
                    externalOnly = it; prefs.externalOnly = it
                    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
                })
            }
            Text(outputText, color = if (outputWarn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)

            HorizontalDivider()
            Text("Âm lượng chuông: ${volume.toInt()}%", fontWeight = FontWeight.Medium)
            Slider(
                value = volume, onValueChange = { volume = it }, valueRange = 10f..100f, steps = 8,
                onValueChangeFinished = { prefs.volumePct = volume.toInt() },
            )
            Text(
                "Lúc chuông kêu, app đặt âm lượng theo mức này rồi trả lại như cũ. Bộ khuếch đại vẫn chỉnh bằng núm của máy.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
            )

            HorizontalDivider()
            Text("Giao diện", fontWeight = FontWeight.Medium)
            listOf("Theo máy", "Sáng", "Tối").forEachIndexed { i, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = theme == i, onClick = { theme = i; onThemeChange(i) })
                    Text(label)
                }
            }

            HorizontalDivider()
            BackupSection()

            HorizontalDivider()
            Text("Chuông", fontWeight = FontWeight.Medium)
            TextButton(onClick = onOpenCheck) { Text("Khắc phục sự cố") }
            TextButton(onClick = onOpenHistory) { Text("Lịch sử chuông") }

            HorizontalDivider()
            var taps by remember { mutableIntStateOf(0) }
            var lastTap by remember { mutableLongStateOf(0L) }
            Text(
                "Phiên bản ${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                ) {
                    val now = System.currentTimeMillis()
                    taps = if (now - lastTap < 1500) taps + 1 else 1
                    lastTap = now
                    if (taps >= 7) { taps = 0; onOpenAdmin() }
                }.padding(vertical = 8.dp),
            )
        }
    }
}

// ───────────────────────── Sao lưu và khôi phục ─────────────────────────

@Composable
private fun BackupSection() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var auto by remember { mutableStateOf(prefs.autoBackup) }
    var folder by remember { mutableStateOf(Backup.folderLabel(ctx)) }
    var lastAt by remember { mutableLongStateOf(prefs.lastBackupAt) }
    var msg by remember { mutableStateOf<String?>(null) }
    var importAsk by remember { mutableStateOf<Pair<android.net.Uri, Backup.Summary>?>(null) }
    val fmt = remember { java.text.SimpleDateFormat("HH:mm dd/MM/yyyy", java.util.Locale.getDefault()) }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.takePersistableUriPermission(
                uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {}
        prefs.backupTreeUri = uri.toString()
        folder = Backup.folderLabel(ctx)
        if (!auto) { auto = true; prefs.autoBackup = true }
        scope.launch {
            val err = withContext(Dispatchers.IO) { Backup.auto(ctx) }
            lastAt = prefs.lastBackupAt
            msg = err ?: "Đã sao lưu vào thư mục vừa chọn."
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            msg = try {
                withContext(Dispatchers.IO) { Backup.exportTo(ctx, uri) }
                lastAt = prefs.lastBackupAt
                "Đã xuất file sao lưu."
            } catch (e: Exception) { "Không xuất được file: ${e.message ?: "lỗi không rõ"}" }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val s = withContext(Dispatchers.IO) { Backup.summary(ctx, uri) }
                importAsk = uri to s
            } catch (e: Exception) { msg = "File này không phải file sao lưu của app, hoặc đã hỏng. ${e.message ?: ""}".trim() }
        }
    }

    Text("Sao lưu và khôi phục", fontWeight = FontWeight.Medium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Tự sao lưu mỗi ngày")
            Text(
                "Lúc 0h, giữ 7 bản gần nhất" + if (lastAt > 0) " · bản mới nhất ${fmt.format(java.util.Date(lastAt))}" else "",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
            )
        }
        Switch(checked = auto, onCheckedChange = {
            if (it && prefs.backupTreeUri.isEmpty()) pickFolder.launch(null)
            else { auto = it; prefs.autoBackup = it }
        })
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Thư mục sao lưu")
            Text(folder, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
        TextButton(onClick = { pickFolder.launch(null) }) { Text(if (prefs.backupTreeUri.isEmpty()) "Chọn" else "Đổi") }
    }
    if (prefs.lastBackupError.isNotEmpty()) Text(prefs.lastBackupError, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { export.launch(Backup.fileName()) }) { Text("Xuất file sao lưu") }
        OutlinedButton(onClick = { import.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }) { Text("Nhập từ file") }
    }
    Text(
        "File sao lưu gồm mọi chương trình chuông, lịch khai giảng, nhạc chuông đã thêm và cài đặt. Nên chép file ra máy khác hoặc lên mạng. Đổi máy thì cài app rồi Nhập từ file.",
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
    )
    msg?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }

    importAsk?.let { (uri, s) ->
        AlertDialog(
            onDismissRequest = { importAsk = null },
            title = { Text("Nhập file sao lưu?") },
            text = {
                Text(
                    "File tạo lúc ${if (s.createdAt > 0) fmt.format(java.util.Date(s.createdAt)) else "không rõ"}: " +
                        "${s.programs} chương trình, ${s.bells} chuông, ${s.runs} lịch khai giảng, ${s.music} nhạc chuông đã thêm.\n\n" +
                        "Toàn bộ chuông, lịch và nhạc hiện có trong app sẽ bị thay bằng nội dung file này."
                )
            },
            confirmButton = {
                Button(onClick = {
                    importAsk = null
                    gate.require("Nhập file sao lưu cần mật khẩu.") {
                        scope.launch {
                            msg = try {
                                withContext(Dispatchers.IO) { Backup.importFrom(ctx, uri) }
                                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                                "Đã nhập file sao lưu."
                            } catch (e: Exception) { "Không nhập được: ${e.message ?: "lỗi không rõ"}" }
                        }
                    }
                }) { Text("Nhập") }
            },
            dismissButton = { TextButton(onClick = { importAsk = null }) { Text("Hủy") } },
        )
    }
    GateDialog(gate)
}
