package vn.chuongthien.app.ui

import vn.chuongthien.app.data.Undo
import android.Manifest
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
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
import vn.chuongthien.app.shown
import vn.chuongthien.app.Lang
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Timeline
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import vn.chuongthien.app.data.Library
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

/** File vừa chọn ([sound], tên file gốc [file]) giống hệt nhạc [same] đã có (mục 16). */
private data class Dup(val sound: Ringtone, val file: String, val same: Ringtone)

/** Chép file nhạc vào bộ nhớ riêng của app để xóa file gốc vẫn kêu. */
private fun importOne(ctx: Context, uri: Uri): Ringtone? {
    val shown = displayName(ctx, uri)
    val base = shown.substringBeforeLast('.', shown)
    val ext = shown.substringAfterLast('.', "mp3").take(5)
    val safe = base.replace(Regex("[^\\p{L}\\p{N} _-]"), "_").take(60)
    val fileName = "${System.currentTimeMillis()}_$safe.$ext"
    val dest = File(RingService.musicDir(ctx), fileName)
    ctx.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { input.copyTo(it) } } ?: return null
    // Mục 24: không đọc được thời lượng từ thông tin file thì mở thử như lúc phát; chỉ báo lỗi khi file không phát được.
    val dur = vn.chuongthien.app.alarm.Maint.playableDuration(ctx, Uri.fromFile(dest))
    if (dur == null) {
        dest.delete()
        return null
    }
    return Ringtone(name = base, uri = "file:$fileName", durationMs = dur)
}

/** Nhạc chuông: hai nhóm Có sẵn và Đã thêm, mỗi nhạc ghi thời lượng; ô tìm; thêm nhạc thì đặt tên trước khi lưu. */
@Composable
fun RingtonesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val list by db.ringtones().observeAll().collectAsState(emptyList(), UiMain)
    val ringing by RingService.state.collectAsState(UiMain)
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    /** Nhạc đã thêm đang sửa (tên, file), kèm file mới vừa chọn (chưa lưu) và tên file gốc của nó. */
    var edit by remember { mutableStateOf<Ringtone?>(null) }
    var editFile by remember { mutableStateOf<Pair<Ringtone, String>?>(null) }
    var menuFor by remember { mutableLongStateOf(0L) }
    var delete by remember { mutableStateOf<Pair<Ringtone, Int>?>(null) }
    var query by remember { mutableStateOf("") }
    /** File vừa chọn đã chép vào app, chờ đặt tên hiển thị rồi lưu. */
    var pending by remember { mutableStateOf<Pair<Ringtone, String>?>(null) }
    /** File vừa chọn giống hệt nhạc đã có: hỏi trước khi thêm (mục 16, hộp M6). */
    var askDup by remember { mutableStateOf<Dup?>(null) }
    // Kho âm thanh (bản 1.3): danh sách trên mạng, nhóm đang mở, bài đang hỏi tải bằng dữ liệu di động.
    var listing by remember { mutableStateOf<Library.Listing?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    MainEffect(reload) { listing = Library.load(ctx) }
    val active by Library.active.collectAsState(UiMain)
    var openGroups by remember { mutableStateOf(setOf<String>()) }
    var askMetered by remember { mutableStateOf<Library.Item?>(null) }
    var askAll by remember { mutableStateOf<List<Library.Item>?>(null) }
    val libRows = list.filter { it.remoteKey != null && !it.remoteKey.startsWith(Library.OWN_PREFIX) && Library.downloaded(ctx, it) }
    val libCount = libRows.size
    val libBytes = remember(libRows) { libRows.sumOf { BellOps.musicFile(ctx, it)?.length() ?: 0L } }
    DisposableEffect(Unit) { onDispose { if (RingService.state.value?.preview == true) RingService.stop(ctx) } }
    val gate = rememberGate()
    val undo = LocalUndo.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch(UiMain) {
            val ok = mutableListOf<Pair<Ringtone, String>>()
            val bad = mutableListOf<String>()
            // Mục 16: file giống hệt nhạc đã có (so nội dung, không so tên).
            val dup = mutableListOf<Dup>()
            withContext(Dispatchers.IO) {
                uris.forEach { u ->
                    val r = try { importOne(ctx, u) } catch (_: Exception) { null }
                    val same = r?.let { BellOps.musicFile(ctx, it) }?.let { f -> try { BellOps.sameSound(ctx, f) } catch (_: Exception) { null } }
                    when {
                        r == null -> bad += displayName(ctx, u)
                        same != null -> dup += Dup(r, displayName(ctx, u), same)
                        else -> ok += r to displayName(ctx, u)
                    }
                }
            }
            if (ok.size == 1 && dup.isEmpty() && bad.isEmpty()) pending = ok.first()
            else if (ok.isEmpty() && dup.size == 1 && bad.isEmpty()) askDup = dup.first()
            else {
                withContext(Dispatchers.IO) { dup.forEach { d -> BellOps.musicFile(ctx, d.sound)?.delete() } }
                ok.forEach { db.ringtones().insert(it.first) }
                message = buildString {
                    if (ok.isNotEmpty()) append(tr("Đã thêm %d nhạc chuông.", "Added %d sounds.").format(ok.size))
                    if (dup.isNotEmpty()) append(tr(" Bỏ qua %d file đã có: ", " Skipped %d files already here: ").format(dup.size) + dup.joinToString(", ") { it.file } + ".")
                    if (bad.isNotEmpty()) append(tr(" Không đọc được: ", " Could not read: ") + bad.joinToString(", ") + tr(". File này không phải nhạc hoặc bị hỏng.", ". The file is not audio or is damaged."))
                }.trim()
            }
        }
    }

    // Chọn lại file cho nhạc đang sửa: chép vào app ngay, chỉ thay khi bấm Lưu (Hủy thì xóa bản chép).
    val repick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(UiMain) {
            val got = withContext(Dispatchers.IO) { try { importOne(ctx, uri) } catch (_: Exception) { null } }
            val name = withContext(Dispatchers.IO) { displayName(ctx, uri) }
            if (got == null) message = tr("Không đọc được: ", "Could not read: ") + name + tr(". File này không phải nhạc hoặc bị hỏng.", ". The file is not audio or is damaged.")
            else {
                editFile?.first?.let { old -> withContext(Dispatchers.IO) { BellOps.musicFile(ctx, old)?.delete() } }
                editFile = got to name
            }
        }
    }

    /** Một nhạc đã có trên máy. Nhạc tự thêm: chạm để sửa (tên, file), giữ lâu để chọn Sửa hoặc Xóa. Nhạc có sẵn không sửa, không xóa được. Bài kho: chỉ xóa (tải lại được). */
    val soundCard: @Composable (Ringtone) -> Unit = { r ->
        val playing = ringing?.preview == true && ringing?.track == r.label
        val own = Library.isOwn(r)
        val deleteIt = { gate.require(Act.RINGTONE_DELETE, tr("Xóa nhạc chuông cần mã PIN.", "Deleting a sound needs the PIN.")) { scope.launch(UiMain) { delete = r to BellOps.usesRingtone(ctx, r.id) } } }
        Box {
            SoftCard(
                onClick = if (own) ({ gate.require(Act.RINGTONE_EDIT, soundReason()) { edit = r } }) else null,
                onLongClick = if (r.builtIn) null else ({ menuFor = r.id }),
            ) {
                Row(Modifier.padding(start = 14.dp, end = 4.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.label, Modifier.weight(1f), color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    val encLabel = if (Library.isEncrypted(ctx, r.uri)) tr("Mã hóa · ", "Encrypted · ") else ""
                    Muted(encLabel + Timeline.length(r.durationMs), size = 13)
                    IconBtn(if (playing) Ico.Stop else Ico.Play, if (playing) tr("Dừng nghe thử", "Stop") else tr("Nghe thử", "Listen"),
                        { if (playing) RingService.stop(ctx) else RingService.preview(ctx, listOf(r.id), r.label) }, size = 18.dp)
                    if (own) IconBtn(Ico.Edit, tr("Sửa", "Edit"), { gate.require(Act.RINGTONE_EDIT, soundReason()) { edit = r } }, size = 18.dp)
                    if (!r.builtIn) IconBtn(Ico.Trash, tr("Xóa", "Delete"), deleteIt, tint = pal.danger, size = 18.dp)
                }
            }
            DropdownMenu(expanded = menuFor == r.id, onDismissRequest = { menuFor = 0L }, containerColor = pal.surface) {
                if (own) DropdownMenuItem(text = { Text(tr("Sửa tên hoặc file", "Edit name or file")) }, leadingIcon = { Icon(Ico.Edit, null, tint = pal.accent) },
                    onClick = { menuFor = 0L; gate.require(Act.RINGTONE_EDIT, soundReason()) { edit = r } })
                DropdownMenuItem(text = { Text(tr("Xóa nhạc chuông", "Delete sound"), color = pal.danger) }, leadingIcon = { Icon(Ico.Trash, null, tint = pal.danger) },
                    onClick = { menuFor = 0L; deleteIt() })
            }
        }
    }

    /** Một bài kho chưa có trên máy: tên, thời lượng và dung lượng; nút Tải về, hoặc phần trăm đang tải và nút Hủy, hoặc báo lỗi và Thử lại. */
    val libCard: @Composable (Library.Item) -> Unit = { item ->
        val p = active[item.key]
        val download = {
            Library.clearError(item.key)
            // Anh chốt 18/12/2026 (rà soát thu5, C6): tải bài từ kho chỉ thêm nhạc vào máy, không đổi chuông nào, nên không cần mật khẩu.
            if (Library.metered(ctx)) askMetered = item else Library.start(ctx, item)
        }
        SoftCard {
            Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = pal.ink2, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    Muted(listOfNotNull(
                        item.durationMs.takeIf { it > 0 }?.let { Timeline.length(it) },
                        item.size.takeIf { it > 0 }?.let { Library.size(it) },
                        if (item.encrypted) tr("Mã hóa", "Encrypted") else null,
                    ).joinToString(" · "), size = 13)
                    if (p?.error != null) Text(p.error, color = pal.danger, fontSize = 13.sp)
                }
                when {
                    p == null || p.error != null -> SmallPill(if (p?.error != null) tr("Thử lại", "Try again") else tr("Tải về", "Download"), download, bg = pal.chip, fg = pal.accent)
                    else -> {
                        Text("${p.percent}%", color = pal.accent, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                        IconBtn(Ico.X, tr("Hủy tải %s", "Cancel download of %s").format(item.title), { Library.cancel(item.key) }, tint = pal.ink2, size = 18.dp)
                    }
                }
            }
            if (p != null && p.error == null) LinearProgressIndicator(
                progress = { p.percent / 100f }, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 8.dp),
                color = pal.gold, trackColor = pal.line,
            )
        }
    }

    Scaffold(
        containerColor = pal.bg,
        topBar = { TopBar(tr("Nhạc chuông", "Bell sounds"), onBack = onBack) },
        floatingActionButton = { AddFab(tr("Thêm nhạc chuông", "Add sound"), { gate.require(Act.RINGTONE_EDIT, soundReason()) { picker.launch(arrayOf("audio/*")) } }) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "search") {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true, shape = RoundedCornerShape(12.dp),
                    placeholder = { Text(tr("Tìm nhạc chuông", "Search sounds"), color = pal.ink3) },
                    leadingIcon = { Icon(Ico.Search, null, tint = pal.ink3) }, modifier = Modifier.fillMaxWidth(),
                )
            }
            message?.let { m -> item(key = "msg") { InfoCard(m, icon = Ico.Music) } }
            val q = query.trim()
            val fq = Guide.fold(q)
            val match = { t: String -> q.isEmpty() || Guide.fold(t).contains(fq) }
            val byKey = list.filter { it.remoteKey != null }.associateBy { it.remoteKey!! }
            // Bản 1.3 (việc 12, 13) + bản 1.7: chia nhóm Chuông, các nhóm kho âm thanh (kể cả nhóm mới tạo trên web), Tự thêm; nhóm trống thì ẩn.
            listing?.takeIf { it.offline }?.let { l ->
                item(key = "offline") {
                    InfoCard(
                        if (l.groups.isEmpty()) tr("Chưa tải được danh sách kho âm thanh trên mạng. Kiểm tra mạng rồi bấm Thử lại.", "Could not load the online sound library. Check the connection, then tap Try again.")
                        else tr("Không có mạng: đang dùng danh sách kho âm thanh đã lưu lần trước.", "No connection: showing the sound library list saved last time."),
                        icon = Ico.Music, button = tr("Thử lại", "Try again"), onClick = { reload++ },
                    )
                }
            }
            Library.groupOrder(listing?.groups.orEmpty(), list).forEach { gid ->
                if (gid == Library.BELLS || gid == Library.OWN) {
                    val rs = list.filter { Library.groupOf(it) == gid && match(it.label) }
                    if (rs.isEmpty()) return@forEach
                    item(key = "h$gid") { SectionLabel(Library.groupName(gid), right = rs.size.toString()) }
                    // Nhạc tự thêm lấy từ cloud mà chưa có file (Q11): hiện nút Tải về như bài kho.
                    items(rs, key = { it.id }) { r -> if (Library.downloaded(ctx, r)) soundCard(r) else Library.itemFor(ctx, r)?.let { libCard(it) } ?: soundCard(r) }
                    if (gid == Library.BELLS && libCount > 0) item(key = "libsum") {
                        Muted(tr("Kho âm thanh trên mạng · đã tải %d bài, %s", "Online sound library · %d downloaded, %s").format(libCount, Library.size(libBytes)),
                            Modifier.padding(top = 8.dp), size = 13)
                    }
                } else {
                    val g = listing?.groups?.firstOrNull { it.id == gid }
                    val fromList = g?.items.orEmpty()
                    val extra = list.filter { Library.groupOf(it) == gid && fromList.none { i -> i.key == it.remoteKey } }
                    val total = fromList.size + extra.size
                    if (total == 0) return@forEach
                    val showList = fromList.filter { match(byKey[it.key]?.label ?: it.title) }
                    val showExtra = extra.filter { match(it.label) }
                    if (q.isNotEmpty() && showList.isEmpty() && showExtra.isEmpty()) return@forEach
                    val have = fromList.count { i -> byKey[i.key]?.let { Library.downloaded(ctx, it) } == true } + extra.count { Library.downloaded(ctx, it) }
                    val open = gid in openGroups || q.isNotEmpty()
                    item(key = "h$gid") {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .clickable { openGroups = if (gid in openGroups) openGroups - gid else openGroups + gid }
                                .semantics { contentDescription = (if (open) tr("Thu gọn ", "Collapse ") else tr("Mở ", "Open ")) + Library.groupName(gid, g?.name) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionLabel(Library.groupName(gid, g?.name), Modifier.weight(1f),
                                right = tr("đã tải %d/%d", "%d/%d downloaded").format(have, total) + if (open) "  ▴" else "  ▾")
                        }
                    }
                    // Tải hết cả nhóm một lần (1.6c, C9). Chỉ hiện khi đang mở nhóm và còn bài chưa có.
                    val lack = fromList.filter { i -> byKey[i.key]?.let { Library.downloaded(ctx, it) } != true }
                    if (open && q.isEmpty() && lack.size > 1) item(key = "all$gid") {
                        val run = lack.count { active[it.key]?.error == null && it.key in active }
                        if (run == lack.size) Muted(tr("Đang tải %d bài…", "Downloading %d sounds…").format(run), Modifier.padding(horizontal = 6.dp))
                        else OutlineButton(tr("Tải hết %d bài, %s", "Download all %d, %s").format(lack.size, Library.size(lack.sumOf { it.size })), {
                            if (Library.metered(ctx)) askAll = lack else lack.forEach { Library.start(ctx, it) }
                        }, icon = Ico.Download)
                    }
                    if (open) {
                        items(showList, key = { "k" + it.key }) { item ->
                            val r = byKey[item.key]
                            if (r != null && Library.downloaded(ctx, r)) soundCard(r) else libCard(item)
                        }
                        items(showExtra, key = { it.id }) { r -> soundCard(r) }
                    }
                }
            }
        }
    }

    askAll?.let { l ->
        AppDialog(tr("Đang dùng dữ liệu di động", "Using mobile data"), { askAll = null }, confirm = tr("Vẫn tải", "Download anyway"),
            dismiss = tr("Để sau", "Later"), onConfirm = { askAll = null; l.forEach { Library.start(ctx, it) } }) {
            Muted(tr("%d bài, khoảng %s. Tải bằng dữ liệu di động có thể tốn phí.", "%d sounds, about %s. Downloading over mobile data may cost money.").format(l.size, Library.size(l.sumOf { it.size })))
        }
    }
    askMetered?.let { item ->
        AppDialog(tr("Đang dùng dữ liệu di động", "Using mobile data"), { askMetered = null }, confirm = tr("Vẫn tải", "Download anyway"),
            dismiss = tr("Để sau", "Later"), onConfirm = { askMetered = null; Library.start(ctx, item) }) {
            Muted(tr("Bài %s có dung lượng khoảng %s. Tải bằng dữ liệu di động có thể tốn phí. Có Wi-Fi thì tải sẽ không hỏi lại.", "%s is about %s. Downloading over mobile data may cost money. On Wi-Fi the app will not ask.")
                .format(item.title, Library.size(item.size)))
        }
    }

    askDup?.let { d ->
        val size = remember(d.sound.uri) { BellOps.musicFile(ctx, d.sound)?.length() ?: 0L }
        AppDialog(tr("Nhạc này đã có", "This sound is already here"), {
            askDup = null
            scope.launch(Dispatchers.IO) { BellOps.musicFile(ctx, d.sound)?.delete() }
        }, confirm = tr("Vẫn thêm", "Add anyway"), onConfirm = {
            askDup = null
            pending = d.sound to d.file
        }) {
            Muted(tr("File \"%s\" giống hệt nhạc chuông \"%s\" đã có trong app.\n\nVẫn thêm thì máy giữ hai bản, tốn thêm %s.",
                "The file \"%s\" is the same as the sound \"%s\" already in the app.\n\nAdding it again keeps two copies and uses %s more.")
                .format(d.file, d.same.name, Library.size(size)))
        }
    }

    pending?.let { (r, file) ->
        var text by remember(r.uri) { mutableStateOf(r.name) }
        val size = remember(r.uri) { File(RingService.musicDir(ctx), r.uri.removePrefix("file:")).length() }
        AppDialog(tr("Thêm nhạc chuông", "Add sound"), {
            pending = null
            scope.launch(Dispatchers.IO) { File(RingService.musicDir(ctx), r.uri.removePrefix("file:")).delete() }
        }, confirm = tr("Lưu", "Save"), confirmEnabled = text.isNotBlank(), onConfirm = {
            pending = null
            scope.launch(UiMain) { db.ringtones().insert(r.copy(name = text.trim())) }
        }) {
            Text(file, color = pal.ink, fontWeight = FontWeight.Medium)
            Muted(Timeline.length(r.durationMs) + " · " + "%.0f MB".format(size / 1_048_576.0).let { if (size < 1_048_576) "%.0f KB".format(size / 1024.0) else it }, size = 13)
            SelectAllField(text, { text = it }, tr("Tên hiển thị", "Display name"))
            Muted(tr("App lưu một bản sao của file, nên xóa file gốc chuông vẫn kêu.", "The app keeps its own copy, so the bell still rings if the original file is deleted."), size = 13)
        }
    }

    edit?.let { r ->
        var text by remember(r.id) { mutableStateOf(r.name) }
        val staged = editFile
        val close = {
            edit = null
            editFile = null
            if (RingService.state.value?.preview == true) RingService.stop(ctx)
        }
        AppDialog(tr("Sửa nhạc chuông", "Edit sound"), {
            staged?.first?.let { f -> scope.launch(Dispatchers.IO) { BellOps.musicFile(ctx, f)?.delete() } }
            close()
        }, confirm = tr("Lưu", "Save"), confirmEnabled = text.isNotBlank(), onConfirm = {
            close()
            scope.launch(UiMain) {
                BellOps.updateRingtone(ctx, r, text.trim(), staged?.first)
                if (staged != null) Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            }
        }) {
            SelectAllField(text, { text = it }, tr("Tên hiển thị", "Display name"))
            Text(tr("File nhạc", "Sound file"), color = pal.ink2, fontSize = 12.5.sp)
            Text(staged?.second ?: r.uri.removePrefix("file:").substringAfter('_'), color = pal.ink, fontWeight = FontWeight.Medium)
            Muted(Timeline.length(staged?.first?.durationMs ?: r.durationMs) + if (staged != null) tr(" · file mới, bấm Lưu để thay", " · new file, tap Save to replace") else "", size = 13)
            OutlineButton(tr("Chọn file khác", "Choose another file"), { repick.launch(arrayOf("audio/*")) }, icon = Ico.Music)
            Muted(tr("Các chuông đang dùng nhạc này sẽ kêu bằng file mới.", "Bells using this sound will play the new file."), size = 13)
        }
    }

    GateDialog(gate)
    delete?.let { (r, used) ->
        AppDialog(tr("Xóa nhạc chuông %s?", "Delete sound %s?").format(r.label), { delete = null }, confirm = tr("Xóa", "Delete"), danger = true, dismiss = tr("Không xóa", "Keep"), onConfirm = {
            delete = null
            scope.launch(UiMain) {
                if (ringing?.preview == true && ringing?.track == r.label) RingService.stop(ctx)
                val snap = withContext(Dispatchers.IO) { Undo.deleteSound(ctx, r) }
                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                if (snap != null) undo?.offer(UndoState.Item(tr("Đã xóa nhạc chuông %s", "Sound %s deleted").format(r.label),
                    undo = { withContext(Dispatchers.IO) { Undo.restoreSound(ctx, snap) } }, commit = { Undo.commitSound(snap) }))
            }
        }) {
            Muted(
                if (used > 0) tr("Đang có %d chuông dùng nhạc này. Các chuông đó sẽ chuyển sang 1 tiếng chuông.", "%d bells use this sound. They will switch to 1 bell strike.").format(used)
                else tr("File nhạc sẽ bị xóa khỏi app.", "The sound file will be removed from the app."),
            )
        }
    }
}

private fun soundReason() = tr("Thêm hoặc sửa nhạc chuông cần mã PIN.", "Adding or editing a sound needs the PIN.")

// ───────────────────────── Kiểm tra độ tin cậy ─────────────────────────

@Composable
fun CheckScreen(onBack: () -> Unit, firstRun: Boolean = false, onHistory: (() -> Unit)? = null) {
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
    val doneCount = items.size - todo
    val pendingItems = items.filter { !it.ok }
    val okItems = items.filter { it.ok }
    Scaffold(containerColor = pal.bg, topBar = { TopBar(if (firstRun) tr("Thiết lập ban đầu", "First setup") else tr("Kiểm tra máy", "Phone check"), onBack = if (firstRun) null else onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Vòng tròn tiến độ (bố cục ảnh 14): thấy ngay số việc đã xong / tổng số việc.
            SoftCard {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        val trackCol = pal.line
                        val okCol = pal.ok
                        val ratio = if (items.isEmpty()) 1f else doneCount.toFloat() / items.size
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            val stroke = 5.dp.toPx()
                            drawCircle(trackCol, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
                            if (ratio > 0f) {
                                drawArc(
                                    color = okCol,
                                    startAngle = -90f,
                                    sweepAngle = 360f * ratio,
                                    useCenter = false,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                                )
                            }
                        }
                        Text("$doneCount/${items.size}", color = pal.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (todo > 0) tr("Còn %d việc", "%d left").format(todo) else tr("Máy sẵn sàng", "All set"),
                            color = if (todo > 0) pal.title else pal.ok, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                        )
                        Muted(
                            if (todo > 0)
                                if (firstRun) tr("Cho phép các mục dưới đây để chuông kêu đúng giờ, kể cả khi máy khóa màn hình hoặc để yên lâu.", "Allow the items below so bells ring on time, even when the phone is locked or idle for long.")
                                else tr("Chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu. App kiểm tra lại mỗi ngày.", "Bells may ring late or not at all when the phone sits idle. The app checks again every day.")
                            else
                                tr("Đã cho phép đủ. App kiểm tra lại mỗi ngày; mục nào bị máy tắt sẽ báo ở đầu màn hình \"Hôm nay\".", "All done. The app checks again every day; anything the phone turns off shows a warning at the top of the \"Today\" screen."),
                            size = 13,
                        )
                    }
                }
            }

            // Việc chưa xong đứng trên thành thẻ nổi rõ ràng có nút Cho phép.
            pendingItems.forEach { it ->
                SoftCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Ico.Warn, null, tint = pal.danger, modifier = Modifier.padding(top = 2.dp).size(19.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(it.title, color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Muted(it.sub, size = 12)
                            }
                        }
                        Row(Modifier.padding(start = 29.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallPill(it.button, {
                                if (it.kind == Checks.Kind.NOTIF && Build.VERSION.SDK_INT >= 33) {
                                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    Checks.open(ctx, it.kind)
                                    if (it.manual) opened = true
                                }
                            })
                            if (it.manual && opened) {
                                SmallPill(tr("Đã bật xong", "Done"), { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = true else prefs.autostartDone = true; refresh++ }, bg = pal.surface2, fg = pal.accent)
                            }
                        }
                    }
                }
            }

            // Việc đã xong thu gọn thành dòng nhỏ có dấu xanh bên dưới.
            if (okItems.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    okItems.forEach { it ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Ico.Shield, null, tint = pal.ok, modifier = Modifier.padding(end = 10.dp).size(18.dp))
                            Text(it.title, Modifier.weight(1f), color = pal.ink2, fontSize = 14.sp)
                            if (it.manual) {
                                TextButton(onClick = { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = false else prefs.autostartDone = false; refresh++ }) { Text(tr("Làm lại", "Redo")) }
                            }
                        }
                    }
                }
            }

            if (prefs.volumeCapPct > 0) InfoCard(
                tr("Lần kêu gần nhất, máy giới hạn âm lượng ở ${prefs.volumeCapPct}% (app đặt ${prefs.volumePct}%). Cách sửa: kết nối tai nghe/loa như lúc kêu, bấm phím tăng âm lượng và chọn Đồng ý ở cảnh báo âm lượng cao. Nếu máy đang bật Không làm phiền, cho phép ở mục phía trên.",
                    "Last time the phone allowed only ${prefs.volumeCapPct}% (app set ${prefs.volumePct}%). Connect the same headphones/speaker, press volume up and accept the high-volume warning once; if Do Not Disturb was on, grant the access above."),
                icon = Ico.Warn,
            )
            BatteryCard(resume)

            // Như mockup: Thử thật và Chạy thử nhanh là hai thẻ be, tiêu đề đậm bên trong.
            SoftCard { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Kiểm tra thực tế", "Real test on this phone"), color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            if (testAt > System.currentTimeMillis()) {
                Muted(tr("Chuông thử sẽ kêu lúc ${Scheduler.hhmm(testAt)}. Tắt màn hình và đặt máy xuống, chờ chuông kêu.", "The test bell will ring at ${Scheduler.hhmm(testAt)}. Turn the screen off, put the phone down and wait."))
                OutlineButton(tr("Hủy chuông thử", "Cancel test bell"), {
                    prefs.testAt = 0; testAt = 0
                    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
                })
            } else {
                Muted(
                    tr("Bấm nút, tắt màn hình và đặt máy xuống. Sau 2 phút chuông sẽ kêu và màn hình sáng lên.", "Tap the button, turn the screen off and put the phone down. After 2 minutes the bell rings and the screen lights up."),
                    size = 13,
                )
                PrimaryButton(tr("Thử chuông sau 2 phút", "Test a bell in 2 minutes"), {
                    val t = System.currentTimeMillis() + 2 * 60_000L
                    prefs.testAt = t; testAt = t
                    scope.launch(UiMain) { Scheduler.reschedule(ctx, Scheduler.Mode.PLAIN) }
                }, Modifier.fillMaxWidth(), soft = true)
            }
            } }

            SoftCard { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { QuickTestCard() } }
            if (onHistory != null) SettingGroup(null) {
                SettingRow(Ico.Hist, tr("Lịch sử chuông", "Bell history"), sub = tr("30 ngày gần đây: đã kêu, bị lỡ, ai dừng", "Last 30 days: rang, missed, stopped"), onClick = onHistory)
            }
            if (firstRun) {
                PrimaryButton(tr("Xong", "Done"), onBack)
                Muted(tr("Mục nào chưa cho phép vẫn xem lại được ở Cài đặt › Kiểm tra máy.", "Anything left can be done later in Settings › Phone check."), size = 12)
            }
        }
    }
}

@Composable
private fun BatteryCard(resume: Int) {
    val ctx = LocalContext.current
    val b = remember(resume) { Maint.battery(ctx) }
    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    MainEffect(resume) { next = Scheduler.computeNext(ctx) }
    val low = !b.charging && b.pct in 0 until 30
    SoftCard {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                if (low) Ico.Warn else Ico.Check, null,
                tint = if (low) pal.danger else pal.ok,
                modifier = Modifier.padding(end = 12.dp, top = 2.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        b.pct < 0 -> tr("Không đọc được mức pin", "Battery level unknown")
                        b.charging -> tr("Pin còn ${b.pct}%, đang cắm sạc", "Battery ${b.pct}%, charging")
                        else -> tr("Pin còn ${b.pct}% và chưa cắm sạc", "Battery ${b.pct}%, not charging")
                    },
                    color = pal.ink, fontWeight = FontWeight.Medium,
                )
                val n = next
                Muted(
                    if (low && n != null) tr("Hãy cắm sạc qua đêm để không lỡ chuông ${Scheduler.hhmm(n.at)}. App sẽ nhắc lại lúc 20:00.", "Charge overnight so the ${Scheduler.hhmm(n.at)} bell is not missed. The app reminds again at 20:00.")
                    else tr("Nên cắm sạc suốt khóa thiền. Pin dưới 30% mà chưa sạc, app sẽ nhắc lúc 20:00.", "Keep the phone charging during the course. Below 30% and not charging, the app reminds at 20:00."),
                    size = 13,
                )
            }
        }
    }
}

/** Nhãn một ngày ở Chạy thử nhanh: khóa thiền dùng tên ngày thật (Ngày -1, Ngày 0 hay tên tự đặt), không theo vị trí (mục 22). */
internal fun quickDayLabel(p: vn.chuongthien.app.data.Program, d: Int): String =
    if (p.isCourse) "${p.dayName(d)} · ${p.name}" else p.name

/** Chạy thử nhanh một ngày: phát lần lượt mọi chuông, mỗi chuông 5 giây. */
@Composable
private fun QuickTestCard() {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringing by RingService.state.collectAsState(UiMain)
    val gate = rememberGate()
    var ask by remember { mutableStateOf(false) }
    data class Opt(val label: String, val programId: Long, val day: Long, val count: Int)
    var opts by remember { mutableStateOf<List<Opt>>(emptyList()) }
    var sel by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    MainEffect(Unit) {
        val out = mutableListOf<Opt>()
        val today = java.time.LocalDate.now()
        val plan = Plan.on(ctx, today)
        out += Opt(Lang.shortDate(today) + " · " + plan.title, 0, today.toEpochDay(), Plan.bellsOn(ctx, today).size)
        db.programs().all().forEach { p ->
            for (d in 0 until p.dayCount) {
                val n = db.bells().day(p.id, d).count { it.enabled }
                out += Opt(quickDayLabel(p, d), p.id, d.toLong(), n)
            }
        }
        opts = out
    }
    Text(tr("Chạy thử nhanh một ngày", "Quick test of one day"), color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    Muted(
        tr("Phát lần lượt mọi chuông của một ngày, mỗi chuông 5 giây, đúng thứ tự và đúng loa. Dùng để kiểm tra nhạc trước ngày nhập khóa.", "Plays every bell of one day in order, 5 seconds each, through the right speaker. Use it to check the files before a course."),
        size = 13,
    )
    val o = opts.getOrNull(sel)
    Box {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.surface).border(1.dp, pal.line, RoundedCornerShape(12.dp)).clickable { open = true }) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(o?.let { tr("${it.label} · ${it.count} chuông", "${it.label} · ${it.count} bells") } ?: "…", Modifier.weight(1f), color = pal.ink, fontWeight = FontWeight.Medium)
                Icon(Ico.Down, null, tint = pal.ink3, modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            opts.forEachIndexed { i, x ->
                DropdownMenuItem(text = { Text(tr("${x.label} · ${x.count} chuông", "${x.label} · ${x.count} bells")) }, onClick = { sel = i; open = false })
            }
        }
    }
    val q = ringing?.quick.orEmpty()
    if (q.isNotEmpty()) {
        Text(tr("Chạy thử nhanh $q · ${ringing?.track} · qua ${ringing?.output}", "Quick test $q · ${ringing?.track} · through ${ringing?.output}"), color = pal.accent)
        OutlineButton(tr("Dừng chạy thử", "Stop test"), { RingService.stop(ctx) }, Modifier.fillMaxWidth())
    } else {
        val secs = (o?.count ?: 0) * 5
        PrimaryButton(
            tr("Chạy thử nhanh (khoảng ", "Quick test (about ") + (if (secs >= 60) tr("${secs / 60} phút ${secs % 60} giây", "${secs / 60} min ${secs % 60} s") else tr("$secs giây", "$secs s")) + ")",
            { if (!RingService.busy(ctx)) ask = true }, Modifier.fillMaxWidth(), enabled = (o?.count ?: 0) > 0, fill = false,
        )
    }
    // 1.6d (E1): kêu cả loạt ra loa nên hỏi lại, đã đặt PIN thì hỏi PIN.
    if (ask && o != null) AppDialog(tr("Chạy thử nhanh?", "Run the quick test?"), { ask = false }, confirm = tr("Chạy thử", "Run"), onConfirm = {
        ask = false
        gate.pin(tr("Nhập mã PIN để chạy thử.", "Enter the PIN to run the test.")) { RingService.quickTest(ctx, o.programId, o.day) }
    }) { Muted(tr("Loa sẽ kêu ngay %d chuông liền nhau, mọi người đều nghe thấy.", "%d bells will play right now, one after another. Everyone will hear them.").format(o.count)) }
    GateDialog(gate)
}

// ───────────────────────── Lịch sử chuông ─────────────────────────

/** Nhãn ngắn bên phải mỗi dòng Lịch sử chuông: màu xanh (đã kêu), đỏ (lỡ, không kêu) hoặc be (còn lại), như mockup. */
private enum class Tone { GOOD, BAD, PLAIN }

private fun statusBadge(h: HistoryEntry): Pair<String, Tone> = when (h.status) {
    "played", "replaced" -> tr("Đã kêu", "Rang") to Tone.GOOD
    "stopped" -> tr("Đã dừng", "Stopped") to Tone.PLAIN
    "missed" -> tr("Bị lỡ", "Missed") to Tone.BAD
    "failed" -> tr("Không kêu", "Failed") to Tone.BAD
    // Mục 21 (bản 1.3.1): máy tắt app khi chuông đang kêu.
    "interrupted" -> tr("Bị ngắt giữa chừng", "Cut off") to Tone.BAD
    "off" -> tr("Đã tắt", "Off") to Tone.PLAIN
    "course" -> tr("Khóa thiền", "Course") to Tone.PLAIN
    "program" -> tr("Mẫu khóa", "Template") to Tone.PLAIN
    // Bản 1.4 (R8): Bell Remote đổi chương trình, chuông.
    "remote" -> tr("Đã đổi từ xa", "Changed remotely") to Tone.PLAIN
    else -> h.status to Tone.PLAIN
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val list by db.history().observeRecent().collectAsState(null, UiMain)
    val today = remember { java.time.LocalDate.now() }
    // Chỉ xem chuông lỡ, không kêu, bị ngắt (1.6c, C11).
    var onlyBad by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    Scaffold(containerColor = pal.bg, topBar = { TopBar(tr("Lịch sử chuông", "Bell history"), onBack = onBack) }) { pad ->
        val sorted = list.orEmpty().filter { !onlyBad || statusBadge(it).second == Tone.BAD }.sortedByDescending { it.scheduledAt }
        val groups = sorted.groupBy { Instant.ofEpochMilli(it.scheduledAt).atZone(ZoneId.systemDefault()).toLocalDate() }
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(key = "intro") {
                Muted(tr("Ghi lại 30 ngày gần nhất: chuông đã kêu, bị lỡ hay bị dừng, phát ra loa nào.", "Keeps the last 30 days: bells that rang, were missed or stopped, and which speaker played them."), size = 13)
            }
            if (!list.isNullOrEmpty()) item(key = "loc") {
                Box(Modifier.padding(top = 10.dp)) { Segmented(listOf(tr("Tất cả", "All"), tr("Lỡ, không kêu, bị ngắt", "Missed, failed, cut off")), if (onlyBad) 1 else 0) { onlyBad = it == 1 } }
            }
            if (list != null && sorted.isEmpty()) item(key = "empty") { Muted(if (onlyBad && !list.isNullOrEmpty()) tr("Không có chuông nào bị lỡ, không kêu hay bị ngắt.", "No bells were missed, failed or cut off.") else tr("Chưa có chuông nào kêu.", "No bells have rung yet."), Modifier.padding(vertical = 24.dp)) }
            groups.forEach { (day, entries) ->
                item(key = "d$day") {
                    SectionLabel(Lang.shortDate(day))
                }
                // Như mockup: các dòng kẻ ngang trên nền trắng, giờ bên trái, nhãn màu bên phải.
                items(entries, key = { it.id }) { h ->
                    val (badge, tone) = statusBadge(h)
                    Column {
                        Row(Modifier.padding(horizontal = 2.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(Scheduler.hhmm(h.scheduledAt), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.widthIn(min = 56.dp).padding(end = 8.dp))
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                // Chữ lưu cả hai thứ tiếng: hiện theo ngôn ngữ app đang dùng, cả dòng cũ (lỗi anh báo 16/12).
                                Text(vn.chuongthien.app.data.Names.historyBell(h.bellName), color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                val line = listOf(h.output, h.detail).map { shown(it) }.filter { it.isNotEmpty() }.joinToString(" · ")
                                if (line.isNotEmpty()) Muted(line, size = 12)
                            }
                            Badge(badge, bad = tone == Tone.BAD, good = tone == Tone.GOOD)
                        }
                        HorizontalDivider(color = pal.line)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Cài đặt ─────────────────────────
