package vn.chuongthien.app.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import vn.chuongthien.app.data.Act
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import vn.chuongthien.app.data.Backup
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr

/**
 * Quản trị (ẩn, chạm 10 lần dòng Phiên bản): xem và đặt mật khẩu, khối Mật khẩu (Hỏi mật khẩu, Việc cần mật khẩu), Công tắc, Sao lưu (mockup M1 bản 1.2).
 * Lối chạm 10 lần mở thẳng, không bao giờ hỏi mật khẩu (dù Hỏi mật khẩu bật hay tắt, dù danh sách tích thế nào).
 * Mục "Việc cần mật khẩu" chọn việc nào phải hỏi; mặc định thu gọn thành một dòng, chạm để mở ra.
 */
@Composable
fun AdminScreen(onBack: () -> Unit, onOpenBackups: () -> Unit = {}) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf<String?>(null) }
    var show by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    var ask by remember { mutableStateOf(prefs.askPassword) }
    var actsOpen by rememberSaveable { mutableStateOf(false) }
    var locked by remember { mutableStateOf(prefs.locked) }
    var showPause by remember { mutableStateOf(prefs.showPause) }
    var pauseNote by remember { mutableStateOf<String?>(null) }
    var extAlarm by remember { mutableStateOf(prefs.externalAlarm) }
    val wakeSteps = listOf(0, 500, 1000, 2000)
    var wake by remember { mutableIntStateOf(prefs.btWakeMs) }
    var backups by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { current = withContext(Dispatchers.Default) { Admin.current(ctx) } }
    LaunchedEffect(Unit) {
        backups = withContext(Dispatchers.IO) {
            if (prefs.backupTreeUri.isEmpty()) null
            else Backup.usageText(Backup.autoList(ctx)) + tr(" trong ", " in ") + Backup.folderLabel(ctx)
        }
    }
    val hasPw = remember(current, msg) { Admin.hasPassword(ctx) }
    val field = typed ?: current.orEmpty()
    val changed = field != current.orEmpty()

    // Bản 1.2 (mockup M1): mỗi nhóm là một khối nền be có tiêu đề; mọi thứ về mật khẩu gom vào khối Mật khẩu.
    PageScaffold(tr("Quản trị", "Admin"), onBack, bg = pal.bg) {
        InfoCard(tr("Lối vào: chạm 10 lần dòng Phiên bản ở cuối Cài đặt. Không hỏi mật khẩu.",
            "Entry: tap the version line at the bottom of Settings 10 times. No password is asked."), icon = Ico.Info)

        AdminBlock(Ico.Key, tr("Mật khẩu", "Password"), help = tr(
            "Ô này hiện sẵn mật khẩu đang dùng (ẩn bằng dấu chấm; bấm hình con mắt để xem, bấm lại để ẩn). Muốn đổi thì sửa thẳng trong ô: khi mật khẩu khác bản đang dùng và có ít nhất 4 ký tự, nút Lưu hiện ra; bấm Lưu để đổi. Thoát màn hình mà chưa bấm Lưu thì bỏ phần đã sửa. Không cần nhập lại hay nhập mật khẩu cũ vì Quản trị chỉ mở được bằng lối ngầm. " + forgotHelp(),
            "The field shows the password in use (hidden as dots; tap the eye to show it and again to hide it). To change it, edit the field directly: when the text differs from the password in use and has at least 4 characters, a Save button appears; tap Save to change it. Leaving the screen without Save discards the edit. No repeat entry or old password is needed because Admin can only be opened through the hidden door. " + forgotHelp())) {
            OutlinedTextField(
                value = field, onValueChange = { typed = it; msg = null }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(if (hasPw) tr("Đã đặt mật khẩu (gõ mật khẩu mới để đổi)", "Password is set (type a new one to change it)") else tr("Chưa đặt mật khẩu", "No password set")) },
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { show = !show }) {
                        Icon(if (show) Ico.EyeOff else Ico.Eye, if (show) tr("Ẩn mật khẩu", "Hide the password") else tr("Hiện mật khẩu", "Show the password"), tint = pal.ink3)
                    }
                },
            )
            Muted(tr("Sửa thẳng trong ô để đổi mật khẩu; nút Lưu hiện ra khi mật khẩu mới có từ 4 ký tự.",
                "Edit the field to change the password; Save appears when the new one has at least 4 characters."), size = 12)
            if (changed && field.length < 4) Text(tr("Mật khẩu cần ít nhất 4 ký tự", "At least 4 characters"), color = pal.danger, fontSize = 13.sp)
            msg?.let { Text(it, color = pal.ok, fontSize = 14.sp) }
            if (changed && field.length >= 4) PrimaryButton(tr("Lưu", "Save"), {
                scope.launch {
                    withContext(Dispatchers.Default) { Admin.set(ctx, field) }
                    current = field; typed = null
                    msg = tr("Đã lưu mật khẩu mới.", "New password saved.")
                }
            })
            SwitchLine(
                tr("Hỏi mật khẩu", "Ask for the password"),
                sub = tr("Tắt: mọi việc dưới đây làm luôn, không hỏi.", "Off: everything below runs without asking."),
                help = tr("Bật (mặc định): các việc được tích ở mục Việc cần mật khẩu phải nhập mật khẩu; nhập đúng một lần thì 10 phút sau không hỏi lại. Tắt: các việc đó làm luôn, không hỏi gì; danh sách tích vẫn giữ nguyên để bật lại là dùng ngay.",
                    "On (default): actions ticked under Actions that need the password ask for it; after one correct entry it is not asked again for 10 minutes. Off: those actions run at once without asking, and the ticks are kept for when you turn it back on."),
                checked = ask, onChange = { ask = it; prefs.askPassword = it },
            )
            ActsHeader(actsOpen, locked.size, { actsOpen = !actsOpen }, help = tr(
                "Tích: việc đó phải nhập mật khẩu quản trị. Bỏ tích: làm ngay, không hỏi (các hộp hỏi lại như Xóa? vẫn còn). Mặc định tích sẵn các việc xóa, việc đổi khóa thiền, Chế độ mặc định, đưa thay đổi vào lịch gốc và nhập sao lưu. Danh sách nằm trong file sao lưu.",
                "Ticked: the action needs the admin password. Unticked: it runs at once without asking (confirmations such as Delete? remain). Ticked by default: deleting, changing courses, the default mode, saving to the original program and importing backups. The list is included in backups."))
            if (actsOpen) {
                ActGroups.forEach { (g, title, help) ->
                    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, Modifier.weight(1f, fill = false), color = pal.title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        HelpButton(title, help)
                    }
                    Act.entries.filter { it.group == g }.forEach { a ->
                        val (t, h) = actText(a)
                        CheckLine(t, h, a in locked) { on ->
                            locked = if (on) locked + a else locked - a
                            prefs.locked = locked
                        }
                    }
                }
                TextButton(onClick = { locked = Act.DEFAULTS; prefs.locked = locked }, enabled = locked != Act.DEFAULTS) {
                    Text(tr("Về mặc định", "Reset to defaults"))
                }
            }
        }

        AdminBlock(Ico.Gear, tr("Công tắc", "Switches")) {
            SwitchLine(
                tr("Hiện Tạm tắt chuông ở menu", "Show Pause bells in the menu"),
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
        }

        AdminBlock(Ico.Save, tr("Sao lưu", "Backup")) {
            SettingRow(Ico.ListI, tr("Các bản tự sao lưu", "Auto backups"),
                backups ?: tr("Chưa chọn thư mục sao lưu", "No backup folder chosen"), onOpenBackups)
            Muted(tr("Không giới hạn số bản vì chỉ lưu khi dữ liệu thay đổi. Mở để xóa bớt bản cũ khi cần.",
                "No limit on copies, since one is saved only when data changes. Open to delete old copies when needed."), size = 12)
        }
    }
}

/** Khối của trang Quản trị (mockup M1): nền be bo tròn, biểu tượng vàng và tiêu đề, nút ? nếu có. */
@Composable
private fun AdminBlock(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, help: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.surface2).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = pal.gold, modifier = Modifier.size(18.dp))
            Text(title, Modifier.padding(start = 8.dp).weight(1f, fill = help == null), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (help != null) HelpButton(title, help)
        }
        content()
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

/** Dòng ô tích: tên việc, nút ? giải thích, ô tích bên phải. */
@Composable
private fun CheckLine(title: String, help: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(checked, role = Role.Checkbox, onValueChange = onChange).padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), color = pal.ink, fontSize = 14.5.sp)
        HelpButton(title, help)
        Checkbox(checked, null, colors = CheckboxDefaults.colors(checkedColor = pal.primary))
    }
    HorizontalDivider(color = pal.line)
}

/** Các nhóm của mục Việc cần mật khẩu: số nhóm, tên, giải thích. */
private val ActGroups get() = listOf(
    Triple(0, tr("Hôm nay", "Today"), tr("Các việc làm ở màn Hôm nay: sửa chuông của riêng hôm nay, đưa hôm nay vào lịch gốc, tạm tắt chuông.",
        "Actions on the Today screen: changing today's bells, saving today to the original program, pausing bells.")),
    Triple(1, tr("Lịch khóa thiền", "Course schedule"), tr("Xếp lịch, sửa, xóa, dừng khóa thiền và đổi ngày đang ở của khóa đang chạy.",
        "Scheduling, editing, deleting and stopping courses, and changing the current day of the running course.")),
    Triple(2, tr("Chương trình chuông", "Bell programs"), tr("Chế độ mặc định, tạo, sửa, xóa chương trình (gồm ngày và chuông của chương trình).",
        "The default mode; creating, editing and deleting programs (including their days and bells).")),
    Triple(3, tr("Nhạc chuông", "Bell sounds"), tr("Nhạc chuông do người dùng thêm. Nhạc có sẵn không sửa, không xóa được.",
        "Sounds added by users. Built-in sounds cannot be edited or deleted.")),
    Triple(4, tr("Cài đặt và dữ liệu", "Settings and data"), tr("Âm lượng, loa phát và việc nhập dữ liệu từ file sao lưu.",
        "Volume, output and importing data from a backup.")),
)

/** Tên và lời giải thích của từng việc (song ngữ). */
private fun actText(a: Act): Pair<String, String> = when (a) {
    Act.TODAY_BELLS -> tr("Sửa chuông của hôm nay", "Change today's bells") to tr(
        "Thêm, sửa, bật tắt, xóa chuông ở màn Hôm nay và Khôi phục ngày này theo lịch gốc. Các thay đổi này chỉ áp dụng cho hôm nay (khi có khóa: chỉ cho khóa đang chạy), lịch gốc giữ nguyên. Mặc định không tích để người hướng dẫn chỉnh nhanh trong ngày.",
        "Adding, editing, switching or deleting bells on Today, and Restore this day from the original program. These change today only (during a course: only the running course); the original program stays the same. Unticked by default so the day can be adjusted quickly.")
    Act.TODAY_TO_SOURCE -> tr("Cập nhật ngày này vào lịch gốc", "Save this day to the original program") to tr(
        "Nút ⋮ › Cập nhật ngày này vào lịch gốc ở Hôm nay: chép cả ngày hôm nay thay cho ngày đó của chương trình gốc, nên mọi ngày/khóa sau dùng chương trình đó đều đổi theo. Mặc định tích.",
        "Today › ⋮ › Save this day to the original program: copies the whole of today over that day of the original program, so every later day or course using it changes. Ticked by default.")
    Act.PAUSE -> tr("Tạm tắt chuông và bật lại", "Pause and resume bells") to tr(
        "Tạm tắt chuông (khi đã hiện tính năng này) và nút Bật lại ở Hôm nay. Trong lúc tạm tắt không chuông nào kêu.",
        "Pausing bells (when the feature is shown) and the Resume button on Today. No bell rings while paused.")
    Act.COURSE_SCHEDULE -> tr("Xếp lịch, sửa lịch, bắt đầu khóa", "Schedule, edit or start a course") to tr(
        "Thêm hoặc sửa lịch khóa thiền và Bắt đầu khóa ngay. Đổi lịch làm khóa chạy vào ngày khác và tạm dừng Chế độ mặc định những ngày đó. Mặc định tích.",
        "Adding or editing a course in the schedule, and Start a course now. It decides on which days the course runs instead of the default mode. Ticked by default.")
    Act.COURSE_STOP -> tr("Dừng khóa đang chạy", "Stop the running course") to tr(
        "Các chuông còn lại của khóa không kêu nữa, app về Chế độ mặc định ngay. Mặc định tích.",
        "The rest of the course's bells will not ring; the app returns to the default mode at once. Ticked by default.")
    Act.COURSE_DELETE -> tr("Xóa lịch khóa thiền", "Delete a course") to tr(
        "Xóa một khóa khỏi Lịch khóa thiền (kể cả khóa đang chạy). Không lấy lại được trừ khi nhập file sao lưu. Mặc định tích.",
        "Removes a course from the schedule (including a running one). It cannot be undone except from a backup. Ticked by default.")
    Act.COURSE_DAY -> tr("Đổi ngày đang ở của khóa", "Change the course's current day") to tr(
        "Từ hôm nay chuông chạy theo ngày khác của khóa và ngày kết thúc khóa dời theo. Mặc định tích.",
        "From today bells follow another day of the course, and the end date moves accordingly. Ticked by default.")
    Act.DEFAULT_MODE -> tr("Đặt, đổi, bỏ Chế độ mặc định", "Set, change or remove the default mode") to tr(
        "Chế độ mặc định là chương trình kêu mỗi ngày khi không có khóa. Gồm cả Hôm nay chạy theo ngày này (đổi ngày của chương trình chạy vòng). Mặc định tích.",
        "The default mode is the program that rings every day when no course runs. Includes Run this day today (moving a repeating program's day). Ticked by default.")
    Act.COURSE_PROGRAM -> tr("Sửa chương trình Khóa thiền", "Edit a course program") to tr(
        "Đổi tên, thêm, chèn, xóa ngày, thêm, sửa, xóa chuông, đổi ngày bắt đầu và tùy chọn của chương trình có tích Khóa thiền. Mọi khóa sau dùng chương trình đó đều đổi theo. Mặc định tích.",
        "Renaming, adding, inserting or deleting days, editing bells, the opening day and options of a course program. Every later course using it changes. Ticked by default.")
    Act.PROGRAM_EDIT -> tr("Tạo, sửa chương trình thường", "Create or edit regular programs") to tr(
        "Tạo, nhân bản chương trình; sửa ngày, chuông, tên của chương trình không phải Khóa thiền (kể cả Chế độ mặc định, sửa từ màn Chương trình chuông). Mặc định không tích.",
        "Creating or duplicating programs; editing days, bells and names of non-course programs (including the default mode, edited from Bell programs). Unticked by default.")
    Act.PROGRAM_DELETE -> tr("Xóa chương trình", "Delete a program") to tr(
        "Xóa cả chương trình cùng mọi ngày và chuông. Chương trình đang có trong Lịch khóa thiền thì app vẫn chặn không cho xóa. Mặc định tích.",
        "Deletes a whole program with its days and bells. Programs in the course schedule still cannot be deleted. Ticked by default.")
    Act.RINGTONE_EDIT -> tr("Thêm, sửa nhạc chuông", "Add or edit sounds") to tr(
        "Thêm nhạc chuông mới, đổi tên, chọn file khác cho nhạc đã thêm. Chuông đang dùng nhạc đó sẽ kêu bằng file mới. Mặc định không tích.",
        "Adding sounds, renaming them or choosing another file. Bells using that sound will play the new file. Unticked by default.")
    Act.RINGTONE_DELETE -> tr("Xóa nhạc chuông", "Delete a sound") to tr(
        "Xóa nhạc đã thêm; chuông đang dùng nhạc đó chuyển sang 1 tiếng chuông. Mặc định tích.",
        "Deletes an added sound; bells using it switch to 1 bell strike. Ticked by default.")
    Act.SOUND -> tr("Âm lượng và loa phát", "Volume and output") to tr(
        "Thanh Âm lượng chuông và công tắc Tắt loa ngoài (chỉ phát qua tai nghe/loa Bluetooth). Đặt sai có thể làm chuông quá nhỏ hoặc không nghe ở phòng thiền. Mặc định không tích.",
        "The Bell volume slider and Mute phone speaker (play only on headphones/Bluetooth). A wrong setting can make bells too quiet or inaudible in the hall. Unticked by default.")
    Act.BACKUP_RESTORE -> tr("Nhập file sao lưu", "Import a backup") to tr(
        "Nhập file sao lưu hoặc khôi phục bản tự sao lưu: thay toàn bộ chương trình, lịch khóa, nhạc chuông và cài đặt hiện có. Mặc định tích.",
        "Importing a backup file or restoring an automatic backup: replaces all programs, courses, sounds and settings. Ticked by default.")
}

/** Dòng Việc cần mật khẩu: chạm để mở/thu gọn danh sách, kèm số việc đang tích và nút ?. */
@Composable
private fun ActsHeader(open: Boolean, count: Int, onToggle: () -> Unit, help: String) {
    val title = tr("Việc cần mật khẩu", "Actions that need the password")
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp).clip(RoundedCornerShape(10.dp))
            .toggleable(open, role = Role.Button, onValueChange = { onToggle() })
            .semantics { stateDescription = if (open) tr("Đang mở", "Expanded") else tr("Đang thu gọn", "Collapsed") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, softWrap = false)
                HelpButton(title, help)
            }
            Muted(tr("%d/%d việc đang tích", "%d/%d ticked").format(count, Act.entries.size), size = 12)
        }
        Icon(Ico.Down, if (open) tr("Thu gọn danh sách", "Collapse the list") else tr("Mở danh sách", "Expand the list"), tint = pal.ink3,
            modifier = Modifier.padding(start = 6.dp, end = 4.dp).size(20.dp).rotate(if (open) 180f else 0f))
    }
}
