package vn.chuongthien.app.remote

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.FakeServer
import vn.chuongthien.app.Lang
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.tuxa.Link
import vn.chuongthien.app.ui.ChuongTheme

/**
 * Bản 1.4, mockup R1, R2, R4: các màn của Bell Remote với Worker giả. Không màn nào hỏi mạng lặp lại khi chỉ mở ra
 * (vòng hỏi duy nhất là lúc chờ máy chuông xác nhận ghép), nên test không treo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class RemoteUiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var server: FakeServer
    private val bell = "00000000000000aa"

    private val sentCmds = java.util.Collections.synchronizedList(ArrayList<JSONObject>())

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        RemoteCore.Conf(ctx).primaryId = ""
        sentCmds.clear()
        server = FakeServer { req ->
            val p = req.path.removePrefix("/v1/remote/")
            val body = runCatching { JSONObject(String(req.body, Charsets.UTF_8)) }.getOrDefault(JSONObject())
            fun j(code: Int, o: JSONObject) = FakeServer.Resp(code, o.toString())
            when {
                p == "register" -> j(200, JSONObject().put("id", "0123456789abcdef").put("key", "r".repeat(43)))
                p == "devices" -> j(200, JSONObject().put("master", false).put("items", JSONArray()
                    .put(JSONObject().put("id", bell).put("name", "Thiền đường").put("seen", System.currentTimeMillis()).put("proto", 1)
                        .put("status", JSONObject().put("battery", 76).put("at", 1).put("ringing", "Chuông sáng")))
                    .put(JSONObject().put("id", "00000000000000bb").put("name", "Máy cũ").put("proto", 0).put("status", JSONObject()))))
                p == "master/activate" -> j(403, JSONObject().put("error", "sai").put("left", 2))
                p == "devices/$bell/snapshot" -> j(404, JSONObject().put("error", "chưa có"))
                p == "devices/$bell/commands" && req.method == "POST" -> {
                    sentCmds += body
                    j(200, JSONObject().put("id", "cmd-1").put("state", "done").put("result", JSONObject()))
                }
                p == "devices/$bell/commands/cmd-1" -> j(200, JSONObject().put("state", "done").put("result", JSONObject()))
                else -> j(404, JSONObject())
            }
        }
        Link.api = server.base + "/v1/remote/"
    }

    @After fun down() {
        server.stop()
        Link.api = Cloud.API + "remote/"
        Store.select(ctx, null)
    }

    private fun waitText(t: String) = rule.waitUntil(10_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun listShowsDevicesAndWhichNeedUpdate() {
        rule.setContent { ChuongTheme(1) { RemoteApp() } }
        waitText("Thiền đường")
        rule.onNodeWithText("Liên lạc vừa xong", substring = true).assertExists()
        rule.onNodeWithText("Pin 76%").assertExists()
        rule.onNodeWithText("Máy cũ").assertExists()
        rule.onNodeWithText("Máy cần cập nhật").assertExists()
        // Bản 1.5: không để lộ chữ "Máy phụ" hay "Máy chủ" trên giao diện thường.
        rule.onAllNodesWithText("Máy phụ", substring = true, ignoreCase = true).assertCountEquals(0)
        rule.onAllNodesWithText("Máy chủ", substring = true, ignoreCase = true).assertCountEquals(0)
        rule.onAllNodesWithText("Đang kêu", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Thêm máy bằng mã hoặc QR").assertExists()
    }

    @Test fun openingDeviceShowsBannerAndNoDataNote() {
        rule.setContent { ChuongTheme(1) { RemoteApp() } }
        waitText("Thiền đường")
        rule.onNodeWithText("Thiền đường").performClick()
        rule.onNodeWithText("Đang điều khiển: Thiền đường").assertExists()
        waitText("Máy chưa gửi dữ liệu")
        rule.onNodeWithText("1 tiếng").assertExists()
        rule.onNodeWithText("3 tiếng").assertExists()
        rule.onNodeWithText("6 tiếng").assertExists()
        rule.onNodeWithText("9 tiếng").assertExists()
        rule.onNodeWithText("Dừng chuông").assertExists()
        rule.onNodeWithText("Thử chuông").assertExists()
        rule.onNodeWithText("Âm lượng").assertExists()
        rule.onNodeWithText("Cập nhật app chuông").assertExists()
        rule.onNodeWithText("Mật khẩu máy chuông").assertExists()
        rule.onNodeWithText("Đổi mật khẩu máy chuông").assertExists()
        rule.onAllNodesWithText("Đang kêu", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Quản trị", substring = true, ignoreCase = true).assertCountEquals(0)
        assertEquals(bell, Store.deviceId)
        assertEquals(bell, RemoteCore.Conf(ctx).primaryId)
    }

    /** Bản 1.5: chọn số tiếng chuông (1/3/6/9 tiếng) và gửi uri đúng định dạng raw:bell_<n>. */
    @Test fun testBellSendsSelectedStrikesUri() {
        rule.setContent { ChuongTheme(1) { RemoteApp() } }
        waitText("Thiền đường")
        rule.onNodeWithText("Thiền đường").performClick()
        waitText("Thử chuông")
        rule.onNodeWithText("6 tiếng").performScrollTo().performClick()
        rule.onNodeWithText("Thử chuông").performScrollTo().performClick()
        rule.waitUntil(5_000) { sentCmds.isNotEmpty() }
        val sent = sentCmds.last()
        assertEquals("test_bell", sent.getString("type"))
        assertEquals("raw:bell_6", sent.getJSONObject("body").getString("uri"))
    }

    @Test fun tenTapsOnVersionOpenMasterScreen() {
        rule.setContent { ChuongTheme(1) { RemoteApp() } }
        waitText("Thiền đường")
        val v = rule.onNodeWithText("Phiên bản", substring = true)
        v.performScrollTo()
        repeat(9) { v.performClick() }
        rule.onNodeWithText("Kích hoạt máy chủ").assertDoesNotExist()
        v.performClick()
        rule.onNodeWithText("Kích hoạt máy chủ").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("sai-ma")
        rule.onNodeWithText("Kích hoạt").performClick()
        waitText("Mã chủ không đúng. Còn 2 lần thử.")
    }

    /** Bản 1.4.2: phải chạm 10 lần liền nhau; ngừng quá 1,5 giây thì đếm lại từ đầu. */
    @Test fun versionTapsMustBeQuick() {
        val t = SecretTaps()
        var now = 100_000L
        repeat(9) { assertFalse(t.tap(now)); now += 300 }
        now += 2_000
        repeat(9) { assertFalse("ngừng lâu thì đếm lại", t.tap(now)); now += 300 }
        assertTrue(t.tap(now))
        assertFalse("mở xong thì đếm lại", t.tap(now + 300))
    }

    @Test fun updateWording() {
        assertEquals("Máy đang dùng bản mới nhất (1.4).", updateText(RemoteCore.State.Done(JSONObject().put("latest", true).put("version", "1.4"))))
        assertEquals("Máy đã tải bản 1.4.1. Ở máy chuông, bấm thông báo để cài.", updateText(RemoteCore.State.Done(JSONObject().put("ready", true).put("version", "1.4.1"))))
        assertEquals("Đã gửi. Máy sẽ tự tải bản mới khi nhận lệnh.", updateText(RemoteCore.State.Pending))
    }

    @Test fun resultWording() {
        assertEquals("Máy đã nhận ✓", stateText(RemoteCore.State.Done(JSONObject())))
        assertEquals("Máy chưa nhận. Máy sẽ nhận khi có mạng.", stateText(RemoteCore.State.Pending))
        assertEquals("Máy không nhận kịp, lệnh đã hủy.", stateText(RemoteCore.State.Expired))
        assertEquals("Máy vừa bị sửa tại chỗ. Đã tải lại bản mới, bạn sửa lại giúp.", stateText(RemoteCore.State.Failed(JSONObject().put("conflict", true))))
        assertEquals("Máy cần cập nhật lên bản 1.4 mới điều khiển được.", stateText(RemoteCore.State.Failed(JSONObject().put("update", true))))
    }
}
