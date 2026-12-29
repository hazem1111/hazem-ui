package com.glassui.app.status

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusModelTest {
    @Test
    fun batteryPercentHandlesMissingScale() {
        assertEquals(50, batteryPercent(50, 100))
        assertEquals(0, batteryPercent(-1, 0))
        assertEquals(100, batteryPercent(300, 200))
    }

    @Test
    fun wifiLevelFollowsSignalStrength() {
        assertEquals(listOf(4, 3, 2, 1, 0), listOf(-50, -60, -70, -80, -95).map(::wifiLevel))
        assertEquals(listOf(4, 3, 2, 1), listOf(-55, -66, -77, -88).map(::wifiLevel))
    }
}
