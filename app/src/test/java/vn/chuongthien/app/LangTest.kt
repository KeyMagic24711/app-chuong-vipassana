package vn.chuongthien.app

import org.junit.Assert.assertEquals
import org.junit.Test

/** 1.1a: Ngôn ngữ chỉ còn Tiếng Việt và English; ai đang để "Theo máy" từ bản cũ được đổi sang một trong hai. */
class LangTest {
    @Test fun onlyVietnameseAndEnglish() {
        assertEquals(listOf(Lang.VI, Lang.EN), Lang.modes)
        assertEquals("Tiếng Việt", Lang.modeName(Lang.VI))
        assertEquals("English", Lang.modeName(Lang.EN))
    }

    @Test fun oldSystemChoiceFollowsThePhoneLanguage() {
        assertEquals(Lang.VI, Lang.migrate(Lang.SYSTEM, systemVietnamese = true))
        assertEquals(Lang.EN, Lang.migrate(Lang.SYSTEM, systemVietnamese = false))
    }

    @Test fun vietnameseAndEnglishStayAsChosen() {
        assertEquals(Lang.VI, Lang.migrate(Lang.VI, systemVietnamese = false))
        assertEquals(Lang.EN, Lang.migrate(Lang.EN, systemVietnamese = true))
    }
}
