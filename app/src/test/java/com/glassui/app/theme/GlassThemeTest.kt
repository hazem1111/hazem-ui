package com.glassui.app.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.glassui.app.controls.QuickTile
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GlassThemeTest {
    @get:Rule val folder = TemporaryFolder()

    private fun dataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { File(folder.root, "t.preferences_pb") }

    @Test
    fun approvedDesignIsTheDefault() = with(Presets.CLEAR) {
        assertEquals(30, blurDp)
        assertEquals(0.13f, tintAlpha)
        assertEquals(0.52f, shine)
        assertEquals(27, cornerDp)
        assertEquals(BatteryStyle.PILL, battery)
    }

    @Test
    fun savedThemeRoundTrips() = runBlocking {
        val store = ThemeStore(dataStore())
        val mine = Presets.CITY.copy(id = "custom", blurDp = 12)
        store.save(mine)
        assertEquals(mine, store.theme.first())
    }

    @Test
    fun corruptJsonFallsBackToTheDefault() = runBlocking {
        val data = dataStore()
        data.edit { it[stringPreferencesKey("theme")] = "{bad" }
        assertEquals(Presets.CLEAR, ThemeStore(data).theme.first())
    }

    @Test
    fun outOfRangeValuesAreClamped() = runBlocking {
        val store = ThemeStore(dataStore())
        store.save(Presets.CLEAR.copy(blurDp = 9999, barAlpha = -3f, cornerDp = -1))
        with(store.theme.first()) {
            assertEquals(MAX_BLUR_DP, blurDp)
            assertEquals(MIN_BAR_ALPHA, barAlpha)
            assertEquals(0, cornerDp)
        }
    }

    /** What version 0.2 saved, plus a choice that this version does not know. */
    @Test
    fun designFromAnotherVersionKeepsWhatItCan() = runBlocking {
        val data = dataStore()
        data.edit {
            it[stringPreferencesKey("theme")] = """{"id":"custom","cornerDp":11,"battery":"LIQUID","net":"FROM_THE_FUTURE"}"""
        }
        with(ThemeStore(data).theme.first()) {
            assertEquals(11, cornerDp)
            assertEquals(BatteryStyle.LIQUID, battery)
            assertEquals(NetStyle.BOLD, net)
            assertEquals(QuickTile.entries.toList(), tiles)
        }
    }

    @Test
    fun savedDesignsRoundTrip() = runBlocking {
        val store = ThemeStore(dataStore())
        assertEquals(emptyList<GlassTheme>(), store.designs.first())
        store.saveDesigns(Presets.all)
        assertEquals(Presets.all, store.designs.first())
    }

    @Test
    fun iconsCanBeMovedHiddenAndBroughtBack() {
        val theme = Presets.CLEAR
        val moved = theme.moveTile(4, 0)
        assertEquals(listOf(QuickTile.TORCH, QuickTile.WIFI), moved.tiles.take(2))
        assertEquals(theme.tiles.toSet(), moved.tiles.toSet())
        assertEquals(theme, theme.moveTile(0, 99))
        val hidden = theme.hideTile(QuickTile.NFC)
        assertFalse(QuickTile.NFC in hidden.tiles)
        assertEquals(QuickTile.NFC, hidden.showTile(QuickTile.NFC).tiles.last())
    }

    @Test
    fun wearingALookKeepsTheIconOrderAndSides() {
        val mine = Presets.CLEAR.moveTile(0, 5).copy(swapSides = true, clockAtEnd = true)
        for (look in Presets.all) with(mine.wearing(look)) {
            assertEquals(mine.tiles, tiles)
            assertTrue(swapSides && clockAtEnd)
            assertEquals(look.iconStyle, iconStyle)
        }
        assertEquals(mine.tiles, mine.surprise().tiles)
    }

    @Test
    fun barsAreDarkEnoughForWhiteText() {
        for (look in Presets.all) assertTrue(look.id, luma(look.barArgb) <= 0.3f)
        for (glass in Glass.entries) assertTrue("$glass", luma(glass.applyTo(Presets.CLEAR).barArgb) <= 0.3f)
    }

    @Test
    fun enabledIsRemembered() = runBlocking {
        val store = ThemeStore(dataStore())
        assertTrue(store.enabled.first())
        store.setEnabled(false)
        assertFalse(store.enabled.first())
    }

    /** White text needs what is behind it to stay at or below sRGB 0.46 for 4.5:1 contrast. */
    @Test
    fun textStaysReadableOverAnyBackdrop() {
        for (preset in Presets.all + Glass.entries.map { it.applyTo(Presets.CLEAR) }) {
            for (step in 0..10) {
                val backdrop = step / 10f
                val look = readableLook(preset, backdrop)
                val surface = surfaceLuma(preset, backdrop, look.dim)
                if (look.darkText) assertTrue("$preset $backdrop $surface", surface >= 0.5f)
                else assertTrue("$preset $backdrop $surface", surface <= 0.461f)
            }
        }
    }

    @Test
    fun darkBackdropKeepsTheChosenDim() =
        assertEquals(Presets.CLEAR.dim, readableLook(Presets.CLEAR, 0.1f).dim)

    @Test
    fun unknownBackdropIsTreatedAsBright() =
        assertEquals(readableLook(Presets.CLEAR, 1f), readableLook(Presets.CLEAR, null))

    @Test
    fun withoutAnyBlurTheSheetIsNearlySolid() {
        for (preset in Presets.all) assertTrue(readableLook(preset, null, blurred = false).dim >= 0.85f)
    }

    @Test
    fun blurKeepsFlatColourAndSpreadsEdges() {
        val flat = IntArray(64) { 0xFF336699.toInt() }
        assertArrayEquals(flat, boxBlur(flat, 8, 8, 3))
        val edge = IntArray(64) { if (it % 8 < 4) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        val mid = boxBlur(edge, 8, 8, 2)[3] and 0xFF
        assertTrue(mid in 60..200)
    }

    @Test
    fun blurAcceptsRadiusLargerThanTheImage() {
        assertEquals(6, boxBlur(IntArray(6) { -1 }, 3, 2, 50).size)
    }

    @Test
    fun averageLumaOfBlackAndWhite() {
        assertEquals(0.5f, averageLuma(intArrayOf(0xFF000000.toInt(), -1)), 0.01f)
        assertEquals(0f, averageLuma(intArrayOf()), 0f)
    }

    @Test
    fun wallpaperColoursOnlyWhenAsked() {
        val yellow = 0xFFFFE600.toInt()
        assertEquals(Presets.CLEAR, Presets.CLEAR.withWallpaper(yellow))
        val themed = Presets.CLEAR.copy(followWallpaper = true).withWallpaper(yellow)
        assertEquals(0xFFFFE600, themed.tintArgb)
        assertTrue(luma(themed.barArgb) <= 0.21f)
    }
}
