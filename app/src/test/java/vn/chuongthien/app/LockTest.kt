package vn.chuongthien.app

import org.junit.Assert.*
import org.junit.Test
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Lock
import vn.chuongthien.app.data.Lock.Ask

/** Quản trị › Danh sách thao tác cần mật khẩu: việc nào phải hỏi, hỏi gì. */
class LockTest {
    @Test fun uncheckedNeverAsks() {
        assertEquals(Ask.NONE, Lock.ask(emptySet(), listOf(Act.COURSE_STOP), askPassword = true, unlocked = false))
        assertEquals(Ask.NONE, Lock.ask(setOf(Act.COURSE_DELETE), listOf(Act.COURSE_STOP), askPassword = true, unlocked = false))
    }

    @Test fun checkedAsksPasswordUnlessJustUnlocked() {
        assertEquals(Ask.PASSWORD, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.COURSE_STOP), askPassword = true, unlocked = false))
        assertEquals(Ask.NONE, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.COURSE_STOP), askPassword = true, unlocked = true))
    }

    @Test fun passwordOffKeepsTicksButNeverAsks() {
        assertEquals(Ask.NONE, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.COURSE_STOP), askPassword = false, unlocked = false))
        assertEquals(Ask.NONE, Lock.ask(Act.entries.toSet(), Act.entries, askPassword = false, unlocked = false))
    }

    @Test fun anyCheckedInGroupAsks() {
        assertEquals(Ask.PASSWORD, Lock.ask(setOf(Act.COURSE_DAY), listOf(Act.TODAY_BELLS, Act.COURSE_DAY), askPassword = true, unlocked = false))
    }

    @Test fun safeDefaults() {
        val on = Act.DEFAULTS
        listOf(Act.COURSE_STOP, Act.COURSE_DELETE, Act.COURSE_DAY, Act.COURSE_SCHEDULE, Act.PROGRAM_DELETE,
            Act.RINGTONE_DELETE, Act.BACKUP_RESTORE, Act.DEFAULT_MODE, Act.TODAY_TO_SOURCE).forEach { assertTrue(it.name, it in on) }
        listOf(Act.TODAY_BELLS, Act.RINGTONE_EDIT, Act.PAUSE, Act.SOUND).forEach { assertFalse(it.name, it in on) }
    }

    @Test fun migrationKeepsOldQuickEditMeaning() {
        // Bản cũ bật Sửa nhanh là bỏ qua mọi mật khẩu: lên bản mới giữ nguyên, không việc nào cần mật khẩu.
        assertEquals(emptySet<Act>(), Lock.initial(oldQuickEdit = true))
        assertEquals(Act.DEFAULTS, Lock.initial(oldQuickEdit = false))
    }

    /** Bản 1.2 (Q6): còn 13 thao tác; 2 quyền Sửa chương trình thay bằng Bảo vệ bằng mật khẩu của từng chương trình. */
    @Test fun thirteenActsAndProtectAsks() {
        assertEquals(13, Act.entries.size)
        assertEquals(Ask.PASSWORD, Lock.askProgram(protect = true, askPassword = true, unlocked = false))
        assertEquals(Ask.NONE, Lock.askProgram(protect = false, askPassword = true, unlocked = false))
        assertEquals(Ask.NONE, Lock.askProgram(protect = true, askPassword = false, unlocked = false))
        assertEquals(Ask.NONE, Lock.askProgram(protect = true, askPassword = true, unlocked = true))
        // Tên quyền cũ còn lưu trong máy được bỏ qua.
        assertEquals(setOf(Act.PAUSE), Act.parse(listOf("PAUSE", "PROGRAM_EDIT", "COURSE_PROGRAM")))
    }

    /** Lên 1.2, Bảo vệ lấy đúng như 2 quyền cũ: (khóa thiền, chương trình thường). */
    @Test fun oldProgramLocksMapToProtect() {
        assertEquals(true to false, Lock.oldProgramLocks(null, oldQuickEdit = false))
        assertEquals(false to false, Lock.oldProgramLocks(null, oldQuickEdit = true))
        assertEquals(false to true, Lock.oldProgramLocks(listOf("PROGRAM_EDIT", "PAUSE"), oldQuickEdit = false))
        assertEquals(true to true, Lock.oldProgramLocks(listOf("COURSE_PROGRAM", "PROGRAM_EDIT"), oldQuickEdit = false))
    }

    @Test fun parseIgnoresUnknownKeys() {
        assertEquals(setOf(Act.PAUSE, Act.SOUND), Act.parse(listOf("PAUSE", "SOUND", "RUN_BELLS", "")))
    }

    @Test fun everyActHasAGroup() {
        Act.entries.forEach { assertTrue(it.group in 0..4) }
    }
}
