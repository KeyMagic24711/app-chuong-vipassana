package vn.chuongthien.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr

/**
 * Quản trị (ẩn, chạm 7 lần dòng Phiên bản): xem và đặt mật khẩu, công tắc Hỏi mật khẩu quản trị và Sửa nhanh.
 * Bật Sửa nhanh thì app không hỏi mật khẩu nữa, nên công tắc Hỏi mật khẩu chuyển xám.
 */
@Composable
fun AdminScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf<String?>(null) }
    var show by remember { mutableStateOf(false) }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var ask by remember { mutableStateOf(prefs.askPassword) }
    var quick by remember { mutableStateOf(prefs.quickEdit) }
    var showPause by remember { mutableStateOf(prefs.showPause) }
    var pauseNote by remember { mutableStateOf<String?>(null) }
    var extAlarm by remember { mutableStateOf(prefs.externalAlarm) }
    val wakeSteps = listOf(0, 500, 1000, 2000)
    var wake by remember { mutableIntStateOf(prefs.btWakeMs) }
    LaunchedEffect(Unit) { current = withContext(Dispatchers.Default) { Admin.current(ctx) } }

    // Như mockup: nền trắng, khung be cho lời dẫn, các ô nhập viền nhạt, công tắc là dòng kẻ ngang (giải thích nằm sau nút ?).
    PageScaffold(tr("Quản trị", "Admin"), onBack, bg = pal.bg) {
        SoftCard {
            Text(tr("Lối vào ngầm: chạm 7 lần dòng Phiên bản ở cuối Cài đặt. Không hiện câu báo nào khi chạm, không cần mật khẩu.",
                "Hidden entry: tap the version line at the bottom of Settings 7 times. No hint is shown and no password is needed."),
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp), color = pal.ink2, fontSize = 13.sp)
        }
        SectionLabel(tr("Mật khẩu quản trị hiện tại", "Current admin password"))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, pal.line2, RoundedCornerShape(12.dp))) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        current == null -> tr("Chưa đặt mật khẩu", "No password set")
                        show -> current!!
                        else -> "•".repeat(current!!.length.coerceIn(4, 12))
                    },
                    Modifier.weight(1f), color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                )
                if (current != null) SmallPill(if (show) tr("Ẩn", "Hide") else tr("Hiện", "Show"), { show = !show }, bg = pal.chip, fg = pal.accent)
            }
        }
        Muted(tr("Bấm Hiện để xem mật khẩu đang dùng, phòng khi quên.", "Tap Show to see the password in use, in case it is forgotten."), size = 12)
        FieldLabel(tr("Mật khẩu mới", "New password"))
        PwField(new1, { new1 = it; msg = null }, null)
        FieldLabel(tr("Nhập lại mật khẩu mới", "Repeat new password"))
        PwField(new2, { new2 = it; msg = null }, null)
        msg?.let { (t, ok) -> Text(t, color = if (ok) pal.ok else pal.danger, fontSize = 14.sp) }
        PrimaryButton(tr("Lưu mật khẩu mới", "Save new password"), {
            when {
                new1.length < 4 -> msg = tr("Mật khẩu mới cần ít nhất 4 ký tự", "At least 4 characters") to false
                new1 != new2 -> msg = tr("Hai lần nhập không giống nhau", "The two entries differ") to false
                else -> scope.launch {
                    withContext(Dispatchers.Default) { Admin.set(ctx, new1) }
                    current = new1; new1 = ""; new2 = ""
                    msg = tr("Đã lưu mật khẩu mới.", "New password saved.") to true
                }
            }
        }, enabled = new1.isNotEmpty())
        // Theo duyệt của anh Việt: công tắc Hỏi mật khẩu quản trị đứng riêng một mục, tách khỏi các công tắc khác.
        SectionLabel(tr("Hỏi mật khẩu", "Password prompt"))
        Column {
            SwitchLine(
                tr("Hỏi mật khẩu quản trị", "Ask for the admin password"),
                sub = if (quick) tr("Không dùng được khi bật Sửa nhanh, vì Sửa nhanh đã bỏ qua việc hỏi mật khẩu. Tắt Sửa nhanh để chỉnh lại.",
                    "Unavailable while Quick edit is on, because Quick edit already skips the password.")
                else null,
                help = tr("Tắt thì các việc cần mật khẩu chỉ cần gõ chữ XAC NHAN để xác nhận lần 2.",
                    "When off, actions that need the password only ask to type XAC NHAN."),
                checked = ask && !quick, enabled = !quick, onChange = { ask = it; prefs.askPassword = it },
            )
        }
        SectionLabel(tr("Công tắc", "Switches"))
        Column {
            SwitchLine(
                tr("Sửa nhanh khi khóa đang chạy", "Quick edit during a course"),
                help = tr("Bật: thêm, sửa, xóa chuông ở màn Hôm nay không cần mật khẩu, không xác nhận lần 2 và không hỏi lưu vào chương trình gốc. Thay đổi chỉ áp dụng cho khóa đang chạy, chương trình gốc giữ nguyên.",
                    "On: add, edit or delete bells from Today without the password or a second confirmation. Changes apply to the running course only; the original program stays the same."),
                checked = quick, onChange = { quick = it; prefs.quickEdit = it },
            )
            SwitchLine(
                tr("Hiện tính năng Tạm tắt chuông", "Show the Pause bells feature"),
                help = tr("Tắt (mặc định): mục Tạm tắt chuông ẩn khỏi menu. Nếu đang tạm tắt mà tắt công tắc này thì chuông kêu lại ngay.",
                    "Off (default): Pause bells is hidden from the menu. Turning this off while bells are paused resumes them at once."),
                checked = showPause,
                onChange = { on ->
                    showPause = on
                    pauseNote = null
                    if (on) prefs.showPause = true
                    else if (prefs.hidePause()) {
                        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.EDITED)
                        pauseNote = tr("Đã hết tạm tắt: chuông kêu lại bình thường từ bây giờ.", "Pause ended: bells ring normally again from now.")
                    }
                },
            )
        }
        pauseNote?.let { InfoCard(it, icon = Ico.Bell) }

        SectionLabel(tr("Kênh phát cho tai nghe và loa Bluetooth", "Channel for headphones & Bluetooth speakers"), help = tr("Áp dụng khi bật chỉ phát qua tai nghe/loa Bluetooth (Tắt loa ngoài ở Cài đặt › Loa và tai nghe). Mặc định: kênh nhạc (media), loa điện thoại im khi có tai nghe/loa Bluetooth. Kênh báo thức kêu được khi Không làm phiền nhưng một số máy kêu cả loa điện thoại. Hãy thử từng kênh với nút Phát thử rồi chọn. Loa điện thoại luôn dùng kênh báo thức.",
                "Applies when playing only through headphones/Bluetooth is on (Mute phone speaker in Settings › Speakers and headphones). Default: media channel; the phone speaker stays silent while headphones/Bluetooth are connected. The alarm channel rings through Do Not Disturb, but some phones also play it on the phone speaker. Try each with Play test, then choose. The phone speaker always uses the alarm channel."))
        Segmented(listOf(tr("Kênh nhạc", "Media"), tr("Kênh báo thức", "Alarm")), if (extAlarm) 1 else 0) {
            extAlarm = it == 1; prefs.externalAlarm = extAlarm
        }

        SectionLabel(tr("Thời gian lặng đánh thức loa Bluetooth", "Bluetooth speaker wake-up silence"), help = tr("Trước khi kêu qua loa Bluetooth, app phát một đoạn im lặng để loa thức dậy, nhờ vậy không mất tiếng đầu chuông. Mặc định 1 giây; loa nào vẫn mất đầu chuông thì chọn 2 giây.",
                "Before ringing on a Bluetooth speaker the app plays a short silence to wake it, so the start of the bell is not lost. Default 1 s; choose 2 s if a speaker still cuts the start."))
        Segmented(listOf(tr("Tắt", "Off"), tr("0,5 giây", "0.5 s"), tr("1 giây", "1 s"), tr("2 giây", "2 s")), wakeSteps.indexOf(wake).coerceAtLeast(0)) {
            wake = wakeSteps[it]; prefs.btWakeMs = wake
        }

        SectionLabel(tr("Mật khẩu dùng khi", "The password is needed to"))
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(
                    tr("Dừng khóa đang chạy hoặc đổi sang khóa khác", "Stop the running course or switch to another"),
                    tr("Đổi ngày đang ở của khóa đang chạy", "Change the current day of the running course"),
                    tr("Sửa chương trình Khóa thiền", "Edit a course program"),
                    tr("Nhập file sao lưu đè lên dữ liệu hiện có", "Import a backup over the current data"),
            ).forEach { Text("•  $it", color = pal.ink2, fontSize = 14.sp) }
        }
    }
}

@Composable
private fun FieldLabel(t: String) = Text(t, Modifier.padding(start = 2.dp, top = 4.dp), color = pal.ink2, fontSize = 12.5.sp)

/** Dòng công tắc kiểu mockup: tiêu đề (kèm nút ? giải thích), dòng trạng thái ngắn nếu có, công tắc bên phải, kẻ ngang bên dưới. */
@Composable
private fun SwitchLine(title: String, sub: String? = null, help: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                HelpButton(title, help)
            }
            if (sub != null) Muted(sub, size = 12)
        }
        AppSwitch(checked, onChange, enabled = enabled)
    }
    HorizontalDivider(color = pal.line)
}
