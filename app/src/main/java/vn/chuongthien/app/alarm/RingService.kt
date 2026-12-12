package vn.chuongthien.app.alarm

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
import vn.chuongthien.app.R
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.data.Ringtone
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
    )

    companion object {
        const val ACTION_RING = "vn.chuongthien.app.action.RING_NOW"
        const val ACTION_PREVIEW = "vn.chuongthien.app.action.PREVIEW"
        const val ACTION_STOP = "vn.chuongthien.app.action.STOP"
        const val EXTRA_RINGTONE_ID = "ringtoneId"
        const val FALLBACK_URI = "raw:bell_1"

        private val _state = MutableStateFlow<RingState?>(null)
        val state: StateFlow<RingState?> = _state

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, RingService::class.java).setAction(ACTION_STOP))
        }

        fun preview(ctx: Context, ringtoneId: Long) {
            ctx.startService(
                Intent(ctx, RingService::class.java).setAction(ACTION_PREVIEW).putExtra(EXTRA_RINGTONE_ID, ringtoneId)
            )
        }

        fun recordFailure(ctx: Context, bellId: Long, at: Long, detail: String) {
            Scheduler.scope.launch {
                val db = AppDb.get(ctx)
                val name = if (bellId == Scheduler.TEST_BELL_ID) Scheduler.TEST_NAME else db.bells().get(bellId)?.name ?: "Chuông"
                db.history().insert(HistoryEntry(bellName = name, scheduledAt = at, status = "failed", detail = detail))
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
    private var outputLabel = ""
    private var device: AudioDeviceInfo? = null
    private val details = mutableListOf<String>()
    private val savedVolumes = mutableMapOf<Int, Int>()
    private var focusRequest: AudioFocusRequest? = null

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            val d = device ?: return
            if (removedDevices.any { it.id == d.id }) switchToSpeaker()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        am = getSystemService(AudioManager::class.java)
        am.registerAudioDeviceCallback(deviceCallback, handler)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                if (active) finish(if (preview) "preview" else "stopped") else stopSelfNow()
            }
            ACTION_RING -> {
                val bellId = intent.getLongExtra(Scheduler.EXTRA_BELL_ID, Scheduler.TEST_BELL_ID)
                val at = intent.getLongExtra(Scheduler.EXTRA_AT, System.currentTimeMillis())
                goForeground("Chuông", at, fullScreen = true)
                if (active) finish(if (preview) "preview" else "replaced", stopService = false)
                startRing(bellId, at)
            }
            ACTION_PREVIEW -> {
                val rid = intent.getLongExtra(EXTRA_RINGTONE_ID, 0)
                goForeground("Phát thử", System.currentTimeMillis(), fullScreen = false)
                if (active) finish(if (preview) "preview" else "replaced", stopService = false)
                startPreview(rid)
            }
            else -> stopSelfNow()
        }
        return START_NOT_STICKY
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
            .setContentTitle("${Scheduler.hhmm(at)} · $title")
            .setContentText(if (outputLabel.isEmpty()) "Bấm Dừng chuông để tắt" else "Đang phát qua $outputLabel")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(open)
            .addAction(0, "Dừng chuông", stop)
        if (fullScreen) b.setFullScreenIntent(open, true)
        return b.build()
    }

    private fun startRing(bellId: Long, at: Long) {
        val s = ++session
        scope.launch {
            val db = AppDb.get(this@RingService)
            val (name, ringtone) = withContext(Dispatchers.IO) {
                if (bellId == Scheduler.TEST_BELL_ID) {
                    Scheduler.TEST_NAME to db.ringtones().all().firstOrNull { it.uri == FALLBACK_URI }
                } else {
                    val bell = db.bells().get(bellId)
                    if (bell == null || !bell.enabled) null to null
                    else bell.name to db.ringtones().get(bell.ringtoneId)
                }
            }
            if (s != session) return@launch
            if (name == null) {
                // Chuông đã bị xóa hoặc tắt sau khi hẹn
                stopSelfNow()
                return@launch
            }
            begin(name, at, preview = false)
            val late = System.currentTimeMillis() - at
            if (late > 2 * 60_000L) details += "Kêu trễ ${late / 60_000} phút"
            if (ringtone == null) details += "Nhạc chuông đã bị xóa, đã phát 1 tiếng chuông thay vào"
            play(ringtone?.uri ?: FALLBACK_URI, fallbackAllowed = ringtone != null)
        }
    }

    private fun startPreview(ringtoneId: Long) {
        val s = ++session
        scope.launch {
            val r: Ringtone? = withContext(Dispatchers.IO) { AppDb.get(this@RingService).ringtones().get(ringtoneId) }
            if (s != session) return@launch
            begin(r?.name ?: "Phát thử", System.currentTimeMillis(), preview = true)
            play(r?.uri ?: FALLBACK_URI, fallbackAllowed = r != null)
        }
    }

    private fun begin(name: String, at: Long, preview: Boolean) {
        active = true
        this.preview = preview
        bellName = name
        scheduledAt = at
        details.clear()
        if (wakeLock == null) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ChuongThien:ring")
                .apply { acquire(60 * 60_000L) }
        }
    }

    private fun attributes(external: Boolean): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(if (external) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

    private fun setVolume(stream: Int) {
        if (!savedVolumes.containsKey(stream)) savedVolumes[stream] = am.getStreamVolume(stream)
        val max = am.getStreamMaxVolume(stream)
        val v = (max * Prefs(this).volumePct / 100.0).toInt().coerceIn(1, max)
        try {
            am.setStreamVolume(stream, v, 0)
        } catch (e: SecurityException) {
            details += "Không chỉnh được âm lượng (máy đang ở chế độ Không làm phiền)"
        }
    }

    private fun restoreVolumes() {
        savedVolumes.forEach { (stream, v) ->
            try { am.setStreamVolume(stream, v, 0) } catch (_: Exception) {}
        }
        savedVolumes.clear()
    }

    private fun requestFocus(attrs: AudioAttributes) {
        val r = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { }
            .build()
        focusRequest = r
        am.requestAudioFocus(r)
    }

    private fun play(uri: String, fallbackAllowed: Boolean, startAt: Int = 0, forceSpeaker: Boolean = false) {
        val target = if (forceSpeaker) Output.Target(null, Output.SPEAKER, false, false)
        else Output.pick(this, Prefs(this).externalOnly)
        device = target.device
        if (outputLabel.isEmpty() || !forceSpeaker) outputLabel = target.label
        if (!forceSpeaker && Prefs(this).externalOnly && !target.external) {
            details += "Chưa nối được loa Bluetooth hoặc dây cắm, đã kêu ở loa điện thoại"
        }
        val attrs = attributes(target.external)
        setVolume(if (target.external) AudioManager.STREAM_MUSIC else AudioManager.STREAM_ALARM)
        if (focusRequest == null) requestFocus(attrs)

        val mp = MediaPlayer()
        mp.setAudioAttributes(attrs)
        val ok = try {
            val u = uriFor(this, uri) ?: throw IllegalStateException("missing")
            mp.setDataSource(this, u)
            mp.prepare()
            true
        } catch (e: Exception) {
            false
        }
        if (!ok) {
            mp.release()
            if (fallbackAllowed && uri != FALLBACK_URI) {
                details += "File nhạc lỗi hoặc đã bị xóa, đã phát 1 tiếng chuông thay vào"
                play(FALLBACK_URI, fallbackAllowed = false, forceSpeaker = forceSpeaker)
            } else {
                details += "Không phát được nhạc chuông"
                finish("failed")
            }
            return
        }
        player = mp
        mp.setOnCompletionListener { if (player === it) finish(if (preview) "preview" else "played") }
        mp.setOnErrorListener { p, _, _ ->
            if (player === p) {
                player = null
                p.release()
                if (uri != FALLBACK_URI) {
                    details += "File nhạc lỗi khi đang phát, đã phát 1 tiếng chuông thay vào"
                    play(FALLBACK_URI, fallbackAllowed = false, forceSpeaker = forceSpeaker)
                } else {
                    details += "Không phát được nhạc chuông"
                    finish("failed")
                }
            }
            true
        }
        if (Build.VERSION.SDK_INT >= 28 && target.device != null) mp.setPreferredDevice(target.device)
        if (startAt > 0) mp.seekTo(startAt)
        if (target.bluetooth && startAt == 0) {
            // Loa Bluetooth thường mất khoảng 1 giây đầu để thức dậy: phát im 1 giây rồi phát lại từ đầu.
            mp.setVolume(0f, 0f)
            mp.start()
            handler.postDelayed({
                if (player === mp) {
                    try {
                        mp.seekTo(0)
                        mp.setVolume(1f, 1f)
                    } catch (_: Exception) {}
                }
            }, 1000)
        } else {
            mp.start()
        }
        currentUri = uri
        publish()
    }

    private var currentUri = FALLBACK_URI

    private fun switchToSpeaker() {
        val mp = player ?: return
        val pos = try { mp.currentPosition } catch (_: Exception) { 0 }
        val lost = outputLabel
        player = null
        handler.removeCallbacksAndMessages(null)
        try { mp.stop() } catch (_: Exception) {}
        mp.release()
        details += "Mất kết nối $lost lúc ${Scheduler.hhmm(System.currentTimeMillis())}, chuyển sang loa điện thoại"
        outputLabel = "$lost, rồi loa điện thoại"
        focusRequest?.let { am.abandonAudioFocusRequest(it) }
        focusRequest = null
        play(currentUri, fallbackAllowed = true, startAt = pos, forceSpeaker = true)
    }

    private fun publish() {
        _state.value = RingState(
            title = bellName,
            at = scheduledAt,
            output = outputLabel,
            preview = preview,
            warning = details.lastOrNull { it.startsWith("Mất kết nối") || it.startsWith("Chưa nối") },
        )
        if (!preview) {
            getSystemService(android.app.NotificationManager::class.java)
                .notify(App.NOTIF_RING, buildNotification(bellName, scheduledAt, fullScreen = false))
        }
    }

    private fun finish(status: String, stopService: Boolean = true) {
        if (!active) {
            if (stopService) stopSelfNow()
            return
        }
        active = false
        session++
        handler.removeCallbacksAndMessages(null)
        player?.let {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        player = null
        device = null
        focusRequest?.let { am.abandonAudioFocusRequest(it) }
        focusRequest = null
        restoreVolumes()
        if (!preview) {
            val entry = HistoryEntry(
                bellName = bellName,
                scheduledAt = scheduledAt,
                status = status,
                output = outputLabel,
                detail = details.joinToString(". "),
            )
            val app = applicationContext
            Scheduler.scope.launch { AppDb.get(app).history().insert(entry) }
        }
        outputLabel = ""
        details.clear()
        _state.value = null
        if (stopService) stopSelfNow()
    }

    private fun stopSelfNow() {
        _state.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        stopSelf()
    }

    override fun onDestroy() {
        if (active) finish(if (preview) "preview" else "stopped", stopService = false)
        am.unregisterAudioDeviceCallback(deviceCallback)
        wakeLock?.let { if (it.isHeld) it.release() }
        scope.cancel()
        super.onDestroy()
    }
}
