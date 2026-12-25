package vn.chuongthien.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Pin
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr
import java.time.LocalDate
import java.time.LocalTime

fun openDuty(ctx: Context) {
    ctx.startActivity(Intent(ctx, DutyActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Màn trực (bản 1.6): đồng hồ to, chuông kế tiếp, màn hình luôn sáng; giữ nút mới thoát, có thể đòi mã PIN. */
class DutyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Lang.load(this)
        TextSize.load(this)
        ThemeSet.load(this)
        val p = Prefs(this)
        setContent {
            ChuongTheme(p.themeMode) {
                var ask by remember { mutableStateOf(false) }
                // Nút Quay lại không thoát, để chạm nhầm không mất màn trực.
                BackHandler {}
                DutyScreen { if (p.dutyPin && Pin.isSet(this)) ask = true else finish() }
                if (ask) PinSheet(tr("Nhập mã PIN", "Enter the PIN"), tr("Để thoát Màn trực.", "To leave the duty screen."), { ask = false }) { finish() }
            }
        }
    }
}

/** Chuông sẽ kêu tiếp theo cho Màn trực: hết chuông hôm nay thì lấy của ngày mai. */
data class DutyNext(val bells: List<Bell>, val tomorrow: Boolean)

suspend fun dutyNext(ctx: Context, now: Long = System.currentTimeMillis()): DutyNext {
    val p = Prefs(ctx)
    val today = Plan.dateOf(now)
    val dur = Scheduler.durations(ctx)
    val left = Plan.bellsOn(ctx, today).map { it.first }.filter { Scheduler.startOf(today, it, dur).let { t -> t > now && !p.paused(t) } }
    return if (left.isNotEmpty()) DutyNext(left, false) else DutyNext(Plan.bellsOn(ctx, today.plusDays(1)).map { it.first }, true)
}

@Composable
fun DutyScreen(onExit: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var now by remember { mutableStateOf(LocalTime.now()) }
    var next by remember { mutableStateOf(DutyNext(emptyList(), false)) }
    val allBells by remember { AppDb.get(ctx).bells().observeAll() }.collectAsState(emptyList(), UiMain)
    LaunchedEffect(Unit) { while (true) { now = LocalTime.now(); kotlinx.coroutines.delay(1000L - System.currentTimeMillis() % 1000) } }
    MainEffect(now.minute, allBells) { next = dutyNext(ctx) }
    val min = now.hour * 60 + now.minute
    val night = min < 4 * 60 || min >= 19 * 60
    // Cổ điển: ban ngày nền sáng, từ 19 giờ tới 4 giờ nền tối cho đỡ chói phòng thiền. Hiện đại: màu trời theo giờ.
    val bg: Brush
    val main: Color
    val soft: Color
    when {
        pal.modern -> { bg = Sky.at(min).duty(); main = Color.White; soft = Color.White.copy(alpha = 0.86f) }
        night || pal.dark -> { bg = SolidColor(Color(0xFF080B1A)); main = Color(0xFFF1E9D6); soft = Color(0xFFC9C3B4) }
        else -> { bg = SolidColor(pal.bg); main = pal.title; soft = pal.ink2 }
    }
    val num = "tnum"
    @Composable fun clock(size: Float) = Text("%02d:%02d".format(now.hour, now.minute),
        style = TextStyle(fontSize = size.sp, lineHeight = (size * 1.08f).sp, fontWeight = FontWeight.Light, letterSpacing = (-3).sp, fontFamily = Jakarta, fontFeatureSettings = num), color = main, maxLines = 1, softWrap = false)
    @Composable fun list(modifier: Modifier) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val l = next.bells.take(4)
        if (l.isEmpty()) Text(tr("Không còn chuông nào.", "No more bells."), color = soft, fontSize = 17.sp)
        else {
            Text(if (next.tomorrow) tr("Chuông kế tiếp (ngày mai)", "Next bell (tomorrow)") else tr("Chuông kế tiếp", "Next bell"), color = soft, fontSize = 15.sp)
            Text(l[0].hhmm() + "  " + l[0].shownName, color = main, fontSize = 27.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            l.drop(1).forEach { Text(it.hhmm() + "  " + it.shownName, color = soft, fontSize = 17.sp, textAlign = TextAlign.Center) }
        }
    }
    val hold: @Composable () -> Unit = {
        HoldButton(tr("Giữ để thoát", "Hold to leave"), onExit, Modifier.widthIn(max = 320.dp), bg = main.copy(alpha = 0.16f), fg = main)
    }
    val date = Lang.shortDate(LocalDate.now())
    BoxWithConstraints(Modifier.fillMaxSize().background(bg).systemBarsPadding().padding(24.dp)) {
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(0.5f)
        val w = maxWidth.value
        if (maxWidth > maxHeight) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(date, color = soft, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                clock(minOf(w * 0.16f, 170f) / scale)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) { list(Modifier); hold() }
        } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Text(date, Modifier.padding(top = 20.dp), color = soft, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            clock(minOf(w * 0.36f, 210f) / scale)
            list(Modifier.fillMaxWidth())
            hold()
        }
    }
}
