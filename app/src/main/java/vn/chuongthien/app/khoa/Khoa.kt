package vn.chuongthien.app.khoa

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.dps
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.tr
import vn.chuongthien.app.tuxa.Link
import vn.chuongthien.app.tuxa.Wake
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Một bài trong kho của khóa. */
data class Bai(val id: String, val file: String, val title: String, val ms: Long, val size: Long, val ver: Int)

/** Một dòng trong lịch: [t] là phút trong ngày, [b] là mã bài, [off]: người dùng tắt bài này trên máy của mình. */
data class Muc(val t: Int, val b: String, val off: Boolean = false)

/**
 * Một thời khóa biểu của khóa (bản 1.6b, mục AX). [id]: [Khoa.FIRST] là cái đầu tiên, "t…" do máy chủ thêm, "r…" do người dùng tự thêm trên máy này.
 * [mine]: lịch người dùng đã sửa, null là đang theo lịch mặc định [lich].
 */
data class Tkb(val id: String, val name: String, val ver: Int, val lich: List<List<Muc>>, val mine: List<List<Muc>>? = null) {
    val use: List<List<Muc>> get() = mine ?: lich
    val own: Boolean get() = id.startsWith("r")
    /** Không đặt tên thì gọi theo giờ bài đầu. */
    val title: String get() = name.ifEmpty { nameFor(Lich.first(use) ?: 9 * 60) }

    companion object {
        fun nameFor(t: Int): String = tr("Bắt đầu %s", "Starts %s").format(vn.chuongthien.app.Hours.hm(t).removePrefix("0"))
    }
}

/** Một khóa app được dùng. [tkb]: các thời khóa biểu, luôn có ít nhất một; [sel]: cái đang chọn. Mọi thứ về lịch dưới đây là của cái đang chọn. */
data class KhoaHoc(val id: String, val name: String, val days: Int, val bai: List<Bai>, val tkb: List<Tkb>, val sel: String = Khoa.FIRST) {
    val cur: Tkb get() = tkb.firstOrNull { it.id == sel } ?: tkb[0]
    val lich: List<List<Muc>> get() = cur.lich
    val mine: List<List<Muc>>? get() = cur.mine
    val use: List<List<Muc>> get() = cur.use
    fun day(i: Int): List<Muc> = use.getOrElse(i) { emptyList() }
    fun find(b: String): Bai? = bai.firstOrNull { it.id == b }
}

/**
 * Hướng dẫn thiền (bản 1.6, ban-giao/KE-HOACH-v1.6.md mục 4), dùng chung cho hai app. Mọi thứ của phần này nằm ngoài CSDL chuông và
 * ngoài [vn.chuongthien.app.data.Prefs], để không lọt vào bản sao lưu, gói gửi Bell Remote hay Lịch sử.
 */
object Khoa {
    /** Địa chỉ Worker; test đổi sang máy chủ giả. */
    @Volatile var api: String = Cloud.API + "khoa/"
    /** Đồng hồ; test đổi được. */
    @Volatile var clock: () -> Long = { System.currentTimeMillis() }

    const val OFFLINE_DAYS = 30
    /** Mã của thời khóa biểu đầu tiên, cái app 1.6a vẫn dùng. */
    const val FIRST = "0"
    const val TKB_MAX = 20
    const val FAILS = 5
    const val BLOCK_MS = 15 * 60_000L

    /** Tăng khi quyền, lịch hay bài vừa đổi, để màn đang mở đọc lại. */
    private val _tick = MutableStateFlow(0)
    val tick: StateFlow<Int> = _tick
    internal fun changed() { _tick.value++ }

    internal fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("kh", Context.MODE_PRIVATE)
    private val lock = Mutex()

    // ───────── Nhận ra máy ─────────

    /** Khóa riêng của app này trên máy này: cài lại app vẫn ra như cũ nên không mất quyền; hai app trên một máy ra hai khóa khác nhau. */
    fun key(ctx: Context): String {
        @Suppress("HardwareIds")
        val id = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        return MessageDigest.getInstance("SHA-256").digest((id + ctx.packageName).toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private const val CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    /** Mã 4 ký tự ở cuối dòng Phiên bản, tính như Worker (khoa.js, shortCode). */
    fun code(h: String): String = (0 until 4).map { CODE_CHARS[h.substring(it * 4, it * 4 + 4).toInt(16) % CODE_CHARS.length] }.joinToString("")
    fun code(ctx: Context): String = code(key(ctx))

    // ───────── Gọi Worker ─────────

    suspend fun call(ctx: Context, method: String, path: String, body: JSONObject? = null): Link.Reply =
        request(method, path, body, "Khoa " + key(ctx), device(ctx))

    internal suspend fun request(method: String, path: String, body: JSONObject?, auth: String, device: String? = null): Link.Reply = withContext(Dispatchers.IO) {
        try {
            val c = open(path, auth, device).apply {
                requestMethod = method
                if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json") }
            }
            try {
                if (body != null) c.outputStream.use { it.write(body.toString().toByteArray()) }
                val code = c.responseCode
                val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                Link.Reply(code, runCatching { JSONObject(text) }.getOrDefault(JSONObject()))
            } finally { c.disconnect() }
        } catch (e: IOException) { Link.Reply(0, JSONObject()) } catch (e: RuntimeException) { Link.Reply(0, JSONObject()) }
    }

    /**
     * Bell Remote gửi kèm danh tính điều khiển: đang là máy chủ thì Worker cho dùng mọi khóa, không phải tự cấp quyền cho mình (bản 1.6b, mục X).
     * Đọc thẳng chỗ [vn.chuongthien.app.remote.RemoteCore] lưu vì phần này dùng chung hai app.
     * App chuông cũng gửi (bản 1.6d), để máy chủ biết app này là máy chuông nào trong danh sách điều khiển từ xa.
     */
    internal fun device(ctx: Context): String? {
        if (!BuildConfig.REMOTE) return vn.chuongthien.app.tuxa.BellLink.Conf(ctx).let { if (it.id.isEmpty() || it.key.isEmpty()) null else it.id + "." + it.key }
        val s = ctx.applicationContext.dps().getSharedPreferences("remote", Context.MODE_PRIVATE)
        val id = s.getString("id", "").orEmpty()
        return if (id.isEmpty()) null else id + "." + s.getString("key", "").orEmpty()
    }

    internal fun open(path: String, auth: String, device: String? = null): HttpURLConnection =
        (URL(api.trimEnd('/') + "/" + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 60_000; setRequestProperty("Authorization", auth); if (device != null) setRequestProperty("X-Device", device)
        }

    // ───────── Trạng thái giữ trên máy ─────────

    const val NONE = "none"
    const val WAIT = "wait"
    const val ON = "on"

    fun state(ctx: Context): String = sp(ctx).getString("state", NONE) ?: NONE

    /** Được dùng vì đang là máy chủ (Bell Remote), không phải vì được cấp và kích hoạt. */
    fun chu(ctx: Context): Boolean = sp(ctx).getBoolean("chu", false)

    /** Đã được cấp và kích hoạt, hoặc là máy chủ: có mục Khóa ngắn ngày ở Cài đặt của Bell Remote. */
    fun shown(ctx: Context): Boolean = list(ctx).isNotEmpty()

    /** Đã quá [OFFLINE_DAYS] ngày không liên lạc. Lùi đồng hồ máy cũng không kéo dài được. */
    fun stale(ctx: Context): Boolean {
        val s = sp(ctx)
        val now = maxOf(clock(), s.getLong("top", 0))
        if (now > s.getLong("top", 0)) s.edit().putLong("top", now).apply()
        return now - s.getLong("okAt", 0) > OFFLINE_DAYS * 86_400_000L
    }

    fun list(ctx: Context): List<KhoaHoc> {
        if (state(ctx) != ON) return emptyList()
        return raw(ctx).map { mineOf(ctx, read(it)) }
    }

    /** Đặt bài đang tắt và thời khóa biểu đang chọn (chỉ nhớ trên máy) vào khóa vừa đọc. */
    private fun mineOf(ctx: Context, k: KhoaHoc): KhoaHoc = k.copy(sel = sp(ctx).getString("tkb-${k.id}", FIRST) ?: FIRST, tkb = k.tkb.map { t ->
        val off = offs(ctx, slot(k.id, t.id))
        if (off.isEmpty()) t else {
            val l = t.use.mapIndexed { d, day -> day.map { x -> x.copy(off = "$d:${x.b}:${x.t}" in off) } }
            if (t.mine != null) t.copy(mine = l) else t.copy(lich = l)
        }
    })

    /** Tên chỗ lưu của một thời khóa biểu; cái đầu tiên giữ tên cũ của bản 1.6a. */
    private fun slot(khoa: String, tid: String) = if (tid == FIRST) khoa else "$khoa/$tid"

    fun read(o: JSONObject): KhoaHoc {
        val first = Tkb(FIRST, o.optString("ten"), o.optInt("ver", 1), lich(o.optJSONArray("lich")), o.optJSONArray("mine")?.let { lich(it) })
        return KhoaHoc(
            o.getString("id"), o.optString("name"), o.optInt("days", 1), items(o, "bai").map { bai(it) },
            listOf(first) + items(o, "tkb").map { Tkb(it.getString("id"), it.optString("name"), it.optInt("ver", 1), lich(it.optJSONArray("lich")), it.optJSONArray("mine")?.let { m -> lich(m) }) } +
                items(o, "rieng").map { Tkb(it.getString("id"), it.optString("name"), 1, lich(it.optJSONArray("lich"))) },
        )
    }

    private fun items(o: JSONObject, name: String): List<JSONObject> = (o.optJSONArray(name) ?: JSONArray()).let { a -> List(a.length()) { a.getJSONObject(it) } }

    fun bai(x: JSONObject) = Bai(x.getString("id"), x.optString("file"), x.optString("title"), x.optLong("ms"), x.optLong("size"), x.optInt("ver", 1))

    fun lich(a: JSONArray?): List<List<Muc>> = if (a == null) emptyList() else List(a.length()) { d ->
        val l = a.getJSONArray(d)
        List(l.length()) { l.getJSONObject(it).let { x -> Muc(minute(x.getString("t")), x.getString("b")) } }
    }

    fun json(l: List<List<Muc>>): JSONArray = JSONArray(l.map { d -> JSONArray(d.sortedBy { it.t }.map { JSONObject().put("t", hhmm(it.t)).put("b", it.b) }) })

    fun hhmm(m: Int): String = "%02d:%02d".format(m / 60, m % 60)
    private fun minute(s: String): Int = s.substring(0, 2).toInt() * 60 + s.substring(3, 5).toInt()

    // ───────── Hỏi Worker ─────────

    private val EMULATOR = Regex("sdk_gphone|sdk built for|sdk_phone|robolectric|emulator", RegexOption.IGNORE_CASE)
    /** Máy ảo chạy thử không tự báo mã, để danh sách của app chủ không lẫn máy thử. */
    private val emulator = EMULATOR.containsMatchIn(android.os.Build.MODEL.orEmpty() + android.os.Build.PRODUCT.orEmpty() + android.os.Build.FINGERPRINT.orEmpty())

    /** App vừa mở: báo mã và hỏi lại quyền, cách nhau ít nhất 10 phút. */
    fun opened(ctx: Context) {
        val s = sp(ctx)
        if (emulator || clock() - s.getLong("openAt", 0) in 0..600_000) return
        s.edit().putLong("openAt", clock()).putBoolean("moGui", true).apply()
        KhoaFile.work(ctx)
    }

    /** Báo mã của app và nhận quyền hiện tại. false: không liên lạc được (giữ nguyên những gì đang có). */
    suspend fun hello(ctx: Context): Boolean = lock.withLock {
        val app = ctx.applicationContext
        pushEdits(app)
        val o = JSONObject().put("kind", if (BuildConfig.REMOTE) "remote" else "bell").put("model", Cloud.deviceName(app)).put("app", BuildConfig.VERSION_NAME)
        // Có người vừa mở app: máy đã bị xóa khỏi danh sách thì hiện lại. Tự hỏi ngầm thì không.
        val seen = sp(app).getBoolean("moGui", false)
        o.put("open", seen)
        Wake.token(app)?.let { o.put("token", it) }
        val before = state(app) == ON
        val r = call(app, "POST", "hello", o)
        if (r.ok) {
            take(app, r.json)
            sp(app).edit().apply { if (seen) remove("moGui"); putBoolean("nhan", BuildConfig.REMOTE && !chu(app) && state(app) == ON && (!before || sp(app).getBoolean("nhan", false))) }.commit()
            changed()
        }
        r.ok
    }

    /** Nhận trạng thái mới; mất quyền thì đóng phần này và xóa bài đã tải (đang phát dở thì phát hết bài). */
    private suspend fun take(app: Context, j: JSONObject) {
        val was = list(app).map { it.id }
        store(app, j)
        val now = list(app).map { it.id }.toSet()
        was.filter { it !in now }.forEach { KhoaRun.revoked(app, it) }
        withContext(Dispatchers.IO) { KhoaFile.sweep(app) }
        changed()
    }

    @Synchronized private fun store(app: Context, j: JSONObject) {
        val st = j.optString("state", NONE)
        val e = sp(app).edit().putString("state", st).putLong("okAt", clock()).putBoolean("chu", j.optBoolean("chu"))
        if (st == ON) {
            val a = j.optJSONArray("khoa") ?: JSONArray()
            // Lịch vừa sửa trên máy mà chưa gửi lên được thì giữ bản trên máy.
            val wait = sp(app).getStringSet("cho", emptySet()).orEmpty()
            val old = raw(app)
            for (i in 0 until a.length()) a.getJSONObject(i).let { x ->
                val id = x.getString("id")
                val was = old.firstOrNull { it.getString("id") == id } ?: return@let
                if (id in wait) x.put("mine", was.optJSONArray("mine") ?: JSONObject.NULL)
                for (t in items(x, "tkb")) if (slot(id, t.getString("id")) in wait)
                    items(was, "tkb").firstOrNull { it.getString("id") == t.getString("id") }?.let { t.put("mine", it.optJSONArray("mine") ?: JSONObject.NULL) }
                val keep = items(was, "rieng").filter { slot(id, it.getString("id")) in wait }
                x.put("rieng", JSONArray(items(x, "rieng").filter { slot(id, it.getString("id")) !in wait } + keep))
            }
            e.putString("khoa", a.toString())
            // Mật khẩu tự đặt mà chưa gửi lên được thì giữ bản trên máy.
            if (!j.isNull("vao")) e.putString("vao", j.getJSONObject("vao").toString()).remove("vaoGui")
            else if (!sp(app).getBoolean("vaoGui", false)) e.remove("vao")
        } else e.remove("khoa").remove("vao").remove("vaoGui")
        e.commit()
    }

    private fun raw(ctx: Context): List<JSONObject> {
        val a = runCatching { JSONArray(sp(ctx).getString("khoa", "[]")) }.getOrDefault(JSONArray())
        return List(a.length()) { a.getJSONObject(it) }
    }

    sealed interface Activate {
        data object Ok : Activate
        data class Wrong(val left: Int) : Activate
        data class Blocked(val minutes: Int) : Activate
        /** Quyền vừa bị thu lại. */
        data object Gone : Activate
        data object Net : Activate
    }

    suspend fun activate(ctx: Context, ma: String): Activate {
        val app = ctx.applicationContext
        val r = lock.withLock { call(app, "POST", "activate", JSONObject().put("ma", ma)).also { if (it.ok) take(app, it.json) } }
        return when {
            r.ok -> if (state(app) == ON) Activate.Ok else Activate.Gone
            r.code == 403 -> Activate.Wrong(r.json.optInt("left", 0))
            r.code == 429 -> Activate.Blocked(r.json.optInt("minutes", 15))
            r.code == 404 -> { sp(app).edit().putString("state", NONE).commit(); Activate.Gone }
            else -> Activate.Net
        }
    }

    /** Vừa được cho phép (Bell Remote): báo một lần khi mở app. */
    fun granted(ctx: Context): Boolean = sp(ctx).getBoolean("nhan", false) && list(ctx).isNotEmpty()
    fun grantedSeen(ctx: Context) { sp(ctx).edit().remove("nhan").apply() }

    // ───────── Cửa vào ─────────

    /** Giữ đủ lâu ở tiêu đề Cài đặt thì mở gì; null là không có gì xảy ra. */
    enum class Door { ACTIVATE, PASSWORD, IN, NET }

    suspend fun knock(ctx: Context): Door? {
        val app = ctx.applicationContext
        if (state(app) != ON || stale(app)) {
            val ok = hello(app)
            if (state(app) == NONE) return null
            if (!ok) return if (state(app) == ON) Door.NET else null
        }
        return when (state(app)) {
            WAIT -> Door.ACTIVATE
            ON -> if (list(app).isEmpty()) null else if (BuildConfig.REMOTE) Door.IN else Door.PASSWORD
            else -> null
        }
    }

    // ───────── Mật khẩu vào (App chuông) ─────────

    fun hasVao(ctx: Context): Boolean = sp(ctx).contains("vao")

    /** Không phân biệt hoa thường. */
    fun norm(pw: String): String = pw.trim().lowercase()

    /** Băm để app chủ đặt và App chuông so tại chỗ, không cần mạng. */
    fun derive(pw: String, salt: String, iter: Int): String = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(norm(pw).toCharArray(), salt.toByteArray(), iter, 256)).encoded.joinToString("") { "%02x".format(it) }

    const val VAO_MIN = 4
    const val ITER = 60_000

    fun salt(): String = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }

    /** App chuông chưa có mật khẩu vào thì người dùng tự đặt: có ngay trên máy, gửi lên khi có mạng. Máy chủ đã đặt thì dùng của máy chủ. */
    suspend fun setVao(ctx: Context, pw: String) {
        val app = ctx.applicationContext
        val v = withContext(Dispatchers.Default) { salt().let { JSONObject().put("salt", it).put("hash", derive(pw, it, ITER)).put("iter", ITER) } }
        sp(app).edit().putString("vao", v.toString()).putBoolean("vaoGui", true).putInt("vaoFails", 0).commit()
        vn.chuongthien.app.alarm.Scheduler.scope.launch { push(app) }
    }

    private suspend fun pushVao(ctx: Context) {
        val s = sp(ctx)
        if (!s.getBoolean("vaoGui", false)) return
        val v = runCatching { JSONObject(s.getString("vao", "") ?: "") }.getOrNull() ?: return
        val r = call(ctx, "PUT", "vao", JSONObject().put("vao", v))
        if (r.ok) s.edit().remove("vaoGui").commit()
        else if (r.code == 409) s.edit().remove("vaoGui").apply { r.json.optJSONObject("vao")?.let { putString("vao", it.toString()) } }.commit()
    }

    /** Số phút còn khóa vì nhập sai nhiều lần; 0 là nhập được. */
    fun vaoBlocked(ctx: Context): Int {
        val left = sp(ctx).getLong("vaoUntil", 0) - clock()
        return if (left <= 0 || left > BLOCK_MS) 0 else ((left + 59_999) / 60_000).toInt()
    }

    /** true: đúng. Sai [FAILS] lần thì khóa 15 phút, tính trên máy. */
    suspend fun checkVao(ctx: Context, pw: String): Boolean = withContext(Dispatchers.Default) {
        if (vaoBlocked(ctx) > 0) return@withContext false
        val s = sp(ctx)
        val v = runCatching { JSONObject(s.getString("vao", "") ?: "") }.getOrNull() ?: return@withContext false
        val ok = MessageDigest.isEqual(derive(pw, v.getString("salt"), v.getInt("iter")).toByteArray(), v.getString("hash").toByteArray())
        val n = if (ok) 0 else s.getInt("vaoFails", 0) + 1
        val e = s.edit()
        if (n >= FAILS) e.putInt("vaoFails", 0).putLong("vaoUntil", clock() + BLOCK_MS) else e.putInt("vaoFails", n)
        e.commit()
        ok
    }

    fun vaoLeft(ctx: Context): Int = FAILS - sp(ctx).getInt("vaoFails", 0)

    // ───────── Lịch riêng ─────────

    /** Các bài đang tắt; cùng chỗ bản 1.6a từng lưu cách phát riêng từng bài (0, 1), nay không còn dùng. */
    private const val OFF = 2
    private fun offs(ctx: Context, slot: String): Set<String> {
        val o = runCatching { JSONObject(sp(ctx).getString("m-$slot", "{}") ?: "{}") }.getOrDefault(JSONObject())
        return o.keys().asSequence().filter { o.optInt(it) == OFF }.toSet()
    }
    private fun offJson(l: List<List<Muc>>): String = JSONObject().apply { l.forEachIndexed { d, day -> day.forEach { x -> if (x.off) put("$d:${x.b}:${x.t}", OFF) } } }.toString()

    /** Lưu lịch người dùng sửa cho thời khóa biểu đang chọn của [k]: có ngay trên máy; gọi [push] để gửi lên. */
    @Synchronized fun saveMine(ctx: Context, k: KhoaHoc, l: List<List<Muc>>) {
        val t = k.cur
        val s = slot(k.id, t.id)
        val e = sp(ctx).edit().putString("m-$s", offJson(l))
        if (t.mine == null) e.putInt("v-$s", t.ver)
        e.commit()
        // Chỉ tắt, bật bài thì lịch vẫn là lịch mặc định, không có gì để gửi lên.
        if (json(l).toString() == json(t.use).toString()) { changed(); return }
        put(ctx, k.id, t.id) { if (t.own) it.put("lich", json(l)) else it.put("mine", json(l)) }
    }

    /** Bỏ mọi chỗ đã sửa của thời khóa biểu đang chọn, về lịch mặc định mới nhất. */
    @Synchronized fun resetMine(ctx: Context, k: KhoaHoc) {
        val s = slot(k.id, k.cur.id)
        sp(ctx).edit().remove("m-$s").remove("v-$s").commit()
        if (!k.cur.own) put(ctx, k.id, k.cur.id) { it.put("mine", JSONObject.NULL) }
    }

    /** Người dùng đã sửa lịch hay tắt bài nào chưa. */
    fun edited(k: KhoaHoc): Boolean = !k.cur.own && (k.mine != null || k.use.any { d -> d.any { it.off } })

    /** Lịch mặc định đã đổi từ lúc người dùng sửa lịch của mình. */
    fun newer(ctx: Context, k: KhoaHoc): Boolean = k.mine != null && sp(ctx).getInt("v-${slot(k.id, k.cur.id)}", k.cur.ver) < k.cur.ver

    // ───────── Thời khóa biểu ─────────

    fun pick(ctx: Context, k: KhoaHoc, tid: String) { sp(ctx).edit().putString("tkb-${k.id}", tid).commit(); changed() }

    /** Cái đang chọn vừa bị máy chủ xóa: về cái đầu tiên, trả true đúng một lần để báo. */
    @Synchronized fun lost(ctx: Context, k: KhoaHoc): Boolean {
        if (k.tkb.any { it.id == k.sel }) return false
        pick(ctx, k, FIRST)
        return true
    }

    /** Thêm một thời khóa biểu của riêng máy này rồi chọn luôn. */
    fun addTkb(ctx: Context, k: KhoaHoc, name: String, l: List<List<Muc>>): String {
        val id = "r" + ByteArray(4).also { java.security.SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        putTkb(ctx, k, Tkb(id, name.trim(), 1, l))
        return id
    }

    /** Ghi (thêm, đổi tên, hoàn tác xóa) một thời khóa biểu tự thêm và chọn nó. */
    @Synchronized fun putTkb(ctx: Context, k: KhoaHoc, t: Tkb) {
        sp(ctx).edit().putString("m-${slot(k.id, t.id)}", offJson(t.use)).commit()
        own(ctx, k.id, t.id) { l -> val o = JSONObject().put("id", t.id).put("name", t.name).put("lich", json(t.use)); if (l.any { it.getString("id") == t.id }) l.map { if (it.getString("id") == t.id) o else it } else l + o }
        pick(ctx, k, t.id)
    }

    @Synchronized fun dropTkb(ctx: Context, k: KhoaHoc, tid: String) {
        sp(ctx).edit().remove("m-${slot(k.id, tid)}").commit()
        own(ctx, k.id, tid) { l -> l.filter { it.getString("id") != tid } }
        pick(ctx, k, FIRST)
    }

    private fun own(ctx: Context, id: String, tid: String, op: (List<JSONObject>) -> List<JSONObject>) =
        write(ctx, slot(id, tid), raw(ctx).onEach { if (it.getString("id") == id) it.put("rieng", JSONArray(op(items(it, "rieng")))) })

    private fun put(ctx: Context, id: String, tid: String, op: (JSONObject) -> Unit) =
        write(ctx, slot(id, tid), raw(ctx).onEach { if (it.getString("id") == id) node(it, tid)?.let(op) })

    private fun node(k: JSONObject, tid: String): JSONObject? = if (tid == FIRST) k else (items(k, "tkb") + items(k, "rieng")).firstOrNull { it.getString("id") == tid }

    /** Ghi lại các khóa và nhớ [slot] còn chờ gửi lên. */
    private fun write(ctx: Context, slot: String, a: List<JSONObject>) {
        sp(ctx).edit().putString("khoa", JSONArray(a).toString()).putStringSet("cho", sp(ctx).getStringSet("cho", emptySet()).orEmpty() + slot).commit()
        changed()
    }

    suspend fun push(ctx: Context) = lock.withLock { pushEdits(ctx.applicationContext) }

    /** Phần phải gửi của [slot]; null là đã đặt về mặc định hay đã xóa. */
    private fun mine(ctx: Context, slot: String): JSONObject? {
        val id = slot.substringBefore('/'); val tid = slot.substringAfter('/', FIRST)
        val o = raw(ctx).firstOrNull { it.getString("id") == id }?.let { node(it, tid) } ?: return null
        if (tid.startsWith("r")) return JSONObject().put("name", o.optString("name")).put("lich", o.optJSONArray("lich"))
        return o.optJSONArray("mine")?.let { JSONObject().put("lich", it) }
    }

    private suspend fun pushEdits(ctx: Context) {
        pushVao(ctx)
        for (slot in sp(ctx).getStringSet("cho", emptySet()).orEmpty()) {
            val m = mine(ctx, slot)
            val r = if (m != null) call(ctx, "PUT", "lich/$slot", m) else call(ctx, "DELETE", "lich/$slot")
            if (r.ok || r.code in listOf(400, 404, 409)) sent(ctx, slot, m?.toString())
        }
    }

    /** Đã gửi xong; nếu trong lúc gửi người dùng lại sửa tiếp thì còn phải gửi lần nữa. */
    @Synchronized private fun sent(ctx: Context, slot: String, what: String?) {
        if (mine(ctx, slot)?.toString() != what) return
        sp(ctx).edit().putStringSet("cho", sp(ctx).getStringSet("cho", emptySet()).orEmpty() - slot).commit()
    }

    /** Nền tối của màn Hướng dẫn thiền; null là theo app. */
    fun dark(ctx: Context): Boolean? = sp(ctx).let { if (it.contains("dark")) it.getBoolean("dark", false) else null }
    fun setDark(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("dark", v).apply()
}
