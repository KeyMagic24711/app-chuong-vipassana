package vn.chuongthien.app.ui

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Prefs

enum class Screen(val title: String, val icon: ImageVector) {
    TODAY("Hôm nay", Icons.Filled.Home),
    PROGRAMS("Chương trình chuông", Icons.AutoMirrored.Filled.List),
    RINGTONES("Nhạc chuông", Icons.Filled.Notifications),
    CHECK("Kiểm tra độ tin cậy", Icons.Filled.CheckCircle),
    HISTORY("Lịch sử chuông", Icons.Filled.DateRange),
    SETTINGS("Cài đặt", Icons.Filled.Settings),
}

/** Các màn mở chồng lên màn chính. */
sealed interface Sub {
    data class Edit(val t: EditTarget) : Sub
    data class Prog(val id: Long) : Sub
    data class Day(val programId: Long, val day: Int) : Sub
    data object Create : Sub
}

/** Màn đang sửa chuông: id > 0 là sửa, 0 là thêm mới (vào ngày [day] của chương trình [programId]), copyOf > 0 là nhân bản. */
data class EditTarget(val bellId: Long = 0, val copyOf: Long = 0, val programId: Long = 1, val day: Int = 0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(startScreen: Screen, onThemeChange: (Int) -> Unit) {
    var screen by rememberSaveable { mutableStateOf(startScreen) }
    val stack = remember { mutableStateListOf<Sub>() }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val pop: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    val replaceTop: (Sub) -> Unit = { pop(); stack.add(it) }
    val edit: (Long) -> Unit = { stack.add(Sub.Edit(EditTarget(bellId = it))) }
    val add: (Long, Int) -> Unit = { pid, d -> stack.add(Sub.Edit(EditTarget(programId = pid, day = d))) }
    val duplicate: (Long) -> Unit = { stack.add(Sub.Edit(EditTarget(copyOf = it))) }

    val top = stack.lastOrNull()
    if (top != null) {
        BackHandler { pop() }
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
                    "Chuông Vipassana", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(24.dp)
                )
                Screen.entries.forEach { s ->
                    NavigationDrawerItem(
                        label = { Text(s.title) },
                        icon = { Icon(s.icon, null) },
                        selected = s == screen,
                        onClick = { screen = s; scope.launch { drawer.close() } },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        },
    ) {
        val openDrawer: () -> Unit = { scope.launch { drawer.open() } }
        when (screen) {
            Screen.TODAY -> TodayScreen(
                openDrawer = openDrawer,
                onEdit = edit,
                onAdd = add,
                onDuplicate = duplicate,
                onOpenCheck = { screen = Screen.CHECK },
            )
            Screen.PROGRAMS -> ProgramsScreen(openDrawer, onOpen = { stack.add(Sub.Prog(it)) }, onCreate = { stack.add(Sub.Create) })
            Screen.RINGTONES -> RingtonesScreen(openDrawer)
            Screen.CHECK -> CheckScreen(openDrawer)
            Screen.HISTORY -> HistoryScreen(openDrawer)
            Screen.SETTINGS -> SettingsScreen(openDrawer, onThemeChange)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(title: String, openDrawer: (() -> Unit)? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            when {
                onBack != null -> IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") }
                openDrawer != null -> IconButton(onClick = openDrawer) { Icon(Icons.Filled.Menu, "Mở menu") }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}
