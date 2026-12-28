package vn.chuongthien.app.khoa

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.*

/**
 * Các quyền Bell Remote cần để âm thanh khóa ngắn ngày không bị điện thoại ngắt giữa buổi (bản 2.0, Mẫu 119.4).
 * App chuông có sẵn màn Kiểm tra độ tin cậy nên không dùng trang này.
 */
object KhoaQuyen {
    /** [why]: quyền để làm gì. [risk]: thiếu thì sao, hiện khi bấm Bắt đầu. [manual]: app không tự đọc được, người dùng bấm Đã bật xong. */
    data class Item(val kind: Checks.Kind, val title: String, val why: String, val risk: String, val ok: Boolean, val button: String, val manual: Boolean = false)

    /** Test đổi được hãng máy. */
    @Volatile internal var brand: () -> Checks.Brand = Checks::brand

    fun all(ctx: Context): List<Item> {
        if (!BuildConfig.REMOTE) return emptyList()
        val allow = tr("Cho phép", "Allow")
        return buildList {
            add(Item(Checks.Kind.BATTERY, tr("Cho chạy khi tắt màn hình", "Keep running with the screen off"),
                tr("Tắt phần tiết kiệm pin cho app này. Nếu không, điện thoại có thể tắt âm thanh giữa bài sau khi khóa màn hình.", "Turns off battery saving for this app. Otherwise the phone may stop the audio mid-track after the screen locks."),
                tr("Điện thoại chưa cho app chạy khi tắt màn hình.", "The phone does not let the app run with the screen off."), canWake(ctx), allow))
            add(Item(Checks.Kind.NOTIF, tr("Hiện thông báo", "Show notifications"),
                tr("Để có dòng Đang phát và nút Tạm dừng ngoài màn hình khóa, và thấy ngay khi âm thanh đang nghỉ vì cuộc gọi hay mất loa.", "Shows Playing and a Pause button on the lock screen, and tells you when the audio is waiting for a call or a speaker."),
                tr("Chưa bật thông báo nên không thấy nút Tạm dừng ngoài màn hình khóa.", "Notifications are off, so there is no Pause button on the lock screen."), Checks.notificationsOk(ctx), allow))
            if (Build.VERSION.SDK_INT in 31..32) add(Item(Checks.Kind.EXACT, tr("Hẹn giờ chính xác", "Exact timing"),
                tr("Để bài tự phát đúng phút đã hẹn, cả khi màn hình đang tắt.", "Lets each track start on the exact minute, even with the screen off."),
                tr("Chưa cho hẹn giờ chính xác nên bài có thể tự phát trễ.", "Exact timing is off, so tracks may start late."), Checks.exactOk(ctx), allow))
            auto()?.let { (name, how) ->
                add(Item(Checks.Kind.AUTOSTART, name, how, tr("Máy có thể dọn app chạy nền, bài sau không tự phát.", "The phone may close the app in the background, so the next track may not start."),
                    Khoa.sp(ctx).getBoolean("tuChay", false), tr("Mở cài đặt", "Open settings"), manual = true))
            }
        }
    }

    private fun auto(): Pair<String, String>? = when (brand()) {
        Checks.Brand.XIAOMI -> tr("Tự khởi chạy (Xiaomi)", "Autostart (Xiaomi)") to tr("Máy Xiaomi hay dọn app chạy nền. Bật Tự khởi chạy cho Bell Remote để bài sau vẫn tự phát.", "Xiaomi phones close background apps. Turn on Autostart for Bell Remote so the next track still starts.")
        Checks.Brand.OPPO -> tr("Tự khởi chạy và chạy nền (Oppo, OnePlus)", "Autostart and background activity (Oppo, OnePlus)") to tr("Máy hãng này hay dọn app chạy nền. Bật Tự khởi chạy và Cho phép hoạt động trong nền để bài sau vẫn tự phát.", "These phones close background apps. Turn on Auto launch and Allow background activity so the next track still starts.")
        Checks.Brand.VIVO -> tr("Tự khởi chạy (Vivo)", "Autostart (Vivo)") to tr("Máy Vivo hay dọn app chạy nền. Bật Tự khởi chạy cho Bell Remote để bài sau vẫn tự phát.", "Vivo phones close background apps. Turn on Autostart for Bell Remote so the next track still starts.")
        Checks.Brand.HUAWEI -> tr("Quản lý thủ công (Huawei)", "Manage manually (Huawei)") to tr("Chọn Bell Remote, chuyển sang Quản lý thủ công và bật cả ba mục để máy không dọn app.", "Find Bell Remote, choose Manage manually and turn on all three options so the phone keeps the app running.")
        Checks.Brand.SAMSUNG -> tr("Không cho app ngủ (Samsung)", "Keep the app awake (Samsung)") to tr("Trong Pin, mục Giới hạn sử dụng nền, bỏ Bell Remote khỏi Ứng dụng ngủ và Ứng dụng ngủ sâu.", "In Battery, Background usage limits, remove Bell Remote from Sleeping apps and Deep sleeping apps.")
        Checks.Brand.OTHER -> null
    }

    fun lack(ctx: Context): List<Item> = all(ctx).filter { !it.ok }

    fun done(ctx: Context) { Khoa.sp(ctx).edit().putBoolean("tuChay", true).commit() }

    /** Lần đầu vào khóa mà còn thiếu quyền. Đã qua trang này rồi thì chỉ nhắc ở dải trên đầu và lúc bấm Bắt đầu. */
    fun firstTime(ctx: Context): Boolean = lack(ctx).isNotEmpty() && !Khoa.sp(ctx).getBoolean("quyenXem", false)
    fun seen(ctx: Context) { Khoa.sp(ctx).edit().putBoolean("quyenXem", true).commit() }
}

@Composable
internal fun QuyenView(onBack: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val resume = rememberResumeTick()
    var tick by remember { mutableIntStateOf(0) }
    /** Các mục đã mở trang cài đặt của máy: nút đổi thành Đã bật xong. */
    var opened by remember { mutableStateOf(setOf<Checks.Kind>()) }
    val l = remember(resume, tick) { KhoaQuyen.all(ctx) }
    val left = l.count { !it.ok }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        // Đã từ chối hai lần thì Android không hiện hộp hỏi nữa: mở trang thông báo của app.
        if (!ok && ctx.activity()?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false) Checks.open(ctx, Checks.Kind.NOTIF)
        tick++
    }
    fun go(i: KhoaQuyen.Item) = when {
        i.manual && i.kind in opened -> { KhoaQuyen.done(ctx); tick++ }
        i.kind == Checks.Kind.BATTERY -> { awake(ctx); tick++ }
        i.kind == Checks.Kind.NOTIF && Build.VERSION.SDK_INT >= 33 -> notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        else -> { Checks.open(ctx, i.kind); opened = opened + i.kind; tick++ }
    }
    Column(Modifier.fillMaxSize()) {
        KTop(Ico.Back, tr("Quay lại", "Back"), onBack, tr("Để âm thanh không bị ngắt", "Keep the audio playing"))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Muted(tr("Bật đủ %d mục dưới đây, chỉ làm một lần. App không đọc tin nhắn, cuộc gọi hay danh bạ.", "Turn on these %d items, just once. The app does not read messages, calls or contacts.").format(l.size), Modifier.padding(horizontal = 6.dp))
            l.forEach { i ->
                val shape = RoundedCornerShape(20.dp)
                Column(Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, if (i.ok) pal.gold else pal.edge, shape).padding(16.dp).testTag("quyen-" + i.kind.name)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(i.title, Modifier.weight(1f), color = pal.title, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                        if (i.ok) Icon(Ico.Check, tr("Đã bật", "On"), Modifier.size(20.dp), tint = pal.gold)
                    }
                    Muted(i.why, Modifier.padding(top = 4.dp), size = 14)
                    if (!i.ok) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val again = i.manual && i.kind in opened
                        PrimaryButton(if (again) tr("Đã bật xong", "I turned it on") else i.button, { go(i) }, fill = false)
                        if (again) LinkText(tr("Mở lại cài đặt", "Open settings again")) { Checks.open(ctx, i.kind) }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            PrimaryButton(if (left == 0) tr("Vào khóa", "Continue") else tr("Còn %d mục chưa bật", if (left == 1) "%d item still off" else "%d items still off").format(left), onNext, enabled = left == 0)
            if (left > 0) Text(tr("Vẫn vào, chấp nhận có thể bị ngắt", "Continue anyway, the audio may stop"),
                Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onNext).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 14.dp), color = pal.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}
