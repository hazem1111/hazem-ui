package com.glassui.app.overlay

import com.glassui.app.panel.PanelPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayPolicyTest {
    @Test
    fun barShowsOnlyWhenEnabledUnlockedAndNotFullscreen() {
        assertTrue(shouldShowBar(enabled = true, locked = false, statusBarVisible = true))
        assertFalse(shouldShowBar(enabled = false, locked = false, statusBarVisible = true))
        assertFalse(shouldShowBar(enabled = true, locked = true, statusBarVisible = true))
        assertFalse(shouldShowBar(enabled = true, locked = false, statusBarVisible = false))
    }

    @Test
    fun rightHalfOpensIconsAndLeftHalfOpensNotifications() {
        assertEquals(PanelPage.CONTROLS, pageForPull(900f, 1000f, swapSides = false))
        assertEquals(PanelPage.NOTIFICATIONS, pageForPull(100f, 1000f, swapSides = false))
        assertEquals(PanelPage.NOTIFICATIONS, pageForPull(900f, 1000f, swapSides = true))
        assertEquals(PanelPage.CONTROLS, pageForPull(100f, 1000f, swapSides = true))
    }

    /** After a restart the service starts before the system bar exists, and measures nothing. */
    @Test
    fun barHasAHeightBeforeTheSystemBarExists() {
        assertEquals(63, barHeightPx(measured = 0, systemDefault = 63))
        assertEquals(90, barHeightPx(measured = 90, systemDefault = 63))
    }
}
