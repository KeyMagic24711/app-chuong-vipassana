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
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr
import vn.chuongthien.app.data.Program
import java.time.LocalDate

/* ---------- Mật khẩu quản trị ---------- */

/**
 * Hỏi mật khẩu quản trị trước một việc. Đã mở khóa trong 10 phút, hoặc bật Sửa nhanh trong Quản trị, thì làm luôn.
 * Tắt "Hỏi mật khẩu quản trị" thì hộp thoại chỉ cần gõ chữ XAC NHAN.
 */
class Gate(private val ctx: Context) {
    var pending by mutableStateOf<Pair<String, () -> Unit>?>(null)
        private set

    fun require(reason: String, action: () -> Unit) {
        if (Admin.unlocked() || Prefs(ctx).quickEdit) action() else pending = reason to action
    }

    fun clear() { pending = null }
}

@Composable
fun rememberGate(): Gate {
    val ctx = LocalContext.current
    return remember { Gate(ctx) }
}

/** Chữ xác nhận khi không hỏi mật khẩu: không cần dấu, hoa thường đều được. */
fun isConfirmWord(s: String): Boolean =
    java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
        .replace('đ', 'd').replace('Đ', 'D').trim().uppercase().replace(Regex("\\s+"), " ") == "XAC NHAN"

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
    val typed = remember { !Admin.asks(ctx) }
    if (typed) {
        var word by remember { mutableStateOf("") }
        AppDialog(
            title = tr("Xác nhận", "Confirm"), onDismiss = onDismiss,
            confirm = tr("Xác nhận", "Confirm"), confirmEnabled = isConfirmWord(word), onConfirm = onOk,
        ) {
            Muted(reason)
            Text(tr("Gõ XAC NHAN vào ô dưới để tiếp tục:", "Type XAC NHAN below to continue:"), color = pal.ink, fontSize = 14.sp)
            OutlinedTextField(value = word, onValueChange = { word = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                trailingIcon = { if (isConfirmWord(word)) Icon(Ico.Check, null, tint = pal.ok) })
            Muted(tr("Không cần dấu, chữ hoa hay chữ thường đều được.", "No accents needed, any letter case."), size = 12)
        }
        return
    }
    val needSet = remember { !Admin.hasPassword(ctx) }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.surface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        title = { Text(if (needSet) tr("Đặt mật khẩu quản trị", "Set the admin password") else tr("Nhập mật khẩu quản trị", "Admin password"), color = pal.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(reason)
                if (needSet) Text(
                    tr("Máy này chưa có mật khẩu quản trị. Đặt mật khẩu để dùng cho các việc như dừng khóa, đổi ngày, sửa chương trình khóa thiền, nhập file sao lưu.",
                        "This phone has no admin password yet. Set one for stopping a course, changing the day, editing course programs and importing backups."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                )
                PwField(pw, { pw = it; error = null }, if (needSet) tr("Mật khẩu mới", "New password") else tr("Mật khẩu", "Password"))
                if (needSet) PwField(pw2, { pw2 = it; error = null }, tr("Nhập lại mật khẩu", "Repeat password"))
                if (!needSet) Muted(tr("Mở khóa sửa trong 10 phút, không phải nhập lại.", "Unlocks editing for 10 minutes."), size = 12)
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
                scope.launch {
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
fun Confirm2Dialog(title: String, line: String, note: String, confirm: String = tr("Lưu thay đổi", "Save changes"), onBack: () -> Unit, onOk: () -> Unit) {
    AppDialog(
        title = title, kicker = tr("XÁC NHẬN LẦN 2", "CONFIRM AGAIN"), onDismiss = onBack, dismiss = tr("Quay lại", "Back"),
        confirm = confirm, onConfirm = onOk,
    ) {
        if (line.isNotEmpty()) Text(line, color = pal.ink, fontWeight = FontWeight.Medium)
        Muted(note)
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
        when {
            // Sửa nhanh: chỉ đổi khóa đang chạy, không hỏi lại, không lưu vào chương trình gốc.
            p.runOf != null && Prefs(ctx).quickEdit -> { BellOps.direct(ctx, old, new); finish(job) }
            p.runOf != null -> scope = job
            p.isCourse -> gate.require(tr("Chương trình ${p.label} đã bật Khóa thiền nên cần mật khẩu để sửa.", "${p.label} is a course program, so editing needs the admin password.")) { run(job) { BellOps.direct(ctx, old, new) } }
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
        j.new == null -> tr("Xóa", "Delete")
        j.old == null -> tr("Thêm", "Add")
        else -> tr("Lưu", "Save")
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
        val origName = remember(p.runOf) { mutableStateOf("") }
        LaunchedEffect(p.runOf) { origName.value = p.runOf?.let { AppDb.get(ctx).programs().get(it)?.label }.orEmpty() }
        val dayName = p.dayName(b.day)
        ScopeDialog(
            title = tr("${s.verb(j)} chuông ${s.line(j)} cho", "${s.verb(j)} bell ${s.line(j)} for"),
            options = listOf(
                tr("Riêng khóa đang chạy", "Only the running course") to
                    tr("$dayName. Chương trình gốc ${origName.value} không đổi.", "$dayName. The original program ${origName.value} stays the same."),
                tr("Cả chương trình gốc", "Also the original program") to
                    tr("$dayName của ${origName.value}. Các khóa sau dùng chương trình này cũng đổi theo. Cần mật khẩu.",
                        "$dayName of ${origName.value}. Later courses using it change too. Needs the password."),
            ),
            onDismiss = { s.scope = null },
        ) { i ->
            s.scope = null
            if (i == 0) s.confirm = j
            else s.gate.require(tr("Sửa chương trình gốc ${origName.value} cần mật khẩu.", "Editing the original program needs the password.")) {
                s.run(j) { BellOps.runAndOriginal(ctx, p, j.old, j.new) }
            }
        }
    }
    s.confirm?.let { j ->
        val b = j.new ?: j.old!!
        val what = when {
            j.new == null -> tr("Xóa chuông khỏi khóa đang chạy?", "Delete the bell from the running course?")
            j.old == null -> tr("Thêm chuông vào khóa đang chạy?", "Add the bell to the running course?")
            else -> tr("Sửa chuông trong khóa đang chạy?", "Change the bell in the running course?")
        }
        Confirm2Dialog(
            title = what,
            line = s.line(j),
            note = tr("${j.program.dayName(b.day)} của khóa. Khóa đang chạy nên mọi thay đổi cần xác nhận hai lần.",
                "${j.program.dayName(b.day)} of the course. The course is running, so every change is confirmed twice."),
            onBack = { s.confirm = null },
        ) {
            s.confirm = null
            s.run(j) { BellOps.direct(ctx, j.old, j.new) }
        }
    }
}
