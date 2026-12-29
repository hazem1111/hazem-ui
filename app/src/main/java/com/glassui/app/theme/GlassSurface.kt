package com.glassui.app.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val GlassTheme.tint get() = Color(tintArgb)
val GlassTheme.accent get() = Color(accentArgb)

/** Ink that stays readable on a solid [argb] fill. */
fun inkOn(argb: Long): Color = if (luma(argb) > 0.5f) Color(0xFF2B2B35) else Color.White

/** A sheet of glass: tint, light falling from above, and a bright edge. The blur is behind the window. */
fun Modifier.glass(theme: GlassTheme, shape: Shape): Modifier = this
    .clip(shape)
    .background(theme.tint.copy(alpha = theme.tintAlpha))
    .background(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = theme.shine * 0.22f),
            1f to Color.Transparent,
        ),
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = theme.shine * 0.85f),
            1f to Color.White.copy(alpha = theme.shine * 0.25f),
        ),
        shape,
    )
