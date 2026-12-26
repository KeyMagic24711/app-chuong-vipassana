package vn.chuongthien.app.alarm

import vn.chuongthien.app.tr
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.chuongthien.app.App
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.R
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.Effects
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.ui.MainActivity
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

object Scheduler {
    const val ACTION_RING = "vn.chuongthien.app.action.RING"
    const val EXTRA_BELL_ID = "bellId"
    const val EXTRA_AT = "at"
    const val EXTRA_DAY = "day"
    const val EXTRA_TITLE = "title"
    const val TEST_BELL_ID = -1L
    /** Mã PendingIntent của nút "Bật lại chuông" trên thông báo (riêng, không trùng [Checks.REQ_WARN]). */
    const val REQ_RESUME = 103
    val TEST_NAME get() = tr("Thử chuông sau 2 phút", "Test a bell in 2 minutes")

    /** Việc nền (hẹn lại chuông…): lỗi bất ngờ chỉ ghi log, không làm sập app; lần hẹn sau (mở app, khởi động máy, đổi giờ, chuông kêu) sẽ thử lại. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, e -> android.util.Log.w("Scheduler", "Việc nền lỗi", e) })
    private val lock = Mutex()

    data class Next(
        val at: Long,
        val bell: Bell?,
        val plan: String = "",
        /** Ngày (epochDay) của lần kêu, để tính bài đổi theo ngày */
        val day: Long = 0,
        /** Khóa thiền (id lịch khai giảng) nếu chuông thuộc khóa */
        val runId: Long = 0,
        val paused: Boolean = false,
    ) {
    }

    fun hhmm(t: Long): String = vn.chuongthien.app.Hours.format("HH:mm").format(Date(t))
    fun dayText(t: Long): String = SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(t))

    private fun dateOf(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Thời lượng nhạc chuông (mili giây) theo id. */
    suspend fun durations(ctx: Context): (Long) -> Long {
        val m = AppDb.get(ctx).ringtones().all().associate { it.id to it.durationMs }
        return { m[it] ?: 0L }
    }

    /** Giờ bắt đầu thật của chuông (chuông "Kết thúc lúc" bắt đầu sớm hơn giờ chuông). */
    fun startOf(date: LocalDate, b: Bell, dur: (Long) -> Long, courseDay: Int? = null): Long {
        val zone = ZoneId.systemDefault()
        val ext = Ext.parse(b.parts)
        val ms = if (ext == null) (b.hour * 3600L + b.minute * 60L) * 1000L
        else Timeline.of(b, ext, dur, date.toEpochDay(), courseDay = courseDay).startMs
        return date.atStartOfDay(zone).toInstant().toEpochMilli() + ms
    }

    /** Các chuông kêu trong ngày [date], theo chương trình chạy ngày đó (kể cả chuông đang tạm tắt). */
    suspend fun onDate(ctx: Context, date: LocalDate, dur: (Long) -> Long): List<Next> {
        val p = Prefs(ctx)
        return Plan.bellsOn(ctx, date).map { (b, d) ->
            val at = startOf(date, b, dur, d.program.num(b.day))
            Next(at, b, d.title, date.toEpochDay(), d.run?.id ?: 0, p.paused(at))
        }
    }

    /** Mọi lần kêu trong khoảng (from, to]. */
    private suspend fun occurrences(ctx: Context, from: Long, to: Long): List<Next> {
        val dur = durations(ctx)
        val out = mutableListOf<Next>()
        var d = dateOf(from)
        val last = dateOf(to)
        while (!d.isAfter(last)) {
            out += onDate(ctx, d, dur).filter { it.at > from && it.at <= to }
            d = d.plusDays(1)
        }
        return out.sortedBy { it.at }
    }

    /** Chuông trùng giây với chuông vừa kêu mà chưa tới lượt chỉ còn được hẹn trong chừng ấy (quá thì ghi là lỡ). */
    const val TIE_WINDOW = 10 * 60_000L

    /**
     * Rà soát 17/12/2026, mục 7 (anh chốt): hai chuông bắt đầu trùng đúng giây thì cả hai đều được tính. Chuông vừa kêu là
     * ([Prefs.firedAt], [Prefs.firedBell]); chuông cùng giây có id lớn hơn là chuông kế tiếp (hẹn ngay, cắt chuông trước
     * như hai chuông chồng giờ, Lịch sử ghi rõ bị cắt).
     */
    private fun tieAfter(p: Prefs, n: Next, after: Long): Boolean {
        val f = p.firedAt
        return f > 0 && n.at == f && f <= after && after - f < TIE_WINDOW && (n.bell?.id ?: 0L) > p.firedBell
    }

    /** Chuông kế tiếp sẽ thật sự kêu (bỏ qua chuông trong lúc tạm tắt). */
    suspend fun computeNext(ctx: Context, after: Long = System.currentTimeMillis(), includePaused: Boolean = false): Next? {
        val dur = durations(ctx)
        val p = Prefs(ctx)
        var best: Next? = null
        // Chuông trùng giây đang chờ có thể thuộc hôm trước (vừa qua 0 giờ).
        var d = dateOf(if (p.firedAt in (after - TIE_WINDOW + 1)..after) p.firedAt else after)
        for (i in 0..14) {
            best = onDate(ctx, d, dur).filter { (it.at > after || tieAfter(p, it, after)) && (includePaused || !it.paused) }
                .minWithOrNull(compareBy<Next> { it.at }.thenBy { it.bell?.id ?: 0L })
            if (best != null) break
            d = d.plusDays(1)
        }
        val test = Prefs(ctx).testAt
        if (test > after && (best == null || test < best.at)) best = Next(test, null)
        return best
    }

    /** Các lần kêu từ [from] tới [to] (để hiện chuông sẽ bị bỏ khi tạm tắt). */
    suspend fun between(ctx: Context, from: Long, to: Long): List<Next> = occurrences(ctx, from, to)

    enum class Mode {
        /** Chỉ hẹn lại, không đụng tới sổ chuông lỡ */
        PLAIN,
        /** Vừa mở app: ghi ngay chuông đã lỡ để màn Hôm nay báo (1.6d, D5), trừ chuông mới tới giờ chưa đầy [OPEN_GRACE] */
        OPEN,
        /** Người dùng vừa sửa chuông: các chuông trước giờ này không tính là lỡ */
        EDITED,
        /** Sau khởi động máy hoặc đổi giờ: ghi những chuông đã lỡ */
        SYSTEM,
    }

    fun rescheduleAsync(ctx: Context, detectMissed: Boolean) =
        rescheduleAsync(ctx, if (detectMissed) Mode.SYSTEM else Mode.PLAIN)

    fun rescheduleAsync(ctx: Context, mode: Mode) {
        val app = ctx.applicationContext
        scope.launch { reschedule(app, mode) }
    }

    suspend fun reschedule(ctx: Context, mode: Mode): Unit = lock.withLock {
        // Bản 1.4 (lớp tác động): Bell Remote sửa bản dữ liệu của một máy chuông, không hẹn báo thức hay ghi chuông lỡ
        // trên điện thoại; chỉ đánh dấu có thay đổi chưa gửi.
        if (BuildConfig.REMOTE) { Effects.edited(ctx); return@withLock }
        startedCopies(ctx)
        val p = Prefs(ctx)
        val now = System.currentTimeMillis()
        when (mode) {
            Mode.EDITED -> {
                // Mục 10 (bản 1.3.1): chuông đã hẹn tới giờ mà chưa kêu (máy cho chạy trễ) thì ghi là lỡ trước khi bỏ qua
                // các chuông trước giờ này; hẹn lại sẽ thay báo thức của nó nên nó không còn kêu nữa.
                recordArmedMissed(ctx, now)
                p.lastCheckedAt = now
            }
            Mode.SYSTEM -> recordMissedUpTo(ctx, now)
            Mode.OPEN -> {
                recordMissedUpTo(ctx, now - OPEN_GRACE)
                // Chuông vừa tới giờ có thể đang được hệ thống giao tới: để nguyên báo thức của nó, hết khoảng đó mới xét lại.
                val app = ctx.applicationContext
                if (p.armedAt in (now - OPEN_GRACE + 1)..now && p.lastCheckedAt < p.armedAt) {
                    scope.launch { kotlinx.coroutines.delay(OPEN_GRACE + 1000); reschedule(app, Mode.OPEN) }
                    return@withLock
                }
            }
            Mode.PLAIN -> if (p.lastCheckedAt == 0L) p.lastCheckedAt = now
        }
        schedule(ctx, computeNext(ctx, now))
        // Bản 1.4: sửa tại chỗ thì gửi gói dữ liệu mới cho Bell Remote sau ít giây (việc nền, không chờ, lỗi bỏ qua).
        if (mode == Mode.EDITED) vn.chuongthien.app.tuxa.Wake.now(ctx, 10_000)
    }

    /** Mở app khi chuông mới tới giờ chừng này thì chưa vội ghi là lỡ. */
    const val OPEN_GRACE = 60_000L

    /** Báo thức tới trễ quá chừng này so với giờ bắt đầu chuông thì không kêu nữa, bỏ cả bài phát thêm (1.6d, D2). */
    const val TOO_LATE = 10 * 60_000L

    fun tooLate(bellId: Long, at: Long, now: Long = System.currentTimeMillis()) = bellId != TEST_BELL_ID && now - at > TOO_LATE

    /** Chuông [bellId] lúc [at] được giao tới quá trễ: ghi là lỡ kèm số phút trễ, báo Bell Remote, rồi hẹn chuông kế tiếp. */
    suspend fun onTooLate(ctx: Context, at: Long, bellId: Long) = lock.withLock {
        startedCopies(ctx)
        val now = System.currentTimeMillis()
        val p = Prefs(ctx)
        recordMissedUpTo(ctx, at, late = (now - at) / 60_000)
        if (p.firedAt <= at) { p.firedAt = at; p.firedBell = Long.MAX_VALUE }
        val next = computeNext(ctx, now)
        schedule(ctx, next)
        if (bellId > 0) Maint.afterBell(ctx, at, bellId, next)
        vn.chuongthien.app.tuxa.Wake.now(ctx)
    }

    /** Gọi khi chuông lúc [at] kêu: ghi các chuông bị lỡ trước đó rồi hẹn chuông kế tiếp. */
    suspend fun onFired(ctx: Context, at: Long, bellId: Long = 0) = lock.withLock {
        startedCopies(ctx)
        recordMissedUpTo(ctx, at - 1)
        val p = Prefs(ctx)
        if (p.lastCheckedAt < at) p.lastCheckedAt = at
        if (bellId > 0 && (at > p.firedAt || (at == p.firedAt && bellId > p.firedBell))) { p.firedAt = at; p.firedBell = bellId }
        val next = computeNext(ctx, maxOf(at, System.currentTimeMillis()))
        schedule(ctx, next)
        if (bellId > 0) Maint.afterBell(ctx, at, bellId, next)
    }

    /**
     * Khóa vừa đến ngày (qua nửa đêm, khởi động lại, đổi giờ) mà chưa có bản chạy riêng thì tạo ngay trước khi hẹn chuông,
     * không chờ việc nền 0 giờ: nếu không, chuông hẹn theo chương trình gốc và sửa chuông ở Hôm nay sẽ sửa luôn chương trình gốc.
     */
    private suspend fun startedCopies(ctx: Context) {
        try { Courses.ensureCopies(ctx) } catch (e: Exception) { android.util.Log.w("Scheduler", "Không tạo được bản chạy riêng", e) }
    }

    /** [late] > 0: chuông lúc [to] được máy giao tới trễ chừng ấy phút. */
    private suspend fun recordMissedUpTo(ctx: Context, to: Long, late: Long = 0) {
        val p = Prefs(ctx)
        val db = AppDb.get(ctx)
        val now = System.currentTimeMillis()
        var from = p.lastCheckedAt
        if (from == 0L) from = to
        from = maxOf(from, to - 24 * 3600_000L)
        val bootAt = now - SystemClock.elapsedRealtime()
        // Chuông trùng giây với chuông đã kêu mà quá lâu chưa kêu (máy tắt...): cũng ghi là lỡ, rồi thôi chờ (mục 7).
        val f = p.firedAt
        val ties = if (f > 0 && f in from..to && to - f >= TIE_WINDOW && p.firedBell < Long.MAX_VALUE)
            onDate(ctx, dateOf(f), durations(ctx)).filter { it.at == f && (it.bell?.id ?: 0L) > p.firedBell }.also { p.firedBell = Long.MAX_VALUE }
        else emptyList()
        if (to > from || ties.isNotEmpty()) {
            (ties + if (to > from) occurrences(ctx, from, to) else emptyList()).forEach { n ->
                val b = n.bell ?: return@forEach
                if (n.paused) db.history().insert(HistoryEntry(bellId = b.id, bellName = b.name, scheduledAt = n.at, status = "off", detail = vn.chuongthien.app.both { tr("Đang tạm tắt chuông", "Bells paused") }))
                else {
                    val why = vn.chuongthien.app.both { if (late > 0 && n.at == to) tr("Máy gọi app trễ %d phút nên chuông không kêu", "The phone woke the app %d min late, so the bell did not ring").format(late) else missedReason(n.at, bootAt) }
                    db.history().insert(HistoryEntry(bellId = b.id, bellName = b.name, scheduledAt = n.at, status = "missed", detail = why))
                    vn.chuongthien.app.tuxa.Events.missed(ctx, n.at, b.name, why, b.id)
                }
            }
        }
        val test = p.testAt
        if (test in 1..to) {
            db.history().insert(HistoryEntry(bellName = vn.chuongthien.app.both { TEST_NAME }, scheduledAt = test, status = "missed", detail = vn.chuongthien.app.both { missedReason(test, bootAt) }))
            p.testAt = 0
        }
        if (to > p.lastCheckedAt) p.lastCheckedAt = to
        if (p.pauseUntil in 1..to) { p.pauseUntil = 0; p.pauseFrom = 0 }
        db.history().deleteBefore(now - 30L * 24 * 3600_000L)
    }

    /** Chuông đang hẹn ([Prefs.armedAt]) đã qua giờ mà chưa kêu (chưa tới [Prefs.lastCheckedAt]): ghi Lịch sử "Bị lỡ". */
    private suspend fun recordArmedMissed(ctx: Context, now: Long) {
        val p = Prefs(ctx)
        val at = p.armedAt
        if (at <= 0 || at >= now || at <= p.lastCheckedAt || p.paused(at)) return
        val name = p.armedName
        p.armedAt = 0
        if (name.isEmpty()) return
        val bootAt = now - SystemClock.elapsedRealtime()
        val why = vn.chuongthien.app.both { missedReason(at, bootAt) }
        AppDb.get(ctx).history().insert(HistoryEntry(bellId = p.armedBell.takeIf { it > 0 }, bellName = name, scheduledAt = at, status = "missed", detail = why))
        vn.chuongthien.app.tuxa.Events.missed(ctx, at, name, why, p.armedBell)
    }

    private fun missedReason(t: Long, bootAt: Long): String =
        if (t < bootAt) tr("Máy tắt nguồn hoặc khởi động lại, mở lại lúc ${hhmm(bootAt)}", "Phone was off or restarted, back on at ${hhmm(bootAt)}")
        else tr("Máy không cho app chạy đúng giờ", "The phone does not let the app run on time")

    private fun ringIntent(ctx: Context, next: Next?): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_RING)
        if (next != null) {
            i.putExtra(EXTRA_BELL_ID, next.bell?.id ?: TEST_BELL_ID)
            i.putExtra(EXTRA_AT, next.at)
            i.putExtra(EXTRA_DAY, next.day)
            i.putExtra(EXTRA_TITLE, next.plan)
        }
        return PendingIntent.getBroadcast(ctx, 100, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun canExact(ctx: Context): Boolean {
        val am = ctx.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    }

    private fun schedule(ctx: Context, next: Next?) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = ringIntent(ctx, next)
        Prefs(ctx).let { it.armedAt = next?.takeIf { n -> n.bell != null }?.at ?: 0L; it.armedName = next?.bell?.name.orEmpty(); it.armedBell = next?.bell?.id ?: 0L }
        if (next == null) {
            am.cancel(pi)
        } else {
            val show = PendingIntent.getActivity(
                ctx, 101, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (canExact(ctx)) am.setAlarmClock(AlarmManager.AlarmClockInfo(next.at, show), pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, pi)
            } catch (e: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, pi)
            }
        }
        postStatus(ctx, next)
        vn.chuongthien.app.tuxa.Events.scheduleSoon(ctx, next?.takeIf { it.bell != null }?.at)
        Maint.schedule(ctx)
        Maint.schedulePauseEnd(ctx)
    }

    fun canNotify(ctx: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            ctx.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    /** Thông báo cố định: chuông kế tiếp và loa sẽ phát. */
    fun postStatus(ctx: Context, next: Next?) {
        if (!canNotify(ctx)) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val title: String
        val text: String
        if (next == null) {
            title = tr("Chưa có chuông nào được bật", "No bells are turned on")
            text = tr("Mở app để thêm chuông", "Open the app to add bells")
        } else {
            val today = LocalDate.now()
            val day = Instant.ofEpochMilli(next.at).atZone(ZoneId.systemDefault()).toLocalDate()
            val whenText = when (day) {
                today -> hhmm(next.at)
                today.plusDays(1) -> tr("${hhmm(next.at)} ngày mai", "${hhmm(next.at)} tomorrow")
                else -> tr("${hhmm(next.at)} ngày ${dayText(next.at)}", "${hhmm(next.at)} on ${dayText(next.at)}")
            }
            title = tr("Chuông kế tiếp $whenText · ${next.bell?.name ?: TEST_NAME}", "Next bell $whenText · ${next.bell?.name ?: TEST_NAME}")
            val p = Prefs(ctx)
            val target = Output.pick(ctx, p.externalOnly)
            val out = when {
                target.external -> tr("Sẽ phát qua ${target.label}", "Will play through ${target.label}")
                // Rà soát thu5, B7: có thể là tai nghe dây chứ không chỉ loa Bluetooth.
                p.externalOnly -> tr("Chưa có tai nghe hay loa Bluetooth. Chuông sẽ kêu ở loa điện thoại.", "No headphones or Bluetooth speaker. The bell will ring on the phone speaker.")
                else -> tr("Sẽ phát ở loa điện thoại", "Will play on the phone speaker")
            }
            val pause = if (p.held(System.currentTimeMillis())) tr("Đang tạm tắt chuông", "Bells are paused") + "\n" else Prefs(ctx).pauseUntil.takeIf { it > System.currentTimeMillis() }
                ?.let { tr("Đang tạm tắt chuông đến ", "Bells paused until ") + hhmm(it) + (if (dateOf(it) != today) tr(" ngày ", " on ") + dayText(it) else "") + "\n" }.orEmpty()
            text = pause + (if (next.plan.isNotEmpty()) "${next.plan}\n$out" else out)
        }
        val open = PendingIntent.getActivity(
            ctx, 102, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val b = NotificationCompat.Builder(ctx, App.CH_STATUS)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        // Đang tạm tắt: nút "Bật lại chuông" mở màn Hôm nay để hỏi lại (mockup M8b; mật khẩu hỏi trong app như nút Bật lại).
        if (Prefs(ctx).pauseUntil > System.currentTimeMillis()) {
            val resume = PendingIntent.getActivity(
                ctx, REQ_RESUME,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(Maint.EXTRA_SCREEN, Maint.SCREEN_RESUME),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            b.addAction(0, tr("Bật lại chuông", "Resume bells"), resume)
        }
        val n: Notification = b.build()
        nm.notify(App.NOTIF_STATUS, n)
    }
}
