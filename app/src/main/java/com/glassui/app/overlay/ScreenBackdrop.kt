package com.glassui.app.overlay

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.view.Display
import androidx.compose.ui.graphics.asImageBitmap
import com.glassui.app.panel.Backdrop
import com.glassui.app.theme.averageLuma
import com.glassui.app.theme.boxBlur
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** The blur hides detail anyway, so working on a small picture costs nothing and is much faster. */
private const val SHRINK = 10

/** The panel waits for the picture, so this is also the longest delay before it opens. */
private const val CAPTURE_TIMEOUT_MS = 1_000L

/**
 * A blurred picture of the screen, for phones where the system does not allow window blur.
 *
 * It is taken once when the panel opens, and only the blurred result is kept, in memory. Returns an
 * empty backdrop when the system refuses, and the panel then draws a darker sheet.
 */
suspend fun AccessibilityService.captureBackdrop(blurPx: Int): Backdrop =
    withTimeoutOrNull(CAPTURE_TIMEOUT_MS) {
        val small = takeSmallScreenshot() ?: return@withTimeoutOrNull null
        withContext(Dispatchers.Default) {
            val width = small.width
            val height = small.height
            val pixels = IntArray(width * height)
            small.getPixels(pixels, 0, width, 0, 0, width, height)
            small.recycle()
            // Three box passes of radius r look like one Gaussian of about the same radius.
            val blurred = boxBlur(pixels, width, height, (blurPx / SHRINK.toFloat() / 1.5f).roundToInt())
            Backdrop(
                Bitmap.createBitmap(blurred, width, height, Bitmap.Config.ARGB_8888).asImageBitmap(),
                averageLuma(blurred),
            )
        }
    } ?: Backdrop(blurred = false)

private suspend fun AccessibilityService.takeSmallScreenshot(): Bitmap? =
    suspendCancellableCoroutine { waiting ->
        val callback = object : AccessibilityService.TakeScreenshotCallback {
            override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                val small = result.hardwareBuffer.use { buffer ->
                    runCatching {
                        val hardware = checkNotNull(Bitmap.wrapHardwareBuffer(buffer, result.colorSpace))
                        val full = hardware.copy(Bitmap.Config.ARGB_8888, false)
                        hardware.recycle()
                        Bitmap.createScaledBitmap(
                            full, (full.width / SHRINK).coerceAtLeast(1), (full.height / SHRINK).coerceAtLeast(1), true,
                        ).also { if (it !== full) full.recycle() }
                    }.getOrNull()
                }
                waiting.resume(small)
            }

            override fun onFailure(errorCode: Int) = waiting.resume(null)
        }
        runCatching { takeScreenshot(Display.DEFAULT_DISPLAY, Dispatchers.Default.asExecutor(), callback) }
            .onFailure { waiting.resume(null) }
    }
