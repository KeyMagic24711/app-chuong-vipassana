package vn.chuongthien.app.ui

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import vn.chuongthien.app.data.EditUndo
import vn.chuongthien.app.data.BellScope
import vn.chuongthien.app.data.CourseOpt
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

/** Chuông sẽ kêu ra đâu (mục AO): để loa điện thoại mà đang nối thiết bị ngoài thì kêu cả hai. */
@Composable
fun rememberSpeakerText(): String {
    val ctx = LocalContext.current
    val conn = rememberConnected()
    val (text, ext) = rememberOutputLine()
    val phone = tr("Loa điện thoại", "Phone speaker")
    val name = conn?.let { it.name.ifEmpty { if (it.wired) tr("Tai nghe dây", "Wired headphones") else tr("Loa Bluetooth", "Bluetooth speaker") } }
    return if (conn != null && !Prefs(ctx).externalOnly) tr("Loa điện thoại và %s", "Phone speaker and %s").format(name) else if (ext) text else phone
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

/** Đồng hồ của màn Hôm nay; test đặt giờ cố định để ảnh chụp không đổi theo giờ chạy. */
internal var clock: () -> Long = System::currentTimeMillis
private fun clockNow(): java.time.LocalDateTime = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(clock()), java.time.ZoneId.systemDefault())

/** Dòng ngắn mô tả nhạc của chuông. */
fun soundLabel(b: Bell, tones: Map<Long, Ringtone>, courseDay: Int? = null): String {
    val one = tr("1 tiếng chuông", "1 bell strike")
    val e = Ext.parse(b.parts) ?: return tones[b.ringtoneId]?.label ?: one
    return when (e.mode) {
        Ext.ROTATE -> tr("Đổi theo ngày", "By day") + " · " + (e.parts.firstOrNull()?.items?.size ?: 0)
        Ext.COMBO -> if (e.isExtraSong()) {
            // Phát thêm bài: ghi tên cả hai, "9 tiếng chuông + Bài tụng" hoặc "3 tiếng chuông + Doha theo ngày".
            val extra = e.parts[1]
            val first = e.parts[0].let { p -> if (p.rotate) tr("mỗi ngày một bài", "one per day") else p.items.firstOrNull()?.firstOrNull()?.let { tones[it]?.label } ?: one }
            if (extra.disabled) return first
            val name = when {
                extra.byDay && courseDay != null -> extra.items.getOrNull(extra.itemFor(0, courseDay))?.firstOrNull()?.let { tones[it]?.label } ?: tr("theo ngày", "by day")
                extra.byDay -> {
                    val isDoha = extra.items.firstOrNull()?.firstOrNull()?.let { tones[it]?.remoteKey?.contains("/dohas/") } == true
                    if (isDoha) tr("Doha theo ngày", "Doha by day") else tr("mỗi ngày một bài", "one per day")
                }
                extra.rotate -> tr("mỗi ngày một bài", "one per day")
                else -> extra.items.firstOrNull()?.firstOrNull()?.let { tones[it]?.label } ?: one
            }
            first + " + " + name
        } else tr("Kết hợp ${e.parts.size} phần", "${e.parts.size} parts")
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
    val scope = rememberCoroutineScope()
    val remote = vn.chuongthien.app.BuildConfig.REMOTE
    val ringtones by db.ringtones().observeAll().collectAsState(emptyList(), UiMain)
    val tones = remember(ringtones) { ringtones.associateBy { it.id } }
    val durOf: (Long) -> Long = { id -> tones[id]?.durationMs ?: 0L }
    val allBells by db.bells().observeAll().collectAsState(emptyList(), UiMain)
    val progIds by db.programs().observeIds().collectAsState(emptyList(), UiMain)
    val runs by db.runs().observeAll().collectAsState(emptyList(), UiMain)
    val resume = rememberResumeTick()
    // Bản 1.4: Bell Remote không reo chuông nên không cảnh báo quyền của chính điện thoại.
    var lowBattery by remember { mutableStateOf<Int?>(null) }
    if (!remote) DisposableEffect(Unit) {
        val r = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context, i: android.content.Intent) {
                lowBattery = vn.chuongthien.app.alarm.Maint.battery(c, i).takeIf { !it.charging && it.pct < vn.chuongthien.app.tuxa.Events.LOW }?.pct
            }
        }
        ctx.registerReceiver(r, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        onDispose { ctx.unregisterReceiver(r) }
    }
    val restricted = remember(resume) { !remote && Checks.restricted(ctx) }
    val prefs = remember { Prefs(ctx) }
    val saver = rememberBellSaver()
    val undo = LocalUndo.current
    val pinOpen by vn.chuongthien.app.data.Pin.open.collectAsState(UiMain)
    val locked = remember(resume, pinOpen) { !remote && vn.chuongthien.app.data.Pin.locked(ctx) }
    // Bản 1.3 (Q11, mockup M4e): bài nhạc chuông đang dùng mà chưa có file trên máy (sau khi cài bản cloud).
    val dl by vn.chuongthien.app.data.Library.active.collectAsState(UiMain)
    var missingTones by remember { mutableStateOf<List<Ringtone>>(emptyList()) }
    var askMetered by remember { mutableStateOf(false) }
    MainEffect(ringtones, allBells, dl.size) {
        missingTones = vn.chuongthien.app.data.Library.missingUsed(ctx)
        // Còn bài thiếu (sau khi cài cloud, khôi phục sao lưu): hẹn tự tải khi có Wi-Fi (rà soát 17/12/2026, mục 3).
        if (missingTones.isNotEmpty()) vn.chuongthien.app.data.MissingSounds.scheduleWifi(ctx)
    }

    var now by remember { mutableStateOf(clockNow().toLocalTime()) }
    var today by remember { mutableStateOf(clockNow().toLocalDate()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockNow().let { now = it.toLocalTime(); today = it.toLocalDate() }
            delay(15_000)
        }
    }
    var pauseTick by remember { mutableIntStateOf(0) }
    val pauseUntil = remember(pauseTick, now, resume) { prefs.pauseUntil.takeIf { it > clock() } ?: 0L }
    val held = remember(pauseTick, now, resume) { prefs.held(clock()) }

    /** Xem ngày khác của chương trình đang chạy (số ngày lệch so với hôm nay); chuông vẫn kêu theo hôm nay. */
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var plan by remember { mutableStateOf<Plan.DayPlan?>(null) }
    var bells by remember { mutableStateOf<List<Pair<Bell, Plan.Day>>?>(null) }
    var tomorrow by remember { mutableStateOf<List<Pair<Bell, Plan.Day>>>(emptyList()) }
    var upcoming by remember { mutableStateOf<Courses.Info?>(null) }
    var defaultLabel by remember { mutableStateOf<String?>(null) }
    MainEffect(today, resume, progIds, runs, allBells, prefs.defaultProgramId) {
        // Qua nửa đêm vào ngày khóa mà app vẫn mở: tạo bản chạy riêng trước, để sửa chuông hôm nay không đụng chương trình gốc.
        Courses.ensureCopies(ctx)
        plan = Plan.of(ctx, today)
        bells = Plan.allBellsOn(ctx, today)
        tomorrow = Plan.bellsOn(ctx, today.plusDays(1))
        upcoming = Courses.list(ctx).filter { (it.state == Courses.UPCOMING || it.prep) && it.zero - today.toEpochDay() in 1..3 && it.run.id != plan?.main?.run?.id }.minByOrNull { it.zero }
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
    val viewDate = if (main?.run != null) today.plusDays((viewIndex - main.day).toLong()) else today.plusDays(offset.toLong())
    val viewPast = viewing && viewDate < today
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
        bells?.let { l -> vn.chuongthien.app.data.Overlap.marks(l.map { it.first }, durOf, today.toEpochDay(), around = around) }.orEmpty()
    }
    val viewWarns = remember(viewBells, tones, viewAround) {
        vn.chuongthien.app.data.Overlap.marks(viewBells, durOf, today.toEpochDay(), conservative = true, around = viewAround)
    }

    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    MainEffect(bells, now, pauseTick) { next = Scheduler.computeNext(ctx, clock()) }
    // Chuông đã qua tính theo giờ bắt đầu kêu thật (chuông "Kết thúc lúc" bắt đầu sớm hơn giờ chuông; rà soát thu5, B6).
    val nowMs = remember(now, today) { clock() }

    // Bản 1.6: kết quả từng chuông đã qua (thay màn Lịch sử riêng) và chuông lỡ của hôm nay.
    val resultDate = if (viewing) viewDate else today
    var log by remember { mutableStateOf<List<vn.chuongthien.app.data.HistoryEntry>>(emptyList()) }
    MainEffect(resultDate, now, resume, bells) {
        val from = vn.chuongthien.app.data.Missed.since(resultDate)
        log = if (remote) emptyList() else db.history().range(from, vn.chuongthien.app.data.Missed.since(resultDate.plusDays(1)))
    }
    val missed by remember(today) { db.history().observeMissed(vn.chuongthien.app.data.Missed.since(today)) }.collectAsState(emptyList(), UiMain)

    var deleteAsk by remember { mutableStateOf<Bell?>(null) }
    var delOnly by remember { mutableStateOf<ScopeAsk.Option?>(null) }
    var ask by remember { mutableStateOf<ScopeAsk?>(null) }
    var noMore by remember { mutableStateOf<Bell?>(null) }
    // Mục E (1.6b): giờ thiền chung chiều Ngày 1 và Doha buổi sáng của khóa đang chạy.
    var opt by remember { mutableStateOf<CourseOpt.State?>(null) }
    var lackDoha by remember { mutableStateOf<Pair<List<Ringtone>, Long>?>(null) }
    MainEffect(main?.program?.id, main?.run?.meta, allBells, dl.size) {
        val s = main?.takeIf { it.run != null }?.let { CourseOpt.of(db, it.program) }?.takeIf { it.any }
        opt = s
        lackDoha = if (s?.doha == true && !remote) CourseOpt.missingDoha(ctx, main!!.program.id).takeIf { it.first.isNotEmpty() } else null
    }
    val nowMin = now.hour * 60 + now.minute
    // Hôm nay khác lịch gốc không (xem TodayEdit); xem ngày khác của Chế độ mặc định thì sửa thẳng lịch gốc.
    var todayState by remember { mutableStateOf<TodayEdit.State?>(null) }
    MainEffect(main, allBells, progIds) { todayState = main?.let { TodayEdit.state(ctx, it) } }
    val todayMark = todayState?.takeIf { !viewing }?.let { st ->
        when {
            st.source == null -> tr("Mẫu khóa đã bị xóa", "Template deleted")
            st.outside -> tr("Ngày này không còn trong mẫu khóa", "Day no longer in the template")
            st.differs -> tr("Đã sửa riêng trong ngày", "Changed for this day")
            else -> null
        }
    }
    /** Đổi lựa chọn của khóa đang chạy: chỉ bản chạy riêng, hỏi mật khẩu như sửa chuông hôm nay, có Hoàn tác. */
    fun setOpt(early: Boolean? = null, doha: Boolean? = null) {
        val run = main?.run ?: return
        saver.gate.requireToday(today, tr("Sửa chuông trên màn hình \"Hôm nay\" cần mã PIN.", "Changing bells on the \"Today\" screen needs the PIN.")) {
            scope.launch(UiMain) {
                val snap = vn.chuongthien.app.data.EditUndo.around(ctx, main.program.id)
                if (doha == false) CourseOpt.stopIfPlaying(ctx, db.bells().program(main.program.id).filter(CourseOpt::isDoha), today, main.day)
                try { Courses.checked(ctx) { CourseOpt.change(ctx, run, early, doha) } } catch (e: Courses.ClashException) {
                    saver.clash.value = Courses.bellMessage(e.clash, main.program.id)
                    return@launch
                } catch (e: CourseOpt.SameMinute) { saver.clash.value = e.text; return@launch }
                Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                val said = opt?.let { CourseOpt.said(it, early, doha) }.orEmpty()
                undo?.offer(UndoState.Item(said, undo = {
                    vn.chuongthien.app.data.EditUndo.restore(ctx, snap)
                    db.runs().get(run.id)?.let { db.runs().update(it.copy(meta = run.meta)) }
                }))
            }
        }
    }
    /** Bật tắt một chuông hôm nay: đổi ngay cho riêng ngày đó, có Hoàn tác (mục R). */
    fun toggle(b: Bell, on: Boolean, date: LocalDate?) {
        scope.launch(UiMain) {
            val snap = vn.chuongthien.app.data.EditUndo.around(ctx, b.programId, date?.toEpochDay())
            saver.launch(b, b.copy(enabled = on), date, done = {
                if (date != null) undo?.offer(UndoState.Item(
                    if (viewing) (if (on) tr("Đã bật cho ngày này", "On for this day") else tr("Đã tắt cho ngày này", "Off for this day"))
                    else if (on) tr("Đã bật cho hôm nay", "On for today") else tr("Đã tắt cho hôm nay", "Off for today"),
                    undo = { vn.chuongthien.app.data.EditUndo.restore(ctx, snap) },
                ))
            })
        }
    }
    /** Xóa từ menu giữ chuông: hỏi ngày như trong bảng Sửa chuông. */
    fun askDelete(b: Bell, date: LocalDate?) {
        scope.launch(UiMain) {
            val w = date?.let { BellScope.where(ctx, b, it) }
            if (w?.past == true && w.course && w.later.isEmpty()) { noMore = b; return@launch }
            val a = w?.let { x -> scopeAsk(ctx, saver, undo, x, b, if (x.past) BellScope.nextOf(ctx, b, x) else null, null, date) {} }
            if (a?.must == true) ask = a else { delOnly = a?.options?.firstOrNull(); deleteAsk = b }
        }
    }
    val editDay: LocalDate? = if (viewing && main?.run == null) null else today

    // Mẫu 12.3: khóa thiền thì "Ngày 3" to, dòng dưới là ngày thật và tên khóa; ngày thường thì ngày thật, dòng dưới là tên lịch đang chạy.
    val inCourse = main?.run != null
    val canArrows = main != null && !main.none && count > 1
    val title = when {
        main == null -> ""
        inCourse || canArrows -> dayNameAt(viewIndex)
        else -> Lang.shortDate(today)
    }
    val sub = when {
        main == null -> ""
        plan?.shared == true && !viewing -> Lang.shortDate(today) + " · " + tr("Hai khóa chung ngày này", "Two courses share this day")
        inCourse -> Lang.shortDate(viewDate) + " · " + main!!.courseName
        canArrows -> Lang.shortDate(viewDate) + " · " + main!!.label
        main.none -> tr("Không có khóa, chưa chọn lịch ngày thường", "No course, no everyday schedule chosen")
        else -> main.label
    }
    var pickDay by remember { mutableStateOf(false) }
    var showPast by rememberSaveable { mutableStateOf(false) }
    val addLabel = tr("Thêm chuông", "Add bell")
    val canAdd = main != null && !main.none && !viewPast
    val add: () -> Unit = {
        if (main != null) onEdit(EditTarget(programId = (if (viewing) viewProgram ?: main.program else main.program).id, day = viewIndex, date = editDay?.toEpochDay()))
    }

    Scaffold(
        containerColor = pal.page,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(pal.page).statusBarsPadding().heightIn(min = 60.dp).padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Ngày thường: chừa bên trái bằng nút ⋮ để tên ngày nằm đúng giữa (Mẫu 41.4).
                if (!canArrows) Spacer(Modifier.width(48.dp))
                if (canArrows) IconBtn(Ico.Prev, tr("Xem ngày trước", "Previous day"), { offset-- }, tint = pal.ink)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).then(if (canArrows) Modifier.clickable { pickDay = true } else Modifier).padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(title, color = pal.title, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text(sub, color = pal.ink2, fontSize = 13.sp, lineHeight = 17.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                if (canArrows) IconBtn(Ico.Next, tr("Xem ngày sau", "Next day"), { offset++ }, tint = pal.ink)
                if (main != null) TodayMenu(main, todayState, saver.gate, onOpenProgram, pauseUntil = pauseUntil, onResumed = { pauseTick++ }, opt = opt, onDoha = { setOpt(doha = it) }, onStartCourse = onStartCourse, onSchedule = onSchedule, viewing = viewing)
            }
        },
        floatingActionButton = { if (canAdd) AddFab(addLabel, add) },
    ) { pad ->
        val room = skyRoom(SKY_TODAY)
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (room) item(key = "sky") { Spacer(Modifier.height(74.dp)) }
            item(key = "status") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (locked) StatusLine(tr("Đang khóa sửa", "Editing is locked"), tr("Mở khóa", "Unlock"), icon = Ico.Lock) {
                        saver.gate.pin(tr("Nhập mã PIN để sửa chuông.", "Enter the PIN to edit bells.")) {}
                    }
                    when {
                        viewing -> StatusLine(
                            if (viewPast) tr("Ngày đã qua", "Past day")
                            else tr("Chuông vẫn kêu theo %s", "Bells still ring by %s").format(dayNameAt(main!!.day)) +
                                (if (!inCourse) tr(". Sửa ở đây đổi luôn mẫu khóa", ". Changes here change the template") else ""),
                            tr("Về hôm nay", "Back to today"),
                        ) { offset = 0 }
                        remote || main == null -> {}
                        else -> {
                            val lost = missed.lastOrNull()
                            if (held) StatusLine(tr("Đang tạm tắt chuông", "Bells are paused"))
                            else if (pauseUntil > 0) StatusLine(
                                tr("Đang tạm tắt chuông đến %s", "Bells paused until %s").format(untilText(pauseUntil, today)), tr("Bật lại", "Resume"),
                            ) { resumePaused(ctx, saver.gate) { pauseTick++ } }
                            if (lost != null) AlertBox(
                                tr("Chuông %s không kêu", "The %s bell did not ring").format(Scheduler.hhmm(lost.scheduledAt)) + if (missed.size > 1) tr(" (và %d chuông trước)", " (and %d earlier)").format(missed.size - 1) else "",
                                onDismiss = { scope.launch(UiMain) { vn.chuongthien.app.data.Missed.clear(ctx, missed) } },
                            )
                            // 1.6d (E11): pin yếu ban ngày, cắm sạc là tự mất.
                            lowBattery?.let { AlertBox(tr("Pin còn %d%%, chưa cắm sạc. Hết pin thì chuông không kêu.", "Battery at %d%%, not charging. If it runs out, the bells will not ring.").format(it)) }
                            if (restricted) AlertBox(tr("Máy đang hạn chế app, chuông có thể trễ", "The phone restricts the app; bells may be late"), tr("Khắc phục", "Fix"), onClick = onOpenCheck)
                            // Bài Doha thiếu có dòng riêng bên dưới, không đếm hai lần.
                            val lack = lackDoha?.first.orEmpty().map { it.id }.toSet()
                            val others = missingTones.filter { it.id !in lack }
                            if (others.isNotEmpty()) {
                                val running = others.count { r -> r.remoteKey?.let { k -> k in dl && dl[k]?.error == null } == true }
                                if (running > 0) StatusLine(tr("Đang tải %d bài nhạc chuông về máy", "Downloading %d bell sounds").format(running))
                                else AlertBox(tr("Còn %d bài nhạc chưa tải về máy", "%d sounds are not on this phone yet").format(others.size), tr("Tải ngay", "Download now")) {
                                    if (vn.chuongthien.app.data.Library.metered(ctx)) askMetered = true else startMissing(ctx)
                                }
                            }
                            // Mục AO (1.6b, Mẫu 41.4): luôn cho biết chuông sẽ kêu ra đâu, kể cả khi có dòng báo khác.
                            Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Ico.Vol, null, tint = pal.ok, modifier = Modifier.padding(end = 6.dp).size(16.dp))
                                Text(tr("Kêu ra: ", "Plays on: ") + rememberSpeakerText(), color = pal.ok, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (!viewing) {
                        todayMark?.let { Muted(it, size = 13, color = pal.gold) }
                        upcoming?.let { u ->
                            val d = LocalDate.ofEpochDay(u.zero)
                            Muted(tr("%s bắt đầu %s", "%s starts %s").format(Courses.runLabel(u.name),
                                if (u.zero == today.toEpochDay() + 1) tr("ngày mai", "tomorrow") else Lang.shortDate(d)), size = 13)
                        }
                    }
                }
            }
            if (main != null && main.none && !viewing) item(key = "none") {
                SoftCard {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Ico.Bell, null, tint = pal.ink3, modifier = Modifier.size(40.dp))
                        Text(tr("Không có chuông nào trong ngày", "No bells for this day"), color = pal.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Muted(tr("Không có khóa thiền nào đang chạy và chưa chọn Chế độ mặc định.", "No course is running and no default mode is chosen."), size = 13)
                        OutlineButton(tr("Chọn Chế độ mặc định", "Choose a default mode"), onPrograms)
                        OutlineButton(tr("Thêm lịch khóa thiền", "Add a course"), onSchedule)
                    }
                }
            }
            val o = opt
            // Hỏi từ Ngày -1 tới trước giờ thiền chung chiều Ngày 1; sau đó Doha chỉ còn trong menu ⋮.
            if (o != null && main != null && !viewing && !locked && o.sit != null && CourseOpt.sitOpen(o.sit, main.day, nowMin)) item(key = "opt") {
                val day1 = main.day == o.sit.day
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CourseOptBlock(o, o.early, o.doha, today = day1, dohaPassed = day1 && nowMin >= o.dohaAt, { setOpt(early = it) }, { setOpt(doha = it) })
                }
            }
            lackDoha?.takeIf { !viewing }?.let { (l, size) -> item(key = "lack") {
                val busy = l.any { r -> r.remoteKey?.let { k -> dl[k]?.let { it.error == null } } == true }
                val text = tr("Thiếu %d bài Doha", "%d Doha songs missing").format(l.size) + if (size > 0) " (${vn.chuongthien.app.data.Library.size(size)})" else ""
                if (busy) StatusLine(text, modifier = Modifier.padding(horizontal = 6.dp))
                else AlertBox(text, tr("Tải ngay", "Download now"), Modifier.padding(horizontal = 6.dp)) { if (vn.chuongthien.app.data.Library.metered(ctx)) askMetered = true else startMissing(ctx) }
            } }
            val gold: (Bell) -> Boolean = { b -> o?.early == true && o.sit != null && b.day == o.sit.day && main?.program?.id == b.programId && o.sit.moves.any { it.to == b.hour * 60 + b.minute } }
            if (viewing) {
                if (viewBells.isEmpty()) item(key = "empty") { EmptyBells() }
                val viewCourseDay = main?.program?.num(viewIndex)
                items(viewBells, key = { "v" + it.id }) { b ->
                    BellCard(
                        b = b, ringtoneName = soundLabel(b, tones, viewCourseDay), past = viewPast, readOnly = viewPast, locked = locked,
                        result = if (viewPast) bellResult(b, log, true) else null,
                        onEdit = { onEdit(EditTarget(bellId = b.id, date = editDay?.toEpochDay())) },
                        onDuplicate = { onEdit(EditTarget(copyOf = b.id, date = editDay?.toEpochDay())) },
                        onDelete = { askDelete(b, editDay) },
                        onToggle = { on -> toggle(b, on, editDay) }, mark = gold(b),
                        warn = if (viewPast) null else viewWarns[b.id],
                    )
                }
            } else {
                // Không có chương trình nào chạy (vd. vừa Dừng khóa mà chưa đặt Chế độ mặc định): chỉ hiện trạng thái trống.
                val list = if (main?.none == true) emptyList() else bells.orEmpty()
                val gone = list.filter { bellPast(today, it.first, durOf, nowMs) }
                val left = list.filter { !bellPast(today, it.first, durOf, nowMs) }
                if (bells != null && list.isEmpty() && main?.none == false) item(key = "empty") { EmptyBells() }
                if (gone.isNotEmpty()) item(key = "past") {
                    val bad = gone.count { bellResult(it.first, log, false)?.bad == true }
                    val rang = gone.size - bad
                    StatusLine(
                        when {
                            bad == 0 -> tr("%d chuông đã qua", "%d bells passed").format(rang)
                            rang == 0 -> tr("%d chuông lỡ", "%d missed").format(bad)
                            else -> tr("%d chuông đã qua, %d chuông lỡ", "%d bells passed, %d missed").format(rang, bad)
                        },
                        if (showPast) tr("Ẩn", "Hide") else tr("Hiện", "Show"), icon = Ico.Check, modifier = Modifier.padding(horizontal = 6.dp),
                    ) { showPast = !showPast }
                }
                var restShown = false
                // Mục 6 (bản 1.3.1, mockup M1): ngày chung hai khóa thì mỗi nhóm chuông có một dòng tên khóa, ngày của khóa,
                // giờ khóa trước kêu đến (hết bài) và giờ khóa sau kêu từ.
                val shared = plan?.shared == true
                val shown = if (showPast) list else left
                shown.forEachIndexed { idx, (b, d) ->
                    if (shared && d.run != null && (idx == 0 || shown[idx - 1].second.run?.id != d.run.id)) {
                        val group = list.filter { it.second.run?.id == d.run.id }.map { it.first }
                        val earlier = plan?.slots?.firstOrNull()?.day?.run?.id == d.run.id
                        val tail = if (earlier) {
                            val end = group.maxOf { vn.chuongthien.app.data.Overlap.span(it, durOf, today.toEpochDay(), conservative = true).end }
                            tr(" · đến %s", " · until %s").format(Courses.hhmm(((end + 59_999) / 60_000).toInt()))
                        } else tr(" · từ %s", " · from %s").format(group.minOf { it.hour * 60 + it.minute }.let(Courses::hhmm))
                        item(key = "group-" + d.run.id) {
                            Text(
                                tr("%s (%s) · Ngày %d", "%s (%s) · Day %d").format(d.courseName, Courses.dm(d.run.startDay), d.num) + tail,
                                Modifier.fillMaxWidth().padding(top = 6.dp, start = 6.dp), color = pal.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (d.run == null && idx > 0 && shown[idx - 1].second.run != null && !restShown) {
                        restShown = true
                        item(key = "rest") { Muted(plan?.backFrom?.let { m -> tr("Từ %s theo %s", "From %s: %s").format(Courses.hhmm(m), d.label) } ?: (tr("Sau đó: Chế độ mặc định · ", "Then: default mode · ") + d.label),
                            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), size = 13) }
                    }
                    item(key = b.id) {
                        val past = bellPast(today, b, durOf, nowMs)
                        BellCard(
                            b = b, ringtoneName = soundLabel(b, tones, d.program.num(b.day)), past = past, locked = locked,
                            result = if (past) bellResult(b, log, false) else null,
                            next = next?.let { it.bell?.id == b.id && Plan.dateOf(it.at) == today } == true && !past,
                            onEdit = { onEdit(EditTarget(bellId = b.id, date = editDay?.toEpochDay())) },
                            onDuplicate = { onEdit(EditTarget(copyOf = b.id, date = editDay?.toEpochDay())) },
                            onDelete = { askDelete(b, editDay) },
                            onToggle = { on -> toggle(b, on, editDay) }, mark = gold(b),
                            later = if (past) vn.chuongthien.app.data.LaterNote.of(ctx, today, b) else null,
                            warn = warns[b.id],
                        )
                    }
                }
                if (list.isNotEmpty() && left.isEmpty()) item(key = "done") {
                    val far = next?.takeIf { it.bell != null && Plan.dateOf(it.at) > today.plusDays(1) }
                    Muted(tr("Hết chuông hôm nay.", "No more bells today.") + (far?.let { tr(" Chuông kế tiếp %s.", " Next bell %s.").format(nextWhen(it.at, today)) } ?: ""),
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp), size = 14)
                }
                if (main?.run != null && main.day == count - 1 && list.isNotEmpty() && plan?.backFrom == null) item(key = "end") {
                    Muted(tr("Hết khóa · sáng mai bắt đầu %s", "Course over · tomorrow morning starts %s").format(defaultLabel ?: tr("Chế độ mặc định", "the default mode")),
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), size = 13)
                }
                // Còn chỗ thì nối sang chuông ngày mai (chỉ xem), cho đủ khoảng 10 hàng.
                val room = 10 - left.size
                if (room > 0 && tomorrow.isNotEmpty() && bells != null) {
                    val td = tomorrow.first().second
                    item(key = "tomorrow") {
                        SectionLabel(tr("Ngày mai", "Tomorrow") + (if (td.run != null) " · " + (if (td.program.numbered) Lang.dayName(td.num) else td.program.dayName(td.day)) else ""),
                            Modifier.padding(horizontal = 6.dp), right = tr("%d chuông", "%d bells").format(tomorrow.size))
                    }
                    items(tomorrow.take(room), key = { "t" + it.first.id }) { (b, d) ->
                        BellCard(b, soundLabel(b, tones, d.program.num(b.day)), past = false, onEdit = {}, onDuplicate = {}, onDelete = {}, onToggle = {}, readOnly = true,
                            next = left.isEmpty() && next?.let { it.bell?.id == b.id && Plan.dateOf(it.at) == today.plusDays(1) } == true)
                    }
                }
            }
        }
    }

    if (pickDay && main != null) {
        val per = remember(allBells, main.program.id) { allBells.filter { it.programId == (if (main.run == null) main.origin else main.program).id }.groupingBy { it.day }.eachCount() }
        DayPickSheet((0 until count).map { i -> DayPick(i, dayNameAt(i), today.plusDays((i - main.day).toLong()), per[i] ?: 0, i == main.day) }, viewIndex, { pickDay = false }) { i ->
            offset = i - main.day; pickDay = false
        }
    }
    deleteAsk?.let { b ->
        DeleteBellDialog(
            b, onDismiss = { deleteAsk = null },
            where = when {
                editDay == null && viewing && main?.run == null -> tr("Xóa khỏi mẫu khóa, các vòng sau cũng không còn chuông này.", "Removed from the template, so later rounds no longer have this bell.")
                editDay == null -> null
                main?.run != null -> tr("Chỉ xóa trong khóa đang chạy. Mẫu khóa giữ nguyên.", "Only removed from the running course. The template is unchanged.")
                else -> tr("Chỉ xóa trong ngày. Mẫu khóa giữ nguyên.", "Only removed for this day. The template is unchanged.")
            },
        ) {
            deleteAsk = null
            delOnly?.go?.invoke() ?: saver.launch(b, null, editDay, deleted = { undo.bellDeleted(ctx, it) })
        }
    }
    ask?.let { ScopeSheet(it) { ask = null } }
    noMore?.let { b -> NoMoreDaysSheet(b, main?.program?.runOf?.let { id -> { onOpenProgram(id) } }) { noMore = null } }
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

@Composable
private fun EmptyBells() = Muted(tr("Chưa có chuông nào. Bấm nút + để thêm.", "No bells yet. Tap + to add one."),
    Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 32.dp))

/** Một dòng trạng thái nhỏ (Mẫu 12.3): chữ bên trái, việc làm được bên phải. Không chiếm chỗ của danh sách chuông. */
@Composable
fun StatusLine(
    text: String, action: String? = null, modifier: Modifier = Modifier, ok: Boolean = false, bad: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit = {},
) {
    val c = when { bad -> pal.danger; ok -> pal.ok; else -> pal.ink2 }
    Row(modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
        val i = icon ?: if (ok) Ico.Check else if (bad) Ico.Warn else null
        if (i != null) Icon(i, null, tint = c, modifier = Modifier.padding(end = 6.dp).size(16.dp))
        Text(text, Modifier.weight(1f), color = c, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
        @Composable fun act(t: String, go: () -> Unit) = Text(
            t, Modifier.clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = go).heightIn(min = 48.dp).wrapContentHeight().padding(horizontal = 10.dp),
            color = pal.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        )
        if (action != null) Text(
            action, Modifier.clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).heightIn(min = 48.dp).wrapContentHeight().padding(horizontal = 10.dp),
            color = pal.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Cảnh báo ở màn Hôm nay (1.6d, Mẫu 79): khung đỏ nhạt, việc cần làm là nút tô màu. Chữ đứng cạnh nút mà quá 2 dòng thì nút xuống dưới,
 * rộng bằng khung. [onDismiss]: có nút X, vuốt ngang cũng bỏ được.
 */
@Composable
fun AlertBox(text: String, action: String? = null, modifier: Modifier = Modifier, onDismiss: (() -> Unit)? = null, onClick: () -> Unit = {}) {
    if (onDismiss == null) { AlertBody(text, action, modifier, null, onClick); return }
    val box = rememberSwipeToDismissBoxState()
    MainEffect(box.currentValue) { if (box.currentValue != SwipeToDismissBoxValue.Settled) onDismiss() }
    SwipeToDismissBox(box, backgroundContent = {}, modifier = modifier) { AlertBody(text, action, Modifier, onDismiss, onClick) }
}

@Composable
private fun AlertBody(text: String, action: String?, modifier: Modifier, onDismiss: (() -> Unit)?, onClick: () -> Unit) {
    val body = LocalTextStyle.current.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
    val label = LocalTextStyle.current.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    @Composable fun button(m: Modifier) = Text(
        action!!, m.heightIn(min = 48.dp).wrapContentHeight().clip(CircleShape).background(pal.danger).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .heightIn(min = 44.dp).wrapContentHeight().padding(horizontal = 16.dp),
        color = if (pal.dark) pal.bg else Color.White, style = label, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    val measure = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
    BoxWithConstraints(modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(pal.dangerBg).padding(start = 14.dp, end = if (onDismiss != null) 4.dp else 10.dp, top = 6.dp, bottom = 6.dp)) {
        val below = action != null && with(density) {
            val room = constraints.maxWidth - measure.measure(action, label).size.width - 32.dp.roundToPx() - 40.dp.roundToPx()
            room < 60.dp.roundToPx() || measure.measure(text, body, constraints = androidx.compose.ui.unit.Constraints(maxWidth = room)).lineCount > 2
        }
        Column {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ico.Warn, null, tint = pal.danger, modifier = Modifier.padding(end = 10.dp).size(20.dp))
                Text(text, Modifier.weight(1f).padding(end = 10.dp), color = pal.ink, style = body)
                if (onDismiss != null) IconBtn(Ico.X, tr("Bỏ thông báo", "Dismiss"), onDismiss, tint = pal.ink2, size = 18.dp) else if (action != null && !below) button(Modifier)
            }
            if (below) button(Modifier.fillMaxWidth().padding(end = 4.dp))
        }
    }
}

/** "hết ngày" khi tạm tắt đến 0 giờ đêm nay, không thì giờ (kèm ngày nếu là ngày khác). */
private fun untilText(at: Long, today: LocalDate): String {
    val d = Plan.dateOf(at)
    return when {
        at == vn.chuongthien.app.data.Missed.since(today.plusDays(1)) -> tr("hết ngày", "the end of the day")
        d == today -> Scheduler.hhmm(at)
        else -> Scheduler.hhmm(at) + " · " + Lang.dm(d)
    }
}

/**
 * Chuông [b] của một ngày đã kêu chưa, theo Lịch sử [log] của ngày đó: đúng id, không có thì cùng tên cùng giờ (dòng của bản cũ).
 * null: không có dòng nào (máy mới cài sau giờ đó) khi [day] = false; ngày đã qua thì ghi "Không có ghi nhận".
 */
fun bellResult(b: Bell, log: List<vn.chuongthien.app.data.HistoryEntry>, day: Boolean): BellResult? {
    if (!b.enabled) return BellResult(tr("Đã tắt từ trước", "Was switched off"))
    val hits = log.filter { it.bellId == b.id }.ifEmpty { log.filter { it.bellId == null && vn.chuongthien.app.Hours.stored { Scheduler.hhmm(it.scheduledAt) == b.hhmm() } && vn.chuongthien.app.shown(it.bellName) == b.name } }
        .filter { it.status !in listOf("course", "program", "test") }
    val h = hits.firstOrNull { it.status in RANG } ?: hits.lastOrNull() ?: return if (day) BellResult(tr("Không có ghi nhận", "No record")) else null
    return when (h.status) {
        in RANG -> BellResult(tr("Đã kêu qua %s", "Rang through %s").format(vn.chuongthien.app.shown(h.output).ifEmpty { tr("loa điện thoại", "the phone speaker") }), rang = true)
        vn.chuongthien.app.alarm.RingService.INTERRUPTED -> BellResult(tr("Bị ngắt giữa chừng", "Cut off midway"), bad = true)
        "off" -> BellResult(tr("Không kêu, đang tạm tắt chuông", "Silent, bells were paused"))
        else -> BellResult(tr("Không kêu", "Did not ring") + vn.chuongthien.app.shown(h.detail).let { if (it.isEmpty()) "" else ", " + it.replaceFirstChar(Char::lowercase) }, bad = !h.handled)
    }
}

private val RANG = listOf("played", "stopped", "replaced")

/** Yêu cầu từ nút "Bật lại chuông" trên thông báo (MainActivity đặt, màn Hôm nay hỏi lại rồi bật). */
object PauseUi {
    val ask = mutableStateOf(false)
}

/**
 * Nút ⋮ góc phải màn Hôm nay (Mẫu 12.3): bảng Đánh chuông ngay, Tạm tắt hay Bật lại, Doha buổi sáng, khóa thiền; khi hôm nay
 * khác lịch gốc thì thêm đưa vào lịch gốc và khôi phục.
 */
@Composable
internal fun TodayMenu(
    main: Plan.Day, state: TodayEdit.State?, gate: Gate, onOpenProgram: (Long) -> Unit, pauseUntil: Long = 0L, onResumed: () -> Unit = {},
    onStartCourse: (() -> Unit)? = null, onSchedule: () -> Unit = {}, viewing: Boolean = false,
    opt: CourseOpt.State? = null, onDoha: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val remote = vn.chuongthien.app.BuildConfig.REMOTE
    var open by remember { mutableStateOf(false) }
    var askSync by remember { mutableStateOf(false) }
    var askRestore by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    var pause by remember { mutableStateOf(false) }
    var ring by remember { mutableStateOf(false) }
    val undo = LocalUndo.current
    /** Hai việc ghi đè cả ngày: chụp lại trước để Hoàn tác được (1.6d, E4). */
    suspend fun overwrite(done: String, op: suspend () -> Boolean) {
        val before = EditUndo.programs(ctx, listOfNotNull(main.program.id, main.program.runOf))
        if (!op()) return
        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
        undo?.offer(UndoState.Item(done, undo = { EditUndo.restore(ctx, before) }))
    }
    val src = state?.source ?: main.program.takeIf { main.program.runOf == null && !main.none }
    IconBtn(Ico.More, tr("Tùy chọn màn hình \"Hôm nay\"", "\"Today\" screen options"), { open = true })
    if (open) AppSheet(tr("Hôm nay", "Today"), { open = false }) {
        if (!remote) SheetGroup {
            // Bản 1.4: trên Bell Remote, đánh chuông và Tạm tắt / Bật lại đi bằng lệnh trực tiếp ở màn chính, không ở đây.
            if (!remote) {
                SheetRow(tr("Đánh chuông ngay", "Ring now"), { open = false; ring = true }, Ico.Bell, tr("Gọi mọi người, hoặc đánh bù chuông lỡ", "To call everyone, or make up a missed bell"))
                if (pauseUntil > 0) SheetRow(tr("Bật lại chuông", "Resume bells"), { open = false; resumePaused(ctx, gate, onResumed) }, Ico.Play,
                    tr("Đang tạm tắt đến %s", "Paused until %s").format(Scheduler.hhmm(pauseUntil)))
                else SheetRow(tr("Tạm tắt chuông", "Pause bells"), { open = false; pause = true }, Ico.Pause)
            }
        }
        if (!remote || onStartCourse != null) SheetGroup {
            if (onStartCourse != null) {
                if (main.run != null) SheetRow(tr("Xem khóa đang chạy", "See the running course"), { open = false; onSchedule() }, Ico.Cal)
                else SheetRow(tr("Bắt đầu khóa thiền", "Start a course now"), { open = false; onStartCourse() }, Ico.Play)
            }
        }
        opt?.doha?.let { on -> SheetGroup {
            SheetRow(dohaName(), { onDoha(!on) }, Ico.Music, if (on) dohaSub(opt, false) else tr("Đang tắt cho khóa này", "Off for this course")) { AppSwitch(on, onDoha) }
        } }
        if (!main.none && !viewing) SheetGroup {
            SheetRow(tr("Cập nhật ngày này vào mẫu khóa", "Save this day to the template"), { open = false; askSync = true }, enabled = state?.canSync == true)
            SheetRow(tr("Khôi phục ngày này theo mẫu khóa", "Restore this day from the template"), { open = false; askRestore = true }, enabled = state?.canSync == true)
            if (src != null) SheetRow(tr("Mở mẫu khóa", "Open the template"), { open = false; onOpenProgram(src.id) })
            SheetRow(tr("Tìm hiểu về sửa chuông trong ngày", "About changing bells for the day"), { open = false; help = true })
        }
    }
    if (ring) RingNowSheet { ring = false }
    if (pause) PauseSheet(onDismiss = { pause = false })
    if (help) AppDialog(tr("Sửa chuông trên màn hình \"Hôm nay\"", "Changing bells on the \"Today\" screen"), { help = false }, confirm = tr("Đã hiểu", "OK"), onConfirm = { help = false }, dismiss = null) {
        HelpText(todayHelp())
    }
    if (askSync && src != null) {
        val day = src.dayName(main.day)
        AppDialog(
            tr("Cập nhật ngày này vào mẫu khóa?", "Save this day to the template?"), { askSync = false },
            confirm = tr("Cập nhật", "Save"),
            onConfirm = {
                askSync = false
                gate.require(Act.TODAY_TO_SOURCE, tr("Cập nhật vào mẫu khóa cần mã PIN.", "Saving to the template needs the PIN.")) {
                    scope.launch(UiMain) {
                        overwrite(tr("Đã cập nhật ngày này vào mẫu khóa", "Saved this day to the template")) { TodayEdit.saveToSource(ctx, main) }
                    }
                }
            },
        ) {
            Text(day + " · " + src.label, color = pal.ink, fontWeight = FontWeight.Medium)
            Muted(tr("Toàn bộ chuông trong ngày (kể cả chuông đang tắt) sẽ thay cho các chuông của %s trong %s. Các ngày khác không đổi.",
                "All of this day's bells (including those switched off) replace the bells of %s in %s. Other days stay the same.").format(day, src.label) +
                if (src.isCourse) tr(" Các khóa sau dùng mẫu khóa này cũng đổi theo.", " Later courses using this template change too.") else "")
        }
    }
    if (askRestore && src != null) AppDialog(
        tr("Khôi phục ngày này theo mẫu khóa?", "Restore this day from the template?"), { askRestore = false },
        confirm = tr("Khôi phục", "Restore"), danger = true,
        onConfirm = {
            askRestore = false
            gate.requireToday(main.date, tr("Sửa chuông trên màn hình \"Hôm nay\" cần mã PIN.", "Changing bells on the \"Today\" screen needs the PIN.")) {
                scope.launch(UiMain) {
                    overwrite(tr("Đã khôi phục ngày này theo mẫu khóa", "Restored this day from the template")) { TodayEdit.restore(ctx, main) }
                }
            }
        },
    ) {
        Muted(tr("Bỏ mọi thay đổi trong ngày; chuông trở lại theo %s của %s.", "Discards this day's changes; bells follow %s of %s again.").format(src.dayName(main.day), src.label))
    }
}

/** Giải thích cách sửa chuông ở Hôm nay (menu ⋮). Dòng "- " là gạch đầu dòng, xem [HelpText]. */
fun todayHelp() = tr(
    "Thay đổi trên màn hình \"Hôm nay\" chỉ áp dụng trong ngày. Từ ngày mai, chuông chạy lại theo mẫu khóa.\n- Muốn giữ lâu dài: ⋮ › Cập nhật ngày này vào mẫu khóa.\n- Muốn bỏ thay đổi: ⋮ › Khôi phục ngày này theo mẫu khóa.\n- Bấm mũi tên xem ngày khác rồi sửa: Chế độ mặc định thì đổi luôn mẫu khóa; khóa thiền đang chạy thì chỉ đổi khóa đang chạy.",
    "Changes on the \"Today\" screen apply to the current day only. From tomorrow, bells follow the template again.\n- To keep them: ⋮ › Save this day to the template.\n- To drop them: ⋮ › Restore this day from the template.\n- Changing bells after tapping the arrows to view another day: in the default mode this changes the template; in a running course it changes the running course only.",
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
    gate.require(Act.PAUSE, tr("Bật lại chuông cần mã PIN.", "Resuming bells needs the PIN.")) {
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
