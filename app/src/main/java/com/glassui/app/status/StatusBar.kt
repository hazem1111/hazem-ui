package com.glassui.app.status

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.text.format.DateFormat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.glassui.app.icons.Glyph
import com.glassui.app.icons.GlyphIcon
import com.glassui.app.theme.BatteryStyle
import com.glassui.app.theme.ClockFont
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.NetStyle
import com.glassui.app.theme.accent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Charging = Color(0xFF5AD48A)
private val Low = Color(0xFFFF6B5E)
private val PillInk = Color(0xFF1B1F2E)

/** Clock and notification icons on one side, signal, Wi-Fi and battery on the other. */
@Composable
fun StatusBar(
    model: StatusModel,
    theme: GlassTheme,
    modifier: Modifier = Modifier,
    icons: List<Icon> = emptyList(),
    color: Color = Color.White,
    island: Modifier? = null,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density * theme.barScale, density.fontScale),
        LocalContentColor provides color,
    ) {
        Row(modifier.fillMaxWidth().padding(horizontal = 26.dp), verticalAlignment = Alignment.CenterVertically) {
            // Two equal halves keep the middle free for the camera.
            Half(Alignment.Start, island) { if (theme.clockAtEnd) Indicators(model, theme) else ClockSide(theme, icons) }
            Half(Alignment.End, island) { if (theme.clockAtEnd) ClockSide(theme, icons) else Indicators(model, theme) }
        }
    }
}

@Composable
private fun RowScope.Half(side: Alignment.Horizontal, island: Modifier?, content: @Composable () -> Unit) {
    val atStart = side == Alignment.Start
    Box(
        Modifier.weight(1f).padding(start = if (atStart) 0.dp else 22.dp, end = if (atStart) 22.dp else 0.dp),
        contentAlignment = if (atStart) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Row(
            if (island == null) Modifier else island.padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

@Composable
private fun ClockSide(theme: GlassTheme, icons: List<Icon>) {
    Text(
        currentTime(theme.clockFont), fontSize = 15.sp, maxLines = 1,
        fontWeight = when (theme.clockFont) {
            ClockFont.THIN -> FontWeight.Light
            ClockFont.REGULAR -> FontWeight.Medium
            ClockFont.BOLD, ClockFont.ARABIC -> FontWeight.Bold
        },
    )
    for (icon in icons) NotificationIcon(icon, LocalContentColor.current, 15.dp)
}

@Composable
private fun Indicators(model: StatusModel, theme: GlassTheme) {
    val color = LocalContentColor.current
    if (model.airplane) GlyphIcon(Glyph.AIRPLANE, color, 16.dp)
    else if (model.cellLevel != null) SignalIcon(model.cellLevel, theme.net, color)
    if (model.wifiLevel != null) WifiIcon(model.wifiLevel, theme.net, color)
    Battery(model, theme, color)
}

/** The time, kept up to date, in the phone's own 12 or 24 hour format. */
@Composable
fun currentTime(font: ClockFont): String {
    val context = LocalContext.current
    fun now(): String {
        val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
        val time = SimpleDateFormat(pattern, Locale.US).format(Date())
        return if (font != ClockFont.ARABIC) time
        else time.map { if (it.isDigit()) '\u0660' + (it - '0') else it }.joinToString("")
    }
    val time by produceState(now(), font) {
        value = now()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                value = now()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        context.registerReceiver(receiver, filter)
        awaitDispose { context.unregisterReceiver(receiver) }
    }
    return time
}

/** Draws an app's small icon in one colour; nothing if the app's resources cannot be read. */
@Composable
fun NotificationIcon(icon: Icon, color: Color, size: Dp) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, icon) {
        value = withContext(Dispatchers.IO) {
            runCatching { icon.loadDrawable(context)?.toBitmap(64, 64)?.asImageBitmap() }.getOrNull()
        }
    }
    image?.let { Image(it, null, Modifier.size(size), colorFilter = ColorFilter.tint(color)) }
}

private fun lit(color: Color, on: Boolean) = color.copy(alpha = if (on) 1f else 0.35f)

@Composable
fun SignalIcon(level: Int, style: NetStyle, color: Color) = Canvas(Modifier.size(17.dp, 14.dp)) {
    if (style == NetStyle.FAN) {
        val wedge = Path().apply {
            moveTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(wedge, lit(color, false))
        clipRect(right = size.width * level / 4f) { drawPath(wedge, color) }
        return@Canvas
    }
    val gap = size.width / 4
    for (i in 0..3) {
        val height = size.height * (0.28f + 0.24f * i)
        // Signal grows towards the same side in every language.
        val x = gap * (i + 0.5f)
        val ink = lit(color, i < level)
        fun line(width: Float) = drawLine(
            ink, Offset(x, size.height - gap * width / 2), Offset(x, size.height - height + gap * width / 2),
            strokeWidth = gap * width, cap = StrokeCap.Round,
        )
        when (style) {
            NetStyle.ARC -> line(0.45f)
            NetStyle.BAND -> drawRoundRect(
                ink, Offset(x - gap * 0.41f, size.height - height), Size(gap * 0.82f, height),
                CornerRadius(gap * 0.25f),
            )
            NetStyle.PIXEL -> drawRect(ink, Offset(x - gap * 0.36f, size.height - height), Size(gap * 0.72f, height))
            NetStyle.DOT -> drawCircle(ink, gap * (0.3f + 0.05f * i), Offset(x, size.height * (0.85f - 0.2f * i)))
            NetStyle.BOLD, NetStyle.FAN -> line(0.7f)
        }
    }
}

@Composable
fun WifiIcon(level: Int, style: NetStyle, color: Color) = Canvas(Modifier.size(18.dp, 14.dp)) {
    val center = Offset(size.width / 2, size.height * 0.9f)
    fun arc(radius: Float, on: Boolean, width: Float, cap: StrokeCap = StrokeCap.Round) = drawArc(
        lit(color, on), 225f, 90f, false, Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2),
        style = Stroke(size.height * width, cap = cap),
    )
    fun fan(radius: Float, ink: Color) = drawArc(
        ink, 225f, 90f, true, Offset(center.x - radius, size.height - radius), Size(radius * 2, radius * 2),
    )
    /** One of four rows, from the bottom up, on the studio's 24-unit grid. */
    fun rows(vararg rows: List<Offset>, draw: (Offset, Color) -> Unit) = rows.forEachIndexed { row, spots ->
        for (spot in spots) {
            draw(Offset(size.width * spot.x / 24, size.height * spot.y / 24), lit(color, level > row))
        }
    }
    when (style) {
        NetStyle.BOLD, NetStyle.ARC -> {
            val width = if (style == NetStyle.BOLD) 0.17f else 0.1f
            drawCircle(lit(color, level >= 1), size.height * (width * 0.72f), center)
            arc(size.height * 0.42f, level >= 2, width)
            arc(size.height * 0.78f, level >= 3, width)
        }
        NetStyle.BAND -> {
            drawArc(
                lit(color, level >= 1), 225f, 90f, true,
                Offset(center.x - size.height * 0.3f, center.y - size.height * 0.3f),
                Size(size.height * 0.6f, size.height * 0.6f),
            )
            arc(size.height * 0.5f, level >= 2, 0.22f, StrokeCap.Butt)
            arc(size.height * 0.8f, level >= 3, 0.22f, StrokeCap.Butt)
        }
        NetStyle.FAN -> {
            fan(size.height, lit(color, false))
            fan(size.height * level / 4f, color)
        }
        NetStyle.DOT -> rows(
            listOf(Offset(12f, 21f)), listOf(Offset(7.5f, 13f), Offset(16.5f, 13f)),
            listOf(Offset(3.2f, 4.5f), Offset(12f, 4.5f), Offset(20.8f, 4.5f)),
        ) { spot, ink -> drawCircle(ink, size.height * 0.12f, spot) }
        NetStyle.PIXEL -> rows(
            listOf(Offset(12f, 21.5f)), listOf(Offset(7f, 14.5f), Offset(12f, 11.5f), Offset(17f, 14.5f)),
            listOf(Offset(3f, 6f), Offset(7.5f, 3f), Offset(12f, 3f), Offset(16.5f, 3f), Offset(21f, 6f)),
        ) { spot, ink ->
            val side = size.height * 0.19f
            drawRect(ink, Offset(spot.x - side / 2, spot.y - side / 2), Size(side, side))
        }
    }
}

@Composable
fun Battery(model: StatusModel, theme: GlassTheme, color: Color) {
    val fill = batteryColour(model, theme, color)
    val part = model.batteryPercent / 100f
    when (theme.battery) {
        BatteryStyle.PILL -> Box(
            Modifier.size(32.dp, 18.dp).clip(RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(color.copy(alpha = 0.5f))
                drawRect(fill, size = Size(size.width * part, size.height))
            }
            BatteryNumber(model, PillInk, 12)
        }

        BatteryStyle.CAPSULE -> Box(
            Modifier.size(34.dp, 18.dp).clip(CircleShape).border(1.2.dp, color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // The fill stays faint so that the number is readable on both halves.
            Canvas(Modifier.fillMaxSize()) {
                drawRect(fill.copy(alpha = 0.35f), size = Size(size.width * part, size.height))
            }
            BatteryNumber(model, color, 11)
        }

        BatteryStyle.NUB -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp, 15.dp).clip(RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(color.copy(alpha = 0.5f))
                    drawRect(fill, size = Size(size.width * part, size.height))
                }
                BatteryNumber(model, PillInk, 11)
            }
            Box(
                Modifier.padding(start = 1.dp).size(2.dp, 6.dp)
                    .background(color.copy(alpha = 0.6f), RoundedCornerShape(1.dp)),
            )
        }

        BatteryStyle.SEGMENTS -> Row(
            Modifier.size(30.dp, 15.dp).border(1.4.dp, color, RoundedCornerShape(4.dp)).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
            for (i in 0..3) {
                val on = part > i / 4f
                Box(Modifier.weight(1f).fillMaxHeight().background(if (on) fill else color.copy(alpha = 0.2f)))
            }
        }

        BatteryStyle.FACE -> Canvas(Modifier.size(20.dp)) {
            val face = if (fill == color) Charging else fill
            drawCircle(face.copy(alpha = 0.45f))
            clipRect(top = size.height * (1 - part)) { drawCircle(face) }
            for (x in listOf(0.34f, 0.66f)) {
                drawCircle(PillInk, size.width * 0.075f, Offset(size.width * x, size.height * 0.4f))
            }
            // It stops smiling when the battery is low.
            val low = model.batteryPercent <= 15 && !model.charging
            drawArc(
                PillInk, if (low) 200f else 20f, 140f, false,
                Offset(size.width * 0.28f, size.height * if (low) 0.6f else 0.38f),
                Size(size.width * 0.44f, size.height * 0.38f),
                style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        BatteryStyle.NUMBER -> Text(
            "${model.batteryPercent}%", color = fill, fontSize = 14.sp, lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
        )

        BatteryStyle.CIRCLE -> Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(1.5.dp)) {
                val ring = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color.copy(alpha = 0.3f), style = ring)
                drawArc(fill, -90f, 360 * part, false, style = ring)
            }
            BatteryNumber(model, color, 9)
        }

        BatteryStyle.LIQUID -> Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            val phase = if (model.charging) wavePhase() else 0f
            Canvas(Modifier.fillMaxSize().padding(1.dp)) {
                val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset.Zero, size)) }
                clipPath(circle) {
                    val level = size.height * (1 - part)
                    val wave = Path().apply {
                        moveTo(0f, size.height)
                        for (step in 0..12) {
                            val x = size.width * step / 12
                            lineTo(x, level + sin(phase + step * PI.toFloat() / 6) * size.height * 0.05f)
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(wave, fill.copy(alpha = 0.75f))
                }
                drawPath(circle, color, style = Stroke(1.5.dp.toPx()))
            }
            // The number sits on the liquid once the battery is about half full.
            BatteryNumber(model, if (model.batteryPercent >= 45) PillInk else color, 9)
        }
    }
}

fun batteryColour(model: StatusModel, theme: GlassTheme, color: Color): Color = when {
    theme.batteryAccent -> theme.accent
    model.charging -> Charging
    model.batteryPercent <= 15 -> Low
    else -> color
}

@Composable
private fun wavePhase(): Float {
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, 2 * PI.toFloat(), infiniteRepeatable(tween(1_800, easing = LinearEasing)), label = "phase",
    )
    return phase
}

@Composable
private fun BatteryNumber(model: StatusModel, color: Color, size: Int) = Text(
    "${model.batteryPercent}", color = color, fontSize = size.sp, lineHeight = size.sp,
    fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
)
