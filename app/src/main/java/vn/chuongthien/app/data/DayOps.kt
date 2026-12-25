package vn.chuongthien.app.data

import vn.chuongthien.app.ui.hhmm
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
        // A4: dời ra ngoài phần lịch chứa chuông này (ngày cuối khóa đã về chuông ngày thường, ngày chung hai khóa) thì chuông sẽ không kêu.
        val slots = Plan.of(ctx, date).slots
        val out = items.firstOrNull { i -> i.new != null && slots.none { it.day.program.id == i.day.program.id && it.has(i.new) } }
        val hit = items.firstNotNullOfOrNull { i -> i.new?.let { n -> stay.firstOrNull { it.minuteOfDay == n.minuteOfDay } } }
        val error = when {
            items.isEmpty() -> null
            items.any { it.new == null } -> tr("Có chuông bị sang ngày khác. Dời ít hơn.", "A bell would move to another day. Shift by less.")
            first != null && first <= now -> tr("Chuông kế tiếp rơi vào giờ đã qua. Dời ít hơn.", "The next bell would fall in the past. Shift by less.")
            out != null -> tr("Chuông %s %s dời sang %s thì không kêu, vì lúc đó máy chạy lịch khác. Dời ít hơn.", "The %s %s bell would not ring at %s: another schedule is on by then. Shift by less.")
                .format(out.old.hhmm(), out.old.shownName, out.new!!.hhmm())
            hit != null -> tr("Trùng phút với chuông %s %s.", "Same minute as the %s %s bell.").format(Courses.hhmm(hit.minuteOfDay), hit.shownName)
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

    /* ---------- Bản 1.6b, mục R và AM: bấm Lưu mới hỏi đổi cho ngày nào ---------- */

    /**
     * Chuông đang sửa từ Hôm nay nằm ở đâu và còn những ngày nào sau đó có chính chuông này.
     * [past]: hôm nay chuông này đã kêu (hay đã qua giờ). [course]: khóa đang chạy; không thì là ngày thường.
     * [later]: các ngày sau (vị trí trong khóa) sẽ đổi theo; ngày thường thì [everyday] cho biết lịch gốc còn chuông này.
     */
    data class Where(val past: Boolean, val course: Boolean, val here: LocalDate, val isToday: Boolean, val later: List<Int>, val everyday: Boolean, private val first: Long) {
        fun dateOf(day: Int): LocalDate = LocalDate.ofEpochDay(first + day)
    }

    /**
     * Chuông [b] của hôm nay ở một ngày khác có chuông [l]. Giờ ngày đó đã đổi trước thì tìm theo tên, gần giờ nhất, không nhận
     * nhầm chuông khác của hôm nay ([mine]: mọi chuông hôm nay).
     */
    fun match(l: List<Bell>, b: Bell, mine: List<Bell>): Bell? = twin(l, b) ?: l
        .filter { c -> Names.stripTime(c.name) == Names.stripTime(b.name) && Math.abs(c.minuteOfDay - b.minuteOfDay) <= 90 && mine.none { it.id != b.id && twin(listOf(c), it) != null } }
        .minByOrNull { Math.abs(it.minuteOfDay - b.minuteOfDay) }

    /** null: không có gì để hỏi (sửa thẳng một ngày như cũ). [added]: [b] là chuông sắp thêm. */
    suspend fun where(ctx: Context, b: Bell, date: LocalDate, added: Boolean = false, now: Long = System.currentTimeMillis()): Where? {
        val db = AppDb.get(ctx)
        val p = db.programs().get(b.programId) ?: return null
        val dur = Scheduler.durations(ctx)
        val gone = { !added && Scheduler.startOf(date, b, dur) <= now }
        val mine = db.bells().day(p.id, b.day)
        if (p.runOf != null && p.forDay == null) {
            val run = db.runs().all().firstOrNull { it.copyId == p.id } ?: return null
            val first = run.startDay - p.startIndex
            val isToday = first + b.day == date.toEpochDay()
            val past = isToday && gone()
            val all = db.bells().program(p.id).groupBy { it.day }
            val days = (b.day + 1 until p.dayCount).filter { d ->
                val l = all[d].orEmpty()
                when {
                    added -> l.isNotEmpty() && sameKind(l, mine)
                    past -> match(l, b, mine) != null
                    else -> twin(l, b) != null
                }
            }
            return Where(past, true, LocalDate.ofEpochDay(first + b.day), isToday, days, false, first)
        }
        if (p.isCourse) return null
        val src = sourceOf(db, p) ?: return null
        val every = added || (0 until src.dayCount).any { d -> db.bells().day(src.id, d).let { l -> match(l, b, mine) != null } }
        return Where(gone(), false, date, true, emptyList(), every, date.toEpochDay() - b.day)
    }

    private fun sameKind(a: List<Bell>, b: List<Bell>): Boolean {
        val o = compareBy<Bell>({ it.minuteOfDay }, { it.id })
        return DayGroups.daySignature(a.sortedWith(o)) == DayGroups.daySignature(b.sortedWith(o))
    }

    /** Chuông của hôm nay ở ngày kế tiếp còn có nó (để bảng sửa chuông đã kêu mở với giờ của ngày mai). */
    suspend fun nextOf(ctx: Context, b: Bell, w: Where): Bell? {
        val db = AppDb.get(ctx)
        val mine = db.bells().day(b.programId, b.day)
        if (w.course) return w.later.firstOrNull()?.let { match(db.bells().day(b.programId, it), b, mine) }
        val src = db.programs().get(b.programId)?.let { sourceOf(db, it) } ?: return null
        return ((b.day + 1 until src.dayCount) + (0..b.day)).filter { it < src.dayCount }.firstNotNullOfOrNull { d -> match(db.bells().day(src.id, d), b, mine) }
    }

    /**
     * Chuông đã đổi ở ngày khác: lấy thay đổi giữa [old] và [new], giữ những gì ngày đó có riêng (danh sách bài, bật tắt)
     * nếu lần sửa này không đụng tới.
     */
    private fun carry(mine: Bell, old: Bell, new: Bell): Bell {
        val a = Ext.parse(PlayPos.strip(mine.parts)); val o = Ext.parse(PlayPos.strip(old.parts)); val n = Ext.parse(PlayPos.strip(new.parts))
        val sameSound = old.ringtoneId == new.ringtoneId && o?.mode == n?.mode && o?.parts?.map { it.items } == n?.parts?.map { it.items }
        val keep = sameSound && a?.mode == n?.mode && a?.parts?.size == n?.parts?.size
        val parts = if (keep && a != null && n != null) a.copy(parts = a.parts.mapIndexed { i, p -> p.copy(timing = n.parts[i].timing, sec = n.parts[i].sec) }).toJson() else PlayPos.strip(new.parts)
        return mine.copy(
            hour = new.hour, minute = new.minute, name = new.name, ringtoneId = if (keep) mine.ringtoneId else new.ringtoneId,
            enabled = if (old.enabled == new.enabled) mine.enabled else new.enabled, parts = parts,
        )
    }

    private suspend fun put(ctx: Context, db: AppDb, pid: Long, day: Int, old: Bell?, new: Bell?, c: Count, find: (List<Bell>) -> Bell?) {
        val l = db.bells().day(pid, day)
        val mine = if (old == null) null else find(l) ?: return
        if (new != null && l.any { it.id != mine?.id && it.minuteOfDay == new.minuteOfDay }) { c.skip++; return }
        when {
            new == null -> BellOps.direct(ctx, mine, null)
            mine == null -> BellOps.direct(ctx, null, new.copy(id = 0, programId = pid, day = day, originId = null, parts = PlayPos.strip(new.parts)))
            else -> BellOps.direct(ctx, mine, carry(mine, old!!, new))
        }
        c.done++
    }

    /** Đổi ngày đang xem và các ngày [days] sau đó của khóa đang chạy. Mẫu khóa không đổi. */
    suspend fun applyFrom(ctx: Context, old: Bell?, new: Bell?, days: List<Int>): Result {
        val db = AppDb.get(ctx)
        val pid = (new ?: old ?: return Result(0, 0)).programId
        val c = Count()
        db.withTransaction {
            BellOps.direct(ctx, old, new)
            c.done++
            days.forEach { put(ctx, db, pid, it, old, new, c) { l -> twin(l, old!!) } }
        }
        return Result(c.done, c.skip)
    }

    /**
     * Mục AM: chuông [today] hôm nay đã kêu, chỉ đổi các ngày sau; hôm nay giữ nguyên để không kêu lại. [base]: chuông lúc mở
     * bảng sửa (giờ của ngày kế tiếp). Ngày thường: tạo bản riêng của hôm nay trước rồi mới sửa lịch gốc.
     */
    suspend fun applyLater(ctx: Context, today: Bell, base: Bell, new: Bell?, w: Where, days: List<Int>): Result {
        val db = AppDb.get(ctx)
        val c = Count()
        db.withTransaction {
            val mine = db.bells().day(today.programId, today.day)
            if (w.course) days.forEach { put(ctx, db, today.programId, it, base, new, c) { l -> match(l, today, mine) } }
            else {
                val p = db.programs().get(today.programId) ?: return@withTransaction
                val src = sourceOf(db, p) ?: return@withTransaction
                if (p.id == src.id) TodayEdit.toToday(ctx, p, w.here.toEpochDay(), today, today)
                for (d in 0 until src.dayCount) put(ctx, db, src.id, d, base, new, c) { l -> match(l, today, mine) }
            }
        }
        return Result(c.done, c.skip)
    }

    /**
     * Sửa ở một "kiểu ngày": ghi cho mọi ngày trong [days] của chương trình (chuông các ngày này đang giống nhau).
     * Bản 1.6b: nếu sửa/bật tắt/xóa chuông cuối có giờ khác nhau giữa các ngày trong nhóm, vẫn tìm đúng chuông cuối của từng ngày.
     */
    suspend fun applyDays(ctx: Context, old: Bell?, new: Bell?, days: List<Int>): Result {
        val db = AppDb.get(ctx)
        val pid = (new ?: old ?: return Result(0, 0)).programId
        val c = Count()
        db.withTransaction {
            days.forEach { d ->
                val l = db.bells().day(pid, d).sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
                val mine = old?.let { o ->
                    l.firstOrNull { it.id == o.id }
                        ?: l.firstOrNull { DayGroups.key(it) == DayGroups.key(o) }
                        ?: twin(l, o)
                        ?: l.lastOrNull()?.takeIf { DayGroups.lastKey(it) == DayGroups.lastKey(o) }
                }
                when {
                    old != null && mine == null -> return@forEach
                    new == null -> BellOps.direct(ctx, mine, null)
                    mine == null -> {
                        if (l.any { it.minuteOfDay == new.minuteOfDay }) { c.skip++; return@forEach }
                        BellOps.direct(ctx, null, new.copy(id = 0, programId = pid, day = d, originId = null, parts = PlayPos.strip(new.parts)))
                    }
                    else -> {
                        // Đổi mỗi bật/tắt trên chuông cuối khác giờ thì giữ nguyên giờ và tên của từng ngày.
                        val keepTime = mine.minuteOfDay != old.minuteOfDay && new.hour == old.hour && new.minute == old.minute && new.name == old.name
                        val updated = if (keepTime) mine.copy(ringtoneId = new.ringtoneId, enabled = new.enabled, parts = PlayPos.strip(new.parts))
                        else new.copy(id = mine.id, programId = pid, day = d, originId = mine.originId, parts = PlayPos.strip(new.parts))
                        if (l.any { it.id != mine.id && it.minuteOfDay == updated.minuteOfDay }) { c.skip++; return@forEach }
                        BellOps.direct(ctx, mine, updated)
                    }
                }
                c.done++
            }
        }
        return Result(c.done, c.skip)
    }
}

/**
 * Kiểu ngày của mẫu khóa (bản 1.6 & 1.6b mục I, AN):
 * - Các ngày có chuông giống nhau tự gom thành một dòng (kể cả khi chuông cuối khác giờ giữa các ngày, hoặc bài Doha khác theo ngày).
 * - [Program.dayGroups] lưu các ngày tách riêng (vd `"2"`) và các nhóm gộp tay (vd `"5+6+7"`), cách nhau bằng dấu phẩy.
 *   Đọc được cả định dạng cũ `"1,3"` của bản 1.6a.
 */
object DayGroups {
    data class Group(val days: List<Int>, val bells: List<Bell>) {
        val first get() = days.first()
    }

    /** Chuông cuối có giờ khác nhau giữa các ngày trong cùng một nhóm (Mẫu 16.8). */
    data class VariableLast(val baseName: String, val minMin: Int, val maxMin: Int, val perDay: List<Pair<Int, Bell>>)

    /** Kết quả đọc chuỗi ngày người dùng gõ (vd `"1, 2, 3"`, `"6-12"`, `"-1-0"`). [indices] là chỉ số ngày từ 0. */
    data class SpecResult(val indices: List<Int>, val error: String? = null)

    /** Những gì làm nên một chuông (không tính id, ngày, vị trí phát). */
    fun key(b: Bell): String = listOf(b.hour, b.minute, b.name, b.ringtoneId, b.enabled, PlayPos.strip(b.parts)).toString()

    /** Khóa so sánh chuông cuối không tính giờ (tên gốc bỏ đuôi giờ, nhạc, bật/tắt, phần mở rộng). */
    fun lastKey(b: Bell): String = listOf(Names.stripTime(b.name), b.ringtoneId, b.enabled, PlayPos.strip(b.parts)).toString()

    /** Chữ ký chuông của một ngày: mọi chuông trước giống hệt; chuông cuối (khi ngày có từ 2 chuông) so không tính giờ. */
    fun daySignature(sortedBells: List<Bell>): String {
        if (sortedBells.isEmpty()) return ""
        if (sortedBells.size == 1) return key(sortedBells[0])
        val head = sortedBells.dropLast(1).joinToString("|") { key(it) }
        return "$head||LAST:${lastKey(sortedBells.last())}"
    }

    /** Đọc các nhóm/ngày ghi tay trong [Program.dayGroups] (hỗ trợ cả `"1,3"` và `"1,5+6+7"`). */
    fun parseRaw(raw: String, dayCount: Int = Int.MAX_VALUE): List<List<Int>> {
        if (raw.isBlank()) return emptyList()
        val seen = HashSet<Int>()
        val out = ArrayList<List<Int>>()
        raw.split(',').forEach { token ->
            val grp = token.split('+').mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 0 until dayCount && seen.add(it) }
                .sorted()
            if (grp.isNotEmpty()) out += grp
        }
        return out
    }

    /** Ghi danh sách nhóm/ngày ghi tay thành chuỗi `dayGroups`. */
    fun formatRaw(groups: List<List<Int>>, dayCount: Int = Int.MAX_VALUE): String =
        groups.map { g -> g.filter { it in 0 until dayCount }.distinct().sorted() }
            .filter { it.isNotEmpty() }
            .sortedBy { it.first() }
            .joinToString(",") { it.joinToString("+") }

    /** Các ngày tách riêng lẻ (nhóm 1 ngày trong [Program.dayGroups]). */
    fun alone(p: Program): Set<Int> = parseRaw(p.dayGroups, p.dayCount).filter { it.size == 1 }.map { it[0] }.toSet()

    fun with(p: Program, days: Set<Int>): Program {
        val multi = parseRaw(p.dayGroups, p.dayCount).filter { it.size > 1 }.map { g -> g.filter { it !in days } }.filter { it.isNotEmpty() }
        return p.copy(dayGroups = formatRaw(multi + days.map { listOf(it) }, p.dayCount))
    }

    /** Gom [bells] (mọi chuông của [p]) thành các kiểu ngày, theo thứ tự ngày đầu của mỗi kiểu. */
    fun of(p: Program, bells: List<Bell>): List<Group> {
        val byDay = bells.groupBy { it.day }
        val explicit = parseRaw(p.dayGroups, p.dayCount)
        val tag = HashMap<Int, String>()
        explicit.forEachIndexed { idx, grp ->
            val t = if (grp.size == 1) "s${grp[0]}" else "g$idx"
            grp.forEach { tag[it] = t }
        }
        val out = LinkedHashMap<String, Pair<MutableList<Int>, List<Bell>>>()
        for (d in 0 until p.dayCount) {
            val l = byDay[d].orEmpty().sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
            val k = daySignature(l) + (tag[d]?.let { "#$it" } ?: "")
            out.getOrPut(k) { mutableListOf<Int>() to l }.first += d
        }
        return out.values.map { Group(it.first, it.second) }
    }

    fun groupOf(p: Program, bells: List<Bell>, day: Int): Group? = of(p, bells).firstOrNull { day in it.days }

    /** Nếu nhóm [days] (>1 ngày) có chuông cuối cùng tên gốc nhưng khác giờ giữa các ngày, trả về danh sách từng ngày; không thì null. */
    fun variableLast(days: List<Int>, allBells: List<Bell>): VariableLast? {
        if (days.size <= 1) return null
        val byDay = allBells.groupBy { it.day }
        val perDay = days.sorted().map { d ->
            val l = byDay[d].orEmpty().sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
            if (l.size < 2) return null
            d to l.last()
        }
        val firstKey = lastKey(perDay.first().second)
        if (perDay.any { lastKey(it.second) != firstKey }) return null
        val mins = perDay.map { it.second.minuteOfDay }
        val min = mins.minOrNull() ?: return null
        val max = mins.maxOrNull() ?: return null
        if (min == max) return null
        return VariableLast(Names.stripTime(perDay.first().second.name), min, max, perDay)
    }

    /** "Ngày 1–3, 5–9". Chương trình tự đặt tên ngày thì ghi tên từng ngày. */
    fun title(p: Program, days: List<Int>): String {
        if (!p.numbered) return days.joinToString(", ") { p.dayName(it) }
        val runs = mutableListOf<IntArray>()
        days.sorted().forEach { d -> runs.lastOrNull()?.takeIf { it[1] == d - 1 }?.let { it[1] = d } ?: runs.add(intArrayOf(d, d)) }
        val text = runs.joinToString(", ") { (a, b) -> if (a == b) "${p.num(a)}" else if (p.num(a) < 0) tr("%d đến %d", "%d to %d").format(p.num(a), p.num(b)) else "${p.num(a)}–${p.num(b)}" }
        return if (days.size == 1) p.dayName(days[0]) else tr("Ngày ", "Days ") + text
    }

    /** Tên hiển thị kèm nhãn khi là một ngày (vd "Ngày 4 · Vipassana"), hoặc "Ngày 2–3, 5–9" khi nhiều ngày. */
    fun fullTitle(p: Program, days: List<Int>): String =
        if (days.size == 1) p.fullDayName(days[0]) else title(p, days)

    private val RANGE_RE = Regex("^(-?\\d+)(?:\\s*-\\s*(-?\\d+))?$")

    /**
     * Đọc chuỗi ngày người dùng gõ theo số ngày hiển thị của [p] (vd `"1, 2, 3"`, `"6-12"`, `"2, 3, 5-9"`, `"-1-0"`).
     * Hỗ trợ dấu phẩy, chấm phẩy, gạch nối `-`, `–`, `—`.
     */
    fun parseSpec(p: Program, text: String): SpecResult {
        val cleaned = text.replace('–', '-').replace('—', '-').trim()
        if (cleaned.isEmpty()) return SpecResult(emptyList())
        val minNum = p.firstNum
        val maxNum = p.lastNum
        val out = LinkedHashSet<Int>()
        for (raw in cleaned.split(',', ';')) {
            val tok = raw.trim()
            if (tok.isEmpty()) continue
            val m = RANGE_RE.matchEntire(tok)
                ?: return SpecResult(emptyList(), tr("Chưa hiểu \"%s\". Gõ như 1, 2, 3 hoặc 6-12.", "Could not understand \"%s\". Type like 1, 2, 3 or 6-12.").format(tok))
            var a = m.groupValues[1].toIntOrNull()
                ?: return SpecResult(emptyList(), tr("Chưa hiểu \"%s\". Gõ như 1, 2, 3 hoặc 6-12.", "Could not understand \"%s\". Type like 1, 2, 3 or 6-12.").format(tok))
            var b = if (m.groupValues[2].isEmpty()) a else m.groupValues[2].toIntOrNull()
                ?: return SpecResult(emptyList(), tr("Chưa hiểu \"%s\". Gõ như 1, 2, 3 hoặc 6-12.", "Could not understand \"%s\". Type like 1, 2, 3 or 6-12.").format(tok))
            if (a > b) { val tmp = a; a = b; b = tmp }
            if (a < minNum || b > maxNum) {
                return SpecResult(emptyList(), tr("Khóa này chỉ có Ngày %d đến Ngày %d.", "This course only has Day %d to Day %d.").format(minNum, maxNum))
            }
            for (n in a..b) {
                val idx = if (p.isCourse) n + p.startIndex else n - 1
                if (idx in 0 until p.dayCount) out += idx
            }
        }
        return SpecResult(out.sorted())
    }

    /** Chuyển danh sách chỉ số ngày thành chuỗi gõ gọn cho ô nhập (vd `"-1 - 0, 2-3, 5-9"`). */
    fun formatSpec(p: Program, indices: Collection<Int>): String {
        val runs = mutableListOf<IntArray>()
        indices.distinct().sorted().forEach { d -> runs.lastOrNull()?.takeIf { it[1] == d - 1 }?.let { it[1] = d } ?: runs.add(intArrayOf(d, d)) }
        return runs.joinToString(", ") { (a, b) ->
            val na = p.num(a); val nb = p.num(b)
            when {
                a == b -> "$na"
                na < 0 -> "$na - $nb"
                else -> "$na-$nb"
            }
        }
    }

    /**
     * So sánh chuông giữa hai ngày: từ [fromBells] chuyển sang [toBells] sẽ đổi những chuông nào (Mẫu 32.2, 32.3).
     * Bỏ qua khác biệt chỉ ở giờ chuông cuối nếu hai ngày đều có cùng chuông cuối (tên gốc + nhạc giống nhau).
     */
    fun diffBells(fromBells: List<Bell>, toBells: List<Bell>): List<String> {
        val fSorted = fromBells.sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
        val tSorted = toBells.sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
        val sameVarLast = fSorted.size >= 2 && tSorted.size >= 2 && lastKey(fSorted.last()) == lastKey(tSorted.last())
        val a = (if (sameVarLast) fSorted.dropLast(1) else fSorted).toMutableList()
        val b = (if (sameVarLast) tSorted.dropLast(1) else tSorted).toMutableList()
        val out = ArrayList<Pair<Int, String>>()

        fun eat(match: (Bell, Bell) -> Boolean, describe: ((Bell, Bell) -> String)?) {
            val iter = a.iterator()
            while (iter.hasNext()) {
                val x = iter.next()
                val idx = b.indexOfFirst { match(x, it) }
                if (idx >= 0) {
                    val y = b.removeAt(idx)
                    iter.remove()
                    if (describe != null) out += y.minuteOfDay to describe(x, y)
                }
            }
        }
        // 1. Giống hệt
        eat({ x, y -> key(x) == key(y) }, null)
        // 2. Cùng tên gốc, đổi giờ hoặc nhạc
        eat({ x, y -> Names.stripTime(x.name) == Names.stripTime(y.name) }) { x, y ->
            val base = Names.bell(Names.stripTime(y.name))
            if (x.minuteOfDay != y.minuteOfDay) "%s → %s %s".format(Courses.hhmm(x.minuteOfDay), Courses.hhmm(y.minuteOfDay), base)
            else "%s %s".format(Courses.hhmm(y.minuteOfDay), base)
        }
        // 3. Cùng giờ, đổi tên
        eat({ x, y -> x.minuteOfDay == y.minuteOfDay }) { x, y ->
            "%s %s → %s".format(Courses.hhmm(x.minuteOfDay), Names.bell(Names.stripTime(x.name)), Names.bell(Names.stripTime(y.name)))
        }
        // 4. Bỏ / Thêm
        a.forEach { x -> out += x.minuteOfDay to tr("Bỏ %s %s", "Remove %s %s").format(Courses.hhmm(x.minuteOfDay), Names.bell(Names.stripTime(x.name))) }
        b.forEach { y -> out += y.minuteOfDay to tr("Thêm %s %s", "Add %s %s").format(Courses.hhmm(y.minuteOfDay), Names.bell(Names.stripTime(y.name))) }
        return out.sortedBy { it.first }.map { it.second }
    }

    /** Chia tập ngày [days] thành các phía đang có chuông giống nhau, phía đông ngày hơn đứng trước (Mẫu 32.3). */
    fun sides(days: List<Int>, allBells: List<Bell>): List<List<Int>> {
        val byDay = allBells.groupBy { it.day }
        val map = LinkedHashMap<String, MutableList<Int>>()
        days.distinct().sorted().forEach { d ->
            val l = byDay[d].orEmpty().sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
            map.getOrPut(daySignature(l)) { mutableListOf() } += d
        }
        return map.values.sortedWith(compareByDescending<List<Int>> { it.size }.thenBy { it.first() })
    }

    /**
     * Gộp các ngày [targetDays] thành một nhóm, lấy chuông theo [sourceDay] (Mẫu 32.2–32.4, 32.8).
     * Giữ nguyên nhãn ngày, bài Doha theo ngày và giờ chuông cuối riêng của từng ngày (nếu ngày đó đã có chuông cuối cùng kiểu).
     */
    suspend fun mergeDays(ctx: Context, programId: Long, targetDays: Collection<Int>, sourceDay: Int) {
        val ds = targetDays.distinct().sorted()
        if (ds.size < 2) return
        val db = AppDb.get(ctx)
        db.withTransaction {
            val p = db.programs().get(programId) ?: return@withTransaction
            val valid = ds.filter { it in 0 until p.dayCount }
            if (valid.size < 2) return@withTransaction
            val allBells = db.bells().program(programId)
            val byDay = allBells.groupBy { it.day }.mapValues { (_, l) -> l.sortedWith(compareBy({ it.minuteOfDay }, { it.id })) }
            val srcBells = byDay[sourceDay].orEmpty()
            val srcSig = daySignature(srcBells)
            val srcLast = srcBells.lastOrNull()

            for (d in valid) {
                val cur = byDay[d].orEmpty()
                if (daySignature(cur) == srcSig) continue
                val curLast = cur.lastOrNull()
                val keepLastTime = srcBells.size >= 2 && cur.size >= 2 && srcLast != null && curLast != null && lastKey(curLast) == lastKey(srcLast)
                db.bells().deleteDay(programId, d)
                val toInsert = srcBells.mapIndexed { idx, b ->
                    val stripped = PlayPos.strip(b.parts)
                    if (keepLastTime && idx == srcBells.lastIndex) {
                        b.copy(id = 0, programId = programId, day = d, originId = null, hour = curLast!!.hour, minute = curLast.minute, name = curLast.name, parts = stripped)
                    } else {
                        b.copy(id = 0, programId = programId, day = d, originId = null, parts = stripped)
                    }
                }
                if (toInsert.isNotEmpty()) db.bells().insertAll(toInsert)
            }

            // Cập nhật dayGroups: gỡ các ngày trong valid khỏi nhóm cũ; chỉ cần gắn nhóm "+ " nếu còn ngày ngoài nhóm có cùng chữ ký chuông.
            val targetSet = valid.toSet()
            val remaining = parseRaw(p.dayGroups, p.dayCount).map { g -> g.filter { it !in targetSet } }.filter { it.isNotEmpty() }.toMutableList()
            val taggedOther = remaining.flatten().toSet()
            val clashOutside = (0 until p.dayCount).any { d ->
                d !in targetSet && d !in taggedOther && daySignature(byDay[d].orEmpty()) == srcSig
            }
            if (clashOutside) remaining += valid
            db.programs().update(p.copy(dayGroups = formatRaw(remaining, p.dayCount)))
        }
    }

    /** Tách một hoặc nhiều ngày ra sửa riêng. */
    suspend fun splitDays(ctx: Context, programId: Long, days: Collection<Int>) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            val p = db.programs().get(programId) ?: return@withTransaction
            val cut = days.filter { it in 0 until p.dayCount }.toSet()
            if (cut.isEmpty()) return@withTransaction
            val existing = parseRaw(p.dayGroups, p.dayCount)
                .map { g -> g.filter { it !in cut } }
                .filter { it.isNotEmpty() }
            val added = cut.map { listOf(it) }
            db.programs().update(p.copy(dayGroups = formatRaw(existing + added, p.dayCount)))
        }
    }

    /** Đưa về nhóm tự động của mẫu (không đổi chuông nào). */
    suspend fun resetAuto(ctx: Context, programId: Long) {
        val db = AppDb.get(ctx)
        db.programs().get(programId)?.let { p ->
            db.programs().update(p.copy(dayGroups = Presets.defaultDayGroups(p)))
        }
    }

    suspend fun split(ctx: Context, programId: Long, day: Int) = splitDays(ctx, programId, listOf(day))

    suspend fun join(ctx: Context, programId: Long, day: Int) {
        val db = AppDb.get(ctx)
        db.programs().get(programId)?.let { p ->
            val updated = parseRaw(p.dayGroups, p.dayCount).map { g -> g.filter { it != day } }.filter { it.isNotEmpty() }
            db.programs().update(p.copy(dayGroups = formatRaw(updated, p.dayCount)))
        }
    }

    /** Chèn một ngày ở vị trí [at]: các ngày đã tách hoặc gộp tay từ đó lùi một số. */
    fun inserted(days: String, at: Int): String =
        parseRaw(days).map { g -> g.map { if (it >= at) it + 1 else it } }.let { formatRaw(it) }

    /** Xóa ngày [at]: xóa khỏi mọi nhóm/ngày ghi tay và lùi các ngày đứng sau lên một số. */
    fun deleted(days: String, at: Int): String =
        parseRaw(days).map { g -> g.filter { it != at }.map { if (it > at) it - 1 else it } }.filter { it.isNotEmpty() }.let { formatRaw(it) }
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
