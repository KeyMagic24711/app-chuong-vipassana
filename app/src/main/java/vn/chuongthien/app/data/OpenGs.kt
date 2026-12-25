package vn.chuongthien.app.data

import android.content.Context
import android.media.MediaDataSource
import android.util.Base64
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.tr
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Bài "Mở đầu thiền chung" (bản 1.6b, mục F): một bài kho nằm trong nhóm Group Sittings, nhưng file trên mạng và trong máy luôn
 * mã hóa (AES-256-GCM: 12 byte IV, bản mã, 16 byte tag). Khóa giải đưa vào lúc dựng bản App chuông; không có khóa thì ẩn bài.
 * Chỉ giải trong bộ nhớ lúc phát, không bao giờ ghi bản đã giải ra máy. Bell Remote chỉ hiện tên bài.
 */
object OpenGs {
    const val KEY = "audio/group-sittings/00 GS Opening.enc"
    const val SIZE = 4_761_308L
    const val SHA = "7be51bda45e655e9591960937f8110a14fdc732ce0f43ddc6c9df6c978a5f01a"
    const val MS = 296_000L
    /** Mẫu Nhạc thiền chung: bài này phát lúc 5:30, rồi tụng sáng hết đúng 6:35. */
    const val AT = 5 * 60 + 30
    const val CHANTING_END_SEC = (6 * 60 + 35) * 60

    val URI = "file:" + Library.fileName(KEY)

    /** Khóa giải (test thay bằng khóa thử). */
    @Volatile internal var key: ByteArray = runCatching { Base64.decode(Cloud.unmask(BuildConfig.OPEN_GS_MASKED), Base64.DEFAULT) }.getOrNull()?.takeIf { it.size == 32 } ?: ByteArray(0)

    /** Có dùng được bài này không. */
    val on: Boolean get() = BuildConfig.REMOTE || key.size == 32

    val title: String get() = tr("Mở đầu thiền chung", "Group sitting opening")
    val item: Library.Item get() = Library.Item("group-sittings", 0, "Mở đầu thiền chung", KEY, SIZE, MS)

    /** Thêm bài vào nhóm Group Sittings của danh sách kho (list.json không khai bài này). */
    fun into(groups: List<Library.Group>): List<Library.Group> =
        if (!on) groups else groups.map { g -> if (g.id == item.group && g.items.none { it.key == KEY }) g.copy(items = listOf(item) + g.items) else g }

    internal fun open(b: ByteArray, key: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, b, 0, 12))
        return c.doFinal(b, 12, b.size - 12)
    }

    /** Nguồn phát từ bộ nhớ; ném lỗi khi chưa tải bài, thiếu khóa hoặc file hỏng. */
    fun source(ctx: Context): MediaDataSource = Bytes(open(Library.file(ctx, KEY).readBytes(), key))

    private class Bytes(private var b: ByteArray) : MediaDataSource() {
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (position >= b.size) return -1
            val n = minOf(size.toLong(), b.size - position).toInt()
            System.arraycopy(b, position.toInt(), buffer, offset, n)
            return n
        }
        override fun getSize(): Long = b.size.toLong()
        override fun close() { b = ByteArray(0) }
    }
}
