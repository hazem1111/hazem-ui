package com.glassui.app.controls

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private class FakeShell(val isReady: Boolean, val works: Boolean = true) : Shell {
    val calls = mutableListOf<Pair<ShellToggle, Boolean>>()
    override fun ready() = isReady
    override suspend fun set(toggle: ShellToggle, on: Boolean): Boolean {
        calls += toggle to on
        return works
    }
}

@RunWith(RobolectricTestRunner::class)
class QuickControlsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun press(tile: QuickTile, shell: Shell, on: Boolean = false) =
        runBlocking { QuickControls(context, shell).press(tile, isOn = on) }

    private fun firstAction(result: TileResult) = (result as TileResult.OpenScreen).intents.first().action

    @Test
    fun wifiUsesShellWhenReady() {
        val shell = FakeShell(isReady = true)
        assertEquals(TileResult.Done, press(QuickTile.WIFI, shell))
        assertEquals(listOf(ShellToggle.WIFI to true), shell.calls)
        assertEquals(listOf("svc", "wifi", "enable"), ShellToggle.WIFI.command(true))
    }

    @Test
    fun wifiOpensPanelWhenShizukuIsNotRunning() {
        val shell = FakeShell(isReady = false)
        assertEquals(Settings.Panel.ACTION_WIFI, firstAction(press(QuickTile.WIFI, shell)))
        assertTrue(shell.calls.isEmpty())
    }

    @Test
    fun wifiOpensPanelWhenCommandFails() {
        val shell = FakeShell(isReady = true, works = false)
        assertEquals(Settings.Panel.ACTION_WIFI, firstAction(press(QuickTile.WIFI, shell)))
    }

    @Test
    fun bluetoothFallsBackToSettings() = assertEquals(
        Settings.ACTION_BLUETOOTH_SETTINGS,
        firstAction(press(QuickTile.BLUETOOTH, FakeShell(false))),
    )

    @Test
    fun everyTileDoesSomethingWithoutShizuku() {
        for (tile in listOf(QuickTile.WIFI, QuickTile.BLUETOOTH) + QuickTile.all) {
            val result = press(tile, FakeShell(false))
            if (result is TileResult.OpenScreen) assertTrue("$tile", result.intents.isNotEmpty())
        }
    }

    @Test
    fun rotationTogglesOnlyWithPermission() {
        val resolver = context.contentResolver
        fun rotates() = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, -1)
        assertEquals(TileResult.Done, press(QuickTile.ROTATION, FakeShell(false), on = false))
        assertEquals(0, rotates())

        shadowOf(context.getSystemService(AppOpsManager::class.java)).setMode(
            AppOpsManager.OPSTR_WRITE_SETTINGS, Process.myUid(), context.packageName, AppOpsManager.MODE_ERRORED,
        )
        assertEquals(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            firstAction(press(QuickTile.ROTATION, FakeShell(false), on = true)),
        )
        assertEquals(0, rotates())
    }

    @Test
    fun brightnessIsClamped() {
        assertEquals(1, brightnessValue(-1f))
        assertEquals(255, brightnessValue(2f))
        for (v in 1..255) assertEquals(v.toFloat(), brightnessValue(brightnessFraction(v)).toFloat(), 1f)
    }
}
