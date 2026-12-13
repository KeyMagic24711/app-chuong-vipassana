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
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Output
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Ext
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

/** Dòng ngắn mô tả nhạc của chuông. */
fun soundLabel(b: Bell, names: Map<Long, String>): String {
    val e = Ext.parse(b.parts) ?: return names[b.ringtoneId] ?: "1 tiếng chuông"
    return when (e.mode) {
        Ext.ROTATE -> "Nhạc đổi theo ngày · " + (e.parts.firstOrNull()?.items?.size ?: 0) + " mục"
        Ext.COMBO -> "Kết hợp ${e.parts.size} phần"
        else -> names[e.parts.firstOrNull()?.items?.firstOrNull()?.firstOrNull() ?: b.ringtoneId] ?: "1 tiếng chuông"
    }
}

@Composable
fun TodayScreen(
    openDrawer: () -> Unit,
    onEdit: (EditTarget) -> Unit,
    onOpenCheck: () -> Unit,
    pauseAsk: Int,
    onPauseHandled: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val names = remember(ringtones) { ringtones.associate { it.id to it.name } }
    val allBells by db.bells().observeAll().collectAsState(initial = emptyList())
    val progIds by db.programs().observeIds().collectAsState(initial = emptyList())
    val runs by db.runs().observeAll().collectAsState(initial = emptyList())
    val resume = rememberResumeTick()
    val banners = remember(resume) { Checks.banners(ctx) }
    val (outputText, outputWarn) = rememberOutputLine()
    val prefs = remember { Prefs(ctx) }
    val saver = rememberBellSaver()

    var now by remember { mutableStateOf(LocalTime.now()) }
    var pauseTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(20_000)
        }
    }
    val pauseUntil = remember(pauseTick, now, resume) { prefs.pauseUntil.takeIf { it > System.currentTimeMillis() } ?: 0L }

    /** Ngày đang xem, tính từ hôm nay */
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val date = LocalDate.now().plusDays(offset.toLong())
    var plan by remember { mutableStateOf<Plan.DayPlan?>(null) }
    var bells by remember { mutableStateOf<List<Pair<Bell, Plan.Day>>?>(null) }
    LaunchedEffect(offset, resume, progIds, runs, allBells) {
        plan = Plan.of(ctx, date)
        bells = Plan.allBellsOn(ctx, date)
    }
    val pl = plan?.main

    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(bells, now, pauseTick) { next = Scheduler.computeNext(ctx) }

    var deleteAsk by remember { mutableStateOf<Bell?>(null) }
    var showPause by remember { mutableStateOf(false) }
    // Yêu cầu mở Tạm tắt chuông chỉ dùng một lần: mở bảng xong thì xóa yêu cầu, để về lại Hôm nay không tự hiện nữa.
    LaunchedEffect(pauseAsk) { if (pauseAsk > 0) { showPause = true; onPauseHandled() } }

    Scaffold(
        topBar = { TopBar("Hôm nay", openDrawer) },
        floatingActionButton = {
            // Nút + tròn theo mockup
            if (pl != null && !pl.none) FloatingActionButton(onClick = {
                onEdit(EditTarget(programId = pl.program.id, day = pl.day, date = date.toEpochDay()))
            }) { Icon(Icons.Filled.Add, "Thêm chuông") }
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
                        val rest = plan?.rest
                        val from = plan?.restFromMin
                        if (rest != null && from != null && pl?.run != null) Text(
                            "Sau đó: Chế độ mặc định · ${rest.program.name}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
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
            if (pauseUntil > 0) {
                item(key = "pause") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Đang tạm tắt chuông đến ${Scheduler.hhmm(pauseUntil)}" +
                                    (if (Plan.dateOf(pauseUntil) != LocalDate.now()) " ngày ${Scheduler.dayText(pauseUntil)}" else ""),
                                Modifier.weight(1f), color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Medium,
                            )
                            TextButton(onClick = {
                                prefs.pauseUntil = 0; prefs.pauseFrom = 0; pauseTick++
                                Scheduler.rescheduleAsync(ctx, Scheduler.Mode.EDITED)
                            }) { Text("Bật lại") }
                        }
                    }
                }
            }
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
            items(list.orEmpty(), key = { it.first.id }) { (b, d) ->
                val ep = date.toEpochDay()
                BellCard(
                    b = b,
                    ringtoneName = soundLabel(b, names) + if (d.run == null && pl?.run != null) " · Chế độ mặc định" else "",
                    past = offset == 0 && LocalTime.of(b.hour, b.minute) < now,
                    onEdit = { onEdit(EditTarget(bellId = b.id, date = ep)) },
                    onDuplicate = { onEdit(EditTarget(copyOf = b.id, date = ep)) },
                    onDelete = { deleteAsk = b },
                    onToggle = { on -> saver.launch(b, b.copy(enabled = on), date) },
                )
            }
            if (offset == 0 && banners.isNotEmpty()) {
                item(key = "checklink") {
                    TextButton(onClick = onOpenCheck) { Text("Khắc phục sự cố") }
                }
            }
        }
    }

    deleteAsk?.let { b ->
        DeleteBellDialog(b, onDismiss = { deleteAsk = null }) {
            deleteAsk = null
            saver.launch(b, null, date)
        }
    }
    BellSaverDialogs(saver)
    if (showPause) PauseSheet(onDismiss = { showPause = false; pauseTick++ })
}
