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
    private const val UNLOCK_MS = 10 * 60_000L
    private const val KEY_ALIAS = "vipassana_admin_pw"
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
        val ok = check(pw, stored(ctx))
        if (ok) unlockedUntil = System.currentTimeMillis() + UNLOCK_MS
        return ok
    }

    /** Có hỏi mật khẩu không; tắt thì chỉ cần gõ chữ XAC NHAN. */
    fun ask(ctx: Context): Boolean = Prefs(ctx).askAdminPw

    /** Chữ gõ có phải XAC NHAN không (không cần dấu, hoa thường đều được). */
    fun typedOk(s: String): Boolean =
        java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace('đ', 'd').replace('Đ', 'D')
            .uppercase().replace(Regex("\\s+"), " ").trim() == "XAC NHAN"

    /** Mật khẩu đang dùng (để Quản trị bấm Hiện). null: không giải mã được. */
    fun reveal(ctx: Context): String? {
        if (Prefs(ctx).adminHash.isEmpty()) return defaultPw()
        val enc = Prefs(ctx).adminSecret
        if (enc.isEmpty()) return null
        return try {
            val p = enc.split(":")
            val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            c.init(javax.crypto.Cipher.DECRYPT_MODE, secretKey(), javax.crypto.spec.GCMParameterSpec(128, Base64.decode(p[0], Base64.NO_WRAP)))
            String(c.doFinal(Base64.decode(p[1], Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    /** Mật khẩu mặc định của bản cài (null nếu bản dựng không kèm). */
    private fun defaultPw(): String? {
        val seen = BuildConfig.ADMIN_DEFAULT_SEEN
        if (seen.isEmpty()) return null
        return try {
            val b = Base64.decode(seen, Base64.NO_WRAP)
            val mask = "VipassanaBell".toByteArray(Charsets.UTF_8)
            String(ByteArray(b.size) { (b[it].toInt() xor mask[it % mask.size].toInt()).toByte() }, Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    private fun secretKey(): javax.crypto.SecretKey {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? javax.crypto.SecretKey)?.let { return it }
        val g = javax.crypto.KeyGenerator.getInstance(android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return g.generateKey()
    }

    private fun encrypt(pw: String): String = try {
        val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        c.init(javax.crypto.Cipher.ENCRYPT_MODE, secretKey())
        Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(c.doFinal(pw.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    } catch (e: Exception) {
        ""
    }

    fun set(ctx: Context, pw: String) {
        Prefs(ctx).adminSecret = encrypt(pw)
        Prefs(ctx).adminHash = hash(pw)
        unlockedUntil = System.currentTimeMillis() + UNLOCK_MS
    }

    fun resetToDefault(ctx: Context) {
        Prefs(ctx).adminHash = ""
        Prefs(ctx).adminSecret = ""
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
