package vn.chuongthien.app.ui

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Output
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Prefs
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Tăng mỗi khi quay lại app, để đọc lại quyền và loa. */
@Composable
fun rememberResumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    return tick
}

/** Dòng loa sẽ phát, cập nhật khi cắm / rút dây hoặc nối / ngắt Bluetooth. */
@Composable
fun rememberOutputLine(): Pair<String, Boolean> {
    val ctx = LocalContext.current
    var devTick by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val am = ctx.getSystemService(AudioManager::class.java)
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) { devTick++ }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) { devTick++ }
        }
        am.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
        onDispose { am.unregisterAudioDeviceCallback(cb) }
    }
    val resume = rememberResumeTick()
    return remember(devTick, resume) {
        val p = Prefs(ctx)
        val t = Output.pick(ctx, p.externalOnly)
        when {
            t.external -> "Chuông sẽ phát qua ${t.label}" to false
            p.externalOnly -> "Chưa nối được loa Bluetooth. Chuông sẽ kêu ở loa điện thoại." to true
            else -> "Chuông sẽ phát ở loa điện thoại" to false
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(
    openDrawer: () -> Unit,
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
    onDuplicate: (Long) -> Unit,
    onOpenCheck: () -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val bells by db.bells().observeAll().collectAsState(initial = null)
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val resume = rememberResumeTick()
    val banners = remember(resume) { Checks.banners(ctx) }
    val (outputText, outputWarn) = rememberOutputLine()

    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(20_000)
        }
    }
    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(bells, now) { next = Scheduler.computeNext(ctx) }

    var menuFor by remember { mutableStateOf<Bell?>(null) }
    var deleteAsk by remember { mutableStateOf<Bell?>(null) }

    Scaffold(
        topBar = {
            TopBar("Hôm nay · " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), openDrawer)
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Filled.Add, "Thêm chuông") }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(banners, key = { "b" + it.kind }) { b ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.padding(end = 10.dp, top = 2.dp))
                            Text(b.text, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { Checks.open(ctx, b.kind) }) { Text(b.button, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            item(key = "out") {
                Row(
                    Modifier.fillMaxWidth()
                        .background(
                            if (outputWarn) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        outputText,
                        color = if (outputWarn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (outputWarn) FontWeight.Medium else FontWeight.Normal,
                    )
                }
            }
            item(key = "next") {
                val n = next
                if (n != null) {
                    val mins = ((n.at - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)
                    val left = if (mins >= 60) "${mins / 60} giờ ${mins % 60} phút" else "$mins phút"
                    Text(
                        "Chuông kế tiếp: ${Scheduler.hhmm(n.at)} ${n.bell?.name ?: Scheduler.TEST_NAME} · còn $left",
                        color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
            val list = bells
            if (list != null && list.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Chưa có chuông nào. Bấm nút + để thêm chuông.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 32.dp),
                    )
                }
            }
            items(list.orEmpty(), key = { it.id }) { b ->
                val past = LocalTime.of(b.hour, b.minute) < now
                val rName = ringtones.firstOrNull { it.id == b.ringtoneId }?.name ?: "1 tiếng chuông"
                Box {
                    Card(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = { onEdit(b.id) },
                            onLongClick = { menuFor = b },
                        ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        "%02d:%02d".format(b.hour, b.minute), fontSize = 24.sp, fontWeight = FontWeight.Medium,
                                        color = if (!b.enabled || past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(b.name, fontSize = 18.sp, color = if (b.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    rName + if (!b.enabled) " · Đang tắt" else if (past) " · Đã qua giờ hôm nay" else "",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                                )
                            }
                            Switch(checked = b.enabled, onCheckedChange = { on ->
                                scope.launch {
                                    db.bells().update(b.copy(enabled = on))
                                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                                }
                            })
                        }
                    }
                    DropdownMenu(expanded = menuFor?.id == b.id, onDismissRequest = { menuFor = null }) {
                        DropdownMenuItem(text = { Text("Sửa") }, onClick = { menuFor = null; onEdit(b.id) })
                        DropdownMenuItem(text = { Text("Nhân bản") }, onClick = { menuFor = null; onDuplicate(b.id) })
                        DropdownMenuItem(text = { Text("Xóa") }, onClick = { menuFor = null; deleteAsk = b })
                    }
                }
            }
            if (banners.isNotEmpty()) {
                item(key = "checklink") {
                    TextButton(onClick = onOpenCheck) { Text("Xem màn Kiểm tra độ tin cậy") }
                }
            }
        }
    }

    deleteAsk?.let { b ->
        AlertDialog(
            onDismissRequest = { deleteAsk = null },
            title = { Text("Xóa chuông ${"%02d:%02d".format(b.hour, b.minute)} ${b.name}?") },
            text = { Text("Chuông này sẽ không kêu nữa.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteAsk = null
                    scope.launch {
                        db.bells().delete(b)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    }
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteAsk = null }) { Text("Không xóa") } },
        )
    }
}
