package com.glassui.app.icons

import androidx.compose.ui.graphics.vector.PathParser
import com.glassui.app.theme.Presets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GlyphTest {
    @Test
    fun everyIconParsesInsideItsGrid() {
        for (glyph in Glyph.entries) for (part in glyph.soft + glyph.line) {
            val box = PathParser().parsePathString(part.path).toPath().getBounds()
            assertTrue("$glyph $box", box.left >= 0f && box.top >= 0f)
            assertTrue("$glyph $box", box.right <= 24f && box.bottom <= 24f)
            assertTrue("$glyph is empty", box.width > 0f || box.height > 0f)
        }
    }

    @Test
    fun approvedOrderIsTheDefault() {
        assertEquals(
            listOf(
                "WIFI", "BLUETOOTH",
                "ROTATION", "AIRPLANE", "TORCH", "DATA", "HOTSPOT", "POWER_SAVE", "LOCATION", "DEVICES",
            ),
            Presets.CLEAR.tiles.take(10).map { it.name },
        )
        assertEquals(24, Presets.CLEAR.tiles.size)
    }
}
