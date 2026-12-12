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
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Timeline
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
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val st = s
                        var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
                        LaunchedEffect(Unit) { while (true) { tick = System.currentTimeMillis(); kotlinx.coroutines.delay(1000) } }
                        DharmaWheel(Modifier.size(96.dp), MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(12.dp))
                        if (!st?.plan.isNullOrEmpty()) Text(st!!.plan, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Text(
                            if (st != null) Scheduler.hhmm(st.at) else "",
                            fontSize = 64.sp, fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(st?.title ?: "", fontSize = 26.sp, textAlign = TextAlign.Center)
                        if (!st?.track.isNullOrEmpty()) Text("♪ ${st!!.track}", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        if (st != null && st.startedAt > 0) {
                            Text(Timeline.length(tick - st.startedAt), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                            if (st.waitingUntil > tick) Text(
                                "Im lặng chờ phần sau, phát lúc ${Timeline.clock(Plan.msOfDay(st.waitingUntil))}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                            )
                            if (st.autoOffAt > tick) Text(
                                "Tự tắt lúc ${Timeline.clock(Plan.msOfDay(st.autoOffAt))}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        if (st != null) Text("Đang phát qua ${st.output}", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        st?.warning?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(48.dp))
                        Button(
                            onClick = { RingService.stop(this@RingActivity); finish() },
                            modifier = Modifier.fillMaxWidth().height(72.dp),
                        ) { Text("DỪNG CHUÔNG", fontSize = 22.sp) }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Phát hết bài thì tự tắt, màn hình tắt lại",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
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
