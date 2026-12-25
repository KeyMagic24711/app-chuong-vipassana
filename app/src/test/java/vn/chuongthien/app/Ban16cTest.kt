package vn.chuongthien.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.chuongthien.app.data.*
import vn.chuongthien.app.tuxa.BellActs
import vn.chuongthien.app.tuxa.PinSeal

/** Bản 1.6c, phần chung của hai app: mã PIN gửi đi đã mã hóa (B13), ngày cuối khóa, hoàn tác đổi ngày (C8). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Ban16cTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    @Test fun sealedPinOpensOnlyWithItsKey() {
        val a = PinSeal.pair(); val b = PinSeal.pair()
        val enc = PinSeal.seal("4826", PinSeal.open(a))
        assertFalse("4826" in enc)
        assertEquals("4826", PinSeal.unseal(enc, a))
        assertNull(PinSeal.unseal(enc, b)); assertNull(PinSeal.unseal("hỏng", a))
        assertNotEquals("mỗi lần một khác", enc, PinSeal.seal("4826", PinSeal.open(a)))
    }

    @Test fun bellAnswersPinRequest() = runBlocking {
        val k = PinSeal.pair(); val body = JSONObject().put("key", PinSeal.open(k))
        vn.chuongthien.app.data.Admin.secretKey = { javax.crypto.spec.SecretKeySpec(ByteArray(16) { it.toByte() }, "AES") }
        Pin.clear(ctx)
        assertEquals("nopin", BellActs.pinGet(ctx, body).result.getString("error"))
        Pin.set(ctx, "4826")
        val r = BellActs.pinGet(ctx, body)
        assertTrue(r.result.toString(), r.ok); assertEquals("4826", PinSeal.unseal(r.result.getString("enc"), k))
        assertFalse("4826" in r.result.toString())
        assertEquals("key", BellActs.pinGet(ctx, JSONObject().put("key", "xyz")).result.getString("error"))
        Pin.clear(ctx)
    }

    @Test fun changedDayCanBeUndone() = runBlocking {
        val db = AppDb.get(ctx)
        val r = db.runs().get(Courses.startNow(ctx, 2, 2))!!
        Courses.changeDay(ctx, r, 4)
        assertEquals(r.startDay - 2, db.runs().get(r.id)!!.startDay)
        Undo.restoreDay(ctx, r)
        assertEquals(r.startDay, db.runs().get(r.id)!!.startDay)
        Courses.delete(ctx, db.runs().get(r.id)!!)
    }
}
