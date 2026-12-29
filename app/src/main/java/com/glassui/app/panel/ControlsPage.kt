package com.glassui.app.panel

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerInputChange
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
import com.glassui.app.theme.IconStyle
import com.glassui.app.theme.SliderStyle
import com.glassui.app.theme.TileLayout
import com.glassui.app.theme.TileShape
import com.glassui.app.theme.accent
import com.glassui.app.theme.glass
import com.glassui.app.theme.glyphLook
import com.glassui.app.theme.inkOn
import com.glassui.app.theme.shape

@Composable
fun ControlsPage(
    state: ControlsState,
    wifiConnected: Boolean, network: String?,
    theme: GlassTheme,
    ink: Color,
    onEvent: (PanelEvent) -> Unit,
) {
    val scroll = rememberScrollState()
    val tile = TileDrawer(state.active, wifiConnected, network, theme, ink, onEvent)
    // While everything fits, vertical drags belong to the panel, which closes on a swipe up.
    val scrolling = Modifier.verticalScroll(scroll, enabled = scroll.maxValue in 1 until Int.MAX_VALUE)
    BoxWithConstraints {
        // Where there is room, many icons scroll and leave brightness and volume in reach.
        val pinned = maxHeight >= 480.dp
        Column(
            Modifier.fillMaxWidth().then(if (pinned) Modifier else scrolling).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Tiles(tile, if (pinned) Modifier.weight(1f, fill = false).then(scrolling) else Modifier)
            Sliders(state, theme, ink, onEvent, Modifier.entering(3))
        }
    }
}

@Composable
private fun Tiles(look: TileDrawer, modifier: Modifier) {
    val theme = look.theme
    val tiles = theme.tiles
    if (tiles.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (theme.layout) {
            TileLayout.GROUP -> {
                CapsuleRow(tiles.take(2), look, Modifier.entering(0))
                if (tiles.size > 2) TileGroup(tiles.drop(2), look, Modifier.entering(1))
            }
            TileLayout.NAMES -> TileGrid(tiles, theme.columns, Modifier.entering(0)) {
                SmallTile(it, true, look, onGlass = true)
            }
            TileLayout.PILL -> tiles.chunked(2).forEachIndexed { row, pair ->
                CapsuleRow(pair, look, Modifier.entering(row))
            }
            TileLayout.TILE -> {
                CapsuleRow(tiles.take(2), look, Modifier.entering(0))
                TileGrid(tiles.drop(2), theme.columns, Modifier.entering(1), 10.dp) { SquareTile(it, look) }
            }
        }
    }
}

/** What every tile needs to draw itself, whichever layout it is in. */
private class TileDrawer(
    val active: Set<QuickTile>, val wifiConnected: Boolean, val network: String?, val theme: GlassTheme, val ink: Color,
    val onEvent: (PanelEvent) -> Unit,
)

@Composable
private fun CapsuleRow(tiles: List<QuickTile>, look: TileDrawer, modifier: Modifier) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (tile in tiles) Capsule(tile, look, Modifier.weight(1f))
        if (tiles.size == 1 && look.theme.layout == TileLayout.PILL) Spacer(Modifier.weight(1f))
    }

@Composable
private fun TileGrid(
    tiles: List<QuickTile>, columns: Int, modifier: Modifier = Modifier, gap: Dp = 0.dp,
    tile: @Composable (QuickTile) -> Unit,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(maxOf(gap, 6.dp))) {
    for (row in tiles.chunked(columns)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (item in row) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { tile(item) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Sliders(
    state: ControlsState, theme: GlassTheme, ink: Color, onEvent: (PanelEvent) -> Unit, modifier: Modifier,
) {
    val brightness = @Composable { size: Modifier ->
        GlassSlider(stringResource(R.string.brightness), Glyph.BRIGHTNESS, state.brightness, theme, ink, {
            onEvent(PanelEvent.Brightness(it))
        }, size)
    }
    val volume = @Composable { size: Modifier ->
        GlassSlider(stringResource(R.string.volume), Glyph.VOLUME, state.volume, theme, ink, {
            onEvent(PanelEvent.Volume(it))
        }, size)
    }
    val dark = @Composable {
        RoundButton(stringResource(R.string.tile_dark), Glyph.DARK, QuickTile.DARK in state.active, theme, ink) {
            onEvent(PanelEvent.Press(QuickTile.DARK))
        }
    }
    val mute = @Composable {
        RoundButton(stringResource(R.string.mute), Glyph.MUTE, state.mediaMuted, theme, ink) {
            onEvent(PanelEvent.ToggleMute)
        }
    }
    if (theme.slider == SliderStyle.VERTICAL) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            brightness(Modifier.weight(1f).height(124.dp))
            volume(Modifier.weight(1f).height(124.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                dark()
                mute()
            }
        }
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((slider, button) in listOf(brightness to dark, volume to mute)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                slider(Modifier.weight(1f).height(56.dp))
                button()
            }
        }
    }
}

@Composable
private fun Capsule(tile: QuickTile, look: TileDrawer, modifier: Modifier) {
    val theme = look.theme
    val ink = look.ink
    val on = tile in look.active
    val note = if (tile == QuickTile.WIFI && look.wifiConnected) look.network ?: stringResource(R.string.connected)
    else null
    val touch = remember { MutableInteractionSource() }
    Row(
        modifier
            .popupAnchor(tile)
            .height(64.dp)
            .glass(theme, theme.tileShape.shape)
            .then(if (tile.hasPopup) Modifier.opensCard(tile, look.onEvent) else Modifier.tileClicks(tile, on, touch, look.onEvent))
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // As in One UI, the icon switches and the name opens the card.
        val name = stringResource(tile.label)
        Box(
            if (!tile.hasPopup) Modifier
            else Modifier.tileClicks(tile, on, touch, look.onEvent).semantics { contentDescription = name },
        ) { TileCircle(tile.glyph, on, theme, ink, 46.dp, touch, tile.ordinal) }
        Column {
            Text(
                stringResource(tile.label), color = ink, fontSize = 15.sp, lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (note != null) {
                Text(
                    note, color = ink.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Two rows of icons; tapping the glass between them shows the rest with their names, and again hides them. */
@Composable
private fun TileGroup(tiles: List<QuickTile>, look: TileDrawer, modifier: Modifier) {
    val theme = look.theme
    val short = tiles.take(theme.columns * 2)
    var open by remember { mutableStateOf(false) }
    val expands = tiles.size > short.size
    val expanded = open && expands
    val action = stringResource(if (expanded) R.string.show_few_tiles else R.string.show_all_tiles)
    Column(
        modifier
            .fillMaxWidth()
            .glass(theme, RoundedCornerShape((theme.cornerDp * 1.25f).dp))
            .then(
                if (!expands) Modifier
                else Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { open = !open }
                    .semantics {
                        contentDescription = action
                        onClick(action) {
                            open = !open
                            true
                        }
                    },
            )
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f))
            .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = if (expands) 9.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (expanded) 6.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (row in (if (expanded) tiles else short).chunked(theme.columns)) {
            Row(Modifier.fillMaxWidth()) {
                for (tile in row) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { SmallTile(tile, expanded, look) }
                }
                repeat(theme.columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (expands) Box(Modifier.size(26.dp, 3.dp).background(look.ink.copy(alpha = 0.55f), CircleShape))
    }
}

@Composable
private fun SmallTile(tile: QuickTile, named: Boolean, look: TileDrawer, onGlass: Boolean = false) {
    val touch = remember { MutableInteractionSource() }
    val name = stringResource(tile.label)
    val on = tile in look.active
    // The name belongs to the button too.
    Column(
        Modifier.popupAnchor(tile).tileClicks(tile, on, touch, look.onEvent).semantics { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(if (onGlass) 58.dp else 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            TileCircle(
                tile.glyph, on, look.theme, look.ink, if (onGlass) 56.dp else 46.dp, touch, tile.ordinal, onGlass,
            )
        }
        if (named) {
            Text(
                name, Modifier.padding(top = 2.dp), color = look.ink, fontSize = 11.5.sp, lineHeight = 14.sp,
                fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SquareTile(tile: QuickTile, look: TileDrawer) {
    val touch = remember { MutableInteractionSource() }
    val on = tile in look.active
    val theme = look.theme
    // A full circle has no room for the name, so round tiles stop at a soft corner.
    val shape = if (theme.tileShape == TileShape.CIRCLE) RoundedCornerShape(38) else theme.tileShape.shape
    val ink = if (on) inkOn(theme.accentArgb) else look.ink
    Column(
        Modifier
            .popupAnchor(tile)
            .fillMaxWidth()
            .height(80.dp)
            .pressing(touch, theme, shape)
            .then(if (on) Modifier.clip(shape).background(theme.accent) else Modifier.glass(theme, shape))
            .tileClicks(tile, on, touch, look.onEvent)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        val colourful = theme.iconStyle == IconStyle.COLOR && !on
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(30))
                .then(if (colourful) Modifier.background(tileColour(tile.ordinal)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(
                tile.glyph, if (colourful) Color.White else ink, (if (colourful) 22.dp else 27.dp) * theme.iconScale,
                look = theme.glyphLook.let { if (on) it.copy(gradientEnd = null) else it },
            )
        }
        Text(
            stringResource(tile.label), color = ink, fontSize = 11.sp, lineHeight = 13.sp,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private val TileColours = listOf(
    0xFF3C7DE0, 0xFF5B63D6, 0xFFB97A12, 0xFF2F9E83, 0xFFD8693F, 0xFF7A4FD0, 0xFF2B8FB5, 0xFF4F9E3C, 0xFFC2456C,
)

/** The steady colour a tile has in the colourful icon style. */
private fun tileColour(index: Int) = Color(TileColours[index % TileColours.size])

@Composable
private fun Modifier.opensCard(tile: QuickTile, onEvent: (PanelEvent) -> Unit): Modifier {
    val action = stringResource(R.string.open_details, stringResource(tile.label))
    return combinedClickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClickLabel = action,
        onLongClick = { onEvent(PanelEvent.Details(tile)) },
        onClick = { onEvent(PanelEvent.Details(tile)) },
    )
}

private fun Modifier.tileClicks(
    tile: QuickTile, on: Boolean, touch: MutableInteractionSource, onEvent: (PanelEvent) -> Unit,
) = combinedClickable(
    interactionSource = touch,
    indication = null,
    onLongClick = { onEvent(if (tile.hasPopup) PanelEvent.Details(tile) else PanelEvent.LongPress(tile)) },
    onClick = { onEvent(PanelEvent.Press(tile)) },
).semantics { toggleableState = if (on) ToggleableState.On else ToggleableState.Off }

@Composable
private fun TileCircle(
    glyph: Glyph, on: Boolean, theme: GlassTheme, ink: Color, size: Dp, touch: InteractionSource, colour: Int,
    onGlass: Boolean = false,
) {
    val shape = theme.tileShape.shape
    val colourful = theme.iconStyle == IconStyle.COLOR && !on
    Box(
        Modifier
            .size(size)
            .pressing(touch, theme, shape)
            .then(
                when {
                    on -> Modifier.clip(shape).background(theme.accent)
                    colourful -> Modifier.clip(shape).background(tileColour(colour))
                    onGlass -> Modifier.glass(theme, shape)
                    else -> Modifier.clip(shape)
                        .background(Color(0xFF0A0A28).copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = theme.shine * 0.32f), shape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val color = when {
            on -> inkOn(theme.accentArgb)
            colourful -> Color.White
            else -> ink.copy(alpha = 0.85f)
        }
        val look = theme.glyphLook
        GlyphIcon(glyph, color, size * 0.6f * theme.iconScale, look = if (on) look.copy(gradientEnd = null) else look)
    }
}

@Composable
private fun RoundButton(
    name: String, glyph: Glyph, on: Boolean, theme: GlassTheme, ink: Color, onClick: () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    Box(
        Modifier.clickable(touch, indication = null, onClick = onClick).semantics {
            contentDescription = name
            toggleableState = if (on) ToggleableState.On else ToggleableState.Off
        },
    ) { TileCircle(glyph, on, theme, ink, 56.dp, touch, glyph.ordinal) }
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
    val vertical = theme.slider == SliderStyle.VERTICAL
    LaunchedEffect(value) { if (!dragging) held = null }
    val shown = (held ?: value).coerceIn(0f, 1f)
    val shape = if (vertical) RoundedCornerShape(theme.cornerDp.dp) else CircleShape
    val control = Modifier
        .semantics {
            contentDescription = name
            progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
            setProgress {
                emit(it.coerceIn(0f, 1f))
                true
            }
        }
        .pointerInput(rtl, vertical) {
            fun set(at: Offset) {
                val part = when {
                    vertical -> 1 - at.y / size.height
                    rtl -> 1 - at.x / size.width
                    else -> at.x / size.width
                }.coerceIn(0f, 1f)
                held = part
                emit(part)
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                dragging = true
                set(down.position)
                val follow = { change: PointerInputChange ->
                    change.consume()
                    set(change.position)
                }
                if (vertical) verticalDrag(down.id, follow) else horizontalDrag(down.id, follow)
                dragging = false
            }
        }
    // One colour only: the second one of a gradient is the colour of the filled part.
    val icon = @Composable { color: Color, size: Dp ->
        GlyphIcon(glyph, color, size * theme.iconScale, look = theme.glyphLook.copy(gradientEnd = null))
    }
    if (theme.slider == SliderStyle.THIN) {
        Row(
            modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            icon(ink, 24.dp)
            ThinTrack(shown, theme, ink, control.weight(1f).fillMaxHeight())
        }
        return
    }
    Box(modifier.then(control).glass(theme, shape)) {
        val strong = theme.accent.copy(alpha = 0.95f)
        val soft = theme.accent.copy(alpha = 0.7f)
        Box(
            if (vertical) Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(shown)
                .background(Brush.verticalGradient(listOf(strong, soft)))
            else Modifier.fillMaxHeight().fillMaxWidth(shown).clip(shape)
                .background(Brush.horizontalGradient(if (rtl) listOf(strong, soft) else listOf(soft, strong))),
        )
        // Over the bare glass the icon needs the text colour instead.
        val covered = shown > if (vertical) 0.3f else 0.16f
        Box(
            if (vertical) Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
            else Modifier.align(Alignment.CenterStart).padding(start = 18.dp),
        ) { icon(if (covered) inkOn(theme.accentArgb) else ink, 25.dp) }
    }
}

@Composable
private fun ThinTrack(shown: Float, theme: GlassTheme, ink: Color, modifier: Modifier) {
    Canvas(modifier) {
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun x(part: Float) = size.width * if (rtl) 1 - part else part
        val line = 7.dp.toPx()
        // The whole width stays touchable, so the knob is kept inside its ends.
        val knob = 11.dp.toPx()
        val at = shown * (size.width - 2 * knob) + knob
        val end = if (rtl) size.width - at else at
        drawLine(ink.copy(alpha = 0.28f), Offset(line, center.y), Offset(size.width - line, center.y), line, StrokeCap.Round)
        drawLine(theme.accent, Offset(x(0f) + if (rtl) -line else line, center.y), Offset(end, center.y), line, StrokeCap.Round)
        drawCircle(Color.Black.copy(alpha = 0.25f), knob + 1.dp.toPx(), Offset(end, center.y + 1.dp.toPx()))
        drawCircle(Color.White, knob, Offset(end, center.y))
    }
}
