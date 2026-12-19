package vn.chuongthien.app.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.ChuongTheme
import vn.chuongthien.app.ui.LocalPal

/**
 * Bản 1.4, Bước 4: màn mở đầu của Bell Remote (khung). Danh sách máy, máy chủ, ghép máy làm ở Bước 7
 * theo mockup R1–R6 (`ban-giao/mockup-v1.4/`).
 */
class RemoteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ChuongTheme { RemoteHome() } }
    }
}

@Composable
fun RemoteHome() {
    val p = LocalPal.current
    Column(Modifier.fillMaxSize().background(p.bg).padding(20.dp)) {
        Text("Bell Remote", color = p.title, fontSize = 24.sp)
        Text(tr("Chưa có máy nào.", "No devices yet."), color = p.ink2, modifier = Modifier.padding(top = 12.dp))
        Text(tr("Phiên bản ", "Version ") + BuildConfig.VERSION_NAME, color = p.ink3, modifier = Modifier.padding(top = 24.dp))
    }
}
