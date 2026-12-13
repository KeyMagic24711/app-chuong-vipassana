package vn.chuongthien.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program

/** Các thao tác trên chương trình; mỗi thao tác xong đều hẹn lại chuông. */
object ProgramOps {
    private suspend fun done(ctx: Context) = Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)

    suspend fun create(
        ctx: Context, name: String, isCourse: Boolean, days: Int,
        source: Program?, sourceDay: Int, isShared: Boolean = false,
    ): Long {
        val db = AppDb.get(ctx)
        val count = if (isCourse) days else 1
        val labels = if (source != null && isCourse && source.isCourse) source.labels().take(count) else emptyList()
        val id = db.programs().insert(
            Program(name = name, isCourse = isCourse, dayCount = count, dayLabels = Program.joinLabels(labels), isShared = isShared && !isCourse)
        )
        if (source != null) {
            val bells = db.bells().program(source.id)
            val copy = if (isCourse) bells.filter { it.day < count }.map { it.copy(id = 0, programId = id) }
            else bells.filter { it.day == sourceDay }.map { it.copy(id = 0, programId = id, day = 0) }
            db.bells().insertAll(copy)
        }
        done(ctx)
        return id
    }

    suspend fun rename(ctx: Context, p: Program, name: String) {
        AppDb.get(ctx).programs().update(p.copy(name = name))
        done(ctx)
    }

    /** Khóa thiền và Thiền chung chỉ chọn được một. */
    suspend fun setCourse(ctx: Context, p: Program, on: Boolean) {
        AppDb.get(ctx).programs().update(p.copy(isCourse = on, isShared = p.isShared && !on))
        done(ctx)
    }

    /** Thiền chung: một ngày lặp lại; chỉ bật được cho chương trình một ngày. */
    suspend fun setShared(ctx: Context, p: Program, on: Boolean) {
        AppDb.get(ctx).programs().update(p.copy(isShared = on && p.dayCount == 1, isCourse = p.isCourse && !on))
        done(ctx)
    }

    suspend fun setDefault(ctx: Context, p: Program?) {
        Prefs(ctx).defaultProgramId = p?.id ?: Prefs.NO_DEFAULT
        done(ctx)
    }

    /** Ngày ở vị trí [index] thành Ngày 0 (ngày khai giảng); chuông trong từng ngày giữ nguyên. */
    suspend fun setStartDay(ctx: Context, p: Program, index: Int) {
        if (index !in 0 until p.dayCount) return
        AppDb.get(ctx).programs().update(p.copy(startIndex = index, startManual = true))
        done(ctx)
    }

    /**
     * Chèn một ngày trống vào vị trí [at] (0: lên đầu). Chưa chọn tay ngày bắt đầu thì ngày đầu tiên luôn là ngày bắt đầu;
     * đã chọn tay thì ngày bắt đầu giữ nguyên, ngày chèn lên trước nó đánh số âm.
     */
    suspend fun insertDay(ctx: Context, p: Program, at: Int) {
        val pos = at.coerceIn(0, p.dayCount)
        val db = AppDb.get(ctx)
        db.bells().shiftFrom(p.id, pos)
        val l = p.labels().toMutableList().also { it.add(pos, "") }
        val start = when {
            !p.startManual -> 0
            pos <= p.start -> p.start + 1
            else -> p.start
        }
        db.programs().update(p.copy(dayCount = p.dayCount + 1, startIndex = start).withLabels(l))
        done(ctx)
    }

    suspend fun duplicate(ctx: Context, p: Program, name: String = p.name + " (bản sao)"): Long {
        val db = AppDb.get(ctx)
        val id = db.programs().insert(p.copy(id = 0, name = name.ifBlank { p.name + " (bản sao)" }, createdAt = System.currentTimeMillis()))
        db.bells().insertAll(db.bells().program(p.id).map { it.copy(id = 0, programId = id) })
        done(ctx)
        return id
    }

    suspend fun delete(ctx: Context, p: Program) {
        val db = AppDb.get(ctx)
        db.bells().deleteProgram(p.id)
        db.programs().delete(p)
        done(ctx)
    }

    suspend fun addDay(ctx: Context, p: Program) {
        AppDb.get(ctx).programs().update(p.copy(dayCount = p.dayCount + 1).withLabels(p.labels() + ""))
        done(ctx)
    }

    suspend fun renameDay(ctx: Context, p: Program, day: Int, label: String) {
        val l = p.labels().toMutableList()
        if (day !in l.indices) return
        l[day] = label.trim()
        AppDb.get(ctx).programs().update(p.withLabels(l))
    }

    suspend fun deleteDay(ctx: Context, p: Program, day: Int) {
        val db = AppDb.get(ctx)
        db.bells().deleteDay(p.id, day)
        db.bells().shiftAfter(p.id, day)
        val l = p.labels().toMutableList().also { if (day in it.indices) it.removeAt(day) }
        // Xóa một ngày trước ngày bắt đầu thì ngày bắt đầu lùi lên một vị trí; xóa chính ngày bắt đầu thì ngày kế sau thành ngày bắt đầu.
        val start = when {
            !p.startManual -> 0
            day < p.start -> p.start - 1
            else -> p.start.coerceAtMost(p.dayCount - 2).coerceAtLeast(0)
        }
        db.programs().update(p.copy(dayCount = p.dayCount - 1, startIndex = start).withLabels(l))
        done(ctx)
    }

    /** Chuông cũ của các ngày đích được thay bằng chuông của ngày [from]. */
    suspend fun copyDay(ctx: Context, p: Program, from: Int, targets: Collection<Int>) {
        val db = AppDb.get(ctx)
        val src = db.bells().day(p.id, from)
        targets.filter { it != from }.forEach { t ->
            db.bells().deleteDay(p.id, t)
            db.bells().insertAll(src.map { it.copy(id = 0, day = t) })
        }
        done(ctx)
    }
}

private fun dayLine(bells: List<Bell>): String =
    if (bells.isEmpty()) "Chưa có chuông"
    else "${bells.size} chuông · ${bells.first().hhmm()} – ${bells.last().hhmm()}"

private const val COURSE_REASON = "Sửa chương trình khóa thiền cần mật khẩu quản trị."

/** Đầu màn một ngày: nút quay lại, hai dòng tiêu đề ở giữa, nhà, ⋮. */
@Composable
private fun DayHead(t1: String, t2: String, onBack: () -> Unit, onMore: () -> Unit) {
    val goHome = LocalGoHome.current
    Row(
        Modifier.fillMaxWidth().background(Tok.bg).statusBarsPadding().heightIn(min = 56.dp).padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Ic.Back, "Quay lại", tint = Tok.accent) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Tok.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t2, fontSize = 12.5.sp, color = Tok.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (goHome != null) IconButton(onClick = goHome) { Icon(Ic.Home, "Về Hôm nay", tint = Tok.accent) }
        IconButton(onClick = onMore) { Icon(Ic.More, "Tùy chọn", tint = Tok.accent) }
    }
}

/** Thẻ một dòng có mũi tên ›; giữ lâu mở menu nhỏ nếu có. */
@Composable
private fun ChevCard(
    title: String,
    sub: String,
    onClick: () -> Unit,
    badges: @Composable RowScope.() -> Unit = {},
    leading: (@Composable () -> Unit)? = null,
    menu: List<Pair<String, () -> Unit>> = emptyList(),
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clip(R14).background(Tok.card).border(1.dp, Tok.line, R14)
                .clickableLong(onClick, if (menu.isEmpty()) null else ({ open = true }))
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leading != null) leading()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Tok.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, color = Tok.ink2)
            }
            badges()
            Icon(Ic.Chev, null, Modifier.size(18.dp), tint = Tok.ink3)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Tok.bg, shape = R12) {
            menu.forEachIndexed { i, (label, act) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 15.sp, color = if (i == menu.lastIndex && menu.size > 1) Tok.danger else Tok.ink) },
                    onClick = { open = false; act() },
                )
            }
        }
    }
}

/** Màn "Chương trình chuông": danh sách các chương trình. */
@Composable
fun ProgramsScreen(openDrawer: () -> Unit, onOpen: (Long) -> Unit, onCreate: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
    val bells by db.bells().observeAll().collectAsState(initial = emptyList())
    val resume = rememberResumeTick()
    val defaultId = remember(resume, programs) { Prefs(ctx).defaultProgramId }

    Scaffold(
        containerColor = Tok.bg,
        topBar = { TopBar("Chương trình chuông", openDrawer) },
        floatingActionButton = { LabelFab("Tạo chương trình", onCreate) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Mut("Mỗi chương trình là một bộ giờ chuông xếp theo ngày. Chế độ mặc định là chương trình áp dụng khi không có khóa thiền nào được cài.")
            }
            items(programs, key = { it.id }) { p ->
                val mine = bells.filter { it.programId == p.id }
                val sub = if (p.isCourse) {
                    val perDay = (0 until p.dayCount).map { d -> mine.count { it.day == d } }
                    val lo = perDay.minOrNull() ?: 0
                    val hi = perDay.maxOrNull() ?: 0
                    "${p.dayCount} ngày · " + (if (lo == hi) "$lo" else "$lo–$hi") + " chuông mỗi ngày"
                } else "1 ngày, lặp hằng ngày · ${mine.size} chuông"
                ChevCard(p.name, sub, onClick = { onOpen(p.id) }, badges = {
                    if (p.isCourse) MBadge("Khóa thiền")
                    if (p.isShared) MBadge("Thiền chung")
                    if (p.id == defaultId) MBadge("Chế độ mặc định", 1)
                })
            }
        }
    }
}

/** Danh sách chuông của một ngày trong chương trình, trình bày như Hôm nay. */
@Composable
private fun DayBells(
    programId: Long, day: Int, header: @Composable () -> Unit, pad: PaddingValues,
    onEdit: (Long) -> Unit, onDuplicate: (Long) -> Unit, isCourse: Boolean = false,
) {
    val gate = rememberGate()
    fun guarded(reason: String, action: () -> Unit) = if (isCourse) gate.require(reason, action) else action()
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val bells by remember(programId, day) { db.bells().observeDay(programId, day) }.collectAsState(initial = null)
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val names = remember(ringtones) { ringtones.associate { it.id to it.name } }
    var deleteAsk by remember { mutableStateOf<Bell?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().padding(pad),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { header() }
        val list = bells
        if (list != null && list.isEmpty()) {
            item { Mut("Ngày này chưa có chuông nào. Bấm nút + để thêm chuông.", Modifier.padding(vertical = 24.dp)) }
        }
        items(list.orEmpty(), key = { it.id }) { b ->
            BellRow(
                time = b.hhmm(), name = b.name, sub = soundLabel(b, names), enabled = b.enabled,
                onClick = { onEdit(b.id) },
                onToggle = { on ->
                    guarded("Bật/tắt chuông trong chương trình khóa thiền cần mật khẩu quản trị.") {
                        scope.launch {
                            db.bells().update(b.copy(enabled = on))
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        }
                    }
                },
                menu = listOf("Sửa" to { onEdit(b.id) }, "Nhân bản" to { onDuplicate(b.id) }, "Xóa" to { deleteAsk = b }),
            )
        }
    }
    deleteAsk?.let { b ->
        DeleteBellDialog(b, onDismiss = { deleteAsk = null }) {
            deleteAsk = null
            guarded("Xóa chuông trong chương trình khóa thiền cần mật khẩu quản trị.") {
                scope.launch {
                    db.bells().delete(b)
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                }
            }
        }
    }
    GateDialog(gate)
}

/** Các việc trên một ngày của khóa thiền (menu giữ lâu và Tùy chọn của ngày dùng chung). */
private class DayActs(
    val setStart: (Int) -> Unit,
    val insertBefore: (Int) -> Unit,
    val insertAfter: (Int) -> Unit,
    val rename: (Int) -> Unit,
    val delete: (Int) -> Unit,
)

/** Một chương trình: khóa thiền thì hiện danh sách ngày, chương trình một ngày thì hiện chuông như Hôm nay. */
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
    var options by remember { mutableStateOf(false) }
    var renameDay by remember { mutableStateOf<Int?>(null) }
    var deleteDay by remember { mutableStateOf<Int?>(null) }
    var defaultId by remember { mutableLongStateOf(Prefs(ctx).defaultProgramId) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()

    val p = program
    val acts = remember(p) {
        DayActs(
            setStart = { d -> p?.let { pp -> gate.require(COURSE_REASON) { scope.launch { ProgramOps.setStartDay(ctx, pp, d) } } } },
            insertBefore = { d -> p?.let { pp -> gate.require(COURSE_REASON) { scope.launch { ProgramOps.insertDay(ctx, pp, d) } } } },
            insertAfter = { d -> p?.let { pp -> gate.require(COURSE_REASON) { scope.launch { ProgramOps.insertDay(ctx, pp, d + 1) } } } },
            rename = { d -> renameDay = d },
            delete = { d -> deleteDay = d },
        )
    }

    if (p != null && !p.isCourse) {
        val dayBells = bells.filter { it.day == 0 }
        Scaffold(
            containerColor = Tok.bg,
            topBar = { DayHead(p.name, dayLine(dayBells), onBack) { options = true } },
            floatingActionButton = { RoundFab({ onAdd(p.id, 0) }, "Thêm chuông") },
        ) { pad ->
            DayBells(p.id, 0, header = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Mut("1 ngày, lặp hằng ngày", Modifier.weight(1f))
                    if (p.isShared) MBadge("Thiền chung")
                    if (p.id == defaultId) MBadge("Chế độ mặc định", 1)
                }
                if (p.id != defaultId) {
                    Mut("Chương trình này chưa chạy. Muốn dùng hằng ngày thì bấm ⋮ rồi chọn Đặt làm Chế độ mặc định.", Modifier.padding(top = 6.dp))
                }
            }, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate)
        }
    } else {
        Scaffold(
            containerColor = Tok.bg,
            topBar = {
                TopBar(p?.name ?: "", onBack = onBack) {
                    IconButton(onClick = { options = true }) { Icon(Ic.More, "Tùy chọn chương trình") }
                }
            },
        ) { pad ->
            if (p == null) return@Scaffold
            LazyColumn(
                Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mut(
                            if (p.dayCount == 1) "1 ngày, Ngày 0" else "${p.dayCount} ngày, từ Ngày ${p.firstNum} đến Ngày ${p.lastNum}",
                            Modifier.weight(1f),
                        )
                        MBadge("Khóa thiền")
                    }
                }
                item {
                    val sl = p.label(p.start)
                    MCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Ic.Flag, null, Modifier.size(16.dp), tint = Tok.gold)
                            Text(
                                "Ngày bắt đầu khóa: Ngày 0" + if (sl.isNotEmpty()) " · $sl" else "",
                                fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Tok.ink,
                            )
                        }
                        Mut("Là ngày khai giảng khi xếp lịch. Giữ lâu một ngày để chọn ngày khác.", size = 13f)
                    }
                }
                items((0 until p.dayCount).toList(), key = { it }) { d ->
                    val label = p.label(d)
                    val menu = buildList<Pair<String, () -> Unit>> {
                        if (d != p.start) add("Đặt làm ngày bắt đầu khóa" to { acts.setStart(d) })
                        add("Chèn ngày trước" to { acts.insertBefore(d) })
                        add("Chèn ngày sau" to { acts.insertAfter(d) })
                        add("Đổi tên ngày" to { acts.rename(d) })
                        if (p.dayCount > 1) add("Xóa ngày" to { acts.delete(d) })
                    }
                    ChevCard(
                        "Ngày ${p.num(d)}", dayLine(bells.filter { it.day == d }),
                        onClick = { onOpenDay(d) },
                        badges = {
                            if (label.isNotEmpty()) MBadge(label)
                            if (d == p.start) MBadge("Bắt đầu khóa", 1)
                        },
                        menu = menu,
                    )
                }
                item {
                    PBtn(
                        "Thêm ngày", { gate.require(COURSE_REASON) { scope.launch { ProgramOps.addDay(ctx, p) } } },
                        Modifier.fillMaxWidth().padding(top = 4.dp), kind = BK.OUT, icon = Ic.Plus,
                    )
                }
            }
        }
    }

    if (options && p != null) {
        ProgramOptions(
            p = p, isDefault = p.id == defaultId,
            onDismiss = { options = false },
            onDefaultChanged = { defaultId = Prefs(ctx).defaultProgramId },
            onDeleted = onBack,
            onDuplicated = onOpenProgram,
        )
    }
    if (p != null) {
        renameDay?.let { d -> RenameDayDialog(p, d, gate) { renameDay = null } }
        deleteDay?.let { d -> DeleteDayDialog(p, d, gate, onDismiss = { deleteDay = null }) }
    }
    GateDialog(gate)
}

/** Một ngày của khóa thiền: danh sách chuông như Hôm nay; ⋮ mở Tùy chọn của ngày. */
@Composable
fun ProgramDayScreen(
    programId: Long, day: Int, onBack: () -> Unit,
    onEdit: (Long) -> Unit, onAdd: (programId: Long, day: Int) -> Unit, onDuplicate: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val program by remember(programId) { db.programs().observe(programId) }.collectAsState(initial = null)
    val bells by remember(programId, day) { db.bells().observeDay(programId, day) }.collectAsState(initial = emptyList())
    var options by remember { mutableStateOf(false) }
    var renameDay by remember { mutableStateOf<Int?>(null) }
    var deleteDay by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val p = program
    val acts = remember(p) {
        DayActs(
            setStart = { d -> p?.let { pp -> gate.require(COURSE_REASON) { scope.launch { ProgramOps.setStartDay(ctx, pp, d) } } } },
            insertBefore = { d -> p?.let { pp -> gate.require(COURSE_REASON) { scope.launch { ProgramOps.insertDay(ctx, pp, d) } } } },
            insertAfter = { d -> p?.let { pp -> gate.require(COURSE_REASON) { scope.launch { ProgramOps.insertDay(ctx, pp, d + 1) } } } },
            rename = { d -> renameDay = d },
            delete = { d -> deleteDay = d },
        )
    }
    Scaffold(
        containerColor = Tok.bg,
        topBar = { DayHead("Ngày ${p?.num(day) ?: day} · ${p?.name ?: ""}", dayLine(bells), onBack) { options = true } },
        floatingActionButton = { RoundFab({ onAdd(programId, day) }, "Thêm chuông") },
    ) { pad ->
        if (p == null) return@Scaffold
        if (day >= p.dayCount) { LaunchedEffect(Unit) { onBack() }; return@Scaffold }
        DayBells(programId, day, header = {
            val label = p.label(day)
            if (label.isNotEmpty() || day == p.start) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (label.isNotEmpty()) MBadge(label)
                    if (day == p.start) MBadge("Bắt đầu khóa", 1)
                }
            }
        }, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate, isCourse = p.isCourse)
    }
    if (p != null) {
        if (options) DayOptions(p, day, acts, onDismiss = { options = false })
        renameDay?.let { d -> RenameDayDialog(p, d, gate) { renameDay = null } }
        deleteDay?.let { d -> DeleteDayDialog(p, d, gate, onDismiss = { deleteDay = null }, onDeleted = onBack) }
    }
    GateDialog(gate)
}

@Composable
private fun ProgramOptions(
    p: Program, isDefault: Boolean, onDismiss: () -> Unit,
    onDefaultChanged: () -> Unit, onDeleted: () -> Unit, onDuplicated: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf(false) }
    var dup by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf<List<Courses.Info>?>(null) }
    val gate = rememberGate()
    fun guarded(action: () -> Unit) = if (p.isCourse) gate.require(COURSE_REASON, action) else action()
    /** Chương trình đang có trong Lịch khóa thiền thì không cho bỏ khóa thiền. */
    fun unlessScheduled(what: String, action: () -> Unit) {
        scope.launch {
            val i = Courses.inSchedule(ctx, p.id)
            if (i != null) info = "Chương trình này đang có trong Lịch khóa thiền (khóa ${Courses.dm(i.first)} đến ${Courses.dm(i.last)}) nên không $what được. Xóa khóa đó khỏi Lịch khóa thiền trước."
            else action()
        }
    }
    fun setDefault(on: Boolean) {
        scope.launch {
            ProgramOps.setDefault(ctx, if (on) p else null)
            onDefaultChanged()
        }
        onDismiss()
    }

    MSheet(onDismiss) {
        H3("Tùy chọn chương trình")
        Mut(p.name + if (isDefault) " · đang là Chế độ mặc định" else "")
        Column {
            LRow(
                "Khóa thiền", "Chạy theo Lịch khóa thiền; khi khóa đang chạy, mỗi thay đổi phải xác nhận 2 lần",
                trailing = {
                    MSwitch(p.isCourse, { on ->
                        when {
                            !on && p.dayCount > 1 -> info = "Chương trình nhiều ngày phải là khóa thiền. Chương trình không phải khóa thiền chỉ có một ngày, lặp lại mỗi ngày."
                            on && isDefault -> info = "Chương trình này đang là Chế độ mặc định nên không đổi thành khóa thiền được. Bỏ Chế độ mặc định trước."
                            !on -> unlessScheduled("bỏ khóa thiền") { guarded { scope.launch { ProgramOps.setCourse(ctx, p, false) } } }
                            else -> scope.launch { ProgramOps.setCourse(ctx, p, true) }
                        }
                    })
                },
            )
            if (isDefault) {
                LRow("Đang là Chế độ mặc định", "Chạy lặp mỗi ngày khi không có khóa nào", trailing = { MBadge("Mặc định", 1) })
                LRow("Bỏ Chế độ mặc định", "Khi không có khóa thiền nào chạy, sẽ không có chuông nào kêu", onClick = { setDefault(false) })
            } else {
                LRow("Đặt làm Chế độ mặc định", "Chạy lặp mỗi ngày khi không có khóa nào", onClick = {
                    if (p.isCourse) info = "Chương trình Khóa thiền không đặt làm Chế độ mặc định được. Chọn một chương trình một ngày, hoặc tắt Khóa thiền nếu chương trình này chỉ có một ngày."
                    else setDefault(true)
                })
            }
            LRow("Đổi tên chương trình", onClick = { guarded { rename = true } })
            LRow("Nhân bản chương trình", "Tạo bản sao để sửa thành chương trình khác", onClick = { dup = true })
            LRow("Xóa chương trình", titleColor = Tok.danger, divider = false, onClick = {
                if (isDefault) info = "Chương trình này đang là Chế độ mặc định nên không xóa được. Bỏ Chế độ mặc định hoặc đặt chương trình khác làm Chế độ mặc định trước."
                else scope.launch {
                    val mine = Courses.list(ctx).filter { it.run.programId == p.id && it.state != Courses.DONE }
                    val run = mine.firstOrNull { it.state == Courses.RUNNING }
                    if (run != null) info = "Chương trình này đang chạy (khóa ${Courses.dm(run.first)} đến ${Courses.dm(run.last)}) nên không xóa được. Dừng khóa trước trong Lịch khóa thiền."
                    else guarded { askDelete = mine }
                }
            })
        }
    }

    info?.let { InfoDialog(it) { info = null } }
    GateDialog(gate)
    if (rename) {
        TextDialog(
            title = "Đổi tên chương trình", label = "Tên chương trình", initial = p.name,
            onDismiss = { rename = false },
        ) { scope.launch { ProgramOps.rename(ctx, p, it) }; rename = false }
    }
    if (dup) {
        var name by remember { mutableStateOf(p.name + " (bản sao)") }
        MDialog(
            onDismiss = { dup = false },
            title = "Nhân bản chương trình",
            buttons = {
                PBtn("Hủy", { dup = false }, kind = BK.GHOST)
                PBtn("Tạo bản sao", {
                    dup = false
                    scope.launch {
                        val id = ProgramOps.duplicate(ctx, p, name.trim())
                        onDismiss()
                        onDuplicated(id)
                    }
                }, enabled = name.isNotBlank())
            },
        ) {
            Mut("Tạo bản sao của ${p.name}, gồm ${p.dayCount} ngày và toàn bộ chuông.")
            MField("Tên bản sao") { MText(name, { name = it }) }
        }
    }
    askDelete?.let { runs ->
        MDialog(
            onDismiss = { askDelete = null },
            title = "Xóa chương trình ${p.name}?",
            buttons = {
                PBtn("Không xóa", { askDelete = null }, kind = BK.GHOST)
                PBtn("Xóa chương trình", {
                    askDelete = null
                    scope.launch {
                        runs.forEach { Courses.delete(ctx, it.run) }
                        ProgramOps.delete(ctx, p)
                        onDismiss()
                        onDeleted()
                    }
                }, kind = BK.DANGER)
            },
        ) {
            Mut("Xóa luôn ${p.dayCount} ngày và toàn bộ chuông trong chương trình. Không lấy lại được, trừ khi nhập lại file sao lưu.")
            if (runs.isNotEmpty()) {
                val list = runs.joinToString(", ") { "${Courses.dm(it.first)} → ${Courses.dm(it.last)}" }
                WarnCard("Chương trình này đang có ${runs.size} lịch ($list). " + if (runs.size == 1) "Lịch đó sẽ bị xóa theo." else "Các lịch đó sẽ bị xóa theo.")
            }
        }
    }
}

/** Tùy chọn của một ngày: tên ngày, ngày bắt đầu khóa, chèn ngày, sao chép chuông sang ngày khác, xóa ngày. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayOptions(p: Program, day: Int, acts: DayActs, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var label by remember { mutableStateOf(p.label(day)) }
    val targets = remember { mutableStateListOf<Int>() }
    val gate = rememberGate()
    val n = p.num(day)

    fun saveLabel() {
        if (label.trim() != p.label(day)) gate.require(COURSE_REASON) { scope.launch { ProgramOps.renameDay(ctx, p, day, label) } }
    }
    fun close() { saveLabel(); onDismiss() }

    MDialog(
        onDismiss = { close() },
        title = "Tùy chọn của ngày",
        buttons = {
            if (p.dayCount > 1) {
                Text(
                    "Xóa ngày này", Modifier.weight(1f).clickable { onDismiss(); acts.delete(day) }.padding(vertical = 8.dp),
                    color = Tok.danger, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                )
            }
            if (targets.isNotEmpty()) {
                PBtn("Sao chép sang ${targets.size} ngày", {
                    saveLabel()
                    val t = targets.toList()
                    gate.require(COURSE_REASON) {
                        scope.launch { ProgramOps.copyDay(ctx, p, day, t) }
                        onDismiss()
                    }
                }, size = 1)
            } else PBtn("Đóng", { close() }, kind = BK.GHOST, size = 1)
        },
    ) {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Mut("Ngày $n · ${p.name}")
            MText(label, { label = it }, placeholder = "Tên ngày")
            Column {
                if (day != p.start) {
                    LRow(
                        "Đặt làm ngày bắt đầu khóa",
                        "Ngày này thành Ngày 0 (ngày khai giảng khi xếp lịch); các ngày đứng trước đánh số âm: Ngày -1, Ngày -2",
                        leading = { Icon(Ic.Flag, null, Modifier.size(16.dp), tint = Tok.accent) },
                        onClick = { close(); acts.setStart(day) },
                    )
                }
                LRow(
                    "Chèn ngày trước", "Thêm một ngày trống trước Ngày $n; các ngày sau tự đánh số lại",
                    leading = { Icon(Ic.Plus, null, Modifier.size(16.dp), tint = Tok.accent) },
                    onClick = { close(); acts.insertBefore(day) },
                )
                LRow(
                    "Chèn ngày sau", "Thêm một ngày trống sau Ngày $n",
                    leading = { Icon(Ic.Plus, null, Modifier.size(16.dp), tint = Tok.accent) },
                    onClick = { close(); acts.insertAfter(day) },
                    divider = false,
                )
            }
            if (p.dayCount > 1) {
                Text("Sao chép chuông của Ngày $n sang", fontSize = 14.sp, color = Tok.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0 until p.dayCount).filter { it != day }.forEach { d ->
                        MChip("Ngày ${p.num(d)}", d in targets, { if (d in targets) targets.remove(d) else targets.add(d) })
                    }
                }
                Mut("Chuông cũ của các ngày được chọn sẽ được thay bằng chuông của Ngày $n.", size = 12.5f)
            }
        }
    }
    GateDialog(gate)
}

@Composable
private fun RenameDayDialog(p: Program, day: Int, gate: Gate, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var v by remember { mutableStateOf(p.label(day)) }
    MDialog(
        onDismiss = onDismiss,
        title = "Đổi tên Ngày ${p.num(day)}",
        buttons = {
            PBtn("Hủy", onDismiss, kind = BK.GHOST)
            PBtn("Lưu", {
                onDismiss()
                gate.require(COURSE_REASON) { scope.launch { ProgramOps.renameDay(ctx, p, day, v) } }
            })
        },
    ) {
        MField("Tên ngày") { MText(v, { v = it }, placeholder = "Ví dụ: Ngày Vipassana") }
        Mut("Để trống nếu ngày này không cần tên riêng.", size = 12.5f)
    }
}

@Composable
private fun DeleteDayDialog(p: Program, day: Int, gate: Gate, onDismiss: () -> Unit, onDeleted: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val last = day == p.dayCount - 1
    MDialog(
        onDismiss = onDismiss,
        title = "Xóa Ngày ${p.num(day)}?",
        buttons = {
            PBtn("Không xóa", onDismiss, kind = BK.GHOST)
            PBtn("Xóa ngày", {
                onDismiss()
                gate.require(COURSE_REASON) {
                    scope.launch { ProgramOps.deleteDay(ctx, p, day) }
                    onDeleted()
                }
            }, kind = BK.DANGER)
        },
    ) {
        Mut(
            "Các chuông của Ngày ${p.num(day)} sẽ bị xóa." +
                if (last) "" else " Các ngày sau tự đánh số lại."
        )
    }
}

@Composable
fun InfoDialog(text: String, onDismiss: () -> Unit) {
    MDialog(onDismiss = onDismiss, title = "Chưa làm được", buttons = { PBtn("Đã hiểu", onDismiss) }) { Mut(text, size = 14.5f, color = Tok.ink) }
}

@Composable
fun TextDialog(title: String, label: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var v by remember { mutableStateOf(initial) }
    MDialog(
        onDismiss = onDismiss,
        title = title,
        buttons = {
            PBtn("Hủy", onDismiss, kind = BK.GHOST)
            PBtn("Lưu", { onSave(v.trim()) }, enabled = v.isNotBlank())
        },
    ) { MField(label) { MText(v, { v = it }) } }
}

@Composable
private fun li(t: String) = Text("•  $t", fontSize = 13.5.sp, lineHeight = 19.sp, color = Tok.ink)

@Composable
private fun hd(t: String) = Text(t, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Tok.ink)

/** Màn "Tạo chương trình": tên và hai ô tích Khóa thiền, Thiền chung (chỉ tích được một). */
@Composable
fun CreateProgramScreen(onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var isCourse by remember { mutableStateOf(true) }
    var isShared by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var askBack by remember { mutableStateOf(false) }

    fun create(after: (Long) -> Unit) {
        if (name.isBlank()) { nameError = true; askBack = false; return }
        if (busy) return
        busy = true
        scope.launch {
            val id = ProgramOps.create(ctx, name.trim(), isCourse, 1, null, 0, isShared)
            after(id)
        }
    }
    val dirty = name.isNotBlank() && !busy
    RegisterUnsaved(dirty = { name.isNotBlank() && !busy }, save = { done -> create { done() } })
    val back: () -> Unit = { if (dirty) { askBack = true } else onBack() }
    BackHandler { back() }

    Scaffold(
        containerColor = Tok.bg,
        topBar = { TopBar("Tạo chương trình", onBack = back) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MField("Tên chương trình") {
                MText(name, { name = it; nameError = false }, placeholder = "Ví dụ: Khóa 3 ngày", error = nameError)
                if (nameError) Text("Cần nhập tên chương trình", fontSize = 12.5.sp, color = Tok.danger, modifier = Modifier.padding(start = 2.dp))
            }
            CheckRow("Khóa thiền", "Tích ô này nếu chương trình dùng cho một khóa thiền.", isCourse, {
                isCourse = !isCourse
                if (isCourse) isShared = false
            })
            CheckRow("Thiền chung", "Tích ô này nếu chương trình dùng cho buổi thiền chung.", isShared, {
                isShared = !isShared
                if (isShared) isCourse = false
            })
            NoteBox {
                when {
                    isCourse -> {
                        hd("Khi tích \"Khóa thiền\":")
                        li("Chương trình chạy theo ngày: Ngày 0 là ngày khai giảng, rồi Ngày 1, Ngày 2…")
                        li("Chỉ chạy khi được xếp vào Lịch khóa thiền. Ngoài thời gian đó app dùng Chế độ mặc định.")
                        li("Sửa chương trình cần mật khẩu quản trị. Khi khóa đang chạy, mỗi thay đổi phải xác nhận 2 lần.")
                        li("Đổi ngày đang ở hoặc dừng khóa cũng cần mật khẩu.")
                        li("Hết chuông cuối của ngày cuối, từ sáng hôm sau app tự về Chế độ mặc định.")
                        Spacer(Modifier.height(4.dp))
                    }
                    isShared -> {
                        hd("Khi tích \"Thiền chung\":")
                        li("Chương trình một ngày, lặp lại mỗi ngày như chương trình thường; đặt làm Chế độ mặc định được.")
                        li("Thêm, sửa, xóa chuông không cần mật khẩu, không phải xác nhận 2 lần.")
                        li("Khi chuông kêu, màn hình có thanh chạy cho thấy nhạc đã phát tới đâu, kéo thanh để tua tới hoặc lùi như nghe nhạc.")
                    }
                }
                if (!isShared) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Không tích ô nào: ") }
                            append("chương trình chỉ có một ngày, lặp lại mỗi ngày. Có thể đặt làm Chế độ mặc định trong danh sách chương trình.")
                        },
                        fontSize = 13.5.sp, lineHeight = 19.sp, color = Tok.ink,
                    )
                }
            }
            if (isCourse) Mut("Số ngày tự tính theo số ngày đã thêm vào chương trình.")
            PBtn("Tạo", { create(onCreated) }, Modifier.fillMaxWidth(), enabled = !busy)
        }
    }
    if (askBack) {
        MDialog(
            onDismiss = { askBack = false },
            title = "Chưa tạo chương trình",
            buttons = {
                PBtn("Hủy", { askBack = false; onBack() }, kind = BK.GHOST)
                PBtn("Tạo", { create(onCreated) })
            },
        ) { Mut("Bấm Tạo để tạo chương trình ${name.trim()}, hoặc Hủy để bỏ và quay lại.") }
    }
}
