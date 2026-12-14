package vn.chuongthien.app.ui

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Output
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.tr
import java.time.LocalDate
import java.time.LocalTime

/** Tăng mỗi khi quay lại app, để đọc lại quyền và loa. */
@Composable
fun rememberResumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    return tick
}

/** Loa sẽ phát, cập nhật khi cắm / rút dây hoặc nối / ngắt Bluetooth. Trả về (chữ, có phải loa ngoài). */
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
    return remember(devTick, resume, Lang.en) {
        val t = Output.pick(ctx, Prefs(ctx).externalOnly)
        (if (t.external) t.label else tr("Loa điện thoại", "Phone speaker")) to t.external
    }
}

/** Dòng ngắn mô tả nhạc của chuông. */
fun soundLabel(b: Bell, tones: Map<Long, Ringtone>): String {
    val one = tr("1 tiếng chuông", "1 bell strike")
    val e = Ext.parse(b.parts) ?: return tones[b.ringtoneId]?.label ?: one
    return when (e.mode) {
        Ext.ROTATE -> tr("Nhạc đổi theo ngày", "Changes by day") + " · " + (e.parts.firstOrNull()?.items?.size ?: 0)
        Ext.COMBO -> tr("Kết hợp ${e.parts.size} phần", "${e.parts.size} parts")
        else -> tones[e.parts.firstOrNull()?.items?.firstOrNull()?.firstOrNull() ?: b.ringtoneId]?.label ?: one
    }
}

@Composable
fun TodayScreen(
    openDrawer: () -> Unit,
    onEdit: (EditTarget) -> Unit,
    onOpenCheck: () -> Unit,
    onStartCourse: () -> Unit,
    onPrograms: () -> Unit,
    onSchedule: () -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringtones by db.ringtones().observeAll().collectAsState(initial = emptyList())
    val tones = remember(ringtones) { ringtones.associateBy { it.id } }
    val allBells by db.bells().observeAll().collectAsState(initial = emptyList())
    val progIds by db.programs().observeIds().collectAsState(initial = emptyList())
    val runs by db.runs().observeAll().collectAsState(initial = emptyList())
    val resume = rememberResumeTick()
    val restricted = remember(resume) { Checks.restricted(ctx) }
    val (outputText, _) = rememberOutputLine()
    val prefs = remember { Prefs(ctx) }
    val saver = rememberBellSaver()

    var now by remember { mutableStateOf(LocalTime.now()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now(); today = LocalDate.now()
            delay(15_000)
        }
    }
    var pauseTick by remember { mutableIntStateOf(0) }
    val pauseUntil = remember(pauseTick, now, resume) { prefs.pauseUntil.takeIf { it > System.currentTimeMillis() } ?: 0L }

    /** Xem ngày khác của chương trình đang chạy (số ngày lệch so với hôm nay); chuông vẫn kêu theo hôm nay. */
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var plan by remember { mutableStateOf<Plan.DayPlan?>(null) }
    var bells by remember { mutableStateOf<List<Pair<Bell, Plan.Day>>?>(null) }
    var upcoming by remember { mutableStateOf<Courses.Info?>(null) }
    var upcomingFirstBell by remember { mutableStateOf<String?>(null) }
    var defaultLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(today, resume, progIds, runs, allBells, prefs.defaultProgramId) {
        plan = Plan.of(ctx, today)
        bells = Plan.allBellsOn(ctx, today)
        upcoming = Courses.list(ctx).filter { it.state == Courses.UPCOMING && it.first - today.toEpochDay() in 1..3 }.minByOrNull { it.first }
        upcomingFirstBell = upcoming?.let { u -> Plan.bellsOn(ctx, LocalDate.ofEpochDay(u.first)).firstOrNull()?.first?.hhmm() }
        defaultLabel = Plan.defaultProgram(ctx)?.label
    }
    val main = plan?.main
    val count = main?.program?.dayCount ?: 1
    // Khóa thiền: xem trong khoảng các ngày của khóa; chương trình chạy vòng: xem vòng quanh.
    val viewIndex = when {
        main == null || offset == 0 -> main?.day ?: 0
        main.run != null -> (main.day + offset).coerceIn(0, count - 1)
        else -> Math.floorMod(main.day + offset, count)
    }
    LaunchedEffect(main?.program?.id) { offset = 0 }
    val viewing = main != null && viewIndex != main.day
    val viewNum = if (main == null) 0 else if (main.run != null) main.num + viewIndex - main.day else viewIndex + 1
    var viewBells by remember { mutableStateOf<List<Bell>>(emptyList()) }
    LaunchedEffect(main?.program?.id, viewIndex, allBells) {
        if (main != null && main.program.id > 0) viewBells = db.bells().day(main.program.id, viewIndex)
    }

    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(bells, now, pauseTick) { next = Scheduler.computeNext(ctx) }
    val nextToday = next?.takeIf { Plan.dateOf(it.at) == today }

    var deleteAsk by remember { mutableStateOf<Bell?>(null) }

    val title = when {
        main == null -> ""
        viewing -> Lang.dayName(viewNum) + " · " + main.courseName
        else -> main.title
    }
    val sub = when {
        main == null -> ""
        viewing -> tr("Đang xem · hôm nay là ${Lang.dayName(main.num)}", "Viewing · today is ${Lang.dayName(main.num)}")
        main.run != null && main.day == count - 1 -> Lang.shortDate(today) + " · " + tr("Ngày cuối", "Last day")
        else -> Lang.shortDate(today) + " · " + main.kind
    }
    val canArrows = main != null && !main.none && count > 1

    Scaffold(
        containerColor = pal.bg,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Ico.Menu, tr("Mở menu", "Open menu"), openDrawer)
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    if (canArrows) IconBtn(Ico.Prev, tr("Xem ngày trước", "Previous day"), { offset-- }, tint = pal.ink2, size = 18.dp)
                    Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(title, color = pal.title, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Muted(sub, size = 12)
                    }
                    if (canArrows) IconBtn(Ico.Next, tr("Xem ngày sau", "Next day"), { offset++ }, tint = pal.ink2, size = 18.dp)
                }
                if (main != null && !main.none) IconBtn(Ico.Plus, tr("Thêm chuông", "Add bell"), {
                    onEdit(EditTarget(programId = main.program.id, day = viewIndex, date = today.toEpochDay()))
                }) else Spacer(Modifier.width(48.dp))
            }
        },
        floatingActionButton = {
            if (main != null && !main.none) GoldFab("", {
                onEdit(EditTarget(programId = main.program.id, day = viewIndex, date = today.toEpochDay()))
            }, tr("Thêm chuông", "Add bell"))
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (viewing) {
                item(key = "viewing") {
                    InfoCard(
                        tr("Đang xem ${Lang.dayName(viewNum)}. Chuông vẫn kêu theo ${Lang.dayName(main.num)} hôm nay.",
                            "Viewing ${Lang.dayName(viewNum)}. Bells still ring by ${Lang.dayName(main.num)} today."),
                        button = tr("Về hôm nay", "Back to today"), onClick = { offset = 0 },
                    )
                }
            }
            if (!viewing && restricted) item(key = "warn") {
                WarnCard(tr("Điện thoại đang hạn chế app. Chuông có thể kêu trễ hoặc không kêu.", "The phone is restricting the app. Bells may ring late or not at all."),
                    tr("Sửa ngay", "Fix now"), onOpenCheck)
            }
            if (!viewing && pauseUntil > 0) item(key = "pause") {
                InfoCard(
                    tr("Đang tạm tắt chuông đến ${Scheduler.hhmm(pauseUntil)}", "Bells paused until ${Scheduler.hhmm(pauseUntil)}") +
                        (if (Plan.dateOf(pauseUntil) != today) " · " + Lang.dm(Plan.dateOf(pauseUntil)) else ""),
                    icon = Ico.Pause, button = tr("Bật lại", "Resume"),
                ) {
                    prefs.pauseUntil = 0; prefs.pauseFrom = 0; pauseTick++
                    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.EDITED)
                }
            }
            if (!viewing && main != null && main.run == null) item(key = "start") {
                PrimaryButton("▸  " + tr("Bắt đầu khóa thiền", "Start a course now"), onStartCourse)
            }
            upcoming?.takeIf { !viewing }?.let { u ->
                item(key = "upcoming") {
                    val d = LocalDate.ofEpochDay(u.first)
                    val whenTxt = if (u.first == today.toEpochDay() + 1) tr("ngày mai, ", "tomorrow, ") + Lang.shortDate(d) else tr("ngày ", "on ") + Lang.shortDate(d)
                    val head = if (u.first < u.zero) tr("%s bắt đầu %s (Ngày -1, trước ngày khai giảng).", "%s starts %s (Day -1, before opening day).")
                        else tr("%s khai giảng %s.", "%s opens %s.")
                    InfoCard(
                        head.format(Courses.runLabel(u.name), whenTxt) +
                            (upcomingFirstBell?.let { tr(" Chuông đầu tiên %s.", " First bell %s.").format(it) } ?: "") +
                            tr(" Đến ngày, app tự chuyển sang chương trình của khóa, không cần bấm gì.", " On the day, the app switches to the course's program by itself."),
                    )
                }
            }
            if (!viewing && main?.run != null && main.day == count - 1) {
                val lastBell = bells?.lastOrNull { it.second.run != null }?.first
                item(key = "last") {
                    InfoCard(
                        tr("Hôm nay là ngày cuối. Khóa kết thúc", "Today is the last day. The course ends") +
                            (lastBell?.let { tr(" sau chuông ${it.hhmm()} ${it.name}", " after the ${it.hhmm()} ${it.name} bell") } ?: "") + ". " +
                            (defaultLabel?.let { tr("Từ sáng mai %s app chạy %s.", "From tomorrow morning, %s, the app runs %s.").format(Lang.dm(today.plusDays(1)), it) }
                                ?: tr("Từ sáng mai chưa có Chế độ mặc định nên không chuông nào kêu.", "From tomorrow there is no default mode, so no bells ring.")),
                    )
                }
            }
            if (!viewing && nextToday != null && main?.none == false) item(key = "next") {
                SoftCard {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tr("Kế tiếp ", "Next ") + Scheduler.hhmm(nextToday.at) + " · " + (nextToday.bell?.name ?: Scheduler.TEST_NAME),
                                Modifier.weight(1f), color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            val mins = ((nextToday.at - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)
                            Muted(tr("còn ", "in ") + Lang.duration(mins), size = 13)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Ico.Speaker, null, tint = pal.ink2, modifier = Modifier.size(14.dp))
                            Muted(" " + tr("Ra ", "To ") + outputText, size = 13)
                        }
                    }
                }
            }
            if (main != null && main.none && !viewing) {
                item(key = "none") {
                    SoftCard {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.material3.Icon(Ico.Bell, null, tint = pal.ink3, modifier = Modifier.size(40.dp))
                            Text(tr("Hôm nay không có chuông nào", "No bells today"), color = pal.title, fontWeight = FontWeight.Medium, fontSize = 17.sp)
                            Muted(
                                tr("Không có khóa thiền nào đang chạy và chưa chọn Chế độ mặc định.", "No course is running and no default mode is chosen."),
                                size = 13,
                            )
                            OutlineButton(tr("Chọn Chế độ mặc định", "Choose a default mode"), onPrograms)
                            OutlineButton(tr("Thêm lịch khóa thiền", "Add a course"), onSchedule)
                        }
                    }
                }
            }
            if (viewing) {
                items(viewBells, key = { "v" + it.id }) { b ->
                    BellCard(
                        b = b, ringtoneName = soundLabel(b, tones), past = false,
                        onEdit = { onEdit(EditTarget(bellId = b.id, date = today.toEpochDay())) },
                        onDuplicate = { onEdit(EditTarget(copyOf = b.id, date = today.toEpochDay())) },
                        onDelete = { deleteAsk = b },
                        onToggle = { on -> saver.launch(b, b.copy(enabled = on), today) },
                    )
                }
            } else {
                // Không có chương trình nào chạy (vd. vừa Dừng khóa mà chưa đặt Chế độ mặc định): chỉ hiện trạng thái trống.
                val list = if (main?.none == true) emptyList() else bells.orEmpty()
                if (bells != null && list.isEmpty() && main?.none == false) item(key = "empty") {
                    Muted(tr("Ngày này chưa có chuông nào. Bấm nút + để thêm chuông.", "No bells on this day yet. Tap + to add one."),
                        Modifier.fillMaxWidth().padding(vertical = 32.dp))
                }
                var restShown = false
                list.forEachIndexed { idx, (b, d) ->
                    if (d.run == null && idx > 0 && list[idx - 1].second.run != null && !restShown) {
                        restShown = true
                        item(key = "rest") { Muted(tr("Sau đó: Chế độ mặc định · ", "Then: default mode · ") + d.program.label,
                            Modifier.fillMaxWidth().padding(vertical = 6.dp), size = 13) }
                    }
                    item(key = b.id) {
                        val past = LocalTime.of(b.hour, b.minute) < now
                        BellCard(
                            b = b,
                            ringtoneName = soundLabel(b, tones),
                            past = past,
                            next = nextToday?.bell?.id == b.id,
                            onEdit = { onEdit(EditTarget(bellId = b.id, date = today.toEpochDay())) },
                            onDuplicate = { onEdit(EditTarget(copyOf = b.id, date = today.toEpochDay())) },
                            onDelete = { deleteAsk = b },
                            onToggle = { on -> saver.launch(b, b.copy(enabled = on), today) },
                        )
                    }
                }
                if (main?.run != null && main.day == count - 1 && list.isNotEmpty()) item(key = "end") {
                    Muted(tr("Hết khóa · sáng mai bắt đầu %s", "Course over · tomorrow morning starts %s").format(defaultLabel ?: tr("Chế độ mặc định", "the default mode")),
                        Modifier.fillMaxWidth().padding(vertical = 8.dp), size = 13)
                }
            }
        }
    }

    deleteAsk?.let { b ->
        val running = main?.run != null
        DeleteBellDialog(
            b, onDismiss = { deleteAsk = null },
            where = if (running) tr("Chỉ xóa ở ${Lang.dayName(main!!.num)} của khóa đang chạy. Chương trình gốc giữ nguyên.",
                "Only removed from ${Lang.dayName(main!!.num)} of the running course. The original program is unchanged.") else null,
        ) {
            deleteAsk = null
            saver.launch(b, null, today)
        }
    }
    BellSaverDialogs(saver)
}
