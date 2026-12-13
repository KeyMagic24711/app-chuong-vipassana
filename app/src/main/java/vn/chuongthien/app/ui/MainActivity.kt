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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.R
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs

/** Các màn chính. [inMenu] false: không có trong menu ☰ (Lịch sử chuông chỉ mở từ Cài đặt). [gapBefore]: có vạch ngăn phía trên. */
enum class Screen(val title: String, val icon: ImageVector, val inMenu: Boolean = true, val gapBefore: Boolean = false) {
    TODAY("Hôm nay", Ic.Bell),
    /** Mục menu mở bảng Tạm tắt chuông ở màn Hôm nay, không phải một màn riêng */
    PAUSE("Tạm tắt chuông", Ic.Pause),
    SCHEDULE("Lịch khóa thiền", Ic.Cal),
    PROGRAMS("Chương trình chuông", Ic.ListI),
    RINGTONES("Nhạc chuông", Ic.Music),
    HISTORY("Lịch sử chuông", Ic.Hist, inMenu = false),
    CHECK("Khắc phục sự cố", Ic.Shield, gapBefore = true),
    SETTINGS("Cài đặt", Ic.Gear),
}

/** Các màn mở chồng lên màn chính. */
sealed interface Sub {
    data class Edit(val t: EditTarget) : Sub
    data class Prog(val id: Long) : Sub
    data class Day(val programId: Long, val day: Int) : Sub
    data object Create : Sub
    data class Run(val id: Long) : Sub
    data object Admin : Sub
    data object Start : Sub
    data object ChangePw : Sub
    data object Restore : Sub
    data object Pin : Sub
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
            "HISTORY" -> Screen.HISTORY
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
        // Lần đầu mở app mà còn quyền chưa cho: hiện màn Thiết lập ban đầu (mockup 30)
        val showSetup = !firstRun.getBoolean("seenCheck", false) &&
            Checks.items(this).any { !it.ok }
        firstRun.edit().putBoolean("seenCheck", true).apply()
        Scheduler.rescheduleAsync(this, Scheduler.Mode.PLAIN)
        setContent {
            var themeMode by remember { mutableIntStateOf(prefs.themeMode) }
            var setup by rememberSaveable { mutableStateOf(showSetup) }
            ChuongTheme(themeMode) {
                if (setup) SetupScreen(onDone = {
                    setup = false
                    Scheduler.rescheduleAsync(this, Scheduler.Mode.PLAIN)
                }) else AppRoot(
                    startScreen = Screen.TODAY,
                    themeMode = themeMode,
                    onThemeChange = { prefs.themeMode = it; themeMode = it },
                    openRequest = openRequest.value,
                    onOpenHandled = { openRequest.value = null },
                )
            }
        }
    }
}

@Composable
fun AppRoot(startScreen: Screen, themeMode: Int, onThemeChange: (Int) -> Unit, openRequest: Screen? = null, onOpenHandled: () -> Unit = {}) {
    var screen by rememberSaveable { mutableStateOf(startScreen) }
    val stack = remember { mutableStateListOf<Sub>() }
    var pauseAsk by remember { mutableIntStateOf(0) }
    // Lịch sử có nút quay lại (mockup 17): về màn đã mở nó
    var histFrom by rememberSaveable { mutableStateOf(Screen.TODAY) }
    LaunchedEffect(openRequest) {
        if (openRequest != null) { stack.clear(); screen = openRequest; onOpenHandled() }
    }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val unsaved = remember { Unsaved() }
    var askUnsaved by remember { mutableStateOf(false) }
    val home: () -> Unit = { askUnsaved = false; stack.clear(); screen = Screen.TODAY }
    val goHome: () -> Unit = { if (unsaved.isDirty()) askUnsaved = true else home() }
    val pop: () -> Unit = { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    val replaceTop: (Sub) -> Unit = { pop(); stack.add(it) }
    val edit: (Long) -> Unit = { stack.add(Sub.Edit(EditTarget(bellId = it))) }
    val add: (Long, Int) -> Unit = { pid, d -> stack.add(Sub.Edit(EditTarget(programId = pid, day = d))) }
    val duplicate: (Long) -> Unit = { stack.add(Sub.Edit(EditTarget(copyOf = it))) }

    val top = stack.lastOrNull()
    val atHome = top == null && (screen == Screen.TODAY || screen == Screen.PAUSE)
    CompositionLocalProvider(LocalGoHome provides (if (atHome) null else goHome), LocalUnsaved provides unsaved) {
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
                is Sub.Run -> AddRunScreen(runId = top.id, onBack = pop)
                Sub.Admin -> AdminScreen(onBack = pop)
                Sub.Start -> StartCourseScreen(onBack = pop, onStarted = home, onOpenRun = { replaceTop(Sub.Run(it)) })
                Sub.ChangePw -> ChangePasswordScreen(onBack = pop)
                Sub.Restore -> RestoreScreen(onBack = pop)
                Sub.Pin -> PinScreen(onBack = pop)
            }
        } else {
            // Các màn mở từ menu: nút quay lại của máy hoặc vuốt cạnh màn hình về thẳng Hôm nay
            BackHandler(enabled = drawer.isOpen || screen != Screen.TODAY) {
                if (drawer.isOpen) scope.launch { drawer.close() } else screen = Screen.TODAY
            }
            ModalNavigationDrawer(
                drawerState = drawer,
                drawerContent = {
                    AppDrawer(
                        screen = screen, open = drawer.isOpen, themeMode = themeMode, onThemeChange = onThemeChange,
                        onPick = { s ->
                            if (s == Screen.HISTORY) histFrom = Screen.TODAY
                            if (s == Screen.PAUSE) { screen = Screen.TODAY; pauseAsk++ } else screen = s
                            scope.launch { drawer.close() }
                        },
                        onStart = {
                            stack.add(Sub.Start)
                            scope.launch { drawer.close() }
                        },
                    )
                },
            ) {
                val openDrawer: () -> Unit = { scope.launch { drawer.open() } }
                when (screen) {
                    Screen.TODAY, Screen.PAUSE -> TodayScreen(
                        openDrawer = openDrawer,
                        onEdit = { stack.add(Sub.Edit(it)) },
                        onOpenCheck = { screen = Screen.CHECK },
                        pauseAsk = pauseAsk,
                        onPauseHandled = { pauseAsk = 0 },
                        onOpenHistory = { histFrom = Screen.TODAY; screen = Screen.HISTORY },
                        onAddRun = { stack.add(Sub.Run(0)) },
                        onStartCourse = { stack.add(Sub.Start) },
                    )
                    Screen.SCHEDULE -> ScheduleScreen(openDrawer, onAdd = { stack.add(Sub.Run(0)) }, onOpen = { stack.add(Sub.Run(it)) })
                    Screen.PROGRAMS -> ProgramsScreen(openDrawer, onOpen = { stack.add(Sub.Prog(it)) }, onCreate = { stack.add(Sub.Create) })
                    Screen.RINGTONES -> RingtonesScreen(openDrawer)
                    Screen.CHECK -> CheckScreen(openDrawer)
                    Screen.HISTORY -> HistoryScreen(onBack = { screen = histFrom })
                    Screen.SETTINGS -> SettingsScreen(
                        openDrawer, onThemeChange,
                        onOpenAdmin = { stack.add(Sub.Admin) },
                        onOpenCheck = { screen = Screen.CHECK },
                        onOpenHistory = { histFrom = Screen.SETTINGS; screen = Screen.HISTORY },
                        onOpenChangePw = { stack.add(Sub.ChangePw) },
                        onOpenRestore = { stack.add(Sub.Restore) },
                        onOpenPin = { stack.add(Sub.Pin) },
                    )
                }
            }
        }
    }
    if (askUnsaved) UnsavedDialog(
        onCancel = home,
        onSave = { askUnsaved = false; unsaved.save?.invoke { home() } },
        onDismiss = { askUnsaved = false },
    )
}

/** Menu ☰ như mockup: thẻ khóa đang chạy, các mục, cuối menu chọn Giao diện. */
@Composable
private fun AppDrawer(screen: Screen, open: Boolean, themeMode: Int, onThemeChange: (Int) -> Unit, onPick: (Screen) -> Unit, onStart: () -> Unit) {
    val ctx = LocalContext.current
    var card by remember { mutableStateOf(Triple("", "", "")) }
    var canStart by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (!open) return@LaunchedEffect
        val r = Courses.running(ctx)
        canStart = r == null
        card = if (r != null) Triple(
            "Đang chạy", "${r.run.name} · Ngày ${r.dayNow}", "${Courses.dm(r.first)} đến ${Courses.dm(r.last)}",
        ) else {
            val d = Plan.defaultProgram(ctx)
            if (d != null) Triple("Đang chạy", "Chế độ mặc định · ${d.name}", "Không có khóa thiền nào đang chạy")
            else Triple("Không có khóa thiền nào đang chạy", "Chưa chọn Chế độ mặc định", "Hôm nay không có chuông nào")
        }
    }
    ModalDrawerSheet(
        drawerContainerColor = Tok.bg,
        drawerShape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
        modifier = Modifier.width(300.dp),
    ) {
        Column(Modifier.fillMaxHeight().padding(start = 14.dp, end = 14.dp, top = 28.dp, bottom = 20.dp)) {
            Row(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_wheel), null, Modifier.size(38.dp), tint = Tok.gold)
                Spacer(Modifier.width(10.dp))
                Text("Vipassana Bell", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Tok.title)
            }
            if (card.second.isNotEmpty()) DrawerCard(card.first, card.second, card.third, if (canStart) onStart else null)
            Screen.entries.filter { it.inMenu }.forEach { s ->
                if (s.gapBefore) HorizontalDivider(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), color = Tok.line)
                DrawerItem(s.icon, s.title, selected = s == screen && s != Screen.PAUSE, onClick = { onPick(s) })
            }
            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = Tok.line)
            Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Giao diện", fontSize = 12.5.sp, color = Tok.ink2)
                Seg(listOf("Theo máy", "Sáng", "Tối"), themeMode, onThemeChange, small = true)
            }
        }
    }
}
