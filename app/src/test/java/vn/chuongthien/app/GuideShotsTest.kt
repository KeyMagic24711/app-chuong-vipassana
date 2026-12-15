package vn.chuongthien.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.ui.*
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

/**
 * Bản 1.2, Bước 11: chụp ảnh minh họa cho Hướng dẫn sử dụng (tiếng Việt, giao diện sáng, tối đa 8 ảnh, nén JPEG nhỏ).
 * Workflow chạy test này trước khi dựng APK với GUIDE_DIR = app/src/main/assets/guide, nên ảnh luôn khớp giao diện bản đó.
 * Chạy thường thì ảnh ra build/guide-shots (không đụng vào assets).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h760dp-xxhdpi")
class GuideShotsTest {
    @get:Rule val rule = createComposeRule()

    private val out = File(System.getenv("GUIDE_DIR") ?: "build/guide-shots")
    private val n = {}

    private fun shot(asset: String, content: @Composable () -> Unit) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        Lang.set(ctx, Lang.VI)
        TextSize.set(ctx, 1)
        rule.setContent { ChuongTheme(1) { content() } }
        repeat(4) { rule.waitForIdle(); Thread.sleep(150) }
        val png = File("build/guide-shots-raw/${asset.substringAfter('/').substringBefore('.')}.png")
        png.parentFile?.mkdirs()
        rule.onRoot().captureRoboImage(png.path)
        val file = File(out, asset.substringAfter('/'))
        toJpeg(png, file)
        assertTrue(file.path, file.length() in 1..150_000)
    }

    /** Thu nhỏ còn 540 điểm ảnh bề ngang (nửa màn 1080) và nén JPEG chất lượng 0.75. */
    private fun toJpeg(png: File, jpg: File) {
        System.setProperty("java.awt.headless", "true")
        val src = ImageIO.read(png)
        val w = 540
        val h = src.height * w / src.width
        val dst = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        dst.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            drawImage(src, 0, 0, w, h, null)
            dispose()
        }
        jpg.parentFile?.mkdirs()
        val writer = ImageIO.getImageWritersByFormatName("jpg").next()
        val param = writer.defaultWriteParam.apply { compressionMode = ImageWriteParam.MODE_EXPLICIT; compressionQuality = 0.75f }
        ImageIO.createImageOutputStream(jpg).use { s -> writer.output = s; writer.write(null, IIOImage(dst, null, null), param) }
        writer.dispose()
    }

    private fun asset(caption: String) = Guide.IMAGES.getValue(caption)

    @Test fun firstSetup() = shot(asset("Ảnh: màn Thiết lập ban đầu.")) { CheckScreen(n, true) }
    @Test fun today() = shot(asset("Ảnh: màn Hôm nay có chuông kế tiếp.")) { TodayScreen(n, {}, n, n, n, n, {}) }
    @Test fun create() = shot(asset("Ảnh: màn Tạo chương trình với 4 công tắc.")) { CreateProgramScreen(n, {}) }
    @Test fun days() = shot(asset("Ảnh: danh sách 3 ngày.")) { ProgramScreen(2, n, {}, {}, { _, _ -> }, {}, {}) }
    @Test fun addRun() = shot(asset("Ảnh: màn Thêm lịch khóa thiền.")) { AddRunScreen(0, n) }
    @Test fun check() = shot(asset("Ảnh: màn Khắc phục sự cố.")) { CheckScreen(n, false) }

    /** Ví dụ trong hướng dẫn: Phần 1 là 9 tiếng chuông phát lúc 17:50, Phần 2 là bài tụng kết thúc lúc 18:00. */
    @Test fun combo() = shot(asset("Ảnh: chuông kết hợp 2 phần.")) {
        val bell = Ringtone(id = 1, name = "9 tiếng chuông", uri = "raw:a", durationMs = 180_000)
        val chant = Ringtone(id = 2, name = "Bài tụng mở đầu", uri = "raw:b", durationMs = 420_000)
        val ext = Ext(Ext.COMBO, listOf(
            Part(listOf(listOf(1L)), timing = Part.START),
            Part(listOf(listOf(2L)), timing = Part.END, sec = 18 * 3600),
        ))
        val at = (17 * 60 + 50) * 60_000L
        val tl = Timeline.Result(listOf(
            Timeline.Seg(at, 1, 180_000, 0, 0),
            Timeline.Seg(18 * 3600_000L - 420_000, 2, 420_000, 1, 180_000),
        ), null)
        Column(Modifier.fillMaxSize().background(pal.bg).padding(16.dp)) {
            ExtEditor(open = true, onToggleOpen = {}, ext = ext, ringtoneId = 1, ringtones = listOf(bell, chant),
                today = 0, timeline = tl, overlapPart = null, onChange = {})
        }
    }

    /** Đủ ảnh cho mọi dòng trong bảng, không quá 8 ảnh, tổng nhỏ (APK không tăng quá nhiều). */
    @Test fun zzAllShotsSmall() {
        assertTrue(Guide.IMAGES.size <= 8)
        val files = out.listFiles { f -> f.name.endsWith(".jpg") }.orEmpty()
        if (files.size == Guide.IMAGES.size) assertTrue(files.sumOf { it.length() }.toString(), files.sumOf { it.length() } < 700_000)
    }
}
