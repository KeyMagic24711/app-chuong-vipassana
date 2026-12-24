package vn.chuongthien.app.data

import android.content.Context
import androidx.room.withTransaction
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.tr
import java.time.LocalDate

/** Phút trong ngày của giờ chuông. */
val Bell.minuteOfDay: Int get() = hour * 60 + minute

/**
 * Dời giờ các chuông còn lại của hôm nay (bản 1.6): khi buổi thiền hay pháp thoại kéo dài. Chỉ đổi hôm nay (đi qua
 * [TodayEdit]), ngày mai về giờ cũ. Chuông nhiều phần dời cả bộ, giữ khoảng lặng giữa các phần ([Timeline.shift]).
 */
object DayShift {
    const val MIN = -60
    const val MAX = 120

    /** Một chuông sẽ dời: [new] null là bị đẩy qua 0 giờ. */
    data class Item(val old: Bell, val day: Plan.Day, val new: Bell?)

    data class Preview(val date: LocalDate, val delta: Int, val items: List<Item>, val error: String?)

    /** Các chuông đang bật, chưa kêu, của hôm nay. */
    suspend fun remaining(ctx: Context, now: Long = System.currentTimeMillis()): List<Pair<Bell, Plan.Day>> {
        val date = Plan.dateOf(now)
        val dur = Scheduler.durations(ctx)
        return Plan.bellsOn(ctx, date).filter { Scheduler.startOf(date, it.first, dur) > now }
    }

    private val TIME = Regex("(?<!\\d)(\\d{1,2}):(\\d{2})(?!\\d)")

    /** "Ăn trưa 11:00" dời 10 phút thành "Ăn trưa 11:10"; giữ cách viết có hay không có số 0 ở đầu. */
    fun rename(name: String, delta: Int): String = TIME.replace(name) { m ->
        val (h, min) = m.destructured
        val t = h.toInt() * 60 + min.toInt()
        if (h.toInt() > 23 || min.toInt() > 59) m.value
        else Math.floorMod(t + delta, 1440).let { n -> (if (h.length == 2 && h[0] == '0') "%02d:%02d" else "%d:%02d").format(n / 60, n % 60) }
    }

    fun move(b: Bell, delta: Int, dur: (Long) -> Long, day: Long): Bell? {
        val s = Timeline.shift(b, Ext.parse(b.parts), dur, day, delta) ?: return null
        return b.copy(hour = s.hour, minute = s.minute, name = rename(b.name, delta), parts = s.ext?.toJson() ?: b.parts)
    }

    /** Xem trước: dời [delta] phút cho chuông kế tiếp ([all] = false) hay mọi chuông còn lại; [skip]: bỏ qua chuông đó. */
    suspend fun preview(ctx: Context, delta: Int, all: Boolean, now: Long = System.currentTimeMillis()): Preview {
        val date = Plan.dateOf(now)
        val dur = Scheduler.durations(ctx)
        val left = remaining(ctx, now).let { if (all) it else it.take(1) }
        val items = left.map { (b, d) -> Item(b, d, move(b, delta, dur, date.toEpochDay())) }
        val ids = items.map { it.old.id }.toSet()
        val stay = Plan.allBellsOn(ctx, date).map { it.first }.filter { it.id !in ids }
        val first = items.mapNotNull { it.new }.minOfOrNull { Scheduler.startOf(date, it, dur) }
        val hit = items.firstNotNullOfOrNull { i -> i.new?.let { n -> stay.firstOrNull { it.minuteOfDay == n.minuteOfDay } } }
        val error = when {
            items.isEmpty() -> null
            items.any { it.new == null } -> tr("Có chuông bị sang ngày khác. Dời ít hơn.", "A bell would move to another day. Shift by less.")
            first != null && first <= now -> tr("Chuông kế tiếp rơi vào giờ đã qua. Dời ít hơn.", "The next bell would fall in the past. Shift by less.")
            hit != null -> tr("Trùng phút với chuông %s %s.", "Same minute as the %s %s bell.").format(Courses.hhmm(hit.minuteOfDay), hit.name)
            else -> null
        }
        return Preview(date, delta, items, error)
    }

    /** Ghi việc dời đã xem trước. Trả về bản chụp để Hoàn tác. */
    suspend fun apply(ctx: Context, p: Preview): EditUndo.Snap {
        check(p.error == null)
        val snap = EditUndo.today(ctx, p.date)
        AppDb.get(ctx).withTransaction { p.items.forEach { i -> writeToday(ctx, p.date.toEpochDay(), i.day, i.old, i.new) } }
        return snap
    }

    /** Ghi một thay đổi chuông của hôm nay (không hỏi, không hẹn lại): khóa đang chạy ghi vào bản chạy riêng, Chế độ mặc định ghi vào bản riêng của hôm nay. */
    suspend fun writeToday(ctx: Context, date: Long, day: Plan.Day, old: Bell?, new: Bell?) {
        if (day.program.runOf != null || day.program.isCourse) { BellOps.direct(ctx, old, new); return }
        val (o, n) = TodayEdit.toToday(ctx, day.origin, date, old, new)
        if (o != null || n != null) BellOps.direct(ctx, o, n)
    }
}

/**
 * Phạm vi khi sửa chuông (bản 1.6): chỉ ngày đang xem, đến hết khóa, cả khóa sau. Chuông "cùng chuông" ở ngày khác là chuông
 * cùng giờ, cùng tên với chuông trước khi sửa.
 */
object BellScope {
    const val DAY = 0
    const val REST = 1
    const val ALL = 2

    /** [days]: số ngày đã đổi; [skipped]: số ngày bỏ qua vì đã có chuông khác ở đúng phút đó. */
    data class Result(val days: Int, val skipped: Int)

    /** Lịch gốc của khóa hay ngày đang sửa; null khi không còn. */
    suspend fun sourceOf(db: AppDb, p: Program): Program? = when {
        p.runOf != null -> db.programs().get(p.runOf)?.takeIf { !it.hidden }
        else -> p
    }

    private fun twin(l: List<Bell>, b: Bell) = l.firstOrNull { it.hour == b.hour && it.minute == b.minute && it.name == b.name }

    /** Thêm chuông mới vào một ngày khác: chỉ khi giờ đó nằm trong khoảng ngày ấy có chuông (ngày về chỉ có buổi sáng thì không thêm chuông tối). */
    private fun fits(l: List<Bell>, b: Bell): Boolean {
        if (l.isEmpty()) return false
        return b.minuteOfDay in (l.minOf { it.minuteOfDay } - 60)..(l.maxOf { it.minuteOfDay } + 60)
    }

    private class Count { var done = 0; var skip = 0 }

    private suspend fun oneDay(ctx: Context, db: AppDb, pid: Long, day: Int, old: Bell?, new: Bell?, c: Count) {
        val l = db.bells().day(pid, day)
        val mine = old?.let { twin(l, it) }
        if (old != null && mine == null) return
        if (new == null) { BellOps.direct(ctx, mine, null); c.done++; return }
        if (l.any { it.id != mine?.id && it.minuteOfDay == new.minuteOfDay }) { c.skip++; return }
        if (mine == null) {
            if (!fits(l, new)) return
            BellOps.direct(ctx, null, new.copy(id = 0, programId = pid, day = day, originId = null, parts = PlayPos.strip(new.parts)))
        } else BellOps.direct(ctx, mine, mine.copy(hour = new.hour, minute = new.minute, name = new.name, ringtoneId = new.ringtoneId, enabled = new.enabled, parts = PlayPos.strip(new.parts)))
        c.done++
    }

    /**
     * Ghi ở ngày đang xem rồi lan sang các ngày theo [scope]. [date]: ngày đang xem khi sửa từ Hôm nay (epochDay). Gọi trong
     * [Courses.checked] để hai khóa nối nhau không trùng chuông.
     */
    suspend fun apply(ctx: Context, old: Bell?, new: Bell?, scope: Int): Result {
        val db = AppDb.get(ctx)
        val ref = new ?: old ?: return Result(0, 0)
        val p = db.programs().get(ref.programId) ?: return Result(0, 0)
        val c = Count()
        db.withTransaction {
            BellOps.direct(ctx, old, new)
            c.done++
            if (scope == DAY) return@withTransaction
            val src = sourceOf(db, p)
            if (p.runOf != null && p.forDay == null) {
                for (d in ref.day + 1 until p.dayCount) oneDay(ctx, db, p.id, d, old, new, c)
                if (scope == ALL && src != null) for (d in (if (old == null) ref.day else 0) until src.dayCount) oneDay(ctx, db, src.id, d, old, new, c)
            } else if (src != null) {
                for (d in 0 until src.dayCount) if (src.id != p.id || d != ref.day) oneDay(ctx, db, src.id, d, old, new, c)
            }
        }
        return Result(c.done, c.skip)
    }

    /** Sửa ở một "kiểu ngày": ghi cho mọi ngày trong [days] của chương trình (chuông các ngày này đang giống nhau). */
    suspend fun applyDays(ctx: Context, old: Bell?, new: Bell?, days: List<Int>): Result {
        val db = AppDb.get(ctx)
        val pid = (new ?: old ?: return Result(0, 0)).programId
        val c = Count()
        db.withTransaction {
            days.forEach { d ->
                val l = db.bells().day(pid, d)
                val mine = old?.let { o -> l.firstOrNull { it.id == o.id } ?: l.firstOrNull { DayGroups.key(it) == DayGroups.key(o) } ?: twin(l, o) }
                when {
                    old != null && mine == null -> return@forEach
                    new == null -> BellOps.direct(ctx, mine, null)
                    mine == null -> BellOps.direct(ctx, null, new.copy(id = 0, programId = pid, day = d, originId = null))
                    else -> BellOps.direct(ctx, mine, new.copy(id = mine.id, programId = pid, day = d, originId = mine.originId))
                }
                c.done++
            }
        }
        return Result(c.done, c.skip)
    }
}

/**
 * Kiểu ngày của mẫu khóa (bản 1.6): các ngày có chuông giống nhau gom thành một dòng, sửa một lần đổi mọi ngày cùng kiểu.
 * Ngày người dùng tách riêng ghi ở [Program.dayGroups] (số thứ tự ngày từ 0, cách nhau dấu phẩy): nếu chỉ so chuông thì ngày
 * vừa tách, chưa kịp sửa, sẽ tự nhập lại nhóm cũ.
 */
object DayGroups {
    data class Group(val days: List<Int>, val bells: List<Bell>) {
        val first get() = days.first()
    }

    /** Những gì làm nên một chuông (không tính id, ngày, vị trí phát). */
    fun key(b: Bell): String = listOf(b.hour, b.minute, b.name, b.ringtoneId, b.enabled, PlayPos.strip(b.parts)).toString()

    fun alone(p: Program): Set<Int> = p.dayGroups.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()

    fun with(p: Program, days: Set<Int>): Program = p.copy(dayGroups = days.filter { it in 0 until p.dayCount }.sorted().joinToString(","))

    /** Gom [bells] (mọi chuông của [p]) thành các kiểu ngày, theo thứ tự ngày đầu của mỗi kiểu. */
    fun of(p: Program, bells: List<Bell>): List<Group> {
        val byDay = bells.groupBy { it.day }
        val solo = alone(p)
        val out = LinkedHashMap<String, Pair<MutableList<Int>, List<Bell>>>()
        for (d in 0 until p.dayCount) {
            val l = byDay[d].orEmpty().sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
            val k = l.map { key(it) }.sorted().joinToString("|") + if (d in solo) "#$d" else ""
            out.getOrPut(k) { mutableListOf<Int>() to l }.first += d
        }
        return out.values.map { Group(it.first, it.second) }
    }

    fun groupOf(p: Program, bells: List<Bell>, day: Int): Group? = of(p, bells).firstOrNull { day in it.days }

    /** "Ngày 1–3, 5–9". Chương trình tự đặt tên ngày thì ghi tên từng ngày. */
    fun title(p: Program, days: List<Int>): String {
        if (!p.numbered) return days.joinToString(", ") { p.dayName(it) }
        val runs = mutableListOf<IntArray>()
        days.sorted().forEach { d -> runs.lastOrNull()?.takeIf { it[1] == d - 1 }?.let { it[1] = d } ?: runs.add(intArrayOf(d, d)) }
        val text = runs.joinToString(", ") { (a, b) -> if (a == b) "${p.num(a)}" else if (p.num(a) < 0) tr("%d đến %d", "%d to %d").format(p.num(a), p.num(b)) else "${p.num(a)}–${p.num(b)}" }
        return if (days.size == 1) p.dayName(days[0]) else tr("Ngày ", "Days ") + text
    }

    suspend fun split(ctx: Context, programId: Long, day: Int) = mark(ctx, programId) { it + day }
    suspend fun join(ctx: Context, programId: Long, day: Int) = mark(ctx, programId) { it - day }

    private suspend fun mark(ctx: Context, programId: Long, op: (Set<Int>) -> Set<Int>) {
        val db = AppDb.get(ctx)
        db.programs().get(programId)?.let { db.programs().update(with(it, op(alone(it)))) }
    }

    /** Chèn một ngày ở vị trí [at]: các ngày đã tách từ đó lùi một số. */
    fun inserted(days: String, at: Int): String = days.split(',').mapNotNull { it.trim().toIntOrNull() }.map { if (it >= at) it + 1 else it }.joinToString(",")

    /** Xóa ngày [at]. */
    fun deleted(days: String, at: Int): String = days.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it != at }.map { if (it > at) it - 1 else it }.joinToString(",")
}

/** Hoàn tác mọi thay đổi chuông của bản 1.6 (dời giờ, sửa theo phạm vi, sửa kiểu ngày, bớt ngày): chụp cả chương trình liên quan. */
object EditUndo {
    data class Snap(val programs: List<Undo.ProgramSnap>, /** (lịch gốc, ngày) mà lúc chụp chưa có bản riêng Hôm nay. */ val noOverride: List<Pair<Long, Long>>)

    suspend fun programs(ctx: Context, ids: Collection<Long>, date: Long? = null): Snap {
        val db = AppDb.get(ctx)
        val l = ids.distinct().mapNotNull { db.programs().get(it) }
        val fresh = if (date == null) emptyList() else l.filter { !it.hidden && db.programs().overrideOf(it.id, date) == null }.map { it.id to date }
        return Snap(l.map { Undo.snapProgram(ctx, it) }, fresh)
    }

    /** Mọi chương trình chạy hôm nay [date], cả lịch gốc của chúng. */
    suspend fun today(ctx: Context, date: LocalDate): Snap {
        val l = Plan.of(ctx, date).slots.flatMap { listOfNotNull(it.day.program.id, it.day.program.runOf) }.filter { it > 0 }
        return programs(ctx, l, date.toEpochDay())
    }

    /** Chương trình [id] và lịch gốc của nó. */
    suspend fun around(ctx: Context, id: Long, date: Long? = null): Snap {
        val p = AppDb.get(ctx).programs().get(id)
        return programs(ctx, listOfNotNull(id, p?.runOf), date)
    }

    suspend fun restore(ctx: Context, s: Snap) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            s.noOverride.forEach { (src, day) -> db.programs().overrideOf(src, day)?.let { Courses.dropProgram(db, it.id) } }
            s.programs.forEach { Undo.restoreProgramState(ctx, it) }
        }
    }
}

/** Chuông lỡ của hôm nay (bản 1.6): báo ở màn Hôm nay cho tới khi Đánh bù hoặc Bỏ qua. */
object Missed {
    /** Từ 0 giờ hôm nay. */
    fun since(date: LocalDate = LocalDate.now()): Long = date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    suspend fun clear(ctx: Context, l: List<HistoryEntry>) {
        val db = AppDb.get(ctx)
        l.forEach { db.history().markHandled(it.id) }
    }
}

/** Tên thứ và ngày ngắn: "Thứ Ba 22/12". */
fun dayLine(d: LocalDate): String = Lang.shortDate(d)
