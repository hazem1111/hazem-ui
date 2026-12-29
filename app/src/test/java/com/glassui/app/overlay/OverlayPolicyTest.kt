package com.glassui.app.overlay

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
}
