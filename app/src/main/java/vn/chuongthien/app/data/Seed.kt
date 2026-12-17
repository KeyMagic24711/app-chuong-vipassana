package vn.chuongthien.app.data

import androidx.sqlite.db.SupportSQLiteDatabase

/** Chương trình có sẵn "Khóa 10 ngày", lấy từ lịch Smart Alarm cũ (Lucas chốt 12/12/2026). */
object Seed {
    const val DEFAULT_ID = 1L
    /** Tên chương trình mặc định (anh đổi 16/12/2026; trước là [OLD_DEFAULT_NAME]). */
    const val DEFAULT_NAME = "Ngày không có khóa thiền"
    /** Tên cũ đến bản thử v1.2-thu3; CSDL 6 và file sao lưu cũ đổi sang [DEFAULT_NAME]. */
    const val OLD_DEFAULT_NAME = "Ngày thường"

    private class B(val time: String, val name: String, val bells: Int)

    const val K10_NAME = "Khóa 10 ngày"

    /** Tên cũ (dấu kiểu cũ) của chương trình có sẵn ở máy cài trước bản 1.3-thu5; vẫn dịch theo ngôn ngữ. */
    const val OLD_K10_NAME = "Khoá 10 ngày"
    private val K10_LABELS = listOf("Ngày đến", "", "", "", "Ngày Vipassana", "", "", "", "", "", "", "Ngày về")
    private val K10: List<List<B>> = listOf(
        listOf(B("05:00", "Dậy 5:00", 9), B("05:20", "Thiền chung 5:30", 9), B("07:00", "Ăn sáng 7:00", 3), B("11:30", "Ăn trưa 11:30", 3), B("17:30", "Ăn tối 17:30", 3), B("18:45", "Họp định hướng 19:00", 3), B("19:45", "Lên thiền đường 20:00", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("13:40", "Thiền 14:00", 1), B("13:50", "Thiền chung Vipassana 14:00", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("09:05", "Thiền 9:00", 3), B("11:00", "Ăn trưa 11:00", 3), B("12:50", "Thiền 13:00", 9), B("14:15", "Thiền 14:30", 1), B("14:20", "Thiền chung 14:30", 3), B("15:55", "Thiền 15:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3), B("21:00", "Thiền ngắn cuối ngày 20:15", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3), B("07:50", "Thiền chung 8:00", 9), B("11:00", "Ăn trưa 11:00", 3), B("14:20", "Thiền chung 14:30", 3), B("17:00", "Ăn tối 17:00", 3), B("17:50", "Thiền chung 18:00", 6), B("19:05", "Pháp thoại 19:00", 3)),
        listOf(B("04:00", "Dậy 4:00", 9), B("04:20", "Thiền 4:30", 9), B("06:30", "Ăn sáng 6:30", 3)),
    )

    /** Chế độ mặc định khi mới cài app (Lucas chốt 13/12/2026): 7 chuông ngày không có khóa thiền. */
    const val NO_COURSE_NAME = DEFAULT_NAME
    private val NO_COURSE = listOf(
        B("05:00", "Dậy 5:00", 9), B("05:20", "Thiền chung 5:30", 9), B("07:00", "Ăn sáng 7:00", 3),
        B("11:30", "Ăn trưa 11:30", 3), B("13:20", "Thiền chung 13:30", 3), B("17:30", "Ăn tối 17:30", 3),
        B("18:50", "Thiền chung 19:00", 3),
    )

    fun noCourseDay(db: SupportSQLiteDatabase, now: Long) {
        db.execSQL(
            "INSERT INTO program(id, name, isCourse, dayCount, dayLabels, createdAt) VALUES(?, ?, 0, 1, '', ?)",
            arrayOf<Any>(DEFAULT_ID, NO_COURSE_NAME, now)
        )
        NO_COURSE.forEach { b ->
            val (h, m) = b.time.split(":").map { it.toInt() }
            db.execSQL(
                "INSERT INTO bell(hour, minute, name, ringtoneId, enabled, programId, day) " +
                    "VALUES(?, ?, ?, COALESCE((SELECT id FROM ringtone WHERE uri = ?), 0), 1, ?, 0)",
                arrayOf<Any>(h, m, b.name, "raw:bell_" + b.bells, DEFAULT_ID)
            )
        }
    }

    fun defaultProgram(db: SupportSQLiteDatabase, now: Long) {
        db.execSQL(
            "INSERT INTO program(id, name, isCourse, dayCount, dayLabels, createdAt) VALUES(?, ?, 0, 1, '', ?)",
            arrayOf<Any>(DEFAULT_ID, DEFAULT_NAME, now)
        )
    }

    /** Thêm "Khóa 10 ngày"; nhạc lấy theo bốn nhạc có sẵn (1, 3, 6, 9 tiếng chuông). */
    fun course10(db: SupportSQLiteDatabase, now: Long) {
        db.execSQL(
            "INSERT INTO program(name, isCourse, dayCount, dayLabels, createdAt) VALUES(?, 1, ?, ?, ?)",
            arrayOf<Any>(K10_NAME, K10.size, Program.joinLabels(K10_LABELS), now + 1)
        )
        K10.forEachIndexed { day, bells ->
            bells.forEach { b ->
                val (h, m) = b.time.split(":").map { it.toInt() }
                db.execSQL(
                    "INSERT INTO bell(hour, minute, name, ringtoneId, enabled, programId, day) " +
                        "VALUES(?, ?, ?, COALESCE((SELECT id FROM ringtone WHERE uri = ?), 0), 1, " +
                        "(SELECT MAX(id) FROM program), ?)",
                    arrayOf<Any>(h, m, b.name, "raw:bell_" + b.bells, day)
                )
            }
        }
    }
}
