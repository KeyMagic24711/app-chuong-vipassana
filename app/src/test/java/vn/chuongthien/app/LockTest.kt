package vn.chuongthien.app

import org.junit.Assert.*
import org.junit.Test
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Lock
import vn.chuongthien.app.data.Lock.Ask

/** Quản trị › Thao tác cần mật khẩu: việc nào phải hỏi, hỏi gì. */
class LockTest {
    @Test fun uncheckedNeverAsks() {
        assertEquals(Ask.NONE, Lock.ask(emptySet(), listOf(Act.COURSE_STOP), askPassword = true, unlocked = false))
        assertEquals(Ask.NONE, Lock.ask(setOf(Act.COURSE_DELETE), listOf(Act.COURSE_STOP), askPassword = true, unlocked = false))
    }

    @Test fun checkedAsksPasswordUnlessJustUnlocked() {
        assertEquals(Ask.PASSWORD, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.COURSE_STOP), askPassword = true, unlocked = false))
        assertEquals(Ask.NONE, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.COURSE_STOP), askPassword = true, unlocked = true))
    }

    @Test fun passwordOffKeepsTicksButOnlyAsksConfirmWord() {
        assertEquals(Ask.CONFIRM_WORD, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.COURSE_STOP), askPassword = false, unlocked = false))
        assertEquals(Ask.CONFIRM_WORD, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.COURSE_STOP), askPassword = false, unlocked = true))
        assertEquals(Ask.NONE, Lock.ask(setOf(Act.COURSE_STOP), listOf(Act.PAUSE), askPassword = false, unlocked = false))
    }

    @Test fun anyCheckedInGroupAsks() {
        assertEquals(Ask.PASSWORD, Lock.ask(setOf(Act.COURSE_PROGRAM), listOf(Act.TODAY_BELLS, Act.COURSE_PROGRAM), askPassword = true, unlocked = false))
    }

    @Test fun safeDefaults() {
        val on = Act.DEFAULTS
        listOf(Act.COURSE_STOP, Act.COURSE_DELETE, Act.COURSE_DAY, Act.COURSE_SCHEDULE, Act.COURSE_PROGRAM, Act.PROGRAM_DELETE,
            Act.RINGTONE_DELETE, Act.BACKUP_RESTORE, Act.DEFAULT_MODE, Act.TODAY_TO_SOURCE).forEach { assertTrue(it.name, it in on) }
        listOf(Act.TODAY_BELLS, Act.PROGRAM_EDIT, Act.RINGTONE_EDIT, Act.PAUSE, Act.SOUND).forEach { assertFalse(it.name, it in on) }
    }

    @Test fun migrationKeepsOldQuickEditMeaning() {
        // Bản cũ bật Sửa nhanh là bỏ qua mọi mật khẩu: lên bản mới giữ nguyên, không việc nào cần mật khẩu.
        assertEquals(emptySet<Act>(), Lock.initial(oldQuickEdit = true))
        assertEquals(Act.DEFAULTS, Lock.initial(oldQuickEdit = false))
    }

    @Test fun parseIgnoresUnknownKeys() {
        assertEquals(setOf(Act.PAUSE, Act.SOUND), Act.parse(listOf("PAUSE", "SOUND", "RUN_BELLS", "")))
    }

    @Test fun everyActHasAGroup() {
        Act.entries.forEach { assertTrue(it.group in 0..4) }
    }
}
