package vn.chuongthien.app.remote

import android.content.Context
import vn.chuongthien.app.dps
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Bản 1.4 (R5): khóa Bell Remote bằng mật khẩu, mặc định tắt. Lưu mã băm có muối trên máy này, không gửi đi đâu.
 * Mở app (hoặc quay lại sau hơn 1 phút ở ngoài) thì phải nhập mật khẩu. Quên mật khẩu: xóa dữ liệu app rồi ghép lại.
 */
object RemoteLock {
    const val MIN = 4
    /** Ra ngoài lâu hơn chừng này thì khóa lại (đi quét QR rồi quay về thì không hỏi lại). */
    const val RELOCK_MS = 60_000L

    private fun sp(ctx: Context) = ctx.dps().getSharedPreferences("remote-lock", Context.MODE_PRIVATE)

    fun enabled(ctx: Context): Boolean = sp(ctx).getString("hash", "").orEmpty().isNotEmpty()

    private fun hash(salt: String, pw: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + pw).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    fun set(ctx: Context, pw: String) {
        require(pw.length >= MIN)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        sp(ctx).edit().putString("salt", salt).putString("hash", hash(salt, pw)).apply()
    }

    fun clear(ctx: Context) = sp(ctx).edit().remove("salt").remove("hash").apply()

    fun check(ctx: Context, pw: String): Boolean {
        val s = sp(ctx)
        val h = s.getString("hash", "").orEmpty()
        return h.isNotEmpty() && hash(s.getString("salt", "").orEmpty(), pw) == h
    }
}
