package vn.chuongthien.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBellScreen(target: EditTarget, onDone: () -> Unit, onDuplicate: (Long) -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val scope = rememberCoroutineScope()
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val ringing by RingService.state.collectAsState()

    var loaded by remember(target) { mutableStateOf(false) }
    var hour by remember(target) { mutableIntStateOf(4) }
    var minute by remember(target) { mutableIntStateOf(0) }
    var name by remember(target) { mutableStateOf("") }
    var ringtoneId by remember(target) { mutableLongStateOf(0L) }
    var enabled by remember(target) { mutableStateOf(true) }
    var original by remember(target) { mutableStateOf<Bell?>(null) }
    var programId by remember(target) { mutableLongStateOf(target.programId) }
    var day by remember(target) { mutableIntStateOf(target.day) }

    LaunchedEffect(target) {
        val src = when {
            target.bellId > 0 -> db.bells().get(target.bellId)
            target.copyOf > 0 -> db.bells().get(target.copyOf)
            else -> null
        }
        if (src != null) {
            var h = src.hour
            var m = src.minute
            if (target.copyOf > 0) {
                val t = (h * 60 + m + 30) % (24 * 60)
                h = t / 60; m = t % 60
            }
            hour = h; minute = m; name = src.name; ringtoneId = src.ringtoneId; enabled = src.enabled
            programId = src.programId; day = src.day
            if (target.bellId > 0) original = src
        } else {
            ringtoneId = db.ringtones().all().firstOrNull()?.id ?: 0L
        }
        loaded = true
    }

    var showTime by remember { mutableStateOf(false) }
    var showRingtones by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { if (RingService.state.value?.preview == true) RingService.stop(ctx) }
    }

    val title = when {
        target.bellId > 0 -> "Sửa chuông"
        target.copyOf > 0 -> "Nhân bản chuông"
        else -> "Thêm chuông"
    }

    Scaffold(
        topBar = {
            TopBar(title, onBack = onDone) {
                if (original != null) {
                    Box {
                        IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreVert, "Thêm thao tác") }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(text = { Text("Nhân bản") }, onClick = { showMenu = false; onDuplicate(target.bellId) })
                            DropdownMenuItem(text = { Text("Xóa") }, onClick = { showMenu = false; askDelete = true })
                        }
                    }
                }
            }
        },
    ) { pad ->
        if (!loaded) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Giờ chuông", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "%02d:%02d".format(hour, minute),
                fontSize = 48.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { showTime = true },
            )
            OutlinedButton(onClick = { showTime = true }) { Text("Đổi giờ") }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text("Tên chuông") },
                placeholder = { Text("Ví dụ: Thức dậy, Thiền nhóm") },
                isError = nameError,
                supportingText = { if (nameError) Text("Cần nhập tên chuông") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Nhạc chuông", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box {
                OutlinedCard(Modifier.fillMaxWidth().clickable { showRingtones = true }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ringtones.firstOrNull { it.id == ringtoneId }?.name ?: "Chọn nhạc chuông", Modifier.weight(1f))
                        Icon(Icons.Filled.ArrowDropDown, null)
                    }
                }
                DropdownMenu(expanded = showRingtones, onDismissRequest = { showRingtones = false }) {
                    ringtones.forEach { r ->
                        DropdownMenuItem(text = { Text(r.name) }, onClick = { ringtoneId = r.id; showRingtones = false })
                    }
                }
            }

            val previewing = ringing?.preview == true
            Button(
                onClick = { if (previewing) RingService.stop(ctx) else RingService.preview(ctx, ringtoneId) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) {
                if (!previewing) Icon(Icons.Filled.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text(if (previewing) "Dừng phát thử" else "Phát thử")
            }
            if (previewing) Text("Đang phát qua ${ringing?.output}", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bật chuông này", Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (name.isBlank()) { nameError = true; return@Button }
                    scope.launch {
                        val b = Bell(
                            id = original?.id ?: 0, hour = hour, minute = minute,
                            name = name.trim(), ringtoneId = ringtoneId, enabled = enabled,
                            programId = programId, day = day,
                        )
                        if (original != null) db.bells().update(b) else db.bells().insert(b)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Lưu") }
        }
    }

    if (showTime) {
        val st = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            title = { Text("Chọn giờ chuông") },
            text = { TimePicker(state = st) },
            confirmButton = { TextButton(onClick = { hour = st.hour; minute = st.minute; showTime = false }) { Text("Chọn") } },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Hủy") } },
        )
    }

    if (askDelete) {
        val b = original
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Xóa chuông ${"%02d:%02d".format(hour, minute)} $name?") },
            text = { Text("Chuông này sẽ không kêu nữa.") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    if (b != null) scope.launch {
                        db.bells().delete(b)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        onDone()
                    }
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Không xóa") } },
        )
    }
}
