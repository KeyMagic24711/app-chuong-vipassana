package vn.chuongthien.app.data

import vn.chuongthien.app.alarm.RingService
import java.io.File
import android.content.Context
import androidx.room.withTransaction

/** Ghi thay đổi một chuông theo phạm vi đã chọn. [old] null là thêm mới, [new] null là xóa. */
object BellOps {
    /**
     * Ghi thẳng vào chương trình của chuông. Mục 7 (bản 1.3.1): JSON lưu không có vị trí phát; vị trí người dùng chọn tay
     * ở màn sửa (khác lúc mở màn, [old]) ghi vào [PlayPos].
     */
    suspend fun direct(ctx: Context, old: Bell?, new: Bell?) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            when {
                new == null -> old?.let { db.bells().delete(it) }
                else -> {
                    val clean = new.copy(parts = PlayPos.strip(new.parts))
                    val id = if (old == null || new.id == 0L) db.bells().insert(clean.copy(id = 0)) else { db.bells().update(clean); new.id }
                    PlayPos.keepChosen(db, old, new.copy(id = id))
                }
            }
        }
    }

    private val AUTO_NAME = Regex("(Chuông|Bell) (\\d{2}):(\\d{2})")

    /**
     * Tên tự đặt khi để trống ô Tên. Bản 1.3.1 (mục 5): "Chuông" (hoặc "Bell" khi app chạy tiếng Anh), không kèm giờ;
     * tên dạng cũ "Chuông 05:30" / "Bell 05:30" cũng tính là tên tự đặt (gõ tay đúng dạng này cũng vậy).
     */
    fun isAutoName(name: String): Boolean = name.trim().let { it == "Chuông" || it == "Bell" || AUTO_NAME.matches(it) }

    /**
     * Mục 5 (bản 1.3.1): tên dạng cũ "Chuông HH:MM" / "Bell HH:MM" đổi thành "Chuông" / "Bell"; đổi giờ không còn đổi tên.
     * Không đổi cấu trúc dữ liệu; chạy cùng việc dọn dẹp hằng ngày và lúc mở app. Trả về số chuông đã sửa.
     */
    suspend fun fixAutoNames(ctx: Context): Int {
        val db = AppDb.get(ctx)
        var n = 0
        db.withTransaction {
            db.bells().all().forEach { b ->
                val m = AUTO_NAME.matchEntire(b.name.trim()) ?: return@forEach
                db.bells().update(b.copy(name = m.groupValues[1])); n++
            }
        }
        return n
    }

    /** Xóa nhạc chuông [id]: chuông nào dùng thì đổi sang [replacement]. */
    suspend fun replaceRingtone(ctx: Context, id: Long, replacement: Long) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            db.bells().all().filter { it.ringtoneId == id }.forEach { db.bells().update(it.copy(ringtoneId = replacement)) }
            db.bells().withParts().forEach { b ->
                val e = Ext.parse(b.parts) ?: return@forEach
                if (e.uses(id)) db.bells().update(b.copy(parts = e.replaceRingtone(id, replacement).toJson()))
            }
        }
    }

    suspend fun usesRingtone(ctx: Context, id: Long): Int {
        val db = AppDb.get(ctx)
        return db.bells().countUsing(id) + db.bells().withParts().count { Ext.parse(it.parts)?.uses(id) == true }
    }

    /** Xóa nhạc chuông người dùng đã thêm: chuông đang dùng nó chuyển sang 1 tiếng chuông, rồi xóa file. Nhạc có sẵn thì không xóa. */
    /** Xóa nhạc đã thêm; [deleteFile] = false thì để file lại (Hoàn tác chưa chuyển được file đi, mục 14). */
    suspend fun deleteRingtone(ctx: Context, r: Ringtone, deleteFile: Boolean = true): Boolean {
        if (r.builtIn) return false
        val db = AppDb.get(ctx)
        val fallback = db.ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }?.id ?: 0
        replaceRingtone(ctx, r.id, fallback)
        db.ringtones().delete(r)
        if (deleteFile) {
            musicFile(ctx, r)?.delete()
            Library.deleteEncMeta(ctx, r.uri)
        }
        return true
    }

    /**
     * Chuyển file [from] sang [to]. Không đổi chỗ được (khác vùng lưu trữ) thì chép rồi mới xóa bản gốc; chép lỗi thì bản
     * gốc còn nguyên. Trả về true nếu file đã ở [to] (mục 14).
     */
    fun moveFile(from: File, to: File): Boolean {
        if (!from.exists()) return false
        to.parentFile?.mkdirs()
        if (from.renameTo(to)) return true
        return try {
            from.copyTo(to, overwrite = true)
            from.delete()
            true
        } catch (e: Exception) {
            to.delete()
            false
        }
    }

    /** Sửa nhạc chuông đã thêm: đổi tên, và nếu có [file] mới thì thay file (giữ id nên các chuông đang dùng tự đổi theo), xóa file cũ. */
    suspend fun updateRingtone(ctx: Context, r: Ringtone, name: String, file: Ringtone? = null) {
        if (r.builtIn) return
        // Thay file nhạc tự thêm đã có trên cloud: thành nhạc riêng của máy (lần đẩy cloud sau sẽ đẩy file mới, Q11).
        val key = if (file != null && r.remoteKey?.startsWith(Library.OWN_PREFIX) == true) null else r.remoteKey
        AppDb.get(ctx).ringtones().update(if (file == null) r.copy(name = name) else r.copy(name = name, uri = file.uri, durationMs = file.durationMs, remoteKey = key))
        if (file != null && file.uri != r.uri) musicFile(ctx, r)?.delete()
    }

    /** Mã băm SHA-256 của file. */
    fun sha256(f: File): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { ins ->
            val buf = ByteArray(64 * 1024)
            while (true) { val n = ins.read(buf); if (n < 0) break; md.update(buf, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Nhạc trong app có file giống hệt [f] (so dung lượng trước, trùng dung lượng mới so mã băm), hoặc null. Dùng để cảnh
     * báo khi thêm nhạc trùng (mục 16, hộp M6); không so tên.
     */
    suspend fun sameSound(ctx: Context, f: File): Ringtone? {
        val len = f.length()
        val cands = AppDb.get(ctx).ringtones().all().mapNotNull { r ->
            musicFile(ctx, r)?.takeIf { it.exists() && it.absolutePath != f.absolutePath && it.length() == len }?.let { r to it }
        }
        if (cands.isEmpty()) return null
        val h = sha256(f)
        return cands.firstOrNull { sha256(it.second) == h }?.first
    }

    /**
     * Dọn file trong thư mục nhạc không thuộc nhạc chuông nào (bỏ dở khi thêm, chọn lại file rồi thoát app…), mục 16.
     * Bỏ qua file đang tải (`.part`), bài kho và file mới trong [keepMs] gần đây (có thể đang chờ đặt tên). Trả về số file đã xóa.
     */
    suspend fun cleanOrphanMusic(ctx: Context, now: Long = System.currentTimeMillis(), keepMs: Long = 24 * 3600_000L): Int {
        val used = AppDb.get(ctx).ringtones().all().mapNotNull { r -> r.uri.takeIf { it.startsWith("file:") }?.removePrefix("file:") }.toSet()
        var n = 0
        RingService.musicDir(ctx).listFiles()?.forEach { f ->
            if (!f.isFile || f.name in used || f.name.endsWith(".part") || Library.isLibraryFile(f.name)) return@forEach
            if (now - f.lastModified() < keepMs) return@forEach
            if (f.delete()) n++
        }
        return n
    }

    /** File riêng trong app của nhạc đã thêm (null nếu là nhạc có sẵn). */
    fun musicFile(ctx: Context, r: Ringtone): File? =
        if (r.uri.startsWith("file:")) File(RingService.musicDir(ctx), r.uri.removePrefix("file:")) else null
}
