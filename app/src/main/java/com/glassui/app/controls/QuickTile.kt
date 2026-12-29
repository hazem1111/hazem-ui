package com.glassui.app.controls

import androidx.annotation.StringRes
import com.glassui.app.R
import com.glassui.app.icons.Glyph

enum class QuickTile(@param:StringRes val label: Int, val glyph: Glyph) {
    WIFI(R.string.tile_wifi, Glyph.WIFI),
    BLUETOOTH(R.string.tile_bluetooth, Glyph.BLUETOOTH),
    ROTATION(R.string.tile_rotation, Glyph.ROTATION),
    AIRPLANE(R.string.tile_airplane, Glyph.AIRPLANE),
    TORCH(R.string.tile_torch, Glyph.TORCH),
    DATA(R.string.tile_data, Glyph.DATA),
    HOTSPOT(R.string.tile_hotspot, Glyph.HOTSPOT),
    POWER_SAVE(R.string.tile_power_save, Glyph.POWER_SAVE),
    LOCATION(R.string.tile_location, Glyph.LOCATION),
    DEVICES(R.string.tile_devices, Glyph.DEVICES),
    DND(R.string.tile_dnd, Glyph.DND),
    SILENT(R.string.tile_silent, Glyph.MUTE),
    SCREENSHOT(R.string.tile_screenshot, Glyph.SCREENSHOT),
    LOCK(R.string.tile_lock, Glyph.LOCK),
    CALCULATOR(R.string.tile_calculator, Glyph.CALCULATOR),
    DARK(R.string.tile_dark, Glyph.DARK),
    SCAN(R.string.tile_scan, Glyph.SCAN),
    SMART_VIEW(R.string.tile_smart_view, Glyph.SMART_VIEW),
    MODES(R.string.tile_modes, Glyph.MODES),
    NEARBY(R.string.tile_nearby, Glyph.NEARBY),
    SMART_THINGS(R.string.tile_smart_things, Glyph.SMART_THINGS),
    NFC(R.string.tile_nfc, Glyph.NFC),
    SETTINGS(R.string.tile_settings, Glyph.SETTINGS),
    POWER(R.string.tile_power, Glyph.POWER),
    ;

    companion object {
        /** Everything in the expanding group, in order. Wi-Fi and Bluetooth have their own capsules. */
        val all = entries - setOf(WIFI, BLUETOOTH)

        /** What the group shows before it is expanded. */
        val short = all.take(8)
    }
}
