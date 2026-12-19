package vn.chuongthien.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.data.Library
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Updater
import vn.chuongthien.app.tr
import vn.chuongthien.app.Lang
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.alarm.RingService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Dòng chữ nhỏ dưới "Cập nhật ứng dụng" ở Cài đặt (mockup M5a). */
fun updateSub(checkedAt: Long, info: Updater.Info?): String = when {
    info != null -> tr("Có bản mới %s · Cập nhật", "New version %s · Update").format(info.versionName)
    checkedAt > 0 -> tr("Đang dùng bản mới nhất · kiểm tra lúc %s", "Up to date · checked at %s").format(SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(Date(checkedAt)))
    else -> tr("Chưa kiểm tra", "Not checked yet")
}

/**
 * Cài đặt › Cập nhật ứng dụng (bản 1.3, Q7, mockup M5b–c): bản đang dùng, bản mới (ghi chú, dung lượng),
 * Tải và cài (phần trăm, hủy), Kiểm tra lại. Lần đầu Android chưa cho app cài thì hỏi và mở đúng chỗ bật.
 */
@Composable
fun UpdateScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val resume = rememberResumeTick()
    MainEffect(Unit) { Updater.load(ctx) }
    val info by Updater.available.collectAsState(UiMain)
    val st by Updater.state.collectAsState(UiMain)
    var checking by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var checkedAt by remember { mutableLongStateOf(Prefs(ctx).updateCheckedAt) }
    var askPermission by remember { mutableStateOf(false) }
    val openInstaller = { f: java.io.File ->
        if (!Updater.canInstall(ctx)) askPermission = true
        else runCatching { ctx.startActivity(Updater.installIntent(ctx, f)) }.onFailure { note = tr("Không mở được màn cài.", "Could not open the installer.") }
    }
    // Rà soát thu5, C3: lúc Android cài bản mới, app tắt vài giây; sắp có chuông (trong 10 phút) thì hỏi lại trước khi cài.
    var soon by remember { mutableStateOf<Pair<java.io.File, Scheduler.Next>?>(null) }
    var ringingNow by remember { mutableStateOf<Pair<java.io.File, RingService.RingState>?>(null) }
    // Chưa được phép cài thì hiện hộp xin quyền ngay (chưa cài gì); đã được phép thì mới xem chuông kế tiếp rồi mở màn cài.
    val install = { f: java.io.File ->
        if (!Updater.canInstall(ctx)) askPermission = true
        else scope.launch(UiMain) {
            // Mục 20 (bản 1.3.1, mockup M5): chuông thật đang kêu (không tính nghe thử, Chạy thử nhanh) thì hỏi lại.
            val r = ringingForUpdate()
            if (r != null) { ringingNow = f to r; return@launch }
            val n = Scheduler.computeNext(ctx)
            if (n != null && bellSoon(n, System.currentTimeMillis())) soon = f to n else openInstaller(f)
        }
        Unit
    }
    // Quay lại từ chỗ bật "Cho phép từ nguồn này": file đã tải thì cài luôn (vẫn hỏi lại nếu sắp có chuông).
    MainEffect(resume) {
        val s = Updater.state.value
        if (askPermission && s is Updater.State.Ready && Updater.canInstall(ctx)) { askPermission = false; install(s.file) }
    }

    PageScaffold(tr("Cập nhật ứng dụng", "App updates"), onBack, guide = 10, help = tr(
        "Mỗi ngày app tự kiểm tra một lần, không tự tải. Bấm Tải và cài rồi bấm Cập nhật ở màn cài của Android. Dữ liệu giữ nguyên.",
        "The app checks once a day and never downloads by itself. Tap Download and install, then Update in Android's installer. Your data stays.")) {
        SettingGroup(null) {
            SettingRow(Ico.Info, tr("Đang dùng", "Current version"), sub = Updater.currentName)
            info?.let { i ->
                SettingRow(Ico.Download, tr("Bản mới: %s · %s", "New version: %s · %s").format(i.versionName, Library.size(i.size)),
                    sub = i.notes.takeIf { it.isNotBlank() }?.let { tr("Ghi chú: ", "Notes: ") + it.lines().first() })
            }
        }
        if (info == null) Muted(updateSub(checkedAt, null))
        info?.takeIf { it.notes.lines().size > 1 }?.let { Muted(it.notes, size = 13) }
        when (val s = st) {
            is Updater.State.Running -> SoftCard {
                Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Đang tải bản %s", "Downloading %s").format(info?.versionName.orEmpty()), Modifier.weight(1f), color = pal.ink, fontSize = 14.sp)
                    Text("${s.percent}%", color = pal.accent, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                    IconBtn(Ico.X, tr("Hủy tải bản mới", "Cancel the download"), { Updater.cancel() }, tint = pal.ink2, size = 18.dp)
                }
                LinearProgressIndicator(progress = { s.percent / 100f }, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 8.dp),
                    color = pal.gold, trackColor = pal.line)
            }
            is Updater.State.Error -> Text(s.message, color = pal.danger, fontSize = 13.sp)
            else -> {}
        }
        note?.let { Text(it, color = pal.gold, fontSize = 13.sp) }
        val i = info
        if (i != null && st !is Updater.State.Running) PrimaryButton(
            if (st is Updater.State.Ready) tr("Cài bản %s", "Install %s").format(i.versionName) else tr("Tải và cài", "Download and install"), {
                val s = st
                if (s is Updater.State.Ready) install(s.file) else Updater.start(ctx, i)
            })
        OutlineButton(if (checking) tr("Đang kiểm tra…", "Checking…") else tr("Kiểm tra lại", "Check again"), {
            if (!checking) scope.launch(UiMain) {
                checking = true
                note = null
                note = try {
                    val n = Updater.check(ctx)
                    if (n == null) tr("Đang dùng bản mới nhất.", "You have the latest version.") else null
                } catch (e: Exception) {
                    (e as? Updater.Failure)?.message ?: tr("Không kiểm tra được.", "Could not check.")
                }
                checkedAt = Prefs(ctx).updateCheckedAt
                checking = false
            }
        }, enabled = !checking)
        Muted(tr("Mỗi ngày app tự kiểm tra một lần, không tự tải. Dữ liệu trong app giữ nguyên khi cài bản mới.",
            "The app checks once a day and never downloads by itself. Your data stays when you install an update."), size = 12)
    }

    // Tải xong: mở màn cài (hoặc xin quyền cài lần đầu), chỉ một lần. Mở lại màn này sau đó thì bấm nút Cài bản … (rà soát 17/12/2026).
    MainEffect(st) { (st as? Updater.State.Ready)?.takeIf { it.autoOpen }?.let { Updater.autoOpened(); install(it.file) } }

    soon?.let { (f, n) ->
        val mins = ((n.at - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)
        AppDialog(tr("Sắp có chuông", "A bell is coming up"), { soon = null }, confirm = tr("Vẫn cài", "Install anyway"), dismiss = tr("Để sau", "Later"),
            onConfirm = { soon = null; openInstaller(f) }) {
            Muted(tr("Chuông %s %s kêu sau %s. Lúc cài bản mới, app tắt vài giây nên có thể lỡ chuông. Nên cài sau khi chuông kêu xong.",
                "The %s %s bell rings in %s. While the update installs, the app stops for a few seconds and may miss the bell. Better install after the bell.")
                .format(Scheduler.hhmm(n.at), n.bell?.name ?: Scheduler.TEST_NAME, Lang.duration(mins)))
        }
    }
    ringingNow?.let { (f, r) ->
        AppDialog(tr("Chuông đang kêu", "A bell is ringing"), { ringingNow = null }, confirm = tr("Vẫn cài", "Install anyway"), dismiss = tr("Để sau", "Later"),
            onConfirm = { ringingNow = null; openInstaller(f) }) {
            Muted(tr("Chuông %s %s đang kêu. Lúc cài bản mới, app tắt vài giây nên chuông sẽ dừng giữa chừng. Nên cài sau khi chuông kêu xong.",
                "The %s %s bell is ringing. While the update installs, the app stops for a few seconds, so the bell stops midway. Better install after the bell.")
                .format(Scheduler.hhmm(r.at), r.title))
        }
    }
    if (askPermission) AppDialog(tr("Cho phép cài bản cập nhật", "Allow installing updates"), { askPermission = false }, confirm = tr("Mở cài đặt", "Open settings"),
        dismiss = tr("Để sau", "Later"), onConfirm = { runCatching { ctx.startActivity(Updater.permissionIntent(ctx)) } }) {
        Muted(tr("Android cần được cho phép để Vipassana Bell cài bản cập nhật. Bấm Mở cài đặt, bật \"Cho phép từ nguồn này\", rồi quay lại app. Nếu Play Protect hỏi, chọn \"Vẫn cài\". Dữ liệu trong app giữ nguyên.",
            "Android needs your permission for Vipassana Bell to install updates. Tap Open settings, turn on \"Allow from this source\", then come back. If Play Protect asks, choose \"Install anyway\". Your data stays."))
    }
}

/** Có chuông trong khoảng này thì hỏi lại trước khi cài bản cập nhật (rà soát thu5, C3). */
const val UPDATE_WARN_MS = 10 * 60_000L

/** Mục 20 (bản 1.3.1): chuông thật đang kêu (không tính nghe thử, Chạy thử nhanh) thì hỏi lại trước khi cài bản cập nhật. */
fun ringingForUpdate(): RingService.RingState? = RingService.state.value?.takeIf { !it.preview && it.quick.isEmpty() }

/** Chuông [n] có kêu trong [UPDATE_WARN_MS] tới không. */
fun bellSoon(n: Scheduler.Next?, now: Long): Boolean = n != null && n.at - now in 0..UPDATE_WARN_MS
