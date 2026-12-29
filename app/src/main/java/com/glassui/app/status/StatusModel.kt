package com.glassui.app.status

/** What the status bar shows. A null level means not connected. */
data class StatusModel(
    val batteryPercent: Int = 0,
    val charging: Boolean = false,
    val wifiLevel: Int? = null,
    val cellLevel: Int? = null,
    val airplane: Boolean = false,
)

fun batteryPercent(level: Int, scale: Int): Int =
    if (level < 0 || scale <= 0) 0 else (level * 100 / scale).coerceIn(0, 100)

/** 0 to 4 from a signal strength in dBm. */
fun wifiLevel(rssi: Int): Int = when {
    rssi >= -55 -> 4
    rssi >= -66 -> 3
    rssi >= -77 -> 2
    rssi >= -88 -> 1
    else -> 0
}
