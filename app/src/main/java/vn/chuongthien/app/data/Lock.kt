package vn.chuongthien.app.data

/**
 * Các việc có thể đặt "cần mật khẩu quản trị" (Quản trị › Danh sách thao tác cần mật khẩu).
 * [group]: 0 Hôm nay, 1 Lịch khóa thiền, 2 Chương trình chuông, 3 Nhạc chuông, 4 Cài đặt và dữ liệu.
 * [onByDefault]: việc xóa, việc đổi khóa thiền và việc đổi lịch gốc được tích sẵn.
 * Bản 1.2 bỏ 2 quyền "Sửa chương trình" (Q6): sửa chương trình hỏi mật khẩu khi chương trình bật Bảo vệ bằng mật khẩu.
 * Tên quyền cũ còn lưu trong máy được bỏ qua khi đọc ([parse]).
 */
enum class Act(val group: Int, val onByDefault: Boolean) {
    TODAY_BELLS(0, false), TODAY_TO_SOURCE(0, true), PAUSE(0, false),
    COURSE_SCHEDULE(1, true), COURSE_STOP(1, true), COURSE_DELETE(1, true), COURSE_DAY(1, true),
    DEFAULT_MODE(2, true), PROGRAM_DELETE(2, true),
    RINGTONE_EDIT(3, false), RINGTONE_DELETE(3, true),
    SOUND(4, false), BACKUP_RESTORE(4, true);

    companion object {
        val DEFAULTS: Set<Act> = entries.filter { it.onByDefault }.toSet()

        /** Mục 3 (bản 1.3.1): máy cài mới tích sẵn thêm Tạm tắt chuông và Âm lượng, loa. Máy đang dùng giữ danh sách đã có. */
        val NEW_DEVICE: Set<Act> = DEFAULTS + PAUSE + SOUND

        fun parse(keys: Collection<String>): Set<Act> = keys.mapNotNull { k -> entries.firstOrNull { it.name == k } }.toSet()
    }
}

/** Quyết định một việc có phải hỏi trước không. */
object Lock {
    enum class Ask { NONE, PASSWORD }

    /**
     * Bản cũ không có danh sách; lần đầu lên bản mới thì chọn sẵn như sau.
     * Máy đã bật "Sửa nhanh" ở bản cũ (bỏ qua mọi lần hỏi mật khẩu) thì giữ đúng như thế: không việc nào cần mật khẩu.
     */
    fun initial(oldQuickEdit: Boolean, fresh: Boolean = false): Set<Act> = when {
        oldQuickEdit -> emptySet()
        fresh -> Act.NEW_DEVICE
        else -> Act.DEFAULTS
    }

    /**
     * Việc nào trong [acts] được tích thì phải hỏi. Tắt "Bật Mật khẩu" thì việc nào cũng làm luôn, không hỏi gì.
     * [unlocked]: đang trong phiên đã mở khóa ([Session]) của đúng chỗ làm việc này thì không hỏi lại.
     */
    fun ask(locked: Set<Act>, acts: Collection<Act>, askPassword: Boolean, unlocked: Boolean): Ask = when {
        acts.none { it in locked } -> Ask.NONE
        !askPassword -> Ask.NONE
        unlocked -> Ask.NONE
        else -> Ask.PASSWORD
    }

    /** Sửa chương trình: hỏi khi chương trình bật Bảo vệ bằng mật khẩu, trừ khi tắt "Bật Mật khẩu" hoặc đang trong phiên đã mở khóa. */
    fun askProgram(protect: Boolean, askPassword: Boolean, unlocked: Boolean): Ask =
        if (protect && askPassword && !unlocked) Ask.PASSWORD else Ask.NONE

    /**
     * Lên bản 1.2: Bảo vệ bằng mật khẩu lấy đúng như 2 quyền cũ. [names]: danh sách tên quyền đã lưu
     * (null: chưa lưu lần nào, theo [initial]). Trả về (khóa thiền, chương trình thường).
     */
    fun oldProgramLocks(names: Collection<String>?, oldQuickEdit: Boolean): Pair<Boolean, Boolean> =
        if (names == null) !oldQuickEdit to false else ("COURSE_PROGRAM" in names) to ("PROGRAM_EDIT" in names)
}

/**
 * Mật khẩu theo phiên (bản 1.3.1, mục 1; thay "Nhớ mật khẩu 10 phút"). Nhập đúng mật khẩu khi đang ở trong một chương trình
 * (hoặc ở màn Hôm nay) thì các lần sửa sau trong chương trình đó (hoặc sửa chuông hôm nay) không hỏi lại, cho tới khi rời
 * chỗ đó, qua ngày mới (Hôm nay) hoặc app ra nền. Chỉ giữ trong bộ nhớ khi app đang chạy.
 * Việc hỏi mỗi lần (xóa chương trình, việc với khóa thiền, Chế độ mặc định, sao lưu, Cập nhật vào lịch gốc, Tạm tắt, nhạc,
 * loa…) không dùng phiên.
 */
object Session {
    /** Chỗ làm việc: trong chương trình [id], hoặc màn Hôm nay của ngày [id] (epochDay). */
    data class Scope(val today: Boolean, val id: Long) {
        companion object {
            fun program(id: Long) = Scope(false, id)
            fun today(epochDay: Long) = Scope(true, epochDay)
        }
    }

    /** Chỗ người dùng đang ở (MainActivity đặt theo màn đang mở); null là ngoài mọi chương trình và ngoài Hôm nay. */
    @Volatile var current: Scope? = null
        private set

    /** Phiên đã mở khóa; null là chưa. */
    @Volatile var unlocked: Scope? = null
        private set

    /** Đổi chỗ đang ở: rời chỗ của phiên thì khóa lại. */
    fun at(s: Scope?) {
        current = s
        if (unlocked != null && unlocked != s) unlocked = null
    }

    /** Việc ở chỗ [s] không cần hỏi lại (đang ở đó và đã mở khóa). */
    fun open(s: Scope?): Boolean = s != null && unlocked == s && current == s

    /** Vừa nhập đúng mật khẩu cho việc ở chỗ [s]: mở phiên nếu đang ở đúng chỗ đó (menu từ danh sách thì không). */
    fun unlockedAt(s: Scope?) { if (s != null && current == s) unlocked = s }

    /** Dòng chữ trong hộp mật khẩu cho việc ở chỗ [s]; null khi việc này hỏi mỗi lần. */
    fun note(s: Scope?): String? = when {
        s == null || current != s -> null
        s.today -> vn.chuongthien.app.tr("Không hỏi lại khi sửa chuông hôm nay, cho tới khi rời màn Hôm nay hoặc tắt màn hình.",
            "Not asked again for today's bells until you leave Today or the screen turns off.")
        else -> vn.chuongthien.app.tr("Không hỏi lại cho tới khi rời chương trình này hoặc tắt màn hình.",
            "Not asked again until you leave this program or the screen turns off.")
    }

    /** App ra nền (tắt màn hình, bấm Home, chuyển app, màn chuông kêu che app): khóa lại. */
    fun lock() { unlocked = null; Pin.open.value = false }
}
