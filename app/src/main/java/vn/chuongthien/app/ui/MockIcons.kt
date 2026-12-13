package vn.chuongthien.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Biểu tượng nét mảnh vẽ đúng như bộ mockup (24x24, nét 2.2). Tô màu bằng tint của Icon. */
object Ic {
    private fun icon(name: String, filled: Boolean, vararg d: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            d.forEach {
                addPath(
                    addPathNodes(it),
                    fill = if (filled) SolidColor(Color.Black) else null,
                    stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Menu: ImageVector by lazy { icon("menu", false, "M4 7h16M4 12h16M4 17h16") }
    val Back: ImageVector by lazy { icon("back", false, "M15 5l-7 7 7 7") }
    val Prev: ImageVector by lazy { icon("prev", false, "M15 5l-7 7 7 7") }
    val Next: ImageVector by lazy { icon("next", false, "M9 5l7 7-7 7") }
    val Plus: ImageVector by lazy { icon("plus", false, "M12 5v14M5 12h14") }
    val More: ImageVector by lazy { icon("more", false, "M10.6,5a1.4,1.4 0 1,0 2.8,0a1.4,1.4 0 1,0 -2.8,0", "M10.6,12a1.4,1.4 0 1,0 2.8,0a1.4,1.4 0 1,0 -2.8,0", "M10.6,19a1.4,1.4 0 1,0 2.8,0a1.4,1.4 0 1,0 -2.8,0") }
    val Chev: ImageVector by lazy { icon("chev", false, "M9 6l6 6-6 6") }
    val Down: ImageVector by lazy { icon("down", false, "M6 9l6 6 6-6") }
    val Play: ImageVector by lazy { icon("play", true, "M8 5l11 7-11 7z") }
    val Edit: ImageVector by lazy { icon("edit", false, "M4 20h4L19 9l-4-4L4 16z") }
    val Trash: ImageVector by lazy { icon("trash", false, "M5 7h14M10 11v6M14 11v6M7 7l1 13h8l1-13M9 7V4h6v3") }
    val Bell: ImageVector by lazy { icon("bell", false, "M6 16V11a6 6 0 0 1 12 0v5l2 2H4z", "M10 20a2 2 0 0 0 4 0") }
    val Pause: ImageVector by lazy { icon("pause", false, "M9 5v14M15 5v14") }
    val Flag: ImageVector by lazy { icon("flag", false, "M5 21V4M5 4h11l-2 4 2 4H5") }
    val Cal: ImageVector by lazy { icon("cal", false, "M6,5h12a2,2 0 0 1 2,2v11a2,2 0 0 1 -2,2h-12a2,2 0 0 1 -2,-2v-11a2,2 0 0 1 2,-2z", "M4 10h16M9 3v4M15 3v4") }
    val ListI: ImageVector by lazy { icon("list", false, "M9 7h11M9 12h11M9 17h11M4 7h1M4 12h1M4 17h1") }
    val Music: ImageVector by lazy { icon("music", false, "M9 18V6l10-2v12", "M5,18a2,2 0 1,0 4,0a2,2 0 1,0 -4,0", "M15,16a2,2 0 1,0 4,0a2,2 0 1,0 -4,0") }
    val Hist: ImageVector by lazy { icon("hist", false, "M4 12a8 8 0 1 0 3-6.2", "M4 4v4h4M12 8v4l3 2") }
    val Shield: ImageVector by lazy { icon("shield", false, "M12 3l7 3v6c0 4-3 7-7 9-4-2-7-5-7-9V6z", "M9 12l2 2 4-4") }
    val Gear: ImageVector by lazy { icon("gear", false, "M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0", "M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2") }
    val Spk: ImageVector by lazy { icon("spk", false, "M4 9v6h4l5 4V5L8 9z", "M16 9a4 4 0 0 1 0 6") }
    val Warn: ImageVector by lazy { icon("warn", false, "M12 4l9 16H3z", "M12 10v4M12 17v.5") }
    val Check: ImageVector by lazy { icon("check", false, "M5 12l5 5 9-10") }
    val Close: ImageVector by lazy { icon("x", false, "M6 6l12 12M18 6L6 18") }
    val Search: ImageVector by lazy { icon("search", false, "M5,11a6,6 0 1,0 12,0a6,6 0 1,0 -12,0", "M20 20l-4-4") }
    val Stop: ImageVector by lazy { icon("stop", true, "M8.5,7h7a1.5,1.5 0 0 1 1.5,1.5v7a1.5,1.5 0 0 1 -1.5,1.5h-7a1.5,1.5 0 0 1 -1.5,-1.5v-7a1.5,1.5 0 0 1 1.5,-1.5z") }
    val Bt: ImageVector by lazy { icon("bt", false, "M7 7l10 10-5 4V3l5 4L7 17") }
    val Hp: ImageVector by lazy { icon("hp", false, "M4 15v-3a8 8 0 0 1 16 0v3", "M4.5,14h1a1.5,1.5 0 0 1 1.5,1.5v3a1.5,1.5 0 0 1 -1.5,1.5h-1a1.5,1.5 0 0 1 -1.5,-1.5v-3a1.5,1.5 0 0 1 1.5,-1.5z", "M18.5,14h1a1.5,1.5 0 0 1 1.5,1.5v3a1.5,1.5 0 0 1 -1.5,1.5h-1a1.5,1.5 0 0 1 -1.5,-1.5v-3a1.5,1.5 0 0 1 1.5,-1.5z") }
    val Vol: ImageVector by lazy { icon("vol", false, "M4 9v6h4l5 4V5L8 9z", "M16 8a6 6 0 0 1 0 8M18.5 5.5a9.5 9.5 0 0 1 0 13") }
    val Lock: ImageVector by lazy { icon("lock", false, "M7,11h10a2,2 0 0 1 2,2v5a2,2 0 0 1 -2,2h-10a2,2 0 0 1 -2,-2v-5a2,2 0 0 1 2,-2z", "M8 11V8a4 4 0 0 1 8 0v3") }
    val Batt: ImageVector by lazy { icon("batt", false, "M5,7h12a2,2 0 0 1 2,2v6a2,2 0 0 1 -2,2h-12a2,2 0 0 1 -2,-2v-6a2,2 0 0 1 2,-2z", "M21 10v4") }
    val Clock: ImageVector by lazy { icon("clock", false, "M4,12a8,8 0 1,0 16,0a8,8 0 1,0 -16,0", "M12 8v4l3 2") }
    val Home: ImageVector by lazy { icon("home", false, "M4 11l8-7 8 7", "M6 9.5V20h12V9.5", "M10 20v-5h4v5") }
}
