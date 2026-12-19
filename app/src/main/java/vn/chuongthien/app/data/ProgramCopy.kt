package vn.chuongthien.app.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Bản 1.4 (R6, KE-HOACH-v1.4.md Bước 8): chép một chương trình từ gói dữ liệu của máy này sang gói của máy khác, trên JSON
 * của gói (Backup.snapshot), không đụng cơ sở dữ liệu nào. Máy nhận đã có chương trình cùng tên thì thêm bản "{tên} (2)",
 * không ghi đè. Chuông giữ nguyên giờ, ngày, cài đặt mở rộng; nhạc chuông được đối chiếu: nhạc có sẵn theo đường dẫn, nhạc
 * kho và nhạc tự thêm theo khóa cloud (máy nhận tự tải bài còn thiếu), không khớp thì thêm dòng nhạc mới.
 */
object ProgramCopy {
    class Result(val data: JSONObject, val name: String, val programId: Long)

    private fun arr(o: JSONObject, t: String): JSONArray = o.optJSONArray(t) ?: JSONArray()
    private fun list(a: JSONArray) = List(a.length()) { a.getJSONObject(it) }
    private fun maxId(a: JSONArray) = list(a).maxOfOrNull { it.optLong("id") } ?: 0L
    /** Cột kiểu Boolean trong gói là số 0/1 (đọc thẳng từ SQLite). */
    private fun flag(o: JSONObject, k: String) = o.optLong(k, 0L) != 0L
    private fun nullable(o: JSONObject, k: String): Long? = if (!o.has(k) || o.isNull(k)) null else o.optLong(k)

    /** Tên chưa có trong danh sách chương trình (không tính bản chạy riêng): "{tên}", "{tên} (2)", "{tên} (3)"… */
    fun uniqueName(name: String, taken: Collection<String>): String {
        if (name !in taken) return name
        var n = 2
        while ("$name ($n)" in taken) n++
        return "$name ($n)"
    }

    fun merge(src: JSONObject, programId: Long, dst: JSONObject): Result {
        val out = JSONObject(dst.toString())
        val prog = list(arr(src, "program")).firstOrNull { it.optLong("id") == programId }
            ?: throw IllegalArgumentException("Không có chương trình $programId")
        val bells = list(arr(src, "bell")).filter { it.optLong("programId") == programId }
        val srcRings = list(arr(src, "ringtone")).associateBy { it.optLong("id") }

        // Nhạc dùng trong chương trình: nhạc của chuông và mọi nhạc trong cài đặt mở rộng.
        val used = LinkedHashSet<Long>()
        bells.forEach { b ->
            used += b.optLong("ringtoneId")
            Ext.parse(b.optString("parts").takeIf { !b.isNull("parts") })?.parts?.forEach { p -> p.items.forEach { used += it } }
        }
        val dstRings = arr(out, "ringtone")
        var nextRing = maxId(dstRings)
        val ringMap = HashMap<Long, Long>()
        for (id in used) {
            val r = srcRings[id] ?: continue
            val key = r.optString("remoteKey").takeIf { !r.isNull("remoteKey") && it.isNotEmpty() }
            val match = list(dstRings).firstOrNull { d ->
                when {
                    flag(r, "builtIn") -> flag(d, "builtIn") && d.optString("uri") == r.optString("uri")
                    key != null -> d.optString("remoteKey") == key
                    else -> !flag(d, "builtIn") && d.optString("uri") == r.optString("uri") && d.optString("name") == r.optString("name")
                }
            }
            ringMap[id] = match?.optLong("id") ?: run {
                nextRing++
                dstRings.put(JSONObject(r.toString()).put("id", nextRing))
                nextRing
            }
        }
        out.put("ringtone", dstRings)

        val progs = arr(out, "program")
        val taken = list(progs).filter { nullable(it, "runOf") == null && nullable(it, "forDay") == null }.map { it.optString("name") }
        val name = uniqueName(prog.optString("name"), taken)
        val newProg = maxId(progs) + 1
        progs.put(JSONObject(prog.toString()).put("id", newProg).put("name", name).put("runOf", JSONObject.NULL).put("forDay", JSONObject.NULL))
        out.put("program", progs)

        val dstBells = arr(out, "bell")
        var nextBell = maxId(dstBells)
        for (b in bells) {
            nextBell++
            val nb = JSONObject(b.toString()).put("id", nextBell).put("programId", newProg).put("originId", JSONObject.NULL)
                .put("ringtoneId", ringMap[b.optLong("ringtoneId")] ?: b.optLong("ringtoneId"))
            val ext = Ext.parse(b.optString("parts").takeIf { !b.isNull("parts") })
            if (ext != null) nb.put("parts", ext.copy(parts = ext.parts.map { p ->
                p.copy(items = p.items.map { item -> item.map { ringMap[it] ?: it } })
            }).toJson())
            dstBells.put(nb)
        }
        out.put("bell", dstBells)
        return Result(out, name, newProg)
    }
}
