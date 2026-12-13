package vn.chuongthien.app.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import vn.chuongthien.app.R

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
                RingContent(s, onStop = { RingService.stop(this@RingActivity); finish() })
            }
        }
    }
}

/** Đồng hồ m:ss, hoặc h:mm:ss khi từ 1 giờ trở lên. */
private fun clockText(ms: Long): String {
    val t = (ms.coerceAtLeast(0) + 999) / 1000
    val h = t / 3600
    val m = (t % 3600) / 60
    val sec = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

/** Màn chuông đang kêu theo mockup 21 (số đếm ngược) và 21a (Thiền chung: thanh chạy kéo được). */
@Composable
private fun RingContent(st: RingService.RingState?, onStop: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { tick = System.currentTimeMillis(); kotlinx.coroutines.delay(250) } }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(0f to Tok.surface2, 0.6f to Tok.bg, 1f to Tok.bg))
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        if (!st?.plan.isNullOrEmpty()) Mut(st!!.plan, size = 13f, align = TextAlign.Center)
        Icon(
            painterResource(R.drawable.ic_wheel), null,
            Modifier.padding(top = 18.dp, bottom = 6.dp).size(96.dp), tint = Tok.gold,
        )
        Text(
            if (st != null) Scheduler.hhmm(st.at) else "",
            fontSize = 78.sp, fontWeight = FontWeight.Light, color = Tok.title, lineHeight = 78.sp,
        )
        Box(Modifier.padding(vertical = 10.dp).size(60.dp, 2.dp).background(Tok.gold))
        Text(st?.title ?: "", fontSize = 24.sp, fontWeight = FontWeight.Medium, color = Tok.title, textAlign = TextAlign.Center)
        if (!st?.track.isNullOrEmpty()) Mut("♪ ${st!!.track}", size = 13f, align = TextAlign.Center)

        if (st != null && st.seekable && st.trackDur > 0 && st.trackStart > 0) {
            // 21a: thanh chạy cho thấy đã phát tới đâu, kéo để tua
            var dragging by remember { mutableStateOf(false) }
            var dragPos by remember { mutableFloatStateOf(0f) }
            val played = (tick - st.trackStart).coerceIn(0, st.trackDur)
            val shown = if (dragging) dragPos.toLong() else played
            Column(Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 30.dp)) {
                Slider(
                    value = shown.toFloat(),
                    onValueChange = { dragging = true; dragPos = it },
                    onValueChangeFinished = {
                        RingService.seek(ctx, dragPos.toLong())
                        dragging = false
                    },
                    valueRange = 0f..st.trackDur.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Tok.primary,
                        activeTrackColor = Tok.primary,
                        inactiveTrackColor = Tok.line,
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Mut(clockText(shown), size = 13f)
                    Mut(clockText(st.trackDur), size = 13f)
                }
            }
        } else {
            // 21: chỉ số đếm ngược từ độ dài chuông về 0, không kèm chữ
            val end = when {
                st == null -> 0L
                st.autoOffAt > 0 -> st.autoOffAt
                st.trackStart > 0 && st.trackDur > 0 -> st.trackStart + st.trackDur
                else -> 0L
            }
            Box(Modifier.padding(top = 20.dp, bottom = 26.dp).heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
                if (end > 0) Text(
                    clockText(end - tick),
                    fontSize = 46.sp, fontWeight = FontWeight.Medium, color = Tok.gold,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }

        Box(
            Modifier.size(144.dp).clip(CircleShape).background(Tok.chip)
                .clickable(onClickLabel = "Dừng chuông", role = Role.Button, onClick = onStop),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(120.dp).clip(CircleShape).background(Tok.primary), contentAlignment = Alignment.Center) {
                Icon(Ic.Stop, null, Modifier.size(34.dp), tint = Tok.onPrimary)
            }
        }
        Text(
            "DỪNG CHUÔNG", Modifier.padding(top = 16.dp, bottom = 30.dp),
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.7.sp, color = Tok.title,
        )
        if (st != null && st.output.isNotEmpty()) Mut("Đang phát qua ${st.output}", size = 13f, align = TextAlign.Center)
        st?.warning?.let { Mut(it, size = 13f, color = Tok.danger, align = TextAlign.Center) }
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
