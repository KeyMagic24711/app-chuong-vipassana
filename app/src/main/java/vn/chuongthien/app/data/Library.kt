package vn.chuongthien.app.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.tr
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

/**
 * Kho âm thanh trên mạng (bản 1.3, việc 12 và 13). 47 bài nằm trên Cloudflare R2, bucket `vipassana-bell-data`;
 * danh sách ở `audio/list.json` (xem ban-giao/ban-1.3/). App không đóng gói bài nào: bấm bài nào thì tải bài đó
 * vào bộ nhớ riêng của app, rồi dùng như nhạc chuông.
 *
 * Thử link chính (tên miền riêng của anh) trước; lỗi mạng hoặc máy chủ lỗi (5xx) thì thử link dự phòng r2.dev, cùng đường dẫn.
 */
object Library {
    const val PRIMARY = "https://audio.nguyenanhviet.ap.vn/"
    const val FALLBACK = "https://pub-3f4b7a95332d47479bf5b7b673909172.r2.dev/"
    const val LIST_KEY = "audio/list.json"

    /** Các địa chỉ gốc, thử lần lượt. Test đổi sang máy chủ giả. */
    @Volatile var bases: List<String> = listOf(PRIMARY, FALLBACK)

    /** Nhóm nhạc (việc 13), theo thứ tự hiện. Nhóm trống thì ẩn. */
    const val BELLS = "bells"
    const val OWN = "own"
    /** Nhạc tự thêm đã đẩy lên cloud (Q11): "audio/own/<sha256>.<đuôi>"; nhóm vẫn là Tự thêm. */
    const val OWN_PREFIX = "audio/own/"
    val ORDER = listOf(BELLS, "morning-chantings", "dohas", "special-chantings", "group-sittings", OWN)

    /** Danh sách kho đọc gần nhất (bản 2.0): nhóm, tên nhóm, thứ tự và chỗ của từng bài do web quản trị đặt. */
    private class Known(val groups: List<Group>) {
        val at = HashMap<String, Item>().also { m ->
            groups.forEach { g -> g.items.forEach { i -> i.was.forEach { k -> m.putIfAbsent(k, i) } } }
            groups.forEach { g -> g.items.forEach { i -> m[i.key] = i } }
        }
    }
    @Volatile private var known: Known? = null

    /** Bài của đường dẫn [key] trong danh sách gần nhất; [key] có thể là đường dẫn cũ của bài đã thay file. */
    fun known(key: String): Item? = known?.at?.get(key)

    private fun remember(groups: List<Group>) { known = Known(groups) }

    /** Đọc danh sách đã lưu lên bộ nhớ, để biết nhóm của từng bài ngay cả khi chưa có mạng. */
    fun warm(ctx: Context) { if (known == null) saved(ctx).takeIf { it.isNotEmpty() }?.let(::remember) }

    private fun saved(ctx: Context): List<Group> = runCatching { parse(cache(ctx).readText()) }.getOrNull().orEmpty()

    /** Thứ tự nhóm để hiện: Chuông, các nhóm của kho đúng thứ tự trên web, rồi Tự thêm. */
    fun order(): List<String> = known?.let { k -> (listOf(BELLS) + k.groups.map { it.id } + ORDER.drop(1).dropLast(1) + OWN).distinct() } ?: ORDER

    /** Tên nhóm (Q3 anh chốt): 4 nhóm kho giữ tên tiếng Anh như Album; Chuông và Tự thêm đổi theo ngôn ngữ app. */
    fun groupName(id: String, fallback: String? = null): String = when (id) {
        BELLS -> tr("Chuông", "Bells")
        OWN -> tr("Tự thêm", "Added by you")
        else -> fallback ?: known?.groups?.firstOrNull { it.id == id }?.name ?: usual(id)
    }

    private fun usual(id: String): String = when (id) {
        "morning-chantings" -> "Morning Chantings"
        "dohas" -> "Dohas"
        "special-chantings" -> "Special Chantings"
        "group-sittings" -> "Group Sittings"
        else -> id
    }

    /** Nhóm của một nhạc: nhạc có sẵn là Chuông, bài kho theo danh sách trên mạng (không có thì theo thư mục trong kho), còn lại là Tự thêm. */
    fun groupOf(r: Ringtone): String = when {
        r.builtIn -> BELLS
        r.remoteKey != null -> groupOfKey(r.remoteKey)
        else -> OWN
    }

    fun groupOfKey(key: String): String = if (key.startsWith(OWN_PREFIX)) OWN else known(key)?.group ?: key.split('/').getOrNull(1)?.takeIf { it.isNotBlank() } ?: OWN

    /** Nhạc người dùng tự thêm (kể cả bài đã đẩy lên cloud hay lấy từ cloud về): sửa tên, thay file được. */
    fun isOwn(r: Ringtone): Boolean = !r.builtIn && (r.remoteKey == null || r.remoteKey.startsWith(OWN_PREFIX))

    /** [was]: các đường dẫn cũ của bài đã thay file; [sealed]: bài cần bảo vệ, tải qua máy chủ và cất mã hóa trên máy (bản 2.0). */
    data class Item(val group: String, val order: Int, val title: String, val key: String, val size: Long, val durationMs: Long,
        val was: List<String> = emptyList(), val sealed: Boolean = false)
    data class Group(val id: String, val name: String, val items: List<Item>)

    /** "33:21" hoặc "1:23:45" thành mili giây; sai dạng là 0. */
    fun parseDuration(s: String?): Long {
        if (s.isNullOrBlank()) return 0
        val p = s.trim().split(':').map { it.toLongOrNull() ?: return 0 }
        return when (p.size) {
            2 -> (p[0] * 60 + p[1]) * 1000
            3 -> (p[0] * 3600 + p[1] * 60 + p[2]) * 1000
            else -> 0
        }
    }

    /** Đọc `list.json`. Bài thiếu đường dẫn thì bỏ qua; nhóm không có bài thì bỏ. */
    fun parse(json: String): List<Group> {
        val o = JSONObject(json)
        val arr = o.optJSONArray("groups") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { gi ->
            val g = arr.getJSONObject(gi)
            val id = g.optString("id").ifBlank { return@mapNotNull null }
            val items = g.optJSONArray("items") ?: return@mapNotNull null
            val list = (0 until items.length()).mapNotNull { ii ->
                val it = items.getJSONObject(ii)
                val key = it.optString("key").ifBlank { return@mapNotNull null }
                Item(
                    group = id, order = it.optInt("order", ii + 1),
                    title = it.optString("title").ifBlank { key.substringAfterLast('/').substringBeforeLast('.') },
                    key = key, size = it.optLong("size_bytes", 0),
                    durationMs = parseDuration(if (it.isNull("duration")) null else it.optString("duration")),
                    was = it.optJSONArray("was")?.let { a -> List(a.length()) { n -> a.optString(n) }.filter { k -> k.isNotBlank() && k != key } }.orEmpty(),
                    sealed = it.optBoolean("encrypted"),
                )
            }.sortedBy { it.order }
            if (list.isEmpty()) null else Group(id, g.optString("name").ifBlank { id }, list)
        }
    }

    /** Link tải = địa chỉ gốc + đường dẫn, mỗi đoạn mã hóa (dấu cách thành %20, & thành %26...). */
    fun url(base: String, key: String): String =
        base.trimEnd('/') + "/" + key.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }

    /** Tên file của bài kho trong thư mục nhạc của app. Mọi file bài kho bắt đầu bằng "kho_" (sao lưu bỏ qua, Q1). */
    fun fileName(key: String): String =
        "kho_" + key.removePrefix("audio/").replace('/', '_').replace(Regex("[^\\p{L}\\p{N} ._()&,-]"), "_")

    fun isLibraryFile(name: String) = name.startsWith("kho_")

    fun file(ctx: Context, key: String) = File(RingService.musicDir(ctx), fileName(key))

    /** Tên file bài [i] sẽ nằm trên máy: bài cần bảo vệ có đuôi riêng và nội dung mã hóa. */
    fun localName(i: Item): String = fileName(i.key) + if (i.sealed) Sealed.EXT else ""

    /** File đang có trên máy của bài [key], thường hay mã hóa; null là chưa có. */
    fun local(ctx: Context, key: String): File? = file(ctx, key).let { f -> f.takeIf { it.exists() } ?: File(f.path + Sealed.EXT).takeIf { it.exists() } }

    /** Bài kho đã có file trên máy (khôi phục sao lưu ở máy khác thì có dòng mà chưa có file). */
    fun downloaded(ctx: Context, r: Ringtone): Boolean =
        r.remoteKey == null || BellOps.musicFile(ctx, r)?.exists() != false

    /**
     * Bản 1.5 (Bell Remote): đảm bảo một bài trong kho đám mây có dòng trong CSDL của máy đang sửa (không cần tải file MP3
     * về điện thoại Bell Remote); khi gửi gói sang máy chuông, máy chuông tự tải file về qua MissingSounds.
     */
    suspend fun ensureRemoteEntry(ctx: Context, item: Item): Long = withContext(Dispatchers.IO) {
        val dao = AppDb.get(ctx).ringtones()
        val all = dao.all()
        (all.firstOrNull { it.remoteKey == item.key } ?: all.firstOrNull { it.remoteKey != null && it.remoteKey in item.was })?.id
            ?: dao.insert(Ringtone(name = item.title, uri = "file:" + localName(item), builtIn = false, durationMs = item.durationMs, remoteKey = item.key))
    }

    private fun cache(ctx: Context) = File(ctx.filesDir, "kho-list.json")

    /** Kết quả đọc danh sách: [groups] (có thể từ bản đã lưu khi không có mạng), [offline] là không tải được bản mới. */
    data class Listing(val groups: List<Group>, val offline: Boolean)

    /** Tải danh sách mới; không được thì dùng bản đã lưu lần trước. */
    suspend fun load(ctx: Context): Listing = withContext(Dispatchers.IO) {
        val fresh = bases.firstNotNullOfOrNull { b -> runCatching { fetchText(url(b, LIST_KEY)) }.getOrNull()?.takeIf { runCatching { parse(it) }.isSuccess } }
        if (fresh != null) {
            val groups = parse(fresh)
            runCatching { cache(ctx).writeText(fresh) }
            remember(groups)
            try { follow(ctx, groups) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
            Listing(OpenGs.into(groups), offline = false)
        } else {
            val groups = saved(ctx)
            if (groups.isNotEmpty()) remember(groups)
            Listing(OpenGs.into(groups), offline = true)
        }
    }

    /**
     * Bản 2.0: danh sách trên web vừa đổi thì nhạc trên máy đổi theo. Đổi tên bài: đổi tên dòng nhạc. Thay file: dòng nhạc trỏ sang
     * bài mới, file cũ vẫn phát tới khi tải xong file mới ([stale]). Bài bị bỏ khỏi kho thì dòng nhạc và file đã tải giữ nguyên.
     * Bell Remote không tự đổi: nó hiện đúng dữ liệu của máy chuông.
     */
    internal suspend fun follow(ctx: Context, groups: List<Group>) {
        if (vn.chuongthien.app.BuildConfig.REMOTE) return
        val dao = AppDb.get(ctx).ringtones()
        val k = Known(groups).at
        val all = dao.all()
        val keys = all.mapNotNull { it.remoteKey }.toSet()
        for (r in all) {
            if (r.builtIn || r.remoteKey == null || r.remoteKey.startsWith(OWN_PREFIX) || r.remoteKey == OpenGs.KEY) continue
            val i = k[r.remoteKey] ?: continue
            // Máy đã có sẵn dòng của file mới thì để yên cả hai.
            val move = i.key != r.remoteKey && i.key !in keys
            val have = downloaded(ctx, r)
            val n = r.copy(
                name = i.title,
                remoteKey = if (move) i.key else r.remoteKey,
                uri = if (move && !have) "file:" + localName(i) else r.uri,
                durationMs = if (i.durationMs > 0 && (r.durationMs <= 0 || move && !have)) i.durationMs else r.durationMs,
            )
            if (n != r) dao.update(n)
        }
    }

    /** Bài đã thay file trên web mà máy còn giữ file cũ. Không đổi khi có khóa đang chạy, để giữa khóa nhạc không đổi. */
    suspend fun stale(ctx: Context): List<Ringtone> = withContext(Dispatchers.IO) {
        if (Courses.list(ctx).any { it.state == Courses.RUNNING }) return@withContext emptyList()
        AppDb.get(ctx).ringtones().all().filter { r ->
            r.remoteKey != null && !r.remoteKey.startsWith(OWN_PREFIX) && r.remoteKey != OpenGs.KEY && known(r.remoteKey) != null &&
                r.uri != "file:" + fileName(r.remoteKey) && r.uri != "file:" + fileName(r.remoteKey) + Sealed.EXT && downloaded(ctx, r)
        }
    }

    /** Hỏi lại danh sách kho và lịch mẫu trên mạng, nhiều nhất [gapMs] một lần (chạy nền lúc app sống dậy). */
    suspend fun refresh(ctx: Context, gapMs: Long = 6 * 3600_000L) {
        val sp = ctx.applicationContext.getSharedPreferences("kho", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - sp.getLong("at", 0) in 0 until gapMs) return
        if (load(ctx).offline) return
        Presets.refresh(ctx)
        sp.edit().putLong("at", now).apply()
        if (stale(ctx).isNotEmpty()) MissingSounds.scheduleWifi(ctx)
    }

    private fun open(url: String, from: Long = 0): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            if (from > 0) setRequestProperty("Range", "bytes=$from-")
        }

    /** Test chạy trên máy dựng không được đọc kho thật: nội dung kho đổi theo web thì test sẽ lúc đạt lúc trượt. */
    private val inTest = android.os.Build.FINGERPRINT.orEmpty().contains("robolectric", ignoreCase = true)

    internal fun fetchText(url: String): String {
        if (inTest && (url.startsWith(PRIMARY) || url.startsWith(FALLBACK))) throw IOException("test")
        val c = open(url)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** Máy đang dùng mạng tính tiền theo dung lượng (thường là dữ liệu di động): hỏi trước khi tải (Q2). */
    fun metered(ctx: Context): Boolean {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /** Lỗi tải có lời thường để hiện cho người dùng. */
    class Failure(message: String) : Exception(message)

    /** Chừa thêm chỗ trống (để máy không đầy hẳn). */
    private const val SPARE = 50L * 1024 * 1024

    /**
     * Tải một bài về máy, ghi vào danh sách nhạc chuông (hoặc cập nhật dòng đã có, vd sau khi khôi phục sao lưu).
     * Tải dở thì lần sau tải tiếp từ chỗ dở. Chỉ coi là xong khi đủ số byte của danh sách (bài kho) hoặc đúng mã băm
     * trong tên (nhạc tự thêm trên cloud, Q11). [progress]: số byte đã có và tổng số byte (0 nếu chưa biết).
     */
    suspend fun download(ctx: Context, item: Item, progress: (Long, Long) -> Unit = { _, _ -> }): Ringtone = withContext(Dispatchers.IO) {
        val dest = File(RingService.musicDir(ctx), localName(item))
        val part = File(dest.parentFile, dest.name + ".part")
        val free = dest.parentFile?.usableSpace ?: Long.MAX_VALUE
        if (item.size > 0 && free < item.size - part.length() + SPARE)
            throw Failure(tr("Máy không đủ chỗ trống để tải bài này (cần khoảng %s).", "Not enough free space for this sound (about %s needed).").format(size(item.size)))
        var lastError: Exception? = null
        if (item.sealed) {
            try { Sealed.fetch(ctx, item, part, progress) } catch (e: IOException) { lastError = e }
        } else for (b in bases) {
            try {
                fetchTo(url(b, item.key), part, progress)
                lastError = null
                break
            } catch (e: Failure) {
                throw e
            } catch (e: IOException) {
                lastError = e
            }
        }
        if (lastError != null) throw Failure(tr("Không tải được. Kiểm tra mạng rồi thử lại.", "Could not download. Check the connection and try again."))
        if (item.size > 0 && part.length() != item.size + if (item.sealed) Sealed.HEAD else 0) {
            part.delete()
            throw Failure(tr("File tải về bị thiếu, đã xóa. Hãy tải lại.", "The downloaded file was incomplete and was discarded. Try again."))
        }
        val want = if (item.key == OpenGs.KEY) OpenGs.SHA else if (item.key.startsWith(OWN_PREFIX)) item.key.removePrefix(OWN_PREFIX).substringBefore('.') else null
        if (want != null && sha256(part) != want) {
            part.delete()
            throw Failure(tr("File tải về không đúng, đã bỏ. Thử tải lại.", "The downloaded file was damaged and was discarded. Try again."))
        }
        dest.delete()
        if (!part.renameTo(dest)) throw Failure(tr("Không lưu được file.", "Could not save the file."))
        var dur = 0L
        runCatching {
            val m = MediaMetadataRetriever()
            if (item.sealed) m.setDataSource(Sealed.source(dest)) else m.setDataSource(dest.absolutePath)
            dur = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            m.release()
        }
        if (dur <= 0) dur = item.durationMs
        val dao = AppDb.get(ctx).ringtones()
        val old = dao.byKey(item.key) ?: item.was.firstNotNullOfOrNull { dao.byKey(it) }
        val r = Ringtone(id = old?.id ?: 0, name = old?.name ?: item.title, uri = "file:" + dest.name, durationMs = dur, remoteKey = item.key,
            createdAt = old?.createdAt ?: System.currentTimeMillis())
        if (old == null) return@withContext r.copy(id = dao.insert(r))
        dao.update(r)
        // File mới đã thay chỗ: bỏ file cũ của bài, trừ khi nhạc khác còn dùng.
        if (old.uri != r.uri && isLibraryFile(old.uri.removePrefix("file:")) && dao.all().none { it.uri == old.uri }) BellOps.musicFile(ctx, old)?.delete()
        r
    }

    /** Tải về [part], tiếp từ chỗ dở nếu máy chủ cho (206); máy chủ gửi lại từ đầu (200) thì ghi lại từ đầu. */
    internal suspend fun fetchTo(url: String, part: File, progress: (Long, Long) -> Unit) {
        val have = part.length()
        val c = open(url, have)
        try {
            val code = c.responseCode
            if (code == 416 && have > 0) { progress(have, have); return }
            if (code >= 500) throw IOException("HTTP $code")
            if (code !in 200..299) throw IOException("HTTP $code")
            val append = code == 206 && have > 0
            var done = if (append) have else 0L
            val len = c.contentLengthLong
            val total = if (len > 0) done + len else 0L
            progress(done, total)
            c.inputStream.use { input ->
                java.io.FileOutputStream(part, append).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var shown = done
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (done - shown >= 256 * 1024) { shown = done; progress(done, total) }
                    }
                }
            }
            progress(done, total)
        } finally {
            c.disconnect()
        }
    }

    /** Mã băm SHA-256 (chữ thường) của một file. */
    fun sha256(f: File): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Bài để tải lại một dòng nhạc chưa có file (bài kho lấy cỡ file từ danh sách đã lưu; nhạc tự thêm trên cloud không biết trước cỡ). */
    fun itemFor(ctx: Context, r: Ringtone): Item? {
        val key = r.remoteKey ?: return null
        if (key == OpenGs.KEY) return OpenGs.item.takeIf { OpenGs.on }
        warm(ctx)
        return known(key) ?: Item(groupOf(r), 0, r.label, key, 0, r.durationMs)
    }

    /**
     * Bản 1.6b (mục K): nhạc kho chưa có file trên máy mà thật sự sắp dùng — chỉ tính chuông đang bật trong:
     * 1. Chế độ mặc định hiện tại (và bản riêng hôm nay của nó, nếu có)
     * 2. Các khóa đang chạy (bản chạy riêng nếu đã tạo)
     * 3. Các khóa đã xếp lịch sắp tới.
     * Mẫu đã tải về nhưng chưa xếp lịch, chưa chọn làm mặc định thì không tải nhạc thừa.
     */
    suspend fun missingUsed(ctx: Context): List<Ringtone> = withContext(Dispatchers.IO) {
        val db = AppDb.get(ctx)
        val activeProgramIds = LinkedHashSet<Long>()
        val today = java.time.LocalDate.now().toEpochDay()
        Plan.defaultProgram(ctx)?.let { def ->
            activeProgramIds += def.id
            db.programs().overrideOf(def.id, today)?.let { activeProgramIds += it.id }
        }
        Courses.list(ctx).forEach { info ->
            if (info.state == Courses.RUNNING || info.state == Courses.UPCOMING) {
                val pid = if (info.run.copyId > 0) info.run.copyId else info.run.programId
                activeProgramIds += pid
            }
        }
        if (activeProgramIds.isEmpty()) return@withContext emptyList()
        val used = usedBy(db, activeProgramIds)
        db.ringtones().all().filter { it.remoteKey != null && it.id in used && !downloaded(ctx, it) }
    }

    /** B11: số bài kho (theo danh sách đã lưu, chưa có thì theo mẫu có sẵn) chưa có file trên máy. */
    suspend fun notHere(ctx: Context): Int = withContext(Dispatchers.IO) {
        val listed = saved(ctx).flatMap { it.items }.map { it.key }.ifEmpty { Presets.load(ctx).audio.values.map { it.key } }
        (listed + AppDb.get(ctx).ringtones().all().mapNotNull { it.remoteKey }).toSet().count { local(ctx, it) == null }
    }

    /** Nhạc của các chuông đang bật trong [programs] (phần đang tắt thì không tính). */
    internal suspend fun usedBy(db: AppDb, programs: Collection<Long>): Set<Long> {
        val used = HashSet<Long>()
        for (pid in programs) db.bells().program(pid).forEach { b ->
            if (!b.enabled) return@forEach
            val ext = Ext.parse(b.parts)
            if (ext == null) used += b.ringtoneId
            else ext.parts.forEach { p -> if (!p.disabled) p.items.forEach { used += it } }
        }
        return used
    }

    /** "31 MB", "850 KB". */
    fun size(bytes: Long): String =
        if (bytes >= 1_048_576) "%.0f MB".format(bytes / 1_048_576.0) else "%.0f KB".format(bytes / 1024.0)

    // ───────── Tải chạy nền: rời màn hình vẫn tải tiếp (khi app còn chạy) ─────────

    /** Trạng thái tải của một bài: [done]/[total] byte; [error] là lời báo khi lỗi. */
    data class Progress(val done: Long, val total: Long, val error: String? = null) {
        val percent get() = if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else 0
    }

    private val _active = MutableStateFlow<Map<String, Progress>>(emptyMap())
    val active: StateFlow<Map<String, Progress>> = _active
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()

    /**
     * Đổi trạng thái một bài. Đổi nguyên khối ([update]) để nhiều bài tải cùng lúc không ghi đè nhau (rà soát 17/12/2026, mức 3:
     * trước đây hai bài cùng báo phần trăm có thể làm một bài đã tải xong vẫn hiện "đang tải").
     */
    internal fun put(key: String, p: Progress?) {
        _active.update { m -> m.toMutableMap().also { if (p == null) it.remove(key) else it[key] = p } }
    }

    /** Bắt đầu tải một bài chạy nền (khi app còn chạy); bài đang tải thì thôi. */
    fun start(ctx: Context, item: Item) {
        synchronized(jobs) { if (jobs[item.key]?.isActive != true) launch(ctx, item) }
    }

    /**
     * Tải một bài và chờ xong (việc tải nền của Android, [MissingSoundsWorker]). Bài đang tải (người dùng vừa bấm Tải về)
     * thì chờ chính lần tải đó, không tải hai lần. Lỗi thì ném [Failure].
     */
    suspend fun run(ctx: Context, item: Item) {
        val job = synchronized(jobs) { jobs[item.key]?.takeIf { it.isActive } ?: launch(ctx, item) }
        job.join()
        _active.value[item.key]?.error?.let { throw Failure(it) }
    }

    private fun launch(ctx: Context, item: Item): Job {
        val app = ctx.applicationContext
        put(item.key, Progress(0, item.size))
        val job = scope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                download(app, item) { done, total -> put(item.key, Progress(done, if (item.size > 0) item.size else total)) }
                put(item.key, null)
            } catch (e: kotlinx.coroutines.CancellationException) {
                File(RingService.musicDir(app), localName(item) + ".part").delete()
                put(item.key, null)
                throw e
            } catch (e: Exception) {
                put(item.key, Progress(0, item.size, (e as? Failure)?.message ?: tr("Không tải được. Kiểm tra mạng rồi thử lại.", "Could not download. Check the connection and try again.")))
            } finally {
                coroutineContext[Job]?.let { jobs.remove(item.key, it) }
            }
        }
        jobs[item.key] = job
        job.start()
        return job
    }

    fun cancel(key: String) {
        jobs[key]?.cancel()
        put(key, null)
    }

    /** Bỏ dòng báo lỗi của một bài. */
    fun clearError(key: String) {
        if (_active.value[key]?.error != null) put(key, null)
    }
}

/** Nhạc kho mà một mẫu dùng (1.6c, B9): [total] bài, [missing] chưa có trên máy, [bytes] dung lượng còn phải tải (0: chưa biết). */
class Need(val total: Int, val missing: List<Ringtone>, val bytes: Long) {
    /** Lúc cần bài thiếu đầu tiên khi khóa có ngày đầu là [first]: phút tính từ epoch theo giờ máy; null là không tới. */
    suspend fun firstUse(ctx: Context, p: Program, first: Long): Long? {
        if (missing.isEmpty()) return null
        val ids = missing.map { it.id }.toSet()
        val dur = vn.chuongthien.app.alarm.Scheduler.durations(ctx)
        val now = java.time.LocalDate.now().toEpochDay() * 1440 + java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        return AppDb.get(ctx).bells().program(p.id).filter { it.enabled }.flatMap { b ->
            val day = first + b.day
            Timeline.of(b, Ext.parse(b.parts), dur, day, courseDay = p.num(b.day)).segs.filter { it.ringtoneId in ids }.map { day * 1440 + it.startMs / 60_000 }
        }.filter { it > now }.minOrNull()
    }

    companion object {
        /** Bell Remote không giữ nhạc nên không bao giờ thiếu: máy chuông tự tải khi nhận gói. */
        suspend fun of(ctx: Context, p: Program): Need = withContext(Dispatchers.IO) {
            if (vn.chuongthien.app.BuildConfig.REMOTE) return@withContext Need(0, emptyList(), 0)
            val db = AppDb.get(ctx)
            val used = Library.usedBy(db, listOf(p.id))
            val cloud = db.ringtones().all().filter { it.remoteKey != null && it.id in used }
            val miss = cloud.filter { !Library.downloaded(ctx, it) }
            val sizes = if (miss.isEmpty()) emptyMap() else Presets.load(ctx).audio.values.associate { it.key to it.size }
            Need(cloud.size, miss, miss.sumOf { r -> sizes[r.remoteKey]?.takeIf { it > 0 } ?: Library.itemFor(ctx, r)?.size ?: 0L })
        }
    }
}
