@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package vn.chuongthien.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

// Các mảnh giao diện dựng theo style.css của bộ mockup đã duyệt.

val Pill = RoundedCornerShape(999.dp)
val R14 = RoundedCornerShape(14.dp)
val R12 = RoundedCornerShape(12.dp)

/** Vạch màu dọc 4dp ở mép trái (thẻ khóa đang chạy, chuông kế tiếp). */
fun Modifier.leftBar(color: Color): Modifier = drawBehind {
    drawRect(color, size = Size(4.dp.toPx(), size.height))
}

/** Chữ tiêu đề của bảng và hộp thoại (h3). */
@Composable
fun H3(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Tok.title)

/** Chữ nhỏ màu nhạt (.sm .mut). */
@Composable
fun Mut(text: String, modifier: Modifier = Modifier, size: Float = 13.5f, color: Color = Tok.ink2, align: TextAlign? = null) =
    Text(text, modifier, fontSize = size.sp, lineHeight = (size * 1.45f).sp, color = color, textAlign = align)

/** Thẻ (.card). [run]: nền kem, vạch vàng bên trái như khóa đang chạy. */
@Composable
fun MCard(
    modifier: Modifier = Modifier,
    run: Boolean = false,
    onClick: (() -> Unit)? = null,
    pad: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    gap: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    var m = modifier.fillMaxWidth().clip(R14)
    m = if (run) m.background(Tok.surface2).leftBar(Tok.gold) else m.background(Tok.card).border(1.dp, Tok.line, R14)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(pad).padding(start = if (run) 4.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(gap), content = content)
}

enum class BK { PRIMARY, GHOST, OUT, DANGER, DOUT, TONAL }

/** Nút viên thuốc như mockup. size: 0 thường, 1 nhỏ, 2 rất nhỏ. */
@Composable
fun PBtn(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: BK = BK.PRIMARY,
    size: Int = 0,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val bg = when (kind) {
        BK.PRIMARY -> Tok.primary
        BK.DANGER -> Tok.danger
        BK.TONAL -> Tok.chip
        else -> Color.Transparent
    }
    val fg = when (kind) {
        BK.PRIMARY -> Tok.onPrimary
        BK.DANGER -> Tok.bg
        BK.DOUT -> Tok.danger
        else -> Tok.accent
    }
    var m = modifier.alpha(if (enabled) 1f else 0.4f).clip(Pill).background(bg)
    if (kind == BK.OUT) m = m.border(1.5.dp, Tok.accent, Pill)
    if (kind == BK.DOUT) m = m.border(1.5.dp, Tok.danger, Pill)
    m = m.clickable(enabled = enabled, onClick = onClick)
    val (h, v, fs) = when (size) {
        1 -> Triple(14.dp, 8.dp, 13.5f)
        2 -> Triple(12.dp, 6.dp, 12.5f)
        else -> Triple(20.dp, 11.dp, 14.5f)
    }
    Row(m.padding(horizontal = h, vertical = v), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, null, Modifier.size((fs + 2).dp), tint = fg)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = fg, fontSize = fs.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Hàng nút cuối hộp thoại, dồn sang phải. */
@Composable
fun BRow(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), content = content)

/** Hộp thoại bo 24 như mockup. [kick]: dòng chữ đỏ nhỏ phía trên tiêu đề (vd. XÁC NHẬN LẦN 2). */
@Composable
fun MDialog(
    onDismiss: () -> Unit,
    title: String,
    kick: String? = null,
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Tok.bg)
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (kick != null) Text(kick, fontSize = 11.5.sp, letterSpacing = 0.9.sp, fontWeight = FontWeight.SemiBold, color = Tok.danger)
            H3(title)
            content()
            BRow(buttons)
        }
    }
}

/** Bảng kéo từ dưới lên, bo 24, có vạch kéo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Tok.bg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Tok.line2)) },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

/** Nhãn của ô nhập (.fl label) và nội dung bên dưới. */
@Composable
fun MField(label: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, fontSize = 12.5.sp, color = Tok.ink2, modifier = Modifier.padding(start = 2.dp))
        content()
    }
}

/** Ô bấm có viền (.inp), dùng cho ô chọn. */
@Composable
fun InputBox(onClick: (() -> Unit)? = null, error: Boolean = false, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    var m = modifier.fillMaxWidth().heightIn(min = 48.dp).clip(R12).background(Tok.bg).border(1.dp, if (error) Tok.danger else Tok.line2, R12)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/** Ô gõ chữ bo 12 theo màu mockup. */
@Composable
fun MText(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: Boolean = false,
    password: Boolean = false,
    keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = if (placeholder.isEmpty()) null else ({ Text(placeholder, color = Tok.ink3) }),
        isError = error,
        singleLine = true,
        shape = R12,
        keyboardOptions = keyboard,
        trailingIcon = trailing,
        visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation()
        else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Tok.gold,
            unfocusedBorderColor = Tok.line2,
            errorBorderColor = Tok.danger,
            focusedContainerColor = Tok.bg,
            unfocusedContainerColor = Tok.bg,
            cursorColor = Tok.gold,
        ),
    )
}

/** Tiêu đề nhóm màu vàng (.sec), chữ nhỏ bên phải nếu có. */
@Composable
fun Sec(title: String, right: String = "", modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Tok.gold)
        if (right.isNotEmpty()) Text(right, fontSize = 12.5.sp, color = Tok.ink3)
    }
}

/** Một dòng danh sách có vạch dưới (.lrow). */
@Composable
fun LRow(
    title: String,
    sub: String = "",
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    titleColor: Color = Color.Unspecified,
    badge: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    divider: Boolean = true,
) {
    var m = modifier.fillMaxWidth()
    if (onClick != null || onLongClick != null) m = m.clickableLong(onClick ?: {}, onLongClick)
    Column(m) {
        Row(Modifier.padding(horizontal = 2.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (leading != null) leading()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (titleColor == Color.Unspecified) Tok.ink else titleColor, modifier = Modifier.weight(1f, fill = false))
                    if (badge != null) badge()
                }
                if (sub.isNotEmpty()) Text(sub, fontSize = 12.5.sp, lineHeight = 17.sp, color = Tok.ink2)
            }
            if (trailing != null) trailing()
        }
        if (divider) HorizontalDivider(color = Tok.line)
    }
}

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.clickableLong(onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier =
    combinedClickable(onClick = onClick, onLongClick = onLongClick)

/** Nhãn nhỏ (.badge). kind: 0 thường, 1 đậm, 2 đạt, 3 lỗi. */
@Composable
fun MBadge(text: String, kind: Int = 0) {
    val (bg, fg) = when (kind) {
        1 -> Tok.primary to Tok.onPrimary
        2 -> Tok.okBg to Tok.ok
        3 -> Tok.dangerBg to Tok.danger
        else -> Tok.chip to Tok.accent
    }
    Text(text, Modifier.clip(Pill).background(bg).padding(horizontal = 9.dp, vertical = 4.dp), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = fg, maxLines = 1)
}

/** Ô chọn nhỏ (.chip). */
@Composable
fun MChip(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sh = RoundedCornerShape(10.dp)
    Text(
        text,
        modifier.clip(sh).background(if (on) Tok.primary else Tok.bg).border(1.dp, if (on) Tok.primary else Tok.line2, sh)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        fontSize = 13.sp, color = if (on) Tok.onPrimary else Tok.ink, textAlign = TextAlign.Center, maxLines = 1,
    )
}

/** Lựa chọn có nút tròn (.opt). */
@Composable
fun OptRow(title: String, sub: String = "", on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(R14).background(if (on) Tok.surface2 else Tok.bg)
            .border(1.dp, if (on) Tok.gold else Tok.line, R14).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(20.dp).border(2.dp, if (on) Tok.primary else Tok.ink3, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (on) Box(Modifier.size(10.dp).clip(CircleShape).background(Tok.primary)) }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Tok.ink)
            if (sub.isNotEmpty()) Text(sub, fontSize = 12.5.sp, color = Tok.ink2)
        }
    }
}

/** Ô tích kèm giải thích (.chk). */
@Composable
fun CheckRow(title: String, sub: String, checked: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).clip(R14)
            .background(if (checked) Tok.surface2 else Tok.bg)
            .border(1.dp, if (checked) Tok.gold else Tok.line, R14)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val sh = RoundedCornerShape(6.dp)
        Box(
            Modifier.padding(top = 1.dp).size(22.dp).clip(sh)
                .background(if (checked) Tok.primary else Color.Transparent)
                .border(if (checked) 0.dp else 2.dp, if (checked) Color.Transparent else Tok.ink3, sh),
            contentAlignment = Alignment.Center,
        ) { if (checked) Icon(Ic.Check, null, Modifier.size(16.dp), tint = Tok.onPrimary) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Tok.ink)
            Text(sub, fontSize = 13.sp, lineHeight = 19.sp, color = Tok.ink2)
        }
    }
}

/** Ô ghi chú nền kem (.note). */
@Composable
fun NoteBox(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(R14).background(Tok.surface2).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)

/** Cảnh báo đỏ (.warnc) với nút sửa ngay. */
@Composable
fun WarnCard(text: String, button: String? = null, icon: ImageVector = Ic.Warn, onClick: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clip(R14).background(Tok.dangerBg).border(1.dp, Tok.dangerLine, R14).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = Tok.dangerInk)
        Text(text, Modifier.weight(1f), fontSize = 13.5.sp, lineHeight = 19.sp, color = Tok.dangerInk)
        if (button != null) Text(
            button,
            Modifier.clip(Pill).background(Tok.dangerInk).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
            fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Tok.dangerBg, maxLines = 1,
        )
    }
}

/** Thông tin nền kem có vạch vàng (.infoc). */
@Composable
fun InfoCard(text: String, icon: ImageVector = Ic.Cal, button: String? = null, onClick: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clip(R12).background(Tok.surface2).leftBar(Tok.gold).padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = Tok.gold)
        Text(text, Modifier.weight(1f), fontSize = 13.5.sp, lineHeight = 19.sp, color = Tok.ink)
        if (button != null) PBtn(button, onClick, kind = BK.TONAL, size = 2)
    }
}

/** Báo tốt nền xanh (.okc). */
@Composable
fun OkCard(text: String, icon: ImageVector = Ic.Check) {
    Row(
        Modifier.fillMaxWidth().clip(R14).background(Tok.okBg).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = Tok.ok)
        Text(text, Modifier.weight(1f), fontSize = 13.5.sp, lineHeight = 19.sp, color = Tok.ok)
    }
}

/** Công tắc màu mockup. */
@Composable
fun MSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    Switch(
        checked = checked, onCheckedChange = onChange, enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Tok.primary, checkedThumbColor = Tok.onPrimary, checkedBorderColor = Tok.primary,
            uncheckedTrackColor = Tok.swOff, uncheckedThumbColor = Color.White, uncheckedBorderColor = Tok.swOff,
        ),
    )
}

/**
 * Thẻ một chuông (.bell): giờ lớn, tên, dòng nhạc, công tắc.
 * [past] đã qua giờ (chữ nhạt), [next] chuông kế tiếp (nền kem, vạch vàng).
 * Giữ lâu: menu nhỏ sổ ra ngay chỗ thẻ; mục cuối (Xóa) màu đỏ.
 */
@Composable
fun BellRow(
    time: String,
    name: String,
    sub: String,
    enabled: Boolean,
    past: Boolean = false,
    next: Boolean = false,
    onClick: () -> Unit,
    onToggle: ((Boolean) -> Unit)?,
    menu: List<Pair<String, () -> Unit>> = emptyList(),
) {
    var open by remember { mutableStateOf(false) }
    Box {
        var m = Modifier.fillMaxWidth().clip(R14)
        m = if (next) m.background(Tok.surface2).leftBar(Tok.gold) else m.background(Tok.card).border(1.dp, Tok.line, R14)
        Row(
            m.clickableLong(onClick, if (menu.isEmpty()) null else ({ open = true }))
                .padding(start = if (next) 18.dp else 14.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val dim = past || !enabled
            Text(time, Modifier.widthIn(min = 62.dp), fontSize = 22.sp, fontWeight = FontWeight.Medium, color = if (dim) Tok.ink3 else Tok.title)
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, color = if (dim) Tok.ink3 else Tok.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "♪ $sub" + (if (!enabled) " · đang tắt" else if (past) " · đã qua giờ" else ""),
                    fontSize = 12.5.sp, color = Tok.ink2, maxLines = 2, modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (onToggle != null) MSwitch(enabled, onToggle)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Tok.bg, shape = R12) {
            menu.forEachIndexed { i, (label, act) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 15.sp, color = if (i == menu.lastIndex && menu.size > 1) Tok.danger else Tok.ink) },
                    onClick = { open = false; act() },
                )
            }
        }
    }
}

/** Nút tròn vàng thêm mới (.fab.round). */
@Composable
fun RoundFab(onClick: () -> Unit, desc: String, icon: ImageVector = Ic.Plus) {
    Box(
        Modifier.size(56.dp).shadow(6.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Tok.gold).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, Modifier.size(22.dp), tint = Tok.onPrimary) }
}

/** Nút vàng có chữ (.fab), vd. "Thêm lịch mới". */
@Composable
fun LabelFab(text: String, onClick: () -> Unit, icon: ImageVector = Ic.Plus) {
    Row(
        Modifier.shadow(6.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Tok.gold).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = Tok.onPrimary)
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Tok.onPrimary)
    }
}

/** Hai thẻ chuyển (.tabs), vạch vàng dưới thẻ đang chọn. */
@Composable
fun MTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val gold = Tok.gold
    Row(Modifier.fillMaxWidth().background(Tok.tab)) {
        labels.forEachIndexed { i, l ->
            val on = i == selected
            Box(
                Modifier.weight(1f).clickable { onSelect(i) }
                    .drawBehind { if (on) drawRect(gold, topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - 3.dp.toPx()), size = Size(size.width, 3.dp.toPx())) }
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(l, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = if (on) Tok.title else Tok.ink2) }
        }
    }
}

/** Thanh tiến độ vàng (.prog). */
@Composable
fun ProgBar(fraction: Float) {
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Tok.line)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(Tok.gold))
    }
}

/** Dấu tích tròn (.kti): xanh khi đạt, chấm than đỏ khi chưa. */
@Composable
fun Kti(ok: Boolean) {
    Box(Modifier.size(24.dp).clip(CircleShape).background(if (ok) Tok.okBg else Tok.dangerBg), contentAlignment = Alignment.Center) {
        if (ok) Icon(Ic.Check, null, Modifier.size(15.dp), tint = Tok.ok)
        else Text("!", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Tok.danger)
    }
}

/** Dòng phân cách nhỏ ở giữa (.lsep). */
@Composable
fun LSep(text: String) = Text(text, Modifier.fillMaxWidth(), fontSize = 12.sp, color = Tok.ink3, textAlign = TextAlign.Center)
