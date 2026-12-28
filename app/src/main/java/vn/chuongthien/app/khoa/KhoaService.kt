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
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import vn.chuongthien.app.R
import vn.chuongthien.app.tr

/**
 * Dịch vụ phát bài. Thông báo chỉ ghi "Đang phát", không có tên khóa hay tên bài.
 *
 * Bản 2.0: dịch vụ sống suốt buổi (kể cả lúc chờ bài kế, có cuộc gọi, mất loa) để máy không dọn app giữa buổi. App khác mở nhạc hay
 * video thì vẫn phát. Chỉ có cuộc gọi (Android bắt im tiếng) và mất loa mới ngắt được, và cả hai đều tự phát tiếp.
 */
class KhoaService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val am by lazy { getSystemService(AudioManager::class.java) }
    private var mp: MediaPlayer? = null
    private var src: KhoaFile.Source? = null
    private var ready = false
    private var focus: AudioFocusRequest? = null
    private var calling = false
    private var modeListener: Any? = null
    private val awake by lazy { getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vipassana:khoa").apply { setReferenceCounted(false) } }

    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { KhoaRun.pause(applicationContext, lost = true) }
    }
    /** Loa hay tai nghe vừa nối: chờ một chút cho đường tiếng ổn định rồi mới phát tiếp. */
    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
            if (KhoaRun.state.value?.st != St.LOST || added.none { !it.isSource && it.type in OUTSIDE }) return
            awake.acquire(10_000)
            handler.removeCallbacks(speaker); handler.postDelayed(speaker, 1_500)
        }
    }
    private val speaker = Runnable { KhoaRun.speakerBack(applicationContext) }
    private val hungUp = Runnable { if (!inCall(this)) KhoaRun.callEnded(applicationContext) }
    /** Mỗi giây khi đang phát hay đang có cuộc gọi, thưa hơn khi chờ: ghi chỗ đang phát, dò cuộc gọi (máy cũ không có tin báo), đổi bài khi tới giờ. */
    private val clock = object : Runnable {
        override fun run() {
            val busy = KhoaRun.state.value?.let { it.st == St.PLAY || it.st == St.CALL } == true
            phone()
            KhoaRun.beat(applicationContext)
            if (!busy || ++beats % 30 == 0) KhoaRun.tick(applicationContext)
            handler.postDelayed(this, if (busy) 1_000 else 15_000)
        }
    }
    private var beats = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        current = this
        ContextCompat.registerReceiver(this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        runCatching { am.registerAudioDeviceCallback(devices, handler) }
        if (Build.VERSION.SDK_INT >= 31) runCatching { modeListener = AudioManager.OnModeChangedListener { phone() }.also { am.addOnModeChangedListener(mainExecutor, it) } }
        calling = inCall(this)
        handler.postDelayed(clock, 1_000)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        release()
        runCatching { unregisterReceiver(noisy) }
        runCatching { am.unregisterAudioDeviceCallback(devices) }
        if (Build.VERSION.SDK_INT >= 31) (modeListener as? AudioManager.OnModeChangedListener)?.let { l -> runCatching { am.removeOnModeChangedListener(l) } }
        if (awake.isHeld) awake.release()
        if (current === this) current = null
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        current = this
        val up = foreground()
        when (intent?.action) {
            PLAY -> begin(intent.getStringExtra("id").orEmpty(), intent.getLongExtra("from", 0))
            PAUSE -> KhoaRun.pause(applicationContext)
            RESUME -> KhoaRun.play(applicationContext)
            HOLD -> {}
            // Android vừa dựng lại dịch vụ sau khi tắt app để lấy bộ nhớ.
            null -> if (up) { if (!KhoaRun.revive(applicationContext)) KhoaRun.tick(applicationContext) }
        }
        val r = KhoaRun.state.value
        if (r == null || r.st == St.END || !up && intent == null) { end(); return START_NOT_STICKY }
        return START_STICKY
    }

    private fun foreground(): Boolean =
        try { ServiceCompat.startForeground(this, NOTIF, notif(this, KhoaRun.state.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); true } catch (_: Exception) { false }

    private fun begin(id: String, from: Long) {
        release()
        val s = KhoaFile.source(this, id) ?: return failed()
        src = s
        calling = inCall(this)
        // Loại tiếng "lời nói": Android không tự làm nhỏ hay tắt dần tiếng của app khi app khác phát tiếng.
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        takeFocus(attrs)
        try {
            mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setWakeMode(this@KhoaService, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(s)
                setOnPreparedListener { p ->
                    if (p !== mp) return@setOnPreparedListener
                    ready = true
                    if (from > 0) p.seekTo(from, MediaPlayer.SEEK_CLOSEST)
                    if (KhoaRun.state.value?.st == St.PLAY) p.start()
                }
                setOnCompletionListener { release(); KhoaRun.next(applicationContext, ended = true) }
                setOnErrorListener { _, _, _ -> failed(); true }
                prepareAsync()
            }
        } catch (e: Exception) { failed() }
        handler.removeCallbacks(clock); handler.postDelayed(clock, 1_000)
    }

    /** Bài không mở được: không im lặng coi như đã phát, để chờ bấm lại. */
    private fun failed() { release(); KhoaRun.stop(applicationContext) }

    /** Xin quyền phát tiếng để app khác nhường. Bị app khác giành lại thì vẫn phát; mất quyền vì có cuộc gọi thì [phone] lo. */
    private fun takeFocus(attrs: AudioAttributes) {
        val f = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener({ c -> if (c < 0) longArrayOf(0, 300, 1_000, 2_500).forEach { handler.postDelayed({ phone() }, it) } }, handler).build()
        focus = f
        am.requestAudioFocus(f)
    }

    /** Dò cuộc gọi: vừa có thì tạm nghỉ đúng chỗ, vừa hết thì phát tiếp sau một giây (chờ loa trả về nhạc). */
    private fun phone() {
        val on = inCall(this)
        if (on == calling) return
        calling = on
        if (on) {
            handler.removeCallbacks(hungUp)
            KhoaRun.pause(applicationContext, call = true)
            awake.acquire(3 * 3600_000L)
        } else {
            awake.acquire(10_000)
            handler.postDelayed(hungUp, 1_000)
        }
    }

    private fun release() {
        mp?.let { p -> p.setOnCompletionListener(null); p.setOnErrorListener(null); p.setOnPreparedListener(null); runCatching { p.stop() }; p.release() }
        mp = null; ready = false
        runCatching { src?.close() }; src = null
        focus?.let { am.abandonAudioFocusRequest(it) }; focus = null
    }

    private fun end() {
        if (current === this) current = null
        release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val PLAY = "vn.chuongthien.app.kh.PLAY"
        private const val PAUSE = "vn.chuongthien.app.kh.PAUSE"
        private const val RESUME = "vn.chuongthien.app.kh.RESUME"
        private const val HOLD = "vn.chuongthien.app.kh.HOLD"
        const val NOTIF = 9
        const val CHANNEL = "phat"
        @Volatile private var current: KhoaService? = null

        /** Loa, tai nghe nối ngoài. */
        private val OUTSIDE = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_DOCK, AudioDeviceInfo.TYPE_AUX_LINE, 26, 27, 30, // BLE: tai nghe, loa, phát chung
        )

        /** Đổ chuông, cuộc gọi thường, cuộc gọi qua mạng, và lúc Android lọc hay chuyển cuộc gọi. */
        internal fun inCall(ctx: Context): Boolean = ctx.getSystemService(AudioManager::class.java).mode.let { it != AudioManager.MODE_NORMAL && it != AudioManager.MODE_INVALID }

        internal fun notifTitle(r: Run?): String = when (r?.st) {
            St.PLAY -> tr("Đang phát", "Playing")
            St.CALL -> tr("Đang có cuộc gọi, xong tự phát tiếp", "On a call, resumes after it")
            St.LOST -> tr("Mất loa, nối lại là tự phát tiếp", "Speaker lost, resumes when it is back")
            St.DUE, St.LATE -> tr("Đến giờ, mở app để phát", "It is time, open the app to play")
            St.PAUSE -> tr("Đang tạm dừng", "Paused")
            St.WAIT, St.DONE -> r.items.getOrNull(if (r.st == St.WAIT) r.i else r.nxt)?.let { tr("Bài kế lúc %s", "Next track at %s").format(vn.chuongthien.app.Hours.hm(it.t)) } ?: tr("Đã phát xong", "Finished")
            St.END, null -> tr("Đã phát xong", "Finished")
        }

        internal fun notif(ctx: Context, r: Run?): android.app.Notification {
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, tr("Đang phát", "Playing"), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
            val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
                ?.let { PendingIntent.getActivity(ctx, 121, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val b = NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_bell).setContentTitle(notifTitle(r))
                .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setContentIntent(open)
            val hold = r != null && (r.st == St.PLAY || r.cut)
            if (hold || r != null && r.st in listOf(St.PAUSE, St.DUE, St.LATE)) {
                val act = PendingIntent.getService(ctx, 122, Intent(ctx, KhoaService::class.java).setAction(if (hold) PAUSE else RESUME), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                b.addAction(0, if (hold) tr("Tạm dừng", "Pause") else if (r!!.st == St.PAUSE) tr("Phát tiếp", "Resume") else tr("Phát", "Play"), act)
            }
            return b.build()
        }

        private fun ui(op: () -> Unit) { if (Looper.myLooper() == Looper.getMainLooper()) op() else Handler(Looper.getMainLooper()).post(op) }
    }

    /** Lối gọi dịch vụ từ [KhoaRun]. */
    object Main : Player {
        override fun play(ctx: Context, id: String, from: Long) {
            // Dịch vụ đang sống thì phát luôn, không phải xin Android mở lại (lúc chạy nền có thể bị từ chối).
            current?.let { s -> ui { if (current === s) { s.foreground(); s.begin(id, from) } }; return }
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, KhoaService::class.java).setAction(PLAY).putExtra("id", id).putExtra("from", from))
            } catch (e: Exception) { Handler(Looper.getMainLooper()).post { KhoaRun.stop(ctx) } }
        }
        override fun pause() { current?.let { s -> if (s.ready) runCatching { s.mp?.pause() } } }
        override fun seek(ms: Long) { current?.let { s -> if (s.ready) runCatching { s.mp?.seekTo(ms, MediaPlayer.SEEK_CLOSEST) } } }
        override fun stop(ctx: Context) { current?.let { s -> ui { s.release() } } }
        override fun pos(): Long = current?.let { s -> if (s.ready) runCatching { s.mp?.currentPosition?.toLong() }.getOrNull() else null } ?: 0L
        override fun inCall(ctx: Context) = KhoaService.inCall(ctx)
        override fun refresh(ctx: Context) {
            val r = KhoaRun.state.value
            val s = current
            when {
                r == null || r.st == St.END -> s?.let { ui { it.end() } }
                s != null -> ui { if (current === s) s.foreground() }
                // Bài sắp phát thì lệnh phát tự mở dịch vụ; mở ở nền mà Android không cho thì thôi, báo thức tới giờ vẫn gọi được.
                r.st != St.PLAY && !KhoaRun.booting -> runCatching { ContextCompat.startForegroundService(ctx, Intent(ctx, KhoaService::class.java).setAction(HOLD)) }
            }
        }
    }
}
