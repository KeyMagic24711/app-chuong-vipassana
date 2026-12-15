package vn.chuongthien.app.ui

import vn.chuongthien.app.data.Undo
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.withTransaction
import kotlinx.coroutines.launch
import java.time.LocalDate
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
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

    suspend fun duplicate(ctx: Context, p: Program, name: String = p.label + tr(" (bản sao)", " (copy)")): Long {
        val db = AppDb.get(ctx)
        val id = db.withTransaction {
            val id = db.programs().insert(p.copy(id = 0, name = name, createdAt = System.currentTimeMillis()))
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
     * Đọc lại chương trình từ CSDL để bấm "Thêm ngày" liên tiếp không bị mất ngày (bản trên màn có thể chưa kịp cập nhật).
     */
    suspend fun insertDay(ctx: Context, old: Program, at: Int) {
        val db = AppDb.get(ctx)
        val p = db.programs().get(old.id) ?: return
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

fun programSub(p: Program, bells: List<Bell>): String {
    val perDay = (0 until p.dayCount).map { d -> bells.count { it.day == d } }
    val lo = perDay.minOrNull() ?: 0
    val hi = perDay.maxOrNull() ?: 0
    val n = if (lo == hi) "$lo" else "$lo–$hi"
    return when {
        p.dayCount == 1 -> tr("1 ngày · %d chuông", "1 day · %d bells").format(bells.size)
        else -> tr("%d ngày · %s chuông mỗi ngày", "%d days · %s bells a day").format(p.dayCount, n)
    }
}

@Composable
private fun KindBadges(p: Program, isDefault: Boolean) {
    if (!isDefault && !p.isCourse && !p.groupSit) return
    // Xếp dọc để hai nhãn vẫn vừa khi chữ to.
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (isDefault) Badge(tr("Chế độ mặc định", "Default mode"), dark = true)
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
    /** Chương trình đang mở menu giữ lâu, kèm số lần mở (mỗi lần mở là một phiên mới). */
    var menu by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var opens by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = pal.bg,
        topBar = { TopBar(tr("Chương trình chuông", "Bell programs"), openDrawer, help = programsHelp()) },
        floatingActionButton = { GoldFab(tr("Tạo chương trình", "New program"), onCreate) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Muted(tr("Mỗi chương trình là một bộ giờ chuông xếp theo ngày. Chế độ mặc định là chương trình áp dụng khi không có khóa thiền nào được cài.",
                    "Each program is a set of bell times arranged by day. The default mode is the program used when no course is scheduled."), size = 13)
            }
            items(programs, key = { it.id }) { p ->
                val isDefault = p.id == defaultId
                Box {
                    // Như mockup: nền trắng, thẻ be, nhãn Khóa thiền / Chế độ mặc định nằm bên phải cạnh mũi tên.
                    SoftCard(onClick = { onOpen(p.id) }, onLongClick = { menu = p.id to ++opens }) {
                        Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(p.label, color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Muted(programSub(p, bells.filter { it.programId == p.id }), size = 13)
                            }
                            KindBadges(p, isDefault)
                            Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.padding(start = 4.dp).size(18.dp))
                        }
                    }
                    menu?.takeIf { it.first == p.id }?.let { (_, n) ->
                        key(n) {
                            ProgramMenu(p, isDefault, onDismiss = { menu = null }, onDefaultChanged = { defaultId = it }, onDeleted = {}, onDuplicated = onOpen)
                        }
                    }
                }
            }
        }
    }
}

/** Một mục menu: hiện trong menu sổ tại chỗ (giữ lâu) hoặc trong bảng tùy chọn (nút ⋮). */
private class MenuItem(val icon: ImageVector, val title: String, val sub: String? = null, val danger: Boolean = false, val onClick: () -> Unit)

/** Bảng tùy chọn trượt từ dưới (giữ lâu một dòng hoặc nút ⋮), như v0.1.19; [extra] là các dòng công tắc. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionsMenu(open: Boolean, title: String, subtitle: String?, items: List<MenuItem>, onDismiss: () -> Unit, extra: @Composable () -> Unit = {}) {
    if (!open) return
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = pal.card) {
        Column(Modifier.padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text(title, color = pal.title, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 20.dp))
            if (subtitle != null) Muted(subtitle, Modifier.padding(horizontal = 20.dp, vertical = 4.dp), size = 13)
            extra()
            items.forEach { m -> SettingRow(m.icon, m.title, sub = m.sub, danger = m.danger, onClick = m.onClick) }
        }
    }
}

/**
 * Tùy chọn của một chương trình (giữ lâu ở danh sách, hoặc nút ⋮): Chế độ mặc định, Đổi tên, Nhân bản, Xóa,
 * cùng công tắc Khóa thiền, Thiền chung.
 * Mỗi lần mở là một phiên mới (gọi trong key()), đóng mọi hộp thoại thì gọi [onDismiss].
 */
@Composable
private fun ProgramMenu(
    p: Program, isDefault: Boolean, onDismiss: () -> Unit, onDefaultChanged: (Long) -> Unit,
    onDeleted: () -> Unit, onDuplicated: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(true) }
    var info by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf(false) }
    var dup by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var askUnset by remember { mutableStateOf(false) }
    var delNote by remember { mutableStateOf("") }
    val undo = LocalUndo.current
    val gate = rememberGate()
    val reason = programReason(p)
    fun guarded(action: () -> Unit) = gate.require(Act.editProgram(p.isCourse), reason, action)
    /** Chương trình đang có trong Lịch khóa thiền thì không cho xóa hay bỏ Khóa thiền. */
    fun unlessScheduled(action: () -> Unit) {
        scope.launch {
            val i = Courses.inSchedule(ctx, p.id)
            if (i != null) info = tr(
                "Chương trình này đang có trong Lịch khóa thiền (khóa %s → %s) nên không đổi hay xóa được. Xóa khóa đó khỏi Lịch khóa thiền trước.",
                "This program is in the course schedule (%s → %s), so it cannot be changed or deleted. Remove that course first.",
            ).format(Courses.dm(i.first), Courses.dm(i.last))
            else action()
        }
    }
    fun pick(action: () -> Unit) { open = false; action() }
    val items = buildList {
        if (!p.isCourse) add(MenuItem(Ico.Star, if (isDefault) tr("Bỏ Chế độ mặc định", "Remove default mode") else tr("Đặt làm Chế độ mặc định", "Set as default mode"),
            sub = if (isDefault) null else tr("Chạy lặp mỗi ngày khi không có khóa nào", "Repeats every day when no course is on")) {
            pick {
                gate.require(Act.DEFAULT_MODE, defaultReason()) {
                    if (isDefault) askUnset = true
                    else scope.launch {
                        Plan.setDefault(ctx, p.id); onDefaultChanged(p.id)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED); onDismiss()
                    }
                }
            }
        })
        add(MenuItem(Ico.Edit, tr("Đổi tên chương trình", "Rename program")) { pick { guarded { rename = true } } })
        add(MenuItem(Ico.Copy, tr("Nhân bản chương trình", "Duplicate program"),
            sub = tr("Tạo bản sao để sửa thành chương trình khác", "Make a copy to edit into another program")) { pick { gate.require(Act.PROGRAM_EDIT, programReason(null)) { dup = true } } })
        add(MenuItem(Ico.Trash, tr("Xóa chương trình", "Delete program"), danger = true) {
            pick { unlessScheduled { gate.require(Act.PROGRAM_DELETE, tr("Xóa chương trình cần mật khẩu quản trị.", "Deleting a program needs the admin password.")) { askDelete = true } } }
        })
    }
    OptionsMenu(open, p.label, tr("Tùy chọn chương trình", "Program options"), items, onDismiss) {
        SettingRow(Ico.Cal, tr("Khóa thiền", "Course"),
            sub = tr("Chạy theo Lịch khóa thiền; sửa chuông ở Hôm nay khi khóa đang chạy chỉ đổi khóa đó", "Runs from the course schedule; editing bells on Today during the course changes that course only"),
            trailing = {
                AppSwitch(p.isCourse, { on ->
                    when {
                        on && isDefault -> info = tr("Chương trình này đang là Chế độ mặc định nên không đổi thành khóa thiền được. Bỏ Chế độ mặc định trước.",
                            "This program is the default mode, so it cannot become a course. Remove the default mode first.")
                        !on -> unlessScheduled { guarded { scope.launch { ProgramOps.setKind(ctx, p, false, p.groupSit) } } }
                        else -> guarded { scope.launch { ProgramOps.setKind(ctx, p, true, false) } }
                    }
                })
            })
        SettingRow(Ico.Users, tr("Thiền chung", "Group sitting"),
            sub = tr("Khi chuông kêu có thanh tua bài", "The ringing screen gets a seek bar"),
            trailing = { AppSwitch(p.groupSit, { on -> guarded { scope.launch { ProgramOps.setKind(ctx, p, if (on) false else p.isCourse, on) } } }) })
    }

    info?.let { InfoDialog(it) { info = null; if (!open) onDismiss() } }
    GateDialog(gate)
    if (rename) {
        TextDialog(tr("Đổi tên chương trình", "Rename program"), tr("Tên chương trình", "Program name"), p.label, onDismiss = { rename = false; onDismiss() }) {
            scope.launch { ProgramOps.rename(ctx, p, it) }; rename = false; onDismiss()
        }
    }
    if (dup) {
        var name by remember { mutableStateOf(p.label + tr(" (bản sao)", " (copy)")) }
        AppDialog(tr("Nhân bản chương trình", "Duplicate program"), { dup = false; onDismiss() }, confirm = tr("Tạo bản sao", "Make copy"), confirmEnabled = name.isNotBlank(), onConfirm = {
            dup = false
            scope.launch { val id = ProgramOps.duplicate(ctx, p, name.trim()); onDismiss(); onDuplicated(id) }
        }) {
            Muted(tr("Tạo bản sao của %s, gồm %d ngày và toàn bộ chuông.", "Copies %s with its %d days and all bells.").format(p.label, p.dayCount))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Tên bản sao", "Copy name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
    if (askUnset) {
        AppDialog(tr("Bỏ Chế độ mặc định?", "Remove default mode?"), { askUnset = false; onDismiss() }, confirm = tr("Bỏ mặc định", "Remove default"), danger = true, onConfirm = {
            askUnset = false
            scope.launch { Plan.setDefault(ctx, 0); onDefaultChanged(0); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED); onDismiss() }
        }) {
            Muted(tr("%s sẽ không còn là Chế độ mặc định. Khi không có khóa thiền nào chạy, sẽ không có chuông nào kêu.",
                "%s will no longer be the default mode. When no course is running, no bells will ring.").format(p.label))
        }
    }
    if (askDelete) {
        LaunchedEffect(Unit) { delNote = "" }
        AppDialog(tr("Xóa chương trình %s?", "Delete %s?").format(p.label), { askDelete = false; onDismiss() }, confirm = tr("Xóa chương trình", "Delete program"),
            dismiss = tr("Không xóa", "Keep"), danger = true, onConfirm = {
                askDelete = false
                scope.launch {
                    val snap = Undo.snapProgram(ctx, p)
                    ProgramOps.delete(ctx, p)
                    if (isDefault) onDefaultChanged(0)
                    undo?.offer(UndoState.Item(tr("Đã xóa chương trình %s", "Program %s deleted").format(p.label), undo = {
                        Undo.restoreProgram(ctx, snap)
                        if (snap.wasDefault) onDefaultChanged(p.id)
                    }))
                    onDismiss(); onDeleted()
                }
            }) {
            Muted(tr("Xóa luôn %d ngày và toàn bộ chuông trong chương trình. Không lấy lại được, trừ khi nhập lại file sao lưu.",
                "Deletes its %d days and all bells. It cannot be undone except by importing a backup.").format(p.dayCount) +
                if (isDefault) tr(" Đây là Chế độ mặc định: xóa xong, khi không có khóa sẽ không có chuông.", " It is the default mode: with no course on, no bells will ring.") else "")
        }
    }
}

/** Danh sách chuông của một ngày trong chương trình. */
@Composable
private fun DayBells(
    p: Program, day: Int, header: @Composable () -> Unit, pad: PaddingValues,
    onEdit: (Long) -> Unit, onDuplicate: (Long) -> Unit, onAdd: () -> Unit,
) {
    val gate = rememberGate()
    val reason = programReason(p)
    fun guarded(action: () -> Unit) = gate.require(Act.editProgram(p.isCourse), reason, action)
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
            Column(Modifier.padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Muted(tr("Ngày này chưa có chuông nào.", "No bells on this day yet."))
                PrimaryButton(tr("Thêm chuông", "Add bell"), onAdd, Modifier.fillMaxWidth())
            }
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
    var menu by remember { mutableIntStateOf(0) }
    var dayMenu by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var opens by remember { mutableIntStateOf(0) }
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
        containerColor = pal.bg,
        topBar = {
            TopBar(p?.label ?: "", onBack = onBack) {
                Box {
                    IconBtn(Ico.More, tr("Tùy chọn chương trình", "Program options"), { menu = ++opens })
                    if (menu > 0 && p != null) key(menu) { ProgramMenu(p, p.id == defaultId, onDismiss = { menu = 0 }, onDefaultChanged = { defaultId = it }, onDeleted = onBack, onDuplicated = onOpenProgram) }
                }
            }
        },
        // Chương trình Khóa thiền luôn đi theo ngày: thêm ngày trước, rồi chạm từng ngày để thêm chuông.
        floatingActionButton = { if (p != null && p.dayCount == 1 && !p.isCourse) GoldFab("", { onAdd(p.id, 0) }, tr("Thêm chuông", "Add bell")) },
    ) { pad ->
        if (p == null) return@Scaffold
        val isDefault = p.id == defaultId
        val head: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Muted(
                        if (p.dayCount > 1 && p.isCourse && p.firstNum != 0) tr("%d ngày, từ %s đến %s", "%d days, %s to %s").format(p.dayCount, p.dayName(0), p.dayName(p.dayCount - 1))
                        else programSub(p, bells), Modifier.weight(1f), size = 13,
                    )
                    KindBadges(p, isDefault)
                }
                if (!p.isCourse && !isDefault) Muted(tr("Chương trình này chưa chạy. Muốn dùng hằng ngày thì bấm ⋮ và chọn Đặt làm Chế độ mặc định.",
                    "This program is not running. To use it daily, choose Set as default mode in the ⋮ menu."), size = 13)
                // Như mockup: dòng Ngày bắt đầu khóa trong khung be, có cờ vàng.
                if (p.isCourse && p.dayCount > 1) SoftCard {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Icon(Ico.Flag, null, tint = pal.gold, modifier = Modifier.padding(top = 2.dp, end = 8.dp).size(16.dp))
                        Column {
                            val l = p.shownLabel(p.startIndex)
                            Text(tr("Ngày bắt đầu khóa: %s", "Opening day: %s").format(p.dayName(p.startIndex)) + (if (l.isNotEmpty()) " · $l" else ""),
                                color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
                            Muted(tr("Là ngày khai giảng khi xếp lịch. Giữ lâu một ngày để chọn ngày khác.", "It is the opening day when scheduling. Hold a day to choose another."), size = 13)
                        }
                    }
                }
            }
        }
        if (p.dayCount == 1 && !p.isCourse) {
            DayBells(p, 0, header = head, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate, onAdd = { onAdd(p.id, 0) })
        } else LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { head() }
            if (bells.isEmpty()) item(key = "steps") {
                SoftCard(highlight = true) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Chương trình chưa có chuông", "This program has no bells yet"), color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Muted(
                            if (p.isCourse) tr("Bước 1: thêm đủ các ngày của khóa. Ngày 0 là ngày khai giảng; giữ lâu một ngày để chèn ngày trước hoặc sau. Bước 2: chạm vào từng ngày để thêm chuông.",
                                "Step 1: add all the days of the course. Day 0 is the opening day; hold a day to insert one before or after. Step 2: tap each day to add its bells.")
                            else tr("Bước 1: thêm đủ các ngày. Bước 2: chạm vào từng ngày để thêm chuông.", "Step 1: add the days. Step 2: tap each day to add its bells."),
                            size = 13,
                        )
                        PrimaryButton(tr("Thêm ngày", "Add day"), {
                            val add = { scope.launch { ProgramOps.insertDay(ctx, p, Int.MAX_VALUE); tick++ }; Unit }
                            gate.require(Act.editProgram(p.isCourse), programReason(p), add)
                        }, Modifier.fillMaxWidth())
                    }
                }
            }
            items((0 until p.dayCount).toList(), key = { it }) { d ->
                val label = p.shownLabel(d)
                Box {
                SoftCard(highlight = d == todayIdx, onClick = { onOpenDay(d) }, onLongClick = { dayMenu = d to ++opens }) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.dayName(d), color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Muted(dayLine(bells.filter { it.day == d }), size = 13)
                        }
                        // Như mockup: tên ngày là nhãn nhỏ bên phải, cạnh nhãn Bắt đầu khóa / Hôm nay.
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (label.isNotEmpty()) Badge(label, modifier = Modifier.widthIn(max = 120.dp))
                            when {
                                p.isCourse && d == p.startIndex -> Badge(tr("Bắt đầu khóa", "Opening day"), dark = true)
                                d == todayIdx -> Badge(tr("Hôm nay", "Today"), dark = true)
                            }
                        }
                        Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.padding(start = 6.dp).size(18.dp))
                    }
                }
                dayMenu?.takeIf { it.first == d }?.let { (_, n) ->
                    key(n) { DayMenu(p, d, isToday = d == todayIdx, onDismiss = { dayMenu = null }, onChanged = { tick++ }) }
                }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineButton(tr("Thêm ngày", "Add day"), {
                        val add = { scope.launch { ProgramOps.insertDay(ctx, p, Int.MAX_VALUE); tick++ }; Unit }
                        gate.require(Act.editProgram(p.isCourse), programReason(p), add)
                    }, icon = Ico.Plus)
                }
            }
        }
    }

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
    var menu by remember { mutableIntStateOf(0) }
    val p = program
    Scaffold(
        containerColor = pal.surface2,
        topBar = {
            TopBar(if (p != null) p.dayName(day) + " · " + p.label else "", onBack = onBack) {
                Box {
                    IconBtn(Ico.More, tr("Tùy chọn của ngày", "Day options"), { menu++ })
                    if (menu > 0 && p != null) key(menu) { DayMenu(p, day, isToday = false, onDismiss = { menu = 0 }, onDeleted = onBack) }
                }
            }
        },
        floatingActionButton = { GoldFab("", { onAdd(programId, day) }, tr("Thêm chuông", "Add bell")) },
    ) { pad ->
        if (p == null) return@Scaffold
        if (day >= p.dayCount) { LaunchedEffect(Unit) { onBack() }; return@Scaffold }
        DayBells(p, day, header = {
            val label = p.shownLabel(day)
            if (label.isNotEmpty()) Text(label, color = pal.gold, fontWeight = FontWeight.Medium)
        }, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate, onAdd = { onAdd(programId, day) })
    }
}

/**
 * Tùy chọn của một ngày (giữ lâu ngày đó, hoặc nút ⋮).
 * Mỗi lần mở là một phiên mới (gọi trong key()).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayMenu(p: Program, day: Int, isToday: Boolean, onDismiss: () -> Unit, onDeleted: () -> Unit = {}, onChanged: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var open by remember { mutableStateOf(true) }
    val reason = programReason(p)
    fun guarded(action: () -> Unit) = gate.require(Act.editProgram(p.isCourse), reason, action)
    fun act(op: suspend () -> Unit) { open = false; guarded { scope.launch { op(); onChanged(); onDismiss() } } }
    var rename by remember { mutableStateOf(false) }
    var copy by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    val isDefault = !p.isCourse && Prefs(ctx).defaultProgramId == p.id
    val name = p.dayName(day)
    val items = buildList {
        if (p.isCourse && day != p.startIndex) add(MenuItem(Ico.Flag, tr("Đặt làm ngày bắt đầu khóa", "Set as opening day"),
            sub = tr("Ngày này thành Ngày 0 (ngày khai giảng khi xếp lịch); các ngày đứng trước đánh số âm: Ngày -1, Ngày -2",
                "This day becomes Day 0 (the opening day when scheduling); earlier days get negative numbers: Day -1, Day -2")) { act { ProgramOps.setStart(ctx, p, day) } })
        if (isDefault && !isToday) add(MenuItem(Ico.Flag, tr("Hôm nay chạy theo ngày này", "Run this day today"),
            sub = tr("Từ hôm nay chương trình chạy vòng tiếp từ %s", "From today the cycle continues from %s").format(name)) {
            open = false; gate.require(Act.DEFAULT_MODE, defaultReason()) { scope.launch { ProgramOps.runToday(ctx, p, day); onChanged(); onDismiss() } }
        })
        add(MenuItem(Ico.Plus, tr("Chèn ngày trước", "Insert day before"), sub = tr("Thêm một ngày trống trước %s; các ngày sau tự đánh số lại", "Adds an empty day before %s; later days are renumbered").format(name)) {
            act { ProgramOps.insertDay(ctx, p, day) }
        })
        add(MenuItem(Ico.Plus, tr("Chèn ngày sau", "Insert day after"), sub = tr("Thêm một ngày trống sau %s", "Adds an empty day after %s").format(name)) {
            act { ProgramOps.insertDay(ctx, p, day + 1) }
        })
        add(MenuItem(Ico.Edit, tr("Tên ngày", "Day name"), sub = p.label(day).ifEmpty { null }) { open = false; guarded { rename = true } })
        if (p.dayCount > 1) add(MenuItem(Ico.Copy, tr("Sao chép chuông của %s sang…", "Copy bells of %s to…").format(name)) { open = false; copy = true })
        if (p.dayCount > 1) add(MenuItem(Ico.Trash, tr("Xóa ngày này", "Delete this day"), danger = true) { open = false; guarded { askDelete = true } })
    }
    OptionsMenu(open, name + " · " + p.label, tr("Tùy chọn của ngày", "Day options"), items, onDismiss)

    if (rename) TextDialog(tr("Tên ngày", "Day name"), tr("Ví dụ: Ngày Vipassana", "e.g. Vipassana day"), p.label(day), allowEmpty = true, onDismiss = { rename = false; onDismiss() }) {
        rename = false; scope.launch { ProgramOps.renameDay(ctx, p, day, it); onDismiss() }
    }
    if (copy) {
        val targets = remember { mutableStateListOf<Int>() }
        AppDialog(tr("Sao chép chuông của %s sang", "Copy bells of %s to").format(name), { copy = false; onDismiss() },
            confirm = tr("Sao chép sang %d ngày", "Copy to %d days").format(targets.size), confirmEnabled = targets.isNotEmpty(),
            onConfirm = { val t = targets.toList(); copy = false; act { ProgramOps.copyDay(ctx, p, day, t) } }) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0 until p.dayCount).filter { it != day }.forEach { d ->
                    FilterChip(selected = d in targets, onClick = { if (d in targets) targets.remove(d) else targets.add(d) }, label = { Text(p.dayName(d)) })
                }
            }
            Muted(tr("Chuông cũ của các ngày được chọn sẽ được thay bằng chuông của %s.", "Bells of the chosen days will be replaced by the bells of %s.").format(name), size = 13)
        }
    }
    if (askDelete) {
        AppDialog(tr("Xóa %s?", "Delete %s?").format(name), { askDelete = false; onDismiss() }, confirm = tr("Xóa ngày", "Delete day"), danger = true,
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

/** Lý do hỏi mật khẩu khi sửa chương trình [p] (null: tạo hoặc nhân bản chương trình). */
private fun programReason(p: Program?) = when {
    p?.isCourse == true -> tr("Sửa chương trình Khóa thiền cần mật khẩu quản trị.", "Editing a course program needs the admin password.")
    p == null -> tr("Tạo chương trình cần mật khẩu quản trị.", "Creating a program needs the admin password.")
    else -> tr("Sửa chương trình cần mật khẩu quản trị.", "Editing a program needs the admin password.")
}

private fun defaultReason() = tr("Đổi Chế độ mặc định cần mật khẩu quản trị.", "Changing the default mode needs the admin password.")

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

    val gate = rememberGate()
    fun create() {
        if (name.isBlank()) { nameError = true; return }
        if (busy) return
        gate.require(Act.PROGRAM_EDIT, programReason(null)) {
            busy = true
            scope.launch { onCreated(ProgramOps.create(ctx, name.trim(), isCourse, groupSit)) }
        }
    }

    // Như mockup: nền trắng, nhãn trên ô tên, hai ô tích là hai thẻ riêng, giải thích trong khung be.
    GateDialog(gate)
    PageScaffold(tr("Tạo chương trình", "New program"), onBack, bg = pal.bg) {
        Text(tr("Tên chương trình", "Program name"), Modifier.padding(start = 2.dp, top = 4.dp), color = pal.ink2, fontSize = 12.5.sp)
        OutlinedTextField(
            value = name, onValueChange = { name = it; nameError = false },
            placeholder = { Text(tr("Ví dụ: Khóa 3 ngày", "e.g. 3-day course")) }, shape = RoundedCornerShape(12.dp),
            isError = nameError, supportingText = { if (nameError) Text(tr("Cần nhập tên chương trình", "Enter a name")) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CheckRow(isCourse, tr("Khóa thiền", "Course"), tr("Tích ô này nếu chương trình dùng cho một khóa thiền.", "Tick this if the program is for a meditation course.")) {
                isCourse = it; if (it) groupSit = false
            }
            CheckRow(groupSit, tr("Thiền chung", "Group sitting"), tr("Tích ô này nếu chương trình dùng cho buổi thiền chung.", "Tick this if the program is for group sittings.")) {
                groupSit = it; if (it) isCourse = false
            }
        }
        val (head, lines) = when {
            isCourse -> tr("Khi tích \"Khóa thiền\":", "With \"Course\" ticked:") to listOf(
                tr("Chương trình chạy theo ngày: Ngày 0 là ngày khai giảng, rồi Ngày 1, Ngày 2…", "The program runs by day: Day 0 is the opening day, then Day 1, Day 2…"),
                tr("Chỉ chạy khi được xếp vào Lịch khóa thiền. Ngoài thời gian đó app dùng Chế độ mặc định.", "It runs only when put in the course schedule. Otherwise the app uses the default mode."),
                tr("Sửa chương trình cần mật khẩu quản trị (mặc định). Sửa chuông ở Hôm nay khi khóa đang chạy chỉ đổi khóa đó, chương trình giữ nguyên.", "Editing it needs the admin password (by default). Editing bells on Today during the course changes that course only; the program stays the same."),
                tr("Đổi ngày đang ở hoặc dừng khóa cũng cần mật khẩu (mặc định).", "Changing the current day or stopping the course also needs the password (by default)."),
                tr("Hết chuông cuối của ngày cuối, từ sáng hôm sau app tự về Chế độ mặc định.", "After the last bell of the last day, the app returns to the default mode the next morning."),
            )
            groupSit -> tr("Khi tích \"Thiền chung\":", "With \"Group sitting\" ticked:") to listOf(
                tr("Đặt làm Chế độ mặc định được.", "It can be the default mode."),
                tr("Thêm, sửa, xóa chuông không cần mật khẩu (mặc định).", "Adding, editing or deleting bells needs no password (by default)."),
                tr("Khi chuông kêu, màn hình có thanh chạy cho thấy nhạc đã phát tới đâu, kéo thanh để tua tới hoặc lùi như nghe nhạc.", "While a bell rings, a bar shows how far the sound has played; drag it to seek like a music player."),
            )
            else -> tr("Không tích ô nào:", "Neither ticked:") to listOf(
                tr("Chương trình thường. Có thể đặt làm Chế độ mặc định trong danh sách chương trình.", "A normal program. It can be set as the default mode in the program list."),
            )
        }
        SoftCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(head, color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                lines.forEach { Muted("• $it", size = 13) }
                if (isCourse || groupSit) Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = pal.ink)) { append(tr("Không tích ô nào:", "Neither ticked:")) }
                        append(tr(" chương trình thường. Có thể đặt làm Chế độ mặc định trong danh sách chương trình.", " a normal program. It can be set as the default mode in the program list."))
                    },
                    Modifier.padding(top = 6.dp), color = pal.ink2, fontSize = 13.sp,
                )
            }
        }
        PrimaryButton(tr("Tạo", "Create"), { create() }, enabled = !busy)
    }
}

@Composable
private fun CheckRow(checked: Boolean, title: String, sub: String, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (checked) pal.surface2 else pal.surface)
            .border(1.dp, if (checked) pal.gold.copy(alpha = 0.6f) else pal.line, shape)
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChange).padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, null, Modifier.padding(8.dp), colors = CheckboxDefaults.colors(checkedColor = pal.primary))
        Column(Modifier.padding(start = 4.dp)) {
            Text(title, color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            Muted(sub, size = 12)
        }
    }
}

/** Lời nút ? cạnh tiêu đề màn Chương trình chuông (bản 1.2, Bước 3). */
fun programsHelp() = tr(
    "Chương trình chuông là bộ giờ chuông theo từng ngày.\n- Chế độ mặc định: chương trình kêu mỗi ngày khi không có khóa thiền.\n- Khóa thiền: khi xếp lịch hoặc bắt đầu khóa, chỉ chọn được chương trình bật Dùng cho khóa thiền.\nChạm một chương trình để xem và sửa.",
    "A bell program is a set of bell times for each day.\n- Default mode: the program that rings every day when no course runs.\n- Courses: when scheduling or starting a course, only programs with Use for courses turned on can be chosen.\nTap a program to view and edit it.",
)
