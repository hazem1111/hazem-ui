package com.glassui.app.overlay

import com.glassui.app.panel.PanelPage
import kotlinx.coroutines.flow.MutableStateFlow

/** Whether our status bar should currently cover the system one. */
fun shouldShowBar(enabled: Boolean, locked: Boolean, statusBarVisible: Boolean): Boolean =
    enabled && !locked && statusBarVisible

/** Which page a pull from the bar opens. The right half opens the icons unless the sides are swapped. */
fun pageForPull(x: Float, width: Float, swapSides: Boolean): PanelPage =
    if ((x > width / 2) != swapSides) PanelPage.CONTROLS else PanelPage.NOTIFICATIONS

fun barHeightPx(measured: Int, systemDefault: Int): Int = if (measured > 0) measured else systemDefault

/** State shared between the app's screens and the overlay service, which run in one process. */
object OverlayState {
    /** The open panel page, or null when the panel is closed. */
    val page = MutableStateFlow<PanelPage?>(null)
    val serviceRunning = MutableStateFlow(false)
}
