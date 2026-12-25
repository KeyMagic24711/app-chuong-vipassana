package vn.chuongthien.app.ui

import vn.chuongthien.app.khoa.LocalTitleHold
import vn.chuongthien.app.khoa.titleHold
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.testTag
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
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Màn có cột cuộn, nền [bg] (mặc định là nền của bảng màu, bộ Cổ điển là trắng), thanh tiêu đề có nút quay lại. */
@Composable
fun PageScaffold(
    title: String, onBack: (() -> Unit)? = null, openDrawer: (() -> Unit)? = null, bg: Color = pal.bg,
    help: String? = null, guide: Int? = null, titleMod: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(containerColor = bg, topBar = { TopBar(title, openDrawer = openDrawer, onBack = onBack, help = help, guide = guide, titleMod = titleMod) }) { pad ->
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

private fun hourName(h12: Boolean) = if (h12) tr("12 giờ (AM/PM)", "12-hour (AM/PM)") else tr("24 giờ", "24-hour")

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
    var pickLang by remember { mutableStateOf(false) }
    var pickHour by remember { mutableStateOf(false) }
    var pickSize by remember { mutableStateOf(false) }
    val todo = remember(resume) { Checks.items(ctx).count { !it.ok } }
    val music by AppDb.get(ctx).ringtones().observeAll().collectAsState(emptyList(), UiMain)
    val gate = rememberGate()
    val (outText, outExt) = rememberOutputLine()
    val scope = rememberCoroutineScope()
    val ringing = RingService.state.collectAsState(UiMain).value != null
    // Phát thử ở đúng mức âm lượng đang đặt.
    fun playOne() = scope.launch(UiMain) {
        AppDb.get(ctx).ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }?.let { RingService.preview(ctx, listOf(it.id)) }
    }

    GateDialog(gate)
    PageScaffold(tr("Cài đặt", "Settings"), titleMod = Modifier.titleHold(LocalTitleHold.current)) {
        // 3 ô quan trọng nhất trên cùng (bố cục đã duyệt): Âm lượng ngang rộng + 2 ô song song Loa và tai nghe | Khắc phục sự cố.
        SettingGroup(null) {
            VolumeSlider(volume, { volume = it }, onPlay = { if (ringing) RingService.stop(ctx) else playOne() }, playing = ringing) {
                val v = volume
                volume = prefs.volumePct.toFloat()
                gate.require(Act.SOUND, soundSettingReason()) { prefs.volumePct = v.toInt(); volume = v }
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingTile(Ico.Spk, tr("Chuông kêu ở đâu", "Where bells play"), if (outExt) outText else tr("Loa điện thoại", "Phone speaker"), Modifier.weight(1f)) { open(Sub.Speaker) }
            SettingTile(Ico.Shield, tr("Kiểm tra máy", "Phone check"), if (todo > 0) tr("Còn %d việc", "%d to do").format(todo) else tr("Máy sẵn sàng", "Ready"),
                Modifier.weight(1f), tint = if (todo > 0) pal.danger else pal.ok) { open(Sub.Check()) }
        }
        SettingGroup(null) {
            SettingRow(Ico.Music, tr("Nhạc chuông", "Bell sounds"), tr("${music.size} nhạc", "${music.size} sounds"), { open(Sub.Ringtones) })
            LockSwitchRow(gate)
        }
        FixedPhoneGroup { open(Sub.Pin) }
        SectionLabel(tr("Hiển thị", "Display"))
        Muted(tr("Bộ màu", "Colours"), Modifier.padding(horizontal = 4.dp), size = 13)
        ThemeSetPicker()
        Segmented(listOf(themeName(1), themeName(2), themeName(0)), listOf(1, 2, 0).indexOf(themeMode).coerceAtLeast(0)) { onThemeChange(listOf(1, 2, 0)[it]) }
        SettingGroup(null) {
            SettingRow(Ico.TextSize, tr("Cỡ chữ", "Text size"), TextSize.names[TextSize.current], { pickSize = true })
            SettingRow(Ico.Globe, tr("Ngôn ngữ", "Language"), Lang.modeName(Lang.mode), { pickLang = true })
            SettingRow(Ico.Hist, tr("Kiểu giờ", "Time format"), hourName(vn.chuongthien.app.Hours.h12), { pickHour = true })
        }
        SectionLabel(tr("Khác", "More"))
        SettingGroup(null) {
            val broken = prefs.autoBackup && remember(resume) { prefs.lastBackupError }.isNotEmpty()
            SettingRow(Ico.Save, tr("Sao lưu và đổi máy", "Backup and new phone"),
                if (broken) "" else if (prefs.autoBackup) tr("Tự động lúc 0:00", "Daily at 0:00") else tr("Đang tắt", "Off"), { open(Sub.Backup) },
                sub = if (broken) tr("Tự sao lưu đang lỗi, bấm để xem", "Auto backup is failing, tap to see") else null, danger = broken)
            SettingRow(Ico.Info, tr("Hướng dẫn sử dụng", "User guide"), onClick = { open(Sub.Guide()) })
            // Bản 1.3 (Q7, mockup M5a): cập nhật ứng dụng; có bản mới thì có chấm đỏ và chữ "Có bản mới".
            val upd by vn.chuongthien.app.data.Updater.available.collectAsState(UiMain)
            SettingRow(Ico.Download, tr("Cập nhật ứng dụng", "App updates"), onClick = { open(Sub.Update) },
                sub = updateSub(remember(resume, upd) { prefs.updateCheckedAt }, upd), dot = upd != null)
        }
        var taps by remember { mutableIntStateOf(0) }
        var lastTap by remember { mutableLongStateOf(0L) }
        Text(
            "Vipassana Bell · " + tr("Phiên bản ", "Version ") + BuildConfig.VERSION_NAME + " · " + vn.chuongthien.app.khoa.Khoa.code(ctx),
            Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                val now = System.currentTimeMillis()
                taps = if (now - lastTap < 1500) taps + 1 else 1
                lastTap = now
                if (taps >= ADMIN_TAPS) { taps = 0; open(Sub.Admin) }
            }.padding(vertical = 18.dp),
            color = pal.ink3, fontSize = 12.sp, textAlign = TextAlign.Center,
        )
    }
    if (pickHour) ChoiceDialog(tr("Kiểu giờ", "Time format"), listOf(hourName(false), hourName(true)), if (vn.chuongthien.app.Hours.h12) 1 else 0, { pickHour = false }) {
        vn.chuongthien.app.Hours.set(ctx, it == 1); pickHour = false
    }
    if (pickSize) TextSizeDialog(onDismiss = { pickSize = false })
    if (pickLang) ChoiceDialog(tr("Ngôn ngữ", "Language"), Lang.modes.map { Lang.modeName(it) }, Lang.modes.indexOf(Lang.mode), { pickLang = false }) {
        Lang.set(ctx, Lang.modes[it]); relabelApp(ctx); pickLang = false
    }
}

/**
 * Cỡ chữ (mockup A1, anh duyệt 16/12): chọn cỡ thì chỉ dòng Xem trước đổi theo; bấm Áp dụng mới đổi cả app,
 * bấm Hủy hoặc thoát thì giữ cỡ cũ.
 */
/** Thanh âm lượng chuông (10–100%); buông tay mới lưu ([onSave]). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun VolumeSlider(value: Float, onChange: (Float) -> Unit, onPlay: (() -> Unit)? = null, playing: Boolean = false, onSave: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Ico.Vol, null, tint = pal.accent, modifier = Modifier.size(20.dp))
            Text(tr("Âm lượng chuông", "Bell volume"), Modifier.weight(1f).padding(start = 10.dp), color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
            Text("${value.toInt()}%", color = pal.accent, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value, onValueChange = onChange, valueRange = 10f..100f, onValueChangeFinished = onSave,
            colors = SliderDefaults.colors(thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.line2),
            thumb = { Box(Modifier.size(22.dp).clip(CircleShape).background(pal.primary)) },
        )
        Muted(tr("Vẫn kêu khi máy để chế độ im lặng", "Rings even in silent mode"), size = 12)
    }
    if (onPlay != null) Box(
        Modifier.padding(end = 14.dp).size(48.dp).clip(CircleShape).background(pal.chip).testTag("volume-play").clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onPlay)
            .semantics { contentDescription = if (playing) tr("Dừng", "Stop") else tr("Phát thử 1 tiếng chuông", "Play 1 bell strike") },
        contentAlignment = Alignment.Center,
    ) { Icon(if (playing) Ico.Stop else Ico.Play, null, tint = pal.onChip, modifier = Modifier.size(20.dp)) }
}

@Composable
internal fun SettingTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, modifier: Modifier = Modifier, tint: Color = pal.accent, onClick: () -> Unit) {
    SoftCard(modifier.fillMaxHeight(), onClick = onClick) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Column {
                Text(title, color = pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                MarqueeText(sub, color = if (tint == pal.accent) pal.ink2 else tint, size = 12.0)
            }
        }
    }
}

@Composable
fun TextSizeDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var sel by remember { mutableIntStateOf(TextSize.current) }
    AppDialog(tr("Cỡ chữ", "Text size"), onDismiss, confirm = tr("Áp dụng", "Apply"), onConfirm = { TextSize.set(ctx, sel); onDismiss() }) {
        // Máy nhỏ hoặc chữ to: hộp cao hơn màn hình thì cuộn được, dòng Xem trước không bị cắt.
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextSize.names.forEachIndexed { i, n ->
                RadioCard(i == sel, n, if (i == 1) tr("Mặc định", "Default") else null) { sel = i }
            }
            Muted(tr("Xem trước:", "Preview:"), size = 12)
            // Chữ cả app đang nhân TextSize.factor: dòng xem trước nhân thêm tỉ lệ giữa cỡ đang chọn và cỡ đang dùng.
            val k = TextSize.factors[sel] / TextSize.factor
            Text(
                tr("04:30  Thiền sáng · còn 20 phút", "04:30  Morning sitting · in 20 min"),
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(pal.surface2).padding(horizontal = 12.dp, vertical = 10.dp).testTag("size-preview"),
                color = pal.title, fontSize = (17 * k).sp, fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** Danh sách chọn nhỏ (Giao diện, Ngôn ngữ). */
@Composable
fun ChoiceDialog(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AppDialog(title, onDismiss) {
        options.forEachIndexed { i, o -> RadioCard(i == selected, o, null) { onPick(i) } }
    }
}

private fun soundSettingReason() = tr("Đổi âm lượng hoặc loa phát cần mật khẩu.", "Changing the volume or output needs the password.")

/** Loa và tai nghe: Tắt loa ngoài, loa đang nối, phát thử 1 tiếng chuông. */
@Composable
fun SpeakerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val gate = rememberGate()
    val prefs = remember { Prefs(ctx) }
    var externalOnly by remember { mutableStateOf(prefs.externalOnly) }
    var extAlarm by remember { mutableStateOf(prefs.externalAlarm) }
    val manualChannel = remember { prefs.externalAlarm }
    var wake by remember { mutableIntStateOf(prefs.btWakeMs) }
    val ringing by RingService.state.collectAsState(UiMain)
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    GateDialog(gate)
    PageScaffold(tr("Chuông kêu ở đâu", "Where bells play"), onBack, bg = pal.bg) {
        fun only(on: Boolean) {
            if (on != externalOnly) gate.require(Act.SOUND, soundSettingReason()) {
                externalOnly = on; prefs.externalOnly = on
                Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
            }
        }
        RadioCard(!externalOnly, tr("Loa điện thoại", "Phone speaker"), tr("Có loa Bluetooth hay tai nghe thì phát cả hai", "With a Bluetooth speaker or headphones, both play")) { only(false) }
        RadioCard(externalOnly, tr("Chỉ loa Bluetooth, tai nghe", "Bluetooth speaker or headphones only"), tr("Mất kết nối thì chuông về loa điện thoại, không mất chuông", "If they disconnect, bells go back to the phone speaker")) { only(true) }
        if (externalOnly) {
            Text(tr("Loa Bluetooth mất tiếng đầu?", "Bluetooth speaker misses the first strike?"), Modifier.padding(start = 6.dp, top = 6.dp), color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Muted(tr("Chọn thời gian đánh thức loa trước khi kêu.", "Choose how long to wake the speaker before the bell."), Modifier.padding(horizontal = 6.dp), size = 13)
            val steps = WAKE_STEPS.filter { it != 500 || wake == 500 }
            Segmented(steps.map { if (it == 0) tr("Không", "No") else wakeLabel(it) }, steps.indexOf(wake).coerceAtLeast(0)) { wake = steps[it]; prefs.btWakeMs = wake }
            // Bản 1.6: app tự chọn kênh nhạc; chỉ máy đang chọn tay kênh báo thức mới còn thấy dòng này.
            if (manualChannel) SettingGroup(null) {
                SubDropRow(
                    tr("Kênh phát qua tai nghe", "Headphone channel"), channelHelp(), guide = 6,
                    options = listOf(tr("Kênh nhạc", "Media channel"), tr("Kênh báo thức", "Alarm channel")), selected = if (extAlarm) 1 else 0,
                    enabled = externalOnly, tag = "drop-channel",
                ) { extAlarm = it == 1; prefs.externalAlarm = extAlarm }
            }
        }
        SettingGroup(null) {
            // Mockup A2, A2b, A3 (anh duyệt 16/12): chữ Bluetooth (hoặc Tai nghe dây) bên trái, tên thiết bị bên phải cùng một dòng, dài thì tự chạy chữ.
            val conn = rememberConnected()
            SettingRow(
                if (conn?.wired == true) Ico.Hp else Ico.Bt,
                if (conn?.wired == true) tr("Tai nghe dây", "Wired headphones") else "Bluetooth",
                value = when {
                    conn == null -> tr("Chưa kết nối", "Not connected")
                    conn.name.isNotEmpty() -> conn.name
                    conn.wired -> tr("Đã cắm", "Plugged in")
                    else -> tr("Đã kết nối", "Connected")
                },
                marquee = true,
            )
            SettingRow(Ico.Play, tr("Phát thử 1 tiếng chuông", "Play 1 bell strike"), ringing?.takeIf { it.preview }?.let { "${it.output} · ${it.audio}" } ?: "", {
                if (ringing != null) RingService.stop(ctx)
                else scope.launch(UiMain) { db.ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }?.let { RingService.preview(ctx, listOf(it.id)) } }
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

/** Các mức Đánh thức loa Bluetooth (mili giây). */
internal val WAKE_STEPS = listOf(0, 500, 1000, 2000)

internal fun wakeLabel(ms: Int) = when (ms) {
    0 -> tr("Tắt", "Off")
    500 -> tr("0,5 giây", "0.5 s")
    1000 -> tr("1 giây", "1 s")
    else -> tr("2 giây", "2 s")
}

/** Lời nút ? của Kênh phát qua tai nghe (bản chữ mới, mục Q18, anh duyệt 17/12/2026). */
internal fun channelHelp() = tr(
    "Chỉ có tác dụng khi chọn Chỉ loa Bluetooth, tai nghe và điện thoại đang kết nối tai nghe hoặc loa Bluetooth. Chọn cách phát chuông ra tai nghe hoặc loa đó.\n- Kênh nhạc (mặc định): chuông phát giống như khi nghe nhạc. Âm thanh chỉ ra tai nghe hoặc loa Bluetooth, loa điện thoại im hoàn toàn.\n- Kênh báo thức: chuông phát giống như đồng hồ báo thức. Chuông vẫn kêu khi máy bật Không làm phiền. Tuy vậy, một số máy sẽ kêu cùng lúc cả ở loa điện thoại.\nNên bấm Phát thử với từng kênh, nghe xem loa nào kêu rồi chọn kênh phù hợp.\nKhi chọn Loa điện thoại, hoặc khi không có tai nghe hay loa Bluetooth, chuông luôn phát ra loa điện thoại theo kênh báo thức.",
    "Works only when Bluetooth speaker or headphones only is chosen and headphones or a Bluetooth speaker are connected. Chooses how the bell plays through them.\n- Media channel (default): the bell plays like music. Sound comes only from the headphones or Bluetooth speaker; the phone speaker stays completely silent.\n- Alarm channel: the bell plays like an alarm clock. It still rings with Do Not Disturb on. However, some phones also ring on the phone speaker at the same time.\nTap Play test with each channel, listen to which speaker rings, then choose.\nWhen Phone speaker is chosen, or no headphones or Bluetooth speaker are connected, the bell always plays on the phone speaker using the alarm channel.",
)

/** Lời nút ? của Đánh thức loa Bluetooth (bản chữ mới, mục Q6). */
internal fun wakeHelp() = tr(
    "Phát một khoảng lặng ngắn trước chuông để loa Bluetooth sẵn sàng, không mất tiếng đầu. Mặc định 1 giây; loa nào vẫn mất tiếng đầu thì chọn 2 giây.\nChỉ có tác dụng khi chọn Chỉ loa Bluetooth, tai nghe và đang phát ra loa Bluetooth.",
    "Plays a short silence before the bell so the Bluetooth speaker is ready and the start is not lost. Default 1 second; if a speaker still loses the start, choose 2 seconds.\nWorks only when Bluetooth speaker or headphones only is chosen and the bell plays on a Bluetooth speaker.",
)

/** Dòng phụ thụt vào dưới Tắt loa ngoài (mockup M7b, M7c): tên ngắn, nút ?, ô sổ xuống bên phải; mờ và không bấm được khi [enabled] = false. */
@Composable
internal fun SubDropRow(
    title: String, help: String, guide: Int?, options: List<String>, selected: Int,
    enabled: Boolean, tag: String, onPick: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).alpha(if (enabled) 1f else 0.4f)
            .padding(start = 60.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), color = pal.ink, fontSize = 15.sp)
                HelpButton(title, help, guide)
            }
            if (!enabled) Muted(tr("Chỉ dùng khi chọn Chỉ loa Bluetooth, tai nghe.", "Only used when Bluetooth speaker or headphones only is chosen."), size = 12)
        }
        Box {
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, pal.line2, RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled, role = Role.Button) { open = true }
                    .testTag(tag).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(options[selected.coerceIn(0, options.lastIndex)], color = pal.accent, fontSize = 13.5.sp)
                Icon(Ico.Down, null, Modifier.padding(start = 4.dp).size(16.dp), tint = pal.accent)
            }
            DropdownMenu(open, { open = false }, containerColor = pal.card) {
                options.forEachIndexed { i, o ->
                    DropdownMenuItem(
                        text = { Text(o, fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Normal) },
                        onClick = { open = false; onPick(i) },
                    )
                }
            }
        }
    }
}

private val backupFmt get() = vn.chuongthien.app.Hours.format("dd/MM/yyyy · HH:mm")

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
    MainEffect(folder, lastAt) { autoCount = withContext(Dispatchers.IO) { Backup.autoList(ctx).size } }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        } catch (_: Exception) {}
        prefs.backupTreeUri = uri.toString()
        prefs.lastBackupHash = ""
        folder = Backup.folderLabel(ctx)
        if (!auto) { auto = true; prefs.autoBackup = true }
        scope.launch(UiMain) {
            val err = withContext(Dispatchers.IO) { Backup.auto(ctx) }
            lastAt = prefs.lastBackupAt
            msg = err ?: tr("Đã sao lưu vào thư mục vừa chọn.", "Backed up to the chosen folder.")
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(UiMain) {
            msg = try {
                withContext(Dispatchers.IO) { Backup.exportTo(ctx, uri) }
                lastAt = prefs.lastBackupAt
                tr("Đã xuất file sao lưu.", "Backup file exported.")
            } catch (e: Exception) { tr("Không xuất được file: ", "Could not export: ") + (e.message ?: "") }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(UiMain) {
            try {
                importAsk = uri to withContext(Dispatchers.IO) { Backup.summary(ctx, uri) }
            } catch (e: Exception) {
                msg = tr("File này không phải file sao lưu của app, hoặc đã hỏng.", "This is not a backup file of the app, or it is damaged.")
            }
        }
    }

    PageScaffold(tr("Sao lưu và đổi máy", "Backup and new phone"), onBack, bg = pal.bg) {
        PrimaryButton(tr("Lưu ngay", "Back up now"), {
            if (prefs.backupTreeUri.isEmpty()) pickFolder.launch(null)
            else scope.launch(UiMain) {
                prefs.lastBackupHash = ""
                val err = withContext(Dispatchers.IO) { Backup.auto(ctx) }
                lastAt = prefs.lastBackupAt
                msg = err ?: tr("Đã sao lưu.", "Backed up.")
            }
        }, icon = Ico.Save)
        SettingGroup(null) {
            SettingRow(
                Ico.Save, tr("Tự sao lưu mỗi ngày", "Daily auto backup"),
                sub = if (lastAt > 0) tr("Bản mới nhất ", "Latest ") + backupFmt.format(Date(lastAt)) else null,
                help = tr(
                    "Mỗi ngày sau 0:00, nếu dữ liệu có thay đổi, app lưu một bản vào thư mục đã chọn.\nGiữ 30 bản mới nhất; xóa bớt ở Cài đặt › Sao lưu và đổi máy › Khôi phục bản tự sao lưu. File sao lưu không chứa mật khẩu.",
                    "Every day after midnight, if something changed, the app saves a copy to the chosen folder.\nThe 30 newest copies are kept; delete some in Settings › Backup and new phone › Restore an auto backup. Backups do not contain the password."),
                guide = 7,
                trailing = {
                    AppSwitch(auto, {
                        if (it && prefs.backupTreeUri.isEmpty()) pickFolder.launch(null) else { auto = it; prefs.autoBackup = it }
                    })
                },
            )
            SettingRow(Ico.ListI, tr("Thư mục sao lưu", "Backup folder"), folder, { pickFolder.launch(null) })
            SettingRow(Ico.Hist, tr("Khôi phục bản tự sao lưu", "Restore an auto backup"), tr("$autoCount bản", "$autoCount copies"), onOpenRestore)
        }
        SettingGroup(tr("Đổi sang máy khác", "Move to another phone")) {
            SettingRow(Ico.Save, tr("Xuất file sao lưu", "Export backup file"), onClick = { export.launch(Backup.fileName()) })
            SettingRow(Ico.Down, tr("Nhập từ file", "Import from file"), onClick = { import.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) })
        }
        if (prefs.lastBackupError.isNotEmpty()) Text(prefs.lastBackupError, color = pal.danger, fontSize = 13.sp)
        msg?.let { Text(it, color = pal.gold, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
        Muted(
            tr("File sao lưu gồm mọi chương trình chuông, lịch khóa thiền, nhạc chuông đã thêm và cài đặt. Khi đổi máy: cài app rồi chọn Nhập từ file.",
                "The backup holds every bell program, course schedule, added sound and setting. On a new phone install the app and import the file."),
            Modifier.padding(horizontal = 6.dp), size = 12,
        )
    }

    importAsk?.let { (uri, s) ->
        ImportDialog(s, onDismiss = { importAsk = null }) {
            importAsk = null
            gate.require(Act.BACKUP_RESTORE, tr("Nhập file sao lưu cần mật khẩu.", "Importing a backup needs the password.")) {
                scope.launch(UiMain) {
                    msg = try {
                        withContext(Dispatchers.IO) { Backup.restore(ctx, uri) }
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
        // Rà soát thu5, A3 (mockup M8f): như khi cài từ cloud, máy giữ một bản dữ liệu đang có trước khi thay.
        Muted(tr("Máy tự lưu dữ liệu đang có trước khi thay; không lưu được thì không nhập. Bản này nằm trong Khôi phục bản tự sao lưu.",
            "The phone saves its current data before replacing it; if it cannot, nothing is imported. That copy is in Restore an auto backup."), size = 13)
    }
}

/** Khôi phục một bản tự sao lưu ngay trong app. */
@Composable
fun RestoreScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var list by remember { mutableStateOf<List<Backup.AutoItem>?>(null) }
    var ask by remember { mutableStateOf<Pair<Backup.AutoItem, Backup.Summary>?>(null) }
    var delAsk by remember { mutableStateOf<Backup.AutoItem?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    MainEffect(reload) { list = withContext(Dispatchers.IO) { Backup.autoList(ctx) } }
    // Mockup A4 (anh duyệt 16/12): đoạn chữ mờ đầu màn chuyển vào dấu ? trên thanh tiêu đề; mỗi bản có nút Xóa.
    PageScaffold(tr("Khôi phục bản tự sao lưu", "Restore an auto backup"), onBack, help = tr(
        "App chỉ lưu bản mới khi dữ liệu có thay đổi (kiểm tra lúc 0:00).\nTrước khi khôi phục, nhập file hay cài từ cloud, app tự giữ một bản dữ liệu đang có (giữ 3 bản mới nhất).\nChọn một bản để khôi phục hoặc xóa.",
        "Checked daily at 0:00; a new copy is saved only when data changed.\nBefore a restore, an import or a cloud install, the app keeps a copy of the current data (the 3 latest).\nPick a copy to restore, or delete copies you no longer need.")) {
        val l = list
        if (l != null && l.isEmpty()) Muted(tr("Chưa có bản tự sao lưu nào. Bật Tự sao lưu và chọn thư mục trước.", "No auto backups yet. Turn on auto backup and choose a folder first."))
        SettingGroup(null) {
            l.orEmpty().forEach { item ->
                SettingRow(Ico.Save, backupFmt.format(Date(item.at)), sub = "%.1f MB".format(item.size / 1_048_576.0) +
                    (when {
                        item.beforeRestore -> tr(" · Trước khi khôi phục", " · Before a restore")
                        item.local -> tr(" · Trước khi cài từ cloud", " · Before a cloud install")
                        else -> ""
                    }), trailing = {
                    SmallPill(tr("Khôi phục", "Restore"), {
                        scope.launch(UiMain) {
                            try { ask = item to withContext(Dispatchers.IO) { Backup.summary(ctx, item.uri) } }
                            catch (e: Exception) { msg = tr("Bản này đã hỏng, không đọc được.", "This copy is damaged.") }
                        }
                    }, bg = pal.chip, fg = pal.accent)
                    IconBtn(Ico.Trash, tr("Xóa bản sao lưu", "Delete backup"), { delAsk = item }, tint = pal.danger, size = 20.dp)
                })
            }
        }
        msg?.let { Text(it, color = pal.gold, fontSize = 13.sp) }
    }
    delAsk?.let { item ->
        AppDialog(tr("Xóa bản sao lưu?", "Delete this backup?"), { delAsk = null }, confirm = tr("Xóa", "Delete"), danger = true, onConfirm = {
            delAsk = null
            gate.require(Act.BACKUP_RESTORE, tr("Xóa bản sao lưu cần mật khẩu.", "Deleting a backup needs the password.")) {
                scope.launch(UiMain) {
                    val ok = withContext(Dispatchers.IO) { Backup.deleteAuto(ctx, item) }
                    msg = if (ok) tr("Đã xóa bản %s.", "Deleted the copy of %s.").format(backupFmt.format(Date(item.at)))
                    else tr("Không xóa được bản này.", "Could not delete this copy.")
                    reload++
                }
            }
        }) {
            Muted((if (item.beforeRestore) tr("Xóa bản %s app giữ trước khi khôi phục. Không lấy lại được.", "Deletes the copy of %s kept before a restore. It cannot be undone.")
                else if (item.local) tr("Xóa bản %s app giữ trước khi cài từ cloud. Không lấy lại được.", "Deletes the copy of %s kept before a cloud install. It cannot be undone.")
                else tr("Xóa bản %s khỏi thư mục sao lưu. Không lấy lại được.", "Deletes the copy of %s from the backup folder. It cannot be undone.")).format(backupFmt.format(Date(item.at))))
        }
    }
    ask?.let { (item, s) ->
        ImportDialog(s, onDismiss = { ask = null }) {
            ask = null
            gate.require(Act.BACKUP_RESTORE, tr("Khôi phục bản sao lưu cần mật khẩu.", "Restoring needs the password.")) {
                scope.launch(UiMain) {
                    msg = try {
                        withContext(Dispatchers.IO) { Backup.restore(ctx, item.uri) }
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        tr("Đã khôi phục.", "Restored.")
                    } catch (e: Exception) { tr("Không khôi phục được: ", "Restore failed: ") + (e.message ?: "") }
                }
            }
        }
    }
    GateDialog(gate)
}

/** Giữ app trên màn hình bằng Ghim màn hình của Android (thay cho khóa màn hình). */
@Composable
fun PinScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    val on = remember(resume) { pinningOn(ctx) }
    PageScaffold(tr("Giữ app trên màn hình", "Keep the app on screen"), onBack) {
        // Bước 10: đang dùng làm màn hình chính thì Ghim màn hình tắt (Hướng dẫn quản trị mục 1).
        MainEffect(resume) { HomeMode.refresh(ctx) }
        if (HomeMode.on.value) InfoCard(tr("Đang dùng làm màn hình chính nên Ghim màn hình tắt.", "Used as the home screen, so screen pinning is off."), icon = Ico.Home)
        Muted(tr("Dùng khi đặt điện thoại cố định ở thiền đường hoặc văn phòng: ghim app để không ai mở app khác hay vô tình tắt chuông. Chuông vẫn kêu bình thường.",
            "For a phone left in the hall: pin the app so nobody opens other apps or turns the bells off by accident. Bells ring as usual."))
        SectionLabel(tr("Cách ghim", "How to pin"))
        SoftCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    tr("Bật Ghim màn hình trong cài đặt của máy (nút bên dưới mở đúng chỗ).", "Turn on screen pinning in the phone settings (the button below opens it)."),
                    tr("Mở Vipassana Bell, vào màn ứng dụng gần đây, giữ biểu tượng app và chọn Ghim.", "Open Vipassana Bell, go to recent apps, hold the app icon and choose Pin."),
                    tr("Bỏ ghim: giữ nút Quay lại (máy có 3 nút thì giữ cùng lúc Quay lại và Gần đây), rồi nhập mã mở máy. Khi ghim, máy cũng hướng dẫn cách bỏ ghim.", "To unpin: hold Back (on phones with 3 buttons, hold Back and Recents together), then enter the phone's unlock code. The phone also shows how to unpin when you pin."),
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
