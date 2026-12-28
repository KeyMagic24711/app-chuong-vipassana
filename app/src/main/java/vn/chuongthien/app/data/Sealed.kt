package vn.chuongthien.app.data

import android.content.Context
import android.media.MediaDataSource
import kotlinx.coroutines.ensureActive
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.khoa.Khoa
import vn.chuongthien.app.khoa.KhoaFile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import kotlin.coroutines.coroutineContext

/**
 * Bài kho cần bảo vệ (bản 2.0, bật trên web quản trị): không nằm ở link công khai mà tải qua máy chủ, máy chủ chỉ đưa cho app
 * Vipassana Bell. Trên máy bài được mã hóa ngay lúc ghi (AES-CTR, khóa riêng từng file cất bằng Android Keystore) và chỉ giải lúc phát.
 * File = [HEAD] byte đầu chứa khóa đã cất, rồi tới nội dung mã hóa; đổi tên hay chuyển thư mục vẫn phát được.
 */
object Sealed {
    const val EXT = ".mh"
    const val HEAD = 256

    /** Địa chỉ tải; test đổi sang máy chủ giả. */
    @Volatile var api: String = Cloud.API + "kho/"

    fun isSealed(uri: String) = uri.endsWith(EXT)

    /** Nguồn phát, tua được tới chỗ bất kỳ. Ném lỗi khi chưa có bài hoặc khóa của máy đã mất. */
    fun source(f: File): MediaDataSource {
        val s = secret(f) ?: throw IOException("sealed")
        return KhoaFile.Source(f, s.copyOf(32), s.copyOfRange(32, 48), HEAD)
    }

    fun source(ctx: Context, uri: String): MediaDataSource = source(File(RingService.musicDir(ctx), uri.removePrefix("file:")))

    private fun secret(f: File): ByteArray? = try {
        val b = ByteArray(HEAD)
        java.io.DataInputStream(f.inputStream()).use { it.readFully(b) }
        KhoaFile.vault.unwrap(String(b, Charsets.US_ASCII).trim()).takeIf { it.size == 48 }
    } catch (e: Exception) { null }

    /** Tải về [part], tiếp từ chỗ dở nếu có. */
    internal suspend fun fetch(ctx: Context, item: Library.Item, part: File, progress: (Long, Long) -> Unit) {
        var s = if (part.length() >= HEAD) secret(part) else null
        if (s == null) {
            val n = ByteArray(48).also { SecureRandom().nextBytes(it) }
            val head = KhoaFile.vault.wrap(n).padEnd(HEAD).toByteArray(Charsets.US_ASCII)
            check(head.size == HEAD)
            part.writeBytes(head)
            s = n
        }
        var at = part.length() - HEAD
        if (item.size > 0 && at == item.size) { progress(at, at); return }
        val c = connect(ctx, item, at)
        try {
            val code = c.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            if (code == 200 && at > 0) {
                java.io.RandomAccessFile(part, "rw").use { it.setLength(HEAD.toLong()) }
                at = 0
            }
            val len = c.contentLengthLong
            val total = if (len > 0) at + len else item.size
            val x = KhoaFile.cipher(s.copyOf(32), s.copyOfRange(32, 48), at)
            progress(at, total)
            c.inputStream.use { i ->
                FileOutputStream(part, true).use { o ->
                    val buf = ByteArray(64 * 1024)
                    var shown = at
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = i.read(buf)
                        if (n < 0) break
                        o.write(x.update(buf, 0, n))
                        at += n
                        if (at - shown >= 256 * 1024) { shown = at; progress(at, total) }
                    }
                }
            }
            progress(at, total)
        } finally { c.disconnect() }
    }

    /** Máy chủ chưa biết app này (401) thì báo mã rồi hỏi lại một lần. */
    private suspend fun connect(ctx: Context, item: Library.Item, at: Long): HttpURLConnection {
        val c = open(ctx, item, at)
        if (c.responseCode != 401) return c
        c.disconnect()
        Khoa.hello(ctx)
        return open(ctx, item, at)
    }

    private fun open(ctx: Context, item: Library.Item, at: Long): HttpURLConnection =
        (URL(Library.url(api, item.key)).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 60_000
            setRequestProperty("Authorization", "Khoa " + Khoa.key(ctx))
            if (at > 0) setRequestProperty("Range", "bytes=$at-")
        }
}
