# TẠM: đổi dải màu thẻ Bầu trời theo biến thể. Xóa khi tìm ra.
import sys
v = sys.argv[1]; p = 'app/src/main/java/vn/chuongthien/app/ui/SetupScreens.kt'
s = open(p, encoding='utf8').read()
i = s.index("                    Row(Modifier.fillMaxSize()) {\n                        listOf(Color(0xFFF9D2BD)"); j = s.index("                    Box(Modifier.align(Alignment.Center).size(24.dp)", i)
B = "androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFFF9D2BD), Color(0xFFFBE8BE), Color(0xFFC4E1F7), Color(0xFFB4C6DC)))"
if v == 'bon-mau': s = s[:i] + "                    Box(Modifier.fillMaxSize().background(" + B + "))\n" + s[j:]
if v == 'mot-mau': s = s[:i] + "                    Box(Modifier.fillMaxSize().background(Color(0xFFFBE8BE)))\n" + s[j:]
open(p, 'w', encoding='utf8').write(s)
