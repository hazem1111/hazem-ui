package com.glassui.app.overlay

import android.view.Gravity
import android.view.WindowManager.LayoutParams
import androidx.compose.material3.Text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35, 36])
class OverlayWindowTest {
    private val service =
        Robolectric.buildService(GlassAccessibilityService::class.java).create().get()

    @Test
    fun opensWithBlurAndCloses() {
        val window = OverlayWindow(service, heightPx = 63, focusable = false) { Text("bar") }
        window.setBlur(40)
        window.show()
        assertTrue(window.isShowing)
        window.hide()
        assertFalse(window.isShowing)
    }

    @Test
    fun canBeShownAgainAfterHiding() {
        var dismissals = 0
        val window =
            OverlayWindow(service, 63, focusable = true, onDismissed = { dismissals++ }) { Text("panel") }
        repeat(2) {
            window.show()
            window.hide()
        }
        window.show()
        assertTrue(window.isShowing)
        assertEquals(0, dismissals)
    }

    @Test
    fun barFillsTheWidthAtTheTopWithTheRequestedHeight() {
        val window = OverlayWindow(service, heightPx = 63, focusable = false) { Text("bar") }
        window.show()
        val params = checkNotNull(ShadowDialog.getLatestDialog().window).attributes
        assertEquals(LayoutParams.MATCH_PARENT, params.width)
        assertEquals(63, params.height)
        assertEquals(Gravity.TOP, params.gravity)
        assertEquals(LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, params.type)
        assertTrue(params.flags and LayoutParams.FLAG_NOT_FOCUSABLE != 0)
        window.hide()
    }
}
