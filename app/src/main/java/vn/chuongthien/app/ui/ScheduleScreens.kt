package vn.chuongthien.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.CourseRun
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Program
import java.time.Instant
import vn.chuongthien.app.tr
import java.time.LocalDate
import java.time.ZoneOffset

/** Lịch khóa thiền: các khóa sắp tới, khóa đang chạy, khóa đã qua. */
@Composable
fun ScheduleScreen(openDrawer: () -> Unit, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val runs by db.runs().observeAll().collectAsState(initial = emptyList())
    val progIds by db.programs().observeIds().collectAsState(initial = emptyList())
    val resume = rememberResumeTick()
    var infos by remember { mutableStateOf<List<Courses.Info>>(emptyList()) }
    var defName by remember { mutableStateOf("") }
    LaunchedEffect(runs, progIds, resume) {
        infos = Courses.list(ctx)
        defName = Plan.defaultProgram(ctx)?.label.orEmpty()
    }
    var tab by remember { mutableIntStateOf(0) }
    var changeDay by remember { mutableStateOf<Courses.Info?>(null) }
    var stop by remember { mutableStateOf<Courses.Info?>(null) }

    Scaffold(
        topBar = { TopBar(tr("Lịch khóa thiền", "Course schedule"), openDrawer) },
        floatingActionButton = { GoldFab(tr("Thêm lịch khóa thiền", "Add course"), onAdd) },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(tr("Sắp tới", "Upcoming")) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(tr("Đã qua", "Past")) })
            }
            val shown = if (tab == 0) infos.filter { it.state != Courses.DONE } else infos.filter { it.state == Courses.DONE }.reversed()
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val running = shown.firstOrNull { it.state == Courses.RUNNING }
                if (running != null) item(key = "run") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("Đang diễn ra", "Running now"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Text(running.run.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Text(tr("${Courses.dmy(running.first)} → ${Courses.dmy(running.last)} · đang ở Ngày ${running.dayNow}", "${Courses.dmy(running.first)} → ${Courses.dmy(running.last)} · now on Day ${running.dayNow}"))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { changeDay = running }) { Text(tr("Đổi ngày đang ở", "Change current day")) }
                                OutlinedButton(onClick = { stop = running }) { Text(tr("Dừng khóa", "Stop course"), color = MaterialTheme.colorScheme.error) }
                            }
                            Text(tr("Sau đó: Chế độ mặc định · $defName", "Then: Default mode · $defName"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                    }
                }
                val rest = shown.filter { it.state != Courses.RUNNING }
                if (tab == 0) item(key = "how") {
                    Muted(tr("Khóa trong lịch tự bắt đầu lúc 0:00 ngày đầu khóa và tự về Chế độ mặc định từ 0:00 hôm sau ngày cuối khóa.",
                        "Scheduled courses start by themselves at 0:00 on their first day and return to the default mode at 0:00 after the last day."), size = 13)
                }
                if (shown.isEmpty()) item(key = "empty") {
                    Text(
                        if (tab == 0) tr("Chưa có lịch khóa thiền nào. Bấm Thêm lịch khóa thiền để chọn khóa thiền và ngày bắt đầu.", "No courses scheduled yet. Tap Add course to choose a course and its start date.")
                        else tr("Chưa có khóa nào đã qua.", "No past courses yet."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
                var lastMonth = ""
                rest.forEach { i ->
                    val d = LocalDate.ofEpochDay(i.first)
                    val month = tr("Tháng ${d.monthValue}/${d.year}", "${d.monthValue}/${d.year}")
                    if (month != lastMonth) {
                        lastMonth = month
                        item(key = "m$month$tab") {
                            Text(month, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                    item(key = i.run.id) {
                        Card(
                            Modifier.fillMaxWidth().clickable(enabled = i.state == Courses.UPCOMING) { onOpen(i.run.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(i.run.name, fontWeight = FontWeight.Medium)
                                Text(
                                    tr("${Courses.dm(i.first)} → ${Courses.dm(i.last)} · ${i.days} ngày", "${Courses.dm(i.first)} → ${Courses.dm(i.last)} · ${i.days} days") +
                                        if (i.run.endedAt > 0) tr(" · đã dừng sớm", " · stopped early") else "",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    changeDay?.let { ChangeDayDialog(it, onDismiss = { changeDay = null }) }
    stop?.let { StopRunDialog(it, defName, onDismiss = { stop = null }) }
}

/** Đổi ngày đang ở của khóa đang chạy. */
@Composable
fun ChangeDayDialog(i: Courses.Info, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val total = i.days.coerceAtLeast((Courses.lastDay(i.run, i.program) - i.first + 1).toInt())
    var sel by remember { mutableIntStateOf(i.dayNow) }
    val newLast = Courses.today() - sel + total - 1
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Đổi ngày đang ở", "Change current day")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("${i.run.name} · hôm nay ${Courses.dm(Courses.today())} đang là Ngày ${i.dayNow}", "${i.run.name} · today ${Courses.dm(Courses.today())} is Day ${i.dayNow}"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((0 until total).toList()) { d ->
                        FilterChip(selected = sel == d, onClick = { sel = d }, label = { Text(tr("Ngày $d", "Day $d")) })
                    }
                }
                if (sel != i.dayNow) {
                    val diff = sel - i.dayNow
                    Text(
                        tr("Chọn Ngày $sel: từ hôm nay chuông chạy theo Ngày $sel, khóa kết thúc ", "Choose Day $sel: from today bells follow Day $sel, the course ends ") +
                            (if (diff > 0) tr("sớm hơn $diff ngày", "$diff days earlier") else tr("muộn hơn ${-diff} ngày", "${-diff} days later")) + " (${Courses.dm(newLast)}).",
                    )
                }
            }
        },
        confirmButton = {
            Button(enabled = sel != i.dayNow, onClick = {
                gate.require(tr("Đổi ngày đang ở của khóa cần mật khẩu.", "Changing the current day of a course needs the password.")) {
                    scope.launch {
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Dừng ${i.run.name}?", "Stop ${i.run.name}?")) },
        text = { Text(tr("Các chuông còn lại của khóa sẽ không kêu nữa. App về Chế độ mặc định: $defName, từ chuông kế tiếp.", "The remaining bells of the course will not ring. The app returns to the default mode: $defName, from the next bell.")) },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    gate.require(tr("Dừng khóa cần mật khẩu.", "Stopping a course needs the password.")) {
                        scope.launch {
                            Courses.stop(ctx, i.run)
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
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

/** Thêm hoặc sửa một lịch khóa thiền. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRunScreen(runId: Long, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
    val courses = programs.filter { it.isCourse }
    var run by remember { mutableStateOf<CourseRun?>(null) }
    var programId by remember { mutableLongStateOf(0L) }
    var start by remember { mutableLongStateOf(Courses.today() + 1) }
    var remind by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(runId == 0L) }
    LaunchedEffect(runId) {
        if (runId > 0) db.runs().get(runId)?.let { r -> run = r; programId = r.programId; start = r.startDay; remind = r.remind }
        loaded = true
    }
    LaunchedEffect(courses) { if (programId == 0L) courses.firstOrNull()?.let { programId = it.id } }
    val prog: Program? = courses.firstOrNull { it.id == programId }
    val range = prog?.let { Courses.range(it, start) } ?: (start..start)
    val first = range.first
    val last = range.last
    var endLine by remember { mutableStateOf("") }
    var defName by remember { mutableStateOf("") }
    var overlap by remember { mutableStateOf<Courses.Info?>(null) }
    LaunchedEffect(programId, start) {
        defName = Plan.defaultProgram(ctx)?.label.orEmpty()
        overlap = Courses.overlap(ctx, first, last, exceptId = runId)
        val p = prog
        endLine = if (p == null) "" else {
            val lastDay = p.dayCount - 1
            val lastBell = db.bells().day(p.id, lastDay).filter { it.enabled }.maxByOrNull { it.hour * 60 + it.minute }
            tr("Kết thúc: ${Courses.longDate(last)} (${p.dayName(lastDay)})", "Ends: ${Courses.longDate(last)} (${p.dayName(lastDay)})") +
                (lastBell?.let { tr(", sau chuông ${it.hhmm()} ${it.name}", ", after bell ${it.hhmm()} ${it.name}") } ?: "") +
                if (defName.isNotEmpty()) tr(". Từ 0:00 hôm sau app tự về Chế độ mặc định: %s.", ". From 0:00 the next day the app returns to the default mode: %s.").format(defName)
                else tr(". Sau đó chưa chọn Chế độ mặc định nên không chuông nào kêu.", ". No default mode is chosen, so no bells ring after that.")
        }
    }
    var pickDate by remember { mutableStateOf(false) }
    var pickProg by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopBar(if (runId > 0) tr("Sửa lịch khóa thiền", "Edit course") else tr("Thêm lịch khóa thiền", "Add course"), onBack = onBack) }) { pad ->
        if (!loaded) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(tr("Chương trình chuông", "Bell program"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (courses.isEmpty()) {
                Text(
                    tr("Chưa có chương trình nào bật Khóa thiền. Vào Chương trình chuông, mở một chương trình và bật Khóa thiền trước.", "No program is a course yet. Open a program in Bell programs and turn on Course first."),
                    color = MaterialTheme.colorScheme.error,
                )
            } else Box {
                OutlinedCard(Modifier.fillMaxWidth().clickable { pickProg = true }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(prog?.label ?: tr("Chọn chương trình", "Choose a program"), fontWeight = FontWeight.Medium)
                            prog?.let { Text(tr("${it.dayCount} ngày · Khóa thiền", "${it.dayCount} days · Course"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp) }
                        }
                        Icon(Ico.Down, null)
                    }
                }
                DropdownMenu(expanded = pickProg, onDismissRequest = { pickProg = false }) {
                    courses.forEach { p ->
                        DropdownMenuItem(text = { Text(tr("${p.label} · ${p.dayCount} ngày", "${p.label} · ${p.dayCount} days")) }, onClick = { programId = p.id; pickProg = false })
                    }
                }
            }

            Text(tr("Ngày bắt đầu khóa", "Course start date") + (prog?.let { " (" + it.dayName(it.startIndex) + ")" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedCard(Modifier.fillMaxWidth().clickable { pickDate = true }) {
                Text(Courses.longDate(start), Modifier.padding(16.dp), fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
            if (prog != null) InfoCard(
                tr("Lưu xong là xong: từ 0:00 ngày %s (%s), app tự chạy chuông theo %s, không cần mở app hay bấm gì.",
                    "Once saved, nothing else to do: from 0:00 on %s (%s) the app rings the bells of %s by itself.")
                    .format(Courses.longDate(first), prog.dayName(0), prog.label),
                icon = Ico.Info,
            )
            if (endLine.isNotEmpty()) Text(endLine)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Nhắc trước ngày khóa bắt đầu", "Remind before the course starts"))
                    Text(
                        tr("1 ngày trước, lúc 20:00 · ${Courses.longDate(start - 1)}", "1 day before, at 20:00 · ${Courses.longDate(start - 1)}"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    )
                }
                Switch(checked = remind, onCheckedChange = { remind = it })
            }

            overlap?.let { o ->
                Text(
                    tr("Trùng với ${o.run.name} ${Courses.dm(o.first)} → ${Courses.dmy(o.last)}. Đổi ngày bắt đầu hoặc xóa khóa kia trước.", "Overlaps ${o.run.name} ${Courses.dm(o.first)} → ${Courses.dmy(o.last)}. Change the start date or delete that course first."),
                    color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium,
                )
            }
            if (start < Courses.today()) Text(tr("Ngày bắt đầu khóa đã qua. Chọn hôm nay hoặc ngày sau.", "The start date has passed. Choose today or a later day."), color = MaterialTheme.colorScheme.error)

            Button(
                enabled = prog != null && overlap == null && start >= Courses.today(),
                onClick = {
                    scope.launch {
                        val r = run
                        if (r == null) Courses.add(ctx, programId, start, remind)
                        else Courses.update(ctx, r.copy(programId = programId, name = prog!!.name, startDay = start, remind = remind, remindSent = false))
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("Lưu", "Save")) }
            if (run != null) TextButton(onClick = { askDelete = true }) { Text(tr("Xóa lịch khóa thiền này", "Delete this course"), color = MaterialTheme.colorScheme.error) }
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
        ) { DatePicker(state = st) }
    }
    if (askDelete) {
        val r = run
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text(tr("Xóa lịch ${r?.name} ${Courses.dm(start)}?", "Delete ${r?.name} ${Courses.dm(start)}?")) },
            text = { Text(tr("Khóa này sẽ không chạy vào những ngày đó nữa.", "The course will no longer run on those days.")) },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    if (r != null) scope.launch {
                        Courses.delete(ctx, r)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onBack()
                    }
                }) { Text(tr("Xóa", "Delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text(tr("Không xóa", "Keep")) } },
        )
    }
}

/** Bắt đầu khóa thiền ngay hôm nay (không qua Lịch khóa thiền): chọn chương trình và hôm nay là ngày nào của khóa. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartCourseScreen(onBack: () -> Unit, onEditRun: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
    val courses = programs.filter { it.isCourse }
    var programId by rememberSaveable { mutableLongStateOf(0L) }
    var index by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(courses) { if (courses.none { it.id == programId }) courses.firstOrNull()?.let { programId = it.id; index = -1 } }
    val p = courses.firstOrNull { it.id == programId }
    val idx = if (p == null) 0 else (if (index < 0) p.startIndex else index).coerceIn(0, p.dayCount - 1)
    val today = Courses.today()
    val first = today - idx
    val last = first + (p?.dayCount ?: 1) - 1
    var overlap by remember { mutableStateOf<Courses.Info?>(null) }
    var defName by remember { mutableStateOf("") }
    LaunchedEffect(programId, idx) {
        overlap = if (p == null) null else Courses.overlap(ctx, first, last)
        defName = Plan.defaultProgram(ctx)?.label.orEmpty()
    }
    var confirm by remember { mutableStateOf(false) }

    PageScaffold(tr("Bắt đầu khóa thiền", "Start a course"), onBack) {
        Muted(tr("Dùng khi khóa đã bắt đầu mà chưa xếp vào Lịch khóa thiền. Chọn chương trình và hôm nay là ngày nào của khóa; chuông chạy theo khóa ngay từ chuông kế tiếp.",
            "Use when a course has started but is not in the schedule. Pick the program and which day today is; bells follow the course from the next bell."), size = 13)
        if (courses.isEmpty()) {
            WarnCard(tr("Chưa có chương trình nào là Khóa thiền. Vào Chương trình chuông, mở một chương trình và bật Khóa thiền.",
                "No program is a course yet. Open a program in Bell programs and turn on Course."), tr("Đóng", "Close"), onBack)
            return@PageScaffold
        }
        SectionLabel(tr("Chương trình", "Program"))
        courses.forEach { c ->
            RadioCard(c.id == programId, c.label, tr("${c.dayCount} ngày", "${c.dayCount} days")) { programId = c.id; index = -1 }
        }
        if (p != null) {
            SectionLabel(tr("Hôm nay là", "Today is"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until p.dayCount).forEach { d ->
                    FilterChip(selected = d == idx, onClick = { index = d }, label = { Text(p.dayName(d)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = pal.primary, selectedLabelColor = pal.onPrimary))
                }
            }
            SoftCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("Bắt đầu: ", "Starts: ") + Courses.longDate(first) + " (" + p.dayName(0) + ")", color = pal.ink, fontSize = 14.5.sp)
                    Text(tr("Kết thúc: ", "Ends: ") + Courses.longDate(last) + " (" + p.dayName(p.dayCount - 1) + ")", color = pal.ink, fontSize = 14.5.sp)
                    Muted(tr("Hết khóa, app tự về Chế độ mặc định", "After the course the app returns to the default mode") +
                        (if (defName.isNotEmpty()) ": $defName." else "."), size = 13)
                }
            }
            overlap?.let { o ->
                WarnCard(tr("Trùng với khóa ${o.name} ${Courses.dm(o.first)} – ${Courses.dmy(o.last)} trong Lịch khóa thiền. Sửa hoặc xóa lịch kia trước.",
                    "Overlaps ${o.name} ${Courses.dm(o.first)} – ${Courses.dmy(o.last)} in the schedule. Edit or remove it first."),
                    tr("Sửa lịch kia", "Edit it")) { onEditRun(o.run.id) }
            }
            PrimaryButton(tr("Bắt đầu khóa", "Start course"), { confirm = true }, enabled = overlap == null)
        }
    }
    if (confirm && p != null) {
        AppDialog(tr("Bắt đầu ${p.label}?", "Start ${p.label}?"), { confirm = false }, confirm = tr("Bắt đầu", "Start"), onConfirm = {
            confirm = false
            scope.launch {
                Courses.startNow(ctx, p.id, p.num(idx))
                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                onBack()
            }
        }) {
            Muted(tr("Hôm nay là ${p.dayName(idx)}. Chuông chạy theo khóa từ chuông kế tiếp; khóa có trong Lịch khóa thiền để dừng hay đổi ngày sau này.",
                "Today is ${p.dayName(idx)}. Bells follow the course from the next bell; it appears in the schedule to stop or change later."))
        }
    }
}
