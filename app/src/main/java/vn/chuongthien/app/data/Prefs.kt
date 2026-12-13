package vn.chuongthien.app.data

import android.content.Context
import android.content.SharedPreferences
import vn.chuongthien.app.dps

class Prefs(ctx: Context) {
    companion object {
        const val NO_DEFAULT = 0L
    }

    private val sp: SharedPreferences = ctx.dps().getSharedPreferences("chuong", Context.MODE_PRIVATE)

    /** Bật: chỉ phát qua dây cắm / Bluetooth; không nối gì thì phát loa điện thoại. */
    var externalOnly: Boolean
        get() = sp.getBoolean("externalOnly", false)
        set(v) = sp.edit().putBoolean("externalOnly", v).apply()

    /**
     * Công tắc Tắt loa ngoài: cài mới mặc định tắt như mockup; cài đè lên bản cũ thì giữ như cũ
     * (bản cũ mặc định "chỉ phát qua tai nghe, Bluetooth", tức công tắc này bật).
     */
    fun initExternalOnly(upgrade: Boolean) {
        if (!sp.contains("externalOnly")) sp.edit().putBoolean("externalOnly", upgrade).apply()
    }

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

    var popupDone: Boolean
        get() = sp.getBoolean("popupDone", false)
        set(v) = sp.edit().putBoolean("popupDone", v).apply()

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

    /** Chương trình một ngày chạy lặp khi không có khóa thiền nào; [NO_DEFAULT] là không chọn Chế độ mặc định (không chuông nào kêu). */
    var defaultProgramId: Long
        get() = sp.getLong("defaultProgramId", Seed.DEFAULT_ID)
        set(v) = sp.edit().putLong("defaultProgramId", v).apply()

    /** Tạm tắt chuông: không chuông nào kêu trong [pauseFrom, pauseUntil). 0 là không tạm tắt. */
    var pauseFrom: Long
        get() = sp.getLong("pauseFrom", 0L)
        set(v) = sp.edit().putLong("pauseFrom", v).apply()

    var pauseUntil: Long
        get() = sp.getLong("pauseUntil", 0L)
        set(v) = sp.edit().putLong("pauseUntil", v).apply()

    fun paused(at: Long): Boolean = pauseUntil > 0 && at >= pauseFrom && at < pauseUntil

    /** Mật khẩu Quản trị đã đổi (chuỗi băm PBKDF2); rỗng là dùng mật khẩu mặc định. */
    var adminHash: String
        get() = sp.getString("adminHash", "").orEmpty()
        set(v) = sp.edit().putString("adminHash", v).apply()

    /** Mật khẩu Quản trị đã đổi, mã hóa bằng khóa riêng của máy (Android Keystore) để Quản trị bấm Hiện xem lại được. */
    var adminSecret: String
        get() = sp.getString("adminSecret", "").orEmpty()
        set(v) = sp.edit().putString("adminSecret", v).apply()

    /** Bật (mặc định): việc quan trọng hỏi mật khẩu quản trị. Tắt: chỉ cần gõ chữ XAC NHAN. */
    var askAdminPw: Boolean
        get() = sp.getBoolean("askAdminPw", true)
        set(v) = sp.edit().putBoolean("askAdminPw", v).apply()

    /** Sửa nhanh khi khóa đang chạy: thêm, sửa, xóa chuông chỉ cho hôm đó, không xác nhận lần 2. Mặc định tắt. */
    var quickEdit: Boolean
        get() = sp.getBoolean("quickEdit", false)
        set(v) = sp.edit().putBoolean("quickEdit", v).apply()

    /** Thư mục sao lưu (Storage Access Framework) */
    var backupTreeUri: String
        get() = sp.getString("backupTreeUri", "").orEmpty()
        set(v) = sp.edit().putString("backupTreeUri", v).apply()

    var autoBackup: Boolean
        get() = sp.getBoolean("autoBackup", false)
        set(v) = sp.edit().putBoolean("autoBackup", v).apply()

    var lastBackupAt: Long
        get() = sp.getLong("lastBackupAt", 0L)
        set(v) = sp.edit().putLong("lastBackupAt", v).apply()

    var lastBackupDay: Long
        get() = sp.getLong("lastBackupDay", -1L)
        set(v) = sp.edit().putLong("lastBackupDay", v).apply()

    var lastBackupError: String
        get() = sp.getString("lastBackupError", "").orEmpty()
        set(v) = sp.edit().putString("lastBackupError", v).apply()

    var lastBatteryWarnDay: Long
        get() = sp.getLong("lastBatteryWarnDay", -1L)
        set(v) = sp.edit().putLong("lastBatteryWarnDay", v).apply()

    /** Báo chuông bị lỡ ở màn Hôm nay: các lần lỡ trước thời điểm này đã xem rồi. */
    var missedSeenAt: Long
        get() = sp.getLong("missedSeenAt", 0L)
        set(v) = sp.edit().putLong("missedSeenAt", v).apply()

    /** Ngày (epochDay) đã bấm Đã hiểu ở cảnh báo pin yếu. */
    var batteryOkDay: Long
        get() = sp.getLong("batteryOkDay", -1L)
        set(v) = sp.edit().putLong("batteryOkDay", v).apply()

    var durationsFilled: Boolean
        get() = sp.getBoolean("durationsFilled", false)
        set(v) = sp.edit().putBoolean("durationsFilled", v).apply()

    /** Các cài đặt đi theo file sao lưu (không có mật khẩu, không có thư mục sao lưu của máy cũ). */
    fun exportMap(): Map<String, Any> = mapOf(
        "externalOnly" to externalOnly, "volumePct" to volumePct, "themeMode" to themeMode,
        "defaultProgramId" to defaultProgramId,
    )

    fun importMap(m: Map<String, Any?>) {
        (m["externalOnly"] as? Boolean)?.let { externalOnly = it }
        (m["volumePct"] as? Number)?.let { volumePct = it.toInt() }
        (m["themeMode"] as? Number)?.let { themeMode = it.toInt() }
        (m["defaultProgramId"] as? Number)?.let { defaultProgramId = it.toLong() }
    }
}
