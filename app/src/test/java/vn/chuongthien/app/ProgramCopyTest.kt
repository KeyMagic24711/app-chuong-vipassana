package vn.chuongthien.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.ProgramCopy

/**
 * Bản 1.4 (R6): chép chương trình từ gói máy này sang gói máy khác. Trùng tên thì thêm "(2)", không ghi đè; nhạc đối chiếu
 * theo đường dẫn (nhạc có sẵn) hay khóa cloud; cài đặt mở rộng đổi theo số nhạc mới; dữ liệu cũ của máy nhận giữ nguyên.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ProgramCopyTest {
    private fun ring(id: Long, name: String, uri: String, builtIn: Boolean, key: String?) = JSONObject().put("id", id).put("name", name)
        .put("uri", uri).put("durationMs", 1000).put("builtIn", if (builtIn) 1 else 0).put("remoteKey", key ?: JSONObject.NULL)
    private fun prog(id: Long, name: String, runOf: Long? = null) = JSONObject().put("id", id).put("name", name).put("isCourse", 0).put("dayCount", 1)
        .put("runOf", runOf ?: JSONObject.NULL).put("forDay", JSONObject.NULL)
    private fun bell(id: Long, prog: Long, ring: Long, parts: String? = null) = JSONObject().put("id", id).put("hour", 4).put("minute", 0).put("name", "Thức")
        .put("ringtoneId", ring).put("enabled", 1).put("programId", prog).put("day", 0).put("parts", parts ?: JSONObject.NULL).put("originId", 9)

    private val ext = Ext(Ext.COMBO, listOf(Part(items = listOf(listOf(8L, 1L))), Part(items = listOf(listOf(7L)), timing = Part.AFTER))).toJson()
    private val src = JSONObject()
        .put("program", JSONArray().put(prog(5, "Sáng")).put(prog(6, "Khác")))
        .put("bell", JSONArray().put(bell(50, 5, 1)).put(bell(51, 5, 7, ext)).put(bell(60, 6, 1)))
        .put("ringtone", JSONArray().put(ring(1, "1 tiếng chuông", "raw:bell_1", true, null))
            .put(ring(7, "Bài tự thêm", "file:kho_own_abc.mp3", false, "audio/own/abc.mp3"))
            .put(ring(8, "Doha", "file:kho_dohas_x.mp3", false, "audio/dohas/x.mp3")))
        .put("course_run", JSONArray())
    private val dst = JSONObject()
        .put("program", JSONArray().put(prog(3, "Sáng")).put(prog(9, "Sáng (2)", runOf = 3)))
        .put("bell", JSONArray().put(bell(30, 3, 1)))
        .put("ringtone", JSONArray().put(ring(1, "1 tiếng chuông", "raw:bell_1", true, null)).put(ring(20, "Doha", "file:kho_dohas_x.mp3", false, "audio/dohas/x.mp3")))
        .put("course_run", JSONArray()).put("prefs", JSONObject().put("lang", "vi"))

    private fun rows(o: JSONObject, t: String) = o.getJSONArray(t).let { a -> List(a.length()) { a.getJSONObject(it) } }

    @Test fun copiesProgramWithNewNameAndMappedSounds() {
        val r = ProgramCopy.merge(src, 5, dst)
        assertEquals("bản chạy riêng không tính khi đặt tên", "Sáng (2)", r.name)
        assertEquals(10L, r.programId)
        val p = rows(r.data, "program").single { it.getLong("id") == 10L }
        assertTrue(p.isNull("runOf"))
        val bells = rows(r.data, "bell").filter { it.getLong("programId") == 10L }
        assertEquals(listOf(31L, 32L), bells.map { it.getLong("id") })
        assertEquals(1L, bells[0].getLong("ringtoneId"))
        assertTrue(bells.all { it.isNull("originId") })
        val rings = rows(r.data, "ringtone")
        assertEquals(3, rings.size)
        val own = rings.single { it.optString("remoteKey") == "audio/own/abc.mp3" }
        assertEquals(21L, own.getLong("id"))
        assertEquals(21L, bells[1].getLong("ringtoneId"))
        val e = Ext.parse(bells[1].getString("parts"))!!
        assertEquals("nhạc kho khớp theo khóa cloud, nhạc có sẵn theo đường dẫn", listOf(listOf(20L, 1L)), e.parts[0].items)
        assertEquals(listOf(listOf(21L)), e.parts[1].items)
    }

    @Test fun keepsEverythingTheDeviceHad() {
        val r = ProgramCopy.merge(src, 5, dst)
        assertEquals("vi", r.data.getJSONObject("prefs").getString("lang"))
        assertEquals(dst.getJSONArray("bell").getJSONObject(0).toString(), r.data.getJSONArray("bell").getJSONObject(0).toString())
        assertEquals(3, r.data.getJSONArray("program").length())
        assertEquals("gói gốc không bị sửa", 1, dst.getJSONArray("bell").length())
        assertTrue(rows(r.data, "bell").none { it.getLong("programId") == 6L })
    }

    @Test fun uniqueNames() {
        assertEquals("A", ProgramCopy.uniqueName("A", listOf("B")))
        assertEquals("A (3)", ProgramCopy.uniqueName("A", listOf("A", "A (2)")))
    }

    @Test(expected = IllegalArgumentException::class) fun unknownProgram() {
        ProgramCopy.merge(src, 99, dst)
    }
}
