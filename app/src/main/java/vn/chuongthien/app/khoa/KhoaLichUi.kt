package vn.chuongthien.app.khoa

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.Hours
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Một bài trong lịch, trông như một chuông trong ngày: giờ, tên, độ dài, công tắc. [over]: số phút chồng lên bài trước. */
@Composable
internal fun MucRow(x: Muc, b: Bai?, over: Int, lack: Boolean, tag: String, past: Boolean = false, now: Boolean = false, onToggle: ((Boolean) -> Unit)? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (now) pal.chip else pal.surface).border(1.dp, if (over > 0) pal.danger else pal.edge, shape).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 58.dp).padding(start = 14.dp, end = 10.dp, top = 5.dp, bottom = 5.dp).testTag(tag).alpha(if (x.off || past) 0.72f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(Hours.hm(x.t), Modifier.widthIn(min = 56.dp), color = if (now) pal.onChip else if (x.off || past) pal.ink2 else pal.title, maxLines = 1,
            style = TextStyle(fontSize = 18.5.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"))
        Column(Modifier.weight(1f).padding(start = 8.dp, end = 6.dp)) {
            Text(b?.title ?: tr("Bài đã xóa", "Deleted track"), color = if (now) pal.onChip else pal.ink, fontSize = 14.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
            Muted(if (lack) tr("Chưa tải", "Not downloaded") else "♪ " + clockText(b?.ms ?: 0) + if (x.off) tr(" · đang tắt", " · off") else "", size = 12, color = if (lack) pal.danger else if (now) pal.onChip else pal.ink2)
            if (over > 0) Text(tr("Chồng %d phút với bài trước", "Overlaps the previous one by %d min").format(over), color = pal.danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        if (onToggle != null) AppSwitch(!x.off, onToggle)
    }
}

/** Tóm tắt một thời khóa biểu: "8 bài, từ 09:00 đến 16:45". */
internal fun aboutTkb(t: Tkb, days: Int, ms: (String) -> Long): String {
    val l = t.use.map { d -> d.filter { !it.off } }
    val n = l.sumOf { it.size }
    val d = l.firstOrNull { it.isNotEmpty() } ?: return tr("Chưa có bài nào", "No tracks yet")
    return if (days > 1) tr("%d ngày, %d bài", "%d days, %d tracks").format(days, n)
    else tr("%d bài, từ %s đến %s", "%d tracks, %s to %s").format(n, Hours.hm(d.minOf { it.t }), Hours.hm(d.maxOf { it.t + Lich.minutes(ms(it.b)) }))
}

private enum class Sh { PICK, ADD, START, MENU, NAME, RESET, DROP, END, GET, NEED, PERM }

/** Lịch của khóa (Mẫu 40, 41): thời khóa biểu, các bài trong ngày, file âm thanh và nút bắt đầu. [onSoan]: chỉ máy chủ có. */
@Composable
internal fun LichView(k: KhoaHoc, day: Int, onDay: (Int) -> Unit, undo: UndoState, onBack: () -> Unit, onSoan: (() -> Unit)?, onQuyen: () -> Unit = {}, onStart: (Int) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val tick by Khoa.tick.collectAsState(UiMain)
    val loading by KhoaFile.loading.collectAsState(UiMain)
    val items = k.day(day)
    val ms: (String) -> Long = { k.find(it)?.ms ?: 0 }
    var sheet by remember { mutableStateOf<Sh?>(null) }
    /** Chỗ của bài đang sửa; bằng số bài là thêm bài mới. */
    var edit by remember { mutableIntStateOf(-1) }
    var files by remember { mutableStateOf(false) }
    val ready = remember(k, tick, loading == null) { k.bai.filter { KhoaFile.has(ctx, it) }.map { it.id }.toSet() }
    val lack = remember(k, tick, loading == null) { KhoaFile.missing(ctx, k) }
    val broken by KhoaFile.failed.collectAsState(UiMain)
    val need = items.filter { x -> !x.off && !KhoaFile.playable(ctx, x.b) }.distinctBy { it.b }
    val holding = !BuildConfig.REMOTE && KhoaRun.active(ctx)

    fun push() { scope.launch(UiMain) { Khoa.push(ctx) } }
    fun fresh() = Khoa.list(ctx).firstOrNull { it.id == k.id }
    /** Trả lịch của thời khóa biểu như lúc [old]. */
    fun back(old: KhoaHoc) {
        Khoa.pick(ctx, old, old.cur.id)
        if (old.mine == null && !old.cur.own) fresh()?.let { Khoa.resetMine(ctx, it) }
        fresh()?.let { Khoa.saveMine(ctx, it, old.use) }
        push()
    }
    fun put(l: List<Muc>, said: String? = null) {
        val old = k
        Khoa.saveMine(ctx, k, k.use.pad(k.days).with(day, l)); push()
        if (said != null) undo.offer(UndoState.Item(said, undo = { back(old) }))
    }
    // Mỗi lần vào khóa mà còn thiếu nhạc thì hỏi, không tự tải (Mẫu 119.1). Đã cho tự tải thì tải tiếp khi có Wi-Fi.
    MainEffect(k.id) {
        if (KhoaFile.missing(ctx, k).isEmpty() || KhoaFile.loading.value != null) return@MainEffect
        if (KhoaFile.auto(ctx, k)) { if (!Library.metered(ctx)) KhoaFile.start(ctx, k) else KhoaFile.wait(ctx, k) }
        else if (sheet == null) sheet = Sh.GET
    }
    MainEffect(k.id, tick) { if (Khoa.lost(ctx, k)) undo.offer(UndoState.Item(tr("Thời khóa biểu bạn chọn đã bị xóa, đang dùng %s", "Your timetable was removed; now using %s").format(k.tkb[0].title), undo = {})) }

    Column(Modifier.fillMaxSize()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onBack, k.name) { IconBtn(Ico.More, tr("Tùy chọn của khóa", "Course options"), { sheet = Sh.MENU }, tint = pal.ink) }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            item(key = "wake") { WakeNote(onQuyen) }
            item(key = "tkb") {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(18.dp)).background(pal.surface2).clickable(role = Role.Button) { sheet = Sh.PICK }.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp).testTag("tkb"),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ico.Hist, null, Modifier.size(22.dp), tint = pal.title)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Muted(tr("Thời khóa biểu", "Timetable"), size = 12)
                        Text(k.cur.title, color = pal.title, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Icon(Ico.Down, null, Modifier.size(20.dp), tint = pal.title)
                }
            }
            if (holding) item(key = "nghi") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.dangerBg).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Chuông của máy vẫn đang nghỉ", "The phone's bells are still off"), Modifier.weight(1f), color = pal.danger, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    LinkText(tr("Kết thúc khóa", "End the course")) { sheet = Sh.END }
                }
            }
            if (Khoa.newer(ctx, k)) item(key = "moi") {
                Row(Modifier.fillMaxWidth().padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Muted(tr("Có lịch mặc định mới", "There is a new default schedule"), Modifier.weight(1f))
                    LinkText(tr("Đặt về mặc định", "Reset to default")) { sheet = Sh.RESET }
                }
            }
            if (k.days > 1) item(key = "ngay") { DayBar(day, k.days, { k.day(it).size }, onDay) }
            if (items.isEmpty()) item(key = "trong") { Muted(tr("Chưa có bài nào. Bấm + để thêm.", "No tracks yet. Tap + to add one."), Modifier.padding(16.dp)) }
            itemsIndexed(items) { i, x ->
                MucRow(x, k.find(x.b), Lich.overlap(items, i, ms), !KhoaFile.playable(ctx, x.b), "bai-$i", onToggle = { on -> put(items.with(i, x.copy(off = !on))) }) { edit = i }
            }
            item(key = "file") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.surface).clickable(role = Role.Button) { files = !files }.heightIn(min = 48.dp).padding(horizontal = 14.dp).testTag("files"), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("File âm thanh", "Audio files") + " · ", color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (lack.isEmpty()) tr("%d file", "%d files").format(k.bai.size) else tr("thiếu %d file", "%d missing").format(lack.size), Modifier.weight(1f), color = if (lack.isEmpty()) pal.ink2 else pal.danger, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (files) tr("Ẩn", "Hide") else tr("Hiện", "Show"), color = pal.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Icon(Ico.Down, null, Modifier.padding(start = 4.dp).size(16.dp), tint = pal.title)
                }
            }
            if (files) item(key = "files") {
                SheetGroup { k.bai.forEachIndexed { i, b ->
                    if (i > 0) HorizontalDivider(color = pal.line)
                    FileRow(b, b.id in ready, loading?.takeIf { it.now == b.id }?.pct) { fetchOne(ctx, b) }
                } }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val l = loading
            if (lack.isNotEmpty() || l != null) Column(Modifier.fillMaxWidth().padding(start = 6.dp).testTag("tai")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            l != null -> tr("Đang tải %d/%d, %d%%. Bạn cứ dùng app bình thường.", "Downloading %d/%d, %d%%. You can keep using the app.").format(l.done + 1, l.total, ((l.done * 100 + l.pct) / l.total.coerceAtLeast(1)))
                            broken -> tr("Chưa tải xong, còn %d bài. Kiểm tra mạng rồi thử lại.", "Not finished, %d tracks left. Check the internet and try again.").format(lack.size)
                            else -> tr("Chưa tải %s", "Not downloaded: %s").format(amount(lack)) + if (Library.metered(ctx) && KhoaFile.choice(ctx, k.id) == KhoaFile.AUTO) tr(". Có Wi-Fi sẽ tự tải.", ". Downloads on Wi-Fi.") else ""
                        },
                        Modifier.weight(1f), color = if (l == null && broken) pal.danger else pal.ink2, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                    if (l == null) LinkText(if (broken) tr("Thử lại", "Try again") else tr("Tải về", "Download")) { if (Library.metered(ctx)) sheet = Sh.GET else KhoaFile.start(ctx, k) }
                }
                if (l != null) androidx.compose.material3.LinearProgressIndicator({ (l.done + l.pct / 100f) / l.total.coerceAtLeast(1) },
                    Modifier.fillMaxWidth().padding(top = 8.dp, end = 6.dp).height(6.dp), color = pal.gold, trackColor = pal.line, drawStopIndicator = {})
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(tr("Bắt đầu khóa thiền", "Start the course"), { sheet = if (need.isNotEmpty()) Sh.NEED else if (KhoaQuyen.lack(ctx).isNotEmpty()) Sh.PERM else Sh.START }, Modifier.weight(1f), enabled = (need.isEmpty() || loading == null) && items.any { !it.off }, icon = Ico.Play)
                Spacer(Modifier.width(10.dp))
                GoldFab("", { edit = items.size }, tr("Thêm chuông", "Add a bell"))
            }
        }
    }

    if (edit >= 0) {
        val old = items.getOrNull(edit)
        MucSheet(k.bai, items.filterIndexed { i, _ -> i != edit }, old ?: Lich.suggest(items, k.bai.firstOrNull()?.id.orEmpty(), ms), isNew = old == null, get = { fetchOne(ctx, it) },
            onDelete = if (old == null) null else ({ edit = -1; put(items - old, tr("Đã xóa %s %s", "Deleted %s %s").format(Hours.hm(old.t), k.find(old.b)?.title.orEmpty())) }),
            onClose = { edit = -1 }) { x ->
            edit = -1
            if (x != old) put(((if (old == null) items else items - old) + x).sortedBy { it.t }, if (old == null) tr("Đã thêm %s", "Added %s").format(Hours.hm(x.t)) else tr("Đã đổi %s", "Changed %s").format(Hours.hm(x.t)))
        }
    }
    when (sheet) {
        Sh.PICK -> TkbSheet(k, ms, { sheet = null }, onAdd = { sheet = Sh.ADD }) { sheet = null; if (it != k.cur.id) Khoa.pick(ctx, k, it) }
        Sh.ADD -> AddTkbSheet(listOf(k.cur), k.tkb.map { it.title }, ms, tr("Chỉ có trên điện thoại này.", "Only on this phone."), { sheet = null }) { name, l ->
            sheet = null
            val old = k
            val id = Khoa.addTkb(ctx, k, name, l); push()
            undo.offer(UndoState.Item(tr("Đã thêm %s", "Added %s").format(name), undo = { fresh()?.let { Khoa.dropTkb(ctx, it, id); Khoa.pick(ctx, it, old.cur.id) }; push() }))
        }
        Sh.GET -> GetSheet(k, tr("Tải âm thanh cho %s?", "Download the audio for %s?").format(k.name), lack, null) { sheet = null }
        Sh.NEED -> GetSheet(k, tr("Tải xong mới bắt đầu được", "Download first, then start"), lack, need) { sheet = null }
        Sh.PERM -> AppSheet(tr("Âm thanh có thể bị ngắt", "The audio may stop"), { sheet = null }, footer = {
            PrimaryButton(tr("Bật ngay", "Turn on now"), { sheet = null; onQuyen() })
            OutlineButton(tr("Vẫn bắt đầu", "Start anyway"), { sheet = Sh.START })
        }) { Muted(KhoaQuyen.lack(ctx).firstOrNull()?.risk.orEmpty() + " " + tr("Bật một lần là xong.", "You only do this once."), Modifier.padding(horizontal = 6.dp)) }
        Sh.START -> StartSheet(k, { sheet = null }) { m -> sheet = null; if (m == Run.DONG && !BuildConfig.REMOTE) awake(ctx); onStart(m) }
        Sh.MENU -> AppSheet(k.name, { sheet = null }) {
            val flip = LocalFlip.current
            if (items.isNotEmpty()) {
                Muted(tr("Bắt đầu lúc, các bài dời theo", "Start time; all tracks move with it"), Modifier.padding(horizontal = 6.dp), size = 13)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(pal.surface).border(1.dp, pal.edge, RoundedCornerShape(22.dp)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StepKey("−5", Ico.Prev, tr("Sớm hơn 5 phút", "5 minutes earlier"), 64.dp, items.first().t >= 5) { put(Lich.shift(items, -5)) }
                    Text(Hours.hm(items.first().t), Modifier.weight(1f).testTag("dau"), color = pal.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    StepKey("+5", Ico.Next, tr("Muộn hơn 5 phút", "5 minutes later"), 64.dp, items.last().t + 5 <= Lich.LAST) { put(Lich.shift(items, 5)) }
                }
            }
            SheetGroup {
                if (Khoa.edited(k)) { SheetRow(tr("Đặt về lịch mặc định", "Reset to the default schedule"), { sheet = Sh.RESET }, Ico.Hist); HorizontalDivider(color = pal.line) }
                if (k.cur.own) {
                    SheetRow(tr("Đổi tên thời khóa biểu", "Rename the timetable"), { sheet = Sh.NAME }, Ico.Edit); HorizontalDivider(color = pal.line)
                    SheetRow(tr("Xóa thời khóa biểu này", "Delete this timetable"), { sheet = Sh.DROP }, Ico.Trash); HorizontalDivider(color = pal.line)
                }
                SheetRow(tr("Đổi nền sáng, tối", "Light or dark"), { flip() }, Ico.Theme)
            }
            if (onSoan != null) SheetGroup { SheetRow(tr("Soạn khóa", "Edit course"), { sheet = null; onSoan() }, Ico.Edit, tr("Sửa cho mọi máy được cấp", "Changes every allowed phone")) }
        }
        Sh.NAME -> NameTkbSheet(k.cur.title, k.tkb.filter { it.id != k.cur.id }.map { it.title }, { sheet = null }) { n -> sheet = null; Khoa.putTkb(ctx, k, k.cur.copy(name = n)); push() }
        Sh.DROP -> { val t = k.cur
            sheet = null
            Khoa.dropTkb(ctx, k, t.id); push()
            undo.offer(UndoState.Item(tr("Đã xóa %s", "Deleted %s").format(t.title), undo = { fresh()?.let { Khoa.putTkb(ctx, it, t) }; push() }))
        }
        Sh.RESET -> ResetDialog(k) { sheet = null }
        Sh.END -> EndDialog({ sheet = null }) { sheet = null; KhoaRun.finish(ctx); onBack() }
        null -> {}
    }
}

/** "5 bài, 168 MB". */
internal fun amount(l: List<Bai>) = tr("%d bài, %s", "%d tracks, %s").format(l.size, Library.size(l.sumOf { it.size }))

/**
 * Hỏi tải âm thanh (Mẫu 119.1, 119.3). [need] khác null: đang bấm Bắt đầu mà bài của hôm nay chưa đủ. Dùng dữ liệu di động thì nói rõ và
 * đưa cách đợi Wi-Fi lên trước. Bấm Để sau hay vuốt bảng xuống thì app không tự tải ngầm.
 */
@Composable
private fun GetSheet(k: KhoaHoc, title: String, lack: List<Bai>, need: List<Muc>?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val metered = remember { Library.metered(ctx) }
    val later = { if (need == null) KhoaFile.choose(ctx, k.id, KhoaFile.LATER); onClose() }
    AppSheet(if (metered && need == null) tr("Tải bằng 4G?", "Download over mobile data?") else title, later, footer = {
        if (metered) PrimaryButton(tr("Đợi có Wi-Fi rồi tự tải", "Wait for Wi-Fi, then download"), { KhoaFile.wait(ctx, k); onClose() })
        if (metered) OutlineButton(tr("Tải luôn bằng 4G", "Download over mobile data now"), { KhoaFile.start(ctx, k); onClose() })
        else PrimaryButton(tr("Tải ngay", "Download now"), { KhoaFile.start(ctx, k); onClose() })
        OutlineButton(if (need != null) tr("Chưa bắt đầu", "Not yet") else tr("Để sau", "Later"), later)
    }) {
        Muted(when {
            need != null -> tr("Còn %s của hôm nay chưa có trên máy.", "%s for today are not on this phone yet.").format(amount(need.mapNotNull { k.find(it.b) }.distinctBy { it.id })) + if (metered) " " + tr("Máy đang dùng 4G, tải luôn sẽ trừ vào gói mạng.", "You are on mobile data; downloading now uses your data plan.") else ""
            metered -> tr("%s sẽ trừ vào gói mạng của bạn.", "%s will use your data plan.").format(amount(lack))
            else -> tr("%s. Máy đang dùng Wi-Fi. Để sau thì vẫn xem và sửa lịch được.", "%s. You are on Wi-Fi. If you choose Later you can still view and edit the schedule.").format(amount(lack))
        }, Modifier.padding(horizontal = 6.dp))
    }
}

/** Một file: tên bài là dòng chính, tên file gốc và độ dài chữ nhỏ; bên phải là dấu đã có hoặc nút Tải về. */
@Composable
private fun FileRow(b: Bai, has: Boolean, pct: Int?, onGet: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(b.title, color = pal.ink, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
            Muted(b.file + " · " + clockText(b.ms), size = 12)
        }
        when {
            has -> Icon(Ico.Check, tr("Đã có trên máy", "On this phone"), Modifier.padding(horizontal = 10.dp).size(18.dp), tint = pal.ink2)
            pct != null -> Text("$pct%", Modifier.padding(horizontal = 10.dp), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            else -> SmallPill(tr("Tải về", "Download"), onGet, Modifier.padding(start = 8.dp), bg = pal.surface2, fg = pal.ink)
        }
    }
}

/** Bảng chọn giờ có bốn phím bước. */
@Composable
private fun TimeKeys(t: Int, big: Int, small: Int, onStep: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(pal.surface).border(1.dp, pal.edge, RoundedCornerShape(22.dp)).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable fun key(n: Int) = StepKey(if (n > 0) "+$n" else "−${-n}", if (n > 0) Ico.Next else Ico.Prev,
            (if (n > 0) tr("Muộn hơn %d phút", "%d minutes later") else tr("Sớm hơn %d phút", "%d minutes earlier")).format(kotlin.math.abs(n)), 48.dp) { onStep(n) }
        key(-big); key(-small)
        Text(Hours.hm(t), Modifier.weight(1f).testTag("gio"), color = pal.title, fontSize = if (Hours.h12) 24.sp else 33.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1)
        key(small); key(big)
    }
}

@Composable
private fun PickRow(title: String, sub: String, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 58.dp).padding(horizontal = 14.dp, vertical = 8.dp).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.ink, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
            if (sub.isNotEmpty()) Muted(sub, size = 12)
        }
        Icon(Ico.Down, null, Modifier.size(20.dp), tint = pal.ink2)
    }
}

/**
 * Bảng Sửa chuông, dùng chung cho lịch của khóa, lịch hôm nay lúc đang chạy và trang Soạn khóa. [others]: các bài khác trong ngày, để báo chồng giờ.
 * [get]: tải một bài còn thiếu; null là không có nút tải.
 */
@Composable
internal fun MucSheet(bai: List<Bai>, others: List<Muc>, x: Muc, isNew: Boolean, get: ((Bai) -> Unit)?, onDelete: (() -> Unit)?, onClose: () -> Unit, note: String? = null, onSave: (Muc) -> Unit) {
    val ctx = LocalContext.current
    val tick by Khoa.tick.collectAsState(UiMain)
    val loading by KhoaFile.loading.collectAsState(UiMain)
    val run by KhoaRun.state.collectAsState(UiMain)
    var t by remember { mutableIntStateOf(x.t) }
    var id by remember { mutableStateOf(x.b) }
    var pick by remember { mutableStateOf(false) }
    val b = bai.firstOrNull { it.id == id }
    val ok = remember(id, tick, loading == null) { KhoaFile.playable(ctx, id) }
    if (pick) {
        AppSheet(tr("Chọn bài", "Choose a track"), { pick = false }) {
            if (bai.isEmpty()) Muted(tr("Chưa có file âm thanh nào.", "No audio files yet."))
            else SheetGroup { bai.forEachIndexed { i, y ->
                if (i > 0) HorizontalDivider(color = pal.line)
                BaiRow(y.title, clockText(y.ms), null, y.id == id, right = if (get == null || remember(tick, loading == null) { KhoaFile.playable(ctx, y.id) }) null else ({
                    if (loading?.now == y.id) Text("${loading?.pct}%", color = pal.ink2, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    else SmallPill(tr("Tải về", "Download"), { get(y) }, bg = pal.surface2, fg = pal.ink)
                })) { id = y.id; pick = false }
            } }
        }
        return
    }
    AppSheet(if (isNew) tr("Thêm chuông", "Add a bell") else tr("Sửa chuông", "Edit bell"), onClose, footer = { PrimaryButton(tr("Lưu", "Save"), { onSave(x.copy(t = t, b = id)) }, enabled = b != null) }) {
        if (note != null) Muted(note, Modifier.padding(horizontal = 6.dp))
        TimeKeys(t, 5, 1) { t = (t + it).coerceIn(0, Lich.LAST) }
        val all = (others + Muc(t, id)).sortedBy { it.t }
        val at = all.indexOfLast { it.t == t && it.b == id }
        val ms: (String) -> Long = { y -> bai.firstOrNull { it.id == y }?.ms ?: 0 }
        val over = maxOf(Lich.overlap(all, at, ms), if (at + 1 < all.size) Lich.overlap(all, at + 1, ms) else 0)
        if (over > 0) ErrorText(tr("Chồng %d phút với bài khác.", "Overlaps another track by %d min.").format(over))
        Muted(tr("Bài phát", "Track"), Modifier.padding(horizontal = 6.dp), size = 13)
        PickRow(b?.title ?: tr("Chọn bài", "Choose a track"), b?.let { clockText(it.ms) }.orEmpty(), "bai-phat") { pick = true }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (b != null && !ok && get != null) OutlineButton(if (loading?.now == b.id) tr("Đang tải %d%%", "Downloading %d%%").format(loading?.pct ?: 0) else tr("Tải về", "Download"), { get(b) }, Modifier.weight(1f), enabled = loading == null)
            else PreviewButton(id, ok && run?.st != St.PLAY, Modifier.weight(1f))
            if (onDelete != null) OutlineButton(tr("Xóa chuông", "Delete bell"), onDelete, Modifier.weight(1f), danger = true, icon = Ico.Trash)
        }
    }
}

/** Một bài để chọn: chấm tròn bên trái (hay bên phải khi có giờ), tên, độ dài. */
@Composable
internal fun BaiRow(title: String, len: String, time: String?, on: Boolean, now: Boolean = false, right: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val c = if (now) pal.onChip else pal.ink
    Row(Modifier.fillMaxWidth().background(if (now) pal.chip else androidx.compose.ui.graphics.Color.Transparent).clickable(role = Role.RadioButton, onClick = onClick).heightIn(min = 50.dp).padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable fun dot() = Box(Modifier.size(20.dp).clip(CircleShape).border(if (on) 6.dp else 2.dp, if (on) pal.primary else pal.ink2, CircleShape))
        if (time == null) { dot(); Spacer(Modifier.width(12.dp)) } else Text(time, Modifier.widthIn(min = 52.dp), color = c, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Column(Modifier.weight(1f)) {
            Text(title, color = c, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
            if (time == null) Muted(len, size = 12)
        }
        if (right != null) { Spacer(Modifier.width(8.dp)); right() }
        if (time != null) { Text(len, Modifier.padding(horizontal = 10.dp), color = if (now) pal.onChip else pal.ink2, fontSize = 13.sp); dot() }
    }
}

/** Nghe thử một bài đã tải; đóng bảng hay đổi bài thì im. */
@Composable
private fun PreviewButton(id: String, enabled: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    var mp by remember { mutableStateOf<MediaPlayer?>(null) }
    var src by remember { mutableStateOf<KhoaFile.Source?>(null) }
    fun stop() { mp?.let { p -> runCatching { p.stop() }; p.release() }; mp = null; runCatching { src?.close() }; src = null }
    DisposableEffect(id, enabled) { onDispose { stop() } }
    OutlineButton(if (mp != null) tr("Dừng", "Stop") else tr("Nghe thử", "Listen"), {
        if (mp != null) stop() else KhoaFile.source(ctx, id)?.let { s ->
            src = s
            try {
                mp = MediaPlayer().apply {
                    setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    setDataSource(s); setOnPreparedListener { it.start() }; setOnCompletionListener { stop() }; setOnErrorListener { _, _, _ -> stop(); true }
                    prepareAsync()
                }
            } catch (e: Exception) { stop() }
        }
    }, modifier, enabled = enabled, icon = if (mp != null) Ico.Pause else Ico.Play)
}

@Composable
private fun TkbSheet(k: KhoaHoc, ms: (String) -> Long, onDismiss: () -> Unit, onAdd: () -> Unit, onPick: (String) -> Unit) =
    AppSheet(tr("Chọn thời khóa biểu", "Choose a timetable"), onDismiss, footer = { OutlineButton(tr("Thêm thời khóa biểu", "Add a timetable"), onAdd, icon = Ico.Plus, enabled = k.tkb.size < Khoa.TKB_MAX) }) {
        k.tkb.forEach { t -> RadioCard(t.id == k.cur.id, t.title, aboutTkb(t, k.days, ms) + if (t.own) tr(" · Bạn thêm", " · Added by you") else "") { onPick(t.id) } }
    }

/** [from]: các cái chép được, nhiều hơn một thì cho chọn. [note]: dòng cuối, nói cái mới nằm ở đâu. */
@Composable
internal fun AddTkbSheet(from: List<Tkb>, names: List<String>, ms: (String) -> Long, note: String, onDismiss: () -> Unit, onCreate: (String, List<List<Muc>>) -> Unit) {
    var src by remember { mutableStateOf(from[0]) }
    var pick by remember { mutableStateOf(false) }
    val first = Lich.first(src.use)
    var at by remember(src.id) { mutableIntStateOf(((first ?: 540) - 15).coerceAtLeast(0)) }
    var typed by remember { mutableStateOf<String?>(null) }
    val name = typed ?: Tkb.nameFor(at)
    val same = names.any { it.trim().equals(name.trim(), ignoreCase = true) }
    val l = if (first == null) src.use else Lich.startAt(src.use, at)
    if (pick) { AppSheet(tr("Chép từ", "Copy from"), { pick = false }) { from.forEach { t -> RadioCard(t.id == src.id, t.title, null) { src = t; pick = false } } }; return }
    AppSheet(tr("Thêm thời khóa biểu", "Add a timetable"), onDismiss, footer = { PrimaryButton(tr("Tạo", "Create"), { onCreate(name.trim(), l) }, enabled = name.isNotBlank() && !same) }) {
        if (from.size == 1) Muted(tr("Chép từ %s.", "Copied from %s.").format(src.title), Modifier.padding(horizontal = 6.dp))
        else { Muted(tr("Chép từ", "Copy from"), Modifier.padding(horizontal = 6.dp), size = 13); PickRow(src.title, "", "chep") { pick = true } }
        if (first != null) {
            Muted(tr("Bài đầu bắt đầu lúc", "First track starts at"), Modifier.padding(horizontal = 6.dp), size = 13)
            TimeKeys(at, 15, 5) { at = (at + it).coerceIn(0, Lich.LAST) }
        }
        KField(tr("Tên", "Name"), name, { typed = it.take(60) }, wrong = same)
        if (same) ErrorText(tr("Đã có thời khóa biểu tên này.", "A timetable with this name already exists."))
        val i = l.indexOfFirst { d -> Lich.bad(d, ms) >= 0 }
        if (i >= 0) ErrorText(tr("Bài lúc %s bị chồng giờ, tạo xong bạn sửa lại.", "The track at %s overlaps; fix it after creating.").format(Hours.hm(l[i][Lich.bad(l[i], ms)].t)))
        Muted(tr("Các bài buổi sáng dời theo, buổi chiều giữ nguyên.", "Morning tracks move with it; the afternoon stays the same.") + " " + note, Modifier.padding(horizontal = 6.dp), size = 13)
    }
}

@Composable
internal fun NameTkbSheet(now: String, others: List<String>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var n by remember { mutableStateOf(now) }
    val same = others.any { it.trim().equals(n.trim(), ignoreCase = true) }
    AppSheet(tr("Đổi tên thời khóa biểu", "Rename the timetable"), onDismiss, footer = { PrimaryButton(tr("Xong", "Done"), { onSave(n.trim()) }, enabled = n.isNotBlank() && !same) }) {
        KField(tr("Tên", "Name"), n, { n = it.take(60) }, wrong = same)
        if (same) ErrorText(tr("Đã có thời khóa biểu tên này.", "A timetable with this name already exists."))
    }
}

@Composable
private fun StartSheet(k: KhoaHoc, onDismiss: () -> Unit, onStart: (Int) -> Unit) {
    var m by remember { mutableIntStateOf(Run.TAY) }
    AppSheet(tr("Bắt đầu khóa thiền", "Start the course"), onDismiss, footer = { PrimaryButton(tr("Bắt đầu", "Start"), { onStart(m) }) }) {
        if (k.tkb.size > 1) Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ico.Hist, null, Modifier.size(18.dp), tint = pal.ink)
            Text(tr("Thời khóa biểu: %s", "Timetable: %s").format(k.cur.title), Modifier.padding(start = 10.dp), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        ModeCards(m) { m = it }
        if (!BuildConfig.REMOTE) Muted(tr("Chuông bình thường của máy nghỉ tới khi bấm Kết thúc khóa, hoặc hết ngày.", "The phone's normal bells stop until you tap End the course, or until the day ends."), Modifier.padding(horizontal = 6.dp), size = 13)
    }
}

@Composable
internal fun ModeCards(m: Int, onPick: (Int) -> Unit) {
    RadioCard(m == Run.TAY, tr("Tự bấm", "By hand"), tr("Đến giờ app hiện bài, bạn bấm mới phát", "The app shows the track at its time; it plays when you tap")) { onPick(Run.TAY) }
    RadioCard(m == Run.DONG, tr("Tự động", "Automatic"), tr("Đến giờ app tự phát", "The app plays at the time by itself")) { onPick(Run.DONG) }
}

/** Sửa giờ các bài hôm nay khi đang chạy: chỉ đổi buổi này, lịch của khóa giữ nguyên. */
@Composable
internal fun FixView(r: Run, k: KhoaHoc?, undo: UndoState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var edit by remember { mutableIntStateOf(-1) }
    val ms: (String) -> Long = { k?.find(it)?.ms ?: 0 }
    val pend = if (r.idle) r.i else r.nxt
    fun put(l: List<Pair<Muc, Int>>, said: String) {
        val old = r
        KhoaRun.edit(ctx, l)
        // Bài đang phát thì để phát tiếp, chỉ trả lại lịch.
        undo.offer(UndoState.Item(said, undo = { KhoaRun.state.value?.let { n -> if (old.st == St.PLAY || n.st == St.PLAY) KhoaRun.edit(ctx, old.items.map { x -> x to n.items.indexOf(x) }) else KhoaRun.undo(ctx, old) } }))
    }
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onBack, tr("Các bài hôm nay", "Today's tracks"))
        Muted(tr("Sửa ở đây chỉ đổi hôm nay.", "Changes here are for today only."), Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            itemsIndexed(r.items) { i, x ->
                val now = i == r.i && r.st != St.END
                MucRow(x, k?.find(x.b), Lich.overlap(r.items, i, ms), !KhoaFile.playable(ctx, x.b), "bai-$i", past = i < pend && !now, now = now) { edit = i }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp).navigationBarsPadding(), Arrangement.End) { GoldFab("", { edit = r.items.size }, tr("Thêm chuông", "Add a bell")) }
    }
    if (edit >= 0) {
        val old = r.items.getOrNull(edit)
        val playing = old != null && edit == r.i && r.st == St.PLAY
        val rest = r.items.mapIndexed { i, x -> x to i }.filter { it.second != edit }
        val at = edit
        MucSheet(k?.bai.orEmpty(), rest.map { it.first }, old ?: Muc((KhoaRun.minuteAt(Khoa.clock()) + 5).coerceAtMost(Lich.LAST), k?.bai?.firstOrNull()?.id.orEmpty()), isNew = old == null, get = { fetchOne(ctx, it) },
            note = if (playing) tr("Bài này đang phát. Đổi giờ không ảnh hưởng tới bài đang phát.", "This track is playing. Changing the time does not affect it.") else null,
            onDelete = if (old == null || playing) null else ({ edit = -1; put(rest, tr("Đã xóa %s %s", "Deleted %s %s").format(Hours.hm(old.t), k?.find(old.b)?.title.orEmpty())) }),
            onClose = { edit = -1 }) { x ->
            edit = -1
            // Đang phát mà đổi sang bài khác thì là bài thêm mới, bài đang phát vẫn phát hết.
            if (x != old) put(rest + (x to if (old == null) -1 else at), if (old == null) tr("Đã thêm %s", "Added %s").format(Hours.hm(x.t)) else tr("Đã đổi %s", "Changed %s").format(Hours.hm(x.t)))
        }
    }
}
