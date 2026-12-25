package vn.chuongthien.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.data.CourseOpt
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.tr

/**
 * Hai lựa chọn nhanh của khóa (bản 1.6b, mục E, Mẫu 16.3, 16.4): giờ thiền chung chiều Ngày 1 và Doha buổi sáng.
 * [today]: đang ở Ngày 1. [dohaPassed]: hôm nay đã qua giờ Doha.
 */
@Composable
fun CourseOptBlock(s: CourseOpt.State, early: Boolean?, doha: Boolean?, today: Boolean, dohaPassed: Boolean, onEarly: (Boolean) -> Unit, onDoha: (Boolean) -> Unit) {
    SheetGroup {
        val sit = s.sit
        if (early != null && sit != null) Pick(
            if (today) tr("Thiền chung chiều nay", "Group sitting this afternoon") else tr("Thiền chung chiều Ngày 1", "Group sitting, afternoon of Day 1"), null,
            listOf(CourseOpt.timeText(sit.usual), CourseOpt.timeText(sit.other)), if (early) 1 else 0,
        ) { if ((it == 1) != early) onEarly(it == 1) }
        if (early != null && doha != null) HorizontalDivider(color = pal.line)
        if (doha != null) Pick(dohaName(), dohaSub(s, dohaPassed), listOf(tr("Có", "Yes"), tr("Không", "No")), if (doha) 0 else 1) { if ((it == 0) != doha) onDoha(it == 0) }
    }
}

fun dohaName() = tr("Bật Doha buổi sáng", "Morning Doha")

fun dohaSub(s: CourseOpt.State, passed: Boolean): String =
    (if (passed) tr("Từ sáng mai, lúc %s", "From tomorrow morning, at %s") else tr("Mỗi sáng lúc %s", "Every morning at %s")).format(Courses.hhmm(s.dohaAt))

@Composable
private fun Pick(title: String, sub: String?, options: List<String>, sel: Int, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column {
            Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (sub != null) Muted(sub, size = 12)
        }
        Segmented(options, sel, onPick)
    }
}
