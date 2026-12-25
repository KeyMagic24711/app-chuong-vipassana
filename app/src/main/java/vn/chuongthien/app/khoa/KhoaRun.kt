package vn.chuongthien.app.khoa

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Prefs
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Tình trạng của bài đang tới lượt. */
enum class St { WAIT, DUE, LATE, PLAY, PAUSE, LOST, END }

/**
 * Một ngày hướng dẫn đang chạy. [items]: lịch của riêng hôm nay (sửa giữa chừng chỉ đổi ở đây). [i]: bài đang tới lượt.
 * [mode]: cách phát chung, [TAY] tự bấm hay [DONG] tự động. [pos], [ms]: chỗ đang phát và độ dài. [kick]: quyền vừa bị thu, hết bài này thì đóng.
 */
data class Run(
    val khoa: String, val day: Int, val days: Int, val date: Long, val mode: Int, val items: List<Muc>, val i: Int = 0, val st: St = St.WAIT,
    val pos: Long = 0, val ms: Long = 0, val kick: Boolean = false,
) {
    val cur: Muc? get() = items.getOrNull(i)
    fun auto(x: Muc? = cur): Boolean = (x?.m ?: mode) == DONG
    val busy: Boolean get() = st == St.PLAY || st == St.PAUSE || st == St.LOST

    companion object { const val TAY = 0; const val DONG = 1 }
}

/** Máy phát thật ([KhoaService]); test thay bằng bản giả. */
interface Player {
    fun play(ctx: Context, id: String, from: Long)
    fun pause()
    fun seek(ms: Long)
    fun stop(ctx: Context)
    fun pos(): Long
    /** Trạng thái phần này vừa đổi: cập nhật thông báo, dịch vụ nền. */
    fun refresh(ctx: Context) {}
}

/**
 * Chạy một ngày hướng dẫn. Trên App chuông, từ lúc bắt đầu tới lúc kết thúc (hay 0:00 hôm sau ngày cuối) mọi chuông đều nghỉ:
 * mốc giữ ở [Prefs.holdFrom], [Prefs.holdUntil] nên khởi động lại máy vẫn nhớ, không lệnh nào khác mở được.
 */
object KhoaRun {
    /** Tới giờ trong khoảng này mà app mới kịp chạy thì vẫn tự phát; trễ hơn thì chờ người bấm. */
    const val GRACE_MS = 2 * 60_000L
    /** Bài trước phát lấn sang giờ bài sau: hết bài trước thì phát tiếp ngay nếu chưa trễ quá ngần này. */
    const val CHAIN_MS = 10 * 60_000L

    @Volatile var player: Player = KhoaService.Main
    private val _state = MutableStateFlow<Run?>(null)
    val state: StateFlow<Run?> = _state
    @Volatile private var loaded = false
    /** Khóa của buổi đang chạy, giữ lại để vẫn có tên bài khi quyền vừa bị thu mà bài chưa phát hết. */
    @Volatile var kh: KhoaHoc? = null
        private set

    /** Mã bài đang phát hay tạm dừng (không được xóa file). */
    fun playing(): String? = _state.value?.takeIf { it.busy }?.cur?.b

    private fun sp(ctx: Context) = Khoa.sp(ctx)
    private fun now() = Khoa.clock()
    fun minuteAt(t: Long): Int = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).let { it.hour * 60 + it.minute }
    private fun day(t: Long): Long = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    private fun startOf(date: Long): Long = LocalDate.ofEpochDay(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    fun at(r: Run, x: Muc): Long = LocalDate.ofEpochDay(r.date).atTime(x.t / 60, x.t % 60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Đọc lại buổi đang chạy sau khi app bị tắt hay máy khởi động lại; bài đang phát dở thì để tạm dừng ở đúng chỗ. */
    @Synchronized fun restore(ctx: Context): Run? {
        if (loaded) return _state.value
        loaded = true
        val o = runCatching { JSONObject(sp(ctx).getString("run", "") ?: "") }.getOrNull() ?: return null
        val a = o.getJSONArray("items")
        val r = Run(
            o.getString("khoa"), o.getInt("day"), o.getInt("days"), o.getLong("date"), o.getInt("mode"),
            List(a.length()) { a.getJSONObject(it).let { x -> Muc(x.getInt("t"), x.getString("b"), if (x.has("m")) x.getInt("m") else null) } },
            o.getInt("i"), St.valueOf(o.getString("st")), o.optLong("pos"), o.optLong("ms"),
        )
        kh = Khoa.list(ctx).firstOrNull { it.id == r.khoa }
        if (day(now()) != r.date || kh == null) { sp(ctx).edit().remove("run").commit(); return null }
        _state.value = if (r.st == St.PLAY || r.st == St.LOST) r.copy(st = St.PAUSE) else r
        return _state.value
    }

    private fun save(ctx: Context, r: Run?) {
        _state.value = r
        if (r == null) { sp(ctx).edit().remove("run").commit(); return }
        val a = JSONArray(r.items.map { x -> JSONObject().put("t", x.t).put("b", x.b).apply { x.m?.let { put("m", it) } } })
        sp(ctx).edit().putString("run", JSONObject().put("khoa", r.khoa).put("day", r.day).put("days", r.days).put("date", r.date).put("mode", r.mode)
            .put("items", a).put("i", r.i).put("st", r.st.name).put("pos", r.pos).put("ms", r.ms).toString()).commit()
    }

    /** Bắt đầu ngày [day] của khóa. Bài đã qua giờ quá lâu thì bỏ qua luôn, để không phải bấm bỏ từng bài. */
    @Synchronized fun start(ctx: Context, k: KhoaHoc, day: Int, mode: Int) {
        val app = ctx.applicationContext
        val t = now()
        val items = k.day(day).sortedBy { it.t }
        if (items.isEmpty()) return
        val m = minuteAt(t)
        // Bài gần nhất còn trong giờ của nó, không thì bài kế tiếp.
        val i = items.indexOfFirst { x -> x.t + ((k.find(x.b)?.ms ?: 0) / 60_000).toInt() >= m }.let { if (it < 0) items.size else it }
        loaded = true
        kh = k
        sp(app).edit().putString("last", "${k.id}|$day|${day(t)}").commit()
        save(app, Run(k.id, day, k.days, day(t), mode, items, i, if (i >= items.size) St.END else St.WAIT))
        hold(app, t, startOf(day(t) + (k.days - day).coerceAtLeast(1)))
        tick(app)
    }

    /** Ngày nên chọn sẵn khi mở khóa [k]: khóa nhiều ngày đang chạy thì là ngày của hôm nay. */
    fun suggest(ctx: Context, k: KhoaHoc): Int {
        val (id, d, on) = (sp(ctx).getString("last", null) ?: return 0).split("|")
        val gone = day(now()) - on.toLong()
        return if (id != k.id || gone < 0 || d.toInt() + gone >= k.days) 0 else (d.toLong() + gone).toInt()
    }

    /** Mọi chuông nghỉ từ [from] tới [until] (chỉ App chuông). */
    private fun hold(app: Context, from: Long, until: Long) {
        if (BuildConfig.REMOTE) return
        Prefs(app).apply { if (!held(from)) holdFrom = from; holdUntil = until }
        if (until > now()) RingService.state.value?.let { RingService.stop(app) }
        Scheduler.rescheduleAsync(app, Scheduler.Mode.EDITED)
        vn.chuongthien.app.tuxa.Wake.now(app, 2_000)
    }

    /** Kết thúc khóa: dừng phát, chuông bình thường chạy lại từ bây giờ (chuông đã qua trong lúc nghỉ không tính là lỡ). */
    @Synchronized fun finish(ctx: Context) {
        val app = ctx.applicationContext
        restore(app)
        if (_state.value != null) { player.stop(app); save(app, null) }
        cancelAlarm(app)
        if (!BuildConfig.REMOTE && Prefs(app).held(now())) hold(app, Prefs(app).holdFrom, now())
        player.refresh(app)
    }

    /** Đang trong một khóa (kể cả qua đêm giữa hai ngày của khóa nhiều ngày). */
    fun active(ctx: Context): Boolean = restore(ctx) != null || !BuildConfig.REMOTE && Prefs(ctx).held(now())

    /** Đến giờ thì đổi trạng thái; bài tự động thì phát. Gọi mỗi khi có báo thức và mỗi giây khi màn đang mở. */
    @Synchronized fun tick(ctx: Context, boot: Boolean = false) {
        val app = ctx.applicationContext
        val r = restore(app) ?: return
        val t = now()
        if (day(t) != r.date && !r.busy) { save(app, null); cancelAlarm(app); player.refresh(app); return }
        val x = r.cur
        if (x != null && r.st == St.WAIT && t >= at(r, x)) due(app, r, !boot && t - at(r, x) <= GRACE_MS)
        else if (x != null && r.st == St.DUE && r.auto() && t - at(r, x) > GRACE_MS) save(app, r.copy(st = St.LATE))
        else if (r.st == St.PLAY) player.pos().let { p -> if (p > 0 && kotlin.math.abs(p - r.pos) >= 500) _state.value = r.copy(pos = p) }
        arm(app)
    }

    private fun due(app: Context, r: Run, onTime: Boolean) {
        if (!r.auto()) save(app, r.copy(st = St.DUE)) else if (onTime) begin(app, r, 0) else save(app, r.copy(st = St.LATE))
    }

    private fun begin(app: Context, r: Run, from: Long) {
        val x = r.cur ?: return
        val ms = (Khoa.list(app).firstOrNull { it.id == r.khoa } ?: kh)?.find(x.b)?.ms ?: 0
        if (!KhoaFile.playable(app, x.b)) { save(app, r.copy(st = if (r.auto()) St.LATE else St.DUE)); return }
        save(app, r.copy(st = St.PLAY, pos = from, ms = ms))
        player.play(app, x.b, from)
    }

    /** Bấm phát: bắt đầu bài, hoặc phát tiếp chỗ đang dừng. */
    @Synchronized fun play(ctx: Context) {
        val app = ctx.applicationContext
        val r = restore(app) ?: return
        when (r.st) {
            St.PLAY, St.END -> {}
            St.PAUSE, St.LOST -> begin(app, r, r.pos)
            else -> begin(app, r, 0)
        }
        arm(app)
    }

    @Synchronized fun pause(ctx: Context, lost: Boolean = false) {
        val r = _state.value ?: return
        if (r.st != St.PLAY) return
        val p = player.pos()
        player.pause()
        if (r.kick) { close(ctx.applicationContext); return }
        save(ctx.applicationContext, r.copy(st = if (lost) St.LOST else St.PAUSE, pos = if (p > 0) p else r.pos))
        player.refresh(ctx.applicationContext)
    }

    @Synchronized fun seek(ctx: Context, ms: Long) {
        val r = _state.value ?: return
        if (!r.busy) return
        val to = ms.coerceIn(0, (r.ms - 1000).coerceAtLeast(0))
        if (r.st == St.PLAY) player.seek(to)
        save(ctx.applicationContext, r.copy(pos = to))
    }

    /** Giữ để dừng: về đầu bài, chờ bấm phát lại. */
    @Synchronized fun stop(ctx: Context) {
        val app = ctx.applicationContext
        val r = _state.value ?: return
        if (!r.busy) return
        player.stop(app)
        if (r.kick) { close(app); return }
        save(app, r.copy(st = St.DUE.takeIf { !r.auto() } ?: St.LATE, pos = 0))
        arm(app)
    }

    /** Bỏ qua bài đang chờ, hoặc bài vừa phát hết ([ended]). */
    @Synchronized fun next(ctx: Context, ended: Boolean = false) {
        val app = ctx.applicationContext
        val r = restore(app) ?: return
        if (r.busy) player.stop(app)
        if (r.kick) { close(app); return }
        val n = r.copy(i = r.i + 1, pos = 0, ms = 0, st = St.WAIT)
        val x = n.cur
        if (x == null) { save(app, n.copy(i = r.items.size, st = St.END)); cancelAlarm(app); player.refresh(app); return }
        save(app, n)
        val t = now()
        if (t >= at(n, x)) due(app, n, t - at(n, x) <= if (ended) CHAIN_MS else GRACE_MS)
        arm(app)
        player.refresh(app)
    }

    @Synchronized fun mode(ctx: Context, m: Int) {
        val app = ctx.applicationContext
        val r = restore(app) ?: return
        val n = r.copy(mode = m)
        // Chuyển sang tự bấm thì bài trễ chỉ còn là bài chờ bấm; chuyển sang tự động thì bài đang chờ bấm vẫn chờ, không tự kêu.
        save(app, if (n.st == St.LATE && !n.auto()) n.copy(st = St.DUE) else if (n.st == St.DUE && n.auto()) n.copy(st = St.LATE) else n)
        arm(app)
    }

    /** Sửa lịch của hôm nay khi đang chạy; [items] có thể đổi thứ tự. Bài đang tới lượt giữ nguyên nếu còn trong lịch. */
    @Synchronized fun edit(ctx: Context, items: List<Muc>, cur: Int) {
        val app = ctx.applicationContext
        val r = restore(app) ?: return
        val l = items.withIndex().sortedBy { it.value.t }
        val i = l.indexOfFirst { it.index == cur }.let { if (it < 0) cur.coerceAtMost(l.size) else it }
        var n = r.copy(items = l.map { it.value }, i = i)
        if (n.cur == null) n = n.copy(st = St.END)
        else if (!n.busy) n = n.copy(st = if (at(n, n.cur!!) > now()) St.WAIT else if (r.st == St.WAIT || r.st == St.END) St.DUE else r.st)
        save(app, n)
        tick(app)
    }

    /** Phát ngay bài thứ [i]. */
    @Synchronized fun jump(ctx: Context, i: Int) {
        val app = ctx.applicationContext
        val r = restore(app) ?: return
        if (r.busy) player.stop(app)
        begin(app, r.copy(i = i, pos = 0), 0)
        arm(app)
    }

    /** Mất quyền dùng khóa [id]: đang phát thì phát hết bài rồi mới đóng. */
    @Synchronized fun revoked(ctx: Context, id: String) {
        val app = ctx.applicationContext
        val r = restore(app)
        if (r != null && r.khoa == id) { if (r.st == St.PLAY) { _state.value = r.copy(kick = true); return } else close(app) }
        else if (r == null && Khoa.list(app).isEmpty() && active(app)) finish(app)
    }

    private fun close(app: Context) {
        finish(app)
        KhoaFile.sweep(app)
        Khoa.changed()
    }

    // ───────── Báo thức cho bài tự động ─────────

    private fun pending(ctx: Context) = PendingIntent.getBroadcast(ctx, 120, Intent(ctx, KhoaAlarm::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun cancelAlarm(ctx: Context) = ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx))

    /** Hẹn đúng giờ bài tự động kế tiếp, để điện thoại đang ngủ vẫn phát. */
    fun arm(ctx: Context) {
        val r = _state.value
        val x = r?.cur
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (r == null || x == null || r.st != St.WAIT || !r.auto()) { am.cancel(pending(ctx)); return }
        val t = at(r, x)
        if (t <= now()) return
        try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(ctx)) }
        catch (e: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(ctx)) }
    }

    /** Test: quên trạng thái trong bộ nhớ như khi app vừa mở lại. */
    internal fun forget() { loaded = false; _state.value = null; kh = null }
}

/** Tới giờ bài tự động; máy vừa khởi động lại hay app vừa cập nhật thì hẹn lại giờ (Android không cho tự phát ngay lúc khởi động). */
class KhoaAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = KhoaRun.tick(context.applicationContext, boot = intent.action != null)
}
