package vn.chuongthien.app.ui

import android.content.Context
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
    /** Hướng dẫn quản trị (Bước 10, mockup M3b): chỉ mở từ trong Quản trị. */
    const val ADMIN = "huong-dan-quan-tri.md"

    /**
     * Bản tiếng Anh (anh chuyển việc 17 từ 1.3 sang 1.2, duyệt bản dịch 16/12): cùng tên file thêm "-en",
     * cùng số mục và thẻ hãng máy. App đang tiếng Anh thì mở bản này.
     */
    fun localized(file: String, en: Boolean = vn.chuongthien.app.Lang.en): String =
        if (en) file.removeSuffix(".md") + "-en.md" else file

    /**
     * Ảnh minh họa (Bước 11): dòng "Ảnh: ..." đã duyệt → file trong assets/guide. Ảnh không nằm trong kho:
     * workflow chụp bằng GuideShotsTest (Robolectric, tiếng Việt, giao diện sáng) ngay trước khi dựng APK,
     * nên ảnh luôn khớp giao diện của chính bản đó. Thiếu file (hoặc dòng không có trong bảng) thì ẩn dòng đi.
     */
    val IMAGES = linkedMapOf(
        "Ảnh: màn Thiết lập ban đầu." to "guide/thiet-lap-ban-dau.jpg",
        "Ảnh: màn Hôm nay có chuông kế tiếp." to "guide/hom-nay.jpg",
        "Ảnh: màn Tạo chương trình với 4 công tắc." to "guide/tao-chuong-trinh.jpg",
        "Ảnh: danh sách 3 ngày." to "guide/danh-sach-ngay.jpg",
        "Ảnh: màn Thêm lịch khóa thiền." to "guide/them-lich.jpg",
        "Ảnh: chuông kết hợp 2 phần." to "guide/chuong-ket-hop.jpg",
        "Ảnh: màn Khắc phục sự cố." to "guide/khac-phuc.jpg",
    )

    /** Ảnh của bản tiếng Anh: chụp giao diện tiếng Anh (anh chốt 16/12), cùng tên file trong guide/en. */
    val IMAGES_EN = linkedMapOf(
        "Image: the First setup screen." to "guide/en/thiet-lap-ban-dau.jpg",
        "Image: the Today screen with the next bell." to "guide/en/hom-nay.jpg",
        "Image: the New program screen with 4 switches." to "guide/en/tao-chuong-trinh.jpg",
        "Image: a list of 3 days." to "guide/en/danh-sach-ngay.jpg",
        "Image: the New course screen." to "guide/en/them-lich.jpg",
        "Image: a combined bell with 2 parts." to "guide/en/chuong-ket-hop.jpg",
        "Image: the Troubleshooting screen." to "guide/en/khac-phuc.jpg",
    )

    /** Dòng ảnh của bản tiếng Việt ("Ảnh: ") hoặc tiếng Anh ("Image: "). */
    fun isImageLine(line: String): Boolean = line.startsWith("Ảnh: ") || line.startsWith("Image: ")

    /** Ảnh của dòng "Ảnh: ...", hoặc null nếu không có. */
    fun image(ctx: Context, line: String): android.graphics.Bitmap? {
        val path = IMAGES[line.trim()] ?: IMAGES_EN[line.trim()] ?: return null
        return runCatching { ctx.assets.open(path).use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull()
    }

    /** Thẻ một hãng máy (`<details data-brand="...">` trong file Markdown, Hướng dẫn quản trị mục 1). */
    class Card(val brands: List<String>, val name: String, val lines: List<String>)

    /** Một dòng thường, hoặc một nhóm thẻ hãng máy đứng liền nhau. */
    sealed interface Block {
        class Line(val text: String) : Block
        class Cards(val cards: MutableList<Card> = mutableListOf()) : Block
    }

    /** Gom các thẻ `<details>` thành nhóm; dòng trống giữa các thẻ không tách nhóm. */
    fun blocks(lines: List<String>): List<Block> {
        val out = mutableListOf<Block>()
        var group: Block.Cards? = null
        var brands: List<String>? = null
        var name = ""
        val body = mutableListOf<String>()
        for (raw in lines) {
            val t = raw.trim()
            when {
                t.startsWith("<details") -> {
                    brands = Regex("data-brand=\"([^\"]*)\"").find(t)?.groupValues?.get(1).orEmpty()
                        .split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                    name = ""; body.clear()
                }
                brands != null && t.startsWith("<summary>") -> name = t.replace(Regex("<[^>]+>"), "").trim()
                brands != null && t.startsWith("</details>") -> {
                    val g = group ?: Block.Cards().also { group = it; out += it }
                    g.cards += Card(brands, name, body.toList().dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() })
                    brands = null
                }
                brands != null -> body += raw
                t.isEmpty() -> out += Block.Line(raw)
                else -> { group = null; out += Block.Line(raw) }
            }
        }
        return out
    }

    /** Hãng của máy đang dùng (Build.MANUFACTURER, Build.BRAND), chữ thường. */
    fun deviceBrands(): List<String> = listOf(android.os.Build.MANUFACTURER, android.os.Build.BRAND)
        .mapNotNull { it?.trim()?.lowercase()?.takeIf { s -> s.isNotEmpty() } }.distinct()

    /** Thẻ mở sẵn (đúng hãng máy, không khớp thì thẻ "other") và các thẻ còn lại (gom vào Xem hãng khác). */
    fun pick(cards: List<Card>, brands: List<String>): Pair<Card?, List<Card>> {
        val mine = cards.firstOrNull { c -> brands.any { it in c.brands } } ?: cards.firstOrNull { "other" in it.brands }
        return mine to cards.filter { it !== mine }
    }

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
    fun load(ctx: Context, file: String, en: Boolean = vn.chuongthien.app.Lang.en): List<Section> = synchronized(cache) {
        val name = localized(file, en)
        cache.getOrPut(name) { parse(ctx.assets.open(name).use { it.readBytes().toString(Charsets.UTF_8) }) }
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
    fun clean(line: String): String =
        line.trim().replace(Regex("<[^>]+>"), "").removePrefix("> ").removePrefix("- ").replace("**", "").trim('*', ' ')
}

/** Đổi **đậm** thành chữ đậm. */
private fun inline(text: String, bold: SpanStyle): AnnotatedString = buildAnnotatedString {
    val parts = text.split("**")
    parts.forEachIndexed { i, p -> if (i % 2 == 1) withStyle(bold) { append(p) } else append(p) }
}

/** Mục lục (mockup M3): ô tìm, mỗi mục một thẻ có số tròn. [section] khác 0 thì mở thẳng mục đó. */
@Composable
fun GuideScreen(file: String, title: String, section: Int, onBack: () -> Unit, onOpen: (Int) -> Unit, brands: List<String> = Guide.deviceBrands()) {
    val ctx = LocalContext.current
    val en = vn.chuongthien.app.Lang.en
    val sections = remember(file, en) { Guide.load(ctx, file, en) }
    val s = sections.firstOrNull { it.num == section }
    if (s != null) { GuideSection(s, onBack, brands); return }
    var query by remember { mutableStateOf("") }
    val found = remember(query, sections) { Guide.search(sections, query) }
    PageScaffold(title, onBack, bg = pal.bg) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true, shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Ico.Search, null, tint = pal.ink3, modifier = Modifier.size(18.dp)) },
            placeholder = { Text(if (file == Guide.ADMIN) tr("Tìm trong hướng dẫn quản trị", "Search the admin guide") else tr("Tìm trong hướng dẫn", "Search the guide")) },
            modifier = Modifier.fillMaxWidth(),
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

/** Một mục (mockup M3a): đoạn mở đầu, bước đánh số, ví dụ in nghiêng, hộp lưu ý, chỗ ảnh, thẻ hãng máy. */
@Composable
private fun GuideSection(s: Guide.Section, onBack: () -> Unit, brands: List<String>) {
    PageScaffold(s.title, onBack, bg = pal.bg) {
        Guide.blocks(s.lines).forEach { b ->
            when (b) {
                is Guide.Block.Line -> GuideLine(b.text)
                is Guide.Block.Cards -> {
                    // Ghi chú cho AI lập trình, việc 2: thẻ đúng hãng mở sẵn, các hãng khác gom vào Xem hãng khác (đóng sẵn).
                    val (mine, others) = Guide.pick(b.cards, brands)
                    if (mine != null) Fold(mine.name, initiallyOpen = true) { mine.lines.forEach { GuideLine(it) } }
                    if (others.isNotEmpty()) Fold(tr("Xem hãng khác", "Other brands"), initiallyOpen = false) {
                        others.forEach { c -> Fold(c.name, initiallyOpen = false) { c.lines.forEach { GuideLine(it) } } }
                    }
                }
            }
        }
    }
}

/** Thẻ chạm để mở / đóng (thay cho `<details>`, không để lộ mã HTML). */
@Composable
private fun Fold(title: String, initiallyOpen: Boolean, content: @Composable ColumnScope.() -> Unit) {
    var open by remember(title) { mutableStateOf(initiallyOpen) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.surface)
            .border(1.dp, pal.line, RoundedCornerShape(12.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }
                .semantics { stateDescription = if (open) tr("Đang mở", "Expanded") else tr("Đang đóng", "Collapsed") }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), color = pal.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Icon(Ico.Down, null, tint = pal.ink3, modifier = Modifier.size(18.dp).rotate(if (open) 180f else 0f))
        }
        if (open) Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Một dòng Markdown đã duyệt, hiện không có ký hiệu. */
@Composable
private fun GuideLine(raw: String) {
    val bold = SpanStyle(fontWeight = FontWeight.SemiBold)
    val body = 14.5.sp
    val lh = 22.sp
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
        Guide.isImageLine(line) -> GuideImage(line)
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

/** Ảnh minh họa cho dòng "Ảnh: ..." (Bước 11); không có ảnh thì không hiện gì. */
@Composable
private fun GuideImage(line: String) {
    val ctx = LocalContext.current
    val bmp = remember(line) { Guide.image(ctx, line)?.asImageBitmap() } ?: return
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Image(
            bmp, line.removePrefix("Ảnh: ").removePrefix("Image: ").trimEnd('.'),
            Modifier.fillMaxWidth(0.72f).clip(RoundedCornerShape(12.dp)).border(1.dp, pal.line, RoundedCornerShape(12.dp)),
            contentScale = ContentScale.FillWidth,
        )
    }
}
