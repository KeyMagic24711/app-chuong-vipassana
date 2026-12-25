package vn.chuongthien.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr

/** Ba mục của thanh dưới (bản 1.6). Nút quay lại ở các màn này về thẳng Hôm nay. */
enum class Screen { TODAY, COURSES, SETTINGS }

/** Các màn mở chồng lên màn chính. */
sealed interface Sub {
    data class Edit(val t: EditTarget) : Sub
    data class Prog(val id: Long) : Sub
    data class Day(val programId: Long, val day: Int) : Sub
    data object Create : Sub
    /** Xếp khóa thiền ([id] 0) hay sửa lịch đã xếp; [start]: ngày chọn sẵn trên lịch tháng (epochDay). */
    data class Run(val id: Long, val start: Long = 0) : Sub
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
    /** Bản 1.6: Cài đặt › Màn trực. */
    data object Duty : Sub
    /** Hướng dẫn sử dụng ([admin] false) hoặc Hướng dẫn quản trị ([admin] true, chỉ mở từ Quản trị);
     *  [section] 0 là mục lục, khác 0 là mở thẳng mục đó (từ link trong hộp ?). */
    data class Guide(val section: Int = 0, val admin: Boolean = false) : Sub

    /** Bản 1.6: mở dạng bảng trượt trên màn đang xem, không thay cả màn. */
    val sheet: Boolean get() = this is Edit || this is Run || this is StartNow || this is Create
}

/**
 * Màn đang sửa chuông: id > 0 là sửa, 0 là thêm mới (vào ngày [day] của chương trình [programId]), copyOf > 0 là nhân bản.
 * [date] (epochDay) có khi mở từ màn Hôm nay. [days]: sửa cho mọi ngày cùng kiểu của mẫu khóa (bản 1.6).
 */
data class EditTarget(
    val bellId: Long = 0, val copyOf: Long = 0, val programId: Long = 1, val day: Int = 0, val date: Long? = null, val days: List<Int> = emptyList(),
)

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
        ThemeSet.load(this)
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
                vn.chuongthien.app.khoa.KhoaHost { AppRoot(
                    firstRun = firstRun,
                    themeMode = themeMode,
                    onThemeChange = { prefs.themeMode = it; themeMode = it },
                    openRequest = openRequest.value,
                    onOpenHandled = { openRequest.value = null },
                    homePress = homePress.intValue,
                ) }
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
            // Nằm trên thanh dưới (cao 82), không che nút + và các mục.
            UndoHost(undo, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (LocalRemoteNav.current?.barShown?.invoke() == true) 144.dp else 82.dp))
        }
    }
}

@Composable
private fun AppScreens(firstRun: Boolean, themeMode: Int, onThemeChange: (Int) -> Unit, openRequest: String?, onOpenHandled: () -> Unit, homePress: Int, onNavigate: () -> Unit) {
    var screen by rememberSaveable { mutableStateOf(Screen.TODAY) }
    /** Khóa thiền: 0 là Lịch, 1 là Mẫu khóa. */
    var coursesTab by rememberSaveable { mutableIntStateOf(0) }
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
            "SCHEDULE" -> { { stack.clear(); coursesTab = 0; screen = Screen.COURSES } }
            // Nút "Bật lại chuông" trên thông báo (mockup M8b): về Hôm nay, hỏi lại rồi bật.
            Maint.SCREEN_RESUME -> { { stack.clear(); screen = Screen.TODAY; PauseUi.ask.value = true } }
            else -> null
        }
        // Mục 19 (bản 1.3.1): đang sửa dở (chuông, lịch khóa) thì hỏi Ở lại / Không lưu / Lưu như nút Home, không bỏ luôn.
        if (go != null) HomeMode.guard.value?.invoke(go) ?: go()
        if (openRequest != null) onOpenHandled()
    }
    val pop: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    val push: (Sub) -> Unit = { stack.add(it) }
    val replaceTop: (Sub) -> Unit = { pop(); stack.add(it) }
    val edit: (Long) -> Unit = { push(Sub.Edit(EditTarget(bellId = it))) }
    val add: (Long, Int) -> Unit = { pid, d -> push(Sub.Edit(EditTarget(programId = pid, day = d))) }
    val duplicate: (Long) -> Unit = { push(Sub.Edit(EditTarget(copyOf = it))) }
    val openGuide: (Int) -> Unit = { push(Sub.Guide(it)) }
    // Bước 10: app là màn hình chính, bấm Home thì về Hôm nay; màn đang sửa dở thì hỏi trước (mockup M11).
    val homeAll: () -> Unit = { stack.clear(); screen = Screen.TODAY }
    MainEffect(homePress) {
        if (homePress > 0) HomeMode.guard.value?.invoke(homeAll) ?: homeAll()
    }

    val top = stack.lastOrNull()
    // Màn đang xem (trang) và các bảng trượt đang mở phía trên nó. Sửa chuông mở dạng bảng nên màn bên dưới không bị vẽ lại.
    val at = stack.indexOfLast { !it.sheet }
    val page = stack.getOrNull(at)
    val sheets = if (stack.isEmpty()) emptyList() else stack.subList(at + 1, stack.size).toList()
    val firstRunTop = page is Sub.Check && page.firstRun
    val slot = remember { AddSlot() }

    // Đang là màn hình chính: Quay lại ở Hôm nay không thoát app.
    BackHandler(enabled = HomeMode.on.value && screen == Screen.TODAY) {}
    BackHandler(enabled = top == null && screen != Screen.TODAY) { screen = Screen.TODAY }
    BackHandler(enabled = top != null) { pop() }

    CompositionLocalProvider(LocalGoHome provides null, LocalOpenGuide provides openGuide, LocalAddSlot provides if (firstRunTop) null else slot) {
        Box(Modifier.fillMaxSize()) {
            // Có bảng đang mở thì trình đọc màn hình chỉ đọc bảng.
            Column(Modifier.fillMaxSize().background(pal.bg).then(if (sheets.isEmpty()) Modifier else Modifier.clearAndSetSemantics {})) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    key(page ?: screen) {
                        when (page) {
                            null -> when (screen) {
                                Screen.TODAY -> TodayScreen(
                                    openDrawer = {},
                                    onEdit = { push(Sub.Edit(it)) },
                                    onOpenCheck = { push(Sub.Check()) },
                                    onStartCourse = { push(Sub.StartNow) },
                                    onPrograms = { coursesTab = 1; screen = Screen.COURSES },
                                    onSchedule = { coursesTab = 0; screen = Screen.COURSES },
                                    onOpenProgram = { push(Sub.Prog(it)) },
                                )
                                Screen.COURSES -> CoursesScreen(
                                    coursesTab, { coursesTab = it }, onAddRun = { push(Sub.Run(0, it)) }, onOpenRun = { push(Sub.Run(it)) },
                                    onStartNow = { push(Sub.StartNow) }, onOpenProgram = { push(Sub.Prog(it)) }, onCreate = { push(Sub.Create) },
                                )
                                Screen.SETTINGS -> SettingsScreen({}, themeMode, onThemeChange, open = push)
                            }
                            is Sub.Prog -> ProgramScreen(
                                programId = page.id, onBack = pop,
                                onOpenDay = { push(Sub.Day(page.id, it)) },
                                onAdd = add, onEdit = edit, onDuplicate = duplicate,
                                onOpenProgram = { replaceTop(Sub.Prog(it)) },
                            )
                            is Sub.Day -> ProgramDayScreen(page.programId, page.day, onBack = pop, onEdit = edit, onAdd = add, onDuplicate = duplicate, onTarget = { push(Sub.Edit(it)) }, onSplit = { replaceTop(Sub.Day(page.programId, it)) })
                            Sub.Admin -> AdminScreen(onBack = pop, onOpenBackups = { push(Sub.Restore) }, onGuide = { push(Sub.Guide(it, admin = true)) }, onOpenCloud = { push(Sub.Cloud) }, onOpenRemote = { push(Sub.Remote) })
                            is Sub.Check -> if (page.firstRun) WizardScreen(onDone = pop, onStartCourse = { replaceTop(Sub.StartNow) }) else CheckScreen(onBack = pop, onHistory = { push(Sub.History) })
                            Sub.Ringtones -> RingtonesScreen(onBack = pop)
                            Sub.History -> HistoryScreen(onBack = pop)
                            Sub.Speaker -> SpeakerScreen(onBack = pop)
                            Sub.Backup -> BackupScreen(onBack = pop, onOpenRestore = { push(Sub.Restore) })
                            Sub.Restore -> RestoreScreen(onBack = pop)
                            Sub.Cloud -> CloudScreen(onBack = pop)
                            Sub.Remote -> RemoteControlScreen(onBack = pop)
                            Sub.Update -> UpdateScreen(onBack = pop)
                            Sub.Pin -> PinScreen(onBack = pop)
                            Sub.Duty -> DutySettingsScreen(onBack = pop, onOpenPin = { push(Sub.Pin) })
                            is Sub.Guide -> GuideScreen(
                                if (page.admin) Guide.ADMIN else Guide.USER,
                                if (page.admin) tr("Hướng dẫn quản trị", "Admin guide") else tr("Hướng dẫn sử dụng", "User guide"),
                                page.section, onBack = pop, onOpen = { push(Sub.Guide(it, page.admin)) },
                            )
                            else -> {}
                        }
                    }
                }
                LocalRemoteNav.current?.let { if (!keyboardOpen()) it.bar() }
                if (!firstRunTop && !keyboardOpen()) BottomNav(navItems(screen) { s ->
                    val go = { stack.clear(); screen = s }
                    HomeMode.guard.value?.invoke(go) ?: go()
                }, slot.action)
            }
            sheets.forEachIndexed { i, s ->
                key(at + 1 + i, s) {
                    Box(if (i == sheets.lastIndex) Modifier else Modifier.clearAndSetSemantics {}) {
                        when (s) {
                            is Sub.Edit -> EditBellScreen(target = s.t, onDone = pop, onDuplicate = { replaceTop(Sub.Edit(s.t.copy(bellId = 0, copyOf = it))) })
                            is Sub.Run -> AddRunScreen(runId = s.id, onBack = pop, startDay = s.start)
                            Sub.StartNow -> StartCourseScreen(onBack = pop)
                            Sub.Create -> CreateProgramScreen(onBack = pop, onCreated = { replaceTop(Sub.Prog(it)) })
                            else -> {}
                        }
                    }
                }
            }
        }
    }
}

/** Bàn phím đang mở thì thanh dưới nhường chỗ. */
@Composable
private fun keyboardOpen(): Boolean = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0

/** Ba mục của thanh dưới; trong Bell Remote không có Cài đặt của máy chuông. */
@Composable
private fun navItems(screen: Screen, onPick: (Screen) -> Unit): List<NavItem> = buildList {
    val r = LocalRemoteNav.current
    if (r != null) add(NavItem(Ico.Bell, tr("Điều khiển", "Control"), "nav-control", false, r.onControl))
    add(NavItem(if (r != null) Ico.ListI else Ico.Bell, tr("Hôm nay", "Today"), "nav-today", screen == Screen.TODAY) { onPick(Screen.TODAY) })
    add(NavItem(Ico.Cal, tr("Khóa thiền", "Courses"), "nav-courses", screen == Screen.COURSES) { onPick(Screen.COURSES) })
    if (!vn.chuongthien.app.BuildConfig.REMOTE) add(NavItem(Ico.Sliders, tr("Cài đặt", "Settings"), "nav-settings", screen == Screen.SETTINGS) { onPick(Screen.SETTINGS) })
}

/** Đổi ngôn ngữ: đặt lại tên kênh thông báo và thông báo chuông kế tiếp theo ngôn ngữ mới. */
fun relabelApp(ctx: android.content.Context) {
    vn.chuongthien.app.App.createChannels(ctx)
    Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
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
