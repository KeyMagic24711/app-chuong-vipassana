package vn.chuongthien.app.tuxa

import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

/** Bọc mã PIN khi gửi qua máy chủ: mỗi lần hỏi là một cặp khóa mới, khóa riêng không rời điện thoại đang hỏi. */
object PinSeal {
    private const val MODE = "RSA/ECB/OAEPWithSHA-1AndMGF1Padding"

    fun pair(): KeyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    fun open(k: KeyPair): String = Base64.encodeToString(k.public.encoded, Base64.NO_WRAP)

    fun seal(text: String, key: String): String {
        val pub = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(key, Base64.NO_WRAP)))
        return Base64.encodeToString(Cipher.getInstance(MODE).apply { init(Cipher.ENCRYPT_MODE, pub) }.doFinal(text.toByteArray()), Base64.NO_WRAP)
    }

    fun unseal(enc: String, k: KeyPair): String? = runCatching {
        String(Cipher.getInstance(MODE).apply { init(Cipher.DECRYPT_MODE, k.private) }.doFinal(Base64.decode(enc, Base64.NO_WRAP)))
    }.getOrNull()
}
