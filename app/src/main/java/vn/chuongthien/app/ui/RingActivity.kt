package vn.chuongthien.app.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr
import androidx.compose.material3.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Prefs
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

/** Màn hình chuông đang kêu: sáng lên cả khi máy khóa, một nút Dừng chuông. */
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val mode = Prefs(this).themeMode
        TextSize.load(this)
        setContent {
            ChuongTheme(mode) {
                val s by RingService.state.collectAsState()
                var seen by remember { mutableStateOf(false) }
                LaunchedEffect(s) {
                    if (s != null) seen = true
                    else if (seen) finish()
                    else {
                        kotlinx.coroutines.delay(4000)
                        if (RingService.state.value == null) finish()
                    }
                }
                RingContent(s) { RingService.stop(this@RingActivity); finish() }
            }
        }
    }
}

/**
 * Màn chuông đang kêu: giờ, tên chuông, số đếm ngược về 0 (không kèm chữ), nút tròn Dừng chuông.
 * Chuông của chương trình Thiền chung có thanh tua kéo được thay cho số đếm ngược.
 */
@Composable
fun RingContent(st: RingService.RingState?, onStop: () -> Unit) {
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var prog by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            tick = System.currentTimeMillis(); prog = RingService.progress()
            kotlinx.coroutines.delay(250)
        }
    }
    // Như mockup: nền trắng chuyển dần sang be, mọi thứ xếp gọn ở giữa, nút Dừng tròn vừa tay; Phát thử dùng đúng màn này.
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(pal.bg, pal.surface2)))) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!st?.plan.isNullOrEmpty()) Muted(st!!.plan, size = 13)
            Spacer(Modifier.height(24.dp))
            DharmaWheel(Modifier.size(64.dp), pal.gold)
            Spacer(Modifier.height(20.dp))
            Text(if (st != null) Scheduler.hhmm(st.at) else "", fontSize = 64.sp, fontWeight = FontWeight.Light, color = pal.title)
            Box(Modifier.padding(vertical = 10.dp).width(48.dp).height(1.5.dp).background(pal.gold))
            Text(st?.title.orEmpty(), fontSize = 22.sp, color = pal.title, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
            if (!st?.track.isNullOrEmpty()) Muted("♪ " + st!!.track, size = 13)
            Spacer(Modifier.height(18.dp))
            val p = prog
            if (st?.groupSit == true && p != null && p.second > 0) {
                var drag by remember { mutableStateOf<Float?>(null) }
                Slider(
                    value = drag ?: p.first.toFloat(), valueRange = 0f..p.second.toFloat(),
                    onValueChange = { drag = it },
                    onValueChangeFinished = { drag?.let { RingService.seekTo(it.toInt()) }; drag = null },
                    colors = SliderDefaults.colors(thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.line2),
                )
                Row(Modifier.fillMaxWidth()) {
                    Muted(Lang.clock((drag?.toLong() ?: p.first.toLong())), Modifier.weight(1f), size = 12)
                    Muted(Lang.clock(p.second.toLong()), size = 12)
                }
            } else if (st != null && st.quick.isEmpty()) {
                val left = when {
                    st.autoOffAt > tick -> st.autoOffAt - tick
                    p != null && p.second > 0 -> (p.second - p.first).toLong()
                    else -> null
                }
                if (left != null) Text(Lang.clock(left + 999), fontSize = 32.sp, color = pal.gold, fontWeight = FontWeight.Medium)
            } else if (st != null) Muted(st.quick, size = 16)
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier.size(136.dp).clip(CircleShape).background(pal.chip).semantics { contentDescription = tr("Dừng chuông", "Stop bell") },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(112.dp).clip(CircleShape).background(pal.primary).clickable(onClick = onStop), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(18.dp).clip(RoundedCornerShape(3.dp)).background(pal.onPrimary))
                }
            }
            Text(tr("DỪNG CHUÔNG", "STOP BELL"), Modifier.padding(top = 14.dp), color = pal.title, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(24.dp))
            if (st != null && st.output.isNotEmpty()) Muted(tr("Đang phát qua ", "Playing through ") + st.output, size = 13)
            // Phát thử: hiện luồng và mức âm lượng thật để tự kiểm tra trên máy.
            if (st != null && st.preview && st.audio.isNotEmpty()) Muted(tr("Âm lượng ", "Volume ") + st.audio, size = 12)
            st?.warning?.let { Text(it, color = pal.danger, textAlign = TextAlign.Center, fontSize = 13.sp) }
        }
    }
}

/** Bánh xe Pháp 8 nan, vẽ bằng nét. */
@Composable
fun DharmaWheel(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2f
        val w = r * 0.07f
        drawCircle(color, radius = r - w, center = c, style = Stroke(w))
        drawCircle(color, radius = r * 0.22f, center = c, style = Stroke(w))
        drawCircle(color, radius = r * 0.08f, center = c)
        for (k in 0 until 8) {
            val a = Math.PI * k / 4
            val cs = kotlin.math.cos(a).toFloat()
            val sn = kotlin.math.sin(a).toFloat()
            drawLine(color, Offset(c.x + cs * r * 0.22f, c.y + sn * r * 0.22f), Offset(c.x + cs * (r - w), c.y + sn * (r - w)), strokeWidth = w * 0.8f)
            drawCircle(color, radius = w * 0.9f, center = Offset(c.x + cs * (r + w * 0.2f), c.y + sn * (r + w * 0.2f)))
        }
    }
}
