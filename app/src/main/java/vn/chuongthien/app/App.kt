package vn.chuongthien.app

import vn.chuongthien.app.data.Undo
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.Scheduler

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Lang.load(this)
        // Bản 1.4: Firebase khởi tạo bằng cấu hình đóng vào app (không có cấu hình thì bỏ qua), để nhận tin gõ cửa.
        vn.chuongthien.app.tuxa.Wake.initFirebase(this)
        // Bản 1.4: Bell Remote không reo chuông, không hẹn báo thức, không có thông báo chuông.
        if (BuildConfig.REMOTE) return
        Undo.clean(this)
        vn.chuongthien.app.data.Backup.cleanStaging(this)
        // Mục 21 (bản 1.3.1): lần trước app bị máy tắt giữa lúc chuông kêu thì trả lại âm lượng, Không làm phiền, ghi Lịch sử.
        try { vn.chuongthien.app.alarm.RingService.recover(this) } catch (_: Exception) {}
        vn.chuongthien.app.data.Prefs(this).settleLock()
        createChannels(this)
        val app = this
        Scheduler.scope.launch {
            try { Maint.run(app) } catch (_: Exception) {}
            Scheduler.reschedule(app, Scheduler.Mode.PLAIN)
        }
        // Bản 2.0: danh sách kho và lịch mẫu sửa trên web; lỗi mạng thì dùng bản đã lưu.
        Scheduler.scope.launch(kotlinx.coroutines.Dispatchers.IO) { try { vn.chuongthien.app.data.Library.warm(app) } catch (_: Exception) {} }
        watchDevices(this)
        // Bản 1.4: điều khiển từ xa: hỏi Worker mỗi 15 phút và ngay lúc mở app (chạy nền, lỗi mạng không ảnh hưởng chuông).
        vn.chuongthien.app.tuxa.Wake.schedule(this)
        vn.chuongthien.app.tuxa.Wake.now(this)
    }

    /**
     * Cắm, rút tai nghe hoặc nối, ngắt Bluetooth: viết lại dòng "Sẽ phát qua …" của thông báo chuông kế tiếp
     * (rà soát thu5, B7; trước đây dòng này chỉ tính lúc hẹn chuông nên có thể ghi sai thiết bị).
     * Chỉ chạy khi app còn trong bộ nhớ; mở app hay hẹn lại chuông cũng viết lại dòng này.
     */
    private fun watchDevices(app: Context) {
        var job: Job? = null
        try {
            app.getSystemService(AudioManager::class.java).registerAudioDeviceCallback(object : AudioDeviceCallback() {
                private fun changed() {
                    job?.cancel()
                    job = Scheduler.scope.launch {
                        delay(1500)
                        Scheduler.postStatus(app, Scheduler.computeNext(app))
                    }
                }
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = changed()
                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = changed()
            }, Handler(Looper.getMainLooper()))
        } catch (_: Exception) {}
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
        /** Bản 1.4: bản cập nhật Bell Remote cho tải về, bấm để cài. */
        const val NOTIF_UPDATE = 7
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
