package com.glassui.app.controls

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.TelephonyManager
import kotlin.math.pow
import kotlin.math.roundToInt

data class ControlsState(
    val active: Set<QuickTile> = emptySet(),
    val brightness: Float = 0.5f,
    val volume: Float = 0.5f,
    val mediaMuted: Boolean = false,
)

sealed interface TileResult {
    data object Done : TileResult

    /** Open the first of [intents] that exists on this phone. */
    data class OpenScreen(val intents: List<Intent>) : TileResult

    /** Close the panel, then perform an accessibility global action. */
    data class Global(val action: Int) : TileResult
}

/** The eye sees dark steps more, so the slider spends more of its length on them. */
private const val BRIGHTNESS_CURVE = 2.2f

fun brightnessValue(fraction: Float): Int =
    (1 + 254 * fraction.coerceIn(0f, 1f).pow(BRIGHTNESS_CURVE)).roundToInt()

fun brightnessFraction(value: Int): Float = ((value.coerceIn(1, 255) - 1) / 254f).pow(1 / BRIGHTNESS_CURVE)

class QuickControls(private val context: Context, private val shell: Shell) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val cameras = context.getSystemService(CameraManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    @Volatile private var torchOn = false
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            torchOn = enabled
        }
    }

    fun start() = cameras.registerTorchCallback(context.mainExecutor, torchCallback)

    fun stop() = cameras.unregisterTorchCallback(torchCallback)

    suspend fun press(tile: QuickTile, isOn: Boolean): TileResult = when (tile) {
        QuickTile.WIFI -> viaShell(ShellToggle.WIFI, isOn, screen(tile))
        QuickTile.BLUETOOTH -> viaShell(ShellToggle.BLUETOOTH, isOn, screen(tile))
        QuickTile.DATA -> viaShell(ShellToggle.DATA, isOn, screen(tile))
        QuickTile.AIRPLANE -> viaShell(ShellToggle.AIRPLANE, isOn, screen(tile))
        QuickTile.POWER_SAVE -> viaShell(ShellToggle.POWER_SAVE, isOn, screen(tile))
        QuickTile.LOCATION -> viaShell(ShellToggle.LOCATION, isOn, screen(tile))
        QuickTile.NFC -> viaShell(ShellToggle.NFC, isOn, screen(tile))
        QuickTile.DARK -> viaShell(ShellToggle.DARK, isOn, screen(tile))
        QuickTile.ROTATION -> withWriteAccess {
            // The tile is a lock: on means the screen does not rotate.
            Settings.System.putInt(
                context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (isOn) 1 else 0,
            )
        }
        QuickTile.TORCH -> setTorch(!isOn)
        QuickTile.DND -> withPolicyAccess {
            notifications.setInterruptionFilter(
                if (isOn) NotificationManager.INTERRUPTION_FILTER_ALL
                else NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            )
        }
        QuickTile.SILENT -> withPolicyAccess {
            audio.ringerMode = if (isOn) AudioManager.RINGER_MODE_NORMAL else AudioManager.RINGER_MODE_SILENT
        }
        QuickTile.SCREENSHOT -> TileResult.Global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        QuickTile.LOCK -> TileResult.Global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        QuickTile.POWER -> TileResult.Global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
        else -> screen(tile)
    }

    /** The system screen for [tile], used for a long press and when a direct toggle is not possible. */
    fun screen(tile: QuickTile): TileResult.OpenScreen {
        val intents = when (tile) {
            QuickTile.WIFI -> listOf(Intent(Settings.Panel.ACTION_WIFI), Intent(Settings.ACTION_WIFI_SETTINGS))
            QuickTile.BLUETOOTH -> listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            QuickTile.DATA -> listOf(
                Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
                Intent(Settings.ACTION_DATA_USAGE_SETTINGS),
            )
            QuickTile.AIRPLANE -> listOf(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
            QuickTile.POWER_SAVE -> listOf(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
            QuickTile.LOCATION -> listOf(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            QuickTile.NFC -> listOf(Intent(Settings.ACTION_NFC_SETTINGS))
            QuickTile.DARK, QuickTile.ROTATION -> listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            QuickTile.SILENT -> listOf(Intent(Settings.ACTION_SOUND_SETTINGS))
            QuickTile.DND -> listOf(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS))
            QuickTile.HOTSPOT -> listOf(
                Intent().setComponent(ComponentName("com.android.settings", "com.android.settings.TetherSettings")),
                Intent(Settings.ACTION_WIRELESS_SETTINGS),
            )
            QuickTile.CALCULATOR -> listOf(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR),
            )
            // The camera reads QR codes on Galaxy phones.
            QuickTile.SCAN -> listOf(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            QuickTile.SMART_VIEW -> listOf(
                Intent("com.samsung.wfd.LAUNCH_WFD_PICKER_DLG"), Intent(Settings.ACTION_CAST_SETTINGS),
            )
            QuickTile.MODES -> launch("com.samsung.android.app.routines") +
                Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)
            QuickTile.SMART_THINGS -> launch("com.samsung.android.oneconnect") +
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            QuickTile.NEARBY -> listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            QuickTile.DEVICES -> listOf(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            QuickTile.TORCH, QuickTile.SCREENSHOT, QuickTile.LOCK, QuickTile.POWER, QuickTile.SETTINGS -> emptyList()
        }
        return TileResult.OpenScreen(intents + Intent(Settings.ACTION_SETTINGS))
    }

    /** The full settings of [tile]; for Wi-Fi [screen] starts with a small system panel instead. */
    fun settings(tile: QuickTile) =
        if (tile == QuickTile.WIFI) TileResult.OpenScreen(screen(tile).intents.drop(1)) else screen(tile)

    /** Reads everything the panel shows. Slow enough to keep off the main thread. */
    @SuppressLint("MissingPermission") // ACCESS_NETWORK_STATE is enough here, and check() catches a refusal.
    fun read(): ControlsState {
        val resolver = context.contentResolver
        fun global(name: String) = Settings.Global.getInt(resolver, name, 0) == 1
        val active = buildSet {
            fun check(tile: QuickTile, on: () -> Boolean) {
                if (runCatching(on).getOrDefault(false)) add(tile)
            }
            check(QuickTile.WIFI) { context.getSystemService(WifiManager::class.java).isWifiEnabled }
            check(QuickTile.BLUETOOTH) { context.getSystemService(BluetoothManager::class.java).adapter.isEnabled }
            check(QuickTile.DATA) { context.getSystemService(TelephonyManager::class.java).isDataEnabled }
            check(QuickTile.AIRPLANE) { global(Settings.Global.AIRPLANE_MODE_ON) }
            check(QuickTile.POWER_SAVE) { context.getSystemService(PowerManager::class.java).isPowerSaveMode }
            check(QuickTile.LOCATION) { context.getSystemService(LocationManager::class.java).isLocationEnabled }
            check(QuickTile.NFC) { NfcAdapter.getDefaultAdapter(context).isEnabled }
            check(QuickTile.ROTATION) {
                Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
            }
            check(QuickTile.TORCH) { torchOn }
            check(QuickTile.DND) {
                notifications.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
            }
            check(QuickTile.SILENT) { audio.ringerMode != AudioManager.RINGER_MODE_NORMAL }
            check(QuickTile.DARK) {
                context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                    Configuration.UI_MODE_NIGHT_YES
            }
        }
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return ControlsState(
            active = active,
            brightness = brightnessFraction(Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128)),
            volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat(),
            mediaMuted = audio.isStreamMute(AudioManager.STREAM_MUSIC),
        )
    }

    fun setBrightness(fraction: Float): TileResult = withWriteAccess {
        val resolver = context.contentResolver
        Settings.System.putInt(
            resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, brightnessValue(fraction))
    }

    fun setVolume(fraction: Float) {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction.coerceIn(0f, 1f) * max).roundToInt(), 0)
        }
    }

    fun toggleMediaMute() {
        runCatching { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0) }
    }

    private suspend fun viaShell(toggle: ShellToggle, isOn: Boolean, fallback: TileResult): TileResult =
        if (shell.ready() && shell.set(toggle, !isOn)) TileResult.Done else fallback

    private fun setTorch(on: Boolean): TileResult {
        // Fails while another app holds the camera; the tile then simply stays off.
        runCatching {
            val camera = cameras.cameraIdList.first {
                cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            cameras.setTorchMode(camera, on)
        }
        return TileResult.Done
    }

    private inline fun withWriteAccess(block: () -> Unit): TileResult {
        if (!Settings.System.canWrite(context)) return writeSettingsScreen(context)
        block()
        return TileResult.Done
    }

    private inline fun withPolicyAccess(block: () -> Unit): TileResult {
        if (!notifications.isNotificationPolicyAccessGranted) {
            return TileResult.OpenScreen(listOf(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)))
        }
        block()
        return TileResult.Done
    }

    private fun launch(packageName: String): List<Intent> =
        listOfNotNull(context.packageManager.getLaunchIntentForPackage(packageName))

    companion object {
        fun writeSettingsScreen(context: Context) = TileResult.OpenScreen(
            listOf(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", context.packageName, null)),
            ),
        )
    }
}
