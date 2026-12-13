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

/** File nhạc vừa chép vào app, chờ đặt tên rồi lưu (mockup 38). */
private class Pending(val file: File, val shown: String, val durMs: Long, val bytes: Long)

/** Chép file nhạc vào bộ nhớ riêng của app để xóa file gốc vẫn kêu; null nếu không phải nhạc. */
private fun copyIn(ctx: Context, uri: Uri): Pending? {
    val shown = displayName(ctx, uri)
    val base = shown.substringBeforeLast('.', shown)
    val ext = shown.substringAfterLast('.', "mp3").take(5)
    val safe = base.replace(Regex("[^\\p{L}\\p{N} _-]"), "_").take(60)
    val dest = File(RingService.musicDir(ctx), "${System.currentTimeMillis()}_$safe.$ext")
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
    return Pending(dest, shown, dur, dest.length())
}

/** Thời lượng kiểu 0:12, 46:00, 1:05:30. */
fun durText(ms: Long): String {
    if (ms <= 0) return ""
    val t = (ms + 500) / 1000
    val h = t / 3600
    return if (h > 0) "%d:%02d:%02d".format(h, (t % 3600) / 60, t % 60) else "%d:%02d".format(t / 60, t % 60)
}

private fun sizeText(bytes: Long): String = when {
    bytes >= 1_000_000 -> "${(bytes + 500_000) / 1_000_000} MB"
    else -> "${((bytes + 999) / 1000).coerceAtLeast(1)} KB"
}

/** Bỏ dấu tiếng Việt để tìm "bai thien" ra "Bài thiền". */
private fun plain(s: String): String =
    java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('đ', 'd')

@Composable
fun RingtonesScreen(openDrawer: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val list by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf<Ringtone?>(null) }
    var delete by remember { mutableStateOf<Pair<Ringtone, Int>?>(null) }
    var pending by remember { mutableStateOf<Pending?>(null) }

    // Nhạc đang phát thử: tắt dấu khi phát xong hoặc bị dừng
    var playing by remember { mutableStateOf<Long?>(null) }
    val ring by RingService.state.collectAsState()
    var sawPreview by remember { mutableStateOf(false) }
    LaunchedEffect(ring) {
        if (ring?.preview == true) sawPreview = true
        else if (sawPreview) { playing = null; sawPreview = false }
    }
    DisposableEffect(Unit) { onDispose { if (playing != null) RingService.stop(ctx) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val p = withContext(Dispatchers.IO) { try { copyIn(ctx, uri) } catch (_: Exception) { null } }
            if (p == null) message = "Không đọc được file ${displayName(ctx, uri)}. File này không phải nhạc hoặc bị hỏng."
            else { message = null; pending = p }
        }
    }

    val q = plain(query.trim())
    val shown = if (q.isEmpty()) list else list.filter { plain(it.name).contains(q) }
    Scaffold(
        containerColor = Tok.bg,
        topBar = { TopBar("Nhạc chuông", openDrawer) },
        floatingActionButton = { LabelFab("Thêm nhạc chuông", { picker.launch(arrayOf("audio/*")) }) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        ) {
            item {
                MText(
                    query, { query = it }, Modifier.fillMaxWidth(), placeholder = "Tìm nhạc chuông",
                    trailing = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Ic.Close, "Xóa chữ tìm", Modifier.size(18.dp), tint = Tok.ink3) }
                        else Icon(Ic.Search, null, Modifier.size(18.dp), tint = Tok.ink3)
                    },
                )
            }
            message?.let { m -> item { Mut(m, Modifier.padding(top = 10.dp), color = Tok.danger) } }
            val groups = listOf("Có sẵn" to shown.filter { it.builtIn }, "Đã thêm" to shown.filter { !it.builtIn })
            groups.forEach { (head, rs) ->
                if (rs.isEmpty() && (head == "Có sẵn" || q.isNotEmpty())) return@forEach
                item(key = "h$head") { Sec(head, rs.size.toString(), Modifier.padding(top = 12.dp, bottom = 2.dp)) }
                if (rs.isEmpty()) item(key = "e$head") {
                    Mut("Chưa có nhạc nào. Bấm Thêm nhạc chuông để chọn file nhạc trong máy.", Modifier.padding(vertical = 10.dp))
                }
                items(rs, key = { it.id }) { r ->
                    val on = playing == r.id
                    LRow(r.name, durText(r.durationMs), trailing = {
                        IconButton(onClick = {
                            if (on) { RingService.stop(ctx); playing = null }
                            else { playing = r.id; sawPreview = false; RingService.preview(ctx, r.id) }
                        }) { Icon(if (on) Ic.Stop else Ic.Play, if (on) "Dừng phát thử" else "Phát thử", Modifier.size(20.dp), tint = Tok.accent) }
                        if (!r.builtIn) {
                            IconButton(onClick = { rename = r }) { Icon(Ic.Edit, "Đổi tên", Modifier.size(20.dp), tint = Tok.accent) }
                            IconButton(onClick = { scope.launch { delete = r to BellOps.usesRingtone(ctx, r.id) } }) {
                                Icon(Ic.Trash, "Xóa", Modifier.size(20.dp), tint = Tok.danger)
                            }
                        }
                    })
                }
            }
            if (q.isNotEmpty() && shown.isEmpty()) item { Mut("Không có nhạc nào tên như vậy.", Modifier.padding(top = 14.dp)) }
        }
    }

    pending?.let { p -> AddRingtoneSheet(p, onDone = { pending = null }) }

    rename?.let { r ->
        var text by remember(r.id) { mutableStateOf(r.name) }
        MDialog(
            onDismiss = { rename = null },
            title = "Đổi tên nhạc chuông",
            buttons = {
                PBtn("Hủy", { rename = null }, kind = BK.GHOST)
                PBtn("Lưu", {
                    val n = text.trim()
                    rename = null
                    if (n.isNotEmpty() && n != r.name) scope.launch { db.ringtones().update(r.copy(name = n)) }
                }, enabled = text.isNotBlank())
            },
        ) { MField("Tên hiển thị") { MText(text, { text = it }) } }
    }

    delete?.let { (r, used) ->
        MDialog(
            onDismiss = { delete = null },
            title = "Xóa nhạc chuông ${r.name}?",
            buttons = {
                PBtn("Không xóa", { delete = null }, kind = BK.GHOST)
                PBtn("Xóa", {
                    delete = null
                    if (playing == r.id) { RingService.stop(ctx); playing = null }
                    scope.launch {
                        val fallback = db.ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }
                        BellOps.replaceRingtone(ctx, r.id, fallback?.id ?: 0)
                        db.ringtones().delete(r)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        withContext(Dispatchers.IO) { File(RingService.musicDir(ctx), r.uri.removePrefix("file:")).delete() }
                    }
                }, kind = BK.DANGER)
            },
        ) {
            Mut(
                if (used > 0) "Đang có $used chuông dùng nhạc này. Các chuông đó sẽ chuyển sang 1 tiếng chuông."
                else "File nhạc sẽ bị xóa khỏi app.",
                size = 14f,
            )
        }
    }
}

/** Mockup 38: sau khi chọn file, đặt tên, nghe thử, xem thời lượng rồi lưu. */
@Composable
private fun AddRingtoneSheet(p: Pending, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(p) { mutableStateOf(p.shown.substringBeforeLast('.', p.shown)) }
    var saved by remember(p) { mutableStateOf(false) }
    var player by remember(p) { mutableStateOf<android.media.MediaPlayer?>(null) }
    fun stopPlay() { player?.let { try { it.stop() } catch (_: Exception) {}; it.release() }; player = null }
    DisposableEffect(p) {
        onDispose {
            stopPlay()
            if (!saved) p.file.delete()
        }
    }
    val cancel = { stopPlay(); onDone() }
    MSheet(onDismiss = cancel) {
        H3("Thêm nhạc chuông")
        InputBox(onClick = {
            if (player != null) stopPlay()
            else try {
                val mp = android.media.MediaPlayer()
                mp.setDataSource(p.file.absolutePath)
                mp.setOnCompletionListener { if (player === it) stopPlay() }
                mp.prepare()
                mp.start()
                player = mp
            } catch (_: Exception) { stopPlay() }
        }) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(p.shown, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Tok.ink, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Mut("${durText(p.durMs)} · ${sizeText(p.bytes)}", size = 12.5f)
            }
            Icon(if (player != null) Ic.Stop else Ic.Play, if (player != null) "Dừng nghe thử" else "Nghe thử", Modifier.size(20.dp), tint = Tok.accent)
        }
        MField("Tên hiển thị") { MText(name, { name = it }) }
        Mut("App chép file vào bộ nhớ riêng, xóa file gốc trong máy chuông vẫn kêu.", size = 12.5f)
        BRow {
            PBtn("Hủy", cancel, kind = BK.GHOST)
            PBtn("Lưu", {
                stopPlay()
                saved = true
                val n = name.trim()
                scope.launch {
                    AppDb.get(ctx).ringtones().insert(Ringtone(name = n, uri = "file:${p.file.name}", durationMs = p.durMs))
                    onDone()
                }
            }, enabled = name.isNotBlank())
        }
    }
}
