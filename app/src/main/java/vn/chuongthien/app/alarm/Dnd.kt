package vn.chuongthien.app.alarm

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import vn.chuongthien.app.data.Prefs
import vn.chuongthien.app.tr

/**
 * Không làm phiền: chuông phải kêu như đồng hồ báo thức. Có quyền "truy cập Không làm phiền" thì lúc kêu tạm chuyển
 * sang "Chỉ báo thức", kêu xong trả lại chế độ cũ. Chế độ cũ lưu trong Prefs để app bị tắt giữa chừng hay máy khởi động
 * lại vẫn trả lại được.
 */
object Dnd {
    private fun nm(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    fun accessOk(ctx: Context): Boolean = nm(ctx).isNotificationPolicyAccessGranted

    /** Máy đang chặn tiếng chuông: Im lặng hoàn toàn, hoặc Ưu tiên mà không cho báo thức (loa điện thoại) / nhạc (tai nghe, loa ngoài). */
    fun blocking(ctx: Context, external: Boolean): Boolean {
        val nm = nm(ctx)
        return when (nm.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_NONE -> true
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> Build.VERSION.SDK_INT >= 28 &&
                nm.notificationPolicy.priorityCategories and (if (external) NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA
                else NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS) == 0
            else -> false
        }
    }

    /** Gọi khi bắt đầu phát. Trả về câu ghi vào Lịch sử nếu máy đang chặn mà app chưa có quyền mở. */
    fun open(ctx: Context, external: Boolean): String? {
        if (!blocking(ctx, external)) return null
        if (!accessOk(ctx)) return vn.chuongthien.app.both { tr("Máy đang bật Không làm phiền và chưa cho phép, chuông có thể không kêu", "Do Not Disturb is on and the app has no access, so the bell may be silent") }
        val p = Prefs(ctx)
        if (p.dndRestore < 0) p.dndRestore = nm(ctx).currentInterruptionFilter
        nm(ctx).setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        return null
    }

    /**
     * Trả lại chế độ Không làm phiền đã lưu (sau khi kêu, khi dịch vụ chạy lại, khi khởi động máy). Mục 21 (bản 1.3.1):
     * chỉ trả khi máy vẫn ở "Chỉ báo thức" như app đã đặt; người dùng tự đổi trong lúc chuông kêu thì giữ lựa chọn của họ.
     */
    fun restore(ctx: Context) {
        val p = Prefs(ctx)
        val f = p.dndRestore
        if (f < 0) return
        if (accessOk(ctx)) try {
            if (nm(ctx).currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALARMS) nm(ctx).setInterruptionFilter(f)
        } catch (_: Exception) {}
        p.dndRestore = -1
    }
}
