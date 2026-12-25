package vn.chuongthien.app.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Bản 1.6c, B3 (Mẫu 73): các thay đổi chưa gửi, dùng chung cho Sửa app chuông và Soạn khóa. */

fun unsentText(n: Int) = tr("%d thay đổi chưa gửi", "%d unsent changes").format(n)

/** "14:30 → 14:00": cũ chữ thường, mới chữ đậm; chỉ có cũ (bị xóa) thì gạch ngang. */
@Composable
private fun OldNew(old: String?, new: String?, size: Int = 14, modifier: Modifier = Modifier) {
    if (old == null && new == null) return
    val ink = pal.ink; val soft = pal.ink2
    Text(buildAnnotatedString {
        if (old != null) withStyle(SpanStyle(color = soft, textDecoration = if (new == null) TextDecoration.LineThrough else null)) { append(old) }
        if (old != null && new != null) withStyle(SpanStyle(color = soft)) { append(" → ") }
        if (new != null) withStyle(SpanStyle(color = ink, fontWeight = FontWeight.Bold)) { append(new) }
    }, modifier, fontSize = size.sp, lineHeight = (size + 6).sp)
}

@Composable
private fun ChangeRow(c: Change, onDrop: (() -> Unit)?) {
    var open by remember(c.key) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, bottom = 10.dp).testTag("chg-${c.key}")) {
        Column(Modifier.weight(1f).padding(end = if (onDrop == null) 16.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (c.where.isNotBlank()) Muted(c.where, size = 13)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.title, Modifier.weight(1f, fill = false), color = pal.ink, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                if (c.tag != Change.Tag.EDIT) Text(if (c.tag == Change.Tag.ADD) tr("Thêm", "Added") else tr("Xóa", "Deleted"),
                    Modifier.padding(start = 8.dp).clip(CircleShape).background(if (c.tag == Change.Tag.ADD) pal.chip else pal.dangerBg).padding(horizontal = 10.dp, vertical = 1.dp),
                    color = if (c.tag == Change.Tag.ADD) pal.onChip else pal.danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OldNew(c.old, c.new)
            if (c.detail.isNotEmpty()) {
                Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { open = !open }.heightIn(min = 40.dp).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (c.detail.all { it.second != null }) tr("%d chuông đổi giờ theo", "%d bells move with it").format(c.detail.size) else tr("Xem %d mục", "Show %d items").format(c.detail.size), color = pal.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Icon(Ico.Down, if (open) tr("Ẩn", "Hide") else tr("Xem", "Show"), Modifier.padding(start = 4.dp).size(16.dp).rotate(if (open) 180f else 0f), tint = pal.title)
                }
                if (open) c.detail.forEach { (n, a, b) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) { Text(n, Modifier.weight(1f).padding(end = 8.dp), color = pal.ink, fontSize = 13.5.sp, lineHeight = 19.sp); OldNew(a, b, 13) }
                }
            }
        }
        if (onDrop != null) IconBtn(Ico.X, tr("Bỏ thay đổi %s", "Discard the change %s").format(c.title), onDrop, tint = pal.ink, size = 18.dp)
    }
}

/**
 * Bảng xem thay đổi. [dropped]: thay đổi vừa bỏ, còn Hoàn tác được. [send] null là danh sách đã gửi: chỉ xem, kèm [note].
 */
@Composable
fun ChangesSheet(
    list: List<Change>, sendText: String, busy: Boolean, dropped: String?, onDismiss: () -> Unit, onDrop: (Change) -> Unit, onUndo: () -> Unit, onDropAll: () -> Unit, send: (() -> Unit)?,
    allText: String, title: String = unsentText(list.size), note: (@Composable () -> Unit)? = null, again: (() -> Unit)? = null,
) {
    var ask by remember { mutableStateOf(false) }
    if (ask) return AppSheet(tr("Bỏ cả %d thay đổi?", "Discard all %d changes?").format(list.size), { ask = false }, footer = {
        PrimaryButton(tr("Bỏ tất cả", "Discard all"), { ask = false; onDropAll() }, danger = true)
        OutlineButton(tr("Giữ lại", "Keep them"), { ask = false })
    }) { Muted(allText, Modifier.padding(horizontal = 6.dp)) }
    AppSheet(title, onDismiss, footer = {
        if (send == null) {
            PrimaryButton(tr("Xong", "Done"), onDismiss)
            if (again != null) TextLine(tr("Gửi lại", "Send again"), again)
        } else {
            PrimaryButton(sendText, send, enabled = !busy && list.isNotEmpty())
            if (list.isNotEmpty()) TextLine(tr("Bỏ tất cả", "Discard all")) { ask = true }
        }
    }) {
        note?.invoke()
        if (list.isEmpty()) Muted(tr("Không còn thay đổi nào.", "No changes left."), Modifier.padding(horizontal = 6.dp))
        else SheetGroup { list.forEachIndexed { i, c -> if (i > 0) HorizontalDivider(color = pal.line); ChangeRow(c, if (send == null) null else ({ if (!busy) onDrop(c) })) } }
        if (dropped != null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.surface2).heightIn(min = 48.dp).padding(start = 16.dp, end = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Đã bỏ: %s", "Discarded: %s").format(dropped), Modifier.weight(1f).padding(vertical = 8.dp), color = pal.ink, fontSize = 14.sp, lineHeight = 19.sp)
            Text(tr("Hoàn tác", "Undo"), Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onUndo).padding(horizontal = 12.dp, vertical = 13.dp), color = pal.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TextLine(text: String, onClick: () -> Unit) = Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
    Text(text, color = pal.ink2, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
}

/** Nút hai dòng "4 thay đổi chưa gửi / Xem ›" ở thanh dưới. */
@Composable
fun UnsentLine(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 44.dp).padding(vertical = 3.dp).testTag("xem-doi"), verticalArrangement = Arrangement.Center) {
        Text(title, color = pal.ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Xem", "View"), color = pal.title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Icon(Ico.Next, null, Modifier.padding(start = 2.dp).size(14.dp), tint = pal.title)
        }
    }
}

/** Danh sách vừa gửi: máy đã nhận chưa. */
@Composable
fun SentNote(ok: Boolean, title: String, sub: String) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(pal.surface2).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
    Icon(if (ok) Ico.Check else Ico.Hist, null, tint = if (ok) pal.ok else pal.title, modifier = Modifier.size(22.dp))
    Column(Modifier.padding(start = 12.dp)) {
        Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (sub.isNotEmpty()) Muted(sub, size = 13)
    }
}

// ───────── Máy đã xóa (B16, B17) ─────────

/** Dòng "Máy đã xóa (2)   Xem" ở cuối danh sách, luôn thu gọn cho tới khi bấm. */
@Composable
fun GoneBar(n: Int, open: Boolean, onToggle: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onToggle).heightIn(min = 48.dp).padding(horizontal = 12.dp).testTag("gone"), verticalAlignment = Alignment.CenterVertically,
) {
    Text(tr("Máy đã xóa (%d)", "Removed phones (%d)").format(n), Modifier.weight(1f), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    Text(if (open) tr("Ẩn", "Hide") else tr("Xem", "Show"), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun GoneCard(name: String, sub: String, busy: Boolean, onBack: () -> Unit, onWipe: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column { Text(name, color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Bold); Muted(sub, size = 13) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton(tr("Xóa hẳn", "Delete for good"), onWipe, Modifier.weight(1f), danger = true)
            PrimaryButton(tr("Lấy lại", "Restore"), onBack, Modifier.weight(1f), enabled = !busy)
        }
    }
}

/** Các máy chuông đã xóa, có Lấy lại và Xóa hẳn (Mẫu 58, 59). [onDone]: danh sách vừa đổi; chữ báo là máy vừa lấy lại, null khi xóa hẳn hay lỗi. */
@Composable
fun GoneBells(items: List<RemoteCore.Gone>, onDone: suspend (String?) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf(false) }
    var wipe by remember { mutableStateOf<RemoteCore.Gone?>(null) }
    fun act(said: String?, f: suspend () -> Boolean) { if (busy) return; busy = true; err = false; scope.launch(UiMain) { if (f()) onDone(said) else err = true; busy = false } }
    items.forEach { g -> GoneCard(g.label, tr("Máy chuông", "Bell phone") + " · " + tr("xóa %s", "removed %s").format(goneDay(g.at)), busy, { act(g.label) { RemoteCore.restore(ctx, g.id) } }) { wipe = g } }
    if (err) ErrorText(noContact())
    wipe?.let { g ->
        AppDialog(tr("Xóa hẳn %s?", "Delete %s for good?").format(g.label), { wipe = null }, confirm = tr("Xóa hẳn", "Delete for good"), danger = true, dismiss = tr("Không xóa", "Keep it"), onConfirm = { wipe = null; act(null) { RemoteCore.wipe(ctx, g.id) } }) {
            Muted(tr("Xóa luôn tên và dữ liệu của máy này trên Bell Remote. Máy vẫn kêu chuông bình thường.", "This also deletes its name and data on Bell Remote. The phone keeps ringing as usual."))
            Muted(tr("Máy này không tự hiện lại nữa, kể cả khi có mạng. Muốn dùng lại thì ghép lại bằng mã hoặc QR ở máy chuông.", "It will not come back by itself, even when online. To use it again, pair it with a code or QR on the bell phone."), Modifier.padding(top = 8.dp))
        }
    }
}

internal fun goneDay(t: Long): String = if (t <= 0) "" else vn.chuongthien.app.Lang.dm(java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
