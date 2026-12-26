package vn.chuongthien.app.tuxa

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.MaintReceiver
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.dps

/**
 * Bản 1.6: việc máy chuông báo cho Bell Remote. Chuông không kêu và pin yếu luôn báo (máy tắt mạng thì giữ lại, báo lúc có
 * mạng); sắp kêu và vừa kêu xong chỉ báo khi có Bell Remote bật mục đó ([BellLink.Conf.wantSoon], [BellLink.Conf.wantRang]).
 * Mọi lỗi ở đây bỏ qua: không được ảnh hưởng tới chuông.
 */
object Events {
    const val MISSED = "missed"
    const val BATTERY = "battery"
    const val SOON = "soon"
    const val RANG = "rang"

    /** Báo sắp kêu trước chừng này. */
    const val SOON_MS = 2 * 60_000L
    const val LOW = 20

    private val lock = Mutex()
    private fun sp(ctx: Context) = ctx.dps().getSharedPreferences("tuxa-viec", Context.MODE_PRIVATE)
    private fun read(ctx: Context) = runCatching { JSONArray(sp(ctx).getString("items", "[]")) }.getOrDefault(JSONArray())

    /** Ghi một việc vào hàng chờ gửi. Máy chưa bật điều khiển từ xa hay chưa đăng ký thì thôi. */
    @Synchronized
    fun add(ctx: Context, type: String, at: Long, data: JSONObject = JSONObject()) {
        if (BuildConfig.REMOTE) return
        val c = BellLink.Conf(ctx)
        if (!c.enabled || c.id.isEmpty()) return
        if (type == SOON && !c.wantSoon || type == RANG && !c.wantRang) return
        val a = read(ctx)
        val l = (List(a.length()) { a.getJSONObject(it) } + JSONObject().put("type", type).put("at", at).put("data", data)).takeLast(50)
        sp(ctx).edit().putString("items", JSONArray(l).toString()).apply()
    }

    /** Việc còn đáng báo: sắp kêu quá giờ, vừa kêu xong đã quá 1 giờ thì bỏ. */
    fun fresh(l: List<JSONObject>, now: Long): List<JSONObject> = l.filter {
        when (it.optString("type")) {
            SOON -> it.optLong("at") > now
            RANG -> now - it.optLong("at") < 3600_000L
            else -> true
        }
    }

    @Synchronized
    private fun take(ctx: Context): List<JSONObject> {
        val a = read(ctx)
        return List(a.length()) { a.getJSONObject(it) }
    }

    @Synchronized
    private fun drop(ctx: Context, n: Int) {
        val l = take(ctx).drop(n)
        sp(ctx).edit().putString("items", JSONArray(l).toString()).apply()
    }

    /** Gửi hàng chờ; mạng lỗi thì giữ lại cho lần sau. */
    suspend fun flush(ctx: Context): Boolean = lock.withLock {
        val c = BellLink.Conf(ctx)
        val all = take(ctx)
        if (all.isEmpty()) return@withLock true
        if (!c.enabled || c.id.isEmpty()) return@withLock false
        val go = fresh(all, System.currentTimeMillis())
        if (go.isNotEmpty() && !Link.call("POST", "bell/events", JSONObject().put("items", JSONArray(go)), c.auth).ok) return@withLock false
        drop(ctx, all.size)
        true
    }

    /** Chuông [name] lúc [at] không kêu; [cut]: đang kêu thì bị máy tắt app. */
    fun missed(ctx: Context, at: Long, name: String, why: String, id: Long = 0, cut: Boolean = false) =
        add(ctx, MISSED, at, JSONObject().put("name", name).put("why", why).put("bell", id).apply { if (cut) put("cut", true) })

    /** Pin dưới [LOW]% mà chưa cắm sạc: báo một lần cho tới khi cắm sạc hay pin lên lại. */
    fun battery(ctx: Context, b: Maint.Battery = Maint.battery(ctx)) {
        val sent = sp(ctx).getBoolean("low", false)
        if (b.charging || b.pct >= LOW + 10) { if (sent) sp(ctx).edit().putBoolean("low", false).apply(); return }
        if (sent || b.pct >= LOW) return
        sp(ctx).edit().putBoolean("low", true).apply()
        add(ctx, BATTERY, System.currentTimeMillis(), JSONObject().put("pct", b.pct))
    }

    // ───────── Sắp kêu ─────────

    const val ACTION_SOON = "vn.chuongthien.app.action.SOON"
    private const val REQ_SOON = 105

    private fun pending(ctx: Context) = PendingIntent.getBroadcast(ctx, REQ_SOON, Intent(ctx, MaintReceiver::class.java).setAction(ACTION_SOON),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Hẹn báo trước chuông [at] hai phút, chỉ khi có Bell Remote muốn nhận. Đây là báo thức riêng, không đụng báo thức của chuông. */
    fun scheduleSoon(ctx: Context, at: Long?) {
        if (BuildConfig.REMOTE) return
        try {
            val am = ctx.getSystemService(AlarmManager::class.java)
            val c = BellLink.Conf(ctx)
            val t = (at ?: 0L) - SOON_MS
            if (at == null || !c.enabled || !c.wantSoon || t <= System.currentTimeMillis()) { am.cancel(pending(ctx)); return }
            if (Scheduler.canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(ctx))
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pending(ctx))
        } catch (_: Exception) {}
    }

    /** Báo thức hai phút trước chuông: ghi việc rồi gửi ngay. */
    suspend fun onSoon(ctx: Context) {
        val now = System.currentTimeMillis()
        val n = Scheduler.computeNext(ctx, now) ?: return
        val bell = n.bell ?: return
        if (n.at - now > SOON_MS + 60_000L) return
        add(ctx, SOON, n.at, JSONObject().put("name", bell.name))
        flush(ctx)
    }

    /** Một chuông vừa kêu xong hay bị dừng. */
    fun rang(ctx: Context, at: Long, name: String, status: String) {
        if (status != "played" && status != "stopped") return
        add(ctx, RANG, at, JSONObject().put("name", name).put("stopped", status == "stopped"))
        if (BellLink.Conf(ctx).let { it.wantRang && it.enabled && it.id.isNotEmpty() }) Wake.now(ctx)
    }

    /** Số chuông đã kêu hôm nay và các chuông lỡ chưa xử lý, để Bell Remote hiện "Máy chạy tốt" hay "Chuông … không kêu". */
    suspend fun today(ctx: Context, o: JSONObject) {
        val db = AppDb.get(ctx)
        val from = vn.chuongthien.app.data.Missed.since()
        val miss = db.history().missed(from)
        if (miss.isNotEmpty()) o.put("missed", JSONArray(miss.map { h -> JSONObject().put("id", h.id).put("at", h.scheduledAt).put("name", h.bellName).put("why", h.detail) }))
        o.put("rung", db.history().rungSince(from))
    }

    /** Âm lượng vừa đổi mà chuông đang kêu thì đổi luôn. */
    fun volumeChanged() = RingService.applyVolume()
}
