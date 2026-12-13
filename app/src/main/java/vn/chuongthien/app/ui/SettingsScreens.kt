package vn.chuongthien.app.ui

import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Output
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Prefs

// ───────────────────────── Cài đặt (mockup 19) ─────────────────────────

@Composable
private fun Chev() = Icon(Ic.Chev, null, Modifier.size(18.dp), tint = Tok.ink3)

/** Thiết bị đang nối (tai nghe dây, USB, Bluetooth), cập nhật khi cắm / rút. */
@Composable
private fun rememberConnected(): AudioDeviceInfo? {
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
        Output.externalDevices(ctx.getSystemService(AudioManager::class.java)).firstOrNull()
    }
}

@Composable
fun SettingsScreen(
    openDrawer: () -> Unit,
    onThemeChange: (Int) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenCheck: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenChangePw: () -> Unit,
    onOpenRestore: () -> Unit,
    onOpenPin: () -> Unit,
) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    var externalOnly by remember { mutableStateOf(prefs.externalOnly) }
    var volume by remember { mutableFloatStateOf(prefs.volumePct.toFloat()) }
    var theme by remember { mutableIntStateOf(prefs.themeMode) }
    val dev = rememberConnected()
    val resume = rememberResumeTick()
    val todo = remember(resume) { Checks.items(ctx).count { !it.ok } }

    Scaffold(containerColor = Tok.bg, topBar = { TopBar("Cài đặt", openDrawer) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Sec("Giao diện")
            Seg(listOf("Theo máy", "Sáng", "Tối"), theme, { theme = it; onThemeChange(it) })

            Sec("Chuông", modifier = Modifier.padding(top = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Ic.Vol, null, Modifier.size(20.dp), tint = Tok.accent)
                Slider(
                    value = volume, onValueChange = { volume = it }, valueRange = 10f..100f, steps = 8,
                    onValueChangeFinished = { prefs.volumePct = volume.toInt() },
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = Tok.primary, activeTrackColor = Tok.primary, inactiveTrackColor = Tok.line,
                        activeTickColor = Tok.onPrimary, inactiveTickColor = Tok.ink3,
                    ),
                )
                Text("${volume.toInt()}%", fontWeight = FontWeight.SemiBold, color = Tok.ink)
            }
            Mut("Âm lượng chuông · kêu cả khi máy để im lặng", size = 12f)
            LRow(
                "Tắt loa ngoài",
                "Khi điện thoại đang nối tai nghe dây hoặc Bluetooth thì máy sẽ tắt loa ngoài, chuông chỉ phát ra tai nghe hoặc loa Bluetooth. Mất kết nối hoặc rút dây thì chuông phát ra loa ngoài.",
                trailing = {
                    MSwitch(externalOnly, {
                        externalOnly = it; prefs.externalOnly = it
                        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
                    })
                },
                divider = false,
            )
            Row(
                Modifier.clip(Pill).background(Tok.chip).padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(if (dev != null && Output.isBluetooth(dev)) Ic.Bt else Ic.Hp, null, Modifier.size(16.dp), tint = Tok.accent)
                Text(
                    if (dev != null) "Đang nối: ${Output.label(dev)}" else "Chưa nối tai nghe hay loa Bluetooth",
                    fontSize = 13.sp, color = Tok.ink,
                )
            }
            PBtn("Phát thử 1 tiếng chuông", {
                scope.launch {
                    val id = AppDb.get(ctx).ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }?.id
                    if (id != null) RingService.preview(ctx, id)
                }
            }, Modifier.fillMaxWidth(), kind = BK.OUT, icon = Ic.Play)

            BackupSection(onOpenRestore)

            Sec("Bảo mật", modifier = Modifier.padding(top = 10.dp))
            LRow("Đổi mật khẩu quản trị", "Cần nhập mật khẩu hiện tại", onClick = onOpenChangePw, trailing = { Chev() })

            Sec("Khác", modifier = Modifier.padding(top = 10.dp))
            LRow(
                "Khắc phục sự cố", if (todo > 0) "Còn $todo việc cần làm" else "Đã làm đủ, chuông kêu đúng giờ",
                onClick = onOpenCheck, titleColor = Tok.ink, trailing = { Chev() },
            )
            LRow("Lịch sử chuông", "Chuông đã kêu, chuông bị lỡ", onClick = onOpenHistory, trailing = { Chev() })
            LRow("Giữ app trên màn hình", "Ghim màn hình khi để máy ở hội trường", onClick = onOpenPin, trailing = { Chev() }, divider = false)

            // Chạm 7 lần vào dòng phiên bản: vào thẳng Quản trị, không hiện câu đếm
            var taps by remember { mutableIntStateOf(0) }
            var lastTap by remember { mutableLongStateOf(0L) }
            Text(
                "Vipassana Bell · Phiên bản ${BuildConfig.VERSION_NAME}",
                Modifier.fillMaxWidth().clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                ) {
                    val now = System.currentTimeMillis()
                    taps = if (now - lastTap < 1500) taps + 1 else 1
                    lastTap = now
                    if (taps >= 7) { taps = 0; onOpenAdmin() }
                }.padding(vertical = 16.dp),
                fontSize = 12.5.sp, color = Tok.ink3, textAlign = TextAlign.Center,
            )
        }
    }
}

// ───────────────────────── Sao lưu và khôi phục ─────────────────────────

@Composable
private fun BackupSection(onOpenRestore: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var auto by remember { mutableStateOf(prefs.autoBackup) }
    var folder by remember { mutableStateOf(Backup.folderLabel(ctx)) }
    var hasFolder by remember { mutableStateOf(prefs.backupTreeUri.isNotEmpty()) }
    var lastAt by remember { mutableLongStateOf(prefs.lastBackupAt) }
    var msg by remember { mutableStateOf<String?>(null) }
    var importAsk by remember { mutableStateOf<Pair<android.net.Uri, Backup.Summary>?>(null) }
    val fmt = remember { java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()) }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {}
        prefs.backupTreeUri = uri.toString()
        folder = Backup.folderLabel(ctx)
        hasFolder = true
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
            } catch (e: Exception) { msg = "File này không phải file sao lưu của app, hoặc đã hỏng." }
        }
    }

    Sec("Sao lưu và khôi phục", modifier = Modifier.padding(top = 10.dp))
    LRow(
        "Tự sao lưu mỗi ngày",
        "Lúc 0h, giữ 7 bản gần nhất" + if (lastAt > 0) " · bản mới nhất ${fmt.format(java.util.Date(lastAt))}" else "",
        trailing = {
            MSwitch(auto, {
                if (it && prefs.backupTreeUri.isEmpty()) pickFolder.launch(null)
                else { auto = it; prefs.autoBackup = it }
            })
        },
    )
    LRow("Thư mục sao lưu", folder, onClick = { pickFolder.launch(null) }, trailing = { Chev() })
    if (prefs.lastBackupError.isNotEmpty()) Mut(prefs.lastBackupError, color = Tok.danger)
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PBtn("Xuất file sao lưu", { export.launch(Backup.fileName()) }, Modifier.weight(1f))
        PBtn("Nhập từ file", { import.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }, Modifier.weight(1f), kind = BK.OUT)
    }
    LRow(
        "Khôi phục bản tự sao lưu",
        if (hasFolder) "Chọn lại một trong 7 bản gần nhất" else "Chưa chọn thư mục sao lưu",
        onClick = if (hasFolder) onOpenRestore else ({ pickFolder.launch(null) }),
        trailing = { Chev() },
        divider = false,
    )
    msg?.let { Mut(it, color = Tok.accent) }

    importAsk?.let { (uri, s) ->
        MDialog(
            onDismiss = { importAsk = null },
            title = "Nhập file sao lưu?",
            buttons = {
                PBtn("Hủy", { importAsk = null }, kind = BK.GHOST)
                PBtn("Nhập", {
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
                }, kind = BK.DANGER)
            },
        ) {
            Mut(
                "File tạo lúc ${if (s.createdAt > 0) fmt.format(java.util.Date(s.createdAt)) else "không rõ"}: " +
                    "${s.programs} chương trình, ${s.bells} chuông, ${s.runs} lịch khóa thiền, ${s.music} nhạc chuông đã thêm.",
                size = 14f,
            )
            Mut("Toàn bộ chuông, lịch và nhạc hiện có trong app sẽ bị thay bằng nội dung file này.", size = 14f, color = Tok.danger)
        }
    }
    GateDialog(gate)
}

// ───────────────────────── Khôi phục bản tự sao lưu (mockup 44) ─────────────────────────

@Composable
fun RestoreScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var rows by remember { mutableStateOf<List<Pair<android.net.Uri, Backup.Summary?>>?>(null) }
    var ask by remember { mutableStateOf<Pair<android.net.Uri, String>?>(null) }
    var msg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val fmt = remember { java.text.SimpleDateFormat("dd/MM/yyyy · HH:mm", java.util.Locale.getDefault()) }
    LaunchedEffect(Unit) {
        rows = withContext(Dispatchers.IO) {
            Backup.autoFiles(ctx).map { u -> u to (try { Backup.summary(ctx, u) } catch (_: Exception) { null }) }
        }
    }
    fun title(u: android.net.Uri, s: Backup.Summary?): String =
        if (s != null && s.createdAt > 0) fmt.format(java.util.Date(s.createdAt))
        else u.lastPathSegment?.substringAfterLast('/')?.removePrefix(Backup.PREFIX)?.removeSuffix(".zip") ?: "Bản sao lưu"

    Scaffold(containerColor = Tok.bg, topBar = { TopBar("Khôi phục bản tự sao lưu", onBack = onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Mut("App tự sao lưu lúc 0h mỗi ngày và giữ 7 bản gần nhất. Chọn một bản để khôi phục; cần mật khẩu quản trị.")
            msg?.let { (t, ok) -> if (ok) OkCard(t) else Mut(t, color = Tok.danger) }
            val list = rows
            when {
                list == null -> Mut("Đang đọc thư mục sao lưu…", Modifier.padding(top = 10.dp))
                list.isEmpty() -> Mut("Chưa có bản tự sao lưu nào trong thư mục ${Backup.folderLabel(ctx)}.", Modifier.padding(top = 10.dp))
                else -> list.forEachIndexed { i, (u, s) ->
                    val t = title(u, s)
                    LRow(
                        t,
                        if (s != null) "${s.programs} chương trình · ${s.runs} lịch · ${s.music} nhạc" else "Không đọc được bản này",
                        trailing = {
                            PBtn("Khôi phục", { ask = u to t }, kind = BK.OUT, size = 0, enabled = s != null)
                        },
                        divider = i < list.size - 1,
                    )
                }
            }
        }
    }

    ask?.let { (u, t) ->
        MDialog(
            onDismiss = { ask = null },
            title = "Khôi phục bản $t?",
            buttons = {
                PBtn("Hủy", { ask = null }, kind = BK.GHOST)
                PBtn("Khôi phục", {
                    ask = null
                    gate.require("Khôi phục bản sao lưu cần mật khẩu.") {
                        scope.launch {
                            msg = try {
                                withContext(Dispatchers.IO) { Backup.importFrom(ctx, u) }
                                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                                "Đã khôi phục bản $t." to true
                            } catch (e: Exception) { "Không khôi phục được: ${e.message ?: "lỗi không rõ"}" to false }
                        }
                    }
                }, kind = BK.DANGER)
            },
        ) { Mut("Toàn bộ chuông, lịch và nhạc hiện có trong app sẽ bị thay bằng bản sao lưu này.", size = 14f) }
    }
    GateDialog(gate)
}

// ───────────────────────── Đổi mật khẩu quản trị (mockup 19a) ─────────────────────────

@Composable
fun ChangePasswordScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val has = remember { Admin.hasPassword(ctx) }
    var cur by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val pwKb = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password)

    Scaffold(containerColor = Tok.bg, topBar = { TopBar("Đổi mật khẩu quản trị", onBack = onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (done) OkCard("Đã đổi mật khẩu quản trị.")
            if (has) MField("Mật khẩu hiện tại") {
                MText(cur, { cur = it; err = null; done = false }, password = true, keyboard = pwKb, error = err == "cur")
            } else Mut("Máy này chưa có mật khẩu quản trị. Đặt mật khẩu mới bên dưới.")
            MField("Mật khẩu mới") { MText(new1, { new1 = it; err = null; done = false }, password = true, keyboard = pwKb) }
            MField("Nhập lại mật khẩu mới") {
                MText(new2, { new2 = it; err = null; done = false }, password = true, keyboard = pwKb, error = err == "same")
            }
            when (err) {
                "cur" -> Mut("Mật khẩu hiện tại chưa đúng.", color = Tok.danger)
                "len" -> Mut("Mật khẩu mới cần ít nhất 4 ký tự.", color = Tok.danger)
                "same" -> Mut("Hai lần nhập mật khẩu mới chưa giống nhau.", color = Tok.danger)
            }
            PBtn(if (busy) "Đang kiểm tra…" else "Lưu mật khẩu mới", {
                when {
                    new1.length < 4 -> err = "len"
                    new1 != new2 -> err = "same"
                    else -> {
                        busy = true
                        scope.launch {
                            val ok = withContext(Dispatchers.Default) {
                                if (has && !Admin.verify(ctx, cur)) false else { Admin.set(ctx, new1); true }
                            }
                            busy = false
                            if (ok) { done = true; cur = ""; new1 = ""; new2 = "" } else err = "cur"
                        }
                    }
                }
            }, Modifier.fillMaxWidth(), enabled = !busy && new1.isNotEmpty() && (!has || cur.isNotEmpty()))

            Sec("Mật khẩu dùng khi", modifier = Modifier.padding(top = 8.dp))
            listOf(
                "Dừng khóa đang chạy hoặc đổi sang khóa khác",
                "Đổi ngày đang ở của khóa đang chạy",
                "Sửa chương trình Khóa thiền",
                "Nhập file sao lưu đè lên dữ liệu hiện có",
            ).forEach { Text("•  $it", fontSize = 14.sp, color = Tok.ink) }
        }
    }
}

// ───────────────────────── Giữ app trên màn hình (mockup 43) ─────────────────────────

/** 1 đang bật, 0 đang tắt, -1 máy không cho đọc. */
private fun pinState(ctx: android.content.Context): Int =
    try { Settings.System.getInt(ctx.contentResolver, "lock_to_app_enabled", -1) } catch (_: Exception) { -1 }

private fun openPinSettings(ctx: android.content.Context) {
    val tries = listOf(
        Intent("android.settings.SCREEN_PINNING_SETTINGS"),
        Intent(Settings.ACTION_SECURITY_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (i in tries) {
        try {
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) {}
    }
}

@Composable
fun PinScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    val state = remember(resume) { pinState(ctx) }
    Scaffold(containerColor = Tok.bg, topBar = { TopBar("Giữ app trên màn hình", onBack = onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Dùng khi để điện thoại ở hội trường: ghim app lên màn hình để không ai mở app khác hay vô tình tắt chuông. Chuông vẫn kêu bình thường.",
                fontSize = 14.sp, color = Tok.ink,
            )
            Sec("Cách ghim")
            NoteBox {
                listOf(
                    "Bật Ghim màn hình trong cài đặt của máy (nút bên dưới mở đúng chỗ).",
                    "Mở Vipassana Bell, vào màn ứng dụng gần đây, giữ biểu tượng app và chọn Ghim.",
                    "Muốn bỏ ghim: giữ đồng thời nút Quay lại và nút Gần đây, rồi nhập mã khóa của máy.",
                ).forEach { Text("•  $it", fontSize = 13.5.sp, color = Tok.ink) }
            }
            PBtn("Mở cài đặt Ghim màn hình", { openPinSettings(ctx) }, Modifier.fillMaxWidth())
            LRow(
                "Ghim màn hình",
                when (state) { 1 -> "Đang bật trên máy này"; 0 -> "Đang tắt trên máy này"; else -> "Máy này không cho app xem đang bật hay tắt" },
                trailing = {
                    if (state == 1) MBadge("Đã bật", 2)
                    else if (state == 0) MBadge("Chưa bật", 3)
                },
                divider = false,
            )
        }
    }
}
