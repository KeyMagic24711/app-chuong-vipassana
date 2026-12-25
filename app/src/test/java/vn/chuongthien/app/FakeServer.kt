package vn.chuongthien.app

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Máy chủ HTTP giả rất nhỏ trên 127.0.0.1 cho test (bộ Android mà test biên dịch theo không có com.sun.net.httpserver).
 * [handle] nhận yêu cầu (phương thức, đường dẫn đã giải mã, header chữ thường, nội dung) và trả mã, nội dung.
 */
class FakeServer(val handle: (Req) -> Resp) {
    // HttpURLConnection của Java trên máy tính không nhận PATCH (Android thì nhận), nên thêm vào danh sách của nó để test gọi được như máy thật.
    init {
        val f = java.net.HttpURLConnection::class.java.getDeclaredField("methods").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") (f.get(null) as Array<String>).let { a -> if ("PATCH" !in a) a[a.indexOf("TRACE")] = "PATCH" }
    }

    class Req(val method: String, val path: String, val headers: Map<String, String>, val body: ByteArray)
    class Resp(val code: Int, val body: ByteArray = ByteArray(0)) {
        constructor(code: Int, text: String) : this(code, text.toByteArray(Charsets.UTF_8))
    }

    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    val port get() = socket.localPort
    val base get() = "http://127.0.0.1:$port"

    /** Đã gọi [stop]: kết nối nào lọt vào lúc cổng đang đóng thì bỏ, để test "mất mạng" luôn ra mất mạng. */
    @Volatile private var stopped = false
    private val accepting = Thread {
        while (!stopped) {
            val c = runCatching { socket.accept() }.getOrNull() ?: break
            if (stopped) { runCatching { c.close() }; break }
            Thread { runCatching { serve(c) }; runCatching { c.close() } }.apply { isDaemon = true }.start()
        }
    }.apply { isDaemon = true; start() }

    private fun line(input: InputStream): String? {
        val b = ByteArrayOutputStream()
        while (true) {
            val c = input.read()
            if (c < 0) return if (b.size() == 0) null else b.toString("ISO-8859-1")
            if (c == '\n'.code) return b.toString("ISO-8859-1").trimEnd('\r')
            b.write(c)
        }
    }

    private fun serve(c: Socket) {
        val input = c.getInputStream().buffered()
        val first = line(input) ?: return
        val headers = HashMap<String, String>()
        while (true) {
            val l = line(input) ?: break
            if (l.isEmpty()) break
            val i = l.indexOf(':')
            if (i > 0) headers[l.substring(0, i).trim().lowercase()] = l.substring(i + 1).trim()
        }
        val n = headers["content-length"]?.toIntOrNull() ?: 0
        val body = ByteArray(n)
        var got = 0
        while (got < n) {
            val r = input.read(body, got, n - got)
            if (r < 0) break
            got += r
        }
        val parts = first.split(' ')
        val raw = parts.getOrElse(1) { "/" }
        val path = java.net.URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
        val resp = handle(Req(parts[0], path, headers, body))
        val reason = when (resp.code) { 200 -> "OK"; 206 -> "Partial Content"; 404 -> "Not Found"; else -> "Error" }
        val out = c.getOutputStream()
        out.write("HTTP/1.1 ${resp.code} $reason\r\nContent-Length: ${resp.body.size}\r\nConnection: close\r\n\r\n".toByteArray(Charsets.ISO_8859_1))
        out.write(resp.body)
        out.flush()
    }

    fun stop(@Suppress("UNUSED_PARAMETER") delay: Int = 0) {
        stopped = true
        runCatching { socket.close() }
        accepting.join(2000)
    }
}
