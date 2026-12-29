package com.glassui.app.overlay

import android.graphics.Rect
import android.graphics.drawable.Icon
import android.view.DisplayCutout
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.glassui.app.panel.PanelPage
import com.glassui.app.status.StatusBar
import com.glassui.app.status.StatusModel
import com.glassui.app.status.batteryColour
import com.glassui.app.theme.BarShape
import com.glassui.app.theme.CameraStyle
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.accent
import kotlin.math.abs

private val PullDistance = 20.dp

/** Where the camera hole is. Android's rectangle may reach up to the screen edge, so its lower end counts. */
fun cameraHole(cutout: DisplayCutout): Rect? {
    val area = cutout.boundingRectTop.takeUnless { it.isEmpty } ?: return null
    val side = minOf(area.width(), area.height())
    return Rect(area.centerX() - side / 2, area.bottom - side, area.centerX() + side / 2, area.bottom)
}

private fun DrawScope.cameraRing(theme: GlassTheme, camera: Rect, level: Color, part: Float) {
    val center = Offset(camera.exactCenterX(), camera.exactCenterY())
    val radius = camera.width() / 2f + 2.dp.toPx()
    when (theme.camera) {
        CameraStyle.NONE -> Unit
        CameraStyle.BATTERY -> {
            val ring = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = 0.25f), radius, center, style = ring)
            drawArc(
                level, -90f, 360 * part, false, Offset(center.x - radius, center.y - radius),
                Size(radius * 2, radius * 2), style = ring,
            )
        }
        CameraStyle.GLOW -> drawCircle(
            Brush.radialGradient(
                0f to theme.accent, 0.55f to theme.accent.copy(alpha = 0.8f), 1f to Color.Transparent,
                center = center, radius = radius * 1.9f,
            ),
            radius * 1.9f, center,
        )
    }
}

/**
 * [onTaken] is called when Android moved the touch to its own status bar, which it does with every
 * quick swipe from the top. Its panel is then opening too, and the caller has to close it.
 */
@Composable
fun GlassBar(
    theme: GlassTheme,
    status: StatusModel,
    icons: List<Icon>,
    camera: Rect? = null,
    onTaken: () -> Unit = {},
    onPull: (PanelPage) -> Unit,
) {
    val pull by rememberUpdatedState(onPull)
    val taken by rememberUpdatedState(onTaken)
    val fill = Modifier
        .background(Color(theme.barArgb).copy(alpha = theme.barAlpha))
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = theme.shine * 0.18f), Color.Transparent)))
    val islands = theme.barShape == BarShape.ISLANDS
    val level = batteryColour(status, theme, Color(0xFF5FAE7C))
    Box(
        Modifier
            .fillMaxSize()
            .then(if (islands) Modifier else fill)
            .drawBehind {
                if (theme.barShape == BarShape.LINE) {
                    val line = 2.dp.toPx()
                    drawRect(theme.accent, Offset(0f, size.height - line), Size(size.width, line))
                }
                if (camera != null) cameraRing(theme, camera, level, status.batteryPercent / 100f)
            }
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
        StatusBar(
            status, theme, icons = icons,
            island = if (islands) Modifier.clip(CircleShape).then(fill) else null,
        )
    }
}
