package vn.chuongthien.app.remote

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*
import java.util.Calendar

/** Các bảng kéo lên của màn điều khiển. */
private enum class Sh { DEVS, VOLUME, SHIFT, PAUSE, NEED, NEAR }

private val WHITE = Color.White

/**
 * Màn chính của Bell Remote (Mẫu 13.6): trên cùng là máy đang điều khiển và tình trạng liên lạc, rồi chuông kế tiếp,
 * hai nút vuông Đánh chuông và Dừng chuông, các việc xử lý nhanh. Phần sửa lịch nằm ở "Sửa app chuông".
 */
@Composable
fun ControlScreen(dev: RemoteCore.Dev, onPick: (RemoteCore.Dev) -> Unit, onAdd: () -> Unit, onEdit: () -> Unit, onSettings: () -> Unit, onGone: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = remember(dev.id) { Ctl(ctx.applicationContext, dev, scope) }
    var strikes by remember { mutableIntStateOf(RemoteCore.Conf(ctx).strikes) }
    var sheet by remember { mutableStateOf<Sh?>(null) }
    var unsent by remember { mutableIntStateOf(0) }
    var near by remember(dev.id) { mutableStateOf(RemoteCore.Conf(ctx).near(dev.id)) }
    var beat by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()

    MainEffect(dev.id, resume) {
        Store.select(ctx, dev.id)
        unsent = RemoteCore.changes(ctx)
        c.refresh()
        // Mới liên lạc trong 1 phút thì khỏi hỏi thêm.
        if (c.serverNow() - c.dev.seen > 60_000) c.ask()
    }
    // Đang mở màn này: cứ 10 giây lấy trạng thái một lần, đang kêu thì 3 giây; mỗi nửa giây chạy lại đồng hồ đếm lùi.
    LaunchedEffect(dev.id, resume) {
        var n = 0
        while (true) {
            delay(500); beat++; n++; c.tick()
            if (n % (if (c.ring != null) 6 else 20) == 0) scope.launch(UiMain) { c.refresh() }
        }
    }
    LaunchedEffect(c.msg) { if (c.msg != null) { delay(if (c.msg?.action != null) 10_000 else 6_000); c.msg = null } }

    fun call() {
        val n = near
        if (n == null) sheet = Sh.NEAR
        else runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n.second))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    val net = c.net
    val alert = c.alert
    Box(Modifier.fillMaxSize().background(pal.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Header(c, beat) { sheet = Sh.DEVS }
            // Màn cao thì hai nút vuông nằm giữa, các nút nhỏ sát đáy (Mẫu 13.6); màn thấp hay chữ to thì cuộn.
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) { Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 14.dp).padding(bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    alert != null -> AlertCard(c, alert, near != null, strikes, ::call)
                    net.away -> AwayCard(c, net)
                }
                NextCard(c, net, alert != null, beat)
              }
              if (!net.away) Box(Modifier.padding(vertical = 12.dp)) { Squares(c, strikes, beat) }
              Column(Modifier.padding(top = if (net.away) 12.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (net.away) {
                    OutlineButton(if (net == Net.PHONE || net == Net.DOWN) tr("Thử lại", "Try again") else tr("Cần điều khiển máy này?", "Need to control this device?"),
                        { if (net == Net.PHONE || net == Net.DOWN) c.ping() else sheet = Sh.NEED })
                } else {
                    Segmented(listOf(1, 3, 6, 9).map { tr("%d tiếng", "%d×").format(it) }, listOf(1, 3, 6, 9).indexOf(strikes).coerceAtLeast(0)) {
                        strikes = listOf(1, 3, 6, 9)[it]; RemoteCore.Conf(ctx).strikes = strikes
                    }
                    val paused = alert is Alert.Paused || c.status.optLong("pauseUntil") > System.currentTimeMillis()
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val vol = c.status.optInt("volume", 80)
                        if (c.ring != null) {
                            Act(Ico.Vol, tr("Nhỏ lại", "Softer"), !c.busy) { c.volume(vol - 10) }
                            Act(Ico.Vol, tr("To lên", "Louder"), !c.busy) { c.volume(vol + 10) }
                        } else Act(Ico.Hist, tr("Dời cả buổi", "Shift bells"), !c.busy && c.status.has("next")) { sheet = Sh.SHIFT }
                        if (paused) Act(Ico.Play, tr("Bật lại", "Resume"), !c.busy) { c.resume() }
                        else Act(Ico.Pause, tr("Tạm tắt", "Pause"), !c.busy) { sheet = Sh.PAUSE }
                        if (c.ring == null) Act(Ico.Vol, tr("Âm lượng", "Volume"), !c.busy) { sheet = Sh.VOLUME }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinkButton(Ico.ListI, tr("Sửa app chuông", "Edit bell app"), Modifier.weight(1.3f), unsent, onEdit)
                    LinkButton(Ico.Gear, tr("Cài đặt", "Settings"), Modifier.weight(1f), 0, onSettings)
                }
              }
            } }
        }
        c.msg?.let { m -> MsgBar(m, Modifier.align(Alignment.BottomCenter)) { c.msg = null } }
    }

    when (sheet) {
        Sh.DEVS -> DevicesSheet(dev.id, { sheet = null }, { sheet = null; onPick(it) }, { sheet = null; onAdd() }, onGone)
        Sh.VOLUME -> VolumeSheet(c) { sheet = null }
        Sh.SHIFT -> RemoteShiftSheet(c) { sheet = null }
        Sh.PAUSE -> RemotePauseSheet(c) { sheet = null }
        Sh.NEED -> AppSheet(tr("Máy đang tắt mạng", "The device is offline"), { sheet = null }, footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton(tr("Đã bật, thử lại", "Turned on, try again"), { sheet = null; c.ping() }, Modifier.weight(1f))
                PrimaryButton(if (near != null) tr("Gọi %s", "Call %s").format(near!!.first.ifBlank { tr("người trực", "the attendant") }) else tr("Thêm số gọi", "Add a number"),
                    { sheet = null; call() }, Modifier.weight(1f))
            }
        }) {
            SoftCard { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Step(1, tr("Nhờ người trực bật Wi-Fi hoặc 4G ở máy chuông.", "Ask the attendant to turn on Wi-Fi or mobile data on the bell phone."))
                Step(2, tr("Mở app chuông trên máy đó. Vài giây sau là điều khiển được từ đây.", "Open the bell app there. A few seconds later you can control it from here."))
            } }
            Muted(tr("Chỉ sửa lịch thì không cần chờ: cứ sửa ở Sửa app chuông, máy nhận khi có mạng lại.", "To change the schedule only, no need to wait: edit it under Edit bell app and the device gets it when online."), Modifier.padding(horizontal = 6.dp), size = 13)
        }
        Sh.NEAR -> NearSheet(dev.id, { sheet = null }) { near = it; sheet = null }
        null -> {}
    }
}

@Composable
private fun Step(n: Int, t: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(28.dp).clip(CircleShape).background(pal.surface2), contentAlignment = Alignment.Center) { Text("$n", color = pal.title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold) }
    Text(t, Modifier.padding(start = 12.dp), color = pal.ink, fontSize = 14.5.sp, lineHeight = 20.sp)
}

/** Tên máy (chạm để đổi máy), dòng pin và âm lượng, rồi dòng tình trạng liên lạc có nút Kiểm tra. */
@Composable
private fun Header(c: Ctl, beat: Int, onDevices: () -> Unit) {
    val s = c.status
    val net = c.net
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClickLabel = tr("Đổi máy", "Switch device"), onClick = onDevices)
            .testTag("dev-pick").padding(horizontal = 6.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.dev.label, Modifier.weight(1f, fill = false), color = pal.title, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
                Icon(Ico.Down, null, tint = pal.ink2, modifier = Modifier.padding(start = 4.dp).size(20.dp))
            }
            val sub = when {
                net.away -> tr("Chuông vẫn theo lịch đã lưu trong máy", "Bells still follow the schedule saved on the device")
                s.has("battery") -> tr("Pin %d%%", "Battery %d%%").format(s.optInt("battery")) + (if (s.optBoolean("charging")) tr(", đang sạc", ", charging") else "") +
                    " · " + tr("Âm lượng %d%%", "Volume %d%%").format(s.optInt("volume", 80))
                else -> null
            }
            if (sub != null) Muted(sub, size = 13)
        }
        // beat: chữ "liên lạc 1 phút trước" tự chạy.
        val text = remember(net, c.dev.seen, beat / 20) { c.netLine() }
        val (dot, ink) = when (net) {
            Net.OK -> pal.ok to pal.ink
            Net.BUSY -> pal.gold to pal.ink
            Net.OFF -> pal.ink3 to pal.ink2
            else -> pal.danger to pal.danger
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (net == Net.PHONE || net == Net.DOWN) pal.dangerBg else pal.surface)
                .clickable(role = Role.Button, onClick = { c.ping() }).testTag("net").heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
            Text(text, Modifier.weight(1f).padding(horizontal = 10.dp), color = ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            if (net != Net.BUSY) Text(tr("Kiểm tra", "Check"), color = pal.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AlertCard(c: Ctl, a: Alert, hasNear: Boolean, strikes: Int, onCall: () -> Unit) {
    val callText = if (hasNear) tr("Gọi người trực", "Call the attendant") else tr("Thêm số gọi", "Add a number")
    val shape = RoundedCornerShape(24.dp)
    @Composable fun card(icon: ImageVector, title: String, sub: String?, buttons: (@Composable RowScope.() -> Unit)?) {
        Column(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.5.dp, if (a is Alert.Paused || a is Alert.Held) pal.line2 else pal.danger, shape).padding(14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val tint = if (a is Alert.Paused || a is Alert.Held) pal.accent else pal.danger
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                Text(title, Modifier.padding(start = 10.dp), color = tint, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
            if (!sub.isNullOrBlank()) Text(sub, color = pal.ink, fontSize = 14.sp, lineHeight = 20.sp)
            if (buttons != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = buttons)
        }
    }
    when (a) {
        Alert.Lost -> card(Ico.Warn, tr("Mất liên lạc từ %s", "No contact since %s").format(since(c.dev.seen)),
            tr("Máy này được đặt là luôn có mạng. Chuông vẫn theo lịch trong máy nếu máy còn bật.", "This device is set as always online. If it is still on, bells follow its schedule.")) {
            OutlineButton(tr("Thử lại", "Try again"), { c.ping() }, Modifier.weight(1f)); PrimaryButton(callText, onCall, Modifier.weight(1f))
        }
        Alert.RingFailed -> card(Ico.Warn, tr("Chưa đánh được chuông", "The bell did not ring"),
            tr("Máy không trả lời sau 15 giây nên lệnh đã hủy. Chuông sẽ không kêu trễ.", "The device did not answer within 15 seconds, so the command was cancelled. It will not ring late.")) {
            OutlineButton(tr("Thử lại", "Try again"), { c.ringNow(strikes) }, Modifier.weight(1f)); PrimaryButton(callText, onCall, Modifier.weight(1f))
        }
        is Alert.Missed -> card(Ico.Warn, tr("Chuông %s không kêu", "The %s bell did not ring").format(Scheduler.hhmm(a.at)), listOf(vn.chuongthien.app.data.Names.historyBell(a.name), a.why).filter { it.isNotBlank() }.joinToString(". ")) {
            OutlineButton(tr("Bỏ qua", "Skip"), { c.seenMissed(listOf(a.id)) }, Modifier.weight(1f), enabled = !c.busy)
            PrimaryButton(tr("Đánh bù ngay", "Ring it now"), { c.makeUp(a) }, Modifier.weight(1f), enabled = !c.busy)
        }
        is Alert.MissedBefore -> card(Ico.Warn, tr("%d chuông không kêu", "%d bells did not ring").format(a.ids.size),
            tr("Gần nhất: %s %s.", "Latest: %s %s.").format(dayHm(a.at), vn.chuongthien.app.data.Names.historyBell(a.name)) + (if (a.why.isNotBlank()) " " + a.why else "")) {
            OutlineButton(tr("Đã biết", "Got it"), { c.seenMissed(a.ids) }, Modifier.weight(1f), enabled = !c.busy)
        }
        is Alert.Low -> card(Ico.Warn, tr("Pin %d%%, chưa cắm sạc", "Battery %d%%, not charging").format(a.pct), tr("Hết pin thì chuông không kêu.", "If it runs out, the bells will not ring.")) {
            OutlineButton(tr("Đã nhắc cắm sạc", "Reminded them"), { c.lowDone() }, Modifier.weight(1f)); PrimaryButton(callText, onCall, Modifier.weight(1f))
        }
        is Alert.Paused -> card(Ico.Pause, tr("Đang tạm tắt đến %s", "Paused until %s").format(untilText(a.until)), null) {
            PrimaryButton(tr("Bật lại chuông", "Turn bells back on"), { c.resume() }, Modifier.weight(1f), enabled = !c.busy)
        }
        Alert.Held -> card(Ico.Pause, tr("Đang tạm tắt chuông", "Bells are paused"), null, null)
    }
}

internal fun dayHm(at: Long): String = since(at).let { if (it.contains(':')) it else it + " " + Scheduler.hhmm(at) }

@Composable
private fun AwayCard(c: Ctl, net: Net) {
    val phone = net == Net.PHONE || net == Net.DOWN
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(pal.surface).border(1.dp, pal.edge, RoundedCornerShape(24.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(pal.surface2), contentAlignment = Alignment.Center) {
            Icon(if (phone) Ico.Globe else Ico.Bell, null, tint = pal.ink2, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (phone) tr("Chưa đánh, dừng được", "Cannot ring or stop yet") else tr("Máy đang tự chạy", "The device runs on its own"), color = pal.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Muted(
                if (net == Net.PHONE) tr("Bật Wi-Fi hoặc 4G trên điện thoại này. Máy chuông vẫn tự kêu theo lịch.", "Turn on Wi-Fi or mobile data on this phone. The bell device keeps ringing on schedule.")
                else if (net == Net.DOWN) tr("Thử lại sau ít phút. Máy chuông vẫn tự kêu theo lịch.", "Try again in a few minutes. The bell device keeps ringing on schedule.")
                else tr("Máy tắt mạng, tự đánh chuông theo lịch đã lưu. Lần liên lạc cuối %s.", "It is offline and rings from its saved schedule. Last contact %s.").format(dayHm(c.dev.seen)),
                size = 13)
        }
    }
}

/** Khối chuông kế tiếp, hoặc chuông đang kêu. Bộ Hiện đại: nền đổi theo giờ của chuông. */
@Composable
private fun NextCard(c: Ctl, net: Net, hasAlert: Boolean, beat: Int) {
    val r = c.ring
    val now = System.currentTimeMillis()
    val next = c.status.optJSONObject("next")?.takeIf { it.optString("name").isNotEmpty() || it.has("sound") }
    // Máy tắt mạng: chuông trong trạng thái cuối có thể đã qua giờ, lấy chuông đầu tiên còn ở phía trước.
    val upcoming = if (next == null || next.optLong("at") > now) next else c.status.optJSONArray("later")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.optLong("at") > now } }
    val at = r?.at ?: upcoming?.optLong("at")
    if (at == null) {
        SoftCard { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (c.status.has("at")) tr("Không còn chuông nào sắp tới", "No upcoming bells") else tr("Chưa có thông tin của máy", "No information from the device yet"), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Muted(tr("Bấm Kiểm tra để hỏi lại máy.", "Tap Check to ask the device again."), size = 13)
        } }
        return
    }
    val modern = pal.modern
    val shape = RoundedCornerShape(26.dp)
    val ink = if (modern) WHITE else pal.onNext
    val soft = if (modern) WHITE.copy(alpha = .86f) else pal.onNext.copy(alpha = .86f)
    val cal = Calendar.getInstance().apply { timeInMillis = at }
    val sky = Sky.at(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
    Column(Modifier.fillMaxWidth().clip(shape).then(if (modern) Modifier.background(sky.row()) else Modifier.background(pal.next)).padding(16.dp).testTag("next"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            when { r != null -> tr("Máy đang kêu", "The device is ringing"); net.away -> tr("Chuông kế tiếp, theo lịch đã lưu", "Next bell, from the saved schedule"); else -> tr("Chuông kế tiếp", "Next bell") },
            color = soft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Scheduler.hhmm(at), color = ink, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold, style = TextStyle(fontFeatureSettings = "tnum"))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                val name = if (r != null) (if (r.mine && r.name.isEmpty()) tr("Bạn vừa đánh", "Rung by you") else vn.chuongthien.app.data.Names.historyBell(r.name)) else vn.chuongthien.app.data.Names.bell(upcoming!!.optString("name"))
                val day = if (r == null && !sameDay(at, now)) tr("Ngày mai", "Tomorrow").takeIf { at - now < 36 * 3600_000L } else null
                Text(listOfNotNull(day, name.takeIf { it.isNotBlank() }).joinToString(" · "), color = ink, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                val sound = if (r != null) r.track else upcoming!!.optString("sound")
                if (sound.isNotBlank()) Text("♪ $sound", color = soft, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        if (r != null) {
            val left = remember(r, beat) { (r.endAt - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(progress = { 1f - left.toFloat() / r.total.coerceAtLeast(1) }, Modifier.weight(1f).height(6.dp).clip(CircleShape), color = ink, trackColor = ink.copy(alpha = .28f), gapSize = 0.dp, drawStopIndicator = {})
                Text(mmss(left), Modifier.padding(start = 12.dp), color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = "tnum"))
            }
        } else if (!net.away && !hasAlert) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable fun b(t: String, w: Float, go: () -> Unit) = Box(
                Modifier.weight(w).fillMaxHeight().heightIn(min = 44.dp).clip(RoundedCornerShape(16.dp)).background(ink.copy(alpha = .16f)).clickable(enabled = !c.busy, role = Role.Button, onClick = go).padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center) { Text(t, color = ink, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
            b(tr("Muộn 5 phút", "5 min later"), 1.15f) { c.shift(5, false) }
            b(tr("Muộn 10 phút", "10 min later"), 1.2f) { c.shift(10, false) }
            b(tr("Bỏ qua", "Skip"), .8f) { c.skipNext() }
        }
    }
}

private fun sameDay(a: Long, b: Long): Boolean {
    val x = Calendar.getInstance().apply { timeInMillis = a }; val y = Calendar.getInstance().apply { timeInMillis = b }
    return x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR) && x.get(Calendar.YEAR) == y.get(Calendar.YEAR)
}

/** Hai nút vuông cạnh nhau, bấm một lần là làm. Dừng bấm được cả khi lệnh đánh đang gửi. */
@Composable
private fun Squares(c: Ctl, strikes: Int, beat: Int) {
    val r = c.ring
    BoxWithConstraints { val side = ((maxWidth - 10.dp) / 2).coerceAtMost(200.dp)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val left = if (r != null) remember(r, beat) { mmss(r.endAt - android.os.SystemClock.elapsedRealtime()) } else ""
        val off = r != null || c.sending
        Square(
            when { r != null -> tr("Đang kêu", "Ringing"); c.sending -> tr("Đang gửi…", "Sending…"); else -> tr("Đánh chuông", "Ring the bell") },
            when { r != null -> tr("Còn %s", "%s left").format(left); c.sending -> tr("Quá 15 giây thì hủy", "Cancels after 15 s"); else -> tr("%d tiếng chuông", "%d strikes").format(strikes) },
            if (off) pal.surface2 else pal.primary, if (off) pal.ink2 else pal.onPrimary, !off, "ring", side,
            { Icon(Ico.Bell, null, tint = if (off) pal.ink2 else pal.onPrimary, modifier = Modifier.size(38.dp)) }) { c.ringNow(strikes) }
        val stopInk = pal.bg
        Square(
            tr("Dừng chuông", "Stop the bell"), when { c.sending && r == null -> tr("Hủy lệnh vừa gửi", "Cancel the last command"); r != null -> tr("Dừng ngay", "Stop now"); else -> "" },
            pal.danger, stopInk, true, "stop", side,
            { Box(Modifier.size(32.dp).clip(RoundedCornerShape(7.dp)).background(stopInk)) }) { c.stop() }
    } }
}

@Composable
private fun RowScope.Square(title: String, sub: String, bg: Color, fg: Color, enabled: Boolean, tag: String, side: androidx.compose.ui.unit.Dp, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxHeight().heightIn(min = side).clip(RoundedCornerShape(30.dp)).background(bg).testTag(tag)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.height(42.dp), contentAlignment = Alignment.Center) { icon() }
        Text(title, Modifier.padding(top = 8.dp), color = fg, fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(sub, color = fg, fontSize = 12.5.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RowScope.Act(icon: ImageVector, text: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 64.dp).clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = if (enabled) pal.primary else pal.ink3, modifier = Modifier.size(21.dp))
        Text(text, Modifier.padding(top = 4.dp), color = if (enabled) pal.ink else pal.ink3, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LinkButton(icon: ImageVector, text: String, modifier: Modifier, badge: Int, onClick: () -> Unit) {
    Row(modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = pal.ink2, modifier = Modifier.size(19.dp))
        Text(text, Modifier.padding(start = 8.dp), color = pal.ink2, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (badge > 0) Box(Modifier.padding(start = 8.dp).clip(CircleShape).background(pal.primary).padding(horizontal = 8.dp, vertical = 2.dp)
            .semantics { contentDescription = tr("%d chỗ chưa gửi", "%d unsent changes").format(badge) }) { Text("$badge", color = pal.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
internal fun MsgBar(m: Ctl.Msg, modifier: Modifier, onClose: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(pal.surface2).border(1.dp, pal.line2, shape).padding(start = 16.dp, end = 4.dp)
        .semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Text(m.text, Modifier.weight(1f).padding(vertical = 10.dp), color = pal.ink, fontSize = 14.sp, lineHeight = 19.sp)
        if (m.action != null) TextButton(onClick = { m.run?.invoke() }) { Text(m.action, color = pal.primary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp) }
        else IconBtn(Ico.X, tr("Đóng", "Close"), onClose, tint = pal.ink2, size = 18.dp)
    }
}

/* ───────── Các bảng ───────── */

/** Chọn máy chuông; ⋮ để đổi tên hoặc xóa khỏi danh sách. */
@Composable
fun DevicesSheet(current: String, onDismiss: () -> Unit, onPick: (RemoteCore.Dev) -> Unit, onAdd: () -> Unit, onGone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(RemoteCore.cached(ctx).items) }
    var opt by remember { mutableStateOf<RemoteCore.Dev?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    MainEffect(Unit) { list = RemoteCore.devices(ctx).items }
    val d = opt
    AppSheet(d?.label ?: tr("Chọn máy chuông", "Choose a bell device"), onDismiss, footer = if (d != null) null else { {
        OutlineButton(tr("Thêm máy bằng mã hoặc QR", "Add device by code or QR"), onAdd, icon = Ico.Qr)
    } }) {
        if (d == null) SheetGroup {
            val now = System.currentTimeMillis() + RemoteCore.Conf(ctx).skew
            list.forEach { x ->
                val on = now - x.seen < AWAY_MS
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable(role = Role.Button) { onPick(x) }.heightIn(min = 58.dp).padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) pal.ok else pal.ink3))
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(x.label, color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                            Muted(devLine(x, on), size = 12)
                        }
                        if (x.id == current) Icon(Ico.Check, null, tint = pal.primary, modifier = Modifier.size(20.dp))
                    }
                    IconBtn(Ico.More, tr("Đổi tên hoặc xóa máy %s", "Rename or remove %s").format(x.label), { opt = x; renaming = false; removing = false; err = null }, tint = pal.ink2, size = 20.dp)
                }
            }
        }
        else if (renaming) {
            var name by remember(d.id) { mutableStateOf(d.name) }
            OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Tên máy", "Device name")) })
            err?.let { ErrorText(it) }
            PrimaryButton(tr("Lưu", "Save"), { scope.launch(UiMain) { if (RemoteCore.rename(ctx, d.id, name)) { list = RemoteCore.devices(ctx).items; opt = null } else err = noContact() } }, enabled = name.isNotBlank())
        } else if (removing) {
            Muted(tr("Máy vẫn chạy bình thường. Muốn điều khiển lại thì ghép lại.", "The device keeps working. Pair it again to control it."), Modifier.padding(horizontal = 6.dp))
            err?.let { ErrorText(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton(tr("Không xóa", "Keep it"), { removing = false }, Modifier.weight(1f))
                PrimaryButton(tr("Xóa máy", "Remove"), { scope.launch(UiMain) {
                    if (RemoteCore.remove(ctx, d.id)) { list = RemoteCore.devices(ctx).items; opt = null; if (d.id == current) onGone() } else err = noContact()
                } }, Modifier.weight(1f), danger = true)
            }
        } else SheetGroup {
            SheetRow(tr("Đổi tên máy", "Rename device"), { renaming = true }, Ico.Edit)
            SheetRow(tr("Xóa máy khỏi danh sách", "Remove from the list"), { removing = true }, Ico.Trash, danger = true)
        }
    }
}

private fun devLine(d: RemoteCore.Dev, on: Boolean): String {
    if (d.needsUpdate) return tr("Cần cập nhật app chuông", "The bell app needs an update")
    if (d.seen <= 0) return tr("Chưa liên lạc lần nào", "Never contacted")
    if (!on) return tr("Đang tự chạy, liên lạc lần cuối %s", "Running on its own, last contact %s").format(dayHm(d.seen))
    val n = d.status.optJSONObject("next") ?: return tr("Chạy tốt", "Running well")
    return tr("Chạy tốt", "Running well") + " · " + Scheduler.hhmm(n.optLong("at")) + " " + vn.chuongthien.app.data.Names.bell(n.optString("name"))
}

@Composable
private fun VolumeSheet(c: Ctl, onDismiss: () -> Unit) {
    var v by remember { mutableFloatStateOf(c.status.optInt("volume", 80).toFloat()) }
    AppSheet(tr("Âm lượng máy %s", "Volume of %s").format(c.dev.label), onDismiss, footer = { OutlineButton(tr("Kêu thử 1 tiếng", "Test one strike"), { c.tryBell() }, icon = Ico.Play, enabled = !c.busy) }) {
        SheetGroup { VolumeSlider(v, { v = it }) { c.volume(v.toInt()) } }
        Muted(tr("Thả tay là tự gửi, không cần bấm Gửi.", "It is sent when you let go."), Modifier.padding(horizontal = 6.dp), size = 13)
        c.msg?.let { Muted(it.text, Modifier.padding(horizontal = 6.dp), size = 13, color = pal.accent) }
    }
}

@Composable
private fun RemoteShiftSheet(c: Ctl, onDismiss: () -> Unit) {
    var delta by remember { mutableIntStateOf(10) }
    var all by remember { mutableStateOf(true) }
    val list = remember(c.dev) {
        val s = c.status; val now = System.currentTimeMillis()
        val a = s.optJSONArray("later")
        (listOfNotNull(s.optJSONObject("next")) + (if (a == null) emptyList() else List(a.length()) { a.getJSONObject(it) })).filter { it.optLong("at") > now && sameDay(it.optLong("at"), now) }
    }
    val n = if (all) c.status.optInt("left", list.size).coerceAtLeast(list.size) else minOf(1, list.size)
    val shown = if (all) list else list.take(1)
    val bad = shown.any { !sameDay(it.optLong("at") + delta * 60_000L, it.optLong("at")) || it.optLong("at") + delta * 60_000L <= System.currentTimeMillis() }
    AppSheet(tr("Dời giờ chuông", "Shift the bells"), onDismiss, footer = {
        PrimaryButton(tr("Dời %d chuông", "Shift %d bells").format(n), { c.shift(delta, all); onDismiss() }, enabled = n > 0 && !bad && !c.busy)
    }) {
        Stepper(tr("%d phút", "%d min").format(kotlin.math.abs(delta)), { d -> delta = (delta + d * 5).let { if (it == 0) d * 5 else it }.coerceIn(-120, 120) },
            tr("Bớt 5 phút", "5 min less"), tr("Thêm 5 phút", "5 min more"), sub = if (delta > 0) tr("Muộn hơn", "Later") else tr("Sớm hơn", "Earlier"), prev = "−5", next = "+5")
        Segmented(listOf(tr("Chỉ chuông kế tiếp", "Next bell only"), tr("Đến hết ngày", "To the end of the day")), if (all) 1 else 0) { all = it == 1 }
        if (shown.isEmpty()) Muted(tr("Hôm nay không còn chuông nào để dời.", "No bells left to shift today."))
        else SheetGroup { Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            shown.forEach { b ->
                val at = b.optLong("at")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Scheduler.hhmm(at), color = pal.ink2, fontSize = 14.sp, style = TextStyle(fontFeatureSettings = "tnum"))
                    Text("  →  ", color = pal.ink3, fontSize = 14.sp)
                    Text(Scheduler.hhmm(at + delta * 60_000L), color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, style = TextStyle(fontFeatureSettings = "tnum"))
                    Text(vn.chuongthien.app.data.Names.bell(b.optString("name")), Modifier.weight(1f).padding(start = 12.dp), color = pal.ink, fontSize = 14.sp)
                }
            }
            if (n > shown.size) Muted(tr("và %d chuông nữa", "and %d more").format(n - shown.size), size = 13)
        } }
        if (bad) ErrorText(if (delta > 0) tr("Có chuông bị sang ngày hôm sau. Dời ít hơn.", "A bell would move to the next day. Shift by less.") else tr("Có chuông bị dời về giờ đã qua. Dời ít hơn.", "A bell would move into the past. Shift by less."))
        Muted(tr("Chỉ đổi hôm nay. Ngày mai về giờ cũ.", "Only today changes. Tomorrow goes back to the usual times."), Modifier.padding(horizontal = 6.dp), size = 13)
    }
}

@Composable
private fun RemotePauseSheet(c: Ctl, onDismiss: () -> Unit) {
    val now = remember { System.currentTimeMillis() }
    val midnight = remember { Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis }
    val quarter = 15 * 60_000L
    var sel by remember { mutableIntStateOf(0) }
    var custom by remember { mutableLongStateOf((now + 90 * 60_000L) / quarter * quarter) }
    val opts = listOf(tr("1 giờ", "1 hour") to minOf(now + 3600_000L, midnight), tr("2 giờ", "2 hours") to minOf(now + 2 * 3600_000L, midnight), tr("Đến hết ngày", "Until the end of the day") to midnight)
    val until = opts.getOrNull(sel)?.second ?: custom
    AppSheet(tr("Tạm tắt chuông", "Pause bells"), onDismiss, footer = {
        PrimaryButton(tr("Tạm tắt đến %s", "Pause until %s").format(untilText(until)), { c.pause(until); onDismiss() }, enabled = !c.busy)
    }) {
        Muted(tr("Không chuông nào kêu trong lúc tạm tắt. Hết giờ thì chuông tự bật lại.", "No bell rings while paused. They come back on by themselves."), Modifier.padding(horizontal = 6.dp), size = 13)
        opts.forEachIndexed { i, o -> RadioCard(sel == i, o.first, if (i < 2) tr("Đến %s", "Until %s").format(untilText(o.second)) else null) { sel = i } }
        RadioCard(sel == 3, tr("Chọn giờ…", "Pick a time…"), null) { sel = 3 }
        if (sel == 3) Stepper(untilText(custom), { d -> custom = (custom + d * quarter).coerceIn(now / quarter * quarter + quarter, midnight) }, tr("Sớm hơn 15 phút", "15 min earlier"), tr("Muộn hơn 15 phút", "15 min later"))
    }
}

/** Người ở gần máy: tên và số điện thoại, chỉ lưu trên điện thoại này. */
@Composable
fun NearSheet(devId: String, onDismiss: () -> Unit, onSaved: (Pair<String, String>?) -> Unit) {
    val ctx = LocalContext.current
    val conf = remember { RemoteCore.Conf(ctx) }
    val old = remember { conf.near(devId) }
    var name by remember { mutableStateOf(old?.first ?: tr("Người trực", "Attendant")) }
    var phone by remember { mutableStateOf(old?.second.orEmpty()) }
    AppSheet(tr("Người ở gần máy", "Person near the device"), onDismiss, footer = {
        PrimaryButton(tr("Lưu", "Save"), { conf.setNear(devId, name, phone); onSaved(conf.near(devId)) }, enabled = phone.isNotBlank() || old != null)
    }) {
        Muted(tr("Khi máy có lỗi, hết pin hoặc cần bật mạng, bấm một nút là gọi người này. Số chỉ lưu trên điện thoại này.", "When the device has a problem, one tap calls this person. The number stays on this phone."), Modifier.padding(horizontal = 6.dp), size = 13)
        OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Tên", "Name")) })
        OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() || c in "+ .-" }.take(20) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Số điện thoại", "Phone number")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
    }
}
