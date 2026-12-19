package vn.chuongthien.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.tuxa.BellLink
import vn.chuongthien.app.tuxa.Link
import vn.chuongthien.app.ui.AdminScreen
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.RemoteControlScreen
import vn.chuongthien.app.ui.pairCodeShown
import vn.chuongthien.app.ui.pairQrText
import java.util.Collections

/**
 * Bản 1.4, mockup R7, R7b: Quản trị › Điều khiển từ xa trên máy chuông. Công tắc mặc định bật (phương án B), tắt thì
 * không tạo được mã ghép; mở màn khi máy chưa đăng ký không gọi mạng; ghép máy phụ cần máy chuông cho phép.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TuXaUiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var server: FakeServer
    private val calls = Collections.synchronizedList(ArrayList<Pair<String, JSONObject>>())
    private val auth = "Device 0123456789abcdef." + "k".repeat(43)

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        server = FakeServer { req ->
            val body = runCatching { JSONObject(String(req.body, Charsets.UTF_8)) }.getOrDefault(JSONObject())
            val p = req.path.removePrefix("/v1/remote/")
            calls += (req.method + " " + p) to body
            fun j(o: JSONObject) = FakeServer.Resp(200, o.toString())
            when {
                p == "register" -> j(JSONObject().put("id", "0123456789abcdef").put("key", "k".repeat(43)))
                req.headers["authorization"] != auth -> FakeServer.Resp(401, "{}")
                p == "pair/new" -> j(JSONObject().put("code", "K7Q2M9XD").put("expires", System.currentTimeMillis() + 600_000))
                p == "pair/pending" -> j(JSONObject().put("pending", JSONObject().put("code", "K7Q2M9XD").put("remote", JSONObject().put("id", "fedcba9876543210").put("name", "Điện thoại A54"))))
                p == "pair/confirm" -> j(JSONObject().put("state", if (body.optBoolean("ok")) "done" else "denied"))
                p == "bell/remotes" && req.method == "GET" -> j(JSONObject().put("items", JSONArray().put(JSONObject().put("id", "fedcba9876543210").put("name", "Điện thoại A54").put("at", 1_766_000_000_000L))))
                p.startsWith("bell/remotes/") -> j(JSONObject().put("removed", p.substringAfterLast('/')))
                p == "me" -> j(JSONObject().put("enabled", body.optBoolean("enabled", true)))
                else -> FakeServer.Resp(404, "{}")
            }
        }
        Link.api = server.base + "/v1/remote/"
        BellLink.tokenSource = { null }
    }

    @After fun down() {
        server.stop()
        Link.api = vn.chuongthien.app.data.Cloud.API + "remote/"
    }

    @Test fun switchOnByDefaultAndNoNetworkWhenNotRegistered() {
        assertTrue(BellLink.Conf(ctx).enabled)
        rule.setContent { ChuongTheme(1) { RemoteControlScreen(onBack = {}) } }
        rule.onNodeWithText("Cho phép điều khiển từ xa").assertExists()
        rule.onNodeWithText("Tắt thì không máy nào điều khiển được máy này").assertExists()
        rule.onNodeWithText("Chưa ghép máy nào").assertExists()
        rule.onNodeWithText("Máy điều khiển phụ").assertExists()
        rule.waitForIdle()
        assertTrue("Chưa đăng ký thì mở màn không gọi mạng", calls.isEmpty())
    }

    @Test fun switchedOffCannotCreateCode() {
        BellLink.Conf(ctx).enabled = false
        rule.setContent { ChuongTheme(1) { RemoteControlScreen(onBack = {}) } }
        rule.onNodeWithText("Tạo mã ghép").performClick()
        rule.onNodeWithText("Bật \"Cho phép điều khiển từ xa\" trước.").assertExists()
        rule.waitForIdle()
        assertTrue(calls.none { it.first == "POST pair/new" })
    }

    @Test fun adminHasRemoteControlRow() {
        rule.setContent { ChuongTheme(1) { AdminScreen(onBack = {}) } }
        rule.onNodeWithText("Điều khiển từ xa").assertExists()
        rule.onNodeWithText("Đang cho phép").assertExists()
    }

    @Test fun pairedPhonesListedWithRemove() {
        BellLink.Conf(ctx).apply { id = "0123456789abcdef"; key = "k".repeat(43) }
        rule.setContent { ChuongTheme(1) { RemoteControlScreen(onBack = {}) } }
        rule.waitUntil(5000) { rule.onAllNodesWithText("Gỡ").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Ghép", substring = true).assertExists()
        // Có máy phụ đang xin ghép: hiện hộp xác nhận R7b.
        rule.waitUntil(5000) { rule.onAllNodesWithText("Cho phép điều khiển máy này?").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("\"Điện thoại A54\" muốn điều khiển máy chuông này. Máy đó sẽ sửa được mọi thứ như đang cầm máy.").assertExists()
        rule.onNodeWithText("Không").performClick()
        rule.waitUntil(5000) { calls.any { it.first == "POST pair/confirm" } }
        assertFalse(calls.first { it.first == "POST pair/confirm" }.second.getBoolean("ok"))
    }

    @Test fun pairingCalls() = runBlocking {
        val code = BellLink.newPairCode(ctx)
        assertEquals("K7Q2M9XD", code?.first)
        assertEquals(1, calls.count { it.first == "POST register" })
        val p = BellLink.pending(ctx)
        assertEquals("Điện thoại A54", p?.remoteName)
        assertTrue(BellLink.confirm(ctx, "K7Q2M9XD", true))
        assertTrue(calls.last { it.first == "POST pair/confirm" }.second.getBoolean("ok"))
        assertEquals(listOf("Điện thoại A54"), BellLink.remotes(ctx)?.map { it.name })
        assertTrue(BellLink.removeRemote(ctx, "fedcba9876543210"))
        assertTrue(calls.any { it.first == "DELETE bell/remotes/fedcba9876543210" })
        // Công tắc tắt: không tạo mã.
        BellLink.Conf(ctx).enabled = false
        assertNull(BellLink.newPairCode(ctx))
    }

    @Test fun codeFormatAndQr() {
        assertEquals("K7Q2 M9XD", pairCodeShown("K7Q2M9XD"))
        assertEquals("VBPAIR:K7Q2M9XD", pairQrText("K7Q2M9XD"))
        val m = com.google.zxing.qrcode.QRCodeWriter().encode(pairQrText("K7Q2M9XD"), com.google.zxing.BarcodeFormat.QR_CODE, 100, 100)
        assertEquals(100, m.width)
    }
}
