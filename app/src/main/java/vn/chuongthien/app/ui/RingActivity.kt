package vn.chuongthien.app.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr
import androidx.compose.material3.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
                val s by RingService.state.collectAsState(UiMain)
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

/**
 * Màn chuông đang kêu (mẫu anh Việt duyệt 14/12/2026, ít chữ): bánh xe Dhamma trong hai vòng tròn, giờ chuông thật to ở giữa,
 * tên nhạc chuông nhỏ, dòng thời gian (chuông thường: sóng âm chạy dần; Thiền chung: thanh tua kéo được như cũ),
 * thời gian còn lại to màu vàng (không kèm chữ), nút Dừng tròn có chữ DỪNG bên trong, dưới cùng một dòng "Đang phát qua …".
 */
@Composable
fun RingContent(st: RingService.RingState?, onStop: () -> Unit, progress: () -> Pair<Int, Int>? = RingService::progress) {
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var prog by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            tick = System.currentTimeMillis(); prog = progress()
            kotlinx.coroutines.delay(250)
        }
    }
    // Màn nhỏ hoặc chữ rất lớn thì cuộn được; nút Dừng và dòng "Đang phát qua" luôn ở cuối.
    BoxWithConstraints(Modifier.fillMaxSize().background(pal.card).systemBarsPadding()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(start = 32.dp, end = 32.dp, top = 48.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.size(148.dp).clip(CircleShape).border(1.dp, pal.line2, CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(116.dp).clip(CircleShape).background(pal.surface2), contentAlignment = Alignment.Center) {
                    DharmaWheel(Modifier.size(76.dp), pal.gold)
                }
            }

            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (st != null) Scheduler.hhmm(st.at) else "",
                    style = androidx.compose.ui.text.TextStyle(fontSize = 104.sp, lineHeight = 108.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp, fontFeatureSettings = "tnum"),
                    color = pal.title,
                )
                if (!st?.track.isNullOrEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("♪ " + st!!.track, Modifier.fillMaxWidth(), color = pal.ink2, fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(18.dp))
                val p = prog
                if (st?.groupSit == true && p != null && p.second > 0) {
                    // Thiền chung: thanh tua kéo được (kiểu cũ); dưới thanh: đang phát tới đâu (trái) và tổng thời gian bài (phải), không có bộ đếm giữa.
                    var drag by remember { mutableStateOf<Float?>(null) }
                    // Vừa buông tay: giữ chỗ vừa kéo tới khi nhạc thật sự phát tới đó (tối đa 3 giây), không nhảy về chỗ cũ
                    // rồi mới tới chỗ mới (anh báo 16/12).
                    var pending by remember { mutableStateOf<Pair<Float, Long>?>(null) }
                    MainEffect(p.first, tick) {
                        pending?.let { (v, t) -> if (kotlin.math.abs(p.first - v) < 1500f || tick - t > 3000) pending = null }
                    }
                    val shownPos = drag ?: pending?.first ?: p.first.toFloat()
                    Slider(
                        value = shownPos, valueRange = 0f..p.second.toFloat(),
                        onValueChange = { drag = it },
                        onValueChangeFinished = {
                            drag?.let { RingService.seekTo(it.toInt()); pending = it to System.currentTimeMillis(); prog = progress() }
                            drag = null
                        },
                        colors = SliderDefaults.colors(thumbColor = pal.primary, activeTrackColor = pal.primary, inactiveTrackColor = pal.line2),
                        modifier = Modifier.widthIn(max = 280.dp),
                    )
                    Row(Modifier.widthIn(max = 280.dp).fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(Lang.clock(shownPos.toLong()), fontSize = 14.sp, color = pal.ink2)
                        Text(Lang.clock(p.second.toLong()), fontSize = 14.sp, color = pal.ink2)
                    }
                } else if (st != null && st.quick.isEmpty()) {
                    // Chuông kết hợp: progress() tính cả bộ gồm khoảng lặng (bản 1.2), nên còn lại = tổng trừ chỗ đang phát.
                    val left = when {
                        p != null && p.second > 0 -> (p.second - p.first).toLong()
                        st.autoOffAt > tick -> st.autoOffAt - tick
                        else -> null
                    }
                    val played = when {
                        p != null && p.second > 0 -> p.first.toFloat() / p.second
                        st.autoOffAt > st.at && st.autoOffAt > tick -> ((tick - st.at).toFloat() / (st.autoOffAt - st.at))
                        else -> 0f
                    }.coerceIn(0f, 1f)
                    Wave(played, pal.gold, pal.line2, Modifier.width(240.dp).height(32.dp))
                    if (left != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(Lang.clock(left + 999), fontSize = 34.sp, color = pal.gold, letterSpacing = 1.sp)
                    }
                } else if (st != null) Muted(st.quick, size = 16)
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // Nút Dừng: tròn, viền be, ô vuông và chữ DỪNG nằm bên trong.
                Column(
                    Modifier.size(128.dp).clip(CircleShape).background(pal.tab).padding(8.dp).clip(CircleShape).background(pal.primary)
                        .clickable(role = Role.Button, onClick = onStop),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(pal.onPrimary))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("DỪNG", "STOP"), color = pal.onPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = 3.sp)
                }
                Spacer(Modifier.height(24.dp))
                if (st != null && st.output.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ico.Spk, null, Modifier.size(14.dp), tint = pal.ink2)
                    Spacer(Modifier.width(6.dp))
                    Muted(tr("Đang phát qua ", "Playing through ") + st.output, size = 12)
                }
                // Phát thử: hiện luồng và mức âm lượng thật để tự kiểm tra trên máy.
                if (st != null && st.preview && st.audio.isNotEmpty()) Muted(tr("Âm lượng ", "Volume ") + st.audio, size = 12)
                st?.warning?.let { Text(it, color = pal.danger, textAlign = TextAlign.Center, fontSize = 13.sp) }
            }
        }
    }
}

/** Dòng thời gian dạng sóng âm: phần đã phát màu vàng, phần còn lại màu nhạt. */
@Composable
private fun Wave(played: Float, on: Color, off: Color, modifier: Modifier) {
    Canvas(modifier) {
        val n = 40
        val step = size.width / n
        val bar = step * 0.5f
        for (i in 0 until n) {
            val h = size.height * (0.2f + 0.8f * kotlin.math.abs(kotlin.math.sin(i * 0.55f)) * (0.6f + 0.4f * kotlin.math.abs(kotlin.math.cos(i * 1.7f))))
            val x = i * step + (step - bar) / 2
            drawRoundRect(
                if ((i + 0.5f) / n <= played) on else off,
                topLeft = Offset(x, (size.height - h) / 2), size = androidx.compose.ui.geometry.Size(bar, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bar / 2, bar / 2),
            )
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
