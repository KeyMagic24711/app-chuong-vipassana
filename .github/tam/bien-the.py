# TẠM: sửa mã theo biến thể để tìm chỗ làm máy ảo tắt. Xóa khi tìm ra.
import sys
v = sys.argv[1]
U = 'app/src/main/java/vn/chuongthien/app/ui/'
def sub(f, a, b, n=1):
    s = open(f, encoding='utf8').read(); assert s.count(a) >= 1, (f, a); open(f, 'w', encoding='utf8').write(s.replace(a, b))
T = 'app/src/androidTest/java/vn/chuongthien/app/UiFlowTest.kt'
sub(T, 'private fun menu(item: String) {', 'private fun menu(item: String) {\n        android.util.Log.e("BUOC", "menu $item")')
sub(T, 'private fun waitText(t: String) =', 'private fun waitText(t: String) = rule.runOnIdle { android.util.Log.e("BUOC", "cho $t") }.let { waitText2(t) }\n    private fun waitText2(t: String) =')
sub(T, 'private fun settingsRow(t: String) =', 'private fun settingsRow(t: String) = android.util.Log.e("BUOC", "dong $t").let { settingsRow2(t) }\n    private fun settingsRow2(t: String) =')
P = U + 'SetupScreens.kt'
grad = 'androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFFF9D2BD), Color(0xFFFBE8BE), Color(0xFFC4E1F7), Color(0xFFB4C6DC)))'
ring = '.border(2.dp, Color.White, CircleShape)'
if v == 'khong-dai-mau': sub(P, grad, 'Color(0xFFFBE8BE)')
if v == 'khong-vong-tron': sub(P, ring, '')
if v == 'khong-the-bau-troi': sub(P, 'listOf(ThemeSet.CLASSIC, ThemeSet.MODERN, ThemeSet.SKY)', 'listOf(ThemeSet.CLASSIC, ThemeSet.MODERN)')
