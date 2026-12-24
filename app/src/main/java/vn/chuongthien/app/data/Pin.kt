package vn.chuongthien.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Chống bấm nhầm (bản 1.6): một công tắc và mã PIN 4 số, thay danh sách 13 thao tác cần mật khẩu. Bật thì mọi chỗ sửa đều hỏi
 * PIN một lần, dùng tới khi app ra nền; xem lịch và nút DỪNG không bao giờ hỏi.
 * Máy đang dùng mật khẩu cũ thì giữ nguyên cách cũ (mật khẩu, danh sách thao tác) cho tới khi đặt PIN.
 */
object Pin {
    /** Đã nhập đúng PIN, đang được sửa; app ra nền thì khóa lại ([Session.lock]). */
    val open = MutableStateFlow(false)

    fun isSet(ctx: Context): Boolean = Prefs(ctx).pinHash.isNotEmpty()

    /** Đang bật Chống bấm nhầm bằng PIN. */
    fun on(ctx: Context): Boolean = Prefs(ctx).let { it.askPassword && it.pinHash.isNotEmpty() }

    /** Đang khóa: mọi việc sửa phải nhập PIN. */
    fun locked(ctx: Context): Boolean = on(ctx) && !open.value

    fun valid(pin: String): Boolean = pin.length == 4 && pin.all { it in '0'..'9' }

    /** Chạy ngoài luồng giao diện (băm mất một lúc). */
    fun set(ctx: Context, pin: String) {
        require(valid(pin))
        val p = Prefs(ctx)
        p.pinHash = Admin.hash(pin)
        p.askPassword = true
    }

    fun clear(ctx: Context) { Prefs(ctx).pinHash = "" }

    fun check(ctx: Context, pin: String): Boolean = Prefs(ctx).pinHash.let { it.isNotEmpty() && Admin.check(pin, it) }
}
