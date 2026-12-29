package com.glassui.app.studio

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glassui.app.R
import com.glassui.app.icons.Glyph
import com.glassui.app.icons.GlyphIcon
import com.glassui.app.panel.PanelPage
import com.glassui.app.status.Battery
import com.glassui.app.status.SignalIcon
import com.glassui.app.status.StatusModel
import com.glassui.app.status.WifiIcon
import com.glassui.app.theme.BAR_SCALES
import com.glassui.app.theme.BarShape
import com.glassui.app.theme.BatteryStyle
import com.glassui.app.theme.COLUMNS
import com.glassui.app.theme.CameraStyle
import com.glassui.app.theme.ClearStyle
import com.glassui.app.theme.ClockFont
import com.glassui.app.theme.EdgeStyle
import com.glassui.app.theme.EnterStyle
import com.glassui.app.theme.Glass
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.HeaderStyle
import com.glassui.app.theme.ICON_SCALES
import com.glassui.app.theme.IconStyle
import com.glassui.app.theme.LINE_WIDTHS
import com.glassui.app.theme.MAX_BLUR_DP
import com.glassui.app.theme.MAX_CORNER_DP
import com.glassui.app.theme.MIN_BAR_ALPHA
import com.glassui.app.theme.NOTE_SCALES
import com.glassui.app.theme.NetStyle
import com.glassui.app.theme.NoteColour
import com.glassui.app.theme.NoteLayout
import com.glassui.app.theme.OpenStyle
import com.glassui.app.theme.PageStyle
import com.glassui.app.theme.PopupStyle
import com.glassui.app.theme.Presets
import com.glassui.app.theme.PressStyle
import com.glassui.app.theme.SPEEDS
import com.glassui.app.theme.SliderStyle
import com.glassui.app.theme.Texture
import com.glassui.app.theme.TileLayout
import com.glassui.app.theme.TileShape
import com.glassui.app.theme.glyphLook
import com.glassui.app.theme.shape
import com.glassui.app.theme.surprise
import com.glassui.app.theme.tint
import com.glassui.app.theme.wearing
import kotlin.math.roundToInt

private val GlassColours = listOf(0xFFFFFFFF, 0xFFCFE8FF, 0xFFFFD9E2, 0xFFC9F2DF, 0xFF0B0F1A, 0xFF123A5C, 0xFF6A2BFF)
private val AccentColours = listOf(0xFFFFFFFF, 0xFF45F0DF, 0xFF5AA9FF, 0xFFFFCF5A, 0xFFFF7BB0, 0xFF7BE08A, 0xFFFF8A5C)

/** Edits closer together than this, such as one pull of a slider, are undone together. */
private const val ONE_EDIT_MS = 700L

private enum class Tab(@param:StringRes val label: Int, val page: PanelPage? = null) {
    LOOKS(R.string.tab_looks),
    ICONS(R.string.tab_icons, PanelPage.CONTROLS),
    GLASS(R.string.tab_glass),
    BAR(R.string.tab_bar),
    NOTES(R.string.tab_notes, PanelPage.NOTIFICATIONS),
    MOTION(R.string.tab_motion),
    SETUP(R.string.tab_setup),
}

/** The design studio. [setup] fills its last tab. */
@Composable
fun StudioScreen(
    theme: GlassTheme,
    designs: List<GlassTheme>,
    onChange: (GlassTheme) -> Unit,
    onDesigns: (List<GlassTheme>) -> Unit,
    modifier: Modifier = Modifier,
    setup: @Composable () -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(Tab.LOOKS) }
    val preview = remember { PreviewState() }
    var showPreview by rememberSaveable { mutableStateOf(true) }
    val history = remember { mutableStateListOf<GlassTheme>() }
    var lastEdit by remember { mutableLongStateOf(0L) }
    fun change(new: GlassTheme) {
        if (new == theme) return
        val now = android.os.SystemClock.uptimeMillis()
        if (history.isEmpty() || now - lastEdit > ONE_EDIT_MS) history += theme
        if (history.size > 60) history.removeAt(0)
        lastEdit = now
        onChange(new)
    }
    fun edit(new: GlassTheme) = change(new.copy(id = "custom"))
    BoxWithConstraints(modifier.fillMaxSize()) {
        val previewHeight = (maxHeight * 0.46f).coerceIn(150.dp, 460.dp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (tab != Tab.SETUP) {
                if (showPreview) Preview(theme, preview, previewHeight)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp),
                    Alignment.CenterVertically,
                ) {
                    AssistChip(
                        {
                            history.removeLastOrNull()?.let(onChange)
                            lastEdit = 0L
                        },
                        { Text(stringResource(R.string.undo)) }, enabled = history.isNotEmpty(),
                    )
                    AssistChip({ showPreview = !showPreview }, {
                        Text(stringResource(if (showPreview) R.string.preview_hide else R.string.preview_show))
                    })
                    if (showPreview) AssistChip({ preview.open = !preview.open }, {
                        Text(stringResource(if (preview.open) R.string.preview_close else R.string.preview_open))
                    })
                    if (showPreview) AssistChip({ preview.charging = !preview.charging }, {
                        Text(stringResource(if (preview.charging) R.string.preview_unplug else R.string.preview_charge))
                    })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                for (item in Tab.entries) {
                    FilterChip(tab == item, {
                        tab = item
                        preview.details = null
                        item.page?.let {
                            preview.page = it
                            preview.open = true
                        }
                        if (item == Tab.BAR) preview.open = false
                    }, { Text(stringResource(item.label)) })
                }
            }
            // Each tab starts at its top.
            key(tab) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("options")
                        .padding(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    when (tab) {
                        Tab.LOOKS -> Looks(theme, designs, ::change, onDesigns) { preview.open = true }
                        Tab.ICONS -> Icons(theme, ::edit)
                        Tab.GLASS -> GlassTab(theme, ::edit)
                        Tab.BAR -> BarTab(theme, ::edit)
                        Tab.NOTES -> Notes(theme, ::edit)
                        Tab.MOTION -> Motion(theme, ::edit, preview)
                        Tab.SETUP -> setup()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Looks(
    theme: GlassTheme, designs: List<GlassTheme>, onChange: (GlassTheme) -> Unit,
    onDesigns: (List<GlassTheme>) -> Unit, onPicked: () -> Unit,
) {
    for (pair in Presets.names.entries.chunked(2)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((look, name) in pair) {
                LookCard(look, stringResource(name), theme.id == look.id, Modifier.weight(1f)) {
                    onChange(theme.wearing(look))
                    onPicked()
                }
            }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ onDesigns(designs + theme) }) { Text(stringResource(R.string.save_design)) }
        OutlinedButton({
            onChange(theme.surprise())
            onPicked()
        }) { Text(stringResource(R.string.surprise)) }
        TextButton({ onChange(Presets.CLEAR) }) { Text(stringResource(R.string.reset_design)) }
    }
    if (designs.isEmpty()) return
    Text(stringResource(R.string.my_designs), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        designs.forEachIndexed { index, design ->
            val delete = stringResource(R.string.delete_design, "${index + 1}")
            InputChip(
                design == theme,
                {
                    onChange(design)
                    onPicked()
                },
                { Text(stringResource(R.string.design_number, "${index + 1}")) },
                trailingIcon = {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .clickable { onDesigns(designs.filterIndexed { at, _ -> at != index }) }
                            .semantics { contentDescription = delete },
                        contentAlignment = Alignment.Center,
                    ) { Text("×") }
                },
            )
        }
    }
}

@Composable
private fun LookCard(look: GlassTheme, name: String, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colours = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape)
            .border(if (chosen) 2.dp else 1.dp, if (chosen) colours.primary else colours.outlineVariant, shape)
            .clickable(onClick = onClick).semantics { selected = chosen }.padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF6A5BC8), Color(0xFF8A4B8F), Color(0xFF241F4E))))
                .background(look.tint.copy(alpha = look.tintAlpha)),
            Arrangement.SpaceEvenly, Alignment.CenterVertically,
        ) {
            val accent = Color(look.accentArgb)
            for ((index, glyph) in listOf(Glyph.WIFI, Glyph.TORCH, Glyph.LOCK).withIndex()) {
                val on = index == 0
                Box(
                    Modifier.size(36.dp).clip(look.tileShape.shape)
                        .background(if (on) accent else Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphIcon(
                        glyph, if (on) com.glassui.app.theme.inkOn(look.accentArgb) else Color.White, 22.dp,
                        look = look.glyphLook.let { if (on) it.copy(gradientEnd = null) else it },
                    )
                }
            }
        }
        Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Icons(theme: GlassTheme, edit: (GlassTheme) -> Unit) {
    Choices(R.string.icon_style, IconStyle.entries, theme.iconStyle, IconStyle::label, {
        edit(theme.copy(iconStyle = it))
    }) { style ->
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (glyph in listOf(Glyph.TORCH, Glyph.LOCK)) {
                GlyphIcon(
                    glyph, MaterialTheme.colorScheme.onSurface, 24.dp,
                    look = theme.glyphLook.copy(style = style, gradientEnd = MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
    OrderEditor(theme, edit)
    Choices(R.string.tile_shape, TileShape.entries, theme.tileShape, TileShape::label, {
        edit(theme.copy(tileShape = it))
    }) { Box(Modifier.size(24.dp).background(MaterialTheme.colorScheme.onSurface, it.shape)) }
    Choices(R.string.tile_layout, TileLayout.entries, theme.layout, TileLayout::label, { edit(theme.copy(layout = it)) })
    Choices(R.string.slider_style, SliderStyle.entries, theme.slider, SliderStyle::label, {
        edit(theme.copy(slider = it))
    })
    Choices(R.string.header_style, HeaderStyle.entries, theme.header, HeaderStyle::label, {
        edit(theme.copy(header = it))
    })
    Percent(R.string.icon_size, theme.iconScale, ICON_SCALES) { edit(theme.copy(iconScale = it)) }
    Setting(R.string.icon_line, theme.lineWidth * 10, LINE_WIDTHS.start * 10..LINE_WIDTHS.endInclusive * 10, "") {
        edit(theme.copy(lineWidth = it / 10))
    }
    if (theme.layout != TileLayout.PILL) {
        Setting(R.string.icon_columns, theme.columns.toFloat(), COLUMNS.first.toFloat()..COLUMNS.last.toFloat(), "") {
            edit(theme.copy(columns = it.roundToInt()))
        }
    }
}

@Composable
private fun GlassTab(theme: GlassTheme, edit: (GlassTheme) -> Unit) {
    Choices(
        R.string.glass_start, Glass.entries, Glass.entries.firstOrNull { it.isIn(theme) }, Glass::label,
        { edit(it.applyTo(theme)) },
    ) { Box(Modifier.size(22.dp).background(Color(it.tint), CircleShape).border(3.dp, Color(it.accent), CircleShape)) }
    Swatches(R.string.theme_color, GlassColours, theme.tintArgb) { edit(theme.copy(tintArgb = it)) }
    Swatches(R.string.theme_accent, AccentColours, theme.accentArgb) { edit(theme.copy(accentArgb = it)) }
    Toggle(R.string.theme_wallpaper, theme.followWallpaper) { edit(theme.copy(followWallpaper = it)) }
    Choices(R.string.glass_texture, Texture.entries, theme.texture, Texture::label, { edit(theme.copy(texture = it)) })
    Choices(R.string.glass_edge, EdgeStyle.entries, theme.edge, EdgeStyle::label, { edit(theme.copy(edge = it)) })
    Percent(R.string.theme_tint, theme.tintAlpha, 0f..0.9f) { edit(theme.copy(tintAlpha = it)) }
    Setting(R.string.theme_blur, theme.blurDp.toFloat(), 0f..MAX_BLUR_DP.toFloat(), "") {
        edit(theme.copy(blurDp = it.roundToInt()))
    }
    Percent(R.string.theme_shine, theme.shine, 0f..1f) { edit(theme.copy(shine = it)) }
    Setting(R.string.theme_corners, theme.cornerDp.toFloat(), 0f..MAX_CORNER_DP.toFloat(), "") {
        edit(theme.copy(cornerDp = it.roundToInt()))
    }
    Percent(R.string.theme_dim, theme.dim, 0f..0.9f) { edit(theme.copy(dim = it)) }
}

@Composable
private fun BarTab(theme: GlassTheme, edit: (GlassTheme) -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    Choices(R.string.net_style, NetStyle.entries, theme.net, NetStyle::label, { edit(theme.copy(net = it)) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SignalIcon(3, it, ink)
            WifiIcon(4, it, ink)
        }
    }
    Choices(R.string.theme_battery, BatteryStyle.entries, theme.battery, BatteryStyle::label, {
        edit(theme.copy(battery = it))
    }) { Battery(StatusModel(78, false, 4, 3), theme.copy(battery = it), ink) }
    Toggle(R.string.battery_accent, theme.batteryAccent) { edit(theme.copy(batteryAccent = it)) }
    Choices(R.string.clock_font, ClockFont.entries, theme.clockFont, ClockFont::label, {
        edit(theme.copy(clockFont = it))
    })
    Toggle(R.string.clock_end, theme.clockAtEnd) { edit(theme.copy(clockAtEnd = it)) }
    Choices(R.string.bar_shape, BarShape.entries, theme.barShape, BarShape::label, { edit(theme.copy(barShape = it)) })
    Choices(R.string.camera_style, CameraStyle.entries, theme.camera, CameraStyle::label, {
        edit(theme.copy(camera = it))
    })
    Percent(R.string.theme_bar, theme.barAlpha, MIN_BAR_ALPHA..1f) { edit(theme.copy(barAlpha = it)) }
    Percent(R.string.bar_size, theme.barScale, BAR_SCALES) { edit(theme.copy(barScale = it)) }
    Toggle(R.string.theme_swap, theme.swapSides) { edit(theme.copy(swapSides = it)) }
}

@Composable
private fun Notes(theme: GlassTheme, edit: (GlassTheme) -> Unit) {
    Choices(R.string.note_layout, NoteLayout.entries, theme.noteLayout, NoteLayout::label, {
        edit(theme.copy(noteLayout = it))
    })
    Choices(R.string.note_colour, NoteColour.entries, theme.noteColour, NoteColour::label, {
        edit(theme.copy(noteColour = it))
    })
    Choices(R.string.note_shape, TileShape.entries, theme.noteShape, TileShape::label, {
        edit(theme.copy(noteShape = it))
    }) { Box(Modifier.size(24.dp).background(MaterialTheme.colorScheme.onSurface, it.shape)) }
    Percent(R.string.note_size, theme.noteScale, NOTE_SCALES) { edit(theme.copy(noteScale = it)) }
}

@Composable
private fun Motion(theme: GlassTheme, edit: (GlassTheme) -> Unit, preview: PreviewState) {
    val onReplay = { preview.replays++ }
    Choices(R.string.open_style, OpenStyle.entries, theme.open, OpenStyle::label, {
        edit(theme.copy(open = it))
        onReplay()
    })
    Choices(R.string.enter_style, EnterStyle.entries, theme.enter, EnterStyle::label, {
        edit(theme.copy(enter = it))
        onReplay()
    })
    Choices(R.string.popup_style, PopupStyle.entries, theme.popup, PopupStyle::label, {
        edit(theme.copy(popup = it))
        preview.showCard()
    })
    Choices(R.string.page_style, PageStyle.entries, theme.pages, PageStyle::label, {
        edit(theme.copy(pages = it))
        preview.open = true
        preview.details = null
        preview.page = preview.page.other()
    })
    Choices(R.string.press_style, PressStyle.entries, theme.press, PressStyle::label, { edit(theme.copy(press = it)) })
    Choices(R.string.clear_style, ClearStyle.entries, theme.clear, ClearStyle::label, { edit(theme.copy(clear = it)) })
    Percent(R.string.speed, theme.speed, SPEEDS) { edit(theme.copy(speed = it)) }
}

/** One choice out of several, each with an optional drawn [sample]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(
    @StringRes title: Int, options: List<T>, chosen: T?, label: (T) -> Int, onPick: (T) -> Unit,
    sample: (@Composable (T) -> Unit)? = null,
) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in options) {
            FilterChip(
                option == chosen, { onPick(option) }, { Text(stringResource(label(option))) },
                Modifier.testTag("$title-$option"),
                leadingIcon = sample?.let { { it(option) } },
            )
        }
    }
}

@Composable
private fun Percent(@StringRes label: Int, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) =
    Setting(label, value * 100, range.start * 100..range.endInclusive * 100, "%") { onChange(it / 100) }

@Composable
private fun Setting(
    @StringRes label: Int, value: Float, range: ClosedFloatingPointRange<Float>, unit: String,
    onChange: (Float) -> Unit,
) = Column {
    val name = stringResource(label)
    Text("$name: ${value.roundToInt()}$unit")
    Slider(value.coerceIn(range), onChange, Modifier.testTag(name).semantics { contentDescription = name }, valueRange = range)
}

/** Ready colours, and three sliders for any other. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(@StringRes label: Int, colours: List<Long>, chosen: Long, onPick: (Long) -> Unit) = Column(
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    var mixing by remember { mutableStateOf(false) }
    val name = stringResource(label)
    Text(name, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
    FilterChip(mixing, { mixing = !mixing }, { Text(stringResource(R.string.custom_colour)) }, leadingIcon = {
        Box(Modifier.size(20.dp).background(Color(chosen), CircleShape))
    })
    if (mixing) Mixer(name, chosen, onPick)
}

@Composable
private fun Mixer(name: String, chosen: Long, onPick: (Long) -> Unit) {
    // Kept here because grey and black forget their hue.
    var hsv by remember {
        mutableStateOf(FloatArray(3).also { android.graphics.Color.colorToHSV(chosen.toInt(), it) }.toList())
    }
    for ((index, label) in listOf(R.string.hue, R.string.saturation, R.string.lightness).withIndex()) {
        val text = stringResource(label)
        Text(text)
        Slider(
            hsv[index],
            { value ->
                hsv = hsv.toMutableList().also { it[index] = value }
                onPick(Color.hsv(hsv[0].coerceIn(0f, 360f), hsv[1], hsv[2]).toArgb().toLong() and 0xFFFFFFFF)
            },
            Modifier.testTag("$name $text").semantics { contentDescription = "$name $text" },
            valueRange = if (index == 0) 0f..360f else 0f..1f,
        )
    }
}

@Composable
fun Toggle(@StringRes label: Int, on: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) = Row(
    modifier, verticalAlignment = Alignment.CenterVertically,
) {
    val name = stringResource(label)
    Text(name, Modifier.weight(1f))
    Switch(on, onChange, Modifier.semantics { contentDescription = name })
}
