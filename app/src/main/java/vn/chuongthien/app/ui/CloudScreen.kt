package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.Cloud
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val cloudFmt get() = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

/**
 * Tải ngay các bài nhạc còn thiếu file (bài kho hoặc nhạc tự thêm trên cloud) bằng việc tải nền của Android: app bị tắt vẫn
 * tải tiếp (rà soát 17/12/2026, mục 3). Gọi khi đang Wi-Fi, hoặc khi người dùng đã đồng ý tải bằng dữ liệu di động.
 */
fun startMissing(ctx: Context) = vn.chuongthien.app.data.MissingSounds.startNow(ctx)

/**
 * Quản trị › Lấy bản sao lưu từ cloud về (bản 1.3, Q5 và Q11, mockup M4d): danh sách tối đa 7 bản, mới nhất trên cùng.
 * Cài một bản: app tự sao lưu máy trước, giữ cài đặt riêng của máy; nhạc chưa có thì đang Wi-Fi tự tải, dữ liệu di động thì hỏi.
 */
@Composable
fun CloudScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Cloud.Version>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    MainEffect(reload) {
        error = null
        list = try {
            Cloud.list()
        } catch (e: Exception) {
            error = (e as? Cloud.Failure)?.message ?: tr("Không tải được danh sách. Kiểm tra mạng rồi bấm Thử lại.", "Could not load the list. Check the connection, then tap Try again.")
            null
        }
    }
    var ask by remember { mutableStateOf<Cloud.Version?>(null) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var missing by remember { mutableStateOf<List<Ringtone>>(emptyList()) }
    var askMetered by remember { mutableStateOf(false) }
    val active by Library.active.collectAsState(UiMain)

    PageScaffold(tr("Bản sao lưu trên cloud", "Cloud backups"), onBack) {
        InfoCard(tr("Cài một bản sẽ thay chương trình, chuông, lịch khóa thiền, nhạc tự thêm, Chế độ mặc định và việc cần mật khẩu. Giữ nguyên cài đặt riêng của máy (ngôn ngữ, cỡ chữ, sáng/tối, loa và kênh phát, âm lượng) và mật khẩu quản trị. Máy tự lưu một bản trước khi cài.",
            "Installing a copy replaces programs, bells, course schedules, added sounds, the default mode and the actions that need a password. This phone's own settings (language, text size, light/dark, speaker and channel, volume) and the admin password stay. The phone saves a copy before installing."), icon = Ico.Info)
        error?.let { InfoCard(it, icon = Ico.Warn, button = tr("Thử lại", "Try again"), onClick = { reload++ }) }
        val l = list
        if (l == null && error == null) Muted(tr("Đang tải danh sách…", "Loading the list…"))
        if (l != null && l.isEmpty()) Muted(tr("Cloud chưa có bản nào. Vào Quản trị › Tải bản sao lưu lên cloud ở máy đã soạn chương trình.", "No copies in the cloud yet. Use Admin › Upload a backup to the cloud on the phone with the programs."))
        if (!l.isNullOrEmpty()) SettingGroup(null) {
            l.forEach { v ->
                SettingRow(Ico.Save, cloudFmt.format(Date(v.at)) + v.device.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                    sub = tr("%d chương trình · %d chuông · %d bài tự thêm · %s", "%d programs · %d bells · %d added sounds · %s")
                        .format(v.programs, v.bells, v.own, Library.size(v.size)),
                    trailing = { SmallPill(tr("Cài", "Install"), { if (!busy) ask = v }, bg = pal.chip, fg = pal.accent) })
            }
        }
        if (busy) {
            Muted(tr("Đang tải và cài…", "Downloading and installing…"))
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = pal.gold, trackColor = pal.line)
        }
        msg?.let { Text(it, color = pal.ok, fontSize = 14.sp) }
        val waiting = missing.filter { r -> !Library.downloaded(ctx, r) }
        if (waiting.isNotEmpty()) {
            val running = waiting.count { r -> r.remoteKey?.let { k -> active[k]?.error == null && k in active } == true }
            if (running > 0) Muted(tr("Đang tải %d bài nhạc…", "Downloading %d sounds…").format(running))
            else InfoCard(tr("Còn %d bài nhạc chưa tải về máy. Nếu đến giờ mà bài chưa tải xong, app phát \"1 tiếng chuông\" thay thế.",
                "%d sounds are not on this phone yet. If a sound is missing at bell time, the app plays \"1 bell strike\" instead.").format(waiting.size),
                icon = Ico.Music, button = tr("Tải ngay", "Download now"),
                onClick = { if (Library.metered(ctx)) askMetered = true else startMissing(ctx) })
        }
    }

    ask?.let { v ->
        AppDialog(tr("Cài bản %s?", "Install the copy of %s?").format(cloudFmt.format(Date(v.at))), { ask = null }, confirm = tr("Cài bản này", "Install"), onConfirm = {
            ask = null
            busy = true
            msg = null
            scope.launch(UiMain) {
                try {
                    val r = withContext(NonCancellable) {
                        val res = Cloud.install(ctx, v)
                        Scheduler.reschedule(ctx, Scheduler.Mode.EDITED)
                        res
                    }
                    missing = r.missing
                    msg = tr("Đã cài bản %s.", "Installed the copy of %s.").format(cloudFmt.format(Date(v.at)))  + tr(" Bản dữ liệu cũ đã giữ ở Quản trị › Các bản tự sao lưu trên máy này.", " The old data is kept in Admin › Auto backups on this phone.")
                    // Còn bài thiếu: hẹn tự tải khi có Wi-Fi (đang Wi-Fi thì tải luôn); đang dữ liệu di động thì hỏi như cũ.
                    if (r.missing.isNotEmpty()) { vn.chuongthien.app.data.MissingSounds.scheduleWifi(ctx); if (Library.metered(ctx)) askMetered = true }
                } catch (e: Exception) {
                    msg = null
                    error = (e as? Cloud.Failure)?.message ?: tr("Không cài được: %s", "Install failed: %s").format(e.message ?: e.javaClass.simpleName)
                } finally {
                    busy = false
                }
            }
        }) {
            Muted(tr("Máy sẽ tự lưu dữ liệu đang có trước khi cài; không lưu được thì không cài. Bài nhạc nào chưa có trên máy sẽ được tải sau khi cài.",
                "The phone saves its current data before installing; if it cannot, nothing is installed. Sounds not on this phone are downloaded after installing."))
        }
    }
    if (askMetered) {
        val rows = missing.filter { !Library.downloaded(ctx, it) }
        AppDialog(tr("Đang dùng dữ liệu di động", "Using mobile data"), { askMetered = false }, confirm = tr("Vẫn tải", "Download anyway"),
            dismiss = tr("Để sau", "Later"), onConfirm = { askMetered = false; startMissing(ctx) }) {
            Muted(tr("Còn %d bài nhạc cần tải. Tải bằng dữ liệu di động có thể tốn phí. Có Wi-Fi thì tải sẽ không hỏi lại.",
                "%d sounds need downloading. Downloading over mobile data may cost money. On Wi-Fi the app will not ask.").format(rows.size))
        }
    }
}
