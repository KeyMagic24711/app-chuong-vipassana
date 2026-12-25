package vn.chuongthien.app.ui

import androidx.activity.compose.BackHandler
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.BellScope
import vn.chuongthien.app.Hours
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.data.Overlap
import vn.chuongthien.app.data.PlayPos
import vn.chuongthien.app.data.PlayPosRow
import java.time.LocalDate

/**
 * Gõ giờ chuông bằng bàn phím số của máy: chỉ giữ chữ số (tối đa 4), dấu hai chấm tự chèn khi hiện.
 * "5" là 05:00, "530" là 05:30, "0530" là 05:30, "1230" là 12:30.
 */
object TimeInput {
    fun digits(s: String): String = s.filter { it.isDigit() }.take(4)

    fun parse(s: String): Pair<Int, Int>? {
        val d = digits(s)
        val (h, m) = when (d.length) {
            1, 2 -> d.toInt() to 0
            3 -> d.substring(0, 1).toInt() to d.substring(1).toInt()
            4 -> d.substring(0, 2).toInt() to d.substring(2).toInt()
            else -> return null
        }
        return if (h in 0..23 && m in 0..59) h to m else null
    }

    fun of(hour: Int, minute: Int) = "%02d%02d".format(hour, minute)

    /** Chữ trong ô giờ theo kiểu giờ đang chọn (mục BB): 14:30 là "1430", hoặc "230" cạnh nút PM. */
    fun field(hour: Int, minute: Int) = if (vn.chuongthien.app.Hours.h12) "%d%02d".format((hour + 11) % 12 + 1, minute) else of(hour, minute)

    /** Đọc ô giờ. Kiểu 12 giờ: 1–12 theo buổi của [near] (giờ đang có); gõ 0 hay 13–23 thì hiểu là 24 giờ. */
    fun read(s: String, near: Int): Pair<Int, Int>? {
        val (h, m) = parse(s) ?: return null
        return if (vn.chuongthien.app.Hours.h12 && h in 1..12) (h % 12 + if (near >= 12) 12 else 0) to m else h to m
    }

    /** "0530" hiện là "05:30", "530" là "5:30"; 1–2 chữ số hiện nguyên. */
    fun shown(s: String) = if (s.length < 3) s else s.substring(0, s.length - 2) + ":" + s.substring(s.length - 2)

    val colon = VisualTransformation { t ->
        val s = t.text
        if (s.length < 3) TransformedText(t, OffsetMapping.Identity)
        else {
            val at = s.length - 2
            TransformedText(
                AnnotatedString(shown(s)),
                object : OffsetMapping {
                    override fun originalToTransformed(offset: Int) = if (offset <= at) offset else offset + 1
                    override fun transformedToOriginal(offset: Int) = if (offset <= at) offset else offset - 1
                },
            )
        }
    }
}

/**
 * Ô giờ to trên thẻ giờ. Bấm vào: bàn phím số của máy hiện ra, cả giờ được bôi đen nên gõ là thay luôn.
 * Không gõ gì mà rời đi thì giữ giờ cũ; gõ sai thì báo đỏ và giữ giờ cũ.
 * [text]: chữ trong ô do nơi gọi giữ (hộp Tạm tắt đến đọc thẳng chữ đang hiện khi bấm Chọn mà chưa rời ô).
 * [autoFocus]: mở bàn phím số khi ô hiện ra (và mỗi lần [focusKey] đổi). [hint]: dòng nhắc khi đang gõ.
 * [boxed]: ô giờ nhỏ có khung (giờ phát trong Cài đặt mở rộng, mockup sửa màn Thêm chuông C, D, F, G);
 * khi đó dòng nhắc, báo lỗi không vẽ dưới ô mà ghi vào [message] để nơi gọi vẽ đủ bề ngang.
 */
@Composable
fun TimeField(
    hour: Int, minute: Int, onChange: (Int, Int) -> Unit, modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 60.sp, width: Dp = 220.dp,
    text: MutableState<TextFieldValue>? = null,
    autoFocus: Boolean = false, hint: String? = null, tag: String = "bell-time",
    boxed: Boolean = false, message: MutableState<TimeMsg?>? = null, focusKey: Any? = Unit,
    reject: ((Int, Int) -> String?)? = null,
) {
    val focus = LocalFocusManager.current
    val requester = remember { androidx.compose.ui.focus.FocusRequester() }
    if (autoFocus) MainEffect(focusKey) { runCatching { requester.requestFocus() } }
    val own = remember { mutableStateOf(TextFieldValue(TimeInput.field(hour, minute))) }
    var value by (text ?: own)
    var focused by remember { mutableStateOf(false) }
    var selectAll by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    MainEffect(hour, minute, vn.chuongthien.app.Hours.h12) { if (!focused) value = TextFieldValue(TimeInput.field(hour, minute)) }

    fun commit() {
        val typed = value.text
        val p = TimeInput.read(typed, hour)
        val refused = if (p != null && typed != TimeInput.field(hour, minute)) reject?.invoke(p.first, p.second) else null
        when {
            typed == TimeInput.field(hour, minute) -> error = null
            // [reject]: nơi gọi không nhận giờ này (vd dời cả bộ chuông qua 0 giờ đêm): báo đỏ, giữ giờ cũ.
            refused != null -> {
                error = refused
                value = TextFieldValue(TimeInput.field(hour, minute))
                return
            }
            p != null -> { error = null; onChange(p.first, p.second) }
            typed.isNotEmpty() -> error = tr("Giờ %s không hợp lệ, vẫn giữ %s.", "Time %s is not valid; kept %s.")
                .format(TimeInput.shown(typed), vn.chuongthien.app.Hours.hm(hour, minute))
        }
        val (h, m) = p ?: (hour to minute)
        value = TextFieldValue(TimeInput.field(h, m))
    }

    val bad = value.text.isNotEmpty() && TimeInput.parse(value.text) == null
    val gold = pal.gold
    val danger = pal.danger
    val line = pal.line2
    val surface = pal.surface
    val boxShape = RoundedCornerShape(14.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BasicTextField(
            value = value,
            onValueChange = { v ->
                val d = TimeInput.digits(v.text)
                value = if (selectAll && d == value.text) { selectAll = false; value.copy(selection = TextRange(0, d.length)) }
                else { if (d != value.text) selectAll = false; TextFieldValue(d, TextRange(minOf(v.selection.end, d.length))) }
            },
            singleLine = true,
            visualTransformation = TimeInput.colon,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            textStyle = TextStyle(
                fontSize = fontSize, fontWeight = if (boxed) FontWeight.Bold else FontWeight.Normal,
                color = if (boxed && (bad || error != null)) danger else if (boxed) pal.ink else pal.title,
                textAlign = TextAlign.Center, letterSpacing = if (boxed) 0.sp else 1.sp, fontFeatureSettings = "tnum",
            ),
            cursorBrush = SolidColor(gold),
            decorationBox = { inner ->
                if (boxed) Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) { inner() } else inner()
            },
            modifier = Modifier.width(width).testTag(tag)
                .then(
                    if (boxed) Modifier.heightIn(min = 46.dp).clip(boxShape).background(surface)
                        .border(if (focused || bad || error != null) 2.dp else 1.dp, if (bad || error != null) danger else if (focused) gold else line, boxShape)
                    else Modifier,
                )
                .focusRequester(requester)
                .onFocusChanged { f ->
                    if (f.isFocused && !focused) {
                        selectAll = true
                        value = value.copy(selection = TextRange(0, value.text.length))
                    } else if (!f.isFocused && focused) commit()
                    focused = f.isFocused
                }
                .drawBehind { if (focused && !boxed) drawLine(gold, Offset(0f, size.height), Offset(size.width, size.height), 3.dp.toPx()) },
        )
        if (vn.chuongthien.app.Hours.h12) Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("AM", "PM").forEachIndexed { i, t ->
                val on = (hour >= 12) == (i == 1)
                Text(
                    t, Modifier.clip(CircleShape).background(if (on) pal.primary else pal.surface2)
                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                            // Giờ đang gõ dở thì nhận trước, rồi mới đổi buổi.
                            val (h, m) = TimeInput.read(value.text, hour) ?: (hour to minute)
                            val to = h % 12 + if (i == 1) 12 else 0
                            val no = reject?.invoke(to, m)
                            if (no != null) error = no else { error = null; focus.clearFocus(); onChange(to, m); value = TextFieldValue(TimeInput.field(to, m)) }
                        }.semantics { selected = on }.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = if (on) pal.onPrimary else pal.ink2, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
        // Ô nhỏ có khung: chữ đúng mockup D ("1930 hoặc 930"); ô giờ to giữ chữ cũ đã duyệt.
        val msg = if (bad && focused) (
            if (boxed) tr("Nhập giờ dạng 1930 hoặc 930 (09:30), giờ 00–23, phút 00–59.", "Enter the time like 1930 or 930 (09:30): hours 00–23, minutes 00–59.")
            else tr("Nhập giờ dạng 0530 hoặc 530 (05:30), giờ 00–23, phút 00–59.", "Enter the time like 0530 or 530 (05:30): hours 00–23, minutes 00–59.")
        ) else error
        val out = msg?.let { TimeMsg(it, true) } ?: if (focused) TimeMsg(hint ?: tr("Nhập giờ rồi bấm Xong", "Enter the time, then tap Done"), false) else null
        if (message != null) MainEffect(out) { message.value = out }
        else if (out != null) {
            if (out.error) Text(out.text, Modifier.padding(top = 4.dp), color = pal.danger, fontSize = 13.sp, textAlign = TextAlign.Center)
            else Muted(out.text, size = 12)
        }
    }
}

/** Dòng dưới ô giờ: nhắc cách gõ, hoặc báo lỗi (chữ đỏ). */
data class TimeMsg(val text: String, val error: Boolean)

/** Dòng nhắc / báo lỗi của ô giờ nhỏ, vẽ đủ bề ngang dưới hàng giờ phát. */
@Composable
internal fun TimeMsgLine(m: TimeMsg?) {
    if (m == null) return
    Text(m.text, Modifier.fillMaxWidth(), color = if (m.error) pal.danger else pal.ink2, fontSize = 12.5.sp, textAlign = TextAlign.Center)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBellScreen(target: EditTarget, onDone: () -> Unit, onDuplicate: (Long) -> Unit, onOpenTemplate: (Long) -> Unit = {}) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val focus = LocalFocusManager.current
    val ringtones by db.ringtones().observeAll().collectAsState(emptyList(), UiMain)
    val ringing by RingService.state.collectAsState(UiMain)
    val saver = rememberBellSaver()
    val cs = rememberCoroutineScope()
    val undo = LocalUndo.current
    val date = target.date?.let { LocalDate.ofEpochDay(it) }

    var loaded by remember(target) { mutableStateOf(false) }
    var hour by remember(target) { mutableIntStateOf(4) }
    var minute by remember(target) { mutableIntStateOf(0) }
    var name by remember(target) { mutableStateOf("") }
    var ringtoneId by remember(target) { mutableLongStateOf(0L) }
    var enabled by remember(target) { mutableStateOf(true) }
    var original by remember(target) { mutableStateOf<Bell?>(null) }
    var programId by remember(target) { mutableLongStateOf(target.programId) }
    var day by remember(target) { mutableIntStateOf(target.day) }
    var ext by remember(target) { mutableStateOf<Ext?>(null) }
    // Bản 1.6b (mục AM): hôm nay chuông này đã kêu. [base] là chuông của ngày kế tiếp, bảng sửa mở với giờ của nó.
    var where by remember(target) { mutableStateOf<BellScope.Where?>(null) }
    var base by remember(target) { mutableStateOf<Bell?>(null) }
    var noMore by remember(target) { mutableStateOf<Bell?>(null) }

    MainEffect(target) {
        // Mục 7: vị trí phát "Đổi theo ngày" đọc từ bảng riêng; bản sao chuông bắt đầu từ bài 1.
        val mine = if (target.bellId > 0) db.bells().get(target.bellId)?.let { PlayPos.withPos(db, it) } else null
        val w = if (mine != null && date != null) BellScope.where(ctx, mine, date) else null
        if (mine != null && w?.past == true) {
            val next = BellScope.nextOf(ctx, mine, w)?.let { PlayPos.withPos(db, it) }
            if (next != null) { where = w; base = next }
            else if (w.course) { original = mine; noMore = mine; return@MainEffect }
        }
        val src = when {
            target.bellId > 0 -> base ?: mine
            target.copyOf > 0 -> db.bells().get(target.copyOf)?.let { it.copy(parts = PlayPos.strip(it.parts), originId = null) }
            else -> null
        }
        if (src != null) {
            var h = src.hour
            var m = src.minute
            if (target.copyOf > 0) {
                val t = (h * 60 + m + 30) % (24 * 60)
                h = t / 60; m = t % 60
            }
            // Tên tự đặt "Chuông 05:30" (để trống lúc lưu) thì ô Tên để trống, tên đi theo giờ mới (rà soát thu5, C2).
            hour = h; minute = m; name = if (isAutoBellName(src.name)) "" else src.editName; ringtoneId = src.ringtoneId; enabled = src.enabled
            programId = src.programId; day = src.day
            ext = Ext.parse(src.parts)
            if (target.bellId > 0) original = mine
        } else {
            ringtoneId = db.ringtones().all().firstOrNull()?.id ?: 0L
            // Chuông mới: gợi ý 30 phút sau chuông cuối của ngày (ngày trống thì 04:00), để không trùng giờ có sẵn.
            val taken = db.bells().day(target.programId, target.day).map { it.hour * 60 + it.minute }.toSet()
            var t = taken.maxOrNull()?.let { (it + 30).coerceAtMost(23 * 60 + 59) } ?: (4 * 60)
            while (t in taken && t < 23 * 60 + 59) t++
            hour = t / 60; minute = t % 60
        }
        loaded = true
    }

    var askDelete by remember { mutableStateOf(false) }
    var delOnly by remember { mutableStateOf<ScopeAsk.Option?>(null) }
    var extOpen by remember(target) { mutableStateOf(false) }
    // Bản 1.6 (Mẫu 12.3): sửa bằng một hay hai bài. Chuông cũ có 3 phần trở lên vẫn sửa bằng khung Cài đặt mở rộng như trước.
    var legacy by remember(target) { mutableStateOf(false) }
    MainEffect(loaded) { if (loaded) { legacy = !ext.isExtraSong(); if (ext != null) extOpen = true } }

    DisposableEffect(Unit) {
        onDispose { if (RingService.state.value?.preview == true) RingService.stop(ctx) }
    }
    var planText by remember { mutableStateOf("") }
    var groupSit by remember { mutableStateOf(false) }
    var courseDay by remember(programId, day) { mutableStateOf<Int?>(null) }
    var ask by remember { mutableStateOf<ScopeAsk?>(null) }
    var courseSrc by remember { mutableStateOf<Long?>(null) }
    var groupNote by remember { mutableStateOf<String?>(null) }
    MainEffect(programId, day) {
        val p = db.programs().get(programId)
        groupSit = p?.showSeek == true
        courseDay = if (target.days.size > 1) null else p?.num(day)
        groupNote = p?.takeIf { target.days.size > 1 }?.let { tr("Đổi cho %s của các khóa sau.", "Changes %s of later courses.").format(vn.chuongthien.app.data.DayGroups.title(it, target.days)) }
        planText = p?.let { if (it.dayCount > 1) it.dayName(day) + " · " + it.label else it.label }.orEmpty()
        courseSrc = p?.runOf?.takeIf { p.forDay == null }
    }

    val title = when {
        target.bellId > 0 -> tr("Sửa chuông", "Edit bell")
        target.copyOf > 0 -> tr("Tạo bản sao chuông", "Copy bell")
        else -> tr("Thêm chuông", "Add bell")
    }
    val durOf: (Long) -> Long = { id -> ringtones.firstOrNull { it.id == id }?.durationMs ?: 0L }
    val today = (date ?: LocalDate.now()).toEpochDay()
    val storedName = vn.chuongthien.app.data.Names.bellToVi(name.trim().ifEmpty { tr("Chuông", "Bell") })
    val draft = Bell(
        id = base?.id ?: original?.id ?: 0, hour = hour, minute = minute, name = storedName, ringtoneId = ringtoneId,
        enabled = enabled, programId = programId, day = day, parts = ext?.toJson(), originId = (base ?: original)?.originId,
    )
    val timeline = remember(draft, ringtones, courseDay) { Timeline.of(draft, ext, durOf, today, courseDay = courseDay) }
    val overlapAny = remember(draft, ringtones) { ext?.let { Timeline.of(draft, it, durOf, today, conservative = true).overlapPart } }
    val emptyPart = ext?.parts?.any { p -> p.items.isEmpty() || p.items.any { it.isEmpty() } } == true
    // Hai chuông cùng phút trong một ngày thì máy chỉ hẹn được một, nên không cho lưu trùng.
    val sameDayOrNull by remember(programId, day) { db.bells().observeDay(programId, day) }.collectAsState(null, UiMain)
    val sameDay = sameDayOrNull.orEmpty()
    var sameDayPos by remember { mutableStateOf<Map<Long, Map<Int, PlayPosRow>>>(emptyMap()) }
    // Mục 9 (bản 1.3.1): chuông ngày trước, ngày sau để kiểm chồng giờ qua 0:00. Mở từ Hôm nay: theo ngày lịch; không thì theo chương trình.
    var around by remember { mutableStateOf(Overlap.Around()) }
    /** Đã đọc xong chuông cùng ngày; bấm Lưu trước đó thì chờ, để không bỏ sót cảnh báo trùng giờ. */
    var aroundReady by remember { mutableStateOf(false) }
    MainEffect(sameDayOrNull) {
        if (sameDayOrNull == null) return@MainEffect
        sameDayPos = PlayPos.rows(db, sameDay)
        around = if (date != null && base == null) Overlap.around(ctx, date) else db.programs().get(programId)?.let { Overlap.around(db, it, day) } ?: Overlap.Around()
        aroundReady = true
    }
    val selfId = base?.id ?: original?.id ?: 0L
    val clash = sameDay.firstOrNull { it.id != selfId && it.hour == hour && it.minute == minute }
    val canSave = overlapAny == null && !emptyPart && clash == null

    // Rời màn khi còn thay đổi chưa lưu thì hỏi Lưu hay Hủy (mockup 45).
    val snapshot = listOf(hour, minute, name.trim(), ringtoneId, ext?.toJson()).toString()
    var initial by remember(target) { mutableStateOf<String?>(null) }
    MainEffect(loaded) { if (loaded) initial = snapshot }
    val dirty = initial != null && initial != snapshot
    // Bước 10 (mockup M11): app là màn hình chính, đang sửa dở mà bấm Home thì hỏi Ở lại / Không lưu / Lưu.
    // Rà soát thu5, A2 (mockup M8f): bấm Quay lại cũng hỏi đúng 3 nút đó; trước đây có nút "Hủy" mà thật ra là bỏ thay đổi.
    var homeGo by remember { mutableStateOf<(() -> Unit)?>(null) }
    var toToday by remember { mutableStateOf(false) }
    var afterSave by remember { mutableStateOf<(() -> Unit)?>(null) }
    val leave = { if (dirty) { focus.clearFocus(); toToday = false; homeGo = onDone } else onDone() }
    BackHandler(enabled = dirty) { leave() }
    if (dirty) DisposableEffect(Unit) {
        HomeMode.guard.value = { go -> focus.clearFocus(); toToday = true; homeGo = go }
        onDispose { HomeMode.guard.value = null }
    }

    /** Mẫu khóa: đổi cho mọi ngày cùng kiểu; null là một ngày. [text]: câu báo sau khi lưu. */
    fun wide(text: (Int) -> String): BellSaver.Wide? {
        if (target.days.size <= 1) return null
        return BellSaver.Wide(BellScope.DAY, target.days) { r, snap ->
            val skipped = if (r.skipped > 0) tr(". %d ngày đã có chuông khác ở giờ đó nên giữ nguyên", ". %d days already have a bell at that time and stay as they are").format(r.skipped) else ""
            undo?.offer(UndoState.Item(text(r.days) + skipped, undo = { vn.chuongthien.app.data.EditUndo.restore(ctx, snap) }))
        }
    }

    /** Mở từ Hôm nay (mục R, AM): bấm Lưu hay Xóa mới hỏi đổi cho ngày nào. null: không có gì để hỏi. */
    suspend fun scopeOf(new: Bell?, then: () -> Unit): ScopeAsk? {
        val d = date ?: return null
        val w = where ?: BellScope.where(ctx, original ?: new ?: return null, d, added = original == null) ?: return null
        return scopeAsk(ctx, saver, undo, w, original, base, new, d, then).takeIf { it.options.isNotEmpty() }
    }

    // Bấm Lưu: rời ô giờ trước để giờ đang gõ dở được nhận, rồi mới lưu ở lượt sau.
    var pendingSave by remember { mutableStateOf(false) }
    // Mục 7 bổ sung (mockup M6c): giờ phát thật đè lên chuông khác cùng ngày thì hỏi "Sửa giờ" / "Vẫn lưu"; không cấm lưu.
    var overlapAsk by remember { mutableStateOf<List<String>?>(null) }
    var overlapOk by remember { mutableStateOf(false) }
    // Mục 8 (bản 1.3.1, mockup M4): mở sửa từ Hôm nay trước 0:00, bấm Lưu sau 0:00 thì hỏi; Lưu là áp dụng cho hôm nay.
    var newDayAsk by remember { mutableStateOf<LocalDate?>(null) }
    var newDayOk by remember { mutableStateOf(false) }
    // A8: sang ngày mới mà ngày đó không có lịch nào chạy thì báo, giữ nguyên bảng đang sửa.
    var noDay by remember { mutableStateOf(false) }
    if (noDay) InfoDialog(tr("Hôm nay không có lịch chuông nào đang chạy nên chưa lưu được. Đặt Chế độ mặc định hoặc xếp khóa trước.",
        "No bell schedule is running today, so this was not saved. Set a default mode or schedule a course first.")) { noDay = false }
    MainEffect(pendingSave, hour, minute, aroundReady, ringtones.isEmpty()) {
        if (pendingSave && aroundReady && ringtones.isNotEmpty()) {
            pendingSave = false
            // Chạy riêng: pendingSave vừa đổi thì hiệu ứng này chạy lại và ngắt việc đang chờ dữ liệu.
            cs.launch(UiMain) {
            val first = ext?.parts?.firstOrNull()?.items?.firstOrNull()?.firstOrNull()
            val toSave = draft.copy(ringtoneId = first ?: ringtoneId)
            val nowDay = LocalDate.now()
            if (date != null && nowDay != date) {
                if (!newDayOk) { newDayAsk = nowDay; return@launch }
                newDayOk = false
                val then = afterSave ?: onDone
                afterSave = null
                val (o, n) = TodayRetarget.of(ctx, original, toSave, nowDay) ?: run { noDay = true; return@launch }
                saver.launch(o, n, nowDay, then)
                return@launch
            }
            val lines = if (overlapOk) emptyList() else Overlap.forDraft(toSave, sameDay.map { PlayPos.apply(it, sameDayPos) }, durOf, today, conservative = date == null || base != null, around = around)
            if (lines.isNotEmpty()) {
                overlapAsk = lines
            } else {
                overlapOk = false
                val then = afterSave ?: onDone
                afterSave = null
                // Chuông đã kêu: ghi vào các ngày sau, còn dòng đang sửa vẫn là chuông của hôm nay.
                val put = original?.takeIf { base != null }?.let { o -> toSave.copy(programId = o.programId, day = o.day) } ?: toSave
                val a = if (original != null && !dirty) null else scopeOf(put, then)
                if (a != null) { if (a.must) ask = a else a.options.first().go() }
                else if (base != null) then()
                else saver.launch(original, toSave, date, then, wide = wide { n -> tr("Đã lưu %s %s, %d ngày", "Saved %s %s, %d days").format(toSave.hhmm(), toSave.shownName, n) })
            }
            }
        }
    }

    noMore?.let { b ->
        NoMoreDaysSheet(b, courseSrc?.let { id -> { onOpenTemplate(id) } }, onDone)
        MainEffect(b) { courseSrc = db.programs().get(b.programId)?.runOf }
        return
    }

    // B11: "Tải thêm" mở màn Nhạc chuông đè lên, quay lại thì phần đang sửa còn nguyên.
    var sounds by remember(target) { mutableStateOf(false) }
    /** Đang mở danh sách mỗi ngày một bài của bài thứ mấy; -1 là đang ở bảng Sửa chuông. */
    var listAt by remember(target) { mutableIntStateOf(-1) }
    var moreOpen by remember(target) { mutableStateOf(false) }
    var tools by remember { mutableStateOf(false) }
    val del = { cs.launch(UiMain) { val a = scopeOf(null, onDone); if (a?.must == true) ask = a else { delOnly = a?.options?.first(); askDelete = true } }; Unit }
    CompositionLocalProvider(LocalOpenSounds provides { focus.clearFocus(); sounds = true }) {
    if (sounds) {
        BackHandler { sounds = false }
        CompositionLocalProvider(LocalAddSlot provides null) { Box(Modifier.fillMaxSize().background(pal.bg)) { RingtonesScreen(onBack = { sounds = false }) } }
    } else if (listAt >= 0) DaySongs(ext?.parts?.getOrNull(listAt) ?: Part(listOf(listOf(ringtoneId)), rotate = true), ringtones, durOf, today, courseDay, onClose = { listAt = -1 }, onChange = { q ->
        val e = ext
        ext = if (e != null && e.parts.size == 2) e.copy(parts = e.parts.mapIndexed { i, o -> if (i == listAt) q else o }) else oneSong(q)
        if (listAt == 0) q.items.firstOrNull()?.firstOrNull()?.let { ringtoneId = it }
    }) else SheetPage(title, onClose = { leave() }, tools = {
        if (loaded && original != null) Box {
            IconBtn(Ico.More, tr("Tùy chọn chuông", "Bell options"), { focus.clearFocus(); tools = true }, tint = pal.title)
            DropdownMenu(tools, { tools = false }, containerColor = pal.surface) {
                DropdownMenuItem(text = { Text(tr("Tạo bản sao", "Copy")) }, leadingIcon = { Icon(Ico.Copy, null, Modifier.size(19.dp)) }, onClick = { tools = false; onDuplicate(target.bellId) })
                DropdownMenuItem(text = { Text(tr("Xóa chuông", "Delete bell"), color = pal.danger) }, leadingIcon = { Icon(Ico.Trash, null, Modifier.size(19.dp), tint = pal.danger) }, onClick = { tools = false; del() })
            }
        }
    }, footer = {
        if (loaded) {
            if (groupNote != null) Muted(groupNote!!, Modifier.padding(horizontal = 6.dp), size = 13)
            else if (where?.past == true) Muted(tr("Hôm nay chuông này đã kêu rồi, chỉ đổi từ ngày mai.", "This bell has already rung today; the change starts tomorrow."), Modifier.padding(horizontal = 6.dp), size = 13)
            else if (planText.isNotEmpty()) Muted(tr("Đổi cho: ", "Changes: ") + planText, Modifier.padding(horizontal = 6.dp), size = 13)
            PrimaryButton(tr("Lưu", "Save"), { if (canSave) { focus.clearFocus(); pendingSave = true } }, enabled = canSave)
        }
    }) {
            if (!loaded) { Spacer(Modifier.height(200.dp)); return@SheetPage }
            val two = !legacy && (ext?.parts?.size ?: 0) == 2
            val previewing = ringing?.preview == true
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                // Góp ý anh khi soát thu7 (cách A): ô to luôn là lúc nhạc bắt đầu kêu. Phát lúc: bằng giờ chuông;
                // Kết thúc lúc: sớm hơn giờ chuông đúng bằng độ dài bài. Gõ ô to thì dời cả bộ chuông (Timeline.shift).
                val startMin = (timeline.startMs / 60_000).toInt().coerceIn(0, 24 * 60 - 1)
                val shiftTo = { h: Int, m: Int -> Timeline.shift(draft, ext, durOf, today, h * 60 + m - startMin) }
                val box = RoundedCornerShape(26.dp)
                Column(
                    Modifier.fillMaxWidth().clip(box).background(pal.surface).border(1.dp, pal.edge, box).padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(tr("Bắt đầu phát lúc", "Starts playing at"), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.bg).border(1.dp, pal.edge, RoundedCornerShape(20.dp)).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                        TimeField(
                            startMin / 60, startMin % 60,
                            { h, m -> shiftTo(h, m)?.let { r -> hour = r.hour; minute = r.minute; ext = r.ext } },
                            fontSize = 48.sp, width = 216.dp,
                            reject = { h, m ->
                                if (shiftTo(h, m) == null) tr("Dời đến %s thì chuông kéo sang ngày hôm sau. Chọn giờ khác.", "Moving to %s takes the bell past midnight. Choose another time.").format(Hours.hm(h, m))
                                else null
                            },
                        )
                    }
                    if (if (legacy) extOpen else two) Text(
                        if (legacy) tr("Nhập giờ mới để dời tất cả các phần", "Enter a new time to move all parts") else tr("Đổi giờ này thì cả hai bài dời theo", "Changing this moves both sounds"),
                        Modifier.testTag("shift-note"), color = pal.ink2, fontSize = 13.sp, textAlign = TextAlign.Center,
                    )
                }
            }
            clash?.let { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Ngày này đã có chuông %s %s. Đổi giờ khác để hai chuông không trùng phút.", "This day already has a bell at %s %s. Pick another time so two bells are not on the same minute.")
                        .format(c.hhmm(), c.shownName), Modifier.weight(1f).padding(start = 6.dp), color = pal.danger, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    // Phút trống gần nhất phía sau.
                    val busy = sameDay.filter { it.id != selfId }.map { it.hour * 60 + it.minute }.toSet()
                    val free = (hour * 60 + minute + 1 until 24 * 60).firstOrNull { it !in busy }
                    if (free != null) TextButton(onClick = {
                        Timeline.shift(draft, ext, durOf, today, free - hour * 60 - minute)?.let { r -> hour = r.hour; minute = r.minute; ext = r.ext }
                    }) { Text(tr("Dùng %s", "Use %s").format(Hours.hm(free)), color = pal.primary, fontWeight = FontWeight.Bold) }
                }
            }
            val preview = {
                    if (previewing) RingService.stop(ctx)
                    else RingService.previewWithScreen(
                        ctx, timeline.segs.map { it.ringtoneId }.ifEmpty { listOf(ringtoneId) }, draft.name,
                        // Giờ hiện trên màn chuông: lúc bài đầu bắt đầu, như chuông thật (Kết thúc lúc giờ chuông thì sớm hơn giờ chuông).
                        LocalDate.ofEpochDay(today).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() + timeline.startMs, planText,
                        groupSit,
                        // Có Cài đặt mở rộng: phát thử theo đúng lịch các phần như chuông thật (khoảng lặng, cả bộ như một file).
                        whole = if (ext != null && timeline.segs.isNotEmpty()) timeline.whole() else null,
                    )
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val box = RoundedCornerShape(20.dp)
                Column(Modifier.weight(1f).fillMaxHeight().clip(box).background(pal.surface).border(1.dp, pal.edge, box).padding(horizontal = 16.dp, vertical = 9.dp), verticalArrangement = Arrangement.Center) {
                    Muted(tr("Tên chuông", "Bell name"), size = 12)
                    BasicTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth().testTag("bell-name"), singleLine = true, cursorBrush = SolidColor(pal.gold),
                        textStyle = TextStyle(color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        decorationBox = { inner -> Box { if (name.isEmpty()) Text(tr("Để trống: Chuông", "Leave empty: Bell"), color = pal.ink3, fontSize = 15.sp); inner() } })
                }
                Column(Modifier.fillMaxHeight().widthIn(min = 82.dp).clip(box).background(pal.chip).clickable(role = androidx.compose.ui.semantics.Role.Button) { focus.clearFocus(); preview() }.padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
                    Icon(if (previewing) Ico.Stop else Ico.Play, null, Modifier.size(19.dp), tint = pal.onChip)
                    Text(if (previewing) tr("Dừng", "Stop") else tr("Phát thử", "Preview"), color = pal.onChip, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Mẫu 70, 71: mặc định chỉ có nhạc chuông; đang dùng phần nào của Tùy chọn thêm thì mở sẵn.
            val head = ext?.parts?.firstOrNull()
            val used = two || head?.rotate == true || head?.byDay == true || head?.timing == Part.END
            val more = used || moreOpen
            if (!legacy) for (i in 0..(if (two) 1 else 0)) key(i) {
                SongBox(i, two, more, ext, draft, ringtones, today, durOf, timeline, courseDay, onList = { focus.clearFocus(); listAt = i }) { r ->
                    focus.clearFocus()
                    // Vừa bỏ hết phần thêm thì vẫn để mở, không gập lại dưới tay người dùng.
                    if (used) moreOpen = true
                    hour = r.hour; minute = r.minute; ext = r.ext; r.ringtoneId?.let { ringtoneId = it }
                }
            } else if (ext == null || ext?.mode == Ext.ONE) FieldLabel(tr("Nhạc chuông", "Bell sound")) {
                RingtonePicker(ringtones, ringtoneId) { id ->
                    ringtoneId = id
                    ext = ext?.let { e -> e.copy(parts = listOf(e.parts.first().copy(items = listOf(listOf(id))))) }
                }
            }
            if (!legacy && !two) Row(Modifier.fillMaxWidth(), horizontalArrangement = if (more) Arrangement.SpaceBetween else Arrangement.Center) {
                @Composable fun act(t: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, after: Boolean, go: () -> Unit) = Row(
                    Modifier.clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button) { focus.clearFocus(); go() }.heightIn(min = 44.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null && !after) Icon(icon, null, Modifier.padding(end = 8.dp).size(17.dp), tint = pal.title)
                    Text(t, color = pal.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    if (icon != null && after) Icon(icon, null, Modifier.padding(start = 6.dp).size(17.dp), tint = pal.title)
                }
                if (more) act(tr("Thêm bài 2", "Add sound 2"), Ico.Plus, false) { ext = secondSong(ext, draft, durOf, today) }
                else act(tr("Tùy chọn thêm", "More options"), Ico.Down, true) { moreOpen = true }
                if (more && !used) act(tr("Ẩn bớt", "Show less"), null, false) { moreOpen = false }
            }

            if (legacy) ExtEditor(
                open = extOpen, onToggleOpen = { extOpen = !extOpen },
                ext = ext, ringtoneId = ringtoneId, ringtones = ringtones, today = today,
                timeline = timeline, overlapPart = overlapAny, onChange = { ext = it },
                bellHour = hour, bellMinute = minute, onBellTime = { h, m -> hour = h; minute = m },
            )

            if (overlapAny != null) Text(
                if (!legacy) tr("Bài 2 trùng giờ với bài 1.", "Sound 2 overlaps sound 1.") + (ext?.let { e ->
                    val sec = Timeline.earliestSec(draft, e, durOf, today, overlapAny, e.parts[overlapAny].timing)
                    tr(" Sớm nhất: %s.", " Earliest: %s.").format(Hours.hm(sec / 60))
                } ?: "")
                else tr("Phần %d trùng giờ với phần trước. Sửa giờ phần %d để lưu.", "Part %d overlaps the previous part. Change the time of part %d before saving.")
                    .format(overlapAny + 1, overlapAny + 1) + (ext?.let { e ->
                        val sec = Timeline.earliestSec(draft, e, durOf, today, overlapAny, e.parts[overlapAny].timing)
                        tr(" Sớm nhất: %s.", " Earliest: %s.").format(Hours.hm(sec / 60))
                    } ?: ""),
                color = pal.danger, fontWeight = FontWeight.Medium,
            )
            if (emptyPart && !legacy) Muted(tr("Chọn bài rồi mới lưu được.", "Choose a sound before saving."), Modifier.padding(horizontal = 6.dp), size = 13)
            else if (emptyPart) Text(tr("Có phần hoặc ngày chưa chọn bài nào.", "A part or day has no sound chosen."), color = pal.danger)
    }
    }

    homeGo?.let { go ->
        val bellName = Hours.hm(hour, minute) + name.trim().let { if (it.isEmpty()) "" else " $it" }
        AlertDialog(
            onDismissRequest = { homeGo = null }, containerColor = pal.surface, shape = RoundedCornerShape(24.dp),
            title = { Text(tr("Chưa lưu thay đổi", "Unsaved changes"), color = pal.title, fontSize = 20.sp, fontWeight = FontWeight.Medium) },
            text = {
                Muted((if (toToday) tr("Lưu thay đổi của chuông %s trước khi về màn hình \"Hôm nay\"?", "Save the changes to bell %s before going back to the \"Today\" screen?")
                    else tr("Lưu thay đổi của chuông %s trước khi thoát?", "Save the changes to bell %s before leaving?")).format(bellName))
            },
            confirmButton = {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { homeGo = null }) { Text(tr("Ở lại", "Stay"), color = pal.accent) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { homeGo = null; go() }) { Text(tr("Không lưu", "Don't save"), color = pal.danger) }
                    PrimaryButton(tr("Lưu", "Save"), { homeGo = null; afterSave = go; pendingSave = true }, enabled = canSave, fill = false)
                }
            },
        )
    }

    newDayAsk?.let { nowDay ->
        val opened = date ?: nowDay
        val bellName = Hours.hm(original?.hour ?: hour, original?.minute ?: minute) + " " + (original?.shownName ?: draft.shownName)
        AlertDialog(
            onDismissRequest = { newDayAsk = null; afterSave = null }, containerColor = pal.surface, shape = RoundedCornerShape(24.dp),
            title = { Text(tr("Đã sang ngày mới", "A new day has started"), color = pal.title, fontSize = 20.sp, fontWeight = FontWeight.Medium) },
            text = {
                Muted(tr("Bạn mở sửa chuông %s của ngày %s. Giờ đã là ngày %s.\n\nLưu thì thay đổi áp dụng cho hôm nay (%s). Ngày %s đã qua nên không đổi.",
                    "You opened the %s bell of %s. It is now %s.\n\nSaving applies the change to today (%s). %s has passed, so it stays as it was.")
                    .format(bellName, Lang.shortDate(opened), Lang.shortDate(nowDay), Lang.shortDate(nowDay), Lang.shortDate(opened)))
            },
            confirmButton = {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { newDayAsk = null; afterSave = null }) { Text(tr("Ở lại", "Stay"), color = pal.accent) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { newDayAsk = null; val go = afterSave ?: onDone; afterSave = null; go() }) { Text(tr("Không lưu", "Don't save"), color = pal.danger) }
                    PrimaryButton(tr("Lưu", "Save"), { newDayAsk = null; newDayOk = true; pendingSave = true }, fill = false)
                }
            },
        )
    }

    overlapAsk?.let { lines ->
        OverlapDialog(lines, onDismiss = { overlapAsk = null; afterSave = null }, onSave = { overlapAsk = null; overlapOk = true; pendingSave = true })
    }

    if (askDelete) {
        val b = original
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text(tr("Xóa chuông ", "Delete bell ") + (original?.let { it.hhmm() + " " + it.shownName }).orEmpty() + "?") },
            text = {
                Text(tr("Chuông này sẽ không kêu nữa.", "This bell will no longer ring.") +
                    groupNote?.let { "\n$it" }.orEmpty())
            },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    if (b != null) delOnly?.go?.invoke() ?: saver.launch(b, null, date, onDone, deleted = { undo.bellDeleted(ctx, it) },
                        wide = wide { n -> tr("Đã xóa chuông %s %s, %d ngày", "Deleted %s %s, %d days").format(b.hhmm(), b.shownName, n) })
                }) { Text(tr("Xóa", "Delete"), color = pal.danger) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text(tr("Không xóa", "Keep")) } },
        )
    }
    ask?.let { ScopeSheet(it) { ask = null; afterSave = null } }
    BellSaverDialogs(saver)
}

/** Nhãn nhỏ xám phía trên một ô nhập. */
@Composable
private fun FieldLabel(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, Modifier.padding(start = 2.dp), color = pal.ink2, fontSize = 12.5.sp)
        content()
    }
}

@Composable
fun RingtonePicker(ringtones: List<Ringtone>, selected: Long, label: String? = null, onPick: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedCard(Modifier.fillMaxWidth().clickable { open = true }) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label ?: ringtones.firstOrNull { it.id == selected }?.let { "${it.label} · ${Timeline.length(it.durationMs)}" } ?: tr("Chọn nhạc chuông", "Choose bell sound"), Modifier.weight(1f))
                Icon(Ico.Down, null)
            }
        }
        ToneMenu(open, { open = false }, ringtones, selected) { onPick(it); open = false }
    }
}

/**
 * Danh sách sổ xuống chọn nhạc (bản 1.3-thu5, mockup M7d): khung cao tối đa nửa màn hình, kéo lên xuống để chọn,
 * mở ra thì tự cuộn tới bài đang chọn. Trước đây danh sách bung ra chiếm hết màn hình khi có nhiều bài.
 */
@Composable
internal fun ToneMenu(expanded: Boolean, onDismiss: () -> Unit, ringtones: List<Ringtone>, selected: Long?, onPick: (Long) -> Unit) {
    val scroll = rememberScrollState()
    val maxH = (LocalConfiguration.current.screenHeightDp / 2).dp
    var selY by remember { mutableStateOf<Int?>(null) }
    MainEffect(expanded, selY) {
        if (expanded) selY?.let { scroll.scrollTo((it - 96).coerceAtLeast(0)) }
    }
    DropdownMenu(
        expanded = expanded, onDismissRequest = onDismiss, scrollState = scroll,
        modifier = Modifier.heightIn(max = maxH).testTag("tone-menu"),
    ) {
        GroupedRingtoneItems(ringtones, selected, onSelectedAt = { selY = it }, onPick = onPick)
    }
}

/**
 * Danh sách chọn nhạc chia nhóm (bản 1.3, việc 13): Chuông, các nhóm kho âm thanh, Tự thêm; nhóm trống thì ẩn.
 * Trên app chuông: bài kho chưa tải về máy thì không hiện (trừ bài đang chọn), tải ở Cài đặt › Nhạc chuông.
 * Trên Bell Remote (bản 1.5): hiện đủ mọi bài có trên đám mây (audio/list.json); chọn bài chưa có trên máy chuông thì
 * máy chuông tự tải về ngay khi nhận gói.
 */
@Composable
internal fun GroupedRingtoneItems(ringtones: List<Ringtone>, selected: Long?, onSelectedAt: ((Int) -> Unit)? = null, onPick: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    rememberToneGroups(ringtones, selected).forEach { g ->
        Text(g.name, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp), color = pal.gold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        g.tones.forEach { t ->
            val on = t.id != null && t.id == selected
            DropdownMenuItem(
                text = { Text("${t.label} · ${Timeline.length(t.ms)}" + if (t.id == null) " · Cloud" else "", fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal) },
                onClick = { if (t.id != null) onPick(t.id) else scope.launch(UiMain) { onPick(Library.ensureRemoteEntry(ctx, t.item!!)) } },
                modifier = if (on) Modifier.background(pal.chip).onGloballyPositioned { c -> onSelectedAt?.invoke(c.positionInParent().y.toInt()) } else Modifier,
            )
        }
    }
    val left = rememberNotHere(ringtones)
    val go = LocalOpenSounds.current
    if (left > 0 && go != null) DropdownMenuItem(
        text = { Text(tr("Còn %d bài chưa tải", "%d songs not downloaded").format(left), fontWeight = FontWeight.SemiBold) },
        trailingIcon = { Text(tr("Tải thêm", "Get more"), color = pal.primary, fontWeight = FontWeight.Bold) }, onClick = go,
    )
}

/** Nhãn mục màu vàng trong Cài đặt mở rộng. */
@Composable
private fun ExtSection(text: String) {
    Text(text, color = pal.gold, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
}

/** Ô bo góc có viền của Cài đặt mở rộng; ô đang chọn có viền vàng, nền be. */
@Composable
private fun ExtBox(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    bg: Color = pal.card,
    line: Color = pal.line2,
    height: Dp = 46.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.clip(shape).background(if (selected) pal.surface2 else bg)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) pal.gold else line, shape)
            .then(modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = height)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, content = content,
    )
}

/** Nhãn nhỏ bo tròn: "Phần 1", "Một bài"... */
@Composable
private fun ExtChip(text: String) {
    Text(
        text, Modifier.clip(CircleShape).background(pal.chip).padding(horizontal = 9.dp, vertical = 2.dp),
        color = pal.title, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
    )
}

private fun timingName(pi: Int, timing: Int): String = when {
    timing == Part.END -> tr("Kết thúc lúc", "Ends at")
    pi == 0 || timing == Part.START -> tr("Phát lúc", "Plays at")
    else -> tr("Nối tiếp", "Right after")
}

/**
 * Cài đặt mở rộng: kiểu nhạc chuông, các phần, giờ phát và lịch phát hôm nay.
 * Bố cục theo ảnh mẫu anh Việt gửi ngày 14/12/2026: nhãn mục màu vàng, ba ô chọn kiểu, mỗi phần là một thẻ có nhãn
 * "Phần N", "Một bài", nút xóa, một dòng bài phát (chạm để chọn bài) và hàng "Phát lúc ▾" bên ô giờ.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtEditor(
    open: Boolean,
    onToggleOpen: () -> Unit,
    ext: Ext?,
    ringtoneId: Long,
    ringtones: List<Ringtone>,
    today: Long,
    timeline: Timeline.Result,
    overlapPart: Int?,
    onChange: (Ext?) -> Unit,
    bellHour: Int? = null,
    bellMinute: Int = 0,
    onBellTime: ((Int, Int) -> Unit)? = null,
) {
    val names = ringtones.associate { it.id to it.label }
    val durOf: (Long) -> Long = { id -> ringtones.firstOrNull { it.id == id }?.durationMs ?: 0L }
    var chooseFor by remember { mutableStateOf<Int?>(null) }
    var detailFor by remember { mutableStateOf<Int?>(null) }

    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(pal.card).border(1.dp, pal.line, shape)) {
        Row(Modifier.fillMaxWidth().clickable { onToggleOpen() }.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Cài đặt mở rộng", "Advanced settings"), Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = pal.title)
            Text(if (open) tr("Thu gọn ▴", "Collapse ▴") else tr("Mở ▾", "Open ▾"), color = pal.ink2, fontSize = 13.sp)
        }
        if (open) Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExtSection(tr("Kiểu nhạc chuông", "Sound type"))
            val mode = ext?.mode ?: Ext.ONE
            val modes = listOf(
                // Ý 3 (anh góp 16/12): Đổi theo ngày xếp trước Kết hợp.
                Ext.ONE to tr("Một bài", "One sound"),
                Ext.ROTATE to tr("Đổi theo ngày", "By day"),
                Ext.COMBO to tr("Kết hợp nhiều phần", "Combine several parts"),
            )
            modes.forEach { (m, head) ->
                ExtBox(
                    Modifier.fillMaxWidth().selectable(selected = mode == m, role = Role.RadioButton, onClick = {
                        if (mode != m) {
                            val base = ext?.parts?.firstOrNull()?.items?.firstOrNull()?.firstOrNull() ?: ringtoneId
                            onChange(
                                when (m) {
                                    Ext.ONE -> null
                                    Ext.COMBO -> Ext(Ext.COMBO, listOf(Part(listOf(listOf(base)))))
                                    else -> Ext(Ext.ROTATE, listOf(Part(listOf(listOf(base)), rotate = true)))
                                }
                            )
                        }
                    }),
                    selected = mode == m, line = pal.line, height = 42.dp,
                ) {
                    // Nút tròn nhỏ 18dp như mẫu (RadioButton của Material chiếm 48dp).
                    Box(
                        Modifier.size(18.dp).border(2.dp, if (mode == m) pal.primary else pal.ink3, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { if (mode == m) Box(Modifier.size(8.dp).background(pal.primary, CircleShape)) }
                    Spacer(Modifier.width(12.dp))
                    Text(head, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = pal.ink)
                }
            }

            if (ext == null || ext.mode == Ext.ONE) {
                val end = ext?.parts?.firstOrNull()?.timing == Part.END
                ExtSection(tr("Giờ phát", "Play time"))
                // Ý 1 (mockup A, B): ô chọn và ô giờ như Phần 1 của Kết hợp, thay 2 nút.
                val msg = remember { mutableStateOf<TimeMsg?>(null) }
                WhenRow(
                    timingName(0, if (end) Part.END else Part.START),
                    listOf(
                        tr("Phát lúc giờ chuông", "Plays at bell time") to { onChange(null) },
                        tr("Kết thúc lúc giờ chuông", "Ends at bell time") to { onChange(Ext(Ext.ONE, listOf(Part(listOf(listOf(ringtoneId)), timing = Part.END)))) },
                    ),
                ) { BellTimeBox(bellHour, bellMinute, onBellTime, timeline.segs.firstOrNull()?.let { if (end) it.startMs + it.durMs else it.startMs }, msg) }
                TimeMsgLine(msg.value)
            } else {
                if (ext.mode != Ext.ROTATE) ExtSection(tr("Các phần, phát theo thứ tự", "Parts, played in order"))
                ext.parts.forEachIndexed { pi, p ->
                    val segs = timeline.segs.filter { it.part == pi }
                    val at = when {
                        segs.isEmpty() -> null
                        p.timing == Part.END -> segs.last().let { it.startMs + it.durMs }
                        else -> segs.first().startMs
                    }
                    PartCard(
                        pi = pi, p = p, single = ext.mode == Ext.ROTATE, names = names, durOf = durOf, at = at,
                        earliest = { kind ->
                            val h = bellHour ?: (timeline.startMs / 3_600_000).toInt()
                            Timeline.earliestSec(Bell(hour = h, minute = bellMinute, name = "", ringtoneId = ringtoneId), ext, durOf, today, pi, kind)
                        },
                        overlap = overlapPart == pi,
                        onChange = { np -> onChange(ext.copy(parts = ext.parts.toMutableList().also { it[pi] = np })) },
                        onRemove = if (ext.parts.size > 1) ({ onChange(ext.copy(parts = ext.parts.filterIndexed { i, _ -> i != pi })) }) else null,
                        onOpen = { detailFor = pi },
                        bellHour = bellHour, bellMinute = bellMinute, onBellTime = onBellTime,
                    )
                }
                if (ext.mode == Ext.COMBO) {
                    var addOpen by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { addOpen = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                            shape = CircleShape, border = BorderStroke(1.5.dp, pal.primary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = pal.primary),
                        ) { Text(tr("+ Thêm phần", "+ Add part"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                        DropdownMenu(expanded = addOpen, onDismissRequest = { addOpen = false }) {
                            DropdownMenuItem(text = { Text(tr("Một bài", "One sound")) }, onClick = {
                                addOpen = false
                                onChange(ext.copy(parts = ext.parts + Part(listOf(listOf(ringtoneId)), timing = Part.AFTER)))
                            })
                            DropdownMenuItem(text = { Text(tr("Đổi theo ngày", "By day")) }, onClick = {
                                addOpen = false
                                onChange(ext.copy(parts = ext.parts + Part(listOf(listOf(ringtoneId)), rotate = true, timing = Part.AFTER)))
                            })
                        }
                    }
                }
            }

            // Lịch phát hôm nay
            ExtSection(tr("Thứ tự phát trong ngày", "Play order for the day"))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                timeline.segs.forEachIndexed { i, seg ->
                    if (seg.waitBefore > 0) {
                        Text(
                            tr("${Timeline.clock(seg.startMs - seg.waitBefore)} – ${Timeline.clock(seg.startMs)} chờ (im lặng)", "${Timeline.clock(seg.startMs - seg.waitBefore)} – ${Timeline.clock(seg.startMs)} silent wait"),
                            color = pal.ink2, fontSize = 13.sp,
                        )
                    }
                    val red = overlapPart != null && seg.part == overlapPart
                    Text(
                        "${Timeline.clock(seg.startMs)} – ${Timeline.clock(seg.startMs + seg.durMs)} ${names[seg.ringtoneId] ?: tr("1 tiếng chuông", "1 bell strike")}",
                        fontSize = 13.sp, color = if (red) pal.danger else pal.ink,
                    )
                    if (i == timeline.segs.lastIndex) Text(
                        tr("kết thúc lúc ${Timeline.clock(seg.startMs + seg.durMs)}", "ends at ${Timeline.clock(seg.startMs + seg.durMs)}"),
                        color = pal.ink2, fontSize = 13.sp,
                    )
                }
            }
        }
    }

    // Chọn bài cho một phần (chạm vào dòng bài phát)
    val df = detailFor
    val dPart = df?.let { ext?.parts?.getOrNull(it) }
    if (df != null && dPart != null && ext != null) {
        AlertDialog(
            onDismissRequest = { detailFor = null }, containerColor = pal.card,
            title = { Text(if (ext.mode == Ext.ROTATE) tr("Danh sách nhạc", "Sound list") else tr("Phần ${df + 1}", "Part ${df + 1}")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PartSounds(
                        p = dPart, names = names, ringtones = ringtones, durOf = durOf, today = today,
                        onChange = { np -> onChange(ext.copy(parts = ext.parts.toMutableList().also { it[df] = np })) },
                        onChooseToday = { detailFor = null; chooseFor = df },
                    )
                }
            },
            confirmButton = { TextButton(onClick = { detailFor = null }) { Text(tr("Xong", "Done")) } },
        )
    }

    val cf = chooseFor
    val cp = cf?.let { ext?.parts?.getOrNull(it) }
    if (cf != null && cp != null && ext != null) {
        AlertDialog(
            onDismissRequest = { chooseFor = null },
            title = { Text(tr("Đổi mục của ngày hiện tại", "Change the current day's item")) },
            text = {
                Column {
                    cp.items.forEachIndexed { i, item ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                onChange(ext.copy(parts = ext.parts.toMutableList().also { it[cf] = cp.choose(i) }))
                                chooseFor = null
                            }.padding(vertical = 10.dp),
                        ) {
                            RadioButton(selected = cp.itemOn(today) == i, onClick = null, modifier = Modifier.padding(end = 8.dp))
                            Text(tr("Ngày ${i + 1} — ", "Day ${i + 1} — ") + item.joinToString(" + ") { names[it] ?: "?" })
                        }
                    }
                    Text(
                        tr("Các ngày sau tiếp tục từ mục này.", "Following days continue from this item."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { chooseFor = null }) { Text(tr("Đóng", "Close")) } },
        )
    }
}

/** Thẻ một phần: nhãn, nút xóa, dòng bài phát (chạm để chọn bài), kiểu giờ và ô giờ. */
@Composable
private fun PartCard(
    pi: Int,
    p: Part,
    single: Boolean,
    names: Map<Long, String>,
    durOf: (Long) -> Long,
    at: Long?,
    earliest: (Int) -> Int,
    overlap: Boolean,
    onChange: (Part) -> Unit,
    onRemove: (() -> Unit)?,
    onOpen: () -> Unit,
    bellHour: Int? = null,
    bellMinute: Int = 0,
    onBellTime: ((Int, Int) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(if (overlap) pal.dangerBg else pal.surface)
            .border(1.dp, if (overlap) pal.dangerLine else pal.line, shape).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExtChip(if (single) tr("Danh sách nhạc", "Sound list") else tr("Phần ${pi + 1}", "Part ${pi + 1}"))
            // Như mẫu: nhãn thứ hai là số bài mỗi lần phát; đổi theo ngày ghi ở dòng bài bên dưới.
            ExtChip(if (p.items.all { it.size <= 1 }) tr("Một bài", "One sound") else tr("Nhiều bài", "Several sounds"))
            Spacer(Modifier.weight(1f))
            if (onRemove != null) Box(
                Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onRemove)
                    .semantics { contentDescription = tr("Xóa phần ${pi + 1}", "Delete part ${pi + 1}") },
                contentAlignment = Alignment.Center,
            ) { Icon(Ico.Trash, null, Modifier.size(20.dp), tint = pal.danger) }
        }
        val summary = if (p.rotate) {
            val label = { item: List<Long> -> item.joinToString(" + ") { names[it] ?: "?" } }
            tr("Đổi theo ngày: ", "By day: ") + dayRange(label(p.items.firstOrNull().orEmpty()), label(p.items.lastOrNull().orEmpty()))
        } else {
            val item = p.items.firstOrNull().orEmpty()
            item.joinToString(" + ") { names[it] ?: "?" } + " · " + Timeline.length(item.sumOf(durOf))
        }
        ExtBox(Modifier.fillMaxWidth(), bg = pal.surface, onClick = onOpen) {
            Text(summary, Modifier.weight(1f), fontSize = 15.sp, color = pal.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Ico.Chev, null, Modifier.size(18.dp), tint = pal.ink3)
        }
        val msg = remember { mutableStateOf<TimeMsg?>(null) }
        // Chọn "Phát lúc…" / "Kết thúc lúc…" thì ô giờ tự mở để gõ (mockup C).
        var focusTick by remember { mutableIntStateOf(0) }
        val fixed = pi > 0 && p.timing != Part.AFTER
        // Góp ý anh khi soát thu7: chọn "Phát lúc…"/"Kết thúc lúc…" thì tự điền giờ sớm nhất không chồng phần trước;
        // người dùng chỉnh muộn hơn để thêm khoảng lặng, sớm hơn thì báo lỗi và không lưu được. Giờ không tự dời về sau.
        fun withTiming(kind: Int) = p.copy(timing = kind, sec = earliest(kind))
        WhenRow(
            timingName(pi, p.timing),
            if (pi == 0) listOf(
                tr("Phát lúc giờ chuông", "Plays at bell time") to { onChange(p.copy(timing = Part.START)) },
                tr("Kết thúc lúc giờ chuông", "Ends at bell time") to { onChange(p.copy(timing = Part.END)) },
            ) else listOf(
                tr("Nối ngay sau phần trước", "Right after the previous part") to { onChange(p.copy(timing = Part.AFTER)) },
                tr("Phát lúc…", "Plays at…") to { onChange(withTiming(Part.START)); focusTick++ },
                tr("Kết thúc lúc…", "Ends at…") to { onChange(withTiming(Part.END)); focusTick++ },
            ),
        ) {
            when {
                // Phần đầu: ô giờ chính là giờ chuông (Ý 4, mockup F, G); ô to phía trên là lúc bắt đầu kêu.
                pi == 0 -> BellTimeBox(bellHour, bellMinute, onBellTime, at, msg)
                // Phần sau có giờ riêng: gõ số ngay tại ô, không còn mặt đồng hồ (Ý 2, mockup C, D).
                fixed -> TimeField(
                    p.sec / 3600, p.sec / 60 % 60, { h, m -> onChange(p.copy(sec = h * 3600 + m * 60)) },
                    fontSize = 15.sp, width = 87.dp, boxed = true, message = msg, tag = "part-time-$pi",
                    autoFocus = focusTick > 0, focusKey = focusTick,
                )
                // "Nối tiếp": chỉ hiện giờ bắt đầu, không sửa.
                else -> ExtBox(Modifier.width(87.dp), bg = pal.surface) {
                    Text(at?.let { Timeline.clock(it, seconds = false) } ?: "--:--", Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = pal.ink2)
                }
            }
        }
        TimeMsgLine(msg.value)
    }
}

/** Hàng giờ phát: ô chọn kiểu giờ (▼) và ô giờ. Dùng cho kiểu 1 bài và mọi phần (mockup A, B). */
@Composable
private fun WhenRow(label: String, options: List<Pair<String, () -> Unit>>, time: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        var open by remember { mutableStateOf(false) }
        Box(Modifier.weight(1f)) {
            ExtBox(Modifier.fillMaxWidth(), bg = pal.surface, onClick = { open = true }) {
                Text(label, fontSize = 15.sp, color = pal.ink)
                Text("▼", Modifier.padding(start = 5.dp), fontSize = 9.sp, color = pal.ink)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (t, act) -> DropdownMenuItem(text = { Text(t) }, onClick = { open = false; act() }) }
            }
        }
        time()
    }
}

/**
 * Ô giờ nhỏ của kiểu 1 bài, phần đầu và danh sách đổi theo ngày: chính là giờ chuông (Ý 4, mockup F, G).
 * Gõ ở đây thì giờ to phía trên đổi theo, sửa giờ to thì ô này đổi theo. Không có chỗ sửa giờ chuông thì chỉ hiện giờ.
 */
@Composable
private fun BellTimeBox(hour: Int?, minute: Int, onBellTime: ((Int, Int) -> Unit)?, at: Long?, msg: MutableState<TimeMsg?>) {
    if (hour != null && onBellTime != null)
        TimeField(hour, minute, onBellTime, fontSize = 15.sp, width = 87.dp, boxed = true, message = msg, tag = "bell-time-small")
    else ExtBox(Modifier.width(87.dp), bg = pal.surface) {
        Text(at?.let { Timeline.clock(it, seconds = false) } ?: "--:--", Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = pal.ink)
    }
}

/** Các bài của một phần (hộp chọn bài): một bài hay nối tiếp, hoặc danh sách đổi theo ngày. */
@Composable
internal fun PartSounds(
    p: Part,
    names: Map<Long, String>,
    ringtones: List<Ringtone>,
    durOf: (Long) -> Long,
    today: Long,
    onChange: (Part) -> Unit,
    onChooseToday: () -> Unit,
) {
    if (!p.rotate) {
        ItemRow(null, p.items.firstOrNull().orEmpty(), names, ringtones, durOf,
            onChange = { onChange(p.copy(items = listOf(it))) }, onRemove = null)
    } else {
        p.items.forEachIndexed { i, item ->
            ItemRow(tr("Ngày ${i + 1}", "Day ${i + 1}"), item, names, ringtones, durOf,
                onChange = { new -> onChange(p.copy(items = p.items.toMutableList().also { it[i] = new })) },
                onRemove = if (p.items.size > 1) ({
                    val items = p.items.filterIndexed { k, _ -> k != i }
                    onChange(p.copy(items = items, idx = p.idx.coerceAtMost(items.size - 1)))
                }) else null)
        }
        TextButton(onClick = { onChange(p.copy(items = p.items + listOf(p.items.lastOrNull().orEmpty()))) }) { Text(tr("+ Thêm ngày", "+ Add day")) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Đang phát: Ngày ${p.itemOn(today) + 1} / ${p.items.size}", "Now playing: Day ${p.itemOn(today) + 1} / ${p.items.size}"), Modifier.weight(1f))
            TextButton(onClick = onChooseToday) { Text(tr("Đổi", "Change")) }
        }
        Text(
            tr("Sau 0:00 tự chuyển sang mục kế tiếp (chỉ khi hôm đó chuông đã kêu). Hết danh sách thì quay lại Ngày 1.", "After midnight it moves to the next day, only if the bell rang that day. At the end of the list it goes back to Day 1."),
            color = pal.ink2, fontSize = 13.sp,
        )
    }
}

/** Một mục: một hay nhiều bài phát nối tiếp. */
@Composable
private fun ItemRow(
    label: String?,
    item: List<Long>,
    names: Map<Long, String>,
    ringtones: List<Ringtone>,
    durOf: (Long) -> Long,
    onChange: (List<Long>) -> Unit,
    onRemove: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                (label?.let { "$it — " } ?: "") + tr("${item.size} bài nối tiếp · ${Timeline.length(item.sumOf(durOf))}", "${item.size} sounds in a row · ${Timeline.length(item.sumOf(durOf))}"),
                Modifier.weight(1f), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onRemove != null) TextButton(onClick = onRemove) { Text(tr("Xóa ngày", "Delete day"), color = MaterialTheme.colorScheme.error) }
        }
        item.forEachIndexed { k, id ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    RingtonePicker(ringtones, id) { nid -> onChange(item.toMutableList().also { it[k] = nid }) }
                }
                if (item.size > 1) IconButton(onClick = { onChange(item.filterIndexed { i, _ -> i != k }) }) {
                    Icon(Ico.X, tr("Bỏ bài ", "Remove ") + names[id].orEmpty())
                }
            }
        }
        var addOpen by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { addOpen = true }) { Text(tr("+ Thêm bài nối tiếp", "+ Add a following sound")) }
            ToneMenu(addOpen, { addOpen = false }, ringtones, null) { addOpen = false; onChange(item + it) }
        }
    }
}

/**
 * Tóm tắt danh sách đổi theo ngày như mẫu anh Việt: "Bài thiền 1" … "Bài thiền 22" thành "Bài thiền 1–22";
 * tên khác nhau thì "Bài A – Bài B"; chỉ một bài thì chỉ tên bài đó.
 */
internal fun dayRange(first: String, last: String): String {
    if (first == last) return first
    val num = Regex("""^(.*?)(\d+)$""")
    val a = num.find(first); val b = num.find(last)
    if (a != null && b != null && a.groupValues[1] == b.groupValues[1]) return first + "–" + b.groupValues[2]
    return "$first – $last"
}

/** Tên chuông tự đặt khi để trống ô Tên: "Chuông" (hoặc "Bell"); tên dạng cũ "Chuông 05:30" cũng tính (bản 1.3.1, mục 5). */
fun isAutoBellName(name: String): Boolean = vn.chuongthien.app.data.BellOps.isAutoName(name)

/**
 * Mục 8 (bản 1.3.1): chuông mở sửa từ Hôm nay của ngày trước, bấm Lưu khi đã sang ngày [today]: thay đổi áp dụng cho hôm nay.
 * Tìm chuông tương ứng trong lịch hôm nay: cùng chuông gốc (Chế độ mặc định, [PlayPos.key]) hoặc cùng giờ, cùng tên (khóa
 * thiền, mỗi ngày một chuông riêng); thấy đúng một thì sửa chuông đó, không thấy thì thêm chuông mới vào ngày hôm nay.
 * Trả về (cũ, mới) cho [BellSaver] với ngày [today]; null khi hôm nay không có chương trình nào chạy.
 */
object TodayRetarget {
    suspend fun of(ctx: android.content.Context, original: Bell?, edited: Bell, today: LocalDate): Pair<Bell?, Bell>? {
        val todays = vn.chuongthien.app.data.Plan.allBellsOn(ctx, today)
        val clean = edited.copy(parts = PlayPos.strip(edited.parts))
        if (original != null) {
            val key = PlayPos.key(original)
            val byKey = todays.filter { PlayPos.key(it.first) == key }
            val m = byKey.ifEmpty { todays.filter { it.first.hour == original.hour && it.first.minute == original.minute && it.first.name == original.name } }
            if (m.size == 1) {
                val o = m[0].first.let { it.copy(parts = PlayPos.strip(it.parts)) }
                return o to clean.copy(id = o.id, programId = o.programId, day = o.day, originId = o.originId)
            }
        }
        val main = vn.chuongthien.app.data.Plan.of(ctx, today).main
        if (main.program.id <= 0) return null
        return null to clean.copy(id = 0, programId = main.program.id, day = main.day, originId = null)
    }
}
