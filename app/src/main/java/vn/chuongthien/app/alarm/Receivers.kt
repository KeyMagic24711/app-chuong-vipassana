package vn.chuongthien.app.alarm

import vn.chuongthien.app.tr
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

/** Nhận giờ chuông từ AlarmManager. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Scheduler.ACTION_RING) return
        val app = context.applicationContext
        val bellId = intent.getLongExtra(Scheduler.EXTRA_BELL_ID, Long.MIN_VALUE)
        val at = intent.getLongExtra(Scheduler.EXTRA_AT, System.currentTimeMillis())
        if (bellId == Long.MIN_VALUE) {
            Scheduler.rescheduleAsync(app, Scheduler.Mode.PLAIN)
            return
        }
        if (Scheduler.tooLate(bellId, at)) {
            val pending = goAsync()
            Scheduler.scope.launch { try { Scheduler.onTooLate(app, at, bellId); Checks.dailyCheck(app) } finally { pending.finish() } }
            return
        }
        // Bật dịch vụ phát chuông ngay, trong lúc Android còn cho phép.
        val svc = Intent(app, RingService::class.java)
            .setAction(RingService.ACTION_RING)
            .putExtra(Scheduler.EXTRA_BELL_ID, bellId)
            .putExtra(Scheduler.EXTRA_AT, at)
            .putExtra(Scheduler.EXTRA_DAY, intent.getLongExtra(Scheduler.EXTRA_DAY, java.time.LocalDate.now().toEpochDay()))
            .putExtra(Scheduler.EXTRA_TITLE, intent.getStringExtra(Scheduler.EXTRA_TITLE).orEmpty())
        try {
            ContextCompat.startForegroundService(app, svc)
        } catch (e: Exception) {
            RingService.recordFailure(app, bellId, at, vn.chuongthien.app.both { tr("Máy không cho app bật chuông (${e.javaClass.simpleName})", "The phone does not let the app ring (${e.javaClass.simpleName})") })
        }
        val pending = goAsync()
        Scheduler.scope.launch {
            try {
                if (bellId == Scheduler.TEST_BELL_ID) vn.chuongthien.app.data.Prefs(app).testAt = 0
                Scheduler.onFired(app, at, bellId)
                Checks.dailyCheck(app)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Khởi động máy, cập nhật app, đổi giờ: hẹn lại chuông và ghi chuông đã lỡ. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        Scheduler.scope.launch {
            try {
                Dnd.restore(app)
                Scheduler.reschedule(app, Scheduler.Mode.SYSTEM)
                try { Maint.run(app) } catch (_: Exception) {}
                Scheduler.reschedule(app, Scheduler.Mode.PLAIN)
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) Checks.dailyCheck(app)
            } finally {
                pending.finish()
            }
        }
    }
}
