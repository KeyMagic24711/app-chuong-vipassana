@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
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
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.BellOps
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Program
import java.time.LocalDate

/* ---------- Mật khẩu quản trị ---------- */

/** Hỏi mật khẩu quản trị trước một việc. Đã mở khóa trong 10 phút thì làm luôn. Tắt Hỏi mật khẩu thì hỏi gõ chữ XAC NHAN. */
class Gate {
    var pending by mutableStateOf<Pair<String, () -> Unit>?>(null)
        private set

    fun require(reason: String, action: () -> Unit) {
        if (Admin.unlocked()) action() else pending = reason to action
    }

    fun clear() { pending = null }
}

@Composable
fun rememberGate(): Gate = remember { Gate() }

@Composable
fun GateDialog(gate: Gate) {
    val (reason, action) = gate.pending ?: return
    val ctx = LocalContext.current
    if (Admin.ask(ctx)) PasswordDialog(reason, onDismiss = { gate.clear() }, onOk = { gate.clear(); action() })
    else TypedConfirmDialog(reason, onDismiss = { gate.clear() }, onOk = { gate.clear(); action() })
}

/** Mockup 20a: ô gõ chữ XAC NHAN, nút chỉ bấm được khi gõ đúng. */
@Composable
fun TypedField(value: String, onChange: (String) -> Unit, verb: String = "tiếp tục") {
    Text(
        androidx.compose.ui.text.buildAnnotatedString {
            append("Gõ ")
            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
            append("XAC NHAN")
            pop()
            append(" vào ô dưới để $verb:")
        },
        fontSize = 14.sp, color = Tok.ink,
    )
    MText(
        value, onChange,
        trailing = { if (Admin.typedOk(value)) Icon(Ic.Check, null, Modifier.size(18.dp), tint = Tok.ok) },
    )
    Mut("Không cần dấu, chữ hoa hay chữ thường đều được.", size = 12f)
}

/** Khi đã tắt Hỏi mật khẩu quản trị: việc trước cần mật khẩu giờ chỉ cần gõ XAC NHAN. */
@Composable
fun TypedConfirmDialog(reason: String, onDismiss: () -> Unit, onOk: () -> Unit) {
    var typed by remember { mutableStateOf("") }
    MDialog(
        onDismiss = onDismiss,
        title = "Xác nhận để tiếp tục",
        kick = "XÁC NHẬN LẦN 2",
        buttons = {
            PBtn("Quay lại", onDismiss, kind = BK.GHOST)
            PBtn("Tiếp tục", onOk, enabled = Admin.typedOk(typed))
        },
    ) {
        Mut(reason.replace("cần mật khẩu", "cần xác nhận"), size = 14f)
        TypedField(typed, { typed = it })
    }
}

/**
 * Mockup 33 (nhập mật khẩu) và 26 (máy chưa có mật khẩu thì đặt mật khẩu lần đầu).
 */
@Composable
fun PasswordDialog(reason: String, onDismiss: () -> Unit, onOk: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val needSet = remember { !Admin.hasPassword(ctx) }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val kb = KeyboardOptions(keyboardType = KeyboardType.Password)
    val ok = {
        var go = true
        if (needSet) {
            when {
                pw.length < 4 -> { error = "Mật khẩu cần ít nhất 4 ký tự"; go = false }
                pw != pw2 -> { error = "Hai lần nhập chưa giống nhau"; go = false }
            }
        }
        if (go) {
            busy = true
            scope.launch {
                val good = withContext(Dispatchers.Default) {
                    if (needSet) { Admin.set(ctx, pw); true } else Admin.verify(ctx, pw)
                }
                busy = false
                if (good) onOk() else error = "Mật khẩu không đúng"
            }
        }
    }
    MDialog(
        onDismiss = onDismiss,
        title = if (needSet) "Đặt mật khẩu quản trị" else "Nhập mật khẩu quản trị",
        buttons = {
            PBtn("Hủy", onDismiss, kind = BK.GHOST)
            PBtn(
                if (busy) "Đang kiểm tra…" else if (needSet) "Xác nhận" else "Mở khóa",
                ok, enabled = !busy && pw.isNotEmpty(),
            )
        },
    ) {
        Mut(reason, size = 14f)
        if (needSet) {
            Mut(
                "Máy này chưa có mật khẩu quản trị. Đặt mật khẩu để dùng cho các việc như dừng khóa, đổi ngày, sửa chương trình khóa thiền, nhập file sao lưu.",
                size = 14f,
            )
            MText(pw, { pw = it; error = null }, placeholder = "Mật khẩu mới", password = true, keyboard = kb, error = error != null)
            MText(pw2, { pw2 = it; error = null }, placeholder = "Nhập lại mật khẩu", password = true, keyboard = kb, error = error != null)
        } else {
            MField("Mật khẩu") {
                MText(pw, { pw = it; error = null }, password = true, keyboard = kb, error = error != null)
            }
        }
        error?.let { Text(it, fontSize = 12.5.sp, color = Tok.danger) }
        if (!needSet) Mut("Mở khóa sửa trong 10 phút, không phải nhập lại.", size = 12f)
    }
}

@Composable
fun PwField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = modifier,
    )
}

/* ---------- Xác nhận lần 2 ---------- */

@Composable
fun Confirm2Dialog(title: String, line: String, note: String, confirm: String = "Lưu thay đổi", danger: Boolean = false, onBack: () -> Unit, onOk: () -> Unit) {
    val ctx = LocalContext.current
    val typedMode = remember { !Admin.ask(ctx) }
    var typed by remember { mutableStateOf("") }
    MDialog(
        onDismiss = onBack,
        title = title,
        kick = "XÁC NHẬN LẦN 2",
        buttons = {
            PBtn("Quay lại", onBack, kind = BK.GHOST)
            PBtn(confirm, onOk, kind = if (danger) BK.DANGER else BK.PRIMARY, enabled = !typedMode || Admin.typedOk(typed))
        },
    ) {
        if (line.isNotEmpty()) Text(line, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Tok.ink)
        Mut(note)
        if (typedMode) TypedField(typed, { typed = it }, confirm.lowercase())
    }
}

/** Hộp chọn một trong hai phạm vi. */
@Composable
fun ScopeDialog(
    title: String,
    options: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    var sel by remember { mutableIntStateOf(0) }
    MDialog(
        onDismiss = onDismiss,
        title = title,
        buttons = {
            PBtn("Hủy", onDismiss, kind = BK.GHOST)
            PBtn("Tiếp tục", { onPick(sel) })
        },
    ) {
        options.forEachIndexed { i, (head, sub) -> OptRow(head, sub, sel == i) { sel = i } }
    }
}

/* ---------- Lưu chuông theo phạm vi ---------- */

/**
 * Mọi thay đổi chuông (thêm, sửa, bật tắt, xóa) đi qua đây để hỏi đúng phạm vi:
 * khóa đang chạy hỏi riêng khóa hay cả chương trình gốc, Chế độ mặc định xem từ Hôm nay hỏi chỉ ngày đó hay mọi ngày,
 * chương trình khóa thiền gốc cần mật khẩu.
 */
class BellSaver(private val ctx: Context, val gate: Gate, private val cs: CoroutineScope) {
    /** old null là thêm, new null là xóa */
    data class Job(val old: Bell?, val new: Bell?, val program: Program, val date: LocalDate?, val done: () -> Unit)

    var scope by mutableStateOf<Job?>(null)
    var confirm by mutableStateOf<Job?>(null)

    suspend fun submit(old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit) {
        val pid = (new ?: old)?.programId ?: return
        val p = AppDb.get(ctx).programs().get(pid) ?: return
        val job = Job(old, new, p, date, done)
        when {
            p.runOf != null && vn.chuongthien.app.data.Prefs(ctx).quickEdit -> { BellOps.direct(ctx, old, new); finish(job) }
            p.runOf != null -> scope = job
            p.forDay != null -> { BellOps.direct(ctx, old, new); finish(job) }
            p.isShared -> { BellOps.direct(ctx, old, new); finish(job) }
            p.isCourse -> gate.require("Chương trình ${p.name} đã bật Khóa thiền nên cần mật khẩu để sửa.") { run(job) { BellOps.direct(ctx, old, new) } }
            date != null && Plan.defaultProgram(ctx)?.id == p.id -> scope = job
            else -> { BellOps.direct(ctx, old, new); finish(job) }
        }
    }

    fun run(job: Job, op: suspend () -> Unit) {
        cs.launch { op(); finish(job) }
    }

    /** Gọi [submit] từ nơi không phải coroutine. */
    fun launch(old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit = {}) {
        cs.launch { submit(old, new, date, done) }
    }

    private suspend fun finish(job: Job) {
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        withContext(Dispatchers.Main) { job.done() }
    }

    fun verb(j: Job) = when {
        j.new == null -> "Xóa"
        j.old == null -> "Thêm"
        else -> "Lưu"
    }

    fun line(j: Job): String {
        val b = j.new ?: j.old ?: return ""
        return "${b.hhmm()} · ${b.name}"
    }
}

@Composable
fun rememberBellSaver(gate: Gate = rememberGate()): BellSaver {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember { BellSaver(ctx, gate, scope) }
}

/** Các hộp thoại của [BellSaver]; đặt một lần trong màn có dùng. */
@Composable
fun BellSaverDialogs(s: BellSaver) {
    val ctx = LocalContext.current
    GateDialog(s.gate)
    s.scope?.let { j ->
        val b = j.new ?: j.old!!
        val p = j.program
        if (p.runOf != null) {
            val date = j.date ?: LocalDate.now()
            val origName = remember(p.runOf) { mutableStateOf("") }
            LaunchedEffect(p.runOf) { origName.value = AppDb.get(ctx).programs().get(p.runOf!!)?.name ?: "" }
            val dayText = "Ngày ${p.num(b.day)}" + if (j.date != null) ", ${weekday(date)} ${Courses.dm(date.toEpochDay())}" else ""
            ScopeDialog(
                title = "${s.verb(j)} chuông ${s.line(j)} cho",
                options = listOf(
                    "Riêng khóa đang chạy" to "$dayText. Chương trình gốc ${origName.value} không đổi.",
                    "Cả chương trình gốc" to "Ngày ${p.num(b.day)} của ${origName.value}. Các khóa sau dùng chương trình này cũng đổi theo. Cần mật khẩu.",
                ),
                onDismiss = { s.scope = null },
            ) { i ->
                s.scope = null
                if (i == 0) s.confirm = j
                else s.gate.require("Sửa chương trình gốc ${origName.value} cần mật khẩu.") {
                    s.run(j) { BellOps.runAndOriginal(ctx, p, j.old, j.new) }
                }
            }
        } else {
            val date = j.date ?: LocalDate.now()
            ScopeDialog(
                title = "${s.verb(j)} chuông ${s.line(j)} cho",
                options = listOf(
                    "Chỉ ngày ${Courses.dm(date.toEpochDay())}" to "${weekday(date)} ${Courses.dm(date.toEpochDay())}. Các ngày khác của ${p.name} không đổi.",
                    "Mọi ngày" to "Đổi trong ${p.name}, áp dụng cho mọi ngày không có khóa thiền.",
                ),
                onDismiss = { s.scope = null },
            ) { i ->
                s.scope = null
                if (i == 0) s.run(j) { BellOps.onlyDay(ctx, date.toEpochDay(), j.old, j.new) }
                else s.run(j) { BellOps.direct(ctx, j.old, j.new) }
            }
        }
    }
    s.confirm?.let { j ->
        val b = j.new ?: j.old!!
        val what = when { j.new == null -> "Xóa chuông khỏi"; j.old == null -> "Thêm chuông vào"; else -> "Sửa chuông trong" }
        Confirm2Dialog(
            title = "$what khóa đang chạy?",
            line = s.line(j),
            note = "Ngày ${j.program.num(b.day)} của khóa. Khóa đang chạy nên mọi thay đổi cần xác nhận hai lần.",
            confirm = if (j.new == null) "Xóa chuông" else "Lưu thay đổi",
            danger = j.new == null,
            onBack = { s.confirm = null },
        ) {
            s.confirm = null
            s.run(j) { BellOps.direct(ctx, j.old, j.new) }
        }
    }
}
