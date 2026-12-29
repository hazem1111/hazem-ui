package com.glassui.app.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.glassui.app.theme.EnterStyle
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.PressStyle
import com.glassui.app.theme.accent
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Tells the parts of a page when and how to appear. */
data class Entrance(val style: EnterStyle = EnterStyle.TOGETHER, val speed: Float = 1f, val shown: Boolean = true)

val LocalEntrance = staticCompositionLocalOf { Entrance() }

private const val STAGGER_MS = 45

/** Items further down than this are normally off the screen, so they appear without waiting. */
private const val LAST_STAGGERED = 7

/** Brings an item in after the [index] items before it. */
@Composable
fun Modifier.entering(index: Int): Modifier {
    val (style, speed, shown) = LocalEntrance.current
    val still = style == EnterStyle.TOGETHER || index > LAST_STAGGERED
    val progress = remember(style) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(shown, style, speed) {
        if (still || !shown) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween((380 / speed).toInt(), (index * STAGGER_MS / speed).toInt(), EaseOutBack))
    }
    if (still) return this
    return graphicsLayer {
        val left = 1f - progress.value
        alpha = progress.value.coerceIn(0f, 1f)
        if (style == EnterStyle.SIDE) translationX = left * 90.dp.toPx() else translationY = -left * 28.dp.toPx()
    }
}

/** Pours the panel out of the camera: a growing oval that starts at the top centre. */
fun Modifier.pouring(progress: () -> Float): Modifier = drawWithContent {
    val part = progress().coerceIn(0f, 1f)
    if (part == 1f) {
        drawContent()
        return@drawWithContent
    }
    val halfWidth = size.width * (0.3f + 0.6f * part)
    val halfHeight = size.height * 1.45f * part
    val oval = Path().apply {
        addOval(Rect(center.x - halfWidth, -halfHeight, center.x + halfWidth, halfHeight))
    }
    clipPath(oval) { this@drawWithContent.drawContent() }
}

/** What a button does while it is touched. The glow is drawn outside its [shape], the sheen inside. */
@Composable
fun Modifier.pressing(touch: InteractionSource, theme: GlassTheme, shape: Shape): Modifier {
    if (theme.press == PressStyle.SQUASH) {
        val pressed by touch.collectIsPressedAsState()
        val scale by animateFloatAsState(if (pressed) 0.86f else 1f, spring(dampingRatio = 0.45f), label = "press")
        return scale(scale)
    }
    val progress = remember { Animatable(1f) }
    // It plays to the end even after a very short tap.
    LaunchedEffect(touch, theme.speed) {
        var running: Job? = null
        touch.interactions.collect {
            if (it is PressInteraction.Press) {
                running?.cancel()
                running = launch {
                    progress.snapTo(0f)
                    progress.animateTo(1f, tween((620 / theme.speed).toInt()))
                }
            }
        }
    }
    if (theme.press == PressStyle.GLOW) return drawBehind {
        val strength = sin(progress.value * PI.toFloat())
        if (strength <= 0.01f) return@drawBehind
        val radius = size.maxDimension * 0.85f
        drawCircle(
            Brush.radialGradient(
                listOf(theme.accent.copy(alpha = strength * 0.9f), Color.Transparent), radius = radius,
            ),
            radius,
        )
    }
    return clip(shape).drawWithContent {
        drawContent()
        if (progress.value >= 1f) return@drawWithContent
        val x = size.width * (progress.value * 2.4f - 0.7f)
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.65f), Color.Transparent),
                Offset(x - size.width * 0.3f, 0f), Offset(x + size.width * 0.3f, size.height * 0.4f),
            ),
        )
    }
}
