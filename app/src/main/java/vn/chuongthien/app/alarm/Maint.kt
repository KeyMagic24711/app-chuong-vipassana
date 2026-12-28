package vn.chuongthien.app.alarm

import vn.chuongthien.app.Lang
import vn.chuongthien.app.tr

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaMetadataRetriever
import android.os.BatteryManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.chuongthien.app.App
import vn.chuongthien.app.R
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.MainActivity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Việc chạy nền theo giờ: 0h (tạo bản chạy riêng của khóa, dọn dữ liệu cũ, tự sao lưu)
 * và 20:00 (nhắc trước ngày khai giảng, nhắc cắm sạc).
 */
object Maint {
    const val ACTION = "vn.chuongthien.app.action.MAINT"
    const val EXTRA_SCREEN = "screen"
    /** Mở màn Hôm nay và hỏi Bật lại chuông (nút trên thông báo khi đang tạm tắt, mockup M8b). */
    const val SCREEN_RESUME = "RESUME"
    private val lock = Mutex()

    /** Lúc hết tạm tắt chuông: chỉ cập nhật thông báo cố định và hẹn lại chuông (mục 18). */
    const val ACTION_PAUSE_END = "vn.chuongthien.app.action.PAUSE_END"
    /** Mã PendingIntent của báo thức hết tạm tắt (riêng, không trùng 110 của việc nền). */
    const val REQ_PAUSE_END = 111

    private fun pending(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 110, Intent(ctx, MaintReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun pauseEndPending(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, REQ_PAUSE_END, Intent(ctx, MaintReceiver::class.java).setAction(ACTION_PAUSE_END),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /**
     * Đang tạm tắt: hẹn một lần chạy đúng lúc hết tạm tắt để thông báo cố định bỏ dòng "Đang tạm tắt chuông đến…" và nút
     * "Bật lại chuông" (trước đây phải chờ tới chuông kế tiếp). Không còn tạm tắt thì hủy hẹn.
     */
    fun schedulePauseEnd(ctx: Context) {
        val until = Prefs(ctx).pauseUntil
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pauseEndPending(ctx)
        if (until <= System.currentTimeMillis()) { am.cancel(pi); return }
        // Chạy sau mốc 1 giây để lúc đó pauseUntil chắc chắn đã qua.
        val at = until + 1000L
        try {
            if (Scheduler.canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** Hẹn lần chạy kế tiếp: 00:00:30 hoặc 20:00. */
    fun schedule(ctx: Context) {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now()
        val at = listOf(
            // Bản 1.6: tự kiểm tra máy mỗi sáng, và chiều hôm trước ngày khóa bắt đầu ([selfCheck]).
            now.toLocalDate().atTime(7, 0),
            now.toLocalDate().atTime(15, 0),
            now.toLocalDate().atTime(20, 0),
            now.toLocalDate().plusDays(1).atTime(0, 0, 30),
        ).filter { it.isAfter(now.plusSeconds(5)) }
            .minOf { it.atZone(zone).toInstant().toEpochMilli() }
        val am = ctx.getSystemService(AlarmManager::class.java)
        try {
            if (Scheduler.canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx))
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx))
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx))
        }
    }

    /** Báo thức của [MaintReceiver]: hết tạm tắt thì chỉ hẹn lại chuông (cập nhật thông báo), còn lại chạy việc nền rồi hẹn lại. */
    suspend fun onAlarm(ctx: Context, action: String?) {
        // Bản 1.6: hai phút trước chuông, báo cho Bell Remote (không đụng tới lịch hẹn chuông).
        if (action == vn.chuongthien.app.tuxa.Events.ACTION_SOON) { try { vn.chuongthien.app.tuxa.Events.onSoon(ctx) } catch (_: Exception) {}; return }
        if (action != ACTION_PAUSE_END) run(ctx)
        Scheduler.reschedule(ctx, Scheduler.Mode.PLAIN)
    }

    /** Chạy mọi việc tới hạn; gọi lúc mở app, sau khởi động máy và theo giờ hẹn. */
    /**
     * Tự kiểm tra máy (bản 1.6): từ 7 giờ sáng mỗi ngày một lần; từ 15 giờ hôm trước ngày khóa bắt đầu kiểm thêm một lần nữa.
     * Có việc hỏng thì [Checks.dailyCheck] báo bằng thông báo.
     */
    suspend fun selfCheck(ctx: Context, now: LocalDateTime = LocalDateTime.now()) {
        if (now.hour < 7) return
        val p = Prefs(ctx)
        val day = now.toLocalDate().toEpochDay()
        val eve = now.hour >= 15 && Courses.list(ctx).any { it.state == Courses.UPCOMING && it.first == day + 1 }
        if (eve && p.eveCheckDay != day) { p.eveCheckDay = day; p.lastWarnDay = 0 }
        Checks.dailyCheck(ctx)
    }

    suspend fun run(ctx: Context) = lock.withLock {
        Courses.ensureCopies(ctx)
        Courses.housekeeping(ctx)
        try { vn.chuongthien.app.data.BellOps.fixAutoNames(ctx) } catch (_: Exception) {}
        try { vn.chuongthien.app.data.BellOps.cleanOrphanMusic(ctx) } catch (_: Exception) {}
        fillDurations(ctx)
        try { vn.chuongthien.app.data.AppDb.get(ctx).playPos().deleteOrphans() } catch (_: Exception) {}
        // Mục 23 (bản 1.3.1): tự sao lưu chạy bằng việc nền riêng (WorkManager), ở đây chỉ hẹn việc.
        if (vn.chuongthien.app.data.AutoBackup.due(ctx)) vn.chuongthien.app.data.AutoBackup.schedule(ctx)
        try { selfCheck(ctx) } catch (_: Exception) {}
        if (LocalTime.now() >= LocalTime.of(20, 0)) {
            eveReminders(ctx)
            batteryReminder(ctx)
        }
    }

    /** Thời lượng nhạc chuông có sẵn và nhạc đã thêm mà chưa đọc được. */
    suspend fun fillDurations(ctx: Context) {
        val db = AppDb.get(ctx)
        db.ringtones().all().filter { it.durationMs <= 0 }.forEach { r ->
            val ms = durationOf(ctx, r.uri)
            if (ms > 0) db.ringtones().update(r.copy(durationMs = ms))
        }
    }

    fun durationOf(ctx: Context, uri: String): Long {
        if (uri == vn.chuongthien.app.data.OpenGs.URI) return vn.chuongthien.app.data.OpenGs.MS
        if (vn.chuongthien.app.data.Sealed.isSealed(uri)) return sealedDuration(ctx, uri)
        val u = RingService.uriFor(ctx, uri) ?: return 0
        return playableDuration(ctx, u)?.coerceAtLeast(0) ?: 0
    }

    private fun sealedDuration(ctx: Context, uri: String): Long {
        val m = MediaMetadataRetriever()
        return try {
            vn.chuongthien.app.data.Sealed.source(ctx, uri).use { m.setDataSource(it); m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L }
        } catch (_: Exception) { 0L } finally { try { m.release() } catch (_: Exception) {} }
    }

    /**
     * Thời lượng (mili giây) của file nhạc [u]: đọc từ thông tin file; không có thì mở thử bằng MediaPlayer như lúc phát
     * (mục 24). Trả về null khi file không phát được; 0 khi phát được nhưng không biết thời lượng.
     */
    fun playableDuration(ctx: Context, u: android.net.Uri): Long? {
        val mmr = MediaMetadataRetriever()
        val meta = try {
            mmr.setDataSource(ctx, u)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            0L
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }
        if (meta > 0) return meta
        val mp = android.media.MediaPlayer()
        return try {
            mp.setDataSource(ctx, u)
            mp.prepare()
            mp.duration.toLong().coerceAtLeast(0L)
        } catch (e: Exception) {
            null
        } finally {
            try { mp.release() } catch (_: Exception) {}
        }
    }

    private fun openApp(ctx: Context, code: Int, screen: String? = null): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (screen != null) i.putExtra(EXTRA_SCREEN, screen)
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun notify(ctx: Context, id: Int, title: String, text: String, actions: List<Pair<String, PendingIntent>> = emptyList(), tap: PendingIntent = openApp(ctx, 300)) {
        if (!Scheduler.canNotify(ctx)) return
        val b = NotificationCompat.Builder(ctx, App.CH_REMIND)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
        actions.forEach { (label, pi) -> b.addAction(0, label, pi) }
        ctx.getSystemService(NotificationManager::class.java).notify(id, b.build())
    }

    /** 20:00 hôm trước ngày đầu tiên chuông của khóa kêu (Ngày -1 nếu có, không thì ngày khai giảng). */
    private suspend fun eveReminders(ctx: Context) {
        val db = AppDb.get(ctx)
        val tomorrow = LocalDate.now().plusDays(1)
        db.runs().all().filter { it.remind && !it.remindSent && it.endedAt == 0L }.forEach { r ->
            val prog = Courses.programOf(db, r)
            if (Courses.firstDay(r, prog) != tomorrow.toEpochDay()) return@forEach
            val name = Courses.runLabel(r.name)
            val num = (tomorrow.toEpochDay() - r.startDay).toInt()
            val first = Plan.bellsOn(ctx, tomorrow).firstOrNull()?.first
            val firstText = first?.let { tr(" Chuông đầu tiên: %s %s.", " First bell: %s %s.").format(vn.chuongthien.app.Hours.hm(it.hour, it.minute), it.shownName) }.orEmpty()
            notify(
                ctx, App.NOTIF_REMIND + r.id.toInt() % 1000,
                tr("Mai bắt đầu $name", "$name starts tomorrow"),
                tr(
                    tr("Từ ${Lang.shortDate(tomorrow)} (${Lang.dayName(num)}) chuông chạy theo $name.$firstText Máy cần cắm sạc và kết nối sẵn loa.", "From ${Lang.shortDate(tomorrow)} (${Lang.dayName(num)}) bells follow $name.$firstText The phone should be charging with the speaker connected."),
                    "From ${Lang.shortDate(tomorrow)} (${Lang.dayName(num)}) the bells follow $name.$firstText Keep the phone charging and the speaker connected.",
                ),
                listOf(
                    tr("Kiểm tra máy", "Phone check") to openApp(ctx, 301, "CHECK"),
                    tr("Xem lịch", "View schedule") to openApp(ctx, 302, "SCHEDULE"),
                ),
                openApp(ctx, 302, "SCHEDULE"),
            )
            db.runs().update(r.copy(remindSent = true))
        }
    }

    data class Battery(val pct: Int, val charging: Boolean)

    fun battery(ctx: Context, i: Intent? = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))): Battery {
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val plugged = (i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 100
        return Battery(pct, plugged)
    }

    /** Tối mà pin dưới 30%, chưa cắm sạc, và sáng mai có chuông: nhắc một lần. */
    private suspend fun batteryReminder(ctx: Context) {
        val p = Prefs(ctx)
        val today = LocalDate.now().toEpochDay()
        if (p.lastBatteryWarnDay == today) return
        val b = battery(ctx)
        if (b.charging || b.pct >= 30) return
        val next = Scheduler.computeNext(ctx) ?: return
        if (next.at - System.currentTimeMillis() > 16 * 3600_000L) return
        p.lastBatteryWarnDay = today
        notify(
            ctx, App.NOTIF_BATTERY, tr("Pin còn ${b.pct}%, chưa cắm sạc", "Battery at ${b.pct}%, not charging"),
            tr(
                tr("Cần cắm sạc qua đêm để chuông ${Scheduler.hhmm(next.at)} ${next.bell?.shownName.orEmpty()} không bị lỡ.", "Charge overnight so the ${Scheduler.hhmm(next.at)} ${next.bell?.shownName.orEmpty()} bell is not missed."),
                "Charge the phone overnight so the ${Scheduler.hhmm(next.at)} ${next.bell?.shownName.orEmpty()} bell is not missed.",
            ),
        )
    }

    /** Sau khi một chuông kêu: nếu đó là chuông cuối của khóa thì báo khóa đã kết thúc. */
    suspend fun afterBell(ctx: Context, at: Long, bellId: Long, next: Scheduler.Next?) {
        val db = AppDb.get(ctx)
        val date = Plan.dateOf(at)
        val plan = Plan.of(ctx, date)
        if (plan.shared) {
            // Mục 6 (bản 1.3.1): ngày chung hai khóa. Chuông cuối của khóa trước kêu xong thì khóa sau kêu tiếp ngay trong
            // ngày, không báo "khóa đã kết thúc" (không về Chế độ mặc định); chỉ đánh dấu để không báo lại.
            val s = plan.slots[0]
            val last = db.bells().day(s.day.program.id, s.day.day).filter { it.enabled && s.has(it) }
                .maxWithOrNull(compareBy({ it.hour }, { it.minute }, { it.id }))
            if (last?.id == bellId) s.day.run?.let { r -> db.runs().get(r.id)?.let { db.runs().update(it.copy(endNotified = true)) } }
            return
        }
        val run = plan.main.run ?: return
        val lastDay = date.toEpochDay() == Courses.lastDay(run, plan.main.program)
        if (run.endNotified || (!lastDay && plan.slots.size < 2)) return
        val courseBells = plan.slots[0].let { s -> db.bells().day(s.day.program.id, s.day.day).filter { it.enabled && s.has(it) } }
        val last = courseBells.maxWithOrNull(compareBy({ it.hour }, { it.minute }, { it.id })) ?: return
        if (last.id != bellId) return
        db.runs().get(run.id)?.let { db.runs().update(it.copy(endNotified = true)) }
        val nextText = next?.bell?.let { tr(" Chuông kế tiếp: ", " Next bell: ") + "${Scheduler.hhmm(next.at)} ${it.shownName}." }.orEmpty()
        val def = Plan.defaultProgram(ctx)
        val text = when {
            lastDay && plan.slots.size < 2 && def != null -> tr(
                tr("Không còn chuông nào trong ngày. Từ sáng mai chuông chạy theo Chế độ mặc định: ${def.label}.$nextText", "No more bells today. From tomorrow morning bells follow the default mode: ${def.label}.$nextText"),
                "No more bells today. From tomorrow morning the bells follow the default mode: ${def.label}.$nextText",
            )
            lastDay && plan.slots.size < 2 -> tr(
                tr("Không còn chuông nào trong ngày. Chưa chọn Chế độ mặc định nên từ mai không có chuông nào kêu.", "No more bells today. No default mode is set, so no bells will ring from tomorrow."),
                "No more bells today. No default mode is chosen, so no bells will ring from tomorrow.",
            )
            else -> {
                val rest = plan.rest ?: return
                if (rest.none) tr("Chưa chọn Chế độ mặc định nên không còn chuông nào kêu.", "No default mode is chosen, so no more bells will ring.")
                else tr("Chuông đã về Chế độ mặc định: ", "The bells are back to the default mode: ") + rest.label + "." + nextText
            }
        }
        notify(ctx, App.NOTIF_END, tr("${Courses.runLabel(run.name)} đã kết thúc", "${Courses.runLabel(run.name)} has ended"), text)
    }
}

class MaintReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        val action = intent.action
        Scheduler.scope.launch {
            try {
                Maint.onAlarm(app, action)
            } finally {
                pending.finish()
            }
        }
    }
}
