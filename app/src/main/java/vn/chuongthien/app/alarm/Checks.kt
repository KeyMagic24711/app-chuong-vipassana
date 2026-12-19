package vn.chuongthien.app.alarm

import vn.chuongthien.app.tr
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import vn.chuongthien.app.App
import vn.chuongthien.app.R
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.MainActivity
import java.time.LocalDate

/** Các việc cần làm để chuông kêu đúng giờ (màn Kiểm tra độ tin cậy). */
object Checks {
    enum class Kind { NOTIF, EXACT, FULLSCREEN, OVERLAY, DND, POPUP, BATTERY, AUTOSTART, AUTOTIME }

    data class Item(
        val kind: Kind,
        val title: String,
        val sub: String,
        val ok: Boolean,
        val button: String,
        /** App không tự đọc được, cần người dùng bấm tr("Đã bật xong", "Done") */
        val manual: Boolean = false,
    )

    enum class Brand { XIAOMI, OPPO, VIVO, SAMSUNG, HUAWEI, OTHER }

    fun brand(): Brand {
        val m = (Build.MANUFACTURER + " " + Build.BRAND).lowercase()
        return when {
            listOf("xiaomi", "redmi", "poco").any { it in m } -> Brand.XIAOMI
            listOf("oppo", "realme", "oneplus").any { it in m } -> Brand.OPPO
            "vivo" in m -> Brand.VIVO
            "samsung" in m -> Brand.SAMSUNG
            listOf("huawei", "honor").any { it in m } -> Brand.HUAWEI
            else -> Brand.OTHER
        }
    }

    fun notificationsOk(ctx: Context) = Scheduler.canNotify(ctx)

    fun exactOk(ctx: Context) = Scheduler.canExact(ctx)

    fun fullScreenOk(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 34 || ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    /** Quyền hiện đè lên app khác: có quyền này thì màn hình chuông tự bật lên cả khi đang dùng máy. */
    fun overlayOk(ctx: Context): Boolean = Settings.canDrawOverlays(ctx)

    fun batteryOk(ctx: Context): Boolean =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    fun autoTimeOk(ctx: Context): Boolean =
        try { Settings.Global.getInt(ctx.contentResolver, Settings.Global.AUTO_TIME) == 1 } catch (_: Exception) { true }

    fun items(ctx: Context): List<Item> {
        val p = Prefs(ctx)
        val list = mutableListOf(
            Item(Kind.NOTIF, tr("Cho app hiện thông báo", "Allow notifications"), tr("Để luôn thấy chuông kế tiếp trên thanh thông báo", "To always see the next bell in the notification bar"), notificationsOk(ctx), tr("Cho phép", "Allow")),
            Item(Kind.EXACT, tr("Quyền hẹn giờ chuông", "Exact alarm permission"), tr("Để chuông kêu đúng giờ, kể cả khi máy đang khóa", "So bells ring on time, even when the phone is locked"), exactOk(ctx), tr("Cho phép", "Allow")),
            Item(Kind.FULLSCREEN, tr("Hiện chuông lên màn hình khóa", "Show bells on the lock screen"), tr("Màn hình tự sáng và có nút Dừng chuông", "The screen turns on with a Stop bell button"), fullScreenOk(ctx), tr("Cho phép", "Allow")),
            Item(Kind.OVERLAY, tr("Hiển thị trên ứng dụng khác", "Display over other apps"), tr("Để màn hình chuông tự bật lên cả khi đang dùng máy, không chỉ hiện một dòng thông báo", "So the bell screen pops up even while the phone is in use, not just a notification line"), overlayOk(ctx), tr("Cho phép", "Allow")),
            Item(Kind.DND, tr("Cho phép kêu khi Không làm phiền", "Ring during Do Not Disturb"), tr("Khi máy bật Không làm phiền, app tạm cho chuông kêu, kêu xong trả lại cài đặt cũ", "When Do Not Disturb is on, the app briefly lets the bell ring like an alarm, then restores it"), Dnd.accessOk(ctx), tr("Cho phép", "Allow")),
            Item(Kind.BATTERY, tr("Bỏ tối ưu hóa pin cho app", "Turn off battery optimization for the app"), tr("Nếu máy tắt app, chuông có thể kêu trễ hoặc không kêu", "If the phone stops the app, bells may ring late or not at all"), batteryOk(ctx), tr("Cho phép", "Allow")),
        )
        if (brand() == Brand.XIAOMI) list += Item(
            Kind.POPUP, tr("Cho hiện cửa sổ khi chạy nền (Xiaomi)", "Allow pop-up windows in background (Xiaomi)"),
            tr("Xiaomi chặn sẵn. Bấm Mở cài đặt, bật Hiển thị cửa sổ bật lên khi đang chạy trong nền và Hiển thị trên Màn hình khóa, nếu không thì màn hình chuông không tự bật lên", "Xiaomi blocks this by default. Tap Open settings and turn on Display pop-up windows while running in the background and Show on lock screen, otherwise the bell screen will not pop up"),
            p.popupDone, tr("Mở cài đặt", "Open settings"), manual = true
        )
        when (brand()) {
            Brand.XIAOMI -> list += Item(
                Kind.AUTOSTART, tr("Cho app tự chạy khi bật máy (Xiaomi)", "Allow autostart (Xiaomi)"),
                tr("Xiaomi tắt sẵn mục này. Bấm Mở cài đặt rồi bật lên, nếu không thì sau khi khởi động lại máy chuông sẽ không kêu", "Xiaomi turns this off by default. Tap Open settings and turn it on, otherwise bells will not ring after a restart"),
                p.autostartDone, tr("Mở cài đặt", "Open settings"), manual = true
            )
            Brand.OPPO -> list += Item(
                Kind.AUTOSTART, tr("Cho app tự chạy và chạy trong nền (Oppo)", "Allow autostart and background activity (Oppo)"),
                tr("Oppo tắt sẵn mục này. Bấm Mở cài đặt, bật Tự khởi chạy và Hoạt động trong nền, nếu không thì chuông có thể không kêu", "Oppo turns this off by default. Tap Open settings, turn on Auto launch and Background activity, otherwise bells may not ring"),
                p.autostartDone, tr("Mở cài đặt", "Open settings"), manual = true
            )
            Brand.VIVO -> list += Item(
                Kind.AUTOSTART, tr("Cho app tự chạy khi bật máy (Vivo)", "Allow autostart (Vivo)"),
                tr("Vivo tắt sẵn mục này. Bấm Mở cài đặt rồi bật lên, nếu không thì sau khi khởi động lại máy chuông sẽ không kêu", "Vivo turns this off by default. Tap Open settings and turn it on, otherwise bells will not ring after a restart"),
                p.autostartDone, tr("Mở cài đặt", "Open settings"), manual = true
            )
            Brand.HUAWEI -> list += Item(
                Kind.AUTOSTART, tr("Cho app tự chạy khi bật máy (Huawei)", "Allow autostart (Huawei)"),
                tr("Bấm Mở cài đặt, tìm app này và chọn Quản lý thủ công, bật cả ba mục, nếu không thì chuông có thể không kêu", "Tap Open settings, find this app, choose Manage manually and turn on all three, otherwise bells may not ring"),
                p.autostartDone, tr("Mở cài đặt", "Open settings"), manual = true
            )
            Brand.SAMSUNG -> list += Item(
                Kind.AUTOSTART, tr("Tắt chế độ ngủ cho app (Samsung)", "Keep the app out of sleeping apps (Samsung)"),
                tr("Samsung có thể tự cho app vào danh sách ngủ. Bấm Mở cài đặt, gỡ app khỏi Ứng dụng ngủ và Ứng dụng ngủ sâu", "Samsung may put the app to sleep. Tap Open settings and remove it from Sleeping apps and Deep sleeping apps"),
                p.autostartDone, tr("Mở cài đặt", "Open settings"), manual = true
            )
            Brand.OTHER -> {}
        }
        list += Item(Kind.AUTOTIME, tr("Bật giờ tự động", "Turn on automatic time"), tr("Giờ của máy có đúng thì chuông mới kêu đúng giờ", "Bells are only on time if the phone clock is right"), autoTimeOk(ctx), tr("Mở cài đặt", "Open settings"))
        return list
    }

    private fun pkgUri(ctx: Context) = Uri.parse("package:${ctx.packageName}")

    private fun appDetails(ctx: Context) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri(ctx))

    /** Trang cài đặt để sửa việc [kind]. */
    fun intentsFor(ctx: Context, kind: Kind): List<Intent> = when (kind) {
        Kind.NOTIF -> listOf(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName),
            appDetails(ctx),
        )
        Kind.EXACT -> if (Build.VERSION.SDK_INT >= 31)
            listOf(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkgUri(ctx)), appDetails(ctx)) else listOf(appDetails(ctx))
        Kind.FULLSCREEN -> if (Build.VERSION.SDK_INT >= 34)
            listOf(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkgUri(ctx)), appDetails(ctx)) else listOf(appDetails(ctx))
        Kind.OVERLAY -> listOf(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri(ctx)), appDetails(ctx))
        Kind.POPUP -> listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR")
                .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                .putExtra("extra_pkgname", ctx.packageName),
            Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", ctx.packageName),
            appDetails(ctx),
        )
        Kind.BATTERY -> listOf(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri(ctx)),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            appDetails(ctx),
        )
        Kind.AUTOTIME -> listOf(Intent(Settings.ACTION_DATE_SETTINGS))
        Kind.DND -> listOf(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), appDetails(ctx))
        Kind.AUTOSTART -> (when (brand()) {
            Brand.XIAOMI -> listOf(
                cmp("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                cmp("com.miui.securitycenter", "com.miui.powercenter.PowerSettings"),
            )
            Brand.OPPO -> listOf(
                cmp("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                cmp("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                cmp("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
            )
            Brand.VIVO -> listOf(
                cmp("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                cmp("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
            )
            Brand.HUAWEI -> listOf(
                cmp("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                cmp("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            )
            Brand.SAMSUNG -> listOf(
                cmp("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                cmp("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            )
            Brand.OTHER -> emptyList<Intent>()
        }) + appDetails(ctx)
    }

    private fun cmp(pkg: String, cls: String) = Intent().setComponent(ComponentName(pkg, cls))

    /** Mở trang cài đặt đầu tiên mà máy có. */
    fun open(ctx: Context, kind: Kind): Boolean {
        for (i in intentsFor(ctx, kind)) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: Exception) {
            }
        }
        return false
    }

    /** Việc bị máy tắt làm chuông có thể không kêu: hiện dải đỏ ở màn Hôm nay. */
    data class Banner(val kind: Kind, val text: String, val button: String)

    fun banners(ctx: Context): List<Banner> = buildList {
        if (!exactOk(ctx)) add(Banner(Kind.EXACT, tr("Máy đã tắt quyền hẹn giờ chuông của app. Chuông có thể kêu trễ hoặc không kêu.", "The phone turned off the app's exact alarm permission. Bells may ring late or not at all."), tr("Bật lại quyền", "Turn it back on")))
        if (!batteryOk(ctx)) add(Banner(Kind.BATTERY, tr("Máy đang hạn chế pin của app. Chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu.", "The phone restricts the app's battery use. Bells may ring late or not at all when the phone sits idle."), tr("Cho phép", "Allow")))
        if (!notificationsOk(ctx)) add(Banner(Kind.NOTIF, tr("Máy đã tắt thông báo của app. Chuông vẫn kêu nhưng màn hình không sáng lên và không có nút Dừng chuông.", "The phone turned off the app's notifications. Bells still ring but the screen does not light up and there is no Stop button."), tr("Bật lại thông báo", "Turn notifications back on")))
        else if (!fullScreenOk(ctx)) add(Banner(Kind.FULLSCREEN, tr("Máy đã tắt quyền hiện chuông lên màn hình khóa. Chuông vẫn kêu nhưng màn hình không tự sáng.", "The phone turned off showing bells on the lock screen. Bells still ring but the screen does not light up."), tr("Bật lại quyền", "Turn it back on")))
        if (!autoTimeOk(ctx)) add(Banner(Kind.AUTOTIME, tr("Giờ của máy đang chỉnh bằng tay. Giờ máy lệch thì chuông kêu lệch theo.", "The phone clock is set by hand. If it drifts, bells drift too."), tr("Bật giờ tự động", "Turn on automatic time")))
    }

    /**
     * Máy đang chặn app chạy nền (vì bất cứ lý do gì): Hôm nay chỉ hiện một cảnh báo chung, chi tiết xem ở Khắc phục sự cố.
     * Giờ chỉnh tay, pin yếu, mất file nhạc không tính ở đây.
     */
    fun restricted(ctx: Context): Boolean =
        !exactOk(ctx) || !batteryOk(ctx) || !notificationsOk(ctx) || !fullScreenOk(ctx) ||
            items(ctx).any { it.kind == Kind.AUTOSTART && !it.ok }

    /** Mã PendingIntent của thông báo cảnh báo hằng ngày; nút "Bật lại chuông" dùng [Scheduler.REQ_RESUME]. */
    const val REQ_WARN = 104

    /** Kiểm tra mỗi ngày: có việc hỏng thì báo một lần trong ngày. */
    fun dailyCheck(ctx: Context) {
        val bad = banners(ctx)
        if (bad.isEmpty() || !notificationsOk(ctx)) return
        val p = Prefs(ctx)
        val today = LocalDate.now().toEpochDay()
        if (p.lastWarnDay == today) return
        p.lastWarnDay = today
        // Mã riêng (104): trước đây dùng chung 103 với nút "Bật lại chuông" nên cái tạo sau đè nội dung cái trước (mục 18).
        val open = PendingIntent.getActivity(
            ctx, REQ_WARN, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, App.CH_WARN)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(tr("Chuông có thể kêu trễ hoặc không kêu", "Bells may ring late or not at all"))
            .setContentText(bad.first().text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bad.joinToString("\n") { it.text }))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(App.NOTIF_WARN, n)
    }
}
