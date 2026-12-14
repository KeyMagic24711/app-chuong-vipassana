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
 * Hỏi trước một việc nếu việc đó được tích trong Quản trị › Thao tác cần mật khẩu (xem [Lock.ask]).
 * Không tích thì làm luôn; tắt "Hỏi mật khẩu quản trị" thì chỉ cần gõ chữ XAC NHAN.
 */
class Gate(private val ctx: Context) {
    var pending by mutableStateOf<Pair<String, () -> Unit>?>(null)
        private set

    fun require(act: Act, reason: String, action: () -> Unit) = require(listOf(act), reason, action)

    /** Hỏi nếu có ít nhất một việc trong [acts] được tích. */
    fun require(acts: Collection<Act>, reason: String, action: () -> Unit) {
        val p = Prefs(ctx)
        if (Lock.ask(p.locked, acts, p.askPassword, Admin.unlocked()) == Lock.Ask.NONE) action() else pending = reason to action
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

/**
 * Ô nhập mật khẩu. Máy chưa có mật khẩu (bản dựng không kèm mật khẩu mặc định) thì cho đặt mật khẩu mới.
 * [always]: luôn hỏi mật khẩu thật (mở Quản trị), kể cả khi đã tắt "Hỏi mật khẩu quản trị".
 */
@Composable
fun PasswordDialog(reason: String, onDismiss: () -> Unit, always: Boolean = false, onOk: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val typed = remember { !always && !Admin.asks(ctx) }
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
                if (!needSet) Row(verticalAlignment = Alignment.CenterVertically) {
                    Muted(tr("Mở khóa sửa trong 10 phút, không phải nhập lại.", "Unlocks editing for 10 minutes."), size = 12, modifier = Modifier.weight(1f))
                    HelpButton(tr("Quên mật khẩu", "Forgotten password"), forgotHelp())
                }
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

/** Lời giải thích khi quên mật khẩu quản trị (không có lối tắt bỏ qua mật khẩu). */
fun forgotHelp() = tr(
    "Quên mật khẩu: hỏi người quản trị app. Nếu không ai nhớ: vào Cài đặt của Android › Ứng dụng › Chuông Thiền › Bộ nhớ › Xóa dữ liệu. App trở về như mới cài, mật khẩu về mật khẩu mặc định của bản cài (người phát hành app biết). Sau đó vào Cài đặt › Sao lưu và khôi phục, nhập lại file sao lưu gần nhất (dùng mật khẩu mặc định) để lấy lại chương trình, lịch khóa và cài đặt. File sao lưu không chứa mật khẩu.",
    "Forgot the password: ask the app's administrator. If nobody remembers it: open Android Settings › Apps › Chuông Thiền › Storage › Clear data. The app returns to a fresh install and the password to the build's default password (known to whoever released the app). Then open Settings › Backup and restore and import the latest backup (using the default password) to get programs, courses and settings back. Backups do not contain the password.",
)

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
                date != null && p.runOf != null -> gate.require(Act.TODAY_BELLS, todayReason()) { run(done, deleted) { BellOps.direct(ctx, old, new); old.takeIf { new == null } } }
                // Chế độ mặc định, lần sửa đầu của hôm nay: tạo bản riêng của hôm nay rồi ghi vào đó.
                date != null && !p.isCourse -> gate.require(Act.TODAY_BELLS, todayReason()) {
                    run(done, deleted) {
                        val (o, n) = TodayEdit.toToday(ctx, p, date.toEpochDay(), old, new)
                        if (o != null || n != null) BellOps.direct(ctx, o, n)
                        o.takeIf { new == null }
                    }
                }
                else -> gate.require(
                    Act.editProgram(p.isCourse),
                    if (p.isCourse) tr("Chương trình Khóa thiền cần mật khẩu để sửa.", "Editing a course program needs the admin password.")
                    else tr("Sửa chuông của chương trình cần mật khẩu quản trị.", "Editing a program's bells needs the admin password."),
                ) { run(done, deleted) { BellOps.direct(ctx, old, new); old.takeIf { new == null } } }
            }
        }
    }

    private fun todayReason() = tr("Sửa chuông của hôm nay cần mật khẩu quản trị.", "Changing today's bells needs the admin password.")

    /** Chạy [op] (trả về dòng chuông vừa xóa, nếu là xóa), hẹn lại chuông, rồi báo [deleted] (để hiện Hoàn tác) và [done]. */
    private fun run(done: () -> Unit, deleted: (Bell) -> Unit, op: suspend () -> Bell?) {
        cs.launch {
            val gone = op()
            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            withContext(Dispatchers.Main) {
                gone?.let(deleted)
                done()
            }
        }
    }

    /** Gọi [submit] từ nơi không phải coroutine. */
    fun launch(old: Bell?, new: Bell?, date: LocalDate?, done: () -> Unit = {}, deleted: (Bell) -> Unit = {}) {
        cs.launch { submit(old, new, date, done, deleted) }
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
fun BellSaverDialogs(s: BellSaver) = GateDialog(s.gate)
