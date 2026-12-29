package com.glassui.app.controls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionsTest {
    @Test
    fun networkNamesLoseTheirQuotes() {
        assertEquals("JUVE MEDIA", networkName("\"JUVE MEDIA\""))
        assertNull(networkName("<unknown ssid>"))
        assertNull(networkName(null))
        assertNull(networkName(""))
    }

    @Test
    fun otherNetworksAreUniqueStrongestFirstWithoutTheCurrentOne() {
        val seen = listOf(WifiSpot("A", 1), WifiSpot("", 4), WifiSpot("Home", 4), WifiSpot("B", 2), WifiSpot("A", 3))
        assertEquals(listOf(WifiSpot("A", 3), WifiSpot("B", 2)), otherNetworks(seen, "Home"))
    }

    @Test
    fun deviceKindsComeFromTheBluetoothClass() {
        assertEquals(DeviceKind.AUDIO, deviceKind(0x404))
        assertEquals(DeviceKind.SCREEN, deviceKind(0x408))
        assertEquals(DeviceKind.GAMEPAD, deviceKind(0x508))
        assertEquals(DeviceKind.OTHER, deviceKind(0x540))
        assertEquals(DeviceKind.OTHER, deviceKind(null))
    }
}
