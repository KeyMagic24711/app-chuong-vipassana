package vn.chuongthien.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Pin
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr

/* ---------- Bộ màu ---------- */

/** Ba thẻ xem trước của bộ Cổ điển, Hiện đại và Bầu trời; chạm là đổi ngay. Dùng cho cả hai app. */
@Composable
fun ThemeSetPicker(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(ThemeSet.CLASSIC, ThemeSet.MODERN, ThemeSet.SKY).forEach { i ->
            val on = ThemeSet.current == i
            val shape = RoundedCornerShape(20.dp)
            Column(
                Modifier.weight(1f).clip(shape).background(pal.surface).border(if (on) 2.dp else 1.dp, if (on) pal.primary else pal.line2, shape)
                    .clickable(role = Role.RadioButton) { ThemeSet.set(ctx, i) }.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Dải màu ghép từ 3 đoạn 2 màu: một dải 4 màu làm bộ vẽ của máy ảo Android 14 tắt hẳn, lúc có lúc không (Kiểm thử, bản 1.6d).
                if (i == ThemeSet.SKY) Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(13.dp))) {
                    Row(Modifier.fillMaxSize()) {
                        listOf(Color(0xFFF9D2BD), Color(0xFFFBE8BE), Color(0xFFC4E1F7), Color(0xFFB4C6DC)).zipWithNext { a, b ->
                            Box(Modifier.weight(1f).fillMaxHeight().background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(a, b))))
                        }
                    }
                    Box(Modifier.align(Alignment.Center).size(24.dp).clip(CircleShape).background(Color(0xFFFFD877)).border(2.dp, Color.White, CircleShape))
                } else Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(if (i == 0) Color(0xFFFBF8F1) else Color(0xFFEEF0F8)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.fillMaxWidth(0.7f).height(9.dp).clip(CircleShape).background(Color.White))
                    Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).then(if (i == 0) Modifier.background(Color(0xFF1B2340)) else Modifier.background(Sky.DAWN.row())))
                    Box(Modifier.fillMaxWidth(0.85f).height(9.dp).clip(CircleShape).background(Color.White))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ThemeSet.names[i], Modifier.weight(1f), color = pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    if (on) Icon(Ico.Check, null, tint = pal.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/* ---------- Mã PIN ---------- */

/** Đặt mã PIN mới: nhập hai lần cho khỏi nhầm. */
@Composable
fun NewPinSheet(onDismiss: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var first by remember { mutableStateOf<String?>(null) }
    AppSheet(tr("Đặt mã PIN", "Set a PIN"), onDismiss) {
        key(first) {
            if (first == null) PinPad(tr("Chọn 4 số.", "Choose 4 digits."), { true }) { first = it }
            else PinPad(tr("Nhập lại 4 số vừa chọn.", "Enter the same 4 digits again."), { it == first }) { p ->
                scope.launch(UiMain) { withContext(Dispatchers.Default) { Pin.set(ctx, p) }; Pin.open.value = true; onDone() }
            }
        }
        if (first != null) OutlineButton(tr("Chọn số khác", "Choose other digits"), { first = null })
    }
}

/** Công tắc Chống bấm nhầm trong Cài đặt: bật lần đầu thì đặt PIN, tắt thì phải nhập đúng PIN (hoặc mật khẩu cũ). */
@Composable
fun LockSwitchRow(gate: Gate) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var tick by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    val open by Pin.open.collectAsState(UiMain)
    val pin = remember(tick, resume, open) { Pin.isSet(ctx) }
    val old = remember(tick, resume) { !Pin.isSet(ctx) && Admin.hasPassword(ctx) }
    val on = remember(tick, resume) { prefs.askPassword && (Pin.isSet(ctx) || Admin.hasPassword(ctx)) }
    var make by remember { mutableStateOf(false) }
    SettingRow(
        Ico.Lock, tr("Chống bấm nhầm", "Edit lock"),
        sub = when {
            on && old -> tr("Đang khóa bằng mật khẩu cũ. Chạm để đặt mã PIN 4 số.", "Locked with the old password. Tap to set a 4-digit PIN.")
            on -> tr("Sửa gì cũng phải nhập mã PIN", "Any change needs the PIN")
            else -> tr("Ai cầm máy cũng sửa được", "Anyone holding the phone can edit")
        },
        onClick = when {
            on && old -> ({ gate.any(tr("Nhập mật khẩu cũ để đặt mã PIN.", "Enter the old password to set a PIN.")) { make = true } })
            on -> ({ gate.any(tr("Nhập mã PIN đang dùng để đổi mã mới.", "Enter the current PIN to change it.")) { make = true } })
            else -> null
        },
        help = tr("Bật thì mọi thao tác sửa chuông, lịch khóa, cài đặt đều hỏi mã PIN một lần, dùng tới khi rời app.\n- Xem lịch và nút DỪNG khi chuông kêu không bao giờ hỏi.\n- Quên mã: hỏi người quản trị máy này.",
            "When on, changing bells, courses or settings asks for the PIN once, until you leave the app.\n- Viewing the schedule and the STOP button never ask.\n- Forgot it: ask the person who manages this phone."),
        trailing = {
            AppSwitch(on, { want ->
                if (!want) gate.any(tr("Tắt Chống bấm nhầm.", "Turn off the edit lock.")) { prefs.askPassword = false; tick++ }
                else if (pin) { prefs.askPassword = true; Pin.open.value = false; tick++ }
                else make = true
            })
        },
    )
    if (make) NewPinSheet({ make = false }) { make = false; tick++ }
}

/* ---------- Máy đặt cố định ---------- */

/** Cài đặt › Máy đặt cố định (bản 1.6b, mục AH, Mẫu 43): dùng app làm màn hình chính, ghim màn hình. */
@Composable
fun FixedPhoneGroup(onOpenPin: () -> Unit) {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    MainEffect(resume) { HomeMode.refresh(ctx) }
    val on = HomeMode.on.value
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { HomeMode.refresh(ctx) }
    SectionLabel(tr("Máy đặt cố định", "Fixed phone"))
    SettingGroup(null) {
        SettingRow(Ico.Home, tr("Dùng app làm màn hình chính", "Use the app as home screen"),
            sub = if (on) tr("Đang dùng, nút Home mở Hôm nay", "In use, Home opens Today") else tr("Nút Home luôn mở app này", "Home always opens this app"),
            trailing = {
                AppSwitch(on, { want ->
                    if (!want) HomeMode.stop(ctx)
                    else {
                        val i = HomeMode.requestIntent(ctx)
                        if (i == null) HomeMode.openSettings(ctx)
                        else try { ask.launch(i) } catch (_: Exception) { HomeMode.openSettings(ctx) }
                    }
                })
            })
        Box(Modifier.alpha(if (on) 0.5f else 1f)) {
            SettingRow(Ico.Pin, tr("Ghim màn hình", "Screen pinning"),
                sub = if (on) tr("Tắt vì đang dùng làm màn hình chính", "Off while the app is the home screen") else tr("Không cho chuyển sang app khác", "Keeps others from switching apps"),
                onClick = if (on) null else onOpenPin, help = tr(
                    "Ghim màn hình giữ Vipassana Bell luôn trên màn hình, người khác không chuyển sang app khác được.\n- Bật Ghim màn hình trong cài đặt của máy (nút bên dưới mở đúng chỗ).\n- Mở Vipassana Bell, vào màn ứng dụng gần đây, giữ biểu tượng app và chọn Ghim.\nBỏ ghim: giữ nút Quay lại (máy có 3 nút thì giữ cùng lúc Quay lại và Gần đây), rồi nhập mã mở máy. Khi ghim, máy cũng hướng dẫn cách bỏ ghim.",
                    "Screen pinning keeps Vipassana Bell on the screen, so others cannot switch to another app.\n- Turn on screen pinning in the phone settings (the button on the next screen opens it).\n- Open Vipassana Bell, go to recent apps, hold the app icon and choose Pin.\nTo unpin: hold Back (on phones with 3 buttons, hold Back and Recents together), then enter the phone's unlock code. The phone also shows how to unpin when you pin."), guide = 8)
        }
    }
}

/* ---------- Mở app lần đầu ---------- */

/** Ba bước khi mở app lần đầu: cho phép các quyền, nghe thử, khóa đang chạy. Bước nào cũng bỏ qua được. */
@Composable
fun WizardScreen(onDone: () -> Unit, onStartCourse: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    val items = remember(resume, refresh) { Checks.items(ctx) }
    val scope = rememberCoroutineScope()
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) Checks.open(ctx, Checks.Kind.NOTIF)
        refresh++
        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
    }
    val todo = items.firstOrNull { !it.ok }
    var opened by remember { mutableStateOf<Checks.Kind?>(null) }
    androidx.activity.compose.BackHandler { if (step > 0) step-- else onDone() }
    Column(Modifier.fillMaxSize().background(pal.bg).systemBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RunSegments(3, step)
        Muted(tr("Bước %d trên 3", "Step %d of 3").format(step + 1), size = 13)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            @Composable fun head(t: String, s: String) {
                Text(t, color = pal.title, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold)
                Muted(s)
            }
            when (step) {
                0 -> {
                    head(tr("Cho phép app kêu đúng giờ", "Let the app ring on time"), tr("Máy cần bật các mục này thì chuông mới kêu đúng giờ, kể cả khi khóa màn hình.", "The phone needs these on so bells ring on time, even when locked."))
                    SheetGroup {
                        items.forEach { i ->
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (i.ok) Ico.Check else Ico.Shield, null, tint = if (i.ok) pal.ok else if (i.kind == todo?.kind) pal.primary else pal.ink3, modifier = Modifier.size(20.dp))
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(i.title, color = if (i.ok) pal.ink2 else pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    if (i.kind == todo?.kind) Muted(i.sub, size = 12)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    head(tr("Nghe thử một tiếng chuông", "Listen to one bell"), tr("Đặt máy ở chỗ sẽ dùng rồi nghe. Nhỏ quá thì kéo to lên.", "Put the phone where it will be used and listen. Turn it up if it is too quiet."))
                    var volume by remember { mutableFloatStateOf(prefs.volumePct.toFloat()) }
                    SettingGroup(null) { VolumeSlider(volume, { volume = it }) { prefs.volumePct = volume.toInt() } }
                    OutlineButton(tr("Phát thử 1 tiếng chuông", "Play 1 bell strike"), {
                        scope.launch(UiMain) { AppDb.get(ctx).ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }?.let { RingService.preview(ctx, listOf(it.id)) } }
                    }, icon = Ico.Play)
                    InfoCard(tr("Muốn phát ra loa Bluetooth: nối loa trong cài đặt của máy trước, rồi chọn ở Cài đặt › Chuông kêu ở đâu.", "To use a Bluetooth speaker, connect it in the phone settings first, then choose it in Settings › Where bells play."), icon = Ico.Spk)
                }
                else -> head(tr("Trung tâm đang có khóa thiền không?", "Is a course running now?"), tr("Nếu đang có, chọn khóa và hôm nay là ngày mấy để chuông chạy đúng. Chưa có thì xếp lịch sau ở mục Khóa thiền.", "If so, choose the course and which day today is. If not, schedule one later under Courses."))
            }
        }
        when (step) {
            0 -> {
                if (todo != null) {
                    PrimaryButton(todo.button + ": " + todo.title, {
                        opened = todo.kind
                        if (todo.kind == Checks.Kind.NOTIF && Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS) else Checks.open(ctx, todo.kind)
                    })
                    if (todo.manual && opened == todo.kind) OutlineButton(tr("Đã bật xong", "Done"), {
                        if (todo.kind == Checks.Kind.POPUP) prefs.popupDone = true else prefs.autostartDone = true
                        refresh++
                    })
                    OutlineButton(tr("Để sau", "Later"), { step = 1 })
                } else PrimaryButton(tr("Tiếp", "Next"), { step = 1 })
            }
            1 -> PrimaryButton(tr("Nghe rõ, tiếp", "I hear it, next"), { step = 2 })
            else -> {
                PrimaryButton(tr("Đang có khóa, chọn khóa", "Yes, choose the course"), onStartCourse)
                OutlineButton(tr("Chưa có, vào app", "No, open the app"), onDone)
            }
        }
    }
}
