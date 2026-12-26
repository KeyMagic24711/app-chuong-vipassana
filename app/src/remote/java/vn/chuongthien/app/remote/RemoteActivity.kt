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

/** App Bell Remote (flavor remote). Mở app là vào thẳng màn điều khiển của máy chuông dùng lần trước (Mẫu 13.6). */
class RemoteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Lang.load(this)
        TextSize.load(this)
        ThemeSet.load(this)
        // Nút Phát thử trên các màn dùng chung: máy chuông đang chọn phát (Bell Remote không có dịch vụ chuông).
        Effects.remotePreview = RemoteCore::preview
        // Máy chủ vào thẳng trang Soạn khóa từ lịch của khóa.
        vn.chuongthien.app.khoa.KhoaLink.edit = { id, back -> ChuCourse(id, back) }
        val prefs = Prefs(this)
        pick(intent)
        if (savedInstanceState == null) locked.value = RemoteLock.enabled(this)
        setContent {
            var themeMode by remember { mutableIntStateOf(prefs.themeMode) }
            ChuongTheme(themeMode) {
                if (locked.value) UnlockScreen(onOpen = { locked.value = false })
                else vn.chuongthien.app.khoa.KhoaHost { RemoteApp(themeMode, onThemeChange = { prefs.themeMode = it; themeMode = it }) }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); pick(intent) }

    /** Mở từ thông báo của một máy thì vào đúng máy đó. */
    private fun pick(i: android.content.Intent?) {
        val u = i?.data ?: return
        if (u.scheme == "bellremote" && u.host == "may") u.lastPathSegment?.let { id -> if (RemoteCore.cached(this).items.any { it.id == id }) { RemoteCore.Conf(this).primaryId = id; opened.intValue++ } }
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
        /** Tăng khi mở từ thông báo: màn chính chọn lại máy. */
        val opened = mutableIntStateOf(0)
        private var stoppedAt = 0L
    }
}

// ───────────────────────── Sửa dữ liệu của một máy ─────────────────────────

/** Chữ báo kết quả một lần gửi gói đã sửa. */
fun stateText(s: RemoteCore.State): String = when (s) {
    is RemoteCore.State.Done -> tr("Máy đã nhận ✓", "The device got it ✓")
    is RemoteCore.State.Pending, RemoteCore.State.Net -> tr("Đã gửi. Máy sẽ nhận khi có mạng.", "Sent. The device will get it when online.")
    is RemoteCore.State.Failed -> if (s.result.optBoolean("conflict")) tr("Máy chuông vừa bị sửa tại chỗ. Đã tải lại bản mới, bạn sửa lại giúp.", "The device was just changed locally. The new data is loaded; please redo your change.")
        else if (s.result.optBoolean("update") || s.result.optString("error") in listOf("schema", "unsupported")) needUpdate()
        else tr("Máy chưa nhận được. Thử lại.", "The device could not take it. Try again.")
    RemoteCore.State.Expired, RemoteCore.State.Cancelled, RemoteCore.State.Gone -> tr("Máy không nhận kịp, lệnh đã hủy.", "The device did not respond in time; the command was cancelled.")
}

/**
 * "Sửa app chuông": Hôm nay và Khóa thiền của máy đang chọn, dùng chính các màn của app chuông trên bản dữ liệu riêng của máy đó.
 * Sửa xong bấm "Gửi sang máy" thì cả gói mới đi; máy tắt mạng thì nhận khi có mạng lại.
 */
@Composable
fun EditDeviceScreen(dev: RemoteCore.Dev, themeMode: Int, onThemeChange: (Int) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var load by remember { mutableStateOf<RemoteCore.Load?>(null) }
    var list by remember { mutableStateOf<List<Change>>(emptyList()) }
    val unsent = list.size
    var view by remember { mutableStateOf(false) }
    /** Lần gửi gần nhất: đã gửi những gì, máy nhận chưa. */
    var sent by remember { mutableStateOf<Pair<List<Change>, RemoteCore.State>?>(null) }
    var viewSent by remember { mutableStateOf(false) }
    /** Thay đổi vừa bỏ và bản trước khi bỏ. */
    var dropped by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }
    var dropping by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var gen by remember { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }
    val changed by Effects.changed.collectAsState(UiMain)
    val resume = rememberResumeTick()
    MainEffect(dev.id, reload) {
        Store.select(ctx, dev.id)
        load = null
        // Có thay đổi chưa gửi thì giữ bản đang sửa, không tải đè.
        load = if (RemoteCore.dirty(ctx)) RemoteCore.Load.Ok else RemoteCore.load(ctx, dev.id)
        val pending = Prefs(ctx).remotePendingCmd
        if (load == RemoteCore.Load.Ok && pending.isNotEmpty()) {
            val st = RemoteCore.settle(ctx, RemoteCore.state(ctx, dev.id, pending))
            if (st is RemoteCore.State.Failed) msg = stateText(st)
        }
        list = RemoteCore.changeList(ctx)
    }
    MainEffect(changed, resume, gen) { if (load == RemoteCore.Load.Ok) list = RemoteCore.changeList(ctx) }

    fun send() {
        if (sending) return
        if (dev.needsUpdate) { msg = needUpdate(); return }
        sending = true; msg = null; view = false; dropped = null
        val what = list
        scope.launch(UiMain) {
            msg = when (val s = RemoteCore.sendAll(ctx)) {
                is RemoteCore.Send.Sent -> {
                    val st = RemoteCore.settle(ctx, RemoteCore.await(ctx, dev.id, s.cid))
                    // Xung đột: đã tải lại bản mới, vẽ lại các màn trên bản mới.
                    if (st is RemoteCore.State.Failed && st.result.optBoolean("conflict")) gen++
                    sent = if (st is RemoteCore.State.Done || st is RemoteCore.State.Pending || st is RemoteCore.State.Net) what to st else null
                    stateText(st)
                }
                RemoteCore.Send.NeedsUpdate -> needUpdate()
                RemoteCore.Send.Net -> noContact()
                is RemoteCore.Send.Error -> s.message
            }
            sending = false
            list = RemoteCore.changeList(ctx)
        }
    }
    fun edit(f: suspend () -> Unit) {
        if (dropping || sending) return
        dropping = true
        scope.launch(UiMain) { f(); gen++; msg = null; list = RemoteCore.changeList(ctx); dropping = false }
    }

    // Menu mẫu khóa "Gửi sang máy khác" đặt yêu cầu; bảng chọn máy hiện ở đây.
    val sendReq by Effects.sendProgram.collectAsState(UiMain)
    DisposableEffect(Unit) { onDispose { Effects.sendProgram.value = null } }
    sendReq?.let { (pid, pname) -> SendProgramSheet(dev, pid, pname, onClose = { Effects.sendProgram.value = null }) }

    val l = load
    if (l != RemoteCore.Load.Ok) {
        PageScaffold(tr("Sửa app chuông", "Edit bell app"), onBack) {
            when (l) {
                RemoteCore.Load.NoData -> InfoCard(tr("Máy chưa gửi lịch sang. Mở app chuông trên máy đó khi có mạng.", "The device has not sent its schedule yet. Open the bell app on it while online."), icon = Ico.Info,
                    button = tr("Thử lại", "Try again"), onClick = { reload++ })
                RemoteCore.Load.NeedApp -> InfoCard(tr("App chuông trên máy đó mới hơn. Hãy cập nhật Bell Remote.", "The bell app there is newer. Please update Bell Remote."), icon = Ico.Download)
                RemoteCore.Load.Net -> InfoCard(noContact(), icon = Ico.Warn, button = tr("Thử lại", "Try again"), onClick = { reload++ })
                else -> Muted(tr("Đang tải lịch của máy…", "Loading the device's schedule…"), size = 13)
            }
        }
        return
    }
    // Đăng ký trước màn app chuông: chỉ chạy khi màn đó không còn gì để quay lại (đang ở màn đầu).
    BackHandler { onBack() }
    val nav = remember {
        RemoteNav(onBack, { unsent > 0 || sending || msg != null }) {
            if (unsent > 0 || sending || msg != null) Row(
                Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(pal.surface2).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val mine = Modifier.weight(1f).padding(end = 8.dp)
                when {
                    sending -> Text(tr("Đang gửi sang %s…", "Sending to %s…").format(dev.label), mine, color = pal.ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                    msg != null && sent != null -> UnsentLine(msg!!, mine) { viewSent = true }
                    unsent > 0 -> UnsentLine(msg ?: unsentText(unsent), mine) { view = true }
                    else -> Text(msg.orEmpty(), mine, color = pal.ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                }
                if (unsent > 0 && !sending) SmallPill(if (msg == null) tr("Gửi sang máy", "Send to device") else tr("Gửi lại", "Resend"), { send() })
                else if (!sending) IconBtn(Ico.X, tr("Đóng", "Close"), { msg = null }, tint = pal.ink2, size = 18.dp)
            }
        }
    }
    CompositionLocalProvider(LocalRemoteNav provides nav) { key(gen) { AppRoot(firstRun = false, themeMode = themeMode, onThemeChange = onThemeChange) } }
    if (view) ChangesSheet(list, tr("Gửi sang %s", "Send to %s").format(dev.label), dropping || sending, dropped?.first, { view = false; dropped = null },
        onDrop = { c -> edit { RemoteCore.drop(ctx, c)?.let { dropped = c.title to it } } },
        onUndo = { dropped?.second?.let { s -> edit { RemoteCore.putBack(ctx, s); dropped = null } } },
        onDropAll = { edit { if (RemoteCore.dropAll(ctx)) { view = false; dropped = null } } }, send = { send() },
        allText = tr("Lịch trên Bell Remote trở về đúng như đang có ở %s.", "The schedule on Bell Remote goes back to what %s has now.").format(dev.label))
    sent?.takeIf { viewSent }?.let { (l, st) ->
        val ok = st is RemoteCore.State.Done
        ChangesSheet(l, "", sending, null, { viewSent = false }, {}, {}, {}, send = null, allText = "", title = tr("Đã gửi %d thay đổi", "%d changes sent").format(l.size),
            note = { if (ok) SentNote(true, tr("Máy đã nhận", "The device got it"), "") else SentNote(false, tr("Đang chờ máy có mạng", "Waiting for the device to be online"), tr("%s có mạng lại là tự nhận.", "%s gets them by itself once online.").format(dev.label)) },
            again = if (ok || unsent == 0) null else ({ viewSent = false; send() }))
    }
}

/** Chọn các máy nhận mẫu khóa, gửi, rồi hiện kết quả từng máy. */
@Composable
fun SendProgramSheet(from: RemoteCore.Dev, programId: Long, name: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val others = remember { RemoteCore.cached(ctx).items.filter { it.id != from.id } }
    val picked = remember { mutableStateListOf<String>() }
    var sending by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Pair<RemoteCore.Dev, String>>?>(null) }
    val done = results
    AppSheet(tr("Gửi %s sang", "Send %s to").format(name), { if (!sending) onClose() }, footer = {
        if (done != null) PrimaryButton(tr("Xong", "Done"), onClose)
        else PrimaryButton(if (sending) tr("Đang gửi…", "Sending…") else tr("Gửi cho %d máy", "Send to %d devices").format(picked.size), {
            sending = true
            scope.launch(UiMain) { results = RemoteCore.sendProgram(ctx, programId, others.filter { it.id in picked }); sending = false }
        }, enabled = picked.isNotEmpty() && !sending)
    }) {
        if (done == null) {
            if (others.isEmpty()) Muted(tr("Chưa có máy nào khác.", "No other devices."))
            else SheetGroup { others.forEach { d ->
                val on = d.id in picked
                SheetRow(d.label, { if (!sending) { if (on) picked.remove(d.id) else picked.add(d.id) } }, enabled = !sending) { if (on) Icon(Ico.Check, null, tint = pal.primary, modifier = Modifier.size(20.dp)) }
            } }
            Muted(tr("Máy nhận đã có mẫu cùng tên thì thêm bản mới, không ghi đè.", "If a device already has one with this name, a copy is added; nothing is overwritten."), Modifier.padding(horizontal = 6.dp), size = 13)
        } else done.forEach { (d, t) -> Text(d.label + ": " + t, Modifier.padding(horizontal = 6.dp), color = pal.ink, fontSize = 14.sp) }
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
    PageScaffold(tr("Thêm máy chuông", "Add a bell device"), onBack) {
        Muted(tr("Ở máy chuông: mở Quản trị, Điều khiển từ xa, bấm Tạo mã ghép.", "On the bell device: open Admin, Remote control, tap Create pairing code."))
        PrimaryButton(tr("Quét mã QR", "Scan QR code"), {
            scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false).setOrientationLocked(false)
                .setPrompt(tr("Đưa mã QR trên máy chuông vào khung", "Point the camera at the QR code on the bell device")))
        }, enabled = state !is RemoteCore.Pairing.Waiting, icon = Ico.Qr)
        Muted(tr("Hoặc gõ mã ghép 8 ký tự:", "Or type the 8-character pairing code:"), size = 13)
        OutlinedTextField(code, { code = it.take(12) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Mã ghép", "Pairing code")) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
        val waiting = state is RemoteCore.Pairing.Waiting
        OutlineButton(tr("Ghép máy", "Pair"), { pair(RemoteCore.normCode(code)) }, enabled = RemoteCore.normCode(code).length == 8 && !waiting)
        when (val s = state) {
            is RemoteCore.Pairing.Waiting -> Muted(tr("Đang chờ máy chuông xác nhận…", "Waiting for the bell device to confirm…"))
            is RemoteCore.Pairing.Done -> {
                InfoCard(tr("Đã ghép với %s ✓", "Paired with %s ✓").format(s.bellName.ifBlank { tr("máy chuông", "the bell device") }), icon = Ico.Check)
                // E10: hỏi một lần ngay sau khi ghép; đổi lại ở Cài đặt.
                var busy by remember { mutableStateOf(false) }
                var err by remember { mutableStateOf(false) }
                SectionLabel(tr("Máy này luôn có mạng không?", "Is this device always online?"))
                Muted(tr("Có thì mất liên lạc, ví dụ máy tắt hẳn, bạn được báo. Máy hay tắt mạng thì chọn Không. Đổi lại được ở Cài đặt.", "If yes, you are told when contact is lost, for example when the phone is switched off. Choose No for a phone that is often offline. You can change this in Settings."), Modifier.padding(horizontal = 6.dp))
                if (err) ErrorText(noContact())
                PrimaryButton(tr("Có, mất liên lạc thì báo tôi", "Yes, tell me when contact is lost"), { busy = true; err = false; scope.launch(UiMain) { if (RemoteCore.setOnline(ctx, s.bellId, true)) onPaired() else err = true; busy = false } }, enabled = !busy)
                OutlineButton(tr("Không, máy hay tắt mạng", "No, it is often offline"), onPaired)
            }
            RemoteCore.Pairing.Denied -> Text(tr("Máy chuông không cho phép.", "The bell device declined."), color = pal.danger)
            RemoteCore.Pairing.Wrong -> Text(tr("Mã không đúng hoặc đã hết hạn.", "Wrong or expired code."), color = pal.danger)
            RemoteCore.Pairing.Net -> Text(noContact(), color = pal.danger)
            null -> {}
        }
    }
}
