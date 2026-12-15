package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.tr
import java.text.Normalizer

/**
 * Trang hướng dẫn (bản 1.2, Bước 9, mockup M3, M3a). Lời lấy nguyên văn từ file Markdown anh đã duyệt
 * (`ban-giao/huong-dan/`, chép vào assets; test so hai bản phải giống hệt). Mỗi mục "## N. Tên" là một màn.
 * Trang Hướng dẫn quản trị (Bước 10) dùng chung màn này với file khác.
 */
object Guide {
    const val USER = "huong-dan-su-dung.md"

    class Section(val num: Int, val title: String, val lines: List<String>) {
        /** Chữ thường, bỏ dấu, để tìm. */
        val plain: String by lazy { fold(title + "\n" + lines.joinToString("\n")) }
    }

    fun parse(text: String): List<Section> {
        val out = mutableListOf<Section>()
        var title: String? = null
        var num = 0
        val body = mutableListOf<String>()
        fun flush() { title?.let { out += Section(num, it, body.toList().dropWhile { l -> l.isBlank() }.dropLastWhile { l -> l.isBlank() }) } }
        for (line in text.replace("\r", "").lines()) {
            val m = Regex("""^## (\d+)\. (.+)$""").find(line)
            if (m != null) {
                flush(); body.clear()
                num = m.groupValues[1].toInt(); title = m.groupValues[2].trim()
            } else if (title != null) body += line
        }
        flush()
        return out
    }

    private val cache = mutableMapOf<String, List<Section>>()
    fun load(ctx: Context, file: String): List<Section> = synchronized(cache) {
        cache.getOrPut(file) { parse(ctx.assets.open(file).use { it.readBytes().toString(Charsets.UTF_8) }) }
    }

    /** Bỏ dấu tiếng Việt và chữ hoa: gõ "bo ghim" vẫn tìm ra "Bỏ ghim". */
    fun fold(s: String): String =
        Normalizer.normalize(s.lowercase().replace('đ', 'd'), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    /** Các mục có chữ cần tìm, kèm dòng đầu tiên có chữ đó (bỏ dấu ** và *). */
    fun search(sections: List<Section>, query: String): List<Pair<Section, String?>> {
        val q = fold(query.trim())
        if (q.isEmpty()) return sections.map { it to null }
        return sections.filter { q in it.plain }.map { s ->
            s to s.lines.firstOrNull { q in fold(it) }?.let { clean(it) }
        }
    }

    /** Bỏ ký hiệu Markdown để hiện một dòng thường. */
    fun clean(line: String): String = line.trim().removePrefix("> ").removePrefix("- ").replace("**", "").trim('*', ' ')
}

/** Đổi **đậm** thành chữ đậm. */
private fun inline(text: String, bold: SpanStyle): AnnotatedString = buildAnnotatedString {
    val parts = text.split("**")
    parts.forEachIndexed { i, p -> if (i % 2 == 1) withStyle(bold) { append(p) } else append(p) }
}

/** Mục lục (mockup M3): ô tìm, mỗi mục một thẻ có số tròn. [section] khác 0 thì mở thẳng mục đó. */
@Composable
fun GuideScreen(file: String, title: String, section: Int, onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val ctx = LocalContext.current
    val sections = remember(file) { Guide.load(ctx, file) }
    val s = sections.firstOrNull { it.num == section }
    if (s != null) { GuideSection(s, onBack); return }
    var query by remember { mutableStateOf("") }
    val found = remember(query) { Guide.search(sections, query) }
    PageScaffold(title, onBack, bg = pal.bg) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true, shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Ico.Search, null, tint = pal.ink3, modifier = Modifier.size(18.dp)) },
            placeholder = { Text(tr("Tìm trong hướng dẫn", "Search the guide")) }, modifier = Modifier.fillMaxWidth(),
        )
        if (found.isEmpty()) Muted(tr("Không tìm thấy mục nào có chữ này.", "No section contains this text."), Modifier.padding(4.dp))
        found.forEach { (sec, hit) ->
            SoftCard(onClick = { onOpen(sec.num) }) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(pal.chip), contentAlignment = Alignment.Center) {
                        Text(sec.num.toString(), color = pal.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(sec.title, color = pal.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                        if (hit != null) Muted(hit, size = 12)
                    }
                    Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Một mục (mockup M3a): đoạn mở đầu, bước đánh số, ví dụ in nghiêng, hộp lưu ý, chỗ ảnh. */
@Composable
private fun GuideSection(s: Guide.Section, onBack: () -> Unit) {
    val bold = SpanStyle(fontWeight = FontWeight.SemiBold)
    val body = 14.5.sp
    val lh = 22.sp
    PageScaffold(s.title, onBack, bg = pal.bg) {
        s.lines.forEach { raw ->
            val indent = raw.length - raw.trimStart().length
            val line = raw.trim()
            val pad = Modifier.padding(start = if (indent >= 2) 22.dp else 0.dp)
            val num = Regex("""^(\d+)\. (.+)$""").find(line)
            when {
                line.isEmpty() -> {}
                line.startsWith("### ") -> Text(line.removePrefix("### "), Modifier.padding(top = 8.dp), color = pal.gold, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                line.startsWith("> ") -> Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.surface2)
                        .border(1.dp, pal.gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp)).padding(12.dp),
                ) { Text(inline(line.removePrefix("> "), bold), color = pal.ink, fontSize = body, lineHeight = lh) }
                line.startsWith("Ảnh: ") -> Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.surface2)
                        .border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) { Muted(line, size = 13) }
                line.startsWith("*") && line.endsWith("*") && !line.startsWith("**") ->
                    Text(inline(line.trim('*'), bold), pad, color = pal.ink2, fontSize = body, lineHeight = lh, fontStyle = FontStyle.Italic)
                line.startsWith("- ") -> Row(pad) {
                    Text("•", Modifier.width(16.dp), color = pal.gold, fontSize = body, lineHeight = lh)
                    Text(inline(line.removePrefix("- "), bold), color = pal.ink, fontSize = body, lineHeight = lh)
                }
                num != null -> Row(pad) {
                    Text(num.groupValues[1] + ".", Modifier.width(22.dp), color = pal.ink, fontSize = body, lineHeight = lh, fontWeight = FontWeight.Medium)
                    Text(inline(num.groupValues[2], bold), color = pal.ink, fontSize = body, lineHeight = lh)
                }
                else -> Text(inline(line, bold), pad, color = pal.ink, fontSize = body, lineHeight = lh)
            }
        }
    }
}
