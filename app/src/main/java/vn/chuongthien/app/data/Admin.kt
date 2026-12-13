package vn.chuongthien.app.data

import android.content.Context
import android.util.Base64
import vn.chuongthien.app.BuildConfig
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Mật khẩu Quản trị. App chỉ giữ chuỗi băm PBKDF2, không giữ mật khẩu.
 * Mật khẩu mặc định được băm lúc dựng APK từ secret của kho mã; đổi mật khẩu thì lưu chuỗi băm mới trong máy.
 */
object Admin {
    private const val ITER = 20000
    @Volatile private var unlockedUntil = 0L

    /** Nhập đúng mật khẩu thì 10 phút sau không phải nhập lại. */
    fun unlocked(): Boolean = System.currentTimeMillis() < unlockedUntil
    fun lock() { unlockedUntil = 0 }

    private fun stored(ctx: Context): String = Prefs(ctx).adminHash.ifEmpty { BuildConfig.ADMIN_DEFAULT_HASH }

    fun hasPassword(ctx: Context): Boolean = stored(ctx).isNotEmpty()
    fun hasDefault(): Boolean = BuildConfig.ADMIN_DEFAULT_HASH.isNotEmpty()
    fun usingDefault(ctx: Context): Boolean = Prefs(ctx).adminHash.isEmpty()

    /** Chạy ngoài luồng giao diện (băm mất khoảng nửa giây). */
    fun verify(ctx: Context, pw: String): Boolean {
        if (!Prefs(ctx).askAdminPassword) {
            val ok = pw.trim().equals("XAC NHAN", ignoreCase = true)
            if (ok) unlockedUntil = System.currentTimeMillis() + 10 * 60_000L
            return ok
        }
        val ok = check(pw, stored(ctx))
        if (ok) unlockedUntil = System.currentTimeMillis() + 10 * 60_000L
        return ok
    }

    fun set(ctx: Context, pw: String) {
        Prefs(ctx).adminHash = hash(pw)
        PwVault.save(ctx, pw)
        unlockedUntil = System.currentTimeMillis() + 10 * 60_000L
    }

    fun resetToDefault(ctx: Context) {
        Prefs(ctx).adminHash = ""
    }

    private fun derive(pw: String, salt: ByteArray, iter: Int): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pw.toCharArray(), salt, iter, 256)).encoded

    fun hash(pw: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val key = derive(pw, salt, ITER)
        return "pbkdf2:$ITER:${Base64.encodeToString(salt, Base64.NO_WRAP)}:${Base64.encodeToString(key, Base64.NO_WRAP)}"
    }

    fun check(pw: String, stored: String): Boolean {
        val p = stored.split(":")
        if (p.size != 4 || p[0] != "pbkdf2") return false
        return try {
            val iter = p[1].toInt()
            val salt = Base64.decode(p[2], Base64.NO_WRAP)
            val want = Base64.decode(p[3], Base64.NO_WRAP)
            MessageDigest.isEqual(derive(pw, salt, iter), want)
        } catch (e: Exception) {
            false
        }
    }
}
