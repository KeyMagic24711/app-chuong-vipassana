package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.withTransaction
import kotlinx.coroutines.launch
import java.time.LocalDate
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.tr

/** Các thao tác trên chương trình; mỗi thao tác xong đều hẹn lại chuông. */
object ProgramOps {
    private suspend fun done(ctx: Context) = Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)

    /** Chương trình [p] có đang là Chế độ mặc định chạy vòng không. */
    private fun isRunningDefault(ctx: Context, p: Program) = !p.isCourse && Prefs(ctx).defaultProgramId == p.id

    /** Hôm nay Chế độ mặc định đang ở ngày thứ mấy (từ 0). */
    private suspend fun todayIndex(ctx: Context): Int = Plan.defaultDay(ctx, LocalDate.now()).day

    /** Tạo chương trình trống một ngày; thêm ngày sau trong màn chương trình. */
    suspend fun create(ctx: Context, name: String, isCourse: Boolean, groupSit: Boolean): Long {
        val id = AppDb.get(ctx).programs().insert(Program(name = name, isCourse = isCourse, dayCount = 1, groupSit = groupSit))
        done(ctx)
        return id
    }

    suspend fun rename(ctx: Context, p: Program, name: String) {
        AppDb.get(ctx).programs().update(p.copy(name = name))
        done(ctx)
    }

    suspend fun setKind(ctx: Context, p: Program, isCourse: Boolean, groupSit: Boolean) {
        AppDb.get(ctx).programs().update(p.copy(isCourse = isCourse, groupSit = groupSit))
        done(ctx)
    }

    suspend fun duplicate(ctx: Context, p: Program): Long {
        val db = AppDb.get(ctx)
        val id = db.withTransaction {
            val id = db.programs().insert(p.copy(id = 0, name = p.label + tr(" (bản sao)", " (copy)"), createdAt = System.currentTimeMillis()))
            db.bells().insertAll(db.bells().program(p.id).map { it.copy(id = 0, programId = id) })
            id
        }
        done(ctx)
        return id
    }

    suspend fun delete(ctx: Context, p: Program) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            db.bells().deleteProgram(p.id)
            db.programs().delete(p)
        }
        if (Prefs(ctx).defaultProgramId == p.id) Plan.setDefault(ctx, 0)
        done(ctx)
    }

    /**
     * Chèn một ngày trống vào vị trí [at] (0 là đầu danh sách). Khóa thiền: ngày bắt đầu khóa giữ nguyên ngày đã chọn.
     * Chế độ mặc định đang chạy vòng: hôm nay vẫn chạy đúng ngày đang chạy.
     */
    suspend fun insertDay(ctx: Context, p: Program, at: Int) {
        val db = AppDb.get(ctx)
        val pos = at.coerceIn(0, p.dayCount)
        val cur = if (isRunningDefault(ctx, p)) todayIndex(ctx) else -1
        db.withTransaction {
            db.bells().shiftFrom(p.id, pos)
            val l = p.labels().toMutableList()
            l.add(pos, "")
            val start = if (p.isCourse && pos <= p.startIndex) p.startIndex + 1 else p.startIndex
            db.programs().update(p.copy(dayCount = p.dayCount + 1, startIndex = start, startPinned = true).withLabels(l))
        }
        if (cur >= 0) Plan.changeDefaultDay(ctx, p.dayCount + 1, if (pos <= cur) cur + 1 else cur)
        done(ctx)
    }

    /** Chọn ngày [index] làm ngày bắt đầu khóa (ngày khai giảng khi xếp lịch). */
    suspend fun setStart(ctx: Context, p: Program, index: Int) {
        if (index !in 0 until p.dayCount) return
        AppDb.get(ctx).programs().update(p.copy(startIndex = index, startPinned = true))
        done(ctx)
    }

    /** Chế độ mặc định chạy vòng: từ hôm nay chạy theo ngày [index]. */
    suspend fun runToday(ctx: Context, p: Program, index: Int) {
        Plan.changeDefaultDay(ctx, p.dayCount, index)
        done(ctx)
    }

    suspend fun renameDay(ctx: Context, p: Program, day: Int, label: String) {
        val l = p.labels().toMutableList()
        if (day !in l.indices) return
        l[day] = label.trim()
        AppDb.get(ctx).programs().update(p.withLabels(l))
    }

    suspend fun deleteDay(ctx: Context, p: Program, day: Int) {
        if (p.dayCount <= 1) return
        val db = AppDb.get(ctx)
        val cur = if (isRunningDefault(ctx, p)) todayIndex(ctx) else -1
        val count = p.dayCount - 1
        db.withTransaction {
            db.bells().deleteDay(p.id, day)
            db.bells().shiftAfter(p.id, day)
            val l = p.labels().toMutableList().also { if (day in it.indices) it.removeAt(day) }
            val start = (if (day < p.startIndex) p.startIndex - 1 else p.startIndex).coerceIn(0, count - 1)
            db.programs().update(p.copy(dayCount = count, startIndex = start).withLabels(l))
        }
        if (cur >= 0) Plan.changeDefaultDay(ctx, count, (if (day < cur) cur - 1 else cur).coerceIn(0, count - 1))
        done(ctx)
    }

    /** Chuông cũ của các ngày đích được thay bằng chuông của ngày [from]. */
    suspend fun copyDay(ctx: Context, p: Program, from: Int, targets: Collection<Int>) {
        val db = AppDb.get(ctx)
        db.withTransaction {
            val src = db.bells().day(p.id, from)
            targets.filter { it != from }.forEach { t ->
                db.bells().deleteDay(p.id, t)
                db.bells().insertAll(src.map { it.copy(id = 0, day = t) })
            }
        }
        done(ctx)
    }
}

private fun dayLine(bells: List<Bell>): String =
    if (bells.isEmpty()) tr("Chưa có chuông", "No bells yet")
    else tr("${bells.size} chuông", "${bells.size} bells") + " · ${bells.first().hhmm()} – ${bells.last().hhmm()}"

private fun programSub(p: Program, bells: List<Bell>): String {
    val perDay = (0 until p.dayCount).map { d -> bells.count { it.day == d } }
    val lo = perDay.minOrNull() ?: 0
    val hi = perDay.maxOrNull() ?: 0
    val n = if (lo == hi) "$lo" else "$lo–$hi"
    return when {
        p.dayCount == 1 -> tr("1 ngày, lặp hằng ngày · ${bells.size} chuông", "1 day, repeats daily · ${bells.size} bells")
        p.isCourse -> tr("${p.dayCount} ngày · $n chuông mỗi ngày", "${p.dayCount} days · $n bells a day")
        else -> tr("${p.dayCount} ngày chạy vòng · $n chuông mỗi ngày", "${p.dayCount}-day cycle · $n bells a day")
    }
}

@Composable
private fun KindBadges(p: Program, isDefault: Boolean) {
    if (!isDefault && !p.isCourse && !p.groupSit) return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (isDefault) Badge(tr("Mặc định", "Default"), dark = true)
        if (p.isCourse) Badge(tr("Khóa thiền", "Course"))
        if (p.groupSit) Badge(tr("Thiền chung", "Group sitting"))
    }
}

/** Màn tr("Chương trình chuông", "Bell program"): danh sách các chương trình; giữ lâu để mở menu. */
@Composable
fun ProgramsScreen(openDrawer: () -> Unit, onOpen: (Long) -> Unit, onCreate: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
    val bells by db.bells().observeAll().collectAsState(initial = emptyList())
    var defaultId by remember { mutableLongStateOf(Prefs(ctx).defaultProgramId) }
    val resume = rememberResumeTick()
    LaunchedEffect(resume, programs) { defaultId = Plan.defaultProgram(ctx)?.id ?: 0L }
    var menuFor by remember { mutableStateOf<Program?>(null) }

    Scaffold(
        containerColor = pal.surface2,
        topBar = { TopBar(tr("Chương trình chuông", "Bell programs"), openDrawer) },
        floatingActionButton = { GoldFab(tr("Tạo chương trình", "New program"), onCreate) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Muted(tr("Chạm để xem và sửa. Giữ lâu để đặt làm Chế độ mặc định, đổi tên, nhân bản hoặc xóa. Chế độ mặc định chạy khi không có khóa thiền.",
                    "Tap to view and edit. Hold for default mode, rename, duplicate or delete. The default mode runs when no course is on."), size = 13)
            }
            items(programs, key = { it.id }) { p ->
                val isDefault = p.id == defaultId
                SoftCard(highlight = isDefault, onClick = { onOpen(p.id) }, onLongClick = { menuFor = p }) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.label, color = pal.ink, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Muted(programSub(p, bells.filter { it.programId == p.id }), size = 13)
                        KindBadges(p, isDefault)
                    }
                }
            }
        }
    }
    menuFor?.let { p ->
        ProgramMenu(p, p.id == defaultId, onDismiss = { menuFor = null }, onDefaultChanged = { defaultId = it }, onDeleted = {}, onDuplicated = onOpen)
    }
}

/** Menu của một chương trình (giữ lâu ở danh sách hoặc nút ⋮). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgramMenu(
    p: Program, isDefault: Boolean, onDismiss: () -> Unit, onDefaultChanged: (Long) -> Unit,
    onDeleted: () -> Unit, onDuplicated: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var askUnset by remember { mutableStateOf(false) }
    val gate = rememberGate()
    val reason = tr("Sửa chương trình Khóa thiền cần mật khẩu quản trị.", "Editing a course program needs the admin password.")
    fun guarded(action: () -> Unit) = if (p.isCourse) gate.require(reason, action) else action()
    /** Chương trình đang có trong Lịch khóa thiền thì không cho xóa hay bỏ Khóa thiền. */
    fun unlessScheduled(action: () -> Unit) {
        scope.launch {
            val i = Courses.inSchedule(ctx, p.id)
            if (i != null) info = tr(
                "Chương trình này đang có trong Lịch khóa thiền (khóa ${Courses.dm(i.first)} – ${Courses.dm(i.last)}) nên không đổi hay xóa được. Xóa khóa đó khỏi Lịch khóa thiền trước.",
                "This program is in the course schedule (${Courses.dm(i.first)} – ${Courses.dm(i.last)}), so it cannot be changed or deleted. Remove that course first.",
            )
            else action()
        }
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = pal.card) {
        Column(Modifier.padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text(p.label, color = pal.title, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 20.dp))
            Muted(tr("Tùy chọn chương trình", "Program options"), Modifier.padding(horizontal = 20.dp, vertical = 4.dp), size = 13)
            if (!p.isCourse) {
                SettingRow(Ico.Star, if (isDefault) tr("Bỏ Chế độ mặc định", "Remove default mode") else tr("Đặt làm Chế độ mặc định", "Set as default mode"),
                    sub = if (isDefault) tr("Khi không có khóa thiền, chuông sẽ không kêu", "With no course on, no bells will ring")
                    else tr("Chạy hằng ngày khi không có khóa thiền, bắt đầu từ Ngày 1 vào hôm nay", "Runs daily when no course is on, starting at Day 1 today"),
                    onClick = {
                        if (isDefault) askUnset = true
                        else scope.launch {
                            Plan.setDefault(ctx, p.id); onDefaultChanged(p.id)
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED); onDismiss()
                        }
                    })
            }
            SettingRow(Ico.Edit, tr("Đổi tên", "Rename"), onClick = { guarded { rename = true } })
            SettingRow(Ico.Copy, tr("Nhân bản", "Duplicate"), sub = tr("Tạo bản sao để sửa thành chương trình khác", "Make a copy to edit into another program"), onClick = {
                scope.launch { val id = ProgramOps.duplicate(ctx, p); onDismiss(); onDuplicated(id) }
            })
            SettingRow(Ico.Cal, tr("Khóa thiền", "Course"),
                sub = tr("Chạy theo Lịch khóa thiền; sửa khi khóa đang chạy cần mật khẩu", "Runs from the course schedule; edits need the password"),
                trailing = {
                    AppSwitch(p.isCourse, { on ->
                        when {
                            on && isDefault -> info = tr("Chương trình này đang là Chế độ mặc định nên không đổi thành khóa thiền được. Bỏ Chế độ mặc định trước.",
                                "This program is the default mode, so it cannot become a course. Remove the default mode first.")
                            !on -> unlessScheduled { guarded { scope.launch { ProgramOps.setKind(ctx, p, false, p.groupSit) } } }
                            else -> scope.launch { ProgramOps.setKind(ctx, p, true, p.groupSit) }
                        }
                    })
                })
            SettingRow(Ico.Users, tr("Thiền chung", "Group sitting"),
                sub = tr("Màn chuông đang kêu có thanh tua bài tụng", "The ringing screen gets a seek bar"),
                trailing = { AppSwitch(p.groupSit, { on -> guarded { scope.launch { ProgramOps.setKind(ctx, p, p.isCourse, on) } } }) })
            SettingRow(Ico.Trash, tr("Xóa chương trình", "Delete program"), danger = true, onClick = {
                unlessScheduled { guarded { askDelete = true } }
            })
        }
    }

    info?.let { InfoDialog(it) { info = null } }
    GateDialog(gate)
    if (rename) {
        TextDialog(tr("Đổi tên chương trình", "Rename program"), tr("Tên chương trình", "Program name"), p.label, onDismiss = { rename = false }) {
            scope.launch { ProgramOps.rename(ctx, p, it) }; rename = false
        }
    }
    if (askUnset) {
        AppDialog(tr("Bỏ Chế độ mặc định?", "Remove default mode?"), { askUnset = false }, confirm = tr("Bỏ", "Remove"), danger = true, onConfirm = {
            askUnset = false
            scope.launch { Plan.setDefault(ctx, 0); onDefaultChanged(0); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED); onDismiss() }
        }) {
            Muted(tr("Khi không có khóa thiền nào đang chạy, chuông sẽ không kêu cho đến khi chọn một chương trình làm Chế độ mặc định.",
                "When no course is running, no bells will ring until a program is set as the default mode."))
        }
    }
    if (askDelete) {
        AppDialog(tr("Xóa chương trình ${p.label}?", "Delete ${p.label}?"), { askDelete = false }, confirm = tr("Xóa", "Delete"), danger = true, onConfirm = {
            askDelete = false
            scope.launch { ProgramOps.delete(ctx, p); if (isDefault) onDefaultChanged(0); onDismiss(); onDeleted() }
        }) {
            Muted(tr("Toàn bộ ngày và chuông của chương trình này sẽ bị xóa, không lấy lại được.", "All days and bells of this program will be deleted for good.") +
                if (isDefault) tr(" Đây là Chế độ mặc định: xóa xong, ngày thường sẽ không có chuông.", " It is the default mode: ordinary days will have no bells.") else "")
        }
    }
}

/** Danh sách chuông của một ngày trong chương trình. */
@Composable
private fun DayBells(
    p: Program, day: Int, header: @Composable () -> Unit, pad: PaddingValues,
    onEdit: (Long) -> Unit, onDuplicate: (Long) -> Unit,
) {
    val gate = rememberGate()
    val reason = tr("Sửa chương trình Khóa thiền cần mật khẩu quản trị.", "Editing a course program needs the admin password.")
    fun guarded(action: () -> Unit) = if (p.isCourse) gate.require(reason, action) else action()
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val bells by remember(p.id, day) { db.bells().observeDay(p.id, day) }.collectAsState(initial = null)
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val tones = remember(ringtones) { ringtones.associateBy { it.id } }
    var deleteAsk by remember { mutableStateOf<Bell?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().padding(pad),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { header() }
        val list = bells
        if (list != null && list.isEmpty()) item {
            Muted(tr("Ngày này chưa có chuông nào. Bấm nút + để thêm chuông.", "No bells on this day yet. Tap + to add one."), Modifier.padding(vertical = 24.dp))
        }
        items(list.orEmpty(), key = { it.id }) { b ->
            BellCard(
                b = b, ringtoneName = soundLabel(b, tones), past = false,
                onEdit = { onEdit(b.id) }, onDuplicate = { onDuplicate(b.id) }, onDelete = { deleteAsk = b },
                onToggle = { on -> guarded { scope.launch { db.bells().update(b.copy(enabled = on)); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED) } } },
            )
        }
    }
    deleteAsk?.let { b ->
        DeleteBellDialog(b, onDismiss = { deleteAsk = null }, where = p.label + if (p.dayCount > 1) " · " + p.dayName(day) else "") {
            deleteAsk = null
            guarded { scope.launch { db.bells().delete(b); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED) } }
        }
    }
    GateDialog(gate)
}

/** Một chương trình: một ngày thì hiện thẳng danh sách chuông, nhiều ngày thì hiện danh sách ngày. */
@Composable
fun ProgramScreen(
    programId: Long,
    onBack: () -> Unit,
    onOpenDay: (Int) -> Unit,
    onEdit: (Long) -> Unit,
    onAdd: (programId: Long, day: Int) -> Unit,
    onDuplicate: (Long) -> Unit,
    onOpenProgram: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val program by remember(programId) { db.programs().observe(programId) }.collectAsState(initial = null)
    val bells by remember(programId) { db.bells().observeProgram(programId) }.collectAsState(initial = emptyList())
    var menu by remember { mutableStateOf(false) }
    var dayMenu by remember { mutableStateOf<Int?>(null) }
    var defaultId by remember { mutableLongStateOf(Prefs(ctx).defaultProgramId) }
    var todayIdx by remember { mutableIntStateOf(-1) }
    var tick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val p = program
    LaunchedEffect(p, defaultId, tick) {
        todayIdx = if (p != null && p.id == defaultId && !p.isCourse) Plan.defaultDay(ctx, LocalDate.now()).day else -1
    }

    Scaffold(
        containerColor = pal.surface2,
        topBar = { TopBar(p?.label ?: "", onBack = onBack) { IconBtn(Ico.More, tr("Tùy chọn chương trình", "Program options"), { menu = true }) } },
        floatingActionButton = { if (p != null && p.dayCount == 1) GoldFab("", { onAdd(p.id, 0) }, tr("Thêm chuông", "Add bell")) },
    ) { pad ->
        if (p == null) return@Scaffold
        val isDefault = p.id == defaultId
        val head: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Muted(programSub(p, bells), size = 13)
                KindBadges(p, isDefault)
                if (!p.isCourse && !isDefault) Muted(tr("Chương trình này chưa chạy. Muốn dùng hằng ngày thì bấm ⋮ và chọn Đặt làm Chế độ mặc định.",
                    "This program is not running. To use it daily, choose Set as default mode in the ⋮ menu."), size = 13)
                if (p.isCourse && p.dayCount > 1) Muted(tr("Ngày bắt đầu khóa: ${p.dayName(p.startIndex)}. Các ngày trước đó chạy trước ngày khai giảng.",
                    "Course starts on ${p.dayName(p.startIndex)}. Earlier days run before the opening day."), size = 13)
            }
        }
        if (p.dayCount == 1) {
            DayBells(p, 0, header = head, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate)
        } else LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { head() }
            items((0 until p.dayCount).toList(), key = { it }) { d ->
                val label = p.shownLabel(d)
                SoftCard(highlight = d == todayIdx, onClick = { onOpenDay(d) }, onLongClick = { dayMenu = d }) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.dayName(d) + if (label.isNotEmpty()) " · $label" else "", color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Muted(dayLine(bells.filter { it.day == d }), size = 13)
                        }
                        when {
                            p.isCourse && d == p.startIndex -> Badge(tr("Bắt đầu khóa", "Opening day"), dark = true)
                            d == todayIdx -> Badge(tr("Hôm nay", "Today"), dark = true)
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineButton(tr("Thêm ngày", "Add day"), {
                        val add = { scope.launch { ProgramOps.insertDay(ctx, p, p.dayCount); tick++ }; Unit }
                        if (p.isCourse) gate.require(tr("Sửa chương trình Khóa thiền cần mật khẩu quản trị.", "Editing a course program needs the admin password."), add)
                        else add()
                    }, icon = Ico.Plus)
                    Muted(tr("Chạm vào một ngày để xem và sửa chuông. Giữ lâu để chèn ngày, đặt tên, sao chép chuông hoặc xóa ngày.",
                        "Tap a day to view and edit its bells. Hold to insert, name, copy bells or delete."), size = 13)
                }
            }
        }
    }

    if (menu && p != null) ProgramMenu(p, p.id == defaultId, onDismiss = { menu = false }, onDefaultChanged = { defaultId = it }, onDeleted = onBack, onDuplicated = onOpenProgram)
    val d = dayMenu
    if (d != null && p != null) DayMenu(p, d, isToday = d == todayIdx, onDismiss = { dayMenu = null }, onChanged = { tick++ })
    GateDialog(gate)
}

/** Một ngày của chương trình nhiều ngày. */
@Composable
fun ProgramDayScreen(
    programId: Long, day: Int, onBack: () -> Unit,
    onEdit: (Long) -> Unit, onAdd: (programId: Long, day: Int) -> Unit, onDuplicate: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val program by remember(programId) { db.programs().observe(programId) }.collectAsState(initial = null)
    var menu by remember { mutableStateOf(false) }
    val p = program
    Scaffold(
        containerColor = pal.surface2,
        topBar = {
            TopBar(if (p != null) p.dayName(day) + " · " + p.label else "", onBack = onBack) {
                IconBtn(Ico.More, tr("Tùy chọn của ngày", "Day options"), { menu = true })
            }
        },
        floatingActionButton = { GoldFab("", { onAdd(programId, day) }, tr("Thêm chuông", "Add bell")) },
    ) { pad ->
        if (p == null) return@Scaffold
        if (day >= p.dayCount) { LaunchedEffect(Unit) { onBack() }; return@Scaffold }
        DayBells(p, day, header = {
            val label = p.shownLabel(day)
            if (label.isNotEmpty()) Text(label, color = pal.gold, fontWeight = FontWeight.Medium)
        }, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate)
    }
    if (menu && p != null) DayMenu(p, day, isToday = false, onDismiss = { menu = false }, onDeleted = onBack)
}

/** Menu của một ngày: ngày bắt đầu, chèn ngày, đặt tên, sao chép chuông, xóa. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DayMenu(p: Program, day: Int, isToday: Boolean, onDismiss: () -> Unit, onDeleted: () -> Unit = {}, onChanged: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val reason = tr("Sửa chương trình Khóa thiền cần mật khẩu quản trị.", "Editing a course program needs the admin password.")
    fun guarded(action: () -> Unit) = if (p.isCourse) gate.require(reason, action) else action()
    fun act(op: suspend () -> Unit) = guarded { scope.launch { op(); onChanged(); onDismiss() } }
    var rename by remember { mutableStateOf(false) }
    var copy by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    val isDefault = !p.isCourse && Prefs(ctx).defaultProgramId == p.id
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = pal.card) {
        Column(Modifier.padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text(p.dayName(day) + " · " + p.label, color = pal.title, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(6.dp))
            if (p.isCourse && day != p.startIndex) SettingRow(Ico.Flag, tr("Đặt làm ngày bắt đầu khóa", "Set as opening day"),
                sub = tr("Ngày khai giảng khi xếp lịch; các ngày trước đó chạy trước ngày khai giảng", "The opening day when scheduling"),
                onClick = { act { ProgramOps.setStart(ctx, p, day) } })
            if (isDefault && !isToday) SettingRow(Ico.Flag, tr("Hôm nay chạy theo ngày này", "Run this day today"),
                sub = tr("Từ hôm nay chương trình chạy vòng tiếp từ ${p.dayName(day)}", "From today the cycle continues from ${p.dayName(day)}"),
                onClick = { scope.launch { ProgramOps.runToday(ctx, p, day); onChanged(); onDismiss() } })
            SettingRow(Ico.Plus, tr("Chèn ngày trống phía trước", "Insert empty day before"), onClick = { act { ProgramOps.insertDay(ctx, p, day) } })
            SettingRow(Ico.Plus, tr("Chèn ngày trống phía sau", "Insert empty day after"), onClick = { act { ProgramOps.insertDay(ctx, p, day + 1) } })
            SettingRow(Ico.Edit, tr("Đặt tên ngày", "Name this day"), p.label(day), onClick = { guarded { rename = true } })
            if (p.dayCount > 1) SettingRow(Ico.Copy, tr("Sao chép chuông sang ngày khác", "Copy bells to other days"), onClick = { copy = true })
            if (p.dayCount > 1) SettingRow(Ico.Trash, tr("Xóa ngày này", "Delete this day"), danger = true, onClick = { guarded { askDelete = true } })
        }
    }

    if (rename) TextDialog(tr("Tên ngày", "Day name"), tr("Ví dụ: Ngày Vipassana", "e.g. Vipassana day"), p.label(day), allowEmpty = true, onDismiss = { rename = false }) {
        rename = false; scope.launch { ProgramOps.renameDay(ctx, p, day, it); onDismiss() }
    }
    if (copy) {
        val targets = remember { mutableStateListOf<Int>() }
        AppDialog(tr("Sao chép chuông của ${p.dayName(day)}", "Copy bells of ${p.dayName(day)}"), { copy = false },
            confirm = tr("Sao chép sang ${targets.size} ngày", "Copy to ${targets.size} days"), confirmEnabled = targets.isNotEmpty(),
            onConfirm = { val t = targets.toList(); copy = false; act { ProgramOps.copyDay(ctx, p, day, t) } }) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0 until p.dayCount).filter { it != day }.forEach { d ->
                    FilterChip(selected = d in targets, onClick = { if (d in targets) targets.remove(d) else targets.add(d) }, label = { Text(p.dayName(d)) })
                }
            }
            Muted(tr("Chuông cũ của các ngày được chọn sẽ được thay bằng chuông của ${p.dayName(day)}.",
                "Bells of the chosen days will be replaced by the bells of ${p.dayName(day)}."), size = 13)
        }
    }
    if (askDelete) {
        AppDialog(tr("Xóa ${p.dayName(day)}?", "Delete ${p.dayName(day)}?"), { askDelete = false }, confirm = tr("Xóa ngày", "Delete day"), danger = true,
            onConfirm = { askDelete = false; scope.launch { ProgramOps.deleteDay(ctx, p, day); onChanged(); onDismiss(); onDeleted() } }) {
            Muted(tr("Các chuông của ngày này sẽ bị xóa; các ngày sau lùi lên một số.", "Bells of this day are deleted; later days move up by one."))
        }
    }
    GateDialog(gate)
}

@Composable
fun InfoDialog(text: String, onDismiss: () -> Unit) {
    AppDialog(tr("Lưu ý", "Note"), onDismiss, confirm = tr("Đã hiểu", "OK"), onConfirm = onDismiss, dismiss = null) { Muted(text) }
}

@Composable
fun TextDialog(title: String, label: String, initial: String, allowEmpty: Boolean = false, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var v by remember { mutableStateOf(initial) }
    AppDialog(title, onDismiss, confirm = tr("Lưu", "Save"), confirmEnabled = allowEmpty || v.isNotBlank(), onConfirm = { onSave(v.trim()) }) {
        OutlinedTextField(value = v, onValueChange = { v = it }, placeholder = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

/** Màn "Tạo chương trình": chỉ có tên và hai ô tích Khóa thiền / Thiền chung. */
@Composable
fun CreateProgramScreen(onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var isCourse by remember { mutableStateOf(false) }
    var groupSit by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun create() {
        if (name.isBlank()) { nameError = true; return }
        if (busy) return
        busy = true
        scope.launch { onCreated(ProgramOps.create(ctx, name.trim(), isCourse, groupSit)) }
    }

    PageScaffold(tr("Tạo chương trình", "New program"), onBack) {
        OutlinedTextField(
            value = name, onValueChange = { name = it; nameError = false },
            label = { Text(tr("Tên chương trình", "Program name")) }, placeholder = { Text(tr("Ví dụ: Khóa 10 ngày", "e.g. 10-day course")) },
            isError = nameError, supportingText = { if (nameError) Text(tr("Cần nhập tên chương trình", "Enter a name")) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        SettingGroup(null) {
            CheckRow(isCourse, tr("Khóa thiền", "Course"), tr("Chạy theo Lịch khóa thiền, có ngày bắt đầu khóa; sửa khi khóa đang chạy cần mật khẩu",
                "Runs from the course schedule; edits during a course need the password")) { isCourse = it }
            CheckRow(groupSit, tr("Thiền chung", "Group sitting"), tr("Màn chuông đang kêu có thanh tua bài tụng", "The ringing screen gets a seek bar")) { groupSit = it }
        }
        Muted(tr("Không tích ô nào là chương trình thường, dùng làm Chế độ mặc định. Tạo xong sẽ mở chương trình để thêm chuông và thêm ngày.",
            "With neither ticked it is a normal program for the default mode. After creating, add bells and days."), size = 13)
        PrimaryButton(tr("Tạo", "Create"), { create() }, enabled = !busy)
    }
}

@Composable
private fun CheckRow(checked: Boolean, title: String, sub: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onChange, colors = CheckboxDefaults.colors(checkedColor = pal.primary))
        Column(Modifier.padding(start = 4.dp)) {
            Text(title, color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            Muted(sub, size = 12)
        }
    }
}
