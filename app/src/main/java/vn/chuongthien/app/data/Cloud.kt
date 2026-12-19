package vn.chuongthien.app.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.tr
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.coroutineContext

/**
 * Sao lưu trên cloud của Quản trị (bản 1.3, việc 14; Q5 và Q11 anh chốt).
 * - Đẩy lên: từng bài nhạc tự thêm chưa có trên cloud đẩy trước vào audio/own/<sha256>.<đuôi>, file .zip (như Xuất sao lưu
 *   nhưng không kèm nhạc) đẩy sau cùng. Cloud giữ 7 bản mới nhất.
 * - Lấy về: chọn 1 trong 7 bản; app tự sao lưu máy trước, rồi cài (giữ cài đặt riêng của máy); nhạc chưa có thì tải sau.
 * Đi qua Worker "vipassana-bell-api" (mã trong cloudflare/worker/). Khóa đẩy lên đóng vào app lúc dựng (secret
 * DEFAULT_PROGRAM_UPLOAD_KEY); Worker chỉ giữ mã băm của khóa.
 */
object Cloud {
    const val API = "https://api.nguyenanhviet.ap.vn/v1/"

    /** Địa chỉ Worker và khóa; test đổi sang máy chủ giả. */
    @Volatile var api: String = API
    @Volatile var key: String = unmask(BuildConfig.CLOUD_UPLOAD_MASKED)

    /** Mở khóa đã che lúc dựng (xem cloudKeyMasked trong app/build.gradle.kts). */
    internal fun unmask(masked: String): String {
        val parts = masked.split(":")
        if (parts.size != 2) return ""
        return runCatching {
            val m = android.util.Base64.decode(parts[0], android.util.Base64.DEFAULT)
            val d = android.util.Base64.decode(parts[1], android.util.Base64.DEFAULT)
            String(ByteArray(d.size) { (d[it].toInt() xor m[it % m.size].toInt()).toByte() }, Charsets.UTF_8)
        }.getOrDefault("")
    }

    /** Worker nhận tối đa 95 MB mỗi bài (giới hạn 100 MB mỗi lần gửi của Cloudflare). */
    const val MAX_OWN = 95L * 1024 * 1024
    private val EXT = setOf("mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac", "amr", "3gp", "mp4", "wma", "webm", "mid", "midi")

    fun hasKey() = key.isNotBlank()

    class Failure(message: String) : Exception(message)

    data class Version(
        val id: String, val at: Long, val device: String, val app: String, val size: Long,
        val programs: Int, val bells: Int, val runs: Int, val own: Int,
    )

    private fun version(o: JSONObject) = Version(
        o.optString("id"), o.optLong("at"), o.optString("device"), o.optString("app"), o.optLong("size"),
        o.optInt("programs"), o.optInt("bells"), o.optInt("runs"), o.optInt("own"),
    )

    /** Tên máy hiện trong danh sách bản trên cloud. */
    fun deviceName(ctx: Context): String =
        runCatching { Settings.Global.getString(ctx.contentResolver, Settings.Global.DEVICE_NAME) }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: listOf(Build.MANUFACTURER, Build.MODEL).filter { !it.isNullOrBlank() }.joinToString(" ").ifBlank { "Android" }

    private fun open(path: String, method: String = "GET"): HttpURLConnection =
        (URL(api.trimEnd('/') + "/" + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 60_000
            if (method != "GET") setRequestProperty("Authorization", "Bearer $key")
        }

    private fun HttpURLConnection.text(): String =
        (if (responseCode in 200..299) inputStream else errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()

    /** Lời báo của Worker (trường "error") hoặc lời chung. */
    private fun HttpURLConnection.fail(): Failure {
        val msg = runCatching { JSONObject(text()).optString("error") }.getOrNull().orEmpty()
        return Failure(when (responseCode) {
            401 -> tr("Mã truy cập cloud của bản app này không đúng. Cài bản app mới nhất rồi thử lại.", "This app build has a wrong cloud key. Install the latest app and try again.")
            else -> msg.ifBlank { tr("Cloud báo lỗi %d.", "Cloud error %d.").format(responseCode) }
        })
    }

    private fun net(e: IOException) = Failure(tr("Không kết nối được cloud. Kiểm tra mạng rồi thử lại.", "Could not reach the cloud. Check the connection and try again."))

    /** Danh sách bản trên cloud, mới nhất trước. */
    suspend fun list(): List<Version> = withContext(Dispatchers.IO) {
        try {
            val c = open("backups")
            try {
                if (c.responseCode != 200) throw c.fail()
                val arr = JSONObject(c.text()).optJSONArray("items") ?: return@withContext emptyList()
                List(arr.length()) { version(arr.getJSONObject(it)) }
            } finally { c.disconnect() }
        } catch (e: IOException) { throw net(e) }
    }

    /** Một bài nhạc tự thêm sẽ đẩy: dòng nhạc, file, đường dẫn trên cloud. */
    data class OwnFile(val row: Ringtone, val file: File, val key: String)

    /** Trạng thái lúc đẩy: đang đẩy bài thứ [index]/[count] tên [name], [done]/[total] byte; [index] = 0 là đang đẩy file sao lưu. */
    data class Push(val index: Int, val count: Int, val name: String, val done: Long, val total: Long) {
        val percent get() = if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else 0
    }

    /** Tóm tắt để hỏi trước khi đẩy. */
    data class Summary(val programs: Int, val bells: Int, val runs: Int, val own: Int)

    suspend fun summary(ctx: Context): Summary = withContext(Dispatchers.IO) {
        val db = AppDb.get(ctx)
        Summary(
            db.programs().all().count { it.runOf == null && it.forDay == null }, db.bells().all().size, db.runs().all().size,
            db.ringtones().all().count { Library.isOwn(it) },
        )
    }

    /** Nhạc tự thêm có file trên máy, kèm đường dẫn cloud theo mã băm. Bài quá lớn hoặc đuôi lạ thì báo trước, không đẩy gì. */
    suspend fun ownFiles(ctx: Context): List<OwnFile> = withContext(Dispatchers.IO) {
        AppDb.get(ctx).ringtones().all().filter { Library.isOwn(it) }.mapNotNull { r ->
            val f = BellOps.musicFile(ctx, r)?.takeIf { it.isFile } ?: return@mapNotNull null
            if (f.length() > MAX_OWN) throw Failure(tr("Bài \"%s\" có dung lượng %s, quá 95 MB nên không tải lên được. Thay bằng file nhỏ hơn rồi thử lại.",
                "\"%s\" is %s, over 95 MB, so it cannot be uploaded. Replace it with a smaller file and try again.").format(r.label, Library.size(f.length())))
            val ext = f.name.substringAfterLast('.', "").lowercase().takeIf { it in EXT } ?: "mp3"
            OwnFile(r, f, Library.OWN_PREFIX + Library.sha256(f) + "." + ext)
        }
    }

    /** Đẩy bản sao lưu lên cloud. Bài đã có trên cloud thì bỏ qua (mất mạng giữa chừng thì lần sau đẩy tiếp). */
    suspend fun push(ctx: Context, progress: (Push) -> Unit = {}): Version = withContext(Dispatchers.IO) {
        if (!hasKey()) throw Failure(tr("Bản app này chưa có mã truy cập cloud nên không tải lên được.", "This app build has no cloud key, so it cannot upload."))
        try {
            val own = ownFiles(ctx)
            val missing = own.distinctBy { it.key }.filter { !exists(it.key) }
            missing.forEachIndexed { i, o ->
                coroutineContext.ensureActive()
                upload(o, i + 1, missing.size, progress)
            }
            val out = ByteArrayOutputStream()
            val keys = own.associate { it.row.id to it.key } +
                AppDb.get(ctx).ringtones().all().filter { it.remoteKey?.startsWith(Library.OWN_PREFIX) == true && BellOps.musicFile(ctx, it)?.isFile != true }
                    .associate { it.id to it.remoteKey!! }
            Backup.write(ctx, out, keys)
            val bytes = out.toByteArray()
            progress(Push(0, missing.size, "", 0, bytes.size.toLong()))
            val c = open("backups", "PUT")
            try {
                c.doOutput = true
                c.setFixedLengthStreamingMode(bytes.size)
                c.setRequestProperty("Content-Type", "application/zip")
                c.setRequestProperty("X-Device", URLEncoder.encode(deviceName(ctx), "UTF-8").replace("+", "%20"))
                c.outputStream.use { it.write(bytes) }
                if (c.responseCode != 200) throw c.fail()
                val v = version(JSONObject(c.text()).getJSONObject("item"))
                progress(Push(0, missing.size, "", bytes.size.toLong(), bytes.size.toLong()))
                Prefs(ctx).cloudLastPush = v.at
                Prefs(ctx).cloudLastDevice = v.device
                v
            } finally { c.disconnect() }
        } catch (e: IOException) { throw net(e) }
    }

    /**
     * Bản 1.4 (nhạc từ xa): Bell Remote tải các bài tự thêm của máy đang chọn lên cloud (chỗ của nhạc tự thêm, theo mã băm)
     * trước khi gửi gói, rồi đổi dòng nhạc sang khóa cloud và tên file như máy chuông sẽ tải về (để tải xong gói không "khác").
     * Máy chuông thấy bài có khóa mà chưa có file thì tự tải (MissingSounds); trong lúc chờ đánh "1 tiếng chuông".
     * Trả số bài đã tải lên. Bài đã có trên cloud thì bỏ qua.
     */
    suspend fun pushOwnForRemote(ctx: Context, progress: (Push) -> Unit = {}): Int = withContext(Dispatchers.IO) {
        val todo = ownFiles(ctx).filter { it.row.remoteKey != it.key || it.row.uri != "file:" + Library.fileName(it.key) }
        if (todo.isEmpty()) return@withContext 0
        if (!hasKey()) throw Failure(tr("Bản app này chưa có mã truy cập cloud nên không tải nhạc lên được.", "This app build has no cloud key, so it cannot upload sounds."))
        var sent = 0
        try {
            val missing = todo.distinctBy { it.key }.filter { !exists(it.key) }
            missing.forEachIndexed { i, o -> coroutineContext.ensureActive(); upload(o, i + 1, missing.size, progress); sent++ }
        } catch (e: IOException) { throw net(e) }
        val dao = AppDb.get(ctx).ringtones()
        for (o in todo) {
            val dest = Library.file(ctx, o.key)
            if (dest.absolutePath != o.file.absolutePath && !dest.isFile) o.file.copyTo(dest)
            dao.update(o.row.copy(uri = "file:" + dest.name, remoteKey = o.key))
        }
        sent
    }

    private fun exists(key: String): Boolean {
        val c = open("own/" + key.removePrefix(Library.OWN_PREFIX))
        try {
            return when (c.responseCode) {
                200 -> true
                404 -> false
                else -> throw c.fail()
            }
        } finally { c.disconnect() }
    }

    private suspend fun upload(o: OwnFile, index: Int, count: Int, progress: (Push) -> Unit) {
        val total = o.file.length()
        val c = open("own/" + o.key.removePrefix(Library.OWN_PREFIX), "PUT")
        try {
            c.doOutput = true
            c.setFixedLengthStreamingMode(total)
            c.setRequestProperty("Content-Type", "application/octet-stream")
            var done = 0L
            progress(Push(index, count, o.row.label, 0, total))
            o.file.inputStream().use { input ->
                c.outputStream.use { out ->
                    val buf = ByteArray(64 * 1024)
                    var shown = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (done - shown >= 256 * 1024) { shown = done; progress(Push(index, count, o.row.label, done, total)) }
                    }
                }
            }
            if (c.responseCode != 200) throw c.fail()
            progress(Push(index, count, o.row.label, total, total))
        } finally { c.disconnect() }
    }

    // ───────── Đẩy chạy nền: rời màn Quản trị vẫn đẩy tiếp (khi app còn chạy) ─────────

    sealed interface PushState {
        data class Running(val p: Push) : PushState
        data class Done(val v: Version) : PushState
        data class Error(val message: String) : PushState
    }

    private val _pushState = MutableStateFlow<PushState?>(null)
    val pushState: StateFlow<PushState?> = _pushState
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var pushJob: Job? = null

    fun startPush(ctx: Context) {
        if (pushJob?.isActive == true) return
        val app = ctx.applicationContext
        _pushState.value = PushState.Running(Push(0, 0, "", 0, 0))
        pushJob = scope.launch {
            try {
                val v = push(app) { _pushState.value = PushState.Running(it) }
                _pushState.value = PushState.Done(v)
            } catch (e: kotlinx.coroutines.CancellationException) {
                _pushState.value = null
                throw e
            } catch (e: Exception) {
                _pushState.value = PushState.Error((e as? Failure)?.message ?: tr("Không tải lên được: %s", "Upload failed: %s").format(e.message ?: e.javaClass.simpleName))
            }
        }
    }

    fun cancelPush() {
        pushJob?.cancel()
        _pushState.value = null
    }

    fun clearPush() {
        if (pushJob?.isActive != true) _pushState.value = null
    }

    /** Kết quả cài: bản dữ liệu cũ app đã giữ trước khi cài và các bài nhạc còn thiếu file. */
    data class Installed(val kept: File, val missing: List<Ringtone>)

    /**
     * Tải bản [v] về và cài (Q5): giữ cài đặt riêng của máy; bài nhạc chưa có thì để tải sau.
     * Trước khi cài, app luôn giữ một bản dữ liệu đang có trong bộ nhớ riêng (rà soát 17/12/2026, mục 2): không giữ được thì
     * không cài, dữ liệu trên máy để nguyên.
     */
    suspend fun install(ctx: Context, v: Version): Installed = withContext(Dispatchers.IO) {
        val tmp = File(ctx.cacheDir, "cloud-" + v.id + ".zip")
        try {
            val c = open("backups/" + v.id)
            try {
                if (c.responseCode != 200) throw c.fail()
                c.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            } finally { c.disconnect() }
        } catch (e: IOException) {
            tmp.delete()
            throw net(e)
        }
        try {
            val kept = try { Backup.keepBeforeCloud(ctx) } catch (e: Exception) {
                throw Failure(tr("Không lưu được bản dữ liệu đang có nên chưa cài. Dữ liệu trên máy giữ nguyên. Lỗi: %s",
                    "Could not save the current data, so nothing was installed. The data on this phone is unchanged. Error: %s")
                    .format(e.message ?: e.javaClass.simpleName))
            }
            // Có thư mục tự sao lưu thì lưu thêm một bản vào đó như trước; lỗi ở đây không chặn việc cài (đã có bản trong app).
            if (Prefs(ctx).backupTreeUri.isNotEmpty()) Backup.auto(ctx)
            Backup.importFrom(ctx, Uri.fromFile(tmp), cloud = true)
            Installed(kept, Library.missingUsed(ctx))
        } finally {
            tmp.delete()
        }
    }
}
