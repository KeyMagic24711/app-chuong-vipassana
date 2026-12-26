package vn.chuongthien.app.data

import android.content.Context
import android.content.SharedPreferences
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.dps

class Prefs(ctx: Context) {
    private val appCtx: Context = ctx.applicationContext ?: ctx
    private val sp: SharedPreferences = ctx.dps().getSharedPreferences(Store.prefsName(), Context.MODE_PRIVATE)
    /**
     * Bản 1.4: cài đặt giao diện của chính app (ngôn ngữ, sáng/tối, cỡ chữ, kiểm cập nhật). App chuông: cùng tệp như cũ.
     * Bell Remote: một tệp chung `remote-ui`, không đổi theo máy chuông đang chọn.
     */
    private val ui: SharedPreferences = if (BuildConfig.REMOTE) ctx.dps().getSharedPreferences("remote-ui", Context.MODE_PRIVATE) else sp

    /**
     * "Tắt loa ngoài". Bật: có tai nghe dây hoặc Bluetooth thì chỉ phát ở đó, mất kết nối thì ra loa ngoài.
     * Tắt: phát loa ngoài, có tai nghe thì phát cả hai. Máy cài mới mặc định tắt; máy đang dùng bản cũ giữ như cũ (bật).
     */
    /** Kênh phát cho tai nghe và loa Bluetooth: false = kênh nhạc (mặc định), true = kênh báo thức. */
    var externalAlarm: Boolean
        get() = sp.getBoolean("externalAlarm", false)
        set(v) = sp.edit().putBoolean("externalAlarm", v).apply()

    /** Thời gian phát im lặng để đánh thức loa Bluetooth trước khi kêu (ms): 0, 500, 1000 (mặc định) hoặc 2000. */
    var btWakeMs: Int
        get() = sp.getInt("btWakeMs", 1000)
        set(v) = sp.edit().putInt("btWakeMs", v.coerceIn(0, 2000)).apply()

    var externalOnly: Boolean
        get() = sp.getBoolean("externalOnly", sp.contains("lastCheckedAt"))
        set(v) = sp.edit().putBoolean("externalOnly", v).apply()

    /** Mục U (1.6b): dấu nội dung mẫu khóa lúc khóa [run] bắt đầu hoặc lần áp dụng gần nhất; dấu của lần sửa đã bấm bỏ qua. */
    fun runMark(run: Long): String? = sp.getString("runMark$run", null)
    fun setRunMark(run: Long, v: String?) = sp.edit().apply { if (v == null) { remove("runMark$run"); remove("runMarkSkip$run") } else putString("runMark$run", v) }.apply()
    fun runMarkSkipped(run: Long): String? = sp.getString("runMarkSkip$run", null)
    fun setRunMarkSkipped(run: Long, v: String) = sp.edit().putString("runMarkSkip$run", v).apply()

    /** Bản 1.4, chỉ Bell Remote: lần sửa gần nhất chưa gửi cho máy chuông này (0 = đã gửi hết). */
    var remoteDirtyAt: Long
        get() = sp.getLong("remoteDirtyAt", 0L)
        set(v) = sp.edit().putLong("remoteDirtyAt", v).apply()

    /** Bản 1.4, chỉ Bell Remote (bản dữ liệu của một máy): số hiệu và dấu của gói đã tải về, lệnh "apply" đang chờ máy nhận. */
    var remoteBaseRev: Long
        get() = sp.getLong("remoteBaseRev", -1L)
        set(v) = sp.edit().putLong("remoteBaseRev", v).apply()
    var remoteBaseHash: String
        get() = sp.getString("remoteBaseHash", "").orEmpty()
        set(v) = sp.edit().putString("remoteBaseHash", v).apply()
    var remotePendingCmd: String
        get() = sp.getString("remotePendingCmd", "").orEmpty()
        set(v) = sp.edit().putString("remotePendingCmd", v).apply()

    var volumePct: Int
        get() = sp.getInt("volumePct", 80)
        set(v) = sp.edit().putInt("volumePct", v.coerceIn(5, 100)).apply()

    /** Thời điểm mọi chuông trước đó đã được tính (kêu hoặc ghi là lỡ). */
    var lastCheckedAt: Long
        get() = sp.getLong("lastCheckedAt", 0L)
        set(v) = sp.edit().putLong("lastCheckedAt", v).apply()

    /**
     * Chuông thật kêu gần nhất: giờ bắt đầu và id chuông (rà soát 17/12/2026, mục 7). Hai chuông bắt đầu trùng đúng giây thì
     * máy chỉ hẹn được từng chuông một: nhờ mốc này chuông còn lại (id lớn hơn) vẫn được hẹn ngay sau, không bị bỏ.
     */
    var firedAt: Long
        get() = sp.getLong("firedAt", 0L)
        set(v) = sp.edit().putLong("firedAt", v).apply()

    var firedBell: Long
        get() = sp.getLong("firedBell", 0L)
        set(v) = sp.edit().putLong("firedBell", v).apply()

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

    /** Chế độ Không làm phiền của máy trước khi app tạm đổi để kêu chuông; -1 là không đổi gì. */
    var dndRestore: Int
        get() = sp.getInt("dndRestore", -1)
        set(v) = sp.edit().putInt("dndRestore", v).apply()

    /**
     * Mục 21 (bản 1.3.1): âm lượng gốc trước khi chuông nâng lên, dạng "luồng:mức" cách nhau dấu phẩy; trống là đã trả lại.
     * Ghi ngay (commit) để app bị máy tắt hẳn giữa lúc kêu thì lần chạy sau vẫn trả lại được.
     */
    var volRestore: String
        get() = sp.getString("volRestore", "").orEmpty()
        set(v) { sp.edit().putString("volRestore", v).commit() }

    /** Mục 21: chuông thật đang kêu (tên ghi hai thứ tiếng, giờ chuông); trống là không có. Còn lại lúc dịch vụ chạy lại là bị máy tắt giữa chừng. */
    var ringingName: String
        get() = sp.getString("ringingName", "").orEmpty()
        set(v) { sp.edit().putString("ringingName", v).commit() }

    /** Id của chuông đang kêu; 0 là không phải chuông theo lịch. */
    var ringingBell: Long
        get() = sp.getLong("ringingBell", 0L)
        set(v) { sp.edit().putLong("ringingBell", v).commit() }

    var ringingAt: Long
        get() = sp.getLong("ringingAt", 0L)
        set(v) { sp.edit().putLong("ringingAt", v).commit() }

    /** Mục 10 (bản 1.3.1): chuông đang hẹn báo thức (giờ kêu, tên); để biết chuông bị lỡ khi sửa lịch hẹn lại. */
    var armedAt: Long
        get() = sp.getLong("armedAt", 0L)
        set(v) = sp.edit().putLong("armedAt", v).apply()

    var armedName: String
        get() = sp.getString("armedName", "").orEmpty()
        set(v) = sp.edit().putString("armedName", v).apply()

    /** Bản 1.6: id của chuông đang hẹn, để dòng "Bị lỡ" biết chuông nào. */
    var armedBell: Long
        get() = sp.getLong("armedBell", 0L)
        set(v) = sp.edit().putLong("armedBell", v).apply()

    /** Lần kêu gần nhất qua tai nghe/loa ngoài máy chỉ cho đặt tới mức này (%) vì cảnh báo âm lượng cao; 0 là đủ mức. */
    var volumeCapPct: Int
        get() = sp.getInt("volumeCapPct", 0)
        set(v) = sp.edit().putInt("volumeCapPct", v).apply()

    var lastWarnDay: Long
        get() = sp.getLong("lastWarnDay", 0L)
        set(v) = sp.edit().putLong("lastWarnDay", v).apply()

    /** 0: theo máy, 1: sáng, 2: tối */
    var themeMode: Int
        get() = ui.getInt("themeMode", 0)
        set(v) = ui.edit().putInt("themeMode", v).apply()

    /** Bản 1.6b (mục BB): hiện giờ kiểu 12 giờ AM/PM. */
    var hours12: Boolean
        get() = ui.getBoolean("hours12", false)
        set(v) = ui.edit().putBoolean("hours12", v).apply()

    /** Bản 1.6b (mục AM): chuông đã kêu hôm nay vừa đổi cho các ngày sau, để ghi dưới tên chuông. Xem LaterNote. */
    var laterNote: String
        get() = ui.getString("laterNote", "").orEmpty()
        set(v) = ui.edit().putString("laterNote", v).apply()

    /** Bản 1.6: bộ giao diện, 0 Cổ điển (mặc định), 1 Hiện đại. */
    var themeSet: Int
        get() = ui.getInt("themeSet", 0).coerceIn(0, 2)
        set(v) = ui.edit().putInt("themeSet", v.coerceIn(0, 2)).apply()

    /** "vi" hoặc "en" */
    var lang: String
        get() = ui.getString("lang", "vi") ?: "vi"
        set(v) = ui.edit().putString("lang", v).apply()

    /** Đã ghi ngôn ngữ vào cài đặt ngôn ngữ ứng dụng của Android 13+ chưa. */
    var langSynced: Boolean
        get() = ui.getBoolean("langSynced", false)
        set(v) = ui.edit().putBoolean("langSynced", v).apply()

    /** Bật Mật khẩu: hỏi mật khẩu quản trị cho thao tác cần bảo vệ; tắt thì việc nào cũng làm luôn, không hỏi. */
    var askPassword: Boolean
        // Bản 1.6: máy cài mới chưa bật Chống bấm nhầm; máy lên từ bản cũ giữ như cũ.
        get() = sp.getBoolean("askPassword", if (sp.contains("askPassword")) true else !freshInstall())
        set(v) = sp.edit().putBoolean("askPassword", v).apply()

    /** Bản 1.6: ghi lại lần đầu mở app, để sau khi cập nhật máy vẫn giữ đúng tình trạng khóa. */
    fun settleLock() { if (!sp.contains("askPassword")) askPassword = askPassword }

    /** Công tắc "Sửa nhanh" của bản cũ (bỏ qua mọi mật khẩu); chỉ còn đọc để chuyển sang [locked]. */
    private val oldQuickEdit: Boolean get() = sp.getBoolean("quickEdit", false)

    /** Cỡ chữ trong app: 0 Nhỏ, 1 Vừa (mặc định), 2 Lớn, 3 Rất lớn. */
    /** Danh sách thao tác cần mật khẩu. Chưa lưu lần nào (máy lên từ bản cũ) thì chọn sẵn theo [Lock.initial] rồi lưu luôn. */
    var locked: Set<Act>
        get() {
            sp.getStringSet("locked", null)?.let { return Act.parse(it) }
            return Lock.initial(oldQuickEdit, freshInstall()).also { locked = it }
        }
        set(v) = sp.edit().putStringSet("locked", v.map { it.name }.toSet()).apply()

    /** Mục 3 (bản 1.3.1): máy vừa cài app lần đầu (chưa cập nhật lần nào), không phải máy lên từ bản cũ. */
    private fun freshInstall(): Boolean = runCatching {
        val i = appCtx.packageManager.getPackageInfo(appCtx.packageName, 0)
        i.firstInstallTime > 0 && i.firstInstallTime == i.lastUpdateTime
    }.getOrDefault(false)

    /** Hai quyền "Sửa chương trình" của bản cũ, để chuyển sang công tắc Bảo vệ bằng mật khẩu (xem [Lock.oldProgramLocks]). */
    fun oldProgramLocks(): Pair<Boolean, Boolean> = Lock.oldProgramLocks(sp.getStringSet("locked", null), oldQuickEdit)

    var textSize: Int
        get() = ui.getInt("textSize", 1).coerceIn(0, 3)
        set(v) = ui.edit().putInt("textSize", v.coerceIn(0, 3)).apply()

    /** Hiện tính năng Tạm tắt chuông (mục menu). Mặc định ẩn, bật trong Quản trị. */
    /** Quản trị › Hiện Hướng dẫn sử dụng ở menu (bản 1.2, mặc định tắt). */
    var showGuide: Boolean
        get() = sp.getBoolean("showGuide", false)
        set(v) {
            sp.edit().putBoolean("showGuide", v).apply()
            guideShown.value = v
        }

    var showPause: Boolean
        get() = sp.getBoolean("showPause", false)
        set(v) {
            sp.edit().putBoolean("showPause", v).apply()
            pauseShown.value = v
        }

    /** Tắt Tạm tắt chuông trong Quản trị: đang tạm tắt thì kết thúc luôn để chuông kêu lại. Trả về true nếu đã kết thúc một lần tạm tắt. */
    fun hidePause(): Boolean {
        showPause = false
        val wasPaused = pauseUntil > System.currentTimeMillis()
        pauseUntil = 0; pauseFrom = 0
        return wasPaused
    }

    companion object {
        /** Trạng thái hiện mục Tạm tắt chuông cho giao diện, đổi ngay khi bật/tắt trong Quản trị. */
        val pauseShown = androidx.compose.runtime.mutableStateOf(false)
        val guideShown = androidx.compose.runtime.mutableStateOf(false)
    }

    /** Chương trình một ngày chạy lặp khi không có khóa thiền nào; 0 là không có Chế độ mặc định (không chuông nào kêu). */
    var defaultProgramId: Long
        get() = sp.getLong("defaultProgramId", Seed.DEFAULT_ID)
        set(v) = sp.edit().putLong("defaultProgramId", v).apply()

    /** Mốc tính vòng của Chế độ mặc định nhiều ngày (epochDay của Ngày 1). */
    var defaultAnchor: Long
        get() = sp.getLong("defaultAnchor", 0L)
        set(v) = sp.edit().putLong("defaultAnchor", v).apply()

    /** Tự cập nhật (bản 1.3, Q7): lần kiểm gần nhất và latest.json của bản mới (trống là đang dùng bản mới nhất). Riêng từng máy. */
    var updateCheckedAt: Long
        get() = ui.getLong("updateCheckedAt", 0L)
        set(v) = ui.edit().putLong("updateCheckedAt", v).apply()

    var updateJson: String
        get() = ui.getString("updateJson", "").orEmpty()
        set(v) = ui.edit().putString("updateJson", v).apply()

    /** Lần cuối máy này đẩy bản sao lưu lên cloud (bản 1.3): giờ và tên máy Worker ghi nhận. Riêng từng máy, không sao lưu. */
    var cloudLastPush: Long
        get() = sp.getLong("cloudLastPush", 0L)
        set(v) = sp.edit().putLong("cloudLastPush", v).apply()

    var cloudLastDevice: String
        get() = sp.getString("cloudLastDevice", "").orEmpty()
        set(v) = sp.edit().putString("cloudLastDevice", v).apply()

    /** Dấu nội dung của bản tự sao lưu gần nhất: không đổi thì không lưu bản mới. */
    var lastBackupHash: String
        get() = sp.getString("lastBackupHash", "").orEmpty()
        set(v) = sp.edit().putString("lastBackupHash", v).apply()

    /** Tạm tắt chuông: không chuông nào kêu trong [pauseFrom, pauseUntil). 0 là không tạm tắt. */
    var pauseFrom: Long
        get() = sp.getLong("pauseFrom", 0L)
        set(v) = sp.edit().putLong("pauseFrom", v).apply()

    var pauseUntil: Long
        get() = sp.getLong("pauseUntil", 0L)
        set(v) = sp.edit().putLong("pauseUntil", v).apply()

    fun paused(at: Long): Boolean = pauseUntil > 0 && at >= pauseFrom && at < pauseUntil || held(at)

    /**
     * Bản 1.6: máy đang được giữ yên cho một khóa đang hướng dẫn: mọi chuông không kêu, không đổi được từ Tạm tắt hay Bell Remote,
     * tự hết lúc [holdUntil]. Riêng với Tạm tắt ([pauseUntil]) để lệnh bật lại chuông không mở nhầm.
     */
    var holdFrom: Long
        get() = sp.getLong("holdFrom", 0L)
        set(v) = sp.edit().putLong("holdFrom", v).apply()
    var holdUntil: Long
        get() = sp.getLong("holdUntil", 0L)
        set(v) = sp.edit().putLong("holdUntil", v).apply()

    fun held(at: Long): Boolean = holdUntil > 0 && at >= holdFrom && at < holdUntil

    /** Mật khẩu Quản trị đã đổi (chuỗi băm PBKDF2); rỗng là dùng mật khẩu mặc định. */
    var adminHash: String
        get() = sp.getString("adminHash", "").orEmpty()
        set(v) = sp.edit().putString("adminHash", v).apply()

    /** Bản 1.6: ngày (epochDay) đã tự kiểm thêm lần chiều trước khóa. */
    var eveCheckDay: Long
        get() = sp.getLong("eveCheckDay", 0)
        set(v) = sp.edit().putLong("eveCheckDay", v).apply()

    /** Bản 1.6: thoát Màn trực phải nhập mã PIN. */
    var dutyPin: Boolean
        get() = sp.getBoolean("dutyPin", false)
        set(v) = sp.edit().putBoolean("dutyPin", v).apply()

    /** Bản 1.6: mã PIN 4 số của Chống bấm nhầm (chuỗi băm); trống là chưa đặt, máy còn dùng mật khẩu cũ. */
    var pinHash: String
        get() = sp.getString("pinHash", "").orEmpty()
        set(v) = sp.edit().putString("pinHash", v).apply()

    /** Mật khẩu quản trị đặt trên máy, mã hóa bằng khóa Android Keystore của máy (để Quản trị ẩn xem lại được). */
    /** PIN đang dùng, mã hóa bằng khóa trong máy, để xem lại ở Quản trị › Mã PIN (bản 1.6b). Không có trong bản sao lưu. */
    var pinEnc: String
        get() = sp.getString("pinEnc", "").orEmpty()
        set(v) = sp.edit().putString("pinEnc", v).apply()

    var adminEnc: String
        get() = sp.getString("adminEnc", "").orEmpty()
        set(v) = sp.edit().putString("adminEnc", v).apply()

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

    var durationsFilled: Boolean
        get() = sp.getBoolean("durationsFilled", false)
        set(v) = sp.edit().putBoolean("durationsFilled", v).apply()

    /** Các cài đặt đi theo file sao lưu (không có mật khẩu, không có thư mục sao lưu của máy cũ). */
    fun exportMap(): Map<String, Any> = mapOf(
        "externalOnly" to externalOnly, "externalAlarm" to externalAlarm, "btWakeMs" to btWakeMs, "volumePct" to volumePct, "themeMode" to themeMode, "themeSet" to themeSet, "hours12" to hours12,
        "defaultProgramId" to defaultProgramId, "defaultAnchor" to defaultAnchor, "lang" to lang, "askPassword" to askPassword, "showPause" to showPause, "showGuide" to showGuide, "textSize" to textSize,
        "locked" to locked.map { it.name }.sorted(),
    )

    fun importMap(m: Map<String, Any?>) {
        (m["hours12"] as? Boolean)?.let { hours12 = it }
        (m["externalOnly"] as? Boolean)?.let { externalOnly = it }
        (m["externalAlarm"] as? Boolean)?.let { externalAlarm = it }
        (m["btWakeMs"] as? Number)?.let { btWakeMs = it.toInt() }
        (m["volumePct"] as? Number)?.let { volumePct = it.toInt() }
        (m["themeMode"] as? Number)?.let { themeMode = it.toInt() }
        (m["themeSet"] as? Number)?.let { themeSet = it.toInt() }
        (m["defaultProgramId"] as? Number)?.let { defaultProgramId = it.toLong() }
        (m["defaultAnchor"] as? Number)?.let { defaultAnchor = it.toLong() }
        (m["lang"] as? String)?.takeIf { it == "vi" || it == "en" || it == "system" }?.let { lang = it }
        (m["askPassword"] as? Boolean)?.let { askPassword = it }
        (m["showPause"] as? Boolean)?.let { showPause = it }
        (m["showGuide"] as? Boolean)?.let { showGuide = it }
        (m["locked"] as? List<*>)?.let { locked = Act.parse(it.filterIsInstance<String>()) }
        (m["textSize"] as? Number)?.let { textSize = it.toInt() }
    }
}
