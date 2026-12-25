package vn.chuongthien.app.tuxa

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.both
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.CourseOpt
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.DayShift
import vn.chuongthien.app.data.EditUndo
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Pin
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.hhmm
import vn.chuongthien.app.ui.makeUp
import vn.chuongthien.app.ui.shiftedText
import java.time.LocalDate

/**
 * Bản 1.6: các lệnh Xử lý nhanh từ Bell Remote. Người cầm Bell Remote đã được máy chuông cho phép nên không hỏi PIN ở đây.
 * Mỗi lệnh trả lại đúng việc máy vừa làm để Bell Remote hiện chữ.
 */
object BellActs {
    private fun no(error: String) = BellLink.Out(false, JSONObject().put("error", error))

    /** Đánh chuông thật: kêu như chuông theo lịch, có ghi Lịch sử. Không đè chuông đang kêu, không kêu khi máy đang được giữ yên. */
    suspend fun ring(ctx: Context, body: JSONObject): BellLink.Out {
        if (Prefs(ctx).held(System.currentTimeMillis())) return no("held")
        if (RingService.ringing) return no("ringing")
        val all = AppDb.get(ctx).ringtones().all()
        val r = all.firstOrNull { it.uri == body.optString("uri") } ?: all.firstOrNull { it.uri == RingService.FALLBACK_URI } ?: return no("sound")
        RingService.ringNow(ctx, listOf(r.id), r.name, note = both { tr("Đánh từ Bell Remote", "Rung from Bell Remote") })
        return BellLink.Out(true, JSONObject().put("name", r.name).put("ms", r.durationMs))
    }

    /** Chuông lỡ [body].id: `do` = "ring" đánh bù, còn lại chỉ thôi nhắc. */
    suspend fun missed(ctx: Context, body: JSONObject): BellLink.Out {
        val db = AppDb.get(ctx)
        // Đã biết nhiều chuông lỡ cùng lúc (máy vừa có mạng lại).
        body.optJSONArray("ids")?.let { a -> repeat(a.length()) { db.history().markHandled(a.optLong(it)) }; return BellLink.Out(true) }
        val h = (if (body.has("id")) db.history().get(body.optLong("id")) else db.history().missed(body.optLong("at")).firstOrNull { it.scheduledAt == body.optLong("at") }) ?: return no("gone")
        if (body.optString("do") != "ring") { db.history().markHandled(h.id); return BellLink.Out(true) }
        if (Prefs(ctx).held(System.currentTimeMillis())) return no("held")
        if (RingService.ringing) return no("ringing")
        makeUp(ctx, h)
        return BellLink.Out(true, JSONObject().put("name", h.bellName))
    }

    /** Một chuông sắp tới: giờ, tên, nhạc, và `on` (epochDay) để lệnh Muộn, Bỏ qua chỉ đúng chuông đang thấy. */
    suspend fun next(ctx: Context, n: Scheduler.Next): JSONObject {
        val o = JSONObject().put("at", n.at).put("name", n.bell?.name.orEmpty())
        n.bell?.let { b -> AppDb.get(ctx).ringtones().get(b.ringtoneId)?.let { o.put("sound", it.name) } }
        return o
    }

    /** Việc vừa làm, để lệnh `undo` trả lại; chỉ trong bộ nhớ. */
    private class Done(val id: String, val snap: EditUndo.Snap, val hash: String, val more: suspend () -> Unit)
    @Volatile private var last: Done? = null

    private suspend fun done(ctx: Context, cid: String, snap: EditUndo.Snap, what: String, o: JSONObject = JSONObject(), more: suspend () -> Unit = {}): BellLink.Out {
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        val now = System.currentTimeMillis()
        AppDb.get(ctx).history().insert(HistoryEntry(bellName = "Bell Remote", scheduledAt = now, status = BellLink.REMOTE_STATUS, detail = what, at = now))
        last = Done(cid, snap, Backup.snapshotHash(Backup.snapshot(ctx)), more)
        return BellLink.Out(true, o.put("undo", cid))
    }

    /** Chuông kế tiếp có còn đúng là chuông Bell Remote đang thấy không ([body].at; không gửi thì khỏi kiểm). */
    private suspend fun moved(ctx: Context, body: JSONObject): Boolean =
        body.has("at") && Scheduler.computeNext(ctx)?.at != body.optLong("at")

    /** Dời giờ: `delta` phút, `all` = mọi chuông còn lại của hôm nay hay chỉ chuông kế tiếp. */
    suspend fun shift(ctx: Context, cid: String, body: JSONObject): BellLink.Out {
        val delta = body.optInt("delta")
        if (delta == 0 || delta !in DayShift.MIN..DayShift.MAX) return no("delta")
        if (moved(ctx, body)) return no("moved")
        val p = DayShift.preview(ctx, delta, body.optBoolean("all"))
        if (p.items.isEmpty()) return no("none")
        p.error?.let { return BellLink.Out(false, JSONObject().put("error", "shift").put("text", it)) }
        val snap = DayShift.apply(ctx, p)
        return done(ctx, cid, snap, both { shiftedText(p.items.size, delta) }, JSONObject().put("n", p.items.size)
            .put("items", JSONArray(p.items.take(5).map { JSONObject().put("old", raw(it.old)).put("new", it.new?.let(::raw)).put("name", it.new?.name) })))
    }

    /** Bỏ qua chuông kế tiếp: chỉ tắt trong ngày đó, hôm sau vẫn kêu. */
    suspend fun skip(ctx: Context, cid: String, body: JSONObject): BellLink.Out {
        if (moved(ctx, body)) return no("moved")
        val n = Scheduler.computeNext(ctx) ?: return no("none")
        val bell = n.bell ?: return no("none")
        val date = LocalDate.ofEpochDay(n.day)
        val (b, day) = Plan.bellsOn(ctx, date).firstOrNull { it.first.id == bell.id } ?: return no("none")
        val snap = EditUndo.today(ctx, date)
        DayShift.writeToday(ctx, date.toEpochDay(), day, b, b.copy(enabled = false))
        return done(ctx, cid, snap, both { tr("Bỏ qua chuông %s %s", "Skipped the %s %s bell").format(b.hhmm(), b.shownName) }, JSONObject().put("name", b.name).put("time", b.hhmm()))
    }

    /** Hai lựa chọn của khóa đang chạy (bản 1.6b, mục E) mà máy còn đang hỏi; Bell Remote hiện tới [until]. */
    suspend fun opt(ctx: Context): JSONObject? {
        val t = java.time.LocalTime.now()
        val today = LocalDate.now()
        val (m, _, o) = CourseOpt.asking(ctx, today, t.hour * 60 + t.minute) ?: return null
        val sit = o.sit!!
        return JSONObject().put("run", m.run!!.id).put("until", CourseOpt.until(sit, today, m.day)).put("day1", today.toEpochDay() + sit.day - m.day)
            .put("early", o.early ?: JSONObject.NULL).put("doha", o.doha ?: JSONObject.NULL).put("usual", sit.usual).put("other", sit.other).put("dohaAt", o.dohaAt)
    }

    /** Đổi giờ thiền chung chiều Ngày 1 (`early`) hay Doha buổi sáng (`doha`) của khóa đang chạy. */
    suspend fun setOpt(ctx: Context, cid: String, body: JSONObject): BellLink.Out {
        val t = java.time.LocalTime.now()
        val today = LocalDate.now()
        val (m, run, o) = CourseOpt.asking(ctx, today, t.hour * 60 + t.minute)?.takeIf { it.second.id == body.optLong("run") } ?: return no("optgone")
        val early = if (body.has("early") && o.early != null) body.getBoolean("early") else null
        val doha = if (body.has("doha") && o.doha != null) body.getBoolean("doha") else null
        if (early == null && doha == null) return no("optgone")
        val db = AppDb.get(ctx)
        val snap = EditUndo.around(ctx, m.program.id)
        if (doha == false) CourseOpt.stopIfPlaying(ctx, db.bells().program(m.program.id).filter(CourseOpt::isDoha), today, m.day)
        try { Courses.checked(ctx) { CourseOpt.change(ctx, run, early, doha) } } catch (e: Courses.ClashException) { return no("optclash") }
        catch (e: CourseOpt.SameMinute) { return BellLink.Out(false, JSONObject().put("error", "shift").put("text", e.text)) }
        val what = both { CourseOpt.said(o, early, doha) }
        return done(ctx, cid, snap, what, more = { db.runs().get(run.id)?.let { db.runs().update(it.copy(meta = run.meta)) } })
    }

    /** Hoàn tác việc vừa làm từ xa. Từ lúc đó máy đã bị sửa thêm thì thôi, không ghi đè. */
    suspend fun undo(ctx: Context, body: JSONObject): BellLink.Out {
        val d = last?.takeIf { it.id == body.optString("id") } ?: return no("gone")
        if (Backup.snapshotHash(Backup.snapshot(ctx)) != d.hash) return no("changed")
        last = null
        EditUndo.restore(ctx, d.snap)
        d.more()
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        return BellLink.Out(true)
    }

    /** `pin` 4 số: đặt mã mới và bật hỏi mã. `on`: bật, tắt hỏi mã. */
    fun pin(ctx: Context, body: JSONObject): BellLink.Out {
        if (body.has("pin")) {
            val v = body.optString("pin")
            if (!Pin.valid(v)) return no("pin")
            Pin.set(ctx, v)
        }
        if (body.has("on")) {
            val on = body.optBoolean("on")
            val p = Prefs(ctx)
            if (on && !Pin.isSet(ctx) && p.adminHash.isEmpty()) return no("nopin")
            p.askPassword = on
        }
        vn.chuongthien.app.data.Session.lock()
        return BellLink.Out(true, JSONObject().put("askPassword", Prefs(ctx).askPassword).put("pin", Pin.isSet(ctx)))
    }

    /** Bell Remote xin xem mã PIN: mã hóa bằng khóa công khai `key` của lần hỏi đó, chỉ điện thoại đang hỏi mở được. */
    fun pinGet(ctx: Context, body: JSONObject): BellLink.Out {
        if (!Pin.isSet(ctx)) return no("nopin")
        val pin = Pin.current(ctx) ?: return no("nopinview")
        return try { BellLink.Out(true, JSONObject().put("enc", PinSeal.seal(pin, body.getString("key")))) } catch (e: Exception) { no("key") }
    }
}

/** Giờ trong lệnh gửi Bell Remote luôn là 24 giờ. */
private fun raw(b: vn.chuongthien.app.data.Bell) = vn.chuongthien.app.Hours.raw(b.hour, b.minute)
