package com.glassui.app.overlay

import kotlinx.coroutines.flow.MutableStateFlow

/** Whether our status bar should currently cover the system one. */
fun shouldShowBar(enabled: Boolean, locked: Boolean, statusBarVisible: Boolean): Boolean =
    enabled && !locked && statusBarVisible

/** State shared between the app's screens and the overlay service, which run in one process. */
object OverlayState {
    val enabled = MutableStateFlow(true)
    val panelOpen = MutableStateFlow(false)
    val serviceRunning = MutableStateFlow(false)

    // Trial controls for measuring the device; replaced by the saved theme.
    val barAlpha = MutableStateFlow(0.55f)
    val blurDp = MutableStateFlow(40f)
}
