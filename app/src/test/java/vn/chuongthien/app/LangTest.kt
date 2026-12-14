package vn.chuongthien.app

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.Prefs

/** 1.1a: Ngôn ngữ chỉ còn Tiếng Việt và English; ai đang để "Theo máy" từ bản cũ được đổi sang một trong hai. */
@RunWith(AndroidJUnit4::class)
class LangTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun onlyVietnameseAndEnglish() {
        assertEquals(listOf(Lang.VI, Lang.EN), Lang.modes)
        assertEquals(listOf("Tiếng Việt", "English"), Lang.modes.map { Lang.modeName(it) })
    }

    @Config(sdk = [34])
    @Test fun oldSystemChoiceBecomesVietnameseOrEnglish() {
        val p = Prefs(ctx)
        p.lang = Lang.SYSTEM; p.langSynced = false
        Lang.load(ctx)
        assertNotEquals(Lang.SYSTEM, Lang.mode)
        assertNotEquals(Lang.SYSTEM, p.lang)
        // Máy ảo Robolectric để tiếng Anh nên ra English.
        assertEquals(Lang.EN, Lang.mode)
        // Ai đó xóa ngôn ngữ riêng của app trong Cài đặt máy: vẫn ra Tiếng Việt hoặc English, không ra "Theo máy".
        ctx.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
        Lang.load(ctx)
        assertEquals(Lang.EN, Lang.mode)
        Lang.set(ctx, Lang.VI)
        assertEquals(Lang.VI, Lang.mode)
    }

    @Config(sdk = [30])
    @Test fun oldSystemChoiceMigratesOnOlderAndroid() {
        val p = Prefs(ctx)
        p.lang = Lang.SYSTEM
        Lang.load(ctx)
        assertEquals(Lang.EN, Lang.mode)
        assertEquals(Lang.EN, p.lang)
        Lang.set(ctx, Lang.VI)
    }
}
