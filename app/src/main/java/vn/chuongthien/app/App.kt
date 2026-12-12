package vn.chuongthien.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import vn.chuongthien.app.alarm.Scheduler

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        createChannels(this)
        Scheduler.rescheduleAsync(this, detectMissed = false)
    }

    companion object {
        const val CH_RING = "chuong_keu"
        const val CH_STATUS = "trang_thai"
        const val CH_WARN = "canh_bao"

        const val NOTIF_STATUS = 1
        const val NOTIF_RING = 2
        const val NOTIF_WARN = 3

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
            nm.createNotificationChannels(listOf(ring, status, warn))
        }
    }
}

/** Bộ nhớ dùng được cả trước khi mở khóa máy lần đầu sau khởi động. */
fun Context.dps(): Context =
    if (isDeviceProtectedStorage) this else createDeviceProtectedStorageContext()
