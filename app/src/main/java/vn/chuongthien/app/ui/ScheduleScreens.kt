package vn.chuongthien.app.ui

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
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
fun ScheduleScreen(
    openDrawer: () -> Unit, onAdd: () -> Unit, onOpen: (Long) -> Unit, header: (@Composable () -> Unit)? = null,
    onPickDay: ((Long) -> Unit)? = null, onStartNow: (() -> Unit)? = null,
) {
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
    // Mẫu 49 (B6): mỗi lần mở màn, lịch tháng đều thu gọn.
    var calOpen by remember { mutableStateOf(false) }
    var stop by remember { mutableStateOf<Courses.Info?>(null) }
    var delete by remember { mutableStateOf<Courses.Info?>(null) }

    Scaffold(
        containerColor = pal.bg,
        topBar = { header?.invoke() ?: TopBar(tr("Lịch khóa thiền", "Course schedule"), help = scheduleHelp(), guide = 4) },
        floatingActionButton = { AddFab(tr("Xếp khóa thiền", "Schedule a course"), onAdd) },
    ) { pad ->
        val past = infos.filter { it.state == Courses.DONE }.reversed()
        val running = infos.firstOrNull { it.live }
        // Mục T (1.6b): ngày chuẩn bị (trước Ngày 0) chưa tính là đang chạy.
        val rest = infos.filter { it.state == Courses.UPCOMING || it.prep }
        val runCard: @Composable (Courses.Info) -> Unit = { i -> RunCard(i, onDay = { changeDay = i }, onStop = { stop = i }) }
        BoxWithConstraints(Modifier.fillMaxSize().padding(pad)) {
        // Mẫu 49 (B7): khóa đang chạy đứng yên, danh sách trôi bên dưới. Màn thấp hay chữ quá to thì thẻ trôi theo để còn chỗ xem.
        val pin = running != null && maxHeight >= 300.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale
        Column(Modifier.fillMaxSize()) {
        if (running != null && pin) {
            Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 8.dp)) { runCard(running) }
            HorizontalDivider(color = pal.line)
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = if (pin) 6.dp else 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (running != null && !pin) item(key = "run") { runCard(running) }
            if (running != null) item(key = "then") {
                Muted(
                    if (defName.isNotEmpty()) tr("Sau đó: Chế độ mặc định · ", "Then: default mode · ") + defName
                    else tr("Sau đó: chưa chọn Chế độ mặc định, không chuông nào kêu", "Then: no default mode, no bells ring"),
                    Modifier.padding(start = 4.dp), size = 13,
                )
            }
            if (running == null && onStartNow != null) item(key = "startNow") {
                OutlineButton(tr("Bắt đầu khóa thiền ngay hôm nay", "Start a course today"), onStartNow, icon = Ico.Play)
            }
            if (running == null && rest.isEmpty()) item(key = "empty") {
                Muted(
                    tr("Chưa có lịch khóa thiền nào. Bấm nút + để chọn khóa thiền và ngày nhập khóa.", "No courses scheduled yet. Tap + to choose a course and its arrival day."),
                    Modifier.padding(vertical = 24.dp),
                )
            }
            item(key = "calToggle") {
                StatusLine(tr("Lịch tháng", "Month calendar"), if (calOpen) tr("Ẩn", "Hide") else tr("Hiện", "Show"), Modifier.padding(horizontal = 6.dp).testTag("cal-toggle")) { calOpen = !calOpen }
            }
            if (calOpen) item(key = "cal") {
                MonthCalendar(infos.map { CalRun(it.shownFirst, it.last, it.live) }, onPick = { d ->
                    val hit = infos.firstOrNull { d in it.shownFirst..it.last }
                    when {
                        hit == null -> if (d >= Courses.today()) (onPickDay ?: { onAdd() })(d)
                        hit.state == Courses.UPCOMING || hit.prep -> onOpen(hit.run.id)
                        hit.live -> changeDay = hit
                    }
                }, modifier = Modifier.padding(top = 4.dp))
            }
            if (calOpen) item(key = "calNote") { Muted(tr("Chạm một ngày trống để xếp khóa từ ngày đó.", "Tap a free day to schedule a course from that day."), Modifier.padding(horizontal = 6.dp), size = 13) }
            var lastMonth = ""
            rest.forEach { i ->
                val d = LocalDate.ofEpochDay(i.shownFirst)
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

/** Khóa đang chạy (mẫu 49.1): gọn, hai nút đều mở bảng hỏi lại nên bấm nhầm không đổi gì. */
@Composable
private fun RunCard(i: Courses.Info, onDay: () -> Unit, onStop: () -> Unit) {
    SoftCard(highlight = true) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(i.name, Modifier.weight(1f).padding(end = 8.dp), color = pal.title, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold)
                Badge(tr("Đang diễn ra", "Running now"), good = true)
            }
            val sameYear = LocalDate.ofEpochDay(i.shownFirst).year == LocalDate.ofEpochDay(i.last).year
            Muted(tr("Hôm nay là %s · %s → %s", "Today is %s · %s → %s").format(Lang.dayName(i.dayNow), if (sameYear) Courses.dm(i.shownFirst) else Courses.dmy(i.shownFirst), Courses.dmy(i.last)), size = 13)
            val n = (i.last - i.shownFirst + 1).toInt().coerceAtLeast(1)
            RunSegments(n, (Courses.today() - i.shownFirst).toInt().coerceIn(0, n - 1))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton(tr("Đổi ngày", "Change day"), onDay, Modifier.weight(1f))
                OutlineButton(tr("Dừng khóa", "Stop course"), onStop, Modifier.weight(1f), danger = true)
            }
        }
    }
}

/** Một dòng khóa trong Lịch khóa thiền: khóa sắp tới có nút Sửa và Xóa; khóa đã qua chữ nhạt, chỉ có nút Xóa (mockup M9a). */
@Composable
private fun CourseRow(i: Courses.Info, past: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    SoftCard(onClick = if (past) null else onOpen) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(i.name, color = if (past) pal.ink2 else pal.ink, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
                Muted(
                    tr("%s → %s · %d ngày", "%s → %s · %d days").format(Courses.dmy(i.shownFirst), Courses.dmy(i.last), i.last - i.shownFirst + 1) +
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
    val undo = LocalUndo.current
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
                        undo?.offer(UndoState.Item(tr("Đã đổi sang Ngày %d", "Switched to Day %d").format(sel), undo = { Undo.restoreDay(ctx, i.run) }))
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
fun AddRunScreen(runId: Long, onBack: () -> Unit, startDay: Long = 0) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val programs by db.programs().observeAll().collectAsState(emptyList(), UiMain)
    val allBells by db.bells().observeAll().collectAsState(emptyList(), UiMain)
    val courses = programs.filter { it.isCourse }
    var run by remember { mutableStateOf<CourseRun?>(null) }
    var programId by remember { mutableLongStateOf(0L) }
    var start by remember { mutableLongStateOf(if (startDay > 0) startDay else Courses.today() + 1) }
    var remind by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(runId == 0L) }
    // Mục Q (1.6b): ô gõ ngày, bắt buộc có năm; chạm lịch thì ô đổi theo.
    var dateText by remember { mutableStateOf(TextFieldValue(Lang.dmyNum(LocalDate.ofEpochDay(start)))) }
    val typed = DateInput.parse(dateText.text)
    fun setDay(d: Long) { start = d; dateText = Lang.dmyNum(LocalDate.ofEpochDay(d)).let { TextFieldValue(it, TextRange(it.length)) } }
    MainEffect(runId) {
        if (runId > 0) db.runs().get(runId)?.let { r -> run = r; programId = r.programId; setDay(r.startDay); remind = r.remind }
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
    // Mục AK (1.6b): trùng chuông ở ngày nối thì đề nghị bỏ các chuông đầu của khóa sau, bấm Lưu mới hỏi.
    var offers by remember { mutableStateOf<List<Courses.Cut>>(emptyList()) }
    var askCut by remember { mutableStateOf(false) }
    MainEffect(programId, start, prog, run) {
        val own = run?.takeIf { it.programId == programId }?.let { Courses.cutOf(it, first) } ?: 0
        val c = Courses.clash(ctx, prog, first, last, exceptId = runId, cut = own)
        offers = if (c?.kind == Courses.BELLS && prog != null) Courses.cuts(ctx, prog, first, last, exceptId = runId, cut = own).orEmpty() else emptyList()
        clash = c
    }
    val overlap = clash?.takeIf { it.kind != Courses.SHARE && offers.isEmpty() }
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
        // Mốc bỏ chuông đầu (mục AK) ghi vào lịch của khóa sau; đổi sang mẫu khác thì mốc cũ hết hiệu lực.
        val base = (r ?: CourseRun(programId = programId, name = "", startDay = start)).let { if (it.programId == programId) it else it.copy(meta = "") }
        val mine = offers.firstOrNull { it.otherRun == null }?.let { Courses.withCut(base, first, it.from) } ?: base
        Courses.applyCuts(ctx, offers)
        if (r == null) Courses.add(ctx, programId, start, remind, mine.meta)
        else Courses.update(ctx, mine.copy(programId = programId, name = prog!!.name, startDay = start, remind = remind, remindSent = false))
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        SoundAsk.ask(ctx, programId)
        onBack()
    }
    fun save() = gate.require(Act.COURSE_SCHEDULE, tr("Xếp lịch hoặc sửa lịch khóa thiền cần mật khẩu.", "Scheduling or editing a course needs the password.")) { saveNow() }

    var others by remember { mutableStateOf<List<CalRun>>(emptyList()) }
    MainEffect(runId) { others = Courses.list(ctx).filter { it.run.id != runId && it.state != Courses.DONE }.map { CalRun(it.shownFirst, it.last, false) } }
    val next = { if (first <= today) askPast = true else save() }
    SheetPage(if (runId > 0) tr("Sửa lịch khóa thiền", "Edit course") else tr("Xếp khóa thiền", "Schedule a course"), { leave() }, footer = {
        if (loaded && courses.isNotEmpty()) {
            if (run != null) PrimaryButton(tr("Xóa lịch này", "Delete this course"), { askDelete = true }, danger = true)
            PrimaryButton(tr("Lưu", "Save"), { if (offers.isNotEmpty()) askCut = true else next() }, enabled = prog != null && typed is DateInput.Ok && overlap == null && last >= today)
        }
    }) {
        if (!loaded) return@SheetPage
        FieldTitle(tr("Chương trình chuông", "Bell program"))
        if (courses.isEmpty()) {
            WarnCard(tr("Chưa có chương trình nào bật Dùng cho khóa thiền. Vào Khóa thiền › Mẫu khóa, mở một mẫu và bật mục này.",
                "No program has Use for courses on yet. Open a template in Courses › Templates and turn it on."), tr("Đóng", "Close"), onBack)
            return@SheetPage
        }
        PickCard(prog?.label ?: tr("Chọn khóa thiền", "Choose a course"), prog?.let { courseLine(it) }) { pickProg = true }
        val need = rememberNeed(prog)
        if (prog != null && need != null) NeedCard(prog, need, first)

        DateField(if (prog?.dayCount == 1) tr("Ngày nhập khóa", "Arrival day") else tr("Ngày nhập khóa (Ngày 0)", "Arrival day (Day 0)"), dateText,
            onChange = { v ->
                val t = DateInput.format(dateText.text, v.text)
                dateText = if (t == v.text) v else TextFieldValue(t, TextRange(t.length))
                (DateInput.parse(t) as? DateInput.Ok)?.let { start = it.day.toEpochDay() }
            },
            onDone = { (DateInput.parse(dateText.text) as? DateInput.Ok)?.let { setDay(it.day.toEpochDay()) } })
        val dateMsg = DateInput.message(typed)
        if (dateMsg != null) Text(dateMsg, Modifier.padding(horizontal = 4.dp), color = pal.danger, fontSize = 14.sp)
        else Text(
            Lang.longWeekDate(LocalDate.ofEpochDay(start)) + if (last > start) tr(", xong khóa %s", ", ends %s").format(Lang.dmyNum(LocalDate.ofEpochDay(last))) else tr(", xong trong ngày", ", ends the same day"),
            Modifier.padding(horizontal = 4.dp), color = pal.ink, fontSize = 14.sp,
        )
        if (dateMsg == null) offers.forEach { InfoCard(offerText(it, tr("Lưu", "Save")), icon = Ico.Info) }
        MonthCalendar(
            if (dateMsg == null) others + CalRun(start, last, now = false, preview = true, shareOk = overlap == null) else others,
            onPick = { setDay(it) }, start = LocalDate.ofEpochDay(start), key = LocalDate.ofEpochDay(start).let { it.year * 12 + it.monthValue },
        )
        if (dateMsg == null && prog != null && first < start) Muted(
            tr("Bắt đầu chuông: %s (%s)", "Bells start: %s (%s)").format(Lang.shortWeekDate(java.time.LocalDate.ofEpochDay(first)), prog.dayName(0)), size = 13,
        )
        if (dateMsg == null) clash?.takeIf { offers.isEmpty() }?.let { ClashCard(it) }
        if (dateMsg == null && last < today) ErrorCard(tr("Khóa này đã kết thúc. Chọn ngày khác.", "This course has ended. Choose another date."))
        SettingGroup(null, bg = pal.card) {
            SettingRow(
                Ico.Bell, tr("Nhắc trước khi khóa bắt đầu", "Remind before the course starts"),
                sub = tr("1 ngày trước · 20:00 · %s", "1 day before · 20:00 · %s").format(Lang.longWeekDate(java.time.LocalDate.ofEpochDay(first - 1))),
                trailing = { AppSwitch(remind, { remind = it }) },
            )
        }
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
    if (askCut && offers.isNotEmpty()) CutSheet(offers, tr("Bỏ %d chuông và lưu", "Skip %d bells and save"), onDismiss = { askCut = false }) { askCut = false; next() }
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
                        if (vn.chuongthien.app.Lang.en) f.format(o.name, range, Courses.dm(c.day), eOwner, e.hhmm(), e.shownName, lOwner, l.hhmm(), l.shownName)
                        else f.format(o.name, range, Courses.dm(c.day), e.hhmm(), e.shownName, eOwner, l.hhmm(), l.shownName, lOwner)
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

/** Mục AK (mẫu 29.1): báo trước rằng bấm [button] thì app hỏi bỏ các chuông đầu bị trùng. */
private fun offerText(c: Courses.Cut, button: String) =
    tr("Ngày %s cũng là %s của %s. Bấm %s, app hỏi bỏ %d chuông đầu bị trùng của %s.", "%s is also %s of %s. Tap %s and the app asks to skip the first %d overlapping bells of %s.")
        .format(Courses.dm(c.day), c.earlierDay, c.earlierName, button, c.dropped.size, c.laterName)

/** Mục AK (mẫu 29.2): hỏi bỏ các chuông đầu bị trùng của khóa sau; mẫu khóa giữ nguyên. [button] có chỗ điền số chuông. */
@Composable
internal fun CutSheet(cuts: List<Courses.Cut>, button: String, onDismiss: () -> Unit, onOk: () -> Unit) {
    val n = cuts.sumOf { it.dropped.size }
    AppSheet(tr("Bỏ %d chuông đầu bị trùng?", "Skip the first %d overlapping bells?").format(n), onDismiss, footer = {
        PrimaryButton(button.format(n), onOk)
        OutlineButton(tr("Chọn ngày khác", "Choose another date"), onDismiss)
    }) {
        cuts.forEach { c ->
            Muted(
                tr("%s cũng là %s của %s, đã có chuông %s.", "%s is also %s of %s, which already has bells at %s.")
                    .format(Lang.longWeekDate(LocalDate.ofEpochDay(c.day)), c.earlierDay, c.earlierName, c.earlierBells.joinToString(", ") { it.hhmm() }), size = 14,
            )
            SectionLabel(tr("%s sẽ bỏ", "%s will skip").format(c.laterName))
            SoftCard {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    c.dropped.forEach { b ->
                        Row(Modifier.padding(vertical = 7.dp)) {
                            Text(b.hhmm(), Modifier.width(70.dp), color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(b.shownName, color = pal.ink, fontSize = 15.sp)
                        }
                    }
                }
            }
            Muted(tr("%s kêu từ %s. Chỉ bỏ ở lần xếp này, mẫu khóa giữ nguyên.", "%s rings from %s. This applies to this course only; the template stays the same.")
                .format(c.laterName, Courses.hhmm(c.from)), size = 14)
        }
    }
}

/** Ô gõ ngày nhập khóa (mẫu 21.2): bàn phím số, rời ô hoặc bấm Xong thì viết lại đủ dd/MM/yyyy. */
@Composable
private fun DateField(label: String, value: TextFieldValue, onChange: (TextFieldValue) -> Unit, onDone: () -> Unit) {
    var had by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    SoftCard {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Muted(label, size = 13)
            androidx.compose.foundation.text.BasicTextField(
                value, onChange,
                Modifier.fillMaxWidth().padding(top = 2.dp).testTag("start-date").onFocusChanged { if (had && !it.isFocused) onDone(); had = it.isFocused },
                textStyle = androidx.compose.ui.text.TextStyle(color = pal.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                singleLine = true, cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.primary),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone(); focus.clearFocus() }),
            )
        }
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
    // Mục T (1.6b): bắt đầu hôm nay thì luôn từ Ngày 0 trở đi, không có ngày chuẩn bị.
    val idx = if (p == null) 0 else (if (index < 0) p.startIndex else index).coerceIn(p.startIndex.coerceAtMost(p.dayCount - 1), p.dayCount - 1)
    val today = Courses.today()
    val first = today - idx
    val last = first + (p?.dayCount ?: 1) - 1
    val zero = first + (p?.startIndex ?: 0)
    var clash by remember { mutableStateOf<Courses.Clash?>(null) }
    var offers by remember { mutableStateOf<List<Courses.Cut>>(emptyList()) }
    var askCut by remember { mutableStateOf(false) }
    MainEffect(programId, idx, p) {
        val c = if (p == null) null else Courses.clash(ctx, p, first, last)
        offers = if (c?.kind == Courses.BELLS && p != null) Courses.cuts(ctx, p, first, last).orEmpty() else emptyList()
        clash = c
    }
    val overlap = clash?.takeIf { it.kind != Courses.SHARE && offers.isEmpty() }
    // Mục AK: bắt đầu ngay thì chỉ hỏi các chuông chưa tới giờ.
    val nowMin = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
    val ask = offers.map { o -> if (o.day > today) o else o.copy(dropped = o.dropped.filter { it.hour * 60 + it.minute > nowMin }) }.filter { it.dropped.isNotEmpty() }
    var pickProg by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var otherDay by rememberSaveable { mutableStateOf(false) }
    val need = rememberNeed(p)

    SheetPage(tr("Bắt đầu khóa thiền", "Start a course"), onBack, footer = {
        if (p != null) PrimaryButton(tr("Bắt đầu khóa", "Start course"), { if (ask.isNotEmpty()) askCut = true else confirm = true }, enabled = overlap == null)
    }) {
        if (courses.isEmpty()) {
            WarnCard(tr("Chưa có chương trình nào bật Dùng cho khóa thiền. Vào Khóa thiền › Mẫu khóa, mở một mẫu và bật mục này.",
                "No program has Use for courses on yet. Open a template in Courses › Templates and turn it on."), tr("Đóng", "Close"), onBack)
            return@SheetPage
        }
        FieldTitle(tr("Chương trình chuông", "Bell program"))
        PickCard(p?.label ?: tr("Chọn khóa thiền", "Choose a course"), p?.let { courseLine(it) }) { pickProg = true }
        if (p != null) {
            // Mockup B1, B1a, B1b (anh duyệt 16/12): mặc định hôm nay là ngày bắt đầu khóa; chọn ngày khác thu gọn
            // thành một dòng chữ nhỏ có dấu ?, bấm mới xổ ra các ngày.
            Text(
                if (idx == p.startIndex) tr("Hôm nay, %s, là %s (ngày nhập khóa).", "Today, %s, is %s (the arrival day).").format(Courses.dm(today), p.dayName(idx))
                else tr("Hôm nay, %s, là %s. Ngày nhập khóa: %s.", "Today, %s, is %s. Arrival day: %s.").format(Courses.dm(today), p.dayName(idx), Courses.dmy(zero)),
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
                (p.startIndex until p.dayCount).forEach { d ->
                    FilterChip(selected = d == idx, onClick = { index = d }, label = { Text(p.dayName(d)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = pal.primary, selectedLabelColor = pal.onPrimary))
                }
            }
            need?.let { NeedCard(p, it, first) }
            if (offers.isEmpty()) clash?.let { ClashCard(it) } else ask.forEach { InfoCard(offerText(it, tr("Bắt đầu khóa", "Start course")), icon = Ico.Info) }
        }
    }
    if (askCut && ask.isNotEmpty()) CutSheet(ask, tr("Bỏ %d chuông và bắt đầu", "Skip %d bells and start"), onDismiss = { askCut = false }) { askCut = false; confirm = true }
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
        val lack = need?.missing.orEmpty()
        fun go(load: Boolean) {
            confirm = false
            gate.require(Act.COURSE_SCHEDULE, tr("Bắt đầu khóa cần mật khẩu.", "Starting a course needs the password.")) {
                scope.launch(UiMain) {
                    Courses.applyCuts(ctx, offers)
                    Courses.startNow(ctx, p.id, p.num(idx), CourseRun(programId = p.id, name = "", startDay = zero)
                        .let { r -> offers.firstOrNull { it.otherRun == null }?.let { Courses.withCut(r, first, it.from) } ?: r }.meta)
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    if (load) vn.chuongthien.app.data.MissingSounds.want(ctx, p.id)
                    onBack()
                }
            }
        }
        // Mẫu 52.2: còn thiếu nhạc thì chọn tải rồi bắt đầu, hoặc bắt đầu luôn; không chặn.
        if (lack.isNotEmpty()) {
            var at by remember { mutableStateOf<Long?>(null) }
            MainEffect(need, first) { at = need?.firstUse(ctx, p, first) }
            AppSheet(tr("Bắt đầu %s?", "Start %s?").format(p.label), { confirm = false }, footer = {
                PrimaryButton(tr("Tải nhạc và bắt đầu", "Download and start"), { go(true) })
                OutlineButton(tr("Bắt đầu, tải sau", "Start, download later"), { go(false) }, Modifier.fillMaxWidth())
            }) {
                Muted(tr("Hôm nay là %s. Chuông chạy theo %s từ chuông kế tiếp.", "Today is %s. Bells follow %s from the next bell.").format(n, n), size = 14)
                val size = need?.bytes?.takeIf { it > 0 }?.let { " (" + vn.chuongthien.app.data.Library.size(it) + ")" }.orEmpty()
                Muted(tr("Còn thiếu %s%s", "%s missing%s").format(songs(lack.size), size) + (at?.let { tr(", cần từ %s", ", needed from %s").format(firstUse(it)) } ?: "") +
                    tr(". Chưa tải thì lúc đó app phát 1 tiếng chuông thay.", ". Without them the app plays 1 bell strike instead."), size = 14)
                NetLine()
            }
        } else AppDialog(tr("Bắt đầu %s?", "Start %s?").format(p.label), { confirm = false }, confirm = tr("Bắt đầu", "Start"), onConfirm = { go(false) }) {
            Text(tr("Bắt đầu từ ngày hiện tại (%s), là %s của %s.", "Starts on the current day (%s), which is %s of %s.").format(Courses.longDate(today), n, p.label), color = pal.ink)
            Muted(tr("Chuông chạy theo %s từ chuông kế tiếp. Chế độ mặc định tạm dừng đến hết khóa.", "Bells follow %s from the next bell. The default mode pauses until the course ends.").format(n))
        }
    }
}
