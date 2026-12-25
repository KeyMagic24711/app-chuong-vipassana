package vn.chuongthien.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.tr
import vn.chuongthien.app.dps
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Sao lưu và khôi phục: một file zip gồm data.json (chương trình chuông, chuông, nhạc chuông,
 * lịch khai giảng, cài đặt) và thư mục nhac/ (các file nhạc đã thêm). Không có mật khẩu, không có Lịch sử chuông.
 */
object Backup {
    /**
     * 4: chương trình có ngày bắt đầu khóa (startIndex, startPinned) và loại Thiền chung (groupSit).
     * 5 (bản 1.2): Bảo vệ bằng mật khẩu (protect), Đánh số ngày tự động (numbered); groupSit là Hiện thanh thời gian khi phát.
     * 6 (bản 1.2): chương trình mặc định tên "Ngày không có khóa thiền"; nhập file cũ hơn thì đổi tên "Ngày thường".
     * 7 (bản 1.3): nhạc có cột remoteKey (bài tải từ kho âm thanh). File bài kho (tên "kho_…") không chép vào sao lưu
     *   (Q1 anh chốt: sao lưu khỏi phình tới 2 GB); khôi phục xong, bài nào chưa có file thì tải lại ở màn Nhạc chuông.
     * 8 (bản 1.3.1, mục 7): bảng play_pos (vị trí phát "Đổi theo ngày"), cột bell.originId; JSON bell.parts không còn vị
     *   trí. Nhập file cũ hơn thì chuyển vị trí trong JSON sang bảng như khi cài đè ([PlayPos.convert]).
     * 9 (bản 1.6): program.dayGroups (kiểu ngày). Lịch sử vẫn không nằm trong file.
     * 10 (bản 1.6b): thêm program.meta và course_run.meta (JSON thông tin mở rộng của mẫu và lịch khóa).
     */
    private const val SCHEMA = 10
    private val TABLES = listOf("ringtone", "program", "bell", "course_run", "play_pos")

    /** Tự sao lưu giữ chừng này bản mới nhất trong thư mục đã chọn (mục 13). */
    const val AUTO_KEEP = 30
    const val PREFIX = "VipassanaBell-"

    fun fileName(now: Long = System.currentTimeMillis()): String =
        PREFIX + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(now)) + ".zip"

    private fun rows(c: Cursor): JSONArray {
        val arr = JSONArray()
        while (c.moveToNext()) {
            val o = JSONObject()
            for (i in 0 until c.columnCount) {
                val name = c.getColumnName(i)
                when (c.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> o.put(name, JSONObject.NULL)
                    Cursor.FIELD_TYPE_INTEGER -> o.put(name, c.getLong(i))
                    Cursor.FIELD_TYPE_FLOAT -> o.put(name, c.getDouble(i))
                    else -> o.put(name, c.getString(i))
                }
            }
            arr.put(o)
        }
        c.close()
        return arr
    }

    /** Dữ liệu cần sao lưu (bảng và cài đặt), chưa kèm giờ xuất. [positions] false: bỏ bảng vị trí phát (để so dữ liệu). */
    private fun content(ctx: Context, positions: Boolean = true): JSONObject {
        val db = AppDb.get(ctx).openHelper.readableDatabase
        val data = JSONObject()
        TABLES.forEach { t -> if (positions || t != "play_pos") data.put(t, rows(db.query("SELECT * FROM `$t`"))) }
        data.put("prefs", JSONObject(Prefs(ctx).exportMap()))
        return data
    }

    /**
     * Dấu nội dung (bảng, cài đặt, tên và cỡ file nhạc): giống bản trước thì không cần lưu bản mới. Không tính vị trí phát
     * "Đổi theo ngày" (mục 13): chuông kêu mỗi ngày không làm sinh bản sao lưu mới.
     */
    fun fingerprint(ctx: Context): String {
        val music = ownMusic(ctx).sortedBy { it.name }
            ?.joinToString("|") { "${it.name}:${it.length()}" }.orEmpty()
        val md = java.security.MessageDigest.getInstance("SHA-256")
        md.update(content(ctx, positions = false).toString().toByteArray(Charsets.UTF_8))
        md.update(music.toByteArray(Charsets.UTF_8))
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Ghi file sao lưu .zip. [cloudKeys] khác null là bản sao lưu cloud (Q5, Q11): không kèm nhạc, dòng nhạc tự thêm
     * ghi đường dẫn bài trên cloud (id nhạc → "audio/own/<sha256>.<đuôi>").
     */
    fun write(ctx: Context, out: OutputStream, cloudKeys: Map<Long, String>? = null) {
        val data = content(ctx)
            .put("schema", SCHEMA)
            .put("app", BuildConfig.VERSION_NAME)
            .put("createdAt", System.currentTimeMillis())
        if (cloudKeys != null) data.optJSONArray("ringtone")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                cloudKeys[o.optLong("id")]?.let { o.put("remoteKey", it) }
            }
        }
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(data.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            if (cloudKeys == null) ownMusic(ctx).forEach { f ->
                zip.putNextEntry(ZipEntry("nhac/" + f.name))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** File nhạc đi theo sao lưu: nhạc tự thêm; bỏ bài tải từ kho và file đang tải dở (Q1, bản 1.3). */
    private fun ownMusic(ctx: Context): List<File> =
        RingService.musicDir(ctx).listFiles()?.filter { it.isFile && !Library.isLibraryFile(it.name) && !it.name.endsWith(".part") }.orEmpty()

    fun exportTo(ctx: Context, uri: Uri) {
        val os = ctx.contentResolver.openOutputStream(uri, "w") ?: throw IllegalStateException(tr("Không mở được file để ghi", "Could not open the file for writing"))
        os.use { write(ctx, it) }
        val p = Prefs(ctx)
        p.lastBackupAt = System.currentTimeMillis()
        p.lastBackupError = ""
    }

    /** Tóm tắt nội dung file trước khi nhập, để hỏi lại. */
    data class Summary(val programs: Int, val bells: Int, val runs: Int, val music: Int, val createdAt: Long)

    private class Loaded(val data: JSONObject, val music: File)

    private fun safeName(n: String): Boolean =
        n.isNotEmpty() && !n.contains('/') && !n.contains('\\') && n != "." && n != ".." && !n.startsWith(".")

    /**
     * Chỗ giải nén nhạc của file sao lưu: cùng vùng lưu trữ với thư mục nhạc, để sau khi ghi dữ liệu chỉ cần đổi chỗ file
     * (không chép lại, không tốn thêm chỗ). Máy hết chỗ thì lỗi ngay lúc giải nén, dữ liệu cũ còn nguyên (mục 15).
     */
    private fun stagingDir(ctx: Context): File = File(ctx.dps().filesDir, "nhap-" + System.currentTimeMillis())

    /** Dọn chỗ giải nén còn sót (app bị tắt giữa lúc nhập); gọi lúc mở app. */
    fun cleanStaging(ctx: Context) {
        ctx.dps().filesDir.listFiles()?.filter { it.isDirectory && it.name.startsWith("nhap-") }?.forEach { it.deleteRecursively() }
        try { ctx.cacheDir.listFiles()?.filter { it.isDirectory && it.name.startsWith("nhap-") }?.forEach { it.deleteRecursively() } } catch (_: Exception) {}
    }

    private fun load(ctx: Context, input: InputStream): Loaded {
        val tmp = stagingDir(ctx).apply { mkdirs() }
        var data: JSONObject? = null
        try {
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    when {
                        e.isDirectory -> {}
                        e.name == "data.json" -> data = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                        e.name.startsWith("nhac/") && safeName(e.name.removePrefix("nhac/")) -> {
                            File(tmp, e.name.removePrefix("nhac/")).outputStream().use { zip.copyTo(it) }
                        }
                    }
                }
            }
        } catch (e: java.io.IOException) {
            // Hết chỗ hoặc file hỏng giữa chừng: chưa đụng tới dữ liệu đang có.
            tmp.deleteRecursively()
            throw IllegalStateException(tr("Không chép được nhạc trong file sao lưu (máy hết chỗ hoặc file hỏng). Dữ liệu đang có giữ nguyên.",
                "Could not copy the sounds in the backup (the phone is full or the file is damaged). Your current data is unchanged."), e)
        }
        val d = data ?: run { tmp.deleteRecursively(); throw IllegalArgumentException(tr("File này không phải file sao lưu của Vipassana Bell", "This is not a Vipassana Bell backup file")) }
        if (d.optInt("schema", 0) > SCHEMA) {
            tmp.deleteRecursively()
            throw IllegalArgumentException(tr("File sao lưu từ bản app mới hơn. Cập nhật app rồi nhập lại.", "The backup is from a newer app version. Update the app and import again."))
        }
        if (!d.has("program") || !d.has("bell")) {
            tmp.deleteRecursively()
            throw IllegalArgumentException(tr("File sao lưu thiếu dữ liệu chương trình chuông", "The backup is missing bell program data"))
        }
        return Loaded(d, tmp)
    }

    fun summary(ctx: Context, uri: Uri): Summary {
        val l = ctx.contentResolver.openInputStream(uri)?.use { load(ctx, it) } ?: throw IllegalStateException(tr("Không mở được file", "Could not open the file"))
        try {
            val progs = l.data.optJSONArray("program") ?: JSONArray()
            val visible = (0 until progs.length()).count {
                val o = progs.getJSONObject(it)
                o.isNull("runOf") && o.isNull("forDay")
            }
            return Summary(
                visible, l.data.optJSONArray("bell")?.length() ?: 0, l.data.optJSONArray("course_run")?.length() ?: 0,
                l.music.listFiles()?.size ?: 0, l.data.optLong("createdAt", 0),
            )
        } finally {
            l.music.deleteRecursively()
        }
    }

    private fun columns(db: androidx.sqlite.db.SupportSQLiteDatabase, table: String): Set<String> {
        val out = HashSet<String>()
        db.query("PRAGMA table_info(`$table`)").use { c ->
            val i = c.getColumnIndex("name")
            while (c.moveToNext()) out += c.getString(i)
        }
        return out
    }

    /**
     * Cài đặt riêng của từng máy: cài bản sao lưu cloud không thay (Q5). Mật khẩu quản trị và thư mục tự sao lưu không nằm trong file.
     * Bản 1.3.1 (mục 4): danh sách việc cần mật khẩu ("locked") cũng giữ của máy nhận.
     */
    val DEVICE_PREFS = setOf("externalOnly", "externalAlarm", "btWakeMs", "volumePct", "themeMode", "themeSet", "lang", "textSize", "locked", "pinHash", "dutyPin", "hours12")

    /**
     * Thay toàn bộ dữ liệu hiện có bằng nội dung file. [cloud]: cài bản sao lưu từ cloud (Q5, Q11): giữ cài đặt riêng
     * của máy; file nhạc tự thêm nào trên máy trùng bài trên cloud thì giữ lại (khỏi tải lại).
     */
    fun importFrom(ctx: Context, uri: Uri, cloud: Boolean = false) {
        val l = ctx.contentResolver.openInputStream(uri)?.use { load(ctx, it) } ?: throw IllegalStateException(tr("Không mở được file", "Could not open the file"))
        try {
            if (cloud) keepMatchingOwn(ctx, l.data)
            val db = AppDb.get(ctx).openHelper.writableDatabase
            db.beginTransaction()
            try {
                listOf("bell", "course_run", "program", "ringtone", "play_pos").forEach { db.execSQL("DELETE FROM `$it`") }
                insertTables(db, l.data, TABLES)
                // File từ bản trước 1.2: Bảo vệ bằng mật khẩu lấy theo 2 quyền "Sửa chương trình" trong file.
                if (l.data.optInt("schema", 0) < 5) {
                    val names = l.data.optJSONObject("prefs")?.optJSONArray("locked")?.let { a -> List(a.length()) { a.getString(it) } }
                    AppDb.setProtect(db, Lock.oldProgramLocks(names, oldQuickEdit = false))
                }
                // File từ trước CSDL 6: tên "Ngày thường" đổi như khi cài đè.
                if (l.data.optInt("schema", 0) < 6) AppDb.renameOldDefault(db)
                // File từ trước CSDL 8: vị trí phát trong JSON chuyển sang bảng riêng như khi cài đè (mục 7).
                if (l.data.optInt("schema", 0) < 8) PlayPos.convert(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            val dir = RingService.musicDir(ctx)
            // Bài đã tải từ kho giữ lại (sao lưu không chứa chúng): dòng bài kho trong file khớp lại với file trên máy.
            // Nhạc trong file đã giải nén sẵn cùng vùng lưu trữ: chỉ đổi chỗ, không chép lại (mục 15).
            val incoming = l.music.listFiles().orEmpty()
            val names = incoming.map { it.name }.toSet()
            dir.listFiles()?.filter { !Library.isLibraryFile(it.name) && it.name !in names }?.forEach { it.delete() }
            incoming.forEach { f -> BellOps.moveFile(f, File(dir, f.name)) }
            relinkLibrary(ctx)
            l.data.optJSONObject("prefs")?.let { o ->
                val m = HashMap<String, Any?>()
                o.keys().forEach { k -> if (!cloud || k !in DEVICE_PREFS) m[k] = o.get(k).let { v -> if (v is JSONArray) List(v.length()) { i -> v.get(i) } else v } }
                Prefs(ctx).importMap(m)
                vn.chuongthien.app.ui.TextSize.load(ctx)
                vn.chuongthien.app.Hours.load(ctx)
                vn.chuongthien.app.ui.ThemeSet.load(ctx)
            }
        } finally {
            l.music.deleteRecursively()
        }
    }

    /** Chép các dòng của [tables] trong [data] vào CSDL (chỉ các cột CSDL có), dòng trùng id thì thay. */
    private fun insertTables(db: androidx.sqlite.db.SupportSQLiteDatabase, data: JSONObject, tables: List<String>) {
        tables.forEach { t ->
            val cols = columns(db, t)
            val arr = data.optJSONArray(t) ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cv = ContentValues()
                o.keys().forEach { k ->
                    if (k !in cols) return@forEach
                    when (val v = o.get(k)) {
                        JSONObject.NULL -> cv.putNull(k)
                        is Int -> cv.put(k, v.toLong())
                        is Long -> cv.put(k, v)
                        is Double -> cv.put(k, v)
                        is Boolean -> cv.put(k, if (v) 1L else 0L)
                        else -> cv.put(k, v.toString())
                    }
                }
                db.insert(t, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, cv)
            }
        }
    }

    // ───────── Bản 1.4: gói dữ liệu điều khiển từ xa (KE-HOACH-v1.4.md mục 4.7) ─────────

    /** Bảng đi theo gói điều khiển từ xa: như sao lưu nhưng không có vị trí phát "Đổi theo ngày" (phần riêng của máy). */
    private val REMOTE_TABLES = listOf("ringtone", "program", "bell", "course_run")

    /**
     * Cài đặt máy chuông giữ của mình khi nhận gói từ xa: cài đặt riêng của máy như cài bản cloud, cộng "hỏi mật khẩu"
     * (mật khẩu và việc cần mật khẩu chỉ đổi bằng lệnh Quản trị riêng).
     */
    val REMOTE_KEEP_PREFS = DEVICE_PREFS + "askPassword"

    /**
     * Gói dữ liệu gửi Bell Remote: bảng (không vị trí phát) và cài đặt chung (không có cài đặt riêng của máy, để đổi âm lượng
     * tại chỗ không làm gói "khác"); không có nhạc, không có giờ tạo (để so dấu).
     */
    fun snapshot(ctx: Context): JSONObject {
        val db = AppDb.get(ctx).openHelper.readableDatabase
        val data = JSONObject()
        REMOTE_TABLES.forEach { t -> data.put(t, rows(db.query("SELECT * FROM `$t`"))) }
        data.put("prefs", JSONObject(Prefs(ctx).exportMap().filterKeys { it !in REMOTE_KEEP_PREFS }))
        return data.put("schema", SCHEMA)
    }

    /** Dấu của gói (SHA-256): đổi khi chương trình, chuông, khóa, nhạc hay cài đặt đổi; không đổi khi chỉ vị trí phát đổi. */
    fun snapshotHash(data: JSONObject): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        md.update(data.toString().toByteArray(Charsets.UTF_8))
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Nén gói để gửi (gzip rồi base64, thường 10–30 KB). */
    fun pack(data: JSONObject): String {
        val bo = java.io.ByteArrayOutputStream()
        java.util.zip.GZIPOutputStream(bo).use { it.write(data.toString().toByteArray(Charsets.UTF_8)) }
        return android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP)
    }

    fun unpack(s: String): JSONObject {
        val raw = android.util.Base64.decode(s, android.util.Base64.NO_WRAP)
        val text = java.util.zip.GZIPInputStream(raw.inputStream()).use { it.readBytes() }.toString(Charsets.UTF_8)
        return JSONObject(text)
    }

    /**
     * Áp dụng gói từ Bell Remote: thay chương trình, chuông, khóa và danh sách nhạc như khôi phục, **giữ phần riêng của máy**:
     * vị trí phát, Lịch sử, file nhạc, cài đặt riêng ([REMOTE_KEEP_PREFS]), mật khẩu. Không sao lưu trước (quyết định 7).
     * Gói sai dạng hoặc từ app mới hơn thì báo lỗi, dữ liệu giữ nguyên.
     */
    fun applySnapshot(ctx: Context, data: JSONObject) {
        if (data.optInt("schema", 0) !in 8..SCHEMA) throw IllegalArgumentException("schema")
        if (!data.has("program") || !data.has("bell") || !data.has("ringtone")) throw IllegalArgumentException("thiếu dữ liệu")
        val db = AppDb.get(ctx).openHelper.writableDatabase
        db.beginTransaction()
        try {
            listOf("bell", "course_run", "program", "ringtone").forEach { db.execSQL("DELETE FROM `$it`") }
            insertTables(db, data, REMOTE_TABLES)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        data.optJSONObject("prefs")?.let { o ->
            val m = HashMap<String, Any?>()
            o.keys().forEach { k -> if (k !in REMOTE_KEEP_PREFS) m[k] = o.get(k).let { v -> if (v is JSONArray) List(v.length()) { i -> v.get(i) } else v } }
            Prefs(ctx).importMap(m)
        }
    }

    /** Trước khi xóa nhạc của máy: file nhạc tự thêm nào trùng mã băm bài cloud trong file thì đổi tên thành file bài kho để giữ lại. */
    private fun keepMatchingOwn(ctx: Context, data: JSONObject) {
        val arr = data.optJSONArray("ringtone") ?: return
        val keys = (0 until arr.length()).mapNotNull { arr.getJSONObject(it).optString("remoteKey").takeIf { k -> k.startsWith(Library.OWN_PREFIX) } }
            .associateBy { it.removePrefix(Library.OWN_PREFIX).substringBefore('.') }
        if (keys.isEmpty()) return
        ownMusic(ctx).forEach { f ->
            val k = runCatching { keys[Library.sha256(f)] }.getOrNull() ?: return@forEach
            val dest = Library.file(ctx, k)
            if (!dest.exists()) f.renameTo(dest)
        }
    }

    /** Dòng nhạc có đường dẫn kho/cloud mà file bài đã có trên máy: trỏ dòng về file đó. */
    private fun relinkLibrary(ctx: Context) {
        val db = AppDb.get(ctx).openHelper.writableDatabase
        val fix = ArrayList<Pair<Long, String>>()
        db.query("SELECT id, remoteKey FROM ringtone WHERE remoteKey IS NOT NULL").use { c ->
            while (c.moveToNext()) {
                val key = c.getString(1)
                if (Library.file(ctx, key).exists()) fix += c.getLong(0) to "file:" + Library.fileName(key)
            }
        }
        fix.forEach { (id, u) -> db.execSQL("UPDATE ringtone SET uri = ? WHERE id = ?", arrayOf<Any>(u, id)) }
    }

    /**
     * Tự sao lưu vào thư mục đã chọn. Chỉ lưu bản mới khi dữ liệu khác bản gần nhất; giữ [AUTO_KEEP] bản mới nhất (bản 1.3.1,
     * mục 13; bản 1.2 không giới hạn). Trả về lỗi (lời thường) hoặc null.
     */
    fun auto(ctx: Context): String? {
        val p = Prefs(ctx)
        val tree = p.backupTreeUri
        // Lần 4f: mọi lỗi (kể cả chưa chọn thư mục, không mở được thư mục) đều ghi vào lastBackupError để Quản trị hiện ra;
        // trước đây hai lỗi này trả về sớm nên không được ghi.
        return try {
            val dir = if (tree.isEmpty()) null else DocumentFile.fromTreeUri(ctx, Uri.parse(tree))
            when {
                tree.isEmpty() -> tr("Chưa chọn thư mục sao lưu", "No backup folder chosen")
                dir == null -> tr("Không mở được thư mục sao lưu", "Cannot open the backup folder")
                else -> autoInto(ctx, dir)
            }
        } catch (e: Exception) {
            tr("Sao lưu lỗi: ", "Backup failed: ") + (e.message ?: e.javaClass.simpleName)
        }.also { p.lastBackupError = it.orEmpty() }
    }

    internal fun autoInto(ctx: Context, dir: DocumentFile, now: Long = System.currentTimeMillis()): String? {
        val p = Prefs(ctx)
        if (!dir.canWrite()) return tr("App không còn được ghi vào thư mục sao lưu. Vào Cài đặt chọn lại thư mục.", "The app can no longer write to the backup folder. Choose the folder again in Settings.")
        val hash = fingerprint(ctx)
        if (hash == p.lastBackupHash && autoFiles(dir).isNotEmpty()) return null
        val f = dir.createFile("application/zip", fileName(now)) ?: return tr("Không tạo được file trong thư mục sao lưu", "Cannot create a file in the backup folder")
        exportTo(ctx, f.uri)
        p.lastBackupHash = hash
        // Bản cũ quá [AUTO_KEEP] thì xóa (chỉ bản tự sao lưu trong thư mục này; bản giữ trong app nằm chỗ khác).
        autoFiles(dir).drop(AUTO_KEEP).forEach { runCatching { it.delete() } }
        return null
    }

    private fun autoFiles(dir: DocumentFile) =
        dir.listFiles().filter { it.name?.startsWith(PREFIX) == true && it.name?.endsWith(".zip") == true }.sortedByDescending { it.name }

    /**
     * [local]: bản app tự giữ trong bộ nhớ riêng trước khi cài từ cloud hoặc trước khi khôi phục (không nằm trong thư mục
     * tự sao lưu). [beforeRestore]: bản giữ trước khi nhập file hoặc khôi phục (rà soát thu5, A3).
     */
    data class AutoItem(val uri: Uri, val name: String, val at: Long, val size: Long, val local: Boolean = false) {
        val beforeRestore get() = local && name.endsWith(Backup.RESTORE_SUFFIX)
    }

    /** Các bản tự sao lưu: trong thư mục đã chọn và bản giữ trong app trước khi cài từ cloud, mới nhất trước. */
    fun autoList(ctx: Context): List<AutoItem> {
        val tree = Prefs(ctx).backupTreeUri
        val folder = if (tree.isEmpty()) emptyList() else try {
            DocumentFile.fromTreeUri(ctx, Uri.parse(tree))?.let { autoList(it) }.orEmpty()
        } catch (e: Exception) {
            emptyList()
        }
        val local = localFiles(ctx).map { AutoItem(Uri.fromFile(it), it.name, it.lastModified(), it.length(), local = true) }
        return (folder + local).sortedByDescending { it.at }
    }

    // ───────── Bản giữ trong app trước khi cài từ cloud (rà soát 17/12/2026, mục 2, anh chốt) ─────────

    /** Giữ tối đa chừng này bản mới nhất. */
    const val LOCAL_KEEP = 3

    fun localDir(ctx: Context) = File(ctx.filesDir, "truoc-cai-cloud")

    private fun localFiles(ctx: Context): List<File> =
        localDir(ctx).listFiles()?.filter { it.isFile && it.name.startsWith(PREFIX) && it.name.endsWith(".zip") }.orEmpty().sortedByDescending { it.name }

    /**
     * Trước khi cài bản từ cloud: lưu toàn bộ dữ liệu đang có (như Xuất sao lưu, kèm nhạc tự thêm) vào bộ nhớ riêng của app,
     * không cần thư mục tự sao lưu. Đọc lại file vừa ghi để chắc dùng được. Lỗi (đầy bộ nhớ...) thì ném lỗi để không cài.
     */
    fun keepBeforeCloud(ctx: Context, now: Long = System.currentTimeMillis()): File = keepLocal(ctx, now, restore = false, prune = true)

    /** Đuôi tên bản giữ trước khi nhập file hoặc khôi phục. */
    const val RESTORE_SUFFIX = "-khoiphuc.zip"

    /**
     * Nhập file sao lưu hoặc khôi phục một bản (rà soát thu5, A3): trước khi thay, giữ dữ liệu đang có trong bộ nhớ riêng
     * của app như khi cài từ cloud; không giữ được thì không nhập. Bản đang khôi phục không bị dọn mất giữa chừng.
     */
    fun restore(ctx: Context, uri: Uri, now: Long = System.currentTimeMillis()) {
        try {
            keepLocal(ctx, now, restore = true, prune = false)
        } catch (e: Exception) {
            throw java.io.IOException(tr("Không lưu được bản dữ liệu đang có nên chưa nhập. ", "Could not save the current data, so nothing was imported. ") + (e.message ?: ""))
        }
        try {
            importFrom(ctx, uri)
        } finally {
            localFiles(ctx).drop(LOCAL_KEEP).forEach { it.delete() }
        }
    }

    private fun keepLocal(ctx: Context, now: Long, restore: Boolean, prune: Boolean): File {
        val dir = localDir(ctx).apply { mkdirs() }
        // Tên có cả giây: hai lần cài trong cùng một phút không ghi đè bản trước.
        val dest = File(dir, PREFIX + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now)) + if (restore) RESTORE_SUFFIX else ".zip")
        val tmp = File(dir, dest.name + ".tmp")
        try {
            tmp.outputStream().use { write(ctx, it) }
            tmp.inputStream().use { load(ctx, it) }.music.deleteRecursively()
            dest.delete()
            if (!tmp.renameTo(dest)) throw java.io.IOException(tr("Không lưu được file", "Could not save the file"))
        } catch (e: Exception) {
            tmp.delete()
            throw e
        }
        if (prune) localFiles(ctx).drop(LOCAL_KEEP).forEach { it.delete() }
        return dest
    }

    internal fun autoList(dir: DocumentFile): List<AutoItem> =
        autoFiles(dir).map { AutoItem(it.uri, it.name.orEmpty(), it.lastModified(), it.length()) }

    /** Số bản và tổng dung lượng, hiện ở Quản trị. */
    fun usageText(list: List<AutoItem>): String {
        val mb = list.sumOf { it.size } / 1_048_576.0
        return tr("%d bản · %s MB", "%d copies · %s MB").format(list.size, String.format(java.util.Locale.getDefault(), "%.1f", mb))
    }

    /** Xóa một bản tự sao lưu (Quản trị). */
    fun deleteAuto(ctx: Context, item: AutoItem): Boolean =
        try {
            if (item.local) item.uri.path?.let { File(it).delete() } == true
            else DocumentFile.fromSingleUri(ctx, item.uri)?.delete() == true
        } catch (e: Exception) { false }

    fun folderLabel(ctx: Context): String {
        val tree = Prefs(ctx).backupTreeUri
        if (tree.isEmpty()) return tr("Chưa chọn", "Not chosen")
        return try {
            val id = android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(tree))
            id.substringAfter(':', id).ifEmpty { tr("Bộ nhớ máy", "Phone storage") }.let { tr("Bộ nhớ máy/$it", "Phone storage/$it") }
        } catch (e: Exception) {
            tr("Thư mục đã chọn", "Chosen folder")
        }
    }
}
