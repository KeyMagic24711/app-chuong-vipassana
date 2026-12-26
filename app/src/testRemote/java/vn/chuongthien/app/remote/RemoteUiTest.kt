package vn.chuongthien.app.remote

import android.app.NotificationManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.FakeServer
import vn.chuongthien.app.Lang
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Store
import vn.chuongthien.app.tuxa.Link
import vn.chuongthien.app.ui.ChuongTheme

/** Bản 1.6 (Mẫu 13.6): màn điều khiển, các bảng, cài đặt của Bell Remote với Worker giả. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w400dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RemoteUiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var server: FakeServer
    private val bell = "00000000000000aa"

    private val sent = java.util.Collections.synchronizedList(ArrayList<JSONObject>())
    /** Trả lời của máy chuông cho từng loại lệnh; không có là đã làm xong. */
    private val answer = java.util.concurrent.ConcurrentHashMap<String, Pair<String, JSONObject>>()
    private val types = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile private var status = JSONObject()
    @Volatile private var seen = 0L
    @Volatile private var online = false
    @Volatile private var hasDevices = true
    @Volatile private var cancelled = 0

    private fun st() = JSONObject().put("at", System.currentTimeMillis()).put("battery", 76).put("charging", true).put("volume", 80)
        .put("next", JSONObject().put("at", System.currentTimeMillis() + 90 * 60_000L).put("name", "Thiền chung").put("sound", "3 tiếng chuông"))

    @Volatile private var failPatch = false

    @Before fun up() {
        Lang.set(ctx, Lang.VI)
        RemoteCore.Conf(ctx).primaryId = ""
        // Máy ảo của Robolectric không khai mạng nào có Internet: khai cho giống điện thoại đang bật Wi-Fi.
        phoneNet(true)
        sent.clear(); answer.clear(); types.clear(); hasDevices = true; online = false; cancelled = 0
        status = st(); seen = System.currentTimeMillis()
        server = FakeServer { req ->
            if (failPatch && req.method == "PATCH") return@FakeServer FakeServer.Resp(503, "{}")
            val p = req.path.removePrefix("/v1/remote/")
            val body = runCatching { JSONObject(String(req.body, Charsets.UTF_8)) }.getOrDefault(JSONObject())
            fun j(code: Int, o: JSONObject) = FakeServer.Resp(code, o.toString())
            when {
                p == "register" -> j(200, JSONObject().put("id", "0123456789abcdef").put("key", "r".repeat(43)))
                p == "me" -> j(200, JSONObject())
                p.startsWith("events") -> j(200, JSONObject().put("last", 1).put("items", JSONArray()))
                p == "devices" -> j(200, JSONObject().put("master", false).put("now", System.currentTimeMillis()).put("items", if (!hasDevices) JSONArray() else JSONArray()
                    .put(JSONObject().put("id", bell).put("name", "Thiền đường").put("seen", seen).put("proto", 1).put("online", online).put("app", "1.6").put("status", status))
                    .put(JSONObject().put("id", "00000000000000bb").put("name", "Máy cũ").put("proto", 0).put("status", JSONObject()))))
                p == "master/activate" -> j(403, JSONObject().put("error", "sai").put("left", 2))
                p == "pair/claim" -> j(200, JSONObject().put("bell", JSONObject().put("id", bell).put("name", "Thiền đường")))
                p.startsWith("pair/status") -> j(200, JSONObject().put("state", "done").put("bell", JSONObject().put("id", bell).put("name", "Thiền đường")))
                p == "devices/$bell" -> { if (body.has("online")) online = body.getBoolean("online"); j(200, JSONObject()) }
                p == "devices/$bell/snapshot" -> j(404, JSONObject().put("error", "chưa có"))
                p == "devices/$bell/commands" && req.method == "POST" -> {
                    sent += body
                    val id = "cmd-${sent.size}"; types[id] = body.getString("type")
                    j(200, JSONObject().put("id", id).put("state", "pending").put("cancelled", if (body.getString("type") == "stop") cancelled else 0))
                }
                p.startsWith("devices/$bell/commands/") -> {
                    val pin = sent.lastOrNull { it.getString("type") == "pin_get" }
                    val a = if (types[p.substringAfterLast('/')] == "pin_get" && !answer.containsKey("pin_get")) "done" to JSONObject().put("enc", vn.chuongthien.app.tuxa.PinSeal.seal("4826", pin!!.getJSONObject("body").getString("key")))
                        else answer[types[p.substringAfterLast('/')]] ?: ("done" to JSONObject().put("status", status))
                    j(200, JSONObject().put("state", a.first).put("result", a.second))
                }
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

    private fun phoneNet(on: Boolean) {
        val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
        val caps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
        if (on) shadowOf(caps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(cm).setNetworkCapabilities(cm.activeNetwork, caps)
    }

    /** Điện thoại đang cầm mất mạng: nói rõ là do điện thoại này, máy chuông vẫn chạy. */
    @Test fun phoneOffline() {
        open(); waitText("vừa trả lời")
        phoneNet(false)
        rule.onNodeWithTag("net").performClick()
        waitText("Điện thoại này chưa có mạng")
        rule.onNodeWithText("Chưa đánh, dừng được").assertExists()
        rule.onAllNodesWithTag("ring").assertCountEquals(0)
        phoneNet(true)
        rule.onNodeWithText("Thử lại").performClick()
        waitText("vừa trả lời")
        rule.onNodeWithTag("ring").assertExists()
    }

    private fun waitText(t: String) = rule.waitUntil(15_000) { rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun waitSent(type: String): JSONObject { rule.waitUntil(10_000) { synchronized(sent) { sent.any { it.getString("type") == type } } }; return synchronized(sent) { sent.last { it.getString("type") == type } } }
    private fun none(t: String) = rule.onAllNodesWithText(t, substring = true, ignoreCase = true).assertCountEquals(0)
    private fun open() { rule.setContent { ChuongTheme(1) { RemoteApp() } }; waitText("Thiền đường") }

    /** Ảnh màn chính và Cài đặt ở cả 4 bảng màu, để soát bằng mắt (build/shots/bell-remote). */
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test fun shotsInFourPalettes() {
        val set = androidx.compose.runtime.mutableIntStateOf(0); val mode = androidx.compose.runtime.mutableIntStateOf(1)
        rule.setContent { ChuongTheme(mode.intValue, set.intValue) { RemoteApp() } }
        waitText("vừa trả lời")
        for (page in listOf("chinh", "cai-dat")) {
            if (page == "cai-dat") { rule.onNodeWithText("Cài đặt").performClick(); waitText("Báo về điện thoại này khi") }
            for ((s, m, n) in listOf(Triple(0, 1, "co-dien-sang"), Triple(0, 2, "co-dien-toi"), Triple(1, 1, "hien-dai-sang"), Triple(1, 2, "hien-dai-toi"))) {
                set.intValue = s; mode.intValue = m
                repeat(3) { rule.waitForIdle(); Thread.sleep(100) }
                rule.onRoot().captureRoboImage((System.getProperty("shots.dir") ?: "build/shots") + "/bell-remote/$page-$n.png")
            }
        }
    }

    /** Mở app là vào thẳng màn điều khiển; không có chữ kỹ thuật. */
    @Test fun opensStraightToControl() {
        open()
        waitText("Máy vừa trả lời"); waitText("Có mạng")
        for (t in listOf("Pin 76%, đang sạc · Âm lượng 80%", "Chuông kế tiếp", "Thiền chung", "Đánh chuông", "Dừng chuông", "3 tiếng chuông", "Bỏ qua",
            "Dời giờ", "Tạm tắt", "Âm lượng", "Sửa app chuông", "Cài đặt", "Kiểm tra")) assertTrue(t, rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty())
        listOf("Muộn 5 phút", "Dời cả buổi", "Máy chủ", "Máy phụ", "Quản trị", "Khóa ngắn ngày", "hướng dẫn thiền").forEach(::none)
        assertEquals(bell, Store.deviceId)
    }

    @Test fun noDeviceYet() {
        hasDevices = false
        rule.setContent { ChuongTheme(1) { RemoteApp() } }
        waitText("Chưa có máy chuông nào")
        rule.onNodeWithText("Thêm máy bằng mã hoặc QR").performClick()
        waitText("Ở máy chuông: mở Quản trị, Điều khiển từ xa, bấm Tạo mã ghép.")
    }

    /** Một chạm là đánh, gửi đúng số tiếng và hạn 15 giây. */
    @Test fun ringOnceWithChosenStrikes() {
        answer["ring"] = "done" to JSONObject().put("name", "6 tiếng").put("ms", 40_000).put("status", status)
        open(); waitText("vừa trả lời")
        rule.onNodeWithText("6 tiếng").performClick()
        rule.onNodeWithTag("ring").performClick()
        val c = waitSent("ring")
        assertEquals("raw:bell_6", c.getJSONObject("body").getString("uri"))
        assertEquals(15_000L, c.getLong("ttl"))
        waitText("Đang kêu")
        rule.onNodeWithText("Máy đang kêu").assertExists()
        rule.onNodeWithText("Bạn vừa đánh").assertExists()
        rule.onNodeWithText("Nhỏ lại").assertExists()
        rule.onNodeWithTag("stop").performClick()
        waitSent("stop")
        waitText("Đã dừng chuông. Máy đã nhận")
    }

    /** Bấm Dừng khi lệnh đánh còn đang gửi: lệnh đánh bị hủy, không báo lỗi. */
    @Test fun stopWhileSendingCancelsRing() {
        answer["ring"] = "pending" to JSONObject()
        open(); waitText("vừa trả lời")
        rule.onNodeWithTag("ring").performClick()
        waitText("Đang gửi…")
        rule.onNodeWithText("Hủy lệnh vừa gửi").assertExists()
        waitSent("ring")
        cancelled = 1
        rule.onNodeWithTag("stop").performClick()
        waitText("Đã hủy, chuông không kêu.")
        rule.onNodeWithText("Đánh chuông").assertExists()
        none("Chưa đánh được chuông")
    }

    /** Quá 15 giây không trả lời: lệnh hết hạn, báo rõ chuông không kêu trễ. */
    @Test fun ringExpires() {
        answer["ring"] = "expired" to JSONObject()
        open(); waitText("vừa trả lời")
        rule.onNodeWithTag("ring").performClick()
        waitText("Chưa đánh được chuông")
        waitText("Chuông sẽ không kêu trễ.")
        rule.onNodeWithText("Thêm số gọi").assertExists()
        none("Máy đang kêu")
    }

    /** Máy tắt mạng nhiều ngày là chuyện bình thường: không báo động. */
    @Test fun offlineBellIsCalm() {
        seen = System.currentTimeMillis() - 5 * 24 * 3600_000L
        answer["ping"] = "expired" to JSONObject()
        open()
        waitText("Liên lạc lần cuối"); waitText("Không có mạng")
        rule.onNodeWithText("Máy đang tự chạy").assertExists()
        rule.onNodeWithText("Chuông kế tiếp, theo lịch đã lưu").assertExists()
        none("Mất liên lạc")
        rule.onAllNodesWithTag("ring").assertCountEquals(0)
        rule.onNodeWithText("Cần điều khiển máy này?").performClick()
        waitText("Nhờ người trực bật Wi-Fi hoặc 4G ở máy chuông.")
    }

    /** Máy đặt "luôn có mạng" mà mất liên lạc thì mới báo. */
    @Test fun alwaysOnlineBellRaisesAlert() {
        online = true
        seen = System.currentTimeMillis() - 5 * 24 * 3600_000L
        answer["ping"] = "expired" to JSONObject()
        open()
        waitText("Mất liên lạc từ")
        rule.onNodeWithText("Thử lại").assertExists()
    }

    @Test fun missedBellCanBeMadeUp() {
        val at = System.currentTimeMillis() - 10 * 60_000L
        status = st().put("missed", JSONArray().put(JSONObject().put("id", 7).put("at", at).put("name", "Thiền chung").put("why", "Máy tắt nguồn")))
        open()
        waitText("không kêu")
        rule.onNodeWithText("Đánh bù ngay").performClick()
        val c = waitSent("missed").getJSONObject("body")
        assertEquals(7, c.getInt("id")); assertEquals("ring", c.getString("do"))
    }

    /** Bản 1.6b (Mẫu 44, 43.7): Dời giờ chỉ dời chuông đang thấy, từng nấc 5 phút, và hoàn tác được. */
    @Test fun lateThenUndo() {
        answer["shift"] = "done" to JSONObject().put("n", 1).put("undo", "u1").put("status", status)
        open(); waitText("vừa trả lời")
        rule.onNodeWithText("Dời giờ").performClick()
        waitText("Muộn hơn"); none("Đến hết ngày")
        rule.onAllNodesWithText("Dời giờ").onLast().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        val b = waitSent("shift").getJSONObject("body")
        assertEquals(5, b.getInt("delta")); assertFalse(b.getBoolean("all")); assertEquals(status.getJSONObject("next").getLong("at"), b.getLong("at"))
        waitText("Hoàn tác")
        rule.onNodeWithText("Hoàn tác").performClick()
        assertEquals("u1", waitSent("undo").getJSONObject("body").getString("id"))
    }

    /** Góp ý 25/12/2026: chọn giờ thiền chung chiều Ngày 1 và Doha từ xa, chỉ khi máy còn đang hỏi. */
    @Test fun courseChoicesFromHere() {
        val plain = status
        status = st().put("opt", JSONObject().put("run", 5).put("until", System.currentTimeMillis() + 3_600_000).put("day1", java.time.LocalDate.now().toEpochDay() + 1)
            .put("early", false).put("doha", true).put("usual", "14:30").put("other", "14:00").put("dohaAt", 394))
        answer["course_opt"] = "done" to JSONObject().put("undo", "u2").put("status", plain)
        open(); waitText("Thiền chung chiều Ngày 1"); waitText("Bật Doha buổi sáng")
        rule.onNodeWithText("14:00").performClick()
        val b = waitSent("course_opt").getJSONObject("body")
        assertEquals(5, b.getInt("run")); assertTrue(b.getBoolean("early")); assertFalse(b.has("doha"))
        waitText("Thiền chung chiều Ngày 1 lúc 14:00 ✓")
    }

    @Test fun oldBellAppAsksForUpdate() {
        answer["skip"] = "failed" to JSONObject().put("error", "unsupported")
        open(); waitText("vừa trả lời")
        rule.onNodeWithText("Bỏ qua").performClick()
        waitText("Cần cập nhật app chuông")
    }

    /** 1.6c, B13: xem mã PIN đang dùng; máy không trả lời thì báo, không đoán. */
    @Test fun seesTheBellPin() {
        rule.setContent { ChuongTheme(1) { BellPinScreen(RemoteCore.Dev(bell, "Thiền đường", 1L, "1.6c", 1, JSONObject(), 1L, online = true)) {} } }
        rule.onNodeWithTag("pin-now").assertTextEquals("• • • •")
        rule.onNodeWithContentDescription("Hiện mã PIN").performClick()
        waitText("4 8 2 6")
        assertFalse("mã không đi qua máy chủ ở dạng đọc được", sent.any { "4826" in it.toString() })
        rule.onNodeWithContentDescription("Ẩn mã PIN").performClick()
        rule.onNodeWithTag("pin-now").assertTextEquals("• • • •")
        answer["pin_get"] = "failed" to JSONObject().put("error", "nopinview")
        rule.onNodeWithContentDescription("Hiện mã PIN").performClick()
        waitText("Nhập đúng một lần ở máy chuông")
    }

    /** 1.6c, B19: các chuông sau chuông kế tiếp hiện luôn; hết thì ẩn cả thẻ. */
    @Test fun laterBellsList() {
        val now = System.currentTimeMillis()
        fun b(m: Int, n: String) = JSONObject().put("at", now + m * 60_000L).put("name", n).put("sound", "3 tiếng")
        val s = JSONObject().put("next", b(10, "A")).put("later", JSONArray().put(b(20, "B")).put(b(30, "C")).put(b(40, "D")).put(b(50, "E")))
        assertEquals(listOf("B", "C", "D", "E"), laterBells(s, false, now).map { it.name })
        assertEquals("đang kêu thì bắt đầu từ chuông kế tiếp", listOf("A", "B", "C", "D"), laterBells(s, true, now).map { it.name })
        assertEquals("chuông A đã qua thì ô trên hiện B", listOf("C", "D", "E"), laterBells(s, false, now + 15 * 60_000L).map { it.name })
        status = st().put("later", JSONArray().put(b(200, "Chuông sau nữa")))
        open(); waitText("Chuông sau nữa"); assertTrue(rule.onAllNodesWithTag("later").fetchSemanticsNodes().isNotEmpty())
    }

    /** 1.6c, C14, C15. */
    @Test fun pauseTellsWhichBellsAndChecksCanBeFixed() {
        val now = System.currentTimeMillis()
        val s = JSONObject().put("todayAt", JSONArray().put(now + 60_000L).put(now + 120_000L).put(now + 7_200_000L))
        assertTrue(skippedText(s, now, now + 3_600_000L)!!.startsWith("Bỏ qua 2 chuông"))
        assertEquals("Không có chuông nào trong lúc này", skippedText(s, now, now + 1000L)); assertNull(skippedText(JSONObject(), now, now + 1000L))
        val rows = checkRows(JSONObject().put("bad", JSONArray()).put("missingSounds", 2).put("volume", 10).put("battery", 60).put("charging", false))
        assertEquals(setOf(Fix.VOLUME, Fix.SOUNDS), rows.filter { !it.ok }.map { it.fix }.toSet())
        fun power(o: JSONObject) = checkRows(o).last().ok
        assertTrue(power(JSONObject().put("battery", 60))); assertFalse(power(JSONObject().put("battery", 12))); assertFalse(power(JSONObject().put("battery", 60).put("course", true)))
    }

    @Test fun pauseSheet() {
        open(); waitText("vừa trả lời")
        rule.onNodeWithText("Tạm tắt").performClick()
        waitText("Đến hết ngày")
        rule.onNodeWithText("Đến hết ngày").performClick()
        rule.onNodeWithText("Tạm tắt đến hết ngày").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertTrue(waitSent("pause").getJSONObject("body").getLong("until") > System.currentTimeMillis())
    }

    /** Khóa đang chạy ở máy chuông: chỉ thấy "Đang tạm tắt chuông", không bật lại được từ xa. */
    @Test fun heldShowsOnlyPausedLine() {
        status = st().put("held", true)
        open(); waitText("Đang tạm tắt chuông")
        none("Bật lại chuông"); none("khóa thiền")
    }

    @Test fun deviceSheetSwitchesAndRenames() {
        open()
        rule.onNodeWithTag("dev-pick").performClick()
        waitText("Chọn máy chuông")
        rule.onNodeWithText("Máy cũ").assertExists()
        rule.onAllNodesWithText("Cần cập nhật app chuông").onFirst().assertExists()
        rule.onNodeWithContentDescription("Đổi tên hoặc xóa máy Máy cũ").performClick()
        waitText("Xóa máy khỏi danh sách")
        rule.onNodeWithText("Đổi tên máy").assertExists()
    }

    private fun openSettings() { open(); rule.onNodeWithText("Cài đặt").performClick(); waitText("Báo về điện thoại này khi") }

    @Test fun settingsListAndFailedSwitch() {
        openSettings()
        for (t in listOf("Chuông không kêu", "Máy chuông yếu pin", "Chuông sắp kêu", "Chuông vừa kêu xong", "Chỉ rung, không phát tiếng", "Kiểm tra máy", "Người ở gần máy", "Khóa Bell Remote", "Cập nhật Bell Remote", "Cổ điển", "Hiện đại"))
            assertTrue(t, rule.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty())
        listOf("Máy chủ", "hướng dẫn thiền", "Khóa ngắn ngày", "Xem thêm").forEach(::none)
        // Máy chủ không nhận được: phải báo và trả công tắc về cũ.
        failPatch = true
        rule.onNodeWithText("Máy này luôn có mạng").performClick()
        waitText("Không có liên lạc. Thử lại sau.")
    }

    /** Chạm 10 lần thường thì không có gì; giữ ở lần thứ mười mới mở. */
    @Test fun tenthTapMustBeHeld() {
        openSettings()
        val v = rule.onNodeWithTag("version")
        v.performScrollTo()
        repeat(10) { v.performClick() }
        rule.mainClock.advanceTimeBy(3_000)
        none("Nhập mã"); none("Kích hoạt")
        repeat(9) { v.performClick() }
        v.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(HOLD_TENTH_MS + 100)
        waitText("Nhập mã")
        rule.onNode(hasSetTextAction()).performTextInput("sai-ma")
        // Ngón tay của lần giữ vẫn coi như chưa nhấc (dòng Phiên bản đã khuất), nên bấm bằng thao tác trợ năng.
        rule.onNodeWithText("Tiếp").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        waitText("còn 2 lần")
    }

    /** Phải chạm 10 lần liền nhau; ngừng quá 1,5 giây thì đếm lại từ đầu. */
    @Test fun versionTapsMustBeQuick() {
        val t = SecretTaps()
        var now = 100_000L
        repeat(9) { assertFalse(t.tap(now)); now += 300 }
        now += 2_000
        repeat(9) { assertFalse("ngừng lâu thì đếm lại", t.tap(now)); now += 300 }
        assertTrue(t.tap(now))
        assertFalse("mở xong thì đếm lại", t.tap(now + 300))
    }

    @Test fun editWithoutData() {
        open()
        rule.onNodeWithText("Sửa app chuông").performClick()
        waitText("Máy chưa gửi lịch sang.")
    }

    @Test fun guideOpens() {
        openSettings()
        rule.onNodeWithText("Hướng dẫn").performScrollTo().performClick()
        waitText("Ghép máy chuông")
        waitText("Khóa Bell Remote")
    }

    @Test fun fourConnectionStates() {
        val old = 5 * 3600_000L
        assertEquals(Net.OK, netState(phone = true, down = false, busy = false, noReply = false, silentFor = 0, alwaysOnline = false))
        assertEquals(Net.SILENT, netState(true, false, false, true, 5 * 60_000L, true))
        assertEquals(Net.OFF, netState(true, false, false, true, old, false))
        assertEquals(Net.LOST, netState(true, false, false, true, old, true))
        assertEquals(Net.PHONE, netState(false, false, true, true, old, true))
        assertEquals(Net.DOWN, netState(true, true, false, false, 0, false))
        assertEquals(Net.BUSY, netState(true, false, true, false, 0, false))
        // Máy vẫn còn trả lời gần đây thì không đổi sang kiểu "tự chạy".
        assertFalse(Net.SILENT.away); assertTrue(Net.OFF.away)
    }

    @Test fun alertOrder() {
        val now = System.currentTimeMillis()
        val s = JSONObject().put("battery", 12).put("pauseUntil", now + 3600_000)
        assertEquals(Alert.RingFailed, alertOf(s, Net.OK, false, true, false, now))
        assertEquals(Alert.Low(12), alertOf(s, Net.OK, false, false, false, now))
        assertEquals("đã nhắc cắm sạc thì thôi", Alert.Paused(now + 3600_000), alertOf(s, Net.OK, false, false, true, now))
        s.put("held", true)
        assertEquals(Alert.Held, alertOf(s, Net.OK, false, false, true, now))
        s.put("missed", JSONArray().put(JSONObject().put("id", 1).put("at", now - 5 * 3600_000).put("name", "A")))
        assertTrue("quá 2 giờ thì không mời đánh bù", alertOf(s, Net.OK, false, false, true, now) is Alert.MissedBefore)
        assertNull("máy tắt mạng thì yên", alertOf(s, Net.OFF, false, false, true, now))
    }

    @Test fun updateWording() {
        assertEquals("Máy đang dùng bản mới nhất (1.4).", updateText(RemoteCore.State.Done(JSONObject().put("latest", true).put("version", "1.4"))))
        assertEquals("Máy đã tải bản 1.4.1. Ở máy chuông, bấm thông báo để cài.", updateText(RemoteCore.State.Done(JSONObject().put("ready", true).put("version", "1.4.1"))))
        assertEquals("Đã gửi. Máy sẽ tự tải bản mới khi nhận lệnh.", updateText(RemoteCore.State.Pending))
    }

    @Test fun resultWording() {
        assertEquals("Máy đã nhận ✓", stateText(RemoteCore.State.Done(JSONObject())))
        assertEquals("Đã gửi. Máy sẽ nhận khi có mạng.", stateText(RemoteCore.State.Pending))
        assertEquals("Máy không nhận kịp, lệnh đã hủy.", stateText(RemoteCore.State.Expired))
        assertEquals("Máy chuông vừa bị sửa tại chỗ. Đã tải lại bản mới, bạn sửa lại giúp.", stateText(RemoteCore.State.Failed(JSONObject().put("conflict", true))))
        assertEquals("Cần cập nhật app chuông trên máy đó.", stateText(RemoteCore.State.Failed(JSONObject().put("update", true))))
        assertEquals("Không có liên lạc. Thử lại sau.", noContact())
    }

    /* ── Thông báo ── */

    private fun ev(type: String, at: Long, data: JSONObject = JSONObject()) = JSONObject().put("bell", bell).put("name", "Thiền đường").put("type", type).put("at", at).put("age", 0).put("data", data)

    @Test fun notificationsFollowSettings() {
        val c = RemoteCore.Conf(ctx); val now = System.currentTimeMillis()
        assertEquals(listOf("Đánh bù", "Bỏ qua"), Notify.note(ctx, ev("missed", now - 60_000, JSONObject().put("name", "A")))!!.buttons.map { it.label })
        assertTrue("quá 2 giờ thì không có nút đánh bù", Notify.note(ctx, ev("missed", now - 3 * 3600_000L))!!.buttons.isEmpty())
        assertNull("sắp kêu tắt sẵn", Notify.note(ctx, ev("soon", now + 60_000)))
        c.soon = true
        val soon = Notify.note(ctx, ev("soon", now + 60_000, JSONObject().put("name", "Thiền chung")))!!
        assertEquals(listOf("shift", "skip"), soon.buttons.map { it.type })
        assertEquals(now + 60_000, soon.buttons[1].body!!.getLong("at"))
        assertNull("đã qua giờ thì không báo sắp kêu", Notify.note(ctx, ev("soon", now - 1)))
        assertNull(Notify.note(ctx, ev("rang", now)))
        assertNotNull(Notify.note(ctx, ev("battery", now, JSONObject().put("pct", 12))))
        c.battery = false
        assertNull(Notify.note(ctx, ev("battery", now, JSONObject().put("pct", 12))))
        assertTrue(Notify.note(ctx, ev("lost", now))!!.buttons.isEmpty())
        c.setNear(bell, "Cô Lan", "0900000000")
        assertEquals("Gọi Cô Lan", Notify.note(ctx, ev("lost", now))!!.buttons.single().label)
    }

    @Test fun ringingNotificationHasStop() {
        shadowOf(ctx as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        Notify.ringing(ctx, RemoteCore.Dev(bell, "Thiền đường", 0, "1.6", 1, st(), 1), "3 tiếng", 20_000)
        val nm = shadowOf(ctx.getSystemService(NotificationManager::class.java))
        val n = nm.allNotifications.single()
        assertEquals(listOf("DỪNG", "Nhỏ lại"), n.actions.map { it.title.toString() })
        assertEquals(20_000L, n.timeoutAfter)
        Notify.clearRinging(ctx)
        assertTrue(nm.allNotifications.isEmpty())
    }

    /** E10: ghép xong thì hỏi một lần máy có luôn có mạng không. */
    @Test fun asksOnlineRightAfterPairing() {
        var done = 0
        rule.setContent { ChuongTheme(1) { AddDeviceScreen({}) { done++ } } }
        rule.onNode(hasSetTextAction()).performTextInput("ABCD2345"); rule.onNodeWithText("Ghép máy").performClick()
        waitText("Máy này luôn có mạng không?")
        assertEquals(false, online)
        rule.onNodeWithText("Có, mất liên lạc thì báo tôi").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.waitUntil(10_000) { rule.waitForIdle(); org.robolectric.shadows.ShadowLooper.idleMainLooper(); done == 1 }; assertEquals(true, online)
    }
}
