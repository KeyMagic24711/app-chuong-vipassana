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
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Output
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.TodayEdit
import vn.chuongthien.app.data.Act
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

/** Thiết bị ngoài đang nối, tự cập nhật khi cắm, rút, nối, ngắt (Cài đặt › Loa và tai nghe, mockup A2, A2b, A3). */
@Composable
fun rememberConnected(): Output.Conn? {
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
    return remember(devTick, resume) { Output.connected(ctx) }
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
    onOpenProgram: (Long) -> Unit,
) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringtones by db.ringtones().observeAll().collectAsState(emptyList(), UiMain)
    val tones = remember(ringtones) { ringtones.associateBy { it.id } }
    val allBells by db.bells().observeAll().collectAsState(emptyList(), UiMain)
    val progIds by db.programs().observeIds().collectAsState(emptyList(), UiMain)
    val runs by db.runs().observeAll().collectAsState(emptyList(), UiMain)
    val resume = rememberResumeTick()
    val restricted = remember(resume) { Checks.restricted(ctx) }
    val (outputText, _) = rememberOutputLine()
    val prefs = remember { Prefs(ctx) }
    val saver = rememberBellSaver()
    val undo = LocalUndo.current
    // Bản 1.3 (Q11, mockup M4e): bài nhạc chuông đang dùng mà chưa có file trên máy (sau khi cài bản cloud).
    val dl by vn.chuongthien.app.data.Library.active.collectAsState(UiMain)
    var missingTones by remember { mutableStateOf<List<vn.chuongthien.app.data.Ringtone>>(emptyList()) }
    var askMetered by remember { mutableStateOf(false) }
    LaunchedEffect(ringtones, allBells, dl.size) {
        missingTones = vn.chuongthien.app.data.Library.missingUsed(ctx)
        // Còn bài thiếu (sau khi cài cloud, khôi phục sao lưu): hẹn tự tải khi có Wi-Fi (rà soát 17/12/2026, mục 3).
        if (missingTones.isNotEmpty()) vn.chuongthien.app.data.MissingSounds.scheduleWifi(ctx)
    }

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
        // Qua nửa đêm vào ngày khóa mà app vẫn mở: tạo bản chạy riêng trước, để sửa chuông hôm nay không đụng chương trình gốc.
        Courses.ensureCopies(ctx)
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
    /** Tên ngày thứ [i] (từ 0) của chương trình đang chạy: "Ngày 3", hoặc tên tự đặt khi tắt đánh số (bản 1.2). */
    fun dayNameAt(i: Int): String = when {
        main == null -> ""
        main.run != null && main.program.numbered -> Lang.dayName(main.num + i - main.day)
        main.run != null -> main.program.dayName(i)
        else -> main.origin.dayName(i)
    }
    var viewBells by remember { mutableStateOf<List<Bell>>(emptyList()) }
    LaunchedEffect(main?.program?.id, viewIndex, allBells) {
        if (main != null && main.program.id > 0) viewBells = db.bells().day(main.program.id, viewIndex)
    }
    // Chuông đè giờ chuông khác (mục 7 bổ sung, mockup M6a): dấu ⚠ ở chuông sẽ bị cắt.
    val warns = remember(bells, tones, today) {
        bells?.let { l -> vn.chuongthien.app.data.Overlap.hits(l.map { it.first }, { id -> tones[id]?.durationMs ?: 0L }, today.toEpochDay()) }
            .orEmpty().mapValues { vn.chuongthien.app.data.Overlap.text(it.value) }
    }
    val viewWarns = remember(viewBells, tones) {
        vn.chuongthien.app.data.Overlap.hits(viewBells, { id -> tones[id]?.durationMs ?: 0L }, today.toEpochDay(), conservative = true)
            .mapValues { vn.chuongthien.app.data.Overlap.text(it.value) }
    }

    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(bells, now, pauseTick) { next = Scheduler.computeNext(ctx) }
    val nextToday = next?.takeIf { Plan.dateOf(it.at) == today }

    var deleteAsk by remember { mutableStateOf<Bell?>(null) }
    // Hôm nay khác lịch gốc không (xem TodayEdit); xem ngày khác của Chế độ mặc định thì sửa thẳng lịch gốc.
    var todayState by remember { mutableStateOf<TodayEdit.State?>(null) }
    LaunchedEffect(main, allBells, progIds) { todayState = main?.let { TodayEdit.state(ctx, it) } }
    val todayMark = todayState?.takeIf { !viewing }?.let { st ->
        when {
            st.source == null -> tr("● Lịch gốc đã bị xóa", "● Original program deleted")
            st.outside -> tr("● Ngày này không còn trong lịch gốc", "● Day no longer in the original")
            st.differs -> tr("● Đã sửa riêng hôm nay", "● Changed for today")
            else -> null
        }
    }
    val editDay: LocalDate? = if (viewing && main?.run == null) null else today

    // Mockup M7, M7a, M7b: Chế độ mặc định giữ tên chương trình, dòng dưới là ngày (nhiều ngày thì thêm "Ngày 2 · Vipassana");
    // khóa thiền tên là "Ngày 3 · Khóa 10 ngày", dòng dưới là ngày thật.
    val title = when {
        main == null -> ""
        viewing && main.run != null -> dayNameAt(viewIndex) + " · " + main.courseName
        main.run == null && !main.none -> main.label
        else -> main.title
    }
    val sub = when {
        main == null -> ""
        viewing && main.run != null -> tr("Đang xem · hôm nay là ${dayNameAt(main.day)}", "Viewing · today is ${dayNameAt(main.day)}")
        viewing -> tr("Đang xem ${main.origin.fullDayName(viewIndex)} · hôm nay là ${dayNameAt(main.day)}",
            "Viewing ${main.origin.fullDayName(viewIndex)} · today is ${dayNameAt(main.day)}")
        main.run != null && main.day == count - 1 -> Lang.shortDate(today) + " · " + tr("Ngày cuối", "Last day")
        main.run == null && count > 1 -> Lang.shortDate(today) + " · " + main.origin.fullDayName(main.day)
        else -> Lang.shortDate(today)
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
                        todayMark?.let { Text(it, color = pal.gold, fontSize = 11.5.sp, maxLines = 1) }
                    }
                    if (canArrows) IconBtn(Ico.Next, tr("Xem ngày sau", "Next day"), { offset++ }, tint = pal.ink2, size = 18.dp)
                }
                if (main != null && !main.none && !viewing) TodayMenu(main, todayState, saver.gate, onOpenProgram)
                else Spacer(Modifier.width(48.dp))
            }
        },
        floatingActionButton = {
            if (main != null && !main.none) GoldFab("", {
                onEdit(EditTarget(programId = main.program.id, day = viewIndex, date = editDay?.toEpochDay()))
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
                        tr("Đang xem ${dayNameAt(viewIndex)}. Chuông vẫn kêu theo ${dayNameAt(main.day)} hôm nay.",
                            "Viewing ${dayNameAt(viewIndex)}. Bells still ring by ${dayNameAt(main.day)} today."),
                        button = tr("Về hôm nay", "Back to today"), onClick = { offset = 0 },
                    )
                }
            }
            if (!viewing && restricted) item(key = "warn") {
                WarnCard(tr("Điện thoại đang hạn chế app. Chuông có thể kêu trễ hoặc không kêu.", "The phone is restricting the app. Bells may ring late or not at all."),
                    tr("Sửa ngay", "Fix now"), onOpenCheck)
            }
            if (!viewing && missingTones.isNotEmpty()) item(key = "missing") {
                val running = missingTones.count { r -> r.remoteKey?.let { k -> k in dl && dl[k]?.error == null } == true }
                InfoCard(
                    (if (running > 0) tr("Đang tải %d bài nhạc chuông về máy.", "Downloading %d bell sounds.").format(running)
                    else tr("Còn %d bài nhạc chưa tải về máy.", "%d sounds are not on this phone yet.").format(missingTones.size)) +
                        tr(" Đến giờ mà bài chưa có, app đánh \"1 tiếng chuông\" thay.", " If a sound is missing at bell time, the app plays \"1 bell strike\" instead."),
                    icon = Ico.Music, button = if (running > 0) null else tr("Tải ngay", "Download now"),
                ) {
                    if (vn.chuongthien.app.data.Library.metered(ctx)) askMetered = true else startMissing(ctx)
                }
            }
            if (!viewing && pauseUntil > 0) item(key = "pause") {
                InfoCard(
                    tr("Đang tạm tắt chuông đến ${Scheduler.hhmm(pauseUntil)}", "Bells paused until ${Scheduler.hhmm(pauseUntil)}") +
                        (if (Plan.dateOf(pauseUntil) != today) " · " + Lang.dm(Plan.dateOf(pauseUntil)) else ""),
                    icon = Ico.Pause, button = tr("Bật lại", "Resume"),
                ) {
                    saver.gate.require(Act.PAUSE, tr("Bật lại chuông cần mật khẩu quản trị.", "Resuming bells needs the admin password.")) {
                        prefs.pauseUntil = 0; prefs.pauseFrom = 0; pauseTick++
                        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.EDITED)
                    }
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
                            Icon(Ico.Spk, null, tint = pal.ink2, modifier = Modifier.size(14.dp))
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
                        onEdit = { onEdit(EditTarget(bellId = b.id, date = editDay?.toEpochDay())) },
                        onDuplicate = { onEdit(EditTarget(copyOf = b.id, date = editDay?.toEpochDay())) },
                        onDelete = { deleteAsk = b },
                        onToggle = { on -> saver.launch(b, b.copy(enabled = on), editDay) },
                        warn = viewWarns[b.id],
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
                        item(key = "rest") { Muted(tr("Sau đó: Chế độ mặc định · ", "Then: default mode · ") + d.label,
                            Modifier.fillMaxWidth().padding(vertical = 6.dp), size = 13) }
                    }
                    item(key = b.id) {
                        val past = LocalTime.of(b.hour, b.minute) < now
                        BellCard(
                            b = b,
                            ringtoneName = soundLabel(b, tones),
                            past = past,
                            next = nextToday?.bell?.id == b.id,
                            onEdit = { onEdit(EditTarget(bellId = b.id, date = editDay?.toEpochDay())) },
                            onDuplicate = { onEdit(EditTarget(copyOf = b.id, date = editDay?.toEpochDay())) },
                            onDelete = { deleteAsk = b },
                            onToggle = { on -> saver.launch(b, b.copy(enabled = on), editDay) },
                            warn = warns[b.id],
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
        DeleteBellDialog(
            b, onDismiss = { deleteAsk = null },
            where = when {
                editDay == null -> null
                main?.run != null -> tr("Chỉ xóa trong khóa đang chạy. Lịch gốc giữ nguyên.", "Only removed from the running course. The original program is unchanged.")
                else -> tr("Chỉ xóa cho hôm nay. Lịch gốc giữ nguyên.", "Only removed for today. The original program is unchanged.")
            },
        ) {
            deleteAsk = null
            saver.launch(b, null, editDay, deleted = { undo.bellDeleted(ctx, it) })
        }
    }
    if (askMetered) AppDialog(tr("Đang dùng dữ liệu di động", "Using mobile data"), { askMetered = false }, confirm = tr("Vẫn tải", "Download anyway"),
        dismiss = tr("Để sau", "Later"), onConfirm = { askMetered = false; startMissing(ctx) }) {
        Muted(tr("Còn %d bài nhạc cần tải. Tải bằng dữ liệu di động có thể tốn tiền. Có Wi-Fi thì tải sẽ không hỏi lại.",
            "%d sounds need downloading. Downloading over mobile data may cost money. On Wi-Fi the app will not ask.").format(missingTones.size))
    }
    BellSaverDialogs(saver)
}

/** Nút ⋮ góc phải màn Hôm nay: đưa ngày này vào lịch gốc, khôi phục theo lịch gốc, mở lịch gốc, giải thích. */
@Composable
internal fun TodayMenu(main: Plan.Day, state: TodayEdit.State?, gate: Gate, onOpenProgram: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var askSync by remember { mutableStateOf(false) }
    var askRestore by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    val src = state?.source ?: main.program.takeIf { main.program.runOf == null }
    Box {
        IconBtn(Ico.More, tr("Tùy chọn hôm nay", "Today options"), { open = true })
        DropdownMenu(open, { open = false }, containerColor = pal.card) {
            DropdownMenuItem(
                text = { Text(tr("Cập nhật ngày này vào lịch gốc", "Save this day to the original program")) },
                enabled = state?.canSync == true, onClick = { open = false; askSync = true },
            )
            DropdownMenuItem(
                text = { Text(tr("Khôi phục ngày này theo lịch gốc", "Restore this day from the original program")) },
                enabled = state?.canSync == true, onClick = { open = false; askRestore = true },
            )
            if (src != null) DropdownMenuItem(
                text = { Text(tr("Mở lịch gốc", "Open the original program")) },
                onClick = { open = false; onOpenProgram(src.id) },
            )
            DropdownMenuItem(text = { Text(tr("Sửa chuông hôm nay hoạt động thế nào?", "How do today's edits work?")) }, onClick = { open = false; help = true })
        }
    }
    if (help) AppDialog(tr("Sửa chuông ở Hôm nay", "Editing bells on Today"), { help = false }, confirm = tr("Đã hiểu", "OK"), onConfirm = { help = false }, dismiss = null) {
        HelpText(todayHelp())
    }
    if (askSync && src != null) {
        val day = src.dayName(main.day)
        AppDialog(
            tr("Cập nhật ngày này vào lịch gốc?", "Save this day to the original program?"), { askSync = false },
            confirm = tr("Cập nhật", "Save"),
            onConfirm = {
                askSync = false
                gate.require(Act.TODAY_TO_SOURCE, tr("Cập nhật vào lịch gốc cần mật khẩu quản trị.", "Saving to the original program needs the admin password.")) {
                    scope.launch {
                        TodayEdit.saveToSource(ctx, main)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    }
                }
            },
        ) {
            Text(day + " · " + src.label, color = pal.ink, fontWeight = FontWeight.Medium)
            Muted(tr("Toàn bộ chuông của hôm nay (kể cả chuông đang tắt) sẽ thay cho các chuông của %s trong %s. Các ngày khác không đổi.",
                "All of today's bells (including those switched off) replace the bells of %s in %s. Other days stay the same.").format(day, src.label) +
                if (src.isCourse) tr(" Các khóa sau dùng chương trình này cũng đổi theo.", " Later courses using this program change too.") else "")
        }
    }
    if (askRestore && src != null) AppDialog(
        tr("Khôi phục ngày này theo lịch gốc?", "Restore this day from the original program?"), { askRestore = false },
        confirm = tr("Khôi phục", "Restore"), danger = true,
        onConfirm = {
            askRestore = false
            gate.require(Act.TODAY_BELLS, tr("Sửa chuông của hôm nay cần mật khẩu quản trị.", "Changing today's bells needs the admin password.")) {
                scope.launch {
                    TodayEdit.restore(ctx, main)
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                }
            }
        },
    ) {
        Muted(tr("Bỏ mọi thay đổi chuông của hôm nay; chuông chạy lại đúng như %s của %s.", "Discards today's bell changes; bells follow %s of %s again.").format(src.dayName(main.day), src.label))
    }
}

/** Giải thích cách sửa chuông ở Hôm nay (menu ⋮). Dòng "- " là gạch đầu dòng, xem [HelpText]. */
fun todayHelp() = tr(
    "Thêm, sửa, tắt, xóa chuông ở màn Hôm nay chỉ đổi hôm nay. Lịch gốc giữ nguyên.\n- Đang có khóa thiền: thay đổi nằm trong bản riêng của khóa đó.\n- Đang chạy Chế độ mặc định: qua 0 giờ, ngày mai chạy lại theo lịch gốc.\nHôm nay khác lịch gốc thì dưới tiêu đề hiện \"Đã sửa riêng hôm nay\".\n- Giữ lâu dài: ⋮ › Cập nhật ngày này vào lịch gốc.\n- Bỏ thay đổi: ⋮ › Khôi phục ngày này theo lịch gốc.\nCả hai việc đều ghi vào Lịch sử. Lịch gốc đã bị xóa hoặc không còn ngày này thì không cập nhật được.",
    "Adding, editing, switching off or deleting bells on Today changes today only. The original program stays the same.\n- During a course: the changes live in that course's own copy.\n- In the default mode: after midnight, tomorrow follows the original program again.\nWhen today differs from the original, \"Changed for today\" shows under the title.\n- To keep them: ⋮ › Save this day to the original program.\n- To drop them: ⋮ › Restore this day from the original program.\nBoth are written to History. If the original program was deleted or no longer has this day, it cannot be updated.",
)
