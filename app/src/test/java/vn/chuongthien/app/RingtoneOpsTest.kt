package vn.chuongthien.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Ringtone
import java.io.File

/** Nhạc chuông đã thêm: sửa tên/file giữ nguyên chuông đang dùng; xóa thì chuông chuyển sang 1 tiếng chuông; nhạc có sẵn không xóa được. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RingtoneOpsTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db get() = AppDb.get(ctx)

    private suspend fun added(name: String): Pair<Ringtone, File> {
        val f = File(RingService.musicDir(ctx), "1_$name.mp3").apply { writeText("x") }
        val id = db.ringtones().insert(Ringtone(name = name, uri = "file:${f.name}", durationMs = 5000))
        return db.ringtones().all().first { it.id == id } to f
    }

    private suspend fun bellUsing(id: Long): Long {
        val b = db.bells().all().first()
        return db.bells().insert(b.copy(id = 0, ringtoneId = id))
    }

    @Test fun deletingUsedSoundFallsBackToOneStrike() = runBlocking {
        val (r, f) = added("Chuong rieng")
        val bellId = bellUsing(r.id)
        assertEquals(1, BellOps.usesRingtone(ctx, r.id))
        assertTrue(BellOps.deleteRingtone(ctx, r))
        val fallback = db.ringtones().all().first { it.uri == RingService.FALLBACK_URI }
        assertEquals(fallback.id, db.bells().all().first { it.id == bellId }.ringtoneId)
        assertNull(db.ringtones().all().firstOrNull { it.id == r.id })
        assertFalse(f.exists())
    }

    @Test fun builtInSoundCannotBeDeletedOrEdited() = runBlocking {
        val b = db.ringtones().all().first { it.builtIn }
        assertFalse(BellOps.deleteRingtone(ctx, b))
        BellOps.updateRingtone(ctx, b, "Doi ten")
        assertEquals(b, db.ringtones().all().first { it.id == b.id })
    }

    @Test fun replacingFileKeepsBellsAndRemovesOldFile() = runBlocking {
        val (r, oldFile) = added("Cu")
        val bellId = bellUsing(r.id)
        val newFile = File(RingService.musicDir(ctx), "2_Moi.mp3").apply { writeText("y") }
        BellOps.updateRingtone(ctx, r, "Moi", Ringtone(name = "Moi", uri = "file:${newFile.name}", durationMs = 9000))
        val now = db.ringtones().all().first { it.id == r.id }
        assertEquals("Moi", now.name)
        assertEquals("file:${newFile.name}", now.uri)
        assertEquals(9000L, now.durationMs)
        assertEquals(r.id, db.bells().all().first { it.id == bellId }.ringtoneId)
        assertFalse(oldFile.exists())
        assertTrue(newFile.exists())
    }

    @Test fun renameOnlyKeepsFile() = runBlocking {
        val (r, f) = added("Ten cu")
        BellOps.updateRingtone(ctx, r, "Ten moi")
        assertEquals("Ten moi", db.ringtones().all().first { it.id == r.id }.name)
        assertTrue(f.exists())
    }
}
