package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Act
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.Lock
import vn.chuongthien.app.data.Session
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.TodayEdit
import vn.chuongthien.app.tr
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import vn.chuongthien.app.data.Program
import java.time.LocalDate

/* ---------- Mật khẩu quản trị ---------- */

/**
 * Hỏi trước một việc nếu việc đó được tích trong Quản trị › Danh sách thao tác cần mật khẩu (xem [Lock.ask]).
 * Không tích thì làm luôn; tắt "Bật Mật khẩu" thì việc nào cũng làm luôn.
 */
class Gate(private val ctx: Context) {
    /** Việc đang chờ mật khẩu: lời hỏi, dòng chữ phiên (null: hỏi mỗi lần), chỗ làm việc, việc làm. */
    data class Pending(val reason: String, val note: String?, val scope: Session.Scope?, val action: () -> Unit)

    var pending by mutableStateOf<Pending?>(null)
        private set

    fun require(act: Act, reason: String, action: () -> Unit) = require(listOf(act), reason, null, action)

    /**
     * Hỏi nếu có ít nhất một việc trong [acts] được tích. [scope]: chỗ làm việc khi việc này dùng mật khẩu theo phiên
     * (bản 1.3.1, mục 1: sửa chuông hôm nay); null là hỏi mỗi lần.
     */
    fun require(acts: Collection<Act>, reason: String, scope: Session.Scope? = null, action: () -> Unit) {
        // Bản 1.4 (lớp tác động): Bell Remote không hỏi mật khẩu của máy chuông (người cầm Bell Remote đã được máy chủ hay máy chuông cho phép).
        if (vn.chuongthien.app.BuildConfig.REMOTE) { action(); return }
        val p = Prefs(ctx)
        if (vn.chuongthien.app.data.Pin.isSet(ctx)) { pin(reason, action); return }
        if (Lock.ask(p.locked, acts, p.askPassword, Session.open(scope)) == Lock.Ask.NONE) action() else pending = Pending(reason, Session.note(scope), scope, action)
    }

    /** Sửa chuông hôm nay ([date]): hỏi một lần cho tới khi rời màn Hôm nay (mục 1). */
    fun requireToday(date: LocalDate, reason: String, action: () -> Unit) =
        require(listOf(Act.TODAY_BELLS), reason, Session.Scope.today(date.toEpochDay()), action)

    /**
     * Sửa chương trình [p]: hỏi khi chương trình bật Bảo vệ bằng mật khẩu (bản 1.2, thay 2 quyền Sửa chương trình).
     * Bản 1.3.1 (mục 1): đang ở trong chương trình đó thì hỏi một lần cho tới khi rời chương trình; menu từ danh sách hỏi mỗi lần.
     */
    fun requireProgram(p: Program, reason: String, action: () -> Unit) {
        if (vn.chuongthien.app.BuildConfig.REMOTE) { action(); return }
        val s = Prefs(ctx)
        if (vn.chuongthien.app.data.Pin.isSet(ctx)) { pin(reason, action); return }
        val scope = Session.Scope.program(p.id)
        if (Lock.askProgram(p.protect, s.askPassword, Session.open(scope)) == Lock.Ask.NONE) action() else pending = Pending(reason, Session.note(scope), scope, action)
    }

    /** Bản 1.6: việc không nằm trong danh sách thao tác cũ (tắt khóa, đổi PIN): đang khóa bằng gì thì hỏi cái đó. */
    fun any(reason: String, action: () -> Unit) {
        if (vn.chuongthien.app.BuildConfig.REMOTE) { action(); return }
        if (vn.chuongthien.app.data.Pin.isSet(ctx)) { pin(reason, action); return }
        if (Prefs(ctx).askPassword && Admin.hasPassword(ctx)) pending = Pending(reason, null, null, action) else action()
    }

    /** Bản 1.6: đã đặt PIN thì mọi việc sửa hỏi PIN một lần cho tới khi app ra nền; tắt Chống bấm nhầm thì không hỏi. */
    fun pin(reason: String, action: () -> Unit) {
        if (vn.chuongthien.app.data.Pin.locked(ctx)) pending = Pending(reason, null, null, action) else action()
    }

    /** Nhập đúng mật khẩu: mở phiên (nếu đang ở đúng chỗ) rồi làm việc. */
    fun passed() {
        val p = pending ?: return
        pending = null
        Session.unlockedAt(p.scope)
        p.action()
    }

    fun clear() { pending = null }
}

@Composable
fun rememberGate(): Gate {
    val ctx = LocalContext.current
    return remember { Gate(ctx) }
}

@Composable
fun GateDialog(gate: Gate) {
    val p = gate.pending ?: return
    if (vn.chuongthien.app.data.Pin.on(LocalContext.current)) {
        PinSheet(tr("Nhập mã PIN", "Enter the PIN"), p.reason, onDismiss = { gate.clear() }) { vn.chuongthien.app.data.Pin.open.value = true; gate.passed() }
        return
    }
    PasswordDialog(p.reason, onDismiss = { gate.clear() }, onOk = { gate.passed() }, note = p.note)
}

/**
 * Ô nhập mật khẩu. Máy chưa có mật khẩu (bản dựng không kèm mật khẩu mặc định) thì cho đặt mật khẩu mới.
 */
@Composable
fun PasswordDialog(reason: String, onDismiss: () -> Unit, onOk: () -> Unit, note: String? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val needSet = remember { !Admin.hasPassword(ctx) }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.surface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        title = { Text(if (needSet) tr("Đặt mật khẩu", "Set a password") else tr("Nhập mật khẩu", "Enter the password"), color = pal.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Lời hỏi viết cho mã PIN; máy còn dùng mật khẩu cũ thì gọi đúng tên của nó.
                Text(reason.replace("mã PIN", "mật khẩu").replace("the PIN", "the password"))
                if (needSet) Text(
                    tr("Máy chưa có mật khẩu. Hãy đặt mật khẩu để bảo vệ các thao tác như dừng khóa, đổi ngày, sửa mẫu khóa, nhập file sao lưu.",
                        "This phone has no password yet. Set one to protect actions such as stopping a course, changing the day, editing templates and importing backups."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                )
                PwField(pw, { pw = it; error = null }, if (needSet) tr("Mật khẩu mới", "New password") else tr("Mật khẩu", "Password"))
                if (needSet) PwField(pw2, { pw2 = it; error = null }, tr("Nhập lại mật khẩu", "Repeat password"))
                // Bản 1.3.1 (mục 1, mockup M3): dòng này chỉ có khi việc dùng mật khẩu theo phiên.
                if (!needSet && note != null) Muted(note, size = 12)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && pw.isNotEmpty(), onClick = {
                if (needSet) {
                    when {
                        pw.length < 4 -> { error = tr("Mật khẩu cần ít nhất 4 ký tự", "At least 4 characters"); return@TextButton }
                        pw != pw2 -> { error = tr("Hai lần nhập không giống nhau", "The two entries differ"); return@TextButton }
                    }
                }
                busy = true
                scope.launch(UiMain) {
                    val ok = withContext(Dispatchers.Default) {
                        if (needSet) { Admin.set(ctx, pw); true } else Admin.verify(ctx, pw)
                    }
                    busy = false
                    if (ok) onOk() else error = tr("Mật khẩu không đúng", "Wrong password")
                }
            }) { Text(if (busy) tr("Đang kiểm tra…", "Checking…") else if (needSet) tr("Xác nhận", "Confirm") else tr("Mở khóa", "Unlock")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) } },
    )
}

/**
 * Bảng nhập PIN 4 số (bản 1.6): 4 chấm và bàn phím số to. [verify] khác null thì kiểm PIN (chạy ngoài luồng giao diện), sai thì báo
 * và cho nhập lại; mặc định so với PIN đã đặt trên máy.
 */
@Composable
fun PinSheet(title: String, sub: String, onDismiss: () -> Unit, verify: ((String) -> Boolean)? = null, onOk: (String) -> Unit) {
    val ctx = LocalContext.current
    AppSheet(title, onDismiss) { PinPad(sub, verify ?: { vn.chuongthien.app.data.Pin.check(ctx, it) }, onOk) }
}

@Composable
fun PinPad(sub: String, verify: (String) -> Boolean, onOk: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var bad by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun key(k: String) {
        if (pin.length >= 4) return
        bad = false
        pin += k
        if (pin.length == 4) scope.launch(UiMain) {
            val p = pin
            val ok = withContext(Dispatchers.Default) { verify(p) }
            if (ok) onOk(p) else { bad = true; pin = "" }
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (bad) ErrorText(tr("Sai mã PIN. Nhập lại.", "Wrong PIN. Try again.")) else Muted(sub)
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { i ->
                Box(Modifier.size(15.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (i < pin.length) pal.primary else pal.swOff))
            }
        }
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "x")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { k ->
                    if (k.isEmpty()) Spacer(Modifier.size(84.dp, 58.dp))
                    else StepKey(k.takeIf { it != "x" }, Ico.Back, if (k == "x") tr("Xóa số", "Delete digit") else k, 84.dp) {
                        if (k == "x") pin = pin.dropLast(1) else key(k)
                    }
                }
            }
        }
    }
}

@Composable
fun PwField(value: String, onChange: (String) -> Unit, label: String?) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = label?.let { { Text(it) } }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
}

/* ---------- Xác nhận lần 2 ---------- */

@Composable
fun Confirm2Dialog(title: String, line: String, note: String, confirm: String = tr("Lưu thay đổi", "Save changes"), onBack: () -> Unit, onOk: () -> Unit) {
    AppDialog(
        title = title, kicker = tr("XÁC NHẬN LẦN 2", "CONFIRM AGAIN"), onDismiss = onBack, dismiss = tr("Quay lại", "Back"),
        confirm = confirm, onConfirm = onOk,
    ) {
        if (line.isNotEmpty()) Text(line, color = pal.ink, fontWeight = FontWeight.Medium)
        Muted(note)
    }
}

/* ---------- Lưu chuông ---------- */

/**
 * Mọi thay đổi chuông (thêm, sửa, bật tắt, xóa) đi qua đây.
 * Từ màn Hôm nay ([date] khác null): chỉ đổi hôm nay, không hỏi gì (xem [TodayEdit]); hỏi mật khẩu nếu tích "Sửa chuông của hôm nay".
 * Từ màn chương trình: sửa thẳng chương trình, hỏi mật khẩu theo loại chương trình.
 */
class BellSaver(private val ctx: Context, val gate: Gate, private val cs: CoroutineScope) {
    suspend fun submit(old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit, deleted: (Bell) -> Unit = {}, wide: Wide? = null) {
        val pid = (new ?: old)?.programId ?: return
        val p = AppDb.get(ctx).programs().get(pid) ?: return
        // Mục G (1.6b): ngày cuối của khóa có hai phần. Chuông mới sau giờ chuyển thì ghi vào chuông ngày thường của hôm đó;
        // chuông đang có mà dời qua giờ chuyển thì báo, vì sang phần kia nó sẽ không kêu.
        if (date != null && new != null && wide?.op == null) {
            val plan = vn.chuongthien.app.data.Plan.of(ctx, date)
            val back = plan.backFrom
            if (back != null) {
                val rest = plan.slots[1].day
                val late = new.hour * 60 + new.minute >= back
                val inCourse = pid == plan.main.program.id
                if (old == null && late && inCourse && !rest.none) return submit(null, new.copy(programId = rest.program.id, day = rest.day), date, done, deleted)
                if (late == inCourse) {
                    clash.value = tr("Ngày cuối của khóa: trước %s kêu theo khóa, từ %s theo chuông ngày thường. Chuông này đổi sang giờ đó thì sẽ không kêu.",
                        "Last day of the course: before %s the course's bells ring, from %s the everyday bells. At that time this bell would not ring.")
                        .let { it.format(vn.chuongthien.app.data.Courses.hhmm(back), vn.chuongthien.app.data.Courses.hhmm(back)) }
                    return
                }
            }
        }
        withContext(Dispatchers.Main) {
            when {
                // Bản 1.6: đổi cho nhiều ngày một lúc (đến hết khóa, cả khóa sau, mọi ngày cùng kiểu).
                wide != null -> {
                    val go = { runWide(p, old, new, date, done, wide) }
                    if (wide.days.isNotEmpty()) gate.requireProgram(p, programReason(), go)
                    else gate.require(if (wide.scope == vn.chuongthien.app.data.BellScope.ALL) listOf(Act.TODAY_BELLS, Act.TODAY_TO_SOURCE) else listOf(Act.TODAY_BELLS),
                        todayReason(), null, go)
                }
                // Bản riêng (khóa đang chạy, hoặc hôm nay của Chế độ mặc định đã sửa trước đó): ghi thẳng.
                date != null && p.runOf != null -> gate.requireToday(date, todayReason()) { run(done, deleted, pid) { BellOps.direct(ctx, old, new); old.takeIf { new == null } } }
                // Chế độ mặc định, lần sửa đầu của hôm nay: tạo bản riêng của hôm nay rồi ghi vào đó.
                date != null && !p.isCourse -> gate.requireToday(date, todayReason()) {
                    run(done, deleted, pid) {
                        val (o, n) = TodayEdit.toToday(ctx, p, date.toEpochDay(), old, new)
                        if (o != null || n != null) BellOps.direct(ctx, o, n)
                        o.takeIf { new == null }
                    }
                }
                else -> gate.requireProgram(p, programReason()) { run(done, deleted, pid) { BellOps.direct(ctx, old, new); old.takeIf { new == null } } }
            }
        }
    }

    private fun programReason() = tr("Mẫu khóa này đang khóa sửa. Nhập mã PIN để sửa chuông.",
        "This template is locked for editing. Enter the PIN to edit its bells.")

    private fun todayReason() = tr("Sửa chuông trên màn hình \"Hôm nay\" cần mã PIN.", "Changing bells on the \"Today\" screen needs the PIN.")

    /**
     * Mục 6 (bản 1.3.1, điểm 4): lần lưu vừa rồi làm hai khóa trùng chuông ở ngày chung nên không lưu; [BellSaverDialogs]
     * hiện câu này, màn sửa chuông vẫn mở để sửa lại.
     */
    val clash = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /** Chạy [op] (trả về dòng chuông vừa xóa, nếu là xóa), hẹn lại chuông, rồi báo [deleted] (để hiện Hoàn tác) và [done]. */
    private fun run(done: () -> Unit, deleted: (Bell) -> Unit, programId: Long, op: suspend () -> Bell?) {
        cs.launch(UiMain) {
            val gone = try {
                vn.chuongthien.app.data.Courses.checked(ctx) { op() }
            } catch (e: vn.chuongthien.app.data.Courses.ClashException) {
                clash.value = vn.chuongthien.app.data.Courses.bellMessage(e.clash, programId)
                return@launch
            }
            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            withContext(Dispatchers.Main) {
                gone?.let(deleted)
                done()
            }
        }
    }

    /** Đổi cho nhiều ngày: [scope] của [vn.chuongthien.app.data.BellScope], hoặc các ngày [days] cùng kiểu của một mẫu khóa. */
    class Wide(
        val scope: Int, val days: List<Int> = emptyList(),
        /** Bản 1.6b (mục R, AM): cách ghi riêng, chọn trong bảng hỏi sau khi bấm Lưu. */
        val op: (suspend () -> vn.chuongthien.app.data.BellScope.Result)? = null,
        val saved: (vn.chuongthien.app.data.BellScope.Result, vn.chuongthien.app.data.EditUndo.Snap) -> Unit = { _, _ -> },
    )

    private fun runWide(p: Program, old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit, w: Wide) {
        cs.launch(UiMain) {
            val r = try {
                val snap = vn.chuongthien.app.data.EditUndo.around(ctx, p.id, date?.toEpochDay())
                vn.chuongthien.app.data.Courses.checked(ctx) {
                    if (w.op != null) w.op.invoke()
                    else if (w.days.isNotEmpty()) vn.chuongthien.app.data.BellScope.applyDays(ctx, old, new, w.days)
                    else vn.chuongthien.app.data.BellScope.apply(ctx, old, new, w.scope)
                } to snap
            } catch (e: vn.chuongthien.app.data.Courses.ClashException) {
                clash.value = vn.chuongthien.app.data.Courses.bellMessage(e.clash, p.id)
                return@launch
            }
            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            withContext(Dispatchers.Main) { w.saved(r.first, r.second); done() }
        }
    }

    /** Gọi [submit] từ nơi không phải coroutine. */
    fun launch(old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit = {}, deleted: (Bell) -> Unit = {}, wide: Wide? = null) {
        cs.launch(UiMain) { submit(old, new, date, done, deleted, wide) }
    }
}

@Composable
fun rememberBellSaver(gate: Gate = rememberGate()): BellSaver {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember { BellSaver(ctx, gate, scope) }
}

/** Hộp thoại của [BellSaver] (mật khẩu); đặt một lần trong màn có dùng. */
@Composable
fun BellSaverDialogs(s: BellSaver) {
    GateDialog(s.gate)
    s.clash.collectAsState(UiMain).value?.let { m -> InfoDialog(m) { s.clash.value = null } }
}
