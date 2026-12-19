package vn.chuongthien.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.tr
import java.io.File
import java.io.IOException

/**
 * Tự cập nhật ứng dụng (bản 1.3, việc 15; Q7, Q8, Q10, mockup M5).
 * Workflow "Dựng APK" đưa APK và latest.json lên R2 qua Worker: bản chính thức vào apk/, bản thử (tên có "-thu") vào apk/test/.
 * App đọc latest.json công khai (link chính, rồi link dự phòng như kho âm thanh), mỗi ngày một lần và khi bấm Kiểm tra lại.
 * Không bao giờ tự tải: có bản mới thì hiện ở Cài đặt; người dùng bấm Tải và cài. Tải xong kiểm cỡ file và SHA-256
 * rồi mở màn cài của Android (Android chỉ cho cài đè khi cùng khóa ký nên dữ liệu giữ nguyên).
 */
object Updater {
    data class Info(val versionCode: Int, val versionName: String, val file: String, val sha256: String, val size: Long, val notes: String)

    /** Bản đang chạy; test đổi được. */
    @Volatile var currentCode: Int = BuildConfig.VERSION_CODE
    @Volatile var currentName: String = BuildConfig.VERSION_NAME

    /**
     * Bản thử chỉ nhận bản thử, bản chính thức chỉ nhận bản chính thức (Q8).
     * Bản 1.4: Bell Remote ([remote]) có kênh riêng apk/remote/ và apk/remote/test/, không bao giờ thấy APK của app chuông.
     */
    fun channel(versionName: String = currentName, remote: Boolean = BuildConfig.REMOTE): String {
        val base = if (remote) "apk/remote/" else "apk/"
        return if (versionName.contains("-thu")) base + "test/" else base
    }

    private val FILE = Regex("^VipassanaBell-[0-9A-Za-z.\\-]{1,40}\\.apk$")
    private val REMOTE_FILE = Regex("^BellRemote-[0-9A-Za-z.\\-]{1,40}\\.apk$")
    private fun fileOk(name: String, remote: Boolean = BuildConfig.REMOTE) = (if (remote) REMOTE_FILE else FILE).matches(name)

    fun parse(json: String): Info? = runCatching {
        val o = JSONObject(json)
        val i = Info(o.getInt("versionCode"), o.getString("versionName"), o.getString("file"), o.getString("sha256").lowercase(),
            o.getLong("size"), o.optString("notes"))
        i.takeIf { fileOk(it.file) && it.sha256.matches(Regex("^[0-9a-f]{64}$")) && it.size > 0 }
    }.getOrNull()

    class Failure(message: String) : Exception(message)

    /** Bản mới đã biết (lưu từ lần kiểm trước), null nếu đang dùng bản mới nhất. */
    fun saved(ctx: Context): Info? = parse(Prefs(ctx).updateJson)?.takeIf { it.versionCode > currentCode }

    private val _available = MutableStateFlow<Info?>(null)
    val available: StateFlow<Info?> = _available

    fun load(ctx: Context) {
        _available.value = saved(ctx)
    }

    /** Hỏi máy chủ có bản mới không. Trả bản mới hoặc null; lỗi mạng thì ném Failure. */
    suspend fun check(ctx: Context): Info? = withContext(Dispatchers.IO) {
        var text: String? = null
        for (b in Library.bases) {
            text = runCatching {
                val c = (java.net.URL(Library.url(b, channel() + "latest.json")).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    useCaches = false
                }
                try {
                    if (c.responseCode == 404) "" else if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
                    else c.inputStream.bufferedReader().use { it.readText() }
                } finally { c.disconnect() }
            }.getOrNull()
            if (text != null) break
        }
        if (text == null) throw Failure(tr("Không kiểm tra được. Kiểm tra mạng rồi thử lại.", "Could not check. Check the connection and try again."))
        val p = Prefs(ctx)
        p.updateCheckedAt = System.currentTimeMillis()
        val info = parse(text)?.takeIf { it.versionCode > currentCode }
        p.updateJson = if (info != null) text else ""
        _available.value = info
        info
    }

    /** Kiểm mỗi ngày một lần (gọi khi mở app). Lỗi mạng thì bỏ qua, lần sau kiểm lại. */
    suspend fun checkDaily(ctx: Context) {
        load(ctx)
        // Bản debug (Kiểm thử, test) không hỏi máy chủ thật.
        if (BuildConfig.DEBUG) return
        if (System.currentTimeMillis() - Prefs(ctx).updateCheckedAt < 20L * 3600_000) return
        runCatching { check(ctx) }
    }

    private fun dir(ctx: Context) = File(ctx.filesDir, "update").apply { mkdirs() }
    fun apkFile(ctx: Context, info: Info) = File(dir(ctx), info.file)

    /** Xóa file cập nhật cũ (bản đã cài hoặc không còn là bản mới nhất). */
    fun cleanup(ctx: Context, keep: Info? = saved(ctx)) {
        dir(ctx).listFiles()?.forEach { f -> if (keep == null || !f.name.startsWith(keep.file)) f.delete() }
    }

    /** Tải APK của [info] (tải tiếp từ chỗ dở), kiểm đủ cỡ và đúng SHA-256. */
    suspend fun download(ctx: Context, info: Info, progress: (Long, Long) -> Unit = { _, _ -> }): File = withContext(Dispatchers.IO) {
        val dest = apkFile(ctx, info)
        if (dest.isFile && dest.length() == info.size && Library.sha256(dest) == info.sha256) return@withContext dest
        val part = File(dest.parentFile, dest.name + ".part")
        if (part.length() > info.size) part.delete()
        val free = dest.parentFile?.usableSpace ?: Long.MAX_VALUE
        if (free < info.size - part.length() + 20L * 1024 * 1024)
            throw Failure(tr("Máy không đủ chỗ trống để tải bản mới (cần khoảng %s).", "Not enough free space for the update (about %s needed).").format(Library.size(info.size)))
        var ok = false
        for (b in Library.bases) {
            try {
                Library.fetchTo(Library.url(b, channel() + info.file), part) { d, _ -> progress(d, info.size) }
                ok = true
                break
            } catch (e: IOException) {
                // thử link sau
            }
        }
        if (!ok) throw Failure(tr("Không tải được. Kiểm tra mạng rồi thử lại.", "Could not download. Check the connection and try again."))
        if (part.length() != info.size || Library.sha256(part) != info.sha256) {
            part.delete()
            throw Failure(tr("File tải về không đúng (sai mã kiểm tra), đã bỏ. Thử tải lại.", "The downloaded file did not match its checksum and was discarded. Try again."))
        }
        dest.delete()
        if (!part.renameTo(dest)) throw Failure(tr("Không lưu được file.", "Could not save the file."))
        dest
    }

    /** Android cho app này cài bản cập nhật chưa ("Cho phép từ nguồn này"). */
    fun canInstall(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

    /** Mở đúng chỗ bật "Cho phép từ nguồn này" của app. */
    fun permissionIntent(ctx: Context) =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Mở màn cài của Android cho file đã tải. */
    fun installIntent(ctx: Context, f: File): Intent {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".update", f)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // ───────── Tải chạy nền ─────────

    sealed interface State {
        data class Running(val done: Long, val total: Long) : State {
            val percent get() = if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else 0
        }
        /** Đã tải xong. [autoOpen]: màn cài của Android chưa tự mở lần nào cho file này (chỉ tự mở một lần, rà soát 17/12/2026 mức 3). */
        data class Ready(val file: File, val autoOpen: Boolean = true) : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State?>(null)
    val state: StateFlow<State?> = _state
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var job: Job? = null

    fun start(ctx: Context, info: Info) {
        if (job?.isActive == true) return
        val app = ctx.applicationContext
        _state.value = State.Running(0, info.size)
        job = scope.launch {
            try {
                val f = download(app, info) { d, t -> _state.value = State.Running(d, t) }
                _state.value = State.Ready(f)
            } catch (e: kotlinx.coroutines.CancellationException) {
                _state.value = null
                throw e
            } catch (e: Exception) {
                _state.value = State.Error((e as? Failure)?.message ?: tr("Không tải được. Kiểm tra mạng rồi thử lại.", "Could not download. Check the connection and try again."))
            }
        }
    }

    fun cancel() {
        job?.cancel()
        _state.value = null
    }

    fun reset() {
        if (job?.isActive != true) _state.value = null
    }

    /** Đã tự mở màn cài một lần: mở lại màn Cập nhật ứng dụng thì chỉ hiện nút Cài, không tự bật màn cài nữa. */
    fun autoOpened() {
        (_state.value as? State.Ready)?.let { _state.value = it.copy(autoOpen = false) }
    }

    /** Test: đặt trạng thái tải. */
    internal fun setState(s: State?) {
        _state.value = s
    }
}
