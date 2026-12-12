package vn.chuongthien.app.data

import android.content.Context
import android.content.SharedPreferences
import vn.chuongthien.app.dps

class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.dps().getSharedPreferences("chuong", Context.MODE_PRIVATE)

    /** Bật: chỉ phát qua dây cắm / Bluetooth; không nối gì thì phát loa điện thoại. */
    var externalOnly: Boolean
        get() = sp.getBoolean("externalOnly", true)
        set(v) = sp.edit().putBoolean("externalOnly", v).apply()

    var volumePct: Int
        get() = sp.getInt("volumePct", 80)
        set(v) = sp.edit().putInt("volumePct", v.coerceIn(5, 100)).apply()

    /** Thời điểm mọi chuông trước đó đã được tính (kêu hoặc ghi là lỡ). */
    var lastCheckedAt: Long
        get() = sp.getLong("lastCheckedAt", 0L)
        set(v) = sp.edit().putLong("lastCheckedAt", v).apply()

    /** Giờ "Thử chuông sau 2 phút"; 0 là không có. */
    var testAt: Long
        get() = sp.getLong("testAt", 0L)
        set(v) = sp.edit().putLong("testAt", v).apply()

    var autostartDone: Boolean
        get() = sp.getBoolean("autostartDone", false)
        set(v) = sp.edit().putBoolean("autostartDone", v).apply()

    var lastWarnDay: Long
        get() = sp.getLong("lastWarnDay", 0L)
        set(v) = sp.edit().putLong("lastWarnDay", v).apply()

    /** 0: theo máy, 1: sáng, 2: tối */
    var themeMode: Int
        get() = sp.getInt("themeMode", 0)
        set(v) = sp.edit().putInt("themeMode", v).apply()

    /** Chương trình một ngày chạy lặp khi không có khóa thiền nào. */
    var defaultProgramId: Long
        get() = sp.getLong("defaultProgramId", Seed.DEFAULT_ID)
        set(v) = sp.edit().putLong("defaultProgramId", v).apply()
}
