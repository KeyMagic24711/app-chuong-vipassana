package vn.chuongthien.app.remote

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.khoa.*
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Vào phần này lần nào cũng nhập mã chủ. Tiêu đề không nói đây là gì. */
@Composable
fun MasterScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    if (open) { ChuApp(onBack); return }
    fun go() {
        busy = true; msg = null
        scope.launch(UiMain) {
            when (val r = RemoteCore.activate(ctx, code)) {
                RemoteCore.Activate.Ok -> open = true
                is RemoteCore.Activate.Wrong -> msg = tr("Mã chưa đúng, còn %d lần.", "Wrong code, %d tries left.").format(r.left)
                is RemoteCore.Activate.Blocked -> msg = tr("Nhập sai nhiều lần. Thử lại sau %d phút.", "Too many wrong tries. Try again in %d minutes.").format(r.minutes)
                RemoteCore.Activate.Net -> msg = noContact()
            }
            code = ""
            busy = false
        }
    }
    PageScaffold(tr("Nhập mã", "Enter code"), onBack) {
        KField(tr("Mã", "Code"), code, { code = it.take(200) }, secret = true, wrong = msg != null, enabled = !busy) { if (code.isNotBlank()) go() }
        msg?.let { ErrorText(it) }
        PrimaryButton(tr("Tiếp", "Next"), ::go, enabled = code.isNotBlank() && !busy)
    }
}

private sealed interface Pg {
    data object Main : Pg
    data object Them : Pg
    data class Dt(val id: String) : Pg
    data class Ke(val id: String) : Pg
}

@Composable
fun ChuApp(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<Chu.AppRow>?>(null) }
    var khoa by remember { mutableStateOf<List<KhoaHoc>?>(null) }
    var bells by remember { mutableStateOf<List<RemoteCore.Dev>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    var pg by remember { mutableStateOf<Pg>(Pg.Main) }
    var others by remember { mutableStateOf(false) }
    suspend fun load() {
        val a = Chu.apps(ctx); val k = Chu.courses(ctx)
        if (a != null) apps = a
        if (k != null) khoa = k
        failed = a == null || k == null
        bells = RemoteCore.devices(ctx).items
    }
    MainEffect(Unit) { load() }
    val reload: () -> Unit = { scope.launch(UiMain) { load() } }
    val main = { pg = Pg.Main; reload() }
    BackHandler(pg != Pg.Main) { main() }
    when (val p = pg) {
        Pg.Main -> MainPage(apps, khoa, bells, failed, others, { others = it }, onBack, reload, onNew = { khoa = khoa.orEmpty() + it; pg = Pg.Ke(it.id) }, onOpen = { pg = it })
        Pg.Them -> AddPage(apps.orEmpty(), { main() }, reload) { pg = Pg.Dt(it) }
        is Pg.Dt -> apps.orEmpty().firstOrNull { it.id == p.id }?.let { AppPage(it, khoa.orEmpty(), { main() }) { load() } }
        is Pg.Ke -> khoa.orEmpty().firstOrNull { it.id == p.id }?.let { k -> CoursePage(k, apps.orEmpty().count { k.id in it.khoa && it.active }, { main() }) }
    }
}

@Composable
private fun Avatar(code: String) =
    Box(Modifier.size(42.dp).clip(CircleShape).background(pal.chip), contentAlignment = Alignment.Center) { Text(code, color = pal.onChip, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }

@Composable
private fun Row2(title: String, sub: String?, right: String = "", good: Boolean = false, bad: Boolean = false, avatar: String? = null, tag: String = "", onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        if (avatar != null) { Avatar(avatar); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (!sub.isNullOrEmpty()) Muted(sub, size = 12)
        }
        if (right.isNotEmpty()) Text(right, Modifier.padding(start = 8.dp), color = if (good) pal.ok else if (bad) pal.danger else pal.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddRow(text: String, onClick: () -> Unit) =
    Box(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) { Text(text, color = pal.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold) }

private fun kind(a: Chu.AppRow) = if (a.bell) tr("App chuông", "Bell app") else "Bell Remote"
private fun unnamed() = tr("Chưa đặt tên", "No name yet")
private fun seenText(t: Long): String = if (t <= 0) "" else vn.chuongthien.app.Lang.dm(java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
/** App chưa được cấp: loại máy và lần cuối mở app, để nhận ra ai. */
private fun about(a: Chu.AppRow) = listOf(kind(a), a.model, seenText(a.seen).let { if (it.isEmpty()) "" else tr("mở app %s", "opened %s").format(it) }).filter { it.isNotEmpty() }.joinToString(" · ")

@Composable
private fun MainPage(apps: List<Chu.AppRow>?, khoa: List<KhoaHoc>?, bells: List<RemoteCore.Dev>, failed: Boolean, others: Boolean, onOthers: (Boolean) -> Unit, onBack: () -> Unit, reload: () -> Unit, onNew: (KhoaHoc) -> Unit, onOpen: (Pg) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var bell by remember { mutableStateOf<RemoteCore.Dev?>(null) }
    var release by remember { mutableStateOf(false) }
    val yes = apps.orEmpty().filter { it.khoa.isNotEmpty() }
    val no = apps.orEmpty().filter { it.khoa.isEmpty() }.sortedBy { it.name.isNotEmpty() }
    PageScaffold(tr("Cài đặt quyền hướng dẫn khóa thiền", "Course guidance permissions"), onBack) {
        if (failed) WarnCard(noContact(), tr("Thử lại", "Try again"), reload)
        SectionLabel(tr("App được dùng hướng dẫn thiền", "Apps allowed to use the guidance"))
        SettingGroup(null) {
            if (apps != null && yes.isEmpty()) Muted(tr("Chưa cho app nào.", "No apps yet."), Modifier.padding(16.dp))
            yes.forEach { a ->
                Row2(a.name.ifEmpty { unnamed() }, kind(a) + " · " + khoa.orEmpty().filter { it.id in a.khoa }.joinToString { it.name },
                    if (a.active) tr("Đã kích hoạt", "Activated") else tr("Chưa kích hoạt", "Not activated"), good = a.active, bad = !a.active, avatar = a.code, tag = "app-${a.code}") { onOpen(Pg.Dt(a.id)) }
            }
            AddRow(tr("Cho thêm app", "Allow another app")) { onOpen(Pg.Them) }
        }
        SectionLabel(tr("Các khóa", "Courses"))
        SettingGroup(null) {
            khoa.orEmpty().forEach { k ->
                val n = apps.orEmpty().count { k.id in it.khoa }
                Row2(k.name, (if (k.days > 1) tr("%d ngày", "%d days").format(k.days) else tr("%d bài", "%d tracks").format(k.day(0).size)) + " · " + tr("%d app được dùng", "%d apps allowed").format(n), tr("Soạn", "Edit")) { onOpen(Pg.Ke(k.id)) }
            }
            AddRow(tr("Thêm khóa khác", "Add another course")) { scope.launch(UiMain) { Chu.create(ctx, tr("Khóa mới", "New course"))?.let { n -> onNew(n) } } }
        }
        SettingGroup(null) {
            Row2(tr("Các máy khác", "Other phones"), tr("%d app chưa được cấp, %d máy chuông", "%d apps without permission, %d bell phones").format(no.size, bells.size), if (others) tr("Ẩn", "Hide") else tr("Xem", "Show")) { onOthers(!others) }
        }
        if (others) {
            if (no.isNotEmpty()) {
                SectionLabel(tr("App đã cài", "Installed apps"))
                SettingGroup(null) { no.forEach { a -> Row2(a.name.ifEmpty { unnamed() }, about(a), if (a.name.isEmpty()) tr("Đặt tên", "Name it") else "", bad = true, avatar = a.code) { onOpen(Pg.Dt(a.id)) } } }
            }
            if (bells.isNotEmpty()) {
                SectionLabel(tr("Máy chuông", "Bell phones"))
                SettingGroup(null) { bells.forEach { b -> Row2(b.name.ifEmpty { unnamed() }, tr("Liên lạc cuối %s", "Last contact %s").format(seenText(b.seen)), tr("Đổi tên", "Rename")) { bell = b } } }
            }
            OutlineButton(tr("Bỏ quyền chủ trên điện thoại này", "Give up control on this phone"), { release = true }, danger = true)
        }
    }
    bell?.let { b ->
        var name by remember(b.id) { mutableStateOf(b.name) }
        AppSheet(tr("Tên máy chuông", "Bell phone name"), { bell = null }, footer = { PrimaryButton(tr("Xong", "Done"), { bell = null; scope.launch(UiMain) { RemoteCore.rename(ctx, b.id, name); reload() } }, enabled = name.isNotBlank()) }) {
            KField(tr("Tên để bạn nhớ", "A name you will remember"), name, { name = it.take(60) }, placeholder = tr("Ví dụ: Thiền đường nam", "For example: Male hall"))
        }
    }
    if (release) AppDialog(tr("Bỏ quyền chủ trên máy này?", "Give up control on this phone?"), { release = false }, confirm = tr("Bỏ quyền chủ", "Give up"), danger = true,
        onConfirm = { release = false; scope.launch(UiMain) { if (RemoteCore.release(ctx)) onBack() } }) { Muted(tr("Các app đã được cấp vẫn dùng được như cũ.", "Apps already allowed keep working.")) }
}

@Composable
private fun AddPage(apps: List<Chu.AppRow>, onBack: () -> Unit, reload: () -> Unit, onPick: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    var miss by remember { mutableStateOf(false) }
    val no = apps.filter { it.khoa.isEmpty() }
    fun find() { val l = apps.filter { it.code == code }; if (l.size == 1) onPick(l[0].id) else { miss = l.isEmpty(); if (l.isEmpty()) reload() } }
    PageScaffold(tr("Cho thêm app", "Allow another app"), onBack) {
        KField(tr("Mã app của họ, 4 ký tự", "Their app code, 4 characters"), code, { code = it.uppercase().filter(Char::isLetterOrDigit).take(4); miss = false }, placeholder = tr("Ví dụ: K7M2", "For example: K7M2"), big = true, wrong = miss) { if (code.length == 4) find() }
        if (miss) ErrorText(tr("Chưa thấy app này. Bảo họ mở app khi có mạng rồi thử lại.", "App not found. Ask them to open it with internet on, then try again."))
        else Muted(tr("Bảo họ mở Cài đặt, đọc 4 ký tự ở cuối dòng Phiên bản.", "Ask them to open Settings and read the 4 characters at the end of the Version line."), Modifier.padding(horizontal = 6.dp))
        PrimaryButton(tr("Tiếp", "Next"), ::find, enabled = code.length == 4)
        val show = if (code.length == 4 && apps.count { it.code == code } > 1) apps.filter { it.code == code } else no
        if (show.isNotEmpty()) {
            SectionLabel(tr("Hoặc chọn app đã cài", "Or choose an installed app"))
            SettingGroup(null) { show.forEach { a -> Row2(a.name.ifEmpty { unnamed() }, about(a), tr("Chọn", "Choose"), avatar = a.code) { onPick(a.id) } } }
        }
    }
}

@Composable
private fun AppPage(a: Chu.AppRow, khoa: List<KhoaHoc>, onBack: () -> Unit, load: suspend () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(a.id) { mutableStateOf(a.name) }
    var pw by remember(a.id) { mutableStateOf(Chu.vao(ctx, a.id)) }
    var saved by remember(a.id) { mutableStateOf(Chu.vao(ctx, a.id)) }
    var rv by remember { mutableStateOf<KhoaHoc?>(null) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    fun act(f: suspend () -> Boolean) { busy = true; msg = null; scope.launch(UiMain) { if (f()) load() else msg = noContact(); busy = false } }
    val leave = { if (name.trim() != a.name) scope.launch(UiMain) { Chu.rename(ctx, a.id, name); load() }; onBack() }
    BackHandler { leave() }
    PageScaffold(name.ifBlank { a.code }, leave) {
        KField(tr("Tên để bạn nhớ", "A name you will remember"), name, { name = it.take(60) }, placeholder = tr("Ví dụ: Người A, trung tâm nào", "For example: Person A, which centre"))
        Muted(tr("Chỉ mình bạn thấy tên này.", "Only you see this name."), Modifier.padding(horizontal = 6.dp))
        msg?.let { ErrorText(it) }
        SectionLabel(tr("Được dùng khóa nào", "Which courses"))
        SettingGroup(null) {
            khoa.forEach { k ->
                val on = k.id in a.khoa
                val flip = { if (!busy) { if (on) rv = k else act { Chu.grant(ctx, a.id, a.khoa + k.id) } } }
                SettingRow(Ico.ListI, k.name, sub = if (!on) tr("Chưa cấp", "Not allowed") else if (a.active) tr("Đang dùng được", "In use") else tr("Chờ nhập mã kích hoạt", "Waiting for the activation code"), onClick = flip, trailing = { AppSwitch(on, { flip() }, enabled = !busy) })
            }
        }
        if (a.khoa.isEmpty()) Muted(tr("Bật một khóa thì hiện mã kích hoạt để đưa cho họ. Không bật thì app của họ vẫn dùng như cũ.", "Turn on a course to get an activation code for them. Until then their app works as before."), Modifier.padding(horizontal = 6.dp))
        else {
            SectionLabel(tr("Mã kích hoạt", "Activation code"))
            SettingGroup(null) {
                val ma = Chu.ma(ctx, a.id)
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (a.active) tr("Đã dùng mã", "Code used") else ma?.let { it.take(3) + " " + it.drop(3) } ?: tr("Tạo mã khác để xem", "Create a new code to see it"), Modifier.weight(1f).testTag("ma"),
                        color = pal.title, fontSize = if (a.active || ma == null) 15.sp else 30.sp, fontWeight = FontWeight.Bold)
                    Text(if (a.active) tr("Đã kích hoạt", "Activated") else tr("Chưa kích hoạt", "Not activated"), color = if (a.active) pal.ok else pal.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                if (!a.active) AddRow(tr("Tạo mã khác", "Create a new code")) { if (!busy) act { Chu.newCode(ctx, a.id) } }
            }
            if (a.blocked) ErrorText(tr("Họ đã nhập sai 5 lần. Tạo mã khác thì nhập lại được ngay.", "They entered 5 wrong codes. Create a new code and they can try at once."))
            if (!a.active) Muted(tr("Bảo họ: khi có mạng, mở Cài đặt, giữ ngón tay vào chữ Cài đặt ở đầu màn 7 giây, rồi nhập 6 số này. Mã chỉ dùng một lần.",
                "Tell them: with internet on, open Settings, hold a finger on the word Settings at the top for 7 seconds, then enter these 6 digits. The code works once."), Modifier.padding(horizontal = 6.dp))
            if (a.bell) {
                SectionLabel(tr("Mật khẩu vào của app chuông", "Entry password of the bell app"))
                KField(tr("Lần nào vào cũng phải nhập, chữ và số", "Asked every time, letters and digits"), pw, { pw = it.take(60) }, placeholder = if (a.vao && saved.isEmpty()) tr("Đã đặt ở máy khác", "Set on another phone") else tr("Từ 4 ký tự", "At least 4 characters"))
                if (!a.vao) ErrorText(tr("Chưa đặt mật khẩu thì họ chưa vào lại được.", "Without a password they cannot enter again."))
                if (pw.trim() != saved || !a.vao && pw.isNotBlank()) PrimaryButton(tr("Lưu mật khẩu", "Save password"), { val v = pw.trim(); act { Chu.setVao(ctx, a.id, v).also { if (it) saved = v } } }, enabled = pw.trim().length >= 4 && !busy)
            }
        }
        SectionLabel(tr("Máy này", "This phone"))
        SettingGroup(null) {
            Info(tr("Mã app", "App code"), a.code); Info(tr("Loại app", "App"), kind(a) + " " + a.ver); Info(tr("Loại máy", "Phone"), a.model); Info(tr("Liên lạc cuối", "Last contact"), seenText(a.seen))
        }
    }
    rv?.let { k ->
        AppDialog(tr("Thu hồi %s?", "Take back %s?").format(k.name), { rv = null }, confirm = tr("Thu hồi", "Take back"), danger = true, dismiss = tr("Không thu hồi", "Keep it"),
            onConfirm = { rv = null; act { Chu.grant(ctx, a.id, a.khoa - k.id) } }) {
            Muted(tr("Máy %s sẽ không mở được nữa, bài đã tải bị xóa. Nếu đang phát thì phát hết bài rồi mới đóng.", "%s can no longer open it and the downloaded tracks are deleted. A track playing now finishes first.").format(name.ifBlank { a.code }))
        }
    }
}

@Composable
private fun Info(l: String, r: String) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(l, Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Text(r, color = pal.ink2, fontSize = 14.sp, textAlign = TextAlign.End)
}

@Composable
private fun CoursePage(k0: KhoaHoc, users: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(k0.id) { mutableStateOf(k0.name) }
    var lich by remember(k0.id) { mutableStateOf(k0.lich.pad(k0.days)) }
    var bai by remember(k0.id) { mutableStateOf(k0.bai) }
    var clean by remember(k0.id) { mutableStateOf(k0.name to k0.lich.pad(k0.days)) }
    var day by remember(k0.id) { mutableIntStateOf(0) }
    var edit by remember { mutableIntStateOf(-1) }
    var pick by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }
    var leave by remember { mutableStateOf(false) }
    var track by remember { mutableStateOf<Bai?>(null) }
    var up by remember { mutableStateOf<List<Chu.Picked>>(emptyList()) }
    var upText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val dirty = name.trim() != clean.first || lich != clean.second
    val ms: (String) -> Long = { b -> bai.firstOrNull { it.id == b }?.ms ?: 0 }
    val items = lich.getOrElse(day) { emptyList() }
    fun put(l: List<Muc>) { lich = lich.with(day, l) }
    val back = { if (dirty) leave = true else onBack() }
    BackHandler { back() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch(UiMain) {
            val l = uris.map { Chu.read(ctx, it) }
            up = l.filterNotNull().filter { it.size <= Chu.MAX }.sortedBy { it.file }
            msg = if (up.size < l.size) tr("Có %d file không dùng được (chỉ nhận file nhạc dưới 95 MB).", "%d files cannot be used (audio files under 95 MB only).").format(l.size - up.size) else null
        }
    }
    PageScaffold(tr("Soạn khóa", "Edit course"), back) {
        KField(tr("Tên khóa", "Course name"), name, { name = it.take(60) })
        SettingGroup(null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Số ngày", "Days"), Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                // Chỉ bớt được ngày cuối khi ngày đó chưa có bài, để không mất lịch vì bấm nhầm.
                StepKey("−", Ico.Prev, tr("Bớt một ngày", "One day less"), 50.dp, lich.size > 1 && lich.last().isEmpty()) { lich = lich.dropLast(1); day = day.coerceAtMost(lich.size - 1) }
                Text("${lich.size}", Modifier.width(48.dp), color = pal.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                StepKey("+", Ico.Next, tr("Thêm một ngày", "One day more"), 50.dp, lich.size < 60) { lich = lich + listOf(emptyList()); day = lich.size - 1 }
            }
        }
        SectionLabel(tr("Lịch mặc định", "Default schedule"))
        if (lich.size > 1) DayBar(day, lich.size, { lich[it].size }) { day = it }
        val bad = items.indices.firstOrNull { Lich.overlap(items, it, ms) > 0 }
        if (bad != null) OverlapRow(tr("%s chồng %d phút với bài trước", "%s overlaps the previous one by %d min").format(bai.firstOrNull { it.id == items[bad].b }?.title.orEmpty(), Lich.overlap(items, bad, ms))) { put(Lich.fit(items, 0, ms)) }
        SettingGroup(null) {
            items.forEachIndexed { i, x ->
                Row(Modifier.fillMaxWidth().clickable { edit = i }.heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 6.dp).testTag("dong-$i"), verticalAlignment = Alignment.CenterVertically) {
                    Text(Khoa.hhmm(x.t), Modifier.width(60.dp), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(bai.firstOrNull { it.id == x.b }?.title ?: tr("Bài đã xóa", "Deleted track"), Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr("%d phút", "%d min").format(Lich.minutes(ms(x.b))), color = pal.ink2, fontSize = 13.sp)
                }
            }
            AddRow(tr("Thêm bài vào lịch", "Add a track to the schedule")) { pick = true }
            if (day > 0 && items.isEmpty() && lich[day - 1].isNotEmpty()) AddRow(tr("Chép lịch của ngày trước", "Copy the previous day")) { put(lich[day - 1]) }
        }
        SectionLabel(tr("Kho bài của khóa này", "This course's tracks"))
        SettingGroup(null) {
            bai.forEach { b -> Row2(b.title, b.file, tr("%d phút", "%d min").format(Lich.minutes(b.ms))) { track = b } }
            AddRow(tr("Thêm file nhạc từ điện thoại", "Add audio files from this phone")) { picker.launch(arrayOf("audio/*")) }
        }
        msg?.let { ErrorText(it) }
        PrimaryButton(if (!dirty) tr("Mọi người đã nhận", "Everyone has it") else if (users > 0) tr("Gửi cho %d app", "Send to %d apps").format(users) else tr("Lưu lại", "Save"), {
            busy = true; msg = null
            scope.launch(UiMain) {
                val r = Chu.save(ctx, k0.id, name, lich.size, lich)
                if (r == null) msg = noContact() else { name = r.name; lich = r.lich.pad(r.days); clean = r.name to lich }
                busy = false
            }
        }, enabled = dirty && name.isNotBlank() && !busy)
        OutlineButton(tr("Xóa khóa này", "Delete this course"), { del = true }, danger = true)
    }
    if (pick) TrackSheet(tr("Thêm bài nào?", "Add which track?"), bai, { pick = false }) { b -> pick = false; val o = Lich.add(items, b.id, ms); put(o.list); edit = o.at }
    if (edit in items.indices) EditSheet(bai, items, edit, null, modes = false, canDelete = true, onPlay = null, onClose = { edit = -1 }) { l, at, _ -> put(l); edit = at }
    track?.let { b ->
        var t by remember(b.id) { mutableStateOf(b.title) }
        AppSheet(tr("Tên bài", "Track name"), { track = null }, footer = {
            PrimaryButton(tr("Xong", "Done"), { track = null; if (t.trim() != b.title) scope.launch(UiMain) { if (Chu.renameTrack(ctx, b.id, t)) bai = bai.map { if (it.id == b.id) it.copy(title = t.trim()) else it } else msg = noContact() } }, enabled = t.isNotBlank())
            // Bài đang có trong lịch thì phải bỏ khỏi lịch trước, để không máy nào bị thiếu bài.
            if ((lich + clean.second).flatten().none { it.b == b.id }) OutlineButton(tr("Xóa bài khỏi kho", "Delete from the store"), { track = null; scope.launch(UiMain) { if (Chu.deleteTrack(ctx, b.id)) bai = bai.filter { it.id != b.id } else msg = noContact() } }, danger = true)
        }) { KField(tr("Tên bài", "Track name"), t, { t = it.take(120) }); Muted(b.file, Modifier.padding(horizontal = 6.dp)) }
    }
    if (up.isNotEmpty()) UploadSheet(up, upText, { up = emptyList(); upText = null }) { titles ->
        scope.launch(UiMain) {
            var done = 0
            for ((i, p) in up.withIndex()) {
                val b = Chu.upload(ctx, k0.id, p, titles[i]) { pct -> upText = tr("Đang tải lên %d/%d · %d%%", "Uploading %d/%d · %d%%").format(i + 1, up.size, pct) } ?: break
                done++
                bai = (bai.filter { it.id != b.id } + b).sortedBy { it.file }
                Chu.placeOf(p.file)?.let { (d, t) ->
                    val l = lich.pad(d + 1)
                    if (l[d].none { it.b == b.id }) lich = l.with(d, (l[d] + Muc(t, b.id)).sortedBy { it.t })
                }
            }
            if (done < up.size) msg = tr("Còn %d file chưa tải lên được. Thử lại.", "%d files were not uploaded. Try again.").format(up.size - done)
            up = emptyList(); upText = null
        }
    }
    if (leave) AppDialog(tr("Chưa lưu thay đổi", "Changes not saved"), { leave = false }, confirm = tr("Bỏ thay đổi", "Discard"), danger = true, dismiss = tr("Ở lại", "Stay"), onConfirm = onBack)
    if (del) AppDialog(tr("Xóa %s?", "Delete %s?").format(k0.name), { del = false }, confirm = tr("Xóa khóa", "Delete"), danger = true, dismiss = tr("Không xóa", "Keep it"),
        onConfirm = { del = false; scope.launch(UiMain) { if (Chu.delete(ctx, k0.id)) onBack() else msg = noContact() } }) {
        Muted(tr("Lịch và các bài trong kho của khóa này bị xóa. Máy đang được cấp sẽ không mở được nữa.", "The schedule and all tracks of this course are deleted. Phones allowed to use it can no longer open it."))
    }
}

@Composable
private fun UploadSheet(files: List<Chu.Picked>, busy: String?, onCancel: () -> Unit, onGo: (List<String>) -> Unit) {
    val titles = remember(files) { mutableStateListOf(*files.map { it.title }.toTypedArray()) }
    AppSheet(if (busy != null) tr("Đang tải lên kho riêng", "Uploading to the private store") else tr("Thêm file nhạc", "Add audio files"), { if (busy == null) onCancel() }, footer = if (busy != null) null else ({
        PrimaryButton(tr("Tải lên %d file", "Upload %d files").format(files.size), { onGo(titles.toList()) }, enabled = titles.all { it.isNotBlank() })
        OutlineButton(tr("Hủy", "Cancel"), onCancel)
    })) {
        if (busy != null) { Text(busy, color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold); Muted(tr("Giữ app mở tới khi xong.", "Keep the app open until it finishes.")) }
        else {
            files.forEachIndexed { i, f ->
                KField(tr("Tên bài", "Track name"), titles[i], { titles[i] = it.take(120) })
                Chu.placeOf(f.file)?.let { (d, t) -> Muted(tr("Tự xếp vào ngày %d lúc %s", "Goes to day %d at %s").format(d + 1, Khoa.hhmm(t)), Modifier.padding(horizontal = 6.dp), size = 13) }
            }
            Muted(tr("Chỉ máy được cấp quyền mới tải được. App mã hóa ngay khi tải về điện thoại.", "Only allowed phones can download these. The app encrypts them as they arrive."))
        }
    }
}
