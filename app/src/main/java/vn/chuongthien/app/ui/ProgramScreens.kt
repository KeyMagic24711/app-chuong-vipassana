package vn.chuongthien.app.ui

import androidx.compose.foundation.border
import vn.chuongthien.app.data.Undo
import vn.chuongthien.app.data.DayGroups
import vn.chuongthien.app.data.BellScope
import vn.chuongthien.app.data.Names
import vn.chuongthien.app.data.Presets
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import android.content.Context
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.withTransaction
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Overlap
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.tr
import vn.chuongthien.app.Lang

/** Các thao tác trên chương trình; mỗi thao tác xong đều hẹn lại chuông. */
object ProgramOps {
    /**
     * Bản 1.3.1 (Lần 3c): thêm, xóa, đổi tên ngày, chọn ngày bắt đầu chạy lần lượt. Bấm "Thêm ngày" hai lần thật nhanh
     * thì hai lần cùng đọc số ngày cũ trước khi lần kia ghi xong, nên chỉ thêm được một ngày (Kiểm thử run 50478142810,
     * `CourseFlowTest`). Khóa này bắt lần sau chờ lần trước ghi xong rồi mới đọc lại chương trình.
     */
    private val dayLock = Mutex()
    private suspend fun done(ctx: Context) = Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)

    /**
     * Mục 6 (bản 1.3.1, điểm 4): lần sửa vừa rồi làm hai khóa trùng nhau nên không lưu; màn chương trình hiện câu này.
     * Lần 8c: dùng StateFlow, không dùng trạng thái Compose (`mutableStateOf`): ghi trạng thái Compose từ ngoài màn hình
     * (việc chạy nền, test không có màn hình) làm các test giao diện chạy sau trong cùng JVM chờ Compose rảnh mãi (Lần 8, 8b).
     */
    val clashMsg = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /** Chạy [block]; làm hai khóa trùng nhau thì hoàn lại, ghi [clashMsg] và trả về false. */
    private suspend fun checked(ctx: Context, block: suspend () -> Unit): Boolean = try {
        Courses.checked(ctx) { block() }
        true
    } catch (e: Courses.ClashException) {
        clashMsg.value = Courses.changeMessage(e.clash)
        false
    }

    /** Chương trình [p] có đang là Chế độ mặc định chạy vòng không. */
    private fun isRunningDefault(ctx: Context, p: Program) = !p.isCourse && Prefs(ctx).defaultProgramId == p.id

    /** Hôm nay Chế độ mặc định đang ở ngày thứ mấy (từ 0). */
    private suspend fun todayIndex(ctx: Context): Int = Plan.defaultDay(ctx, LocalDate.now()).day

    /** Tạo chương trình trống gồm [dayCount] ngày (1..60); thêm, bớt ngày sau trong màn chương trình. */
    suspend fun create(
        ctx: Context, name: String, isCourse: Boolean,
        numbered: Boolean = true, protect: Boolean = isCourse, showSeek: Boolean = false,
        dayCount: Int = 1,
    ): Long {
        val count = dayCount.coerceIn(1, 60)
        val stored = Names.programToVi(name)
        val id = AppDb.get(ctx).programs().insert(Program(name = stored, isCourse = isCourse, dayCount = count, numbered = numbered, protect = protect, showSeek = showSeek))
        done(ctx)
        return id
    }

    suspend fun rename(ctx: Context, p: Program, name: String) {
        AppDb.get(ctx).programs().update(p.copy(name = Names.programToVi(name)))
        done(ctx)
    }

    /** Đổi các công tắc của chương trình (Dùng cho khóa thiền, Đánh số, Bảo vệ, Hiện thanh thời gian). */
    suspend fun update(ctx: Context, p: Program) {
        AppDb.get(ctx).programs().update(p)
        done(ctx)
    }

    /** Mục G (1.6b): ngày cuối của khóa từ phút [min] về chuông ngày thường; null là cả ngày theo khóa. */
    suspend fun setLastDayCut(ctx: Context, programId: Long, min: Int?) {
        val db = AppDb.get(ctx)
        if (checked(ctx) { db.programs().get(programId)?.let { db.programs().update(vn.chuongthien.app.data.Presets.withLastDayCut(it, min)) } }) done(ctx)
    }

    suspend fun duplicate(ctx: Context, p: Program, name: String = p.name + " (bản sao)"): Long {
        val stored = Names.programToVi(name)
        val db = AppDb.get(ctx)
        val id = db.withTransaction {
            val id = db.programs().insert(p.copy(id = 0, name = stored, createdAt = System.currentTimeMillis()))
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
    suspend fun insertDay(ctx: Context, old: Program, at: Int): Unit = dayLock.withLock {
        val db = AppDb.get(ctx)
        val p = db.programs().get(old.id) ?: return@withLock
        val pos = at.coerceIn(0, p.dayCount)
        val cur = if (isRunningDefault(ctx, p)) todayIndex(ctx) else -1
        val ok = checked(ctx) {
            db.bells().shiftFrom(p.id, pos)
            val l = p.labels().toMutableList()
            l.add(pos, "")
            val start = if (p.isCourse && pos <= p.startIndex) p.startIndex + 1 else p.startIndex
            db.programs().update(p.copy(dayCount = p.dayCount + 1, startIndex = start, startPinned = true, dayGroups = DayGroups.inserted(p.dayGroups, pos)).withLabels(l))
        }
        if (!ok) return@withLock
        if (cur >= 0) Plan.changeDefaultDay(ctx, p.dayCount + 1, if (pos <= cur) cur + 1 else cur)
        done(ctx)
    }

    /** Chọn ngày [index] làm ngày bắt đầu khóa (ngày khai giảng khi xếp lịch). */
    suspend fun setStart(ctx: Context, old: Program, index: Int): Unit = dayLock.withLock {
        val db = AppDb.get(ctx)
        val p = db.programs().get(old.id) ?: return@withLock
        if (index !in 0 until p.dayCount) return@withLock
        if (!checked(ctx) { db.programs().update(p.copy(startIndex = index, startPinned = true)) }) return@withLock
        done(ctx)
    }

    /** Chế độ mặc định chạy vòng: từ hôm nay chạy theo ngày [index]. */
    suspend fun runToday(ctx: Context, p: Program, index: Int) {
        Plan.changeDefaultDay(ctx, p.dayCount, index)
        done(ctx)
    }

    suspend fun renameDay(ctx: Context, old: Program, day: Int, label: String): Unit = dayLock.withLock {
        val db = AppDb.get(ctx)
        val p = db.programs().get(old.id) ?: return@withLock
        val l = p.labels().toMutableList()
        if (day !in l.indices) return@withLock
        l[day] = Names.dayLabelToVi(label)
        db.programs().update(p.withLabels(l))
    }

    /**
     * Xóa ngày [day]. Mục 25: đọc lại chương trình từ CSDL như [insertDay]; bản trên màn có thể chưa kịp cập nhật sau lần
     * thêm, xóa ngày trước đó, dùng nó thì nhãn ngày, số ngày và ngày bắt đầu khóa bị ghi sai.
     */
    suspend fun deleteDay(ctx: Context, old: Program, day: Int): Unit = dayLock.withLock {
        val db = AppDb.get(ctx)
        val p = db.programs().get(old.id) ?: return@withLock
        if (p.dayCount <= 1 || day !in 0 until p.dayCount) return@withLock
        val cur = if (isRunningDefault(ctx, p)) todayIndex(ctx) else -1
        val count = p.dayCount - 1
        val ok = checked(ctx) {
            db.bells().deleteDay(p.id, day)
            db.bells().shiftAfter(p.id, day)
            val l = p.labels().toMutableList().also { if (day in it.indices) it.removeAt(day) }
            val start = (if (day < p.startIndex) p.startIndex - 1 else p.startIndex).coerceIn(0, count - 1)
            db.programs().update(p.copy(dayCount = count, startIndex = start, dayGroups = DayGroups.deleted(p.dayGroups, day)).withLabels(l))
        }
        if (!ok) return@withLock
        if (cur >= 0) Plan.changeDefaultDay(ctx, count, (if (day < cur) cur - 1 else cur).coerceIn(0, count - 1))
        done(ctx)
    }

    /** Chuông cũ của các ngày đích được thay bằng chuông của ngày [from]. */
    suspend fun copyDay(ctx: Context, p: Program, from: Int, targets: Collection<Int>) {
        val db = AppDb.get(ctx)
        val ok = checked(ctx) {
            val src = db.bells().day(p.id, from)
            targets.filter { it != from }.forEach { t ->
                db.bells().deleteDay(p.id, t)
                db.bells().insertAll(src.map { it.copy(id = 0, day = t) })
            }
        }
        if (!ok) return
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
        else -> DayGroups.of(p, bells).size.let { g ->
            tr("%d ngày · %d kiểu ngày · %s chuông mỗi ngày", "%d days · %d day types · %s bells a day").format(p.dayCount, g, n)
        }
    }
}

/** Nhãn loại chương trình. [short]: trong màn chương trình (mockup M6) Chế độ mặc định ghi gọn "Mặc định". */
@Composable
private fun KindBadges(p: Program, isDefault: Boolean, short: Boolean = false, running: Boolean = false) {
    if (!isDefault && !p.isCourse) return
    // Xếp dọc để hai nhãn vẫn vừa khi chữ to.
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (isDefault) Badge(if (short) tr("Mặc định", "Default") else tr("Chế độ mặc định", "Default mode"), dark = true)
        // Rà soát thu5, C5 (mockup M8d): chương trình của khóa đang chạy.
        if (running) Badge(tr("Đang chạy", "Running"), dark = true)
        if (p.isCourse) Badge(tr("Khóa thiền", "Course"))
    }
}

/** Màn tr("Chương trình chuông", "Bell program"): danh sách các chương trình; giữ lâu để mở menu. */
@Composable
fun ProgramsScreen(openDrawer: () -> Unit, onOpen: (Long) -> Unit, onCreate: () -> Unit, header: (@Composable () -> Unit)? = null) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val undo = LocalUndo.current
    val programs by db.programs().observeAll().collectAsState(emptyList(), UiMain)
    val bells by db.bells().observeAll().collectAsState(emptyList(), UiMain)
    var defaultId by remember { mutableLongStateOf(Prefs(ctx).defaultProgramId) }
    val resume = rememberResumeTick()
    MainEffect(resume, programs) { defaultId = Plan.defaultProgram(ctx)?.id ?: 0L }
    var runningId by remember { mutableLongStateOf(0L) }
    val runs by db.runs().observeAll().collectAsState(emptyList(), UiMain)
    MainEffect(resume, programs, runs) { runningId = Courses.running(ctx)?.run?.programId ?: 0L }
    /** Chương trình đang mở menu giữ lâu, kèm số lần mở (mỗi lần mở là một phiên mới). */
    var menu by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var opens by remember { mutableIntStateOf(0) }
    // Bản 1.6b (mục B, Mẫu 19.1–19.2): danh sách 8 mẫu có sẵn thu gọn ở cuối, bấm Hiện mới xổ ra.
    var presetsOpen by rememberSaveable { mutableStateOf(false) }
    val presets = remember { Presets.all(ctx) }
    val existingNames = remember(programs) { programs.map { it.name }.toSet() }

    Scaffold(
        containerColor = pal.bg,
        topBar = { header?.invoke() ?: TopBar(tr("Mẫu khóa", "Templates"), help = programsHelp(), guide = 3) },
        floatingActionButton = { AddFab(tr("Tạo mẫu khóa", "New template"), onCreate) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Mockup C1 (anh duyệt 16/12): bỏ dòng chữ mờ, giải thích chỉ còn ở dấu ? trên thanh tiêu đề.
            items(programs, key = { it.id }) { p ->
                val isDefault = p.id == defaultId
                Box {
                    SoftCard(highlight = isDefault || p.id == runningId, onClick = { onOpen(p.id) }, onLongClick = { menu = p.id to ++opens }) {
                        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(p.label, color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Muted(programSub(p, bells.filter { it.programId == p.id }), size = 13)
                            }
                            KindBadges(p, isDefault, running = p.id == runningId)
                            IconBtn(Ico.More, tr("Tùy chọn chương trình", "Program options"), { menu = p.id to ++opens }, tint = pal.ink2, size = 18.dp)
                        }
                        // Vạch 24 giờ của kiểu ngày có nhiều ngày nhất.
                        val main = remember(bells, p) { DayGroups.of(p, bells.filter { it.programId == p.id }).maxByOrNull { it.days.size } }
                        if (main != null && main.bells.isNotEmpty()) DayStrip(main.bells.map { it.hour * 60 + it.minute }, Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp))
                    }
                    menu?.takeIf { it.first == p.id }?.let { (_, n) ->
                        key(n) {
                            ProgramMenu(p, isDefault, onDismiss = { menu = null }, onDefaultChanged = { defaultId = it }, onDeleted = {}, onDuplicated = onOpen)
                        }
                    }
                }
            }
            item(key = "presets-toggle") {
                StatusLine(
                    tr("Mẫu có sẵn · %d mẫu", "Built-in templates · %d templates").format(presets.size),
                    if (presetsOpen) tr("Ẩn", "Hide") else tr("Hiện", "Show"),
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                ) { presetsOpen = !presetsOpen }
            }
            if (presetsOpen) {
                item(key = "presets-list") {
                    SoftCard {
                        Column(Modifier.fillMaxWidth()) {
                            presets.forEachIndexed { idx, t ->
                                if (idx > 0) HorizontalDivider(color = pal.line)
                                val have = t.name in existingNames
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(t.shownName, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Muted(Presets.subtitle(t, have), size = 12)
                                    }
                                    Box(
                                        Modifier.clip(RoundedCornerShape(18.dp))
                                            .background(pal.chip)
                                            .clickable(role = Role.Button) {
                                                scope.launch(UiMain) {
                                                    val (newId, savedName) = Presets.install(ctx, t.id)
                                                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                                                    undo?.offer(UndoState.Item(
                                                        tr("Đã thêm %s", "Added %s").format(Names.program(savedName)),
                                                        undo = {
                                                            Courses.dropProgram(db, newId)
                                                        },
                                                    ))
                                                }
                                            }
                                            .heightIn(min = 36.dp)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(tr("Tải về", "Add"), color = pal.onChip, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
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
private fun OptionsMenu(open: Boolean, title: String, subtitle: String?, items: List<MenuItem>, onDismiss: () -> Unit, lead: Int = 0, extra: @Composable () -> Unit = {}) {
    if (!open) return
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = pal.card) {
        Column(Modifier.padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text(title, color = pal.title, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 20.dp))
            if (subtitle != null) Muted(subtitle, Modifier.padding(horizontal = 20.dp, vertical = 4.dp), size = 13)
            items.take(lead).forEach { m -> SettingRow(m.icon, m.title, sub = m.sub, danger = m.danger, onClick = m.onClick) }
            extra()
            items.drop(lead).forEach { m -> SettingRow(m.icon, m.title, sub = m.sub, danger = m.danger, onClick = m.onClick) }
        }
    }
}

/**
 * Tùy chọn của một chương trình (giữ lâu ở danh sách, hoặc nút ⋮), mockup M5b: Chế độ mặc định, 4 công tắc
 * (Dùng cho khóa thiền, Đánh số ngày tự động, Bảo vệ bằng mật khẩu, Hiện thanh thời gian khi phát), Đổi tên, Nhân bản, Xóa.
 * Mỗi lần mở là một phiên mới (gọi trong key()), đóng mọi hộp thoại thì gọi [onDismiss].
 */
@Composable
private fun ProgramMenu(
    p: Program, isDefault: Boolean, onDismiss: () -> Unit, onDefaultChanged: (Long) -> Unit,
    onDeleted: () -> Unit, onDuplicated: (Long) -> Unit,
    onMergeSplit: (() -> Unit)? = null,
    onDayCount: (() -> Unit)? = null,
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
    fun guarded(action: () -> Unit) = gate.requireProgram(p, reason, action)
    /** Chương trình đang có trong Lịch khóa thiền thì không cho xóa hay bỏ Khóa thiền. */
    fun unlessScheduled(action: () -> Unit) {
        scope.launch(UiMain) {
            val i = Courses.inSchedule(ctx, p.id)
            if (i != null) info = tr(
                "Chương trình đang có trong Lịch khóa thiền (%s → %s) nên không xóa hay tắt Dùng cho khóa thiền được. Hãy xóa khóa đó khỏi lịch trước.",
                "This program is in the course schedule (%s → %s), so it cannot be deleted or stop being used for courses. Remove that course first.",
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
                    else scope.launch(UiMain) {
                        Plan.setDefault(ctx, p.id); onDefaultChanged(p.id)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED); onDismiss()
                    }
                }
            }
        })
        add(MenuItem(Ico.Edit, tr("Đổi tên chương trình", "Rename program")) { pick { guarded { rename = true } } })
        add(MenuItem(Ico.Copy, tr("Tạo bản sao chương trình", "Copy program"),
            sub = tr("Dùng làm mẫu cho chương trình khác", "Use it as a template for another program")) { pick { dup = true } })
        if ((p.dayCount > 1 || p.isCourse) && onDayCount != null) add(MenuItem(Ico.Plus, tr("Thêm, bớt ngày", "Add or remove days"),
            sub = tr("Đang có %d ngày", "%d days now").format(p.dayCount)) { pick { onDismiss(); onDayCount() } })
        if (p.dayCount > 1 && onMergeSplit != null) add(MenuItem(Ico.Cal, tr("Gộp, tách ngày", "Merge or split days"),
            sub = tr("App tự nhóm các ngày giống nhau", "The app groups matching days automatically")) { pick { onDismiss(); onMergeSplit() } })
        // Bản 1.4 (R6): trên Bell Remote, gửi chương trình này sang máy chuông khác (Bell Remote hiện hộp chọn máy).
        if (vn.chuongthien.app.BuildConfig.REMOTE) add(MenuItem(Ico.Upload, tr("Gửi sang máy khác", "Send to other devices")) {
            pick { vn.chuongthien.app.data.Effects.sendProgram.value = p.id to p.label; onDismiss() }
        })
        add(MenuItem(Ico.Trash, tr("Xóa chương trình", "Delete program"), danger = true) {
            pick { unlessScheduled { gate.require(Act.PROGRAM_DELETE, tr("Xóa chương trình cần mật khẩu.", "Deleting a program needs the password.")) { askDelete = true } } }
        })
    }
    val lead = if (p.isCourse) 0 else 1
    OptionsMenu(open, tr("Tùy chọn chương trình", "Program options"), p.label, items, onDismiss, lead = lead) {
        SettingRow(Ico.Cal, tr("Dùng cho khóa thiền", "Use for courses"), sub = tr("Chạy theo Lịch khóa thiền", "Runs from the course schedule"),
            trailing = {
                AppSwitch(p.isCourse, { on ->
                    when {
                        on && isDefault -> info = tr("Chương trình này đang là Chế độ mặc định nên không dùng cho khóa thiền được. Bỏ Chế độ mặc định trước.",
                            "This program is the default mode, so it cannot be used for courses. Remove the default mode first.")
                        !on -> unlessScheduled { guarded { scope.launch(UiMain) { ProgramOps.update(ctx, p.copy(isCourse = false)) } } }
                        else -> guarded { scope.launch(UiMain) { ProgramOps.update(ctx, p.copy(isCourse = true)) } }
                    }
                })
            })
        SettingRow(Ico.ListI, tr("Đánh số ngày tự động", "Number days automatically"),
            sub = tr("Tắt để tự đặt tên từng ngày. Bật lại thì tên đã đặt giữ làm nhãn.", "Off: name each day yourself. Turned back on, those names stay as labels."),
            trailing = { AppSwitch(p.numbered, { on -> guarded { scope.launch(UiMain) { ProgramOps.update(ctx, p.copy(numbered = on)) } } }) })
        if (oldPassword(ctx)) SettingRow(Ico.Lock, tr("Bảo vệ bằng mật khẩu", "Password protect"),
            trailing = { AppSwitch(p.protect, { on -> guarded { scope.launch(UiMain) { ProgramOps.update(ctx, p.copy(protect = on)) } } }) })
        SettingRow(Ico.Play, tr("Hiện thanh thời gian khi phát", "Show time bar while ringing"),
            trailing = { AppSwitch(p.showSeek, { on -> guarded { scope.launch(UiMain) { ProgramOps.update(ctx, p.copy(showSeek = on)) } } }) })
    }

    info?.let { InfoDialog(it) { info = null; if (!open) onDismiss() } }
    GateDialog(gate)
    if (rename) {
        TextDialog(tr("Đổi tên chương trình", "Rename program"), tr("Tên chương trình", "Program name"), p.label, onDismiss = { rename = false; onDismiss() }) {
            scope.launch(UiMain) { ProgramOps.rename(ctx, p, it) }; rename = false; onDismiss()
        }
    }
    if (dup) {
        var name by remember { mutableStateOf(p.label + tr(" (bản sao)", " (copy)")) }
        AppDialog(tr("Tạo bản sao chương trình", "Copy program"), { dup = false; onDismiss() }, confirm = tr("Tạo bản sao", "Make copy"), confirmEnabled = name.isNotBlank(), onConfirm = {
            dup = false
            scope.launch(UiMain) { val id = ProgramOps.duplicate(ctx, p, name.trim()); onDismiss(); onDuplicated(id) }
        }) {
            Muted(tr("Tạo bản sao của %s, gồm %d ngày và toàn bộ chuông.", "Copies %s with its %d days and all bells.").format(p.label, p.dayCount))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Tên bản sao", "Copy name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
    if (askUnset) {
        AppDialog(tr("Bỏ Chế độ mặc định?", "Remove default mode?"), { askUnset = false; onDismiss() }, confirm = tr("Bỏ mặc định", "Remove default"), danger = true, onConfirm = {
            askUnset = false
            scope.launch(UiMain) { Plan.setDefault(ctx, 0); onDefaultChanged(0); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED); onDismiss() }
        }) {
            Muted(tr("%s sẽ không còn là Chế độ mặc định. Khi không có khóa thiền nào chạy, sẽ không có chuông nào kêu.",
                "%s will no longer be the default mode. When no course is running, no bells will ring.").format(p.label))
        }
    }
    if (askDelete) {
        MainEffect(Unit) { delNote = "" }
        AppDialog(tr("Xóa chương trình %s?", "Delete %s?").format(p.label), { askDelete = false; onDismiss() }, confirm = tr("Xóa chương trình", "Delete program"),
            dismiss = tr("Không xóa", "Keep"), danger = true, onConfirm = {
                askDelete = false
                scope.launch(UiMain) {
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
            Muted(tr("Toàn bộ %d ngày và chuông của chương trình sẽ bị xóa. Nếu nhầm, bấm Hoàn tác ngay sau khi xóa; sau đó chỉ lấy lại được bằng file sao lưu.",
                "Deletes its %d days and all bells. If it was a mistake, tap Undo right after deleting; later only a backup can bring it back.").format(p.dayCount) +
                if (isDefault) tr(" Đây là Chế độ mặc định: sau khi xóa, những ngày không có khóa thiền sẽ không có chuông.", " It is the default mode: after deleting it, days without a course have no bells.") else "")
        }
    }
}

/** Danh sách chuông của một ngày trong chương trình. */
@Composable
private fun DayBells(
    p: Program, day: Int, header: @Composable () -> Unit, pad: PaddingValues,
    onEdit: (Long) -> Unit, onDuplicate: (Long) -> Unit, onAdd: () -> Unit, footer: (@Composable () -> Unit)? = null,
    /** false: không vẽ nút Thêm chuông khi ngày trống (nút đã có ở [footer]). */
    emptyButton: Boolean = true,
    /** Các ngày cùng kiểu: bật tắt, xóa ở đây đổi cho mọi ngày này. */
    days: List<Int> = listOf(day),
    /** Mọi chuông của chương trình (dùng để nhận biết chuông cuối khác giờ giữa các ngày trong nhóm). */
    allBells: List<Bell> = emptyList(),
    onOpenVariableLast: ((DayGroups.VariableLast) -> Unit)? = null,
) {
    val gate = rememberGate()
    val reason = programReason(p)
    fun guarded(action: () -> Unit) = gate.requireProgram(p, reason, action)
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val bells by remember(p.id, day) { db.bells().observeDay(p.id, day) }.collectAsState(null, UiMain)
    val ringtones by db.ringtones().observeAll().collectAsState(emptyList(), UiMain)
    val tones = remember(ringtones) { ringtones.associateBy { it.id } }
    var deleteAsk by remember { mutableStateOf<Bell?>(null) }
    val undo = LocalUndo.current
    // Chuông đè giờ chuông khác trong ngày (mục 7 bổ sung, mockup M6a); bài đổi theo ngày lấy bài dài nhất.
    // Mục 9 (bản 1.3.1): so cả với ngày trước, ngày sau của chương trình (nhạc chạy qua 0:00).
    var around by remember(p.id, day) { mutableStateOf(Overlap.Around()) }
    MainEffect(p.id, p.dayCount, day, bells) { around = Overlap.around(db, p, day) }
    val warns = remember(bells, tones, around) {
        Overlap.marks(bells.orEmpty(), { id -> tones[id]?.durationMs ?: 0L }, 0L, conservative = true, around = around)
    }
    val varLast = remember(days, allBells) { DayGroups.variableLast(days, allBells) }
    val courseDay = if (days.size == 1) p.num(day) else null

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
                if (emptyButton) PrimaryButton(tr("Thêm chuông", "Add bell"), onAdd, Modifier.fillMaxWidth())
            }
        }
        val lastId = list?.lastOrNull()?.id
        items(list.orEmpty(), key = { it.id }) { b ->
            val isVar = varLast != null && b.id == lastId
            val toneText = soundLabel(b, tones, courseDay)
            BellCard(
                b = b, ringtoneName = toneText, past = false,
                titleOverride = if (isVar) Names.bell(varLast!!.baseName) else null,
                subOverride = if (isVar) {
                    val range = tr("%s đến %s, mỗi ngày một giờ", "%s to %s, different time each day")
                        .format(Courses.hhmm(varLast!!.minMin), Courses.hhmm(varLast.maxMin))
                    "♪ $toneText · $range" + if (!b.enabled) tr(" · đang tắt", " · off") else ""
                } else null,
                onEdit = { if (isVar && onOpenVariableLast != null) onOpenVariableLast(varLast!!) else onEdit(b.id) },
                onDuplicate = { onDuplicate(b.id) },
                onDelete = { deleteAsk = b },
                onToggle = { on -> guarded { scope.launch(UiMain) {
                    if (days.size > 1) BellScope.applyDays(ctx, b, b.copy(enabled = on), days) else db.bells().update(b.copy(enabled = on))
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                } } },
                warn = warns[b.id],
            )
        }
        if (footer != null) item(key = "footer") { footer() }
    }
    deleteAsk?.let { b ->
        DeleteBellDialog(b, onDismiss = { deleteAsk = null }, where = p.label + if (days.size > 1) " · " + DayGroups.title(p, days) else if (p.dayCount > 1) " · " + p.fullDayName(day) else "") {
            deleteAsk = null
            // Như xóa chuông ở các màn khác: có Hoàn tác (rà soát thu5, đồng bộ với C4).
            guarded { scope.launch(UiMain) {
                if (days.size > 1) {
                    val snap = vn.chuongthien.app.data.EditUndo.programs(ctx, listOf(p.id))
                    BellScope.applyDays(ctx, b, null, days)
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    undo?.offer(UndoState.Item(tr("Đã xóa chuông %s %s, %d ngày", "Deleted %s %s, %d days").format(b.hhmm(), b.shownName, days.size), undo = { vn.chuongthien.app.data.EditUndo.restore(ctx, snap) }))
                } else { db.bells().delete(b); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED); undo.bellDeleted(ctx, b) }
            } }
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
    // Mục 6 (bản 1.3.1): thêm, xóa ngày, đổi ngày bắt đầu làm hai khóa trùng nhau thì không lưu, báo ở đây.
    ProgramOps.clashMsg.collectAsState(UiMain).value?.let { m -> InfoDialog(m) { ProgramOps.clashMsg.value = null } }
    val db = remember { AppDb.get(ctx) }
    val program by remember(programId) { db.programs().observe(programId) }.collectAsState(null, UiMain)
    val bells by remember(programId) { db.bells().observeProgram(programId) }.collectAsState(emptyList(), UiMain)
    var menu by remember { mutableIntStateOf(0) }
    var dayMenu by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var groupMenu by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var splitGroup by remember { mutableStateOf<List<Int>?>(null) }
    var joinGroup by remember { mutableStateOf<List<Int>?>(null) }
    var mergeSplitOpen by remember { mutableStateOf(false) }
    var opens by remember { mutableIntStateOf(0) }
    var defaultId by remember { mutableLongStateOf(Prefs(ctx).defaultProgramId) }
    var todayIdx by remember { mutableIntStateOf(-1) }
    var tick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    val p = program
    /** Khóa đang chạy bằng chương trình này (rà soát thu5, B2 và C5, mockup M8d). */
    var running by remember { mutableStateOf<Courses.Info?>(null) }
    var runCopy by remember { mutableStateOf<Program?>(null) }
    val runs by db.runs().observeAll().collectAsState(emptyList(), UiMain)
    MainEffect(p, defaultId, tick, runs) {
        running = p?.takeIf { it.isCourse }?.let { Courses.runningOf(ctx, it.id) }
        runCopy = running?.let { db.programs().get(it.run.copyId) }
        todayIdx = when {
            p != null && p.id == defaultId && !p.isCourse -> Plan.defaultDay(ctx, LocalDate.now()).day
            running?.live == true -> (Courses.today() - running!!.first).toInt()
            else -> -1
        }
    }
    /** Mục U (1.6b): lần sửa mẫu mà khóa đang chạy chưa có; null thì không hiện khung. */
    var pending by remember { mutableStateOf<String?>(null) }
    MainEffect(p, bells, running, runCopy, tick) {
        val i = running
        val c = runCopy
        pending = if (p != null && i != null && c != null) Courses.pendingEdit(ctx, i, p, c) else null
    }
    var countOpen by remember { mutableStateOf(false) }
    var lastDayOpen by remember { mutableStateOf(false) }
    var askApply by remember { mutableStateOf(false) }
    var dropDay by remember { mutableStateOf(false) }
    var daysOpen by rememberSaveable { mutableStateOf(false) }
    val undo = LocalUndo.current
    val groups = remember(p, bells) { p?.let { DayGroups.of(it, bells) }.orEmpty() }

    Scaffold(
        containerColor = pal.bg,
        topBar = {
            TopBar(p?.label ?: "", onBack = onBack) {
                Box {
                    IconBtn(Ico.More, tr("Tùy chọn chương trình", "Program options"), { menu = ++opens })
                    if (menu > 0 && p != null) key(menu) {
                        ProgramMenu(
                            p, p.id == defaultId,
                            onDismiss = { menu = 0 },
                            onDefaultChanged = { defaultId = it },
                            onDeleted = onBack,
                            onDuplicated = onOpenProgram,
                            onMergeSplit = if (p.dayCount > 1) ({ mergeSplitOpen = true }) else null,
                            onDayCount = { countOpen = true },
                        )
                    }
                }
            }
        },
        // Chương trình Khóa thiền luôn đi theo ngày: thêm ngày trước, rồi chạm từng ngày để thêm chuông.
    ) { pad ->
        if (p == null) return@Scaffold
        val isDefault = p.id == defaultId
        val head: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Mẫu 24.1: mẫu khóa nhiều ngày không cần dòng này (số ngày xem ở ⋮, nhãn nằm ở từng kiểu ngày).
                if (!p.isCourse || p.dayCount == 1) Row(verticalAlignment = Alignment.CenterVertically) {
                    Muted(
                        when {
                            p.dayCount > 1 && p.isCourse && p.numbered && p.firstNum != 0 ->
                                tr("%d ngày, từ %s đến %s", "%d days, %s to %s").format(p.dayCount, p.dayName(0), p.dayName(p.dayCount - 1))
                            isDefault && p.dayCount > 1 -> tr("%d ngày, lặp lại · Chế độ mặc định", "%d days, repeating · Default mode").format(p.dayCount)
                            else -> programSub(p, bells)
                        }, Modifier.weight(1f), size = 13,
                    )
                    KindBadges(p, isDefault, short = true, running = running?.live == true)
                }
                // Mẫu 24.1: Ngày cuối về chuông ngày thường (mục G).
                if (p.isCourse && p.dayCount > 1) SettingGroup(null, bg = pal.card) {
                    SettingRow(Ico.Flag, tr("Ngày cuối", "Last day"),
                        sub = vn.chuongthien.app.data.Presets.lastDayCut(p)?.let { tr("Từ %s về chuông ngày thường", "Everyday bells from %s").format(Courses.hhmm(it)) }
                            ?: tr("Cả ngày theo khóa", "Course bells all day"), onClick = { lastDayOpen = true })
                }
                running?.let { i -> pending?.let { m -> PendingEditCard(i, onSkip = { Courses.skipEdit(ctx, i.run.id, m); pending = null }) { askApply = true } } }
            }
        }
        val addDay = {
            val add = { scope.launch(UiMain) { ProgramOps.insertDay(ctx, p, Int.MAX_VALUE); tick++ }; Unit }
            gate.requireProgram(p, programReason(p), add)
        }
        if (p.dayCount == 1 && !p.isCourse) {
            // Chương trình một ngày: hiện thẳng chuông; nút Thêm ngày ở cuối để thành chương trình nhiều ngày (mockup M6).
            // Mockup C2, C2a (anh duyệt 16/12): luôn có hai nút Thêm chuông, Thêm ngày xếp dọc ở cuối; bỏ nút tròn +.
            DayBells(p, 0, header = head, pad = pad, onEdit = onEdit, onDuplicate = onDuplicate, onAdd = { onAdd(p.id, 0) },
                emptyButton = false,
                footer = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton("+ " + tr("Thêm chuông", "Add bell"), { onAdd(p.id, 0) }, Modifier.fillMaxWidth())
                        OutlineButton(tr("Thêm ngày", "Add day"), addDay, icon = Ico.Plus)
                    }
                })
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
                            if (p.isCourse) tr("Bước 1: thêm đủ các ngày của khóa. Ngày 0 là ngày nhập khóa; bấm ⋮ ở một ngày để chèn ngày trước hoặc sau. Bước 2: chạm vào từng ngày để thêm chuông.",
                                "Step 1: add all the days of the course. Day 0 is the arrival day; tap ⋮ on a day to insert one before or after. Step 2: tap each day to add its bells.")
                            else tr("Bước 1: thêm đủ các ngày. Bước 2: chạm vào từng ngày để thêm chuông.", "Step 1: add the days. Step 2: tap each day to add its bells."),
                            size = 13,
                        )
                        PrimaryButton(tr("Thêm ngày", "Add day"), addDay, Modifier.fillMaxWidth())
                    }
                }
            }
            // Bản 1.6: các ngày có chuông giống nhau gom thành một kiểu ngày, sửa một lần đổi mọi ngày cùng kiểu.
            if (bells.isNotEmpty()) {
                item(key = "groupsTitle") {
                    Column(Modifier.padding(start = 6.dp, top = 8.dp)) {
                        Text(tr("Kiểu ngày", "Day types"), color = pal.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Muted(tr("Sửa một lần, đổi mọi ngày cùng kiểu.", "Edit once to change every day of the same type."), size = 13)
                    }
                }
                items(groups, key = { "g" + it.first }) { g ->
                    Box {
                        SoftCard(
                            highlight = todayIdx in g.days,
                            onClick = { onOpenDay(g.first) },
                            onLongClick = { groupMenu = g.first to ++opens },
                        ) {
                            Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(DayGroups.fullTitle(p, g.days), color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                                        Muted((if (g.days.size > 1) tr("%d ngày · ", "%d days · ").format(g.days.size) else "") + dayLine(g.bells), size = 13)
                                    }
                                    if (p.isCourse && p.dayCount > 1 && p.startIndex in g.days) Badge(tr("Bắt đầu", "Start"))
                                    if (todayIdx in g.days) Badge(if (running != null) tr("Đang chạy", "Running") else tr("Hiện tại", "Current"), dark = true)
                                    IconBtn(
                                        Ico.More,
                                        tr("Tùy chọn của %s", "Options for %s").format(DayGroups.title(p, g.days)),
                                        { groupMenu = g.first to ++opens },
                                        tint = pal.ink2,
                                        size = 18.dp,
                                    )
                                }
                                if (g.bells.isNotEmpty()) DayStrip(g.bells.map { it.hour * 60 + it.minute }, Modifier.padding(end = 10.dp))
                            }
                        }
                        groupMenu?.takeIf { it.first == g.first }?.let { (_, n) ->
                            key(n) {
                                if (g.days.size > 1) {
                                    DropdownMenu(expanded = true, onDismissRequest = { groupMenu = null }, containerColor = pal.surface) {
                                        DropdownMenuItem(
                                            text = { Text(tr("Tách một ngày ra sửa riêng", "Split off one day to edit it alone")) },
                                            onClick = { groupMenu = null; splitGroup = g.days },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(tr("Gộp với ngày khác", "Merge with other days")) },
                                            onClick = { groupMenu = null; joinGroup = g.days },
                                        )
                                    }
                                } else {
                                    DayMenu(
                                        p, g.first, isToday = g.first == todayIdx,
                                        onDismiss = { groupMenu = null },
                                        onChanged = { tick++ },
                                        onMerge = if (p.dayCount > 1) ({ joinGroup = g.days }) else null,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item(key = "daysToggle") {
                StatusLine(tr("Từng ngày: đặt nhãn, chèn, sao chép, xóa", "Day by day: label, insert, copy, delete"), if (daysOpen) tr("Ẩn", "Hide") else tr("Hiện", "Show"),
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp)) { daysOpen = !daysOpen }
            }
            // Khối lưới 2 cột các ô thẻ ngày hẳn hoi (không dùng danh sách 1 dòng mảnh), viết đầy đủ "Ngày 0", "Ngày 1"...
            val rows = if (daysOpen) (0 until p.dayCount).chunked(2) else emptyList()
            items(rows, key = { it.first() }) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { d ->
                        Box(Modifier.weight(1f)) {
                            SoftCard(highlight = d == todayIdx, onClick = { onOpenDay(d) }, onLongClick = { dayMenu = d to ++opens }) {
                                Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                        Text(
                                            p.fullDayName(d),
                                            Modifier.weight(1f).padding(top = 4.dp),
                                            color = pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        )
                                        IconBtn(Ico.More, tr("Tùy chọn của ngày", "Day options"), { dayMenu = d to ++opens }, tint = pal.ink2, size = 17.dp)
                                    }
                                    Muted(dayLine(bells.filter { it.day == d }), Modifier.padding(end = 8.dp), size = 12)
                                    if ((p.isCourse && d == p.startIndex) || d == todayIdx) {
                                        Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (p.isCourse && d == p.startIndex) Badge(tr("Bắt đầu khóa", "Course start"), dark = d != todayIdx)
                                            if (d == todayIdx) Badge(if (running != null) tr("Đang chạy", "Running") else tr("Hiện tại", "Current"), dark = true)
                                        }
                                    }
                                }
                            }
                            dayMenu?.takeIf { it.first == d }?.let { (_, n) ->
                                key(n) {
                                    DayMenu(
                                        p, d, isToday = d == todayIdx,
                                        onDismiss = { dayMenu = null },
                                        onChanged = { tick++ },
                                        onMerge = if (p.dayCount > 1) ({ joinGroup = listOf(d) }) else null,
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    if (countOpen && p != null) AppSheet(tr("Thêm, bớt ngày", "Add or remove days"), { countOpen = false }) {
        Stepper(tr("%d ngày", "%d days").format(p.dayCount), { d ->
            if (d > 0) gate.requireProgram(p, programReason(p)) { scope.launch(UiMain) { ProgramOps.insertDay(ctx, p, Int.MAX_VALUE); tick++ } }
            else if (p.dayCount > 1) { countOpen = false; dropDay = true }
        }, tr("Bớt ngày cuối", "Remove the last day"), tr("Thêm ngày", "Add day"),
            sub = if (p.numbered) tr("%s đến %s", "%s to %s").format(p.dayName(0), p.dayName(p.dayCount - 1)) else null, prev = "−1", next = "+1")
        Muted(tr("Thêm hoặc bớt ở cuối. Muốn chèn vào giữa: bấm ⋮ của từng ngày.", "Adds or removes at the end. To insert in between, tap ⋮ on a day."), size = 13)
    }
    if (lastDayOpen && p != null) LastDaySheet(p, bells.filter { it.day == p.dayCount - 1 }, onDismiss = { lastDayOpen = false }) { min ->
        lastDayOpen = false
        gate.requireProgram(p, programReason(p)) {
            scope.launch(UiMain) {
                val snap = Undo.snapProgram(ctx, p)
                ProgramOps.setLastDayCut(ctx, p.id, min)
                undo?.offer(UndoState.Item(tr("Đã đổi ngày cuối", "Last day changed"), undo = { Undo.restoreProgramState(ctx, snap) }))
                tick++
            }
        }
    }
    if (dropDay && p != null) AppDialog(tr("Bớt %s?", "Remove %s?").format(p.dayName(p.dayCount - 1)), { dropDay = false }, confirm = tr("Bớt ngày", "Remove day"), danger = true, onConfirm = {
        dropDay = false
        gate.requireProgram(p, programReason(p)) {
            scope.launch(UiMain) {
                val snap = Undo.snapProgram(ctx, p)
                val name = p.dayName(p.dayCount - 1)
                ProgramOps.deleteDay(ctx, p, p.dayCount - 1)
                undo?.offer(UndoState.Item(tr("Đã xóa %s", "%s deleted").format(name), undo = { Undo.restoreProgramState(ctx, snap) }))
                tick++
            }
        }
    }) { Muted(tr("Các chuông của ngày này cũng bị xóa. Bấm Hoàn tác ngay sau đó để lấy lại.", "Its bells are deleted too. Tap Undo right after to get them back.")) }

    val i = running
    val rc = runCopy
    if (askApply && p != null && i != null && rc != null) {
        val days = Courses.applyRange(i, p, rc)
        AppDialog(tr("Áp dụng cho khóa đang chạy?", "Apply to the running course?"), { askApply = false },
            confirm = tr("Áp dụng", "Apply"), confirmEnabled = !days.isEmpty(), onConfirm = {
                askApply = false
                gate.require(Act.TODAY_BELLS, tr("Sửa chuông của khóa đang chạy cần mật khẩu.", "Changing the bells of the running course needs the password.")) {
                    scope.launch(UiMain) { Courses.applyToRunning(ctx, p.id); Scheduler.reschedule(ctx, Scheduler.Mode.EDITED) }
                }
            }) {
            Muted(
                if (days.isEmpty()) tr("Khóa đang ở ngày cuối nên không còn ngày nào để chép.", "The course is on its last day, so there is no day left to copy.")
                else tr("Đổi chuông từ ngày mai, %s đến %s. Hôm nay, %s, giữ nguyên.",
                    "Changes the bells from tomorrow, %s to %s. Today, %s, stays the same.")
                    .format(p.dayName(days.first), p.dayName(days.last), rc.dayName(days.first - 1)) +
                    (if (p.dayCount != rc.dayCount) tr(" Chương trình này có %d ngày, khóa đang chạy có %d ngày: chỉ chép những ngày có ở cả hai.",
                        " This program has %d days and the running course %d: only days in both are copied.").format(p.dayCount, rc.dayCount) else ""),
            )
        }
    }
    if (p != null) {
        splitGroup?.let { ds -> SplitDaySheet(p, ds, gate, onDismiss = { splitGroup = null }) }
        joinGroup?.let { ds -> JoinDaysSheet(p, bells, ds, gate, onDismiss = { joinGroup = null }) }
        if (mergeSplitOpen) MergeSplitSheet(p, bells, gate, onDismiss = { mergeSplitOpen = false })
    }
    GateDialog(gate)
}

/** Mục U (1.6b, mẫu 24.2): vừa sửa mẫu mà khóa đang chạy chưa có; nút Áp dụng rộng hết khung ở dưới, dấu X để bỏ qua. */
@Composable
private fun PendingEditCard(i: Courses.Info, onSkip: () -> Unit, onApply: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.5.dp, pal.primary, shape).padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(top = 6.dp)) {
                Text(tr("Bạn vừa sửa mẫu này", "You changed this template"), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Muted(if (i.live) tr("Khóa đang chạy vẫn dùng chuông cũ.", "The running course still uses the old bells.")
                    else tr("Khóa sắp bắt đầu vẫn dùng chuông cũ.", "The course about to start still uses the old bells."), size = 13)
            }
            IconBtn(Ico.X, tr("Bỏ qua", "Dismiss"), onSkip, size = 18.dp)
        }
        OutlineButton(if (i.live) tr("Áp dụng cho khóa đang chạy", "Apply to the running course") else tr("Áp dụng cho khóa sắp bắt đầu", "Apply to the upcoming course"), onApply)
    }
}

/** Mục G (1.6b, mẫu 16.9): ngày cuối của khóa từ mấy giờ chạy lại chuông ngày thường. [bells]: chuông ngày cuối của mẫu. */
@Composable
internal fun LastDaySheet(p: Program, bells: List<Bell>, onDismiss: () -> Unit, onSave: (Int?) -> Unit) {
    val cur = vn.chuongthien.app.data.Presets.lastDayCut(p)
    val day = p.dayName(p.dayCount - 1)
    var back by remember { mutableStateOf(cur != null) }
    var min by remember { mutableIntStateOf(cur ?: 480) }
    val last = bells.filter { it.enabled }.maxByOrNull { it.hour * 60 + it.minute }
    AppSheet(tr("Ngày cuối của khóa", "Last day of the course"), onDismiss, footer = {
        PrimaryButton(tr("Lưu", "Save"), { onSave(if (back) min else null) })
    }) {
        RadioCard(back, tr("Từ %s chạy lại ngày thường", "Everyday bells from %s").format(Courses.hhmm(min)),
            tr("Trưa, chiều, tối %s vẫn có chuông", "%s still has bells at noon and in the evening").format(day)) { back = true }
        RadioCard(!back, tr("Cả ngày theo khóa", "Course bells all day"),
            last?.let { tr("Sau chuông %s không còn chuông nào", "No bells after %s").format(it.hhmm()) }) { back = false }
        if (back) {
            Stepper(Courses.hhmm(min), { d -> min = (min + d * 15).coerceIn(15, 23 * 60 + 45) }, tr("Sớm hơn 15 phút", "15 minutes earlier"), tr("Muộn hơn 15 phút", "15 minutes later"))
            val lost = bells.filter { it.enabled && it.hour * 60 + it.minute >= min }
            if (lost.isNotEmpty()) Muted(tr("Chuông %s của khóa ở ngày này sẽ không kêu.", "The course's %s bells on this day will not ring.").format(lost.joinToString(", ") { it.hhmm() }), size = 13)
            Muted(tr("Nếu có khóa khác bắt đầu đúng ngày này thì chuông theo khóa đó.", "If another course starts on this day, its bells ring instead."), size = 13)
        }
    }
}

/** Một ngày của chương trình nhiều ngày. */
@Composable
fun ProgramDayScreen(
    programId: Long, day: Int, onBack: () -> Unit,
    onEdit: (Long) -> Unit, onAdd: (programId: Long, day: Int) -> Unit, onDuplicate: (Long) -> Unit,
    /** Bản 1.6: mở bảng sửa cho mọi ngày cùng kiểu; null thì chỉ sửa ngày này như cũ. */
    onTarget: ((EditTarget) -> Unit)? = null,
    /** Vừa tách ngày này ra riêng: mở luôn ngày đó. */
    onSplit: ((Int) -> Unit)? = null,
) {
    val ctx = LocalContext.current
    // Mục 6 (bản 1.3.1): thêm, xóa ngày, đổi ngày bắt đầu làm hai khóa trùng nhau thì không lưu, báo ở đây.
    ProgramOps.clashMsg.collectAsState(UiMain).value?.let { m -> InfoDialog(m) { ProgramOps.clashMsg.value = null } }
    val db = remember { AppDb.get(ctx) }
    val program by remember(programId) { db.programs().observe(programId) }.collectAsState(null, UiMain)
    var menu by remember { mutableIntStateOf(0) }
    val p = program
    val bells by remember(programId) { db.bells().observeProgram(programId) }.collectAsState(emptyList(), UiMain)
    val days = remember(p, bells, onTarget) { if (onTarget == null || p == null) listOf(day) else DayGroups.groupOf(p, bells, day)?.days ?: listOf(day) }
    val many = days.size > 1
    val open: (EditTarget) -> Unit = { onTarget!!(it.copy(programId = programId, day = day, days = days)) }
    var split by remember { mutableStateOf(false) }
    var joinOpen by remember { mutableStateOf(false) }
    var varLastSheet by remember { mutableStateOf<DayGroups.VariableLast?>(null) }
    val gate = rememberGate()
    Scaffold(
        containerColor = pal.bg,
        topBar = {
            TopBar(if (p != null) (if (many) DayGroups.title(p, days) else p.dayName(day)) + " · " + p.label else "", onBack = onBack) {
                Box {
                    IconBtn(Ico.More, tr("Tùy chọn của ngày", "Day options"), { menu++ })
                    if (menu > 0 && p != null) key(menu) {
                        if (many) DropdownMenu(expanded = true, onDismissRequest = { menu = 0 }, containerColor = pal.surface) {
                            DropdownMenuItem(text = { Text(tr("Tách một ngày ra sửa riêng", "Split off one day to edit it alone")) }, onClick = { menu = 0; split = true })
                            DropdownMenuItem(text = { Text(tr("Gộp với ngày khác", "Merge with other days")) }, onClick = { menu = 0; joinOpen = true })
                        } else DayMenu(
                            p, day, isToday = false,
                            onDismiss = { menu = 0 },
                            onDeleted = onBack,
                            onMerge = if (p.dayCount > 1) ({ joinOpen = true }) else null,
                        )
                    }
                }
            }
        },
        floatingActionButton = { AddFab(tr("Thêm chuông", "Add bell")) { if (many) open(EditTarget()) else onAdd(programId, day) } },
    ) { pad ->
        if (p == null) return@Scaffold
        if (day >= p.dayCount) { MainEffect(Unit) { onBack() }; return@Scaffold }
        DayBells(
            p, day,
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val label = if (p.numbered && !many) p.shownLabel(day) else ""
                    if (label.isNotEmpty()) Text(label, color = pal.gold, fontWeight = FontWeight.Medium)
                    if (many) Muted(tr("Sửa ở đây đổi cả %d ngày cùng kiểu.", "Changes here apply to all %d days of this type.").format(days.size), Modifier.padding(horizontal = 6.dp), size = 13)
                }
            },
            pad = pad,
            onEdit = { if (many) open(EditTarget(bellId = it)) else onEdit(it) },
            onDuplicate = { if (many) open(EditTarget(copyOf = it)) else onDuplicate(it) },
            onAdd = { if (many) open(EditTarget()) else onAdd(programId, day) },
            days = days,
            allBells = bells,
            onOpenVariableLast = { varLastSheet = it },
        )
    }
    if (p != null) {
        varLastSheet?.let { v ->
            VariableLastBellSheet(p, v, onDismiss = { varLastSheet = null }) { bellId -> onEdit(bellId) }
        }
        if (split) SplitDaySheet(p, days, gate, onDismiss = { split = false }) { d -> onSplit?.invoke(d) }
        if (joinOpen) JoinDaysSheet(p, bells, days, gate, onDismiss = { joinOpen = false })
    }
    GateDialog(gate)
}

/**
 * Tùy chọn của một ngày (nút ⋮ hoặc giữ lâu ngày đó), mockup M6/M6a: menu nhỏ ngay tại ngày đó.
 * Đánh số tự động: Thêm nhãn (đã có nhãn thì Đổi nhãn, Xóa nhãn); tự đặt tên: Đổi tên ngày.
 * "Hôm nay là ngày này" chỉ có khi chương trình đang là Chế độ mặc định (Q15).
 * Mỗi lần mở là một phiên mới (gọi trong key()).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayMenu(
    p: Program, day: Int, isToday: Boolean, onDismiss: () -> Unit,
    onDeleted: () -> Unit = {}, onChanged: () -> Unit = {},
    onMerge: (() -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val gate = rememberGate()
    var open by remember { mutableStateOf(true) }
    val reason = programReason(p)
    fun guarded(action: () -> Unit) = gate.requireProgram(p, reason, action)
    fun act(op: suspend () -> Unit) { open = false; guarded { scope.launch(UiMain) { op(); onChanged(); onDismiss() } } }
    var rename by remember { mutableStateOf(false) }
    var copy by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    val undo = LocalUndo.current
    val isDefault = !p.isCourse && Prefs(ctx).defaultProgramId == p.id
    val name = p.dayName(day)
    val label = p.label(day)
    val shownLabel = p.shownLabel(day)
    val items = buildList {
        if (onMerge != null) add(MenuItem(Ico.Copy, tr("Gộp với ngày khác", "Merge with other days")) { open = false; onDismiss(); onMerge() })
        if (p.isCourse && day != p.startIndex) add(MenuItem(Ico.Flag, tr("Đặt làm ngày bắt đầu khóa", "Set as course start day")) { act { ProgramOps.setStart(ctx, p, day) } })
        if (!p.numbered) add(MenuItem(Ico.Edit, tr("Đổi tên ngày", "Rename day")) { open = false; guarded { rename = true } })
        else if (label.isEmpty()) add(MenuItem(Ico.Edit, tr("Thêm nhãn", "Add label")) { open = false; guarded { rename = true } })
        else {
            add(MenuItem(Ico.Edit, tr("Đổi nhãn", "Change label")) { open = false; guarded { rename = true } })
            add(MenuItem(Ico.X, tr("Xóa nhãn", "Remove label")) { act { ProgramOps.renameDay(ctx, p, day, "") } })
        }
        if (isDefault && !isToday) add(MenuItem(Ico.Flag, tr("Đặt làm ngày hiện tại", "Set as current day")) {
            open = false; gate.require(Act.DEFAULT_MODE, defaultReason()) { scope.launch(UiMain) { ProgramOps.runToday(ctx, p, day); onChanged(); onDismiss() } }
        })
        add(MenuItem(Ico.Plus, tr("Chèn ngày trước", "Insert day before")) { act { ProgramOps.insertDay(ctx, p, day) } })
        add(MenuItem(Ico.Plus, tr("Chèn ngày sau", "Insert day after")) { act { ProgramOps.insertDay(ctx, p, day + 1) } })
        if (p.dayCount > 1) add(MenuItem(Ico.Copy, tr("Sao chép chuông sang…", "Copy bells to…")) { open = false; copy = true })
        if (p.dayCount > 1) add(MenuItem(Ico.Trash, tr("Xóa ngày", "Delete day"), danger = true) { open = false; guarded { askDelete = true } })
    }
    // Hộp thoại còn mở thì giữ phiên; đóng menu mà không chọn gì thì xong phiên.
    DropdownMenu(expanded = open, onDismissRequest = { open = false; onDismiss() }, containerColor = pal.surface) {
        items.forEach { m -> DropdownMenuItem(text = { Text(m.title, color = if (m.danger) pal.danger else pal.ink) }, onClick = m.onClick) }
    }

    if (rename) {
        val title = when {
            !p.numbered -> tr("Đổi tên ngày", "Rename day")
            label.isEmpty() -> tr("Thêm nhãn", "Add label")
            else -> tr("Đổi nhãn", "Change label")
        }
        val hint = if (p.numbered) tr("Ví dụ: Vipassana", "e.g. Vipassana") else tr("Ví dụ: Sáng sớm", "e.g. Early morning")
        TextDialog(title, hint, shownLabel, allowEmpty = true, onDismiss = { rename = false; onDismiss() }) {
            rename = false; scope.launch(UiMain) { ProgramOps.renameDay(ctx, p, day, it); onChanged(); onDismiss() }
        }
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
            onConfirm = {
                askDelete = false
                scope.launch(UiMain) {
                    // Rà soát thu5, C4: xóa ngày cũng có Hoàn tác như xóa chuông, chương trình.
                    val snap = Undo.snapProgram(ctx, p)
                    ProgramOps.deleteDay(ctx, p, day)
                    undo?.offer(UndoState.Item(tr("Đã xóa %s", "%s deleted").format(name), undo = { Undo.restoreProgramState(ctx, snap) }))
                    onChanged(); onDismiss(); onDeleted()
                }
            }) {
            Muted(tr("Các chuông của ngày này sẽ bị xóa; các ngày sau được đánh số lại.", "Bells of this day are deleted; later days are renumbered."))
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

/** Bản 1.6: công tắc Bảo vệ bằng mật khẩu chỉ còn tác dụng ở máy đang khóa bằng mật khẩu cũ (đã đặt PIN thì mọi việc sửa đều hỏi PIN). */
private fun oldPassword(ctx: Context) = Prefs(ctx).askPassword && !vn.chuongthien.app.data.Pin.isSet(ctx)

/** Lý do hỏi mật khẩu khi sửa chương trình [p] đang bật Bảo vệ bằng mật khẩu. */
private fun programReason(@Suppress("UNUSED_PARAMETER") p: Program?) =
    tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa.", "This program is password protected. Enter the password to edit it.")

private fun defaultReason() = tr("Đổi Chế độ mặc định cần mật khẩu.", "Changing the default mode needs the password.")

/**
 * Bản 1.6b (mục B, Mẫu 19.3): màn "Tạo mẫu khóa" gọn còn 3 mục: Tên, Số ngày (1–60) và công tắc Dùng cho khóa thiền.
 * Các tùy chọn ít dùng (Đánh số, Hiện thanh thời gian…) nằm trong menu ⋮ của mẫu. Tạo không hỏi mật khẩu (Q6).
 */
@Composable
fun CreateProgramScreen(onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var daysText by remember { mutableStateOf("1") }
    var isCourse by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val dayCount = daysText.trim().toIntOrNull()?.takeIf { it in 1..60 } ?: 0
    val daysHint = when {
        dayCount == 0 -> tr("Gõ từ 1 đến 60", "Enter 1 to 60")
        isCourse && dayCount == 1 -> tr("Chỉ có Ngày 0", "Day 0 only")
        isCourse -> tr("Ngày 0 đến Ngày %d", "Day 0 to Day %d").format(dayCount - 1)
        dayCount == 1 -> tr("Lặp lại mỗi ngày", "Repeats every day")
        else -> tr("Ngày 1 đến Ngày %d", "Day 1 to Day %d").format(dayCount)
    }

    fun create() {
        if (name.isBlank()) { nameError = true; return }
        if (dayCount !in 1..60 || busy) return
        busy = true
        scope.launch(UiMain) {
            onCreated(ProgramOps.create(ctx, name.trim(), isCourse, numbered = true, protect = isCourse, showSeek = false, dayCount = dayCount))
        }
    }

    SheetPage(tr("Tạo mẫu khóa", "New template"), onBack, footer = { PrimaryButton(tr("Tạo", "Create"), { create() }, enabled = !busy && dayCount in 1..60) }) {
        Text(tr("Tên chương trình", "Program name"), Modifier.padding(start = 2.dp, top = 4.dp), color = pal.ink2, fontSize = 12.5.sp)
        OutlinedTextField(
            value = name, onValueChange = { name = it; nameError = false },
            placeholder = { Text(tr("Ví dụ: Khóa 20 ngày", "e.g. 20-day course")) }, shape = RoundedCornerShape(12.dp),
            isError = nameError, supportingText = { if (nameError) Text(tr("Cần nhập tên chương trình", "Enter a name")) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Text(tr("Số ngày", "Number of days"), Modifier.padding(start = 2.dp, top = 4.dp), color = pal.ink2, fontSize = 12.5.sp)
        OutlinedTextField(
            value = daysText,
            onValueChange = { v -> daysText = v.filter { it.isDigit() }.take(2) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = dayCount == 0,
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(daysHint, Modifier.padding(start = 2.dp, top = 2.dp, bottom = 4.dp), color = if (dayCount == 0) pal.danger else pal.ink2, fontSize = 12.sp)
        SwitchLine(tr("Dùng cho khóa thiền", "Use for courses"), help = courseHelp(), guide = 3, checked = isCourse) { isCourse = it }
    }
}

/* Lời nút ? của 4 công tắc (bản 1.2, Bước 6; anh duyệt 15/12, xuống dòng và gạch đầu dòng cho dễ đọc). */
fun courseHelp() = tr(
    "Bật khi chương trình là lịch của một khóa thiền.\n- Chỉ chạy khi được xếp vào Lịch khóa thiền, hoặc khi bấm Bắt đầu khóa thiền trên màn hình \"Hôm nay\".\n- Không đặt làm Chế độ mặc định được.\n- Hết khóa, từ sáng hôm sau app tự về Chế độ mặc định.",
    "Turn on when the program is the timetable of a course.\n- It runs only when put in the course schedule, or when you tap Start a course now on the \"Today\" screen.\n- It cannot be the default mode.\n- After the course, the app returns to the default mode the next morning.",
)

fun numberedHelp() = tr(
    "Bật: các ngày tự có tên Ngày 1, Ngày 2… (khóa thiền bắt đầu từ Ngày 0, là ngày nhập khóa).\n- Muốn ghi thêm: ⋮ › Thêm nhãn, ví dụ \"Ngày 2 · Vipassana\".\nTắt: tự đặt tên từng ngày (⋮ › Đổi tên ngày).\nĐổi qua lại không mất tên đã đặt.",
    "On: days are named Day 1, Day 2… (a course starts at Day 0, the arrival day).\n- To add a note: ⋮ › Add label, e.g. \"Day 2 · Vipassana\".\nOff: name each day yourself (⋮ › Rename day).\nSwitching back and forth keeps the names you typed.",
)

fun protectHelp() = tr(
    "Bật thì mọi thay đổi chương trình này phải nhập mật khẩu:\n- Đổi tên.\n- Thêm, sửa, xóa chuông.\n- Thêm, sửa, xóa ngày.\nKhóa thiền tự bật sẵn, tắt được.",
    "When on, every change to this program needs the password:\n- Renaming.\n- Adding, editing or deleting bells.\n- Adding, editing or deleting days.\nCourses have it on by default; you can turn it off.",
)

fun seekHelp() = tr(
    "Bật: khi chuông của chương trình này kêu, màn hình chuông có thanh thời gian.\n- Kéo để tua tới hoặc lùi, như nghe nhạc.\n- Phù hợp với buổi thiền chung có bài tụng dài.\nTắt: màn hình chuông chỉ hiện số đếm ngược.",
    "On: when this program's bells ring, the ringing screen has a time bar.\n- Drag it to skip forward or back, like a music player.\n- Good for group sittings with long chanting.\nOff: the ringing screen shows only a countdown.",
)

/** Lời nút ? cạnh tiêu đề màn Chương trình chuông (bản 1.2, Bước 3). */
fun programsHelp() = tr(
    "Chương trình chuông là bộ giờ chuông theo từng ngày.\n- Chế độ mặc định: chương trình kêu mỗi ngày khi không có khóa thiền.\n- Khóa thiền: khi xếp lịch hoặc bắt đầu khóa, chỉ chọn được chương trình bật Dùng cho khóa thiền.\nChạm một chương trình để xem và sửa.",
    "A bell program is a set of bell times for each day.\n- Default mode: the program that rings every day when no course runs.\n- Courses: when scheduling or starting a course, only programs with Use for courses turned on can be chosen.\nTap a program to view and edit it.",
)
