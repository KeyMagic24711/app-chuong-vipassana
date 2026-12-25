package vn.chuongthien.app.data

import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr

/**
 * Bản 1.6b (mục C, D): dịch hai chiều tên mẫu khóa, nhãn ngày và tên chuông có sẵn.
 * Lưu trong cơ sở dữ liệu bằng tiếng Việt chuẩn; hiện ra theo ngôn ngữ đang chọn.
 * Khi sửa ở tiếng Anh, nếu chuỗi khớp tên tiếng Anh có sẵn thì quy ngược về tiếng Việt để đổi ngôn ngữ vẫn đúng.
 */
object Names {
    /** Tên mẫu khóa có sẵn: tiếng Việt → tiếng Anh. */
    val PROGRAMS: Map<String, String> = linkedMapOf(
        Seed.DEFAULT_NAME to "Between courses",
        Seed.K10_NAME to "10-day course",
        Seed.OLD_K10_NAME to "10-day course",
        "Khóa 3 ngày" to "3-day course",
        "Khóa 3 ngày tự tu" to "3-day self-course",
        "Khóa 1 ngày" to "1-day course",
        "Khóa Satipatthana" to "Satipatthana course",
        "Khóa thiền trẻ em 1 ngày" to "1-day children's course",
        "Nhạc thiền chung" to "Group sitting audio",
        "Nhạc thiền đường" to "Meditation hall audio",
    )

    private val PROGRAMS_TO_VI: Map<String, String> = linkedMapOf<String, String>().apply {
        // Ưu tiên tên mới chuẩn khi quy ngược ("10-day course" → "Khóa 10 ngày", không về "Khoá 10 ngày").
        PROGRAMS.forEach { (vi, en) -> if (vi != Seed.OLD_K10_NAME) putIfAbsent(en, vi) }
    }

    /** Nhãn ngày có sẵn: tiếng Việt → tiếng Anh. Bản 1.6b (mục D): "Ngày về" là "Last day". */
    val DAY_LABELS: Map<String, String> = linkedMapOf(
        "Chuẩn bị" to "Preparation",
        "Ngày đến" to "Arrival day",
        "Ngày về" to "Last day",
        "Metta, ngày về" to "Metta, last day",
        "Metta" to "Metta",
        "Vipassana" to "Vipassana",
        "Ngày Vipassana" to "Vipassana day",
    )

    private val DAY_LABELS_TO_VI: Map<String, String> = linkedMapOf<String, String>().apply {
        DAY_LABELS.forEach { (vi, en) -> putIfAbsent(en, vi) }
        put("Departure day", "Ngày về")
    }

    /** Tên gốc của chuông có sẵn (chưa tính giờ đứng cuối): tiếng Việt → tiếng Anh. */
    val BELL_BASES: Map<String, String> = linkedMapOf(
        "Dậy" to "Wake up",
        "Hướng dẫn Vipassana" to "Vipassana instructions",
        "Họp cuối khóa" to "Closing meeting",
        "Họp đầu khóa" to "Opening meeting",
        "Họp định hướng" to "Orientation talk",
        "Khai khóa, Anapana" to "Opening, Anapana",
        "Lên thiền đường" to "Go to the meditation hall",
        "Metta" to "Metta",
        "Pháp thoại" to "Discourse",
        "Pháp thoại và Metta" to "Discourse and Metta",
        "Sắp thiền chung" to "Group sitting soon",
        "Thiền" to "Meditation",
        "Thiền chung" to "Group sitting",
        "Thiền chung sáng" to "Morning group sitting",
        "Thiền ngắn cuối ngày" to "Short evening sitting",
        "Thiền theo hướng dẫn" to "Meditation as instructed",
        "Tiết 2" to "Session 2",
        "Tiết 3" to "Session 3",
        "Tiết 4" to "Session 4",
        "Tiết cuối và Metta" to "Last session and Metta",
        "Vipassana" to "Vipassana",
        "Xem phim" to "Film",
        "Ôn tập" to "Review",
        "Ăn sáng" to "Breakfast",
        "Ăn trưa" to "Lunch",
        "Ăn tối" to "Evening meal",
    )

    private val BELL_BASES_TO_VI: Map<String, String> = linkedMapOf<String, String>().apply {
        BELL_BASES.forEach { (vi, en) -> putIfAbsent(en, vi) }
    }

    private val COPY_NUM = Regex(" \\((\\d+)\\)$")
    private val TIME_SUFFIX = Regex("\\s+(\\d{1,2}:\\d{2})$")

    /** Tách đuôi " (2)" hoặc " (bản sao)" / " (copy)" ở cuối tên mẫu khóa. */
    private fun splitProgramSuffix(s: String): Pair<String, String> {
        val m = COPY_NUM.find(s)
        if (m != null) return s.substring(0, m.range.first) to m.value
        if (s.endsWith(" (bản sao)")) return s.removeSuffix(" (bản sao)") to " (bản sao)"
        if (s.endsWith(" (copy)")) return s.removeSuffix(" (copy)") to " (copy)"
        return s to ""
    }

    /** Tên mẫu khóa hiện cho người dùng theo ngôn ngữ đang chọn (giữ đuôi " (2)", đổi " (bản sao)"/" (copy)"). */
    fun program(name: String): String {
        val (base, suffix) = splitProgramSuffix(name)
        val en = PROGRAMS[base]
        val shownBase = if (en != null) tr(base, en) else base
        val shownSuffix = when (suffix) {
            " (bản sao)", " (copy)" -> tr(" (bản sao)", " (copy)")
            else -> suffix
        }
        return shownBase + shownSuffix
    }

    /** Quy ngược tên mẫu khóa nhập ở tiếng Anh về tiếng Việt chuẩn nếu khớp danh sách có sẵn. */
    fun programToVi(input: String): String {
        val trimmed = input.trim()
        val (base, suffix) = splitProgramSuffix(trimmed)
        val vi = PROGRAMS_TO_VI[base]
        val viSuffix = if (suffix == " (copy)") " (bản sao)" else suffix
        return if (vi != null) vi + viSuffix else if (suffix == " (copy)" && PROGRAMS.containsKey(base)) base + viSuffix else trimmed
    }

    /** Nhãn ngày hiện cho người dùng theo ngôn ngữ đang chọn. */
    fun dayLabel(label: String): String {
        val en = DAY_LABELS[label] ?: return label
        return tr(label, en)
    }

    /** Quy ngược nhãn ngày nhập ở tiếng Anh về tiếng Việt chuẩn nếu khớp danh sách có sẵn. */
    fun dayLabelToVi(input: String): String {
        val trimmed = input.trim()
        return DAY_LABELS_TO_VI[trimmed] ?: trimmed
    }

    /** Tách phần tên gốc và đuôi giờ cuối (vd "Ăn sáng 6:30" → "Ăn sáng" và " 6:30"). */
    fun splitBellTime(name: String): Pair<String, String> {
        val m = TIME_SUFFIX.find(name) ?: return name to ""
        return name.substring(0, m.range.first) to m.value
    }

    /** Phần tên chuông không kèm giờ đứng cuối (vd "Thiền ngắn cuối ngày 20:27" → "Thiền ngắn cuối ngày"). */
    fun stripTime(name: String): String = splitBellTime(name).first

    /** Tên chuông hiện cho người dùng theo ngôn ngữ đang chọn (giữ nguyên giờ đứng cuối). */
    fun bell(name: String): String {
        if (name.isEmpty()) return name
        val (base, suffix) = splitBellTime(name)
        val en = BELL_BASES[base] ?: return name
        return tr(base, en) + suffix
    }

    /** Quy ngược tên chuông nhập ở tiếng Anh về tiếng Việt chuẩn nếu khớp danh sách có sẵn (giữ nguyên giờ đứng cuối). */
    fun bellToVi(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return trimmed
        val (base, suffix) = splitBellTime(trimmed)
        val vi = BELL_BASES_TO_VI[base] ?: return trimmed
        return vi + suffix
    }

    /** Chuỗi lịch sử song ngữ: bỏ định dạng cũ nếu đã ghép hai thứ tiếng, còn tên chuông tiếng Việt thì dịch theo ngôn ngữ. */
    fun historyBell(raw: String): String = vn.chuongthien.app.Hours.text(bell(vn.chuongthien.app.shown(raw)))
}
