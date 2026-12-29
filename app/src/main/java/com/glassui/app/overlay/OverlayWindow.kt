package com.glassui.app.overlay

import android.accessibilityservice.AccessibilityService
import android.app.Dialog
import android.view.Gravity
import android.view.WindowManager
import android.window.OnBackInvokedDispatcher
import android.view.WindowManager.LayoutParams
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.glassui.app.R

/**
 * A Compose window drawn above the system UI.
 *
 * It is a [Dialog] because only a real window can blur just the area behind itself
 * (`Window.setBackgroundBlurRadius`); a plain `WindowManager.addView` can only blur the whole screen.
 */
class OverlayWindow(
    private val service: AccessibilityService,
    private val heightPx: Int,
    private val focusable: Boolean,
    private val onDismissed: () -> Unit = {},
    /** Returns true when the back gesture was used for something inside the window. */
    private val onBack: () -> Boolean = { false },
    private val content: @Composable () -> Unit,
) {
    private var dialog: Dialog? = null
    private var owner: Owner? = null
    private var blurPx = 0

    val isShowing: Boolean get() = dialog != null

    fun show() {
        if (dialog != null) return
        val newOwner = Owner()
        val newDialog = Dialog(service, R.style.Theme_Overlay_Glass)
        val window = checkNotNull(newDialog.window)

        window.decorView.setViewTreeLifecycleOwner(newOwner)
        window.decorView.setViewTreeSavedStateRegistryOwner(newOwner)
        newDialog.setContentView(ComposeView(newDialog.context).apply { setContent(content) })
        // Everything below must follow setContentView: building the decor view resets the size of a
        // floating window, and blur cannot be set before the decor view exists.
        window.setType(LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
        window.setGravity(Gravity.TOP)
        window.setLayout(LayoutParams.MATCH_PARENT, heightPx)
        window.addFlags(LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        if (!focusable) {
            window.addFlags(LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL)
        }
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            fitInsetsTypes = 0
            title = if (focusable) "GlassPanel" else "GlassBar"
        }
        window.setBackgroundBlurRadius(blurPx)
        newDialog.onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY) {
            if (!onBack()) newDialog.cancel()
        }
        newDialog.setOnCancelListener {
            release()
            onDismissed()
        }

        dialog = newDialog
        owner = newOwner
        newOwner.moveTo(Lifecycle.State.RESUMED)
        try {
            newDialog.show()
        } catch (e: WindowManager.BadTokenException) {
            // The service was disconnected between the request and the call.
            release()
            onDismissed()
        }
    }

    fun hide() {
        val current = dialog ?: return
        release()
        current.dismiss()
    }

    /** Blurs what is behind this window only. 0 turns the blur off. */
    fun setBlur(radiusPx: Int) {
        blurPx = radiusPx
        dialog?.window?.setBackgroundBlurRadius(radiusPx)
    }

    private fun release() {
        owner?.moveTo(Lifecycle.State.DESTROYED)
        owner = null
        dialog = null
    }

    private class Owner : SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)

        init {
            controller.performRestore(null)
        }

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

        fun moveTo(state: Lifecycle.State) {
            registry.currentState = state
        }
    }
}
