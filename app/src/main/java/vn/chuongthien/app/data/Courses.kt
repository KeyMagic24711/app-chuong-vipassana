package vn.chuongthien.app.data

import android.content.Context
import androidx.room.withTransaction
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Lịch khóa thiền: khóa thiền chạy theo ngày, bản chạy riêng của khóa đang chạy, chuông sửa riêng một ngày.
 * [CourseRun.startDay] là ngày khai giảng (Ngày 0); các ngày âm của chương trình kêu vào những hôm trước đó.
 */
object Courses {
    const val UPCOMING = 0
    const val RUNNING = 1
    const val DONE = 2

    data class Info(
        val run: CourseRun,
        val program: Program?,
        /** Ngày lịch đầu tiên của khóa (ngày âm đầu tiên nếu có) */
        val first: Long,
        val last: Long,
        val state: Int,
        /** Ngày đang ở (khi đang chạy), đánh số như người dùng thấy: Ngày 0 là ngày khai giảng, trước đó số âm */
        val dayNow: Int,
        /** Số ngày đầu tiên và cuối cùng của khóa (vd. -1 và 11) */
        val firstNum: Int = 0,
        val lastNum: Int = 0,
    ) {
        val days get() = (last - first + 1).toInt()
    }

    private val dm = DateTimeFormatter.ofPattern("dd/MM")
    private val dmy = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    fun dm(d: Long): String = LocalDate.ofEpochDay(d).format(dm)
    fun dmy(d: Long): String = LocalDate.ofEpochDay(d).format(dmy)
    fun weekday(d: LocalDate): String = when (d.dayOfWeek.value) {
        1 -> "Thứ Hai"; 2 -> "Thứ Ba"; 3 -> "Thứ Tư"; 4 -> "Thứ Năm"; 5 -> "Thứ Sáu"; 6 -> "Thứ Bảy"; else -> "Chủ Nhật"
    }
    fun longDate(d: Long): String = LocalDate.ofEpochDay(d).let { "${weekday(it)} ${it.format(dmy)}" }

    fun today(): Long = LocalDate.now().toEpochDay()

    suspend fun programOf(db: AppDb, r: CourseRun): Program? =
        (if (r.copyId > 0) db.programs().get(r.copyId) else null) ?: db.programs().get(r.programId)

    fun dayCountOf(r: CourseRun, p: Program?): Int = if (r.dayCount > 0) r.dayCount else p?.dayCount ?: 1

    fun lastDay(r: CourseRun, p: Program?): Long = Plan.firstDay(r, p) + dayCountOf(r, p) - 1

    fun info(r: CourseRun, p: Program?, today: Long = today()): Info {
        val last0 = lastDay(r, p)
        val ended = if (r.endedAt > 0) Plan.dateOf(r.endedAt).toEpochDay() else Long.MAX_VALUE
        val last = minOf(last0, ended)
        val first = Plan.firstDay(r, p)
        val state = when {
            r.endedAt > 0 && ended <= today -> DONE
            today < first -> UPCOMING
            today > last0 -> DONE
            else -> RUNNING
        }
        val firstNum = -(p?.start ?: 0)
        return Info(r, p, first, last, state, (today - r.startDay).toInt(), firstNum, firstNum + dayCountOf(r, p) - 1)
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

    /** Ngày lịch đầu tiên và cuối cùng nếu xếp chương trình [p] khai giảng (Ngày 0) vào [startDay]. */
    fun span(p: Program, startDay: Long): Pair<Long, Long> =
        (startDay - p.start).let { it to it + p.dayCount - 1 }

    /** Ngày khai giảng sao cho hôm nay là Ngày [numToday] của khóa. */
    fun startDayFor(numToday: Int): Long = today() - numToday

    /** [startDay] là ngày khai giảng (Ngày 0). Xếp vào hôm nay hoặc ngày đã qua vẫn được; chuông đã qua không kêu bù. */
    suspend fun add(ctx: Context, programId: Long, startDay: Long, remind: Boolean): Long {
        val db = AppDb.get(ctx)
        val p = db.programs().get(programId) ?: return 0
        val id = db.runs().insert(CourseRun(programId = programId, name = p.name, startDay = startDay, remind = remind))
        ensureCopies(ctx)
        return id
    }

    suspend fun update(ctx: Context, r: CourseRun) {
        AppDb.get(ctx).runs().update(r)
        ensureCopies(ctx)
    }

    suspend fun delete(ctx: Context, r: CourseRun) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            if (r.copyId > 0) dropProgram(db, r.copyId)
            db.runs().delete(r)
        }
    }

    /** Dừng khóa đang chạy: các chuông còn lại của khóa không kêu, về Chế độ mặc định từ chuông kế tiếp. */
    suspend fun stop(ctx: Context, r: CourseRun) {
        AppDb.get(ctx).runs().update(r.copy(endedAt = System.currentTimeMillis(), endNotified = true))
    }

    /** Bắt đầu khóa thiền ngay: hôm nay là Ngày [numToday]; lưu như một lịch trong Lịch khóa thiền. */
    suspend fun startNow(ctx: Context, programId: Long, numToday: Int): Long =
        add(ctx, programId, startDayFor(numToday), remind = false)

    /** Từ hôm nay chuông chạy theo Ngày [newDay] (có thể là ngày âm). */
    suspend fun changeDay(ctx: Context, r: CourseRun, newDay: Int) {
        AppDb.get(ctx).runs().update(r.copy(startDay = today() - newDay))
    }

    /** Chép chương trình cùng mọi chuông. Trả về id mới và bảng đổi id chuông. */
    suspend fun copyProgram(db: AppDb, src: Program, runOf: Long? = null, forDay: Long? = null, name: String = src.name): Pair<Long, Map<Long, Long>> {
        val id = db.programs().insert(
            src.copy(id = 0, name = name, runOf = runOf, forDay = forDay, createdAt = System.currentTimeMillis())
        )
        val map = HashMap<Long, Long>()
        db.bells().program(src.id).forEach { b -> map[b.id] = db.bells().insert(b.copy(id = 0, programId = id)) }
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

    /** Dọn bản chạy riêng của khóa đã xong, chuông sửa riêng của ngày đã qua, lịch đã qua quá 60 ngày. */
    suspend fun housekeeping(ctx: Context) {
        val db = AppDb.get(ctx)
        val t = today()
        db.withTransaction {
            db.runs().all().forEach { r ->
                val i = info(r, programOf(db, r), t)
                if (i.state != DONE) return@forEach
                if (r.copyId > 0) {
                    dropProgram(db, r.copyId)
                    db.runs().update(r.copy(copyId = -1))
                }
                if (i.last < t - 60) db.runs().delete(r)
            }
            db.programs().overridesBefore(t).forEach { dropProgram(db, it.id) }
        }
    }

    /** Chương trình chuông sửa riêng cho ngày [day] (chép từ Chế độ mặc định nếu chưa có; không có mặc định thì là ngày trống). */
    suspend fun overrideFor(ctx: Context, day: Long): Pair<Program, Map<Long, Long>> {
        val db = AppDb.get(ctx)
        db.programs().forDay(day)?.let { return it to emptyMap() }
        val def = Plan.defaultProgram(ctx)
            ?: return db.programs().insert(Program(name = "", isCourse = false, dayCount = 1, forDay = day)).let { db.programs().get(it)!! to emptyMap<Long, Long>() }
        val (id, map) = copyProgram(db, def, forDay = day)
        return db.programs().get(id)!! to map
    }
}
