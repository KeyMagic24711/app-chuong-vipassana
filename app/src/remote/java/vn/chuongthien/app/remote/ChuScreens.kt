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
    PageScaffold(tr("Quyền dùng khóa ngắn ngày", "Short course permissions"), onBack) {
        if (failed) WarnCard(noContact(), tr("Thử lại", "Try again"), reload)
        SectionLabel(tr("App được dùng khóa ngắn ngày", "Apps allowed to use short courses"))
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

/** Vào thẳng trang Soạn khóa của [id] từ menu ⋮ ở lịch của khóa (bản 1.6b, mục AY); Worker vẫn kiểm máy chủ ở mọi lệnh. */
@Composable
fun ChuCourse(id: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var k by remember { mutableStateOf<KhoaHoc?>(null) }
    var users by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    suspend fun load() {
        k = Chu.courses(ctx)?.firstOrNull { it.id == id }
        failed = k == null
        users = Chu.apps(ctx).orEmpty().count { id in it.khoa && it.active }
    }
    MainEffect(id) { load() }
    val c = k
    if (c != null) CoursePage(c, users, onBack)
    else { BackHandler { onBack() }; PageScaffold(tr("Soạn khóa", "Edit course"), onBack) { if (failed) WarnCard(noContact(), tr("Thử lại", "Try again")) { scope.launch(UiMain) { load() } } } }
}

@Composable
private fun CoursePage(k0: KhoaHoc, users: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    fun fit(k: KhoaHoc) = k.tkb.map { it.copy(lich = it.lich.pad(k.days)) }
    var name by remember(k0.id) { mutableStateOf(k0.name) }
    var days by remember(k0.id) { mutableIntStateOf(k0.days) }
    var tkb by remember(k0.id) { mutableStateOf(fit(k0)) }
    var bai by remember(k0.id) { mutableStateOf(k0.bai) }
    /** Bản đang có trên máy chủ. */
    var base by remember(k0.id) { mutableStateOf(k0) }
    var open by remember(k0.id) { mutableStateOf<String?>(null) }
    var add by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }
    var leave by remember { mutableStateOf(false) }
    var track by remember { mutableStateOf<Bai?>(null) }
    var up by remember { mutableStateOf<List<Chu.Picked>>(emptyList()) }
    var upText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val dirty = name.trim() != base.name || days != base.days || tkb != fit(base)
    val ms: (String) -> Long = { b -> bai.firstOrNull { it.id == b }?.ms ?: 0 }
    val back = { if (dirty) leave = true else onBack() }
    /** Sau khi thêm hay xóa một thời khóa biểu: giữ những chỗ đang sửa dở ở các cái khác. */
    fun merge(r: KhoaHoc) {
        val old = fit(base)
        val mine = tkb.filter { t -> t != old.firstOrNull { it.id == t.id } }.associateBy { it.id }
        base = r
        tkb = fit(r).map { t -> mine[t.id] ?: t.copy(lich = t.lich.pad(days)) }
    }
    fun save() {
        busy = true; msg = null
        scope.launch(UiMain) {
            val old = fit(base)
            var r: KhoaHoc? = base
            if (name.trim() != base.name || days != base.days || tkb[0].lich != old[0].lich) r = Chu.save(ctx, k0.id, name, days, tkb[0].lich)
            for (t in tkb) {
                val was = old.firstOrNull { it.id == t.id }
                // Cái đầu tiên đã lưu lịch cùng khóa, ở đây chỉ còn tên.
                if (r != null && (if (t.id == Khoa.FIRST) t.name != was?.name else t.name != was?.name || t.lich != was.lich)) r = Chu.saveTkb(ctx, k0.id, t)
            }
            if (r == null) msg = noContact() else { base = r; name = r.name; days = r.days; tkb = fit(r) }
            busy = false
        }
    }
    val saveButton = @Composable {
        msg?.let { ErrorText(it) }
        PrimaryButton(if (!dirty) tr("Mọi người đã nhận", "Everyone has it") else if (users > 0) tr("Gửi cho %d app", "Send to %d apps").format(users) else tr("Lưu lại", "Save"), ::save, enabled = dirty && name.isNotBlank() && !busy)
    }
    BackHandler { if (open != null) open = null else back() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch(UiMain) {
            val l = uris.map { Chu.read(ctx, it) }
            up = l.filterNotNull().filter { it.size <= Chu.MAX }.sortedBy { it.file }
            msg = if (up.size < l.size) tr("Có %d file không dùng được (chỉ nhận file nhạc dưới 95 MB).", "%d files cannot be used (audio files under 95 MB only).").format(l.size - up.size) else null
        }
    }
    val cur = tkb.firstOrNull { it.id == open }
    if (cur != null) TkbPage(cur, tkb.filter { it.id != cur.id }.map { it.title }, days, bai, tkb.size > 1, { open = null }, onChange = { t -> tkb = tkb.map { if (it.id == t.id) t else it } }, onDelete = {
        // Xóa cái đầu tiên thì cái kế lên thay chỗ nó, nên không giữ được phần sửa dở.
        if (cur.id == Khoa.FIRST && dirty) msg = tr("Gửi các thay đổi đang có trước đã.", "Send the current changes first.")
        else { busy = true; msg = null; scope.launch(UiMain) { val r = Chu.dropTkb(ctx, k0.id, cur.id); if (r != null) { open = null; tkb = tkb.filter { it.id != cur.id }; merge(r) } else msg = noContact(); busy = false } }
    }, saveButton)
    else PageScaffold(tr("Soạn khóa", "Edit course"), back) {
        KField(tr("Tên khóa", "Course name"), name, { name = it.take(60) })
        SettingGroup(null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Số ngày", "Days"), Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                // Chỉ bớt được ngày cuối khi ngày đó chưa có bài ở mọi thời khóa biểu, để không mất lịch vì bấm nhầm.
                StepKey("−", Ico.Prev, tr("Bớt một ngày", "One day less"), 50.dp, days > 1 && tkb.all { it.lich.last().isEmpty() }) { days--; tkb = tkb.map { it.copy(lich = it.lich.dropLast(1)) } }
                Text("$days", Modifier.width(48.dp), color = pal.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                StepKey("+", Ico.Next, tr("Thêm một ngày", "One day more"), 50.dp, days < 60) { days++; tkb = tkb.map { it.copy(lich = it.lich.pad(days)) } }
            }
        }
        SectionLabel(tr("Thời khóa biểu", "Timetables"))
        SettingGroup(null) {
            tkb.forEach { t -> Row2(t.title, aboutTkb(t, days, ms), "›", tag = "tkb-${t.id}") { open = t.id } }
            if (tkb.size < Khoa.TKB_MAX) AddRow(tr("Thêm thời khóa biểu", "Add a timetable")) { add = true }
        }
        SectionLabel(tr("File âm thanh", "Audio files"))
        Muted(tr("Mọi thời khóa biểu dùng chung các file này.", "All timetables share these files."), Modifier.padding(horizontal = 6.dp), size = 13)
        SettingGroup(null) {
            bai.forEach { b -> Row2(b.title, b.file + " · " + clockText(b.ms), "›") { track = b } }
            AddRow(tr("Thêm file nhạc từ điện thoại", "Add audio files from this phone")) { picker.launch(arrayOf("audio/*")) }
        }
        saveButton()
        OutlineButton(tr("Xóa khóa này", "Delete this course"), { del = true }, danger = true)
    }
    if (add) AddTkbSheet(tkb, tkb.map { it.title }, ms, tr("Tạo xong vẫn sửa được từng giờ.", "You can still change each time afterwards."), { add = false }) { n, l ->
        add = false; busy = true; msg = null
        if (days != base.days) { busy = false; msg = tr("Gửi các thay đổi đang có trước đã.", "Send the current changes first.") }
        else scope.launch(UiMain) { Chu.addTkb(ctx, k0.id, n, l)?.let { merge(it) } ?: run { msg = noContact() }; busy = false }
    }
    track?.let { b ->
        var t by remember(b.id) { mutableStateOf(b.title) }
        AppSheet(tr("Tên bài", "Track name"), { track = null }, footer = {
            PrimaryButton(tr("Xong", "Done"), { track = null; if (t.trim() != b.title) scope.launch(UiMain) { if (Chu.renameTrack(ctx, b.id, t)) bai = bai.map { if (it.id == b.id) it.copy(title = t.trim()) else it } else msg = noContact() } }, enabled = t.isNotBlank())
            // Bài đang có trong lịch thì phải bỏ khỏi lịch trước, để không máy nào bị thiếu bài.
            if ((tkb + base.tkb).flatMap { it.lich }.flatten().none { it.b == b.id }) OutlineButton(tr("Xóa bài khỏi kho", "Delete from the store"), { track = null; scope.launch(UiMain) { if (Chu.deleteTrack(ctx, b.id)) bai = bai.filter { it.id != b.id } else msg = noContact() } }, danger = true)
        }) { KField(tr("Tên bài", "Track name"), t, { t = it.take(120) }); Muted(b.file, Modifier.padding(horizontal = 6.dp)) }
    }
    /** Tên file ghi sẵn chỗ mà giờ đó đã có bài khác thì không xếp, chỉ thêm vào danh sách file. */
    fun taken(p: Chu.Picked) = Chu.placeOf(p.file)?.let { (d, t) -> tkb[0].lich.getOrNull(d)?.any { x -> x.t == t && bai.firstOrNull { it.id == x.b }?.file != p.file } } == true
    if (up.isNotEmpty()) UploadSheet(up, upText, ::taken, { up = emptyList(); upText = null }) { titles ->
        scope.launch(UiMain) {
            var done = 0; var kept = 0
            for ((i, p) in up.withIndex()) {
                val b = Chu.upload(ctx, k0.id, p, titles[i]) { pct -> upText = tr("Đang tải lên %d/%d · %d%%", "Uploading %d/%d · %d%%").format(i + 1, up.size, pct) } ?: break
                done++
                val full = taken(p)
                bai = (bai.filter { it.id != b.id } + b).sortedBy { it.file }
                if (full) kept++ else Chu.placeOf(p.file)?.let { (d, t) ->
                    if (d >= days) { days = d + 1; tkb = tkb.map { it.copy(lich = it.lich.pad(days)) } }
                    val l = tkb[0].lich
                    if (l[d].none { it.b == b.id }) tkb = listOf(tkb[0].copy(lich = l.with(d, (l[d] + Muc(t, b.id)).sortedBy { it.t }))) + tkb.drop(1)
                }
            }
            if (done < up.size) msg = tr("Còn %d file chưa tải lên được. Thử lại.", "%d files were not uploaded. Try again.").format(up.size - done)
            else if (kept > 0) msg = tr("Đã thêm vào File âm thanh, chưa xếp vào lịch.", "Added to Audio files, not placed in the schedule.")
            up = emptyList(); upText = null
        }
    }
    if (leave) AppDialog(tr("Chưa lưu thay đổi", "Changes not saved"), { leave = false }, confirm = tr("Bỏ thay đổi", "Discard"), danger = true, dismiss = tr("Ở lại", "Stay"), onConfirm = onBack)
    if (del) AppDialog(tr("Xóa %s?", "Delete %s?").format(k0.name), { del = false }, confirm = tr("Xóa khóa", "Delete"), danger = true, dismiss = tr("Không xóa", "Keep it"),
        onConfirm = { del = false; scope.launch(UiMain) { if (Chu.delete(ctx, k0.id)) onBack() else msg = noContact() } }) {
        Muted(tr("Lịch và các bài trong kho của khóa này bị xóa. Máy đang được cấp sẽ không mở được nữa.", "The schedule and all tracks of this course are deleted. Phones allowed to use it can no longer open it."))
    }
}

/** Lịch của một thời khóa biểu, cùng khối và bảng sửa với màn của người dùng. */
@Composable
private fun TkbPage(t: Tkb, others: List<String>, days: Int, bai: List<Bai>, canDelete: Boolean, onBack: () -> Unit, onChange: (Tkb) -> Unit, onDelete: () -> Unit, save: @Composable () -> Unit) {
    var day by remember(t.id) { mutableIntStateOf(0) }
    var edit by remember { mutableIntStateOf(-1) }
    var rename by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }
    val d = day.coerceAtMost(days - 1)
    val items = t.lich.getOrElse(d) { emptyList() }
    val ms: (String) -> Long = { b -> bai.firstOrNull { it.id == b }?.ms ?: 0 }
    fun put(l: List<Muc>) = onChange(t.copy(lich = t.lich.with(d, l.sortedBy { it.t })))
    PageScaffold(t.title, onBack) {
        if (days > 1) DayBar(d, days, { t.lich[it].size }) { day = it }
        items.forEachIndexed { i, x -> MucRow(x, bai.firstOrNull { it.id == x.b }, Lich.overlap(items, i, ms), false, "dong-$i") { edit = i } }
        OutlineButton(tr("Thêm chuông", "Add a bell"), { edit = items.size }, icon = Ico.Plus, enabled = bai.isNotEmpty())
        if (d > 0 && items.isEmpty() && t.lich[d - 1].isNotEmpty()) OutlineButton(tr("Chép lịch của ngày trước", "Copy the previous day"), { put(t.lich[d - 1]) })
        save()
        OutlineButton(tr("Đổi tên thời khóa biểu", "Rename the timetable"), { rename = true })
        if (canDelete) OutlineButton(tr("Xóa thời khóa biểu này", "Delete this timetable"), { del = true }, danger = true)
    }
    if (edit >= 0) {
        val old = items.getOrNull(edit)
        MucSheet(bai, items.filterIndexed { i, _ -> i != edit }, old ?: Lich.suggest(items, bai.first().id, ms), isNew = old == null, get = null,
            onDelete = if (old == null) null else ({ edit = -1; put(items - old) }), onClose = { edit = -1 }) { x -> edit = -1; put((if (old == null) items else items - old) + x) }
    }
    if (rename) NameTkbSheet(t.title, others, { rename = false }) { rename = false; onChange(t.copy(name = it)) }
    if (del) AppDialog(tr("Xóa %s?", "Delete %s?").format(t.title), { del = false }, confirm = tr("Xóa", "Delete"), danger = true, onConfirm = { del = false; onDelete() }) {
        Muted(tr("Máy nào đang dùng thời khóa biểu này sẽ chuyển sang cái đầu tiên.", "Phones using this timetable switch to the first one."))
    }
}

@Composable
private fun UploadSheet(files: List<Chu.Picked>, busy: String?, taken: (Chu.Picked) -> Boolean, onCancel: () -> Unit, onGo: (List<String>) -> Unit) {
    val titles = remember(files) { mutableStateListOf(*files.map { it.title }.toTypedArray()) }
    AppSheet(if (busy != null) tr("Đang tải lên kho riêng", "Uploading to the private store") else tr("Thêm file nhạc", "Add audio files"), { if (busy == null) onCancel() }, footer = if (busy != null) null else ({
        PrimaryButton(tr("Tải lên %d file", "Upload %d files").format(files.size), { onGo(titles.toList()) }, enabled = titles.all { it.isNotBlank() })
        OutlineButton(tr("Hủy", "Cancel"), onCancel)
    })) {
        if (busy != null) { Text(busy, color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold); Muted(tr("Giữ app mở tới khi xong.", "Keep the app open until it finishes.")) }
        else {
            files.forEachIndexed { i, f ->
                KField(tr("Tên bài", "Track name"), titles[i], { titles[i] = it.take(120) })
                Chu.placeOf(f.file)?.let { (d, t) -> Muted(if (taken(f)) tr("Giờ này đã có bài, chỉ thêm vào File âm thanh", "That time is taken; it is only added to Audio files") else tr("Tự xếp vào ngày %d lúc %s", "Goes to day %d at %s").format(d + 1, Khoa.hhmm(t)), Modifier.padding(horizontal = 6.dp), size = 13) }
            }
            Muted(tr("Chỉ máy được cấp quyền mới tải được. App mã hóa ngay khi tải về điện thoại.", "Only allowed phones can download these. The app encrypts them as they arrive."))
        }
    }
}
