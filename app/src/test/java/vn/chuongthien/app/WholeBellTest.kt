package vn.chuongthien.app

import org.junit.Assert.*
import org.junit.Test
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Timeline

/**
 * Bản 1.2, việc 19 (Bước 7, mockup M8): chuông kết hợp coi như một file. Thời gian, thanh tua và đếm ngược
 * tính cả bộ gồm khoảng lặng; tua vào khoảng lặng thì chờ tới phần sau.
 */
class WholeBellTest {
    private val min = 60_000L

    /** Chuông 18:00, 3 phần mỗi phần 20 phút: 18:00, 18:25, 18:52 (lặng 5 và 7 phút). Hết lúc 19:12. */
    private fun whole(): Timeline.Whole {
        val bell = Bell(hour = 18, minute = 0, name = "Thiền buổi chiều", ringtoneId = 1)
        val ext = Ext(
            Ext.COMBO,
            listOf(
                Part(items = listOf(listOf(1L)), timing = Part.START),
                Part(items = listOf(listOf(2L)), timing = Part.START, sec = 18 * 3600 + 25 * 60),
                Part(items = listOf(listOf(3L)), timing = Part.START, sec = 18 * 3600 + 52 * 60),
            ),
        )
        return Timeline.of(bell, ext, { 20 * min }, day = 0).whole()
    }

    @Test fun totalIncludesSilences() {
        val w = whole()
        assertEquals(listOf(0L, 25 * min, 52 * min), w.rel)
        assertEquals(72 * min, w.total)
        assertEquals("1:12:00", Lang.clock(w.total))
    }

    @Test fun seekInsideAPartPlaysFromThatSpot() {
        val s = whole().seek(30 * min)!!
        assertEquals(1, s.index)
        assertEquals(5 * min, s.offset)
        assertEquals(0L, s.waitMs)
    }

    @Test fun seekIntoSilenceWaitsForTheNextPart() {
        // 22 phút: giữa phần 1 (hết phút 20) và phần 2 (phút 25) → im lặng 3 phút rồi phát phần 2 từ đầu.
        val s = whole().seek(22 * min)!!
        assertEquals(1, s.index)
        assertNull(s.offset)
        assertEquals(3 * min, s.waitMs)
        // Đang chờ: thời gian vẫn chạy, vị trí là phút 22.
        assertEquals(22 * min, whole().position(1, null, 3 * min))
    }

    @Test fun positionCountsWholeSetAndCountdownIncludesSilence() {
        val w = whole()
        // Đang phát phần 3 được 10 phút → phút 62, còn 10 phút.
        assertEquals(62 * min, w.position(2, 10 * min, 0))
        assertEquals(10 * min, w.total - w.position(2, 10 * min, 0))
        // Vừa hết phần 1, còn 5 phút lặng → phút 20, còn 52 phút gồm hai khoảng lặng.
        assertEquals(20 * min, w.position(1, null, 5 * min))
        assertEquals(52 * min, w.total - w.position(1, null, 5 * min))
        // Chờ lâu hơn khoảng lặng (máy kêu trễ) thì không lùi về trước phần 1.
        assertEquals(20 * min, w.position(1, null, 60 * min))
    }

    @Test fun seekPastTheEndIsNull() {
        assertNull(whole().seek(72 * min))
        assertEquals(2, whole().seek(72 * min - 1000)!!.index)
    }
}
