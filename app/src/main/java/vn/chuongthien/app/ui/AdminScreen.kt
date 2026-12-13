package vn.chuongthien.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.PwVault

/** Quản trị (mở bằng cách chạm 7 lần vào dòng Phiên bản): đổi mật khẩu quản trị. */
@Composable
fun AdminScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val has = remember { Admin.hasPassword(ctx) }
    var cur by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var busy by remember { mutableStateOf(false) }

    val prefs = remember { Prefs(ctx) }
    var askPw by remember { mutableStateOf(prefs.askAdminPassword) }
    var quick by remember { mutableStateOf(prefs.quickEdit) }
    var shown by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { TopBar("Quản trị", onBack = onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Đổi mật khẩu quản trị", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            if (has) PwField(cur, { cur = it; msg = null }, "Mật khẩu hiện tại")
            else Text("Máy này chưa có mật khẩu quản trị. Đặt mật khẩu mới dưới đây.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            PwField(new1, { new1 = it; msg = null }, "Mật khẩu mới")
            PwField(new2, { new2 = it; msg = null }, "Nhập lại mật khẩu mới")
            msg?.let { (t, ok) -> Text(t, color = if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error) }
            Button(
                enabled = !busy && new1.isNotEmpty() && (!has || cur.isNotEmpty()),
                onClick = {
                    when {
                        new1.length < 4 -> { msg = "Mật khẩu mới cần ít nhất 4 ký tự" to false; return@Button }
                        new1 != new2 -> { msg = "Hai lần nhập mật khẩu mới không giống nhau" to false; return@Button }
                    }
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) {
                            if (has && !Admin.verify(ctx, cur)) false else { Admin.set(ctx, new1); true }
                        }
                        busy = false
                        if (ok) { cur = ""; new1 = ""; new2 = ""; msg = "Đã lưu mật khẩu mới." to true }
                        else msg = "Mật khẩu hiện tại không đúng" to false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (busy) "Đang lưu…" else "Lưu mật khẩu mới") }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Mật khẩu hiện tại", Modifier.weight(1f))
                TextButton(onClick = { shown = if (shown == null) PwVault.load(ctx) ?: "" else null }) { Text(if (shown == null) "Hiện" else "Ẩn") }
            }
            if (shown != null) Text(
                if (shown!!.isEmpty()) "Chưa lưu được mật khẩu dạng xem lại. Đặt mật khẩu mới ở trên rồi bấm Hiện." else shown!!,
                fontWeight = FontWeight.Medium,
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Hỏi mật khẩu quản trị", Modifier.weight(1f))
                Switch(checked = askPw, onCheckedChange = { askPw = it; prefs.askAdminPassword = it })
            }
            Text(
                if (askPw) "Tắt thì mọi chỗ cần mật khẩu chỉ cần gõ XAC NHAN." else "Đang tắt: gõ XAC NHAN (không dấu) thay mật khẩu.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Sửa nhanh khi khóa đang chạy", Modifier.weight(1f))
                Switch(checked = quick, onCheckedChange = { quick = it; prefs.quickEdit = it })
            }
            Text(
                "Bật thì sửa chuông từ Hôm nay chỉ đổi cho hôm nay, không hỏi lần 2, không ghi vào chương trình gốc.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Mật khẩu dùng khi", fontWeight = FontWeight.Medium)
            listOf(
                "Dừng khóa đang chạy",
                "Đổi ngày đang ở của khóa",
                "Sửa chương trình gốc đã bật Khóa thiền",
                "Nhập file sao lưu",
            ).forEach { Text("• $it") }
            Text(
                "Mới cài app thì dùng mật khẩu mặc định. Quên mật khẩu đã đổi thì phải cài lại app rồi nhập file sao lưu.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
            )
        }
    }
}
