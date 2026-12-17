package vn.chuongthien.app.data

import vn.chuongthien.app.alarm.RingService
import java.io.File
import android.content.Context
import androidx.room.withTransaction

/** Ghi thay đổi một chuông theo phạm vi đã chọn. [old] null là thêm mới, [new] null là xóa. */
object BellOps {
    /** Ghi thẳng vào chương trình của chuông. */
    suspend fun direct(ctx: Context, old: Bell?, new: Bell?) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            when {
                new == null -> old?.let { db.bells().delete(it) }
                old == null || new.id == 0L -> db.bells().insert(new.copy(id = 0))
                else -> db.bells().update(new)
            }
        }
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
    suspend fun deleteRingtone(ctx: Context, r: Ringtone): Boolean {
        if (r.builtIn) return false
        val db = AppDb.get(ctx)
        val fallback = db.ringtones().all().firstOrNull { it.uri == RingService.FALLBACK_URI }?.id ?: 0
        replaceRingtone(ctx, r.id, fallback)
        db.ringtones().delete(r)
        musicFile(ctx, r)?.delete()
        return true
    }

    /** Sửa nhạc chuông đã thêm: đổi tên, và nếu có [file] mới thì thay file (giữ id nên các chuông đang dùng tự đổi theo), xóa file cũ. */
    suspend fun updateRingtone(ctx: Context, r: Ringtone, name: String, file: Ringtone? = null) {
        if (r.builtIn) return
        // Thay file nhạc tự thêm đã có trên cloud: thành nhạc riêng của máy (lần đẩy cloud sau sẽ đẩy file mới, Q11).
        val key = if (file != null && r.remoteKey?.startsWith(Library.OWN_PREFIX) == true) null else r.remoteKey
        AppDb.get(ctx).ringtones().update(if (file == null) r.copy(name = name) else r.copy(name = name, uri = file.uri, durationMs = file.durationMs, remoteKey = key))
        if (file != null && file.uri != r.uri) musicFile(ctx, r)?.delete()
    }

    /** File riêng trong app của nhạc đã thêm (null nếu là nhạc có sẵn). */
    fun musicFile(ctx: Context, r: Ringtone): File? =
        if (r.uri.startsWith("file:")) File(RingService.musicDir(ctx), r.uri.removePrefix("file:")) else null
}
