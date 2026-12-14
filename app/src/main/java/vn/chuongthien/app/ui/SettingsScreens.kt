package vn.chuongthien.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Màn có cột cuộn, nền be (hoặc [bg], vd. nền trắng như mockup), thanh tiêu đề có nút quay lại. */
@Composable
fun PageScaffold(
    title: String, onBack: (() -> Unit)? = null, openDrawer: (() -> Unit)? = null, bg: Color = pal.surface2,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(containerColor = bg, topBar = { TopBar(title, openDrawer = openDrawer, onBack = onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
        )
    }
}

private fun themeName(m: Int) = when (m) { 1 -> tr("Sáng", "Light"); 2 -> tr("Tối", "Dark"); else -> tr("Theo máy", "Auto") }

/** Ghim màn hình đang bật trên máy chưa (máy không cho đọc thì coi như chưa bật). */
private fun pinningOn(ctx: android.content.Context): Boolean =
    try { Settings.System.getInt(ctx.contentResolver, "lock_to_app_enabled") == 1 } catch (_: Exception) { false }

/** Số lần chạm dòng Phiên bản để mở Quản trị; mở bằng lối này không hỏi mật khẩu. */
const val ADMIN_TAPS = 10

/** Cài đặt kiểu menu Android/Xiaomi: mỗi mục một dòng có biểu tượng, gom theo nhóm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(openDrawer: () -> Unit, themeMode: Int, onThemeChange: (Int) -> Unit, open: (Sub) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val resume = rememberResumeTick()
    var volume by remember { mutableFloatStateOf(prefs.volumePct.toFloat()) }
    var pickTheme by remember { mutableStateOf(false) }
    var pickLang by remember { mutableStateOf(false) }
    var pickSize by remember { mutableStateOf(false) }
    val todo = remember(resume) { Checks.items(ctx).count { !it.ok } }
    val music by AppDb.get(ctx).ringtones().observeAll().collectAsState(initial = emptyList())
    val asks = remember(resume) { prefs.askPassword }
    val gate = rememberGate()
    val (outText, outExt) = rememberOutputLine()

    GateDialog(gate)
    PageScaffold(tr("Cài đặt", "Settings"), openDrawer = openDrawer) {
        SettingGroup(null) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ico.Vol, null, tint = pal.accent, modifier = Modifier.size(20.dp))
                    Text(tr("Âm lượng chuông", "Bell volume"), Modifier.weight(1f).padding(start = 10.dp), color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    Text("${volume.toInt()}%", color = pal.title, fontWeight = FontWeight.Medium)
                }
                Slider(
                    value = volume, onValueChange = { volume = it }, valueRange = 10f..100f,
                    onValueChangeFinished = {
                        val v = volume
                        volume = prefs.volumePct.toFloat()
                        gate.require(Act.SOUND, soundSettingReason()) { prefs.volumePct = v.toInt(); volume = v }
                    },
                    colors = SliderDefaults.colors(thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.line2),
                    thumb = { Box(Modifier.size(22.dp).clip(CircleShape).background(pal.primary)) },
                )
                Muted(tr("Kêu cả khi máy để im lặng · kéo để chỉnh", "Rings even in silent mode · drag to adjust"), size = 12)
            }
        }
        SettingGroup(tr("Chuông", "Bells")) {
            SettingRow(Ico.Shield, tr("Khắc phục sự cố", "Troubleshooting"), if (todo > 0) tr("$todo việc", "$todo to do") else "",
                { open(Sub.Check()) }, danger = true, dot = todo > 0)
            SettingRow(Ico.Hist, tr("Lịch sử chuông", "Bell history"), onClick = { open(Sub.History) })
            SettingRow(Ico.Music, tr("Nhạc chuông", "Bell sounds"), tr("${music.size} nhạc", "${music.size} sounds"), { open(Sub.Ringtones) })
            SettingRow(Ico.Spk, tr("Loa và tai nghe", "Speakers and headphones"), if (outExt) outText else tr("Loa ngoài", "Phone speaker"), { open(Sub.Speaker) })
        }
        SettingGroup(tr("Hiển thị", "Display")) {
            SettingRow(Ico.Theme, tr("Giao diện", "Theme"), themeName(themeMode), { pickTheme = true })
            SettingRow(Ico.Globe, tr("Ngôn ngữ", "Language"), Lang.modeName(Lang.mode), { pickLang = true })
            SettingRow(Ico.TextSize, tr("Cỡ chữ", "Text size"), TextSize.names[TextSize.current], { pickSize = true })
        }
        SettingGroup(tr("Dữ liệu và bảo mật", "Data and security")) {
            SettingRow(Ico.Save, tr("Sao lưu và khôi phục", "Backup and restore"),
                if (prefs.autoBackup) tr("Tự động 0h", "Daily at 0:00") else tr("Đang tắt", "Off"), { open(Sub.Backup) })
            if (asks) SettingRow(Ico.Key, tr("Đổi mật khẩu quản trị", "Change admin password"), onClick = { open(Sub.ChangePw) })
            SettingRow(Ico.Pin, tr("Ghim màn hình", "Screen pinning"),
                if (remember(resume) { pinningOn(ctx) }) tr("Đã bật", "On") else tr("Chưa bật", "Off"), { open(Sub.Pin) })
        }
        var taps by remember { mutableIntStateOf(0) }
        var lastTap by remember { mutableLongStateOf(0L) }
        Text(
            "Vipassana Bell · " + tr("Phiên bản ", "Version ") + BuildConfig.VERSION_NAME,
            Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                val now = System.currentTimeMillis()
                taps = if (now - lastTap < 1500) taps + 1 else 1
                lastTap = now
                if (taps >= ADMIN_TAPS) { taps = 0; open(Sub.Admin) }
            }.padding(vertical = 18.dp),
            color = pal.ink3, fontSize = 12.sp, textAlign = TextAlign.Center,
        )
    }
    if (pickTheme) ChoiceDialog(tr("Giao diện", "Theme"), listOf(themeName(0), themeName(1), themeName(2)), themeMode, { pickTheme = false }) {
        onThemeChange(it); pickTheme = false
    }
    if (pickSize) AppDialog(tr("Cỡ chữ", "Text size"), { pickSize = false }, confirm = tr("Xong", "Done"), onConfirm = { pickSize = false }, dismiss = null) {
        TextSize.names.forEachIndexed { i, n ->
            RadioCard(i == TextSize.current, n, if (i == 1) tr("Mặc định", "Default") else null) { TextSize.set(ctx, i) }
        }
        Muted(tr("Xem trước:", "Preview:"), size = 12)
        Text(tr("04:30  Thiền sáng · còn 20 phút", "04:30  Morning sitting · in 20 min"), color = pal.title, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Muted(tr("Cỡ chữ đổi ngay trên mọi màn, cộng thêm với cỡ chữ của máy.", "Applies to every screen at once, on top of the phone's text size."), size = 12)
    }
    if (pickLang) ChoiceDialog(tr("Ngôn ngữ", "Language"), Lang.modes.map { Lang.modeName(it) }, Lang.modes.indexOf(Lang.mode), { pickLang = false }) {
        Lang.set(ctx, Lang.modes[it]); relabelApp(ctx); pickLang = false
    }
}

/** Danh sách chọn nhỏ (Giao diện, Ngôn ngữ). */
@Composable
fun ChoiceDialog(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AppDialog(title, onDismiss) {
        options.forEachIndexed { i, o -> RadioCard(i == selected, o, null) { onPick(i) } }
    }
}

private fun soundSettingReason() = tr("Đổi âm lượng hoặc loa phát cần mật khẩu quản trị.", "Changing the volume or output needs the admin password.")

/** Loa và tai nghe: Tắt loa ngoài, loa đang nối, phát thử 1 tiếng chuông. */
@Composable
fun SpeakerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val gate = rememberGate()
    val prefs = remember { Prefs(ctx) }
    var externalOnly by remember { mutableStateOf(prefs.externalOnly) }
    val (outText, outExt) = rememberOutputLine()
    val ringing by RingService.state.collectAsState()
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    GateDialog(gate)
    PageScaffold(tr("Loa và tai nghe", "Speakers and headphones"), onBack) {
        SettingGroup(null) {
            SettingRow(
                Ico.Hp, tr("Tắt loa ngoài", "Mute phone speaker"),
                sub = tr("Khi nối tai nghe dây hoặc Bluetooth thì chuông chỉ phát ra tai nghe hoặc loa Bluetooth. Mất kết nối thì quay lại phát ra loa ngoài.",
                    "With wired or Bluetooth audio connected, bells play only there. If it disconnects, the phone speaker is used again."),
                trailing = {
                    AppSwitch(externalOnly, { on ->
                        gate.require(Act.SOUND, soundSettingReason()) {
                            externalOnly = on; prefs.externalOnly = on
                            Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
                        }
                    })
                },
            )
            SettingRow(Ico.Bt, tr("Đang nối", "Connected"), if (outExt) outText else tr("Không có", "None"))
            SettingRow(Ico.Play, tr("Phát thử 1 tiếng chuông", "Play 1 bell strike"), ringing?.takeIf { it.preview }?.let { "${it.output} · ${it.audio}" } ?: "", {
                if (ringing != null) RingService.stop(ctx)
                else scope.launch { db.ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }?.let { RingService.preview(ctx, listOf(it.id)) } }
            })
        }
        Muted(
            if (externalOnly) tr("Không có tai nghe hay loa Bluetooth thì chuông vẫn kêu ở loa điện thoại để không mất chuông.",
                "Without headphones or a Bluetooth speaker the bell still rings on the phone speaker.")
            else tr("Chuông phát ra loa điện thoại; có tai nghe thì phát cả hai.", "Bells play on the phone speaker; with headphones they play on both."),
            Modifier.padding(horizontal = 6.dp), size = 13,
        )
    }
}

private val backupFmt get() = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault())

/** Sao lưu và khôi phục: tự sao lưu 0h khi dữ liệu đổi, thư mục, khôi phục bản tự sao lưu, xuất và nhập file. */
@Composable
fun BackupScreen(onBack: () -> Unit, onOpenRestore: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var auto by remember { mutableStateOf(prefs.autoBackup) }
    var folder by remember { mutableStateOf(Backup.folderLabel(ctx)) }
    var lastAt by remember { mutableLongStateOf(prefs.lastBackupAt) }
    var msg by remember { mutableStateOf<String?>(null) }
    var importAsk by remember { mutableStateOf<Pair<android.net.Uri, Backup.Summary>?>(null) }
    var autoCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(folder, lastAt) { autoCount = withContext(Dispatchers.IO) { Backup.autoList(ctx).size } }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        } catch (_: Exception) {}
        prefs.backupTreeUri = uri.toString()
        prefs.lastBackupHash = ""
        folder = Backup.folderLabel(ctx)
        if (!auto) { auto = true; prefs.autoBackup = true }
        scope.launch {
            val err = withContext(Dispatchers.IO) { Backup.auto(ctx) }
            lastAt = prefs.lastBackupAt
            msg = err ?: tr("Đã sao lưu vào thư mục vừa chọn.", "Backed up to the chosen folder.")
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            msg = try {
                withContext(Dispatchers.IO) { Backup.exportTo(ctx, uri) }
                lastAt = prefs.lastBackupAt
                tr("Đã xuất file sao lưu.", "Backup file exported.")
            } catch (e: Exception) { tr("Không xuất được file: ", "Could not export: ") + (e.message ?: "") }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                importAsk = uri to withContext(Dispatchers.IO) { Backup.summary(ctx, uri) }
            } catch (e: Exception) {
                msg = tr("File này không phải file sao lưu của app, hoặc đã hỏng.", "This is not a backup file of the app, or it is damaged.")
            }
        }
    }

    PageScaffold(tr("Sao lưu và khôi phục", "Backup and restore"), onBack) {
        SettingGroup(null) {
            SettingRow(
                Ico.Save, tr("Tự sao lưu mỗi ngày", "Daily auto backup"),
                sub = tr("Lúc 0h, chỉ lưu bản mới khi dữ liệu có thay đổi so với bản trước, giữ 7 bản gần nhất", "At 0:00, only when data changed since the last copy; keeps the latest 7") +
                    (if (lastAt > 0) tr(" · bản mới nhất ", " · latest ") + backupFmt.format(Date(lastAt)) else ""),
                trailing = {
                    AppSwitch(auto, {
                        if (it && prefs.backupTreeUri.isEmpty()) pickFolder.launch(null) else { auto = it; prefs.autoBackup = it }
                    })
                },
            )
            SettingRow(Ico.ListI, tr("Thư mục sao lưu", "Backup folder"), folder, { pickFolder.launch(null) })
            SettingRow(Ico.Hist, tr("Khôi phục bản tự sao lưu", "Restore an auto backup"), tr("$autoCount bản", "$autoCount copies"), onOpenRestore)
        }
        SettingGroup(tr("Sao lưu bằng file", "Backup with a file")) {
            SettingRow(Ico.Save, tr("Xuất file sao lưu", "Export backup file"), onClick = { export.launch(Backup.fileName()) })
            SettingRow(Ico.Down, tr("Nhập từ file", "Import from file"), onClick = { import.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) })
        }
        if (prefs.lastBackupError.isNotEmpty()) Text(prefs.lastBackupError, color = pal.danger, fontSize = 13.sp)
        msg?.let { Text(it, color = pal.gold, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
        Muted(
            tr("File sao lưu gồm mọi chương trình chuông, lịch khóa thiền, nhạc chuông đã thêm và cài đặt. Đổi máy thì cài app rồi Nhập từ file.",
                "The backup holds every bell program, course schedule, added sound and setting. On a new phone install the app and import the file."),
            Modifier.padding(horizontal = 6.dp), size = 12,
        )
    }

    importAsk?.let { (uri, s) ->
        ImportDialog(s, onDismiss = { importAsk = null }) {
            importAsk = null
            gate.require(Act.BACKUP_RESTORE, tr("Nhập file sao lưu cần mật khẩu quản trị.", "Importing a backup needs the admin password.")) {
                scope.launch {
                    msg = try {
                        withContext(Dispatchers.IO) { Backup.importFrom(ctx, uri) }
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        tr("Đã nhập file sao lưu.", "Backup imported.")
                    } catch (e: Exception) { tr("Không nhập được: ", "Import failed: ") + (e.message ?: "") }
                }
            }
        }
    }
    GateDialog(gate)
}

@Composable
private fun ImportDialog(s: Backup.Summary, onDismiss: () -> Unit, onOk: () -> Unit) {
    AppDialog(tr("Nhập file sao lưu?", "Import the backup?"), onDismiss, confirm = tr("Nhập file", "Import"), onConfirm = onOk) {
        Muted(
            tr("File lưu lúc ", "Saved at ") + (if (s.createdAt > 0) backupFmt.format(Date(s.createdAt)) else "?") + ": " +
                tr("${s.programs} chương trình, ${s.bells} chuông, ${s.runs} lịch khóa thiền, ${s.music} nhạc đã thêm.",
                    "${s.programs} programs, ${s.bells} bells, ${s.runs} courses, ${s.music} added sounds."),
        )
        Text(
            tr("Toàn bộ chương trình, lịch khóa thiền, nhạc đã thêm và cài đặt trên máy sẽ được thay bằng nội dung file.",
                "All programs, courses, added sounds and settings on this phone will be replaced by the file."),
            color = pal.danger, fontSize = 13.sp,
        )
    }
}

/** Khôi phục một trong 7 bản tự sao lưu ngay trong app. */
@Composable
fun RestoreScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var list by remember { mutableStateOf<List<Backup.AutoItem>?>(null) }
    var ask by remember { mutableStateOf<Pair<Backup.AutoItem, Backup.Summary>?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { list = withContext(Dispatchers.IO) { Backup.autoList(ctx) } }
    PageScaffold(tr("Khôi phục bản tự sao lưu", "Restore an auto backup"), onBack) {
        Muted(tr("App kiểm tra lúc 0h mỗi ngày, chỉ lưu bản mới khi dữ liệu có thay đổi, và giữ 7 bản gần nhất. Chọn một bản để khôi phục; cần mật khẩu quản trị.",
            "Checked daily at 0:00; a new copy is saved only when data changed, the latest 7 are kept. Pick one to restore; needs the admin password."), size = 13)
        val l = list
        if (l != null && l.isEmpty()) Muted(tr("Chưa có bản tự sao lưu nào. Bật Tự sao lưu và chọn thư mục trước.", "No auto backups yet. Turn on auto backup and choose a folder first."))
        SettingGroup(null) {
            l.orEmpty().forEach { item ->
                SettingRow(Ico.Save, backupFmt.format(Date(item.at)), sub = "%.1f MB".format(item.size / 1_048_576.0), trailing = {
                    SmallPill(tr("Khôi phục", "Restore"), {
                        scope.launch {
                            try { ask = item to withContext(Dispatchers.IO) { Backup.summary(ctx, item.uri) } }
                            catch (e: Exception) { msg = tr("Bản này đã hỏng, không đọc được.", "This copy is damaged.") }
                        }
                    }, bg = pal.chip, fg = pal.accent)
                })
            }
        }
        msg?.let { Text(it, color = pal.gold, fontSize = 13.sp) }
    }
    ask?.let { (item, s) ->
        ImportDialog(s, onDismiss = { ask = null }) {
            ask = null
            gate.require(Act.BACKUP_RESTORE, tr("Khôi phục bản sao lưu cần mật khẩu quản trị.", "Restoring needs the admin password.")) {
                scope.launch {
                    msg = try {
                        withContext(Dispatchers.IO) { Backup.importFrom(ctx, item.uri) }
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        tr("Đã khôi phục.", "Restored.")
                    } catch (e: Exception) { tr("Không khôi phục được: ", "Restore failed: ") + (e.message ?: "") }
                }
            }
        }
    }
    GateDialog(gate)
}

/** Đổi mật khẩu quản trị: phải nhập đúng mật khẩu hiện tại. */
@Composable
fun ChangePasswordScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val has = remember { Admin.hasPassword(ctx) }
    var cur by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var busy by remember { mutableStateOf(false) }
    PageScaffold(tr("Đổi mật khẩu quản trị", "Change admin password"), onBack) {
        if (has) PwField(cur, { cur = it; msg = null }, tr("Mật khẩu hiện tại", "Current password"))
        PwField(new1, { new1 = it; msg = null }, tr("Mật khẩu mới", "New password"))
        PwField(new2, { new2 = it; msg = null }, tr("Nhập lại mật khẩu mới", "Repeat new password"))
        msg?.let { (t, ok) -> Text(t, color = if (ok) pal.ok else pal.danger, fontSize = 14.sp) }
        PrimaryButton(if (busy) tr("Đang lưu…", "Saving…") else tr("Lưu mật khẩu mới", "Save new password"), {
            when {
                new1.length < 4 -> msg = tr("Mật khẩu mới cần ít nhất 4 ký tự", "At least 4 characters") to false
                new1 != new2 -> msg = tr("Hai lần nhập mật khẩu mới không giống nhau", "The two new passwords differ") to false
                else -> {
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) { if (has && !Admin.verify(ctx, cur)) false else { Admin.set(ctx, new1); true } }
                        busy = false
                        msg = if (ok) { cur = ""; new1 = ""; new2 = ""; tr("Đã lưu mật khẩu mới.", "New password saved.") to true }
                        else tr("Mật khẩu hiện tại không đúng", "Current password is wrong") to false
                    }
                }
            }
        }, enabled = !busy && new1.isNotEmpty() && (!has || cur.isNotEmpty()))
        SectionLabel(tr("Mật khẩu dùng khi", "The password is needed to"))
        SoftCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    tr("Dừng khóa đang chạy hoặc đổi sang khóa khác", "Stop the running course"),
                    tr("Đổi ngày đang ở của khóa đang chạy", "Change the current day of a course"),
                    tr("Sửa chương trình Khóa thiền", "Edit a course program"),
                    tr("Nhập file sao lưu đè lên dữ liệu hiện có", "Import a backup over current data"),
                ).forEach { Text("•  $it", color = pal.ink, fontSize = 14.sp) }
            }
        }
    }
}

/** Giữ app trên màn hình bằng Ghim màn hình của Android (thay cho khóa màn hình). */
@Composable
fun PinScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    val on = remember(resume) { pinningOn(ctx) }
    PageScaffold(tr("Giữ app trên màn hình", "Keep the app on screen"), onBack) {
        Muted(tr("Dùng khi để điện thoại ở hội trường: ghim app lên màn hình để không ai mở app khác hay vô tình tắt chuông. Chuông vẫn kêu bình thường.",
            "For a phone left in the hall: pin the app so nobody opens other apps or turns the bells off by accident. Bells ring as usual."))
        SectionLabel(tr("Cách ghim", "How to pin"))
        SoftCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    tr("Bật Ghim màn hình trong cài đặt của máy (nút bên dưới mở đúng chỗ).", "Turn on screen pinning in the phone settings (the button below opens it)."),
                    tr("Mở Vipassana Bell, vào màn ứng dụng gần đây, giữ biểu tượng app và chọn Ghim.", "Open Vipassana Bell, go to recent apps, hold the app icon and choose Pin."),
                    tr("Muốn bỏ ghim: giữ đồng thời nút Quay lại và nút Gần đây, rồi nhập mã khóa của máy.", "To unpin: hold Back and Recents together, then enter the phone's lock code."),
                ).forEach { Text("•  $it", color = pal.ink, fontSize = 14.sp) }
            }
        }
        PrimaryButton(tr("Mở cài đặt Ghim màn hình", "Open screen pinning settings"), {
            val intents = listOf(Intent("android.settings.SCREEN_PINNING_SETTINGS"), Intent(Settings.ACTION_SECURITY_SETTINGS))
            for (i in intents) { try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); break } catch (_: Exception) {} }
        })
        SettingGroup(null) {
            SettingRow(Ico.Pin, tr("Ghim màn hình", "Screen pinning"),
                sub = if (on) tr("Đang bật trên máy này", "On for this phone") else tr("Đang tắt trên máy này", "Off on this phone"),
                trailing = { Badge(if (on) tr("Đã bật", "On") else tr("Chưa bật", "Off"), bad = !on) })
        }
    }
}
