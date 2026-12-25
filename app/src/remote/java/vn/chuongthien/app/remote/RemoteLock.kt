package vn.chuongthien.app.remote

import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import vn.chuongthien.app.dps
import vn.chuongthien.app.tr
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Khóa Bell Remote bằng mật mã (bản 1.4), thêm vân tay từ bản 1.6; mặc định tắt. Lưu mã băm có muối trên máy này, không gửi đi đâu.
 * Mở app (hoặc quay lại sau hơn 1 phút ở ngoài) thì phải mở khóa. Vân tay không nhận thì nhập mật mã.
 * Quên mật mã: xóa dữ liệu app rồi ghép lại máy.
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

    fun clear(ctx: Context) = sp(ctx).edit().remove("salt").remove("hash").remove("bio").remove("sai").remove("until").apply()

    /** Mở bằng vân tay: chỉ khi đã đặt mật mã. */
    fun bio(ctx: Context): Boolean = enabled(ctx) && sp(ctx).getBoolean("bio", false) && canBio(ctx)
    fun setBio(ctx: Context, on: Boolean) = sp(ctx).edit().putBoolean("bio", on).apply()

    /** Máy có vân tay (hay khuôn mặt) đã cài sẵn và Android 9 trở lên không. */
    fun canBio(ctx: Context): Boolean = when {
        Build.VERSION.SDK_INT < 28 -> false
        Build.VERSION.SDK_INT >= 30 -> ctx.getSystemService(BiometricManager::class.java)?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
        Build.VERSION.SDK_INT == 29 -> @Suppress("DEPRECATION") (ctx.getSystemService(BiometricManager::class.java)?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS)
        else -> ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) && ctx.getSystemService(KeyguardManager::class.java).isDeviceSecure
    }

    /** Hỏi vân tay bằng hộp có sẵn của Android. [onOk] chỉ gọi khi Android xác nhận đúng. */
    @RequiresApi(28)
    fun askBio(ctx: Context, onOk: () -> Unit): CancellationSignal {
        val stop = CancellationSignal()
        BiometricPrompt.Builder(ctx).setTitle(tr("Mở Bell Remote", "Open Bell Remote"))
            .setNegativeButton(tr("Nhập mật mã", "Use passcode"), ctx.mainExecutor) { _, _ -> }.build()
            .authenticate(stop, ctx.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onOk()
            })
        return stop
    }

    /** Sai [TRIES] lần thì phải chờ [WAIT_MS]; đếm cả khi thoát app rồi mở lại. */
    const val TRIES = 5
    const val WAIT_MS = 30_000L

    fun wait(ctx: Context, now: Long = System.currentTimeMillis()): Int = (sp(ctx).getLong("until", 0) - now).let { if (it in 1..WAIT_MS) ((it + 999) / 1000).toInt() else 0 }

    fun check(ctx: Context, pw: String): Boolean {
        if (wait(ctx) > 0) return false
        val ok = match(ctx, pw)
        val s = sp(ctx)
        if (ok) s.edit().remove("sai").remove("until").apply()
        else {
            val n = s.getInt("sai", 0) + 1
            if (n >= TRIES) s.edit().remove("sai").putLong("until", System.currentTimeMillis() + WAIT_MS).apply() else s.edit().putInt("sai", n).apply()
        }
        return ok
    }

    private fun match(ctx: Context, pw: String): Boolean {
        val s = sp(ctx)
        val h = s.getString("hash", "").orEmpty()
        return h.isNotEmpty() && hash(s.getString("salt", "").orEmpty(), pw) == h
    }
}
