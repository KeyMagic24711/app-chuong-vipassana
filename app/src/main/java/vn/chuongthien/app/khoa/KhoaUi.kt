package vn.chuongthien.app.khoa

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Giữ chữ "Cài đặt" ở đầu màn chừng này. */
const val HOLD_TITLE_MS = 7_000L

/** Việc làm khi giữ đủ lâu ở tiêu đề; [KhoaHost] đặt, màn Cài đặt gắn vào tiêu đề bằng [titleHold]. */
val LocalTitleHold = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Không rung, không đổi màu, không có lời cho trợ năng: người không có quyền giữ bao lâu cũng không thấy gì. */
fun Modifier.titleHold(go: (() -> Unit)?): Modifier = if (go == null) this else pointerInput(go) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var held = true
        withTimeoutOrNull(HOLD_TITLE_MS) { waitForUpOrCancellation(); held = false }
        if (held) { go(); waitForUpOrCancellation() }
    }
}

/** Bọc ngoài cả app: phần thường ở dưới, màn Hướng dẫn thiền phủ lên trên khi mở được. */
@Composable
fun KhoaHost(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var door by remember { mutableStateOf<Khoa.Door?>(null) }
    var busy by remember { mutableStateOf(false) }
    val hold = remember { { if (!busy) { busy = true; scope.launch(UiMain) { try { door = Khoa.knock(ctx) } finally { busy = false } } }; Unit } }
    MainEffect(Unit) { Khoa.opened(ctx) }
    Box(Modifier.fillMaxSize()) {
        Box(if (door != null) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalTitleHold provides hold, content = content)
        }
        door?.let { d -> KhoaTheme { KhoaScreen(d) { door = null } } }
    }
}

/** Màu của phần này: bộ Cổ điển theo Mẫu 14, bộ Hiện đại dùng luôn màu của app. */
fun khoaPal(set: Int, dark: Boolean): Pal {
    val p = palette(set, dark)
    if (set == ThemeSet.MODERN) return p
    return if (dark) p.copy(
        bg = Color(0xFF0B1020), surface = Color(0xFF161C30), surface2 = Color(0xFF27304A), line = Color(0xFF2B3450), line2 = Color(0xFF57503C),
        ink = Color(0xFFE9E4D8), ink2 = Color(0xFFA8A9B4), ink3 = Color(0xFFA8A9B4), title = Color(0xFFE9E4D8), primary = Color(0xFFEDBE72), onPrimary = Color(0xFF17120A),
        chip = Color(0xFF1D1E2C), onChip = Color(0xFFEDBE72), gold = Color(0xFFEDBE72), danger = Color(0xFFF4AB97), dangerBg = Color(0xFF38261E), swOff = Color(0xFF434C68), segOn = Color(0xFF27304A),
    ) else p.copy(
        bg = Color.White, surface = Color(0xFFFAF6EC), surface2 = Color(0xFFEDE5D2), line = Color(0xFFE9E1CE), line2 = Color(0xFFDCCB9F),
        ink = Color(0xFF16203F), ink2 = Color(0xFF565B70), ink3 = Color(0xFF565B70), title = Color(0xFF16203F), primary = Color(0xFF1E2B58), onPrimary = Color.White,
        chip = Color(0xFFF6ECD6), onChip = Color(0xFF84590F), gold = Color(0xFF84590F), danger = Color(0xFFA5231B), dangerBg = Color(0xFFFBE9E3), swOff = Color(0xFFA9A9B2),
    )
}

private val LocalFlip = staticCompositionLocalOf { {} }

@Composable
fun KhoaTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val outer = pal
    var own by remember { mutableStateOf(Khoa.dark(ctx)) }
    val p = khoaPal(ThemeSet.current, own ?: outer.dark)
    val view = LocalView.current
    DisposableEffect(p) {
        bars(view.context, view, p)
        onDispose { bars(view.context, view, outer) }
    }
    CompositionLocalProvider(LocalPal provides p, LocalFlip provides { own = !p.dark; Khoa.setDark(ctx, !p.dark) }) {
        Box(Modifier.fillMaxSize().background(p.bg).pointerInput(Unit) {}) { content() }
    }
}

@Suppress("DEPRECATION")
private fun bars(ctx: Context, view: android.view.View, p: Pal) {
    val w = (ctx as? Activity)?.window ?: return
    w.statusBarColor = p.bg.toArgb(); w.navigationBarColor = p.bg.toArgb()
    WindowCompat.getInsetsController(w, view).let { it.isAppearanceLightStatusBars = !p.dark; it.isAppearanceLightNavigationBars = !p.dark }
}

private enum class V { ACT, PASS, NET, TWO, LOAD, CHOOSE, MAIN, LIST }

@Composable
fun KhoaScreen(door: Khoa.Door, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val tick by Khoa.tick.collectAsState(UiMain)
    val run by KhoaRun.state.collectAsState(UiMain)
    val list = remember(tick) { Khoa.list(ctx) }
    var v by remember { mutableStateOf(when (door) { Khoa.Door.ACTIVATE -> V.ACT; Khoa.Door.PASSWORD -> V.PASS; Khoa.Door.NET -> V.NET; Khoa.Door.IN -> V.TWO }) }
    // Vừa kích hoạt ở Bell Remote: báo một lần chỗ vào lần sau (Mẫu 35.8).
    var told by remember { mutableStateOf(false) }
    var id by remember { mutableStateOf("") }
    var day by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(Khoa.clock()) }
    val k = list.firstOrNull { it.id == id } ?: KhoaRun.kh?.takeIf { it.id == id }

    fun enter(x: KhoaHoc) {
        id = x.id
        day = KhoaRun.suggest(ctx, x)
        v = if (KhoaFile.missing(ctx, x).isEmpty()) V.CHOOSE else V.LOAD
    }
    /** Đã vào được: đang có buổi chạy thì vào thẳng, một khóa thì mở luôn, nhiều khóa thì chọn. */
    fun inside() {
        val r = KhoaRun.restore(ctx)
        val l = Khoa.list(ctx)
        if (r != null) { id = r.khoa; day = r.day; v = V.MAIN } else if (l.size == 1) enter(l[0]) else v = V.TWO
    }

    LaunchedEffect(Unit) {
        if (door == Khoa.Door.IN) inside()
        while (true) { KhoaRun.tick(ctx); now = Khoa.clock(); delay(500) }
    }
    // Bị thu quyền: đóng lại, trừ khi bài cuối còn đang phát.
    MainEffect(tick, run == null) { if (v !in listOf(V.ACT, V.PASS, V.NET) && Khoa.list(ctx).isEmpty() && KhoaRun.state.value == null) onExit() }
    BackHandler { if (v == V.LIST) v = if (run != null) V.MAIN else V.CHOOSE else onExit() }

    Box(Modifier.fillMaxSize()) {
    when (v) {
        V.ACT -> ActivateView(onBack = onExit, onOpen = { told = BuildConfig.REMOTE; inside() }, onGone = onExit)
        V.PASS -> PasswordView(onBack = onExit, onOpen = ::inside)
        V.NET -> Message(tr("Cần nối mạng", "Internet needed"), tr("Bật Wi-Fi hoặc 4G một lát rồi thử lại", "Turn on Wi-Fi or mobile data for a moment, then try again"), onExit) {
            if (k != null) v = V.LOAD
            else scope.launch(UiMain) { when (Khoa.knock(ctx)) { null -> onExit(); Khoa.Door.ACTIVATE -> v = V.ACT; Khoa.Door.PASSWORD -> v = V.PASS; Khoa.Door.IN -> inside(); Khoa.Door.NET -> {} } }
        }
        V.TWO -> TwoView(list, onExit, ::enter)
        V.LOAD -> if (k != null) LoadView(k, onExit) { ok -> v = if (ok) V.CHOOSE else V.NET }
        V.CHOOSE -> if (k != null) ChooseView(k, day.coerceIn(0, (k.days - 1).coerceAtLeast(0)), { day = it }, onExit, onList = { v = V.LIST }) { m -> KhoaRun.start(ctx, k, day, m); v = V.MAIN }
        V.MAIN -> run.let { r ->
            if (r == null) MainEffect(Unit) { if (Khoa.list(ctx).isEmpty()) onExit() else if (k != null) enter(k) else inside() }
            else MainView(r, k, now, onExit, onList = { v = V.LIST }, onDay = { day = it; v = V.CHOOSE }) { KhoaRun.finish(ctx); onExit() }
        }
        V.LIST -> if (k != null) ListView(k, day.coerceIn(0, (k.days - 1).coerceAtLeast(0)), { day = it }, run) { v = if (run != null) V.MAIN else V.CHOOSE }
    }
    if (told) Row(
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.ink).padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(tr("Lần sau vào ở Cài đặt, Xem thêm", "Next time, open it in Settings, See more"), Modifier.weight(1f).padding(vertical = 14.dp), color = pal.bg, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
        Text(tr("Đã hiểu", "Got it"), Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { told = false }.padding(12.dp), color = pal.bg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
    }
}

// ───────── Mẩu dùng chung ─────────

@Composable
internal fun KTop(icon: ImageVector, label: String, onClick: () -> Unit, title: String? = null, right: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 58.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBtn(icon, label, onClick, tint = pal.ink2)
        Text(title.orEmpty(), Modifier.weight(1f).padding(start = 4.dp), color = pal.title, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        right()
    }
}

@Composable
private fun FlipBtn() {
    val flip = LocalFlip.current
    IconBtn(Ico.Theme, if (pal.dark) tr("Đổi sang nền sáng", "Switch to light") else tr("Đổi sang nền tối", "Switch to dark"), flip, tint = pal.ink2)
}

/** Ô nhập một dòng có nhãn nhỏ ở trên. */
@Composable
fun KField(
    label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "", secret: Boolean = false, digits: Boolean = false,
    wrong: Boolean = false, enabled: Boolean = true, big: Boolean = false, onDone: () -> Unit = {},
) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.5.dp, if (wrong) pal.danger else pal.line, shape).padding(horizontal = 18.dp, vertical = 11.dp)) {
        Text(label, color = pal.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth().heightIn(min = 34.dp).semantics { contentDescription = label }, enabled = enabled, singleLine = true,
            textStyle = TextStyle(color = pal.ink, fontFamily = Jakarta, fontSize = if (big) 22.sp else 16.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(pal.primary),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (digits) KeyboardType.NumberPassword else if (secret) KeyboardType.Password else KeyboardType.Text, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, color = pal.ink2, fontSize = if (big) 20.sp else 16.sp, fontWeight = FontWeight.Medium)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun Entry(title: String, label: String, hint: String, error: String?, button: String, enabled: Boolean, value: String, onChange: (String) -> Unit, digits: Boolean, onBack: () -> Unit, locked: Boolean, go: () -> Unit) {
    Column(Modifier.fillMaxSize().imePadding()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onBack, title)
        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KField(label, value, onChange, placeholder = if (digits) tr("6 số", "6 digits") else "", secret = !digits, digits = digits, wrong = error != null, enabled = !locked, big = true) { if (enabled) go() }
            Text(error ?: hint, Modifier.padding(horizontal = 6.dp), color = if (error != null) pal.danger else pal.ink2, fontSize = 14.5.sp, fontWeight = if (error != null) FontWeight.SemiBold else FontWeight.Normal)
            PrimaryButton(button, go, enabled = enabled)
        }
    }
}

@Composable
internal fun ActivateView(onBack: () -> Unit, onOpen: () -> Unit, onGone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    fun go() {
        busy = true
        scope.launch(UiMain) {
            val r = Khoa.activate(ctx, code)
            busy = false
            code = ""
            when (r) {
                Khoa.Activate.Ok -> onOpen()
                Khoa.Activate.Gone -> onGone()
                is Khoa.Activate.Wrong -> err = if (r.left > 0) tr("Mã chưa đúng, còn %d lần.", "Wrong code, %d tries left.").format(r.left) else blocked(15)
                is Khoa.Activate.Blocked -> err = blocked(r.minutes)
                Khoa.Activate.Net -> err = tr("Chưa nối được mạng. Thử lại.", "No connection. Try again.")
            }
        }
    }
    Entry(tr("Kích hoạt", "Activate"), tr("Mã kích hoạt", "Activation code"), tr("Nhập 6 số bạn vừa được cho.", "Enter the 6 digits you were given."), err,
        if (busy) tr("Đang kích hoạt…", "Activating…") else tr("Kích hoạt", "Activate"), code.length == 6 && !busy, code, { code = it.filter(Char::isDigit).take(6) }, true, onBack, busy, ::go)
}

private fun blocked(m: Int) = tr("Bạn đã nhập sai 5 lần. Thử lại sau %d phút.", "5 wrong tries. Try again in %d minutes.").format(m)

@Composable
internal fun PasswordView(onBack: () -> Unit, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf(Khoa.vaoBlocked(ctx).takeIf { it > 0 }?.let { blocked(it) }) }
    fun go() {
        busy = true
        scope.launch(UiMain) {
            val ok = Khoa.checkVao(ctx, pw)
            busy = false
            pw = ""
            val m = Khoa.vaoBlocked(ctx)
            if (ok) onOpen() else err = if (m > 0) blocked(m) else tr("Mật khẩu chưa đúng, còn %d lần.", "Wrong password, %d tries left.").format(Khoa.vaoLeft(ctx))
        }
    }
    val has = remember { Khoa.hasVao(ctx) }
    Entry(tr("Mật khẩu vào", "Entry password"), tr("Mật khẩu", "Password"),
        if (has) tr("Chữ hoa hay chữ thường đều được.", "Upper or lower case does not matter.") else tr("Chưa có mật khẩu vào. Hỏi người đã cho bạn mã kích hoạt.", "No entry password yet. Ask the person who gave you the activation code."),
        err, tr("Vào", "Enter"), has && pw.length >= 4 && !busy, pw, { pw = it.take(60) }, false, onBack, !has || busy, ::go)
}

@Composable
private fun Message(title: String, sub: String, onExit: () -> Unit, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.X, tr("Thoát", "Close"), onExit)
        Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(title, color = pal.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, Modifier.padding(top = 4.dp, bottom = 22.dp), color = pal.ink2, fontSize = 14.5.sp, textAlign = TextAlign.Center)
            PrimaryButton(tr("Thử lại", "Try again"), onRetry, fill = false)
        }
    }
}

@Composable
private fun LoadView(k: KhoaHoc, onExit: () -> Unit, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val l by KhoaFile.loading.collectAsState(UiMain)
    val n = remember { KhoaFile.missing(ctx, k).size }
    MainEffect(Unit) { onDone(KhoaFile.fetch(ctx, k)) }
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.X, tr("Thoát", "Close"), onExit)
        Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
            val f = l?.let { (it.done + it.pct / 100f) / it.total } ?: 0f
            val bg = pal.line; val fg = pal.gold
            Canvas(Modifier.size(230.dp)) {
                val s = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
                drawArc(bg, 0f, 360f, false, style = s)
                if (f > 0f) drawArc(fg, -90f, 360f * f, false, style = s)
            }
            Text(tr("Đang tải %d bài", "Downloading %d tracks").format(l?.total ?: n), Modifier.padding(top = 26.dp), color = pal.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(tr("Chỉ lần đầu cần mạng", "Internet is needed only the first time"), Modifier.padding(top = 3.dp), color = pal.ink2, fontSize = 14.5.sp)
        }
    }
}

@Composable
private fun BigChoice(title: String, sub: String?, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(pal.surface).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 17.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = if (enabled) pal.gold else pal.ink2, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        if (sub != null) Text(sub, color = pal.ink2, fontSize = 14.5.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun TwoView(list: List<KhoaHoc>, onExit: () -> Unit, onPick: (KhoaHoc) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onExit, tr("Khóa ngắn ngày", "Short courses")) { FlipBtn() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("Hôm nay dùng khóa nào?", "Which course today?"), color = pal.ink, fontSize = 25.sp, lineHeight = 31.sp, fontWeight = FontWeight.SemiBold)
            list.forEach { k -> BigChoice(k.name, if (k.days > 1) tr("%d ngày", "%d days").format(k.days) else null) { onPick(k) } }
        }
    }
}

/** ‹ Ngày N › và bảng chọn ngày. */
@Composable
internal fun DayBar(day: Int, days: Int, count: (Int) -> Int, onDay: (Int) -> Unit) {
    var pick by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StepKey(null, Ico.Prev, tr("Ngày trước", "Previous day"), 56.dp, day > 0) { onDay(day - 1) }
        Text(tr("Ngày %d", "Day %d").format(day + 1), Modifier.weight(1f).clip(CircleShape).clickable { pick = true }.padding(vertical = 12.dp), color = pal.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        StepKey(null, Ico.Next, tr("Ngày sau", "Next day"), 56.dp, day < days - 1) { onDay(day + 1) }
    }
    if (pick) AppSheet(tr("Chọn ngày", "Choose a day"), { pick = false }) {
        repeat(days) { i -> Line(tr("Ngày %d", "Day %d").format(i + 1), if (i == day) tr("Đang xem", "Viewing") else tr("%d bài", "%d tracks").format(count(i))) { pick = false; onDay(i) } }
    }
}

/** Một dòng chữ trong bảng: tên bên trái, chi tiết bên phải. */
@Composable
internal fun Line(text: String, right: String = "", accent: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 54.dp).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (right.isNotEmpty()) Text(right, Modifier.padding(start = 10.dp), color = if (accent) pal.gold else pal.ink2, fontSize = 14.sp, fontWeight = if (accent) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun RoundKey(text: String, label: String, onClick: () -> Unit) {
    Box(Modifier.size(52.dp, 48.dp).clip(CircleShape).background(pal.surface2).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Text(text, color = pal.ink, fontSize = 20.sp)
    }
}

@Composable
internal fun ChooseView(k: KhoaHoc, day: Int, onDay: (Int) -> Unit, onExit: () -> Unit, onList: () -> Unit, onStart: (Int) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items = k.day(day)
    var reset by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf<Int?>(null) }
    var end by remember { mutableStateOf(false) }
    val holding = !BuildConfig.REMOTE && KhoaRun.active(ctx)
    fun go(m: Int) { if (m == Run.DONG) awake(ctx); onStart(m) }
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.X, tr("Thoát", "Close"), onExit) { FlipBtn() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (k.days > 1) DayBar(day, k.days, { k.day(it).size }, onDay)
            else Text(tr("Hôm nay", "Today"), color = pal.ink, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(pal.surface).padding(horizontal = 14.dp, vertical = 6.dp)) {
                if (items.isNotEmpty()) Row(Modifier.heightIn(min = 62.dp), verticalAlignment = Alignment.CenterVertically) {
                    fun by(n: Int) { Khoa.saveMine(ctx, k, k.use.pad(k.days).with(day, Lich.shift(items, n))); scope.launch(UiMain) { Khoa.push(ctx) } }
                    Text(tr("Bắt đầu lúc", "Starts at"), Modifier.weight(1f).padding(start = 8.dp), color = pal.ink2, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    RoundKey("−", tr("Sớm hơn 5 phút", "5 minutes earlier")) { by(-5) }
                    Text(vn.chuongthien.app.Hours.hm(items.first().t), Modifier.width(84.dp), color = pal.ink, fontSize = 26.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center)
                    RoundKey("+", tr("Muộn hơn 5 phút", "5 minutes later")) { by(5) }
                }
                Line(if (items.isEmpty()) tr("Chưa có bài nào", "No tracks yet") else tr("%d bài, xong lúc %s", "%d tracks, ends at %s").format(items.size, vn.chuongthien.app.Hours.hm(items.maxOf { it.t + mins(k, it) })), tr("Xem và sửa", "View and edit"), true, onList)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(when {
                    k.mine == null -> tr("Đang dùng lịch mặc định, đã tải đủ bài", "Using the default schedule, all tracks downloaded")
                    Khoa.newer(ctx, k) -> tr("Có lịch mặc định mới", "There is a new default schedule")
                    else -> tr("Đang dùng lịch bạn đã sửa", "Using your edited schedule")
                }, Modifier.weight(1f), color = pal.ink2, fontSize = 14.sp)
                if (k.mine != null) LinkText(tr("Đặt về mặc định", "Reset to default")) { reset = true }
            }
            if (holding) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(pal.dangerBg).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Chuông của máy vẫn đang nghỉ", "The phone's bells are still off"), Modifier.weight(1f), color = pal.danger, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                LinkText(tr("Kết thúc khóa", "End the course")) { end = true }
            }
            Spacer(Modifier.height(6.dp))
            BigChoice(tr("Tự bấm", "By hand"), tr("Đến giờ, app hiện bài cần phát. Bạn bấm thì mới phát.", "At the time, the app shows the track. It plays only when you tap."), items.isNotEmpty()) { if (BuildConfig.REMOTE || holding) go(Run.TAY) else ask = Run.TAY }
            BigChoice(tr("Tự động", "Automatic"), tr("Đến giờ, app tự phát. Bạn không phải bấm.", "At the time, the app plays by itself. No tapping needed."), items.isNotEmpty()) { if (BuildConfig.REMOTE || holding) go(Run.DONG) else ask = Run.DONG }
        }
    }
    if (reset) ResetDialog(k) { reset = false }
    ask?.let { m ->
        AppDialog(tr("Bắt đầu khóa thiền?", "Start the course?"), { ask = null }, confirm = tr("Bắt đầu", "Start"), onConfirm = { ask = null; go(m) }) {
            Muted(tr("Mọi chuông bình thường của máy sẽ nghỉ, tới khi bạn bấm Kết thúc khóa hoặc sang hôm sau.", "All normal bells on this phone stop until you tap End the course, or until the next day."))
        }
    }
    if (end) EndDialog({ end = false }) { end = false; KhoaRun.finish(ctx); onExit() }
}

@Composable
private fun EndDialog(onDismiss: () -> Unit, onEnd: () -> Unit) =
    AppDialog(tr("Kết thúc khóa?", "End the course?"), onDismiss, confirm = tr("Kết thúc", "End"), danger = true, onConfirm = onEnd, dismiss = tr("Chưa", "Not yet")) {
        Muted(if (BuildConfig.REMOTE) tr("Bài đang phát sẽ dừng.", "The track playing now stops.") else tr("Bài đang phát sẽ dừng. Chuông bình thường của máy kêu lại từ bây giờ.", "The track playing now stops. The phone's normal bells ring again from now."))
    }

@Composable
private fun LinkText(text: String, onClick: () -> Unit) =
    Box(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 46.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) { Text(text, color = pal.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold) }

@Composable
private fun ResetDialog(k: KhoaHoc, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    AppDialog(tr("Đặt về lịch mặc định?", "Reset to the default schedule?"), onDone, confirm = tr("Đặt về mặc định", "Reset"), dismiss = tr("Giữ lịch của tôi", "Keep mine"),
        onConfirm = { Khoa.resetMine(ctx, k); val c = ctx.applicationContext; vn.chuongthien.app.alarm.Scheduler.scope.launch { Khoa.push(c); Khoa.hello(c); Khoa.list(c).firstOrNull { it.id == k.id }?.let { KhoaFile.fetch(c, it) } }; onDone() }) {
        Muted(tr("App lấy lịch mặc định mới nhất. Những chỗ bạn đã sửa sẽ mất.", "The app takes the newest default schedule. Your changes will be lost."))
    }
}

/** Tự động thì điện thoại phải được phép thức: chỉ hỏi lúc này, và chỉ khi máy chưa cho. */
private fun awake(ctx: Context) {
    val pm = ctx.getSystemService(PowerManager::class.java)
    if (pm.isIgnoringBatteryOptimizations(ctx.packageName)) return
    @Suppress("BatteryLife")
    runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

internal fun mins(k: KhoaHoc?, x: Muc): Int = Lich.minutes(k?.find(x.b)?.ms ?: 0)
internal fun <T> List<List<T>>.pad(n: Int): List<List<T>> = List(maxOf(n, size)) { getOrElse(it) { emptyList() } }
internal fun <T> List<T>.with(i: Int, v: T): List<T> = mapIndexed { j, x -> if (j == i) v else x }

fun clockText(ms: Long): String = (ms / 1000).let { "%d:%02d".format(it / 60, it % 60) }

/** Dòng chữ dưới tên bài. */
fun statusText(r: Run, now: Long, ready: Boolean): String {
    val x = r.cur ?: return tr("Đã phát hết các bài", "All tracks have played")
    if (!ready && !r.busy) return tr("Bài chưa tải về, cần nối mạng", "Not downloaded yet, internet needed")
    return when (r.st) {
        St.WAIT -> (if (r.auto()) tr("Tự phát lúc %s", "Plays at %s") else tr("Lúc %s", "At %s")).format(vn.chuongthien.app.Hours.hm(x.t))
        St.DUE -> if (r.auto()) tr("Đến giờ", "It is time") else tr("Đến giờ, bấm để phát", "It is time, tap to play")
        St.LATE -> ((now - KhoaRun.at(r, x)) / 60_000).toInt().let { m -> if (m <= 0) tr("Bấm để phát", "Tap to play") else tr("Đã quá giờ %d phút, app không tự phát trễ", "%d minutes late; the app does not play late by itself").format(m) }
        St.PLAY -> tr("Đang phát", "Playing")
        St.PAUSE -> tr("Đang tạm dừng", "Paused")
        St.LOST -> tr("Mất loa nên đã tạm dừng. Nối lại loa rồi bấm phát.", "Speaker lost, so it paused. Reconnect it, then tap play.")
        St.END -> tr("Đã phát hết các bài", "All tracks have played")
    }
}

@Composable
internal fun MainView(r: Run, k: KhoaHoc?, now: Long, onExit: () -> Unit, onList: () -> Unit, onDay: (Int) -> Unit, onEnd: () -> Unit) {
    val ctx = LocalContext.current
    var drag by remember { mutableStateOf<Float?>(null) }
    var back by remember { mutableStateOf<Long?>(null) }
    var ask by remember { mutableStateOf(false) }
    var end by remember { mutableStateOf(false) }
    LaunchedEffect(back) { if (back != null) { delay(8_000); back = null } }
    LaunchedEffect(r.i) { back = null; drag = null; delay(0) }
    val x = r.cur
    val ended = r.st == St.END || x == null
    val ready = remember(x?.b, r.st, Khoa.tick.collectAsState(UiMain).value) { x == null || KhoaFile.playable(ctx, x.b) }
    val pos = if (r.st == St.PLAY) KhoaRun.player.pos().takeIf { it > 0 } ?: r.pos else r.pos
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.X, tr("Thoát", "Close"), onExit) { FlipBtn(); IconBtn(Ico.ListI, tr("Các bài trong ngày", "Today's tracks"), onList, tint = pal.ink2) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(vn.chuongthien.app.Hours.hm(KhoaRun.minuteAt(now)), color = pal.ink, fontSize = 54.sp, lineHeight = 58.sp, fontWeight = FontWeight.Light)
            Box(Modifier.padding(vertical = 12.dp).size(250.dp), contentAlignment = Alignment.Center) {
                Ring(r, k, if (r.ms > 0 && r.busy) pos.toFloat() / r.ms else 0f)
                if (!ended) {
                    val hot = r.st == St.DUE || r.st == St.LATE || r.st == St.PAUSE || r.st == St.LOST
                    val play = r.st == St.PLAY
                    Box(Modifier.size(126.dp).clip(CircleShape).background(if (hot) pal.primary else if (play) pal.chip else pal.surface)
                        .clickable(role = Role.Button) { if (play) KhoaRun.pause(ctx) else KhoaRun.play(ctx) }
                        .semantics { contentDescription = if (play) tr("Tạm dừng", "Pause") else tr("Phát", "Play") }, contentAlignment = Alignment.Center) {
                        Icon(if (play) Ico.Pause else Ico.Play, null, Modifier.size(54.dp), tint = if (hot) pal.onPrimary else if (play) pal.gold else pal.ink)
                    }
                }
            }
            Text(if (ended) (if (r.days > 1) tr("Hết bài ngày %d", "Day %d is done").format(r.day + 1) else tr("Hết bài hôm nay", "Done for today")) else k?.find(x!!.b)?.title.orEmpty(),
                color = pal.ink, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(statusText(r, now, ready), Modifier.padding(top = 3.dp, bottom = 10.dp), color = if (r.st == St.DUE) pal.gold else pal.ink2, fontSize = 14.5.sp, textAlign = TextAlign.Center)
            if (r.busy) {
                val f = drag ?: if (r.ms > 0) (pos.toFloat() / r.ms).coerceIn(0f, 1f) else 0f
                Slider(f, { drag = it }, Modifier.fillMaxWidth().semantics { contentDescription = tr("Kéo để tới chỗ cần phát", "Drag to a position") }, onValueChangeFinished = {
                    drag?.let { d -> back = pos; KhoaRun.seek(ctx, (d * r.ms).toLong()) }; drag = null
                }, colors = SliderDefaults.colors(thumbColor = pal.gold, activeTrackColor = pal.gold, inactiveTrackColor = pal.surface2))
                val at = (f * r.ms).toLong()
                Row(Modifier.fillMaxWidth()) {
                    Text(clockText(at), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(tr("còn %s", "%s left").format(clockText((r.ms - at).coerceAtLeast(0))), color = pal.ink2, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                when {
                    ended -> if (r.day < r.days - 1) PrimaryButton(tr("Sang ngày %d", "Go to day %d").format(r.day + 2), { onDay(r.day + 1) }, fill = false)
                        else OutlineButton2(tr("Bắt đầu lại", "Start again")) { onDay(r.day) }
                    r.busy -> {
                        val u = back
                        if (u != null) OutlineButton2(tr("Về chỗ cũ", "Back to where it was")) { KhoaRun.seek(ctx, u); back = null }
                        else OutlineButton2(tr("Lùi 10 giây", "Back 10 seconds")) { KhoaRun.seek(ctx, pos - 10_000) }
                        HoldButton(tr("Giữ để dừng", "Hold to stop"), { KhoaRun.stop(ctx) }, Modifier.weight(1f, fill = false), holdMs = 800, bg = pal.surface, fg = pal.ink)
                    }
                    else -> {
                        if (r.st == St.LATE) PrimaryButton(tr("Phát từ đầu", "Play from the start"), { KhoaRun.play(ctx) }, fill = false)
                        else if (r.st == St.WAIT && r.auto()) OutlineButton2(tr("Phát ngay", "Play now")) { KhoaRun.play(ctx) }
                        OutlineButton2(tr("Bỏ qua bài này", "Skip this track")) { KhoaRun.next(ctx) }
                    }
                }
            }
            VolumeRow()
            if (!ended) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (r.mode == Run.DONG) tr("Đang để Tự động", "Set to Automatic") else tr("Đang để Tự bấm", "Set to By hand"), color = pal.ink2, fontSize = 14.sp)
                LinkText(tr("Đổi", "Change")) { ask = true }
            }
            LinkText(tr("Kết thúc khóa", "End the course")) { end = true }
            Spacer(Modifier.height(10.dp))
        }
    }
    if (ask) {
        val auto = r.mode == Run.DONG
        AppSheet(if (auto) tr("Đổi sang Tự bấm?", "Change to By hand?") else tr("Đổi sang Tự động?", "Change to Automatic?"), { ask = false }, footer = {
            OutlineButton(tr("Không đổi", "Keep it"), { ask = false })
            HoldButton(tr("Giữ 1 giây để đổi", "Hold 1 second to change"), { ask = false; if (!auto) awake(ctx); KhoaRun.mode(ctx, if (auto) Run.TAY else Run.DONG) })
        }) {
            Muted((if (r.busy) tr("Bài đang phát không bị ảnh hưởng. ", "The track playing now is not affected. ") else "") +
                if (auto) tr("Từ bài kế tiếp, bạn phải bấm thì mới phát.", "From the next track, it plays only when you tap.") else tr("Từ bài kế tiếp, đến giờ là app tự phát.", "From the next track, the app plays at the time by itself."), Modifier.padding(horizontal = 4.dp), size = 15)
        }
    }
    if (end) EndDialog({ end = false }) { end = false; onEnd() }
}

@Composable
private fun OutlineButton2(text: String, onClick: () -> Unit) =
    Box(Modifier.heightIn(min = 52.dp).clip(CircleShape).background(pal.surface).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        Text(text, color = pal.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
    }

@Composable
private fun VolumeRow() {
    val am = LocalContext.current.getSystemService(AudioManager::class.java)
    val max = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var v by remember { mutableIntStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    fun by(n: Int) { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, n, 0); v = am.getStreamVolume(AudioManager.STREAM_MUSIC) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundKey("−", tr("Nhỏ lại", "Quieter")) { by(AudioManager.ADJUST_LOWER) }
        Text(tr("Âm lượng %d%%", "Volume %d%%").format(v * 100 / max), Modifier.widthIn(min = 138.dp), color = pal.ink2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        RoundKey("+", tr("To lên", "Louder")) { by(AudioManager.ADJUST_RAISE) }
    }
}

/** Vòng các bài trong ngày, dài ngắn theo giờ; bài đang tới lượt tô dần theo phần đã phát. */
@Composable
private fun Ring(r: Run, k: KhoaHoc?, done: Float) {
    val later = pal.line; val past = pal.gold.copy(alpha = .5f); val cur = pal.line2; val live = pal.gold
    Canvas(Modifier.fillMaxSize()) {
        val items = r.items
        if (items.isEmpty()) return@Canvas
        val a = items.first().t
        val z = maxOf(a + 60, items.maxOf { it.t + mins(k, it) })
        val w = 7.dp.toPx()
        val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
        items.forEachIndexed { i, x ->
            val from = -240f + 300f * (x.t - a) / (z - a)
            val len = (300f * mins(k, x) / (z - a) - 4f).coerceAtLeast(1.5f)
            val c = when { i < r.i || r.st == St.END -> past; i == r.i -> cur; else -> later }
            drawArc(c, from, len, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
            if (i == r.i && done > .01f) drawArc(live, from, len * done, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
    }
}

@Composable
internal fun ListView(k: KhoaHoc, day: Int, onDay: (Int) -> Unit, run: Run?, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items = run?.items ?: k.day(day)
    var edit by remember { mutableIntStateOf(-1) }
    var pick by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }
    val loading by KhoaFile.loading.collectAsState(UiMain)
    val ms: (String) -> Long = { k.find(it)?.ms ?: 0 }
    val cur = run?.i ?: -1
    /** Lưu danh sách mới: trước khi chạy thì giữ cho lần sau, đang chạy thì chỉ đổi hôm nay ([at]: chỗ mới của bài đang tới lượt). */
    fun put(l: List<Muc>, at: Int = cur) {
        if (run != null) KhoaRun.edit(ctx, l, at)
        else { Khoa.saveMine(ctx, k, k.use.pad(k.days).with(day, l)); scope.launch(UiMain) { Khoa.push(ctx) } }
    }
    fun need(b: String) { k.find(b)?.takeIf { !KhoaFile.has(ctx, it) }?.let { x -> val c = ctx.applicationContext; vn.chuongthien.app.alarm.Scheduler.scope.launch { KhoaFile.fetch(c, k.copy(mine = emptyList()), listOf(x)) } } }
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onBack) { FlipBtn() }
        if (run == null && k.days > 1) Box(Modifier.padding(horizontal = 20.dp)) { DayBar(day, k.days, { k.day(it).size }, onDay) }
        Text(if (run != null) tr("Đang chạy, sửa ở đây chỉ đổi hôm nay.", "Running: changes here are for today only.") else tr("Sửa ở đây được giữ lại cho lần sau.", "Changes here are kept for next time."),
            Modifier.padding(horizontal = 24.dp, vertical = 6.dp), color = pal.ink2, fontSize = 13.5.sp)
        val bad = items.indices.firstOrNull { i -> i > cur && Lich.overlap(items, i, ms) > 0 }
        if (bad != null) OverlapRow(tr("%s chồng %d phút với bài trước", "%s overlaps the previous one by %d min").format(k.find(items[bad].b)?.title.orEmpty(), Lich.overlap(items, bad, ms))) { put(Lich.fit(items, cur.coerceAtLeast(0), ms)) }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            itemsIndexed(items) { i, x ->
                val past = run != null && (i < cur || run.st == St.END)
                val now = i == cur && !past
                Row(Modifier.fillMaxWidth().clickable { edit = i }.heightIn(min = 60.dp).padding(horizontal = 10.dp, vertical = 6.dp).testTag("bai-$i"), verticalAlignment = Alignment.CenterVertically) {
                    val c = if (now) pal.gold else if (past) pal.ink2 else pal.ink
                    Text(vn.chuongthien.app.Hours.hm(x.t), Modifier.width(62.dp), color = c, fontSize = 17.sp)
                    Column(Modifier.weight(1f)) {
                        Text(k.find(x.b)?.title.orEmpty(), color = c, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        x.m?.let { Text(if (it == Run.TAY) tr("Luôn tự bấm", "Always by hand") else tr("Luôn tự động", "Always automatic"), color = pal.gold, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                    }
                    Text(when { past -> tr("Đã phát", "Played"); now && run?.st == St.PLAY -> tr("Đang phát", "Playing"); loading?.now == x.b -> tr("Đang tải về", "Downloading"); else -> tr("%d phút", "%d min").format(mins(k, x)) }, color = pal.ink2, fontSize = 13.5.sp)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            }
        }
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(tr("Thêm bài", "Add a track"), { pick = true }, Modifier.weight(1f))
            if (run != null && run.st != St.END) OutlineButton(tr("Dời còn lại +5", "Shift the rest +5"), { put(Lich.shift(items, 5, if (run.busy) cur + 1 else cur)) }, Modifier.weight(1f))
            else if (run == null && k.mine != null) OutlineButton(tr("Đặt về mặc định", "Reset to default"), { reset = true }, Modifier.weight(1f))
        }
    }
    if (reset) ResetDialog(k) { reset = false }
    if (pick) TrackSheet(tr("Thêm bài nào?", "Add which track?"), k.bai, { pick = false }) { b ->
        pick = false
        val o = Lich.add(items, b.id, ms)
        put(o.list, if (cur >= o.at && cur < items.size) cur + 1 else cur)
        need(b.id); edit = o.at
    }
    items.getOrNull(edit)?.let { x ->
        val on = run != null && run.busy && edit == cur
        EditSheet(k.bai, items, edit, note = when {
            on -> tr("Bài này đang phát. Đổi giờ không ảnh hưởng tới bài đang phát.", "This track is playing. Changing the time does not affect it.")
            loading?.now == x.b -> tr("Đang tự tải bài về máy", "Downloading the track")
            else -> null
        }, modes = true, canDelete = !on, onPlay = if (run != null && !on) ({ KhoaRun.jump(ctx, edit); edit = -1; onBack() }) else null, onClose = { edit = -1 }) { l, at, order ->
            // Chỗ mới của bài đang tới lượt sau khi xếp lại.
            put(l, if (run == null) -1 else order.indexOf(cur).let { if (it >= 0) it else if (cur >= items.size) l.size else cur })
            if (at >= 0) need(l[at].b)
            edit = at
        }
    }
}

@Composable
internal fun OverlapRow(text: String, onFit: () -> Unit) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(pal.dangerBg).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = pal.danger, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        SmallPill(tr("Dời cho vừa", "Make it fit"), onFit)
    }
}

@Composable
internal fun TrackSheet(title: String, bai: List<Bai>, onDismiss: () -> Unit, onPick: (Bai) -> Unit) = AppSheet(title, onDismiss) {
    if (bai.isEmpty()) Muted(tr("Kho chưa có bài nào.", "No tracks in the store yet."))
    bai.forEach { b -> Line(b.title, tr("%d phút", "%d min").format(Lich.minutes(b.ms))) { onPick(b) } }
}

/**
 * Bảng sửa một dòng trong lịch, dùng chung với màn soạn khóa. [onChange] nhận danh sách mới, chỗ mới của dòng đang sửa (−1: đã bỏ)
 * và thứ tự: phần tử thứ i của danh sách mới vốn là dòng thứ mấy ở danh sách cũ.
 */
@Composable
internal fun EditSheet(bai: List<Bai>, items: List<Muc>, i: Int, note: String?, modes: Boolean, canDelete: Boolean, onPlay: (() -> Unit)?, onClose: () -> Unit, onChange: (List<Muc>, Int, List<Int>) -> Unit) {
    val x = items[i]
    val b = bai.firstOrNull { it.id == x.b }
    val len = Lich.minutes(b?.ms ?: 0)
    var follow by remember { mutableStateOf(false) }
    var swap by remember { mutableStateOf(false) }
    fun move(n: Int) {
        val o = Lich.move(items, i, n, follow)
        val moved = items.mapIndexed { j, y -> if (j == i || follow && j > i) (y.t + n).coerceIn(0, Lich.LAST) else y.t }
        onChange(o.list, o.at, items.indices.sortedBy { moved[it] })
    }
    if (swap) { TrackSheet(tr("Đổi sang bài nào?", "Change to which track?"), bai, { swap = false }) { n -> swap = false; onChange(items.with(i, x.copy(b = n.id)), i, items.indices.toList()) }; return }
    AppSheet(b?.title.orEmpty(), onClose, footer = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canDelete) OutlineButton(tr("Bỏ khỏi lịch", "Remove"), { onChange(items.filterIndexed { j, _ -> j != i }, -1, items.indices.filter { it != i }) }, Modifier.weight(1f), danger = true)
            PrimaryButton(tr("Xong", "Done"), onClose, Modifier.weight(1f))
        }
        if (onPlay != null) OutlineButton(tr("Phát bài này", "Play this track"), onPlay)
    }) {
        Muted(note ?: tr("%d phút, xong lúc %s", "%d min, ends at %s").format(len, vn.chuongthien.app.Hours.hm(x.t + len)), Modifier.padding(horizontal = 4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StepKey("−5", Ico.Prev, tr("Sớm hơn 5 phút", "5 minutes earlier"), 50.dp) { move(-5) }
            StepKey("−1", Ico.Prev, tr("Sớm hơn 1 phút", "1 minute earlier"), 50.dp) { move(-1) }
            Text(vn.chuongthien.app.Hours.hm(x.t), Modifier.weight(1f), color = pal.ink, fontSize = 34.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center)
            StepKey("+1", Ico.Next, tr("Muộn hơn 1 phút", "1 minute later"), 50.dp) { move(1) }
            StepKey("+5", Ico.Next, tr("Muộn hơn 5 phút", "5 minutes later"), 50.dp) { move(5) }
        }
        Row(Modifier.fillMaxWidth().clickable(role = Role.Switch) { follow = !follow }.heightIn(min = 54.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Các bài sau dời theo", "Move the later tracks too"), Modifier.weight(1f), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            AppSwitch(follow, null)
        }
        Line(tr("Đổi sang bài khác", "Change the track")) { swap = true }
        if (modes) {
            Text(tr("Riêng bài này", "This track only"), Modifier.padding(horizontal = 8.dp), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Segmented(listOf(tr("Theo chung", "Same as all"), tr("Tự bấm", "By hand"), tr("Tự động", "Automatic")), (x.m ?: -1) + 1) { m -> onChange(items.with(i, x.copy(m = if (m == 0) null else m - 1)), i, items.indices.toList()) }
        }
    }
}
