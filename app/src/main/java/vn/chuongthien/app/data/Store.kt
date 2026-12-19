package vn.chuongthien.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import vn.chuongthien.app.BuildConfig
import vn.chuongthien.app.dps

/**
 * Bản 1.4 (KE-HOACH-v1.4.md mục 4.5): nơi để dữ liệu đang dùng.
 *
 * App chuông luôn dùng "chuong" (CSDL `chuong.db`, cài đặt `chuong`) như mọi bản trước, không đổi được.
 * Bell Remote giữ một bản dữ liệu riêng cho từng máy chuông: `dev-<id>.db` và cài đặt `dev-<id>`; chọn máy khác thì đóng
 * bản đang mở rồi mở bản kia. Mọi màn dùng chung đọc qua [AppDb.get] và [Prefs] nên tự theo máy đang chọn.
 */
object Store {
    const val BELL = "chuong"
    /** Bell Remote chưa chọn máy nào: bản trống, không gửi đi đâu. */
    const val NONE = "dev-none"

    private val ID = Regex("^[0-9a-f]{16}$")

    @Volatile var name: String = if (BuildConfig.REMOTE) NONE else BELL
        private set

    fun dbName(): String = "$name.db"
    fun prefsName(): String = name

    /** Id máy chuông đang chọn trong Bell Remote, rỗng nếu chưa chọn (app chuông luôn rỗng). */
    val deviceId: String get() = name.removePrefix("dev-").takeIf { name.startsWith("dev-") && it != "none" } ?: ""

    /**
     * Bell Remote: chuyển sang dữ liệu của máy [id] (16 ký tự hex của Worker), null để bỏ chọn. App chuông gọi thì báo lỗi:
     * máy chuông không bao giờ đổi nơi để dữ liệu của chính nó.
     */
    @Synchronized fun select(ctx: Context, id: String?) {
        check(BuildConfig.REMOTE) { "App chuông không đổi nơi để dữ liệu" }
        require(id == null || ID.matches(id)) { "Id máy không hợp lệ" }
        val next = if (id == null) NONE else "dev-$id"
        if (next == name) return
        AppDb.closeCurrent()
        name = next
    }

    /** Xóa hẳn bản dữ liệu của máy [id] trên Bell Remote (máy bị gỡ khỏi danh sách). */
    @Synchronized fun forget(ctx: Context, id: String) {
        check(BuildConfig.REMOTE) { "App chuông không xóa dữ liệu của chính nó" }
        require(ID.matches(id)) { "Id máy không hợp lệ" }
        if (deviceId == id) select(ctx, null)
        val c = ctx.applicationContext.dps()
        c.deleteDatabase("dev-$id.db")
        c.deleteSharedPreferences("dev-$id")
    }
}

/**
 * Bản 1.4 (KE-HOACH-v1.4.md mục 4.6): lớp "tác động". App chuông: không đi qua đây, hẹn chuông như cũ.
 * Bell Remote: sửa dữ liệu không hẹn báo thức nào trên điện thoại, chỉ đánh dấu "có thay đổi chưa gửi" cho máy đang chọn
 * (Bước 7 gửi gói dữ liệu đi khi người dùng bấm Lưu).
 */
object Effects {
    private val _changed = MutableStateFlow(0L)
    /** Lần sửa gần nhất (ms) trên Bell Remote; màn Bell Remote nghe để hiện "Có thay đổi chưa gửi". */
    val changed: StateFlow<Long> = _changed

    fun edited(ctx: Context) {
        if (!BuildConfig.REMOTE) return
        if (Store.deviceId.isEmpty()) return
        val now = System.currentTimeMillis()
        Prefs(ctx).remoteDirtyAt = now
        _changed.value = now
    }

    /**
     * Bell Remote không có dịch vụ chuông, màn chuông đang kêu: nút Phát thử trên các màn dùng chung gửi lệnh `test_bell`
     * tới máy đang chọn (Bell Remote gắn hàm này khi mở). Null (app chuông) thì phát tại chỗ như cũ.
     */
    @Volatile var remotePreview: ((Context, List<Long>) -> Unit)? = null

    /** Bell Remote (R6): chương trình (id, tên) người dùng vừa chọn "Gửi sang máy khác"; màn sửa của Bell Remote hiện hộp chọn máy. */
    val sendProgram = kotlinx.coroutines.flow.MutableStateFlow<Pair<Long, String>?>(null)
}
