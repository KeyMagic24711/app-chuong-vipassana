package vn.chuongthien.app.remote

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.chuongthien.app.khoa.*
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Nhập mã chủ để điện thoại này thành máy chủ, xong thì về Cài đặt (Mẫu 53.3). Tiêu đề không nói đây là gì. */
@Composable
fun MasterScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun go() {
        busy = true; msg = null
        scope.launch(UiMain) {
            when (val r = RemoteCore.activate(ctx, code)) {
                RemoteCore.Activate.Ok -> onBack()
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
    data object Pick : Pg
    data class Dt(val key: String) : Pg
    data class Ke(val id: String) : Pg
}

/** Quyền khóa ngắn ngày (bản 1.6d, Mẫu 90): mục Máy và mục Khóa. */
@Composable
fun ChuApp(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val m = rememberMay()
    var khoa by remember { mutableStateOf<List<KhoaHoc>?>(null) }
    val stack = remember { mutableStateListOf<Pg>(Pg.Main) }
    var tab by remember { mutableIntStateOf(0) }
    /** Bảng Cho thêm máy đang mở; máy bên trong là máy đã chọn từ danh sách. */
    var allow by remember { mutableStateOf<Pair<Boolean, Chu.AppRow?>>(false to null) }
    var sent by remember { mutableStateOf<Pair<Chu.AppRow, String>?>(null) }
    suspend fun load() { m.load(); Chu.courses(ctx).let { if (it != null) khoa = it else m.failed = true } }
    MainEffect(Unit) { load() }
    val reload: () -> Unit = { scope.launch(UiMain) { load() } }
    val pop = { if (stack.size > 1) stack.removeAt(stack.lastIndex); reload() }
    val open: (Pg) -> Unit = { m.said = null; stack.add(it) }
    BackHandler(stack.size > 1) { pop() }
    val k = khoa.orEmpty()
    Box(Modifier.fillMaxSize()) {
        when (val p = stack.last()) {
            Pg.Main -> MainPage(m, khoa, tab, { tab = it }, onBack, reload, { allow = true to null }, onNew = { khoa = k + it; open(Pg.Ke(it.id)) }, open)
            Pg.Pick -> PickPage(m, k, pop, { allow = true to it }) { open(Pg.Dt(it.key)) }
            is Pg.Dt -> m.apps.firstOrNull { it.key == p.key }.let { a -> if (a != null) AppPage(a, m, k, pop) else MainEffect(p) { if (m.all != null) pop() } }
            is Pg.Ke -> k.firstOrNull { it.id == p.id }?.let { c -> CoursePage(c, m.apps.count { c.id in it.khoa }, pop) }
        }
        m.said?.takeIf { stack.last() !is Pg.Ke }?.let { s -> MsgBar(s, Modifier.align(Alignment.BottomCenter)) { m.said = null } }
    }
    if (allow.first) AllowSheet(m, k, allow.second, { allow = false to null }, { allow = false to null; open(Pg.Pick) }, { allow = false to null; open(Pg.Dt(it.key)) }) { a, pw ->
        allow = false to null
        // App chuông đã có mật khẩu từ trước mà không đặt mới thì không có gì phải gửi.
        if (a.bell && (pw.isNotEmpty() || !a.vao)) sent = a to pw else m.say(tr("Đã cho phép %s", "Allowed %s").format(a.label))
    }
    sent?.let { (a, pw) -> SentSheet(a, pw) { sent = null } }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Row2(title: String, sub: String?, avatar: String? = null, tag: String = "", onHold: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().then(if (onHold == null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier.combinedClickable(role = Role.Button, onLongClickLabel = tr("Thu hồi quyền hoặc xóa máy", "Take back access or remove"), onLongClick = onHold, onClick = onClick)).heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        if (avatar != null) { MayAvatar(avatar); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (!sub.isNullOrEmpty()) Muted(sub, size = 12)
        }
        Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.padding(start = 8.dp).size(18.dp))
    }
}

@Composable
private fun AddRow(text: String, onClick: () -> Unit) =
    Box(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) { Text(text, color = pal.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold) }

@Composable
private fun MainPage(m: May, khoa: List<KhoaHoc>?, tab: Int, onTab: (Int) -> Unit, onBack: () -> Unit, reload: () -> Unit, onAdd: () -> Unit, onNew: (KhoaHoc) -> Unit, onOpen: (Pg) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf(false) }
    /** Máy đang nhấn giữ. */
    var held by remember { mutableStateOf<Chu.AppRow?>(null) }
    val outs = rememberOuts(m)
    PageScaffold(tr("Quyền khóa ngắn ngày", "Short course permissions"), onBack, actions = { IconBtn(Ico.More, tr("Tùy chọn", "Options"), { menu = true }, tint = pal.ink2) }) {
        Segmented(listOf(tr("Máy", "Phones"), tr("Khóa", "Courses")), tab, onTab)
        if (m.failed) WarnCard(noContact(), tr("Thử lại", "Try again"), reload)
        else if (m.all == null || khoa == null) Muted(tr("Đang tải…", "Loading…"), Modifier.padding(horizontal = 6.dp))
        if (tab == 0) {
            PrimaryButton(tr("Cho thêm máy", "Allow another phone"), onAdd, icon = Ico.Plus, enabled = m.all != null && khoa != null)
            val yes = m.apps.filter { it.khoa.isNotEmpty() }
            listOf(true, false).forEach { bell ->
                val l = yes.filter { it.bell == bell }.sortedBy { it.label.lowercase() }
                if (l.isNotEmpty()) {
                    SectionLabel(appName(bell), right = tr("%d máy đã cho phép", "%d allowed").format(l.size))
                    SettingGroup(null) { l.forEach { a -> Row2(a.label, khoa.orEmpty().filter { it.id in a.khoa }.joinToString { it.name }, a.code, "app-${a.code}", { held = a }) { onOpen(Pg.Dt(a.key)) } } }
                }
            }
            if (m.all != null) Muted(if (yes.isEmpty()) tr("Chưa cho máy nào.", "No phones yet.") else tr("Chỉ những máy này dùng được Khóa ngắn ngày.", "Only these phones can use Short courses."), Modifier.padding(horizontal = 6.dp), size = 13)
            GoneAll(m)
        } else {
            PrimaryButton(tr("Thêm khóa khác", "Add another course"), { scope.launch(UiMain) { Chu.create(ctx, tr("Khóa mới", "New course")).let { n -> if (n != null) onNew(n) else m.say(noContact()) } } }, icon = Ico.Plus)
            if (!khoa.isNullOrEmpty()) {
                SettingGroup(null) {
                    khoa.forEach { k ->
                        Row2(k.name, (if (k.days > 1) tr("%d ngày", "%d days").format(k.days) else tr("%d bài", "%d tracks").format(k.day(0).size)) + " · " + tr("%d máy đang dùng", "%d phones using it").format(m.apps.count { k.id in it.khoa })) { onOpen(Pg.Ke(k.id)) }
                    }
                }
                Muted(tr("Bấm vào một khóa để soạn giờ và bài.", "Tap a course to edit its times and tracks."), Modifier.padding(horizontal = 6.dp), size = 13)
            }
        }
    }
    held?.let { a -> OutSheet(a, m, { held = null }, outs) }
    if (menu) AppSheet(null, { menu = false }) { SheetGroup { SheetRow(tr("Bỏ quyền chủ trên điện thoại này", "Give up control on this phone"), { menu = false; release = true }, Ico.Lock, danger = true) } }
    if (release) AppDialog(tr("Bỏ quyền chủ trên máy này?", "Give up control on this phone?"), { release = false }, confirm = tr("Bỏ quyền chủ", "Give up"), danger = true,
        onConfirm = { release = false; scope.launch(UiMain) { if (RemoteCore.release(ctx)) onBack() else m.say(noContact()) } }) { Muted(tr("Các máy đã được cho phép vẫn dùng được như cũ.", "Phones already allowed keep working.")) }
}

/** Thu hồi quyền hay xóa máy, hỏi lại trước khi làm (Mẫu 55, 56). */
@Composable
private fun rememberOuts(m: May, onRemoved: () -> Unit = {}): (Chu.AppRow, Boolean) -> Unit {
    val ctx = LocalContext.current
    var ask by remember { mutableStateOf<Pair<Chu.AppRow, Boolean>?>(null) }
    ask?.let { (a, del) ->
        if (del) RemoveDialog(a, m.all?.keepDays ?: 30, { ask = null }) { ask = null; m.remove(a, onRemoved) }
        else AppDialog(tr("Thu hồi quyền của %s?", "Take back access from %s?").format(a.label), { ask = null }, confirm = tr("Thu hồi quyền", "Take back access"), danger = true, dismiss = tr("Không thu hồi", "Keep it"),
            onConfirm = { ask = null; m.act({ Chu.grant(ctx, a.id, emptyList()) }) { m.say(tr("Đã thu hồi quyền của %s", "Took back access from %s").format(a.label)) } }) {
            Muted(tr("Máy này không mở được khóa ngắn ngày nữa, bài đã tải bị xóa. Nếu đang phát thì phát hết bài rồi mới đóng. Tên và lịch riêng vẫn giữ; cho phép lại là có như cũ.",
                "This phone can no longer open short courses and its downloaded tracks are deleted. A track playing now finishes first. The name and own schedule are kept and come back if you allow it again."))
            Muted(offlineNote(), Modifier.padding(top = 8.dp))
        }
    }
    return { a, del -> ask = a to del }
}

@Composable
private fun OutSheet(a: Chu.AppRow, m: May, onDismiss: () -> Unit, out: (Chu.AppRow, Boolean) -> Unit) = AppSheet(a.label, onDismiss) {
    SheetGroup {
        if (a.khoa.isNotEmpty()) SheetRow(tr("Thu hồi quyền", "Take back access"), { onDismiss(); out(a, false) }, Ico.Lock, tr("Vẫn giữ tên và lịch riêng", "The name and own schedule are kept"), danger = true)
        SheetRow(tr("Xóa máy này", "Remove this phone"), { onDismiss(); out(a, true) }, Ico.Trash, tr("Lấy lại được trong %d ngày", "Can be restored for %d days").format(m.all?.keepDays ?: 30), danger = true)
    }
}

/** Trang của một máy: tên, các khóa, mật khẩu vào (App chuông); thu hồi và xóa nằm trong ⋮. */
@Composable
private fun AppPage(a: Chu.AppRow, m: May, khoa: List<KhoaHoc>, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var naming by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var pass by remember { mutableStateOf(false) }
    var rv by remember { mutableStateOf<KhoaHoc?>(null) }
    val outs = rememberOuts(m, onBack)
    PageScaffold(a.label, onBack, actions = { IconBtn(Ico.More, tr("Tùy chọn", "Options"), { menu = true }, tint = pal.ink2) }) {
        SettingGroup(null) { SettingRow(Ico.Edit, tr("Tên máy", "Phone name"), value = a.label, onClick = { naming = true }) }
        SectionLabel(tr("Được dùng khóa nào", "Which courses"))
        SettingGroup(null) {
            khoa.forEach { k ->
                val on = k.id in a.khoa
                val flip: () -> Unit = { if (on) rv = k else m.act({ Chu.grant(ctx, a.id, a.khoa + k.id) }) }
                SettingRow(Ico.Cal, k.name, sub = if (on) tr("Đang dùng được", "In use") else tr("Chưa cấp", "Not allowed"), onClick = flip, trailing = { AppSwitch(on, { flip() }, enabled = !m.busy) })
            }
        }
        if (a.bell && a.khoa.isNotEmpty()) {
            SectionLabel(tr("Vào Khóa ngắn ngày", "Entering Short courses"))
            SettingGroup(null) {
                SettingRow(Ico.Key, tr("Mật khẩu", "Password"), sub = when {
                    !a.vao -> tr("Chưa có. Họ tự đặt, hoặc bấm để đặt", "None yet. They set it, or tap to set it")
                    a.tu -> tr("Họ đã tự đặt. Họ quên thì bấm để đặt lại", "They set their own. Tap to reset it if they forget")
                    else -> tr("Đã đặt. Bấm để xem hoặc đổi", "Set. Tap to see or change it")
                }, onClick = { pass = true })
            }
        }
        Muted(listOf(appName(a.bell) + " " + a.ver, a.model, tr("mã app %s", "app code %s").format(a.code), dayWord(a.seen, m.now).let { if (it.isEmpty()) "" else tr("liên lạc cuối %s", "last contact %s").format(it) }).filter { it.isNotBlank() }.joinToString(" · "), Modifier.padding(horizontal = 6.dp), size = 13)
    }
    if (naming) NameSheet(a, { naming = false }) { naming = false; m.rename(a, it) }
    if (menu) OutSheet(a, m, { menu = false }, outs)
    if (pass) PassSheet(a, m) { pass = false }
    rv?.let { k ->
        AppDialog(tr("Thu hồi %s?", "Take back %s?").format(k.name), { rv = null }, confirm = tr("Thu hồi", "Take back"), danger = true, dismiss = tr("Không thu hồi", "Keep it"),
            onConfirm = { rv = null; m.act({ Chu.grant(ctx, a.id, a.khoa - k.id) }) }) {
            Muted(tr("Máy %s sẽ không mở được nữa, bài đã tải bị xóa. Nếu đang phát thì phát hết bài rồi mới đóng.", "%s can no longer open it and the downloaded tracks are deleted. A track playing now finishes first.").format(a.label))
        }
    }
}

/** Xem, đổi, gửi lại mật khẩu vào. Mật khẩu họ tự đặt, hay đặt ở điện thoại khác, thì không xem được, chỉ đặt lại. */
@Composable
private fun PassSheet(a: Chu.AppRow, m: May, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val old = remember(a.key) { if (a.tu || !a.vao) "" else Chu.vao(ctx, a.id) }
    var pw by remember(a.key) { mutableStateOf(old) }
    val changed = pw.trim() != old
    AppSheet(if (a.vao && old.isEmpty()) tr("Đặt lại mật khẩu", "Reset the password") else tr("Mật khẩu vào", "Entry password"), onDismiss, footer = {
        PrimaryButton(tr("Lưu mật khẩu", "Save password"), { val v = pw.trim(); onDismiss(); m.act({ Chu.setVao(ctx, a.id, v) }) {
            m.said = Ctl.Msg(tr("Đã lưu mật khẩu của %s", "Saved the password for %s").format(a.label), tr("Gửi cho họ", "Send")) { m.said = null; share(ctx, entryText(v)) }
        } }, enabled = changed && pw.trim().length >= Khoa.VAO_MIN && !m.busy)
        if (old.isNotEmpty() && !changed) OutlineButton(tr("Gửi cho họ", "Send it to them"), { share(ctx, entryText(old)); onDismiss() })
        else if (!a.vao) OutlineButton(tr("Gửi cách vào", "Send how to enter"), { share(ctx, entryText("")); onDismiss() })
    }) {
        KField(tr("Chữ và số, từ 4 ký tự", "Letters and digits, at least 4"), pw, { pw = it.take(60) })
        Muted(when {
            a.vao && old.isEmpty() -> tr("Mật khẩu này thay mật khẩu họ đang dùng. Nhớ báo cho họ.", "This replaces the password they use now. Remember to tell them.")
            a.vao -> tr("Đổi thì mật khẩu cũ hết dùng khi máy họ có mạng.", "The old password stops working once their phone is online.")
            else -> tr("Để trống thì họ tự đặt lúc vào lần đầu.", "Leave it and they set one the first time they enter.")
        }, Modifier.padding(horizontal = 6.dp))
    }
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
        users = Chu.apps(ctx).orEmpty().count { id in it.khoa }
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
    val changes = remember(name, days, tkb, base) { courseChanges(base, name, days, tkb, bai) }
    var view by remember { mutableStateOf(false) }
    var dropped by remember { mutableStateOf<Pair<String, Triple<String, Int, List<Tkb>>>?>(null) }
    val saveButton = @Composable {
        msg?.let { ErrorText(it) }
        if (changes.isNotEmpty()) UnsentLine(unsentText(changes.size), Modifier.fillMaxWidth().padding(horizontal = 6.dp)) { view = true }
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
    if (view) ChangesSheet(changes, if (users > 0) tr("Gửi cho %d app", "Send to %d apps").format(users) else tr("Lưu lại", "Save"), busy, dropped?.first, { view = false; dropped = null },
        onDrop = { c -> dropped = c.title to Triple(name, days, tkb); (c as CourseChange).back(Triple(name, days, tkb)).let { (n, d, t) -> name = n; days = d; tkb = t } },
        onUndo = { dropped?.second?.let { (n, d, t) -> name = n; days = d; tkb = t }; dropped = null },
        onDropAll = { name = base.name; days = base.days; tkb = fit(base); view = false; dropped = null }, send = { view = false; dropped = null; save() },
        allText = tr("Khóa trở về đúng như bản mọi người đang dùng.", "The course goes back to what everyone has now."))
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

/** Một thay đổi trong trang Soạn khóa; [back] trả phần đó về như bản trên máy chủ. */
class CourseChange(key: String, tag: Tag, where: String, title: String, old: String?, new: String?, val back: (Triple<String, Int, List<Tkb>>) -> Triple<String, Int, List<Tkb>>) : Change(key, tag, where, title, old, new)

/** So bản đang soạn với bản mọi người đang dùng: tên khóa, số ngày, tên và từng bài của mỗi thời khóa biểu. */
internal fun courseChanges(base: KhoaHoc, name: String, days: Int, tkb: List<Tkb>, bai: List<Bai>): List<Change> {
    val out = ArrayList<Change>()
    if (name.trim() != base.name) out += CourseChange("name", Change.Tag.EDIT, "", tr("Tên khóa", "Course name"), base.name, name.trim()) { (_, d, t) -> Triple(base.name, d, t) }
    if (days != base.days) out += CourseChange("days", Change.Tag.EDIT, "", tr("Số ngày", "Days"), "${base.days}", "$days") { (n, _, l) ->
        Triple(n, base.days, l.map { t -> t.copy(lich = List(base.days) { i -> t.lich.getOrNull(i) ?: base.tkb.firstOrNull { it.id == t.id }?.lich?.getOrNull(i).orEmpty() }) })
    }
    fun song(id: String) = (bai + base.bai).firstOrNull { it.id == id }?.title ?: tr("Bài đã xóa", "Deleted track")
    for (t in tkb) {
        val was = base.tkb.firstOrNull { it.id == t.id } ?: continue
        fun put(f: (Tkb) -> Tkb): (Triple<String, Int, List<Tkb>>) -> Triple<String, Int, List<Tkb>> = { (n, d, l) -> Triple(n, d, l.map { if (it.id == t.id) f(it) else it }) }
        if (t.name != was.name) out += CourseChange("n-${t.id}", Change.Tag.EDIT, was.title, tr("Tên thời khóa biểu", "Timetable name"), was.title, t.title, put { it.copy(name = was.name) })
        for (d in 0 until minOf(days, maxOf(base.days, days))) {
            val a = was.lich.getOrNull(d).orEmpty().toMutableList(); val b = t.lich.getOrNull(d).orEmpty().toMutableList()
            for (x in a.toList()) if (b.remove(x)) a.remove(x)
            val where = if (days > 1) t.title + " · " + tr("Ngày %d", "Day %d").format(d + 1) else t.title
            fun day(del: Muc?, ins: Muc?) = put { k -> k.copy(lich = k.lich.with(d, ((if (del != null) k.lich[d] - del else k.lich[d]) + listOfNotNull(ins)).sortedBy { it.t })) }
            // Cùng bài mà khác giờ là dời giờ; cùng giờ mà khác bài là đổi bài.
            for (x in a.toList()) { val y = b.filter { it.b == x.b }.minByOrNull { kotlin.math.abs(it.t - x.t) } ?: continue; a.remove(x); b.remove(y); out += CourseChange("${t.id}-$d-$x-$y", Change.Tag.EDIT, where, song(x.b), Khoa.hhmm(x.t), Khoa.hhmm(y.t), day(y, x)) }
            for (x in a.toList()) { val y = b.firstOrNull { it.t == x.t } ?: continue; a.remove(x); b.remove(y); out += CourseChange("${t.id}-$d-$x-$y", Change.Tag.EDIT, where, Khoa.hhmm(x.t), song(x.b), song(y.b), day(y, x)) }
            for (y in b) out += CourseChange("${t.id}-$d+$y", Change.Tag.ADD, where, song(y.b), null, Khoa.hhmm(y.t), day(y, null))
            for (x in a) out += CourseChange("${t.id}-$d-$x", Change.Tag.DEL, where, song(x.b), Khoa.hhmm(x.t), null, day(null, x))
        }
    }
    return out
}
