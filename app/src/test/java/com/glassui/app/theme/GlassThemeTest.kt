package com.glassui.app.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
        val mine = Presets.NEON.copy(id = "custom", blurDp = 12)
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
        for (preset in Presets.all) {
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
