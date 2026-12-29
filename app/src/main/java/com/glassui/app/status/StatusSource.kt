package com.glassui.app.status

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.provider.Settings
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/** Live battery and network state, read without any runtime permission. */
class StatusSource(private val context: Context) {
    private data class Battery(val percent: Int, val charging: Boolean)

    private val battery: Flow<Battery> = broadcasts(Intent.ACTION_BATTERY_CHANGED) { intent ->
        Battery(
            batteryPercent(
                intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1,
                intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1,
            ),
            charging = (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0,
        )
    }

    private val airplane: Flow<Boolean> = broadcasts(Intent.ACTION_AIRPLANE_MODE_CHANGED) {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
    }

    private val wifi: Flow<Int?> = callbackFlow {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val rssi = caps.signalStrength
                trySend(if (rssi == NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) 4 else wifiLevel(rssi))
            }

            override fun onLost(network: Network) {
                trySend(null)
            }
        }
        trySend(null)
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        manager.registerNetworkCallback(request, callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.conflate()

    private val cell: Flow<Int?> = callbackFlow {
        val manager = context.getSystemService(TelephonyManager::class.java)
        val callback = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
            override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                trySend(signalStrength.level.takeIf { signalStrength.cellSignalStrengths.isNotEmpty() })
            }
        }
        trySend(null)
        // A device without a SIM reader throws instead of reporting nothing.
        val registered =
            runCatching { manager.registerTelephonyCallback(context.mainExecutor, callback) }.isSuccess
        awaitClose { if (registered) manager.unregisterTelephonyCallback(callback) }
    }.conflate()

    val status: Flow<StatusModel> = combine(battery, wifi, cell, airplane) { battery, wifi, cell, airplane ->
        StatusModel(battery.percent, battery.charging, wifi, cell.takeUnless { airplane }, airplane)
    }.distinctUntilChanged()

    /** Emits now and again on every [action]. [read] gets the sticky intent first, which may be null. */
    private fun <T> broadcasts(action: String, read: (Intent?) -> T): Flow<T> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(read(intent))
            }
        }
        trySend(read(context.registerReceiver(receiver, IntentFilter(action))))
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate()
}
