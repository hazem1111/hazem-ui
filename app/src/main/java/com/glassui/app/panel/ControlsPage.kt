package com.glassui.app.panel

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassui.app.R
import com.glassui.app.controls.ControlsState
import com.glassui.app.controls.QuickTile
import com.glassui.app.icons.Glyph
import com.glassui.app.icons.GlyphIcon
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.accent
import com.glassui.app.theme.glass
import com.glassui.app.theme.inkOn

@Composable
fun ControlsPage(
    state: ControlsState,
    wifiConnected: Boolean,
    theme: GlassTheme,
    ink: Color,
    onEvent: (PanelEvent) -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        // While everything fits, vertical drags belong to the panel, which closes on a swipe up.
        Modifier.fillMaxWidth().verticalScroll(scroll, enabled = scroll.maxValue in 1 until Int.MAX_VALUE)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (tile in listOf(QuickTile.WIFI, QuickTile.BLUETOOTH)) {
                val note = if (tile == QuickTile.WIFI && wifiConnected) stringResource(R.string.connected) else null
                Capsule(tile, note, tile in state.active, theme, ink, onEvent, Modifier.weight(1f))
            }
        }
        TileGroup(state.active, theme, ink, onEvent)
        SliderRow(R.string.brightness, Glyph.BRIGHTNESS, state.brightness, theme, ink, {
            onEvent(PanelEvent.Brightness(it))
        }) {
            RoundButton(
                stringResource(R.string.tile_dark), Glyph.DARK, QuickTile.DARK in state.active, theme, ink,
            ) { onEvent(PanelEvent.Press(QuickTile.DARK)) }
        }
        SliderRow(R.string.volume, Glyph.VOLUME, state.volume, theme, ink, { onEvent(PanelEvent.Volume(it)) }) {
            RoundButton(stringResource(R.string.mute), Glyph.MUTE, state.mediaMuted, theme, ink) {
                onEvent(PanelEvent.ToggleMute)
            }
        }
    }
}

@Composable
private fun Capsule(
    tile: QuickTile, note: String?, on: Boolean, theme: GlassTheme, ink: Color,
    onEvent: (PanelEvent) -> Unit, modifier: Modifier,
) {
    val touch = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(64.dp)
            .glass(theme, RoundedCornerShape(50))
            .tileClicks(tile, on, touch, onEvent)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        TileCircle(tile.glyph, on, theme, ink, 46.dp, touch)
        Column {
            Text(
                stringResource(tile.label), color = ink, fontSize = 15.sp, lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (note != null) {
                Text(note, color = ink.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
            }
        }
    }
}

/** Eight icons; tapping the glass between them shows the rest with their names, and tapping again hides them. */
@Composable
private fun TileGroup(active: Set<QuickTile>, theme: GlassTheme, ink: Color, onEvent: (PanelEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val action = stringResource(if (expanded) R.string.show_few_tiles else R.string.show_all_tiles)
    Column(
        Modifier
            .fillMaxWidth()
            .glass(theme, RoundedCornerShape((theme.cornerDp * 1.25f).dp))
            .clickable(remember { MutableInteractionSource() }, indication = null) { expanded = !expanded }
            .semantics {
                contentDescription = action
                onClick(action) {
                    expanded = !expanded
                    true
                }
            }
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f))
            .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 9.dp),
        verticalArrangement = Arrangement.spacedBy(if (expanded) 6.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (row in (if (expanded) QuickTile.all else QuickTile.short).chunked(4)) {
            Row(Modifier.fillMaxWidth()) {
                for (tile in row) SmallTile(tile, tile in active, expanded, theme, ink, onEvent, Modifier.weight(1f))
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Box(Modifier.size(26.dp, 3.dp).background(ink.copy(alpha = 0.55f), CircleShape))
    }
}

@Composable
private fun SmallTile(
    tile: QuickTile, on: Boolean, named: Boolean, theme: GlassTheme, ink: Color,
    onEvent: (PanelEvent) -> Unit, modifier: Modifier,
) {
    val touch = remember { MutableInteractionSource() }
    val name = stringResource(tile.label)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).tileClicks(tile, on, touch, onEvent)
                .semantics { contentDescription = name },
            contentAlignment = Alignment.Center,
        ) { TileCircle(tile.glyph, on, theme, ink, 46.dp, touch) }
        if (named) {
            Text(
                name, Modifier.padding(top = 2.dp), color = ink, fontSize = 11.5.sp, lineHeight = 14.sp,
                fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun Modifier.tileClicks(
    tile: QuickTile, on: Boolean, touch: MutableInteractionSource, onEvent: (PanelEvent) -> Unit,
) = combinedClickable(
    interactionSource = touch,
    indication = null,
    onLongClick = { onEvent(PanelEvent.LongPress(tile)) },
    onClick = { onEvent(PanelEvent.Press(tile)) },
).semantics { toggleableState = if (on) ToggleableState.On else ToggleableState.Off }

@Composable
private fun TileCircle(
    glyph: Glyph, on: Boolean, theme: GlassTheme, ink: Color, size: Dp, touch: MutableInteractionSource,
) {
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.86f else 1f, spring(dampingRatio = 0.45f), label = "press")
    Box(
        Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .then(
                if (on) Modifier.background(theme.accent)
                else Modifier
                    .background(Color(0xFF0A0A28).copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = theme.shine * 0.32f), CircleShape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, if (on) inkOn(theme.accentArgb) else ink.copy(alpha = 0.85f), size * 0.6f)
    }
}

@Composable
private fun RoundButton(
    name: String, glyph: Glyph, on: Boolean, theme: GlassTheme, ink: Color, onClick: () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    Box(
        Modifier.clip(CircleShape).clickable(touch, indication = null, onClick = onClick).semantics {
            contentDescription = name
            toggleableState = if (on) ToggleableState.On else ToggleableState.Off
        },
    ) { TileCircle(glyph, on, theme, ink, 56.dp, touch) }
}

@Composable
private fun SliderRow(
    @StringRes label: Int, glyph: Glyph, value: Float, theme: GlassTheme, ink: Color,
    onChange: (Float) -> Unit, button: @Composable () -> Unit,
) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    GlassSlider(stringResource(label), glyph, value, theme, ink, onChange, Modifier.weight(1f))
    button()
}

/** Follows the finger at once, and goes back to the real [value] when that changes. */
@Composable
private fun GlassSlider(
    name: String, glyph: Glyph, value: Float, theme: GlassTheme, ink: Color,
    onChange: (Float) -> Unit, modifier: Modifier,
) {
    var held by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }
    val emit by rememberUpdatedState(onChange)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LaunchedEffect(value) { if (!dragging) held = null }
    val shown = (held ?: value).coerceIn(0f, 1f)
    Box(
        modifier
            .height(56.dp)
            .glass(theme, RoundedCornerShape(50))
            .semantics {
                contentDescription = name
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                setProgress {
                    emit(it.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(rtl) {
                fun set(x: Float) {
                    val part = (x / size.width).coerceIn(0f, 1f)
                    (if (rtl) 1 - part else part).let {
                        held = it
                        emit(it)
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    dragging = true
                    set(down.position.x)
                    horizontalDrag(down.id) {
                        it.consume()
                        set(it.position.x)
                    }
                    dragging = false
                }
            },
    ) {
        val tint = theme.accent
        val start = if (rtl) tint.copy(alpha = 0.95f) else tint.copy(alpha = 0.7f)
        val end = if (rtl) tint.copy(alpha = 0.7f) else tint.copy(alpha = 0.95f)
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(shown).clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(start, end))),
        )
        // Over the bare glass the icon needs the text colour instead.
        val iconInk = if (shown > 0.16f) inkOn(theme.accentArgb) else ink
        Box(Modifier.align(Alignment.CenterStart).padding(start = 18.dp)) { GlyphIcon(glyph, iconInk, 25.dp) }
    }
}
