package vn.chuongthien.app.khoa

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import vn.chuongthien.app.R
import vn.chuongthien.app.tr

/** Dịch vụ phát bài. Thông báo chỉ ghi "Đang phát", không có tên khóa hay tên bài. */
class KhoaService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var mp: MediaPlayer? = null
    private var src: KhoaFile.Source? = null
    private var ready = false
    private var paused = false
    private var focus: AudioFocusRequest? = null
    /** Bị app khác giành tiếng một lát (chuông gọi đến): hết thì tự phát tiếp. */
    private var resumeOnFocus = false
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { if (!paused && mp != null) KhoaRun.pause(applicationContext, lost = true) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        current = this
        ContextCompat.registerReceiver(this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        release()
        runCatching { unregisterReceiver(noisy) }
        if (current === this) current = null
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        foreground()
        when (intent?.action) {
            PLAY -> begin(intent.getStringExtra("id").orEmpty(), intent.getLongExtra("from", 0))
            PAUSE -> KhoaRun.pause(applicationContext)
            RESUME -> KhoaRun.play(applicationContext)
            else -> end()
        }
        return START_NOT_STICKY
    }

    private fun foreground() {
        try { ServiceCompat.startForeground(this, NOTIF, notif(this, !paused), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) } catch (_: Exception) {}
    }

    private fun begin(id: String, from: Long) {
        release()
        val s = KhoaFile.source(this, id) ?: return failed()
        src = s
        paused = false; ready = false
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        takeFocus(attrs)
        try {
            mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setWakeMode(this@KhoaService, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(s)
                setOnPreparedListener { p ->
                    ready = true
                    if (from > 0) p.seekTo(from, MediaPlayer.SEEK_CLOSEST)
                    if (!paused) p.start()
                }
                setOnCompletionListener { release(); KhoaRun.next(applicationContext, ended = true); if (mp == null) end() }
                setOnErrorListener { _, _, _ -> failed(); true }
                prepareAsync()
            }
        } catch (e: Exception) { failed() }
    }

    /** Bài không mở được: không im lặng coi như đã phát, để chờ bấm lại. */
    private fun failed() { release(); KhoaRun.stop(applicationContext); end() }

    private fun takeFocus(attrs: AudioAttributes) {
        val am = getSystemService(AudioManager::class.java)
        val f = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs).setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener({ c ->
                when (c) {
                    AudioManager.AUDIOFOCUS_LOSS -> if (!paused) { resumeOnFocus = false; KhoaRun.pause(applicationContext) }
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> if (!paused) { KhoaRun.pause(applicationContext); resumeOnFocus = true }
                    AudioManager.AUDIOFOCUS_GAIN -> if (paused && resumeOnFocus) { resumeOnFocus = false; KhoaRun.play(applicationContext) }
                }
            }, handler).build()
        focus = f
        am.requestAudioFocus(f)
    }

    private fun release() {
        mp?.let { p -> p.setOnCompletionListener(null); p.setOnErrorListener(null); runCatching { p.stop() }; p.release() }
        mp = null; ready = false
        runCatching { src?.close() }; src = null
        focus?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }; focus = null
    }

    private fun end() {
        release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val PLAY = "vn.chuongthien.app.kh.PLAY"
        private const val PAUSE = "vn.chuongthien.app.kh.PAUSE"
        private const val RESUME = "vn.chuongthien.app.kh.RESUME"
        const val NOTIF = 9
        const val CHANNEL = "phat"
        @Volatile private var current: KhoaService? = null

        internal fun notif(ctx: Context, playing: Boolean): android.app.Notification {
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, tr("Đang phát", "Playing"), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
            val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
                ?.let { PendingIntent.getActivity(ctx, 121, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val act = PendingIntent.getService(ctx, 122, Intent(ctx, KhoaService::class.java).setAction(if (playing) PAUSE else RESUME), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            return NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(if (playing) tr("Đang phát", "Playing") else tr("Đang tạm dừng", "Paused"))
                .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setContentIntent(open)
                .addAction(0, if (playing) tr("Tạm dừng", "Pause") else tr("Phát tiếp", "Resume"), act).build()
        }
    }

    /** Lối gọi dịch vụ từ [KhoaRun]. */
    object Main : Player {
        override fun play(ctx: Context, id: String, from: Long) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, KhoaService::class.java).setAction(PLAY).putExtra("id", id).putExtra("from", from))
            } catch (e: Exception) { Handler(Looper.getMainLooper()).post { KhoaRun.stop(ctx) } }
        }
        override fun pause() { current?.let { s -> s.paused = true; if (s.ready) runCatching { s.mp?.pause() }; s.foreground() } }
        override fun seek(ms: Long) { current?.let { s -> if (s.ready) runCatching { s.mp?.seekTo(ms, MediaPlayer.SEEK_CLOSEST) } } }
        override fun stop(ctx: Context) { current?.end() }
        override fun pos(): Long = current?.let { s -> if (s.ready) runCatching { s.mp?.currentPosition?.toLong() }.getOrNull() else null } ?: 0L
    }
}
