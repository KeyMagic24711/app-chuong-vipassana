package vn.chuongthien.app

import vn.chuongthien.app.data.Undo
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
        Lang.load(this)
        Undo.clean(this)
        createChannels(this)
        val app = this
        Scheduler.scope.launch {
            try { Maint.run(app) } catch (_: Exception) {}
            Scheduler.reschedule(app, Scheduler.Mode.PLAIN)
        }
    }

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
        const val NOTIF_REMIND = 1000

        fun createChannels(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            val ring = NotificationChannel(CH_RING, tr("Chuông đang kêu", "Bell ringing"), NotificationManager.IMPORTANCE_HIGH).apply {
                description = tr("Hiện khi chuông kêu, có nút Dừng chuông", "Shown while a bell rings, with a Stop button")
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val status = NotificationChannel(CH_STATUS, tr("Chuông kế tiếp", "Next bell"), NotificationManager.IMPORTANCE_LOW).apply {
                description = tr("Thông báo cố định ghi chuông kế tiếp và loa sẽ phát", "Ongoing notice with the next bell and the speaker it will use")
                setShowBadge(false)
            }
            val warn = NotificationChannel(CH_WARN, tr("Cảnh báo", "Warnings"), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = tr("Báo khi có việc làm chuông có thể kêu trễ hoặc không kêu", "Shown when something may make a bell ring late or not at all")
            }
            val remind = NotificationChannel(CH_REMIND, tr("Nhắc khóa thiền, pin", "Course and battery reminders"), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = tr("Nhắc tối hôm trước khi khóa bắt đầu, báo khóa thiền đã kết thúc, nhắc cắm sạc", "Reminds the evening before a course starts, tells when it ends, reminds to charge")
            }
            nm.createNotificationChannels(listOf(ring, status, warn, remind))
        }
    }
}

/** Bộ nhớ dùng được cả trước khi mở khóa máy lần đầu sau khởi động. */
fun Context.dps(): Context =
    if (isDeviceProtectedStorage) this else createDeviceProtectedStorageContext()
