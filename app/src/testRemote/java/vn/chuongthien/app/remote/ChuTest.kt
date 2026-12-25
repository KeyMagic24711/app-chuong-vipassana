package vn.chuongthien.app.remote

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.runBlocking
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
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.FakeServer
import vn.chuongthien.app.Lang
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.khoa.Khoa
import vn.chuongthien.app.khoa.Muc
import vn.chuongthien.app.tap
import vn.chuongthien.app.tuxa.Link
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.waitMain
import java.util.Collections

/** Bản 1.6, Bước 8: app chủ cấp quyền, thu quyền, đặt mật khẩu vào và soạn khóa, với Worker giả trả lời như khoa.js. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h1400dp-xxhdpi", application = android.app.Application::class)
class ChuTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var server: FakeServer
    private val calls = Collections.synchronizedList(ArrayList<Pair<String, JSONObject>>())
    private val me = "0123456789abcdef"
    private val a1 = "a".repeat(64); private val a2 = "b".repeat(64)
    private val b1 = "%016x".format(1); private val b2 = "%016x".format(2)
    private val khoaOf = Collections.synchronizedMap(HashMap<String, List<String>>())
    private val active = Collections.synchronizedSet(HashSet<String>())
    @Volatile private var vao: JSONObject? = null
    @Volatile private var course = JSONObject()

    private fun json(o: JSONObject, code: Int = 200) = FakeServer.Resp(code, o.toString())
    private fun app(id: String, code: String, kind: String, name: String) = JSONObject().put("id", id).put("code", code).put("kind", kind).put("model", "Samsung A14").put("name", name)
        .put("app", "1.6").put("seen", System.currentTimeMillis()).put("active", id in active).put("khoa", JSONArray(khoaOf[id].orEmpty())).put("vao", vao != null).put("blocked", false)

    private var isChu = false; private var granted = false; private var activated = false

    @Before fun up() {
        Khoa.sp(ctx).edit().clear().commit()
        Lang.set(ctx, Lang.VI)
        ctx.getSharedPreferences("chu", 0).edit().clear().commit()
        khoaOf.clear(); active.clear(); vao = null
        course = JSONObject().put("id", "khoa-thu").put("name", "Khóa thử").put("days", 1).put("ver", 1).put("sort", 1)
            .put("lich", JSONArray("""[[{"t":"09:00","b":"$b1"},{"t":"09:20","b":"$b2"}]]"""))
            .put("bai", JSONArray().put(JSONObject().put("id", b1).put("file", "D01_0900_a.mp3").put("title", "Bài mở đầu").put("ms", 1_800_000).put("size", 9).put("ver", 1))
                .put(JSONObject().put("id", b2).put("file", "D01_1000_b.mp3").put("title", "Bài giữa").put("ms", 183_000).put("size", 9).put("ver", 1)))
        server = FakeServer { r ->
            val b = runCatching { JSONObject(String(r.body, Charsets.UTF_8)) }.getOrDefault(JSONObject())
            val p = r.path.removePrefix("/v1/").substringBefore('?')
            calls += (r.method + " " + p) to b
            when {
                p == "remote/register" -> json(JSONObject().put("id", me).put("key", "r".repeat(43)))
                p == "remote/master/activate" -> if (b.optString("code") == "dung-ma") json(JSONObject().put("master", true)) else json(JSONObject().put("left", 4), 403)
                p == "remote/devices" -> json(JSONObject().put("master", true).put("items", JSONArray().put(JSONObject().put("id", "00000000000000aa").put("name", "Thiền đường").put("seen", 1L).put("app", "1.6").put("proto", 1).put("status", JSONObject()))))
                // Máy chủ (nhận ra nhờ X-Device) dùng được mọi khóa mà không cần tự cấp quyền; app khác thì theo quyền được cấp.
                p == "khoa/hello" -> if (r.headers["x-device"] == "$me." + "r".repeat(43) && isChu) json(JSONObject().put("state", "on").put("chu", true).put("khoa", JSONArray().put(course)))
                    else if (granted) json(JSONObject().put("state", if (activated) "on" else "wait").put("khoa", JSONArray().put(course))) else json(JSONObject().put("state", "none"))
                p == "khoa/activate" -> { activated = true; json(JSONObject().put("state", "on").put("khoa", JSONArray().put(course))) }
                r.headers["authorization"] != "Device $me." + "r".repeat(43) -> json(JSONObject(), 404)
                p == "khoa/chu/app" -> json(JSONObject().put("items", JSONArray().put(app(a1, "K7M2", "bell", "")).put(app(a2, "QX39", "remote", "Người B"))))
                p == "khoa/chu/khoa" && r.method == "GET" -> json(JSONObject().put("items", JSONArray().put(course)))
                p.endsWith("/quyen") -> {
                    val id = p.split("/")[3]; val l = b.getJSONArray("khoa").let { x -> List(x.length()) { x.getString(it) } }
                    val first = khoaOf[id].isNullOrEmpty(); khoaOf[id] = l
                    if (l.isEmpty()) active.remove(id)
                    json(JSONObject().put("khoa", JSONArray(l)).put("ma", if (first && l.isNotEmpty()) "482915" else JSONObject.NULL))
                }
                p.endsWith("/ma") -> json(JSONObject().put("ma", "730264"))
                p.endsWith("/vao") -> { vao = b.getJSONObject("vao"); json(JSONObject().put("vao", true)) }
                p == "khoa/chu/khoa/khoa-thu" && r.method == "PUT" -> { course = JSONObject(course.toString()).put("name", b.getString("name")).put("days", b.getInt("days")).put("lich", b.getJSONArray("lich")).put("ver", 2); json(course) }
                p.startsWith("khoa/chu/khoa/khoa-thu/bai/") -> json(JSONObject().put("id", "%016x".format(3)).put("file", p.substringAfterLast('/')).put("title", "Bài mới").put("ms", 60_000).put("size", r.body.size).put("ver", 1))
                else -> json(JSONObject(), 200)
            }
        }
        Link.api = server.base + "/v1/remote/"; Khoa.api = server.base + "/v1/khoa/"
    }

    @After fun down() { server.stop(); Link.api = Cloud.API + "remote/"; Khoa.api = Cloud.API + "khoa/"; RemoteCore.Conf(ctx).forgetId() }

    private fun sees(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(t: String) = rule.waitMain { sees(t) }
    private fun shot(n: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(60) }; @OptIn(ExperimentalRoborazziApi::class) captureScreenRoboImage((System.getProperty("shots.dir") ?: "build/shots") + "/khoa/chu-$n.png") }

    @Test fun asksCodeThenGrantsAndRevokes() {
        rule.setContent { ChuongTheme(1) { MasterScreen {} } }
        assertFalse("tiêu đề không nói đây là gì", sees("Máy chủ") || sees("hướng dẫn"))
        rule.onNodeWithContentDescription("Mã").performTextInput("sai")
        rule.onNodeWithText("Tiếp").tap()
        wait("Mã chưa đúng, còn 4 lần.")
        rule.onNodeWithContentDescription("Mã").performTextInput("dung-ma")
        rule.onNodeWithText("Tiếp").tap()
        wait("Khóa thử")
        wait("Chưa cho app nào.")
        shot("chinh")
        rule.onNodeWithText("Cho thêm app").tap()
        rule.onNodeWithContentDescription("Mã app của họ, 4 ký tự").performTextInput("zzzz")
        rule.onNodeWithText("Tiếp").tap(); wait("Chưa thấy app này")
        rule.onNodeWithContentDescription("Mã app của họ, 4 ký tự").performTextReplacement("k7m2")
        shot("them")
        rule.onNodeWithText("Tiếp").tap()
        wait("Được dùng khóa nào")
        rule.onNodeWithText("Khóa thử").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        wait("482 915")
        wait("Chưa đặt mật khẩu")
        rule.onNodeWithContentDescription("Lần nào vào cũng phải nhập, chữ và số").performTextInput("Anicca08")
        rule.onNodeWithText("Lưu mật khẩu").performScrollTo().tap()
        rule.waitMain { vao != null && !sees("Chưa đặt mật khẩu") }
        // Chỉ gửi dạng băm, app chuông so đúng với cách băm này.
        assertFalse("Anicca08" in vao.toString())
        assertEquals(vao!!.getString("hash"), Khoa.derive("anicca08", vao!!.getString("salt"), vao!!.getInt("iter")))
        shot("app")
        rule.onNodeWithText("Tạo mã khác").performScrollTo().tap(); wait("730 264")
        rule.onAllNodesWithText("Khóa thử")[0].performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        wait("Thu hồi Khóa thử?")
        rule.onNodeWithText("Thu hồi").tap()
        rule.waitMain { khoaOf[a1].orEmpty().isEmpty() && sees("Bật một khóa") }
        assertNull(Chu.ma(ctx, a1))
    }

    @Test fun editsCourse() {
        RemoteCore.Conf(ctx).master = true
        khoaOf[a2] = listOf("khoa-thu"); active += a2
        rule.setContent { ChuongTheme(1) { ChuApp {} } }
        wait("Người B"); wait("Đã kích hoạt")
        rule.onNodeWithText("Soạn").tap()
        wait("chồng 10 phút"); wait("Mọi người đã nhận")
        shot("soan")
        rule.onNodeWithText("Dời cho vừa").tap()
        wait("09:30")
        rule.onNodeWithContentDescription("Thêm một ngày").tap(); wait("Chép lịch của ngày trước")
        rule.onNodeWithText("Chép lịch của ngày trước").performScrollTo().tap()
        rule.onNodeWithText("Gửi cho 1 app").performScrollTo().tap()
        wait("Mọi người đã nhận")
        val put = calls.last { it.first == "PUT khoa/chu/khoa/khoa-thu" }.second
        assertEquals(2, put.getInt("days"))
        assertEquals("""[[{"t":"09:00","b":"$b1"},{"t":"09:30","b":"$b2"}],[{"t":"09:00","b":"$b1"},{"t":"09:30","b":"$b2"}]]""", put.getJSONArray("lich").toString())
    }

    @Test fun uploadNamesAndPlaces() = runBlocking {
        assertEquals("D01_0900_Huong dan.mp3", Chu.safeName("D01_0900_Hướng dẫn.MP3"))
        assertEquals("Duong_ a.m4a", Chu.safeName("Đường, a.m4a"))
        assertNull(Chu.safeName("lich.pdf"))
        assertEquals(0 to 540, Chu.placeOf("D01_0900_x.mp3")); assertEquals(2 to 905, Chu.placeOf("D03_1505_x.mp3")); assertNull(Chu.placeOf("bai 1.mp3"))
        val f = java.io.File(ctx.cacheDir, "a b.mp3").apply { writeBytes(ByteArray(100_000) { it.toByte() }) }
        val b = Chu.upload(ctx, "khoa-thu", Chu.Picked(android.net.Uri.fromFile(f), "a b.mp3", "Bài mới", 60_000, f.length()), "Bài mới") {}
        assertEquals(100_000L, b!!.size); assertEquals("a b.mp3", b.file)
    }

    @Test fun bellRemoteGuidanceHasNoPassword() = runBlocking {
        // Bell Remote đã được cấp thì chỉ cần giữ là vào, không hỏi mật khẩu, và không đụng tới chuông.
        Khoa.sp(ctx).edit().putString("state", Khoa.ON).putLong("okAt", System.currentTimeMillis()).putString("khoa", JSONArray().put(course).toString()).commit()
        assertEquals(Khoa.Door.IN, Khoa.knock(ctx))
        assertEquals(listOf(Muc(540, b1), Muc(560, b2)), Khoa.list(ctx).single().day(0))
        Khoa.sp(ctx).edit().clear().commit(); Unit
    }

    /** Bản 1.6b, mục X (Mẫu 34.1): máy chủ có mục Khóa ngắn ngày ở đầu Cài đặt; trả quyền máy chủ thì mất. */
    @Test fun masterSeesShortCoursesOnTop() {
        runBlocking { RemoteCore.ensure(ctx) }
        RemoteCore.Conf(ctx).master = true; isChu = true
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.khoa.KhoaHost { RemoteSettingsScreen(null, 1, {}, {}) {} } } }
        wait("Khóa ngắn ngày"); assertFalse(sees("Xem thêm"))
        assertTrue(Khoa.chu(ctx))
        shot("chu-cai-dat")
        rule.onNodeWithText("Khóa ngắn ngày").tap()
        rule.waitMain { !sees("Báo về điện thoại này khi") || sees("Đang tải") || sees("Cần nối mạng") }
        isChu = false
        runBlocking { assertTrue(RemoteCore.release(ctx)) }
        assertFalse(Khoa.shown(ctx))
    }

    /** Mục Y, AT (Mẫu 34.3, 34.4, 35.8): máy được cấp thì mục nằm trong Xem thêm; vừa kích hoạt thì báo một lần chỗ vào. */
    @Test fun activatedPhoneFindsItUnderMore() {
        granted = true
        runBlocking { RemoteCore.ensure(ctx); Khoa.hello(ctx) }
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.khoa.KhoaHost { RemoteSettingsScreen(null, 1, {}, {}) {} } } }
        wait("Khóa Bell Remote")
        assertFalse("chưa kích hoạt thì không có dấu hiệu gì", sees("Xem thêm") || sees("Khóa ngắn ngày"))
        runBlocking { Khoa.activate(ctx, "123456") }
        wait("Xem thêm"); assertFalse(sees("Khóa ngắn ngày"))
        rule.onNodeWithText("Xem thêm").performScrollTo().tap()
        wait("Khóa ngắn ngày"); assertFalse(sees("Xem thêm"))
        shot("duoc-cap-xem-them")
    }

    @Test fun tellsOnceWhereToEnter() {
        granted = true
        runBlocking { RemoteCore.ensure(ctx); Khoa.hello(ctx) }
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.khoa.KhoaTheme { vn.chuongthien.app.khoa.KhoaScreen(Khoa.Door.ACTIVATE) {} } } }
        rule.onNodeWithContentDescription("Mã kích hoạt").performTextInput("482915")
        rule.onNode(hasText("Kích hoạt") and hasClickAction()).tap()
        wait("Lần sau vào ở Cài đặt, Xem thêm")
        shot("bao-cho-vao")
        rule.onNodeWithText("Đã hiểu").tap()
        rule.waitMain { !sees("Lần sau vào") }
    }
}
