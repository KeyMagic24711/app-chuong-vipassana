package vn.chuongthien.app.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Effects
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Bản 1.4: app Bell Remote (flavor remote). Màn đầu là danh sách máy chuông (mockup R1). */
class RemoteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Lang.load(this)
        TextSize.load(this)
        ThemeSet.load(this)
        // Nút Phát thử trên các màn dùng chung: máy chuông đang chọn phát (Bell Remote không có dịch vụ chuông).
        Effects.remotePreview = RemoteCore::preview
        val prefs = Prefs(this)
        if (savedInstanceState == null) locked.value = RemoteLock.enabled(this)
        setContent {
            var themeMode by remember { mutableIntStateOf(prefs.themeMode) }
            ChuongTheme(themeMode) {
                if (locked.value) UnlockScreen(onOpen = { locked.value = false })
                else RemoteApp(themeMode, onThemeChange = { prefs.themeMode = it; themeMode = it })
            }
        }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (stoppedAt > 0 && System.currentTimeMillis() - stoppedAt > RemoteLock.RELOCK_MS && RemoteLock.enabled(this)) locked.value = true
        stoppedAt = 0
    }

    companion object {
        /** Đang khóa (R5): giữ qua lần dựng lại màn (xoay máy) trong cùng tiến trình. */
        val locked = mutableStateOf(false)
        private var stoppedAt = 0L
    }
}

/** R5: "Nhập mật khẩu để mở Bell Remote". */
@Composable
fun UnlockScreen(onOpen: () -> Unit) {
    val ctx = LocalContext.current
    var pw by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    PageScaffold("Bell Remote") {
        Muted(tr("Nhập mật khẩu để mở Bell Remote", "Enter the password to open Bell Remote"))
        OutlinedTextField(pw, { pw = it.take(40); wrong = false }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(tr("Mật khẩu", "Password")) }, visualTransformation = PasswordVisualTransformation())
        if (wrong) Text(tr("Mật khẩu không đúng.", "Wrong password."), color = pal.danger, fontSize = 13.sp)
        PrimaryButton(tr("Mở", "Open"), { if (RemoteLock.check(ctx, pw)) onOpen() else wrong = true }, enabled = pw.isNotEmpty())
    }
}

/** Các màn của Bell Remote. */
sealed interface Scr {
    data object Add : Scr
    data object Master : Scr
    data object Settings : Scr
    data object Update : Scr
    data object Guide : Scr
    data class Device(val dev: RemoteCore.Dev) : Scr
    data class Edit(val dev: RemoteCore.Dev) : Scr
}

@Composable
fun RemoteApp(themeMode: Int = 0, onThemeChange: (Int) -> Unit = {}) {
    val ctx = LocalContext.current
    val stack = remember {
        mutableStateListOf<Scr>().apply {
            val pid = RemoteCore.Conf(ctx).primaryId
            if (pid.isNotEmpty()) {
                RemoteCore.cached(ctx).items.firstOrNull { it.id == pid }?.let { add(Scr.Device(it)) }
            }
        }
    }
    val push: (Scr) -> Unit = { stack.add(it) }
    val pop: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    BackHandler(enabled = stack.isNotEmpty()) { pop() }
    when (val top = stack.lastOrNull()) {
        null -> RemoteHome(
            onOpen = { RemoteCore.Conf(ctx).primaryId = it.id; push(Scr.Device(it)) },
            onAdd = { push(Scr.Add) },
            onSettings = { push(Scr.Settings) },
            onMaster = { push(Scr.Master) },
        )
        Scr.Add -> AddDeviceScreen(onBack = pop, onPaired = { stack.clear() })
        Scr.Master -> MasterScreen(onBack = pop)
        Scr.Settings -> RemoteSettingsScreen(themeMode, onThemeChange, onBack = pop, onMaster = { push(Scr.Master) }, onUpdate = { push(Scr.Update) }, onGuide = { push(Scr.Guide) })
        Scr.Guide -> GuideScreen(vn.chuongthien.app.ui.Guide.ADMIN, tr("Hướng dẫn", "Guide"), 6, onBack = pop)
        Scr.Update -> UpdateScreen(onBack = pop)
        is Scr.Device -> DeviceScreen(
            top.dev,
            onBack = { RemoteCore.Conf(ctx).primaryId = ""; pop() },
            onEdit = { push(Scr.Edit(top.dev)) },
            onSettings = { push(Scr.Settings) },
            onMaster = { push(Scr.Master) },
        )
        is Scr.Edit -> EditDeviceScreen(top.dev, themeMode, onThemeChange, onBack = pop)
    }
}

/** Dòng phiên bản: chạm 10 lần mở màn ẩn Kích hoạt máy chủ (R4). Tuyệt đối không ghi "máy chủ" hay "máy phụ" để giữ bí mật. */
@Composable
private fun VersionLine(onMaster: () -> Unit) {
    val taps = remember { SecretTaps() }
    Text(
        tr("Phiên bản %s", "Version %s").format(BuildConfig.VERSION_NAME),
        Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
            if (taps.tap(System.currentTimeMillis())) onMaster()
        }.padding(vertical = 14.dp),
        color = pal.ink3, fontSize = 12.sp, textAlign = TextAlign.Center,
    )
}

/** Đếm chạm vào dòng Phiên bản: đủ [need] lần liền nhau, mỗi lần cách lần trước dưới [gapMs], thì trả về true và đếm lại. */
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

private fun ago(ms: Long): String {
    val d = (System.currentTimeMillis() - ms).coerceAtLeast(0)
    return when {
        d < 2 * 60_000 -> tr("Liên lạc vừa xong", "Seen just now")
        d < 60 * 60_000 -> tr("Liên lạc %d phút trước", "Last seen %d min ago").format(d / 60_000)
        d < 24 * 3600_000 -> tr("Liên lạc %d giờ trước", "Last seen %d h ago").format(d / 3600_000)
        else -> tr("Mất liên lạc từ %s", "No contact since %s").format(java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ms)))
    }
}

/** Các dòng trạng thái của một máy (R1, R2). Không hiện dòng "Đang kêu" vì trạng thái đồng bộ định kỳ không phải tức thời. */
fun statusLines(d: RemoteCore.Dev): List<String> {
    val s = d.status
    val out = ArrayList<String>()
    if (d.needsUpdate) out += tr("Máy cần cập nhật", "Device needs update")
    if (s.optLong("pauseUntil", 0L) > System.currentTimeMillis()) out += tr("Đang tạm tắt đến %s", "Paused until %s").format(Scheduler.hhmm(s.optLong("pauseUntil")))
    val next = s.optJSONObject("next")
    if (next != null) out += tr("Chuông kế tiếp %s %s", "Next bell %s %s").format(Scheduler.hhmm(next.optLong("at")), next.optString("name")).trim()
    else if (s.has("at")) out += tr("Hôm nay hết chuông", "No more bells today")
    if (s.has("battery")) out += tr("Pin %d%%", "Battery %d%%").format(s.optInt("battery"))
    return out
}

// ───────────────────────── R1: chọn trung tâm / máy chuông ─────────────────────────

@Composable
fun RemoteHome(onOpen: (RemoteCore.Dev) -> Unit, onAdd: () -> Unit, onSettings: () -> Unit, onMaster: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(RemoteCore.cached(ctx)) }
    var loading by remember { mutableStateOf(true) }
    var menu by remember { mutableStateOf<RemoteCore.Dev?>(null) }
    var renaming by remember { mutableStateOf<RemoteCore.Dev?>(null) }
    var removing by remember { mutableStateOf<RemoteCore.Dev?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    MainEffect(reload, resume) { loading = true; list = RemoteCore.devices(ctx); loading = false }

    PageScaffold("Bell Remote") {
        // Không ghi "Máy chủ" hay "Máy phụ" trên giao diện thông thường (chủ dự án yêu cầu ẩn tuyệt đối).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Chọn máy chuông", "Choose a bell device"), Modifier.weight(1f), color = pal.ink2, fontSize = 13.sp)
            IconBtn(Ico.Sliders, tr("Cài đặt", "Settings"), onSettings)
        }
        if (list.offline && !loading) Muted(tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later."), size = 13, color = pal.danger)
        if (list.items.isEmpty() && !loading) InfoCard(tr("Chưa có máy nào. Ghép máy chuông bằng mã hoặc QR để bắt đầu.",
            "No devices yet. Pair a bell device by code or QR to begin."), icon = Ico.Info)
        list.items.forEach { d ->
            SoftCard(onClick = { onOpen(d) }) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.name.ifBlank { tr("Máy chuông", "Bell device") }, Modifier.weight(1f), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        IconBtn(Ico.More, tr("Tùy chọn máy", "Device options"), { menu = d }, tint = pal.ink2, size = 20.dp)
                    }
                    if (d.seen > 0) Muted(ago(d.seen), size = 12)
                    statusLines(d).forEach { Muted(it, size = 13, color = if (it == tr("Máy cần cập nhật", "Device needs update")) pal.danger else pal.ink2) }
                }
            }
        }
        OutlineButton(tr("Thêm máy bằng mã hoặc QR", "Add device by code or QR"), onAdd, icon = Ico.Qr)
        VersionLine(onMaster)
    }

    menu?.let { d ->
        AppDialog(d.name.ifBlank { tr("Máy chuông", "Bell device") }, { menu = null }, dismiss = tr("Đóng", "Close")) {
            TextButton(onClick = { menu = null; renaming = d }) { Text(tr("Đổi tên máy", "Rename device"), color = pal.accent) }
            TextButton(onClick = { menu = null; removing = d }) { Text(tr("Xóa máy khỏi danh sách", "Remove from the list"), color = pal.danger) }
        }
    }
    renaming?.let { d ->
        var name by remember(d.id) { mutableStateOf(d.name) }
        AppDialog(tr("Đổi tên máy", "Rename device"), { renaming = null }, confirm = tr("Lưu", "Save"), confirmEnabled = name.isNotBlank(),
            onConfirm = { renaming = null; scope.launch(UiMain) { RemoteCore.rename(ctx, d.id, name); reload++ } }) {
            OutlinedTextField(name, { name = it.take(60) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
    removing?.let { d ->
        AppDialog(tr("Xóa máy khỏi danh sách?", "Remove device from the list?"), { removing = null }, confirm = tr("Xóa", "Remove"), danger = true,
            onConfirm = { removing = null; scope.launch(UiMain) { RemoteCore.remove(ctx, d.id); reload++ } }) {
            Muted(tr("Máy vẫn chạy bình thường. Muốn điều khiển lại thì ghép lại.", "The device keeps working. Pair it again to control it."))
        }
    }
}

// ───────────────────────── R2: một máy ─────────────────────────

/** Dải "Đang điều khiển: <tên>" ở đầu mọi màn của một máy (R2). */
@Composable
fun ControlBanner(name: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(pal.primary).statusBarsPadding().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(tr("Đang điều khiển: %s", "Controlling: %s").format(name), Modifier.weight(1f), color = pal.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        TextButton(onClick = onAction) { Text(action, color = pal.onPrimary) }
    }
}

/** Chữ báo kết quả một lệnh hay một lần gửi gói (R2). */
fun stateText(s: RemoteCore.State): String = when (s) {
    is RemoteCore.State.Done -> tr("Máy đã nhận ✓", "Received ✓")
    is RemoteCore.State.Pending, RemoteCore.State.Net -> tr("Máy chưa nhận. Máy sẽ nhận khi có mạng.", "Not received yet. The device will get it when online.")
    is RemoteCore.State.Failed -> if (s.result.optBoolean("conflict")) tr("Máy vừa bị sửa tại chỗ. Đã tải lại bản mới, bạn sửa lại giúp.", "The device was just changed locally. The new data is loaded; please redo your change.")
        else if (s.result.optBoolean("update")) tr("Máy cần cập nhật lên bản 1.4 mới điều khiển được.", "The device must be updated to 1.4 before it can be controlled.")
        else tr("Máy báo lỗi: %s", "The device reported an error: %s").format(s.result.optString("error"))
    RemoteCore.State.Expired, RemoteCore.State.Gone -> tr("Máy không nhận kịp, lệnh đã hủy.", "The device did not respond in time; the command was cancelled.")
}

@Composable
fun DeviceScreen(dev: RemoteCore.Dev, onBack: () -> Unit, onEdit: () -> Unit, onSettings: () -> Unit = {}, onMaster: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var load by remember { mutableStateOf<RemoteCore.Load?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var pauseAsk by remember { mutableStateOf(false) }
    var strikes by remember { mutableIntStateOf(3) }
    var vol by remember(dev.id) { mutableFloatStateOf(dev.status.optInt("volume", 80).toFloat()) }
    var volDirty by remember(dev.id) { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var ask by remember { mutableStateOf(if (dev.status.has("askPassword")) dev.status.optBoolean("askPassword") else null) }
    var pwAsk by remember { mutableStateOf(false) }
    MainEffect(dev.id, reload) {
        msg = null
        // Có thay đổi chưa gửi thì giữ bản đang sửa, không tải đè.
        Store.select(ctx, dev.id)
        dirty = RemoteCore.dirty(ctx)
        load = if (dirty) RemoteCore.Load.Ok else RemoteCore.load(ctx, dev.id)
        val pending = Prefs(ctx).remotePendingCmd
        if (pending.isNotEmpty()) msg = stateText(RemoteCore.settle(ctx, RemoteCore.state(ctx, dev.id, pending)))
    }

    fun run(type: String, body: JSONObject? = null, text: (RemoteCore.State) -> String = ::stateText, onDone: () -> Unit = {}) {
        if (dev.needsUpdate) { msg = tr("Máy cần cập nhật lên bản 1.4 mới điều khiển được.", "The device must be updated to 1.4 before it can be controlled."); return }
        busy = true; msg = tr("Đang gửi…", "Sending…")
        scope.launch(UiMain) {
            msg = when (val s = RemoteCore.command(ctx, dev.id, type, body)) {
                is RemoteCore.Send.Sent -> RemoteCore.await(ctx, dev.id, s.cid).also { if (it is RemoteCore.State.Done) onDone() }.let(text)
                RemoteCore.Send.NeedsUpdate -> tr("Máy cần cập nhật lên bản 1.4 mới điều khiển được.", "The device must be updated to 1.4 before it can be controlled.")
                RemoteCore.Send.Net -> tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later.")
                is RemoteCore.Send.Error -> s.message
            }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().background(pal.bg)) {
        ControlBanner(dev.name.ifBlank { tr("Máy chuông", "Bell device") }, tr("Đổi máy", "Switch"), onBack)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (dev.seen > 0) Muted(ago(dev.seen), Modifier.weight(1f), size = 12)
                        if (dev.app.isNotEmpty()) Muted(tr("App chuông %s", "Bell app %s").format(dev.app), size = 12)
                        IconBtn(Ico.Sliders, tr("Cài đặt", "Settings"), onSettings, tint = pal.ink2, size = 18.dp)
                    }
                    statusLines(dev).forEach { Muted(it, size = 13, color = pal.ink) }
                }
            }

            // Đánh chuông thủ công: đúng 4 file có sẵn (1, 3, 6, 9 tiếng) + nút Dừng chuông luôn hiển thị cố định mọi lúc.
            SoftCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ico.Bell, null, tint = pal.gold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Đánh chuông ngay", "Ring bell now"), Modifier.weight(1f), color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Muted(tr("%d tiếng chuông", "%d bell strikes").format(strikes), size = 12)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 3, 6, 9).forEach { n ->
                            val picked = strikes == n
                            SmallPill(
                                text = tr("%d tiếng", "%d").format(n),
                                onClick = { strikes = n },
                                modifier = Modifier.weight(1f),
                                bg = if (picked) pal.surface2 else pal.bg,
                                fg = if (picked) pal.accent else pal.ink2,
                            )
                        }
                    }
                    PrimaryButton(
                        tr("Thử chuông", "Test bell"),
                        { run("test_bell", JSONObject().put("uri", "raw:bell_$strikes")) },
                        enabled = !busy,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlineButton(tr("Dừng chuông", "Stop bell"), { run("stop") }, Modifier.weight(1f), danger = true, enabled = !busy)
                        val paused = dev.status.optLong("pauseUntil", 0L) > System.currentTimeMillis()
                        if (paused) OutlineButton(tr("Bật lại chuông", "Resume bells"), { run("resume") }, Modifier.weight(1f), enabled = !busy)
                        else OutlineButton(tr("Tạm tắt", "Pause"), { pauseAsk = true }, Modifier.weight(1f), enabled = !busy)
                    }
                }
            }

            // Thanh kéo Âm lượng trực tiếp trên giao diện chính
            SoftCard {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ico.Vol, null, tint = pal.gold, modifier = Modifier.size(18.dp))
                        Text(tr("Âm lượng", "Volume"), Modifier.weight(1f).padding(start = 8.dp), color = pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        Text("${vol.toInt()}%", color = pal.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                        if (volDirty && !busy) {
                            Spacer(Modifier.width(8.dp))
                            SmallPill(tr("Gửi", "Send"), { volDirty = false; run("volume", JSONObject().put("pct", vol.toInt())) })
                        }
                    }
                    Slider(
                        value = vol,
                        onValueChange = { vol = it; volDirty = true },
                        valueRange = 5f..100f,
                        enabled = !busy,
                        colors = SliderDefaults.colors(thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.line2),
                    )
                }
            }

            msg?.let { Text(it, color = pal.accent, fontSize = 13.5.sp, fontWeight = FontWeight.Medium) }
            OutlineButton(tr("Cập nhật app chuông", "Update the bell app"), { run("update", text = ::updateText) }, enabled = !busy, icon = Ico.Download)
            Text(tr("Mật khẩu máy chuông", "Bell device password"), color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            SettingGroup(null) {
                SettingRow(Ico.Lock, tr("Hỏi mật khẩu", "Ask for password"),
                    value = when (ask) { true -> tr("Đang bật", "On"); false -> tr("Đang tắt", "Off"); null -> "" },
                    sub = tr("Bấm để %s", "Tap to %s").format(if (ask == true) tr("tắt", "turn off") else tr("bật", "turn on")),
                    onClick = { if (!busy) { val want = ask != true; run("admin", JSONObject().put("askPassword", want), onDone = { ask = want }) } })
                SettingRow(Ico.Key, tr("Đổi mật khẩu máy chuông", "Change device password"), onClick = { if (!busy) pwAsk = true })
            }
            when (load) {
                null -> Muted(tr("Đang tải dữ liệu của máy…", "Loading device data…"), size = 13)
                RemoteCore.Load.NoData -> InfoCard(tr("Máy chưa gửi dữ liệu. Mở app chuông trên máy đó khi có mạng.", "The device has not sent its data yet. Open the bell app on it while online."), icon = Ico.Info)
                RemoteCore.Load.Net -> InfoCard(tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later."), icon = Ico.Warn,
                    button = tr("Thử lại", "Try again"), onClick = { reload++ })
                RemoteCore.Load.Ok -> {
                    PrimaryButton(tr("Sửa chương trình, chuông, lịch khóa", "Edit programs, bells, courses"), onEdit)
                    if (dirty) InfoCard(tr("Có thay đổi chưa gửi.", "There are unsent changes."), icon = Ico.Upload, button = tr("Gửi cho máy", "Send to device"), onClick = onEdit)
                }
            }
            VersionLine(onMaster)
        }
    }

    if (pauseAsk) {
        val opts = listOf(30, 60, 120, 240)
        AppDialog(tr("Tạm tắt chuông", "Pause bells"), { pauseAsk = false }) {
            Muted(tr("Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì tự bật lại.", "No bell rings while paused. They come back on by themselves."), size = 13)
            opts.forEach { m ->
                TextButton(onClick = { pauseAsk = false; run("pause", JSONObject().put("until", System.currentTimeMillis() + m * 60_000L)) }) {
                    Text(if (m < 60) tr("%d phút", "%d minutes").format(m) else tr("%d giờ", "%d hours").format(m / 60), color = pal.accent)
                }
            }
        }
    }
    if (pwAsk) {
        var a by remember { mutableStateOf("") }
        var b by remember { mutableStateOf("") }
        val ok = a.length >= 4 && a == b
        AppDialog(tr("Đổi mật khẩu máy chuông", "Change device password"), { pwAsk = false }, confirm = tr("Gửi", "Send"), confirmEnabled = ok,
            onConfirm = { pwAsk = false; run("admin", JSONObject().put("password", a)) }) {
            Muted(tr("Mật khẩu mới của máy chuông, ít nhất 4 ký tự.", "The bell device's new password, at least 4 characters."), size = 13)
            OutlinedTextField(a, { a = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mật khẩu mới", "New password")) },
                visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(b, { b = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Nhập lại", "Repeat")) },
                visualTransformation = PasswordVisualTransformation())
            if (b.isNotEmpty() && a != b) Text(tr("Hai lần nhập không khớp.", "The two entries do not match."), color = pal.danger, fontSize = 13.sp)
        }
    }
}

/** Kết quả lệnh cập nhật app chuông (R2). */
fun updateText(s: RemoteCore.State): String = when (s) {
    is RemoteCore.State.Done -> if (s.result.optBoolean("latest")) tr("Máy đang dùng bản mới nhất (%s).", "The device already has the latest version (%s).").format(s.result.optString("version"))
        else tr("Máy đã tải bản %s. Ở máy chuông, bấm thông báo để cài.", "The device downloaded %s. Tap the notification on the bell device to install.").format(s.result.optString("version"))
    is RemoteCore.State.Pending, RemoteCore.State.Net -> tr("Đã gửi. Máy sẽ tự tải bản mới khi nhận lệnh.", "Sent. The device will download the update when it gets the command.")
    is RemoteCore.State.Failed -> tr("Máy chưa tải được bản mới. Thử lại sau.", "The device could not download the update. Try again later.")
    else -> stateText(s)
}

// ───────────────────────── Sửa dữ liệu của một máy ─────────────────────────

/**
 * Sửa chương trình, chuông, lịch khóa của máy đang chọn bằng chính các màn của app chuông (kế hoạch 4.5), trên bản dữ liệu
 * riêng của máy đó. Thanh dưới: có thay đổi chưa gửi thì "Gửi cho máy" (gửi cả gói, 4.7), rồi báo máy đã nhận hay chưa.
 */
@Composable
fun EditDeviceScreen(dev: RemoteCore.Dev, themeMode: Int, onThemeChange: (Int) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var dirty by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var gen by remember { mutableIntStateOf(0) }
    val changed by Effects.changed.collectAsState(UiMain)
    val resume = rememberResumeTick()
    MainEffect(changed, resume, gen) { dirty = RemoteCore.dirty(ctx) }

    // R6: menu chương trình "Gửi sang máy khác" đặt yêu cầu; hộp chọn máy hiện ở đây.
    val sendReq by Effects.sendProgram.collectAsState(UiMain)
    DisposableEffect(Unit) { onDispose { Effects.sendProgram.value = null } }
    sendReq?.let { (pid, pname) -> SendProgramDialog(dev, pid, pname, onClose = { Effects.sendProgram.value = null }) }

    // Đăng ký trước màn app chuông: chỉ chạy khi màn đó không còn gì để quay lại (đang ở màn đầu).
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().background(pal.bg)) {
        ControlBanner(dev.name.ifBlank { tr("Máy chuông", "Bell device") }, tr("Xong", "Done"), onBack)
        val bar = dirty || sending || msg != null
        // Dải trên đã chừa thanh trạng thái, thanh dưới đã chừa thanh điều hướng: màn app chuông bên trong không chừa lại lần nữa.
        Box(Modifier.fillMaxWidth().weight(1f).consumeWindowInsets(if (bar) WindowInsets.systemBars else WindowInsets.statusBars)) {
            key(gen) { AppRoot(firstRun = false, themeMode = themeMode, onThemeChange = onThemeChange) }
        }
        if (bar) Row(
            Modifier.fillMaxWidth().background(pal.surface).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when {
                    sending -> tr("Đang tải nhạc lên (nếu có) và gửi…", "Uploading sounds (if any) and sending…")
                    msg != null -> msg!!
                    else -> tr("Có thay đổi chưa gửi.", "There are unsent changes.")
                },
                Modifier.weight(1f).padding(end = 8.dp), color = pal.ink, fontSize = 13.5.sp,
            )
            if (dirty && !sending) SmallPill(if (msg == null) tr("Gửi cho máy", "Send to device") else tr("Gửi lại", "Resend"), {
                if (dev.needsUpdate) { msg = tr("Máy cần cập nhật lên bản 1.4 mới điều khiển được.", "The device must be updated to 1.4 before it can be controlled."); return@SmallPill }
                sending = true; msg = null
                scope.launch(UiMain) {
                    msg = when (val s = RemoteCore.sendAll(ctx)) {
                        is RemoteCore.Send.Sent -> {
                            val st = RemoteCore.settle(ctx, RemoteCore.await(ctx, dev.id, s.cid))
                            // Xung đột: đã tải lại bản mới, vẽ lại các màn trên bản mới.
                            if (st is RemoteCore.State.Failed && st.result.optBoolean("conflict")) gen++
                            stateText(st)
                        }
                        RemoteCore.Send.NeedsUpdate -> tr("Máy cần cập nhật lên bản 1.4 mới điều khiển được.", "The device must be updated to 1.4 before it can be controlled.")
                        RemoteCore.Send.Net -> tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later.")
                        is RemoteCore.Send.Error -> s.message
                    }
                    sending = false
                    dirty = RemoteCore.dirty(ctx)
                }
            })
            else if (msg != null && !sending) IconBtn(Ico.X, tr("Đóng", "Close"), { msg = null }, tint = pal.ink2, size = 18.dp)
        }
    }
}

/** R6: chọn các máy nhận chương trình, gửi, rồi hiện kết quả từng máy. */
@Composable
fun SendProgramDialog(from: RemoteCore.Dev, programId: Long, name: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val others = remember { RemoteCore.cached(ctx).items.filter { it.id != from.id } }
    val picked = remember { mutableStateListOf<String>() }
    var sending by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Pair<RemoteCore.Dev, String>>?>(null) }
    val done = results
    AppDialog(
        tr("Gửi chương trình", "Send program"), { if (!sending) onClose() },
        confirm = if (done == null) tr("Gửi cho %d máy", "Send to %d devices").format(picked.size) else null,
        confirmEnabled = picked.isNotEmpty() && !sending,
        onConfirm = {
            sending = true
            scope.launch(UiMain) { results = RemoteCore.sendProgram(ctx, programId, others.filter { it.id in picked }); sending = false }
        },
        dismiss = if (sending) null else if (done == null) tr("Hủy", "Cancel") else tr("Đóng", "Close"),
    ) {
        Muted(tr("Chương trình: %s (từ %s)", "Program: %s (from %s)").format(name, from.name.ifBlank { tr("máy này", "this device") }), size = 13)
        if (done == null) {
            Muted(tr("Máy nhận đã có chương trình cùng tên thì thêm bản mới tên \"%s (2)\", không ghi đè.", "If a device already has a program with this name, a copy named \"%s (2)\" is added; nothing is overwritten.").format(name), size = 12)
            if (others.isEmpty()) Muted(tr("Chưa có máy nào khác.", "No other devices."))
            others.forEach { d ->
                Row(Modifier.fillMaxWidth().clickable(enabled = !sending) { if (d.id in picked) picked.remove(d.id) else picked.add(d.id) },
                    verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(d.id in picked, { on -> if (on) picked.add(d.id) else picked.remove(d.id) }, enabled = !sending)
                    Text(d.name.ifBlank { tr("Máy chuông", "Bell device") }, color = pal.ink)
                }
            }
            if (sending) Muted(tr("Đang gửi…", "Sending…"), size = 13)
        } else done.forEach { (d, t) ->
            Text(d.name.ifBlank { tr("Máy chuông", "Bell device") } + ": " + t, color = pal.ink, fontSize = 13.5.sp)
        }
    }
}

// ───────────────────────── R3: thêm máy ─────────────────────────

@Composable
fun AddDeviceScreen(onBack: () -> Unit, onPaired: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<RemoteCore.Pairing?>(null) }
    var sentCode by remember { mutableStateOf("") }
    // Đang chờ máy chuông bấm Cho phép: hỏi Worker mỗi 2 giây (tối đa 10 phút, chỉ khi đang ở màn này).
    if (state is RemoteCore.Pairing.Waiting) LaunchedEffect(sentCode) {
        repeat(300) {
            delay(2000)
            val s = RemoteCore.pairStatus(ctx, sentCode)
            if (s !is RemoteCore.Pairing.Waiting && s !is RemoteCore.Pairing.Net) { state = s; return@LaunchedEffect }
        }
        state = RemoteCore.Pairing.Wrong
    }
    fun pair(c: String) { sentCode = c; state = null; scope.launch(UiMain) { state = RemoteCore.claim(ctx, c) } }
    val scan = rememberLauncherForActivityResult(ScanContract()) { r ->
        val c = r.contents?.let { RemoteCore.normCode(it) }.orEmpty()
        if (c.length == 8) { code = c; pair(c) } else if (r.contents != null) state = RemoteCore.Pairing.Wrong
    }
    PageScaffold(tr("Thêm máy", "Add device"), onBack) {
        Muted(tr("Quét mã QR hoặc nhập mã ghép 8 ký tự hiện trên máy chuông.", "Scan the QR code or type the 8-character pairing code shown on the bell device."))
        OutlineButton(tr("Quét mã QR", "Scan QR code"), {
            scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false).setOrientationLocked(false)
                .setPrompt(tr("Đưa mã QR trên máy chuông vào khung", "Point the camera at the QR code on the bell device")))
        }, enabled = state !is RemoteCore.Pairing.Waiting, icon = Ico.Qr)
        Muted(tr("Hoặc gõ mã:", "Or type the code:"), size = 13)
        OutlinedTextField(code, { code = it.take(12) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mã ghép", "Pairing code")) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
        val waiting = state is RemoteCore.Pairing.Waiting
        PrimaryButton(tr("Ghép máy", "Pair"), { pair(RemoteCore.normCode(code)) }, enabled = RemoteCore.normCode(code).length == 8 && !waiting)
        when (val s = state) {
            is RemoteCore.Pairing.Waiting -> Muted(tr("Đang chờ máy chuông xác nhận…", "Waiting for the bell device to confirm…"))
            is RemoteCore.Pairing.Done -> {
                InfoCard(tr("Đã ghép với %s ✓", "Paired with %s ✓").format(s.bellName.ifBlank { tr("máy chuông", "the bell device") }), icon = Ico.Check,
                    button = tr("Xong", "Done"), onClick = onPaired)
            }
            RemoteCore.Pairing.Denied -> Text(tr("Máy chuông không cho phép.", "The bell device declined."), color = pal.danger)
            RemoteCore.Pairing.Wrong -> Text(tr("Mã không đúng hoặc đã hết hạn.", "Wrong or expired code."), color = pal.danger)
            RemoteCore.Pairing.Net -> Text(tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later."), color = pal.danger)
            null -> {}
        }
    }
}

// ───────────────────────── R4: máy chủ ─────────────────────────

@Composable
fun MasterScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var master by remember { mutableStateOf(RemoteCore.Conf(ctx).master) }
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var askRelease by remember { mutableStateOf(false) }
    PageScaffold(tr("Kích hoạt máy chủ", "Activate main controller"), onBack) {
        Muted(tr("Máy chủ điều khiển được mọi máy chuông. Kích hoạt ở máy này thì máy chủ cũ mất quyền ngay.",
            "The main controller can control every bell device. Activating here removes the old main controller at once."))
        if (master) {
            InfoCard(tr("Máy này là máy chủ ✓", "This phone is the main controller ✓"), icon = Ico.Check)
            OutlineButton(tr("Bỏ quyền chủ", "Give up main control"), { askRelease = true }, danger = true)
        } else {
            OutlinedTextField(code, { code = it.take(200) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mã chủ", "Main code")) },
                visualTransformation = PasswordVisualTransformation())
            PrimaryButton(tr("Kích hoạt", "Activate"), {
                busy = true; msg = null
                scope.launch(UiMain) {
                    when (val r = RemoteCore.activate(ctx, code)) {
                        RemoteCore.Activate.Ok -> { master = true; code = "" }
                        is RemoteCore.Activate.Wrong -> msg = tr("Mã chủ không đúng. Còn %d lần thử.", "Wrong main code. %d tries left.").format(r.left)
                        is RemoteCore.Activate.Blocked -> msg = tr("Nhập sai nhiều lần. Thử lại sau %d phút.", "Too many wrong tries. Try again in %d minutes.").format(r.minutes)
                        RemoteCore.Activate.Net -> msg = tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later.")
                    }
                    busy = false
                }
            }, enabled = code.isNotBlank() && !busy)
        }
        msg?.let { Text(it, color = pal.danger, fontSize = 13.sp) }
    }
    if (askRelease) AppDialog(tr("Bỏ quyền chủ trên máy này?", "Give up main control on this phone?"), { askRelease = false },
        confirm = tr("Bỏ quyền chủ", "Give up main control"), danger = true,
        onConfirm = { askRelease = false; scope.launch(UiMain) { if (RemoteCore.release(ctx)) master = false else msg = tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later.") } })
}

// ───────────────────────── R5: cài đặt ─────────────────────────

@Composable
fun RemoteSettingsScreen(themeMode: Int, onThemeChange: (Int) -> Unit, onBack: () -> Unit, onMaster: () -> Unit, onUpdate: () -> Unit, onGuide: () -> Unit = {}) {
    val ctx = LocalContext.current
    PageScaffold(tr("Cài đặt", "Settings"), onBack) {
        Muted(tr("Ngôn ngữ", "Language"), size = 12)
        Segmented(Lang.modes.map { Lang.modeName(it) }, Lang.modes.indexOf(Lang.mode)) { Lang.set(ctx, Lang.modes[it]) }
        Muted(tr("Giao diện", "Theme"), size = 12)
        Segmented(listOf(tr("Theo máy", "Auto"), tr("Sáng", "Light"), tr("Tối", "Dark")), themeMode, onThemeChange)
        var lockOn by remember { mutableStateOf(RemoteLock.enabled(ctx)) }
        var setPw by remember { mutableStateOf(false) }
        SettingRow(Ico.Lock, tr("Khóa bằng mật khẩu", "Lock with password"), sub = tr("Mở Bell Remote phải nhập mật khẩu", "Ask for a password when opening Bell Remote"),
            trailing = { AppSwitch(lockOn, { on -> if (on) setPw = true else { RemoteLock.clear(ctx); lockOn = false } }) })
        SettingRow(Ico.Info, tr("Hướng dẫn", "Guide"), sub = tr("Điều khiển từ xa", "Remote control"), onClick = onGuide)
        SettingRow(Ico.Download, tr("Cập nhật ứng dụng", "App update"), onClick = onUpdate)
        VersionLine(onMaster)
        if (setPw) {
            var a by remember { mutableStateOf("") }
            var b by remember { mutableStateOf("") }
            AppDialog(tr("Khóa bằng mật khẩu", "Lock with password"), { setPw = false }, confirm = tr("Lưu", "Save"),
                confirmEnabled = a.length >= RemoteLock.MIN && a == b,
                onConfirm = { RemoteLock.set(ctx, a); lockOn = true; setPw = false }) {
                Muted(tr("Ít nhất 4 ký tự. Quên mật khẩu thì phải xóa dữ liệu Bell Remote rồi ghép lại.", "At least 4 characters. If you forget it, clear Bell Remote's data and pair again."), size = 13)
                OutlinedTextField(a, { a = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mật khẩu", "Password")) },
                    visualTransformation = PasswordVisualTransformation())
                OutlinedTextField(b, { b = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Nhập lại", "Repeat")) },
                    visualTransformation = PasswordVisualTransformation())
            }
        }
    }
}

/** Giữ tên cũ cho test khung (Lần 4): màn đầu của Bell Remote. */
@Composable
fun RemoteHome() = RemoteHome(onOpen = {}, onAdd = {}, onSettings = {}, onMaster = {})
