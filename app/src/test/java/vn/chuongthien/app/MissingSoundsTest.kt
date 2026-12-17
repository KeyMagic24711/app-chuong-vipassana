package vn.chuongthien.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.MissingSounds
import vn.chuongthien.app.data.MissingSoundsWorker
import vn.chuongthien.app.data.Ringtone
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger

/**
 * Rà soát 17/12/2026, mục 3 (anh chốt): nhạc còn thiếu (sau khi cài bản cloud) tải bằng việc tải nền của Android
 * (WorkManager): tự tải khi có Wi-Fi, app bị tắt vẫn tải tiếp; dữ liệu di động thì hỏi rồi mới tải.
 * Mức 3: phần trăm tải nhiều bài cùng lúc không ghi đè nhau.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MissingSoundsTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private lateinit var server: FakeServer
    private val song = ByteArray(30_000) { (it % 89).toByte() }
    private val key get() = Library.OWN_PREFIX + sha(song) + ".mp3"
    private val gets = AtomicInteger()
    @Volatile private var broken = false

    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    @Before fun up() {
        runBlocking {
            db.ringtones().all().filter { !it.builtIn }.forEach { db.ringtones().delete(it) }
            db.bells().all().filter { it.name == "Chuông chờ nhạc" }.forEach { db.bells().delete(it) }
        }
        RingService.musicDir(ctx).listFiles()?.forEach { it.delete() }
        server = FakeServer { req ->
            gets.incrementAndGet()
            if (broken) FakeServer.Resp(500)
            else if (req.path == "/pub/$key") FakeServer.Resp(200, song) else FakeServer.Resp(404)
        }
        Library.bases = listOf(server.base + "/pub/")
    }

    @After fun down() {
        runCatching { server.stop() }
        Library.bases = listOf(Library.PRIMARY, Library.FALLBACK)
    }

    /** Như máy mới vừa cài bản cloud: dòng nhạc tự thêm có đường dẫn cloud nhưng chưa có file, một chuông đang dùng. */
    private fun missingRow(): Ringtone = runBlocking {
        val r = Ringtone(name = "Bài tụng của trung tâm", uri = "file:1_bai.mp3", durationMs = 5000, remoteKey = key)
        val saved = r.copy(id = db.ringtones().insert(r))
        db.bells().insert(Bell(hour = 5, minute = 0, name = "Chuông chờ nhạc", ringtoneId = saved.id))
        saved
    }

    @Test fun workerDownloadsMissingSounds() = runBlocking {
        val r = missingRow()
        assertEquals(listOf(r.id), Library.missingUsed(ctx).map { it.id })
        val result = TestListenableWorkerBuilder<MissingSoundsWorker>(ctx).build().doWork()
        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(Library.missingUsed(ctx).isEmpty())
        val row = db.ringtones().get(r.id)!!
        assertArrayEquals(song, File(RingService.musicDir(ctx), row.uri.removePrefix("file:")).readBytes())
        assertEquals("Bài tụng của trung tâm", row.name)
    }

    /** Mất mạng hoặc máy chủ lỗi: Android thử lại sau, không báo xong. */
    @Test fun workerRetriesWhenDownloadFails() = runBlocking {
        missingRow()
        broken = true
        val result = TestListenableWorkerBuilder<MissingSoundsWorker>(ctx).build().doWork()
        assertEquals(ListenableWorker.Result.retry(), result)
        assertEquals(1, Library.missingUsed(ctx).size)
        // Lần thử lại có mạng thì tải được.
        broken = false
        assertEquals(ListenableWorker.Result.success(), TestListenableWorkerBuilder<MissingSoundsWorker>(ctx).build().doWork())
        assertTrue(Library.missingUsed(ctx).isEmpty())
    }

    /** Không còn bài thiếu thì xong ngay, không gọi mạng. */
    @Test fun workerWithNothingMissingDoesNothing() = runBlocking {
        assertEquals(ListenableWorker.Result.success(), TestListenableWorkerBuilder<MissingSoundsWorker>(ctx).build().doWork())
        assertEquals(0, gets.get())
    }

    /** Tự tải chỉ khi có Wi-Fi (mạng không tính tiền); bấm Tải ngay hoặc đồng ý dùng dữ liệu di động thì mạng nào cũng tải. */
    @Test fun wifiOnlyUnlessUserAgreed() {
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx, Configuration.Builder().setExecutor(SynchronousExecutor()).build())
        val wm = WorkManager.getInstance(ctx)
        MissingSounds.scheduleWifi(ctx)
        MissingSounds.scheduleWifi(ctx)
        val wifi = wm.getWorkInfosForUniqueWork(MissingSounds.WIFI).get()
        // Hẹn hai lần vẫn chỉ một việc, đang chờ Wi-Fi.
        assertEquals(1, wifi.size)
        assertEquals(NetworkType.UNMETERED, wifi[0].constraints.requiredNetworkType)
        assertEquals(WorkInfo.State.ENQUEUED, wifi[0].state)
        MissingSounds.startNow(ctx)
        val now = wm.getWorkInfosForUniqueWork(MissingSounds.NOW).get()
        assertEquals(NetworkType.CONNECTED, now.single().constraints.requiredNetworkType)
    }

    /** Mức 3: nhiều bài báo phần trăm cùng lúc thì không bài nào bị mất hay hiện lại "đang tải" sau khi xong. */
    @Test fun progressOfManyDownloadsDoesNotOverwrite() = runBlocking {
        val keys = (1..40).map { "audio/bells/bai-$it.mp3" }
        keys.map { k ->
            async(Dispatchers.Default) {
                repeat(200) { Library.put(k, Library.Progress(it.toLong(), 200)) }
                Library.put(k, null)
            }
        }.awaitAll()
        assertTrue(keys.none { it in Library.active.value })
        keys.map { k -> async(Dispatchers.Default) { repeat(50) { Library.put(k, Library.Progress(it.toLong(), 50)) } } }.awaitAll()
        assertEquals(keys.toSet(), Library.active.value.keys.filter { it in keys }.toSet())
        keys.forEach { Library.put(it, null) }
    }
}
