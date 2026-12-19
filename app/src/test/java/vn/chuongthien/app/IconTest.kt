package vn.chuongthien.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Bản 1.4.1: icon 2 app theo mẫu chủ dự án duyệt. Mỗi app có ảnh icon (lớp nền 108dp) và ảnh đơn sắc (icon theo chủ đề)
 * ở đủ 5 mật độ, đúng cỡ; icon Bell Remote khác icon app chuông.
 */
class IconTest {
    private val sizes = mapOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)

    /** Rộng, cao đọc ở khối IHDR đầu file PNG (máy test Android không có javax.imageio). */
    private fun pngSize(f: File): Pair<Int, Int> {
        val b = f.readBytes()
        assertTrue(f.path, b.size > 24 && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() && b[3] == 'G'.code.toByte())
        fun int(o: Int) = (b[o].toInt() and 255 shl 24) or (b[o + 1].toInt() and 255 shl 16) or (b[o + 2].toInt() and 255 shl 8) or (b[o + 3].toInt() and 255)
        return int(16) to int(20)
    }

    @Test fun bothAppsHaveEveryDensityAtTheRightSize() {
        for (flavor in listOf("main", "remote")) for ((d, px) in sizes) for (n in listOf("ic_launcher_art", "ic_launcher_mono")) {
            val f = File("src/$flavor/res/mipmap-$d/$n.png")
            assertTrue(f.path, f.isFile)
            assertEquals(f.path, px to px, pngSize(f))
        }
    }

    @Test fun remoteIconDiffersFromBellIcon() {
        for (d in sizes.keys) assertFalse(d, File("src/main/res/mipmap-$d/ic_launcher_art.png").readBytes()
            .contentEquals(File("src/remote/res/mipmap-$d/ic_launcher_art.png").readBytes()))
    }

    @Test fun adaptiveIconUsesTheNewImages() {
        val xml = File("src/main/res/mipmap-anydpi/ic_launcher.xml").readText()
        assertTrue(xml.contains("@mipmap/ic_launcher_art"))
        assertTrue(xml.contains("@mipmap/ic_launcher_mono"))
        assertFalse("icon vẽ cũ đã bỏ", File("src/main/res/drawable/ic_launcher_foreground.xml").exists())
        assertFalse("icon vẽ cũ đã bỏ", File("src/remote/res/drawable/ic_launcher_foreground.xml").exists())
    }
}
