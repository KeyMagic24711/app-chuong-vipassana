package vn.chuongthien.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr

/** Các màn mở từ menu ☰. Nút quay lại ở các màn này về thẳng Hôm nay. */
enum class Screen { TODAY, SCHEDULE, PROGRAMS, SETTINGS }

/** Các màn mở chồng lên màn chính. */
sealed interface Sub {
    data class Edit(val t: EditTarget) : Sub
    data class Prog(val id: Long) : Sub
    data class Day(val programId: Long, val day: Int) : Sub
    data object Create : Sub
    data class Run(val id: Long) : Sub
    data object StartNow : Sub
    data object Admin : Sub
    data class Check(val firstRun: Boolean = false) : Sub
    data object Ringtones : Sub
    data object History : Sub
    data object Speaker : Sub
    data object Backup : Sub
    data object Restore : Sub
    /** Bản 1.3: Quản trị › Lấy bản sao lưu từ cloud về. */
    data object Cloud : Sub
    /** Bản 1.4: Quản trị › Điều khiển từ xa (mockup R7). */
    data object Remote : Sub
    /** Bản 1.3: Cài đặt › Cập nhật ứng dụng. */
    data object Update : Sub
    data object Pin : Sub
    /** Hướng dẫn sử dụng ([admin] false) hoặc Hướng dẫn quản trị ([admin] true, chỉ mở từ Quản trị);
     *  [section] 0 là mục lục, khác 0 là mở thẳng mục đó (từ link trong hộp ?). */
    data class Guide(val section: Int = 0, val admin: Boolean = false) : Sub
}

/**
 * Màn đang sửa chuông: id > 0 là sửa, 0 là thêm mới (vào ngày [day] của chương trình [programId]), copyOf > 0 là nhân bản.
 * [date] (epochDay) có khi mở từ màn Hôm nay.
 */
data class EditTarget(val bellId: Long = 0, val copyOf: Long = 0, val programId: Long = 1, val day: Int = 0, val date: Long? = null)

class MainActivity : ComponentActivity() {
    /** Màn cần mở khi bấm vào thông báo */
    private val openRequest = mutableStateOf<String?>(null)
    /** Số lần bấm nút Home khi app là màn hình chính (Bước 10): mỗi lần tăng thì về Hôm nay. */
    private val homePress = mutableIntStateOf(0)

    private fun readIntent(i: Intent?) {
        openRequest.value = i?.getStringExtra(Maint.EXTRA_SCREEN)
    }

    /** Như bấm vào thông báo mở màn [screen] (dùng trong test mục 19). */
    internal fun openFromNotification(screen: String) {
        openRequest.value = screen
    }

    /** Xoay màn hình, đổi ngôn ngữ, đổi sáng/tối: Compose tự vẽ lại, giữ nguyên màn đang mở. */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        Lang.load(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homePress.intValue++
    }

    override fun onResume() {
        super.onResume()
        HomeMode.refresh(this)
    }

    /** Mục 1 (bản 1.3.1): app ra nền (tắt màn hình, bấm Home, chuyển app, màn chuông kêu che app) thì khóa lại phiên mật khẩu. */
    override fun onStop() {
        super.onStop()
        vn.chuongthien.app.data.Session.lock()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Lang.load(this)
        TextSize.load(this)
        readIntent(intent)
        val prefs = Prefs(this)
        val ui = getSharedPreferences("ui", MODE_PRIVATE)
        val firstRun = savedInstanceState == null && !ui.getBoolean("seenCheck", false) &&
            Checks.items(this).any { !it.ok && !it.manual }
        ui.edit().putBoolean("seenCheck", true).apply()
        Scheduler.rescheduleAsync(this, Scheduler.Mode.PLAIN)
        setContent {
            var themeMode by remember { mutableIntStateOf(prefs.themeMode) }
            ChuongTheme(themeMode) {
                AppRoot(
                    firstRun = firstRun,
                    themeMode = themeMode,
                    onThemeChange = { prefs.themeMode = it; themeMode = it },
                    openRequest = openRequest.value,
                    onOpenHandled = { openRequest.value = null },
                    homePress = homePress.intValue,
                )
            }
        }
    }
}

@Composable
fun AppRoot(firstRun: Boolean, themeMode: Int, onThemeChange: (Int) -> Unit, openRequest: String? = null, onOpenHandled: () -> Unit = {}, homePress: Int = 0) {
    val undo = rememberUndoState()
    CompositionLocalProvider(LocalUndo provides undo) {
        Box(Modifier.fillMaxSize()) {
            AppScreens(firstRun, themeMode, onThemeChange, openRequest, onOpenHandled, homePress, onNavigate = undo::navigated)
            UndoHost(undo, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}

@Composable
private fun AppScreens(firstRun: Boolean, themeMode: Int, onThemeChange: (Int) -> Unit, openRequest: String?, onOpenHandled: () -> Unit, homePress: Int, onNavigate: () -> Unit) {
    var screen by rememberSaveable { mutableStateOf(Screen.TODAY) }
    val stack = remember { mutableStateListOf<Sub>().apply { if (firstRun) add(Sub.Check(firstRun = true)) } }
    MainEffect(screen, stack.lastOrNull(), stack.size) {
        onNavigate()
        // Mục 1 (bản 1.3.1): chỗ đang ở (chương trình nào, hay màn Hôm nay) cho mật khẩu theo phiên; rời chỗ thì khóa lại.
        vn.chuongthien.app.data.Session.at(sessionScope(screen, stack))
    }
    val ctx = LocalContext.current
    MainEffect(Unit) { Prefs.guideShown.value = Prefs(ctx).showGuide }
    // Bản 1.3 (Q7): mỗi ngày kiểm một lần có bản mới không (không tự tải); dọn file cập nhật cũ.
    MainEffect(Unit) {
        vn.chuongthien.app.data.Updater.checkDaily(ctx)
        withContext(Dispatchers.IO) { vn.chuongthien.app.data.Updater.cleanup(ctx) }
    }
    MainEffect(openRequest) {
        val go: (() -> Unit)? = when (openRequest) {
            "CHECK" -> { { stack.clear(); screen = Screen.SETTINGS; stack.add(Sub.Check()) } }
            "SCHEDULE" -> { { stack.clear(); screen = Screen.SCHEDULE } }
            // Nút "Bật lại chuông" trên thông báo (mockup M8b): về Hôm nay, hỏi lại rồi bật.
            Maint.SCREEN_RESUME -> { { stack.clear(); screen = Screen.TODAY; PauseUi.ask.value = true } }
            else -> null
        }
        // Mục 19 (bản 1.3.1): đang sửa dở (chuông, lịch khóa) thì hỏi Ở lại / Không lưu / Lưu như nút Home, không bỏ luôn.
        if (go != null) HomeMode.guard.value?.invoke(go) ?: go()
        if (openRequest != null) onOpenHandled()
    }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val goHome: () -> Unit = { stack.clear(); screen = Screen.TODAY }
    val pop: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    val push: (Sub) -> Unit = { stack.add(it) }
    val replaceTop: (Sub) -> Unit = { pop(); stack.add(it) }
    val edit: (Long) -> Unit = { push(Sub.Edit(EditTarget(bellId = it))) }
    val add: (Long, Int) -> Unit = { pid, d -> push(Sub.Edit(EditTarget(programId = pid, day = d))) }
    val duplicate: (Long) -> Unit = { push(Sub.Edit(EditTarget(copyOf = it))) }
    val openGuide: (Int) -> Unit = { push(Sub.Guide(it)) }
    // Bước 10: app là màn hình chính, bấm Home thì về Hôm nay; màn đang sửa dở thì hỏi trước (mockup M11).
    val homeAll: () -> Unit = { stack.clear(); screen = Screen.TODAY; scope.launch(UiMain) { drawer.close() } }
    MainEffect(homePress) {
        if (homePress > 0) HomeMode.guard.value?.invoke(homeAll) ?: homeAll()
    }

    val top = stack.lastOrNull()
    if (top != null) {
        val firstRunTop = top is Sub.Check && top.firstRun
        CompositionLocalProvider(LocalGoHome provides if (firstRunTop) null else goHome, LocalOpenGuide provides openGuide) {
            BackHandler { pop() }
            when (top) {
                is Sub.Edit -> EditBellScreen(target = top.t, onDone = pop, onDuplicate = { replaceTop(Sub.Edit(EditTarget(copyOf = it))) })
                is Sub.Prog -> ProgramScreen(
                    programId = top.id, onBack = pop,
                    onOpenDay = { push(Sub.Day(top.id, it)) },
                    onAdd = add, onEdit = edit, onDuplicate = duplicate,
                    onOpenProgram = { replaceTop(Sub.Prog(it)) },
                )
                is Sub.Day -> ProgramDayScreen(top.programId, top.day, onBack = pop, onEdit = edit, onAdd = add, onDuplicate = duplicate)
                Sub.Create -> CreateProgramScreen(onBack = pop, onCreated = { replaceTop(Sub.Prog(it)) })
                is Sub.Run -> AddRunScreen(runId = top.id, onBack = pop)
                Sub.StartNow -> StartCourseScreen(onBack = pop)
                Sub.Admin -> AdminScreen(onBack = pop, onOpenBackups = { push(Sub.Restore) }, onGuide = { push(Sub.Guide(it, admin = true)) }, onOpenCloud = { push(Sub.Cloud) }, onOpenRemote = { push(Sub.Remote) })
                is Sub.Check -> CheckScreen(onBack = pop, firstRun = top.firstRun)
                Sub.Ringtones -> RingtonesScreen(onBack = pop)
                Sub.History -> HistoryScreen(onBack = pop)
                Sub.Speaker -> SpeakerScreen(onBack = pop)
                Sub.Backup -> BackupScreen(onBack = pop, onOpenRestore = { push(Sub.Restore) })
                Sub.Restore -> RestoreScreen(onBack = pop)
                Sub.Cloud -> CloudScreen(onBack = pop)
                Sub.Remote -> RemoteControlScreen(onBack = pop)
                Sub.Update -> UpdateScreen(onBack = pop)
                Sub.Pin -> PinScreen(onBack = pop)
                is Sub.Guide -> GuideScreen(
                    if (top.admin) Guide.ADMIN else Guide.USER,
                    if (top.admin) tr("Hướng dẫn quản trị", "Admin guide") else tr("Hướng dẫn sử dụng", "User guide"),
                    top.section, onBack = pop, onOpen = { push(Sub.Guide(it, top.admin)) },
                )
            }
        }
        return
    }
    // Đang là màn hình chính: Quay lại ở Hôm nay không thoát app.
    BackHandler(enabled = HomeMode.on.value && !drawer.isOpen && screen == Screen.TODAY) {}
    BackHandler(enabled = drawer.isOpen || screen != Screen.TODAY) {
        if (drawer.isOpen) scope.launch(UiMain) { drawer.close() } else screen = Screen.TODAY
    }

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            AppDrawer(
                screen = screen, themeMode = themeMode, onThemeChange = onThemeChange,
                onPick = { s ->
                    screen = s
                    scope.launch(UiMain) { drawer.close() }
                },
                onGuide = { scope.launch(UiMain) { drawer.close() }; push(Sub.Guide()) },
            )
        },
    ) {
        val openDrawer: () -> Unit = { scope.launch(UiMain) { drawer.open() } }
        CompositionLocalProvider(LocalGoHome provides if (screen == Screen.TODAY) null else goHome, LocalOpenGuide provides openGuide) {
            when (screen) {
                Screen.TODAY -> TodayScreen(
                    openDrawer = openDrawer,
                    onEdit = { push(Sub.Edit(it)) },
                    onOpenCheck = { push(Sub.Check()) },
                    onStartCourse = { push(Sub.StartNow) },
                    onPrograms = { screen = Screen.PROGRAMS },
                    onSchedule = { screen = Screen.SCHEDULE; push(Sub.Run(0)) },
                    onOpenProgram = { push(Sub.Prog(it)) },
                )
                Screen.SCHEDULE -> ScheduleScreen(openDrawer, onAdd = { push(Sub.Run(0)) }, onOpen = { push(Sub.Run(it)) })
                Screen.PROGRAMS -> ProgramsScreen(openDrawer, onOpen = { push(Sub.Prog(it)) }, onCreate = { push(Sub.Create) })
                Screen.SETTINGS -> SettingsScreen(openDrawer, themeMode, onThemeChange, open = push)
            }
        }
    }
}

@Composable
private fun AppDrawer(screen: Screen, themeMode: Int, onThemeChange: (Int) -> Unit, onPick: (Screen) -> Unit, onGuide: () -> Unit = {}) {
    val ctx = LocalContext.current
    ModalDrawerSheet(drawerContainerColor = pal.surface, drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)) {
        Column(Modifier.fillMaxHeight().padding(horizontal = 12.dp)) {
            Row(Modifier.padding(start = 10.dp, top = 24.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                DharmaWheel(Modifier.size(30.dp), pal.gold)
                Text(if (vn.chuongthien.app.BuildConfig.REMOTE) "Bell Remote" else "Vipassana Bell", Modifier.padding(start = 12.dp), color = pal.title, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            }
            // Bản 1.3-thu5 (mockup M7a): Tạm tắt chuông chuyển vào menu ⋮ của màn hình "Hôm nay", không còn ở menu này.
            DrawerItem(Ico.Bell, tr("Hôm nay", "Today"), screen == Screen.TODAY) { onPick(Screen.TODAY) }
            DrawerItem(Ico.Cal, tr("Lịch khóa thiền", "Course schedule"), screen == Screen.SCHEDULE) { onPick(Screen.SCHEDULE) }
            DrawerItem(Ico.ListI, tr("Chương trình chuông", "Bell programs"), screen == Screen.PROGRAMS) { onPick(Screen.PROGRAMS) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp, horizontal = 10.dp), color = pal.line)
            // Bản 1.4: Bell Remote sửa chương trình, chuông, lịch khóa của máy chuông; cài đặt riêng của máy đổi bằng lệnh ở màn một máy.
            if (!vn.chuongthien.app.BuildConfig.REMOTE) DrawerItem(Ico.Gear, tr("Cài đặt", "Settings"), screen == Screen.SETTINGS) { onPick(Screen.SETTINGS) }
            if (Prefs.guideShown.value && !vn.chuongthien.app.BuildConfig.REMOTE) DrawerItem(Ico.Info, tr("Hướng dẫn sử dụng", "User guide"), false) { onGuide() }
            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = pal.line)
            Column(Modifier.padding(10.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Muted(tr("Ngôn ngữ", "Language"), size = 12)
                Segmented(Lang.modes.map { Lang.modeName(it) }, Lang.modes.indexOf(Lang.mode)) { Lang.set(ctx, Lang.modes[it]); relabelApp(ctx) }
                Muted(tr("Giao diện", "Theme"), size = 12)
                Segmented(listOf(tr("Theo máy", "Auto"), tr("Sáng", "Light"), tr("Tối", "Dark")), themeMode, onThemeChange)
            }
        }
    }
}

/** Đổi ngôn ngữ: đặt lại tên kênh thông báo và thông báo chuông kế tiếp theo ngôn ngữ mới. */
fun relabelApp(ctx: android.content.Context) {
    vn.chuongthien.app.App.createChannels(ctx)
    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
}

@Composable
private fun DrawerItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (selected) pal.chip else pal.surface)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) pal.title else pal.ink2, modifier = Modifier.size(21.dp))
        Text(label, Modifier.padding(start = 14.dp), color = if (selected) pal.title else pal.ink, fontSize = 15.5.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)
    }
}

/**
 * Chỗ đang ở cho mật khẩu theo phiên (mục 1): màn trên cùng là chương trình (hay một ngày của nó) thì là chương trình đó;
 * màn sửa chuông mở từ Hôm nay là Hôm nay của ngày đó; màn sửa chuông mở từ chương trình theo màn bên dưới; màn khác là ngoài.
 */
internal fun sessionScope(screen: Screen, stack: List<Sub>): vn.chuongthien.app.data.Session.Scope? {
    for (s in stack.asReversed()) when (s) {
        is Sub.Prog -> return vn.chuongthien.app.data.Session.Scope.program(s.id)
        is Sub.Day -> return vn.chuongthien.app.data.Session.Scope.program(s.programId)
        is Sub.Edit -> s.t.date?.let { return vn.chuongthien.app.data.Session.Scope.today(it) }
        else -> return null
    }
    return if (screen == Screen.TODAY) vn.chuongthien.app.data.Session.Scope.today(java.time.LocalDate.now().toEpochDay()) else null
}
