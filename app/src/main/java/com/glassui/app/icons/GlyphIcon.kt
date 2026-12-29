package com.glassui.app.icons

import android.graphics.ComposePathEffect
import android.graphics.CornerPathEffect
import android.graphics.DiscretePathEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toComposePathEffect
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.glassui.app.theme.IconStyle

/** How icons are drawn. [gradientEnd] is the second colour of [IconStyle.GRADIENT]; null draws one colour. */
data class GlyphLook(
    val style: IconStyle = IconStyle.SOFT,
    val lineWidth: Float = 2.2f,
    val gradientEnd: Color? = null,
)

/** The outlined Wi-Fi arcs have nothing to fill, so the filled style uses a solid fan. */
private val WifiFan = listOf(GlyphPart("M12 21L1 8a17 17 0 0 1 22 0z", filled = true))

/** Their lines are inside an area, so filling it would hide them. */
private val LinesInside = setOf(Glyph.CALCULATOR, Glyph.MODES)

/** Decorative: the control that holds it carries the spoken label. */
@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier, look: GlyphLook = GlyphLook()) {
    val paths = remember(glyph, look.style) {
        val parts = when {
            look.style == IconStyle.SOFT -> glyph.soft
            look.style == IconStyle.FILL && glyph == Glyph.WIFI -> WifiFan
            look.style in listOf(IconStyle.FILL, IconStyle.COLOR) && glyph in LinesInside -> glyph.soft
            else -> glyph.line
        }
        parts.map { part ->
            part to PathParser().parsePathString(part.path).toPath().apply { fillType = PathFillType.EvenOdd }
        }
    }
    val stroke = remember(look.style, look.lineWidth) {
        val sharp = look.style == IconStyle.SHARP
        Stroke(
            look.lineWidth,
            cap = if (sharp) StrokeCap.Square else StrokeCap.Round,
            join = if (sharp) StrokeJoin.Miter else StrokeJoin.Round,
            // Breaks each line into slightly misplaced pieces, then rounds the joints.
            pathEffect = if (look.style != IconStyle.HAND) null
            else ComposePathEffect(CornerPathEffect(3f), DiscretePathEffect(3f, 0.7f)).toComposePathEffect(),
        )
    }
    val brush = remember(look, color) {
        if (look.style == IconStyle.GRADIENT && look.gradientEnd != null) {
            Brush.linearGradient(listOf(color, look.gradientEnd), Offset(3f, 3f), Offset(21f, 21f))
        } else SolidColor(color)
    }
    val areaAlpha = when (look.style) {
        IconStyle.FILL, IconStyle.COLOR -> 1f
        IconStyle.DUO, IconStyle.GRADIENT -> 0.35f
        else -> 0f
    }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            for ((part, path) in paths) {
                if (part.area && areaAlpha > 0f) drawPath(path, brush, alpha = areaAlpha, style = Fill)
                drawPath(path, brush, alpha = part.alpha, style = if (part.filled) Fill else stroke)
            }
        }
    }
}
