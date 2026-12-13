package vn.chuongthien.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Về thẳng màn Hôm nay (biểu tượng nhà ở góc trên). Null khi đang ở Hôm nay hoặc Thiết lập ban đầu:
 * khi đó thanh trên không có biểu tượng nhà.
 */
val LocalGoHome = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Màn đang sửa dở đăng ký ở đây để bấm nhà thì app hỏi "Chưa lưu thay đổi". */
class Unsaved {
    internal var dirty: () -> Boolean = { false }
    internal var save: ((done: () -> Unit) -> Unit)? = null
    fun isDirty() = save != null && dirty()
}

val LocalUnsaved = staticCompositionLocalOf { Unsaved() }

/**
 * Màn có thể sửa dở gọi hàm này. [dirty] cho biết đã đổi gì chưa lưu.
 * [save] lưu như bấm nút Lưu của màn, xong thì gọi done (lưu không được thì không gọi, màn ở lại để báo lỗi).
 */
@Composable
fun RegisterUnsaved(dirty: () -> Boolean, save: (done: () -> Unit) -> Unit) {
    val u = LocalUnsaved.current
    val d by rememberUpdatedState(dirty)
    val s by rememberUpdatedState(save)
    DisposableEffect(u) {
        u.dirty = { d() }
        u.save = { done -> s(done) }
        onDispose { u.dirty = { false }; u.save = null }
    }
}

/** Hộp hỏi khi bấm nhà lúc đang sửa dở: chọn nút nào cũng về Hôm nay. */
@Composable
fun UnsavedDialog(onCancel: () -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chưa lưu thay đổi") },
        text = { Text("Chọn Lưu hoặc Hủy, app về màn Hôm nay ngay.", color = Tok.ink2) },
        confirmButton = { Button(onClick = onSave) { Text("Lưu") } },
        dismissButton = { OutlinedButton(onClick = onCancel) { Text("Hủy") } },
    )
}

/** Thanh trên như mockup: nút trái, tiêu đề navy 22sp, biểu tượng nhà, rồi các nút khác. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(title: String, openDrawer: (() -> Unit)? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    val goHome = LocalGoHome.current
    TopAppBar(
        title = { Text(title, fontSize = 22.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            when {
                onBack != null -> IconButton(onClick = onBack) { Icon(Ic.Back, "Quay lại") }
                openDrawer != null -> IconButton(onClick = openDrawer) { Icon(Ic.Menu, "Mở menu") }
            }
        },
        actions = {
            if (goHome != null) IconButton(onClick = goHome) { Icon(Ic.Home, "Về Hôm nay") }
            actions()
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Tok.bg,
            scrolledContainerColor = Tok.bg,
            titleContentColor = Tok.title,
            navigationIconContentColor = Tok.accent,
            actionIconContentColor = Tok.accent,
        ),
    )
}

/** Ô chọn kiểu viên thuốc (Theo máy / Sáng / Tối). */
@Composable
fun Seg(options: List<String>, selected: Int, onSelect: (Int) -> Unit, small: Boolean = false, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Row(modifier.fillMaxWidth().clip(shape).border(1.dp, Tok.line2, shape)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Text(
                o,
                modifier = Modifier.weight(1f)
                    .background(if (on) Tok.primary else Tok.bg)
                    .clickable { onSelect(i) }
                    .padding(vertical = if (small) 7.dp else 9.dp, horizontal = 4.dp),
                textAlign = TextAlign.Center,
                fontSize = if (small) 13.sp else 14.sp,
                fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                color = if (on) Tok.onPrimary else Tok.ink,
                maxLines = 1,
            )
        }
    }
}

/** Thẻ đầu menu: khóa đang chạy hoặc Chế độ mặc định. */
@Composable
fun DrawerCard(top: String, main: String, sub: String, onStart: (() -> Unit)? = null) {
    Row(
        Modifier.padding(start = 4.dp, end = 4.dp, bottom = 10.dp).fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp)).background(Tok.surface2),
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(Tok.gold))
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(top, fontSize = 12.sp, color = Tok.ink2)
            Text(main, fontWeight = FontWeight.Bold, color = Tok.title)
            if (sub.isNotEmpty()) Text(sub, fontSize = 12.sp, color = Tok.ink2)
            if (onStart != null) PBtn("Bắt đầu khóa thiền", onStart, Modifier.padding(top = 8.dp), size = 1, icon = Ic.Play)
        }
    }
}

@Composable
fun DrawerItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp))
            .background(if (selected) Tok.chip else Tok.bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (selected) Tok.title else Tok.ink2)
        Text(
            label, fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) Tok.title else Tok.ink,
        )
    }
}
