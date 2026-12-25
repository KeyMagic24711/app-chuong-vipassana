package vn.chuongthien.app.ui

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Biểu tượng vẽ tay nét mảnh đồng bộ (1.8dp). Màu đặt bằng tint của Icon. */
object Ico {
    private fun make(name: String, d: String, filled: Boolean = false): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = addPathNodes(d),
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()

    val Menu by lazy { make("menu", "M4 7h16M4 12h16M4 17h16") }
    val Rotate by lazy { make("rotate", "M6 9h8a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-7a2 2 0 0 1 2 -2z M12 5h4a4 4 0 0 1 4 4v2 M17.5 9l2.5 2.5L22.5 9") }
    val Replay by lazy { make("replay", "M5 5v5h5 M5.5 10a7.5 7.5 0 1 1 -1 4") }
    val Skip by lazy { make("skip", "M6 6l9 6-9 6z M19 6v12") }
    val Back by lazy { make("back", "M15 5l-7 7 7 7") }
    val Prev by lazy { make("prev", "M15 5l-7 7 7 7") }
    val Next by lazy { make("next", "M9 5l7 7-7 7") }
    val Plus by lazy { make("plus", "M12 5v14M5 12h14") }
    val More by lazy { make("more", "M10.6,5.0a1.4,1.4 0 1,0 2.8,0a1.4,1.4 0 1,0 -2.8,0 M10.6,12.0a1.4,1.4 0 1,0 2.8,0a1.4,1.4 0 1,0 -2.8,0 M10.6,19.0a1.4,1.4 0 1,0 2.8,0a1.4,1.4 0 1,0 -2.8,0", true) }
    val Eye by lazy { make("eye", "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0") }
    val EyeOff by lazy { make("eyeoff", "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0 M4 4l16 16") }
    val Chev by lazy { make("chev", "M9 6l6 6-6 6") }
    val Down by lazy { make("down", "M6 9l6 6 6-6") }
    val Play by lazy { make("play", "M8 5l11 7-11 7z", true) }
    val Edit by lazy { make("edit", "M4 20h4L19 9l-4-4L4 16z") }
    val Trash by lazy { make("trash", "M5 7h14M10 11v6M14 11v6M7 7l1 13h8l1-13M9 7V4h6v3") }
    /** Chuông thiền nét mảnh có quai chuông. */
    val Bell by lazy { make("bell", "M12 3v2M6.8 11.5C6.8 8.3 9.1 6 12 6s5.2 2.3 5.2 5.5v3.2c0 .9.4 1.7 1.1 2.2l.7.6H5l.7-.6c.7-.5 1.1-1.3 1.1-2.2v-3.2Z M9.8 19.5a2.3 2.3 0 0 0 4.4 0") }
    val Pause by lazy { make("pause", "M9 5v14M15 5v14") }
    val Flag by lazy { make("flag", "M5 21V4M5 4h11l-2 4 2 4H5") }
    val Cal by lazy { make("cal", "M6,5h12a2,2 0 0,1 2,2v11a2,2 0 0,1 -2,2h-12a2,2 0 0,1 -2,-2v-11a2,2 0 0,1 2,-2z M4 10h16M9 3v4M15 3v4") }
    val ListI by lazy { make("list", "M5 7h14M5 12h10M5 17h14 M17.2,12a1.3,1.3 0 1,0 2.6,0a1.3,1.3 0 1,0 -2.6,0") }
    val Search by lazy { make("search", "M5,11a6,6 0 1,0 12,0a6,6 0 1,0 -12,0 M20 20l-4-4") }
    /** Sóng âm nhạc chuông. */
    val Music by lazy { make("music", "M9.2 17.9a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 1 1 5.2 0zM19 15.9a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 1 1 5.2 0zM9.2 17.9V6.6l9.8-2.1v11.4M9.2 10.4l9.8-2.1") }
    val Hist by lazy { make("hist", "M4 12a8 8 0 1 0 3-6.2 M4 4v4h4M12 8v4l3 2") }
    val Shield by lazy { make("shield", "M12 3l7 3v6c0 4-3 7-7 9-4-2-7-5-7-9V6z M9 12l2 2 4-4") }
    /** Ba thanh trượt điều chỉnh (Cài đặt). */
    val Sliders by lazy { make("sliders", "M4.5 7h15M4.5 12h15M4.5 17h15 M8,7a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0 M13.5,12a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0 M9.5,17a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0") }
    /** Khung mã QR (Ghép máy). */
    val Qr by lazy { make("qr", "M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h3v3h-3z M19 14h1v6h-6v-1") }
    /** Bánh răng như mockup (menu Cài đặt). */
    val Gear by lazy { make("gear", "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0") }
    val Spk by lazy { make("spk", "M4 9v6h4l5 4V5L8 9z M16 9a4 4 0 0 1 0 6") }
    val Warn by lazy { make("warn", "M12 4l9 16H3z M12 10v4M12 17v.5") }
    val Check by lazy { make("check", "M5 12l5 5 9-10") }
    val X by lazy { make("x", "M6 6l12 12M18 6L6 18") }
    /** Bản 1.3: đẩy lên cloud, lấy từ cloud về. */
    val Upload by lazy { make("upload", "M12 16V4M7 9l5-5 5 5M5 20h14") }
    val Download by lazy { make("download", "M12 4v12M7 11l5 5 5-5M5 20h14") }
    val Stop by lazy { make("stop", "M8.5,7h7a1.5,1.5 0 0,1 1.5,1.5v7a1.5,1.5 0 0,1 -1.5,1.5h-7a1.5,1.5 0 0,1 -1.5,-1.5v-7a1.5,1.5 0 0,1 1.5,-1.5z", true) }
    val Bt by lazy { make("bt", "M7 7l10 10-5 4V3l5 4L7 17") }
    val Hp by lazy { make("hp", "M4 15v-3a8 8 0 0 1 16 0v3 M4.5,14h1a1.5,1.5 0 0,1 1.5,1.5v3a1.5,1.5 0 0,1 -1.5,1.5h-1a1.5,1.5 0 0,1 -1.5,-1.5v-3a1.5,1.5 0 0,1 1.5,-1.5z M18.5,14h1a1.5,1.5 0 0,1 1.5,1.5v3a1.5,1.5 0 0,1 -1.5,1.5h-1a1.5,1.5 0 0,1 -1.5,-1.5v-3a1.5,1.5 0 0,1 1.5,-1.5z") }
    val Vol by lazy { make("vol", "M4 9v6h4l5 4V5L8 9z M16 8a6 6 0 0 1 0 8M18.5 5.5a9.5 9.5 0 0 1 0 13") }
    /** Loa nhỏ như mockup ở dòng "Ra loa…" của Hôm nay. */
    val Lock by lazy { make("lock", "M7,11h10a2,2 0 0,1 2,2v5a2,2 0 0,1 -2,2h-10a2,2 0 0,1 -2,-2v-5a2,2 0 0,1 2,-2z M8 11V8a4 4 0 0 1 8 0v3") }
    val TextSize by lazy { make("textsize", "M4 7V5h11v2M9.5 5v14M7 19h5M14 12v-1.5h7V12M17.5 10.5V19M16 19h3") }
    val Globe by lazy { make("globe", "M3.5,12a8.5,8.5 0 1,0 17,0a8.5,8.5 0 1,0 -17,0 M3.5 12h17M12 3.5c2.5 2.5 2.5 14.5 0 17M12 3.5c-2.5 2.5-2.5 14.5 0 17") }
    val Theme by lazy { make("theme", "M4,12a8,8 0 1,0 16,0a8,8 0 1,0 -16,0 M12 4a8 8 0 0 1 0 16z") }
    val Save by lazy { make("save", "M12 4v10M8 10l4 4 4-4 M5 16v3h14v-3") }
    val Key by lazy { make("key", "M4.5,14a3.5,3.5 0 1,0 7,0a3.5,3.5 0 1,0 -7,0 M10.5 11.5L19 3M16 6l2 2M14 8l2 2") }
    val Pin by lazy { make("pin", "M9 3h6l-1 6 3 3H7l3-3z M12 12v9") }
    val Info by lazy { make("info", "M3.5,12a8.5,8.5 0 1,0 17,0a8.5,8.5 0 1,0 -17,0 M12 11v6M12 7.5v.5") }
    val Star by lazy { make("star", "M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8L3.5 9.7l5.9-.9z") }
    val Copy by lazy { make("copy", "M8 8h11v11H8z M5 16V5h11") }
    val Users by lazy { make("users", "M6,8a3,3 0 1,0 6,0a3,3 0 1,0 -6,0 M3 19c0-3 2.7-5 6-5s6 2 6 5 M15 5.5a3 3 0 0 1 0 5.5M17 14c2.3.5 4 2.3 4 5") }
    val Home by lazy { make("home", "M4 11l8-7 8 7 M6 9.5V20h12V9.5 M10 20v-5h4v5") }
}
