package vn.chuongthien.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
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
        topBar = { TopBar("Lịch khóa thiền", openDrawer) },
        floatingActionButton = { GoldFab(tr("Thêm lịch khóa thiền", "Add course"), onAdd) },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Sắp tới") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Đã qua") })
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
                            Text("Đang diễn ra", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Text(running.run.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Text("${Courses.dmy(running.first)} → ${Courses.dmy(running.last)} · đang ở Ngày ${running.dayNow}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { changeDay = running }) { Text("Đổi ngày đang ở") }
                                OutlinedButton(onClick = { stop = running }) { Text("Dừng khóa", color = MaterialTheme.colorScheme.error) }
                            }
                            Text("Sau đó: Chế độ mặc định · $defName", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                    }
                }
                val rest = shown.filter { it.state != Courses.RUNNING }
                if (shown.isEmpty()) item(key = "empty") {
                    Text(
                        if (tab == 0) "Chưa có lịch khóa thiền nào. Bấm Thêm lịch khóa thiền để chọn khóa thiền và ngày khai giảng."
                        else "Chưa có khóa nào đã qua.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
                var lastMonth = ""
                rest.forEach { i ->
                    val d = LocalDate.ofEpochDay(i.first)
                    val month = "Tháng ${d.monthValue}/${d.year}"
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
                                    "${Courses.dm(i.first)} → ${Courses.dm(i.last)} · ${i.days} ngày" +
                                        if (i.run.endedAt > 0) " · đã dừng sớm" else "",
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
        title = { Text("Đổi ngày đang ở") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${i.run.name} · hôm nay ${Courses.dm(Courses.today())} đang là Ngày ${i.dayNow}")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((0 until total).toList()) { d ->
                        FilterChip(selected = sel == d, onClick = { sel = d }, label = { Text("Ngày $d") })
                    }
                }
                if (sel != i.dayNow) {
                    val diff = sel - i.dayNow
                    Text(
                        "Chọn Ngày $sel: từ hôm nay chuông chạy theo Ngày $sel, khóa kết thúc " +
                            (if (diff > 0) "sớm hơn $diff ngày" else "muộn hơn ${-diff} ngày") + " (${Courses.dm(newLast)}).",
                    )
                }
            }
        },
        confirmButton = {
            Button(enabled = sel != i.dayNow, onClick = {
                gate.require("Đổi ngày đang ở của khóa cần mật khẩu.") {
                    scope.launch {
                        Courses.changeDay(ctx, i.run, sel)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onDismiss()
                    }
                }
            }) { Text("Đổi sang Ngày $sel") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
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
        title = { Text("Dừng ${i.run.name}?") },
        text = { Text("Các chuông còn lại của khóa sẽ không kêu nữa. App về Chế độ mặc định: $defName, từ chuông kế tiếp.") },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    gate.require("Dừng khóa cần mật khẩu.") {
                        scope.launch {
                            Courses.stop(ctx, i.run)
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                            onDismiss()
                        }
                    }
                },
            ) { Text("Dừng khóa") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Không dừng") } },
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
            "Kết thúc: ${Courses.longDate(last)} (${p.dayName(lastDay)})" +
                (lastBell?.let { ", sau chuông ${it.hhmm()} ${it.name}" } ?: "") +
                ". Từ sáng hôm sau app tự về Chế độ mặc định: $defName."
        }
    }
    var pickDate by remember { mutableStateOf(false) }
    var pickProg by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopBar(if (runId > 0) "Sửa lịch khóa thiền" else "Thêm lịch khóa thiền", onBack = onBack) }) { pad ->
        if (!loaded) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Chương trình chuông", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (courses.isEmpty()) {
                Text(
                    "Chưa có chương trình nào bật Khóa thiền. Vào Chương trình chuông, mở một chương trình và bật Khóa thiền trước.",
                    color = MaterialTheme.colorScheme.error,
                )
            } else Box {
                OutlinedCard(Modifier.fillMaxWidth().clickable { pickProg = true }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(prog?.name ?: "Chọn chương trình", fontWeight = FontWeight.Medium)
                            prog?.let { Text("${it.dayCount} ngày · Khóa thiền", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp) }
                        }
                        Icon(Icons.Filled.ArrowDropDown, null)
                    }
                }
                DropdownMenu(expanded = pickProg, onDismissRequest = { pickProg = false }) {
                    courses.forEach { p ->
                        DropdownMenuItem(text = { Text("${p.name} · ${p.dayCount} ngày") }, onClick = { programId = p.id; pickProg = false })
                    }
                }
            }

            Text("Ngày bắt đầu khóa" + (prog?.let { " (" + it.dayName(it.startIndex) + ")" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedCard(Modifier.fillMaxWidth().clickable { pickDate = true }) {
                Text(Courses.longDate(start), Modifier.padding(16.dp), fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
            if (endLine.isNotEmpty()) Text(endLine)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Nhắc trước ngày khóa bắt đầu")
                    Text(
                        "1 ngày trước, lúc 20:00 · ${Courses.longDate(start - 1)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    )
                }
                Switch(checked = remind, onCheckedChange = { remind = it })
            }

            overlap?.let { o ->
                Text(
                    "Trùng với ${o.run.name} ${Courses.dm(o.first)} → ${Courses.dmy(o.last)}. Đổi ngày bắt đầu hoặc xóa khóa kia trước.",
                    color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium,
                )
            }
            if (start < Courses.today()) Text("Ngày bắt đầu khóa đã qua. Chọn hôm nay hoặc ngày sau.", color = MaterialTheme.colorScheme.error)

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
            ) { Text("Lưu") }
            if (run != null) TextButton(onClick = { askDelete = true }) { Text("Xóa lịch khóa thiền này", color = MaterialTheme.colorScheme.error) }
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
                }) { Text("Chọn") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Hủy") } },
        ) { DatePicker(state = st) }
    }
    if (askDelete) {
        val r = run
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Xóa lịch ${r?.name} ${Courses.dm(start)}?") },
            text = { Text("Khóa này sẽ không chạy vào những ngày đó nữa.") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    if (r != null) scope.launch {
                        Courses.delete(ctx, r)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onBack()
                    }
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Không xóa") } },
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
