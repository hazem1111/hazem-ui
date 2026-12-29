package com.glassui.app.controls

/** The only commands the app can run through Shizuku. */
enum class ShellToggle(private val base: List<String>, private val on: String, private val off: String) {
    WIFI(listOf("svc", "wifi"), "enable", "disable"),
    BLUETOOTH(listOf("svc", "bluetooth"), "enable", "disable"),
    DATA(listOf("svc", "data"), "enable", "disable"),
    NFC(listOf("svc", "nfc"), "enable", "disable"),
    AIRPLANE(listOf("cmd", "connectivity", "airplane-mode"), "enable", "disable"),
    POWER_SAVE(listOf("cmd", "power", "set-mode"), "1", "0"),
    LOCATION(listOf("cmd", "location", "set-location-enabled"), "true", "false"),
    DARK(listOf("cmd", "uimode", "night"), "yes", "no"),
    ;

    fun command(enable: Boolean): List<String> = base + if (enable) on else off
}

interface Shell {
    /** Whether Shizuku is running and allowed this app. */
    fun ready(): Boolean

    /** Returns false when the command could not run or failed. */
    suspend fun set(toggle: ShellToggle, on: Boolean): Boolean
}
