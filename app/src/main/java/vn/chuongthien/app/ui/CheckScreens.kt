package vn.chuongthien.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.alarm.Checks
import vn.chuongthien.app.alarm.Maint
import vn.chuongthien.app.alarm.RingService
import vn.chuongthien.app.alarm.Scheduler
import vn.chuongthien.app.data.AppDb
import vn.chuongthien.app.data.HistoryEntry
import vn.chuongthien.app.data.Plan
import vn.chuongthien.app.data.Prefs
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// ───────────────────────── Từng quyền (dùng chung cho Khắc phục sự cố và Thiết lập ban đầu) ─────────────────────────

/** Một dòng quyền (.kt trong mockup): dấu tích hoặc chấm than, tên, giải thích, nút Cho phép / Mở cài đặt. */
@Composable
private fun PermRow(it: Checks.Item, opened: Boolean, onAct: () -> Unit, onDone: () -> Unit, onRedo: () -> Unit, divider: Boolean) {
    LRow(
        it.title, it.sub,
        leading = { Kti(it.ok) },
        trailing = {
            if (!it.ok) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PBtn(it.button, onAct, size = 0)
                    if (it.manual && opened) Text(
                        "Đã bật xong", fontSize = 12.5.sp, color = Tok.accent, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickableLong(onDone, null).padding(4.dp),
                    )
                }
            } else if (it.manual) {
                Text(
                    "Làm lại", fontSize = 12.5.sp, color = Tok.accent,
                    modifier = Modifier.clickableLong(onRedo, null).padding(4.dp),
                )
            }
        },
        divider = divider,
    )
}

/** Danh sách quyền, tự đọc lại khi quay về app. */
@Composable
private fun CheckList(refreshKey: Int, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var refresh by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    val items = remember(resume, refresh, refreshKey) { Checks.items(ctx) }
    var opened by remember { mutableStateOf(false) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Checks.open(ctx, Checks.Kind.NOTIF)
        refresh++
        onChanged()
        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
    }
    items.forEachIndexed { i, it ->
        PermRow(
            it, opened,
            onAct = {
                if (it.kind == Checks.Kind.NOTIF && Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else {
                    Checks.open(ctx, it.kind)
                    if (it.manual) opened = true
                }
            },
            onDone = { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = true else prefs.autostartDone = true; refresh++; onChanged() },
            onRedo = { if (it.kind == Checks.Kind.POPUP) prefs.popupDone = false else prefs.autostartDone = false; refresh++; onChanged() },
            divider = i < items.size - 1,
        )
    }
}

// ───────────────────────── Khắc phục sự cố (mockup 18) ─────────────────────────

@Composable
fun CheckScreen(openDrawer: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    var changed by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    val todo = remember(resume, changed) { Checks.items(ctx).count { !it.ok } }
    var testAt by remember(resume) { mutableLongStateOf(prefs.testAt) }

    Scaffold(containerColor = Tok.bg, topBar = { TopBar("Khắc phục sự cố", openDrawer) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (todo > 0) WarnCard("Còn $todo việc cần làm để chuông kêu đúng giờ. Nếu để vậy, chuông có thể kêu trễ hoặc không kêu khi máy để yên lâu. Mỗi ngày app tự kiểm tra lại.")
            else OkCard("Đã làm đủ mọi việc. Mỗi ngày app tự kiểm tra lại, việc nào bị máy tắt đi sẽ báo ở màn Hôm nay.")
            Column { CheckList(changed) { changed++ } }

            BatteryRow(resume)

            MCard {
                Text("Thử thật trên máy", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Tok.ink)
                if (testAt > System.currentTimeMillis()) {
                    Mut("Chuông thử sẽ kêu lúc ${Scheduler.hhmm(testAt)}. Tắt màn hình và đặt máy xuống, chờ chuông kêu.")
                    PBtn("Hủy chuông thử", {
                        prefs.testAt = 0; testAt = 0
                        Scheduler.rescheduleAsync(ctx, Scheduler.Mode.PLAIN)
                    }, Modifier.fillMaxWidth(), kind = BK.OUT)
                } else {
                    Mut("Bấm nút, tắt màn hình và đặt máy xuống. Sau 2 phút chuông phải kêu và màn hình phải sáng.")
                    PBtn("Thử chuông sau 2 phút", {
                        val t = System.currentTimeMillis() + 2 * 60_000L
                        prefs.testAt = t; testAt = t
                        scope.launch { Scheduler.reschedule(ctx, Scheduler.Mode.PLAIN) }
                    }, Modifier.fillMaxWidth(), kind = BK.TONAL)
                }
            }

            QuickTestCard()
        }
    }
}

/** Dòng pin: dưới 30% mà chưa sạc thì báo đỏ. */
@Composable
private fun BatteryRow(resume: Int) {
    val ctx = LocalContext.current
    val b = remember(resume) { Maint.battery(ctx) }
    var next by remember { mutableStateOf<Scheduler.Next?>(null) }
    LaunchedEffect(resume) { next = Scheduler.computeNext(ctx) }
    val low = !b.charging && b.pct in 0 until 30
    val n = next
    LRow(
        when {
            b.pct < 0 -> "Không đọc được mức pin"
            b.charging -> "Pin còn ${b.pct}%, đang cắm sạc"
            else -> "Pin còn ${b.pct}%, chưa cắm sạc"
        },
        if (low && n != null) "Cắm sạc để chuông ${Scheduler.hhmm(n.at)} không bị lỡ. Buổi tối app sẽ nhắc lại."
        else "Máy nên cắm sạc suốt khóa thiền. Buổi tối pin dưới 30% mà chưa sạc thì app nhắc.",
        leading = { Kti(!low) },
        divider = false,
    )
}

/** Chạy thử nhanh một ngày: phát lần lượt mọi chuông, mỗi chuông 5 giây. */
@Composable
private fun QuickTestCard() {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val ringing by RingService.state.collectAsState()
    var opts by remember { mutableStateOf<List<QuickOpt>>(emptyList()) }
    var sel by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val out = mutableListOf<QuickOpt>()
        val today = LocalDate.now()
        val plan = Plan.on(ctx, today)
        out += QuickOpt("Hôm nay · ${plan.title}", 0, today.toEpochDay(), Plan.bellsOn(ctx, today).size)
        db.programs().all().forEach { p ->
            for (d in 0 until p.dayCount) {
                val n = db.bells().day(p.id, d).count { it.enabled }
                val label = if (p.isCourse) "Ngày ${p.num(d)} · ${p.name}" else p.name
                out += QuickOpt(label, p.id, d.toLong(), n)
            }
        }
        opts = out
    }
    val o = opts.getOrNull(sel)
    MCard {
        Text("Chạy thử nhanh một ngày", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Tok.ink)
        Mut("Phát lần lượt mọi chuông của một ngày, mỗi chuông 5 giây, đúng thứ tự và đúng loa.")
        Box {
            InputBox(onClick = { open = true }) {
                Text(o?.let { "${it.label} · ${it.count} chuông" } ?: "…", Modifier.weight(1f), fontSize = 14.5.sp, color = Tok.ink)
                Icon(Ic.Down, null, Modifier.size(18.dp), tint = Tok.ink2)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Tok.bg) {
                opts.forEachIndexed { i, x ->
                    DropdownMenuItem(text = { Text("${x.label} · ${x.count} chuông", color = Tok.ink) }, onClick = { sel = i; open = false })
                }
            }
        }
        val q = ringing?.quick.orEmpty()
        if (q.isNotEmpty()) {
            Mut("Đang chạy thử $q · ${ringing?.track} · qua ${ringing?.output}", color = Tok.accent)
            PBtn("Dừng chạy thử", { RingService.stop(ctx) }, Modifier.fillMaxWidth(), kind = BK.OUT, icon = Ic.Stop)
        } else {
            PBtn(
                "Chạy thử nhanh", { o?.let { RingService.quickTest(ctx, it.programId, it.day) } },
                Modifier.fillMaxWidth(), enabled = (o?.count ?: 0) > 0,
            )
        }
    }
}

private data class QuickOpt(val label: String, val programId: Long, val day: Long, val count: Int)

// ───────────────────────── Thiết lập ban đầu (mockup 30) ─────────────────────────

/** Màn cấp quyền khi mở app lần đầu, cùng kiểu với Khắc phục sự cố; không có nút quay lại, nút Hôm nay. */
@Composable
fun SetupScreen(onDone: () -> Unit) {
    var changed by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = Tok.bg,
        topBar = {
            Text(
                "Thiết lập ban đầu",
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
                fontSize = 22.sp, fontWeight = FontWeight.Medium, color = Tok.title,
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Cho phép các mục dưới đây để chuông kêu đúng giờ, kể cả khi máy khóa màn hình hoặc để yên lâu.",
                fontSize = 14.sp, color = Tok.ink,
            )
            Column { CheckList(changed) { changed++ } }
            PBtn("Xong", onDone, Modifier.fillMaxWidth())
            Mut("Mục nào chưa cho phép vẫn xem lại được ở Khắc phục sự cố.", Modifier.fillMaxWidth(), size = 12f, align = TextAlign.Center)
        }
    }
}

// ───────────────────────── Lịch sử chuông (mockup 17) ─────────────────────────

/** Nhãn bên phải: chữ và kiểu (0 thường, 2 đạt, 3 lỗi). */
private fun statusBadge(h: HistoryEntry): Pair<String, Int> = when (h.status) {
    "played" -> "Đã kêu" to 2
    "stopped" -> "Dừng tay" to 0
    "missed" -> "Bị lỡ" to 3
    "replaced" -> "Bị chuông sau thay" to 0
    "failed" -> "Không kêu được" to 3
    "off" -> "Đã tắt" to 0
    "test" -> "Chuông thử" to 2
    else -> h.status to 0
}

private val WEEKDAY = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật")

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val db = remember { AppDb.get(ctx) }
    val list by db.history().observeRecent().collectAsState(initial = null)
    Scaffold(containerColor = Tok.bg, topBar = { TopBar("Lịch sử chuông", onBack = onBack) }) { pad ->
        val l = list
        val sorted = l.orEmpty().sortedByDescending { it.scheduledAt }
        val groups = sorted.groupBy { Instant.ofEpochMilli(it.scheduledAt).atZone(ZoneId.systemDefault()).toLocalDate() }
        val today = LocalDate.now()
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            item { Mut("Ghi lại 30 ngày gần nhất: chuông đã kêu, bị lỡ hay bị dừng, phát ra loa nào.") }
            if (l != null && l.isEmpty()) item { Mut("Chưa có chuông nào kêu.", Modifier.padding(top = 14.dp)) }
            groups.forEach { (day, entries) ->
                item(key = "d$day") {
                    val dm = "%02d/%02d".format(day.dayOfMonth, day.monthValue)
                    val head = WEEKDAY[day.dayOfWeek.value - 1] + " " + dm
                    Sec(if (day == today) "Hôm nay · $head" else head, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
                }
                items(entries, key = { it.id }) { h ->
                    val (b, k) = statusBadge(h)
                    LRow(
                        h.bellName,
                        listOf(h.output, h.detail).filter { it.isNotEmpty() }.joinToString(" · "),
                        leading = {
                            Text(Scheduler.hhmm(h.scheduledAt), Modifier.width(48.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Tok.title)
                        },
                        trailing = { MBadge(b, k) },
                    )
                }
            }
        }
    }
}
