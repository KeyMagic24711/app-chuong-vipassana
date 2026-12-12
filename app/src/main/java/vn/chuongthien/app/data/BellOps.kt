package vn.chuongthien.app.data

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

    /** Chỉ ngày [day]: chép Chế độ mặc định thành bản riêng của ngày đó rồi sửa trên bản riêng. */
    suspend fun onlyDay(ctx: Context, day: Long, old: Bell?, new: Bell?) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            val (prog, map) = Courses.overrideFor(ctx, day)
            val oldId = old?.let { map[it.id] ?: it.id.takeIf { _ -> it.programId == prog.id } }
            when {
                new == null -> oldId?.let { id -> db.bells().get(id)?.let { db.bells().delete(it) } }
                oldId == null -> db.bells().insert(new.copy(id = 0, programId = prog.id, day = 0))
                else -> db.bells().update(new.copy(id = oldId, programId = prog.id, day = 0))
            }
        }
    }

    /** Khóa đang chạy, lưu cả chương trình gốc: sửa bản chạy riêng, rồi sửa chuông tương ứng trong chương trình gốc. */
    suspend fun runAndOriginal(ctx: Context, copy: Program, old: Bell?, new: Bell?) {
        val db = AppDb.get(ctx)
        val origId = copy.runOf ?: return direct(ctx, old, new)
        db.withTransaction {
            direct(ctx, old, new)
            val day = (new ?: old)!!.day
            val match = old?.let { o ->
                db.bells().day(origId, day).firstOrNull {
                    it.hour == o.hour && it.minute == o.minute && it.name == o.name && it.ringtoneId == o.ringtoneId
                }
            }
            when {
                new == null -> match?.let { db.bells().delete(it) }
                match == null -> db.bells().insert(new.copy(id = 0, programId = origId))
                else -> db.bells().update(new.copy(id = match.id, programId = origId))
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
}
