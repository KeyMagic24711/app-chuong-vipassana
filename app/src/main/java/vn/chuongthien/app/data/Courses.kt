package vn.chuongthien.app.data

import android.content.Context
import androidx.room.withTransaction
import java.time.LocalDate
import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr

/** Lịch khai giảng: khóa thiền chạy theo ngày, bản chạy riêng của khóa đang chạy, chuông sửa riêng một ngày. */
object Courses {
    const val UPCOMING = 0
    const val RUNNING = 1
    const val DONE = 2

    data class Info(
        val run: CourseRun,
        val program: Program?,
        /** epochDay của ngày đầu tiên trong danh sách (có thể là Ngày -1) */
        val first: Long,
        val last: Long,
        val state: Int,
        /** Số ngày đang ở (khi đang chạy): 0 là ngày khai giảng, âm là trước khai giảng */
        val dayNow: Int,
    ) {
        val days get() = (last - first + 1).toInt()
        /** epochDay của Ngày 0 (ngày khai giảng) */
        val zero get() = run.startDay
        val name get() = runLabel(run.name)
        val firstNum get() = (first - run.startDay).toInt()
        val lastNum get() = (last - run.startDay).toInt()
        /** Mục T (1.6b): hôm nay là ngày chuẩn bị (trước Ngày 0): chuông chuẩn bị có thể kêu nhưng khóa chưa tính là đang chạy. */
        val prep get() = state == RUNNING && dayNow < 0
        /** Khóa đang chạy, từ Ngày 0 trở đi. */
        val live get() = state == RUNNING && dayNow >= 0
        /** Mục Q (1.6b): ngày đầu để hiện trên lịch và danh sách (Ngày 0). */
        val shownFirst get() = minOf(maxOf(first, zero), last)
    }

    /** Tên khóa theo ngôn ngữ (chương trình có sẵn chưa đổi tên thì dịch). */
    fun runLabel(name: String): String = Program(name = name, isCourse = true, dayCount = 1).label

    fun dm(d: Long): String = Lang.dm(LocalDate.ofEpochDay(d))
    fun dmy(d: Long): String = Lang.dmy(LocalDate.ofEpochDay(d))
    fun weekday(d: LocalDate): String = Lang.weekday(d)
    fun longDate(d: Long): String = Lang.longDate(LocalDate.ofEpochDay(d))

    fun today(): Long = LocalDate.now().toEpochDay()

    suspend fun programOf(db: AppDb, r: CourseRun): Program? =
        (if (r.copyId > 0) db.programs().get(r.copyId) else null) ?: db.programs().get(r.programId)

    /** Số ngày đứng trước Ngày 0. */
    fun pre(p: Program?): Int = if (p != null && p.isCourse) p.startIndex.coerceIn(0, (p.dayCount - 1).coerceAtLeast(0)) else 0

    fun count(r: CourseRun, p: Program?): Int = if (r.dayCount > 0) r.dayCount else p?.dayCount ?: 1

    /** Ngày đầu tiên chuông kêu (ngày đầu trong danh sách, có thể trước ngày khai giảng). */
    fun firstDay(r: CourseRun, p: Program?): Long = r.startDay - pre(p)

    fun lastDay(r: CourseRun, p: Program?): Long = firstDay(r, p) + count(r, p) - 1

    /** Khoảng ngày khóa sẽ chạy nếu Ngày 0 là [zero]. */
    fun range(p: Program, zero: Long): LongRange = (zero - pre(p))..(zero - pre(p) + p.dayCount - 1)

    fun info(r: CourseRun, p: Program?, today: Long = today()): Info {
        val first = firstDay(r, p)
        val last0 = lastDay(r, p)
        val ended = if (r.endedAt > 0) Plan.dateOf(r.endedAt).toEpochDay() else Long.MAX_VALUE
        val last = minOf(last0, ended)
        val state = when {
            r.endedAt > 0 && ended <= today -> DONE
            today < first -> UPCOMING
            today > last0 -> DONE
            else -> RUNNING
        }
        return Info(r, p, first, last, state, (today - r.startDay).toInt())
    }

    suspend fun list(ctx: Context): List<Info> {
        val db = AppDb.get(ctx)
        val t = today()
        return db.runs().all().map { info(it, programOf(db, it), t) }
    }

    /**
     * Khóa đang chạy lúc này. Mục 6 (bản 1.3.1): ngày chung hai khóa thì theo giờ: trước giờ chuông đầu của khóa sau là
     * khóa trước, từ đó là khóa sau (như [Plan.of] chia ngày).
     */
    suspend fun running(ctx: Context): Info? {
        val l = list(ctx).filter { it.live }
        if (l.size <= 1) return l.firstOrNull()
        val now = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        val id = Plan.of(ctx, LocalDate.now()).slots.firstOrNull { now >= it.fromMin && now < it.toMin }?.day?.run?.id
        return l.firstOrNull { it.run.id == id } ?: l.maxByOrNull { it.first }
    }

    /** Mọi khóa đang chạy hôm nay (ngày chung có hai khóa). */
    suspend fun runningAll(ctx: Context): List<Info> = list(ctx).filter { it.state == RUNNING }

    /** Khóa đã có (chưa xong) trùng ngày với [first]..[last]. */
    suspend fun overlap(ctx: Context, first: Long, last: Long, exceptId: Long = 0): Info? =
        list(ctx).firstOrNull { it.run.id != exceptId && it.state != DONE && it.first <= last && first <= it.last }

    /* ---------- Mục 6 (bản 1.3.1): hai khóa chung một ngày ở chỗ nối ---------- */

    /** Chung một ngày hợp lệ (chuông khóa trước xong trước chuông đầu của khóa sau). */
    const val SHARE = 0
    /** Chung một ngày ở chỗ nối nhưng chuông trùng. */
    const val BELLS = 1
    /** Chung từ 2 ngày, hoặc nằm giữa khóa khác. */
    const val DAYS = 2

    /**
     * Kết quả so một khóa (đang xếp, hay khóa [mine]) với khóa [other]. [day]: ngày chung (epochDay). [otherEarlier]: khóa
     * kia là khóa trước. [until], [from]: phút trong ngày khóa trước kêu đến (hết bài), khóa sau kêu từ. Trùng chuông thì
     * [earlierBell] (chuông chưa xong của khóa trước) và [laterBell] (chuông đầu của khóa sau).
     */
    data class Clash(
        val other: Info, val kind: Int, val day: Long = 0, val otherEarlier: Boolean = false,
        val until: Int = 0, val from: Int = 24 * 60, val earlierBell: Bell? = null, val laterBell: Bell? = null,
        val mine: Info? = null,
    )

    /** Giờ dạng HH:MM của phút [m] trong ngày. */
    fun hhmm(m: Int): String = vn.chuongthien.app.Hours.hm(m)

    /**
     * Chuông ngày chung: khóa trước ([earlier], ngày cuối) phải xong trước chuông đầu của khóa sau ([later], ngày đầu).
     * Tính cả chuông đang tắt để màn Hôm nay chia nhóm đúng. Trả về (kêu đến, kêu từ, chuông trước, chuông sau);
     * hai chuông khác null là trùng.
     */
    fun fit(earlier: List<Bell>, later: List<Bell>, dur: (Long) -> Long, day: Long): Fit {
        val e = earlier.map { Overlap.span(it, dur, day, conservative = true) }
        val l = later.map { Overlap.span(it, dur, day, conservative = true) }
        val until = e.maxOfOrNull { ((it.end + 59_999) / 60_000).toInt() } ?: 0
        val first = later.minByOrNull { it.hour * 60 + it.minute }
        val from = first?.let { it.hour * 60 + it.minute } ?: 24 * 60
        val lStart = l.minOfOrNull { it.start } ?: Long.MAX_VALUE
        val laterBell = l.minByOrNull { it.start }?.bell
        // Chuông khóa trước kêu chưa xong khi chuông đầu khóa sau bắt đầu, hoặc giờ chuông không đứng trước giờ chuông đầu khóa sau.
        val bad = e.filter { it.end > lStart || it.bell.hour * 60 + it.bell.minute >= from }.maxByOrNull { it.end }?.bell
        return Fit(until, from, bad, if (bad != null) laterBell else null)
    }

    /* ---------- Mục AK (1.6b): khóa sau bỏ các chuông đầu bị trùng ở ngày chung ---------- */

    private fun metaOf(r: CourseRun) = if (r.meta.isBlank()) org.json.JSONObject() else runCatching { org.json.JSONObject(r.meta) }.getOrDefault(org.json.JSONObject())

    /** Phút mà khóa [r] bắt đầu kêu ở ngày đầu [first]; 0: đủ chuông. Mốc chỉ dùng cho đúng ngày đã hỏi, dời khóa thì hết hiệu lực. */
    fun cutOf(r: CourseRun, first: Long): Int = metaOf(r).let { if (it.optLong("catNgay", Long.MIN_VALUE) == first) it.optInt("catTu", 0) else 0 }

    fun withCut(r: CourseRun, first: Long, min: Int): CourseRun {
        val o = metaOf(r)
        if (min <= 0) { o.remove("catNgay"); o.remove("catTu") } else { o.put("catNgay", first); o.put("catTu", min) }
        return r.copy(meta = if (o.length() == 0) "" else o.toString())
    }

    /**
     * Đề nghị bỏ [dropped] (chuông đầu của khóa sau [laterName]) ở ngày chung [day]; khóa sau kêu từ [from].
     * [otherRun]: khóa sau là khóa đã xếp này (null: chính khóa đang xếp). [earlierBells]: chuông khóa trước kêu trong ngày đó.
     */
    data class Cut(
        val day: Long, val from: Int, val dropped: List<Bell>, val laterName: String, val earlierName: String,
        val earlierDay: String, val earlierBells: List<Bell>, val otherRun: Long? = null,
    )

    /**
     * Xếp [p] vào [first]..[last] mà trùng chuông với khóa khác thì bỏ được những chuông đầu nào của khóa sau.
     * Danh sách trống: không trùng gì. null: trùng mà không gỡ được bằng cách này (chung từ 2 ngày, hoặc bỏ rồi vẫn chồng).
     */
    suspend fun cuts(ctx: Context, p: Program, first: Long, last: Long, exceptId: Long = 0, cut: Int = 0): List<Cut>? {
        val db = AppDb.get(ctx)
        val dur = vn.chuongthien.app.alarm.Scheduler.durations(ctx)
        val out = mutableListOf<Cut>()
        for (o in list(ctx).filter { it.run.id != exceptId && it.state != DONE }) {
            val c = compare(db, dur, p, first, last, o, cut = cut) ?: continue
            if (c.kind == SHARE) continue
            if (c.kind == DAYS) return null
            val op = o.program ?: return null
            val later = if (c.otherEarlier) p else op
            val earlier = if (c.otherEarlier) op else p
            val earlierFirst = if (c.otherEarlier) o.first else first
            val lb = bellsOf(db, later, c.day, c.day)
            val eb = lastBells(earlier, bellsOf(db, earlier, earlierFirst, c.day))
            val from = Presets.openMin(later) ?: run {
                val end = eb.maxOfOrNull { Overlap.span(it, dur, c.day, conservative = true).end } ?: 0L
                lb.filter { Overlap.span(it, dur, c.day, conservative = true).start >= end }.minOfOrNull { it.minuteOfDay } ?: return null
            }
            val (drop, keep) = lb.partition { it.minuteOfDay < from }
            if (drop.isEmpty() || keep.isEmpty() || !fit(eb, keep, dur, c.day).ok) return null
            out += Cut(c.day, keep.minOf { it.minuteOfDay }, drop.sortedBy { it.minuteOfDay }, later.label, earlier.label,
                earlier.dayName((c.day - earlierFirst).toInt()), eb.sortedBy { it.minuteOfDay }, if (c.otherEarlier) null else o.run.id)
        }
        return out
    }

    /** Ghi mốc cắt vào các khóa đã xếp (khóa đang xếp thì nơi gọi tự ghi bằng [withCut]). */
    suspend fun applyCuts(ctx: Context, cuts: List<Cut>) {
        val db = AppDb.get(ctx)
        cuts.forEach { c -> c.otherRun?.let { id -> db.runs().get(id)?.let { db.runs().update(withCut(it, c.day, c.from)) } } }
    }

    /** Chuông còn kêu ở ngày cuối của [p] (mục G: từ giờ về chuông ngày thường thì khóa thôi kêu). */
    private fun lastBells(p: Program?, l: List<Bell>): List<Bell> {
        val c = p?.let { Presets.lastDayCut(it) } ?: return l
        return l.filter { it.minuteOfDay < c }
    }

    data class Fit(val until: Int, val from: Int, val earlierBell: Bell?, val laterBell: Bell?) {
        val ok get() = earlierBell == null
    }

    /** Chuông của khóa [i] (chương trình [p]) vào ngày [d]. */
    private suspend fun bellsOf(db: AppDb, p: Program?, first: Long, d: Long): List<Bell> {
        if (p == null || p.id <= 0) return emptyList()
        val idx = (d - first).toInt()
        if (idx !in 0 until p.dayCount.coerceAtLeast(1)) return emptyList()
        return PlayPos.withPos(db, db.bells().day(p.id, idx))
    }

    /** So khoảng ngày [first]..[last] của chương trình [p] với khóa [o]; null là không chung ngày nào. */
    private suspend fun compare(db: AppDb, dur: (Long) -> Long, p: Program?, first: Long, last: Long, o: Info, mine: Info? = null, cut: Int = 0): Clash? {
        if (!(o.first <= last && first <= o.last)) return null
        val otherEarlier = o.last == first && o.first < first
        val mineEarlier = last == o.first && first < o.first
        if (!otherEarlier && !mineEarlier) return Clash(o, DAYS, mine = mine)
        val day = if (otherEarlier) first else last
        val mineBells = bellsOf(db, p, first, day)
        val otherBells = bellsOf(db, o.program, o.first, day)
        // Khóa trước: chỉ tính chuông trước giờ về ngày thường (mục G). Khóa sau: chỉ tính chuông từ mốc cắt (mục AK).
        val f = if (otherEarlier) fit(lastBells(o.program, otherBells), mineBells.filter { it.minuteOfDay >= cut }, dur, day)
        else cutOf(o.run, o.first).let { oc -> fit(lastBells(p, mineBells), otherBells.filter { it.minuteOfDay >= oc }, dur, day) }
        return Clash(o, if (f.ok) SHARE else BELLS, day, otherEarlier, f.until, f.from, f.earlierBell, f.laterBell, mine)
    }

    /**
     * Mục 6: xếp chương trình [p] vào [first]..[last] thì chung ngày với khóa nào. Trả về trường hợp nặng nhất (chung từ
     * 2 ngày, rồi trùng chuông, rồi chung một ngày hợp lệ); null là không chung ngày nào.
     */
    suspend fun clash(ctx: Context, p: Program?, first: Long, last: Long, exceptId: Long = 0, cut: Int = 0): Clash? {
        val db = AppDb.get(ctx)
        val dur = vn.chuongthien.app.alarm.Scheduler.durations(ctx)
        return list(ctx).filter { it.run.id != exceptId && it.state != DONE }
            .mapNotNull { compare(db, dur, p, first, last, it, cut = cut) }.maxByOrNull { it.kind }
    }

    /** Mọi cặp khóa (chưa xong) đang trùng (chung từ 2 ngày hoặc trùng chuông). */
    suspend fun clashes(ctx: Context): List<Clash> {
        val db = AppDb.get(ctx)
        val dur = vn.chuongthien.app.alarm.Scheduler.durations(ctx)
        val l = list(ctx).filter { it.state != DONE }.sortedBy { it.first }
        val out = mutableListOf<Clash>()
        for (a in l.indices) for (b in a + 1 until l.size) {
            val x = l[a]
            compare(db, dur, x.program, x.first, x.last, l[b], mine = x, cut = cutOf(x.run, x.first))?.takeIf { it.kind != SHARE }?.let { out += it }
        }
        return out
    }

    /** Sửa chương trình hay chuông làm hai khóa trùng nhau (mục 6, điểm 4): không lưu gì, báo [message]. */
    class ClashException(val clash: Clash) : Exception("course clash")

    /**
     * Chạy [block] trong một giao dịch; xong mà có cặp khóa mới trùng nhau thì hoàn lại mọi thay đổi và ném [ClashException].
     * Dùng cho thêm, xóa ngày, đổi ngày bắt đầu khóa của chương trình, sửa chuông (mục 6, điểm 4).
     */
    suspend fun <T> checked(ctx: Context, block: suspend () -> T): T {
        val db = AppDb.get(ctx)
        return db.withTransaction {
            val key = { c: Clash -> setOf(c.mine?.run?.id, c.other.run.id) }
            val before = clashes(ctx).map(key).toSet()
            val r = block()
            clashes(ctx).firstOrNull { key(it) !in before }?.let { throw ClashException(it) }
            r
        }
    }

    /** Câu báo khi sửa chương trình làm hai khóa trùng nhau (Bước 1, câu chữ mục 6). */
    fun changeMessage(c: Clash): String {
        val a = c.mine
        return tr("Không đổi được: khóa %s (%s) sẽ trùng chuông với khóa %s (%s) ở ngày %s.",
            "Can't change this: the %s course (%s) would overlap the bells of the %s course (%s) on %s.")
            .format(a?.name.orEmpty(), a?.let { dm(it.zero) }.orEmpty(), c.other.name, dm(c.other.zero), dm(if (c.kind == DAYS) maxOf(a?.first ?: c.other.first, c.other.first) else c.day))
    }

    /**
     * Câu báo khi sửa chuông ở ngày chung làm trùng (Bước 1, câu chữ mục 6): nêu chuông của khóa còn lại. [programId]:
     * chương trình có chuông vừa sửa. Không phải trùng chuông ở ngày chung thì dùng [changeMessage].
     */
    fun bellMessage(c: Clash, programId: Long): String {
        val e = c.earlierBell
        val l = c.laterBell
        if (c.kind != BELLS || e == null || l == null) return changeMessage(c)
        val earlier = if (c.otherEarlier) c.other else c.mine
        val later = if (c.otherEarlier) c.mine else c.other
        // Chuông vừa sửa thuộc khóa trước thì nêu chuông đầu của khóa sau, và ngược lại.
        val editedEarlier = earlier?.program?.id == programId
        val bell = if (editedEarlier) l else e
        val course = (if (editedEarlier) later else earlier)?.name.orEmpty()
        return tr("Giờ này trùng chuông %s %s của khóa %s ở ngày chung %s.", "This time overlaps the %s %s bell of the %s course on the shared day %s.")
            .format(hhmm(bell.hour * 60 + bell.minute), bell.shownName, course, dm(c.day))
    }

    /** Chương trình có đang nằm trong Lịch khai giảng (sắp tới hoặc đang chạy bằng chính nó) không. */
    suspend fun inSchedule(ctx: Context, programId: Long): Info? =
        list(ctx).firstOrNull { it.run.programId == programId && it.state != DONE }

    suspend fun add(ctx: Context, programId: Long, startDay: Long, remind: Boolean, meta: String = ""): Long {
        val db = AppDb.get(ctx)
        val p = db.programs().get(programId) ?: return 0
        val id = db.runs().insert(CourseRun(programId = programId, name = p.name, startDay = startDay, remind = remind, meta = meta))
        ensureCopies(ctx)
        return id
    }

    /** Sửa lịch. Khóa đang chạy mà đổi ngày để hôm nay nằm ngoài khóa thì bỏ bản chạy riêng (lần chạy sau chép lại từ chương trình gốc). */
    suspend fun update(ctx: Context, r: CourseRun) {
        val db = AppDb.get(ctx)
        val wasRunning = db.runs().all().firstOrNull { it.id == r.id }?.let { info(it, programOf(db, it)).live } == true
        var saved = r
        if (r.copyId > 0 && info(r, programOf(db, r)).state != RUNNING) {
            dropProgram(db, r.copyId)
            saved = r.copy(copyId = 0, dayCount = 0)
        }
        db.runs().update(saved)
        if (wasRunning && !info(saved, programOf(db, saved)).live) logEnd(ctx, saved.name) { tr("Đổi ngày khóa, ngày hiện tại không còn trong khóa", "Course dates changed, today is outside the course") }
        ensureCopies(ctx)
    }

    suspend fun delete(ctx: Context, r: CourseRun) {
        val db = AppDb.get(ctx)
        val wasRunning = info(r, programOf(db, r)).live
        Plan.keepAnchor(ctx)
        db.withTransaction {
            if (r.copyId > 0) dropProgram(db, r.copyId)
            db.runs().delete(r)
        }
        if (wasRunning) logEnd(ctx, r.name) { tr("Đã xóa khóa đang chạy", "Running course deleted") }
    }

    /** Dừng khóa đang chạy: các chuông còn lại của khóa không kêu, về Chế độ mặc định từ chuông kế tiếp. */
    suspend fun stop(ctx: Context, r: CourseRun) {
        AppDb.get(ctx).runs().update(r.copy(endedAt = System.currentTimeMillis(), endNotified = true))
        logEnd(ctx, r.name) { tr("Đã dừng khóa", "Course stopped") }
    }

    /** Ghi Lịch sử khi khóa đang chạy kết thúc giữa chừng, kèm chương trình chạy tiếp. */
    private suspend fun logEnd(ctx: Context, name: String, why: () -> String) {
        val def = Plan.defaultProgram(ctx)
        val detail = vn.chuongthien.app.both {
            val next = def?.let { tr("về Chế độ mặc định: ", "back to default mode: ") + it.label }
                ?: tr("chưa đặt Chế độ mặc định, không còn chuông nào", "no default mode set, no more bells")
            "${why()} · $next"
        }
        val now = System.currentTimeMillis()
        AppDb.get(ctx).history().insert(HistoryEntry(bellName = vn.chuongthien.app.both { runLabel(name) }, scheduledAt = now, status = "course", detail = detail, at = now))
    }

    /**
     * Từ hôm nay chuông chạy theo Ngày [newNum] (số hiện cho người dùng, có thể âm).
     * Mục 22: đọc lại khóa từ cơ sở dữ liệu rồi chỉ đổi ngày bắt đầu. [r] lấy từ màn hình có thể đã cũ (chưa có bản chạy
     * riêng tạo lúc 0 giờ); ghi đè bằng bản cũ sẽ làm khóa mất bản riêng và sửa ở Hôm nay sửa luôn chương trình gốc.
     * Khóa vừa thành đang chạy mà chưa có bản riêng thì tạo ngay.
     */
    suspend fun changeDay(ctx: Context, r: CourseRun, newNum: Int) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            val cur = db.runs().get(r.id) ?: return@withTransaction
            db.runs().update(cur.copy(startDay = today() - newNum))
        }
        ensureCopies(ctx)
    }

    /**
     * Đổi sang Ngày [newNum] làm khóa dài ra mà đè lên khóa đã xếp sau nó thì trả về khóa bị đè (không cho đổi):
     * một lúc chỉ chạy được một khóa, khóa sau sẽ mất ngày mà không ai biết.
     */
    suspend fun changeDayConflict(ctx: Context, i: Info, newNum: Int): Clash? {
        val first = firstDay(i.run.copy(startDay = today() - newNum), i.program)
        // Mục 6: chung một ngày ở chỗ nối mà chuông không trùng thì được.
        return clash(ctx, i.program, first, first + count(i.run, i.program) - 1, exceptId = i.run.id, cut = cutOf(i.run, first))?.takeIf { it.kind != SHARE }
    }

    /** Bắt đầu khóa ngay, không qua Lịch khóa thiền: hôm nay là Ngày [todayNum] của khóa. */
    suspend fun startNow(ctx: Context, programId: Long, todayNum: Int, meta: String = ""): Long {
        val id = add(ctx, programId, today() - todayNum, remind = false, meta = meta)
        return id
    }

    /** Khóa đang chạy bằng chương trình [programId] (đã có bản chạy riêng), hoặc null. */
    suspend fun runningOf(ctx: Context, programId: Long): Info? =
        runningAll(ctx).firstOrNull { it.run.programId == programId && it.run.copyId > 0 }

    /**
     * Các ngày (vị trí từ 0) của chương trình gốc [src] mà "Áp dụng cho khóa đang chạy" sẽ chép vào bản chạy riêng [copy]:
     * từ ngày mai của khóa đến hết những ngày có ở cả hai (rà soát thu5, B2, mockup M8d). Hôm nay không đổi.
     */
    fun applyRange(i: Info, src: Program, copy: Program, today: Long = today()): IntRange =
        ((today - i.first).toInt() + 1) until minOf(src.dayCount, copy.dayCount)

    /**
     * Áp dụng chương trình gốc cho khóa đang chạy: chuông (và nhãn ngày) của các ngày từ ngày mai trở đi thay cho chuông
     * cùng ngày trong bản chạy riêng của khóa. Ghi Lịch sử. Trả về số ngày đã chép.
     */
    suspend fun applyToRunning(ctx: Context, programId: Long): Int {
        val db = AppDb.get(ctx)
        val i = runningOf(ctx, programId) ?: return 0
        val src = db.programs().get(programId) ?: return 0
        val runCopy = db.programs().get(i.run.copyId) ?: return 0
        val days = applyRange(i, src, runCopy)
        if (days.isEmpty()) return 0
        db.withTransaction {
            days.forEach { d ->
                db.bells().deleteDay(runCopy.id, d)
                db.bells().day(src.id, d).forEach { b -> PlayPos.copy(db, b, db.bells().insert(b.copy(id = 0, programId = runCopy.id, originId = null)), restart = true) }
            }
            val l = runCopy.labels().toMutableList()
            val sl = src.labels()
            days.forEach { d -> if (d in l.indices && d in sl.indices) l[d] = sl[d] }
            db.programs().update(Presets.withLastDayCut(runCopy.withLabels(l), Presets.lastDayCut(src)))
            // Mục E (1.6b): lựa chọn riêng của khóa này vẫn giữ sau khi chép lại từ mẫu.
            CourseOpt.applyMeta(ctx, i.run, runCopy.id)
        }
        remark(ctx, i.run.id, src)
        val now = System.currentTimeMillis()
        db.history().insert(HistoryEntry(
            bellName = vn.chuongthien.app.both { runLabel(i.run.name) }, scheduledAt = now, status = "program", at = now,
            detail = vn.chuongthien.app.both { tr("Đã áp dụng chương trình gốc cho khóa đang chạy, từ %s", "Original program applied to the running course from %s").format(src.dayName(days.first)) },
        ))
        return days.count()
    }

    /* ---------- Mục U (1.6b): mẫu đã sửa sau khi khóa bắt đầu hay chưa ---------- */

    /** Dấu nội dung từng ngày của mẫu (chuông, nhãn), dòng cuối là giờ về chuông ngày thường. */
    private suspend fun marksOf(db: AppDb, p: Program): List<String> {
        val all = db.bells().program(p.id).groupBy { it.day }
        return (0 until p.dayCount).map { d ->
            val l = all[d].orEmpty().map { it.copy(id = 0, programId = 0, originId = null).toString() }.sorted()
            Integer.toHexString((l.toString() + p.label(d)).hashCode())
        } + (Presets.lastDayCut(p) ?: 0).toString()
    }

    /** Ghi nội dung hiện tại của mẫu làm mốc cho khóa [runId]. */
    private suspend fun remark(ctx: Context, runId: Long, p: Program) = Prefs(ctx).setRunMark(runId, marksOf(AppDb.get(ctx), p).joinToString(","))

    /**
     * Dấu của lần sửa mẫu mà khóa đang chạy [i] chưa có (ở những ngày còn áp dụng được); null: không có gì mới, hoặc người
     * dùng đã bấm bỏ qua đúng lần sửa này.
     */
    suspend fun pendingEdit(ctx: Context, i: Info, src: Program, copy: Program): String? {
        val pr = Prefs(ctx)
        val old = pr.runMark(i.run.id)?.split(",") ?: run { remark(ctx, i.run.id, src); return null }
        val now = marksOf(AppDb.get(ctx), src)
        val days = applyRange(i, src, copy)
        if (days.isEmpty()) return null
        val changed = old.last() != now.last() || days.any { old.getOrNull(it) != now[it] || it >= old.size - 1 }
        return now.joinToString(",").takeIf { changed && it != pr.runMarkSkipped(i.run.id) }
    }

    fun skipEdit(ctx: Context, runId: Long, mark: String) = Prefs(ctx).setRunMarkSkipped(runId, mark)

    /** Chép chương trình cùng mọi chuông. Trả về id mới và bảng đổi id chuông. */
    suspend fun copyProgram(db: AppDb, src: Program, runOf: Long? = null, forDay: Long? = null, name: String = src.name): Pair<Long, Map<Long, Long>> {
        val id = db.programs().insert(
            src.copy(id = 0, name = name, runOf = runOf, forDay = forDay, createdAt = System.currentTimeMillis())
        )
        val map = HashMap<Long, Long>()
        // Mục 7: bản riêng Hôm nay dùng chung vị trí phát với chuông gốc; bản chạy riêng của khóa có vị trí riêng, đi từ bài
        // đã chọn tay ở chương trình gốc (nếu có), coi như chưa phát.
        db.bells().program(src.id).forEach { b ->
            val n = db.bells().insert(b.copy(id = 0, programId = id, originId = if (forDay != null) PlayPos.key(b) else null))
            map[b.id] = n
            if (forDay == null && runOf != null) PlayPos.copy(db, b, n, restart = true)
        }
        return id to map
    }

    suspend fun dropProgram(db: AppDb, id: Long) {
        db.bells().deleteProgram(id)
        db.programs().get(id)?.let { db.programs().delete(it) }
    }

    /** Khóa bắt đầu chạy thì tạo bản chạy riêng, để sửa chương trình gốc không ảnh hưởng khóa đang chạy. */
    suspend fun ensureCopies(ctx: Context) {
        val db = AppDb.get(ctx)
        val t = today()
        db.withTransaction {
            db.runs().all().forEach { r ->
                if (r.copyId < 0L) return@forEach
                val p = db.programs().get(r.programId) ?: return@forEach
                if (r.copyId > 0L) {
                    // Khóa đang chạy từ bản cũ: lấy mẫu lúc này làm mốc (mục U).
                    if (Prefs(ctx).runMark(r.id) == null && info(r, programOf(db, r), t).state == RUNNING) remark(ctx, r.id, p)
                    return@forEach
                }
                val i = info(r, p, t)
                if (i.state != RUNNING) return@forEach
                // Mục T: ngày chuẩn bị trống chuông thì hôm đó chạy ngày thường, khóa chưa cần bản riêng.
                if (i.prep && db.bells().day(p.id, (t - i.first).toInt()).isEmpty()) return@forEach
                val (copyId, _) = copyProgram(db, p, runOf = p.id)
                db.runs().update(r.copy(copyId = copyId, dayCount = p.dayCount, name = p.name))
                CourseOpt.applyMeta(ctx, r, copyId)
                remark(ctx, r.id, p)
            }
        }
    }

    /** Dọn bản chạy riêng của khóa đã xong, bản chép theo ngày của bản cũ, lịch đã qua quá 6 tháng (anh chốt 15/12/2026, thay cho 60 ngày). */
    suspend fun housekeeping(ctx: Context) {
        val db = AppDb.get(ctx)
        val t = today()
        val cutoff = LocalDate.ofEpochDay(t).minusMonths(6).toEpochDay()
        Plan.keepAnchor(ctx)
        db.withTransaction {
            db.runs().all().forEach { r ->
                val i = info(r, programOf(db, r), t)
                if (i.state != DONE) return@forEach
                Prefs(ctx).setRunMark(r.id, null)
                if (r.copyId > 0) {
                    dropProgram(db, r.copyId)
                    db.runs().update(r.copy(copyId = -1))
                }
                if (i.last < cutoff) db.runs().delete(r)
            }
            // Bản riêng theo ngày của Chế độ mặc định: bỏ khi đã qua ngày hoặc không còn là Chế độ mặc định.
            val def = Prefs(ctx).defaultProgramId
            db.programs().overrides().filter { (it.forDay ?: 0) < t || it.runOf != def }.forEach { dropProgram(db, it.id) }
        }
    }
}
