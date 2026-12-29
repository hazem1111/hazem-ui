package com.glassui.app.studio

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.glassui.app.R
import com.glassui.app.controls.ControlsState
import com.glassui.app.controls.QuickTile
import com.glassui.app.panel.Backdrop
import com.glassui.app.panel.Panel
import com.glassui.app.panel.PanelEvent
import com.glassui.app.panel.PanelPage
import com.glassui.app.panel.PanelState
import com.glassui.app.status.StatusModel
import com.glassui.app.theme.BatteryStyle
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.MAX_BLUR_DP
import com.glassui.app.theme.MAX_CORNER_DP
import com.glassui.app.theme.MIN_BAR_ALPHA
import com.glassui.app.theme.Presets
import kotlin.math.roundToInt

private val GlassColours = listOf(0xFFFFFFFF, 0xFF0B0F1A, 0xFF6A2BFF, 0xFF1F6FEB, 0xFF12806A, 0xFFB3476B, 0xFF9A6A1E)
private val AccentColours = listOf(0xFFFFFFFF, 0xFF45F0DF, 0xFF5AA9FF, 0xFFFFCF5A, 0xFFFF7BB0, 0xFF7BE08A, 0xFFFF8A5C)

private val PresetNames = mapOf(
    Presets.CLEAR to R.string.preset_clear, Presets.FROST to R.string.preset_frost,
    Presets.DARK to R.string.preset_dark, Presets.NEON to R.string.preset_neon,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(theme: GlassTheme, onChange: (GlassTheme) -> Unit) {
    fun edit(new: GlassTheme) = onChange(new.copy(id = "custom"))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.look_title), style = MaterialTheme.typography.titleLarge)
        Preview(theme)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((preset, name) in PresetNames) {
                FilterChip(theme.id == preset.id, { onChange(preset) }, { Text(stringResource(name)) })
            }
        }
        Setting(R.string.theme_blur, theme.blurDp.toFloat(), 0f..MAX_BLUR_DP.toFloat(), "") {
            edit(theme.copy(blurDp = it.roundToInt()))
        }
        Setting(R.string.theme_tint, theme.tintAlpha * 100, 0f..90f) { edit(theme.copy(tintAlpha = it / 100)) }
        Setting(R.string.theme_shine, theme.shine * 100, 0f..100f) { edit(theme.copy(shine = it / 100)) }
        Setting(R.string.theme_corners, theme.cornerDp.toFloat(), 0f..MAX_CORNER_DP.toFloat(), "") {
            edit(theme.copy(cornerDp = it.roundToInt()))
        }
        Setting(R.string.theme_bar, theme.barAlpha * 100, MIN_BAR_ALPHA * 100..100f) {
            edit(theme.copy(barAlpha = it / 100))
        }
        Swatches(R.string.theme_color, GlassColours, theme.tintArgb) { edit(theme.copy(tintArgb = it)) }
        Swatches(R.string.theme_accent, AccentColours, theme.accentArgb) { edit(theme.copy(accentArgb = it)) }
        Text(stringResource(R.string.theme_battery))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (style in BatteryStyle.entries) {
                val name = when (style) {
                    BatteryStyle.PILL -> R.string.battery_pill
                    BatteryStyle.CIRCLE -> R.string.battery_circle
                    BatteryStyle.LIQUID -> R.string.battery_liquid
                }
                FilterChip(theme.battery == style, { edit(theme.copy(battery = style)) }, { Text(stringResource(name)) })
            }
        }
        Toggle(R.string.theme_wallpaper, theme.followWallpaper) { edit(theme.copy(followWallpaper = it)) }
        Toggle(R.string.theme_swap, theme.swapSides) { edit(theme.copy(swapSides = it)) }
    }
}

/** The real panel with sample data. Only changing page works here. */
@Composable
private fun Preview(theme: GlassTheme) {
    var page by remember { mutableStateOf(PanelPage.CONTROLS) }
    Box(
        Modifier.fillMaxWidth().height(520.dp).clip(RoundedCornerShape(27.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3F3A97), Color(0xFF8A4B8F), Color(0xFF0B0A26)))),
    ) {
        Panel(
            PanelState(
                page = page,
                controls = ControlsState(
                    setOf(QuickTile.WIFI, QuickTile.BLUETOOTH, QuickTile.DATA, QuickTile.LOCATION), 0.6f, 0.45f,
                ),
                status = StatusModel(78, false, 4, 3),
                backdrop = Backdrop(luma = 0.33f),
            ),
            theme,
            { if (it is PanelEvent.ShowPage) page = it.page },
        )
    }
}

@Composable
private fun Setting(
    @StringRes label: Int, value: Float, range: ClosedFloatingPointRange<Float>, unit: String = "%",
    onChange: (Float) -> Unit,
) = Column {
    val name = stringResource(label)
    Text("$name: ${value.roundToInt()}$unit")
    Slider(value.coerceIn(range), onChange, Modifier.testTag(name).semantics { contentDescription = name }, valueRange = range)
}

@Composable
private fun Swatches(@StringRes label: Int, colours: List<Long>, chosen: Long, onPick: (Long) -> Unit) = Column(
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    val name = stringResource(label)
    Text(name)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        colours.forEachIndexed { index, argb ->
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable { onPick(argb) }.semantics {
                    contentDescription = "$name ${index + 1}"
                    selected = argb == chosen
                },
                contentAlignment = Alignment.Center,
            ) {
                val on = argb == chosen
                Box(
                    Modifier.size(if (on) 38.dp else 30.dp)
                        .background(Color(argb), CircleShape)
                        .border(if (on) 3.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
            }
        }
    }
}

@Composable
fun Toggle(@StringRes label: Int, on: Boolean, onChange: (Boolean) -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
) {
    val name = stringResource(label)
    Text(name, Modifier.weight(1f))
    Switch(on, onChange, Modifier.semantics { contentDescription = name })
}
