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
fun ControlScreen(dev: RemoteCore.Dev, onPick: (RemoteCore.Dev) -> Unit, onAdd: () -> Unit, onEdit: () -> Unit, onSettings: () -> Unit, onGone: () -> Unit = {}, onBells: (() -> Unit)? = null) {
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
    val tall = skyRoom(780) // Máy nhỏ: bỏ cảnh trời để đủ chỗ cho nút Đánh, Dừng.
    Box(Modifier.fillMaxSize().softScene(pal, tall)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Header(c) { sheet = Sh.DEVS }
            // Màn cao thì các nút nằm sát đáy (Mẫu 44); màn thấp hay chữ to thì cuộn.
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) { Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 14.dp).padding(bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tall) Spacer(Modifier.height(70.dp))
                when {
                    alert != null -> AlertCard(c, alert, near != null, strikes, ::call)
                    net.away -> AwayCard(c, net)
                }
                NextCard(c, net, beat)
                // Thiền sư quyết ở trung tâm nên chỉ hỏi từ Ngày -1 tới trước giờ thiền chung chiều Ngày 1, như ở máy chuông.
                if (!net.away) c.opt?.let { o ->
                    val s = optState(o)
                    val now = java.time.ZonedDateTime.now()
                    val day1 = o.optLong("day1") == now.toLocalDate().toEpochDay()
                    CourseOptBlock(s, s.early, s.doha, today = day1, dohaPassed = day1 && now.hour * 60 + now.minute >= s.dohaAt, { c.setOpt(early = it) }, { c.setOpt(doha = it) })
                }
                LaterCard(c, beat, ((this@BoxWithConstraints.maxHeight - 580.dp) / 4).coerceIn(48.dp, 66.dp))
              }
              Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (net.away) {
                    OutlineButton(if (net == Net.PHONE || net == Net.DOWN) tr("Thử lại", "Try again") else tr("Cần điều khiển máy này?", "Need to control this device?"),
                        { if (net == Net.PHONE || net == Net.DOWN) c.ping() else sheet = Sh.NEED })
                } else {
                    Squares(c, strikes, beat)
                    Segmented(listOf(1, 3, 6, 9).map { tr("%d tiếng", "%d×").format(it) }, listOf(1, 3, 6, 9).indexOf(strikes).coerceAtLeast(0)) {
                        strikes = listOf(1, 3, 6, 9)[it]; RemoteCore.Conf(ctx).strikes = strikes
                    }
                    val paused = alert is Alert.Paused || c.status.optLong("pauseUntil") > System.currentTimeMillis()
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val vol = c.status.optInt("volume", 80)
                        if (c.ring != null) {
                            Act(Ico.Vol, tr("Nhỏ lại", "Softer"), !c.busy) { c.volume(vol - 10) }
                            Act(Ico.Vol, tr("To lên", "Louder"), !c.busy) { c.volume(vol + 10) }
                        } else {
                            val has = !c.busy && c.nextAt > System.currentTimeMillis()
                            Act(Ico.Hist, tr("Dời giờ", "Shift"), has) { sheet = Sh.SHIFT }
                            Act(Ico.Next, tr("Bỏ qua", "Skip"), has) { c.skipNext() }
                        }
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
        Sh.DEVS -> DevicesSheet(dev.id, { sheet = null }, { sheet = null; onPick(it) }, { sheet = null; onAdd() }, onGone, onBells?.let { f -> { sheet = null; f() } })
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

/** Tên máy, chạm để đổi máy. Liên lạc, pin và âm lượng nằm trong ô chuông kế tiếp (Mẫu 44). */
@Composable
private fun Header(c: Ctl, onDevices: () -> Unit) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClickLabel = tr("Đổi máy", "Switch device"), onClick = onDevices)
        .testTag("dev-pick").heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(c.dev.label, Modifier.weight(1f, fill = false), color = pal.title, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
        Icon(Ico.Down, null, tint = pal.ink2, modifier = Modifier.padding(start = 4.dp).size(20.dp))
    }
}

/** Nửa dưới của ô chuông kế tiếp: liên lạc, pin và âm lượng. Chạm là hỏi lại máy. */
@Composable
private fun Contact(c: Ctl, net: Net, beat: Int, ink: Color, soft: Color) {
    val s = c.status
    // beat: chữ "liên lạc 1 phút trước" tự chạy.
    val text = remember(net, c.dev.seen, beat / 20) { c.netLine() }
    HorizontalDivider(color = ink.copy(alpha = .2f))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = tr("Kiểm tra", "Check"), onClick = { c.ping() }).testTag("net")
        .heightIn(min = 44.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text, color = ink, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
            if (s.has("battery")) Text(tr("Pin %d%%", "Battery %d%%").format(s.optInt("battery")) + (if (s.optBoolean("charging")) tr(", đang sạc", ", charging") else "") +
                " · " + tr("Âm lượng %d%%", "Volume %d%%").format(s.optInt("volume", 80)), color = soft, fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (net != Net.BUSY && !net.away) Text(tr("Kiểm tra", "Check"), Modifier.padding(start = 10.dp), color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
private fun NextCard(c: Ctl, net: Net, beat: Int) {
    val r = c.ring
    val now = System.currentTimeMillis()
    val next = c.status.optJSONObject("next")?.takeIf { it.optString("name").isNotEmpty() || it.has("sound") }
    // Máy tắt mạng: chuông trong trạng thái cuối có thể đã qua giờ, lấy chuông đầu tiên còn ở phía trước.
    val upcoming = if (next == null || next.optLong("at") > now) next else c.status.optJSONArray("later")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.optLong("at") > now } }
    val at = r?.at ?: upcoming?.optLong("at")
    if (at == null) {
        SoftCard { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (c.status.has("at")) tr("Không còn chuông nào sắp tới", "No upcoming bells") else tr("Chưa có thông tin của máy", "No information from the device yet"), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.height(6.dp))
            Contact(c, net, beat, pal.ink, pal.ink2)
        } }
        return
    }
    val modern = pal.sky
    val shape = RoundedCornerShape(26.dp)
    val ink = if (modern) WHITE else pal.onNext
    val soft = if (modern) WHITE.copy(alpha = .86f) else pal.onNext.copy(alpha = .86f)
    val cal = Calendar.getInstance().apply { timeInMillis = at }
    val sky = Sky.at(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
    Column(Modifier.fillMaxWidth().clip(shape).then(if (modern) Modifier.background(sky.row()) else if (pal.soft) Modifier.background(softRow(pal)) else Modifier.background(pal.next)).padding(16.dp).testTag("next"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(
            when { r != null -> tr("Máy đang kêu", "The device is ringing"); net.away -> tr("Chuông kế tiếp, theo lịch đã lưu", "Next bell, from the saved schedule"); else -> tr("Chuông kế tiếp", "Next bell") },
            Modifier.weight(1f), color = soft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            netMark(net)?.let { Text(it, Modifier.padding(start = 8.dp), color = soft, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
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
        }
        Contact(c, net, beat, ink, soft)
    }
}

/** Các chuông sau chuông đang hiện ở ô trên, máy chuông đã gửi sẵn (Mẫu 72). Không có thì ẩn cả thẻ. */
@Composable
private fun LaterCard(c: Ctl, beat: Int, row: androidx.compose.ui.unit.Dp) {
    val list = remember(c.status, c.ring?.at, beat / 20) { laterBells(c.status, c.ring != null, System.currentTimeMillis()) }
    if (list.isEmpty()) return
    val now = System.currentTimeMillis()
    val tomorrow = list.none { sameDay(it.at, now) }
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).padding(horizontal = 16.dp, vertical = 10.dp).testTag("later")) {
        Muted(if (tomorrow) tr("Sau đó, ngày mai", "After that, tomorrow") else tr("Sau đó", "After that"), size = 13)
        list.forEachIndexed { i, b ->
            if (i > 0) HorizontalDivider(color = pal.line)
            Row(Modifier.fillMaxWidth().heightIn(min = row).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Scheduler.hhmm(b.at), Modifier.widthIn(min = 58.dp), color = pal.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, style = TextStyle(fontFeatureSettings = "tnum"))
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    val day = if (!tomorrow && !sameDay(b.at, now)) tr("Ngày mai", "Tomorrow") + " · " else ""
                    Text(day + vn.chuongthien.app.data.Names.bell(b.name), color = pal.ink, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                    if (b.sound.isNotBlank()) Muted("♪ " + b.sound, size = 12)
                }
            }
        }
    }
}

data class LaterBell(val at: Long, val name: String, val sound: String)

/** Tối đa 4 chuông còn ở phía trước, bỏ chuông đang hiện ở ô chuông kế tiếp; máy đang kêu thì bắt đầu từ chính chuông kế tiếp. */
internal fun laterBells(s: org.json.JSONObject, ringing: Boolean, now: Long): List<LaterBell> {
    val a = s.optJSONArray("later")
    val l = (listOfNotNull(s.optJSONObject("next")) + (if (a == null) emptyList() else List(a.length()) { a.getJSONObject(it) }))
        .map { LaterBell(it.optLong("at"), it.optString("name"), it.optString("sound")) }.filter { it.at > now }.distinctBy { it.at to it.name }.sortedBy { it.at }
    return (if (ringing) l else l.drop(1)).take(4)
}

private fun sameDay(a: Long, b: Long): Boolean {
    val x = Calendar.getInstance().apply { timeInMillis = a }; val y = Calendar.getInstance().apply { timeInMillis = b }
    return x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR) && x.get(Calendar.YEAR) == y.get(Calendar.YEAR)
}

/** Hai nút Đánh, Dừng cạnh nhau, bấm một lần là làm. Dừng bấm được cả khi lệnh đánh đang gửi. */
@Composable
private fun Squares(c: Ctl, strikes: Int, beat: Int) {
    val r = c.ring
    val side = 88.dp
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val left = if (r != null) remember(r, beat) { mmss(r.endAt - android.os.SystemClock.elapsedRealtime()) } else ""
        val off = r != null || c.sending
        Square(
            when { r != null -> tr("Đang kêu", "Ringing"); c.sending -> tr("Đang gửi…", "Sending…"); else -> tr("Đánh chuông", "Ring the bell") },
            when { r != null -> tr("Còn %s", "%s left").format(left); c.sending -> tr("Quá 15 giây thì hủy", "Cancels after 15 s"); else -> tr("%d tiếng chuông", "%d strikes").format(strikes) },
            if (off) pal.surface2 else if (pal.soft) pal.fab else pal.primary, if (off) pal.ink2 else if (pal.soft) pal.onFab else pal.onPrimary, !off, "ring", side,
            { Icon(Ico.Bell, null, tint = if (off) pal.ink2 else if (pal.soft) pal.onFab else pal.onPrimary, modifier = Modifier.size(28.dp)) }) { c.ringNow(strikes) }
        val stopInk = if (pal.soft) pal.danger else pal.bg
        Square(
            tr("Dừng chuông", "Stop the bell"), when { c.sending && r == null -> tr("Hủy lệnh vừa gửi", "Cancel the last command"); r != null -> tr("Dừng ngay", "Stop now"); else -> "" },
            if (pal.soft) pal.dangerBg else pal.danger, stopInk, true, "stop", side,
            { Box(Modifier.size(22.dp).clip(RoundedCornerShape(5.dp)).background(stopInk)) }) { c.stop() }
    }
}

@Composable
private fun RowScope.Square(title: String, sub: String, bg: Color, fg: Color, enabled: Boolean, tag: String, side: androidx.compose.ui.unit.Dp, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier.weight(1f).fillMaxHeight().heightIn(min = side).clip(RoundedCornerShape(24.dp)).background(bg).testTag(tag)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        icon()
        Column(Modifier.weight(1f, fill = false).padding(start = 10.dp)) {
            Text(title, color = fg, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
            if (sub.isNotEmpty()) Text(sub, color = fg, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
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
            .semantics { contentDescription = unsentText(badge) }) { Text("$badge", color = pal.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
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

/** Chọn máy chuông; ⋮ để đổi tên hoặc xóa khỏi danh sách. [onBells] khác null là máy chủ: chỉ hiện máy hay dùng và máy đang điều khiển, các máy còn lại ở màn Máy chuông. */
@Composable
fun DevicesSheet(current: String, onDismiss: () -> Unit, onPick: (RemoteCore.Dev) -> Unit, onAdd: () -> Unit, onGone: () -> Unit, onBells: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(RemoteCore.cached(ctx).items) }
    var opt by remember { mutableStateOf<RemoteCore.Dev?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var gone by remember { mutableStateOf(RemoteCore.cached(ctx).gone) }
    var showGone by remember { mutableStateOf(false) }
    suspend fun load() { val l = RemoteCore.devices(ctx); list = l.items; gone = l.gone }
    MainEffect(Unit) { load() }
    val d = opt
    AppSheet(d?.label ?: tr("Chọn máy chuông", "Choose a bell device"), onDismiss, footer = if (d != null) null else { {
        OutlineButton(tr("Thêm máy bằng mã hoặc QR", "Add device by code or QR"), onAdd, icon = Ico.Qr)
    } }) {
        if (d == null) SheetGroup {
            val now = System.currentTimeMillis() + RemoteCore.Conf(ctx).skew
            list.filter { onBells == null || it.sao || it.id == current }.forEach { x ->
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
        if (d == null && onBells != null) SheetGroup {
            SheetRow(tr("Máy chuông khác", "Other bell devices"), onBells, Ico.Search, tr("Tìm máy, đánh dấu hay dùng", "Find a phone, mark favourites"), right = { Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.size(18.dp)) })
        }
        else if (d == null) {
            if (gone.isNotEmpty()) GoneBar(gone.size, showGone) { showGone = !showGone }
            if (showGone && gone.isNotEmpty()) {
                Muted(tr("Lấy lại thì điều khiển tiếp như trước, không phải ghép lại. Máy nằm ở đây đến khi bạn xóa hẳn.", "Restore it to control it as before, without pairing again. It stays here until you delete it for good."), Modifier.padding(horizontal = 6.dp), size = 13)
                GoneBells(gone) { load() }
            }
        }
        else if (renaming) {
            var name by remember(d.id) { mutableStateOf(d.name) }
            OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(tr("Tên máy", "Device name")) })
            err?.let { ErrorText(it) }
            PrimaryButton(tr("Lưu", "Save"), { scope.launch(UiMain) { if (RemoteCore.rename(ctx, d.id, name)) { load(); opt = null } else err = noContact() } }, enabled = name.isNotBlank())
        } else if (removing) {
            Muted(tr("Máy vẫn kêu chuông bình thường, chỉ là Bell Remote không thấy và không điều khiển nữa.", "The phone keeps ringing as usual; Bell Remote just stops seeing and controlling it."), Modifier.padding(horizontal = 6.dp))
            Muted(tr("Đổi ý thì vào Máy đã xóa ở cuối bảng Chọn máy chuông, bấm Lấy lại, không phải ghép lại.", "If you change your mind, open Removed phones at the end of the device list and tap Restore; no pairing needed."), Modifier.padding(horizontal = 6.dp))
            err?.let { ErrorText(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton(tr("Không xóa", "Keep it"), { removing = false }, Modifier.weight(1f))
                PrimaryButton(tr("Xóa máy", "Remove"), { scope.launch(UiMain) {
                    if (RemoteCore.remove(ctx, d.id)) { load(); showGone = false; opt = null; if (d.id == current) onGone() } else err = noContact()
                } }, Modifier.weight(1f), danger = true)
            }
        } else SheetGroup {
            SheetRow(tr("Đổi tên máy", "Rename device"), { renaming = true }, Ico.Edit)
            // Máy chủ xóa ở màn Máy chuông, nơi hỏi rõ máy đang có quyền gì.
            if (onBells == null) SheetRow(tr("Xóa máy khỏi danh sách", "Remove from the list"), { removing = true }, Ico.Trash, danger = true)
            else if (d.sao) SheetRow(tr("Bỏ khỏi Hay dùng", "Remove from Favourites"), { scope.launch(UiMain) { if (RemoteCore.star(ctx, d.id, false)) { load(); opt = null } else err = noContact() } }, Ico.Star, tr("Vẫn tìm thấy ở Máy chuông khác", "Still found under Other bell devices"))
            else SheetRow(tr("Đưa vào Hay dùng", "Add to Favourites"), { scope.launch(UiMain) { if (RemoteCore.star(ctx, d.id, true)) { load(); opt = null } else err = noContact() } }, Ico.Star, tr("Luôn có ở Chọn máy chuông", "Always on the device list"))
        }
        if (d != null && !renaming && !removing) err?.let { ErrorText(it) }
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
fun VolumeSheet(c: Ctl, onDismiss: () -> Unit) {
    var v by remember { mutableFloatStateOf(c.status.optInt("volume", 80).toFloat()) }
    AppSheet(tr("Âm lượng máy %s", "Volume of %s").format(c.dev.label), onDismiss, footer = { OutlineButton(tr("Kêu thử 1 tiếng", "Test one strike"), { c.tryBell() }, icon = Ico.Play, enabled = !c.busy) }) {
        SheetGroup { VolumeSlider(v, { v = it }) { c.volume(v.toInt()) } }
        Muted(tr("Thả tay là tự gửi, không cần bấm Gửi.", "It is sent when you let go."), Modifier.padding(horizontal = 6.dp), size = 13)
        c.msg?.let { Muted(it.text, Modifier.padding(horizontal = 6.dp), size = 13, color = pal.accent) }
    }
}

/** Dời riêng chuông kế tiếp, mỗi nấc 5 phút (Mẫu 43.7). */
@Composable
private fun RemoteShiftSheet(c: Ctl, onDismiss: () -> Unit) {
    var delta by remember { mutableIntStateOf(5) }
    val b = c.status.optJSONObject("next")
    val at = b?.optLong("at") ?: 0L
    val to = at + delta * 60_000L
    val past = to <= System.currentTimeMillis()
    val bad = b == null || past || !sameDay(at, to)
    AppSheet(tr("Dời giờ", "Shift"), onDismiss, footer = {
        PrimaryButton(tr("Dời giờ", "Shift"), { c.shift(delta); onDismiss() }, enabled = !bad && !c.busy)
    }) {
        if (b == null) { Muted(tr("Không còn chuông nào sắp tới", "No upcoming bells")); return@AppSheet }
        SheetGroup { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Scheduler.hhmm(at), color = pal.ink2, fontSize = 15.sp, style = TextStyle(fontFeatureSettings = "tnum"))
            Text("  →  ", color = pal.ink3, fontSize = 15.sp)
            Text(Scheduler.hhmm(to), color = pal.title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, style = TextStyle(fontFeatureSettings = "tnum"))
            Text(vn.chuongthien.app.data.Names.bell(b.optString("name")), Modifier.weight(1f).padding(start = 12.dp), color = pal.ink, fontSize = 14.5.sp)
        } }
        Stepper(tr("%d phút", "%d min").format(kotlin.math.abs(delta)), { d -> delta = (delta + d * 5).let { if (it == 0) d * 5 else it }.coerceIn(-120, 120) },
            tr("Bớt 5 phút", "5 min less"), tr("Thêm 5 phút", "5 min more"), sub = if (delta > 0) tr("Muộn hơn", "Later") else tr("Sớm hơn", "Earlier"), prev = "−5", next = "+5")
        if (bad) ErrorText(if (past) tr("Giờ mới đã qua. Dời ít hơn.", "The new time has passed. Shift by less.") else tr("Chuông bị sang ngày hôm sau. Dời ít hơn.", "The bell would move to the next day. Shift by less."))
        Muted(tr("Chỉ đổi hôm nay. Ngày mai về giờ cũ.", "Only today changes. Tomorrow goes back to the usual times."), Modifier.padding(horizontal = 6.dp), size = 13)
    }
}

/** "Bỏ qua 3 chuông, từ 09:00 đến 11:00" (1.6c, C14). App chuông cũ chưa gửi giờ các chuông thì null. */
internal fun skippedText(s: org.json.JSONObject, now: Long, until: Long): String? {
    val a = s.optJSONArray("todayAt") ?: return null
    val l = List(a.length()) { a.getLong(it) }.filter { it in now until until }
    return when (l.size) {
        0 -> tr("Không có chuông nào trong lúc này", "No bells in this time")
        1 -> tr("Bỏ qua chuông %s", "Skips the %s bell").format(Scheduler.hhmm(l[0]))
        else -> tr("Bỏ qua %d chuông, từ %s đến %s", "Skips %d bells, %s to %s").format(l.size, Scheduler.hhmm(l.first()), Scheduler.hhmm(l.last()))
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
    var confirm by remember { mutableStateOf(false) }
    val course = c.status.optBoolean("course")
    val skips = remember(c.status, until) { skippedText(c.status, now, until) }
    if (confirm) return Confirm2Dialog(tr("Tạm tắt chuông khi đang có khóa thiền?", "Pause bells during a course?"), tr("Đến %s", "Until %s").format(untilText(until)) + (skips?.let { " · $it" } ?: ""),
        tr("Hết giờ thì chuông tự bật lại.", "Bells come back on by themselves."), confirm = tr("Tạm tắt", "Pause"), onBack = { confirm = false }) { c.pause(until); onDismiss() }
    AppSheet(tr("Tạm tắt chuông", "Pause bells"), onDismiss, footer = {
        skips?.let { Text(it, Modifier.fillMaxWidth().padding(horizontal = 6.dp).testTag("skips"), color = pal.ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold) }
        PrimaryButton(tr("Tạm tắt đến %s", "Pause until %s").format(untilText(until)), { if (course) confirm = true else { c.pause(until); onDismiss() } }, enabled = !c.busy)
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
