package vn.chuongthien.app.remote

import vn.chuongthien.app.khoa.LocalTitleHold
import vn.chuongthien.app.khoa.titleHold
import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.data.Pin
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Updater
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Các màn của Bell Remote. */
sealed interface Scr {
    data object Add : Scr
    data object Master : Scr
    data object Settings : Scr
    data object Update : Scr
    data class Guide(val section: Int = 0) : Scr
    data object Lock : Scr
    data class Check(val id: String) : Scr
    data class BellPin(val id: String) : Scr
    data class Edit(val dev: RemoteCore.Dev) : Scr
    /** App được dùng khóa ngắn ngày (chỉ máy chủ). */
    data object Apps : Scr
    /** Mọi máy chuông, để điều khiển (chỉ máy chủ). */
    data object Bells : Scr
}

/** Mở Bell Remote khi đang khóa: vân tay (nếu đã bật) hoặc mật mã. */
@Composable
fun UnlockScreen(onOpen: () -> Unit) {
    val ctx = LocalContext.current
    var pw by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val wait = rememberLockWait()
    val bio = remember { RemoteLock.bio(ctx) }
    fun ask() { if (Build.VERSION.SDK_INT >= 28) runCatching { RemoteLock.askBio(ctx, onOpen) } }
    val resume = rememberResumeTick()
    MainEffect(resume) { if (bio) ask() }
    PageScaffold(tr("Bell Remote đang khóa", "Bell Remote is locked")) {
        if (bio) OutlineButton(tr("Mở bằng vân tay", "Open with fingerprint"), { ask() }, icon = Ico.Shield)
        OutlinedTextField(pw, { pw = it.take(40); wrong = false }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(tr("Mật mã", "Passcode")) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        if (wait > 0) ErrorText(waitText(wait)) else if (wrong) ErrorText(tr("Mật mã chưa đúng", "Wrong passcode"))
        PrimaryButton(tr("Mở", "Open"), { if (RemoteLock.check(ctx, pw)) onOpen() else { wrong = true; pw = "" } }, enabled = pw.isNotEmpty() && wait == 0)
    }
}

/** Số giây còn phải chờ vì nhập sai mật mã nhiều lần (1.6c, C17). */
@Composable
private fun rememberLockWait(): Int {
    val ctx = LocalContext.current
    return produceState(RemoteLock.wait(ctx)) { while (true) { value = RemoteLock.wait(ctx); kotlinx.coroutines.delay(300) } }.value
}

private fun waitText(s: Int) = tr("Sai nhiều lần. Chờ %d giây rồi nhập lại.", "Too many wrong tries. Wait %d seconds.").format(s)

@Composable
fun RemoteApp(themeMode: Int = 0, onThemeChange: (Int) -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val conf = remember { RemoteCore.Conf(ctx) }
    val stack = remember { mutableStateListOf<Scr>() }
    var list by remember { mutableStateOf(RemoteCore.cached(ctx)) }
    var chosen by remember { mutableStateOf(conf.primaryId) }
    var loaded by remember { mutableStateOf(false) }
    val opened = RemoteActivity.opened.intValue
    MainEffect(opened) { if (opened > 0) { stack.clear(); chosen = conf.primaryId } }
    val push: (Scr) -> Unit = { stack.add(it) }
    val pop: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    suspend fun reload() { list = RemoteCore.devices(ctx); loaded = true }
    val resume = rememberResumeTick()
    MainEffect(resume) {
        reload()
        if (conf.id.isNotEmpty()) { Notify.poll(ctx); RemoteCore.sendMe(ctx) }
    }
    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    // Có máy rồi mới xin quyền thông báo (để báo chuông không kêu, pin yếu), chỉ xin một lần.
    MainEffect(list.items.isNotEmpty()) {
        val sp = ctx.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE)
        if (list.items.isNotEmpty() && Build.VERSION.SDK_INT >= 33 && !Notify.can(ctx) && !sp.getBoolean("askedNotif", false)) {
            sp.edit().putBoolean("askedNotif", true).apply()
            runCatching { askNotif.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }
    val dev = list.items.firstOrNull { it.id == chosen } ?: list.items.firstOrNull { !list.coSao || it.sao }

    BackHandler(enabled = stack.isNotEmpty()) { pop() }
    when (val top = stack.lastOrNull()) {
        null -> if (dev == null) NoDeviceScreen(loaded, list.offline, list.gone, onGone = { reload() }, onAdd = { push(Scr.Add) }, onSettings = { push(Scr.Settings) }, onRetry = { scope.launch(UiMain) { reload() } }, onBells = if (list.master) ({ push(Scr.Bells) }) else null)
        else ControlScreen(dev, onPick = { conf.primaryId = it.id; chosen = it.id; list = RemoteCore.cached(ctx) }, onAdd = { push(Scr.Add) },
            onEdit = { push(Scr.Edit(dev)) }, onSettings = { push(Scr.Settings) }, onGone = { conf.primaryId = ""; chosen = ""; list = RemoteCore.cached(ctx) }, onBells = if (list.master) ({ push(Scr.Bells) }) else null)
        Scr.Add -> AddDeviceScreen(onBack = pop, onPaired = { stack.clear(); scope.launch(UiMain) { reload(); RemoteCore.sendMe(ctx) } })
        Scr.Master -> MasterScreen(onBack = { pop(); scope.launch(UiMain) { reload() } })
        Scr.Apps -> ChuApp(onBack = { pop(); scope.launch(UiMain) { reload() } })
        // Xóa hay đổi tên ở đây thì màn chính phải biết, nên lúc nào ra cũng tải lại.
        Scr.Bells -> BellListScreen(dev?.id.orEmpty(), onBack = { pop(); scope.launch(UiMain) { reload() } }) { id ->
            scope.launch(UiMain) { if (list.items.none { it.id == id }) reload(); conf.primaryId = id; chosen = id; stack.clear(); reload() }
        }
        Scr.Settings -> RemoteSettingsScreen(dev?.let { d -> RemoteCore.cached(ctx).items.firstOrNull { it.id == d.id } ?: d }, themeMode, onThemeChange, onBack = pop, open = push, master = list.master)
        is Scr.Guide -> GuideScreen(REMOTE_GUIDE, tr("Hướng dẫn Bell Remote", "Bell Remote guide"), top.section, onBack = pop, onOpen = { push(Scr.Guide(it)) })
        Scr.Update -> UpdateScreen(onBack = pop)
        Scr.Lock -> RemoteLockScreen(onBack = pop)
        is Scr.Check -> list.items.firstOrNull { it.id == top.id }?.let { RemoteCheckScreen(it, onBack = pop) }
        is Scr.BellPin -> list.items.firstOrNull { it.id == top.id }?.let { BellPinScreen(it, onBack = pop) }
        is Scr.Edit -> EditDeviceScreen(top.dev, themeMode, onThemeChange, onBack = pop)
    }
}

/** Hướng dẫn riêng của Bell Remote (`ban-giao/huong-dan/huong-dan-bell-remote.md`). */
const val REMOTE_GUIDE = "huong-dan-bell-remote.md"

/** Chưa ghép máy nào. */
@Composable
fun NoDeviceScreen(loaded: Boolean, offline: Boolean, gone: List<RemoteCore.Gone> = emptyList(), onGone: suspend () -> Unit = {}, onAdd: () -> Unit, onSettings: () -> Unit, onRetry: () -> Unit, onBells: (() -> Unit)? = null) {
    var show by remember { mutableStateOf(false) }
    PageScaffold("Bell Remote") {
        if (!loaded) Muted(tr("Đang tải…", "Loading…"))
        else if (offline) InfoCard(noContact(), icon = Ico.Warn, button = tr("Thử lại", "Try again"), onClick = onRetry)
        else if (onBells != null) SoftCard { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Chưa chọn máy chuông nào", "No bell device chosen"), color = pal.title, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
            Muted(tr("Mở Máy chuông, bấm vào một máy để điều khiển.", "Open Bell devices and tap a phone to control it."))
        } }
        else SoftCard { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Chưa có máy chuông nào", "No bell device yet"), color = pal.title, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
            Muted(tr("Ghép với điện thoại đang chạy app chuông, sau đó đánh, dừng và sửa chuông từ đây.", "Pair with the phone running the bell app, then ring, stop and edit bells from here."))
        } }
        if (onBells != null) PrimaryButton(tr("Máy chuông", "Bell devices"), onBells, icon = Ico.Bell)
        if (onBells != null) OutlineButton(tr("Thêm máy bằng mã hoặc QR", "Add device by code or QR"), onAdd, icon = Ico.Qr)
        else PrimaryButton(tr("Thêm máy bằng mã hoặc QR", "Add device by code or QR"), onAdd, icon = Ico.Qr)
        OutlineButton(tr("Cài đặt", "Settings"), onSettings, icon = Ico.Gear)
        if (gone.isNotEmpty() && onBells == null) {
            GoneBar(gone.size, show) { show = !show }
            if (show) GoneBells(gone) { onGone() }
        }
    }
}

/**
 * Đếm chạm liền nhau vào dòng Phiên bản; [ready] là lần chạm này đã đủ [need] lần (mỗi lần cách lần trước dưới [gapMs]).
 * Phải giữ ở lần chạm thứ mười mới mở, chạm mười lần thường thì không có gì xảy ra.
 */
class SecretTaps(private val need: Int = 10, private val gapMs: Long = 1500) {
    private var count = 0
    private var last = 0L
    fun tap(now: Long): Boolean {
        count = if (now - last < gapMs) count + 1 else 1
        last = now
        if (count >= need) { count = 0; return true }
        return false
    }
}

/** Giữ lần chạm thứ mười chừng này. */
const val HOLD_TENTH_MS = 1_500L

@Composable
private fun VersionLine(suffix: String = "", onHeld: () -> Unit) {
    val taps = remember { SecretTaps() }
    val go by rememberUpdatedState(onHeld)
    Text(
        "Bell Remote · " + tr("Phiên bản %s", "Version %s").format(BuildConfig.VERSION_NAME) + suffix,
        Modifier.fillMaxWidth().testTag("version").pointerInput(Unit) {
            detectTapGestures(onPress = {
                if (taps.tap(System.currentTimeMillis())) {
                    // Còn giữ sau HOLD_TENTH_MS thì mở; thả sớm thì thôi.
                    val released = withTimeoutOrNull(HOLD_TENTH_MS) { tryAwaitRelease(); true }
                    if (released == null) go()
                }
            })
        }.padding(vertical = 18.dp),
        color = pal.ink3, fontSize = 12.sp, textAlign = TextAlign.Center,
    )
}

@Composable
private fun SwitchRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) =
    SettingRow(icon, title, sub = sub, onClick = if (enabled) ({ onChange(!on) }) else null, trailing = { AppSwitch(on, onChange, enabled = enabled) })

private fun themeName(i: Int) = when (i) { 1 -> tr("Sáng", "Light"); 2 -> tr("Tối", "Dark"); else -> tr("Theo máy", "Auto") }

@Composable
fun RemoteSettingsScreen(dev: RemoteCore.Dev?, themeMode: Int, onThemeChange: (Int) -> Unit, master: Boolean = false, onBack: () -> Unit, open: (Scr) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val conf = remember { RemoteCore.Conf(ctx) }
    val resume = rememberResumeTick()
    var pickSize by remember { mutableStateOf(false) }
    var near by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var battery by remember { mutableStateOf(conf.battery) }
    var soon by remember { mutableStateOf(conf.soon) }
    var rang by remember { mutableStateOf(conf.rang) }
    var vib by remember { mutableStateOf(conf.vibrateOnly) }
    var online by remember(dev?.id) { mutableStateOf(dev?.online == true) }
    var askPin by remember(dev?.id) { mutableStateOf(dev?.status?.optBoolean("askPassword") == true) }
    val c = remember(dev?.id) { dev?.let { Ctl(ctx.applicationContext, it, scope) } }
    val canNotify = remember(resume) { Notify.can(ctx) }
    LaunchedEffect(c?.msg) { if (c?.msg != null) { kotlinx.coroutines.delay(6_000); c.msg = null } }

    Box(Modifier.fillMaxSize()) {
        PageScaffold(tr("Cài đặt", "Settings"), onBack, titleMod = Modifier.titleHold(LocalTitleHold.current)) {
            // Máy chủ: vào thẳng, nằm trên cùng (Mẫu 34.1). Máy vừa thành máy chủ thì hỏi Worker một lần cho có danh sách khóa.
            val kTick by vn.chuongthien.app.khoa.Khoa.tick.collectAsState(UiMain)
            val short = remember(kTick, resume) { vn.chuongthien.app.khoa.Khoa.shown(ctx) }
            val chu = remember(kTick, resume, master) { conf.master }
            val enter = LocalTitleHold.current
            MainEffect(chu) { if (chu && !vn.chuongthien.app.khoa.Khoa.chu(ctx)) vn.chuongthien.app.khoa.Khoa.hello(ctx) }
            if (chu) SettingGroup(null) {
                if (short && enter != null) SettingRow(Ico.Cal, tr("Khóa ngắn ngày", "Short courses"), onClick = enter)
                SettingRow(Ico.Users, tr("Quyền khóa ngắn ngày", "Short course permissions"), sub = tr("Cho thêm, thu hồi, xóa máy", "Allow, take back, remove a phone"), onClick = { open(Scr.Apps) })
            }
            SectionLabel(tr("Báo về điện thoại này khi", "Tell this phone when"))
            if (!canNotify) InfoCard(tr("Điện thoại này chưa cho Bell Remote hiện thông báo.", "This phone does not allow Bell Remote notifications yet."), icon = Ico.Warn, button = tr("Cho phép", "Allow"), onClick = {
                runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            })
            SettingGroup(null) {
                SettingRow(Ico.Bell, tr("Chuông không kêu", "A bell did not ring"), sub = tr("Máy tắt mạng thì báo lúc có mạng lại", "If the device is offline, you are told when it is back"),
                    trailing = { Icon(Ico.Check, tr("Luôn báo", "Always on"), tint = pal.primary, modifier = Modifier.size(20.dp)) })
                SwitchRow(Ico.Warn, tr("Máy chuông yếu pin", "The device's battery is low"), tr("Khi máy đang có mạng", "While the device is online"), battery) { battery = it; conf.battery = it }
                SwitchRow(Ico.Hist, tr("Chuông sắp kêu", "A bell is about to ring"), tr("Trước 2 phút, có nút Bỏ qua", "2 minutes before, with a Skip button"), soon) { soon = it; conf.soon = it; scope.launch(UiMain) { RemoteCore.sendMe(ctx) } }
                SwitchRow(Ico.ListI, tr("Chuông vừa kêu xong", "A bell has just rung"), null, rang) { rang = it; conf.rang = it; scope.launch(UiMain) { RemoteCore.sendMe(ctx) } }
                SwitchRow(Ico.Vol, tr("Chỉ rung, không phát tiếng", "Vibrate only, no sound"), tr("Để không ồn trong thiền đường", "Keeps the meditation hall quiet"), vib) { vib = it; conf.vibrateOnly = it }
            }
            if (dev != null && c != null) {
                SectionLabel(tr("Máy %s", "Device %s").format(dev.label))
                SettingGroup(null) {
                    SwitchRow(Ico.Globe, tr("Máy này luôn có mạng", "Always online"), tr("Bật thì mất liên lạc sẽ báo. Máy hay tắt mạng thì để tắt", "If on, you are told when contact is lost. Leave off for a device that is often offline"), online) { v ->
                        online = v
                        scope.launch(UiMain) { if (RemoteCore.setOnline(ctx, dev.id, v)) RemoteCore.devices(ctx) else { online = !v; c.msg = Ctl.Msg(noContact()) } }
                    }
                    SettingRow(Ico.Shield, tr("Kiểm tra máy", "Device check"), sub = tr("Loa, pin, quyền, nhạc của khóa", "Speaker, battery, permissions, course sounds"), onClick = { open(Scr.Check(dev.id)) })
                    val n = remember(tick, dev.id) { conf.near(dev.id) }
                    SettingRow(Ico.Users, tr("Người ở gần máy", "Person near the device"), sub = n?.let { it.first + " · " + it.second } ?: tr("Chưa có. Để gọi khi cần ra xem máy", "None yet. To call when someone must look at the device"), onClick = { near = true })
                    SwitchRow(Ico.Lock, tr("Hỏi mã PIN ở máy chuông", "Ask for the PIN on the device"), tr("Chống người khác bấm nhầm tại máy", "Prevents accidental changes at the device"), askPin, enabled = !c.busy) { v ->
                        if (v && dev.status.has("pin") && !dev.status.optBoolean("pin") && !dev.status.optBoolean("askPassword")) { open(Scr.BellPin(dev.id)); return@SwitchRow }
                        c.quick("pin", JSONObject().put("on", v)) { r -> askPin = r.optBoolean("askPassword", v); if (askPin) tr("Máy chuông sẽ hỏi mã PIN ✓", "The device will ask for the PIN ✓") else tr("Máy chuông thôi hỏi mã PIN ✓", "The device no longer asks for the PIN ✓") }
                    }
                    SettingRow(Ico.Key, tr("Xem, đổi mã PIN máy chuông", "See or change the device's PIN"), onClick = { open(Scr.BellPin(dev.id)) })
                    SettingRow(Ico.Download, tr("Cập nhật app chuông", "Update the bell app"), value = dev.app, onClick = { if (!c.busy) c.quick("update", ttl = 60_000) { updateText(RemoteCore.State.Done(it)) } })
                }
            }
            SectionLabel(tr("Hiển thị", "Display"))
            Muted(tr("Bộ màu", "Colours"), Modifier.padding(horizontal = 4.dp), size = 13)
            ThemeSetPicker()
            Segmented(listOf(themeName(1), themeName(2), themeName(0)), listOf(1, 2, 0).indexOf(themeMode).coerceAtLeast(0)) { onThemeChange(listOf(1, 2, 0)[it]) }
            SettingGroup(null) { SettingRow(Ico.TextSize, tr("Cỡ chữ", "Text size"), TextSize.names[TextSize.current], { pickSize = true }) }
            Muted(tr("Ngôn ngữ", "Language"), Modifier.padding(horizontal = 4.dp), size = 13)
            Segmented(Lang.modes.map { Lang.modeName(it) }, Lang.modes.indexOf(Lang.mode)) { Lang.set(ctx, Lang.modes[it]) }
            SectionLabel(tr("Khác", "More"))
            SettingGroup(null) {
                SettingRow(Ico.Lock, tr("Khóa Bell Remote", "Lock Bell Remote"), sub = tr("Mật mã hoặc vân tay", "Passcode or fingerprint"),
                    value = when { !RemoteLock.enabled(ctx) -> tr("Đang tắt", "Off"); RemoteLock.bio(ctx) -> tr("Vân tay", "Fingerprint"); else -> tr("Mật mã", "Passcode") }, onClick = { open(Scr.Lock) })
                SettingRow(Ico.Info, tr("Hướng dẫn", "Guide"), onClick = { open(Scr.Guide()) })
                val upd by Updater.available.collectAsState(UiMain)
                SettingRow(Ico.Download, tr("Cập nhật Bell Remote", "Update Bell Remote"), onClick = { open(Scr.Update) }, sub = updateSub(remember(resume, upd) { Prefs(ctx).updateCheckedAt }, upd), dot = upd != null)
                // Máy được cấp (không phải máy chủ): nằm trong Xem thêm, rời màn là gọn lại (Mẫu 34.3).
                if (!chu && short && enter != null) {
                    var more by remember { mutableStateOf(false) }
                    if (more) SettingRow(Ico.Cal, tr("Khóa ngắn ngày", "Short courses"), onClick = enter)
                    else Row(Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button) { more = true }.heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Xem thêm", "See more"), Modifier.weight(1f), color = pal.ink2, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Icon(Ico.Down, null, tint = pal.ink2, modifier = Modifier.size(18.dp))
                    }
                }
            }
            VersionLine(" · " + vn.chuongthien.app.khoa.Khoa.code(ctx)) { open(Scr.Master) }
        }
        c?.msg?.let { m -> MsgBar(m, Modifier.align(Alignment.BottomCenter)) { c.msg = null } }
    }
    if (pickSize) TextSizeDialog(onDismiss = { pickSize = false })
    if (near && dev != null) NearSheet(dev.id, { near = false }) { near = false; tick++ }
}

/** Kết quả lệnh cập nhật app chuông. */
fun updateText(s: RemoteCore.State): String = when (s) {
    is RemoteCore.State.Done -> if (s.result.optBoolean("latest")) tr("Máy đang dùng bản mới nhất (%s).", "The device already has the latest version (%s).").format(s.result.optString("version"))
        else tr("Máy đã tải bản %s. Ở máy chuông, bấm thông báo để cài.", "The device downloaded %s. Tap the notification on the bell device to install.").format(s.result.optString("version"))
    is RemoteCore.State.Pending, RemoteCore.State.Net -> tr("Đã gửi. Máy sẽ tự tải bản mới khi nhận lệnh.", "Sent. The device will download the update when it gets the command.")
    is RemoteCore.State.Failed -> tr("Máy chưa tải được bản mới. Thử lại sau.", "The device could not download the update. Try again later.")
    else -> stateText(s)
}

/** Khóa Bell Remote: đặt mật mã trước, rồi mới bật được vân tay. */
@Composable
fun RemoteLockScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var has by remember { mutableStateOf(RemoteLock.enabled(ctx)) }
    var setting by remember { mutableStateOf(false) }
    var bio by remember { mutableStateOf(RemoteLock.bio(ctx)) }
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    /** Đang hỏi mật mã cũ: true để đổi, false để tắt khóa. */
    var ask by remember { mutableStateOf<Boolean?>(null) }
    var cur by remember { mutableStateOf("") }
    val wait = rememberLockWait()
    PageScaffold(tr("Khóa Bell Remote", "Lock Bell Remote"), onBack) {
        SettingGroup(null) {
            SwitchRow(Ico.Lock, tr("Khóa khi mở app", "Lock when opening the app"), tr("Mở Bell Remote phải nhập mật mã", "Opening Bell Remote needs the passcode"), has || setting) { on ->
                err = null; a = ""; b = ""
                if (on) setting = true else if (has) ask = false else setting = false
            }
            if (has && !setting) {
                if (RemoteLock.canBio(ctx)) SwitchRow(Ico.Shield, tr("Mở bằng vân tay", "Open with fingerprint"), tr("Vân tay không nhận thì nhập mật mã", "If it is not recognised, use the passcode"), bio) { RemoteLock.setBio(ctx, it); bio = it }
                SettingRow(Ico.Key, tr("Đổi mật mã", "Change passcode"), onClick = { ask = true; setting = false; err = null; a = ""; b = "" })
            }
        }
        ask?.let { change ->
            // Tắt khóa hay đổi mật mã đều phải nhập mật mã đang dùng.
            SectionLabel(if (change) tr("Đổi mật mã", "Change passcode") else tr("Tắt khóa", "Turn the lock off"))
            OutlinedTextField(cur, { cur = it.take(40); err = null }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mật mã đang dùng", "Current passcode")) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            if (wait > 0) ErrorText(waitText(wait)) else err?.let { ErrorText(it) }
            PrimaryButton(if (change) tr("Tiếp tục", "Continue") else tr("Tắt khóa", "Turn off"), {
                if (!RemoteLock.check(ctx, cur)) err = tr("Mật mã chưa đúng", "Wrong passcode")
                else { ask = null; err = null; if (change) setting = true else { RemoteLock.clear(ctx); has = false; bio = false } }
                cur = ""
            }, enabled = cur.isNotEmpty() && wait == 0)
            OutlineButton(tr("Hủy", "Cancel"), { ask = null; cur = ""; err = null })
        }
        if (setting) {
            SectionLabel(if (has) tr("Mật mã mới", "New passcode") else tr("Đặt mật mã", "Set a passcode"))
            OutlinedTextField(a, { a = it.take(40); err = null }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mật mã, ít nhất 4 ký tự", "Passcode, at least 4 characters")) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            OutlinedTextField(b, { b = it.take(40); err = null }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Nhập lại", "Repeat")) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            err?.let { ErrorText(it) }
            PrimaryButton(tr("Lưu", "Save"), {
                when {
                    a.length < RemoteLock.MIN -> err = tr("Mật mã cần ít nhất 4 ký tự.", "The passcode needs at least 4 characters.")
                    a != b -> err = tr("Hai lần nhập chưa giống nhau.", "The two entries do not match.")
                    else -> { RemoteLock.set(ctx, a); has = true; setting = false }
                }
            })
            Muted(tr("Quên mật mã thì phải xóa dữ liệu Bell Remote rồi ghép lại máy.", "If you forget it, clear Bell Remote's data and pair the device again."), Modifier.padding(horizontal = 6.dp), size = 13)
        }
    }
}

/** Xem và đổi mã PIN 4 số của máy chuông (Mẫu 53.1). App chuông trước 1.6 dùng mật khẩu: báo cần cập nhật. */
@Composable
fun BellPinScreen(dev: RemoteCore.Dev, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = remember { Ctl(ctx.applicationContext, dev, scope) }
    var a by remember { mutableStateOf("") }
    var ok by remember { mutableStateOf(false) }
    var seen by remember { mutableStateOf<String?>(null) }
    var why by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf(false) }
    // Rời màn hay để app ra nền là mã tự ẩn.
    val resume = rememberResumeTick()
    MainEffect(resume) { seen = null }
    PageScaffold(tr("Mã PIN máy chuông", "Device PIN"), onBack) {
        SoftCard { Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Muted(tr("Mã PIN đang dùng ở %s", "PIN in use on %s").format(dev.label), size = 13)
                if (asking) Text(tr("Đang hỏi máy chuông…", "Asking the device…"), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                else Text(seen?.toList()?.joinToString(" ") ?: "• • • •", Modifier.testTag("pin-now"), color = pal.title, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            }
            IconBtn(if (seen != null) Ico.EyeOff else Ico.Eye, if (seen != null) tr("Ẩn mã PIN", "Hide the PIN") else tr("Hiện mã PIN", "Show the PIN"), {
                if (seen != null) seen = null
                else if (!asking) { asking = true; why = null; scope.launch(UiMain) { val r = c.seePin(); seen = r.first; why = r.second; asking = false } }
            }, tint = pal.ink)
        } }
        Text(why ?: tr("Rời màn này là mã tự ẩn lại.", "It hides again when you leave this page."), Modifier.padding(horizontal = 6.dp), color = if (why != null) pal.danger else pal.ink2, fontSize = 13.sp, lineHeight = 18.sp)
        SectionLabel(tr("Đổi mã PIN", "Change the PIN"))
        OutlinedTextField(a, { v -> a = v.filter { it.isDigit() }.take(4); ok = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mã PIN mới, 4 số", "New PIN, 4 digits")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
        Muted(tr("Máy chuông hỏi mã này khi sửa chuông, tạm tắt và xếp khóa. Xem lịch và nút DỪNG chuông thì không hỏi.",
            "The device asks for it when editing bells, pausing and scheduling courses. Viewing the schedule and STOP never ask."), Modifier.padding(horizontal = 6.dp), size = 13)
        PrimaryButton(if (c.busy) tr("Đang gửi…", "Sending…") else tr("Lưu mã PIN", "Save PIN"), {
            c.quick("pin", JSONObject().put("pin", a).put("on", true)) { ok = true; a = ""; seen = null; why = null; tr("Máy đã nhận mã PIN mới ✓", "The device has the new PIN ✓") }
        }, enabled = Pin.valid(a) && !c.busy)
        c.msg?.let { Text(it.text, Modifier.padding(horizontal = 6.dp), color = if (ok) pal.accent else pal.danger, fontSize = 14.sp) }
    }
}

/** Kiểm tra máy từ xa: đọc kết quả tự kiểm tra máy chuông vừa gửi. */
@Composable
fun RemoteCheckScreen(dev: RemoteCore.Dev, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = remember { Ctl(ctx.applicationContext, dev, scope) }
    MainEffect(Unit) { c.ask() }
    val s = c.status
    val net = c.net
    val rows = checkRows(s)
    var vol by remember { mutableStateOf(false) }
    // Máy tắt mạng thì chưa biết gì mới, không phải app cũ.
    val old = dev.needsUpdate || net == Net.OK
    val bad = rows.count { !it.ok }
    PageScaffold(tr("Kiểm tra máy", "Device check"), onBack) {
        SoftCard { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(when { net == Net.BUSY -> tr("Đang kiểm tra…", "Checking…"); !s.has("bad") -> tr("Chưa có kết quả", "No result yet"); bad == 0 -> tr("Máy sẵn sàng", "Device ready"); else -> tr("Còn %d việc", "%d to do").format(bad) },
                color = if (bad > 0 && net != Net.BUSY) pal.danger else pal.title, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
            Muted(c.netLine(), size = 13)
        } }
        if (s.has("bad")) SettingGroup(null) {
            rows.forEach { r -> SettingRow(r.icon, r.title, sub = r.sub, onClick = if (r.ok) null else when (r.fix) { Fix.VOLUME -> ({ vol = true }); Fix.SOUNDS -> ({ if (!c.busy) c.getSounds() }); null -> null }, trailing = { Icon(if (r.ok) Ico.Check else Ico.Warn, if (r.ok) tr("Đạt", "OK") else tr("Cần xử lý", "Needs attention"), tint = if (r.ok) pal.ok else pal.danger, modifier = Modifier.size(20.dp)) }) }
        } else if (net != Net.BUSY) Muted(if (old) needUpdate() else tr("Chưa liên lạc được với máy. Máy có mạng lại rồi bấm Kiểm tra lại.", "Could not reach the device. Check again when it is online."), Modifier.padding(horizontal = 6.dp))
        c.msg?.let { Muted(it.text, Modifier.padding(horizontal = 6.dp), size = 13, color = pal.accent) }
        PrimaryButton(tr("Kiểm tra lại", "Check again"), { c.ping() }, enabled = net != Net.BUSY, icon = Ico.Shield)
        Muted(tr("App chuông tự kiểm tra mỗi sáng và chiều hôm trước khi khóa bắt đầu.", "The bell app checks itself every morning and on the afternoon before a course starts."), Modifier.padding(horizontal = 6.dp), size = 13)
    }
    if (vol) VolumeSheet(c) { vol = false }
}

/** Việc xử lý được ngay từ xa khi bấm vào dòng có lỗi (1.6c, C15). */
enum class Fix { VOLUME, SOUNDS }

data class CheckRow(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val sub: String, val ok: Boolean, val fix: Fix? = null)

fun checkRows(s: JSONObject): List<CheckRow> {
    val bad = s.optJSONArray("bad")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList()
    val names = bad.filter { it != Checks.Kind.AUTOTIME.name }.map { k ->
        when (k) {
            "NOTIF" -> tr("thông báo", "notifications"); "EXACT" -> tr("hẹn giờ chính xác", "exact alarms"); "FULLSCREEN" -> tr("hiện trên màn hình khóa", "show on lock screen")
            "OVERLAY" -> tr("hiển thị trên ứng dụng khác", "display over other apps"); "DND" -> tr("kêu khi Không làm phiền", "ring in Do Not Disturb"); "BATTERY" -> tr("tối ưu hóa pin", "battery optimization")
            "POPUP" -> tr("cửa sổ khi chạy nền", "pop-ups in background"); "AUTOSTART" -> tr("tự chạy khi bật máy", "autostart"); else -> k
        }
    }
    val music = s.optInt("missingSounds"); val vol = s.optInt("volume", 80); val pct = s.optInt("battery", -1); val charging = s.optBoolean("charging")
    return listOfNotNull(
        CheckRow(Ico.Shield, tr("Quyền của điện thoại", "Phone permissions"), if (names.isEmpty()) tr("Đủ, chuông kêu được cả khi khóa máy", "All set; bells ring even when locked") else tr("Còn thiếu: %s", "Missing: %s").format(names.joinToString(", ")), names.isEmpty()),
        CheckRow(Ico.Music, tr("Nhạc của khóa", "Course sounds"), if (music == 0) tr("Mọi bài đã có trên máy", "All sounds are on the device") else tr("Còn thiếu %d bài, bấm để máy tải về", "%d sounds missing, tap to download").format(music), music == 0, Fix.SOUNDS),
        CheckRow(Ico.Vol, tr("Âm lượng", "Volume"), if (vol >= 30) "$vol%" else tr("%d%%, bấm để chỉnh", "%d%%, tap to change").format(vol), vol >= 30, Fix.VOLUME),
        s.optString("output").takeIf { it.isNotBlank() }?.let { CheckRow(Ico.Spk, tr("Loa", "Speaker"), it, true) },
        CheckRow(Ico.Hist, tr("Giờ của máy", "Device clock"), if (Checks.Kind.AUTOTIME.name in bad) tr("Chưa bật giờ tự động", "Automatic time is off") else tr("Tự động", "Automatic"), Checks.Kind.AUTOTIME.name !in bad),
        if (pct >= 0) CheckRow(Ico.Warn.takeIf { pct < 20 && !charging } ?: Ico.Check, if (charging) tr("Đang sạc", "Charging") else tr("Chưa cắm sạc", "Not charging"), tr("Pin %d%%. Nên cắm sạc suốt khóa", "Battery %d%%. Keep it charging during the course").format(pct), charging || pct >= 20 && !s.optBoolean("course")) else null,
    )
}
