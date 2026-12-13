package vn.chuongthien.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.data.Admin
import vn.chuongthien.app.data.Prefs

/**
 * Quản trị (mockup 20), mở bằng cách chạm 7 lần vào dòng Phiên bản, không cần mật khẩu:
 * xem mật khẩu hiện tại, bật tắt Hỏi mật khẩu và Sửa nhanh, đặt mật khẩu mới.
 */
@Composable
fun AdminScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    var ask by remember { mutableStateOf(prefs.askAdminPw) }
    var quick by remember { mutableStateOf(prefs.quickEdit) }
    var show by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    val current = remember(version) { Admin.reveal(ctx) }
    val has = remember(version) { Admin.hasPassword(ctx) }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val kb = KeyboardOptions(keyboardType = KeyboardType.Password)

    Scaffold(containerColor = Tok.bg, topBar = { TopBar("Quản trị", onBack = onBack) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NoteBox {
                Text(
                    "Lối vào ngầm: chạm 7 lần dòng Phiên bản ở cuối Cài đặt. Không hiện câu báo nào khi chạm, không cần mật khẩu.",
                    fontSize = 13.5.sp, color = Tok.ink,
                )
            }

            Sec("Mật khẩu quản trị hiện tại", modifier = Modifier.padding(top = 6.dp))
            InputBox {
                Text(
                    when {
                        !has -> "Chưa có mật khẩu"
                        show && current != null -> current
                        show -> "Mật khẩu mặc định của bản cài"
                        else -> "••••••"
                    },
                    Modifier.weight(1f),
                    fontSize = if (show || !has) 16.sp else 20.sp,
                    letterSpacing = if (show || !has) 0.sp else 3.sp,
                    color = Tok.ink,
                )
                if (has) PBtn(if (show) "Ẩn" else "Hiện", { show = !show }, kind = BK.TONAL, size = 0)
            }
            Mut(
                if (show && has && current == null)
                    "Máy đang dùng mật khẩu mặc định đi kèm bản cài, app chỉ giữ dạng đã mã hóa một chiều nên không hiện được. Đặt mật khẩu mới bên dưới thì lần sau bấm Hiện sẽ xem được."
                else "Bấm Hiện để xem mật khẩu đang dùng, phòng khi quên.",
                size = 12f,
            )

            LRow(
                "Hỏi mật khẩu quản trị",
                "Tắt công tắc này thì sửa hoặc xóa chuông, sửa chương trình Khóa thiền, đổi ngày, dừng khóa, nhập file sao lưu không cần mật khẩu nữa, chỉ cần gõ chữ để xác nhận lần 2.",
                trailing = {
                    MSwitch(ask, {
                        ask = it; prefs.askAdminPw = it
                        if (!it) Admin.lock()
                    })
                },
            )
            LRow(
                "Sửa nhanh khi khóa đang chạy",
                "Bật: thêm, sửa, xóa chuông ở màn Hôm nay không phải xác nhận lần 2 và không hỏi có lưu vào chương trình gốc. Thay đổi chỉ áp dụng cho hôm đó, chương trình gốc giữ nguyên.",
                trailing = { MSwitch(quick, { quick = it; prefs.quickEdit = it }) },
                divider = false,
            )

            Sec("Đặt mật khẩu mới", modifier = Modifier.padding(top = 6.dp))
            MField("Mật khẩu mới") { MText(new1, { new1 = it; msg = null }, password = true, keyboard = kb) }
            MField("Nhập lại mật khẩu mới") { MText(new2, { new2 = it; msg = null }, password = true, keyboard = kb) }
            msg?.let { (t, ok) -> if (ok) OkCard(t) else Text(t, fontSize = 12.5.sp, color = Tok.danger) }
            PBtn(if (busy) "Đang lưu…" else "Lưu mật khẩu mới", {
                when {
                    new1.length < 4 -> msg = "Mật khẩu mới cần ít nhất 4 ký tự." to false
                    new1 != new2 -> msg = "Hai lần nhập mật khẩu mới chưa giống nhau." to false
                    else -> {
                        busy = true
                        val pw = new1
                        scope.launch {
                            withContext(Dispatchers.Default) { Admin.set(ctx, pw) }
                            busy = false
                            new1 = ""; new2 = ""; show = false; version++
                            msg = "Đã lưu mật khẩu mới." to true
                        }
                    }
                }
            }, Modifier.fillMaxWidth(), enabled = !busy && new1.isNotEmpty())

            Sec("Mật khẩu dùng khi", modifier = Modifier.padding(top = 6.dp))
            listOf(
                "Dừng khóa đang chạy hoặc đổi sang khóa khác",
                "Đổi ngày đang ở của khóa đang chạy",
                "Sửa chương trình Khóa thiền",
                "Nhập file sao lưu đè lên dữ liệu hiện có",
            ).forEach { Text("•  $it", fontSize = 14.sp, color = Tok.ink) }
        }
    }
}
