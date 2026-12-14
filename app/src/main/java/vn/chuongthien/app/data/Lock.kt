package vn.chuongthien.app.data

/**
 * Các việc có thể đặt "cần mật khẩu quản trị" (Quản trị › Thao tác cần mật khẩu).
 * [group]: 0 Hôm nay, 1 Lịch khóa thiền, 2 Chương trình chuông, 3 Nhạc chuông, 4 Cài đặt và dữ liệu.
 * [onByDefault]: việc xóa, việc đổi khóa thiền và việc đổi lịch gốc được tích sẵn.
 */
enum class Act(val group: Int, val onByDefault: Boolean) {
    TODAY_BELLS(0, false), TODAY_TO_SOURCE(0, true), PAUSE(0, false),
    COURSE_SCHEDULE(1, true), COURSE_STOP(1, true), COURSE_DELETE(1, true), COURSE_DAY(1, true),
    DEFAULT_MODE(2, true), COURSE_PROGRAM(2, true), PROGRAM_EDIT(2, false), PROGRAM_DELETE(2, true),
    RINGTONE_EDIT(3, false), RINGTONE_DELETE(3, true),
    SOUND(4, false), BACKUP_RESTORE(4, true);

    companion object {
        val DEFAULTS: Set<Act> = entries.filter { it.onByDefault }.toSet()

        /** Sửa chương trình: chương trình Khóa thiền và chương trình thường là hai mục riêng. */
        fun editProgram(isCourse: Boolean) = if (isCourse) COURSE_PROGRAM else PROGRAM_EDIT

        fun parse(keys: Collection<String>): Set<Act> = keys.mapNotNull { k -> entries.firstOrNull { it.name == k } }.toSet()
    }
}

/** Quyết định một việc có phải hỏi trước không. */
object Lock {
    enum class Ask { NONE, PASSWORD, CONFIRM_WORD }

    /**
     * Bản cũ không có danh sách; lần đầu lên bản mới thì chọn sẵn như sau.
     * Máy đã bật "Sửa nhanh" ở bản cũ (bỏ qua mọi lần hỏi mật khẩu) thì giữ đúng như thế: không việc nào cần mật khẩu.
     */
    fun initial(oldQuickEdit: Boolean): Set<Act> = if (oldQuickEdit) emptySet() else Act.DEFAULTS

    /**
     * Việc nào trong [acts] được tích thì phải hỏi. Tắt "Hỏi mật khẩu quản trị" thì chỉ gõ chữ XAC NHAN.
     * Vừa nhập đúng mật khẩu (trong 10 phút, [unlocked]) thì không hỏi lại.
     */
    fun ask(locked: Set<Act>, acts: Collection<Act>, askPassword: Boolean, unlocked: Boolean): Ask = when {
        acts.none { it in locked } -> Ask.NONE
        !askPassword -> Ask.CONFIRM_WORD
        unlocked -> Ask.NONE
        else -> Ask.PASSWORD
    }
}
