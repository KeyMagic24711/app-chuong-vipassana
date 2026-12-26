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

/** Chỗ nối sang trang Soạn khóa, chỉ Bell Remote có: mã khóa và việc làm khi quay lại. */
object KhoaLink { @Volatile var edit: (@Composable (String, () -> Unit) -> Unit)? = null }

/**
 * Bọc ngoài cả app: phần thường ở dưới, màn Khóa ngắn ngày phủ lên trên khi mở được. Đang chạy một buổi thì mở app là vào thẳng màn đó,
 * không hỏi gì, tới khi kết thúc khóa hay sang ngày (bản 1.6b, mục Z).
 */
@Composable
fun KhoaHost(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    remember { KhoaRun.restore(ctx) }
    val run by KhoaRun.state.collectAsState(UiMain)
    var door by remember { mutableStateOf(if (KhoaRun.state.value != null) Khoa.Door.IN else null) }
    var busy by remember { mutableStateOf(false) }
    val hold = remember { { if (!busy) { busy = true; scope.launch(UiMain) { try { door = Khoa.knock(ctx) } finally { busy = false } } }; Unit } }
    MainEffect(Unit) { Khoa.opened(ctx) }
    MainEffect(rememberResumeTick()) { KhoaRun.tick(ctx) }
    MainEffect(run != null) { if (run != null && door == null) door = Khoa.Door.IN }
    Box(Modifier.fillMaxSize()) {
        Box(if (door != null) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalTitleHold provides hold, content = content)
        }
        door?.let { d -> KhoaTheme(run) { KhoaScreen(d) { door = null } } }
        if (BuildConfig.REMOTE) {
            val t by Khoa.tick.collectAsState(UiMain)
            var shut by remember { mutableStateOf(false) }
            val news = remember(t) { Khoa.granted(ctx) }
            if (news && !shut && door == null) {
                val done = { shut = true; Khoa.grantedSeen(ctx) }
                AppSheet(tr("Bạn đã được cho phép", "You have been given access"), done, footer = {
                    PrimaryButton(tr("Mở ngay", "Open now"), { done(); hold() })
                    OutlineButton(tr("Để sau", "Later"), done)
                }) {
                    Muted(tr("Dùng được %s. Lần sau vào Cài đặt › Xem thêm › Khóa ngắn ngày.", "You can use %s. Next time go to Settings › See more › Short courses.").format(remember(t) { Khoa.list(ctx).joinToString { it.name } }), Modifier.padding(horizontal = 6.dp))
                }
            }
        }
    }
}

/** Màu của phần này: bộ Cổ điển nền sáng theo Mẫu 14, còn lại dùng luôn màu của app. */
fun khoaPal(set: Int, dark: Boolean): Pal {
    val p = palette(set, dark)
    if (set == ThemeSet.MODERN) return p
    return if (dark) p else p.copy(
        bg = Color.White, surface = Color(0xFFFAF6EC), surface2 = Color(0xFFEDE5D2), line = Color(0xFFE9E1CE), line2 = Color(0xFFDCCB9F),
        ink = Color(0xFF16203F), ink2 = Color(0xFF565B70), ink3 = Color(0xFF565B70), title = Color(0xFF16203F), primary = Color(0xFF1E2B58), onPrimary = Color.White,
        chip = Color(0xFFF6ECD6), onChip = Color(0xFF84590F), gold = Color(0xFF84590F), danger = Color(0xFFA5231B), dangerBg = Color(0xFFFBE9E3), swOff = Color(0xFFA9A9B2),
    )
}

/** Màu của màn chạy khóa khi để tối: tối hơn hẳn màu thường vì phòng thiền tối, nút và thanh nhạc nổi rõ. [Pal.swOff] là màu nền thanh nhạc. */
fun nightPal(set: Int): Pal {
    val p = khoaPal(set, true)
    return if (set == ThemeSet.MODERN) p.copy(
        bg = Color(0xFF060607), surface = Color(0xFF141418), surface2 = Color(0xFF26262D), line = Color(0xFF62626E), line2 = Color(0xFF62626E),
        ink = Color(0xFFF4F4F6), ink2 = Color(0xFFB9B9C2), ink3 = Color(0xFFB9B9C2), title = Color(0xFFF4F4F6), primary = Color(0xFF8AF0D2), onPrimary = Color(0xFF04211A),
        gold = Color(0xFF8AF0D2), chip = Color(0xFF123B31), onChip = Color(0xFFA6F0DA), swOff = Color(0xFF73737F),
    ) else p.copy(
        bg = Color(0xFF060607), surface = Color(0xFF161616), surface2 = Color(0xFF282828), line = Color(0xFF666666), line2 = Color(0xFF666666),
        ink = Color(0xFFF4F4F4), ink2 = Color(0xFFBBBBBB), ink3 = Color(0xFFBBBBBB), title = Color(0xFFF1EFE8), primary = Color(0xFFF0C661), onPrimary = Color(0xFF0B0F1E),
        gold = Color(0xFFF0C661), chip = Color(0xFF3A3320), onChip = Color(0xFFFFDF94), swOff = Color(0xFF757575),
    )
}

internal val LocalFlip = staticCompositionLocalOf { {} }

/** [run]: buổi đang chạy thì mỗi lần bắt đầu là nền tối, dù app đang để sáng; đổi sang sáng chỉ giữ cho lần chạy đó. */
@Composable
fun KhoaTheme(run: Run? = null, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val outer = pal
    var own by remember { mutableStateOf(Khoa.dark(ctx)) }
    val p = when {
        ThemeSet.current == ThemeSet.SKY -> softNow().let { m -> if (run == null) softPal(m, own ?: outer.dark) else if (run.light) softPal(m, false) else softNight(m) }
        run == null -> khoaPal(ThemeSet.current, own ?: outer.dark)
        run.light -> khoaPal(ThemeSet.current, false).copy(swOff = Color(0xFF7480A8))
        else -> nightPal(ThemeSet.current)
    }
    val view = LocalView.current
    DisposableEffect(p) {
        bars(view.context, view, p)
        onDispose { bars(view.context, view, outer) }
    }
    CompositionLocalProvider(LocalPal provides p, LocalFlip provides { if (run != null) KhoaRun.light(ctx, p.dark) else { own = !p.dark; Khoa.setDark(ctx, !p.dark) } }) {
        Box(Modifier.fillMaxSize().then(if (run != null && p.dark) Modifier.background(p.bg) else Modifier.softScene(p, false)).pointerInput(Unit) {}) { content() }
    }
}

@Suppress("DEPRECATION")
private fun bars(ctx: Context, view: android.view.View, p: Pal) {
    val w = (ctx as? Activity)?.window ?: return
    w.statusBarColor = p.bar.toArgb(); w.navigationBarColor = p.bg.toArgb()
    WindowCompat.getInsetsController(w, view).let { it.isAppearanceLightStatusBars = !p.dark; it.isAppearanceLightNavigationBars = !p.dark }
}

private enum class V { ACT, PASS, NET, TWO, LOAD, LICH, SOAN }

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
    // Đang chạy: sửa giờ các bài hôm nay.
    var fix by remember { mutableStateOf(false) }
    // Hết buổi thì về màn thường, trừ khi vừa bấm sang ngày kế.
    var ran by remember { mutableStateOf(false) }
    val undo = rememberUndoState()
    val k = list.firstOrNull { it.id == id } ?: KhoaRun.kh?.takeIf { it.id == id }

    fun enter(x: KhoaHoc) {
        id = x.id
        day = KhoaRun.suggest(ctx, x)
        val miss = KhoaFile.missing(ctx, x)
        v = if (miss.isNotEmpty() && x.bai.none { KhoaFile.playable(ctx, it.id) }) V.LOAD else V.LICH
    }
    /** Đã vào được: một khóa thì mở luôn, nhiều khóa thì chọn. */
    fun inside() { askWakeOnce(ctx); val l = Khoa.list(ctx); if (l.size == 1) enter(l[0]) else v = V.TWO }

    LaunchedEffect(Unit) {
        if (door == Khoa.Door.IN) inside()
        while (true) { KhoaRun.tick(ctx); now = Khoa.clock(); delay(500) }
    }
    MainEffect(run?.khoa, run?.date) { val r = run; if (r != null) { ran = true; id = r.khoa; day = r.day } else { fix = false; if (ran) onExit() } }
    // Bị thu quyền: đóng lại, trừ khi bài cuối còn đang phát.
    MainEffect(tick, run == null) { if (v !in listOf(V.ACT, V.PASS, V.NET) && Khoa.list(ctx).isEmpty() && KhoaRun.state.value == null) onExit() }
    // Đang chạy thì nút Quay lại của máy chỉ đưa app xuống nền; muốn ra phải Kết thúc khóa trong menu ⋮.
    BackHandler(v != V.SOAN || run != null) { if (run != null) { if (fix) fix = false else ctx.activity()?.moveTaskToBack(true) } else if (v == V.LICH && list.size > 1) v = V.TWO else onExit() }

    Box(Modifier.fillMaxSize()) {
    val r = run
    if (r != null) {
        RunWindow(r)
        if (fix) FixView(r, k, undo) { fix = false }
        else MainView(r, k, now, undo, onFix = { fix = true }, onDay = { ran = false; KhoaRun.leaveDay(ctx); day = it; v = V.LICH }) { KhoaRun.finish(ctx) }
    } else when (v) {
        V.ACT -> ActivateView(onBack = onExit, onOpen = { told = BuildConfig.REMOTE; if (!BuildConfig.REMOTE && !Khoa.hasVao(ctx)) v = V.PASS else inside() }, onGone = onExit)
        V.PASS -> PasswordView(onBack = onExit, onOpen = ::inside)
        V.NET -> Message(tr("Cần nối mạng", "Internet needed"), tr("Bật Wi-Fi hoặc 4G một lát rồi thử lại", "Turn on Wi-Fi or mobile data for a moment, then try again"), onExit) {
            if (k != null) v = V.LOAD
            else scope.launch(UiMain) { when (Khoa.knock(ctx)) { null -> onExit(); Khoa.Door.ACTIVATE -> v = V.ACT; Khoa.Door.PASSWORD -> v = V.PASS; Khoa.Door.IN -> inside(); Khoa.Door.NET -> {} } }
        }
        V.TWO -> TwoView(list, onExit, ::enter)
        V.LOAD -> if (k != null) LoadView(k, onExit) { ok -> v = if (ok) V.LICH else V.NET }
        V.LICH -> if (k != null) LichView(k, day.coerceIn(0, (k.days - 1).coerceAtLeast(0)), { day = it }, undo, { if (list.size > 1) v = V.TWO else onExit() },
            onSoan = if (Khoa.chu(ctx) && KhoaLink.edit != null) ({ v = V.SOAN }) else null) { m -> KhoaRun.start(ctx, k, day, m) }
        V.SOAN -> KhoaLink.edit?.invoke(id) { v = V.LICH; val c = ctx.applicationContext; vn.chuongthien.app.alarm.Scheduler.scope.launch { Khoa.hello(c) } }
    }
    UndoHost(undo, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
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
    if (!remember { Khoa.hasVao(ctx) }) return SetPasswordView(onBack, onOpen)
    Entry(tr("Mật khẩu vào", "Entry password"), tr("Mật khẩu", "Password"),
        tr("Chữ hoa hay chữ thường đều được.", "Upper or lower case does not matter."),
        err, tr("Vào", "Enter"), pw.length >= Khoa.VAO_MIN && !busy, pw, { pw = it.take(60) }, false, onBack, busy, ::go)
}

/** Máy chủ chưa đặt mật khẩu vào thì người dùng tự đặt (Mẫu 53.2). */
@Composable
private fun SetPasswordView(onBack: () -> Unit, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var bad by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    fun go() {
        if (busy || a.trim().length < Khoa.VAO_MIN || b.isBlank()) return
        if (Khoa.norm(a) != Khoa.norm(b)) { bad = true; return }
        busy = true
        scope.launch(UiMain) { Khoa.setVao(ctx, a); busy = false; onOpen() }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onBack, tr("Đặt mật khẩu vào", "Set an entry password"))
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("Đặt mật khẩu để lần sau chỉ mình bạn vào được.", "Set a password so that only you can enter next time."), Modifier.padding(horizontal = 6.dp), color = pal.ink2, fontSize = 14.5.sp, lineHeight = 20.sp)
            KField(tr("Mật khẩu, từ 4 ký tự", "Password, at least 4 characters"), a, { a = it.take(60); bad = false }, secret = !show, enabled = !busy, big = true)
            KField(tr("Nhập lại", "Repeat"), b, { b = it.take(60); bad = false }, secret = !show, wrong = bad, enabled = !busy, big = true, onDone = ::go)
            if (bad) Text(tr("Hai lần nhập chưa giống nhau.", "The two entries do not match."), Modifier.padding(horizontal = 6.dp), color = pal.danger, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(if (show) tr("Ẩn mật khẩu", "Hide password") else tr("Hiện mật khẩu", "Show password"), Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { show = !show }.heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 14.dp),
                color = pal.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            PrimaryButton(tr("Lưu và vào", "Save and enter"), ::go, enabled = a.trim().length >= Khoa.VAO_MIN && b.isNotBlank() && !busy)
            Text(tr("Chữ hoa hay chữ thường đều được. Quên mật khẩu thì nhờ người đã cho phép đặt lại.", "Upper or lower case does not matter. If you forget it, ask the person who gave you access to reset it."),
                Modifier.padding(horizontal = 6.dp), color = pal.ink2, fontSize = 13.5.sp, lineHeight = 19.sp)
        }
    }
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
private fun TwoView(list: List<KhoaHoc>, onExit: () -> Unit, onPick: (KhoaHoc) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onExit, tr("Chọn khóa thiền", "Choose a course"))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WakeNote()
            val shape = RoundedCornerShape(24.dp)
            list.forEach { k ->
                Column(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).clickable(role = Role.Button) { onPick(k) }.heightIn(min = 74.dp).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center) {
                    Text(k.name, color = pal.title, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
                    if (k.days > 1) Muted(tr("%d ngày", "%d days").format(k.days), size = 13)
                }
            }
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
internal fun EndDialog(onDismiss: () -> Unit, onEnd: () -> Unit) =
    AppDialog(tr("Kết thúc khóa?", "End the course?"), onDismiss, confirm = tr("Kết thúc", "End"), danger = true, onConfirm = onEnd, dismiss = tr("Chưa", "Not yet")) {
        Muted(if (BuildConfig.REMOTE) tr("Bài đang phát sẽ dừng.", "The track playing now stops.") else tr("Bài đang phát sẽ dừng. Chuông bình thường của máy kêu lại từ bây giờ.", "The track playing now stops. The phone's normal bells ring again from now."))
    }

@Composable
internal fun LinkText(text: String, onClick: () -> Unit) =
    Box(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 46.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) { Text(text, color = pal.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold) }

@Composable
internal fun ResetDialog(k: KhoaHoc, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    AppDialog(tr("Đặt về lịch mặc định?", "Reset to the default schedule?"), onDone, confirm = tr("Đặt về mặc định", "Reset"), dismiss = tr("Giữ lịch của tôi", "Keep mine"),
        onConfirm = { Khoa.resetMine(ctx, k); val c = ctx.applicationContext; vn.chuongthien.app.alarm.Scheduler.scope.launch { Khoa.push(c); Khoa.hello(c); Khoa.list(c).firstOrNull { it.id == k.id }?.let { KhoaFile.fetch(c, it) } }; onDone() }) {
        Muted(tr("App lấy lịch mặc định mới nhất. Những chỗ bạn đã sửa sẽ mất.", "The app takes the newest default schedule. Your changes will be lost."))
    }
}

/** Tự động thì điện thoại phải được phép thức: chỉ hỏi lúc này, và chỉ khi máy chưa cho. */
internal fun awake(ctx: Context) {
    if (canWake(ctx)) return
    @Suppress("BatteryLife")
    runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

internal fun canWake(ctx: Context): Boolean = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

/** Bell Remote (bản 1.6c, B1): lần đầu vào sau khi được bật thì xin quyền không bị cho ngủ, chỉ tự hỏi một lần. App chuông đã xin từ đầu. */
private fun askWakeOnce(ctx: Context) {
    val s = Khoa.sp(ctx)
    if (!BuildConfig.REMOTE || s.getBoolean("askWake", false)) return
    s.edit().putBoolean("askWake", true).apply()
    awake(ctx)
}

/** Còn chưa cho thì có dòng nhắc, bấm là hỏi lại. */
@Composable
internal fun WakeNote() {
    val ctx = LocalContext.current
    val t = rememberResumeTick()
    if (!BuildConfig.REMOTE || remember(t) { canWake(ctx) }) return
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.chip).clickable(role = Role.Button) { awake(ctx) }.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp).testTag("wake"), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ico.Warn, null, tint = pal.onChip, modifier = Modifier.size(18.dp))
        Text(tr("Điện thoại có thể cho app ngủ giữa buổi, bài sau không tự phát.", "The phone may put the app to sleep, and the next track will not start."), Modifier.weight(1f).padding(horizontal = 10.dp), color = pal.onChip, fontSize = 13.sp, lineHeight = 18.sp)
        Text(tr("Cho phép", "Allow"), color = pal.onChip, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

internal tailrec fun Context.activity(): Activity? = this as? Activity ?: (this as? android.content.ContextWrapper)?.baseContext?.activity()

/** Tải một bài ở luồng nền, không dừng khi đóng bảng đang mở. */
internal fun fetchOne(ctx: Context, b: Bai) { val c = ctx.applicationContext; vn.chuongthien.app.alarm.Scheduler.scope.launch { KhoaFile.fetch(c, b) } }

internal fun mins(k: KhoaHoc?, x: Muc): Int = Lich.minutes(k?.find(x.b)?.ms ?: 0)
internal fun <T> List<List<T>>.pad(n: Int): List<List<T>> = List(maxOf(n, size)) { getOrElse(it) { emptyList() } }
internal fun <T> List<T>.with(i: Int, v: T): List<T> = mapIndexed { j, x -> if (j == i) v else x }

fun clockText(ms: Long): String = (ms / 1000).let { "%d:%02d".format(it / 60, it % 60) }

