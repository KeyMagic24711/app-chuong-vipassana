package vn.chuongthien.app

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import vn.chuongthien.app.data.*
import vn.chuongthien.app.ui.*
import java.time.LocalDate

/** Bản 1.6b, đợt 1, các màn: Hôm nay, Sửa chuông, bảng hỏi ngày, Cài đặt. Có chụp ảnh để so với Mẫu 16, 17, 22, 31, 41, 43. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w392dp-h850dp-420dpi")
class Ban16bBuoc3UiTest {
    @get:Rule val rule = createComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDb.get(ctx)
    private val today = LocalDate.now()

    @After fun clean() {
        Hours.set(ctx, false)
        runBlocking {
            db.runs().all().forEach { Courses.delete(ctx, it) }
            db.programs().all().filter { it.id > 2L }.forEach { Courses.dropProgram(db, it.id) }
            Plan.setDefault(ctx, Seed.DEFAULT_ID)
        }
        Snapshot.sendApplyNotifications()
        rule.waitForIdle()
    }

    private fun shot(name: String) { rule.onAllNodes(isRoot()).onLast().captureRoboImage("${System.getProperty("shots.dir")}/b3-$name.png") }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun wait(t: String) = rule.waitMain(10_000) { has(t) }
    private fun SemanticsNodeInteraction.click() = performSemanticsAction(SemanticsActions.OnClick)
    private fun show(c: @androidx.compose.runtime.Composable () -> Unit) {
        Prefs(ctx).locked = emptySet(); Prefs(ctx).askPassword = false
        Lang.set(ctx, Lang.VI)
        rule.setContent { ChuongTheme(1) { Box(Modifier.fillMaxSize().background(pal.bg)) { c() } } }
    }
    /** 1.6c, B18: không còn nút cộng trừ, gõ thẳng vào giờ. */
    private fun type(t: String) { rule.onNodeWithTag("bell-time").let { it.performClick(); it.performTextInput(t); it.performImeAction() }; rule.waitForIdle() }
    private fun course(num: Int) = runBlocking { db.runs().get(Courses.startNow(ctx, 2, num))!! }
    private fun today(edit: (EditTarget) -> Unit = {}) = show { TodayScreen({}, edit, {}, {}, {}, {}, {}) }

    @Test fun day0AsksBothChoices() {
        val r = course(0)
        today()
        wait("Thiền chung chiều Ngày 1")
        assertTrue(has("Mỗi sáng lúc 06:34")); assertTrue(has("Kêu ra: Loa điện thoại"))
        assertFalse(has("Máy sẵn sàng")); assertFalse(has("Màn trực"))
        shot("ngay-0")
        rule.onNodeWithText("14:00").click()
        rule.waitMain(10_000) { runBlocking { CourseOpt.of(db, db.programs().get(r.copyId)!!).early == true } }
        rule.onNodeWithText("Không").click()
        rule.waitMain(10_000) { runBlocking { CourseOpt.of(db, db.programs().get(r.copyId)!!).doha == false } }
        assertEquals("mẫu gốc không đổi", true, runBlocking { CourseOpt.of(db, db.programs().get(2)!!).doha })
    }

    /** Sau Ngày 1: không còn khối hỏi, Doha nằm trong ⋮. */
    @Test fun laterDaysKeepDohaInMenuOnly() {
        val r = course(3)
        today()
        wait("Kêu ra: Loa điện thoại")
        rule.waitMain(10_000) { has("Ngày 3") }
        assertFalse(has("Thiền chung chiều")); assertFalse(has("Bật Doha buổi sáng"))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Tùy chọn màn hình \"Hôm nay\"").click()
        wait("Bật Doha buổi sáng")
        assertFalse(has("Dời giờ")); assertFalse(has("Mở màn trực"))
        shot("menu")
        rule.onNodeWithText("Bật Doha buổi sáng").click()
        rule.waitMain(10_000) { runBlocking { CourseOpt.of(db, db.programs().get(r.copyId)!!).doha == false } }
        wait("Đang tắt cho khóa này")
    }

    @Test fun everydayTitleAndSpeaker() {
        today()
        wait("Kêu ra: Loa điện thoại")
        shot("ngay-thuong")
    }

    /** Chuông của ngày sau giờ (chưa kêu): Lưu thì hỏi hai lựa chọn. Mở với ngày mai để giờ chạy test không ảnh hưởng. */
    @Test fun saveAsksWhichDays() {
        val r = course(2)
        val b = runBlocking { db.bells().get(late(r))!! }
        var done = false
        show { EditBellScreen(EditTarget(bellId = b.id, date = today.toEpochDay()), { done = true }, {}) }
        wait("Lưu")
        rule.waitMain(10_000) { rule.onAllNodesWithTag("bell-time").fetchSemanticsNodes().isNotEmpty() }
        assertFalse(has("Đến hết khóa")); assertFalse(has("Đổi cho ngày nào?"))
        type("2358")
        rule.onNodeWithText("Lưu").click()
        wait("Đổi cho ngày nào?")
        assertTrue(has("Chỉ hôm nay")); assertTrue(has("Các khóa sau không đổi."))
        shot("hoi-ngay")
        rule.onNodeWithText("Hôm nay và các ngày sau").click()
        rule.waitMain(10_000) { done }
        assertEquals(b.minute + 1, runBlocking { db.bells().get(b.id)!!.minute })
    }

    /** Một chuông 23:50 ở hôm nay và ba ngày sau. */
    private fun late(r: CourseRun): Long = runBlocking {
        val p = db.programs().get(r.copyId)!!
        val d = p.startIndex + (today.toEpochDay() - r.startDay).toInt()
        val tone = db.ringtones().all().first { it.uri == "raw:bell_9" }.id
        (d..d + 3).map { db.bells().insert(Bell(hour = 23, minute = 57, name = "Chuông thử", ringtoneId = tone, programId = p.id, day = it)) }.first()
    }

    @Test fun rungBellAsksFromWhen() {
        val r = course(2)
        // Chuông 00:00 thì lúc nào chạy test cũng đã qua.
        val id = runBlocking {
            val p = db.programs().get(r.copyId)!!
            val d = p.startIndex + (today.toEpochDay() - r.startDay).toInt()
            val tone = db.ringtones().all().first { it.uri == "raw:bell_9" }.id
            (d..d + 3).map { db.bells().insert(Bell(hour = 0, minute = 0, name = "Chuông thử", ringtoneId = tone, programId = p.id, day = it)) }.first()
        }
        var done = false
        show { EditBellScreen(EditTarget(bellId = id, date = today.toEpochDay()), { done = true }, {}) }
        wait("chỉ đổi từ ngày mai")
        type("0005")
        rule.onNodeWithText("Lưu").click()
        wait("Đổi từ khi nào?")
        assertTrue(has("Hôm nay chuông này đã kêu rồi.")); assertTrue(has("Chỉ ngày mai")); assertTrue(has("3 ngày, từ"))
        shot("hoi-tu-khi-nao")
        rule.onNodeWithText("Tất cả các ngày sau").click()
        rule.waitMain(10_000) { done }
        val b = runBlocking { db.bells().get(id)!! }
        assertEquals("hôm nay giữ nguyên", 0, b.minute)
        assertEquals("Từ mai: 00:05", LaterNote.of(ctx, today, b))
    }

    @Test fun rungBellWithNoLaterDay() {
        val r = course(2)
        val id = runBlocking {
            val p = db.programs().get(r.copyId)!!
            val d = p.startIndex + (today.toEpochDay() - r.startDay).toInt()
            db.bells().insert(Bell(hour = 0, minute = 0, name = "Chỉ một hôm", ringtoneId = 1, programId = p.id, day = d))
        }
        var opened = 0L
        show { EditBellScreen(EditTarget(bellId = id, date = today.toEpochDay()), {}, {}, { opened = it }) }
        wait("không còn ngày nào")
        rule.waitMain(10_000) { has("Mở mẫu khóa") }
        shot("het-ngay")
        rule.onNodeWithText("Mở mẫu khóa").click()
        rule.waitMain(5_000) { opened == 2L }
    }

    /** Mục M: bài dài thì có Một bài / Mỗi ngày một bài và Kết thúc lúc ngay ở nhạc chuông; thêm được bài 2. */
    @Test fun longSongEndsAtFixedTime() {
        val (id, long) = runBlocking {
            val long = db.ringtones().insert(Ringtone(name = "Tụng dài", uri = "file:x.mp3", durationMs = 34 * 60_000L, builtIn = false))
            db.bells().insert(Bell(hour = 3, minute = 1, name = "Tụng", ringtoneId = long, programId = 2, day = 3)) to long
        }
        var done = false
        show { EditBellScreen(EditTarget(bellId = id), { done = true }, {}) }
        wait("Tùy chọn thêm"); assertFalse(has("Kết thúc lúc")); shot("mac-dinh")
        rule.onNodeWithText("Tùy chọn thêm").performScrollTo().click()
        wait("Bắt đầu lúc")
        rule.onNodeWithTag("song-time-kind-0").click(); wait("Kết thúc lúc")
        rule.onNodeWithTag("song-time-kind-0-1").click()
        wait("Phát 03:01 đến 03:35")
        shot("ket-thuc-luc")
        rule.onNodeWithText("Thêm bài 2").performScrollTo().click()
        wait("Bài 2")
        assertTrue(has("Bài 1")); assertFalse(has("Thêm bài 2"))
        shot("hai-bai")
        rule.onNodeWithContentDescription("Bỏ bài 2").performScrollTo().click()
        rule.waitMain(5_000) { !has("Bài 1") }
        rule.onNodeWithText("Lưu").click()
        rule.waitMain(10_000) { done }
        val b = runBlocking { db.bells().get(id)!! }
        val e = Ext.parse(b.parts)!!
        assertEquals(listOf(3, 35), listOf(b.hour, b.minute)); assertEquals(1, e.parts.size); assertEquals(Part.END, e.parts[0].timing)
        runBlocking { db.bells().delete(b); db.ringtones().get(long)?.let { db.ringtones().delete(it) } }
    }

    @Test fun shortBellStaysSimpleAnd12Hours() {
        Hours.set(ctx, true)
        val id = runBlocking { db.bells().insert(Bell(hour = 14, minute = 31, name = "Chiều", ringtoneId = db.ringtones().all().first { it.uri == "raw:bell_3" }.id, programId = 2, day = 3)) }
        show { EditBellScreen(EditTarget(bellId = id), {}, {}) }
        wait("Tùy chọn thêm")
        assertFalse(has("Thêm bài 2")); assertFalse(has("Mỗi ngày một bài")); assertFalse(has("Kết thúc lúc"))
        rule.onNodeWithTag("bell-time").assertTextContains("2:31")
        rule.onNodeWithText("PM").assertIsSelected()
        shot("sua-12-gio")
        rule.onNodeWithText("AM").click()
        rule.waitMain(5_000) { rule.onAllNodes(hasText("AM") and isSelected()).fetchSemanticsNodes().isNotEmpty() }
        runBlocking { db.bells().get(id)?.let { db.bells().delete(it) } }
    }

    @Test fun settingsHasFixedPhoneAndHours() {
        show { SettingsScreen({}, 1, {}, {}) }
        wait("Máy đặt cố định")
        assertTrue(has("Dùng app làm màn hình chính")); assertTrue(has("Ghim màn hình")); assertFalse(has("Màn trực"))
        shot("cai-dat")
        rule.onNodeWithText("Kiểu giờ").performScrollTo().performClick()
        wait("12 giờ (AM/PM)")
        rule.onNodeWithText("12 giờ (AM/PM)").performClick()
        rule.waitMain(5_000) { Hours.h12 }
        assertTrue(Prefs(ctx).hours12)
    }

    /** Góp ý 25/12/2026: lúc xếp lịch chưa quyết được nên không hỏi; mặc định 14:30 và có Doha, tới Ngày -1 mới hỏi ở Hôm nay. */
    @Test fun scheduleDoesNotAsk() {
        show { AddRunScreen(0, {}) }
        wait("Nhắc trước khi khóa bắt đầu")
        assertFalse(has("Riêng khóa này")); assertFalse(has("Doha buổi sáng")); assertFalse(has("Thiền chung chiều"))
        shot("xep-khoa")
        rule.onNodeWithText("Lưu").click()
        // Ngày -1 của khóa là hôm nay nên app hỏi lại.
        wait("Đúng, lưu lịch")
        rule.onNodeWithText("Đúng, lưu lịch").performClick()
        rule.waitMain(10_000) { runBlocking { db.runs().all().isNotEmpty() } }
        val r = runBlocking { db.runs().all().first() }
        assertEquals(false, runBlocking { CourseOpt.of(db, db.programs().get(2)!!, r).early })
        assertEquals(true, runBlocking { CourseOpt.of(db, db.programs().get(2)!!, r).doha })
    }

    /** Ngày -1 đã hỏi ở Hôm nay, và Bell Remote đổi được từ xa, hoàn tác được. */
    @Test fun dayMinusOneAsksHereAndFromRemote() {
        Lang.set(ctx, Lang.VI)
        val r = runBlocking { val id = Courses.add(ctx, 2, Courses.today() + 1, false); Courses.ensureCopies(ctx); db.runs().get(id)!! }
        val o = runBlocking { vn.chuongthien.app.tuxa.BellActs.opt(ctx) }!!
        assertFalse(o.getBoolean("early")); assertTrue(o.getBoolean("doha")); assertEquals(java.time.LocalDate.now().toEpochDay() + 2, o.getLong("day1"))
        fun now() = runBlocking { CourseOpt.of(db, db.programs().get(r.copyId)!!) }
        val out = runBlocking { vn.chuongthien.app.tuxa.BellActs.setOpt(ctx, "c1", org.json.JSONObject().put("run", r.id).put("early", true).put("doha", false)) }
        assertTrue(out.result.toString(), out.ok)
        assertEquals(true, now().early); assertEquals(false, now().doha)
        assertTrue(runBlocking { vn.chuongthien.app.tuxa.BellActs.undo(ctx, org.json.JSONObject().put("id", "c1")) }.ok)
        assertEquals(false, now().early); assertEquals(true, now().doha); assertEquals(r.meta, runBlocking { db.runs().get(r.id)!!.meta })
        assertFalse(runBlocking { vn.chuongthien.app.tuxa.BellActs.setOpt(ctx, "c2", org.json.JSONObject().put("run", r.id + 9).put("doha", false)) }.ok)
        today()
        wait("Thiền chung chiều Ngày 1"); assertTrue(has("Bật Doha buổi sáng"))
        shot("ngay-tru-1")
    }
}
