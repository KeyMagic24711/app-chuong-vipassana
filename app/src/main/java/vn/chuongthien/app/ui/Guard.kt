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
        val scope = Session.Scope.program(p.id)
        if (Lock.askProgram(p.protect, s.askPassword, Session.open(scope)) == Lock.Ask.NONE) action() else pending = Pending(reason, Session.note(scope), scope, action)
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
                Text(reason)
                if (needSet) Text(
                    tr("Máy chưa có mật khẩu. Hãy đặt mật khẩu để bảo vệ các thao tác như dừng khóa, đổi ngày, sửa chương trình, nhập file sao lưu.",
                        "This phone has no password yet. Set one to protect actions such as stopping a course, changing the day, editing programs and importing backups."),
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
    suspend fun submit(old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit, deleted: (Bell) -> Unit = {}) {
        val pid = (new ?: old)?.programId ?: return
        val p = AppDb.get(ctx).programs().get(pid) ?: return
        withContext(Dispatchers.Main) {
            when {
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

    private fun programReason() = tr("Chương trình này được bảo vệ bằng mật khẩu. Nhập mật khẩu để sửa chuông.",
        "This program is password protected. Enter the password to edit its bells.")

    private fun todayReason() = tr("Sửa chuông trên màn hình \"Hôm nay\" cần mật khẩu.", "Changing bells on the \"Today\" screen needs the password.")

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

    /** Gọi [submit] từ nơi không phải coroutine. */
    fun launch(old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit = {}, deleted: (Bell) -> Unit = {}) {
        cs.launch(UiMain) { submit(old, new, date, done, deleted) }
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
