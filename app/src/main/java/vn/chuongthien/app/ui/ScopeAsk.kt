package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vn.chuongthien.app.Lang
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellScope
import vn.chuongthien.app.data.EditUndo
import vn.chuongthien.app.data.LaterNote
import vn.chuongthien.app.tr
import java.time.LocalDate

/**
 * Bảng hỏi sau khi bấm Lưu hay Xóa một chuông mở từ Hôm nay (bản 1.6b, mục R, AM, AP; Mẫu 22.5, 31.4, 35): đổi cho ngày nào.
 * Lựa chọn một ngày luôn ở trên, không chọn sẵn cái nào.
 */
class ScopeAsk(
    val title: String, val lead: String?, val foot: String?, val options: List<Option>,
    /** Hôm nay chuông này đã kêu. */
    val past: Boolean,
) {
    class Option(val title: String, val sub: String?, val go: () -> Unit)

    /** Có gì để chọn (hoặc ngày thường: đổi hết một lượt nên hỏi lại một lần); không thì lưu luôn. */
    var must: Boolean = options.size > 1
        internal set
}




private fun span(n: Int, a: LocalDate, b: LocalDate) =
    if (n == 1) Lang.shortDate(a) else tr("%d ngày, từ %s đến %s", "%d days, %s to %s").format(n, Lang.dmNum(a), Lang.dmNum(b))

/**
 * Lập câu hỏi cho [old] → [new] ([old] null: thêm, [new] null: xóa) mở từ ngày [date]. [w] từ [BellScope.where].
 * [base]: chuông lúc mở bảng sửa, khác [old] khi chuông đã kêu và ngày mai đã đổi giờ từ trước.
 */
fun scopeAsk(ctx: Context, saver: BellSaver, undo: UndoState?, w: BellScope.Where, old: Bell?, base: Bell?, new: Bell?, date: LocalDate, done: () -> Unit): ScopeAsk {
    val del = new == null
    val ref = (new ?: old)!!
    fun save(scope: Int, text: (Int) -> String, after: () -> Unit = {}, op: suspend () -> BellScope.Result) {
        val note = vn.chuongthien.app.data.Prefs(ctx).laterNote
        saver.launch(old, new, date, done, wide = BellSaver.Wide(scope, op = op) { r, snap ->
            after()
            val skipped = if (r.skipped > 0) tr(". %d ngày đã có chuông khác ở giờ đó nên giữ nguyên", ". %d days already have a bell at that time and stay as they are").format(r.skipped) else ""
            undo?.offer(UndoState.Item(text(r.days) + skipped, undo = {
                EditUndo.restore(ctx, snap)
                vn.chuongthien.app.data.Prefs(ctx).laterNote = note
            }))
        })
    }
    val what = if (del) tr("Đã xóa chuông %s %s", "Deleted %s %s") else tr("Đã lưu %s %s", "Saved %s %s")
    val said = what.format(ref.hhmm(), ref.shownName)
    val title = when {
        w.past -> if (del) tr("Xóa từ khi nào?", "Delete from when?") else tr("Đổi từ khi nào?", "Change from when?")
        del -> tr("Xóa cho ngày nào?", "Delete on which days?")
        old == null -> tr("Thêm cho ngày nào?", "Add on which days?")
        else -> tr("Đổi cho ngày nào?", "Change on which days?")
    }
    val foot = if (w.course) tr("Các khóa sau không đổi.", "Later courses do not change.") else null
    if (w.past) {
        val lead = if (old!!.enabled) tr("Hôm nay chuông này đã kêu rồi.", "This bell has already rung today.") else tr("Hôm nay đã qua giờ chuông này.", "This bell's time has passed today.")
        val first = if (w.course) w.dateOf(w.later.first()) else w.here.plusDays(1)
        fun later(days: List<Int>, all: Boolean) = save(
            if (w.course) BellScope.REST else BellScope.ALL,
            { if (del) (if (all) tr("Đã xóa từ ngày mai", "Deleted from tomorrow") else tr("Đã xóa cho %s", "Deleted for %s").format(Lang.dmNum(first)))
              else if (all) tr("Đã đổi từ ngày mai", "Changed from tomorrow") else tr("Đã đổi cho %s", "Changed for %s").format(Lang.dmNum(first)) },
            after = { LaterNote.put(ctx, w.here, old, new?.let { it.hour * 60 + it.minute } ?: -1, first, all) },
        ) { BellScope.applyLater(ctx, old, base ?: old, new, w, days) }
        val options = if (!w.course) listOf(ScopeAsk.Option(tr("Mọi ngày thường, từ ngày mai", "Every ordinary day, from tomorrow"), null) { later(emptyList(), true) })
        else listOfNotNull(
            ScopeAsk.Option(
                if (first == w.here.plusDays(1)) tr("Chỉ ngày mai", "Tomorrow only") else tr("Chỉ %s", "%s only").format(Lang.dmNum(first)), Lang.shortDate(first),
            ) { later(w.later.take(1), w.later.size == 1) },
            if (w.later.size > 1) ScopeAsk.Option(tr("Tất cả các ngày sau", "All later days"), span(w.later.size, first, w.dateOf(w.later.last()))) { later(w.later, true) } else null,
        )
        return ScopeAsk(title, lead, foot, options, true).apply { must = !w.course || options.size > 1 }
    }
    val one = ScopeAsk.Option(if (w.isToday) tr("Chỉ hôm nay", "Today only") else tr("Chỉ ngày này", "This day only"), Lang.shortDate(w.here)) {
        saver.launch(old, new, date, done, deleted = { undo.bellDeleted(ctx, it) })
    }
    val many = when {
        w.course && w.later.isNotEmpty() -> ScopeAsk.Option(
            if (w.isToday) tr("Hôm nay và các ngày sau", "Today and later days") else tr("Ngày này và các ngày sau", "This day and later days"),
            span(w.later.size + 1, w.here, w.dateOf(w.later.last())),
        ) { save(BellScope.REST, { n -> said + tr(", %d ngày", ", %d days").format(n) }) { BellScope.applyFrom(ctx, old, new, w.later) } }
        !w.course && w.everyday -> ScopeAsk.Option(tr("Mọi ngày thường", "Every ordinary day"), tr("Từ hôm nay", "From today")) {
            save(BellScope.ALL, { said + tr(", mọi ngày thường", ", every ordinary day") }) { BellScope.apply(ctx, old, new, BellScope.ALL) }
        }
        else -> null
    }
    return ScopeAsk(title, null, foot, listOfNotNull(one, many), false)
}

@Composable
fun ScopeSheet(a: ScopeAsk, onDismiss: () -> Unit) = AppSheet(a.title, onDismiss) {
    if (a.lead != null) Muted(a.lead, Modifier.padding(horizontal = 6.dp), size = 14)
    SheetGroup {
        a.options.forEach { o -> SheetRow(o.title, { onDismiss(); o.go() }, sub = o.sub, right = { Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.size(18.dp)) }) }
    }
    if (a.foot != null) Muted(a.foot, Modifier.padding(horizontal = 6.dp), size = 13)
}

/** Chuông đã kêu mà khóa không còn ngày nào có nó (31.7): muốn đổi cho khóa sau thì mở mẫu khóa. */
@Composable
fun NoMoreDaysSheet(b: Bell, onOpenTemplate: (() -> Unit)?, onDismiss: () -> Unit) = AppSheet(b.hhmm() + " " + b.shownName, onDismiss, footer = {
    if (onOpenTemplate != null) PrimaryButton(tr("Mở mẫu khóa", "Open the template"), { onDismiss(); onOpenTemplate() })
    OutlineButton(tr("Đóng", "Close"), onDismiss)
}) {
    Muted(tr("Hôm nay chuông này đã kêu rồi, và khóa không còn ngày nào có chuông này nữa.", "This bell has already rung today, and no later day of the course has it."), Modifier.padding(horizontal = 6.dp), size = 14)
    Muted(tr("Muốn đổi cho các khóa sau thì sửa trong mẫu khóa.", "To change later courses, edit the template."), Modifier.padding(horizontal = 6.dp), size = 14)
}
