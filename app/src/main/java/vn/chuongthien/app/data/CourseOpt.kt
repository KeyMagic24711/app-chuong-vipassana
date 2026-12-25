package vn.chuongthien.app.data

import vn.chuongthien.app.ui.hhmm
import android.content.Context
import org.json.JSONObject
import vn.chuongthien.app.Hours
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.tr
import java.time.LocalDate

/**
 * Chọn nhanh cho một khóa (bản 1.6b, mục E): thiền chung chiều Ngày 1 lúc 14:30 hay 14:00, và Doha buổi sáng. Mẫu khóa tự
 * khai có lựa chọn nào (meta "tuyChon"), app không dò theo tên khóa. Lựa chọn ghi trong lịch khóa ([CourseRun.meta]) và áp
 * vào bản chạy riêng khi khóa bắt đầu; mẫu gốc không đổi.
 */
object CourseOpt {
    const val SIT = "thienChung14"
    const val DOHA = "dohaTat"

    /** Một chuông đổi giờ: [from] là giờ của mẫu, [to] là giờ khác kèm tên mới. */
    data class Move(val from: Int, val to: Int, val name: String)

    data class Sit(val day: Int, val usual: String, val other: String, val moves: List<Move>)

    /** Lựa chọn của một khóa: null là không có (mẫu không khai, hoặc chuông liên quan đã bị sửa, xóa). */
    data class State(
        /** true: thiền chung chiều Ngày 1 lúc giờ khác (14:00). */
        val early: Boolean?,
        val doha: Boolean?,
        val sit: Sit? = null,
        /** Giờ Doha phát (phút trong ngày). */
        val dohaAt: Int = 0,
    ) {
        val any get() = early != null || doha != null
    }

    private fun min(s: String): Int = s.split(':').let { it[0].toInt() * 60 + it[1].toInt() }

    private fun opts(p: Program): JSONObject? =
        if (p.meta.isBlank()) null else runCatching { JSONObject(p.meta).optJSONObject("tuyChon") }.getOrNull()

    fun sit(p: Program): Sit? = opts(p)?.optJSONObject("thienChungNgay1")?.let { o ->
        runCatching {
            val a = o.getJSONArray("doi")
            Sit(p.startIndex + 1, o.getString("macDinh"), o.getString("khac"),
                List(a.length()) { i -> a.getJSONArray(i).let { Move(min(it.getString(0)), min(it.getString(1)), it.getString(2)) } })
        }.getOrNull()
    }

    private fun at(l: List<Bell>, min: Int, base: String) = l.firstOrNull { it.minuteOfDay == min && Names.stripTime(it.name) == base }

    private fun early(l: List<Bell>, s: Sit): Boolean? = when {
        s.moves.all { at(l, it.from, Names.stripTime(it.name)) != null } -> false
        s.moves.all { at(l, it.to, Names.stripTime(it.name)) != null } -> true
        else -> null
    }

    /** Chuông có bài Doha theo ngày khóa. */
    fun isDoha(b: Bell): Boolean = Ext.parse(b.parts)?.parts?.drop(1)?.any { it.byDay } == true

    private fun dohaOn(b: Bell) = Ext.parse(b.parts)?.parts?.drop(1)?.any { it.byDay && !it.disabled } == true

    /** Lựa chọn đang có ở chương trình [p] (mẫu hoặc bản chạy riêng). [run]: lịch chưa chạy thì lựa chọn nằm ở lịch. */
    suspend fun of(db: AppDb, p: Program, run: CourseRun? = null): State {
        val s = sit(p)
        val l = db.bells().program(p.id)
        val early = s?.let { x -> early(l.filter { it.day == x.day }, x) }
        val doha = l.filter(::isDoha).takeIf { opts(p)?.has("doha") == true && it.isNotEmpty() }
        val m = run?.takeIf { it.copyId <= 0 }?.let(::metaOf)
        return State(
            early = if (early != null && m?.has(SIT) == true) m.getBoolean(SIT) else early,
            doha = doha?.any(::dohaOn)?.let { on -> if (m?.has(DOHA) == true) !m.getBoolean(DOHA) else on },
            sit = s,
            dohaAt = doha?.firstOrNull()?.let { b -> Ext.parse(b.parts)!!.parts.first { it.byDay }.let { if (it.timing == Part.AFTER || it.sec == 0) b.minuteOfDay else it.sec / 60 } } ?: 0,
        )
    }

    private fun metaOf(r: CourseRun) = if (r.meta.isBlank()) JSONObject() else runCatching { JSONObject(r.meta) }.getOrDefault(JSONObject())

    /** Ghi lựa chọn vào lịch khóa. */
    fun with(r: CourseRun, early: Boolean?, doha: Boolean?): CourseRun {
        val o = metaOf(r)
        if (early != null) o.put(SIT, early)
        if (doha != null) o.put(DOHA, !doha)
        return r.copy(meta = if (o.length() == 0) "" else o.toString())
    }

    /** Áp lựa chọn trong lịch [r] vào chương trình [pid]. Gọi khi tạo bản chạy riêng, hoặc khi chép lại từ mẫu. */
    suspend fun applyMeta(ctx: Context, r: CourseRun, pid: Long) {
        val m = metaOf(r)
        if (m.has(SIT)) setEarly(ctx, pid, m.getBoolean(SIT))
        if (m.has(DOHA)) setDoha(ctx, pid, !m.getBoolean(DOHA))
    }

    suspend fun setEarly(ctx: Context, pid: Long, on: Boolean): Boolean {
        val db = AppDb.get(ctx)
        val p = db.programs().get(pid) ?: return false
        val s = sit(p) ?: return false
        val l = db.bells().day(pid, s.day)
        if (early(l, s) != !on) return false
        val usual = Presets.presetId(p)?.let { Presets.byId(ctx, it) }?.days?.getOrNull(s.day)?.bells.orEmpty()
        val moved = s.moves.map { m ->
            val base = Names.stripTime(m.name)
            val b = at(l, if (on) m.from else m.to, base)!!
            val min = if (on) m.to else m.from
            // Về giờ của mẫu thì lấy lại đúng tên trong mẫu có sẵn ("Thiền theo hướng dẫn 15:40").
            val name = if (on) m.name else usual.firstOrNull { it.hour * 60 + it.minute == m.from }?.name ?: base
            b to b.copy(hour = min / 60, minute = min % 60, name = name)
        }
        val ids = moved.map { it.first.id }.toSet()
        val stay = l.filter { it.id !in ids }.map { it.minuteOfDay }.toSet()
        if (moved.any { it.second.minuteOfDay in stay }) return false
        moved.forEach { db.bells().update(it.second) }
        return true
    }

    /** Bật, tắt phần phát thêm; danh sách bài giữ nguyên để bật lại. Trả về các chuông có Doha. */
    suspend fun setDoha(ctx: Context, pid: Long, on: Boolean): List<Bell> {
        val db = AppDb.get(ctx)
        val l = db.bells().program(pid).filter(::isDoha)
        l.forEach { b ->
            val e = Ext.parse(b.parts) ?: return@forEach
            db.bells().update(b.copy(parts = e.copy(parts = e.parts.map { if (it.byDay) it.copy(disabled = !on) else it }).toJson()))
        }
        return l
    }

    /** Đổi giờ thiền chung chiều thì rơi đúng phút chuông [bell] nên không đổi gì (A7). */
    class SameMinute(val bell: Bell) : Exception("same minute") {
        val text get() = tr("Chưa đổi được: trùng giờ với chuông %s %s ở Ngày 1. Dời chuông đó trước.", "Not changed: same time as the %s %s bell on Day 1. Move that bell first.")
            .format(bell.hhmm(), bell.shownName)
    }

    /** Chuông khác đang đứng đúng phút sẽ dời tới; null là đổi được. */
    private suspend fun blocker(db: AppDb, pid: Long, on: Boolean): Bell? {
        val s = db.programs().get(pid)?.let(::sit) ?: return null
        val l = db.bells().day(pid, s.day)
        if (early(l, s) != !on) return null
        val ids = s.moves.mapNotNull { m -> at(l, if (on) m.from else m.to, Names.stripTime(m.name))?.id }.toSet()
        val to = s.moves.map { if (on) it.to else it.from }.toSet()
        return l.firstOrNull { it.id !in ids && it.minuteOfDay in to }
    }

    /** Đổi lựa chọn của khóa đang chạy [run]: ghi cả vào lịch (để chép lại từ mẫu thì vẫn còn) và bản chạy riêng. */
    suspend fun change(ctx: Context, run: CourseRun, early: Boolean? = null, doha: Boolean? = null) {
        val db = AppDb.get(ctx)
        if (early != null) blocker(db, if (run.copyId > 0) run.copyId else run.programId, early)?.let { throw SameMinute(it) }
        db.runs().get(run.id)?.let { db.runs().update(with(it, early, doha)) }
        if (run.copyId > 0) {
            if (early != null) setEarly(ctx, run.copyId, early)
            if (doha != null) setDoha(ctx, run.copyId, doha)
        }
    }

    /** Bài Doha của [pid] chưa có trên máy, và tổng dung lượng (0: chưa biết). */
    suspend fun missingDoha(ctx: Context, pid: Long): Pair<List<Ringtone>, Long> {
        val db = AppDb.get(ctx)
        val ids = db.bells().program(pid).filter(::isDoha).flatMap { b -> Ext.parse(b.parts)!!.parts.filter { it.byDay }.flatMap { it.items.flatten() } }.toSet()
        val l = db.ringtones().all().filter { it.id in ids && it.remoteKey != null && !Library.downloaded(ctx, it) }
        val sizes = Presets.load(ctx).audio.values.associate { it.key to it.size }
        return l to l.sumOf { sizes[it.remoteKey] ?: 0L }
    }

    /**
     * Còn hỏi giờ thiền chung chiều không: từ Ngày -1 (thiền sư tới trung tâm mới quyết, nên lúc xếp lịch không hỏi) tới Ngày 1,
     * trước giờ chuông sớm nhất của cả hai cách.
     */
    fun sitOpen(s: Sit, day: Int, minute: Int): Boolean = day in s.day - 2 until s.day || day == s.day && minute < lastMinute(s)

    private fun lastMinute(s: Sit) = s.moves.minOf { minOf(it.from, it.to) }

    /** Lựa chọn còn đang hỏi của khóa chạy ngày [today], để báo cho Bell Remote; null là không hỏi gì. */
    suspend fun asking(ctx: Context, today: LocalDate, minute: Int): Triple<Plan.Day, CourseRun, State>? {
        val m = Plan.of(ctx, today).main
        val run = m.run ?: return null
        val o = of(AppDb.get(ctx), m.program).takeIf { it.any } ?: return null
        return if (o.sit != null && sitOpen(o.sit, m.day, minute)) Triple(m, run, o) else null
    }

    /** Lúc thôi hỏi: phút [lastMinute] của Ngày 1. */
    fun until(s: Sit, today: LocalDate, day: Int): Long = Missed.since(today.plusDays((s.day - day).toLong())) + lastMinute(s) * 60_000L

    /** Doha đang phát thì dừng (tắt Doha giữa lúc phát). [l]: các chuông có Doha trước khi tắt. */
    suspend fun stopIfPlaying(ctx: Context, l: List<Bell>, today: LocalDate, day: Int, now: Long = System.currentTimeMillis()) {
        val st = vn.chuongthien.app.alarm.RingService.state.value?.takeIf { !it.preview } ?: return
        val dur = Scheduler.durations(ctx)
        val b = l.firstOrNull { it.day == day && Scheduler.startOf(today, it, dur) in (st.at - 60_000)..now } ?: return
        val tl = Timeline.of(b, Ext.parse(b.parts), dur, today.toEpochDay(), courseDay = AppDb.get(ctx).programs().get(b.programId)?.num(b.day))
        val zero = Missed.since(today)
        // Qua tiếng chuông rồi (đang chờ Doha hoặc Doha đang phát) thì dừng; tiếng chuông đang kêu thì để kêu hết.
        val struck = tl.segs.filter { it.part == 0 }.maxOfOrNull { it.startMs + it.durMs } ?: return
        if (now in (zero + struck)..(zero + tl.endMs)) vn.chuongthien.app.alarm.RingService.stop(ctx)
    }

    /** Câu báo sau khi đổi. */
    fun said(o: State, early: Boolean?, doha: Boolean?): String = when {
        early != null -> tr("Thiền chung chiều Ngày 1 lúc %s", "Day 1 afternoon group sitting at %s").format(timeText(o.sit?.let { if (early) it.other else it.usual }.orEmpty()))
        doha == true -> tr("Đã bật Doha buổi sáng", "Morning Doha is on")
        else -> tr("Đã tắt Doha buổi sáng cho khóa này", "Morning Doha is off for this course")
    }

    fun timeText(s: String): String = Hours.text(s)
}
