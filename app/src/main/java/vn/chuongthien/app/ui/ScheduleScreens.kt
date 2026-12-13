@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.CourseRun
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Program
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/* ---------- Phần dùng chung ---------- */

/** Dòng phụ của một chương trình khóa thiền, vd. "13 ngày, từ Ngày -1 · Khóa thiền". */
private fun progSub(p: Program): String =
    if (p.firstNum < 0) "${p.dayCount} ngày, từ Ngày ${p.firstNum} · Khóa thiền" else "${p.dayCount} ngày · Khóa thiền"

/** "Kết thúc: … (Ngày 11), sau chuông 06:30 Ăn sáng. Từ sáng hôm sau app tự về Chế độ mặc định: …" */
private suspend fun endText(ctx: Context, p: Program, last: Long): String {
    val db = AppDb.get(ctx)
    val defName = Plan.defaultProgram(ctx)?.name
    val lastBell = db.bells().day(p.id, p.dayCount - 1).filter { it.enabled }.maxByOrNull { it.hour * 60 + it.minute }
    return "Kết thúc: ${Courses.longDate(last)} (Ngày ${p.lastNum})" +
        (lastBell?.let { ", sau chuông ${it.hhmm()} ${it.name}" } ?: "") + ". " +
        (if (defName != null) "Từ sáng hôm sau app tự về Chế độ mặc định: $defName." else "Từ sáng hôm sau không có chuông nào vì chưa chọn Chế độ mặc định.")
}

/** Ô chọn chương trình khóa thiền; bấm vào mở bảng Chọn khóa thiền. */
@Composable
private fun CourseBox(prog: Program?, courses: List<Program>, onPick: (Program) -> Unit) {
    var open by remember { mutableStateOf(false) }
    MField("Chương trình chuông") {
        if (courses.isEmpty()) {
            WarnCard("Chưa có chương trình nào tích Khóa thiền. Vào Chương trình chuông, tạo hoặc mở một chương trình và bật Khóa thiền trước.")
        } else InputBox(onClick = { open = true }) {
            Column(Modifier.weight(1f)) {
                Text(prog?.name ?: "Chọn khóa thiền", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Tok.ink)
                if (prog != null) Text(progSub(prog), fontSize = 12.5.sp, color = Tok.ink2)
            }
            Icon(Ic.Down, null, Modifier.size(18.dp), tint = Tok.ink2)
        }
    }
    if (open) ChooseCourseSheet(prog?.id ?: 0L, courses, onDismiss = { open = false }) { onPick(it); open = false }
}

/** Bảng "Chọn khóa thiền": chỉ liệt kê chương trình đã tích Khóa thiền. */
@Composable
private fun ChooseCourseSheet(selected: Long, courses: List<Program>, onDismiss: () -> Unit, onPick: (Program) -> Unit) {
    var sel by remember { mutableLongStateOf(selected.takeIf { id -> courses.any { it.id == id } } ?: courses.firstOrNull()?.id ?: 0L) }
    MSheet(onDismiss) {
        H3("Chọn khóa thiền")
        Mut("Chương trình có tích Khóa thiền")
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            courses.forEach { p -> OptRow(p.name, progSub(p), sel == p.id, { sel = p.id }) }
        }
        BRow {
            PBtn("Hủy", onDismiss, kind = BK.GHOST)
            PBtn("Chọn", { courses.firstOrNull { it.id == sel }?.let(onPick) }, enabled = sel != 0L)
        }
    }
}

/** Ô mật khẩu ngay trong bảng. Đã mở khóa thì không hiện; máy chưa có mật khẩu thì hỏi đặt mật khẩu bằng hộp riêng. */
/** Ô mật khẩu ngay trong hộp. [typed]: đã tắt Hỏi mật khẩu, chỉ cần gõ XAC NHAN. */
private class PwState(val typed: Boolean) {
    var pw by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
    val needed: Boolean = typed || !Admin.unlocked()
}

@Composable
private fun rememberPw(): PwState {
    val ctx = LocalContext.current
    return remember { PwState(!Admin.ask(ctx)) }
}

@Composable
private fun PwBox(s: PwState) {
    if (!s.needed) return
    val ctx = LocalContext.current
    if (s.typed) {
        TypedField(s.pw, { s.pw = it; s.error = null })
        s.error?.let { Text(it, fontSize = 12.5.sp, color = Tok.danger, modifier = Modifier.padding(start = 2.dp)) }
        return
    }
    if (!Admin.hasPassword(ctx)) return
    MField("Mật khẩu quản trị") {
        MText(
            s.pw, { s.pw = it; s.error = null }, password = true, error = s.error != null,
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        s.error?.let { Text(it, fontSize = 12.5.sp, color = Tok.danger, modifier = Modifier.padding(start = 2.dp)) }
        Mut("Mở khóa sửa trong 10 phút, không phải nhập lại.", size = 12f)
    }
}

/** Kiểm tra mật khẩu trong ô rồi làm [action]. Máy chưa có mật khẩu thì chuyển sang hộp đặt mật khẩu của [gate]. */
private fun checkPw(ctx: Context, s: PwState, gate: Gate, scope: kotlinx.coroutines.CoroutineScope, reason: String, action: () -> Unit) {
    if (s.typed) {
        if (Admin.typedOk(s.pw)) action() else s.error = "Gõ đúng chữ XAC NHAN để tiếp tục"
        return
    }
    if (!s.needed || Admin.unlocked()) { action(); return }
    if (!Admin.hasPassword(ctx)) { gate.require(reason, action); return }
    if (s.pw.isEmpty()) { s.error = "Nhập mật khẩu quản trị"; return }
    s.busy = true
    scope.launch {
        val ok = withContext(Dispatchers.Default) { Admin.verify(ctx, s.pw) }
        s.busy = false
        if (ok) action() else s.error = "Mật khẩu không đúng"
    }
}

/* ---------- Lịch khóa thiền ---------- */

/** Lịch khóa thiền: khóa đang diễn ra, các khóa sắp tới theo tháng; thẻ Đã qua. */
@Composable
fun ScheduleScreen(openDrawer: () -> Unit, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val runs by db.runs().observeAll().collectAsState(initial = emptyList())
    val progIds by db.programs().observeIds().collectAsState(initial = emptyList())
    val resume = rememberResumeTick()
    var infos by remember { mutableStateOf<List<Courses.Info>>(emptyList()) }
    var defName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(runs, progIds, resume) {
        infos = Courses.list(ctx)
        defName = Plan.defaultProgram(ctx)?.name
    }
    var tab by remember { mutableIntStateOf(0) }
    var changeDay by remember { mutableStateOf<Courses.Info?>(null) }
    var stop by remember { mutableStateOf<Courses.Info?>(null) }
    var delete by remember { mutableStateOf<Courses.Info?>(null) }

    Scaffold(
        containerColor = Tok.bg,
        topBar = { TopBar("Lịch khóa thiền", openDrawer) },
        floatingActionButton = { if (tab == 0) LabelFab("Thêm lịch mới", onAdd) },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            MTabs(listOf("Sắp tới", "Đã qua"), tab) { tab = it }
            val shown = if (tab == 0) infos.filter { it.state != Courses.DONE } else infos.filter { it.state == Courses.DONE }.reversed()
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val running = shown.firstOrNull { it.state == Courses.RUNNING }
                if (running != null) item(key = "run") {
                    MCard(run = true, gap = 6.dp) {
                        Text("Đang diễn ra", fontSize = 12.5.sp, color = Tok.ink2)
                        Text(running.run.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Tok.title)
                        Text("${Courses.dmy(running.first)} → ${Courses.dmy(running.last)} · đang ở Ngày ${running.dayNow}", fontSize = 13.sp, color = Tok.ink)
                        val done = (Courses.today() - running.first + 1).toFloat() / running.days.coerceAtLeast(1)
                        ProgBar(done)
                        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PBtn("Đổi ngày đang ở", { changeDay = running }, size = 1)
                            PBtn("Dừng khóa", { stop = running }, kind = BK.DOUT, size = 1)
                        }
                    }
                }
                if (running != null) item(key = "after") {
                    Mut(
                        if (defName != null) "Sau đó: Chế độ mặc định · $defName" else "Sau đó: không có chuông nào vì chưa chọn Chế độ mặc định",
                        Modifier.padding(start = 4.dp, bottom = 4.dp), size = 13f,
                    )
                }
                val rest = shown.filter { it.state != Courses.RUNNING }
                if (shown.isEmpty()) item(key = "empty") {
                    Mut(
                        if (tab == 0) "Chưa có lịch khóa thiền nào. Bấm Thêm lịch mới để chọn khóa thiền và ngày khai giảng."
                        else "Chưa có khóa nào đã qua.",
                        Modifier.padding(vertical = 24.dp),
                    )
                }
                var lastMonth = ""
                rest.forEach { i ->
                    val d = LocalDate.ofEpochDay(i.first)
                    val month = "Tháng ${d.monthValue}/${d.year}"
                    if (month != lastMonth) {
                        lastMonth = month
                        item(key = "m$month$tab") { Sec(month) }
                    }
                    item(key = i.run.id) {
                        val upcoming = i.state == Courses.UPCOMING
                        LRow(
                            i.run.name,
                            "${Courses.dm(i.first)} → ${Courses.dm(i.last)} · ${i.days} ngày" + if (i.run.endedAt > 0) " · đã dừng sớm" else "",
                            onClick = if (upcoming) ({ onOpen(i.run.id) }) else null,
                            trailing = {
                                if (upcoming) {
                                    IconButton(onClick = { onOpen(i.run.id) }) { Icon(Ic.Edit, "Sửa lịch", Modifier.size(18.dp), tint = Tok.accent) }
                                    IconButton(onClick = { delete = i }) { Icon(Ic.Trash, "Xóa lịch", Modifier.size(18.dp), tint = Tok.danger) }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
    changeDay?.let { ChangeDaySheet(it, onDismiss = { changeDay = null }) }
    stop?.let { StopRunDialog(it, defName, onDismiss = { stop = null }) }
    delete?.let { i ->
        DeleteRunDialog(i, onDismiss = { delete = null }) {
            delete = null
            scope.launch {
                Courses.delete(ctx, i.run)
                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            }
        }
    }
}

@Composable
private fun DeleteRunDialog(i: Courses.Info, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    MDialog(
        onDismiss = onDismiss,
        title = "Xóa lịch ${i.run.name} ${Courses.dm(i.first)}?",
        buttons = {
            PBtn("Không xóa", onDismiss, kind = BK.GHOST)
            PBtn("Xóa lịch", onConfirm, kind = BK.DANGER)
        },
    ) { Mut("Khóa này sẽ không chạy vào ${Courses.dm(i.first)} → ${Courses.dm(i.last)} nữa. Chương trình chuông vẫn giữ nguyên.") }
}

/** Đổi ngày đang ở của khóa đang chạy: chọn ngày và nhập mật khẩu ngay trong bảng. */
@Composable
fun ChangeDaySheet(i: Courses.Info, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val pw = rememberPw()
    var sel by remember { mutableIntStateOf(i.dayNow) }
    val newLast = Courses.today() - sel + i.lastNum
    MSheet(onDismiss) {
        H3("Đổi ngày đang ở")
        Mut("${i.run.name} · hôm nay ${Courses.dm(Courses.today())} đang là Ngày ${i.dayNow}")
        FlowRow(
            Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 4,
        ) {
            (i.firstNum..i.lastNum).forEach { d ->
                MChip("Ngày $d", sel == d, { sel = d }, Modifier.weight(1f))
            }
        }
        if (sel != i.dayNow) {
            val diff = sel - i.dayNow
            Mut(
                "Chọn Ngày $sel: từ hôm nay chuông chạy theo Ngày $sel, khóa kết thúc " +
                    (if (diff > 0) "sớm hơn $diff ngày" else "muộn hơn ${-diff} ngày") + " (${Courses.dm(newLast)}).",
            )
        }
        PwBox(pw)
        PBtn(
            if (pw.busy) "Đang kiểm tra…" else "Đổi sang Ngày $sel",
            {
                checkPw(ctx, pw, gate, scope, "Đổi ngày đang ở của khóa cần mật khẩu quản trị.") {
                    scope.launch {
                        Courses.changeDay(ctx, i.run, sel)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onDismiss()
                    }
                }
            },
            Modifier.fillMaxWidth(), enabled = sel != i.dayNow && !pw.busy,
        )
    }
    GateDialog(gate)
}

/** Dừng khóa đang chạy, nhập mật khẩu ngay trong hộp. */
@Composable
fun StopRunDialog(i: Courses.Info, defName: String?, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val pw = rememberPw()
    MDialog(
        onDismiss = onDismiss,
        title = "Dừng ${i.run.name}?",
        buttons = {
            PBtn("Không dừng", onDismiss, kind = BK.GHOST)
            PBtn(if (pw.busy) "Đang kiểm tra…" else "Dừng khóa", {
                checkPw(ctx, pw, gate, scope, "Dừng khóa cần mật khẩu quản trị.") {
                    scope.launch {
                        Courses.stop(ctx, i.run)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onDismiss()
                    }
                }
            }, kind = BK.DANGER, enabled = !pw.busy)
        },
    ) {
        Mut(
            "Các chuông còn lại của khóa sẽ không kêu nữa. " +
                if (defName != null) "App về Chế độ mặc định: $defName, từ chuông kế tiếp." else "Chưa chọn Chế độ mặc định nên sau đó không có chuông nào.",
        )
        PwBox(pw)
    }
    GateDialog(gate)
}

/* ---------- Thêm / Sửa lịch ---------- */

/** Thêm hoặc sửa một lịch khóa thiền. */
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
    var overlap by remember { mutableStateOf<Courses.Info?>(null) }
    LaunchedEffect(programId, start, prog) {
        overlap = Courses.overlap(ctx, first, last, exceptId = runId)
        endLine = prog?.let { endText(ctx, it, last) }.orEmpty()
    }
    var pickDate by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var askPast by remember { mutableStateOf(false) }
    /** Người dùng đã đổi gì trên màn này chưa (để hỏi khi bấm nhà) */
    var touched by remember { mutableStateOf(false) }
    val today = Courses.today()
    val over = last < today
    val canSave = prog != null && overlap == null && !over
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

    Scaffold(
        containerColor = Tok.bg,
        topBar = { TopBar(if (runId > 0) "Sửa lịch khóa thiền" else "Thêm lịch khóa thiền", onBack = onBack) },
    ) { pad ->
        if (!loaded) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CourseBox(prog, courses) { programId = it.id; touched = true }
            MField("Ngày khai giảng (Ngày 0)") {
                InputBox(onClick = { pickDate = true }, error = overlap != null || over) {
                    Text(Courses.longDate(start), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Tok.ink)
                    Icon(Ic.Cal, null, Modifier.size(18.dp), tint = if (overlap != null || over) Tok.danger else Tok.ink2)
                }
            }
            overlap?.let { o ->
                WarnCard("Trùng với ${o.run.name} (${Courses.dm(o.first)} → ${Courses.dmy(o.last)}). Một lúc chỉ chạy được một khóa. Chọn ngày khác hoặc sửa lịch kia trước.")
            }
            if (over) WarnCard("Khóa này đã kết thúc trước hôm nay. Chọn ngày khai giảng khác.")
            if (prog != null && first < start) {
                Text("Bắt đầu kêu chuông: ${Courses.longDate(first)} (Ngày ${prog.firstNum}, trước ngày khai giảng).", fontSize = 14.sp, color = Tok.ink)
            }
            if (endLine.isNotEmpty()) Text(endLine, fontSize = 14.sp, lineHeight = 20.sp, color = Tok.ink)
            LRow(
                "Nhắc trước khi khóa bắt đầu", "1 ngày trước, lúc 20:00 · ${Courses.longDate(first - 1)}",
                trailing = { MSwitch(remind, { remind = it; touched = true }) },
            )
            PBtn("Lưu", { if (first <= today) askPast = true else save(onBack) }, Modifier.fillMaxWidth(), enabled = canSave)
            if (run != null) PBtn("Xóa lịch này", { askDelete = true }, Modifier.fillMaxWidth(), kind = BK.DOUT)
        }
    }

    if (pickDate) {
        val st = rememberDatePickerState(initialSelectedDateMillis = LocalDate.ofEpochDay(start).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        val colors = DatePickerDefaults.colors(
            containerColor = Tok.bg,
            titleContentColor = Tok.ink2,
            headlineContentColor = Tok.title,
            selectedDayContainerColor = Tok.primary,
            selectedDayContentColor = Tok.onPrimary,
            todayDateBorderColor = Tok.gold,
            todayContentColor = Tok.title,
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                PBtn("Chọn", {
                    st.selectedDateMillis?.let { start = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay(); touched = true }
                    pickDate = false
                }, Modifier.padding(end = 12.dp, bottom = 8.dp), size = 1)
            },
            dismissButton = { PBtn("Hủy", { pickDate = false }, Modifier.padding(bottom = 8.dp), kind = BK.GHOST, size = 1) },
            colors = colors,
        ) { DatePicker(state = st, colors = colors) }
    }
    if (askPast && prog != null) {
        val n = (today - start).toInt()
        MDialog(
            onDismiss = { askPast = false },
            title = if (start < today) "Khóa bắt đầu từ ngày đã qua" else if (start == today) "Khóa bắt đầu từ hôm nay" else "Khóa đã vào những ngày trước khai giảng",
            buttons = {
                PBtn("Chọn lại", { askPast = false }, kind = BK.GHOST)
                PBtn("Đúng, lưu lịch", { askPast = false; save(onBack) })
            },
        ) {
            Text(
                buildAnnotatedString {
                    append(
                        if (start == today) "Bắt đầu từ hôm nay, ${Courses.longDate(today)}. Hôm nay là "
                        else "Bắt đầu từ ${Courses.longDate(start)}. Hôm nay, ${Courses.longDate(today)}, là "
                    )
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Ngày $n") }
                    append(" của ${prog.name}.")
                },
                fontSize = 15.sp, lineHeight = 21.sp, color = Tok.ink,
            )
            Mut("Chuông chạy luôn theo Ngày $n, từ chuông kế tiếp hôm nay. Các chuông đã qua không kêu bù.")
        }
    }
    if (askDelete) {
        val r = run
        MDialog(
            onDismiss = { askDelete = false },
            title = "Xóa lịch ${r?.name ?: ""} ${Courses.dm(first)}?",
            buttons = {
                PBtn("Không xóa", { askDelete = false }, kind = BK.GHOST)
                PBtn("Xóa lịch", {
                    askDelete = false
                    if (r != null) scope.launch {
                        Courses.delete(ctx, r)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onBack()
                    }
                }, kind = BK.DANGER)
            },
        ) { Mut("Khóa này sẽ không chạy vào những ngày đó nữa. Chương trình chuông vẫn giữ nguyên.") }
    }
}

/* ---------- Bắt đầu khóa thiền ngay ---------- */

/** Chạy một khóa ngay: chọn chương trình và hôm nay là ngày nào của khóa. Lưu như một lịch trong Lịch khóa thiền. */
@Composable
fun StartCourseScreen(onBack: () -> Unit, onStarted: () -> Unit, onOpenRun: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
    val courses = programs.filter { it.isCourse }
    var programId by remember { mutableLongStateOf(0L) }
    LaunchedEffect(courses) { if (programId == 0L || courses.none { it.id == programId }) courses.firstOrNull()?.let { programId = it.id } }
    val prog = courses.firstOrNull { it.id == programId }
    var dayNum by remember { mutableIntStateOf(0) }
    LaunchedEffect(prog) { prog?.let { dayNum = dayNum.coerceIn(it.firstNum, it.lastNum) } }
    val today = Courses.today()
    val startDay = Courses.startDayFor(dayNum)
    val (first, last) = prog?.let { Courses.span(it, startDay) } ?: (startDay to startDay)
    var endLine by remember { mutableStateOf("") }
    var overlap by remember { mutableStateOf<Courses.Info?>(null) }
    LaunchedEffect(programId, dayNum, prog) {
        overlap = Courses.overlap(ctx, first, last)
        endLine = prog?.let { endText(ctx, it, last) }.orEmpty()
    }
    var ask by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Tok.bg,
        topBar = { TopBar("Bắt đầu khóa thiền", onBack = onBack) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CourseBox(prog, courses) { programId = it.id; dayNum = dayNum.coerceIn(it.firstNum, it.lastNum) }
            if (prog != null) {
                MField("Hôm nay là ngày nào của khóa") {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 4,
                    ) {
                        (prog.firstNum..prog.lastNum).forEach { d -> MChip("Ngày $d", dayNum == d, { dayNum = d }, Modifier.weight(1f)) }
                    }
                }
                val when0 = when (startDay - today) {
                    0L -> ", hôm nay"
                    1L -> ", ngày mai"
                    -1L -> ", hôm qua"
                    else -> ""
                }
                Text("Ngày bắt đầu khóa (Ngày 0): ${Courses.longDate(startDay)}$when0.", fontSize = 14.sp, color = Tok.ink)
                if (endLine.isNotEmpty()) Text(endLine, fontSize = 14.sp, lineHeight = 20.sp, color = Tok.ink)
                Mut("Chuông chạy luôn từ chuông kế tiếp hôm nay. Khóa cũng hiện trong Lịch khóa thiền như một lịch đã xếp.")
            }
            overlap?.let { o ->
                val what = if (o.state == Courses.RUNNING) "đang chạy" else "đã xếp lịch"
                WarnCard("Trùng với ${o.run.name} $what (${Courses.dm(o.first)} → ${Courses.dmy(o.last)}). Một lúc chỉ chạy được một khóa. Sửa hoặc xóa lịch kia trước.")
                if (o.state == Courses.UPCOMING) PBtn("Sửa lịch kia", { onOpenRun(o.run.id) }, Modifier.fillMaxWidth(), kind = BK.OUT)
            }
            PBtn("Bắt đầu khóa", { ask = true }, Modifier.fillMaxWidth(), enabled = prog != null && overlap == null && !busy)
        }
    }
    if (ask && prog != null) {
        MDialog(
            onDismiss = { ask = false },
            title = "Bắt đầu ${prog.name}?",
            buttons = {
                PBtn("Hủy", { ask = false }, kind = BK.GHOST)
                PBtn("Bắt đầu", {
                    ask = false
                    busy = true
                    scope.launch {
                        Courses.startNow(ctx, prog.id, dayNum)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onStarted()
                    }
                })
            },
        ) {
            Text(
                buildAnnotatedString {
                    append("Bắt đầu từ hôm nay, ${Courses.longDate(today)}. Hôm nay là ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Ngày $dayNum") }
                    append(" của ${prog.name}.")
                },
                fontSize = 15.sp, lineHeight = 21.sp, color = Tok.ink,
            )
            Mut("Chuông chạy theo Ngày $dayNum từ chuông kế tiếp. Chế độ mặc định tạm dừng đến hết khóa.")
        }
    }
}
