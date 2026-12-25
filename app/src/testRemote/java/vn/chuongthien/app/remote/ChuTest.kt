package vn.chuongthien.app.remote

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

    private val gone = Collections.synchronizedSet(LinkedHashSet<String>())
    private val names = Collections.synchronizedMap(HashMap<String, String>())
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
                p == "khoa/chu/app" -> json(JSONObject().put("goneDays", 30).put("items", JSONArray().apply { if (a1 !in gone) put(app(a1, "K7M2", "bell", names[a1].orEmpty())); if (a2 !in gone) put(app(a2, "QX39", "remote", names[a2] ?: "Người B")) })
                    .put("gone", JSONArray().apply { gone.forEach { put(app(it, if (it == a1) "K7M2" else "QX39", "remote", names[it] ?: "Người B").put("at", System.currentTimeMillis())) } }))
                p == "khoa/chu/app/$a1" || p == "khoa/chu/app/$a2" -> { val id = p.substringAfterLast('/'); if (r.method == "DELETE") gone += id else if (b.has("name")) names[id] = b.getString("name"); json(JSONObject()) }
                p.endsWith("/lai") -> { gone -= p.split("/")[3]; json(JSONObject()) }
                p.endsWith("/han") -> { gone -= p.split("/")[3]; json(JSONObject()) }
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
                p.startsWith("khoa/chu/khoa/khoa-thu/tkb") -> {
                    val id = p.removePrefix("khoa/chu/khoa/khoa-thu/tkb").trim('/')
                    val old = course.optJSONArray("tkb")?.let { a -> List(a.length()) { a.getJSONObject(it) } }.orEmpty()
                    val l = when (r.method) { "POST" -> old + JSONObject().put("id", "t0001").put("name", b.getString("name")).put("lich", b.getJSONArray("lich")); "DELETE" -> old.filter { it.getString("id") != id }
                        else -> old.map { if (it.getString("id") == id) it.put("name", b.getString("name")).put("lich", b.getJSONArray("lich")) else it } }
                    course = JSONObject(course.toString()).put("tkb", JSONArray(l)); json(course)
                }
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
        // 1.6c, Mẫu 53.3: nhập đúng mã thì về Cài đặt; danh sách máy mở từ một dòng riêng.
        rule.setContent { ChuongTheme(1) { var ok by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }; if (ok) ChuApp {} else MasterScreen { ok = true } } }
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
        wait("Chưa có mật khẩu")
        rule.onNodeWithContentDescription("Lần nào vào cũng phải nhập, chữ và số").performTextInput("Anicca08")
        rule.onNodeWithText("Lưu mật khẩu").performScrollTo().tap()
        rule.waitMain { vao != null && !sees("Chưa có mật khẩu") }
        // Chỉ gửi dạng băm, app chuông so đúng với cách băm này.
        assertFalse("Anicca08" in vao.toString())
        assertEquals(vao!!.getString("hash"), Khoa.derive("anicca08", vao!!.getString("salt"), vao!!.getInt("iter")))
        shot("app")
        rule.onNodeWithText("Tạo mã khác").performScrollTo().tap(); wait("730 264"); wait("Đã tạo mã mới")
        rule.onAllNodesWithText("Khóa thử")[0].performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        wait("Thu hồi Khóa thử?")
        rule.onNodeWithText("Thu hồi").tap()
        rule.waitMain { khoaOf[a1].orEmpty().isEmpty() && sees("Bật một khóa") }
        assertNull(Chu.ma(ctx, a1))
    }

    /** 1.6c, B14 đến B16, A3: lưu tên, thu hồi, xóa rồi lấy lại, xóa hẳn. */
    @Test fun namesRemovesAndRestores() {
        RemoteCore.Conf(ctx).master = true
        khoaOf[a2] = listOf("khoa-thu"); active += a2
        rule.setContent { ChuongTheme(1) { ChuApp {} } }
        wait("Người B"); assertFalse(sees("Máy đã xóa"))
        rule.onNodeWithTag("app-QX39").tap(); wait("Lưu tên")
        rule.onAllNodes(hasSetTextAction())[0].performTextReplacement("Người Bê")
        rule.onNodeWithText("Lưu tên").tap(); wait("Đã lưu tên Người Bê"); assertEquals("Người Bê", names[a2])
        rule.onNodeWithTag("app-QX39").performSemanticsAction(SemanticsActions.OnLongClick); wait("Vẫn giữ tên và lịch riêng"); shot("nhan-giu")
        rule.onNodeWithText("Xóa máy này").tap(); wait("Xóa máy Người Bê?"); shot("hoi-xoa")
        rule.onNodeWithText("Xóa máy này").tap(); wait("Đã xóa máy Người Bê"); assertTrue(a2 in gone)
        rule.onNodeWithTag("gone").performScrollTo().tap(); wait("Giữ 30 ngày rồi tự xóa hẳn."); shot("da-xoa")
        rule.onAllNodesWithText("Lấy lại").onFirst().tap()
        rule.waitMain { a2 !in gone && !sees("Máy đã xóa") }
        rule.onNodeWithTag("app-QX39").performSemanticsAction(SemanticsActions.OnLongClick); wait("Thu hồi quyền")
        rule.onNodeWithText("Thu hồi quyền").tap(); wait("Thu hồi quyền của Người Bê?")
        rule.onNodeWithText("Thu hồi quyền").tap()
        rule.waitMain { khoaOf[a2].orEmpty().isEmpty() }
    }

    /** 1.6c, B3: Soạn khóa cũng ghi rõ từng thay đổi và bỏ riêng được. */
    @Test fun courseChangesAreListed() {
        fun m(t: Int, b: String) = Muc(t, b)
        val k = Khoa.read(course)
        val t = k.tkb[0]
        val moved = listOf(t.copy(lich = listOf(listOf(m(545, b1), m(560, b2), m(600, b2)))))
        val l = courseChanges(k, "Tên mới", k.days, moved, k.bai)
        assertEquals(listOf("Tên khóa", "Bài mở đầu", "Bài giữa"), l.map { it.title })
        assertEquals("09:00" to "09:05", l[1].old to l[1].new); assertEquals(Change.Tag.ADD, l[2].tag)
        val back = l.fold(Triple("Tên mới", k.days, moved)) { a, c -> (c as CourseChange).back(a) }
        assertTrue(courseChanges(k, back.first, back.second, back.third, k.bai).isEmpty())
    }

    @Test fun editsCourse() {
        RemoteCore.Conf(ctx).master = true
        khoaOf[a2] = listOf("khoa-thu"); active += a2
        rule.setContent { ChuongTheme(1) { ChuApp {} } }
        wait("Người B"); wait("Đã kích hoạt")
        rule.onNodeWithText("Soạn").tap()
        wait("Mọi người đã nhận"); wait("Mọi thời khóa biểu dùng chung")
        shot("soan")
        // Bản 1.6b, mục AX: lịch nằm trong từng thời khóa biểu, sửa bằng cùng bảng với người dùng.
        rule.onNodeWithTag("tkb-0").tap()
        wait("Chồng 10 phút"); shot("soan-tkb")
        rule.onNodeWithTag("dong-1").tap(); wait("Sửa chuông")
        repeat(2) { rule.onNodeWithContentDescription("Muộn hơn 5 phút").tap() }
        rule.onNodeWithText("Lưu").tap(); wait("09:30")
        rule.onNodeWithContentDescription("Quay lại").tap()
        rule.onNodeWithContentDescription("Thêm một ngày").tap(); wait("2 ngày, 2 bài")
        rule.onNodeWithTag("tkb-0").tap(); rule.onNodeWithContentDescription("Ngày sau").tap()
        rule.onNodeWithText("Chép lịch của ngày trước").performScrollTo().tap()
        rule.onNodeWithText("Gửi cho 1 app").performScrollTo().tap()
        wait("Mọi người đã nhận")
        val put = calls.last { it.first == "PUT khoa/chu/khoa/khoa-thu" }.second
        assertEquals(2, put.getInt("days"))
        assertEquals("""[[{"t":"09:00","b":"$b1"},{"t":"09:30","b":"$b2"}],[{"t":"09:00","b":"$b1"},{"t":"09:30","b":"$b2"}]]""", put.getJSONArray("lich").toString())
        // Thêm một thời khóa biểu, sửa rồi xóa.
        rule.onNodeWithContentDescription("Quay lại").tap()
        rule.onNodeWithText("Thêm thời khóa biểu").performScrollTo().tap(); wait("Tạo xong vẫn sửa được"); rule.onNodeWithText("Tạo").tap()
        rule.waitMain { rule.onAllNodesWithTag("tkb-t0001").fetchSemanticsNodes().isNotEmpty() }
        assertEquals("08:45", calls.last { it.first == "POST khoa/chu/khoa/khoa-thu/tkb" }.second.getJSONArray("lich").getJSONArray(0).getJSONObject(0).getString("t"))
        rule.onNodeWithTag("tkb-t0001").performScrollTo().tap(); wait("Bắt đầu 8:45")
        rule.onNodeWithTag("dong-0").tap(); wait("Xóa chuông"); rule.onNodeWithText("Xóa chuông").tap()
        rule.onNodeWithText("Gửi cho 1 app").performScrollTo().tap(); wait("Mọi người đã nhận")
        assertEquals(1, calls.last { it.first == "PUT khoa/chu/khoa/khoa-thu/tkb/t0001" }.second.getJSONArray("lich").getJSONArray(0).length())
        rule.onNodeWithText("Xóa thời khóa biểu này").performScrollTo().tap(); wait("Máy nào đang dùng"); rule.onNodeWithText("Xóa").tap()
        rule.waitMain { calls.any { it.first == "DELETE khoa/chu/khoa/khoa-thu/tkb/t0001" } && rule.onAllNodesWithTag("tkb-t0001").fetchSemanticsNodes().isEmpty() && sees("Tên khóa") }
    }

    /** Mục AY: máy chủ vào thẳng Soạn khóa từ menu ⋮ ở lịch của khóa. */
    @Test fun masterOpensEditorFromSchedule() {
        runBlocking { RemoteCore.ensure(ctx) }
        RemoteCore.Conf(ctx).master = true; isChu = true
        runBlocking { assertTrue(Khoa.hello(ctx)) }
        vn.chuongthien.app.khoa.KhoaLink.edit = { id, back -> ChuCourse(id, back) }
        // Đã có sẵn một file thì vào thẳng lịch, không qua màn tải.
        java.io.File(ctx.noBackupFilesDir, "kh").mkdirs()
        for (x in listOf("d", "k")) java.io.File(ctx.noBackupFilesDir, "kh/$b1.$x").writeText("x")
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.khoa.KhoaTheme { vn.chuongthien.app.khoa.KhoaScreen(Khoa.Door.IN) {} } } }
        wait("Thời khóa biểu")
        rule.onNodeWithContentDescription("Tùy chọn của khóa").tap(); wait("Sửa cho mọi máy được cấp"); shot("lich-menu")
        rule.onNodeWithText("Soạn khóa").tap(); wait("Tên khóa")
        rule.onNodeWithContentDescription("Quay lại").tap(); wait("Bắt đầu khóa thiền")
        java.io.File(ctx.noBackupFilesDir, "kh").deleteRecursively(); Khoa.sp(ctx).edit().clear().commit()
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
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.khoa.KhoaHost { RemoteSettingsScreen(null, 1, {}, onBack = {}) {} } } }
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
        rule.setContent { ChuongTheme(1) { vn.chuongthien.app.khoa.KhoaHost { RemoteSettingsScreen(null, 1, {}, onBack = {}) {} } } }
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
