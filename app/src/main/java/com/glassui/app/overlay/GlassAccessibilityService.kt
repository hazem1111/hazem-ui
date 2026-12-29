package com.glassui.app.overlay

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.glassui.app.R
import com.glassui.app.controls.ControlsState
import com.glassui.app.controls.QuickControls
import com.glassui.app.controls.QuickTile
import com.glassui.app.controls.ShizukuShell
import com.glassui.app.controls.TileResult
import com.glassui.app.notifications.GlassNotificationListener
import com.glassui.app.notifications.NotificationRepository
import com.glassui.app.notifications.ReplyActivity
import com.glassui.app.panel.Backdrop
import com.glassui.app.panel.PANEL_EXIT_MS
import com.glassui.app.panel.Panel
import com.glassui.app.panel.PanelEvent
import com.glassui.app.panel.PanelPage
import com.glassui.app.panel.PanelState
import com.glassui.app.status.StatusBar
import com.glassui.app.status.StatusModel
import com.glassui.app.status.StatusSource
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.Presets
import com.glassui.app.theme.ThemeStore
import com.glassui.app.theme.withWallpaper
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PullDistance = 20.dp

/** Owns the glass status bar and the glass panel. */
class GlassAccessibilityService : AccessibilityService() {
    private val store by lazy { ThemeStore.of(this) }
    private val controls by lazy { QuickControls(this, ShizukuShell(this)) }

    private var scope: CoroutineScope? = null
    private var bar: OverlayWindow? = null
    private var panel: OverlayWindow? = null
    private var sentinel: View? = null
    private var screenKey: Any? = null

    private val locked = MutableStateFlow(false)
    private val statusBarVisible = MutableStateFlow(true)
    private val enabled = MutableStateFlow(false)
    private val theme = MutableStateFlow(Presets.CLEAR)
    private val wallpaper = MutableStateFlow<Int?>(null)
    private val status = MutableStateFlow(StatusModel())
    private val controlsState = MutableStateFlow(ControlsState())
    private val backdrop = MutableStateFlow(Backdrop())
    private val panelShown = MutableStateFlow(false)

    /** Sliders send many values; only the newest matters. */
    private var brightness = Channel<Float>(Channel.CONFLATED)
    private var volume = Channel<Float>(Channel.CONFLATED)

    /** Until then the panel trusts the last tap, because the system takes a moment to follow it. */
    private var holdReadsUntil = 0L

    /** Android took the swipe that opened our panel, so its own panel is open or opening below ours. */
    private var systemPanelOpening = false

    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                locked.value = true
                OverlayState.page.value = null
            } else {
                refreshLocked()
            }
        }
    }

    private val wallpaperListener = WallpaperManager.OnColorsChangedListener { colors, which ->
        if (which and WallpaperManager.FLAG_SYSTEM != 0) wallpaper.value = colors?.primaryArgb()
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
        val wallpapers = getSystemService(WallpaperManager::class.java)
        wallpaper.value =
            runCatching { wallpapers.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryArgb() }.getOrNull()
        wallpapers.addOnColorsChangedListener(wallpaperListener, Handler(Looper.getMainLooper()))
        controls.start()
        refreshLocked()
        addSentinel()
        createWindows()
        observe(MainScope().also { scope = it })
        OverlayState.serviceRunning.value = true
    }

    private fun observe(scope: CoroutineScope) {
        brightness = Channel(Channel.CONFLATED)
        volume = Channel(Channel.CONFLATED)
        scope.launch { store.enabled.collect { enabled.value = it } }
        scope.launch {
            combine(store.theme, wallpaper) { theme, primary -> theme.withWallpaper(primary) }
                .collect { theme.value = it }
        }
        scope.launch { StatusSource(this@GlassAccessibilityService).status.collect { status.value = it } }
        scope.launch {
            combine(enabled, locked, statusBarVisible, ::shouldShowBar).distinctUntilChanged()
                .collect { if (it) bar?.show() else bar?.hide() }
        }
        scope.launch {
            combine(OverlayState.page, enabled, locked) { page, enabled, locked ->
                page != null && enabled && !locked
            }.distinctUntilChanged().collectLatest { if (it) openPanel() else closePanel() }
        }
        scope.launch {
            theme.collect {
                bar?.setBlur(blurPx(it))
                panel?.setBlur(blurPx(it))
            }
        }
        scope.launch(Dispatchers.IO) {
            brightness.consumeAsFlow().collect { value ->
                val result = controls.setBrightness(value)
                if (result is TileResult.OpenScreen) withContext(Dispatchers.Main) { openFirst(result) }
            }
        }
        scope.launch(Dispatchers.IO) { volume.consumeAsFlow().collect { controls.setVolume(it) } }
    }

    private suspend fun openPanel() {
        if (panel?.isShowing != true) {
            controlsState.value = withContext(Dispatchers.IO) { controls.read() }
            val systemBlurs = windowManager().isCrossWindowBlurEnabled
            backdrop.value = if (systemBlurs) Backdrop() else captureBackdrop(blurPx(theme.value))
            panel?.show()
            closeSystemPanel()
        }
        panelShown.value = true
        while (currentCoroutineContext().isActive) {
            delay(1_000)
            if (SystemClock.uptimeMillis() < holdReadsUntil) continue
            controlsState.value = withContext(Dispatchers.IO) { controls.read() }
        }
    }

    private suspend fun closePanel() {
        // The finger may have finished opening it after the first attempt.
        closeSystemPanel()
        systemPanelOpening = false
        panelShown.value = false
        if (panel?.isShowing == true) delay(PANEL_EXIT_MS.toLong())
        panel?.hide()
        backdrop.value = Backdrop()
    }

    private fun closeSystemPanel() {
        if (systemPanelOpening) performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
    }

    private fun createWindows() {
        val metrics = windowManager().currentWindowMetrics
        val insets = metrics.windowInsets
        val barHeight = barHeightPx(measuredBarHeight(), systemBarHeight())
        val navHeight = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom
        val density = resources.displayMetrics.density
        screenKey = currentScreenKey()
        bar = OverlayWindow(this, barHeight, focusable = false) {
            val theme by theme.collectAsState()
            val status by status.collectAsState()
            val groups by NotificationRepository.groups.collectAsState()
            GlassBar(
                theme,
                status,
                groups.mapNotNull { it.items.first().icon }.take(3),
                onTaken = {
                    systemPanelOpening = true
                    closeSystemPanel()
                },
            ) {
                // The bar may be leaving the screen, which also cancels a touch.
                if (shouldShowBar(enabled.value, locked.value, statusBarVisible.value)) OverlayState.page.value = it
            }
        }
        panel = OverlayWindow(
            this,
            metrics.bounds.height(),
            focusable = true,
            onDismissed = { OverlayState.page.value = null },
        ) {
            val theme by theme.collectAsState()
            val page by OverlayState.page.collectAsState()
            val lastPage = remember { arrayOf(PanelPage.CONTROLS) }
            page?.let { lastPage[0] = it }
            val shown by panelShown.collectAsState()
            val groups by NotificationRepository.groups.collectAsState()
            val actions by GlassNotificationListener.actions.collectAsState()
            val controls by controlsState.collectAsState()
            val status by status.collectAsState()
            val backdrop by backdrop.collectAsState()
            Panel(
                PanelState(lastPage[0], shown, groups, actions != null, controls, status, backdrop),
                theme,
                ::onPanelEvent,
                barHeight = (barHeight / density).dp,
                bottomInset = (navHeight / density).dp,
            )
        }
    }

    private fun onPanelEvent(event: PanelEvent) {
        val actions = GlassNotificationListener.actions.value
        when (event) {
            is PanelEvent.Press -> press(event.tile)
            is PanelEvent.LongPress -> openFirst(controls.screen(event.tile))
            is PanelEvent.Brightness -> {
                holdReads()
                controlsState.update { it.copy(brightness = event.fraction) }
                brightness.trySend(event.fraction)
            }
            is PanelEvent.Volume -> {
                holdReads()
                controlsState.update { it.copy(volume = event.fraction, mediaMuted = false) }
                volume.trySend(event.fraction)
            }
            PanelEvent.ToggleMute -> {
                controlsState.update { it.copy(mediaMuted = !it.mediaMuted) }
                controls.toggleMediaMute()
            }
            is PanelEvent.Open -> if (actions?.open(event.key) == true) close()
            is PanelEvent.Dismiss -> actions?.dismiss(event.key)
            is PanelEvent.Reply -> {
                close()
                startActivity(ReplyActivity.intent(this, event.key))
            }
            PanelEvent.ClearAll ->
                NotificationRepository.groups.value.flatMap { it.items }.forEach { actions?.dismiss(it.key) }
            is PanelEvent.ShowPage -> OverlayState.page.value = event.page
            PanelEvent.UseSamsung -> useSamsung()
            PanelEvent.Close -> close()
        }
    }

    private fun press(tile: QuickTile) {
        val scope = scope ?: return
        val isOn = tile in controlsState.value.active
        scope.launch {
            val result = withContext(Dispatchers.IO) { controls.press(tile, isOn) }
            when (result) {
                TileResult.Done -> {
                    holdReads()
                    controlsState.update { it.copy(active = if (isOn) it.active - tile else it.active + tile) }
                }
                is TileResult.OpenScreen -> openFirst(result)
                is TileResult.Global -> {
                    close()
                    // Lets the panel leave the screen first, so that a screenshot does not include it.
                    delay(PANEL_EXIT_MS + 250L)
                    performGlobalAction(result.action)
                }
            }
        }
    }

    private fun openFirst(screen: TileResult.OpenScreen) {
        close()
        val opened = screen.intents.any { intent ->
            runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        }
        if (!opened) Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show()
    }

    /** Removes everything we draw and opens Samsung's own panel. */
    private fun useSamsung() {
        val scope = scope ?: return
        val action = if (OverlayState.page.value == PanelPage.NOTIFICATIONS) GLOBAL_ACTION_NOTIFICATIONS
        else GLOBAL_ACTION_QUICK_SETTINGS
        close()
        Toast.makeText(this, R.string.samsung_ui_on, Toast.LENGTH_LONG).show()
        scope.launch {
            store.setEnabled(false)
            delay(PANEL_EXIT_MS + 100L)
            performGlobalAction(action)
        }
    }

    private fun close() {
        OverlayState.page.value = null
    }

    private fun holdReads() {
        holdReadsUntil = SystemClock.uptimeMillis() + 2_500
    }

    private fun blurPx(theme: GlassTheme) = (theme.blurDp * resources.displayMetrics.density).roundToInt()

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

    /** What the windows' sizes depend on. Other changes, such as dark mode, must not close the panel. */
    private fun currentScreenKey(): Any = listOf(
        Rect(windowManager().currentWindowMetrics.bounds),
        measuredBarHeight(),
        resources.configuration.densityDpi,
        resources.configuration.locales,
    )

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        rebuildIfScreenChanged()
    }

    private fun rebuildIfScreenChanged() {
        val running = scope ?: return
        if (currentScreenKey() == screenKey) return
        running.cancel()
        bar?.hide()
        panel?.hide()
        OverlayState.page.value = null
        panelShown.value = false
        createWindows()
        observe(MainScope().also { scope = it })
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (scope == null) return
        refreshLocked()
        closeSystemPanel() // Its window has just changed, so this is when it finished opening.
        addSentinel() // The permission may have been granted since the last event.
        rebuildIfScreenChanged() // After a restart the system bar appears later than this service.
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
        getSystemService(WallpaperManager::class.java).removeOnColorsChangedListener(wallpaperListener)
        controls.stop()
        backdrop.value = Backdrop()
        panelShown.value = false
        OverlayState.page.value = null
        OverlayState.serviceRunning.value = false
    }

    private fun measuredBarHeight(): Int = windowManager().currentWindowMetrics.windowInsets
        .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top

    @SuppressLint("DiscouragedApi", "InternalInsetResource") // The only source before the bar exists.
    private fun systemBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id != 0) resources.getDimensionPixelSize(id) else (28 * resources.displayMetrics.density).roundToInt()
    }

    private fun refreshLocked() {
        locked.value = getSystemService(KeyguardManager::class.java).isKeyguardLocked
    }

    /** The service's own window manager would lift every window into the accessibility layer. */
    private fun appWindowManager() = applicationContext.getSystemService(WindowManager::class.java)

    private fun windowManager() = getSystemService(WindowManager::class.java)
}

private fun WallpaperColors.primaryArgb() = primaryColor.toArgb()

/**
 * [onTaken] is called when Android moved the touch to its own status bar, which it does with every
 * quick swipe from the top. Its panel is then opening too, and the caller has to close it.
 */
@Composable
fun GlassBar(
    theme: GlassTheme,
    status: StatusModel,
    icons: List<Icon>,
    onTaken: () -> Unit = {},
    onPull: (PanelPage) -> Unit,
) {
    val pull by rememberUpdatedState(onPull)
    val taken by rememberUpdatedState(onTaken)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(theme.barArgb).copy(alpha = theme.barAlpha))
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = theme.shine * 0.18f), Color.Transparent)),
            )
            .pointerInput(theme.swapSides) {
                // Not detectVerticalDragGestures: that ignores a flick whose only movement comes with the release.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val page = pageForPull(down.position.x, size.width.toFloat(), theme.swapSides)
                    var opened = false
                    do {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        // Compose reports a cancelled touch as a release that is already consumed.
                        val takenBySystem = !change.pressed && change.isConsumed
                        val moved = change.position - down.position
                        val pulled = moved.y >= PullDistance.toPx() && moved.y > abs(moved.x)
                        if (takenBySystem) taken()
                        if (!opened && (pulled || takenBySystem)) {
                            opened = true
                            pull(page)
                        }
                    } while (change.pressed)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        StatusBar(status, theme.battery, icons = icons)
    }
}
