package vn.chuongthien.app.tuxa

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.App
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.R
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.both
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.MissingSounds
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Updater
import vn.chuongthien.app.dps
import vn.chuongthien.app.tr

/**
 * Bản 1.4, Bước 6 (KE-HOACH-v1.4.md mục 4.3, 4.7): máy chuông nhận điều khiển từ xa.
 *
 * Chỉ chạy trên app chuông. Mỗi lần [sync]: đăng ký nếu chưa có, báo tên/phiên bản/token/trạng thái, gửi gói dữ liệu mới nếu
 * dữ liệu đã đổi, lấy hàng lệnh và làm lần lượt. Mạng hay Worker lỗi thì thôi, lần sau làm lại; không bao giờ đụng tới việc
 * hẹn chuông (chuông kêu theo dữ liệu trên máy như mọi bản trước).
 */
object BellLink {
    /** Cài đặt điều khiển từ xa của máy chuông (riêng, không đi theo sao lưu hay gói dữ liệu). */
    class Conf(ctx: Context) {
        private val sp: SharedPreferences = ctx.dps().getSharedPreferences("tuxa", Context.MODE_PRIVATE)
        var id: String
            get() = sp.getString("id", "").orEmpty()
            set(v) = sp.edit().putString("id", v).apply()
        var key: String
            get() = sp.getString("key", "").orEmpty()
            set(v) = sp.edit().putString("key", v).apply()
        /** Công tắc "Cho phép điều khiển từ xa" (Quản trị); mặc định bật, cả máy nâng cấp từ 1.3.1 (phương án B). */
        var enabled: Boolean
            get() = sp.getBoolean("enabled", true)
            set(v) = sp.edit().putBoolean("enabled", v).apply()
        /** Đã báo Worker công tắc tắt (để không báo lại mỗi lần). */
        var offSent: Boolean
            get() = sp.getBoolean("offSent", false)
            set(v) = sp.edit().putBoolean("offSent", v).apply()
        /** Số hiệu và dấu của gói dữ liệu đã gửi gần nhất. */
        var rev: Long
            get() = sp.getLong("rev", 0L)
            set(v) = sp.edit().putLong("rev", v).apply()
        var hash: String
            get() = sp.getString("hash", "").orEmpty()
            set(v) = sp.edit().putString("hash", v).apply()
        /** Tên máy trên Worker (máy chủ đặt được). */
        var name: String
            get() = sp.getString("name", "").orEmpty()
            set(v) = sp.edit().putString("name", v).apply()
        /** Có Bell Remote muốn nhận báo "sắp kêu", "vừa kêu xong" (Worker trả về mỗi lần báo trạng thái). */
        var wantSoon: Boolean
            get() = sp.getBoolean("wantSoon", false)
            set(v) = sp.edit().putBoolean("wantSoon", v).apply()
        var wantRang: Boolean
            get() = sp.getBoolean("wantRang", false)
            set(v) = sp.edit().putBoolean("wantRang", v).apply()
        val auth get() = Link.auth(id, key)
        fun forgetId() = sp.edit().remove("id").remove("key").remove("rev").remove("hash").apply()
    }

    private val lock = Mutex()
    /** Chỉ một chỗ làm lệnh tại một lúc (tin gõ cửa và lần hỏi định kỳ có thể tới cùng lúc). */
    private val cmdLock = Mutex()
    private val pushLock = Mutex()

    /** Token FCM của máy (lấy ở [Wake]); null nếu không có Firebase. Test đặt giá trị giả. */
    @Volatile var tokenSource: suspend (Context) -> String? = { Wake.token(it) }

    /** Kết quả một lần [sync], để test và để hẹn làm lại. */
    data class Run(val reached: Boolean, val done: List<String> = emptyList(), val waiting: Boolean = false)

    suspend fun sync(ctx: Context): Run = lock.withLock {
        if (BuildConfig.REMOTE) return@withLock Run(false)
        val app = ctx.applicationContext
        val c = Conf(app)
        if (!c.enabled) {
            if (c.id.isNotEmpty() && !c.offSent) {
                val r = Link.call("POST", "me", JSONObject().put("enabled", false), c.auth)
                if (r.ok) c.offSent = true
                return@withLock Run(r.ok)
            }
            return@withLock Run(false)
        }
        if (!register(app, c)) return@withLock Run(false)
        val me = JSONObject().put("app", BuildConfig.VERSION_NAME).put("proto", Link.PROTO).put("enabled", true)
            .put("name", Cloud.deviceName(app)).put("status", status(app, c))
        runCatching { tokenSource(app) }.getOrNull()?.let { me.put("token", it) }
        val r = Link.call("POST", "me", me, c.auth)
        if (r.code == 401) { c.forgetId(); return@withLock Run(true) } // máy chủ đã xóa máy này: lần sau đăng ký lại
        if (!r.ok) return@withLock Run(false)
        c.offSent = false
        c.name = r.json.optString("name", c.name)
        r.json.optJSONObject("want")?.let { w ->
            val soon = w.optBoolean("soon"); val was = c.wantSoon
            c.wantSoon = soon; c.wantRang = w.optBoolean("rang")
            if (soon != was) Events.scheduleSoon(app, runCatching { Scheduler.computeNext(app) }.getOrNull()?.takeIf { it.bell != null }?.at)
        }
        runCatching { Events.battery(app); Events.flush(app) }
        // `need`: máy chủ không còn bản dữ liệu của máy này (vừa được lấy lại hay ghép lại) nên gửi lại dù không có gì đổi.
        pushSnapshot(app, c, force = r.json.optBoolean("need"))
        val run = commands(app, c) ?: return@withLock Run(true)
        if (run.done.isNotEmpty()) Link.call("POST", "me", JSONObject().put("status", status(app, c)), c.auth)
        run
    }

    /**
     * Tin gõ cửa (bản 1.6): lấy và làm lệnh ngay, không chờ việc nền của Android; lệnh đánh chuông chỉ sống 15 giây.
     * Trả về null khi không liên lạc được (chỗ gọi hẹn việc nền làm lại).
     */
    suspend fun quick(ctx: Context): Run? {
        if (BuildConfig.REMOTE) return null
        val app = ctx.applicationContext
        val c = Conf(app)
        if (!c.enabled || c.id.isEmpty() || c.key.isEmpty()) return null
        val run = commands(app, c) ?: return null
        if (run.done.isNotEmpty()) Link.call("POST", "me", JSONObject().put("status", status(app, c)), c.auth)
        return run
    }

    private suspend fun commands(app: Context, c: Conf): Run? = cmdLock.withLock {
        // Tính hạn từ trước khi hỏi: mạng chậm thì lệnh hết hạn sớm hơn chứ không kêu trễ.
        val asked = SystemClock.elapsedRealtime()
        val cmds = Link.call("GET", "bell/commands", auth = c.auth)
        if (!cmds.ok) return@withLock null
        val items = cmds.json.optJSONArray("items") ?: JSONArray()
        val done = ArrayList<String>()
        var waiting = false
        for (i in 0 until items.length()) {
            val cmd = items.getJSONObject(i)
            val type = cmd.optString("type")
            if (!cmd.isNull("left") && cmd.has("left") && SystemClock.elapsedRealtime() - asked > cmd.optLong("left")) {
                Link.call("POST", "bell/commands/" + cmd.optString("id"), JSONObject().put("ok", false).put("result", JSONObject().put("error", "late")), c.auth)
                continue
            }
            val out = try { handle(app, c, cmd) } catch (e: Exception) { Out(false, JSONObject().put("error", e.message ?: e.javaClass.simpleName)) }
            if (out == null) { waiting = true; continue } // đang reo: để lệnh chờ, làm sau
            // Kèm trạng thái mới ngay trong lời đáp để Bell Remote hiện đúng liền, không phải hỏi lại.
            if (type != "apply" && type != "status" && type != "ping" && type != "unsupported") runCatching { out.result.put("status", status(app, c)) }
            val r = Link.call("POST", "bell/commands/" + cmd.optString("id"), JSONObject().put("ok", out.ok).put("result", out.result), c.auth)
            // Bấm Dừng đúng lúc máy vừa nhận lệnh đánh: máy chủ đã hủy lệnh đó thì chuông vừa đánh phải im.
            if (out.ok && type in RINGS && r.json.optString("state") == "cancelled") RingService.stop(app)
            done += type
        }
        Run(true, done, waiting)
    }

    private suspend fun register(ctx: Context, c: Conf): Boolean {
        if (c.id.isNotEmpty() && c.key.isNotEmpty()) return true
        val r = Link.call("POST", "register", JSONObject().put("kind", "bell").put("name", Cloud.deviceName(ctx))
            .put("app", BuildConfig.VERSION_NAME).put("proto", Link.PROTO))
        if (!r.ok) return false
        val id = r.json.optString("id"); val key = r.json.optString("key")
        if (id.isEmpty() || key.isEmpty()) return false
        c.id = id; c.key = key; c.rev = 0; c.hash = ""
        return true
    }

    /** Gửi gói dữ liệu khi dữ liệu khác gói đã gửi (hoặc [force]). Đổi dữ liệu thì tăng số hiệu. */
    private suspend fun pushSnapshot(ctx: Context, c: Conf, force: Boolean): Boolean = pushLock.withLock { push(ctx, c, force) }

    private suspend fun push(ctx: Context, c: Conf, force: Boolean): Boolean {
        val data = Backup.snapshot(ctx)
        val h = Backup.snapshotHash(data)
        if (h == c.hash && !force) return true
        val rev = if (h == c.hash) c.rev else c.rev + 1
        val r = Link.call("PUT", "bell/snapshot", JSONObject().put("rev", rev).put("data", Backup.pack(data)), c.auth)
        if (r.ok) { c.rev = rev; c.hash = h }
        return r.ok
    }

    /** Có chuông thật đang kêu (phát thử không tính). */
    private fun ringing(): Boolean = RingService.state.value?.let { !it.preview } == true

    private val RINGS = setOf("ring", "test_bell", "missed")

    class Out(val ok: Boolean, val result: JSONObject = JSONObject())

    /** Làm một lệnh; null = chưa làm được lúc này (đang reo), để lại. */
    private suspend fun handle(ctx: Context, c: Conf, cmd: JSONObject): Out? {
        val body = cmd.optJSONObject("body") ?: JSONObject()
        val p = Prefs(ctx)
        return when (cmd.optString("type")) {
            "apply" -> {
                if (ringing()) return null
                apply(ctx, c, body, if (cmd.isNull("baseRev")) -1L else cmd.optLong("baseRev", -1L))
            }
            "stop" -> {
                val was = RingService.state.value != null
                if (was) {
                    RingService.stop(ctx)
                    // Chờ dịch vụ dừng hẳn (thường dưới nửa giây) để trạng thái gửi kèm không còn "đang kêu".
                    withTimeoutOrNull(1_500) { RingService.state.first { it == null } }
                }
                Out(true, JSONObject().put("was", was))
            }
            "pause" -> {
                val now = System.currentTimeMillis()
                val until = body.optLong("until", 0L)
                if (until <= now) return Out(false, JSONObject().put("error", "until"))
                p.pauseFrom = now; p.pauseUntil = until
                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                Out(true, JSONObject().put("until", until))
            }
            "resume" -> {
                p.pauseUntil = 0; p.pauseFrom = 0
                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                Out(true)
            }
            "volume" -> {
                val v = body.optInt("pct", -1)
                if (v !in 5..100) return Out(false, JSONObject().put("error", "pct"))
                p.volumePct = v
                Events.volumeChanged()
                Out(true, JSONObject().put("pct", p.volumePct))
            }
            "test_bell" -> {
                if (p.held(System.currentTimeMillis())) return Out(false, JSONObject().put("error", "held"))
                if (ringing()) return Out(false, JSONObject().put("error", "ringing"))
                val all = AppDb.get(ctx).ringtones().all()
                // Bản 1.5: hỗ trợ chọn trực tiếp 1, 3, 6, 9 tiếng (uri = raw:bell_1/3/6/9) hoặc ringtoneIds.
                val wantUri = body.optString("uri").takeIf { it.isNotEmpty() }
                val byUri = wantUri?.let { u -> all.firstOrNull { it.uri == u }?.id }
                val want = body.optJSONArray("ringtoneIds")?.let { a -> List(a.length()) { a.optLong(it) } }.orEmpty() +
                    listOfNotNull(body.optLong("ringtoneId", 0L).takeIf { it > 0 })
                val ids = (if (byUri != null) listOf(byUri) else want.filter { w -> all.any { it.id == w } }).ifEmpty {
                    listOfNotNull(all.firstOrNull { it.uri == RingService.FALLBACK_URI }?.id ?: all.firstOrNull()?.id)
                }
                if (ids.isEmpty()) return Out(false, JSONObject().put("error", "no sound"))
                RingService.preview(ctx, ids)
                Out(true)
            }
            "admin" -> {
                if (body.has("password")) {
                    val pw = body.optString("password")
                    if (pw.length < 4) return Out(false, JSONObject().put("error", "password"))
                    Admin.set(ctx, pw)
                }
                if (body.has("askPassword")) p.askPassword = body.optBoolean("askPassword")
                body.optJSONArray("locked")?.let { a -> p.locked = Act.parse(List(a.length()) { a.optString(it) }) }
                Out(true)
            }
            "backup_now" -> {
                val e = Backup.auto(ctx)
                if (e == null) Out(true) else Out(false, JSONObject().put("error", e))
            }
            "status", "ping" -> Out(true, status(ctx, c))
            "ring" -> BellActs.ring(ctx, body)
            "missed" -> BellActs.missed(ctx, body)
            "shift" -> BellActs.shift(ctx, cmd.optString("id"), body)
            "skip" -> BellActs.skip(ctx, cmd.optString("id"), body)
            "course_opt" -> BellActs.setOpt(ctx, cmd.optString("id"), body)
            "undo" -> BellActs.undo(ctx, body)
            "pin" -> BellActs.pin(ctx, body)
            "pin_get" -> BellActs.pinGet(ctx, body)
            // Tải nhạc còn thiếu (1.6c, C15). Đang dùng dữ liệu di động thì hẹn tới khi có Wi-Fi, không tự tốn phí.
            "sounds_get" -> {
                val n = vn.chuongthien.app.data.MissingSounds.todo(ctx).size
                val metered = Library.metered(ctx)
                if (n > 0) { if (metered) vn.chuongthien.app.data.MissingSounds.scheduleWifi(ctx) else vn.chuongthien.app.data.MissingSounds.startNow(ctx) }
                Out(true, JSONObject().put("n", n).put("wifi", metered))
            }
            "update" -> update(ctx)
            else -> Out(false, JSONObject().put("error", "unsupported"))
        }
    }

    /**
     * Áp dụng gói từ Bell Remote (mục 4.7). Máy vừa bị sửa tại chỗ (dữ liệu khác gói đã gửi) hoặc Bell Remote sửa trên gói cũ
     * thì từ chối và gửi gói mới để Bell Remote tải lại. Áp dụng xong: hẹn lại chuông, ghi Lịch sử "Đã đổi từ xa", gửi gói mới.
     */
    private suspend fun apply(ctx: Context, c: Conf, body: JSONObject, baseRev: Long): Out {
        val packed = body.optString("data")
        if (packed.isEmpty()) return Out(false, JSONObject().put("error", "data"))
        return pushLock.withLock {
        val nowHash = Backup.snapshotHash(Backup.snapshot(ctx))
        if (nowHash != c.hash || baseRev != c.rev) {
            push(ctx, c, force = true)
            return@withLock Out(false, JSONObject().put("conflict", true).put("rev", c.rev))
        }
        val data = try { Backup.unpack(packed) } catch (e: Exception) { return@withLock Out(false, JSONObject().put("error", "data")) }
        try {
            Backup.applySnapshot(ctx, data)
        } catch (e: IllegalArgumentException) {
            return@withLock Out(false, JSONObject().put("error", "schema").put("update", true))
        }
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        // Nhạc Bell Remote mới thêm (đã lên cloud): tải về ngay với mạng đang có; trong lúc chờ chuông đánh "1 tiếng chuông".
        if (runCatching { Library.missingUsed(ctx) }.getOrDefault(emptyList()).isNotEmpty()) MissingSounds.startNow(ctx)
        val now = System.currentTimeMillis()
        AppDb.get(ctx).history().insert(HistoryEntry(
            bellName = "Bell Remote", scheduledAt = now, status = REMOTE_STATUS,
            detail = both { tr("Đổi chương trình, chuông từ xa", "Programs and bells changed remotely") }, at = now,
        ))
        push(ctx, c, force = false)
        return@withLock Out(true, JSONObject().put("rev", c.rev))
        }
    }

    /** Lịch sử: "Đã đổi từ xa" (R8). */
    const val REMOTE_STATUS = "remote"

    /** Trạng thái gửi Bell Remote (R1, R2): chuông kế tiếp, tạm tắt, đang kêu, âm lượng, pin, phiên bản, số hiệu gói. */
    suspend fun status(ctx: Context, c: Conf = Conf(ctx)): JSONObject {
        val p = Prefs(ctx)
        val o = JSONObject().put("at", System.currentTimeMillis()).put("app", BuildConfig.VERSION_NAME).put("rev", c.rev)
            .put("volume", p.volumePct)
        val now = System.currentTimeMillis()
        runCatching { Scheduler.computeNext(ctx, now) }.getOrNull()?.let { n -> o.put("next", BellActs.next(ctx, n)) }
        // Các chuông sau chuông kế tiếp, để màn chính của Bell Remote hiện cả khi máy đã tắt mạng.
        runCatching { Scheduler.between(ctx, now, now + 24 * 3600_000L).filter { !it.paused && it.bell != null } }.getOrNull()?.let { l ->
            val today = java.time.LocalDate.now().toEpochDay()
            o.put("left", l.count { it.day == today })
            // Giờ các chuông còn lại hôm nay: bảng Tạm tắt của Bell Remote ghi được sẽ bỏ những chuông nào (1.6c, C14).
            o.put("todayAt", JSONArray(l.filter { it.day == today }.map { it.at }))
            if (l.size > 1) o.put("later", JSONArray(l.drop(1).take(4).map { BellActs.next(ctx, it) }))
        }
        runCatching { BellActs.opt(ctx) }.getOrNull()?.let { o.put("opt", it) }
        runCatching { vn.chuongthien.app.data.Courses.running(ctx) }.getOrNull()?.let { o.put("course", true) }
        if (p.held(now)) o.put("held", true)
        val until = p.pauseUntil
        if (until > now) o.put("pauseUntil", until)
        RingService.state.value?.let { s -> if (!s.preview) {
            o.put("ringing", s.title).put("ringAt", s.at).put("ringTrack", s.track)
            if (s.autoOffAt > now) o.put("ringLeft", s.autoOffAt - now)
        } }
        // Cho Bell Remote biết đang hỏi mã hay không (không gửi mã).
        o.put("askPassword", p.askPassword).put("pin", vn.chuongthien.app.data.Pin.isSet(ctx))
        runCatching { Events.today(ctx, o) }
        runCatching { vn.chuongthien.app.alarm.Maint.battery(ctx) }.getOrNull()?.let { o.put("battery", it.pct).put("charging", it.charging) }
        runCatching {
            o.put("bad", JSONArray(vn.chuongthien.app.alarm.Checks.items(ctx).filter { !it.ok }.map { it.kind.name }))
            o.put("missingSounds", Library.missingUsed(ctx).size)
            o.put("output", vn.chuongthien.app.alarm.Output.pick(ctx, p.externalOnly).label)
        }
        return o
    }

    /**
     * Lệnh `update` (kế hoạch 4.8): máy chuông tự kiểm kênh cập nhật của mình, có bản mới thì tải về rồi hiện thông báo
     * "bấm để cài" (Android không cho app tự cài, người ở máy chuông phải bấm). Đang dùng bản mới nhất thì báo lại.
     */
    private suspend fun update(ctx: Context): Out {
        val info = try { Updater.check(ctx) } catch (e: Exception) { return Out(false, JSONObject().put("error", "network")) }
            ?: return Out(true, JSONObject().put("latest", true).put("version", BuildConfig.VERSION_NAME))
        val f = try { Updater.download(ctx, info) } catch (e: Exception) { return Out(false, JSONObject().put("error", "download")) }
        notifyUpdate(ctx, info, f)
        return Out(true, JSONObject().put("ready", true).put("version", info.versionName))
    }

    private fun notifyUpdate(ctx: Context, info: Updater.Info, f: java.io.File) {
        if (!Scheduler.canNotify(ctx)) return
        val tap = android.app.PendingIntent.getActivity(ctx, 310, Updater.installIntent(ctx, f),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
        val n = androidx.core.app.NotificationCompat.Builder(ctx, App.CH_WARN)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(tr("Có bản cập nhật %s", "Update %s is ready").format(info.versionName))
            .setContentText(tr("Bell Remote đã cho tải về. Bấm để cài.", "Downloaded at Bell Remote's request. Tap to install."))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        ctx.getSystemService(android.app.NotificationManager::class.java).notify(App.NOTIF_UPDATE, n)
    }

    // ───────── Ghép máy phụ, danh sách máy phụ (R7) ─────────

    class Pending(val code: String, val remoteId: String, val remoteName: String)
    class Remote(val id: String, val name: String, val at: Long)

    /** Tạo mã ghép (8 ký tự, 10 phút). Trả (mã, hạn) hoặc null. */
    suspend fun newPairCode(ctx: Context): Pair<String, Long>? {
        val c = Conf(ctx.applicationContext)
        if (!c.enabled || !register(ctx, c)) return null
        val r = Link.call("POST", "pair/new", auth = c.auth)
        if (!r.ok) return null
        return r.json.optString("code") to r.json.optLong("expires")
    }

    suspend fun pending(ctx: Context): Pending? {
        val c = Conf(ctx.applicationContext)
        if (c.id.isEmpty() || !c.enabled) return null
        val r = Link.call("GET", "pair/pending", auth = c.auth)
        val o = r.json.optJSONObject("pending") ?: return null
        val rm = o.optJSONObject("remote") ?: JSONObject()
        return Pending(o.optString("code"), rm.optString("id"), rm.optString("name"))
    }

    suspend fun confirm(ctx: Context, code: String, ok: Boolean): Boolean {
        val c = Conf(ctx.applicationContext)
        return Link.call("POST", "pair/confirm", JSONObject().put("code", code).put("ok", ok), c.auth).ok
    }

    suspend fun remotes(ctx: Context): List<Remote>? {
        val c = Conf(ctx.applicationContext)
        if (c.id.isEmpty()) return emptyList()
        val r = Link.call("GET", "bell/remotes", auth = c.auth)
        if (!r.ok) return null
        val a = r.json.optJSONArray("items") ?: JSONArray()
        return List(a.length()) { a.getJSONObject(it).let { o -> Remote(o.optString("id"), o.optString("name"), o.optLong("at")) } }
    }

    suspend fun removeRemote(ctx: Context, id: String): Boolean {
        val c = Conf(ctx.applicationContext)
        return Link.call("DELETE", "bell/remotes/$id", auth = c.auth).ok
    }

    /** Bật/tắt công tắc (Quản trị). Tắt: báo Worker ngay để hủy lệnh chờ và giấu máy; mạng lỗi thì lần [sync] sau báo. */
    suspend fun setEnabled(ctx: Context, on: Boolean) {
        val c = Conf(ctx.applicationContext)
        c.enabled = on
        c.offSent = false
        sync(ctx)
    }
}
