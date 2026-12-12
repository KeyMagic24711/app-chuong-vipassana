package vn.chuongthien.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
    RINGTONES("Nhạc chuông", Icons.Filled.Notifications),
    CHECK("Kiểm tra độ tin cậy", Icons.Filled.CheckCircle),
    HISTORY("Lịch sử chuông", Icons.Filled.DateRange),
    SETTINGS("Cài đặt", Icons.Filled.Settings),
}

/** Màn đang sửa chuông: id > 0 là sửa, 0 là thêm mới, copyOf > 0 là nhân bản. */
data class EditTarget(val bellId: Long = 0, val copyOf: Long = 0)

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
    var edit by remember { mutableStateOf<EditTarget?>(null) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val e = edit
    if (e != null) {
        BackHandler { edit = null }
        EditBellScreen(target = e, onDone = { edit = null }, onDuplicate = { edit = EditTarget(copyOf = it) })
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
                onEdit = { edit = EditTarget(bellId = it) },
                onAdd = { edit = EditTarget() },
                onDuplicate = { edit = EditTarget(copyOf = it) },
                onOpenCheck = { screen = Screen.CHECK },
            )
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
