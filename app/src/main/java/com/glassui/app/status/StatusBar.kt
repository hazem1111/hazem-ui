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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.glassui.app.icons.Glyph
import com.glassui.app.icons.GlyphIcon
import com.glassui.app.theme.BatteryStyle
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
    battery: BatteryStyle,
    modifier: Modifier = Modifier,
    icons: List<Icon> = emptyList(),
    color: Color = Color.White,
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 26.dp), verticalAlignment = Alignment.CenterVertically) {
        // Two equal halves keep the middle free for the camera.
        Row(
            Modifier.weight(1f).padding(end = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(currentTime(), color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.width(2.dp))
            for (icon in icons) NotificationIcon(icon, color, 15.dp)
        }
        Row(
            Modifier.weight(1f).padding(start = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (model.airplane) GlyphIcon(Glyph.AIRPLANE, color, 16.dp)
            else if (model.cellLevel != null) SignalBars(model.cellLevel, color)
            if (model.wifiLevel != null) WifiFan(model.wifiLevel, color)
            Battery(model, battery, color)
        }
    }
}

@Composable
private fun currentTime(): String {
    val context = LocalContext.current
    fun now(): String {
        val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
        return SimpleDateFormat(pattern, Locale.US).format(Date())
    }
    val time by produceState(now()) {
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

@Composable
private fun SignalBars(level: Int, color: Color) = Canvas(Modifier.size(17.dp, 14.dp)) {
    val gap = size.width / 4
    for (i in 0..3) {
        val height = size.height * (0.28f + 0.24f * i)
        // Signal grows towards the same side in every language.
        val x = gap * (i + 0.5f)
        drawLine(
            color.copy(alpha = if (i < level) 1f else 0.35f),
            Offset(x, size.height - gap * 0.35f),
            Offset(x, size.height - height + gap * 0.35f),
            strokeWidth = gap * 0.7f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun WifiFan(level: Int, color: Color) = Canvas(Modifier.size(18.dp, 14.dp)) {
    val center = Offset(size.width / 2, size.height * 0.9f)
    fun ink(on: Boolean) = color.copy(alpha = if (on) 1f else 0.35f)
    val stroke = Stroke(size.height * 0.17f, cap = StrokeCap.Round)
    fun arc(radius: Float, on: Boolean) = drawArc(
        ink(on), 225f, 90f, false,
        topLeft = Offset(center.x - radius, center.y - radius), size = Size(radius * 2, radius * 2), style = stroke,
    )
    drawCircle(ink(level >= 1), size.height * 0.12f, center)
    arc(size.height * 0.42f, level >= 2)
    arc(size.height * 0.78f, level >= 3)
}

@Composable
private fun Battery(model: StatusModel, style: BatteryStyle, color: Color) {
    val fill = when {
        model.charging -> Charging
        model.batteryPercent <= 15 -> Low
        else -> color
    }
    val part = model.batteryPercent / 100f
    when (style) {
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
