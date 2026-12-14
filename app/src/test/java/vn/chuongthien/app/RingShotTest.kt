package vn.chuongthien.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.ui.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class RingShotTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dir = System.getProperty("shots.dir") ?: "build/shots"

    private fun shot(name: String, size: Int, content: @Composable () -> Unit) {
        Lang.set(ctx, Lang.VI)
        TextSize.set(ctx, size)
        rule.setContent { ChuongTheme(1) { content() } }
        repeat(4) { rule.waitForIdle(); Thread.sleep(200) }
        captureScreenRoboImage("$dir/chuong/$name.png")
        TextSize.set(ctx, 1)
    }

    private val st get() = RingService.RingState(
        title = "Thiền nhóm buổi sáng", at = System.currentTimeMillis(), output = "Loa Bluetooth: Loa hội trường", preview = true,
        warning = "Mức âm lượng đang thấp, có thể nghe không rõ", plan = "Ngày 3 · Khoá 10 ngày", track = "Chuông chùa buổi sáng rất dài để thử xuống dòng",
        autoOffAt = System.currentTimeMillis() + 95_000, audio = "Báo thức · 12/15",
    )

    @Test fun normal() = shot("binh-thuong", 1) { RingContent(st, {}) }
    @Test fun groupSit() = shot("thien-chung", 1) { RingContent(st.copy(groupSit = true), {}, { 30_000 to 120_000 }) }
    @Test fun groupSitVeryLarge() = shot("thien-chung-rat-lon", 3) { RingContent(st.copy(groupSit = true), {}, { 30_000 to 120_000 }) }
    @Test fun veryLarge() = shot("rat-lon", 3) { RingContent(st, {}) }
}
