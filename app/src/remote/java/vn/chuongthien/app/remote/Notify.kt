package vn.chuongthien.app.remote

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import vn.chuongthien.app.R
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.shown
import vn.chuongthien.app.tr

/**
 * Thông báo của Bell Remote (bản 1.6, Mẫu 13.6): chuông không kêu, pin yếu, sắp kêu, vừa kêu xong, mất liên lạc; mỗi thông báo
 * có nút xử lý ngay. Tin gõ cửa chỉ báo "có việc", nội dung app tự hỏi lại ([poll]).
 */
object Notify {
    private const val LOUD = "bao-co-tieng"
    private const val QUIET = "bao-chi-rung"
    private const val RING = "dang-keu"
    private const val ID_RING = 50
    private const val ID_EVENT = 1_000_000

    /** Một nút trên thông báo: lệnh gửi máy chuông, hoặc mở màn gọi điện. */
    data class Button(val label: String, val type: String, val body: JSONObject? = null)
    data class Note(val tag: String, val title: String, val text: String, val buttons: List<Button> = emptyList(), val timeout: Long = 0)

    fun can(ctx: Context) = Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(LOUD, tr("Báo có tiếng", "Alerts with sound"), NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(QUIET, tr("Báo chỉ rung", "Alerts, vibrate only"), NotificationManager.IMPORTANCE_HIGH).apply { setSound(null, null); enableVibration(true); vibrationPattern = longArrayOf(0, 300, 200, 300) })
        nm.createNotificationChannel(NotificationChannel(RING, tr("Chuông vừa đánh từ xa", "Bell rung from here"), NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null) })
    }

    /** Nội dung thông báo của một việc [e] (một dòng của `events`); null là không báo. */
    fun note(ctx: Context, e: JSONObject): Note? {
        val c = RemoteCore.Conf(ctx)
        val d = e.optJSONObject("data") ?: JSONObject()
        val bell = e.optString("bell"); val at = e.optLong("at"); val name = d.optString("name")
        val now = System.currentTimeMillis()
        return when (e.optString("type")) {
            "missed" -> Note("$bell-missed", (if (d.optBoolean("cut")) tr("Chuông %s bị ngắt giữa chừng", "The %s bell was cut off") else tr("Chuông %s không kêu", "The %s bell did not ring")).format(dayHm(at)), listOf(name, shown(d.optString("why"))).filter { it.isNotBlank() }.joinToString(". "),
                if (now - at in 0..LATE_MS && !d.optBoolean("cut")) listOf(
                    Button(tr("Đánh bù", "Ring it now"), "missed", JSONObject().put("at", at).put("do", "ring")),
                    Button(tr("Bỏ qua", "Skip"), "missed", JSONObject().put("at", at).put("do", "skip")),
                ) else emptyList())
            "battery" -> if (!c.battery) null else Note("$bell-battery", tr("Pin %d%%, chưa cắm sạc", "Battery %d%%, not charging").format(d.optInt("pct")), tr("Hết pin thì chuông không kêu.", "If it runs out, the bells will not ring."), listOfNotNull(callButton(c, bell)))
            // Báo trễ quá giờ chuông thì thôi.
            "soon" -> if (!c.soon || at <= now) null else Note("$bell-soon", tr("Sắp kêu: %s %s", "Coming up: %s %s").format(Scheduler.hhmm(at), name), tr("Buổi thiền chưa xong?", "Is the sitting not over yet?"), listOf(
                Button(tr("Muộn 10 phút", "10 min later"), "shift", JSONObject().put("delta", 10).put("all", false).put("at", at)),
                Button(tr("Bỏ qua chuông này", "Skip this bell"), "skip", JSONObject().put("at", at)),
            ), timeout = at - now)
            "rang" -> if (!c.rang || e.optLong("age") > 30 * 60_000L) null else Note("$bell-rang", tr("Đã kêu: %s %s", "Rang: %s %s").format(Scheduler.hhmm(at), name), if (d.optBoolean("stopped")) tr("Có người bấm dừng sớm.", "Someone stopped it early.") else "")
            "lost" -> Note("$bell-lost", tr("Mất liên lạc từ %s", "No contact since %s").format(dayHm(at)), tr("Nếu máy còn bật, chuông vẫn kêu theo lịch.", "If the device is still on, bells follow the schedule."), listOfNotNull(callButton(c, bell)))
            else -> null
        }
    }

    private fun callButton(c: RemoteCore.Conf, bell: String) = c.near(bell)?.let { Button(tr("Gọi %s", "Call %s").format(it.first.ifBlank { tr("người trực", "the attendant") }), "call", JSONObject().put("phone", it.second)) }

    private val lock = Mutex()

    /** Hỏi việc mới từ lần trước rồi hiện thông báo. Lần đầu chỉ ghi mốc, không báo việc cũ. */
    suspend fun poll(ctx: Context) = lock.withLock {
        val c = RemoteCore.Conf(ctx)
        val first = c.lastEvent < 0
        val r = RemoteCore.call(ctx, "GET", "events?after=" + c.lastEvent)
        if (!r.ok) return@withLock
        c.lastEvent = r.json.optLong("last", c.lastEvent)
        if (first) return@withLock
        val a = r.json.optJSONArray("items") ?: return@withLock
        // Nhiều việc cùng loại của một máy: chỉ báo việc mới nhất, thông báo sau thay thông báo trước.
        for (i in 0 until a.length()) { val e = a.getJSONObject(i); note(ctx, e)?.let { show(ctx, e.optString("bell"), e.optString("name"), it) } }
    }

    private fun open(ctx: Context, bell: String) = PendingIntent.getActivity(ctx, bell.hashCode(), Intent(ctx, RemoteActivity::class.java).setAction(Intent.ACTION_VIEW)
        .setData(Uri.parse("bellremote://may/$bell")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun show(ctx: Context, bell: String, bellName: String, n: Note) {
        if (!can(ctx)) return
        channels(ctx)
        val b = Notification.Builder(ctx, if (RemoteCore.Conf(ctx).vibrateOnly) QUIET else LOUD).setSmallIcon(R.drawable.ic_bell)
            .setSubText(bellName).setContentTitle(n.title).setContentText(n.text).setStyle(Notification.BigTextStyle().bigText(n.text))
            .setContentIntent(open(ctx, bell)).setAutoCancel(true)
        if (n.timeout > 0) b.setTimeoutAfter(n.timeout)
        n.buttons.forEachIndexed { i, x -> b.addAction(action(ctx, bell, n.tag, ID_EVENT, i, x)) }
        runCatching { ctx.getSystemService(NotificationManager::class.java).notify(n.tag, ID_EVENT, b.build()) }
    }

    private fun action(ctx: Context, bell: String, tag: String, id: Int, i: Int, x: Button): Notification.Action {
        val uri = Uri.parse("bellremote://viec/$tag/$i")
        val pi = if (x.type == "call") PendingIntent.getActivity(ctx, 0, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(x.body!!.optString("phone")))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        else PendingIntent.getBroadcast(ctx, 0, Intent(ctx, RemoteActReceiver::class.java).setAction("lam").setData(uri).putExtra("bell", bell).putExtra("tag", tag).putExtra("id", id)
            .putExtra("type", x.type).putExtra("body", x.body?.toString()), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Action.Builder(null as android.graphics.drawable.Icon?, x.label, pi).build()
    }

    /** Vừa đánh chuông từ đây: thông báo có nút DỪNG, tự mất khi chuông kêu xong. */
    fun ringing(ctx: Context, dev: RemoteCore.Dev, track: String, ms: Long) {
        if (!can(ctx)) return
        channels(ctx)
        val vol = dev.status.optInt("volume", 80)
        val b = Notification.Builder(ctx, RING).setSmallIcon(R.drawable.ic_bell).setSubText(dev.label).setContentTitle(tr("Máy đang kêu", "The device is ringing")).setContentText("♪ $track")
            .setContentIntent(open(ctx, dev.id)).setTimeoutAfter(ms).setAutoCancel(true)
            .addAction(action(ctx, dev.id, "keu", ID_RING, 0, Button(tr("DỪNG", "STOP"), "stop")))
            .addAction(action(ctx, dev.id, "keu", ID_RING, 1, Button(tr("Nhỏ lại", "Softer"), "volume", JSONObject().put("pct", (vol - 10).coerceAtLeast(10)))))
        runCatching { ctx.getSystemService(NotificationManager::class.java).notify("keu", ID_RING, b.build()) }
    }

    fun clearRinging(ctx: Context) = runCatching { ctx.getSystemService(NotificationManager::class.java).cancel("keu", ID_RING) }

    /** Kết quả của một nút bấm trên thông báo, thay vào chỗ thông báo cũ. */
    internal fun result(ctx: Context, bell: String, tag: String, id: Int, text: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        channels(ctx)
        val b = Notification.Builder(ctx, RING).setSmallIcon(R.drawable.ic_bell).setContentTitle(text).setSubText(RemoteCore.cached(ctx).items.firstOrNull { it.id == bell }?.label)
            .setContentIntent(open(ctx, bell)).setAutoCancel(true).setTimeoutAfter(60_000)
        runCatching { nm.notify(tag, id, b.build()) }
    }
}

/** Bấm nút trên thông báo: gửi lệnh, chờ máy trả lời rồi ghi kết quả vào chỗ thông báo đó. */
class RemoteActReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val app = ctx.applicationContext
        val bell = i.getStringExtra("bell") ?: return
        val type = i.getStringExtra("type") ?: return
        val tag = i.getStringExtra("tag").orEmpty(); val id = i.getIntExtra("id", 0)
        val body = i.getStringExtra("body")?.let { runCatching { JSONObject(it) }.getOrNull() }
        Notify.result(app, bell, tag, id, tr("Đang gửi…", "Sending…"))
        val done = goAsync()
        bg.launch {
            // Android cho nhận tin tối đa 10 giây ở nền trước khi coi là treo: chờ trả lời 8 giây.
            val t = withTimeoutOrNull(9_000) {
                when (val s = RemoteCore.command(app, bell, type, body, ttl = 8_000)) {
                    is RemoteCore.Send.Sent -> when (val st = RemoteCore.await(app, bell, s.cid, 7_500, 1_000)) {
                        is RemoteCore.State.Done -> tr("Máy đã nhận ✓", "The device got it ✓")
                        is RemoteCore.State.Failed -> errorText(st.result)
                        else -> null
                    }
                    RemoteCore.Send.NeedsUpdate -> needUpdate()
                    is RemoteCore.Send.Error -> s.message
                    RemoteCore.Send.Net -> noContact()
                }
            } ?: tr("Máy không trả lời nên chưa làm gì. Mở app để thử lại.", "The device did not answer, so nothing was done. Open the app to retry.")
            Notify.result(app, bell, tag, id, t)
            done.finish()
        }
    }

    private companion object { val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO) }
}

/** Tin gõ cửa gửi tới Bell Remote: có việc của máy chuông. */
class RemoteWakeService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val t = message.data["t"].orEmpty()
        if (t == "khoa") { vn.chuongthien.app.khoa.KhoaFile.work(applicationContext); return }
        runCatching { runBlocking { withTimeoutOrNull(18_000) { if (t == "event") Notify.poll(applicationContext) } } }
    }

    override fun onNewToken(token: String) {
        runCatching { runBlocking { withTimeoutOrNull(18_000) { if (RemoteCore.Conf(applicationContext).id.isNotEmpty()) RemoteCore.sendMe(applicationContext) } } }
    }
}
