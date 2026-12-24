package vn.chuongthien.app.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import vn.chuongthien.app.data.Act
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr

/**
 * Quản trị (ẩn, chạm 10 lần dòng Phiên bản): xem và đặt mật khẩu, khối Mật khẩu (Bật Mật khẩu, Danh sách thao tác cần mật khẩu), Công tắc, Sao lưu (mockup M1 bản 1.2).
 * Lối chạm 10 lần mở thẳng, không bao giờ hỏi mật khẩu (dù Bật Mật khẩu bật hay tắt, dù danh sách tích thế nào).
 * Mục "Danh sách thao tác cần mật khẩu" chọn thao tác nào phải hỏi; mặc định thu gọn thành một dòng, chạm để mở ra.
 */
@Composable
fun AdminScreen(onBack: () -> Unit, onOpenBackups: () -> Unit = {}, onGuide: ((Int) -> Unit)? = null, onOpenCloud: () -> Unit = {}, onOpenRemote: () -> Unit = {}) {
    // Bước 10: link trong hộp ? của Quản trị mở Hướng dẫn quản trị (không mở Hướng dẫn sử dụng).
    CompositionLocalProvider(LocalOpenGuide provides onGuide) { AdminContent(onBack, onOpenBackups, onGuide, onOpenCloud, onOpenRemote) }
}

@Composable
private fun AdminContent(onBack: () -> Unit, onOpenBackups: () -> Unit, onGuide: ((Int) -> Unit)?, onOpenCloud: () -> Unit, onOpenRemote: () -> Unit) {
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
    var showGuide by remember { mutableStateOf(prefs.showGuide) }
    var backups by remember { mutableStateOf<String?>(null) }
    var backupCount by remember { mutableIntStateOf(0) }
    var askPush by remember { mutableStateOf<Cloud.Summary?>(null) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    val resume = rememberResumeTick()
    MainEffect(resume) { HomeMode.refresh(ctx) }
    MainEffect(Unit) { current = withContext(Dispatchers.Default) { Admin.current(ctx) } }
    MainEffect(Unit) {
        val list = withContext(Dispatchers.IO) { Backup.autoList(ctx) }
        backupCount = list.size
        backups = if (list.isEmpty() && prefs.backupTreeUri.isEmpty()) null
        else Backup.usageText(list) + (if (prefs.backupTreeUri.isEmpty()) "" else tr(" trong ", " in ") + Backup.folderLabel(ctx))
    }
    val hasPw = remember(current, msg) { Admin.hasPassword(ctx) }
    val field = typed ?: current.orEmpty()
    val changed = field != current.orEmpty()
    val remoteOn = remember(resume) { vn.chuongthien.app.tuxa.BellLink.Conf(ctx).enabled }
    val ps by Cloud.pushState.collectAsState(UiMain)
    val lastPush = remember(ps) { prefs.cloudLastPush }

    androidx.activity.compose.BackHandler(enabled = sub != null) { sub = null }

    // Bố cục Quản trị 6 ô theo việc (ảnh 16): mỗi ô mở màn con tương ứng, giữ trọn toàn bộ tính năng.
    when (sub) {
        "pw" -> PageScaffold(tr("Mật khẩu", "Password"), { sub = null }, bg = pal.bg) {
            AdminBlock(Ico.Key, tr("Mật khẩu", "Password"), guide = 2, help = tr(
                "Đây là mật khẩu đang dùng.\nMuốn đổi, sửa trực tiếp tại ô này (ít nhất 4 ký tự) và bấm Lưu.",
                "This is the password in use.\nTo change it, edit it right in this field (at least 4 characters) and tap Save.")) {
                OutlinedTextField(
                    value = field, onValueChange = { typed = it; msg = null }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(if (hasPw) tr("Đã đặt mật khẩu (nhập mật khẩu mới để đổi)", "Password is set (type a new one to change it)") else tr("Chưa đặt mật khẩu", "No password set")) },
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = pal.surface, focusedContainerColor = pal.surface),
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(if (show) Ico.EyeOff else Ico.Eye, if (show) tr("Ẩn mật khẩu", "Hide the password") else tr("Hiện mật khẩu", "Show the password"), tint = pal.ink3)
                        }
                    },
                )
                if (changed && field.length < 4) Text(tr("Mật khẩu cần ít nhất 4 ký tự", "At least 4 characters"), color = pal.danger, fontSize = 13.sp)
                msg?.let { Text(it, color = pal.ok, fontSize = 14.sp) }
                if (changed && field.length >= 4) PrimaryButton(tr("Lưu", "Save"), {
                    scope.launch(UiMain) {
                        withContext(Dispatchers.Default) { Admin.set(ctx, field) }
                        current = field; typed = null
                        msg = tr("Đã lưu mật khẩu mới.", "New password saved.")
                    }
                })
                SwitchLine(
                    tr("Yêu cầu mật khẩu", "Require password"),
                    help = tr("Khi bật, các thao tác trong danh sách dưới đây cần mật khẩu để thực hiện.",
                        "When on, the actions in the list below need the password."),
                    checked = ask, guide = 2, onChange = { ask = it; prefs.askPassword = it },
                )
                ActsHeader(actsOpen && ask, locked.size, { actsOpen = !actsOpen }, enabled = ask, guide = 2, help = tr(
                    "Bỏ chọn thao tác nào thì thao tác đó không cần mật khẩu.",
                    "Unselect an action to allow it without the password."))
                if (actsOpen && ask) {
                    ActGroups.forEach { (g, title, help) ->
                        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(title, Modifier.weight(1f, fill = false).padding(vertical = if (help == null) 12.dp else 0.dp), color = pal.title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            if (help != null) HelpButton(title, help, guide = 2)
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
        }
        "home" -> PageScaffold(tr("Màn hình chính", "Home screen"), { sub = null }, bg = pal.bg) {
            HomeBlock()
        }
        "cloud" -> PageScaffold(tr("Sao lưu cloud", "Cloud backup"), { sub = null }, bg = pal.bg) {
            AdminBlock(Ico.Save, tr("Sao lưu", "Backup"), guide = 5, help = tr(
                "- Tải bản sao lưu lên cloud: dùng ở máy đã soạn chương trình; cloud giữ 7 bản mới nhất.\n- Tải bản sao lưu từ cloud: máy khác chọn một bản để cài; cài đặt riêng của máy và mật khẩu giữ nguyên.\n- Các bản tự sao lưu trên máy này: khôi phục bản trước khi cài nhầm.",
                "- Upload a backup to the cloud: use it on the phone with the programs; the cloud keeps the 7 latest copies.\n- Download a backup from the cloud: another phone picks a copy to install; its own settings and the password stay.\n- Auto backups on this phone: go back to the copy saved before a wrong install.")) {
                SettingRow(Ico.Upload, tr("Tải bản sao lưu lên cloud", "Upload a backup to the cloud"),
                    sub = if (lastPush > 0) tr("Lần cuối ", "Last ") + adminFmt.format(java.util.Date(lastPush)) + prefs.cloudLastDevice.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                    else tr("Máy này chưa tải lên bản nào", "Not uploaded from this phone yet"),
                    onClick = { if (ps !is Cloud.PushState.Running) scope.launch(UiMain) { askPush = withContext(Dispatchers.IO) { Cloud.summary(ctx) } } })
                when (val st = ps) {
                    is Cloud.PushState.Running -> SoftCard {
                        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (st.p.index > 0) tr("Đang tải lên bài %d/%d: %s", "Uploading sound %d/%d: %s").format(st.p.index, st.p.count, st.p.name)
                                else tr("Đang tải lên bản sao lưu", "Uploading the backup"), Modifier.weight(1f), color = pal.ink, fontSize = 14.sp)
                            Text("${st.p.percent}%", color = pal.accent, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                            IconBtn(Ico.X, tr("Hủy tải lên", "Cancel the upload"), { Cloud.cancelPush() }, tint = pal.ink2, size = 18.dp)
                        }
                        LinearProgressIndicator(progress = { st.p.percent / 100f }, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 8.dp),
                            color = pal.gold, trackColor = pal.line)
                    }
                    is Cloud.PushState.Done -> InfoCard(tr("Đã tải lên cloud lúc %s. Ở máy khác, vào Quản trị › Tải bản sao lưu từ cloud để cài.",
                        "Uploaded at %s. On other phones: Admin › Download a backup from the cloud to install it.").format(adminFmt.format(java.util.Date(st.v.at))), icon = Ico.Check,
                        button = tr("Đóng", "Close"), onClick = { Cloud.clearPush() })
                    is Cloud.PushState.Error -> Text(st.message, color = pal.danger, fontSize = 13.sp)
                    null -> {}
                }
                SettingRow(Ico.Download, tr("Tải bản sao lưu từ cloud", "Download a backup from the cloud"),
                    sub = tr("Chọn 1 trong 7 bản mới nhất để cài", "Pick one of the 7 latest copies to install"), onClick = onOpenCloud)
                SettingRow(Ico.ListI, tr("Các bản tự sao lưu trên máy này", "Auto backups on this phone"),
                    backups ?: tr("Chưa chọn thư mục sao lưu", "No backup folder chosen"), onOpenBackups)
                Muted(tr("Máy tự lưu một bản trước mỗi lần cài từ cloud. Nếu cài nhầm, khôi phục bản cũ ở đây.",
                    "The phone saves a copy before each cloud install. If you installed the wrong one, restore the old copy here."), size = 12)
            }
        }
        else -> PageScaffold(tr("Quản trị", "Admin"), onBack, bg = pal.bg) {
            Muted(tr("Cách mở: chạm 10 lần vào dòng Phiên bản ở cuối Cài đặt.",
                "To open: tap the version line at the bottom of Settings 10 times."), size = 13)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminTile(
                    Ico.Key, tr("Mật khẩu", "Password"),
                    if (hasPw) tr("Đã đặt · %d thao tác cần", "Set · %d actions").format(locked.size) else tr("Chưa đặt", "Not set"),
                    Modifier.weight(1f),
                ) { sub = "pw" }
                AdminTile(
                    Ico.Home, tr("Màn hình chính", "Home screen"),
                    if (HomeMode.on.value) tr("Đang dùng", "In use") else tr("Chưa dùng", "Not in use"),
                    Modifier.weight(1f),
                ) { sub = "home" }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminTile(
                    Ico.Globe, tr("Điều khiển từ xa", "Remote control"),
                    if (remoteOn) tr("Đang cho phép", "Allowed") else tr("Đang tắt", "Off"),
                    Modifier.weight(1f),
                ) { onOpenRemote() }
                AdminTile(
                    Ico.Upload, tr("Sao lưu cloud", "Cloud backup"),
                    if (lastPush > 0) tr("Lần cuối ", "Last ") + adminFmt.format(java.util.Date(lastPush)) else tr("Chưa tải lên", "Not uploaded"),
                    Modifier.weight(1f),
                ) { sub = "cloud" }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminTile(
                    Ico.Save, tr("Bản tự sao lưu", "Auto backups"),
                    tr("%d bản", "%d copies").format(backupCount),
                    Modifier.weight(1f),
                ) { onOpenBackups() }
                AdminTile(
                    Ico.Info, tr("Hướng dẫn quản trị", "Admin guide"),
                    tr("6 mục", "6 sections"),
                    Modifier.weight(1f),
                ) { onGuide?.invoke(0) }
            }
            AdminBlock(null, null) {
                SwitchLine(
                    tr("Hiện Hướng dẫn sử dụng ở menu", "Show User guide in the menu"),
                    help = tr("Tắt (mặc định): menu không có mục Hướng dẫn sử dụng, mục này chỉ còn trong Cài đặt.\nBật: menu có thêm mục Hướng dẫn sử dụng, dưới Cài đặt.",
                        "Off (default): the menu has no User guide item; it is only in Settings.\nOn: the menu also has User guide, below Settings."),
                    checked = showGuide, guide = 3,
                    onChange = { showGuide = it; prefs.showGuide = it },
                )
            }
        }
    }
    askPush?.let { sm ->
        AppDialog(tr("Tải bản sao lưu lên cloud?", "Upload a backup to the cloud?"), { askPush = null }, confirm = tr("Tải lên", "Upload"),
            onConfirm = { askPush = null; Cloud.startPush(ctx) }) {
            Muted(tr("Gồm %d chương trình, %d chuông, %d lịch khóa thiền và %d bài nhạc tự thêm. Bài nào chưa có trên cloud sẽ được tải lên trước. Cloud giữ 7 bản mới nhất; bản cũ nhất sẽ bị xóa.",
                "Includes %d programs, %d bells, %d course schedules and %d added sounds. Sounds not yet in the cloud are uploaded first. The cloud keeps the 7 latest copies; the oldest is removed.")
                .format(sm.programs, sm.bells, sm.runs, sm.own))
        }
    }
}

@Composable
private fun AdminTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    SoftCard(modifier = modifier, onClick = onClick) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = pal.accent, modifier = Modifier.size(21.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Muted(sub, size = 12)
            }
        }
    }
}

private val adminFmt get() = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())

/** Khối của trang Quản trị (mockup M1): nền be bo tròn, biểu tượng vàng và tiêu đề, nút ? nếu có. */
@Composable
private fun AdminBlock(icon: androidx.compose.ui.graphics.vector.ImageVector?, title: String?, help: String? = null, guide: Int? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.surface2).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null && title != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = pal.gold, modifier = Modifier.size(18.dp))
            Text(title, Modifier.padding(start = 8.dp).weight(1f, fill = help == null), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (help != null) HelpButton(title, help, guide)
        }
        content()
    }
}

@Composable
private fun FieldLabel(t: String) = Text(t, Modifier.padding(start = 2.dp, top = 4.dp), color = pal.ink2, fontSize = 12.5.sp)

/** Dòng công tắc kiểu mockup: tiêu đề (kèm nút ? giải thích), dòng trạng thái ngắn nếu có, công tắc bên phải, kẻ ngang bên dưới. */
@Composable
internal fun SwitchLine(title: String, sub: String? = null, help: String, checked: Boolean, enabled: Boolean = true, guide: Int? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), color = if (enabled) pal.ink else pal.ink3, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                HelpButton(title, help, guide)
            }
            if (sub != null) Text(sub, color = if (enabled) pal.ink2 else pal.ink3, fontSize = 12.sp)
        }
        AppSwitch(checked, onChange, enabled = enabled)
    }
    HorizontalDivider(color = pal.line)
}

/** Dòng ô tích: tên việc, nút ? (chỉ việc có điều khó thấy), ô tích bên phải. */
@Composable
private fun CheckLine(title: String, help: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(checked, role = Role.Checkbox, onValueChange = onChange).padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), color = pal.ink, fontSize = 14.5.sp)
        if (help != null) HelpButton(title, help)
        Checkbox(checked, null, colors = CheckboxDefaults.colors(checkedColor = pal.primary))
    }
    HorizontalDivider(color = pal.line)
}

/** Các nhóm của Danh sách thao tác cần mật khẩu: số nhóm, tên, giải thích (null: không có nút ?, bản 1.2 chỉ nhóm Chương trình chuông có). */
private val ActGroups get() = listOf<Triple<Int, String, String?>>(
    Triple(0, tr("Màn hình \"Hôm nay\"", "The \"Today\" screen"), null),
    Triple(1, tr("Lịch khóa thiền", "Course schedule"), null),
    Triple(2, tr("Chương trình chuông", "Bell programs"), tr("Sửa chương trình có bật Bảo vệ bằng mật khẩu.",
        "Changing a program that has password protection on.")),
    Triple(3, tr("Nhạc chuông", "Bell sounds"), null),
    Triple(4, tr("Cài đặt và dữ liệu", "Settings and data"), null),
)

/** Tên và lời giải thích của từng thao tác (song ngữ); null: tên đã đủ rõ, không có nút ?. */
private fun actText(a: Act): Pair<String, String?> = when (a) {
    Act.TODAY_BELLS -> tr("Sửa chuông trên màn hình \"Hôm nay\"", "Change bells on the \"Today\" screen") to tr(
        "Sửa chuông trên màn hình \"Hôm nay\" chỉ áp dụng trong ngày.\nMuốn áp dụng cho các ngày sau: ⋮ › Cập nhật ngày này vào lịch gốc.",
        "Changing bells on the \"Today\" screen applies to the current day only.\nTo apply it to later days: ⋮ › Save this day to the original program.")
    Act.TODAY_TO_SOURCE -> tr("Cập nhật ngày này vào lịch gốc", "Save this day to the original program") to tr(
        "Thay chuông của ngày đó trong lịch gốc bằng chuông trên màn hình \"Hôm nay\". Các ngày và khóa thiền sau dùng lịch gốc này sẽ kêu theo chuông mới.",
        "Replaces that day's bells in the original program with the bells on the \"Today\" screen. Later days and courses using it ring with the new bells.")
    Act.PAUSE -> tr("Tạm tắt chuông và bật lại", "Pause and resume bells") to null
    Act.COURSE_SCHEDULE -> tr("Xếp lịch, sửa lịch, bắt đầu khóa", "Schedule, edit or start a course") to null
    Act.COURSE_STOP -> tr("Dừng khóa đang chạy", "Stop the running course") to null
    Act.COURSE_DELETE -> tr("Xóa lịch khóa thiền", "Delete a course") to null
    Act.COURSE_DAY -> tr("Đổi ngày hiện tại của khóa", "Change the course's current day") to tr(
        "Khóa đang chạy chuyển sang ngày khác của khóa, tính từ ngày hiện tại (ví dụ từ Ngày 3 sang Ngày 5). Ngày kết thúc khóa dời theo cho đủ số ngày còn lại.",
        "From the current day, the running course moves to the chosen day (for example from Day 3 to Day 5). The course's end date moves too, to cover the days left.")
    Act.DEFAULT_MODE -> tr("Đặt, đổi, bỏ Chế độ mặc định", "Set, change or remove the default mode") to tr(
        "Chế độ mặc định là chương trình tự kêu mỗi ngày khi không có khóa thiền. Thao tác này gồm đặt, đổi, bỏ chương trình đó và cả mục \"Đặt làm ngày hiện tại\" (đổi ngày đang chạy của chương trình nhiều ngày).",
        "The default mode is the program that rings by itself every day when no course runs. This covers setting, changing or removing that program, and also \"Set as current day\" (changing the current day of a multi-day program).")
    // Bước 6 (Q6) bỏ hai việc này, thay bằng công tắc Bảo vệ bằng mật khẩu của từng chương trình.
    Act.PROGRAM_DELETE -> tr("Xóa chương trình", "Delete a program") to tr(
        "Không xóa được chương trình đang chạy hoặc đã xếp trong Lịch khóa thiền.",
        "A program that is running or already in the course schedule cannot be deleted.")
    Act.RINGTONE_EDIT -> tr("Thêm, sửa nhạc chuông", "Add or edit sounds") to tr(
        "Thêm nhạc từ máy, đổi tên hoặc thay file nhạc đã thêm. Tải bài từ kho âm thanh trên mạng không cần mật khẩu.",
        "Adding a sound from the phone, renaming it or replacing its file. Downloading from the online sound library needs no password.")
    Act.RINGTONE_DELETE -> tr("Xóa nhạc chuông", "Delete a sound") to tr(
        "Các chuông đang dùng bản nhạc bị xóa sẽ chuyển sang 1 tiếng chuông.",
        "Bells using the deleted sound switch to 1 bell strike.")
    Act.SOUND -> tr("Âm lượng và loa phát", "Volume and output") to null
    Act.BACKUP_RESTORE -> tr("Nhập file sao lưu", "Import a backup") to tr(
        "Toàn bộ dữ liệu hiện có sẽ bị thay bằng dữ liệu mới.",
        "All current data will be replaced by the new data.")
}

/** Dòng Danh sách thao tác cần mật khẩu: chạm để mở/thu gọn danh sách, kèm số thao tác đang tích và nút ?. */
@Composable
private fun ActsHeader(open: Boolean, count: Int, onToggle: () -> Unit, help: String, enabled: Boolean = true, guide: Int? = null) {
    val title = tr("Danh sách thao tác cần mật khẩu", "Actions that need the password")
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp).clip(RoundedCornerShape(10.dp))
            .toggleable(open, enabled = enabled, role = Role.Button, onValueChange = { onToggle() })
            .semantics { stateDescription = if (open) tr("Đang mở", "Expanded") else tr("Đang thu gọn", "Collapsed") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), color = if (enabled) pal.ink else pal.ink3, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                HelpButton(title, help, guide)
            }
            Text(tr("Đã chọn %d/%d thao tác", "%d/%d selected").format(count, Act.entries.size), color = if (enabled) pal.ink2 else pal.ink3, fontSize = 12.sp)
        }
        Icon(Ico.Down, if (open) tr("Thu gọn danh sách", "Collapse the list") else tr("Mở danh sách", "Expand the list"), tint = if (enabled) pal.ink3 else pal.line2,
            modifier = Modifier.padding(start = 6.dp, end = 4.dp).size(20.dp).rotate(if (open) 180f else 0f))
    }
}

/**
 * Khối Màn hình chính và Ghim (mockup M1; lời trong Hướng dẫn quản trị mục 1). Không hỏi mật khẩu:
 * vào được Quản trị là thôi dùng được.
 */
@Composable
private fun HomeBlock() {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    MainEffect(resume) { HomeMode.refresh(ctx) }
    val on = HomeMode.on.value
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { HomeMode.refresh(ctx) }
    // Mockup E1 (anh duyệt 16/12): tiêu đề chỉ còn "Màn hình chính" vì khối không có gì về ghim.
    AdminBlock(Ico.Home, tr("Màn hình chính", "Home screen"), guide = 1, help = tr(
        "Khi Vipassana Bell là màn hình chính, nút Home luôn mở màn hình \"Hôm nay\" và nút Quay lại không thoát app. Phù hợp với máy chỉ dùng để báo chuông ở thiền đường.\nKhi bật, Ghim màn hình tự tắt.",
        "When Vipassana Bell is the home screen, Home always opens the \"Today\" screen and Back cannot leave the app. Suits a phone used only for bells in the meditation hall.\nWhile it is the home screen, screen pinning is off.")) {
        LinkLine(tr("Dùng app làm màn hình chính", "Use the app as home screen"),
            if (on) tr("Đang dùng · nút Home mở màn hình \"Hôm nay\"", "In use · Home opens the \"Today\" screen") else tr("Chưa dùng", "Not in use")) {
            if (on) SmallPill(tr("Thôi dùng", "Stop using"), { HomeMode.stop(ctx) }, bg = pal.dangerBg, fg = pal.danger)
        }
        LinkLine(tr("Chọn ứng dụng màn hình chính", "Choose the home app"), tr("Mở hộp chọn của điện thoại", "Opens the phone's chooser"), onClick = {
            val i = HomeMode.requestIntent(ctx)
            if (i == null) HomeMode.openSettings(ctx)
            else try { ask.launch(i) } catch (_: Exception) { HomeMode.openSettings(ctx) }
        })
        LinkLine(tr("Mở Cài đặt điện thoại", "Open phone settings"), null, onClick = { HomeMode.openSettings(ctx) })
        if (on) Muted(tr("Đang dùng làm màn hình chính nên Ghim màn hình tắt.", "Used as the home screen, so screen pinning is off."), size = 12)
    }
}

/** Dòng chạm được của khối Màn hình chính: tên, dòng trạng thái, mũi tên (hoặc nút bên phải). */
@Composable
private fun LinkLine(title: String, sub: String?, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (sub != null) Muted(sub, size = 12)
        }
        if (trailing != null) trailing() else if (onClick != null) Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.size(18.dp))
    }
    HorizontalDivider(color = pal.line)
}

