package vn.chuongthien.app.remote

import org.json.JSONArray
import org.json.JSONObject
import vn.chuongthien.app.data.Bell
import vn.chuongthien.app.data.CourseOpt
import vn.chuongthien.app.data.CourseRun
import vn.chuongthien.app.data.Courses
import vn.chuongthien.app.data.DayGroups
import vn.chuongthien.app.data.Ext
import vn.chuongthien.app.data.Names
import vn.chuongthien.app.data.Part
import vn.chuongthien.app.data.PlayPos
import vn.chuongthien.app.data.Program
import vn.chuongthien.app.data.Ringtone
import vn.chuongthien.app.data.minuteOfDay
import vn.chuongthien.app.tr
import java.time.LocalDate
import kotlin.math.abs

/** Một thay đổi người dùng đã làm, đủ để hiện một dòng (Mẫu 73). [detail]: các chuông đổi theo, "tên" và "cũ → mới". */
open class Change(
    val key: String, val tag: Tag, val where: String, val title: String, val old: String?, val new: String?,
    val detail: List<Triple<String, String?, String?>> = emptyList(),
) { enum class Tag { EDIT, ADD, DEL } }

/**
 * Danh sách thay đổi chưa gửi (bản 1.6c, B3): so gói đang sửa với gói gốc của máy chuông và gom theo việc người dùng làm,
 * không theo số dòng dữ liệu. Sửa một chuông ở bảy ngày giống nhau là một thay đổi; đổi giờ thiền chung chiều kéo ba chuông
 * cũng là một. Mỗi thay đổi biết cách trả phần dữ liệu của mình về như gốc ([undo]).
 */
object Changes {
    /** Việc phải làm trên gói đang sửa để bỏ một thay đổi. */
    private sealed interface Op
    /** Bỏ dòng [id] của bảng, đặt [put] vào thay (null: chỉ bỏ). */
    private class Swap(val table: String, val id: Long, val put: JSONObject?) : Op
    private class Field(val table: String, val id: Long, val col: String, val value: Any) : Op
    private class Pref(val name: String, val value: Any?) : Op

    private class Item(
        key: String, tag: Tag, where: String, title: String, old: String?, new: String?, detail: List<Triple<String, String?, String?>>, val ops: List<Op>,
    ) : Change(key, tag, where, title, old, new, detail)

    private fun rows(o: JSONObject, t: String): List<JSONObject> = (o.optJSONArray(t) ?: JSONArray()).let { a -> List(a.length()) { a.getJSONObject(it) } }
    private fun byId(o: JSONObject, t: String) = rows(o, t).associateBy { it.getLong("id") }
    private fun JSONObject.text(k: String): String? = if (isNull(k)) null else optString(k)
    private fun JSONObject.num(k: String): Long? = if (isNull(k)) null else optLong(k)

    private fun program(o: JSONObject) = Program(
        id = o.getLong("id"), name = o.optString("name"), isCourse = o.optInt("isCourse") == 1, dayCount = o.optInt("dayCount", 1), dayLabels = o.optString("dayLabels"), createdAt = o.optLong("createdAt"),
        runOf = o.num("runOf"), forDay = o.num("forDay"), startIndex = o.optInt("startIndex"), startPinned = o.optInt("startPinned") == 1, showSeek = o.optInt("groupSit") == 1,
        protect = o.optInt("protect") == 1, numbered = o.optInt("numbered", 1) == 1, dayGroups = o.optString("dayGroups"), meta = o.optString("meta"),
    )
    private fun bell(o: JSONObject) = Bell(o.getLong("id"), o.optInt("hour"), o.optInt("minute"), o.optString("name"), o.optLong("ringtoneId"), o.optInt("enabled", 1) == 1, o.optLong("programId"), o.optInt("day"), o.text("parts"), o.num("originId"))
    private fun run(o: JSONObject) = CourseRun(id = o.getLong("id"), programId = o.optLong("programId"), name = o.optString("name"), startDay = o.optLong("startDay"), copyId = o.optLong("copyId"), dayCount = o.optInt("dayCount"),
        remind = o.optInt("remind", 1) == 1, endedAt = o.optLong("endedAt"), meta = o.optString("meta"))
    private fun tone(o: JSONObject) = Ringtone(o.getLong("id"), o.optString("name"), o.optString("uri"), o.optLong("durationMs"), o.optInt("builtIn") == 1, o.optLong("createdAt"), o.text("remoteKey"))

    /** Dòng [x] của gói gốc, đặt vào chỗ của chuông [id] ngày [day] trong chương trình [pid]. */
    private fun at(x: JSONObject, id: Long, pid: Long, day: Int, origin: Long?) =
        JSONObject(x.toString()).put("id", id).put("programId", pid).put("day", day).put("originId", origin ?: JSONObject.NULL)

    private val ORDER = compareBy<Bell>({ it.minuteOfDay }, { it.id })
    private fun hm(b: Bell) = Courses.hhmm(b.minuteOfDay)
    private fun onOff(v: Boolean) = if (v) tr("Bật", "On") else tr("Tắt", "Off")

    /** Một chuông khác đi: [x] gốc, [y] đang sửa; thiếu một bên là thêm hay xóa. [ops] trả về như gốc. */
    private class Diff(val x: Bell?, val y: Bell?, val days: MutableSet<Int>, val ops: MutableList<Op>)

    /** Các thay đổi giữa gói gốc [base] và gói đang sửa [cur], theo thứ tự: khóa đã xếp, chuông, mẫu khóa, cài đặt. */
    fun list(base: JSONObject, cur: JSONObject): List<Change> {
        val bp = byId(base, "program").mapValues { program(it.value) }; val cp = byId(cur, "program").mapValues { program(it.value) }
        val bb = byId(base, "bell"); val cb = byId(cur, "bell")
        val bBell = bb.mapValues { bell(it.value) }; val cBell = cb.mapValues { bell(it.value) }
        val baseOf = bBell.values.groupBy { it.programId }; val curOf = cBell.values.groupBy { it.programId }
        val tones = (rows(base, "ringtone") + rows(cur, "ringtone")).associate { it.getLong("id") to tone(it) }
        fun song(id: Long) = tones[id]?.label ?: tr("Bài đã xóa", "Deleted sound")
        fun songOf(b: Bell): String = Ext.parse(b.parts)?.parts?.firstOrNull()?.items?.let { l -> if (l.size > 1) tr("Mỗi ngày một bài", "A different track each day") else l.firstOrNull()?.joinToString(" + ") { song(it) } }?.takeIf { it.isNotEmpty() } ?: song(b.ringtoneId)
        fun line(b: Bell) = hm(b) + " · " + songOf(b)

        val out = ArrayList<Item>()
        val runItems = ArrayList<Item>()
        // Mẫu và bản chạy riêng của nó đổi cùng một kiểu thì là một việc.
        fun root(p: Program): Long = if (p.forDay == null) p.runOf ?: p.id else p.id
        val diffs = LinkedHashMap<String, Pair<Program, Diff>>()
        val sits = LinkedHashMap<Long, Pair<Boolean, MutableList<Diff>>>()
        val dohas = LinkedHashMap<Long, Pair<Boolean, MutableList<Diff>>>()
        val groups = LinkedHashMap<Long, Triple<Program, MutableList<Triple<String, String?, String?>>, MutableList<Op>>>()

        fun add(p: Program, d: Diff) {
            val x = d.x; val y = d.y
            val s = CourseOpt.sit(p)
            if (x != null && y != null && s != null && d.days == setOf(s.day) && songOf(x) == songOf(y) && x.enabled == y.enabled) {
                val m = s.moves.firstOrNull { m -> Names.stripTime(m.name) == Names.stripTime(y.name) && setOf(m.from, m.to) == setOf(x.minuteOfDay, y.minuteOfDay) && m.from != m.to }
                if (m != null) { sits.getOrPut(root(p)) { (y.minuteOfDay == m.to) to ArrayList() }.second += d; return }
            }
            if (x != null && y != null && dohaOnly(x, y)) { dohas.getOrPut(root(p)) { CourseOpt.isDoha(y).let { dohaOn(y) } to ArrayList() }.second += d; return }
            val k = "${root(p)}|${x?.let(DayGroups::key)}|${y?.let(DayGroups::key)}"
            val was = diffs[k]
            if (was == null) diffs[k] = p to d else { was.second.days += d.days; was.second.ops += d.ops }
        }

        // Bản chạy riêng, bản riêng của ngày: sinh ra hay mất đi theo lịch khóa thì gắn vào dòng của khóa.
        val runsB = byId(base, "course_run"); val runsC = byId(cur, "course_run")
        val usedPrograms = HashSet<Long>()
        fun dropOps(id: Long): List<Op> = listOf(Swap("program", id, null)) + curOf[id].orEmpty().map { Swap("bell", it.id, null) }
        fun backOps(id: Long): List<Op> = listOfNotNull(byId(base, "program")[id]?.let { Swap("program", id, it) }) + baseOf[id].orEmpty().map { Swap("bell", it.id, bb[it.id]) }

        val sitMeta = HashMap<Long, Pair<Boolean, MutableList<Op>>>(); val dohaMeta = HashMap<Long, Pair<Boolean, MutableList<Op>>>()
        val setChanged = runsB.keys != runsC.keys || runsB.any { (id, r) -> runsC[id]?.optLong("startDay") != r.optLong("startDay") }
        val loose = ArrayList<Op>()
        for (id in (runsB.keys + runsC.keys).sorted()) {
            val x = runsB[id]; val y = runsC[id]
            val a = x?.let(::run); val b = y?.let(::run)
            val r = b ?: a!!
            val name = (cp[r.programId] ?: bp[r.programId])?.label ?: Courses.runLabel(r.name)
            fun date(v: CourseRun) = tr("Ngày 0: %s", "Day 0: %s").format(Courses.dmy(v.startDay))
            val ops = ArrayList<Op>().apply { add(Swap("course_run", id, x)) }
            // Bản chạy riêng đi kèm.
            if (a?.copyId != b?.copyId) {
                b?.copyId?.takeIf { it > 0 && it !in bp }?.let { usedPrograms += it; ops += dropOps(it) }
                a?.copyId?.takeIf { it > 0 && it !in cp }?.let { usedPrograms += it; ops += backOps(it) }
            }
            when {
                a == null -> runItems += Item("run$id", Change.Tag.ADD, tr("Lịch khóa thiền", "Course schedule"), name, null, date(r), emptyList(), ops)
                b == null -> runItems += Item("run$id", Change.Tag.DEL, tr("Lịch khóa thiền", "Course schedule"), name, date(r), null, emptyList(), ops)
                a.startDay != b.startDay -> runItems += Item("run$id", Change.Tag.EDIT, tr("Lịch khóa thiền", "Course schedule"), name, date(a), date(b), emptyList(), ops)
                a.endedAt == 0L && b.endedAt > 0 -> runItems += Item("run$id", Change.Tag.EDIT, tr("Lịch khóa thiền", "Course schedule"), name, null, tr("Kết thúc khóa", "End the course"), emptyList(), ops)
                a.remind != b.remind -> runItems += Item("run$id", Change.Tag.EDIT, name, tr("Nhắc trước khi khóa bắt đầu", "Reminder before the course starts"), onOff(a.remind), onOff(b.remind), emptyList(), ops)
                else -> {
                    val ma = meta(a.meta); val mb = meta(b.meta)
                    val keys = (ma.keys().asSequence() + mb.keys().asSequence()).toSet().filter { ma.opt(it)?.toString() != mb.opt(it)?.toString() }
                    val rt = r.programId
                    fun back(k: String): Op { val o = JSONObject(b.meta.ifBlank { "{}" }); if (ma.has(k)) o.put(k, ma.get(k)) else o.remove(k); return MetaKey(id, k, if (ma.has(k)) ma.get(k) else null) }
                    for (k in keys) when (k) {
                        CourseOpt.SIT -> sitMeta.getOrPut(rt) { mb.optBoolean(k) to ArrayList() }.second += back(k)
                        CourseOpt.DOHA -> dohaMeta.getOrPut(rt) { !mb.optBoolean(k) to ArrayList() }.second += back(k)
                        else -> if (setChanged) loose += back(k) else runItems += Item("run$id$k", Change.Tag.EDIT, tr("Lịch khóa thiền", "Course schedule"), name, null, tr("Đổi giờ nối với ngày liền kề", "Hand-over time with the next day changed"), emptyList(), listOf(back(k)))
                    }
                    if (keys.isEmpty() && a.copyId != b.copyId) loose += ops
                }
            }
        }

        for (id in (bp.keys + cp.keys).sorted()) {
            if (id in usedPrograms) continue
            val p0 = bp[id]; val p = cp[id]
            val b0 = baseOf[id].orEmpty(); val c0 = curOf[id].orEmpty()
            if (p == null) {
                val q = p0!!
                // Bản chạy riêng của khóa vừa xóa, hay phần riêng của mẫu vừa xóa: đi theo mẫu.
                val own = q.forDay == null && q.runOf == null
                if (!own && q.forDay == null) { loose += backOps(id); continue }
                out += Item("p$id", Change.Tag.DEL, if (own) tr("Mẫu khóa", "Course template") else src(q, bp)?.label.orEmpty(), if (own) q.label else dayTitle(q), if (own) size(q, b0.size) else tr("Chuông riêng của ngày này", "Bells of that day only"), null, emptyList(), backOps(id))
                continue
            }
            if (p0 == null) {
                if (p.forDay == null && p.runOf != null) { loose += dropOps(id); continue }
                if (p.forDay == null) { out += Item("p$id", Change.Tag.ADD, tr("Mẫu khóa", "Course template"), p.label, null, size(p, c0.size), emptyList(), dropOps(id)); continue }
                // Vừa sửa riêng một ngày: so với chuông gốc của ngày đó.
                val from = c0.mapNotNull { y -> y.originId?.let { bBell[it] } }.groupBy { it.programId to it.day }.maxByOrNull { it.value.size }?.key
                for (y in c0) {
                    val x = y.originId?.let { bBell[it] }
                    if (x == null) add(p, Diff(null, y, sortedSetOf(0), arrayListOf(Swap("bell", y.id, null))))
                    else if (DayGroups.key(x) != DayGroups.key(y)) add(p, Diff(x, y, sortedSetOf(0), arrayListOf(Swap("bell", y.id, at(bb.getValue(x.id), y.id, id, y.day, y.originId)))))
                }
                if (from != null) {
                    val left = baseOf[from.first].orEmpty().filter { it.day == from.second && c0.none { y -> y.originId == it.id } }
                    left.forEachIndexed { i, x -> add(p, Diff(x, null, sortedSetOf(0), arrayListOf(Swap("bell", FRESH - id * 1000 - i, at(bb.getValue(x.id), FRESH - id * 1000 - i, id, 0, x.id))))) }
                }
                continue
            }
            pair(p0, p, b0, c0, bb, ::add) { days, detail, ops ->
                val g = groups.getOrPut(root(p)) { Triple(p, ArrayList(), ArrayList()) }
                if (g.second.isEmpty()) g.second += detail
                g.third += ops
            }
            // Thông tin của mẫu.
            // Mẫu và bản chạy riêng cùng đổi thì gộp một dòng.
            fun field(col: String, title: String, old: String?, new: String?, extra: List<Op> = emptyList()) {
                val raw = byId(base, "program").getValue(id)
                val ops = listOf(Field("program", id, col, raw.opt(col) ?: "")) + extra
                val k = "f${root(p)}$col"
                val i = out.indexOfFirst { it.key == k }
                if (i >= 0) out[i] = out[i].let { Item(k, it.tag, it.where, it.title, it.old, it.new, it.detail, it.ops + ops) }
                else out += Item(k, Change.Tag.EDIT, p.label, title, old, new, emptyList(), ops)
            }
            if (p0.name != p.name) field("name", tr("Tên mẫu khóa", "Template name"), p0.label, p.label)
            if (p0.dayCount == p.dayCount && (p0.dayLabels != p.dayLabels || p0.numbered != p.numbered || p0.startIndex != p.startIndex)) {
                val raw = byId(base, "program").getValue(id)
                val first = (0 until p.dayCount).firstOrNull { p0.fullDayName(it) != p.fullDayName(it) }
                field("dayLabels", tr("Tên ngày", "Day names"), first?.let { p0.fullDayName(it) }, first?.let { p.fullDayName(it) }, listOf("numbered", "startIndex", "startPinned").map { Field("program", id, it, raw.get(it)) })
            }
            if (p0.showSeek != p.showSeek) field("groupSit", tr("Hiện thanh thời gian khi phát", "Show the seek bar while playing"), onOff(p0.showSeek), onOff(p.showSeek))
            if (p0.protect != p.protect) field("protect", tr("Bảo vệ bằng mật khẩu", "Password protection"), onOff(p0.protect), onOff(p.protect))
            if (p0.meta != p.meta) field("meta", tr("Tùy chọn của khóa", "Course options"), null, tr("Đã đổi", "Changed"))
        }

        // Thiền chung chiều Ngày 1 và Doha: một việc, các chuông đổi theo là chữ nhỏ.
        for (rt in sits.keys + sitMeta.keys) {
            val p = cp[rt] ?: bp[rt] ?: continue
            val s = CourseOpt.sit(p) ?: sits[rt]?.second?.firstOrNull()?.y?.let { cp[it.programId] }?.let(CourseOpt::sit)
            val on = sits[rt]?.first ?: sitMeta.getValue(rt).first
            val ds = sits[rt]?.second.orEmpty()
            val a = s?.usual.orEmpty(); val b = s?.other.orEmpty()
            fun h(t: String) = vn.chuongthien.app.Hours.text(t)
            out += Item("sit$rt", Change.Tag.EDIT, p.label + " · " + (s?.let { p.dayName(it.day) } ?: tr("Ngày 1", "Day 1")), tr("Thiền chung chiều", "Afternoon group sitting"), h(if (on) a else b), h(if (on) b else a),
                ds.sortedBy { it.y!!.minuteOfDay }.distinctBy { DayGroups.key(it.y!!) }.map { Triple(Names.bell(Names.stripTime(it.y!!.name)), hm(it.x!!), hm(it.y)) }, ds.flatMap { it.ops } + sitMeta[rt]?.second.orEmpty())
        }
        for (rt in dohas.keys + dohaMeta.keys) {
            val p = cp[rt] ?: bp[rt] ?: continue
            val on = dohas[rt]?.first ?: dohaMeta.getValue(rt).first
            out += Item("doha$rt", Change.Tag.EDIT, p.label, tr("Doha buổi sáng", "Morning dohas"), onOff(!on), onOff(on), emptyList(), dohas[rt]?.second.orEmpty().flatMap { it.ops } + dohaMeta[rt]?.second.orEmpty())
        }
        for ((rt, g) in groups) if (g.second.isNotEmpty() || g.third.isNotEmpty())
            out += Item("g$rt", Change.Tag.EDIT, (cp[rt] ?: g.first).label, g.second.firstOrNull()?.first ?: tr("Nhóm ngày", "Day groups"), null, null, g.second.drop(1), g.third)

        // Chuông. Từ ba chuông cùng dời một khoảng ở cùng các ngày là một lần dời giờ.
        fun place(p: Program, days: Collection<Int>): String {
            val r = src(p, cp + bp) ?: p
            if (p.forDay != null) return r.label + " · " + dayTitle(p)
            return if (p.dayCount <= 1) r.label else r.label + " · " + DayGroups.title(p, days.sorted())
        }
        fun moved(d: Diff): Int? {
            val x = d.x ?: return null; val y = d.y ?: return null
            if (x.minuteOfDay == y.minuteOfDay || x.enabled != y.enabled || Names.stripTime(x.name) != Names.stripTime(y.name) || songOf(x) != songOf(y) || x.ringtoneId != y.ringtoneId) return null
            return y.minuteOfDay - x.minuteOfDay
        }
        val shifts = diffs.values.filter { moved(it.second) != null }.groupBy { (p, d) -> Triple(root(p), d.days.toSet(), moved(d)!!) }.filter { it.value.size >= 3 }
        val inShift = shifts.values.flatten().map { it.second }.toSet()
        for ((k, l) in shifts) {
            val (p, d0) = l.first()
            out += Item("shift${k.first}-${k.second}-${k.third}", Change.Tag.EDIT, place(p, d0.days), tr("Dời %d chuông", "Move %d bells").format(l.size), null,
                (if (k.third > 0) tr("Muộn hơn %d phút", "%d min later") else tr("Sớm hơn %d phút", "%d min earlier")).format(abs(k.third)),
                l.map { it.second }.sortedBy { it.y!!.minuteOfDay }.map { Triple(Names.bell(Names.stripTime(it.y!!.name)), hm(it.x!!), hm(it.y)) }, l.flatMap { it.second.ops })
        }
        for ((k, v) in diffs) {
            val (p, d) = v
            if (d in inShift) continue
            val x = d.x; val y = d.y
            val w = place(p, d.days)
            out += when {
                x == null -> Item(k, Change.Tag.ADD, w, y!!.shownName.ifBlank { hm(y) }, null, line(y), emptyList(), d.ops)
                y == null -> Item(k, Change.Tag.DEL, w, x.shownName.ifBlank { hm(x) }, line(x), null, emptyList(), d.ops)
                else -> {
                    val a = ArrayList<String>(); val b = ArrayList<String>()
                    if (x.minuteOfDay != y.minuteOfDay) { a += hm(x); b += hm(y) }
                    if (Names.stripTime(x.name) != Names.stripTime(y.name)) { a += Names.bell(Names.stripTime(x.name)); b += Names.bell(Names.stripTime(y.name)) }
                    if (songOf(x) != songOf(y)) { a += songOf(x); b += songOf(y) }
                    if (x.enabled != y.enabled) { a += onOff(x.enabled); b += onOff(y.enabled) }
                    val more = more(x, y, ::song)
                    if (more != null) { a += more.first; b += more.second }
                    if (a.isEmpty() && x.name != y.name) { a += x.shownName; b += y.shownName }
                    Item(k, Change.Tag.EDIT, w, x.shownName.ifBlank { hm(x) }, a.joinToString(" · ").ifEmpty { null }, b.joinToString(" · ").ifEmpty { tr("Đổi cách phát", "How it plays changed") }, emptyList(), d.ops)
                }
            }
        }

        // Cài đặt chung.
        val pb = base.optJSONObject("prefs") ?: JSONObject(); val pc = cur.optJSONObject("prefs") ?: JSONObject()
        for (n in (pb.keys().asSequence() + pc.keys().asSequence()).toSet()) {
            val x = pb.opt(n); val y = pc.opt(n)
            if (x?.toString() == y?.toString()) continue
            val op = Pref(n, x)
            fun flag(t: String) { out += Item("pref$n", Change.Tag.EDIT, tr("Cài đặt", "Settings"), t, onOff(x == true), onOff(y == true), emptyList(), listOf(op)) }
            fun prog(v: Any?) = (v as? Number)?.toLong()?.let { (cp[it] ?: bp[it])?.label }
            when (n) {
                "defaultProgramId" -> out += Item("pref$n", Change.Tag.EDIT, tr("Cài đặt", "Settings"), tr("Lịch của ngày không có khóa", "Schedule for days without a course"), prog(x), prog(y), emptyList(), listOf(op, Pref("defaultAnchor", pb.opt("defaultAnchor"))))
                "defaultAnchor" -> if (runItems.isNotEmpty()) loose += op else if (pb.opt("defaultProgramId")?.toString() == pc.opt("defaultProgramId")?.toString())
                    out += Item("pref$n", Change.Tag.EDIT, prog(pc.opt("defaultProgramId")).orEmpty(), tr("Ngày đang chạy", "Current day"), null, tr("Đã đổi", "Changed"), emptyList(), listOf(op))
                "showPause" -> flag(tr("Nút tạm tắt chuông", "Pause button"))
                "showGuide" -> flag(tr("Nút hướng dẫn", "Guide button"))
            }
        }

        // Nhạc: bài thêm vào vì một chuông vừa đổi thì đi theo chuông đó.
        val tb = byId(base, "ringtone"); val tc = byId(cur, "ringtone")
        val used = cBell.values.flatMap { b -> listOf(b.ringtoneId) + Ext.parse(b.parts)?.parts.orEmpty().flatMap { it.items.flatten() } }.toSet()
        val added = tc.keys - tb.keys; val gone = tb.keys - tc.keys
        added.filter { it in used }.forEach { loose += Swap("ringtone", it, null) }
        added.filter { it !in used }.takeIf { it.isNotEmpty() }?.let { l ->
            out += Item("tones+", Change.Tag.ADD, tr("Nhạc chuông", "Sounds"), if (l.size == 1) song(l[0]) else tr("%d bài", "%d sounds").format(l.size), null, null, if (l.size == 1) emptyList() else l.map { Triple(song(it), null, null) }, l.map { Swap("ringtone", it, null) })
        }
        if (gone.isNotEmpty()) out += Item("tones-", Change.Tag.DEL, tr("Nhạc chuông", "Sounds"), if (gone.size == 1) song(gone.first()) else tr("%d bài", "%d sounds").format(gone.size), null, null, if (gone.size == 1) emptyList() else gone.map { Triple(song(it), null, null) }, gone.map { Swap("ringtone", it, tb[it]) })
        for (id in tb.keys intersect tc.keys) if (tb.getValue(id).optString("name") != tc.getValue(id).optString("name"))
            out += Item("tone$id", Change.Tag.EDIT, tr("Nhạc chuông", "Sounds"), tr("Tên bài", "Track name"), tone(tb.getValue(id)).label, tone(tc.getValue(id)).label, emptyList(), listOf(Field("ringtone", id, "name", tb.getValue(id).get("name"))))

        for (id in tb.keys intersect tc.keys) if (listOf("uri", "remoteKey").any { tb.getValue(id).text(it) != tc.getValue(id).text(it) })
            out += Item("file$id", Change.Tag.EDIT, tr("Nhạc chuông", "Sounds"), song(id), null, tr("Đổi file nhạc", "Audio file changed"), emptyList(), listOf(Swap("ringtone", id, tb[id])))

        val all = runItems + out
        // Phần tự đổi theo (bản chạy riêng, giờ nối, mốc ngày) đi với dòng khóa; không có thì đi với dòng đầu.
        val host = runItems.firstOrNull() ?: all.firstOrNull() ?: return emptyList()
        return all.map { if (it === host && loose.isNotEmpty()) Item(it.key, it.tag, it.where, it.title, it.old, it.new, it.detail, it.ops + loose) else it }
    }

    /** Số bắt đầu cho dòng dựng lại mà gói đang sửa chưa có. */
    private const val FRESH = 4_000_000_000_000L

    /** Trả khóa [key] trong `course_run.meta` về như gốc. */
    private class MetaKey(val run: Long, val key: String, val value: Any?) : Op

    private fun meta(s: String) = if (s.isBlank()) JSONObject() else runCatching { JSONObject(s) }.getOrDefault(JSONObject())
    private fun size(p: Program, n: Int) = if (p.dayCount > 1) tr("%d ngày, %d chuông", "%d days, %d bells").format(p.dayCount, n) else tr("%d chuông", "%d bells").format(n)
    private fun src(p: Program, all: Map<Long, Program>): Program? { var q = p; repeat(3) { q = q.runOf?.let { all[it] } ?: return q }; return q }
    private fun dayTitle(p: Program) = p.forDay?.let { vn.chuongthien.app.data.dayLine(LocalDate.ofEpochDay(it)) }.orEmpty()

    private fun flat(b: Bell, off: Boolean) = Ext.parse(b.parts)?.let { e -> e.copy(parts = e.parts.map { if (it.byDay) it.copy(disabled = off, idx = 0, played = -1) else it }).toJson() }
    private fun dohaOn(b: Bell) = Ext.parse(b.parts)?.parts?.drop(1)?.any { it.byDay && !it.disabled } == true
    private fun dohaOnly(x: Bell, y: Bell) = CourseOpt.isDoha(x) && CourseOpt.isDoha(y) && dohaOn(x) != dohaOn(y) && flat(x, false) == flat(y, false) && DayGroups.key(x.copy(parts = null)) == DayGroups.key(y.copy(parts = null))

    /** Bài nối tiếp hay giờ phát khác đi: hai bên cũ, mới bằng chữ; null là như nhau. */
    private fun more(x: Bell, y: Bell, song: (Long) -> String): Pair<String, String>? {
        val a = Ext.parse(PlayPos.strip(x.parts))?.parts.orEmpty(); val b = Ext.parse(PlayPos.strip(y.parts))?.parts.orEmpty()
        if (a == b) return null
        fun second(l: List<Part>) = l.drop(1).filter { !it.disabled }.joinToString(", ") { p -> p.items.firstOrNull()?.joinToString(" + ") { song(it) }.orEmpty() }
        val s = second(a); val t = second(b)
        if (s != t) return (if (s.isEmpty()) tr("không có bài 2", "no second track") else tr("bài 2: %s", "second track: %s").format(s)) to (if (t.isEmpty()) tr("không có bài 2", "no second track") else tr("bài 2: %s", "second track: %s").format(t))
        fun time(l: List<Part>): String = l.filterIndexed { i, p -> i > 0 && p.timing != Part.AFTER || i == 0 && p.timing == Part.END }.joinToString(", ") { p ->
            if (p === l.first()) tr("kết thúc đúng giờ chuông", "ends at the bell time")
            else (if (p.timing == Part.END) tr("kết thúc lúc %s", "ends at %s") else tr("bắt đầu lúc %s", "starts at %s")).format(Courses.hhmm(p.sec / 60))
        }
        val m = time(a); val n = time(b)
        return if (m != n) m.ifEmpty { tr("phát theo giờ chuông", "plays at the bell time") } to n.ifEmpty { tr("phát theo giờ chuông", "plays at the bell time") } else null
    }

    /** So chuông của cùng một mẫu trước và sau khi sửa. */
    private fun pair(p0: Program, p: Program, b0: List<Bell>, c0: List<Bell>, bb: Map<Long, JSONObject>, add: (Program, Diff) -> Unit, group: (Set<Int>, List<Triple<String, String?, String?>>, List<Op>) -> Unit) {
        val byB = b0.associateBy { it.id }; val byC = c0.associateBy { it.id }
        val restB = b0.filter { it.id !in byC }.toMutableList(); val restC = c0.filter { it.id !in byB }.toMutableList()
        val sameDays = p0.dayCount == p.dayCount
        val gops = ArrayList<Op>(); val gtext = ArrayList<Triple<String, String?, String?>>()
        fun back(x: Bell, y: Bell): Op = Swap("bell", y.id, at(bb.getValue(x.id), y.id, y.programId, y.day, x.originId))

        // Ngày được viết lại cả ngày: vừa gộp vào kiểu của ngày khác.
        val rewritten = if (!sameDays) emptyList() else (0 until p.dayCount).filter { d ->
            val x = b0.filter { it.day == d }; val y = c0.filter { it.day == d }
            x.isNotEmpty() && y.isNotEmpty() && x.all { it in restB } && y.all { it in restC }
        }
        val cur = DayGroups.of(p, c0)
        val merged = LinkedHashMap<List<Int>, MutableList<Int>>()
        for (d in rewritten) cur.first { d in it.days }.days.takeIf { g -> g.any { it !in rewritten } }?.let { merged.getOrPut(it) { ArrayList() } += d }
        for ((days, l) in merged) {
            gtext += Triple(tr("Gộp %s", "Merge %s").format(DayGroups.title(p, days)), null, null)
            for (d in l) {
                val xs = restB.filter { it.day == d }; val ys = restC.filter { it.day == d }
                gops += ys.map { Swap("bell", it.id, null) } + xs.map { Swap("bell", it.id, bb.getValue(it.id)) }
                restB -= xs.toSet(); restC -= ys.toSet()
            }
        }
        val a0 = DayGroups.parseRaw(p0.dayGroups, p.dayCount).toSet(); val a1 = DayGroups.parseRaw(p.dayGroups, p.dayCount).toSet()
        if (sameDays && p0.dayGroups != p.dayGroups && a0 != a1) {
            gops += Field("program", p.id, "dayGroups", p0.dayGroups)
            val cut = DayGroups.alone(p) - DayGroups.alone(p0)
            val back = DayGroups.alone(p0) - DayGroups.alone(p)
            if (cut.isNotEmpty()) gtext += Triple(tr("Tách riêng %s", "Edit %s separately").format(DayGroups.title(p, cut.sorted())), null, null)
            if (back.isNotEmpty() && merged.isEmpty()) gtext += Triple(tr("Gộp lại %s", "Rejoin %s").format(DayGroups.title(p, back.sorted())), null, null)
            if (gtext.isEmpty()) gtext += Triple(tr("Đổi nhóm ngày", "Day groups changed"), null, null)
        }

        if (!sameDays) {
            // Thêm, bớt ngày: các chuông chuyển ngày và chuông của ngày thêm, bớt là phần của việc này.
            gtext += Triple(tr("Số ngày: %d → %d", "Days: %d → %d").format(p0.dayCount, p.dayCount), null, null)
            val keptB = b0.filter { it.id in byC }.map { it.day }.toSet(); val keptC = c0.filter { it.id in byB }.map { it.day }.toSet()
            restC.filter { it.day !in keptC }.let { l -> gops += l.map { Swap("bell", it.id, null) }; restC -= l.toSet() }
            restB.filter { it.day !in keptB }.let { l -> gops += l.map { Swap("bell", it.id, bb.getValue(it.id)) }; restB -= l.toSet() }
            for (x in b0) byC[x.id]?.takeIf { it.day != x.day }?.let { gops += Field("bell", x.id, "day", x.day) }
            fun f(c: String, v: Any) { gops += Field("program", p.id, c, v) }
            f("dayCount", p0.dayCount); f("dayLabels", p0.dayLabels); f("startIndex", p0.startIndex); f("startPinned", if (p0.startPinned) 1 else 0); f("dayGroups", p0.dayGroups); f("numbered", if (p0.numbered) 1 else 0)
        }
        if (gtext.isNotEmpty() || gops.isNotEmpty()) group(emptySet(), gtext, gops)

        /** Chuông của các ngày đã gộp theo ngày của [y]: cùng đổi theo nên ghi chung ngày và trả về cùng lúc. */
        fun twins(y: Bell): List<Bell> = merged.entries.firstOrNull { y.day in it.key && y.day !in it.value }?.value.orEmpty().mapNotNull { d -> c0.firstOrNull { it.day == d && DayGroups.key(it) == DayGroups.key(y) } }

        for (x in b0) {
            val y = byC[x.id] ?: continue
            if (DayGroups.key(x) == DayGroups.key(y)) continue
            val t = twins(y)
            add(p, Diff(x, y, (listOf(y.day) + t.map { it.day }).toSortedSet(), (listOf(y) + t).map { back(x, it) }.toMutableList()))
        }
        // Chuông bị xóa rồi thêm lại (mã khác): cùng ngày, cùng tên hay cùng giờ thì là sửa.
        fun match(same: (Bell, Bell) -> Boolean) {
            val i = restB.sortedWith(ORDER).iterator()
            while (i.hasNext()) {
                val x = i.next()
                val y = restC.filter { it.day == x.day && same(x, it) }.minWithOrNull(ORDER) ?: continue
                restB -= x; restC -= y
                if (DayGroups.key(x) != DayGroups.key(y)) add(p, Diff(x, y, sortedSetOf(y.day), arrayListOf(back(x, y))))
            }
        }
        match { x, y -> DayGroups.key(x) == DayGroups.key(y) }
        match { x, y -> Names.stripTime(x.name) == Names.stripTime(y.name) }
        for (y in restC.sortedWith(ORDER)) { val t = twins(y); add(p, Diff(null, y, (listOf(y.day) + t.map { it.day }).toSortedSet(), (listOf(y) + t).map { Swap("bell", it.id, null) }.toMutableList())) }
        for (x in restB.sortedWith(ORDER)) add(p, Diff(x, null, sortedSetOf(x.day), arrayListOf(Swap("bell", x.id, bb.getValue(x.id)))))
    }

    /** Gói đang sửa [cur] sau khi bỏ thay đổi [c]. */
    fun undo(cur: JSONObject, c: Change): JSONObject {
        val o = JSONObject(cur.toString())
        val t = listOf("ringtone", "program", "bell", "course_run").associateWith { n -> rows(o, n).associateByTo(LinkedHashMap()) { it.getLong("id") } }
        val ops = (c as? Item)?.ops.orEmpty()
        val rowOps = ops.sortedBy { if (it is Swap) 0 else 1 }
        val songs = ArrayList<Swap>()
        val prefs = o.optJSONObject("prefs") ?: JSONObject()
        for (op in rowOps) when (op) {
            is Swap -> if (op.table == "ringtone" && op.put == null) songs += op else t.getValue(op.table).let { if (op.put == null) it.remove(op.id) else it[op.put.getLong("id")] = JSONObject(op.put.toString()) }
            is Field -> t.getValue(op.table)[op.id]?.put(op.col, op.value)
            is MetaKey -> t.getValue("course_run")[op.run]?.let { r ->
                val m = meta(r.optString("meta"))
                if (op.value == null) m.remove(op.key) else m.put(op.key, op.value)
                r.put("meta", if (m.length() == 0) "" else m.toString())
            }
            is Pref -> if (op.value == null) prefs.remove(op.name) else prefs.put(op.name, op.value)
        }
        // Bài nhạc còn chuông khác dùng thì giữ.
        val used = t.getValue("bell").values.map(::bell).flatMap { b -> listOf(b.ringtoneId) + Ext.parse(b.parts)?.parts.orEmpty().flatMap { it.items.flatten() } }.toSet()
        songs.filter { it.id !in used }.forEach { t.getValue("ringtone").remove(it.id) }
        // Chuông và lịch khóa phải còn mẫu của nó.
        val ps = t.getValue("program").keys
        t.getValue("bell").values.removeAll { it.getLong("programId") !in ps }
        t.forEach { (n, m) -> o.put(n, JSONArray(m.values.sortedBy { it.getLong("id") })) }
        return o.put("prefs", prefs)
    }
}
