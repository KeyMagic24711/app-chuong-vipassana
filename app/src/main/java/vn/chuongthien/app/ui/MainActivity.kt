package vn.chuongthien.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Prefs

val LocalGoHome = staticCompositionLocalOf<(() -> Unit)?> { null }
val LocalLang = staticCompositionLocalOf { "vi" }

private fun screenTitle(s: Screen, en: Boolean): String = when (s) {
    Screen.TODAY -> if (en) "Today" else "Hôm nay"
    Screen.PAUSE -> if (en) "Pause bells" else "Tạm tắt chuông"
    Screen.SCHEDULE -> if (en) "Course schedule" else "Lịch khóa thiền"
    Screen.PROGRAMS -> if (en) "Bell programs" else "Chương trình chuông"
    Screen.RINGTONES -> if (en) "Ringtones" else "Nhạc chuông"
    Screen.CHECK -> if (en) "Fix problems" else "Khắc phục sự cố"
    Screen.SETTINGS -> if (en) "Settings" else "Cài đặt"
}

enum class Screen(val title: String, val icon: ImageVector) {
    TODAY("Hôm nay", Icons.Filled.Home),
    /** Mục menu mở bảng Tạm tắt chuông ở màn Hôm nay, không phải một màn riêng */
    PAUSE("Tạm tắt chuông", Icons.Filled.Notifications),
    SCHEDULE("Lịch khóa thiền", Icons.Filled.DateRange),
    PROGRAMS("Chương trình chuông", Icons.AutoMirrored.Filled.List),
    RINGTONES("Nhạc chuông", Icons.Filled.PlayArrow),
    CHECK("Khắc phục sự cố", Icons.Filled.CheckCircle),
    SETTINGS("Cài đặt", Icons.Filled.Settings),
}

/** Các màn mở chồng lên màn chính. */
sealed interface Sub {
    data class Edit(val t: EditTarget) : Sub
    data class Prog(val id: Long) : Sub
    data class Day(val programId: Long, val day: Int) : Sub
    data object Create : Sub
    data class Run(val id: Long) : Sub
    data object Admin : Sub
    data object History : Sub
}

/**
 * Màn đang sửa chuông: id > 0 là sửa, 0 là thêm mới (vào ngày [day] của chương trình [programId]), copyOf > 0 là nhân bản.
 * [date] (epochDay) có khi mở từ màn Hôm nay: để hỏi lưu riêng ngày đó hay mọi ngày.
 */
data class EditTarget(val bellId: Long = 0, val copyOf: Long = 0, val programId: Long = 1, val day: Int = 0, val date: Long? = null)

class MainActivity : ComponentActivity() {
    /** Màn cần mở khi bấm vào thông báo */
    private val openRequest = mutableStateOf<Screen?>(null)

    private fun readIntent(i: Intent?) {
        openRequest.value = when (i?.getStringExtra(Maint.EXTRA_SCREEN)) {
            "CHECK" -> Screen.CHECK
            "SCHEDULE" -> Screen.SCHEDULE
            else -> null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readIntent(intent)
        val prefs = Prefs(this)
        val firstRun = getSharedPreferences("ui", MODE_PRIVATE)
        val showCheckFirst = !firstRun.getBoolean("seenCheck", false) &&
            Checks.items(this).any { !it.ok && !it.manual }
        firstRun.edit().putBoolean("seenCheck", true).apply()
        Scheduler.rescheduleAsync(this, Scheduler.Mode.PLAIN)
        setContent {
            var themeMode by remember { mutableIntStateOf(prefs.themeMode) }
            ChuongTheme(themeMode) {
                AppRoot(
                    startScreen = if (showCheckFirst) Screen.CHECK else Screen.TODAY,
                    onThemeChange = { prefs.themeMode = it; themeMode = it },
                    openRequest = openRequest.value,
                    onOpenHandled = { openRequest.value = null },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(startScreen: Screen, onThemeChange: (Int) -> Unit, openRequest: Screen? = null, onOpenHandled: () -> Unit = {}) {
    var screen by rememberSaveable { mutableStateOf(startScreen) }
    val stack = remember { mutableStateListOf<Sub>() }
    var pauseAsk by remember { mutableIntStateOf(0) }
    LaunchedEffect(openRequest) {
        if (openRequest != null) { stack.clear(); screen = openRequest; onOpenHandled() }
    }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val pop: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    val replaceTop: (Sub) -> Unit = { pop(); stack.add(it) }
    val edit: (Long) -> Unit = { stack.add(Sub.Edit(EditTarget(bellId = it))) }
    val add: (Long, Int) -> Unit = { pid, d -> stack.add(Sub.Edit(EditTarget(programId = pid, day = d))) }
    val duplicate: (Long) -> Unit = { stack.add(Sub.Edit(EditTarget(copyOf = it))) }
    val goHome: () -> Unit = { stack.clear(); screen = Screen.TODAY }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var lang by remember { mutableStateOf(prefs.language) }
    val en = lang == "en"

    val top = stack.lastOrNull()
    if (top != null) {
        BackHandler { pop() }
        CompositionLocalProvider(LocalGoHome provides goHome, LocalLang provides lang) {
        when (top) {
            is Sub.Edit -> EditBellScreen(target = top.t, onDone = pop, onDuplicate = { replaceTop(Sub.Edit(EditTarget(copyOf = it))) })
            is Sub.Prog -> ProgramScreen(
                programId = top.id, onBack = pop,
                onOpenDay = { stack.add(Sub.Day(top.id, it)) },
                onEdit = edit, onAdd = add, onDuplicate = duplicate,
                onOpenProgram = { replaceTop(Sub.Prog(it)) },
            )
            is Sub.Day -> ProgramDayScreen(top.programId, top.day, onBack = pop, onEdit = edit, onAdd = add, onDuplicate = duplicate)
            Sub.Create -> CreateProgramScreen(onBack = pop, onCreated = { replaceTop(Sub.Prog(it)) })
            is Sub.Run -> AddRunScreen(runId = top.id, onBack = pop)
            Sub.Admin -> AdminScreen(onBack = pop)
            Sub.History -> HistoryScreen(onBack = pop)
        }
        }
        return
    }
    BackHandler(enabled = drawer.isOpen || screen != Screen.TODAY) {
        if (drawer.isOpen) scope.launch { drawer.close() } else screen = Screen.TODAY
    }

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    "Vipassana Bell", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(24.dp)
                )
                Screen.entries.forEach { s ->
                    NavigationDrawerItem(
                        label = { Text(screenTitle(s, en)) },
                        icon = { Icon(s.icon, null) },
                        selected = s == screen && s != Screen.PAUSE,
                        onClick = {
                            if (s == Screen.PAUSE) { screen = Screen.TODAY; pauseAsk++ } else screen = s
                            scope.launch { drawer.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = lang == "vi", onClick = { lang = "vi"; prefs.language = "vi" }, label = { Text("Tiếng Việt") })
                    FilterChip(selected = lang == "en", onClick = { lang = "en"; prefs.language = "en" }, label = { Text("English") })
                }
                var theme by remember { mutableIntStateOf(prefs.themeMode) }
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = theme == 0, onClick = { theme = 0; prefs.themeMode = 0; onThemeChange(0) }, label = { Text(if (en) "System" else "Theo máy") })
                    FilterChip(selected = theme == 1, onClick = { theme = 1; prefs.themeMode = 1; onThemeChange(1) }, label = { Text(if (en) "Light" else "Sáng") })
                    FilterChip(selected = theme == 2, onClick = { theme = 2; prefs.themeMode = 2; onThemeChange(2) }, label = { Text(if (en) "Dark" else "Tối") })
                }
                Spacer(Modifier.height(16.dp))
            }
        },
    ) {
        val openDrawer: () -> Unit = { scope.launch { drawer.open() } }
        CompositionLocalProvider(LocalGoHome provides goHome, LocalLang provides lang) {
        when (screen) {
            Screen.TODAY, Screen.PAUSE -> TodayScreen(
                openDrawer = openDrawer,
                onEdit = { stack.add(Sub.Edit(it)) },
                onOpenCheck = { screen = Screen.CHECK },
                pauseAsk = pauseAsk,
                onPauseHandled = { pauseAsk = 0 },
            )
            Screen.SCHEDULE -> ScheduleScreen(openDrawer, onAdd = { stack.add(Sub.Run(0)) }, onOpen = { stack.add(Sub.Run(it)) }, onHome = goHome)
            Screen.PROGRAMS -> ProgramsScreen(openDrawer, onOpen = { stack.add(Sub.Prog(it)) }, onCreate = { stack.add(Sub.Create) }, onHome = goHome)
            Screen.RINGTONES -> RingtonesScreen(openDrawer, onHome = goHome)
            Screen.CHECK -> CheckScreen(openDrawer, onHome = goHome)
            Screen.SETTINGS -> SettingsScreen(
                openDrawer, onThemeChange,
                onOpenAdmin = { stack.add(Sub.Admin) },
                onOpenCheck = { screen = Screen.CHECK },
                onOpenHistory = { stack.add(Sub.History) },
                onHome = goHome,
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(
    title: String,
    openDrawer: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val autoHome = LocalGoHome.current
    val homeAction = onHome ?: if (onBack != null) autoHome else null
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            when {
                onBack != null -> IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") }
                openDrawer != null -> IconButton(onClick = openDrawer) { Icon(Icons.Filled.Menu, "Mở menu") }
            }
        },
        actions = {
            if (homeAction != null && openDrawer == null) {
                IconButton(onClick = homeAction) { Icon(Icons.Filled.Home, "Về Hôm nay") }
            } else if (onHome != null && openDrawer != null) {
                IconButton(onClick = onHome) { Icon(Icons.Filled.Home, "Về Hôm nay") }
            }
            actions()
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}
