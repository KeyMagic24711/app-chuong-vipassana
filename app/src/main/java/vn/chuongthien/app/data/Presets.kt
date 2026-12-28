package vn.chuongthien.app.data

import android.content.Context
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONObject
import vn.chuongthien.app.tr

/**
 * Bản 1.6b (mục A, B): 8 mẫu có sẵn đóng gói trong `assets/chuong_mau.json`.
 * Cài mới chỉ tạo 2 mẫu (Ngày không có khóa thiền + Khóa 10 ngày); cả 8 mẫu đều lấy về được ở "Mẫu có sẵn"
 * không cần mạng (chỉ tạo dòng nhạc chuông với đường dẫn kho và độ dài, không tải file MP3 trước).
 */
object Presets {
    const val ID_NO_COURSE = "ngay-thuong"
    const val ID_K10 = "khoa-10-ngay"
    const val ID_GROUP_SITTING = "nhac-thien-chung"
    const val DOHA_START_SEC = 6 * 3600 + 34 * 60

    data class AudioMeta(val key: String, val title: String, val size: Long, val durationMs: Long)
    /** [parts]: lịch mẫu lấy từ web (bản 2.0) ghi rõ từng phần; mẫu đóng sẵn trong app dùng mã [sound]. */
    data class BellSpec(val hour: Int, val minute: Int, val name: String, val sound: String, val on: Boolean = true, val parts: List<PartSpec>? = null)
    /** [items]: mỗi mục là một hay nhiều bài phát nối tiếp, ghi bằng "raw:bell_n" hoặc đường dẫn kho. [at]: giây trong ngày. */
    data class PartSpec(val items: List<List<String>>, val end: Boolean, val at: Int?, val rotate: Boolean, val byDay: Boolean)
    data class DaySpec(val name: String, val label: String, val bells: List<BellSpec>)
    data class Template(
        val id: String,
        val name: String,
        val isCourse: Boolean,
        val startIndex: Int,
        val showSeek: Boolean,
        val dayGroups: String,
        val meta: String,
        val days: List<DaySpec>,
    ) {
        val bellCount: Int get() = days.sumOf { it.bells.size }
        val shownName: String get() = Names.program(name)
    }

    data class Catalog(
        val version: Int,
        val audio: Map<String, AudioMeta>,
        val lists: Map<String, List<String>>,
        val templates: List<Template>,
    )

    @Volatile private var cached: Catalog? = null

    fun load(ctx: Context): Catalog = cached ?: synchronized(this) {
        cached ?: parse(ctx.applicationContext.assets.open("chuong_mau.json").bufferedReader().use { it.readText() })
            .also { cached = it }
    }

    internal fun parse(json: String): Catalog {
        val root = JSONObject(json)
        val audioObj = root.optJSONObject("khoAmThanh") ?: JSONObject()
        val audio = LinkedHashMap<String, AudioMeta>()
        audioObj.keys().forEach { k ->
            val o = audioObj.getJSONObject(k)
            audio[k] = AudioMeta(
                key = o.getString("key"),
                title = o.getString("title"),
                size = o.optLong("size", 0),
                durationMs = Library.parseDuration(o.optString("duration")),
            )
        }
        val listsObj = root.optJSONObject("danhSachDoiTheoNgay") ?: JSONObject()
        val lists = LinkedHashMap<String, List<String>>()
        listsObj.keys().forEach { k ->
            val a = listsObj.getJSONArray(k)
            lists[k] = List(a.length()) { a.getString(it) }
        }
        val progs = root.getJSONArray("chuongTrinh")
        val templates = List(progs.length()) { i ->
            val o = progs.getJSONObject(i)
            val daysArr = o.getJSONArray("ngay")
            val days = List(daysArr.length()) { di ->
                val d = daysArr.getJSONObject(di)
                val bellsArr = d.getJSONArray("chuong")
                val bells = List(bellsArr.length()) { bi ->
                    val b = bellsArr.getJSONArray(bi)
                    val time = b.getString(0).split(':')
                    BellSpec(
                        hour = time[0].toInt(),
                        minute = time[1].toInt(),
                        name = b.getString(1),
                        sound = b.get(2).toString(),
                    )
                }
                DaySpec(d.optString("ten"), d.optString("nhan"), bells)
            }
            val metaObj = o.optJSONObject("meta")
            Template(
                id = o.getString("id"),
                name = o.getString("ten"),
                isCourse = o.getBoolean("dungChoKhoaThien"),
                startIndex = o.optInt("startIndex", 0),
                showSeek = o.optBoolean("hienThanhThoiGian", false),
                dayGroups = o.optString("dayGroups", ""),
                meta = metaObj?.toString().orEmpty(),
                days = days,
            )
        }
        return Catalog(root.optInt("phienBan", 7), audio, lists, templates)
    }

    /** Các lịch mẫu để chọn: bản mới nhất đã phát hành trên web, chưa có thì 8 mẫu đóng sẵn trong app. */
    fun all(ctx: Context): List<Template> = online(ctx) ?: load(ctx).templates

    fun byId(ctx: Context, id: String): Template? = all(ctx).firstOrNull { it.id == id } ?: load(ctx).templates.firstOrNull { it.id == id }

    // ───────── Lịch mẫu sửa trên web (bản 2.0) ─────────

    const val WEB_KEY = "presets/mau-2.json"
    private fun webFile(ctx: Context) = java.io.File(ctx.applicationContext.filesDir, "mau-2.json")
    /** Bản đã đọc, kèm dấu của file để đổi file là đọc lại. */
    @Volatile private var web: Pair<String, List<Template>?>? = null

    private fun online(ctx: Context): List<Template>? {
        val f = webFile(ctx)
        val mark = f.path + ":" + f.lastModified() + ":" + f.length()
        web?.let { if (it.first == mark) return it.second }
        val l = if (f.exists()) runCatching { parseWeb(f.readText()) }.getOrNull()?.takeIf { it.isNotEmpty() } else null
        web = mark to l
        return l
    }

    /** Lấy lịch mẫu mới từ mạng. Trả về true khi danh sách vừa đổi. Mẫu đã lấy về máy không bao giờ bị sửa theo. */
    suspend fun refresh(ctx: Context): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val t = Library.bases.firstNotNullOfOrNull { b -> runCatching { Library.fetchText(Library.url(b, WEB_KEY)) }.getOrNull()?.takeIf { runCatching { parseWeb(it) }.isSuccess } }
            ?: return@withContext false
        val f = webFile(ctx)
        if (runCatching { f.readText() }.getOrNull() == t) return@withContext false
        val tmp = java.io.File(f.path + ".moi")
        runCatching { tmp.writeText(t); tmp.renameTo(f) }.getOrDefault(false)
    }

    internal fun parseWeb(json: String): List<Template> {
        val root = JSONObject(json)
        require(root.getInt("v") == 2)
        val a = root.getJSONArray("templates")
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val days = o.getJSONArray("days").let { d ->
                List(d.length()) { di ->
                    val x = d.getJSONObject(di)
                    val bells = x.getJSONArray("bells")
                    DaySpec(x.optString("name"), x.optString("label"), List(bells.length()) { bi -> bellOf(bells.getJSONObject(bi)) })
                }
            }
            require(days.isNotEmpty())
            val meta = (o.optJSONObject("meta") ?: JSONObject()).apply { if (optString("presetId").isBlank()) put("presetId", o.getString("id")) }
            Template(o.getString("id"), o.getString("name"), o.optBoolean("course"), o.optInt("startIndex").coerceIn(days.indices), o.optBoolean("seek"), o.optString("dayGroups"), meta.toString(), days)
        }
    }

    private fun min(t: String): Int { val (h, m) = t.split(':').map { it.toInt() }; require(h in 0..23 && m in 0..59); return h * 60 + m }

    private fun bellOf(o: JSONObject): BellSpec {
        val t = min(o.getString("t"))
        val p = o.getJSONArray("p")
        val parts = List(p.length()) { i ->
            val x = p.getJSONObject(i)
            val items = x.getJSONArray("items").let { a -> List(a.length()) { k -> a.getJSONArray(k).let { l -> List(l.length()) { n -> l.getString(n) } } } }
            require(items.isNotEmpty() && items.all { it.isNotEmpty() })
            PartSpec(items, x.optString("when") == "end", x.optString("at").takeIf { it.isNotBlank() }?.let { min(it) * 60 }, x.optBoolean("rotate"), x.optBoolean("byDay"))
        }
        require(parts.isNotEmpty())
        return BellSpec(t / 60, t % 60, o.getString("n"), "", o.optBoolean("on", true), parts)
    }

    /** Các bài mà chuông [b] dùng, bỏ phần mở đầu khi app không có khóa của bài đó. */
    private fun partsOf(b: BellSpec): List<PartSpec>? = b.parts?.map { p ->
        if (OpenGs.on) p else p.copy(items = p.items.map { l -> l.filter { it != OpenGs.KEY } }.filter { it.isNotEmpty() })
    }?.filter { it.items.isNotEmpty() }

    /** Dựng chuông từ [BellSpec.parts]: (phút trong ngày, nhạc chính, cài đặt mở rộng). */
    private fun build(b: BellSpec, id: (String) -> Long): Triple<Int, Long, String?> {
        val at = b.hour * 60 + b.minute
        val l = partsOf(b).orEmpty()
        val head = l.firstOrNull() ?: return Triple(at, id("raw:bell_3"), null)
        // Phần đầu vừa bị bỏ thì phần kế lên thay, theo giờ riêng của nó.
        val moved = head !== b.parts!!.first() && b.parts.first().items.flatten().all { it == OpenGs.KEY }
        val time = if (moved && head.at != null) head.at / 60 else at
        val parts = l.mapIndexed { i, p ->
            Part(
                items = p.items.map { x -> x.map(id) }, rotate = p.rotate, byDay = p.byDay,
                timing = if (p.end) Part.END else if (i == 0 || p.at != null) Part.START else Part.AFTER,
                sec = if (i == 0) 0 else p.at ?: 0,
            )
        }
        val first = parts[0].items[0][0]
        val one = parts.size == 1
        val plain = one && !parts[0].rotate && !parts[0].byDay && parts[0].items.size == 1 && parts[0].items[0].size == 1 && parts[0].timing == Part.START
        val mode = if (!one || parts[0].byDay) Ext.COMBO else if (parts[0].rotate) Ext.ROTATE else Ext.ONE
        return Triple(time, first, if (plain) null else Ext(mode, parts).toJson())
    }

    /** Chuỗi mô tả ngắn cho mỗi mẫu trong danh sách "Mẫu có sẵn" (Mẫu 19.2). */
    fun subtitle(t: Template, alreadyHave: Boolean): String {
        val base = if (t.id == ID_GROUP_SITTING && t.days.size == 1) {
            val l = t.days[0].bells.map { b -> partsOf(b)?.let { build(b) { 0L }.first } ?: if (b.sound == "CHANTING_SANG_END" && OpenGs.on) OpenGs.AT else b.hour * 60 + b.minute }.sorted().map { "%d:%02d".format(it / 60, it % 60) }
            tr("%s mỗi ngày", "%s every day").format(if (l.size < 2) l.joinToString() else l.dropLast(1).joinToString(", ") + tr(" và ", " and ") + l.last())
        } else {
            val counts = t.days.map { it.bells.size }
            val a = counts.minOrNull() ?: 0
            val b = counts.maxOrNull() ?: 0
            val bellPart = if (a == b) tr("%d chuông", "%d bells").format(a) else tr("%d–%d chuông", "%d–%d bells").format(a, b)
            val daysPart = tr("%d ngày", if (t.days.size == 1) "1 day" else "%d days").format(t.days.size)
            if (t.days.size > 1) "$daysPart · $bellPart" + tr(" mỗi ngày", " a day") else "$daysPart · $bellPart"
        }
        return if (alreadyHave) base + tr(" · đã có", " · added") else base
    }

    /** Giá trị `dayGroups` mặc định của mẫu (vd Khóa 10 ngày để Ngày 1 tách riêng: `"2"`), dùng khi bấm "Để app tự nhóm lại". */
    fun defaultDayGroups(p: Program): String = metaObj(p)?.optString("defaultDayGroups").orEmpty()

    /** B8: các mẫu đã có trong máy, nhận theo mã mẫu; mẫu tải từ bản cũ chưa có mã thì mới so tên. Bản chạy riêng của khóa không tính. */
    fun installed(programs: List<Program>, all: List<Template>): Set<String> {
        val own = programs.filter { it.runOf == null && !it.hidden }
        val ids = own.mapNotNull(::presetId).toSet()
        val names = own.filter { presetId(it) == null }.map { it.name }.toSet()
        return all.filter { it.id in ids || it.name in names }.map { it.id }.toSet()
    }

    /** Mã mẫu có sẵn nếu chương trình được tạo từ mẫu (vd `"khoa-10-ngay"`). */
    fun presetId(p: Program): String? = metaObj(p)?.optString("presetId")?.takeIf { it.isNotBlank() }

    /** Giờ mở khóa (phút trong ngày) cho khóa 1 ngày / trẻ em (vd 530 = 08:50, 565 = 09:25). */
    fun openMin(p: Program): Int? = metaObj(p)?.takeIf { it.has("openMin") }?.optInt("openMin")

    /** Mục G (1.6b): phút trong ngày mà ngày cuối của khóa chuyển về chuông ngày thường (480 = 8:00); null: cả ngày theo khóa. */
    fun lastDayCut(p: Program): Int? = metaObj(p)?.optString("lastDayCut")?.split(":")?.let { t ->
        val h = t.getOrNull(0)?.toIntOrNull() ?: return null
        val m = t.getOrNull(1)?.toIntOrNull() ?: return null
        (h * 60 + m).takeIf { it in 1 until 24 * 60 }
    }

    fun withLastDayCut(p: Program, min: Int?): Program {
        val o = metaObj(p) ?: JSONObject()
        if (min == null) o.remove("lastDayCut") else o.put("lastDayCut", "%02d:%02d".format(java.util.Locale.US, min / 60, min % 60))
        return p.copy(meta = if (o.length() == 0) "" else o.toString())
    }

    private fun metaObj(p: Program): JSONObject? =
        if (p.meta.isBlank()) null else runCatching { JSONObject(p.meta) }.getOrNull()

    /** Quy đổi mã nhạc trong JSON sang (ringtoneId, partsJson). */
    private fun resolveSound(
        sound: String,
        cat: Catalog,
        builtInId: (String) -> Long,
        cloudId: (String) -> Long,
    ): Pair<Long, String?> = when (sound) {
        "1", "3", "6", "9" -> builtInId("raw:bell_$sound") to null
        "3+DOHA" -> {
            val b3 = builtInId("raw:bell_3")
            val dohas = cat.lists["DOHA_K10"].orEmpty().map { listOf(cloudId(it)) }
            val ext = Ext(
                mode = Ext.COMBO,
                parts = listOf(
                    Part(items = listOf(listOf(b3)), timing = Part.START),
                    Part(items = dohas, byDay = true, timing = Part.START, sec = DOHA_START_SEC),
                ),
            )
            b3 to ext.toJson()
        }
        "CHANTING_SANG_END" -> {
            val items = cat.lists["CHANTING_SANG"].orEmpty().map { listOf(cloudId(it)) }
            if (OpenGs.on) cloudId(OpenGs.KEY).let { gs ->
                gs to Ext(Ext.COMBO, listOf(Part(listOf(listOf(gs)), timing = Part.START), Part(items, rotate = true, timing = Part.END, sec = OpenGs.CHANTING_END_SEC))).toJson()
            } else {
            val first = items.firstOrNull()?.firstOrNull() ?: builtInId("raw:bell_3")
            val ext = Ext(mode = Ext.ROTATE, parts = listOf(Part(items = items, rotate = true, timing = Part.END)))
            first to ext.toJson()
            }
        }
        "THIEN_CHUNG_A", "THIEN_CHUNG_B" -> {
            val items = cat.lists[sound].orEmpty().map { listOf(cloudId(it)) }
            val first = items.firstOrNull()?.firstOrNull() ?: builtInId("raw:bell_3")
            val ext = Ext(mode = Ext.ROTATE, parts = listOf(Part(items = items, rotate = true, timing = Part.START)))
            first to ext.toJson()
        }
        else -> builtInId("raw:bell_3") to null
    }

    /**
     * Cài mới (CSDL `onCreate`): chỉ tạo 2 mẫu có sẵn:
     * 1. "Ngày không có khóa thiền" (id = [Seed.DEFAULT_ID])
     * 2. "Khóa 10 ngày" (13 ngày, Ngày -1..11, Ngày 1 tách riêng, có Doha theo ngày; chỉ tạo dòng nhạc, chưa tải file MP3).
     */
    fun seedFresh(ctx: Context, db: SupportSQLiteDatabase, now: Long) {
        val cat = load(ctx)
        val builtIn = HashMap<String, Long>()
        db.query("SELECT id, uri FROM ringtone WHERE builtIn = 1").use { c ->
            while (c.moveToNext()) builtIn[c.getString(1)] = c.getLong(0)
        }
        val cloud = HashMap<String, Long>()
        db.query("SELECT id, remoteKey FROM ringtone WHERE remoteKey IS NOT NULL").use { c ->
            while (c.moveToNext()) cloud[c.getString(1)] = c.getLong(0)
        }
        fun ensureCloud(key: String): Long = cloud[key] ?: run {
            val m = cat.audio[key]
            val title = m?.title ?: key.substringAfterLast('/').substringBeforeLast('.')
            val dur = m?.durationMs ?: 0L
            db.execSQL(
                "INSERT INTO ringtone(name, uri, durationMs, builtIn, createdAt, remoteKey) VALUES(?, ?, ?, 0, ?, ?)",
                arrayOf<Any>(title, "file:" + Library.fileName(key), dur, now, key),
            )
            val id = db.query("SELECT last_insert_rowid()").use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
            cloud[key] = id
            id
        }
        fun insertTemplate(t: Template, fixedId: Long?, createdAt: Long) {
            val labels = Program.joinLabels(t.days.map { it.label })
            val pinned = if (t.startIndex > 0) 1 else 0
            val seek = if (t.showSeek) 1 else 0
            val isCourse = if (t.isCourse) 1 else 0
            val pid = if (fixedId != null) {
                db.execSQL(
                    "INSERT INTO program(id, name, isCourse, dayCount, dayLabels, createdAt, startIndex, startPinned, groupSit, protect, numbered, dayGroups, meta) " +
                        "VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 1, ?, ?)",
                    arrayOf<Any>(fixedId, t.name, isCourse, t.days.size, labels, createdAt, t.startIndex, pinned, seek, t.dayGroups, t.meta),
                )
                fixedId
            } else {
                db.execSQL(
                    "INSERT INTO program(name, isCourse, dayCount, dayLabels, createdAt, startIndex, startPinned, groupSit, protect, numbered, dayGroups, meta) " +
                        "VALUES(?, ?, ?, ?, ?, ?, ?, ?, 0, 1, ?, ?)",
                    arrayOf<Any>(t.name, isCourse, t.days.size, labels, createdAt, t.startIndex, pinned, seek, t.dayGroups, t.meta),
                )
                db.query("SELECT last_insert_rowid()").use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
            }
            t.days.forEachIndexed { dayIdx, d ->
                d.bells.forEach { b ->
                    val (rid, parts) = resolveSound(b.sound, cat, { builtIn[it] ?: 0L }, ::ensureCloud)
                    if (parts != null) {
                        db.execSQL(
                            "INSERT INTO bell(hour, minute, name, ringtoneId, enabled, programId, day, parts) VALUES(?, ?, ?, ?, 1, ?, ?, ?)",
                            arrayOf<Any>(b.hour, b.minute, b.name, rid, pid, dayIdx, parts),
                        )
                    } else {
                        db.execSQL(
                            "INSERT INTO bell(hour, minute, name, ringtoneId, enabled, programId, day) VALUES(?, ?, ?, ?, 1, ?, ?)",
                            arrayOf<Any>(b.hour, b.minute, b.name, rid, pid, dayIdx),
                        )
                    }
                }
            }
        }
        cat.templates.firstOrNull { it.id == ID_NO_COURSE }?.let { insertTemplate(it, Seed.DEFAULT_ID, now) }
        cat.templates.firstOrNull { it.id == ID_K10 }?.let { insertTemplate(it, null, now + 1) }
    }

    /**
     * Tải một mẫu có sẵn vào máy (không cần mạng): tạo dòng nhạc kho còn thiếu (chưa tải MP3),
     * trùng tên thì thêm "(2)" qua [ProgramCopy.uniqueName]. Trả về (programId, tên đã lưu).
     */
    suspend fun install(ctx: Context, presetId: String): Pair<Long, String> {
        val cat = load(ctx)
        val t = byId(ctx, presetId) ?: throw IllegalArgumentException("Không có mẫu: $presetId")
        Library.warm(ctx)
        val db = AppDb.get(ctx)
        return db.withTransaction {
            val rings = db.ringtones().all()
            val builtIn = rings.filter { it.builtIn }.associate { it.uri to it.id }
            val cloud = rings.mapNotNull { r -> r.remoteKey?.let { it to r.id } }.toMap(HashMap())
            // Đảm bảo dòng nhạc kho có trong CSDL (chưa tải file).
            val neededKeys = LinkedHashSet<String>()
            t.days.forEach { d ->
                d.bells.forEach { b ->
                    when (b.sound) {
                        "3+DOHA" -> neededKeys += cat.lists["DOHA_K10"].orEmpty()
                        "CHANTING_SANG_END" -> { if (OpenGs.on) neededKeys += OpenGs.KEY; neededKeys += cat.lists["CHANTING_SANG"].orEmpty() }
                        "THIEN_CHUNG_A", "THIEN_CHUNG_B" -> neededKeys += cat.lists[b.sound].orEmpty()
                    }
                }
            }
            t.days.forEach { d -> d.bells.forEach { b -> partsOf(b)?.forEach { p -> p.items.flatten().filterNotTo(neededKeys) { it.startsWith("raw:") } } } }
            for (k in neededKeys) {
                // Bài đã thay file trên web: dùng dòng nhạc của file mới, hoặc của file cũ mà máy đang có.
                val now = Library.known(k)
                if (k !in cloud && now != null) (listOf(now.key) + now.was).firstNotNullOfOrNull { cloud[it] }?.let { cloud[k] = it }
                if (k !in cloud) {
                    val m = cat.audio[k]
                    val title = now?.title ?: m?.title ?: if (k == OpenGs.KEY) OpenGs.item.title else k.substringAfterLast('/').substringBeforeLast('.')
                    val dur = now?.durationMs?.takeIf { it > 0 } ?: m?.durationMs ?: if (k == OpenGs.KEY) OpenGs.MS else 0L
                    cloud[k] = db.ringtones().insert(
                        Ringtone(name = title, uri = "file:" + (now?.let(Library::localName) ?: Library.fileName(k)), durationMs = dur, builtIn = false, remoteKey = now?.key ?: k),
                    )
                    if (now != null) cloud[now.key] = cloud.getValue(k)
                }
            }
            val taken = db.programs().all().map { it.name }
            val name = ProgramCopy.uniqueName(t.name, taken)
            val pid = db.programs().insert(
                Program(
                    name = name,
                    isCourse = t.isCourse,
                    dayCount = t.days.size,
                    dayLabels = Program.joinLabels(t.days.map { it.label }),
                    startIndex = t.startIndex,
                    startPinned = t.startIndex > 0,
                    showSeek = t.showSeek,
                    protect = t.isCourse,
                    numbered = true,
                    dayGroups = t.dayGroups,
                    meta = t.meta,
                ),
            )
            val bells = ArrayList<Bell>(t.bellCount)
            t.days.forEachIndexed { dayIdx, d ->
                d.bells.forEach { b ->
                    if (b.parts != null) {
                        val (at, rid, parts) = build(b) { k -> if (k.startsWith("raw:")) builtIn[k] ?: 0L else cloud[k] ?: 0L }
                        bells += Bell(hour = at / 60, minute = at % 60, name = b.name, ringtoneId = rid, enabled = b.on, programId = pid, day = dayIdx, parts = parts)
                        return@forEach
                    }
                    val (rid, parts) = resolveSound(b.sound, cat, { builtIn[it] ?: 0L }, { cloud[it] ?: 0L })
                    // Có bài mở đầu thì chuông bắt đầu 5:30; không có thì chỉ tụng, hết đúng giờ ghi trong mẫu.
                    val open = b.sound == "CHANTING_SANG_END" && OpenGs.on
                    bells += Bell(
                        hour = if (open) OpenGs.AT / 60 else b.hour,
                        minute = if (open) OpenGs.AT % 60 else b.minute,
                        name = b.name,
                        ringtoneId = rid,
                        enabled = true,
                        programId = pid,
                        day = dayIdx,
                        parts = parts,
                    )
                }
            }
            db.bells().insertAll(bells)
            pid to name
        }
    }
}
