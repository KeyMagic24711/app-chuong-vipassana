package vn.chuongthien.app.khoa

import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import vn.chuongthien.app.data.Prefs
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** Bản 2.0: dịch vụ phát thật (máy phát của Robolectric): app khác phát tiếng, cuộc gọi, mất loa, máy tắt app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KhoaServiceTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val am get() = ctx.getSystemService(AudioManager::class.java)
    private var now = 0L
    private lateinit var svc: ServiceController<KhoaService>
    private var last: MediaPlayer? = null
    private val a = "00000000000000a1"; private val b = "00000000000000a2"

    private fun at(h: Int, m: Int) = LocalDate.now().atTime(h, m).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before fun up() {
        Khoa.sp(ctx).edit().clear().commit()
        KhoaRun.forget(); KhoaRun.player = KhoaService.Main
        KhoaFile.vault = object : Vault {
            override fun wrap(b: ByteArray) = android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP)
            override fun unwrap(s: String): ByteArray = android.util.Base64.decode(s, android.util.Base64.NO_WRAP)
        }
        val dir = File(ctx.noBackupFilesDir, "kh").apply { deleteRecursively(); mkdirs() }
        for (x in listOf(a, b)) { File(dir, "$x.d").writeBytes(ByteArray(1000)); File(dir, "$x.k").writeText(JSONObject().put("ver", 1).put("k", KhoaFile.vault.wrap(ByteArray(48))).toString()) }
        val k = JSONObject().put("id", "k").put("name", "K").put("days", 1).put("ver", 1).put("lich", JSONArray("""[[{"t":"09:00","b":"$a"},{"t":"10:00","b":"$b"}]]"""))
            .put("bai", JSONArray(listOf(a, b).map { JSONObject().put("id", it).put("file", "$it.mp3").put("title", it).put("ms", 1_800_000).put("size", 1000).put("ver", 1) }))
        Khoa.sp(ctx).edit().putString("state", Khoa.ON).putLong("okAt", System.currentTimeMillis()).putString("khoa", JSONArray().put(k).toString()).commit()
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(1_800_000, 0) }
        ShadowMediaPlayer.setCreateListener { p, _ -> last = p }
        am.mode = AudioManager.MODE_NORMAL
        now = at(8, 50); Khoa.clock = { now }
        svc = Robolectric.buildService(KhoaService::class.java).create()
        KhoaRun.start(ctx, Khoa.list(ctx).single(), 0, Run.DONG)
        idle()
    }

    @After fun down() {
        KhoaRun.finish(ctx); idle(); runCatching { svc.destroy() }
        KhoaRun.forget(); KhoaFile.vault = KeystoreVault; Khoa.clock = { System.currentTimeMillis() }
        am.mode = AudioManager.MODE_NORMAL
        Prefs(ctx).apply { holdFrom = 0; holdUntil = 0 }
        Khoa.sp(ctx).edit().clear().commit()
    }

    private fun idle(ms: Long = 0) = shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)
    private val st get() = KhoaRun.state.value!!.st
    private fun playing() = last?.let { !shadowOf(it).state.let { s -> s == ShadowMediaPlayer.State.END } && it.isPlaying } == true
    private fun play() { now = at(9, 0); KhoaRun.tick(ctx); idle(50); assertEquals(St.PLAY, st); assertTrue(playing()) }
    private fun focus(c: Int) { shadowOf(am).lastAudioFocusRequest!!.listener.onAudioFocusChange(c); idle(3_000) }
    private fun title() = shadowOf(svc.get()).lastForegroundNotification.extras.getString("android.title")

    @Test fun otherAppsDoNotStopIt() {
        assertEquals("Bài kế lúc 09:00", title())
        play(); assertEquals("Đang phát", title())
        for (c in listOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS)) { focus(c); assertTrue("$c", playing()); assertEquals(St.PLAY, st) }
    }

    @Test fun callStopsAndResumesItself() {
        play()
        am.mode = AudioManager.MODE_IN_COMMUNICATION; idle(2_500)
        assertEquals(St.CALL, st); assertFalse(playing()); assertTrue(title()!!.contains("cuộc gọi"))
        am.mode = AudioManager.MODE_NORMAL; idle(4_000)
        assertEquals(St.PLAY, st); assertTrue(playing()); assertEquals("Đang phát", title())
    }

    @Test fun lostSpeakerWaits() {
        play()
        ctx.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); idle(100)
        assertEquals(St.LOST, st); assertFalse(playing())
        idle(20_000); assertEquals(St.LOST, st)
        shadowOf(am).addOutputDevice(org.robolectric.shadows.AudioDeviceInfoBuilder.newBuilder().setType(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP).build(), true)
        idle(2_000)
        assertEquals(St.PLAY, st); assertTrue(playing())
    }

    @Test fun systemRestartResumes() {
        play()
        now += 6_000; idle(2_000)
        // Máy tắt app: mất hết bộ nhớ, rồi Android dựng lại dịch vụ với lệnh rỗng.
        svc.destroy(); KhoaRun.forget()
        svc = Robolectric.buildService(KhoaService::class.java).create()
        assertEquals(android.app.Service.START_STICKY, svc.get().onStartCommand(null, 0, 1)); idle(100)
        assertEquals(St.PLAY, st); assertTrue(playing())
    }

    @Test fun finishClosesService() {
        play(); KhoaRun.finish(ctx); idle(100)
        assertTrue(shadowOf(svc.get()).isStoppedBySelf); assertTrue(shadowOf(svc.get()).isForegroundStopped)
        assertFalse(playing())
    }

    @Test fun waitsAliveBetweenTracks() {
        play(); now = at(9, 30)
        shadowOf(last!!).invokeCompletionListener(); idle(100)
        assertEquals(St.DONE, st); assertFalse("chờ bài kế thì dịch vụ vẫn sống", shadowOf(svc.get()).isStoppedBySelf); assertEquals("Bài kế lúc 10:00", title())
        now = at(10, 0); idle(16_000)
        assertEquals(St.PLAY, st); assertTrue(playing())
    }
}
