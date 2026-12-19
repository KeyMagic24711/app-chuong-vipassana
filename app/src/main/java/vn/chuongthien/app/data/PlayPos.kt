package vn.chuongthien.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Vị trí phát của một phần "Đổi theo ngày" (bản 1.3.1, mục 7): đang ở mục [idx], đã thật sự kêu với mục đó vào ngày
 * [played] (epochDay, -1 là chưa). Khóa là chuông gốc ([PlayPos.key]) và số thứ tự phần.
 */
@Entity(tableName = "play_pos", primaryKeys = ["bellId", "part"])
data class PlayPosRow(val bellId: Long, val part: Int, val idx: Int, val played: Long)

@Dao
interface PlayPosDao {
    @Query("SELECT * FROM play_pos")
    suspend fun all(): List<PlayPosRow>

    @Query("SELECT * FROM play_pos WHERE bellId IN (:ids)")
    suspend fun forBells(ids: List<Long>): List<PlayPosRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(rows: List<PlayPosRow>)

    /** Dòng của chuông không còn (không chuông nào dùng làm khóa). Chạy cùng việc dọn hằng ngày. */
    @Query("DELETE FROM play_pos WHERE bellId NOT IN (SELECT id FROM bell) AND bellId NOT IN (SELECT originId FROM bell WHERE originId IS NOT NULL)")
    suspend fun deleteOrphans(): Int
}

/**
 * Vị trí phát của chuông "Đổi theo ngày" lưu một chỗ, trong bảng `play_pos` (bản 1.3.1, mục 7), không còn trong JSON
 * `bell.parts`:
 * - Phát chuông chỉ ghi bảng này, không đổi dữ liệu chuông (sao lưu không phình mỗi ngày, Hôm nay không báo "khác lịch
 *   gốc" sai, sửa chuông đang mở không ghi đè vị trí vừa đi tiếp).
 * - Chuông của bản riêng Hôm nay (`Bell.originId`) dùng chung vị trí với chuông gốc, nên sửa ở Hôm nay rồi qua ngày không lặp bài.
 * - Bản chạy riêng của khóa có chuông riêng nên mỗi khóa đi từ bài 1 (hoặc bài đã chọn tay ở chương trình gốc).
 *
 * Đọc: [withPos] đè vị trí trong bảng lên JSON (JSON cũ chỉ còn dùng khi không có dòng nào). Ghi: JSON luôn ở mục 0,
 * chưa phát ([strip]).
 */
object PlayPos {
    /** Chuông giữ vị trí: chuông gốc của bản riêng Hôm nay, không thì chính nó. */
    fun key(b: Bell): Long = b.originId ?: b.id

    /** JSON không còn vị trí (mọi phần ở mục 0, chưa phát). */
    fun strip(parts: String?): String? {
        val e = Ext.parse(parts) ?: return parts
        if (e.parts.all { it.idx == 0 && it.played == -1L }) return parts
        return e.copy(parts = e.parts.map { it.copy(idx = 0, played = -1) }).toJson()
    }

    /** Dòng vị trí của các chuông: khóa chuông → (phần → dòng). */
    suspend fun rows(db: AppDb, bells: Collection<Bell>): Map<Long, Map<Int, PlayPosRow>> {
        val keys = bells.filter { it.parts != null }.map { key(it) }.distinct()
        if (keys.isEmpty()) return emptyMap()
        return keys.chunked(500).flatMap { db.playPos().forBells(it) }.groupBy { it.bellId }.mapValues { (_, l) -> l.associateBy { it.part } }
    }

    /** Chuông [b] với vị trí phát đọc từ [rows] (kết quả của [rows]). */
    fun apply(b: Bell, rows: Map<Long, Map<Int, PlayPosRow>>): Bell {
        val mine = rows[key(b)] ?: return b
        val e = Ext.parse(b.parts) ?: return b
        val parts = e.parts.mapIndexed { i, p -> mine[i]?.takeIf { p.rotate }?.let { r -> p.copy(idx = r.idx, played = r.played) } ?: p }
        return b.copy(parts = e.copy(parts = parts).toJson())
    }

    suspend fun withPos(db: AppDb, bells: List<Bell>): List<Bell> {
        val r = rows(db, bells)
        return if (r.isEmpty()) bells else bells.map { apply(it, r) }
    }

    suspend fun withPos(db: AppDb, b: Bell): Bell = withPos(db, listOf(b)).single()

    /** Ghi vị trí các phần đổi theo ngày của [ext] cho khóa [key]. */
    suspend fun save(db: AppDb, key: Long, ext: Ext) {
        val l = ext.parts.mapIndexedNotNull { i, p -> if (p.rotate) PlayPosRow(key, i, p.idx, p.played) else null }
        if (l.isNotEmpty()) db.playPos().put(l)
    }

    /** Chuông [b] (đã đọc vị trí bằng [withPos]) thật sự kêu ngày [day]: các phần đổi theo ngày lên mục của ngày đó. */
    suspend fun markPlayed(db: AppDb, b: Bell, day: Long) {
        val e = Ext.parse(b.parts) ?: return
        if (e.parts.none { it.rotate }) return
        save(db, key(b), e.played(day))
    }

    /**
     * Lưu chuông từ màn sửa: [old] là chuông lúc mở màn (đã có vị trí), [new] là chuông lưu (id thật). Chỉ ghi vị trí của
     * phần người dùng đã chọn tay (khác lúc mở), để chuông kêu trong lúc đang sửa không bị lùi lại.
     */
    suspend fun keepChosen(db: AppDb, old: Bell?, new: Bell) {
        val e = Ext.parse(new.parts) ?: return
        val before = Ext.parse(old?.parts)?.parts.orEmpty()
        val l = e.parts.mapIndexedNotNull { i, p ->
            if (!p.rotate) return@mapIndexedNotNull null
            val o = before.getOrNull(i)
            val changed = if (o == null) p.idx != 0 || p.played != -1L else o.idx != p.idx || o.played != p.played
            if (changed) PlayPosRow(key(new), i, p.idx, p.played) else null
        }
        if (l.isNotEmpty()) db.playPos().put(l)
    }

    /** Chép vị trí từ chuông [from] sang chuông [toKey] (chuông mới thay cho nó). [restart]: giữ mục, coi như chưa phát. */
    suspend fun copy(db: AppDb, from: Bell, toKey: Long, restart: Boolean = false) {
        val r = db.playPos().forBells(listOf(key(from)))
        if (r.isEmpty()) return
        db.playPos().put(r.map { it.copy(bellId = toKey, played = if (restart) -1 else it.played) })
    }

    // ───────── Chuyển dữ liệu cũ (migration 7 → 8, nhập file sao lưu schema < 8) ─────────

    private class Row(val id: Long, val programId: Long, val day: Int, val hour: Int, val minute: Int, val name: String, val ringtoneId: Long, val parts: String?)

    /**
     * Chuyển vị trí trong JSON `bell.parts` sang bảng `play_pos` rồi đưa JSON về mục 0, chưa phát. Chuông của bản riêng
     * Hôm nay (chương trình có forDay) nối với chuông gốc khi khớp đúng một chuông cùng ngày, giờ, phút, tên, nhạc;
     * vị trí lấy bên đi xa hơn. Chạy trong giao dịch của người gọi; bảng và cột phải có sẵn.
     */
    fun convert(db: SupportSQLiteDatabase) {
        val rows = ArrayList<Row>()
        db.query("SELECT id, programId, day, hour, minute, name, ringtoneId, parts FROM bell").use { c ->
            while (c.moveToNext()) rows += Row(c.getLong(0), c.getLong(1), c.getInt(2), c.getInt(3), c.getInt(4), c.getString(5), c.getLong(6), if (c.isNull(7)) null else c.getString(7))
        }
        // Bản riêng Hôm nay: id chương trình → chương trình gốc.
        val today = HashMap<Long, Long>()
        db.query("SELECT id, runOf FROM program WHERE forDay IS NOT NULL AND runOf IS NOT NULL").use { c ->
            while (c.moveToNext()) today[c.getLong(0)] = c.getLong(1)
        }
        fun sig(r: Row) = listOf(r.day, r.hour, r.minute, r.name, r.ringtoneId)
        val byProgram = rows.groupBy { it.programId }
        val origin = HashMap<Long, Long>()
        for (r in rows) {
            val src = today[r.programId] ?: continue
            val m = byProgram[src].orEmpty().filter { sig(it) == sig(r) }
            if (m.size == 1) origin[r.id] = m[0].id
        }
        // Vị trí theo khóa (chuông gốc); hai chuông cùng khóa thì lấy bên đi xa hơn (ngày phát muộn hơn).
        val pos = HashMap<Pair<Long, Int>, PlayPosRow>()
        for (r in rows) {
            val e = Ext.parse(r.parts) ?: continue
            val k = origin[r.id] ?: r.id
            e.parts.forEachIndexed { i, p ->
                if (!p.rotate || (p.idx == 0 && p.played == -1L)) return@forEachIndexed
                val cand = PlayPosRow(k, i, p.idx, p.played)
                val cur = pos[k to i]
                if (cur == null || cand.played > cur.played) pos[k to i] = cand
            }
        }
        db.query("SELECT bellId, part, idx, played FROM play_pos").use { c ->
            // Đã có dòng (nhập lại vào máy đang có bảng): giữ dòng có sẵn nếu đi xa hơn.
            while (c.moveToNext()) {
                val have = PlayPosRow(c.getLong(0), c.getInt(1), c.getInt(2), c.getLong(3))
                val cur = pos[have.bellId to have.part]
                if (cur != null && have.played >= cur.played) pos.remove(have.bellId to have.part)
            }
        }
        pos.values.forEach {
            db.execSQL("INSERT OR REPLACE INTO play_pos(bellId, part, idx, played) VALUES(?, ?, ?, ?)", arrayOf<Any>(it.bellId, it.part, it.idx, it.played))
        }
        origin.forEach { (id, o) -> db.execSQL("UPDATE bell SET originId = ? WHERE id = ?", arrayOf<Any>(o, id)) }
        for (r in rows) {
            val clean = strip(r.parts)
            if (clean != r.parts) db.execSQL("UPDATE bell SET parts = ? WHERE id = ?", arrayOf<Any?>(clean, r.id))
        }
    }
}
