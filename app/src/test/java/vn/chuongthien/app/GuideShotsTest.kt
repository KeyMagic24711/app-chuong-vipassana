package vn.chuongthien.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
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
import java.io.File

/**
 * Bản 1.2, Bước 11: chụp ảnh minh họa cho Hướng dẫn sử dụng (giao diện sáng, tối đa 8 ảnh, nén JPEG nhỏ).
 * Mỗi ảnh chụp 2 lần: tiếng Việt vào guide/, tiếng Anh vào guide/en/ (bản hướng dẫn tiếng Anh, anh duyệt 16/12).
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
        // Mỗi test chụp tiếng Việt rồi tiếng Anh; setContent chỉ gọi được một lần nên nội dung đổi theo Lang.
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val en = Guide.IMAGES_EN.entries.first { it.value.substringAfterLast('/') == asset.substringAfterLast('/') }.value
        Lang.set(ctx, Lang.VI)
        TextSize.set(ctx, 1)
        rule.setContent { ChuongTheme(1) { key(Lang.en) { content() } } }
        capture(asset)
        Lang.set(ctx, Lang.EN)
        capture(en)
        Lang.set(ctx, Lang.VI)
        rule.waitForIdle()
    }

    private fun capture(asset: String) {
        repeat(4) { rule.waitForIdle(); Thread.sleep(150) }
        val rel = asset.removePrefix("guide/")
        val png = File("build/guide-shots-raw/${rel.substringBeforeLast('.')}.png")
        png.parentFile?.mkdirs()
        rule.onRoot().captureRoboImage(png.path, roborazziOptions = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)))
        val file = File(out, rel)
        toJpeg(png, file)
        assertTrue(file.path, file.length() in 1..150_000)
    }

    /**
     * Roborazzi đã thu ảnh còn một nửa (540 điểm ảnh ngang); ở đây nén sang JPEG chất lượng 75.
     * Robolectric không nén được thì giữ PNG (app vẫn đọc được vì BitmapFactory nhận theo nội dung file).
     */
    private fun toJpeg(png: File, jpg: File) {
        jpg.parentFile?.mkdirs()
        val bmp = android.graphics.BitmapFactory.decodeFile(png.path)
        val ok = bmp != null && runCatching {
            jpg.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, it) }
        }.getOrDefault(false) && jpg.length() > 0
        if (!ok) png.copyTo(jpg, overwrite = true)
        println("Ảnh hướng dẫn: ${jpg.name} ${jpg.length() / 1024} KB" + if (ok) "" else " (PNG)")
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

    /** Đủ ảnh cho mọi dòng trong bảng, không quá 8 ảnh mỗi thứ tiếng, tổng mỗi thứ tiếng nhỏ (APK không tăng quá nhiều). */
    @Test fun zzAllShotsSmall() {
        assertTrue(Guide.IMAGES.size <= 8)
        assertEquals(Guide.IMAGES.size, Guide.IMAGES_EN.size)
        for (dir in listOf(out, File(out, "en"))) {
            val files = dir.listFiles { f -> f.name.endsWith(".jpg") }.orEmpty()
            if (files.size == Guide.IMAGES.size) assertTrue(files.sumOf { it.length() }.toString(), files.sumOf { it.length() } < 700_000)
        }
    }
}
