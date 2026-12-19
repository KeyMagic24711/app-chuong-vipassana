package vn.chuongthien.app

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Undo
import java.io.File
import kotlin.random.Random

/** Bản 1.3.1, Bước 3: nhạc và nhập sao lưu (mục 14, 15, 16, 24 trong `ban-giao/KE-HOACH-v1.3.1.md`). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class NhacSaoLuuTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)
    private val dir get() = RingService.musicDir(ctx)
    private val made = mutableListOf<File>()

    @Before fun vi() = Lang.set(ctx, Lang.VI)

    @After fun clean() = runBlocking<Unit> {
        db.ringtones().all().filter { it.uri.startsWith("file:t131_") }.forEach { BellOps.deleteRingtone(ctx, it) }
        db.bells().all().filter { it.name.startsWith("Chuông thử 1.3.1") }.forEach { db.bells().delete(it) }
        dir.listFiles()?.filter { it.name.startsWith("t131_") }?.forEach { it.delete() }
        made.forEach { it.deleteRecursively() }
        Undo.clean(ctx)
    }

    /** Nhạc tự thêm có file trong thư mục nhạc, một chuông dùng nhạc này. */
    private suspend fun addOwn(name: String, bytes: ByteArray): Ringtone {
        val f = File(dir, "t131_" + name.replace(' ', '_') + ".mp3").apply { writeBytes(bytes) }
        val r = Ringtone(name = name, uri = "file:" + f.name, durationMs = 5000)
        val saved = r.copy(id = db.ringtones().insert(r))
        db.bells().insert(Bell(hour = 4, minute = 30, name = "Chuông thử 1.3.1 $name", ringtoneId = saved.id))
        return saved
    }

    // ───────── Mục 14 ─────────

    /**
     * Thư mục tạm của Hoàn tác nằm cùng vùng lưu trữ với thư mục nhạc (trước đây ở `cacheDir`, máy mã hóa theo file không
     * đổi chỗ được nên file bị xóa luôn). Xóa nhạc rồi Hoàn tác: file còn, chuông dùng lại đúng bài.
     */
    @Test fun undoDeleteSoundKeepsTheFile() = runBlocking<Unit> {
        assertEquals(dir.parentFile, Undo.undoDir(ctx).parentFile)
        val bytes = Random(1).nextBytes(2048)
        val r = addOwn("Bài hoàn tác", bytes)
        val f = BellOps.musicFile(ctx, r)!!
        val snap = Undo.deleteSound(ctx, r)!!
        assertFalse(f.exists())
        assertNull(db.ringtones().all().firstOrNull { it.id == r.id })
        Undo.restoreSound(ctx, snap)
        assertTrue(f.exists())
        assertArrayEquals(bytes, f.readBytes())
        assertEquals(r.id, db.bells().all().single { it.name == "Chuông thử 1.3.1 Bài hoàn tác" }.ringtoneId)
        assertTrue(Undo.undoDir(ctx).listFiles().orEmpty().isEmpty())
    }

    /** Không chép được sang chỗ mới thì bản gốc còn nguyên (không xóa trước khi chép xong). */
    @Test fun moveFileKeepsTheSourceWhenCopyFails() {
        val base = File(ctx.dps().filesDir, "t131-move").apply { mkdirs() }.also { made += it }
        val src = File(base, "a.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        // Đích là thư mục có file bên trong: không đổi chỗ được, cũng không chép đè được.
        val busy = File(base, "dich").apply { mkdirs(); resolve("x").writeText("x") }
        assertFalse(BellOps.moveFile(src, busy))
        assertTrue(src.exists())
        val ok = File(base, "con/b.mp3")
        assertTrue(BellOps.moveFile(src, ok))
        assertFalse(src.exists())
        assertArrayEquals(byteArrayOf(1, 2, 3), ok.readBytes())
    }

    // ───────── Mục 15 ─────────

    /** Nhập file sao lưu mà nhạc trong file chép lỗi giữa chừng (file hỏng, hết chỗ): không nhập, dữ liệu cũ còn nguyên. */
    @Test fun importKeepsOldDataWhenMusicCannotBeCopied() = runBlocking<Unit> {
        addOwn("Bài trong sao lưu", Random(2).nextBytes(200_000))
        val full = java.io.ByteArrayOutputStream().also { Backup.write(ctx, it) }.toByteArray()
        // Cắt file ở giữa phần nhạc (nhạc ngẫu nhiên nên không nén được, nằm sau data.json).
        val broken = File(ctx.cacheDir, "t131-hong.zip").apply { writeBytes(full.copyOf(full.size / 2)) }.also { made += it }
        addOwn("Bài thêm sau", Random(3).nextBytes(1000))
        val before = db.ringtones().all() to db.bells().all()
        val files = dir.listFiles().orEmpty().map { it.name }.toSet()
        val e = runCatching { Backup.importFrom(ctx, Uri.fromFile(broken)) }.exceptionOrNull()
        assertNotNull(e)
        assertTrue(e!!.message, e.message!!.contains("Dữ liệu đang có giữ nguyên"))
        assertEquals(before, db.ringtones().all() to db.bells().all())
        assertEquals(files, dir.listFiles().orEmpty().map { it.name }.toSet())
        assertTrue(ctx.dps().filesDir.listFiles().orEmpty().none { it.name.startsWith("nhap-") })
    }

    /** Nhập file sao lưu tốt: nhạc về đúng thư mục nhạc, không còn chỗ giải nén tạm. */
    @Test fun importMovesMusicIntoPlace() = runBlocking<Unit> {
        val bytes = Random(4).nextBytes(5000)
        val r = addOwn("Bài nhập lại", bytes)
        val zip = File(ctx.cacheDir, "t131-tot.zip").also { made += it }
        zip.outputStream().use { Backup.write(ctx, it) }
        BellOps.musicFile(ctx, r)!!.delete()
        Backup.importFrom(ctx, Uri.fromFile(zip))
        assertArrayEquals(bytes, BellOps.musicFile(ctx, db.ringtones().all().single { it.name == "Bài nhập lại" })!!.readBytes())
        assertTrue(ctx.dps().filesDir.listFiles().orEmpty().none { it.name.startsWith("nhap-") })
    }

    // ───────── Mục 16 ─────────

    /** Thêm file giống hệt nhạc đã có thì nhận ra (so nội dung, không so tên); cùng dung lượng khác nội dung thì không. */
    @Test fun sameSoundIsFoundByContent() = runBlocking<Unit> {
        val bytes = Random(5).nextBytes(4096)
        val old = addOwn("Chuông sáng", bytes)
        val copy = File(dir, "t131_ten_khac.mp3").apply { writeBytes(bytes) }
        assertEquals(old.id, BellOps.sameSound(ctx, copy)?.id)
        val other = File(dir, "t131_khac.mp3").apply { writeBytes(Random(6).nextBytes(4096)) }
        assertNull(BellOps.sameSound(ctx, other))
    }

    /** Dọn file nhạc bỏ dở: chỉ xóa file cũ không thuộc nhạc nào; file đang dùng, đang tải, bài kho, file mới thì giữ. */
    @Test fun orphanMusicIsCleanedButUsedFilesStay() = runBlocking<Unit> {
        val now = System.currentTimeMillis()
        val used = BellOps.musicFile(ctx, addOwn("Bài đang dùng", Random(7).nextBytes(100)))!!.apply { setLastModified(now - 3 * 86_400_000L) }
        val old = File(dir, "t131_bo_do.mp3").apply { writeBytes(byteArrayOf(1)); setLastModified(now - 3 * 86_400_000L) }
        val fresh = File(dir, "t131_moi.mp3").apply { writeBytes(byteArrayOf(2)) }
        val part = File(dir, "t131_dang_tai.mp3.part").apply { writeBytes(byteArrayOf(3)); setLastModified(now - 3 * 86_400_000L) }
        val kho = File(dir, "kho_t131.mp3").apply { writeBytes(byteArrayOf(4)); setLastModified(now - 3 * 86_400_000L) }.also { made += it }
        BellOps.cleanOrphanMusic(ctx, now)
        assertFalse(old.exists())
        assertTrue(used.exists())
        assertTrue(fresh.exists())
        assertTrue(part.exists())
        assertTrue(kho.exists())
    }

    // ───────── Mục 24 ─────────

    /** Thông tin file không có thời lượng nhưng phát được: lấy thời lượng bằng cách mở như lúc phát. */
    @Test fun durationFallsBackToThePlayer() {
        val f = File(dir, "t131_khong_thong_tin.mp3").apply { writeBytes(byteArrayOf(0, 1, 2)) }
        val u = Uri.fromFile(f)
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(ctx, u), ShadowMediaPlayer.MediaInfo(4321, 0))
        assertEquals(4321L, Maint.playableDuration(ctx, u))
    }
}
