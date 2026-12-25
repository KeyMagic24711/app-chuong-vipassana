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

    fun clear(ctx: Context) = sp(ctx).edit().remove("salt").remove("hash").remove("bio").apply()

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

    fun check(ctx: Context, pw: String): Boolean {
        val s = sp(ctx)
        val h = s.getString("hash", "").orEmpty()
        return h.isNotEmpty() && hash(s.getString("salt", "").orEmpty(), pw) == h
    }
}
