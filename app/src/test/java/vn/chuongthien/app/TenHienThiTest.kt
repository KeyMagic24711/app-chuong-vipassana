package vn.chuongthien.app

import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.SelectAllField

/**
 * Ô Tên hiển thị của nhạc chuông (hộp Thêm nhạc chuông, Sửa nhạc chuông).
 * Ý 5 (mockup H): chạm lần đầu thì bôi đen cả tên, gõ là thay luôn.
 * Góp ý anh khi soát thu7 (video 16/12): tên dài thì kéo con trỏ ra mép phải cuộn tới được chữ cuối, như app khác;
 * ô dùng ô gõ chữ có sẵn của Android, một dòng, cuộn ngang.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TenHienThiTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val long = "Minimal-Short-Instr_Tiếng Việt_English_Group Sitting_GroupSitting_VIA_1985"

    private fun field(onName: (String) -> Unit): EditText {
        var name by mutableStateOf(long)
        rule.setContent { ChuongTheme(1) { Box(Modifier.width(200.dp)) { SelectAllField(name, { name = it; onName(it) }, "Tên hiển thị") } } }
        rule.waitForIdle()
        return rule.activity.window.decorView.findViewWithTag("name-field")
    }

    @Test fun nameFieldSelectsAllOnFirstTap() {
        var got = long
        val et = field { got = it }
        assertEquals(long, et.text.toString())
        rule.runOnUiThread { et.requestFocus() }
        rule.waitForIdle()
        assertTrue(et.isFocused)
        assertEquals(0, et.selectionStart)
        assertEquals(long.length, et.selectionEnd)
        // Gõ khi cả tên đang bôi đen: thay luôn.
        rule.runOnUiThread { et.text.replace(et.selectionStart, et.selectionEnd, "Thiền nhóm 1985") }
        rule.waitForIdle()
        assertEquals("Thiền nhóm 1985", got)
    }

    @Test fun longNameStaysOnOneLineAndScrollsSideways() {
        val et = field {}
        // Một dòng, cuộn ngang: đặt con trỏ ở đâu ô cũng cuộn tới đó (kéo con trỏ ra mép là cuộn tiếp).
        assertEquals(1, et.maxLines)
        assertTrue(et.isHorizontallyScrollable)
        rule.runOnUiThread { et.requestFocus(); et.setSelection(long.length) }
        rule.waitForIdle()
        assertEquals(long.length, et.selectionStart)
        assertEquals(long, et.text.toString())
    }
}
