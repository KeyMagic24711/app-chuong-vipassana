package vn.chuongthien.app

import android.app.Application
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.RingtonesScreen
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.zip.ZipInputStream

/**
 * Bản 1.3, việc 12 và 13: kho âm thanh trên mạng (Cloudflare R2) và nhóm nhạc.
 * Test dùng máy chủ giả trên máy (không ra mạng thật): /a/ là link chính, /b/ là link dự phòng.
 */
@RunWith(RobolectricTestRunner::class)
// Màn cao để mọi nhóm và bài đều được vẽ (danh sách cuộn chỉ vẽ phần trong màn).
@Config(sdk = [34], qualifiers = "w400dp-h1600dp-mdpi")
class KhoAmThanhTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    private lateinit var server: FakeServer
    private val files = mutableMapOf<String, ByteArray>()
    /** Đường dẫn (sau /a/ hoặc /b/) mà link chính trả lỗi 500. */
    private val primaryDown = mutableSetOf<String>()
    private val ranges = mutableListOf<String>()

    private val song = ByteArray(300_000) { (it % 251).toByte() }
    private val key = "audio/dohas/10 Awakening & Inspiring Dohas.mp3"

    private fun listJson() = """
        {"version":1,"groups":[
          {"id":"dohas","name":"Dohas","items":[
            {"order":10,"title":"D10 Awakening & Inspiring Dohas","key":"$key","size_bytes":${song.size},"duration":"44:18"},
            {"order":12,"title":"Dohas for Dwarkoji","key":"audio/dohas/12 Dohas for Dwarkoji.mp3","size_bytes":1000,"duration":null}
          ]},
          {"id":"group-sittings","name":"Group Sittings","items":[
            {"order":1,"title":"Mini Anapana","key":"audio/group-sittings/01 Mini Anapana.mp3","size_bytes":10,"duration":"12:39"}
          ]}
        ]}
    """.trimIndent()

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = false
        // Cơ sở dữ liệu dùng chung giữa các test trong lớp: dọn bài kho của test trước.
        runBlocking { AppDb.get(ctx).ringtones().all().filter { it.remoteKey != null }.forEach { AppDb.get(ctx).ringtones().delete(it) } }
        RingService.musicDir(ctx).listFiles()?.filter { Library.isLibraryFile(it.name) }?.forEach { it.delete() }
        File(ctx.filesDir, "kho-list.json").delete()
        files["audio/list.json"] = listJson().toByteArray()
        files[key] = song
        server = FakeServer { which, path, range ->
            val body = files[path]
            when {
                which == "a" && path in primaryDown -> Triple(500, ByteArray(0), false)
                body == null -> Triple(404, ByteArray(0), false)
                else -> {
                    if (range != null) synchronized(ranges) { ranges.add(range) }
                    val from = range?.removePrefix("bytes=")?.removeSuffix("-")?.toIntOrNull() ?: 0
                    Triple(if (from > 0) 206 else 200, body.copyOfRange(from, body.size), true)
                }
            }
        }
        val port = server.port
        Library.bases = listOf("http://127.0.0.1:$port/a/", "http://127.0.0.1:$port/b/")
    }

    @After fun down() {
        runCatching { server.stop(0) }
        Library.bases = listOf(Library.PRIMARY, Library.FALLBACK)
        // Nhập sao lưu đổi cài đặt (cỡ chữ, ngôn ngữ) trong state của Compose: đẩy thay đổi đi để test sau không treo (như DefaultNameTest).
        Lang.set(ctx, Lang.VI)
        Prefs(ctx).askPassword = true
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    private val item get() = Library.parse(listJson()).first().items.first()

    @Test fun readsTheListAndNamesGroups() {
        val g = Library.parse(listJson())
        assertEquals(listOf("dohas", "group-sittings"), g.map { it.id })
        assertEquals("D10 Awakening & Inspiring Dohas", g[0].items[0].title)
        assertEquals((44 * 60 + 18) * 1000L, g[0].items[0].durationMs)
        assertEquals(0L, g[0].items[1].durationMs)
        assertEquals(5_036_000L, Library.parseDuration("83:56"))
        // Dấu cách, & mã hóa đúng trong link.
        assertEquals("https://x/audio/dohas/10%20Awakening%20%26%20Inspiring%20Dohas.mp3", Library.url("https://x/", key))
        assertTrue(Library.fileName(key).startsWith("kho_dohas_10 Awakening & Inspiring Dohas"))
        assertEquals("dohas", Library.groupOfKey(key))
        assertEquals("Chuông", Library.groupName(Library.BELLS))
        assertEquals("Tự thêm", Library.groupName(Library.OWN))
        assertEquals("Morning Chantings", Library.groupName("morning-chantings"))
        assertEquals(Library.BELLS, Library.groupOf(Ringtone(name = "1", uri = "raw:bell_1", builtIn = true)))
        assertEquals(Library.OWN, Library.groupOf(Ringtone(name = "x", uri = "file:1_x.mp3")))
        assertEquals("dohas", Library.groupOf(Ringtone(name = "x", uri = "file:kho_x.mp3", remoteKey = key)))
    }

    /** Link chính lỗi thì tải bằng link dự phòng; tải xong thành nhạc chuông nhóm Dohas, có đủ byte. */
    @Test fun downloadsWithFallbackAndSavesTheSound() = runBlocking {
        primaryDown += key
        val r = Library.download(ctx, item)
        assertEquals(key, r.remoteKey)
        assertEquals("D10 Awakening & Inspiring Dohas", r.name)
        val f = File(RingService.musicDir(ctx), r.uri.removePrefix("file:"))
        assertArrayEquals(song, f.readBytes())
        assertEquals((44 * 60 + 18) * 1000L, r.durationMs)
        assertEquals(r.id, AppDb.get(ctx).ringtones().byKey(key)!!.id)
        // Tải lại cùng bài không thêm dòng mới.
        Library.download(ctx, item)
        assertEquals(1, AppDb.get(ctx).ringtones().all().count { it.remoteKey == key })
    }

    /** Tải dở (còn file .part) thì lần sau xin tiếp từ chỗ dở. */
    @Test fun resumesFromWhereItStopped() = runBlocking {
        val dest = Library.file(ctx, key)
        File(dest.path + ".part").writeBytes(song.copyOfRange(0, 100_000))
        Library.download(ctx, item)
        assertTrue(ranges.contains("bytes=100000-"))
        assertArrayEquals(song, dest.readBytes())
        assertFalse(File(dest.path + ".part").exists())
    }

    /** Thiếu byte so với danh sách thì báo lỗi, không lưu nhạc. */
    @Test fun incompleteFileIsRejected() = runBlocking {
        val bad = item.copy(size = song.size + 10L)
        val e = runCatching { Library.download(ctx, bad) }.exceptionOrNull()
        assertTrue(e is Library.Failure)
        assertFalse(Library.file(ctx, key).exists())
        assertNull(AppDb.get(ctx).ringtones().byKey(key))
    }

    /** Không có mạng: dùng danh sách đã lưu lần trước. */
    @Test fun usesSavedListWhenOffline() = runBlocking {
        assertFalse(Library.load(ctx).offline)
        server.stop(0)
        val l = Library.load(ctx)
        assertTrue(l.offline)
        assertEquals(2, l.groups.size)
    }

    /** Q1: sao lưu không chép file bài kho; nhập sao lưu không xóa bài kho đã tải. */
    @Test fun backupSkipsLibraryFilesAndImportKeepsThem() = runBlocking {
        val r = Library.download(ctx, item)
        val own = File(RingService.musicDir(ctx), "1_Rieng.mp3").apply { writeBytes(ByteArray(10)) }
        val out = ByteArrayOutputStream()
        Backup.write(ctx, out)
        val names = mutableListOf<String>()
        ZipInputStream(out.toByteArray().inputStream()).use { z -> while (true) { val e = z.nextEntry ?: break; names += e.name } }
        assertTrue(names.contains("nhac/" + own.name))
        assertTrue(names.none { it.contains("kho_") })
        val zip = File(ctx.cacheDir, "sl.zip").apply { writeBytes(out.toByteArray()) }
        Backup.importFrom(ctx, Uri.fromFile(zip))
        assertTrue(File(RingService.musicDir(ctx), r.uri.removePrefix("file:")).exists())
        assertEquals(key, AppDb.get(ctx).ringtones().byKey(key)?.remoteKey)
    }

    /** Màn Nhạc chuông: nhóm Chuông, nhóm kho thu gọn có số bài đã tải; mở nhóm, bấm Tải về thì bài thành nhạc chuông. */
    @Test fun soundsScreenShowsGroupsAndDownloads() {
        rule.setContent { ChuongTheme(1) { RingtonesScreen {} } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("đã tải 0/2", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Chuông").assertExists()
        rule.onNodeWithText("Group Sittings").assertExists()
        rule.onAllNodesWithText("Tải về").assertCountEquals(0)
        rule.onNodeWithContentDescription("Mở Dohas").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Tải về").assertCountEquals(2)
        rule.onNodeWithText("44:18 · 293 KB").assertExists()
        rule.onAllNodesWithText("Tải về")[0].performClick()
        rule.waitForIdle()
        if (rule.onAllNodesWithText("Vẫn tải").fetchSemanticsNodes().isNotEmpty()) rule.onNodeWithText("Vẫn tải").performClick()
        rule.waitUntil(15_000) { runBlocking { AppDb.get(ctx).ringtones().byKey(key) != null } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("đã tải 1/2", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("Tải về").assertCountEquals(1)
    }
}

/**
 * Máy chủ HTTP giả rất nhỏ trên 127.0.0.1 (bộ Android mà test biên dịch theo không có com.sun.net.httpserver).
 * Đường dẫn "/a/<key>" hoặc "/b/<key>": [handle] nhận "a"/"b", key đã giải mã và header Range, trả mã, nội dung.
 */
private class FakeServer(val handle: (String, String, String?) -> Triple<Int, ByteArray, Boolean>) {
    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    val port get() = socket.localPort

    init {
        Thread {
            while (!socket.isClosed) {
                val c = runCatching { socket.accept() }.getOrNull() ?: break
                Thread { runCatching { serve(c) }; runCatching { c.close() } }.apply { isDaemon = true }.start()
            }
        }.apply { isDaemon = true }.start()
    }

    private fun serve(c: Socket) {
        val input = c.getInputStream().bufferedReader(Charsets.ISO_8859_1)
        val first = input.readLine() ?: return
        var range: String? = null
        while (true) {
            val line = input.readLine() ?: break
            if (line.isEmpty()) break
            val i = line.indexOf(':')
            if (i > 0 && line.substring(0, i).trim().equals("Range", ignoreCase = true)) range = line.substring(i + 1).trim()
        }
        val raw = first.split(' ').getOrElse(1) { "/" }
        val which = raw.substring(1, 2)
        val path = java.net.URLDecoder.decode(raw.substring(3).replace("+", "%2B"), "UTF-8")
        val (code, body, _) = handle(which, path, range)
        val reason = when (code) { 200 -> "OK"; 206 -> "Partial Content"; 404 -> "Not Found"; else -> "Error" }
        val out = c.getOutputStream()
        out.write("HTTP/1.1 $code $reason\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray(Charsets.ISO_8859_1))
        out.write(body)
        out.flush()
    }

    fun stop(@Suppress("UNUSED_PARAMETER") delay: Int = 0) {
        runCatching { socket.close() }
    }
}
