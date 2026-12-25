package vn.chuongthien.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.chuongthien.app.tr

/** Nút + tròn cạnh thanh dưới: màn đang mở đăng ký việc của nút (Thêm chuông, Xếp khóa thiền…); null thì không có nút. */
class AddSlot {
    data class Action(val label: String, val run: () -> Unit)
    var action by mutableStateOf<Action?>(null)
}

val LocalAddSlot = staticCompositionLocalOf<AddSlot?> { null }

/**
 * Nút thêm của một màn. Trong app: đưa việc lên nút + của thanh dưới. Màn đứng riêng (không có thanh dưới): vẽ nút nổi tại chỗ.
 */
@Composable
fun AddFab(label: String, onClick: () -> Unit) {
    val slot = LocalAddSlot.current
    if (slot == null) { GoldFab("", onClick, label); return }
    val run by rememberUpdatedState(onClick)
    DisposableEffect(slot, label) {
        val mine = AddSlot.Action(label) { run() }
        slot.action = mine
        onDispose { if (slot.action === mine) slot.action = null }
    }
}

/**
 * Bell Remote dùng lại các màn sửa của app chuông: thanh dưới có thêm mục "Điều khiển", và một dòng ngay trên thanh dưới
 * ("3 chỗ chưa gửi · Gửi sang máy"). App chuông không đặt nên không có gì.
 */
class RemoteNav(val onControl: () -> Unit, val barShown: () -> Boolean, val bar: @Composable () -> Unit)
val LocalRemoteNav = staticCompositionLocalOf<RemoteNav?> { null }

data class NavItem(val icon: ImageVector, val label: String, val tag: String, val on: Boolean, val onClick: () -> Unit)

/** Thanh dưới (Mẫu 12.3): viên thuốc các mục và nút + tròn. Dùng cho cả hai app. */
@Composable
fun BottomNav(items: List<NavItem>, add: AddSlot.Action?) {
    Row(
        Modifier.fillMaxWidth().background(pal.bg).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).height(62.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(pal.nav).border(1.dp, pal.line, CircleShape).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items.forEach { n ->
                Column(
                    Modifier.weight(1f).fillMaxHeight().testTag(n.tag).clip(CircleShape).background(if (n.on) pal.chip else Color.Transparent)
                        .clickable(role = Role.Tab, onClick = n.onClick),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(n.icon, null, tint = if (n.on) pal.onChip else pal.ink2, modifier = Modifier.size(21.dp))
                    Text(n.label, color = if (n.on) pal.onChip else pal.ink2, fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = if (n.on) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
        if (add != null) Box(
            Modifier.size(62.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(pal.fab).testTag("nav-add")
                .clickable(role = Role.Button, onClick = add.run).semantics { contentDescription = add.label },
            contentAlignment = Alignment.Center,
        ) { Icon(Ico.Plus, null, tint = pal.onFab, modifier = Modifier.size(26.dp)) }
    }
}

/**
 * Bảng trượt từ dưới lên, vẽ ngay trong màn (không phải cửa sổ riêng) để màn bên dưới vẫn còn đó: Sửa chuông, Xếp khóa thiền,
 * Bắt đầu khóa thiền, Tạo mẫu khóa. Chạm ra ngoài, bấm ✕ hay Quay lại đều gọi [onClose] (màn nào đang sửa dở thì tự hỏi).
 */
@Composable
fun SheetPage(title: String, onClose: () -> Unit, footer: (@Composable ColumnScope.() -> Unit)? = null, back: Boolean = false, tools: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).statusBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.fillMaxSize().pointerInput(onClose) { detectTapGestures { onClose() } })
        Column(
            Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.96f).clip(shape).background(pal.bg)
                // Chỉ nuốt chạm lọt xuống nền; không dùng clickable vì nó gộp cả bảng thành một mục với trình đọc màn hình.
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding().imePadding(),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = if (back) 6.dp else 18.dp, end = 8.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (back) IconBtn(Ico.Back, tr("Quay lại", "Back"), onClose, tint = pal.title)
                Text(title, Modifier.weight(1f), color = pal.title, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold)
                tools()
                if (!back) IconBtn(Ico.X, tr("Quay lại", "Back"), onClose, tint = pal.ink2)
            }
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
            )
            if (footer != null) Column(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), content = footer,
            )
        }
    }
}
