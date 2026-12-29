package com.glassui.app.controls

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.BLUETOOTH_CONNECT
import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager

enum class NameAccess { ALLOWED, NEEDS_PERMISSION, LOCATION_OFF }

data class WifiSpot(val name: String, val level: Int)

enum class DeviceKind { AUDIO, GAMEPAD, SCREEN, OTHER }

data class PairedDevice(val name: String, val kind: DeviceKind, val connected: Boolean)

/** The names behind the Wi-Fi and Bluetooth buttons. */
data class Connections(
    val wifiAccess: NameAccess = NameAccess.NEEDS_PERMISSION,
    val network: String? = null,
    val spots: List<WifiSpot> = emptyList(),
    val bluetoothAccess: NameAccess = NameAccess.NEEDS_PERMISSION,
    val devices: List<PairedDevice> = emptyList(),
)

private const val MAX_SPOTS = 12

/** Android wraps names in quotes and has a placeholder for one it will not tell. */
fun networkName(ssid: String?): String? =
    ssid?.removeSurrounding("\"")?.takeUnless { it.isBlank() || it == "<unknown ssid>" }

/** Each other network once, at its strongest, best first. */
fun otherNetworks(seen: List<WifiSpot>, current: String?): List<WifiSpot> = seen
    .filter { it.name.isNotBlank() && it.name != current }
    .sortedByDescending { it.level }
    .distinctBy { it.name }
    .take(MAX_SPOTS)

fun deviceKind(deviceClass: Int?): DeviceKind = when (deviceClass) {
    null -> DeviceKind.OTHER
    BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE, BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO -> DeviceKind.SCREEN
    0x504, 0x508 -> DeviceKind.GAMEPAD // Joystick and gamepad
    else -> when (deviceClass and 0x1F00) {
        BluetoothClass.Device.Major.AUDIO_VIDEO -> DeviceKind.AUDIO
        BluetoothClass.Device.Major.COMPUTER, BluetoothClass.Device.Major.PHONE -> DeviceKind.SCREEN
        else -> DeviceKind.OTHER
    }
}

fun Context.has(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission") // Every read below follows a check of its permission.
class ConnectionReader(private val context: Context) {
    private val wifi = context.getSystemService(WifiManager::class.java)

    /** Asks for fresh networks. Android ignores this when it is asked too often. */
    @Suppress("DEPRECATION")
    fun scan() {
        if (context.has(ACCESS_FINE_LOCATION)) runCatching { wifi.startScan() }
    }

    fun read(): Connections {
        val wifiAccess = when {
            !context.has(ACCESS_FINE_LOCATION) -> NameAccess.NEEDS_PERMISSION
            !context.getSystemService(LocationManager::class.java).isLocationEnabled -> NameAccess.LOCATION_OFF
            else -> NameAccess.ALLOWED
        }
        val network = if (wifiAccess == NameAccess.ALLOWED) currentNetwork() else null
        val bluetooth = context.has(BLUETOOTH_CONNECT)
        return Connections(
            wifiAccess,
            network,
            if (wifiAccess == NameAccess.ALLOWED) otherNetworks(seen(), network) else emptyList(),
            if (bluetooth) NameAccess.ALLOWED else NameAccess.NEEDS_PERMISSION,
            if (bluetooth) devices() else emptyList(),
        )
    }

    @Suppress("DEPRECATION") // The replacement needs a callback for a single value.
    private fun currentNetwork() = runCatching { networkName(wifi.connectionInfo?.ssid) }.getOrNull()

    @Suppress("DEPRECATION")
    private fun seen() = runCatching {
        wifi.scanResults.map { WifiSpot(it.SSID.orEmpty(), wifi.calculateSignalLevel(it.level)) }
    }.getOrDefault(emptyList())

    private fun devices() = runCatching {
        context.getSystemService(BluetoothManager::class.java).adapter.bondedDevices.map {
            PairedDevice(it.alias ?: it.name ?: it.address, deviceKind(it.bluetoothClass?.deviceClass), isConnected(it))
        }.sortedByDescending { it.connected }
    }.getOrDefault(emptyList())

    /** Not in the public API. Without it every device simply shows as paired. */
    private fun isConnected(device: BluetoothDevice) = runCatching {
        BluetoothDevice::class.java.getMethod("isConnected").invoke(device) as Boolean
    }.getOrDefault(false)
}
