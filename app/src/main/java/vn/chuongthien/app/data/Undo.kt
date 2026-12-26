package vn.chuongthien.app.data

import android.content.Context
import androidx.room.withTransaction
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.dps
import java.io.File

/**
 * Hoàn tác việc xóa (thanh "Đã xóa … · Hoàn tác" khoảng 5 giây).
 * Xóa làm thật ngay (chuông bị hủy hẹn ngay); trước khi xóa chụp lại đúng các dòng sẽ mất, Hoàn tác chèn lại y như cũ
 * (cùng id, cùng chương trình, ngày, liên kết) rồi hẹn lại chuông. Không bấm Hoàn tác thì xóa là xong.
 */
object Undo {
    /** Chuông đã xóa: chèn lại đúng dòng cũ. */
    suspend fun restoreBell(ctx: Context, b: Bell) {
        // Chuông có thể chụp từ màn đã đọc vị trí phát; vị trí vẫn còn trong bảng riêng theo id cũ (mục 7).
        AppDb.get(ctx).bells().insert(b.copy(parts = PlayPos.strip(b.parts)))
    }

    data class ProgramSnap(val program: Program, val bells: List<Bell>, val wasDefault: Boolean, val anchor: Long)

    suspend fun snapProgram(ctx: Context, p: Program): ProgramSnap {
        val db = AppDb.get(ctx)
        val prefs = Prefs(ctx)
        return ProgramSnap(db.programs().get(p.id) ?: p, db.bells().program(p.id), prefs.defaultProgramId == p.id, prefs.defaultAnchor)
    }

    suspend fun restoreProgram(ctx: Context, s: ProgramSnap) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            db.programs().insert(s.program)
            db.bells().insertAll(s.bells)
        }
        if (s.wasDefault) {
            val prefs = Prefs(ctx)
            prefs.defaultProgramId = s.program.id
            prefs.defaultAnchor = s.anchor
        }
    }

    /** Xóa ngày rồi hoàn tác: đưa chương trình (số ngày, nhãn, ngày bắt đầu khóa) và mọi chuông về như lúc chụp. */
    suspend fun restoreProgramState(ctx: Context, s: ProgramSnap) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            db.bells().deleteProgram(s.program.id)
            // Bản riêng của hôm nay bị bỏ khi đưa vào mẫu khóa hay khôi phục: hoàn tác thì chèn lại (1.6d, E4).
            if (db.programs().get(s.program.id) == null) { if (!s.program.hidden) return@withTransaction; db.programs().insert(s.program) }
            else db.programs().update(s.program)
            db.bells().insertAll(s.bells)
        }
        if (s.wasDefault) Prefs(ctx).defaultAnchor = s.anchor
    }

    /** Dừng khóa rồi hoàn tác: khóa chạy tiếp như trước (bản chạy riêng đã bị dọn thì chèn lại), bỏ dòng Lịch sử "đã dừng". */
    suspend fun restoreStoppedRun(ctx: Context, s: RunSnap) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            s.copy?.let { c -> if (db.programs().get(c.id) == null) { db.programs().insert(c); db.bells().insertAll(s.copyBells) } }
            if (db.runs().get(s.run.id) != null) db.runs().update(s.run) else db.runs().insert(s.run)
            db.history().deleteCourseLogsAfter(s.lastLog)
        }
    }

    data class RunSnap(val run: CourseRun, val copy: Program?, val copyBells: List<Bell>, val lastLog: Long)

    suspend fun snapRun(ctx: Context, r: CourseRun): RunSnap {
        val db = AppDb.get(ctx)
        val run = db.runs().get(r.id) ?: r
        val copy = run.copyId.takeIf { it > 0 }?.let { db.programs().get(it) }
        return RunSnap(run, copy, copy?.let { db.bells().program(it.id) }.orEmpty(), db.history().maxId() ?: 0)
    }

    /** Đổi ngày hiện tại rồi hoàn tác: chỉ trả ngày bắt đầu về như cũ, chuông vừa sửa sau đó vẫn giữ (1.6c, C8). */
    suspend fun restoreDay(ctx: Context, r: CourseRun) {
        val db = AppDb.get(ctx)
        db.withTransaction { db.runs().get(r.id)?.let { db.runs().update(it.copy(startDay = r.startDay)) } }
        Courses.ensureCopies(ctx)
    }

    /** Khóa đang chạy bị xóa rồi hoàn tác: chạy tiếp đúng như trước (cả bản chạy riêng đã sửa), bỏ dòng Lịch sử "đã xóa". */
    suspend fun restoreRun(ctx: Context, s: RunSnap) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            s.copy?.let { db.programs().insert(it); db.bells().insertAll(s.copyBells) }
            db.runs().insert(s.run)
            db.history().deleteCourseLogsAfter(s.lastLog)
        }
    }

    /** [kept]: chỗ file nhạc đang nằm trong lúc chờ Hoàn tác (thư mục tạm, hoặc vẫn ở chỗ cũ nếu không chuyển được). */
    data class SoundSnap(val sound: Ringtone, val bells: List<Bell>, val kept: File?)

    /**
     * Thư mục tạm của Hoàn tác: cùng vùng lưu trữ với thư mục nhạc (`dps().filesDir`). Trước đây nằm ở `cacheDir` (vùng
     * khác) nên trên máy mã hóa theo file không đổi chỗ được, file bị xóa luôn và Hoàn tác mất nhạc (mục 14).
     */
    fun undoDir(ctx: Context): File = File(ctx.dps().filesDir, "undo").apply { mkdirs() }

    /** Xóa nhạc đã thêm nhưng giữ file trong thư mục tạm để còn hoàn tác; [commitSound] xóa hẳn. */
    suspend fun deleteSound(ctx: Context, r: Ringtone): SoundSnap? {
        if (r.builtIn) return null
        val db = AppDb.get(ctx)
        val bells = db.bells().all().filter { it.ringtoneId == r.id || it.parts != null }
        val kept = BellOps.musicFile(ctx, r)?.takeIf { it.exists() }?.let { f ->
            val tmp = undoDir(ctx).resolve(f.name)
            if (BellOps.moveFile(f, tmp)) tmp else f
        }
        BellOps.deleteRingtone(ctx, r, deleteFile = kept == null)
        return SoundSnap(r, bells, kept)
    }

    suspend fun restoreSound(ctx: Context, s: SoundSnap) {
        val db = AppDb.get(ctx)
        s.kept?.let { f -> BellOps.musicFile(ctx, s.sound)?.let { if (it != f) BellOps.moveFile(f, it) } }
        db.withTransaction {
            db.ringtones().insert(s.sound)
            s.bells.forEach { db.bells().update(it) }
        }
    }

    fun commitSound(s: SoundSnap) {
        s.kept?.delete()
    }

    /** Dọn file tạm còn sót (app bị tắt giữa lúc đang chờ hoàn tác), cả thư mục tạm cũ trong `cacheDir` của bản trước. */
    fun clean(ctx: Context) {
        undoDir(ctx).listFiles()?.forEach { it.delete() }
        try { File(ctx.cacheDir, "undo").deleteRecursively() } catch (_: Exception) {}
    }
}
