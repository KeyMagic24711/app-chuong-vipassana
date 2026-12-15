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
    fun initial(oldQuickEdit: Boolean): Set<Act> = if (oldQuickEdit) emptySet() else Act.DEFAULTS

    /**
     * Việc nào trong [acts] được tích thì phải hỏi. Tắt "Bật Mật khẩu" thì việc nào cũng làm luôn, không hỏi gì.
     * Vừa nhập đúng mật khẩu (trong 10 phút, [unlocked]) thì không hỏi lại.
     */
    fun ask(locked: Set<Act>, acts: Collection<Act>, askPassword: Boolean, unlocked: Boolean): Ask = when {
        acts.none { it in locked } -> Ask.NONE
        !askPassword -> Ask.NONE
        unlocked -> Ask.NONE
        else -> Ask.PASSWORD
    }

    /** Sửa chương trình: hỏi khi chương trình bật Bảo vệ bằng mật khẩu, trừ khi tắt "Bật Mật khẩu" hoặc vừa mở khóa. */
    fun askProgram(protect: Boolean, askPassword: Boolean, unlocked: Boolean): Ask =
        if (protect && askPassword && !unlocked) Ask.PASSWORD else Ask.NONE

    /**
     * Lên bản 1.2: Bảo vệ bằng mật khẩu lấy đúng như 2 quyền cũ. [names]: danh sách tên quyền đã lưu
     * (null: chưa lưu lần nào, theo [initial]). Trả về (khóa thiền, chương trình thường).
     */
    fun oldProgramLocks(names: Collection<String>?, oldQuickEdit: Boolean): Pair<Boolean, Boolean> =
        if (names == null) !oldQuickEdit to false else ("COURSE_PROGRAM" in names) to ("PROGRAM_EDIT" in names)
}
