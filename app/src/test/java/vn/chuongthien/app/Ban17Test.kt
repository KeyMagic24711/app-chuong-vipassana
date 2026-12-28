package vn.chuongthien.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Presets
import vn.chuongthien.app.khoa.KhoaFile
import vn.chuongthien.app.khoa.Vault
import java.io.File
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Ban17Test {
    private lateinit var ctx: Context
    private lateinit var oldVault: Vault
    private var server: FakeServer? = null

    private val fakeVault = object : Vault {
        override fun wrap(b: ByteArray): String = Base64.getEncoder().encodeToString(b)
        override fun unwrap(s: String): ByteArray = Base64.getDecoder().decode(s)
    }

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        oldVault = KhoaFile.vault
        KhoaFile.vault = fakeVault
        Presets.clearCache()
        File(ctx.filesDir, "chuong_mau_remote.json").delete()
    }

    @After
    fun tearDown() {
        runCatching { server?.stop(0) }
        server = null
        Library.bases = listOf(Library.PRIMARY, Library.FALLBACK)
        KhoaFile.vault = oldVault
        Presets.clearCache()
        File(ctx.filesDir, "chuong_mau_remote.json").delete()
    }

    @Test
    fun dynamicGroupsAndEncryptedFlagParsed() {
        val json = """
            {
              "groups": [
                {"id": "dohas", "name": "Dohas", "items": [{"order": 1, "title": "Doha 1", "key": "audio/dohas/d1.mp3", "size_bytes": 100, "duration": "1:00"}]},
                {"id": "thien-toi", "name": "Thiền buổi tối", "items": [{"order": 1, "title": "Bài tối", "key": "audio/thien-toi/toi.mp3", "size_bytes": 200, "duration": "2:00", "encrypted": true}]}
              ]
            }
        """.trimIndent()
        val groups = Library.parse(json)
        assertEquals(2, groups.size)
        assertFalse(groups[0].items[0].encrypted)
        assertTrue(groups[1].items[0].encrypted)
        assertEquals("Thiền buổi tối", Library.groupName("thien-toi"))
        val order = Library.groupOrder(groups, emptyList())
        assertTrue("thien-toi" in order)
        assertEquals(Library.BELLS, order.first())
        assertEquals(Library.OWN, order.last())
    }

    @Test
    fun encryptedDownloadDecryptsAndCleansUpOnDelete() = runBlocking {
        val plain = ByteArray(4096) { (it * 31 + 7).toByte() }
        val key = "audio/thien-toi/secret.mp3"
        val s = FakeServer { FakeServer.Resp(200, plain) }
        server = s
        Library.bases = listOf("http://127.0.0.1:${s.port}/pub/")

        val item = Library.Item("thien-toi", 1, "Bài mã hóa", key, plain.size.toLong(), 12_000L, encrypted = true)
        val ring = Library.download(ctx, item)
        assertTrue(Library.isEncrypted(ctx, ring.uri))
        val onDisk = Library.file(ctx, key).readBytes()
        assertEquals(plain.size, onDisk.size)
        assertFalse("File trên máy không được là bản gốc", plain.contentEquals(onDisk))

        val src = Library.encryptedSource(ctx, ring.uri)
        assertNotNull(src)
        val out = ByteArray(plain.size)
        src!!.use {
            assertEquals(plain.size, it.readAt(0, out, 0, plain.size))
            assertArrayEquals(plain, out)
            val mid = ByteArray(100)
            assertEquals(100, it.readAt(123, mid, 0, 100))
            assertArrayEquals(plain.copyOfRange(123, 223), mid)
        }

        BellOps.deleteRingtone(ctx, ring, deleteFile = true)
        assertFalse(Library.file(ctx, key).exists())
        assertFalse(Library.isEncrypted(ctx, ring.uri))
    }

    @Test
    fun remotePresetsSyncAndDirectCloudAudioWithoutTouchingExisting() = runBlocking {
        val db = AppDb.get(ctx)
        val beforePrograms = db.programs().all()
        val remoteJson = """
            {
              "phienBan": 99,
              "loai": "chuong-trinh-chuong-mau",
              "khoAmThanh": {
                "audio/thien-toi/toi.mp3": {"title": "Bài tối", "key": "audio/thien-toi/toi.mp3", "size": 500, "duration": "0:30"}
              },
              "danhSachDoiTheoNgay": {},
              "chuongTrinh": [
                {
                  "id": "khoa-moi",
                  "ten": "Khóa thử từ xa",
                  "dungChoKhoaThien": true,
                  "startIndex": 0,
                  "hienThanhThoiGian": false,
                  "dayGroups": "",
                  "ngay": [
                    {"ten": "Ngày 1", "nhan": "", "chuong": [["05:00", "Thiền tối", "audio/thien-toi/toi.mp3"]]}
                  ]
                }
              ]
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val s = FakeServer { req ->
            if (req.path.endsWith("presets/chuong_mau.json")) FakeServer.Resp(200, remoteJson)
            else FakeServer.Resp(404)
        }
        server = s
        Library.bases = listOf("http://127.0.0.1:${s.port}/pub/")

        assertTrue(Presets.sync(ctx))
        assertEquals(99, Presets.load(ctx).version)
        // Máy đã có mẫu trước đó thì không bị sửa.
        assertEquals(beforePrograms, db.programs().all())

        val (pid, name) = Presets.install(ctx, "khoa-moi")
        assertEquals("Khóa thử từ xa", name)
        val bells = db.bells().program(pid)
        assertEquals(1, bells.size)
        val ring = db.ringtones().all().firstOrNull { it.id == bells[0].ringtoneId }
        assertEquals("audio/thien-toi/toi.mp3", ring?.remoteKey)
    }
}
