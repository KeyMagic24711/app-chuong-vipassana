package vn.chuongthien.app.remote

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.tr
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.ProgramCopy
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.dps
import vn.chuongthien.app.tuxa.Link

/** Câu báo chung. Không nhắc "máy chủ" ở màn thường. */
fun noContact() = tr("Không có liên lạc. Thử lại sau.", "No connection. Try again later.")
fun needUpdate() = tr("Cần cập nhật app chuông trên máy đó.", "Update the bell app on that phone first.")

/**
 * Bản 1.4, Bước 7 (KE-HOACH-v1.4.md mục 4.4, 4.5, 4.7): lõi của Bell Remote. Danh tính riêng của app (id/khóa), máy chủ,
 * ghép máy phụ, danh sách máy chuông, tải gói dữ liệu của một máy vào bản riêng của máy đó ([Store]), gửi gói và lệnh.
 */
object RemoteCore {
    class Conf(ctx: Context) {
        private val sp: SharedPreferences = ctx.dps().getSharedPreferences("remote", Context.MODE_PRIVATE)
        var id: String
            get() = sp.getString("id", "").orEmpty()
            set(v) = sp.edit().putString("id", v).apply()
        var key: String
            get() = sp.getString("key", "").orEmpty()
            set(v) = sp.edit().putString("key", v).apply()
        /** Máy này là máy chủ (theo lần hỏi Worker gần nhất). */
        var master: Boolean
            get() = sp.getBoolean("master", false)
            set(v) = sp.edit().putBoolean("master", v).apply()
        var coSao: Boolean
            get() = sp.getBoolean("coSao", false)
            set(v) = sp.edit().putBoolean("coSao", v).apply()
        /** Danh sách máy lần gần nhất (để mở app khi mất mạng vẫn thấy). */
        var devicesJson: String
            get() = sp.getString("devices", "").orEmpty()
            set(v) = sp.edit().putString("devices", v).apply()
        /** Máy chuông (trung tâm) đang chọn làm giao diện chính khi mở Bell Remote. */
        var goneJson: String
            get() = sp.getString("gone", "").orEmpty()
            set(v) = sp.edit().putString("gone", v).apply()
        var primaryId: String
            get() = sp.getString("primary", "").orEmpty()
            set(v) = sp.edit().putString("primary", v).apply()
        /** Đồng hồ máy chủ trừ đồng hồ điện thoại này, để "liên lạc 1 phút trước" đúng cả khi máy chỉnh sai giờ. */
        var skew: Long
            get() = sp.getLong("skew", 0L)
            set(v) = sp.edit().putLong("skew", v).apply()
        var lastEvent: Long
            get() = sp.getLong("lastEvent", -1L)
            set(v) = sp.edit().putLong("lastEvent", v).apply()

        // Báo về điện thoại này khi (Mẫu 13.6). Chuông không kêu thì luôn báo.
        var battery: Boolean
            get() = sp.getBoolean("n-battery", true)
            set(v) = sp.edit().putBoolean("n-battery", v).apply()
        var soon: Boolean
            get() = sp.getBoolean("n-soon", false)
            set(v) = sp.edit().putBoolean("n-soon", v).apply()
        var rang: Boolean
            get() = sp.getBoolean("n-rang", false)
            set(v) = sp.edit().putBoolean("n-rang", v).apply()
        var vibrateOnly: Boolean
            get() = sp.getBoolean("n-vibrate", true)
            set(v) = sp.edit().putBoolean("n-vibrate", v).apply()

        /** Người ở gần máy [dev]: tên và số điện thoại, chỉ giữ trên điện thoại này. */
        fun near(dev: String): Pair<String, String>? =
            sp.getString("near-$dev", null)?.let { v -> runCatching { JSONObject(v) }.getOrNull() }?.let { it.optString("name") to it.optString("phone") }?.takeIf { it.second.isNotBlank() }
        fun setNear(dev: String, name: String, phone: String) {
            if (phone.isBlank()) sp.edit().remove("near-$dev").apply()
            else sp.edit().putString("near-$dev", JSONObject().put("name", name.trim()).put("phone", phone.trim()).toString()).apply()
        }
        /** Đã bấm "Đã nhắc cắm sạc" cho lần pin yếu này của máy [dev]; cắm sạc lại thì quên. */
        fun lowSeen(dev: String) = sp.getBoolean("low-$dev", false)
        fun setLowSeen(dev: String, v: Boolean) = sp.edit().putBoolean("low-$dev", v).apply()
        /** Số tiếng chuông chọn lần trước (1, 3, 6, 9). */
        var strikes: Int
            get() = sp.getInt("strikes", 3)
            set(v) = sp.edit().putInt("strikes", v).apply()
        val auth get() = Link.auth(id, key)
        fun forgetId() = sp.edit().remove("id").remove("key").putBoolean("master", false).apply()
    }

    /** Một máy chuông trong danh sách (R1). */
    data class Dev(
        val id: String, val name: String, val seen: Long, val app: String, val proto: Int, val status: JSONObject, val rev: Long?,
        val remotes: List<String> = emptyList(),
        /** Máy này luôn có mạng: mất liên lạc thì báo (người dùng bật ở Cài đặt). */
        val online: Boolean = false,
        /** Hay dùng: luôn có ở Chọn máy chuông (chỉ máy chủ, bản 1.6d). */
        val sao: Boolean = true,
    ) {
        val label get() = name.ifBlank { tr("Máy chuông", "Bell device") }
        val needsUpdate get() = proto < Link.PROTO
    }

    /** Máy đã xóa, còn lấy lại được (bản 1.6c, B17). */
    data class Gone(val id: String, val name: String, val at: Long) { val label get() = name.ifBlank { tr("Máy chuông", "Bell device") } }

    data class Devices(val master: Boolean, val items: List<Dev>, val offline: Boolean = false, val gone: List<Gone> = emptyList(),
        /** Máy chủ đã dùng mục Hay dùng: Chọn máy chuông chỉ hiện máy có sao. */
        val coSao: Boolean = false)

    private fun gone(s: String): List<Gone> = runCatching { JSONArray(s) }.getOrDefault(JSONArray()).let { a -> List(a.length()) { a.getJSONObject(it).let { o -> Gone(o.optString("id"), o.optString("name"), o.optLong("at")) } } }

    private fun dev(o: JSONObject) = Dev(
        o.optString("id"), o.optString("name"), o.optLong("seen", 0L), o.optString("app"), o.optInt("proto", 0),
        o.optJSONObject("status") ?: JSONObject(), if (o.isNull("rev") || !o.has("rev")) null else o.optLong("rev"),
        (o.optJSONArray("remotes") ?: JSONArray()).let { a -> List(a.length()) { a.getJSONObject(it).optString("name") } },
        o.optBoolean("online"), o.optBoolean("sao", true),
    )

    /** Đăng ký Bell Remote với Worker nếu chưa có. */
    suspend fun ensure(ctx: Context): Conf? {
        val c = Conf(ctx.applicationContext)
        if (c.id.isNotEmpty() && c.key.isNotEmpty()) return c
        val r = Link.call("POST", "register", JSONObject().put("kind", "remote").put("name", Cloud.deviceName(ctx))
            .put("app", BuildConfig.VERSION_NAME).put("proto", Link.PROTO))
        if (!r.ok) return null
        val id = r.json.optString("id"); val key = r.json.optString("key")
        if (id.isEmpty() || key.isEmpty()) return null
        c.id = id; c.key = key
        return c
    }

    /** Gọi Worker bằng khóa của Bell Remote; Worker không nhận khóa (đã bị xóa) thì đăng ký lại một lần. */
    suspend fun call(ctx: Context, method: String, path: String, body: JSONObject? = null): Link.Reply {
        val c = ensure(ctx) ?: return Link.Reply(0, JSONObject())
        val r = Link.call(method, path, body, c.auth)
        if (r.code != 401) return r
        c.forgetId()
        val c2 = ensure(ctx) ?: return r
        return Link.call(method, path, body, c2.auth)
    }

    fun cached(ctx: Context): Devices {
        val c = Conf(ctx.applicationContext)
        val a = runCatching { JSONArray(c.devicesJson) }.getOrDefault(JSONArray())
        return Devices(c.master, List(a.length()) { dev(a.getJSONObject(it)) }, offline = true, gone = gone(c.goneJson), coSao = c.coSao)
    }

    /** Danh sách máy chuông điều khiển được: máy chủ thấy mọi máy đang bật công tắc, máy phụ chỉ máy đã ghép. */
    suspend fun devices(ctx: Context): Devices {
        var r = call(ctx, "GET", "devices")
        if (!r.ok) return cached(ctx)
        val c = Conf(ctx.applicationContext)
        // Lần đầu dùng bản có Hay dùng: máy đang chọn và các máy đã tự ghép được đánh sao sẵn, để Chọn máy chuông không trống.
        if (r.json.optBoolean("master") && r.json.has("coSao") && !r.json.optBoolean("coSao")) {
            val first = c.primaryId.ifEmpty { r.json.optJSONArray("items")?.optJSONObject(0)?.optString("id").orEmpty() }
            if (first.isNotEmpty() && call(ctx, "POST", "sao", JSONObject().put("bell", first)).ok) call(ctx, "GET", "devices").let { if (it.ok) r = it }
        }
        c.master = r.json.optBoolean("master")
        c.coSao = c.master && r.json.optBoolean("coSao")
        val a = r.json.optJSONArray("items") ?: JSONArray()
        if (r.json.has("now")) c.skew = r.json.optLong("now") - System.currentTimeMillis()
        c.devicesJson = a.toString()
        c.goneJson = r.json.optJSONArray("gone")?.toString().orEmpty()
        return Devices(c.master, List(a.length()) { dev(a.getJSONObject(it)) }, gone = gone(c.goneJson), coSao = c.coSao)
    }

    /** Lưu trạng thái mới của máy [id] vào danh sách giữ trên điện thoại, để mở app khi mất mạng vẫn thấy lần cuối. */
    fun remember(ctx: Context, d: Dev) {
        val c = Conf(ctx.applicationContext)
        val a = runCatching { JSONArray(c.devicesJson) }.getOrNull() ?: return
        for (i in 0 until a.length()) a.getJSONObject(i).let { if (it.optString("id") == d.id) it.put("status", d.status).put("seen", d.seen) }
        c.devicesJson = a.toString()
    }

    /**
     * Gửi mã nhận tin và các mục muốn báo cho máy chủ, để có việc là báo ngay về điện thoại này. Gọi khi mở app và khi đổi mục báo.
     */
    suspend fun sendMe(ctx: Context): Boolean {
        val c = Conf(ctx.applicationContext)
        val o = JSONObject().put("name", Cloud.deviceName(ctx)).put("app", BuildConfig.VERSION_NAME).put("proto", Link.PROTO)
            .put("want", JSONObject().put("soon", c.soon).put("rang", c.rang))
        vn.chuongthien.app.tuxa.Wake.token(ctx)?.let { o.put("token", it) }
        return call(ctx, "POST", "me", o).ok
    }

    suspend fun setOnline(ctx: Context, id: String, on: Boolean): Boolean = call(ctx, "PATCH", "devices/$id", JSONObject().put("online", on)).ok

    /** Đánh hay bỏ dấu Hay dùng (chỉ máy chủ). */
    suspend fun star(ctx: Context, id: String, on: Boolean): Boolean {
        val ok = call(ctx, if (on) "PUT" else "DELETE", "devices/$id/sao").ok
        if (ok) {
            val c = Conf(ctx.applicationContext)
            runCatching { JSONArray(c.devicesJson) }.getOrNull()?.let { a -> for (i in 0 until a.length()) a.getJSONObject(i).let { if (it.optString("id") == id) it.put("sao", on) }; c.devicesJson = a.toString() }
        }
        return ok
    }

    // ───────── Máy chủ (R4) ─────────

    sealed interface Activate {
        data object Ok : Activate
        data class Wrong(val left: Int) : Activate
        data class Blocked(val minutes: Int) : Activate
        data object Net : Activate
    }

    suspend fun activate(ctx: Context, code: String): Activate {
        val r = call(ctx, "POST", "master/activate", JSONObject().put("code", code.trim()))
        return when {
            r.ok -> { Conf(ctx.applicationContext).master = true; vn.chuongthien.app.khoa.Khoa.hello(ctx); Activate.Ok }
            r.code == 403 -> Activate.Wrong(r.json.optInt("left", 0))
            r.code == 429 -> Activate.Blocked(r.json.optInt("minutes", 15))
            else -> Activate.Net
        }
    }

    suspend fun release(ctx: Context): Boolean {
        val r = call(ctx, "POST", "master/release")
        if (r.ok) { Conf(ctx.applicationContext).master = false; vn.chuongthien.app.khoa.Khoa.hello(ctx) }
        return r.ok
    }

    // ───────── Ghép máy phụ (R3) ─────────

    sealed interface Pairing {
        data class Waiting(val bellName: String) : Pairing
        data class Done(val bellId: String, val bellName: String) : Pairing
        data object Denied : Pairing
        data object Wrong : Pairing
        data object Net : Pairing
    }

    /** Mã 8 ký tự gõ tay (bỏ dấu cách, gạch) hoặc nội dung QR "VBPAIR:<mã>". */
    fun normCode(s: String): String = s.trim().removePrefix("VBPAIR:").uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

    suspend fun claim(ctx: Context, code: String): Pairing {
        val r = call(ctx, "POST", "pair/claim", JSONObject().put("code", normCode(code)))
        return when {
            r.ok -> Pairing.Waiting(r.json.optJSONObject("bell")?.optString("name").orEmpty())
            r.code == 404 || r.code == 429 -> Pairing.Wrong
            else -> Pairing.Net
        }
    }

    suspend fun pairStatus(ctx: Context, code: String): Pairing {
        val r = call(ctx, "GET", "pair/status?code=" + normCode(code))
        if (!r.ok) return if (r.code == 404) Pairing.Wrong else Pairing.Net
        val bell = r.json.optJSONObject("bell") ?: JSONObject()
        return when (r.json.optString("state")) {
            "done" -> Pairing.Done(bell.optString("id"), bell.optString("name"))
            "denied" -> Pairing.Denied
            "claimed" -> Pairing.Waiting(bell.optString("name"))
            else -> Pairing.Wrong
        }
    }

    suspend fun rename(ctx: Context, id: String, name: String): Boolean =
        call(ctx, "PATCH", "devices/$id", JSONObject().put("name", name.trim())).ok

    /** Xóa máy khỏi danh sách: máy chủ thì ẩn ở mọi Bell Remote, máy phụ thì chỉ ẩn ở máy này; lấy lại được ([restore]). */
    suspend fun remove(ctx: Context, id: String): Boolean {
        val ok = call(ctx, "DELETE", "devices/$id").ok
        if (ok) withContext(Dispatchers.IO) { runCatching { Store.forget(ctx, id) } }
        return ok
    }

    /** Lấy lại máy đã xóa: dùng tiếp như trước, không phải ghép lại. */
    suspend fun restore(ctx: Context, id: String): Boolean = call(ctx, "POST", "gone/$id").ok

    /** Xóa hẳn: máy không tự hiện lại, muốn dùng thì ghép lại. */
    suspend fun wipe(ctx: Context, id: String): Boolean = call(ctx, "DELETE", "gone/$id").ok

    // ───────── Dữ liệu của một máy (R2) ─────────

    sealed interface Load {
        data object Ok : Load
        data object NoData : Load
        /** Gói của app chuông mới hơn Bell Remote này. */
        data object NeedApp : Load
        data object Net : Load
    }

    /** Chọn máy [id] và tải gói mới nhất vào bản dữ liệu riêng của máy đó (bỏ thay đổi chưa gửi). */
    suspend fun load(ctx: Context, id: String): Load {
        Store.select(ctx, id)
        val r = call(ctx, "GET", "devices/$id/snapshot")
        if (r.code == 404) return Load.NoData
        if (!r.ok) return Load.Net
        val packed = r.json.optString("data")
        if (packed.isEmpty()) return Load.NoData
        return withContext(Dispatchers.IO) {
            try {
                Backup.applySnapshot(ctx, Backup.unpack(packed))
                val p = Prefs(ctx)
                p.remoteBaseRev = r.json.optLong("rev", -1L)
                p.remoteBaseHash = keepBase(ctx)
                p.remoteDirtyAt = 0
                Load.Ok
            } catch (e: Exception) {
                if (e.message == "schema") Load.NeedApp else Load.NoData
            }
        }
    }

    // Bản đã tải (hay đã gửi xong) của máy đang chọn, để đếm số chỗ chưa gửi.
    private fun baseFile(ctx: Context) = java.io.File(ctx.dps().filesDir, "goc-${Store.deviceId}.json")

    private fun keepBase(ctx: Context): String {
        val s = Backup.snapshot(ctx)
        runCatching { baseFile(ctx).writeText(s.toString()) }
        return Backup.snapshotHash(s)
    }

    private fun base(ctx: Context): JSONObject? = runCatching { JSONObject(baseFile(ctx).readText()) }.getOrNull()

    /** Các thay đổi chưa gửi của máy đang chọn, đếm theo việc người dùng làm ([Changes]). */
    suspend fun changeList(ctx: Context): List<Change> = withContext(Dispatchers.IO) {
        if (Store.deviceId.isEmpty()) return@withContext emptyList()
        val p = Prefs(ctx)
        if (p.remoteBaseRev < 0) return@withContext emptyList()
        val cur = Backup.snapshot(ctx)
        if (Backup.snapshotHash(cur) == p.remoteBaseHash) return@withContext emptyList()
        val base = base(ctx) ?: return@withContext listOf(Change("all", Change.Tag.EDIT, "", tr("Lịch của máy", "The device's schedule"), null, tr("Đã đổi", "Changed")))
        Changes.list(base, cur)
    }

    suspend fun changes(ctx: Context): Int = changeList(ctx).size

    /** Có thay đổi chưa gửi ở máy đang chọn. Sửa rồi sửa lại như cũ thì coi như chưa sửa. */
    suspend fun dirty(ctx: Context): Boolean = changeList(ctx).isNotEmpty()

    /** Bỏ một thay đổi. Trả về bản trước khi bỏ, để Hoàn tác bằng [putBack]; null là chưa bỏ được. */
    suspend fun drop(ctx: Context, c: Change): JSONObject? = withContext(Dispatchers.IO) {
        val was = Backup.snapshot(ctx)
        runCatching { Backup.applySnapshot(ctx, Changes.undo(was, c)); was }.getOrNull()
    }

    suspend fun putBack(ctx: Context, s: JSONObject) = withContext(Dispatchers.IO) { runCatching { Backup.applySnapshot(ctx, s) }.isSuccess }

    /** Bỏ mọi thay đổi: lịch về đúng như bản của máy chuông. */
    suspend fun dropAll(ctx: Context): Boolean = withContext(Dispatchers.IO) { base(ctx)?.let { b -> runCatching { Backup.applySnapshot(ctx, b) }.isSuccess } == true }

    sealed interface Send {
        /** [cancelled]: số lệnh đánh chuông còn chờ vừa bị lệnh Dừng này hủy. */
        data class Sent(val cid: String, val cancelled: Int = 0) : Send
        data object NeedsUpdate : Send
        data object Net : Send
        /** Không gửi được vì lỗi ở Bell Remote (vd tải nhạc lên cloud lỗi); [message] là lời báo cho người dùng. */
        data class Error(val message: String) : Send
    }

    /** Gửi lệnh tới máy đang chọn. */
    suspend fun command(ctx: Context, id: String, type: String, body: JSONObject? = null, baseRev: Long? = null, ttl: Long? = null): Send {
        val o = JSONObject().put("type", type).put("proto", Link.PROTO)
        if (body != null) o.put("body", body)
        if (baseRev != null) o.put("baseRev", baseRev)
        if (ttl != null) o.put("ttl", ttl)
        val r = call(ctx, "POST", "devices/$id/commands", o)
        return when {
            r.ok -> Send.Sent(r.json.optString("id"), r.json.optInt("cancelled", 0))
            r.code == 409 -> Send.NeedsUpdate
            else -> Send.Net
        }
    }

    /** Gửi cả gói dữ liệu đã sửa (Lưu). */
    suspend fun sendAll(ctx: Context): Send {
        val id = Store.deviceId
        if (id.isEmpty()) return Send.Net
        // Nhạc tự thêm trên Bell Remote lên cloud trước, để máy chuông tải về được.
        try { Cloud.pushOwnForRemote(ctx) } catch (e: Cloud.Failure) { return Send.Error(e.message.orEmpty()) }
        val p = Prefs(ctx)
        val data = withContext(Dispatchers.IO) { Backup.pack(Backup.snapshot(ctx)) }
        val s = command(ctx, id, "apply", JSONObject().put("data", data), p.remoteBaseRev)
        if (s is Send.Sent) p.remotePendingCmd = s.cid
        return s
    }

    sealed interface State {
        data object Pending : State
        data class Done(val result: JSONObject) : State
        data class Failed(val result: JSONObject) : State
        data object Expired : State
        data object Cancelled : State
        data object Gone : State
        data object Net : State
    }

    suspend fun state(ctx: Context, id: String, cid: String): State {
        val r = call(ctx, "GET", "devices/$id/commands/$cid")
        if (r.code == 404) return State.Gone
        if (!r.ok) return State.Net
        val res = r.json.optJSONObject("result") ?: JSONObject()
        return when (r.json.optString("state")) {
            "pending" -> State.Pending
            "done" -> State.Done(res)
            "failed" -> State.Failed(res)
            "expired" -> State.Expired
            "cancelled" -> State.Cancelled
            else -> State.Gone
        }
    }

    /** Chờ máy làm lệnh tối đa [waitMs] (hỏi mỗi 2 giây). */
    suspend fun await(ctx: Context, id: String, cid: String, waitMs: Long = 20_000, step: Long = 2_000): State {
        var waited = 0L
        while (true) {
            val s = state(ctx, id, cid)
            if (s !is State.Pending && s !is State.Net) return s
            if (waited >= waitMs) return s
            delay(step); waited += step
        }
    }

    /**
     * Kết quả của gói đã gửi: máy nhận xong thì lấy số hiệu mới làm gốc; xung đột (máy vừa bị sửa tại chỗ) thì tải lại gói mới.
     * Trả về trạng thái để màn hiện chữ.
     */
    suspend fun settle(ctx: Context, s: State): State {
        val p = Prefs(ctx)
        when (s) {
            is State.Done -> {
                p.remotePendingCmd = ""
                p.remoteBaseRev = s.result.optLong("rev", p.remoteBaseRev)
                p.remoteBaseHash = withContext(Dispatchers.IO) { keepBase(ctx) }
            }
            is State.Failed -> {
                p.remotePendingCmd = ""
                if (s.result.optBoolean("conflict")) load(ctx, Store.deviceId)
            }
            is State.Expired, is State.Cancelled, is State.Gone -> p.remotePendingCmd = ""
            else -> {}
        }
        return s
    }

    // ───────── Phát thử từ các màn dùng chung (Lần 8) ─────────

    private val bg = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)

    /** Nút Phát thử trên Bell Remote: máy chuông đang chọn phát các bài đó (lệnh `test_bell`), báo kết quả bằng Toast. */
    fun preview(ctx: Context, ids: List<Long>) {
        val app = ctx.applicationContext
        val id = Store.deviceId
        fun toast(t: String) = android.widget.Toast.makeText(app, t, android.widget.Toast.LENGTH_SHORT).show()
        if (id.isEmpty()) return
        toast(tr("Đang gửi lệnh phát thử tới máy chuông…", "Sending a test to the bell device…"))
        bg.launch {
            val t = when (val s = command(app, id, "test_bell", JSONObject().put("ringtoneIds", JSONArray(ids)))) {
                is Send.Sent -> when (val st = await(app, id, s.cid)) {
                    is State.Done -> tr("Máy chuông đang phát thử.", "The bell device is playing the test.")
                    is State.Failed -> if (st.result.optString("error") == "ringing") tr("Máy đang kêu chuông thật, chưa phát thử được.", "The device is ringing a real bell; try later.")
                        else tr("Máy báo lỗi: %s", "The device reported an error: %s").format(st.result.optString("error"))
                    else -> tr("Máy chưa nhận. Máy sẽ nhận khi có mạng.", "Not received yet. The device will get it when online.")
                }
                Send.NeedsUpdate -> needUpdate()
                Send.Net -> noContact()
                is Send.Error -> s.message
            }
            toast(t)
        }
    }

    // ───────── Gửi chương trình sang máy khác (R6, Lần 9) ─────────

    /**
     * Gửi chương trình [programId] của máy đang chọn sang từng máy [targets]: lấy gói mới nhất của máy nhận trên Worker,
     * thêm chương trình (trùng tên thì "{tên} (2)"), gửi lệnh `apply` với số hiệu của gói đó. Trả lời báo cho từng máy.
     * Máy nhận đang có thay đổi chưa gửi trên Bell Remote thì lần gửi sau của máy đó sẽ báo "máy vừa bị sửa" và tải lại.
     */
    suspend fun sendProgram(ctx: Context, programId: Long, targets: List<Dev>): List<Pair<Dev, String>> {
        try { Cloud.pushOwnForRemote(ctx) } catch (e: Cloud.Failure) { return targets.map { it to e.message.orEmpty() } }
        val src = withContext(Dispatchers.IO) { Backup.snapshot(ctx) }
        return targets.map { t ->
            t to run {
                if (t.needsUpdate) return@run needUpdate()
                val r = call(ctx, "GET", "devices/${t.id}/snapshot")
                if (r.code == 404) return@run tr("Máy chưa gửi dữ liệu. Mở app chuông trên máy đó khi có mạng.", "The device has not sent its data yet. Open the bell app on it while online.")
                if (!r.ok) return@run noContact()
                val packed = try {
                    withContext(Dispatchers.IO) { Backup.pack(ProgramCopy.merge(src, programId, Backup.unpack(r.json.optString("data"))).data) }
                } catch (e: Exception) { return@run tr("Dữ liệu của máy này lỗi, chưa gửi được.", "This device's data is damaged; nothing was sent.") }
                when (val s = command(ctx, t.id, "apply", JSONObject().put("data", packed), r.json.optLong("rev", -1L))) {
                    is Send.Sent -> stateText(await(ctx, t.id, s.cid, waitMs = 10_000))
                    Send.NeedsUpdate -> needUpdate()
                    Send.Net -> noContact()
                    is Send.Error -> s.message
                }
            }
        }
    }
}
