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
    /** 4: chương trình có ngày bắt đầu khóa (startIndex, startPinned) và loại Thiền chung (groupSit). */
    private const val SCHEMA = 4
    private val TABLES = listOf("ringtone", "program", "bell", "course_run")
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

    /** Dữ liệu cần sao lưu (bảng và cài đặt), chưa kèm giờ xuất. */
    private fun content(ctx: Context): JSONObject {
        val db = AppDb.get(ctx).openHelper.readableDatabase
        val data = JSONObject()
        TABLES.forEach { t -> data.put(t, rows(db.query("SELECT * FROM `$t`"))) }
        data.put("prefs", JSONObject(Prefs(ctx).exportMap()))
        return data
    }

    /** Dấu nội dung (bảng, cài đặt, tên và cỡ file nhạc): giống bản trước thì không cần lưu bản mới. */
    fun fingerprint(ctx: Context): String {
        val music = RingService.musicDir(ctx).listFiles()?.filter { it.isFile }?.sortedBy { it.name }
            ?.joinToString("|") { "${it.name}:${it.length()}" }.orEmpty()
        val md = java.security.MessageDigest.getInstance("SHA-256")
        md.update(content(ctx).toString().toByteArray(Charsets.UTF_8))
        md.update(music.toByteArray(Charsets.UTF_8))
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun write(ctx: Context, out: OutputStream) {
        val data = content(ctx)
            .put("schema", SCHEMA)
            .put("app", BuildConfig.VERSION_NAME)
            .put("createdAt", System.currentTimeMillis())
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(data.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            RingService.musicDir(ctx).listFiles()?.filter { it.isFile }?.forEach { f ->
                zip.putNextEntry(ZipEntry("nhac/" + f.name))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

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

    private fun load(ctx: Context, input: InputStream): Loaded {
        val tmp = File(ctx.cacheDir, "nhap-" + System.currentTimeMillis()).apply { mkdirs() }
        var data: JSONObject? = null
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

    /** Thay toàn bộ dữ liệu hiện có bằng nội dung file. */
    fun importFrom(ctx: Context, uri: Uri) {
        val l = ctx.contentResolver.openInputStream(uri)?.use { load(ctx, it) } ?: throw IllegalStateException(tr("Không mở được file", "Could not open the file"))
        try {
            val db = AppDb.get(ctx).openHelper.writableDatabase
            db.beginTransaction()
            try {
                listOf("bell", "course_run", "program", "ringtone").forEach { db.execSQL("DELETE FROM `$it`") }
                TABLES.forEach { t ->
                    val cols = columns(db, t)
                    val arr = l.data.optJSONArray(t) ?: JSONArray()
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
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            val dir = RingService.musicDir(ctx)
            dir.listFiles()?.forEach { it.delete() }
            l.music.listFiles()?.forEach { f -> f.copyTo(File(dir, f.name), overwrite = true) }
            l.data.optJSONObject("prefs")?.let { o ->
                val m = HashMap<String, Any?>()
                o.keys().forEach { k -> m[k] = o.get(k).let { v -> if (v is JSONArray) List(v.length()) { i -> v.get(i) } else v } }
                Prefs(ctx).importMap(m)
                vn.chuongthien.app.ui.TextSize.load(ctx)
            }
        } finally {
            l.music.deleteRecursively()
        }
    }

    /** Tự sao lưu vào thư mục đã chọn, giữ 7 bản gần nhất. Trả về lỗi (lời thường) hoặc null. */
    fun auto(ctx: Context): String? {
        val p = Prefs(ctx)
        val tree = p.backupTreeUri
        if (tree.isEmpty()) return tr("Chưa chọn thư mục sao lưu", "No backup folder chosen")
        return try {
            val dir = DocumentFile.fromTreeUri(ctx, Uri.parse(tree)) ?: return tr("Không mở được thư mục sao lưu", "Cannot open the backup folder")
            if (!dir.canWrite()) return tr("App không còn được ghi vào thư mục sao lưu. Vào Cài đặt chọn lại thư mục.", "The app can no longer write to the backup folder. Choose the folder again in Settings.")
            val hash = fingerprint(ctx)
            val hasOld = dir.listFiles().any { it.name?.startsWith(PREFIX) == true && it.name?.endsWith(".zip") == true }
            if (hash == p.lastBackupHash && hasOld) return null.also { p.lastBackupError = "" }
            val f = dir.createFile("application/zip", fileName()) ?: return tr("Không tạo được file trong thư mục sao lưu", "Cannot create a file in the backup folder")
            exportTo(ctx, f.uri)
            p.lastBackupHash = hash
            dir.listFiles().filter { it.name?.startsWith(PREFIX) == true && it.name?.endsWith(".zip") == true }
                .sortedByDescending { it.name }
                .drop(7)
                .forEach { it.delete() }
            null
        } catch (e: Exception) {
            tr("Sao lưu lỗi: ", "Backup failed: ") + (e.message ?: e.javaClass.simpleName)
        }.also { p.lastBackupError = it.orEmpty() }
    }

    data class AutoItem(val uri: Uri, val name: String, val at: Long, val size: Long)

    /** Các bản tự sao lưu trong thư mục đã chọn, mới nhất trước (tối đa 7). */
    fun autoList(ctx: Context): List<AutoItem> {
        val tree = Prefs(ctx).backupTreeUri
        if (tree.isEmpty()) return emptyList()
        return try {
            val dir = DocumentFile.fromTreeUri(ctx, Uri.parse(tree)) ?: return emptyList()
            dir.listFiles().filter { it.name?.startsWith(PREFIX) == true && it.name?.endsWith(".zip") == true }
                .sortedByDescending { it.name }
                .take(7)
                .map { AutoItem(it.uri, it.name.orEmpty(), it.lastModified(), it.length()) }
        } catch (e: Exception) {
            emptyList()
        }
    }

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
