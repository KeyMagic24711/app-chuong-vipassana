package vn.chuongthien.app.ui

import android.graphics.Bitmap
import android.net.ConnectivityManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.tr
import vn.chuongthien.app.tuxa.BellLink

/** Nội dung QR của mã ghép; Bell Remote quét được hoặc gõ tay 8 ký tự. */
fun pairQrText(code: String) = "VBPAIR:$code"

/** Mã ghép hiện thành 2 nhóm 4 ký tự cho dễ đọc (mockup R7: "K7Q2 M9XD"). */
fun pairCodeShown(code: String) = if (code.length == 8) code.substring(0, 4) + " " + code.substring(4) else code

private fun qr(text: String, px: Int = 480): ImageBitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, px, px)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.RGB_565)
    for (y in 0 until px) for (x in 0 until px) bmp.setPixel(x, y, if (m[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
    return bmp.asImageBitmap()
}

private fun online(ctx: android.content.Context): Boolean =
    runCatching { ctx.getSystemService(ConnectivityManager::class.java).activeNetwork != null }.getOrDefault(true)

private fun netError(ctx: android.content.Context) =
    if (!online(ctx)) tr("Không có mạng.", "No internet connection.") else tr("Không liên lạc được máy chủ. Thử lại sau.", "Cannot reach the server. Try again later.")

/**
 * Bản 1.4, mockup R7, R7b: Quản trị › Điều khiển từ xa. Công tắc "Cho phép điều khiển từ xa" (mặc định bật, phương án B),
 * tên máy, tạo mã ghép + QR cho máy điều khiển phụ, hộp xác nhận ghép, danh sách máy phụ và Gỡ. Máy chủ không hiện ở đây.
 * Mở màn không gọi mạng khi máy chưa đăng ký; chỉ hỏi Worker liên tục lúc đang hiện mã ghép.
 */
@Composable
fun RemoteControlScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val conf = remember { BellLink.Conf(ctx) }
    var on by remember { mutableStateOf(conf.enabled) }
    var code by remember { mutableStateOf<String?>(null) }
    var expires by remember { mutableLongStateOf(0L) }
    var left by remember { mutableLongStateOf(0L) }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var remotes by remember { mutableStateOf<List<BellLink.Remote>?>(emptyList()) }
    var pending by remember { mutableStateOf<BellLink.Pending?>(null) }
    var removing by remember { mutableStateOf<BellLink.Remote?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    MainEffect(reload, on) {
        remotes = if (on && conf.id.isNotEmpty()) BellLink.remotes(ctx) else emptyList()
        // Có máy phụ xin ghép trước khi mở màn (mã còn hạn): hiện hộp xác nhận.
        if (on && conf.id.isNotEmpty() && pending == null) pending = BellLink.pending(ctx)
    }

    // Đang hiện mã: đếm ngược và hỏi Worker mỗi 3 giây xem có máy phụ nhận mã chưa. Hết hạn thì ẩn mã.
    code?.let { c ->
        LaunchedEffect(c) {
            var n = 0
            while (code == c) {
                left = expires - System.currentTimeMillis()
                if (left <= 0) { code = null; break }
                if (n % 3 == 0 && pending == null) BellLink.pending(ctx)?.let { if (it.code == c) pending = it }
                n++
                delay(1000)
            }
        }
    }

    PageScaffold(tr("Điều khiển từ xa", "Remote control"), onBack) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.surface).padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            SwitchLine(
                tr("Cho phép điều khiển từ xa", "Allow remote control"),
                sub = tr("Tắt thì không máy nào điều khiển được máy này", "When off, no phone can control this device"),
                help = tr(
                    "Bật (mặc định): máy chủ Bell Remote thấy và điều khiển được máy này khi có mạng; máy điều khiển phụ phải ghép bằng mã và được bạn cho phép.\nTắt: không máy nào điều khiển được, lệnh đang chờ bị hủy. Chuông vẫn kêu như thường.",
                    "On (default): the master Bell Remote can see and control this device when it is online; secondary phones must pair with a code and be allowed by you.\nOff: no phone can control it and waiting commands are cancelled. Bells ring as usual."),
                checked = on,
                onChange = { v ->
                    on = v; err = null
                    if (!v) { code = null; pending = null }
                    scope.launch(UiMain) { BellLink.setEnabled(ctx, v); reload++ }
                },
            )
            Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp, top = 8.dp, bottom = 8.dp)) {
                Text(tr("Tên máy", "Device name"), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Muted(conf.name.ifBlank { Cloud.deviceName(ctx) }, size = 12)
            }
        }

        PrimaryButton(tr("Tạo mã ghép", "Create pairing code"), {
            if (!on) { err = tr("Bật \"Cho phép điều khiển từ xa\" trước.", "Turn on \"Allow remote control\" first."); return@PrimaryButton }
            busy = true; err = null
            scope.launch(UiMain) {
                val r = BellLink.newPairCode(ctx)
                busy = false
                if (r == null) err = netError(ctx)
                else { expires = System.currentTimeMillis() + 10 * 60 * 1000L; left = expires - System.currentTimeMillis(); code = r.first; reload++ }
            }
        }, enabled = !busy)
        err?.let { Text(it, color = pal.danger, fontSize = 13.sp) }

        code?.let { c ->
            Text(pairCodeShown(c), Modifier.fillMaxWidth(), color = pal.title, fontSize = 34.sp, fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace, letterSpacing = 3.sp, textAlign = TextAlign.Center)
            val img = remember(c) { runCatching { qr(pairQrText(c)) }.getOrNull() }
            if (img != null) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(img, null, Modifier.size(200.dp).clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.Color.White)
                    .padding(8.dp).semantics { contentDescription = tr("Mã QR để ghép", "Pairing QR code") })
            }
            val s = (left / 1000).coerceAtLeast(0)
            Muted(tr("Dùng một lần, hết hạn sau 10 phút (còn %d:%02d)", "Single use, expires in 10 minutes (%d:%02d left)").format(s / 60, s % 60),
                Modifier.fillMaxWidth(), size = 13)
        }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.surface).padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(tr("Máy điều khiển phụ", "Secondary controllers"), Modifier.padding(start = 4.dp, top = 10.dp, bottom = 6.dp),
                color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            HorizontalDivider(color = pal.line)
            val list = remotes
            when {
                list == null -> Muted(netError(ctx), Modifier.padding(start = 4.dp, top = 10.dp, bottom = 10.dp), size = 13)
                list.isEmpty() -> Muted(tr("Chưa ghép máy nào", "No paired phones"), Modifier.padding(start = 4.dp, top = 10.dp, bottom = 10.dp), size = 13)
                else -> list.forEach { r ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(r.name.ifBlank { "Bell Remote" }, color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            if (r.at > 0) Muted(tr("Ghép %s", "Paired %s").format(java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(r.at))), size = 12)
                        }
                        SmallPill(tr("Gỡ", "Remove"), { removing = r }, bg = pal.dangerBg, fg = pal.danger)
                    }
                    HorizontalDivider(color = pal.line)
                }
            }
        }
    }

    pending?.let { pd ->
        AppDialog(
            tr("Cho phép điều khiển máy này?", "Allow control of this device?"),
            onDismiss = {},
            confirm = tr("Cho phép", "Allow"),
            onConfirm = { pending = null; code = null; scope.launch(UiMain) { if (!BellLink.confirm(ctx, pd.code, true)) err = netError(ctx); reload++ } },
            dismiss = tr("Không", "No"),
            onDismissButton = { pending = null; code = null; scope.launch(UiMain) { BellLink.confirm(ctx, pd.code, false) } },
        ) {
            Muted(tr("\"%s\" muốn điều khiển máy chuông này. Máy đó sẽ sửa được mọi thứ như đang cầm máy.",
                "\"%s\" wants to control this bell device. It will be able to change everything, as if holding this device.")
                .format(pd.remoteName.ifBlank { "Bell Remote" }))
        }
    }
    removing?.let { r ->
        AppDialog(
            tr("Gỡ %s khỏi máy này?", "Remove %s from this device?").format(r.name.ifBlank { "Bell Remote" }),
            onDismiss = { removing = null }, confirm = tr("Gỡ", "Remove"), danger = true,
            onConfirm = { removing = null; scope.launch(UiMain) { if (!BellLink.removeRemote(ctx, r.id)) err = netError(ctx); reload++ } },
        )
    }
}
