package vn.chuongthien.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.ui.*

/** Ảnh chụp mọi màn chính: sáng/tối, cỡ chữ nhỏ/lớn, Tiếng Việt/English. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class ScreenshotTest(private val variant: String, private val dark: Boolean, private val scale: Float, private val en: Boolean, private val size: Int) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun data() = listOf(
            arrayOf<Any>("sang", false, 1f, false, 1),
            arrayOf<Any>("toi", true, 1f, false, 1),
            arrayOf<Any>("chu-nho", false, 0.85f, false, 1),
            arrayOf<Any>("chu-lon", false, 1.3f, false, 1),
            // Cỡ chữ Rất lớn trong app cộng cỡ chữ máy 1.3: tổng 1.69 lần.
            arrayOf<Any>("rat-lon", false, 1.3f, false, 3),
            arrayOf<Any>("en-sang", false, 1f, true, 1),
            arrayOf<Any>("en-toi", true, 1f, true, 1),
        )
    }

    @get:Rule val rule = createComposeRule()

    private val dir = System.getProperty("shots.dir") ?: "build/shots"

    private fun shot(name: String, ready: String? = null, content: @Composable () -> Unit) {
        Lang.set(ApplicationProvider.getApplicationContext(), if (en) Lang.EN else Lang.VI)
        TextSize.set(ApplicationProvider.getApplicationContext(), size)
        rule.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, scale)) {
                ChuongTheme(if (dark) 2 else 1) { content() }
            }
        }
        // Danh sách đọc từ cơ sở dữ liệu xong mới chụp, không thì ảnh trống.
        if (ready != null) rule.waitMain { rule.onAllNodesWithText(ready, substring = true).fetchSemanticsNodes().isNotEmpty() }
        repeat(4) { rule.waitForIdle(); Thread.sleep(150) }
        rule.onRoot().captureRoboImage("$dir/$name-$variant.png")
    }

    private val n = {}

    /** Cố định 4 giờ sáng: mọi chuông còn ở phía trước, ảnh không đổi theo giờ chạy test. */
    @org.junit.Before fun fixClock() { vn.chuongthien.app.ui.clock = { java.time.LocalDate.now().atTime(4, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() } }
    @org.junit.After fun realClock() { vn.chuongthien.app.ui.clock = System::currentTimeMillis }

    @Test fun today() = shot("01-hom-nay", ready = "05:00") { TodayScreen(n, {}, n, n, n, n, {}) }
    @Test fun programs() = shot("02-chuong-trinh") { ProgramsScreen(n, {}, n) }
    @Test fun program10() = shot("03-khoa-10-ngay") { ProgramScreen(2, n, {}, {}, { _, _ -> }, {}, {}) }
    @Test fun programDefault() = shot("04-ngay-thuong") { ProgramScreen(1, n, {}, {}, { _, _ -> }, {}, {}) }
    @Test fun schedule() = shot("05-lich-khoa-thien") { ScheduleScreen(n, n, {}) }
    @Test fun addRun() = shot("06-them-lich") { AddRunScreen(0, n) }
    @Test fun startCourse() = shot("07-bat-dau-khoa") { StartCourseScreen(n) }
    @Test fun settings() = shot("08-cai-dat") { SettingsScreen(n, 0, {}, {}) }
    @Test fun speaker() = shot("09-loa") { SpeakerScreen(n) }
    @Test fun backup() = shot("10-sao-luu") { BackupScreen(n, n) }
    @Test fun admin() = shot("11-quan-tri") { AdminScreen(n) }
    @Test fun check() = shot("12-khac-phuc") { CheckScreen(n, false) }
    @Test fun pin() = shot("13-ghim") { PinScreen(n) }
    @Test fun create() = shot("14-tao-chuong-trinh") { CreateProgramScreen(n, {}) }
    @Test fun edit() = shot("15-sua-chuong") { EditBellScreen(EditTarget(programId = 1), n, {}) }
    @Test fun ringtones() = shot("16-nhac-chuong") { RingtonesScreen(n) }
    @Test fun history() = shot("19-lich-su") { HistoryScreen(n) }
    @Test fun firstSetup() = shot("20-thiet-lap-ban-dau") { CheckScreen(n, true) }
    @Test fun ring() = shot("17-chuong-dang-keu") {
        RingContent(RingService.RingState(title = "Thiền nhóm", at = System.currentTimeMillis(), output = "Loa ngoài", preview = false,
            plan = "Ngày 3 · Khóa 10 ngày", track = "Tụng mở đầu", startedAt = System.currentTimeMillis(), autoOffAt = System.currentTimeMillis() + 754_000), n)
    }
    @Test fun ringPreview() = shot("18-phat-thu") {
        RingContent(RingService.RingState(title = "Thức dậy", at = System.currentTimeMillis(), output = "Loa điện thoại", preview = true,
            plan = "Ngày không có khóa thiền", track = "9 tiếng chuông", startedAt = System.currentTimeMillis()), n)
    }
}
