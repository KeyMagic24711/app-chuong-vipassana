package vn.chuongthien.app.ui

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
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
        Ext.ROTATE -> tr("Đổi theo ngày", "By day") + " · " + (e.parts.firstOrNull()?.items?.size ?: 0)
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
    // Bản 1.4: Bell Remote không reo chuông nên không cảnh báo quyền của chính điện thoại.
    val restricted = remember(resume) { !vn.chuongthien.app.BuildConfig.REMOTE && Checks.restricted(ctx) }
    val (outputText, _) = rememberOutputLine()
    val prefs = remember { Prefs(ctx) }
    val saver = rememberBellSaver()
    val undo = LocalUndo.current
    // Bản 1.3 (Q11, mockup M4e): bài nhạc chuông đang dùng mà chưa có file trên máy (sau khi cài bản cloud).
    val dl by vn.chuongthien.app.data.Library.active.collectAsState(UiMain)
    var missingTones by remember { mutableStateOf<List<vn.chuongthien.app.data.Ringtone>>(emptyList()) }
    var askMetered by remember { mutableStateOf(false) }
    MainEffect(ringtones, allBells, dl.size) {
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
    MainEffect(today, resume, progIds, runs, allBells, prefs.defaultProgramId) {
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
    MainEffect(main?.program?.id) { offset = 0 }
    val viewing = main != null && viewIndex != main.day
    /** Tên ngày thứ [i] (từ 0) của chương trình đang chạy: "Ngày 3", hoặc tên tự đặt khi tắt đánh số (bản 1.2). */
    fun dayNameAt(i: Int): String = when {
        main == null -> ""
        main.run != null && main.program.numbered -> Lang.dayName(main.num + i - main.day)
        main.run != null -> main.program.dayName(i)
        else -> main.origin.dayName(i)
    }
    /**
     * Chương trình mà các thao tác khi đang xem ngày khác ghi vào (rà soát thu5, A1 và B1): khóa thiền đang chạy thì là bản chạy
     * riêng của khóa; Chế độ mặc định thì luôn là chương trình gốc, kể cả khi hôm nay đã có bản sửa riêng (bản riêng của hôm nay
     * bị bỏ khi hết ngày, ghi vào đó là mất).
     */
    val viewProgram = main?.let(::viewTarget)
    var viewBells by remember { mutableStateOf<List<Bell>>(emptyList()) }
    MainEffect(viewProgram?.id, viewIndex, allBells) {
        if (viewProgram != null && viewProgram.id > 0) viewBells = db.bells().day(viewProgram.id, viewIndex)
    }
    // Chuông trùng giờ phát với chuông khác (mục 7 bổ sung, mockup M6a): dấu ⚠ ở cả hai chuông.
    // Mục 9 (bản 1.3.1): so cả với chuông hôm qua, ngày mai (nhạc chạy qua 0:00).
    var around by remember { mutableStateOf(vn.chuongthien.app.data.Overlap.Around()) }
    MainEffect(bells, today) { around = vn.chuongthien.app.data.Overlap.around(ctx, today) }
    var viewAround by remember { mutableStateOf(vn.chuongthien.app.data.Overlap.Around()) }
    MainEffect(viewProgram?.id, viewIndex, viewBells) {
        viewAround = viewProgram?.takeIf { it.id > 0 }?.let { vn.chuongthien.app.data.Overlap.around(db, it, viewIndex) } ?: vn.chuongthien.app.data.Overlap.Around()
    }
    val warns = remember(bells, tones, today, around) {
        bells?.let { l -> vn.chuongthien.app.data.Overlap.marks(l.map { it.first }, { id -> tones[id]?.durationMs ?: 0L }, today.toEpochDay(), around = around) }.orEmpty()
    }
    val viewWarns = remember(viewBells, tones, viewAround) {
        vn.chuongthien.app.data.Overlap.marks(viewBells, { id -> tones[id]?.durationMs ?: 0L }, today.toEpochDay(), conservative = true, around = viewAround)
    }

    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    MainEffect(bells, now, pauseTick) { next = Scheduler.computeNext(ctx) }
    val nextToday = next?.takeIf { Plan.dateOf(it.at) == today }
    // Chuông đã qua tính theo giờ bắt đầu kêu thật (chuông "Kết thúc lúc" bắt đầu sớm hơn giờ chuông; rà soát thu5, B6).
    val nowMs = remember(now, today) { System.currentTimeMillis() }

    var deleteAsk by remember { mutableStateOf<Bell?>(null) }
    // Hôm nay khác lịch gốc không (xem TodayEdit); xem ngày khác của Chế độ mặc định thì sửa thẳng lịch gốc.
    var todayState by remember { mutableStateOf<TodayEdit.State?>(null) }
    MainEffect(main, allBells, progIds) { todayState = main?.let { TodayEdit.state(ctx, it) } }
    val todayMark = todayState?.takeIf { !viewing }?.let { st ->
        when {
            st.source == null -> tr("● Lịch gốc đã bị xóa", "● Original program deleted")
            st.outside -> tr("● Ngày này không còn trong lịch gốc", "● Day no longer in the original")
            st.differs -> tr("● Đã sửa riêng trong ngày", "● Changed for this day")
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
        viewing && main.run != null -> tr("Đang xem · ngày hiện tại là ${dayNameAt(main.day)}", "Viewing · the current day is ${dayNameAt(main.day)}")
        viewing -> tr("Đang xem ${main.origin.fullDayName(viewIndex)} · ngày hiện tại là ${dayNameAt(main.day)}",
            "Viewing ${main.origin.fullDayName(viewIndex)} · the current day is ${dayNameAt(main.day)}")
        // Mục 6 (bản 1.3.1, mockup M1): ngày chung hai khóa.
        plan?.shared == true -> Lang.shortDate(today) + " · " + tr("Hai khóa chung ngày này", "Two courses share this day")
        main.run != null && main.day == count - 1 -> Lang.shortDate(today) + " · " + tr("Ngày cuối", "Last day")
        main.run == null && count > 1 -> Lang.shortDate(today) + " · " + main.origin.fullDayName(main.day)
        else -> Lang.shortDate(today)
    }
    val canArrows = main != null && !main.none && count > 1
    var dayRibbonOpen by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = pal.bg,
        topBar = {
            Column(Modifier.fillMaxWidth().background(pal.bg).statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .then(if (canArrows) Modifier.clickable { dayRibbonOpen = !dayRibbonOpen } else Modifier)
                            .padding(vertical = 4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(title, Modifier.weight(1f, fill = false), color = pal.title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (canArrows) Icon(Ico.Down, tr("Chọn ngày", "Pick day"), tint = pal.ink2, modifier = Modifier.padding(start = 4.dp).size(18.dp))
                        }
                        Muted(sub, size = 12)
                        todayMark?.let { Text(it, color = pal.gold, fontSize = 11.5.sp, maxLines = 1) }
                    }
                    if (canArrows) {
                        IconBtn(Ico.Prev, tr("Xem ngày trước", "Previous day"), { offset-- }, tint = pal.ink2, size = 18.dp)
                        IconBtn(Ico.Next, tr("Xem ngày sau", "Next day"), { offset++ }, tint = pal.ink2, size = 18.dp)
                    }
                    if (main != null && !main.none && !viewing) TodayMenu(main, todayState, saver.gate, onOpenProgram, pauseUntil = pauseUntil, onResumed = { pauseTick++ })
                }
                // Dải trượt ngang chọn nhanh ngày: luôn viết đầy đủ "Ngày 0", "Ngày 1", "Ngày 2"... (không viết tắt N.)
                if (canArrows && dayRibbonOpen && main != null) {
                    LazyRow(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items((0 until count).toList()) { i ->
                            val selected = i == viewIndex
                            val isCurrent = i == main.day
                            val label = dayNameAt(i) + if (isCurrent) tr(" · Hôm nay", " · Today") else ""
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) pal.primary else pal.card)
                                    .border(1.dp, if (selected) pal.primary else pal.line, CircleShape)
                                    .clickable { offset = i - main.day }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    label,
                                    color = if (selected) pal.onPrimary else if (isCurrent) pal.accent else pal.ink2,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected || isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (main != null && !main.none) GoldFab("", {
                onEdit(EditTarget(programId = (if (viewing) viewProgram ?: main.program else main.program).id, day = viewIndex, date = editDay?.toEpochDay()))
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
                        tr("Đang xem ${dayNameAt(viewIndex)}. Chuông vẫn kêu theo ${dayNameAt(main.day)} (ngày hiện tại).",
                            "Viewing ${dayNameAt(viewIndex)}. Bells still ring by ${dayNameAt(main.day)} (the current day).") +
                            (if (main.run == null) tr(" Sửa ở đây đổi luôn chương trình gốc.", " Changes here change the original program.") else ""),
                        button = tr("Về ngày hiện tại", "Back to the current day"), onClick = { offset = 0 },
                    )
                }
            }
            if (!viewing && restricted) item(key = "warn") {
                WarnCard(tr("Điện thoại đang hạn chế app. Chuông có thể kêu trễ hoặc không kêu.", "The phone is restricting the app. Bells may ring late or not at all."),
                    tr("Khắc phục", "Fix"), onOpenCheck)
            }
            if (!viewing && missingTones.isNotEmpty()) item(key = "missing") {
                val running = missingTones.count { r -> r.remoteKey?.let { k -> k in dl && dl[k]?.error == null } == true }
                InfoCard(
                    (if (running > 0) tr("Đang tải %d bài nhạc chuông về máy.", "Downloading %d bell sounds.").format(running)
                    else tr("Còn %d bài nhạc chưa tải về máy.", "%d sounds are not on this phone yet.").format(missingTones.size)) +
                        tr(" Nếu đến giờ mà bài chưa tải xong, app phát \"1 tiếng chuông\" thay thế.", " If a sound is missing at bell time, the app plays \"1 bell strike\" instead."),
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
                ) { resumePaused(ctx, saver.gate) { pauseTick++ } }
            }
            if (!viewing && main != null && main.run == null) item(key = "start") {
                PrimaryButton("▸  " + tr("Bắt đầu khóa thiền", "Start a course now"), onStartCourse)
            }
            upcoming?.takeIf { !viewing }?.let { u ->
                item(key = "upcoming") {
                    val d = LocalDate.ofEpochDay(u.first)
                    val whenTxt = if (u.first == today.toEpochDay() + 1) tr("ngày mai, ", "tomorrow, ") + Lang.shortDate(d) else tr("ngày ", "on ") + Lang.shortDate(d)
                    val head = if (u.first < u.zero) tr("%s bắt đầu %s (Ngày -1, trước ngày nhập khóa).", "%s starts %s (Day -1, before the arrival day).")
                        else tr("%s nhập khóa %s.", "%s begins %s.")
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
                        tr("Ngày cuối của khóa. Khóa kết thúc", "Last day of the course. The course ends") +
                            (lastBell?.let { tr(" sau chuông ${it.hhmm()} ${it.name}", " after the ${it.hhmm()} ${it.name} bell") } ?: "") + ". " +
                            (defaultLabel?.let { tr("Từ sáng mai %s app chạy %s.", "From tomorrow morning, %s, the app runs %s.").format(Lang.dm(today.plusDays(1)), it) }
                                ?: tr("Từ sáng mai chưa có Chế độ mặc định nên không chuông nào kêu.", "From tomorrow there is no default mode, so no bells ring.")),
                    )
                }
            }
            // Hết chuông hôm nay thì thẻ ghi chuông kế tiếp của ngày mai hoặc ngày gần nhất có chuông (rà soát thu5, C1, mockup M8e).
            val shownNext = next
            if (!viewing && shownNext != null) item(key = "next") {
                SoftCard(highlight = true) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(pal.gold))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                tr("Kế tiếp ", "Next ") + nextWhen(shownNext.at, today) + " · " + (shownNext.bell?.name ?: Scheduler.TEST_NAME),
                                style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, fontFeatureSettings = "tnum"),
                                color = pal.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Ico.Spk, null, tint = pal.gold, modifier = Modifier.size(13.dp))
                                Muted(" " + tr("Phát qua ", "Through ") + outputText, size = 12)
                            }
                        }
                        val mins = ((shownNext.at - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)
                        Badge(tr("còn ", "in ") + Lang.duration(mins))
                    }
                }
            }
            if (main != null && main.none && !viewing) {
                item(key = "none") {
                    SoftCard {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.material3.Icon(Ico.Bell, null, tint = pal.ink3, modifier = Modifier.size(40.dp))
                            Text(tr("Không có chuông nào trong ngày", "No bells for this day"), color = pal.title, fontWeight = FontWeight.Medium, fontSize = 17.sp)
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
                // Mục 6 (bản 1.3.1, mockup M1): ngày chung hai khóa thì mỗi nhóm chuông có một dòng tên khóa, ngày của khóa,
                // giờ khóa trước kêu đến (hết bài) và giờ khóa sau kêu từ.
                val shared = plan?.shared == true
                val durOf: (Long) -> Long = { id -> tones[id]?.durationMs ?: 0L }
                list.forEachIndexed { idx, (b, d) ->
                    if (shared && d.run != null && (idx == 0 || list[idx - 1].second.run?.id != d.run.id)) {
                        val group = list.filter { it.second.run?.id == d.run.id }.map { it.first }
                        val earlier = plan?.slots?.firstOrNull()?.day?.run?.id == d.run.id
                        val tail = if (earlier) {
                            val end = group.maxOf { vn.chuongthien.app.data.Overlap.span(it, durOf, today.toEpochDay(), conservative = true).end }
                            tr(" · đến %s", " · until %s").format(Courses.hhmm(((end + 59_999) / 60_000).toInt()))
                        } else tr(" · từ %s", " · from %s").format(group.minOf { it.hour * 60 + it.minute }.let(Courses::hhmm))
                        item(key = "group-" + d.run.id) {
                            Text(
                                tr("%s (%s) · Ngày %d", "%s (%s) · Day %d").format(d.courseName, Courses.dm(d.run.startDay), d.num) + tail,
                                Modifier.fillMaxWidth().padding(top = 6.dp), color = pal.ink2, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    if (d.run == null && idx > 0 && list[idx - 1].second.run != null && !restShown) {
                        restShown = true
                        item(key = "rest") { Muted(tr("Sau đó: Chế độ mặc định · ", "Then: default mode · ") + d.label,
                            Modifier.fillMaxWidth().padding(vertical = 6.dp), size = 13) }
                    }
                    item(key = b.id) {
                        val past = bellPast(today, b, { id -> tones[id]?.durationMs ?: 0L }, nowMs)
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
                editDay == null && viewing && main?.run == null -> tr("Xóa khỏi chương trình gốc, các vòng sau cũng không còn chuông này.", "Removed from the original program, so later rounds no longer have this bell.")
                editDay == null -> null
                main?.run != null -> tr("Chỉ xóa trong khóa đang chạy. Lịch gốc giữ nguyên.", "Only removed from the running course. The original program is unchanged.")
                else -> tr("Chỉ xóa trong ngày. Lịch gốc giữ nguyên.", "Only removed for this day. The original program is unchanged.")
            },
        ) {
            deleteAsk = null
            saver.launch(b, null, editDay, deleted = { undo.bellDeleted(ctx, it) })
        }
    }
    if (askMetered) AppDialog(tr("Đang dùng dữ liệu di động", "Using mobile data"), { askMetered = false }, confirm = tr("Vẫn tải", "Download anyway"),
        dismiss = tr("Để sau", "Later"), onConfirm = { askMetered = false; startMissing(ctx) }) {
        Muted(tr("Còn %d bài nhạc cần tải. Tải bằng dữ liệu di động có thể tốn phí. Có Wi-Fi thì tải sẽ không hỏi lại.",
            "%d sounds need downloading. Downloading over mobile data may cost money. On Wi-Fi the app will not ask.").format(missingTones.size))
    }
    // Bấm "Bật lại chuông" trên thông báo: mở màn Hôm nay và hỏi lại (mockup M8b).
    if (PauseUi.ask.value) {
        if (pauseUntil <= 0) MainEffect(Unit) { PauseUi.ask.value = false }
        else AppDialog(tr("Bật lại chuông?", "Resume bells?"), { PauseUi.ask.value = false }, confirm = tr("Bật lại", "Resume"), onConfirm = {
            PauseUi.ask.value = false
            resumePaused(ctx, saver.gate) { pauseTick++ }
        }) {
            Muted(tr("Đang tạm tắt đến %s. Bật lại thì các chuông kế tiếp kêu như bình thường.", "Paused until %s. Resume and the next bells ring as usual.").format(Scheduler.hhmm(pauseUntil)))
        }
    }
    BellSaverDialogs(saver)
}

/** Yêu cầu từ nút "Bật lại chuông" trên thông báo (MainActivity đặt, màn Hôm nay hỏi lại rồi bật). */
object PauseUi {
    val ask = mutableStateOf(false)
}

/** Nút ⋮ góc phải màn Hôm nay (mockup M7a): Tạm tắt chuông, đưa ngày này vào lịch gốc, khôi phục theo lịch gốc, mở lịch gốc, ⓘ giải thích. */
@Composable
internal fun TodayMenu(main: Plan.Day, state: TodayEdit.State?, gate: Gate, onOpenProgram: (Long) -> Unit, pauseUntil: Long = 0L, onResumed: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var askSync by remember { mutableStateOf(false) }
    var askRestore by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    var pause by remember { mutableStateOf(false) }
    val src = state?.source ?: main.program.takeIf { main.program.runOf == null }
    Box {
        IconBtn(Ico.More, tr("Tùy chọn màn hình \"Hôm nay\"", "\"Today\" screen options"), { open = true })
        DropdownMenu(open, { open = false }, containerColor = pal.card) {
            // Đang tạm tắt thì dòng đầu là Bật lại chuông (mockup M8a, anh dặn 18/12/2026: có nút để hủy tạm tắt).
            // Bản 1.4: trên Bell Remote, Tạm tắt / Bật lại đi bằng lệnh trực tiếp ở màn một máy (R2), không ở đây.
            if (vn.chuongthien.app.BuildConfig.REMOTE) {} else if (pauseUntil > 0) DropdownMenuItem(
                text = {
                    Column {
                        Text(tr("Bật lại chuông", "Resume bells"))
                        Muted(tr("Đang tạm tắt đến %s", "Paused until %s").format(Scheduler.hhmm(pauseUntil)), size = 12)
                    }
                },
                leadingIcon = { Icon(Ico.Play, null, tint = pal.ink2) },
                onClick = { open = false; resumePaused(ctx, gate, onResumed) },
            ) else DropdownMenuItem(
                text = { Text(tr("Tạm tắt chuông", "Pause bells")) },
                leadingIcon = { Icon(Ico.Pause, null, tint = pal.ink2) },
                onClick = { open = false; pause = true },
            )
            HorizontalDivider(color = pal.line)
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
            HorizontalDivider(color = pal.line)
            DropdownMenuItem(text = { Text(tr("Tìm hiểu về sửa chuông trong ngày", "About changing bells for the day")) }, leadingIcon = { Icon(Ico.Info, null, tint = pal.ink2) }, onClick = { open = false; help = true })
        }
    }
    if (pause) PauseSheet(onDismiss = { pause = false })
    if (help) AppDialog(tr("Sửa chuông trên màn hình \"Hôm nay\"", "Changing bells on the \"Today\" screen"), { help = false }, confirm = tr("Đã hiểu", "OK"), onConfirm = { help = false }, dismiss = null) {
        HelpText(todayHelp())
    }
    if (askSync && src != null) {
        val day = src.dayName(main.day)
        AppDialog(
            tr("Cập nhật ngày này vào lịch gốc?", "Save this day to the original program?"), { askSync = false },
            confirm = tr("Cập nhật", "Save"),
            onConfirm = {
                askSync = false
                gate.require(Act.TODAY_TO_SOURCE, tr("Cập nhật vào lịch gốc cần mật khẩu.", "Saving to the original program needs the password.")) {
                    scope.launch(UiMain) {
                        TodayEdit.saveToSource(ctx, main)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                    }
                }
            },
        ) {
            Text(day + " · " + src.label, color = pal.ink, fontWeight = FontWeight.Medium)
            Muted(tr("Toàn bộ chuông trong ngày (kể cả chuông đang tắt) sẽ thay cho các chuông của %s trong %s. Các ngày khác không đổi.",
                "All of this day's bells (including those switched off) replace the bells of %s in %s. Other days stay the same.").format(day, src.label) +
                if (src.isCourse) tr(" Các khóa sau dùng chương trình này cũng đổi theo.", " Later courses using this program change too.") else "")
        }
    }
    if (askRestore && src != null) AppDialog(
        tr("Khôi phục ngày này theo lịch gốc?", "Restore this day from the original program?"), { askRestore = false },
        confirm = tr("Khôi phục", "Restore"), danger = true,
        onConfirm = {
            askRestore = false
            gate.requireToday(main.date, tr("Sửa chuông trên màn hình \"Hôm nay\" cần mật khẩu.", "Changing bells on the \"Today\" screen needs the password.")) {
                scope.launch(UiMain) {
                    TodayEdit.restore(ctx, main)
                    Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                }
            }
        },
    ) {
        Muted(tr("Bỏ mọi thay đổi trong ngày; chuông trở lại theo %s của %s.", "Discards this day's changes; bells follow %s of %s again.").format(src.dayName(main.day), src.label))
    }
}

/** Giải thích cách sửa chuông ở Hôm nay (menu ⋮). Dòng "- " là gạch đầu dòng, xem [HelpText]. */
fun todayHelp() = tr(
    "Thay đổi trên màn hình \"Hôm nay\" chỉ áp dụng trong ngày. Từ ngày mai, chuông chạy lại theo lịch gốc.\n- Muốn giữ lâu dài: ⋮ › Cập nhật ngày này vào lịch gốc.\n- Muốn bỏ thay đổi: ⋮ › Khôi phục ngày này theo lịch gốc.\n- Bấm mũi tên xem ngày khác rồi sửa: Chế độ mặc định thì đổi luôn chương trình gốc; khóa thiền đang chạy thì chỉ đổi khóa đang chạy.",
    "Changes on the \"Today\" screen apply to the current day only. From tomorrow, bells follow the original program again.\n- To keep them: ⋮ › Save this day to the original program.\n- To drop them: ⋮ › Restore this day from the original program.\n- Changing bells after tapping the arrows to view another day: in the default mode this changes the original program; in a running course it changes the running course only.",
)

/** Giờ chuông kế tiếp trên thẻ Kế tiếp: hôm nay chỉ ghi giờ; ngày mai "ngày mai 04:00"; xa hơn "20/12 04:00" (mockup M8e). */
fun nextWhen(at: Long, today: LocalDate): String {
    val d = Plan.dateOf(at)
    return when (d) {
        today -> Scheduler.hhmm(at)
        today.plusDays(1) -> tr("ngày mai ", "tomorrow ") + Scheduler.hhmm(at)
        else -> Lang.dm(d) + " " + Scheduler.hhmm(at)
    }
}

/**
 * Bật lại chuông đang tạm tắt (thẻ "Đang tạm tắt", menu ⋮, nút trên thông báo; mockup M8a, M8b). Hỏi mật khẩu như Tạm tắt
 * nếu thao tác này được chọn trong Quản trị.
 */
fun resumePaused(ctx: android.content.Context, gate: Gate, done: () -> Unit = {}) {
    gate.require(Act.PAUSE, tr("Bật lại chuông cần mật khẩu.", "Resuming bells needs the password.")) {
        val p = Prefs(ctx)
        p.pauseUntil = 0; p.pauseFrom = 0
        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.EDITED)
        done()
    }
}

/** Chuông đã qua chưa: theo giờ bắt đầu kêu thật (chuông "Kết thúc lúc" bắt đầu sớm hơn giờ chuông; rà soát thu5, B6). */
fun bellPast(date: LocalDate, b: Bell, dur: (Long) -> Long, nowMs: Long): Boolean = Scheduler.startOf(date, b, dur) < nowMs

/**
 * Chương trình nhận thao tác khi đang xem ngày khác trên màn Hôm nay (rà soát thu5, A1, B1): Chế độ mặc định là chương trình
 * gốc (không phải bản sửa riêng của hôm nay, bản đó bị bỏ khi hết ngày); khóa thiền đang chạy là bản chạy riêng của khóa.
 */
fun viewTarget(main: Plan.Day): vn.chuongthien.app.data.Program = if (main.run == null) main.origin else main.program
