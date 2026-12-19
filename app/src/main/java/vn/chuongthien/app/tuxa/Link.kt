package vn.chuongthien.app.tuxa

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vn.chuongthien.app.data.Cloud
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Bản 1.4 (KE-HOACH-v1.4.md mục 4.4): gọi các đường `/v1/remote/` của Worker. Dùng chung cho app chuông và Bell Remote.
 * Mọi lỗi mạng trả [Reply] mã 0, không ném lỗi: điều khiển từ xa hỏng không bao giờ làm hỏng chuông.
 */
object Link {
    /** Giao thức điều khiển từ xa; Worker cũng ghi PROTO = 1. */
    const val PROTO = 1

    /** Địa chỉ Worker; test đổi sang máy chủ giả. */
    @Volatile var api: String = Cloud.API + "remote/"

    class Reply(val code: Int, val json: JSONObject) {
        val ok get() = code in 200..299
        val error: String get() = json.optString("error")
    }

    /** Khóa của máy: "Device <id>.<khóa>". */
    fun auth(id: String, key: String) = "Device $id.$key"

    suspend fun call(method: String, path: String, body: JSONObject? = null, auth: String? = null): Reply = withContext(Dispatchers.IO) {
        try {
            val c = (URL(api.trimEnd('/') + "/" + path.trimStart('/')).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15_000
                readTimeout = 30_000
                if (auth != null) setRequestProperty("Authorization", auth)
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }
            try {
                if (body != null) c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                Reply(code, runCatching { JSONObject(text) }.getOrDefault(JSONObject()))
            } finally {
                c.disconnect()
            }
        } catch (e: IOException) {
            Reply(0, JSONObject())
        } catch (e: RuntimeException) {
            Reply(0, JSONObject())
        }
    }
}
