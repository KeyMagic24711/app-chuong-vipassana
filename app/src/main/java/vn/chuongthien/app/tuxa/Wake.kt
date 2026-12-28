package vn.chuongthien.app.tuxa

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import vn.chuongthien.app.BuildConfig
import java.util.concurrent.TimeUnit

/**
 * Bản 1.4 (KE-HOACH-v1.4.md mục 4.2, 4.3): lớp "đánh thức". Tin FCM chỉ là "có việc", không chở dữ liệu; máy chuông còn
 * tự hỏi Worker mỗi 15 phút (việc nền duy nhất `dieu-khien-tu-xa`) để vẫn nhận lệnh khi FCM chậm hay bị chặn.
 * Không có cấu hình Firebase (máy AI, Kiểm thử) thì bỏ qua FCM, việc hỏi định kỳ vẫn chạy.
 */
object Wake {
    const val PERIODIC = "dieu-khien-tu-xa"
    const val NOW = "dieu-khien-tu-xa-ngay"

    fun hasFirebase() = BuildConfig.FB_APP_ID.isNotEmpty() && BuildConfig.FB_API_KEY.isNotEmpty() && BuildConfig.FB_PROJECT_ID.isNotEmpty()

    /** Khởi tạo Firebase bằng cấu hình đóng vào app lúc dựng (không dùng plugin google-services). */
    fun initFirebase(ctx: Context): Boolean {
        if (!hasFirebase()) return false
        return try {
            if (FirebaseApp.getApps(ctx).isEmpty()) {
                FirebaseApp.initializeApp(ctx, FirebaseOptions.Builder()
                    .setApplicationId(BuildConfig.FB_APP_ID).setApiKey(BuildConfig.FB_API_KEY)
                    .setProjectId(BuildConfig.FB_PROJECT_ID).setGcmSenderId(BuildConfig.FB_SENDER_ID).build())
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun token(ctx: Context): String? {
        if (!initFirebase(ctx)) return null
        return try {
            withTimeoutOrNull(20_000) {
                suspendCancellableCoroutine<String?> { k ->
                    FirebaseMessaging.getInstance().token.addOnCompleteListener { t ->
                        if (k.isActive) k.resumeWith(kotlin.Result.success(if (t.isSuccessful) t.result else null))
                    }
                }
            }
        } catch (e: Exception) { null }
    }

    private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Hẹn việc hỏi định kỳ (gọi lúc mở app). WorkManager chưa sẵn thì bỏ qua: lần mở app sau hẹn lại. */
    fun schedule(ctx: Context) {
        if (BuildConfig.REMOTE) return
        runCatching {
            WorkManager.getInstance(ctx.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).setConstraints(net).build(),
            )
        }
    }

    /** Có tin gõ cửa, vừa sửa chuông hay vừa bật/tắt công tắc: hỏi Worker ngay khi có mạng. */
    fun now(ctx: Context, delayMs: Long = 0) {
        if (BuildConfig.REMOTE) return
        runCatching {
            val b = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(net)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            // Không dùng việc "expedited": Android dưới 12 bắt việc đó có thông báo riêng.
            if (delayMs > 0) b.setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            WorkManager.getInstance(ctx.applicationContext).enqueueUniqueWork(NOW, if (delayMs > 0) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.REPLACE, b.build())
        }
    }
}

/** Việc nền hỏi Worker: lấy lệnh, gửi trạng thái. Đang reo thì hẹn làm lại sau 1 phút. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val r = try { BellLink.sync(applicationContext) } catch (e: Exception) { null }
        if (r?.waiting == true) Wake.now(applicationContext, 60_000)
        // Bản 2.0: nhân lúc có mạng, hỏi lại danh sách kho và lịch mẫu sửa trên web (nhiều nhất 6 tiếng một lần).
        try { vn.chuongthien.app.data.Library.refresh(applicationContext) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
        return Result.success()
    }
}

/** Nhận tin FCM của Worker cho máy chuông. Bell Remote có dịch vụ riêng ([vn.chuongthien.app.remote.RemoteWakeService]). */
class WakeService : FirebaseMessagingService() {
    /**
     * Bản 1.6: làm lệnh ngay tại đây (Android cho tin khẩn khoảng 20 giây), vì lệnh đánh chuông chỉ sống 15 giây mà việc nền
     * có thể bị máy hoãn. Không liên lạc được thì mới nhờ việc nền; việc nền cũng gửi trạng thái đầy đủ sau đó.
     */
    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data["t"] == "khoa") { vn.chuongthien.app.khoa.KhoaFile.work(applicationContext); return }
        val r = try {
            kotlinx.coroutines.runBlocking { withTimeoutOrNull(18_000) { BellLink.quick(applicationContext) } }
        } catch (e: Exception) { null }
        if (r == null) Wake.now(applicationContext) else Wake.now(applicationContext, if (r.waiting) 60_000 else 2_000)
    }

    override fun onNewToken(token: String) {
        Wake.now(applicationContext)
    }
}
