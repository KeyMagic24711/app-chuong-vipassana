package vn.chuongthien.app.remote

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.chuongthien.app.khoa.*
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/*
 * Bản 1.6d (D9, D10, Mẫu 90 và 95): mọi máy đã cài app trong một danh sách, dùng chung cho màn Máy chuông (điều khiển),
 * màn Chọn máy để cho phép và trang quyền của máy chủ.
 */

/** Danh sách máy của máy chủ và các việc làm với một máy; hai màn dùng chung nên xóa, lấy lại, đổi tên ở đâu cũng như nhau. */
@Stable
class May(private val ctx: android.content.Context, private val scope: CoroutineScope) {
    var all by mutableStateOf<Chu.All?>(null)
    var failed by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var said by mutableStateOf<Ctl.Msg?>(null)
    /** Tăng sau mỗi lần tải: thứ tự dòng chỉ xếp lại lúc đó, bấm sao thì dòng không nhảy chỗ. */
    var stamp by mutableIntStateOf(0)

    val apps get() = all?.apps.orEmpty()
    val gone get() = all?.gone.orEmpty()
    val now get() = all?.now ?: System.currentTimeMillis()

    suspend fun load(): Boolean {
        val a = Chu.all(ctx)
        failed = a == null
        if (a != null) { all = a; stamp++ }
        return a != null
    }
    fun say(s: String) { said = Ctl.Msg(s) }
    fun act(f: suspend () -> Boolean, ok: () -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch(UiMain) { try { if (f()) { load(); ok() } else said = Ctl.Msg(noContact()) } finally { busy = false } }
    }
    fun remove(a: Chu.AppRow, after: () -> Unit = {}) = act({ Chu.remove(ctx, a) }) {
        after()
        said = Ctl.Msg(tr("Đã xóa máy %s", "Removed %s").format(a.label), tr("Lấy lại", "Restore")) { said = null; restore(a) }
    }
    fun restore(a: Chu.AppRow) = act({ Chu.restore(ctx, a.key) }) { say(tr("Đã lấy lại %s", "Restored %s").format(a.label)) }
    fun wipe(a: Chu.AppRow) = act({ Chu.wipe(ctx, a.key) })
    fun rename(a: Chu.AppRow, name: String) = act({ Chu.rename(ctx, a.key, name) }) { say(tr("Đã lưu tên %s", "Saved the name %s").format(name.trim())) }
    /** Đổi ngay trên màn, không liên lạc được thì trả lại. */
    fun star(a: Chu.AppRow, on: Boolean) {
        val id = a.link ?: return
        fun put(v: Boolean) { all = all?.let { l -> l.copy(apps = l.apps.map { if (it.key == a.key) it.copy(sao = v) else it }) } }
        put(on)
        scope.launch(UiMain) { if (!RemoteCore.star(ctx, id, on)) { put(!on); said = Ctl.Msg(noContact()) } }
    }
}

@Composable
internal fun rememberMay(): May {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val m = remember { May(ctx, scope) }
    LaunchedEffect(m.said) { if (m.said != null) { delay(if (m.said?.action != null) 10_000 else 5_000); m.said = null } }
    return m
}

internal fun appName(bell: Boolean) = if (bell) "Vipassana Bell" else "Bell Remote"

/** "hôm nay", "hôm qua" hay ngày tháng. */
internal fun dayWord(t: Long, now: Long): String {
    if (t <= 0) return ""
    val z = ZoneId.systemDefault(); val d = Instant.ofEpochMilli(t).atZone(z).toLocalDate(); val n: LocalDate = Instant.ofEpochMilli(now).atZone(z).toLocalDate()
    return when (d) { n -> tr("hôm nay", "today"); n.minusDays(1) -> tr("hôm qua", "yesterday"); else -> vn.chuongthien.app.Lang.dm(d) }
}

internal fun opened(a: Chu.AppRow, now: Long): String = dayWord(a.seen, now).let { if (it.isEmpty()) "" else tr("mở app %s", "opened %s").format(it) }

/** Dòng nhỏ dưới tên: máy mới thì nói ngày cài, còn lại là loại máy (nếu tên đã khác) và lần mở app gần nhất. */
internal fun aboutRow(a: Chu.AppRow, now: Long): String =
    if (a.isNew(now)) tr("Máy mới, cài %s", "New, installed %s").format(dayWord(a.since, now))
    else listOf(a.model.takeIf { it != a.label }.orEmpty(), opened(a, now)).filter { it.isNotEmpty() }.joinToString(" · ").replaceFirstChar { it.uppercase() }

private fun fold(s: String) = Normalizer.normalize(s.lowercase().replace('đ', 'd'), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
internal fun Chu.AppRow.hits(q: String): Boolean = fold(q.trim()).let { x -> x.isEmpty() || listOf(code, name, model).any { x in fold(it) } }

@Composable
internal fun MayAvatar(code: String) =
    Box(Modifier.size(42.dp).clip(CircleShape).background(pal.chip), contentAlignment = Alignment.Center) {
        if (code.isEmpty()) Icon(Ico.Bell, null, tint = pal.onChip, modifier = Modifier.size(18.dp)) else Text(code, color = pal.onChip, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }

private val StarFull: ImageVector by lazy {
    ImageVector.Builder("starfull", 24.dp, 24.dp, 24f, 24f).addPath(addPathNodes("M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8L3.5 9.7l5.9-.9z"), fill = SolidColor(Color.Black)).build()
}

/** Một dòng máy: vuốt sang trái (hay nhấn giữ) thì hiện Đổi tên và Xóa. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MayRow(a: Chu.AppRow, sub: String, tag: String, onRename: () -> Unit, onDelete: () -> Unit, onClick: () -> Unit, right: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val wide = with(LocalDensity.current) { 152.dp.toPx() }
    val x = remember(a.key) { Animatable(0f) }
    val shut = { scope.launch(UiMain) { x.animateTo(0f) }; Unit }
    val open by remember(a.key) { derivedStateOf { x.value < 0f } }
    Box(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        if (open) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.End) {
            SwipeAct(Ico.Edit, tr("Đổi tên", "Rename"), pal.surface2, pal.ink) { shut(); onRename() }
            SwipeAct(Ico.Trash, tr("Xóa", "Remove"), pal.dangerBg, pal.danger) { shut(); onDelete() }
        }
        Row(
            Modifier.offset { IntOffset(x.value.toInt(), 0) }.fillMaxWidth().background(pal.surface).testTag(tag)
                .draggable(rememberDraggableState { d -> scope.launch(UiMain) { x.snapTo((x.value + d).coerceIn(-wide, 0f)) } }, Orientation.Horizontal,
                    onDragStopped = { v -> scope.launch(UiMain) { x.animateTo(if (v < -600f || v < 600f && x.value < -wide / 2) -wide else 0f) } })
                .combinedClickable(role = Role.Button, onLongClickLabel = tr("Đổi tên hoặc xóa", "Rename or remove"), onLongClick = { scope.launch(UiMain) { x.animateTo(-wide) } }) { if (open) shut() else onClick() }
                .heightIn(min = 60.dp).padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MayAvatar(a.code)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(a.label, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (sub.isNotEmpty()) Muted(sub, size = 12)
            }
            right()
        }
    }
}

@Composable
private fun SwipeAct(icon: ImageVector, label: String, bg: Color, fg: Color, onClick: () -> Unit) =
    Column(Modifier.width(76.dp).fillMaxHeight().background(bg).clickable(role = Role.Button, onClick = onClick), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(19.dp)); Text(label, color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }

/** Đổi tên và hỏi trước khi xóa; trả về hai việc để gắn vào từng dòng. */
@Composable
internal fun rememberMayActs(m: May, onRemoved: (Chu.AppRow) -> Unit = {}): Pair<(Chu.AppRow) -> Unit, (Chu.AppRow) -> Unit> {
    var naming by remember { mutableStateOf<Chu.AppRow?>(null) }
    var ask by remember { mutableStateOf<Chu.AppRow?>(null) }
    naming?.let { a -> NameSheet(a, { naming = null }) { naming = null; m.rename(a, it) } }
    ask?.let { a -> RemoveDialog(a, m.all?.keepDays ?: 30, { ask = null }) { ask = null; m.remove(a) { onRemoved(a) } } }
    // Máy có sao hay đang được cho phép thì hỏi trước; máy khác xóa luôn, có thanh Lấy lại.
    return remember(m) { Pair({ a -> naming = a }, { a -> if (a.sao || a.khoa.isNotEmpty()) ask = a else m.remove(a) { onRemoved(a) } }) }
}

@Composable
internal fun NameSheet(a: Chu.AppRow, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember(a.key) { mutableStateOf(a.label) }
    AppSheet(tr("Tên máy", "Phone name"), onDismiss, footer = { PrimaryButton(tr("Lưu tên", "Save name"), { onSave(name) }, enabled = name.isNotBlank() && name.trim() != a.name) }) {
        KField(tr("Tên để bạn nhớ", "A name you will remember"), name, { name = it.take(60) }, placeholder = tr("Ví dụ: Thiền đường nam", "For example: Male hall"))
    }
}

@Composable
internal fun RemoveDialog(a: Chu.AppRow, keep: Int, onDismiss: () -> Unit, onYes: () -> Unit) =
    AppDialog(tr("Xóa máy %s?", "Remove %s?").format(a.label), onDismiss, confirm = tr("Xóa máy", "Remove"), danger = true, dismiss = tr("Không xóa", "Keep it"), onConfirm = onYes) {
        val has = a.khoa.isNotEmpty()
        Muted(when {
            a.sao && has -> tr("Máy này đang ở mục Hay dùng và được dùng Khóa ngắn ngày. Xóa thì mất cả hai.", "This phone is a favourite and may use Short courses. Removing it ends both.")
            has -> tr("Máy này đang được dùng Khóa ngắn ngày. Xóa thì mất quyền.", "This phone may use Short courses. Removing it ends that.")
            a.sao -> tr("Máy này đang ở mục Hay dùng. Xóa thì máy ra khỏi Chọn máy chuông.", "This phone is a favourite. Removing it takes it off the device list.")
            else -> tr("Máy này ra khỏi danh sách.", "This phone leaves the list.")
        } + if (a.bell) " " + tr("Chuông ở máy đó vẫn kêu bình thường.", "Bells on that phone keep ringing as usual.") else "")
        Muted(tr("Đổi ý thì lấy lại ở Máy đã xóa trong %d ngày.", "You can restore it from Removed phones for %d days.").format(keep), Modifier.padding(top = 8.dp))
        if (has) Muted(offlineNote(), Modifier.padding(top = 8.dp))
    }

internal fun offlineNote() = tr("Máy đang tắt mạng thì mất quyền khi có mạng lại, chậm nhất %d ngày kể từ lần liên lạc cuối.", "If the phone is offline it loses access when it is back online, at most %d days after its last contact.").format(Khoa.OFFLINE_DAYS)

/** Máy đã xóa: một danh sách chung, thu gọn sẵn, nằm cuối các màn của máy chủ. */
@Composable
internal fun GoneAll(m: May) {
    var show by remember { mutableStateOf(false) }
    var wipe by remember { mutableStateOf<Chu.AppRow?>(null) }
    val l = m.gone
    if (l.isEmpty()) return
    val keep = m.all?.keepDays ?: 30
    GoneBar(l.size, show) { show = !show }
    if (show) {
        Muted(tr("Lấy lại thì máy dùng tiếp như trước. Giữ %d ngày rồi tự xóa hẳn.", "A restored phone works as before. Kept for %d days, then deleted for good.").format(keep), Modifier.padding(horizontal = 6.dp), size = 13)
        l.forEach { g ->
            val left = (keep - (m.now - g.at) / 86_400_000L).coerceIn(0, keep.toLong())
            GoneCard(g.label + if (g.code.isEmpty() || g.code == g.label) "" else " · " + g.code, appName(g.bell) + " · " + tr("xóa %s, còn %d ngày", "removed %s, %d days left").format(dayWord(g.at, m.now), left), m.busy, { m.restore(g) }) { wipe = g }
        }
    }
    wipe?.let { g ->
        AppDialog(tr("Xóa hẳn %s?", "Delete %s for good?").format(g.label), { wipe = null }, confirm = tr("Xóa hẳn", "Delete for good"), danger = true, dismiss = tr("Không xóa", "Keep it"), onConfirm = { wipe = null; m.wipe(g) }) {
            Muted(tr("Xóa luôn tên và những gì đã đặt cho máy này. Không lấy lại được.", "The name and everything set for this phone are deleted too. This cannot be undone.") + if (g.bell) " " + tr("Chuông ở máy đó vẫn kêu bình thường.", "Bells on that phone keep ringing as usual.") else "")
            Muted(tr("Nếu máy đó còn cài app thì lần sau mở app khi có mạng, máy hiện lại như máy mới, chưa có quyền gì.", "If that phone still has the app, it shows up again as a new phone the next time the app is opened online, with no access."), Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
internal fun FindField(q: String, onChange: (String) -> Unit) =
    KField(tr("Tìm theo mã, tên hoặc loại máy", "Search by code, name or model"), q, onChange, placeholder = tr("Ví dụ: K7M2", "For example: K7M2"))

// ───────── Máy chuông (D10): chọn máy để điều khiển ─────────

@Composable
fun BellListScreen(current: String, onBack: () -> Unit, onPick: (String) -> Unit) {
    val m = rememberMay()
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var fav by remember { mutableStateOf(false) }
    val (rename, remove) = rememberMayActs(m)
    MainEffect(Unit) { m.load() }
    val order = remember(m.stamp) { m.apps.filter { it.bell }.sortedWith(compareBy<Chu.AppRow>({ if (it.sao) 0 else if (it.isNew(m.now)) 1 else 2 }).thenByDescending { it.seen }).map { it.key } }
    // Ở mục Hay dùng: vừa bỏ sao thì dòng còn nằm lại đến khi chuyển mục, để bấm nhầm thì bấm lại được.
    val keep = remember(fav, m.stamp) { m.apps.filter { it.sao }.map { it.key }.toSet() }
    Box(Modifier.fillMaxSize()) {
        PageScaffold(tr("Máy chuông", "Bell devices"), onBack) {
            if (m.failed) WarnCard(noContact(), tr("Thử lại", "Try again")) { scope.launch(UiMain) { m.load() } }
            else if (m.all == null) Muted(tr("Đang tải…", "Loading…"), Modifier.padding(horizontal = 6.dp))
            FindField(q) { q = it }
            Row(Modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to tr("Tất cả", "All"), true to tr("Hay dùng", "Favourites")).forEach { (v, t) ->
                    if (fav == v) SmallPill(t, { fav = v }) else SmallPill(t, { fav = v }, bg = pal.surface2, fg = pal.ink)
                }
            }
            val by = m.apps.associateBy { it.key }
            val show = order.mapNotNull { by[it] }.filter { (!fav || it.sao || it.key in keep) && it.hits(q) }
            if (show.isNotEmpty()) SettingGroup(null) {
                show.forEach { a ->
                    val ready = a.link != null && a.on
                    val sub = when {
                        a.link == null -> tr("Cần cập nhật app chuông", "The bell app needs an update")
                        !a.on -> tr("Chưa bật điều khiển từ xa", "Remote control is off")
                        a.link == current -> tr("Đang điều khiển", "Being controlled")
                        else -> aboutRow(a, m.now)
                    }
                    MayRow(a, sub, "may-${a.code}", { rename(a) }, { remove(a) }, {
                        if (ready) onPick(a.link!!)
                        else m.say(if (a.link == null) tr("Máy này cần cập nhật app chuông rồi mới điều khiển được.", "Update the bell app on that phone before controlling it.")
                            else tr("Máy này đang tắt điều khiển từ xa. Bật ở máy đó: Quản trị, Điều khiển từ xa.", "Remote control is off on that phone. Turn it on there: Admin, Remote control."))
                    }) {
                        if (a.link != null) IconBtn(if (a.sao) StarFull else Ico.Star, if (a.sao) tr("Bỏ %s khỏi Hay dùng", "Remove %s from Favourites").format(a.label) else tr("Đưa %s vào Hay dùng", "Add %s to Favourites").format(a.label),
                            { if (a.on || a.sao) m.star(a, !a.sao) else m.say(tr("Máy này đang tắt điều khiển từ xa.", "Remote control is off on that phone.")) },
                            tint = (if (a.sao) pal.gold else pal.ink3).let { if (a.on) it else it.copy(alpha = 0.4f) }, size = 24.dp)
                    }
                }
            }
            else if (m.all != null) Muted(if (q.isNotBlank()) tr("Không có máy nào khớp.", "No phone matches.") else if (fav) tr("Chưa có máy nào. Bấm sao ở mục Tất cả để đưa máy vào đây.", "None yet. Tap a star under All to add a phone here.") else tr("Chưa có máy chuông nào.", "No bell devices yet."), Modifier.padding(6.dp))
            if (!fav && show.isNotEmpty()) Muted(tr("Bấm vào máy để điều khiển ngay. Bấm sao để máy luôn có ở Chọn máy chuông.", "Tap a phone to control it now. Tap its star to keep it on the device list."), Modifier.padding(horizontal = 6.dp), size = 13)
            GoneAll(m)
        }
        m.said?.let { s -> MsgBar(s, Modifier.align(Alignment.BottomCenter)) { m.said = null } }
    }
}

// ───────── Chọn máy để cho phép (D10) ─────────

@Composable
internal fun PickPage(m: May, khoa: List<KhoaHoc>, onBack: () -> Unit, onAllow: (Chu.AppRow) -> Unit, onOpen: (Chu.AppRow) -> Unit) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    val (rename, remove) = rememberMayActs(m)
    PageScaffold(tr("Chọn máy để cho phép", "Choose a phone to allow"), onBack) {
        FindField(q) { q = it }
        listOf(true, false).forEach { bell ->
            val whole = m.apps.filter { it.bell == bell }
            val l = whole.filter { it.hits(q) }.sortedWith(compareBy<Chu.AppRow>({ if (it.khoa.isNotEmpty()) 2 else if (it.isNew(m.now)) 0 else 1 }).thenByDescending { it.seen })
            if (l.isEmpty()) return@forEach
            var own by remember(bell) { mutableStateOf(Chu.fold(ctx, bell)) }
            val open = q.isNotBlank() || (own ?: (bell || whole.size <= 6))
            val new = whole.count { it.isNew(m.now) }
            SettingGroup(null) {
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { if (q.isBlank()) { own = !open; Chu.setFold(ctx, bell, !open) } }.heightIn(min = 52.dp).padding(horizontal = 16.dp).testTag("nhom-" + if (bell) "bell" else "remote"), verticalAlignment = Alignment.CenterVertically) {
                    Text(appName(bell), Modifier.weight(1f), color = if (pal.modern) pal.ink else pal.gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(tr("%d máy", "%d phones").format(l.size) + if (!open && new > 0) " · " + tr("%d máy mới", "%d new").format(new) else "", color = pal.ink2, fontSize = 13.sp)
                    Icon(if (open) Ico.Down else Ico.Chev, if (open) tr("Thu gọn", "Collapse") else tr("Mở ra", "Expand"), tint = pal.ink3, modifier = Modifier.padding(start = 8.dp).size(18.dp))
                }
                if (open) l.forEach { a ->
                    val yes = a.khoa.isNotEmpty()
                    val sub = if (a.id.isEmpty()) tr("Cần cập nhật app chuông", "The bell app needs an update") else if (yes) khoa.filter { it.id in a.khoa }.joinToString { it.name } else aboutRow(a, m.now)
                    val tap = { if (a.id.isEmpty()) m.say(tr("Máy này cần cập nhật app chuông rồi mới cho phép được.", "Update the bell app on that phone before allowing it.")) else if (yes) onOpen(a) else onAllow(a) }
                    MayRow(a, sub, "cho-${a.code}", { rename(a) }, { remove(a) }, tap) {
                        if (yes) {
                            Icon(Ico.Check, null, tint = pal.ok, modifier = Modifier.size(18.dp)); Text(tr("Đã cho", "Allowed"), Modifier.padding(start = 5.dp, end = 10.dp), color = pal.ok, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        } else if (a.id.isNotEmpty()) SmallPill(tr("Cho phép", "Allow"), tap, Modifier.padding(end = 8.dp), bg = pal.surface2, fg = pal.ink)
                    }
                }
            }
        }
        if (m.apps.none { it.hits(q) }) Muted(tr("Không có máy nào khớp.", "No phone matches."), Modifier.padding(6.dp))
        GoneAll(m)
    }
}

// ───────── Cho phép một máy (D9) ─────────

/** [preset]: máy đã chọn từ danh sách; null thì gõ mã 4 ký tự. */
@Composable
internal fun AllowSheet(m: May, khoa: List<KhoaHoc>, preset: Chu.AppRow?, onDismiss: () -> Unit, onList: () -> Unit, onOpen: (Chu.AppRow) -> Unit, onDone: (Chu.AppRow, String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(preset) }
    var looking by remember { mutableStateOf(false) }
    val same = if (code.length == 4) m.apps.filter { it.code == code && it.id.isNotEmpty() } else emptyList()
    val a = pick ?: same.singleOrNull()
    // Mã chưa thấy: họ vừa cài thì danh sách đang cầm chưa có, hỏi lại một lần.
    MainEffect(code) { if (preset == null && code.length == 4 && same.isEmpty()) { looking = true; try { m.load() } finally { looking = false } } }
    var name by remember(a?.key) { mutableStateOf(a?.label.orEmpty()) }
    var pw by remember(a?.key) { mutableStateOf("") }
    var on by remember(a?.key) { mutableStateOf(a?.cu?.filter { c -> khoa.any { it.id == c } }?.takeIf { it.isNotEmpty() } ?: if (khoa.size == 1) listOf(khoa[0].id) else emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val had = a != null && a.khoa.isNotEmpty()
    val pwOk = pw.isBlank() || pw.trim().length >= Khoa.VAO_MIN
    fun go(x: Chu.AppRow) {
        busy = true; err = null
        scope.launch(UiMain) {
            // Mật khẩu phải lên trước khi mở quyền: mở trước thì ai vào sớm đã tự đặt mất.
            val ok = (pw.isBlank() || Chu.setVao(ctx, x.id, pw)) && (name.isBlank() || name.trim() == x.label || Chu.rename(ctx, x.key, name)) && Chu.grant(ctx, x.id, on)
            if (ok) { m.load(); onDone(m.apps.firstOrNull { it.key == x.key } ?: x.copy(khoa = on), pw.trim()) } else err = noContact()
            busy = false
        }
    }
    AppSheet(if (preset != null) tr("Cho %s dùng", "Allow %s").format(preset.label) else tr("Cho thêm máy", "Allow another phone"), onDismiss, footer = {
        if (a != null && had) PrimaryButton(tr("Xem máy này", "See this phone"), { onOpen(a) })
        else PrimaryButton(tr("Cho phép", "Allow"), { a?.let(::go) }, enabled = a != null && on.isNotEmpty() && pwOk && !busy)
    }) {
        if (preset == null) {
            KField(tr("Mã app của họ, 4 ký tự", "Their app code, 4 characters"), code, { code = it.uppercase().filter(Char::isLetterOrDigit).take(4); pick = null }, placeholder = tr("Ví dụ: K7M2", "For example: K7M2"), big = true, wrong = code.length == 4 && same.isEmpty() && !looking)
            when {
                a != null -> Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ico.Check, null, tint = pal.ok, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                    Text(tr("Thấy rồi: %s", "Found: %s").format(listOf(appName(a.bell), opened(a, m.now)).filter { it.isNotEmpty() }.joinToString(" · ")), color = pal.ok, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                same.size > 1 -> {
                    Muted(tr("Có %d máy cùng mã này. Chọn đúng máy của họ:", "%d phones share this code. Choose theirs:").format(same.size), Modifier.padding(horizontal = 6.dp))
                    SheetGroup { same.forEach { x -> SheetRow(x.label, { pick = x }, null, appName(x.bell) + " · " + aboutRow(x, m.now)) } }
                }
                code.length == 4 && looking -> Muted(tr("Đang tìm…", "Looking…"), Modifier.padding(horizontal = 6.dp))
                code.length == 4 -> ErrorText(tr("Chưa thấy máy này. Bảo họ mở app khi có mạng rồi thử lại.", "Phone not found. Ask them to open the app with internet on, then try again."))
                else -> Muted(tr("Bảo họ mở Cài đặt, đọc 4 ký tự ở cuối dòng Phiên bản.", "Ask them to open Settings and read the 4 characters at the end of the Version line."), Modifier.padding(horizontal = 6.dp))
            }
            if (code.length < 4) SheetGroup {
                SheetRow(tr("Chọn từ máy đã cài app", "Choose from phones with the app"), onList, Ico.ListI, tr("%d máy", "%d phones").format(m.apps.size), right = { Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.size(18.dp)) })
            }
        }
        if (a != null && had) Muted(tr("Máy này đã được dùng: %s.", "This phone may already use: %s.").format(khoa.filter { it.id in a.khoa }.joinToString { it.name }), Modifier.padding(horizontal = 6.dp))
        else if (a != null) {
            if (khoa.isEmpty()) Muted(tr("Chưa có khóa nào. Tạo khóa ở mục Khóa trước.", "There are no courses yet. Create one under Courses first."), Modifier.padding(horizontal = 6.dp))
            else SettingGroup(null) {
                khoa.forEach { k ->
                    val v = k.id in on
                    val flip = { on = if (v) on - k.id else on + k.id }
                    SettingRow(Ico.Cal, k.name, onClick = flip, trailing = { AppSwitch(v, { flip() }) })
                }
            }
            KField(tr("Tên máy, đổi được", "Phone name, you can change it"), name, { name = it.take(60) })
            if (a.bell) {
                KField(tr("Mật khẩu vào, không bắt buộc", "Entry password, optional"), pw, { pw = it.take(60) }, placeholder = if (a.vao) tr("Để trống thì giữ mật khẩu cũ", "Leave empty to keep the old one") else tr("Để trống thì họ tự đặt", "Leave empty and they set it"), wrong = !pwOk)
                if (!pwOk) Muted(tr("Từ 4 ký tự.", "At least 4 characters."), Modifier.padding(horizontal = 6.dp), size = 13)
            }
            err?.let { ErrorText(it) }
        }
    }
}

/** Lời dặn gửi cho họ; chỉ lúc này mới nói chỗ vào. */
internal fun entryText(pw: String): String = if (pw.isNotEmpty()) tr(
    "Mở app Vipassana Bell khi có mạng, vào Cài đặt, giữ ngón tay vào chữ Cài đặt ở đầu màn 7 giây, rồi nhập mật khẩu: %s",
    "Open the Vipassana Bell app with internet on, go to Settings, hold a finger on the word Settings at the top for 7 seconds, then enter this password: %s").format(pw)
else tr(
    "Mở app Vipassana Bell khi có mạng, vào Cài đặt, giữ ngón tay vào chữ Cài đặt ở đầu màn 7 giây, rồi tự đặt mật khẩu của bạn.",
    "Open the Vipassana Bell app with internet on, go to Settings, hold a finger on the word Settings at the top for 7 seconds, then set your own password.")

internal fun share(ctx: android.content.Context, text: String) {
    runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Vừa cho phép một app chuông: gửi mật khẩu hay cách vào cho họ. */
@Composable
internal fun SentSheet(a: Chu.AppRow, pw: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AppSheet(tr("Đã cho phép", "Allowed"), onDismiss, footer = {
        PrimaryButton(if (pw.isNotEmpty()) tr("Gửi cho họ", "Send it to them") else tr("Gửi cách vào", "Send how to enter"), { share(ctx, entryText(pw)); onDismiss() })
        OutlineButton(tr("Để sau", "Later"), onDismiss)
    }) {
        val p = Modifier.padding(horizontal = 6.dp)
        if (pw.isNotEmpty()) {
            Muted(tr("Mật khẩu vào của %s", "Entry password for %s").format(a.label), p)
            Text(pw, Modifier.fillMaxWidth(), color = pal.title, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Muted(tr("Họ mở Cài đặt, giữ chữ Cài đặt 7 giây, rồi nhập mật khẩu này. Lời dặn được gửi kèm.", "They open Settings, hold the word Settings for 7 seconds, then enter this password. The instructions are sent with it."), p)
        } else {
            Muted(tr("Bạn chưa đặt mật khẩu. Họ mở Cài đặt, giữ chữ Cài đặt 7 giây, rồi tự đặt mật khẩu.", "You have not set a password. They open Settings, hold the word Settings for 7 seconds, then set their own."), p)
            Muted(tr("Nhắc họ làm sớm: ai vào trước thì người đó đặt mật khẩu.", "Remind them to do it soon: whoever enters first sets the password."), p)
        }
    }
}
