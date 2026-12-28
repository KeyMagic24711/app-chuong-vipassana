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

/**
 * Tình trạng của bài đang hiện. [DONE]: vừa phát hết, giữ lại 5 phút để phát lại được.
 * [LOST]: mất loa, loa nối lại thì tự phát tiếp. [CALL]: đang có cuộc gọi, ngắt máy thì tự phát tiếp (bản 2.0).
 */
enum class St { WAIT, DUE, LATE, PLAY, PAUSE, LOST, CALL, DONE, END }

/**
 * Một ngày hướng dẫn đang chạy. [items]: lịch của riêng hôm nay (sửa giữa chừng chỉ đổi ở đây). [i]: bài đang hiện, [nxt]: bài chưa tới lượt đầu tiên sau nó
 * (đang phát lại bài trước thì là bài phải quay về). [mode]: [TAY] tự bấm hay [DONG] tự động. [pos], [ms]: chỗ đang phát và độ dài.
 * [from]: lúc bấm phát. [held]: mốc tính 5 phút giữ bài (lúc phát xong hay lúc tạm dừng). [prev], [prevPos]: bài trước và chỗ dừng của nó (−1: chưa phát, 0: đã phát hết).
 * [called]: cuộc gọi kéo qua giờ nên đã sang bài này. [light]: người dùng đổi sang nền sáng, chỉ cho lần chạy này. [kick]: quyền vừa bị thu, hết bài này thì đóng.
 */
data class Run(
    val khoa: String, val day: Int, val days: Int, val date: Long, val mode: Int, val items: List<Muc>, val i: Int = 0, val st: St = St.WAIT,
    val pos: Long = 0, val ms: Long = 0, val kick: Boolean = false, val nxt: Int = i + 1, val from: Long = 0, val held: Long = 0,
    val prev: Int = -1, val prevPos: Long = -1, val light: Boolean = false, val called: Boolean = false,
) {
    val cur: Muc? get() = items.getOrNull(i)
    val auto: Boolean get() = mode == DONG
    /** Chưa phát: chờ, đến giờ hay trễ giờ. */
    val idle: Boolean get() = st == St.WAIT || st == St.DUE || st == St.LATE
    /** Bị ngắt giữa bài, hết chuyện thì tự phát tiếp. */
    val cut: Boolean get() = st == St.LOST || st == St.CALL
    val stopped: Boolean get() = st == St.PAUSE || cut
    val busy: Boolean get() = st == St.PLAY || stopped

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
    /** Điện thoại đang đổ chuông hay đang có cuộc gọi (kể cả Zalo, Messenger). */
    fun inCall(ctx: Context): Boolean = false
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
    /** Phát hết bài thì giữ bài đó chừng này để bấm lỡ còn phát lại được; bài kế sắp tới giờ thì chuyển trước [EARLY_MS]. */
    const val HOLD_MS = 5 * 60_000L
    const val EARLY_MS = 2 * 60_000L
    /** Còn chừng này tới giờ bài kế thì mới nhắc bài kế. */
    const val SOON_MS = 5 * 60_000L
    /** Máy tắt app giữa bài: app sống lại trong khoảng này thì tự phát tiếp, lùi lại [REWIND_MS] cho khỏi hụt. */
    const val KILL_MS = 10 * 60_000L
    const val REWIND_MS = 3_000L
    /** Đang phát thì cứ chừng này ghi chỗ đang phát một lần, và hẹn một báo thức canh [WATCH_MS] phòng khi app bị tắt. */
    const val BEAT_MS = 5_000L
    const val WATCH_MS = 60_000L

    @Volatile var player: Player = KhoaService.Main
    private val _state = MutableStateFlow<Run?>(null)
    val state: StateFlow<Run?> = _state
    @Volatile private var loaded = false
    /** App vừa bị tắt giữa bài (không phải người dùng tạm dừng): [revive] được phép phát tiếp. */
    @Volatile private var killed = false
    private fun boot(ctx: Context) = runCatching { android.provider.Settings.Global.getInt(ctx.contentResolver, android.provider.Settings.Global.BOOT_COUNT, 0) }.getOrDefault(0)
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
            List(a.length()) { a.getJSONObject(it).let { x -> Muc(x.getInt("t"), x.getString("b")) } },
            o.getInt("i"), runCatching { St.valueOf(o.getString("st")) }.getOrDefault(St.WAIT), o.optLong("pos"),
            nxt = o.optInt("nxt", o.getInt("i") + 1), from = o.optLong("from"), held = o.optLong("held"), prev = o.optInt("prev", -1), prevPos = o.optLong("prevPos", -1), light = o.optBoolean("light"), called = o.optBoolean("called"),
        ).let { it.copy(ms = o.optLong("ms")) }
        kh = Khoa.list(ctx).firstOrNull { it.id == r.khoa }
        if (day(now()) != r.date || kh == null) { sp(ctx).edit().remove("run").commit(); return null }
        killed = (r.st == St.PLAY || r.st == St.CALL) && now() - o.optLong("seen") in 0..KILL_MS && o.optInt("boot", -1) == boot(ctx)
        _state.value = r.copy(st = if (r.st == St.PLAY || r.cut) St.PAUSE else r.st, ms = len(ctx, r), held = if (r.st == St.PLAY) now() else r.held)
        return _state.value
    }

    private fun save(ctx: Context, r: Run?) {
        val old = _state.value
        _state.value = r
        killed = false
        write(ctx, r)
        if (old?.st != r?.st || old?.i != r?.i) player.refresh(ctx.applicationContext)
    }

    @Volatile private var beatAt = 0L

    /** Đang phát: nhớ chỗ đang phát để app có bị tắt cũng phát tiếp gần chỗ đó. Dịch vụ phát gọi mỗi giây. */
    @Synchronized fun beat(ctx: Context) {
        val r = _state.value?.takeIf { it.st == St.PLAY } ?: return
        val p = player.pos()
        if (p <= 0 || now() - beatAt in 0 until BEAT_MS) return
        beatAt = now()
        r.copy(pos = p).let { _state.value = it; write(ctx.applicationContext, it) }
    }

    /** App vừa sống lại sau khi bị máy tắt giữa bài: phát tiếp gần chỗ dừng. false: không có gì để phát tiếp. */
    @Synchronized fun revive(ctx: Context): Boolean {
        val app = ctx.applicationContext
        val r = restore(app) ?: return false
        if (!killed || r.st != St.PAUSE) return false
        begin(app, r, (r.pos - REWIND_MS).coerceAtLeast(0))
        arm(app)
        return true
    }

    private fun write(ctx: Context, r: Run?) {
        if (r == null) { sp(ctx).edit().remove("run").commit(); return }
        val a = JSONArray(r.items.map { x -> JSONObject().put("t", x.t).put("b", x.b) })
        sp(ctx).edit().putString("run", JSONObject().put("khoa", r.khoa).put("day", r.day).put("days", r.days).put("date", r.date).put("mode", r.mode)
            .put("items", a).put("i", r.i).put("st", r.st.name).put("pos", r.pos).put("ms", r.ms)
            .put("nxt", r.nxt).put("from", r.from).put("held", r.held).put("prev", r.prev).put("prevPos", r.prevPos).put("light", r.light)
            .put("called", r.called).put("seen", now()).put("boot", boot(ctx)).toString()).commit()
    }

    /** Độ dài bài đang hiện của [r]. */
    private fun len(ctx: Context, r: Run): Long = r.cur?.let { x -> (Khoa.list(ctx).firstOrNull { it.id == r.khoa } ?: kh)?.find(x.b)?.ms } ?: 0

    /** Bài có giờ gần [t] nhất, tính từ bài [from] trở đi; cách đều hai bài thì lấy bài sau. */
    private fun near(r: Run, from: Int, t: Long): Int {
        var n = from
        while (n + 1 < r.items.size && kotlin.math.abs(at(r, r.items[n + 1]) - t) <= kotlin.math.abs(at(r, r.items[n]) - t)) n++
        return n
    }

    /** Hiện bài gần giờ nhất kể từ bài [n], ở trạng thái chờ; hết bài thì thành hết ngày. Nhớ bài đang hiện làm bài trước. */
    private fun show(app: Context, r: Run, n: Int, t: Long): Run {
        val back = when { r.idle -> -1L; r.st == St.DONE -> 0L; else -> r.pos }
        val i = if (n >= r.items.size) r.items.size else near(r, n, t)
        // Bỏ qua mấy bài liền thì "bài trước" là bài đứng ngay trước bài đang hiện.
        val o = if (i > n && n < r.items.size) r.copy(prev = i - 1, prevPos = -1) else r.copy(prev = r.i.coerceAtMost(r.items.size - 1), prevPos = back)
        return o.copy(i = i, nxt = i + 1, pos = 0, st = if (i >= r.items.size) St.END else St.WAIT, held = 0, from = 0, called = false).let { it.copy(ms = len(app, it)) }
    }

    /** Bắt đầu ngày [day] của khóa, ở bài gần giờ hiện tại nhất. Bài người dùng đã tắt thì không có trong buổi này. */
    @Synchronized fun start(ctx: Context, k: KhoaHoc, day: Int, mode: Int) {
        val app = ctx.applicationContext
        val t = now()
        val items = k.day(day).filter { !it.off }.sortedBy { it.t }
        if (items.isEmpty()) return
        loaded = true
        kh = k
        sp(app).edit().putString("last", "${k.id}|$day|${day(t)}").commit()
        val r = Run(k.id, day, k.days, day(t), mode, items)
        val i = near(r, 0, t)
        save(app, r.copy(i = i, nxt = i + 1, prev = i - 1).let { it.copy(ms = len(app, it)) })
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

    /** Hết bài của ngày, sang chọn lịch ngày kế: đóng buổi này nhưng mọi chuông vẫn nghỉ. */
    @Synchronized fun leaveDay(ctx: Context) = act(ctx) { app, r -> if (r.st == St.END) { save(app, null); cancelAlarm(app); player.refresh(app) } }

    /** Đang trong một khóa (kể cả qua đêm giữa hai ngày của khóa nhiều ngày). */
    fun active(ctx: Context): Boolean = restore(ctx) != null || !BuildConfig.REMOTE && Prefs(ctx).held(now())

    /** Đến giờ thì đổi trạng thái; bài tự động thì phát. Gọi mỗi khi có báo thức và mỗi nửa giây khi màn đang mở. */
    @Synchronized fun tick(ctx: Context, boot: Boolean = false) {
        booting = boot
        try { step(ctx.applicationContext, if (boot) -1 else GRACE_MS) } finally { booting = false }
    }

    /** Máy vừa khởi động lại: Android 15 cấm mở dịch vụ phát từ đây, tới giờ bài kế báo thức mới mở. */
    @Volatile internal var booting = false
        private set

    /** [grace]: bài tự động trễ chừng này vẫn tự phát; −1 là không tự phát gì (máy vừa khởi động lại). */
    private fun step(app: Context, grace: Long) {
        var r = restore(app) ?: return
        val t = now()
        if (day(t) != r.date && r.st != St.PLAY) { if (r.busy) player.stop(app); save(app, null); cancelAlarm(app); player.refresh(app); return }
        if (r.st == St.DONE) {
            val n = r.items.getOrNull(r.nxt)
            if (t >= minOf(r.held + HOLD_MS, n?.let { at(r, it) - EARLY_MS } ?: Long.MAX_VALUE)) {
                r = show(app, r, r.nxt, t)
                save(app, r); player.refresh(app)
            }
        }
        if (r.idle && near(r, r.i, t) != r.i) { r = show(app, r, r.i, t); save(app, r) }
        val x = r.cur
        when {
            x != null && r.st == St.WAIT && t >= at(r, x) -> if (!r.auto) save(app, r.copy(st = St.DUE)) else if (t - at(r, x) <= grace) begin(app, r, 0) else save(app, r.copy(st = St.LATE))
            // Đang tạm dừng mà tới giờ bài kế: để Tự động thì phát bài kế, để Tự bấm thì chuyển sang bài kế và chờ bấm (D14).
            r.stopped && !r.auto && r.items.getOrNull(r.nxt)?.let { n -> at(r, n).let { t >= if (r.held < it) it else r.held + HOLD_MS } } == true -> {
                player.stop(app)
                val call = r.st == St.CALL
                r = show(app, r, r.nxt, t)
                save(app, if (r.cur?.let { t >= at(r, it) } == true) r.copy(st = St.DUE, called = call) else r)
                player.refresh(app)
            }
            // Để Tự động mà đang có cuộc gọi hay đang mất loa: tới giờ bài kế thì chuyển sang bài kế, hết chuyện là phát luôn bài đó.
            r.cut && r.auto -> (r.nxt until r.items.size).lastOrNull { at(r, r.items[it]) in r.held + 1..t }?.let { n ->
                player.stop(app)
                save(app, r.copy(i = n, nxt = n + 1, prev = r.i, prevPos = r.pos, pos = 0, held = t, from = 0).let { it.copy(ms = len(app, it)) })
            }
            r.stopped && r.auto && grace >= 0 -> (r.nxt until r.items.size).firstOrNull { t - at(r, r.items[it]) in 0..grace }?.let { go(app, r, it) }
            r.st == St.PLAY -> player.pos().let { p -> if (p > 0 && kotlin.math.abs(p - r.pos) >= 500) _state.value = r.copy(pos = p) }
        }
        arm(app)
    }

    /** Bỏ bài đang dừng, phát bài thứ [n]. */
    private fun go(app: Context, r: Run, n: Int) {
        player.stop(app)
        begin(app, r.copy(i = n, nxt = n + 1, prev = r.i, prevPos = if (r.st == St.DONE) 0 else r.pos), 0)
    }

    /** [force]: người dùng bấm phát thêm lần nữa khi đang có cuộc gọi, hoặc cuộc gọi vừa hết. */
    private fun begin(app: Context, r: Run, from: Long, force: Boolean = false) {
        val x = r.cur ?: return
        val ms = len(app, r)
        if (!KhoaFile.playable(app, x.b)) { save(app, r.copy(st = if (r.auto) St.LATE else St.DUE, pos = 0, ms = ms, nxt = r.i + 1)); return }
        val at = if (ms > 0 && from >= ms - 1000) 0 else from
        // Android bắt mọi app im tiếng lúc đang gọi: chờ hết cuộc gọi rồi tự phát, không để mất phần đầu bài.
        if (!force && player.inCall(app)) { if (r.busy) player.stop(app); save(app, r.copy(st = St.CALL, pos = at, ms = ms, held = now(), called = false)); return }
        save(app, r.copy(st = St.PLAY, pos = at, ms = ms, from = if (r.stopped && at > 0) r.from else now(), held = 0, called = false))
        beatAt = now()
        player.play(app, x.b, at)
    }

    /** Bấm phát: từ chỗ đang đặt trên thanh nhạc; bài vừa phát hết thì phát lại từ đầu. */
    @Synchronized fun play(ctx: Context) = act(ctx) { app, r -> if (r.st != St.PLAY && r.st != St.END) begin(app, r, r.pos, force = r.st == St.CALL) }

    /** Cuộc gọi vừa hết: phát tiếp đúng chỗ, hoặc phát bài kế khi để Tự động mà đã qua giờ. */
    @Synchronized fun callEnded(ctx: Context) = back(ctx, St.CALL)

    /** Loa vừa nối lại. */
    @Synchronized fun speakerBack(ctx: Context) = back(ctx, St.LOST)

    private fun back(ctx: Context, st: St) {
        val app = ctx.applicationContext
        if (_state.value?.st != st) return
        step(app, GRACE_MS)
        _state.value?.takeIf { it.st == st }?.let { begin(app, it, it.pos, force = st == St.CALL) }
        arm(app)
    }

    @Synchronized fun playFromStart(ctx: Context) = act(ctx) { app, r -> if (r.st != St.END) { if (r.busy) player.stop(app); begin(app, r, 0) } }

    /** Phát luôn bài kế, khỏi chờ tới giờ. */
    @Synchronized fun playNext(ctx: Context) = act(ctx) { app, r -> if (r.nxt < r.items.size) go(app, r, r.nxt) }

    /** Phát lại (hay phát tiếp) bài trước; xong thì quay về bài đang chờ. */
    @Synchronized fun playPrev(ctx: Context) = act(ctx) { app, r ->
        if (r.prev in r.items.indices && (r.idle || r.st == St.END)) begin(app, r.copy(i = r.prev, nxt = r.i, prev = -1, prevPos = -1), r.prevPos.coerceAtLeast(0))
    }

    private fun act(ctx: Context, op: (Context, Run) -> Unit) {
        val app = ctx.applicationContext
        op(app, restore(app) ?: return)
        arm(app)
    }

    @Synchronized fun pause(ctx: Context, lost: Boolean = false, call: Boolean = false) {
        val r = _state.value ?: return
        val app = ctx.applicationContext
        // Đang chờ hết cuộc gọi hay chờ loa mà bấm Tạm dừng: đứng yên, không tự phát nữa.
        if (r.cut && !lost && !call) { save(app, r.copy(st = St.PAUSE, held = now())); arm(app); return }
        if (r.st != St.PLAY) return
        val p = player.pos()
        player.pause()
        if (r.kick) { close(app); return }
        save(app, r.copy(st = if (call) St.CALL else if (lost) St.LOST else St.PAUSE, pos = if (p > 0) p else r.pos, held = now()))
        arm(app)
        player.refresh(app)
    }

    /** Kéo thanh nhạc: đang phát thì tới ngay chỗ đó, chưa phát thì chỉ chọn chỗ để bấm phát. */
    @Synchronized fun seek(ctx: Context, ms: Long) = act(ctx) { app, r ->
        if (r.st != St.END) {
            val to = ms.coerceIn(0, (r.ms - 1000).coerceAtLeast(0))
            if (r.st == St.PLAY) player.seek(to)
            save(app, r.copy(pos = to, held = if (r.st == St.DONE || r.stopped) now() else r.held))
        }
    }

    /** Máy phát hỏng giữa chừng: về chờ bấm lại. */
    @Synchronized fun stop(ctx: Context) = act(ctx) { app, r ->
        if (r.busy) {
            player.stop(app)
            if (r.kick) close(app) else save(app, r.copy(st = if (r.auto) St.LATE else St.DUE, pos = 0, nxt = r.i + 1))
        }
    }

    /** Bài vừa phát hết: giữ lại một lát; bài kế đã quá giờ thì chuyển luôn. */
    @Synchronized fun next(ctx: Context, ended: Boolean = true) {
        val app = ctx.applicationContext
        val r = restore(app) ?: return
        if (!ended || r.st != St.PLAY) return
        player.stop(app)
        if (r.kick) { close(app); return }
        save(app, r.copy(st = St.DONE, pos = r.ms, held = now()))
        step(app, CHAIN_MS)
        player.refresh(app)
    }

    /** Bỏ qua bài đang chờ hay đang tạm dừng. Trả về buổi trước khi bỏ, để hoàn tác bằng [undo]. */
    @Synchronized fun skip(ctx: Context): Run? {
        val app = ctx.applicationContext
        val r = restore(app)?.takeIf { it.idle || it.stopped } ?: return null
        if (r.busy) player.stop(app)
        if (r.kick) { close(app); return null }
        save(app, show(app, r, r.nxt, now()))
        step(app, GRACE_MS)
        player.refresh(app)
        return r
    }

    /** Trả lại buổi như [old]; lúc đó đang phát thì phát lại đúng chỗ. */
    @Synchronized fun undo(ctx: Context, old: Run) = act(ctx) { app, r ->
        if (r.khoa == old.khoa && r.date == old.date) {
            if (r.busy) player.stop(app)
            if (old.st == St.PLAY) begin(app, old.copy(st = St.PAUSE), old.pos) else save(app, if (old.stopped) old.copy(held = now()) else old)
        }
    }

    /** Thay bài đang hiện bằng bài [b], giữ giờ, chỉ cho hôm nay. Đang phát thì phát bài mới từ đầu. */
    @Synchronized fun swap(ctx: Context, b: String): Run? {
        val app = ctx.applicationContext
        val r = restore(app)?.takeIf { it.cur != null } ?: return null
        val old = if (r.st == St.PLAY) r.copy(pos = player.pos().takeIf { it > 0 } ?: r.pos) else r
        val n = r.copy(items = r.items.with(r.i, r.cur!!.copy(b = b)), pos = 0)
        if (r.busy) player.stop(app)
        if (r.st == St.PLAY) begin(app, n, 0) else save(app, n.copy(st = if (r.idle) r.st else St.PAUSE, ms = len(app, n)))
        arm(app)
        return old
    }

    @Synchronized fun mode(ctx: Context, m: Int) = act(ctx) { app, r ->
        // Chuyển sang tự bấm thì bài trễ chỉ còn là bài chờ bấm; chuyển sang tự động thì bài đang chờ bấm vẫn chờ, không tự kêu.
        save(app, r.copy(mode = m, st = if (r.st == St.LATE || r.st == St.DUE) (if (m == Run.DONG) St.LATE else St.DUE) else r.st))
    }

    @Synchronized fun light(ctx: Context, v: Boolean) = act(ctx) { app, r -> save(app, r.copy(light = v)) }

    /**
     * Sửa lịch của hôm nay khi đang chạy. [l]: từng bài kèm chỗ cũ của nó (−1 là bài mới thêm). Bài đã qua không hiện lại, trừ khi vừa được dời tới giờ sau này.
     * Sửa xong không tự phát bài nào: bài vừa đặt vào giờ đã qua thì chờ bấm.
     */
    @Synchronized fun edit(ctx: Context, l: List<Pair<Muc, Int>>) = act(ctx) { app, r ->
        val t = now()
        val s = l.sortedBy { it.first.t }
        val pend = if (r.idle) r.i else r.nxt
        val n0 = r.copy(items = s.map { it.first })
        val p = s.indexOfFirst { (x, o) -> o >= pend || (o < 0 || r.items[o].t != x.t) && at(n0, x) >= t }.let { if (it < 0) s.size else it }
        val i = s.indexOfFirst { it.second == r.i }
        val prev = if (r.prev < 0) -1 else s.indexOfFirst { it.second == r.prev }
        val n = n0.copy(prev = prev, prevPos = if (prev < 0) -1 else r.prevPos)
        if (!r.idle && r.st != St.END && i >= 0) {
            val m = n.copy(i = i, nxt = p)
            save(app, if (r.st != St.PLAY && m.cur!!.b != r.cur!!.b) m.copy(pos = 0, st = St.PAUSE, ms = len(app, m)) else m)
        } else {
            if (r.busy) player.stop(app)
            val at = if (p >= s.size) p else near(n, p, t)
            val same = at == i && s.getOrNull(at)?.first?.b == r.cur?.b
            val m = n.copy(i = at, nxt = at + 1, pos = if (same) r.pos else 0)
            save(app, m.copy(ms = len(app, m), st = when { m.cur == null -> St.END; at(m, m.cur!!) > t -> St.WAIT; r.auto -> St.LATE; else -> St.DUE }))
        }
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

    private fun watch(ctx: Context) = PendingIntent.getBroadcast(ctx, 123, Intent(ctx, KhoaAlarm::class.java).setAction(KhoaAlarm.WATCH), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun cancelAlarm(ctx: Context) = ctx.getSystemService(AlarmManager::class.java).let { it.cancel(pending(ctx)); it.cancel(watch(ctx)); watchAt = 0 }

    @Volatile private var watchAt = 0L

    /** Đang phát: luôn có một báo thức chờ sẵn. App còn sống thì nó bị dời đi mãi; app bị tắt thì nó gọi app dậy phát tiếp. */
    private fun armWatch(ctx: Context, am: AlarmManager, on: Boolean) {
        if (!on) { if (watchAt != 0L) { am.cancel(watch(ctx)); watchAt = 0 }; return }
        val t = now() + WATCH_MS
        if (t - watchAt in 0 until WATCH_MS / 3) return
        watchAt = t
        try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, watch(ctx)) }
        catch (e: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, watch(ctx)) }
    }

    /** Hẹn đúng giờ bài tự động kế tiếp (kể cả khi bài đang hiện bị lỡ, tạm dừng hay vừa phát xong), để điện thoại đang ngủ vẫn phát. */
    fun arm(ctx: Context) {
        val r = _state.value
        val am = ctx.getSystemService(AlarmManager::class.java)
        val now = now()
        armWatch(ctx, am, r?.st == St.PLAY || r?.st == St.CALL)
        val t = r?.takeIf { it.auto && it.st != St.PLAY }?.let { x -> x.items.drop(if (x.idle) x.i else x.nxt).map { at(x, it) }.firstOrNull { it > now } }
        if (t == null) { am.cancel(pending(ctx)); return }
        try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(ctx)) }
        catch (e: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(ctx)) }
    }

    /** Test: quên trạng thái trong bộ nhớ như khi app vừa mở lại. */
    internal fun forget() { loaded = false; killed = false; watchAt = 0; beatAt = 0; _state.value = null; kh = null }
}

/** Tới giờ bài tự động; máy vừa khởi động lại hay app vừa cập nhật thì hẹn lại giờ (Android không cho tự phát ngay lúc khởi động). */
class KhoaAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        if (intent.action == WATCH && KhoaRun.revive(app)) return
        KhoaRun.tick(app, boot = intent.action != null && intent.action != WATCH)
    }

    companion object { const val WATCH = "vn.chuongthien.app.kh.CANH" }
}
