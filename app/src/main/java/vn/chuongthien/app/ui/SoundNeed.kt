package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.Lang
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.MissingSounds
import vn.chuongthien.app.data.Need
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.tr
import java.time.LocalDate

/** Hỏi tải nhạc cho một mẫu (1.6c, B9): đặt từ bất cứ màn nào, [SoundAskHost] ở gốc app hiện bảng nên đóng màn cũ vẫn còn. */
object SoundAsk {
    /** [added]: vừa thêm mẫu này; [after]: chạy khi bảng đóng (hiện nút Hoàn tác, để bảng khỏi che mất). */
    data class Req(val program: Program, val need: Need, val added: Boolean, val after: () -> Unit)

    val req = kotlinx.coroutines.flow.MutableStateFlow<Req?>(null)

    /** Mẫu đủ nhạc thì chạy [after] luôn, không hỏi. */
    suspend fun ask(ctx: Context, programId: Long, added: Boolean = false, after: () -> Unit = {}) {
        val p = AppDb.get(ctx).programs().get(programId)
        val n = if (p == null) null else Need.of(ctx, p)
        if (p == null || n == null || n.missing.isEmpty()) after() else req.value = Req(p, n, added, after)
    }
}

@Composable
fun SoundAskHost() {
    val ctx = LocalContext.current
    val r = SoundAsk.req.collectAsState(UiMain).value ?: return
    val close = { SoundAsk.req.value = null; r.after() }
    AppSheet(tr("Tải nhạc cho mẫu này?", "Download sounds for this template?"), close, footer = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(tr("Để sau", "Later"), close, Modifier.weight(1f))
            PrimaryButton(tr("Tải nhạc", "Download"), { MissingSounds.want(ctx, r.program.id); close() }, Modifier.weight(1f))
        }
    }) {
        Muted(
            (if (r.added) tr("Đã thêm %s. ", "Added %s. ").format(r.program.label) else "") +
                tr("Mẫu %s dùng %s chưa có trên máy", "%s uses %s not on this phone yet").format(r.program.label, songs(r.need.missing.size)) +
                (if (r.need.bytes > 0) tr(", khoảng %s", ", about %s").format(Library.size(r.need.bytes)) else "") + ".", size = 14,
        )
        NetLine()
        Muted(tr("Chưa tải thì đến giờ app phát 1 tiếng chuông thay cho bài nhạc.", "Until then the app plays 1 bell strike instead of the song."), size = 14)
    }
}

internal fun songs(n: Int) = tr("%d bài nhạc", if (n == 1) "1 song" else "%d songs").format(n)

/** Đang Wi-Fi hay dữ liệu di động (di động thì nhắc tốn phí). */
@Composable
internal fun NetLine() {
    val ctx = LocalContext.current
    val metered = remember { Library.metered(ctx) }
    StatusLine(if (metered) tr("Đang dùng dữ liệu di động, tải có thể tốn phí", "On mobile data; downloading may cost money") else tr("Đang có Wi-Fi", "On Wi-Fi"), ok = !metered, bad = metered)
}

/** Nhạc còn thiếu của [p]; tự tính lại khi tải xong từng bài, khi chuông của mẫu đổi. Null: chưa tính xong. */
@Composable
internal fun rememberNeed(p: Program?, key: Any? = Unit): Need? {
    val ctx = LocalContext.current
    val tones by remember { AppDb.get(ctx).ringtones().observeAll() }.collectAsState(emptyList(), UiMain)
    val busy = Library.active.collectAsState(UiMain).value.keys
    var n by remember(p?.id) { mutableStateOf<Need?>(null) }
    MainEffect(p, key, tones, busy) { n = p?.let { Need.of(ctx, it) } }
    return n
}

/** Dòng dưới một mẫu trong danh sách (mẫu 51.2, 51.3): thiếu bao nhiêu bài, hoặc đang tải tới đâu. */
@Composable
internal fun NeedLine(p: Program, bells: Any?) {
    val ctx = LocalContext.current
    val n = rememberNeed(p, bells) ?: return
    if (n.missing.isEmpty()) return
    val dl by Library.active.collectAsState(UiMain)
    val busy = n.missing.any { r -> r.remoteKey?.let { k -> dl[k]?.let { it.error == null } } == true }
    if (busy) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
        Muted(tr("Đang tải nhạc %d/%d bài", "Downloading %d/%d songs").format(n.total - n.missing.size, n.total), size = 13)
        LinearProgressIndicator({ (n.total - n.missing.size).toFloat() / n.total }, Modifier.weight(1f).padding(start = 10.dp).height(5.dp).clip(CircleShape), color = pal.fab, trackColor = pal.swOff, gapSize = 0.dp, drawStopIndicator = {})
    } else StatusLine(tr("Thiếu %s", "%s missing").format(songs(n.missing.size)), tr("Tải ngay", "Download now"), Modifier.padding(start = 14.dp, end = 4.dp).testTag("need-${p.id}"), bad = true) {
        // Dữ liệu di động thì mở bảng có lời nhắc tốn phí; Wi-Fi thì tải luôn.
        if (Library.metered(ctx)) SoundAsk.req.value = SoundAsk.Req(p, n, false) {} else MissingSounds.want(ctx, p.id)
    }
}

/** "Cần từ 6:30 sáng mai" (mẫu 52.1). */
internal fun firstUse(at: Long): String {
    val d = LocalDate.ofEpochDay(at / 1440)
    val t = Courses.hhmm((at % 1440).toInt())
    val today = LocalDate.now()
    return when (d) {
        today -> tr("%s hôm nay", "%s today").format(t)
        today.plusDays(1) -> tr("%s ngày mai", "%s tomorrow").format(t)
        else -> tr("%s ngày %s", "%s on %s").format(t, Lang.dm(d))
    }
}

/** Khung báo thiếu nhạc khi chọn khóa để bắt đầu hay xếp lịch (mẫu 52.1). [first]: ngày đầu của khóa (epochDay). */
@Composable
internal fun NeedCard(p: Program, n: Need, first: Long) {
    if (n.missing.isEmpty()) return
    val ctx = LocalContext.current
    val dl by Library.active.collectAsState(UiMain)
    val busy = n.missing.any { r -> r.remoteKey?.let { k -> dl[k]?.let { it.error == null } } == true }
    var ask by remember { mutableStateOf(false) }
    var at by remember { mutableStateOf<Long?>(null) }
    MainEffect(p, n, first) { at = n.firstUse(ctx, p, first) }
    val shape = RoundedCornerShape(18.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, if (busy) pal.line2 else pal.danger, shape).padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp).testTag("need-card"), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if (busy) tr("Đang tải nhạc, còn %d bài", "Downloading, %d songs left").format(n.missing.size) else tr("Thiếu %s", "%s missing").format(songs(n.missing.size)),
                color = if (busy) pal.ink else pal.danger, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            val more = listOfNotNull(n.bytes.takeIf { it > 0 }?.let { Library.size(it) }, at?.let { tr("Cần từ %s", "Needed from %s").format(firstUse(it)) })
            if (more.isNotEmpty()) Muted(more.joinToString(". ") + ".", size = 13)
        }
        if (!busy) Box(Modifier.clip(CircleShape).background(pal.chip).clickable(role = Role.Button) { if (Library.metered(ctx)) ask = true else MissingSounds.want(ctx, p.id) }
            .heightIn(min = 44.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { Text(tr("Tải ngay", "Download now"), color = pal.onChip, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
    }
    if (ask) AppDialog(tr("Đang dùng dữ liệu di động", "Using mobile data"), { ask = false }, confirm = tr("Vẫn tải", "Download anyway"), dismiss = tr("Để sau", "Later"),
        onConfirm = { ask = false; MissingSounds.want(ctx, p.id) }) {
        Muted(tr("Tải bằng dữ liệu di động có thể tốn phí. Có Wi-Fi thì app tự tải trước giờ cần.", "Downloading over mobile data may cost money. On Wi-Fi the app downloads by itself."))
    }
}

/** Nút "✓ Đã tải" / "Tải về" của mẫu có sẵn (mẫu 50). */
@Composable
internal fun PresetButton(have: Boolean, onClick: () -> Unit) = Row(
    Modifier.clip(CircleShape).then(if (have) Modifier.border(1.dp, pal.line2, CircleShape) else Modifier.background(pal.chip))
        .clickable(role = Role.Button, onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (have) Icon(Ico.Check, null, Modifier.padding(end = 6.dp).size(15.dp), tint = pal.ink2)
    Text(if (have) tr("Đã tải", "Added") else tr("Tải về", "Add"), color = if (have) pal.ink2 else pal.onChip, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}
