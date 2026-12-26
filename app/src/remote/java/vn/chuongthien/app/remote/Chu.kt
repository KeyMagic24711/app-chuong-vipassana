package vn.chuongthien.app.remote

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.khoa.Bai
import vn.chuongthien.app.khoa.Khoa
import vn.chuongthien.app.khoa.KhoaHoc
import vn.chuongthien.app.khoa.Muc
import vn.chuongthien.app.khoa.Tkb
import vn.chuongthien.app.tr
import vn.chuongthien.app.tuxa.Link
import java.text.Normalizer

/** App chủ (bản 1.6, Bước 8): quyền dùng hướng dẫn thiền của từng app và soạn các khóa. Chỉ máy đang giữ quyền chủ gọi được. */
object Chu {
    data class AppRow(
        val id: String, val code: String, val bell: Boolean, val model: String, val name: String, val ver: String, val seen: Long, val active: Boolean,
        val khoa: List<String>, val vao: Boolean, val blocked: Boolean,
        /** Mật khẩu vào do họ tự đặt. */
        val tu: Boolean = false,
        /** Mã dùng để đổi tên, xóa, lấy lại. [id] trống: app chuông cũ chưa báo mã, chưa cho phép được. */
        val key: String = id,
        /** Máy này ở phần điều khiển từ xa; null: app chuông cần cập nhật. */
        val link: String? = null,
        /** Đang bật điều khiển từ xa. */
        val on: Boolean = false,
        val sao: Boolean = false,
        /** Lúc cài, hay lúc hiện lại sau khi bị xóa. */
        val since: Long = 0,
        /** Các khóa từng được dùng trước khi bị xóa. */
        val cu: List<String> = emptyList(),
        /** Lúc xóa, với máy trong Máy đã xóa. */
        val at: Long = 0,
    ) {
        /** Tên bạn đặt, chưa đặt thì loại máy, không có nữa thì mã. */
        val label get() = name.ifEmpty { model.ifEmpty { code.ifEmpty { tr("Máy chuông", "Bell phone") } } }
        /** Mới cài và chưa làm gì với nó. */
        fun isNew(now: Long) = khoa.isEmpty() && !sao && since > now - 7 * 86_400_000L
    }

    data class All(val apps: List<AppRow>, val gone: List<AppRow>, val keepDays: Int, val now: Long = System.currentTimeMillis())

    private suspend fun call(ctx: Context, method: String, path: String, body: JSONObject? = null): Link.Reply {
        val c = RemoteCore.ensure(ctx) ?: return Link.Reply(0, JSONObject())
        return Khoa.request(method, "chu/$path", body, c.auth)
    }

    /** Mật khẩu vào: Worker chỉ giữ dạng băm, nên bản đọc được nằm riêng ở điện thoại này để xem lại. */
    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("chu", Context.MODE_PRIVATE)
    fun vao(ctx: Context, id: String): String = sp(ctx).getString("vao-$id", "") ?: ""

    suspend fun apps(ctx: Context): List<AppRow>? = all(ctx)?.apps

    suspend fun all(ctx: Context): All? {
        val apps = ArrayList<AppRow>(); val gone = ArrayList<AppRow>(); var keep = 30; var now = System.currentTimeMillis(); var from = 0
        while (true) {
            val r = call(ctx, "GET", "may?from=$from")
            if (!r.ok) return null
            apps += rows(r.json.optJSONArray("items")); gone += rows(r.json.optJSONArray("gone"))
            keep = r.json.optInt("goneDays", 30); now = r.json.optLong("now", now)
            val next = r.json.optInt("next", 0)
            if (next <= from) return All(apps, gone.sortedByDescending { it.at }, keep, now)
            from = next
        }
    }

    private fun strings(k: JSONArray?) = if (k == null) emptyList() else List(k.length()) { k.getString(it) }

    private fun rows(a: JSONArray?): List<AppRow> = if (a == null) emptyList() else List(a.length()) { i ->
        val o = a.getJSONObject(i)
        AppRow(if (o.isNull("id")) "" else o.getString("id"), o.optString("code"), o.optString("kind") == "bell", o.optString("model"), o.optString("name"), o.optString("app"),
            if (o.isNull("seen")) 0L else o.optLong("seen"), o.optBoolean("active"), strings(o.optJSONArray("khoa")), o.optBoolean("vao"), o.optBoolean("blocked"), o.optBoolean("tu"),
            o.getString("key"), if (o.isNull("bell")) null else o.optString("bell").ifEmpty { null }, o.optBoolean("on"), o.optBoolean("sao"), o.optLong("since"), strings(o.optJSONArray("cu")), o.optLong("at"))
    }

    suspend fun courses(ctx: Context): List<KhoaHoc>? {
        val r = call(ctx, "GET", "khoa")
        if (!r.ok) return null
        val a = r.json.optJSONArray("items") ?: JSONArray()
        return List(a.length()) { Khoa.read(a.getJSONObject(it)) }
    }

    suspend fun rename(ctx: Context, key: String, name: String): Boolean = call(ctx, "PATCH", "may/$key", JSONObject().put("name", name.trim())).ok

    /** Cho hoặc thu các khóa; cho là dùng được ngay. */
    suspend fun grant(ctx: Context, id: String, khoa: List<String>): Boolean = call(ctx, "PUT", "app/$id/quyen", JSONObject().put("khoa", JSONArray(khoa))).ok

    /** Xóa tạm: ra khỏi mọi danh sách và mất quyền ngay; tên, dấu sao, mật khẩu và lịch riêng còn giữ để [restore]. */
    suspend fun remove(ctx: Context, a: AppRow): Boolean {
        val ok = call(ctx, "DELETE", "may/${a.key}").ok
        if (ok && a.link != null) withContext(Dispatchers.IO) { runCatching { Store.forget(ctx, a.link) } }
        return ok
    }
    suspend fun restore(ctx: Context, key: String): Boolean = call(ctx, "POST", "may/$key/lai").ok
    suspend fun wipe(ctx: Context, key: String): Boolean = call(ctx, "DELETE", "may/$key/han").ok.also { if (it) sp(ctx).edit().remove("ma-$key").remove("vao-$key").apply() }

    /** Nhóm máy trong Chọn máy để cho phép đang mở hay gọn; null là chưa bấm lần nào. */
    fun fold(ctx: Context, bell: Boolean): Boolean? = sp(ctx).let { if (it.contains("nhom-$bell")) it.getBoolean("nhom-$bell", true) else null }
    fun setFold(ctx: Context, bell: Boolean, open: Boolean) = sp(ctx).edit().putBoolean("nhom-$bell", open).apply()

    /** Mật khẩu vào của app chuông: gửi dạng băm. */
    suspend fun setVao(ctx: Context, id: String, pw: String): Boolean {
        val salt = Khoa.salt()
        val hash = withContext(Dispatchers.Default) { Khoa.derive(pw, salt, Khoa.ITER) }
        val ok = call(ctx, "PUT", "app/$id/vao", JSONObject().put("vao", JSONObject().put("salt", salt).put("hash", hash).put("iter", Khoa.ITER))).ok
        if (ok) sp(ctx).edit().putString("vao-$id", pw.trim()).apply()
        return ok
    }

    suspend fun create(ctx: Context, name: String): KhoaHoc? = call(ctx, "POST", "khoa", JSONObject().put("name", name).put("days", 1)).takeIf { it.ok }?.let { Khoa.read(it.json) }

    suspend fun save(ctx: Context, id: String, name: String, days: Int, lich: List<List<Muc>>): KhoaHoc? =
        call(ctx, "PUT", "khoa/$id", JSONObject().put("name", name.trim()).put("days", days).put("lich", Khoa.json(lich))).takeIf { it.ok }?.let { Khoa.read(it.json) }

    // Thời khóa biểu: mỗi việc trả về cả khóa sau khi đổi; null là không liên lạc được hay Worker từ chối.
    suspend fun addTkb(ctx: Context, k: String, name: String, lich: List<List<Muc>>): KhoaHoc? =
        call(ctx, "POST", "khoa/$k/tkb", JSONObject().put("name", name.trim()).put("lich", Khoa.json(lich))).takeIf { it.ok }?.let { Khoa.read(it.json) }
    suspend fun saveTkb(ctx: Context, k: String, t: Tkb): KhoaHoc? =
        call(ctx, "PUT", "khoa/$k/tkb/${t.id}", JSONObject().put("name", t.name.trim()).put("lich", Khoa.json(t.lich))).takeIf { it.ok }?.let { Khoa.read(it.json) }
    suspend fun dropTkb(ctx: Context, k: String, id: String): KhoaHoc? = call(ctx, "DELETE", "khoa/$k/tkb/$id").takeIf { it.ok }?.let { Khoa.read(it.json) }

    suspend fun delete(ctx: Context, id: String): Boolean = call(ctx, "DELETE", "khoa/$id").ok
    suspend fun renameTrack(ctx: Context, id: String, title: String): Boolean = call(ctx, "PATCH", "bai/$id", JSONObject().put("title", title.trim())).ok
    suspend fun deleteTrack(ctx: Context, id: String): Boolean = call(ctx, "DELETE", "bai/$id").ok

    // ───────── Đưa file nhạc lên kho riêng ─────────

    data class Picked(val uri: Uri, val file: String, val title: String, val ms: Long, val size: Long)

    private val EXT = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac")
    const val MAX = 95L * 1024 * 1024

    /** Tên file Worker nhận: bỏ dấu tiếng Việt và ký tự lạ. */
    fun safeName(s: String): String? {
        val ext = s.substringAfterLast('.', "").lowercase()
        if (ext !in EXT) return null
        val base = Normalizer.normalize(s.substringBeforeLast('.').replace('đ', 'd').replace('Đ', 'D'), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^A-Za-z0-9 _().-]+"), "_").trimStart { !it.isLetterOrDigit() }.take(100).trim()
        return base.ifEmpty { "bai" } + "." + ext
    }

    suspend fun read(ctx: Context, uri: Uri): Picked? = withContext(Dispatchers.IO) {
        try {
            var name = ""; var size = 0L
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) { name = c.getString(0).orEmpty(); size = if (c.isNull(1)) 0 else c.getLong(1) }
            }
            val file = safeName(name) ?: return@withContext null
            if (size <= 0) size = ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0
            val r = MediaMetadataRetriever()
            val ms = try { r.setDataSource(ctx, uri); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0 } finally { r.release() }
            if (size <= 0 || ms <= 0) null else Picked(uri, file, name.substringBeforeLast('.'), ms, size)
        } catch (e: Exception) { null }
    }

    suspend fun upload(ctx: Context, khoa: String, p: Picked, title: String, onPct: (Int) -> Unit): Bai? {
        val auth = RemoteCore.ensure(ctx)?.auth ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val c = Khoa.open("chu/khoa/$khoa/bai/${Uri.encode(p.file)}?title=${Uri.encode(title)}&ms=${p.ms}", auth).apply {
                    requestMethod = "PUT"; doOutput = true; setFixedLengthStreamingMode(p.size); setRequestProperty("Content-Type", "application/octet-stream")
                }
                try {
                    ctx.contentResolver.openInputStream(p.uri)!!.use { i ->
                        c.outputStream.use { o ->
                            val b = ByteArray(64 * 1024); var at = 0L; var last = -1
                            while (true) {
                                val n = i.read(b); if (n < 0) break
                                o.write(b, 0, n); at += n
                                val pct = (at * 100 / p.size).toInt(); if (pct != last) { last = pct; onPct(pct) }
                            }
                        }
                    }
                    if (c.responseCode in 200..299) Khoa.bai(JSONObject(c.inputStream.bufferedReader().readText())) else null
                } finally { c.disconnect() }
            } catch (e: Exception) { null }
        }
    }

    /** Tên file ghi sẵn chỗ: `D01_0900_…` là ngày 1 lúc 09:00. */
    fun placeOf(file: String): Pair<Int, Int>? {
        val m = Regex("^D(\\d{2})_([01]\\d|2[0-3])([0-5]\\d)_").find(file) ?: return null
        val d = m.groupValues[1].toInt()
        return if (d in 1..60) d - 1 to m.groupValues[2].toInt() * 60 + m.groupValues[3].toInt() else null
    }
}
