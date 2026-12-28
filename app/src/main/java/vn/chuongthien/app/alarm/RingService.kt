package vn.chuongthien.app.alarm

import vn.chuongthien.app.tr
import vn.chuongthien.app.both
import vn.chuongthien.app.shown
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.chuongthien.app.App
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.R
import androidx.core.content.ContextCompat
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Timeline
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.dps
import vn.chuongthien.app.ui.RingActivity
import java.io.File

/** Phát chuông: chọn loa, đặt âm lượng, sáng màn hình, ghi Lịch sử chuông. */
class RingService : Service() {

    data class RingState(
        val title: String,
        val at: Long,
        val output: String,
        val preview: Boolean,
        val warning: String? = null,
        /** "Ngày 3 · Khoá 10 ngày" */
        val plan: String = "",
        /** Bài đang phát */
        val track: String = "",
        val startedAt: Long = 0,
        /** Giờ tự tắt (phát hết bài cuối); 0 là chưa biết */
        val autoOffAt: Long = 0,
        /** Đang im lặng chờ tới giờ phần sau */
        val waitingUntil: Long = 0,
        /** Chạy thử nhanh: "3/14" */
        val quick: String = "",
        /** Chuông của chương trình Thiền chung: màn chuông có thanh tua */
        val groupSit: Boolean = false,
        /** Luồng âm thanh và mức thật máy đang để, ví dụ "Báo thức · 12/15", để tự kiểm tra trên máy. */
        val audio: String = "",
    )

    companion object {
        /** Luồng âm thanh để kêu: loa điện thoại luôn báo thức; tai nghe/loa ngoài là nhạc, trừ khi Quản trị chọn kênh báo thức. */
        fun streamFor(external: Boolean, externalAlarm: Boolean): Int =
            if (!external || externalAlarm) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC

        const val ACTION_RING = "vn.chuongthien.app.action.RING_NOW"
        const val ACTION_PREVIEW = "vn.chuongthien.app.action.PREVIEW"
        /** Bản 1.6: Đánh chuông ngay, Đánh bù (cũng là lệnh đánh chuông từ Bell Remote): kêu như chuông thật, có ghi Lịch sử. */
        const val ACTION_NOW = "vn.chuongthien.app.action.NOW"
        const val ACTION_STOP = "vn.chuongthien.app.action.STOP"
        const val ACTION_QUICK = "vn.chuongthien.app.action.QUICK"

        /** Lịch sử: chuông bị máy tắt giữa chừng (mục 21). */
        const val INTERRUPTED = "interrupted"

        fun interruptedNote(): String = both { tr("Máy tự tắt app khi chuông đang kêu, âm lượng đã trả lại như cũ", "The phone closed the app while the bell was ringing; the volume was set back") }

        /** Báo Bell Remote chuông theo lịch bị máy tắt giữa chừng (1.6d, E2). */
        private fun tellCut(app: Context, at: Long, name: String, bell: Long) {
            if (bell <= 0) return
            vn.chuongthien.app.tuxa.Events.missed(app, at, name, interruptedNote(), bell, cut = true)
            vn.chuongthien.app.tuxa.Wake.now(app)
        }

        /** Chuông thật đang kêu thì báo cho người vừa bấm rồi thôi, không để nút bấm im lặng (1.6d, E5). */
        fun busy(ctx: Context): Boolean = ringing.also { if (it) toast(ctx, tr("Đang có chuông kêu", "A bell is ringing")) }

        private fun toast(ctx: Context, t: String) = android.widget.Toast.makeText(ctx.applicationContext, t, android.widget.Toast.LENGTH_SHORT).show()

        /** Chuông [bellId] còn và đang bật (mục 11). */
        suspend fun ringable(ctx: Context, bellId: Long): Boolean = AppDb.get(ctx).bells().get(bellId)?.enabled == true

        /**
         * Mục 21 (bản 1.3.1): lần chạy trước app bị máy tắt hẳn khi chuông đang kêu (không kịp chạy [finish]): trả lại âm lượng
         * và Không làm phiền, ghi Lịch sử "Bị ngắt". Gọi lúc mở app và khi dịch vụ chuông chạy lại (lúc đó không có chuông nào đang kêu).
         */
        fun recover(ctx: Context) {
            if (current?.active == true) return
            val p = Prefs(ctx)
            val vols = p.volRestore
            if (vols.isNotEmpty()) {
                val am = ctx.getSystemService(AudioManager::class.java)
                vols.split(",").forEach { e ->
                    val (stream, v) = e.split(":").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 } ?: return@forEach
                    try { am.setStreamVolume(stream, v, 0) } catch (_: Exception) {}
                }
                p.volRestore = ""
            }
            Dnd.restore(ctx)
            val name = p.ringingName
            val at = p.ringingAt
            val bell = p.ringingBell
            if (name.isNotEmpty() || at != 0L) {
                p.ringingName = ""; p.ringingAt = 0; p.ringingBell = 0
                val app = ctx.applicationContext
                Scheduler.scope.launch {
                    AppDb.get(app).history().insert(HistoryEntry(bellName = name, scheduledAt = at, status = INTERRUPTED, detail = interruptedNote(), bellId = bell.takeIf { it > 0 }))
                    tellCut(app, at, name, bell)
                }
            }
        }
        const val EXTRA_RINGTONE_ID = "ringtoneId"
        const val EXTRA_RINGTONE_IDS = "ringtoneIds"
        const val QUICK_MS = 5000L
        const val FALLBACK_URI = "raw:bell_1"
        private const val GONE = "gone"

        private val _state = MutableStateFlow<RingState?>(null)
        val state: StateFlow<RingState?> = _state

        fun stop(ctx: Context) {
            // Bản 1.4: Bell Remote không có dịch vụ chuông (đã gỡ khỏi manifest), không có gì để dừng tại chỗ.
            if (BuildConfig.REMOTE) return
            ctx.startService(Intent(ctx, RingService::class.java).setAction(ACTION_STOP))
        }

        /**
         * Phát thử các bài nối tiếp nhau (không chờ giờ). Có [title] thì màn hiện như chuông thật (tên, giờ [at], chương trình [plan]).
         * Phát thử không ghi Lịch sử chuông, không đổi lịch hẹn, không đụng Tạm tắt.
         */
        fun preview(ctx: Context, ids: List<Long>, title: String = "", at: Long = 0, plan: String = "", groupSit: Boolean = false, whole: Timeline.Whole? = null) {
            if (BuildConfig.REMOTE) { vn.chuongthien.app.data.Effects.remotePreview?.invoke(ctx, ids); return }
            if (busy(ctx)) return
            val i = Intent(ctx, RingService::class.java).setAction(ACTION_PREVIEW).putExtra(EXTRA_RINGTONE_IDS, ids.toLongArray())
                .putExtra(Scheduler.EXTRA_TITLE, plan).putExtra(EXTRA_NAME, title).putExtra(Scheduler.EXTRA_AT, at)
                .putExtra(EXTRA_GROUP_SIT, groupSit)
            if (whole != null && whole.rel.size == ids.size) i.putExtra(EXTRA_REL, whole.rel.toLongArray()).putExtra(EXTRA_DUR, whole.dur.toLongArray()).putExtra(EXTRA_MAIN, whole.main)
            ctx.startService(i)
        }

        /**
         * Nút Phát thử của một chuông: phát như chuông thật và mở đúng màn chuông đang kêu.
         * Gọi khi app đang mở nên mở thẳng màn được, không cần quyền hiện đè.
         */
        fun previewWithScreen(ctx: Context, ids: List<Long>, title: String, at: Long, plan: String, groupSit: Boolean = false, whole: Timeline.Whole? = null) {
            if (!BuildConfig.REMOTE && busy(ctx)) return
            preview(ctx, ids, title, at, plan, groupSit, whole)
            // Bản 1.4: Bell Remote không có màn chuông đang kêu; mở sẽ văng app.
            if (BuildConfig.REMOTE) return
            val i = Intent(ctx, vn.chuongthien.app.ui.RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (ctx !is android.app.Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        }

        /** Đánh ngay các bài [ids] nối tiếp nhau (chuông có Cài đặt mở rộng thì kèm [whole]). [note]: ghi thêm vào Lịch sử. */
        fun ringNow(ctx: Context, ids: List<Long>, title: String, note: String = "", whole: Timeline.Whole? = null, bellId: Long = 0) {
            if (BuildConfig.REMOTE) return
            if (vn.chuongthien.app.data.Prefs(ctx).held(System.currentTimeMillis())) {
                toast(ctx, tr("Đang tạm tắt chuông", "Bells are paused"))
                return
            }
            if (busy(ctx)) return
            val i = Intent(ctx, RingService::class.java).setAction(ACTION_NOW).putExtra(EXTRA_RINGTONE_IDS, ids.toLongArray())
                .putExtra(EXTRA_NAME, title).putExtra(EXTRA_NOTE, note).putExtra(Scheduler.EXTRA_BELL_ID, bellId)
            if (whole != null && whole.rel.size == ids.size) i.putExtra(EXTRA_REL, whole.rel.toLongArray()).putExtra(EXTRA_DUR, whole.dur.toLongArray()).putExtra(EXTRA_MAIN, whole.main)
            ContextCompat.startForegroundService(ctx, i)
        }

        const val EXTRA_NOTE = "note"

        /** Đổi âm lượng khi chuông đang kêu (Bell Remote bấm Nhỏ lại, To lên): chuông đang phát đổi theo ngay. */
        fun applyVolume() {
            val s = current ?: return
            s.handler.post { if (s.active) s.savedVolumes.keys.toList().forEach { s.setVolume(it) } }
        }

        /** Chuông thật (không phải phát thử) đang kêu. */
        val ringing: Boolean get() = current?.let { it.active && !it.preview } == true

        const val EXTRA_NAME = "name"

        /** Phát thử chuông có Cài đặt mở rộng: chỗ bắt đầu và độ dài từng bài trong bộ (như [Timeline.Whole]), để phát như chuông thật. */
        const val EXTRA_REL = "rel"
        const val EXTRA_DUR = "dur"
        const val EXTRA_MAIN = "main"

        /** Chương trình của chuông phát thử là Thiền chung: màn chuông hiện thanh tua thay vì đếm ngược. */
        const val EXTRA_GROUP_SIT = "groupSit"

        const val EXTRA_PROGRAM = "program"

        /**
         * Chạy thử nhanh: phát lần lượt mọi chuông đang bật của một ngày, mỗi chuông 5 giây, đúng loa. Chuông thật đang kêu thì không chạy.
         * [programId] > 0: Ngày [day] của chương trình đó; ngược lại [day] là ngày (epochDay) theo lịch.
         */
        fun quickTest(ctx: Context, programId: Long, day: Long) {
            if (busy(ctx)) return
            ContextCompat.startForegroundService(
                ctx, Intent(ctx, RingService::class.java).setAction(ACTION_QUICK)
                    .putExtra(EXTRA_PROGRAM, programId).putExtra(Scheduler.EXTRA_DAY, day)
            )
        }

        fun recordFailure(ctx: Context, bellId: Long, at: Long, detail: String) {
            Scheduler.scope.launch {
                val db = AppDb.get(ctx)
                val name = if (bellId == Scheduler.TEST_BELL_ID) both { Scheduler.TEST_NAME } else db.bells().get(bellId)?.name ?: both { tr("Chuông", "Bell") }
                db.history().insert(HistoryEntry(bellId = bellId.takeIf { it > 0 }, bellName = name, scheduledAt = at, status = "failed", detail = detail))
                if (bellId > 0) { vn.chuongthien.app.tuxa.Events.missed(ctx, at, name, detail, bellId); vn.chuongthien.app.tuxa.Wake.now(ctx) }
            }
        }

        fun uriFor(ctx: Context, uri: String): Uri? = when {
            uri.startsWith("raw:") -> {
                val id = ctx.resources.getIdentifier(uri.removePrefix("raw:"), "raw", ctx.packageName)
                if (id == 0) null else Uri.parse("android.resource://${ctx.packageName}/$id")
            }
            uri.startsWith("file:") -> {
                val f = File(musicDir(ctx), uri.removePrefix("file:"))
                if (f.exists()) Uri.fromFile(f) else null
            }
            else -> null
        }

        @Volatile private var current: RingService? = null

        /**
         * Vị trí và độ dài (mili giây); null khi không phát. Chuông kết hợp: tính cả bộ như một file, gồm khoảng lặng
         * (bản 1.2, việc 19). Gọi trên luồng chính.
         */
        fun progress(): Pair<Int, Int>? {
            val s = current ?: return null
            s.wholeProgress()?.let { return it }
            return s.player?.let { p ->
                try { p.currentPosition to p.duration } catch (_: IllegalStateException) { null }
            }
        }

        /** Tua tới [ms] (thanh thời gian khi phát). Chuông kết hợp: [ms] tính trên cả bộ, chỉ đổi lần kêu này. */
        fun seekTo(ms: Int) {
            val s = current ?: return
            if (s.whole != null) { s.seekWhole(ms.toLong()); return }
            s.player?.let { p -> try { p.seekTo(ms) } catch (_: IllegalStateException) {} }
        }

        fun musicDir(ctx: Context): File = File(ctx.dps().filesDir, "nhac").apply { mkdirs() }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var am: AudioManager
    private var wakeLock: PowerManager.WakeLock? = null

    // Phiên đang kêu
    private var player: MediaPlayer? = null
    private var session = 0
    private var active = false
    private var preview = false
    private var bellName = ""
    private var scheduledAt = 0L
    /** Chuông đang kêu, để Lịch sử biết dòng này của chuông nào; 0 là không phải chuông theo lịch. */
    private var ringBellId = 0L
    private var outputLabel = ""
    private var device: AudioDeviceInfo? = null
    private val details = mutableListOf<String>()
    private var planTitle = ""
    private var startedAt = 0L

    /** Một bài trong hàng chờ: [at] > 0 là giờ phải bắt đầu (chờ im lặng nếu còn sớm), [maxMs] > 0 là cắt sau chừng ấy. */
    private data class Item(val uri: String, val name: String, val at: Long = 0, val maxMs: Long = 0, val fallback: Boolean = true,
        /** Bài phát thêm: không phát được thì bỏ qua, không đánh chuông thay (1.6d, D1). */ val extra: Boolean = false)
    private var queue: List<Item> = emptyList()
    private var pos = 0
    private var quickTotal = 0
    private var playedAny = false
    private var waitingUntil = 0L
    private var autoOffAt = 0L
    private var groupSit = false

    /** Chuông có Cài đặt mở rộng (cả lúc phát thử): cả bộ như một file; null với chuông một bài, chạy thử nhanh. */
    private var whole: Timeline.Whole? = null

    /** Tua làm cả bộ dời đi bấy nhiêu mili giây (chỉ lần kêu này): giờ phát thật của mỗi bài là [Item.at] + [shift]. */
    private var shift = 0L

    private fun wholeProgress(): Pair<Int, Int>? {
        val w = whole ?: return null
        if (queue.isEmpty()) return null
        val i = pos.coerceIn(0, queue.lastIndex)
        val p = player
        val played = if (p != null && waitingUntil == 0L) {
            try { p.currentPosition.toLong() } catch (_: IllegalStateException) { 0L }
        } else null
        val waitLeft = if (played == null) queue[i].at + shift - System.currentTimeMillis() else 0L
        return w.position(i, played, waitLeft).toInt() to w.total.toInt()
    }

    /** Tua chuông kết hợp tới [x] mili giây tính từ đầu bộ: phát đúng chỗ đó, rơi vào khoảng lặng thì chờ tới phần sau. */
    private fun seekWhole(x: Long) {
        val w = whole ?: return
        if (!active || queue.size != w.rel.size) return
        // Kéo tới cuối thanh: phát giây cuối cùng chứ không dừng ngay.
        val sk = w.seek(x.coerceIn(0, (w.total - 1000).coerceAtLeast(0))) ?: return
        val now = System.currentTimeMillis()
        val item0 = queue[sk.index]
        // Tua trong bài đang phát: chỉ dời chỗ phát, không mở lại file, không phát đoạn im đánh thức loa (anh báo 16/12: tua bị khựng).
        val cur = player
        if (sk.offset != null && sk.index == pos && cur != null && waitingUntil == 0L && silence == null) {
            try {
                cur.seekTo(sk.offset.toInt())
                shift = now - sk.offset - item0.at
                holdAwake(w.total - (w.rel[sk.index] + sk.offset))
                publish()
                return
            } catch (_: IllegalStateException) {}
        }
        // Loa đang kêu thì đã thức: chuyển bài không cần phát đoạn im đánh thức loa.
        val awake = cur != null && waitingUntil == 0L
        handler.removeCallbacksAndMessages(null)
        stopSilence()
        player?.let {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        player = null
        val item = queue[sk.index]
        shift = (if (sk.offset != null) now - sk.offset else now + sk.waitMs) - item.at
        pos = sk.index
        // Tua lùi thì chuông kêu lâu hơn: giữ máy thức tới hết bộ.
        holdAwake(w.total - (sk.offset?.let { w.rel[sk.index] + it } ?: (w.rel[sk.index] - sk.waitMs)))
        if (sk.offset != null) {
            waitingUntil = 0
            play(item.uri, fallback = item.fallback, startAt = sk.offset.toInt(), wake = !awake)
        } else {
            playCurrent()
        }
        publish()
    }
    private val savedVolumes = mutableMapOf<Int, Int>()
    private var focusRequest: AudioFocusRequest? = null

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            if (active && onFallbackSpeaker && Prefs(this@RingService).externalOnly && Output.pick(this@RingService, true).external) switchBackToExternal()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            val d = device ?: return
            if (removedDevices.any { it.id == d.id }) switchToSpeaker()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        current = this
        super.onCreate()
        am = getSystemService(AudioManager::class.java)
        am.registerAudioDeviceCallback(deviceCallback, handler)
        // Lần trước bị tắt giữa lúc kêu thì Không làm phiền, âm lượng chưa được trả lại, Lịch sử chưa ghi (mục 21).
        recover(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                if (active) finish(if (preview) "preview" else "stopped") else stopSelfNow()
            }
            ACTION_RING -> {
                val bellId = intent.getLongExtra(Scheduler.EXTRA_BELL_ID, Scheduler.TEST_BELL_ID)
                val at = intent.getLongExtra(Scheduler.EXTRA_AT, System.currentTimeMillis())
                val day = intent.getLongExtra(Scheduler.EXTRA_DAY, java.time.LocalDate.now().toEpochDay())
                val title = intent.getStringExtra(Scheduler.EXTRA_TITLE).orEmpty()
                val go = {
                    goForeground(tr("Chuông", "Bell"), at, fullScreen = true)
                    showRingScreen()
                    // Chuông sau cắt chuông trước đang kêu (anh chốt 17/12/2026, mục 7): Lịch sử của chuông trước ghi rõ bị chuông nào cắt, lúc nào.
                    if (active) finish(if (preview) "preview" else "replaced", stopService = false, cutBy = bellId to at)
                    startRing(bellId, at, day, title)
                }
                if (active && !preview && bellId != Scheduler.TEST_BELL_ID) {
                    // Mục 11 (bản 1.3.1): chuông tới giờ mà đã bị tắt hoặc xóa sau khi hẹn thì không cắt chuông đang kêu.
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { ringable(this@RingService, bellId) }
                        if (ok) go()
                    }
                } else go()
            }
            ACTION_PREVIEW -> {
                // Chuông thật đang kêu thì bỏ qua nút nghe/phát thử, không để nó cắt ngang chuông thật.
                if (active && !preview) return START_NOT_STICKY
                val ids = intent.getLongArrayExtra(EXTRA_RINGTONE_IDS)?.toList()
                    ?: listOf(intent.getLongExtra(EXTRA_RINGTONE_ID, 0))
                goForeground(tr("Phát thử", "Preview"), System.currentTimeMillis(), fullScreen = false)
                if (active) finish(if (preview) "preview" else "replaced", stopService = false)
                val rel = intent.getLongArrayExtra(EXTRA_REL)
                val dur = intent.getLongArrayExtra(EXTRA_DUR)
                val w = if (rel != null && dur != null && rel.size == ids.size && dur.size == ids.size) Timeline.Whole(rel.toList(), dur.toList(), intent.getIntExtra(EXTRA_MAIN, rel.size)) else null
                startPreview(ids, intent.getStringExtra(EXTRA_NAME).orEmpty(), intent.getLongExtra(Scheduler.EXTRA_AT, 0),
                    intent.getStringExtra(Scheduler.EXTRA_TITLE).orEmpty(), intent.getBooleanExtra(EXTRA_GROUP_SIT, false), w)
            }
            ACTION_NOW -> {
                val now = System.currentTimeMillis()
                goForeground(tr("Chuông", "Bell"), now, fullScreen = true)
                // Chuông theo lịch đang kêu thì không đè lên; trả lại dòng thông báo của chuông đó.
                if (active && !preview) { publish(); return START_NOT_STICKY }
                showRingScreen()
                if (active) finish("preview", stopService = false)
                val ids = intent.getLongArrayExtra(EXTRA_RINGTONE_IDS)?.toList().orEmpty()
                val rel = intent.getLongArrayExtra(EXTRA_REL)
                val dur = intent.getLongArrayExtra(EXTRA_DUR)
                val w = if (rel != null && dur != null && rel.size == ids.size && dur.size == ids.size) Timeline.Whole(rel.toList(), dur.toList(), intent.getIntExtra(EXTRA_MAIN, rel.size)) else null
                startPreview(ids, intent.getStringExtra(EXTRA_NAME).orEmpty(), now, "", false, w, real = true,
                    note = intent.getStringExtra(EXTRA_NOTE).orEmpty(), bell = intent.getLongExtra(Scheduler.EXTRA_BELL_ID, 0))
            }
            ACTION_QUICK -> {
                val day = intent.getLongExtra(Scheduler.EXTRA_DAY, java.time.LocalDate.now().toEpochDay())
                val pid = intent.getLongExtra(EXTRA_PROGRAM, 0)
                goForeground(tr("Chạy thử nhanh", "Quick test"), System.currentTimeMillis(), fullScreen = false)
                if (active && !preview) { publish(); return START_NOT_STICKY }
                if (active) finish("preview", stopService = false)
                startQuick(pid, day)
            }
            else -> stopSelfNow()
        }
        return START_NOT_STICKY
    }

    /** Bật màn hình chuông lên ngay. Máy đang dùng thì thông báo toàn màn hình chỉ hiện một dòng,
     *  nên mở thẳng màn hình chuông (được phép khi app có quyền hiện đè lên ứng dụng khác). */
    private fun showRingScreen() {
        try {
            startActivity(
                Intent(this, RingActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        } catch (_: Exception) {
        }
    }

    private fun goForeground(title: String, at: Long, fullScreen: Boolean) {
        val n = buildNotification(title, at, fullScreen)
        ServiceCompat.startForeground(
            this, App.NOTIF_RING, n,
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        )
    }

    private fun buildNotification(title: String, at: Long, fullScreen: Boolean): android.app.Notification {
        val open = PendingIntent.getActivity(
            this, 201, Intent(this, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 202, Intent(this, RingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val b = NotificationCompat.Builder(this, App.CH_RING)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("${Scheduler.hhmm(at)} · ${vn.chuongthien.app.Hours.text(title)}")
            .setContentText(if (outputLabel.isEmpty()) tr("Bấm Dừng chuông để tắt", "Tap Stop bell to turn it off") else tr("Đang phát qua ${shown(outputLabel)}", "Playing through ${shown(outputLabel)}"))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(open)
            .addAction(0, tr("Dừng chuông", "Stop bell"), stop)
        if (fullScreen) b.setFullScreenIntent(open, true)
        return b.build()
    }

    private fun startRing(bellId: Long, at: Long, day: Long, title: String) {
        val s = ++session
        scope.launch {
            val db = AppDb.get(this@RingService)
            data class Load(val name: String?, val items: List<Item>, val missing: Boolean, val endAt: Long, val groupSit: Boolean = false, val whole: Timeline.Whole? = null)
            val load = withContext(Dispatchers.IO) {
                val ringtones = db.ringtones().all().associateBy { it.id }
                val dur: (Long) -> Long = { ringtones[it]?.durationMs ?: 0L }
                if (bellId == Scheduler.TEST_BELL_ID) {
                    val r = ringtones.values.firstOrNull { it.uri == FALLBACK_URI }
                    return@withContext Load(both { Scheduler.TEST_NAME }, listOf(Item(r?.uri ?: FALLBACK_URI, r?.label ?: tr("1 tiếng chuông", "1 bell strike"))), false, 0)
                }
                val bell = db.bells().get(bellId)?.let { vn.chuongthien.app.data.PlayPos.withPos(db, it) }
                if (bell == null || !bell.enabled) return@withContext Load(null, emptyList(), false, 0)
                val prog = db.programs().get(bell.programId)
                val sit = prog?.showSeek == true
                val courseDay = prog?.num(bell.day)
                val ext = Ext.parse(bell.parts)
                if (ext == null) {
                    val r = ringtones[bell.ringtoneId]
                    return@withContext Load(bell.name, listOf(Item(r?.uri ?: FALLBACK_URI, r?.label ?: tr("1 tiếng chuông", "1 bell strike"), fallback = r != null)), r == null, 0, sit)
                }
                val tl = Timeline.of(bell, ext, dur, day, courseDay = courseDay)
                // Bài đổi theo ngày: chuông đã thật sự kêu hôm nay. Mục 7 (bản 1.3.1): chỉ ghi vị trí phát, không đổi chuông.
                vn.chuongthien.app.data.PlayPos.markPlayed(db, bell, day)
                val dayStart = java.time.LocalDate.ofEpochDay(day).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                var missing = false
                val main = tl.main
                val items = tl.segs.mapIndexed { i, seg ->
                    val r = ringtones[seg.ringtoneId]
                    if (r == null && i < main) missing = true
                    Item(r?.uri ?: FALLBACK_URI, r?.label ?: tr("1 tiếng chuông", "1 bell strike"), at = dayStart + seg.startMs, fallback = r != null, extra = i >= main).orGone(r == null)
                }
                Load(bell.name, items, missing, dayStart + tl.endMs, sit, tl.whole())
            }
            if (s != session) return@launch
            if (load.name == null) {
                // Chuông đã bị xóa hoặc tắt sau khi hẹn
                stopSelfNow()
                return@launch
            }
            begin(load.name, at, preview = false, title = title, holdMs = load.endAt - System.currentTimeMillis())
            ringing(bellId)
            autoOffAt = load.endAt
            groupSit = load.groupSit
            whole = load.whole
            val late = System.currentTimeMillis() - at
            if (late > 2 * 60_000L) details += both { tr("Kêu trễ ${late / 60_000} phút", "Rang ${late / 60_000} min late") }
            if (load.missing) details += both { tr("Nhạc chuông đã bị xóa, đã phát 1 tiếng chuông thay thế", "The sound was deleted; 1 bell strike played instead") }
            queue = load.items
            pos = 0
            playCurrent()
        }
    }

    /**
     * Phát thử. Có [w] (chuông có Cài đặt mở rộng): phát như chuông thật, bắt đầu từ bây giờ: các phần cách nhau đúng như lịch
     * (khoảng lặng chờ), màn chuông tính cả bộ như một file, dòng nhỏ là tên chuông (anh báo 16/12: phát thử phải giống phát thật).
     */
    private fun startPreview(ids: List<Long>, name: String, at: Long, plan: String, sit: Boolean, w: Timeline.Whole? = null,
        /** Đánh thật (Đánh chuông ngay, Đánh bù), không phải phát thử. */ real: Boolean = false, note: String = "", bell: Long = 0) {
        val s = ++session
        scope.launch {
            val all = withContext(Dispatchers.IO) { AppDb.get(this@RingService).ringtones().all().associateBy { it.id } }
            if (s != session) return@launch
            val now = System.currentTimeMillis()
            val items = ids.mapIndexed { i, id ->
                all[id].let { r -> Item(r?.uri ?: FALLBACK_URI, r?.label ?: tr("1 tiếng chuông", "1 bell strike"), at = if (w != null) now + w.rel[i] else 0, fallback = r != null, extra = w != null && i >= w.main).orGone(r == null) }
            }
            begin(name.ifEmpty { items.firstOrNull()?.name ?: tr("Phát thử", "Preview") }, if (at > 0) at else now,
                preview = !real, title = plan, holdMs = w?.total ?: 0)
            if (real) { ringing(bell); if (note.isNotEmpty()) details += note }
            groupSit = sit
            if (w != null && items.isNotEmpty()) {
                whole = w
                autoOffAt = now + w.total
            }
            queue = items.ifEmpty { listOf(Item(FALLBACK_URI, tr("1 tiếng chuông", "1 bell strike"))) }
            pos = 0
            playCurrent()
        }
    }

    private fun startQuick(programId: Long, day: Long) {
        val s = ++session
        scope.launch {
            val items = withContext(Dispatchers.IO) {
                val ctx = this@RingService
                val db = AppDb.get(ctx)
                val ringtones = db.ringtones().all().associateBy { it.id }
                val dur: (Long) -> Long = { ringtones[it]?.durationMs ?: 0L }
                val today = java.time.LocalDate.now().toEpochDay()
                val prog = if (programId > 0) db.programs().get(programId) else null
                val pairs = if (programId > 0) vn.chuongthien.app.data.PlayPos.withPos(db, db.bells().day(programId, day.toInt()).filter { it.enabled }).map { it to prog?.num(it.day) }
                else vn.chuongthien.app.data.Plan.bellsOn(ctx, java.time.LocalDate.ofEpochDay(day)).map { (b, d) -> b to d.program.num(b.day) }
                pairs.map { (b, cd) ->
                    val first = Timeline.of(b, Ext.parse(b.parts), dur, if (programId > 0) today else day, courseDay = cd).segs.firstOrNull()?.ringtoneId ?: b.ringtoneId
                    val r = ringtones[first]
                    Item(r?.uri ?: FALLBACK_URI, "%s %s".format(vn.chuongthien.app.Hours.hm(b.hour, b.minute), b.shownName), maxMs = QUICK_MS, fallback = r != null)
                }
            }
            if (s != session) return@launch
            if (items.isEmpty()) {
                stopSelfNow()
                return@launch
            }
            begin(tr("Chạy thử nhanh", "Quick test"), System.currentTimeMillis(), preview = true)
            queue = items
            quickTotal = items.size
            pos = 0
            playCurrent()
        }
    }

    /** Bài phát thêm đã bị xóa khỏi máy: không có gì để phát. */
    private fun Item.orGone(gone: Boolean) = if (gone && extra) copy(uri = GONE, name = tr("Bài phát thêm", "Extra song")) else this

    /** Phát bài thứ [pos] của hàng chờ; còn sớm thì im lặng chờ tới giờ. */
    private fun playCurrent() {
        val item = queue.getOrNull(pos) ?: run { finish(if (preview) "preview" else if (playedAny) "played" else "failed"); return }
        val wait = item.at + shift - System.currentTimeMillis()
        if (item.at > 0 && wait > 1500) {
            waitingUntil = item.at + shift
            publish()
            val mySession = session
            handler.postDelayed({ if (session == mySession && active) { waitingUntil = 0; playCurrent() } }, wait)
            return
        }
        waitingUntil = 0
        if (pos > 0) {
            // Bài sau: loa đã thức, không cần phát im 1 giây
        }
        play(item.uri, fallback = item.fallback)
        if (item.maxMs > 0) {
            val mp = player
            handler.postDelayed({ if (mp != null && player === mp) nextItem() }, item.maxMs)
        }
    }

    /** Xong một bài: sang bài kế tiếp hoặc kết thúc. */
    private fun nextItem() {
        player?.let {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        player = null
        pos++
        if (pos >= queue.size) finish(if (preview) "preview" else "played")
        else playCurrent()
    }

    private fun begin(name: String, at: Long, preview: Boolean, title: String = "", holdMs: Long = 0) {
        active = true
        this.preview = preview
        bellName = name
        scheduledAt = at
        ringBellId = 0
        planTitle = title
        startedAt = System.currentTimeMillis()
        playedAny = false
        autoOffAt = 0
        groupSit = false
        whole = null
        shift = 0
        waitingUntil = 0
        quickTotal = 0
        details.clear()
        holdAwake(holdMs)
        if (!preview) Prefs(this).let { it.ringingName = name; it.ringingAt = at; it.ringingBell = 0 }
    }

    /** Ghi id của chuông đang kêu, cả ra máy để biết nó bị ngắt nếu app bị tắt hẳn ([recover]). */
    private fun ringing(id: Long) { ringBellId = id; Prefs(this).ringingBell = id }

    /** Giữ máy thức thêm [holdMs] (cộng 15 phút dự phòng, từ 1 đến 6 giờ), thay cho lần giữ trước. */
    private fun holdAwake(holdMs: Long) {
        val hold = (holdMs + 15 * 60_000L).coerceIn(60 * 60_000L, 6 * 3600_000L)
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ChuongThien:ring")
            .apply { acquire(hold) }
    }

    /** Loa điện thoại luôn kênh báo thức; tai nghe/loa Bluetooth theo cài đặt trong Quản trị (mặc định kênh nhạc). */
    private fun attributes(alarm: Boolean): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(if (alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

    private fun setVolume(stream: Int) {
        if (!savedVolumes.containsKey(stream)) {
            savedVolumes[stream] = am.getStreamVolume(stream)
            // Mục 21: ghi ra máy ngay, app bị tắt hẳn giữa lúc kêu thì lần chạy sau vẫn trả lại ([recover]).
            Prefs(this).volRestore = savedVolumes.entries.joinToString(",") { "${it.key}:${it.value}" }
        }
        val max = am.getStreamMaxVolume(stream)
        val v = (max * Prefs(this).volumePct / 100.0).toInt().coerceIn(1, max)
        try {
            am.setStreamVolume(stream, v, 0)
        } catch (e: SecurityException) {
            details += both { tr("Không chỉnh được âm lượng (máy đang ở chế độ Không làm phiền)", "Could not set the volume (Do Not Disturb is on)") }
        }
        // Đọc lại mức thật: máy có thể không cho đặt (tai nghe chưa bấm đồng ý cảnh báo âm lượng cao, Không làm phiền).
        val got = am.getStreamVolume(stream)
        audioInfo = (if (stream == AudioManager.STREAM_MUSIC) tr("Nhạc", "Media") else tr("Báo thức", "Alarm")) + " · $got/$max"
        val capped = if (got < v) (got * 100 / max).coerceAtLeast(1) else 0
        Prefs(this).volumeCapPct = capped
        if (capped > 0) {
            val set = Prefs(this).volumePct
            val note = both { tr("Máy giới hạn âm lượng ở $capped% (app đặt $set%). Cần đồng ý cảnh báo âm lượng cao.", "The phone allowed only $capped% (app set $set%); accept the high-volume warning") }
            if (note !in details) details += note
        }
    }

    private var audioInfo = ""

    private fun restoreVolumes() {
        savedVolumes.forEach { (stream, v) ->
            try { am.setStreamVolume(stream, v, 0) } catch (_: Exception) {}
        }
        savedVolumes.clear()
        Prefs(this).volRestore = ""
    }

    private fun requestFocus(attrs: AudioAttributes) {
        val r = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { }
            .build()
        focusRequest = r
        am.requestAudioFocus(r)
    }

    /** [wake] = false: loa Bluetooth đang kêu sẵn (tua sang bài khác), không phát đoạn im đánh thức loa. */
    private fun play(uri: String, fallback: Boolean, startAt: Int = 0, forceSpeaker: Boolean = false, wake: Boolean = true) {
        // Mục F (1.6b): bài mở đầu thiếu hay hỏng thì bỏ qua, không đánh chuông thay trong thiền đường.
        val opening = uri == vn.chuongthien.app.data.OpenGs.URI
        val extra = queue.getOrNull(pos)?.takeIf { it.extra }
        val fallbackAllowed = fallback && !opening && extra == null
        val target = if (forceSpeaker) Output.Target(null, Output.SPEAKER, false, false)
        else Output.pick(this, Prefs(this).externalOnly)
        device = target.device
        if (outputLabel.isEmpty() || !forceSpeaker) outputLabel = both { target.device?.let { Output.label(it) } ?: Output.SPEAKER }
        if (!forceSpeaker && Prefs(this).externalOnly && !target.external) {
            details += both { tr("Chưa kết nối được loa Bluetooth hoặc dây cắm, đã kêu ở loa điện thoại", "Bluetooth or wired audio not connected; rang on the phone speaker") }
        }
        val stream = streamFor(target.external, Prefs(this).externalAlarm)
        val alarm = stream == AudioManager.STREAM_ALARM
        Dnd.open(this, external = !alarm)?.let { if (it !in details) details += it }
        val attrs = attributes(alarm)
        setVolume(stream)
        if (focusRequest == null) requestFocus(attrs)

        val mp = MediaPlayer()
        mp.setAudioAttributes(attrs)
        val ok = try {
            val encSrc = if (!opening) vn.chuongthien.app.data.Library.encryptedSource(this, uri) else null
            if (opening) mp.setDataSource(vn.chuongthien.app.data.OpenGs.source(this))
            else if (encSrc != null) mp.setDataSource(encSrc)
            else mp.setDataSource(this, uriFor(this, uri) ?: throw IllegalStateException("missing"))
            mp.prepare()
            true
        } catch (e: Exception) {
            false
        }
        if (!ok) {
            mp.release()
            if (extra != null && !opening) details += skipped(extra)
            if (fallbackAllowed && uri != FALLBACK_URI) {
                // B12: bài kho chưa tải về thì ghi đúng lý do, không báo là file lỗi.
                val name = uri.removePrefix("file:")
                val notYet = name != uri && vn.chuongthien.app.data.Library.isLibraryFile(name) && !java.io.File(musicDir(this), name).exists()
                details += both {
                    if (notYet) tr("Bài nhạc chưa tải về máy, đã phát 1 tiếng chuông thay thế", "The song is not on this phone yet; 1 bell strike played instead")
                    else tr("File nhạc lỗi hoặc đã bị xóa, đã phát 1 tiếng chuông thay thế", "Sound file broken or deleted; 1 bell strike played instead")
                }
                play(FALLBACK_URI, fallback = false, forceSpeaker = forceSpeaker)
            } else {
                if (extra == null || opening) details += both { tr("Không phát được nhạc chuông", "Could not play the bell sound") }
                if (pos + 1 < queue.size) nextItem() else finish(if (playedAny) "played" else "failed")
            }
            return
        }
        player = mp
        playedAny = true
        mp.setOnCompletionListener { if (player === it) nextItem() }
        mp.setOnErrorListener { p, _, _ ->
            if (player === p) {
                player = null
                p.release()
                if (extra != null && !opening) {
                    details += both { tr("File nhạc lỗi khi đang phát, đã bỏ qua: %s", "Sound file failed while playing, skipped: %s").format(extra.name) }
                    nextItem()
                } else if (uri != FALLBACK_URI && !opening) {
                    details += both { tr("File nhạc lỗi khi đang phát, đã phát 1 tiếng chuông thay thế", "Sound file failed while playing; 1 bell strike played instead") }
                    play(FALLBACK_URI, fallback = false, forceSpeaker = forceSpeaker)
                } else {
                    details += both { tr("Không phát được nhạc chuông", "Could not play the bell sound") }
                    nextItem()
                }
            }
            true
        }
        if (Build.VERSION.SDK_INT >= 28 && target.device != null) mp.setPreferredDevice(target.device)
        // Đặt sẵn vị trí trước khi phát (0 hoặc chỗ đang kêu dở khi đổi loa); không tua trong lúc đang phát.
        if (startAt > 0) mp.seekTo(startAt)
        if (target.bluetooth && wake) {
            // Loa Bluetooth cần chừng một giây để thức dậy: phát trước một đoạn im lặng thật (file lang_2_giay, dài theo Quản trị) ra đúng loa đó,
            // nối liền không khe hở sang trình phát chuông đã chuẩn bị sẵn. Không tua, không tắt/bật tiếng trong lúc phát
            // (bản cũ phát chuông tắt tiếng rồi tua về 0 nên đầu chuông bị vấp, nghe như vọng).
            val s = silenceFor(attrs, target.device, Prefs(this).btWakeMs)
            if (s != null) {
                s.setOnCompletionListener { if (silence === it) { silence = null; it.release() } }
                silence = s
                s.setNextMediaPlayer(mp)
                s.start()
            } else {
                mp.start()
            }
        } else {
            mp.start()
        }
        currentUri = uri
        publish()
    }

    /** Lịch sử: bài phát thêm không có trên máy, đã bỏ qua. */
    private fun skipped(x: Item): String = both {
        if (x.uri == GONE) tr("Bài phát thêm đã bị xóa, không phát", "The extra song was deleted and was not played")
        else tr("Chưa có bài phát thêm trên máy, không phát: %s", "The extra song is not on this phone and was not played: %s").format(x.name)
    }

    /** Trình phát khoảng lặng đang đánh thức loa Bluetooth (trước khi chuông kêu). */
    private var silence: MediaPlayer? = null

    /** Trình phát [ms] mili giây im lặng ra [device] (tua sẵn trước khi phát); tắt hoặc lỗi thì trả về null để kêu chuông ngay. */
    private fun silenceFor(attrs: AudioAttributes, device: AudioDeviceInfo?, ms: Int): MediaPlayer? {
        stopSilence()
        if (ms <= 0) return null
        val s = MediaPlayer()
        return try {
            s.setAudioAttributes(attrs)
            s.setDataSource(this, Uri.parse("android.resource://$packageName/${R.raw.lang_2_giay}"))
            s.prepare()
            val skip = s.duration - ms
            if (skip > 0) s.seekTo(skip)
            if (Build.VERSION.SDK_INT >= 28 && device != null) s.setPreferredDevice(device)
            s
        } catch (_: Exception) {
            s.release()
            null
        }
    }

    private fun stopSilence() {
        silence?.let { try { it.stop() } catch (_: Exception) {}; it.release() }
        silence = null
    }

    private var currentUri = FALLBACK_URI

    /** Đang kêu ở loa điện thoại vì tai nghe/loa Bluetooth vừa mất kết nối. */
    private var onFallbackSpeaker = false

    /** Dừng trình phát hiện tại (kể cả đang chờ đánh thức loa) và phát tiếp từ đúng chỗ đó ở loa mới. */
    private fun reroute(toSpeaker: Boolean, note: String) {
        val mp = player ?: return
        val pos = try { mp.currentPosition } catch (_: Exception) { 0 }
        player = null
        handler.removeCallbacksAndMessages(null)
        stopSilence()
        try { mp.stop() } catch (_: Exception) {}
        mp.release()
        details += note
        onFallbackSpeaker = toSpeaker
        focusRequest?.let { am.abandonAudioFocusRequest(it) }
        focusRequest = null
        play(currentUri, fallback = true, startAt = pos, forceSpeaker = toSpeaker)
    }

    private fun switchToSpeaker() {
        val lost = outputLabel
        val now = Scheduler.hhmm(System.currentTimeMillis())
        reroute(true, both { tr("Mất kết nối $lost lúc $now, chuyển sang loa điện thoại", "Lost $lost at $now, switched to the phone speaker") })
        outputLabel = both { tr("$lost, rồi loa điện thoại", "$lost, then phone speaker") }
        publish()
    }

    /** Cắm lại tai nghe / nối lại loa Bluetooth trong lúc đang kêu ở loa điện thoại: chuyển về đó, loa điện thoại im. */
    private fun switchBackToExternal() {
        val now = Scheduler.hhmm(System.currentTimeMillis())
        val back = Output.pick(this, true).device
        reroute(false, both {
            val label = back?.let { Output.label(it) } ?: Output.SPEAKER
            tr("Kết nối lại $label lúc $now, chuyển về $label", "$label reconnected at $now, switched back to it")
        })
    }

    private fun publish() {
        val shownTitle = vn.chuongthien.app.data.Names.historyBell(bellName)
        _state.value = RingState(
            title = shownTitle,
            at = scheduledAt,
            output = shown(outputLabel),
            preview = preview,
            // Khớp đúng đầu câu tiếng Anh ("Lost …", "Bluetooth or wired …"); trước đây so với chữ khác nên bản tiếng Anh không hiện cảnh báo.
            warning = details.map { shown(it) }.lastOrNull { it.startsWith(tr("Mất kết nối", "Lost ")) || it.startsWith(tr("Chưa kết nối", "Bluetooth or wired audio not")) || it.startsWith("Chưa nối") },
            plan = planTitle,
            // Chuông kết hợp: dòng nhỏ là tên chuông, không đổi theo phần (mockup M8).
            track = if (whole != null) shownTitle else queue.getOrNull(pos)?.name.orEmpty(),
            startedAt = startedAt,
            autoOffAt = if (autoOffAt > 0) autoOffAt + shift else 0,
            waitingUntil = waitingUntil,
            quick = if (quickTotal > 0) "${pos + 1}/$quickTotal" else "",
            groupSit = groupSit,
            audio = audioInfo,
        )
        if (!preview) {
            getSystemService(android.app.NotificationManager::class.java)
                .notify(App.NOTIF_RING, buildNotification(shownTitle, scheduledAt, fullScreen = false))
        }
    }

    /** [cutBy]: chuông (id, giờ bắt đầu) vừa tới giờ và cắt chuông đang kêu. */
    private fun finish(status: String, stopService: Boolean = true, cutBy: Pair<Long, Long>? = null) {
        if (!active) {
            if (stopService) stopSelfNow()
            return
        }
        active = false
        session++
        handler.removeCallbacksAndMessages(null)
        stopSilence()
        onFallbackSpeaker = false
        Dnd.restore(this)
        player?.let {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        player = null
        device = null
        focusRequest?.let { am.abandonAudioFocusRequest(it) }
        focusRequest = null
        restoreVolumes()
        Prefs(this).let { if (it.ringingName.isNotEmpty() || it.ringingAt != 0L) { it.ringingName = ""; it.ringingAt = 0; it.ringingBell = 0 } }
        if (!preview) {
            val el = Timeline.length(System.currentTimeMillis() - startedAt)
            when (status) {
                "played" -> details += both { tr("Phát hết ($el)", "Played to the end ($el)") }
                "stopped" -> details += both { tr("Dừng sau $el", "Stopped after $el") }
                INTERRUPTED -> details += interruptedNote()
            }
            val entry = HistoryEntry(
                bellName = bellName,
                scheduledAt = scheduledAt,
                status = status,
                output = outputLabel,
                detail = details.joinToString(". "),
                bellId = ringBellId.takeIf { it > 0 },
            )
            val app = applicationContext
            vn.chuongthien.app.tuxa.Events.rang(app, scheduledAt, bellName, status)
            if (status == INTERRUPTED) tellCut(app, scheduledAt, bellName, ringBellId)
            val cutAt = System.currentTimeMillis()
            Scheduler.scope.launch {
                val db = AppDb.get(app)
                val cut = cutBy?.let { (id, at) -> cutNote(db, id, at, cutAt, el) }
                db.history().insert(if (cut == null) entry else entry.copy(detail = listOf(entry.detail, cut).filter { it.isNotEmpty() }.joinToString(". ")))
            }
        }
        outputLabel = ""
        details.clear()
        queue = emptyList()
        pos = 0
        waitingUntil = 0
        _state.value = null
        if (stopService) stopSelfNow()
    }

    /** "Bị chuông 05:00 Ngồi thiền ngắt lúc 05:00 (đã phát 0:12)". Giờ chuông là giờ ghi trên chuông (chuông "Kết thúc lúc" bắt đầu sớm hơn). */
    private suspend fun cutNote(db: AppDb, id: Long, at: Long, cutAt: Long, el: String): String {
        val bell = if (id > 0) db.bells().get(id) else null
        val name = bell?.name ?: if (id == Scheduler.TEST_BELL_ID) both { Scheduler.TEST_NAME } else both { tr("Chuông", "Bell") }
        val time = bell?.let { vn.chuongthien.app.Hours.raw(it.hour, it.minute) } ?: vn.chuongthien.app.Hours.stored { Scheduler.hhmm(at) }
        return both { tr("Bị chuông %s %s ngắt lúc %s (đã phát %s)", "Cut off by the %s %s bell at %s, after %s").format(time, shown(name), Scheduler.hhmm(cutAt), el) }
    }

    private fun stopSelfNow() {
        _state.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        stopSelf()
    }

    override fun onDestroy() {
        if (current === this) current = null
        // Mục 21: dịch vụ bị hủy khi chuông còn kêu (không phải người dùng bấm Dừng) thì Lịch sử ghi "Bị ngắt".
        if (active) finish(if (preview) "preview" else INTERRUPTED, stopService = false)
        am.unregisterAudioDeviceCallback(deviceCallback)
        wakeLock?.let { if (it.isHeld) it.release() }
        scope.cancel()
        super.onDestroy()
    }
}
