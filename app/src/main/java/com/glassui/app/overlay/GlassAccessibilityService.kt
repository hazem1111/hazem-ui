package com.glassui.app.overlay

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Owns the glass status bar and the glass panel. */
class GlassAccessibilityService : AccessibilityService() {
    private var scope: CoroutineScope? = null
    private var bar: OverlayWindow? = null
    private var panel: OverlayWindow? = null
    private var sentinel: View? = null

    private val locked = MutableStateFlow(false)
    private val statusBarVisible = MutableStateFlow(true)

    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                locked.value = true
                OverlayState.panelOpen.value = false
            } else {
                refreshLocked()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        tearDown()
        registerReceiver(
            lockReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
        )
        refreshLocked()
        addSentinel()
        createWindows()
        observe(MainScope().also { scope = it })
        OverlayState.serviceRunning.value = true
    }

    private fun observe(scope: CoroutineScope) {
        val barShown = combine(OverlayState.enabled, locked, statusBarVisible, ::shouldShowBar)
        scope.launch {
            barShown.distinctUntilChanged().collect { if (it) bar?.show() else bar?.hide() }
        }
        scope.launch {
            combine(OverlayState.panelOpen, OverlayState.enabled, locked) { open, enabled, locked ->
                open && enabled && !locked
            }.distinctUntilChanged().collect { if (it) panel?.show() else panel?.hide() }
        }
        scope.launch {
            OverlayState.blurDp.collect { dp ->
                val px = (dp * resources.displayMetrics.density).roundToInt()
                bar?.setBlur(px)
                panel?.setBlur(px)
            }
        }
    }

    private fun createWindows() {
        val metrics = windowManager().currentWindowMetrics
        val barHeight = metrics.windowInsets
            .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        bar = OverlayWindow(this, barHeight, focusable = false) {
            TrialBar(onSwipeDown = { OverlayState.panelOpen.value = true })
        }
        panel = OverlayWindow(
            this,
            metrics.bounds.height(),
            focusable = true,
            onDismissed = { OverlayState.panelOpen.value = false },
        ) {
            TrialPanel(onClose = { OverlayState.panelOpen.value = false })
        }
    }

    /**
     * A one-pixel window that hears when a full-screen app shows or hides the system status bar.
     *
     * It must be an application overlay: Android reports status bar insets only to windows below
     * the status bar, and accessibility overlays sit above it. Without that permission the bar
     * simply stays visible in full-screen apps.
     */
    private fun addSentinel() {
        if (sentinel != null || !Settings.canDrawOverlays(this)) return
        val view = View(this)
        view.setOnApplyWindowInsetsListener { _, insets ->
            statusBarVisible.value = insets.isVisible(WindowInsets.Type.statusBars())
            insets
        }
        val params = WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            fitInsetsTypes = 0
            title = "GlassSentinel"
        }
        appWindowManager().addView(view, params)
        sentinel = view
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val running = scope ?: return
        running.cancel()
        bar?.hide()
        panel?.hide()
        createWindows()
        observe(MainScope().also { scope = it })
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (scope == null) return
        refreshLocked()
        addSentinel() // The permission may have been granted since the last event.
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        tearDown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        tearDown()
        super.onDestroy()
    }

    private fun tearDown() {
        val running = scope ?: return
        running.cancel()
        scope = null
        bar?.hide()
        panel?.hide()
        sentinel?.let { appWindowManager().removeView(it) }
        sentinel = null
        statusBarVisible.value = true
        unregisterReceiver(lockReceiver)
        OverlayState.panelOpen.value = false
        OverlayState.serviceRunning.value = false
    }

    private fun refreshLocked() {
        locked.value = getSystemService(KeyguardManager::class.java).isKeyguardLocked
    }

    /** The service's own window manager would lift every window into the accessibility layer. */
    private fun appWindowManager() = applicationContext.getSystemService(WindowManager::class.java)

    private fun windowManager() = getSystemService(WindowManager::class.java)
}
