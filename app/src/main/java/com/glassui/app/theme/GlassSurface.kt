package com.glassui.app.theme

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.glassui.app.icons.GlyphLook
import kotlin.random.Random

val GlassTheme.tint get() = Color(tintArgb)
val GlassTheme.accent get() = Color(accentArgb)

/** Ink that stays readable on a solid [argb] fill. */
fun inkOn(argb: Long): Color = if (luma(argb) > 0.5f) Color(0xFF2B2B35) else Color.White

val TileShape.shape: Shape
    get() = when (this) {
        TileShape.CIRCLE -> CircleShape
        TileShape.SQUIRCLE -> RoundedCornerShape(34)
        TileShape.SQUARE -> RoundedCornerShape(12)
        TileShape.LEAF -> RoundedCornerShape(50, 50, 10, 50)
    }

val GlassTheme.glyphLook get() = GlyphLook(iconStyle, lineWidth, accent)

private const val GRAIN_SIZE = 96

/** A small tile of faint specks, repeated over the glass. */
private val grain by lazy {
    val random = Random(7)
    val pixels = IntArray(GRAIN_SIZE * GRAIN_SIZE) { (random.nextInt(70) shl 24) or 0xFFFFFF }
    val bitmap = Bitmap.createBitmap(pixels, GRAIN_SIZE, GRAIN_SIZE, Bitmap.Config.ARGB_8888)
    ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

private val iris = Brush.linearGradient(
    listOf(0x55FF8FB8, 0x44FFE08A, 0x558AF0CC, 0x5586B6FF, 0x55D79CFF).map { Color(it) },
)

private fun Modifier.texture(texture: Texture): Modifier = when (texture) {
    Texture.SMOOTH -> this
    Texture.GRAIN -> background(grain)
    Texture.IRIS -> background(iris)
    Texture.RIB -> drawBehind {
        drawRect(
            Brush.horizontalGradient(
                0f to Color.White.copy(alpha = 0.20f), 0.3f to Color.White.copy(alpha = 0.05f),
                0.75f to Color.Black.copy(alpha = 0.10f), 1f to Color.Transparent,
                startX = 0f, endX = 9.dp.toPx(), tileMode = TileMode.Repeated,
            ),
        )
    }
}

/** A sheet of glass: tint, light falling from above, and a bright edge. The blur is behind the window. */
fun Modifier.glass(theme: GlassTheme, shape: Shape): Modifier = this
    .clip(shape)
    .background(theme.tint.copy(alpha = theme.tintAlpha))
    .texture(theme.texture)
    .background(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = theme.shine * 0.22f),
            1f to Color.Transparent,
        ),
    )
    .then(
        when (theme.edge) {
            EdgeStyle.PLAIN -> Modifier.border(1.dp, edgeLight(theme.shine), shape)
            EdgeStyle.LIQUID ->
                Modifier.border(4.dp, edgeLight(theme.shine * 0.35f), shape).border(1.5.dp, edgeLight(1f), shape)
            EdgeStyle.NEON ->
                Modifier.border(5.dp, theme.accent.copy(alpha = 0.18f), shape)
                    .border(1.5.dp, theme.accent.copy(alpha = 0.9f), shape)
        },
    )

private fun edgeLight(shine: Float) = Brush.verticalGradient(
    0f to Color.White.copy(alpha = shine * 0.85f),
    1f to Color.White.copy(alpha = shine * 0.25f),
)
