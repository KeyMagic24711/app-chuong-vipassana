package vn.chuongthien.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onAllNodesWithText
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

    private fun shot(asset: String, ready: String? = null, content: @Composable () -> Unit) {
        // Mỗi test chụp tiếng Việt rồi tiếng Anh; setContent chỉ gọi được một lần nên nội dung đổi theo Lang.
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val en = Guide.IMAGES_EN.entries.first { it.value.substringAfterLast('/') == asset.substringAfterLast('/') }.value
        Lang.set(ctx, Lang.VI)
        TextSize.set(ctx, 1)
        // Như máy cài mới: chưa bật Chống bấm nhầm.
        vn.chuongthien.app.data.Prefs(ctx).askPassword = false
        rule.setContent { ChuongTheme(1) { key(Lang.en) { content() } } }
        // Danh sách đọc từ cơ sở dữ liệu xong mới chụp, cả hai thứ tiếng.
        fun ready() { if (ready != null) rule.waitMain { rule.onAllNodesWithText(ready, substring = true).fetchSemanticsNodes().isNotEmpty() } }
        ready()
        capture(asset)
        Lang.set(ctx, Lang.EN)
        rule.waitForIdle()
        ready()
        capture(en)
        Lang.set(ctx, Lang.VI)
        rule.waitForIdle()
    }

    @org.junit.Before fun fixClock() { vn.chuongthien.app.ui.clock = { java.time.LocalDate.now().atTime(4, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() } }
    @org.junit.After fun realClock() { vn.chuongthien.app.ui.clock = System::currentTimeMillis }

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

    @Test fun firstSetup() = shot(asset("Ảnh: màn Thiết lập ban đầu.")) { WizardScreen(onDone = n, onStartCourse = n) }
    @Test fun today() = shot(asset("Ảnh: màn Hôm nay có chuông kế tiếp."), ready = "05:00") { TodayScreen(n, {}, n, n, n, n, {}) }
    @Test fun create() = shot(asset("Ảnh: màn Tạo mẫu khóa.")) { CreateProgramScreen(n, {}) }
    @Test fun days() = shot(asset("Ảnh: danh sách 3 ngày.")) { ProgramScreen(2, n, {}, {}, { _, _ -> }, {}, {}) }
    @Test fun addRun() = shot(asset("Ảnh: màn Xếp khóa thiền.")) { AddRunScreen(0, n) }
    @Test fun check() = shot(asset("Ảnh: màn Kiểm tra máy.")) { CheckScreen(n, false) }

    /** Ví dụ trong hướng dẫn: 9 tiếng chuông lúc 17:50, phát thêm bài tụng kết thúc lúc 18:00. */
    @Test fun combo() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val id = kotlinx.coroutines.runBlocking {
            val db = vn.chuongthien.app.data.AppDb.get(ctx)
            val chant = db.ringtones().insert(Ringtone(name = "Bài tụng mở đầu", uri = "raw:b", durationMs = 420_000))
            val nine = db.ringtones().all().first { it.uri == "raw:bell_9" }.id
            db.bells().insert(vn.chuongthien.app.data.Bell(hour = 17, minute = 50, name = "Thiền chung", ringtoneId = nine, programId = 1, day = 0,
                parts = Ext(Ext.COMBO, listOf(Part(listOf(listOf(nine))), Part(listOf(listOf(chant)), timing = Part.END, sec = 18 * 3600))).toJson()))
        }
        shot(asset("Ảnh: chuông có bài phát thêm.")) { EditBellScreen(EditTarget(bellId = id), n, {}) }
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
