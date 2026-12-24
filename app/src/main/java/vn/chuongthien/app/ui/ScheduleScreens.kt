package vn.chuongthien.app.ui

import vn.chuongthien.app.data.Undo
import androidx.activity.compose.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.CourseRun
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Program
import java.time.Instant
import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr
import java.time.LocalDate
import java.time.ZoneOffset

/** Lịch khóa thiền: khóa đang chạy, các khóa sắp tới theo tháng, khóa đã qua. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreen(openDrawer: () -> Unit, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val runs by db.runs().observeAll().collectAsState(emptyList(), UiMain)
    val progIds by db.programs().observeIds().collectAsState(emptyList(), UiMain)
    val resume = rememberResumeTick()
    var infos by remember { mutableStateOf<List<Courses.Info>>(emptyList()) }
    var defName by remember { mutableStateOf("") }
    val gate = rememberGate()
    val undo = LocalUndo.current
    MainEffect(runs, progIds, resume) {
        infos = Courses.list(ctx)
        defName = Plan.defaultProgram(ctx)?.label.orEmpty()
    }
    // Bản 1.2 Bước 8 (mockup M9, M9a): một danh sách, không còn 2 thẻ Sắp tới / Đã qua.
    // Khóa đã qua nằm dưới dòng nhỏ "Khóa đã qua (n)" cuối danh sách, bấm để mở hoặc thu gọn.
    var pastOpen by rememberSaveable { mutableStateOf(false) }
    var changeDay by remember { mutableStateOf<Courses.Info?>(null) }
    var stop by remember { mutableStateOf<Courses.Info?>(null) }
    var delete by remember { mutableStateOf<Courses.Info?>(null) }
    var runMenuOpen by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = pal.bg,
        // Mockup D1 (anh duyệt 16/12): dấu ? giải thích ngắn màn này dùng làm gì. Bỏ ngăn kéo ☰.
        topBar = { TopBar(tr("Lịch khóa thiền", "Course schedule"), help = tr(
            "Xếp lịch các khóa thiền ở đây.\nĐến ngày đã xếp, app tự chạy chương trình chuông của khóa, không cần bấm Bắt đầu.",
            "Schedule your courses here.\nOn the scheduled day the app runs the course's bell program by itself; there is no need to tap Start."), guide = 4) },
        floatingActionButton = { GoldFab(tr("Thêm lịch mới", "New course"), onAdd) },
    ) { pad ->
        val past = infos.filter { it.state == Courses.DONE }.reversed()
        val running = infos.firstOrNull { it.state == Courses.RUNNING }
        val rest = infos.filter { it.state == Courses.UPCOMING }
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (running != null) item(key = "run") {
                SoftCard(highlight = true) {
                    Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(tr("Đang diễn ra", "Running now"), color = pal.gold, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(running.name, color = pal.title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                Muted(tr("%s → %s · hiện là %s", "%s → %s · now on %s").format(Courses.dmy(running.first), Courses.dmy(running.last), Lang.dayName(running.dayNow)), size = 13)
                            }
                            // Không bày thẳng nút Đổi ngày hiện tại / Dừng khóa; gom vào menu ⋮ góc phải để tránh bấm nhầm.
                            Box {
                                IconBtn(Ico.More, tr("Tùy chọn khóa đang chạy", "Running course options"), { runMenuOpen = true }, tint = pal.ink2, size = 20.dp)
                                DropdownMenu(expanded = runMenuOpen, onDismissRequest = { runMenuOpen = false }, containerColor = pal.surface) {
                                    DropdownMenuItem(text = { Text(tr("Đổi ngày hiện tại", "Change current day")) }, onClick = { runMenuOpen = false; changeDay = running })
                                    DropdownMenuItem(text = { Text(tr("Dừng khóa", "Stop course"), color = pal.danger) }, onClick = { runMenuOpen = false; stop = running })
                                }
                            }
                        }
                        // Dải ngày của khóa: viết đầy đủ "Ngày 0", "Ngày 1", "Ngày 2"...
                        val totalDays = (running.last - running.first + 1).toInt().coerceAtLeast(1)
                        val curIdx = (Courses.today() - running.first).toInt().coerceIn(0, totalDays - 1)
                        val startDayNum = running.dayNow - curIdx
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(end = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (idx in 0 until totalDays) {
                                val dNum = startDayNum + idx
                                val done = idx < curIdx
                                val isNow = idx == curIdx
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(if (isNow) pal.primary else if (done) pal.surface2 else pal.bg)
                                        .border(1.dp, if (isNow) pal.primary else if (done) pal.line2 else pal.line, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        Lang.dayName(dNum) + if (isNow) tr(" · Hôm nay", " · Today") else "",
                                        color = if (isNow) pal.onPrimary else if (done) pal.accent else pal.ink2,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (running != null) item(key = "then") {
                Muted(
                    if (defName.isNotEmpty()) tr("Sau đó: Chế độ mặc định · ", "Then: default mode · ") + defName
                    else tr("Sau đó: chưa chọn Chế độ mặc định, không chuông nào kêu", "Then: no default mode, no bells ring"),
                    Modifier.padding(start = 4.dp), size = 13,
                )
            }
            if (running == null && rest.isEmpty()) item(key = "empty") {
                Muted(
                    tr("Chưa có lịch khóa thiền nào. Bấm Thêm lịch mới để chọn khóa thiền và ngày nhập khóa.", "No courses scheduled yet. Tap New course to choose a course and its arrival day."),
                    Modifier.padding(vertical = 24.dp),
                )
            }
            var lastMonth = ""
            rest.forEach { i ->
                val d = LocalDate.ofEpochDay(i.first)
                val month = tr("Tháng %d/%d", "%d/%d").format(d.monthValue, d.year)
                if (month != lastMonth) {
                    lastMonth = month
                    item(key = "m$month") { SectionLabel(month) }
                }
                item(key = i.run.id) { CourseRow(i, past = false, onOpen = { onOpen(i.run.id) }, onDelete = { delete = i }) }
            }
            if (past.isNotEmpty()) {
                item(key = "pastToggle") {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { pastOpen = !pastOpen }
                            .padding(top = 12.dp, bottom = 4.dp).heightIn(min = 40.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tr("Khóa đã kết thúc (%d)", "Past courses (%d)").format(past.size), color = pal.ink2, fontSize = 13.5.sp)
                        Icon(
                            Ico.Down, if (pastOpen) tr("Thu gọn", "Collapse") else tr("Mở ra", "Expand"), tint = pal.ink2,
                            modifier = Modifier.padding(start = 4.dp).size(18.dp).rotate(if (pastOpen) 180f else 0f),
                        )
                    }
                }
                if (pastOpen) {
                    past.forEach { i -> item(key = "p${i.run.id}") { CourseRow(i, past = true, onOpen = {}, onDelete = { delete = i }) } }
                    item(key = "pastNote") {
                        Muted(tr("Khóa kết thúc hơn 6 tháng sẽ tự xóa khỏi lịch.", "Past courses older than 6 months are removed automatically."), size = 12)
                    }
                }
            }
        }
    }
    changeDay?.let { ChangeDayDialog(it, onDismiss = { changeDay = null }) }
    stop?.let { StopRunDialog(it, defName, onDismiss = { stop = null }) }
    delete?.let { i ->
        AppDialog(
            tr("Xóa lịch %s %s?", "Delete %s %s?").format(i.name, Courses.dm(i.zero)), { delete = null },
            confirm = tr("Xóa lịch", "Delete"), danger = true, dismiss = tr("Không xóa", "Keep"),
            onConfirm = {
                delete = null
                gate.require(Act.COURSE_DELETE, tr("Xóa lịch khóa thiền cần mật khẩu.", "Deleting a course needs the password.")) {
                    scope.launch(UiMain) { deleteRun(ctx, undo, i.run) }
                }
            },
        ) {
            Muted(
                if (i.state == Courses.DONE) tr("Khóa đã qua này sẽ bị xóa khỏi lịch.", "This past course will be removed from the schedule.")
                else tr("Khóa này sẽ không chạy vào những ngày đó nữa.", "The course will no longer run on those days."),
            )
        }
    }
    GateDialog(gate)
}

/** Một dòng khóa trong Lịch khóa thiền: khóa sắp tới có nút Sửa và Xóa; khóa đã qua chữ nhạt, chỉ có nút Xóa (mockup M9a). */
@Composable
private fun CourseRow(i: Courses.Info, past: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    SoftCard(onClick = if (past) null else onOpen) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(i.name, color = if (past) pal.ink2 else pal.ink, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
                Muted(
                    tr("%s → %s · %d ngày", "%s → %s · %d days").format(Courses.dm(i.first), Courses.dm(i.last), i.days) +
                        (if (i.run.endedAt > 0) tr(" · đã dừng sớm", " · stopped early") else ""), size = 13,
                )
            }
            if (!past) IconBtn(Ico.Edit, tr("Sửa lịch", "Edit course"), onOpen, size = 18.dp)
            IconBtn(Ico.Trash, tr("Xóa lịch", "Delete course"), onDelete, tint = pal.danger, size = 18.dp)
        }
    }
}

/** Xóa một lịch khóa (kể cả khóa đang chạy) và cho hoàn tác: khóa chạy tiếp đúng như trước. */
private suspend fun deleteRun(ctx: android.content.Context, undo: UndoState?, r: CourseRun) {
    val snap = Undo.snapRun(ctx, r)
    Courses.delete(ctx, r)
    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
    undo?.offer(UndoState.Item(tr("Đã xóa lịch %s", "Course %s deleted").format(Courses.runLabel(r.name)), undo = { Undo.restoreRun(ctx, snap) }))
}

/** Đổi ngày đang ở của khóa đang chạy. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun ChangeDayDialog(i: Courses.Info, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val total = i.days.coerceAtLeast((Courses.lastDay(i.run, i.program) - i.first + 1).toInt())
    var sel by remember { mutableIntStateOf(i.dayNow) }
    val newLast = Courses.today() - sel + i.firstNum + total - 1
    var conflict by remember { mutableStateOf<Courses.Clash?>(null) }
    MainEffect(sel) { conflict = if (sel == i.dayNow) null else Courses.changeDayConflict(ctx, i, sel) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = pal.card,
        title = { Text(tr("Đổi ngày hiện tại", "Change current day")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("${i.run.name} · ngày ${Courses.dm(Courses.today())} là Ngày ${i.dayNow}", "${i.run.name} · ${Courses.dm(Courses.today())} is Day ${i.dayNow}"))
                // Xếp chip xuống dòng như mockup để thấy đủ mọi ngày, không bị cắt ở mép.
                // Đánh số theo chương trình (có thể bắt đầu từ Ngày -1); bản v0.1.16 luôn đếm từ Ngày 0 nên lệch khi có Ngày -1.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (d in i.firstNum until i.firstNum + total) {
                        FilterChip(selected = sel == d, onClick = { sel = d }, label = { Text(tr("Ngày $d", "Day $d")) })
                    }
                }
                if (sel != i.dayNow) {
                    val diff = sel - i.dayNow
                    Text(
                        tr("Chọn Ngày $sel: từ ngày hiện tại chuông chạy theo Ngày $sel, khóa kết thúc ", "Choose Day $sel: from the current day bells follow Day $sel, the course ends ") +
                            (if (diff > 0) tr("sớm hơn $diff ngày", "$diff days earlier") else tr("muộn hơn ${-diff} ngày", "${-diff} days later")) + " (${Courses.dm(newLast)}).",
                    )
                }
                conflict?.let { ClashCard(it) }
            }
        },
        confirmButton = {
            Button(enabled = sel != i.dayNow && conflict == null, onClick = {
                gate.require(Act.COURSE_DAY, tr("Đổi ngày hiện tại của khóa cần mật khẩu.", "Changing the current day of a course needs the password.")) {
                    scope.launch(UiMain) {
                        conflict = Courses.changeDayConflict(ctx, i, sel)
                        if (conflict != null) return@launch
                        Courses.changeDay(ctx, i.run, sel)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onDismiss()
                    }
                }
            }) { Text(tr("Đổi sang Ngày $sel", "Switch to Day $sel")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) } },
    )
    GateDialog(gate)
}

/** Dừng khóa đang chạy. */
@Composable
fun StopRunDialog(i: Courses.Info, defName: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val undo = LocalUndo.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Dừng ${i.run.name}?", "Stop ${i.run.name}?")) },
        text = {
            Text(
                if (defName.isNotEmpty()) tr("Các chuông còn lại của khóa sẽ không kêu nữa. App về Chế độ mặc định: $defName, từ chuông kế tiếp.", "The remaining bells of the course will not ring. The app returns to the default mode: $defName, from the next bell.")
                else tr("Các chuông còn lại của khóa sẽ không kêu nữa. Chưa đặt Chế độ mặc định nên sau đó không có chuông nào.", "The remaining bells of the course will not ring. No default mode is set, so no bells will ring after that."),
            )
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    gate.require(Act.COURSE_STOP, tr("Dừng khóa cần mật khẩu.", "Stopping a course needs the password.")) {
                        scope.launch(UiMain) {
                            // Rà soát thu5, B5: dừng nhầm thì Hoàn tác, khóa chạy tiếp đúng như trước.
                            val snap = Undo.snapRun(ctx, i.run)
                            Courses.stop(ctx, i.run)
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                            undo?.offer(UndoState.Item(tr("Đã dừng khóa %s", "Course %s stopped").format(Courses.runLabel(i.run.name)), undo = { Undo.restoreStoppedRun(ctx, snap) }))
                            onDismiss()
                        }
                    }
                },
            ) { Text(tr("Dừng khóa", "Stop course")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Không dừng", "Keep running")) } },
    )
    GateDialog(gate)
}

@OptIn(ExperimentalMaterial3Api::class)
/** Thêm hoặc sửa một lịch khóa thiền. Ngày khai giảng là Ngày 0; chọn hôm nay hoặc ngày đã qua thì hỏi lại rồi chạy luôn. */
@Composable
fun AddRunScreen(runId: Long, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val programs by db.programs().observeAll().collectAsState(emptyList(), UiMain)
    val allBells by db.bells().observeAll().collectAsState(emptyList(), UiMain)
    val courses = programs.filter { it.isCourse }
    var run by remember { mutableStateOf<CourseRun?>(null) }
    var programId by remember { mutableLongStateOf(0L) }
    var start by remember { mutableLongStateOf(Courses.today() + 1) }
    var remind by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(runId == 0L) }
    MainEffect(runId) {
        if (runId > 0) db.runs().get(runId)?.let { r -> run = r; programId = r.programId; start = r.startDay; remind = r.remind }
        loaded = true
    }
    MainEffect(courses) { if (programId == 0L) courses.firstOrNull()?.let { programId = it.id } }
    val prog: Program? = courses.firstOrNull { it.id == programId }
    val range = prog?.let { Courses.range(it, start) } ?: (start..start)
    val first = range.first
    val last = range.last
    val today = Courses.today()
    // Mục 6 (bản 1.3.1): chung một ngày ở chỗ nối với khóa khác thì được nếu chuông không trùng.
    var clash by remember { mutableStateOf<Courses.Clash?>(null) }
    MainEffect(programId, start, prog) { clash = Courses.clash(ctx, prog, first, last, exceptId = runId) }
    val overlap = clash?.takeIf { it.kind != Courses.SHARE }
    var pickDate by remember { mutableStateOf(false) }
    var pickProg by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var askPast by remember { mutableStateOf(false) }
    var askLeave by remember { mutableStateOf(false) }
    // Sửa lịch đã có mà đổi gì đó rồi bấm quay lại: hỏi trước khi bỏ thay đổi.
    val dirty = run?.let { it.programId != programId || it.startDay != start || it.remind != remind } == true
    val leave = { if (dirty) askLeave = true else onBack() }
    BackHandler(enabled = dirty) { askLeave = true }
    // Bước 10: app là màn hình chính, đang sửa dở mà bấm Home thì hỏi như khi bấm Quay lại; Bỏ thay đổi thì về Hôm nay.
    var leaveTo by remember { mutableStateOf<(() -> Unit)?>(null) }
    if (dirty) DisposableEffect(Unit) {
        HomeMode.guard.value = { go -> leaveTo = go; askLeave = true }
        onDispose { HomeMode.guard.value = null }
    }

    val gate = rememberGate()
    val undo = LocalUndo.current
    fun saveNow() = scope.launch(UiMain) {
        val r = run
        if (r == null) Courses.add(ctx, programId, start, remind)
        else Courses.update(ctx, r.copy(programId = programId, name = prog!!.name, startDay = start, remind = remind, remindSent = false))
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        onBack()
    }
    fun save() = gate.require(Act.COURSE_SCHEDULE, tr("Xếp lịch hoặc sửa lịch khóa thiền cần mật khẩu.", "Scheduling or editing a course needs the password.")) { saveNow() }

    // Nền trắng như mockup; màu be chỉ cho các ô chọn, khung thông tin và dòng công tắc.
    PageScaffold(if (runId > 0) tr("Sửa lịch khóa thiền", "Edit course") else tr("Thêm lịch khóa thiền", "Add course"), leave, bg = pal.bg) {
        if (!loaded) return@PageScaffold
        FieldTitle(tr("Chương trình chuông", "Bell program"))
        if (courses.isEmpty()) {
            WarnCard(tr("Chưa có chương trình nào bật Dùng cho khóa thiền. Vào Chương trình chuông, mở một chương trình và bật mục này.",
                "No program has Use for courses on yet. Open a program in Bell programs and turn it on."), tr("Đóng", "Close"), onBack)
            return@PageScaffold
        }
        PickCard(prog?.label ?: tr("Chọn khóa thiền", "Choose a course"), prog?.let { courseLine(it) }) { pickProg = true }

        FieldTitle(tr("Ngày nhập khóa (Ngày 0)", "Arrival day (Day 0)"))
        PickCard(Courses.longDate(start), null) { pickDate = true }
        if (prog != null && first < start) Muted(
            tr("Bắt đầu chuông: %s (%s)", "Bells start: %s (%s)").format(Lang.shortWeekDate(java.time.LocalDate.ofEpochDay(first)), prog.dayName(0)), size = 13,
        )
        clash?.let { ClashCard(it) }
        if (last < today) ErrorCard(tr("Khóa này đã kết thúc. Chọn ngày khác.", "This course has ended. Choose another date."))
        SettingGroup(null, bg = pal.card) {
            SettingRow(
                Ico.Bell, tr("Nhắc trước khi khóa bắt đầu", "Remind before the course starts"),
                sub = tr("1 ngày trước · 20:00 · %s", "1 day before · 20:00 · %s").format(Lang.longWeekDate(java.time.LocalDate.ofEpochDay(first - 1))),
                trailing = { AppSwitch(remind, { remind = it }) },
            )
        }
        Spacer(Modifier.height(4.dp))
        PrimaryButton(tr("Lưu", "Save"), { if (first <= today) askPast = true else save() }, enabled = prog != null && overlap == null && last >= today)
        if (run != null) PrimaryButton(tr("Xóa lịch này", "Delete this course"), { askDelete = true }, danger = true)
    }

    if (pickProg) {
        var sel by remember { mutableLongStateOf(programId) }
        AppDialog(tr("Chọn khóa thiền", "Choose a course"), { pickProg = false }, confirm = tr("Chọn", "Choose"), onConfirm = { programId = sel; pickProg = false }) {
            Muted(tr("Chương trình dùng cho khóa thiền", "Programs used for courses"), size = 13)
            courses.forEach { p -> RadioCard(p.id == sel, p.label, programSub(p, allBells.filter { it.programId == p.id })) { sel = p.id } }
        }
    }
    GateDialog(gate)
    if (askLeave) AppDialog(
        tr("Bỏ thay đổi?", "Discard changes?"), { askLeave = false; leaveTo = null },
        confirm = tr("Bỏ thay đổi", "Discard"), dismiss = tr("Ở lại sửa", "Keep editing"), danger = true,
        onConfirm = { askLeave = false; val go = leaveTo; leaveTo = null; (go ?: onBack)() },
    ) { Muted(tr("Lịch khóa thiền chưa được lưu.", "The course has not been saved.")) }
    if (askPast && prog != null) {
        val n = Lang.dayName(prog.num((today - first).toInt()))
        AppDialog(
            if (start < today) tr("Khóa bắt đầu từ ngày đã qua", "Course started in the past") else tr("Khóa bắt đầu từ ngày hiện tại", "Course starts on the current day"), { askPast = false },
            confirm = tr("Đúng, lưu lịch", "Yes, save"), dismiss = tr("Chọn lại", "Choose again"),
            onConfirm = { askPast = false; save() },
        ) {
            Text(
                if (start == today) tr("Bắt đầu từ ngày hiện tại (%s), là %s của %s.", "Starts on the current day (%s), which is %s of %s.").format(Courses.longDate(today), n, prog.label)
                else tr("Bắt đầu từ %s. Ngày hiện tại (%s) là %s của %s.", "Starts %s. The current day (%s) is %s of %s.").format(Courses.longDate(start), Courses.longDate(today), n, prog.label),
                color = pal.ink,
            )
            Muted(tr("Chuông theo %s ngay từ chuông kế tiếp. Các chuông đã qua sẽ không kêu lại.", "Bells follow %s from the next bell. Past bells do not ring again.").format(n))
        }
    }
    if (pickDate) {
        val st = rememberDatePickerState(initialSelectedDateMillis = LocalDate.ofEpochDay(start).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { start = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }
                    pickDate = false
                }) { Text(tr("Chọn", "Choose")) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text(tr("Hủy", "Cancel")) } },
        ) { DatePicker(state = st, title = { Text(tr("Chọn ngày nhập khóa", "Choose the arrival day"), Modifier.padding(start = 24.dp, top = 16.dp)) }) }
    }
    if (askDelete) {
        val r = run
        AppDialog(
            tr("Xóa lịch %s %s?", "Delete %s %s?").format(Courses.runLabel(r?.name.orEmpty()), Courses.dm(start)), { askDelete = false },
            confirm = tr("Xóa lịch", "Delete"), danger = true, dismiss = tr("Không xóa", "Keep"),
            onConfirm = {
                askDelete = false
                if (r != null) gate.require(Act.COURSE_DELETE, tr("Xóa lịch khóa thiền cần mật khẩu.", "Deleting a course needs the password.")) {
                    scope.launch(UiMain) {
                        deleteRun(ctx, undo, r)
                        onBack()
                    }
                }
            },
        ) { Muted(tr("Khóa này sẽ không chạy vào những ngày đó nữa.", "The course will no longer run on those days.")) }
    }
}

/** "12 ngày · Khóa thiền", có Ngày -1 thì "13 ngày, từ Ngày -1 · Khóa thiền". */
private fun courseLine(p: Program): String =
    if (p.firstNum < 0) tr("%d ngày, từ %s · Khóa thiền", "%d days, from %s · Course").format(p.dayCount, p.dayName(0))
    else tr("%d ngày · Khóa thiền", "%d days · Course").format(p.dayCount)

/** Khoảng ngày của một khóa: năm chỉ hiện khi khác năm nay hoặc khóa bắc qua hai năm, ví dụ 21/12 - 02/01/2027. */
private fun rangeText(first: Long, last: Long): String {
    val a = java.time.LocalDate.ofEpochDay(first)
    val b = java.time.LocalDate.ofEpochDay(last)
    val sameYear = a.year == b.year
    return (if (sameYear) Lang.dmNum(a) else Lang.dmyNum(a)) + " - " + (if (sameYear && b.year == java.time.LocalDate.now().year) Lang.dmNum(b) else Lang.dmyNum(b))
}

/**
 * Mục 6 (bản 1.3.1, mockup M2): chung ngày với khóa khác. Chung một ngày ở chỗ nối, chuông không trùng: dòng báo, vẫn lưu được.
 * Trùng chuông, hoặc chung từ 2 ngày: thẻ đỏ, không lưu được.
 */
@Composable
internal fun ClashCard(c: Courses.Clash) {
    val o = c.other
    val range = rangeText(o.first, o.last)
    when (c.kind) {
        Courses.SHARE -> InfoCard(
            if (c.otherEarlier) tr("Ngày %s chung với %s (%s): khóa đó kêu đến %s, khóa này kêu từ %s.", "Shares %s with %s (%s): that course rings until %s, this one from %s.")
                .format(Courses.dm(c.day), o.name, range, Courses.hhmm(c.until), Courses.hhmm(c.from))
            else tr("Ngày %s chung với %s (%s): khóa này kêu đến %s, khóa đó kêu từ %s.", "Shares %s with %s (%s): this course rings until %s, that one from %s.")
                .format(Courses.dm(c.day), o.name, range, Courses.hhmm(c.until), Courses.hhmm(c.from)),
        )
        Courses.BELLS -> {
            val e = c.earlierBell!!
            val l = c.laterBell!!
            val (eOwner, lOwner) = if (c.otherEarlier) tr("khóa đó", "its") to tr("khóa này", "this course's") else tr("khóa này", "this course's") to tr("khóa đó", "its")
            ErrorCard(
                tr("Trùng chuông với %s (%s) ở ngày %s: chuông %s %s của %s chưa xong thì chuông %s %s của %s đã kêu. Hai khóa chỉ được chung một ngày khi chuông của khóa trước xong trước chuông đầu tiên của khóa sau.",
                    "Overlaps the bells of %s (%s) on %s: %s %s %s bell is not over when %s %s %s bell rings. Two courses can share a day only if the earlier course's bells end before the later course's first bell.")
                    .let { f ->
                        if (vn.chuongthien.app.Lang.en) f.format(o.name, range, Courses.dm(c.day), eOwner, e.hhmm(), e.name, lOwner, l.hhmm(), l.name)
                        else f.format(o.name, range, Courses.dm(c.day), e.hhmm(), e.name, eOwner, l.hhmm(), l.name, lOwner)
                    },
            )
        }
        else -> ErrorCard(
            tr("Trùng lịch %s (%s). Hai khóa chỉ được chung một ngày, ở ngày cuối của khóa trước. Vui lòng chọn ngày khác hoặc sửa lịch cũ.",
                "Overlaps %s (%s). Two courses can share only one day, the last day of the earlier course. Choose another date or edit the existing course.")
                .format(o.name, range),
        )
    }
}

/** Thẻ lỗi đỏ, luôn hiện thẳng (không giấu sau nút ?). */
@Composable
private fun ErrorCard(text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.dangerBg).border(1.dp, pal.dangerLine, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Ico.Warn, null, tint = pal.dangerInk, modifier = Modifier.size(20.dp))
        Text(text, Modifier.weight(1f).padding(start = 10.dp), color = pal.dangerInk, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FieldTitle(t: String) = Text(t, Modifier.padding(start = 2.dp, top = 6.dp), color = pal.ink2, fontSize = 12.5.sp)

/** Ô chọn dạng thẻ: chữ đậm, dòng phụ, mũi tên xuống. */
@Composable
private fun PickCard(title: String, sub: String?, onClick: () -> Unit) {
    SoftCard(onClick = onClick) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                if (sub != null) Muted(sub, size = 13)
            }
            Icon(Ico.Down, null, tint = pal.ink3)
        }
    }
}

/** Bắt đầu khóa thiền ngay hôm nay (không qua Lịch khóa thiền): chọn chương trình và hôm nay là ngày nào của khóa. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartCourseScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val programs by db.programs().observeAll().collectAsState(emptyList(), UiMain)
    val allBells by db.bells().observeAll().collectAsState(emptyList(), UiMain)
    val courses = programs.filter { it.isCourse }
    var programId by rememberSaveable { mutableLongStateOf(0L) }
    var index by rememberSaveable { mutableIntStateOf(-1) }
    MainEffect(courses) { if (courses.none { it.id == programId }) courses.firstOrNull()?.let { programId = it.id; index = -1 } }
    val p = courses.firstOrNull { it.id == programId }
    val idx = if (p == null) 0 else (if (index < 0) p.startIndex else index).coerceIn(0, p.dayCount - 1)
    val today = Courses.today()
    val first = today - idx
    val last = first + (p?.dayCount ?: 1) - 1
    val zero = first + (p?.startIndex ?: 0)
    var clash by remember { mutableStateOf<Courses.Clash?>(null) }
    MainEffect(programId, idx, p) { clash = if (p == null) null else Courses.clash(ctx, p, first, last) }
    val overlap = clash?.takeIf { it.kind != Courses.SHARE }
    var pickProg by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var otherDay by rememberSaveable { mutableStateOf(false) }

    PageScaffold(tr("Bắt đầu khóa thiền", "Start a course"), onBack) {
        if (courses.isEmpty()) {
            WarnCard(tr("Chưa có chương trình nào bật Dùng cho khóa thiền. Vào Chương trình chuông, mở một chương trình và bật mục này.",
                "No program has Use for courses on yet. Open a program in Bell programs and turn it on."), tr("Đóng", "Close"), onBack)
            return@PageScaffold
        }
        FieldTitle(tr("Chương trình chuông", "Bell program"))
        PickCard(p?.label ?: tr("Chọn khóa thiền", "Choose a course"), p?.let { courseLine(it) }) { pickProg = true }
        if (p != null) {
            // Mockup B1, B1a, B1b (anh duyệt 16/12): mặc định hôm nay là ngày bắt đầu khóa; chọn ngày khác thu gọn
            // thành một dòng chữ nhỏ có dấu ?, bấm mới xổ ra các ngày.
            Text(
                if (idx == p.startIndex) tr("Ngày hiện tại là %s (ngày nhập khóa): %s.", "The current day is %s (the arrival day): %s.").format(p.dayName(idx), Courses.longDate(today))
                else tr("Ngày hiện tại là %s của khóa. Ngày nhập khóa (%s): %s", "The current day is %s of the course. Arrival day (%s): %s").format(p.dayName(idx), Lang.dayName(0), Courses.longDate(zero)) +
                    when { zero == today + 1 -> tr(", ngày mai.", ", tomorrow."); else -> "." },
                color = pal.ink, fontSize = 14.sp,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { otherDay = !otherDay }.padding(vertical = 8.dp, horizontal = 2.dp).testTag("other-day"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Chọn ngày khác của khóa", "Choose another day of the course"), color = pal.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Icon(Ico.Down, null, Modifier.padding(start = 4.dp).size(18.dp).rotate(if (otherDay) 180f else 0f), tint = pal.accent)
                }
                HelpButton(tr("Chọn ngày khác của khóa", "Choose another day of the course"), tr(
                    "Dùng khi cài app lúc khóa đã bắt đầu (ví dụ đang ở Ngày 3).\nChọn ngày hiện tại là ngày thứ mấy của khóa; app tự tính ngày nhập khóa và chạy chuông theo đó.",
                    "Use this when the course has already started, for example the app is installed on day 3.\nChoose which day of the course the current day is; the app works out the arrival day and rings from there."), guide = 4)
            }
            if (otherDay) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until p.dayCount).forEach { d ->
                    FilterChip(selected = d == idx, onClick = { index = d }, label = { Text(p.dayName(d)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = pal.primary, selectedLabelColor = pal.onPrimary))
                }
            }
            clash?.let { ClashCard(it) }
            PrimaryButton(tr("Bắt đầu khóa", "Start course"), { confirm = true }, enabled = overlap == null)
        }
    }
    if (pickProg) {
        var sel by remember { mutableLongStateOf(programId) }
        AppDialog(tr("Chọn khóa thiền", "Choose a course"), { pickProg = false }, confirm = tr("Chọn", "Choose"), onConfirm = { programId = sel; index = -1; pickProg = false }) {
            Muted(tr("Chương trình dùng cho khóa thiền", "Programs used for courses"), size = 13)
            courses.forEach { c -> RadioCard(c.id == sel, c.label, programSub(c, allBells.filter { it.programId == c.id })) { sel = c.id } }
        }
    }
    GateDialog(gate)
    if (confirm && p != null) {
        val n = p.dayName(idx)
        AppDialog(tr("Bắt đầu %s?", "Start %s?").format(p.label), { confirm = false }, confirm = tr("Bắt đầu", "Start"), onConfirm = {
            confirm = false
            gate.require(Act.COURSE_SCHEDULE, tr("Bắt đầu khóa cần mật khẩu.", "Starting a course needs the password.")) {
                scope.launch(UiMain) {
                    Courses.startNow(ctx, p.id, p.num(idx))
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    onBack()
                }
            }
        }) {
            Text(tr("Bắt đầu từ ngày hiện tại (%s), là %s của %s.", "Starts on the current day (%s), which is %s of %s.").format(Courses.longDate(today), n, p.label), color = pal.ink)
            Muted(tr("Chuông chạy theo %s từ chuông kế tiếp. Chế độ mặc định tạm dừng đến hết khóa.", "Bells follow %s from the next bell. The default mode pauses until the course ends.").format(n))
        }
    }
}
