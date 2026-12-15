package vn.chuongthien.app

import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.ProgramOps
import java.io.File
import java.nio.file.Files

/** Bản 1.2 việc 11: tự sao lưu không giới hạn 7 bản, chỉ lưu bản mới khi dữ liệu đổi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupKeepAllTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun keepsEveryChangedCopyAndSkipsUnchanged() = runBlocking {
        val dir = DocumentFile.fromFile(Files.createTempDirectory("saoluu").toFile())
        Prefs(ctx).lastBackupHash = ""
        val hour = 3_600_000L
        var t = 1_800_000_000_000L
        assertNull(Backup.autoInto(ctx, dir, t))
        // Hai lần liền không đổi gì: vẫn chỉ 1 bản.
        assertNull(Backup.autoInto(ctx, dir, t + hour))
        assertEquals(1, Backup.autoList(dir).size)
        // Đổi dữ liệu 8 lần: thêm 8 bản, không bản nào bị xóa (trước đây chỉ giữ 7).
        repeat(8) { i ->
            ProgramOps.create(ctx, "Sao lưu $i", isCourse = false, groupSit = false)
            t += 2 * hour
            assertNull(Backup.autoInto(ctx, dir, t))
        }
        val list = Backup.autoList(dir)
        assertEquals(9, list.size)
        assertEquals(9, File(dir.uri.path!!).listFiles()!!.size)
        assertTrue(Backup.usageText(list).startsWith("9 "))
    }
}
