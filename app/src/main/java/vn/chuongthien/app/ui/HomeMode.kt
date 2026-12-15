package vn.chuongthien.app.ui

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.mutableStateOf

/**
 * Dùng app làm màn hình chính (bản 1.2, Bước 10; mockup M1, lời trong Hướng dẫn quản trị mục 1, 2).
 * App có một activity-alias HOME (`.ui.HomeAlias`) mặc định tắt:
 * - Chọn ứng dụng màn hình chính: bật alias, rồi Android 10 trở lên mở hộp hỏi của máy (RoleManager), máy cũ mở trang cài đặt.
 * - Thôi dùng: tắt alias (app không còn là màn hình chính được nữa), rồi gửi lệnh Home để máy về hoặc hỏi màn hình chính cũ.
 * Không cần mật khẩu, không dùng device-owner, không có danh sách ứng dụng.
 */
object HomeMode {
    const val ALIAS = "vn.chuongthien.app.ui.HomeAlias"

    /** Đang dùng làm màn hình chính (cho giao diện); đọc lại mỗi lần app trở lại. */
    val on = mutableStateOf(false)

    /**
     * Màn đang sửa dở đăng ký ở đây (mockup M11): bấm Home thì app gọi hàm này với việc "về Hôm nay",
     * để màn đó hỏi Ở lại / Bỏ / Lưu trước. null thì về Hôm nay ngay.
     */
    val guard = mutableStateOf<((() -> Unit) -> Unit)?>(null)

    /** Cách kiểm tra app có đang là màn hình chính; test thay được. */
    internal var check: (Context) -> Boolean = ::held

    fun refresh(ctx: Context) { on.value = check(ctx) }

    private fun alias(ctx: Context) = ComponentName(ctx.packageName, ALIAS)

    fun aliasOn(ctx: Context): Boolean =
        ctx.packageManager.getComponentEnabledSetting(alias(ctx)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    fun setAlias(ctx: Context, enable: Boolean) = ctx.packageManager.setComponentEnabledSetting(
        alias(ctx),
        if (enable) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
    )

    fun homeIntent(): Intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

    private fun held(ctx: Context): Boolean {
        if (!aliasOn(ctx)) return false
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = ctx.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) return rm.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val r = ctx.packageManager.resolveActivity(homeIntent(), PackageManager.MATCH_DEFAULT_ONLY)
        return r?.activityInfo?.packageName == ctx.packageName
    }

    /** Hộp hỏi của máy (Android 10 trở lên); null thì dùng [openSettings]. Bật alias trước để app có trong danh sách. */
    fun requestIntent(ctx: Context): Intent? {
        setAlias(ctx, true)
        if (Build.VERSION.SDK_INT < 29) return null
        val rm = ctx.getSystemService(RoleManager::class.java) ?: return null
        return if (rm.isRoleAvailable(RoleManager.ROLE_HOME)) rm.createRequestRoleIntent(RoleManager.ROLE_HOME) else null
    }

    /** Mở Cài đặt điện thoại: trang chọn ứng dụng màn hình chính, không có thì trang Cài đặt chung. */
    fun openSettings(ctx: Context, enableAlias: Boolean = true) {
        if (enableAlias) setAlias(ctx, true)
        for (i in listOf(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS))) {
            try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) {}
        }
    }

    /** Thôi dùng: tắt alias rồi bấm Home thay người dùng, máy về hoặc hỏi màn hình chính cũ. */
    fun stop(ctx: Context) {
        setAlias(ctx, false)
        on.value = false
        try { ctx.startActivity(homeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }
}
