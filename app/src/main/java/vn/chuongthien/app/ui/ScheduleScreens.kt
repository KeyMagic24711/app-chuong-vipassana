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
import java.time.LocalDate
import java.time.ZoneOffset

/** Lịch khai giảng: các khóa sắp tới, khóa đang chạy, khóa đã qua. */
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
        defName = Plan.defaultProgram(ctx)?.name.orEmpty()
    }
    var tab by remember { mutableIntStateOf(0) }
    var changeDay by remember { mutableStateOf<Courses.Info?>(null) }
    var stop by remember { mutableStateOf<Courses.Info?>(null) }

    Scaffold(
        topBar = { TopBar("Lịch khóa thiền", openDrawer) },
        floatingActionButton = { ExtendedFloatingActionButton(onClick = onAdd) { Text("+ Thêm lịch mới") } },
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
                        if (tab == 0) "Chưa có lịch khóa thiền nào. Bấm Thêm lịch mới để chọn khóa thiền và ngày khai giảng."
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
    var sel by remember { mutableIntStateOf(i.dayNow) }
    val newLast = Courses.today() - sel + i.lastNum
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đổi ngày đang ở") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${i.run.name} · hôm nay ${Courses.dm(Courses.today())} đang là Ngày ${i.dayNow}")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((i.firstNum..i.lastNum).toList()) { d ->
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

/** Thêm hoặc sửa một lịch khai giảng. */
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
    val (first, last) = prog?.let { Courses.span(it, start) } ?: (start to start)
    var endLine by remember { mutableStateOf("") }
    var defName by remember { mutableStateOf("") }
    var overlap by remember { mutableStateOf<Courses.Info?>(null) }
    LaunchedEffect(programId, start, prog) {
        defName = Plan.defaultProgram(ctx)?.name.orEmpty()
        overlap = Courses.overlap(ctx, first, last, exceptId = runId)
        val p = prog
        endLine = if (p == null) "" else {
            val lastDay = p.dayCount - 1
            val lastBell = db.bells().day(p.id, lastDay).filter { it.enabled }.maxByOrNull { it.hour * 60 + it.minute }
            (if (first < start) "Bắt đầu kêu chuông: ${Courses.longDate(first)} (Ngày ${p.firstNum}, trước ngày khai giảng).\n" else "") +
                "Kết thúc: ${Courses.longDate(last)} (Ngày ${p.lastNum})" +
                (lastBell?.let { ", sau chuông ${it.hhmm()} ${it.name}" } ?: "") +
                ". Từ sáng hôm sau app tự về Chế độ mặc định: $defName."
        }
    }
    var pickDate by remember { mutableStateOf(false) }
    var pickProg by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    /** Người dùng đã đổi gì trên màn này chưa (để hỏi khi bấm nhà) */
    var touched by remember { mutableStateOf(false) }
    val canSave = prog != null && overlap == null && start >= Courses.today()
    val save: (() -> Unit) -> Unit = save@{ done ->
        if (!canSave) return@save
        scope.launch {
            val r = run
            if (r == null) Courses.add(ctx, programId, start, remind)
            else Courses.update(ctx, r.copy(programId = programId, name = prog!!.name, startDay = start, remind = remind, remindSent = false))
            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            done()
        }
    }
    RegisterUnsaved(dirty = { touched }, save = save)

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
                        DropdownMenuItem(text = { Text("${p.name} · ${p.dayCount} ngày") }, onClick = { programId = p.id; pickProg = false; touched = true })
                    }
                }
            }

            Text("Ngày khai giảng (Ngày 0)", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedCard(Modifier.fillMaxWidth().clickable { pickDate = true }) {
                Text(Courses.longDate(start), Modifier.padding(16.dp), fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
            if (endLine.isNotEmpty()) Text(endLine)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Nhắc trước ngày khai giảng")
                    Text(
                        "1 ngày trước, lúc 20:00 · ${Courses.longDate(first - 1)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    )
                }
                Switch(checked = remind, onCheckedChange = { remind = it; touched = true })
            }

            overlap?.let { o ->
                Text(
                    "Trùng với ${o.run.name} ${Courses.dm(o.first)} → ${Courses.dmy(o.last)}. Đổi ngày khai giảng hoặc xóa khóa kia trước.",
                    color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium,
                )
            }
            if (start < Courses.today()) Text("Ngày khai giảng đã qua. Chọn hôm nay hoặc ngày sau.", color = MaterialTheme.colorScheme.error)

            Button(
                enabled = canSave,
                onClick = { save(onBack) },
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
                    st.selectedDateMillis?.let { start = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay(); touched = true }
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
