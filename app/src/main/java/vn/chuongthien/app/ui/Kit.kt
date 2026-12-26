package vn.chuongthien.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.chuongthien.app.tr
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView

/* Bộ thành phần giao diện dùng chung (bản 1.6, Mẫu 12.3): khối bo 22, nút viên thuốc, bảng kéo lên bo 30. */

/** Về nhanh màn Hôm nay; null khi đang ở Hôm nay (không hiện biểu tượng nhà). */
val LocalGoHome = compositionLocalOf<(() -> Unit)?> { null }

/** Thanh tiêu đề: nút menu hoặc quay lại, tiêu đề, biểu tượng nhà (trừ Hôm nay), các nút bên phải. */
@Composable
fun TopBar(title: String, openDrawer: (() -> Unit)? = null, onBack: (() -> Unit)? = null, help: String? = null, guide: Int? = null, titleMod: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val home = LocalGoHome.current
    Row(
        Modifier.fillMaxWidth().background(pal.page).statusBarsPadding().heightIn(min = 56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            onBack != null -> IconBtn(Ico.Back, tr("Quay lại", "Back"), onBack)
            openDrawer != null -> IconBtn(Ico.Menu, tr("Mở menu", "Open menu"), openDrawer)
            else -> Spacer(Modifier.width(12.dp))
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            // Tiêu đề dài thì thu nhỏ dần cho vừa một dòng, vẫn dài quá mới xuống dòng; không cắt bằng "…".
            var fit by remember(title) { mutableIntStateOf(21) }
            Text(
                title, titleMod.weight(1f, fill = false).padding(start = 4.dp), fontSize = fit.sp, fontWeight = FontWeight.ExtraBold,
                color = pal.title, maxLines = if (fit > 15) 1 else 2, overflow = TextOverflow.Clip, onTextLayout = { if (it.hasVisualOverflow && fit > 15) fit-- },
            )
            if (help != null) HelpButton(title, help, guide)
        }
        if (home != null) IconBtn(Ico.Home, tr("Về màn hình \"Hôm nay\"", "Back to the \"Today\" screen"), home)
        actions()
    }
}

@Composable
fun IconBtn(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = pal.ink, size: Dp = 22.dp) {
    IconButton(onClick = onClick) { Icon(icon, label, tint = tint, modifier = Modifier.size(size)) }
}

/** Thẻ bo tròn nền be; [highlight] là thẻ nổi bật (chuông kế tiếp) có viền vàng bên trái. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    var m = modifier.fillMaxWidth().clip(shape)
        .background(if (highlight) pal.surface2 else pal.card)
        .border(BorderStroke(1.dp, if (highlight) pal.gold.copy(alpha = 0.55f) else pal.edge), shape)
    if (onClick != null || onLongClick != null) m = m.combinedClickable(onClick = onClick ?: {}, onLongClick = onLongClick)
    Row(m.height(IntrinsicSize.Min)) {
        if (highlight) Box(Modifier.width(4.dp).fillMaxHeight().background(pal.gold))
        Column(Modifier.weight(1f), content = content)
    }
}

/** Cảnh báo: nền hồng nhạt, chữ đỏ đậm, luôn có nút sửa. */
@Composable
fun WarnCard(text: String, button: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.dangerBg)
            .border(1.dp, pal.dangerLine, RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Ico.Warn, null, tint = pal.dangerInk, modifier = Modifier.size(20.dp))
        Text(text, Modifier.weight(1f).padding(horizontal = 10.dp), color = pal.dangerInk, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        SmallPill(button, onClick, bg = pal.danger, fg = if (pal.dark) pal.bg else Color.White)
    }
}

/** Thông tin: nền be, biểu tượng vàng, có thể kèm nút. */
@Composable
fun InfoCard(text: String, icon: ImageVector = Ico.Cal, button: String? = null, onClick: () -> Unit = {}) {
    // Mục U (1.6b): nút dài thì nằm dưới chữ, để chữ không bị ép thành cột hẹp.
    if (button != null && button.length > 12) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface2)
                .border(1.dp, pal.gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = pal.gold, modifier = Modifier.size(20.dp))
                Text(text, Modifier.weight(1f).padding(horizontal = 10.dp), color = pal.ink, fontSize = 14.sp)
            }
            SmallPill(button, onClick, Modifier.fillMaxWidth().heightIn(min = 44.dp), bg = pal.chip, fg = pal.onChip)
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface2)
            .border(1.dp, pal.gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = pal.gold, modifier = Modifier.size(20.dp))
        Text(text, Modifier.weight(1f).padding(horizontal = 10.dp), color = pal.ink, fontSize = 14.sp)
        if (button != null) SmallPill(button, onClick, bg = pal.chip, fg = pal.onChip)
    }
}

@Composable
fun SmallPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, bg: Color = pal.primary, fg: Color = pal.onPrimary) {
    Box(
        modifier.clip(CircleShape).background(bg).clickable(onClick = onClick).heightIn(min = 36.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = fg, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

/** Nhãn nhỏ: Khóa thiền, Chế độ mặc định ([dark]), Chưa bật / Bị lỡ ([bad]), Đã kêu ([good]). */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier, dark: Boolean = false, bad: Boolean = false, good: Boolean = false) {
    val bg = when { bad -> pal.dangerBg; good -> pal.okBg; dark -> pal.primary; else -> pal.chip }
    val fg = when { bad -> pal.danger; good -> pal.ok; dark -> pal.onPrimary; else -> pal.onChip }
    Text(
        text, modifier.clip(RoundedCornerShape(9.dp)).background(bg).padding(horizontal = 9.dp, vertical = 3.dp),
        color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

/** Đề mục: vàng đồng (Cổ điển), xám (Hiện đại). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, right: String? = null, help: String? = null, guide: Int? = null) {
    Row(modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, if (help == null) Modifier.weight(1f) else Modifier.weight(1f, fill = false), color = if (pal.modern) pal.ink2 else pal.gold, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        if (help != null) { HelpButton(text, help, guide); Spacer(Modifier.weight(0.001f)) }
        if (right != null) Text(right, color = pal.ink2, fontSize = 13.sp)
    }
}

/** Nút "?" nhỏ cạnh tiêu đề: chạm để xem lời giải thích trong hộp thoại, thay cho đoạn chữ dài luôn hiện. */
@Composable
fun HelpButton(title: String, help: String, guide: Int? = null) {
    var open by remember { mutableStateOf(false) }
    val openGuide = LocalOpenGuide.current
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable { open = true }.semantics { contentDescription = tr("Giải thích", "Help") },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(20.dp).border(1.5.dp, pal.ink3, CircleShape), contentAlignment = Alignment.Center) {
            Text("?", color = pal.ink2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false }, containerColor = pal.card,
        title = { Text(title, fontSize = 18.sp) },
        text = { HelpText(help) },
        confirmButton = {
            // Mockup M4: link Xem hướng dẫn đầy đủ bên trái mở đúng mục (vẫn mở được khi đã ẩn mục ở menu, Q13).
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (guide != null && openGuide != null) TextButton(onClick = { open = false; openGuide(guide) }) {
                    Text(tr("Xem hướng dẫn đầy đủ ›", "Read the full guide ›"), color = pal.accent)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { open = false }) { Text(tr("Đã hiểu", "OK")) }
            }
        },
    )
}

/** Mở trang hướng dẫn ở mục số [Int] (MainActivity cung cấp; Quản trị thay bằng Hướng dẫn quản trị; null thì hộp ? không có link). */
val LocalOpenGuide = staticCompositionLocalOf<((Int) -> Unit)?> { null }

/**
 * Lời trong hộp "?" (bản 1.2, việc 10): dòng trống tách đoạn; dòng bắt đầu bằng "- " là gạch đầu dòng,
 * thụt lề treo (dòng sau thẳng hàng với chữ, không thẳng với dấu chấm).
 */
@Composable
fun HelpText(help: String) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        help.trim().split("\n").filter { it.isNotBlank() }.forEach { line ->
            if (line.startsWith("- ")) Row {
                Text("•", Modifier.width(16.dp), color = pal.ink, fontSize = 15.sp, lineHeight = 21.sp)
                Text(line.removePrefix("- "), color = pal.ink, fontSize = 15.sp, lineHeight = 21.sp)
            } else Text(line, color = pal.ink, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, size: Int = 14, color: Color = pal.ink2) =
    Text(text, modifier, color = color, fontSize = size.sp, lineHeight = (size + 5).sp)

/** Nút chính hình viên thuốc. [soft]: nút phụ nền nhạt; [danger]: nền đỏ nhạt, chữ đỏ. */
@Composable
fun PrimaryButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false, fill: Boolean = true,
    soft: Boolean = false, icon: ImageVector? = null,
) {
    val fg = when { !enabled -> pal.ink3; danger -> pal.danger; soft -> pal.ink; pal.soft -> pal.onFab; else -> pal.onPrimary }
    Button(
        onClick = onClick, enabled = enabled, modifier = (if (fill) modifier.fillMaxWidth() else modifier).heightIn(min = 48.dp), shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = when { danger -> pal.dangerBg; soft -> pal.surface2; pal.soft -> pal.fab; else -> pal.primary }, contentColor = fg,
            disabledContainerColor = pal.surface2, disabledContentColor = pal.ink3,
        ),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = fg); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** Nút phụ nền nhạt, hoặc đỏ nhạt ([danger]). */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false, enabled: Boolean = true, icon: ImageVector? = null) =
    PrimaryButton(text, onClick, modifier, enabled = enabled, danger = danger, soft = true, icon = icon)

/** Nút tròn + nổi ở góc dưới phải; [label] khác rỗng thì có chữ bên cạnh dấu +. */
@Composable
fun GoldFab(label: String, onClick: () -> Unit, contentDescription: String = label) {
    val fg = pal.onFab
    if (label.isEmpty()) {
        Box(
            Modifier.size(62.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(pal.fab).clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(Ico.Plus, contentDescription, tint = fg, modifier = Modifier.size(26.dp)) }
    } else {
        Row(
            Modifier.heightIn(min = 56.dp).clip(CircleShape).background(pal.fab).clickable(role = Role.Button, onClick = onClick).padding(start = 18.dp, end = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ico.Plus, null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, color = fg, fontWeight = FontWeight.Bold)
        }
    }
}

/** Hộp thoại bo tròn 24: bên trái Hủy/Quay lại, bên phải việc chính. */
@Composable
fun AppDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: String? = null,
    onConfirm: () -> Unit = {},
    dismiss: String? = tr("Hủy", "Cancel"),
    kicker: String? = null,
    danger: Boolean = false,
    confirmEnabled: Boolean = true,
    onDismissButton: () -> Unit = onDismiss,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (pal.dark) pal.surface else pal.bg,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                if (kicker != null) Text(kicker, color = pal.danger, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Text(title, color = pal.title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content) },
        confirmButton = {
            if (confirm != null) PrimaryButton(confirm, onConfirm, enabled = confirmEnabled, danger = danger, fill = false)
        },
        dismissButton = {
            if (dismiss != null) TextButton(onClick = onDismissButton) { Text(dismiss, color = pal.accent, fontWeight = FontWeight.Bold) }
        },
    )
}

/** Dòng kiểu cài đặt Android: biểu tượng trên ô be, tiêu đề, giá trị nhạt bên phải, mũi tên. */
@Composable
fun SettingRow(
    icon: ImageVector, title: String, value: String = "", onClick: (() -> Unit)? = null, sub: String? = null,
    danger: Boolean = false, dot: Boolean = false, help: String? = null, trailing: (@Composable () -> Unit)? = null,
    guide: Int? = null,
    marquee: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (danger) pal.danger else pal.primary, modifier = Modifier.size(21.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (help == null) Text(title, color = if (danger) pal.danger else pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            else Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                HelpButton(title, help, guide)
            }
            if (sub != null) {
                // Ý 6 (mockup I): tên loa dài tự chạy chữ để đọc được hết, không cắt "…".
                if (marquee) MarqueeText(sub, color = pal.ink2, size = 12.0) else Muted(sub, size = 12)
            }
        }
        if (dot) Box(Modifier.padding(end = 6.dp).size(8.dp).clip(CircleShape).background(pal.danger))
        if (value.isNotEmpty()) {
            if (marquee) MarqueeText(value, color = pal.ink2, size = 13.0, modifier = Modifier.widthIn(max = 150.dp))
            else Text(value, color = pal.ink2, fontSize = 13.sp, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp), overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) trailing() else if (onClick != null) Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.padding(start = 4.dp).size(18.dp))
    }
}

/** Nhóm các dòng trong khung bo tròn, nền trắng (hoặc [bg]). */
@Composable
fun SettingGroup(title: String?, bg: Color = pal.surface, content: @Composable ColumnScope.() -> Unit) {
    if (title != null) SectionLabel(title, Modifier.padding(start = 4.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(bg).border(1.dp, pal.edge, RoundedCornerShape(22.dp)),
        content = content,
    )
}

/** Hàng nút chọn một (Tiếng Việt | English, Sáng | Tối | Theo máy). Chữ dài thì xuống dòng, không cắt. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(20.dp)).background(pal.surface2).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 42.dp).clip(RoundedCornerShape(17.dp)).background(if (on) pal.segOn else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab) { onSelect(i) }.padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(o, color = if (on) pal.ink else pal.ink2, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

/** Công tắc theo màu app; [onNext]: nằm trên hàng chuông kế tiếp (nền đậm). */
@Composable
fun AppSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, enabled: Boolean = true, onNext: Boolean = false) {
    Switch(
        checked = checked, onCheckedChange = onChange, enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = if (pal.soft) pal.tog else if (onNext) pal.onNext else pal.primary, checkedThumbColor = if (onNext && !pal.soft) pal.next else pal.onPrimary,
            uncheckedTrackColor = pal.swOff, uncheckedThumbColor = Color.White, uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** Ô chọn một có nút tròn (Tạm tắt chuông, Đánh chuông ngay, Tạo mẫu khóa). */
@Composable
fun RadioCard(selected: Boolean, title: String, sub: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(pal.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) pal.primary else pal.edge, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp).border(if (selected) 6.dp else 2.dp, if (selected) pal.primary else pal.ink3, CircleShape))
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            if (!sub.isNullOrEmpty()) Muted(sub, size = 12)
        }
    }
}

/* ---------- Mẩu mới của bản 1.6 ---------- */

/**
 * Bảng kéo lên từ dưới (Mẫu 12.3). [title] ở đầu, [content] cuộn được, [footer] (nút chính) luôn nằm dưới cùng.
 * Chạm ra ngoài hay bấm Quay lại là đóng ([onDismiss]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(title: String?, onDismiss: () -> Unit, footer: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = state, containerColor = pal.bg, contentColor = pal.ink,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = { Box(Modifier.padding(vertical = 10.dp).size(38.dp, 4.dp).clip(CircleShape).background(pal.swOff)) },
    ) { SheetBody(title, footer, content) }
}

/** Nội dung của [AppSheet] (tách riêng để test và chụp ảnh không cần cửa sổ bảng). */
@Composable
fun SheetBody(title: String?, footer: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().imePadding()) {
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (title != null) Text(title, Modifier.padding(horizontal = 4.dp), color = pal.title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold)
            content()
        }
        if (footer != null) Column(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = footer,
        ) else Spacer(Modifier.height(18.dp))
    }
}

/** ‹ giá trị ›: đổi một nấc mỗi lần bấm. */
@Composable
fun Stepper(text: String, onStep: (Int) -> Unit, prevLabel: String, nextLabel: String, sub: String? = null, prev: String? = null, next: String? = null) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(pal.surface).border(1.dp, pal.edge, shape).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepKey(prev, Ico.Prev, prevLabel, 60.dp) { onStep(-1) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = pal.title, fontSize = if (sub == null) 23.sp else 19.sp, fontWeight = FontWeight.ExtraBold)
            if (sub != null) Muted(sub, size = 12)
        }
        StepKey(next, Ico.Next, nextLabel, 60.dp) { onStep(1) }
    }
}

/** Phím vuông bo góc trong [Stepper] và ô giờ: có chữ ([text]) hoặc biểu tượng. */
@Composable
fun StepKey(text: String?, icon: ImageVector, label: String, width: Dp, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(width, 56.dp).clip(RoundedCornerShape(19.dp)).background(pal.surface2)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (text != null) Text(text, color = if (enabled) pal.ink else pal.ink3, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        else Icon(icon, null, tint = if (enabled) pal.ink else pal.ink3, modifier = Modifier.size(20.dp))
    }
}

/**
 * Nút phải giữ [holdMs] mới làm (đánh chuông ngay, thoát Màn trực): vệt màu chạy dần trong lúc giữ, buông sớm thì thôi.
 * Người dùng TalkBack bấm đúp là làm luôn (hành động "bấm" của trợ năng).
 */
@Composable
fun HoldButton(text: String, onDone: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, holdMs: Int = 1000, bg: Color = pal.primary, fg: Color = pal.onPrimary) {
    val run by rememberUpdatedState(onDone)
    val scope = rememberCoroutineScope()
    val fill = remember { androidx.compose.animation.core.Animatable(0f) }
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(CircleShape).background(bg)
            .drawBehind { drawRect(Color.Black.copy(alpha = 0.22f), size = androidx.compose.ui.geometry.Size(size.width * fill.value, size.height)) }
            .pointerInput(holdMs) {
                detectTapGestures(onPress = {
                    val job = scope.launch(UiMain) {
                        fill.snapTo(0f)
                        fill.animateTo(1f, androidx.compose.animation.core.tween(holdMs, easing = androidx.compose.animation.core.LinearEasing))
                        run()
                        fill.snapTo(0f)
                    }
                    tryAwaitRelease()
                    if (fill.value < 1f) { job.cancel(); scope.launch(UiMain) { fill.snapTo(0f) } }
                })
            }
            .semantics(mergeDescendants = true) { role = Role.Button; onClick(text) { run(); true } },
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** Dòng báo đỏ trong bảng (trùng giờ, qua 0 giờ). */
@Composable
fun ErrorText(text: String) = Text(text, Modifier.padding(horizontal = 6.dp), color = pal.danger, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)

/** Vạch 24 giờ: mỗi vạch là một giờ có chuông trong ngày ([minutes]: phút trong ngày). */
@Composable
fun DayStrip(minutes: List<Int>, modifier: Modifier = Modifier) {
    val bg = pal.surface2
    val fg = pal.primary
    Column(modifier.fillMaxWidth()) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val r = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
            drawRoundRect(bg, cornerRadius = r)
            val w = 4.dp.toPx()
            minutes.forEach { m ->
                val x = size.width * (0.02f + m / 1440f * 0.96f) - w / 2
                drawRoundRect(fg, topLeft = androidx.compose.ui.geometry.Offset(x, 3.dp.toPx()), size = androidx.compose.ui.geometry.Size(w, 10.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            (if (vn.chuongthien.app.Hours.h12) listOf("12 AM", "6 AM", "12 PM", "6 PM", "12 AM") else listOf("0:00", "6:00", "12:00", "18:00", "24:00")).forEach { Text(it, color = pal.ink3, fontSize = 11.sp) }
        }
    }
}

/**
 * Chữ một dòng tự chạy ngang khi dài hơn chỗ (tên loa Bluetooth, ý 6 anh góp 16/12, mockup I):
 * mở màn khoảng 1 giây thì chạy sang trái cho thấy hết rồi lặp lại; chữ ngắn vừa chỗ thì đứng yên. Không cắt "…".
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MarqueeText(text: String, color: Color, size: Double, modifier: Modifier = Modifier) {
    Text(
        text, modifier.testTag("marquee").basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1000),
        color = color, fontSize = size.sp, maxLines = 1, softWrap = false,
    )
}

/**
 * Ô chữ một dòng (Tên hiển thị của nhạc chuông, ý 5 anh góp 16/12, mockup H): chạm lần đầu thì bôi đen cả chữ,
 * gõ là thay luôn. Không có nút xóa.
 *
 * Anh báo khi soát thu7 (video 16/12): ô gõ chữ của Compose chỉ tự cuộn khi gõ, kéo con trỏ thì không cuộn quá mép ô,
 * nên tên dài không kéo tới được chữ cuối. Ô này dùng ô gõ chữ có sẵn của Android (EditText) như các app khác:
 * kéo con trỏ ra sát mép thì ô tự cuộn tới cuối tên. Khung viền và chữ nhãn vẽ giống ô OutlinedTextField cũ.
 */
@Composable
fun SelectAllField(text: String, onText: (String) -> Unit, label: String, modifier: Modifier = Modifier, tag: String = "name-field") {
    var focused by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(onText)
    val ink = pal.ink.toArgb()
    val accent = MaterialTheme.colorScheme.primary
    val px = with(LocalDensity.current) { 16.sp.toPx() }
    val viewTag = tag
    val initial = text
    Box(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .border(if (focused) 2.dp else 1.dp, if (focused) accent else MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            AndroidView(
                factory = { c ->
                    EditText(c).apply {
                        // Thẻ để test tìm ô (ô gõ chữ của Android không nằm trong cây ngữ nghĩa của Compose).
                        this.tag = viewTag
                        setSingleLine(true)
                        setSelectAllOnFocus(true)
                        background = null
                        setPadding(0, 0, 0, 0)
                        imeOptions = EditorInfo.IME_ACTION_DONE
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                        setText(initial)
                        addTextChangedListener(object : TextWatcher {
                            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                            override fun afterTextChanged(s: Editable?) { latest(s?.toString().orEmpty()) }
                        })
                        setOnFocusChangeListener { _, f -> focused = f }
                    }
                },
                update = { v ->
                    if (v.text.toString() != text) { v.setText(text); v.setSelection(text.length) }
                    v.setTextColor(ink)
                    v.setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
                    v.contentDescription = label
                },
                modifier = Modifier.fillMaxWidth().testTag(tag),
            )
        }
        Text(
            label, Modifier.offset(x = 12.dp, y = (-8).dp).background(pal.surface).padding(horizontal = 4.dp),
            color = if (focused) accent else pal.ink2, fontSize = 12.sp,
        )
    }
}

