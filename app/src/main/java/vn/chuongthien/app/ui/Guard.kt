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
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Program
import java.time.LocalDate

/* ---------- Mật khẩu quản trị ---------- */

/** Hỏi mật khẩu quản trị trước một việc. Đã mở khóa trong 10 phút thì làm luôn. */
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
    PasswordDialog(reason, onDismiss = { gate.clear() }, onOk = { gate.clear(); action() })
}

/** Ô nhập mật khẩu. Máy chưa có mật khẩu (bản dựng không kèm mật khẩu mặc định) thì cho đặt mật khẩu mới. */
@Composable
fun PasswordDialog(reason: String, onDismiss: () -> Unit, onOk: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val needSet = remember { !Admin.hasPassword(ctx) }
    val askPw = remember { Prefs(ctx).askAdminPassword }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (needSet) "Đặt mật khẩu quản trị" else "Mật khẩu quản trị") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(reason)
                if (needSet) Text(
                    "Máy này chưa có mật khẩu quản trị. Đặt mật khẩu để dùng cho các việc như dừng khóa, đổi ngày, sửa chương trình khóa thiền, nhập file sao lưu.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                )
                PwField(pw, { pw = it; error = null }, if (needSet) "Mật khẩu mới" else if (askPw) "Mật khẩu" else "Gõ XAC NHAN")
                if (needSet) PwField(pw2, { pw2 = it; error = null }, "Nhập lại mật khẩu")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && pw.isNotEmpty(), onClick = {
                if (needSet) {
                    when {
                        pw.length < 4 -> { error = "Mật khẩu cần ít nhất 4 ký tự"; return@TextButton }
                        pw != pw2 -> { error = "Hai lần nhập không giống nhau"; return@TextButton }
                    }
                }
                busy = true
                scope.launch {
                    val ok = withContext(Dispatchers.Default) {
                        if (needSet) { Admin.set(ctx, pw); true } else Admin.verify(ctx, pw)
                    }
                    busy = false
                    if (ok) onOk() else error = if (askPw) "Mật khẩu không đúng" else "Cần gõ đúng chữ XAC NHAN"
                }
            }) { Text(if (busy) "Đang kiểm tra…" else "Xác nhận") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
    )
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
fun Confirm2Dialog(title: String, line: String, note: String, confirm: String = "Lưu thay đổi", onBack: () -> Unit, onOk: () -> Unit) {
    AlertDialog(
        onDismissRequest = onBack,
        title = {
            Column {
                Text("XÁC NHẬN LẦN 2", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                Text(title)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (line.isNotEmpty()) Text(line, fontWeight = FontWeight.Medium)
                Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = onOk) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onBack) { Text("Quay lại") } },
    )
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { i, (head, sub) ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = sel == i, onClick = { sel = i }).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(selected = sel == i, onClick = { sel = i })
                        Column(Modifier.padding(start = 4.dp, top = 10.dp)) {
                            Text(head, fontWeight = FontWeight.Medium)
                            Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onPick(sel) }) { Text("Tiếp tục") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
    )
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
        if (Prefs(ctx).quickEdit && date != null && p.runOf != null) {
            BellOps.direct(ctx, old, new)
            finish(job)
            return
        }
        when {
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
            onBack = { s.confirm = null },
        ) {
            s.confirm = null
            s.run(j) { BellOps.direct(ctx, j.old, j.new) }
        }
    }
}
