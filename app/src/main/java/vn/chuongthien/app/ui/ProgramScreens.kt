package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MoreVert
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

    suspend fun duplicate(ctx: Context, p: Program): Long {
        val db = AppDb.get(ctx)
        val id = db.programs().insert(p.copy(id = 0, name = p.name + " (bản sao)", createdAt = System.currentTimeMillis()))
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

/** Màn "Chương trình chuông": danh sách các chương trình. */
@Composable
fun ProgramsScreen(openDrawer: () -> Unit, onOpen: (Long) -> Unit, onCreate: () -> Unit, onHome: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
    val bells by db.bells().observeAll().collectAsState(initial = emptyList())
    val resume = rememberResumeTick()
    val defaultId = remember(resume, programs) { Prefs(ctx).defaultProgramId }

    Scaffold(
        topBar = { TopBar("Chương trình chuông", openDrawer, onHome = onHome) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onCreate, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Tạo chương trình") })
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Mỗi chương trình là cách xếp chuông theo từng ngày của một khóa thiền. " +
                        "Chế độ mặc định là một ngày, lặp lại mỗi ngày khi không có khóa nào.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(programs, key = { it.id }) { p ->
                val mine = bells.filter { it.programId == p.id }
                val perDay = (0 until p.dayCount).map { d -> mine.count { it.day == d } }
                val sub = if (p.isCourse) {
                    val lo = perDay.minOrNull() ?: 0
                    val hi = perDay.maxOrNull() ?: 0
                    "${p.dayCount} ngày · " + (if (lo == hi) "$lo" else "$lo–$hi") + " chuông mỗi ngày"
                } else "1 ngày, lặp hằng ngày · ${mine.size} chuông"
                Card(
                    Modifier.fillMaxWidth().clickable { onOpen(p.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                        when {
                            p.isCourse -> Tag("Khóa thiền", false)
                            p.id == defaultId -> Tag("Chế độ mặc định", true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String, strong: Boolean) {
    Surface(
        color = if (strong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (strong) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
    ) { Text(text, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) }
}

/** Danh sách chuông của một ngày trong chương trình. */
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
    var deleteAsk by remember { mutableStateOf<Bell?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().padding(pad),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { header() }
        val list = bells
        if (list != null && list.isEmpty()) {
            item {
                Text(
                    "Ngày này chưa có chuông nào. Bấm nút + để thêm chuông.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(list.orEmpty(), key = { it.id }) { b ->
            BellCard(
                b = b,
                ringtoneName = ringtones.firstOrNull { it.id == b.ringtoneId }?.name ?: "1 tiếng chuông",
                past = false,
                onEdit = { onEdit(b.id) },
                onDuplicate = { onDuplicate(b.id) },
                onDelete = { deleteAsk = b },
                onToggle = { on ->
                    guarded("Bật/tắt chuông trong chương trình khóa thiền cần mật khẩu quản trị.") {
                        scope.launch {
                            db.bells().update(b.copy(enabled = on))
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        }
                    }
                },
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

/** Một chương trình: khóa thiền thì hiện danh sách ngày, chế độ mặc định thì hiện chuông của ngày duy nhất. */
@OptIn(ExperimentalFoundationApi::class)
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
    var dayOptions by remember { mutableStateOf<Int?>(null) }
    var defaultId by remember { mutableLongStateOf(Prefs(ctx).defaultProgramId) }
    val scope = rememberCoroutineScope()

    val p = program
    Scaffold(
        topBar = {
            TopBar(p?.name ?: "", onBack = onBack) {
                IconButton(onClick = { options = true }) { Icon(Icons.Filled.MoreVert, "Tùy chọn chương trình") }
            }
        },
        floatingActionButton = {
            if (p != null && !p.isCourse) FloatingActionButton(onClick = { onAdd(p.id, 0) }) { Icon(Icons.Filled.Add, "Thêm chuông") }
        },
    ) { pad ->
        if (p == null) return@Scaffold
        if (!p.isCourse) {
            DayBells(p.id, 0, header = { Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("1 ngày, lặp hằng ngày", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (p.id == defaultId) Tag("Chế độ mặc định", true)
                }
                if (p.id != defaultId) {
                    Text(
                        "Chương trình này chưa chạy. Muốn dùng hằng ngày thì vào nút ⋮ chọn Đặt làm Chế độ mặc định.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    )
                }
            } }, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate)
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${p.dayCount} ngày", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Tag("Khóa thiền", false)
                    }
                }
                items((0 until p.dayCount).toList(), key = { it }) { d ->
                    val dayBells = bells.filter { it.day == d }
                    val label = p.label(d)
                    Card(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { onOpenDay(d) }, onLongClick = { dayOptions = d }),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Ngày ${p.num(d)}", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                                Text(dayLine(dayBells), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            }
                            if (label.isNotEmpty()) Tag(label, false)
                        }
                    }
                }
                item { Column {
                    OutlinedButton(onClick = { scope.launch { ProgramOps.addDay(ctx, p) } }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Thêm ngày")
                    }
                    Text(
                        "Chạm vào một ngày để xem và sửa chuông. Giữ lâu để đổi tên ngày, sao chép chuông sang ngày khác hoặc xóa ngày.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp),
                    )
                } }
            }
        }
    }

    if (options && p != null) {
        ProgramOptions(
            p = p, isDefault = p.id == defaultId,
            onDismiss = { options = false },
            onSetDefault = {
                Prefs(ctx).defaultProgramId = p.id
                defaultId = p.id
                scope.launch { Scheduler.reschedule(ctx, Scheduler.Mode.EDITED) }
            },
            onDeleted = onBack,
            onDuplicated = onOpenProgram,
        )
    }
    val d = dayOptions
    if (d != null && p != null) DayOptions(p, d, onDismiss = { dayOptions = null })
}

/** Một ngày của khóa thiền. */
@Composable
fun ProgramDayScreen(
    programId: Long, day: Int, onBack: () -> Unit,
    onEdit: (Long) -> Unit, onAdd: (programId: Long, day: Int) -> Unit, onDuplicate: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val program by remember(programId) { db.programs().observe(programId) }.collectAsState(initial = null)
    var options by remember { mutableStateOf(false) }
    val p = program
    Scaffold(
        topBar = {
            TopBar("Ngày ${p?.num(day) ?: day} · ${p?.name ?: ""}", onBack = onBack) {
                IconButton(onClick = { options = true }) { Icon(Icons.Filled.MoreVert, "Tùy chọn của ngày") }
            }
        },
        floatingActionButton = { FloatingActionButton(onClick = { onAdd(programId, day) }) { Icon(Icons.Filled.Add, "Thêm chuông") } },
    ) { pad ->
        if (p == null) return@Scaffold
        if (day >= p.dayCount) { LaunchedEffect(Unit) { onBack() }; return@Scaffold }
        DayBells(programId, day, header = {
            val label = p.label(day)
            if (label.isNotEmpty()) Text(label, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Medium)
        }, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate, isCourse = p.isCourse)
    }
    if (options && p != null) DayOptions(p, day, onDismiss = { options = false }, onDeleted = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgramOptions(
    p: Program, isDefault: Boolean, onDismiss: () -> Unit,
    onSetDefault: () -> Unit, onDeleted: () -> Unit, onDuplicated: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    val gate = rememberGate()
    fun guarded(action: () -> Unit) =
        if (p.isCourse) gate.require("Sửa chương trình khóa thiền cần mật khẩu quản trị.", action) else action()
    /** Chương trình đang có trong Lịch khóa thiền thì không cho xóa hay bỏ khóa thiền. */
    fun unlessScheduled(what: String, action: () -> Unit) {
        scope.launch {
            val i = Courses.inSchedule(ctx, p.id)
            if (i != null) info = "Chương trình này đang có trong Lịch khóa thiền (khóa ${Courses.dm(i.first)} đến ${Courses.dm(i.last)}) nên không $what được. Xóa khóa đó khỏi Lịch khóa thiền trước."
            else action()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(bottom = 24.dp)) {
            Text("Tùy chọn chương trình", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 24.dp))
            Text(p.name, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
            ListItem(
                headlineContent = { Text("Khóa thiền") },
                supportingContent = { Text("Chạy theo Lịch khóa thiền; khi khóa đang chạy, mọi thay đổi phải xác nhận 2 lần") },
                trailingContent = {
                    Switch(checked = p.isCourse, onCheckedChange = { on ->
                        when {
                            !on && p.dayCount > 1 -> info = "Chương trình nhiều ngày phải là khóa thiền. Chế độ mặc định chỉ có một ngày, lặp lại mỗi ngày."
                            on && isDefault -> info = "Chương trình này đang là Chế độ mặc định nên không đổi thành khóa thiền được. Đặt chương trình khác làm Chế độ mặc định trước."
                            !on -> unlessScheduled("bỏ khóa thiền") { guarded { scope.launch { ProgramOps.setCourse(ctx, p, false) } } }
                            else -> scope.launch { ProgramOps.setCourse(ctx, p, true) }
                        }
                    })
                },
            )
            if (!p.isCourse) {
                ListItem(
                    headlineContent = { Text(if (isDefault) "Đang là Chế độ mặc định" else "Đặt làm Chế độ mặc định") },
                    supportingContent = { Text("Chạy lặp mỗi ngày khi không có khóa nào") },
                    modifier = if (isDefault) Modifier else Modifier.clickable { onSetDefault(); onDismiss() },
                )
            }
            ListItem(headlineContent = { Text("Đổi tên chương trình") }, modifier = Modifier.clickable { guarded { rename = true } })
            ListItem(
                headlineContent = { Text("Nhân bản chương trình") },
                supportingContent = { Text("Tạo bản sao để sửa thành chương trình khác") },
                modifier = Modifier.clickable {
                    scope.launch {
                        val id = ProgramOps.duplicate(ctx, p)
                        onDismiss()
                        onDuplicated(id)
                    }
                },
            )
            ListItem(
                headlineContent = { Text("Xóa chương trình", color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.clickable {
                    if (isDefault) info = "Chương trình này đang là Chế độ mặc định nên không xóa được. Đặt chương trình khác làm Chế độ mặc định trước."
                    else unlessScheduled("xóa") { guarded { askDelete = true } }
                },
            )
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
    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Xóa chương trình ${p.name}?") },
            text = { Text("Toàn bộ ngày và chuông của chương trình này sẽ bị xóa, không lấy lại được.") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    scope.launch {
                        ProgramOps.delete(ctx, p)
                        onDismiss()
                        onDeleted()
                    }
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Không xóa") } },
        )
    }
}

/** Tùy chọn của một ngày: đổi tên, sao chép chuông sang ngày khác, xóa ngày. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DayOptions(p: Program, day: Int, onDismiss: () -> Unit, onDeleted: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var label by remember { mutableStateOf(p.label(day)) }
    val targets = remember { mutableStateListOf<Int>() }
    var askDelete by remember { mutableStateOf(false) }
    val gate = rememberGate()
    val reason = "Sửa chương trình khóa thiền cần mật khẩu quản trị."

    fun saveLabel() {
        if (label.trim() != p.label(day)) scope.launch { ProgramOps.renameDay(ctx, p, day, label) }
    }

    AlertDialog(
        onDismissRequest = { saveLabel(); onDismiss() },
        title = {
            Column {
                Text("Tùy chọn của ngày")
                Text("Ngày ${p.num(day)} · ${p.name}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label, onValueChange = { label = it },
                    label = { Text("Tên ngày") }, placeholder = { Text("Ví dụ: Ngày Vipassana") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                if (p.dayCount > 1) {
                    Text("Sao chép chuông của Ngày ${p.num(day)} sang", fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0 until p.dayCount).filter { it != day }.forEach { d ->
                            FilterChip(
                                selected = d in targets,
                                onClick = { if (d in targets) targets.remove(d) else targets.add(d) },
                                label = { Text("Ngày ${p.num(d)}") },
                            )
                        }
                    }
                    Text(
                        "Chuông cũ của các ngày được chọn sẽ được thay bằng chuông của Ngày ${p.num(day)}.",
                        fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { askDelete = true }) { Text("Xóa ngày này", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            if (targets.isNotEmpty()) {
                TextButton(onClick = {
                    saveLabel()
                    val t = targets.toList()
                    gate.require(reason) {
                        scope.launch { ProgramOps.copyDay(ctx, p, day, t) }
                        onDismiss()
                    }
                }) { Text("Sao chép sang ${targets.size} ngày") }
            }
        },
        dismissButton = { TextButton(onClick = { saveLabel(); onDismiss() }) { Text("Đóng") } },
    )

    if (askDelete) {
        val last = day == p.dayCount - 1
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Xóa Ngày ${p.num(day)}?") },
            text = {
                Text(
                    "Các chuông của Ngày ${p.num(day)} sẽ bị xóa." +
                        if (last) "" else " Các ngày sau lùi lên một số: Ngày ${p.num(day + 1)} thành Ngày ${p.num(day)}, và cứ thế."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    gate.require(reason) {
                        scope.launch { ProgramOps.deleteDay(ctx, p, day) }
                        onDismiss()
                        onDeleted()
                    }
                }) { Text("Xóa ngày", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Không xóa") } },
        )
    }
    GateDialog(gate)
}

@Composable
fun InfoDialog(text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Đã hiểu") } },
    )
}

@Composable
fun TextDialog(title: String, label: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = v, onValueChange = { v = it }, label = { Text(label) }, singleLine = true) },
        confirmButton = { TextButton(enabled = v.isNotBlank(), onClick = { onSave(v.trim()) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
    )
}

/** Màn "Tạo chương trình". */
@Composable
fun CreateProgramScreen(onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var isCourse by remember { mutableStateOf(true) }
    var days by remember { mutableIntStateOf(10) }
    var copy by remember { mutableStateOf(false) }
    var sourceId by remember { mutableLongStateOf(0L) }
    var sourceDay by remember { mutableIntStateOf(0) }
    var pickSource by remember { mutableStateOf(false) }
    var pickDay by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val source = programs.firstOrNull { it.id == sourceId } ?: programs.firstOrNull()

    fun create() {
        if (name.isBlank()) { nameError = true; return }
        if (busy) return
        busy = true
        scope.launch {
            val id = ProgramOps.create(ctx, name.trim(), isCourse, days, if (copy) source else null, sourceDay)
            onCreated(id)
        }
    }

    Scaffold(
        topBar = { TopBar("Tạo chương trình", onBack = onBack) { TextButton(onClick = { create() }) { Text("Tạo") } } },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it; nameError = false },
                label = { Text("Tên chương trình") }, placeholder = { Text("Ví dụ: Khóa 3 ngày") },
                isError = nameError, supportingText = { if (nameError) Text("Cần nhập tên chương trình") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )

            Text("Loại", fontWeight = FontWeight.Medium)
            Choice(isCourse, "Khóa thiền", "Chạy theo Lịch khóa thiền; khi khóa đang chạy, mọi thay đổi phải xác nhận 2 lần") { isCourse = true }
            Choice(!isCourse, "Chế độ mặc định", "Một ngày lặp lại mỗi ngày khi không có khóa nào") { isCourse = false }

            if (isCourse) {
                Text("Số ngày", fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { if (days > 1) days-- }) { Text("−", fontSize = 20.sp) }
                    Text("$days", fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 20.dp))
                    OutlinedButton(onClick = { if (days < 60) days++ }) { Text("+", fontSize = 20.sp) }
                    Spacer(Modifier.width(16.dp))
                    Text(if (days == 1) "Ngày 0" else "Ngày 0 đến Ngày ${days - 1}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("Bắt đầu từ", fontWeight = FontWeight.Medium)
            Choice(!copy, "Chương trình trống", "Tự thêm chuông cho từng ngày") { copy = false }
            Choice(copy, "Sao chép từ chương trình có sẵn", "Lấy chuông có sẵn rồi sửa lại") {
                copy = true
                source?.let { if (isCourse && it.isCourse) days = it.dayCount }
            }
            if (copy && source != null) {
                Box(Modifier.padding(start = 40.dp)) {
                    OutlinedCard(Modifier.fillMaxWidth().clickable { pickSource = true }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(source.name, Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowDropDown, null)
                        }
                    }
                    DropdownMenu(expanded = pickSource, onDismissRequest = { pickSource = false }) {
                        programs.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name) }, onClick = {
                                sourceId = s.id; sourceDay = 0; pickSource = false
                                if (isCourse && s.isCourse) days = s.dayCount
                            })
                        }
                    }
                }
                if (!isCourse && source.dayCount > 1) {
                    Box(Modifier.padding(start = 40.dp)) {
                        OutlinedCard(Modifier.fillMaxWidth().clickable { pickDay = true }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Lấy chuông của Ngày ${sourceDay.coerceAtMost(source.dayCount - 1)}", Modifier.weight(1f))
                                Icon(Icons.Filled.ArrowDropDown, null)
                            }
                        }
                        DropdownMenu(expanded = pickDay, onDismissRequest = { pickDay = false }) {
                            (0 until source.dayCount).forEach { d ->
                                DropdownMenuItem(text = { Text("Ngày $d") }, onClick = { sourceDay = d; pickDay = false })
                            }
                        }
                    }
                }
                if (isCourse && source.isCourse && days < source.dayCount) {
                    Text(
                        "Chỉ lấy chuông của Ngày 0 đến Ngày ${days - 1}; các ngày sau của ${source.name} không được sao chép.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(start = 40.dp),
                    )
                } else if (isCourse && !source.isCourse) {
                    Text(
                        "${source.name} chỉ có một ngày, nên chuông được chép vào Ngày 0.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(start = 40.dp),
                    )
                }
            }

            Text(
                if (isCourse) "Tạo xong sẽ mở danh sách ngày để đặt tên ngày và thêm chuông."
                else "Tạo xong sẽ mở danh sách chuông. Muốn dùng hằng ngày thì chọn Đặt làm Chế độ mặc định trong nút ⋮.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
            )
            Button(onClick = { create() }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Tạo") }
        }
    }
}

@Composable
private fun Choice(selected: Boolean, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title)
            Text(sub, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
