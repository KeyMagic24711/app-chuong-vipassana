package vn.chuongthien.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import vn.chuongthien.app.BuildConfig
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Mật khẩu quản trị.
 * - Kiểm tra bằng chuỗi băm PBKDF2.
 * - Màn Quản trị ẩn (chạm 7 lần dòng Phiên bản) xem được mật khẩu đang dùng: mật khẩu đặt trên máy được cất
 *   mã hóa bằng khóa Android Keystore của máy; mật khẩu mặc định lấy từ bản che lúc dựng APK.
 * - Tắt "Hỏi mật khẩu quản trị" thì các việc cần bảo vệ chỉ cần gõ chữ xác nhận ([CONFIRM_WORD]).
 */
object Admin {
    private const val ITER = 20000
    private const val UNLOCK_MS = 10 * 60_000L
    private const val KEY_ALIAS = "vipassana_admin"
    const val CONFIRM_WORD = "XAC NHAN"

    @Volatile private var unlockedUntil = 0L

    /** Nhập đúng mật khẩu thì 10 phút sau không phải nhập lại. */
    fun unlocked(): Boolean = System.currentTimeMillis() < unlockedUntil
    fun lock() { unlockedUntil = 0 }
    private fun unlock() { unlockedUntil = System.currentTimeMillis() + UNLOCK_MS }

    /** Có hỏi mật khẩu không (Quản trị ẩn có công tắc tắt). */
    fun asks(ctx: Context): Boolean = Prefs(ctx).askPassword

    private fun stored(ctx: Context): String = Prefs(ctx).adminHash.ifEmpty { BuildConfig.ADMIN_DEFAULT_HASH }

    fun hasPassword(ctx: Context): Boolean = stored(ctx).isNotEmpty()
    fun hasDefault(): Boolean = BuildConfig.ADMIN_DEFAULT_HASH.isNotEmpty()
    fun usingDefault(ctx: Context): Boolean = Prefs(ctx).adminHash.isEmpty()

    /** Chạy ngoài luồng giao diện (băm mất khoảng nửa giây). */
    fun verify(ctx: Context, pw: String): Boolean {
        val ok = check(pw, stored(ctx))
        if (ok) unlock()
        return ok
    }

    /** Đặt mật khẩu mới trên máy này. Chạy ngoài luồng giao diện. */
    fun set(ctx: Context, pw: String) {
        val p = Prefs(ctx)
        p.adminHash = hash(pw)
        p.adminEnc = runCatching { encrypt(pw) }.getOrDefault("")
        unlock()
    }

    fun resetToDefault(ctx: Context) {
        val p = Prefs(ctx)
        p.adminHash = ""
        p.adminEnc = ""
    }

    /**
     * Mật khẩu đang dùng, để màn Quản trị ẩn bấm "Hiện". null khi không đọc lại được
     * (mật khẩu đặt từ bản cũ chưa cất, hoặc khóa của máy bị xóa). Chạy ngoài luồng giao diện.
     */
    fun current(ctx: Context): String? {
        val p = Prefs(ctx)
        if (p.adminHash.isNotEmpty()) return runCatching { decrypt(p.adminEnc) }.getOrNull()?.takeIf { check(it, p.adminHash) }
        return unmaskDefault()
    }

    private fun unmaskDefault(): String? {
        val parts = BuildConfig.ADMIN_DEFAULT_MASKED.split(":")
        if (parts.size != 2) return null
        return runCatching {
            val mask = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            String(ByteArray(data.size) { (data[it].toInt() xor mask[it].toInt()).toByte() }, Charsets.UTF_8)
        }.getOrNull()
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(pw: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val out = c.doFinal(pw.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decrypt(s: String): String? {
        val parts = s.split(":")
        if (parts.size != 2) return null
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        return String(c.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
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
