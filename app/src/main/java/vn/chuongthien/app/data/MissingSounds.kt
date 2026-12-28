package vn.chuongthien.app.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Tải các bài nhạc còn thiếu file mà chuông đang dùng (sau khi cài bản cloud hay khôi phục sao lưu), bằng việc tải nền của
 * Android (WorkManager): app bị tắt thì Android vẫn chạy tiếp, lần sau tải tiếp từ chỗ dở (rà soát 17/12/2026, mục 3, anh chốt).
 * - Tự tải khi có Wi-Fi (mạng không tính tiền): [scheduleWifi], gọi khi mở app, khi màn Hôm nay thấy còn bài thiếu, sau khi cài cloud.
 * - Bấm Tải ngay (đang Wi-Fi), hoặc đồng ý tải bằng dữ liệu di động sau khi app hỏi: [startNow], mạng nào cũng tải.
 * Trong lúc chờ, đến giờ mà bài chưa có thì chuông đánh "1 tiếng chuông" thay (RingService), không bao giờ im.
 */
object MissingSounds {
    const val WIFI = "tai-nhac-thieu-wifi"
    const val NOW = "tai-nhac-thieu-ngay"

    fun request(network: NetworkType) = OneTimeWorkRequestBuilder<MissingSoundsWorker>()
        .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()

    /** Hẹn tải khi có Wi-Fi. Đã hẹn hoặc đang tải thì giữ việc cũ (việc đó tự đọc lại danh sách bài thiếu trước khi xong). */
    fun scheduleWifi(ctx: Context) = enqueue(ctx, WIFI, NetworkType.UNMETERED)

    /** Tải ngay với mạng đang có (người dùng đã đồng ý nếu là dữ liệu di động). */
    fun startNow(ctx: Context) = enqueue(ctx, NOW, NetworkType.CONNECTED)

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("nhac-mau", Context.MODE_PRIVATE)

    /** Mẫu mà người dùng đã bấm Tải nhạc (1.6c, B9): tải cả khi chưa xếp lịch, chưa là mặc định. */
    fun wanted(ctx: Context): Set<Long> = sp(ctx).getStringSet("mau", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    private fun setWanted(ctx: Context, s: Set<Long>) = sp(ctx).edit().putStringSet("mau", s.map { "$it" }.toSet()).apply()

    fun want(ctx: Context, programId: Long) {
        setWanted(ctx, wanted(ctx) + programId)
        startNow(ctx)
    }

    /** Mọi bài cần tải: đang dùng, và của các mẫu đã bấm Tải nhạc. Mẫu đã đủ hoặc đã xóa thì thôi theo dõi. */
    suspend fun todo(ctx: Context): List<Ringtone> {
        val db = AppDb.get(ctx)
        val more = LinkedHashMap<Long, Ringtone>()
        Library.missingUsed(ctx).forEach { more[it.id] = it }
        val want = wanted(ctx)
        val done = want.filter { id -> val p = db.programs().get(id); val m = p?.let { Need.of(ctx, it).missing }.orEmpty(); m.forEach { more[it.id] = it }; m.isEmpty() }
        // Bài đã thay file trên web (bản 2.0): chỉ tải lại khi có Wi-Fi và không có khóa đang chạy.
        if (!Library.metered(ctx)) Library.stale(ctx).forEach { more[it.id] = it }
        if (done.isNotEmpty()) setWanted(ctx, wanted(ctx) - done.toSet())
        return more.values.toList()
    }

    private fun enqueue(ctx: Context, name: String, network: NetworkType) {
        // WorkManager chưa sẵn (máy chưa mở khóa lần đầu, test không dựng WorkManager) thì bỏ qua: lần mở app sau hẹn lại.
        runCatching { WorkManager.getInstance(ctx.applicationContext).enqueueUniqueWork(name, ExistingWorkPolicy.KEEP, request(network)) }
            .onFailure { android.util.Log.w("MissingSounds", "Không hẹn được việc tải nhạc", it) }
    }
}

class MissingSoundsWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val tried = HashSet<String>()
        var failed = false
        // Đọc lại danh sách sau mỗi lượt: trong lúc tải có thể vừa cài thêm bản cloud có bài thiếu mới.
        while (true) {
            val todo = MissingSounds.todo(ctx).mapNotNull { Library.itemFor(ctx, it) }.filter { it.key !in tried }
            if (todo.isEmpty()) break
            for (item in todo) {
                tried += item.key
                try {
                    Library.run(ctx, item)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed = true
                }
            }
        }
        // Lỗi mạng giữa chừng: Android thử lại sau (30 giây, rồi lâu dần), tải tiếp từ chỗ dở.
        return if (failed && runAttemptCount < MAX_TRIES) Result.retry() else Result.success()
    }

    companion object {
        const val MAX_TRIES = 8
    }
}
