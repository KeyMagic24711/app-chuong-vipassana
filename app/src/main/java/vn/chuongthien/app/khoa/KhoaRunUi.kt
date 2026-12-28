package vn.chuongthien.app.khoa

import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.Hours
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/** Nút "Về chỗ cũ" hiện chừng này sau khi kéo, và chỉ khi kéo lệch từ [DRAG_MS] trở lên. */
private const val BACK_MS = 8_000L
private const val DRAG_MS = 5_000L

/** Việc của cả cửa sổ lúc đang chạy: để Tự bấm thì giữ màn hình sáng, phím âm lượng chỉnh tiếng nhạc, rời màn thì trả hướng màn hình như cũ. */
@Composable
internal fun RunWindow(r: Run) {
    val view = LocalView.current
    val act = LocalContext.current.activity()
    val lit = r.mode == Run.TAY && r.st != St.END
    DisposableEffect(lit) { view.keepScreenOn = lit; onDispose { view.keepScreenOn = false } }
    DisposableEffect(act) {
        val was = act?.requestedOrientation; val vol = act?.volumeControlStream
        act?.volumeControlStream = AudioManager.STREAM_MUSIC
        onDispose { was?.let { act.requestedOrientation = it }; vol?.let { act.volumeControlStream = it } }
    }
}

/** Chữ dưới nút lớn ở khung dọc; null khi không cần (đang phát, tạm dừng). */
fun hintText(r: Run, now: Long, ready: Boolean): String? {
    val x = r.cur ?: return null
    if (!ready && r.st != St.PLAY) return tr("Bài chưa tải về, cần nối mạng", "Not downloaded yet, internet needed")
    val at = r.pos.takeIf { it > 0 && it < r.ms - 1000 }?.let { tr("Phát từ %s", "Play from %s").format(clockText(it)) }
    return when (r.st) {
        St.WAIT -> at ?: tr("Chưa đến giờ", "Not time yet")
        St.DUE -> at ?: if (r.called) tr("Cuộc gọi kéo qua giờ, đã sang bài này.\nBấm để phát.", "The call ran past the time, so this track is up.\nTap to play.") else tr("Đến giờ, bấm để phát", "It is time, tap to play")
        St.LATE -> at ?: ((now - KhoaRun.at(r, x)) / 60_000).toInt().let { m -> if (m <= 0) tr("Bấm để phát", "Tap to play") else tr("Đã quá giờ %d phút, bấm để phát", "%d minutes late, tap to play").format(m) }
        St.DONE -> at ?: tr("Phát lại", "Play again")
        St.LOST -> tr("Mất loa nên đang chờ.\nLoa nối lại là tự phát tiếp.", "Speaker lost, so it is waiting.\nIt resumes when the speaker is back.")
        St.CALL -> tr("Đang có cuộc gọi.\nHết cuộc gọi tự phát tiếp.", "You are on a call.\nIt resumes after the call.")
        St.PLAY, St.PAUSE, St.END -> null
    }
}

/** Dòng tình trạng ở khung ngang. */
fun statusText(r: Run, now: Long, ready: Boolean): String {
    val x = r.cur ?: return tr("Hết bài hôm nay", "Done for today")
    return when (r.st) {
        St.PLAY -> tr("Đang phát", "Playing")
        St.PAUSE -> tr("Đang tạm dừng", "Paused")
        St.DONE -> tr("Đã phát xong", "Finished")
        St.WAIT -> if (r.auto && ready) tr("Tự phát lúc %s", "Plays at %s").format(Hours.hm(x.t)) else hintText(r, now, ready).orEmpty()
        else -> hintText(r, now, ready).orEmpty().replace('\n', ' ')
    }
}

private enum class Sheet { LIST, MENU, MODE, END }

/** Màn chạy khóa (Mẫu 36 khung dọc, 35.7 khung ngang). */
@Composable
internal fun MainView(r: Run, k: KhoaHoc?, now: Long, undo: UndoState, onFix: () -> Unit, onDay: (Int) -> Unit, onEnd: () -> Unit) {
    val ctx = LocalContext.current
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var drag by remember { mutableStateOf<Float?>(null) }
    /** Chỗ đang phát trước khi kéo; kéo nhiều lần liền thì vẫn là chỗ trước lần đầu. */
    var origin by remember { mutableStateOf<Long?>(null) }
    var pulls by remember { mutableIntStateOf(0) }
    LaunchedEffect(origin != null, pulls) { if (origin != null) { delay(BACK_MS); origin = null } }
    /** Số đầu thanh: bấm để đổi giữa đã phát và còn lại. */
    var back by rememberSaveable { mutableStateOf(false) }
    val who = "${r.i}/${r.cur?.b}"
    var was by remember { mutableStateOf(who) }
    if (was != who) { was = who; origin = null; drag = null }
    val loading by KhoaFile.loading.collectAsState(UiMain)
    val tick by Khoa.tick.collectAsState(UiMain)
    val x = r.cur
    val b = x?.let { k?.find(it.b) }
    val ready = remember(x?.b, r.st, tick) { x == null || KhoaFile.playable(ctx, x.b) }
    val pos = if (r.st == St.PLAY) KhoaRun.player.pos().takeIf { it > 0 } ?: r.pos else r.pos
    val f = drag ?: if (r.ms > 0) (pos.toFloat() / r.ms).coerceIn(0f, 1f) else 0f
    val at = (f * r.ms).toLong()
    val nx = r.items.getOrNull(if (r.st == St.END) r.items.size else r.nxt)
    val left = nx?.let { KhoaRun.at(r, it) - now }
    fun title(y: Muc) = Hours.hm(y.t) + " " + k?.find(y.b)?.title.orEmpty()

    fun fromStart() { if (pos >= DRAG_MS) { origin = pos; pulls++ }; KhoaRun.playFromStart(ctx) }
    val slider = @Composable {
        Bar(f, { drag = it }) {
            drag?.let { d ->
                val to = (d * r.ms).toLong()
                if (r.st == St.PLAY && (origin != null || kotlin.math.abs(to - pos) >= DRAG_MS)) { if (origin == null) origin = pos; pulls++ }
                KhoaRun.seek(ctx, to)
            }
            drag = null
        }
    }
    val times = @Composable { mid: (@Composable () -> Unit)? ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text(if (back) "-" + clockText((r.ms - at).coerceAtLeast(0)) else clockText(at),
                Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = if (back) tr("Hiện thời gian đã phát", "Show time played") else tr("Hiện thời gian còn lại", "Show time left")) { back = !back }.testTag("so-dau").heightIn(min = 44.dp).widthIn(min = 64.dp).padding(horizontal = 4.dp, vertical = 6.dp),
                color = pal.gold, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Box(Modifier.weight(1f).padding(top = 10.dp), Alignment.TopCenter) { mid?.invoke() }
            Text(clockText(r.ms), Modifier.widthIn(min = 64.dp).padding(horizontal = 4.dp, vertical = 6.dp), color = pal.ink, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.End)
        }
    }
    /** Mỗi lúc nhiều nhất một nút phụ. */
    val extra: (@Composable () -> Unit)? = when {
        x == null -> null
        r.st == St.LOST && ready -> ({ Pill(tr("Phát bằng loa điện thoại", "Use the phone speaker")) { KhoaRun.play(ctx) } })
        r.called && r.idle && r.prevPos > 0 && r.items.getOrNull(r.prev)?.let { KhoaFile.playable(ctx, it.b) } == true ->
            ({ Pill(tr("Phát tiếp bài trước từ %s", "Resume the previous track from %s").format(clockText(r.prevPos))) { KhoaRun.playPrev(ctx) } })
        !ready -> ({ Pill(loading?.takeIf { it.now == x.b }?.let { tr("Đang tải %d%%", "Downloading %d%%").format(it.pct) } ?: tr("Tải về", "Download")) { if (b != null && loading == null) fetchOne(ctx, b) } })
        r.st == St.PLAY && origin != null -> ({ val o = origin ?: 0; Pill(tr("Về chỗ cũ %s", "Back to %s").format(clockText(o)), Ico.Replay, warm = true) { KhoaRun.seek(ctx, o); origin = null } })
        r.st == St.PAUSE && left != null && left <= KhoaRun.SOON_MS -> ({ Pill(tr("Phát luôn bài tiếp theo", "Play the next track now")) { KhoaRun.playNext(ctx) } })
        r.st == St.PAUSE && r.pos > 0 -> ({ Pill(tr("Phát từ đầu", "Play from the start")) { fromStart() } })
        else -> null
    }
    val more = @Composable { IconBtn(Ico.More, tr("Tùy chọn của khóa", "Course options"), { sheet = Sheet.MENU }, tint = pal.ink) }
    val keys = @Composable { big: Dp, gap: Dp ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ten(false) { KhoaRun.seek(ctx, pos - 10_000) }
            Box(Modifier.padding(horizontal = gap)) { Big(r, ready, big) }
            Ten(true) { KhoaRun.seek(ctx, pos + 10_000) }
        }
    }
    val list = @Composable { IconBtn(Ico.Menu, tr("Danh sách bài", "Track list"), { sheet = Sheet.LIST }, tint = pal.ink) }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val wide = maxWidth > maxHeight
        val turn = @Composable {
            IconBtn(Ico.Rotate, if (wide) tr("Khung dọc", "Portrait") else tr("Khung ngang", "Landscape"),
                { ctx.activity()?.requestedOrientation = if (wide) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE }, tint = pal.ink)
        }
        if (wide) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = this.maxHeight).padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 30.dp), Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Hours.hm(KhoaRun.minuteAt(now)), Modifier.testTag("dong-ho"), color = pal.ink, fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.Light, maxLines = 1)
                Column(Modifier.weight(1f).padding(horizontal = 18.dp)) {
                    if (x != null) { val gold = pal.gold; Text(buildAnnotatedString { withStyle(SpanStyle(color = gold)) { append(Hours.hm(x.t)) }; append(" - " + b?.title.orEmpty()) }, color = pal.ink, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold); Muted(b?.file.orEmpty(), size = 13) }
                }
                if (nx != null) Column(Modifier.widthIn(max = 260.dp), horizontalAlignment = Alignment.End) {
                    Muted(tr("Tiếp theo", "Next"), size = 13)
                    Text(title(nx), color = pal.ink, fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                }
                Spacer(Modifier.width(8.dp))
                turn()
                if (x != null) list()
                more()
            }
            if (x == null) Text(done(r), Modifier.fillMaxWidth().padding(24.dp), color = pal.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    slider()
                    times { Text(statusText(r, now, ready), color = pal.ink, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
                }
                Box(Modifier.fillMaxWidth(), Alignment.Center) {
                    Box(Modifier.align(Alignment.CenterStart).widthIn(max = 222.dp)) { extra?.invoke() }
                    keys(84.dp, 36.dp)
                }
            }
        }
        else Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 6.dp), Arrangement.End, Alignment.CenterVertically) {
                turn()
                if (x != null) list()
                more()
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Hours.hm(KhoaRun.minuteAt(now)), Modifier.padding(top = 14.dp).testTag("dong-ho"), color = pal.ink, fontSize = 62.sp, lineHeight = 68.sp, fontWeight = FontWeight.Light, maxLines = 1)
                Spacer(Modifier.height(34.dp))
                if (x == null) {
                    Text(done(r), color = pal.ink, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    if (r.day < r.days - 1) { Spacer(Modifier.height(24.dp)); PrimaryButton(tr("Sang ngày %d", "Go to day %d").format(r.day + 2), { onDay(r.day + 1) }, fill = false) }
                } else {
                    val gold = pal.gold
                    Text(buildAnnotatedString { withStyle(SpanStyle(color = gold)) { append(Hours.hm(x.t)) }; append(" - " + b?.title.orEmpty()) }, color = pal.ink, fontSize = 22.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(b?.file.orEmpty(), Modifier.padding(top = 6.dp), color = pal.ink2, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(26.dp))
                    slider()
                    times(null)
                    Spacer(Modifier.height(18.dp))
                    keys(132.dp, 22.dp)
                    // Chừa sẵn chỗ cho chữ và nút phụ để màn không xô lệch.
                    Box(Modifier.heightIn(min = 34.dp).padding(top = 10.dp), Alignment.Center) { (hintText(r, now, ready) ?: statusText(r, now, ready)).let { Text(it, color = pal.ink, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) } }
                    Box(Modifier.heightIn(min = 66.dp).padding(top = 14.dp), Alignment.Center) { extra?.invoke() }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (nx != null && left != null && left <= KhoaRun.SOON_MS && !r.idle) {
                val shape = RoundedCornerShape(20.dp)
                Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp).fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.line, shape).padding(horizontal = 16.dp, vertical = 16.dp).testTag("sap-den"), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (left > 0) tr("Sắp đến", "Coming up") else tr("Đã đến giờ", "It is time"), color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(title(nx), Modifier.weight(1f).padding(start = 14.dp), color = pal.ink, fontSize = 15.sp, lineHeight = 20.sp)
                }
            }
        }
    }

    when (sheet) {
        Sheet.LIST -> if (x != null) ListSheet(r, k, { sheet = null }) { id ->
            sheet = null
            KhoaRun.swap(ctx, id)?.let { old -> undo.offer(UndoState.Item(tr("Đã đổi sang %s", "Changed to %s").format(k?.find(id)?.title.orEmpty()), undo = { KhoaRun.undo(ctx, old) })) }
        }
        Sheet.MENU -> AppSheet(k?.name ?: tr("Khóa ngắn ngày", "Short courses"), { sheet = null }) {
            val flip = LocalFlip.current
            val skip = x != null && (r.idle || r.stopped)
            val prev = r.items.getOrNull(r.prev)?.takeIf { (r.idle || r.st == St.END) && KhoaFile.playable(ctx, it.b) }
            if (skip || prev != null) SheetGroup {
                if (skip) SheetRow(tr("Bỏ qua bài này", "Skip this track"), {
                    sheet = null
                    KhoaRun.skip(ctx)?.let { old -> undo.offer(UndoState.Item(tr("Đã bỏ qua %s", "Skipped %s").format(b?.title.orEmpty()), undo = { KhoaRun.undo(ctx, old) })) }
                }, Ico.Skip, b?.title)
                if (skip && prev != null) HorizontalDivider(color = pal.line)
                if (prev != null) SheetRow(when { r.prevPos > 0 -> tr("Phát tiếp bài trước", "Resume the previous track"); r.prevPos == 0L -> tr("Phát lại bài trước", "Play the previous track again"); else -> tr("Phát bài trước", "Play the previous track") },
                    { sheet = null; KhoaRun.playPrev(ctx) }, Ico.Replay, k?.find(prev.b)?.title)
            }
            SheetGroup {
                SheetRow(tr("Cách phát", "How it plays"), { sheet = Sheet.MODE }, Ico.Bell, if (r.auto) tr("Đang để Tự động", "Set to Automatic") else tr("Đang để Tự bấm", "Set to By hand"))
                HorizontalDivider(color = pal.line)
                SheetRow(tr("Sửa giờ các bài hôm nay", "Change today's times"), { sheet = null; onFix() }, Ico.Edit)
                HorizontalDivider(color = pal.line)
                SheetRow(if (pal.dark) tr("Đổi sang nền sáng", "Switch to light") else tr("Đổi sang nền tối", "Switch to dark"), { sheet = null; flip() }, Ico.Theme)
            }
            SheetGroup { SheetRow(tr("Kết thúc khóa", "End the course"), { sheet = Sheet.END }, danger = true) }
        }
        Sheet.MODE -> {
            var m by remember { mutableIntStateOf(r.mode) }
            AppSheet(tr("Cách phát", "How it plays"), { sheet = null }, footer = { PrimaryButton(tr("Xong", "Done"), { sheet = null; if (m != r.mode) { if (m == Run.DONG && !BuildConfig.REMOTE) awake(ctx); KhoaRun.mode(ctx, m) } }) }) {
                ModeCards(m) { m = it }
                if (r.st == St.PLAY) Muted(tr("Bài đang phát không bị ảnh hưởng.", "The track playing now is not affected."), Modifier.padding(horizontal = 6.dp), size = 13)
            }
        }
        Sheet.END -> EndDialog({ sheet = null }) { sheet = null; onEnd() }
        null -> {}
    }
}

private fun done(r: Run) = if (r.days > 1) tr("Hết bài ngày %d", "Day %d is done").format(r.day + 1) else tr("Hết bài hôm nay", "Done for today")

/** Nút phát lớn: nền đậm khi bấm là việc nên làm lúc này, chỉ có viền khi chưa đến giờ hay vừa phát xong. */
@Composable
private fun Big(r: Run, ready: Boolean, size: Dp) {
    val ctx = LocalContext.current
    val play = r.st == St.PLAY
    val line = r.st == St.WAIT || r.st == St.DONE || !ready && !play
    val again = r.st == St.DONE && r.pos >= r.ms - 1000
    Box(Modifier.size(size).clip(CircleShape).background(if (line) pal.surface else if (pal.soft) pal.fab else pal.primary).then(if (line) Modifier.border(3.dp, pal.primary, CircleShape) else Modifier)
        .clickable(enabled = ready || play, role = Role.Button) { if (play) KhoaRun.pause(ctx) else KhoaRun.play(ctx) }
        .semantics { contentDescription = if (play) tr("Tạm dừng", "Pause") else if (again) tr("Phát lại", "Play again") else tr("Phát", "Play") }, contentAlignment = Alignment.Center) {
        Icon(if (play) Ico.Pause else if (again) Ico.Replay else Ico.Play, null, Modifier.size(size * .36f), tint = if (line) pal.primary else if (pal.soft) pal.onFab else pal.onPrimary)
    }
}

@Composable
private fun Pill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, warm: Boolean = false, onClick: () -> Unit) =
    Row(Modifier.clip(CircleShape).background(if (warm) pal.chip else pal.surface).border(1.dp, if (warm) pal.chip else pal.line, CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 18.dp).testTag("nut-phu"),
        verticalAlignment = Alignment.CenterVertically) {
        val c = if (warm) pal.onChip else pal.ink
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = c); Spacer(Modifier.width(8.dp)) }
        Text(text, color = c, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }

/** Tua 10 giây: vòng tròn có mũi tên, số 10 ở giữa. */
@Composable
private fun Ten(ahead: Boolean, onClick: () -> Unit) {
    val c = pal.ink
    Box(Modifier.size(64.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = if (ahead) tr("Tới 10 giây", "Forward 10 seconds") else tr("Lùi 10 giây", "Back 10 seconds") }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(48.dp)) {
            val u = size.width / 48f
            val d = { x: Float -> (if (ahead) 48f - x else x) * u }
            val st = Stroke(2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawArc(c, -90f, if (ahead) -290f else 290f, false, Offset(6 * u, 8 * u), Size(36 * u, 36 * u), style = st)
            drawPath(Path().apply { moveTo(d(29f), 2.5f * u); lineTo(d(23f), 8 * u); lineTo(d(29f), 13.5f * u) }, c, style = st)
        }
        Text("10", Modifier.padding(top = 4.dp), color = c, fontSize = with(LocalDensity.current) { 15.dp.toSp() }, lineHeight = with(LocalDensity.current) { 18.dp.toSp() }, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Thanh nhạc: nút tròn to, phần đã qua và phần còn lại đều nổi trên nền tối. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Bar(f: Float, onDrag: (Float) -> Unit, onDone: () -> Unit) {
    val on = pal.gold; val off = pal.swOff; val bg = pal.bg
    Slider(value = f, onValueChange = onDrag, modifier = Modifier.fillMaxWidth().semantics { contentDescription = tr("Kéo để tới chỗ cần phát", "Drag to a position") }, onValueChangeFinished = onDone,
        thumb = { Box(Modifier.size(34.dp).clip(CircleShape).background(bg).padding(3.dp).clip(CircleShape).background(on)) },
        track = { s ->
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                val c = CornerRadius(size.height / 2)
                drawRoundRect(off, cornerRadius = c)
                drawRoundRect(on, size = Size(size.width * s.value, size.height), cornerRadius = c)
            }
        })
}

/** Danh sách bài hôm nay: chọn rồi bấm nút dưới mới đổi, để chạm nhầm không ngắt bài đang phát. Khung ngang xếp hai cột. */
@Composable
private fun ListSheet(r: Run, k: KhoaHoc?, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    val loading by KhoaFile.loading.collectAsState(UiMain)
    val tick by Khoa.tick.collectAsState(UiMain)
    var sel by remember { mutableIntStateOf(-1) }
    val b = r.items.getOrNull(sel)?.let { k?.find(it.b) }
    val ok = remember(b, tick) { b != null && KhoaFile.playable(ctx, b.id) }
    AppSheet(tr("Danh sách bài", "Track list"), onDismiss, footer = {
        if (b != null && !ok) PrimaryButton(loading?.takeIf { it.now == b.id }?.let { tr("Đang tải %d%%", "Downloading %d%%").format(it.pct) } ?: tr("Tải về", "Download"), { fetchOne(ctx, b) }, enabled = loading == null)
        else PrimaryButton(if (r.st == St.PLAY) tr("Phát bài này thay bài đang phát", "Play this instead of the current track") else tr("Thay bằng bài này", "Use this track instead"), { b?.let { onPick(it.id) } }, enabled = b != null && sel != r.i)
    }) {
        @Composable fun part(from: Int, to: Int) = SheetGroup {
            for (i in from until to) {
                val x = r.items[i]; val y = k?.find(x.b)
                if (i > from) HorizontalDivider(color = pal.line)
                BaiRow(y?.title.orEmpty(), clockText(y?.ms ?: 0), Hours.hm(x.t), i == sel, now = i == r.i) { sel = i }
            }
        }
        BoxWithConstraints { val n = r.items.size
            if (maxWidth > 560.dp && n > 3) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Box(Modifier.weight(1f)) { part(0, (n + 1) / 2) }; Box(Modifier.weight(1f)) { part((n + 1) / 2, n) } }
            else part(0, n)
        }
    }
}
