package vn.chuongthien.app.ui

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Output
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Plan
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

@Composable
fun TodayScreen(
    openDrawer: () -> Unit,
    onEdit: (Long) -> Unit,
    onAdd: (programId: Long, day: Int) -> Unit,
    onDuplicate: (Long) -> Unit,
    onOpenCheck: () -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val programs by db.programs().observeAll().collectAsState(initial = emptyList())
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
    /** Ngày đang xem, tính từ hôm nay */
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val date = LocalDate.now().plusDays(offset.toLong())
    var plan by remember { mutableStateOf<Plan.Day?>(null) }
    LaunchedEffect(offset, resume, programs) { plan = Plan.on(ctx, date) }
    val pl = plan
    val bells by remember(pl?.program?.id, pl?.day) {
        if (pl == null) flowOf(null) else db.bells().observeDay(pl.program.id, pl.day)
    }.collectAsState(initial = null)

    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(bells, now) { next = Scheduler.computeNext(ctx) }

    var deleteAsk by remember { mutableStateOf<Bell?>(null) }

    Scaffold(
        topBar = { TopBar("Hôm nay", openDrawer) },
        floatingActionButton = {
            if (pl != null) FloatingActionButton(onClick = { onAdd(pl.program.id, pl.day) }) { Icon(Icons.Filled.Add, "Thêm chuông") }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "head") { Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { offset-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Xem ngày trước") }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            pl?.title ?: "", fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            weekday(date) + " " + date.format(DateTimeFormatter.ofPattern("dd/MM")) +
                                (if (offset == 0) " (hôm nay)" else "") + (pl?.let { " · " + it.kind } ?: ""),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                        )
                    }
                    IconButton(onClick = { offset++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Xem ngày sau") }
                }
                if (offset != 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        TextButton(onClick = { offset = 0 }) { Text("Về hôm nay") }
                    }
                }
            } }
            if (offset == 0) {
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
            }
            val list = bells
            if (list != null && list.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Ngày này chưa có chuông nào. Bấm nút + để thêm chuông.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 32.dp),
                    )
                }
            }
            items(list.orEmpty(), key = { it.id }) { b ->
                BellCard(
                    b = b,
                    ringtoneName = ringtones.firstOrNull { it.id == b.ringtoneId }?.name ?: "1 tiếng chuông",
                    past = offset == 0 && LocalTime.of(b.hour, b.minute) < now,
                    onEdit = { onEdit(b.id) },
                    onDuplicate = { onDuplicate(b.id) },
                    onDelete = { deleteAsk = b },
                    onToggle = { on ->
                        scope.launch {
                            db.bells().update(b.copy(enabled = on))
                            Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        }
                    },
                )
            }
            if (offset == 0 && banners.isNotEmpty()) {
                item(key = "checklink") {
                    TextButton(onClick = onOpenCheck) { Text("Xem màn Kiểm tra độ tin cậy") }
                }
            }
        }
    }

    deleteAsk?.let { b ->
        DeleteBellDialog(b, onDismiss = { deleteAsk = null }) {
            deleteAsk = null
            scope.launch {
                db.bells().delete(b)
                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
            }
        }
    }
}
