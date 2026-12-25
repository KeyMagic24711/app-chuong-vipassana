package vn.chuongthien.app.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.shown
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.tr
import vn.chuongthien.app.ui.UiMain
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tình trạng liên lạc với máy chuông (Mẫu 13.6). */
enum class Net {
    /** Đang hỏi máy. */ BUSY,
    /** Máy có mạng và trả lời. */ OK,
    /** Mới liên lạc gần đây nhưng lần này không trả lời. */ SILENT,
    /** Máy tắt mạng, chuyện bình thường. */ OFF,
    /** Máy được đặt "luôn có mạng" mà mất liên lạc. */ LOST,
    /** Điện thoại này chưa có mạng. */ PHONE,
    /** Điện thoại có mạng mà vẫn không hỏi được. */ DOWN;

    /** Không điều khiển ngay được: màn chính đổi sang kiểu "Máy đang tự chạy". */
    val away get() = this == OFF || this == LOST || this == PHONE || this == DOWN
}

/** Im lâu hơn chừng này (máy chuông tự hỏi mỗi 15 phút) và hỏi cũng không trả lời thì coi là đã tắt mạng. */
const val AWAY_MS = 40 * 60_000L

fun netState(phone: Boolean, down: Boolean, busy: Boolean, noReply: Boolean, silentFor: Long, alwaysOnline: Boolean): Net = when {
    !phone -> Net.PHONE
    down -> Net.DOWN
    busy -> Net.BUSY
    noReply && silentFor > AWAY_MS -> if (alwaysOnline) Net.LOST else Net.OFF
    noReply -> Net.SILENT
    else -> Net.OK
}

/** Giờ (hôm nay) hay ngày/tháng (hôm khác) của lần liên lạc cuối. */
fun since(at: Long): String {
    if (at <= 0) return tr("lâu rồi", "a while ago")
    val today = SimpleDateFormat("yyyyMMdd", Locale.US)
    return if (today.format(Date(at)) == today.format(Date())) Scheduler.hhmm(at) else SimpleDateFormat("dd/MM", Locale.US).format(Date(at))
}

/** Dòng liên lạc ở phần dưới ô chuông kế tiếp (Mẫu 44). */
fun netText(n: Net, seen: Long, now: Long, justNow: Boolean): String = when (n) {
    Net.BUSY -> tr("Đang liên lạc với máy…", "Contacting the device…")
    Net.PHONE -> tr("Điện thoại này chưa có mạng", "This phone is offline")
    Net.DOWN -> tr("Không có liên lạc", "No connection")
    Net.SILENT -> tr("Máy không trả lời", "The device is not answering")
    Net.LOST, Net.OFF -> tr("Liên lạc lần cuối %s", "Last contact %s").format(since(seen))
    Net.OK -> {
        val m = ((now - seen) / 60_000).coerceAtLeast(0)
        when {
            justNow || m < 1 -> tr("Máy vừa trả lời", "The device just answered")
            m < 60 -> tr("Liên lạc %d phút trước", "Heard from %d min ago").format(m)
            else -> tr("Liên lạc lần cuối %s", "Last contact %s").format(since(seen))
        }
    }
}

/** Chữ góc phải trên của ô chuông kế tiếp; null khi chưa biết chắc. */
fun netMark(n: Net): String? = when (n) {
    Net.OK -> tr("Có mạng", "Online")
    Net.OFF, Net.LOST -> tr("Không có mạng", "Offline")
    else -> null
}

/** Một việc cần chú ý, mỗi lần chỉ hiện việc quan trọng nhất. */
sealed interface Alert {
    data object Lost : Alert
    data object RingFailed : Alert
    /** Một chuông vừa lỡ (dưới 2 giờ): đánh bù được. */
    data class Missed(val id: Long, val at: Long, val name: String, val why: String) : Alert
    /** Chuông lỡ từ trước, máy báo lại lúc có mạng. */
    data class MissedBefore(val ids: List<Long>, val at: Long, val name: String, val why: String) : Alert
    data class Low(val pct: Int) : Alert
    data class Paused(val until: Long) : Alert
    /** Máy đang tạm tắt chuông mà không bật lại từ đây được. */
    data object Held : Alert
}

const val LATE_MS = 2 * 3600_000L

fun alertOf(s: JSONObject, net: Net, alwaysOnline: Boolean, ringFailed: Boolean, lowSeen: Boolean, now: Long): Alert? {
    if (net == Net.LOST || net == Net.OFF && alwaysOnline) return Alert.Lost
    if (net.away) return null
    if (ringFailed) return Alert.RingFailed
    val m = s.optJSONArray("missed") ?: JSONArray()
    if (m.length() > 0) {
        val last = m.getJSONObject(m.length() - 1)
        // "why" có thể ghi cả hai ngôn ngữ: máy chuông lưu song ngữ, ở đây chỉ hiện ngôn ngữ đang dùng.
        val why = shown(last.optString("why"))
        return if (m.length() == 1 && now - last.optLong("at") in 0..LATE_MS) Alert.Missed(last.optLong("id"), last.optLong("at"), last.optString("name"), why)
        else Alert.MissedBefore(List(m.length()) { m.getJSONObject(it).optLong("id") }, last.optLong("at"), last.optString("name"), why)
    }
    if (s.optBoolean("held")) return Alert.Held
    if (s.has("battery") && s.optInt("battery") < vn.chuongthien.app.tuxa.Events.LOW && !s.optBoolean("charging") && !lowSeen) return Alert.Low(s.optInt("battery"))
    if (s.optLong("pauseUntil") > now) return Alert.Paused(s.optLong("pauseUntil"))
    return null
}

/** Lựa chọn của khóa như máy chuông báo, để dùng chung khối ở Hôm nay. */
fun optState(o: JSONObject) = vn.chuongthien.app.data.CourseOpt.State(
    if (o.isNull("early")) null else o.optBoolean("early"), if (o.isNull("doha")) null else o.optBoolean("doha"),
    vn.chuongthien.app.data.CourseOpt.Sit(0, o.optString("usual"), o.optString("other"), emptyList()), o.optInt("dohaAt"))

/** Chữ của lỗi máy chuông trả về cho Xử lý nhanh. */
fun errorText(r: JSONObject): String = when (r.optString("error")) {
    "unsupported" -> needUpdate()
    "held", "paused" -> tr("Máy đang tạm tắt chuông.", "The device has its bells paused.")
    "ringing" -> tr("Máy đang kêu chuông khác.", "The device is already ringing.")
    "moved" -> tr("Chuông kế tiếp vừa đổi. Xem lại rồi bấm lần nữa.", "The next bell just changed. Check it and try again.")
    "none" -> tr("Hôm nay không còn chuông nào.", "No more bells today.")
    "shift" -> r.optString("text")
    "late" -> tr("Máy nhận trễ nên không làm. Thử lại.", "The device got it too late, so nothing was done. Try again.")
    "changed", "gone" -> tr("Không hoàn tác được nữa vì máy đã đổi thêm.", "Cannot undo: the device has changed since.")
    "optgone" -> tr("Máy không còn hỏi mục này.", "The device is no longer asking this.")
    "optclash" -> tr("Đổi giờ này làm hai chuông trùng nhau nên chưa đổi.", "This would make two bells overlap, so nothing changed.")
    "nopin" -> tr("Máy chưa có mã PIN. Đặt mã PIN trước.", "The device has no PIN yet. Set one first.")
    else -> tr("Máy chưa làm được. Thử lại.", "The device could not do that. Try again.")
}

/**
 * Màn điều khiển một máy chuông (bản 1.6): giữ trạng thái máy, tình trạng liên lạc và lệnh đang gửi. Màn hình chỉ đọc và gọi hàm ở đây.
 * Lệnh đánh chuông chỉ sống [RING_TTL]: máy không trả lời trong lúc đó thì hủy, không bao giờ kêu trễ.
 */
class Ctl(private val ctx: Context, dev: RemoteCore.Dev, private val scope: CoroutineScope) {
    private val conf = RemoteCore.Conf(ctx)

    var dev by mutableStateOf(dev); private set
    var phone by mutableStateOf(phoneOnline(ctx)); private set
    private var down by mutableStateOf(false)
    private var asking by mutableIntStateOf(0)
    private var noReply by mutableStateOf(false)
    private var answeredAt by mutableStateOf(0L)

    /** Đang gửi lệnh đánh chuông. */
    var sending by mutableStateOf(false); private set
    var ringFailed by mutableStateOf(false); private set
    /** Đang gửi lệnh khác (dời giờ, tạm tắt…): khóa các nút đó, không khóa Dừng. */
    var busy by mutableStateOf(false); private set
    var ring by mutableStateOf<Ring?>(null); private set
    var msg by mutableStateOf<Msg?>(null)
    var lowSeen by mutableStateOf(conf.lowSeen(dev.id)); private set
    private var ringJob: Job? = null

    /** Máy đang kêu: [endAt] theo đồng hồ chạy của điện thoại này. */
    data class Ring(val name: String, val track: String, val at: Long, val mine: Boolean, val endAt: Long, val total: Long)
    class Msg(val text: String, val action: String? = null, val run: (() -> Unit)? = null)

    val status get() = dev.status
    fun serverNow() = System.currentTimeMillis() + conf.skew
    val net: Net get() = netState(phone, down, asking > 0 || sending, noReply, serverNow() - dev.seen, dev.online)
    val alert: Alert? get() = alertOf(status, net, dev.online, ringFailed, lowSeen, System.currentTimeMillis())
    fun netLine() = netText(net, dev.seen - conf.skew, System.currentTimeMillis(), answeredAt > 0 && SystemClock.elapsedRealtime() - answeredAt < 60_000)

    private fun take(s: JSONObject?) {
        if (s == null || !s.has("at")) return
        dev = dev.copy(status = s, seen = serverNow())
        RemoteCore.remember(ctx, dev)
        noReply = false; down = false; answeredAt = SystemClock.elapsedRealtime()
        read()
    }

    /** Đọc phần "đang kêu" và pin từ trạng thái máy vừa gửi. */
    private fun read() {
        val s = status
        if (s.optBoolean("charging") && lowSeen) { conf.setLowSeen(dev.id, false); lowSeen = false }
        val left = s.optLong("ringLeft")
        if (s.has("ringing") && left > 0) {
            val cur = ring
            val end = SystemClock.elapsedRealtime() + left
            ring = Ring(s.optString("ringing"), s.optString("ringTrack"), s.optLong("ringAt"), cur?.mine == true, end, maxOf(cur?.total ?: 0L, left))
        } else if (!s.has("ringing")) ring = null
    }

    /** Lấy trạng thái mới nhất từ máy chủ (không đánh thức máy chuông). */
    suspend fun refresh() {
        phone = phoneOnline(ctx)
        if (!phone) return
        val l = RemoteCore.devices(ctx)
        down = l.offline
        val d = l.items.firstOrNull { it.id == dev.id } ?: return
        if (l.offline) return
        val fresh = d.status.optLong("at") != status.optLong("at")
        dev = if (fresh || d.seen >= dev.seen) d else dev.copy(name = d.name, online = d.online)
        if (serverNow() - d.seen < 60_000) noReply = false
        if (fresh) read()
    }

    /** Hỏi máy: "có đó không?". Máy có mạng trả lời trong vài giây. */
    fun ping() = scope.launch(UiMain) { ask() }

    suspend fun ask() {
        phone = phoneOnline(ctx)
        if (!phone || asking > 0) return
        asking++
        try {
            when (val s = RemoteCore.command(ctx, dev.id, "ping", ttl = RING_TTL)) {
                is RemoteCore.Send.Sent -> { down = false; settle(wait(s.cid)) }
                RemoteCore.Send.Net -> down = true
                RemoteCore.Send.NeedsUpdate -> noReply = false
                is RemoteCore.Send.Error -> {}
            }
        } finally { asking-- }
    }

    private fun settle(st: RemoteCore.State): RemoteCore.State {
        when (st) {
            is RemoteCore.State.Done -> take(st.result.optJSONObject("status") ?: st.result.takeIf { it.has("at") && it.has("volume") } ?: status)
            // App chuông cũ không hiểu lệnh mới nhưng có trả lời, vậy là máy có mạng.
            is RemoteCore.State.Failed -> { st.result.optJSONObject("status")?.let { take(it) } ?: run { noReply = false; answeredAt = SystemClock.elapsedRealtime(); dev = dev.copy(seen = serverNow()) } }
            RemoteCore.State.Net -> down = true
            RemoteCore.State.Cancelled -> {}
            else -> noReply = true
        }
        return st
    }

    private suspend fun wait(cid: String, ms: Long = RING_TTL + 1_000): RemoteCore.State = RemoteCore.await(ctx, dev.id, cid, ms, STEP)

    /** Đánh chuông [n] tiếng. Bấm Dừng trong lúc đang gửi thì lệnh này bị hủy. */
    fun ringNow(n: Int) {
        if (sending) return
        ringFailed = false; msg = null; sending = true
        ringJob = scope.launch(UiMain) {
            try {
                when (val s = RemoteCore.command(ctx, dev.id, "ring", JSONObject().put("uri", "raw:bell_$n"), ttl = RING_TTL)) {
                    is RemoteCore.Send.Sent -> rung(wait(s.cid))
                    RemoteCore.Send.Net -> { phone = phoneOnline(ctx); down = phone; ringFailed = phone; if (!phone) msg = Msg(tr("Điện thoại này chưa có mạng.", "This phone is offline.")) }
                    RemoteCore.Send.NeedsUpdate -> msg = Msg(needUpdate())
                    is RemoteCore.Send.Error -> msg = Msg(s.message)
                }
            } finally { sending = false }
        }
    }

    private fun rung(st: RemoteCore.State) {
        settle(st)
        when (st) {
            is RemoteCore.State.Done -> {
                val ms = st.result.optLong("ms").coerceAtLeast(2_000)
                val now = SystemClock.elapsedRealtime()
                ring = Ring("", st.result.optString("name"), System.currentTimeMillis(), true, now + ms, ms)
                Notify.ringing(ctx, dev, st.result.optString("name"), ms)
            }
            is RemoteCore.State.Failed -> msg = Msg(errorText(st.result))
            RemoteCore.State.Cancelled -> {}
            else -> ringFailed = true
        }
    }

    /** Đánh bù chuông lỡ. */
    fun makeUp(a: Alert.Missed) = quick("missed", JSONObject().put("id", a.id).put("do", "ring"), ttl = RING_TTL) {
        ring = ring ?: Ring(a.name, "", a.at, true, SystemClock.elapsedRealtime() + 20_000, 20_000)
        null
    }

    /** Dừng chuông: hủy luôn lệnh đánh còn đang gửi. Luôn bấm được. */
    fun stop() {
        val wasSending = sending
        ringFailed = false
        scope.launch(UiMain) {
            asking++
            try {
                when (val s = RemoteCore.command(ctx, dev.id, "stop", ttl = RING_TTL)) {
                    is RemoteCore.Send.Sent -> {
                        if (s.cancelled > 0 && ring == null) {
                            ringJob?.cancel(); sending = false
                            msg = Msg(tr("Đã hủy, chuông không kêu.", "Cancelled; the bell will not ring."))
                            return@launch
                        }
                        val was = ring != null || wasSending
                        val st = settle(wait(s.cid))
                        msg = Msg(when (st) {
                            is RemoteCore.State.Done -> {
                                ringJob?.cancel(); sending = false; ring = null
                                Notify.clearRinging(ctx)
                                if (st.result.optBoolean("was", was)) tr("Đã dừng chuông. Máy đã nhận ✓", "Bell stopped. The device got it ✓")
                                else tr("Máy đã nhận lệnh dừng. Lúc này không có chuông nào kêu.", "The device got it. No bell is ringing now.")
                            }
                            is RemoteCore.State.Failed -> errorText(st.result)
                            else -> tr("Máy không trả lời. Bấm lại, hoặc nhờ người ở gần máy.", "The device is not answering. Tap again, or ask someone near it.")
                        })
                    }
                    RemoteCore.Send.NeedsUpdate -> msg = Msg(needUpdate())
                    else -> { phone = phoneOnline(ctx); down = phone; msg = Msg(noContact()) }
                }
            } finally { asking-- }
        }
    }

    /**
     * Gửi một việc Xử lý nhanh, xong thì hiện chữ [text] (null là không hiện). Máy trả về `undo` thì có nút Hoàn tác.
     * Máy không trả lời trong hạn thì lệnh hết hiệu lực, không làm trễ.
     */
    fun quick(type: String, body: JSONObject? = null, ttl: Long = RING_TTL, text: (JSONObject) -> String?) {
        if (busy) return
        busy = true; msg = null
        scope.launch(UiMain) {
            asking++
            try {
                when (val s = RemoteCore.command(ctx, dev.id, type, body, ttl = ttl)) {
                    is RemoteCore.Send.Sent -> when (val st = settle(wait(s.cid, ttl + 1_000))) {
                        is RemoteCore.State.Done -> {
                            val undo = st.result.optString("undo")
                            text(st.result)?.let { t ->
                                msg = if (undo.isEmpty()) Msg(t) else Msg(t, tr("Hoàn tác", "Undo")) {
                                    quick("undo", JSONObject().put("id", undo)) { tr("Đã hoàn tác ✓", "Undone ✓") }
                                }
                            }
                        }
                        is RemoteCore.State.Failed -> msg = Msg(errorText(st.result))
                        else -> msg = Msg(tr("Máy không trả lời nên chưa đổi gì.", "The device did not answer, so nothing changed."))
                    }
                    RemoteCore.Send.NeedsUpdate -> msg = Msg(needUpdate())
                    is RemoteCore.Send.Error -> msg = Msg(s.message)
                    RemoteCore.Send.Net -> { phone = phoneOnline(ctx); down = phone; msg = Msg(noContact()) }
                }
            } finally { asking--; busy = false }
        }
    }

    val nextAt get() = status.optJSONObject("next")?.optLong("at") ?: 0L

    fun shift(min: Int) = quick("shift", JSONObject().put("delta", min).put("all", false).put("at", nextAt)) { r ->
        vn.chuongthien.app.ui.shiftedText(r.optInt("n", 1), min) + " ✓"
    }

    fun skipNext() = quick("skip", JSONObject().put("at", nextAt)) { r -> tr("Đã bỏ qua chuông %s %s ✓", "Skipped the %s %s bell ✓").format(r.optString("time"), vn.chuongthien.app.data.Names.bell(r.optString("name"))) }

    /** Hai lựa chọn của khóa đang chạy mà máy chuông còn đang hỏi (từ Ngày -1 tới trước giờ thiền chung chiều Ngày 1). */
    val opt: JSONObject? get() = status.optJSONObject("opt")?.takeIf { it.optLong("until") > serverNow() }
    fun setOpt(early: Boolean? = null, doha: Boolean? = null) {
        val o = opt ?: return
        val b = JSONObject().put("run", o.optLong("run")).apply { early?.let { put("early", it) }; doha?.let { put("doha", it) } }
        val s = optState(o)
        quick("course_opt", b) { vn.chuongthien.app.data.CourseOpt.said(s, early, doha) + " ✓" }
    }

    fun pause(until: Long) = quick("pause", JSONObject().put("until", until)) { tr("Đã tạm tắt đến %s ✓", "Paused until %s ✓").format(untilText(until)) }
    fun resume() = quick("resume") { tr("Đã bật lại chuông ✓", "Bells are back on ✓") }
    fun getSounds() = quick("sounds_get") { r -> if (r.optInt("n") == 0) tr("Máy đã đủ nhạc ✓", "All sounds are there ✓") else if (r.optBoolean("wifi")) tr("Máy đang dùng dữ liệu di động, có Wi-Fi là tự tải.", "The device is on mobile data; it downloads once on Wi-Fi.") else tr("Máy đang tải %d bài ✓", "The device is downloading %d sounds ✓").format(r.optInt("n")) }
    fun volume(pct: Int) = quick("volume", JSONObject().put("pct", pct.coerceIn(10, 100))) { tr("Âm lượng máy chuông: %d%% ✓", "Bell volume: %d%% ✓").format(pct.coerceIn(10, 100)) }
    /** Kêu thử 1 tiếng ở mức âm lượng hiện tại. */
    fun tryBell() = quick("test_bell", JSONObject().put("uri", "raw:bell_1")) { tr("Máy chuông đang kêu thử 1 tiếng.", "The device is playing one test bell.") }

    /** Xem mã PIN đang dùng ở máy chuông: mã đi qua máy chủ ở dạng đã mã hóa cho đúng lần hỏi này. Trả về (mã, lời báo khi không có mã). */
    suspend fun seePin(): Pair<String?, String?> {
        val k = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { vn.chuongthien.app.tuxa.PinSeal.pair() }
        return when (val s = RemoteCore.command(ctx, dev.id, "pin_get", JSONObject().put("key", vn.chuongthien.app.tuxa.PinSeal.open(k)), ttl = RING_TTL)) {
            is RemoteCore.Send.Sent -> when (val st = settle(wait(s.cid))) {
                is RemoteCore.State.Done -> vn.chuongthien.app.tuxa.PinSeal.unseal(st.result.optString("enc"), k)?.let { it to null } ?: (null to errorText(JSONObject()))
                is RemoteCore.State.Failed -> null to when (st.result.optString("error")) {
                    "nopin" -> tr("Máy này chưa đặt mã PIN.", "This device has no PIN yet.")
                    "nopinview" -> tr("Nhập đúng một lần ở máy chuông là xem được, hoặc đặt mã mới.", "Enter it correctly once on the bell phone to see it here, or set a new one.")
                    else -> errorText(st.result)
                }
                else -> null to tr("Máy không trả lời. Máy có mạng lại rồi thử lại.", "The device is not answering. Try again when it is online.")
            }
            RemoteCore.Send.NeedsUpdate -> null to needUpdate()
            is RemoteCore.Send.Error -> null to s.message
            RemoteCore.Send.Net -> null to noContact()
        }
    }

    fun seenMissed(ids: List<Long>) = quick("missed", JSONObject().put("ids", JSONArray(ids))) { null }
    fun lowDone() { conf.setLowSeen(dev.id, true); lowSeen = true }
    fun dismissRingFailed() { ringFailed = false }

    /** Hết giờ kêu: bỏ khung "đang kêu"; chuông do mình đánh thì báo đã kêu xong. */
    fun tick() {
        val r = ring ?: return
        if (SystemClock.elapsedRealtime() < r.endAt) return
        ring = null
        if (r.mine) msg = Msg(tr("Đã kêu xong ✓", "Finished ringing ✓"))
    }

    companion object {
        const val RING_TTL = 15_000L
        /** Hỏi kết quả lệnh cách nhau chừng này. */
        const val STEP = 1_000L
    }
}

fun untilText(until: Long): String {
    val c = java.util.Calendar.getInstance().apply { timeInMillis = until }
    return if (c.get(java.util.Calendar.HOUR_OF_DAY) == 0 && c.get(java.util.Calendar.MINUTE) == 0) tr("hết ngày", "the end of the day") else Scheduler.hhmm(until)
}

/** Điện thoại này có mạng không (chỉ hỏi Android, không gọi đi đâu). Không đọc được thì coi như có. */
fun phoneOnline(ctx: Context): Boolean = try {
    val cm = ctx.getSystemService(ConnectivityManager::class.java)
    val n = cm.activeNetwork
    n != null && cm.getNetworkCapabilities(n)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
} catch (_: Exception) { true }

/** "0:20" từ số mili giây còn lại. */
fun mmss(ms: Long): String { val s = ((ms + 999) / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }
