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

    suspend fun running(ctx: Context): Info? = list(ctx).firstOrNull { it.state == RUNNING }

    /** Khóa đã có (chưa xong) trùng ngày với [first]..[last]. */
    suspend fun overlap(ctx: Context, first: Long, last: Long, exceptId: Long = 0): Info? =
        list(ctx).firstOrNull { it.run.id != exceptId && it.state != DONE && it.first <= last && first <= it.last }

    /** Chương trình có đang nằm trong Lịch khai giảng (sắp tới hoặc đang chạy bằng chính nó) không. */
    suspend fun inSchedule(ctx: Context, programId: Long): Info? =
        list(ctx).firstOrNull { it.run.programId == programId && it.state != DONE }

    suspend fun add(ctx: Context, programId: Long, startDay: Long, remind: Boolean): Long {
        val db = AppDb.get(ctx)
        val p = db.programs().get(programId) ?: return 0
        val id = db.runs().insert(CourseRun(programId = programId, name = p.name, startDay = startDay, remind = remind))
        ensureCopies(ctx)
        return id
    }

    /** Sửa lịch. Khóa đang chạy mà đổi ngày để hôm nay nằm ngoài khóa thì bỏ bản chạy riêng (lần chạy sau chép lại từ chương trình gốc). */
    suspend fun update(ctx: Context, r: CourseRun) {
        val db = AppDb.get(ctx)
        val wasRunning = db.runs().all().firstOrNull { it.id == r.id }?.let { info(it, programOf(db, it)).state == RUNNING } == true
        var saved = r
        if (r.copyId > 0 && info(r, programOf(db, r)).state != RUNNING) {
            dropProgram(db, r.copyId)
            saved = r.copy(copyId = 0, dayCount = 0)
        }
        db.runs().update(saved)
        if (wasRunning && info(saved, programOf(db, saved)).state != RUNNING) logEnd(ctx, saved.name) { tr("Đổi ngày khóa, ngày hiện tại không còn trong khóa", "Course dates changed, today is outside the course") }
        ensureCopies(ctx)
    }

    suspend fun delete(ctx: Context, r: CourseRun) {
        val db = AppDb.get(ctx)
        val wasRunning = info(r, programOf(db, r)).state == RUNNING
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
    suspend fun changeDayConflict(ctx: Context, i: Info, newNum: Int): Info? {
        val first = firstDay(i.run.copy(startDay = today() - newNum), i.program)
        return overlap(ctx, first, first + count(i.run, i.program) - 1, exceptId = i.run.id)
    }

    /** Bắt đầu khóa ngay, không qua Lịch khóa thiền: hôm nay là Ngày [todayNum] của khóa. */
    suspend fun startNow(ctx: Context, programId: Long, todayNum: Int): Long {
        val id = add(ctx, programId, today() - todayNum, remind = false)
        return id
    }

    /** Khóa đang chạy bằng chương trình [programId] (đã có bản chạy riêng), hoặc null. */
    suspend fun runningOf(ctx: Context, programId: Long): Info? =
        running(ctx)?.takeIf { it.run.programId == programId && it.run.copyId > 0 }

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
            db.programs().update(runCopy.withLabels(l))
        }
        val now = System.currentTimeMillis()
        db.history().insert(HistoryEntry(
            bellName = vn.chuongthien.app.both { runLabel(i.run.name) }, scheduledAt = now, status = "program", at = now,
            detail = vn.chuongthien.app.both { tr("Đã áp dụng chương trình gốc cho khóa đang chạy, từ %s", "Original program applied to the running course from %s").format(src.dayName(days.first)) },
        ))
        return days.count()
    }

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
                if (r.copyId != 0L) return@forEach
                val p = db.programs().get(r.programId) ?: return@forEach
                val i = info(r, p, t)
                if (i.state != RUNNING) return@forEach
                val (copyId, _) = copyProgram(db, p, runOf = p.id)
                db.runs().update(r.copy(copyId = copyId, dayCount = p.dayCount, name = p.name))
            }
        }
    }

    /** Dọn bản chạy riêng của khóa đã xong, bản chép theo ngày của bản cũ, lịch đã qua quá 6 tháng (anh chốt 15/12/2026, thay cho 60 ngày). */
    suspend fun housekeeping(ctx: Context) {
        val db = AppDb.get(ctx)
        val t = today()
        val cutoff = LocalDate.ofEpochDay(t).minusMonths(6).toEpochDay()
        db.withTransaction {
            db.runs().all().forEach { r ->
                val i = info(r, programOf(db, r), t)
                if (i.state != DONE) return@forEach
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
