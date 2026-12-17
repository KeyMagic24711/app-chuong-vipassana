package vn.chuongthien.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.contentDescription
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

/* Bộ thành phần giao diện dùng chung, theo mockup đã duyệt: thẻ bo tròn 14, nút viên thuốc, hộp thoại bo 24. */

/** Về nhanh màn Hôm nay; null khi đang ở Hôm nay (không hiện biểu tượng nhà). */
val LocalGoHome = compositionLocalOf<(() -> Unit)?> { null }

/** Thanh tiêu đề: nút menu hoặc quay lại, tiêu đề, biểu tượng nhà (trừ Hôm nay), các nút bên phải. */
@Composable
fun TopBar(title: String, openDrawer: (() -> Unit)? = null, onBack: (() -> Unit)? = null, help: String? = null, guide: Int? = null, actions: @Composable RowScope.() -> Unit = {}) {
    val home = LocalGoHome.current
    Row(
        Modifier.fillMaxWidth().background(pal.bg).statusBarsPadding().heightIn(min = 56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            onBack != null -> IconBtn(Ico.Back, tr("Quay lại", "Back"), onBack)
            openDrawer != null -> IconBtn(Ico.Menu, tr("Mở menu", "Open menu"), openDrawer)
            else -> Spacer(Modifier.width(12.dp))
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title, Modifier.weight(1f, fill = false).padding(start = 4.dp), fontSize = 21.sp, fontWeight = FontWeight.Medium,
                color = pal.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (help != null) HelpButton(title, help, guide)
        }
        if (home != null) IconBtn(Ico.Home, tr("Về màn hình \"Hôm nay\"", "Back to the \"Today\" screen"), home)
        actions()
    }
}

@Composable
fun IconBtn(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = pal.accent, size: Dp = 22.dp) {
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
    val shape = RoundedCornerShape(14.dp)
    var m = modifier.fillMaxWidth().clip(shape)
        .background(if (highlight) pal.surface2 else pal.card)
        .border(BorderStroke(1.dp, if (highlight) pal.gold.copy(alpha = 0.55f) else pal.line), shape)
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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.dangerBg)
            .border(1.dp, pal.dangerLine, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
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
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.surface2)
            .border(1.dp, pal.gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = pal.gold, modifier = Modifier.size(20.dp))
        Text(text, Modifier.weight(1f).padding(horizontal = 10.dp), color = pal.ink, fontSize = 14.sp)
        if (button != null) SmallPill(button, onClick, bg = pal.chip, fg = pal.accent)
    }
}

@Composable
fun SmallPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, bg: Color = pal.primary, fg: Color = pal.onPrimary) {
    Box(
        modifier.clip(CircleShape).background(bg).clickable(onClick = onClick).heightIn(min = 36.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = fg, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
}

/** Nhãn nhỏ: Khóa thiền, Chế độ mặc định ([dark]), Chưa bật / Bị lỡ ([bad]), Đã kêu ([good]). */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier, dark: Boolean = false, bad: Boolean = false, good: Boolean = false) {
    val bg = when { bad -> pal.dangerBg; good -> pal.okBg; dark -> pal.primary; else -> pal.chip }
    val fg = when { bad -> pal.danger; good -> pal.ok; dark -> pal.onPrimary; else -> pal.ink2 }
    Text(
        text, modifier.clip(CircleShape).background(bg).padding(horizontal = 9.dp, vertical = 3.dp),
        color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

/** Đề mục vàng đồng. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, right: String? = null, help: String? = null, guide: Int? = null) {
    Row(modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, if (help == null) Modifier.weight(1f) else Modifier.weight(1f, fill = false), color = pal.gold, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        if (help != null) { HelpButton(text, help, guide); Spacer(Modifier.weight(0.001f)) }
        if (right != null) Text(right, color = pal.ink3, fontSize = 13.sp)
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

/** Nút chính hình viên thuốc màu navy (tối: vàng đồng). */
@Composable
fun PrimaryButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false, fill: Boolean = true,
    /** Nút be chữ navy (nút phụ trong thẻ, như mockup Thử chuông sau 2 phút). */
    soft: Boolean = false,
) {
    Button(
        onClick = onClick, enabled = enabled, modifier = (if (fill) modifier.fillMaxWidth() else modifier).heightIn(min = 48.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = when { danger -> pal.danger; soft -> pal.chip; else -> pal.primary },
            contentColor = when { danger -> Color.White; soft -> pal.accent; else -> pal.onPrimary },
            disabledContainerColor = pal.line2, disabledContentColor = pal.ink3,
        ),
    ) { Text(text, fontWeight = FontWeight.Medium, fontSize = 15.sp) }
}

/** Nút phụ viền navy, hoặc viền đỏ ([danger]). */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false, enabled: Boolean = true, icon: ImageVector? = null) {
    val c = if (danger) pal.danger else pal.accent
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 44.dp), shape = CircleShape,
        border = BorderStroke(1.2.dp, if (enabled) c else pal.line2),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = c),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = c); Spacer(Modifier.width(6.dp)) }
        Text(text, fontWeight = FontWeight.Medium)
    }
}

/** Nút nổi vàng đồng ở góc dưới phải; [label] rỗng là nút tròn chỉ có dấu +. */
@Composable
fun GoldFab(label: String, onClick: () -> Unit, contentDescription: String = label) {
    val fg = if (pal.dark) pal.bg else Color.White
    if (label.isEmpty()) {
        FloatingActionButton(onClick = onClick, containerColor = pal.gold, contentColor = fg, shape = RoundedCornerShape(16.dp)) {
            Icon(Ico.Plus, contentDescription, tint = fg)
        }
    } else {
        // Tự dựng thay ExtendedFloatingActionButton: bản Material để chữ ngoài cây trợ năng, TalkBack và test không đọc được nhãn.
        FloatingActionButton(onClick = onClick, containerColor = pal.gold, contentColor = fg, shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.padding(start = 16.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ico.Plus, null, tint = fg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(label, fontWeight = FontWeight.Medium)
            }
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
        containerColor = pal.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                if (kicker != null) Text(kicker, color = pal.danger, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Text(title, color = pal.title, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            }
        },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content) },
        confirmButton = {
            if (confirm != null) PrimaryButton(confirm, onConfirm, enabled = confirmEnabled, danger = danger, fill = false)
        },
        dismissButton = {
            if (dismiss != null) TextButton(onClick = onDismissButton) { Text(dismiss, color = pal.accent, fontWeight = FontWeight.Medium) }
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
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(if (danger) pal.dangerBg else pal.chip), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (danger) pal.danger else pal.accent, modifier = Modifier.size(19.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (help == null) Text(title, color = pal.ink, fontSize = 15.5.sp)
            else Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), color = pal.ink, fontSize = 15.5.sp)
                HelpButton(title, help, guide)
            }
            if (sub != null) {
                // Ý 6 (mockup I): tên loa dài tự chạy chữ để đọc được hết, không cắt "…".
                if (marquee) MarqueeText(sub, color = pal.ink2, size = 12.0) else Muted(sub, size = 12)
            }
        }
        if (dot) Box(Modifier.padding(end = 6.dp).size(8.dp).clip(CircleShape).background(pal.danger))
        if (value.isNotEmpty()) {
            if (marquee) MarqueeText(value, color = pal.ink3, size = 13.5, modifier = Modifier.widthIn(max = 150.dp))
            else Text(value, color = pal.ink3, fontSize = 13.5.sp, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp), overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) trailing() else if (onClick != null) Icon(Ico.Chev, null, tint = pal.ink3, modifier = Modifier.padding(start = 4.dp).size(18.dp))
    }
}

/** Nhóm các dòng trong khung bo tròn, nền trắng (hoặc [bg]). */
@Composable
fun SettingGroup(title: String?, bg: Color = pal.surface, content: @Composable ColumnScope.() -> Unit) {
    if (title != null) SectionLabel(title, Modifier.padding(start = 4.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).border(1.dp, pal.line, RoundedCornerShape(16.dp)),
        content = content,
    )
}

/** Hàng nút chọn một (Tiếng Việt | English, Theo máy | Sáng | Tối). */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(CircleShape).border(1.dp, pal.line2, CircleShape)) {
        options.forEachIndexed { i, o ->
            Box(
                Modifier.weight(1f).background(if (i == selected) pal.primary else Color.Transparent).clickable { onSelect(i) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(o, color = if (i == selected) pal.onPrimary else pal.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
        }
    }
}

/** Công tắc theo màu app. */
@Composable
fun AppSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    Switch(
        checked = checked, onCheckedChange = onChange, enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = pal.primary, checkedThumbColor = pal.onPrimary,
            uncheckedTrackColor = pal.swOff, uncheckedThumbColor = Color.White, uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** Ô chọn kiểu thẻ có nút tròn (Tạm tắt chuông, Chọn khóa thiền). */
@Composable
fun RadioCard(selected: Boolean, title: String, sub: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selected) pal.surface2 else pal.surface)
            .border(1.dp, if (selected) pal.gold.copy(alpha = 0.6f) else pal.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = pal.primary))
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, color = pal.ink, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            if (!sub.isNullOrEmpty()) Muted(sub, size = 13)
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

