package vn.chuongthien.app.alarm

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager

/** Chọn loa phát chuông. */
object Output {
    data class Target(
        val device: AudioDeviceInfo?,
        val label: String,
        /** true: phát qua dây cắm / Bluetooth bằng luồng nhạc, loa điện thoại im */
        val external: Boolean,
        val bluetooth: Boolean,
    )

    private val WIRED = setOf(
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_LINE_DIGITAL,
        AudioDeviceInfo.TYPE_AUX_LINE,
    )
    private val USB = setOf(
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_ACCESSORY,
    )
    private val BT = setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        26, // TYPE_BLE_HEADSET (Android 12)
        27, // TYPE_BLE_SPEAKER (Android 12)
        30, // TYPE_BLE_BROADCAST (Android 13)
    )

    fun isBluetooth(d: AudioDeviceInfo) = d.type in BT

    fun externalDevices(am: AudioManager): List<AudioDeviceInfo> =
        am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { it.type in WIRED || it.type in USB || it.type in BT }
            .sortedBy { if (it.type in WIRED) 0 else if (it.type in USB) 1 else 2 }

    fun label(d: AudioDeviceInfo): String {
        val name = d.productName?.toString()?.trim().orEmpty()
        return when (d.type) {
            in WIRED -> "Dây cắm"
            in USB -> if (name.isNotEmpty()) "Dây cắm USB: $name" else "Dây cắm USB"
            in BT -> if (name.isNotEmpty()) "Bluetooth: $name" else "Bluetooth"
            else -> name.ifEmpty { "Loa ngoài" }
        }
    }

    const val SPEAKER = "Loa điện thoại"

    fun pick(ctx: Context, externalOnly: Boolean): Target {
        if (!externalOnly) return Target(null, SPEAKER, external = false, bluetooth = false)
        val am = ctx.getSystemService(AudioManager::class.java)
        val d = externalDevices(am).firstOrNull()
            ?: return Target(null, SPEAKER, external = false, bluetooth = false)
        return Target(d, label(d), external = true, bluetooth = isBluetooth(d))
    }
}
