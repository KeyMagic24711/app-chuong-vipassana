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
                        Text(
                            if (st != null) Scheduler.hhmm(st.at) else "",
                            fontSize = 64.sp, fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(st?.title ?: "", fontSize = 26.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        if (st != null) Text("Đang phát qua ${st.output}", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        st?.warning?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(48.dp))
                        Button(
                            onClick = { RingService.stop(this@RingActivity); finish() },
                            modifier = Modifier.fillMaxWidth().height(72.dp),
                        ) { Text("Dừng chuông", fontSize = 22.sp) }
                    }
                }
            }
        }
    }
}
