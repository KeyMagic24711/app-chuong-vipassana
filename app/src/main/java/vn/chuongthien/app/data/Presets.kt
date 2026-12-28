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
    data class BellSpec(val hour: Int, val minute: Int, val name: String, val sound: String)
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

    const val REMOTE_KEY = "presets/chuong_mau.json"

    @Volatile private var cached: Catalog? = null

    private fun remoteCache(ctx: Context) = java.io.File(ctx.applicationContext.filesDir, "chuong_mau_remote.json")

    internal fun clearCache() { cached = null }

    private fun loadBundled(ctx: Context): Catalog =
        parse(ctx.applicationContext.assets.open("chuong_mau.json").bufferedReader().use { it.readText() })

    fun load(ctx: Context): Catalog = cached ?: synchronized(this) {
        cached ?: run {
            val bundled = loadBundled(ctx)
            val remote = runCatching { remoteCache(ctx).takeIf { it.exists() }?.readText()?.let(::parse) }
                .getOrNull()?.takeIf { it.templates.isNotEmpty() && it.version >= bundled.version }
            (remote ?: bundled).also { cached = it }
        }
    }

    /** Bản 1.7: tải bộ mẫu khóa mới nhất từ máy chủ; máy đã tải mẫu cũ giữ nguyên lịch đang dùng. */
    suspend fun sync(ctx: Context): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val bundled = loadBundled(ctx)
        val fresh = Library.bases.firstNotNullOfOrNull { b ->
            runCatching {
                val c = (java.net.URL(Library.url(b, REMOTE_KEY)).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 10_000; readTimeout = 15_000
                }
                try {
                    if (c.responseCode !in 200..299) null else c.inputStream.bufferedReader().use { it.readText() }
                } finally { c.disconnect() }
            }.getOrNull()
        } ?: return@withContext false
        val parsed = runCatching { parse(fresh) }.getOrNull()?.takeIf { it.templates.isNotEmpty() && it.version >= bundled.version }
            ?: return@withContext false
        val prev = cached?.version ?: bundled.version
        runCatching { remoteCache(ctx).writeText(fresh) }
        cached = parsed
        parsed.version != prev || parsed.templates.size != bundled.templates.size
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

    fun all(ctx: Context): List<Template> = load(ctx).templates

    fun byId(ctx: Context, id: String): Template? = load(ctx).templates.firstOrNull { it.id == id }

    /** Chuỗi mô tả ngắn cho mỗi mẫu trong danh sách "Mẫu có sẵn" (Mẫu 19.2). */
    fun subtitle(t: Template, alreadyHave: Boolean): String {
        val base = if (t.id == ID_GROUP_SITTING) {
            tr("5:30, 13:30 và 19:00 mỗi ngày", "5:30, 13:30 and 19:00 every day")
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
        else -> if (sound.startsWith("audio/")) cloudId(sound) to null else builtInId("raw:bell_3") to null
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
        val t = cat.templates.firstOrNull { it.id == presetId }
            ?: throw IllegalArgumentException("Không có mẫu: $presetId")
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
                        else -> if (b.sound.startsWith("audio/")) neededKeys += b.sound
                    }
                }
            }
            for (k in neededKeys) {
                if (k !in cloud) {
                    val m = cat.audio[k]
                    val title = m?.title ?: if (k == OpenGs.KEY) OpenGs.item.title else k.substringAfterLast('/').substringBeforeLast('.')
                    val dur = m?.durationMs ?: if (k == OpenGs.KEY) OpenGs.MS else 0L
                    cloud[k] = db.ringtones().insert(
                        Ringtone(name = title, uri = "file:" + Library.fileName(k), durationMs = dur, builtIn = false, remoteKey = k),
                    )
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
