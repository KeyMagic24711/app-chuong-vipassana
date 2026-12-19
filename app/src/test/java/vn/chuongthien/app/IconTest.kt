package vn.chuongthien.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

/**
 * Bản 1.4.1: icon 2 app theo mẫu chủ dự án duyệt. Mỗi app có ảnh icon (lớp nền 108dp) và ảnh đơn sắc (icon theo chủ đề)
 * ở đủ 5 mật độ, đúng cỡ; icon Bell Remote khác icon app chuông.
 */
class IconTest {
    private val sizes = mapOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)

    @Test fun bothAppsHaveEveryDensityAtTheRightSize() {
        for (flavor in listOf("main", "remote")) for ((d, px) in sizes) for (n in listOf("ic_launcher_art", "ic_launcher_mono")) {
            val f = File("src/$flavor/res/mipmap-$d/$n.png")
            assertTrue(f.path, f.isFile)
            val img = ImageIO.read(f)
            assertEquals(f.path, px, img.width)
            assertEquals(f.path, px, img.height)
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
