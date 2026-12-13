package vn.chuongthien.app

import vn.chuongthien.app.data.Prefs

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs(this).initExternalOnly(isUpgrade())
        createChannels(this)
        val app = this
        Scheduler.scope.launch {
            try { Maint.run(app) } catch (_: Exception) {}
            Scheduler.reschedule(app, Scheduler.Mode.PLAIN)
        }
    }

    /** Cài đè lên bản cũ (không phải cài mới). */
    private fun isUpgrade(): Boolean = try {
        val pi = packageManager.getPackageInfo(packageName, 0)
        pi.lastUpdateTime > pi.firstInstallTime
    } catch (_: Exception) { false }

    companion object {
        const val CH_RING = "chuong_keu"
        const val CH_STATUS = "trang_thai"
        const val CH_WARN = "canh_bao"
        const val CH_REMIND = "nhac_viec"

        const val NOTIF_STATUS = 1
        const val NOTIF_RING = 2
        const val NOTIF_WARN = 3
        const val NOTIF_END = 5
        const val NOTIF_BATTERY = 6
        const val NOTIF_MISSED = 7
        const val NOTIF_REMIND = 1000

        fun createChannels(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            val ring = NotificationChannel(CH_RING, "Chuông đang kêu", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Hiện khi chuông kêu, có nút Dừng chuông"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val status = NotificationChannel(CH_STATUS, "Chuông kế tiếp", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Thông báo cố định ghi chuông kế tiếp và loa sẽ phát"
                setShowBadge(false)
            }
            val warn = NotificationChannel(CH_WARN, "Cảnh báo", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Báo khi có việc làm chuông có thể kêu trễ hoặc không kêu"
            }
            val remind = NotificationChannel(CH_REMIND, "Nhắc khai giảng, kết thúc khóa, pin", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Nhắc tối hôm trước ngày khai giảng, báo khóa thiền đã kết thúc, nhắc cắm sạc"
            }
            nm.createNotificationChannels(listOf(ring, status, warn, remind))
        }
    }
}

/** Bộ nhớ dùng được cả trước khi mở khóa máy lần đầu sau khởi động. */
fun Context.dps(): Context =
    if (isDeviceProtectedStorage) this else createDeviceProtectedStorageContext()
