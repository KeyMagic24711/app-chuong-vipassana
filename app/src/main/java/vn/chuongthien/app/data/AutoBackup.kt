package vn.chuongthien.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.LocalDate

/**
 * Tự sao lưu hằng ngày chạy bằng việc nền riêng của Android (WorkManager), không chạy trong receiver báo thức 0:00
 * (bản 1.3.1, mục 23): ghi file zip có thể lâu (nhiều nhạc tự thêm), receiver chỉ có vài giây nên dễ bị dừng giữa chừng.
 * Việc dọn hằng ngày ([vn.chuongthien.app.alarm.Maint.run]) chỉ hẹn một việc duy nhất; việc đó ghi `lastBackupDay`.
 */
object AutoBackup {
    const val NAME = "tu-sao-luu"

    /** Hẹn việc sao lưu (đã hẹn hoặc đang chạy thì giữ việc cũ). Trả về false khi WorkManager chưa sẵn. */
    fun schedule(ctx: Context): Boolean =
        // WorkManager chưa sẵn (máy chưa mở khóa lần đầu, test không dựng WorkManager) thì bỏ qua: lần dọn sau hẹn lại.
        runCatching {
            WorkManager.getInstance(ctx.applicationContext)
                .enqueueUniqueWork(NAME, ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<AutoBackupWorker>().build())
        }.onFailure { android.util.Log.w("AutoBackup", "Không hẹn được việc tự sao lưu", it) }.isSuccess

    /** Hôm nay chưa tự sao lưu (đang bật tự sao lưu). */
    fun due(ctx: Context, today: Long = LocalDate.now().toEpochDay()): Boolean {
        val p = Prefs(ctx)
        return p.autoBackup && p.lastBackupDay != today
    }

    /** Sao lưu ngay nếu tới hạn; được thì ghi ngày. Trả về lỗi (lời thường) hoặc null. */
    fun runIfDue(ctx: Context, today: Long = LocalDate.now().toEpochDay()): String? {
        if (!due(ctx, today)) return null
        return Backup.auto(ctx).also { if (it == null) Prefs(ctx).lastBackupDay = today }
    }
}

class AutoBackupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        AutoBackup.runIfDue(applicationContext)
        // Lỗi đã ghi ở Prefs.lastBackupError (Quản trị hiện ra); lần dọn sau (hoặc mở app) hẹn lại.
        return Result.success()
    }
}
