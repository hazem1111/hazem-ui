package com.glassui.app.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

private val LineStyle = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Decorative: the control that holds it carries the spoken label. */
@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp, modifier: Modifier = Modifier) {
    val paths = remember(glyph) {
        glyph.parts.map { part ->
            part to PathParser().parsePathString(part.path).toPath().apply { fillType = PathFillType.EvenOdd }
        }
    }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            for ((part, path) in paths) {
                drawPath(path, color, alpha = part.alpha, style = if (part.filled) Fill else LineStyle)
            }
        }
    }
}
